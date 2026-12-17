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

### CHG-SUPREDES-001-T02 — Specificity groups as cards — PASS (2026-12-16)

- **Implementer attempts:** 1.
- **Requirements covered:** UI-003 (all clauses), UI-004 (all clauses, statically; rendered markup comparison is T03 AC-004), NF-001, NF-002, NF-005 for the parameters FTL.

**Attempt 1**

- **Files changed:** `superadmin.css` (+19/−2, all under `.crpParameters`); `marloParameters.ftl` (line 11 only, `?20261215-5` → `?20261216-1`).
- **What the CSS does:**
  - `.spec-group` becomes a card, using `--marlo-radius-xl`, `--marlo-surface` and `--marlo-shadow-card`.
  - The title becomes the card head, with a bottom border and `--marlo-surface-alt`.
  - A collapsed group shows only a fully rounded head, through `:has(.spec-group-toggle[aria-expanded="false"])`.
  - The toggle's `:focus-visible` ring gets `outline-offset: -2px`.
  - The body padding becomes `8px 12px 12px`.
- **Implementer verification:**
  - Clean build exit 0, Compiling 2442 / 1081 / 184, `Tests run: 1868, Failures: 0, Errors: 0, Skipped: 6`. `MarloParametersTemplateParseTest`: 11 green.
  - Literal, namespace (`.crpParameters`) and FTL-scope greps: 0 lines each.
  - `cache-bust-check.sh`: `ok marloParameters.ftl:11 - ?20261216-1` and `ok specificitySections.ftl:6 - ?20261216`. 16 other FTLs that load `superadmin.css` were already stale before this change (15 have no param, `globalUnitManagement.ftl` has `?20260723b`); none was edited, and every changed rule is namespaced.
- **Red runs (observed, greenfield):**
  - Appending `.spec-group { margin: 0; }` → namespace grep returns `+.spec-group { margin: 0; }` (1 line).
  - Adding `color: #fff;` → literal grep returns `+  color: #fff;` ×4 (the sed hit 4 rules).
  - A comment prefix on line 1 plus a trailing space on line 12 of `marloParameters.ftl` → FTL-scope grep returns 4 lines.

  Each was restored and checked with `cmp`.
- **Evidence re-run:** Leader-inline, VERIFIED. Identical build counts and test totals, `MarloParametersTemplateParseTest` 11/0/0, all three greps 0 lines, and the same two cache-bust ok lines.
- **Reviewer:** `PASS`, opus, checklist mode.
  - Hooks are unchanged.
  - Collapse runs through jQuery `show()`/`hide()` (`marloParameters.js:570-577`), and no new `display` or `!important` rule can override it.
  - `spec-group*` exists only inside the Specificities branch (`marloParameters.ftl:166-174`), so Settings, Roles and the page Save bar cannot match.
  - All tokens are defined in `marlo-redesign.css`, and the 2px ring is kept.
  - ADVISORY: none (diff under 50 LOC).
- **Recorded gap, closed by the Leader:** the Implementer did not re-run the design-route skill-source and engine probe. The Leader ran it inline: skill source `vendored (4.11.0)` (`UPSTREAM.md` present); engine `ready (<skill-dir>/scripts/bin/darwin-arm64/impeccable, engine 0.1.18)`, which differs from `scripts/VERSION` 0.1.30; the probe reached location 2 before PATH, where T01 had reported PATH. No launcher or detector call was made.
- **Design route evidence:** playbook `layout`; `polish light` done as a manual pass (tokens only, 2px ring, collapsed-head double border handled, no motion); `finish review: not run (AKILI execute)`.
- **Not Done / Assumptions (Implementer):**
  - `:has()` support is assumed. Without it a collapsed card shows a double bottom line, and nothing breaks.
  - The −2px outline offset was a judgment call.
  - The look is checked live in T03.

  No owed item, so no continuation.
- **Spawns:** Implementer 8 calls, 106,614 tokens, ended complete. Reviewer 12 calls, 58,089 tokens, ended complete.

**Budget Tracking (running totals after T02)**

| Measure | Budget | Actual | State |
|---|---|---|---|
| Tasks | 3 | 2 done | on track |
| LOC (insertions, `marlo-web`) | ~380 (raised) | 316 + 20 = 336 | within |
| Review rounds | 6 | 2 | on track |

### CHG-SUPREDES-001-T03 — deferred before start (2026-12-16)

