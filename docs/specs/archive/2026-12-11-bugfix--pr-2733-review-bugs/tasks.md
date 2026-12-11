# PR #2733 Review Defects (A2-2835..A2-2839) — Tasks

**Spec ID:** BUG-PR2733-REVIEW-001
**Status:** Ready (auto-approved, pre-approved mode, 2026-12-10)
**Owner:** IBD team (spec owner)
**Last Updated:** 2026-12-10
**Implements design:** docs/specs/bugfix/pr-2733-review-bugs/design.md
**Branching:** `A2-2835-Fix-PR-2733-review-bugs`, from `origin/staging` at `865ea70385`, created with `--no-track`.
**Target merge:** staging (then promoted to main per release process).

**Answer first:** seven tasks, all evidence for the five fixes already on the branch. No production line changes
unless T01 or a red run finds a defect, and that path goes through the Pivot Protocol. The two render tests (T02,
T03) are the Bug Mode regression tests. T05 and T06 cover what MARLO has no harness for.

| Task | What | Review |
|---|---|---|
| T01 | Independent audit of the existing fix diff | `full` |
| T02 | A2-2835 render test (regression test) | `full` |
| T03 | A2-2837 render test (regression test) | `full` |
| T04 | Verification gates | `checklist` |
| T05 | Old-vs-new JS harness for A2-2836 and A2-2838 | `checklist` |
| T06 | Live local checks of all five defects | `full` |
| T07 | Per-ticket commits plus the spec-documents commit | `skip-eligible` |

## 1. Execution Context

| Item | Value |
|---|---|
| Worktree | The second checkout (`MARLO-pr2733-fixes`), not the main one. One AKILI session per checkout |
| Java | 17 (`marlo-parent/pom.xml`) |
| Build for live checks | Never `scripts/run-marlo-java17.sh` in this worktree. It kills the other checkout's `cargo:run`, deletes `target/` and rewrites `marlo-dev.properties`. Use `mvn -q -o -pl marlo-web -am package -DskipTests` plus `cargo:run` on non-default ports. The port edit in the pom is reverted before T07. Use a throwaway copy of the local database and a separate autosave folder (`docs/infrastructure.md` §6) |
| Maven runs | Never concurrent, and never while a delegated agent is building or testing. Measure only after the worker reports |
| Test command | `mvn -q -o -pl marlo-web -am test -Dtest=<Class> -Dsurefire.failIfNoSpecifiedTests=false` for one class; the full `-am` suite in T04 |
| Login | The local development login, on `localhost` only. Never on the test environment |
| Local database saves | Every save in T06 waits for the owner's go-ahead. A provoked server error mails a real report, so ask first |

## 2. Pre-flight Checklist

- [x] `requirements.md` approved (auto-approved, pre-approved mode, 2026-12-10).
- [x] `design.md` approved by the owner after judgment-day escalation (2026-12-10). R3-C-1 and R3-S-1 were fixed,
  not re-judged; see `judgment.md`.
- [x] Branch created from `origin/staging` at `865ea70385` with `--no-track`.
- [x] Before T02 and T03: a copy of the fixed `forms.ftl` and `studiesTemplates.ftl` is saved outside the repo
  (session scratchpad `fixed-ftl/`, 2026-12-10; sha1 `51031cbd` and `f10adce7`, equal to the branch files).
  Each red run restores the base file and then puts the fixed one back. `git diff --shortstat 865ea70385` must
  read `7 files changed, 34 insertions(+), 17 deletions(-)` again after each red run. The new test files are
  untracked, so they do not count.
- [x] The recorded red for T06 exists on the tickets. A2-2835..A2-2838 each carry a reproduction video (`F-1`..`F-4`
  `.mp4`), and all five tickets carry QA's screenshots from 2026-12-10. A2-2839 has screenshots only. No local
  "before" capture is needed, because the base code is not deployed locally.
- [x] Jira: all five issues were `Open`. At the owner's request (2026-12-10, T01 gate) each moved 291 "Fast track
  issue" → Ready To Develop, then 161 "Assignee starts working" → In Progress. Later transitions are made only when
  the owner asks.

## 3. Task List

### BUG-PR2733-REVIEW-001-T01 — Independent audit of the existing fix diff

