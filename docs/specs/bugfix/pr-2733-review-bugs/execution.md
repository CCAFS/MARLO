# PR #2733 Review Defects (A2-2835..A2-2839) — Execution Log

## 1. Document Control

| Field | Value |
|---|---|
| Spec ID | BUG-PR2733-REVIEW-001 |
| Spec path | `bugfix/pr-2733-review-bugs` |
| Branch | `A2-2835-Fix-PR-2733-review-bugs`, base `865ea70385` (second worktree) |
| Approval Mode | pre-approved through `/akili-validate` (owner reply "si, sigue así", 2026-12-10). Local database saves, `PRODUCT_BUG`, HALT, Pivot, the budget tripwire, `FATAL_FAIL`, `REVIEW_WAIVED`, every commit and every push still stop |
| Started | 2026-12-10 |
| Leader | `opus` (session model). The same session wrote the five fixes before this spec existed |
| Implementer | `akili-implementer` wrapper (`sonnet`) |
| Reviewer | `akili-reviewer` wrapper (`opus`); `sonnet` for T01, because T01 audits code written on `opus` |
| Persona drift | `akili doctor --agents` (akili-specs v2.48.0) reports all four personas `UNMARKED`. `implementer.md` carries no 60-tool-call bound or checkpoint contract. Not fixed here: `.agents/*.md` are shared files, so a fix is a pending item for `staging` (Shared-File Write Discipline). The same run reports `nestjs-expert` as retired at `AGENTS.md:454` and `CLAUDE.md:370`; that is also pending for `staging` |

## 2. Budget Tracking

Budget from `design.md` §17: 7 tasks, ~380 test LOC (T02 ≈ 180, T03 ≈ 200), 9 review rounds (T01 1, T02 2, T03 2,
T04 1, T05 1, T06 2, T07 0).

| After task | Tasks closed | Test LOC | Review rounds | Within budget |
|---|---|---|---|---|
| T01 | 1 of 7 | 0 of ~380 | 1 of 9 | yes |
| T02 | 2 of 7 | 228 of ~380 (T02 alone: 228 against ~180, +27 %) | 3 of 9 (T01 1, T02 1, T05 1) | yes. Projection: if T03 overruns like T02 (~250), the total passes ~380 at T03 |

## 3. Task Execution History

### BUG-PR2733-REVIEW-001-T01 — Independent audit of the existing fix diff

| Field | Value |
|---|---|
| Final status | PASS (degraded-pair: opus author / sonnet auditor), waiver approved by the owner |
| Date | 2026-12-10 |
| Attempts | 1 (no Implementer: the task is the audit itself) |
| Files changed | none (read-only audit) |
| Requirements covered | FN-001..FN-005 (fix hunks), NF-001, NF-002 |
| Auditor | `akili-reviewer` wrapper, model overridden to `sonnet`, effort `high`. The fixes were written on `opus` |

