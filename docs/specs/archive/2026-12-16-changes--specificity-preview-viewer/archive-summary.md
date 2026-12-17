# Archive Summary — Specificity Preview Viewer (CHG-SPECVIEW-001)

**Outcome:** delivered and validated (re-validation: 0 FAIL, 1 accepted WARN). On the Specificities tab of PTF
Parameters a super admin can click an OFF or ON preview thumbnail to see both images at full size, side by side, in a
native dialog. Close button, Esc or a click outside close it, and focus returns to the thumbnail. The posted form is
unchanged (1,707 controls, `f39d3699b5c9db3b`).

## 1. Document Control

| Field | Value |
|---|---|
| Original spec path | `docs/specs/changes/specificity-preview-viewer` |
| Archive date | 2026-12-16 |
| Archive path | `docs/specs/archive/2026-12-16-changes--specificity-preview-viewer/` |
| Branch | `feature/specificity-previews`, a spec branch. The apply-capable branch is `staging` |
| Origin | Escalated from `/akili-quick` by its triviality gate; Lite spec |
| Approval mode | gated |
| Final status | Complete: 2/2 tasks; validation FAIL (R1) fixed, R2 fixed, R3 accepted |

## 2. Requirements Delivered

| Requirement | Delivered | Evidence |
|---|---|---|
| FN-001 | Click or Enter on a thumbnail opens the viewer with that row's OFF and ON images; the page behind is locked and inert | T02 live table, scroll-lock readings, P-8 |
| FN-002 | Close by button, Esc or backdrop; focus returns; Esc reaches no page handler; no dirty change | T02 live; `.crps-list` keydown counter 0 |
| FN-003 | Each thumbnail is a link to its file (`target="_blank"`); modified clicks open a new tab | Parse test; Cmd-click live |
| FN-004 | Posted field set unchanged; the dialog is outside the form | Probe H1, H2, F3 (1707 outside, 1708 inside) |
| NF-001 to NF-006 | Scoped token-only CSS, 3 i18n keys, cursor + hint + focus ring + accessible name, cache-busting, build gates, `agent-context.md` | `validation-report.md` |

## 3. Files Changed Summary

| Area | Files |
|---|---|
| View / assets | `marloParameters.ftl` (thumbnail links, hint, dialog after the form), `marloParameters.js` (open/close handlers; images created on open), `superadmin.css` (+113, scoped) |
| Resources | `global.properties` (`marloParameters.preview.enlarge`, `.viewerTitle`, `.close`) |
| Tests | `MarloParametersTemplateParseTest` (+1, 17 total) |
| Docs | `docs/specs/domain/parameters/agent-context.md` (+3) |
| Probes | `probes/t02-viewer-walkthrough.js`, `probes/t02-live-verification.md` |

Commits: `0b07b0d28e` (spec), `1f77c5933c` (T01), `4c780d16fb` (T02), `f61a1928c9` (R1 fix + validation).

## 4. Test Evidence Summary

- Automated: 1,867 tests green at `4c780d16fb` (clean compile, `-am`). After R1, `MarloParametersTemplateParseTest` passed 17/17 (Java unchanged).
- Live, Chrome 158: T02 walkthrough 6/6 plus real-input readings for every AC. After R1: one image per slot after two opens, hash unchanged, probe 6/6.
- No `test-report.md`: `/akili-test` was not run.

## 5. Validation Summary

| Finding | Result |
|---|---|
| R1: detector `broken-image` on the empty `<img>` slots | FAIL → fixed (images created on open; detect exit 0, falsifier exit 2) |
| R2: `tasks.md` estimate still ~300 | WARN → fixed |
| R3: first visit unverified (no super-admin session for the URL scan) | WARN → accepted by the user |

## 6. Accepted Warnings Or Follow-Ups

- R3: a manual fold check can be done at the joint QA of the branch.
- Safari and Firefox `<dialog>` behaviour has not been checked (an accepted risk).
- 17 other superadmin FTLs load `superadmin.css` with a stale or missing cache-bust parameter. None of them renders the new rules (advisory, as in SPECSIMP).
- Budget: ~300 → ~380 at the T01 gate; actual 388, accepted at the T02 gate.

## 7. Historical Notes

- T01 falsifier 3 predicted 1,708 controls for a named Close button. T02 observed 1707, because the dialog is outside the form. The text was amended to the observed values.
- The working tab's own document-order hash differed (`29b7…`). It was reproduced without the viewer: opening the block and its Specificities tab reorders rows. The sorted multiset is identical.
- Constitution sync: no module created or moved and no root-guide claim falsified. No TRD decision was overturned, so no pending guide, sweep or ADR item. CodeGraph re-index not needed (JS/FTL/CSS only).

## 8. Diagrams

None. The spec has no `diagrams/` folder and no baseline diagram slot changed.