- **Status:** `[x]` done 2026-12-10 (PASS, degraded-pair waiver approved by the owner) · **Size:** S · **Depends on:** none
- **Module:** marlo-web (read only).
- **Files touched:** none. The audit reads the seven production files of `git diff 865ea70385`.
- **Constitutional checks:** Hard rule 2: the A2-2839 hunk leaves `validate()` guarded by `if (save)` and the
  manager save chain as it was. Hard rule 3: no new `*.json` Struts path and no `/api/*` change. Hard rule 8: the
  new inline comments are in English.
- **Requirements:** FN-001..FN-005 (fix hunks), NF-001 (no permission, endpoint, parameter or session value beyond
  the per-OICR tab key)
- **Design:** §2, §5, §7, §8, DR-1; P-2, P-4, P-6, P-12, P-15
- **Scope:** read `git diff 865ea70385` (7 files) hunk by hunk. Map each hunk to its requirement and check it against
  the root cause in `proposal.md` §9. No file is edited.
- **Tests:** none (audit).
- **Falsifier:** any of these inputs yields FAIL: a hunk with no requirement; a hunk that widens a permission or adds
  an endpoint, parameter or session value other than `studyIndexTab:<expectedID>`; a JS asset change without its
  cache-bust bump.
- **Red run:** n/a — the audit produces no test.
- **Disqualifier:** an audit run on the model that wrote the fixes is not independent. The fixes were written on
  `opus`, so the Reviewer runs on another model.
- **Consumers:** none beyond those P-5 (T02) and P-7 (T05) list.
- **Review:** `full` — production code, audited by a model other than its author.
- **Skills:** `marlo-verify` (null and return-value pass), `error-handling-patterns` (the A2-2839 save path).
- **Verification:** the Reviewer's report quotes each hunk as `file:line` with its requirement and verdict. A
  hunk without a row is a FAIL.
- **Done when:** a hunk-to-requirement table is recorded in `execution.md` with PASS, or a FAIL that goes to the
  Pivot Protocol.

### BUG-PR2733-REVIEW-001-T02 — A2-2835 render test

- **Status:** `[x]` done 2026-12-10 (PASS) · **Size:** M · **Depends on:** T01
- **Module:** marlo-web (tests).
- **Files touched:** `marlo-web/src/test/java/org/cgiar/ccafs/marlo/ftl/QaPopUpNewCommentRenderTest.java` (new). `forms.ftl` is restored to
  base and back for the red run only.
- **Constitutional checks:** GPL header (Hard rule 6); 2-space indent, 120-char lines, braces on the same line
  (Hard rule 7); English only (Hard rule 8); no mocking library, since none is on the classpath (P-10).
- **Requirements:** FN-001; FN-001-a, FN-001-b, FN-001-c
- **Design:** DR-2; P-2, P-4, P-5, P-13, P-16, P-17, P-18, P-19
- **Scope:** new `marlo-web/src/test/java/org/cgiar/ccafs/marlo/ftl/QaPopUpNewCommentRenderTest.java`, with the GPL
  header. The test does the following:
  - It builds the Struts-like `Configuration` (precedent `ProjectLocationsPreservedInputsTest.strutsLikeConfiguration`,
    `:64-71`) with the rethrow handler, and loads `src/main/webapp` through a file template loader.
  - It auto-imports `forms.ftl` as `customForm` and supplies the A2-2835 data model of DR-2. That model includes the
    specificity `feedback_new_comment_field_active` as on, and no `showTitle`.
  - It renders `customForm.qaPopUpMultiple` and also runs a parse-only case over `forms.ftl` (DR-5).
- **Tests:** four cases.

  | Case | Input | Assertion | Clause |
  |---|---|---|---|
  | 1 | read-only, `canLeaveComments` true | a `textarea` with `id="New comment"`; no hidden input with that id | FN-001-a THEN and AND IT MUST NOT |
  | 2 | read-only, `canLeaveComments` false | no `textarea` and no visible (non-hidden) input with that id | FN-001-b THEN and BUT |
  | 3 | editable, `canLeaveComments` true and false | a `textarea` with that id in both runs; the same control and attributes the base renders | FN-001-c |
  | 4 | all four combinations | the *Reply* control of `qaCommentReplyBlock` is the same control, with the same attributes, as at base | FN-001-a BUT |

- **Falsifier:** both mutations below make the test go red.
  - Base line `editable=editable` (P-2) → case 1 red, because a hidden input renders instead of the textarea.
  - `editable=true` (always editable) → case 2 red. This proves case 2 is not inert.
