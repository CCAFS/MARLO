# Redesign Components On The Specificity Screens — Design

**Spec ID:** CHG-SUPREDES-001
**Status:** Implemented (validated 2026-12-16)
**Last Updated:** 2026-12-16
**Requirements:** `requirements.md` (UI-001…UI-006, NF-001…NF-005, AC-001…AC-009)

> **Answer first.** The change is CSS-led and touches no Java.
> - **Specificities tab:** its groups become cards through CSS alone; the markup stays as it is.
> - **Sections screen:** gets a card wrapper, button-variant modifier classes next to the existing hook classes, and
>   its own sticky save bar. The bar sits outside the legacy `.buttons` wrapper so `global.js` never floats it.
> - **Save state:** a small addition to `specificitySections.js` that reuses the screen's existing polite live region.
> - **Placement:** every new rule lives in `superadmin.css` under the two existing namespaces, with tokens only.
> - **PTF Parameters as a whole (owner amendment 2026-12-16):** the Global Unit blocks become cards with a
>   keyboard-operable head, the tabs, the Settings and Roles rows and every value control move to the tokens, and the
>   legacy floating Save gives way to the same sticky save bar with save state (§6.3, DD-9, DD-10). No field
>   changes `name`, value or position.

## Document Control

| Field | Value |
|---|---|
| Spec Path | `changes/superadmin-redesign-components` |
| Depth | Standard (short) |
| Verified at | `60d057f8ea` (live checks on the local instance of this worktree, `zz_specprev`) |
| Skill source | `vendored (4.11.0)` (`~/.claude/skills/impeccable/UPSTREAM.md` present). Engine state not probed at specify: no launcher call is needed for a code-led design; the UI tasks probe it |
| Backend route | none: no backend work |

## 1. Architecture Overview

| Layer | Sections screen | Specificities tab |
|---|---|---|
| FTL | `specificitySections.ftl`: card wrapper around head and list; modifier classes on add / up / down; `.buttons` block replaced by `div.spsec-saveBar` | `marloParameters.ftl`: groups unchanged (DD-4); amendment: form class `crpParametersForm`, head attributes on `div.blockTitle`, `.buttons` replaced by `div.crpp-saveBar` (DD-9, DD-10) |
| CSS | `superadmin.css` under `.specificitySections`: card, button variants, save bar, save state | `superadmin.css` under `.crpParameters`: `.spec-group` restyled as a card |
| JS | `specificitySections.js`: save-state on/off + announcement | `marloParameters.js` (amendment): keyboard on the block head, `aria-expanded`; save state + announcement |
| i18n | `global.properties`: 2 keys for the state texts | amendment: `marloParameters.saveState.clean`, `marloParameters.saveState.dirty` |
| Cache-bust | `specificitySections.ftl` CSS + JS params; `marloParameters.ftl` CSS param | amendment: `marloParameters.ftl` CSS + JS params |

There is no change to data, API, actions, validators or interceptors.

## 2. Extended Directory Structure

| Path | Change |
|---|---|
| `marlo-web/src/main/webapp/WEB-INF/global/views/superadmin/specificitySections.ftl` | Card markup, modifier classes, save bar |
| `marlo-web/src/main/webapp/WEB-INF/global/views/superadmin/marloParameters.ftl` | CSS cache-bust param (T02); amendment: form class, block-head attributes, save bar (T01c, T01d) |
| `marlo-web/src/main/webapp/global/js/superadmin/marloParameters.js` | Amendment: block-head keyboard and `aria-expanded` (T01c), save state (T01d) |
| `marlo-web/src/test/java/.../superadmin/MarloParametersTemplateParseTest.java` | Amendment: hook and save-bar assertions; the existing `index=crpParameter_index`, escape and no-checkbox assertions stay |
| `marlo-web/src/main/webapp/global/css/superadmin/superadmin.css` | Namespaced rules (DD-1) |
| `marlo-web/src/main/webapp/global/js/superadmin/specificitySections.js` | Save state (DD-3) |
| `marlo-web/src/main/resources/global.properties` | `specificitySections.saveState.clean`, `specificitySections.saveState.dirty` |
| `marlo-web/src/test/java/.../superadmin/SpecificitySectionsTemplateParseTest.java` | Hook-presence and save-bar assertions (parse + escape stay) |

## 3. Data Model / 4. API / 5. Backend Module Design

