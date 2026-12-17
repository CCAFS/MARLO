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

### CHG-SPECFILT-001-T02 — Live verification and owner check

#### Attempt 1 — measured, awaiting owner decision (2026-12-17)

- **Environment (Leader):** packaged from the worktree at `39c79d27eb`, cargo started from the worktree on
  `127.0.0.1:8080` (DB `zz_specprev`), logged in with the local test account (helper deleted after use).
- **Implementer (sonnet) readings** — full detail in `probes/t02-live-verification.md`, four screenshots beside it:

| AC | Reading | Leader adjudication |
|---|---|---|
| AC-001 | First chip `left` equal on every chip line (562 at 1061 px; 146 at 640 px); Expand/Collapse `border-style: none`; end-group items on one line with equal vertical centres (401.8), tops differ by item height (388.0–393.8) | PASS — "share one `top`" appears only in tasks.md; the requirement is "wraps as a unit", met |
| AC-002 | 13 chips, 28 px; Projects + Innovations → 2 check icons, `aria-pressed` true / "All sections" false | PASS |
| AC-003 | Feedback (0) `aria-disabled="true"`, tabIndex 0, focusable; click and real Enter change nothing; a pressed chip made 0 by search stays enabled and unpresses | PASS |
| AC-004 | "Showing 84 of 84" → "Showing 31 of 84"; Clear all `hidden` with no filter; live region "Active filters: Projects, Innovations (31 of 84)", count once; focus on search after Clear all | PASS |
| AC-005 | 1061 px: 124 / 124 px. [advisory] 640 px: 193.5 / 227.5 (+34, check icons widen two chips, "System" wraps to a 4th line); 806.75 px (end-group wrap): 158 / 193.5 (+35.5) | AC-005 PASS as written; **spec tension**: FN-005 says "at a given width", DD-6's premise (only Clear all shows/hides) is false at narrow widths. Escalated to the owner |
| AC-006 | Two fresh loads: 1,659 controls, `cf75f527914f01c2` | PASS — equal to the T01 baseline |
| NF-006 | Fragment reload restores count (6 of 84), chips, switch, search; Expand/Collapse toggle `aria-expanded` | PASS |

- **Falsifier (a):** `aria-disabled` removed in the DOM → click pressed the zero chip, fragment gained `s:feedback`,
  "Showing 0 of 84" and the empty state showed (red), then restored. **(b):** pre-change 130 / 170 px vs now 124 / 124.
- **Disqualifier checks:** `superadmin.css?20261217` and `marloParameters.js?20261217` referenced; the new-only rule
  `.spec-filterbar-sections-label` computes `text-transform: uppercase`; all actions after script init.
- **Owner-check facts:** active count styles the whole text (rgb(1, 92, 125), weight 600); a hovered zero chip's border
  turns rgb(190, 223, 236) from rgb(203, 213, 222), still dashed; `color-mix` at `superadmin.css` lines 594 and 951
  with no fallback.
- **Implementer assumptions:** 640 px bar width needed a 753 px window; AICCRA block starts collapsed after reload (not
  compared to the old build); non-Enter clicks dispatched with `element.click()`; Debug Panel overlay in screenshots.
- **Status:** `[ ]` held — the FN-005 tension and the HITL owner check are open. No Reviewer spawned yet.
- spawns: Implementer (sonnet) 62 calls, 150,581 tokens, ended complete
- **Owner decision (2026-12-17, in chat):** "sí, ve por A y doy por buena la barra".
  - FN-005 tension → **option A**: FN-005 amended (desktop width 1061 px; narrower widths MAY grow by one line while
    filtered). DD-6 rationale corrected to match. Execute-time spec edits: `requirements.md#FN-005`, `design.md#DD-6`.
    Correction closure: grep of "at a given width" / "nothing in it is shown or hidden" over the spec folder → only this
    log's history line remains (append-only, kept). Option B (reserve check-mark and Clear all widths) rejected.
  - **HITL owner check: approved.** The bar as built is accepted, including the three noted details (whole count text
    styled when active, tinted border on a hovered zero chip, `color-mix` without fallback for Chrome/Edge < 111).
