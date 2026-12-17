# PR #2733 Review Defects (A2-2835..A2-2839) — Test Report

**Overall status: PASS for every requirement in scope.**

- **FN-001 and FN-003** are proven by FreeMarker render tests, each red on base `865ea70385` on its behavioural assertion and green on the fix.
- **FN-003-a had one gap**, found by the Tester: no assertion on the displayed publication text. A new test closes it. It is red on base and green on the fix.
- **FN-002, FN-004 and FN-005** have no committed automated test, because MARLO has no JS runner and no harness for the action. Their evidence is the old-vs-new JS harness (T05) and the live local checks (T06). This is an accepted gap (§9).
- **The full `-am` suite** ran 1717 tests: 1710 passed, 6 skipped and 1 has an error. The error is `EmbeddedPhantomJsTest`. The branch changes no PhantomJS file, and on this machine macOS kills any copied Mach-O binary. So the error is environmental and outside this change (§8).

No product bug was found in scope.

## 1. Document Control

| Field | Value |
|---|---|
| Spec ID | BUG-PR2733-REVIEW-001 |
| Spec path | `bugfix/pr-2733-review-bugs` |
| Command | `/akili-test bugfix/pr-2733-review-bugs` |
| Date | 2026-12-11 |
| Branch / commit under test | `A2-2835-Fix-PR-2733-review-bugs`; the third render test was committed in `62ef9d77d0` and this report in `e6946f5f6a` (branch head on origin) |
| Approval Mode | pre-approved through `/akili-validate`; this report's gate is `auto-approved (pre-approved mode)` |
| Environment | Local worktree, Maven offline (`-o`), JDK 17, macOS 27.0 (build 26A428). No server and no database in this command |
| Reference sections | `docs/trd/trd.md`: none. `docs/ux-ui/design.md`: none. The fixes restore existing controls |

## 2. Summary

| Item | Result |
|---|---|
| Suites planned | 1 run: backend unit (FreeMarker render, FN-001, FN-003, NF-003 parse). Frontend JS and E2E are cited from T05 and T06, not re-run (§4, §6) |
| Testers spawned | 1, `akili-tester` on `haiku`, run once. The fixes were written on `opus` and the regression tests on `sonnet`, so author ≠ tester holds. The wrapper's own binding (`opus`) is an Implementer model, so the model was overridden per the Tester model rule, step 2 |
| Run inline by the Leader | Adjudication only, no authoring: a re-run of `EmbeddedPhantomJsTest`, a base-template run of the new test, and Checkstyle plus hygiene on the new file |
| Skills | Tester: `marlo-verify` (Gate 5, `-am`). Effort `medium`. No deviation from the Skill Map |
| Tests added | `OicrCommunicationsReadOnlyDisplayRenderTest.java`, 2 methods (§3.2) |
| Product bugs | 0 |
| Design-detector suite | Not planned. No new UI. The spec restores existing controls, and its UX/UI design sections are `none` |

## 3. Backend Unit Tests (FreeMarker render)

### 3.1 Runs

| Run | Command | Maven exit | Result |
|---|---|---|---|
| Tester, full suite, clean | wipe of `marlo-web`/`marlo-data` classes and generated sources, then `mvn -q -o -pl marlo-web -am test` | 1 | Summed over 163 surefire reports: `Tests run 1717, Failures 0, Errors 1, Skipped 6`. The error is `EmbeddedPhantomJsTest` (§8) |
| Leader, fix | `mvn -q -o -pl marlo-web -am test -Dtest=EmbeddedPhantomJsTest,OicrCommunicationsReadOnlyDisplayRenderTest …` | 1 | `EmbeddedPhantomJsTest`: `Tests run: 31, Failures: 0, Errors: 1`, the same error. New test: `Tests run: 2, Failures: 0, Errors: 0, Skipped: 0` |
| Leader, base template | `studiesTemplates.ftl` replaced with its `865ea70385` version, both OICR render classes run, then the file restored (`git diff --quiet` clean) | 1 | New test: `Tests run: 2, Failures: 1`. The failure is `readOnlyPublicationShowsItsValuesAsText`: `java.lang.AssertionError: the read-only publication must show Jane &lt;Doe&gt; as text in a paragraph: …`. Author test: `Tests run: 5, Failures: 3`, the same three methods as in T03 |

Author classes on the fix (Tester run, verbatim):

- `OicrCommunicationsReadOnlyRenderTest`: `Tests run: 5, Failures: 0, Errors: 0, Skipped: 0, Time elapsed: 0.526 sec`
- `QaPopUpNewCommentRenderTest`: `Tests run: 5, Failures: 0, Errors: 0, Skipped: 0, Time elapsed: 0.169 sec`

Red on base for the author tests is recorded in `execution.md` (T02 and T03) and is cited here, not re-run, except for the OICR class above.

