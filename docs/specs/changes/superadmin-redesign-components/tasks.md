# Redesign Components On The Specificity Screens — Tasks

**Spec ID:** CHG-SUPREDES-001
**Status:** Draft
**Owner:** IBD Team — Kenji Tanaka
**Last Updated:** 2026-12-16
**Implements design:** docs/specs/changes/superadmin-redesign-components/design.md
**Branching:** `feature/specificity-previews` (worktree `../MARLO-specificity-previews`), same QA cycle as CHG-SPECSECT-001
**Target merge:** staging, together with the three specs already on the branch

> **Answer first.** Three tasks, run in sequence:
>
> | Task | What it does |
> |---|---|
> | T01 | Sections screen: card, button variants, sticky save bar with save state |
> | T02 | Specificity groups shown as cards, with CSS only |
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

- [ ] **Markup baseline (AC-004).** On `marloParameters.do`, save `outerHTML` for each of these, normalized for
      session tokens:
      - the Settings pane and the Roles pane of both Global Unit blocks;
      - the page-level `div.buttons`.

      Save it to `probes/baseline-other-tabs.html`. The templates are unchanged since `cc197acb36`, because the
      commits after it touch only `docs/`.
- [ ] **DB baseline (AC-005).** Record hashes of `parameter_sections`, `parameters.(id, section_id)`,
      `custom_parameters.(id, value, is_active)` and the history row count. Do the same after one scripted catalog
      save and one scripted parameters save with a reassignment, so T03 can repeat the same two saves and compare.
- [ ] **Geometry baseline.** On both screens at 1280×800 and 1024 wide, read `scrollWidth − clientWidth` before any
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

- **Status:** [ ] · **Size:** S · **Depends on:** T01 (shared `superadmin.css`; run in sequence)
- **Requirements:** UI-003 (all clauses), UI-004 (all clauses), NF-001, NF-002, NF-005 (parameters FTL)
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

### CHG-SUPREDES-001-T03 — Live verification (HITL)

- **Status:** [ ] · **Size:** M · **Depends on:** T01, T02
- **Requirements:** AC-001…AC-008, clause by clause
- **Design:** §6, §7
- **Scope:** on `127.0.0.1:8080`, after a build at the branch head, the Leader runs:
  - **AC-001:** the card and the variants render. Hooks work: move up/down (the ends are disabled and focus is kept),
    toggle, add a row.
  - **AC-002:** the state reads clean on load. It turns dirty after each of the 4 edit kinds, each starting from a
    fresh load, and is clean again after save + reload. One save control only: no `positionFixedBot` element
    appears while scrolling (`document.querySelectorAll('.positionFixedBot').length` = 0 at the bottom). Save posts.
    The loading overlay shows.
  - **AC-003:** every group is a card. Order and counts are unchanged. `t09-filter-walkthrough.js` passes in full.
  - **AC-004:** the Settings / Roles panes and the page `div.buttons` `outerHTML`, normalized, are identical to
    `probes/baseline-other-tabs.html`.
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
Pre-flight ── T01 ── T02 ── T03
```

Run in sequence: T01 and T02 share `superadmin.css`, and CLAUDE.md allows one AKILI session per checkout.

## 5. Coverage (clause level)

| Clause | Task |
|---|---|
| UI-001: card; primary add; ghost move | T01, live T03 AC-001 |
| UI-001 BUT: labels, keyboard order, disabled ends, kept focus unchanged | T03 AC-001, AC-007 |
| UI-001 MUST: hooks kept (`spsec-*`, template id, `sections[i].*` names) | T01 assertions; T03 AC-001 |
| UI-002: sticky bar, clean on load, dirty on 4 kinds, announced, clean after reload | T01; T03 AC-002 |
| UI-002 BUT: no second floating save | T01 assertion (not inside `.buttons`); T03 AC-002 |
| UI-002 MUST: `name="save"` in the first form, posts as today | T01 assertion; T03 AC-002, AC-005 |
| UI-003: groups are cards, order and counts unchanged | T02; T03 AC-003 |
| UI-003 BUT: filter bar, rows, select, chips, preview unchanged | T02 (no FTL change); T03 AC-003 |
| UI-003 MUST: `marloParameters.js` / walkthrough hooks kept | T02; T03 AC-003 (walkthrough) |
| UI-004 + BUT: Settings, Roles, page Save bar identical; no rule outside the Specificities branch | T02 FTL-diff grep; T03 AC-004 |
| UI-005 + BUT: same persistence, refusals, permissions; no posted field changed | T03 AC-005; T01 keeps names |
| NF-001 … NF-005 | T01/T02 greps and checks; T03 AC-006…AC-008 |

## 6. Estimates

| Measure | Value |
|---|---|
| LOC | ~380 (raised by the owner on 2026-12-16 at the T01 tripwire; was ~260: CSS ~170, FTL ~35, JS ~30, properties 2, test ~25) |
| Review rounds | 6 |
| PR strategy | Single PR together with the branch's three specs (one QA cycle). The change is under 400 LOC |
