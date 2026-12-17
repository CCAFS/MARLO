# Simplify The Specificities Tab — Execution Log

## Document Control

| Field | Value |
|---|---|
| Spec ID | CHG-SPECSIMP-001 |
| Spec path | `changes/specificity-tab-simplify` |
| Branch | `feature/specificity-previews` (worktree `../MARLO-specificity-previews`) |
| Started | 2026-12-16, at `4d983b0cb4` |
| Approval Mode | gated |
| Leader | Claude Code session, `opus` (T1) |
| Implementer / Reviewer | `.claude/agents/akili-implementer.md` (`sonnet`) / `.claude/agents/akili-reviewer.md` (`opus`, read-only) |
| Persona drift | `akili doctor --agents`: the `.agents/` personas report UNMARKED sections. This was accepted on 2026-12-14, and the fix is pending on staging. The briefs do not restate persona rules |
| Budget | 6 tasks + pre-flight, ~800 LOC, 10 review rounds (design §10) |

## Task Execution History

### Pre-flight (Leader) — 2026-12-16 — DONE

Cargo (PID 42842, cwd = this worktree) ran at `4d983b0cb4`. The templates are the same as at `4bcdab7535`, because
that commit touched docs only.

| Item | Result |
|---|---|
| P-14: posted field set on a fresh load | 1,707 controls, first `crps[0].parameters[18].id`, last `save`. Hash **`f39d3699b5c9db3b`**, the same on two loads. **It differs from `12e6e2b231d0d6e1`.** Cause: the DB is not in the state the old baseline was taken in. `parameters.section_id` now hashes `d778e64a8ee7f30c`; the start dump hashed `bd9b4d4f8c7bf27e`. A section move saved in CHG-SUPREDES-001 T03 changed it, and rows are grouped by section, so control order follows. As P-14's *If false* provides, **`f39d3699b5c9db3b` is the FN-008 baseline** for this spec on this DB state |
| Serializer | An iframe fresh load of `/marlo-web/superadmin/marloParameters.do`. Every named, enabled control of `forms[0]` in document order, written as `name␁type␁value`, with radios and checkboxes written as `value:checked`. Joined by `\n`; sha256, first 16 hex characters. This is the CHG-SUPREDES-001 T03 serializer, copied from that session (scratch: `/tmp/specsimp/fieldset.js`) |
| DB baseline (`/tmp/supredes/hash.sh`) | sections `4bf219c132aff2b1` · params `d778e64a8ee7f30c` · custom `ef692c3a5c8c8f69` · history 6 |
| Walkthrough baseline | `changes/specificity-sections/probes/t09-filter-walkthrough.js` was served on 8766. Stage 1: `STAGE 1 DONE {"PASS":14}`, with an automatic combination: sections projects+deliverables, effects screen, q "system"; 87 rows. Stage 2: 4 PASS (E1, E2, E1b, E3; console errors 0) |
| Section chip style baseline (for T06 AC-001) | `.spec-filter-section` border-top `rgb(203, 213, 222)`, background `rgb(255, 255, 255)`, radius `999px` |
| Grep baselines | The AC-003 pattern with `--exclude-dir=migrations` → 71. `spec-filter-effect\|data-effect` → FTL 3, JS 10 |

Decisions: the FN-008 baseline was re-taken (see above). It is not a spec edit: P-14 named this outcome and its
owner.

### CHG-SPECSIMP-001-T01 — Previews by file name — PASS (2026-12-16)

- **Attempts:** 1. **Effort:** medium. **Skills:** `marlo-verify`.
- **Order deviation (Leader decision):** P-15 was settled by the Leader after the build, not by the Implementer as its
  first step. Reason: cargo must be stopped for the Maven build (CLAUDE.md *Concurrency*), and the live check needs
  a login, which stays with the Leader. The Implementer built the primary path (listing) and kept the fallback out
  of the code unless P-15 failed.
- **Files changed:**
  - new `utils/specificity/SpecificityPreviewImages.java` (164 lines);
  - `CrpParametersAction.java` (+27/−16): `getSpecificityPreviewKeys`, `previewImageExists` and the
    `MalformedURLException` import are removed; a lazy `previewPairs()` and the public
    `getSpecificityPreview(String)` → `Optional<PreviewPair>` are added;
  - `marloParameters.ftl` (+4/−3): `hasPreview` and both `<img src>` come from the pair;
  - new `SpecificityPreviewImagesTest.java` (124 lines, 9 tests).
- **Implementer verification:**
  - Clean compile: marlo-data 2442, marlo-web 1082, test-classes 185; BUILD SUCCESS.
  - Suite run 1: 1881 run, 0 failures, 0 errors, 6 skipped.
  - Suite run 2: 2 errors in unrelated tests, reported as flaky by the Implementer:
    `OtpMailSenderTest` (`ConcurrentModificationException`) and `EmbeddedPhantomJsTest` (render deadline).
  - Checkstyle delta 0 on the 3 Java files; hygiene ok.
- **Falsifier reds (Implementer, against post-change code, each reverted and confirmed with `cmp`):**
  1. gif accepted → `rejectedNamesGiveNoPair … java.lang.AssertionError`, `Tests run: 9, Failures: 1`.
  2. Same-extension pairing → `mixedExtensionsPair … <<< ERROR!`, `Tests run: 9, Failures: 0, Errors: 1`. The test
     dereferences the missing pair, so this is an error rather than a failure.
  3. Unpaired `x-off.png` → the guard returns one message, `x-off.png: no ON image, add x-on.<ext>.`. This is a
     positive check (`guardReportsLoneFileByName`), not a red.
  4. Limit set to 100,000 → `guardOnRealFolderReportsNothing … AssertionError: [homepage_timeline_active-off.png: 108736 bytes is over the 100000 byte limit, compress it.] expected:<0> but was:<1>`.
- **Evidence re-run (Leader inline, non-author):** `mvn -q -o -pl marlo-web -am test` → exit 0,
  `Tests run: 1881, Failures: 0, Errors: 0, Skipped: 6`. **VERIFIED.**
