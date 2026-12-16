# Specificity Sections Catalog — Design

> **Answer first.**
> - A new audited catalog entity `ParameterSection` (table `parameter_sections`) and a nullable
>   `parameters.section_id` replace the JSON area.
> - Audit goes to a dedicated insert-only history table, because the shared `auditlog` cannot record a
>   catalog write: it needs a phase and only audits listed classes.
> - Reassignments travel in their own posted map, outside `crps[i].parameters[j]`, and are applied
>   entity-by-entity in one `@Transactional` manager call.
> - A new Super Admin screen manages the catalog.
> - The gate's baseline moves to the seed migration, and the gate learns `section_id`.
> - The filter bar becomes chips + switch + summary, with state in the URL fragment.

## 1. Document Control

| Field | Value |
|---|---|
| Spec ID | CHG-SPECSECT-001 |
| Status | Implemented (validated 2026-12-16). Approved by the owner 2026-12-15 (judgment-day APPROVED after two scoped re-judgments) |
| Last Updated | 2026-12-15 |
| Verified at | `32ecfac691` (`feature/specificity-previews`) |
| Requirements | `requirements.md` (Phase 1 approved by the owner 2026-12-15) |
| Exploration | Scout (read-only Explore agent) returned citations as run. They are folded into §11 and re-checked where the design depends on them |
| Judgment | Round 1 (`judgment.md`): C-1, C-2, X-1, S-1 and the confirmed warnings W-1…W-8 corrected 2026-12-15; scoped re-judgment pending |
| Skills | `marlo-migration`, `marlo-verify`, `error-handling-patterns` (Skill Map: validator + save pipeline); `impeccable-bridge` for the filter bar and sections screen (see §8) |

## 2. Executive Summary

| Concern | Choice | Section |
|---|---|---|
| Catalog | `parameter_sections` + entity `ParameterSection` (auditable base, audit columns by `AuditColumnHibernateListener`; no `IAuditLog`) | §5, DD-1 |
| Link | `parameters.section_id` nullable FK, `many-to-one` on `Parameter` | §5, DD-1 |
| Audit | `parameter_section_history`, insert-only, written in the same transaction | §5, DD-3 |
| Reassignment write | `ParameterManager.reassignSection(key, sectionId, user)`, `@Transactional`, entity-wise over all rows of the key | §7.2, DD-4 |
| Reassignment post | `sectionAssignments[<storedKey>]` map, set only by JS for changed keys | §7.1, DD-5 |
| Sections screen | `superadmin/specificitySections.do`, list form modelled on `customLocations`, **without** its delete-unposted behaviour; Validator | §6, §7.3, DD-6 |
| Grouping | Built in the action from one catalog query; the FTL loops groups, not `areaOrder` | §7.1, DD-7 |
| JSON | Keeps `effects` only; `areas` / `area` removed | §9, DD-8 |
| Gate | Baseline = seed migration; inserts must set `section_id` by code; section `UPDATE`s fail; codes checked | §7.4, DD-9 |
| Filter bar | Section chips, effect chips, switch, summary, empty state, expand/collapse all, sticky, URL fragment | §8, DD-10 |

## 3. Architecture Overview

```mermaid
flowchart LR
  subgraph Web[marlo-web]
    PA[CrpParametersAction<br/>marloParameters.do] -->|findAll once| PSM
    PA -->|reassignSection per changed key| PM
    SA[SpecificitySectionsAction<br/>specificitySections.do] --> V[SpecificitySectionValidator]
    SA --> PSM
    FTL1[marloParameters.ftl + .js] --- PA
    FTL2[specificitySections.ftl + .js] --- SA
    J[(specificity-metadata.json<br/>effects only)] --> PA
  end
  subgraph Data[marlo-data]
    PSM[ParameterSectionManager] --> PSD[ParameterSectionDAO]
    PM[ParameterManager] --> PD[ParameterDAO]
    PSM --> HD[ParameterSectionHistoryDAO]
    PM --> HD
  end
  PSD --> T1[(parameter_sections)]
  PD --> T2[(parameters.section_id)]
  HD --> T3[(parameter_section_history)]
```

Untouched: `hasSpecificities` and its session-filling path (P-8), `custom_parameters` writes in
`CrpParametersAction.save()` (P-6), and the Settings and Roles tabs.

## 4. Extended Directory Structure

