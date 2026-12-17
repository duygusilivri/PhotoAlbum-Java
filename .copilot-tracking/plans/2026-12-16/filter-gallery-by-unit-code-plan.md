<!-- markdownlint-disable-file -->
# RPI Plan: Filter the gallery by unit code

## Task Metadata

* Task ID: filter-gallery-by-unit-code
* Task slug: filter-gallery-by-unit-code
* Plan date: 2026-12-16
* Revision: 2, finalized after initial independent critique
* Human review: user directly called this the approved plan and authorized P01 in this session on 2026-12-16. Spec/PR reviews and constitution ratification are not implied.

## Executive Summary

* Bottom line: staff using the existing administrator account can optionally tag new uploads with a unit code, filter the existing gallery by that exact code, and clear the filter. Existing visitors keep the public gallery and photo URLs.
* Why this matters: current code has no unit persistence or tagged-upload path; the user explicitly chose the smallest usable unit-only prerequisite rather than a filter that depends on undelivered tagging.
* Planning result: Complete; technical planning readiness Ready. Independent standard critique: Complete / Pass, no material findings. User directly authorized P01 only; P01 is complete and execution stops here. P02-P04 remain unstarted.
* Confidence and uncertainty: contracts and source changes are well grounded. Oracle character semantics, native SQL, browser accessibility, Java 8 execution and timing require later evidence; no such result is claimed here.

### What You May Not Know

* This intentionally stages the Spec Kit full-feature foundation: add only nullable `UNIT_CODE`, not learner/review columns. US2 and the complete feature remain undelivered.
* One mapped field affects five native entity projections, including global detail navigation. Fixing only the new filter query can break old journeys.
* Both runtime profiles now use `ddl-auto=update` plus halt-on-DDL-error. Old-artifact rollback must override bundled destructive defaults before startup.
* Uploads currently prepend every success into the gallery. Filter delivery includes correcting that integration, not merely adding a GET form.

## Phase Checklist

### After

```mermaid
flowchart LR
    accTitle: After: staff upload unit-tagged evidence and filter the existing gallery
    accDescr: The existing browser uses guarded MVC and services with shared unit validation, while updated native queries preserve the original photo store.
    subgraph ui["src/main/resources/"]
        gallery["<b>index.html and site.css</b><br/>expose accessible staff filtering<br/>changed - P02"]
        upload["<b>upload.js and unit input</b><br/>retain authoritative filtered results<br/>changed - P03"]
        detail["<b>detail.html</b><br/>shows units only to staff<br/>changed - P02"]
    end
    subgraph mvc["src/main/java/com/photoalbum/"]
        access["<b>SecurityConfig and controllers</b><br/>guard units and preserve old URLs<br/>changed - P02, P03"]
        service["<b>PhotoService and implementation</b><br/>validate unit reads and writes<br/>changed - P02, P03"]
        tags["<b>model/EvidenceTags.java</b><br/>normalizes unit values only<br/>new - P01"]
    end
    subgraph persistence["Photo model, repository and runtime properties"]
        store["<b>Photo and native projections</b><br/>persist nullable units without data loss<br/>changed - P01, P02"]
    end
    subgraph evidence["src/test/ and contributor documentation"]
        checks["<b>Behavior tests and runbooks</b><br/>prove slice acceptance and safe rollout<br/>changed - P01, P02, P03, P04"]
    end
    gallery -->|submits filter to| access
    upload -->|uploads and refreshes through| access
    detail -->|requests detail from| access
    access -->|invokes| service
    service -->|normalizes through| tags
    service -->|queries and saves through| store
    checks -.->|checks and describes| access
    checks -.->|checks and describes| store
    classDef new stroke-dasharray: 6 4,stroke-width:2px
    classDef changed stroke-width:3px
    class tags new
    class gallery,upload,detail,access,service,store,checks changed
```

Key: arrows point from a part to what it uses; dotted arrows check or document; dashed border means new, thick means changed; tags name the responsible phases.

The gallery and upload UI use the existing controllers and service, which share unit normalization and the original photo store. P01 makes the store safe to extend, P02 adds private filtering, P03 completes unit-tagged uploads and authoritative refresh, and P04 closes the evidence and human-review gates. No Before diagram is needed: the MVC/service/store connections stay in place.

<!-- rpi:phase id=P01 -->
### [x] P01: Preserve existing journeys and establish the unit foundation

Goals:
* Existing photos and all five URLs remain usable while one nullable unit field and common validation become available.

Dependencies:
* Explicit implementation request and approved implementation scope; this document alone grants neither.

Changes in the map: adds `EvidenceTags`; changes Photo/native projections/runtime safeguards and behavior-test foundations.

<!-- rpi:task id=P01-T01 -->
#### [x] P01-T01: Capture the legacy behavior baseline

Goals:
* Detect regressions in public browsing, original upload/delete permissions, response shapes and global navigation.

Requirements:
* FR-001; NFR-001, NFR-004; research C7, C8, C12, C13.

