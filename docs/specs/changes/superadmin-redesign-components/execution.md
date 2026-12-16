# Redesign Components On The Specificity Screens — Execution Log

## Document Control

| Field | Value |
|---|---|
| Spec ID | CHG-SUPREDES-001 |
| Spec path | `changes/superadmin-redesign-components` |
| Branch | `feature/specificity-previews` (worktree `../MARLO-specificity-previews`) |
| Approval Mode | gated |
| Leader | Claude Code session, `opus` (T1) |
| Wrappers | `.claude/agents/akili-implementer.md` (sonnet), `akili-reviewer.md` (opus) |
| Persona state | `akili doctor --agents`: personas UNMARKED. The drift was accepted on 2026-12-14 and its fix is pending on staging, so the Leader proceeded |
| Started | 2026-12-16 |

## Task Execution History

### Pre-flight — PASS (2026-12-16)

- **Evidence:** [`probes/preflight-baselines.md`](probes/preflight-baselines.md).
- **Markup baseline:** 5 normalised hashes (two Settings panes, two Roles panes, page `div.buttons`), stable across two reads.
- **DB baseline:** 4 table readings at start, after the catalog save, and after the parameters save. The start dump is kept in session scratch for T03.
- **Geometry baseline:** overflow 0 on both screens at 1280×800 and 1024×800, measured in a same-origin iframe because window resizing had no effect.
- **Decisions made — execute-time spec edit.** `design.md` §7 row "Main form first" and Premise Ledger row P-3 named `specificitySectionsForm` as the form; it is the form's class, and its id is `specificitySections` (`specificitySections.ftl:33`; live `form.id`). The count claim (one form) holds and the meaning of no requirement changes. The forward sweep for `specificitySectionsForm` over the spec folder found 2 hits, both corrected. The backward sweep found no other file citing P-3.
- **State left:** the DB is at the "after parameters save" state; T03 restores the start dump first. cargo was stopped before T01 (concurrency rule).

### Spec tension before T01 — owner amendment (2026-12-16)

- **Tension.** NF-001 / DD-1 scoped every new selector under `.specificitySections`. That class sits on `div.borderBox` inside the form (`specificitySections.ftl:35`). Design §6.1, however, places the save bar as a direct child of the form, outside that box. Both clauses cannot hold.
- **Options presented:**
  1. Scope the bar under the form class `.specificitySectionsForm`.
  2. Add `specificitySections` to the form.
  3. Move the bar inside the box.
- **Owner answer:** "sí, aplica la enmienda 1 y lanza T01".
- **Edits:**
  - `requirements.md` NF-001;
  - `design.md` DD-1;
  - `tasks.md` T01 Scope (the `superadmin.css` bullet) and its Done-when selector line.

  Each is marked "owner amendment 2026-12-16".
- **Sweep.** Forward sweep for "scoped under" / "every new selector" / "under `.specificitySections`" over the spec folder: 4 sites, all updated. AC-006 ("starts with a namespace") needed no change. The backward sweep found no other document citing NF-001's selector scope.

### CHG-SUPREDES-001-T01 — Sections screen: card, button variants, save bar with state — PASS (2026-12-16)

- **Implementer attempts:** 1.
- **Requirements covered:** UI-001 (all clauses), UI-002 (all clauses), NF-001 (as amended), NF-002, NF-004, NF-005 for the sections FTL. Live behaviour is T03's.

**Attempt 1**

- **Files changed:**
  - `specificitySections.ftl` (+43/−31)
  - `superadmin.css` (+167/−14)
  - `specificitySections.js` (+23)
  - `global.properties` (+2)
  - `SpecificitySectionsTemplateParseTest.java` (+81)
- **Implementer verification:**
  - Clean build `mvn -o -pl marlo-data,marlo-web -am install`: exit 0, Compiling 2442 / 1081 / 184, `Tests run: 1868, Failures: 0, Errors: 0, Skipped: 6`.
  - Checkstyle delta on the test file: 0.
  - Literal grep: 0 lines. Namespace grep: 0 lines.
  - `cache-bust-check.sh`: `specificitySections.ftl:5` and `:6` ok at `?20261216`.
  - i18n: two lines, no apostrophes or braces.
  - Consumers grep over `marlo-web/src/test`: only `SpecificitySectionsTemplateParseTest`.
