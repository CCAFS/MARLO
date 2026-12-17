# Simplify The Specificities Tab — Requirements

**Spec ID:** CHG-SPECSIMP-001
**Status:** Implemented (validated 2026-12-16)
**Owner:** IBD Team — Kenji Tanaka
**Reviewers:** IBD team lead, Tech lead
**Last Updated:** 2026-12-16
**Related PRD sections:** docs/prd.md §3 (Super Admin persona)
**Related UX/UI Design sections:** docs/ux-ui/design.md §8.5 (redesign components), §8.6 (namespaces), §10 (accessibility)
**Related TRD sections:** none — no schema, API or save-pipeline change
**Companion docs:** docs/specs/changes/specificity-sections/ (the tab, the gate), docs/specs/changes/superadmin-redesign-components/ (the redesign and the posted-field-set baseline), docs/specs/domain/parameters/agent-context.md

> **Answer first.** The Specificities tab loses its effects (filter, chips, JSON file, gate rule). Previews are
> found by file name. The section of a new specificity becomes optional. Each row shows its section as text with a
> pencil that opens the select. What a Save writes does not change: the same named controls are posted, in the
> same order.

## Document Control

| Field | Value |
|---|---|
| Spec ID | CHG-SPECSIMP-001 |
| Spec path | `changes/specificity-tab-simplify` |
| Type | Change |
| Deliverable | software |
| AI Agent | no |
| Depth | Standard |
| Approval Mode | gated |
| Branch | `feature/specificity-previews` (worktree `../MARLO-specificity-previews`) |
| Proposal | [`proposal.md`](proposal.md), approved by the owner 2026-12-16 (Option A; OQ-1 400 KB; OQ-2 Enter or blur confirms, Esc or Cancel restores; OQ-3 `e:` ignored silently) |
| Requirement source | Owner decisions in conversation, 2026-12-16. No Jira issue |
| Visual source | None — code-led on the §8.5 components already on the tab |
| Supersedes | CHG-SPECSECT-001 MIG-001 (in part), MIG-004, FN-012, FN-013 (effect part), FN-017 (effect part), OQ-2; archived CHG-SPECPREV-001 FN-004, FN-005, FN-006 (JSON part); archived CHG-SPECGATE-001 FN-001; the image test's "image for a key with no entry fails" case (`SpecificityMetadataTest` case E), dropped on purpose (design DD-11). Superseded specs are not edited |
| Verified at | `4bcdab7535` |

## Glossary

| Term | Meaning |
|---|---|
| Specificity | A `parameters` row with category 2, shown on the Specificities tab of *PTF Parameters* |
| Stored key | The `parameters.key` of a specificity, shared by its rows across Global Unit types |
| Effect | Today's label set (screen, validation, email, login, report) attached to a key in `specificity-metadata.json`. Removed by this spec |
| Preview | The off/on image pair shown in a row's preview panel |
| Section cell | The cell of a row that shows the row's section |
| Pencil control | The button in the section cell that turns the section text into the section select |
| Posted field set | The ordered `name`, type and value (or checked state) of every named, enabled control of the form (CHG-SUPREDES-001 glossary) |
| Gate | The migration test `SpecificityMetadataGateTest` with `SpecificityMigrationScanner`, run in the local suite |

## System Context & Scope

Today (all at `4bcdab7535`):

- Each specificity needs a JSON entry with its effects (`marlo-web/src/main/resources/specificities/specificity-metadata.json`,
  87 entries, `grep -c '{"effects"'` = 87). The tab shows an effect filter (`marloParameters.ftl:150–156`) and
  effect chips per row (`:241–247`, `:305–311`), and keeps the effects in the URL fragment as `e:`
  (`marloParameters.js:397–398,411–444`).
- A preview appears only for keys with a JSON entry (`SpecificityMetadata.java:143–151`), and only as `.png`
  (`marloParameters.ftl:322,326`).
