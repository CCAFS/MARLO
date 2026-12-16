# Redesign Components On The Specificity Screens — Tasks

**Spec ID:** CHG-SUPREDES-001
**Status:** Done (validated 2026-12-16)
**Owner:** IBD Team — Kenji Tanaka
**Last Updated:** 2026-12-16
**Implements design:** docs/specs/changes/superadmin-redesign-components/design.md
**Branching:** `feature/specificity-previews` (worktree `../MARLO-specificity-previews`), same QA cycle as CHG-SPECSECT-001
**Target merge:** staging, together with the three specs already on the branch

> **Answer first.** Six tasks, run in sequence (T01b, T01c and T01d added by owner amendments 2026-12-16):
>
> | Task | What it does |
> |---|---|
> | T01 | Sections screen: card, button variants, sticky save bar with save state |
> | T02 | Specificity groups shown as cards, with CSS only |
> | T01b | Sections screen inputs as §8.5 fields, CSS only (owner amendment 2026-12-16) |
> | T01c | *PTF Parameters*: Global Unit cards with a keyboard head, tabs, Settings / Roles rows, value fields and radios (owner amendment 2026-12-16) |
> | T01d | *PTF Parameters*: sticky save bar with save state in place of the floating Save (owner amendment 2026-12-16) |
> | T03 | Live verification and the owner's screen review |
>
> No task is `skip-eligible`.

## 1. Execution Context

| Item | Value |
|---|---|
| Worktree | `../MARLO-specificity-previews`; never switch branches in the main checkout |
| Local run | `mvn -o -pl marlo-web cargo:run` on `127.0.0.1:8080`, DB `zz_specprev` (never `run-marlo-java17.sh`) |
| **Concurrency** | Stop `cargo:run` before any Maven build or test; restart only for live checks (CLAUDE.md *Concurrency*) |
| Build gate | `rm -rf marlo-web/target/classes marlo-web/target/test-classes marlo-data/target/classes marlo-web/target/generated-sources marlo-web/target/generated-test-sources marlo-web/target/maven-status marlo-data/target/maven-status && mvn -o -pl marlo-data,marlo-web -am install`; expect a full `Compiling` count per module (marlo-data ~2400, marlo-web ~1040, per CLAUDE.md) and 0 failures; quote the counts as run |
| Cache-bust | today's first bump is `?20261216`; a second bump the same day uses `-1`, `-2` |

## 2. Pre-flight Checklist (Leader, before T01, cargo running at `60d057f8ea`)

- [x] **Markup baseline (AC-004).** On `marloParameters.do`, save `outerHTML` for each of these, normalized for
      session tokens:
      - the Settings pane and the Roles pane of both Global Unit blocks;
      - the page-level `div.buttons`.

      Save it to `probes/baseline-other-tabs.html`. The templates are unchanged since `cc197acb36`, because the
      commits after it touch only `docs/`.
- [x] **DB baseline (AC-005).** Record hashes of `parameter_sections`, `parameters.(id, section_id)`,
      `custom_parameters.(id, value, is_active)` and the history row count. Do the same after one scripted catalog
      save and one scripted parameters save with a reassignment, so T03 can repeat the same two saves and compare.
- [x] **Geometry baseline.** On both screens at 1280×800 and 1024 wide, read `scrollWidth − clientWidth` before any
      change. A non-zero baseline is reported; the AC then asserts "no increase".

## 3. Tasks

### CHG-SUPREDES-001-T01 — Sections screen: card, button variants, save bar with state

