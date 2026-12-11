# Kaizen Entry — bugfix/pr-2733-review-bugs

## Document Control

| Field | Value |
|---|---|
| Spec Path | `bugfix/pr-2733-review-bugs` |
| Date | 2026-12-11 |
| Branch | A2-2835-Fix-PR-2733-review-bugs (spec branch: every item below is pending for `staging`) |
| Archive Run | 1 |
| Approval Mode | pre-approved through `/akili-validate` (owner, 2026-12-10) |

## Metrics

| Signal | Value | Source |
|---|---|---|
| Tasks executed | 7 of 7 | tasks.md |
| Reviewer FAIL rework attempts | 2 (T05 ×1, premise P-22; T06 ×1, record-only). The T01 brief error was resumed without consuming an attempt | execution.md — T05 attempt 1, T06 attempt history, T01 *Spawns* |
| HALTs / FATAL_FAILs | 0 | execution.md |
| Pivots | 3, all Low impact: T06 P-3 (fifth `qaPopUpMultiple` caller), T05 FN-004 read-only (P-22), T06 L4 read-only (P-23) | execution.md — ## Pivot Record ×2; T06 *Owner decisions* |
| PRODUCT_BUGs | 0 | test-report.md |
| Judgment-day severe findings | Round 1: 4 confirmed (C-1..C-4), 1 suspect. Re-judgment 1: 1 confirmed, fix-caused (R2-C-1), 1 suspect. Re-judgment 2: 0 confirmed, 1 suspect true on re-run (R3-S-1). Terminal `ESCALATED`, design accepted by the owner | judgment.md |
| Validation FAIL / WARN | 0 / 8 (all applied or accepted) | validation-report.md §2, §11 |
| Budget | Tasks 7/7; review rounds 8/9; test LOC 482 vs ~380 (+27 %, tripwire at T03, owner raised it to ~480); branch total 673 after `/akili-test` | execution.md §2, design.md §17 |
| Tasks closed under `REVIEW_WAIVED` (by flag) | 1 — T01 `degraded-pair` (fixes written on `opus`, audit on `sonnet`), owner-approved | execution.md — ## REVIEW_WAIVED: T01 |
| Tasks closed under `REVIEW_SKIPPED` (by task) | 1 — T07, all four skip conditions tabulated, evidence re-run VERIFIED | execution.md — T07 *Review intensity* |
| Escaped defects (§3) | 0 against T07 | validation-report.md, test-report.md |
| Out-of-scope defects found | A2-2840, A2-2841, A2-2842 (T06); A2-2843, A2-2844 (security S-1, S-3, confirmed live) | execution.md §4 |

## Lessons

- **KZ-bugfix--pr-2733-review-bugs-1 — The spec treated a read-only page as the edit page minus its inputs.**
  (Product + Methodology, High)
  - Root cause: FN-004 and the T06 L4 check described read-only rendering without tracing the `editable=false` branch.
    In MARLO that branch renders its own markup: `customForm.input` writes a hidden input carrying the saved value
    (`forms.ftl:28-33`). Edit-only markup that a read-only page lacks can also switch JS off: `updateAllianceTab()`
    keys on a `select` that is not rendered there (`projectStudy.js:748-766`). Read-only was never given its own
    `live-path` row, although the Premise Ledger treats a flag as a branch point.
  - Evidence: execution.md — ## Pivot Record: T05 (FN-004 read-only premise, T05 attempt 1 FAIL); T06 *L4 read-only:
    refuted expectation* and *Owner decisions* (second T06 Pivot); design.md §16 rows P-22 and P-23.
  - Standardization: → P1 (local), P2 (upstream)

- **KZ-bugfix--pr-2733-review-bugs-2 — Premise Ledger citations were not run at the base commit they claim.**
  (Product + Methodology, Medium)
  - Root cause: the fixes already sat in the working tree when the design was written. Each Premise Ledger citation
    was written from a source other than a fresh run at `865ea70385`, the commit each row claims:
    - P-11 took the constructor line from the working tree (`:353` on the branch, `:351` at base);
    - P-8 gave `setIndex` lines that do not reproduce at base;
    - the round-1 fix counted "43 managers" from a hand-cut `awk` range. The signature runs to `:399` and holds 66.

    Judgment-day caught all three. Together they cost one confirmed severe finding per round and the `ESCALATED`
    terminal state.
  - Evidence: judgment.md — round 1 C-1, C-2; re-judgment 1 R2-C-1; design.md §16 row P-11 (corrected citation).
  - Standardization: → P3 (local), P4 (upstream)

## Noted, not a lesson

- **Recurrence of `KZ-changes--partner-request-routing-specificity-1`** (test LOC under-budgeted). The budget applied
  the standardized per-case rule (4 cases × ~28) plus a harness estimate of ~70 and ~85. Each render test still ran
  +27 %: the harnesses measured ~116 and ~142 LOC, because they load the real macros. Recorded as P5.
- **Recurrence of `KZ-changes--migrate-ad-authentication-to-cognito--auth-flow-1`** (no closure sweep after a later
  change). `/akili-test` added a third render test, and two later commits pushed the branch. Neither change was swept
  forward: `design.md` still said "two render tests", `execution.md` §4 "six commits … nothing pushed", and the
  `judgment.md` state line was out of date. Validation W-1 and W-6 caught them. Recorded as P6.
