# Kaizen Entry — changes/specificity-tab-simplify

## Document Control

| Field | Value |
|---|---|
| Spec Path | `changes/specificity-tab-simplify` |
| Date | 2026-12-16 |
| Branch | `feature/specificity-previews` (spec branch; apply-capable branch is `staging`) |
| Archive Run | 1 |
| Approval Mode | gated |

## Metrics

| Signal | Value | Source |
|---|---|---|
| Tasks executed | 6 | tasks.md |
| Reviewer FAIL rework attempts | 2 (T05 ×1, T06 ×1) | execution.md T05, T06 entries |
| HALTs / FATAL_FAILs | 0 | execution.md |
| Pivots | 0 | execution.md |
| Budget stops | 3 (T03 early escalation at 782/~800; tripwire at T05 and T06); ~800 → ~1650 | execution.md tripwire blocks |
| PRODUCT_BUGs | n/a — no test-report.md | — |
| Judgment-day severe findings | none recorded | design.md |
| Validation FAIL / WARN | 0 / 10 figure WARNs + FN-004, FN-008, NF-006 + design gate | validation-report.md |
| Tasks closed under `REVIEW_WAIVED` (by flag) | 0 | execution.md |
| Tasks closed under `REVIEW_SKIPPED` (by task) | 0 | execution.md |
| Escaped defects (§3) | 0 | validation-report.md |

## Lessons

- **KZ-changes--specificity-tab-simplify-1 — A live-verification task was budgeted as "probes plus record" instead of at the size of its precedent.** (Product + Methodology, Medium)
  - Root cause: the T06 estimate at the T05 gate was "~60 lines of probes plus its record". The task scope demanded a
    new walkthrough derived from the 230-line SECT probe (175 lines) and a full AC evidence report (~190 lines). The
    precedent existed in the same branch, but the estimate did not open it. Its sibling specs show the same shape
    (SPECPREV T06 and SPECSECT both stopped on the tripwire during their HITL task).
  - Evidence: execution.md — "Budget tripwire: at CHG-SPECSIMP-001-T06", Cause; design.md §10 budget history.
  - Standardization: → P1 (local), P3 (upstream)

## Noted, not a lesson

- Recurrence of **KZ-changes--migrate-ad-authentication-to-cognito--auth-flow-1**: P-14 was refuted and re-taken in
  execution, but the requirements and AC rows kept `12e6…` until validation swept them (R1, R2). → P4.
- T05 FAIL on a heading that repeated the removed vocabulary ("No JSON, no chips, no filter.") and T06 FAIL on
  word-choice pairs in the walkthrough: one round each, ordinary rework.
- Design gate on a login-only superadmin screen: the detector URL scan needs a session; third spec in the family to
  accept this gap. Watch for a fourth.
- R8 as written at validation claimed `AGENTS.md` "still lists" the JSON step without a grep; it never did.
  Same class as KZ-epic--design-language-baseline-2 (content, not existence); caught at archive.

## Pending Items

### P1

| Field | Value |
|---|---|
| Kind | standardization |
| Target | `docs/specs/general-setup/design.md` |
| Edit | Budget section: "A live-verification or HITL task is budgeted at the measured size of its precedent probe and evidence report in the repository (copy or derivation), never as a flat 'probes plus record'." Source: KZ-changes--specificity-tab-simplify-1. |
| Severity | Medium |
| Status | pending |

### P2

| Field | Value |
|---|---|
| Kind | factual-sweep |
| Target | `AGENTS.md` — Specificity Implementation Guide (lines ~89–128) |
| Edit | Add to the migration step: "Optionally set `section_id` with a code sub-select (`(SELECT id FROM parameter_sections WHERE code = '<code>')`); a key with no section shows under *Other*. Optional OFF/ON previews: `global/images/specificities/<key>-off.<png\|jpg\|webp>` and `-on.<ext>`." |
| Severity | Low |
| Status | pending |

### P3

| Field | Value |
|---|---|
| Kind | upstream |
| Target | methodology |
| Edit | `/akili-execute` Budget Tripwire / `/akili-specify` Step 2.4: "When re-estimating a remaining task at a gate, size evidence artifacts (walkthroughs, probe scripts, evidence reports) from the nearest precedent in the repository, opened and measured, not from a one-line guess." |
| Severity | Medium |
| Status | pending |

### P4

| Field | Value |
|---|---|
| Kind | digest-update |
| Target | KZ-changes--migrate-ad-authentication-to-cognito--auth-flow-1 |
| Edit | Add `changes/specificity-tab-simplify` to the recurrences: a premise refuted during execution (P-14 baseline) was not swept into requirements/AC until validation. Severity stays High. |
| Severity | High |
| Status | pending |
