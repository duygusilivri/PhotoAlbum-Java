# Implementation Plan: Evidence Tagging and Moderation Review

**Branch**: `001-evidence-tagging-review` | **Date**: 2026-12-16 | **Spec**: [spec.md](spec.md)

**Input**: `specs/001-evidence-tagging-review/spec.md`, including the three confirmed clarifications.

**Human Review**: Pending for spec, plan and eventual PR. Storage recommendation awaits approval.

**Scope**: Planning only. No application, schema or new test code is changed in this step.

## Summary

Extend the existing Photo JPA entity with optional learner/unit tags and three nullable
review columns. Reuse Spring Boot 2.7.18, Java 8, Spring MVC, Spring Data JPA and the
existing Thymeleaf/vanilla-JS UI. No external service or new framework is introduced.

**Recommendation**: Store the one immutable review on Photo, not in a separate entity.
Its lifetime is identical to the photo's; deletion removes it and a replacement upload
is a new Unreviewed item. Use a guarded transactional update for first-review concurrency
without writing the BLOB. The comparison and rejected alternatives are recorded in
[research.md](research.md).

Preserve all five existing URL contracts and public photo access. Restrict new metadata,
unit filtering and review submission to the configured administrator. Change both runtime
JPA DDL modes from destructive `create` to `update`; rehearse backup, expansion and guarded
old-artifact rollback using [data-model.md](data-model.md). Add focused JUnit service
tests and repository/MVC regression checks during implementation.

## Technical Context

**Language/Version**: Java 8 source/target and runtime; do not use Java 9+ language/JDK APIs.

**Primary Dependencies**: Existing Spring Boot 2.7.18 parent, Spring Web/MVC, Thymeleaf,
Spring Data JPA 2.7/Hibernate 5.6, Spring Security, Bean Validation, Oracle `ojdbc8`;
`javax.persistence`/`javax.validation`, not Jakarta replacements. Maven and Dockerfile remain.

**Storage**: Existing Oracle PHOTOS table and BLOBs; five nullable columns. H2 for isolated
tests. Keep JPA schema management, no migration tool/service. Runtime `update`, test `create-drop`.

**Testing**: Existing JUnit 5, Mockito, Spring Boot Test, MockMvc and H2 dependencies.
No new test dependency is required for basic-auth/CSRF tests; use real filter chain and
cookie/token requests. Canonical command remains `mvn test`.

**Target Platform**: Existing Java 8 JAR/container on port 8080, local or current hosting;
no infrastructure provisioning. Compose's existing Oracle is a test/deployment option,
not a new external service.

**Project Type**: Single-module server-rendered web application plus multipart JSON upload.

**Performance Goals**: Spec SC-006: at least 95% of filter/review-save confirmations within
two seconds with 1,000 evidence items; measure in a declared environment after implementation.

**Constraints**: Optional tags; learner names prohibited; one immutable review; comment
1-500 characters; free-text unit 1-32; existing ADMIN attribution and staff-only metadata;
unchanged old URLs/access/flows. No account system, archive, review edit/history or in-place replacement.

**Scale/Scope**: One entity, one repository, existing service/interface, current controllers,
security and two active page templates. No module topology/decomposition artifact exists;
no speculative module or framework split is proposed.

## Constitution Check

Pre-research assessment and post-design recheck use
`.specify/memory/constitution.md`. "Aligned" below describes the design, not completed
implementation validation or human approval.

