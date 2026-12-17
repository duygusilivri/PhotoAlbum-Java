<!-- markdownlint-disable-file -->
# Task Research: Filter the gallery by unit code

| Field | Value |
|---|---|
| Date | 2026-12-16 |
| Researcher / agent | RPI, current session |
| Output mode | convergence |

## Executive Summary

The filter contract is precise: existing ADMIN only; trimmed, case-insensitive exact matching; blank restores all; unknown codes show no matches; overlong input is a 400, not an empty success. The current source has no unit-code field, tagged-upload path or filter foundation. The user chose a usable unit-only slice: optional unit-code upload, persistence and filtering, deferring learner IDs and reviews.

Research status: complete, ready for planning. Confidence is high for the current-code gap and specified behavior. Oracle character/case semantics and performance remain future execution evidence, not established results.

## What You May Not Know

* Spec Kit describes planned work, not implemented prerequisites. Its US4 depends on US2's normalizer and upload UI, although it does not depend on review functionality.
* Adding a mapped field requires updating five explicit native entity projections, including global detail-navigation queries; a gallery-only SQL change is insufficient.
* Both runtime profiles still use destructive schema creation. Any unit-column delivery must include the already specified preservation/rollback safeguards.
* Existing upload JavaScript prepends every successful upload into the current gallery. That must change under an active filter even if tagged upload is deferred.

## Findings

### Filtering is a private extension of the existing gallery

Use GET / with unitCode, never a separate gallery or new navigation scope. Parameter presence, including blank, requires ADMIN before querying or validating; omission remains publicly readable. Blank normalizes to no filter; nonblank input permits 1-32 code points, internal spaces and punctuation. Matching is literal equality, not LIKE. Preserve UPLOADED_AT DESC, original detail links and global previous/next.

* Questions: Q1, Q3
* Evidence state: evidence-backed finding
* Evidence: C1, C2
* Confidence and limits: high for the agreed contract; Unicode case equivalence on Oracle still needs execution evidence.

### The requested slice has missing prerequisites, not merely a missing text box

Photo has no evidence fields. The service and upload controller accept files only; SecurityConfig permits all GET requests; no unit normalizer exists in the source inventory. The detailed tasks explicitly put US4 after foundational work and US2. A filter-only plan can be conditional on a separate tagging delivery, or this slice can include a narrowly approved unit-only prerequisite. Neither implies implementing learner identification or reviews.

* Questions: Q2
* Evidence state: evidence-backed finding
* Evidence: C3, C4, C6, C7, C8
* Confidence and limits: high; directly read the current entity, service/interface, controller, security and source inventory. A fixture is valid for tests but is not a production tagging journey.

### Schema and native hydration are cross-cutting but bounded

Every mapped unit column must appear in all five Photo-returning native SELECT lists. Keep the Object[] statistics shape unchanged. Old photos retain null unit codes, IDs, BLOBs and metadata; do not infer historical tags. Runtime update plus halt-on-DDL-error and an old-artifact rollback override of none are required before any application startup against retained data.

* Questions: Q2, Q3
* Evidence state: evidence-backed finding
* Evidence: C5, C9, C10
* Confidence and limits: high for source and runbook obligations. No schema expansion, Oracle connection or runtime launch performed.

### Error and upload integration are part of filter correctness

HomeController currently catches gallery errors and renders an empty 200. This touched path must instead surface an accessible 500; invalid input must remain a distinct 400 with retained attempted input and no results. Upload refresh under a nonblank filter must use the authoritative current server filter, preserve generic success/per-file failure feedback, and not prepend unrelated cards.

* Questions: Q1, Q3
* Evidence state: evidence-backed finding
* Evidence: C2, C7, C11
* Confidence and limits: high for current behavior and required outcomes. Error handling must avoid logging request/tag contents.

### Existing tests are infrastructure, not filter or production-database evidence

Only a context-load test exists. Existing Maven/JUnit/Mockito/MockMvc/H2 dependencies support focused service, repository and real-filter-chain MVC tests without new packages. Changed UI additionally requires rendered keyboard, focus, contrast and error-announcement checks. H2 does not certify Oracle native SQL, multilingual column limits or collation.

* Questions: Q3
* Evidence state: evidence-backed finding
* Evidence: C10, C12, C13
* Confidence and limits: high for available declared dependencies and test source; no new baseline run or capability certification in this planning-only investigation.

## Recommendation and Alternatives

