# Kaizen Entry — changes/specificity-preview-viewer

## Document Control

| Field | Value |
|---|---|
| Spec Path | `changes/specificity-preview-viewer` |
| Date | 2026-12-16 |
| Branch | `feature/specificity-previews` (spec branch; apply-capable branch is `staging`) |
| Archive Run | 1 |
| Approval Mode | gated |

## Metrics

| Signal | Value | Source |
|---|---|---|
| Tasks executed | 2 | tasks.md |
| Reviewer FAIL rework attempts | 1 (T02 ×1) | execution.md T02 |
| HALTs / FATAL_FAILs | 0 | execution.md |
| Pivots | 0 | execution.md |
| Budget | ~300 → ~380 at the T01 gate; actual 388, accepted | execution.md, design.md Budget |
| PRODUCT_BUGs | n/a (no test-report.md) | — |
| Judgment-day severe findings | not run (user decision at design) | — |
| Validation FAIL / WARN | 1 / 2 (R1 FAIL fixed, R2 fixed, R3 accepted) | validation-report.md |
| Tasks closed under `REVIEW_WAIVED` (by flag) | 0 | execution.md |
| Tasks closed under `REVIEW_SKIPPED` (by task) | 0 | execution.md |
| Escaped defects (§3) | 1: the empty `<img>` slots passed the T01 Reviewer and were found by the detector at validate | validation-report.md R1 |

## Lessons

- **KZ-changes--specificity-preview-viewer-1 — The design detector ran for the first time at validate, after the UI task had closed.** (Product + Methodology, Medium)
  - Root cause: T01's Done criteria asked for design-route evidence (craft floor read, `polish` light) but not for a
    `detect` source scan. The engine was ready all along. Two empty `<img>` slots in the dialog therefore passed the
    Implementer and the Reviewer, and surfaced as a validation FAIL. Fixing it cost a code change, a WAR repackage, a
    live re-check and a second validation pass.
  - Evidence: tasks.md T01 Done when (no `detect`); validation-report.md Design Review and R1; execution.md
    Post-validation remediation.
  - Standardization: → P1 (local), P2 (upstream)

- **KZ-changes--specificity-preview-viewer-2 — A live-verification task's check list was written from the ACs, not from the Coverage rows it owns.** (Product, Medium)
  - Root cause: tasks.md §3 Coverage gives T02 the FN-001 clause "page not scrollable / Tab-trapped". The T02 Scope
    check list named AC-001 to AC-004 and overflow, and AC-001 does not mention scrolling, so the clause had no check.
    The T02 Reviewer failed the task on it; one rework round, a cargo restart and a re-login followed.
  - Evidence: execution.md T02 attempt 1 (Reviewer FAIL quote); tasks.md §3 Coverage row 1 vs T02 Scope.
  - Standardization: → P3

## Noted, not a lesson

- T01 falsifier 3 was written as a prediction ("1,708 controls") for a greenfield artefact without the
  `predicted — greenfield` marker. It was wrong (observed 1707) and amended at T02. The `/akili-specify`
  Falsifiability item 8 already covers this; no new rule.
- The T01 estimate was undersized (CSS ~70 planned, 113 built). It was flagged and raised at the T01 gate, and T02,
  sized from its precedent (KZ-changes--specificity-tab-simplify-1), landed close (146 vs ~120). That lesson worked.
- Leader slips caught in-session: cargo started before repackaging the WAR (stopped by PID); a probe fetched from a
  port another local service held (not executed); the archive commit of SPECSIMP made without showing the message
  first. All below the lesson bar.
- Fourth spec in the family to accept an unverified first visit on a login-only superadmin screen (watch item from
  SPECSIMP): the detector URL scan still has no session.

## Pending Items

### P1

| Field | Value |
|---|---|
| Kind | standardization |
| Target | `docs/specs/general-setup/task.md` |
| Edit | UI task Done criteria: "When the Impeccable engine is ready, a UI task closes only after a `detect --json` source scan of its changed FTL/CSS/JS returns exit 0 (or every finding is fixed or waived); quote the command and its output." Source: KZ-changes--specificity-preview-viewer-1. |
| Severity | Medium |
| Status | pending |

### P2

| Field | Value |
|---|---|
| Kind | upstream |
| Target | methodology |
| Edit | `impeccable-bridge` phase map, Build row (`/akili-execute` UI tasks): add "and runs the detector source scan on the changed files before the task closes when the engine is ready", so the detector gate is not first met at `/akili-validate`. |
| Severity | Medium |
| Status | pending |

### P3

| Field | Value |
|---|---|
| Kind | standardization |
| Target | `docs/specs/general-setup/task.md` |
| Edit | Verification / HITL task: "Its check list names every Coverage row assigned to it, clause by clause, not only the ACs it closes." Source: KZ-changes--specificity-preview-viewer-2. |
| Severity | Medium |
| Status | pending |