| Principle | Before research | Post-design disposition |
|-----------|-----------------|-------------------------|
| I. Behaviour/URLs | Required | Aligned: contracts preserve `/`, `/upload`, `/detail/{id}`, `/detail/{id}/delete`, `/photo/{id}` and global navigation. |
| II. Existing architecture | Required | Aligned: Boot 2.7/Java 8/JPA/Thymeleaf reused; entity decision recorded; no framework/service addition. |
| III. Migration/rollback | `create` is a preservation hazard | Addressed in design: both profiles to `update`; additive nullable columns; backup/rehearsal and rollback `none` override documented. Execution pending. |
| IV. Accessibility | Changed UI must meet WCAG 2.2 AA | Aligned: labels, keyboard picker, focus, errors, contrast, status text and rendered checks planned. |
| V. Learner data | Pseudonymous IDs only | Aligned: no names/catalogue/mappings; safe text rendering, no metadata/comment logging; staff guidance covers free text/content limits. |
| VI. Credentials | Environment only | Aligned: retain current account and env inputs; no new secrets/services. |
| VII. Automated tests | Existing smoke test only | Aligned: JUnit service, repository and MVC cases planned; Oracle/Java 8/browser evidence not yet complete. |
| VIII. Human review | Pending | Still pending: spec, plan and PR approvals block merge; do not imply ratification. |

No unjustified design violation or unresolved product clarification remains. Stop execution
if implementation cannot preserve these gates; do not silently downgrade Oracle/Java 8
or accessibility evidence to a context-load pass.

## Applied Guidelines

The guideline lookup found no applicable framework-to-framework transformation: this is
an in-place feature on Spring Boot 2.7, not Struts migration or a Boot 3/Jakarta rewrite.
Use repository patterns and version-appropriate Spring Data JPA/Hibernate documentation
linked from research. The runtime-validation planning guidance informs the testing
strategy below, scoped to existing tools; it does not authorise new services/frameworks.

## Implementation Steps

These are unchecked planning work items, not evidence of completed code. The detailed
execution checklist is now [tasks.md](tasks.md); its IDs are local to that document,
not the 24 coarse planning-task IDs below. Every code task runs the smallest relevant
JUnit selection and records pass/fail/skip counts; a failure blocks task completion.

### Phase 1: Setup and Preservation

**1.1 Characterise existing contracts.** Requirements: REQ-001. Inputs: spec URL table
and [contracts/web.md](contracts/web.md). Capture current responses, security, ordering,
navigation and delete feedback before changing them.

- [ ] T001 [Plan:1.1] Add legacy-contract characterisation in `src/test/java/com/photoalbum/PhotoWebTests.java`, retaining `src/test/java/com/photoalbum/PhotoAlbumApplicationTests.java`; cover the five original URLs, mixed file outcomes and public/private boundaries.

**1.2 Make JPA expansion non-destructive.** Requirements: REQ-001, REQ-009, REQ-019.
Input: [data-model.md](data-model.md), forward/rollback notes. No table recreation or
historic learner/review backfill.

- [ ] T002 [Plan:1.2] Change runtime DDL mode to `update` and enable halt-on-DDL-error in `src/main/resources/application.properties` and `src/main/resources/application-docker.properties`; leave `src/test/resources/application-test.properties` isolated with `create-drop`.
- [ ] T003 [Plan:1.2] Update database setup and contributor notes in `README.md` to link `specs/001-evidence-tagging-review/data-model.md`, describe additive expansion and require `SPRING_JPA_HIBERNATE_DDL_AUTO=none` before an old-artifact rollback.

### Phase 2: Foundational Data and Access Boundaries

**2.1 Extend the existing aggregate and repository.** Requirements: REQ-002, REQ-003,
REQ-004, REQ-005, REQ-009, REQ-011, REQ-013, REQ-019. Inputs: data model and research.
Use nullable fields, read-only-on-entity-update review mappings, a shared validated tag
value, guarded review DML and an equality filter; preserve legacy native query shapes.

- [ ] T004 [Plan:2.1] Extend `src/main/java/com/photoalbum/model/Photo.java` with the five mapped fields and derived review state; add immutable normalised `src/main/java/com/photoalbum/model/EvidenceTags.java` and typed `src/main/java/com/photoalbum/model/ReviewOutcome.java` without an independent Review entity.
- [ ] T005 [Plan:2.1] Update all five Photo-returning native projections and add parameterised exact-unit and guarded-review queries in `src/main/java/com/photoalbum/repository/PhotoRepository.java`; retain the statistics array contract.
- [ ] T006 [Plan:2.1] Add `src/test/java/com/photoalbum/PhotoRepositoryTests.java` and `src/test/java/com/photoalbum/PhotoReviewConcurrencyTests.java` for hydration, literal unit matching, one-winner review, stale entity save, rollback, delete races and BLOB preservation.

