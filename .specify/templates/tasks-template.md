---

description: "Task list template for feature implementation"
---

# Tasks: [FEATURE NAME]

**Input**: Design documents from `/specs/[###-feature-name]/`

**Prerequisites**: plan.md (required), spec.md (required for user stories), research.md, data-model.md, contracts/

**Tests**: Automated tests are REQUIRED for new or changed behaviour, even when the
specification does not explicitly request them. Existing tests MUST remain green.
Documentation-only work does not require new behaviour tests.

**Organization**: Tasks are grouped by user story to enable independent implementation and testing of each story.

## Constitution-Driven Work

Read `.specify/memory/constitution.md` and the plan's Constitution Check. Generate
concrete tasks with file paths for each applicable obligation; explain inapplicable
items instead of silently omitting them:

- Preserve affected upload, gallery, detail and delete flows and their existing
  URLs/methods/redirects with focused regression checks.
- Reuse Spring MVC, Thymeleaf and Spring Data JPA patterns; record a human-reviewed
  decision before introducing any new framework.
- Include migration and rollback notes for every schema change, including JPA-driven
  changes; link the notes from the plan and pull request.
- Implement and verify WCAG 2.2 AA for new or changed UI, including keyboard access,
  visible focus, labels and contrast.
- Check that learner identification, if needed, uses pseudonymous IDs only and never
  stores learner names; check that runtime credentials come from environment variables
  and that no secrets are committed.
- Add automated coverage for new or changed behaviour and run `mvn test` before merge.
  A Docker build skips tests and is not sufficient.
- Record human review of the spec, plan and pull request before merge. Agent completion
  is not human approval.

## Format: `[ID] [P?] [Story] Description`

- **[P]**: Can run in parallel (different files, no dependencies)
- **[Story]**: Which user story this task belongs to (e.g., US1, US2, US3)
- Include exact file paths in descriptions

## Path Conventions

- **Java application**: `src/main/java/com/photoalbum/` (controller, service,
  repository, model), `src/main/resources/templates/`, `src/main/resources/static/`
- **Tests**: `src/test/java/com/photoalbum/`, `src/test/resources/`
- Use the existing structure; replace sample class names with actual feature paths.

<!--
  ============================================================================
  IMPORTANT: The tasks below are SAMPLE TASKS for illustration purposes only.

  The /speckit.tasks command MUST replace these with actual tasks based on:
  - User stories from spec.md (with their priorities P1, P2, P3...)
  - Feature requirements from plan.md
  - Entities from data-model.md
  - Endpoints from contracts/

  Tasks MUST be organized by user story so each story can be:
  - Implemented independently
  - Tested independently
  - Delivered as an MVP increment

  DO NOT keep these sample tasks in the generated tasks.md file.
  ============================================================================
-->

## Phase 1: Setup (Shared Infrastructure)

**Purpose**: Project initialization and basic structure

- [ ] T001 Identify affected existing files and URL contracts in specs/[feature]/plan.md
- [ ] T002 Record any proposed framework decision in specs/[feature]/research.md
- [ ] T003 [P] Define automated test scenarios in specs/[feature]/spec.md

---

## Phase 2: Foundational (Blocking Prerequisites)

**Purpose**: Core infrastructure that MUST be complete before ANY user story can be implemented

**⚠️ CRITICAL**: No user story work can begin until this phase is complete

Examples of foundational tasks (adjust based on your project):

- [ ] T004 Document migration and rollback notes for schema changes in specs/[feature]/data-model.md
- [ ] T005 [P] Review credential environment-variable requirements in specs/[feature]/plan.md
- [ ] T006 [P] Record preserved photo-flow URL contracts in specs/[feature]/contracts/
- [ ] T007 Create base models/entities that all stories depend on
- [ ] T008 Configure error handling and logging infrastructure
- [ ] T009 Setup environment configuration management

**Checkpoint**: Foundation ready - user story implementation can now begin in parallel

---

## Phase 3: User Story 1 - [Title] (Priority: P1) 🎯 MVP

**Goal**: [Brief description of what this story delivers]

**Independent Test**: [How to verify this story works on its own]

### Tests for User Story 1 (REQUIRED for new or changed behaviour)

> Cover new or changed behaviour and affected existing flow/URL contracts.

- [ ] T010 [P] [US1] Add endpoint regression tests in src/test/java/com/photoalbum/[Controller]Tests.java
- [ ] T011 [P] [US1] Add journey tests in src/test/java/com/photoalbum/[Journey]Tests.java

### Implementation for User Story 1

- [ ] T012 [P] [US1] Update [Entity1] in src/main/java/com/photoalbum/model/[Entity1].java
- [ ] T013 [P] [US1] Update [Entity2] in src/main/java/com/photoalbum/model/[Entity2].java
- [ ] T014 [US1] Implement [Service] in src/main/java/com/photoalbum/service/impl/[Service]Impl.java (depends on T012, T013)
- [ ] T015 [US1] Implement [endpoint/feature] in src/main/java/com/photoalbum/controller/[Controller].java
- [ ] T016 [US1] Add validation and error handling
- [ ] T017 [US1] Add logging for user story 1 operations

**Checkpoint**: At this point, User Story 1 should be fully functional and testable independently

---

## Phase 4: User Story 2 - [Title] (Priority: P2)

**Goal**: [Brief description of what this story delivers]

**Independent Test**: [How to verify this story works on its own]

### Tests for User Story 2 (REQUIRED for new or changed behaviour)

