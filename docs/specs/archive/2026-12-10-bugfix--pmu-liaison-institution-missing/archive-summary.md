# PMU Liaison Institution Missing Or Dangling — Archive Summary

**Outcome: delivered, with two verification paths accepted unrun.** Admin → Management resolves the PMU liaison
institution of the logged Global Unit, creates it when `crp_cu` does not resolve, repairs the parameter, and no longer
writes a `liaison_users` row without an institution. The fix has been on `staging`, `dev` and `main` since 2026-09-02.
The repair path was verified end to end; the degraded path (T09) and the no-op path (T10) were never run, and the owner
accepted that at archive.

## 1. Document Control

| Field | Value |
|---|---|
| Spec ID | BUG-ADMIN-PMULIAISON-001 |
| Jira | None recorded; the code landed on `A2-2452-Review-optimization-and-dead-code-cleanup-in-MARLO-BaseAction` |
| Owner | IBD Team |
| Archived by | `/akili-archive bugfix/pmu-liaison-institution-missing` on `staging`, with the owner's approval to archive without `test-report.md`, `validation-report.md`, T09 or T10 |

## 2. Original Spec Path

`docs/specs/bugfix/pmu-liaison-institution-missing/`

## 3. Archive Date

2026-12-10

## 4. Final Status

| Item | State |
|---|---|
| Tasks | T01–T08 and T11 done; T09 (degraded path) and T10 (no-op path) not executed, accepted |
| Code | `41b24885f9` (DAOs return an empty list), `aff1cef1a6` (resolution chain, repair, guarded save), 2026-09-02; T11 `46c7bd5f2d` |
| Branches | All three on `staging`, `dev` and `main` |
| Later changes | `944b0f244a`, `957190a7e8`, `02a2eeb95e`, `36d50613f8` touched the same actions, email code only |
| Tests / validation | None authored; not run. Absence accepted by the owner |

## 5. Requirements Delivered

| Requirement | Delivered as | Evidence |
|---|---|---|
| FN-001, FN-002, FN-005 Resolve, create, repair | `resolvePmuLiaisonInstitution`, `repairCrpCuParameter` (`CrpAdminManagmentAction` ~:826, ~:868) | T08 end-to-end run on the affected unit |
| FN-003, FN-004 PMU shape | Created row carries `acronym = "PMU"` and no program link | T08 |
| FN-006 No orphan insert | Save guarded by `hasNewUsers` (~:1364-1372), i18n key in `global.properties` | Code only; T09 not run |
| FN-007 Leader paths | `saveLiaisonUsersForLeader` guard (`CrpProgamRegionsAction` ~:1109) | Code only |
| FN-008 Empty tables | `LiaisonUserMySQLDAO`, `CrpProgramLeaderMySQLDAO` return `super.findAll` | Code |
| NF-002 No change for healthy units | — | Not verified (T10) |

## 6. Files Changed Summary

`CrpAdminManagmentAction`, `CrpProgamRegionsAction`, two DAOs, two managers (`@Transactional` saves), one
`global.properties` key, and `docs/specs/domain/admin/agent-context.md` (T11).

## 7. Test Evidence Summary

No automated test. Manual verification against a live database for T01 and T08, recorded in `tasks.md` §3 and §5.

## 8. Validation Summary

Not run.

## 9. Accepted Warnings Or Follow-Ups

| ID | Item | Where it lives now |
|---|---|---|
| F-1 | Open risk 1: `crp_cu` is trusted without checking its Global Unit (AICCRA_III is in that state) | `docs/specs/domain/admin/proposed-backlog.md` B-04 |
| F-2 | Open risk 2: six role parameters are resolved with no null check into a `NOT NULL` FK on `user_roles` | `proposed-backlog.md` B-05 |
| F-3 | Open risks 3–6 (two PMU definitions, DAOs returning null, two sources of truth, no test) | `design.md` §16 of this archive; risk 4 is also tracked by the `marlo-verify` NULL-LIST check |
| F-4 | T09, T10 never run; open questions 1–5 unanswered | Accepted at archive |

## 10. Historical Notes

- The Decision Log entry of 2026-09-02 says `domain/admin/` held only `agent-context.md`; the formal admin spec files
  were added later (annotated in `requirements.md`).
- The header said "Ready (T08–T11)" until 2026-12-10, although T08 and T11 were already done.

## 11. Diagrams

None.