**Reviewer verdict: `STATUS: PASS`.** Hunk table as returned (abridged to file, requirement and verdict; the full
report is quoted in the Leader's session):

| # | file:line (working tree) | Requirement | Verdict |
|---|---|---|---|
| 1 | `ProjectExpectedStudiesAction.java:200-201` (key constant) | FN-005 | PASS |
| 2 | `ProjectExpectedStudiesAction.java:909-924` (`prepare`) | FN-005-a, FN-005-b | PASS |
| 3 | `ProjectExpectedStudiesAction.java:2340-2343` (write removed from the top of `save()`) | FN-005-a | PASS |
| 4 | `ProjectExpectedStudiesAction.java:2640-2643` (write before `return SUCCESS`) | FN-005-b | PASS |
| 5 | `projectActivities.js:14-17`, `:863-872` (`cacIndexFloor`, `nextActivityIndex`) | FN-002-a, FN-002-b | PASS |
| 6 | `projectActivities.js:962-966` (`removeActivity`) | FN-002-a | PASS |
| 7 | `projectActivities.ftl:7` (`?20261210`) | NF-002 | PASS |
| 8 | `forms.ftl:1507-1508` | FN-001-a, FN-001-b, FN-001-c | PASS |
| 9 | `studiesTemplates.ftl:1498-1500` (`oicrLink`) | FN-003-a, FN-003-b | PASS |
| 10 | `studiesTemplates.ftl:1514-1515` (`oicrPublication`) | FN-003-a, FN-003-b | PASS |
| 11 | `oicrForm.js:108-109` | FN-004-a | PASS |
| 12 | `projectStudy.ftl:11` (`?20261210`) | NF-002 | PASS |

The Reviewer also reported: no permission widened and no endpoint, parameter or session value added beyond
`studyIndexTab:<expectedID>`; `validate()` and the manager save chain untouched (Hard rule 2); no `*.json` path
(Hard rule 3); new comments in English (Hard rule 8). It read the FTL references for NF-002 and did not run the
cache-bust script; T04 runs it.

**Evidence re-run (Leader-inline): VERIFIED.** `grep -c '^@@'` over the diff file → 14 hunks. Rows 2 and 5 each cover
two hunks (`@@ -905` + `@@ -915`; `@@ -12` + `@@ -858`), so all 14 are accounted for. `git diff --shortstat
865ea70385` → `7 files changed, 34 insertions(+), 17 deletions(-)`, which matches the audited diff.

**ADVISORY** (recorded only, as returned):
- Risk: `safeguard.ftl:44,47` also calls `qaPopUpMultiple`, a fifth screen that P-3 did not list. See the Pivot Record
  below.
- Reliability: FN-003 depends on `value="${...}"` being escaped exactly once under the Struts view configuration
  (P-13). The diff cannot prove it; T03 does.
- Readability: in read-only mode `customForm.input` may render a hidden `allianceOicr` input, so the read-only branch
  of `refreshAid` may not be the one taken. The value is the same, so FN-004 is unaffected.

**Spawns:** reviewer 1 call, 40,580 tokens, ended `partial`. The brief carried a literal `DIFF_PLACEHOLDER` instead of
the diff (a Leader error), and the Reviewer correctly refused to give a verdict. It was resumed with the diff file path,
and ended `complete` at 24 calls and 86,878 tokens in total. No attempt was consumed, because the error was in the
brief and the work had not failed.

**Decisions made:**
- The auditor runs on `sonnet` because the fixes were written on `opus`. That makes the pair `degraded-pair` against
  the registry's T3 (`opus`).
- Execute-time spec edits (factual correction of P-3, not a change to any requirement's meaning):
  - `design.md` §1 diagram, §8, §16 trigger line and P-3: five screens, `safeguard.ftl:44,47` added;
  - `proposal.md` §9 Blast Radius rows *Live path?* and *Siblings*;
  - `tasks.md` T06 L1: the Safeguards screen added.
  - Sweep forward: `grep -n -i "four screens\|four QA"` over `design.md` and `proposal.md` → 0. `judgment.md` keeps the
    old wording as frozen history.
  - Sweep backward: P-3 is cited by `tasks.md` T06 only.

**Issues encountered:** the brief error above.

## REVIEW_WAIVED: BUG-PR2733-REVIEW-001-T01

| Field | Value |
|---|---|
| flag | `degraded-pair` |
| cause | The audited code was written on `opus`, the registry's T3 model, so an `opus` Reviewer would be `same-model`. No other host is installed for cross-host dispatch, so the audit ran on `sonnet`, the T3 fallback |
| approved by | the owner, in chat at the T01 continue gate, 2026-12-10 ("si, hazlo", after the recommendation to approve) |
| verification that stood in | Leader-inline re-run: 14 hunks against 12 table rows, `git diff --shortstat 865ea70385`, both exit 0 |
| models | author `opus` (the fixes) / auditor `sonnet` |

## Pivot Record: BUG-PR2733-REVIEW-001-T06 (premise P-3)

- **Blocker:** P-3 said four views call `qaPopUpMultiple`. The T01 Reviewer found a fifth, `safeguard.ftl:44,47`.
  Re-run: `git grep -n qaPopUpMultiple 865ea70385 -- "*.ftl"` → 11 lines (10 calls in 5 views plus the definition
  `forms.ftl:1486`).
- **Impact:** Low, as P-3's *If false* cell predicted ("T06 checks one more screen"). The fix sits in the shared macro,
  so FN-001 already covers the fifth screen. No requirement, design decision or other task changes.
- **Revised direction:** T06 L1 also checks the read-only Safeguards section. The spec edits are listed under T01
  *Decisions made*.
- **No ADR affected.**
- **Approval:** approved by the owner in chat at the T01 continue gate, 2026-12-10 ("si, hazlo"). The amended spec stands.

**T01 continue gate (2026-12-10):** the owner approved the degraded-pair waiver and the P-3 pivot ("si, hazlo"). At
the owner's request, A2-2835..A2-2839 moved from `Open` to `In Progress` (transitions 291, then 161; ids read with
`getTransitionsForJiraIssue` before use). Next eligible: T02 and T05 (in parallel; T05 runs no Maven), then T03.

### BUG-PR2733-REVIEW-001-T02 — A2-2835 render test

| Field | Value |
|---|---|
| Final status | PASS |
| Date | 2026-12-10 |
| Attempts | 1 |
| Files changed | `marlo-web/src/test/java/org/cgiar/ccafs/marlo/ftl/QaPopUpNewCommentRenderTest.java` (new, 228 lines, new `ftl` test package). `forms.ftl` swapped to base and back for the red run only |
| Requirements covered | FN-001 (FN-001-a, FN-001-b, FN-001-c) |
| Spawns | `akili-implementer` (`sonnet`, effort medium, skills `marlo-verify`, `tdd`); `akili-reviewer` (`opus`, lens checklist) |

**Implementer verification (attempt 1).** Sweep `grep -rln -E "qaPopUpMultiple|New comment" marlo-web/src/test`
before the file was added → no hit. Command
`mvn -q -o -pl marlo-web -am test -Dtest=QaPopUpNewCommentRenderTest -Dsurefire.failIfNoSpecifiedTests=false`:

| Run | `forms.ftl` | Maven exit | Result |
|---|---|---|---|
| Red (also falsifier 1: the base line is `editable=editable`, the only `forms.ftl` hunk) | base `865ea70385` | 1 | `Tests run: 5, Failures: 1`; only `readOnlyCommenterGetsWritableTextarea` (case 1): `java.lang.AssertionError: a read-only form must give a commenter one New comment textarea expected:<1> but was:<0>`. Cases 2, 3, 4 and the parse case pass on base, so the case 3 and 4 literals are the base capture |
| Falsifier 2 | fixed, line 1508 `editable=true` | 1 | `Tests run: 5, Failures: 1`; only `readOnlyNonCommenterGetsNoWritableControl` (case 2): `java.lang.AssertionError: no New comment textarea is allowed` |
| Green | fixed | 0 | `Tests run: 5, Failures: 0, Errors: 0, Skipped: 0` |

After the restore, `forms.ftl` sha1 is `51031cbd288ee6b3b1d811a50a5f6bf5e9de1acb` and `git diff --shortstat 865ea70385` reads
`7 files changed, 34 insertions(+), 17 deletions(-)`. Checkstyle (`checkstyle.sh --baseline`) on the new file:
HEAD 0, working tree 0, delta 0.

**Evidence re-run (Leader-inline, non-author): VERIFIED.** The same three runs were repeated after both Reviewers
had reported, so no agent was active. The outputs were identical: base exit 1, case 1 only, the same message;
mutation exit 1, case 2 only, the same message; fixed exit 0, `Tests run: 5, Failures: 0, Errors: 0, Skipped: 0`.
The sha1 and the 34/17 shortstat were confirmed after the restore.

**Reviewer verdict: `STATUS: PASS`.** Every Tests-table row maps to a method that asserts it: case 1 `:182-186`,
case 2 `:192-195`, case 3 `:200-205` (full attribute map against `expectedNewComment()`), case 4 `:211-218`, DR-5
`:224-227`. Cases 3 and 4 assert base-render literals. Neither falsifier is inert, and both reds are
`AssertionError`s. HTML-comment stripping is justified: `forms.ftl:1533` holds a commented-out
`[@customForm.textArea name="New comment" … editable=editable …]` inside `<!-- -->`, and FreeMarker executes it.
Stripping mirrors browser comment parsing and cannot hide a real box. The data model matches DR-2 and P-17 (no
`showTitle`). The GPL header and Hard rule 7 style hold. Nothing contradicts the amended P-3.

**ADVISORY (recorded, not actioned):**
- Reliability: case 1 checks `name` and `id` but not the full attribute map, so a `readonly` or `disabled`
  regression would leave it green. A one-line `assertEquals(expectedNewComment(), textareas.get(0))` at `:183`
  passes on the fixed file.
- Reliability: `ATTRIBUTE` (`:70`) captures quoted attributes only. A bare `disabled` would slip through.
- Reliability: case 2 filters on `id` only, while `feedbackAutoImplementation.js:758` selects by `name`. This is
  safe today because `textArea` sets both from one value.
- Evidence: run 1 doubles as falsifier 1. This entry states it.
- Readability: `:205` and `:218` have no assertion message.

**Decisions made:**
- The Reviewer received the path of the new file instead of an inline diff. For an untracked new file, the file
  is the diff.
- The test lives in a new package, `org.cgiar.ccafs.marlo.ftl`, as `tasks.md` names it.

**Continue gate:** auto-approved (pre-approved mode). The T05 Pivot below stops the run before T03 starts.

### BUG-PR2733-REVIEW-001-T05 — Old-vs-new JS harness for A2-2836 and A2-2838

| Field | Value |
|---|---|
| Status | `[~]`: attempt 1 FAIL; Pivot proposed and awaiting the owner |
| Date | 2026-12-10 |
| Attempts | 1 of 3 |
| Files changed | none in the repository. Scratch: `actreal/` (`gen.py`, `old.html`, `new.html`, `stub.js`, `driver.js`) and `oicrreal/` (`old.html`, `new.html`, `ro-old.html`, `ro-new.html`, `driver.js`) in the session scratchpad |
| Spawns | `akili-implementer` (`sonnet`, effort medium, skill `systematic-debugging`); `akili-reviewer` (`opus`, checklist) |

**Implementer verification (attempt 1).** All four `diff -q` checks are identical (old = base, new = branch for
`projectActivities.js` and `oicrForm.js`). Sweep
`grep -rln -E "nextActivityIndex|cacIndexFloor|refreshAid|data-ocf-aid" marlo-web/src/test` → no hit. Add, remove
and Undo ran through native clicks on the real buttons (`askRemove`, `removeActivity`, `addActivity`,
`undoRemove`). The only stub was `$.fn.select2`. Outputs:

| Case | Old (base) | New (branch) |
|---|---|---|
| A1 | `"removedIdx":"2"`, `"added":2`, `"addedAboveRemoved":false`, `"afterUndo":"0,1,2,2"`, `"duplicates":"2"`, `"namesMatchIndexText":true` | `"added":3`, `"addedAboveRendered":true`, `"addedAboveRemoved":true`, `"afterAdd":"0,1,3"`, `"afterUndo":"0,1,2,3"`, `"duplicates":""`, `"floor":3` |
| A2 | cycle 2 `"removedIdx":"0"`, `"added":3`, `"afterUndo":"0,1,2,2,3"`; `"twoInARow":{"first":4,"second":5}`; `"final":"0,1,2,2,3,4,5"`, `"duplicates":"2"` | cycle 2 `"added":4`, `"afterUndo":"0,1,2,3,4"`; `"twoInARow":{"first":5,"second":6}`; `"final":"0,1,2,3,4,5,6"`, `"duplicates":""` |
| B1 | `"B1_afterClear":"\"OICR-123\""`, `"B1_hidden":false` | `"B1_afterClear":"\"\""`, `"B1_hidden":true` |
| B2 | `"B2_afterType":"\"OICR-456\""` | `"B2_afterType":"\"OICR-456\""` |
| B3 (no input on the page) | `"inputCount":0`, `"refreshAidRan_hiddenWhileFieldHidden":true`, `"B3_text":"OICR-123"` | the same |

The only console message was `[ERROR] Failed to load resource: … 404 … /favicon.ico`.

**Evidence re-run (Leader-inline, non-author): VERIFIED.** The four `diff -q` checks were re-run, and all eight
pages were evaluated again in a fresh Playwright browser on `127.0.0.1:8765`. The JSON was byte-identical to the
author's, and the console list again held only the favicon 404. The server was stopped and the browser closed, and
the worktree status is unchanged.

**Reviewer verdict: `STATUS: FAIL`** (one issue, quoted verbatim):

> 1. **Discovered Issue:** `ro-old.html` and `ro-new.html` render the read-only field as `<label>…</label><p>OICR-123</p>` with no input. The real page renders the field unconditionally at `projectStudy.ftl:336` through `customForm.input … editable=editable`. When `editable` is false, that macro also writes a hidden input (base `forms.ftl` `:32-33` …): `<input type="hidden" id="${name}" name="${name}" value="${customValue}" …/>`. So on a real read-only OICR, `$aidInput.length` is 1 and the new code takes the `$aidInput.val()` branch. B3 exercises a branch the real read-only page never reaches (`inputCount:0`). T06 L4 is edit-only, so no task checks the real read-only shape. The Implementer did not list this gap.
>    * **Violated Rule:** `requirements.md` FN-004 ("When the page has no such input (read-only), the chip MUST keep its server-rendered text"), as T05 Tests row B3 applies it. `design.md` DR-4 requires the base and fix to run "against the same DOM fixture" of the real page. …
>    * **Remediation Suggestion:** Add a third read-only variant to both pages: the hidden input `name="expectedStudy.projectExpectedStudyInfo.allianceOicr" value="OICR-123"` next to `<p>OICR-123</p>`. Rerun `runB3` on old and new. Expected: `inputCount:1`, the chip `hidden` while the field is hidden, then `"OICR-123"`. Quote both outputs. Keep the current no-input run, since it is the clause as literally written. Separately, the parenthetical in FN-004, which equates read-only with "no such input", is false. It needs a correction note or a premise-ledger row. That is a decision for you, not for the Implementer.

The Reviewer settled points 1, 2, 3 and 5 for A1, A2, B1 and B2. The A1 fixture removes the highest index (card
`projectActivity-42620`), so it is not inert. The fixtures match `projectActivities.ftl` (`:95-100`, `:304-305`,
`:333-337`). The stated gaps (title pick between adds, synthetic `input` event, empty dates) do not weaken
FN-002-a, FN-002-b or FN-004-a.

**ADVISORY:**
- Quote `"addedAboveRendered"` in full. It is quoted above.
- The fix comment at `oicrForm.js:108` repeats the false premise. Leader's reading: it does not. The comment says
  the chip text is used "only when the page renders no input at all", which is true of the code. No change is
  proposed.

**Leader adjudication.** The FAIL is in scope and confirmed at the source at `865ea70385`:
- `forms.ftl:33` writes the hidden input in the `!editable` branch.
- `projectStudy.ftl:336` calls `customForm.input` for `allianceOicr` with `editable=editable`.
- The chip's server text is `${(info.allianceOicr)!}` (`projectStudy.ftl:264`, `info` = `element.projectExpectedStudyInfo`
  at `:243`). It is the same saved value as the hidden input's `value`.

