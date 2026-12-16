# Projects Locations section per Global Unit — Proposal

> **Answer first.** A new specificity lets each Global Unit switch off the Projects → Locations section. When it is off,
> the section leaves the menu, stops counting toward completeness and submission, is no longer validated by any of
> its three validation entry points, and its URL refuses direct access. When it is on (or absent), nothing changes.
>
> The flag is **hide-on-true** (`project_locations_section_hidden`) because a specificity with no `custom_parameters` row
> reads as `false`: a show-on-true flag would hide Locations for every unit and fork that never gets a row. Stored
> location data is left untouched, so turning the flag back on restores the section as it was.
>
> **Approved 2026-12-16: Option A (hide the section).** An admin turns the flag on per unit; no migration seeds a
> `custom_parameters` row.

## 1. Document Control

| Field | Value |
|---|---|
| Spec Path | `changes/project-locations-specificity` |
| Slug | `project-locations-specificity`, derived from the free-text request |
| Type | Change |
| Deliverable | software |
| Stack (detected) | Java 17 / Maven (`marlo-parent/pom.xml`) → `marlo-verify`, `marlo-migration`, `error-handling-patterns` (no packaged stack skill) |
| Status | **Approved** by the owner, 2026-12-16 ("opción A, la activa un admin, apruebo") |
| Approval Mode | gated |
| Owner | Kenji Tanaka (IBD) |
| Requirement source | Owner request in conversation, 2026-12-16: "trabajar en hacer una especificidad de la seccion de locations en projects, analiza con que se relaciona, ten en cuenta los validadores", then "analiza con akili el proceso y adelante". Jira ticket: none given yet |
| Visual source | None. The change shows or hides an existing menu entry and screen; no new UI |
| Depends on | none. `fix/release-locations-hardening` and `xKeCo/a2-2735-re-design-the-cluster-locations-section` are both fully merged into `staging` (`git rev-list --count origin/staging..<branch>` = 0 for each) |
| Parallel-safe | yes. No other active spec touches the Locations files, `ProjectLeaderEditAction` or `ValidateProjectSectionAction` |
| Branch | `feature/project-locations-specificity`, cut from `origin/staging` (`a07604d367`) with `--no-track` |
| Date | 2026-12-16 |

## 2. Intent

Let a Global Unit that does not collect project locations turn the Locations section off through a specificity, so its
project leaders are neither shown the section nor blocked from submitting by it. No code change or redeploy is needed
to switch it.

## 3. Problem / Current Behavior

Each row cites the code read on `staging` `a07604d367`.

| # | Today | Evidence |
|---|---|---|
| C1 | Locations is always in the project menu when the project is open for Project Leaders. It has `showCheck`, so it always enters `sectionsForChecking` | `menu-projects.ftl:40`, `:144-146` |
| C2 | Completeness and the Submit button need every checked section to be green, Locations included | `menu-projects.ftl:161-162`; `projectSubmit.js:8` reads `#sectionsForChecking`, `:261` posts each section to `validateProjectSection.do` |
| C3 | The save path validates with `if (save)` → `ProjectLocationValidator.validate(this, project, true)` | `ProjectLocationAction.java:1509-1521` |
| C4 | The validator flags a missing location list unless the project is global, and (under `crp_location_csv_activities`) a missing CSV file. It writes `section_statuses` with section `locations` | `ProjectLocationValidator.java:80-104`, `:76` |
| C5 | "Check for missing fields" revalidates Locations from the DB and stores the result (`LOCATIONS` is in `STORED_SECTIONS`) | `ValidateProjectSectionAction.java:85-87`, `:192-193` → `ProjectSectionValidator.java:1871`, `:1903` |
| C6 | Turning "Open for Project Leaders" on revalidates **every** section, Locations included, with no condition | `ProjectLeaderEditAction.java:95-98` |
| C7 | The green check reads the stored `section_statuses` row. With no row, Locations is green only in reporting | `BaseAction.java:5280-5292` |
| C8 | `{crp}/locations` has no gate other than `editProjectsStack`. A hidden menu entry would not stop a direct URL | `struts-projects.xml:629-631` |
| C9 | `hasSpecificities` returns `false` when the key is not in the session. The session is filled only from `custom_parameters` rows; `parameters.default_value` is never read | `BaseAction.java:6298-6306`; `LoginAction.java:460`; `ValidSessionCrpInterceptor.java:103-114` |
| C10 | Two specificities already live in this section: `crp_location_csv_activities` and `crp_other_locations` | `ProjectLocationAction.java:688`, `:890`; `ProjectLocationValidator.java:95` |
| C11 | Precedent: the Activities section is hidden by `crp_activites_module` in the menu only. Its validators still run unconditionally (`ProjectLeaderEditAction.java:103`, `ValidateProjectSectionAction.java:203`) | `menu-projects.ftl` Activities block |

