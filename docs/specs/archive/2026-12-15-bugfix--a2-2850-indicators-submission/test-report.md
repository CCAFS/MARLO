# Indicators and Submission Defects (A2-2850..A2-2852) — Test Report

**Overall status: PASS for every requirement in scope. No product bug found.**

- **FN-002 and FN-004-b** are proven by JUnit tests that are red on base `0ecb627c40` and green on the fix (6 of 7
  tests; the seventh is a parse guard, green on both by design).
- **FN-001, FN-003 and FN-004-a** have no unit harness (no mocking library; DR-4). They are proven by live checks on
  a throwaway database, with QA's reproductions on the test environment (2026-12-14) as the red.
- **Full `-am` suite:** `Tests run: 1736, Failures: 0, Errors: 0, Skipped: 6`, BUILD SUCCESS.
- **No mail left the machine** (NF-003): 0 `was sent after` lines; the two notification attempts were refused by the
  blocked mail host.

## 1. Document Control

| Field | Value |
|---|---|
| Spec ID | BUG-A2850-INDSUB-001 |
| Spec path | `bugfix/a2-2850-indicators-submission` |
| Command | `/akili-test bugfix/a2-2850-indicators-submission` |
| Date | 2026-12-15 |
| Code under test | Branch `A2-2850-Fix-indicators-and-submission-bugs` at `d80894d675` |
| Environment | Unit: main checkout, Maven offline, JDK 17. Live: worktree `../MARLO-a2850` (detached at `d80894d675`), Cargo/Tomcat on `localhost:8080`, MySQL schema `zz_a2850` (clone of the test-environment copy `pr2733_live`, 623 tables and 31 routines matching the source; Flyway applied the 2 TIP migrations), own autosave folder, mail hosts `127.0.0.1:1` |
| Reference sections | `docs/trd/trd.md`: none. `docs/ux-ui/design.md`: none. The fixes restore existing screens |

## 2. Summary

| Item | Result |
|---|---|
| Suites | 2, run in parallel: S1 backend unit (JUnit), S2 live E2E (browser) |
| Testers | 2 × `akili-tester` on `sonnet`. The fixes were written on `opus`, so author ≠ tester holds; the wrapper's own binding (`opus`) was overridden per the Tester model rule, step 2 |
| Leader inline work | Environment only (DB clone, worktree, server start) and adjudication (tree state check, screenshot review). No test authored by the Leader |
| Skills | S1: `marlo-verify` (Gates 2 and 5). S2: none beyond the brief. Effort `medium` |
| Tests added | `MilestoneMessageKeysTest` (3), `ProjectSubmissionTemplateTest` (4) |
| Product bugs | 0 |
| Environment note | The first clone source (`zz_ptu_prod`) carried two phase-type-unification migrations unknown to this branch, so Flyway refused to start. The clone was redone from `pr2733_live`, whose migration history matches `staging` |

## 3. Backend Unit Tests (S1)

| Test | Scenario | Base `0ecb627c40` | Fix |
|---|---|---|---|
| `MilestoneMessageKeysTest.everyMilestoneKeyTheValidatorUsesExistsInGlobalProperties` | FN-002-a | red: `keys used by ProjectOutcomeValidator but missing from global.properties: [projectOutcomeMilestone.requeried.achievedValue]` | green |
| `MilestoneMessageKeysTest.programmeFilesOverridingTheValueSiblingsAlsoOverrideTheAchievedValue` | FN-002-a | red (6 programme files listed) | green |
| `MilestoneMessageKeysTest.theAchievedValueMessageFormatsTheMilestoneNumberAndIsNotTheRawKey` | FN-002-a | red | green |
| `ProjectSubmissionTemplateTest.everyTemplateKeyExistsInGlobalProperties` | FN-004-b | red | green |
| `ProjectSubmissionTemplateTest.programmeFilesThatRenameThePageCarryEveryPageString` | FN-004-b | red | green |
| `ProjectSubmissionTemplateTest.theTemplateHasNoHardCodedEnglishFromTheOldPage` | FN-004-b | red: `old hard-coded sentence is back` | green |
| `ProjectSubmissionTemplateTest.theTemplateParsesUnderTheStrutsLikeConfiguration` | NF-002 (parse) | green (old template was valid) | green |

