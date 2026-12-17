<!-- markdownlint-disable-file -->
# RPI Changes: Filter the gallery by unit code

## Metadata

* Task ID: filter-gallery-by-unit-code
* Related plan: [.copilot-tracking/plans/2026-12-16/filter-gallery-by-unit-code-plan.md](../../plans/2026-12-16/filter-gallery-by-unit-code-plan.md)
* Implementation date: 2026-12-16
* Direct authorization: user requested execution of P01 of the approved plan, then stop.

## Execution Status

* Status: Complete for the declared P01 invocation; the overall unit-filter slice remains partial.
* Declared invocation scope: P01 only, including P01-T01 and P01-T02.
* Completed scope markers: P01, P01-T01, P01-T02.
* All remaining active-plan markers: P02/P02-T01/P02-T02, P03/P03-T01/P03-T02 and P04/P04-T01/P04-T02 are outside this invocation and remain unchecked.
* Status basis: legacy journeys and unit persistence/normalization foundation implemented; focused and full isolated Maven suites pass. Stop without starting subsequent phases.

## Execution Summary

Delivered legacy URL characterization and the nullable unit/normalization foundation.
No gallery filter, tagged-upload integration, new permissions, UI changes or live schema
operations were implemented. No new framework or dependency was added.

## Completed Work

### P01-T01: Real legacy photo journeys are characterized

* Files: [src/test/java/com/photoalbum/PhotoWebTests.java](../../../src/test/java/com/photoalbum/PhotoWebTests.java), [src/test/resources/application-test.properties](../../../src/test/resources/application-test.properties).
* Behavior: nine tests execute the real MVC/templates, security chain, service and isolated H2 repository. They cover all five original URLs, public reads, authenticated upload/delete, rejected anonymous/invalid credentials, mixed-success file-only JSON, original image data/headers, missing-item behavior, delete feedback, gallery ordering and global previous/next.
* Validation: `mvn -q "-Dtest=PhotoWebTests" test`, exit 0; 9 tests, 0 failures/errors/skips on host Java 17 and H2 Oracle mode. Existing context test retained. Test-only SQL compatibility is not production Oracle evidence.

### P01-T02: Nullable units normalize and hydrate without changing legacy contracts

* Files: [src/main/java/com/photoalbum/model/EvidenceTags.java](../../../src/main/java/com/photoalbum/model/EvidenceTags.java), [src/main/java/com/photoalbum/model/Photo.java](../../../src/main/java/com/photoalbum/model/Photo.java), [src/main/java/com/photoalbum/repository/PhotoRepository.java](../../../src/main/java/com/photoalbum/repository/PhotoRepository.java).
* Behavior: immutable unit-only value with reusable Java 8 Unicode-edge trim, blank-to-null and 32-code-point limit; preserve case/internal whitespace/punctuation and reject rather than truncate, with no input in the error. Photo's setter reuses normalization; the nullable mapping explicitly uses `VARCHAR2(32 CHAR)`. No unit enters Photo's log representation.
* Compatibility: all five native Photo projections include the new mapped column; the statistics projection remains twelve columns. Existing constructors, UUID/BLOB/metadata/timestamps and upload service API are unchanged. No learner/review field or filter query was added.
* Schema safeguards: [src/main/resources/application.properties](../../../src/main/resources/application.properties) and [src/main/resources/application-docker.properties](../../../src/main/resources/application-docker.properties) now use `update` plus halt-on-DDL-error; isolated tests retain `create-drop`.
* Tests: [src/test/java/com/photoalbum/EvidenceTagsTests.java](../../../src/test/java/com/photoalbum/EvidenceTagsTests.java), [src/test/java/com/photoalbum/PhotoServiceImplTests.java](../../../src/test/java/com/photoalbum/PhotoServiceImplTests.java), [src/test/java/com/photoalbum/PhotoRepositoryTests.java](../../../src/test/java/com/photoalbum/PhotoRepositoryTests.java). Cover missing/Unicode-blank values, trim/literals, 1/32/33 and supplementary code points, legacy upload bytes/metadata/null unit, actual native hydration after flush/clear, legacy-column-only INSERT, multibyte BMP storage and unchanged statistics.
* Documentation: [README.md](../../../README.md) and [specs/001-evidence-tagging-review/data-model.md](../../../specs/001-evidence-tagging-review/data-model.md) distinguish this one-column foundation from the deferred full feature and document backup, isolated rehearsal, effective update/halt settings, restart and old-artifact rollback with `none` before startup; no automatic contraction.
* Validation: new tests first failed to compile because the planned class/accessors did not exist, then passed after implementation. Focused suite: 28 tests; full `mvn -q test`: 29 tests; both exit 0 with no failures/errors/skips on Java 17/H2. Oracle deployment/restart/rollback and Java 8 runtime execution remain required later, not passed here.

## Implementation-Time Plan Updates

* P01 implementation is now directly authorized in this session. The earlier before-implementation stop is superseded only for P01; P02-P04 remain unstarted.

### Isolated H2 compatibility is required for actual legacy-flow coverage

