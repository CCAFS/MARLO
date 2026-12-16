# Projects Locations section per Global Unit — Execution Log

## Document Control

| Field | Value |
|---|---|
| Spec Path | `changes/project-locations-specificity` |
| Spec ID | CHG-LOCSPEC-001 |
| Branch | `feature/project-locations-specificity` (spec commit `da764cce68`) |
| Approval Mode | gated |
| Leader | Claude Code session (opus); Implementer via `.claude/agents/akili-implementer.md` (sonnet); Reviewer via `.claude/agents/akili-reviewer.md` (opus) |
| Persona check | `akili doctor --agents` on 2026-12-16 reports the `.agents/` sections UNMARKED. The owner accepted this on 2026-12-14 (fix pending on staging); not a blocker |
| Started | 2026-12-16 |

## Pre-flight

### AC-7 baseline (Leader, read-only, 2026-12-16, before T01)

Schema `partroute_local` (the local dev schema the T04 instance uses). Project **102077** (AICCRA, active locations in
phases ≥ 2026). The query ran in one session with `SET SESSION group_concat_max_len=10000000`, so the checksum covers
every row.

| Table (filter) | Columns hashed, ordered by `id` | Rows | MD5 |
|---|---|---|---|
| `project_locations` (`project_id=102077`) | `id, loc_element_id, id_phase, is_active, loc_element_type_id` | 270 | `e4b2913dccd01c843692551a2900fa7b` |
| `project_location_element_types` (`project_id=102077`) | `id, loc_element_type_id, is_global` | 1 | `9dffeb1336d46b81783c13eaa55ecd95` |
| `section_statuses` (`project_id=102077 AND section_name='locations'`) | `id, cycle, year, upkeep, missing_fields` | 16 | `81274e1f6803980dc7a6b44188d5f246` |

## Budget Tracking

| Measure | Budget (design §13, amended after the T02 tripwire and accepted again after T04, 2026-12-16) | Running total |
|---|---|---|
| Tasks | 4 | 4 closed (T01–T04) |
| Production LOC | ~85 (was ~60); actual ~90 accepted by the owner after T04 | ~90 |
| Test LOC | ~690 (was ~300–380); actual ~840 accepted by the owner after T04 | 840 (+268 from `/akili-test` = 1,108) |
| Review rounds | 6 | 5 |

## Task Execution History

### CHG-LOCSPEC-001-T01 — Specificity foundation: migration, constants, resolver, section status

| Field | Value |
|---|---|
| Final status | **PASS** (attempt 1) |
| Date | 2026-12-16 |
| Requirements covered | LOCSPEC-FN-001, FN-005, DA-002, NF-001, NF-003 (resolver half); AC-1 (resolver half), AC-5, AC-8 (migration half), AC-9 (resolver half) |
| Implementer attempts | 1 |
| Skills / effort | `marlo-migration`, `marlo-verify`, `error-handling-patterns` (as listed by the task) · medium |
| Review mode | Parallel lens reviewers (the task touches a migration): R-A conformance + readability/reliability; R-B conformance + resilience/risk |

**Attempt 1**

- **Files changed:**
  - `marlo-web/src/main/resources/database/migrations/V2_6_0_20261216_0834__CreateProjectLocationsSectionHiddenSpecificity.sql` (new, 19 lines)
  - `marlo-data/.../config/APConstants.java` (+2)
  - `marlo-web/.../config/APConstants.java` (+2)
  - `marlo-web/.../action/BaseAction.java` (+30: `isProjectLocationsSectionHidden()` after `isCrpClosed`; early `LOCATIONS` branch in `getProjectSectionStatus`)
  - `marlo-web/src/test/java/.../action/BaseActionProjectLocationsSectionHiddenTest.java` (new, 202 lines, 9 tests)
- **P-13 settled (scope step 1):** `SHOW INDEX FROM parameters` → only `PRIMARY(id)` and the non-unique
  `parameters_global_unit_id_fk(global_unit_type_id)`. There is no unique index on `key`, so the `NOT EXISTS` guard is
  required. Design P-13 moves from `UNVERIFIED` to verified by this run.
- **Migration double run** on the throwaway DB `locspec_t01_tmp` (a copy of `parameters` and `custom_parameters` from
  `partroute_local`; dropped afterwards and confirmed gone). Counts are rows for the key:

  | Step | `parameters` | `custom_parameters` |
  |---|---|---|
  | Before | 0 | 0 |
  | Run 1 | 3 | 0 |
  | Run 2 | 3 | 0 |
  | Guard dropped, run twice | 6 | 0 |