- **P-15 (settled live, Leader):** cargo at the T01 tree, Tomcat 9, exploded WAR. `getResourcePaths` lists the
  folder, and the Specificities tab shows the 4 preview keys in each block (8 toggles in total):
  `deliverable_melia_module_active`, `innovation_section_active`, `homepage_hide_section_map`,
  `homepage_timeline_active`. All 8 `<img>` load, with `naturalWidth` 834 / 600 / 1121 / 1121. **Verified; the
  fallback is not needed.** Screenshot: `/tmp/specsimp/shots/t01-preview-innovation.jpg`, outside the repo.
- **FN-008 spot check:** posted field set after T01 = 1,707 controls, hash `f39d3699b5c9db3b`, equal to the
  pre-flight baseline.
- **Reviewer (opus, checklist):** **PASS.** The diff meets FN-004, FN-005, §5.1, §5.2, DD-3, DD-4, DD-11 and the T01
  scope. The Reviewer checked the anchored regex, ambiguity in both `pair()` and `guard()`, the strict `>` limit,
  `.get()` used only under `hasPreview`, null-safe listing, the real-folder guard and the GPL headers.
- **ADVISORY (recorded, not acted on):**
  - **Reliability:** the real-folder test path is relative to the working directory, so an IDE run from the repo
    root would throw `NoSuchFileException`.
  - **Resilience:** a local `.DS_Store` in the folder would fail the guard with a "rename it" message.
  - **Readability:** the "no ON image" message for a double OFF names only the first file.
  - **Readability:** `guard(sizes)` is called twice in one assertion.
  - **Risk:** P-15. Now settled.
- **Consumers:** `getSpecificityPreviewKeys|specificityPreviewKeys|previewImageExists` over `marlo-web/src` → only
  `marloParameters.ftl:248` (changed). No test pins them.
- **spawns:** Implementer 16 calls, 106,217 tokens, ended complete; Reviewer 9 calls, 58,310 tokens, ended
  complete.
- **Running totals vs budget:**
  - Tasks: 1/6.
  - LOC: 338 (estimate for T01 was ~170) / ~800.
  - Review rounds: 1/10.
  - Not over budget. T01 ran about 2× its line estimate, mostly from the test file (124) and the helper (164).
    Flagged as a trend to watch at each later gate.

### CHG-SPECSIMP-001-T02 — Remove effects — PASS (2026-12-16)

- **Attempts:** 1. **Effort:** medium. **Skills:** `marlo-verify`, `impeccable-bridge`.
- **Before the task:** T01 committed as `c33472fc44`. Cargo (task `bhzwtwgoj`) and the 8766 probe server were
  stopped by task ID and PID, after checking the probe server's cwd.
- **Files changed (10, +50 −702):**
  - `marloParameters.ftl` (+4 −20):
    - the switch row is `spec-filter-bar spec-filter-toggles`, with no label span, `role="group"` or
      `aria-labelledby`;
    - `effectList`, `rowMeta` and the chips block are removed, and the CHG-SPECPREV comment is updated;
    - cache-bust: JS `?20261216-2` → `-3`, CSS `?20261216-4` → `-5`.
  - `marloParameters.js` (53 lines changed): effects are removed from the state, the filter, the chip sync, the
    click handler, the summary, serialize and parse. `parse` skips `e`, and the header comments are updated.
  - `superadmin.css` (−8): `.spec-chips` and its comment are removed; `.spec-chip` and `.spec-filter-chip` stay.
  - `global.properties` (−6): the 6 P-20 keys are removed. None is in `custom/*.properties` (Reviewer).
  - `CrpParametersAction.java` (−47): `getSpecificityMetadata`, `warnSpecificitiesWithoutMetadata`, the field and
    2 imports are removed.
  - Deleted: `SpecificityMetadata.java`, `SpecificityMetadataLoader.java`, `SpecificityMetadataTest.java` (13 tests).
  - `SpecificityMetadataGateTest.java` (45 lines changed): it reads the JSON itself through Jackson instead of the
    deleted loader, with the assertions unchanged. The JSON file stays for T03, as tasks.md orders.
  - `MarloParametersTemplateParseTest.java` (+3 −5): the effect-button assertions are replaced by "no
    `spec-filter-effect`" and "no `marloParameters.effect.`"; the `:229` switch assertion is kept.
  - `SpecificityMigrationScanner` is untouched. It never called the loader; its two message strings that name the
    JSON are left for T03.
- **Implementer verification:**
  - Clean compile exit 0: marlo-data 2442, marlo-web 1080, test-classes 184.
  - Suite `Tests run: 1868, Failures: 0, Errors: 0, Skipped: 6`.
  - Parse test 15/0/0.
  - Checkstyle `HEAD=0 working tree=0 delta=0`; hygiene ok.
  - i18n: the removed lines are exactly the 6 keys, with no remaining reference.
- **Red run (observed, against post-change code, reverted, `cmp` match):**
  1. Effect button put back → `java.lang.AssertionError: no effect filter button remains (CHG-SPECSIMP-001 FN-001)`
     at `MarloParametersTemplateParseTest.java:225` (`Tests run: 15, Failures: 1`).
  2. `role="switch"` stripped → `java.lang.AssertionError: Only enabled is a switch: <button type="button" class="spec-switch spec-filter-only-enabled" aria-checked="false">`
     at `:229` (`Tests run: 15, Failures: 1`). The Implementer stripped the attribute rather than deleting the
     whole switch, as the narrowest mutation that trips the same assertion.