**Data in use (local copy `partroute_local`, read-only, 2026-12-16).** Active `project_locations` rows exist for 15 units.
Only AICCRA (45, last phase year 2030) and AICCRA_III (47, 2031) have them in current phases; the older programs stop at 2022.

## 4. Proposed Outcome

| Flag value for the unit | Locations section |
|---|---|
| no row, or `false` | Exactly as today (C1–C8) |
| `true` | Hidden from the menu; not in `sectionsForChecking`; not validated by save, "Check for missing fields" or "Open for Project Leaders"; green in `getProjectSectionStatus`; direct URL returns the not-authorized page. Stored data unchanged |

## 5. Scope

1. **Migration**: `parameters` rows for global unit types 1, 3 and 4 (`category = 2`, `format = 1`, default `false`). Per
   the `marlo-migration` skill, there are no `custom_parameters` rows with hardcoded ids. Enabling it for a unit is
   an admin action (owner decision, 2026-12-16): the migration seeds no `custom_parameters` row.
2. **Constant** `PROJECT_LOCATIONS_SECTION_HIDDEN = "project_locations_section_hidden"` in **both** `APConstants.java` files,
   plus a `BaseAction` getter `projectLocationsSectionHidden()` for FTL use. **Naming:** new identifiers carry no
   `crp` prefix (owner request, 2026-12-16). This follows the recent unprefixed keys `innovation_section_active`,
   `feedback_active` and `ai_section_active`. The `_hidden` suffix replaces `_active` because the flag is hide-on-true
   (C9). Existing identifiers that contain `crp` (the `{crp}` route segment, `crp_location_csv_activities`,
   `crp_other_locations`, `ValidSessionCrpInterceptor`) are cited as they are and are not renamed.
3. **Menu**: the Locations item gets `show` = not hidden *(amended at design 2026-12-16: read through the uncached resolver, not `hasSpecificities`, design.md DD-1)*. This also removes it from completeness and
   submission (C1, C2).
4. **Validators**: skip `LOCATIONS` in `ProjectLeaderEditAction` (C6) and in `ValidateProjectSectionAction` (C5) when
   the flag is on. The skipped section reports no missing fields and writes no `section_statuses` row.
5. **Green check**: `getProjectSectionStatus` returns `true` for `LOCATIONS` when the flag is on (C7). A stale
   `section_statuses` row from before the switch therefore cannot block anything.
6. **Direct access**: `ProjectLocationAction` returns `NOT_AUTHORIZED` when the flag is on (C8). `validate()` and
   `save()` are then never reached.
7. **Tests**: one unit test per gate (menu, the two validator entry points, the section status, the action guard),
   flag on and off.
8. **Docs**: update the Locations row in `docs/specs/domain/projects/agent-context.md` and the specificity
   description, per KZ-enhancement--homepage-schedule-1 and KZ-…auth-flow-1.

## 6. Non-Goals

- Deleting or deactivating stored `project_locations`, `project_location_element_types` or `section_statuses` rows.
  Phased data is forward-only (Hard rule 1).
- Hiding locations from reports (`ReportingSummaryAction`, `ProjectsSummary*`), deliverables (`DeliverableAction:1515`),
  POWB (`PlannedColaborationAction`) or the REST `ProjectPageItem`. They keep reading whatever is stored.
- Changing the location rules themselves (C4) or the two existing specificities (C10).
- Fixing the same gap in Activities (C11). It is recorded as a follow-up, not done here.
- Center (`centerGlobalUnit`) monitoring projects, which use a separate `CenterProject` locations model.

## 7. Affected Users, Systems, And Specs

| Area | Files |
|---|---|
| Data | new Flyway migration; both `APConstants.java` |
| Backend | `BaseAction` (getter + `getProjectSectionStatus`), `ProjectLocationAction`, `ValidateProjectSectionAction`, `ProjectLeaderEditAction` (`ProjectLocationValidator` and `ProjectSectionValidator` are unchanged under Option A) |
| View | `menu-projects.ftl` |
| Users | Project leaders and PMU of a unit that turns it on; admins who toggle specificities |
| Specs / docs | `docs/specs/domain/projects/agent-context.md`; `docs/specs/domain/projects/requirements.md` FN-002 lists locations as editable and gains a "unless the unit hides it" qualifier |

