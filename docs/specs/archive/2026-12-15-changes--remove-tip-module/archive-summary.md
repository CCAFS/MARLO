# Archive Summary — Remove the TIP module (CHG-TIPRM-001)

**Outcome:** TIP is fully removed: routes, actions, views, assets, menus, data layer, constants, i18n, the Project Partners TIP email, the three specificities and the `tip_parameters` table. 6/6 tasks PASS on the first attempt. Validation PASS after a documentation correction pass.

## 1. Document Control

| Field | Value |
|---|---|
| Spec ID | CHG-TIPRM-001 |
| Archived by | `/akili-archive` on branch `feature/remove-tip-module` (worktree `../MARLO-tip`), not yet merged into `staging` |
| Approval Mode | gated |

## 2. Original Spec Path

`docs/specs/changes/remove-tip-module/`

## 3. Archive Date

2026-12-15

## 4. Final Status

| Item | Status |
|---|---|
| Tasks | 6/6 `[x]` |
| Validation | PASS (after remediation); 0 FAIL |
| `test-report.md` | Not produced; absence accepted in `validation-report.md` §9 (removal with no new behavior) |
| Merge into `staging` | Pending the constitutional review (see §9) |

## 5. Requirements Delivered

| Requirement | Delivered |
|---|---|
| FN-001..003 | TIP routes, main-menu entry and System Admin entry removed; other entries unchanged |
| FN-004 | Project Partners sends no TIP-team email; role emails intact |
| FN-005 | Reports Management renamed off the TIP stage; renders and saves |
| FN-006 / FN-007 | No TIP code left; only `AESConvert` removed from shared code |
| MIG-001..005 | `V2_6_0_20261214_1533__RemoveTipSpecificities.sql`, `V2_6_0_20261214_1534__DropTipParametersTable.sql` |
| NF-001..003 | Clean compile, Checkstyle delta 0, suite 1709/0/0/6; recovery commits recorded (below) |
| OPS-001 | Withdrawn by owner decision: no data kept |
| DOC-001 | 7 domain and baseline docs amended |

## 6. Files Changed Summary

| Area | Change |
|---|---|
| Code (38 files) | 18 deleted, 17 modified, 3 added; +122 / −1,710 |
| Docs (7 files) | admin design and roles catalog, parameters / bi / ai-services agent contexts, `docs/trd/trd.md`, `docs/ux-ui/design.md`; +10 / −19 |

**Recovery commits (NF-003).** Revert the code commits only; **never the migration commit**, whose files Flyway has already applied.

| Commit | Content | Revert to restore? |
|---|---|---|
| `c2054e92e1` | T01 routes, actions, views, assets, menus, parse test | yes |
| `ef787724a0` | T02 data layer, constants, Project Partners TIP email | yes |
| `f66240fa09` | T03 i18n keys | yes |
| `0657f06737` | T04 migrations | **no**: restore through new forward migrations (table re-created empty, specificities re-inserted) |
| `a9f2414122` | T05 docs | optional |

> These hashes are branch hashes. If the branch is squashed or rebased on merge, update this table and `parameters/agent-context.md` with the merged hashes.

## 7. Test Evidence Summary

- **Automated:** `SuperadminMenuTemplatesParseTest` 4/0 (with a recorded red run); `ExceptionEmailTest` sample renamed, still masked; full suite 1709/0/0/6, fresh at validation.
- **Migrations:** throwaway schemas showed counts 9/6 → 0/0 with other rows unchanged, idempotent, no ids, and both falsifiers red.
- **Local smoke (T06):** boot with Flyway applying both migrations; route behavior (P-15); menus; Project Partners PL save (2 role emails, no TIP email).

## 8. Validation Summary

- 21 PASS · 1 WARN · 1 BLOCKED-by-design · 0 FAIL. The BLOCKED item was NF-003, now filled.
- 10 spec-document findings were fixed on 2026-12-14: stale P-5 / OPS-001 text, rollback advice, figures, DOC-001 wording, the FN-001 scenario.

## 9. Accepted Warnings Or Follow-Ups

| Item | Owner / next step |
|---|---|
| FN-005 WARN: "as before" argued, not reproduced on base | accepted |
| Reports Management pre-existing defects: a 64 KB template exceeds the Struts multipart string limit, so the save silently returns INPUT; `save()` inserts a new row on every save | follow-up work (Jira or bugfix spec), not opened yet |
| Constitutional review of `docs/trd/trd.md` and `docs/ux-ui/design.md` | IBD team lead plus one of the PMU, QA or Tech leads, **before the merge into `staging`** |
| Kaizen pending items | `docs/specs/kaizen/changes--remove-tip-module.md`, applied on `staging` |

## 10. Historical Notes

- **Scope changes during proposal.** Full removal, then "disconnect only", then full removal again; the table drop was added by the user.
- **Decisions after specify:**
  - P-5 settled: AICCRA production checked by query, all flags `false`; forks closed by owner decision ("TIP will not be used in any environment").
  - OPS-001 dump withdrawn ("no hay necesidad de mantener los datos").
  - A Decision Log entry records the constitutional edit.
- **P-9 refuted in T06.** `hbm2ddl.auto=validate` is commented out in `hibernate.cfg.xml`, so MARLO's boot never validates the schema; boot evidence proves mappings load only.
- **Budget amended three times, all user-approved:** added LOC (parse test), deleted LOC, review rounds 7 → 8.

## 11. Diagrams

None. The spec has no `diagrams/` folder, and its design made no baseline diagram slot stale.
