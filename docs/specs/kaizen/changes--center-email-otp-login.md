# Kaizen Entry — changes/center-email-otp-login

## Document Control

| Field | Value |
|---|---|
| Spec Path | `changes/center-email-otp-login` |
| Date | 2026-12-02 |
| Branch | `docs/akili-spec-hygiene` (spec branch; apply-capable branch is `staging`) |
| Archive Run | 1 |
| Approval Mode | gated |

## Metrics

| Signal | Value | Source |
|---|---|---|
| Tasks executed | 22 (16 planned, T17–T22 added) | `tasks.md`; `execution.md` — Document Control |
| Reviewer FAIL rework attempts | 7 (T09 ×1, T14 ×1, T15 ×1, T06 rework ×1, T16 ×1, T18 ×2) | `execution.md` — task entries |
| User-approved amendment re-runs | 2 (T01, T05) | `execution.md` — T01, T05 |
| HALTs / FATAL_FAILs | 0 | `execution.md` |
| Pivots | 1 (T04 — cooldown winner) | `execution.md` — Pivot Record: CHG-OTP-LOGIN-001-T04 |
| PRODUCT_BUGs | 0 | `test-report.md` |
| Judgment-day severe findings | 5 confirmed (JD-1 to JD-5), 2 suspect | `judgment.md` — Frozen findings, round 1 |
| Validation FAIL / WARN | 1 / 10 (all closed on re-validation) | `validation-report.md` §2, §13 |
| Tasks closed under `REVIEW_WAIVED` (by flag) | 0 | `execution.md` |
| Tasks closed under `REVIEW_SKIPPED` (by task) | 0 | `execution.md` |
| Escaped defects (§3) | 0 (no `REVIEW_SKIPPED` task) | — |
| Drift attributable | n/a — `docs/specs/audits/` holds no `drift-*.md` | — |

## Lessons

- **KZ-changes--center-email-otp-login-1 — An endpoint contract in the design had no task-level check.** (Product + Methodology, Medium)
  - Root cause: design §4 routed both code endpoints as POST, but no task's verification step tested the
    method, so every Reviewer passed T10–T12 against task text that never mentioned it. The gap reached
    `/akili-validate` as the spec's only FAIL.
  - Evidence: `validation-report.md` §7.2 V-1; `tasks.md` — T22 ("design §4 routes both endpoints as POST, but neither action checks the method").
  - Standardization: → P1 (local), P2 (upstream)

- **KZ-changes--center-email-otp-login-2 — MARLO removes memberships by soft delete; the eligibility rule assumed a hard delete.** (Product, Medium)
  - Root cause: the live probe removed a member by deleting the `crp_users` row, but MARLO's removal path
    `CrpUserMySQLDAO.deleteCrpUser` only sets `active = false`, and `existCrpUser` has no `is_active`
    condition. The eligibility check let a removed member receive and use a code.
  - Evidence: `execution.md` — T15, attempt 1, blocking issue 1; `execution.md` — T06 rework (reopened by the T15 FAIL); `CrpUserMySQLDAO.java:39-43`.
  - Standardization: → P3

- **Recurrence of KZ-changes--migrate-ad-authentication-to-cognito--auth-flow-1** (amendment closure sweep): the T21 amendment replaced the allow-list, but live text in design, requirements, tasks and the runbook still described it until validation found it (V-5, plus V-10 and V-11). → P4 (`digest-update`)

## Noted, not a lesson

- T09: the design asked for one bounded mail pool but no task owned making `OtpMailSender` a singleton; the Reviewer caught it (`execution.md` — T09 attempt 1).
- T18 failed review twice on documentation counts only (`execution.md` — T18 attempts 1–2).
- Budget overrun: 22 tasks against 16, review rounds 28 against 23 (`execution.md` — Document Control). Same signal as `changes--portable-pdf-engine` (LOC and rounds over plan).
- Judgment Day caught five severe design defects before any code; a healthy signal, not a lesson.

## Pending Items

### P1

| Field | Value |
|---|---|
| Kind | standardization |
| Target | `docs/specs/general-setup/task.md` |
| Edit | In the task verification guidance, add: "Every contract the design states for an endpoint (HTTP method, auth, content type, status codes) is named in the verification step of the task that implements it." |
| Severity | Medium |
| Status | applied (2026-12-04; task template "Authoring rules" block) |

