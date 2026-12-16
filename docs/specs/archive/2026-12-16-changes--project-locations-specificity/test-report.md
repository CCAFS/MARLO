# Projects Locations section per Global Unit — Test Report

**Overall status: PASS.** The full `marlo-web` suite is green (1,774 run, 0 failures, 0 errors, 6 skipped). Every
automatable requirement clause has a test that goes red when its guard is removed. AC-2's submit half, first handed
off, is now proved at the menu decision (two render tests, R2 follow-up 2026-12-16); only an optional live click-through
by a non-superadmin remains with the owner.

## 1. Document Control

| Field | Value |
|---|---|
| Spec Path | `changes/project-locations-specificity` |
| Spec ID | CHG-LOCSPEC-001 |
| Branch / commit tested | `feature/project-locations-specificity` at `716b7ffd50`, plus the new untracked gap test |
| Date | 2026-12-16 |
| Leader | Claude Code session (opus) |
| Tester | `.claude/agents/akili-tester.md` (opus) — differs from the Implementer model (sonnet), so author ≠ tester holds |
| Approval Mode | gated |

## 2. Summary

| Item | Value |
|---|---|
| Suites | 1 — backend unit (JUnit 4, `marlo-web`). No frontend unit, integration or E2E harness applies; the FTL change is covered by a real-template render test |
| Testers spawned | 1, sequential (single suite). Nothing run inline |
| Author tests cited | 5 files from `/akili-execute` (T01–T04), each with a red run quoted in `execution.md` |
| New tests | 5, in `ProjectLocationsSpecificityGapTest` (268 lines), each with an executed falsifier |
| Product bugs | 0 |
| Spec tests | 32 run, 0 failures, 0 errors (Tester and Leader re-run); 33 after the validation fix R1; 35 after the R2 follow-up (Leader re-run) |
| Full suite | `mvn -o -pl marlo-web -am test`: 1,774 run, 0 failures, 0 errors, 6 skipped, exit 0 |
| Accepted gaps | AC-2 live submit click-through (optional, owner); AC-7, AC-8 toggle half verified manually only |
| Skills | `marlo-verify`, `tdd` (Tester) |

**Lookup note from the Tester:** the Leader's brief said the T01 test held migration static checks; it does not
(T01 verified the migration by a double run on a throwaway database). The gap test now adds the static check.

## 3. Backend Unit Tests

| Test class | Origin | Tests | Result |
|---|---|---|---|
| `action/BaseActionProjectLocationsSectionHiddenTest` | T01 | 9 | PASS |
| `action/json/project/ValidateProjectSectionActionLocationsHiddenTest` | T02 (+1 at validation, R1) | 4 | PASS |
| `action/json/project/ProjectLeaderEditActionLocationsHiddenTest` | T02 | 3 | PASS |
| `action/projects/ProjectLocationActionHiddenSectionTest` | T03 | 4 | PASS |
| `ftl/MenuProjectsLocationsRenderTest` (real `menu-projects.ftl`; also the FreeMarker parse gate) | T04, R2 follow-up | 4 | PASS |
| `action/ProjectLocationsSpecificityGapTest` | `/akili-test` | 5 | PASS |
| `ProjectLocationsPreservedInputsTest`, `ProjectStudiesProjectIdRenderTest` | consumers | 6 | PASS |

All paths are under `marlo-web/src/test/java/org/cgiar/ccafs/marlo/`.

### New tests and their falsifiers

Each mutation was applied to production code, the red observed, and the file restored (`git checkout -- <file>`;
`git status` then showed only the new test file). The author tests stayed green under every mutation, which is why
these tests were added.