Details:
* At implementation time record actual `mvn --version` and `mvn test` results before edits; do not reuse an old planning baseline as current evidence.
* Add `src/test/java/com/photoalbum/PhotoWebTests.java` with real security filters and rendered templates, using existing Boot Test/MockMvc and synthetic Basic credentials, without adding dependencies.
* Cover `GET /`, `POST /upload`, `GET /detail/{id}`, `POST /detail/{id}/delete`, `GET /photo/{id}`; public read access, denied anonymous writes, mixed file outcomes and original JSON keys, missing-detail redirect, missing-image 404, delete redirect/feedback and global previous/next.
* Keep `PhotoAlbumApplicationTests`. Use only the isolated H2 test profile; do not launch the normal application, mutate retained schemas or install missing tools automatically.

References:
* [specs/001-evidence-tagging-review/spec.md](../../../specs/001-evidence-tagging-review/spec.md): US1 and existing URL contracts.
* [src/main/java/com/photoalbum/controller/DetailController.java](../../../src/main/java/com/photoalbum/controller/DetailController.java): navigation and delete.
* [src/test/resources/application-test.properties](../../../src/test/resources/application-test.properties): isolated fixture settings.

Dependencies:
* None beyond P01 entry conditions.

<!-- rpi:task id=P01-T02 -->
#### [x] P01-T02: Persist and normalize unit codes without recreating photos

Goals:
* New unit values are consistently validated; old rows hydrate unchanged with a null unit.

Requirements:
* FR-001, FR-002; NFR-001, NFR-003, NFR-004; research C4-C6, C9 and D2.

Details:
* Write focused service/value and repository tests before implementation, then observe failure and make them pass. Use `PhotoServiceImplTests` and `PhotoRepositoryTests`; avoid a getter-only test suite.
* Introduce the planned immutable `src/main/java/com/photoalbum/model/EvidenceTags.java` with unit-code support only, not empty learner/review scaffolding. Expose one reusable Java 8 normalizer: trim both `Character.isWhitespace` and `Character.isSpaceChar` at code-point boundaries, blank to null, preserve stored case/internal spaces/punctuation, count Unicode code points, reject over 32 without truncation. No regex/catalogue, locale-dependent client matching, or Java 11 APIs.
* Add nullable `Photo.unitCode` mapped to `UNIT_CODE`; omit it from `toString` and logs. Preserve all original constructors/fields/UUID/BLOB/timestamps and add no learner or review fields.
* Add the mapped unit column to all five native Photo-returning projection lists, retaining SQL ordering, navigation, pagination and the statistics `Object[]` shape. Test actual native hydration, original bytes and metadata, not just repository stubs.
* Before startup, set both runtime files to `ddl-auto=update` and `hibernate.hbm2ddl.halt_on_error=true`; retain test `create-drop`. Use the one-column migration/rollback notes below. Confirm Oracle supports 32 code points, including supplementary characters; adjust the mapping with Oracle evidence rather than silently accepting byte truncation.

References:
* [src/main/java/com/photoalbum/model/Photo.java](../../../src/main/java/com/photoalbum/model/Photo.java): unchanged photo aggregate.
* [src/main/java/com/photoalbum/repository/PhotoRepository.java](../../../src/main/java/com/photoalbum/repository/PhotoRepository.java): five entity projections and statistics.
* [specs/001-evidence-tagging-review/data-model.md](../../../specs/001-evidence-tagging-review/data-model.md): full-feature migration hazards; this slice adds only one column.
* [.copilot-tracking/research/2026-12-16/filter-gallery-by-unit-code-research.md](../../research/2026-12-16/filter-gallery-by-unit-code-research.md): C4-C6, C9 and D2.

Dependencies:
* P01-T01.

<!-- rpi:phase id=P02 -->
### [ ] P02: Deliver private exact-unit gallery filtering

Goals:
* ADMIN can apply and clear the filter with distinct matches, empty, invalid and failed states; public browsing and global navigation remain unchanged.

Dependencies:
* P01.

Changes in the map: changes repository/service filtering, SecurityConfig/controllers, gallery/detail templates, scoped CSS and behavior tests.

<!-- rpi:task id=P02-T01 -->
#### [ ] P02-T01: Enforce staff access and exact database matching

Goals:
* Only ADMIN can filter, including direct service calls, and results contain all and only literal exact matches in existing relative order.

Requirements:
* FR-003, FR-004; NFR-001, NFR-002, NFR-004; research C1-C3, C5, C6, C8.

Details:
* Add red-first service, actual-query repository and real-filter-chain HTTP cases. Include anonymous, authenticated non-admin test principals, and ADMIN; a non-admin is a synthetic test identity, not a new production role/account.
* Match `GET /` plus raw request-parameter presence of `unitCode`, including empty; place the ADMIN rule before permit-all. Keep stateless Basic, existing upload/delete authentication and CSRF behavior; no review endpoint or review-only CSRF change in this slice.
* Add a read-only `getPhotosByUnitCode(String)` service operation. Check trusted authenticated ADMIN before normalization/query; reuse `EvidenceTags` unit validation; blank uses the original unfiltered query. Propagate storage failures explicitly.
* Add a bound native equality query `UPPER(UNIT_CODE) = UPPER(:unitCode)` returning all mapped columns and `ORDER BY UPLOADED_AT DESC`. No `LIKE`, in-memory filter, catalogue or speculative index. Stored values are normalized on writes, with no legacy backfill.
* Test unknown valid codes, null/blank, case/trim, internal spaces, punctuation, literal `%`/`_`, partial nonmatches, null units, unequal upload timestamps, 1/32/33 code-point boundaries, supplementary characters and propagated repository failure.

