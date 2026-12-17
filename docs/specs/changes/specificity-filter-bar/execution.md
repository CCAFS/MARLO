# Specificity Filter Bar — Execution Log

## Document Control

| Field | Value |
|---|---|
| Spec ID | CHG-SPECFILT-001 |
| Spec Path | `changes/specificity-filter-bar` |
| Branch | `feature/specificity-previews` (worktree `../MARLO-specificity-previews`) |
| Approval Mode | gated |
| Started | 2026-12-17 |
| Leader | Claude Code session (T1) |
| Implementer / Reviewer | `akili-implementer` (sonnet) / `akili-reviewer` (opus) |

## Task Execution History

### CHG-SPECFILT-001-T01 — Baseline, then the two-row bar

#### Pre-flight (P-8) — settled 2026-12-17, before any T01 edit

| Item | Value |
|---|---|
| Code measured | `3f66a59bda` (instance started from this worktree before the spec commit; no T01 code deployed) |
| DB | throwaway copy `zz_specprev`, after the two staging TIP migrations ran (out of order) |
| Serializer | the archived CHG-SPECSIMP-001 FN-008 serializer: iframe fresh load of `/marlo-web/superadmin/marloParameters.do`, every named, enabled control of `forms[0]` in document order as `name␁type␁value` (radio/checkbox `value:checked`), joined by `\n`, sha256, first 16 hex |
| Result, load 1 | 1,659 controls, first `crps[0].parameters[18].id`, last `save`, hash **`cf75f527914f01c2`** |
| Result, load 2 | identical |
| P-8 outcome | **Confirmed UNVERIFIED → settled.** The baseline differs from the archived `f39d3699b5c9db3b` / 1,707: the staging merge removed the TIP specificities (`V2_6_0_20261214_1533__RemoveTipSpecificities.sql`), so fewer rows render. **`cf75f527914f01c2` / 1,659 is the FN-006 baseline for T02 step 6** |

Cargo PID 75677 (cwd = this worktree, checked with `lsof`) stopped by PID after the measurement; port 8080 free.

#### Attempt 1 — FAIL (2026-12-17)

- **Files changed:** `marloParameters.ftl`, `marloParameters.js`, `superadmin.css`, `global.properties`,
  `docs/specs/domain/parameters/agent-context.md`, `MarloParametersTemplateParseTest.java`.
- **Implementer verification:** red run of the new test on the unchanged template → `AssertionError: row 1 holds the
  visible count`; compile with wiped classes exit 0 (2437 / 1076 / 194); full suite 1,911 run, 0 failures, 6 skipped;
  parse test 18/18; falsifier 1 → `no visible summary text remains (FN-004)`, falsifier 2 → `a section chip carries a
  decorative check icon`, both reverted; cache-bust `ok … marloParameters.ftl:6/11 - ?20261217`; Checkstyle 0 → 0.
- **Evidence re-run (Leader-inline):** VERIFIED — same compile counts, `Tests run: 1911, Failures: 0, Errors: 0,
  Skipped: 6`, parse test 18/0, cache-bust ok on both references. The other `superadmin.css` references the script
  flags `STALE` are pre-existing; a grep shows no file outside `marloParameters.*` uses `spec-chip`, `spec-filter` or
  `spec-switch`, so none of them sees a changed rule.
- **Implementer Not Done / Assumptions (verbatim summary, no owed item, no blocker):** visible count is plain text,
  active state colours the whole text brand-dark semibold; the announce node keeps `data-prefix` / `data-pattern`;
  `marloParameters.filter.sections` no longer read, left in properties; dead rules `.spec-filter-label`,
  `.spec-filter-summary-body`, `.spec-filterbar-actions` removed; switch selectors moved to `.spec-filterbar
  .spec-switch`; cache-bust STALE on other FTLs is pre-existing.
