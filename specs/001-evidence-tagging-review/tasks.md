# Tasks: Evidence Tagging and Moderation Review

**Input**: [plan.md](plan.md), [spec.md](spec.md), [research.md](research.md),
[data-model.md](data-model.md), [contracts/web.md](contracts/web.md) and
[quickstart.md](quickstart.md).

**Governance**: [Repository constitution](../../.specify/memory/constitution.md).
Spec and plan remain drafts pending human approval. T001-T012 are implemented with
isolated H2/Java 17 evidence recorded in [quickstart.md](quickstart.md); later tasks
remain unstarted. Java 8/Oracle release gates and human approvals remain pending.

**Execution authority**: Use this checklist during implementation. Its T001-T041 IDs
are scoped to this file, not the earlier 24 planning-task IDs in `plan.md`.
The mapping at the end connects these tasks to the plan's stable item IDs.

**Tests**: Existing JUnit 5, Mockito, Spring Boot Test, MockMvc and H2 only. Write the
specified tests before the corresponding implementation, observe the expected failure,
then require the focused tests to pass before completing implementation. Record command,
exit code and pass/fail/skip counts. Keep every new JUnit class discoverable by
`mvn test`; preserve `PhotoAlbumApplicationTests`. Do not add a framework, test
dependency, external service, separate Review entity or account system.

**[P]** means independent file authoring after the listed phase prerequisites, not
permission to run conflicting Maven processes or edit a shared test class concurrently.
Run Maven suites serially in one checkout; isolate all runtime/database fixtures.

## Phase 1: Setup

**Goal**: Establish a reproducible baseline without changing application behaviour.

- [x] T001 Record `mvn --version` and `mvn test` results and the five existing URL contracts in `specs\001-evidence-tagging-review\quickstart.md`; identify the actual JDK, isolated H2 test profile, Oracle/browser availability and missing capabilities without installing dependencies or claiming Java 8/Oracle coverage from the existing context test.

**Checkpoint**: Baseline is recorded and understood. A pre-existing failure is reported
explicitly rather than silently treated as a successful baseline.

## Phase 2: Foundational Data and Access Boundaries

**Goal**: Establish safe persistence and staff-only boundaries before any story changes.
Depends on Phase 1; complete T002-T008 before starting a story.

- [x] T002 [P] Replace runtime `ddl-auto=create` with `update` and enable `spring.jpa.properties.hibernate.hbm2ddl.halt_on_error=true` in `src\main\resources\application.properties` and `src\main\resources\application-docker.properties`; retain isolated test `create-drop` in `src\test\resources\application-test.properties` and follow the existing backup/rollback runbook rather than running DDL now.
- [x] T003 [P] Add JPA hydration and legacy-null-state tests in `src\test\java\com\photoalbum\PhotoRepositoryTests.java` using the test profile; cover all five Photo-returning native queries, original bytes/metadata/IDs and the unchanged `findPhotosWithStatistics` array shape, plus complete versus partial review triples.
- [x] T004 Add nullable `learnerId` (64), `unitCode` (32), `reviewComment` (500), `reviewedBy` (255) and UTC `reviewedAt` mappings to `src\main\java\com\photoalbum\model\Photo.java` per `data-model.md`; mark review columns `updatable=false`, derive state from a valid complete triple and surface partial triples as integrity errors without changing existing fields or upload timestamps.
- [x] T005 Extend the explicit column lists in `findAllOrderByUploadedAtDesc`, `findPhotosUploadedBefore`, `findPhotosUploadedAfter`, `findPhotosByUploadMonth` and `findPhotosWithPagination` in `src\main\java\com\photoalbum\repository\PhotoRepository.java` with all five new columns; preserve ordering, Oracle SQL, pagination/navigation and statistics shape, and make T003 pass.
- [x] T006 [P] Add real-filter-chain access/CSRF tests in `src\test\java\com\photoalbum\PhotoWebTests.java` using `@SpringBootTest`, `@AutoConfigureMockMvc` and synthetic Basic credentials; cover public original GETs, ADMIN-only presence of `unitCode` including blank, review POST denials, token rejection before authentication and unchanged upload/delete token exemptions without adding `spring-security-test`.
- [x] T007 Extend `src\main\java\com\photoalbum\config\SecurityConfig.java` with ADMIN matchers for the filter parameter and new review POST and a `CookieCsrfTokenRepository` matcher protecting only review POSTs; preserve stateless HTTP Basic, environment-sourced credentials and existing upload/delete authentication, and make T006 pass.
- [x] T008 Add server-derived `canViewEvidence` model flags and `Cache-Control: private, no-store` plus `Vary: Authorization, Cookie` handling for `src\main\java\com\photoalbum\controller\HomeController.java` and `src\main\java\com\photoalbum\controller\DetailController.java`; never trust a request flag or serialize Photo wholesale, and extend `src\test\java\com\photoalbum\PhotoWebTests.java` for the shared privacy/cache boundary. Implemented once in shared `EvidenceViewAdvice`, scoped to those two controllers.