- T06 attempt 1 FAIL (a screenshot cited for a message it does not show; an activity description read as its title)
  was caught because the Reviewer opened every screenshot. `KZ-changes--partner-request-approval-per-unit-2` worked
  as standardized.
- The T01 Reviewer brief carried a literal `DIFF_PLACEHOLDER` instead of the diff. The Reviewer refused to give a
  verdict; 40,580 tokens were spent and no attempt was consumed. First occurrence.
- P-3 counted four `qaPopUpMultiple` callers; the T01 Reviewer found a fifth (`safeguard.ftl:44,47`). The original
  search is not in the committed record, so no root cause can be confirmed. Impact was Low.
- `test-report.md` first said "1716 pass" of 1717 and counted the 6 skipped tests as passed (validation §8.3).
  First occurrence of an arithmetic error in a summary figure.
- Cache-bust (W-3): the params carry the edit date (12-10) while the commits are dated 12-11, so the script prints
  STALE. This comes from a fix-first spec committing a day after the edit. The owner accepted it; first occurrence.
- The Tester found an FN-003-a coverage gap (no assertion on the displayed publication text) after T03 closed on a
  Reviewer PASS, and added `OicrCommunicationsReadOnlyDisplayRenderTest`. The author ≠ tester separation added
  value.
- T01's `degraded-pair` waiver is structural when a session writes fixes on `opus` before the spec exists: the
  registry's T3 is then the author's model. Watch for it in other fix-first specs.
- `akili doctor --agents` again reports the four personas `UNMARKED` and the retired `nestjs-expert` at
  `CLAUDE.md:370` and `AGENTS.md:454`. Both are already tracked
  (`bugfix--submit-unsubmit-email-defects.md` P7, deferred; `docs/specs/audits/drift-2026-12-10.md` L26, M37), so
  no new item is added.
- Archive constitution sync (Step 3):
  - no `## Constitution Impact` block, so no `guide-sync`;
  - no root-guide claim falsified by this cycle, so no `factual-sweep`;
  - no ADR overturned, so no `trd-adr`;
  - not a family child, so no `family.md` row to flip.

## Pending Items

### P1

| Field | Value |
|---|---|
| Kind | standardization |
| Target | `reports/ai-context/frontend-composition-map.md` (new bullet after the *Captured blocks are markup, not strings* item) |
| Edit | New bullet: "Read-only is a branch, not the edit page minus its inputs: the `!editable` branch of `customForm.input` renders a hidden input carrying the saved value (`forms.ftl:28-33`), and JS keyed on edit-only markup can switch off there (`projectStudy.js` `updateAllianceTab()` reads a `select` a read-only page does not render, A2-2840). A requirement, premise or live check about a read-only page cites the `!editable` branch it relies on. Source: `docs/specs/archive/2026-12-11-bugfix--pr-2733-review-bugs/` (P-22, P-23)." |
| Severity | High |
| Status | pending |

### P2

| Field | Value |
|---|---|
| Kind | upstream |
| Target | methodology |
| Edit | `/akili-specify` Step 2.2, Premise Ledger, *Blast-radius triggers*, `live-path` row: extend the branch-point examples "(a portfolio, an API version, a flag)" to "(a portfolio, an API version, a flag, a permission or edit mode such as read-only)", so a requirement about a read-only or disabled view gets its own dispatch chain. |
| Severity | High |
| Status | pending |

### P3

| Field | Value |
|---|---|
| Kind | standardization |
| Target | `docs/specs/general-setup/design.md` § *Authoring rules learned from past specs (kaizen)* (new bullet) |
| Edit | New bullet: "**Run citations at the base.** When the fix already sits in the working tree (a bug spec written after its fix), every Premise Ledger citation is pasted from a run of `git show <base>:<path>` at the row's *Verified at* commit; working-tree lines, recalled lines and hand-cut ranges are not citations." |
| Severity | Medium |
| Status | pending |

### P4

| Field | Value |
|---|---|
| Kind | upstream |
| Target | methodology |
| Edit | `/akili-specify` Step 2.2, Premise Ledger, citation rule (a) *As run*: add "When the working tree differs from the *Verified at* commit (a fix already applied, uncommitted work), the citation runs against that commit (`git show <sha>:<path>`), never against the working tree." |
| Severity | Medium |
| Status | pending |

### P5

| Field | Value |
|---|---|
| Kind | digest-update |
| Target | `KZ-changes--partner-request-routing-specificity-1` |
| Edit | Add `bugfix/pr-2733-review-bugs` to the **recurred in** list of the Source Spec cell; severity stays High. Extend the Lesson cell with: "plus the harness at its measured size: a FreeMarker render test that loads the real macros needed ~115–140 LOC". Recurrence: `design.md` §17 priced 4 cases × ~28 + ~70/~85 harness; actuals 228 and 254, each +27 %, budget tripwire at T03 (`execution.md` §2). |
| Severity | High |
| Status | pending |

### P6

| Field | Value |
|---|---|
| Kind | digest-update |
| Target | `KZ-changes--migrate-ad-authentication-to-cognito--auth-flow-1` |
| Edit | Add `bugfix/pr-2733-review-bugs` to the **recurred in** list of the Source Spec cell; severity stays High. Recurrence: a downstream phase (`/akili-test` adding a third test; two later commits and a push) changed figures without a forward sweep, which left "two render tests", "six commits … nothing pushed" and a stale `judgment.md` state line. Caught by validation W-1 and W-6. |
| Severity | High |
| Status | pending |
