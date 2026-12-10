# Kaizen Entry — changes/fix-status-justification-ux

## Document Control

| Field | Value |
|---|---|
| Spec Path | `changes/fix-status-justification-ux` |
| Date | 2026-12-10 |
| Branch | staging |
| Branch Context | default — apply-capable. No `Integration Branch:` pin; `Default Branch: staging` |
| Archive Run | 1 |
| Approval Mode | gated |

## Metrics

| Signal | Value | Source |
|---|---|---|
| Tasks executed | 4 (T01–T04; T01/T02 superseded by the 2026-12-09 revision) | tasks.md |
| Reviewer FAIL rework attempts | 2 (T03 rounds 1 and 2, both spec-consistency: stale "blocked save" text after the DD-3 revision) | execution.md — T03 Review |
| HALTs / FATAL_FAILs | 0 | execution.md |
| Pivots | 0 `## Pivot Record` blocks. 1 requirement revision of Pivot weight: FN-001 changed from "block the save" to "save with warnings" (DD-3), plus DD-4 | execution.md — Revision 2026-12-09; requirements.md Decision Log |
| PRODUCT_BUGs | 0 | test-report.md |
| Judgment-day severe findings | none run | — |
| Validation FAIL / WARN | 0 / 4 (W-2, W-3 closed; W-1, W-4 accepted) | validation-report.md §2 |
| Tasks closed under `REVIEW_WAIVED` (by flag) | 0 | execution.md |
| Tasks closed under `REVIEW_SKIPPED` (by task) | 1 (T02, manual browser test) | execution.md — T02 |
| Escaped defects (§3) | 1 in a reviewed task: the T01 guard (Reviewer PASS) reverted the status, lost the user's edits and deleted the draft behind "correctly saved". Found by `/akili-review` of PR #2733, finding F-5, after merge into `staging` | execution.md — Revision 2026-12-09 |
| Budget | 2 tasks / ~20 LOC / 1 review round → 4 tasks / net −2 LOC / 4 review rounds | execution.md header, T04 budget line |
| Drift attributable to this spec | none in `audits/drift-2026-12-10.md` beyond M29 (status rows, closed at this archive) | drift-2026-12-10.md |

## Lessons

- **KZ-changes--fix-status-justification-ux-1 — The save-validation companion doc states that invalid fields block a save; MARLO saves with warnings.** (Product, High)
  - **Root cause (5W1H):** the spec listed `reports/ai-context/save-validation-matrix.md` as its companion. That doc says the Projects Description save is blocked by "invalid fields/errors" (matrix row) and that "a non-empty invalid field set … should be treated as save blockers" (Note 3); TRD §5.1 step 5 repeats it. In the code, only Struts errors (`addFieldError` / `addActionError`) stop a save; the invalid field map is stored in `section_statuses.missing_fields` and enforced at Submit. Designed on that premise and on the bug report's "data not saved", T01 added the codebase's only save-blocking guard. Its SUCCESS redirect then discarded the user's edits behind "correctly saved", passed review and a browser test that checked only the blocked field, reached `staging`, and was caught only by the release-PR review.
  - **Evidence:** requirements.md — header (companion docs) and Decision Log 2026-12-09 (rationale 1–2); execution.md — Revision 2026-12-09 (F-5 red run); test-report.md C1, C2, C5 (status saved, justification in `missing_fields`); `reports/ai-context/save-validation-matrix.md` row "Projects Description" and Note 3.
  - **Standardization:** → P1. The TRD §5.1 step 5 wording is left to the TRD refresh recommended by `audits/drift-2026-12-10.md` (Next Steps item 3), noted below.

