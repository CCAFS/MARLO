# Proposal — Simplify the Specificities tab

## 1. Document Control

| Field | Value |
|---|---|
| Spec ID | CHG-SPECSIMP-001 |
| Spec Path | `changes/specificity-tab-simplify` |
| Type | Change |
| Deliverable | software |
| Stack (detected) | Java 17 / Maven (`marlo-parent/pom.xml`) → no packaged stack skill applies. MARLO's Skill Map excludes the packaged frontend skills. This change is FreeMarker, jQuery, CSS, Java (action, utils, tests) and i18n. `stack-detection.md` not re-run this session; reading carried from CHG-SUPREDES-001 |
| Approval Mode | gated |
| Requirement source | Owner decisions in conversation, 2026-12-16, taken while CHG-SUPREDES-001 ran. No Jira issue ("sin jira") |
| Visual source | None. Code-led on the §8.5 components already on the screen ("sin mockup, directo con los componentes") |
| Branch | `feature/specificity-previews` (worktree `../MARLO-specificity-previews`). Same QA cycle as the four specs already on it. No push without approval |
| Depends on | `changes/specificity-sections` (done, `cc197acb36`), `changes/superadmin-redesign-components` (done, `847d04e06b` / `4bcdab7535`) |
| Reopens | OQ-2 of CHG-SPECSECT-001 ("Effects stay in code? — yes", `changes/specificity-sections/proposal.md:137`) |
| Verified at | `4bcdab7535` |
| Date | 2026-12-16 |
| Status | Approved by the owner 2026-12-16 ("apruebo con lo recomendado"): Option A; OQ-1 400 KB cap; OQ-2 Enter or blur confirms, Esc or Cancel restores; OQ-3 `e:` ignored silently |

## 2. Intent

The Specificities tab should be easy to maintain. Adding a specificity should need only a migration row. Effects are
dropped from the tab entirely. Previews come from image files named after the key. The section becomes optional.
Super Admins change a row's section through a small pencil control instead of an always-open select.

## 3. Problem / Current Behavior

| # | Today | Cost |
|---|---|---|
| P1 | Each specificity needs an entry in `marlo-web/src/main/resources/specificities/specificity-metadata.json`, which holds 87 entries with one `effects` field each (`grep -c '{"effects"'` = 87). `SpecificityMetadataLoader` reads it (`SpecificityMetadataLoader.java:40,52–88`) | A second file to keep in step with every migration |
| P2 | The tab shows an effect filter row (`marloParameters.ftl:150–156`) and effect chips on every row (`:241–247`, `:305–311`). The JS filters and serializes them in the URL fragment as `e:` (`marloParameters.js:47,144,157–164,397–398,411–444`). There are 5 i18n labels plus "Filter by effect" (`global.properties:2543–2548`) | Owner: the effects add noise and are not used to decide anything |
| P3 | The gate requires the JSON entry and allowed effects for each new key: MIG-004, `SpecificityMigrationScanner.effectsFailure` (`:846–864`), called unconditionally at `:931`. Requirement text: `changes/specificity-sections/requirements.md:149–150` | A migration author must also edit the JSON |
| P4 | Preview keys come only from JSON entries: `SpecificityMetadata.previewKeys` (`:143–151`), called by `CrpParametersAction.getSpecificityPreviewKeys` (`:207–212`). Only `<key>-off.png` / `<key>-on.png` are accepted (`marloParameters.ftl:322,326`; guard regex `^(.+)-(off\|on)\.png$`, `SpecificityMetadataTest.java:58`) | An image without a JSON entry fails the guard test (cases D and E); `.jpg` and `.webp` are refused |
| P5 | The gate fails a new specificity insert with no section: MIG-001 (`SpecificityMigrationScanner` `:435–443`, raised at `:935–940`; requirement `changes/specificity-sections/requirements.md:142–143`). The screen already groups rows with a NULL section under "Other" (`CrpParametersAction.java:84,173–176,383`) | A migration must pick a section even when none fits |
| P6 | Every row shows a section `<select class="spec-section-select">` (`marloParameters.ftl:288–303`). A change mirrors into a hidden `sectionAssignments['<key>']` input (`marloParameters.js:556–580`) | Visual noise on 87 rows; easy to change a section by accident |
| P7 | A WARN logs rows with no JSON metadata as "shown under Other" (`CrpParametersAction.java:239–240`, commit `1ac97f539d`) | Stale: grouping comes from the database now (`docs/specs/domain/parameters/agent-context.md:336`) |
| P8 | The form binds `crps[i].parameters[j].*` by position (`marloParameters.ftl:194,221,237`; `CrpParametersAction` `setCrps` `:353`, save loop `:299–340`, which deletes active custom parameters that were not posted, `:306–312`). Peer session's risk R11: a stale index on a second save could write another parameter | Any change that adds, removes or reorders rows in the DOM could write the wrong parameter |

