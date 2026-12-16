# Archive Summary — Specificity Tab Simplify (CHG-SPECSIMP-001)

**Outcome:** delivered and validated: WARN, no FAIL. The Specificities tab of PTF Parameters has no effects any more,
previews are found by file name, the section of a new specificity is optional, and each row has a pencil control to
change its section. The posted form is unchanged (1,707 controls, same hash).

## 1. Document Control

| Field | Value |
|---|---|
| Original spec path | `docs/specs/changes/specificity-tab-simplify` |
| Archive date | 2026-12-16 |
| Archive path | `docs/specs/archive/2026-12-16-changes--specificity-tab-simplify/` |
| Branch | `feature/specificity-previews`, a spec branch. The apply-capable branch is `staging` |
| Approval mode | gated |
| Final status | Complete: 6/6 tasks; validation WARN with every WARN fixed or accepted |

## 2. Requirements Delivered

| Requirement | Delivered | Evidence |
|---|---|---|
| FN-001, FN-002 | No effect filter, no effect chips; old `e:` fragments open cleanly and are rewritten | T06 walkthrough (AC-001, AC-002) |
| FN-003 | `specificity-metadata.json`, its loader, model and test deleted; `marloParameters.effect.*` keys removed | AC-003 grep = 1 (the negative assertion) |
| FN-004, FN-005 | Previews paired as `<storedKey>-off/-on.<png\|jpg\|webp>`; a guard test checks names, pairs and size | `SpecificityPreviewImagesTest` |
| FN-006 | The migration gate no longer fails on a missing section; numeric ids and unknown codes still fail | `SpecificityMigrationGateTest` |
| FN-007 | Pencil → select per row; Esc and Cancel restore, Enter and blur confirm; save persists by section code | T06 live, DB hash check |
| FN-008 | Posted field set unchanged: `f39d3699b5c9db3b`, 1,707 controls | T06 live |
| NF-001 to NF-006 | Scoped token-only CSS, i18n keys, keyboard and overflow, cache-busting, build gates, `agent-context.md` | Validation report |

## 3. Files Changed Summary

| Area | Files |
|---|---|
| Java | `SpecificityPreviewImages.java` (new); `CrpParametersAction.java`; `SpecificityMetadata*.java` deleted |
| View / assets | `marloParameters.ftl`, `marloParameters.js`, `superadmin.css` |
| Resources | `global.properties` (effect keys out, pencil keys in); `specificities/specificity-metadata.json` deleted |
| Tests | `SpecificityPreviewImagesTest` (new), `SpecificityMigrationGateTest` (renamed, section optional), `MarloParametersTemplateParseTest` (+1) |
| Docs | `docs/specs/domain/parameters/agent-context.md` |
| Probes | `probes/t06-tab-walkthrough.js`, `probes/t06-live-verification.md` |

Budget at close: about 1620 LOC against ~1650 (raised from ~800 at three stops), 6 tasks, 8/10 review rounds.

## 4. Test Evidence Summary

- No `test-report.md`: `/akili-test` was not run. The evidence is the task falsifiers and the T06 live run.
- Clean compile 2442 / 1080 / 184 files; `Tests run: 1866, Failures: 0, Errors: 0, Skipped: 6`; Checkstyle delta 0.
- T06 live run covers AC-001 to AC-009, with real type-ahead picks for the section save round trip.

## 5. Validation Summary

| Area | Result |
|---|---|
| Code | PASS on every functional requirement |
| Spec documents | 10 stale figures (R1–R6): fixed at validation |
| `agent-context.md` | 3 gaps (R4): fixed |
| Design gate | WARN: no URL scan, no first-visit pass, no Impeccable critique (screen behind login). Accepted by the user (R9) |

## 6. Accepted Warnings Or Follow-Ups

| Item | Owner / place |
|---|---|
| R9 design gate gap | Accepted as a known gap |
| VoiceOver name of the switch, Safari Save-while-editing, browser-tab switch | Accepted at the T06 HITL; not observed |
| R10 advisories (CSS comment, Javadocs, `selectedIndex` guard, pencil hover) | Follow-up, not scheduled |
| `AGENTS.md` specificity template: `section_id` and optional previews | Pending item on `staging` (kaizen entry P2) |
| Joint QA of SPECPREV + SPECSECT + SUPREDES + SPECSIMP, then merge to `staging` | Owner |

## 7. Historical Notes

- Reopened OQ-2 of CHG-SPECSECT-001: effects left the tab entirely, and with them the metadata JSON.
- Premise P-14 (form baseline `12e6…`) was refuted during execution and re-taken as `f39d3699b5c9db3b`; the spec
  documents were swept only at validation.
- The budget tripwire stopped the run at T05 and T06; at T03 the Leader escalated early at 782 / ~800.
- R8 originally said `AGENTS.md` "still lists" the JSON step; it never did. Corrected in `execution.md` at archive.

## 8. Diagrams

No `diagrams/` folder and no baseline diagram slot touched.
