# Simplify The Specificities Tab — Tasks

**Spec ID:** CHG-SPECSIMP-001
**Status:** Done (validated 2026-12-16)
**Owner:** IBD Team — Kenji Tanaka
**Last Updated:** 2026-12-16
**Implements design:** docs/specs/changes/specificity-tab-simplify/design.md
**Branching:** `feature/specificity-previews` (worktree `../MARLO-specificity-previews`). Same QA cycle as
CHG-SPECSECT-001 and CHG-SUPREDES-001
**Target merge:** staging, with the other specs on the branch

> **Answer first.** The Leader runs a pre-flight, then six tasks in sequence:
>
> | Task | What it does |
> |---|---|
> | T01 | Previews by file name: helper, action lookup, template sources, image guard |
> | T02 | Remove effects: template, JS, CSS, i18n, JSON, loader, model, WARN, tests |
> | T03 | Gate: section optional, no JSON, test renamed |
> | T04 | Pencil control for the section |
> | T05 | `agent-context.md` rewritten for the new rules |
> | T06 | Live verification and the owner's review (HITL) |
>
> No task is `skip-eligible`. Every task touches a hook, an exported symbol or a test other readers run.

## 1. Execution Context

| Item | Value |
|---|---|
| Worktree | `../MARLO-specificity-previews`. Never switch branches in the main checkout |
| Local run | `mvn -o -pl marlo-web cargo:run` on `127.0.0.1:8080`, DB `zz_specprev`. Never `run-marlo-java17.sh` |
| **Concurrency** | Stop our own `cargo:run`, by PID, before any Maven build or test. Restart it only for live checks (CLAUDE.md *Concurrency*) |
| Build gate | The CLAUDE.md clean compile: wipe `target/classes`, `target/test-classes`, generated sources and `maven-status`, then `mvn -q -o -pl marlo-data,marlo-web -am test-compile -DskipTests`. Quote the `Compiling N source files` counts (marlo-data ~2400, marlo-web ~1040) |
| Suite | `mvn -q -o -pl marlo-web -am test`, with `-am` kept |
| Checkstyle | Checkstyle 8.18 jar on the changed `.java` files, delta against HEAD = 0 |
| Cache-bust | Today is `20261216`, and `marloParameters.ftl` already carries `?20261216-4` (CSS) and `?20261216-2` (JS). The next bump the same day is `-5` / `-3`. On a later day, the date starts again with no suffix |
| Red runs at specify | Not executed: our cargo runs from this worktree, so a Maven test now would race it on `target/` (CLAUDE.md *Concurrency*). Each red marked *observed in Txx* is run by that task **before** its change and quoted verbatim in `execution.md`. Greps were run at specify and are quoted |

## 2. Pre-flight Checklist (Leader, before T01, at `4bcdab7535`)

- [x] **P-14.** Fresh load of `marloParameters.do` on `zz_specprev` (cargo at HEAD). Serialize the posted field set
      the CHG-SUPREDES-001 way (ordered `name`, type, value or checked state of every named, enabled control) and
      hash it. Equal to `12e6e2b231d0d6e1` with 1,707 controls: record it. Different: record the new hash and count
      as the FN-008 baseline in `execution.md` and in the T06 probe, and say why.
- [x] **DB baseline.** Record the `zz_specprev` hashes of `parameters` (key, section), `custom_parameters` and
      `parameter_section_history` with `/tmp/supredes/hash.sh`. T06 compares the after-save state against them.
- [x] **Walkthrough baseline.** Run `probes/t09-filter-walkthrough.js` from `changes/specificity-sections` (served
      on 8766) at HEAD and record the pass count. It still has its effect steps; T06 writes the new one.
- [x] **Grep baselines** (run at specify, re-run here):
      - AC-003 pattern with `--exclude-dir=migrations` → 71;
      - `grep -c "spec-filter-effect\|data-effect"` → `marloParameters.ftl` 3, `marloParameters.js` 10.

## 3. Tasks

### CHG-SPECSIMP-001-T01 — Previews by file name

