# Kaizen Entry — changes/project-locations-specificity

## Document Control

| Field | Value |
|---|---|
| Spec Path | `changes/project-locations-specificity` |
| Date | 2026-12-16 |
| Branch | feature/project-locations-specificity (spec branch: shared-file edits recorded as pending, apply on `staging`) |
| Archive Run | 1 |
| Approval Mode | gated |

## Metrics

| Signal | Value | Source |
|---|---|---|
| Tasks executed | 4 (+ validation remediation R1, follow-up R2) | tasks.md, execution.md |
| Reviewer FAIL rework attempts | 0 | execution.md |
| HALTs / FATAL_FAILs | 0 | execution.md |
| Pivots | 0 | execution.md |
| Budget tripwires | 2 (test LOC after T02 and after T04; owner accepted both) | execution.md — Budget Tracking, T02, T04 |
| PRODUCT_BUGs | 0 | test-report.md |
| Judgment-day severe findings | not run | design.md |
| Validation FAIL / WARN | 0 / 11 (R1 fixed, R2 proved, R3–R10 synced, R11 out of scope) | validation-report.md |
| Tasks closed under `REVIEW_WAIVED` (by flag) | 0 | execution.md |
| Tasks closed under `REVIEW_SKIPPED` (by task) | 0 | execution.md |
| Escaped defects (§3) | 0 (R1 escaped T02's Reviewer PASS, but T02 was reviewed, not skipped) | validation-report.md R1 |

## Lessons

- **KZ-changes--project-locations-specificity-1 — A manual save through a list-indexed form flipped an unrelated row.** (Product, Medium)
  - Root cause: the Parameters screen binds each field by its position in the list (`crps[0].parameters[N]`). After
    the first save the list was reordered, and the second save reused the old index `106`. That index now pointed at
    `local_pdf_report_engine_active`, which was set to false. The manual-acceptance plan named the field to change
    but not how to address it.
  - Evidence: execution.md — T04 manual acceptance (AC-8 / P-4 rows, incident note); validation-report.md R11.
  - Standardization: → P1

## Noted, not a lesson

- R1: the new guard compared `sectionName` with a case-sensitive `equals`, while the `validSection` check right beside
  it uses `ProjectSectionStatusEnum.value` (`equalsIgnoreCase`). A guard added next to an existing check should reuse
  that check's matching function. The Reviewer missed it; validation caught it. Seen once.
- The FreeMarker render harness did not set `number_format=0.####` (from `src/main/resources/freemarker.properties`), so
  ids rendered as `102,079` and the first submit assertion failed on the harness, not the product. Seen once.
- A broad `pkill -f cargo:run` also stopped another worktree's instance. Recorded as an operator memory, not a spec rule.
- The `CLAUDE.md` test-count figures are dated "measured 2026-12-04", so they are not false. This spec adds 7 test classes and 35 tests.

## Pending Items

### P1

| Field | Value |
|---|---|
| Kind | standardization |
| Target | `AGENTS.md` (manual verification / local data section) |
| Edit | When a manual check saves through a screen that binds fields by list index (e.g. Parameters `crps[0].parameters[N]`), re-read the index of the target key from the freshly rendered page before every save; never reuse an index across saves. |
| Severity | Medium |
| Status | pending |

### P2

| Field | Value |
|---|---|
| Kind | digest-update |
| Target | KZ-changes--partner-request-routing-specificity-1 |
| Edit | Add `changes/project-locations-specificity` as a source: the test-LOC tripwire fired twice (T02, T04), with falsifier-backed suites at ~12× production (~1,174 test / ~92 production lines). Severity stays High. |
| Severity | High |
| Status | pending |
