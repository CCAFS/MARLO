# Indicators and Submission Defects (A2-2850..A2-2852) — Tasks

**Spec ID:** BUG-A2850-INDSUB-001
**Status:** Done (2026-12-15) — UAT passed on aiccratest (QA retest 2026-12-15), archived the same day
**Last Updated:** 2026-12-15
**Implements design:** docs/specs/bugfix/a2-2850-indicators-submission/design.md
**Branching:** `A2-2850-Fix-indicators-and-submission-bugs`, from `origin/staging` at `0ecb627c40`, `--no-track`.
**Target merge:** staging (then main per the release process).

| Task | What | Status |
|---|---|---|
| T01 | A2-2851 i18n key | `[x]` committed `7fda29dbad` |
| T02 | A2-2850 Progress narrative save | `[x]` committed `f3ad85f579` |
| T03 | A2-2852 submit guard and result page | `[x]` committed `d80894d675` |
| T04 | Verification gates (NF-002) | `[x]` 2026-12-15: clean recompile BUILD SUCCESS (2429 + 1073 + 176 test files, before T05 added two; 178 on the validate recompile), Checkstyle delta 0, hygiene ok, i18n ok, FTL parse ok |
| T05 | Regression tests: key-existence (FN-002, FN-004-b) and FTL parse | `[x]` 2026-12-15: `MilestoneMessageKeysTest` (3) + `ProjectSubmissionTemplateTest` (4); base 6 of 7 red, fix 7 of 7 green; full `-am` suite 1736 run, 0 failures (test-report §3) |
| T06 | Live local checks FN-001, FN-003, FN-004-a | `[x]` 2026-12-15: all six live scenarios PASS on `zz_a2850`, 0 mails sent (test-report §6) |
| T07 | Spec documents commit | `[x]` 2026-12-15: approved by the owner; committed with the two regression tests |

## Execution Context

| Item | Value |
|---|---|
| Live worktree | `../MARLO-a2850` (detached at the branch head), port 8080, `mysql.database=zz_a2850`, own `autosave.folder`, mail hosts pointed at an unreachable address |
| Test command | `mvn -q -o -pl marlo-web -am test -Dtest=<Class> -Dsurefire.failIfNoSpecifiedTests=false`; full suite `mvn -o -pl marlo-web -am test` in the main checkout |
| Login | Local development login, localhost only |
| Concurrency | No Maven run beside an active agent; never `run-marlo-java17.sh` in the worktree |
