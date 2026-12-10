# Validation Report — Fix Status Justification Validation UX

**Verdict: PASS with 4 warnings.** A release combination check on 2026-12-10 (§11b) shows that PR #2733 must not ship without this fix. The code matches the revised spec (DD-3 and DD-4), every functional requirement has browser and database evidence, and the build and style gates are green. **Not yet archive-ready:** the commit and the retest on the Testing environment (design §18) are still pending.

## 1. Document Control

| Field | Value |
|---|---|
| Spec ID | CHG-STATUSJUST-001 |
| Spec Path | `changes/fix-status-justification-ux` |
| Branch | `fix/status-justification-ux` (working tree, uncommitted) |
| Date | 2026-12-09 |
| Command | `/akili-validate changes/fix-status-justification-ux` |
| Inputs | `proposal.md`, `requirements.md`, `design.md`, `tasks.md`, `execution.md`, `test-report.md` |
| Auditor model | opus, in the session that wrote T03 (see W-1) |

## 2. Summary

| Area | Result |
|---|---|
| Task completion | PASS: T01 to T04 done, each with execution evidence |
| File existence | PASS |
| Build integrity | PASS |
| Requirement coverage | PASS: FN-001 to FN-005, all three scenarios, the negative clause |
| Code quality | PASS: 4 advisory notes |
| Design conformance | PASS after correction closure (4 spec lines aligned with DD-4) |
| Test evidence | PASS: 7 of 7 E2E cases, no product bug |

| Id | Warning | Disposition |
|---|---|---|
| W-1 | Author ≠ auditor holds only partly. This validation ran on opus in the session that wrote T03. The registry's T3 is opus, and the only other alias, haiku, is under-capable for T3 | Mitigated: T03 was reviewed by `akili-reviewer` in a fresh context (3 rounds, PASS), and the tests ran on haiku |
| W-2 | The tests ran without the client-side check of A2-2798 (`e19614fdcd`, only in `dev`), test-report G-5 | **Closed 2026-12-10:** Testing environment retest of `bd70c94e5b` passed 3 of 3 (test-report §6.2) |
| W-3 | The `Status:` row of `requirements.md` and `tasks.md` still reads `Draft`; the pre-flight checkboxes and the commit and merge items of the Definition of Done are open | Close at commit time and at `/akili-archive` |
| W-4 | No automated unit test for `ProjectDescriptionValidator` (test-report G-4, PR review F-12) | Accepted. Separate task if wanted |

## 3. Task Completion

| Task | Status | Evidence | Result |
|---|---|---|---|
| T01 Remove `addFieldError`, add save guard | done, guard superseded by T03 | `execution.md` T01: gates, Reviewer PASS | PASS (history) |
| T02 Browser regression test (blocked save) | done, superseded | `execution.md` T02 | PASS (history) |
| T03 Remove the save-blocking guard (DD-3) | done | `execution.md` T03: gates, Reviewer rounds 1 FAIL, 2 FAIL, 3 PASS | PASS |
| T04 Browser regression test (save with warnings) | done | `execution.md` T04; `test-report.md` C1 to C7 | PASS |

## 4. File Existence

| File (design §2) | Expected | Found | Result |
|---|---|---|---|
| `validation/projects/ProjectDescriptionValidator.java` | No `addFieldError` | 0 occurrences | PASS |
| `action/projects/ProjectDescriptionAction.java` | Net unchanged against the state before `fae62abc31` | `git diff fae62abc31^` is empty; 14 lines removed against HEAD | PASS |
| marlo-data | No change | No change | PASS |

## 5. Build Integrity

| Gate | Command | Result |
|---|---|---|
| Clean compile | Run script build, 15:43–15:44, after the last code edit at 15:42 | BUILD SUCCESS: 2434 files (marlo-data), 1076 (marlo-web), 169 test files |
| Checkstyle | `checkstyle.sh --baseline ProjectDescriptionAction.java` | HEAD 3, working tree 3, **delta 0** (all 3 pre-existing, among them `LineLength` at line 716 and `MethodLength` at line 1052) |
| Java hygiene | `java-hygiene-check.sh` | `ok` |
| FreeMarker parse, cache-busting, i18n | — | Not applicable: no `.ftl`, CSS, JS or `.properties` changed |

The compile was not re-run here because the local server runs from `target/`. The run-script build is a clean build of the same working tree.

## 6. Requirement Coverage

| Requirement / clause | Task | Code evidence | Test evidence | Result |
|---|---|---|---|---|
| FN-001 server saves, status persisted | T03 | Guard removed; `save()` runs | C1, C2, C5 (DB) | PASS |
| FN-001 recorded as missing field | T03 (validator unchanged) | `invalidFields.put` and `saveMissingFields` | C1, C2, C5 (`section_statuses`) | PASS |
| FN-001 Submit hidden for non-SuperAdmin | Existing `menu-projects.ftl` | `completed` gate | C6 | PASS |
| FN-001 SuperAdmin override | Existing | — | C7 (partial, test-report G-2) | PASS |
| FN-002 warning banner | Existing post-save block | `actionMessages` | C1, C2 | PASS (AC wording aligned, §8) |
| FN-003 `fieldError` highlight | Existing | — | C1, C2, C5 | PASS |
| FN-004 editable, submitted values shown | T03 | SUCCESS redirect with `edit=true` | C1, C2 | PASS |
| BUT MUST NOT trigger the Struts INPUT result | T01 | No `addFieldError` | C1, C2 (editable page) | PASS |
| FN-005 normal save | — | — | C3 | PASS |
| Strict: over 100 words counted as missing | Validator | `wordCount <= 100` | C5 | PASS |
| Scenario: save unaffected for other statuses | — | `getStatusJustificationRequired()` | C4 | PASS |