- Base run: `Tests run: 7, Failures: 6, Errors: 0, Skipped: 0`. Fix run: `Tests run: 7, Failures: 0, Errors: 0, Skipped: 0`.
- Red method: the 7 properties files and `projectSubmission.ftl` were swapped to base, run, and restored from a saved
  copy; afterwards `git diff HEAD` was empty.
- Tester deviation (accepted): the programme-override rule applies to custom files defining a value-labelled sibling
  (`expectedValue`, `expectedUnit`, `expectedGenderSocialNarrative`). `custom/fta.properties` defines only
  `requeried.expectedNarrative`, so the literal "any sibling" rule would fail it for a reason unrelated to the bug. A
  sanity assertion requires at least 5 matching files.
- Checkstyle on the two new files: 0 violations.
- Full suite: `Tests run: 1736, Failures: 0, Errors: 0, Skipped: 6`, BUILD SUCCESS (run twice, both green).

## 4. Frontend Unit Tests

Not planned. The change touches no JavaScript or CSS.

## 5. Integration Tests

Not planned separately. The live checks in §6 exercise the action → manager → database path.

## 6. E2E Tests (S2, live, SuperAdmin `marlosadmin`, AICCRA)

| Scenario | Steps | Observed | Result |
|---|---|---|---|
| FN-001-a | C102077 PDO Indicator 1, Progress 2026 (`projectOutcomeID=33296`, phase 430): typed `QA-A2850-FN001 progress narrative test 20261215` in the 2026 narrative, Save, reload | Field shows the text; `project_milestones` 110953 (phase 430) holds it; rows 93157 (2024) and 105425 (2025) byte-identical before and after | PASS |
| FN-001-b | Same contribution, AWPB 2026 (`33295`, phase 429), Save without changes | All pre-existing narratives in phase 429 unchanged; two new empty 2026 rows created by the page load (existing behaviour) | PASS (weak: every narrative there was NULL or empty before) |
| FN-002-a | `/marlo-web/validateProjectSection.do?projectID=102080&sectionName=contributionsCrpList&phaseID=431` | `missingFields` contains "Year Target 3 Achieved value" / "Year Target 4 Achieved value" four times; the raw key is absent | PASS |
| FN-003-a | `submit.do?projectID=102076&phaseID=430` opened directly | "AICCRA \| C102076 - Permission denied!"; `submissions` stayed at 4880 rows, max id 4993; AWPB still offered "Submit cluster" | PASS |
| FN-003-b | C102076 AWPB 2026 (incomplete, 6 of 7), menu Submit → Ok | Row 4994: project 102076, `Planning`, 2026, `unsubmit` NULL | PASS |
| FN-004-a | Result page of FN-003-b | "The cluster has been successfully submitted / It was submitted with sections still incomplete. / Cluster title C102076 - Senegal Agriculture / Submission date Planning - 2026 - Dec 15, 2026 by MARLO SuperAdmin"; no not-submitted message (screenshot reviewed by the Leader) | PASS |

Evidence: `/tmp/a2850-e2e/` (screenshots `fn001a_*`, `fn002a_*`, `fn003a_*`, `fn003b_fn004a_*`; before/after SQL
snapshots `snapA_*`, `snapB_*`). Not committed: local evidence only.

**Data restored:** the test narrative was cleared in Progress and in the replicated AR row (110854), both set back to
NULL. The test submission was undone with *Request changes*, so row 4994 now has `unsubmit = 1`. Page-load rows
110953, 110966 and 110967 remain; they are created by existing behaviour, not by the fixes.

**Server log:** no exception caused by the tests other than 2 `MailConnectException: Couldn't connect to host, port:
127.0.0.1, 1` lines, which are the submit and unsubmit notifications refused by the blocked mail host.

### 6.1 AICCRA III retest of QA's steps (S3, 2026-12-15)

QA confirmed A2-2850 and A2-2852 on AICCRA III (cluster C102093, IRI 1.1, phases 444 Planning, 445 Progress,
446 Reporting). S3 repeated those steps on the fix, same server and database, with a separate `akili-tester` on
`sonnet`. The contribution ids differ from QA's (42440/42441/42442 in this copy against 42548/42549 on the test
server); cluster and indicator are the same.