| Path | Change |
|---|---|
| `marlo-web/src/main/resources/database/migrations/V2_6_0_<ts>__CreateParameterSections.sql` | **New.** DDL: two tables, column, FK, index |
| `marlo-web/src/main/resources/database/migrations/V2_6_0_<ts>__SeedParameterSections.sql` | **New.** DML: 12 sections + backfill from the JSON at `32ecfac691` |
| `marlo-data/src/main/java/.../data/model/ParameterSection.java`, `ParameterSectionHistory.java` | **New** entities |
| `marlo-data/src/main/resources/xmls/ParameterSections.hbm.xml`, `ParameterSectionHistories.hbm.xml` | **New** mappings |
| `marlo-data/src/main/resources/hibernate.cfg.xml` | Register both mappings (P-13) |
| `marlo-data/src/main/java/.../model/Parameter.java`, `xmls/Parameters.hbm.xml` | Add `section` many-to-one |
| `marlo-data/src/main/java/.../dao/{ParameterSectionDAO,ParameterSectionHistoryDAO}` + `mysql/` impls | **New** |
| `marlo-data/src/main/java/.../dao/ParameterDAO.java`, `mysql/ParameterMySQLDAO.java` | Add `findAllByKey(key)` |
| `marlo-data/src/main/java/.../manager/{ParameterSectionManager}` + impl | **New**, `@Transactional` writes |
| `marlo-data/src/main/java/.../manager/ParameterManager.java` + impl | Add `reassignSection` |
| `marlo-web/src/main/java/.../action/superadmin/SpecificitySectionsAction.java` | **New** |
| `marlo-web/src/main/java/.../validation/superadmin/SpecificitySectionValidator.java` | **New** (package per existing validators; exact package settled in T05) |
| `marlo-web/src/main/java/.../action/superadmin/CrpParametersAction.java` | Groups from DB; `sectionAssignments`; reassignment in `save()` |
| `marlo-web/src/main/java/.../utils/specificity/SpecificityMetadata*.java` | Drop area; keep effects and previews |
| `marlo-web/src/main/resources/struts-superadmin.xml` | New action mapping |
| `marlo-web/src/main/webapp/WEB-INF/global/views/superadmin/specificitySections.ftl` | **New** |
| `marlo-web/src/main/webapp/WEB-INF/global/views/superadmin/marloParameters.ftl` | Groups, row section select, filter bar |
| `marlo-web/src/main/webapp/WEB-INF/global/views/superadmin/menu-superadmin.ftl` | Menu entry in both branches (P-12) |
| `marlo-web/src/main/webapp/global/js/superadmin/{marloParameters.js, specificitySections.js}` | Filter state + hash; sections list editing (new) |
| `marlo-web/src/main/webapp/global/css/superadmin/superadmin.css` | Chips, switch, sticky bar, sections screen |
| `marlo-web/src/main/resources/global.properties` | New screen keys; `marloParameters.area.*` retired (D2) |
| `marlo-web/src/main/resources/specificities/specificity-metadata.json` | Drop `areas` and `area` |
| `marlo-web/src/test/java/.../utils/specificity/*` | Gate + metadata tests updated |
| `marlo-web/src/test/java/...` | New: validator test, sections FTL parse test, manager reassign test |
| `docs/specs/domain/parameters/agent-context.md` | Amended (OPS-003) |

## 5. Data Model

### 5.1 `parameter_sections` (DA-001, DA-006)

| Column | Type | Rule |
|---|---|---|
| `id` | bigint PK auto | — |
| `code` | varchar(50) NOT NULL, **unique** | `^[a-z][a-zA-Z0-9]{1,49}$`. Unique case-insensitively, because the table collation `utf8mb4_0900_ai_ci` makes the unique index case-insensitive; the validator checks the same first, so the index never surfaces as a 500. Reserved: `other`, `none`, `mixed` (X-1). Immutable after insert, enforced in the action and manager, not the DB |
| `name` | varchar(100) NOT NULL | Trimmed. Unique case-insensitively against stored and posted rows (validator; no DB index) |
| `description` | text NULL | — |
| `sort_order` | int NOT NULL | Display order; rewritten 1..n on each catalog save |
| `is_active` | tinyint(1) NOT NULL default 1 | Deactivation only (D5) |
| `active_since` | timestamp NULL DEFAULT CURRENT_TIMESTAMP | Auditable base, precedent `value_chains` |
| `created_by`, `modified_by` | bigint NULL, FK `users` | **NULL allowed** so the seed assumes no user row (P-14). Filled on later writes by `AuditColumnHibernateListener` (P-22) |
| `modification_justification` | text NULL | Auditable base |

**hbm nullability (W-8).** `ParameterSections.hbm.xml` maps `created_by`, `modified_by`, `active_since` and
`modification_justification` **without** `not-null`, unlike `LocElementTypes.hbm.xml:55-64`. A copied
`not-null` would make Hibernate refuse to update a seeded section whose `created_by` is NULL.

Engine, charset and constraint names follow `V2_6_0_20261022_0058__CreateInnovationValueChains.sql:12-29`
(`<table>_pk`, `<table>_<col>_fk`, InnoDB utf8mb4).

### 5.2 `parameters.section_id`

Nullable bigint, FK → `parameter_sections.id` `ON DELETE RESTRICT` (no hard delete; D5), indexed.
`NULL` = *Other*. Mapped on `Parameter` as a lazy `many-to-one section`.

### 5.3 `parameter_section_history` (OPS-001, OPS-002)

| Column | Content |
|---|---|
| `id` | PK |
| `event` | `SECTION_CREATED`, `SECTION_RENAMED`, `SECTION_DESCRIPTION_CHANGED`, `CATALOG_REORDERED`, `SECTION_ACTIVATED`, `SECTION_DEACTIVATED`, `KEY_REASSIGNED` |
| `section_id` | FK, NULL for a reassignment to *Other* |
| `parameter_key` | Stored key (reassignments only) |
| `old_value`, `new_value` | Old/new name, description, order, or old/new section **code** (`none` for no section, R-2) |
| `user_id` | FK `users`, NOT NULL (always the acting Super Admin) |
| `created_at` | timestamp, NOT NULL |

