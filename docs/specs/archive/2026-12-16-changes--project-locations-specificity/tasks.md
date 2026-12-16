# Projects Locations section per Global Unit — Tasks

**Spec ID:** CHG-LOCSPEC-001
**Status:** Ready (approved by the owner, 2026-12-16)
**Owner:** Kenji Tanaka (IBD)
**Last Updated:** 2026-12-16
**Implements design:** docs/specs/changes/project-locations-specificity/design.md
**Branching:** `feature/project-locations-specificity`, cut from `origin/staging` `a07604d367` with `--no-track` (no ticket).
**Target merge:** staging (then promoted to main per release process).

## 1. Execution Context

| Item | Value |
|---|---|
| Java / build | Java 17, Maven offline; gates from `marlo-verify` (clean compile, Checkstyle delta, tests with `-am`, FreeMarker parse) |
| Local run (T04 manual check only) | `scripts/run-marlo-java17.sh`, **never while an Implementer or Tester is active** (CLAUDE.md Concurrency) |
| DB for migration checks | Throwaway copy of a local schema (`marlo-migration`); never the configured dev schema |
| Test style | JUnit 4, no Mockito (design P-15). Managers are faked with `java.lang.reflect.Proxy`, private `BaseAction` fields are injected by reflection, and classes are stubbed by subclassing. Precedents: `BaseActionGlobalUnitRulesTest`, `ProjectSectionValidatorLoadersTest`, `ProjectStudiesProjectIdRenderTest` |

## 2. Pre-flight Checklist

- [x] `proposal.md` approved (2026-12-16); `requirements.md` and `design.md` presented and continued by the owner (2026-12-16).
- [x] Branch `feature/project-locations-specificity` exists and is up to date with `origin/staging` `a07604d367`.
- [x] **Baseline for AC-7, taken before T01 starts (owner: the Leader, read-only).** On the local copy used for the
  T04 check, pick one AICCRA project with stored locations. Record the row count and an ordered checksum of its
  `project_locations`, `project_location_element_types` and `locations` `section_statuses` rows. Record them in
  `execution.md`. This blocks T04's AC-7 row.

## 3. Task List

### CHG-LOCSPEC-001-T01 — Specificity foundation: migration, constants, resolver, section status

- **Status:** [x] PASS 2026-12-16 (execution.md)
- **Depends on:** none
- **Module:** marlo-web, marlo-data
- **Requirements:** LOCSPEC-FN-001, FN-005, DA-002, NF-001, NF-003 (resolver half), AC-1 (resolver half), AC-5, AC-8 (migration half), AC-9 (resolver half)
- **Design:** §4 Migration, §9, DD-1, DD-2, G2; premises P-1, P-2, P-3, P-9, P-13, P-14
- **Files touched:**
  - `marlo-web/src/main/resources/database/migrations/V2_6_0_<date +%Y%m%d_%H%M>__CreateProjectLocationsSectionHiddenSpecificity.sql` (new)
  - `marlo-data/.../config/APConstants.java`, `marlo-web/.../config/APConstants.java`: `PROJECT_LOCATIONS_SECTION_HIDDEN`
  - `marlo-web/.../action/BaseAction.java`: `isProjectLocationsSectionHidden()`, plus an early `LOCATIONS` branch in `getProjectSectionStatus`
  - `marlo-web/src/test/java/.../action/BaseActionProjectLocationsSectionHiddenTest.java` (new, GPL header)
- **Scope:**
  1. **First step (settles P-13):** run `SHOW INDEX FROM parameters` on the throwaway copy and record the result in
     `execution.md`. Keep the `NOT EXISTS` guard either way.
  2. Migration: guarded insert for types 1, 3 and 4 (`category 2`, `format 1`, default `false`, the English
     description from design §4); header comment in the style of `V2_6_0_20261130_1534`. No `custom_parameters`
     row. No hardcoded `global_unit_id`.
  3. Constants in both files, value byte-equal to the key.
  4. Resolver: reads the active row for `getCrpID()` through `CustomParameterManager`. A null unit id, a missing row
     or a value that is not `true` resolves to `false`. It never reads the session and never throws. Logging passes
     only bare variables.
  5. `getProjectSectionStatus`: for `LOCATIONS` with the resolver `true`, return `true` before any manager call.
     Every other path stays as it is.
  - Backend route: `none — project conventions`.
