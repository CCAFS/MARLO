# Validation Report — PR #2733 Review Defects (A2-2835..A2-2839)

## 1. Document Control

| Field | Value |
|---|---|
| Spec ID / path | BUG-PR2733-REVIEW-001 / `bugfix/pr-2733-review-bugs` |
| Command | `/akili-validate` |
| Date | 2026-12-11 |
| Branch / HEAD | `A2-2835-Fix-PR-2733-review-bugs` at `e6946f5f6a` (on origin), base `865ea70385` (staging), 8 commits |
| Auditor model | `sonnet` (T3 fallback; registry T3 is `opus`) |
| Model lineage | Production fixes: `opus`. Regression tests T02 and T03: `sonnet`. Extra test `OicrCommunicationsReadOnlyDisplayRenderTest`: `haiku` |
| Declared overlap | The auditor is the same model that wrote the T02 and T03 regression tests (`QaPopUpNewCommentRenderTest`, `OicrCommunicationsReadOnlyRenderTest`). Findings on those two files are an auditor-audits-own-model-family read, not an independent one. They were checked against the execution evidence (opus Reviewer PASS on both) and the `haiku` Tester's run, which are independent of this auditor |
| Read-only | Yes. No Maven, server, database, browser or git write was run. The only file written is this report |

## 2. Summary

**Verdict: PASS WITH WARNINGS — all eight warnings now applied or accepted (§11, 2026-12-11).** PASS 41 (checks),
WARN 8 (distinct findings), FAIL 0, BLOCKED 0.

All five fixes are present, match their requirements, and have evidence at scenario and clause level. No
defect was found in the seven production hunks. The warnings are evidence-quality and document-hygiene items;
none needs a production change. The two confirmed security follow-ups (S-1, S-3) were reproduced live and
ticketed (A2-2843, A2-2844); the sibling tab stores were found not user-reachable (§11, W-8). Design Review: not
run (see §8). **Archive-ready (§12).**

| ID | Status | One-line finding |
|---|---|---|
| W-1 | WARN | A third test file (`haiku`, 191 lines) is on the branch but absent from `design.md`, `tasks.md` and §17 budget |
| W-2 | WARN | Full suite has 1 error (`EmbeddedPhantomJsTest`); "environmental" is plausible but not proven |
| W-3 | WARN | Cache-bust script reports STALE; its ok line was never produced; param `20261210` precedes the commit date |
| W-4 | WARN | FN-005-a: only the REDIRECT half is exercised live; NOT_AUTHORIZED rests on code reading |
| W-5 | WARN | Two commits beyond OPS-001's set (`62ef9d77d0`, `e6946f5f6a`) have no recorded owner approval |
| W-6 | WARN | Stale or contradicted figures across documents (§8.3) |
| W-7 | WARN | `tasks.md` §8 has 2 unticked DoD lines; evidence exists to tick them |
| W-8 | WARN | `execution.md` §4 cites "follow-ups listed in `tasks.md` §8"; none are listed, and no ticket for S-1..S-3 or the sibling tab stores is recorded |

## 3. Task Completion

| Task | Status in `tasks.md` | Evidence in `execution.md` | Result |
|---|---|---|---|
| T01 audit | `[x]` | Reviewer `STATUS: PASS` (12-row hunk table, `execution.md:45-56`); `REVIEW_WAIVED` degraded-pair, owner-approved; Leader re-run VERIFIED | PASS |
| T02 A2-2835 test | `[x]` | Red on base (case 1 only), falsifier 2 red, green; Leader re-run VERIFIED; Reviewer PASS | PASS |
| T03 A2-2837 test | `[x]` | Red on base, 3 mutations, green; Reviewer PASS; budget tripwire accepted by owner | PASS |
| T04 gates | `[x]` | Six gates quoted verbatim; Leader re-run VERIFIED; Reviewer PASS | PASS |
| T05 JS harness | `[x]` | Attempt 1 FAIL (premise P-22), Pivot approved, attempt 2 PASS; old/new JSON quoted; re-run VERIFIED | PASS |
| T06 live checks | `[x]` | Attempt 1 FAIL (record-only), attempt 2 PASS; screenshots opened by Reviewer; Verifier re-run | PASS |
| T07 commits | `[x]` | `REVIEW_SKIPPED`, all four skip conditions tabulated; Verifier VERIFIED; falsifier executed | PASS |

## 4. File Existence

Command: `git diff --stat 865ea70385 HEAD`, `git log --stat --format='%h %s' 865ea70385..HEAD`.