Insert-only: no update or delete path exists in code.

| Event | `section_id` | `old_value` → `new_value` |
|---|---|---|
| `SECTION_CREATED` | the new section | empty → `code|name` |
| `SECTION_RENAMED` | the section | old name → new name |
| `SECTION_DESCRIPTION_CHANGED` | the section | old → new description |
| `CATALOG_REORDERED` | NULL | old code order → new code order (comma-separated). One row per save that changes the order, not one per shifted section (I-6) |
| `SECTION_ACTIVATED` / `SECTION_DEACTIVATED` | the section | `0` → `1` / `1` → `0` |
| `KEY_REASSIGNED` | new section, or NULL for none | old code (`none`, or `mixed` when rows disagreed) → new code (`none` for *Other*) |

`none` and `mixed` cannot be section codes (X-1), so the history stays unambiguous.

### 5.4 Seed and backfill (DA-002, DA-003)

- **Two files.** The DDL file uses `CREATE TABLE IF NOT EXISTS`. The column, FK and index are each guarded
  by an `information_schema` check, because MySQL has no `ADD COLUMN IF NOT EXISTS`.
- **The DML file:**
  - inserts the 12 sections with `INSERT … SELECT v.code, v.name, v.sort_order FROM (SELECT '<code>' AS code, …) v
    WHERE NOT EXISTS (code)`, a derived table as in the precedent (I-5), in the JSON order of
    `32ecfac691` (`specificity-metadata.json:2-5`): projects, deliverables, innovations, oicrs,
    fundingSources, impactPathway, feedback, home, login, emails, reports, system;
  - names them in English (D2), each equal to today's label `marloParameters.area.<code>` at
    `global.properties:2505-2516` (I-2), so the visible group names do not change;
  - for each section, runs one `UPDATE parameters p JOIN parameter_sections s ON s.code = '<code>' SET
    p.section_id = s.id WHERE p.category = 2 AND p.key IN (<keys from the JSON>) AND p.section_id IS NULL`.
- **Idempotence:** a second run changes nothing, because of `NOT EXISTS` and `IS NULL`. No numeric id
  appears in either file.
- **Forks:** a key absent from a fork's database simply matches no row.
- **Verification:** the key lists are generated from the JSON at `32ecfac691`, and T02 verifies they cover
  all 87 JSON entries.

## 6. API Design

No REST change. Struts surface:

| Action | Mapping | Stack | Methods |
|---|---|---|---|
| `marloParameters` (existing) | unchanged (`struts-superadmin.xml:101-111`) | `superAdminStack` | `prepare`, `save` (extended) |
| `specificitySections` (new) | `superadmin/specificitySections.do`; `input` → new FTL; `success` → redirectAction to itself with `edit=true` | `superAdminStack` (`struts.xml:444-454`) | `prepare`, `validate` (guarded by `save`), `save` |

## 7. Backend Module Design

### 7.1 `CrpParametersAction` (FN-002, FN-003, FN-008…010, NF-001)

- **`prepare()`**:
  - loads the **whole** catalog once with `ParameterSectionManager.findAll()` (active and inactive, ordered
    by `sort_order`), **before** `parameterManager.findAll()` (`CrpParametersAction.java:160`). That is the one
    added query (NF-001), and every section is already in the session when rows are walked (P-16, W-5);
  - builds `sectionGroups`: the active sections in order, then *Other*. The row select lists the active sections
    plus the row's own inactive section as a disabled option;
  - computes each row's group from `parameter.getSection()`, reading only the proxy id. An id that is not
    active maps to *Other* (FN-003).
- **`sectionAssignments`** is a `Map<String,String>`, stored key → section id or empty string. Only keys the
  JS marked changed are posted (DD-5).
- **`save()`**:
  - keeps today's `custom_parameters` loop unchanged (P-6);
  - when `canAccessSuperAdmin()`, then for each posted entry:
    - reads the value: null or blank → none; non-numeric → skipped (I-4);
    - verifies the key is a specificity (category 2);
    - verifies the target is none or an active section id;
    - calls `parameterManager.reassignSection(key, sectionId, currentUser)`;
  - skips an entry that fails a check, logs the key at WARN (null-safe), and continues. All checks run
    **before** any reassignment write.
- **Failure atomicity (W-1).** A runtime exception inside a reassignment marks the request transaction
  rollback-only. The **whole Save** (values and reassignments) then rolls back, and the standard error page
  shows. This is the intended behaviour, because a Save is one unit; no partial commit is attempted.
  Validation failures never reach a write, so they never roll anything back.
- **Without Super Admin rights**, `save()` already writes nothing (SEC-001). The `superAdminStack` rejects
  the request before that.

### 7.2 Managers

