# Validation Report — Indicators and Submission Defects (A2-2850..A2-2852)

**Verdict: PASS WITH WARNINGS. 27 PASS, 5 WARN, 0 FAIL, 1 BLOCKED (T07, owner approval, expected).**
No requirement is unmet and no defect was found in the three fixes. The warnings are evidence-strength, hygiene and
documentation items, none of which blocks archive once T07 (spec and tests committed) is done.

## 1. Document Control

| Field | Value |
|---|---|
| Spec ID | BUG-A2850-INDSUB-001 |
| Spec path | `bugfix/a2-2850-indicators-submission` |
| Command | `/akili-validate bugfix/a2-2850-indicators-submission` |
| Date | 2026-12-15 |
| Branch / range | `A2-2850-Fix-indicators-and-submission-bugs`, `0ecb627c40..HEAD` (`7fda29dbad`, `f3ad85f579`, `d80894d675`) |
| Auditor model | sonnet (T3 role) |
| Implementer model | opus (author != auditor holds) |
| Mode | Lite Bug Mode: no `proposal.md` or `execution.md`; the commits predate the spec (Decision Log) |
| Method | Read-only: `git diff`/`show`, grep, source reads, `i18n-check.sh`. No Maven, no run script, no port 8080, no database. Build, suite and live evidence taken from `test-report.md` and the Leader's brief |

## 2. Summary

| Result | Count |
|---|---|
| PASS | 27 |
| WARN | 5 |
| FAIL | 0 |
| BLOCKED | 1 (T07) |

| # | WARN | Where |
|---|---|---|
| W1 | Progress save writes the posted narrative for every posted milestone: a never-filled narrative can move from NULL to `''`, and a stale hidden value overwrites a concurrent edit (advisory) | `ProjectOutcomeAction.java:1952-1955` |
| W2 | FN-001-b proves "not written", not "non-empty value survives" (AWPB held only empty narratives); FN-001 and FN-003 have no committed automated test (accepted gap, DR-4) | `test-report.md` §6, §9 |
| W3 | Change outside the design footprint: a Spanish comment translated to English in the same file | `ProjectOutcomeAction.java:749` |
| W4 | Cross-document figure mismatch: `tasks.md` T04 says 176 test files; the clean recompile on HEAD with the new tests reports 178 | `tasks.md` T04 row |
| W5 | The three fix commits carry no `[SPEC:]` prefix, and the spec folder and two test files are untracked until T07 | git history; Decision Log records it |

## 3. Task Completion

| Task | Status in `tasks.md` | Evidence checked | Result |
|---|---|---|---|
| T01 A2-2851 i18n key | `[x]` | `7fda29dbad`; key present in `global.properties:3409` and 6 custom files | PASS |
| T02 A2-2850 narrative save | `[x]` | `f3ad85f579`; code at `ProjectOutcomeAction.java:1952` | PASS |
| T03 A2-2852 guard + page | `[x]` | `d80894d675`; `ProjectSubmissionAction.java:108-111`, `projectSubmission.ftl` | PASS |
| T04 Gates | `[x]` | Clean recompile, Checkstyle delta 0, hygiene, i18n, FTL parse (brief) | PASS |
| T05 Regression tests | `[x]` | Both test files exist (126 and 146 lines); 7 tests, base 6 red / fix 7 green; suite 1736 run, 0 failures | PASS |
| T06 Live checks | `[x]` | Six scenarios with row ids and before/after snapshots (`test-report.md` §6) | PASS |
| T07 Spec documents commit | `[ ]` | Owner approval pending; `git status` shows the spec folder and both tests as untracked | BLOCKED (expected) |

## 4. File Existence