Guidance:
* P01 supplies `EvidenceTags.normalizeUnitCode(String)` and `new EvidenceTags(String).getUnitCode()`; reuse that Java 8 validation and its value-free `IllegalArgumentException`. Photo's unit setter also uses it. No filtering operation or access guard is implemented yet.

References:
* [specs/001-evidence-tagging-review/contracts/web.md](../../../specs/001-evidence-tagging-review/contracts/web.md): access, `GET /` and service contracts.
* [src/main/java/com/photoalbum/config/SecurityConfig.java](../../../src/main/java/com/photoalbum/config/SecurityConfig.java): current filter chain.
* [src/main/java/com/photoalbum/service/impl/PhotoServiceImpl.java](../../../src/main/java/com/photoalbum/service/impl/PhotoServiceImpl.java): existing transaction and error patterns.

Dependencies:
* P01-T02.

<!-- rpi:task id=P02-T02 -->
#### [ ] P02-T02: Present accessible filtering, errors and private unit details

Goals:
* Staff can enter/apply/clear the filter and understand its result; unauthorized visitors receive no unit information or result counts.

Requirements:
* FR-001, FR-003, FR-004, FR-005; NFR-001, NFR-002, NFR-004, NFR-005; research C1, C2, C7, C11, C13.

Details:
* Extend `HomeController.index` with optional raw input, separate attempted/applied values and server-derived ADMIN visibility. Parameter omission uses existing public `getAllPhotos`; presence uses the protected filter operation.
* Render labeled native GET form with `unitCode`, Apply and Clear-to-`/`, help text for 32 code points, visible applied value, specific no-match status/clear action, and a distinct ordinary empty gallery.
* Anonymous pages expose only a keyboard-accessible `/?unitCode=` staff-entry link, not unit values/controls in hidden markup, data attributes or scripts. Clear is ordinary `/` and does not change public access.
* Overlong input: 400, associated field error, retained attempted value, no result cards/count or no-match claim. Touched gallery storage failure: 500, generic accessible error, no empty-success shape; catch expected validation/storage paths explicitly, not a broad catch-all fallback. Do not query after invalid input.
* Add ADMIN-only escaped unit/missing-unit detail text in the existing detail template, with server-derived visibility and private no-store/Vary handling in both home and detail controllers; anonymous detail/image responses must not disclose units. Never serialize Photo wholesale. Do not change global previous/next or propagate the gallery filter into detail URLs.
* Add only scoped focus/error/status styles. Associate help/error text and focus the invalid field or error summary; new information must not depend on color. Do not use HTML `maxlength=32` to reject valid supplementary-character strings.
* Extend MVC coverage for all eight US4 scenarios, correct statuses, no querying on invalid/unauthorized input, escaped attempted/stored display-sensitive text, cache headers and a tagged item whose global neighbor has a different/no unit.

References:
* [src/main/java/com/photoalbum/controller/HomeController.java](../../../src/main/java/com/photoalbum/controller/HomeController.java): touched empty-success catch.
* [src/main/resources/templates/index.html](../../../src/main/resources/templates/index.html): existing gallery/upload layout.
* [src/main/resources/templates/detail.html](../../../src/main/resources/templates/detail.html): preserve original photo metadata/navigation.
* [src/main/resources/static/css/site.css](../../../src/main/resources/static/css/site.css): scoped styling.

Dependencies:
* P02-T01.

<!-- rpi:phase id=P03 -->
### [ ] P03: Complete optional unit tagging and filter-safe uploads

Goals:
* Staff can create filterable evidence through the existing optional multi-file upload without corrupting filtered results or changing legacy clients.

Dependencies:
* P01 for persistence and normalization; P02 for final filtered-view integration.

Changes in the map: changes upload service/controller, unit input/upload JavaScript and behavior tests.

<!-- rpi:task id=P03-T01 -->
#### [ ] P03-T01: Tag successful uploads with one validated optional unit

Goals:
* Each successful file receives its submission's unit; invalid units save nothing, failed files create no records and file-only clients continue working.

Requirements:
* FR-001, FR-002, FR-004, FR-006; NFR-001, NFR-002, NFR-004; research C1-C3, C6, C7 and D2.