- **Red run:** `predicted — greenfield artifact (observed in T02)`. The baseline observed by the scratch render on
  FreeMarker 2.3.32 was `old editable=false canLeave=true | New comment: HIDDEN` (P-19). T02 restores the base
  `forms.ftl` and runs the test. Only case 1 may fail, on its assertion, and the failure is quoted verbatim. Cases
  2–4 must pass on the base: that is the base capture for FN-001-a BUT and FN-001-c. Both falsifier mutations are
  then run and quoted. Finally the fixed file is restored, and every case passes.
- **Disqualifier:** a red that comes from an exception (`InvalidReferenceException`, template not found) is a setup
  failure, not evidence. So is any case that passes under its own falsifier mutation, or a diff stat that does not
  read 34/17 after the restore.
- **Consumers:** `feedbackAutoImplementation.js` reads the box as `textarea[id="New comment"]` (12 sites) and
  `textarea[name="New comment"]` (`:758`) (P-5). The test asserts on `id` and `name`. Test-file sweep:
  `grep -rln -E "qaPopUpMultiple|New comment" marlo-web/src/test` → no hit at `865ea70385`.
- **Cannot prove:** the test reads rendered markup. It cannot show that the box is usable on the page, because the
  feedback JS wiring and the CSS are not run. T06 L1 proves that.
- **Review:** `full` — new test code with an executed falsifier.
- **Skills:** `marlo-verify`, `tdd`.
- **Verification:** `mvn -q -o -pl marlo-web -am test -Dtest=QaPopUpNewCommentRenderTest
  -Dsurefire.failIfNoSpecifiedTests=false`, once on the base `forms.ftl` (red), once per falsifier mutation and
  once on the fixed file (green). Then `git diff --shortstat 865ea70385` must read
  `7 files changed, 34 insertions(+), 17 deletions(-)`.
- **Done when:** the red, both mutations and the green are quoted in `execution.md`; the test class compiles
  under T04's clean recompile; the fixed `forms.ftl` matches the branch again.

### BUG-PR2733-REVIEW-001-T03 — A2-2837 render test

- **Status:** `[x]` done 2026-12-11 (PASS) · **Size:** M · **Depends on:** T01
- **Module:** marlo-web (tests).
- **Files touched:** `marlo-web/src/test/java/org/cgiar/ccafs/marlo/ftl/OicrCommunicationsReadOnlyRenderTest.java` (new).
  `studiesTemplates.ftl` is restored to base and back for the red run only.
- **Constitutional checks:** the same as T02: GPL header, Checkstyle rules, English only, no mocking library.
- **Requirements:** FN-003; FN-003-a, FN-003-b
- **Design:** DR-2; P-13, P-15, P-16, P-17, P-18, P-19
- **Scope:** new `marlo-web/src/test/java/org/cgiar/ccafs/marlo/ftl/OicrCommunicationsReadOnlyRenderTest.java`, with
  the GPL header. Same configuration as T02, but with the A2-2837 data model of DR-2 and P-17:
  - `partners` (empty), `crpSession`, `baseUrl`, `baseUrlCdn`, `editable` and `logged`. `projectID` and
    `expectedID` carry `!` defaults in the template, and `actualPhase` sits behind a guard, so none of the three is
    needed;
  - the `s` tags `text`, `param`, `url`, `fielderror`, `property` and the form tags;
  - an `action` whose `changedField` returns null and every other method an empty list (`getUserList` among them);
  - `expectedStudy` with study type 1, so `deliverablePartnerMacro` renders. `deliverableMacros` is imported by
    `studiesTemplates.ftl:2` itself.

  The test loads the real `urlGlobalParams.ftl`, never an empty stand-in. Its `s.property` stub resolves OGNL-like
  paths against the model (P-15). It renders `studies.oicrCommunications`, and also runs a parse-only case over
  `studiesTemplates.ftl` (DR-5). The fixture is the one in the requirement: links `["", "https://example.org/a?x=1&y=2"]`,
  and publications `[blank, {name: "Jane <Doe>", position: "Lead", affiliation: "CIAT"}]`, with study type 1.
- **Tests:** four cases.

  | Case | Input | Assertion | Clause |
  |---|---|---|---|
  | 1 | read-only | the shown link value is `https://example.org/a?x=1&amp;y=2` (escaped once) | FN-003-a THEN |
  | 2 | read-only | the publication values are `Jane &lt;Doe&gt;`, `Lead` and `CIAT` | FN-003-a AND |
  | 3 | read-only | no `span.fieldEmpty` (`forms.ftl:47`, the *Prefilled if available* placeholder) inside a filled row; no row for the blank link or the blank publication | FN-003-a BUT and AND IT MUST NOT |
  | 4 | editable | every `expectedStudy.links[N]` and `expectedStudy.publications[N]` input keeps the name, id and value the base renders | FN-003-b |