## 8. Visual Reference

- Source: None
- Location: —
- Notes: behavioural change. The only UI effect is the Locations menu entry and screen disappearing for units with the flag on.

## 9. Requirement Delta Preview

### ADDED Requirements

- A specificity `project_locations_section_hidden`, per Global Unit, defaulting to visible when absent.
- With the flag on, a direct request to `{crp}/locations` is refused.

### MODIFIED Requirements

- The project menu, completeness count and submission ignore Locations for a unit with the flag on.
- "Check for missing fields" and "Open for Project Leaders" skip Locations validation for that unit.
- The Locations section status is reported complete for that unit.

### REMOVED Requirements

- None.

## 10. Approach Options

| Option | What the flag does | Pros | Cons |
|---|---|---|---|
| **A. Hide the section** (recommended) | Removes Locations from menu, completeness, validation and URL access | One clear meaning; the menu change alone already removes it from submission; validators are skipped, not rewritten | The unit loses the screen entirely, including optional data entry |
| B. Visible but optional | Keeps the screen; `ProjectLocationValidator` stops adding missing fields, so the section is always green | Units can still record locations voluntarily | Changes validator logic (C4) and the CSV rule; the green check no longer means "filled in"; more test cases |
| C. Two flags (A + B) | Both behaviours, chosen separately | Covers every case | Double the surface for a need nobody has stated yet |

## 11. Recommended Approach

**Option A**, with the hide-on-true key. It is the smallest safe path: the menu change carries completeness and
submission for free, the validator classes stay untouched, and the risk of a unit losing the section by accident is
removed by the default semantics (C9). The two guards on the validator entry points (C5, C6) and the URL guard (C8)
close the gaps that the Activities precedent left open (C11).

## 12. Risks, Dependencies, And Open Questions

| # | Item | Handling |
|---|---|---|
| Q1 | Option A or B? | **Resolved 2026-12-16: Option A** |
| Q2 | Which unit(s) turn it on, and when? AICCRA (45) / AICCRA_III (47) are the only units with current-phase locations | **Resolved 2026-12-16:** an admin toggles it per unit; no seed migration. Path verified: Superadmin → `marloParameters` (`struts-superadmin.xml:101-104`) lists every `parameters` row of the unit's type even without a `custom_parameters` row, prefilled with `default_value` (`CrpParametersAction.java:96-110`), and `save()` creates the missing row (`:150-157`). So the `parameters` rows alone make the flag toggleable |
| Q3 | Jira ticket? | None given (2026-12-16). Commits carry the `[SPEC:changes/project-locations-specificity]` prefix; a ticket can be linked later |
| Q4 | Should the "Project Locations" block of the reporting PDF hide too? | Non-goal unless the owner asks |
| R1 | A flag turned on mid-cycle leaves a red `locations` `section_statuses` row | Covered by Scope 5 (status reported green regardless) |
| R2 | The session caches specificities; a toggle takes effect at the next session refresh | *Superseded at design 2026-12-16:* the flag is read uncached per unit, so a toggle applies on the next request and cannot carry over between units (design.md DD-1, P-2) |
| R3 | Test budget overrun | Budget ~25–30 test LOC per gate case (KZ-changes--partner-request-routing-specificity-1): about 5 gates × 2 states ≈ 250–300 LOC |
| R4 | Doc drift | Amend `agent-context.md` and `requirements.md` FN-002 in the same change (KZ-enhancement--homepage-schedule-1); sweep docs citing the Locations flow (KZ-…auth-flow-1) |

## 13. Success Criteria

- With no row or `false`: menu, completeness, submission and all three validation paths behave exactly as on `staging`.
- With `true`: no Locations menu entry; a project with every other section complete can be submitted; "Check for
  missing fields" and "Open for Project Leaders" write no `locations` status; `{crp}/locations` returns not-authorized.
- Stored location data is byte-identical before and after toggling.
- Compile (clean), Checkstyle delta, the new unit tests, and the FreeMarker parse check of `menu-projects.ftl` all pass.

## 14. Next Step

```text
/akili-specify changes/project-locations-specificity
```

Lite depth: Option A is confirmed.