- The gate fails a new specificity insert with no section (`SpecificityMigrationScanner` `:435–443`, `:935–940`)
  and requires its JSON entry (MIG-004, `:846–864`, called at `:931`).
- A row with no section is grouped under *Other* (`CrpParametersAction.java:84,173–176,383`).
- Each row shows an always-open section select (`marloParameters.ftl:288–303`) whose change writes a hidden
  `sectionAssignments['<key>']` input (`marloParameters.js:556–580`).
- The form binds parameters by list position (`crps[i].parameters[j]`, `marloParameters.ftl:194,221,237`); the
  save deletes active custom parameters that were not posted (`CrpParametersAction.java:306–312`).

**In scope:** the Specificities tab of *PTF Parameters*, the metadata JSON and its Java readers, the preview
lookup, the gate, their tests, the effect i18n keys, and `docs/specs/domain/parameters/agent-context.md`.

**Out of scope:** the Settings and Roles tabs, the *Specificity sections* screen, the section catalog and how
`sectionAssignments` is saved, the database schema, `AGENTS.md` (pending staging item), applied migrations, the
position-binding design itself, and the CHG-SUPREDES-001 follow-ups.

## Stakeholders / Personas

| Persona | Need |
|---|---|
| Super Admin | A shorter tab; change a row's section on purpose, not by accident |
| Developer adding a specificity | Only a migration row; section and images optional |
| Reviewer / QA | Same saves as before; a gate that still blocks a numeric section id |

## Functional Requirements

### FN-001 — No effects on the Specificities tab

The tab SHALL show no effect filter and no effect chips. The section chips, the search box, the "Only enabled"
switch, the summary, "Clear all", the empty state and "Expand all" / "Collapse all" SHALL keep working as today.

#### Scenario: Super Admin opens the tab

- GIVEN *PTF Parameters* with a Global Unit block open on the Specificities tab
- WHEN the tab renders
- THEN no effect filter button and no effect chip is present
- AND the "Only enabled" switch is present and filters rows as before
- AND the section chips keep their counts and their OR / AND rules with search and the switch
- BUT it must NOT remove or restyle the section chips, which share the chip styles with the old effect chips

### FN-002 — URL fragment without effects

The fragment SHALL keep the sections (`s:`), "Only enabled" (`on:1`) and the search text (`q:`), and SHALL NOT
write effects. A fragment
that still carries `e:` SHALL open without error, ignore that part, and apply the rest.

#### Scenario: Old link with effects

- GIVEN a link whose fragment carries `s:deliverables;e:screen;q:system`
- WHEN the page loads
- THEN the Deliverables section and the search "system" are applied
- AND the fragment rewritten by the page has no `e:` part
- AND IT MUST raise no console error

### FN-003 — No metadata file

The application SHALL NOT read any effect metadata. `specificity-metadata.json`, its loader and its model SHALL be
removed, with the effect i18n keys and the WARN for rows without metadata.

#### Scenario: A specificity with no metadata

- GIVEN a category-2 key that never had a JSON entry
- WHEN the tab renders
- THEN its row shows like any other row
- AND no log line is written about missing metadata

### FN-004 — Previews by file name

A category-2 key SHALL show a preview when both `<storedKey>-off.<ext>` and `<storedKey>-on.<ext>` exist under
`global/images/specificities/`, with `<ext>` one of `png`, `jpg`, `webp` (the two files MAY use different
extensions). The "Appears in" text SHALL stay optional: shown when its i18n key exists, absent otherwise.

#### Scenario: New preview without JSON

- GIVEN a category-2 key with `-off.webp` and `-on.jpg` images and no JSON entry
- WHEN the tab renders
- THEN the row offers the preview toggle and the panel shows both images
- BUT a key with only one of the two images must NOT offer a preview

### FN-005 — Image guard

