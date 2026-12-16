# Research: Evidence Tagging and Moderation Review

**Date**: 2026-12-16  
**Status**: Design decisions proposed for human review  
**Constraints**: Spring Boot 2.7.18, Java 8, existing Spring Data JPA and Thymeleaf;
JPA-managed Oracle schema; no external services or new frameworks.

## 1. Review Storage Decision

**Decision**: Add nullable review attributes to the existing `Photo` entity and `PHOTOS`
table, alongside nullable learner and unit tags. Derive Reviewed only from a complete,
valid comment/reviewer/timestamp triple; all null is Unreviewed and a partial triple is
an integrity error. Do not introduce a Review entity, table or independently stored status.

| Consideration | Review columns on Photo (recommended) | Separate optional Review entity |
|---------------|---------------------------------------|---------------------------------|
| Current cardinality | Directly models zero or one immutable review | Requires a unique photo reference or shared primary key |
| Deletion | Deleting the photo row removes the review automatically | Needs an explicit transactional delete/cascade and foreign key |
| Replacement | A new Photo has null review fields | A new Photo must not inherit the old association |
| Legacy migration | Five additive nullable columns; no fabricated backfill | Same tag columns plus a new table and relationship |
| Concurrent first review | One guarded update; one winner | Unique constraint on photo identity; translate duplicate inserts |
| Read path | No join; existing native entity queries must include new columns | Join/lazy relationship and possible extra reads |
| Privacy | New columns must not be emitted to public views/responses | Still needs explicit access control; a separate table is not permission |
| Longer-term fit | Revisit if independent retention, multiple reviews or history is agreed | Better if those requirements are adopted later |

**Rationale**: The confirmed review has exactly the same lifetime as the evidence, cannot
be edited and has no audit history after deletion. A separate lifecycle adds constraints,
mapping and cascade tests without satisfying an additional current requirement.

**Alternatives considered**: A separate one-to-one entity; an embedded JPA value object
on Photo; a review-event log. The first is unnecessary now, an embeddable adds no storage
benefit for three fields, and a retained event log conflicts with the confirmed lifecycle.

## 2. First-Review Concurrency and BLOB Safety

**Decision**: A transactional, parameterised native `@Modifying` update changes only
`REVIEW_COMMENT`, `REVIEWED_BY` and `REVIEWED_AT`, for the requested ID, only when all
three are null. The affected-row count is the decision: one means Reviewed; zero means
missing or already reviewed, distinguished with a fresh existence/read check.

- Use `@Transactional` at the service boundary and
  `@Modifying(flushAutomatically = true, clearAutomatically = true)` for this dedicated
  command. It must not run inside a transaction with unrelated pending edits.
- Mark the three review mappings `updatable = false`; ordinary entity updates must not
  overwrite review data. Only the guarded native command writes them. New uploads create
  them null; never bind a request directly to Photo.
- A later delete removes the same row, including its review. Database row locking
  serialises the competing update/delete; a missing/deleted item is not recreated.
  Rollback leaves the prior row/review unchanged.
- No JVM-only lock, check-then-save race, version backfill or full BLOB update is needed.
  Bulk native DML does not trigger entity validation/listeners: validate in the service,
  parameterise SQL and clear stale persistence-context state explicitly.
- A zero-row update against a partially populated review is an invariant violation, not
  permission to overwrite it. Surface an explicit error and investigate the data.

**Alternatives considered**: Pessimistic JPA locking and a managed entity update would
also be correct with an explicit transaction, but reads the BLOB and requires ensuring
Hibernate does not rebind it during review updates. Optimistic `@Version` adds a populated
legacy column and requires coordination with native writers. A guarded update is smaller
for this one-time command.

## 3. Schema Management and Rollback

**Decision**: Retain Hibernate schema management, but change **both**
`src/main/resources/application.properties` and `application-docker.properties` from
`spring.jpa.hibernate.ddl-auto=create` to `update`. Keep `create-drop` only for isolated
H2 tests. Set `spring.jpa.properties.hibernate.hbm2ddl.halt_on_error=true` for runtime
schema updates, and treat any DDL error as a failed deployment.

**Rationale**: The existing `create` settings recreate the schema on restart and cannot
preserve retained coursework. Nullable additions require no learner/review backfill.
Hibernate `update` is not a versioned migration system and does not provide automatic
rollback; deployment therefore requires a backup and rehearsal.

**Alternatives considered**: Flyway/Liquibase are deliberately not introduced; leaving
`create` violates preservation; application-only rollback without a DDL override is
unsafe because the old application also contains `create`.

The exact forward and rollback runbooks are in [data-model.md](data-model.md).

## 4. Validation, Unit Matching and Time

**Decision**:

- Optional learner ID: trim, preserve case, null if blank, maximum 64 characters.
- Optional unit code: trim, null if blank, maximum 32; no regex or catalogue check.
  Use parameterised equality with case folding, not `LIKE`; `%`, `_`, punctuation and
  internal spaces remain literal text. The same normaliser serves upload and filtering.