- **Tests:** in `BaseActionProjectLocationsSectionHiddenTest`, with `CustomParameterManager` and `SectionStatusManager`
  faked by `Proxy` and injected by reflection:
  - no unit id → `false`;
  - no row → `false` (AC-1);
  - row `"true"` → `true`;
  - row `"false"` → `false`;
  - row `"yes"` → `false`;
  - session holds the key with `"true"` but the unit's row is absent → `false` (AC-9, NF-003);
  - flag on, stored `locations` status with missing fields `"x"` → `getProjectSectionStatus("locations", id)` is
    `true`, and the `SectionStatusManager` fake records zero calls (AC-5);
  - flag off, same stored status → `false` (NF-001);
  - both `APConstants.PROJECT_LOCATIONS_SECTION_HIDDEN` equal `"project_locations_section_hidden"`.
- **Falsifier:** for each mutation, the named test must go red:
  - resolver returns `true` on a missing row → `noRow` test red;
  - resolver reads `getSessionValue(key)` instead of the row → the session test red;
  - delete the `LOCATIONS` early branch → the flag-on status test red (`expected true`);
  - change either constant's literal → the equality test red;
  - migration: drop the `NOT EXISTS` guard and run it twice on the throwaway copy → the parameter count for the key
    is 6, not 3.
- **Red run:** `predicted — greenfield artifact (observed in T01)`. T01 quotes each red verbatim in `execution.md`
  before closing.
- **Disqualifier:** a red caused by a fake missing a method (Proxy returning `null` for an unexpected call, NPE in
  setup) is not a red. The red must come from the asserted value. If the stored-status fake is never consulted on
  the flag-off path, the flag-off test proves nothing: assert that it was called once.
- **Consumers:** `BaseActionGlobalUnitRulesTest` (pins `getProjectSectionStatus` for `budgetByFlagship`; must stay
  green). Design P-10: the only production caller of `getProjectSectionStatus` is `menu-projects.ftl:123` (covered
  by T04).
- **Review:** `full` — migration plus a new read path that every later task depends on.
- **Skills:** `marlo-migration`, `marlo-verify`, `error-handling-patterns`.
- **Effort:** medium.
- **Done when:**
  - The migration ran twice on a throwaway copy: 3 rows for the key after both runs, 0 `custom_parameters` rows for it.
  - The new tests pass, and every falsifier above was executed with its red quoted.
  - Clean compile passes; the Checkstyle delta against HEAD adds no violation (the FileLength violation is pre-existing, P-14).
  - `BaseActionGlobalUnitRulesTest` is green.

### CHG-LOCSPEC-001-T02 — Validation entry points: Check for missing fields and Open for Project Leaders

- **Status:** [x] PASS 2026-12-16 (execution.md)
- **Depends on:** T01
- **Module:** marlo-web
- **Requirements:** LOCSPEC-FN-003, FN-004, NF-001; AC-3 (including its BUT), AC-4 (including its BUT)
- **Design:** G3, G4, DD-3, DD-5; premises P-6, P-7, P-9, P-10
- **Files touched:**
  - `marlo-web/.../action/json/project/ValidateProjectSectionAction.java`
  - `marlo-web/.../action/json/project/ProjectLeaderEditAction.java`
  - `marlo-web/src/test/java/.../action/json/project/ValidateProjectSectionActionLocationsHiddenTest.java` (new)
  - `marlo-web/src/test/java/.../action/json/project/ProjectLeaderEditActionLocationsHiddenTest.java` (new)
- **Scope:**
  1. `ValidateProjectSectionAction.execute()`: as its first statement, when `existProject && validSection`,
     `sectionName` is `locations`, and the resolver is `true`, set
     `section = {sectionName: "locations", missingFields: ""}` and return `SUCCESS`. Nothing else is touched.
  2. `ProjectLeaderEditAction`: move the per-section `switch` verbatim into a package-private method taking the
     section. The `LOCATIONS` case validates only when the resolver is `false`. Every other case stays
     byte-identical in behaviour.
  - Backend route: `none — project conventions`.