Details:
* Extend existing tests before code for missing/blank/independent unit, case/trim/literal preservation, 1/32/33 code points, Unicode whitespace, direct-service validation and mixed valid/invalid files. Validate the whole unit before the controller starts its file-save loop.
* Keep `uploadPhoto(file)` and its current behavior; add a unit-tagged overload using `EvidenceTags`. Direct service calls validate too, outside existing broad file-processing catches. Require ADMIN for a nonblank unit write; absent/blank units retain original upload permission. Do not add a blanket ADMIN requirement to old file-only upload calls.
* Set units only on newly created successful photos; do not mutate old rows or populate learner/review properties. Keep one existing transactional service call per file, not a request-wide transaction.
* Add optional multipart `unitCode`; overlong units return 400 with `success:false`, `error` and `fieldErrors.unitCode`, before any save. Retain all original successful/mixed-success keys and per-file results. Explicitly map any returned unit only for ADMIN; no entity serialization, request-derived permission or value-bearing logs.

Guidance:
* P01 supplies the unit-only `EvidenceTags(String)` constructor, `getUnitCode()` and static `normalizeUnitCode(String)`; Photo's setter normalizes too. Existing `uploadPhoto(file)` is unchanged and remains untagged.

References:
* [src/main/java/com/photoalbum/controller/HomeController.java](../../../src/main/java/com/photoalbum/controller/HomeController.java): multipart loop and response mapping.
* [src/main/java/com/photoalbum/service/PhotoService.java](../../../src/main/java/com/photoalbum/service/PhotoService.java): preserve old interface.
* [src/main/java/com/photoalbum/service/impl/PhotoServiceImpl.java](../../../src/main/java/com/photoalbum/service/impl/PhotoServiceImpl.java): per-file transaction.
* [specs/001-evidence-tagging-review/spec.md](../../../specs/001-evidence-tagging-review/spec.md): unit-only subset of US2 and REQ-002 through REQ-006.

Dependencies:
* P01-T02; may be implemented before P02 finishes if shared-file edits are serialized.

<!-- rpi:task id=P03-T02 -->
#### [ ] P03-T02: Keep automatic uploads accessible and filtered results authoritative

Goals:
* Staff can supply the optional unit before selection/drop, recover from errors, and see an accurate filtered gallery after upload.

Requirements:
* FR-001, FR-005, FR-006, FR-007; NFR-002, NFR-004, NFR-005; research C2, C11.

Details:
* Add an ADMIN-only labeled upload unit field/help, read before auto-selection/drop upload. Preserve tag input on errors, accessible associated server field feedback and existing click/drop operation.
* Add a real keyboard-operable file-picker alternative because this slice changes the upload UI. No upload submit redesign or JavaScript framework. Use code-point-based client checks only if needed; server normalization remains authoritative and valid 32-code-point input must pass.
* After any successful upload with a nonblank current filter, fetch the existing current gallery GET URL using the same credentials and no-store behavior, then replace only the authoritative gallery result/status fragment after checking HTTP success. Do not infer matches from the upload JSON, prepend unmatched cards, navigate away or lose successful/mixed per-file feedback. No new endpoint.
* If upload succeeded but refresh fails, retain truthful upload success/per-file errors and show an explicit gallery-refresh failure; never claim an empty successful filter. On an invalid-filter/error page, never prepend cards that imply results were applied.
* Preserve immediate new-card behavior on the normal unfiltered page. Replace touched HTML interpolation in card/error output with safe DOM/text construction; treat filenames, codes and server errors as text. Use DOM import only for server-rendered, escaped gallery markup.
* Exercise matching/nonmatching/mixed uploads while filtered, a filter with initially zero matches, failed refresh, invalid-unit retry, no-filter old upload behavior and literal display-sensitive values. Full browser execution is required for this JS behavior; MockMvc is not a substitute.

References:
* [src/main/resources/static/js/upload.js](../../../src/main/resources/static/js/upload.js): `uploadFiles`, `displayNewPhotos`, `createPhotoCard`, `showErrors`.
* [src/main/resources/templates/index.html](../../../src/main/resources/templates/index.html): optional field and existing feedback containers.
* [specs/001-evidence-tagging-review/contracts/web.md](../../../specs/001-evidence-tagging-review/contracts/web.md): filter/upload integration and accessibility.

Dependencies:
* P02-T02 and P03-T01.

<!-- rpi:phase id=P04 -->
### [ ] P04: Establish acceptance evidence and safe release documentation

Goals:
* Demonstrate the unit slice works without claiming delivery of learner tagging or moderation, and retain all required human gates.

Dependencies:
* P01, P02, P03.

Changes in the map: completes behavior tests and contributor documentation.

<!-- rpi:task id=P04-T01 -->
#### [ ] P04-T01: Close behavior, database, UI and timing evidence

Goals:
* Objective evidence covers the exact unit-filter requirements and affected old flows in the actual declared environments.

Requirements:
* FR-001 through FR-007; NFR-001 through NFR-006; research C1-C3, C9-C13.

