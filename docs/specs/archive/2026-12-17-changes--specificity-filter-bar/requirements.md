# Specificity Filter Bar — Requirements

**Spec ID:** CHG-SPECFILT-001
**Status:** Approved (2026-12-17)
**Owner:** IBD Team
**Last Updated:** 2026-12-17
**Related specs:** archived `changes/specificity-sections` (CHG-SPECSECT-001, the filter bar FN-011..FN-017, UI-002),
`changes/specificity-tab-simplify` (CHG-SPECSIMP-001, the posted field set) and
`changes/specificity-preview-viewer` (CHG-SPECVIEW-001)
**Companion docs:** docs/specs/domain/parameters/agent-context.md
**Visual reference:** `mockup/filter-bar-mockup.html` (owner-approved 2026-12-17), `mockup/filter-bar-current.png`

> **Answer first.** The filter bar of the Specificities tab becomes a compact two-row panel: bigger section chips that
> show a ✓ when pressed, a result count that is always visible, and a bar whose height does not change when a filter is
> applied at the desktop width (FN-005). What the filters do, and what the page saves, stay the same.

## Document Control

| Field | Value |
|---|---|
| Type | Change |
| Deliverable | software |
| AI Agent | no |
| Depth | Lite |
| Approval Mode | gated |
| Origin | Owner review of the running branch, 2026-12-17: the mockup in `mockup/` was approved in chat ("sí, impleméntalo como spec Lite en esta rama") |
| Branch | `feature/specificity-previews` (same QA cycle as the five archived specs on the branch) |

## Executive Summary

Measured on the running branch at 1061 px (AICCRA block, `3f66a59bda`):

- the section chips are 22 px high with 12 px text (`superadmin.css`, `.spec-chip` padding `1px 9px`, `font-size: 12px`);
- the label "Filter by section" sits in line with the chips, so the second row of chips starts under the label;
- a pressed chip differs from the others only by its fill, although several chips can be pressed at once;
- a chip whose count is 0 can still be pressed and leaves an empty list;
- the bar is sticky and is ~130 px high with no filter and 170 px with one, because the summary row
  ("Active filters: … (17 of 84)" + Clear all) appears only when a filter is active (`marloParameters.js`,
  `writeSpecificitySummary`).

## Glossary

| Term | Meaning |
|---|---|
| Filter bar | The sticky block above the section groups of the Specificities tab: search, switch, section chips, count |
| Section chip | A toggle button for one section, with the number of rows it would show; "All sections" is the reset chip |
| Filter active | The search has text, or at least one section chip is pressed, or *Only enabled* is on |

## System Context & Scope

- **In scope:** the filter bar of the Specificities tab in `superadmin/marloParameters.ftl`, its script and styles.
- **Out of scope:** what each filter matches, the URL fragment (`#sf-…`), Expand/Collapse behaviour, the section groups
  and rows below the bar, the Settings and Roles tabs (plain search only), any save path.

## Stakeholders / Personas

Super admin (PRD §3): scans 84 specificities by section and needs to see at a glance what is filtered.

## Functional Requirements

### FN-001 — Two-row bar

The system SHALL lay the filter bar out in two rows: row 1 holds the search, the *Only enabled* switch and, aligned to
the end, the result count, Clear all (FN-004) and Expand all / Collapse all; row 2 holds a "Section" label in its own
column and the section chips beside it.

#### Scenario: Chips wrap under the chips

- GIVEN the bar is 1061 px wide and the chips need two lines
- WHEN the tab is shown
- THEN every chip of the second line starts at the same left edge as the first chip, not under the label
- AND the end group of row 1 (count, Clear all, Expand/Collapse) wraps as one unit on a narrow bar (640 px)
- BUT Expand all / Collapse all must NOT look like filter chips (no pill border)

### FN-002 — Section chip

The system SHALL render each section chip at least 24 px high, with the count in a separate badge, and show a check
mark inside every pressed chip in addition to the fill. "All sections" is visually separated from the section chips.

#### Scenario: Two sections pressed

- GIVEN no filter is active
- WHEN the user presses Projects and then Innovations
- THEN both chips show the check mark and the pressed fill, and "All sections" shows neither
- AND IT MUST keep `aria-pressed` on every chip as the state screen readers read

### FN-003 — Chips with no rows

The system SHALL make a section chip whose count is 0 look unavailable and ignore its activation, unless it is pressed.

#### Scenario: Count drops to 0 while pressed

- GIVEN *Only enabled* is on and the Feedback chip reads 0
- WHEN the user activates Feedback
- THEN nothing changes and the chip is marked `aria-disabled="true"`
- AND IT MUST stay focusable by keyboard
- BUT a chip that is already pressed must NOT be disabled when its count reaches 0: the user can always unpress it
- AND "All sections" is never disabled

