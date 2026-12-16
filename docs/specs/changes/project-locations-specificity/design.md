# Projects Locations section per Global Unit — Design

**Spec ID:** CHG-LOCSPEC-001
**Status:** Approved (owner, 2026-12-16)
**Owner:** Kenji Tanaka (IBD)
**Last Updated:** 2026-12-16
**Implements requirements:** LOCSPEC-FN-001..005, LOCSPEC-SEC-001, LOCSPEC-DA-001..002, LOCSPEC-NF-001..003
**Touches modules:** marlo-web, marlo-data (constant only)

| Field | Value |
|---|---|
| Depth | Lite |
| Verified at | `c3903983f1` (code identical to `staging` `a07604d367`; the only diff is `proposal.md`) |
| Stack skills | `marlo-verify`, `marlo-migration`, `error-handling-patterns` (project Skill Map); no packaged stack skill |
| Backend route | `none — project conventions` (`software-architect/references/backend-routing.md` not consulted: no new module, integration or data flow) |

## 1. Executive Summary

The design adds one resolver to `BaseAction`, `isProjectLocationsSectionHidden()`. The resolver reads the flag for the
current unit straight from `custom_parameters` on every call, not from the session. Five existing points consult it:

1. the project menu;
2. the Locations section status;
3. "Check for missing fields";
4. "Open for Project Leaders";
5. the Locations action itself.

Nothing else changes. The validators, the save chain and the stored data are untouched.

## 2. Architecture Overview

| # | Gate | Today (premise) | With the flag on |
|---|---|---|---|
| G1 | Menu, completeness and submit | Locations item always shown when open (P-5) | Item `show` false, so it leaves `sectionsForChecking` |
| G2 | Section status (green check) | Reads the stored `locations` row (P-9) | Returns complete before any lookup |
| G3 | "Check for missing fields" | Validates, stores, then reads the stored row back (P-6) | Returns early with `missingFields` empty; validator not called, nothing stored |
| G4 | "Open for Project Leaders" | Validates every section, Locations included (P-7) | Skips the Locations case; every other case unchanged |
| G5 | Direct URL (`{crp}/locations`) | Reachable for anyone passing `editProjectsStack` (P-8) | `validate()` skips the validator; `execute()` returns `NOT_AUTHORIZED` (the global `403` result: a "Permission denied!" page, served with HTTP 200) |

The resolver is the single source for G1–G5 (DD-1). G1 and G2 read it through `action` in FreeMarker or in
`BaseAction`. G3, G4 and G5 call it in their own action classes.

## 3. Module Footprint

### marlo-web

- `config/APConstants.java`: new constant `PROJECT_LOCATIONS_SECTION_HIDDEN`.
- `action/BaseAction.java`: the resolver, and one early branch in `getProjectSectionStatus` for `LOCATIONS`.
- `action/json/project/ValidateProjectSectionAction.java`: an early return at the top of `execute()`.
- `action/json/project/ProjectLeaderEditAction.java`: the per-section switch moves into a package-private method so it
  can be tested; the `LOCATIONS` case is conditioned on the resolver.
- `action/projects/ProjectLocationAction.java`: an `execute()` override and a guard at the top of `validate()`.
- `webapp/WEB-INF/crp/views/projects/menu-projects.ftl`: the Locations item's `show`.
- `resources/database/migrations/V2_6_0_<YYYYMMDD>_<HHMM>__CreateProjectLocationsSectionHiddenSpecificity.sql`.
- Tests under `src/test/java/.../action/` (see `tasks.md`).

### marlo-data

- `config/APConstants.java`: the same constant (Hard rule 4).

## 4. Data Model Changes

### Migration

- Guarded insert of one `parameters` row per global unit type 1, 3 and 4. The guard is on `key` and type, because the
  table has no unique index on `key` (P-13). Values: `category = 2`, `format = 1`, `default_value = 'false'`.
- Description (English): "Hides the Locations section of projects: it leaves the project menu, completeness and
  submission, is not validated, and its page is refused. Stored locations are kept."