| Check | Result | Notes |
|---|---|---|
| Every file in design §2 changed | PASS | `git diff --stat`: `ProjectOutcomeAction`, `ProjectSubmissionAction`, `projectSubmission.ftl`, `global.properties`, and the 6 custom files (`alliance`, `test`, `aicrra`, `pabra`, `aiccra3`, `reap`). That is 7 properties files, as written |
| Nothing changed outside the footprint | WARN (W3) | Only extra: `ProjectOutcomeAction.java:749` Spanish comment translated (consistent with the project's translate-comments rule, behaviour-free). Two new test files are in scope per T05 |

## 5. Build Integrity

| Gate | Result | Evidence |
|---|---|---|
| Clean recompile on HEAD with the new tests | PASS | BUILD SUCCESS, 2429 marlo-data + 1073 marlo-web sources, 178 test files (counts match the "healthy run" range in `CLAUDE.md`). Not re-run by the auditor (no Maven allowed) |

## 6. Requirement Coverage

Clauses quoted from `requirements.md`; evidence from `test-report.md` and the code read.

| ID | Clause cleared | Owner | Evidence | Result |
|---|---|---|---|---|
| FN-001-a | "AND IT MUST be stored in that milestone's Progress row" | T02, T06 | Code writes `setNarrativeAchieved` when `Boolean.TRUE.equals(getActualPhase().getUpkeep())`; live row 110953 holds the text | PASS |
| FN-001-a | "BUT the stored narratives of the other milestones of the contribution must NOT change" | T02, T06 | Rows 93157 and 105425 byte-identical. Source check: `projectContributionCrp.ftl:649` always renders the field; `forms.ftl` posts a hidden input with the stored value when not editable, for the current-period and other-period rows alike | PASS |
| FN-001-b | "no `narrative_achieved` value of that phase changes" | T02, T06 | Not-upkeep path adds nothing (guard). Live check unchanged, but every narrative was NULL or empty beforehand | WARN (W2) |
| FN-002-a | "it must NOT be the raw key" | T01, T05, T06 | Key test red/green; live `missingFields` shows "Year Target 3 Achieved value" | PASS |
| FN-003-a | "AND IT MUST NOT create any `submissions` row" and "BUT the AWPB phase must NOT appear submitted afterwards" | T03, T06 | Direct `submit.do` in phase 430: not-authorized page, `submissions` 4880 rows and max id 4993 unchanged, AWPB still offers Submit | PASS |
| FN-003-b | "a submission is stored, as before the fix" | T03, T06 | Row 4994, `Planning`, 2026 | PASS |
| FN-004-a | "AND IT MUST say that sections were still incomplete" and "BUT it must NOT show the not-submitted message" | T03, T06 | Screenshot reviewed; template shows the note on `!completed` inside the `submission?has_content` branch and the not-submitted text only in the `[#else]` | PASS |
| FN-004-b | "each key exists in `global.properties`, and in each programme file" | T05 | `ProjectSubmissionTemplateTest` red/green. Auditor check: 8 `projectSubmission.*` keys present in all 7 files, wording per programme | PASS |
| NF-001 | no new endpoint, parameter, permission, session value | T03 | Diff adds none; guard only narrows | PASS |
| NF-002 / NF-003 | gates and no outgoing mail | T04, T06 | Gates in §5, §7; 0 `was sent after` lines | PASS |

Matrix cross-check: every scenario in requirements §5 (FN-001-a/b, FN-002-a, FN-003-a/b, FN-004-a/b) appears in
`test-report.md` §7, with NF-001..003. No scenario is missing from the matrix.

## 7. Linting & Code Quality

| Gate | Result | Evidence |
|---|---|---|
| Checkstyle delta vs HEAD | PASS | 0 on both changed Java files (2 MethodLength pre-existing) and 0 on both new tests |
| Java hygiene | PASS | brief: ok. The one comment change is Spanish to English |
| i18n | PASS | `i18n-check.sh` now reports "no changed i18n lines" (diff is committed); read by eye: no apostrophe or stray brace in the 8 + 1 new values; `{0} - {1} - {2} by {3}` is a valid MessageFormat |
| FreeMarker parse | PASS | `ProjectSubmissionTemplateTest` parse case green |

### 4R advisory sweep (advisory, not a gate)

| Lens | Observation | Severity |
|---|---|---|
| Readability | The inline comments say why (read-only posts stored value; same rule as the menu button). Good | none |
| Reliability (W1) | Progress save writes `projectMilestone.getNarrativeAchieved()` for every posted milestone. A hidden input holding a NULL narrative posts `''`, so rows can change NULL to `''` (the report notes new empty rows on page load) and a stale hidden value overwrites a concurrent edit. Both match how `expectedValue` and `achievedValue` are already written back (lines 1959-1960); a rows-not-rendered case does not arise because unposted milestones are deleted by the existing loop, as before. Null `getActualPhase()` is not reachable here (the planning branch already depends on the phase). Optional hardening: write only when the posted value differs or is non-null | low |
| Resilience (submit) | `ProjectSubmissionAction.execute` is null-safe on phase and upkeep, unlike `BaseAction.hasPersmissionSubmit` (line 6141, unboxes `getUpkeep()`); a null phase returns `NOT_AUTHORIZED`. Only one project-submission action exists (`submissionManager.saveSubmission` search shows the other submit actions are synthesis/IP/POWB/centre ones, out of scope); the unsubmit action is explicitly out of scope | low |
| Resilience (FTL) | `submission` fields use `!` defaults; `(submission.year?c)!` and `?date` are guarded; `submission?has_content` is the same test the old page used | none |
| Risk | Programmes that do not override `breadCrumb.menu.projectSubmission` and the new keys (e.g. ccafs, fta) now read "Project ..." where the hard-coded text said "Cluster". Intended by FN-004 ("worded per programme"), but a visible wording change | low |

## 8. Design Conformance

| Item | Result | Notes |
|---|---|---|
| DR-1 store narrative in the action, keep replication | PASS | Code matches; `forms.ftl` hidden-input claim confirmed (`value="${customValue}"`, customValue from `s.property`) |
| DR-2 inline null-safe upkeep check, keep `hasPermission("submitProject")` | PASS | `ProjectSubmissionAction.java:110-111`; guard sits before the permission check as designed |
| DR-3 branch the page on the stored submission | PASS | `projectSubmission.ftl`: `submission?has_content`, `completed` only for the note |
| DR-4 live checks for action logic | PASS | Throwaway DB, mail blocked, evidence recorded |
| Cross-document figures | WARN (W4) | "8 keys", "7 files", "6 programme files", "7 tests (3 + 4)", "6 of 7 red", "1736 run, 6 skipped", rows 4994 / 110953 agree between requirements, design, tasks and test-report. Only `tasks.md` T04 says 176 test files against 178 found now (the T04 count predates the two new tests; update to 178) |

**Design Review note:** not UI-heavy. The change replaces hard-coded text on one existing result page with i18n keys and
changes which block renders. No new component, token, layout or CSS/JS (so no cache-busting bump needed). Visual proof
exists as a reviewed screenshot of the result page. No design findings.

## 9. Test Evidence Summary

| Evidence | Result |
|---|---|
| New unit tests (7) | Base 6 red, 1 parse guard green on both; fix 7 green |
| Full suite `-am` | 1736 run, 0 failures, 0 errors, 6 skipped |
| Live scenarios (6) | PASS, no mail sent |
| Accepted gaps | FN-001 and FN-003 have no committed automated test (no mocking harness; DR-4); FN-001-b is weak evidence (W2) |

## 10. Agent Guide / Constitution Impact

| Check | Result |
|---|---|
| `CLAUDE.md`, `AGENTS.md`, `.agents/*`, `docs/trd/trd.md` touched | PASS: none (`git diff --stat 0ecb627c40..HEAD` empty for these paths) |
| Reports under `reports/ai-context/` need an update | PASS: no routing, validation, replication or composition contract changed; the save pipeline is untouched |
| Commit convention | WARN (W5): the three fix commits have no `[SPEC:bugfix/a2-2850-indicators-submission]` prefix; the Decision Log accepts it and leaves rewording to the owner |

## 11. Remediation

| # | Action | Owner | Blocking |
|---|---|---|---|
| R1 | T07: commit the spec folder and both test files, with the `[SPEC:]` prefix (one `marlo-commit` approval) | Owner | Yes, before archive |
| R2 | Done 2026-12-15: `tasks.md` T04 now records 176 as the pre-T05 count and 178 on the validate recompile (W4 closed; the original figure was correct for its moment) | Implementer | No |
| R3 | Optional: harden the Progress write against NULL to `''` churn (W1), only if QA sees audit noise | Tech lead | No |
| R4 | QA retest of the three tickets on the test environment (closes the W2 gap) | QA lead | No |

## 12. Archive Readiness Recommendation

**Ready for archive after T07** (R2 already applied). No FAIL, no unmet requirement, no constitutional
change. Residual risks (business decisions on Progress overwriting AR data, the catalogue year shift, the unsubmit
guard) are already declared out of scope in `requirements.md` §4.
