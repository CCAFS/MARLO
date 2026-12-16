# Specificity Sections Catalog — Proposal

> **Answer first:** move the *section* of each specificity out of the classpath JSON into a database
> catalog that Super Admins manage from MARLO, and rebuild the Specificities filter bar around those
> sections. Effects and preview images stay in code. This reverses D1 / DA-001 of the archived
> CHG-SPECPREV-001 and rewrites the CHG-SPECGATE-001 gate.

## 1. Document Control

| Field | Value |
|---|---|
| Spec ID | CHG-SPECSECT-001 |
| Spec Path | `changes/specificity-sections` |
| Slug | `specificity-sections` — given by the user's argument (first token) |
| Type | Change |
| Deliverable | software |
| Stack (detected) | Java 17 / Maven (`marlo-parent/pom.xml`) → no packaged stack skill applied: MARLO's Skill Map excludes the packaged frontend/cloud skills, and the app is Struts 2 + Spring MVC, not Spring Boot (`spring-boot` strings in the POMs not inspected — `UNVERIFIED`) |
| Approval Mode | gated |
| Status | Approved by the owner 2026-12-15 |
| Date | 2026-12-15 |
| Branch | `feature/specificity-previews` (worktree `../MARLO-specificity-previews`): same development and QA cycle as previews + gate, per the owner's one-branch rule |
| Requirement source | Owner conversation 2026-12-15 (live review of the local instance). No Jira issue yet, by owner decision (OQ-5) |
| Supersedes | CHG-SPECPREV-001 **D1** and **DA-001** (`docs/specs/archive/2026-12-15-changes--specificity-previews/requirements.md:96,240`); CHG-SPECGATE-001 gate rule (archived 2026-12-15) |
| Depends on | none (builds on the archived previews and gate, already on this branch) |
| Parallel-safe | no — touches the same action, FTL, JS, CSS, and gate test as the two archived specs |

## 2. Intent

A specificity's section is organisational data, not a fact about code. It should live with the
specificity's row, be assigned by the migration that creates it, and be curated by a Super Admin from
the system without a deploy.

## 3. Problem / Current Behavior

| # | Today | Evidence |
|---|---|---|
| P1 | The section ("area") of each key comes from a JSON file in the WAR, with 12 fixed areas | `marlo-web/src/main/resources/specificities/specificity-metadata.json:2-5` |
| P2 | A new specificity needs two coordinated edits: the migration and the JSON entry. A test enforces the pairing | `SpecificityMetadataGateTest.java:46`; `SpecificityMigrationScanner.java` (test) |
| P3 | Sections cannot be added, renamed, reordered, or reassigned without a code change and a deploy | follows from P1 — no table holds them (`SHOW CREATE TABLE parameters` on `zz_specprev`, 2026-12-15: columns `id, global_unit_type_id, key, description, format, default_value, category`) |
| P4 | One key exists once per global-unit type: 266 specificity rows, 87 distinct keys, 5 unit types | `SELECT count(*), count(distinct key), count(distinct global_unit_type_id) FROM parameters WHERE category=2` on `zz_specprev`, 2026-12-15 |
| P5 | The filter bar filters by **effect** only, with plain checkboxes and "Only enabled" mixed in among them. A section can be reached only by opening its accordion. No section filter, active-filter summary, clear action, or expand/collapse-all | live local instance, 2026-12-15, `marloParameters.do`, AICCRA_III Specificities tab |
| P6 | `ParameterManagerImpl.saveParameter` has no `@Transactional`, so a write that relies only on it would be rolled back silently | `ParameterManagerImpl.java:77-81` (only `deleteParameter` at :47 is annotated) |
| P7 | `Parameter` extends `MarloBaseEntity`, not `MarloAuditableEntity`, so changing it writes no audit trail; `CustomParameter` is auditable | `Parameter.java:11`, `CustomParameter.java:7` |

## 4. Proposed Outcome

- Each specificity belongs to a section stored in the database. Its creating migration assigns the section by **code**.
- A Super Admin can create, rename, reorder, and deactivate sections, and can move any existing specificity to another section, all from System Admin.
- The Specificities tab filters by section and by effect, with clear visual state and a one-click reset.
- Effects and preview images keep coming from code: they describe what the code does.

## 5. Scope