Selected by the user: a usable unit-only slice with nullable unit persistence and shared unit validation, optional unit-code tagging on the existing upload, and private gallery filtering. Defer learner IDs and the entire review workflow. This stages a subset of US2; it does not claim that US2 or the full feature is delivered.

| Option | Benefits | Costs and risks | Evidence | Disposition |
|---|---|---|---|---|
| Unit-only upload prerequisite plus filtering | Usable with new real uploads; smallest end-to-end unit journey | Adds an explicitly approved subset of US2 and one-column migration notes | C1-C11 | Selected by user |
| Filter-only consumer after separately delivered tagging | Strict US4 scope; avoids ownership of upload tagging | Blocked for production use until missing prerequisites land; test fixtures cannot remove that dependency | C3-C8 | Viable conditional alternative |
| Full US2/five-column foundation then US4 | Follows the detailed full-feature task ordering directly | Adds learner/review schema and much larger scope than filtering requires | C3, C9 | Not recommended for this bounded slice |

No client-side filtering alternative: it would disclose restricted units/subsets to public clients or duplicate database matching rules. No review dependency is justified by US4.

## Scope and Questions

* Goal: a reviewable implementation plan and independent critique for unit-code gallery filtering.
* Audience and use: user review before implementation.
* In scope: specs/001-evidence-tagging-review, .specify/memory/constitution.md, current gallery, persistence, authorization, templates and tests.
* Out of scope: implementation, deployment, review submission, unrelated modernization and cleanup.
* Criteria: preserve existing URLs and behavior; satisfy unit-filter acceptance, access control, migration, accessibility, learner-data, test and human-review gates.

| ID | Question | Source | Status |
|---|---|---|---|
| Q1 | What exactly must the filter do, including empty, invalid and unauthorized requests? | User slice and Spec Kit | answered: C1-C2 |
| Q2 | Which prerequisites exist in code and which must be included or explicitly deferred? | Existing implementation | answered: D2 selects unit-only prerequisites |
| Q3 | What is the smallest safe change and verification strategy? | Constitution and current architecture | answered: C5, C9-C13 and confirmed D2 |

## Decisions and Feedback

| Group | Decision or feedback item | Status | Owner | Rationale or input needed | Evidence | Impact of answer |
|---|---|---|---|---|---|---|
| D1 | Stop before implementation after research, planning and critique | confirmed | user | Direct request in this session | User request | No application, schema or test changes |
| D2 | Include optional unit-code upload, persistence and filtering; defer learner IDs and reviews | confirmed | user | Direct answer to the scope form: unit-only-end-to-end | C3-C8; direct user answer | Plan a one-column, usable unit slice; no review/learner foundation |

### Confirmed scope outcome

Resolved in this session's question tool: user chose unit-only-end-to-end. The selected scope includes the unit-only upload prerequisite. No authorization to implement was requested or given.

## Risks and Open Questions

| Priority | Type | Risk, question, or research item | Impact | Smallest action or evidence needed | Owner |
|---|---|---|---|---|---|
| H | risk | Runtime create destroys retained data | IDs/BLOBs and tags lost on restart | Plan both-profile update/halt and guarded rollback before startup | implementation |
| M | further research | Oracle character limits and case behavior | H2 may not reproduce production matching/storage | Isolated Oracle boundary and mixed-case tests during delivery | implementation |
| M | risk | 1,000-item filter timing unmeasured | Cannot assert SC-006 | Declared-environment timing with actual result confirmation | implementation |
| H | risk | Draft spec/plan and constitution ratification pending | Automated critique is not human approval | Record actual human review; never fabricate checkboxes or ratification | user |

## Planning Readiness and Next Step

| Field | Record |
|---|---|
| Research disposition | executed |
| Decision participation | user-retained; automatic progression only through planning and critique |
| Planning Readiness | Ready: contracts and dependencies verified in C1-C13; D2 directly confirmed |
| Research depth and helpers | One Wider/Deeper/Contrarian cycle complete; no helpers |
| Blockers | None for planning; deployment/validation evidence remains future work |
| Output mode and planning support | convergence; planning supported after evidence and decisions |
| Continuation owner | Current RPI session |
| Required gates or confirmations | Material choices retained by user; human review pending |
| Next action | Continue to Plan and independent Critique, then stop before implementation |
| Primary evidence file | .copilot-tracking/research/2026-12-16/filter-gallery-by-unit-code-research.md; date from current session |

## Research Record

### Method and Boundaries

