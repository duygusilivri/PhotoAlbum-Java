<!-- markdownlint-disable-file -->
# Code review

## Target and coverage

Review: review-99402fb2-01f1-4559-9c2f-bfa38b12b7f0. Snapshot: snapshot-f24baf05-fa97-4dd9-927f-4d15468629b0.

Execution: completed. Outcome: approve_with_comments.

Target: branch; base 1062a9c0670f43b0bace2689abc295ed2f6208ad; head a30fb79e98a854ff363db24e6744e2cecaac115c.

Reviewer functional: selected. Requested perspective or applicable pre-PR documentation review.

Reviewer standards: selected. Requested perspective or applicable pre-PR documentation review.

Reviewer readiness: selected. Requested perspective or applicable pre-PR documentation review.

Reviewer accessibility: selected. Requested perspective or applicable pre-PR documentation review.

Reviewer security: selected. Requested perspective or applicable pre-PR documentation review.

Spec Kit entry points and quality gates: reviewed.

Evidence requirements and data contracts: reviewed.

Implementation and acceptance instructions: reviewed.

functional-1 (functional): completed. The feature selector, checklist and 19-requirement / 41-task mappings were checked as planning artifacts.

standards-2 (standards): completed. The feature pointer and traceability records follow the repository Spec Kit conventions.

readiness-3 (readiness): completed. Checklist and checkpoint status were compared to the underlying planning artifacts.

accessibility-4 (accessibility): completed. No changed interaction is defined by the tooling pointer or checkpoint records.

security-5 (security): completed. Pointer and traceability records do not introduce a runtime trust boundary.

functional-6 (functional): completed. Reviewed proposed legacy compatibility, tagged upload, review lifecycle, and filter contracts; no runtime behavior delivered in this snapshot.

standards-7 (standards): completed. Checked the spec, contract and runbook against repository governance and existing MVC/JPA conventions.

readiness-8 (readiness): completed. Runbook and proposed implementation claims are clearly separated; checked forward and backward schema compatibility instructions.

accessibility-9 (accessibility): completed. Static WCAG 2.2 AA design review: labeled controls, a keyboard file picker, focus, associated errors, live feedback and non-color state are planned.

security-10 (security): completed. Guard assessor and independent verifier examined the proposed HTTP, persistence and recovery boundaries.

functional-11 (functional): completed. Reviewed planned sequencing, legacy behavior preservation and test gates.

standards-12 (standards): completed. Checked plan and task conventions against the constitution and Spec Kit templates.

readiness-13 (readiness): completed. Reviewed the quickstart as a pre-release procedure; no PR metadata exists.

accessibility-14 (accessibility): completed. Static WCAG 2.2 AA review of the planned browser and manual verification.

security-15 (security): completed. Guard assessor and independent verifier examined the proposed rollout and tagged-write acceptance requirements.

## Why these changes

The agent's reading of why these changes were made.

* R1: Select the feature and track plan coverage (5 files, 5 hunks). Point Spec Kit and contributors at this feature and map its quality gates.
* R2: Define the evidence behavior and boundaries (3 files, 3 hunks). Specify expected journeys, metadata visibility, and how the existing photo row would store the new values.
* R3: Prepare implementation and verification (4 files, 4 hunks). Sequence development and describe how to validate the proposed feature without changing the existing stack.

Every captured file and hunk has a reason.

## Findings

### filter-refresh-outcome: The filtered upload contract does not define a failed refresh after files have already been saved.

Medium; [functional]; accepted. specs/001-evidence-tagging-review/contracts/web.md (new 79-83).

A successful save followed by a failed gallery GET can leave stale cards presented as current or misreport the upload as failed, prompting a duplicate retry.

Suggested change: Keep the actual per-file outcome, explicitly mark that the gallery could not refresh, retain the filter and offer a retry that only refreshes. Add a committed-upload/failed-GET acceptance case.

The pinned contract separates errors and per-file results, but defines no branch for a successful save followed by a failed refresh.

### capture-legacy-before-changes: The execution order records only a context-test baseline and defers five-route behavior tests until after persistence and access changes.

Medium; [functional]; accepted. specs/001-evidence-tagging-review/tasks.md (new 30-40).

Tests authored against the modified application can encode a regression as expected behavior rather than preserving the original URLs, response shapes and access rules.

Suggested change: Move the legacy five-route characterization test and its baseline run before T002–T008. Keep review-era fixture checks in Phase 3.

Pinned T001 and T010 put behavior-level evidence after foundation; the context test proves no original routes or access contracts.

### oracle-test-settings: The Oracle test instructions omit explicit JDBC driver and Hibernate dialect overrides.

Medium; [functional]; accepted. specs/001-evidence-tagging-review/quickstart.md (new 33-37).

Following the quickstart can keep the H2 driver or dialect from application-test.properties even with the Oracle URL, so the intended Oracle acceptance tests fail at connection or use the wrong SQL dialect.

Suggested change: List all three Oracle overrides along with database replacement NONE and a safe DDL mode, or link directly to the complete T036 configuration.

Pinned application-test.properties sets org.h2.Driver and H2Dialect, while T036 requires both overrides and quickstart does not state them.

### csrf-evidence-writes: Review-only CSRF protection leaves new evidence effects on token-exempt browser writes.

Medium; [security]; accepted. specs/001-evidence-tagging-review/contracts/web.md (new 41-49); specs/001-evidence-tagging-review/contracts/web.md (new 116-125).

The current Basic-authenticated upload and delete already lack CSRF checks. Under the proposal, a forged browser write could also persist tags or remove the associated review along with its photo; Basic authentication does not establish request intent.