Details:
* Run focused classes serially using existing Maven: `mvn "-Dtest=PhotoServiceImplTests,PhotoRepositoryTests,PhotoWebTests,PhotoAlbumApplicationTests" test`, then full `mvn test`; record command/runtime, exit code, pass/fail/error/skip counts. Require Java 8 execution, not just Java 8 source flags on a newer JDK.
* H2 tests execute real queries and render real templates/security filters. If Oracle SQL requires H2 Oracle mode, isolate and document it without treating compatibility mode as Oracle certification. No new test framework or dependency.
* On an explicitly isolated existing Oracle schema/copy, rehearse one-column expansion, restart and old-artifact rollback. Disable test replacement and override H2 URL/driver/dialect plus test `create-drop` safely; never point the default test profile at retained/shared data. Verify all five native projections, null legacy units, original counts/IDs/BLOB hashes/timestamps, 32-code-point multilingual/supplementary values, trimmed matching and Oracle case behavior. Clean only test-owned IDs.
* Use existing browser tooling for actual upload/filter/clear/detail/mixed/error journeys and escaping. Verify keyboard-only operation, focus visibility/recovery, accessible names/descriptions/errors/status announcements, contrast, reflow and target sizing against WCAG 2.2 AA.
* With exactly declared synthetic 1,000-item evidence data and environment, gather at least 100 filter observations covering matching/nonmatching/reset paths; at least 95% must show the authoritative result within 2 seconds, excluding initial photo transfer. Report sample count and nearest-rank p95, not merely repository-query duration. No review-save timing is claimed.
* Missing Java 8, Oracle or browser capability is blocked evidence, not Pass; record the exact gap. Do not install packages, provision services, launch onto an occupied port or use another user's running app without approval. Use task-owned processes/fixtures only.

References:
* [specs/001-evidence-tagging-review/quickstart.md](../../../specs/001-evidence-tagging-review/quickstart.md): validation and performance procedure, sliced to units.
* [.specify/memory/constitution.md](../../../.specify/memory/constitution.md): verification and preservation.
* [pom.xml](../../../pom.xml): existing build/test tools and Java target.

Dependencies:
* P03-T02.

<!-- rpi:task id=P04-T02 -->
#### [ ] P04-T02: Document the staged delivery and obtain human review

Goals:
* Contributors can use and roll back the unit slice; no partial story, automated critique or unavailable check is misrepresented as full feature approval.

Requirements:
* FR-008; NFR-001, NFR-003, NFR-004; research C3, C9, C10 and D1-D2.

Details:
* Update README with optional unit upload, staff entry, exact filter/clear behavior, limits, privacy and the unit-only migration/rollback notes. No credentials or real learner examples.
* At implementation time append clearly labeled slice notes/results to Spec Kit quickstart and data-model runbook, retaining the full-feature design as future context. Link the one-column staged runbook; do not replace the five-column design with an apparent completed migration.
* Reconcile detailed task references as partial/subset evidence; never tick T004/T005 or all US2/US4 tasks simply because a subset landed. Original full-feature checklist and success criteria are not silently waived.
* Record real human reviewer/approval for the spec, this implementation plan and eventual PR before merge. Leave the constitution ratification TODO and human review status unchanged unless actually approved. Agent self-checks/critique are separate.

References:
* [README.md](../../../README.md): usage, storage and contribution guidance.
* [specs/001-evidence-tagging-review/tasks.md](../../../specs/001-evidence-tagging-review/tasks.md): detailed task IDs and pending full-feature work.
* [specs/001-evidence-tagging-review/data-model.md](../../../specs/001-evidence-tagging-review/data-model.md): retain complete design with explicit stage notes.

Dependencies:
* P04-T01 for final evidence; documentation can be drafted earlier without claiming results.

## User Decisions and Requirements

### Confirmed User Direction

* Research and plan together, produce an independent critique, then stop before implementation.
* Treat Spec Kit artifacts and the repository constitution as requirements/acceptance criteria.
* Direct D2 answer: `unit-only-end-to-end`; include optional unit-code upload/persistence/filtering, defer learner IDs and reviews.
* Preserve all original URLs, public photo access, legacy clients and global navigation. No framework, identity-service, catalogue or infrastructure change.
* Subsequent direct approval: execute P01 only, then stop; no P02-P04 or Review authorization.

### Planning Decisions and Feedback

| Group | Decision or feedback item | Status | Owner | Rationale or input needed | Evidence | Planning impact |
|---|---|---|---|---|---|---|
| D1 | Stop before implementation after research, plan and critique | fulfilled; superseded for P01 only | user | Initial stop observed; subsequent direct request authorizes P01 only | Session chat | P01 complete; P02-P04 remain unstarted |
| D2 | Unit-only prerequisite plus filter; defer learner/review work | confirmed | user | Direct form answer `unit-only-end-to-end` | Research Decisions and Feedback | One-column staged migration and unit-only upload |
| D3 | Server-authoritative post-upload refresh via existing GET | confirmed | evidence | Must not prepend nonmatches or duplicate Oracle matching in JS | Web contract `POST /upload`; research C11 | P03-T02; no new endpoint |

No unresolved material product decision remains. Local implementation choices stay within the contracts and evidence gates.

## Planning Readiness and Next Step