**2.2 Enforce staff access at the server boundary.** Requirements: REQ-014, REQ-015,
REQ-016, REQ-018. Input: contracts. Keep public photo paths and current upload/delete
authentication. Add ADMIN rules for review and the presence of the filter parameter;
new review-only cookie CSRF protection must not change legacy upload/delete requirements.

- [ ] T007 [Plan:2.2] Extend `src/main/java/com/photoalbum/config/SecurityConfig.java` and `src/test/java/com/photoalbum/PhotoWebTests.java` for the unit-parameter ADMIN matcher, review ADMIN rule and narrowly scoped review CSRF token validation, retaining HTTP Basic and stateless authentication.

### Phase 3: US1 - Preserve Existing Photo Journeys

**3.1 Preserve service and deletion semantics.** Requirements: REQ-001, REQ-009,
REQ-019. Input: spec US1 and lifecycle contract. Keep existing service signatures and
transaction-per-file behaviour. Deletion remains a single transactional row deletion.

- [ ] T008 [US1] [Plan:3.1] Add legacy-upload and reviewed/unreviewed deletion cases in `src/test/java/com/photoalbum/PhotoServiceImplTests.java`, verifying rollback and no review inheritance on same-filename uploads.
- [ ] T009 [US1] [Plan:3.1] Preserve old method compatibility in `src/main/java/com/photoalbum/service/PhotoService.java` and `src/main/java/com/photoalbum/service/impl/PhotoServiceImpl.java`; retain photo bytes/metadata/UUID behaviour and deletion feedback through `src/main/java/com/photoalbum/controller/DetailController.java`.

### Phase 4: US2 - Tag Coursework Evidence

**4.1 Validate once per request and persist per successful file.** Requirements:
REQ-002, REQ-003, REQ-004, REQ-005, REQ-016, REQ-018. Inputs: data model and upload contract.
Old callers delegate to an empty-tag overload. Validation occurs before the controller
starts its file loop and is also enforced for direct service calls.

- [ ] T010 [US2] [Plan:4.1] Add tagged-upload service cases in `src/test/java/com/photoalbum/PhotoServiceImplTests.java` for missing/independent tags, Unicode trim/count, 64/65 learner and 32/33 unit limits, retained case and no save for invalid input.
- [ ] T011 [US2] [Plan:4.1] Wire `src/main/java/com/photoalbum/model/EvidenceTags.java`, `src/main/java/com/photoalbum/service/PhotoService.java`, `src/main/java/com/photoalbum/service/impl/PhotoServiceImpl.java` and `src/main/java/com/photoalbum/controller/HomeController.java` for preflight tag validation, compatible upload overload and explicit response/field-error mapping.

**4.2 Extend existing upload/detail presentation safely.** Requirements: REQ-006,
REQ-015, REQ-016, REQ-017, REQ-018. Inputs: contracts and spec US2. Restrict new fields to
staff and use safe text output; maintain automatic selection/drop upload.

- [ ] T012 [US2] [Plan:4.2] Add staff-only labelled tag fields/help and detail values in `src/main/resources/templates/index.html` and `src/main/resources/templates/detail.html`; update `src/main/resources/static/js/upload.js` and `src/main/resources/static/css/site.css` for keyboard picker, validation/focus feedback and safe DOM text construction.
- [ ] T013 [US2] [Plan:4.2] Extend `src/test/java/com/photoalbum/PhotoWebTests.java` for tag request preflight, mixed-success associations, missing-tag compatibility, escaped text and absence of evidence metadata in anonymous HTML/JSON/image headers.

### Phase 5: US3 - Record a Single Moderation Review

**5.1 Implement the transactional first-review command.** Requirements: REQ-009,
REQ-010, REQ-011, REQ-013, REQ-014, REQ-018, REQ-019. Inputs: research concurrency decision
and data model. Obtain reviewer from the trusted security context and time from an injected
Clock. Never silently catch database failure as success or mutate the photo BLOB.