- **Not started, still `[ ]`.** At 09:16, port 8080 was held by another session's MARLO instance. That instance was started at 09:09 from the main checkout with `run-marlo-java17.sh` and writes its log to `/tmp/marlo-run-t04.log`.
- **Owner decision:** "has lo recomendado, esperamos". The Leader waits for 8080 to be free and does not start a second instance on 8081 (no `pom.xml` port edit).
- **State ready for T03:**
  - T01 and T02 are committed (`db72e73caa`, `2b243e3151`).
  - `zz_specprev` was restored to the Pre-flight start dump, and the hashes match the baseline (`4bf219c132aff2b1` / `bd9b4d4f8c7bf27e` / `ef692c3a5c8c8f69` / history 5).
  - The worktree build output is from HEAD `2b243e3151` (T02 evidence re-run).
  - The signature script and the dumps are in session scratch.
- **To resume:**
  1. Confirm 8080 is free.
  2. Start cargo from the worktree.
  3. Re-check the DB hashes.
  4. Run T03 as written.

### CHG-SUPREDES-001-T03 — first live run, Reviewer FAIL, owner amendments (2026-12-16)

- **Status:** still `[ ]`. T03 now depends on the new T01b and runs again after it.
- **Live run:**
  - 8080 was free at 09:27. cargo was started from the worktree at `2b243e3151`, and the DB hashes equalled the start baseline.
  - Every AC check ran. The evidence is in `probes/t03-live-verification.md`.
- **Reviewer round 1 (opus, checklist): `FAIL`, 3 issues.**
  1. **No 1280 screenshots.** Fixed: captured in a 1280 iframe.
  2. **AC-003 "unchanged" had no before-reading, and earlier captures came from another instance.** Fixed:
     - the page order and counts were matched to the DB at the start dump and after the parameters save;
     - the earlier captures were excluded.
  3. **AC-008 `STALE` lines on 16 other FTLs.** Owner decision below.
  - **Advisories:** the AC-004 baseline form and the baseline commit (both now logged in the probe as deviations); F-1 needs an owner decision; the legacy PTF floating Save covers one row's radios at 1024 (unchanged by design).
- **Owner screen review:** "la pantalla de specificity sections aun le falta adapartar los campos de entrada al nuevo diseno".
  - The code, name and description fields still had the Bootstrap look.
  - Cause: UI-001 named the card and the buttons but omitted the §8.5 Field component. This is a spec gap, not an implementation defect.
- **Owner decisions ("has lo recomendado"):**
  - **Fields:** amend UI-001 (field sentence, AND clause, MUST clause), the AC-001 wording, design §6.1 *Fields* row, DD-8, and the budget task count. Add task **T01b**, CSS only, before T03.
  - **PTF Parameters fields** (search, the per-parameter *Section* select): out of scope. Candidate follow-up.
  - **F-1** (after a refused save, the bar reads clean while unsaved values show): follow-up outside this spec. No amendment.
  - **F-2:** NF-005 and AC-008 are amended to the FTLs that render the changed rules (and those that reference a changed JS). `STALE` lines for other FTLs are listed, not failed.
- **Correction Closure sweep:**
  - **Forward:** `grep -iE 'three tasks|every FTL that references|T02 ── T03|Tasks \| 3'` over the spec folder.
    - Left as history: `proposal.md:120` and the T01/T02 budget tables in `execution.md`.
    - Fixed: the `tasks.md` answer-first line.
  - **Backward:** the T01 and T02 Done criteria cite `cache-bust-check.sh` ok for their own FTLs, which the amended NF-005 still covers. T03's AC-008 line reads under the amended AC.
- **DB state left:** `zz_specprev` is restored to the Pre-flight start dump (hashes equal the baseline). cargo is still running (worktree, 8080).
- **Running totals:**

| Measure | Budget | Actual | State |
|---|---|---|---|
| Tasks | 4 (amended) | 2 done | on track |
| LOC (insertions, `marlo-web`) | ~380 | 336 | within; T01b estimated ~+35 |
| Review rounds | 6 | 3 | on track |

### Budget tripwire at T01b (2026-12-16)

- **Trigger:** T01b inserted 51 lines, against an estimate of ~35. Running LOC is 336 + 51 = **387**, over the ~380 budget.
- **Cause:** the field base rule copies the full `.prq-input` metrics. Focus and `:focus-visible` are separate rules for the three fields. The error rule is new, and the readonly rule was re-selected at a higher weight. No duplication was found.
- **Stop message (quoted):** "No mandate widens pre-approval: an owner brief that says "never stop" or "treat every gate as approved" pre-approves routine gates only."
- **Owner decision:** "sí, sube el presupuesto a ~390 y continúa". The LOC budget in `design.md` §10 and `tasks.md` §6 is now ~390. Not auto-approved.