- **Falsifier:** each mutation below makes the test go red.
  - Remove `value=` from `oicrLink` / `oicrPublication` (base `:1498` / `:1512`) → cases 1 and 2 red.
  - Remove the read-only `?filter` (`:1371-1374`) → case 3 red, because a blank row shows. This proves the
    blank-row assertion is not inert.
  - Disable auto-escaping in the test configuration (`DISABLE_AUTO_ESCAPING_POLICY`) → cases 1 and 2 red, because
    the value renders as `&` and `<`. This proves the escaping assertion depends on the P-13 configuration.
- **Red run:** `predicted — greenfield artifact (observed in T03)`. The baseline observed by the scratch render on
  FreeMarker 2.3.32 was `hidden expectedStudy.links[0].link = ""` (P-19). T03 restores the base
  `studiesTemplates.ftl` and runs the test. Cases 1–3 may fail, on their assertions, quoted verbatim. Case 4 and
  the blank-row half of case 3 must pass on the base: that is the base capture for FN-003-b. The three mutations
  are then run and quoted. Finally the fixed file is restored, and every case passes.
- **Disqualifier:** a red that comes from an exception is not evidence. A missing `logged` gives an
  `InvalidReferenceException` from `urlGlobalParams.ftl:3`, which is P-17's named risk. A stub copy of an include
  that the real app loads also disqualifies the run, as does a case that passes under its own falsifier.
- **Consumers:** the posted input names `expectedStudy.links[N].*` and `expectedStudy.publications[N].*` are read by
  the action's binding in edit mode, which case 4 pins. Test-file sweep:
  `grep -rln -E "oicrCommunications|oicrLink|oicrPublication|studiesTemplates" marlo-web/src/test` → no hit at
  `865ea70385`.
- **Cannot prove:** the test reads rendered markup. It cannot show what the reviewer sees on the page. T06 L3
  proves that.
- **Review:** `full` — new test code with an executed falsifier.
- **Skills:** `marlo-verify`, `tdd`.
- **Verification:** the same command with `-Dtest=OicrCommunicationsReadOnlyRenderTest`, on the base
  `studiesTemplates.ftl` (red), once per mutation and on the fixed file (green), then the same `--shortstat`
  check.
- **Done when:** the red, all three mutations and the green are quoted in `execution.md`; the fixed
  `studiesTemplates.ftl` matches the branch again.

### BUG-PR2733-REVIEW-001-T04 — Verification gates

- **Status:** `[x]` done 2026-12-11 (PASS) · **Size:** S · **Depends on:** T02, T03
- **Module:** marlo-data, marlo-web.
- **Files touched:** none.
- **Constitutional checks:** Hard rule 7 through the Checkstyle delta; the cache-busting rule (`?YYYYMMDD`
  equals the edit date, 2026-12-10).
- **Requirements:** NF-002, NF-003
- **Design:** DR-5; §17 decomposition
- **Scope:** run the `marlo-verify` gates on the branch with the two new tests in place:
  - Gate 1: clean recompile of `marlo-data` and `marlo-web`.
  - Gate 2: Checkstyle with `--baseline` on the changed Java file and the two new tests.
  - Gate 4: Java hygiene.
  - Gate 3: the cache-bust check.
  - DR-5: a one-off parse of `projectActivities.ftl` and `projectStudy.ftl` with the Struts-like configuration,
    done outside the repo.
  - Gate 5: the full suite, `mvn -q -o -pl marlo-web -am test`.
- **Tests:** the full suite, with the new tests included.
- **Falsifier:** each check below fails on a defect.
  - A compile error, or a marlo-web count far below the ~1040 files, means stale classes.
  - Any Checkstyle violation above the HEAD baseline fails.
  - A `FIX` line from the hygiene check fails.
  - A stale `?YYYYMMDD` on `projectActivities.ftl:7` or `projectStudy.ftl:11` fails.
  - A parse error in either view fails.
- **Red run:** n/a — gates over existing code. The bump check is falsified by construction: an unchanged reference
  would be stale against today's edit date.