None. No table, column, endpoint, action, manager or validator changes (UI-005).

## 6. Frontend / UX Component Architecture

**Design route.** `impeccable-bridge`.

| Item | Value |
|---|---|
| Environment | ENV-2. `docs/ux-ui/design.md` §7.2 defines the tokens and §8.5 the components, and `marlo-redesign.css` is loaded on both screens (live stylesheet list: `global.css`, `marlo-redesign.css?20261203`, `superadmin.css`) |
| Page mode | Operate (admin data screens) |
| Playbook | `layout` (build-within-system) |
| Polish | `light` |
| Motion | `none`; any hover transition is ≤ 150 ms and switched off under `prefers-reduced-motion` |
| Platform | `mwg, pin default` |
| Direction | Code-led; no mockup (OQ-3). Structure and roles are copied from the §8.5 references and values come from tokens (7-07, 7-10) |

### 6.1 Sections screen (UI-001, UI-002)

| Component | Anatomy | Reference copied | Hooks kept |
|---|---|---|---|
| Card | Head with the title and help text; body with `ul.spsec-list`. Border, `--marlo-radius-xl`, `--marlo-shadow-card`, `--marlo-surface` | `.prq-card`, `.prq-card__head` (`marloInstitutions.css:163-197`) | `spsec-list`, its `aria-label` |
| Primary button | *Add section*. Brand fill, surface text, brand-dark hover, `--marlo-radius-md`. The legacy `button-blue` is dropped from this element | `.prq-btn--primary` (`marloInstitutions.css:370-371`) | `spsec-add`, the glyph, the text key |
| Ghost buttons | Up / down: border-strong outline on surface, sunken hover, disabled at the ends as today | `.prq-btn--ghost` (`:372-373`), `:disabled` (`:378`) | `spsec-move`, `spsec-up`, `spsec-down`, `aria-label`, the disabled logic in the script |
| Save bar | `div.spsec-saveBar`, a direct child of the form that replaces `div.buttons`. `position: sticky; bottom`, flex row: state on the left, Save on the right; surface, border, card shadow, `--marlo-radius-lg` | `.ptn-saveBar`, `__state`, `__dot`, `__actions` (`projectPartners.css:818-860`), rebuilt on `--marlo-*` (no `--ptn-*`) | Save keeps `name="save"`, `type` button/submit as today, and class `button-save` (DD-2) |
| Save state | A dot plus text in the bar; the clean dot uses the success token and the dirty dot the warning token; the text always changes as well (10-02) | `.ptn-saveBar__state.is-dirty` | Announced through the existing `div.spsec-live` (`specificitySections.ftl:58`, `role=status aria-live=polite`) |
| Switch | Unchanged: it already uses tokens and `role=switch` | — | `spsec-switch` |
| Fields | Code, name (`customForm.input`) and description (`textarea`): 36px code and name fields, the description at `rows="2"` with vertical resize; `--marlo-radius-md`, `--marlo-border-strong`, `--marlo-surface`, `--marlo-ink`; `--marlo-brand` border on focus plus the 2px `:focus-visible` ring; readonly code on `--marlo-surface-alt`; server error on `--marlo-danger-solid` (owner amendment 2026-12-16, DD-8) | `.prq-input`, `.prq-textarea`, `.is-invalid` (`marloInstitutions.css:323-350`), without the `rgba` focus glow | `name`, `label[for]`, the `fielderror` output, `spsec-code-input`, `spsec-name-input`, `spsec-desc-input` |

### 6.2 Specificities tab (UI-003)

The existing `section.spec-group` gets a border, `--marlo-radius-xl`, the card shadow and a surface background. Its
`h5.spec-group-title` reads as the card head, with a bottom border and a head background on
`--marlo-surface-alt`, and `div.spec-group-body` is the card body. The spacing between cards is a margin, following
`7-01`.
- **Collapsed group.** It keeps only the head; the body's `[hidden]`/display behaviour is unchanged.
- **Scope.** No markup change in T02. (Before the 2026-12-16 amendment this also kept the Settings / Roles branch and
  the page Save bar unchanged under the old UI-004; both are now restyled by T01c and T01d, §6.3.)

### 6.3 *PTF Parameters* as a whole (UI-004, UI-006; owner amendment 2026-12-16)