- **Status:** [x] · **Size:** M · **Depends on:** Pre-flight
- **Requirements:** UI-001 (all clauses), UI-002 (all clauses), NF-001, NF-002, NF-004, NF-005 (sections FTL)
- **Design:** §6.1, §7, DD-1, DD-2, DD-3, DD-5, DD-6, DD-7; Premise Ledger P-1…P-5, P-10, P-11
- **Scope:**
  - `specificitySections.ftl`:
    - wrap the head, help text and `ul.spsec-list` in card head and body elements (DD-5);
    - add `spsec-btn spsec-btn--primary` to `spsec-add` and drop `button-blue` from it;
    - add `spsec-btn spsec-btn--ghost` to `spsec-up` and `spsec-down`;
    - replace `div.buttons > div.buttons-content` with `div.spsec-saveBar` as a direct child of the form, holding a
      state element (dot + text, `data-spsec-save-state`) and the unchanged Save control (`name="save"`,
      `cssClass="button-save"`);
    - bump the CSS and JS params.
  - `superadmin.css`: the card and the button variants under `.specificitySections`; the save bar and its state under `.specificitySectionsForm` (the bar sits outside the `.specificitySections` box; owner amendment 2026-12-16).
    Use tokens only (DD-7), a `:focus-visible` ring on every restyled control, and `prefers-reduced-motion` for any
    transition. Reset `global.css` `.button-save` / button rules at class weight (7-09).
  - `specificitySections.js`: the save state is clean at init. It turns dirty on `input` in `sections[*].name` or
    `sections[*].description`, and after a move, a toggle or an add. Announce once per transition through
    `.spsec-live`. Keep every existing handler and hook.
  - `global.properties`: `specificitySections.saveState.clean=No unsaved changes`,
    `specificitySections.saveState.dirty=Unsaved changes`.
  - `SpecificitySectionsTemplateParseTest`: add assertions over the real template file for:
    - every hook of P-5;
    - `name="save"` together with `button-save`;
    - the save bar is not inside an element with class `buttons`;
    - the live region is present;
    - the two i18n keys are referenced.

    The parse and escape tests stay.
  - Design route: `load impeccable-bridge → design-routing.md; playbook layout; ENV-2; mode Operate; polish light;
    motion none; platform mwg, pin default`.
- **Tests:** the updated `SpecificitySectionsTemplateParseTest`, plus the full suite with `-am`.
- **Falsifier:**
  - remove `button-save` from the Save control → the save-hook assertion fails;
  - wrap `div.spsec-saveBar` in `div.buttons` → the "not inside `.buttons`" assertion fails;
  - drop `spsec-up` from the up button → the hook assertion fails;
  - delete the `input` dirty trigger → T03's live state check stays *No unsaved changes* after a rename (red, in T03).
- **Red run:** `predicted — greenfield artifact (observed in T01)`. The assertions are new. Quote each red verbatim in
  `execution.md`, then restore and check `cmp`.
- **Disqualifier:** the template assertions prove presence only. They cannot prove that a move, a toggle, an add, the
  state change or the stickiness works, so behaviour is proven live in T03. A colour literal or a `--x:` declaration
  in the diff disqualifies the task: `git diff -U0 -- '*.css' | grep -E '^\+.*(#[0-9a-fA-F]{3,8}\b|rgba?\(|--[a-z-]+:)'`
  must return 0 lines.
- **Consumers:**
  - `specificitySections.js` (P-5);
  - `global.js:168-203` and `:518` (P-1, P-2; read-only, not edited);
  - `SpecificitySectionsTemplateParseTest`.

  `grep -rn "spec-group\|spsec-\|button-save\|buttons-content" marlo-web/src/test` returned 0 at `60d057f8ea`, so
  the only test consumer is the one this task edits.
- **Review:** `full`. Override (b): it touches DOM hooks and a selector other code reads.
- **Skills:** `impeccable-bridge`, `marlo-verify`
- **Done when:**
  - wiped-classes build exit 0 with the full counts, the suite 0 failures (counts quoted);
  - the Checkstyle delta on the test file is 0;
  - the literal grep returns 0;
  - every new selector in the diff starts with `.specificitySections` or `.specificitySectionsForm` (the grep pattern below matches both)
    (`git diff -U0 -- marlo-web/src/main/webapp/global/css/superadmin/superadmin.css | grep -E '^\+[^ /*@}].*\{' | grep -v '\.specificitySections'`
    returns 0);
  - `cache-bust-check.sh` ok line quoted;
  - the i18n lines are reviewed;
  - the reds are quoted;
  - the completion report names the playbook run, `polish light` and its result, `finish review: not run (AKILI
    execute)`, the skill source and the engine state.