**Ordering**: T002, T003 and T006 can be authored independently. T004 precedes T005;
T003 passes after T004-T005. T007 follows its T006 tests. T008 follows T007 and
extends the same web test file serially. Successful review/filter behaviour is tested
in its owning story; do not add a temporary endpoint to make foundational tests pass.

**Checkpoint**: Existing smoke test and foundational tests pass; old rows still hydrate
with null new fields; no public access is removed and no runtime profile recreates data.
This checkpoint is not a claim that the new stories are implemented.

## Phase 3: US1 - Keep Existing Photo Journeys Working (P1, Preservation MVP)

**Goal**: Preserve upload, gallery, detail, image delivery and delete, including old clients.

**Independent test**: Use an existing untagged fixture and a new upload without tags.
Exercise `GET /`, `POST /upload`, `GET /detail/{id}`,
`POST /detail/{id}/delete` and `GET /photo/{id}`, mixed valid/invalid uploads,
missing IDs and public/authenticated boundaries. Seed review fields directly in an
isolated fixture to test deletion without depending on US3.

### Tests

- [x] T009 [P] [US1] Add untagged-upload and delete service regression cases in `src\test\java\com\photoalbum\PhotoServiceImplTests.java`; cover existing file validation, persisted BLOB/UUID/original metadata, failed-file outcomes, missing deletion and propagated delete failure without requiring new tags or reviews.
- [x] T010 [P] [US1] Extend `src\test\java\com\photoalbum\PhotoWebTests.java` with the five original URL/method contracts, current upload JSON keys and per-file outcomes, original detail/global navigation, missing-detail redirect, missing-image 404 and delete redirect/flash feedback for authenticated and anonymous callers.

### Integration

- [x] T011 [US1] Add committed deletion/rollback and replacement-upload integration cases in `src\test\java\com\photoalbum\PhotoRepositoryTests.java` and `src\test\java\com\photoalbum\PhotoReviewConcurrencyTests.java`; prove deleting a seeded reviewed row removes its triple, rollback preserves a surviving row/review and a same-filename/content upload has a fresh UUID/null review, repairing only foundation-caused regressions in `src\main\java\com\photoalbum\service\impl\PhotoServiceImpl.java` or `src\main\java\com\photoalbum\controller\DetailController.java`.
- [x] T012 [US1] Run `mvn "-Dtest=PhotoServiceImplTests,PhotoRepositoryTests,PhotoReviewConcurrencyTests,PhotoWebTests,PhotoAlbumApplicationTests" test` and record the US1 URL/lifecycle results in `specs\001-evidence-tagging-review\quickstart.md`; retain old service signatures, per-file transaction boundaries and existing production code where the regression checks already pass.

**Checkpoint**: US1 passes independently. Tags, filtering or a completed review are
never prerequisites for old flows. This is the suggested preservation MVP, not delivery
of all requested evidence-management functionality.

## Phase 4: US2 - Tag Coursework Evidence During Upload (P1)

**Goal**: Staff can optionally tag each successful file with a pseudonymous learner ID
and/or a unit code, and see the saved values privately.

**Independent test**: Upload with both tags, either alone and neither; mix valid/invalid
files and reopen successful items. Check learner lengths 64/65 and units 0/1/32/33 after
Unicode-aware trim, including punctuation, internal spaces and supplementary characters.
An invalid tag rejects the whole submission before any file save.

### Tests