- **Status:** [x] · **Size:** M · **Depends on:** Pre-flight
- **Requirements:**
  - FN-004: preview when both images exist, png / jpg / webp, mixed allowed, "Appears in" optional; BUT a single
    image gives no preview.
  - FN-005: the guard fails on a bad name, a bad extension, an unpaired image or an oversize file, naming the file
    and the fix; the 8 images shipped today pass.
- **Design:** §5.1, §5.2; DD-3, DD-4, DD-11; P-4, P-5, P-15, P-19
- **Scope:**
  - **First step: settle P-15 live.** With cargo running, check that the servlet context lists the image folder.
    One way: a temporary log line, removed before the report. Record the outcome. If the listing is null, use the
    §5.2 fallback (per-candidate `getResource`) and say so.
  - New `utils/specificity/SpecificityPreviewImages.java` (GPL header): the name rule, pairing, ambiguity, the
    409,600-byte limit, and the guard messages (§5.1).
  - `CrpParametersAction`: a lazy per-action map from key to (off, on) file names. `getSpecificityPreviewKeys` and
    `previewImageExists` are replaced by a per-key lookup the view can call. `getSpecificityMetadata` stays until T02.
  - `marloParameters.ftl`: `hasPreview` and both `<img src>` come from the lookup (`:248`, `:322`, `:326`). The
    alt text and "Appears in" do not change. The JS cache-bust is untouched; the FTL itself needs none.
  - New `SpecificityPreviewImagesTest`, with two parts:
    - **contract cases:** mixed extensions pair; a lone off or a lone on gives no pair; uppercase extension,
      `.gif`, `-of` and a missing state are rejected; two offs for one key are ambiguous; a key ending in `-on`
      text is parsed correctly;
    - **guard on the real folder:** it reads `src/main/webapp/global/images/specificities/` and asserts no
      messages.
    `SpecificityMetadataTest` is not touched here; T02 deletes it.
- **Tests:** `SpecificityPreviewImagesTest`; the full suite.
- **Falsifier:**
  - Make the regex accept `gif` → the `.gif` rejection case fails.
  - Make pairing require the same extension → the mixed-extension case fails.
  - Copy one shipped image into a temp guard fixture as `x-off.png` with no partner → the guard returns one
    message naming `x-off.png`.
  - Set the limit to 100,000 → the real-folder guard fails on `homepage_timeline_active-off.png` (108,736 bytes,
    P-19).
- **Red run:** `predicted — greenfield artifact (observed in T01)`. The four reds above are executed against the
  post-change code and quoted verbatim in `execution.md`, then reverted.
- **Disqualifier:**
  - The test proves the contract, not the page.
  - A preview on screen is proven only live (T06 AC-004).
  - A guard test that builds its fixture from names written in the test, and never reads the real folder, does
    not count as the guard.
- **Consumers:** `marloParameters.ftl` (`specificityPreviewKeys` at `:248`); `SpecificityMetadataTest` (calls
  `previewKeys`; deleted in T02). Grep the tests for `getSpecificityPreviewKeys|specificityPreviewKeys|previewImageExists`
  and list every hit.
- **Review:** `checklist`. Override b applies: an exported action method changes.
- **Backend route:** `Backend route: none — project conventions (pure helper + action read)`
- **Skills:** `marlo-verify`
- **Done when:**
  - compile, suite and Checkstyle delta are green, with counts quoted;
  - each falsifier red is quoted;
  - the P-15 outcome is recorded;
  - a live preview shows for `innovation_section_active`, with the screenshot outside the repo.

### CHG-SPECSIMP-001-T02 — Remove effects

- **Status:** [x] · **Size:** M · **Depends on:** T01
- **Requirements:**
  - FN-001: no effect filter or chips. The switch, section chips, search, summary, clear all, empty state and
    expand / collapse all keep working. BUT the shared chip styles are not removed or restyled.
  - FN-002: the fragment keeps `s:`, `on:1` and `q:` and writes no `e:`. An `e:` link opens with no error, `e:` is
    ignored, the rest is applied, and the rewritten fragment has no `e:`. MUST raise no console error.
  - FN-003: no metadata read; JSON, loader and model removed; effect i18n keys and the WARN removed; a key with no
    metadata shows like any row, with no log line.