- **Implementer verification:**
  - Clean compile (wipe + `mvn -q -o -pl marlo-data,marlo-web -am test-compile -DskipTests`): exit 0.
  - `mvn -q -o -pl marlo-web -am test -Dtest='BaseActionProjectLocationsSectionHiddenTest,BaseActionGlobalUnitRulesTest' ...`: exit 0, 19 run, 0 failures.
  - Checkstyle (`.claude/skills/marlo-verify/scripts/checkstyle.sh --baseline` on the 4 Java files): HEAD=9, tree=9, delta 0.
  - Java hygiene: no FIX lines.
- **Falsifier reds (Red run: observed in T01, quoted from the Implementer report).** Each mutation was applied to the
  post-change code, the suite run, and the file restored.
  - Resolver returns `true` on a missing row: `withoutARowTheSectionIsShown` red (bare `java.lang.AssertionError`), and
    `theSessionIsNeverTheSourceOfTheAnswer` red.
  - Resolver reads `getSessionValue(key)`: `theSessionIsNeverTheSourceOfTheAnswer`, `aTrueRowHidesTheSection` and
    `aHiddenSectionIsCompleteWithoutConsultingTheStoredStatus` red.
  - Early `LOCATIONS` branch deleted: `aHiddenSectionIsCompleteWithoutConsultingTheStoredStatus` red on its first
    `assertTrue` ("expected true", bare `java.lang.AssertionError`).
  - marlo-web literal changed: `bothConstantsEqualTheParameterKey` red with
    `expected:<...tions_section_hidden[]> but was:<...tions_section_hidden[X]>`.
  - marlo-data literal changed: `bothConstantsEqualTheParameterKey` red with
    `java.lang.AssertionError: marlo-data declares the constant with the key as its value`.
  - Migration guard dropped and run twice: 6 rows, not 3.
  - Disqualifier: every Proxy fake throws `UnsupportedOperationException` on an unexpected call. The flag-off test
    asserts the stored-status fake ran exactly once, and the flag-on test asserts zero calls.
- **Evidence re-run (Leader, inline, non-author):** **VERIFIED**. The clean compile exited 0. The two test classes
  ran 9 + 10 tests with 0 failures and 0 errors (surefire reports). `checkstyle.sh --baseline` over the same 4 files
  gave HEAD=9, tree=9, delta=0.
- **Reviewer verdicts:** R-A **PASS**, R-B **PASS**.
  - R-A: all five scope items, the nine tests and the Disqualifier are met. The source-text check of the marlo-data
    constant fails closed: a missing path gives `NoSuchFileException`, so it cannot pass wrongly.
  - R-B: the migration is safe and ordered after `V2_6_0_20261214_1534`. It seeds nothing and writes no data. The
    resolver fails safe to `false` in every error case. The resolver's manager read is not `@Transactional`, so T03
    can call it from `validate()`.
- **runtime events:** none.
- **spawns:** Implementer 22 calls, 118,492 tokens, ended complete; Reviewer R-A 21 calls, 74,216 tokens, ended
  complete; Reviewer R-B 21 calls, 71,760 tokens, ended complete.

**Not Done / Assumptions (verbatim from the Implementer; assumptions only, no owed item, so no continuation):**
- "The two `APConstants` classes share one fully qualified name, so only one is on the test classpath. The test
  checks the marlo-web constant at runtime and reads both source files as text (relative path `../marlo-data/...`,
  assuming surefire runs from `marlo-web`). Both literals were falsified as shown above."
- "The test's `getCrpID()` path relies on the session holding a `GlobalUnit` with id 45. This only sets the unit id
  the fake receives and does not assume a database row."

**ADVISORY (recorded, not actioned):**
- R-A readability: `getProjectSectionStatus` computes `ProjectSectionStatusEnum.value(section.toUpperCase())` three
  times; a local variable would read better.
- R-A readability: comment why the constants loop also covers marlo-web.
- R-A / R-B reliability: the source-text check depends on the working directory being `marlo-web`. From an IDE run
  at the repo root it errors with `NoSuchFileException`; it fails safe.
- R-A / R-B resilience: the resolver's catch logs at `debug`, so a lasting lookup failure is invisible at default log
  levels (the behaviour stays safe: the section is shown). `warn` was suggested.
- R-B resilience: NF-002 "next request" stays unclaimed until P-4 is checked in T04's manual pass.
- R-B risk: the insert assumes global unit types 1, 3 and 4 exist (FK). On a database missing one of them it fails
  with error 1452 and rolls back cleanly. This is the same accepted shape as `V2_6_0_20261130_1534`.

