# Archive Summary — Project Activities Save Performance And Future-Phase Duplication

**Outcome:** closed without finishing its own task list. The bug it was opened for (slow Activities save, activity
copies duplicated in later phases) is fixed in production, through the A2-2614 line rather than this spec's code.
The remaining scope (S5–S9) was descoped on 2026-12-14; its residual effects moved to the activities domain backlog.

## 1. Document Control

| Field | Value |
|---|---|
| Spec ID | BUG-ACTIVITIES-SAVE-001 |
| Owner | IBD Team — Kenji Tanaka |
| Archived by | `/akili-archive`, on `staging` |
| Archive decision | Owner, 2026-12-14 |

## 2. Original Spec Path

`docs/specs/bugfix/activities-save-performance/`

## 3. Archive Date

2026-12-14

## 4. Final Status

**Closed — partially delivered by another route; remainder descoped.**

| Tasks | Status |
|---|---|
| T01 Baseline and reproduction | done (PASS, 2 attempts) |
| T02 Transaction-mechanics spike | done (PASS, 3 attempts) |
| T03 Link reconciliation helper | superseded — passed on the spec branch, never merged |
| T04 Fixed lookup and single-pass save walk | superseded — passed on the spec branch, never merged |
| T05 Delete walk | descoped — attempt 1 failed review, paused 2026-09-29 |
| T06–T10 | descoped — never started |

## 5. Requirements Delivered

| Scope | Delivered? | How |
|---|---|---|
| S1–S4: update the existing copy instead of inserting one, link reconciliation, lookup fix | Yes, in `main` | A2-2614 line: `bd86841b2e`, `0c474f73a4`, `30602ed255`, `7c7061877a`, `ecd0b231e7`, `cbd157e794` (2026-10-06..07), with `ActivityManagerImplReplicationTest`. Jira A2-2614: Released Into Live |
| S5: lean POST (`prepare()` view loads) | No | Descoped |
| S6: one transaction for the section save | No | Descoped |
| S7: composite indexes | No | Descoped |
| S8: duplicate cleanup migration | No | Descoped |
| S9: regression tests of this spec | No | Descoped; A2-2614 brought its own replication test |
| FN-007 delete walk deactivates links (T05) | No | Descoped; see Follow-ups |

This spec never verified the A2-2614 line against each FN/NF item; the S1–S4 mapping comes from the 2026-12-10
reconciliation recorded in `tasks.md`.

## 6. Files Changed Summary

None from this spec reached any shared branch. The spec branch `bugfix/activities-save-performance` was deleted
without merging. Its commits survived on two `archive/activities-save-performance*` refs (`2841dda085`,
`9dc4c40c61`), which were deleted on 2026-12-14 after this closure was decided; the T05 attempt remains only in a local
stash. The spec documents were restored to `staging` by `760f982eaa` (2026-12-10).

## 7. Test Evidence Summary

No `test-report.md`; `/akili-test` was never reached. On the spec branch, T04 left the suite at 303/303 (Save 8/8),
and the T05 attempt added Delete 4/4. None of those tests reached a shared branch.

## 8. Validation Summary

No `validation-report.md`; `/akili-validate` was never reached. The design passed a two-round judgment-day review
(`judgment.md`): one confirmed severe finding (JD-1, P-7 refuted — the save opens one transaction per manager call),
fixed in the design before approval.

## 9. Accepted Warnings Or Follow-Ups

Moved to `docs/specs/domain/activities/agent-context.md` › Latent Traps:

| # | Open risk | Evidence (local copy `aiccradb_actsave`) |
|---|---|---|
| 1 | `DeliverableValidator` counts deliverable links with `ActivityMySQLDAO.getActivitiesByDeliverableAndPhaseQuantity` (`:160`), which does not check that the activity is active. A deliverable whose activities were all deleted passes the "has activity" check while the UI shows none | 1,323 deliverable × phase pairs since 2025 |
| 2 | `deleteActivity` / `deletActivityPhase` never deactivate `deliverable_activities` (TODO in `ProjectActivitiesAction.deleteActivities`). The A2-2742 redesign still deletes through this path | 146,367 active links to inactive activities |
| 3 | The duplicates created before A2-2614 were never cleaned up (S8), and the indexes (S7) were not added | 10k+ orphan links per phase from AR 2026 on |

Not required: no validator FAIL or WARN to accept, because no validation ran.

## 10. Historical Notes

- 2026-09-29: specified, approved and executed to T05; T05 attempt 1 failed review and the run was paused by the user.
- 2026-09-30: the spec branch, pushed the day before, was deleted from GitHub without merging (GitHub activity log:
  `branch_deletion`, 12:29 UTC). The paused T05 attempt was never pushed; it stayed in a local stash.
- 2026-10-06..07: A2-2614 fixed S1–S4 on its own branch, without this spec's code; two `[SPEC:]` commits recorded
  decisions in `proposal.md`, but the task list was not reconciled.
- 2026-12-10: the spec files were restored from a stash and re-scoped to S5–S9.
- 2026-12-14: no branch in `dev` or `staging` was addressing S5–S9; the owner closed the spec.

## 11. Diagrams

The spec has no `diagrams/` folder. Its design diagrams are inline in `design.md`; none was a baseline slot.
