# Kaizen Entry — changes/retire-covid19-impact-section

## Document Control

| Field | Value |
|---|---|
| Spec Path | `changes/retire-covid19-impact-section` |
| Date | 2026-12-10 |
| Branch | staging |
| Branch Context | default — apply-capable. No `Integration Branch:` pin; `Default Branch: staging`. Every item is left `pending` by the owner's instruction for this run |
| Archive Run | 1 |
| Approval Mode | gated |

## Metrics

| Signal | Value | Source |
|---|---|---|
| Tasks executed | 5 (T01–T05; T05 closed at archive with step 4b waived) | tasks.md |
| Reviewer FAIL rework attempts | 1 (T04 attempt 1: lens A on a `category = 2` filter, lens B on a rollback note contradicting §7) | execution.md — T04 |
| HALTs / FATAL_FAILs | 0 | execution.md |
| Pivots | 0 (no `## Pivot Record`) | execution.md |
| PRODUCT_BUGs | n/a — no `test-report.md` (absence accepted) | — |
| Judgment-day severe findings | 1 (JD-1: P-10 claimed a fall-through to `login`; corrected to 404 before execution) | judgment.md — Frozen Ledger |
| Validation FAIL / WARN | n/a — no `validation-report.md` (absence accepted) | — |
| Tasks closed under `REVIEW_WAIVED` (by flag) | 0 | execution.md |
| Tasks closed under `REVIEW_SKIPPED` (by task) | 0 recorded. T05 (`Review: checklist`) has no Reviewer line | execution.md — T05 |
| Escaped defects (§3) | 0 | — |
| Acceptance checks never run | 1 (FN-004 before/after, T05 step 4b — baseline never captured) | tasks.md — §2, T05 step 4b |
| Budget | 5 tasks / 1 rework round: held. LOC added: 118 raw lines (17 SQL statements) against a 60-line tripwire; no tally kept | design.md §12; archive-summary.md §6 |
| Drift attributable to this spec | M32 (stale header, T05 `[~]`, untagged `5fac60cd5c`), closed at this archive | audits/drift-2026-12-10.md |

## Lessons

- **KZ-changes--retire-covid19-impact-section-1 — A before-state baseline was scheduled for a HITL pause that came after the state had changed.** (Product + Methodology, Low)
  - **Root cause (5W1H):** FN-004 compares the menu and completeness marks before and after the change. The pre-flight item gave the before-state to the user "at the first HITL pause", while also saying "taken before T01". In this run the first pause came after T01–T04 were done and committed (`8eb54b733d`, 2026-10-01), so the local before-state was already gone. The deployed-environment option lasted only until the next deploy. Nothing made the baseline block T01, and the Leader did not take it itself, although a read-only capture was possible. Completeness logic then changed on purpose (`d5538b6e5f`..`dbcb21ae57`, 2026-10-23..25), and the comparison became impossible. The spec stayed at the T05 HITL pause for 70 days with an acceptance check nobody could run.
  - **Evidence:** tasks.md — §2 Pre-flight item 3 ("Owner: the user, at the first HITL pause"); execution.md — Pre-flight row "FN-004 baseline: Pending — owner: the user"; tasks.md — T05 step 4b; requirements.md — §7 last row ("open one AICCRA project menu before and after").
  - **Severity:** Low on the skill's scale (no rework, HALT or bug). The cost was one acceptance criterion that was waived, not verified.
  - **Standardization:** → P1 (local), P2 (upstream)

## Noted, not a lesson

- **Recurrence of `KZ-enhancement--homepage-schedule-1`:** `5fac60cd5c` (2026-10-02, same author, the next day) removed exactly what `requirements.md` §4 declared out of scope. It made T05's "confirmed intact" note false, carried no `[SPEC:]` prefix and was not recorded. It predates the 2026-12-04 `marlo-commit` standardization, and that standard's grep of `docs/specs/` would have matched (`studiesTemplates.ftl` is named in `tasks.md` T05 step 3), so this is not evidence that the standard fails. Recorded as P3, a `digest-update`; severity stays Medium.
- The execution log stopped at T04: T05's 2026-10-01 evidence went only into `tasks.md` T05 → Result, and the commit was made at the HITL pause. This is a consequence of lesson 1 (the spec could not be resumed). First occurrence in the entry files; watch for "evidence logged in `tasks.md` but not `execution.md`".
- Budget LOC was not tallied. 118 raw added lines exceed the 60-line tripwire, but only 17 are SQL; the rest are the migration header the `marlo-migration` skill asks for. Same area as `KZ-changes--password-login-switch-2` (applied 2026-12-04, after this run); below the bar because whether comment lines count as LOC is not defined.
- Execution recorded the branch as `A2-2578-…` against `tasks.md`'s `staging`. Both hold: the commits were made on `A2-2578-…` and reached `staging` without a merge commit. No defect.

## Pending Items

### P1

| Field | Value |
|---|---|
| Kind | standardization |
| Target | `docs/specs/general-setup/task.md` — *Authoring rules learned from past specs (kaizen)*, appended as the last bullet |
| Edit | `- **A before-state baseline is taken before the first task that changes that state.** When an acceptance check compares before and after, the Pre-flight item names who captures it and blocks that task; the Leader captures it itself when a read-only capture is possible. Never schedule it for a HITL pause that comes later.` |
| Severity | Low |
| Status | applied (2026-12-10) |

### P2

| Field | Value |
|---|---|
| Kind | upstream |
| Target | methodology |
| Edit | `/akili-execute` Leader pre-flight: a Pre-flight item that records a before-state for an acceptance check is a blocker for the first task that changes that state. If its owner cannot capture it before then, the Leader re-specifies the check as an absolute one or records it as waived at that moment. It is not left pending until closure. Source: CHG-RETIRE-COVID19, where the FN-004 baseline was assigned to a HITL pause that came after T01–T04 and was never captured. |
| Severity | Low |
| Status | upstreamed (2026-12-10, docs/specs/kaizen/upstream-2026-12-10.md) |

### P3

| Field | Value |
|---|---|
| Kind | digest-update |
| Target | `KZ-enhancement--homepage-schedule-1` |
| Edit | Add `changes/retire-covid19-impact-section` to the **recurred in** list of the Source Spec cell; severity stays Medium. Recurrence: `5fac60cd5c` (2026-10-02, no `[SPEC:]` prefix) removed the fields this spec's `requirements.md` §4 kept out of scope, which left `tasks.md` T05 stale until the archive. It predates the 2026-12-04 standardization in `marlo-commit`, whose grep would have caught it. |
| Severity | Medium |
| Status | applied (2026-12-10) |