- **Design:** §1, §6.1, §6.2, §6.4 (`.spec-chips` only); DD-1, DD-2, DD-5; P-1, P-2, P-3, P-11, P-12, P-17, P-20
- **Scope:**
  - `marloParameters.ftl`:
    - the switch row per §6.1 (`:150–156`): effect buttons, label span, `role`, `aria-labelledby` removed; row
      class `spec-filter-toggles`;
    - `effectList` and `rowMeta` removed from the macro (`:241–247`); the chips block removed (`:305–311`);
    - the CHG-SPECPREV comment at `:238` updated;
    - CSS and JS cache-bust bumped.
  - `marloParameters.js`: the effects removed from the state, the filter, the chip sync, the click handler, the
    summary and the fragment (§6.2). `parse` skips `e`. The header comments that cite `e:` (`:3`, `:119–122`, `:383`)
    are updated.
  - `superadmin.css`: `.spec-chips` and its comment removed (`:683–689`). `.spec-chip` and `.spec-filter-chip`
    stay.
  - `global.properties`: the 6 keys of P-20 removed.
  - Java:
    - `SpecificityMetadata.java`, `SpecificityMetadataLoader.java` and the JSON are deleted;
    - in `CrpParametersAction`, `getSpecificityMetadata`, `warnSpecificitiesWithoutMetadata`, the field and the
      imports are removed;
    - `SpecificityMetadataTest` is deleted.
  - `MarloParametersTemplateParseTest`: the effect-button assertions (`:225–228`) removed. Asserted instead: no
    `spec-filter-effect`, no `marloParameters.effect.`, and the switch still present with `role="switch"`
    (`:229` kept).
  - The gate test and scanner still reference the JSON until T03. To keep this task compiling, T02 leaves the
    test-side JSON readers alone. **The JSON file is deleted in T03**, with its last readers; T02 deletes only the
    main classes. Order inside T02:
    1. change the gate test to stop calling `SpecificityMetadataLoader`, using a key-to-effects map it builds
       itself (T03 removes it);
    2. then delete the classes.
- **Tests:** `MarloParametersTemplateParseTest` (updated); the full suite.
- **Falsifier:**
  - Put an effect button back in the FTL → the "no `spec-filter-effect`" assertion fails.
  - Delete the switch → the `:229` assertion fails.
  - Delete `.spec-chip` (`:691`) from the CSS → the T06 live check shows the section chips unstyled. No automated
    check sees this; the Disqualifier names it.
  - Make `serializeSpecificityState` write `e:` again → the T06 fragment step fails.
- **Red run:**
  - The parse assertions: `predicted — greenfield artifact (observed in T02)`, quoted in `execution.md`.
  - Grep baseline as run at specify: AC-003 pattern (migrations excluded) → 71 hits; `spec-filter-effect|data-effect`
    → FTL 3, JS 10. Post-change: `spec-filter-effect|data-effect` 0; the AC-003 pattern 6 after T02, then 1 after T03
    (AC-003 as amended). Corrected at validation, 2026-12-16.
- **Disqualifier:**
  - Greps and parse tests prove removal, not behaviour. The switch filtering, section chips, summary, clear all,
    the `e:` link and the console are proven live in T06 (AC-001, AC-002).
  - A green suite with the gate test still loading the JSON means the JSON was not really gone; the grep is the
    check.
- **Consumers:**
  - `marloParameters.js` (all effect readers);
  - `MarloParametersTemplateParseTest`;
  - `SpecificityMetadataTest` (deleted);
  - `SpecificityMetadataGateTest` and `SpecificityMigrationScanner` (made to compile);
  - `changes/specificity-sections/probes/t09-filter-walkthrough.js` (history, not edited; T06 replaces it).