**Decisions made:**
- Checkstyle coverage: R-A asked whether the run covered all changed files. The Leader's re-run passed all 4 files
  explicitly; delta 0.
- Design P-13 is now verified (above). No spec text changes: the design already keeps the guard either way.

**Budget (running totals after T01):**

| Measure | Budget | After T01 | Note |
|---|---|---|---|
| Tasks | 4 | 1 | |
| Production LOC | ~60 | 53 | migration 19 vs ~15, BaseAction 30 vs ~20. T02–T04 were budgeted ~31; at this rate the spec may exceed ~60 — **watch at T02** |
| Test LOC | ~300–380 | 202 | |
| Review rounds | 6 | 2 (two parallel verdicts) | |

**Final verification:** PASS.

### CHG-LOCSPEC-001-T02 — Validation entry points: Check for missing fields and Open for Project Leaders

| Field | Value |
|---|---|
| Final status | **PASS** (attempt 1) |
| Date | 2026-12-16 |
| Requirements covered | LOCSPEC-FN-003, FN-004, NF-001; AC-3 (including its BUT), AC-4 (including its BUT) |
| Implementer attempts | 1 |
| Skills / effort | `marlo-verify`, `error-handling-patterns` (as listed) · medium |
| Review mode | Lens checklist (single Reviewer) |

**Attempt 1**

- **Files changed:**
  - `marlo-web/.../action/json/project/ValidateProjectSectionAction.java`: +8, early return as the first statement of `execute()`
  - `marlo-web/.../action/json/project/ProjectLeaderEditAction.java`: switch moved into package-private `validateSection(ProjectSectionStatusEnum)`; `LOCATIONS` guarded; numstat +39/−30, about 12 net
  - `marlo-web/src/test/java/.../action/json/project/ValidateProjectSectionActionLocationsHiddenTest.java` (new, 118 lines, 3 tests)
  - `marlo-web/src/test/java/.../action/json/project/ProjectLeaderEditActionLocationsHiddenTest.java` (new, 149 lines, 3 tests)
  - Both production files are CRLF, and CRLF was kept.
- **Implementer verification:**
  - Clean compile: exit 0.
  - Tests with `-am` (`ValidateProjectSectionAction*Test`, the leader test, `ProjectSectionValidatorLoadersTest`): exit 0, 33 run, 0 failures.
  - Checkstyle `--baseline` on the 4 files: HEAD=1, tree=1, delta 0. The pre-existing MethodLength of `execute()` went from 473 to 481 lines.
  - Java hygiene: ok on all 4 files.
- **Falsifier reds (observed in T02, quoted from the Implementer).** Each mutation was applied to the production code,
  run, and restored; the restore was checked with `cmp`.
  1. Early return deleted: `aHiddenLocationsSectionIsCompleteWithoutValidatingOrReadingTheStatus` red,
     `ComparisonFailure: expected:<[]> but was:<[empty]>`.
  2. Early return ignores `sectionName`: `aHiddenLocationsFlagDoesNotAffectAnotherSection` red,
     `AssertionError: expected:<1> but was:<0>`.
  3. `LOCATIONS` condition dropped:
     - `aHiddenLocationsSectionIsNotValidated` red (bare `AssertionError`);
     - `everyOtherSectionIsValidatedAsWhenLocationsIsShown` red,
       `expected:<[validateProjectDescription, validateProjectParnters, validateProjectOutcomes, validateProjectDeliverables, validateProjectActivities]> but was:<[...`.
  4. Condition inverted: the two tests in 3 plus `aShownLocationsSectionIsValidatedOnce`, red with
     `expected:<1> but was:<0>`.
- **Consumers:** `ValidateProjectSectionActionStoredSectionsTest` (4), `...TextTest` (3), `...InnovationsTest` (4),
  `...DeliverablesTest` (9), `ProjectSectionValidatorLoadersTest` (7): all green.
- **Evidence re-run (Leader, inline, non-author):** **VERIFIED**. Clean compile exit 0. The surefire reports for the 7
  selected classes show 3 + 3 + 4 + 3 + 4 + 9 + 7 = 33 tests, 0 failures, 0 errors. Checkstyle `--baseline` on the 4
  files gave HEAD=1, tree=1, delta=0. `file` reports both production files as CRLF.
