# Specificity Preview Viewer — Tasks

**Spec ID:** CHG-SPECVIEW-001
**Status:** Approved (2026-12-16)
**Last Updated:** 2026-12-16
**Implements design:** docs/specs/changes/specificity-preview-viewer/design.md
**Branching:** `feature/specificity-previews` (worktree `../MARLO-specificity-previews`). Same QA cycle as SPECPREV,
SPECSECT, SUPREDES and SPECSIMP
**Target merge:** staging, with the other specs on the branch

> **Answer first.** Two tasks in sequence: T01 builds the link, the viewer and its tests; T02 verifies it live in
> Chrome, including the FN-004 hash, and stops at a HITL pause.

## 1. Execution Context

| Item | Value |
|---|---|
| Local run | Cargo from this worktree only after `mvn -q -o -pl marlo-web -am package -DskipTests`; never `scripts/run-marlo-java17.sh`; stop our own cargo by PID |
| Baseline | Form hash `f39d3699b5c9db3b`, 1,707 controls (archived SPECSIMP `execution.md:27` serializer) |
| Cache-busting | Today's `marloParameters.ftl` references are `marloParameters.js?20261216-4` and `superadmin.css?20261216-6`; the next bump is `-5` and `-7` |

## 2. Tasks

### CHG-SPECVIEW-001-T01 — Thumbnail link and viewer

- **Status:** [x] · **Size:** M · **Depends on:** none
- **Requirements:** FN-001 (all clauses), FN-002 (all clauses), FN-003, FN-004 (BUT: no named control, no
  re-index — structural half), NF-001 to NF-006
- **Design:** Architecture Overview, Flow, Frontend states; DD-1 to DD-5; P-1 to P-7
- **Scope:**
  - `marloParameters.ftl`: wrap each `img.spec-preview-img` in `a.spec-preview-zoom` (`href` = the same image file,
    `target="_blank"`, `rel="noopener"`); add one hint line per panel under the pair, outside `strong` / `small i`;
    render one `<dialog class="spec-preview-viewer">` after `[/@s.form]` with an `aria-labelledby` title, two caption
    + image slots, and a `type="button"` Close button with no `name`; bump the JS and CSS references (`-5`, `-7`).
  - `marloParameters.js`: delegated click handler on `.crps-list` for `.spec-preview-zoom` (modifier keys and
    non-primary buttons fall through to the link); fill from the link's own panel; `showModal()`; Close button,
    `cancel` and backdrop click call `close()`; the `close` handler removes the scroll lock and focuses the opening link.
  - `superadmin.css`: one block scoped to `.spec-preview-zoom` and `.spec-preview-viewer` on tokens only, backdrop
    per DD-4, brand focus ring.
  - `global.properties`: `marloParameters.preview.enlarge`, `.viewerTitle`, `.close` (apostrophes doubled).
  - `docs/specs/domain/parameters/agent-context.md`: one sentence in the preview rule about the viewer.
  - `MarloParametersTemplateParseTest`: one new test — every `img.spec-preview-img` is inside an
    `a class="spec-preview-zoom"` with `target="_blank"`, and the template holds exactly one
    `<dialog class="spec-preview-viewer"`, located after `[/@s.form]`.
  - `Design route: load impeccable-bridge → design-routing.md; playbook layout; ENV-2; mode Operate; polish light;
    motion none; platform mwg, pin default`
- **Tests:** `MarloParametersTemplateParseTest` (one new test); the full suite.
- **Falsifier:**
  1. Move the `<dialog>` above `[/@s.form]` → the new test fails on the position assertion.
  2. Remove the `<a>` around the ON image → the new test fails on the wrapping assertion.
  3. Give the Close button `name="close"` → the hash stays 1707 / `f39d3699b5c9db3b`, because the dialog is outside
     the form; move the dialog into the form → 1,708 controls. The parse test sees neither, which is why T02 owns this
     check. (Amended 2026-12-16 at T02: the original text predicted 1,708 for the name alone; observed values in
     `probes/t02-live-verification.md`.)
- **Red run:** observed at `badef280a8`: `grep -c "spec-preview-zoom" marloParameters.ftl` → `0` and
  `grep -c "<dialog" marloParameters.ftl` → `0`, so the new test is red against the current template on the wrapping
  assertion. The Implementer quotes the actual assertion message of that red in `execution.md` before the change.
- **Disqualifier:** a green parse test proves markup presence, not behaviour. It cannot show the right row's images,
  focus return, Esc isolation or the hash; those are T02's. A red caused by template-loading setup, not by the
  assertion, is not the red run.