- **Review:** `checklist`. Overrides b and d apply: removed hooks and reverted behaviour.
- **Backend route:** `Backend route: none — project conventions (deletions only)`
- **Design route:** `load impeccable-bridge → design-routing.md; playbook layout; ENV-2; mode Operate; polish light; motion none; platform mwg, pin default`
- **Skills:** `marlo-verify`, `impeccable-bridge`
- **Done when:**
  - compile, suite, Checkstyle delta and the FreeMarker parse are green;
  - the greps are quoted as 0, except the JSON file itself, which T03 deletes;
  - `cache-bust-check.sh` is ok;
  - the i18n removal is reviewed;
  - the design-route evidence line is in the report.

### CHG-SPECSIMP-001-T03 — Gate: section optional, no JSON

- **Status:** [x] · **Size:** S · **Depends on:** T02
- **Requirements:** FN-006:
  - an insert with no section passes and shows under *Other*;
  - BUT a numeric id fails, naming key and file;
  - an `UPDATE` that moves a section fails (MIG-002);
  - an unknown or later code fails (MIG-003);
  - no JSON requirement (MIG-004 removed);
  - MIG-005 holds.
- **Design:** §5.3; DD-5, DD-6; P-6, P-7, P-22, P-23
- **Scope:**
  - `SpecificityMigrationScanner`:
    - `gate(...)` loses `declared` and `allowed`;
    - `effectsFailure` is deleted;
    - in `addInsertFailures`, the MISSING failure is removed and the code check becomes an explicit `CODE` branch
      (P-23).
  - `SpecificityMetadataGateTest` is renamed `SpecificityMigrationGateTest` with `git mv`:
    - `REAL_JSON` and the JSON helpers are removed;
    - `ac008aAnInsertWithNoSectionFails` (`:331`) is inverted to a pass case;
    - `caseAANewCategory2KeyNeedsAMetadataEntry` (`:211`) and `realRunCanFailWhenAKeyIsMissingFromTheMetadata`
      (`:190`) are deleted;
    - baselines and exemptions are kept.
  - `SpecificityMigrationScannerTest`: the `gate(...)` callers are updated.
  - `specificity-metadata.json` is deleted, with the `specificities/` folder if it is empty.
- **Tests:** `SpecificityMigrationGateTest`, `SpecificityMigrationScannerTest`; the full suite.
- **Falsifier:**
  - Restore the MISSING failure → the inverted no-section case fails with "sets no section".
  - Drop the ID branch → the numeric-id case passes and must fail.
  - Use a bare `else` for the code check → the no-section case throws a NullPointerException (P-23).
- **Red run:** observed in T03, before the change: the current no-section case reports
  `<file>: specificity '<key>' sets no section — add section_id to the INSERT with (SELECT id FROM parameter_sections WHERE code = '<code>').`
  (`SpecificityMigrationScanner.java:936–937`). Once the case is inverted, that message is its red. Quote it
  verbatim.
- **Disqualifier:** the gate test runs locally only, not in CI (CHG-SPECGATE-001). A green suite proves the
  scanner, not that CI blocks a bad migration. "Shows under *Other*" is proven by P-10's code and live in T06,
  not by this test.
- **Consumers:** `SpecificityMigrationScannerTest`; the `kaizen/changes--specificity-metadata-gate.md` text (history,
  not edited); `agent-context.md:260` (T05).
- **Review:** `checklist`. Override d applies: the gate behaviour is reverted.
- **Backend route:** `Backend route: none — project conventions (test-side code)`
- **Skills:** `marlo-verify`, `marlo-migration` (gate rules context only; no migration is written)
- **Done when:**
  - the suite is green;
  - the three falsifier reds are quoted;
  - `grep -rn "specificity-metadata\|SpecificityMetadata\|marloParameters.effect" marlo-web/src --exclude-dir=migrations`
    = 1 is quoted, the hit being the negative assertion in `MarloParametersTemplateParseTest` (AC-003 as amended
    2026-12-16).

### CHG-SPECSIMP-001-T04 — Pencil control for the section

- **Status:** [x] · **Size:** M · **Depends on:** T03
- **Requirements:**
  - FN-007:
    - text plus a pencil with an accessible name; activating the pencil shows the select with focus;
    - Enter or leaving the editor confirms; Esc or Cancel restores;
    - after Cancel, the state stays clean and no `sectionAssignments` input is added;
    - confirm marks dirty, updates every row of the key, and is saved as today;
    - BUT the row does not move in the DOM.
  - FN-008: no named control added, removed, renamed or reordered.
  - NF-001, NF-002, NF-003.