`AI Agent: no`, so no eval gate applies.

## 7. Linting & Code Quality

The checks in §5 found nothing.

**4R advisory notes** (not spec violations):

| Lens | Note |
|---|---|
| Reliability | `AutoSaveReader` logged `Could not deserialize the autosaved object… Project` twice during the tests: `InaccessibleObjectException` on `java.io.File.path` under Java 17 (module `java.base` does not open `java.io`). This is pre-existing and not caused by this spec, but a draft that cannot be read is silently ignored. Worth its own ticket |
| Readability | The FTL part of `e19614fdcd` (A2-2798) reads `fieldErrors` for the justification key. Nothing raises that error since `fae62abc31`, so the branch is inert (DD-4). Remove it with A2-2734 |
| Readability | The banner shows the literal `{0} are required` (`InvalidFieldsMessages.EMPTYLIST` without an argument). Pre-existing, shared by about 130 fields, out of scope (requirements §4) |
| Risk | `ProjectPartnersValidator` keeps the same `addFieldError` pattern (design §18). Out of scope; follow-up ticket |

## 8. Design Conformance

The implementation matches DD-3 (server saves with warnings) and DD-4 (the browser check of A2-2798 stays; no server guard).

**Correction closure.** I searched every spec document for statements that DD-4 made false. Four lines were aligned in this run:

| Document | Line | Change |
|---|---|---|
| `requirements.md` | "Save with warning" scenario | Added the GIVEN line "the save reaches the server", so the scenario does not claim a save on the redesigned page |
| `requirements.md` | AC for FN-001 to FN-004 | The banner wording now matches what the page shows (test-report G-3) |
| `design.md` §1 | Architecture summary | States that on the redesigned page the client check stops the save first, and that the flow shown is the server path |
| `design.md` §13 | Security considerations | "can be saved" now applies only when the save reaches the server |

Proposal alignment: the intent, which was to restore the feedback loop without losing the data-protection purpose of A2-2791, still holds. The scope changed by decision (DD-3, DD-4), and both are recorded in the Decision Log.

Cross-document figures: the test count (7) and the task count (4) agree across `tasks.md`, `execution.md` and `test-report.md`. The design §17 budget was revised to 4 tasks in `execution.md`.

## 9. Test Evidence Summary

Taken from `test-report.md` without re-running: 1 E2E suite, 7 cases, 7 passed, 0 product bugs. Five gaps, all accepted:

| Gap | Description |
|---|---|
| G-1 | Keystroke limiter not exercised |
| G-2 | SuperAdmin Yes/No confirmation not clicked |
| G-3 | Banner wording; AC now aligned |
| G-4 | No unit test |
| G-5 | Client check absent from the test run |

The database was verified restored after the run.

## 10. Agent Guide / Constitution Impact

None. `execution.md` has no `## Constitution Impact` notes, and the spec changes no module boundary, guide, or public surface. **F-10** (add rows to the AGENTS.md "Phase to tier" table) comes from the PR #2733 review, not from this spec. It is pending on `staging`.

## 11. Remediation

| # | Action | When |
|---|---|---|
| R-1 | Commit the change with `marlo-commit` and set `Status` in `requirements.md` and `tasks.md` | Next step |
| R-2 | Merge into `dev` and retest on the Testing environment. Checks: an empty justification is blocked in the browser on the redesigned page; a justification over 100 words saves and is listed as missing; a save that navigates away (`url` set). Reporting and draft-present were already verified locally (test-report §6.1) | **Done 2026-12-10:** R-1 committed as `fbb3fa3771`, merged into `dev` as `bd70c94e5b`, and retested 3 of 3 on the Testing environment (test-report §6.2). The navigate-away save is still untested; every missing field shares that path |
| R-2b | **Release sequencing:** merge the fix into `staging` before PR #2733 merges, so that the release ships C (PR plus fix) and not B (PR as it stands). Tell the PR owner | After R-2 |
| R-3 | Optional follow-ups: `AutoSaveReader` under Java 17, `ProjectPartnersValidator` `addFieldError`, `EMPTYLIST` wording, validator unit test | Separate tickets |

## 11b. Release Combination (2026-12-10)

PR #2733 ships `staging` to `main`. A browser suite on the PR head, with and without this fix, plus an independent `akili-reviewer` analysis (test-report §6.1) give the following:

| State | Empty or over-long justification on the production page | Verdict |
|---|---|---|
| A: `main` today | Read-only page that looks saved; nothing saved | Bad (A2-2805) |
| B: PR #2733 as it stands | Nothing saved; draft and edits lost; status reverts; banner says "correctly saved" | **Worse than A** (critical) |
| C: PR #2733 plus this fix | Saved with a warning and a highlight, counted as missing; Submit hidden | Correct; `ProjectDescriptionAction` is byte-identical to `main` |

Recommendation: ship C, by landing this fix in `staging` before PR #2733 merges (R-2b). If that is not possible, revert both PR changes to this section so that the release keeps A, rather than ship B.

## 12. Archive Readiness Recommendation

**Not yet.** No FAIL remains and the warnings are accepted. Archive after R-1 and R-2:

```text
/akili-archive changes/fix-status-justification-ux
```