### CHG-SUPREDES-001-T02 — Specificity groups as cards

- **Status:** [x] · **Size:** S · **Depends on:** T01 (shared `superadmin.css`; run in sequence)
- **Requirements:** UI-003 (all clauses), UI-004 (all clauses, as written before the 2026-12-16 amendment), NF-001, NF-002, NF-005 (parameters FTL)
- **Design:** §6.2, DD-4, DD-7; P-6, P-8, P-9, P-10
- **Scope:**
  - `superadmin.css`, under `.crpParameters` only:
    - restyle `.spec-group` as a card (border, radius, card shadow, surface);
    - `.spec-group-title` as the card head (bottom border, `--marlo-surface-alt`);
    - `.spec-group-body` as the card body;
    - a margin between the cards.

    A collapsed group shows only its head.
  - `marloParameters.ftl`: the CSS cache-bust param only. **No markup change** (DD-4).
  - Design route: `load impeccable-bridge → design-routing.md; playbook layout; ENV-2; mode Operate; polish light;
    motion none; platform mwg, pin default`.
- **Tests:** `MarloParametersTemplateParseTest` runs unchanged and must stay green.
- **Falsifier:**
  - a rule selector without `.crpParameters` → the namespace grep (as in T01, with `.crpParameters`) returns ≥ 1;
  - a hex literal → the literal grep returns ≥ 1;
  - any change in `marloParameters.ftl` other than the `superadmin.css?` param →
    `git diff -U0 -- '*marloParameters.ftl' | grep -E '^[+-][^+-]' | grep -v 'superadmin.css?'` returns ≥ 1.
- **Red run:** `predicted — greenfield artifact (observed in T02)`. Apply each mutation to the post-change files, quote
  the non-zero grep, then restore.
- **Disqualifier:** the greps show where the rules apply, not how the page looks. The card look, the counts, the
  filter behaviour and the unchanged Settings/Roles markup are proven live in T03. A walkthrough run before this
  task's CSS is deployed is no evidence.
- **Consumers:**
  - `marloParameters.js:52,135,173,178,360,579` (P-6);
  - `probes/t09-filter-walkthrough.js:66,269,298-303` (P-6);
  - `MarloParametersTemplateParseTest`.

  None of them is edited.
- **Review:** `checklist`. CSS-only, and the hooks are unchanged.
- **Skills:** `impeccable-bridge`, `marlo-verify`
- **Done when:**
  - the build and suite are green (counts quoted);
  - the three greps return 0 on the real diff, and each falsifier red is quoted;
  - `cache-bust-check.sh` ok;
  - the completion report carries the design-route evidence line as in T01.

### CHG-SUPREDES-001-T01b — Sections screen: inputs as §8.5 fields (owner amendment 2026-12-16)

- **Status:** [x] · **Size:** S · **Depends on:** T01, T02
- **Requirements:** UI-001 (the field sentence and the field AND / MUST clauses, amended 2026-12-16), NF-001, NF-002
- **Design:** §6.1 *Fields* row, DD-8, DD-7
- **Scope:**
  - `superadmin.css`, under `.specificitySections` only: restyle `.spsec-code-input`, `.spsec-name-input` and
    `.spsec-desc-input` to the §8.5 Field (`.prq-input` / `.prq-textarea`, `marloInstitutions.css:323-350`), rebuilt
    on tokens:
    - height 36px for code and name; the description keeps `rows="2"` and `resize: vertical`;
    - `--marlo-radius-md`, `1px solid var(--marlo-border-strong)`, `--marlo-surface`, `--marlo-ink`, 13.5px,
      `box-shadow: none`, at class weight over the Bootstrap `.form-control` rules;
    - focus: `--marlo-brand` border; `:focus-visible` the 2px ring as on the other restyled controls. The
      `.prq-input:focus` `rgba(...)` glow is **not** copied (NF-001: no colour literal);
    - the readonly stored code keeps `--marlo-surface-alt`; the inactive row keeps its muted look;
    - a field the server marked in error (the class or wrapper the `customForm` macro renders for a field error —
      read it in `forms.ftl` before writing the selector) gets `--marlo-danger-solid` as its border.
  - `specificitySections.ftl`: the `superadmin.css` cache-bust param only, to `?20261216-2`. **No markup change.**
  - Design route: `load impeccable-bridge → design-routing.md; playbook layout; ENV-2; mode Operate; polish light;
    motion none; platform mwg, pin default`.