- **Disqualifier:** a run beside an active build, or a `| tail` exit code read instead of Maven's, is not evidence.
- **Consumers:** n/a.
- **Review:** `checklist` — no code is authored. The Reviewer checks that the quoted outputs are complete.
- **Skills:** `marlo-verify`.
- **Verification:** the commands in Scope, run one after another: `clean-compile.sh`,
  `checkstyle.sh --baseline <files>`, `java-hygiene-check.sh`, `cache-bust-check.sh` (all under
  `.claude/skills/marlo-verify/scripts/`), the one-off parse and `mvn -q -o -pl marlo-web -am test`. Maven's own
  exit status is read, never a pipe's.
- **Done when:** each gate's own output line is quoted in `execution.md`: the file counts, the Checkstyle counts
  before and after, the hygiene summary, the cache-bust ok line, the parse result and the suite totals.

### BUG-PR2733-REVIEW-001-T05 — Old-vs-new JS harness for A2-2836 and A2-2838

- **Status:** `[x]` done 2026-12-11 (PASS on attempt 2, after the Pivot proposed 2026-12-10 and approved 2026-12-11) · **Size:** M · **Depends on:** T01
- **Module:** none. The pages live in the session scratchpad, outside the repository.
- **Files touched:** none in the repository.
- **Constitutional checks:** n/a — no repository change. The scratch pages are never committed.
- **Requirements:** FN-002 (FN-002-a, FN-002-b); FN-004 (FN-004-a, and its read-only clause)
- **Design:** DR-4; P-6, P-7, P-8, P-21, P-22
- **Scope:** scratch pages outside the repo, never committed, that load `git show 865ea70385:<file>` (old) and the
  working-tree file (new) against the same DOM fixture, driven by Playwright. The previous session's `actjs` page
  is the starting point. Before any case runs, a `diff` shows that the old file equals base and the new file equals
  the branch.
- **Tests:**

  | Case | Fixture and steps | Old must show | New must show | Clause |
  |---|---|---|---|---|
  | A1 | saved cards 0..2; remove the **highest** index (2), add, Undo | two cards posting `projectActivities[2]` | distinct indices; the added card above every rendered or reserved index | FN-002-a THEN, AND IT MUST, BUT |
  | A2 | after A1: repeat Remove → Add → Undo on another card, then add two in a row | the A1 duplicate is still there (the second cycle, on a lower card, adds none) | every index distinct | FN-002-b |
  | B1 | input `OICR-123` with the chip; clear the input | chip still `OICR-123` | chip empty | FN-004-a THEN, BUT |
  | B2 | after B1: type `OICR-456` | chip `OICR-456` | chip `OICR-456` | FN-004-a AND |
  | B3 | no input on the page, chip server text `OICR-123` | chip `OICR-123` | chip `OICR-123` | FN-004 "no input at all" clause |
  | B3b | the real read-only shape (P-22): `<p>OICR-123</p>` plus the hidden input `name="expectedStudy.projectExpectedStudyInfo.allianceOicr" value="OICR-123"`, chip server text `OICR-123` | `inputCount:1`; chip `hidden` while the field is hidden; then chip `OICR-123` | the same | FN-004 read-only clause (amended 2026-12-11) |

- **Falsifier:** the old files are the mutation. A1 and B1 go red on old. A fixture that removes a card below the
  highest index is inert, because the old code also gives a fresh index there (P-6: `nextActivityIndex` is the DOM
  maximum plus one). The baseline below shows it: the second cycle on card 1 added no duplicate on old. B3 must
  prove `refreshAid` actually ran. Hide `#allianceOICRIdContainer` and change the `#allianceTab` style: the chip
  turns `hidden`. Then show the field again and read the text. B3b runs the same steps on the hidden-input page, and
  must also read `inputCount:1`, so the new code takes the `$aidInput.val()` branch the real read-only page reaches.