- **Design:** §6.3, §6.4; DD-7, DD-8, DD-9; P-8, P-9, P-11, P-16, P-21
- **Scope:**
  - **First step: settle P-16 live.** In Chrome, check whether the arrow keys fire `change` on the closed select
    and whether Enter reaches `keydown`. Record the result.
  - `marloParameters.ftl` section cell per §6.3: the view with the text and pencil; the editor with the existing
    label, select and Cancel; `data-saved`. No `name` anywhere. The CSS and JS cache-bust are bumped.
  - `marloParameters.js`:
    - remove the `change` bindings at `:54` and `:61`;
    - add open, Confirm and Restore per the §6.3 transition table;
    - Confirm calls the existing mirroring with the select as `this`, then updates `data-saved` and the text on
      every row of the key, then calls `markParametersDirty()`;
    - Cancel's mousedown calls `preventDefault`;
    - update the `:56–58` comment.
  - `superadmin.css` per §6.4: `.crpParameters .spec-section-*` rules, tokens only. The `tr.spec-section-changed`
    rule moves to the text.
  - `global.properties`: 2 keys (the pencil `aria-label` with `{0}`, and Cancel). Apostrophes doubled.
  - `MarloParametersTemplateParseTest`:
    - the select keeps `spec-section-select`, `data-key` and no `name`;
    - the pencil and Cancel are `type="button"` with no `name`;
    - the pencil has an `aria-label`;
    - the section text is not inside `strong` or `small`.
  - Design route: `load impeccable-bridge → design-routing.md; playbook layout; ENV-2; mode Operate; polish light; motion none; platform mwg, pin default`.
- **Tests:** `MarloParametersTemplateParseTest` (updated); the full suite. The interaction is tested live (no JS
  test harness exists in MARLO).
- **Falsifier:**
  - Give the pencil a `name` → the "no `name`" assertion fails, and the T06 field-set hash changes.
  - Keep the `:61` binding → the live Cancel path shows dirty.
  - Drop the mousedown `preventDefault` → in Safari, or in Chrome with a click on Cancel, the value is confirmed
    instead of restored (live).
  - Write the text inside `small` → the parse assertion fails.
- **Red run:**
  - Parse assertions: `predicted — greenfield artifact (observed in T04)`.
  - Live, before the change (observed in T04): pick another section and press Esc. Today the state is already
    dirty and a `sectionAssignments` input exists. This is the defect FN-007 removes. Quote both readings.
