<!--
Sync Impact Report
Version change: unversioned template -> 1.0.0 (initial repository constitution)
Modified principles: replaced the five unnamed template slots with:
  I. Preserve Existing Behaviour and URLs
  II. Extend the Existing Spring Architecture
  III. Document Schema Migration and Rollback
  IV. Make Changed UI Accessible
  V. Minimise Learner Data
  VI. Keep Secrets Outside the Repository
  VII. Ship Behaviour with Automated Tests
  VIII. Require Human Review
Added sections: Repository Evidence and Adoption Status; Development Workflow and Review Gates
Removed sections: none (template placeholders and example comments replaced)
Dependency sync:
  UPDATED: .specify/templates/plan-template.md
  UPDATED: .specify/templates/spec-template.md
  UPDATED: .specify/templates/tasks-template.md
  UPDATED: .github/agents/speckit.tasks.agent.md
  UPDATED: README.md
  CHECKED: .github/copilot-instructions.md (no conflicting rules; no change needed)
  NOT PRESENT: .specify/templates/commands/*.md; feature plans; docs/quickstart.md
Deferred items:
  TODO(RATIFICATION_DATE): Record the human-approved ratification date; no prior date exists
  in the template. The amendment date is not a claim of human approval.
-->

# Photo Album Constitution

## Core Principles

### I. Preserve Existing Behaviour and URLs

Changes MUST keep the upload, gallery, detail and delete flows working at their existing
URLs. Preserve the existing request methods, redirects, photo links, validation,
metadata display and previous/next navigation used by those flows. Specs and regression
checks MUST identify the affected existing URLs rather than assume new route names.
This protects existing users and links during incremental changes.

### II. Extend the Existing Spring Architecture

Changes MUST follow the existing Spring MVC, Thymeleaf and Spring Data JPA patterns,
using the repository's controller, service, repository and model structure. A new
framework MUST NOT be introduced without a recorded, human-reviewed decision describing
the need, alternatives and impact on the existing application. Record that decision in
the feature plan or a linked decision record; adding a dependency alone is not a decision.

### III. Document Schema Migration and Rollback

Every schema change MUST include both a migration note and a rollback note in the plan
and pull request, or linked from them. This includes changes made through JPA mappings
or Hibernate automatic schema management. The migration note MUST describe the
schema/data impact and application steps. The rollback note MUST explain how to restore
the previous compatible state, including data-loss risks or recovery requirements when
a change is not directly reversible. Automatic DDL does not replace these notes.

### IV. Make Changed UI Accessible

New or changed UI MUST meet WCAG 2.2 Level AA, including keyboard access, visible focus,
accessible labels and sufficient contrast. Specs MUST include applicable accessibility
acceptance criteria, and pull requests MUST record verification of the changed UI,
including keyboard and focus checks. These examples do not replace the other applicable
WCAG 2.2 AA criteria. Existing UI is not presumed compliant without evidence.

### V. Minimise Learner Data

Where a feature needs learner identification, it MUST store only pseudonymous learner
IDs, never learner names. Learner names MUST NOT be collected or persisted through
fields, metadata or logs. A feature that does not need learner identification MUST NOT
add it merely to satisfy this principle. Specs and data-model reviews MUST identify the
learner data required and show how this restriction is maintained.

### VI. Keep Secrets Outside the Repository

Secrets MUST NOT appear in committed code, configuration, examples or documentation.
Runtime credentials MUST be read from environment variables, following the README's
existing setup. Local credential files MUST remain untracked, and examples MUST use
placeholders rather than real credentials. Synthetic, non-production test values are
not evidence that production credentials may be hard-coded.

### VII. Ship Behaviour with Automated Tests

New or changed behaviour MUST ship with automated tests, and existing tests MUST remain
green. Use the existing Maven, JUnit 5 and Spring Boot Test setup where applicable; add
focused regression coverage for affected photo flows and their URLs. A context-load
test alone does not establish flow correctness. Run `mvn test` before merge and record
the outcome. The Dockerfile's `-DskipTests` packaging step is not a test gate.

### VIII. Require Human Review

Every specification, implementation plan and pull request MUST receive human review
before merge. Record the reviewer and approval in the artifact or linked pull request
discussion. Agent-generated content and automated checks do not replace human approval.
Draft documents MUST NOT be described as reviewed or ratified without that approval.

## Repository Evidence and Adoption Status

The following is an observed baseline, not a claim that every adopted rule is already
implemented or verified:

| Evidence | Established baseline and limits |
|----------|---------------------------------|
| `README.md`, Features and Technology Stack; `pom.xml`, dependencies | Upload, gallery, detail, navigation, validation and delete are documented; Spring Web/MVC, Thymeleaf and Spring Data JPA are the existing stack. |
| `README.md`, Database Setup and Storage Architecture | Oracle photo BLOB storage, UUID identifiers and Hibernate automatic schema management are documented. Per-change migration and rollback notes are an adopted requirement, not a demonstrated existing practice. |
| `pom.xml`, Java properties; `Dockerfile` | Java 8 and Maven are the current build baseline. The multi-stage image builds a JAR, runs a Java 8 JRE and exposes port 8080. These are observations, not a new permanent version-freeze policy. |
| `README.md`, Quick Start and Running Locally | Environment-based credentials and an untracked local `.env` are already documented. This is not a repository-wide secrets audit. |
| `src/test/java/com/photoalbum/PhotoAlbumApplicationTests.java`; `src/test/resources/application-test.properties`; `pom.xml`, test dependencies | The existing automated test is a JUnit 5 Spring context-load check using the `test` profile and H2. It does not cover photo journeys, their URLs, accessibility or Oracle-specific behaviour. |
| `Dockerfile`, build step | Container packaging explicitly skips tests; a successful image build cannot establish that tests pass. |

Preserving the flows and architecture formalises the documented baseline. Migration and
rollback notes, WCAG 2.2 AA for changed UI, pseudonymous learner IDs, behaviour-level
automated coverage and recorded human reviews are adopted guardrails, not assertions of
existing compliance. The documented schema has no learner identity field; this
constitution does not request one. The README documents access at
`http://localhost:8080` but does not enumerate every route; changes MUST capture the
actual affected URL contracts before altering them.

## Development Workflow and Review Gates

1. **Specification**: Identify affected photo flows and existing URLs, acceptance
   criteria, accessibility obligations and any learner data. Record a human review
   status; drafts may remain pending until reviewed.
2. **Plan**: Check all eight principles before implementation and after design changes.
   Record any framework decision, schema migration and rollback notes, environment
   credential requirements and automated test approach. Mark inapplicable checks with
   a reason rather than silently omitting them.
3. **Implementation**: Extend existing patterns and add automated tests for new or
   changed behaviour. Keep unrelated refactoring and framework replacement out of the
   change unless separately justified by the recorded decision.
4. **Before merge**: Require a green existing and new test suite, regression evidence
   for affected flows/URLs, accessibility verification for changed UI, required schema
   notes, learner-data and credential checks, and recorded human approval of the spec,
   plan and pull request. Open compliance failures block merge.

The plan, spec and task templates MUST carry these gates forward. Documentation-only
changes do not require new behaviour tests; they still require applicable review and
consistency checks. No new framework, migration tool, coverage percentage or CI service
is mandated by this constitution.

## Governance

This constitution governs repository changes. Conflicting templates or workflow
instructions MUST be aligned with it; they cannot silently waive a principle.
Compliance reviews MUST distinguish verified evidence from planned work and outstanding
gaps.

Amendments MUST document the proposed rule changes and rationale, assess affected
templates and guidance, update the Sync Impact Report and receive human approval before
merge. Version changes follow semantic versioning: MAJOR for incompatible principle
removal or redefinition, MINOR for new principles or materially expanded guidance, and
PATCH for non-semantic clarification. Version 1.0.0 is the first concrete constitution,
replacing an unversioned placeholder template rather than revising prior agreed rules.

The ratification date MUST be recorded when human approval is confirmed. Amendment
dates use ISO format and do not imply approval.

**Version**: 1.0.0 | **Ratified**: TODO(RATIFICATION_DATE): Confirm human approval date | **Last Amended**: 2026-12-16