So the fix behaves correctly on the real read-only page: `$aidInput.val()` yields the server value. The defect is
in the evidence, which tested an unreached branch, and in FN-004's parenthetical, a refuted premise. The
parenthetical changes what an approved requirement means, so it goes to the Pivot Protocol and not to an edit-carry.

## Pivot Record: BUG-PR2733-REVIEW-001-T05 (FN-004 read-only premise)

- **Blocker:** FN-004 says "When the page has no such input (read-only), the chip MUST keep its server-rendered
  text". A read-only OICR does render the input, as a hidden field carrying the saved value: base `forms.ftl:33`
  (the `!editable` branch of `customForm.input`), called from `projectStudy.ftl:336` with `editable=editable`.
  T05 B3 tested a page with no input, a shape the real read-only page never has.
- **Impact:** Low. No production code changes, and the fix's read-only behaviour is correct by the citations above.
  No design decision changes.
- **Proposed direction (for the owner):**
  1. `requirements.md` FN-004: replace the read-only sentence with "On a read-only page the input is a hidden field
     carrying the saved value; there, and on a page that renders no input at all, the chip MUST keep its
     server-rendered text." Add a correction note dated 2026-12-10.
  2. `design.md` §16: a new row P-22 (`location`) with the three citations above, verified at `865ea70385`.
     *If false:* T05 B3 fixture, Low.
  3. `tasks.md` T05: add case B3b, a read-only page with the hidden input `value="OICR-123"`, run on old and new.
     Expected for both: `inputCount:1`, the chip `hidden` while the field is hidden, then `"OICR-123"`. B3 (no
     input) stays. T05 attempt 2 runs at effort high.
  4. `tasks.md` T06 L4: also open a read-only OICR that has an Alliance OICR ID and check that the chip shows it.
     No save.
- **No ADR affected.**
- **Approval:** approved by the spec owner on 2026-12-11 (reply "si" to the four-point proposal). A Pivot stops even
  under pre-approved mode, so this was asked and not auto-approved.
- **Applied 2026-12-11:** `requirements.md` FN-004 amended, with a correction note; `design.md` §16 row P-22 added,
  its citations re-run at `865ea70385` before writing (`forms.ftl:28` `[#else]`, `:33` hidden input;
  `projectStudy.ftl:243`, `:264`, `:336`); `tasks.md` T05 case B3b added (Design, Falsifier, Disqualifier and Done
  when updated); `tasks.md` T06 L4 extended, Design adds P-22. No production file changed: `git diff --shortstat
  865ea70385` still reads `7 files changed, 34 insertions(+), 17 deletions(-)`.
- **Edit-carry:** the next two Reviewer briefs (T05 attempt 2 and T03) list conformance to `requirements.md`
  FN-004 and `design.md` §16 P-22 as amended 2026-12-10/11.

### BUG-PR2733-REVIEW-001-T05 — attempt 2 (after the approved Pivot)

| Field | Value |
|---|---|
| Status | **PASS** (attempt 2) |
| Date | 2026-12-11 |
| Attempt | 2 of 3 (effort high, bumped from medium) |
| Files changed | none in the repository. Scratch: new `oicrreal/ro-hidden-old.html` and `oicrreal/ro-hidden-new.html` (they differ only in the script line); the other pages and `driver.js` are reused unchanged |
| Spawn | `akili-implementer` (`sonnet`, effort high, skill `systematic-debugging`), run beside the T03 Implementer; T05 ran no Maven and touched nothing in the worktree |

**Implementer verification (attempt 2).** All four `diff -q` checks are empty (old = base, new = branch for
`oicrForm.js` and `projectActivities.js`). Sweep
`grep -rln -E "nextActivityIndex|cacIndexFloor|refreshAid|data-ocf-aid" marlo-web/src/test` → no hit (exit 1). The
B3b field copies base `forms.ftl`'s `[#else]` branch: the read-only label, the hidden input
`name="expectedStudy.projectExpectedStudyInfo.allianceOicr" value="OICR-123"` (class `targetValueAllianceId optional`),
then the `<p>`. Outputs as reported (the full JSON is captured by the Leader re-run below):

| Case | Old (base) | New (branch) |
|---|---|---|
| A1 | `"added":2`, `"addedAboveRemoved":false`, `"afterUndo":"0,1,2,2"`, `"duplicates":"2"` | `"added":3`, `"addedAboveRemoved":true`, `"afterUndo":"0,1,2,3"`, `"duplicates":""`, `"floor":3` |
| A2 | `"final":"0,1,2,2,3,4,5"`, `"duplicates":"2"` | `"final":"0,1,2,3,4,5,6"`, `"duplicates":""` |
| B1 | `"B1_afterClear":"\"OICR-123\""`, `"B1_hidden":false` | `"B1_afterClear":"\"\""`, `"B1_hidden":true` |
| B2 | `"B2_afterType":"\"OICR-456\""` | `"B2_afterType":"\"OICR-456\""` |
| B3 | `{"inputCount":0,"initial":{"text":"OICR-123","hidden":false},"refreshAidRan_hiddenWhileFieldHidden":true,"B3_text":"OICR-123","B3_hidden":false}` | identical |
| B3b | `{"inputCount":1,"initial":{"text":"OICR-123","hidden":false},"refreshAidRan_hiddenWhileFieldHidden":true,"B3_text":"OICR-123","B3_hidden":false}` | identical |

Console: only `actreal/old.html` logged the favicon 404; every other page had 0 messages. The server on 8765 was
stopped and the browser closed. Not Done / Assumptions: none owed.

**Evidence re-run (Leader-inline, non-author): VERIFIED.** Run on 2026-12-11 after both Implementers had reported
(CLAUDE.md *Concurrency*), and after the T03 Maven re-run had finished. The four `diff -q` checks read
`oicrForm OLD=base`, `oicrForm NEW=branch`, `projectActivities OLD=base`, `projectActivities NEW=branch`. Each page
was evaluated in a fresh Playwright browser on `127.0.0.1:8765`, and every output equals the Implementer's:
- A1/A2 old: `"added":2`, `"addedAboveRemoved":false`, `"afterUndo":"0,1,2,2"`, `"duplicates":"2"`; cycle 2
  `"afterUndo":"0,1,2,2,3"`; `"twoInARow":{"first":4,"second":5}`; `"final":"0,1,2,2,3,4,5"`, `"duplicates":"2"`;
  `"domOrder":"new3:4 new2:3 new1:2 25819:0 25832:1 42620:2 new4:5"`.
- A1/A2 new: `"added":3`, `"addedAboveRemoved":true`, `"afterAdd":"0,1,3"`, `"afterUndo":"0,1,2,3"`, `"floor":3`;
  cycle 2 `"added":4`, `"afterUndo":"0,1,2,3,4"`, `"floor":4`; `"twoInARow":{"first":5,"second":6}`;
  `"final":"0,1,2,3,4,5,6"`, `"duplicates":""`; `"domOrder":"new3:5 new2:4 new1:3 25819:0 25832:1 42620:2 new4:6"`.
- B1/B2 old: `{"initial":{"text":"OICR-123","hidden":false},"B1_afterClear":"\"OICR-123\"","B1_hidden":false,"B2_afterType":"\"OICR-456\"","B2_hidden":false}`.
- B1/B2 new: `{"initial":{"text":"OICR-123","hidden":false},"B1_afterClear":"\"\"","B1_hidden":true,"B2_afterType":"\"OICR-456\"","B2_hidden":false}`.
- B3 old = new: `{"inputCount":0,"initial":{"text":"OICR-123","hidden":false},"refreshAidRan_hiddenWhileFieldHidden":true,"B3_text":"OICR-123","B3_hidden":false}`.
- B3b old = new: `{"inputCount":1,"initial":{"text":"OICR-123","hidden":false},"refreshAidRan_hiddenWhileFieldHidden":true,"B3_text":"OICR-123","B3_hidden":false}`.
- Console over the whole session: one message,
  `[ERROR] Failed to load resource: the server responded with a status of 404 (File not found) @ http://127.0.0.1:8765/favicon.ico:1`.

The server was stopped (port 8765 free) and the browser closed. Both checkouts are unchanged: the worktree diff
still reads 34/17, and the main checkout still holds only its own uncommitted a2-2416 `tasks.md`.

**Reviewer verdict: `STATUS: PASS`** (`akili-reviewer`, `opus`, checklist). Its summary, verbatim: "The B3b pages render
the real read-only Alliance OICR ID field closely enough that `oicrForm.js` takes the same branch. Its old and new runs
read `inputCount:1`, show the chip `hidden` while the field is hidden, and then show `OICR-123`. This clears the
attempt-1 FAIL. B3 is kept, and all six cases match the T05 table, the Falsifier and the Disqualifier." It compared the
B3b markup with base `forms.ftl` `:28`, `:33`, `:35-50` and `projectStudy.ftl:334-337`, `:264`, `:243`, and re-checked
every P-22 citation at its source. It confirmed that only `refreshAid` sets `hidden` on the chip (`new.js:111`,
`old.js:110`), so `refreshAidRan_hiddenWhileFieldHidden:true` proves the function ran. Named conformance checks: FN-004
as amended and P-22, both held.

