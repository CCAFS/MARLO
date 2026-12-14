# Kaizen Entry — enhancement/homepage-banner

## Document Control

| Field | Value |
|---|---|
| Spec Path | `enhancement/homepage-banner` |
| Date | 2026-12-10 |
| Branch | staging |
| Branch Context | default, apply-capable. No `Integration Branch:` pin; `Default Branch: staging`. Every item is left `pending` for the coordinator to apply after owner approval |
| Archive Run | 1 |
| Approval Mode | gated |

## Metrics

| Signal | Value | Source |
|---|---|---|
| Tasks executed | 13 (T01–T13) | tasks.md §3 |
| Reviewer FAIL rework attempts | n/a: pre-AKILI, no `execution.md` | — |
| HALTs / FATAL_FAILs | 0 recorded | — |
| Pivots | 0 | requirements.md §9 Decision Log |
| PRODUCT_BUGs | n/a: no `test-report.md` (absence accepted by the owner) | — |
| Judgment-day severe findings | none run | — |
| Validation FAIL / WARN | n/a: no `validation-report.md` (absence accepted by the owner) | — |
| Tasks closed under `REVIEW_WAIVED` / `REVIEW_SKIPPED` | n/a | — |
| Defects found in manual QA, before `staging` | 1: `save()` inserted an all-NULL row for a Global Unit with no banner; fixed in `ca994f7b86` | tasks.md §3b "Defect found during that pass, and fixed" |
| Misattributed verification | 1: FN-004 was first recorded as verified on the wrong Global Unit | tasks.md §3b FN-004 "with a correction" |
| Drift attributable to this spec | H12: "Draft, 0/17 tasks" although fully shipped; executing the spec would recreate the table and classes | audits/drift-2026-12-10.md H12 |
| Time from ship to spec closure | ~3.5 months (code on `main` 2026-09-01, `d575d81eb9`; spec closed 2026-12-10) | tasks.md §8, git |

## Lessons

- **KZ-enhancement--homepage-banner-1 — Shipping a spec's last task does not close the spec.** (Product, Medium)
  - **Root cause (5W1H):** the spec was written and implemented on 2026-08-28 outside `/akili-execute`, which has the only closure step. The session finished the verification log ("Everything in this spec is now verified. Nothing outstanding.") but never changed the three `**Status:** Draft` rows, never filled `<TICKET-ID>` and never ticked the 12 Definition of Done boxes. The commit flow (`marlo-commit` §5) checks the Jira status at every merge event, and the Jira issue did move to Released Into Live. Nothing checks the covering spec's status at a merge, so the spec stayed in Draft until an audit found it.
  - **Recurrence:** the same audit found that 7 of 11 active specs misstate their state (H12, M29–M34). One of them, `fix-status-justification-ux`, had to close its status rows and DoD at archive (W-3). An earlier sub-threshold signal is in the `auth-flow` entry (L1 table: T15 was "still `[ ]` after shipping"). This is not `KZ-enhancement--homepage-schedule-1`: that lesson covers behaviour changes merged *without* a spec edit. Here the spec was edited in the same changes (§3b, `248fce26f7`, `340ab4a28d`, `c569a5f160`), and that lesson's applied rule would not have caught this.
  - **Evidence:** tasks.md header lines 4, 8 and §8 before this archive; tasks.md §3b closing line; audits/drift-2026-12-10.md H12 and the Active specs row ("7 of 11 specs misstate their state"); `~/.claude/skills/marlo-commit/SKILL.md` §5 (merge events check Jira only).
  - **Standardization:** → P1

- **KZ-enhancement--homepage-banner-2 — A browser save was verified against the wrong Global Unit.** (Product, Medium)
  - **Root cause:** the verification opened `/admin/AICCRA/homepageBannerManagement.do`, but `getCurrentGlobalUnit()` reads the Global Unit from the session, not from the URL. A Global Unit switch in another tab moved the session to `AICCRA_III`, so the save wrote a new empty `AICCRA_III` row. FN-004 was recorded as verified for AICCRA's populated row, which the save never touched. The case was re-run on AICCRA, so it cost rework. It also exposed the empty-row bug by chance. No Tester invariant tells a browser test to confirm the session's Global Unit before a write.
  - **Evidence:** tasks.md §3b, FN-004 "with a correction" and the process note after the defect section; `.agents/tester.md` invariants table (no Global Unit row).
  - **Standardization:** → P2

## Noted, not a lesson

- Three commits are missing from the spec: `ca994f7b86` (fix + `HomepageBannerTest`) is described in §3b without its hash, `282cf46e27` is T12's own commit, and `738d510146` (field spacing, 2026-08-31) came after the log closed and changed the spec in no way. That last one is cosmetic, and the spec does not describe spacing, so it is not a recurrence of `KZ-enhancement--homepage-schedule-1`.
- The implementation commits carry `A2-2398` but no `[SPEC:]` prefix, although the prefix was in use from 2026-08-24 (`f27d22ba3b`). Fold into lesson 1 if it recurs.
- The DoD asks for `mvn checkstyle:check`, which cannot run in this checkout. The §3b log ran checkstyle directly. `CLAUDE.md` › Agent-Lean Verification Commands already documents this, so there is nothing to add.
- DoD items for SonarCloud, Snyk, PMU sign-off and a production check had no evidence for any reviewer to check. Watch whether other archives close the same items "without evidence". If they do, the template's DoD may list gates nobody runs.
- The download action logs "not on disk" when the folder is unreadable (§3b OPS-001). This is a follow-up in archive-summary F-1, not a process signal.

## Pending Items

### P1

| Field | Value |
|---|---|
| Kind | standardization |
| Target | `.claude/skills/marlo-commit/SKILL.md` §5 (lives at `~/.claude/skills/marlo-commit/SKILL.md`, outside the repository), after the "The following don't trigger the check" list |
| Edit | Add: "**Covering spec at merge.** At a merge into `staging` of work that belongs to a spec (a `[SPEC:]` prefix, or a spec whose tasks the commits implement), open that spec's `tasks.md`: if every task is done, flip its `**Status:**` rows, fill the ticket field and tick the Definition of Done in the same merge, or recommend `/akili-archive`. A Jira status of Released Into Live with a spec still in Draft is drift." |
| Severity | Medium |
| Status | applied (2026-12-10) |

### P2

| Field | Value |
|---|---|
| Kind | standardization |
| Target | `.agents/tester.md`, the invariants table (append as its last row, after **Test cleanup on phased data**; personas are append-only) |
| Edit | Append the row: `\| **Session Global Unit before a write** \| Before each browser save, confirm the session's Global Unit (the acronym in the header logo URL), not the one in the request URL: actions read getCurrentGlobalUnit() from the session, and a unit switch in another tab silently sends the write to another unit \|` |
| Severity | Medium |
| Status | applied (2026-12-10) |
