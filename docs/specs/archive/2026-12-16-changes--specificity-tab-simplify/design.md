# Simplify The Specificities Tab — Design

**Spec ID:** CHG-SPECSIMP-001
**Status:** Implemented (validated 2026-12-16)
**Last Updated:** 2026-12-16
**Requirements:** `requirements.md` (FN-001…FN-008, NF-001…NF-006, AC-001…AC-009)

> **Answer first.** Four changes are made. None of them changes the schema, the save pipeline, or the named
> controls of the form.
> 1. **Effects removed.** The effects go from the template, the script, the CSS, i18n, the JSON, its loader, its
>    model and the WARN. The "Only enabled" switch stays on a row of its own, and the shared `.spec-chip` rule
>    stays.
> 2. **Previews by file name.** A new pure helper reads the file names in the image folder once. The action asks
>    it which keys have an off/on pair, and the template uses the real file names. The image guard test uses the
>    same helper.
> 3. **Section optional in the gate.** A missing section passes. A numeric id still fails. The JSON check is
>    gone, and the gate test is renamed to `SpecificityMigrationGateTest`.
> 4. **Pencil control.** The existing nameless select stays, closed behind a text-and-pencil view. A section change
>    is applied only when it is confirmed (Enter, or focus leaving the editor). Esc or Cancel restores the saved
>    value. The confirm step reuses today's mirroring and hidden `sectionAssignments` input, and it is now the only
>    path that marks the section change dirty.

## Document Control

| Field | Value |
|---|---|
| Spec Path | `changes/specificity-tab-simplify` |
| Depth | Standard |
| Verified at | `4bcdab7535` (static reads in this worktree) |
| Skill source | `vendored (4.11.0)`, the same copy CHG-SUPREDES-001 recorded. The engine is not probed at specify: the design is code-led on the existing §8.5 components, so it needs no launcher call. T04 probes it |
| Backend route | Java work is limited to a pure helper, one action read and test code. It adds no endpoint, no persistence and no transaction. `software-architect` → `references/backend-routing.md`: none — project conventions (`AGENTS.md`, Hard rules 6–8) |
| Stack skills | From the `## Skill Map`: `marlo-verify` for every task. `error-handling-patterns` and `api-design-principles` do not apply, because no validator or REST change is made |
| Page mode | *PTF Parameters*, Specificities tab: **Operate** (an admin settings table). Environment class: an existing MARLO surface on the §8.5 components (`docs/ux-ui/design.md` §8.5, §8.6). No new direction: the pencil reuses the tab's tokens and button shapes |

## 1. Architecture Overview

| Layer | Change | Req |
|---|---|---|
| FTL `marloParameters.ftl` | The effect buttons, the label and the group role are removed from the switch row, and the effect chips are removed from each row. The section cell becomes a view (text plus pencil) and an editor (label, select, Cancel). The preview `<img>` sources come from the action's per-key file names | FN-001, FN-004, FN-007 |
| JS `marloParameters.js` | Effects are removed from the state, the filter, the chip sync and the fragment. `e:` is ignored on parse. The pencil gets open, confirm and restore handlers. The change binding on the section select (`:54`, `:61`) is replaced by the confirm step | FN-001, FN-002, FN-007 |
| CSS `superadmin.css` | `.spec-chips` (the row effect container) is removed. `.spec-chip` and `.spec-filter-chip` stay. New `.crpParameters .spec-section-*` rules style the view and the editor, with tokens only | FN-001, FN-007, NF-001 |
| Java main | `SpecificityMetadata`, `SpecificityMetadataLoader` and the JSON are deleted. The new `utils/specificity/SpecificityPreviewImages` holds the naming contract. In `CrpParametersAction`, `getSpecificityMetadata`, `warnSpecificitiesWithoutMetadata` and `previewImageExists` are removed, and `getSpecificityPreviewKeys` is replaced by a per-key preview lookup | FN-003, FN-004 |
| Java test | `SpecificityMetadataTest` is replaced by `SpecificityPreviewImagesTest` (contract cases plus the guard on the real folder). `SpecificityMetadataGateTest` is renamed `SpecificityMigrationGateTest`. The effects and the MISSING failure are removed from `SpecificityMigrationScanner`. `SpecificityMigrationScannerTest` and `MarloParametersTemplateParseTest` are updated | FN-003, FN-005, FN-006 |
| i18n `global.properties` | 6 keys removed: `marloParameters.effect.*` (5) and `marloParameters.filter.label`. 2 keys added for the pencil and Cancel | NF-002 |
| Docs | `docs/specs/domain/parameters/agent-context.md`: the JSON section is replaced by the new rules | NF-006 |
| Cache-bust | `marloParameters.ftl`: the CSS and JS params are bumped | NF-004 |

