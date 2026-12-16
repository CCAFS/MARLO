# Projects Locations section per Global Unit — Requirements

**Spec ID:** CHG-LOCSPEC-001
**Status:** Approved (owner, 2026-12-16)
**Owner:** Kenji Tanaka (IBD)
**Reviewers:** IBD tech lead
**Last Updated:** 2026-12-16
**Related PRD sections:** docs/prd.md §US-ADM-03 (toggle specificities), constraint 6 (specificities)
**Related UX/UI Design sections:** docs/ux-ui/design.md §12 (per-program behavior via specificities)
**Related TRD sections:** docs/trd/trd.md §3.7, §5.3 (specificity gating), ADR-5
**Companion ai-context docs:** reports/ai-context/save-validation-matrix.md, reports/ai-context/interceptor-validator-playbook.md

| Field | Value |
|---|---|
| Spec Path | `changes/project-locations-specificity` |
| Type | Change |
| Deliverable | software |
| AI Agent | no |
| Depth | Lite (Option A confirmed at proposal approval) |
| Approval Mode | gated |
| Source | `proposal.md` (approved 2026-12-16, "opción A, la activa un admin, apruebo") |

## 1. Overview

A new specificity lets each Global Unit hide the Projects → Locations section. With it on, the section disappears from
the project menu, no longer counts toward completeness or submission, is skipped by every validation entry point, and
refuses direct access. With it off or absent, nothing changes. Stored location data is never touched.

## 2. Problem Statement

Today every unit's project leaders must fill Locations: it is always in the menu, it always weighs on completeness and
the Submit button, and three separate paths validate it (`proposal.md` §3, C1–C8). A unit that does not collect
project locations has no way to switch it off without a code change (docs/prd.md US-ADM-03).

## 3. In-Scope Requirements

### Functional

- **LOCSPEC-FN-001** — The system MUST offer a boolean specificity `project_locations_section_hidden` for global unit
  types CRP (1), Platform (3) and Center (4). The section is hidden only when the unit's value is `true`. A unit with
  no value or `false` keeps the section.
- **LOCSPEC-FN-002** — For a unit with the flag on, the project menu MUST NOT show the Locations entry, and the
  completeness count and the submission check MUST NOT include Locations.
- **LOCSPEC-FN-003** — For a unit with the flag on, "Check for missing fields" MUST NOT validate Locations, and MUST
  NOT write a `locations` section status.
- **LOCSPEC-FN-004** — For a unit with the flag on, switching a project to "Open for Project Leaders" MUST NOT
  validate Locations, and MUST NOT write a `locations` section status. The other sections are still validated.
- **LOCSPEC-FN-005** — For a unit with the flag on, the Locations section status MUST be reported as complete,
  whatever status row was stored before the flag changed.

### Security

- **LOCSPEC-SEC-001** — For a unit with the flag on, a direct request to the Locations section (view or save) MUST be
  refused with the standard not-authorized result. Nothing is validated or persisted.

### Data

- **LOCSPEC-DA-001** — Turning the flag on or off MUST NOT create, modify or delete any stored location rows, location
  element type rows, or section status rows.
- **LOCSPEC-DA-002** — The specificity MUST ship as a Flyway migration that adds only the `parameters` rows. It adds no
  `custom_parameters` row: an admin enables the flag per unit (proposal Q2).

### Non-Functional

- **LOCSPEC-NF-001** — With the flag off or absent, the menu, completeness, submission, the save path and all
  validation paths MUST behave exactly as on `staging` `a07604d367`.
- **LOCSPEC-NF-002** — A superadmin MUST be able to toggle the flag per unit from Superadmin → Parameters, with no
  code change or redeploy. It takes effect on the next request, with no new login or unit switch
  *(amended 2026-12-16 at design: was "when that unit's session specificities are next refreshed"; see design.md DD-1)*.
- **LOCSPEC-NF-003** — A value set for one unit MUST NOT apply to another unit. A user who switches in the same
  session from a unit with the flag on to a unit with no value or `false` MUST see Locations there
  *(added 2026-12-16 at design: the session keeps keys the new unit has no row for, design.md P-2)*.

### UI

- Not applicable beyond FN-002: no new screen, string or component. The existing not-authorized page is reused.

## 4. Out-of-Scope

- Hiding locations in reports, deliverables, POWB collaboration or the REST project page (`proposal.md` §6).
- Changing the location rules themselves or the specificities `crp_location_csv_activities` / `crp_other_locations`.
- The same menu-only gap in the Activities section (`proposal.md` C11). It is recorded as a follow-up.
- Center monitoring projects (`CenterProject` locations).
- Renaming existing identifiers that contain `crp`. New identifiers carry no `crp` prefix.

## 5. Personas Affected

| Persona | Effect |
|---|---|
| Project Leader / cluster coordinator | With the flag on, never sees Locations and is not blocked by it at submission |
| PMU | Same, when reviewing completeness |
| Super Admin | Gains one toggle in Superadmin → Parameters |

## 6. Acceptance Criteria

**AC-1 (FN-001, NF-001): absent means visible**
- GIVEN a unit with no `custom_parameters` row for `project_locations_section_hidden`
- WHEN a project leader opens an open project
- THEN the Locations entry is in the menu and counts toward completeness, as today
- BUT it must NOT be hidden because the row is missing

**AC-2 (FN-002): menu and completeness**
- GIVEN a unit with the flag `true` and a project open for project leaders
- WHEN the project menu renders
- THEN there is no Locations entry, and `locations` is not in the sections-for-checking list
- AND a project whose other checked sections are all complete shows as complete and can be submitted