### CHG-SUPREDES-001-T01b — Sections screen: inputs as §8.5 fields — PASS (2026-12-16)

- **Final status:** PASS on attempt 1.
- **Implementer attempts:** 1 (sonnet, effort medium).
- **Files changed:**
  - `superadmin.css`: +50 / −5
  - `specificitySections.ftl`: +1 / −1, the `superadmin.css?20261216-2` param only
- **Verification (Implementer):**
  - Clean wipe, then `mvn -o -pl marlo-data,marlo-web -am install`: BUILD SUCCESS.
    - Compiled: marlo-data 2442, marlo-web 1081.
    - Tests: run 1868, Failures 0, Errors 0, Skipped 6.
  - Greps: literal 0, namespace 0, FTL non-param 0.
  - `cache-bust-check.sh`: `ok …specificitySections.ftl:6 - ?20261216-2`.
- **Falsifier reds (Implementer, each restored afterwards):**
  - namespace (`.foo .x {…}`): 1 hit
  - literal (`rgba(2, 119, 162, .12)`): 1 hit
  - FTL (`</div>` → `</div> `): 2 hits
- **Evidence re-run (Leader, non-author): VERIFIED.**
  - Greps: 0 / 0 / 0.
  - Cache-bust: the same ok lines.
  - Full build re-run: BUILD SUCCESS, 1868 tests, 0 failures (`/tmp/supredes/t01b-rerun.log`).
- **Design route:** playbook layout, ENV-2, mode Operate, polish light, motion none, platform mwg, pin default. Skill source `vendored (4.11.0)`. Engine `ready (PATH, engine 0.1.18)`, while `scripts/VERSION` reads 0.1.30. No launcher call.
- **Reviewer (opus, checklist): PASS.**
  - Specificity: 0,3,0 beats `.form-control` / `.input-sm`. The inactive-row rule (0,4,0) and the readonly rule (0,4,0) keep the muted look.
  - Focus ring matches NF-002, with no `rgba` glow.
  - The error selector matches the macro: `ul.fieldError` is a preceding sibling in `div.input`.
- **ADVISORY:**
  1. UI-001 said "sunken surface" where design and the diff use `--marlo-surface-alt`. **Fixed** (wording only).
  2. The design §6.1 Fields row said "36px fields" for all three fields. **Fixed:** code and name at 36px, the description at `rows="2"`.
  3. The error selector depends on fielderror and input staying siblings. Passing `inputGroupText` would wrap the input, but that is not reachable today. Recorded only.
- **Requirements covered:** UI-001 as amended (fields), NF-001, NF-002, NF-005 as amended.
- **Decisions:**
  - Execute-time spec edits, wording only, carried to the T03 Reviewer:
    - `requirements.md` UI-001 scenario (`--marlo-surface-alt`);
    - `design.md` §6.1 Fields row.
  - Budget raised to ~390 (entry above).
- **Not done / assumptions (Implementer):** the live checks belong to T03, per the task's Disqualifier. The description has no server error hook, which is consistent with the spec.
- **spawns:**
  - Implementer: not reported by host (15 tool uses), ended complete.
  - Reviewer: not reported by host (22 tool uses), ended complete.
- **Running totals:**

| Measure | Budget | Actual | State |
|---|---|---|---|
| Tasks | 4 | 3 done | on track |
| LOC (insertions, `marlo-web`) | ~390 | 387 | within |
| Review rounds | 6 | 4 | on track |

### CHG-SUPREDES-001-T03 — live redo after T01b, Reviewer rounds 2–3 — PASS, awaiting owner screen review (2026-12-16)