A test SHALL fail when an image in `global/images/specificities/` is not named `<key>-off.<ext>` or
`<key>-on.<ext>` with an allowed extension, when an image has no partner of the other state, or when a file is
larger than 400 KB (409,600 bytes). Each failure SHALL name the file and say how to fix it.

#### Scenario: Unpaired image

- GIVEN `foo-off.png` with no `foo-on.*`
- WHEN the suite runs
- THEN the guard fails naming `foo-off.png`
- AND the 8 images shipped today pass

### FN-006 — Section optional in new-specificity migrations

A gated migration that inserts a specificity without a section SHALL pass the gate, and the specificity SHALL show
under *Other*. The gate SHALL still fail, naming key and file, when the section is set by id (MIG-001, narrowed),
when an `UPDATE` changes a section (MIG-002), or when the code is unknown or created later (MIG-003). The gate
SHALL NOT require any JSON entry (MIG-004 removed). MIG-005 (fail-closed reading, fix messages) SHALL keep holding.

#### Scenario: Insert without section

- GIVEN a new gated migration that inserts a category-2 row with no `section_id`
- WHEN the gate runs
- THEN it passes
- BUT the same row with `section_id = 3` must NOT pass

### FN-007 — Pencil control for the section

Each row's section cell SHALL show the section name as text and a pencil button with an accessible name. Activating
the pencil SHALL show the section select with focus on it. Enter or leaving the select SHALL confirm and show the
new name as text. Esc or a Cancel button SHALL restore the previous value and show the text again. A confirmed
change SHALL mark the save state dirty and SHALL be saved as today (the same section for every row of the key, in
every Global Unit block).

#### Scenario: Cancel

- GIVEN a row in Deliverables
- WHEN the Super Admin activates the pencil, picks Projects, and presses Esc
- THEN the cell shows "Deliverables" again and the select value is Deliverables
- AND the save state stays "No unsaved changes"
- AND no `sectionAssignments` input is added

#### Scenario: Confirm and save

- GIVEN a row in Home
- WHEN the Super Admin activates the pencil, picks System, and presses Enter
- THEN the cell shows "System", every row of the key shows "System", and the save state is "Unsaved changes"
- AND after Save and reload the key is grouped under System
- BUT the row must NOT move in the DOM before the save

### FN-008 — Posted field set unchanged

No change in this spec SHALL add, remove, rename or reorder a named control of the form. The posted field set on
a fresh load SHALL equal the baseline re-taken at pre-flight under P-14 (hash `f39d3699b5c9db3b`, 1,707 controls; the CHG-SUPREDES-001 value `12e6e2b231d0d6e1` was taken on an earlier DB state; amended at validation 2026-12-16, user-approved) on the same
data.

#### Scenario: Fresh load

- GIVEN `zz_specprev` in the state the baseline was taken from
- WHEN the posted field set is serialized
- THEN its hash is `f39d3699b5c9db3b` (the P-14 pre-flight baseline)
- AND IT MUST be taken from a fresh load, never after an earlier save on the same page

## Non-Functional Requirements

| ID | Requirement |
|---|---|
| NF-001 | New CSS selectors start with `.crpParameters`; 0 colour literals and 0 new `--*` declarations in added CSS |
| NF-002 | Every new user-facing string is i18n-keyed in `global.properties`; apostrophes doubled; the removed effect keys leave 0 references |
| NF-003 | The pencil and Cancel are keyboard reachable with the brand focus ring; no horizontal overflow at 1280 and 1024 |
| NF-004 | Cache-busting bumped on every changed CSS and JS reference in `marloParameters.ftl` |
| NF-005 | Compile, the full suite (`-am`), Checkstyle delta 0 and the FreeMarker parse test stay green |
| NF-006 | `docs/specs/domain/parameters/agent-context.md` describes the new rules: no JSON, optional section, previews by name |

## Acceptance Criteria