- **No `custom_parameters` rows** (LOCSPEC-DA-002, owner decision). DD-1 makes rows unnecessary for correctness.
- DML only, idempotent, no assumed ids (`marlo-migration`). Rollback: delete the three `parameters` rows and any
  `custom_parameters` rows that point at them.

### Entity, index and backfill changes

- Not applicable.

## 5. API / Action Surface

| Surface | Change |
|---|---|
| `{crp}/locations` (Struts) | Same route and stack. Flag on → `403` global result (`struts.xml:602-604`) for GET and POST: the "Permission denied!" page, served with HTTP 200 (T04 manual check) |
| `validateProjectSection` (JSON) | Same contract. Flag on and `sectionName=locations` → `{sectionName: "locations", missingFields: ""}` |
| `projectLeaderEdit` (JSON) | Same contract. Flag on → no `locations` status written |
| Spring MVC `/api/*` | Not applicable |

## 6. Persistence & Phase Replication Plan

- No save or delete path changes. With the flag on, `ProjectLocationAction.save()` is unreachable. The
  `section_statuses` writer (`ProjectLocationValidator.java:76`) is not called by G3, G4 or G5.
- Stored `project_locations`, `project_location_element_types` and `section_statuses` rows are never read for a
  decision or written by this change (LOCSPEC-DA-001). Turning the flag off restores the section with its data.

## 7. Validation & Save Pipeline

- The `if (save)` → `ProjectLocationValidator` → manager chain (Hard rule 2) is kept verbatim for the flag-off path.
- Flag on: `validate()` returns before the validator. Running it would write a `locations` status through
  `saveMissingFields` (P-8), which LOCSPEC-SEC-001 forbids. `execute()` then returns `NOT_AUTHORIZED`, so `save()`
  never runs.
- Error handling: the resolver never throws. A missing unit id, a missing row or an unparsable value resolves to
  `false` (visible), the same fail-safe direction `isCrpClosed` uses (P-3). The log line passes only a bare variable,
  so the log call cannot throw (memory: null-safe log arguments).

## 8. Permissions & Edit Gates

- No new permission and no interceptor change. `editProjectsStack` stays. The 403 comes from the action, as in
  `ProjectActivitiesAction.java:854` and other project actions (P-8).

## 9. Specificity / Feature-Flag Strategy

| Item | Value |
|---|---|
| Key | `project_locations_section_hidden` (no `crp` prefix, owner request) |
| Polarity | Hide-on-true; absent or `false` = visible (P-1) |
| Constant | `PROJECT_LOCATIONS_SECTION_HIDDEN`, equal to the key, in both `APConstants.java` files |
| Read path | `BaseAction.isProjectLocationsSectionHidden()` reads the current unit's active `custom_parameters` row through `CustomParameterManager` (DD-1). FreeMarker reads it as `action.projectLocationsSectionHidden` |
| Toggle | Superadmin → Parameters (`marloParameters`) lists it with `false` and creates the row on save (P-11) |
| Takes effect | On the next request (LOCSPEC-NF-002, amended), subject to the query-cache premise P-4 |

## 10. Frontend / UX

- One FTL change: the Locations item of the "open" menu gets `show` = not hidden. The default operator falls back to
  visible if the call fails. No markup, string, CSS or JS change, so no cache-busting is needed.
- `projectSubmit.js` needs no change: it validates only what `#sectionsForChecking` lists (P-5).

## 11. Design Decisions

### DD-1 — Resolve the flag uncached per unit, not through `hasSpecificities` (deviation from docs/prd.md constraint 6)

- **Decision:** a dedicated `BaseAction` resolver reads the active `custom_parameters` row for `getCrpID()` on each call.
- **Why:** `hasSpecificities` reads the session (P-1). On a unit switch, the session replaces only the keys the new
  unit has rows for (P-2). With no seeded rows (LOCSPEC-DA-002), a user moving from a unit with the flag on to one
  without a row would keep `true`, and Locations would vanish in the wrong unit. Reading the row directly removes that
  failure, needs no seed, and makes a superadmin toggle effective on the next request.
- **Precedent:** `BaseAction.isCrpClosed()` (`:7288-7305`), `CognitoAuthSpecificity.isActiveFor`, and the OTP
  specificities, which docs/trd/trd.md:401 describes as "read uncached".