- [ ] T013 [P] [US2] Add tagged-upload JUnit/Mockito cases in `src\test\java\com\photoalbum\PhotoServiceImplTests.java` for optional/independent tags, Unicode whitespace/code-point boundaries, learner case preservation, free-text unit acceptance, invalid direct-service inputs and no repository save on invalid tags; retain untagged compatibility.
- [ ] T014 [P] [US2] Extend `src\test\java\com\photoalbum\PhotoWebTests.java` for request-wide tag preflight before the file loop, shared tags only on successful saves, unchanged old JSON fields, HTTP 400 field errors, staff-only escaped detail values and absence of metadata in anonymous HTML/JSON/image headers.

### Implementation

- [ ] T015 [US2] Create immutable `src\main\java\com\photoalbum\model\EvidenceTags.java` with shared Java 8 Unicode-aware trim/code-point validation, blank-to-null values, learner maximum 64 and unit maximum 32; preserve learner case and impose no unit format/catalogue check beyond length, exposing the same unit normaliser for US4.
- [ ] T016 [US2] Add a tagged-upload overload in `src\main\java\com\photoalbum\service\PhotoService.java` and `src\main\java\com\photoalbum\service\impl\PhotoServiceImpl.java`; delegate the old signature with empty tags, validate before existing broad upload catches, set tags only on new successful photos, initialise review fields null and preserve one transactional service call per file.
- [ ] T017 [US2] Extend `src\main\java\com\photoalbum\controller\HomeController.java` with optional multipart `learnerId`/`unitCode`, preflight both before any save, HTTP 400 `fieldErrors` and explicit ADMIN-only response mapping; retain `success`, `uploadedPhotos`, `failedUploads` and existing per-file failure behaviour without binding arbitrary Photo fields.
- [ ] T018 [US2] Add staff-only labelled tag fields/help and escaped detail values in `src\main\resources\templates\index.html` and `src\main\resources\templates\detail.html`, plus the `/?unitCode=` staff-entry link; update `src\main\resources\static\js\upload.js` and `src\main\resources\static\css\site.css` to read/validate tags before automatic select/drop upload, support keyboard file selection, preserve retry input and use safe text nodes/accessible field feedback instead of touched raw HTML interpolation.
- [ ] T019 [US2] Run the affected JUnit classes and browser tagged/untagged/mixed-upload journeys, including keyboard error recovery and anonymous page-source checks, and record results in `specs\001-evidence-tagging-review\quickstart.md`; ensure client validation uses code points and does not reject a valid server-length value through UTF-16-based limits.

**Checkpoint**: Tags persist after reopen, old uploads work, all tag boundaries pass,
learner-name collection is not introduced and public responses disclose no new metadata.
Free text is not an automatic name detector: staff guidance must prohibit learner names.

## Phase 5: US3 - Record a Moderation Review (P1)

**Goal**: Only the existing administrator can save one complete review with trusted
account attribution and system-recorded UTC time.

**Independent test**: Seed an untagged Unreviewed item; authenticate directly through
the protected staff-entry URL if US2 UI is not present. Submit comments of 0/1/500/501
code points after trim, reopen, retry, forge attribution and race two submissions.
Reviewing does not depend on tags, filtering or individual reviewer accounts.

### Tests

- [ ] T020 [P] [US3] Add review-service JUnit/Mockito tests in `src\test\java\com\photoalbum\PhotoServiceImplTests.java` with a fixed Clock and cleaned-up SecurityContext; cover ADMIN versus anonymous/non-admin, trusted username bounds, trimmed 0/1/500/501 comments, Unicode, forged inputs, guarded-update row counts, missing/already-reviewed/partial states and propagated storage failure without BLOB/entity save.
- [ ] T021 [P] [US3] Extend `src\test\java\com\photoalbum\PhotoWebTests.java` for real Basic auth and GET-derived CSRF cookie/token round trips, success redirect, invalid comment 400, missing item 404, already-reviewed 409, integrity/storage 500, missing/invalid-token 403, ignored spoofed reviewer/time, UTC output and no anonymous/cache leakage.
- [ ] T022 [P] [US3] Extend `src\test\java\com\photoalbum\PhotoReviewConcurrencyTests.java` with separate committed worker transactions/connections and barriers; prove exactly one concurrent first review wins, no mixed triple, no stale entity-save overwrite, rollback/commit-failure propagation, review/delete ordering, missing-item non-recreation and unchanged BLOB bytes using actual repository SQL.