| Field | Record |
|---|---|
| Research posture and provenance | focused; named internal slice and existing acceptance artifacts |
| Completion basis | Evidence-backed contract, dependencies and validation plan; full three-wave cycle |
| Explicit limits or deadline | Stop before implementation |
| Codebase and external scope | Current workspace; external documentation only if a material version-specific unknown remains |
| Initial candidate areas | specs/001-evidence-tagging-review; .specify/memory; src/main; src/test; pom.xml |
| Evidence root | .copilot-tracking/research/2026-12-16 |
| Constraints and excluded sources | No source writes, live database changes, runtime launch or deployment |
| Prior knowledge | Supplied artifacts are unverified design inputs, not evidence that the feature exists |

### Extensions and Participation

#### Extension Registry

| Kind | Candidate | Provenance and scoped contract | Selected or skipped reason |
|---|---|---|---|
| instruction | .github/copilot-instructions.md | Read current Spec Kit plan; Azure scripts only for setup/deploy | Selected plan context; Azure actions inapplicable |
| requirements | .specify/memory/constitution.md | Eight delivery principles | Selected as explicitly required acceptance source |
| skill | RPI | Research, planning and isolated critique | Selected by user |
| skill | Migration, architecture and deployment workflows | No rewrite, platform migration or deployment requested | Skipped; would widen scope |

#### Direction and Participation Log

| Checkpoint or change | Question, direction, or rationale | Answer or no-interaction reason | Result and revalidation effect |
|---|---|---|---|
| Intake | Research and plan together, then stop for review of plan and critique | Explicit user request; progression intent already clear | Retain material choices; no redundant mode prompt |
| Convergence | D2 needed because current source has no tags | User selected unit-only-end-to-end in the question tool | Plan optional unit upload/persistence/filtering, defer learner IDs and review; no new cycle needed because this alternative was already researched |

### Research Cycle Log

#### Cycle 1

* Active posture, controls and limits: focused, repository-only unless evidence requires external sources; no implementation.

##### Wave 1: Wider

* Focus: Spec Kit user stories, contracts, detailed tasks, constitution and source inventory.
* Evidence: C1-C4, C10, C12.
* Reflection: filter semantics settled by artifacts; prerequisites are planned, not present. Prioritize persistence, HTTP privacy, errors and upload coupling.

##### Wave 2: Deeper

* Focus: entity/native SQL, transactional service, controller, security, templates/JS and runtime/test configuration.
* Evidence: C4-C9, C11-C13.
* Reflection: one mapped unit field entails five projection updates, safe schema settings, HTTP and service authorization, distinct errors, and authoritative post-upload refresh.

##### Wave 3: Contrarian

* Focus: whether US4 really needs reviews/full US2, whether fixture-only tagging delivers a usable feature, whether client filtering or a single query is sufficient.
* Evidence: C3 explicitly says US4 does not depend on reviews; C4/C7 have no unit-write path; C5 disproves gallery-query-only sufficiency; C1/C2 prohibit public client-side filtering, substring matching and empty-success errors.
* Reflection: full five-column/review foundation is not intrinsically required by this slice, but narrowing that planned foundation requires explicit user agreement. Fixture-only acceptance is honest only for a conditional consumer, not an end-to-end staff journey.

##### Synthesis and Re-entry

| Material or claim | Evidence | Disposition | Rationale | User-facing effect |
|---|---|---|---|---|
| Existing GET / plus ADMIN unit parameter | C1-C2, C8 | accepted | Explicit privacy and URL contracts | No new gallery route |
| Current source already supports tagging | C3-C8 | rejected | Design tasks unstarted; source lacks fields/write path | D2 required |
| Full review delivery is a prerequisite | C3, C9 | rejected for this slice | US4 independent of review; one unit field is sufficient if approved | Avoid scope expansion |
| Unit-only prerequisite | C1-C11 | accepted by user | Smallest usable unit journey | Include one unit field and upload input, not full US2/review |
| Production correctness proven by H2/context test | C10, C12-C13 | rejected | Oracle/UI/timing require their own evidence | Explicit future gates |

* Another complete cycle needed: no unless D2 changes the task beyond these alternatives.
* Stop basis: contracts and dependency alternatives evidence-backed; remaining uncertainty is user-owned scope, not missing code evidence.
* Readiness: Ready after D2 direct confirmation.

### Evidence Log

* Helpers: none.

