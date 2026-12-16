# Redesign Components On The Specificity Screens — Requirements

**Spec ID:** CHG-SUPREDES-001
**Status:** Implemented (validated 2026-12-16)
**Owner:** IBD Team — Kenji Tanaka
**Reviewers:** IBD team lead, Tech lead
**Last Updated:** 2026-12-16
**Related PRD sections:** docs/prd.md §3 (Super Admin persona)
**Related UX/UI Design sections:** docs/ux-ui/design.md §7.5 (7-07…7-10), §8.4 (hooks), §8.5 (redesign components), §8.6 (namespaces), §9.4 (viewports), §10 (accessibility)
**Related TRD sections:** none — no backend, data or API change
**Companion docs:** reports/ai-context/redesign-screen-pattern.md; docs/specs/changes/specificity-sections/ (the screens this spec restyles)

> **Answer first.** The *Specificity sections* screen and the *Specificities* tab of *PTF Parameters* take the
> shapes of the §8.5 redesign components: cards for the list and the groups, the button variants for add and
> order, and, on *Specificity sections* only, a sticky save bar that says whether there are unsaved changes.
> Nothing a Super Admin can do, nor what gets saved, changes.

## Document Control

| Field | Value |
|---|---|
| Spec Path | `changes/superadmin-redesign-components` |
| Type | Change |
| Deliverable | software |
| AI Agent | no |
| Depth | Standard (short): UI only, two screens, no data or Java |
| Approval Mode | gated |
| Branch | `feature/specificity-previews` (worktree `../MARLO-specificity-previews`), same QA cycle as CHG-SPECSECT-001 |
| Source | `proposal.md` (approved 2026-12-16, commit `60d057f8ea`): Option A; OQ-1 other superadmin screens stay legacy; OQ-2 texts as proposed; OQ-3 code-led, no mockup |
| Depends on | `changes/specificity-sections` (12/12 done, `cc197acb36`) |
| Amendment | **Pivot 2026-12-16 (owner):** at the T03 screen review the owner asked for the whole *PTF Parameters* screen in the new design, for consistency. UI-004 is replaced (Settings, Roles, the Global Unit blocks, the tabs and the value controls are restyled), UI-006 adds the sticky save bar with save state to *PTF Parameters* (the legacy floating Save is retired there), AC-004 changes from "markup identical" to "posted fields identical", AC-009 is added. Recorded in `execution.md` → *Pivot Record: T03* |
| Superseded later on this branch | Three clauses held when this spec closed and were replaced afterwards by CHG-SPECSIMP-001 (`changes/specificity-tab-simplify`, owner decisions 2026-12-16); the text below is kept as written. (1) UI-003 BUT "the effect chips": effects were removed from the Specificities tab (SPECSIMP FN-001). (2) UI-006 "dirty after … a section select": a section change now marks the form dirty only on the pencil's Confirm (SPECSIMP DD-7). (3) AC-004 baseline `12e6e2b231d0d6e1`: the branch baseline is `f39d3699b5c9db3b`, 1,707 controls, re-taken because a T03 section move changed the row order in the DB (SPECSIMP P-14). Recorded at validation (R1) |

## Glossary

| Term | Meaning here |
|---|---|
| Sections screen | `superadmin/specificitySections.do` |
| Specificities tab | the *Specificities* tab of each Global Unit block on `superadmin/marloParameters.do` (*PTF Parameters*) |
| Card | the §8.5 card anatomy: a bordered container with a head and a body (and a foot where stated) |
| Button variants | the §8.5 button family: primary (main action) and ghost (secondary action) |
| Save state | the text plus dot in the save bar: *No unsaved changes* (clean) or *Unsaved changes* (dirty) |
| Dirty | the form differs from what the page loaded with, as far as the user's actions can tell |
| Global Unit block | one `div.crpParameters` per Global Unit on *PTF Parameters*: a head (`div.blockTitle`) that expands and collapses a body (`div.blockContent`) holding the tabs |
| Posted field set | the ordered list of `name`, type and submitted value of every successful control of the *PTF Parameters* form; the server binds rows by their position (`crps[i].parameters[j]`), so order matters |

## System Context & Scope

Today both screens use only the shared `--marlo-*` tokens (12 distinct, 0 undefined, 0 colour literals:
`grep -o "var(--marlo-[a-z0-9-]*" global/css/superadmin/superadmin.css | sort -u`, each checked against
`marlo-redesign.css`, at `cc197acb36`). Their component shapes are legacy:
- **Save.** It is a `.button-save` inside `.buttons-content`, floated on scroll by `global.js:200-202`
  (`specificitySections.ftl:66-69`, `marloParameters.ftl:52`).