- **Reviewer verdict:** **PASS**.
  - The early return comes before the not-in-phase block.
  - The response shape matches `projectSubmit.js:264,275`.
  - Comparing the moved switch line by line against HEAD, only the indentation, the method boundary and the
    `LOCATIONS` guard changed.
  - The leader test loops over `ProjectSectionStatusEnum.values()`, so the Disqualifier is met.
  - The `loadProvider` override is harmless to what the tests assert.
- **runtime events:** none.
- **spawns:** Implementer 21 calls, 130,500 tokens, ended complete; Reviewer 15 calls, 61,231 tokens, ended complete.

**Not Done / Assumptions (verbatim summary from the Implementer; assumptions only, no owed item):**
- "`ProjectSectionValidator` has no seam to record calls with only null collaborators, so each test uses a
  `RecordingValidator` subclass. Its `super(...)` call passes 47 nulls, matching the single `@Inject` constructor, and
  it overrides the validate methods. If that constructor changes, both tests need the null count updated."
- "The Validate action test overrides the public `loadProvider` as a no-op. The real one casts the text provider to
  `MarloLocalizedTextProvider`, which would throw with the null provider."
- "In the leader test, `getCurrentCrp()` returns null without a session, so PARTNERS runs with a null crp. It does
  not affect what the tests assert."

**ADVISORY (recorded, not actioned):**
- Reliability: the guard compares `"locations".equals(sectionName)` case-sensitively, while `validSection` and the
  switch use `ProjectSectionStatusEnum.value()` (`equalsIgnoreCase`). A hand-crafted request with
  `sectionName=Locations` misses the guard and writes a `locations` status. The UI always sends lowercase, so the spec
  wording is met. The owner was told at the gate. It is not minted as a task (*Advisory Never Becomes A Task*).
- Readability/risk: the 47-null constructor pattern is repeated in 2 test files; a shared helper would help if a
  third copy appears.
- Reliability: no test fails if the `validateSection(...)` call is removed from the loop in `execute()` (not
  required by the spec).
- Readability: `ValidateProjectSectionAction.execute()` MethodLength debt grew from 473 to 481 lines (delta 0).

**Budget (running totals after T02): TRIPWIRE FIRED.**

| Measure | Budget | After T02 | Status |
|---|---|---|---|
| Tasks | 4 | 2 | ok |
| Production LOC | ~60 | ~73 (53 + ~20) | **over by ~13 (+22 %)** |
| Test LOC | ~300–380 | 469 (202 + 267) | **over by ~89 against the upper bound** |
| Review rounds | 6 | 3 | ok |

- **Cause:**
  - Production: the T01 migration header comment and the resolver's javadoc and catch block (+10 against the
    estimate); T02 was on its own estimate.
  - Tests: the no-Mockito harness (Proxy fakes, reflection, two 47-null stub constructors) costs ~45 LOC per gate case,
    not ~25–30. This is the KZ-…partner-request-routing-specificity-1 class again.
- **Projection:**
  - T03: ~10 production and ~120 test.
  - T04: ~1 production and ~100 test.
  - Final: about 85 production and 690 test.
- **Action:** stopped and escalated to the owner before T03, as the tripwire requires. Not auto-approved.
- **Owner decision (2026-12-16):** option 1 — accept the overrun and continue with T03 under the amended budget
  (~85 production LOC, ~690 test LOC; tasks and review rounds unchanged). No scope change. Recorded in `design.md` §13.
  Options declined: narrower tests in T03/T04 (T03 is the security surface; T04 carries the mandatory FreeMarker
  render gate) and pausing.

**Final verification:** PASS.

### CHG-LOCSPEC-001-T03 — Direct access to the Locations section

- **Final status:** PASS
- **Date:** 2026-12-16
- **Requirements covered:** LOCSPEC-SEC-001, LOCSPEC-NF-001; AC-6 (including its AND IT MUST)
- **Implementer attempts:** 1 (sonnet, effort medium; skills `marlo-verify`, `error-handling-patterns`)
- **Files changed:**
  - `marlo-web/src/main/java/org/cgiar/ccafs/marlo/action/projects/ProjectLocationAction.java` (+16, −0): new
    `execute()` override returning `NOT_AUTHORIZED` when the resolver is `true`, else `super.execute()`; early return
    as the first statement of `validate()` when the resolver is `true`. File is LF (0 CR); targeted edit.
  - `marlo-web/src/test/java/org/cgiar/ccafs/marlo/action/projects/ProjectLocationActionHiddenSectionTest.java` (new,
    111 lines, 4 tests).