- [ ] T014 [US3] [Plan:5.1] Add review-service JUnit/Mockito cases in `src/test/java/com/photoalbum/PhotoServiceImplTests.java` for fixed UTC clock, trusted account, denied callers, comment boundaries 0/1/500/501, whitespace, update count outcomes and persistence failure propagation.
- [ ] T015 [US3] [Plan:5.1] Add a UTC Clock bean to `src/main/java/com/photoalbum/PhotoAlbumApplication.java` and the review operation to `src/main/java/com/photoalbum/service/PhotoService.java` and `src/main/java/com/photoalbum/service/impl/PhotoServiceImpl.java`; use `src/main/java/com/photoalbum/model/ReviewOutcome.java` for missing/already-reviewed outcomes and reject partial triples explicitly.

**5.2 Add the review form and status views.** Requirements: REQ-010, REQ-011, REQ-012,
REQ-014, REQ-015, REQ-017, REQ-018. Input: review web contract. Add only the new review POST;
do not change existing detail or delete URLs.

- [ ] T016 [US3] [Plan:5.2] Extend `src/main/java/com/photoalbum/controller/DetailController.java` for `POST /detail/{id}/review`, explicit validation/not-found/conflict/error responses, server-derived staff visibility and no-store/variation headers.
- [ ] T017 [US3] [Plan:5.2] Extend `src/main/resources/templates/detail.html`, `src/main/resources/templates/index.html` and `src/main/resources/static/css/site.css` for staff-only review form, hidden CSRF token, visible Reviewed/Unreviewed text, UTC timestamp and accessible detail success/error feedback.
- [ ] T018 [US3] [Plan:5.2] Extend `src/test/java/com/photoalbum/PhotoWebTests.java` with real-filter-chain Basic auth and cookie/token tests for review success, invalid input, spoofed reviewer/time, unauthorised/missing-token requests, conflict and anonymous/cache leakage.

### Phase 6: US4 - Filter the Existing Gallery

**6.1 Reuse tag validation for unit filtering.** Requirements: REQ-004, REQ-005,
REQ-007, REQ-008, REQ-015, REQ-018. Inputs: unit contract and repository equality query.
No catalogue lookup, restrictive regex, substring matching or new data source.

- [ ] T019 [US4] [Plan:6.1] Add service filtering cases in `src/test/java/com/photoalbum/PhotoServiceImplTests.java` for ADMIN permission, blank-to-unfiltered, trim/case/punctuation/Unicode boundaries and propagated storage errors; assert literal matching in `src/test/java/com/photoalbum/PhotoRepositoryTests.java`.
- [ ] T020 [US4] [Plan:6.1] Add the protected filter operation to `src/main/java/com/photoalbum/service/PhotoService.java` and `src/main/java/com/photoalbum/service/impl/PhotoServiceImpl.java` using the shared `EvidenceTags` unit normaliser.

**6.2 Integrate accessible filtering without breaking upload/navigation.** Requirements:
REQ-001, REQ-007, REQ-008, REQ-015, REQ-017, REQ-018. Inputs: gallery/upload contracts.
Omitting the parameter remains public; invalid filters and database failures are not
misreported as an empty successful gallery.

- [ ] T021 [US4] [Plan:6.2] Extend `src/main/java/com/photoalbum/controller/HomeController.java`, `src/main/resources/templates/index.html` and `src/main/resources/static/js/upload.js` for staff entry, filter/apply/clear, field errors/empty state, private no-store views and authoritative refresh after uploads under an active filter.
- [ ] T022 [US4] [Plan:6.2] Extend `src/test/java/com/photoalbum/PhotoWebTests.java` for filter/reset, unknown versus invalid codes, public filter challenge/no disclosure, preserved global detail navigation and explicit repository-failure feedback.

### Phase 7: Cross-Cutting Validation and Human Sign-Off

**7.1 Establish behaviour, database and accessibility evidence.** Requirements:
REQ-001 through REQ-019. Inputs: all design artifacts and [quickstart.md](quickstart.md).
Evidence must identify the runtime and database actually used; H2 cannot certify Oracle
DDL, native projections, locking or character semantics.