- **Buttons.** The add button is `button-blue` and the order buttons are `spsec-move`
  (`specificitySections.ftl:55,92-93`).
- **Groups and list.** The specificity groups are `section.spec-group` (`marloParameters.ftl:166-174`) and the
  sections list is a `ul.spsec-list` (`specificitySections.ftl:47`).

The reference shapes are `.prq-btn` (`marloInstitutions.css:30`), `.prq-card` (`marloInstitutions.css:163-197`) and
`.ptn-saveBar` (`projectPartners.css:818-860`, markup `projectPartners.ftl:164-180`).

**In scope:** the sections screen and the whole *PTF Parameters* screen: Global Unit blocks, tabs, the Settings,
Roles and Specificities tabs, the value controls and the save bar (owner amendment 2026-12-16).
**Out of scope:** every other superadmin screen (they stay legacy, OQ-1), toast/undo, autosave, any Java, data or
behaviour change, and the position-based binding of the *PTF Parameters* form (a pre-existing risk reported by
`changes/project-locations-specificity`, R11; this spec must not change field order and does not fix the binding).

## Stakeholders / Personas

| Persona | Interest |
|---|---|
| Super Admin (PRD §3) | The only user of both screens; wants them consistent with the redesigned MARLO screens |
| IBD team | Keeps the redesign rules (§7.5) and the page hooks (§8.4) intact |

## Functional Requirements

### UI-001 — Sections screen uses the card and the button variants

The sections screen SHALL present the list of sections inside a card whose head holds the screen's title and help
text and whose body holds the rows. The add control SHALL be a primary button; the move up / move down controls
SHALL be ghost buttons. The code, name and description fields SHALL follow the §8.5 Field component (owner
amendment 2026-12-16).

#### Scenario: Super Admin opens the sections screen

- GIVEN a Super Admin on the sections screen
- WHEN the page renders
- THEN the list is inside a card with head and body
- AND *Add section* renders as a primary button, the order controls as ghost buttons
- AND the code, name and description fields render as §8.5 fields: field height, `--marlo-radius-md`, strong border,
  surface background, brand border on focus; the stored code stays readonly on `--marlo-surface-alt`, and a field the
  server marks in error shows the danger border
- BUT it must NOT change any control's `aria-label`, its keyboard order, the disabled state of the first row's *up*
  and the last row's *down*, or the focus kept on the row after a move
- AND IT MUST keep every class and id the page script finds controls by (`spsec-row`, `spsec-up`, `spsec-down`,
  `spsec-switch`, `spsec-add`, `#specificitySection-template`, the `sections[i].*` names) and the `customForm` field
  markup (`name`, `label[for]`, the `fielderror` output) unchanged

### UI-002 — Sticky save bar with save state on the sections screen

The sections screen SHALL show a save bar pinned to the bottom of the viewport while the form is in view, holding the
save state and the Save button. The state SHALL read *No unsaved changes* on load and *Unsaved changes* after any
edit: typing in a name or description, a reorder, an active toggle, or an added row.

#### Scenario: Edit then save

- GIVEN the sections screen just loaded
- THEN the save state reads *No unsaved changes*
- WHEN the Super Admin renames a section, or moves one, or toggles one, or adds one
- THEN the state reads *Unsaved changes*, and the change is announced to assistive technology
- WHEN the Super Admin clicks Save and the page reloads
- THEN the state reads *No unsaved changes* again
- BUT it must NOT float a second save control (`global.js` `positionFixedBot`) on scroll
- AND IT MUST keep the Save control a button with `name="save"` inside the main form, which stays the first `<form>`
  on the page, so the save posts exactly as today

### UI-003 — Specificity groups render as cards

On the Specificities tab, each specificity group SHALL render as a card: the head holds the expand/collapse toggle,
the section name and the count; the body holds the rows.

#### Scenario: Super Admin opens the Specificities tab

- GIVEN any Global Unit block on *PTF Parameters*
- WHEN the Specificities tab is shown
- THEN every group is a card with head and body, in the same order and with the same counts as before
- BUT it must NOT change the filter bar, the row content, the section select, the effect chips or the preview toggle
- AND IT MUST keep every hook `marloParameters.js` and the filter walkthrough use (`spec-group`, `spec-group-toggle`,
  `spec-group-body`, `spec-group-count`, `data-section`, `data-total`, `aria-expanded` / `aria-controls`)

### UI-004 — The rest of *PTF Parameters* uses the redesign components (owner amendment 2026-12-16)

