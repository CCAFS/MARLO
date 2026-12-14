# Retire The COVID-19 Impact Section — Archive Summary

**Outcome: delivered, with one waiver.** The project COVID-19 impact section is gone: screen, report, routes, validation, completeness hook, persistence layer, three specificities, two permissions and their grants. The two data tables keep their 9 CCAFS rows. Everything shipped on 2026-10-01 in `8eb54b733d`. The FN-004 before/after human check never ran, because its baseline was never captured, and the owner waived it at archive. No test or validation report exists; the owner accepted their absence.

## 1. Document Control

| Field | Value |
|---|---|
| Spec ID | CHG-RETIRE-COVID19 |
| Owner | Kenji Tanaka |
| Approval mode | `gated` |
| Archived by | `/akili-archive changes/retire-covid19-impact-section` on `staging` |

## 2. Original Spec Path

`docs/specs/changes/retire-covid19-impact-section/`

## 3. Archive Date

2026-12-10

## 4. Final Status

| Item | State |
|---|---|
| Tasks | T01–T05 done. T05 step 4b not run (superseded, waived) |
| Code on `staging` | `8eb54b733d` (T01–T05), `0fd11dd9fe` (independent migration re-run record), both 2026-10-01 |
| Branch | Committed on `A2-2578-…` by user decision and reached `staging` with no merge commit (`execution.md` → *Archive note*) |
| Migration | `V2_6_0_20261001_0821__RetireCovid19ImpactSection.sql` |
| Tests / validation | Not run; absence accepted by the owner |

## 5. Requirements Delivered

| Requirement | Delivered as | Evidence |
|---|---|---|
| FN-001 No menu entry, validation or completeness for the section | Menu line, both `case IMPACTS`, `validateProjectImpactCovid()`, `IMPACTS` enum value removed | T01–T03 diffs; Reviewer PASS each |
| FN-002 No report card or report route | Card, action, `.prpt` and route removed | T01 sweep |
| FN-003 Retired routes answer as unmapped | — | T05 step 4a: both 404, live control 200, unknown control 404 |
| FN-004 Other sections unchanged | Diff read only | T02 `git diff -U0`; **human before/after check waived** (T05 step 4b) |
| NF-001 No reference left | — | Closing sweep 2026-10-01 and 2026-12-10: no source hit |
| NF-002 Clean build, no new Checkstyle violation | — | Clean recompile with file counts; delta 0 (T01–T03) |
| DA-001…DA-004, MIG-001 | One DML-only migration, matching by key | T04: two double runs on throwaway schemas, decoys intact, run 2 changes 0 rows, four reds observed |

## 6. Files Changed Summary

| Task | Change | Size |
|---|---|---|
| T01 | 5 files deleted (2 actions, view, JS, `.prpt`); `struts-projects.xml`, `menu-projects.ftl`, `boardSummaries.ftl` edited | 8 files, −792 |
| T02 | `ProjectImpactsValidator` deleted; section validator, `BaseValidator`, `ValidateProjectSectionAction`, `BaseAction`, web `APConstants` edited | 6 files, +1 / −231 |
| T03 | 13 marlo-data files deleted (models, DAOs, managers, 2 `.hbm.xml`); `SectionStatus` chain, enum, `Permission`, data `APConstants`, `hibernate.cfg.xml` edited | 23 files, +2 / −1,308 |
| T04 | New migration | 1 file, +115 |
| T05 | 17 i18n keys from `global.properties` + 5 `custom/*.properties`; `docs/ux-ui/design.md` line 161 | 7 files, −121 |

Whole commit `8eb54b733d`: 47 files, +502 / −2,463, spec documents included. Budget (`design.md` §12): 5 tasks and one rework round (T04), both within it. LOC added: 118 raw lines, 115 of them the migration, of which 17 are SQL statements and the rest its header comments. That is under the 60-line tripwire in code and over it in raw lines; `execution.md` kept no budget tally.

## 7. Test Evidence Summary

| Evidence | Result | Source |
|---|---|---|
| `test-report.md` | Not produced — absence accepted by the owner | — |
| Unit suite (regression, after T01 + T02) | 296 run, 0 failures | `execution.md` → *Safety check* |
| Migration, two independent double runs | Green; idempotent; decoys intact | `tasks.md` T04, `execution.md` T04 |
| Retired routes on the local stack | 404 / 404, with live and unknown controls | `tasks.md` T05 step 4a |

## 8. Validation Summary

| Area | Result |
|---|---|
| `validation-report.md` | Not run; absence accepted by the owner |
| Evidence the owner accepted instead | 404 checks against live and unknown routes; migration run twice on a throwaway schema; Judgment Day APPROVED (round 1 of 2); clean closing sweep |

## 9. Accepted Warnings Or Follow-Ups

| Id | Item | Disposition |
|---|---|---|
| W-1 | FN-004 before/after check (T05 step 4b) never ran: baseline not captured, completeness logic changed on purpose in `d5538b6e5f`..`dbcb21ae57` | Waived by the owner at archive |
| W-2 | Untagged follow-up `5fac60cd5c` (2026-10-02) removed the §4 out-of-scope COVID-19 fields | Recorded in `requirements.md` §4, `tasks.md` T05, `execution.md` → *Archive note*; kaizen P3 |
| W-3 | `has_covid_analysis` and `relevance_covid` columns remain; `report-orchestrator` reads one (`oicr.repository.ts:184`) | Accepted; a column drop is a separate change |
| W-4 | `project_impacts`, `project_impacts_categories`, `section_statuses.project_impact_id` and its FK remain | By design (DA-004); the table drop is a later change |
| W-5 | Pre-existing jfree `Log.error` in `ProjectSectionValidator` (discarded at runtime) | Outside this spec |
| W-6 | OQ-2 (AICCRA FSRP rows) open | Non-blocking: the migration matches by key and is idempotent |

## 10. Historical Notes

- The section had been unreachable since 2022: only CCAFS enabled it, for 2020–2021.
- T04 attempt 1 failed both lens Reviewers (a `category = 2` filter that could under-delete; a rollback note that contradicted §7) and passed on attempt 2. The real grant FKs are `ON DELETE CASCADE`, so the original falsifier was amended.
- The spec stayed at the T05 HITL pause from 2026-10-01 to 2026-12-10; `audits/drift-2026-12-10.md` M32 flagged it.
- After the move, two documents cite the old path: `audits/drift-2026-12-10.md` M32 and the archived `epic--design-language-baseline/tools/check-baseline.sh` (lines 602–604). Both are history and are not rewritten.
- Kaizen retrospective: `docs/specs/kaizen/changes--retire-covid19-impact-section.md`.

## 11. Diagrams

None. The spec has no `diagrams/` folder, and its design made no baseline diagram slot stale.