| AC | Covers | Check |
|---|---|---|
| AC-001 | FN-001 | Live: 0 effect buttons and 0 effect chips; switch, section chips, search, summary, clear all, empty state and expand / collapse all behave as before (new walkthrough) |
| AC-002 | FN-002 | Live: an `e:` link opens with the rest applied, no console error, fragment rewritten without `e:`; JS test or walkthrough step |
| AC-003 | FN-003 | Repo: the JSON, loader and model files are gone; `grep -rn "specificity-metadata\|SpecificityMetadata\|marloParameters.effect" marlo-web/src --exclude-dir=migrations` = 1, the negative assertion `no marloParameters.effect.` in `MarloParametersTemplateParseTest` (amended 2026-12-16 at the T02 gate, user-approved: the T02-mandated assertion carries the literal) (71 at `4bcdab7535`; the applied migration `V2_6_0_20261215_1512__SeedParameterSections.sql:2` keeps its comment, because applied migrations are never edited) |
| AC-004 | FN-004 | Test: the helper `SpecificityPreviewImages` pairs images by file name, with mixed extensions; category-2 scope comes from the template's `isSpecificity` guard (amended at validation 2026-12-16, user-approved: no action-level test was written); live: a preview shows for an existing key |
| AC-005 | FN-005 | Test: guard cases for bad name, bad extension, unpaired, oversize, each red; the real directory passes |
| AC-006 | FN-006 | Test: gate cases — no section passes; id fails; MIG-002, MIG-003, MIG-005 cases still red; no JSON case exists |
| AC-007 | FN-007 | Live: cancel (Esc and button) restores and stays clean; confirm with Enter and with blur marks dirty; save persists by section code; DB hash check |
| AC-008 | FN-008 | Live: posted field set hash `f39d3699b5c9db3b` (1,707 controls, the P-14 pre-flight baseline) on a fresh load with the same data |
| AC-009 | NF-001…NF-006 | Diff greps, i18n review, keyboard and overflow readings at 1280 and 1024, cache-bust script, build gates, doc review |

## Defect Classes And Their Gates

| Defect class | Gate | Automated? |
|---|---|---|
| A removed Java class still referenced | Clean compile | Yes |
| Template references a removed method (`specificityMetadata`) | FreeMarker parse test plus a live render | Parse yes; render live |
| Shared chip styles removed with the effect styles | Live check of the section chips | Live |
| "Only enabled" switch lost with the effect row | Parse test assertion plus live check | Partly |
| Preview keys still read the JSON, or a key with an image misses its preview | Helper test with mixed extensions, plus the T06 live check (amended at validation) | Yes |
| Guard accepts a bad image | Guard test cases, each red | Yes |
| Image named for a misspelled key (paired, valid name) | None automated: accepted risk (design DD-11). Substitute: T06 live check that every shipped pair shows on its row | No — HITL |
| Gate stops failing on a numeric id, or still fails on a missing section | Gate test cases | Yes |
| Pencil writes a section on cancel, or the state is wrong | Live run of each path | Live |
| A named control added, removed or moved (a save writes another parameter) | Posted-field-set hash on a fresh load | Scripted, live |
| Stale docs telling developers to edit the JSON | Review of `agent-context.md`; grep for the JSON name | Partly |
| Visual: pencil off-tokens or overflow | Diff greps; rects at 1280 and 1024; owner look at HITL | Grep yes; look human |

## Requirement ID Index

| ID | Title | AC |
|---|---|---|
| FN-001 | No effects on the tab | AC-001 |
| FN-002 | Fragment without effects | AC-002 |
| FN-003 | No metadata file | AC-003 |
| FN-004 | Previews by file name | AC-004 |
| FN-005 | Image guard | AC-005 |
| FN-006 | Section optional in migrations | AC-006 |
| FN-007 | Pencil control | AC-007 |
| FN-008 | Posted field set unchanged | AC-008 |
| NF-001…NF-006 | Non-functional | AC-009 |