*Superseded text:* "The Settings and Roles tabs and the page-level Save bar of *PTF Parameters* SHALL render exactly
as at `cc197acb36`." Replaced by the owner at the T03 screen review, for consistency across the screen.

Each Global Unit block SHALL render as a card whose head expands and collapses its body. The tabs SHALL use the
redesign tokens. The Settings and Roles tables SHALL sit in the card body as rows on tokens. The value controls on
every tab (text inputs and role selects through `customForm`, and the Yes/No radios) SHALL follow the §8.5 Field and
radio look.

#### Scenario: Super Admin opens *PTF Parameters*

- GIVEN a Super Admin on *PTF Parameters*
- WHEN the page renders and a Global Unit block is expanded
- THEN the block is a card with head and body, and its head is reachable by keyboard, operable with Enter and Space,
  and exposes its state with `aria-expanded`
- AND the tabs, the Settings and Roles rows, the value inputs, the role selects and the Yes/No radios render on the
  redesign tokens, with a 2px `:focus-visible` ring and the danger border on a field the server marks in error
- BUT it must NOT change the posted field set: every control keeps its `name`, its type, its value and its position
  in the form, because the server binds rows by position
- AND IT MUST keep every hook the page script and DataTables use (`crpParameters`, `blockTitle`, `blockContent`,
  `opened` / `closed`, `parametersTable`, `parameter-search`, the `table-*` and `type-*` ids, `parameterValue`,
  `radioFlat`, the `yes-*` / `no-*` ids and every `spec-*` hook of UI-003)

### UI-005 — Behaviour and persistence unchanged

Every save on both screens SHALL persist exactly what it persisted at `cc197acb36`: catalog create, rename,
reorder, deactivate and their history rows; parameter values; per-key section reassignment. Every refusal and every
permission denial SHALL stay the same.

#### Scenario: Same save, same result

- GIVEN the same edits made before and after this change
- WHEN saved
- THEN `parameter_sections`, `parameters.section_id`, `custom_parameters` and `parameter_section_history` end in the
  same state
- BUT it must NOT add, rename or drop any posted field name

### UI-006 — Sticky save bar with save state on *PTF Parameters* (owner amendment 2026-12-16)

*PTF Parameters* SHALL show the same save bar as the sections screen (UI-002), pinned to the bottom of the viewport
while the form is in view. The state SHALL read *No unsaved changes* on load and *Unsaved changes* after a change to a
value control or a section select.

#### Scenario: Change a value then save

- GIVEN *PTF Parameters* just loaded
- THEN the save state reads *No unsaved changes*
- WHEN the Super Admin changes a Yes/No radio, a text value, a role select or a specificity's section
- THEN the state reads *Unsaved changes*, and the change is announced to assistive technology
- BUT it must NOT turn dirty on the search box, the filter chips and switch, expand / collapse, a tab change or a
  table sort
- WHEN the Super Admin clicks Save and the page reloads
- THEN the state reads *No unsaved changes* again
- BUT it must NOT float a second save control (`global.js` `positionFixedBot`) on scroll
- AND IT MUST keep the Save control a button with `name="save"` and class `button-save` inside the main form, so the
  save posts exactly as today

## Non-Functional Requirements

| ID | Requirement |
|---|---|
| NF-001 | Redesign rules: every new selector is scoped under `.specificitySections` or `.crpParameters` (7-08); the sections-screen save bar, which sits outside the `.specificitySections` box as a direct child of the form, is scoped under the form class `.specificitySectionsForm`, and the *PTF Parameters* save bar likewise under the form class `.crpParametersForm` (owner amendments 2026-12-16); values come only from `var(--marlo-*)` tokens: 0 colour literals, 0 new palette variables (7-07, 7-10); `global.css` collisions are reset at class weight (7-09) |
| NF-002 | Accessibility (§10): keyboard reaches every control in visual order; 2 px `:focus-visible` ring on every new or restyled control; the save state is text plus dot, never colour alone (10-02); the state change is announced (polite live region); `prefers-reduced-motion` honoured by any transition |
| NF-003 | Layout: no horizontal overflow on either screen at the §9.4 desktop viewport (1280×800) and at 1024 wide; the sticky bar does not cover the last row when scrolled to the end |
| NF-004 | i18n: the save-state texts of each screen are i18n keys in `global.properties`, apostrophes doubled (1-08) |
| NF-005 | Delivery: cache-bust parameters bumped on every FTL that renders the changed rules — the FTLs whose markup carries `.specificitySections`, `.specificitySectionsForm` or `.crpParameters` — and on every FTL that references a changed JS file (1-08, `marlo-verify` Gate 3). Other FTLs that load `superadmin.css` match none of the changed rules and keep their parameter (owner amendment 2026-12-16, T03 finding F-2) |

