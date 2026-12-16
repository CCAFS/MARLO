# Specificity Preview Viewer — Design

**Spec ID:** CHG-SPECVIEW-001
**Status:** Approved (2026-12-16)
**Last Updated:** 2026-12-16
**Requirements:** `requirements.md` (FN-001 to FN-004, NF-001 to NF-006)

> **Answer first.** Wrap each thumbnail in a link to its file. One native `<dialog>`, rendered once by the template
> **after** the form, is filled from the activated row's two images and opened with `showModal()`. The form, its
> field names and its save pipeline are not touched.

## Document Control

| Field | Value |
|---|---|
| Depth | Lite |
| Verified at | `badef280a8` |
| Design lead | Impeccable skill source `vendored (4.11.0)`; engine probed at execute/validate, not here (no launcher call) |
| Screen | `superadmin/marloParameters.ftl`, page mode **Operate**, `ENV-2` (the same classification CHG-SPECSIMP-001 T02 and T04 used for this screen: existing MARLO redesign tokens, no new world) |
| Stack skills | `marlo-verify` (Skill Map); no backend work |

## Architecture Overview

| Piece | Where | What it does |
|---|---|---|
| Thumbnail link | `marloParameters.ftl`, inside each preview `<figure>` | `<a class="spec-preview-zoom" href="<image file>" target="_blank" rel="noopener">` around the existing `<img>` (FN-003) |
| Enlarge hint | same panel, one line under the pair | A short i18n text with a zoom glyph (NF-003). Not inside `strong` or `small i` (P-6) |
| Viewer | `marloParameters.ftl`, once, **after** `[/@s.form]` | `<dialog class="spec-preview-viewer" aria-labelledby=…>` with a title, two empty `<figure>` slots (caption + `<img>`), and a `type="button"` Close button with no `name` |
| Open / close logic | `marloParameters.js` | A delegated click handler on `.crps-list` for `.spec-preview-zoom`, plus the dialog's own `cancel`, `close` and click handlers |
| Styles | `superadmin.css`, a block scoped to `.spec-preview-zoom` and `.spec-preview-viewer` | Zoom cursor, focus ring, viewer layout, `::backdrop` |
| Strings | `global.properties` | `marloParameters.preview.enlarge`, `marloParameters.preview.viewerTitle`, `marloParameters.preview.close` |

### Flow

1. **Open (FN-001).** The click handler lets the browser follow the link when a modifier key is held or the button is
   not the primary one (FN-003). Otherwise it prevents the default, copies `src`, `alt` and the caption text of the
   **two images inside the activated link's own panel** into the dialog slots, sets the title from the row's display
   key, remembers the link, adds a scroll-lock class to `<body>`, and calls `showModal()`.
2. **Close (FN-002).** The Close button, the dialog's `cancel` event (Esc) and a click whose target is the dialog
   element itself (the backdrop area) all call `close()`. The `close` handler removes the scroll lock and focuses the
   remembered link.
3. **No-JS / modified click (FN-003).** The link opens the image file in a new tab.

## Data Model / API Design / Backend Module Design

None. No Java, no action, no schema, no endpoint.

## Frontend / UX Component Architecture

| State | Rendering |
|---|---|
| Closed | Dialog not shown; thumbnails show a zoom cursor; hint line visible in each open panel |
| Open, wide (≥ 768 CSS px) | OFF and ON side by side, each up to half of ~95vw and ~85vh, natural size if smaller (`object-fit: contain`) |
| Open, narrow | Stacked, each up to ~95vw; the dialog scrolls internally |
| Image fails to load | The browser's broken-image box with the alt text; no extra handling (the guard test already pins the files) |

Tokens: `--marlo-surface` (dialog), `--marlo-ink` (text and, through `color-mix`, the backdrop), `--marlo-border`,
`--marlo-shadow-popover`, `--marlo-radius-xs`, and the brand focus ring already used at `superadmin.css:509-511`.
No colour literal (NF-001).

## Shared Contracts or Package Extensions

New DOM hooks `spec-preview-zoom` and `spec-preview-viewer`. The existing hooks `spec-preview-img`,
`spec-preview-figure` and `spec-preview-pair` keep their names and elements (P-5).

## Design Decisions

| ID | Decision | Rejected alternative | Why |
|---|---|---|---|
| DD-1 | Native `<dialog>` with `showModal()` | jQuery UI `dialog` (loaded globally, `header.ftl:4`) | Native gives the inert background, Esc and focus containment with no theme CSS to override; jQuery UI's base theme is off-token |
| DD-2 | The dialog is rendered **outside** the form, once | Build the dialog in JS; or one dialog per row inside the cell | Outside `forms[0]` the FN-004 hash cannot move (P-3, P-4); one element avoids 100+ hidden dialogs; server-rendered text keeps i18n in the template |
| DD-3 | Fill the dialog from the activated link's own panel | Look the key up and rebuild the file name in JS | Reading the DOM next to the click makes "the wrong row's images" impossible by construction (FN-001 AND IT MUST) |
| DD-4 | Backdrop by `color-mix(in srgb, var(--marlo-ink) 60%, transparent)` | A new `--marlo-*` token | No overlay token exists (P-7); adding one is a design-system change outside this spec |
| DD-5 | Leave the section editor's "leave confirms" rule as is | Suppress the confirm while the viewer opens | The rule is the approved CHG-SPECSIMP-001 contract (P-2); an unchanged value is not marked dirty |