- **Red run:** observed at specify time (2026-12-10). The scratch pages loaded `git show 865ea70385:<file>` (old)
  and the working-tree file (new). `diff -q` read `OLD=base` and `NEW=branch` for both files. The add was emulated:
  `nextActivityIndex()` was called and a card with that index appended.

  | Case | Old (base) | New (branch) |
  |---|---|---|
  | A1 | `"A1_added":2,"A1_afterUndo":"0,1,2,2"` | `"A1_added":3,"A1_afterUndo":"0,1,2,3"` |
  | A2 | `"A2_afterSecondCycle":"0,1,2,2,3"`, `"A2_final":"0,1,2,2,3,4,5"`, `"duplicates":"2"` | `"A2_final":"0,1,2,3,4,5,6"`, `"duplicates":""` |
  | B1 | `"B1_afterClear":"\"OICR-123\""` | `"B1_afterClear":"\"\""`, `"B1_hidden":true` |
  | B2 | `"B2_afterType":"\"OICR-456\""` | `"B2_afterType":"\"OICR-456\""` |
  | B3 | `"B3_afterRefresh":"OICR-123"` | `"refreshAidRan_hiddenWhileFieldHidden":true`, `"B3_text":"OICR-123"` |

  The only console error on any page was the favicon 404. T05 re-runs the cases and drives the add through the
  real `addActivity`, with a `#cacActivityTemplate` fixture and a `select2` stub. If the real add cannot run, the
  emulation stands and the task records that as a gap. The old and new outputs are quoted in `execution.md`.
- **Disqualifier:** a page whose old file differs from base, or a red on old that comes from a script error rather
  than the duplicate index or stale chip, is not evidence. So is a B3 or B3b run that never shows the chip going
  `hidden`, because then `refreshAid` never ran, and a B3b run that reads `inputCount:0`.
- **Consumers:** no selector or DOM hook changes: `.index`, `[data-cac-activity]`, `[data-ocf-aid-chip]` and the
  `allianceOicr` input are as before. The posted `projectActivities[N]` indices are read by
  `ProjectActivitiesAction.bindActivitiesFromRequest`, whose `TreeSet` merges a duplicate index (P-7); T06 L2 checks
  that end to end. Test-file sweep:
  `grep -rln -E "nextActivityIndex|cacIndexFloor|refreshAid|data-ocf-aid" marlo-web/src/test` → no hit at
  `865ea70385`.
- **Review:** `checklist` — scratch evidence. The Reviewer checks the quoted old/new outputs against the table.
- **Skills:** `systematic-debugging`.
- **Verification:** a Playwright evaluation of each page served from `127.0.0.1`. Its JSON output per case is
  quoted with the console error list; only the favicon 404 is accepted there.
- **Done when:** the old and new outputs of all six cases (B3b added by the Pivot approved 2026-12-11) are quoted in
  `execution.md`, with the two `diff` results.

### BUG-PR2733-REVIEW-001-T06 — Live local checks

- **Status:** `[x]` done 2026-12-11 (PASS on attempt 2; attempt 1 FAIL, record-only) · **Size:** L · **Depends on:** T04, T05
- **Module:** marlo-web (a running local instance).
- **Files touched:** `marlo-web/pom.xml` cargo ports (`:497` and the other cargo ports), only when another
  instance holds them; reverted before T07. The gitignored `marlo-dev.properties` points at the throwaway
  database copy and its own autosave folder.
- **Constitutional checks:** Hard rule 12: no credential file is committed. Screenshots stay outside the
  repository unless the owner asks for them under `probes/`, and then the Hard rule 12 grep runs first. Login
  happens on `localhost` only.
- **Requirements:** FN-001..FN-005 (FN-005-a and FN-005-b live only, DR-3); the layout row of the
  `requirements.md` §7 defect-class table
- **Design:** DR-3, §18; P-3, P-12, P-20, P-21, P-22, P-23
- **Scope:** a local instance per §1 Execution Context, logged in on `localhost`.

  | Check | Steps | Expected | Saves to the local DB |
  |---|---|---|---|
  | L1 A2-2835 | open a read-only OICR as a user with `can_leave_comments`, then the read-only Safeguards section of the same project (`safeguard.ftl`, the fifth caller, P-3) | the *New comment* box is usable on both; one screenshot each | none, or one comment if the owner allows it |
  | L2 A2-2836 | Cluster Activities: remove the highest card, add, Undo, Save | distinct cards after reload | yes, ask first |
  | L3 A2-2837 | read-only OICR with a blank link before a filled one | the filled values are shown | setting up the data: ask first |
  | L4 A2-2838 | OICR edit: clear the Alliance OICR ID, then type a value. Then open a read-only OICR that has an Alliance OICR ID (added by the Pivot approved 2026-12-11, P-22) | the chip empties, then shows the typed value; on the read-only OICR the chip keeps the saved ID as its text and is shown or hidden with the Alliance OICR ID field, as in T05 B3b. *Amended 2026-12-11 (second T06 Pivot, approved by the spec owner):* the first version read "on the read-only OICR the chip shows the saved ID". A read-only page collapses that field through a defect that predates this spec (`updateAllianceTab`, `projectStudy.js:748-766`), so the chip is not shown there; that defect is tracked as A2-2840 | none (no save) |
  | L5 A2-2839 negative | OICR A on a non-default tab, save ending in REDIRECT, then open OICR B, then reopen A | B opens on its default tab; A also opens on its default tab, so no remembered tab is left | yes, ask first |
  | L6 A2-2839 positive | OICR A on tab T, save with SUCCESS; reopen A later | the reload opens on T; the next visit opens on the default tab | yes, ask first |