| Field | Record |
|---|---|
| Planning execution and readiness | Complete / Ready; authorized P01 implementation complete; remaining slice not delivered |
| Decision participation | user-retained; D2 directly answered; no additional bare acknowledgment needed |
| Blockers | No unresolved planning findings; stop after P01 remains binding |
| Latest critique | [.copilot-tracking/reviews/plans/2026-12-16/filter-gallery-by-unit-code-plan-critique.md](../../reviews/plans/2026-12-16/filter-gallery-by-unit-code-plan-critique.md), Complete / Pass |
| Relevant research | [.copilot-tracking/research/2026-12-16/filter-gallery-by-unit-code-research.md](../../research/2026-12-16/filter-gallery-by-unit-code-research.md), Ready |
| Plan | .copilot-tracking/plans/2026-12-16/filter-gallery-by-unit-code-plan.md |
| Changes-record role | [.copilot-tracking/changes/2026-12-16/filter-gallery-by-unit-code-changes.md](../../changes/2026-12-16/filter-gallery-by-unit-code-changes.md) records bounded P01 implementation evidence |
| Continuation owner | User; current invocation stops after P01 |
| Required gates or confirmations | Critique and direct P01 authorization complete; spec/PR human review and later-phase authorization remain pending |
| Next action | Stop; wait for explicit direction before a bounded P01 review or P02 implementation |

## Goals

* Make the requested unit filter usable with real optional uploads while preserving the original photo application and limiting schema expansion.
* Provide exact, private and accessible filtering with honest error states and measurable acceptance.

## Scope and Non-Goals

### In Scope

* One nullable unit field and shared normalization; its five native-query projections and schema safeguards.
* Optional unit-only tagged upload, ADMIN filtering and staff-only unit detail display.
* Existing MVC/service/repository/Thymeleaf/vanilla-JS stack, test coverage and directly related docs.

### Non-Goals

* Learner IDs/names/directory, review columns/status/comment/identity/time, review command/history/concurrency/CSRF work, or full US2/US3/full-feature completion.
* Historical tag backfill/editing, managed unit catalogue, replacement gallery, changed URLs/navigation, new accounts/roles/frameworks/services, speculative indexes, deployment or infrastructure setup.
* Any implementation beyond the currently authorized P01; no live schema operation in this invocation.

## Functional Requirements

* FR-001: Preserve all five original methods/URLs and legacy upload JSON/per-file outcomes, public reads, authenticated writes, original photo data and global navigation (REQ-001; US1; SC-001).
* FR-002: A unit is independently optional; Unicode-trim blank to null, preserve internal characters and stored case, allow 1-32 code points, reject 33 without truncation; no format/catalogue restriction (unit subset REQ-002, REQ-004, REQ-005).
* FR-003: ADMIN filters `GET /?unitCode=...` by literal case-insensitive exact match, sees its active value, newest-first results and no untagged/partial matches; empty/clear restores all and unknown-valid yields explicit no-matches plus Clear (REQ-007, REQ-008; US4; SC-003).
* FR-004: ADMIN is required for presence of the filter parameter, including blank, and for nonblank unit writes; anonymous/non-admin requests disclose no units/subsets/counts; omit filter parameter to preserve public gallery access (REQ-015; unit subset SC-007).
* FR-005: Invalid filters return accessible 400 with retained attempted input and no applied results; storage failures return accessible 500, never empty-success. Unit text is escaped and only staff can see saved/missing units in detail (unit subset REQ-006, REQ-018; US4 scenarios 3, 7, 8).
* FR-006: Optional multipart unit is validated before any file save; each successful file retains it, failures create no record, omitted/blank stays compatible, invalid units return field-keyed 400, direct-service calls cannot bypass validation (unit subset REQ-003, REQ-005; SC-002).
* FR-007: Uploads while filtered retain authoritative results and truthful success/mixed-error feedback, including refresh failure; unfiltered upload keeps immediate display (web `POST /upload` contract; REQ-001, REQ-007, REQ-018).
* FR-008: Document the unit-only stage, remaining feature work, migration/rollback and actual human review; no full-story completion inferred from subset delivery (constitution III/VIII; confirmed D1-D2).

## Non-Functional Requirements

* NFR-001: Use current Java 8/Boot 2.7 MVC/JPA/Thymeleaf/security patterns and existing dependencies. Preserve old IDs, BLOB bytes and timestamps; no unrelated refactor.
* NFR-002: Server-derived ADMIN authorization on HTTP and new service boundaries; authenticated representations use `Cache-Control: private, no-store` and `Vary: Authorization, Cookie`; no unit data in public markup, JSON, image headers or logs. Add no learner data or secrets (REQ-015/016; constitution V/VI).
* NFR-003: Nullable one-column expansion only; both runtime profiles non-destructive with halt-on-error; verified backup/restart/guarded rollback on isolated Oracle before release (constitution III).
* NFR-004: New behavior has tests observed failing before the change and passing afterward; preserve existing tests and require full `mvn test` and Java 8 execution before merge. Record missing/blocked evidence, not assumed parity (constitution VII).
* NFR-005: All changed unit/upload controls, errors and statuses meet applicable WCAG 2.2 AA with keyboard/focus, labels, contrast, error association/announcements and rendered verification (REQ-017; unit/upload subset SC-005).
* NFR-006: At least 95% of at least 100 filter actions on a representative isolated 1,000-item dataset show their result in at most 2 seconds, excluding initial photo transfer; record environment and nearest-rank p95 (filter subset SC-006).

