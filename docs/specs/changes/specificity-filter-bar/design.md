# Specificity Filter Bar — Design

**Spec ID:** CHG-SPECFILT-001
**Status:** Approved (2026-12-17)
**Last Updated:** 2026-12-17
**Implements:** docs/specs/changes/specificity-filter-bar/requirements.md
**Visual reference:** `mockup/filter-bar-mockup.html` (owner-approved 2026-12-17)

> **Answer first.** Markup, CSS and a small script change on one screen. The filter state, the matching rules, the URL
> fragment and the save path are untouched. The visible summary row goes away; its text moves to the visually hidden
> part of the same live region, so screen readers hear what they hear today.

## Document Control

| Field | Value |
|---|---|
| Depth | Lite |
| Approval Mode | gated |
| Verified at | `3f66a59bda` |
| Design route | `impeccable-bridge`; playbook layout; ENV-2; mode Operate; polish light; motion none (same route as CHG-SPECVIEW-001 on this screen) |

## Executive Summary

One template block (`marloParameters.ftl:145–177`), one CSS block (`superadmin.css:396–565` and the chip base at
`:733`), and two script functions (`applyParameterFilters`, `writeSpecificitySummary`) plus one guard in
`onSpecificityFilterChange`. No Java, no migration, no new endpoint.

## Architecture Overview

| Layer | Change |
|---|---|
| Template | Re-group the bar: row 1 = search, switch, end group (count, Clear all, Expand/Collapse); row 2 = label column + chips. Each chip gets a decorative check icon and its count keeps the `spec-chip-count` class. A divider follows "All sections" |
| Script | Write the visible count on every apply; write the full summary text to the hidden announce node only; set `aria-disabled` on unpressed zero-count section chips; ignore activation of an `aria-disabled` chip |
| Styles | Panel container, two-row grid, chip size, check icon, count badge, disabled chip, link-style actions; all on `--marlo-*` tokens, scoped under `.crpParameters` |
| i18n | Two new keys: the row-2 label and the visible count pattern |

Data model, API, backend modules, shared contracts: none.

## Frontend / UX Component Architecture

| Element | Behaviour and look | Mockup source |
|---|---|---|
| Panel | `--marlo-surface-sunken` fill, `--marlo-border`, `--marlo-radius-lg`, 10/12 px padding; stays sticky and opaque | `.fb` |
| Row 1 | Flex, wraps; search keeps today's size cap; switch next to it; end group pushed to the end and wrapping as one unit | `.fb-row`, `.fb-end` |
| Count | "Showing X of N" from a new pattern key, tabular numbers; brand-dark number while a filter is active | `.fb-count` |
| Clear all, Expand all, Collapse all | Link-style buttons (no border, brand-dark text), thin separators between them; Clear all rendered always and `hidden` while no filter is active | `.link-btn`, `.sep` |
| Row 2 | Two-column grid: fixed label column (upper-case, muted) and a wrapping chip column | `.fb-sections` |
| Chip | 28 px high, 13 px semibold; count badge (`--marlo-neutral-bg`); pressed = brand-dark fill + check icon + translucent badge; hover = brand tint; focus = brand ring | `.chip`, `.chip.on` |
| Zero chip | Muted text, dashed border, transparent fill, `aria-disabled="true"`, `cursor: not-allowed`; never on a pressed chip nor on "All sections" | `.chip.zero` |
| Divider | 1 px vertical line after "All sections", `aria-hidden` | `.div` |

States: no filter (count = total, Clear all hidden), filter active (count < or = total, Clear all shown), no match
(existing empty-state block, unchanged), narrow bar (row 1 end group on its own line).

## Design Decisions