No change to data, API, actions other than `CrpParametersAction`, validators, interceptors, or the `sectionAssignments`
save.

## 2. Extended Directory Structure

| Path | Change |
|---|---|
| `marlo-web/src/main/resources/specificities/specificity-metadata.json` | Deleted. The `specificities/` folder is deleted too if nothing else is left in it |
| `marlo-web/src/main/java/org/cgiar/ccafs/marlo/utils/specificity/SpecificityMetadata.java`, `SpecificityMetadataLoader.java` | Deleted |
| `marlo-web/src/main/java/org/cgiar/ccafs/marlo/utils/specificity/SpecificityPreviewImages.java` | New (GPL header). The naming contract |
| `marlo-web/src/main/java/org/cgiar/ccafs/marlo/action/superadmin/CrpParametersAction.java` | Preview lookup; metadata and WARN removed |
| `marlo-web/src/main/webapp/WEB-INF/global/views/superadmin/marloParameters.ftl` | Effects removed, preview sources, section cell, cache-bust |
| `marlo-web/src/main/webapp/global/js/superadmin/marloParameters.js` | Effects removed, pencil |
| `marlo-web/src/main/webapp/global/css/superadmin/superadmin.css` | `.spec-chips` removed; section view and editor rules |
| `marlo-web/src/main/resources/global.properties` | −6 / +2 keys |
| `marlo-web/src/test/java/.../utils/specificity/SpecificityMetadataTest.java` | Deleted, replaced by `SpecificityPreviewImagesTest.java` |
| `marlo-web/src/test/java/.../utils/specificity/SpecificityMetadataGateTest.java` | Renamed `SpecificityMigrationGateTest.java`; JSON reads removed |
| `marlo-web/src/test/java/.../utils/specificity/SpecificityMigrationScanner.java`, `SpecificityMigrationScannerTest.java` | `effectsFailure` and the MISSING failure removed; `gate(...)` loses its JSON arguments |
| `marlo-web/src/test/java/.../action/superadmin/MarloParametersTemplateParseTest.java` | Effect assertions out; switch, pencil and editor assertions in |
| `docs/specs/domain/parameters/agent-context.md` | New rules |
| `docs/specs/changes/specificity-tab-simplify/probes/` | New walkthrough and the live evidence (T06) |

## 3. Data Model / 4. API

None. No table, column, migration or endpoint. `parameter_sections` and the `sectionAssignments` binding are read as
they are.

## 5. Backend Module Design

### 5.1 `SpecificityPreviewImages` (FN-004, FN-005)

A final utility class with no state and no I/O, so the action and the guard test apply one contract.

| Element | Contract |
|---|---|
| File name rule | `<key>-<state>.<ext>`. `<key>` is a stored key (lowercase letters, digits, `_`). `<state>` is `off` or `on`. `<ext>` is `png`, `jpg` or `webp`, in lowercase. The rule is anchored, so `-off` cannot match inside a key |
| Pairing | From a collection of bare file names, it returns, for each key that has **both** states, the off file name and the on file name. Different extensions are allowed. Two files for the same key and state (for example `a-off.png` and `a-off.jpg`) are ambiguous: the key gets no preview, and the guard fails on it |
| Size limit | 409,600 bytes, exposed as a constant the guard reads |
| Key existence | Not checked. The JSON was the only key list the old guard had (`SpecificityMetadataTest.java:105–106,163–167`). With the JSON gone, a correctly paired image for a misspelled key passes the guard and simply never shows. This is an accepted loss (DD-11): the migrations hold no complete key list a test can read, and the HITL preview check in T06 is the substitute |
| Guard helper | From a list of (name, size) pairs, it returns one message per violation: bad name or extension, unpaired, ambiguous, oversize. Each message names the file and the fix |