No DD reverts delivered behaviour: the `<img>` elements, their classes and the toggle are kept (Step 2.3 not
triggered).

## Premise Ledger

**Count:** 8 verified, 0 `UNVERIFIED` (P-8 settled by T02, 2026-12-16).
**Blast-radius triggers:** `live-path` (a user action: activating a thumbnail), `shared-state` (focus and Esc are
read by the section editor), `consumer` (new and existing DOM hooks next to `spec-preview-img`).

| # | Claim | Class | Citation (as run) | Verified at | If false | Settled by |
|---|---|---|---|---|---|---|
| P-1 | The thumbnails are bare `<img>` elements inside the preview panel, which sits inside the form | location | `marloParameters.ftl:325-334` (panel, two `img.spec-preview-img`, no `<a>`); form spans `:38` `[@s.form …]` to `:66` `[/@s.form]` | `badef280a8` | DD-2 placement changes (High) | — |
| P-2 | The section editor reacts only to `keydown` on `.spec-section-editor` (Esc restores) and confirms on `focusout`; an unchanged value confirms without marking dirty | shared-state | `marloParameters.js:58-59` (delegated handlers), `:608-620` (Esc / Enter), `:623-631` (focusout → confirm), `confirmSectionEdit` returns before `markParametersDirty` when `value === saved` | `badef280a8` | FN-002 clause and DD-5 change (High) | — |
| P-3 | The dirty state is raised only by `change`/`input` on named, non-hidden, non-button controls of `.crpParametersForm` | shared-state | `marloParameters.js:64-65` (`$('.crpParametersForm').on('change input', ':input[name]:not([type="hidden"])…:not(button)', markParametersDirty)`) | `badef280a8` | AC-002 dirty clause needs another guard (Low) | — |
| P-4 | The FN-004 serializer reads every named, enabled control of `forms[0]` in document order | data-env | archived `2026-12-16-changes--specificity-tab-simplify/execution.md:27` (serializer row) | `badef280a8` | DD-2 alone does not protect the hash (High) | — |
| P-5 | No test, JS or CSS outside this screen's three files reads the preview hooks | consumer | `grep -rn "spec-preview-img\|spec-preview-figure\|spec-preview-pair" marlo-web/src docs/specs/changes docs/specs/domain` → only `marloParameters.ftl:326,327,329,331,333` and `superadmin.css:779,785,799` (plus this spec) | `badef280a8` | Consumers list grows (Low) | — |
| P-6 | The row search reads only `strong` and `small i` inside a row | other | `marloParameters.ftl:320-322` (template comment on the panel) | `badef280a8` | The hint text would leak into search results (Low) | — |
| P-7 | No overlay or backdrop token exists; `--marlo-ink` and `--marlo-surface` do | existence | `grep -rhn "overlay\|backdrop\|scrim" marlo-web/src/main/webapp/global/css/*.css docs/ux-ui/design.md` → 0 token hits; `marlo-redesign.css:27` `--marlo-ink`, `:34` `--marlo-surface` | `badef280a8` | DD-4 changes (Low) | — |
| P-8 | In Chrome, `showModal()` makes the rest of the page inert, routes Esc to the dialog's `cancel` event, and keyboard events inside the dialog do not reach `.crps-list` handlers | data-env | Chrome 158, real input: with the viewer open, 3 Tab presses never reached page content and a `.crps-list` keydown counter read 0; a real Esc closed the viewer with that counter at 0 (`probes/t02-live-verification.md`, P-8) | `1f77c5933c` | FN-002 Esc clause needs explicit `stopPropagation` (Low) | — |

**Live path (P-1 + the handler):** user clicks a thumbnail → the click bubbles to `.crps-list` → the new delegated
handler for `.spec-preview-zoom` (registered in `init`, `marloParameters.js:~66`, beside the existing
`.spec-preview-toggle` handler) → fills and opens the dialog. The panel is visible only after its toggle (`:661`),
so the thumbnail is reachable only through that toggle.

## Budget

| Measure | Expected |
|---|---|
| Tasks | 2 (T01 build, T02 live verification) |
| LOC | ~380 (raised from ~300 at the T01 gate, user-approved 2026-12-16: T01 measured 242 and T02 is sized ~120). Original split ~300: FTL ~25, JS ~60, CSS ~70, properties 3, parse test ~15, `agent-context.md` ~3, viewer probe ~60 and evidence record ~60 (sized from the SPECSIMP T06 precedent: a 175-line walkthrough for nine ACs and a ~190-line report; this spec has five ACs on one control, KZ-changes--specificity-tab-simplify-1) |
| Review rounds | 3 |

Lite depth holds: two tasks, one screen, no backend.