## Acceptance Criteria

| AC | Covers | Check |
|---|---|---|
| AC-001 | UI-001 | Sections screen renders the card, the button variants and the §8.5 fields; hooks, labels, disabled ends and kept focus unchanged |
| AC-002 | UI-002 | Save state clean on load, dirty after each of the 4 edit kinds, clean after save + reload; one save control only while scrolling; save posts as before |
| AC-003 | UI-003 | Every group is a card; order, counts, filter walkthrough (`t09-filter-walkthrough.js`) all pass as before |
| AC-004 | UI-004 | *PTF Parameters*: the posted field set (ordered `name`, type, value) equals the one at `cc197acb36` for every Global Unit block — baseline hash `12e6e2b231d0d6e1`, 1,707 controls, taken live at `2b243e3151` + T01b, whose `marloParameters.ftl` differs from `cc197acb36` only in a CSS cache-bust param; Global Unit cards, keyboard-operable heads, tabs, Settings and Roles rows and value controls render on tokens; one parameters save persists as before (owner amendment 2026-12-16; was "rendered markup identical") |
| AC-005 | UI-005 | One catalog save and one parameters save with reassignment persist as before; DB state matches expectations; a refusal still persists nothing |
| AC-006 | NF-001 | 0 colour literals and 0 new `--*` palette variables in the diff; every new selector starts with a namespace |
| AC-007 | NF-002, NF-003 | Keyboard path and focus ring on both screens (on *PTF Parameters*: the Global Unit head, the tabs and every value control); rects at 1280 and 1024 show no overflow; bar does not cover the last row |
| AC-009 | UI-006 | *PTF Parameters* save state clean on load, dirty after a radio, a text value, a role select and a section change, clean on search, chips, expand/collapse, tab change and sort; clean after save + reload; one save control only while scrolling; save posts as before |
| AC-008 | NF-004, NF-005 | i18n lines reviewed; `cache-bust-check.sh` ok for every FTL in NF-005's scope (`STALE` lines for FTLs outside it are listed, not failed) |

## Defect Classes And Their Gates

| Defect class | Gate | Automated? |
|---|---|---|
| Template does not parse / unescaped name | Template parse and escape tests of both FTLs (existing, updated) | Yes |
| A page-script hook lost (a move, toggle or add stops working; a filter breaks) | Hook-presence assertions in the parse tests **plus** a live run of each action and of `t09-filter-walkthrough.js`. Presence alone proves nothing about behaviour | Partly; behaviour live |
| Visual: shape not like §8.5, colour literal, own palette | Diff grep for literals and `--` declarations; screenshots inspected by the Reviewer (KZ-changes--partner-request-approval-per-unit-2) and the owner at the HITL pause | Grep yes; look by human/T6 |
| Layout: overflow, bar covering content, double floating save | Rendered rect measurements at 1280 and 1024, scrolled to the end | Live, scripted |
| Save state wrong (stays clean after an edit, dirty after reload, dirty on a filter action) | Live run of each edit kind and each non-edit action on both screens, and a reload | Live, scripted |
| Posted field set changed on *PTF Parameters* (a `name`, value or position moved: a save would write another parameter) | Ordered serialization of the form's successful controls compared with `cc197acb36`, per Global Unit block, plus one live parameters save checked in the DB | Scripted |
| Persistence changed | DB state after one save on each screen against the expected state | Scripted |
| Stale cache | `marlo-verify` Gate 3 | Yes |

No class is left unmeasured. The visual likeness to §8.5 has no automated check; its substitute is the Reviewer's
screenshot inspection plus the owner's HITL look.

## Requirement ID Index

| ID | Title | AC |
|---|---|---|
| UI-001 | Sections screen card, button variants and fields | AC-001 |
| UI-002 | Sticky save bar with save state | AC-002 |
| UI-003 | Specificity groups as cards | AC-003 |
| UI-004 | Rest of *PTF Parameters* in the redesign components (amended 2026-12-16) | AC-004 |
| UI-005 | Behaviour and persistence unchanged | AC-005 |
| UI-006 | Sticky save bar with save state on *PTF Parameters* | AC-009 |
| NF-001 | Redesign rules | AC-006 |
| NF-002 | Accessibility | AC-007 |
| NF-003 | Layout | AC-007 |
| NF-004 | i18n | AC-008 |
| NF-005 | Delivery | AC-008 |