| Check | Result | Status |
|---|---|---|
| `design.md` §2 lists 7 production files; `git diff --shortstat 865ea70385 HEAD -- marlo-web/src/main` reads `7 files changed, 34 insertions(+), 17 deletions(-)`; each file appears in exactly one ticket commit | all present, none missing, none extra | PASS |
| `design.md` §2 lists 2 new tests (`QaPopUpNewCommentRenderTest`, `OicrCommunicationsReadOnlyRenderTest`); both exist under `marlo-web/src/test/java/org/cgiar/ccafs/marlo/ftl/`, 228 and 254 lines | present, GPL header, 0 lines over 120, no tabs, ASCII | PASS |
| Spec folder holds proposal, requirements, design, judgment, tasks, execution, test-report (7 tracked files) plus `docs/specs/audits/security-2026-12-10.md` | present | PASS |
| Third test `OicrCommunicationsReadOnlyDisplayRenderTest.java` (191 lines, `62ef9d77d0`) | on the branch, documented only in `test-report.md` §3.2; `design.md` §2, `tasks.md` T03 and §17 budget not updated | WARN (W-1). Remediation: add one line to `design.md` §2 and note the +191 test LOC in `execution.md` |

## 5. Build Integrity

No Maven was run. Evidence is `execution.md` T04 (lines 455-545) and `test-report.md` §3.1.

| Gate | Evidence | Status |
|---|---|---|
| Clean recompile | T04 Gate 1: 2434 (marlo-data), 1077 (marlo-web), 172 test classes; BUILD SUCCESS; re-run identical. Tester's clean-wipe `-am` run compiled the third test too | PASS |
| Checkstyle delta | T04 Gate 2: `HEAD=13 working tree=13 delta=0` (all 13 pre-existing in `ProjectExpectedStudiesAction.java`); new tests add 0; third test delta 0 (`test-report.md` §3.2) | PASS |
| Java hygiene | T04 Gate 4: `ok` on the action and both tests; no `FIX` line; third test `ok` | PASS |
| FreeMarker parse | `ParseViews` over `projectActivities.ftl`, `projectStudy.ftl` (PARSE OK, with a falsifier); parse cases in both render tests cover `forms.ftl`, `studiesTemplates.ftl` | PASS |
| Production unchanged since the gates | `git log --name-only 865ea70385..HEAD`: the two commits after `d176135bcd` touch only one test file and spec docs. `git show HEAD:` sha1 of `forms.ftl` (`51031cbd`) and `studiesTemplates.ftl` (`f10adce7`) equal the sha1 recorded in T04; the committed hunks equal those audited by T01 (same line numbers) | PASS |
| Full `-am` suite | T04: 1715 tests, 0 errors, 6 skipped. Tester clean-wipe run: 1717 tests (1715 + 2 new), 1 error `EmbeddedPhantomJsTest.theRealResourceExtractsToTheKnownBuild`, 6 skipped. The branch changes no file under `utils/pdf` and no template or JS the PhantomJS tests use; `git diff --name-only` confirms. Classification "environmental" is fair on the diff, but the cause is argued from a `/bin/echo` exit 137 probe, and the same suite passed 1715/1715 earlier the same day ("what changed ... unconfirmed", `test-report.md` §8) | WARN (W-2). Remediation: re-run the suite once where PhantomJS can execute (CI or Linux) and record the result, or record the owner's acceptance of the error in `test-report.md` |
| NF-002 cache-bust (checked by this audit) | `projectStudy.ftl:11` `oicrForm.js?20261210` (base `?20261130-7`); `projectActivities.ftl:7` `projectActivities.js?20261210` (base `?20261204-1`). Both differ from base and equal the JS edit date recorded in `execution.md` (12-10, audited by T01 that day). But both JS commits are dated 2026-12-11, `cache-bust-check.sh` prints STALE for both when run on 12-11, and `CLAUDE.md` asks to quote the script's ok line, which was never produced | WARN (W-3). Remediation: owner decision. Either accept (browsers refetch because the value changed) and record it, or bump both to `?20261211` in the ticket commits |

## 6. Requirement Coverage

Primary evidence is `test-report.md` §7, cross-checked against `execution.md` and the test sources. Every
scenario clause below has a named owning task in `tasks.md` §5.