## Requirement Coverage

| Plan requirement | Tasks | Acceptance evidence |
|---|---|---|
| FR-001 | P01-T01, P01-T02, P02-T02, P03-T01, P03-T02, P04-T01 | Five legacy URLs, JSON/mixed uploads, global navigation, stored-data preservation |
| FR-002 | P01-T02, P03-T01, P04-T01 | Trim/case/literal and 0/1/32/33 code-point cases |
| FR-003 | P02-T01, P02-T02, P04-T01 | All eight US4 scenarios and exact actual-query results |
| FR-004 | P02-T01, P02-T02, P03-T01, P04-T01 | HTTP/service ADMIN checks, anonymous/non-admin no leakage |
| FR-005 | P02-T02, P03-T02, P04-T01 | Distinct 200/no-match, 400, 500; escaped private detail |
| FR-006 | P03-T01, P03-T02, P04-T01 | Preflight/no-save, successful-file association, reopen/restart |
| FR-007 | P03-T02, P04-T01 | Real browser filtered mixed-upload and refresh-failure paths |
| FR-008 | P04-T02 | Slice docs, no false full-story completion, real human review |
| NFR-001 | P01-T01, P01-T02, P02-T01, P02-T02, P03-T01, P04-T01, P04-T02 | Existing stack and contracts preserved |
| NFR-002 | P02-T01, P02-T02, P03-T01, P03-T02, P04-T01 | Authorization/cache/leakage and text/log review |
| NFR-003 | P01-T02, P04-T01, P04-T02 | One-column migration/rollback rehearsal |
| NFR-004 | P01-T01, P01-T02, P02-T01, P02-T02, P03-T01, P03-T02, P04-T01, P04-T02 | Focused/full tests, recorded capability gaps |
| NFR-005 | P02-T02, P03-T02, P04-T01 | Rendered keyboard/focus/accessibility evidence |
| NFR-006 | P04-T01 | Actual 1,000-item filter timing threshold |

REQ-009 through REQ-014 and REQ-019 review-specific behavior, learner-ID portions of REQ-002 through REQ-006/016, review timing/state criteria and full-feature story completion are deferred, not satisfied by this slice. Preserve existing delete behavior without inventing a review model. All eight US4 acceptance scenarios are in scope.

## Constitution Check

| Principle | Slice disposition |
|---|---|
| I: Behavior/URLs | FR-001 and regression coverage preserve all five URLs, links and global navigation |
| II: Existing architecture | NFR-001; no new framework/dependency/identity system |
| III: Schema/rollback | NFR-003; P01 update/halt safeguards and one-column runbook delivered, Oracle rehearsal pending |
| IV: Accessible changed UI | NFR-005; rendered checks required, not inferred from HTML assertions |
| V: Minimize learner data | No learner field; do not collect/log names or tag input |
| VI: Secrets | Retain environment credentials; only synthetic fixtures |
| VII: Tests | P01 focused/full H2 suites pass on Java 17; Java 8/Oracle/browser/timing gates remain P04 |
| VIII: Human review | User directly approved this plan for P01; spec/PR reviews and constitution ratification remain pending; critique is not approval |

## Staged Migration and Rollback Notes

This is the unit-only stage of the existing full-feature runbook, not permission to execute DDL now.

**Forward:** pause writes for the approved release window; record actual Oracle version/charset/schema and configuration; verify an access-controlled restorable backup on an isolated copy. Capture counts, IDs, BLOB hashes and timestamps. Before starting any new artifact, use `update` plus halt-on-DDL-error in both runtime profiles and inspect effective overrides for destructive settings. Start one instance against the isolated copy; Hibernate may add only nullable `UNIT_CODE`, with no inferred backfill. Verify generated character semantics support all allowed values without truncation, all five native projections hydrate, old values remain unchanged and new units survive restart. Record errors/partial DDL honestly because Oracle DDL may commit independently. Only then repeat the approved rehearsed steps on the target; never run experiments against shared/live data.

**Rollback:** pause writes, stop the new artifact, preserve a fresh backup and set `SPRING_JPA_HIBERNATE_DDL_AUTO=none` before starting an old artifact whose bundled defaults are `create`. Retain `UNIT_CODE`; the old mapping ignores it, old uploads remain null-unit and deleting a row still deletes its tag. Verify all legacy flows. Redeployment uses the corrected unit artifact plus `update` after rehearsal. No automatic column contraction; any separately approved drop loses all stored units and requires DBA review/restorable backup. If expansion damaged old data, restore a verified backup and account for writes since that point.

No learner/review column is created in this stage. No test run or startup may target retained/shared data with `create` or `create-drop`.