- **Implementer verification:** clean compile exit 0; `ProjectLocationActionHiddenSectionTest` +
  `ProjectLocationsPreservedInputsTest` 8 run, 0 failures; Checkstyle HEAD=1 tree=1 delta 0 (pre-existing
  `MethodLength` at `ProjectLocationAction.java:538`); hygiene check ok.
- **Red run (greenfield, observed in T03), each mutation applied to the post-change code and restored (`cmp`):**
  - M1, `validate()` guard deleted → `aHiddenSectionIsNotValidatedOnSave`:
    `java.lang.AssertionError: expected:<0> but was:<1>`; the other three green.
  - M2, `execute()` override deleted → `aHiddenSectionRefusesWithoutFlags`:
    `org.junit.ComparisonFailure: expected:<[403]> but was:<[input]>`; `aHiddenSectionIsNotValidatedOnSave` errored
    `java.lang.NullPointerException: Cannot invoke "org.cgiar.ccafs.marlo.security.BaseSecurityContext.hasPermission(String)" because "this.securityContext" is null`
    (`save()` dispatched with null collaborators — caused by the mutation, so it counts under the Disqualifier).
  - M3, both resolver checks inverted → all four red: `expected:<0> but was:<1>`, `expected:<[input]> but was:<[403]>`,
    `expected:<1> but was:<0>`, `expected:<[403]> but was:<[input]>`.
- **Not Done / Assumptions (verbatim, assumptions only — no owed item, no continuation):**
  - The task's test for "flag on + save = true" also asserts `validate()` leaves the stub unrecorded and `execute()`
    returns "403". I put both in one test, `aHiddenSectionIsNotValidatedOnSave`.
  - In the flag-off save test I set the CSV specificity to "true" in the session. This makes `validate()` read
    `getProjecInfoPhase(...).getActivitiesCSVFile()`, so the NF-001 path with null `activitiesCSV` actually runs.
- **Evidence re-run (Leader-inline, non-author): VERIFIED.** Clean compile (wiped target dirs) exit 0; 23 tests
  across 5 classes (`ProjectLocationActionHiddenSectionTest` 4, `ProjectLocationsPreservedInputsTest` 4,
  `BaseActionProjectLocationsSectionHiddenTest` 9, `ValidateProjectSectionActionLocationsHiddenTest` 3,
  `ProjectLeaderEditActionLocationsHiddenTest` 3), 0 failures; Checkstyle HEAD=1 tree=1 delta 0.
- **Reviewer verdict:** **PASS** (opus, lens checklist). Checked at source: `NOT_AUTHORIZED = "403"`
  (`BaseAction.java:181`); `{crp}/locations` (`struts-projects.xml:629`) is in package `projects` extending
  `marlo-default`, whose global `403` result is at `struts.xml:602`; `BaseAction.execute()` (`:2016-2032`) dispatches
  save/delete/cancel/next/add/submit, so the override blocks all six; no prior `execute()` override; flag-off path
  unchanged; the resolver read (`CustomParameterManagerImpl.java:78`) is not `@Transactional`.
- **ADVISORY (not gating):**
  - Reliability: on a shown section the resolver reads the parameter twice per request (`validate()` and
    `execute()`); correct, could be cached per instance if more gates appear.
  - Risk: with the flag on, `cancel`/`next`/`submit` also return 403, as LOCSPEC-SEC-001 requires. T04's manual
    check should confirm an old bookmark lands on the standard 403 page.
  - Risk: `prepare()` still runs before the guards; nothing persists because `save()` never runs and the hidden
    path of `validate()` calls nothing `@Transactional`. Keep it that way if that early return grows.
- **runtime events:** none.
- **spawns:** Implementer 12 calls, 104,878 tokens, ended complete; Reviewer 10 calls, 57,160 tokens, ended complete.
- **Decisions made:** none beyond the budget amendment recorded in the T02 entry and `design.md` §13.

**Budget (running totals after T03):**

| Measure | Budget (amended) | After T03 | Status |
|---|---|---|---|
| Tasks | 4 | 3 | ok |
| Production LOC | ~85 | ~89 (73 + 16) | **over by ~4 (+5 %)** — 10 code lines, as projected; the rest is javadoc and `@akili-spec` tags |
| Test LOC | ~690 | 580 (469 + 111) | ok |
| Review rounds | 6 | 4 | ok |

- T04 projection: ~1 production line (FTL) and ~100 test lines → final ~90 production, ~680 test.
- Reported to the owner at the T03 gate; not auto-approved.

**Final verification:** PASS.