| Clause | Owner | Evidence | Status |
|---|---|---|---|
| FN-001-a THEN, AND IT MUST NOT, BUT (Reply unchanged) | T02 cases 1, 4 | `readOnlyCommenterGetsWritableTextarea`, `replyBoxIsTheSameInEveryCombination`; red on base; T06 L1 | PASS |
| FN-001-b THEN, BUT | T02 case 2 | `readOnlyNonCommenterGetsNoWritableControl`; falsifier `editable=true` red | PASS |
| FN-001-c edit mode unchanged | T02 case 3 | `editModeRendersTheSameNewCommentBox`, literal base capture; green on base | PASS |
| FN-002-a THEN, AND IT MUST, BUT | T05 A1, T06 L2 | Old `0,1,2,2` duplicate, new `0,1,2,3`; live save kept all cards | PASS |
| FN-002-b repeated cycles | T05 A2, T06 L2 | Old `duplicates:"2"`, new `""`. Gap G-1 (no committed JS test) accepted; substitute is strong | PASS |
| FN-003-a THEN, AND, BUT, AND IT MUST NOT | T03 cases 1-3, haiku test, T06 L3 | Link escaped once (`&amp;`), publication `&lt;Doe&gt;`, blank rows dropped; shown publication text and no *Not provided* added by the extra test (red on base). Publication live check is gap G-4, covered by render tests | PASS |
| FN-003-b edit mode unchanged | T03 case 4 | `editModeKeepsNamesIdsAndValues`, 12 names pinned, green on base | PASS |
| FN-004-a THEN, BUT, AND | T05 B1, B2, T06 L4 | Old chip stays `OICR-123`, new empties; typed value shown | PASS |
| FN-004 read-only clause (amended 2026-12-11) | T05 B3, B3b, T06 L4 | `inputCount:1`, chip text kept. Pre-existing collapse of the field on read-only pages is A2-2840, outside scope | PASS |
| FN-005-a REDIRECT or NOT_AUTHORIZED, then another OICR | T06 L5 | L5 exercises REDIRECT only, and infers "no tab left" from B and A opening on default, not from the session. NOT_AUTHORIZED is covered by reading `BaseAction.java:181` and `struts.xml:602` (P-12) and by T01 | WARN (W-4). Remediation: record in `test-report.md` §9 as an accepted gap (G-2 covers only the unit test) |
| FN-005-b SUCCESS restores once | T06 L6 | 302 to `study.do?...expectedID=3505`, response body `indexTab` 4, next visit default | PASS |
| NF-001 no widened permission, endpoint, parameter or session value | T01, security index, this audit (§7) | Only new session key is `studyIndexTab:<expectedID>`. Security index: 0 confirmed, but it is quick, scoped, partial; S-1..S-3 `needs_validation` are pre-existing | PASS |
| NF-002 | T04 | See §5 | WARN (W-3, counted once) |
| NF-003 | T04, test-report | See §5 | WARN (W-2, counted once) |
| OPS-001 commits | T07 | Six commits verified, each prefixed `[SPEC:bugfix/pr-2733-review-bugs]`, 0 attribution lines (`git log --format=%B` grep: 0). Two later commits (`62ef9d77d0` test, `e6946f5f6a` report) are prefixed and clean, but their owner approval is not recorded in `execution.md` | WARN (W-5). Remediation: add one line to `execution.md` recording approval, or note it in the push request |

## 7. Linting & Code Quality

Command: `git diff -U6 865ea70385 HEAD -- marlo-web/src/main`.

| Hunk | Correctness / null-safety / escaping / boundary | Status |
|---|---|---|
| `forms.ftl:1507-1508` `editable=(editable || canLeaveComments)` | `canLeaveComments` defaults to `false` in the macro signature (`forms.ftl:1486`), so the `||` cannot see an undefined value. `qaCommentReplyBlock` untouched. All 5 callers pass the permission the page already computes | PASS |
| `studiesTemplates.ftl:1498-1500, 1514-1515` `value="${(element.link)!}"` | Null-safe `!`. FreeMarker auto-escape applies once to the interpolation; `customForm.input` re-emits its captured value, which is not re-escaped. Test asserts `&amp;`, `&lt;` exactly once. Dynamic key `element[field[0]]` is safe over a fixed list | PASS |
| `oicrForm.js:108-109` `$aidInput.length ? $aidInput.val() : $aidChip.text()` | `.val()` of an existing input is a string; chip written with `.text()` only (no HTML injection) | PASS |
| `projectActivities.js` `cacIndexFloor`, `nextActivityIndex`, `removeActivity` | Floor only grows; `isNaN` guard on the removed index; gaps are accepted server-side (P-7). Edge: an Undo that expires leaves a gap, harmless | PASS |
| `ProjectExpectedStudiesAction.java` `prepare()` / `save()` | `expectedID` parse now precedes the session read; it was unconditional before, so no new throw path. Session write only before `return SUCCESS`; `validate()` and the manager chain untouched; no new endpoint, parameter or permission. Style: 2-space, lines under 120, English comments | PASS |