- **Tests:**
  - **Validate action.** Use a `ProjectSectionValidator` stub subclass that records which `validate*` methods ran,
    built as `ProjectSectionValidatorLoadersTest` builds it. `ProjectManager` and `SectionStatusManager` are Proxy
    fakes; the latter returns no stored row. The resolver is overridden in a subclass of the action.
    - flag on + `locations` → `missingFields` is `""`, the stub records nothing, and the status fake records no call;
    - flag off + `locations` → the stub records `validateProjectLocations` (NF-001);
    - flag on + `partners` → the stub records `validateProjectParnters` (AC-3 BUT).
  - **Leader action.** Same stub, driving the extracted method for every `ProjectSectionStatusEnum` value:
    - flag on → `validateProjectLocations` never recorded, while `validateProjectDescription`,
      `validateProjectActivities`, `validateProjectParnters`, `validateProjectDeliverables` and
      `validateProjectOutcomes` are recorded exactly as with the flag off (AC-4 and its BUT);
    - flag off → `validateProjectLocations` recorded once.
- **Falsifier:** for each mutation, the named test must go red:
  - delete the early return → the flag-on `locations` test red (`missingFields` is `"empty"` from the stored-row
    read-back, and the stub records `validateProjectLocations`);
  - make the early return ignore `sectionName` → the `partners` test red;
  - drop the condition on the `LOCATIONS` case → the leader flag-on test red;
  - invert it → the leader flag-off test red.
- **Red run:** `predicted — greenfield artifact (observed in T02)`, quoted verbatim in `execution.md`.
- **Disqualifier:** an NPE from a manager the fakes do not cover is a setup failure, not a red. Extend the fake and
  rerun. A leader test that drives fewer enum values than `ProjectSectionStatusEnum.values()` does not prove "every
  other case unchanged".
- **Consumers:** `ValidateProjectSectionActionStoredSectionsTest` (asserts that `locations` is a stored section;
  `STORED_SECTIONS` is unchanged, so it must stay green), `ValidateProjectSectionActionTextTest` (uses the 9-argument
  constructor; must stay green), `ValidateProjectSectionActionInnovationsTest`,
  `ValidateProjectSectionActionDeliverablesTest`, `ProjectSectionValidatorLoadersTest:234,243,274,282`
  (`validateProjectLocations` itself is unchanged). There is no existing `ProjectLeaderEditAction` test
  (`grep -rln "ProjectLeaderEditAction" marlo-web/src/test/java` → 0 hits).
- **Review:** `full` — validation pipeline (Hard rule 2 surface) and a verbatim code move.
- **Skills:** `marlo-verify`, `error-handling-patterns`.
- **Effort:** medium (bump on rework).
- **Done when:**
  - The new tests pass, with every falsifier executed and quoted.
  - The listed consumer tests are green.
  - Clean compile and Checkstyle delta pass.
  - The diff of the moved switch shows no change other than the method boundary and the `LOCATIONS` condition.

### CHG-LOCSPEC-001-T03 — Direct access to the Locations section

- **Status:** [x] PASS 2026-12-16 (execution.md)
- **Depends on:** T01
- **Module:** marlo-web
- **Requirements:** LOCSPEC-SEC-001, NF-001; AC-6 (including its AND IT MUST)
- **Design:** G5, DD-4, §7; premise P-8
- **Files touched:**
  - `marlo-web/.../action/projects/ProjectLocationAction.java`
  - `marlo-web/src/test/java/.../action/projects/ProjectLocationActionHiddenSectionTest.java` (new)
- **Scope:**
  1. `validate()`: return before anything when the resolver is `true`.
  2. Override `execute()`: return `NOT_AUTHORIZED` when the resolver is `true`; otherwise delegate to `super.execute()`.
  - The flag-off path stays byte-identical. Backend route: `none — project conventions`.
- **Tests:** the action is built with `null` collaborators except a `ProjectLocationValidator` stub subclass that
  records calls. The resolver is overridden in a subclass.
  - flag on + `save = true` → `validate()` leaves the stub unrecorded, and `execute()` returns `"403"`. This proves
    `save()` was not dispatched, because with `null` managers `save()` would throw;
  - flag on + no flags → `execute()` returns `"403"`;
  - flag off + `save = true`, with a `Project` whose phase info has `activitiesCSV = null` → `validate()` records
    one stub call (NF-001);
  - flag off + no flags → `execute()` returns `"input"`.
- **Falsifier:** for each mutation, the named test must go red:
  - delete the `validate()` guard → the flag-on save test red (stub recorded one call);
  - delete the `execute()` override → the flag-on tests red (`"input"` or an exception from `save()`, not `"403"`);
  - invert the resolver check → the flag-off tests red.