- **Tests:** the six manual checks L1–L6 in the Scope table.
- **Falsifier:** the reproductions recorded before the fix are the red. Each check fails if the defect's symptom
  reappears.
- **Red run:** observed before the fix and attached to the tickets: the `F-1`..`F-4` videos on A2-2835..A2-2838, and
  QA's screenshots on all five (for A2-2839, `A2-2839-02_other_oicr_opens_on_communications`).
- **Disqualifier:** a screenshot that is stored but not opened is not evidence (`KZ-changes--partner-request-approval-per-unit-2`).
  So is a save that ran before the page's JS had initialised, or any check run on the test environment.
- **Consumers:** n/a.
- **Review:** `full` — the Reviewer opens every screenshot.
- **Skills:** `systematic-debugging`.
- **Verification:** each check's screenshot, opened and described by the Reviewer. For L2, L5 and L6, the
  page after the reload is captured too. After the pom revert, `git diff --stat 865ea70385` is run.
- **Done when:** all six checks are recorded with their screenshots and each owner go-ahead. The pom port edit is
  reverted, and `git diff --stat 865ea70385` shows only the 7 production files.

### BUG-PR2733-REVIEW-001-T07 — Commits

- **Status:** `[x]` done 2026-12-11 (REVIEW_SKIPPED: skip-eligible claim earned; evidence re-run VERIFIED) · **Size:** S · **Depends on:** T06
- **Module:** marlo-web, docs.
- **Files touched:** none beyond the commit table below.
- **Constitutional checks:** Hard rule 9: commits land on `A2-2835-Fix-PR-2733-review-bugs`, never on `main`
  or `dev`. Hard rule 12: before the spec-documents commit, the committed documents are grepped for home paths,
  personal emails and names, the notification mailbox and database credentials.