### Implementation

- [ ] T023 [US3] Add the bound native guarded review update to `src\main\java\com\photoalbum\repository\PhotoRepository.java` using `@Modifying(flushAutomatically=true, clearAutomatically=true)`; set only comment/reviewer/time where all three are null, return the affected-row count and never use check-then-unconditional-save or mutate the BLOB.
- [ ] T024 [US3] Add a `Clock.systemUTC()` bean in `src\main\java\com\photoalbum\PhotoAlbumApplication.java`, create `src\main\java\com\photoalbum\model\ReviewOutcome.java` and implement a short transactional review command in `src\main\java\com\photoalbum\service\PhotoService.java` and `src\main\java\com\photoalbum\service\impl\PhotoServiceImpl.java`; enforce ADMIN/trusted username, trimmed 1-500 code points and UTC `LocalDateTime`, distinguish zero-row missing/conflict by a fresh read, and surface partial triples/database failure without a success fallback.
- [ ] T025 [US3] Add `POST /detail/{id}/review` to `src\main\java\com\photoalbum\controller\DetailController.java` accepting only comment as business input; map the specified 302/400/404/409/500 outcomes, retain attempted input and original detail/navigation model on validation errors, provide accessible missing-item feedback and preserve old GET/delete URLs and shared staff/cache guards.
- [ ] T026 [US3] Add staff-only Reviewed/Unreviewed text and the escaped review form/details to `src\main\resources\templates\detail.html` and `src\main\resources\templates\index.html`; include the hidden cookie-backed CSRF token, ISO UTC time with visible timezone, generic success/error feedback and focus/contrast rules in `src\main\resources\static\css\site.css`, with no edit/reopen/history controls.
- [ ] T027 [US3] Run review service/repository/concurrency/MVC tests and rendered keyboard/form/reload journeys, recording results and the account-level attribution limitation in `specs\001-evidence-tagging-review\quickstart.md`; distinguish a CSRF 403 preceding authentication from an authentication challenge and do not claim H2 proves Oracle locking.

**Checkpoint**: One immutable review persists while the photo exists, only a trusted
ADMIN can create it, and failed/duplicate/unauthorised requests cannot alter it.
Deleted evidence has no separate audit; a new upload inherits no review.

## Phase 6: US4 - Find Evidence for a Unit (P2)

**Goal**: Staff can apply/clear an exact unit filter without changing gallery/detail URLs.
Depends on US2's shared normaliser and upload UI, not on review functionality.

**Independent test**: Seed two units and an untagged item. Verify trimmed,
case-insensitive exact matching, literal `%`/`_`, 1/32-character accepted and 33-character
rejected values, unknown versus invalid code, clear/reset, anonymous denial and old
global detail navigation. Upload a nonmatching item while filtering and keep results correct.

### Tests

- [ ] T028 [P] [US4] Add filter service tests in `src\test\java\com\photoalbum\PhotoServiceImplTests.java` for ADMIN permission, shared Unicode trim/length validation, blank-to-unfiltered behaviour, exact-query delegation, unknown valid codes and explicit propagated storage failure instead of a successful empty list.
- [ ] T029 [P] [US4] Extend `src\test\java\com\photoalbum\PhotoRepositoryTests.java` for actual unit-query results containing mixed-case units, internal spaces, punctuation, literal `%`/`_`, untagged photos and newest-first ordering; test all five mapped columns and declare Oracle collation/Unicode checks separately from H2.
- [ ] T030 [P] [US4] Extend `src\test\java\com\photoalbum\PhotoWebTests.java` for active filter/apply/clear, full-gallery reset, empty-state versus HTTP 400 invalid input, explicit HTTP 500 repository failure, anonymous query-parameter denial/no count disclosure, unchanged global detail navigation and private cache headers.

### Implementation