| In | Detail |
|---|---|
| S1 Catalog table | `parameter_sections`: `id`, `code` (unique), `name`, `description`, `sort_order`, `is_active`, plus audit columns if auditable (see OQ-4) |
| S2 Link | `parameters.section_id` nullable FK. `NULL` or an inactive section renders under **Other** |
| S3 Seed + backfill migration | Creates the 12 current areas (codes from the JSON) and backfills all keys by `UPDATE … WHERE key = ?` joined on `code`. Idempotent, no hardcoded ids, safe on clean and fork databases (`marlo-migration` checklist) |
| S4 Migration rule | A new specificity's `INSERT` resolves `section_id` by `code` via sub-select. After the seed, no migration ever `UPDATE`s the section of an existing key, because the admin owns it from then on |
| S5 Gate rewrite | The CHG-SPECGATE-001 scanner checks that each new specificity `INSERT` sets `section_id` by code (instead of checking for a JSON `area`), and fails if a migration changes `section_id` on an existing key. The JSON keeps `effects`, so the gate still requires an effects entry |
| S6 Sections CRUD | A Super Admin screen to create, rename, reorder, and (de)activate sections. No hard delete while specificities reference a section |
| S7 Reassignment | A section selector on each Specificities row (Super Admin). Saving applies the section to **all rows of that key** across unit types, through a `@Transactional` manager method |
| S8 Filter bar redesign | Section chips with counts, multi-select, plus "All"; effect chips with `aria-pressed`; "Only enabled" as a separate switch; an active-filter line with "Clear all"; an empty state; groups with 0 matches hidden; expand/collapse all; sticky bar; filter state in the URL hash |
| S9 Docs sweep | Amend `parameters/agent-context.md`; record pending staging items for `AGENTS.md` Specificity Guide and TRD MO-1, which are shared files (CLAUDE.md "Shared-File Write Discipline") |

## 6. Non-Goals

- Per-program sections (OQ-1: global).
- Moving **effects** or **preview images** to the database.
- Sections for Settings and Roles (OQ-3: Specificities only).
- Any change to how a specificity's *value* is stored (`custom_parameters`) or read (`hasSpecificities`).
- Syncing admin-curated sections across environments or forks: each database owns its curation.

## 7. Affected Users, Systems, And Specs

| Kind | Item |
|---|---|
| Users | Super Admin (PRD §3, US-ADM-03), the only role with access (`superAdminStack`, `struts-superadmin.xml:101-111`) |
| Data | `parameters` (new column), new `parameter_sections`; Hibernate mapping `marlo-data/src/main/resources/xmls/Parameters.hbm.xml` + model + new entity/DAO/manager |
| Code | `CrpParametersAction` (`prepare` :150, `save` :191), `SpecificityMetadata` / `SpecificityMetadataLoader`, `marloParameters.ftl`, `marloParameters.js`, `superadmin.css`, `global.properties`, a new sections action + FTL + struts mapping |
| Tests | `SpecificityMetadataTest`, `SpecificityMetadataGateTest`, `SpecificityMigrationScanner(Test)`, `MarloParametersTemplateParseTest` |
| Specs | Archived CHG-SPECPREV-001 (D1, DA-001 superseded) and CHG-SPECGATE-001 (gate rule superseded); `docs/specs/domain/parameters/agent-context.md`; TRD MO-1; `AGENTS.md` §Specificity Implementation Guide |

## 8. Visual Reference

- Source: None — owner declined a mockup (2026-12-15). The current screen was reviewed live (local instance, 2026-12-15).
- Location: —
- Notes: S6 (new CRUD screen) and S8 (filter bar) are UI; `/akili-specify` derives their design from `docs/ux-ui/design.md` and the existing superadmin patterns.

## 9. Requirement Delta Preview

### ADDED Requirements
- A section catalog stored in the database, managed by Super Admin (create, rename, reorder, deactivate).
- Per-specificity section reassignment from the Parameters screen, applied to every row of the key.
- Each migration that creates a specificity assigns its section by code.
- Section filter chips with counts; active-filter summary with "Clear all"; empty state; expand/collapse all; sticky filter bar; filter state kept in the URL hash.

### MODIFIED Requirements
- Section grouping on the Specificities tab reads from the database, not from the JSON (CHG-SPECPREV-001 D1 superseded).
- Effect filters become accessible toggle chips; "Only enabled" becomes a separate switch.
- The metadata gate checks `section_id` in migrations plus the JSON `effects` entry, and forbids section updates on existing keys (CHG-SPECGATE-001 superseded).

### REMOVED Requirements
- `area` and the `areas` list in `specificity-metadata.json`.
- CHG-SPECPREV-001 DA-001 ("no schema change").

## 10. Approach Options