- **Disqualifier:**
  - The parse test proves the markup, not the interaction.
  - A live run that drives the select with `.val()` plus a synthetic `change` does not use the keyboard, so it
    does not prove the Enter and Esc paths. Use real key events (the browser tool's key presses).
- **Consumers:**
  - `marloParameters.js` (`onSpecificitySectionChange`, `markParametersDirty`, the `:59–60` whitelist);
  - `MarloParametersTemplateParseTest:172–173`;
  - `superadmin.css:578–606` (`spec-section-*`);
  - CHG-SUPREDES-001 `probes/preflight-baselines.md` (history, not edited).
  - Grep the tests for `spec-section-select|spec-section-field|spec-section-changed` and list every hit.
- **Review:** `full`. Overrides a, b and d apply: a changed hook, the save trigger and removed bindings.
- **Skills:** `impeccable-bridge`, `marlo-verify`
- **Done when:**
  - compile, suite, Checkstyle delta and parse are green;
  - `cache-bust-check.sh` is ok;
  - the i18n lines are reviewed;
  - the P-16 outcome is recorded;
  - the live red before the change and the four paths after it (Esc, Cancel click, Enter, blur) are quoted;
  - the design-route evidence line is in the report.

### CHG-SPECSIMP-001-T05 — `agent-context.md`

- **Status:** [x] · **Size:** S · **Depends on:** T04
- **Requirements:** NF-006, which covers three rules: no JSON, section optional, previews by name.
- **Design:** DD-10, DD-11; P-18
- **Scope:** `docs/specs/domain/parameters/agent-context.md`:
  - replace `:291–309` with the three rules, the guard limits (name, extension, pairing, ambiguity, 400 KB) and
    the accepted key-existence gap (DD-11);
  - fix `:260` (`SpecificityMetadataTest`);
  - mention the pencil in the screen description.
  - `AGENTS.md` is not touched; it stays a staging pending item.
- **Tests:** none.
- **Falsifier:**
  - `grep -n "specificity-metadata\|SpecificityMetadata\|effect" docs/specs/domain/parameters/agent-context.md`
    returns ≥ 1 → fail.
  - Baseline at specify: hits at `:260`, `:291–309`.
- **Red run:** the grep above at `4bcdab7535`, quoted in `execution.md` before the edit.
- **Disqualifier:** a 0 grep proves the old words are gone, not that the new rules are right. The Reviewer reads
  the section against design §5.1, §5.3 and DD-11.
- **Consumers:** none.
- **Review:** `checklist`. Override a applies: other agents read this file.
- **Skills:** `cognitive-doc-design`
- **Done when:** the grep is 0 and the Reviewer has checked the three rules against the design.

### CHG-SPECSIMP-001-T06 — Live verification (HITL)

- **Status:** [x] · **Size:** M · **Depends on:** T05
- **Requirements:** AC-001…AC-009, clause by clause
- **Design:** §6, §7; P-14, DD-11
- **Scope:** on `127.0.0.1:8080`, after a build at the branch head, the Leader runs:
  - **AC-001:** a new walkthrough `probes/t06-tab-walkthrough.js`, derived from the SECT t09 walkthrough without
    the effect steps:
    - 0 effect buttons and 0 effect chips;
    - the switch filters;
    - the section chips keep their counts, their OR rule and their AND rule with search and the switch;
    - summary, clear all, empty state, expand and collapse all work;
    - the section chips are styled (computed border and background equal to the pre-flight reading).
  - **AC-002:** open `#sf-<id>=s:deliverables;e:screen;q:system`. Deliverables and "system" are applied, the
    fragment is rewritten without `e:`, and the console shows 0 errors.
  - **AC-004:** each of the 4 shipped keys shows its preview, both images load (`naturalWidth` > 0), and a key with
    no images shows no toggle. This also covers the DD-11 substitute: every shipped pair shows on its row.
  - **AC-007:** each path starts from a fresh load:
    1. Esc: text restored, state clean, no `sectionAssignments` input;
    2. Cancel click: the same;
    3. Enter: the text changes on every row of the key, the state is dirty, one input is present, and the row
       has not moved (same index);
    4. blur: the same as Enter.
    Then save and reload. The key is under its new section, and the DB `parameters.section_id` and
    `parameter_section_history` agree. Finally, the section is moved back to restore `zz_specprev`.
  - **AC-008:** the posted field set from a fresh load hashes to the pre-flight baseline, with the same count.
  - **AC-009:**
    - the greps (NF-001 literals and namespace; NF-002 i18n);
    - the keyboard path to the pencil and Cancel, with a 2px `:focus-visible` ring read from the computed outline;
    - `scrollWidth − clientWidth` no greater than the CHG-SUPREDES-001 baseline at 1280×800 and 1024×768;
    - `cache-bust-check.sh`;
    - the T05 review.
  - **AC-003, AC-005, AC-006:** cite the T02, T01 and T03 evidence.
  - **Screenshots:** in `/tmp/supredes/shots`, not committed.
  - **Evidence:** `probes/t06-live-verification.md`, scrubbed (no emails, names, home paths or credentials).
- **Tests:** as listed. The Reviewer opens every screenshot.
- **Falsifier:**
  - Each AC carries its negative clause, and a run with no observed refusal fails this task.
  - The FN-008 falsifier is applied once in the page: add a named hidden input, then serialize. The hash must
    differ (red). Then reload.
- **Red run:** n/a. This is a verification task with no code.
- **Disqualifier:**
  - geometry read from class names instead of rects;
  - a save clicked before the page JS has initialised;
  - a field-set hash taken after an earlier save on the same page;
  - fonts not loaded at capture time (`document.fonts.status` ≠ `loaded`);
  - key paths driven by `.val()` plus a synthetic `change`.
- **Consumers:** n/a.
- **Review:** `checklist`
- **Skills:** `marlo-verify`, `impeccable-bridge`
- **Done when:**
  - every AC row has its evidence in the probe;
  - `zz_specprev` is back to the pre-flight state (hashes equal), or the difference is explained;
  - the owner reviews the live tab at the HITL pause and approves.

## 4. Dependency Graph

```
Pre-flight ── T01 ── T02 ── T03 ── T04 ── T05 ── T06
```

The tasks run in sequence, for three reasons:
- T01, T02 and T04 share `marloParameters.ftl`, the JS and the parse test.
- T02 and T03 share the gate test.
- CLAUDE.md allows one AKILI session per checkout.

## 5. Coverage (clause level)

| Clause | Task |
|---|---|
| FN-001: no effect filter or chips | T02; T06 AC-001 |
| FN-001: switch, section chips, search, summary, clear all, empty state, expand / collapse keep working | T02 (switch assertion); T06 AC-001 walkthrough |
| FN-001 BUT: shared chip styles not removed or restyled | T02 scope (`.spec-chip` kept); T06 AC-001 computed style |
| FN-002: keeps `s:`, `on:1`, `q:`; no `e:` written | T02; T06 AC-001 (fragment after filtering), AC-002 |
| FN-002: `e:` link opens, `e:` ignored, rest applied, rewritten without `e:` | T02; T06 AC-002 |
| FN-002 MUST: no console error | T06 AC-002 |
| FN-003: JSON, loader, model, i18n keys, WARN removed | T02 (classes, keys, WARN), T03 (JSON); AC-003 grep in T03 |
| FN-003: a key with no metadata shows like any row, no log line | T02 (WARN removed); T06 AC-001 (all rows render) |
| FN-004: preview when both exist, png / jpg / webp, mixed | T01 contract cases (mixed extensions: unit test only); T06 AC-004 (the shipped `.png` pairs) |
| FN-004: "Appears in" optional | T01 (FTL unchanged at `:317–330`), code only. T06 AC-004 saw previews but recorded no Appears-in reading (narrowed at validation, 2026-12-16) |
| FN-004 BUT: one image gives no preview | T01 lone-off and lone-on cases |
| FN-005: guard on name, extension, pairing, size, naming the file and the fix | T01 |
| FN-005: the 8 shipped images pass | T01 real-folder guard |
| FN-006: no section passes, shows under *Other* | T03 (inverted case); T06 (P-10 grouping, Other group visible) |
| FN-006 BUT: numeric id fails | T03 |
| FN-006: MIG-002, MIG-003, MIG-005 kept; MIG-004 removed | T03 |
| FN-007: text, pencil with an accessible name, select with focus | T04 parse; T06 AC-007, AC-009 keyboard |
| FN-007: Enter or blur confirms; Esc or Cancel restores | T04; T06 AC-007 paths 1–4 |
| FN-007 cancel: clean, no `sectionAssignments` | T04; T06 AC-007 paths 1–2 |
| FN-007 confirm: dirty, every row of the key, saved as today | T04; T06 AC-007 path 3 + save + DB |
| FN-007 BUT: row does not move | T06 AC-007 path 3 (same index) |
| FN-008: posted field set unchanged, from a fresh load | Pre-flight P-14; T04 (no `name`); T06 AC-008 |
| NF-001 … NF-006 | T02/T04 greps; T05; T06 AC-009 |

## 6. Estimates

| Measure | Value |
|---|---|
| LOC | ~800 changed lines at specify; raised to ~1650 during execution (design §10) |
| Review rounds | 10 |
| PR strategy | One PR with the branch's other specs (one QA cycle), as for CHG-SUPREDES-001. If the owner wants it split: PR 1 = T01–T03 (Java, gate, removal), PR 2 = T04–T06 (pencil and verification) |