### CHG-LOCSPEC-001-T04 — Menu, docs and manual acceptance

- **Status:** **PASS** (automated part PASS; manual table below, AC-2 submit half handed off).
- **Date:** 2026-12-16
- **Requirements covered (automated):** LOCSPEC-FN-002, NF-001; AC-1 (menu half), AC-2 (menu half).
  Pending manual: AC-2 (submit half), AC-6, AC-7, AC-8 (toggle half), AC-9 (manual half) / P-4.
- **Implementer attempts:** 1 (sonnet, effort low; skills `marlo-verify`, `cognitive-doc-design`)
- **Files changed:**
  - `marlo-web/src/main/webapp/WEB-INF/crp/views/projects/menu-projects.ftl` (+1/−1): Locations item gains
    `'show': !((action.projectLocationsSectionHidden)!false)`. 0 CR before and after.
  - `marlo-web/src/test/java/org/cgiar/ccafs/marlo/ftl/MenuProjectsLocationsRenderTest.java` (new, 260 lines, 2 tests).
  - `docs/specs/domain/projects/agent-context.md` (+5): single-gate note; Activities menu-only gap as a follow-up.
  - `docs/specs/domain/projects/requirements.md` (+2/−1): FN-002 qualifier.
- **P-16 settled:** the real `menu-projects.ftl` renders under a FreeMarker `Configuration` (square-bracket syntax)
  with a fake bean action and project and stubbed includes (`urlGlobalParams.ftl`, `discardChangesPopup.ftl`). No
  parse-only fallback. Template errors are collected and must be empty, so the render test is also the FreeMarker
  parse gate.
- **Implementer verification:** clean compile exit 0; `MenuProjectsLocationsRenderTest` +
  `ProjectStudiesProjectIdRenderTest` 4 run, 0 failures; Checkstyle new file HEAD=0 tree=0; hygiene ok.
- **Red run (greenfield, observed in T04), each mutation restored (`cmp`):**
  - `show` expression removed → `flagOnHidesTheLocationsItemAndItsCheck`:
    `java.lang.AssertionError: the Locations item must be gone` (Failures: 1 of 2).
  - `'show': false` hard-coded → `flagOffKeepsTheLocationsItemAndItsCheck`:
    `java.lang.AssertionError: the Locations item must be there` (Failures: 1 of 2).
- **Disqualifier:** met — the flag-on test asserts `menu-description` and `menu-partners` present, `id="menu-locations"`
  absent, and the `#sectionsForChecking` text without `locations` but with `description` and `partners`, on one output.
- **Closure sweep (KZ-…auth-flow-1):** `grep -niE "locations"` → `agent-context.md` 1 hit (table row, kept, note
  added); domain `requirements.md` 2 hits (line 16 kept, FN-002 amended); domain `design.md` + `tasks.md` 4 hits
  (routing and data, still true, kept); `grep -rniE "locations" reports/ai-context/` → 0 hits.
- **Implementer assumption (verbatim):** the fake `action` stubs only what the template reads (specificity keys,
  status, draft, submit permissions and similar). The `s.fielderror`, `s.property` and similar tags are no-ops, so the
  test does not exercise the macros in `forms.ftl`.
- **Evidence re-run (Leader-inline, non-author): VERIFIED.** Clean compile exit 0; the same 4 tests 0 failures;
  Checkstyle delta 0; FTL 0 CR.
- **Reviewer verdict:** **PASS** (opus, checklist; spawned under override (b), DOM hook `menu-locations`). Confirmed
  at source that `[#if (item.show)!true]` (`menu-projects.ftl:129`) wraps the `<li id="menu-…">` (`:135`), the
  `sectionsForChecking` append (`:144-147`) and the `trackedTotal` count (`:130-134`), so a hidden item leaves the menu,
  the completeness list and the "X of Y" count. The Activities follow-up claim is backed by `proposal.md` C11 and
  line 98, the spec's `requirements.md:82` and `design.md` P-17 and its risk table.
- **ADVISORY:** none.
- **runtime events:** none.
- **spawns:** Implementer 17 calls, 108,667 tokens, ended complete; Reviewer 5 calls, 53,119 tokens, ended complete.

**Budget (running totals after T04 automated part): TRIPWIRE FIRED.**

| Measure | Budget (amended) | After T04 | Status |
|---|---|---|---|
| Tasks | 4 | 4 (T04 manual pending) | ok |
| Production LOC | ~85 | ~90 (89 + 1) | over by ~5 |
| Test LOC | ~690 | 840 (580 + 260) | **over by ~150 (+22 %)** |
| Review rounds | 6 | 5 | ok |