## 4. Proposed Outcome

- The Specificities tab has **no effects**: no effect filter, no effect chips, no `e:` in the URL fragment. The
  section chips, the search box and the "Only enabled" switch stay and work as before.
- `specificity-metadata.json`, its loader and its model are **deleted**, along with the 6 effect i18n keys and the
  effects WARN.
- **Previews by convention.** A category-2 key has a preview when both `<key>-off` and `<key>-on` exist under
  `global/images/specificities/` as `.png`, `.jpg` or `.webp`. The `appearsIn` text stays optional. A guard test
  checks names, pairs, extensions and a size cap of about 400 KB. There is no capture script.
- **Section optional** in new-specificity migrations. MIG-001 no longer fails on a missing section, but still fails on
  a numeric id. MIG-002 and MIG-003 stay. MIG-004 is removed. A specificity with no section shows under "Other".
- **Pencil edit.** Each row shows its section as text with a pencil button. The button opens the existing select;
  Esc or Cancel restores the previous value. A change still goes through `sectionAssignments` and the save bar turns
  "Unsaved changes".
- **Position-bound form protected.** No row is added, removed or reordered, and no `crps[i].parameters[j]` name is
  touched. The posted field set (AC-004 hash method of CHG-SUPREDES-001) changes only by what is deliberately
  removed, and none of it is a named control.

## 5. Scope

| In | Files (indicative) |
|---|---|
| Remove effects | `marloParameters.ftl`, `marloParameters.js`, `superadmin.css` (effect-only rules), `global.properties`, `CrpParametersAction.java`, `utils/specificity/SpecificityMetadata*.java`, `specificity-metadata.json` |
| Previews by convention | `CrpParametersAction.getSpecificityPreviewKeys`, `marloParameters.ftl` preview panel, a replacement guard test for `SpecificityMetadataTest` |
| Gate | `SpecificityMigrationScanner.java`, `SpecificityMetadataGateTest.java`, `SpecificityMigrationScannerTest.java` (MIG-001 relaxed, MIG-004 removed) |
| Pencil edit | `marloParameters.ftl` (row section cell), `marloParameters.js`, `superadmin.css` (`.crpParameters` namespace), i18n for the pencil and cancel labels |
| Docs | `docs/specs/domain/parameters/agent-context.md` (JSON and effect steps, gate, images); the `V2_6_0_20261215_1512__SeedParameterSections.sql:2` comment is left as is (an applied migration is never edited) |
| Tests | `MarloParametersTemplateParseTest` (effect chip assertion `:221–228` replaced by pencil assertions), action tests for preview keys and Other |

## 6. Non-Goals

- No change to the Settings and Roles tabs, the *Specificity sections* screen, the section catalog, or how
  `sectionAssignments` is saved.
- No database schema change and no new migration: effects never lived in the database.
- No capture script and no new preview images.
- `AGENTS.md` (`:89–128`, no `section_id`, no JSON step) is not edited here. It is a constitutional file and is
  recorded as a pending staging item.
- No fix to the position binding itself; this spec only proves it is not made worse (R11 fix stays a follow-up).
- The CHG-SUPREDES-001 follow-ups (search and sort focus rings, value-column width, F-1) are not in this spec.

## 7. Affected Users, Systems, And Specs

| Who / what | Effect |
|---|---|
| Super Admins on *PTF Parameters* | A simpler tab; a section is changed through the pencil |
| Developers adding a specificity | One migration row; optional section; optional images and `appearsIn` text |
| CI / test suite | `SpecificityMetadataTest` replaced; gate tests updated |
| `changes/specificity-sections` | Its MIG-001 and MIG-004 and OQ-2 are superseded by this spec (recorded here, not edited there) |
| `changes/superadmin-redesign-components` | Its `requirements.md:126` ("must NOT change … the effect chips or the preview toggle") applied to that spec only; this spec changes the chips on purpose |
| Archived `specificity-previews` (FN-004 chips, FN-005 effect filter) and `specificity-metadata-gate` (FN-001 JSON) | Superseded; archives stay read-only |

## 8. Visual Reference

- Source: None.
- Location: —
- Notes: code-led on the §8.5 components already on the tab (ghost icon button for the pencil, the existing §8.5
  select). Owner decision 2026-12-16: no mockup.