**ADVISORY.** All three were about spec text the Leader wrote while applying the Pivot:
- The B3b row in `tasks.md` T05 lacked the two-space indent, so it rendered outside the table.
- The clause-coverage row still read `FN-004 read-only clause | T05 B3`.
- The Pivot dates disagreed: `tasks.md` and `design.md` said 2026-12-10, while this log says 2026-12-11.

**Decisions made:**
- The three advisories were corrected at once. They are defects in the Leader's own application of the approved
  Pivot, not new scope:
  - the row is indented;
  - the coverage row now names B3, B3b and T06 L4;
  - every Pivot note reads "proposed 2026-12-10, approved 2026-12-11".
- These corrections change no requirement's meaning. They count as an edit-carry, so the T03 Reviewer brief, already
  in flight, carried FN-004 and P-22 as named checks.
- T05 ran beside T03 because neither touches the other's files. The Leader's evidence re-runs waited until both
  Implementers had reported, and were done in sequence: T03's Maven run first, then the browser run.

**Running totals (Step 3, budget `design.md` §17):**

| Task closed | Tasks | Test LOC on disk | Review rounds | Within budget? |
|---|---|---|---|---|
| T05 | 3 of 7 (T01, T02, T05) | 228 closed + 254 in T03 (not yet closed) = 482 of ~380 | 4 of 9 closed (T01 1, T02 1, T05 2) + T03 1 in flight | **No: test LOC is +27 % over (482 vs ~380).** The overrun comes from T03's file, still in review. The tripwire stops the run at T03's finalize, the gate where the overrun belongs; no new task starts first |

**Continue gate:** not auto-approved, because the budget tripwire is pending at T03 (see above).

### BUG-PR2733-REVIEW-001-T03 — A2-2837 render test

| Field | Value |
|---|---|
| Status | **PASS** (attempt 1) |
| Date | 2026-12-11 |
| Attempts | 1 of 3 |
| Files changed | new `marlo-web/src/test/java/org/cgiar/ccafs/marlo/ftl/OicrCommunicationsReadOnlyRenderTest.java` (254 lines); `studiesTemplates.ftl` swapped to base and to each mutation, then restored |
| Spawns | `akili-implementer` (`sonnet`, effort medium, skills `marlo-verify` and `tdd`), beside the T05 Implementer; `akili-reviewer` (`opus`, full) |

**Implementer verification.** Command:
`mvn -q -o -pl marlo-web -am test -Dtest=OicrCommunicationsReadOnlyRenderTest -Dsurefire.failIfNoSpecifiedTests=false`,
with the log written to a file and Maven's own exit read. The test has five methods:
`readOnlyLinkShowsItsOwnValue` (case 1), `readOnlyPublicationShowsItsOwnValues` (case 2),
`readOnlyHasNoPlaceholderAndNoBlankRow` (case 3), `editModeKeepsNamesIdsAndValues` (case 4), and
`studiesTemplatesParses` (DR-5). Base: exit 1, 3 failures. Each of the three mutations: exit 1, 3 failures. Fixed:
exit 0, 5/5. No red came from an exception.

Deviations the Implementer reported:
- an `s.select` stub beyond the brief's tag list, because `deliverablePartnerMacro` needs it;
- case 3 scopes `fieldEmpty` to the markup between `id="sec-links"` and `id="partnerUsers"`;
- in mutation 3, the `null` comes from the attribute regex losing the unescaped `<Doe>`;
- 254 lines against the ~200 budgeted;
- Checkstyle not run, because T04 runs it.

Sweep: only the new file matches.

**Evidence re-run (Leader-inline, non-author): VERIFIED.** I applied each mutation myself, restoring between runs.
The script and logs are in the session scratchpad under `t03-rerun/`.

| Run | Exit | Result (verbatim) |
|---|---|---|
| Base `studiesTemplates.ftl` | 1 | `Tests run: 5, Failures: 3, Errors: 0`. Failures: `the one filled link keeps its value, escaped once expected:<[https://example.org/a?x=1&amp;y=2]> but was:<[]>`; `a filled row must not show the Prefilled if available placeholder`; `expected:<[Jane &lt;Doe&gt;]> but was:<[]>` |
| Mutation 1: both `value=` arguments removed | 1 | the same three failures |
| Mutation 2: `?filter` lines 1372–1373 deleted | 1 | `…escaped once expected:<[https://example.org/a?x=1&amp;y=2]> but was:<[]>`; `one link row: the blank link is dropped expected:<1> but was:<2>`; `expected:<[Jane &lt;Doe&gt;]> but was:<[]>` |
| Mutation 3: `DISABLE_AUTO_ESCAPING_POLICY` | 1 | `…escaped once expected:<...//example.org/a?x=1&[amp;]y=2> but was:<...//example.org/a?x=1&[]y=2>`; `editModeKeepsNamesIdsAndValues` map differs at `links[1].link` and `publications[1].name`; `expected:<Jane &lt;Doe&gt;> but was:<null>` |
| Fixed | 0 | `Tests run: 5, Failures: 0, Errors: 0, Skipped: 0` |

After the restore:
- `studiesTemplates.ftl` sha1 is `f10adce799cfbca4df06f7b9e9fb5375d856b396`.
- `forms.ftl` sha1 is `51031cbd288ee6b3b1d811a50a5f6bf5e9de1acb`.
- The test source is identical to its backup.
- The shortstat is `7 files changed, 34 insertions(+), 17 deletions(-)`.

On the base run, case 4 and `studiesTemplatesParses` pass, which is the FN-003-b base capture. The row-count half
of case 3 passes before its placeholder assertion fails.

**Reviewer verdict: `STATUS: PASS`** (`akili-reviewer`, `opus`, full). Its summary, verbatim: "All four T03 cases, the
parse-only case (DR-5), the Struts-like configuration (DR-2/P-13), the P-17 data model, the real includes and the P-15
`s.property` read all match `tasks.md` T03, FN-003-a/b and DR-2. The red run and all three falsifiers behave as the
task predicts, and every red comes from an assertion, never an exception."

What it confirmed at the source:
- Case 1 on the base reads `but was:<[]>`, P-19's prediction.
- The exact-equality assertions reject both a missing and a double escape. This closes the forward pointer to P-13 and
  the §7 escaping row.
- `urlGlobalParams.ftl`, `forms.ftl` and `deliverableMacros.ftl` load from disk, not as stand-ins.
- The `s.property` stub reads the unfiltered model, so it reproduces the base misread and does not mask it.
- `s.select` is covered by "the form tags" in the T03 Scope, because `deliverablePartnerMacro:1442` calls
  `customForm.select`.
- The case-3 scoping is stronger than the clause, and a missing anchor throws.
- Case 4 pins 12 names with their exact keys and values.
- Nothing contradicts the FN-004 / P-22 edit-carry.
- The GPL header is present and the file is English only.
- The longest lines are 120 and 119 characters, which T04's Checkstyle gate will check.

**ADVISORY (recorded, not actioned):**
- Reliability (strongest): case 4 accepts an `id` that is "absent or equal to the name". If the base `id="${name}"`
  disappeared, case 4 would stay green. Assert that `id` is present on `.link`, `.name`, `.position` and
  `.affiliation`, and absent on the `.id` hidden inputs.
- Reliability: `rowInputs` calls `name.startsWith` on every `<input>`. An unnamed input would raise an NPE, which
  reads as an error rather than evidence. Add a `name != null` guard.
- Readability: case 2 checks the hidden-input values and not the shown `<p>`. A `<p>` assertion would make FN-003-a
  AND direct, and would give a clearer red than mutation 3's `but was:<null>`.
- Reliability: mutation 2 removed both filters, so the publication-count assertion was never seen red; the link
  assertion fails first.
- Readability: `FakeAction.hasSpecificities` is unreachable on this path. The `tag()` javadoc omits `property`. The
  case-3 message names the global placeholder text ("Not provided" on AICCRA), although the assertion checks the
  class.
- Budget: 254 lines against ~200 (see the tripwire below).