| Method | Behaviour |
|---|---|
| `ParameterManager.reassignSection(key, sectionId, user)` | `@Transactional`. Loads all rows of the key with the new `findAllByKey`, which filters `category = 2` (I-1). If every row already has the target, it returns without writing. Otherwise it sets `section` on each loaded entity and saves it through the session, which keeps the read-write second-level cache coherent (P-5). It writes one `KEY_REASSIGNED` history row with the old code and the new code. A key whose rows disagree is unified, and its history row records the old value `mixed`. That covers DA-004 repair |
| `ParameterSectionManager.findAll()` | Ordered by `sort_order`, all sections (the screen needs the inactive ones too) |
| `ParameterSectionManager.saveCatalog(List<ParameterSection> posted, User user)` | `@Transactional`. **Creates** rows with a null id as new entities, copying only code, name, description and active, with order from the position (I-1). **Updates** rows with an id by loading from the DB and copying name, description, active and order — the code is never copied (FN-005). **Never deletes** an unposted row (P-11, D5). Writes history per the §5.3 event table: one row per changed name, description or active flag, and **one** `CATALOG_REORDERED` row per save when any order changed (R-3B) |

`ParameterSection` extends `MarloAuditableEntity`, so `AuditColumnHibernateListener` fills `createdBy`,
`activeSince` and `modifiedBy` from the audit-context user (P-22). It does **not** implement `IAuditLog`, and
its DAO uses only the plain `saveEntity` / `update`, never the audited overload (W-2). That overload needs a
phase, and without one it fails at `HibernateAuditLogListener.java:188`. The history table holds the trail
(DD-3).

### 7.3 `SpecificitySectionsAction` + `SpecificitySectionValidator` (FN-004…006, DA-006, SEC-001/002)

- **`prepare()`:** on GET, loads `sections`. On POST, leaves the list empty so params refill it (the
  `CustomLocationsAdminAction.java:59-72` pattern).
- **`validate()`:** runs only when `save` is set and calls the validator:
  - each new row's code matches the pattern, is not reserved (`other`, `none`, `mixed`), and is unique
    case-insensitively against the DB and against the other posted rows;
  - each name is trimmed, non-empty, ≤ 100 characters, and unique case-insensitively against the stored
    sections (excluding the same id) and the posted rows (I-3);
  - no posted id is unknown.

  Errors become field errors under i18n keys, and nothing persists.
- **`save()`:** checks `canAccessSuperAdmin()`, then calls `saveCatalog` with the list in posted order,
  which becomes `sort_order`.
- **Output escaping (SEC-002, C-1).** Struts 6.8 runs every view under FreeMarker's HTML output format with
  auto-escaping (P-21, corrected 2026-12-15), so every interpolation of a section name or description is escaped
  by FreeMarker in text and in attribute contexts (`value=`, `title=`, `data-*`, `<option>`), and `?html` is a
  parse error there. No such interpolation may opt out (`?no_esc`, `noautoesc`, a changed `output_format`). That
  applies to both screens, the row select, the chips and the group headings. A template test in T06 and T07
  verifies it.

### 7.4 Gate (MIG-001…005)

| Rule | Scanner change (`SpecificityMigrationScanner`) |
|---|---|
| Baseline | `BASELINE` becomes the **seed** file name. Gated files are those strictly after it (`gatedFiles`, :509), so the seed's own backfill `UPDATE`s are never scanned (MIG-002 exception). A new assertion lists the only files allowed between the old baseline `V2_6_0_20261130_1534` and the seed (the DDL file and the seed). A migration merged from staging into that window fails the test instead of going ungated (I-8). The real-run test `realRunCanFailWhenAKeyIsMissingFromTheMetadata` (`SpecificityMetadataGateTest.java:103-112`), which gates from an older file and would gate the seed, is rewritten to use a fixture folder (W-6) |
| MIG-001 | `scanInsert` (:324): a category-2 insert must list `section_id`, and its value must be a scalar sub-select `(SELECT … FROM parameter_sections … WHERE … code = '<literal>')`. Each code is recorded per key. A numeric literal fails as "section by id". A missing column fails as "no section". Any other expression fails closed as unreadable (FN-002 posture) |
| MIG-002 | `scanUpdate` (:385-409): an `UPDATE` on `parameters` whose `SET` names `section_id` (`=` or `:=`) fails. Hidden writes (:458) already fail closed |
| MIG-003 | A pre-pass over **all** migrations collects each code created by `INSERT INTO parameter_sections` together with its file version and statement position. That needs a new parse path, because `scanInsert` returns early for other tables (`:333`). It finds the `code` column in the column list and takes the literal at that position from `VALUES` or from the `SELECT` (derived-table) row. An unreadable statement fails closed. A code used in MIG-001 is valid only if it was created in an earlier-versioned file or earlier in the same file (S-1) |
| MIG-004 | `gate` (:523-567) changes signature from a key set to the declared key → effects map plus the allowed effects. The loader exposes declared effects, unknown values included (W-6). The key-present check stays; the entry must declare an `effects` array whose values are all allowed. The message no longer mentions an area (:560) |
| MIG-005 | Existing pass/fail-closed fixtures stay. Each failure message names the file and key, and gives the fix |