- **Red run:** `predicted — greenfield artifact (observed in T03)`, quoted verbatim in `execution.md`.
- **Disqualifier:** if `execute()` throws on the flag-on path, the red is an exception, not the `"403"` assertion.
  Record it as a red only when the mutation is the cause (guard removed), and never when a missing fake causes it.
- **Consumers:** `ProjectLocationsPreservedInputsTest` (mentions `ProjectLocationAction` in a comment only;
  `grep -n "ProjectLocationAction\|\.validate()\|\.execute()"` → line 47, comment; must stay green).
- **Review:** `full` — authorization gate on a save path.
- **Skills:** `marlo-verify`, `error-handling-patterns`.
- **Effort:** medium.
- **Done when:**
  - The new tests pass, with every falsifier executed and quoted.
  - Clean compile and Checkstyle delta pass.
  - The diff shows no change on the flag-off path.

### CHG-LOCSPEC-001-T04 — Menu, docs and manual acceptance

- **Status:** [x] PASS 2026-12-16 (execution.md; AC-2 submit half handed off, then proved by render tests in the R2 follow-up)
- **Depends on:** T01, T02, T03
- **Module:** marlo-web, docs
- **Requirements:** LOCSPEC-FN-002, NF-001, NF-002, NF-003, DA-001; AC-1 (menu half), AC-2, AC-7, AC-8 (toggle half), AC-9 (manual half)
- **Design:** G1, §10; premises P-4, P-5, P-16, P-17
- **Files touched:**
  - `marlo-web/src/main/webapp/WEB-INF/crp/views/projects/menu-projects.ftl` (Locations item `show`)
  - `marlo-web/src/test/java/.../ftl/MenuProjectsLocationsRenderTest.java` (new)
  - `docs/specs/domain/projects/agent-context.md`: Locations row note (the resolver is the single gate; Activities
    follow-up), per KZ-enhancement--homepage-schedule-1
  - `docs/specs/domain/projects/requirements.md`: FN-002 qualifier ("unless the unit hides Locations")
