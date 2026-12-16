# Kaizen Entry — bugfix/oicr-quantification-duplicates

## Document Control

| Field | Value |
|---|---|
| Spec Path | `bugfix/oicr-quantification-duplicates` |
| Date | 2026-12-16 |
| Branch | A2-2840-Fix-read-only-OICR-Alliance-tab |
| Archive Run | 1 |
| Approval Mode | pre-approved |

## Metrics

| Signal | Value | Source |
|---|---|---|
| Tasks executed | 5 of 5 | tasks.md |
| Reviewer FAIL rework attempts | 2 (T05 round 1, T05 round 9) | execution.md — T05 |
| HALTs / FATAL_FAILs | 0 | execution.md |
| Pivots | 1 (T01 — FN-002 versus design §6, two identical rows) | execution.md — ## Pivot Record: T01 |
| Budget tripwires | 4 (test LOC at T01 and T03, production LOC at T02, review rounds at T05), all owner-accepted | execution.md — running totals |
| PRODUCT_BUGs | n/a — no `test-report.md` | — |
| Judgment-day severe findings | 2 confirmed (C-1 citation lines, C-2 migration collation), fixed in 1 round | judgment.md |
| Validation FAIL / WARN | 0 / 3 (accepted) | validation-report.md §2 |
| Tasks closed under `REVIEW_WAIVED` | 0 | execution.md |
| Tasks closed under `REVIEW_SKIPPED` | 0 | execution.md |
| Escaped defects (§3) | 0 in code; 2 spec-text drifts corrected at validation (T05 falsifier, LOC budget row) | validation-report.md §8 |

## Lessons

- **KZ-bugfix--oicr-quantification-duplicates-1 — A SQL match or dedup key must reproduce the Java equality it
  stands for, so it compares text columns as binary.** (Product, Medium)
  - Root cause: the draft migration compared `text` columns with `<=>`. MARLO tables use `latin1_swedish_ci`, which is
    case-insensitive and pad-space, so SQL would have treated "Trained" and "trained" as one value, where Java
    `Objects.equals` keeps them apart. The distinct-count gate used the same comparison, so it could not see the
    difference. Both judges flagged it as severe.
  - Evidence: judgment.md — C-2; design.md DD-4; execution.md — T04 (F1 falsifier: casts removed → red, case check).
  - Standardization: → P1

- **KZ-bugfix--oicr-quantification-duplicates-2 — Text the Leader dictates into a brief is a claim, and it is checked
  like one.** (Product + Methodology, Medium)
  - Root cause: to fix a Reviewer FAIL, the Leader's brief told the Implementer to add a rationale ("`==` on any boxed
    type also fails on null"). Nobody checked it, the Implementer copied it, and the next Reviewer round failed on that
    false clause. The fix was the Reviewer's own wording, used verbatim. One review round (round 9) was spent on text
    no one had verified.
  - Evidence: execution.md — T05, "Reviewer round 2 (round 9 overall, scoped): FAIL … the clause came from the
    Leader's brief, not the Implementer".
  - Standardization: → P2 (local), P3 (upstream)

## Noted, not a lesson

- **Test-LOC budget overran again** (413 vs ~310, then 448 vs ~430) on a 19-case suite run against two DAO variants.
  This is the root cause already recorded as KZ-changes--partner-request-routing-specificity-1 → P4 (`digest-update`).
- **Review-round budget overran** (9 vs 7, amended to 8). Closest match is KZ-changes--password-login-switch-2. It is
  below the bar here because 2 of the rounds were the T05 FAILs counted above. Watch it.
- **The Pivot came from a High `UNVERIFIED` premise (P-3, stale collection) left for execute.** The T01 regression test
  exposed it at its first red run, which was cheap. The specify rules already route `UNVERIFIED` rows to an owner, so
  no new rule is needed.
- **A browser-automation fill error echoed the local test password into the tool output.** The existing local-login
  rule was followed (never repeated), and no artifact holds it. Below the bar; the second instance would make it a
  lesson about filling credentials through the page script rather than the fill tool.
- **Port 8080 was held by another worktree's instance.** This is covered by the existing second-instance practice
  (other cargo ports, stop by PID).

## Pending Items

### P1

| Field | Value |
|---|---|
| Kind | standardization |
| Target | the `marlo-migration` skill (user-level, `SKILL.md`, safe-by-default checklist) |
| Edit | Append: "A match or dedup key on a `text`/`varchar` column compares `CAST(col AS BINARY) <=> …`: MARLO tables are `latin1_swedish_ci` (case-insensitive, pad-space), so a plain `=`/`<=>` merges values Java `equals` keeps apart; the distinct-count gate uses the same binary key." |
| Severity | Medium |
| Status | pending |

### P2

| Field | Value |
|---|---|
| Kind | standardization |
| Target | `.agents/leader.md` |
| Edit | Append: "Text you dictate into a brief (a rationale, a rule, a wording fix) is a claim: verify each factual clause at its source before dispatch, or pass the Reviewer's prescribed wording verbatim and add nothing." |
| Severity | Medium |
| Status | pending |

### P3

| Field | Value |
|---|---|
| Kind | upstream |
| Target | methodology |
| Edit | Leader persona: "Text the Leader dictates into an Implementer brief is a claim. Each factual clause is verified at source before dispatch; a fix for a Reviewer FAIL passes the Reviewer's prescribed wording verbatim and adds nothing." |
| Severity | Medium |
| Status | pending |

### P4

| Field | Value |
|---|---|
| Kind | digest-update |
| Target | KZ-changes--partner-request-routing-specificity-1 |
| Edit | Add `bugfix/oicr-quantification-duplicates` as a source: **recurred in** oicr-quantification-duplicates (19 cases × 2 DAO variants; test LOC 448 vs ~310 first budgeted). Severity stays Medium. |
| Severity | Medium |
| Status | pending |