### 7.5 Error handling

| Failure | Behaviour |
|---|---|
| Catalog query fails in `prepare()` | It propagates, as any other `prepare()` load does today (`parameterManager.findAll()`). The screen errors rather than silently regrouping |
| JSON missing or unreadable | Unchanged from CHG-SPECPREV-001 FN-007: no chips, one logged error. Grouping is unaffected, because it now comes from the DB |
| Invalid reassignment entry | Skipped, logged at WARN with the key only (null-safe), and the save continues |
| Validator errors on the sections screen | The `input` result re-renders the posted rows with field errors |

## 8. Frontend / UX Component Architecture

**Design route.** `impeccable-bridge`. Page mode: admin data screen (dense, task-led), following the
existing superadmin look (`superadmin.css`, tokens per `docs/ux-ui/design.md`). No mockup by owner decision.
The environment class and engine state are recorded by the UI tasks (T08, T09) per `design-routing.md`.

### 8.1 Specificities tab (`marloParameters.ftl` / `.js`)

| Component | Markup / behaviour |
|---|---|
| Filter bar | `div.spec-filterbar`, `position: sticky` under the page header. The offset comes from the measured header height at T09 (P-17). Holds the search (existing), the section chips, the effect chips, the switch, and expand/collapse |
| Section chips | `button.spec-chip[data-section][aria-pressed]` with a count badge, plus "All sections". Multi-select; OR within the group |
| Effect chips | Same component, `data-effect`. Replaces the checkboxes |
| Only enabled | `button[role=switch][aria-checked]` |
| Summary | `div[aria-live=polite]` listing active filters + "Clear all" button; hidden when no filter is active |
| Empty state | A message block shown when zero rows match |
| Groups | `section.spec-group[data-section=<code or other>]`. Toggle and counts as today; "Expand all" and "Collapse all" act on all groups of the pane |
| Row section select | `select.spec-section-select[data-key]` lists active sections + "None (Other)". A key in an inactive section shows that section as a disabled "(inactive)" option. On change, the JS mirrors the value to every select with the same `data-key` in the page (P-7), writes or updates one hidden `sectionAssignments['<key>']` input, and marks the row changed. Moving the row between groups happens only after save and reload |
| State | One state object per Global Unit pane: `{sections, effects, onlyEnabled, q}`. `applyParameterFilters` (:85) is extended. Filtering stays show/hide only (DA-005) |
| URL fragment | `#sf-<globalUnitId>=s:<codes>;e:<effects>;on:1;q:<encoded>`, one entry per pane, joined by `&`. On load, each pane's state is restored and unknown codes are dropped. Writes use `history.replaceState`, so no history entries pile up |

### 8.2 Sections screen (`specificitySections.ftl` / `.js`)

- The layout comes from `marloLocations.ftl`: the superadmin menu, then a form with a table.
- Columns: order handle (up/down buttons, keyboard-operable), code (read-only after create), name,
  description, an active switch.
- "Add section" appends an empty row. There is no delete control.
- The row index is recomputed on reorder and before submit (the `updateIndexes` pattern, `marloLocations.js:53`).
- Menu entry "Specificity sections" next to "PTF Parameters" in both branches of `menu-superadmin.ftl`.

### 8.3 i18n

- New keys under `marloParameters.filter.*`, `marloParameters.section.*` (None/Other/inactive/select label),
  `specificitySections.*`, and the menu label `menu.superadmin.specificitySections` (I-7).
- The 13 `marloParameters.area.*` keys (`global.properties:2505-2517`) are removed in T03 (with the
  `SpecificityMetadataTest` rewrite, R-1), after T02 copies their values into the seeded names. The *Other* label moves
  to `marloParameters.section.other`.
- Apostrophes are doubled (`marlo-verify` i18n gate).

## 9. Shared Contracts or Package Extensions

- `SpecificityMetadata` loses `areas`, `areaOf`, `Declaration.area` and `unknownAreaKeys`, and keeps
  effects, the preview pairs and the WARN for keys without an entry.
- The JSON contract becomes `{ "effects": [...], "specificities": { key: { "effects": [...] } } }`.
  Consumers of the removed area (§11 P-15) are all in this change's scope.

## 10. Design Decisions