| Mutation | Test that went red | Assertion (verbatim) |
|---|---|---|
| F1: resolver uses a fixed unit id (`Long.valueOf(45L)`) instead of the session's | `switchingFromAHidingUnitToAnotherShowsTheSectionThere`, `theResolverReadsTheRowOfTheUnitInTheSession` | `java.lang.AssertionError: unit B shows it, although the session still holds unit A's value`; `java.lang.AssertionError` |
| F2: `ProjectLeaderEditAction.execute()` validates LOCATIONS directly, bypassing the guard | `openingForProjectLeadersSkipsOnlyAHiddenLocationsSection` | `java.lang.AssertionError: Locations must not be validated: [description, partners, locations, outcomes, deliverables, activities]` |
| F2b: the loop skips LOCATIONS whatever the flag says | `openingForProjectLeadersStillValidatesAShownLocationsSection` | `java.lang.AssertionError: Locations is validated once: [description, partners, outcomes, deliverables, activities] expected:<1> but was:<0>` |
| F3: a `custom_parameters` INSERT appended to the migration | `theMigrationAddsOnlyGuardedParameterRows` | `java.lang.AssertionError: no custom_parameters row is created` |
| F4: the migration's type `'4'` changed to `'2'` | `theMigrationAddsOnlyGuardedParameterRows` | `java.lang.AssertionError: types 1, 3 and 4 only` |

## 4. Frontend Unit Tests

Not applicable. There is no JavaScript change; the only view change is one FTL attribute, covered by the render test
in §3.

## 5. Integration Tests

Not applicable. MARLO has no integration harness for Struts actions or Hibernate. The wiring was checked by the T04
manual acceptance on the local instance (`execution.md` → T04 manual acceptance).

## 6. E2E Tests

No automated E2E suite exists. The T04 manual pass drove the real application in a browser (Playwright) and is the
end-to-end evidence; see §7 rows marked "manual".

## 7. Coverage & Traceability

Short names: **BA**, **VPS**, **PLE**, **PLA**, **MENU**, **GAP** = the classes in §3, in that order.

| Requirement | Scenario / clause | Test type | Test or command | Result | Gap or notes |
|---|---|---|---|---|---|
| FN-001 | Hidden only when the value is `true`; no row, `false`, other value or no unit id keeps it | unit | BA#withoutARowTheSectionIsShown, #aFalseRowShowsTheSection, #aValueThatIsNotTrueShowsTheSection, #aTrueRowHidesTheSection, #withoutAUnitIdTheSectionIsShown | PASS | |
| FN-001 | Parameter for types 1/3/4 only | unit (static) | GAP#theMigrationAddsOnlyGuardedParameterRows | PASS | New |
| AC-1 | Entry in the menu and counts toward completeness | render + manual | MENU#flagOffKeepsTheLocationsItemAndItsCheck; T04 row "NF-001 baseline" | PASS | |
| AC-1 | BUT it must NOT be hidden because the row is missing | unit | BA#withoutARowTheSectionIsShown | PASS | |
| FN-002 / AC-2 | No Locations entry; not in sections-for-checking | render + manual | MENU#flagOnHidesTheLocationsItemAndItsCheck; T04 row "AC-2 (menu, completeness)" | PASS | |
| FN-002 / AC-2 | Completeness drops Locations | render + manual | MENU#flagOnHidesTheLocationsItemAndItsCheck (`sectionsForChecking` without `locations`); T04 (8 → 7 sections) | PASS | Corrected at validation (R9): BA#aHiddenSectionIsComplete… proves the status turns green, not the count drop |
| AC-2 | AND an otherwise-complete project can be submitted | render + code read | MENU#flagOnLetsACompleteClusterBeSubmittedWithoutLocations, MENU#flagOffKeepsTheSubmitLinkHiddenWhileLocationsIsIncomplete; `ProjectSubmissionAction.execute()` checks only upkeep and the `submitProject` permission | PASS | Live click-through optional (§9 gap 1) |
| FN-003 / AC-3 | No validation, no missing fields, no status read or written | unit | VPS#aHiddenLocationsSectionIsCompleteWithoutValidatingOrReadingTheStatus | PASS | Status fake: 0 calls |
| FN-003 / AC-3 | Hidden section matched in any case (`sectionName=Locations`) | unit | VPS#aHiddenLocationsSectionIsMatchedRegardlessOfTheSectionNameCase | PASS | Added at validation (R1) |
| AC-3 | BUT other sections unchanged | unit | VPS#aHiddenLocationsFlagDoesNotAffectAnotherSection | PASS | |
| FN-004 / AC-4 | Other sections validated, BUT Locations not | unit | PLE#aHiddenLocationsSectionIsNotValidated, #everyOtherSectionIsValidatedAsWhenLocationsIsShown | PASS | Through `validateSection()` |
| FN-004 / AC-4 | Same clause through `execute()` | unit | GAP#openingForProjectLeadersSkipsOnlyAHiddenLocationsSection, #openingForProjectLeadersStillValidatesAShownLocationsSection | PASS | New |
| FN-004 / AC-4 | No `locations` status written | unit (indirect) | Same tests: only the validator writes the status, and it is not called | PASS | §9 gap 4 |
| FN-005 / AC-5 | Stale stored status reported complete | unit | BA#aHiddenSectionIsCompleteWithoutConsultingTheStoredStatus; flag off: #aShownSectionStillFollowsTheStoredStatus | PASS | |
| SEC-001 / AC-6 | Not-authorized with or without `save` | unit + manual | PLA#aHiddenSectionRefusesWithoutFlags, #aHiddenSectionIsNotValidatedOnSave; T04 row "AC-6" | PASS | |
| AC-6 | AND IT MUST NOT run the validator | unit | PLA#aHiddenSectionIsNotValidatedOnSave | PASS | |
| AC-6 | AND IT MUST NOT persist anything | unit (indirect) + manual | PLA (`403` before `save()` dispatch; T03 M2 showed a dispatch throws); T04 row "AC-6" | PASS | §9 gap 4 |
| DA-001 / AC-7 | Rows identical after `false` → `true` → `false` | manual | T04 row "AC-7" (three MD5 checksums equal the baseline) | PASS | §9 gap 2 |
| DA-002 | Only guarded `parameters` rows, default `false`, key equals the constant | unit (static) + manual | GAP#theMigrationAddsOnlyGuardedParameterRows; T04 row "Migration" | PASS | New |
| AC-8 / NF-002 | Listed at `false`; saving `true` creates the unit's row | manual | T04 row "AC-8 (toggle half)" | PASS | §9 gap 3 |
| Key parity | Both `APConstants` copies equal the key | unit | BA#bothConstantsEqualTheParameterKey | PASS | |
| NF-001 | Flag off behaves as before | unit + render + manual | BA#aShownSectionStillFollowsTheStoredStatus, VPS#aShownLocationsSectionIsStillValidated, PLE#aShownLocationsSectionIsValidatedOnce, PLA#aShownSectionIsValidatedOnSave, #aShownSectionWithoutFlagsReturnsInput, MENU flag off, GAP#openingForProjectLeadersStillValidatesAShownLocationsSection; both consumers; T04 rows "NF-001 baseline", "Flag back off" | PASS | |
| NF-002 / AC-9 | Takes effect on the next request, no new login | unit + manual | BA (resolver reads the manager each call); T04 row "AC-9 / P-4" | PASS | |
| NF-003 / AC-9 | Resolver reads the current unit's row | unit | GAP#theResolverReadsTheRowOfTheUnitInTheSession | PASS | New |
| NF-003 / AC-9 | Unit A (on) → unit B (no row) shows Locations, even with A's value in the session | unit + manual | GAP#switchingFromAHidingUnitToAnotherShowsTheSectionThere; BA#theSessionIsNeverTheSourceOfTheAnswer; T04 row "AC-9 / NF-003" | PASS | New |

## 8. Remediation

None required. No test failed and no product defect was found.

The new test file `ProjectLocationsSpecificityGapTest.java` must be committed with this report.

## 9. Accepted Gaps

| # | Gap | Why not automated | Covered instead by |
|---|---|---|---|
| 1 | AC-2: an otherwise-complete project can be submitted with Locations hidden | The live click-through needs an unsubmitted, otherwise-complete project and a non-superadmin user; project 102077 is already submitted for Reporting 2026 | **Narrowed (2026-12-16):** the submit decision is proved by two render tests of the real `menu-projects.ftl` (flag on: Submit shown with Locations never filled; flag off: Submit hidden and the check offered), with a falsifier red; the server side (`ProjectSubmissionAction.execute()`) has no completeness check. Only the optional live click-through remains with the owner |
| 2 | AC-7 / DA-001: stored rows unchanged across toggles | No in-memory database or Hibernate harness | T04 manual checksums, identical to the pre-flight baseline; no code path writes location rows on the hidden path |
| 3 | AC-8 toggle half | Runs through the Superadmin Parameters screen, which this spec did not change | T04 manual row |
| 4 | "No status written" (AC-4) and "nothing persisted" (AC-6) proved indirectly | The only writers (the validator, `save()`) are never reached; a direct write assertion would need a manager harness | Unit tests proving the writers are not reached, plus the T04 checksums |