| Scenario | QA saw on 2026-12-14 (before the fix) | Observed on the fix | Result |
|---|---|---|---|
| FN-001-a | Progress text gone after reload, shown in Reporting | Text still in Progress after reload; row 110968 (42441, phase 445, 2026) holds it | PASS |
| FN-001-b | — | Planning rows of 42440 (110140, 110141, 110142, 110175) unchanged, all NULL | PASS |
| FN-002-a | (checked on AICCRA) | Validation for phase 446 lists "Year Target 1/2/3 Achieved value"; raw key absent | PASS |
| FN-003-a | `submit.do?projectID=102093&phaseID=445` accepted; Planning showed "was submitted" | "Forbidden!" page (the Struts `403` result; the HTTP status is 200, see the note below); `submissions` stayed at 4881 rows, max id 4994; Planning still offers "Submit team" | PASS |
| FN-003-b, FN-004-a | Result page said "The cluster is still incomplete…" although the submission was stored | "The Technical Implementation Team has been successfully submitted / It was submitted with sections still incomplete. / Technical Implementation Team title P1 / Planning - 2026 - Dec 15, 2026 by MARLO SuperAdmin"; row 4995 | PASS |

**Restored:** the test text was cleared on all 17 rows it reached (0 rows left); submission 4995 undone with
*Request changes* (`unsubmit = 1`). Page-load rows 110961–111035 remain. Mail: 0 `was sent after`, 2
`MailConnectException` (submit, unsubmit). No other error in the log apart from the expected "Answered 403" line and a local PDF fetch
timeout on submit.

**Note on the status code (corrected 2026-12-15, after QA's retest):** this report first read the refusal as HTTP 403.
It is not. `ProjectSubmissionAction` returns `NOT_AUTHORIZED`, whose global Struts result `403` renders
`/WEB-INF/global/pages/error/403.ftl` with HTTP 200. `ErrorStatusLogInterceptor` only logs "Answered 403" and records the
code in the log context; it does not set the response status. QA measured 200 on aiccratest. Every `NOT_AUTHORIZED` in
MARLO answers this way, and FN-003 asks for `NOT_AUTHORIZED` with no stored submission, which holds.

**Observations (out of scope, for the owner):**
- Replication copied the Progress 2026 narrative into the 2026 row of every later phase, 446 to 461 (Reporting 2026
  through Reporting 2031). On AICCRA III the milestone years agree across phases, so no `year` changed here, unlike
  the AICCRA case in §10.
- The other milestone rows of the saved form went from NULL to an empty string (validation W1). No non-empty
  narrative changed.

Evidence: `/tmp/a2850-e2e/aiccra3/` (`before.txt`, `s3_*.png`). Not committed.

## 7. Coverage & Traceability

| Requirement | Scenario | Test Type | Test File or Command | Result | Gap or Notes |
|---|---|---|---|---|---|
| FN-001 | FN-001-a | E2E live | S2, `/tmp/a2850-e2e/snapA_*` | PASS | No unit harness (DR-4) |
| FN-001 | FN-001-b | E2E live | S2, `snapB_*` | PASS | Phase held no non-empty narrative |
| FN-002 | FN-002-a | Unit + E2E | `MilestoneMessageKeysTest`; S2 validate output | PASS | — |
| FN-003 | FN-003-a, FN-003-b | E2E live | S2 | PASS | No unit harness (DR-4) |
| FN-004 | FN-004-a | E2E live | S2 screenshot | PASS | — |
| FN-004 | FN-004-b | Unit | `ProjectSubmissionTemplateTest` | PASS | — |
| NF-001 | — | Review | `design.md` DR-2 | n/a | Checked by `/akili-validate` |
| NF-002 | — | Gates | T04 gates; parse test; full suite | PASS | — |
| NF-003 | — | E2E live | log grep `was sent after` = 0 | PASS | — |

## 8. Remediation

None required.

## 9. Accepted Gaps

- FN-001 and FN-003 have no committed automated test, because MARLO has no mocking library and the actions take
  dozens of injected managers (DR-4). Live checks plus QA's retest on the test environment close them.
- FN-001-b proves "not written", not "a non-empty value survives", because the AWPB phase held no non-empty narrative.

## 10. Observations (out of scope, recorded for the owner)

- The Progress save replicates the narrative into AR (phase 431) row 110854 and rewrites its `year` from 2027 to
  2026, the row whose CRP milestone carries the shifted catalogue year (requirements §4). Pre-existing replication
  behaviour; the business decision and the catalogue data review remain open.
- `validateProjectSection.do` lives at `/marlo-web/validateProjectSection.do`, not under `/projects/{crp}/`.