- [ ] T018 [P] [US2] Add endpoint regression tests in src/test/java/com/photoalbum/[Controller]Tests.java
- [ ] T019 [P] [US2] Add journey tests in src/test/java/com/photoalbum/[Journey]Tests.java

### Implementation for User Story 2

- [ ] T020 [P] [US2] Update [Entity] in src/main/java/com/photoalbum/model/[Entity].java
- [ ] T021 [US2] Implement [Service] in src/main/java/com/photoalbum/service/impl/[Service]Impl.java
- [ ] T022 [US2] Implement [endpoint/feature] in src/main/java/com/photoalbum/controller/[Controller].java
- [ ] T023 [US2] Integrate with User Story 1 components (if needed)

**Checkpoint**: At this point, User Stories 1 AND 2 should both work independently

---

## Phase 5: User Story 3 - [Title] (Priority: P3)

**Goal**: [Brief description of what this story delivers]

**Independent Test**: [How to verify this story works on its own]

### Tests for User Story 3 (REQUIRED for new or changed behaviour)

- [ ] T024 [P] [US3] Add endpoint regression tests in src/test/java/com/photoalbum/[Controller]Tests.java
- [ ] T025 [P] [US3] Add journey tests in src/test/java/com/photoalbum/[Journey]Tests.java

### Implementation for User Story 3

- [ ] T026 [P] [US3] Update [Entity] in src/main/java/com/photoalbum/model/[Entity].java
- [ ] T027 [US3] Implement [Service] in src/main/java/com/photoalbum/service/impl/[Service]Impl.java
- [ ] T028 [US3] Implement [endpoint/feature] in src/main/java/com/photoalbum/controller/[Controller].java

**Checkpoint**: All user stories should now be independently functional

---

[Add more user story phases as needed, following the same pattern]

---

## Phase N: Polish & Cross-Cutting Concerns

**Purpose**: Improvements that affect multiple user stories

- [ ] TXXX [P] Documentation updates in docs/
- [ ] TXXX Code cleanup and refactoring
- [ ] TXXX Performance optimization across all stories
- [ ] TXXX [P] Add required behaviour/regression tests in src/test/java/com/photoalbum/
- [ ] TXXX Security hardening
- [ ] TXXX Run quickstart.md validation

---

## Dependencies & Execution Order

### Phase Dependencies

- **Setup (Phase 1)**: No dependencies - can start immediately
- **Foundational (Phase 2)**: Depends on Setup completion - BLOCKS all user stories
- **User Stories (Phase 3+)**: All depend on Foundational phase completion
  - User stories can then proceed in parallel (if staffed)
  - Or sequentially in priority order (P1 → P2 → P3)
- **Polish (Final Phase)**: Depends on all desired user stories being complete

### User Story Dependencies

- **User Story 1 (P1)**: Can start after Foundational (Phase 2) - No dependencies on other stories
- **User Story 2 (P2)**: Can start after Foundational (Phase 2) - May integrate with US1 but should be independently testable
- **User Story 3 (P3)**: Can start after Foundational (Phase 2) - May integrate with US1/US2 but should be independently testable

### Within Each User Story

- Automated tests MUST cover new or changed behaviour and affected existing URLs
- Models before services
- Services before endpoints
- Core implementation before integration
- Story complete before moving to next priority

### Parallel Opportunities

- All Setup tasks marked [P] can run in parallel
- All Foundational tasks marked [P] can run in parallel (within Phase 2)
- Once Foundational phase completes, all user stories can start in parallel (if team capacity allows)
- All tests for a user story marked [P] can run in parallel
- Models within a story marked [P] can run in parallel
- Different user stories can be worked on in parallel by different team members

---

## Parallel Example: User Story 1

```bash
# Author independent test files for User Story 1 in parallel:
Task: "Endpoint regression tests in src/test/java/com/photoalbum/[Controller]Tests.java"
Task: "Journey tests in src/test/java/com/photoalbum/[Journey]Tests.java"

# Launch all models for User Story 1 together:
Task: "Update [Entity1] in src/main/java/com/photoalbum/model/[Entity1].java"
Task: "Update [Entity2] in src/main/java/com/photoalbum/model/[Entity2].java"
```

---

## Implementation Strategy

### MVP First (User Story 1 Only)

1. Complete Phase 1: Setup
2. Complete Phase 2: Foundational (CRITICAL - blocks all stories)
3. Complete Phase 3: User Story 1
4. **STOP and VALIDATE**: Test User Story 1 independently
5. Deploy/demo if ready

### Incremental Delivery

1. Complete Setup + Foundational → Foundation ready
2. Add User Story 1 → Test independently → Deploy/Demo (MVP!)
3. Add User Story 2 → Test independently → Deploy/Demo
4. Add User Story 3 → Test independently → Deploy/Demo
5. Each story adds value without breaking previous stories

### Parallel Team Strategy

With multiple developers:

1. Team completes Setup + Foundational together
2. Once Foundational is done:
   - Developer A: User Story 1
   - Developer B: User Story 2
   - Developer C: User Story 3
3. Stories complete and integrate independently

---

## Notes

- [P] tasks = different files, no dependencies
- [Story] label maps task to specific user story for traceability
- Each user story should be independently completable and testable
- Verify new and existing tests pass before merge
- Commit after each task or logical group
- Stop at any checkpoint to validate story independently
- Avoid: vague tasks, same file conflicts, cross-story dependencies that break independence