| ID | Decision | Rejected | Req | Note |
|---|---|---|---|---|
| DD-1 | Catalog table + nullable `parameters.section_id` FK (proposal option A) | Key-level link table (no FK target for `key`, extra join); JSON + DB override (two sources) | FN-001, DA-001 | Per-key consistency kept by the manager (DD-4) |
| DD-2 | Section name shown as stored; seeded names in English | i18n label per code (rename becomes a no-op) | FN-007, UI-001 | Requirements D2 |
| DD-3 | Dedicated insert-only `parameter_section_history` | `auditlog` through the listener: catalog updates are not audited unless phased or listed, and `id_phase` is NOT NULL (P-2). Changing the shared listener puts every audited entity at risk | OPS-001, OPS-002 | Answers requirements Q1 |
| DD-4 | Reassignment updates each loaded `Parameter` entity in one `@Transactional` method | HQL bulk update: it cannot read the old code per row or unify a mixed key in the same pass. Relying on the request filter's transaction is the trap in P-4 | FN-009, DA-004 | ≤ 5 rows per key (P-3). The cache argument is weak, because every request evicts all regions (P-5, I-9) |
| DD-5 | Reassignments posted in a separate `sectionAssignments` map, only for changed keys, mirrored across blocks | A field inside `crps[i].parameters[j].parameter` (the same key is posted once per block, so blocks can disagree; and `save()` ignores `parameter.*` except `id`, P-6, so a row-bound section is discarded: the T07 falsifier at T12 observed the reassignment lost, 0 rows changed, because `CrpParametersAction.java:321` replaces each posted `Parameter` with the one read by id. Reason corrected at validation 2026-12-16 (R2); the earlier text said "the last one wins") | FN-008, FN-010 | — |
| DD-6 | New list screen modelled on `customLocations`, but never deleting unposted rows, and with a Validator | Copying `deleteRemovedLocElementTypes` (P-11); editing sections inline on the Parameters screen (crowds an already dense form) | FN-004…006 | **Reversion challenge:** not a reversion; nothing shipped is removed |
| DD-7 | Groups computed in the action from one catalog query, reading proxy ids only | FTL-side lookup per row | NF-001 | P-16 settled at T07 by counting queries |
| DD-8 | JSON keeps effects; area removed | Keep area as a fallback (two sources again) | MIG-004, D1 | **Reversion challenge (Step 2.3):** "what does removing area break?" (1) the FTL `areaOrder` loop: replaced in T07/T08; the 13 i18n keys: retired in T03 with the test rewrite (R-1). (2) `SpecificityMetadataTest` area assertions: rewritten in T03. (3) FN-007 degradation: grouping no longer depends on the JSON, so a broken JSON now costs only chips. Nothing left unaddressed |
| DD-9 | Gate baseline moves to the seed file; `section_id` by code required; section `UPDATE`s fail; codes collected from all migrations | Keeping the old baseline and exempting the seed (the exemption list is for exceptions, not for the mechanism) | MIG-001…005 | **Reversion challenge:** moving the baseline drops nothing, because no migration lies between the old baseline `V2_6_0_20261130_1534` and the seed (§11 P-10, latest file is the old baseline) |
| DD-10 | Chips with `aria-pressed`, a switch, an `aria-live` summary, sticky bar, `replaceState` fragment | Keep checkboxes (no section filter, weak state); `localStorage` (not shareable, survives across admins on a shared machine) | FN-011…017, UI-002 | **Reversion challenge:** replacing the effect checkboxes removes their native checkbox semantics; the chips restore them with `aria-pressed` and Space/Enter. Nothing else depends on `.spec-filter-effect` outside `marloParameters.js` (P-15 grep) |

## 11. Premise Ledger

Verified 22 · UNVERIFIED 3 (High 1, Low 2). *(Round 1: P-4 and P-12 citations corrected, P-20 verified, P-21…P-25 added.)*
Blast-radius triggers fired:
- `live-path` — the Save action;
- `shared-state` — one `Parameter` row rendered in several Global Unit blocks, plus the second-level cache;
- `consumer` — the JSON `area` contract, the `.spec-filter-*` hooks, `parameters` columns and the gate message.

