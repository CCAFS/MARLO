# Archive Summary — Redesign Components On The Specificity Screens (CHG-SUPREDES-001)

**Outcome:** delivered and validated (0 FAIL; R1–R3 fixed, R4 accepted). The *Specificity sections* screen and the
whole *PTF Parameters* screen use the §8.5 redesign components: cards, primary and ghost buttons, §8.5 fields and
radios, keyboard-operable Global Unit heads, and a sticky save bar that shows whether there are unsaved changes. The
legacy floating Save is gone from both screens. What gets saved did not change.

## 1. Document Control

| Field | Value |
|---|---|
| Original spec path | `docs/specs/changes/superadmin-redesign-components` |
| Archive date | 2026-12-16 |
| Archive path | `docs/specs/archive/2026-12-16-changes--superadmin-redesign-components/` |
| Branch | `feature/specificity-previews`, a spec branch. The apply-capable branch is `staging` |
| Approval mode | gated |
| Final status | Complete: 6/6 tasks plus the Pre-flight; validation 0 FAIL, 4 WARN (3 fixed, 1 accepted) |

## 2. Requirements Delivered

| Requirement | Delivered | Evidence |
|---|---|---|
| UI-001 | Sections screen: card, primary *Add section*, ghost move buttons, §8.5 fields | T01, T01b; T03 AC-001; validation live at HEAD |
| UI-002 | Sections screen: sticky save bar, clean / dirty state, announced; no floating Save | T01; T03 AC-002 |
| UI-003 | Specificity groups as cards, by CSS only | T02; T03 AC-003 |
| UI-004 | *PTF Parameters*: Global Unit cards with a keyboard head, tabs, rows, value fields and radios on tokens; posted field set unchanged | T01c; T03 AC-004 (`12e6e2b231d0d6e1`); validation at HEAD (`f39d3699b5c9db3b`, see §7) |
| UI-005 | Persistence, refusals and permissions unchanged | T03 AC-005 (DB hashes) |
| UI-006 | *PTF Parameters*: sticky save bar with state; not dirty on search, chips, switch, expand / collapse, tab or sort | T01d; T03 AC-009; validation live at HEAD |
| NF-001 to NF-005 | Namespaced, token-only CSS; 2px focus rings; no overflow; 4 i18n keys; cache-busting | `validation-report.md` |

## 3. Files Changed Summary

| Area | Files |
|---|---|
| Views | `specificitySections.ftl` (card, variants, `spsec-saveBar`), `marloParameters.ftl` (form class, head attributes, `crpp-saveBar`) |
| Assets | `superadmin.css` (+~580 lines, namespaced), `specificitySections.js` (save state), `marloParameters.js` (head keyboard, save state) |
| Resources | `global.properties` (`specificitySections.saveState.*`, `marloParameters.saveState.*`) |
| Tests | `SpecificitySectionsTemplateParseTest`, `MarloParametersTemplateParseTest` (hook and save-bar assertions) |
| Probes | `probes/preflight-baselines.md`, `probes/t03-live-verification.md` |

Commits: `60d057f8ea` (proposal), `9d86208fbe` (spec), `db72e73caa` (T01), `2b243e3151` (T02), `847d04e06b` (T01b,
T01c, T01d), `4bcdab7535` (docs), `1229987edb` (validation). None pushed.

## 4. Test Evidence Summary

- Automated: the two template parse tests, green in the suite. At validation (`50f16b208f`): clean compile
  2442 / 1080 / 184 files; 1867 tests, 2 errors in `OtpMailSenderTest`, which is outside this spec, flaky, and green
  3/3 in isolation.
- Live: T03 on both screens (Reviewer PASS in round 12, owner HITL approval), plus a smoke at HEAD during validation
  with real input.
- No `test-report.md`: `/akili-test` was not run; T03 was the verification task.

## 5. Validation Summary

| Finding | Result |
|---|---|
| R1: three clauses later replaced by CHG-SPECSIMP-001 (effect chips, section select marking dirty, AC-004 baseline) | WARN → fixed (a *Superseded later on this branch* row in `requirements.md`) |
| R2: `execution.md` summary said commits were pending | WARN → fixed |
| R3: documents still `Draft` | WARN → fixed |
| R4: URL scan and first visit not evaluated | WARN → accepted by the user |

## 6. Accepted Warnings Or Follow-Ups

- Accepted gap: no server path marks a *PTF Parameters* value in error, so the danger border was checked at the DOM
  layer only.
- F-1: save state after a refused save on *Specificity sections*.
- F-2: the PTF search box and the sort headers keep their non-brand focus look.
- F-3: the PTF value column cuts long values at 1024.
- F-4: other superadmin FTLs load `superadmin.css` with a stale or missing cache-bust parameter (17 lines; none
  renders these rules).
- F-5: `OtpMailSenderTest.deliveryLines` reads the logback `ListAppender` list without the lock the appender writes
  under (flaky, outside this spec).
- R4: a manual fold check can be done at the joint QA of the branch.

## 7. Historical Notes

- Pivot at T03: the owner asked for the whole *PTF Parameters* screen in the redesign, for consistency. T01c and T01d
  were added, and AC-004 changed from "markup identical" to "posted field set identical".
- Budget: ~260 LOC at specify, raised by the owner at four tripwires to ~960; actual 939, with 12 / 12 review rounds.
- T01c attempt 1 failed review: removing the Bootstrap radio padding moved each invisible radio over the previous
  label, so a click on the right edge of *Yes* could select *No*. This was fixed before the task closed.
- The AC-004 baseline `12e6e2b231d0d6e1` was taken before a T03 section move changed the row order in `zz_specprev`.
  The branch baseline is now `f39d3699b5c9db3b` (CHG-SPECSIMP-001 P-14). Both are 1,707 controls.
- Constitution sync: no module was created or moved, and no root-guide claim was falsified. No TRD decision was
  overturned. One `guide-sync` pending item is recorded for `docs/ux-ui/design.md` §8.5 / §8.6 (see the kaizen
  entry). CodeGraph re-index not needed (FTL / CSS / JS only).

## 8. Diagrams

None. The spec has no `diagrams/` folder, and it changed no baseline diagram slot.
