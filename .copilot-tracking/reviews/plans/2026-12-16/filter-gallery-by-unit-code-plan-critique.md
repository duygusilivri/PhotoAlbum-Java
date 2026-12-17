<!-- markdownlint-disable-file -->
# RPI Plan Critique: Filter the gallery by unit code

## Metadata

* Task ID: filter-gallery-by-unit-code
* Critique date: 2026-12-16
* Plan: .copilot-tracking/plans/2026-12-16/filter-gallery-by-unit-code-plan.md
* Critique execution: Complete
* Critique depth: standard
* Depth provenance: explicit user request for critique; standard default depth
* Critique type: initial
* Earlier critique: not applicable

## Inputs and Criterion Boundary

* Task context: research and planning only, stopping before implementation. User directly chose optional unit-only upload, persistence and filtering; learner IDs and reviews deferred.
* Evidence: Spec Kit spec, plan, tasks, web contract, data-model runbook, quickstart and repository constitution; named current source/config/test files.
* Plan scope: P01-P04, eight tasks, FR-001 through FR-008 and NFR-001 through NFR-006.
* Isolation: fresh-context general-purpose subagents, one per Coverage, Evidence, Executability and Risk lens. No author reasoning or research narrative supplied. Parent verifies candidates and owns canonical IDs, severity, verdict and artifact.
* Read-only credibility assessment; no code changes, runtime validation or human approval inferred.

## Lens Assessments

| Lens | Scope | Status | Candidates |
|---|---|---|---|
| Coverage | All requirements, task blocks and supplied acceptance sources | Complete | 0 candidates; 0 adopted; 0 rejected |
| Evidence | Source/contract support across complete plan | Complete | 0 candidates; 0 adopted; 0 rejected |
| Executability | Dependencies, environments and measurable gates across P01-P04 | Complete | 0 candidates; 0 adopted; 0 rejected |
| Risk | Privacy, preservation, schema, shared-system and scope boundaries | Complete | 0 candidates; 0 adopted; 0 rejected |

Each lens ran in a separate fresh-context general-purpose subagent. Runtime model/effort/context selection was host-managed, not overridden or inferred. Parent verification used the complete plan and directly read Spec Kit/constitution/source evidence; all four returns identified no material candidates requiring canonical finding IDs.

## Coverage Assessment

Coverage means planned coverage, not implemented or tested behavior.

| Requirement, phase or task ID | Coverage | Evidence or concern |
|---|---|---|
| FR-001; P01-T01/T02 | Covered | Five original URLs, response/permission compatibility, native hydration, BLOB/ID/timestamp preservation and global navigation |
| FR-002, FR-006; P01-T02, P03-T01/T02 | Covered | Unit-only shared normalization, Unicode boundaries, preflight/no-save, successful-file association, retry and private saved values |
| FR-003; P02-T01/T02 | Covered | All eight Spec Kit US4 scenarios; exact matching, relative order, reset, no matches, invalid, public challenge and global detail navigation |
| FR-004, FR-005; P02, P03 | Covered | Server ADMIN checks, private cache/no-store, no public metadata/counts, escaping, distinct 400/500 paths |
| FR-007; P03-T02 | Covered | Authoritative filtered refresh, matching/nonmatching/mixed uploads, initially empty result, refresh failure and preserved feedback |
| FR-008; P04-T02 | Covered | Staged task reconciliation, remaining scope, one-column documentation and real human approval |
| NFR-001 through NFR-006; P01-P04 | Covered | Existing stack, privacy, migration/rollback, focused/full tests and Java 8, rendered accessibility and objective timing gates |
| D1-D2 | Covered | Stop before implementation; explicit user-selected unit-only scope rather than full learner/review delivery |
| Task dependencies | Covered | Acyclic task graph; P03-T01 can follow P01-T02 independently; filtered UI waits for P02-T02 and P03-T01 |
| Source support | Covered | Current entity lacks units, five native entity projections exist, runtime defaults are create, controller masks gallery errors and upload JS prepends successes, as the plan states |

## Verdict

* Verdict: Pass
* Rationale: the independent lenses and parent verification found no material omissions, contradictions, unsupported scope or unhandled delivery risks within the confirmed unit-only boundary. No Critical/High/Medium/Low findings were established.
* Meaning: credible plan, not runtime certification, implementation authorization, a human signature or full-feature completion.

## Findings

None. Canonical PC IDs are not fabricated for a clean assessment.

## Strengths and Residual Risk

* Whole-plan criteria and task references cover the unit slice without requiring every task to repeat global requirements.
* Missing tagging prerequisites are explicitly included by the user's D2 choice; learner and review work remain deferred.
* Nullable one-column expansion, five native projections, both runtime safeguards, isolated rehearsal and old-artifact rollback override address demonstrated preservation hazards.
* Permission, privacy/cache, unknown-versus-invalid states, upload-refresh failures and accessible text rendering are included.
* Java 8, actual Oracle semantics, rendered accessibility and 1,000-item timing remain mandatory future evidence. These are accepted planning limitations, not waived acceptance gates.

## Questions or Blocking Evidence Gaps

None for planning. Human review and explicit implementation instruction remain outstanding under the requested stop boundary.

## Limitations

* Static assessment only; no code, tests, runtime, browser or database changes performed.
* No external documentation or open-ended research; only the supplied plan/requirements/current-source boundary was assessed.
* The author's RPI research narrative was excluded from isolated critic context. The supplied Spec Kit design and user-confirmed D2 defined the intended stage.
* Actual model IDs and reasoning settings were not reported by the host; metadata keeps them null rather than guessing.
* Mermaid light/dark rendering remains uninspected, as disclosed by the plan; this is not a material readiness defect.

## Recommended Next Action

* Highest-impact finding: none.
* Action owner: planning parent, then user.
* Smallest next action: finalize planning readiness and stop for the user's review of the plan and critique.
* User response required: no unresolved product decision; user review is required before further authorized work/merge gates.