- **Tests:** `SpecificitySectionsTemplateParseTest` runs unchanged and stays green; the full suite with `-am`.
- **Falsifier:**
  - a rule selector without `.specificitySections` → the T01 namespace grep returns ≥ 1;
  - an `rgba(` or hex literal → the T01 literal grep returns ≥ 1;
  - any change in `specificitySections.ftl` other than the `superadmin.css?` param →
    `git diff -U0 -- '*specificitySections.ftl' | grep -E '^[+-][^+-]' | grep -v 'superadmin.css?'` returns ≥ 1.
- **Red run:** apply each mutation to the post-change files, quote the non-zero grep, then restore.
- **Disqualifier:** the greps prove scope, not the look. Field height, border, focus ring, the readonly and error
  states and the absence of overflow are proven live in T03 (repeated for these fields).
- **Consumers:** `specificitySections.js` (finds the inputs by `spsec-name-input` / `spsec-desc-input`, DD-3);
  `SpecificitySectionsTemplateParseTest`. None of them is edited.
- **Review:** `checklist`. CSS-only, hooks unchanged.
- **Skills:** `impeccable-bridge`, `marlo-verify`
- **Done when:**
  - the build and suite are green (counts quoted);
  - the three greps return 0 on the real diff, and each falsifier red is quoted;
  - `cache-bust-check.sh` ok for `specificitySections.ftl` (NF-005 as amended);
  - the completion report carries the design-route evidence line.

### CHG-SUPREDES-001-T01c — *PTF Parameters*: cards, tabs, rows and value fields (owner amendment 2026-12-16)

- **Status:** [x] · **Size:** M · **Depends on:** T01b
- **Requirements:** UI-004 (as amended 2026-12-16: card, keyboard head, tabs, rows, fields, radios; BUT posted field
  set unchanged; MUST hooks kept), UI-005, NF-001, NF-002, NF-005
- **Design:** §6.3 rows *Global Unit card*, *Tabs*, *Settings / Roles rows*, *Value fields*, *Yes/No radios*; DD-9,
  DD-8, DD-7; §7 *Position-bound rows*