- [ ] T031 [US4] Add a bound `UPPER(UNIT_CODE)=UPPER(:unitCode)` native query with all mapped columns and existing descending order in `src\main\java\com\photoalbum\repository\PhotoRepository.java`; add the ADMIN-protected filter method to `src\main\java\com\photoalbum\service\PhotoService.java` and `src\main\java\com\photoalbum\service\impl\PhotoServiceImpl.java`, reuse `EvidenceTags` normalisation and use the original query for blank values without `LIKE`, catalogue lookup or silent exception fallback.
- [ ] T032 [US4] Extend `src\main\java\com\photoalbum\controller\HomeController.java` to apply the optional staff filter, retain attempted/active values, return field-error 400 for overlong input and explicit error 500 on touched gallery/filter storage failure rather than an empty success; preserve the public parameter-free gallery and server-derived metadata visibility.
- [ ] T033 [US4] Add staff-only labelled apply/clear controls and distinct no-match/error feedback in `src\main\resources\templates\index.html`, with accessible focus/status styles in `src\main\resources\static\css\site.css`; update `src\main\resources\static\js\upload.js` to refresh the authoritative current filter after successful uploads and preserve generic feedback instead of blindly prepending nonmatching cards.
- [ ] T034 [US4] Run filter service/repository/MVC tests and browser apply/reset/nonmatching-upload/error journeys, and record matching/order/keyboard and unchanged navigation results in `specs\001-evidence-tagging-review\quickstart.md`.

**Checkpoint**: All and only exact matching items appear; clear restores all.
Blank remains valid, unknown codes produce no matches, invalid codes show an error,
anonymous filtering reveals nothing and upload feedback cannot corrupt the filtered view.

## Phase 7: Polish and Cross-Cutting Sign-Off

**Goal**: Close all constitution gates with evidence, not inferred compliance.
Depends on all four story checkpoints; T035 and T040 can begin independently then.

- [ ] T035 [P] Rehearse the forward/restart/rollback runbook on an isolated copy of the existing Oracle setup and record actual version, generated character semantics, nullable legacy values, counts/IDs/BLOB hashes/timestamps and results in `specs\001-evidence-tagging-review\data-model.md`; verify multilingual boundaries and that `SPRING_JPA_HIBERNATE_DDL_AUTO=none` is set before any old artifact starts, without running `create`, dropping the table or contracting columns without separate approval.
- [ ] T036 Run the four new JUnit classes and full `mvn test` on Java 8 and repeat native-query/concurrency/UTC-round-trip cases on the isolated expanded Oracle schema, recording exit codes/counts in `specs\001-evidence-tagging-review\quickstart.md`; disable test database replacement and explicitly override H2 URL/driver/dialect plus test `create-drop` with safe Oracle settings, clean only test-owned IDs and report missing Oracle/Java 8 capability as blocked evidence.
- [ ] T037 Verify all changed upload/filter/review UI in `src\main\resources\templates\index.html`, `src\main\resources\templates\detail.html`, `src\main\resources\static\js\upload.js` and `src\main\resources\static\css\site.css` against WCAG 2.2 AA with existing browser tooling and manual keyboard/focus/labels/error-announcement/contrast/reflow/target checks; record outcomes or precise browser gaps in `specs\001-evidence-tagging-review\quickstart.md` independently of Docker availability.
- [ ] T038 Measure at least 100 unit-filter and 100 genuine first-review confirmations against 1,000 synthetic items in an isolated schema and record environment, observations and the fraction within two seconds in `specs\001-evidence-tagging-review\quickstart.md`; require at least 95% for each action, exclude initial photo transfer and do not substitute duplicate-review conflicts for saves.
- [ ] T039 Review the changed model, service/controller logging, templates and configuration for pseudonymous-only learner fields, no name mappings/raw tag/comment logs, anonymous HTML/JSON/header/cache leaks and environment-only credentials; record results in `specs\001-evidence-tagging-review\quickstart.md` and correct only feature-related defects, using `src\main\java\com\photoalbum\model\Photo.java`, `src\main\java\com\photoalbum\config\SecurityConfig.java`, `.env.example` and `docker-compose.yml` as the concrete review boundaries without copying secrets or real learner evidence.
- [ ] T040 [P] Update `README.md` with optional tag/filter/review usage, free-text limits, pseudonymous-ID/no-learner-name guidance, shared-account attribution limits, canonical `mvn test` and links to `specs\001-evidence-tagging-review\data-model.md` and `specs\001-evidence-tagging-review\quickstart.md`; explain JPA `update`, migration/rollback safeguards and no new service/framework.
- [ ] T041 Obtain and record human approval of `specs\001-evidence-tagging-review\spec.md`, `specs\001-evidence-tagging-review\plan.md` and the implementation PR in the artifacts or linked PR discussion; include the migration/rollback links and test/accessibility/data/credential evidence, leaving approval pending and merge blocked until a human actually reviews.

