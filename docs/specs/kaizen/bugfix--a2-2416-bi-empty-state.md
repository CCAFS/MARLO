# Kaizen Entry — bugfix/a2-2416-bi-empty-state

## Document Control

| Field | Value |
|---|---|
| Spec Path | `bugfix/a2-2416-bi-empty-state` |
| Date | 2026-12-14 |
| Branch | staging |
| Archive Run | 1 |
| Approval Mode | none recorded (executed outside `/akili-execute`) |

## Metrics

| Signal | Value | Source |
|---|---|---|
| Tasks executed | 9 of 10 (T10 superseded: no PR, QA re-run not done) | tasks.md |
| Reviewer FAIL rework attempts | n/a — no `execution.md` | — |
| HALTs / FATAL_FAILs | n/a | — |
| Pivots | 0 recorded; scope grew twice (A2-2428, `feedback.do`) | requirements.md §9 |
| PRODUCT_BUGs | n/a — no `test-report.md`; one found by running the page (`findAll()` returns null → 500 on `feedback.do`) | requirements.md §9 |
| Judgment-day severe findings | none recorded | — |
| Validation FAIL / WARN | not run | — |
| Tasks closed under `REVIEW_WAIVED` | n/a | — |
| Tasks closed under `REVIEW_SKIPPED` | n/a | — |
| Escaped defects (§3) | 0 — no change to the BI files in git after 2026-08-26 | git log |
| Local data incidents | 2 (unbacked `DELETE` on `bi_reports`, emptied `schema_version`), both recovered | tasks.md §9 |

## Lessons

No new lesson recorded as a standard. The strongest signal (the two data incidents) has its process fix written in the
spec's Verification Log; it is noted below rather than proposed, because it happened once, on a private local
database, in a step no AKILI phase owns.

## Noted, not a lesson

- **Recurrence of `KZ-bugfix--login-terms-checkbox-deadlock-1`** (a spec stays active after its code merges because
  its only open tasks are manual QA): code on `main` 2026-09-01, spec active until 2026-12-14 (104 days), flagged as
  M31 by the 2026-12-10 drift audit. Like the PMU liaison spec, it predates the "Status follows the merge" standard in
  `general-setup/task.md` (applied 2026-12-10), so it shows the gap rather than a failure of the standard. That lesson
  is not in the `## Active Lessons` digest, so no `digest-update` is recorded.
- **Multi-line SQL handed to a developer ran partially, twice** — once a `DELETE` without its backup, once a `DELETE`
  without its `WHERE`. Recovery depended on `binlog_format=ROW`. A reconstruction from earlier queries and the DOM
  would have been wrong in four fields. Watch for any future spec that hands destructive SQL across a chat boundary.
- **The failing state was first seen in a browser 112 days after the fix.** The August baseline measured JS control
  flow only; the automation browser could not keep a session (a shared Chrome profile reset the cookie). A Playwright
  context with its own cookie jar worked on 2026-12-14. Not a methodology gap; recorded so the next BI or session-bound
  check starts there.

## Pending Items

None.