- **Cause:** the menu render test needed a fake action exposing every property `menu-projects.ftl` reads, plus stub
  includes and an error collector: 260 lines against the ~100 projected from `ProjectStudiesProjectIdRenderTest`
  (183 lines for a smaller template).
- **No more code is planned:** the rest of T04 is the manual acceptance table. Escalated to the owner; not
  auto-approved.
- **Owner decision (2026-12-16):** accept the test overrun (final ~90 production, ~840 test; no scope change), commit
  the automated part, and have the Leader run the manual acceptance table on the local instance. Recorded in
  `design.md` §13.

#### T04 manual acceptance (Leader, local instance, 2026-12-16)

Run after every worker had reported, with no agent active: `./scripts/run-marlo-java17.sh` (Maven + Cargo, schema
`partroute_local`), signed in as the local superadmin, browser driven with Playwright, database read with the
pre-flight queries. Project 102077 (AICCRA, phase 431 AR 2026); switch check on project 102093 (AICCRA_III, phase 446).
Routes carry the `/projects` namespace (`/marlo-web/projects/AICCRA/…`).

| Row | Flag | Observed | Result |
|---|---|---|---|
| Migration (AC-8 migration half, DA-002) | — | Flyway created `parameters` 454/455/456 (types 1/3/4, category 2, format 1, default `false`); 0 `custom_parameters` rows | PASS |
| NF-001 baseline | off | Menu has `menu-locations`; `sectionsForChecking` lists 8 sections incl. `locations`; "8 of 8 sections" | PASS |
| AC-8 (toggle half) | off → on | Superadmin → PTF Parameters lists the specificity at `false` for AICCRA and AICCRA_III; saving Yes for AICCRA created row 2894 (`true`). The screen saves every unit at once, so it also created row 2895 for AICCRA_III with the default `false`; per-unit count went 106 → 107, no other parameter touched | PASS |
| AC-9 / P-4 (immediacy) | on | The next request, same session, no new login: no `menu-locations`, `sectionsForChecking` without `locations`, "7 of 7 sections". **P-4 settled: no stale query cache.** | PASS |
| AC-2 (menu, completeness) | on | Locations gone from menu and completeness, count drops one section (8 → 7) | PASS |
| AC-2 (submit half) | on | Not exercisable on this data: project 102077 already has a Reporting 2026 submission (`submissions` id 4991), and AICCRA's Submit is a superadmin-only override that shows regardless of completeness (`menu-projects.ftl` status card) | **Handed off (owner, 2026-12-16)** — needs an unsubmitted, otherwise-complete project and a non-superadmin user |
| AC-6 | on | `GET …/locations.do?projectID=102077` → "Permission denied!" page; `POST` with `save=true` → "Permission denied!", nothing saved. (The global `403` result renders the page with HTTP 200.) | PASS |
| AC-7 | on, then off | Checksums after the flag-on GET/POST and after switching back off: `project_locations` 270 `e4b2913dccd01c843692551a2900fa7b`, `project_location_element_types` 1 `9dffeb1336d46b81783c13eaa55ecd95`, `section_statuses` (locations) 16 `81274e1f6803980dc7a6b44188d5f246` — identical to the pre-flight baseline | PASS |
| AC-9 / NF-003 (unit switch) | AICCRA on, AICCRA_III false | AICCRA_III project 102093 shows Locations ("4 of 9 sections"); switching back to AICCRA hides it again — no carry-over either way | PASS |
| Flag back off | off | Next request shows `menu-locations`, "8 of 8 sections", and `locations.do` renders "Project Locations" | PASS |

- **Exception emails:** `grep -c "was sent after"` on the run log → 0.
- **Issue encountered (Leader test error, restored):** the second Parameters save addressed the radio by its
  positional index (`crps[0].parameters[106]`). After the first save the new row moved to index 26, so index 106 had
  become `local_pdf_report_engine_active` (row 2751) and the save switched it from `true` to `false` in the local
  database. Detected by the post-save check (the flag stayed `true`), the prior `true` value was confirmed from the
  pre-save read of that radio, and a key-addressed save restored it: row 2751 `true`, rows 2894/2895 `false`. Local
  database only; nothing else changed (per-unit counts 107/107, checksums identical).
- **Observation (advisory, out of scope):** the PTF Parameters screen binds values by list position and saves every
  unit in one post. Its indexes shift after a parameter gains its first row, which is the trap above. Pre-existing
  behaviour of `CrpParametersAction`; recorded, not a task.