| ID | Claim or finding | Source or location | Retrieved and version | Tool | Confidence | Notes |
|---|---|---|---|---|---|---|
| C1 | Unit filter acceptance, privacy, compatibility and success thresholds | specs/001-evidence-tagging-review/spec.md `User Story 4`, `REQ-001`, `REQ-004`-`REQ-008`, `REQ-015`-`REQ-018`, `SC-003`, `SC-005`-`SC-007` | not applicable | read | high | Full-feature criteria are sliced, not all claimed delivered |
| C2 | Parameter-presence authorization, response statuses, cache, staff entry and upload refresh | specs/001-evidence-tagging-review/contracts/web.md `Access and Trust`, `GET /`, `POST /upload`, `Service Operations` | not applicable | read | high | Proposed contracts supplied as requirements |
| C3 | US4 dependencies and test-first delivery tasks | specs/001-evidence-tagging-review/tasks.md `Phase 2`, `Phase 4`, `Phase 6` | not applicable | read | high | T028-T034 are detailed US4 IDs, not coarse-plan IDs |
| C4 | Photo has no unit/learner/review attributes | src/main/java/com/photoalbum/model/Photo.java `Photo` | not applicable | read | high | Preserve UUID, BLOB and original metadata |
| C5 | Five explicit native entity projections and separate statistics shape | src/main/java/com/photoalbum/repository/PhotoRepository.java `findAllOrderByUploadedAtDesc`, `findPhotosUploadedBefore`, `findPhotosUploadedAfter`, `findPhotosByUploadMonth`, `findPhotosWithPagination`, `findPhotosWithStatistics` | not applicable | read | high | All mapped entity fields must hydrate |
| C6 | Current service lacks tag/filter operation and shared normalizer | src/main/java/com/photoalbum/service/PhotoService.java `PhotoService`; src/main/java/com/photoalbum/service/impl/PhotoServiceImpl.java `getAllPhotos`, `uploadPhoto` | not applicable | read and inventory | high | Preserve transactional per-file calls and old upload signature |
| C7 | Gallery currently masks retrieval failure; upload accepts files only | src/main/java/com/photoalbum/controller/HomeController.java `index`, `uploadPhotos` | not applicable | read | high | Existing JSON explicitly maps original properties |
| C8 | Stateless Basic, ADMIN account, public GETs, authenticated upload/delete | src/main/java/com/photoalbum/config/SecurityConfig.java `securityFilterChain`, `userDetailsService` | not applicable | read | high | No new identity service or role |
| C9 | Nullable schema, Unicode semantics, projection updates and rollback hazards | specs/001-evidence-tagging-review/data-model.md `Additive Fields`, `Write and Query Design`, `Forward Migration Note`, `Rollback Note`; src/main/resources/application.properties `JPA Configuration`; src/main/resources/application-docker.properties `JPA Configuration for Docker` | not applicable | read | high | Both runtime profiles still specify create |
| C10 | Eight governance principles; ratification and human review not established | .specify/memory/constitution.md `Core Principles`, `Development Workflow and Review Gates`, `Governance` | not applicable | read | high | No human checkboxes completed |
| C11 | Upload auto-submits, renders unsafe HTML strings and prepends every success | src/main/resources/static/js/upload.js `uploadFiles`, `displayNewPhotos`, `createPhotoCard`, `showErrors`; src/main/resources/templates/index.html `Upload Zone`, `Gallery`; src/main/resources/static/css/site.css | not applicable | read | high | Fix only rendering touched by this slice |
| C12 | Existing stack and one H2 context test, no behavior suite | pom.xml `properties`, `dependencies`; src/test/java/com/photoalbum/PhotoAlbumApplicationTests.java `contextLoads`; src/test/resources/application-test.properties | not applicable | read and inventory | high | Java 8 source/target; no test run in this investigation |
| C13 | Actual legacy detail/image/delete contracts and global navigation | src/main/java/com/photoalbum/controller/DetailController.java `detail`, `deletePhoto`; src/main/java/com/photoalbum/controller/PhotoFileController.java `servePhoto`; src/main/resources/templates/detail.html `Navigation buttons` | not applicable | read | high | Keep image MIME/bytes/headers and global URLs |

#### Contradictions and Conflicts

Full-feature task ordering includes five-column/review foundations, but US4 explicitly has no review dependency. Treat the full plan as requirements/design context, not permission to implement all of it. D2 resolves whether to stage the foundation; original Spec Kit artifacts remain unchanged during this research.

### Artifact Self-Check

Reader-facing findings, alternatives, evidence states, scope, complete three-wave cycle, provenance, extensions, risks and next action checked by the agent. Every material source claim has a stable C# locator. No external sources or helper claims required verification. D2 answer and readiness persisted. No source, schema, tests or peer artifacts changed; no validation or human approval claimed.