| # | Claim | Class | Citation (as run) | Verified at | If false | Settled by |
|---|---|---|---|---|---|---|
| P-1 | Area grouping today comes from the JSON through `SpecificityMetadataLoader`, used in `CrpParametersAction` | location | `CrpParametersAction.java:99-101`; `specificity-metadata.json:2-5` | 32ecfac691 | DD-7/DD-8 target the wrong source — High | — |
| P-2 | `auditlog` cannot record a catalog update. The listener queues updates only for phased entities or a fixed class list, and `auditlog.id_phase` is NOT NULL | existence | `HibernateAuditLogListener.java:551-553`, `:110,146,188`; `Auditlog.hbm.xml:36-37` (scout, as run) | 32ecfac691 | DD-3 unnecessary — Low | — |
| P-3 | A key has up to 5 rows (one per unit type): 266 rows, 87 keys, 5 types | data-env | `SELECT count(*), count(DISTINCT key), count(DISTINCT global_unit_type_id) FROM parameters WHERE category=2` on `zz_specprev` → 266 / 87 / 5 | 32ecfac691 | DD-4 per-key loop changes — High | — |
| P-4 | `saveParameter` is not `@Transactional`; the request filter opens one transaction per request | existence | `ParameterManagerImpl.java:77-81` (only `:47` annotated); `MARLOCustomPersistFilter.java:115` (`beginTransaction`), `:122` (`commit`). *Corrected in judgment round 1 (C-2): the earlier `:48,109` was Javadoc and the audit-context push* | 32ecfac691 | DD-4 annotation moot; W-1 atomicity reasoning changes — Low | — |
| P-5 | `Parameter` has a read-write second-level cache, and every request evicts all cache regions | data-env | `Parameters.hbm.xml:6-7` (`<cache usage="read-write"/>`); `MARLOCustomPersistFilter.java:111-114` (`cache.evictAllRegions()`) | 32ecfac691 | None now: DD-4 no longer rests on the cache — Low | — |
| P-6 | Save posts `crps[i].parameters[j]` with full-list `j`. `prepare()` clears lists on POST, and `save()` reads only `parameter.id` and `value` | live-path | Chain: `marloParameters.do` (`struts-superadmin.xml:101-111`) → `superAdminStack` (`struts.xml:444-454`, params after prepare) → `CrpParametersAction.prepare()` `:180-186` → `save()` `:191-242` (`:212-228` uses only `parameter.id` and `value`); fields at `marloParameters.ftl:199-201,264-268`; index note `:88-92` | 32ecfac691 | DD-5 binding choice changes — High | — |
| P-7 | The same `Parameter` row renders in every Global Unit block of the same unit type | shared-state | Siblings: each block's list is built from `parameterManager.findAll()` filtered by `globalUnitType` (`CrpParametersAction.java:160-165`). Readers of a row's section: the group placement (FTL `:94-98` today, `areaByIndex`), the row select (new), and the group counts (`marloParameters.js:123-139`) | 32ecfac691 | DD-5 mirroring unnecessary — High | — |
| P-8 | `hasSpecificities` reads session values filled from `custom_parameters` by key, never `parameters.section_id` | location | `BaseAction.java:6298-6305`, `:5748-5756`; `LoginAction.java:455-460` | 32ecfac691 | NF-002 at risk — High | — |
| P-9 | No production code selects `*` from `parameters`; native SQL lists columns | consumer | `grep -rniE "from parameters" --include='*.java' --include='*.xml' marlo-web/src/main marlo-data/src/main` → 3 hits, all comments (`BaseStudySummaryData.java:1084,2114`, `ReportingSummaryAction.java:2705`); explicit columns in `OtpChallengeMySQLDAO.java:78-83`, `RoleMySQLDAO.java:53` (scout) | 32ecfac691 | A new column breaks a reader — High | — |
| P-10 | The gate baseline is `V2_6_0_20261130_1534__CreateOicrAlignmentSpecificities.sql`, which is the latest migration. `scanUpdate` flags only `category` and `key`; `gate` checks only that the key is present | location | `SpecificityMetadataGateTest.java:49,52`; `SpecificityMigrationScanner.java:385-409,523-567,560`; `ls migrations \| tail -1` → that file | 32ecfac691 | DD-9 baseline move drops migrations — High | — |
| P-11 | `CustomLocationsAdminAction` deletes rows that were not posted | existence | `CustomLocationsAdminAction.java:87-103` | 32ecfac691 | DD-6 warning moot — Low | — |
| P-12 | The superadmin menu has two branches (non-AICCRA, AICCRA), each with a `parameters` tool item | location | `menu-superadmin.ftl:20` and `:32` (`'slug': 'parameters'` in `toolItems`). *Corrected in judgment round 1: the earlier `:24-26` / `:36-42` are the `managers` arrays* | 32ecfac691 | Entry missing in one program — Low | — |
| P-13 | hbm files are registered in `hibernate.cfg.xml` | location | `marlo-data/src/main/resources/hibernate.cfg.xml:141` (Parameters); loaded in `MarloDatabaseConfiguration.java:126` | 32ecfac691 | Entity unmapped at boot — Low | — |
| P-14 | Precedent catalog tables allow NULL `created_by` | data-env | `V2_6_0_20261022_0058__CreateInnovationValueChains.sql:20` (`created_by bigint(20) NULL`) | 32ecfac691 | Seed needs a user id (assumed row) — Low | — |
| P-15 | Consumers of the JSON area are confined to the specificity files | consumer | `grep -rnE "areaOrder\|areaByIndex\|getArea\|areaOf\|data-area\|DeclaredArea\|\.area\.\|\"area\"\|spec-group" --include='*.java' --include='*.ftl' --include='*.js' --include='*.json' --include='*.properties' --include='*.css' marlo-web/src`. Relevant hits: `SpecificityMetadata.java` (4), `SpecificityMetadataLoader.java` (1), `global.properties` (13), `specificity-metadata.json` (87), `marloParameters.ftl` (12), `superadmin.css` (8), `marloParameters.js` (4), `SpecificityMetadataTest.java` (12). The other hits (powb, center, innovations, vendor JS) are a different "area" | 32ecfac691 | An out-of-scope reader breaks — High | — |
| P-16 | Reading `parameter.getSection().getId()` issues no query, because the identifier getter does not initialise a proxy and every section is already in the session (loaded first, §7.1) | data-env | UNVERIFIED — confirm at source before relying on it (both judges: not refuted, not re-run) | — | DD-7 adds N queries (NF-001) — Low | T07: count catalog/section queries on one cold load (Hibernate SQL log) |
| P-17 | A sticky bar under the MARLO header needs a measured top offset | data-env | Live measurement 2026-12-15 (Chrome, same-origin iframes at exactly 1366×768 and 1024×768): `HEADER.clearfix` is `position: static` (121 px) and scrolls away; no fixed/sticky product header; no overflow ancestor; bar `getBoundingClientRect().top` = 0 after scrolling to the last group at both widths → offset 0 | 7ddab9576f | Bar overlaps or hides under the header — Low | settled at T09 (Leader) |
| P-18 | `INSERT … SELECT … WHERE NOT EXISTS` is the 2026 specificity insert shape the gate parses | location | `V2_6_0_20261130_1534__CreateOicrAlignmentSpecificities.sql:22-33` (scout) | 32ecfac691 | MIG-001 parsing targets the wrong shape — High | — |
| P-19 | The JSON lists 87 keys and 12 areas | data-env | `python3 -c` over the JSON → 87 keys in `specificities`; `areas` list length 12 | 32ecfac691 | Seed coverage wrong — High | — |
| P-20 | The history's `user_id` is the acting session user, always present on a Super Admin request | other | `BaseAction.java:3150-3161` (`getCurrentUser()` reads `SESSION_USER`, may return null); `struts.xml:447` (`requireUser` is in `superAdminStack`, so the action never runs without one) | 32ecfac691 | `user_id` NOT NULL fails — Low | — |
| P-21 | Views render under FreeMarker's HTML output format with auto-escaping (Struts 6.8); `?html` is a parse error there. *(Corrected 2026-12-15, T06 pivot — the original claim "no output format or auto-escaping; escaping is explicit `?html`" was refuted.)* | existence | `MarloParametersTemplateParseTest.java:62-63` (auto-escaping policy + `HTMLOutputFormat`), `:90-95` (`?html` rejected as the application does); `crp/views/home/dashboard.ftl:212-214` (comment: Struts 6.8 auto-escaping, `?html` a parse error); `marlo-parent/pom.xml:25` `struts2.version` 6.8.0 | 9ffc03f6a8 | SEC-002 mechanism changes — High | — |
| P-22 | `AuditColumnHibernateListener` fills `createdBy`, `activeSince` and `active` on insert, and `modifiedBy` on update, for every `MarloAuditableEntity` | location | `AuditColumnHibernateListener.java:41` (class), `:75-102` (pre-insert), `:141` (`modifiedBy` on update) | 32ecfac691 | Audit columns stay empty — Low | — |
| P-23 | Struts 6.8.0 binds `sectionAssignments['<key>']` into a `Map<String,String>` on the action, for every stored key (all `\w+`, ≤ 61 chars in the JSON) | data-env | UNVERIFIED — confirm at source before relying on it (`marlo-parent/pom.xml:25` = 6.8.0; binding not run) | — | DD-5 needs another post shape — High | T07 first step: post one assignment and read the bound map |
| P-24 | Boot does not validate hbm mappings against the schema (`hbm2ddl.auto=validate` is commented out) | data-env | `marlo-data/src/main/resources/hibernate.cfg.xml:16-20` | 32ecfac691 | T01 could rely on boot — Low | — |
| P-25 | The gate's real-run test gates from an older file, so it would also gate the seed | consumer | `SpecificityMetadataGateTest.java:103-112` (`older = …20261120_2222`) | 32ecfac691 | T10 breaks the suite — Low | — |

