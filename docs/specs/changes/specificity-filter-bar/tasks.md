# Specificity Filter Bar — Tasks

**Spec ID:** CHG-SPECFILT-001
**Status:** Approved (2026-12-17)
**Last Updated:** 2026-12-17
**Implements design:** docs/specs/changes/specificity-filter-bar/design.md
**Branching:** `feature/specificity-previews` (worktree `../MARLO-specificity-previews`), same QA cycle as the five
archived specs on the branch
**Target merge:** dev, then staging, with the rest of the branch

> **Answer first.** Two tasks in sequence: T01 takes the form-hash baseline, then builds the bar and its test; T02
> verifies it live in Chrome and stops at a HITL pause for the owner's visual check.

## 1. Execution Context

| Item | Value |
|---|---|
| Local run | Cargo from this worktree only after `mvn -q -o -pl marlo-web -am package -DskipTests`; never `scripts/run-marlo-java17.sh`; stop our own cargo by PID; no build while cargo runs |
| Login | `http://127.0.0.1:8080/marlo-web/` (the instance's `baseUrl` host); local test account read from the local credentials file, never printed |
| Baseline | Form hash and control count measured in T01 step 1 (P-8); the archived `f39d3699b5c9db3b` / 1,707 is not the baseline |
| Serializer | archived CHG-SPECSIMP-001 `execution.md` (the FN-008 serializer) |
| Cache-busting | Today `marloParameters.js?20261216-6`, `superadmin.css?20261216-7` (P-7); the bump is `?20261217` (first edit of the day) |

## 2. Tasks

### CHG-SPECFILT-001-T01 — Baseline, then the two-row bar

- **Status:** [x] · **Size:** M · **Depends on:** none
- **Requirements:** FN-001 (all clauses), FN-002 (all clauses), FN-003 (all clauses), FN-004 (all clauses), FN-005,
  FN-006 (BUT: no named control, no re-index — structural half), NF-001 to NF-006
- **Design:** Architecture Overview, Frontend / UX Component Architecture, DD-1 to DD-6, P-1 to P-8
- **Scope:**
  1. **Pre-flight (P-8, first step, before any edit):** on the instance still running `3f66a59bda`, fresh load of
     PTF Parameters, run the serializer, record hash and control count in `execution.md`. Then stop that cargo by PID.
  2. `marloParameters.ftl` (block `:145–177`): row 1 = search, switch, `spec-filter-end` group (count
     `spec-filter-count`, Clear all, Expand all, Collapse all, separators `aria-hidden`); row 2 = label
     `spec-filterbar-sections-label` + the existing `spec-filter-sections` group; each chip gets
     `<svg class="spec-chip-check" aria-hidden="true">`; a `spec-filter-divider` (`aria-hidden`) after "All sections";
     the `spec-filter-summary` live region keeps `aria-live="polite"` and `spec-filter-announce`, its visible
     summary text is removed; Clear all keeps `spec-filter-clear` and is rendered `hidden`. Keep every class in DD-1.
     Bump the two references to `?20261217`.
  3. `marloParameters.js`: on every apply write the visible count from the new pattern; write the full summary text
     (`buildSpecificitySummary`) to `.spec-filter-announce` while a filter is active, the count when the last one goes
     (today's rule); toggle Clear all `hidden` by `filterActive`; set `aria-disabled="true"` on unpressed section chips
     whose count is 0 and remove it otherwise; return early in `onSpecificityFilterChange` for an `aria-disabled`
     chip. Never disable "All sections".
  4. `superadmin.css`: replace the bar rules (`:396–565`) and the chip base (`:733`) per the design table; tokens
     only, scoped under `.crpParameters`; brand focus ring on chips, switch and link buttons.
  5. `global.properties`: `marloParameters.filter.sectionLabel=Section`,
     `marloParameters.filter.showing=Showing {0} of {1}`.
  6. `docs/specs/domain/parameters/agent-context.md`: one line on the bar layout and the zero-count rule.
  7. `MarloParametersTemplateParseTest`: one new test — the template holds `spec-filter-count`,
     `spec-filterbar-sections-label`, a `spec-chip-check` with `aria-hidden="true"`, a `spec-filter-divider`, no
     `spec-filter-summary-text`, and Clear all rendered `hidden` outside `spec-filter-summary`; the key test keeps
     finding ≥ 8 `marloParameters.filter.*` keys.
  - `Design route: load impeccable-bridge → design-routing.md; playbook layout; ENV-2; mode Operate; polish light;
    motion none; platform mwg, pin default`
- **Tests:** `MarloParametersTemplateParseTest` (one new test, existing ones green); the full suite.
- **Falsifier:**
  1. Leave `spec-filter-summary-text` in the template → the new test fails on "no visible summary text".
  2. Drop `aria-hidden` from the check icon → the new test fails on the icon assertion.
  3. Remove the early return for `aria-disabled` → the parse test stays green (it cannot see JS); T02 AC-003 goes red.
- **Red run:** observed at `3f66a59bda`: `grep -c` in `marloParameters.ftl` → `spec-chip-check` 0, `spec-filter-count`
  0, `spec-filter-divider` 0, `spec-filterbar-sections-label` 0, `spec-filter-summary-text` 1; keys
  `marloParameters.filter.showing` / `.sectionLabel` 0. The Implementer quotes the new test's assertion message of
  that red in `execution.md` before the change.
- **Disqualifier:** a green parse test proves markup presence only. It cannot show chip size, alignment, bar height,
  the zero-count guard, the announcement or the hash; those are T02's. A red from template loading, not from the
  assertion, is not the red run. A hash taken after any T01 code is deployed is not the baseline.
- **Consumers:** `MarloParametersTemplateParseTest.java:259–298` (P-5); the filter script readers of P-2; the base
  `.spec-chip` rule (P-4).
- **Review:** checklist — markup, CSS and one guard in an existing handler; the live behaviour is gated by T02.
- **Done criteria:** baseline hash and count recorded; compile (wiped classes), full suite with `-am`, Checkstyle
  delta 0 on the test file, i18n lines reviewed, cache-bust script ok line quoted; red and green of the new test
  quoted; falsifiers 1 and 2 executed and reverted.
- **Skills:** `impeccable-bridge`, `marlo-verify`, `marlo-commit`.

### CHG-SPECFILT-001-T02 — Live verification and owner check

- **Status:** [ ] · **Size:** S · **Depends on:** T01
- **Requirements:** FN-001 to FN-006 (live halves), NF-003, NF-006; AC-001 to AC-007
- **Design:** Frontend / UX Component Architecture, DD-2 to DD-6
- **Scope:** package, start cargo from the worktree, log in on `127.0.0.1:8080`, open the AICCRA Specificities tab
  and measure in Chrome, writing `probes/t02-live-verification.md` (no credentials, no personal paths):
  1. AC-001: at 1061 px and 640 px, the `left` of the first chip of each chip line is equal; the end group's items
     share one `top`; Expand/Collapse computed `border-style` is `none`.
  2. AC-002: chip `getBoundingClientRect().height` ≥ 24; press Projects + Innovations → two visible check icons,
     `aria-pressed` true on both, false on "All sections".
  3. AC-003: turn on *Only enabled*; the 0 chip has `aria-disabled="true"`, keeps tab order, and click / Enter leave
     the state and the fragment unchanged; press a chip, then make its count 0 by search → it stays enabled and
     unpresses on click.
  4. AC-004: count text before and after filtering; Clear all `hidden` with no filter; live-region text after one
     change contains the filter names and the count once; `document.activeElement` after Clear all is the search.
  5. AC-005: bar height with and without a filter at 1061 px, equal within 1 px.
  6. AC-006: serializer on a fresh load → equal to T01's baseline.
  7. NF-006: a section + switch + search filter, reload with the fragment → the same state; Expand/Collapse work.
  8. Screenshots at both widths for the owner; then **HITL pause**: owner compares with the mockup.
- **Tests:** none new; the probe file is the evidence.
- **Falsifier:** (a) run step 3 with T01's guard removed → the 0 chip becomes pressed and the list empties (red);
  (b) step 5 on the pre-change build reads 130 vs 170 px (observed 2026-12-17) → unequal (red).
- **Red run:** (b) observed on the running branch at `3f66a59bda`: ~130 px without and 170 px with a filter
  (2026-12-17, AICCRA, 1061 px).
- **Disqualifier:** measurements taken before the page's script has initialised, or on a cached CSS (check the
  `?20261217` reference in the network panel), are not evidence. A hash taken on a page where a value was edited is
  not a fresh load.
- **Consumers:** none beyond T01's.
- **Review:** full — live evidence feeds the HITL decision.
- **Done criteria:** every step's reading in the probe file; owner approval recorded in `execution.md`; cargo stopped
  by PID.
- **Skills:** `impeccable-bridge`, `marlo-verify`.

## 3. Traceability

| Clause | Task |
|---|---|
| FN-001 scenario, AND (end group wraps), BUT (no pill border) | T01 (markup, CSS), T02 step 1 |
| FN-002 scenario, AND IT MUST (`aria-pressed`) | T01, T02 step 2 |
| FN-003 scenario, AND IT MUST (focusable), BUT (pressed never disabled), AND ("All sections" never disabled) | T01 step 3, T02 step 3 |
| FN-004 scenario (count, Clear all, announcement, focus), BUT (not announced twice) | T01 steps 2–3, T02 step 4 |
| FN-005 | T01 (DD-6), T02 step 5 |
| FN-006, BUT (no named control, no re-index) | T01 step 1 + markup, T02 step 6 |
| NF-001…NF-005 | T01 done criteria |
| NF-006 | T02 step 7 |