- **Build:** worktree HEAD `2b243e3151` plus T01b in the tree (`superadmin.css?20261216-2`), cargo restarted from the worktree; DB `zz_specprev` at the Pre-flight start hashes (`4bf219c132aff2b1` / `bd9b4d4f8c7bf27e` / `ef692c3a5c8c8f69` / 5) before and after every check.
- **Evidence added to `probes/t03-live-verification.md`:** AC-001 *Fields* (36px code/name, 63px description at 1280 and 1024 iframes; tokens equal to `--marlo-border-strong` / `--marlo-surface` / `--marlo-ink` / `--marlo-surface-alt`; real-Tab `:focus-visible` on code (readonly and new row), name and description; error border `--marlo-danger-solid` with `ul.fieldError`); refusal re-run with unchanged hashes; cache-bust `specificitySections.ftl:6 ?20261216-2`; save bar and sticky re-measured on the T01b build; new 1280/1024 section captures; F-1/F-2 decisions recorded.
- **Reviewer round 2 — FAIL** (2 issues): (1) no focus reading for the restyled code field (AC-007, UI-001 scenario, design §6.1 *Fields*); (2) the probe mixed pre- and post-T01b readings (Assets row `?20261216`, bar-vs-last-row geometry). Advisories: screenshot paths not passed; AC-004 baseline `cc197acb36` not tied; no inactive-row reading.
- **Fix (evidence only, Leader-run measurements):** code field focused by real Shift+Tab, stored readonly and new-row editable (added row discarded by reload, no save); Assets row and bar/sticky re-read on the T01b build; deviation bullet for rows not re-run (T01b = CSS on three field classes + one cache parameter); `git diff --quiet cc197acb36 60d057f8ea -- marlo-web` exit 0 recorded; no inactive section exists in the data, recorded.
- **Reviewer round 3 — PASS.** All T03 AC rows have evidence; all nine screenshots opened. Advisories applied to the probe as wording only: DB state per PTF capture, Debug Panel noted as a local overlay, the legacy floating Save covers radios at 1280 as well as 1024 (observation widened; UI-004 keeps that bar), keyboard-order row named in the not-re-run bullet. Advisory not applied: the Chat widget overlaps a sidebar entry at 1280/1024 (global widget, outside scope).
- **Execute-time spec edits carried as named checks:** UI-001 (§8.5 Field, `--marlo-surface-alt` wording), NF-005/AC-008 narrowing, design §6.1 *Fields*, DD-8 — all audited, conform.
- **spawns:** Reviewer (round 2) 13 calls, 65,160 tokens, ended fail; Reviewer (round 3, resumed) 11 calls, 80,693 tokens, ended complete.
- **Open Done criterion:** the owner approves both live screens at the HITL pause. T03 stays `[ ]` until then.
- **Running totals:** tasks 3 of 4 done; LOC 387 / ~390; review rounds 6 / 6 (T03 rounds 2 and 3 added) — at the budget, not over.
- **Peer note (2026-12-16):** the Locations specificity session reported that the Parameters form binds fields by list position (`crps[0].parameters[N]`); a save with a stale index can change another parameter (its R11 / kaizen P1, pre-existing). T03's single parameters save used a fresh page load, and the DB was restored before the next reading, so no evidence here depends on a stale index. Carried as a risk for the follow-up `changes/specificity-tab-simplify`.

## Pivot Record: T03 (2026-12-16)

- **Trigger:** at the T03 HITL screen review the owner asked to "update the whole PTF Parameters section with the new design so it is consistent". The approved UI-004 / AC-004 said the opposite (Settings, Roles and the page Save bar identical to `cc197acb36`), so this changes an approved requirement's meaning: a Pivot, not an edit-carry.
- **Options put to the owner:** (1) amend this spec, same branch and QA cycle, with T01c (cards, keyboard head, tabs, rows, value fields, radios) and T01d (sticky save bar with save state replacing the floating Save); (2) a separate spec on the same branch. Also: include T01d or keep the legacy Save; raise the budget to ~6 tasks / ~700 LOC / ~10 rounds.
- **Owner decision (2026-12-16):** "has lo recomendado" → option 1, T01d included, budget raised to 6 tasks / ~700 LOC / 10 review rounds.
- **Spec edits (decisions made):**
  - `requirements.md`: Document Control *Amendment* row; glossary (*Dirty* generalised; *Global Unit block*, *Posted field set*); scope paragraph; UI-004 replaced (superseded text quoted); UI-006 added; NF-001 (`.crpParametersForm`), NF-004 wording; AC-004 rewritten (posted field set), AC-007 widened, AC-009 added; defect-class rows; index.
  - `design.md`: answer-first, §1 and §2 rows, §6.2 scope note, new §6.3, §7 *Position-bound rows*, DD-9, DD-10, Step 2.3 challenge for DD-10, Premise Ledger P-13…P-16 (P-9 superseded), §10 budget.
  - `tasks.md`: answer-first, T01c, T01d, T03 depends/requirements/AC-004/AC-009, dependency graph, coverage rows, estimates.
  - Correction Closure sweep: forward grep for `identical to \`cc197acb36\``, `baseline-other-tabs`, `Four tasks`, `~390`, `Review rounds | 6`, `AC-001…AC-008` → only the historical Pre-flight line (tasks.md:41) remains, by design; backward grep for `UI-004` / `Settings` → design §6.2 and DD-4, T02's requirements line annotated as written before the amendment. Diff of each amended document read; every removed line is an intended removal.
