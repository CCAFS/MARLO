# Kaizen Entry — changes/partner-request-approval-per-unit

## Document Control

| Field | Value |
|---|---|
| Spec Path | `changes/partner-request-approval-per-unit` |
| Date | 2026-11-30 |
| Branch | revive-local-partner-request-approval |
| Branch Context | spec. No `Integration Branch:` pin; `Default Branch: staging` |
| Archive Run | 1 |
| Approval Mode | gated (routine gates pre-approved from T06 on) |

## Metrics

| Signal | Value | Source |
|---|---|---|
| Tasks executed | 14 (T01–T13b), plus a post-closure live check (T14) | tasks.md |
| Reviewer FAIL rework attempts | 6 (T02 ×1, T04 ×1, T08 ×1, T10 ×2, T12 ×1) | execution.md — task entries |
| HALTs / FATAL_FAILs | 0. There were **3 budget-tripwire stops** (budget ~1,450 → ~2,200 → ~2,700 → ~3,100 LOC) | execution.md — § Budget tripwire: after T07, Document Control |
| Pivots | 0 `## Pivot Record` blocks. There were 2 owner-approved amendments: T03 falsifier (a) / design § 7.3; T10, which removed the superadmin screen (Pivot-level) | execution.md — § T10 amendment |
| PRODUCT_BUGs | 0 recorded by `/akili-test` | test-report.md |
| Judgment-day severe findings | 6. Round 1: 3 confirmed, plus 2 escalated and treated as severe. Re-judgment 1: 1 fix-caused | judgment.md — Terminal receipt |
| Validation FAIL / WARN | 0 / 5, all closed or accepted | validation-report.md §§ 2, 11, 13, 14 |
| Tasks closed under `REVIEW_WAIVED` (by flag) | 0 | execution.md |
| Tasks closed under `REVIEW_SKIPPED` (by task) | 0 | execution.md |
| Escaped defects (§3) | 0 against `REVIEW_SKIPPED` tasks. 2 escaped reviewed tasks: the T07 FreeMarker parse error (found by the T08 live run) and the misleading global toast (found at the post-validation screenshot review → T13) | execution.md — § T07 reopened; tasks.md — T13 Origin |

## Lessons

- **KZ-changes--partner-request-approval-per-unit-1 — A FreeMarker template change has no gate before a server start.** (Product, Medium)
  - **Root cause:** MARLO's required gates are compile, Checkstyle and the unit suite, and none of them reads an `.ftl` file. T07's `[@s.text … />` (a square-bracket directive closed with `/>`) passed all three gates, seven text pins and a diff-only Reviewer. It then broke the review screen on both routes at the first render.
  - **Evidence:** execution.md — § T07 reopened (defect, fix, Kaizen note). `/akili-test` later added the parse-only test `PartnerRequestReviewTemplatesParseTest` (G1), which would have caught it in T07.
  - **Standardization:** → P1