## 12. Budget (Step 2.4)

| Measure | Estimate |
|---|---|
| Tasks | 12 |
| LOC | ≈ 2,750. Production ≈ 1,900 (SQL 200, data layer 450, actions + validator 400, FTL 300, JS 300, CSS 150, JSON/properties 100). Tests ≈ 850: gate 8 cases × ~30 (AC-008 (a)–(f), the valid insert, the seed; KZ-…partner-request-routing-specificity-1), plus validator, manager, metadata and FTL parse |
| Review rounds | 18–24 (≈1.5–2 per task; six `full` tasks: T01, T02, T04, T05, T07, T10) |

Depth **Full** matches. Tally actuals per KZ-…password-login-switch-2.

**Budget amendment 2026-12-15 (owner-approved at the T05 gate):** the LOC tripwire is raised from ≈ 2,750 to
≈ 4,000. Cause: after T05 the spec had used ≈ 2,365 lines with 8 tasks left; SQL (327 vs 200) and the data layer
(813 vs 450) ran ≈ 75 % over their estimates. Tasks and review rounds are unchanged.

**Budget amendment 2 — 2026-12-15 (owner-approved at the T07 gate, tripwire fired at ≈ 4,095):** the LOC tripwire
is raised from ≈ 4,000 to ≈ 6,000, a **firm cap**: if it is crossed again, the run stops for a scope cut (first
candidate: part of T08/T09), never another raise. Cause: T07 took three attempts — the POST-only `save()` guard
and the reserved-word `key` column fix, both real defects, plus four new test classes. Remaining T03, T08–T12 are
estimated at ≈ 1,500–2,000 lines. Tasks and review rounds are unchanged.

## 13. Pending Items For `staging`

- TRD MO-1 (`trd.md:950`): a specificity's change sites gain "its migration assigns `section_id` by code".
  This supersedes the CHG-SPECGATE-001 wording "metadata entry with area".
- `AGENTS.md` Specificity Implementation Guide: the step reads "assign a section by code in the insert; add
  an effects entry in the JSON".