### 5.2 `CrpParametersAction` (FN-003, FN-004)

- **Removed:** `getSpecificityMetadata()` (`:194–200`), `warnSpecificitiesWithoutMetadata` (`:220–242`),
  `previewImageExists` (`:458–466`), the `specificityMetadata` field, and the imports they use.
- **Preview lookup:** a lazily built per-action map from stored key to its (off, on) file names. On first read it
  lists `/global/images/specificities/` through the servlet context's resource paths once, keeps the base names,
  and calls the helper. A null context or a null listing gives an empty map, so the page shows no previews and
  no error is raised. The map is computed once per action instance, as today (`:207–212`).
- **View read:** the template asks for a key's preview pair (empty when absent). It checks presence and builds both
  `<img>` sources from it. A key that is not category 2 is never asked, because the macro only asks for
  `isSpecificity` rows (`marloParameters.ftl:239,243`).
- **Not changed:** `getSectionGroups`, `getSectionIdOf`, `getInactiveSectionOf`, the save and the section-assignment
  persistence.

### 5.3 Gate (FN-006)

| Item | Change |
|---|---|
| `SpecificityMigrationScanner.gate(...)` | The `declared` and `allowed` parameters (the JSON effects) are dropped |
| `addInsertFailures` | The `effectsFailure` call (`:931`) and the MISSING failure (`:935–937`) are removed. The ID branch (`:938–940`) stays. The code check (`:941–945`) becomes an explicit `CODE` branch: a MISSING finding carries a null code (`:90`) and `sectionCodeFailure` lowercases it (`:830`), so a bare `else` would throw on every insert without a section (Step 2.3 finding 1) |
| `effectsFailure` (`:847–864`) | Deleted |
| Unreadable-file message | It still names the code sub-select. "add section_id" is no longer required wording |
| MIG-002, MIG-003, MIG-005 | Unchanged |
| Gate test | Renamed `SpecificityMigrationGateTest`. `REAL_JSON`, `realMetadata`, `realDeclared` and `declaring` are removed. The cases that assert the old rules are inverted or deleted, not just renamed: `ac008aAnInsertWithNoSectionFails` (`:331`) becomes a pass case, and `caseAANewCategory2KeyNeedsAMetadataEntry` (`:211`) and `realRunCanFailWhenAKeyIsMissingFromTheMetadata` (`:190`) are deleted. The baselines (`BASELINE`, `OLD_BASELINE`), the exemptions and the real-folder run stay |

## 6. Frontend / UX Component Architecture

### 6.1 Switch row (FN-001)

The row `div.spec-filter-bar.spec-filter-effects` (`marloParameters.ftl:150–156`) keeps only the
`spec-filter-only-enabled` switch. Its label span, `role="group"` and `aria-labelledby` are removed, because one
switch with its own visible label needs no group name. The row class `spec-filter-effects` is renamed
`spec-filter-toggles`. The switch keeps its classes, `role="switch"` and `aria-checked`. The section chip row above
it is not touched.

### 6.2 Fragment (FN-002)

`emptySpecificityState` loses `effects`. `serializeSpecificityState` stops writing `e:`. `parseSpecificityState`
keeps reading `s`, `on` and `q`, and treats `e` like any unknown part, so it is skipped with no exception. The load
path already writes the fragment back after the restore (`marloParameters.js:32–33`), so an old `e:` link comes back
without `e:`.

### 6.3 Section cell (FN-007)