- **Requirements:** OPS-001
- **Design:** §14 (each ticket's commit can be reverted on its own)
- **Scope:** one commit per ticket, each proposed with its full message and committed only after the owner approves
  that text. The prefix is `[SPEC:bugfix/pr-2733-review-bugs]`, with no AI attribution.

  | Commit | Files |
  |---|---|
  | Spec documents | this folder (`proposal.md`, `requirements.md`, `design.md`, `judgment.md`, `tasks.md`, `execution.md`) and `docs/specs/audits/security-2026-12-10.md`. The owner decides on the index, which is redacted and has 0 `confirmed` records |
  | A2-2835 | `forms.ftl`, `QaPopUpNewCommentRenderTest.java` |
  | A2-2836 | `projectActivities.js`, `projectActivities.ftl` |
  | A2-2837 | `studiesTemplates.ftl`, `OicrCommunicationsReadOnlyRenderTest.java` |
  | A2-2838 | `oicrForm.js`, `projectStudy.ftl` |
  | A2-2839 | `ProjectExpectedStudiesAction.java` |

- **Tests:** none (commits).
- **Falsifier:** a commit whose `git show --stat` lists a file of another ticket fails, as does a message without the
  prefix or with a `Co-Authored-By` line.
- **Red run:** n/a.
- **Disqualifier:** a commit made without the owner's approval of its message text is not valid. Neither is a push:
  pushing is asked for separately and is not part of this task.
- **Consumers:** n/a.
- **Review:** `skip-eligible` — claim to prove at execute time: each commit's `git show --stat` matches the table
  above, each message passes the `marlo-commit` format, and each was approved from its text.
- **Skills:** `marlo-commit`.
- **Verification:** `git show --stat <sha>` for each commit, and `git log --format=%B -1 <sha>` for each
  message.
- **Done when:** six commits exist on the branch. After the first commit of each ticket, the read-only
  `jira-status-check` agent has run and its recommendation has been shown to the owner. No transition is made
  unless the owner asks.

## 4. Dependency Graph

```
T01 (audit)
 ├── T02 (A2-2835 test) ──┐
 ├── T03 (A2-2837 test) ──┴── T04 (gates) ──┐
 └── T05 (JS harness) ──────────────────────┴── T06 (live) ── T07 (commits)
```

T02 and T03 touch different files, but both run Maven: their test runs are sequential, never concurrent.

## 5. Testing Plan

| Layer | Coverage |
|---|---|
| Unit (committed) | T02 (FN-001), T03 (FN-003): render tests, red on base, green on the fix |
| Gates | T04: compile, Checkstyle, hygiene, cache-bust, view parse, full `-am` suite |
| JS (scratch, accepted gap) | T05 (FN-002, FN-004) |
| Live (local) | T06 (all five defects; FN-005 only here, accepted gap) |
| Regression on the target platform | QA retest on the test environment after merge; it closes each ticket |

**Coverage at clause level.** Every scenario and every `BUT` / `AND IT MUST` clause has a named owner:

| Clause | Owner |
|---|---|
| FN-001-a THEN / AND IT MUST NOT / BUT | T02 cases 1 and 4 |
| FN-001-b THEN / BUT | T02 case 2 |
| FN-001-c | T02 case 3 |
| FN-002-a THEN / AND IT MUST / BUT | T05 A1, T06 L2 |
| FN-002-b | T05 A2, T06 L2 (Save without merging) |
| FN-003-a THEN / AND | T03 cases 1 and 2, T06 L3 |
| FN-003-a BUT / AND IT MUST NOT | T03 case 3 |
| FN-003-b | T03 case 4 |
| FN-004-a THEN / BUT / AND | T05 B1 and B2, T06 L4 |
| FN-004 read-only clause (amended by the 2026-12-11 Pivot) | T05 B3 (no input at all) and B3b (hidden input), T06 L4 |
| FN-005-a | T06 L5 |
| FN-005-b | T06 L6 |
| NF-001 | T01 |
| NF-002, NF-003 | T04 |
| OPS-001 | T07 |

## 6. Operational Steps

Not applicable: no migration, specificity, configuration or environment change. After the merge, ping QA to retest
on the test environment.

## 7. Rollback Plan

- Code: revert the ticket's commit. Each ticket's commit is independent of the others (design §14).
- Data: none. Old unkeyed `studyIndexTab` session values are inert and expire with the session.

## 8. Definition of Done

- [x] T01–T07 done, with their evidence quoted in `execution.md` (2026-12-11).
- [x] Both regression tests observed red on base (assertion failures) and green on the fix (`execution.md` T02, T03;
  `test-report.md` §3).
- [x] Gates green: compile, Checkstyle delta 0, hygiene with no `FIX`, cache-bust, parse, `-am` suite. The suite's one
  `EmbeddedPhantomJsTest` error is accepted as environmental (W-2) and the cache-bust `STALE` as refetch-on-change,
  the param having changed from base (W-3); neither touches the diff.
- [x] Live checks done locally, with screenshots examined (T06, 2026-12-11).
- [x] Six commits approved by the owner (2026-12-11, last `d176135bcd`). The push is asked for separately.
- [x] Follow-ups raised under the confirmed epic Bugs 2026 (A2-2054), 2026-12-11:
  - **S-1** (Activities reassigns an activity of another project by id, no ownership check) — **A2-2843**, confirmed
    live on a throwaway DB copy.
  - **S-3** (feedback QA comment created by a cross-site GET, no CSRF, `SameSite=Lax`) — **A2-2844**, confirmed live.
  - **S-2** (any logged-in user can write a feedback QA comment; author cannot be spoofed): recorded as a weak-auth
    finding, no ticket — lowest value, deferred.
  - The A2-2839 sibling tab stores (Deliverable, Innovation) were reproduced live only by forcing the REDIRECT path:
    the session key is written only under `canEdit` (so NOT_AUTHORIZED cannot leak, unlike A2-2839), and the REDIRECT
    path needs the discard-changes dialog, which needs `draft=true`, which needs autosave — disabled on both
    redesigned forms (`autoSave.js` commented out, commit `52fee22fca`). Not user-reachable on current code; recorded
    as a latent variant, no ticket. The shared `indexTab` key with AR2018 CrossCutting/Partnerships (P-14) is not a
    visible defect: those sections pick the tab from `localStorage`, not from the session key.
- [ ] QA retest on the test environment closes A2-2835..A2-2839.