- **Baseline for AC-004 (taken before T01c):** posted field set of the *PTF Parameters* form on the live instance (`2b243e3151` + T01b; `marloParameters.ftl` differs from `cc197acb36` only in a CSS cache-bust param), DB at the Pre-flight start hashes: 1,707 named enabled controls, first `crps[0].parameters[18].id`, last `save`, sha256/16 `12e6e2b231d0d6e1`, identical on two consecutive loads.
- **T03 status:** its round-3 PASS stands for the sections screen and for AC-001…AC-003, AC-005…AC-008 as recorded, but T03 now depends on T01c and T01d and is re-run for *PTF Parameters* after them.
- **Risk carried (peer report R11):** the form binds rows by position; T01c and T01d add or move no control before or between the rows, and AC-004 checks it by hash.
- **Running totals after the pivot:** tasks 3 of 6 done; LOC 387 / ~700; review rounds 6 / 10.

### CHG-SUPREDES-001-T01c — *PTF Parameters*: cards, tabs, rows and value fields — attempt 1 FAIL; stopped at the budget tripwire (2026-12-16)

- **Attempt 1 — files changed:** `superadmin.css` (+~240 under `.crpParameters`), `marloParameters.ftl` (head attributes on `div.blockTitle`, id on `div.blockContent`, cache-bust `superadmin.css?20261216-2`, `marloParameters.js?20261216`), `marloParameters.js` (`click keydown` on the head, Enter/Space, `aria-expanded` follows opened/closed), `MarloParametersTemplateParseTest.java` (+1 test).
- **Implementer verification:** clean wipe + `mvn -q -o -pl marlo-data,marlo-web -am test` exit 0, 1869 run, 0 failures, 0 errors, 6 skipped; greps 0/0/0; cache-bust ok `marloParameters.ftl:11 ?20261216-2`, `:6 ?20261216`. Falsifier reds: (1) `+.blockTitle:hover {` printed by the namespace grep; (2) `.crpParameters .x { color: #fff; background: rgba(0,0,0,.1); }` printed by the literal grep; (4) `aria-expanded` removed → parse test 12 run, 1 failure ("the head carries aria-expanded=\"false\": …"). (3) is the live hash in T03.
- **Not Done / Assumptions (verbatim gist):** look and field order not proven here (T03); the Yes/No pair uses `td:has(> .radioFlat)` + `font-size: 0`; value inputs keep `td.text-center` centring; the walkthrough matches `.spec-group-toggle[aria-expanded]` only; an older thead rule keeps hex values, overridden by the new token rule. No owed item → no continuation.
- **Evidence re-run (Leader, non-author): VERIFIED.** Greps 0/0/0; cache-bust lines identical; clean build: Compiling 2442 + 1081 + 184 test sources; 1869 run, 0 failures, 0 errors, 6 skipped; BUILD SUCCESS.
- **Reviewer round 1 — FAIL (verbatim issue):** "A click near the right edge of "Yes" can select "No". Bootstrap places a `.radio-inline` radio inside its own 20px left padding … The new rule `.crpParameters .radioFlat.radio-inline, … + .radio-inline { margin: 0; padding: 0; }` removes the padding, so each radio now sits 20px to the left of its own container. With `font-size:0` the containers touch, so the invisible "No" radio … lands on the last 7–20px of the "Yes" label … takes the click … A mis-click there saves the wrong boolean." Violated: `requirements.md` UI-005; `design.md` §6.3 *Yes/No radios*. Remediation: put each radio back on top of its own label in the namespace (e.g. `margin: 0; top: 0; left: 0; pointer-events: none;`), confirm live with `document.elementFromPoint` on the right edge of "Yes".
- **ADVISORY:** key repeat toggles the card on held Enter/Space (ignore `event.originalEvent.repeat`); old `.blockTitle` rules at `superadmin.css:49-71` and the thead rule at `:380` are overridden only by order (add a pointer comment); row rules also restyle the Specificities tables (look at a group in T03); `:has()` fallback only degrades the gap; `slideToggle('slow')` is pre-existing motion, record in T03.
- **Spec tensions raised by the Reviewer, resolved as execute-time edits (no change of meaning):** `design.md` P-10 now names `brand-tint`, `text`, `danger-solid` (all defined, `marlo-redesign.css:22, 28, 92`); `requirements.md` AC-004 now names its baseline hash `12e6e2b231d0d6e1` and how it relates to `cc197acb36`. Both carried as named checks into the next T01c Reviewer brief.
- **spawns:** Implementer 23 calls, 151,629 tokens, ended complete; Reviewer 19 calls, 87,606 tokens, ended fail.

