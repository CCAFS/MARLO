# Redesign Components On The Specificity Screens — Requirements

**Spec ID:** CHG-SUPREDES-001
**Status:** Draft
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

## Glossary

| Term | Meaning here |
|---|---|
| Sections screen | `superadmin/specificitySections.do` |
| Specificities tab | the *Specificities* tab of each Global Unit block on `superadmin/marloParameters.do` (*PTF Parameters*) |
| Card | the §8.5 card anatomy: a bordered container with a head and a body (and a foot where stated) |
| Button variants | the §8.5 button family: primary (main action) and ghost (secondary action) |
| Save state | the text plus dot in the save bar: *No unsaved changes* (clean) or *Unsaved changes* (dirty) |
| Dirty | the sections form differs from what the page loaded with, as far as the user's actions can tell |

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

**In scope:** the two screens above. **Out of scope:** the Settings and Roles tabs, the *PTF Parameters* save bar,
every other superadmin screen (they stay legacy, OQ-1), toast/undo, autosave, any Java, data or behaviour change.

## Stakeholders / Personas

| Persona | Interest |
|---|---|
| Super Admin (PRD §3) | The only user of both screens; wants them consistent with the redesigned MARLO screens |
| IBD team | Keeps the redesign rules (§7.5) and the page hooks (§8.4) intact |

## Functional Requirements

### UI-001 — Sections screen uses the card and the button variants

The sections screen SHALL present the list of sections inside a card whose head holds the screen's title and help
text and whose body holds the rows. The add control SHALL be a primary button; the move up / move down controls
SHALL be ghost buttons.

#### Scenario: Super Admin opens the sections screen

- GIVEN a Super Admin on the sections screen
- WHEN the page renders
- THEN the list is inside a card with head and body
- AND *Add section* renders as a primary button, the order controls as ghost buttons
- BUT it must NOT change any control's `aria-label`, its keyboard order, the disabled state of the first row's *up*
  and the last row's *down*, or the focus kept on the row after a move
- AND IT MUST keep every class and id the page script finds controls by (`spsec-row`, `spsec-up`, `spsec-down`,
  `spsec-switch`, `spsec-add`, `#specificitySection-template`, the `sections[i].*` names)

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

### UI-004 — Everything else on *PTF Parameters* is unchanged

The Settings and Roles tabs and the page-level Save bar of *PTF Parameters* SHALL render exactly as at `cc197acb36`.

#### Scenario: Other tabs

- GIVEN *PTF Parameters* after this change
- WHEN the Settings or Roles tab, or the Save bar, is compared with `cc197acb36`
- THEN the rendered markup of those parts is identical
- BUT it must NOT apply any new rule outside the Specificities branch of the template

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

## Non-Functional Requirements

| ID | Requirement |
|---|---|
| NF-001 | Redesign rules: every new selector is scoped under `.specificitySections` or `.crpParameters` (7-08); the sections-screen save bar, which sits outside the `.specificitySections` box as a direct child of the form, is scoped under the form class `.specificitySectionsForm` (owner amendment 2026-12-16); values come only from `var(--marlo-*)` tokens: 0 colour literals, 0 new palette variables (7-07, 7-10); `global.css` collisions are reset at class weight (7-09) |
| NF-002 | Accessibility (§10): keyboard reaches every control in visual order; 2 px `:focus-visible` ring on every new or restyled control; the save state is text plus dot, never colour alone (10-02); the state change is announced (polite live region); `prefers-reduced-motion` honoured by any transition |
| NF-003 | Layout: no horizontal overflow on either screen at the §9.4 desktop viewport (1280×800) and at 1024 wide; the sticky bar does not cover the last row when scrolled to the end |
| NF-004 | i18n: the two save-state texts are i18n keys in `global.properties`, apostrophes doubled (1-08) |
| NF-005 | Delivery: cache-bust parameters bumped on every FTL that references a changed CSS/JS file (1-08, `marlo-verify` Gate 3) |

## Acceptance Criteria

| AC | Covers | Check |
|---|---|---|
| AC-001 | UI-001 | Sections screen renders the card and the button variants; hooks, labels, disabled ends and kept focus unchanged |
| AC-002 | UI-002 | Save state clean on load, dirty after each of the 4 edit kinds, clean after save + reload; one save control only while scrolling; save posts as before |
| AC-003 | UI-003 | Every group is a card; order, counts, filter walkthrough (`t09-filter-walkthrough.js`) all pass as before |
| AC-004 | UI-004 | Settings, Roles and the page Save bar: rendered markup identical to `cc197acb36` |
| AC-005 | UI-005 | One catalog save and one parameters save with reassignment persist as before; DB state matches expectations; a refusal still persists nothing |
| AC-006 | NF-001 | 0 colour literals and 0 new `--*` palette variables in the diff; every new selector starts with a namespace |
| AC-007 | NF-002, NF-003 | Keyboard path and focus ring on both screens; rects at 1280 and 1024 show no overflow; bar does not cover the last row |
| AC-008 | NF-004, NF-005 | i18n lines reviewed; `cache-bust-check.sh` ok |

## Defect Classes And Their Gates

| Defect class | Gate | Automated? |
|---|---|---|
| Template does not parse / unescaped name | Template parse and escape tests of both FTLs (existing, updated) | Yes |
| A page-script hook lost (a move, toggle or add stops working; a filter breaks) | Hook-presence assertions in the parse tests **plus** a live run of each action and of `t09-filter-walkthrough.js`. Presence alone proves nothing about behaviour | Partly; behaviour live |
| Visual: shape not like §8.5, colour literal, own palette | Diff grep for literals and `--` declarations; screenshots inspected by the Reviewer (KZ-changes--partner-request-approval-per-unit-2) and the owner at the HITL pause | Grep yes; look by human/T6 |
| Layout: overflow, bar covering content, double floating save | Rendered rect measurements at 1280 and 1024, scrolled to the end | Live, scripted |
| Save state wrong (stays clean after an edit, dirty after reload) | Live run of the 4 edit kinds and a reload | Live, scripted |
| Settings/Roles or the page Save bar changed | Rendered-markup diff of those parts against `cc197acb36` | Scripted |
| Persistence changed | DB state after one save on each screen against the expected state | Scripted |
| Stale cache | `marlo-verify` Gate 3 | Yes |

No class is left unmeasured. The visual likeness to §8.5 has no automated check; its substitute is the Reviewer's
screenshot inspection plus the owner's HITL look.

## Requirement ID Index

| ID | Title | AC |
|---|---|---|
| UI-001 | Sections screen card and button variants | AC-001 |
| UI-002 | Sticky save bar with save state | AC-002 |
| UI-003 | Specificity groups as cards | AC-003 |
| UI-004 | Rest of *PTF Parameters* unchanged | AC-004 |
| UI-005 | Behaviour and persistence unchanged | AC-005 |
| NF-001 | Redesign rules | AC-006 |
| NF-002 | Accessibility | AC-007 |
| NF-003 | Layout | AC-007 |
| NF-004 | i18n | AC-008 |
| NF-005 | Delivery | AC-008 |