| Component | Anatomy | Reference copied | Hooks kept |
|---|---|---|---|
| Global Unit card | `div.crpParameters` as the card (border, `--marlo-radius-xl`, `--marlo-shadow-card`, `--marlo-surface`); `div.blockTitle` as the head on `--marlo-surface-alt` with the acronym, the name and the count; `div.blockContent` as the body. The legacy `<hr />` inside the body is hidden by CSS, not removed. The head gets `tabindex="0"`, `role="button"`, `aria-expanded` and `aria-controls`; Enter and Space run the same handler as a click | `.prq-card` (`marloInstitutions.css:163-197`); the head pattern of the specificity groups (§6.2) | `crpParameters`, `crpParameters-<n>` ids, `blockTitle`, `opened` / `closed`, `blockContent` (`marloParameters.js:62-75`) |
| Tabs | `ul.nav-tabs` restyled at class weight: ink text, brand underline on the active tab, sunken hover, 2px `:focus-visible` ring; Bootstrap tab behaviour unchanged | §7.2 tokens; the tab look of the redesigned screens | `nav-tabs`, `data-toggle="tab"`, the `type-*` hrefs, `shown.bs.tab` |
| Settings / Roles rows | `table.parametersTable` inside the card body: no stripes, row borders on `--marlo-border`, head on `--marlo-surface-alt`, the key in ink, the description muted; DataTables sorting unchanged | §8.5 table rows | `parametersTable`, `table-*` ids, `parameter`, the DataTables hooks (`marloParameters.js:608-650`) |
| Value fields | Text inputs and role selects rendered by `customForm` (`parameterValue type-<n>`): the §6.1 *Fields* treatment — 36px, `--marlo-radius-md`, strong border, surface, ink, brand border on focus plus the 2px ring, danger border after a server error | `.prq-input` without the `rgba` glow (DD-8) | `name`, `parameterValue`, `type-<n>`, the `fielderror` output |
| Yes/No radios | Native radios kept; `radioFlat` labels as a two-option segmented pair: strong border, `--marlo-radius-md`, the checked option on `--marlo-brand` with surface text; 2px ring on the focused radio's label | §8.5 radio / segmented look | `radioFlat`, `radio-label-yes` / `-no`, the `yes-*` / `no-*` ids, `name`, `value` |
| Save bar | `div.crpp-saveBar`, a direct child of the form replacing `div.buttons`, scoped under `.crpParametersForm`: the same anatomy and tokens as `spsec-saveBar` (§6.1) | `.ptn-saveBar` via `spsec-saveBar` | Save keeps `name="save"` and `button-save` |
| Save state | Dot plus text, announced through a new polite live region inside the bar (`crpp-live`, `role="status"`); dirty on `change` / `input` from any control with a `name` (radios, text values, role selects) and on a change of a `spec-section-select`; never from the search box, chips, switch, expand / collapse, a tab or a sort | DD-3 | — |

**Field order.** Every change in §6.3 is a class, an attribute or a wrapper outside the rows, or a replacement of
`div.buttons`; no control is added, removed or moved inside the form except the Save control, which keeps its
position after every parameter. The posted field set therefore stays identical (UI-004), checked by AC-004.

## 7. Shared Contracts

| Contract | Kept how |
|---|---|
| Page-script hooks (8-02, §8.4) | All existing classes, ids and `name`s stay on the same elements; new classes are added beside them (DD-6) |
| Main form first in the DOM | Sections page has one form (class `specificitySectionsForm`, id `specificitySections`; live: `document.forms` = 1); the bar is inside it |
| Loading overlay on Save | Save keeps class `button-save`: `global.js:518` binds `openLoadPage` to it |
| No double floating save | The bar is not inside `.buttons`: `global.js:168,198-203` floats only `.buttons .buttons-content`; on *PTF Parameters* too after the amendment |
| Position-bound rows on *PTF Parameters* | The server binds `crps[i].parameters[j]` by position (`marloParameters.ftl` comment on `parameterMacro`; peer report R11). No control is added or moved before or between the rows; the Save control stays last |

## 8. Design Decisions