**AC-3 (FN-003): Check for missing fields**
- GIVEN a unit with the flag `true`
- WHEN the section validation is requested for `locations`
- THEN no Locations validation runs, the response reports no missing fields, and no `locations` status is written
- BUT the other sections' validation is unchanged

**AC-4 (FN-004): Open for Project Leaders**
- GIVEN a unit with the flag `true`
- WHEN a user switches a project to "Open for Project Leaders"
- THEN Description, Partners and the other sections are validated as today
- BUT Locations must NOT be validated and no `locations` status is written

**AC-5 (FN-005): stale status**
- GIVEN a project with a stored `locations` status that has missing fields
- WHEN the unit's flag is `true` and the menu asks for the Locations section status
- THEN the status is reported complete

**AC-6 (SEC-001): direct access**
- GIVEN a unit with the flag `true`
- WHEN a user requests `{crp}/locations` directly, with or without `save`
- THEN the result is not-authorized
- AND IT MUST neither run the Locations validator nor persist anything

**AC-7 (DA-001): data untouched**
- GIVEN a project with stored locations
- WHEN the flag goes `false` → `true` → `false`
- THEN the project's location, location-element-type and section-status rows are identical before and after

**AC-8 (DA-002, NF-002): toggle path**
- GIVEN the migration has run on a database with no `custom_parameters` row for the key
- WHEN a superadmin opens Superadmin → Parameters for a unit of type 1, 3 or 4
- THEN the specificity is listed with value `false`, and saving it as `true` creates that unit's row

**AC-9 (NF-002, NF-003): no carry-over and immediate effect**
- GIVEN a user signed in to unit A, where the flag is `true`, who also belongs to unit B with no value
- WHEN the user switches to unit B and opens a project
- THEN Locations is shown in unit B
- AND when a superadmin sets the flag for unit B to `true`, the next request in unit B hides it, with no new login

### Defect classes and their gates

| Defect class | Gate |
|---|---|
| Code does not compile | Clean compile (`marlo-verify`) |
| Flag polarity inverted (section hidden when absent or `false`) | Unit tests, each gate with flag on and off (AC-1) |
| Flag carried over from another unit, or read from a stale session | Unit test of the resolver: it reads the current unit's row and ignores the session (AC-9); manual unit-switch check at the HITL pause |
| A gate missed: a validation path still runs or writes a `locations` status | Unit tests per entry point (AC-3, AC-4, AC-5, AC-6) |
| Key mismatch between migration, both constants and the getter | Unit test that the constant equals the literal key; migration review against both `APConstants` (`marlo-migration`) |
| Migration fails or is not idempotent | `marlo-migration` checklist, run twice on a throwaway copy |
| Menu FTL syntax error | FreeMarker parse test of `menu-projects.ftl` |
| Menu renders the entry or miscounts completeness at runtime | **No automated render test with data exists.** Substitute: a manual check on a local instance at the HITL pause (AC-2), flag on and off |
| Style violations | Checkstyle delta against HEAD |

## 7. Constitutional Compliance Checklist

- [x] Phase replication: no phased write is added or changed (DA-001).
- [x] Save validation: the `if (save)` → `ProjectLocationValidator` path is unchanged; it is simply not reached when the flag is on.
- [x] Permissions: no new action; the existing `editProjectsStack` stays.
- [x] Specificity: added through `parameters`, with the constant in both `APConstants.java` files.
- [x] Migrations: Flyway naming, built from the real clock (`marlo-migration`).
- [x] i18n: no new user-facing string.
- [x] License header: any new Java test file carries the GPL header.
- [x] Code style: Checkstyle delta gate.
- [x] REST: not applicable.
- [x] Audit: not applicable (no new persisted entity).
- [x] Dependency floors: unchanged.
- [x] Branching: `feature/project-locations-specificity` from `staging`.

## 8. Open Questions

None. Q1–Q3 were resolved at proposal approval. Q4 (reporting PDF) is out of scope.

## 9. Decision Log

- 2026-12-16 — Option A (hide the section) — owner choice at proposal approval.
- 2026-12-16 — Hide-on-true key `project_locations_section_hidden` — `hasSpecificities` reads an absent key as
  `false` (`proposal.md` C9), so a show-on-true key would hide Locations for every unit without a row.
- 2026-12-16 — No `crp` in new identifiers — owner request.
- 2026-12-16 — No seed `custom_parameters` rows — owner choice: an admin enables it per unit.
- 2026-12-16 — **Deviation from docs/prd.md constraint 6** (backend reads specificities through
  `BaseAction.hasSpecificities`): this flag is read uncached from the current unit's `custom_parameters` row, because
  the session keeps keys of the previous unit when the new unit has no row (design.md DD-1, P-2). Precedent:
  `BaseAction.isCrpClosed`, `CognitoAuthSpecificity`, and the OTP specificities (docs/trd/trd.md:401). NF-002 was
  amended and NF-003 added. Closure sweep: `grep -n -i "session\|refresh\|hasSpecificities"` over the spec folder,
  with every hit updated or annotated.

## Requirement ID Index

| ID | AC |
|---|---|
| LOCSPEC-FN-001 | AC-1 |
| LOCSPEC-FN-002 | AC-2 |
| LOCSPEC-FN-003 | AC-3 |
| LOCSPEC-FN-004 | AC-4 |
| LOCSPEC-FN-005 | AC-5 |
| LOCSPEC-SEC-001 | AC-6 |
| LOCSPEC-DA-001 | AC-7 |
| LOCSPEC-DA-002 | AC-8 |
| LOCSPEC-NF-001 | AC-1, plus the flag-off half of every unit test |
| LOCSPEC-NF-002 | AC-8, AC-9 |
| LOCSPEC-NF-003 | AC-9 |
