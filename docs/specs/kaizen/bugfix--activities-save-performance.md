# Kaizen Entry — bugfix/activities-save-performance

## Document Control

| Field | Value |
|---|---|
| Spec Path | `bugfix/activities-save-performance` |
| Date | 2026-12-14 |
| Branch | staging |
| Archive Run | 1 |
| Approval Mode | gated (inherited from `proposal.md`) |

## Metrics

| Signal | Value | Source |
|---|---|---|
| Tasks executed | 4 of 10 (T01–T04 PASS on the spec branch); T05 paused after a FAIL; T06–T10 never started | execution.md, tasks.md |
| Reviewer FAIL rework attempts | 4 (T01: 1, T02: 2, T05: 1 unresolved) | execution.md T01, T02, T05 |
| HALTs / FATAL_FAILs | 0 / 0 | execution.md |
| Pivots | 0 recorded | execution.md |
| PRODUCT_BUGs | n/a — `/akili-test` never ran | — |
| Judgment-day severe findings | 1 confirmed (JD-1, P-7 refuted), fixed in the design before approval | judgment.md |
| Validation FAIL / WARN | not run | — |
| Tasks closed under `REVIEW_WAIVED` | 0 | execution.md |
| Tasks closed under `REVIEW_SKIPPED` | 0 | execution.md |
| Spec work merged to a shared branch | 0 — branch deleted unmerged; S1–S4 shipped through A2-2614 | tasks.md header, `760f982eaa` |
| Spec branch lifetime after the pause | 1 day — pushed 2026-09-29, deleted on GitHub 2026-09-30 12:29 UTC; recovered from a stash 2026-12-10 (`760f982eaa`) | GitHub activity log, `760f982eaa` body |

## Lessons

None. The one candidate (work lost when the spec branch was deleted) does not hold up as a lesson: see the first note.

## Noted, not a lesson

- **The spec branch was deleted the day after the pause, not because A2-2614 overtook it.** `bugfix/activities-save-performance` was pushed on 2026-09-29 and deleted on GitHub on 2026-09-30 (`branch_deletion`, 12:29 UTC), a week before A2-2614 shipped S1–S4. The six spec commits were pushed and were orphaned by the deletion anyway. Only the paused T05 attempt had never been pushed, and it survived in a local stash. A Leader rule ("commit and push on pause") would not have prevented this: the loss came from a manual deletion of an unmerged branch, which no AKILI phase performs. Happened once, so nothing to standardize.
- **Recurrence of `KZ-enhancement--homepage-schedule-1`** (`[SPEC:]` prefix on changes to specified behaviour): the six A2-2614 code commits (`bd86841b2e`..`cbd157e794`, 2026-10-06..07) implemented this spec's S1–S4 without the prefix. T03/T04 stayed "pending" until the 2026-12-10 reconciliation, although two `[SPEC:]` commits (`efad6de952`, `a3a09f4ca8`) did record decisions in `proposal.md` that week. All of it predates the 2026-12-04 `marlo-commit` standardization, which already covers the case, and the lesson's **recurred in** list already shows three earlier recurrences from before the standard. No `digest-update` is recorded, because it would add no new information.
- **Closure by descoping.** 6 of 10 tasks were descoped by the owner after no branch was found working on them. Their residual effects went to `domain/activities/agent-context.md` instead of being dropped. The same pattern as the PMU liaison archive (`1c7d6e5e77`).
- Measurement tasks needed rework (T01 two attempts, T02 three), all inside the retry budget and all for counting method, not for the product code.

## Pending Items

None.