- [ ] T023 [Plan:7.1] Run the new JUnit classes and full `mvn test` on Java 8; exercise `src/test/java/com/photoalbum/PhotoRepositoryTests.java` and `src/test/java/com/photoalbum/PhotoReviewConcurrencyTests.java` against an isolated existing Oracle setup, and rehearse `specs/001-evidence-tagging-review/data-model.md` with restart/rollback, BLOB hashes and timestamp checks.
- [ ] T024 [Plan:7.1] Follow `specs/001-evidence-tagging-review/quickstart.md` for browser/keyboard/contrast and 1,000-item timing evidence, update `README.md` with usage and account-attribution limits, and record human spec/plan/PR approvals without marking unavailable evidence passed.

### Dependencies and Parallel Work

- T001 characterises the old flow; T002-T006 establish safe schema/model/query foundations.
  T003 may run independently of code edits once the runbook is reviewed.
- T007 and model work may proceed independently; staff-facing integration depends on both.
- Service tests precede the new logic they cover. US2 and US3 service implementation can
  progress from the shared foundation, but they edit the same service/test files: do not
  schedule those edits concurrently.
- US4 reuses the US2 normaliser; its JS integration depends on the upload UI change.
  All index/detail/JS changes require coordination because they share files.
- The final phase depends on all prior functionality; no unchecked task is reported
  complete merely because the planning baseline passed.

## Project Structure

### Documentation Produced by This Planning Step

```text
specs\001-evidence-tagging-review\
  spec.md
  plan.md
  research.md
  data-model.md
  quickstart.md
  contracts\web.md
  checkpoints\spec-to-plan.yaml
  checkpoints\plan-to-tasks.yaml
  checklists\requirements.md
```

### Planned Source and Tests

```text
src\main\java\com\photoalbum\
  PhotoAlbumApplication.java
  config\SecurityConfig.java
  controller\HomeController.java
  controller\DetailController.java
  controller\PhotoFileController.java       (existing image contract; no new metadata)
  model\Photo.java
  model\EvidenceTags.java                  (new value, not entity)
  model\ReviewOutcome.java                 (new typed outcome)
  repository\PhotoRepository.java
  service\PhotoService.java
  service\impl\PhotoServiceImpl.java
src\main\resources\
  application.properties
  application-docker.properties
  templates\index.html
  templates\detail.html
  static\js\upload.js
  static\css\site.css
src\test\java\com\photoalbum\
  PhotoAlbumApplicationTests.java          (preserve)
  PhotoServiceImplTests.java               (new)
  PhotoRepositoryTests.java                (new)
  PhotoReviewConcurrencyTests.java         (new)
  PhotoWebTests.java                       (new)
src\test\resources\application-test.properties
```

Keep the Maven module and package boundaries; do not generate another application,
frontend, Review aggregate, migration tool or external dependency. The installed
`.specify` scripts have no agent-context update script; update only the plan link between
the existing SPECKIT markers in `.github/copilot-instructions.md`, preserving other text.

## Testing Strategy

**appType**: Server-rendered Thymeleaf HTML with vanilla JS and multipart JSON upload.

**Critical journeys**: old untagged upload/gallery/detail/delete; tagged multi-file
upload and validation; staff-only unit filter/reset; one-time review with trusted account
and UTC time; concurrent review/delete and replacement; anonymous non-disclosure.

**primaryValidationStack**: JUnit 5 + Mockito service tests; Boot Test + MockMvc with real
security/templates; JPA tests against H2 and an isolated copy on the already used Oracle;
existing integrated-browser/Playwright tooling for rendered flows, keyboard and focus.
Do not install a JS test framework, add a browser dependency or provision an external service.

### Capability Matrix and Observed Planning Environment