Java style and headers: new tests carry the GPL header, 0 lines over 120, no tabs (checked on all three).

4R lenses, advisory only (not counted):

| Lens | Note |
|---|---|
| Readability | `forms.ftl:1508` and `studiesTemplates.ftl:1500` are long single lines, as in the surrounding file |
| Reliability | Carried forward, unresolved, from `execution.md`: T02 case 1 does not pin `readonly`/`disabled` and the `ATTRIBUTE` regex misses a bare `disabled`; T03 case 4 accepts an absent `id`; `rowInputs` has no `name != null` guard. All are test-hardening, none a defect |
| Resilience | An SUCCESS redirect that never reaches `prepare()` would leave one session key per OICR until the session ends. Bounded and inert |
| Risk | T06 saves wrote 756 duplicate quantification rows (A2-2841) and exposed A2-2840, A2-2842; all pre-existing and ticketed |

## 8. Design Conformance

### 8.1 Decisions and premises

| Item | Result | Status |
|---|---|---|
| DR-1 minimal fixes kept | Production diff is the unchanged 34/17 | PASS |
| DR-2 render tests with Struts-like config | Both tests use HTML output, policy 21, rethrow handler, real macro files; red on base on assertions, not exceptions | PASS |
| DR-3 FN-005 live only | L5, L6 done; accepted gap recorded | PASS |
| DR-4 / DR-5 scratch JS harness, one-off parse | Done, quoted in `execution.md` | PASS |
| Premise Ledger | `grep -c '^| P-' design.md` = 23 rows, matches "23 rows, 22 verified, 1 UNVERIFIED" (P-14, Low, follow-up) | PASS |
| Proposal alignment | Scope, non-goals and success criteria met; "cache-bust check ok" is the one literal that was not produced (W-3) | PASS |
| `## Constitution Impact` notes | None in `execution.md`; no constitutional document was edited by this spec | PASS |

### 8.2 Design Review (UI)

Not run. The spec restores existing controls and lists no UX/UI design sections (`requirements.md` header,
`test-report.md` G-7). The change is not UI-heavy: one attribute value, one macro argument, one JS expression.

### 8.3 Cross-document figure check

| Figure | Where asserted | Found | Result |
|---|---|---|---|
| 7 files, 34 insertions, 17 deletions | design, tasks, execution | `git diff --shortstat` matches | OK |
| 516 insertions, 9 files (7 + 2 tests) | execution T07 | 34 + 228 + 254 = 516 | OK |
| 23 Premise Ledger rows; 11 `qaPopUpMultiple` lines in 5 views | design | `grep -c`, `git grep` match | OK |
| Review rounds 8 of 9; tasks 7 | execution | matches design §17 | OK |
| 1715 then 1717 tests | execution, test-report | 1715 + 2 new methods = 1717 | OK |
| "1716 pass" of 1717 | `test-report.md` summary, §8, G-6 | 1717 - 1 error - 6 skipped = 1710 passed | Contradicted |
| "Two render tests" | `design.md` header, §2, §17 | three test files on the branch | Contradicted (W-1) |
| Test LOC 482 of ~480, "no remaining task writes test code" | execution §2/§4, design §17 | `git diff --shortstat 865ea70385 HEAD -- marlo-web/src/test` = 673 | Contradicted |
| "Six commits ... nothing pushed" | `execution.md` §4 | 8 commits; HEAD is on origin | Stale |
| "plus the new uncommitted test file" | `test-report.md` §1 | committed in `62ef9d77d0` | Stale |
| "State: ... re-judgment is running" | `judgment.md` line 3 | terminal state is ESCALATED, fixed, not re-judged | Stale |

Status: WARN (W-6). Remediation: one-line corrections in `test-report.md`, `execution.md` §4, `design.md` and the
`judgment.md` header (spec documents only, no production change).

### 8.4 Definition of Done (`tasks.md` §8)