- **Consumers:** `MarloParametersTemplateParseTest` (pins template strings; P-5 found no other reader of the preview
  hooks); `superadmin.css:779,785,799` (existing preview rules, unchanged).
- **Review:** `full`. Overrides a and b apply: a new DOM hook beside a positional-binding form (R11), and the
  section editor's focus rule is a shared contract (P-2).
- **Skills:** `marlo-verify`, `impeccable-bridge`
- **Done when:**
  - The red run is quoted, then the new test passes; the three falsifiers are executed and quoted (3 in T02).
  - Clean compile, full suite with `-am`, Checkstyle delta 0 on changed Java, FreeMarker parse green.
  - `cache-bust-check.sh` ok line quoted; i18n lines reviewed; `grep` on the added CSS shows 0 `#hex`, 0 `rgb(`
    and 0 new `--*` declarations.
  - Design-route evidence: the craft floor was read before edits and `polish` run light, as `design-routing.md`
    → *Build route* states.

### CHG-SPECVIEW-001-T02 — Live verification (HITL)

- **Status:** [x] · **Size:** S · **Depends on:** T01
- **Requirements:** FN-001 (scenario and both clauses), FN-002 (scenario, BUT, AND IT MUST, the editor note), FN-003
  (modified click), FN-004 (hash), NF-003 (focus ring, cursor, accessible name)
- **Design:** Flow; P-8 (settles it)
- **Scope:**
  - First step: settle P-8 in Chrome (version recorded): with the viewer open, an Esc runs no `.crps-list` handler
    and Tab never reaches the page behind.
  - A probe `probes/t02-viewer-walkthrough.js` (sized ~60 lines) driven by real clicks and keys, plus
    `probes/t02-live-verification.md` (~60 lines). Screenshots stay in `/tmp`, outside the repo.
  - Checks: AC-001 (two rows, OFF and ON, images match the row, URL and dirty state unchanged); AC-002 (three close
    paths, `document.activeElement` is the opening link, editor note case); AC-003 (Cmd-click opens a new tab);
    AC-004 (hash `f39d3699b5c9db3b` / 1,707 after an open and close, on a fresh load); overflow at 1280×800 and
    1024×768 (image boxes inside the viewport, read from `getBoundingClientRect`); T01 falsifier 3.
  - Scrub the probes (no emails, names, home or scratch paths, credentials) before the commit.
- **Tests:** live only (no JS harness for this screen).
- **Falsifier:** open the viewer from row A, then from row B without reloading → the `src` in the dialog must change
  to B's files; a viewer that keeps A's images fails AC-001. T01 falsifier 3: a named Close button keeps 1707; the
  dialog moved into the form → 1,708.
- **Red run:** n/a — a verification task; T01 falsifier 3 is its observed red.
- **Disqualifier:** a scripted `click()` or a dispatched `keydown` on the dialog is not evidence for Esc or focus;
  use real key and pointer input. A hash read after a save, or on a page loaded with different data, is not the
  FN-004 reading. An overflow reading taken while the maximised window ignores the requested size is not evidence;
  use sized iframes, as SPECSIMP T06 did.
- **Consumers:** none.
- **Review:** `checklist`. Override c applies: derived evidence (a walkthrough and a report).
- **Skills:** `marlo-verify`, `impeccable-bridge`
- **Done when:** every AC has a quoted reading; P-8 is settled in the Premise Ledger; the HITL pause shows the user
  the evidence and records the decision.

## 3. Coverage

| Clause | Task |
|---|---|
| FN-001 scenario, page not scrollable / Tab-trapped | T01 builds, T02 checks |
| FN-001 BUT (no navigation, no value or dirty change) | T02 (AC-001) |
| FN-001 AND IT MUST (activated row's images) | T01 (DD-3), T02 (falsifier) |
| FN-002 scenario (three paths, focus return) | T01, T02 (AC-002) |
| FN-002 BUT (Esc reaches no page handler) | T02 (P-8 first step) |
| FN-002 AND IT MUST NOT (dirty state) | T02 (AC-002) |
| FN-002 editor note | T02 (AC-002 editor case) |
| FN-003 | T01 (parse test), T02 (Cmd-click) |
| FN-004 and its BUT | T01 (structure), T02 (hash, falsifier 3) |
| NF-001, NF-002, NF-004, NF-005, NF-006 | T01 |
| NF-003 | T01 builds, T02 reads |

## 4. Estimate

About 380 LOC in two tasks (raised from ~300 at the T01 gate; actual 388, accepted at the T02 gate, 2026-12-16), one
PR (with the rest of the branch). No task is `skip-eligible`.