- **Reviewer verdict (T02 attempt 1): FAIL** (1 issue, in a Leader spec edit)
  1. **Discovered Issue:** `requirements.md` line 14 (Answer first) still promised "a bar whose height does not change
     when a filter is applied" with no width limit, contradicting the amended FN-005; the correction sweep had searched
     only the exact old phrases.
     **Violated Rule:** `requirements.md#FN-005` as amended 2026-12-17.
     **Remediation:** reword to match FN-005, list it as an execute-time spec edit, sweep by meaning.
- **Fix (Leader, spec document only):** Answer first now reads "…when a filter is applied at the desktop width
  (FN-005)"; FN-005 title and its index row read "Height does not change at the desktop width". Sweep by meaning
  (`height|does not change|constant|same size|jump` over requirements, design, tasks): the remaining hits are
  measurement rows (AC-002, AC-005, defect-classes table, tasks T01/T02 steps, P-6) and state no width-free rule.
- **ADVISORY (T02 attempt 1):** tasks.md step 1 still says "share one `top`" (Leader ruling: one line, equal centres —
  see the AC table above); cargo stop for T02 to be recorded at close; screenshots show the session's initials badge and
  the Debug Panel (no names, emails, credentials or paths); AC-006 hash taken in a non-editable view state, same as the
  baseline; cache-bust read from tag references, not the network panel, backed by a new-only rule being applied.
- **Cargo:** PID 84797 (cwd = this worktree, checked with `lsof`) stopped by PID after the T02 measurements; port 8080 free.
- **Budget tripwire (2026-12-17):** review rounds would reach 4 against a budget of 3. Stopped and escalated; owner in
  chat: "sí, autoriza la cuarta ronda y deja las capturas". Fourth round authorized, scoped to the FN-005 wording fix;
  the four screenshots are kept as captured (initials badge and Debug Panel accepted).

#### Attempt 2 — PASS (2026-12-17)

- **Files changed (Leader, spec documents only):** `requirements.md` (Answer first, FN-005 title, FN-005 index row).
- **Evidence re-run:** no command to re-run (document-only fix); T02's live evidence is unchanged from attempt 1.
- **Reviewer verdict: PASS** — the fix resolves the attempt-1 issue; the Reviewer's own sweep
  (`height|does not change|constant|same size|jump|stable|shift|never changes|always the same|fixed height|reflow` over
  requirements, design, tasks, the probe and the mockup) finds no remaining width-free height promise in normative
  text; the T02 evidence verdict stands.
- **Noted, not changed:** the probe's AC-005 heading and a CSS comment in the frozen, owner-approved mockup say "height
  does not change" without a width; both are scoped by the rows beside them.

#### T02 summary

| Field | Value |
|---|---|
| Final status | PASS |
| Attempts | 2 (attempt 1 FAIL: width-free height promise left in a Leader spec edit; attempt 2 PASS) |
| Requirements covered | FN-001…FN-006 live halves, NF-003, NF-006; AC-001…AC-007 |
| Decisions made | AC-001 "share one `top`" ruled met (one line, equal centres; requirement is "wraps as a unit"). FN-005 amended to the desktop width (owner option A). Execute-time spec edits: `requirements.md#FN-005` (+ Answer first, index row), `design.md#DD-6` |
| HITL | Owner approved the bar ("doy por buena la barra"), screenshots kept as captured |
| Running totals vs budget | Tasks 2 of 2; LOC ≈ 213 added / 74 removed (budget ~260); review rounds 4 of 3 — over by one, stopped at the tripwire and authorized by the owner |
| spawns | Implementer (sonnet) 62 calls, 150,581 tokens, ended complete; Reviewer (opus) 16 calls, 70,356 tokens, ended fail; Reviewer (opus) 7 calls, 50,163 tokens, ended complete |
| Cargo | Measurement instance PID 84797 stopped by PID; a later instance (PID 86603) was started at the owner's request for a live look and stays up until the owner asks to stop it |
| Final verification | Reviewer PASS |

## Summary

Both tasks are `[x]`. T01 built the two-row bar (commit `39c79d27eb`); T02 verified it live at 1061 px and 640 px, with
the posted field set unchanged (1,659 / `cf75f527914f01c2`), and the owner approved it. Review rounds ran one over budget
(4 of 3) with owner authorization; LOC stayed within budget. Next: `/akili-validate changes/specificity-filter-bar`.
