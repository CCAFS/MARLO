# Archive Summary — Indicators and Submission Defects (A2-2850..A2-2852)

**Outcome: delivered.** All three defects are fixed, regression-tested, validated with 0 FAIL, and passed QA's UAT retest
on aiccratest on 2026-12-15. Remaining open items are business decisions, not defects of this spec.

## 1. Document Control

| Field | Value |
|---|---|
| Spec ID | BUG-A2850-INDSUB-001 |
| Original spec path | `docs/specs/bugfix/a2-2850-indicators-submission/` |
| Archive path | `docs/specs/archive/2026-12-15-bugfix--a2-2850-indicators-submission/` |
| Archive date | 2026-12-15 |
| Branch | `A2-2850-Fix-indicators-and-submission-bugs` (from `origin/staging` `0ecb627c40`, `--no-track`) |
| Jira | A2-2850, A2-2851, A2-2852 (QA test cases A2-2853, A2-2854, A2-2855: Done) |
| Final status | Done — merged into `dev` (`e11af88e23`), UAT passed; PR to `staging` pending |

## 2. Requirements Delivered

| Requirement | Ticket | Delivered | Evidence |
|---|---|---|---|
| FN-001 Progress save keeps the achieved narrative; Planning untouched | A2-2850 | Yes | `f3ad85f579`; live S2 (AICCRA) and S3 (AICCRA III) PASS; QA retest PASS |
| FN-002 `projectOutcomeMilestone.requeried.achievedValue` resolves in every programme | A2-2851 | Yes | `7fda29dbad`; `MilestoneMessageKeysTest`; QA retest PASS (AICCRA C102080, AICCRA III C102093) |
| FN-003 `submit.do` in a Progress phase returns `NOT_AUTHORIZED` and stores nothing | A2-2852 Part 1 | Yes | `d80894d675`; live S3 PASS; QA retest PASS |
| FN-004 Result page reflects the stored submission, i18n-keyed, programme wording | A2-2852 Part 3 | Yes | `d80894d675`; `ProjectSubmissionTemplateTest`; QA retest PASS |

## 3. Files Changed

No `execution.md` (Lite Bug Mode: the fixes were committed before the spec). From `git diff --stat 0ecb627c40..HEAD`,
docs excluded: 12 files, +360 / −13.

| Area | Files |
|---|---|
| Java | `ProjectOutcomeAction.java` (+ one Spanish comment translated), `ProjectSubmissionAction.java` |
| View | `projectSubmission.ftl` |
| i18n | `global.properties` + `alliance`, `test`, `aicrra`, `pabra`, `aiccra3`, `reap` |
| Tests | `MilestoneMessageKeysTest.java` (3), `ProjectSubmissionTemplateTest.java` (4) |

## 4. Test Evidence

| Suite | Result |
|---|---|
| S1 JUnit regression | 7 tests: 6 of 7 red on the base, 7 of 7 green on the fix; full `-am` suite 1736 run, 0 failures |
| S2 Live, AICCRA (local copy) | PASS, 0 mails sent |
| S3 Live, AICCRA III, QA's steps (local copy) | PASS |
| Dev merge check (`e11af88e23`) | Clean compile; full suite 1832 run, 0 failures, 6 skipped |
| UAT on aiccratest (QA) | A2-2850, A2-2851, A2-2852 Parts 1 and 3: PASSED |

**Correction after UAT:** `test-report.md` first read the Progress refusal as HTTP 403. QA measured HTTP 200: the
Struts `403` result renders `403.ftl` with status 200, and `ErrorStatusLogInterceptor` only logs "Answered 403". The
report was corrected; FN-003 (`NOT_AUTHORIZED`, nothing stored) was never affected. Jira A2-2852 comment 45846.

## 5. Validation Summary

PASS WITH WARNINGS: 27 PASS, 5 WARN, 0 FAIL. The report's one BLOCKED row (T07, owner approval of the spec commit) was
resolved by `f47a06bb56`; W4 (176 vs 178 test files) was fixed in `tasks.md`.

## 6. Accepted Warnings And Follow-Ups

| Item | Decision |
|---|---|
| W1 Progress save may turn a never-filled narrative from NULL into `''`; a stale hidden value can overwrite a concurrent edit | Accepted (advisory; the same pattern as every MARLO section save) |
| W2 No committed automated test for FN-001 and FN-003; FN-001-b proves "not written" only | Accepted (DR-4); covered by live S2/S3 and UAT |
| W3 Spanish comment translated outside the design footprint | Accepted (project rule: translate, never delete) |
| W5 The three fix commits carry no `[SPEC:]` prefix | Accepted (pushed history; Decision Log) |
| Progress save replicates the narrative forward into Reporting and later years, overwriting them | Business decision pending (A2-2850) |
| Part 2: server-side completeness check for roles other than Super Admin | Business decision pending (A2-2852) |
| The same Progress guard on *Request changes* (unsubmit) | Business decision pending (A2-2852) |
| AICCRA milestones changing year between Progress and AR | Catalogue data for PMU, not code |
| Stored missing-field text with a doubled apostrophe, and AICCRA III projects showing AICCRA ("cluster") wording | Out of scope; to a separate ticket (found by QA in the A2-2851 retest; pre-existing) |

## 7. Historical Notes

- The spec was written after the code, at the owner's request to run the AKILI validation, so there is no
  `proposal.md` or `execution.md`.
- Live testing ran on a throwaway clone (`zz_a2850`) in a separate worktree, both removed after the dev merge.
- No other active spec describes the changed behaviour (requirements Decision Log), so none was amended.

## 8. Diagrams

None: the spec has no `diagrams/` folder and no baseline diagram slot was made stale.