- **Reviewer verdict: FAIL** (1 issue)
  1. **Discovered Issue:** `MarloParametersTemplateParseTest.java:281` still says `"the summary has a Clear all
     button"`. Clear all is now outside the summary live region, and the new test asserts exactly that, so a consumer
     test (P-5) carries a message that contradicts the markup.
     **Violated Rule:** `design.md` §Design Decisions, "Reversion challenge (Step 2.3)", point (2): "Clear all moves out
     of the summary block, so the test keeps passing on presence but the task updates its message."
     **Remediation:** change the message to describe what the assertion now checks (e.g. `"Clear all exists in the
     bar"`); leave the condition; re-run the parse test.
- **ADVISORY (attempt 1):** count active state colours the whole text, not only the number (raise at T02 owner check);
  a hovered zero chip keeps the brand-tint border (disabled rule sets no `border-color`); near the end group's wrap
  width, showing Clear all could change bar height (measure there in T02 too); `color-mix` has no fallback for
  Chrome/Edge < 111; agent-context addition is five lines, not one.

#### Attempt 2 — PASS (2026-12-17)

- **Files changed:** `MarloParametersTemplateParseTest.java` only — line 281 message `"the summary has a Clear all
  button"` → `"Clear all exists in the bar"`, condition unchanged; the rest of the file was swept, no other message
  describes the old layout.
- **Implementer verification:** `mvn -q -o -pl marlo-web -am test -Dtest=MarloParametersTemplateParseTest
  -DfailIfNoTests=false` exit 0, 18 run / 0 failures; Checkstyle 8.18 on the test file 0 → 0.
- **Evidence re-run (Leader-inline):** VERIFIED — wiped-class compile + full suite `mvn -o -pl marlo-data,marlo-web -am
  test` exit 0, compiled 2437 / 1076 / 194, `Tests run: 1911, Failures: 0, Errors: 0, Skipped: 6`.
- **Reviewer verdict: PASS** — the attempt-1 issue is resolved; a full re-audit of the 517-line diff finds FN-001…FN-004,
  FN-006 (structural half), DD-1…DD-6 and NF-001…NF-005 met; every token used is defined in `marlo-redesign.css`;
  `spec-chip` has no user outside the filter chips (P-4 holds).
- **ADVISORY (attempt 2):** `marloParameters.filter.sections=Filter by section` is no longer read anywhere; kept by the
  Implementer — leave as a deliberate leftover or remove in a later change (not in this task's scope).

#### T01 summary

| Field | Value |
|---|---|
| Final status | PASS |
| Attempts | 2 (attempt 1 FAIL: stale consumer-test message; attempt 2 PASS) |
| Effort | medium → high on rework |
| Requirements covered | FN-001, FN-002, FN-003, FN-004, FN-005 (DD-6 structure), FN-006 structural half, NF-001…NF-005 |
| Decisions made | P-8 settled at the pre-flight: baseline 1,659 / `cf75f527914f01c2` replaces the archived 1,707 / `f39d3699b5c9db3b`. Implementer choices recorded in attempt 1's assumptions (count active style, announce-node data attributes, removed dead rules, switch selector scope). No execute-time spec edit |
| Skills | impeccable-bridge, marlo-verify (marlo-commit at the commit step) |
| Issues encountered | Cache-bust script flags `STALE` on other FTLs that load `superadmin.css`: pre-existing, none of them uses a changed rule |
| Carried to T02 | Raise at the owner check: count active style colours the whole text, not only the number; hovered zero chip keeps the tint border; `color-mix` without fallback for Chrome/Edge < 111. Measure bar height (AC-005) also at the width where the end group first wraps |
| Running totals vs budget | Tasks 1 of 2; LOC ≈ 212 added / 73 removed (budget ~260); review rounds 2 of 3 (T02 owes one) — within budget, at the round limit |
| spawns | Implementer (sonnet) 23 calls, 141,933 tokens, ended complete; Reviewer (opus) 14 calls, 75,105 tokens, ended fail; Implementer (sonnet) 7 calls, 78,970 tokens, ended complete; Reviewer (opus) 12 calls, 74,506 tokens, ended complete |
| Final verification | VERIFIED; Reviewer PASS |