- **Greps (re-run by the Leader):**
  - AC-003 pattern (migrations excluded): 70 → 6. The 6 hits:
    - `SpecificityMetadataGateTest.java:50, :53, :68` (T03);
    - `SpecificityMigrationScanner.java:850, :854` (T03);
    - `MarloParametersTemplateParseTest.java:226` (the negative assertion's own literal).
  - `spec-filter-effect|data-effect`: FTL 3 → 0, JS 10 → 0.
- **Evidence re-run (Leader inline, non-author):** with the classes wiped,
  `mvn -o -pl marlo-web -am test` → exit 0. It compiled 2442 / 1080 / 184 files, and the result was
  `Tests run: 1868, Failures: 0, Errors: 0, Skipped: 6`. The drop of 13 tests from 1881 equals the 13 `@Test`
  in the deleted `SpecificityMetadataTest` (checked at HEAD). **VERIFIED.**
- **Design-route evidence (Implementer):**
  - skill source `vendored (4.11.0)`, not hash-verified;
  - engine `ready (PATH, engine 0.1.18)`, launcher not used;
  - route: playbook layout, ENV-2, Operate, polish light, motion none.
  - Nothing was restyled.
- **Reviewer (opus, checklist):** **PASS.**
  - The diff meets FN-001, FN-002, FN-003, §6.1, §6.2, §6.4, DD-1, DD-2, DD-5 and the T02 block.
  - Override b: no remaining user of the removed hooks, symbols or keys in `marlo-web/src`.
  - Override d: the reversion is approved by DD-1 and DD-5, with the challenge recorded.
  - The `e:` path is checked statically: an `e` part matches no branch in `parseSpecificityState`, serialize writes
    only `s:`, `on:1` and `q:`, and `init()` rewrites the fragment.
- **Spec tension (for the continue gate):** AC-003 expects 0 hits, but T02 requires the negative assertion
  `no marloParameters.effect.`, whose literal matches the AC-003 grep. Both the Reviewer and the Leader propose
  amending AC-003 to "= 1, the negative assertion in `MarloParametersTemplateParseTest`". The user's answer is
  recorded here.
- **Leader decision (cache-busting):**
  - `cache-bust-check.sh` reports ok for both `marloParameters.ftl` references. It reports STALE for the 15 FTLs
    that include `superadmin.css` with no param, and for one with `?20260723b`.
  - Kept at this task's scope:
    - the only CSS change removes `.spec-chips`, a rule used only on PTF Parameters;
    - the three earlier specs on this branch bumped only `marloParameters.ftl`;
    - the Reviewer classes it as advisory.
- **ADVISORY (recorded, not acted on):**
  - **Readability:** the T02 Scope bullet "the JSON are deleted" contradicts "The JSON file is deleted in T03". The
    code follows T03. Fix the wording at archive.
  - **Reliability:** the gate test's `texts()` keeps non-text items through `asText()`, where the old loader
    filtered with `isTextual()`. This matters only for a malformed JSON, and only until T03.
  - **Risk:** `SpecificityMigrationScanner.java:850, :854` name the JSON in failure messages, and T03's scope does
    not name these strings. Forward pointer to T03: they must go, or AC-003 stays above its target.
  - **Risk:** removing `role="group"` and the label changes the switch row's accessibility tree. DD-2 accepts this.
    Forward pointer to T06: confirm in the keyboard and screen-reader pass that the switch is announced by its own
    label.
- **spawns:**
  - Implementer: 29 calls, 143,562 tokens, ended complete.
  - Reviewer: 17 calls, 87,369 tokens, ended complete.
- **Running totals vs budget** (design §10 counts a deleted whole file as one line):
  - Tasks: 2/6.
  - LOC: T02 = 752 − 561 (3 deleted files) + 3 = 194 (estimate ~180). Total 532 / ~800.
  - Review rounds: 2/10.
  - Not over budget.
  - Projection: the remaining estimates (T03 120, T04 230, T05 40, T06 60) would bring the total to about 982. That
    would trip the ~800 tripwire during T04 or T06 unless they come in under their estimates. Reported at this gate.
- **Gate decisions (user, 2026-12-16, "con lo recomendado"):**
  - AC-003 is amended. It now reads "= 1, the negative assertion `no marloParameters.effect.` in
    `MarloParametersTemplateParseTest`", in `requirements.md` and in the T03 Done criteria of `tasks.md`.
    - This is an execute-time spec edit: it does not change the meaning of FN-003.
    - It is carried to the T03 and T04 Reviewer briefs as a named conformance check.
  - The budget stays at ~800 LOC. The tripwire stops the run if actual LOC passes it.
  - T02 is committed as `♻️ refactor(parameters): Remove effects from the Specificities tab`.

### CHG-SPECSIMP-001-T03 — Gate: section optional, no JSON — PASS (2026-12-16)

- **Attempts:** 1. **Effort:** medium. **Skills:** `marlo-verify`, `marlo-migration` (gate rules only; no migration
  written).
- **Files changed (3):**
  - `marlo-web/src/main/resources/specificities/specificity-metadata.json` is deleted; the empty `specificities/`
    folder went with it. `global/images/specificities/` is untouched.
  - `SpecificityMetadataGateTest.java` → `SpecificityMigrationGateTest.java` (`git mv`, +47 −154):
    - `REAL_JSON` and the T02 Jackson helpers are removed;
    - `ac008aAnInsertWithNoSectionFails` → `ac008aAnInsertWithNoSectionPasses` (column absent and `NULL`);
    - deleted: `realRunCanFailWhenAKeyIsMissingFromTheMetadata`, `caseAANewCategory2KeyNeedsAMetadataEntry` and
      `ac008eAKeyWithNoEffectsEntryFails`. The third was not named in tasks.md; it tested only MIG-004, and
      AC-006 requires that no JSON case exists. The Reviewer judged the deletion required.
    - `caseB` (multi-row) and `caseG` (post-baseline only) used a missing metadata entry as their failing row. They
      now use a numeric section id `7`. The Reviewer confirmed both still go red on the defect they target.
  - `SpecificityMigrationScanner.java` (test tree, +9 −39):
    - `effectsFailure` is deleted, together with the two strings that named the JSON (the T02 forward pointer);
    - `gate(...)` drops `declared` and `allowed`;
    - the MISSING failure is removed, and the code check is an explicit `else if (… == Section.CODE)` branch (P-23).
  - `SpecificityMigrationScannerTest` needed no edit: it has 0 calls to `gate(`.
- **Implementer verification:**
  - Clean compile BUILD SUCCESS, 2442 / 1080 / 184.
  - Suite exit 0, `Tests run: 1865, Failures: 0, Errors: 0, Skipped: 6`. That is 1868 minus the 3 deleted tests.
  - Checkstyle delta 0; hygiene ok.
- **Red before the change (HEAD f7ef037934):**
  `<file>: specificity '<key>' sets no section — add section_id to the INSERT with (SELECT id FROM parameter_sections WHERE code = '<code>').`
- **Falsifiers (post-change, each reverted, `cmp` match):**
  1. MISSING restored → `ac008aAnInsertWithNoSectionPasses` fails with
     `expected:<[]> but was:<[V2_6_0_20260102_0000__Gated.sql: specificity 'k_a' sets no section — add section_id to the INSERT with (SELECT id FROM parameter_sections WHERE code = '<code>').]>`
  2. ID branch dropped (`if (false)`) → `ac008bASectionSetByNumericIdFails`, `caseB` and `caseG` fail with
     `[] expected:<1> but was:<0>`.
  3. Bare `else` → `java.lang.NullPointerException: Cannot invoke "String.toLowerCase(java.util.Locale)" because "code" is null`.
- **Evidence re-run (Leader inline, non-author):**
  - Classes wiped, then `mvn -o -pl marlo-web -am test` → exit 0, 2442 / 1080 / 184 compiled,
    `Tests run: 1865, Failures: 0, Errors: 0, Skipped: 6`.
  - The AC-003 grep (as amended) returns exactly 1 hit: `MarloParametersTemplateParseTest.java:226`.
  - **VERIFIED.**
  - Extra check: a grep for `specificities/` or `metadata.json` in xml, java, ftl, properties and js (`target/` and
    the preview images excluded) returns 0. Nothing else reads the deleted file.
- **Reviewer (opus, checklist):** **PASS.**
  - FN-006 and AC-006 are met:
    - no section passes;
    - a numeric id fails (`ac008b`);
    - MIG-002 fails (`ac008c`);
    - MIG-003 fails (`ac008d`, `f`, `g`);
    - MIG-005 holds (caseC, caseD and the unreadable-insert cases);
    - no JSON case is left.
  - Baselines and exemptions are unchanged.
  - Named check, AC-003 as amended 2026-12-16: conforms (1 hit).
  - The forward pointer is discharged.
- **ADVISORY (recorded, not acted on):**
  - **Readability:** the scanner's class Javadoc still cites CHG-SPECGATE-001 FN-001 and the JSON part of FN-006
    without saying that CHG-SPECSIMP-001 narrows them.
  - **Readability:** `throws IOException` is still wrapped onto its own line.
  - **Risk:** a new specificity with no section lands under *Other* with no warning, which is the intended
    behaviour. Forward pointer to T05 (an agent-context note) and T06 (the live *Other* check).
- **spawns:**
  - Implementer: 18 calls, 111,608 tokens, ended complete.
  - Reviewer: 11 calls, 64,096 tokens, ended complete.
- **Running totals vs budget:**
  - Tasks: 3/6.
  - LOC: T03 = 201 (rename) + 48 (scanner) + 1 (deleted JSON) = 250, against an estimate of ~120. Total 782 / ~800.
  - Review rounds: 3/10.
  - **Not over budget yet, but 18 lines from the tripwire.** T04 alone is estimated at ~230, so the budget will be
    exceeded in T04. Escalated at this gate, before T04 starts, rather than stopping in the middle of T04.
- **Gate decision (user, 2026-12-16):** the LOC budget is raised from ~800 to ~1150 in design §10, and review rounds
  stay at 10. T03 is committed.

### CHG-SPECSIMP-001-T04 — Pencil control for the section — live first step (2026-12-16, in progress)

- **Environment finding:** cargo deploys `marlo-web/target/marlo-web.war`. A `mvn test` run does not rebuild it, so
  after T02 and T03 the live screen still served the T01-time WAR (built 10:50; the effect filter was still
  visible). Fix: `mvn -q -o -pl marlo-web -am package -DskipTests` (exit 0, WAR built 13:49 at `fcf351f036`), then
  cargo was restarted. The served JS is `marloParameters.js?20261216-3`, with 0 `.spec-filter-effect` elements.
  Every later live check rebuilds the WAR first. The T01 live checks are not affected: that WAR was built from
  the T01 tree.
- **P-16, settled live** (Chrome on macOS, real key events from the browser tool, focus on a closed
  `select.spec-section-select`, key `deliverable_completed_in_previous_phases_active`, value `2`):
  - ArrowDown → events `keydown:ArrowDown`; the value stays `2`; **no `change`**. The first half of P-16 is
    refuted, harmlessly: nothing in §6.3 depends on `change` firing.
  - Escape → `keydown:Escape`; no other event.
  - Enter → `keydown:Enter`, `keypress:Enter`, then
    **`SUBMIT form=crpParametersForm submitter=save active=__probeSel`**, then `keyup:Enter`. Enter does reach
    `keydown`, **and the browser then submits the form implicitly through the Save button.**
  - On the first Enter, before a submit guard was installed, the page really posted and reloaded
    (`marloParameters.do?edit=true&phaseID=`). The DB hashes after it are unchanged: sections `4bf219c132aff2b1`,
    params `d778e64a8ee7f30c`, custom `ef692c3a5c8c8f69`, history 6. Nothing had been edited, so nothing was
    written.
  - Native popups cannot be driven with the tool's key events. Space, ArrowDown and Enter left the value at `2`.
- **Red before the change (FN-007 defect), observed:**
  - The pick is simulated: value `1` and a dispatched `change`, because native popups cannot be driven. The Esc is
    a real key event.
  - Events: `change=1`, `keydown:Escape=1`, `keyup:Escape=1`.
  - Afterwards: value `1`; `tr.spec-section-changed` is set; save state `dirty` ("Unsaved changes");
    `sectionAssignments['deliverable_completed_in_previous_phases_active']=1`; both selects of the key are at `1`.
    Esc restores nothing. This is the defect FN-007 removes.
  - The page was then left with navigation forced (unsaved changes discarded). DB hashes unchanged.
- **Premise refuted → Pivot Protocol (light): stopped before spawning the Implementer.**
  - §6.3 says "Enter on the select → Confirm". It does not say that Enter must not also submit the form.
  - Unless the Enter keydown calls `preventDefault`, confirming with Enter would also save the whole form at once.
  - The same Enter submit happens on today's code: it is a pre-existing behaviour of the section select.
  - Proposed one-line amendment to §6.3 and P-16, for the user to decide:
    > Enter on the select → **Confirm**; the keydown calls `preventDefault`, so Enter does not submit the form.
- **User decision (2026-12-16):** the amendment is approved.
  - design §6.3: the "Enter on the select" row now requires `preventDefault` on the keydown.
  - design P-16: the row is settled.
  - This is an execute-time spec edit, carried to the T04 and T05 Reviewer briefs as a named conformance check.

### CHG-SPECSIMP-001-T04 — Pencil control for the section — PASS (2026-12-16)

- **Attempts:** 1. **Effort:** high. **Skills:** `impeccable-bridge`, `marlo-verify`.
- **Order:** the first step (settle P-16 live) and the live red before the change were done by the Leader before the
  spawn. Both are recorded in the "live first step" entry above, together with the user-approved §6.3 amendment.
  Cargo was stopped for the build.
- **Files changed (5, +239 −35):**
  - `marloParameters.ftl` (+38 −16): the section cell is a view (`span.spec-section-name` plus the
    `button.spec-section-edit` pencil, `type="button"`, `aria-label` from i18n with the displayed key) and an editor
    (the existing label and select, plus `button.spec-section-cancel`). There is no `name` in the cell.
    - `data-saved` and `data-text-other` are on the select. `data-text-other` is an Implementer addition: the JS needs
      the "Other" text for an empty value.
    - Cache-bust: JS `?20261216-4`, CSS `?20261216-6`.
  - `marloParameters.js` (+97 −5): the `change` bindings at `:54` and `:61` are removed, and the whitelist comment is
    rewritten. New handlers:
    - `openSectionEditor`;
    - `onSectionEditorKeydown`: Enter calls `preventDefault` and `stopPropagation`, then confirms; Esc restores;
    - `onSectionCancel` and `preventSectionCancelFocusLoss` (the mousedown `preventDefault`);
    - `onSectionEditorFocusout`;
    - `confirmSectionEdit`, which calls `onSpecificitySectionChange` with the select as `this`;
    - `restoreSectionEdit`.
    - Native `select.value` is used for disabled inactive options, and an `is-editing` guard stops re-entry.
  - `superadmin.css` (+60 −10): the `.crpParameters .spec-section-*` rules use tokens only. `tr.spec-section-changed`
    now styles the section text.
  - `global.properties` (+2): `marloParameters.section.edit=Change the section of {0}` and
    `marloParameters.section.cancel=Cancel`. No apostrophe, and the only brace is `{0}`.
  - `MarloParametersTemplateParseTest.java` (+42 −4):
    - a new test checks the pencil and Cancel (`type="button"`, no name), the pencil's `aria-label` and `data-saved`;
    - a new test checks the text is not inside `strong` or `small`;
    - the existing guard check is rewritten as an `#if` nesting-depth check.
- **Implementer verification:**
  - Clean compile 2442 / 1080 / 184, BUILD SUCCESS.
  - Suite `Tests run: 1866, Failures: 0, Errors: 0, Skipped: 6`; parse test 16/0/0.
  - Checkstyle delta 0; hygiene ok; `i18n-check.sh` reports no FIX findings.
  - `cache-bust-check.sh` returns `ok marloParameters.ftl:6 - ?20261216-4` and `ok marloParameters.ftl:11 - ?20261216-6`.
    The same 15 + 1 other FTLs are STALE, as already decided at T02.
  - The WAR was packaged.
- **Red run (parse, observed):** the pre-change FTL put back gives `AssertionError: the pencil button must exist`.
- **Falsifiers (post-change, each reverted, `cmp` match):**
  1. `name="x"` on the pencil → `AssertionError: the pencil has no name: <button type="button" name="x" class="spec-section-edit" aria-label="[@s.text name="marloParameters.section.edit"][@s.param]${displayKey}[/@s.param][/@s.text]">`
  2. The text wrapped in `small` → `AssertionError: the section text is not inside small (the row search reads small i)`
- **Evidence re-run (Leader inline, non-author):** with the classes wiped, `mvn -o -pl marlo-web -am package` → exit
  0, 2442 / 1080 / 184 compiled, `Tests run: 1866, Failures: 0, Errors: 0, Skipped: 6`. **VERIFIED.**
- **Live checks (Leader):**
  - Setup: cargo on the WAR built from this tree (served `marloParameters.js?20261216-4` and
    `superadmin.css?20261216-6`), Chrome on macOS, real clicks and real key events, and a capturing `submit` guard.
  - The pick is simulated (`value='1'` plus a dispatched `change`), because the tool cannot drive native select
    popups. The Esc, Enter, Cancel and blur steps are all real input.
  - Key `deliverable_completed_in_previous_phases_active`: saved value 2 (Deliverables), 2 rows.
  - **FN-008:** 1,707 controls, hash `f39d3699b5c9db3b`, on two fresh loads. Equal to the baseline.
  - **Open:** a pencil click, or Enter on the focused pencil, sets `is-editing` and puts focus on the select. Enter on
    the pencil does not submit. A pending pick leaves the state `clean` with 0 inputs.
  - **A. Esc (key):** the editor closes and the value goes back to 2 ("Deliverables"). No `spec-section-changed`,
    state `clean`, 0 inputs, focus on the pencil, no submit.
  - **B. Cancel (click):** the same result as A.
  - **C. Enter on the select (key):** the editor closes. Both rows of the key are at 1 with `data-saved=1` and the text
    "Projects", and `spec-section-changed` is set on both. State `dirty`, one input
    `sectionAssignments['deliverable_completed_in_previous_phases_active']=1`, row index unchanged (0), focus on the
    pencil. **No submit event.**
  - **D. Blur** (after a discarding reload; a real click on a non-focusable area): confirmed exactly as in C, no
    submit.
  - **E. Save clicked while editing** (Chrome; this closes the Reviewer's untested row): the guard logged
    `SUBMIT sa=sectionAssignments['deliverable_completed_in_previous_phases_active']=1 editing=0 active=__pencil`. The
    edit was confirmed before the submit. The submit was blocked by the guard.
  - **Console errors:** none.
  - **Pencil focus ring** after a keyboard Esc: `:focus-visible`, `solid 2px rgb(1, 92, 125)`, offset 2px. The
    target is 32×32 px.
  - **Screenshot** of the editor open: `/tmp/specsimp/shots/t04-section-editor.png`, outside the repo.
  - After every check the page was left with a forced navigation. The DB hashes are unchanged: sections
    `4bf219c132aff2b1`, params `d778e64a8ee7f30c`, custom `ef692c3a5c8c8f69`, history 6.
- **Design-route evidence (Implementer):** `impeccable-bridge → design-routing.md; layout; ENV-2; Operate; polish
  light; motion none; platform mwg, pin default`. No engine probe or launcher call was made, and no download
  consent was needed.
- **Reviewer (opus, full):** **PASS.**
  - The Reviewer traced every §6.3 state × event row in the diff. The named checks conform: §6.3 as amended, the P-16
    row as settled, and AC-003 with no new hit.
  - The CSS uses tokens only (`--marlo-text`, `--marlo-brand-dark`, `--marlo-ink`, `--marlo-radius-xs`, all defined
    in `marlo-redesign.css`).
  - The i18n follows the existing `[@s.param]`-in-attribute pattern.
  - Nothing else in the JS depends on the select's `change`.
  - The Reviewer noted the design-route line was missing from this entry; it is recorded above.
- **ADVISORY (recorded, not acted on):**
  - **Reliability:** the "Save clicked while editing" row relies on the Save button taking focus. Safari does not
    focus a button on click, so there the pick could be lost silently. It is harmless for data, because the select has
    no name. Chrome is now verified (E). Forward pointer to T06: try Save while editing in Safari if a Safari pass is
    run. Otherwise this stays a known limit.
  - **UX:** a focusout confirm always sends focus back to the pencil, including Tab out of Cancel and a click on the
    search box. This follows the spec.
  - **Resilience:** switching browser tabs while editing confirms the pick (null `relatedTarget`), as the spec
    requires. Forward pointer to T05/T06: note this in the walkthrough.
  - **Readability:** the template works out the saved section twice (the `savedValue` loop and the option
    `selected`).
  - **Readability (test):** the guard assertion is now a nesting-depth count, which is weaker than "directly under
    `[#if isSpecificity]`".
- **spawns:**
  - Implementer: 27 calls, 137,283 tokens, ended complete.
  - Reviewer: 16 calls, 88,485 tokens, ended complete.
- **Running totals vs budget (~1150 since the T03 gate):**
  - Tasks: 4/6.
  - LOC: T04 = 274 (estimate ~230). Total 1056 / ~1150.
  - Review rounds: 4/10.
  - Not over budget. T05 (~40) and T06 (~60) would bring the total to about 1156, at the limit. Flagged at this gate.

### CHG-SPECSIMP-001-T05 — `agent-context.md` — PASS (2026-12-16)

- **Attempts:** 2. **Skills:** `cognitive-doc-design`. **File:** `docs/specs/domain/parameters/agent-context.md` only.
- **Red before the edit (HEAD `17ce6229e8`, Leader):**
  `grep -n "specificity-metadata\|SpecificityMetadata\|effect" docs/specs/domain/parameters/agent-context.md` → 18
  lines (`:260, :291, :295–299, :302, :307, :309, :316, :319, :320, :322, :337, :345, :347, :348`).
  - The task scope named only `:260` and `:291–309`, but the Done criterion is a whole-file grep of 0.
  - Leader decision: the brief also covered `:316`, `:319–322`, `:337` and `:345–348`, and asked for the archived gate
    spec to be cited by change id (its folder path contains the banned word). This narrows the work to what the
    task's own Done criterion requires; it adds no scope.
- **Attempt 1 (effort medium):**
  - The old `:291–349` was replaced by "Specificity migrations and previews (no metadata file)". It states three rules:
    no JSON, section optional, and previews by name with a guard-limits table and the DD-11 gap.
  - `:260` now names `SpecificityPreviewImagesTest`. The "add a specificity" steps drop the JSON step. The gate is
    described under `SpecificityMigrationGateTest`. The archived spec is cited as "CHG-SPECGATE-001 (2026-12-15)".
    The effects-only note bullets are removed.
  - The Specificities-tab bullet describes the pencil. It carries two forward pointers: no section lands under
    *Other* with no warning (T03), and switching browser tabs confirms (T04).
  - Grep → 0. Implementer fact-check against the code: the pattern, `409600L`, `BASELINE`, `EXEMPTIONS`,
    `PREVIEW_FOLDER`, the JS handlers, the `appearsIn` key and the CHG-SPECGATE-001 id.
  - **Reviewer: FAIL.** The heading of rule 1 at `:301` read **"No JSON, no chips, no filter."**, and "their
    `marloParameters.*` i18n labels are gone". Both are false as standalone rules: the section chips, the section
    filter and their labels (`global.properties:2539–2550`) remain. Violated: FN-001 and its BUT clause, and
    override a. Remediation: name exactly what is gone, and say the section chips and filter stay.
- **Attempt 2 (effort high; the Reviewer report was passed verbatim):**
  - The rule-1 heading now reads **"No JSON; the metadata-derived chips and filter are gone, the section chips and
    filter stay."**
  - The body says the labels those chips used are gone, and that the section chips, the section filter and their
    labels (`marloParameters.filter.sections`, `marloParameters.section.*`) are unchanged.
  - The literal word "effect" was avoided because the Falsifier grep bans it.
  - Fact checks: `global.properties:2539–2551` still defines `filter.*` and `section.*`, and
    `grep -c "marloParameters.effect" global.properties` → 0.
- **Evidence re-run (Leader, non-author):** the grep returns 0 after each attempt. **VERIFIED.**
- **Reviewer (opus, attempt 2): PASS.**
  - Rules 1, 2 and 3, the pencil text and the DD-11 gap match FN-001, FN-003 to FN-007, NF-006, §5.1, §5.3,
    §6.3 (as amended) and DD-11.
  - The cited code lines were re-opened: `SpecificityMigrationGateTest.java:49` and `:57`;
    `SpecificityPreviewImages.java:61` and `:63`.
  - The Reviewer also ran a case-insensitive `JSON|metadata|chip` sweep and found no leftover claim.
- **Spec tension (recorded, no rework):** the T05 Falsifier grep bans the word "effect", while FN-001 names the
  removed chips "effect" chips. Leaving the word out does not make the text false, so the grep is only broader than
  needed. To be decided at archive or validate.
- **ADVISORY (recorded, not acted on):**
  - The heading "Specificity metadata notes" (`:359`) is stale.
  - The Reviewer suggested restoring the archive path in "Archived history". The Leader rejects this: the path
    contains `specificity-metadata`, which the Falsifier grep bans.
  - "Switching browser tabs while editing also confirms" is inferred from the focusout row of §6.3 and was not seen
    live. Forward pointer to T06: exercise it, or reword it as "leaving the editor by any means confirms".
- **spawns:**
  - Implementer attempt 1: 13 calls, 99,918 tokens, ended complete.
  - Reviewer: 20 calls, 76,863 tokens, ended fail.
  - Implementer attempt 2: 4 calls, 76,990 tokens, ended complete.
  - Reviewer: 9 calls, 60,608 tokens, ended complete.
- **Running totals vs budget (~1150):**
  - Tasks: 5/6.
  - LOC: T05 = 126 (+70 −56; the estimate was ~40). **Total 1182, over ~1150 by 32.**
  - Review rounds: 6/10.

## Budget tripwire: after CHG-SPECSIMP-001-T05 (2026-12-16)

- **Measured:** 1182 changed lines against the ~1150 budget raised at the T03 gate.
  - Per task: T01 338, T02 194, T03 250, T04 274, T05 126.
  - T06 is still to run, estimated at ~60 lines of probes plus its `execution.md` record.
  - Review rounds 6/10 and tasks 5/6 are within budget.
- **Cause:** T05 had to rewrite the whole stale specificity-metadata part of `agent-context.md` to reach its
  whole-file grep of 0. The estimate assumed only `:260` and `:291–309` (~40 lines). The rest of the overrun comes
  from T01 to T03, where test-side rewrites came in larger than estimated.
- **Action:** stopped before T06 and escalated to the user. This stop is never auto-approved. Quoting the rule: "No
  mandate widens pre-approval: an owner brief that says "never stop" or "treat every gate as approved"
  pre-approves routine gates only."
- **User decision (2026-12-16):** the budget is raised to ~1300 LOC in design §10. T05 is committed, and T06 follows.

### CHG-SPECSIMP-001-T06 — Live verification (HITL) — PASS, awaiting the owner's HITL approval (2026-12-16)

- **Run by:** the Leader, as the task scope assigns (no Implementer spawn; no code changed). **Effort:** high.
  **Skills:** `marlo-verify`, `impeccable-bridge` (verification rows only; skill source and engine not used, no
  detector run is in this task's scope).
- **Environment:** cargo on 8080 with the WAR packaged at the T04 tree (T05 was docs only, so it equals HEAD
  `88b4ac3b29`). `zz_specprev`. Chrome on macOS, super admin. Cargo hit its background time limit mid-task and was
  restarted on the same WAR (no build); the session was signed in again.
- **Files changed (2, new):**
  - `probes/t06-tab-walkthrough.js` (175 lines): the AC-001 walkthrough, derived from the SECT t09 probe without its
    effect steps;
  - `probes/t06-live-verification.md` (~190 lines): the evidence report, scrubbed.
- **Evidence (full detail in the probe):**
  - AC-001: 12/12 from a fresh load, fonts loaded. Falsifier: an injected `button.spec-filter-effect` →
    `FAIL E1 … 1`.
  - AC-002: a reload with `e:` applies `s:deliverables` and `q:system` (5 rows), drops `e:`, 0 console errors.
  - AC-003, AC-005, AC-006: cited from the T01–T03 entries; the AC-003 grep re-run here → 1.
  - AC-004: 4 keys × 2 panes, OFF/ON both loaded (834, 600, 1121, 1121 px); 4 toggles per pane; the key without
    images has none. The first pane-45 timeout was the lazy load on a collapsed block.
  - AC-007: Esc, Cancel, Enter and blur from fresh loads, with real clicks, real keys and type-ahead picks (one native
    `change` each); 0 submits on every non-save path. Real save, reload and DB agree (key under Deliverables, chip 14;
    history row 9); restored (row 10). The *Other* group appears live with a key that has no section (rows 11–12).
  - AC-008: 1707 / `f39d3699b5c9db3b` from a fresh iframe load after all saves. Falsifier: a named hidden input →
    1708 / `41fd7ee1e2fb059a`.
  - AC-009: NF-001 greps 0/0/0; NF-002 two new keys, no apostrophes, 0 references to the removed keys; Tab reaches
    the pencil and Cancel, each with a `:focus-visible` outline of solid 2px `rgb(1, 92, 125)`, offset 2px;
    overflow 0 at 1280×800 and 1024×768 (measured in iframes of those sizes, because the maximized window does not
    resize); `cache-bust-check.sh` ok for `marloParameters.ftl` (css `-6`, js `-4`).
- **DB end state:** sections, params and custom equal the pre-flight hashes. History 6 → 12: three round trips, an
  append-only audit table. **Disqualifier handled:** the first round trip (rows 7–8) used a scripted pick (`value` plus
  a dispatched `change`), so it is excluded from the evidence and was re-run with type-ahead picks.
- **Evidence re-run (non-author):** the Reviewer re-derived the probe's expected values from its source and opened
  every screenshot. The live readings come from the Leader's single run, and no Implementer authored them. This is
  recorded as a limit of a Leader-run verification task, not as a VERIFIED re-run.
- **Attempt 1 — Reviewer (opus, checklist; override c): FAIL.**
  1. S3's word choice compared only with single filters, so a page that ignored the switch or the search could
     still match. The header claimed otherwise. Violated: the T06 Falsifier and FN-001's AND rule.
  2. The T02 switch-announcement pointer was not carried to the owner, and the T05 tab-switch pointer had no
     fallback.
  3. The caption of the 1024 screenshot claimed the editor was visible.
- **Attempt 2 (effort high; the report was passed verbatim):**
  - S3 now also requires the result to be smaller than each pair that drops one filter. Re-run: 12/12. Pair counts
    14 (switch dropped) and 22 (search dropped) against 7.
  - Both pointers are now listed under "Known limits carried to the owner".
  - The caption is corrected.
- **Reviewer (opus, attempt 2): PASS.** Non-blocking note, applied: the browser-tab outcome is split. If the owner
  cannot drive the switch, the doc is reworded. If the switch happens and the pick is not confirmed, that is a code
  defect against §6.3.
- **ADVISORY (recorded):** `cache-bust-check.sh` lists 15 other FTLs that load `superadmin.css` without a param,
  kept out of scope by the T04 Leader decision.
- **Carried to the owner (HITL):** the browser-tab switch while editing; the switch announcement with VoiceOver (or
  accept the DOM reading); Safari Save-while-editing remains a known limit.
- **Requirements covered:** AC-001 to AC-009 (FN-001 to FN-008, NF-001 to NF-006), pending the owner's review.
- **spawns:** Reviewer attempt 1: 17 calls, 97,393 tokens, ended fail. Reviewer attempt 2 (resumed): 4 calls,
  104,374 tokens, ended complete.
- **Running totals:**
  - tasks 6/6;
  - LOC 1182 + 363 (probes) + ~75 (this entry) ≈ 1620, against the ~1300 budget → **tripwire**;
  - review rounds 8/10.

## Budget tripwire: at CHG-SPECSIMP-001-T06 (2026-12-16)

- **Measured:** about 1620 changed lines against the ~1300 budget raised at the T05 gate.
- **Cause:** the T05 estimate for T06 was "~60 lines of probes plus its record". The task scope requires a new
  walkthrough (175 lines, a derivation of the 230-line SECT probe) and a full evidence report (~190 lines). The
  estimate counted neither at its real size. No code changed in T06.
- **Action:** stopped at the T06 gate, together with the HITL pause, and escalated to the user. This stop is never
  auto-approved. Quoting the rule: "No mandate widens pre-approval: an owner brief that says "never stop" or "treat
  every gate as approved" pre-approves routine gates only."
- **User decision (2026-12-16):** the budget is raised to ~1650 LOC in design §10.
- **HITL (2026-12-16):** the owner approved T06 ("sí, sube a ~1650, haz el commit y sigue"). No separate report was
  given on the browser-tab switch or the VoiceOver check. Both stay as recorded under "Known limits carried to the
  owner" in `probes/t06-live-verification.md`.

## Summary

| Task | Result | Attempts | Commit |
|---|---|---|---|
| T01 Previews by file name | PASS | 1 | `c33472fc44` |
| T02 Remove effects | PASS | 1 | `f7ef037934` |
| T03 Gate: section optional, no JSON | PASS | 1 | `fcf351f036` |
| T04 Pencil control for the section | PASS | 1 (+ live first step) | `17ce6229e8` |
| T05 `agent-context.md` | PASS | 2 | `88b4ac3b29` |
| T06 Live verification (HITL) | PASS, owner-approved | 2 | this commit |

Totals: 6/6 tasks, about 1620 LOC against the final ~1650 budget, and 8/10 review rounds. The budget tripwire fired three
times (T03, T05, T06), and the user raised the budget each time. Nothing is pushed. Next: `/akili-validate
changes/specificity-tab-simplify`.

## Validation corrections (2026-12-16)

Appended after `/akili-validate`. The entries above are history and stay as written; this block corrects them.

| Report item | Entry above | Correction |
|---|---|---|
| F4 (R3) | T02: "AC-003 pattern (migrations excluded): 70 → 6" | The pre-flight baseline was **71**, so the reading is 71 → 6. The 6 remaining hits are unchanged |
| F7 (R3) | T04: two new tests | **One** new test: the parse test went from 15 to 16 methods, and the suite from 1865 to 1866 |
| F8 (R3) | Summary: "The budget tripwire fired three times (T03, T05, T06)" | At T03 the Leader escalated **early**, at 782 of ~800. The tripwire itself fired twice, at T05 and at T06. The user raised the budget at all three stops |

### Owner acceptances at the T06 HITL (R7)

The owner approved T06 without a separate report on the open checks. That approval accepts these three limits, as
recorded under "Known limits carried to the owner" in `probes/t06-live-verification.md`:

- **Switch name.** The accessible name of the "Only enabled" switch is read from the DOM. No screen reader
  (VoiceOver) check was made.
- **Safari.** Save while the section editor is open was checked in Chrome only.
- **Browser-tab switch.** Confirming the edit by switching browser tabs was not observed live. `agent-context.md` now
  says "leaving the editor by any means confirms" instead of naming the browser-tab case.

### Pending staging items (R8)

These edits touch shared files and are applied on `staging`, never on this branch:

- **`AGENTS.md`, Specificity Implementation Guide (about lines 89–128).** The migration template has no `section_id`
  and does not say that the section is optional (a code sub-select; a missing section shows the key under "Other"),
  nor that OFF/ON preview images are optional by file name. This is a constitutional change.
  *Corrected at archive (2026-12-16): an earlier version of this bullet said the guide "still lists the
  `specificity-metadata.json` step". `grep -n -i "metadata.json" AGENTS.md` returns 0 hits; the guide never had it.*