* Affected task: P01-T01; no product behavior or framework change.
* Evidence: the first real web run exposed existing Oracle `SYSTIMESTAMP` DDL failing under default H2, leaving no PHOTOS table. The original context-load test passed despite that DDL warning.
* Local implementation judgment: enable H2 Oracle compatibility mode in the test profile and web test database; retain isolated create-drop, add halt-on-DDL-error so future context success cannot conceal failed schema creation.
* This is not Oracle certification and changes no runtime database.

### Oracle character semantics are explicit, not session-dependent

* Affected task: P01-T02; within the approved character-limit requirement.
* Oracle's [official VARCHAR2 documentation](https://docs.oracle.com/en/database/oracle/oracle-database/21/sqlrf/Data-Types.html#GUID-0DC7FFAA-F03F-4448-8487-F2592496A510) defines `CHAR` length semantics as database-character-set code points rather than bytes. The mapping explicitly requests `VARCHAR2(32 CHAR)` instead of relying on `NLS_LENGTH_SEMANTICS`.
* The database charset must represent the permitted Unicode input (AL32UTF8 for the full range). H2 multibyte BMP storage plus Java supplementary normalization do not establish Oracle supplementary storage. Actual Oracle charset/column semantics/round trips remain P04 evidence; no live/shared database was accessed.
* Later task guidance names `EvidenceTags.normalizeUnitCode(String)` and its constructor/getter so P02/P03 reuse the implemented helper without duplicating validation or implying that their service/UI work is done.

## Business Alignment

* None

## Validation Record

| Check | Scope | Status | Evidence or reason |
|---|---|---|---|
| `mvn --version`; `mvn -q test` | P01-T01 baseline | Passed | Maven 3.6.3, Microsoft Java 17.0.21.1; exit 0; 1 test, 0 failures/errors/skips; H2 only. Not Java 8 certification |
| `mvn -q "-Dtest=PhotoWebTests" test`, final characterization | P01-T01 | Passed | Exit 0; 9 tests, 0 failures/errors/skips; real application components, test-only H2 Oracle mode |
| `mvn -q "-Dtest=PhotoWebTests" test`, first run | P01-T01 | Failed | Exit 1; 9 tests, 2 failures, 6 errors, 0 skips; existing Oracle DDL requires H2 Oracle mode, addressed in test settings |
| Same selector, Oracle-mode rerun | P01-T01 | Failed | Exit 1; 9 tests, 1 failure, 0 errors/skips; assertion corrected to accept existing image/png MIME type with the current UTF-8 charset suffix, without changing production behavior |
| `mvn -q "-Dtest=EvidenceTagsTests,PhotoServiceImplTests,PhotoRepositoryTests" test`, red | P01-T02 | Failed | Expected exit 1 during test compilation: missing EvidenceTags and Photo unit accessors; no assertions executed. Observed before production implementation |
| `mvn -q "-Dtest=EvidenceTagsTests,PhotoServiceImplTests,PhotoRepositoryTests,PhotoWebTests" test`, green | P01 | Passed | Exit 0; 28 tests, 0 failures/errors/skips: 9 normalization, 9 repository, 1 service, 9 web |
| `mvn -q test` | P01 complete suite | Passed | Exit 0; 29 tests, 0 failures/errors/skips, including original context-load test; Microsoft Java 17.0.21.1, H2 Oracle mode |
| `git diff --check` | Tracked P01 changes | Passed | Final exit 0 after removing one Markdown trailing-space error; no source changes after the complete suite |
| Java 8 runtime; Oracle expansion/restart/rollback; browser/filter/timing acceptance | Later P04 gates | Skipped | Not claimed by this bounded P01 run; no live/shared schema, application server or browser was started |

Database-backed runs used process-local test settings: active `test` profile, H2
in-memory Oracle-mode URL/driver/dialect, `sa` with empty test password, `create-drop`
and synthetic test administrator credentials. They did not use runtime Oracle settings.

## Pre-Review Reconciliation

* Plan markers and task-local context: P01 and both tasks complete; P02-P04 remain unchecked.
* Completed-work entries, migration/rollback notes and handoff prose: reconciled for P01.
* Validation: focused and full Maven results recorded; Oracle/Java 8/browser/timing evidence remains explicitly outside this invocation. No merge or full-feature readiness claim.
* Blockers: none for the completed P01 scope; no new out-of-scope work discovered.
* Review readiness: ready for a bounded P01 code review if requested, not reviewed. Full-slice acceptance and human spec/PR review remain pending. No automatic Review.

## Blockers

* None established.

## Remaining Work

* No remaining P01 implementation work.
* P02 private exact-unit filtering, P03 tagged uploads/filter-safe refresh and P04 full acceptance/signoff remain unstarted and intentionally excluded from this invocation.

## Follow-Up Items

Canonical plan list: [.copilot-tracking/plans/2026-12-16/filter-gallery-by-unit-code-plan.md](../../plans/2026-12-16/filter-gallery-by-unit-code-plan.md), `## Follow-Up Items`

* None

## Return-to-Caller State

* Implementation execution status: Complete for P01 only.
* Declared scope: P01 only.
* Continuation owner: user; stopped at the requested P01 boundary.
* Review readiness or no-handoff reason: bounded P01 code review can be requested explicitly; no automatic review or subsequent implementation phase was authorized.
