# Kaizen Entry — bugfix/a2-2850-indicators-submission

## Document Control

| Field | Value |
|---|---|
| Spec Path | `bugfix/a2-2850-indicators-submission` |
| Date | 2026-12-15 |
| Branch | A2-2850-Fix-indicators-and-submission-bugs |
| Archive Run | 1 |
| Approval Mode | none recorded (Lite Bug Mode: fixes committed before the spec; no `/akili-execute`) |

## Metrics

| Signal | Value | Source |
|---|---|---|
| Tasks executed | 7 of 7 | tasks.md |
| Reviewer FAIL rework attempts | n/a — no `execution.md` | — |
| HALTs / FATAL_FAILs | n/a | — |
| Pivots | 0 | — |
| PRODUCT_BUGs | 0 | test-report.md |
| Judgment-day severe findings | none recorded | — |
| Validation FAIL / WARN | 0 / 5 (W4 fixed; W1, W2, W3, W5 accepted) | validation-report.md §2 |
| Tasks closed under `REVIEW_WAIVED` | n/a | — |
| Tasks closed under `REVIEW_SKIPPED` | n/a | — |
| Escaped defects (§3) | 0 in code. 1 in evidence: `test-report.md` claimed HTTP 403 for the Progress refusal; QA measured 200 at UAT | test-report.md §6.1 note; Jira A2-2852 comment 45846 |
| Environment incidents | 1: the IDE's Java language server raced the dev-merge clean compile in the main checkout ("error reading …MapperImpl.java"); verified in an isolated worktree instead | session record |

## Lessons

- **KZ-bugfix--a2-2850-indicators-submission-1 — An HTTP status claimed as evidence must be the measured response
  status.** (Product, Medium)
  - Root cause: the S3 Tester and the Leader recorded "Forbidden! (HTTP 403)" from the page title and the
    `ErrorStatusLogInterceptor` "Answered 403" log line. Nobody read the response status. In MARLO, `NOT_AUTHORIZED`
    maps to the global Struts result `403`, which renders `403.ftl` with HTTP 200; the interceptor only logs the
    code. The false claim reached the UAT comment on Jira, and QA found it.
  - Evidence: `test-report.md` §6.1 FN-003-a row and the "Note on the status code"; `struts.xml` global result `403`;
    `ErrorStatusLogInterceptor.logErrorStatus`; Jira A2-2852 comments 45844 (QA) and 45846 (correction).
  - Standardization: → P1

## Noted, not a lesson

- **Spec written after the code (second Lite Bug Mode spec in a week).** The three fix commits carry no `[SPEC:]`
  prefix (W5), and a figure in `tasks.md` went stale when a later task added test files (W4: 176 → 178). Both follow
  from writing the spec retroactively. Below the lesson bar; watch for a third retroactive spec.
- **The IDE language-server race recurred** (first recorded 2026-11-12, already in root `CLAUDE.md` § Concurrency).
  The standard held: the build was moved to an isolated worktree rather than killing the IDE. No new rule needed.
- **QA's retest surfaced two pre-existing i18n defects outside this spec:** stored missing-field text in
  `section_statuses` with a doubled apostrophe (`cluster''s`) from a code path that skips `MessageFormat`, and an
  AICCRA III project showing AICCRA "cluster" wording. Routed to a separate ticket; not this spec's defect.

## Pending Items

### P1

| Field | Value |
|---|---|
| Kind | standardization |
| Target | `.agents/tester.md` |
| Edit | Append: "A claimed HTTP status is the one read from the response (`curl -s -o /dev/null -w '%{http_code}'` or the browser network panel), never the page title or a log line. In MARLO, `NOT_AUTHORIZED` / `NOT_FOUND` on a `.do` page render the error page with HTTP 200 (`struts.xml` global results); only `struts-json.xml` sets the 403 header." |
| Severity | Medium |
| Status | pending |