| Part | Markup (no `name` on any element) | Notes |
|---|---|---|
| View | `span.spec-section-view` holding `span.spec-section-name` and `button.spec-section-edit` (`type="button"`, pencil icon `aria-hidden`, `aria-label` = i18n "Change the section of {0}" with the displayed key) | The text is the section name, "Other" (`marloParameters.section.other`) for no section, or the inactive name plus the inactive suffix. Not inside `strong` or `small i`, so the row search is unchanged |
| Editor | `span.spec-section-editor` holding the existing `label[for]`, the existing `select.spec-section-select` (same id, `data-key`, options) and `button.spec-section-cancel` (`type="button"`, i18n "Cancel") | Hidden unless the field has `is-editing` |
| Saved value | `data-saved` on the select = the value rendered by the server | Updated on confirm, on every select of the key |

**States and transitions.** Every state a cell can be in has a defined action for each event.

| State | Event | Result |
|---|---|---|
| View | Pencil activated (click, Enter, Space) | `is-editing` on; focus on the select |
| Editing | Select `change` (arrow keys, mouse pick) | Nothing is applied. The value is pending |
| Editing | Enter on the select | **Confirm**. The keydown calls `preventDefault`, so Enter does not submit the form (P-16: Chrome submits the form implicitly on Enter in a focused select; amended 2026-12-16, user-approved) |
| Editing | Esc on the select or on Cancel | **Restore** |
| Editing | Cancel activated | **Restore**. Mousedown on Cancel calls `preventDefault`, so focus stays inside the editor and the click is not taken as a blur |
| Editing | Focus leaves the editor (focusout whose `relatedTarget` is outside the editor, or null) | **Confirm** |
| Editing | Focus moves between the select and Cancel | Nothing |
| Any | Save clicked while editing | The Save button takes focus first, so focusout confirms before the form submits |

**Confirm.**
1. If the pending value equals `data-saved`, the editor closes and nothing else happens: no dirty mark, no input.
2. Otherwise, the existing mirroring runs on every select of the key: the value is set, `tr.spec-section-changed` is
   added, and the one hidden `sectionAssignments['<key>']` input is written. Then `data-saved` and the
   `span.spec-section-name` text are updated on every row of the key, and `markParametersDirty()` is called.
3. The editor closes and focus returns to the pencil.

**Restore.** The select gets back its `data-saved` value. No `sectionAssignments` input is written or changed, and
no dirty mark is made. The editor closes and focus returns to the pencil.

**Row placement.** The row stays where it is until the save and the reload. The existing comment at
`marloParameters.js:552–555` holds.

**Disabled inactive option.** If the saved value is an inactive section (a disabled option), the editor still
opens. Restore puts the select back on it. Confirming the same value is a no-op.

### 6.4 Styling (NF-001, NF-003)

The rules are scoped under `.crpParameters`, with tokens only.
- The view is inline-flex: name and pencil.
- The pencil is an icon button with a 32px hit area, `--marlo-ink` icon colour, and the brand focus ring (the
  `.spec-filter-bar .spec-switch:focus-visible` pattern, `superadmin.css:509–515`).
- Cancel is a ghost text button with the same focus ring.
- `tr.spec-section-changed` (`superadmin.css:606`) is moved from the select to `span.spec-section-name`, so the
  changed state shows on the text.
- `.spec-chips` (`:684–689`) is removed, and so is its comment, which names effect chips. `.spec-chip` (`:691`)
  stays, because `.spec-chip.spec-filter-chip` (`:484`) builds on it.

## 7. Shared Contracts

| Contract | Owner | Readers |
|---|---|---|
| Preview file name rule | `SpecificityPreviewImages` | `CrpParametersAction`, `SpecificityPreviewImagesTest`, `agent-context.md` |
| Posted field set (the CHG-SUPREDES-001 baseline) | The form | The save; T06 hash |
| `sectionAssignments['<key>']` hidden input | `onSpecificitySectionChange` logic, now called from Confirm | `CrpParametersAction` save (unchanged) |

## 8. Premise Ledger