| Axis | Primary / prerequisite | Current evidence and scoped alternative | Remaining gap |
|------|------------------------|-----------------------------------------|---------------|
| Unit/MVC | Existing Maven/JDK/dependencies | Maven 3.6.3, host Java 17 available; baseline `mvn -q test`: 1 passed, 0 failed/errors/skipped, exit 0 | New tests not written; host result is not Java 8 certification |
| Real DB | Existing local Oracle or current Compose Oracle; Docker if Compose used | Docker absent from PATH; H2 available from existing test dependency | Oracle native SQL, DDL/CHAR semantics, real concurrency and rollback require an isolated Oracle rehearsal |
| Browser | Existing integrated-browser/Playwright tools and a running test app | Node 22.24.0 available; browser tools discovered; workspace Playwright module absent and not installed | Browser launch/rendering not exercised in planning; no package installation authorised |
| Browser fallback | If integrated browser execution actually fails, record exact failure | MockMvc plus manual keyboard/contrast checks | JavaScript execution and rendered focus/contrast cannot be certified by MockMvc alone |

Evaluate DB and browser capabilities independently. Docker absence does not justify
omitting browser checks, and browser absence does not justify dropping Oracle checks.
Do not introduce a new service to bypass a missing prerequisite. Record blocked evidence
and require human acceptance/remediation before merge rather than calling fallback parity.

### JUnit Infrastructure and Focused Cases

- **Service unit tests**: Instantiate `PhotoServiceImpl` with Mockito `PhotoRepository`
  and fixed Clock; existing test dependencies suffice. Scope/clear synthetic SecurityContext
  per test. Use small in-memory image fixtures, never real learner evidence.
- **Tagged upload**: absent/independent tags, per-file success, no save on invalid tags,
  learner length 64/65, unit 0/1/32/33, Unicode-aware trim/count, literal punctuation and
  case-preserved learner IDs. Do not write tests that only check getters.
- **Moderation**: comment 0/1/500/501 after trim, supplementary characters, trusted username,
  fixed UTC timestamp, forbidden caller, success/conflict/missing/partial triple and
  database failure. Verify no entity/BLOB save in the guarded review command.
- **Unit filtering**: same shared validation, blank-to-existing query, allowed unknown
  code, literal `%`/`_`, case-insensitive exact result and no silent failure fallback.
- **Repository tests**: `@DataJpaTest`/existing H2 config for entity hydration and guarded
  DML; test the actual native Photo-returning query methods rather than only stubs. Repeat
  on Oracle with database replacement disabled. H2 Oracle mode, if needed, remains a
  documented compatibility aid, not an Oracle replacement.
- **Concurrency tests**: separate committed transactions and connections, two worker
  threads with a barrier; one review result succeeds and the other conflicts. Also
  exercise update/delete ordering, forced rollback, post-review stale entity save and
  preservation of original BLOB bytes. Single-threaded mocks do not prove this.
- **MVC tests**: `@SpringBootTest` + `@AutoConfigureMockMvc`, real security/filter chain and
  templates; build Basic headers from synthetic test credentials. Obtain CSRF cookie/token
  from a GET and send it on review POSTs; no `spring-security-test` addition required.
  Capture HTML/body/headers for anonymous evidence-data absence and error feedback.
- **Test bases**: no new abstract base hierarchy; keep focused setup/helpers in each
  test class, retain the current context-load smoke test and add the four files above.

**External dependency strategy**: repository mocked for service units; isolated H2 for
standard integration tests; existing Oracle for dialect/DDL checks; in-memory multipart
bytes instead of real filesystem evidence. No broker/cache/remote API or mock server.
UI/upload contracts are exercised through MockMvc and actual JSON/HTML, not separate services.

**Legacy test assets**: one discovered JUnit context-load test; preserve unchanged.
No legacy E2E suite was discovered, so there is no rewrite/discard decision or claim of
pre-existing flow coverage.

**Test data strategy**: synthetic opaque learner IDs/unit codes, UUID photos and tiny
generated images. Transaction rollback for single-transaction tests; explicit cleanup of
only test-owned IDs for concurrency tests. Never use blanket deletion on a shared DB.
Performance data belongs only in an isolated schema and is cleaned up by its own IDs.