| Option | What | For | Against |
|---|---|---|---|
| **A — Column on `parameters` + catalog table** | `parameters.section_id` FK; reassignment updates every row of the key; a test checks per-key consistency | Simplest Hibernate mapping (one `many-to-one`); the section travels with the row the migration already inserts | The same key can drift across its rows if someone writes SQL by hand; needs the consistency test |
| B — Key-level link table | `parameter_key_sections(key, section_id)` + catalog | One section per key by construction | `key` is a non-unique `varchar(500)` with no FK target; an extra join and a new entity; migrations write two tables |
| C — Keep the JSON, add a DB override | The JSON stays the default; a DB table stores admin overrides | No backfill risk | Two sources of truth, which is exactly the problem raised; the gate stays split |

## 11. Recommended Approach

**Option A.** It is the smallest change that gives one source of truth and admin curation:
- one nullable column, one catalog table, and one idempotent seed;
- the reassignment write goes through a new `@Transactional` manager method that updates all rows of a key, which fixes the P6 trap for this path;
- per-key consistency is enforced by a test, the same pattern the gate already uses.

Sections are **global** (not per program) by default, because `parameters` are global per unit type. Seeded sections show i18n labels from `marloParameters.section.<code>`; admin-created sections show their DB `name`, a Super-Admin-only exception to Hard rule 8 that `/akili-specify` records.

## 12. Risks, Dependencies, And Open Questions

| ID | Item | Handling |
|---|---|---|
| R1 | **Reverses an approved decision** (D1 / DA-001) and a gate archived the same day | Decision Log entry in this spec's `requirements.md`; amendment closure sweep, forward and backward, across both archived specs, `parameters/agent-context.md`, and the scanner's own messages (**KZ-…auth-flow-1**, **KZ-…directory-abstraction-1**, **KZ-enhancement--homepage-schedule-1**) |
| R2 | Schema change on a table read by every request through `hasSpecificities` | Nullable column, no default change, and no read path touched. The seed is tested twice on a throwaway copy (`marlo-migration`) |
| R3 | Silent rollback: `saveParameter` is not `@Transactional` (P6) | The new manager method is `@Transactional`; verify persistence with a re-read on the live check |
| R4 | No audit trail on `Parameter` (P7) | OQ-4 decided *audited*: the design must choose how a reassignment on a non-auditable entity is audited (e.g. an auditable catalog/assignment entity) |
| R5 | Admin curation diverges across environments and forks | Stated as a non-goal; documented in `agent-context.md` |
| R6 | Test budget | Budget ~25–30 LOC per gate-map case (**KZ-…partner-request-routing-specificity-1**); tally tasks/LOC/review rounds (**KZ-…password-login-switch-2**) |
| R7 | Shared files (TRD MO-1, `AGENTS.md`) | Edited only if the approved `tasks.md` names them; otherwise pending items for `staging` |
| R8 | Scope is large: schema + CRUD screen + reassignment + gate + UI redesign | `/akili-specify` may split it into a family: (1) catalog + migration + gate, (2) admin CRUD + reassignment, (3) filter bar. The filter bar has no dependency on the DB if it uses the current sections |
| OQ-1 | Sections global or per program? | **Decided 2026-12-15 (owner): global** |
| OQ-2 | Effects stay in code? | **Decided 2026-12-15 (owner): yes** |
| OQ-3 | Sections for Specificities only, or also Settings and Roles? | **Decided 2026-12-15 (owner): Specificities only** |
| OQ-4 | Audit trail for section changes? | **Decided 2026-12-15 (owner): audited** — catalog changes and per-key reassignments both leave an audit trail; the mechanism is a `/akili-specify` design decision |
| OQ-5 | Jira issue? | **Decided 2026-12-15 (owner): not yet** — no issue created at this stage |

## 13. Success Criteria

- Adding a specificity needs only its migration (with `section_id` by code), the two `APConstants` copies, and the JSON `effects` entry. The gate fails if the migration omits the section.
- A Super Admin creates a section, moves a specificity into it, reloads, and sees it in the new group, for every unit type of that key; the change is persisted (re-read) and traceable.
- The seed migration on a clean DB and on `zz_specprev` leaves every current key in the same group it shows today, so there is no visible regrouping.
- The filter bar meets: section and effect chips are keyboard-operable with `aria-pressed`; "Clear all" resets everything; an empty result shows an empty state; the hash restores the filters on reload.
- Gates: clean compile, Checkstyle delta 0, FTL parse test, cache-busting check, i18n check, and the `-am` suite green.

## 14. Next Step

```text
/akili-specify changes/specificity-sections
```

Run it after the owner approves this proposal (OQ-1…OQ-5 answered 2026-12-15). Standard depth: a schema change with a migration, consider splitting per R8.