- **Scope:**
  - `superadmin.css`, under `.crpParameters` only: the Global Unit card (head on `--marlo-surface-alt`, the legacy
    `<hr />` in the body hidden), the tabs, the Settings / Roles table rows, the value inputs and role selects
    (`parameterValue`, the §6.1 *Fields* treatment), the Yes/No radios as a segmented pair, `:focus-visible` rings,
    the danger border after a server field error. Tokens only. The value controls in the Specificities rows get
    the same look (the value cell is shared by `parameterMacro`).
  - `marloParameters.ftl`: on `div.blockTitle` add `tabindex="0"`, `role="button"`, `aria-expanded` (`false` on
    load, matching `closed`) and `aria-controls` pointing at an id added to its `div.blockContent`. Nothing else in
    the markup changes; no control is added, removed or reordered. The `superadmin.css` and `marloParameters.js`
    cache-bust params bumped (today's date with the next `-N`).
  - `marloParameters.js`: Enter and Space on a focused `.blockTitle` run the existing click behaviour (no copy of
    it); `aria-expanded` follows `opened` / `closed` on every head the handler touches (it closes the others).
  - `MarloParametersTemplateParseTest`: assert the head attributes and that `index=crpParameter_index` still holds
    (existing assertion stays).
  - Design route: `load impeccable-bridge → design-routing.md; playbook layout; ENV-2; mode Operate; polish light;
    motion none; platform mwg, pin default`.
- **Tests:** `MarloParametersTemplateParseTest` (updated) and the full suite with `-am`; `SpecificitySectionsTemplateParseTest` unchanged.
- **Falsifier:**
  - a rule selector without `.crpParameters` → the namespace grep returns ≥ 1;
  - an `rgba(` or hex literal → the literal grep returns ≥ 1;
  - a control added or moved in the form → the posted-field-set hash differs from the baseline `12e6e2b231d0d6e1`
    (1,707 named controls, recorded live on 2026-12-16 at `2b243e3151` + T01b; the FTL then differed from
    `cc197acb36` only in a CSS cache-bust param) — checked live by the Leader in T03 AC-004;
  - the head attribute assertion removed from the template (`aria-expanded` dropped) → the updated parse test fails.
- **Red run:** apply the two grep mutations and the template mutation to the post-change files, quote each red,
  then restore.
- **Disqualifier:** the greps and the parse test prove scope and hooks, not the look or the field order. The field
  set hash, keyboard on the head, focus rings, overflow at 1280 and 1024 and the look are proven live in T03.
- **Consumers:** `marloParameters.js` (`blockTitle`, `blockContent`, `opened` / `closed`, `parametersTable`, the
  DataTables init, every `spec-*` hook); `probes/t09-filter-walkthrough.js`; `MarloParametersTemplateParseTest`;
  `global.js` (`button-save`, `.buttons`, untouched here). Run the parse tests and the full suite.
- **Review:** `checklist` (override b applies: DOM hooks and attributes → conformance review)
- **Skills:** `impeccable-bridge`, `marlo-verify`
- **Done when:**
  - the build and suite are green (counts quoted);
  - the greps return 0 on the real diff and each falsifier red is quoted;
  - `cache-bust-check.sh` ok for `marloParameters.ftl`;
  - the completion report carries the design-route evidence line.

### CHG-SUPREDES-001-T01d — *PTF Parameters*: sticky save bar with save state (owner amendment 2026-12-16)

- **Status:** [x] · **Size:** S · **Depends on:** T01c
- **Requirements:** UI-006 (clauses: clean on load; dirty on radio, text value, role select, section change;
  announced; BUT never dirty on search, chips, switch, expand / collapse, tab, sort; clean after save + reload;
  BUT no second floating save; MUST `name="save"`, `button-save`, in the main form), NF-001, NF-002, NF-004, NF-005
- **Design:** §6.3 rows *Save bar*, *Save state*; DD-10, DD-3, DD-2; §7
- **Scope:**
  - `marloParameters.ftl`: the form gets `cssClass="crpParametersForm"`; `div.buttons` is replaced by
    `div.crpp-saveBar` (state span with `data-text-clean` / `data-text-dirty`, dot, text, a `crpp-live` polite
    status region, and the existing Save submit, unchanged, still the last control of the form); cache-bust params.
  - `superadmin.css`, under `.crpParametersForm`: the bar, copying the `spsec-saveBar` anatomy and tokens (§6.1).
  - `marloParameters.js`: the save state per DD-3 / DD-10 — a whitelist of `change` / `input` events from controls
    with a `name` and from `.spec-section-select`; one announcement per transition.
  - `global.properties`: `marloParameters.saveState.clean=No unsaved changes`,
    `marloParameters.saveState.dirty=Unsaved changes`.
  - `MarloParametersTemplateParseTest`: the bar exists, is not inside `.buttons`, the Save keeps `name="save"` and
    `button-save`, the two keys exist.
- **Tests:** the parse test (updated) and the full suite with `-am`.
- **Falsifier:**
  - the Save moved back inside a `div.buttons` → the parse assertion fails;
  - a bar selector without `.crpParametersForm` → the namespace grep returns ≥ 1;
  - the event whitelist widened to every `input` (the search box included) → typing in the search turns the state
    dirty, observed live in T03 AC-009 (red).
- **Red run:** apply the first two mutations to the post-change files, quote each red, then restore; the third is
  run live in T03.
- **Disqualifier:** the parse test proves markup, not behaviour; the state transitions, the announcement, the
  single save control and the save itself are proven live in T03 AC-009 and AC-005.
- **Consumers:** `global.js` (`.buttons` float, `button-save` overlay); `marloParameters.js`;
  `MarloParametersTemplateParseTest`; `probes/t09-filter-walkthrough.js` (must still pass).
- **Review:** `checklist` (override b applies → conformance review)
- **Skills:** `impeccable-bridge`, `marlo-verify`
- **Done when:**
  - the build and suite are green (counts quoted);
  - the greps return 0, the parse falsifier red is quoted;
  - `cache-bust-check.sh` ok for `marloParameters.ftl`; the two i18n lines reviewed;
  - the completion report carries the design-route evidence line.

### CHG-SUPREDES-001-T03 — Live verification (HITL)

- **Status:** [x] · **Size:** M · **Depends on:** T01, T02, T01b, T01c, T01d
- **Requirements:** AC-001…AC-009, clause by clause (re-run in full after T01c and T01d; the first runs' evidence for
  the sections screen stands where T01c / T01d cannot affect it, and the probe says which)
- **Design:** §6, §7
- **Scope:** on `127.0.0.1:8080`, after a build at the branch head, the Leader runs:
  - **AC-001:** the card and the variants render. Hooks work: move up/down (the ends are disabled and focus is kept),
    toggle, add a row.
  - **AC-002:** the state reads clean on load. It turns dirty after each of the 4 edit kinds, each starting from a
    fresh load, and is clean again after save + reload. One save control only: no `positionFixedBot` element
    appears while scrolling (`document.querySelectorAll('.positionFixedBot').length` = 0 at the bottom). Save posts.
    The loading overlay shows.
  - **AC-003:** every group is a card. Order and counts are unchanged. `t09-filter-walkthrough.js` passes in full.
  - **AC-004 (amended 2026-12-16):** the posted field set of the *PTF Parameters* form (ordered `name`, type,
    value / checked of every named, enabled control) hashes to the baseline `12e6e2b231d0d6e1` (1,707 controls) on
    the same DB state; the Global Unit cards, the keyboard head (Enter, Space, `aria-expanded`), the tabs, the rows,
    the value fields and the radios render on tokens; a field the server marks in error shows the danger border.
  - **AC-009:** *PTF Parameters* state clean on load; dirty after a radio, a text value, a role select and a section
    change (each from a fresh load); still clean after search, a chip, the switch, expand / collapse, a tab change
    and a sort; clean after save + reload; no `positionFixedBot`; the overlay shows; the walkthrough passes.
  - **AC-005:** the Pre-flight's two scripted saves repeated give the same DB end-state hashes. One refusal (a blank
    name) persists nothing.
  - **AC-006:** the literal and namespace greps over the whole spec diff.
  - **AC-007:**
    - keyboard path on both screens;
    - a 2 px `:focus-visible` ring on every restyled control (computed `outline`);
    - `scrollWidth − clientWidth` no greater than the Pre-flight baseline at 1280×800 and 1024 wide;
    - scrolled to the end, the save bar's rect does not overlap the last row's rect.
  - **AC-008:** cache-bust ok, and the i18n lines reviewed.
  - **Screenshots:** both screens at 1280×800 and 1024, kept in session scratch, not committed (they show the
    session header).
  - **Evidence:** `probes/t03-live-verification.md`, scrubbed.