- **Scope:**
  1. **First step (settles P-16):** confirm that `menu-projects.ftl` renders under a FreeMarker `Configuration` with
     a fake `action`, following `ProjectStudiesProjectIdRenderTest`. If it cannot render, replace the render test
     with a parse-only test and move AC-2's assertions to the manual check, recording the fallback in
     `execution.md`.
  2. FTL: the Locations item's `show` reads `!((action.projectLocationsSectionHidden)!false)`.
  3. Docs as listed. Closure sweep: grep both docs and `reports/ai-context/` for "locations" and update every
     sentence the change falsifies (KZ-…auth-flow-1).
  - Design route: n/a, no visual design (only an existing item's visibility). Backend route: n/a.
- **Tests:** render the open-project menu (`isProjectEditLeader` true) with the fake action:
  - flag on → no `id="menu-locations"`, and the `#sectionsForChecking` text has no `locations`, while
    `description` and `partners` are present;
  - flag off → both are present (AC-1, NF-001).
  - Plus the FreeMarker parse gate for the changed template.
- **Falsifier:** for each mutation, the named test must go red:
  - revert the `show` change → the flag-on test red (`menu-locations` present);
  - hard-code `show: false` → the flag-off test red.
- **Red run:** `predicted — greenfield artifact (observed in T04)`, quoted verbatim in `execution.md`.
- **Disqualifier:** a render that fails on a missing fake method before reaching the menu items is a setup failure.
  An assertion on the absence of `menu-locations` in output that never rendered any `menu-` item proves nothing:
  assert that `menu-description` is present in the same output.
- **Consumers:** `ProjectStudiesProjectIdRenderTest` (stubs `menu-projects.ftl`, unaffected; must stay green).
- **Manual acceptance (HITL pause, owner; local instance, after every worker has reported):** each row is checked
  with the flag off and with it on.

  | Row | Check |
  |---|---|
  | AC-2 | Menu has no Locations; completeness `X of Y` drops one section; a project complete otherwise shows Submit |
  | AC-6 | `…/locations.do?projectID=…` shows the 403 page; a POST with `save=true` too |
  | AC-7 | Toggle off → on → off; recompute the pre-flight counts and checksums — identical |
  | AC-8 | Superadmin → Parameters lists the specificity at `false`; saving `true` creates the row |
  | AC-9 / P-4 | After saving `true`, the next request hides Locations with no new login; switching to a unit without a row shows Locations |

- **Review:** `checklist` — one-attribute FTL change plus docs, gated by render and parse tests.
- **Skills:** `marlo-verify`, `cognitive-doc-design` (docs).
- **Effort:** low.
- **Done when:**
  - Render (or fallback parse) test and the FreeMarker parse gate pass, with falsifiers quoted.
  - Docs are updated and the sweep is recorded.
  - Every manual row passes, or is recorded as "handed off (owner, date)" with the unrun rows listed.

## 4. Dependency Graph

```
T01 ──┬── T02 ──┐
      └── T03 ──┴── T04
```

T02 and T03 touch different files and can run in either order after T01.

## 5. Testing Plan

### Unit

- T01–T04 new tests (about 9 gate cases plus the render test), run with
  `mvn -q -o -pl marlo-web -am test -Dtest=<class>` and then the full `-am` suite once at the end.

### Integration

- Not applicable. There is no integration harness for Struts actions; the T04 manual pass covers the wiring.

### Regression (manual, QA team)

- T04 manual table, flag off first (NF-001).

### Non-functional

- Not applicable. The resolver adds one cached lookup per call (design DD-1 cost).

### Accessibility

- Not applicable. No markup change beyond an omitted list item.

## 6. Operational Steps

### Migration deploy

- Runs with the standard Flyway startup. DML only; safe to run on any database (no assumed ids).

### Specificity rollout

- None by default. A superadmin enables it per unit in Superadmin → Parameters.

### BI / AI coordination, backups, notifications

- Not applicable.

## 7. Rollback Plan

### Code

- Revert the branch merge. With no `custom_parameters` row set to `true`, the code is inert even before reverting.

### Data

- None needed. If wanted, delete the three `parameters` rows for the key and any `custom_parameters` rows that point at them.

### Specificity

- Set the unit's value to `false` in Superadmin → Parameters. It takes effect on the next request.

## 8. Definition of Done

- [x] T01–T04 Done, each with its falsifiers' reds quoted in `execution.md`.
- [x] Full `mvn -q -o -pl marlo-web -am test` green; clean compile; Checkstyle delta clean; FreeMarker parse clean.
- [x] Manual table passed (or handed off with the unrun rows listed): AC-2 submit half handed off (owner, 2026-12-16), later proved at the menu decision by render tests (R2 follow-up); the live click-through stays optional.
- [x] `agent-context.md` and the domain `requirements.md` updated.
- [ ] `Status` set to Done in the `[SPEC:]` commit after the merge.

## Coverage (scenario and clause level)

| Clause | Owner |
|---|---|
| AC-1 "Locations is in the menu and counts…" | T04 (render flag off) + T04 manual |
| AC-1 "BUT it must NOT be hidden because the row is missing" | T01 (`noRow` → `false`) |
| AC-2 "no Locations entry, not in sections-for-checking" | T04 render |
| AC-2 "AND … can be submitted" | T04 manual |
| AC-3 "no validation, no missing fields, no status written" | T02 (stub unrecorded, `""`, status fake uncalled) |
| AC-3 "BUT other sections unchanged" | T02 (`partners` test) |
| AC-4 "other sections validated" + "BUT Locations must NOT…" | T02 (leader tests over every enum value) |
| AC-5 | T01 |
| AC-6 "not-authorized" | T03 |
| AC-6 "AND IT MUST neither run the validator nor persist" | T03 (stub unrecorded; `"403"` with `save = true`) |
| AC-7 | T04 manual against the pre-flight baseline |
| AC-8 migration half / toggle half | T01 / T04 manual |
| AC-9 resolver ignores session / manual switch and immediacy | T01 / T04 manual |
| NF-001 | flag-off half of every task's tests + T04 manual flag off |
| DA-002 "adds only parameters rows" | T01 Done criteria (0 `custom_parameters` rows) |

**Estimated LOC:** about 60 production and 300–380 test (the menu render test is the largest). **Actuals (accepted
by the owner, `design.md` §13):** ~90 production and ~840 test through T04, plus 268 test lines from `/akili-test`
(`ProjectLocationsSpecificityGapTest`), ~1,108 test lines in total. PR strategy: **single
PR**. The change is one cohesive flag, and the production diff is small.