- **Rejected:** (a) `hasSpecificities` plus a migration seeding explicit `false` rows for every unit by type. It
  contradicts the owner's no-seed choice, and units created later would still lack a row. (b) A session-only read.
  It carries the stale-key defect above.
- **Cost:** one cached HQL lookup per call. The menu calls it once per render when the section is hidden and twice when
  it is shown (`show` and `getProjectSectionStatus`), and each JSON or Struts request at most twice. *Amended
  2026-12-16 at validation (R4): was "once per render".*
- **Deviation record:** written into `requirements.md` §9 Decision Log, as the constitution requires for a deviation.

### DD-2 — Hide-on-true key

- Already decided at the proposal (P-1). It is kept under DD-1: the resolver returns `false` when there is no row, so
  absent still means visible.

### DD-3 — G3 returns before the existing "project not in phase" early return

- The flag check comes first, guarded by `existProject && validSection && sectionName == locations`. That way no
  manager is touched, and the response carries `missingFields` empty, which the JS reads as complete. The stored-row
  read-back in the second switch (`:610-622`) would report `"empty"` (incomplete) for a project that never had a row
  (P-6), so falling through to it is wrong.

### DD-4 — G5 guards both `validate()` and `execute()`

- `validate()` runs before `execute()` in `defaultStack`, and on `save` it writes a section status (P-8). Guarding only
  `execute()` would still write. Guarding only `validate()` would still render the page. Both are needed for AC-6.

### DD-5 — Make the G4 switch testable by extraction

- The project has no Mockito (P-15), and `execute()` saves `ProjectInfo` before the loop. Moving the switch into a
  package-private method lets a test drive it with a stub validator, without touching persistence. The behaviour of
  every other case is copied verbatim.

### Reversion challenge (Step 2.3)

- Not triggered. No DD removes, disables or inverts delivered behaviour on the default path: every change is behind a
  flag that is off unless a superadmin sets it. DD-5 moves code without changing it, and its falsifier is the flag-off
  test of every case.

## 12. Premise Ledger

**Count:** 17 verified, 0 `UNVERIFIED`. *Synced 2026-12-16 at validation (R5): P-13 settled in T01, P-4 and P-16 in T04
(`execution.md`).*
**Blast-radius triggers:** `live-path` (the design names user actions: menu, Check, Open for Project Leaders, direct
URL), `shared-state` (the `locations` section status is read and written by several components), `consumer` (the
`getProjectSectionStatus`, `validateProjectLocations` and `ValidateProjectSectionAction` contracts).