| DD | Decision | Why / rejected alternative | Req |
|---|---|---|---|
| DD-1 | Rebuild the §8.5 shapes as rules under `.specificitySections` / `.crpParameters` in `superadmin.css`; the save bar, a direct child of the form outside the `.specificitySections` box (`specificitySections.ftl:33,35`), is scoped under `.specificitySectionsForm` (owner amendment 2026-12-16) | §8.5 says "copy, not import". `marloInstitutions.css` carries the `.prq` root resets and is scoped to Institutions (`:25-27`). Loading it here would leak those resets. **Rejected:** a shared superadmin kit (Option B, out of scope OQ-1) | NF-001 |
| DD-2 | The sections screen's Save leaves `div.buttons` and moves into `div.spsec-saveBar`, keeping `name="save"` and class `button-save`. The namespace restyles it at class weight over the `global.css` rules (`.button-save` `global.css:6725`, `.buttons button[name=save]` `:3047`) | The `.buttons` wrapper is what `global.js` floats; a sticky bar inside it would fight `positionFixedBot` (R-1). Keeping `button-save` keeps the loading overlay. **Rejected:** keeping `.buttons` and suppressing the float with CSS, because that leaves the scroll handler moving an element we style | UI-002 |
| DD-3 | Save state in `specificitySections.js`: clean at init. The bar turns dirty on `input` in a name or description field, and after a move, a toggle or an add. The text is announced once per transition through `spsec-live`. A reload resets it to clean. No `beforeunload` prompt | The smallest mechanism that meets UI-002. No serialization diff, because a change that is undone still reads dirty, which is acceptable and matches Partners. **Rejected:** a `beforeunload` warning, which is not requested | UI-002, NF-002 |
| DD-4 | Specificity groups become cards by CSS only | The existing markup already has the head/body split (`marloParameters.ftl:166-174`). No FTL change means no hook and no Settings/Roles risk (T02 as delivered; Settings/Roles are restyled later by T01c) | UI-003 |
| DD-5 | The sections list card wraps the existing head and help text and `ul.spsec-list` in card head and body elements; the row markup is untouched | Rows carry the hooks and the template row (`#specificitySection-template`) | UI-001 |
| DD-6 | Variant classes (`spsec-btn`, `spsec-btn--primary`, `spsec-btn--ghost`) are added beside the hook classes, never in place of them | The script finds controls by `spsec-up` / `spsec-down` / `spsec-add` (`specificitySections.js:15-22`) | UI-001 |
| DD-8 | The fields are restyled by CSS under `.specificitySections` on the markup the `customForm` macro already renders; no field leaves the macro (owner amendment 2026-12-16, after the owner's T03 screen review found them still on the legacy look) | §8.4 and 5-01: a field that shows a server-side field error stays on `customForm`; §8.5 *Field on `customForm` markup* restyles around the macro. The `.prq-input:focus` glow is an `rgba` literal, so focus uses the brand border plus the 2px ring. **Rejected:** replacing the macro with plain `prq` inputs, which would drop the `fielderror` hook | UI-001, NF-001, NF-002 |
| DD-9 | *PTF Parameters* is restyled under `.crpParameters` on the existing markup: card, tabs, rows, value fields and radios by CSS; the block head gets `tabindex`, `role`, `aria-expanded`, `aria-controls` and a key handler in `marloParameters.js` (owner amendment 2026-12-16) | A restyled head that only a mouse can open fails NF-002. Fields stay on `customForm` (DD-8 reasoning). **Rejected:** replacing the `div.blockTitle` with a `<button>`, which would change the hook `marloParameters.js:62` binds and the `next()` traversal it relies on | UI-004, NF-001, NF-002 |
| DD-10 | *PTF Parameters* gets its own save bar `div.crpp-saveBar` in place of `div.buttons`, scoped under the new form class `crpParametersForm`; the save state lives in `marloParameters.js` with the DD-3 rules and an event whitelist (named controls and `spec-section-select`) | Same reasoning as DD-2. A whitelist, not a blacklist, keeps the filter bar (unnamed controls) from turning the state dirty. **Rejected:** reusing the `spsec-*` classes across screens, which would scope a shared rule outside its namespace (7-08) | UI-006, NF-001 |
| DD-7 | Tokens only: success/warning dots on `--marlo-success-solid` / `--marlo-warning`, ink on `--marlo-ink`, borders on `--marlo-border*`, radii `--marlo-radius-*`, shadow `--marlo-shadow-card`. All of them are defined in `marlo-redesign.css` | 7-07, 7-10. If no token fits, that is a gap to raise, never a literal | NF-001 |

**Step 2.3 challenge (reversions).** DD-2 removes the legacy floating save on the sections screen.

Question: what does removing `div.buttons` there break?

1. **The float.** `global.js:168` runs only `if ($buttons.exists())`, so with no `.buttons` the scroll handler does
   nothing (`global.js:168-196`).
2. **Loading overlay.** It is kept, because the button keeps `button-save` (`global.js:518`).
3. **Other code reading `.buttons` on this page.** None: `grep "\.buttons"` over `global/js/*.js` and
   `specificitySections.js` finds only `global.js:168-202`.
4. **The `global.css` `.buttons` rules** (`:3036-3061`). They stop applying, which is intended.

Result: no breakage found. The challenge was run inline by the architect, because this is a CSS-only reversion with
no test covering it.

**Step 2.3 challenge (amendment, DD-10).** DD-10 removes the legacy floating save on *PTF Parameters*.
1. **The float.** Same as above: with no `.buttons` on the page, `global.js:168` does nothing.
2. **Loading overlay.** Kept by `button-save`.
3. **Other readers of `.buttons` on this page.** `marloParameters.js` has none (`grep -c "\.buttons" marloParameters.js` → 0).
4. **Form order.** The Save control is the last control in the form today and stays last.
Result: no breakage found; it also removes the floating Save covering radios at 1280 and 1024 (T03 observation).

## 9. Premise Ledger

Verified 16, `UNVERIFIED` 0 (High 0, Low 0). P-9 is superseded by the amendment (its claim still holds; UI-004 no longer depends on it).
Blast-radius triggers:
- `shared-state` (global.js save-bar logic and the `button-save` binding are read by every page);
- `consumer` (DOM hooks restyled/kept: the page scripts and the walkthrough).

`live-path` does not apply: no branch point. The two URLs render these templates directly (`struts-superadmin.xml`
entries reused unchanged by CHG-SPECSECT-001).

| # | Claim | Class | Citation (as run) | Verified at | If false | Settled by |
|---|---|---|---|---|---|---|
| P-1 | `global.js` floats only `.buttons .buttons-content`, and only when `.buttons` exists | shared-state | `global.js:168-203` (`var $buttons = $('.buttons'); if ($buttons.exists())` … `addClass('positionFixedBot …')`); the only reader of `.buttons` in `global/js/*.js` + `specificitySections.js` (`grep "'\.buttons\|\"\.buttons\|\.buttons'"`, 5 hits, all in `global.js:168-202`) | `60d057f8ea` | DD-2 changes (the float would still hit the bar) — High | — |
| P-2 | `.button-save` click opens the loading overlay site-wide | shared-state | `global.js:518` `$('.button-save').on("click", openLoadPage)`; `global.js:628-631`; also `globalUnitManagement.js:410` (another screen) | `60d057f8ea` | DD-2 would lose the overlay if the class were dropped — Low | — |
| P-3 | The sections page has exactly one form, class `specificitySectionsForm` (id `specificitySections`) | data-env | Live, local instance: `document.forms` = 1, its `id` = `specificitySections` (re-read 2026-12-16); `specificitySections.ftl:33` `cssClass="specificitySectionsForm"` | `60d057f8ea` | The bar placement / form-first rule changes — Low | — |
| P-4 | A polite live region already exists on the sections screen | existence | `specificitySections.ftl:58` `div.spsec-live sr-only role="status" aria-live="polite"`; live: `[aria-live]` lists `spsec-live sr-only:polite` | `60d057f8ea` | DD-3 needs a new region — Low | — |
| P-5 | The sections script finds controls by `spsec-up`, `spsec-down`, `spsec-switch`, `spsec-add`, the template id and the form | consumer | `specificitySections.js:15-23,80`; (the file is 108 lines; `grep -n "function \|\.on(\|template"`) | `60d057f8ea` | DD-6 must keep more hooks — High | — |
| P-6 | The parameters script and the walkthrough read `spec-group`, `spec-group-toggle`, `spec-group-count`, `spec-group-icon`, `data-section` | consumer | `marloParameters.js:52,135,173,178,360,579`; `probes/t09-filter-walkthrough.js:66,269,298-303` | `60d057f8ea` | DD-4 would break filtering if markup changed — High | — |
| P-7 | No Java test pins any of these classes | consumer | `grep -rn "spec-group\|spsec-\|button-save\|buttons-content" marlo-web/src/test` → 0 | `60d057f8ea` | A test file joins Consumers — Low | — |
| P-8 | Group markup already has a head/body split | location | `marloParameters.ftl:166-174` (`section.spec-group` > `h5.spec-group-title` + `div.spec-group-body`) | `60d057f8ea` | DD-4 needs FTL changes — High | — |
| P-9 | Settings/Roles render from the `[#else]` branch, and the page Save bar is outside the Specificities branch | location | `marloParameters.ftl:195` (`[#else]`), `:52` (`div.buttons-content` at page level) | `60d057f8ea` | UI-004 needs extra guards — High | — |
| P-10 | Every token DD-7 names is defined | existence | `grep -o "\-\-marlo-[a-z0-9-]*:" marlo-redesign.css \| sort -u` includes `success-solid`, `warning`, `ink`, `border`, `border-strong`, `surface`, `surface-alt`, `surface-sunken`, `brand`, `brand-dark`, `radius-md`, `radius-lg`, `radius-xl`, `shadow-card`; the T01b/T01c rules also use `brand-tint` (`marlo-redesign.css:22`), `text` (`:28`) and `danger-solid` (`:92`), added to this row on 2026-12-16 after the T01c review | `60d057f8ea`; extra tokens `2b243e3151` | A token gap to raise (7-07) — Low | — |
| P-11 | The reference shapes live where §6.1 cites them | location | `marloInstitutions.css:163-197` (card), `:355-378` (btn variants); `projectPartners.css:818-860`, `projectPartners.ftl:164-180` (save bar) | `60d057f8ea` | The anatomy copied differs — Low | — |
| P-13 | *PTF Parameters* has one form (id `marloParameters`, no class), 2 Global Unit blocks, 1 `.buttons` and 1,707 named controls on the local instance | data-env | Live, local instance, 2026-12-16: `document.forms` → `marloParameters\|`; `.crpParameters` = 2; `.buttons` = 1; named controls = 1707 | `2b243e3151` | DD-10 placement or the AC-004 baseline changes — High | — |
| P-14 | The block head is a `div.blockTitle` opened by a click handler that toggles `opened` / `closed` and slides `next()` | location | `marloParameters.js:62-75` | `2b243e3151` | DD-9 key handler must hook elsewhere — High | — |
| P-15 | `marloParameters.js` reads no `.buttons` | consumer | `grep -c "\.buttons" marlo-web/src/main/webapp/global/js/superadmin/marloParameters.js` → 0 (the one bare "buttons" hit, line 320, is a comment about the filter chips) | `2b243e3151` | DD-10 breaks a reader — Low | — |
| P-16 | `MarloParametersTemplateParseTest` pins `index=crpParameter_index`, the section select, escaping and no `type="checkbox"` | consumer | `MarloParametersTemplateParseTest.java:123-203` | `2b243e3151` | T01c/T01d must keep those, and a new checkbox would fail the suite — Low | — |
| P-12 | `marlo-redesign.css` is loaded on both screens | data-env | Live stylesheet list on both pages: `global.css?20261123`, `marlo-redesign.css?20261203`, `superadmin.css?20261215-2` | `60d057f8ea` | The tokens would not resolve, and DD-7 fails — High | — |

## 10. Budget

| Measure | Estimate |
|---|---|
| Tasks | 6 (T01 sections screen; T02 specificity group cards; T01b sections fields; T01c *PTF Parameters* cards, tabs, rows and fields; T01d *PTF Parameters* save bar; T03 live verification + HITL). T01b, T01c and T01d were added by owner amendments on 2026-12-16 |
| LOC | ~960 (raised by the owner on 2026-12-16 at the T01d tripwire, 939 actual; ~850 at the T01c tripwire, 725 actual; ~700 with the *PTF Parameters* amendment: T01c ~200, T01d ~110; before: ~390, raised again by the owner on 2026-12-16 at the T01b tripwire, 387 actual; ~380 after the T01 tripwire; was ~260: CSS ~170, FTL ~35, JS ~30, properties 2, test ~25) |
| Review rounds | 12 (raised by the owner at the T01c tripwire; was 10: 6 used before the amendment, 2 each for T01c and T01d) |

Depth check: Standard (short) matches. The estimate is above a single-task Lite and well below a Full split.