- **KZ-changes--fix-status-justification-ux-2 — Test cleanup restored only the edited phase row; the save had replicated to 14 later phases.** (Product, Low)
  - **Root cause:** the T02 cleanup ran one `UPDATE … WHERE id=23240`. A MARLO save replicates forward to every later phase (`getNext()`), so the test values stayed in phases 430–443 of the local copy for five days, until the T04 cleanup queried all phases. The Tester persona states the replication invariant for assertions (past phases unchanged) but not for cleanup.
  - **Evidence:** execution.md — T02 Cleanup; T04 Cleanup ("The save replicated forward: phases 430–443 (14 rows)" and the note on T02).
  - **Standardization:** → P2

## Noted, not a lesson

- **Recurrence of `KZ-changes--migrate-ad-authentication-to-cognito--auth-flow-1`** (closure sweep on amendment): the DD-3 revision left "blocked save" text across design §1/§2/§4/§11–§14/§17, tasks §5/§8 and requirements §7, and cost two Reviewer FAILs (execution.md — T03 rounds 1–2). Recorded as P3, a `digest-update`.
- The T02 browser test (REVIEW_SKIPPED) asserted the blocked field, the banner and the editable page, but not what happened to the user's *other* edits or the draft — the side effect F-5 later exposed. Subsumed by lesson 1; watch for a second occurrence of "a test of a blocked path does not check collateral state".
- Budget overrun (1 → 4 review rounds) came from the revision, not from the original task; below the bar for `KZ-changes--password-login-switch-2`, which targets security and cross-spec tasks.
- W-1: validation ran on the same model and session as the T03 author, because the registry has no third alias strong enough for T3. Mitigated by a fresh-context Reviewer and a haiku Tester.
- TRD §5.1 step 5 ("checks `hasErrors()` / invalid field map and either returns INPUT or proceeds") carries the same false premise as P1's target; it belongs to the TRD refresh, not to a 1–3 line kaizen edit.

## Pending Items

### P1

| Field | Value |
|---|---|
| Kind | standardization |
| Target | `reports/ai-context/save-validation-matrix.md` |
| Edit | Row "Projects Description", last cell: `invalid fields/errors block save` → `Struts errors block save; invalid fields save with warnings (missing_fields, enforced at Submit — CHG-STATUSJUST-001 DD-3)`. Note 3 → `3. Only Struts errors (addFieldError / addActionError, hasErrors()) block a save. The invalid field map does not: it is stored in section_statuses.missing_fields and enforced at Submit. A guard that blocks a save on a missing field is a pattern change, not a fix (CHG-STATUSJUST-001, F-5).` |
| Severity | High |
| Status | applied (2026-12-10) |

### P2

| Field | Value |
|---|---|
| Kind | standardization |
| Target | `.agents/tester.md` — the invariants table (appended as its last row, after **Delete chains**; personas are append-only) |
| Edit | Append the row: `\| **Test cleanup on phased data** \| Restore every phase the save replicated to — the edited row and all later phases — and verify with a query over the phase range, not only the edited row \|` |
| Severity | Low |
| Status | applied (2026-12-10) |

### P3

| Field | Value |
|---|---|
| Kind | digest-update |
| Target | `KZ-changes--migrate-ad-authentication-to-cognito--auth-flow-1` |
| Edit | Add `changes/fix-status-justification-ux` to the **recurred in** list of the Source Spec cell; severity stays High. Recurrence: the DD-3 revision was not swept across design/tasks/requirements and cost two Reviewer FAILs (execution.md — T03 rounds 1–2). |
| Severity | High |
| Status | applied (2026-12-10) |

### P4

| Field | Value |
|---|---|
| Kind | standardization |
| Target | `.agents/tester.md` — invariants table, row **Save pipeline order** |
| Edit | The row tells the Tester to "assert that an invalid payload **does not** reach persistence" — the same false premise P1 corrected: a payload with missing required fields is saved with warnings. Proposed wording for the second sentence: `Assert that a payload with Struts errors does not reach persistence, and that one with only missing required fields is saved and listed in section_statuses.missing_fields`. Found while applying P1; not yet approved. Changing an existing persona line is a rewrite, not an append, so it needs explicit approval or the persona-merge epic |
| Severity | Medium |
| Status | pending |