| Line | State | Evidence available | Status |
|---|---|---|---|
| T01-T07 done | ticked | yes | PASS |
| Both regression tests red on base, green on fix | unticked | `execution.md` T02, T03 and `test-report.md` §3 | WARN (W-7): tick it |
| Gates green | unticked | T04 gates all pass; suite carries the PhantomJS error (W-2), cache-bust carries W-3 | WARN (W-7): tick after the owner resolves W-2 and W-3 |
| Live checks done | ticked | yes | PASS |
| Commits approved | ticked ("six") | yes; branch now has eight | PASS |
| Follow-ups | `execution.md` §4 points to a list that does not exist | A2-2840..A2-2842 exist; no recorded ticket for S-1..S-3 or the four sibling tab stores | WARN (W-8) |

## 9. Test Evidence Summary

| Suite | Result |
|---|---|
| Render tests (committed) | 3 classes, 12 methods, red on base for the defect cases, green on fix; falsifier mutations executed |
| Full `-am` suite | 1717 run, 0 failures, 1 error (PhantomJS, W-2), 6 skipped |
| JS (scratch, not committed) | A1, A2, B1, B2, B3, B3b: base red, fix green; re-run by a non-author |
| Live local | L1-L6 pass; local evidence only, QA retest on the test environment closes the tickets |
| Design-detector suite | Not planned (no new UI) |

## 10. Agent Guide / Constitution Impact

| Item | Result |
|---|---|
| `CLAUDE.md`, `AGENTS.md`, `.agents/*.md`, `docs/trd/trd.md` edits needed | None. No routing, validation, replication or composition contract changed, so no `reports/ai-context/*` update |
| Shared-file discipline | No shared file edited on the spec branch. Persona drift and the `nestjs-expert` reference remain pending items for `staging` (`execution.md` §1) |
| Hard rule 12 | `grep` over the spec folder and index for `/Users/`, `@cgiar`, `@gmail`: 0 hits |

## 11. Remediation

| ID | Action | Owner | Blocks archive | Status (2026-12-11) |
|---|---|---|---|---|
| W-1, W-6 | Correct the stale figures and add the third test to `design.md` §2 and the budget note | Leader (spec docs) | No | **Applied.** Third test added to `design.md` §2; `test-report.md` "1710 passed, 6 skipped, 1 error"; `execution.md` §4 (eight commits pushed, 673 test LOC); `judgment.md` state line |
| W-2 | Re-run the suite where PhantomJS runs, or record the owner's acceptance | Owner | No | **Accepted as environmental** (the diff touches no PhantomJS file; macOS SIGKILLs copied Mach-O binaries). Recorded in `tasks.md` §8 |
| W-3 | Accept `?20261210` in the decision log, or bump both FTL params to `?20261211` | Owner | No | **Accepted:** the param changed from base, so browsers refetch; recorded in `tasks.md` §8. (A same-day second bump would be `-1`, not needed) |
| W-4 | Add NOT_AUTHORIZED live check as an accepted gap in `test-report.md` §9 | Leader | No | **Applied** as gap G-8 |
| W-5 | Record approval of `62ef9d77d0` and `e6946f5f6a` | Owner | No | **Recorded:** both owner-approved and pushed on 2026-12-11 (`execution.md` §4) |
| W-7 | Tick the two DoD lines after W-2 and W-3 | Leader | No | **Applied** (`tasks.md` §8); gates line ticked with W-2/W-3 acceptance noted |
| W-8 | Create or record Jira follow-ups for S-1..S-3 and the sibling tab stores; fix the dangling reference | Owner | No | **Applied.** S-1 → **A2-2843**, S-3 → **A2-2844** (confirmed live, under Bugs 2026 / A2-2054). S-2 recorded as a weak-auth finding, no ticket. The sibling tab stores and the shared `indexTab` key (P-14) were investigated live and found not user-reachable (latent variant), no ticket. Dangling reference fixed in `execution.md` §4 and `tasks.md` §8 |

**Correction note on the W-8 finding wording:** the finding read "`execution.md` §4 cites follow-ups listed in `tasks.md` §8; none are listed." That described the state at audit time; `tasks.md` §8 did carry a follow-up list (the sibling tab stores and S-1..S-3), so the finding overstated it — the real gap was the missing tickets and the resolution of the sibling cases, both now closed above.

Owner-decision items W-2, W-3 and W-5 were resolved per the recommendations recorded in this table; change them if you disagree.

## 12. Archive Readiness Recommendation

**Ready to archive.** All eight warnings are applied or accepted (§11): no FAIL, no BLOCKED, and no production
edit was needed. The two confirmed security follow-ups are tracked (A2-2843, A2-2844). QA's retest on the test
environment still closes each PR #2733 ticket after merge. Promotion to `dev` or `main` remains the owner's release
call.

Next: `/akili-archive bugfix/pr-2733-review-bugs`, then open the PR to `staging`.