| # | Claim | Class | Citation (as run) | Verified at | If false | Settled by |
|---|---|---|---|---|---|---|
| P-1 | `hasSpecificities` returns `false` when the key is not in the session | data-env | `BaseAction.java:6298-6306` | c3903983f1 | DD-2 polarity is wrong — High | — |
| P-2 | A unit switch removes and re-puts only the keys the new unit has active rows for; login puts only active rows | data-env | `ValidSessionCrpInterceptor.java:96-117`; `LoginAction.java:455-461` | c3903983f1 | DD-1 unnecessary; a session read would do — Low | — |
| P-3 | An uncached per-unit read through `CustomParameterManager` is an existing `BaseAction` pattern; the DAO returns only the active row | location | `BaseAction.java:7288-7305` (`isCrpClosed`); `CustomParameterMySQLDAO.java:84-96` (`cp.active = TRUE`) | c3903983f1 | DD-1 needs a new read path — Low | — |
| P-4 | The DAO query is `setCacheable(true)`; a superadmin save through Hibernate invalidates that query cache, so a toggle shows on the next request | data-env | `CustomParameterMySQLDAO.java:90` shows the cacheable query. Invalidation: T04 manual check — after saving `true` in Superadmin → Parameters, the next request in the same session hid Locations, and saving `false` showed it again (`execution.md` → T04 manual acceptance, row "AC-9 / P-4") | 716b7ffd50 | NF-002 "next request" weakens to "after cache expiry" — Low | — (settled at T04) |
| P-5 | The menu adds an item to `sectionsForChecking` only when it is shown and active; `projectSubmit.js` validates only that list; `completed` compares it to the green count | live-path | `menu-projects.ftl:128` (`item.show`) → `:143-146` → `:161-162`; `projectSubmit.js:8` → `:261` (`validateProjectSection.do`) | c3903983f1 | G1 must also change the JS — High | — |
| P-6 | Check path: `validateProjectSection` → `ValidateProjectSectionAction.execute` → switch `LOCATIONS` → `validateProjectLocations` → `ProjectLocationValidator.validate` → `saveMissingFields`; the second switch's default reads the stored row and reports `"empty"` when there is none | live-path | `struts-json.xml:590-591` → `ValidateProjectSectionAction.java:179`, `:192-193` → `ProjectSectionValidator.java:1871`, `:1903` → `ProjectLocationValidator.java:57`, `:76`; second switch `ValidateProjectSectionAction.java:610-622` | c3903983f1 | DD-3 placement is wrong — High | — |
| P-7 | Open path: `projectLeaderEdit` → `ProjectLeaderEditAction.execute` saves `ProjectInfo`, then loops every `ProjectSectionStatusEnum`, calling `validateProjectLocations` for `LOCATIONS` unconditionally | live-path | `struts-json.xml:408-409` → `ProjectLeaderEditAction.java:77`, `:87`, `:94-98` | c3903983f1 | G4 is in another place — High | — |
| P-8 | Direct path: `{crp}/locations` uses `editProjectsStack` (no section gate: `accessibleStage` only gates `/admin` and `/impactPathway`) → `defaultStack` runs `validate()` (save-only, writes a status) → `BaseAction.execute` → `save()`; `403` is a global result; project actions return `NOT_AUTHORIZED` from the action | live-path | `struts-projects.xml:629-631`; `struts.xml` `editProjectsStack`; `AccessibleStageInterceptor.java:60-75`; `ProjectLocationAction.java:1509-1521`; `BaseAction.java:2016-2031`; `struts.xml:602-604`; `ProjectActivitiesAction.java:854` | c3903983f1 | DD-4 is insufficient or misplaced — High | — |
| P-9 | Readers and writers of the `locations` section status: the writer `ProjectLocationValidator:76`; readers `BaseAction.getProjectSectionStatus` `LOCATIONS` (`:5280-5292`) and `ValidateProjectSectionAction` (stored set `:85-87`, read-back `:610-622`); `isCompletePreProject` does not count it; `ProjectSubmissionAction` never mentions locations | shared-state | `grep -rn "LOCATIONS\b\|\"locations\"" marlo-web/src/main/java --include='*.java'` → `BaseAction.java:5281`, `ProjectLeaderEditAction.java:97`, `ValidateProjectSectionAction.java:87,192`, `ProjectLocationValidator.java:50,77`, plus report data keys in `ReportingSummaryAction`/`ProjectsSummary*` (not section status); `BaseAction.java:6928-6990` (`isCompletePreProject` cases: DESCRIPTION, PARTNERS, BUDGET, BUDGETBYFLAGSHIP); `grep -n "ocation" .../ProjectSubmissionAction.java` → 0 hits | c3903983f1 | Another gate needs the flag — High | — |
| P-10 | `getProjectSectionStatus` has one caller (the menu); `validateProjectLocations` has two production callers and one test | consumer | `grep -rn "getProjectSectionStatus(" marlo-web/src/main --include='*.java' --include='*.ftl' --include='*.js'` → `menu-projects.ftl:123` only; `grep -rn "validateProjectLocations(" marlo-web/src --include='*.java'` → `ProjectLeaderEditAction.java:98`, `ValidateProjectSectionAction.java:193`, `ProjectSectionValidatorLoadersTest.java:234,243,274,282` | c3903983f1 | More call sites to guard — High | — |
| P-11 | Superadmin → `marloParameters` lists every `parameters` row of an active MARLO unit's type, even without a `custom_parameters` row (prefilled with `default_value`), and `save()` creates the row | existence | `struts-superadmin.xml:101-104`; `CrpParametersAction.java:90-110`, `:150-157` | c3903983f1 | NF-002 needs a seed or a new screen — High | — |
| P-12 | docs/prd.md constraint 6 names `BaseAction.hasSpecificities` as the backend read | other | `docs/prd.md:188` | c3903983f1 | No deviation record needed — Low | — |
| P-13 | `parameters` has no unique index on `key`, so the insert must be guarded | data-env | `SHOW INDEX FROM parameters` on `partroute_local` → only `PRIMARY(id)` and the non-unique `parameters_global_unit_id_fk(global_unit_type_id)` (`execution.md` → T01, P-13 settled) | c47b5f347d | The guard is redundant but harmless — Low | — (settled at T01) |
| P-14 | `BaseAction.java` is already over the 3500-line Checkstyle limit at HEAD (9384 lines), so the FileLength violation pre-exists | other | `grep -c "" .../BaseAction.java` → 9384 | c3903983f1 | Checkstyle delta would flag a new violation — Low | — |
| P-15 | The test classpath has no Mockito; tests stub by subclassing | existence | `grep -n "mockito" marlo-web/pom.xml marlo-parent/pom.xml` → 0 hits; `grep -rl "Mockito" marlo-web/src/test/java \| wc -l` → 0 | c3903983f1 | DD-5 extraction is optional — Low | — |
| P-16 | `menu-projects.ftl` can be rendered by a unit test with a fake `action`, as `ProjectStudiesProjectIdRenderTest` does for `projectStudies.ftl` | data-env | `ProjectStudiesProjectIdRenderTest.java:46-120` (real template, `FakeAction`, `[@s.*]` stubs); that test *stubs* `menu-projects.ftl` itself (`:62`), T04 then rendered the real `menu-projects.ftl` (`MenuProjectsLocationsRenderTest`; `execution.md` → T04, P-16 settled) | 54bfb00e82 | T04 falls back to a parse test plus the manual check — Low | — (settled at T04) |
| P-17 | Activities is hidden by its specificity in the menu only; its validators still run (the precedent gap, out of scope) | existence | `ProjectLeaderEditAction.java:103`; `ValidateProjectSectionAction.java:203`; `menu-projects.ftl` Activities block | c3903983f1 | Follow-up note only — Low | — |