### 3.2 Test added by the Tester

`marlo-web/src/test/java/org/cgiar/ccafs/marlo/ftl/OicrCommunicationsReadOnlyDisplayRenderTest.java` is a new file. It copies the author harness and carries the GPL header. Checkstyle `--baseline`: `HEAD=0  working tree=0  delta=0`. Java hygiene: `ok`.

| Method | Clause it closes | Base | Fix |
|---|---|---|---|
| `readOnlyPublicationShowsItsValuesAsText` | FN-003-a "the shown publication values are `Jane &lt;Doe&gt;`, `Lead` and `CIAT`". The author test checks only the hidden inputs, not the displayed paragraph | **red**, `AssertionError` on the displayed text | green |
| `readOnlyFilledRowsShowNoNotProvidedPlaceholder` | FN-003-a "no *Not provided* placeholder appears for the filled rows". The author test checks the `fieldEmpty` marker, a different placeholder | green (guard: this fixture does not produce the placeholder on base) | green |

The second method is a guard, not a regression test. It goes red only if a filled read-only row renders the *Not provided* paragraph or its key.

## 4. Frontend Unit Tests

None committed. MARLO has no JavaScript test runner, and adding one is a TRD decision (`requirements.md` §4). FN-002 and FN-004 are covered by the T05 old-vs-new harness. That harness loads the real base and fixed JS on the same DOM fixture. It was reviewed and re-run by a non-author in `/akili-execute` (`execution.md` T05).

| Case | Base (`865ea70385`) | Fix |
|---|---|---|
| A1 Remove → Add → Undo | `"afterUndo":"0,1,2,2"`, `"duplicates":"2"` | `"afterUndo":"0,1,2,3"`, `"duplicates":""` |
| A2 second cycle, then two adds in a row | `"final":"0,1,2,2,3,4,5"`, `"duplicates":"2"` | `"final":"0,1,2,3,4,5,6"`, `"duplicates":""` |
| B1 clear the Alliance OICR ID | chip `"OICR-123"` | chip `""`, hidden |
| B2 type `OICR-456` | chip `"OICR-456"` | chip `"OICR-456"` |
| B3 / B3b read-only, no input / hidden input | chip keeps `OICR-123` | the same |

These cases were not re-run in this command. The harness lives in the session scratchpad and has no runner in the repository.

## 5. Integration Tests

None. FN-005 sits in `ProjectExpectedStudiesAction.save()`. That action takes 66 injected managers, and the test classpath has no mocking library (`design.md` P-10, P-11, DR-3), so no integration harness exists for it. FN-005 is verified live (§6).

## 6. E2E Tests (live local checks, T06)

These ran in `/akili-execute` T06 on 2026-12-11. The setup was a local instance built from the branch, a throwaway copy of the database, and every save approved by the owner. They were not re-run here: a re-run means new database saves, and the evidence is from the same day on the same commits.

| Check | Requirement | Result |
|---|---|---|
| L1 OICR, L1 Safeguards | FN-001 | pass. Safeguards needed its field row renamed and activated in the throwaway copy only; that pre-existing data defect is now A2-2842 |
| L2 | FN-002 | pass. Remove → Add → Undo posted indices `[0]`, `[1]`, `[2]`, and the save kept both activities |
| L3 | FN-003 | pass (links). No phase-429 OICR has a blank publication before a filled one, so publications rest on the render tests (§3) |
| L4 edit, L4 read-only | FN-004 | pass. The read-only case passes against the L4 row as amended (P-23, A2-2840) |
| L5 | FN-005-a | pass. After a redirecting save of A, OICR B opens on its default tab, and A reopens on its default tab |
| L6 | FN-005-b | pass. The reload after a successful save opens the saved tab (confirmed from the response body), and the next visit opens the default tab |

## 7. Coverage & Traceability

