# Kaizen Entry — changes/specificity-filter-bar

## Document Control

| Field | Value |
|---|---|
| Spec Path | `changes/specificity-filter-bar` |
| Date | 2026-12-17 |
| Branch | `feature/specificity-previews` (spec branch; apply-capable branch is `staging`) |
| Archive Run | 1 |
| Approval Mode | gated |

## Metrics

| Signal | Value | Source |
|---|---|---|
| Tasks executed | 2 | tasks.md |
| Reviewer FAIL rework attempts | 2 (T01 ×1, T02 ×1) | execution.md T01 attempt 1, T02 attempt 1 |
| HALTs / FATAL_FAILs | 0 | execution.md |
| Pivots | 0 (one execute-time amendment, FN-005 / DD-6, owner option A) | execution.md T02 owner decision |
| Budget stops | 1 (review rounds 4 of 3, owner-authorized); LOC ~213 of ~260 | execution.md T02 budget tripwire |
| PRODUCT_BUGs | n/a — no test-report.md | — |
| Judgment-day severe findings | none — not run (Lite) | design.md |
| Validation FAIL / WARN | 0 / 2 (design gate: URL scan, first visit) | validation-report.md |
| Tasks closed under `REVIEW_WAIVED` (by flag) | 0 | execution.md |
| Tasks closed under `REVIEW_SKIPPED` (by task) | 0 | execution.md |
| Escaped defects (§3) | 0 | validation-report.md |

## Lessons

- **KZ-changes--specificity-filter-bar-1 — An obligation the design places on a consumer was not carried into the
  owning task's Scope.** (Product + Methodology, Medium)
  - Root cause: `design.md` "Reversion challenge (Step 2.3)" point (2) said the parse test "keeps passing on presence
    but the task updates its message". T01's Scope listed the new test only, so the Implementer brief (which copies the
    Scope) never carried the update, and the T01 Reviewer failed attempt 1 on exactly that clause.
  - Evidence: execution.md — T01 attempt 1, Reviewer FAIL (Violated Rule: design.md §Design Decisions, Reversion
    challenge point (2)); tasks.md T01 Scope item 7.
  - Standardization: → P3 (local), P4 (upstream)

## Recurrences (no new lesson)

- **Correction sweep by phrase missed a paraphrase** — recurrence of
  `KZ-changes--migrate-ad-authentication-to-cognito--directory-abstraction-1` (refined by password-login-switch:
  grep the wording **and** read each line about the rule's subject). The FN-005 amendment was swept for "at a given
  width" and "nothing in it is shown or hidden"; the Answer-first sentence stated the same rule in other words and the
  T02 Reviewer failed attempt 1 on it. → P1
- **Review rounds under-budgeted for a `full`-review task** — recurrence of `KZ-changes--password-login-switch-2`.
  The design budgeted 3 rounds for 2 tasks (one round for T02 `Review: full`); each task needed a rework, so the run hit
  the tripwire at round 4. → P2

## Noted, not a lesson

- AC-005 measured one width (1061 px) while FN-005 said "at a given width"; the gap surfaced only at T02. The
  existing `/akili-specify` rule "enumeration-wide falsifier" already covers it — an application miss, not a rule gap.
- The cache-bust script reports `STALE` for every other FTL that loads `superadmin.css` (most carry no parameter). Not
  this spec's defect; a later cleanup could bump or exempt them.
- The FN-006 serializer was run only in the default view state; a future R11 check might baseline `?edit=true` too.

## Pending Items

### P1

| Field | Value |
|---|---|
| Kind | digest-update |
| Target | `KZ-changes--migrate-ad-authentication-to-cognito--directory-abstraction-1` |
| Edit | Add `changes/specificity-filter-bar` as a source spec. Recurrence note: the FN-005 amendment's sweep grepped the two superseded phrases; the Answer-first sentence restated the rule in other words and survived until the T02 Reviewer FAIL. The read-by-meaning refinement was not applied. |
| Severity | High (unchanged) |
| Status | pending |

### P2

| Field | Value |
|---|---|
| Kind | digest-update |
| Target | `KZ-changes--password-login-switch-2` |
| Edit | Add `changes/specificity-filter-bar` as a source spec. Recurrence note: a Lite spec with 2 tasks (one `Review: full`) budgeted 3 rounds; one rework per task reached round 4 and the tripwire. Budget a rework round for each task by default. |
| Severity | unchanged |
| Status | pending |

### P3

| Field | Value |
|---|---|
| Kind | standardization |
| Target | `docs/specs/general-setup/task.md` |
| Edit | Scope guidance: "Every obligation a design decision or its reversion challenge places on another file (e.g. 'the task updates its message') is listed as a Scope item of the owning task, not only in design.md." Source: KZ-changes--specificity-filter-bar-1. |
| Severity | Medium |
| Status | pending |

### P4

| Field | Value |
|---|---|
| Kind | upstream |
| Target | methodology |
| Edit | `/akili-specify` Step 2.3 (Challenge Reversions): "Each obligation the challenge's answer creates (a consumer to update, a message to reword) is carried into the owning task's Scope in Phase 3; the Implementer brief copies Scope, not design.md." Source: KZ-changes--specificity-filter-bar-1. |
| Severity | Medium |
| Status | pending |
