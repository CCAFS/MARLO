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
