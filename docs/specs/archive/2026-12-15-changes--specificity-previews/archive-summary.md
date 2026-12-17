# Archive Summary — Specificity Previews (CHG-SPECPREV-001)

**Outcome:** delivered and validated: PASS with accepted WARNs, no FAIL. Super admins now see the Specificities tab grouped by area, with effect chips, search and filters, and OFF/ON previews for four flags. The save behaviour is the same as before.

## 1. Document Control

| Field | Value |
|---|---|
| Original spec path | `docs/specs/changes/specificity-previews` |
| Archive date | 2026-12-15 |
| Archive path | `docs/specs/archive/2026-12-15-changes--specificity-previews/` |
| Branch | `feature/specificity-previews`, a spec branch. The apply-capable branch is `staging` |
| Approval mode | gated |
| Final status | Complete: 7/7 tasks; validation PASS with accepted WARNs |

## 2. Requirements Delivered

| Group | Delivered |
|---|---|
| FN-001 to FN-008 | Area groups with `visible / total` counts and collapse, an *Other* fallback, effect chips, filters combined with search, the preview panel, degraded mode, stored-key lookup |
| DA-001 / DA-002 | No schema change; rows never leave the form (save parity proven, falsifier 86 soft-deletes) |
| UI-001 to UI-004 | Text keyed in i18n, keyboard and `aria-expanded`, Settings/Roles unchanged, image crop and width |
| NF / SEC / OPS / CT | Images ≤ 110 KB with no personal data; access path unchanged; metadata consistency test; `agent-context.md` amended; 87 keys with an area; 4 previews |

## 3. Files Changed Summary

| Area | Files |
|---|---|
| Java | `utils/specificity/SpecificityMetadata.java`, `SpecificityMetadataLoader.java` (new); `action/superadmin/CrpParametersAction.java` (getters) |
| View / assets | `marloParameters.ftl`, `marloParameters.js`, `superadmin.css` (a scoped, token-only block); 8 PNGs under `global/images/specificities/` |
| Resources | `specificities/specificity-metadata.json` (87 keys); `global.properties` (area, effect, filter, preview and "Appears in" keys) |
| Tests | `SpecificityMetadataTest` (13), `MarloParametersTemplateParseTest` (4) |
| Docs | `docs/specs/domain/parameters/agent-context.md`: preview images, metadata notes, metadata file and the optional step |

Budget at close: prod 961 (~1000, revised twice) · test 366 (~450) · docs 56 (~60) · review rounds 10/11.

## 4. Test Evidence Summary

- Full suite 1722 / 0 failures with `-am`; clean compile; Checkstyle 0.
- Falsifiers observed red in every task.
- Live walkthroughs on a throwaway DB copy for AC-001 to AC-007 and AC-009; probes are scrubbed.
- `/akili-test` was not run. The gates and live evidence above were accepted in its place (see `validation-report.md` §9).

## 5. Validation Summary

`validation-report.md`: 0 FAIL.

| ID | Finding | Resolution |
|---|---|---|
| R1 | Two non-boolean specificities had no metadata | Fixed during validation |
| R2 | No live non-super-admin request for AC-009 | Accepted |
| R3 | Detector URL scan and first-visit pass `Unevaluated` | Deferred to dev |

## 6. Accepted Warnings Or Follow-Ups

| Item | Owner | When |
|---|---|---|
| P-6: one preview URL under `baseUrlCdn` returns 200 | Kenji | after the branch reaches dev |
| R3: detector URL scan at both viewports and the first-visit pass | Kenji | on dev, with P-6 |
| D3: enforce metadata upkeep (option B leaning: a migration-scanning test, changes TRD MO-1) | separate small epic | after merge |
| Recapture the timeline ON preview with visible bars (advisory) | open | optional |

## 7. Historical Notes

- Gate amendments, all approved by Kenji Tanaka and recorded in the spec:
  - AC-003 (2026-12-14): a No row is unreachable under "Only enabled", so the requirement was restated;
  - the budget, raised twice (2026-12-14, 2026-12-15);
  - the `oicrs` area (2026-12-15).
- A second instance on 8081 needed temporary cargo ports in `marlo-web/pom.xml`. The ports were reverted before validation, and the branch does not change `pom.xml`.
- Probe evidence is kept under `probes/` (baseline, area-assignment draft, T04/T05 screenshots, T07 parity).

## 8. Diagrams

None: the spec has no `diagrams/` folder and its design made no baseline diagram slot stale.
