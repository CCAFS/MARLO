# Kaizen Entry — bugfix/readonly-select-label-not-resolved

## Document Control

| Field | Value |
|---|---|
| Spec Path | `bugfix/readonly-select-label-not-resolved` |
| Date | 2026-12-10 |
| Branch | staging |
| Archive Run | 1 |
| Approval Mode | none recorded (executed outside `/akili-execute`) |

## Metrics

| Signal | Value | Source |
|---|---|---|
| Tasks executed | T01, T02, T05 done; T03 superseded; T04 not run; T06 follow-up | tasks.md |
| Reviewer FAIL rework attempts | n/a — no `execution.md` | — |
| HALTs / FATAL_FAILs | n/a | — |
| Pivots | 1 informal: T03 withdrawn pending a measurement | tasks.md T03 |
| PRODUCT_BUGs | n/a — no `test-report.md` | — |
| Judgment-day severe findings | none recorded | — |
| Validation FAIL / WARN | not run | — |
| Tasks closed under `REVIEW_WAIVED` | n/a | — |
| Tasks closed under `REVIEW_SKIPPED` | n/a | — |
| Escaped defects (§3) | 0 found | git log |

## Lessons

No new lesson. The signal is a recurrence of an existing one.

## Noted, not a lesson

- **Recurrence of `KZ-enhancement--homepage-schedule-1`** (a change to behaviour an active spec describes, merged
  without amending that spec): A2-2613 (`8cda5bb8cb`, 2026-10-23) fixed the entity branch this spec had deferred as
  T03, with no `[SPEC:]` prefix and no amendment, so the spec described the branch as unfixed for 48 days. It predates
  the 2026-12-04 `marlo-commit` standardization, whose covering-spec grep would have matched (`forms.ftl` is named in
  this spec's tasks). Recorded as P1.
- A deferred task whose entry condition was a measurement (T03) was overtaken by a fix that skipped the measurement.
  First occurrence; watch for deferred tasks with an entry condition nobody owns.

## Pending Items

### P1

| Field | Value |
|---|---|
| Kind | digest-update |
| Target | `KZ-enhancement--homepage-schedule-1` |
| Edit | Add `bugfix/readonly-select-label-not-resolved` to the **recurred in** list of the Source Spec cell; severity stays Medium. Recurrence: `8cda5bb8cb` (A2-2613, 2026-10-23) shipped this spec's deferred T03 without the `[SPEC:]` prefix or an amendment; it predates the 2026-12-04 standardization. |
| Severity | Medium |
| Status | applied (2026-12-10) |