Verified 20, `UNVERIFIED` 3 (High 0, Low 3) at specify. All three were settled during execution: P-14 refuted and the baseline re-taken, P-15 verified, P-16 settled (updated at validation, 2026-12-16).

Blast-radius triggers:
- `shared-state`: the dirty state and the section select are read by several handlers.
- `consumer`: removed selectors (`spec-filter-effect`, `data-effect`, `.spec-chips`), a removed exported Java
  surface (`SpecificityMetadata*`, `getSpecificityMetadata`, `getSpecificityPreviewKeys`), removed i18n keys, and a
  changed hook (`spec-section-select` behaviour).
- `live-path`: the save of a section change, from the user action to the hidden input.

| # | Claim | Class | Citation (as run) | Verified at | If false | Settled by |
|---|---|---|---|---|---|---|
| P-1 | The "Only enabled" switch lives inside the effect filter row, which carries the label "Filter by effect" | location | `marloParameters.ftl:150–156`; `global.properties:2548` `marloParameters.filter.label=Filter by effect` | `4bcdab7535` | §6.1 changes (the switch would be removed with the row) — High | — |
| P-2 | `.spec-chip` is the base of the filter chips, and `.spec-chips` is only the row-effect container | shared-state | `superadmin.css:484` `.crpParameters .spec-chip.spec-filter-chip`; `:691` `.spec-chip`; `:684` `.spec-chips`; FTL: `spec-chips` only at `:306` | `4bcdab7535` | Removing `.spec-chip` would unstyle the section chips — High | — |
| P-3 | Every reader of the removed effect and metadata surfaces is in this list: `SpecificityMetadataTest`, `SpecificityMetadataGateTest`, `SpecificityMigrationScanner`, `MarloParametersTemplateParseTest`, `global.properties`, `V2_6_0_20261215_1512__SeedParameterSections.sql` (a comment, applied, not edited), `marloParameters.ftl`, `superadmin.css`, `marloParameters.js`, `SpecificityMetadata.java`, `SpecificityMetadataLoader.java`, `CrpParametersAction.java`, and the docs: `agent-context.md`, the kaizen entry, and the SECT, SUPREDES and SIMP spec files and probes | consumer | `grep -rlE "spec-filter-effect\|data-effect\|specificity-metadata\|SpecificityMetadata\|spec-section-select\|marloParameters\.effect\|previewKeys\|getSpecificityPreviewKeys\|specificityPreviewKeys" marlo-web/src docs/specs reports AGENTS.md CLAUDE.md scripts .github \| grep -v /archive/` → 28 files (12 code, 16 docs) | `4bcdab7535` | A reader is left broken — High. Code readers go to T01–T03 `Consumers`. Doc readers in other specs are history and are not edited. `agent-context.md` goes to T05 |
| P-4 | Preview keys come from the JSON entries, not from category-2 rows | location | `CrpParametersAction.java:207–212` (`getSpecificityMetadata().previewKeys(this::previewImageExists)`) | `4bcdab7535` | T01 has no lookup to replace — Low | — |
| P-5 | The preview `<img>` sources are hard-coded `.png` | location | `marloParameters.ftl:322,326` | `4bcdab7535` | §5.2 view read not needed — Low | — |
| P-6 | The gate fails a missing section in `addInsertFailures` | location | `SpecificityMigrationScanner.java:935–937` ("sets no section — add section_id…") | `4bcdab7535` | §5.3 edits another site — High | — |
| P-7 | `effectsFailure` runs for every category-2 insert, whatever the section state | location | `SpecificityMigrationScanner.java:931` (unconditional, before the section branches) | `4bcdab7535` | §5.3 edits another site — Low | — |
| P-8 | The dirty state is marked by a `change` on `.spec-section-select` and by named-control events | shared-state | `marloParameters.js:59–61`; `markParametersDirty` at `:726` | `4bcdab7535` | Cancel would still mark dirty unless `:61` is removed — High | — |
| P-9 | The section change handler mirrors and writes the hidden input immediately on `change` | shared-state | `marloParameters.js:54` binding; `:556–580` body | `4bcdab7535` | Restore could not be clean — High | — |
| P-10 | A row with no section is grouped under *Other*, which is appended last | location | `CrpParametersAction.java:84` `OTHER_GROUP_CODE`; `:173–176`; `:383` | `4bcdab7535` | FN-006 needs grouping work — High | — |
| P-11 | The row search reads only `strong` and `small i` | shared-state | `marloParameters.js:153–154` (filter) and `:275` (count) | `4bcdab7535` | Putting the section name in those tags would change search results — Low | — |
| P-12 | The fragment format is `s:`, `e:`, `on:1`, `q:`, and the load path writes it back after restoring | location | `marloParameters.js:383` (format comment), `:392–399` (serialize), `:409–445` (parse), `:32–33` (restore then write) | `4bcdab7535` | FN-002's "rewritten without `e:`" needs a new write — Low | — |
| P-13 | The form binds parameters by position, and the save deletes active custom parameters that were not posted | other | `marloParameters.ftl:237` `customName = "${name}[${index}]"`; `CrpParametersAction.java:306–312` (per CHG-SUPREDES-001 P-13 and the requirements) | `4bcdab7535` | FN-008 could be relaxed — High | — |
| P-14 | `zz_specprev` still gives hash `12e6e2b231d0d6e1` on a fresh load at HEAD (the last live save in SUPREDES T03 was a no-change save) | data-env | Settled at pre-flight (2026-12-16): **refuted**. A fresh load gave `f39d3699b5c9db3b` with 1,707 controls, because a SUPREDES T03 section move changed the row order. The baseline was re-taken as provided. See execution.md Pre-flight | 4d983b0cb4 | If it differs, the baseline is re-taken at HEAD before any code change, and FN-008 compares against the new value — Low | Leader pre-flight before T01: fresh load at `4bcdab7535`, serialize, hash |
| P-15 | `ServletContext.getResourcePaths("/global/images/specificities/")` lists the images on cargo's Tomcat 9 with the exploded WAR | data-env | Settled live after the T01 build (2026-12-16): **verified**. `getResourcePaths` lists the folder, and the 4 keys show their previews in each block. See execution.md T01 | c33472fc44 | §5.2 falls back to `getResource` per candidate (3 extensions × 2 states per key) — Low | T01, first step: a live check that a preview shows for the 4 shipped keys |
| P-16 | Chrome on macOS fires `change` on a closed `<select>` for each arrow key, and Enter on a closed select reaches `keydown` | data-env | Settled live in T04 (2026-12-16, Chrome on macOS, real key events): ArrowDown fires `keydown` only, with no `change` (refuted, harmless); Enter fires `keydown` and `keypress`, and then the browser submits `crpParametersForm` through `save` (verified, with the addition recorded in §6.3). See execution.md T04 | fcf351f036 | No design change: `change` applies nothing, and focusout confirms if Enter never reaches the handler. Only AC-007's "confirm with Enter" path could need another key — Low | T04, live: arrow, Enter and Esc on the select in Chrome |
| P-17 | The test readers of the changed surfaces are `SpecificityMetadataTest`, `SpecificityMetadataGateTest`, `SpecificityMigrationScannerTest` (through the scanner), and `MarloParametersTemplateParseTest:172–173` (select) and `:224–228` (effect button) | consumer | `find marlo-web/src/test -name "Specificity*" -o -name "MarloParametersTemplateParseTest.java"` → the files listed; `grep -n "spec-section-select\|effect\|spec-filter" MarloParametersTemplateParseTest.java` → `:172–173`, `:224–245` | `4bcdab7535` | A suite breaks unseen — Low | — |
| P-18 | `agent-context.md` teaches the JSON step and the unpaired-image rule | consumer | `docs/specs/domain/parameters/agent-context.md:260,291–309` | `4bcdab7535` | T05 scope changes — Low | — |
| P-19 | The 8 shipped images are 4 off/on PNG pairs, each under 409,600 bytes (the largest is 108,736) | data-env | `ls -la marlo-web/src/main/webapp/global/images/specificities/` → 8 files, 59,996–108,736 bytes | `4bcdab7535` | The guard fails on day one — Low | — |
| P-20 | The removed i18n keys are `marloParameters.effect.{screen,validation,email,login,report}` and `marloParameters.filter.label`. `section.other`, `section.none`, `preview.*` and `appearsIn.*` stay | consumer | `global.properties:2539–2548,2565–2569` (`grep -n`) | `4bcdab7535` | An orphan key, or a missing key — Low | — |
| P-21 | Live path of a section change: the select `change` event, then `onSpecificitySectionChange` (`js:54`), then the hidden `sectionAssignments['<key>']` appended to the form (`js:572–579`), then the form POST to `marloParameters.do`, then the `CrpParametersAction` save of the section assignments (unchanged, CHG-SPECSECT-001 DD-5). After this spec, the first link is Confirm | live-path | `marloParameters.js:54,556–580`; `marloParameters.ftl` form; CHG-SPECSECT-001 save (live-tested in SUPREDES T03 AC-005) | `4bcdab7535` | The pencil writes to an input the save ignores — High | — |
| P-22 | The gate test reads the JSON only through `REAL_JSON`, `realMetadata`, `realDeclared` and `declaring`; its baselines do not depend on the JSON | location | `SpecificityMetadataGateTest.java:53,56,65,92–111,134–136,149–153` | `4bcdab7535` | The rename task grows — Low | — |
| P-23 | A MISSING finding carries a null section code, and `sectionCodeFailure` dereferences the code | location | `SpecificityMigrationScanner.java:90` (`Section.MISSING, null`); `:830` (`code.toLowerCase`) | `4bcdab7535` | §5.3 could keep a bare `else` — High | — |

