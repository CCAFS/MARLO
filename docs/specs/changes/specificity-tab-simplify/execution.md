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