**Checkpoint**: Existing/new automated tests are green, Oracle and Java 8 evidence is
present, changed UI meets applicable WCAG 2.2 AA, SC-001 through SC-008 are covered and
human approvals are recorded. An unavailable capability is a documented blocker/gap,
not a completed acceptance check. No deployment is requested by this checklist.

## Constitution Gates and Applicability

| Gate | Concrete tasks | Disposition |
|------|----------------|-------------|
| I. Existing behaviour/URLs | T001, T005, T009-T012, T014, T030-T034, T036 | All five original URL contracts and global navigation preserved |
| II. Existing architecture | T004-T008, T015-T018, T023-T026, T031-T033, T040 | Boot 2.7/Java 8, MVC/JPA/Thymeleaf retained; framework-adoption decision gate is inapplicable because no framework is added |
| III. Migration/rollback | T002, T004-T005, T035-T036, T040-T041 | Nullable JPA expansion with verified backup, restart and old-artifact DDL override |
| IV. WCAG 2.2 AA | T018-T019, T026-T027, T033-T034, T037 | Changed UI requires rendered/manual checks as well as HTML assertions |
| V. Learner data | T013-T018, T020-T027, T039-T040 | Opaque pseudonymous IDs; guidance forbids names in tags/comments; no automatic semantic name detector claimed |
| VI. Credentials | T006-T007, T035-T036, T039-T041 | Preserve environment inputs; synthetic fixtures only; no real values in evidence |
| VII. Automated tests | T001, T003, T006, T008-T014, T019-T022, T027-T030, T034, T036 | New service logic plus actual repository/MVC regressions; canonical `mvn test` remains required |
| VIII. Human review | T041 | Spec, plan and PR approval before merge; agent completion is not approval |

No separate review-history retention, learner directory, new identity service, new
infrastructure provisioning, migration framework or in-place replacement tasks apply:
they are explicitly out of scope. Same-row review deletion still requires lifecycle tests.

## Dependencies and Execution Order

### Story Completion Graph

```text
Phase 1 -> Phase 2 -> US1 (P1 preservation MVP) -----------+
                  -> US2 (P1 tagging) -> US4 (P2 filter) -+-> Phase 7 -> merge gate
                  -> US3 (P1 review) --------------------+
```

US1, US2 and US3 have no functional dependency on another story after the foundation.
US4 depends on US2 normalisation and upload UI. US3 can be tested on untagged fixtures;
US1 can seed a review triple rather than depend on the review endpoint.

This graph is functional dependency, **not** unrestricted parallel file ownership.
US1-US4 share `PhotoServiceImplTests.java`, `PhotoWebTests.java`, service/repository code
and templates; serialise edits to those files. Suggested execution is US1, then US2,
then US3, then US4 in the specification's priority/order.

### Task Prerequisites

| Group | Prerequisites / sequence |
|-------|--------------------------|
| Foundation | T001; author T002/T003/T006 independently, then T004 -> T005 and T006 -> T007 -> T008; finish every foundational task before a story |
| US1 | T009/T010 independent; T011 after their fixtures/contracts; T012 after T009-T011 |
| US2 | T013/T014 independent; T015 -> T016 -> T017 -> T018 -> T019; implementation must satisfy its preceding tests |
| US3 | T020/T021/T022 independent; T023 -> T024 -> T025 -> T026 -> T027; service commit/real concurrency and MVC tests must all pass |
| US4 | US2 complete; T028/T029/T030 independent; T031 -> T032 -> T033 -> T034 |
| Final | All stories; T035 before Oracle validation in T036; T037-T039 record separate sequential evidence in the shared quickstart; T040 independent README work; T041 after the evidence/docs are ready |

Do not run an old artifact before T035's rollback safeguards. Do not start the current
`create`-configured artifact against retained data while working through earlier tasks.
Database fixtures and schema rehearsals must not interfere with other users or schemas.