## 9. Design Decisions

| DD | Decision | Why / rejected alternative | Req |
|---|---|---|---|
| DD-1 | Remove effects end to end: FTL, JS state and fragment, the `.spec-chips` CSS, 6 i18n keys, the JSON, `SpecificityMetadata`, the loader and the WARN | Owner decision 2026-12-16. Keeping the model "for later" would leave dead code (P-3). **Rejected:** hiding the effects with CSS | FN-001, FN-003 |
| DD-2 | Keep the switch on its own row, `spec-filter-toggles`, with no group label | P-1. One switch with its own label needs no group (NF-003). **Rejected:** moving it into the section chip row, which would change that row's labelled group | FN-001 |
| DD-3 | Previews come from one pure naming helper shared by the action and the guard, and the folder is listed once per action | One contract, so the guard and the page cannot disagree. **Rejected:** keeping the per-file `getResource` call, which needs 6 lookups per key; it remains the fallback if P-15 fails | FN-004, FN-005 |
| DD-4 | Two files for the same key and state are a guard failure and give no preview | Otherwise the page would pick one at random. The guard says which to delete | FN-004, FN-005 |
| DD-5 | Rename the gate test to `SpecificityMigrationGateTest`, and replace `SpecificityMetadataTest` with `SpecificityPreviewImagesTest` | AC-003 greps `SpecificityMetadata` across `marlo-web/src` (migrations excluded) and expects 1, the negative assertion in `MarloParametersTemplateParseTest` (AC-003 as amended at the T02 gate) | FN-003, FN-006 |
| DD-6 | Gate: drop MISSING and the effects; keep ID, MIG-002, MIG-003 and MIG-005 | Owner decision (OQ of the proposal). P-10: the *Other* group already exists | FN-006 |
| DD-7 | The pencil hides the existing nameless select. A section change is applied only on Confirm. The `change` bindings at `js:54` and `js:61` are removed, and Confirm calls the mirroring logic and `markParametersDirty` | P-8 and P-9: with the current bindings, Restore could not be clean. Keeping the same select keeps its id, its `data-key`, its options and the posted field set (FN-008). **Rejected:** applying on `change` and undoing on Esc (Option B in the proposal), because it would mark the form dirty and write an input for a change the user then cancels | FN-007, FN-008 |
| DD-8 | Leaving the editor confirms, and Cancel's mousedown keeps focus in the editor | OQ-2. Safari does not focus a button on click, so `relatedTarget` would be null and a Cancel click would read as a blur. `preventDefault` on mousedown covers that | FN-007 |
| DD-9 | The section text is a plain `span`, outside `strong` and `small i` | P-11: search results do not change | FN-007 |
| DD-10 | Rewrite `agent-context.md`'s JSON section: section optional (shown under *Other*), images by name with the guard rules, no JSON | NF-006, P-18. `AGENTS.md` stays a pending staging item | NF-006 |
| DD-11 | The image guard does not check that a key exists; a misspelled key's images are inert | Step 2.3 finding 2. A test cannot read a complete key list: older keys come from many historical migrations, and only the gated ones are parsed. **Rejected:** reading keys from the gated migrations, which would fail every image of an older key. Substitute: T06 checks live that every shipped image pair shows on its row | FN-005 |