| DD | Decision | Why | Rejected |
|---|---|---|---|
| DD-1 | Keep every existing class the script and the parse test read (`spec-filterbar`, `spec-filter-sections`, `spec-filter-section`, `spec-filter-all-sections`, `spec-chip-count`, `spec-filter-only-enabled`, `spec-filter-summary` with `aria-live`, `spec-filter-announce`, `spec-filter-clear`, `spec-expand-all`, `spec-collapse-all`, `parameter-search`) and add new classes beside them | The filter logic and the fragment code key on them (P-2); renaming buys nothing | Renaming to the mockup's short classes |
| DD-2 | The live region keeps one announcing node: the full text ("Active filters: … (17 of 84)") goes to `.spec-filter-announce` (visually hidden) whenever a filter is active; the restored count goes there when the last filter goes away (today's rule). The visible count sits outside the live region | Keeps UI-002 of CHG-SPECSECT-001 (one announcement per change, with the filters) while the visible row disappears (FN-004) | Making the visible count the live region: screen readers would lose the filter names |
| DD-3 | Clear all lives in row 1 and toggles `hidden`; after it is used the focus goes to the search box (today's line `marloParameters.js:348–350`) | The button disappears with the filter, so focus needs a stable target | Moving focus to "All sections" |
| DD-4 | Zero-count rule is computed in `applyParameterFilters` from the same `sectionCounts` that write the badges; the click guard returns early on `aria-disabled="true"` before the state changes | One source of truth; a restored fragment that presses a zero-count chip still leaves it pressed and enabled (FN-003 exception) | A CSS-only `pointer-events: none` (keyboard would still toggle it) |
| DD-5 | Expand all / Collapse all keep their classes and handler and only change style | Behaviour is out of scope (NF-006) | Moving them out of the sticky bar |
| DD-6 | The bar's height is constant at the desktop width because, there, the only items that change are Clear all (row 1, beside always-present items) and the pressed chips' check marks, and neither forces a new line. At narrower widths both can add a line; FN-005 accepts that (amended 2026-12-17) | FN-005 without fixed heights | A reserved empty row; reserving the check-mark and Clear all widths at every width (rejected by the owner 2026-12-17: unpressed chips would carry an empty gap) |

**Reversion challenge (Step 2.3).** DD-2 removes the visible summary text. What does removing it break? (1) Screen
readers: no, DD-2 moves the text to the hidden node of the same region. (2) The parse test
`theSummaryIsALiveRegionAndTheEmptyStateStartsHidden` reads `class="spec-filter-summary" aria-live="polite"` and
`spec-filter-clear` (`MarloParametersTemplateParseTest.java:280–281`): both survive under DD-1; Clear all moves out of
the summary block, so the test keeps passing on presence but the task updates its message. (3) Sighted users lose the
written list of active filters: accepted by the owner with the mockup; the check marks, the switch and the search box
show the same state. No breakage left unaddressed.

## Premise Ledger

Count: 7 verified, 1 `UNVERIFIED` (Low 1, High 0).
Blast-radius triggers: `shared-state` (the bar's markup is read by the filter script and the fragment code) and
`consumer` (DOM hooks the parse test pins). No `live-path` trigger: the screen has one entry point and no branch.

| # | Claim | Class | Citation (as run) | Verified at | If false | Settled by |
|---|---|---|---|---|---|---|
| P-1 | The bar markup lives in one block of the template, rendered once per Global Unit pane | location | `marloParameters.ftl:145–177` | `3f66a59bda` | T01 scope grows (High) | — |
| P-2 | The script reads the bar only through the classes listed in DD-1 | shared-state | `grep -n "spec-filter\|spec-chip\|parameter-search\|spec-expand\|spec-collapse" marloParameters.js` → readers at `:47–48, 122, 142, 212–219, 251–262, 304–314, 333–350, 419, 429, 523` | `3f66a59bda` | DD-1 misses a reader (High) | — |
| P-3 | The chip counts are recomputed on every filter change, so a chip can reach 0 while pressed | existence | `marloParameters.js:212–218` (`sectionCounts[code] \|\| 0`); live 2026-12-17: Feedback = 0 with *Only enabled* on | `3f66a59bda` | FN-003 exception unneeded (Low) | — |
| P-4 | The base `.spec-chip` rule is used only by the filter chips | consumer | `grep -rn "spec-chip" marlo-web/src/main/webapp --include=*.ftl --include=*.js` → only `spec-filter-chip` buttons and `.spec-chip-count`; rule at `superadmin.css:733` | `3f66a59bda` | Style change leaks to another element (Low) | — |
| P-5 | The parse test pins the summary live region, Clear all, Expand/Collapse, the chip attributes and ≥ 8 `marloParameters.filter.*` keys | consumer | `MarloParametersTemplateParseTest.java:259–298` | `3f66a59bda` | T01 breaks a test unnoticed (High) | — |
| P-6 | The bar is sticky and its offset is 0 at 1366×768 and 1024×768 | data-env | `superadmin.css:422–437` (comment P-17 of CHG-SPECSECT-001) | `3f66a59bda` | A new height hides the first group (Low) | — |
| P-7 | Today's cache-bust values are `marloParameters.js?20261216-6` and `superadmin.css?20261216-7` | data-env | `grep -no "marloParameters.js?[0-9-]*\|superadmin.css?[0-9-]*" marloParameters.ftl` → `:6`, `:11` | `3f66a59bda` | Wrong bump (Low) | — |
| P-8 | The posted field set on `zz_specprev` today differs from the archived baseline (`f39d3699b5c9db3b`, 1,707) because the staging merge removed the three TIP specificities | data-env | `UNVERIFIED — confirm at source before relying on it` | — | AC-006 compares against the wrong baseline (Low) | T01 first step (pre-flight, on the instance still running the pre-change code): measure hash and count on a fresh load; T02 compares against that value |

Consumer hand-off: P-4 and P-5 go to T01's `Consumers` field.

## Budget

| Item | Estimate |
|---|---|
| Tasks | 2 (T01 build, T02 live verification + HITL) |
| LOC | ~260 (template ~40, CSS ~150, script ~40, test ~20, i18n 2, doc ~5) |
| Review rounds | 3 |