### Budget tripwire at T01c (2026-12-16)

"When actual execution exceeds it, **stop and escalate to the user** with the delta and the cause — do not continue on the assumption that finishing is what was wanted."

- **Actual:** spec diff over `marlo-web` vs `60d057f8ea` (committed + working tree) = +665 / −60 = **725 LOC** against the ~700 budget raised at the pivot, with T01c not yet passed and T01d (~110 estimated) not started. Review rounds 7 / 10.
- **Cause:** T01c's CSS came out at ~240 lines plus ~35 in FTL, JS and test (estimate ~200). Restyling the Global Unit card fully also has to override the legacy `.blockTitle` rules (arrow images, opacity), the Bootstrap tab and table rules and the radio-inline geometry, each at class weight.
- **Projected at close:** ~725 + T01c rework (~10) + T01d (~110) ≈ **850 LOC**; review rounds ≈ 7 + 1 (T01c) + 2 (T01d) + 2 (T03) = 12.
- **Owner decision (2026-12-16):** "sí, sube a ~850 y 12 rondas y continúa" → budget ~850 LOC / 12 review rounds (tasks stay 6). `design.md` §10 and `tasks.md` §6 updated.

### CHG-SUPREDES-001-T01c — *PTF Parameters*: cards, tabs, rows and value fields — PASS (2026-12-16)

- **Attempts:** 2 (attempt 1 FAIL above; effort raised medium → high for attempt 2).
- **Attempt 2 — files changed:** `superadmin.css` (+7: radio pinned on its own label: `.crpParameters .radioFlat.radio-inline input[type="radio"] { top: 0; left: 0; margin: 0; pointer-events: none; }`), `marloParameters.js` (+3: ignore key repeat on the head, the advisory-grade item), `marloParameters.ftl` (cache-bust `superadmin.css?20261216-3`, `marloParameters.js?20261216-1`).
- **Implementer verification:** clean wipe + full suite exit 0, 1869 run, 0 failures, 6 skipped; greps 0/0/0; cache-bust ok both lines.
- **Evidence re-run (Leader, non-author): VERIFIED.** Greps 0/0/0; cache-bust ok `marloParameters.ftl:11 ?20261216-3`, `:6 ?20261216-1`; clean build Compiling 2442 + 1081 + 184; 1869 run, 0 failures, 6 skipped.
- **Leader live check (cargo restarted from the worktree, viewport 1864, fonts loaded):** Settings tab of the AICCRA block, 5 Yes/No cells, 20 `elementFromPoint` probes at both edges of each label → 0 mismatches (Yes 1450–1510, No 1510–1569, No radio 1510–1523); a real click 3px inside the right edge of "Yes" on `system_closed` → Yes checked; reloaded without saving; DB hashes unchanged (`4bf219c132aff2b1` / `bd9b4d4f8c7bf27e` / `ef692c3a5c8c8f69` / 5). Posted field set on the live page: 1,707 controls, `12e6e2b231d0d6e1` = baseline. Head click → `aria-expanded="true"`.
- **Reviewer round 2 — PASS.** The fix holds; the rest conformed in round 1; named checks P-10 and AC-004 conform.
- **ADVISORY (open, for T03 / not gating):** old `.blockTitle` rules at `superadmin.css:49-71` and the thead rule are overridden by order only (a pointer comment would help); the row rules also restyle the Specificities tables (look at a group in T03); the existing `slideToggle('slow')` ignores reduced motion (record in T03); `:has()` fallback degrades only the gap.
- **Requirements covered:** UI-004 (amended), UI-005 (no posted control changed), NF-001, NF-002 (head keyboard), NF-005.
- **spawns:** Implementer (attempt 2) 8 calls, 97,136 tokens, ended complete; Reviewer (round 2, resumed) 4 calls, 93,984 tokens, ended complete.
- **Running totals:** tasks 4 of 6 done; LOC 736 / ~850; review rounds 8 / 12.