**Step 2.3 challenge (reversions).** DD-1, DD-5 and DD-6 remove delivered behaviour: the effect filter and chips,
the JSON with its loader and WARN, and the gate's MISSING and MIG-004 checks. DD-7 removes the immediate `change`
binding. The question put to one Reviewer was: *what does removing this break?* The answer is recorded below.

Answer (akili-reviewer, read-only, 2026-12-16): **two breakages found, both now addressed.**

| # | Finding | Hits | Resolution |
|---|---|---|---|
| 1 | With the MISSING branch removed, the final `else` would send a MISSING finding (null code, `SpecificityMigrationScanner.java:90`) into `sectionCodeFailure`, which lowercases it (`:830`). The result is an NPE on every insert without a section | DD-6 | §5.3 now makes the code check an explicit `CODE` branch, and lists the gate-test cases to invert or delete |
| 2 | The JSON was the only key list available to the image test. `SpecificityMetadataTest` case E (`:105–106,163–167`) fails an image whose key has no entry. Without the JSON, a misspelled key passes | DD-1, DD-3 | Accepted loss, DD-11, with the T06 live check as substitute. Recorded in `requirements.md` Supersedes and Defect Classes |

Checked and harmless (from the same answer):
- Every JS reader of the effects is in §1 and §6.2. Clear all resets through `emptySpecificityState`. The hashchange handler shares the parse.
- No selector reads `spec-filter-effects`. `.spec-filter-label` is still used by the section row.
- No build config refers to `specificities/`.
- The `js:59` binding matches named inputs only, so after DD-7 the Confirm step is the only dirty trigger for a section.
- Confirm must call the mirroring logic with the select as `this` (`js:556`).