- **Red runs (observed in T01, as the greenfield prediction required):**
  1. Remove `button-save` → `theSaveControlKeepsItsNameAndTheLoadingOverlayClass`: `AssertionError: Save keeps name="save" and button-save (global.js binds the loading overlay to it): [@s.submit type="button" name="save" ]`.
  2. Wrap the bar in `div.buttons` → `theSaveBarIsADirectChildOfTheFormAndNotInsideAButtonsWrapper`: `AssertionError: the save bar must not sit inside an element with class buttons (global.js would float it): buttons`.
  3. Drop `spsec-up` → `everyHookThePageScriptFindsItsControlsByIsStillInTheTemplate`: `AssertionError: the page script finds a control by spsec-up, the template must keep it`.

  Each was restored and checked with `cmp`.
- **Evidence re-run:** Leader-inline, VERIFIED. The same build gave exit 0 with the same three compile counts and the same test totals. Both greps returned 0 lines. `cache-bust-check.sh` gave the same ok lines, plus `STALE marloParameters.ftl:11 - ?20261215-5`, which is owned by T02 per the scope rule and is not a T01 defect.
- **Reviewer:** `PASS`, opus, checklist mode. All hooks are kept on the same elements; the Save contract holds; DD-3 is complete; all 16 tokens used are defined in `marlo-redesign.css`; collision resets are at class weight; the `:focus-visible` ring and reduced motion are present; the CSS forces no last-row overlap.
- **ADVISORY (4R, not gating):**
  - *Reliability:* the 600 ms dirty-announce `setTimeout` is never cleared. A second move within 600 ms can be overwritten. Check with a screen reader in T03.
  - *Readability:* the `.spsec-btn:hover:not(:disabled).spsec-btn--primary` ordering dodges the literal grep's `--x:` false match. It deserves a comment.
  - *Delivery:* T02 must bump `marloParameters.ftl` to a `?20261216[-N]` param.
  - *Test:* the tag-stack scan is regex-based; presence only (already disclosed).
- **Not Done / Assumptions (Implementer, carried verbatim in substance; no owed item, so no continuation):**
  - (a) The hover selectors were reordered because of the literal-grep false positive on `--primary:hover`.
  - (b) `h4.sectionTitle` moved inside the card head (UI-001: the head holds the title and help text).
  - (c) `borderBox` was kept on the card, with its padding, shadow and hover reset under `.specificitySections.borderBox`.
  - (d) The dirty announcement is deferred 600 ms after a move or add announcement; a toggle has no announcement of its own.
  - (e) The "not inside `.buttons`" test uses a tag-stack scan, not an HTML parser.
  - (f) Live behaviour is T03's.
- **Design route evidence:**
  - Playbook `layout`, code-led; `polish light` done as a self-pass; `finish review: not run (AKILI execute)`.
  - Skill source `vendored (4.11.0)`.
  - Engine `ready (PATH, engine 0.1.18)`, which differs from `scripts/VERSION` 0.1.30. No launcher call was made.
- **Spawns:** Implementer 31 calls, 152,846 tokens, ended complete. Reviewer 25 calls, 81,710 tokens, ended complete.

**Budget Tracking (running totals after T01)**

| Measure | Budget | Actual | State |
|---|---|---|---|
| Tasks | 3 | 1 done | on track |
| LOC (insertions, `marlo-web`) | ~260 | 316 (net +271) | **EXCEEDED** |
| Review rounds | 6 | 1 | on track |

## Budget tripwire: after T01 (2026-12-16)

T01 alone inserted 316 lines against a whole-spec budget of ~260.

| Part | T01 actual | Budget |
|---|---|---|
| Test | +81 | ~25 |
| FTL | +43/−31 | ~35 |
| CSS | +167/−14 | ~170 for the whole spec, part of it meant for T02 |

The test overrun is the pattern Active Lesson KZ-changes--partner-request-routing-specificity-1 names: falsifier-backed tests run at 2–3× the estimate. The CSS overrun comes from the class-weight resets of the `global.css` collisions (`button`, `.button-save`, `.borderBox`, `.sectionTitle`), which the estimate did not count.

Projection: T02 adds ~40–60 CSS and 1 FTL line, so the spec ends near ~370 insertions. T03 writes no code.

Stopped for the owner, per the Budget Tripwire rule: "No mandate widens pre-approval: an owner brief that says 'never stop' or 'treat every gate as approved' pre-approves routine gates only. The exceptions in `/akili-propose` Step 1 *Approval Mode* (HALT, Pivot, budget tripwire, `FATAL_FAIL`, `PRODUCT_BUG`, destructive actions) still stop."

**Owner decision (2026-12-16):** "has lo recomendado". The LOC budget is raised to ~380 and execution continues with T02.

The edit was applied to `design.md` §10 and `tasks.md` §6. The forward sweep for `~260` over the spec folder found two sites, both updated. The `execution.md` mentions of ~260 are kept on purpose as historical record.