## Parallel Execution Examples

Each row gives a safe **authoring** batch after its prerequisites. No two listed tasks
in the same row edit the same file.

| Scope | Tasks to author together | Separate ownership |
|-------|--------------------------|--------------------|
| Foundation | T002, T003, T006 | Runtime properties; repository tests; web tests |
| US1 | T009, T010 | `src\test\java\com\photoalbum\PhotoServiceImplTests.java`; `src\test\java\com\photoalbum\PhotoWebTests.java` |
| US2 | T013, T014 | Service tests; web tests |
| US3 | T020, T021, T022 | Service tests; web tests; concurrency tests |
| US4 | T028, T029, T030 | Service tests; repository tests; web tests |
| Final | T035, T040 | Data-model rehearsal record; README usage |

Fifteen tasks carry `[P]`. Within the shared implementation files, favour small serial
increments over a false promise that whole stories can be edited in parallel.

## Plan and Requirement Traceability

### Plan Item to Execution Tasks

| Plan item | Scope | Tasks |
|-----------|-------|-------|
| 1.1 | Baseline and old web contracts | T001, T010 |
| 1.2 | Non-destructive schema and rollback | T002, T035 |
| 2.1 | Photo mappings and native hydration | T003-T005 |
| 2.2 | Shared staff/CSRF/cache boundaries | T006-T008 |
| 3.1 | Legacy service and lifecycle preservation | T009, T011-T012 |
| 4.1 | Tag validation/upload service and controller | T013, T015-T017 |
| 4.2 | Tag UI and private presentation | T014, T018-T019 |
| 5.1 | Trusted atomic review command/concurrency | T020, T022-T024 |
| 5.2 | Review HTTP/form/privacy behaviour | T021, T025-T027 |
| 6.1 | Validated exact unit query/service | T028-T029, T031 |
| 6.2 | Gallery/filter/upload integration | T030, T032-T034 |
| 7.1 | Full validation, documentation and approval | T036-T041 |

The shared model fields remain foundational; the story-specific `EvidenceTags` value,
review outcome/guarded command and filter query are created in their earliest owning
stories. This refines, rather than expands, the plan's 24 coarse planning tasks.

### Requirement Coverage

| Requirement | Execution tasks proving coverage |
|-------------|----------------------------------|
| REQ-001 | T001-T012, T014, T030-T036 |
| REQ-002 | T004, T013-T019 |
| REQ-003 | T013-T014, T016-T019 |
| REQ-004 | T013, T015-T019, T028-T034 |
| REQ-005 | T013-T019, T028-T034 |
| REQ-006 | T008, T014, T018-T019 |
| REQ-007 | T028-T034 |
| REQ-008 | T028-T034 |
| REQ-009 | T003-T005, T009-T012, T016, T020-T027, T035 |
| REQ-010 | T020-T021, T024-T027 |
| REQ-011 | T020-T027, T036 |
| REQ-012 | T021, T025-T027 |
| REQ-013 | T020-T025, T027, T036 |
| REQ-014 | T006-T008, T020-T027, T039 |
| REQ-015 | T006-T008, T010, T014, T017-T019, T021, T025-T034, T039 |
| REQ-016 | T013-T019, T039-T041 |
| REQ-017 | T018-T019, T026-T027, T033-T034, T037 |
| REQ-018 | T006-T008, T013-T034, T037, T039 |
| REQ-019 | T004-T005, T009-T012, T016, T020-T027, T035-T036 |

## Implementation Strategy

1. Complete setup and foundations; deliver US1 as the preservation MVP and stop for its
   independent checkpoint. Do not present this as completed tagging/moderation.
2. Deliver US2, then US3, each with tests and an independent acceptance checkpoint.
   Deliver US4 using the same unit normalisation and the established upload UI.
3. Finish the Oracle/Java 8/browser/accessibility/timing/data/credential evidence and
   documentation. Require human approvals before merge; do not auto-commit or deploy.

**Inventory**: 41 tasks: setup 1, foundation 7, US1 4, US2 7, US3 8, US4 7 and final 7.
All follow `- [ ] Tnnn [P?] [USn?] Description with exact file path`; only story phases
carry story labels. All 19 requirements and all 12 plan items have execution coverage.
