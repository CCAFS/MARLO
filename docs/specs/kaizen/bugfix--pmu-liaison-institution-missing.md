# Kaizen Entry — bugfix/pmu-liaison-institution-missing

## Document Control

| Field | Value |
|---|---|
| Spec Path | `bugfix/pmu-liaison-institution-missing` |
| Date | 2026-12-10 |
| Branch | staging |
| Archive Run | 1 |
| Approval Mode | none recorded (executed outside `/akili-execute`) |

## Metrics

| Signal | Value | Source |
|---|---|---|
| Tasks executed | 9 of 11 (T09, T10 not run) | tasks.md |
| Reviewer FAIL rework attempts | n/a — no `execution.md` | — |
| HALTs / FATAL_FAILs | n/a | — |
| Pivots | 0 recorded | — |
| PRODUCT_BUGs | n/a — no `test-report.md` | — |
| Judgment-day severe findings | none recorded | — |
| Validation FAIL / WARN | not run | — |
| Tasks closed under `REVIEW_WAIVED` | n/a | — |
| Tasks closed under `REVIEW_SKIPPED` | n/a | — |
| Escaped defects (§3) | 0 found in git after 2026-09-02 | git log on the touched files |

## Lessons

No new lesson. The one signal is a recurrence (below), and its standard was applied today.

## Noted, not a lesson

- **Recurrence of `KZ-bugfix--login-terms-checkbox-deadlock-1`** (a spec stays active after its code merges because its
  only open tasks are manual QA): the code merged on 2026-09-02, T09 and T10 were never run or handed off, and the
  header read "Ready (T08–T11)" for 99 days, until the 2026-12-10 review. It predates that lesson's standardization in
  `general-setup/task.md` ("Status follows the merge", applied 2026-12-10), so it shows the gap, not a failure of the
  standard. Not recorded as a `digest-update`: that lesson is not in the `## Active Lessons` digest (the table is full).
- Open risks 1–2 sat in the spec's design §16 with no backlog item for three months; moved to the admin backlog at
  archive. Watch for open-risk sections that are never triaged.

## Pending Items

None.