Suggested change: Protect browser upload and delete as well as review. If legacy programmatic clients need an exemption, make it unavailable to browser-managed credentials and verify denied operations cannot write.

Guard verified increased design impact; existing exemption pre-dates the branch. Medium reflects a proposed change, not a confirmed new runtime flaw.

### filter-url-handling: The staff-only filter puts unit codes in navigable URLs without defining how to handle URL copies.

Low; [security]; accepted. specs/001-evidence-tagging-review/contracts/web.md (new 28-37).

Private, no-store protects cached responses, not browser history. The design also does not establish query redaction in access logs or telemetry; no actual disclosure was observed.

Suggested change: Keep the blank entry link. If retaining the GET query, require redaction in request logs/traces, a restrictive referrer policy and explicit documentation of browser history exposure.

Guard verified URL/history exposure despite no-store; actual telemetry or referrer leakage is unconfirmed.

### recovery-copy-lifecycle: The migration and rollback runbook requires restricted backups but does not define encryption or cleanup for backup and restore copies.

Medium; [security]; accepted. specs/001-evidence-tagging-review/data-model.md (new 102-105); specs/001-evidence-tagging-review/data-model.md (new 143-145).

New backups and restored schemas can retain photos and staff-only review metadata after rehearsal or photo deletion; access control alone does not establish protection or disposal.

Suggested change: Name approved encrypted backup and restore locations, specify who owns key access and expiry, and require disposal of temporary copies after rehearsal under the applicable retention policy.

Guard verified backups are access-controlled, but migration steps do not cover encrypted copies or disposal.

### tagged-write-authorization-test: Tagged-upload tasks require ADMIN-only output but do not explicitly test or require ADMIN before a tagged save.

Low; [security]; accepted. specs/001-evidence-tagging-review/tasks.md (new 93-100).

The single configured ADMIN and general staff guard reduce current exposure, but a task can be marked done with presentation-only checks and no test of direct unauthorized persistence.

Suggested change: Add the ADMIN guard to the tagged write tasks and verify denied HTTP and direct-service requests leave storage unchanged; keep the untagged legacy path.

General guard and single ADMIN account compensate in part; this is a low-severity implementation-task and test omission.

### staff-https-gate: The quickstart does not make HTTPS verification a gate before staff authenticate off-host.

Low; [security]; accepted. specs/001-evidence-tagging-review/quickstart.md (new 64-82).

The loopback HTTP check is not unsafe, but the runbook does not ensure an off-host listener protects Basic credentials and staff metadata. Deployed transport was not tested.

Suggested change: Keep HTTP local to isolated testing. Before off-host acceptance, verify HTTPS at ingress, prevent bypass to a plaintext origin, and verify secure CSRF cookie delivery.

Loopback readiness is not an exposure. Retained as a low-severity off-host release-gate omission.

## Context and limitations

Limitation: The snapshot is main...HEAD and contains planning artifacts only. Uncommitted P01, runtime tests, deployed security/environment and rendered accessibility are not assessed.

Implemented: the feature path resolves through the repository PowerShell scripts. Not assessed: runtime behavior; the checkpoint records are traceability only.

Criteria: .specify/scripts/powershell/common.ps1 feature\_directory precedence; .specify/templates/checklist-template.md; .specify/memory/constitution.md VIII. No approval was inferred.

The checklist notes distinguish specification quality from delivery and human approval. PR metadata is not applicable before a PR exists.

The pinned feature directory remains inside the workspace.

Partial: legacy preservation, tagged upload, private filtering, one-review lifecycle and error handling are described only. The post-upload refresh error contract is incomplete.

Criteria: constitution I–VI and VIII; unchanged URL methods and schema migration/rollback notes are explicit. Existing Spring/JPA stack is preserved in the design.

No deployment or database migration was claimed. Real Oracle evidence and human approvals are pending.

WCAG 2.2 criteria 2.1.1, 2.4.7, 3.3.1, 3.3.2 and 4.1.3 reviewed as design requirements. Browser, accessibility-tree and assistive-technology behavior were not assessed.

Scope: OWASP Top 10:2025, changed design only. Clearing the filter is not described as logout; shared-workstation use is not established, so this is not retained as a separate defect.

Partial: setup records the context-test result, but independent behavior checks run after foundational changes. Feature behavior is planned, not implemented.

Criteria: constitution I–VIII and .specify/templates/tasks-template.md. The task ID namespaces are explicit; human review is not inferred. Behavior baseline sequencing is recorded once under functional.

Not assessed: real Java 8, Oracle, browser, timing results or approval. Quickstart baseline identifies H2 and host Java 17.

Quickstart journey 7 and T037 require keyboard journeys, focus, labels, status/errors, rendered contrast, reflow and target checks. Those are release gates, not conformance evidence. No rendered implementation is present in the commit.

Scope: selected access-control, transport, request integrity and sensitive-data risks in committed documents. No deployed controls or working-tree implementation were tested.



## Disclaimer and human review

> [!CAUTION]
> **Disclaimer:** This agent is an assistive review tool only. It does not provide engineering sign-off, security certification, or compliance approval and does not replace qualified human code review, security review boards, or other professional reviewers. The output consists of AI-assisted findings, observations, and suggested remediations to support a reviewer's own analysis and decision-making. All code-review findings — including functional, standards, and accessibility observations — generated by this tool must be independently reviewed and validated by a qualified human reviewer before acting on them, merging changes, or treating any finding as resolved. Outputs from this tool do not constitute engineering approval, merge authorization, or compliance certification.

- [ ] Reviewed and validated by a qualified human reviewer