## Risks and Open Questions

| Priority | Type | Risk, question, or planning item | Affected work | Impact | Smallest action or evidence needed | Owner |
|---|---|---|---|---|---|---|
| High | risk | Destructive runtime defaults and old-artifact rollback | P01-T02, P04-T01 | Evidence loss | Enforce effective update/halt; rollback none before startup | implementer/operator |
| Medium | risk | Oracle Unicode storage and UPPER differ from H2 | P01-T02, P02-T01, P04-T01 | Legitimate codes rejected or mismatched | Actual Oracle boundaries and mixed-case fixtures; resolve mapping/query issues before release | implementer |
| Medium | risk | Existing repository queries hydrate full photo BLOBs | P04-T01 | SC-006 may fail on representative data | Measure actual UI result timing first; any redesign/index needs separately scoped evidence | implementer |
| Medium | risk | Browser/Java 8/Oracle capabilities not re-established in this run | P04-T01 | Missing acceptance evidence | Check at implementation; report exact blocked checks | implementer |
| Low | limitation | Mermaid light/dark render not inspected | Plan change map | Preview readability unconfirmed | Inspect in available Markdown preview; source structure reviewed | planner/user |
| High | human gate | Spec, plan and eventual PR require real human review | Plan-wide, P04-T02 | Merge blocked without approvals | User review; record reviewer/approval only when actually given | user |

## Dependencies

* P01-T01 -> P01-T02 -> P02-T01 -> P02-T02.
* P01-T02 -> P03-T01; P02-T02 + P03-T01 -> P03-T02 -> P04-T01 -> P04-T02.
* Shared controller/service/test/template files mean edits and Maven runs must be serialized; no parallel writers in this checkout.
* Existing Oracle and browser capabilities are future acceptance prerequisites, not authorization to provision services or reuse another user's processes.

## Sources

* [specs/001-evidence-tagging-review/spec.md](../../../specs/001-evidence-tagging-review/spec.md): primary acceptance, especially US1, unit-only US2 and all US4.
* [specs/001-evidence-tagging-review/plan.md](../../../specs/001-evidence-tagging-review/plan.md): current technologies and full-feature design context.
* [specs/001-evidence-tagging-review/tasks.md](../../../specs/001-evidence-tagging-review/tasks.md): detailed US4 T028-T034 and selected prerequisite subsets, not the coarse-plan task namespace.
* [specs/001-evidence-tagging-review/contracts/web.md](../../../specs/001-evidence-tagging-review/contracts/web.md): privacy, statuses, service and upload-refresh contracts.
* [specs/001-evidence-tagging-review/data-model.md](../../../specs/001-evidence-tagging-review/data-model.md): nullable expansion and rollback hazards, narrowed explicitly to one unit column by D2.
* [.specify/memory/constitution.md](../../../.specify/memory/constitution.md): all eight governance principles.
* [.copilot-tracking/research/2026-12-16/filter-gallery-by-unit-code-research.md](../../research/2026-12-16/filter-gallery-by-unit-code-research.md): canonical verified C1-C13 and direct user D1-D2.
* Business-source discovery: searched current-workspace Markdown for `brd_id`, `prd_id` and ADR/BRD/PRD headings related to unit/gallery/evidence, and applicable spec/memory file inventory; no relevant business sources found. Spec Kit and constitution remain the supplied requirements, not invented PRD IDs.

## Critique Disposition

* Critique setting and provenance: standard; explicit user request.
* Critique status: Complete.
* Latest critique and verdict: [.copilot-tracking/reviews/plans/2026-12-16/filter-gallery-by-unit-code-plan-critique.md](../../reviews/plans/2026-12-16/filter-gallery-by-unit-code-plan-critique.md); Pass.
* Earlier critiques: none.
* Disposition: no material candidates or canonical findings across the four isolated lenses; no corrective revision or unresolved finding.
* Parent decision: accept the credible unit-only plan; all future runtime/human gates remain binding. User subsequently authorized P01 only.
* Limitations: static credibility only; host-managed model details unavailable; Mermaid preview and all runtime evidence remain pending as disclosed.

## Artifact Self-Check

Agent-owned checks completed: user scope/D2, source traceability, requirement/task coverage, dependency graph, eight constitution principles, staged schema/rollback and stable markers. Change map has eight parts/four boxes, labeled active arrows and border-only tags; rendering limitation recorded. Four independent critique lenses completed; parent verified scope/source consistency and recorded Pass with no findings. Subsequent direct user authorization covered P01 only. P01 and its two task markers are now complete with evidence in the changes record; P02-P04 remain unchecked. Executive summary, readiness and handoff are synchronized. H2/Java 17 results are not Oracle/Java 8/full-feature acceptance or fabricated human signoff.

## Follow-Up Items

* None. Learner tagging/review are explicitly deferred existing feature scope, not hidden tasks in this slice.

## Handoff

* Authoritative implementation handoff: Planning Readiness and Next Step.
* Current invocation completed P01 only and stops; later phases and Review require further direction.