### FN-004 — Count always visible, filters announced

The system SHALL always show "Showing X of N" in row 1 and show Clear all only while a filter is active. The visible
text list of active filters ("Active filters: …") is removed; the chips, the switch and the search box already show it.

#### Scenario: Filter, then Clear all

- GIVEN no filter is active and the bar reads "Showing 84 of 84"
- WHEN the user presses Projects and Innovations and turns on *Only enabled*
- THEN the bar reads "Showing 17 of 84" and Clear all appears
- AND a screen reader hears the active filters and the count, as today (UI-002 of CHG-SPECSECT-001)
- WHEN the user activates Clear all
- THEN every filter is reset, Clear all disappears and keyboard focus goes to the search box
- BUT the count must NOT be announced twice for one change

### FN-005 — Height does not change at the desktop width

The system SHALL keep the filter bar the same height whether a filter is active or not, at the desktop width the
page is used at (bar width 1061 px, AC-005).

- AND at narrower widths the bar MAY grow by one chip line or one row-1 line while a filter is active (a pressed
  chip's check mark widens it; Clear all can push the end group to its own line). Amended 2026-12-17 by the owner
  after T02 measured +34 px at 640 px and +35.5 px at 806.75 px; reserving those widths was rejected (option B).

### FN-006 — Posted field set unchanged

The system SHALL post exactly the same fields as before the change, measured with the CHG-SPECSIMP-001 serializer on a
fresh load with the same data.

- BUT the bar must NOT add a named, enabled control to the form, and must NOT re-index `crps[i].parameters[j]`.

## Non-Functional Requirements

| ID | Requirement |
|---|---|
| NF-001 | New and changed CSS is scoped under `.crpParameters`; 0 colour literals; `--marlo-*` tokens only |
| NF-002 | Every new user-facing string is i18n-keyed in `global.properties` (apostrophes doubled) |
| NF-003 | Focus ring of the brand on chips, switch and link buttons; the check mark is decorative (`aria-hidden`) |
| NF-004 | Cache-busting bumped on every changed CSS and JS reference in `marloParameters.ftl` |
| NF-005 | Compile, the full suite (`-am`), Checkstyle delta 0 and the FreeMarker parse test stay green |
| NF-006 | The filtering, the URL fragment and Expand/Collapse behave as before (regression) |

## Defect Classes and Gates

| Defect class | Gate |
|---|---|
| Template does not parse, a class or key the script reads is gone | `MarloParametersTemplateParseTest` (updated assertions) |
| Chip size, wrap alignment, bar height | Rendered measurement in Chrome at 1061 px and 640 px: chip height, left edge of each chip line, bar height with and without a filter |
| Zero-count chip still selectable, pressed chip locked | Live check in Chrome (no JS unit harness for this screen) |
| Screen-reader text lost or doubled | Live read of the live region's text after each change; no screen reader run (accepted, as in CHG-SPECSECT-001) |
| Save corrupted (R11 positional binding) | Live FN-006 hash on a fresh load, before and after |
| Visual quality against the mockup | Owner check at the HITL pause |

## Acceptance Criteria

| AC | Covers | Check |
|---|---|---|
| AC-001 | FN-001 | Live at 1061 px and 640 px: chip lines share one left edge; the row-1 end group wraps as a unit; Expand/Collapse have no pill border |
| AC-002 | FN-002 | Live: chip height ≥ 24 px; pressing two chips shows two check marks; `aria-pressed` matches |
| AC-003 | FN-003 | Live: with *Only enabled* on, a 0 chip ignores click and Enter, is focusable, has `aria-disabled="true"`; a pressed chip at 0 can be unpressed |
| AC-004 | FN-004 | Live: count text before and after filtering; Clear all only while filtered; live-region text holds the filters and the count once; focus on the search after Clear all |
| AC-005 | FN-005 | Live: bar height with and without a filter at 1061 px, equal within 1 px |
| AC-006 | FN-006 | Live: serializer hash and control count on a fresh load, equal before and after the change |
| AC-007 | NF-001…NF-006 | Diff greps, i18n review, focus-ring reading, cache-bust script, build gates, filter and fragment regression walk |

## Requirement ID Index

| ID | Title | AC |
|---|---|---|
| FN-001 | Two-row bar | AC-001 |
| FN-002 | Section chip | AC-002 |
| FN-003 | Chips with no rows | AC-003 |
| FN-004 | Count always visible, filters announced | AC-004 |
| FN-005 | Height does not change at the desktop width | AC-005 |
| FN-006 | Posted field set unchanged | AC-006 |
| NF-001…NF-006 | Non-functional | AC-007 |