### CHG-SUPREDES-001-T01d — *PTF Parameters*: sticky save bar with save state — implemented, VERIFIED; stopped at the budget tripwire before review (2026-12-16)

- **Attempt 1 — files changed:** `marloParameters.ftl` (form `cssClass="crpParametersForm"`; `div.buttons` → `div.crpp-saveBar` with state span, dot, text, `div.crpp-live sr-only` polite region and the unchanged Save submit as the last control; cache-bust `superadmin.css?20261216-4`, `marloParameters.js?20261216-2`), `superadmin.css` (+87 under `.crpParametersForm`, copy of the sections bar, reduced-motion block), `marloParameters.js` (+33: dirty on `change` / `input` from `:input[name]` except hidden, submit and button, and on `.spec-section-select` change; one announcement per transition), `global.properties` (+2 keys), `MarloParametersTemplateParseTest.java` (+3 tests).
- **Implementer verification:** clean wipe + full suite exit 0, 1872 run, 0 failures, 6 skipped (parse test 15/0); greps 0/0/0; cache-bust ok; `i18n-check.sh` no FIX findings. Falsifier reds: (1) bar moved inside `div.buttons` → `AssertionError: the save bar must not sit inside an element with class buttons (global.js would float it): buttons`, 15 run, 1 failure; (2) bare `.crpp-saveBar {` → namespace grep returned 1. (3) is live in T03 AC-009.
- **Not Done / Assumptions (gist):** Checkstyle not run by the Implementer (Leader ran it, below); `data-crpp-save-state` follows the `crpp-` namespace; the live region is written directly (no other announcer on this screen); a separate reduced-motion block. No owed item → no continuation.
- **Evidence re-run (Leader, non-author): VERIFIED.** Greps 0/0/0; cache-bust ok `marloParameters.ftl:11 ?20261216-4`, `:6 ?20261216-2`; i18n lines `marloParameters.saveState.clean=No unsaved changes`, `marloParameters.saveState.dirty=Unsaved changes` (no apostrophe, no brace), `i18n check: no FIX findings`; Checkstyle `--baseline` on `MarloParametersTemplateParseTest.java`: HEAD 0, working tree 0, delta 0; clean build Compiling 2442 + 1081 + 184; 1872 run, 0 failures, 6 skipped; BUILD SUCCESS.
- **spawns:** Implementer 17 calls, 127,944 tokens, ended complete.

### Budget tripwire at T01d (2026-12-16)

"When actual execution exceeds it, **stop and escalate to the user** with the delta and the cause — do not continue on the assumption that finishing is what was wanted."

- **Actual:** spec diff over `marlo-web` vs `60d057f8ea` = **939 LOC** against ~850; T01d not yet reviewed, T03 not re-run. Review rounds 8 / 12.
- **Cause:** T01d came out at ~203 LOC against ~110 estimated: three parse tests (+88) where one was planned, and the save-state JS (+33) with its whitelist; the CSS copy of the bar (+87) matched the estimate.
- **Projected at close:** ~939 + any rework (0–20) ≈ 940–960 LOC; review rounds ≈ 8 + 1–2 (T01d) + 1–2 (T03) = 10–12, within 12.
- **Owner decision (2026-12-16):** "sí, sube a ~960 y continúa" → budget ~960 LOC, review rounds stay 12. `design.md` §10 and `tasks.md` §6 updated.

### CHG-SUPREDES-001-T01d — *PTF Parameters*: sticky save bar with save state — PASS (2026-12-16)

- **Attempts:** 1 (implementation and VERIFIED re-run recorded above, before the tripwire).
- **Reviewer round 1 — PASS.** The bar CSS matches the sections bar rule for rule under `.crpParametersForm`; the dirty whitelist cannot fire from the unnamed filter controls (DataTables runs with `bLengthChange`, `bFilter`, `bPaginate` false, `marloParameters.js:633-636`) and nothing triggers `change` at load; the live region is present from load and written once per transition; no `class="buttons"` left (P-1), `button-save` kept (P-2); i18n, cache-bust and the three parse tests conform. Behaviour is for T03 AC-009 / AC-005.
- **ADVISORY:** the parse test's tag scanner could be thrown by a later `<` / `>` inside a FreeMarker directive before the bar (strip `[#…]` / `[@…]` first); `data-text-clean` is unread by the JS (state returns to clean only on reload) — a comment would stop it being removed as dead.
- **Requirements covered:** UI-006, NF-001, NF-002, NF-004, NF-005.
- **spawns:** Reviewer 16 calls, 65,814 tokens, ended complete.
- **Running totals:** tasks 5 of 6 done; LOC 939 / ~960; review rounds 9 / 12.