## 10. Budget

| Measure | Estimate |
|---|---|
| Tasks | 6 + Leader pre-flight. T01 previews by file name; T02 remove effects; T03 gate; T04 pencil; T05 `agent-context.md`; T06 live verification + HITL |
| LOC | ~1650 changed lines (raised from ~800 to ~1150 at the T03 gate, to ~1300 at the T05 tripwire and to ~1650 at the T06 tripwire, 2026-12-16, user-approved: T01–T05 ran 1182, mostly test rewrites and the full agent-context rewrite; T06 added ~440, the walkthrough and the evidence report) (added + removed, excluding deleted whole files). T01 ~170 (helper ~70, action ~30, FTL ~10, test ~60); T02 ~180 (FTL ~20, JS ~70, CSS ~15, i18n 6, Java tests ~70); T03 ~120; T04 ~230 (FTL ~30, JS ~110, CSS ~50, i18n 2, parse test ~40); T05 ~40; T06 probes ~60. Deleted whole files (JSON, 2 main classes, 1 test) are counted as one line each |
| Review rounds | 10: 2 for T04 (keyboard and focus paths), 2 for T06, 1 each for T01, T02, T03 and T05, plus 2 in reserve |

Depth check: Standard matches. Six tasks and about 800 lines at specify (about 1620 actual, budget raised to ~1650; see LOC above) are above Lite and below a Full split. There is no
schema change, no API change and no change to the save path.