**Decisions made:**
- The Reviewer received the path of the untracked new file instead of an inline diff, as for T02.
- The Implementer added the `s.select` stub. The Reviewer and the Leader read it as inside the Scope ("the form
  tags"), not a widening.

**Running totals (Step 3, budget `design.md` §17):**

| Task closed | Tasks | Test LOC | Review rounds | Within budget? |
|---|---|---|---|---|
| T03 | 4 of 7 (T01, T02, T05, T03) | **482 of ~380 (+27 %)**: T02 228 against ~180, T03 254 against ~200 | 5 of 9 (T01 1, T02 1, T05 2, T03 1) | **No: BUDGET TRIPWIRE.** The run stops here for the owner |

**Tripwire cause.** No scope was added. Both test files overran their estimates by the same +27 %. A render test
that loads the real templates needs a harness: the Struts-like `Configuration`, directive stubs, an OGNL-like
`s.property` and attribute parsing. Every case also needs a falsifier. The §17 estimate counted the cases and not
that harness. Active Lesson `KZ-changes--partner-request-routing-specificity-1` names this pattern (budget test LOC
per gate-map case; falsifier-backed suites run 2–3.4× the production code). No remaining task (T04 gates, T06 live
checks, T07 commits) writes test code, so test LOC should stay at 482. Review rounds are projected at 8 of 9 (T04 1,
T06 1, T07 1).

**Continue gate:** STOP (budget tripwire). It is never auto-approved: "No mandate widens pre-approval: an owner
brief that says "never stop" or "treat every gate as approved" pre-approves routine gates only. The exceptions in
`/akili-propose` Step 1 *Approval Mode* (HALT, Pivot, budget tripwire, `FATAL_FAIL`, `PRODUCT_BUG`, destructive
actions) still stop, and the stop message quotes this sentence." The owner's decision is pending.

**Tripwire decision (2026-12-11):** the spec owner accepted the overrun and asked to continue ("si, hazlo", replying
to option 1, accept and continue with T04). Option 2 (trim tests) and option 3 (stop) were declined. `design.md` §17
now records the revised test-LOC budget of ~480. That is an execute-time edit that leaves every requirement's meaning
unchanged, so the T04 Reviewer brief carries §17 as amended. The two optional Reviewer advisories (T02 case 1
`readonly`/`disabled`, T03 case 4 `id`) stay recorded only, as recommended.

### BUG-PR2733-REVIEW-001-T04 — Verification gates

| Field | Value |
|---|---|
| Status | **PASS** (attempt 1) |
| Date | 2026-12-11 |
| Attempts | 1 of 3 |
| Files changed | none in the repository. Scratch: `t04/` (logs and the DR-5 harness `ParseViews.java`) in the session scratchpad |
| Spawn | `akili-implementer` (`sonnet`, effort medium, skill `marlo-verify`), the only agent running; `akili-reviewer` (`opus`, checklist) |

**Implementer verification.** HEAD is `865ea70385`. Before the run, no Maven or cargo process was running. Every
gate ran one after another.

| Gate | Exit | Output (verbatim) |
|---|---|---|
| 1 Clean recompile (`clean-compile.sh`) | 0 | `Compiling 2434 source files to …/marlo-data/target/classes`; `Compiling 1077 source files to …/marlo-web/target/classes`; `Compiling 172 source files to …/marlo-web/target/test-classes`; `=== BUILD SUCCESS (marlo-data,marlo-web, clean recompile)` |
| 2 Checkstyle (`checkstyle.sh --baseline` on `ProjectExpectedStudiesAction.java` and the two new tests) | 0 | `--- violations: HEAD=13  working tree=13  delta=0`. All 13 are pre-existing in `ProjectExpectedStudiesAction.java`: 1 `FileLength`, 4 `MethodLength` (`:905`, `:2339`, `:2660`, `:4372`), 5 `LineLength`, 3 name-pattern. The two new tests have no HEAD version and add 0 |
| 4 Java hygiene (`java-hygiene-check.sh`) | 0 | `ok` for `ProjectExpectedStudiesAction.java`, `OicrCommunicationsReadOnlyRenderTest.java (new file)` and `QaPopUpNewCommentRenderTest.java (new file)`; no `FIX` or `REVIEW` line |
| 3 Cache-bust (`cache-bust-check.sh`) | n/a: the script never exits non-zero on STALE (`:52-56`), so its exit says nothing | STALE lines at `projectStudy.ftl:11` `?20261210 (today is 20261211)` and `projectActivities.ftl:7` `?20261210 (today is 20261211)`, plus four lines `no cache-busting param at all`: `projectStudy.ftl:56` and `studiesTemplates.ftl:1038`, `:1042`, `:1238` |
| DR-5 parse (`ParseViews.java`, the T02 configuration, FreeMarker 2.3.32) | 0 | `PARSE OK WEB-INF/crp/views/projects/projectActivities.ftl`; `PARSE OK WEB-INF/crp/views/projects/projectStudy.ftl`. Non-inert: a scratch copy of `projectActivities.ftl` with an unclosed `[#if foo]` gave `freemarker.core.ParseException: … line 545, column 9: Unexpected end of file reached. You have an unclosed #if.` |
| 5 Full suite (`mvn -q -o -pl marlo-web -am test`) | 0 | `Tests run: 1715, Failures: 0, Errors: 0, Skipped: 6`; `OicrCommunicationsReadOnlyRenderTest` 5/0 and `QaPopUpNewCommentRenderTest` 5/0. The only `ERROR` string is a logback startup line about the missing `config/marlo-dev.properties` |

How gate 3 is judged by the spec's rule, which is the edit date and a value different from base:

| Reference | Base | Branch | JS edit date |
|---|---|---|---|
| `projectActivities.ftl:7` | `projectActivities.js?20261204-1` | `?20261210` | 2026-12-10 |
| `projectStudy.ftl:11` | `oicrForm.js?20261130-7` | `?20261210` | 2026-12-10 |

The script compares each param with today's date (`cache-bust-check.sh:17`, `:43-46`), so these two lines are
STALE only because the run took place on 2026-12-11. The other four lines are FTL comments that mention
`oicrForm.js`. They read the same at the base, so they are not a regression. They show that the script matches
comment text. Nothing was bumped.

End state after the gates:
- `forms.ftl` sha1 is `51031cbd…`.
- `studiesTemplates.ftl` sha1 is `f10adce7…`.
- The shortstat is 34/17.
- `git status` shows only the expected files.

**Evidence re-run (Leader-inline, non-author): VERIFIED.** Every gate was re-run in sequence, and the values are
identical:
- Gate 1: 2434, 1077 and 172 files, BUILD SUCCESS.
- Gate 2: `HEAD=13  working tree=13  delta=0`.
- Gate 4: three `ok`.
- Gate 3: the same six STALE lines. The four extra lines read as comments, for example `projectStudy.ftl:56` is
  `[#-- The tab a save came from (ProjectExpectedStudiesAction keeps it across the redirect); oicrForm.js reopens …`.
- DR-5: both `PARSE OK`. The Leader's own broken copy, of `projectStudy.ftl` this time, gave
  `ParseException … line 367, column 23: Unexpected end of file reached. You have an unclosed #if.`
- Gate 5: exit 0, `Tests run: 1715, Failures: 0, Errors: 0, Skipped: 6`. Surefire reports both new classes at
  `Tests run: 5, Failures: 0, Errors: 0`.
- End state: unchanged (the sha1s, the shortstat 34/17 and the status).

`pgrep` matched only Playwright MCP processes, no Maven and no cargo.

**Reviewer verdict: `STATUS: PASS`** (`akili-reviewer`, `opus`, checklist). Its summary, verbatim: "All six T04 gates
are quoted in `execution.md`, and the quotes match the raw logs (`t04/gate1-5.log`, `t04-rerun/summary.txt`,
`g5.log`). The Leader judged the cache-bust gate correctly against the rule as `tasks.md` T04 and root `CLAUDE.md`
state it. Nothing in T04 contradicts the revised §17 budget: T04 changes no file and adds no test LOC."

What it checked:
- the base→branch params against the T01 fix diff;
- that the four "no param" lines sit inside `[#-- --]` comments, outside every changed hunk;
- that `ParseViews.java` uses the committed tests' configuration;
- that Maven's exit is read with no pipe.

It noted that `pgrep` also matched Playwright processes, only because their `PATH` names `apache-maven-3.8.9`. A real
`mvn` would still match, so the check is noisy but sound. It also noted that a literal cache-bust ok line cannot be
produced on 2026-12-11 without editing an FTL, which T04 forbids, so judging the gate by its rule is the right
substitute.

**ADVISORY:** both were about this log and both were corrected at once:
- the breakdown listed 5 `MethodLength` violations where `gate2.log` holds 4;
- the gate-3 exit read 0, a value that says nothing; it now reads n/a with the reason.

**Decisions made:**
- The cache-bust gate was judged by the spec's rule, the edit date and a value different from base, not by the
  script's run-date comparison.
- Recorded, not actioned: the script also matches FTL comment text and has no non-zero exit on STALE. These belong
  to a separate tooling change, since the shared `.claude/skills` files are not edited on a spec branch.

**Running totals (Step 3, budget `design.md` §17 as revised 2026-12-11):**

| Task closed | Tasks | Test LOC | Review rounds | Within budget? |
|---|---|---|---|---|
| T04 | 5 of 7 (T01, T02, T03, T04, T05) | 482 of ~480 (revised; T04 adds none) | 6 of 9 (T01 1, T02 1, T03 1, T04 1, T05 2) | yes, on the revised budget |

**Continue gate:** auto-approved (pre-approved mode). T06 is next. Its first step needs the owner: a throwaway copy
of the local database and the instance run.

---

## T06 — Live local checks — PASS (2026-12-11, attempt 2)

### Setup

The owner approved each setup step in chat on 2026-12-11.

| Step | Owner approval | Result |
|---|---|---|
| Throwaway copy `pr2733_live` from `partroute_local` | "si, hazlo" (copy and run the worktree instance) | Copied with the routines patched with `READS SQL DATA` (15 functions; the global `log_bin_trust_function_creators` left untouched). Load exits 0 and 0. Object counts equal the source: 593 base tables, 30 views, 19 functions, 12 procedures. `schema_version` `2.6.0.20261130.1534` in both. Row counts equal for `project_expected_studies` (2048), `project_expected_study_info` (24136), `projects` (1798), `users` (3596), `feedback_qa_comments` (6992) |
| Turn on `feedback_active` and `feedback_new_comment_field_active` for global units 45 and 47, in `pr2733_live` only | "si, hazlo" | `custom_parameters` ids 2188, 2321 (unit 45), 2294, 2322 (unit 47) set from `false` to `true`; 4 rows. The same ids in `partroute_local` still read `false` |
| Worktree config | covered by the run approval | The gitignored `marlo-dev.properties` points at `pr2733_live`, its own autosave folder and `localhost:8080`. Port 8080 was free, so the cargo ports in `marlo-web/pom.xml` were not edited |

**Comment permission (L1).** The local user holds the `SuperAdmin` role in global unit 45, and `SuperAdmin` is one of
the unit-45 roles with `can_leave_comments` in `feedback_roles_permissions`. No role was changed.

**Instance.** WAR built in the worktree with `mvn -o -pl marlo-web -am package -DskipTests`: exit 0, 2434 + 1077 source
files compiled, BUILD SUCCESS. The packed `config/marlo-dev.properties` reads `pr2733_live`. Started with
`mvn -o -pl marlo-web cargo:run` (detached); ready on `localhost:8080`. Logged in on localhost through the one-shot
127.0.0.1 helper. The session is a SuperAdmin, so `?edit=true` opens an OICR for editing and its absence opens it
read-only (`EditExpectedStudyInterceptor.java:178-231`).

### Checks run (no save)

Screenshots are in `.playwright-mcp/` of the main checkout (gitignored), each opened after it was taken.

| Check | Data | Observed | Result |
|---|---|---|---|
| L4 edit | OICR 3577, project 102077, phase 429, `edit=true`; saved `AFR-2401`, CIAT (Alliance) contributes | Chip `AFR-2401` beside the field (`t06-L4a-1-before.png`). Field emptied by keyboard: chip text `""`, hidden (`t06-L4a-2-cleared.png`). Typed `AFR-9999`: chip `AFR-9999` (`t06-L4a-3-typed.png`). Value typed back to `AFR-2401` before leaving; the page's draft autosave was switched off first, so no draft was written | **pass** |
| L4 read-only | OICR 3636, project 102087, phase 429, no `edit`; saved `KEN-2401`, CIAT (Alliance) contributes | The server renders the chip `KEN-2401` without `hidden`. After load it is hidden, and so are the Alliance OICR ID field and the Alliance Alignment tab; the tab bar shows the note "Alliance Alignment appears when an Alliance center contributes" (`t06-L4b-readonly-header.png`, `t06-L4b-readonly-tabbar.png`) | first wording: **fail — pre-existing cause, see below**. Against the L4 row as amended 2026-12-11 (P-23, A2-2840): **pass** — the chip keeps the saved text `KEN-2401` and is hidden together with the collapsed Alliance OICR ID field |
| L3 | OICR 3506, project 102077, phase 429, read-only; 14 link rows, the blank one (id 115441) second by id | 13 rows; each row's hidden id matches its own value in the database; row 2 shows link 115460, row 13 shows 115669; no blank row (`t06-L3-readonly-links-section.png`, `t06-L3-readonly-links-bottom.png`). No phase-429 OICR holds a blank publication beside a filled one, so the publication half was not exercised live (T03 covers it) | **pass (links)** |
| L1 OICR | OICR 3506 read-only, comment icon of "Communications materials" | The popup opens with *New comment* enabled (not `disabled`, not `readonly`); typed text is accepted and the word counter updates (`t06-L1-oicr-readonly-newcomment.png`). Text cleared and the popup closed; no request was sent | **pass** |
| L1 Safeguards | Project 102077, phase 429, read-only | The page requests `fieldsBySectionAndParent.do?sectionName=safeguards` and gets `{"fieldsMap":[]}`, so no comment icon is shown (`img.qaComment` is `display:none` by default, `global.css:8290`). The only Safeguards row in `feedback_qa_commentable_fields` is id 103, `section_name='safeguard'`, `is_active=0`, unit 45 | **not reachable with this data** |

After the checks: `alliance_oicr_id` of 3577 in phase 429 still reads `AFR-2401`, `feedback_qa_comments` still holds
6992 rows, OICR 3506 still has 14 link rows in phase 429, and the autosave folder holds no draft.

### L4 read-only: refuted expectation (stop for the owner)

T06 L4 expects "on the read-only OICR the chip shows the saved ID". It does not, and the fix is not the cause:

- `updateAllianceTab()` (`projectStudy.js:748-766`, unchanged by this branch; the container toggle dates from
  `55aa37527a`, 2024-10-08) decides whether an Alliance center contributes by reading the disabled options of the
  centers `select`. A read-only page lists the centers as text and renders no `select` (0 found), so the function
  slides up `#allianceTab` and `#allianceOICRIdContainer` (inline `display: none`).
- `refreshAid()` (`oicrForm.js:107-112`) hides the chip when that container is not displayed. The container
  dependency came with `c0b4cfa706` (A2-2743, already on staging and dev).
- The pre-fix expression, evaluated on the same live DOM, also hides the chip (`value "KEN-2401"`, `hidden: true`).

So the A2-2838 fix leaves read-only behaviour as it was, and a pre-existing defect hides the chip, the field and the
Alliance Alignment tab on every read-only OICR with an Alliance center. The FN-004 read-only clause ("keep its
server-rendered text") holds for the text; the T06 L4 wording ("shows") does not. Reported to the owner with options.

### Owner decisions (2026-12-11, "si, hazlo" to the recommendation)

| Item | Decision | Applied |
|---|---|---|
| L4 read-only | Option A, a second T06 Pivot: the fix stays as it is; the L4 expectation is amended and the pre-existing collapse gets its own Bug under the "Bugs 2026" epic | `tasks.md` T06 L4 row amended (dated, first wording quoted) and P-23 added to T06 Design; `design.md` §16 gains P-23, count line now 23 rows (22 verified, 1 `UNVERIFIED`). FN-004 is unchanged: its read-only clause asks for the server-rendered text, which the page keeps |
| L1 Safeguards | Switch on the Safeguards commentable-field row in `pr2733_live` only | pending below |
| L2, L5, L6 | Saves to `pr2733_live` approved; the L1 test comment is not sent | pending below |

**Edit-carry:** the next Reviewer brief lists, as named conformance checks, `tasks.md` T06 L4 as amended 2026-12-11
and `design.md` §16 P-23.

### Owner decisions applied (2026-12-11)

| Item | Applied |
|---|---|
| A2-2840 | Created in A2 as a Bug under A2-2054 "Bugs 2026": "Read-only OICR hides the Alliance Alignment tab and the Alliance OICR ID even when an Alliance center contributes". Priority Medium, Complexity Medium, Readiness A, status Open, not in the sprint. Read back after creation: parent and triage fields set |
| Safeguards row | `feedback_qa_commentable_fields` id 103 in `pr2733_live` only: `section_name` `safeguard` → `safeguards` and `is_active` 0 → 1 (one row; the update was guarded by `id=103 AND section_name='safeguard'`). The page asks for `sectionName=safeguards`, so the stored name alone would never match, even when active. The same row in `partroute_local` still reads `safeguard`, inactive. No source file changed |

### Checks run after the owner's go-ahead

Each page's JS had initialised before any action (waited for the "user(s) online" refresh, about 3 s). The draft
autosave was switched off in the page (`autoSaveActive = false`) before any edit, and before any navigation the
page's `beforeunload` handlers were removed, so no dialog opened.

| Check | Data | Observed | Result |
|---|---|---|---|
| L1 Safeguards | Project 102077, phase 429, read-only (debug panel `Editable: false`) | The page now gets field 103 from `fieldsBySectionAndParent.do?sectionName=safeguards` and shows its comment icon. The popup for "Comment on Description" opens with *New comment* usable: typed text is accepted and the word counter updates (`t06-L1-safeguards-readonly-newcomment.png`). Text cleared and the popup closed; nothing was sent (`feedback_qa_comments` still 6992 rows, equal to the source) | **pass** |
| L2 | Project 102079, phase 429, edit; two active activities, 25817 (4.1) and 25830 (4.2) (`t06-L2-1-before.png`) | Removed the highest card (25830), added a card, pressed Undo within its 7 s toast (`t06-L2-2-after-undo.png`). Filled the new card's required fields, so Save enabled. Before saving, the form posted three distinct indices: `[0]` 25817, `[1]` 25830, `[2]` the new card (id -1). Clicked Save: "The Information was correctly saved", 3 activities after the reload (`t06-L2-3-after-save-reload.png`, `t06-L2-4-after-save-third-card.png`) | **pass** |
| L5 | OICR A = 3577, OICR B = 3506, project 102077, phase 429, edit | A opened on General (`t06-L5-1-A-open-default.png`). Switched to Communications (`indexTab` 4). The redirecting save was triggered through the page's own `acceptChanges()` (`changes.js:41-45`): it sets `#redirectionUrl` from the menu link `action-AICCRA/description` and clicks Save. That is what the leave-page dialog does, and the dialog itself only opens when an autosave draft exists, which this run switched off. The browser landed on `description.do?edit=true&phaseID=429&projectID=102077`, the `redirect` result (`t06-L5-2-redirect-landed-description.png`). Then B, opened with no `#tab` in the URL, showed General (`t06-L5-3-B-opens-default.png`), and so did A when reopened the same way (`t06-L5-4-A-reopens-default.png`) | **pass** |
| L6 | OICR 3505, project 102077, phase 429, edit (chosen because it has no quantification and no blank link rows from phase 429 on, so the save writes the least) | Opened on General; switched to Communications; clicked Save. The POST got a 302 to `study.do?edit=true&expectedID=3505&phaseID=429` (no fragment), the `success` result. The HTML the server returned has `indexTab` `value="4"`, Communications `li` `active`, and pane `study-communications` `in active`. The page then wrote `#tab-comms` into the URL itself (`oicrForm.js:572-579`), so the screenshot alone could not tell the server's choice from the hash's; the response body settles it (saved as `t06-L6-reload-body.html` beside the screenshots). The save took the missing-field branch of `success` (`ProjectExpectedStudiesAction.java:2629-2635`): the response carries `input-expectedStudy.projectExpectedStudyInfo.hasCgiarContribution: Required Field`, which the page shows as "The Information was correctly saved. Please keep in mind that the fields highlighted below are missing or incorrect." That message is not in the screenshot's view; the screenshot shows Communications active, the "One CGIAR Alignment" tab label in red with one missing field, and the banner for the empty starter link row the page JS adds (`t06-L6-1-after-save-reload-comms.png`). The next visit with no hash opened on General (`t06-L6-2-next-visit-default.png`) | **pass** |

### What the saves wrote (`pr2733_live` only)

| Save | Written |
|---|---|
| L2 | New activity 40943 in phase 429: title "1.1.1 Development of decision support tools (DSTs) to tailor adaptation interventions and innovations" (catalog `title_id` 1), description "T06 L2 check: activity added after Remove and Undo (pr2733_live throwaway copy).", 2026-01-01 to 2026-12-31, replicated forward as 40944..40957 in phases 430..443, `composed_id` `102079-40943`. The 92 rows of the two existing activities across all phases hash the same as in `partroute_local` (MD5 over id, phase, title, description, dates, active, composed id, leader), so they are unchanged |
| L5 (3577) | `project_expected_studies` 3577: `active_since`, `modified_by`, `modification_justification` updated; one `section_statuses` row added (113551). The 15 blank link rows (`link` empty) of phases 429..443 were removed, which matches the form's "Empty rows are not saved". **Quantifications: +756 rows**, see below. Alliance OICR ID still `AFR-2401` in all 15 phases from 429 on. `project_expected_study_info` still 21 rows |
| L6 (3505) | `project_expected_studies` 3505: `active_since` updated; one `section_statuses` row added (113552). The other 36 OICR child tables have the same count and maximum id as before the save |

### Pre-existing defect seen during L5 (recorded only; not a task of this spec)

Saving OICR 3577 with no field changed added 54 rows to `project_expected_study_quantifications` in each of the
phases 430..443 (54 → 108 each, 756 in all; the table grew by exactly 756 against `partroute_local`). Phase 429, the
phase saved, kept its 54 rows. Those 54 already held only 6 distinct values (9 copies each) before the save, so
earlier saves had multiplied them too. The forward replication appends the submitted quantifications instead of
matching the rows already in the later phases. The quantification save (`saveQuantifications`,
`ProjectExpectedStudiesAction.java:2371`) and its manager are outside this branch's diff (`git diff --stat 865ea70385`:
7 files, none of them on that path), so the fix did not cause it. Reported to the owner at the T06 gate for a
decision on a separate ticket.

### State after the checks

- `git diff --stat 865ea70385`: `7 files changed, 34 insertions(+), 17 deletions(-)`, the 7 production files only.
  `marlo-web/pom.xml` was never edited (port 8080 was free), so there is nothing to revert.
- The instance's autosave folder holds no draft. `feedback_qa_comments` holds 6992 rows, equal to the source.
- No `ERROR` or exception in the server log during L5 and L6.

### T06 attempt history

**Attempt 1 — FAIL (2026-12-11).** Executed Leader-inline: each save waited for the owner's go-ahead in chat, and the
local login is not handed to a worker. Two non-author checks ran in parallel:

- **Evidence re-run** (spawned Verifier, `sonnet`): items 1–3 and 5–8 `VERIFIED`; **item 4 `MISMATCH`** — recorded
  "the title of id 40943 is 'T06 L2 check: activity added after Remove and Undo'", observed title "1.1.1 Development
  of decision support tools (DSTs) to tailor adaptation interventions and innovations". The quoted text is the
  activity's description; the L2 notes had read the description column as the title. Item 7's second comparison
  showed no difference, which is the expected state (before L6, OICR 3505 in the copy equalled the source); the
  brief's expectation for it was wrong, not the data.
- **Reviewer** (`akili-reviewer`, `opus`, full: every cited screenshot opened and described): `STATUS: FAIL`, both
  issues record-only, no re-run needed:
  1. *Discovered Issue:* the L6 row cited `t06-L6-1-after-save-reload-comms.png` for "The Information was correctly
     saved"; the screenshot shows no message, and the response body carries the missing-field message
     (`hasCgiarContribution: Required Field`, `ProjectExpectedStudiesAction.java:2629-2635`), shown by `global.js:289-298`
     as "correctly saved … fields highlighted below are missing or incorrect"; the red "One CGIAR Alignment" label
     was not mentioned. *Violated Rule:* `tasks.md` T06 Verification and Done when; `.agents/reviewer.md` §3.
     *Remediation:* prove SUCCESS by the 302, quote the real message, note the red tab, cite the screenshot only for
     "Communications active".
  2. *Discovered Issue:* the L4 read-only result still read "fail — pre-existing cause" with no restatement against
     the amended L4 row. *Violated Rule:* `tasks.md` T06 L4 row (amended 2026-12-11) and Done when. *Remediation:*
     add "pass against the amended L4 row (P-23, A2-2840)", keep the first-wording failure as history.
  - Rulings: L5 PASS (`acceptChanges()` is the dialog's own action; the landing plus the recorded save and the result
    mapping prove `redirect`); L6 PASS on behaviour (the response body is adequate server evidence); L1 Safeguards
    PASS (row 103 only gates the icon; the box comes from `safeguard.ftl:44,47` → `forms.ftl:1508`); L3 consistent;
    no disqualifier; Hard rule 12 clean for the T06 entry; edit-carry (a) keeps FN-004's meaning, (b) P-23 row shape
    and count line correct.
  - ADVISORY (recorded, not tasks): L5's starting state (Communications, `indexTab` 4) is stated but not captured;
    Safeguards row 103 stored as `safeguard` while the page asks for `safeguards` (pre-existing, candidate ticket);
    the L2 write-set line did not say which field holds the "T06 L2 check" text; the quantification duplication is
    correctly kept out of scope.

**Attempt 2 — record corrections (2026-12-11), no re-run of any live check.** Effort bumped one level (high → xhigh).
Three passages of this entry were rewritten in place:

| Passage | Before | After |
|---|---|---|
| L4 read-only, Result | "fail — pre-existing cause, see below" | first wording kept as history; "pass" against the amended L4 row (P-23, A2-2840) with the reason |
| L6, message | `Message: "The Information was correctly saved" (t06-L6-1-after-save-reload-comms.png).` | the missing-field branch of `success`, the real message quoted from the response, the red "One CGIAR Alignment" label, and the screenshot cited for what it shows |
| L2 write set | `New activity 40943 in phase 429 ("T06 L2 check: …", 2026-01-01 to 2026-12-31)` | title "1.1.1 Development of decision support tools (DSTs) …" (`title_id` 1) and description "T06 L2 check: … (pr2733_live throwaway copy)." named separately |

**Attempt 2 verdicts.** Evidence re-run (spawned Verifier, `sonnet`) on the corrected L2 record: 4a, 4b and 4c
`VERIFIED` (title, description and dates of activity 40943; its 15 replicated rows; the recorded line present once).
Reviewer (`akili-reviewer`, `opus`, xhigh): `STATUS: PASS` — the three passages are fixed as remediated and say only
what the screenshots, the response body or the source show (`t06-L6-1-after-save-reload-comms.png` and
`t06-L2-4-after-save-third-card.png` re-opened; the quoted message found in the response body at :661 and :689;
`ProjectExpectedStudiesAction.java:2629-2635` is the invalid-fields loop that still reaches `return SUCCESS`); the
attempt history matches; Hard rule 12 clean from line 547 on; no advisory.

**Final status:** PASS on attempt 2 of 3 (attempt 1 FAIL, record-only). Review intensity: `full`, no skip claimed.

**Done when, checked:** six checks recorded with their screenshots and the owner's go-ahead for each save (L2, L5, L6)
and data change (Safeguards row 103); `marlo-web/pom.xml` never edited, so nothing to revert; `git diff --stat
865ea70385` shows the 7 production files only (`7 files changed, 34 insertions(+), 17 deletions(-)`, re-run by the
Verifier).

**Decisions made:**
- L6 used OICR 3505 (no quantifications, no blank link rows) so the save writes the least; L5 used 3577 and 3506.
- L5's redirecting save went through `acceptChanges()`, the leave-page dialog's own action, since the dialog needs an
  autosave draft and drafts were switched off.
- Recorded, not actioned (owner to decide on tickets): the quantification duplication on save (L5 write set) and the
  Safeguards row 103 name mismatch (`safeguard` stored, `safeguards` requested).

**Running totals (Step 3, budget `design.md` §17 as revised 2026-12-11):**

| Task closed | Tasks | Test LOC | Review rounds | Within budget? |
|---|---|---|---|---|
| T06 | 6 of 7 (T01–T06) | 482 of ~480 (revised; T06 adds none) | 8 of 9 (T01 1, T02 1, T03 1, T04 1, T05 2, T06 2) | yes, on the revised budget (T06 used its 2 planned rounds) |

**Continue gate:** auto-approved (pre-approved mode) for progress to T07. T07 itself stops at every commit: each
message is shown to the owner and committed only on approval.

---

## T07 — Commits — REVIEW_SKIPPED, closed (2026-12-11)

**Owner decisions (2026-12-11):** the five ticket messages were approved together as drafted. The security index
`docs/specs/audits/security-2026-12-10.md` goes into the spec-documents commit. Two Bugs are raised for the
defects seen during T06, each after a duplicate search.

### Ticket commits (each approved from its full text)

| Ticket | Commit | Files (`git show --stat`) | Lines |
|---|---|---|---|
| A2-2835 | `fc9663e0a5` | `forms.ftl`, `QaPopUpNewCommentRenderTest.java` | +230 −1 |
| A2-2836 | `dad98c6443` | `projectActivities.ftl`, `projectActivities.js` | +12 −3 |
| A2-2837 | `e4e88fe608` | `studiesTemplates.ftl`, `OicrCommunicationsReadOnlyRenderTest.java` | +259 −2 |
| A2-2838 | `d872607f29` | `projectStudy.ftl`, `oicrForm.js` | +3 −2 |
| A2-2839 | `109b05d33e` | `ProjectExpectedStudiesAction.java` | +12 −9 |

`git diff --stat 865ea70385 HEAD`: 9 files changed, 516 insertions(+), 17 deletions(-). That is the 7 production
files plus the 2 regression tests.

**Check, as run (Leader).** A script compares each commit's `git show --name-only` with the T07 table. It also
checks that each subject starts with `[SPEC:bugfix/pr-2733-review-bugs] 🐛 fix(` and that no message holds a
`Co-Authored-By` or "Generated with" line. Result: `ok` for all five, exit 0. Falsifier, executed: the A2-2838 and
A2-2839 hashes were swapped in the mapping, so each commit was checked against the other ticket's files. Result:
`FAIL A2-2838 109b05d33e files: got [ProjectExpectedStudiesAction.java] want [oicrForm.js,projectStudy.ftl]` and the
mirror line for A2-2839, exit 1. `git branch -a --contains` lists each hash only on
`A2-2835-Fix-PR-2733-review-bugs`. Nothing is pushed.

### Jira status check (after each ticket's first commit)

The `jira-status-check` agent's tools use the "claude.ai Atlassian" server, which is not authenticated in this
session. The check therefore ran read-only through the Rovo connector (`getJiraIssue`). Nothing was transitioned.

| Ticket | Status read | Commit evidence | Recommendation |
|---|---|---|---|
| A2-2835..A2-2839 | In Progress (all five; moved there at the T01 gate) | each ticket's commit exists only on the local feature branch, and its files are that ticket's own (table above) | no change. In Progress is the expected status at the first commit. The next move is at the merge into `dev` (Ready For UAT) |

### Bugs raised for the defects seen during T06

Before creating them, JQL searches over A2 found no open duplicate. The quantification search returned only old
Done or Released items; the Safeguards / QA comment search returned nothing that matched. Both Bugs were created
under A2-2054 "Bugs 2026" with Priority Medium, Complexity Medium and Readiness A. Both were read back, and both
are Open and outside any sprint.

| Key | Defect | Source |
|---|---|---|
| A2-2841 | An OICR save appends a duplicate set of quantifications to every later phase | T06 L5 write set |
| A2-2842 | The Safeguards QA comment icon never shows: the row stores `safeguard`, the page requests `safeguards` | T06 L1 setup |

### Hard rule 12 (before the spec-documents commit)

The spec folder and the security index were grepped for the local `email.notification` address (0 hits), e-mail
addresses (0), personal names (0), home or scratchpad paths, and credential words. Path hits: the index's
`~/security-audit-skill/…` run directory (the location form `/akili-security` prescribes; no user name) and
`~/.m2/…` in `design.md` P-13 (no user name). The credential-word hits are agent token counts in this log. Nothing
to redact.

### Spec-documents commit

`d176135bcd` `[SPEC:bugfix/pr-2733-review-bugs] 📝 docs: Add the PR #2733 review-bugs spec and its security audit
index`, approved by the owner from its full text. `git show --stat`: the six files of this folder and
`docs/specs/audits/security-2026-12-10.md`, 7 files changed, 2101 insertions(+). No attribution line; `git status
--short` empty after the commit. That commit holds this entry as it stood before the commit; the close-out below
was written after it and travels with the next commit of this spec.

### Evidence re-run (non-author)

Verifier (general-purpose, `sonnet`; the Leader made the commits, so the re-run is not inline). It derived each
commit's expected files from the T07 table in `tasks.md`, not from the Leader's script. Result: **VERIFIED**.

- All six commits list exactly their row's files, and every subject has the prefix.
- No message has an attribution line (case-insensitive grep: 0 hits on all six).
- `git branch -a --contains` lists only `A2-2835-Fix-PR-2733-review-bugs` for each commit.
- `git diff --stat 865ea70385 d176135bcd^`: `9 files changed, 516 insertions(+), 17 deletions(-)`.
- `git show --stat --format= d176135bcd`: `7 files changed, 2101 insertions(+)`.
- `git log --oneline 865ea70385..HEAD`: the six commits, in order.
- `git status --short`: empty.
- Falsifier, executed: the files of `109b05d33e` against the A2-2838 row → mismatch (`ProjectExpectedStudiesAction.java`
  against `oicrForm.js`, `projectStudy.ftl`).

### Review intensity

`Review: skip-eligible` claimed in `tasks.md`; earned against the actual evidence (`/akili-execute` Step 2.3):

| # | Condition | Evidence |
|---|---|---|
| 1 | Falsifier executed on the post-change state and observed red | Leader script: hashes of A2-2838 and A2-2839 swapped → `FAIL` lines, exit 1. Verifier: the same mismatch from its own comparison |
| 2 | Verification fully deterministic | `git show --stat`, `git log --format=%B`, `git branch --contains`: pass/fail commands only |
| 3 | `Consumers` reads none | `Consumers: n/a` (commits have no readers in the codebase) |
| 4 | No override | none of (a)–(g) applies: no obligation text, contract, stored field, derived report, reversion, rework or security surface is touched; the commits only record changes already reviewed in T01–T06 |

No conformance Reviewer was owed: `REVIEW_SKIPPED`.

**Final status:** closed on attempt 1; 0 review rounds.

**Done when, checked:** six commits exist on the branch (above). The Jira status check ran after the ticket commits
and its recommendation (no change) was shown to the owner. The check itself transitioned nothing. Afterwards the
owner asked for the status update: A2-2835..A2-2839 moved In Progress → To Be Reviewed by transition 181
"Development completed, merge request created" (2026-12-11). Each issue read back as To Be Reviewed. Ready For
UAT waits for the merge into `dev` (transition 221).

**Decisions made:**
- The Jira check ran through the Rovo connector, because the `jira-status-check` agent's connector is not
  authenticated in this session. The recommendation is the same one the agent's rules give at a first commit.
- The close-out of this entry and the `tasks.md` status are written after `d176135bcd`, so they go into the next
  commit of this spec (with `/akili-test`'s report), not into a seventh commit of their own.

**Running totals (Step 3, budget `design.md` §17 as revised 2026-12-11):**

| Task closed | Tasks | Test LOC | Review rounds | Within budget? |
|---|---|---|---|---|
| T07 | 7 of 7 (T01–T07) | 482 of ~480 (revised; T07 adds none) | 8 of 9 (T07 0, as planned) | yes |

**Continue gate:** every task is `[x]`. `/akili-execute` is complete; the next step is `/akili-test`, which is
covered by the pre-approved mode. The push is asked of the owner separately.

## 4. Summary

| Item | Result |
|---|---|
| Tasks | 7 of 7 closed: T01–T06 PASS (T05 and T06 on attempt 2), T07 REVIEW_SKIPPED |
| Review rounds | 8 of 9 planned |
| Test LOC | 482 against ~480 (revised budget) at execute close. `/akili-test` later added a third render test (`OicrCommunicationsReadOnlyDisplayRenderTest`, +191), so the branch now carries 673 test LOC |
| Commits | `fc9663e0a5`, `dad98c6443`, `e4e88fe608`, `d872607f29`, `109b05d33e`, `d176135bcd`, then `62ef9d77d0` (test) and `e6946f5f6a` (test-report + T07 close-out) from `/akili-test`; eight in all, pushed to origin (owner-approved, 2026-12-11) |
| Raised during execution | A2-2840 (a read-only OICR hides the Alliance Alignment tab and the Alliance OICR ID even when an Alliance center contributes), A2-2841 (quantification duplication on save), A2-2842 (Safeguards section name mismatch) |
| Follow-ups (2026-12-11, epic Bugs 2026 / A2-2054) | **A2-2843** S-1 Activities reassigns another project's activity by id (no ownership check) — confirmed live. **A2-2844** S-3 feedback QA comment created by a cross-site GET (no CSRF, `SameSite=Lax`) — confirmed live. S-2 recorded as a weak-auth finding, no ticket. The A2-2839 sibling tab stores (Deliverable, Innovation) and the shared `indexTab` key (P-14) were investigated live and found not user-reachable (session key written only under `canEdit`; the REDIRECT leak needs autosave, disabled on both forms); AR2018 picks the tab from `localStorage`, not the session key — latent variant, no ticket. See `tasks.md` §8 |
| Still open | `/akili-archive`; the PR to `staging`; the QA retest on the test environment (closes A2-2835..A2-2839) |
