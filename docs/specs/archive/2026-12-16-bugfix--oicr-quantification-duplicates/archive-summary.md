# Archive Summary — OICR quantification duplicates (A2-2841)

**Outcome:** delivered. An OICR save no longer appends duplicate quantifications to later phases. A
backup-first migration removes the 18,201 duplicates already stored. Validation passed with 3 accepted WARNs.

## 1. Document Control

| Field | Value |
|---|---|
| Spec ID | BUG-OICR-QUANT-001 |
| Jira | A2-2841 (Ready For UAT); shares branch and QA cycle with A2-2840 |
| Branch | `A2-2840-Fix-read-only-OICR-Alliance-tab` (last spec commit `ff8b082432`) |
| Merged into `dev` | `2b62c56bca` (code and migration); not yet in `staging` or `main` |
| Approval Mode | pre-approved; every escalation stopped for the owner |

## 2. Original Spec Path

`docs/specs/bugfix/oicr-quantification-duplicates`

## 3. Archive Date

2026-12-16 → `docs/specs/archive/2026-12-16-bugfix--oicr-quantification-duplicates/`

## 4. Final Status

| Gate | Result |
|---|---|
| Tasks | 5 of 5 `[x]` |
| Judgment-day (design) | APPROVED after 1 fix round (2 confirmed severe findings, both fixed) |
| Validation | PASS, 0 FAIL, 3 WARN accepted by the owner |
| UAT | pending (QA on `dev`) |

## 5. Requirements Delivered

| ID | Delivered behaviour |
|---|---|
| FN-001 | An unchanged save adds no row to any later phase (incl. 569, 44, 0, empty fields) |
| FN-002 | A new value appears once in every later phase; two identical rows count as one value (amended) |
| FN-003 | An edit replaces the old value forward, including when a later phase already holds the new value |
| FN-004 | A delete removes the value from later phases, number 0 and empty comments included |
| FN-005 | The quantification type is copied, never used for matching |
| FN-006 | Rows that exist only in a later phase, the Reporting → upkeep path and type-only differences behave as specified |
| MIG-001..003 | Backup-first, binary-exact, idempotent cleanup |
| NF-001..002 | Callers unchanged; forward-only replication; Flyway naming |

## 6. Files Changed Summary

| File | Change |
|---|---|
| `ProjectExpectedStudyQuantificationManagerImpl.java` | Null-safe value match (`Objects.equals`), type copy, in-memory set kept in step (DD-7); +70/−59 |
| `ProjectExpectedStudyQuantificationManager.java` | Edit overload with previous values; +16 (CRLF kept) |
| `ProjectExpectedStudiesAction.java` | Snapshot of previous values before an edit; +13/−1 |
| `ProjectExpectedStudyQuantificationManagerImplReplicationTest.java` | New, 19 cases × 2 DAO variants |
| `V2_6_0_20261216_1312__RemoveDuplicateStudyQuantifications.sql` | New, backup table `project_expected_study_quantifications_bkp_a2841` + binary-keyed delete |
| `reports/ai-context/persistence-replication-managerimpl.md` | Risk Checklist item 6 (boxed values compared with `Objects.equals`) |

## 7. Test Evidence Summary

| Evidence | Result |
|---|---|
| Regression suite | red on base (36 runs, 29 failures), green after (38 + 6 = 44, 0 failures) |
| Migration on throwaway copies | 4,547 rows kept, 18,201 backed up; second run 0/0; byte-exact restore; F1/F2/F3 falsifiers red |
| Live (T05) | 4 steps PASS on a full data copy; the pre-fix build added 112 rows on one unchanged save |

No `test-report.md` (`/akili-test` not run) — accepted.

## 8. Validation Summary

PASS. Two spec-text drifts corrected during validation (T05 falsifier wording, production-LOC budget row). See
`validation-report.md`.

## 9. Accepted Warnings Or Follow-Ups

| # | Item | Owner |
|---|---|---|
| WARN-1 | P-15: the DB user on test/production needs `CREATE TABLE` for the backup table | Owner, before the production release |
| WARN-2 | Confirm the `dev` deploy applied `2.6.0.20261216.1312` and created the backup table | Owner / QA |
| WARN-3 | No `test-report.md` | Accepted |
| Follow-up | Drop `project_expected_study_quantifications_bkp_a2841` in a later release (decision D1) | Later release |
| Follow-up | P-13: `ExpectedStudiesItem` (REST) edits by save-new + delete-old; unreachable while `/api/*` is not routed | Watch |

## 10. Historical Notes

- One Pivot (T01): FN-002 contradicted design §6 when a phase holds two identical rows. The owner amended FN-002 so that
  identical rows count as one value. DD-7 was added after that.
- Four budget tripwires (test LOC twice, production LOC, review rounds); the owner accepted each one.
- The judgment-day caught a migration that compared `text` under the case-insensitive, pad-space latin1 collation. It
  would have merged "Trained" and "trained". The migration now compares binary values.
- T05 closed on review round 9 without a tenth round, by owner decision. The last edit equals the Reviewer's prescribed
  text verbatim.

## 11. Diagrams

The spec has no `diagrams/` folder and changes no baseline diagram slot.
