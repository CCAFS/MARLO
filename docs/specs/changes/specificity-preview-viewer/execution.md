# Specificity Preview Viewer — Execution Log

## Document Control

| Field | Value |
|---|---|
| Spec ID | CHG-SPECVIEW-001 |
| Spec path | `changes/specificity-preview-viewer` |
| Branch | `feature/specificity-previews` (worktree `../MARLO-specificity-previews`) |
| Start commit | `0b07b0d28e` |
| Approval mode | gated |
| Leader | opus (T1) · Implementer `akili-implementer` (sonnet, T2) · Reviewer `akili-reviewer` (opus, T3) |
| Budget | 2 tasks · ~300 LOC · 3 review rounds (design.md, Budget) |

## Task Execution History

### CHG-SPECVIEW-001-T01 — Thumbnail link and viewer

- **Status:** PASS · **Date:** 2026-12-16 · **Attempts:** 1 · **Effort:** medium
- **Files changed:** `marloParameters.ftl` (+29/−4), `marloParameters.js` (+69), `superadmin.css` (+113),
  `global.properties` (+3), `MarloParametersTemplateParseTest.java` (+25), `docs/specs/domain/parameters/agent-context.md` (+3)
- **Red run (before the template change):** `java.lang.AssertionError: each thumbnail must sit inside an
  a.spec-preview-zoom link (FN-003)`; the other 16 tests passed (assertion-level red, not setup).
- **Implementer verification:**
  - Clean compile (classes wiped, `-am`): exit 0.
  - Full suite `-am`: `Tests run: 1867, Failures: 0, Errors: 0, Skipped: 6` (1866 + 1).
  - Checkstyle on the test file: `HEAD=0 working tree=0 delta=0`.
  - `cache-bust-check.sh`: `ok marloParameters.ftl:6 - ?20261216-5`, `ok marloParameters.ftl:11 - ?20261216-7`. The
    script also lists pre-existing STALE `superadmin.css` references in ~16 other FTLs; out of scope, untouched.
  - i18n: `no FIX findings`; three keys, no apostrophes or braces.
  - Added CSS: 0 colour literals, 0 new `--*` declarations. `agent-context.md` grep
    (`specificity-metadata|SpecificityMetadata|effect`): 0.
  - Falsifier 1 (dialog above `[/@s.form]`) → `AssertionError: the viewer sits after the form, never inside it
    (FN-004)`. Falsifier 2 (no `<a>` on the ON image) → `AssertionError: each thumbnail must sit inside an
    a.spec-preview-zoom link (FN-003)`. Both reverted; 17/17 green. Falsifier 3 (named Close button → hash) deferred to
    T02 as planned.
- **Design-route evidence (Done item 4):** the Implementer loaded `impeccable-bridge`, read the craft floor before the
  edits (playbook layout, ENV-2, mode Operate, motion none) and ran `polish` light by reading: no local defects; the
  hint uses `glyphicon-zoom-in` instead of a Unicode glyph per the craft floor. Rendered checks (contrast, overflow) are
  T02's. MWG not run (a subagent cannot ask for consent: declined state); the Impeccable launcher was not invoked.
- **Evidence re-run (Leader, inline):** `MarloParametersTemplateParseTest` with `-am` → `Tests run: 17, Failures: 0`;
  cache-bust ok lines as above; CSS greps 0 / 0. **VERIFIED.**
- **Reviewer (opus, full; overrides a, b): PASS.** Dialog after `[/@s.form]` (FTL :70) with no named control; hint is a
  `<p>` outside `strong` / `small i`; modifier and non-primary clicks fall through; fill reads the clicked link's own
  panel; three close paths and focus return; section-editor handlers untouched; tokens only.
- **ADVISORY (4R, not gating):**
  - RELIABILITY: `::backdrop` inherits `--marlo-ink` only from Chrome 122; older engines show a transparent backdrop
    (the dialog still blocks). T02 records the Chrome version.
  - RELIABILITY: `event.target === this` also fires when a text selection is dragged out to the backdrop; a
    `mousedown` origin check would be stricter.
  - READABILITY: `(event.button && event.button !== 0)` has a redundant term.
  - RISK: the parse test checks the link has an `href`, not that it equals the image `src`.
  - READABILITY: `specPreviewOpener` is never reset to `null`.
- **Not Done / Assumptions (carried verbatim in substance, no owed items):** the title is "Preview: " plus a span the
  JS fills from the row's `strong` (the display key); with `padding: 0` a click whose target is the dialog means the
  backdrop; a browser without `showModal` falls through to the link; P-8 and the backdrop colour stay for T02; red and
  falsifier runs used `-pl marlo-web` without `-am` (template text only), the gates used `-am`.
- **Requirements covered:** FN-001, FN-002, FN-003 (structure), FN-004 BUT (structure), NF-001, NF-002, NF-004,
  NF-005, NF-006; NF-003 built, read in T02.
- **spawns:** Implementer 27 calls, 145,831 tokens, ended complete; Reviewer 15 calls, 71,126 tokens, ended complete.
- **Running totals:** tasks 1/2 · LOC 242 / ~300 · review rounds 1/3. **Forecast:** T02 is sized at ~120 lines
  (probe + record), which would bring the total to ~360, above the ~300 budget; the Leader flags it now, at the T01
  gate, rather than at the T02 tripwire.
- **User decision at the T01 gate (2026-12-16):** commit T01, raise the budget to ~380 LOC (design.md, Budget), continue with T02.
