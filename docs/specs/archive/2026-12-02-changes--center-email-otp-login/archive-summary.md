# Center Email OTP Login — Archive Summary

> **Outcome.** Pre-registered members of a Center can sign in with a one-time code sent to their email, beside
> Cognito. The feature shipped to `staging` in `47cd8f35bd` (merge of `A2-2631-Implement-Center-Email-OTP-Authentication`).
> Validation ended **PASS** on 2026-10-18 after T22 closed the only FAIL (V-1). The runbook marks it **merge-ready,
> not go-live-ready**: the go-live items of `runbook.md` Part B stay with operations, outside this spec.

## 1. Document Control

| Field | Value |
|---|---|
| Spec ID | `CHG-OTP-LOGIN-001` |
| Original Spec Path | `docs/specs/changes/center-email-otp-login` |
| Archive Path | `docs/specs/archive/2026-12-02-changes--center-email-otp-login` |
| Archive Date | 2026-12-02 |
| Archived on branch | `docs/akili-spec-hygiene` (from `origin/staging` `f5cbb901e6`) — a spec branch, so shared-file edits are recorded as pending items |
| Jira | A2-2631 |
| Approval Mode | gated |

## 2. Final Status

| Gate | Result | Source |
|---|---|---|
| Requirements / Design | Approved 2026-10-09; Judgment Day `APPROVED` after round 1 | `requirements.md`, `design.md`, `judgment.md` |
| Tasks | T01–T22 done (16 planned, T17–T22 added) | `tasks.md`, `execution.md` |
| Tests | **PASS with accepted gaps.** 994 / 0 / 0 on the final tree; 13 live integration stages re-run by a non-author | `test-report.md` §2; `validation-report.md` §13.2 |
| Validation | First run FAIL (V-1) → re-validation **PASS** (2026-10-18) | `validation-report.md` §13 |
| Merged to `staging` | Yes, `47cd8f35bd` | `git log origin/staging` |

## 3. Requirements Delivered

- Email code sign-in for active members only (FN-005, FN-015: `crp_users.is_active = 1`), with a Shiro token accepted by `APCustomRealm` and the same session sequence as Cognito.
- Per-unit switch `system_otp_login_active` and exclusion `system_otp_excluded_email_domains`, read uncached (T21, DD-12). They replaced the earlier allow-list.
- Database rate limits and cooldown shared by every instance (T04, row-lock cooldown after the Pivot).
- Code email in the MARLO email shell, recorded in `email_logs` for support (T18–T20).
- POST-only code endpoints and `Error` handling on the request path (T22).
- 47 of 51 requirement IDs PASS at clause level; SEC-003, SEC-008, UI-002 and UI-005 closed as WARN fixes (`validation-report.md` §6, §13.1).

## 4. Files Changed Summary

Per `execution.md` (task entries T01–T22):

| Area | What changed |
|---|---|
| Migrations | `V2_6_0_20261009_1025__AddEmailOtpLogin.sql`, `V2_6_0_20261015_1418__ReplaceOtpAllowListWithSwitchAndExclusion.sql` |
| `marlo-data` | OTP challenge, rate-limit and cooldown entities, DAOs and managers |
| `marlo-web` security | `security/otp/*` helpers, `OtpEligibility`, `OtpAuthenticationToken`, realm branch |
| `marlo-web` actions | `OtpRequestCodeAction`, `OtpVerifyCodeAction`, Struts package `homeOtp`, `crpByEmail.do` flag |
| Mail | `OtpMailSender` (container singleton after the T09 rework) |
| UI | Login FTL, `login.js`, i18n copy |
| Tests and probes | New unit tests and the `probes/` live-probe harness |

## 5. Test Evidence Summary

- Unit suite 994 / 0 / 0 with `-am` on the final tree (`validation-report.md` §13.2).
- Live probes for AC-1 to AC-21 recorded in `probes/README.md`; a non-author re-ran T15, T19 and T21 (`test-report.md` §5).
- Accepted gaps: SEC-003 timing (harness limit), AC-12 with the variable absent, AC-14 across instances, AC-16 screen reader, deliverability, frontend unit tests (`test-report.md` §9).

## 6. Validation Summary

| Finding | Severity | Closed by |
|---|---|---|
| V-1 — code endpoints accepted any HTTP method | FAIL | T22 `e3636559b2` |
| V-2, V-4 | WARN | T22 |
| V-3, V-5 to V-11 | WARN | Documentation pass, with a correction-closure sweep (`validation-report.md` §13.3) |

## 7. Accepted Warnings Or Follow-Ups

| Item | Owner / where |
|---|---|
| Go-live items of `runbook.md` Part B (secret provisioning, trusted proxies, pilot unit enablement, deliverability) | Operations; not part of this spec |
| §7.3 advisories and the `i18nFile`-before-step-0 note | Recorded in `validation-report.md` §13.4; no action required |
| A2-2637 password-login soft-delete gap | Separate ticket (`execution.md` — Follow-up) |
| TRD §8.1, TRD §9.5, `infrastructure.md` §6, routing catalog entry | Pending items P5–P8 in `docs/specs/kaizen/changes--center-email-otp-login.md`, applied on `staging` |

## 8. Historical Notes

- One Pivot (T04): the read-back cooldown could not pick a single winner among same-millisecond requests; the user chose a row lock (`execution.md` — Pivot Record: T04).
- T15 reopened T06: the probe hard-deleted a membership, but MARLO removes members by soft delete, so eligibility gained an active-membership check (`execution.md` — T15 attempt 1, T06 rework).
- Budget: 22 tasks against 16 planned; review rounds extended from 23 to 28 (`execution.md` — Document Control).
- `proposal.md` and `judgment.md` are historical and were not edited after approval.

## 9. Diagrams

The spec has no `diagrams/` folder and no baseline diagram slot was made stale.
