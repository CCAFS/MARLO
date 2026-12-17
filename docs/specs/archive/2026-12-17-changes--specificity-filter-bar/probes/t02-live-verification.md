# CHG-SPECFILT-001 T02 - live verification (attempt 1)

| Field | Value |
|---|---|
| Date | 2026-12-17 |
| Code | `39c79d27eb` (T01 committed), cargo from the `feature/specificity-previews` worktree, `http://127.0.0.1:8080` |
| DB | throwaway copy `zz_specprev` |
| Block / tab | AICCRA global unit block (`#crpParameters-0`), Specificities tab (`#type-1-45`); `.spec-filterbar` count on page: 2 (one per global unit pane) |
| Bar widths used | 1061 px (window inner 1631 px) and 640 px (window inner 753 px); both measured on the bar itself (`getBoundingClientRect().width`: 1061 and 640 exactly). Advisory width 806.75 px (inner 1210 px) |
| CSS / JS refs | `superadmin.css?20261217`, `marloParameters.js?20261217` (read from the page's `link` / `script` tags). `.spec-filterbar-sections-label` computed `text-transform: uppercase`, `font-size: 12px` (a rule only in the new CSS is applied) |
| Init | measurements and clicks taken after load plus manual block/tab expand (page script initialised: chips had counts, `aria-pressed`, hash writes) |
| Edits / Save | none: no parameter value edited, Save never pressed. Fragment-only state changes, cleared with Clear all |

Method note: clicks were dispatched in the page (`element.click()`), the Enter key and the hover were real input (computer tool).

## AC-001 - two-row bar (FN-001)

| Reading | Expected | Result |
|---|---|---|
| 1061 px: chip line 1 first chip `left` = 562 ("All sections"), line 2 first chip `left` = 562 ("Feedback") | equal | PASS |
| 640 px: chip lines (3 lines) first chip `left` = 146, 146, 146 | equal | PASS |
| 640 px with a filter (4 lines) first chip `left` = 146, 146, 146, 146 | equal | PASS |
| Expand all / Collapse all computed `border-style` (1061 and 640) | `none` | `none` / `none`, PASS |
| 1061 px end group (count, sep, Expand, sep, Collapse), all on one line: item `top` = 392.5 (count), 393.8 (sep), 388.0 (Expand), 393.8 (sep), 388.0 (Collapse); vertical centres all 401.8 | "share one `top`" | **tops differ (items are centre-aligned, heights 18.6 / 16 / 27.5); centres are equal.** Literal "one top" is NOT met; centre alignment is. Reported as measured, verdict left to the Leader: FAIL on the literal wording, PASS on the visual intent |
| 640 px end group wraps as one unit: all items at centre 947.6, group top 933.9, left 372 (own line, beside nothing else) | one unit | PASS (same top/centre caveat as above) |

## AC-002 - chip size and pressed state (FN-002)

| Reading | Expected | Result |
|---|---|---|
| Chip height, all 13 chips, `getBoundingClientRect().height` | >= 24 | 28 for every chip, PASS |
| Press Projects then Innovations: chips with a visible check icon (`svg.spec-chip-check`) | exactly 2 | Projects, Innovations (2), PASS |
| `aria-pressed` Projects / Innovations / "All sections" | true / true / false | true / true / false, PASS |
| Before the press "All sections" (pressed) showed a check icon (1 visible check) | informational | 1 check on "All sections" before; 0 after |
| Visible text after the press | "Showing 31 of 84" | PASS (25 + 6) |

## AC-003 - chips with no rows (FN-003)

*Only enabled* on, Feedback = 0.

| Reading | Expected | Result |
|---|---|---|
| Feedback `aria-disabled`, `tabindex` | `true`, in tab order | `true`, `tabIndex` 0, `document.activeElement` after `.focus()` is the chip, PASS |
| Click on the 0 chip: hash, pressed set, count, visible rows | unchanged | hash `sf-45=on:1`, pressed `[all]`, "Showing 47 of 84", row count 11, all identical before/after, PASS |
| Enter key (real key press, chip focused) | unchanged | identical snapshot, focus stays on the chip, PASS |
| Zero chip style | muted, dashed | `border-style: dashed`, border `rgb(203, 213, 222)`, transparent fill, colour `rgb(154, 163, 174)`, `cursor: not-allowed` |
| Press Projects, then search `zzzqqq` (Projects = 0): Projects `aria-disabled`, `aria-pressed` | enabled, pressed | `null`, `true`; the other (unpressed) chips `aria-disabled=true`, "All sections" `aria-disabled=null`, PASS |
| Click the pressed 0 chip | unpresses | `aria-pressed=false` (then, being 0 and unpressed, it becomes `aria-disabled=true`), PASS |

## AC-004 - count, Clear all, live region (FN-004)

| Reading | Expected | Result |
|---|---|---|
| Count text, no filter | "Showing 84 of 84" | PASS |
| Count text, Projects + Innovations | filtered | "Showing 31 of 84"; Projects + Innovations + *Only enabled* + search `partner`: "Showing 6 of 84" |
| Clear all `hidden`, no filter | `true` | `true` (also after Clear all); `false` while filtered, PASS |
| Live region after one change (Projects + Innovations) | filter names, count once | `.spec-filter-announce` (the only child of `.spec-filter-summary`, `aria-live=polite`, class `sr-only`): "Active filters: Projects, Innovations (31 of 84)"; one `N of M` occurrence; with three filters: "Active filters: Projects, Innovations · Only enabled · "partner" (6 of 84)", one occurrence. PASS |
| Last filter removed | restored count | "84 of 84" in the announce node |
| `document.activeElement` after Clear all | the search | `form-control parameter-search`, PASS |
| Fragment after Clear all | empty | empty, PASS |

## AC-005 - bar height does not change (FN-005)

| Width (bar) | No filter | With filter | Expected | Result |
|---|---|---|---|---|
| 1061 px | 124 | 124 (Projects + Innovations); 124 (+ *Only enabled* + search) ; 124 with the zero-state falsifier | equal within 1 px | PASS |
| 640 px (advisory) | 193.5 (3 chip lines) | 227.5 (4 chip lines: the check icons widen two chips, "System" wraps to a 4th line) | advisory | **unequal by 34 px** |
| 806.75 px (advisory, where the end group wraps) | 158 (end group beside the switch) | 193.5 (Clear all makes the end group wrap, start at +38 px below the search) | advisory | **unequal by 35.5 px** |

Baseline for the red run (not rebuilt): at `3f66a59bda`, AICCRA, 1061 px, observed 2026-12-17: about 130 px without a filter, 170 px with one. Now 124 / 124.

## AC-006 - posted field set (FN-006)

Serializer as briefed (iframe fresh load of `/marlo-web/superadmin/marloParameters.do?_=<timestamp>`, wait for load + 1.5 s, `forms[0].elements` with a name and not disabled, `name␁type␁value`, radio/checkbox `value:checked`, `\n` join, SHA-256, first 16 hex). Page state had no edited value.

| Load | Controls | First | Last | Hash | Baseline (T01) | Result |
|---|---|---|---|---|---|---|
| 1 | 1,659 | `crps[0].parameters[18].id` | `save` | `cf75f527914f01c2` | 1,659 / `cf75f527914f01c2` | PASS |
| 2 | 1,659 | `crps[0].parameters[18].id` | `save` | `cf75f527914f01c2` | same | PASS |

## NF-006 - regression walk

| Reading | Result |
|---|---|
| Section (Projects, Innovations) + *Only enabled* + search `partner`; fragment `sf-45=s:projects,innovations;on:1;q:partner`; page reloaded with that fragment | After reload: count "Showing 6 of 84", pressed Projects + Innovations, switch `aria-checked=true`, search value `partner`, announce text identical. The AICCRA block and the Specificities tab start collapsed after a reload (the pane is hidden, bar height 0 until expanded); after expanding the block and the tab: bar 124 px, same state. PASS (the collapse-on-reload is not something this task touched: not compared to the pre-change build) |
| Collapse all then Expand all (one visible group) | `aria-expanded` true -> false -> true, PASS |

## Falsifiers

| Falsifier | Result |
|---|---|
| (a) T01's guard removed, in page only: with *Only enabled* on, Feedback = 0; removed `aria-disabled` from the chip in the DOM and clicked it | RED as expected: the chip became pressed (`aria-pressed=true`), the fragment gained `s:feedback`, count "Showing 0 of 84", announce "Active filters: Feedback · Only enabled (0 of 84)", the empty-state block displayed. The guard is what holds the state (a normal click and Enter on the same chip changed nothing, AC-003). Restored by clicking the chip again and Clear all; no file edited |
| (b) height on the pre-change build | 130 vs 170 px (observed 2026-12-17 at `3f66a59bda`, quoted, not re-run); now 124 vs 124 |

## Owner-check notes (facts only)

- Active count: the whole text "Showing 31 of 84" takes the style, not only the number (`span.spec-filter-count.spec-filter-count-active`: colour `rgb(1, 92, 125)`, weight 600, 13 px, `tabular-nums`). Inactive: colour `rgb(75, 85, 99)`, weight 400.
- Hovered zero chip (real hover, `:hover` true): `border-color rgb(190, 223, 236)` (brand tint), still dashed; at rest `rgb(203, 213, 222)`. The text stays `rgb(154, 163, 174)` and the cursor `not-allowed`.
- Focused chip: `outline-style solid`, outline colour `rgb(1, 92, 125)`.
- `color-mix` is used in `superadmin.css` at line 594 (pressed count badge, `color-mix(in srgb, var(--marlo-surface) 22%, transparent)`) and line 951 (`color-mix(in srgb, var(--marlo-ink) 60%, transparent)`, not checked whether it belongs to the bar); no fallback value.
- At 640 px and at 806.75 px the bar grows when a filter is on (AC-005 advisory rows above).
- "All sections" shows a check icon while it is the pressed chip.
- Window sizes: bar width is not linear in the viewport; 640 px needed inner 753 px.

## Screenshots (PNG, this folder)

- `t02-bar-1061-no-filter.png`
- `t02-bar-1061-with-filter.png` (Projects + Innovations)
- `t02-bar-640-no-filter.png`
- `t02-bar-640-with-filter.png` (Projects + Innovations)

The screenshots show a Debug Panel overlay at the top left and the pointer near the Feedback chip: both are artefacts of the test page, not of the bar.