**Acceptance**: all 19 requirements and SC-001 through SC-008 covered; canonical
`mvn test` exit 0; new/old failures resolved; Java 8 pass; Oracle expansion/restart/rollback
and BLOB preservation evidenced; anonymous access does not leak metadata; WCAG 2.2 AA
checks and declared-environment 95th-percentile timing recorded. All results remain pending
apart from the unchanged one-test host baseline noted above.

## Requirement Mapping

Implementation evidence below is planned, not an assertion that these files exist yet.

| REQ ID | Description | Plan Items | Planned Implementation Evidence |
|--------|-------------|------------|---------------------------------|
| REQ-001 | Preserve five URLs and existing flows | 1.1, 1.2, 3.1, 6.2, 7.1 | Existing controllers, PhotoWebTests, profile/runbook checks |
| REQ-002 | Independent optional tags | 2.1, 4.1 | Photo, EvidenceTags, upload overload, PhotoServiceImplTests |
| REQ-003 | Tags only on successful file saves | 2.1, 4.1 | HomeController, PhotoServiceImpl, upload/service tests |
| REQ-004 | Trim, learner case and exact unit comparison | 2.1, 4.1, 6.1 | EvidenceTags, PhotoRepository, service/repository tests |
| REQ-005 | Tag/filter limits and no invalid saves | 2.1, 4.1, 6.1 | EvidenceTags, preflight upload, boundary tests |
| REQ-006 | Staff detail tag display | 4.2 | detail.html, PhotoWebTests |
| REQ-007 | Staff exact unit filter and ordering | 6.1, 6.2 | PhotoRepository, service, HomeController, index.html |
| REQ-008 | Reset/unfiltered and explicit empty state | 6.1, 6.2 | HomeController, index.html, PhotoWebTests |
| REQ-009 | New/old items Unreviewed by default | 1.2, 2.1, 3.1, 5.1 | Nullable mappings, derived state, lifecycle tests |
| REQ-010 | Review and comment limit | 5.1, 5.2 | Review service/controller, detail form, boundary tests |
| REQ-011 | Atomic trusted attribution and time | 2.1, 5.1, 5.2 | Guarded repository update, fixed Clock tests, ignored request fields |
| REQ-012 | Staff review status/details with timezone | 5.2 | index/detail templates, UTC rendering, PhotoWebTests |
| REQ-013 | Single review; no silent overwrite | 2.1, 5.1 | Guarded DML, ReviewOutcome, real concurrency/rollback tests |
| REQ-014 | Existing administrator only | 2.2, 5.1, 5.2 | SecurityConfig, service guard, trusted context, auth tests |
| REQ-015 | Staff-only metadata/filtering | 2.2, 4.2, 5.2, 6.1, 6.2 | SecurityConfig, explicit model/JSON mapping, cache headers, leak tests |
| REQ-016 | Pseudonymous learner IDs only | 2.2, 4.1, 4.2, 7.1 | EvidenceTags, labels/guidance, no content logs/names model, human review |
| REQ-017 | WCAG 2.2 AA changed UI | 4.2, 5.2, 6.2, 7.1 | Templates, JS/CSS, keyboard/focus/contrast evidence |
| REQ-018 | Accessible explicit validation/save errors | 2.2, 4.1, 4.2, 5.1, 5.2, 6.1, 6.2 | Field errors, typed outcomes, controllers, MVC/error tests |
| REQ-019 | Delete review with photo; new replacement | 1.2, 2.1, 3.1, 5.1, 7.1 | Same-row model, transactional deletion, replacement/rollback tests |

All 19 requirements map to plan items; all 12 items map to the 24 unchecked planning
tasks above and the 41 detailed execution tasks in [tasks.md](tasks.md).
Machine-readable coverage is in `checkpoints/spec-to-plan.yaml`; the current execution
mapping is in `checkpoints/plan-to-tasks.yaml`.

## Complexity Tracking

No constitution exception requested. Separate Review storage, new frameworks, external
services, history retention and global security redesign are deliberately excluded.
The narrowly scoped review CSRF rule, native projection updates and runtime DDL change are
directly required by the new command, mapped fields and preservation constraint.
