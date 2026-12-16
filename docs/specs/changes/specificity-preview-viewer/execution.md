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
| Budget | 2 tasks · ~380 LOC (raised from ~300 at the T01 gate) · 3 review rounds (design.md, Budget) |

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

### CHG-SPECVIEW-001-T02 — Live verification (HITL)

- **Status:** PASS · **Date:** 2026-12-16 · **Attempts:** 2 (Leader-run live verification; no code) · **Effort:** high
- **Environment:** local cargo/Tomcat 9 on the WAR packaged at `1f77c5933c`, throwaway DB `zz_specprev`, Google
  Chrome 158 (macOS). Cargo was stopped after attempt 1 and restarted for the attempt-2 reading.
- **Files changed:** `probes/t02-viewer-walkthrough.js` (+64), `probes/t02-live-verification.md` (+73), `tasks.md`
  (+6/−3), `design.md` (+2/−2), `execution.md` (this entry and the Document Control budget).
- **Execute-time spec edits (decisions made):**
  - `tasks.md` T01 falsifier 3 amended to the observed values: a named Close button keeps 1707 /
    `f39d3699b5c9db3b` because the dialog is outside the form; only the dialog moved into the form gives 1,708. The
    original text predicted 1,708 for the name alone. The T02 falsifier line was amended the same way; a sweep for
    `1,708` over the spec folder leaves only the amended text, the probe and the report.
  - `design.md` Premise Ledger P-8 moved to verified (Chrome 158, real input); count line 8 verified, 0 open.
  - `execution.md` Document Control budget ~300 → ~380 (user decision at the T01 gate).
- **Attempt 1:** walkthrough H1, H2, F3, G1–G3 6/6 PASS; real-input readings for AC-001–AC-003 and P-8.
  Reviewer **FAIL**:
  > The FN-001 clause "the page behind does not scroll … while the viewer is open" has no reading in
  > `t02-live-verification.md` … Violated Rule: `tasks.md` §3 Coverage, row "FN-001 scenario, page not scrollable /
  > Tab-trapped | T01 builds, T02 checks"; `requirements.md` FN-001 Scenario, line 60; `tasks.md` T02 Done when.
  > Remediation: with real input, record `scrollY` and the body class before opening, after a real wheel over the
  > backdrop with the viewer open, and after each of the three close paths.
- **Attempt 2:** scroll-lock readings added (fresh reload, clean save state first): open → `scrollY` 8014 unchanged
  after a 5-tick wheel, 0 scroll events; lock released and page scrolls after Close, Esc and backdrop. Probe hardened
  per advisories (H2 counts opens, F3 named selector, G guards image count) and re-run from the file on disk: 6/6
  PASS, same values. Working-tab hash difference (`29b7b7061cbcc969`) reproduced without the viewer: opening the
  block (`5371d3d9b335ffae`) then its Specificities tab; same sorted multiset; earlier DataTable attribution
  withdrawn. Reviewer **PASS**; advisory applied (Space reading reworded as a close-path reading); advisory not
  applied: H2 prints two FAIL lines when the viewer does not open (harmless).
- **Evidence re-run:** VERIFIED — the Leader ran the probe file verbatim in the page; output matches the quoted block.
- **P-8 settled:** with the viewer open, Tab never reached page content and a `.crps-list` keydown counter read 0;
  a real Esc closed the viewer with that counter at 0.
- **Requirements covered:** FN-001 (scenario, BUT, AND IT MUST), FN-002 (scenario, BUT, AND IT MUST NOT, editor
  note), FN-003 (Cmd-click), FN-004 (hash, falsifier 3), NF-003 (cursor, focus-ring rule, accessible name).
- **Limits:** Safari and Firefox not checked; G1–G3 open the viewer with a scripted click inside sized iframes
  (geometry only). Screenshots stay in `/tmp`.
- **spawns:** Reviewer 9 calls, 59,128 tokens, ended complete (FAIL); Reviewer (resumed) 1 call, 66,428 tokens,
  ended complete (PASS).
- **Running totals:** tasks 2/2 · LOC 388 / ~380 · review rounds 3/3. **Budget note:** LOC is 8 lines (~2 %) over
  the ~380 tripwire, all in the T02 rework (the scroll-lock paragraph and the probe guards); review rounds reached
  the cap without exceeding it. Flagged to the user at this HITL gate.
- **User decision at the T02 gate (2026-12-16):** accept 388 LOC against the ~380 budget, commit T02, continue with
  `/akili-validate`.

## Summary

Both tasks PASS. The viewer opens from any preview thumbnail, closes by button, Esc or backdrop with focus back on
the thumbnail, leaves the posted field set unchanged (1707 / `f39d3699b5c9db3b`), and degrades to a plain link
without the script. Next: `/akili-validate changes/specificity-preview-viewer`.

## Post-validation remediation (2026-12-16)

- **R1 (validation FAIL):** the detector flagged the viewer's two empty `<img>` slots (`broken-image`). The
  `akili-implementer` removed them from `marloParameters.ftl` and made `openSpecificityViewer` create one image per
  slot on each open; JS cache-busting is now `-6`. The evidence is in `validation-report.md` → *Re-validation*.
- **R2:** `tasks.md` §4 estimate updated. **R3** (first visit unverified) accepted by the user.