### CHG-SUPREDES-001-T03 — PTF Parameters live re-run after T01c + T01d, Reviewer rounds 10–12 — PASS (2026-12-16)

- **Status:** `PASS`. Reviewer `PASS` in round 12. **HITL approved by the owner (2026-12-16):** "apruebo, acepto el gap
  y los follow-ups, cierra T03" — both screens approved, the field-in-error gap accepted, the search/sort focus look
  and the value-column width accepted as follow-ups.
- **Build:** worktree HEAD `2b243e3151` plus uncommitted T01b, T01c and T01d; cargo from the worktree on 8080. The
  page loads `superadmin.css?20261216-4` and `marloParameters.js?20261216-2`. DB `zz_specprev`.
- **Leader live evidence** (recorded in `probes/t03-live-verification.md`):
  - walkthrough 18 PASS / 0 FAIL;
  - posted field set `12e6e2b231d0d6e1` = baseline;
  - overflow 0 at 1280 and 1024;
  - sticky bar with no overlap at the end of the page;
  - focus rings on the head, the tabs, text values, role selects and radio labels;
  - the AC-009 clean/dirty matrix and its falsifier;
  - one parameters save and one no-change save, with DB hashes as expected and the overlay and success message
    captured;
  - AC-006 greps 0/0/0; cache-bust ok.
- **Reviewer rounds:**
  - Round 10, `FAIL`, 5 issues:
    1. no PTF danger-border reading;
    2. no role-select evidence;
    3. overlay not captured;
    4. contradictory capture method;
    5. AC-005 wording and table split.

    All were evidence gaps, not code defects. Remediated with new live readings and probe edits.
  - Round 11, `FAIL`, 1 issue: the AC-005 table was still split, and two pointers named the pre-T01c row. Fixed.
  - Round 12, `PASS`.
- **ADVISORY (recorded, not acted on):**
  - the Debug Panel covers the Settings tab in the expanded captures;
  - at 1024 the value column cuts long values (the input scrolls).
- **Gap carried to HITL:** no server path marks a PTF value in error. `CrpParametersAction` has no validation. The
  danger border was verified at the DOM layer only.
- **Observations for HITL:**
  - the search box keeps the Bootstrap focus glow;
  - the sort headers keep the browser's default ring.

  Both are outside AC-007's list.
- **Requirements covered:** AC-003, AC-004, AC-005, AC-006, AC-007, AC-008 and AC-009, for PTF.
- **spawns:** Reviewer ×1 (resumed twice), not reported per round by host; final round 5 tool calls.
- **Running totals:** tasks 5/6 closed; LOC 939 / ~960; review rounds 12 / 12 (budget fully used; any further round
  trips the tripwire).

## Summary

| Field | Value |
|---|---|
| Result | 6/6 tasks `[x]` (T01, T02, T01b, T01c, T01d, T03) plus the Pre-flight |
| Reviewer rounds | 12 / 12 (budget raised twice by the owner: ~700 → ~850 / 12 rounds, then ~960 LOC) |
| LOC (`marlo-web`, vs `60d057f8ea`) | 939 / ~960 |
| Pivot | 1 (T03, 2026-12-16): PTF Parameters joined the redesign (T01c, T01d); AC-004 became the posted-field-set hash |
| HALTs | 0 |
| Owner amendments | NF-001 namespace, UI-001 fields (T01b), UI-004 / UI-006 PTF redesign and save bar, AC-004 / AC-007 / AC-008 / AC-009 wording |
| Accepted gap | No server path marks a PTF value in error (`CrpParametersAction` has no validation); the danger border is verified at the DOM layer only |
| Follow-ups (owner, not in this spec) | F-1 save state after a refused save on Specificity sections; PTF search box and sort headers off the brand focus ring; PTF value-column width at 1024; the position-bound form risk (peer R11) for `changes/specificity-tab-simplify`; 16 superadmin FTLs with stale `superadmin.css` cache-busting |
| Verification | compile + 1,872 tests (0 failures, 6 skipped) on the T01d tree; Checkstyle delta 0; cache-bust ok; i18n reviewed; live evidence in `probes/t03-live-verification.md` |
| Commits | `db72e73caa`, `2b243e3151`, `847d04e06b` (code) and `4bcdab7535` (docs); not pushed |