- **Tests:** as listed. The Reviewer opens every screenshot and reports anything visible beyond the claim
 .
- **Falsifier:** each AC carries its negative clause; a run with no observed refusal fails this task. The T01
  JS falsifier (delete the `input` trigger) is applied once at the HTTP/DOM layer: unbind that handler in the page,
  rename a section, and observe the state stay clean (red).
- **Red run:** n/a. This is a verification task with no code.
- **Disqualifier:**
  - geometry read from class names instead of rects;
  - a save clicked before the page JS has initialised;
  - a baseline not taken at `60d057f8ea`;
  - fonts not loaded at capture time (`document.fonts.status` ≠ `loaded`).
- **Consumers:** n/a.
- **Review:** `checklist`
- **Skills:** `marlo-verify`, `impeccable-bridge`
- **Done when:**
  - every AC row has its evidence in the probe file;
  - the owner sees both live screens at the HITL pause and approves.

## 4. Dependency Graph

```
Pre-flight ── T01 ── T02 ── T01b ── T01c ── T01d ── T03
```

Run in sequence: T01 and T02 share `superadmin.css`, and CLAUDE.md allows one AKILI session per checkout.

## 5. Coverage (clause level)

| Clause | Task |
|---|---|
| UI-001: card; primary add; ghost move | T01, live T03 AC-001 |
| UI-001 (amended): fields as §8.5 Field; readonly and error states; `customForm` markup unchanged | T01b; live T03 AC-001, AC-007 |
| UI-001 BUT: labels, keyboard order, disabled ends, kept focus unchanged | T03 AC-001, AC-007 |
| UI-001 MUST: hooks kept (`spsec-*`, template id, `sections[i].*` names) | T01 assertions; T03 AC-001 |
| UI-002: sticky bar, clean on load, dirty on 4 kinds, announced, clean after reload | T01; T03 AC-002 |
| UI-002 BUT: no second floating save | T01 assertion (not inside `.buttons`); T03 AC-002 |
| UI-002 MUST: `name="save"` in the first form, posts as today | T01 assertion; T03 AC-002, AC-005 |
| UI-003: groups are cards, order and counts unchanged | T02; T03 AC-003 |
| UI-003 BUT: filter bar, rows, select, chips, preview unchanged | T02 (no FTL change); T03 AC-003 |
| UI-003 MUST: `marloParameters.js` / walkthrough hooks kept | T02; T03 AC-003 (walkthrough) |
| UI-004 (amended): Global Unit card, keyboard head, tabs, rows, value fields, radios on tokens | T01c; T03 AC-004, AC-007 |
| UI-004 BUT: posted field set unchanged (name, type, value, position) | T01c (no control added or moved); T03 AC-004 hash |
| UI-004 MUST: script, DataTables and `spec-*` hooks kept | T01c parse test; T03 AC-003 walkthrough, AC-004 |
| UI-006: sticky bar, clean on load, dirty on 4 value kinds, announced, clean after reload | T01d; T03 AC-009 |
| UI-006 BUT: not dirty on search, chips, switch, expand/collapse, tab, sort; no second floating save | T01d whitelist; T03 AC-009 |
| UI-006 MUST: `name="save"`, `button-save`, main form | T01d parse test; T03 AC-009, AC-005 |
| UI-005 + BUT: same persistence, refusals, permissions; no posted field changed | T03 AC-005; T01 keeps names |
| NF-001 … NF-005 | T01/T02 greps and checks; T03 AC-006…AC-008 |

## 6. Estimates

| Measure | Value |
|---|---|
| LOC | ~960 (raised by the owner at the T01d tripwire, 939 actual; ~850 at the T01c tripwire, 725 actual; ~700 with the owner amendment 2026-12-16, *PTF Parameters*: T01c ~200, T01d ~110; before: ~390, raised again by the owner on 2026-12-16 at the T01b tripwire, 387 actual; ~380 after the T01 tripwire; was ~260: CSS ~170, FTL ~35, JS ~30, properties 2, test ~25) |
| Review rounds | 12 |
| PR strategy | Single PR together with the branch's three specs (one QA cycle). Around 960 LOC after the amendment |