| Requirement | Scenario / clause | Test type | Test or evidence | Result | Gap or notes |
|---|---|---|---|---|---|
| FN-001 | a: commenter gets a `New comment` textarea | Render | `QaPopUpNewCommentRenderTest.readOnlyCommenterGetsWritableTextarea` | pass; red on base (T02) | — |
| FN-001 | a: not a hidden input | Render | same method | pass | — |
| FN-001 | a: Reply unchanged | Render | `replyBoxIsTheSameInEveryCombination` | pass | Expected attributes are literals taken from base, not a live diff against base |
| FN-001 | b: no textarea for a non-commenter | Render | `readOnlyNonCommenterGetsNoWritableControl` | pass | — |
| FN-001 | b: no other writable form | Render | same method, any input with that id must be `hidden` | pass | Scans `input` and `textarea` only |
| FN-001 | c: edit mode unchanged | Render | `editModeRendersTheSameNewCommentBox` | pass | — |
| FN-001 | live, read-only forms | E2E | T06 L1 | pass | — |
| FN-002 | a, b: distinct indices after Remove / Add / Undo cycles | JS harness + E2E | T05 A1, A2; T06 L2 | pass (base red) | G-1 |
| FN-003 | a: link escaped once and shown | Render | `OicrCommunicationsReadOnlyRenderTest.readOnlyLinkShowsItsOwnValue` | pass; red on base | — |
| FN-003 | a: publication values shown | Render | `OicrCommunicationsReadOnlyDisplayRenderTest.readOnlyPublicationShowsItsValuesAsText` (new) | pass; red on base | Closed in this command |
| FN-003 | a: no *Not provided* for filled rows | Render | `readOnlyFilledRowsShowNoNotProvidedPlaceholder` (new) | pass | Guard; green on base too |
| FN-003 | a: blank rows not shown | Render | `readOnlyHasNoPlaceholderAndNoBlankRow` | pass; red on base | — |
| FN-003 | b: edit-mode inputs unchanged | Render | `editModeKeepsNamesIdsAndValues` | pass | Expected map is literal, from base |
| FN-003 | live, read-only links | E2E | T06 L3 | pass | G-4 |
| FN-004 | a: chip empties, then shows `OICR-456`; read-only keeps the saved text | JS harness + E2E | T05 B1, B2, B3, B3b; T06 L4 | pass (base red on B1) | G-1 |
| FN-005 | a: refused or redirecting save leaves no tab | E2E | T06 L5 | pass | G-2 |
| FN-005 | b: successful save restores the tab once | E2E | T06 L6 | pass | G-2 |
| NF-001 | no widened permission, endpoint or session value | Security audit | `docs/specs/audits/security-2026-12-10.md` (0 `confirmed`) | pass | S-1..S-3 pre-existing, out of scope |
| NF-002 | cache-bust bumped | Gate | T04 Gate 3 | pass | — |
| NF-003 | compile, Checkstyle, hygiene, parse, `-am` suite | Gates | T04; this report §3 | pass except the environmental suite error | G-6 |
| OPS-001 | one commit per ticket, prefixed, no attribution, approved | Git | T07; Verifier VERIFIED | pass | — |

## 8. Remediation

| Finding | Cause | Action |
|---|---|---|
| `EmbeddedPhantomJsTest.theRealResourceExtractsToTheKnownBuild`: `PhantomJsRenderer$DeadlineExpiredException: PhantomJS was killed at the render deadline` (`EmbeddedPhantomJsTest.java:200`) | Environmental and outside this change. `git diff --name-only 865ea70385 HEAD` names no PhantomJS file. On this machine a copy of `/bin/echo` exits 137 (SIGKILL), both in the temp directory and in the scratchpad, while a shell script runs. So macOS 27.0 kills copied Mach-O binaries, and the extracted PhantomJS is one. The T04 run earlier the same day passed 1715 of 1715; what changed between the two runs is unconfirmed | No change in this spec. Re-run the suite where PhantomJS can execute (the Linux run recorded by `changes/local-pdf-report-engine`), or on this machine once the binary is allowed. Until then, local PDF renders on this machine fail as well (the renderer's own warning says so) |

## 9. Accepted Gaps

| ID | Gap | Why | Substitute evidence |
|---|---|---|---|
| G-1 | No committed automated test for FN-002 and FN-004 | No JS runner in MARLO; out of scope (`requirements.md` §4) | T05 old-vs-new harness (base red, fix green), T06 L2 and L4 |
| G-2 | No unit test for FN-005 | No mocking library; the action takes 66 managers (`design.md` DR-3) | T06 L5 and L6 |
| G-3 | L1 Safeguards needed a data change (field row 103) in the throwaway copy | Pre-existing data defect, now A2-2842 | L1 on OICR passed without it |
| G-4 | No live publication case for FN-003 | No phase-429 OICR has a blank publication before a filled one | Render tests, including the new red-on-base method |
| G-5 | Local evidence only | Promotion is the owner's release call | QA's retest on the test environment closes A2-2835..A2-2839 |
| G-6 | `EmbeddedPhantomJsTest` errors on this machine | Environmental (§8) | 1710 passed, 6 skipped, 1 error of 1717; the T04 run passed 1715 of 1715 |
| G-7 | No design-detector suite | No new UI; the change restores existing controls | T06 screenshots, examined by the Reviewer |
| G-8 | FN-005 live check (T06 L5) exercises the REDIRECT path only; the NOT_AUTHORIZED path is not driven live | No seeded unprivileged user on the throwaway copy; the key is written only before `return SUCCESS`, so a refused save leaves nothing (read of `ProjectExpectedStudiesAction.save()`, and T01) | Code reading + T01; the fix moves the session write to the SUCCESS branch, under this OICR's id |