- **KZ-changes--partner-request-approval-per-unit-2 — Screenshots reserved for a final human check went unexamined, and a visible defect sat in them for three days.** (Product + Methodology, High)
  - **Root cause:** the spec routed every visual judgment (D8) to the owner's HITL at the end. So no agent looked at the PNGs as they were produced. Reviewers judged the `.out` and DOM asserts, and those checked only the screen's own inline notes. A misleading global toast ("…fields highlighted below are missing or incorrect") appeared after every accept, and it was already visible in `t08-s3-after-accept-1280.png` (2026-11-27). It was found only when the Leader reviewed the screenshots under the owner's delegation (2026-11-30), after validation, and it needed a fix task (T13 / T13b).
  - **Evidence:** tasks.md — T13 Origin; execution.md — § T12 attempt 1 (the Leader's screenshot review) and § T13; validation-report.md — § 11 item 1 (screenshot HITL pending).
  - **Standardization:** → P2 (local), P3 (upstream)

## Noted, not a lesson

- **Probe parameter guessed instead of read from the form.** T12 posted `countries=113`, but the form sends `countriesID=<ISO2>`. The office alert was then judged on an empty country list, and the Reviewer caught it (execution.md § T12). This was a single rework.
- **A test that could not fail.** T04's D9 test looked for request data in a log line, but its fixture carried none (execution.md § T04 attempt 1). This is the same family as `KZ-bugfix--submit-unsubmit-email-defects-2`: a negative assertion that could not fail. Watch for a third occurrence.
- **The consumer sweep at specify missed compile-breaking consumers** (judgment.md J-5: `NoOpRoleManager`, Proxy-based doubles, constructor callers). It was caught at judgment, before execute. It belongs to the family of `KZ-changes--migrate-ad-authentication-to-cognito--directory-abstraction-1`.
- **Evidence privacy control worked.** Real addresses appeared in raw probe output and were redacted before every commit. The T13b probe now redacts by itself. This was a recurrence risk of `KZ-changes--revive-local-partner-request-approval-3`, handled; no leak.
- **Tooling friction:**
  - Shiro's authorization cache kept stale permissions, so the run needed a new persona (`dm45b`, T08).
  - An implementer deleted the Leader's MySQL defaults file in the shared scratchpad. Prefix worker files by task (`t14-…`).
  - The T08 implementer fixed product code outside its brief to unblock evidence. It was adjudicated as T07 attempt 2.
- **Screenshot review found what the tests could not.** T14 later confirmed live that the T13 opt-in switch stays scoped to one screen.

## Pending Items

### P1

| Field | Value |
|---|---|
| Kind | standardization |
| Target | root `CLAUDE.md` and the mirrored `AGENTS.md` — `## Agent-Lean Verification Commands` table, add a row |
| Edit | `\| FreeMarker parse \| a parse-only test over each changed .ftl (FreeMarker Configuration with square-bracket tag syntax; precedent: PartnerRequestReviewTemplatesParseTest) \| **Required** when a .ftl changes. Compile, Checkstyle and the suite never read a template: a [@… /> closing passed all three and broke the screen at the first render (CHG-PARTUNIT-001 T07) \|` |
| Severity | Medium |
| Status | applied (2026-12-04) |

### P2

| Field | Value |
|---|---|
| Kind | standardization |
| Target | `.agents/reviewer.md` — append to the evidence-review rules |
| Edit | "When a task's evidence includes screenshots, open every one and report anything visible beyond the claim under test: a notification, an error banner, a broken layout. A screenshot held only for a later human check is evidence nobody examined." |
| Severity | High |
| Status | applied (2026-12-04) |

### P3

| Field | Value |
|---|---|
| Kind | upstream |
| Target | methodology |
| Edit | Reviewer persona and `/akili-execute` evidence rules: a screenshot in a task's evidence is reviewed by the Reviewer when it is produced, for anything visible beyond the claim under test. A final human (HITL) visual check confirms the design; it does not replace looking. Source: CHG-PARTUNIT-001, where a misleading global notification sat in the T08 screenshots until a post-validation review. |
| Severity | High |
| Status | upstreamed (2026-12-04, docs/specs/kaizen/upstream-2026-12-04.md) |

### P4

| Field | Value |
|---|---|
| Kind | digest-update |
| Target | KZ-changes--partner-request-routing-specificity-1 |
| Edit | Add `changes/partner-request-approval-per-unit` as a source spec. **Third recurrence** (after routing-specificity and the revive Noted entry, 3.4×). Tests ran ≈ 2.5× the design § 16 split, and the budget was raised three times (~1,450 → ~3,100 LOC), each through a tripwire stop that needed the owner. Raise the severity to High. |
| Severity | High |
| Status | applied (2026-12-04, merged into the digest row KZ-changes--partner-request-routing-specificity-1) |

### P5

| Field | Value |
|---|---|
| Kind | digest-update |
| Target | KZ-changes--migrate-ad-authentication-to-cognito--auth-flow-1 |
| Edit | Add `changes/partner-request-approval-per-unit` as a source spec. **Recurrence:** the T10 amendment recorded its closure sweep, but the sweep grepped only the spec's own files. A stale sentence in `reports/ai-context/role-assignment-email-catalog.md` cost two Reviewer FAILs (execution.md § T10 attempts 1–2). Recurrence note: the backward sweep covers every document that cites the amended behaviour (`reports/ai-context/`, `docs/specs/domain/*/agent-context.md`), not only the spec folder. |
| Severity | Medium |
| Status | applied (2026-12-04, merged into the digest row KZ-changes--migrate-ad-authentication-to-cognito--auth-flow-1) |

### P6

| Field | Value |
|---|---|
| Kind | guide-sync |
| Target | `docs/trd/trd.md` § 8.2 Authorization layers — after item 3. This is a content addition, not an ADR supersession; it carries no ADR number |
| Edit | "4. **Per-request unit check (partner and office requests)** — who may decide is read from the database per request: active user, active `crp_users`, `crp_admin_active` on, and `CRP-Admin` or a `crp:{0}:admin:*` permission in the request's own unit (`RoleMySQLDAO.findAdministeredUnitIds`). The `partnerRequestReviewer` interceptor gates the JSON routes; the manager re-checks after the row lock (CHG-PARTUNIT-001)." |
| Severity | Medium |
| Status | applied (2026-12-04) |

### P7

| Field | Value |
|---|---|
| Kind | factual-sweep |
| Target | `docs/ux-ui/design.md` screen inventory — § 4.13 Super Admin (line ~253) and the admin list (line ~234) |
| Edit | Stale: "- `superadmin/marloInstitutions.ftl`", a file deleted in CHG-PARTUNIT-001 T10. Remove that line. Replace "- `admin/marloInstitutions.ftl`" with "- `admin/marloInstitutions.ftl` (the only partner-request review screen; body `global/views/partnerRequests/reviewBody.ftl`)". |
| Severity | Low |
| Status | applied (2026-12-03, by epic/design-language-baseline T03, which rewrote docs/ux-ui/design.md §4: the superadmin line is gone and the admin row names the only review screen) |

### P8

| Field | Value |
|---|---|
| Kind | factual-sweep |
| Target | root `CLAUDE.md` (line ~201) and `AGENTS.md` (line ~285): "Honest state of testing in MARLO" |
| Edit | Stale: "36 test files exist under `marlo-web/src/test/java/`, 35 of them carrying `@Test` methods, 271 in total." Replace with: "154 test files exist under `marlo-web/src/test/java/`, 148 of them carrying `@Test` methods, 1,498 in total; a full `-am` run executes 1,491 (measured 2026-11-30)." This supersedes the figures of `changes--revive-local-partner-request-approval` P6 (same target, older numbers). At apply, pick this one and mark that one `superseded`. |
| Severity | Low |
| Status | applied (2026-12-04, reconciled: re-measured on staging, 169 files / 160 with @Test / 1,699 @Test) |

### P9

| Field | Value |
|---|---|
| Kind | guide-sync |
| Target | `docs/specs/domain/admin/agent-context.md` lines ~278 and ~461; `reports/ai-context/role-assignment-email-catalog.md` line ~509 |
| Edit | Repoint the spec citations after the archive move: `changes/partner-request-approval-per-unit` → `archive/2026-11-30-changes--partner-request-approval-per-unit`, and `docs/specs/changes/partner-request-approval-per-unit/probes/README.md` → `docs/specs/archive/2026-11-30-changes--partner-request-approval-per-unit/probes/README.md`. |
| Severity | Low |
| Status | applied (2026-12-04) |
