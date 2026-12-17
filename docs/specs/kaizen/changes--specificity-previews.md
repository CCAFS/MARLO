# Kaizen Entry — changes/specificity-previews

## Document Control

| Field | Value |
|---|---|
| Spec Path | `changes/specificity-previews` |
| Date | 2026-12-15 |
| Branch | `feature/specificity-previews` (spec branch; apply-capable branch is `staging`) |
| Archive Run | 1 |
| Approval Mode | gated |

## Metrics

| Signal | Value | Source |
|---|---|---|
| Tasks executed | 7, plus the Pre-flight baseline | `tasks.md` §3 |
| Reviewer FAIL rework attempts | 3 (T02 ×1, T05 ×1, T06 ×1) | `execution.md`: T02, T05, T06 attempt 1 |
| HALTs / FATAL_FAILs | 0 | `execution.md` |
| Pivots | 0; one spec tension resolved by amending AC-003 | `execution.md` T04 gate decision |
| Budget tripwires | 2 (after T03: test LOC +31 %; during T06: prod 952 vs ~900) | `execution.md` tripwire blocks |
| PRODUCT_BUGs | n/a (no `test-report.md`) | — |
| Judgment-day severe findings | none recorded | `design.md` |
| Validation FAIL / WARN | 0 / 3 (R1 fixed in validation, R2 accepted, R3 deferred to dev) | `validation-report.md` §11 |
| Tasks closed under `REVIEW_WAIVED` / `REVIEW_SKIPPED` | 0 / 0 | `execution.md` |
| Escaped defects | 1: two non-boolean specificities had no metadata, found at `/akili-validate` after T06 closed | `validation-report.md` §6 CT-001, R1 |
| Drift attributable | none (`audits/drift-2026-12-10.md` predates the spec) | — |

## Lessons

- **KZ-changes--specificity-previews-1 — A coverage set was enumerated with the spec's own definition instead of the consumer's query.** (Product + Methodology, Medium)
  - Root cause: CT-001 says "every specificity key". The T06 settling command enumerated `category = 2 AND format = 1`, the definition the spec used for a specificity. The Specificities tab renders every `category = 2` row, so `project_website_year_value` (format 3) and `system_otp_excluded_email_domains` (format 4) shipped with no metadata and fell under *Other*. The `comm -3` completeness check compared the JSON with the same narrowed query, so it could not see the gap.
  - Evidence: `execution.md` T06 part A, "P-11 settled" (the DB command); `validation-report.md` §6 CT-001 and §11 R1.
  - Standardization: → P1 (local), P2 (upstream)

- **KZ-changes--specificity-previews-2 — A conditional user approval at a gate was not carried into the next Implementer brief.** (Methodology, Medium)
  - Root cause: at the T06 tripwire stop the user approved the area assignment on a condition: note `crp_multiple_coa` in `agent-context.md`. The Leader recorded the condition in `execution.md` (Resolution, item 2), but the part-B brief listed only the area changes. The Reviewer failed attempt 1 on the missing note. AKILI's brief contract copies Reviewer forward pointers and Active Lessons, but no rule names the conditions attached to a user approval as owed items.
  - Evidence: `execution.md` budget tripwire during T06, Resolution item 2; T06 attempt 1, part B, Reviewer FAIL.
  - Standardization: → P3 (upstream)

## Noted, not a lesson

- **Inert scope falsifier (T05).** The task's falsifier ("drop the scope → Global Units changes") could not go red: no spec selector matches anything on that screen. `/akili-specify` Falsifiability item 1 already names the inert fixture, so this was an application miss at specify time, not a missing rule. It was caught at execution, and a sensitivity probe stood in for it.
- **The P-11 regex undercount.** The task's literal regex found 49 of 85 keys. The DB enumeration settled the premise, so nothing was lost. It feeds lesson 1's recurrence check: a premise's settling command is itself a coverage claim.
- **T02 FAIL.** The task text named memoising one getter, while design §12 required two. Below the bar: the Reviewer caught it at once. It is a "task restates the design narrower" signal, noted here for recurrence.
- **Implementer over the 60-call bound (T07, ~62 calls, no checkpoint).** This is a recurrence of the UNMARKED-persona item `bugfix--submit-unsubmit-email-defects.md` P7 (deferred 2026-12-04). That item already covers it; no new item.
- **Budget tripwires ×2.** Production overrun came from the Java value class (~400 against ~120) and the CSS block (~199 against ~90). The test overrun is the pattern KZ-changes--partner-request-routing-specificity-1 already predicts. Estimation variance, so no new lesson.
- **Follow-ups that are not lessons:**
  - P-6 CDN check and R3 detector URL scan on dev (Kenji);
  - D3 enforcement epic (option B leaning: a migration-scanning test, changes TRD MO-1).

## Pending Items

### P1

| Field | Value |
|---|---|
| Kind | standardization |
| Target | `docs/specs/general-setup/task.md` |
| Edit | Under the verification guidance, add: "A coverage claim over a set ('every key', 'every row') enumerates the set with the query of the code that consumes it (the screen or reader), cited at `file:line`, not with the spec's own definition; and the completeness check compares against that same query." |
| Severity | Medium |
| Status | pending |

### P2

| Field | Value |
|---|---|
| Kind | upstream |
| Target | methodology |
| Edit | `/akili-specify` Premise Ledger, `existence`/`data-env` rows: a premise that enumerates a set a requirement must cover ("every X") cites the consuming code's own query as its predicate; a settling command that uses the spec's definition instead is a narrowed enumeration. Source: KZ-changes--specificity-previews-1. |
| Severity | Medium |
| Status | pending |

### P3

| Field | Value |
|---|---|
| Kind | upstream |
| Target | methodology |
| Edit | `/akili-execute` Step 2.2 brief contract: add a bullet. "Conditions the user attached to an approval at a gate (tripwire, HITL, sign-off), as recorded in `execution.md`, are copied into the next brief of the affected task as owed items, never left only in the log." Source: KZ-changes--specificity-previews-2. |
| Severity | Medium |
| Status | pending |