### P2

| Field | Value |
|---|---|
| Kind | upstream |
| Target | methodology |
| Edit | `/akili-specify` tasks phase: trace every endpoint contract in `design.md` (method, auth, content type, status codes) to a task verification step, so `/akili-execute` Reviewers check it per task instead of `/akili-validate` finding it at the end. |
| Severity | Medium |
| Status | upstreamed (2026-12-04, docs/specs/kaizen/upstream-2026-12-04.md) |

### P3

| Field | Value |
|---|---|
| Kind | standardization |
| Target | `AGENTS.md` |
| Edit | Add under the database guidance: "MARLO removes memberships and many catalog rows by soft delete (`active` / `is_active = false`, e.g. `CrpUserMySQLDAO.deleteCrpUser`). Any eligibility or existence check must filter on it, and probes must remove rows through the same DAO, not with `DELETE`." |
| Severity | Medium |
| Status | applied (2026-12-04) |

### P4

| Field | Value |
|---|---|
| Kind | digest-update |
| Target | `KZ-changes--migrate-ad-authentication-to-cognito--auth-flow-1` |
| Edit | Add `changes/center-email-otp-login` as a source spec; raise severity Medium → High; recurrence note: "T21 replaced the allow-list, but design, requirements, tasks and runbook text still described it until validation (V-5, V-10, V-11)." |
| Severity | High |
| Status | applied (2026-12-04, merged into the digest row KZ-changes--migrate-ad-authentication-to-cognito--auth-flow-1) |

### P5

| Field | Value |
|---|---|
| Kind | factual-sweep |
| Target | `docs/trd/trd.md` §8.1 Authentication |
| Edit | Verbatim from `runbook.md` Part D, row 1: add the Center email one-time-code route as a second non-CGIAR sign-in path beside Cognito (active membership only, `OtpAuthenticationToken` in `APCustomRealm`, switch `system_otp_login_active`, exclusion `system_otp_excluded_email_domains`, password-off override, POST only, secret `OTP_HMAC_SECRET`). Note at apply time: §8.1 still names the Active Directory realm as primary, which the Cognito family also made stale. |
| Severity | Medium |
| Status | applied (2026-12-04; text from runbook.md Part D row 1. §8.1 still names the Active Directory realm as primary — left for a TRD clean-up, not part of this item) |

### P6

| Field | Value |
|---|---|
| Kind | factual-sweep |
| Target | `docs/trd/trd.md` §9.5 Rate limiting |
| Edit | Add: "OTP sign-in endpoints are limited in the database (`otp_rate_limits`, `otp_cooldowns`), shared by every instance: request 5 per email and 20 per IP per 15 minutes, 30 s cooldown; verify 10 per email and 50 per IP per 15 minutes; 3 attempts per code; 5-minute expiry." |
| Severity | Low |
| Status | applied (2026-12-04; limits re-checked in OtpRateLimiter) |

### P7

| Field | Value |
|---|---|
| Kind | factual-sweep |
| Target | `docs/infrastructure.md` §6 Local Environment |
| Edit | Verbatim from `runbook.md` Part D, row 3: document `otp.hmac.secret` / `OTP_HMAC_SECRET` (precedence, ≥ 32 decoded bytes, feature off without it), `OTP_TRUSTED_PROXIES`, optional `otp.smtp.timeout.ms`, the local relay refusing non-CGIAR recipients (needs a local SMTP sink), and the `MYSQL_DATABASE` / `EMAIL_*` overrides. |
| Severity | Low |
| Status | applied (2026-12-04; docs/infrastructure.md §6.3 note and §6.4 gap row) |

### P8

| Field | Value |
|---|---|
| Kind | guide-sync |
| Target | `reports/ai-context/struts-critical-routing-catalog.md` |
| Edit | Add a `homeOtp` entry: namespace `/`, extends `marlo-default,json-default`, actions `otpRequestCode.do` and `otpVerifyCode.do`, POST only (`validation-report.md` §10, item 4). |
| Severity | Low |
| Status | applied (2026-12-04) |