## 9. Requirement Delta Preview

### ADDED Requirements

- Each row shows its section as text plus a pencil button with an accessible name. Activating the button shows the
  select. Esc or Cancel restores the previous value, and the row returns to text.
- Previews are found by file name: `<key>-off` and `<key>-on`, as `.png`, `.jpg` or `.webp`, for any category-2 key.
- A guard test checks each image: valid name, paired, allowed extension, within the size cap.

### MODIFIED Requirements

- MIG-001: a missing section no longer fails the gate; a numeric section id still fails it.
- Preview keys come from category-2 rows, not from JSON entries.
- The URL fragment keeps `s:` (sections), `on:1` ("Only enabled") and `q:` (search), and drops `e:`. An old link that carries `e:` still opens
  and ignores that part.

### REMOVED Requirements

- The effect filter, the effect chips, and the effect i18n keys (archived FN-004 and FN-005).
- The metadata JSON, its loader, and the gate's MIG-004 (archived FN-001 of CHG-SPECGATE-001; MIG-004 of
  CHG-SPECSECT-001).
- The WARN for rows without JSON metadata.

## 10. Approach Options

| Option | What | Pros | Cons |
|---|---|---|---|
| **A — One spec, four tasks (recommended)** | Remove effects (UI and code) · previews by convention · gate change · pencil edit, plus one live verification task | One QA cycle, as the owner asked; each task is small and reviewable | Around 600–800 LOC across Java, FTL, JS, tests |
| B — Two specs (removal first, pencil later) | Split the visual pencil from the deletions | Smaller reviews | Two QA cycles; the owner wants one branch and one cycle |
| C — Hide effects but keep the JSON | CSS or flag only | Tiny diff | Leaves the maintenance cost (P1, P3) that motivates the change |

## 11. Recommended Approach

Option A, as the smallest path that removes the maintenance cost. Suggested order: previews by convention first, so
`getSpecificityPreviewKeys` stops reading the JSON. Then remove effects and the JSON. Then the gate. Then the pencil
edit. Finish with a live T-final, which re-runs the posted-field-set check, the filter walkthrough without effects
and a save with a section change.

## 12. Risks, Dependencies, And Open Questions

| # | Item | Handling |
|---|---|---|
| R1 | Position-bound form (peer R11) | The pencil and the removals touch no named control and add or remove no row. A live check compares the posted field set with the CHG-SUPREDES-001 baseline `12e6e2b231d0d6e1`, which should stay the same: effect chips and filters are unnamed |
| R2 | Shared CSS: `.spec-chip` is also used by the section chips (`superadmin.css:484–515,691`) | Remove only the effect-only rules; the section chips get a live check |
| R3 | "Only enabled" switch sits inside the effect filter row (`marloParameters.ftl:155`) | Keep it in its own row |
| R4 | Old bookmarks with `e:` in the fragment | Parse and ignore it; covered by a test case |
| R5 | `t09-filter-walkthrough.js` (CHG-SPECSECT-001 probe) asserts the effect filters (A2, A3, B1) | A new walkthrough for this spec; the old probe stays as history |
| R6 | Preview size cap without a capture script | The guard test enforces the cap; the existing 8 PNGs are 60–109 KB |
| R7 | Tests outside CI (decision R1 of CHG-SPECGATE-001) | Same as today: the gate and guard run in the local suite |
| R8 | The pencil could hide that a row has a pending change | The row shows the new section text at once, and the save bar turns dirty |
| OQ-1 | Size cap value | Proposed: 400 KB per file |
| OQ-2 | Pencil scope | Proposed: also the Cancel button and Esc; Enter or blur confirms |
| OQ-3 | Effect fragment `e:` | Proposed: ignore silently, no notice |

Kaizen active lessons: none beyond those already applied in the predecessor specs.

## 13. Success Criteria

- 0 hits for `effect` in `marloParameters.ftl`, `marloParameters.js` and the action, except the removal notes.
  `specificity-metadata.json` and the loader are gone.
- A category-2 key with `-off.webp` and `-on.jpg` images shows a preview, and no JSON entry is needed.
- A gated migration inserting a specificity without `section_id` passes the gate, and the row shows under "Other".
  A numeric section id still fails.
- On each row, pencil → select → Esc restores the value and the save state stays clean. A real change turns the
  save state dirty and is saved by section code.
- The posted field set equals `12e6e2b231d0d6e1`. Compile, the full suite, Checkstyle delta 0, cache-bust and the
  FreeMarker parse test are all green.

## 14. Next Step

```text
/akili-specify changes/specificity-tab-simplify
```