- Comment: trim before validation, require 1-500 characters, reject rather than truncate.
  Use Unicode-aware surrounding-whitespace handling available in Java 8
  (`Character.isWhitespace`/`isSpaceChar`), not Java 11 `strip`.
  Count Unicode code points consistently in service and browser; do not silently make
  supplementary characters count twice. Verify Oracle character length semantics.
- Store `reviewedAt` as UTC `LocalDateTime` in a nullable Oracle TIMESTAMP, computed by
  `LocalDateTime.ofInstant(clock.instant(), ZoneOffset.UTC)` from an injected Java 8
  `Clock.systemUTC()`. Display an ISO UTC value with `Z` and a visible UTC label.
  This reuses the existing temporal type without changing legacy `uploadedAt` handling.
- The configured authenticated administrator username is the reviewer. Validate that
  the configured account identifier fits its 255-character storage before accepting
  review writes; never truncate it or accept reviewer/time fields from a request.

**Alternatives considered**: `Instant` with a global JDBC UTC setting is supported by
Hibernate 5.6, but changing global time handling could affect legacy upload timestamps.
A new unit catalogue or a restrictive unit-code pattern would contradict clarification.

## 5. Staff-Only Views Without New Identity Services

**Decision**: Reuse the configured `ROLE_ADMIN` account and HTTP Basic authentication.
Require that role for the new review command and requests containing the new unit-filter
parameter. An empty `unitCode` parameter is a staff entry link: authenticate, then show
the full gallery. Public `GET /`, detail and image delivery remain public.

Build `canViewEvidence` from server authentication, not request data. Omit new metadata
from anonymous HTML, markup, JSON and image headers. Use `private, no-store` and
`Vary: Authorization, Cookie` for authentication-dependent pages and responses; do not
log tag/comment contents. Use escaped Thymeleaf output and JS text nodes.

Add cookie-backed CSRF tokens **only for the new review POST** using the existing Spring
Security support. Basic-auth browser credentials do not remove CSRF risk. Retain the
legacy upload/delete contract and their existing token exemptions; this does not claim
to remediate their pre-existing security policy. No session-login redesign or new
Thymeleaf Security dependency is required.

## 6. Existing Native Queries and UI Coupling

**Decision**: Update every Photo-returning native select in `PhotoRepository` to hydrate
the five new columns: gallery, previous, next, month and pagination. Leave the unrelated
statistics `Object[]` shape unchanged. Preserve current ordering, navigation and Oracle
SQL semantics rather than opportunistically rewriting them.

The current upload JS submits immediately after file selection/drop. Tags must be read
and validated before that submission. Under an active unit filter, do not prepend
nonmatching uploads; keep its result set correct and announce successful uploads
separately. Never interpolate the new tag/comment values into HTML strings.

## 7. Validation Capabilities and Remaining Evidence

The unchanged baseline `mvn -q test` completed with exit code 0: one context-load test,
zero failures/errors/skips. It ran under Maven 3.6.3 and host Java 17, **not Java 8**.
The project compiler target and container remain Java 8; a Java 8 runtime pass is still
required during implementation validation.

Docker was not installed/on PATH during planning. Node.js v22.24.0 was available;
`@playwright/test` was not installed in the workspace. No packages, browser binaries,
services or containers were installed/started for planning. H2 tests are useful but do
not prove Oracle native queries, character semantics, DDL or locking. Browser execution
and Oracle rehearsal remain explicit implementation/release evidence, not completed work.

No product clarification remains unresolved. Spec/plan human approval and constitution
ratification remain pending; these documents do not claim approval.

## Official References

- [Spring Data JPA 2.7.18: modifying queries](https://docs.spring.io/spring-data/jpa/docs/2.7.18/reference/html/#jpa.modifying-queries):
  bulk changes can leave managed entities stale; explicit clear/transaction decisions.
- [Spring Data JPA 2.7.18 reference](https://docs.spring.io/spring-data/jpa/docs/2.7.18/reference/html/):
  transactions for declared queries and `@Lock` as the locking alternative.
- [JPA javax.persistence.Column](https://docs.oracle.com/javaee/7/api/javax/persistence/Column.html):
  `nullable`, `length` and `updatable` mapping behaviour.
- [Spring Boot 2.7.18: Hibernate database initialisation](https://docs.spring.io/spring-boot/docs/2.7.18/reference/html/howto.html#howto.data-initialization.using-hibernate):
  `none`, `validate`, `update`, `create` and `create-drop` modes.
- [Hibernate ORM 5.6 guide](https://docs.hibernate.org/orm/5.6/userguide/html_single/):
  Java 8 temporal mappings and JDBC timestamp/timezone considerations.
- [Oracle SQL data types](https://docs.oracle.com/en/database/oracle/oracle-database/19/sqlrf/Data-Types.html):
  BYTE versus CHAR length semantics; verify against the deployed Oracle version.