- **Owner decision (2026-12-16):** the owner delegated the manual table to the Leader.

**T04 final status:** PASS — automated part PASS (Reviewer), manual table PASS with AC-2's submit half handed off
(owner, 2026-12-16), per the Done criteria.

### Validation remediation R1 — case-insensitive Locations guard in "Check for missing fields"

- **Final status:** PASS
- **Date:** 2026-12-16
- **Origin:** `validation-report.md` R1 (FN-003 / AC-3 edge case), fix approved by the owner. Not a new task: it
  completes T02's guard against the requirement it already owned.
- **Requirements covered:** LOCSPEC-FN-003, AC-3 ("MUST NOT write a `locations` section status").
- **Implementer attempts:** 1 (sonnet, effort low; skill `marlo-verify`)
- **Files changed:**
  - `ValidateProjectSectionAction.java` (+2/−1): the guard now reads
    `ProjectSectionStatusEnum.value(sectionName) == ProjectSectionStatusEnum.LOCATIONS`, the same case-insensitive
    lookup as `validSection` (`ProjectSectionStatusEnum.java:35-43`, `equalsIgnoreCase`). CRLF kept (808/808).
  - `ValidateProjectSectionActionLocationsHiddenTest.java` (+10): `aHiddenLocationsSectionIsMatchedRegardlessOfTheSectionNameCase`.
- **Red run:** guard reverted to `.equals` → `aHiddenLocationsSectionIsMatchedRegardlessOfTheSectionNameCase`:
  `org.junit.ComparisonFailure: expected:<[]> but was:<[empty]>` (the validator path ran); the other 4 tests green.
- **Evidence re-run (Leader-inline): VERIFIED.** Clean compile exit 0; 33 spec and consumer tests, 0 failures;
  Checkstyle HEAD=1 tree=1 delta 0.
- **Reviewer verdict:** **PASS** (opus, checklist). Null-safe (`existProject && validSection` short-circuit first, and
  `value()` returns null for unknown names); flag-off path unchanged; downstream switch unchanged.
- **runtime events:** none.
- **spawns:** Implementer 11 calls, 85,805 tokens, ended complete; Reviewer 4 calls, 43,603 tokens, ended complete.
- **Budget:** +2 production, +10 test lines; final ~92 production, ~1,118 test (owner-accepted actuals plus this fix).


### Validation follow-up R2 — AC-2 submit half proved at the menu decision

- **Final status:** PASS
- **Date:** 2026-12-16
- **Origin:** owner question "can a fully filled cluster be submitted?" (`validation-report.md` R2, AC-2 submit half).
- **Path read (no production change):** the non-superadmin Submit link shows when
  `canSubmit && !submission && completed` (`menu-projects.ftl` status card); `completed` counts only the items in
  `sectionsForChecking`, which the hidden Locations item leaves (T04). `projectSubmit.js` validates the same list and
  reveals `#submitProject-<id>` when every listed section passes. `ProjectSubmissionAction.execute()` checks only
  `!upkeepPhase && hasPermission("submitProject")` and existing submissions — no completeness or Locations check.
  `ProjectLeaderEditAction` is the only server-side code that iterates every section, and it skips hidden Locations (T02).
- **Files changed:** `MenuProjectsLocationsRenderTest.java` (+57/−1): `CompleteExceptLocationsAction` (every section
  complete except Locations, submit permission, not superadmin); tests
  `flagOnLetsACompleteClusterBeSubmittedWithoutLocations` and `flagOffKeepsTheSubmitLinkHiddenWhileLocationsIsIncomplete`;
  the harness now sets `number_format=0.####` as `src/main/resources/freemarker.properties` does (without it the id
  rendered as `102,079`).
- **Red run:** Locations item's `'show'` forced to `true` in `menu-projects.ftl` (restored after) →
  `java.lang.AssertionError: the submit link must be shown: <a id="submitProject-102079" class="projectSubmitButton clusterMenu-status__submit" style="display:none" href="/url"`
  (and `the Locations item must be gone`).
- **Verification (Leader-inline):** `MenuProjectsLocationsRenderTest` with `-am`: 4 run, 0 failures. Checkstyle
  `--baseline`: HEAD=0 tree=0 delta 0.
- **Authorship note:** test-only change written by the Leader; no Reviewer spawned.
- **Remaining:** an optional live click-through by a non-superadmin on an unsubmitted, otherwise-complete project.
- **Budget:** +56 test lines; final ~92 production, ~1,174 test.
