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

| Measure | Budget (design §13) | Running total |
|---|---|---|
| Tasks | 4 | 1 (T01) |
| Production LOC | ~60 | 53 |
| Test LOC | ~300–380 | 202 |
| Review rounds | 6 | 2 |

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
