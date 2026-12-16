# Validation Report — Specificity Preview Viewer (CHG-SPECVIEW-001)

## Document Control

| Field | Value |
|---|---|
| Spec path | `changes/specificity-preview-viewer` |
| Validated at | `4c780d16fb` (branch `feature/specificity-previews`); re-validated on the R1/R2 working tree the same day |
| Date | 2026-12-16 |
| Validator | opus (T3); the Implementer was sonnet (author ≠ auditor) |
| Approval mode | gated |

## Summary

**Verdict (re-validation): archive-ready. 0 FAIL, 1 accepted WARN (R3).** The first pass found 1 FAIL (R1: the
detector flagged the viewer's empty `<img>` slots) and 2 WARN. R1 and R2 are fixed and R3 is accepted by the user
(2026-12-16). See *Re-validation* at the end.

| Area | Result |
|---|---|
| Tasks | PASS: T01 and T02 `[x]`, each with execution notes and a Reviewer PASS |
| Files | PASS: every file the design names exists and changed as described |
| Build | PASS: clean compile, 1867 tests, 0 failures, 6 skipped |
| Requirements | PASS: FN-001 to FN-004 and NF-001 to NF-006 have evidence |
| Design review | PASS after R1: detector exit 0; first visit unverified (WARN, accepted) |
| Spec drift | PASS after R2 |

## Task Completion

| Task | Status | Evidence |
|---|---|---|
| T01 Thumbnail link and viewer | PASS | `execution.md` T01: 1 attempt; red run quoted; falsifiers 1–2 executed; Reviewer PASS; evidence re-run VERIFIED |
| T02 Live verification (HITL) | PASS | `execution.md` T02: 2 attempts (FAIL on the missing scroll-lock reading, then PASS); evidence re-run VERIFIED; user decision recorded |

## File Existence

| Design item | File | Result |
|---|---|---|
| Thumbnail link, hint, viewer after `[/@s.form]` | `marloParameters.ftl` (dialog at :70, links at :348/:352, hint at :356) | PASS |
| Open/close logic | `marloParameters.js` (handlers :67–72, functions :681–741) | PASS |
| Scoped styles | `superadmin.css` (+113) | PASS |
| Strings | `global.properties` (3 keys) | PASS |
| Parse test | `MarloParametersTemplateParseTest` (17 tests) | PASS |
| Agent context | `docs/specs/domain/parameters/agent-context.md` (+3) | PASS |

## Build Integrity

| Gate | Command / source | Result |
|---|---|---|
| Compile + suite | Wipe the classes, then `mvn -o -pl marlo-data,marlo-web -am test` | BUILD SUCCESS. Compiled 2442 + 1080 + 184 files; `Tests run: 1867, Failures: 0, Errors: 0, Skipped: 6`. `MarloParametersTemplateParseTest` 17/17 |
| Checkstyle | T01 `execution.md`: test file `HEAD=0 working tree=0 delta=0` | PASS; the only Java file is the test |
| FreeMarker parse | `MarloParametersTemplateParseTest` | PASS |
| i18n | 3 added lines reviewed: no apostrophe, no bare `{` | PASS |
| Cache-busting | `cache-bust-check.sh` on the two assets | `ok marloParameters.ftl:6 - ?20261216-5`, `ok marloParameters.ftl:11 - ?20261216-7`. 17 STALE lines belong to other superadmin screens, which do not render the new rules (advisory; the same as SPECSIMP) |
| Environment boot | cargo/Tomcat 9 at T02 (twice) | PASS |

## Requirement Coverage

| Requirement | Clause | Evidence | Result |
|---|---|---|---|
| FN-001 | Scenario: OFF/ON, labelled, natural size up to the viewport, side by side / stacked | T02 AC-001 rows; G1–G3 | PASS |
| FN-001 | Page does not scroll; Tab does not reach it | T02 scroll-lock paragraph; P-8 | PASS |
| FN-001 | BUT no navigation, no value or dirty change | URL and save state unchanged in every reading | PASS |
| FN-001 | AND IT MUST show the activated row's images | DD-3; the row A → row B falsifier | PASS |
| FN-002 | Three close paths, focus returns | T02 table; scroll-lock re-run | PASS |
| FN-002 | BUT Esc reaches no page handler | `.crps-list` keydown counter 0 (P-8) | PASS |
| FN-002 | AND IT MUST NOT change the dirty state | Fresh reload "No unsaved changes" before and after | PASS |
| FN-002 | Editor note | T02 editor case | PASS |
| FN-003 | Link fallback | Parse test (wrapping assertion); Cmd-click opened a new tab | PASS |
| FN-004 | Hash unchanged; BUT no named control, no re-index | H1, H2, F3 (outside 1707, inside 1708) | PASS |
| NF-001 | Scoped, 0 colour literals, tokens only | Added CSS: 0 `#hex`, 0 `rgb(`, 0 new `--*`. Every selector is scoped to `.crpParameters`, `.spec-preview-viewer*` or `body.spec-preview-viewer-open` | PASS |
| NF-002 | i18n | 3 keys | PASS |
| NF-003 | Cursor, hint, focus ring, accessible name | T02 NF-003 reading | PASS |
| NF-004 | Cache-busting | Above | PASS |
| NF-005 | Gates green | Above | PASS |
| NF-006 | `agent-context.md` | +3 lines on the viewer | PASS |

There is no `test-report.md` (`/akili-test` was not run). The suite and the T02 probes are the evidence.

## Linting & Code Quality (4R, advisory)

- **Reliability:** `(event.button && event.button !== 0)` never fires, because a middle click raises `auxclick`,
  not `click`. The browser's default handles it, so the behaviour is correct.
- **Readability:** H2 in the probe prints two FAIL lines when the viewer does not open (a T02 advisory, not applied).
- **Risk:** Safari and Firefox `<dialog>` behaviour has not been checked. This is an accepted risk (Defect Classes table).
- **Carried from execution.md:** the T01 Reviewer's 5 advisories have no open spec impact.

## Design Conformance

- **DD-1 to DD-5 hold in the code.** Native `showModal`. One dialog after the form. Fill from `closest('.spec-preview')`.
  `color-mix` backdrop. The editor's focusout rule is unchanged.
- **Cross-document figures:** 1707 / `f39d3699b5c9db3b` and the 1,708 falsifier agree across requirements, tasks,
  design, execution and the probes. The ~380 budget appears in design and execution. `tasks.md` §4 still reads
  "About 300 LOC" → R2.

### Design Review

| Item | Value |
|---|---|
| Skill source | `vendored (4.11.0)`: global copy, `UPSTREAM.md` present. Hash verification was not run |
| Engine state | `ready (location 2, <skill-dir>/scripts/bin/darwin-arm64, engine 0.1.18)`. This differs from `scripts/VERSION` 0.1.30. No download |
| Source scan | `detect --json` on `marloParameters.ftl`, `superadmin.css`, `marloParameters.js` → **exit 2, 2 findings**: `broken-image` (warning) at `marloParameters.ftl:78` and `:82`, `<img class="spec-preview-viewer__img" alt="" />`. Sensitivity check: a side-accent fixture → `side-tab` reported |
| Reading of the finding | The slots are empty only while the dialog is closed (not rendered). The script sets `src` before `showModal()`. No broken box was seen live. `broken-image` is not on the bridge's `false positive` list, and validate allows no `false positive`, so the finding must be fixed or waived. A waiver row would go in `docs/ux-ui/design.md`, a protected file. → **FAIL until R1** |
| URL scan | `Unevaluated`: the screen needs a super-admin session, and the detector has none |
| First-visit pass | `Unevaluated (not run)`: admin Operate screen → **WARN (unverified first visit)**, the same as SPECSIMP |
| Critique / audit | Not run as Impeccable commands. The single new surface was checked live in T02 |

## Agent Guide / Constitution Impact

- No Constitution Impact note: no module was created or moved.
- `agent-context.md` is accurate about the viewer.

## Remediation

| # | Finding | Severity | Action |
|---|---|---|---|
| R1 | Detector `broken-image` on the two empty `<img>` slots of the viewer | FAIL → **Fixed** | Drop the two `<img>` tags from the template and have `openSpecificityViewer` create or replace the `<img>` in each slot (src and alt copied, as now). Then re-run `detect` (expect exit 0), the parse test, the suite and cache-busting (JS `-6`), and do one live open on a fresh load (images shown, hash 1707 / `f39d3699b5c9db3b`). The alternative is a waiver row in `docs/ux-ui/design.md`, which must go through `staging` |
| R2 | `tasks.md` §4 "About 300 LOC" | WARN → **Fixed** | Update to ~380 (actual 388, accepted 2026-12-16) |
| R3 | First visit unverified | WARN → **Accepted** (user, 2026-12-16) | Accept, as for SPECSIMP, or the owner does a manual fold check at QA |

## Re-validation (R1, R2)

| Check | Result |
|---|---|
| R1 code | Implemented by the `akili-implementer` (author ≠ validator). FTL +1/−3: the two empty `<img>` slots are removed, and the JS reference goes to `?20261216-6`. JS: `openSpecificityViewer` removes any old `.spec-preview-viewer__img` in a slot and appends a fresh one after the figcaption, with the thumbnail's `src` and `alt` |
| Detector | Same command on the three files → `[]`, **exit 0**. Implementer falsifier: one empty `<img>` put back → exit 2 `broken-image` at `:78`, then reverted |
| Evidence re-run | The validator re-ran `detect` (exit 0, `[]`) and `grep -c spec-preview-viewer__img marloParameters.ftl` (0). **VERIFIED** |
| Parse test | `mvn -o -pl marlo-web -am test -Dtest=MarloParametersTemplateParseTest` → 17/17. Java is unchanged since the full-suite run at `4c780d16fb` (1867 green) |
| Cache-busting | `ok marloParameters.ftl:6 - ?20261216-6` |
| JS line length | Every line ≤ 120 |
| Live (Chrome 158, WAR repackaged, served JS `-6`, fresh load) | Fresh hash 1707 / `f39d3699b5c9db3b`, 0 viewer images before opening. Real click on the MELIA OFF thumbnail: title "Preview: deliverable_melia_module_active", one `img` per slot after the caption, `-off.png` / `-on.png` loaded at 834. Esc, then a real click on ON: still exactly 2 images (no accumulation). Esc → focus back on the link, save state "No unsaved changes", URL unchanged |
| T02 probe re-run from disk | H1, H2, F3, G1, G2, G3: 6/6 PASS, same values as T02 |
| R2 | `tasks.md` §4 reads "About 380 LOC … actual 388, accepted at the T02 gate" |

## Archive Readiness Recommendation

**Ready.** Next: `/akili-archive changes/specificity-preview-viewer`. Commit the R1/R2 fix and this report first.