> P-16's open half (whether the menu itself renders) was settled by T04's first step: it renders, so no fallback.

## 13. Budget (tripwire for `/akili-execute`)

| Measure | Estimate |
|---|---|
| Tasks | 4 |
| Production LOC | ~60 (migration ~15, constants 2, resolver + G2 ~20, G3 ~8, G4 ~12, G5 ~10, FTL 1) |
| Test LOC | ~300–380: about 9 gate cases at ~25–30 LOC each (KZ-changes--partner-request-routing-specificity-1), plus the menu render test (~100, after the ProjectStudiesProjectIdRenderTest precedent). *Amended at tasks 2026-12-16 from ~280.* |
| Review rounds | 6 (1–2 per task; T02 and T03 touch the save and validation pipeline, so budget 2 each) |

**Amended 2026-12-16 after the T02 budget tripwire (owner decision, option 1):** Production LOC ~85 and Test LOC
~690; tasks and review rounds unchanged. Cause: the no-Mockito harness costs ~45 LOC per gate case rather than
~25–30, and the migration header and the resolver's javadoc and catch block added ~10 production lines. Scope is
unchanged. See `execution.md` → T02 budget block.

**Amended again 2026-12-16 after the T04 tripwire (owner decision):** final actuals accepted — Production LOC ~90 and
Test LOC ~840. Cause: the menu render test needed a fake action for every property `menu-projects.ftl` reads (260
lines against ~100). No code remains; scope is unchanged. See `execution.md` → T04 budget block.

## 14. Open Risks

| Risk | Mitigation |
|---|---|
| ~~P-4 (query cache not invalidated)~~ | Closed 2026-12-16: the T04 toggle took effect on the next request |
| A future gate reads `locations` status without the resolver | P-9 enumerates all readers today; `agent-context.md` names the resolver as the single gate (T04 docs) |
| The Activities menu-only gap stays | Recorded as a follow-up (P-17), out of scope |
