# Specificity Sections Catalog — Requirements

**Spec ID:** CHG-SPECSECT-001
**Status:** Implemented (validated 2026-12-16)
**Owner:** IBD Team — Kenji Tanaka
**Reviewers:** IBD team lead, Tech lead
**Last Updated:** 2026-12-15
**Related PRD sections:** docs/prd.md §3 (Super Admin persona), §6.4 US-ADM-03
**Related UX/UI Design sections:** docs/ux-ui/design.md §2 item 13 (Super Admin), §4 screen row `superadmin/marloParameters.ftl`
**Related TRD sections:** docs/trd/trd.md §3.7 (specificity tables), §5.3 (specificity gating), MO-1 (`trd.md:950`)
**Companion docs:** docs/specs/domain/parameters/agent-context.md

> **Answer first.** A specificity's section moves from the classpath JSON to a database catalog. Each
> migration that creates a specificity names its section by code, and a Super Admin curates sections and
> moves specificities between them from MARLO, with an audit trail. The Specificities filter bar is rebuilt
> around sections. Effects, previews, values and the value save path stay as they are.

## Document Control

| Field | Value |
|---|---|
| Spec Path | `changes/specificity-sections` |
| Type | Change |
| Deliverable | software |
| AI Agent | no |
| Depth | Full: schema change, seed/backfill migration, new admin write path, audit |
| Approval Mode | gated |
| Status | Approved by the owner 2026-12-15 (Phase 1 gate) |
| Branch | `feature/specificity-previews` (worktree `../MARLO-specificity-previews`), with previews + gate, one QA cycle |
| Source | `proposal.md` (approved 2026-12-15, commit `32ecfac691`) + owner decisions OQ-1…OQ-5 of 2026-12-15 |
| Supersedes | CHG-SPECPREV-001 D1, DA-001, NF-001, FN-001 (area source), CT-001; CHG-SPECGATE-001 FN-001 (area part), FN-003 (UPDATE rule), FN-006 (fix message). Archived texts are not edited; this spec records the supersession (§10) |
| Superseded later on this branch | Recorded at validation (R1); the clauses below keep their original text, which held when this spec closed. By CHG-SPECSIMP-001 (`changes/specificity-tab-simplify`, owner decisions 2026-12-16): FN-003 (effect chips in the row), FN-012, FN-013 and FN-017 (effect parts: effects removed from the tab), MIG-001 (a missing section no longer fails; a numeric id or an unknown code still does), MIG-004 (the JSON and its effects requirement removed), AC-006 (the *Validation* effect step) and AC-008 (a) and (e). The FN-008 control is now the pencil editor. By CHG-SUPREDES-001 (`changes/superadmin-redesign-components`, owner amendment 2026-12-16): UI-003 and the Settings / Roles clause of AC-012 (the whole *PTF Parameters* screen is restyled) |
| Chunking | One spec, three task groups (catalog + migration + gate · admin screens · filter bar). Not split into a family: one branch, one QA cycle, and the groups share `CrpParametersAction`, the FTL and the gate |

## Glossary

| Term | Meaning here |
|---|---|
| Specificity | A `parameters` row with `category = 2` |
| Stored key | `parameters.key` as stored (`crp_has_contact_point`), not the relabelled display key (`system_…`) |
| Section | A catalog entry that groups specificities on the Specificities tab (replaces the JSON "area") |
| Section code | Immutable, unique identifier of a section (`projects`, `fundingSources`) used by migrations |
| Seeded section | One of the 12 sections the seed migration creates from today's JSON areas |
| Reassignment | Moving every row of one stored key to another section, or to none |
| *Other* | The group for specificities with no section or an inactive section |
| Effects | Per-key codes (Screen, Validation, Email, Login, Report) that stay in the classpath JSON |
| Gate | The migration-scanning unit test from CHG-SPECGATE-001 |

## 1. Overview

CHG-SPECPREV-001 grouped the Specificities tab by an "area" read from a JSON file in the WAR. Reviewing the
result live on 2026-12-15, the owner asked for sections to be data instead of code: a catalog in the
database, assigned by each specificity's own migration, curated by a Super Admin, with every change
audited, and a filter bar that lets the admin filter by section.

## 2. Problem Statement

Current behaviour (each claim cited as run, 2026-12-15, at `32ecfac691`):

- The area of each key comes from `marlo-web/src/main/resources/specificities/specificity-metadata.json:2-5`
  (12 areas) and its `specificities` map, loaded by `SpecificityMetadataLoader` in `CrpParametersAction`
  (`CrpParametersAction.java:99-101`).
- Creating a specificity needs the migration and a JSON entry. The gate enforces the pairing
  (`SpecificityMetadataGateTest.java:46`; CHG-SPECGATE-001 FN-001).
- No table holds sections. `parameters` has `id, global_unit_type_id, key, description, format,
  default_value, category` (`SHOW CREATE TABLE parameters` on `zz_specprev`).
- A key repeats per global-unit type: 266 specificity rows, 87 distinct keys, 5 unit types
  (`SELECT count(*), count(DISTINCT key), count(DISTINCT global_unit_type_id) FROM parameters WHERE category = 2`
  on `zz_specprev`).
- The filter bar offers effect checkboxes and "Only enabled" side by side. No section filter exists, and a
  section is reached only by expanding its group (live local instance, `marloParameters.do`, AICCRA_III).
- `Parameter` is not auditable (`Parameter.java:11` extends `MarloBaseEntity`), and
  `ParameterManagerImpl.saveParameter` has no `@Transactional` (`ParameterManagerImpl.java:77-81`).

The pain: sections cannot change without a deploy, a new specificity is described in two places, and the
admin cannot narrow 80+ flags to one section.

## 3. In-Scope Requirements

### Functional: catalog

- **CHG-SPECSECT-001-FN-001** — The system MUST keep a catalog of sections. Each section has a code, a name,
  an optional description, a display order and an active state.
- **CHG-SPECSECT-001-FN-002** — The Specificities tab MUST group rows by their key's section, in catalog
  display order, showing only active sections that have at least one row, with *Other* last.
- **CHG-SPECSECT-001-FN-003** — A specificity with no section, or with an inactive section, MUST appear
  under *Other* with its full row content (key, description, chips, preview, Yes / No).
- **CHG-SPECSECT-001-FN-004** — A Super Admin MUST be able to create a section, giving code, name and an
  optional description. A new section is active and goes last in the order.
- **CHG-SPECSECT-001-FN-005** — A Super Admin MUST be able to rename a section, edit its description,
  change the display order, and deactivate or reactivate it. The code MUST NOT be editable after creation.
- **CHG-SPECSECT-001-FN-006** — Sections MUST NOT be hard-deleted from MARLO. Deactivation is the only removal,
  and it MUST NOT change any specificity's stored section.
- **CHG-SPECSECT-001-FN-007** — The section name MUST be shown as stored, for seeded and admin-created
  sections alike.

### Functional: reassignment

- **CHG-SPECSECT-001-FN-008** — On the Specificities tab, a Super Admin MUST be able to change the section of
  a specificity to any active section, or to none (*Other*).
- **CHG-SPECSECT-001-FN-009** — A reassignment MUST apply to every `parameters` row of that stored key, across
  all global-unit types, so that every Global Unit block shows the key in the same group after reload.
- **CHG-SPECSECT-001-FN-010** — Saving the Parameters screen MUST persist reassignments and value changes in
  the same Save, and a reassignment alone (no value change) MUST persist too.

### Functional: filter bar

- **CHG-SPECSECT-001-FN-011** — The Specificities tab MUST offer one filter chip per displayed section
  (including *Other* when it has rows), each showing its row count, plus an "All sections" chip. Several
  sections MAY be selected at once. "All sections" clears the section selection.
- **CHG-SPECSECT-001-FN-012** — Effect filters MUST be toggle chips. "Only enabled" MUST be a separate switch.
- **CHG-SPECSECT-001-FN-013** — Section filters, effect filters, "Only enabled" and text search MUST combine
  with AND. Within the section filter and within the effect filter, selected values combine with OR.
- **CHG-SPECSECT-001-FN-014** — While any filter or search is active, the tab MUST show a summary of the
  active filters with a "Clear all" action that resets all of them, MUST hide groups with zero visible rows,
  and MUST show an empty-state message when no row matches.
- **CHG-SPECSECT-001-FN-015** — The tab MUST offer "Expand all" and "Collapse all" for its groups.
- **CHG-SPECSECT-001-FN-016** — The filter bar MUST stay visible while the user scrolls the tab's rows.
- **CHG-SPECSECT-001-FN-017** — The filter state (sections, effects, "Only enabled", search text) MUST be
  kept in the page URL fragment, so that reload or a shared link restores it. An unknown section code in the
  fragment MUST be ignored without error.

### Data

- **CHG-SPECSECT-001-DA-001** — The catalog and the specificity-to-section link MUST be added through Flyway
  migrations. The link MUST allow "no section".
- **CHG-SPECSECT-001-DA-002** — A seed migration MUST create the 12 current areas as sections, with today's
  codes and order, and MUST assign every specificity key present in the database to the section the JSON
  gives it at `32ecfac691`. Keys the JSON does not list MUST stay without section.
- **CHG-SPECSECT-001-DA-003** — The seed MUST be idempotent, MUST NOT assume row ids, and MUST succeed on a
  clean database and on fork databases where some keys do not exist.
- **CHG-SPECSECT-001-DA-004** — All rows of one stored key MUST share one section.
- **CHG-SPECSECT-001-DA-005** — Grouping, filtering, collapsing and reassignment controls MUST only hide or
  show elements. Every parameter row MUST stay in the submitted form, and the `custom_parameters` writes of a
  Save MUST equal today's for the same values (carries CHG-SPECPREV-001 DA-002 forward).
- **CHG-SPECSECT-001-DA-006** — Section codes MUST match `^[a-z][a-zA-Z0-9]{1,49}$`, MUST be unique
  case-insensitively (against stored sections and within one save), and MUST NOT be one of the reserved codes
  `other`, `none`, `mixed`, compared case-insensitively (`Other`, `MIXED` refused too; R-4B). Names are required, trimmed, at most 100 characters, and unique among stored and
  posted sections (case-insensitive). *(Amended 2026-12-15, judgment round 1: X-1, I-3.)*

### Migration rules (gate)

- **CHG-SPECSECT-001-MIG-001** — Every gated migration row that inserts a specificity MUST assign its section
  by section code. The gate MUST fail, naming key and file, when the section is missing or is set by id.
- **CHG-SPECSECT-001-MIG-002** — The gate MUST fail when a gated migration changes the section of an
  existing specificity (an `UPDATE` on `parameters` that sets the section), except in the seed migration.
- **CHG-SPECSECT-001-MIG-003** — The gate MUST fail when a migration assigns a section code that is not
  created by an earlier-versioned migration or by an earlier statement of the same file. *(Amended 2026-12-15,
  judgment round 1: S-1 — a code created only later resolves to no section at run time.)*
- **CHG-SPECSECT-001-MIG-004** — The gate MUST keep requiring an effects entry in the JSON for each new
  specificity key, and MUST stop requiring an area.
- **CHG-SPECSECT-001-MIG-005** — The gate's fail-closed and pass rules of CHG-SPECGATE-001 FN-002…FN-005 and
  FN-007 MUST keep holding, except where MIG-002 narrows FN-003. Every failure message MUST say how to fix it.

### Security

- **CHG-SPECSECT-001-SEC-001** — Only Super Admins MUST be able to open the sections screen, change sections,
  or reassign specificities. The server MUST refuse such writes from any other user, whatever the request.
- **CHG-SPECSECT-001-SEC-002** — Section names and descriptions MUST be rendered HTML-escaped, in text and in
  attribute contexts, on every screen that shows them. The escaping comes from FreeMarker's HTML auto-escaping,
  which Struts 6.8 turns on for every view; no interpolation of these values may opt out of it (`?no_esc`,
  `noautoesc`, a changed `output_format`). *(Corrected 2026-12-15, T06 pivot: the earlier sentence "the project has
  no automatic escaping to rely on" was false — P-21 refuted.)*

### Operations / audit

- **CHG-SPECSECT-001-OPS-001** — Every section create, rename, description change, order change and
  activation change MUST leave an audit record with user and time.
- **CHG-SPECSECT-001-OPS-002** — Every reassignment MUST leave an audit record with user, time, stored key,
  old section and new section.
- **CHG-SPECSECT-001-OPS-003** — `docs/specs/domain/parameters/agent-context.md` MUST describe the catalog, the
  migration rule and the screens in the same change (KZ-enhancement--homepage-schedule-1). Changes to
  `AGENTS.md` and TRD MO-1 MUST be recorded as pending items for `staging` (shared files; constitutional).

### UI

- **CHG-SPECSECT-001-UI-001** — Every new screen string MUST come from an i18n key in `global.properties`.
  Section names are catalog data and are exempt (FN-007; Decision Log D2).
- **CHG-SPECSECT-001-UI-002** — Chips MUST be keyboard-operable and expose their pressed state. The switch MUST
  expose its on/off state. Group toggles keep their expanded state. Focus MUST be visible. A result-count
  change MUST be announced to assistive technology.
- **CHG-SPECSECT-001-UI-003** — The Settings and Roles tabs MUST render and behave as on `staging`.
- **CHG-SPECSECT-001-UI-004** — The filter bar and the sections screen MUST stay usable without horizontal
  page overflow at 1366 px and 1024 px viewport widths.

### Non-functional

- **CHG-SPECSECT-001-NF-001** — Loading the Parameters screen MUST add at most one database query for the
  catalog, independent of row count (supersedes CHG-SPECPREV-001 NF-001).
- **CHG-SPECSECT-001-NF-002** — Reading specificity values (`hasSpecificities` and its callers) MUST be
  unaffected: no change to its query path or results.

## 4. Out-of-Scope

- Per-program sections (OQ-1), and sections for Settings or Roles (OQ-3).
- Moving effects or preview images to the database (OQ-2).
- Hard deletion of sections; translation of section names per language.
- Syncing admin-curated sections between environments or forks.
- Editing archived spec files, `AGENTS.md`, or the TRD in this change.
- Jira issue (OQ-5: not yet).

## 5. Personas Affected

- **Super Admin** (primary) — curates sections, moves specificities, filters the tab.
- **Developer / AKILI Implementer** — assigns a section by code in each new specificity migration.

## 6. Acceptance Criteria

**AC-001 (DA-002, FN-002)** — Given `zz_specprev` before and after the seed, when the AICCRA and AICCRA_III
Specificities tabs load, then every key shows under the same group name, in the same group order, as
before the seed.

**AC-002 (DA-003)** — Given (a) a copy of a real database holding the category-2 rows the earlier migrations
wrote, (b) a clean database in the `marlo-migration` sense — the schema without the rows the seed assumes —
and (c) a fork-like copy missing some keys, when the migrations run, then the seed succeeds on each, and on
(a) every row of a listed key gets its section. Run a second time, it changes no row. *(Amended 2026-12-15 at
execute, owner decision D6: a database built from every migration cannot be produced.)*
- BUT it must NOT reference any section or parameter by numeric id.

**AC-003 (FN-004, FN-005, FN-006, DA-006)** — Given the sections screen, when a Super Admin creates
`climateServices` / "Climate services", renames it, moves it to first place and deactivates it, then each
step persists across reload, and the deactivated section's specificities show under *Other* with their
stored section unchanged.
- BUT it must NOT accept a duplicate code (any case, stored or posted), a reserved code (`other`, `none`,
  `mixed`), a duplicate name (any case), an empty name, or a code outside `^[a-z][a-zA-Z0-9]{1,49}$`. Each
  refusal shows a field message and persists nothing.
- AND IT MUST offer no delete action and no way to edit the code.

**AC-004 (FN-008, FN-009, FN-010)** — Given key `crp_lp6_active` in *Projects*, when a Super Admin moves it
to *Reports* in the AICCRA block and saves, then after reload it is under *Reports* in every Global Unit
block, every `parameters` row of that key has the new section, and no `custom_parameters` row changed.
- AND IT MUST persist a reassignment made with no value change, and a value change made in the same Save.

**AC-005 (DA-005) — save parity.** Given a throwaway copy, when the admin filters by one section, collapses
two groups, opens a preview, changes one value and saves, then the `custom_parameters` diff equals the same
save on `staging`: one changed value, the same inserted defaults, and no soft-deleted row.
- BUT it must NOT soft-delete any hidden or collapsed row.
- AND IT MUST be repeated with two Global Unit blocks expanded.

**AC-006 (FN-011…FN-016)** — Given the tab, when the admin selects *Projects* and *Deliverables*, the
*Validation* effect, and types `gender`, then only rows in those sections **and** with Validation **and**
matching `gender` stay visible. Chip counts and group counts update, empty groups hide, the summary lists the
four active filters, and "Clear all" restores everything. A combination with no match shows the empty state.
"Expand all" and "Collapse all" act on every group, and the bar stays visible when scrolling to the last group.

**AC-007 (FN-017)** — Given the filters of AC-006, when the page is reloaded or the URL is opened in a new
tab, then the same filters are active. A fragment naming an unknown section code loads with that code ignored
and no console error.

**AC-008 (MIG-001…MIG-005)** — Given a gated test migration for each case below, when the suite runs, then
the gate fails naming file and key, and says how to fix it. Reverted, it passes:
- (a) a specificity insert with no section;
- (b) a section set by numeric id;
- (c) an `UPDATE` setting the section of an existing key;
- (d) an unknown section code;
- (e) a key with no effects entry;
- (f) a section code created only by a later-versioned migration.

Also: a specificity insert with a valid code and an effects entry passes, and the seed migration passes.

**AC-009 (OPS-001, OPS-002)** — Given the actions of AC-003 and AC-004, when the audit trail is queried, then
each one is present with user and time, and the reassignment shows key, old section and new section.

**AC-010 (SEC-001, SEC-002)** — Given a non-Super-Admin session, when it requests the sections screen or posts
a sections save or a reassignment, then it gets NOT_AUTHORIZED and nothing persists. Given a section named
`<img src=x onerror=alert(1)>`, then every screen shows it as text.

**AC-011 (UI-002, UI-004)** — Given keyboard only, when the admin tabs through the filter bar, then every chip,
the switch, "Clear all" and expand/collapse are reachable and operable, and pressed/on state is exposed. At
1366 px and 1024 px there is no horizontal page overflow.

**AC-012 (UI-003, NF-001, NF-002)** — Given the Settings and Roles tabs, when compared with `staging`, then they
are unchanged. Loading the screen issues one catalog query whatever the row count, and the
`hasSpecificities` query path is unchanged.

## 7. Defect Classes And Their Gates

| Defect class | Gate | Automated? |
|---|---|---|
| Java does not compile / mapping wrong | Clean compile gate + one query through each new or changed mapping on the throwaway copy. Boot proves nothing, because `hbm2ddl` validate is off (design P-24) | Compile yes; mapping queries scripted |
| Checkstyle violation | Checkstyle 8.18 delta vs HEAD | Yes |
| FTL does not parse | FreeMarker parse-only tests (Parameters FTL + new sections FTL) | Yes |
| Seed wrong (regrouping, missing key, id assumption) | AC-001 before/after comparison on `zz_specprev`; AC-002 clean + fork-like runs, twice | Scripted SQL on throwaway copies, evidence committed |
| Gate misses or over-blocks a migration shape | Gate unit tests with one falsifier fixture per AC-008 case | Yes |
| Write silently rolled back (no transaction) | Re-read after save on the live run (AC-003, AC-004) | Scripted DB query at the live check |
| Key split across sections (DA-004) | DB consistency query in the live check + manager test of the per-key update | Partly (query scripted) |
| Row lost on save / `custom_parameters` drift | AC-005 save-parity diff | Scripted browser run at the HITL pause — no harness for this screen |
| Missing audit record | AC-009 audit query | Scripted DB query at the live check |
| Authorization bypass | AC-010 non-admin requests | Scripted HTTP at the live check |
| XSS through a section name | Escape check over every interpolation of a section name or description in the changed FTLs (T06, T07) + AC-010 payload render | Grep check automated; render = live check |
| Filter / count / hash logic wrong | AC-006, AC-007 walkthrough | No JS test harness — human check at the HITL pause |
| Layout overflow, sticky bar broken | AC-011 at 1366 / 1024 px, geometry read | Human / T6 visual review |
| i18n apostrophe or brace dropped | i18n line review | Manual gate |
| Stale CSS / JS | `cache-bust-check.sh` | Yes |

**Accepted risk:** admin curation diverges between environments (proposal R5). No check exists by design.

## 8. Constitutional Compliance Checklist

- [x] Phase replication: not applicable. `parameters` and the catalog are not phased.
- [x] Save validation: the sections save gets `validate()` guarded by save + a Validator (DA-006). The Parameters screen keeps no Validator, as today (`parameters/agent-context.md`); reassignment needs only a membership check, done in `save()`.
- [x] Permissions: the new action declares `superAdminStack`; `save()` checks `canAccessSuperAdmin()` (SEC-001).
- [x] Specificity: no new specificity. The rule for future ones changes (MIG-*).
- [x] Migrations: Flyway, timestamp from the real clock, safe-by-default checklist (`marlo-migration`).
- [x] i18n: screen strings keyed; section names are data (D2).
- [x] License header on every new Java file.
- [x] Code style: Checkstyle delta gate.
- [x] REST: not applicable.
- [x] Audit: deliberate deviation. OPS-001/002 are met by the insert-only `parameter_section_history` table, not by `IAuditLog` / `HibernateAuditLogListener`. The listener audits no catalog update and needs a phase (design DD-3). The catalog's audit columns are filled by `AuditColumnHibernateListener`. *(Amended 2026-12-15, judgment round 1: W-2.)*
- [x] Dependency floors preserved; no new dependency.
- [x] Branching: `feature/specificity-previews`, merge target `staging`.

## 9. Open Questions

- **Q1** — *(Closed 2026-12-15.)* The existing listener cannot record it (design P-2). A dedicated history table
  is used (design DD-3).

## 10. Decision Log

- 2026-12-15 — **D1** Sections move to a database catalog with `parameters` linked to it, assigned by code in
  migrations, curated by Super Admin. Supersedes CHG-SPECPREV-001 D1 and DA-001 — Rationale: one source of
  truth, curation without deploy (owner, proposal approved `32ecfac691`).
- 2026-12-15 — **D2** Section names are catalog data shown as stored, not i18n keys; the `marloParameters.area.*`
  keys from CHG-SPECPREV-001 are retired — Rationale: an i18n label would make rename a no-op for seeded
  sections; MARLO catalogs already show stored names. Exemption to UI i18n recorded here.
- 2026-12-15 — **D3** Global sections, effects in code, Specificities only, audited, no Jira yet (OQ-1…OQ-5, owner).
- 2026-12-15 — **D4** One spec, not a family (Document Control *Chunking*) — Rationale: one branch, one QA
  cycle, shared files.
- 2026-12-15 — **D5** No hard delete; deactivation only (FN-006) — Rationale: an admin's mistake stays reversible
  and audit history keeps its referent.
- 2026-12-15 — **Judgment round 1** (`judgment.md`): DA-006 reserves `other` / `none` / `mixed` and checks codes
  case-insensitively; MIG-003 requires the code to be created earlier; SEC-002 names text and attribute
  contexts; the §8 audit line records the deviation. Closure sweep: `other` / `mixed` / `reserved` and
  `IAuditLog` grepped across the spec folder, and every hit updated in the same round.
- 2026-12-15 — **D6** AC-002's "clean database built from all migrations" is replaced by a real-data copy plus a
  `marlo-migration` clean copy (no assumed rows) — Rationale: a replay from empty breaks inside the never-deployed
  `database/v1` history at `V1_0_0_20160819_0951__Project_types.sql` (`Duplicate column name 'is_regional'`);
  deployed instances baseline at 2.0 and never run `v1`, so no MARLO database is built that way (owner, at T02
  execute; Reviewer FAIL T02 attempt 1). The non-replayable `v1` history is a pre-existing issue, out of scope.
- 2026-12-15 — **Supersession sweep** (KZ-…auth-flow-1): superseded clauses are listed in Document Control
  *Supersedes*. The forward sweep for `area` in the active docs (`parameters/agent-context.md`, metadata
  test, gate messages, FTL i18n keys) is task-owned. Archived specs are history and stay as written.

## 11. Requirement ID Index

| ID | Short name | AC |
|---|---|---|
| FN-001 | Catalog exists | AC-003 |
| FN-002 | Group by section | AC-001 |
| FN-003 | *Other* fallback | AC-003 |
| FN-004 | Create section | AC-003 |
| FN-005 | Edit / reorder / (de)activate, code immutable | AC-003 |
| FN-006 | No hard delete | AC-003 |
| FN-007 | Name shown as stored | AC-001, AC-003 |
| FN-008 | Reassign from row | AC-004 |
| FN-009 | Per-key reassignment | AC-004 |
| FN-010 | Same Save | AC-004 |
| FN-011 | Section chips | AC-006 |
| FN-012 | Effect chips + switch | AC-006 |
| FN-013 | AND / OR combination | AC-006 |
| FN-014 | Summary, clear, empty state | AC-006 |
| FN-015 | Expand / collapse all | AC-006 |
| FN-016 | Sticky bar | AC-006 |
| FN-017 | State in URL fragment | AC-007 |
| DA-001 | Flyway, nullable link | AC-002 |
| DA-002 | Seed reproduces today | AC-001 |
| DA-003 | Seed safe anywhere | AC-002 |
| DA-004 | One section per key | AC-004 |
| DA-005 | Save parity | AC-005 |
| DA-006 | Code / name rules | AC-003 |
| MIG-001…005 | Gate rules | AC-008 |
| SEC-001 | Super Admin only | AC-010 |
| SEC-002 | Escaped output | AC-010 |
| OPS-001 | Catalog audit | AC-009 |
| OPS-002 | Reassignment audit | AC-009 |
| OPS-003 | Docs | review |
| UI-001 | i18n | i18n gate |
| UI-002 | Accessibility | AC-011 |
| UI-003 | Other tabs unchanged | AC-012 |
| UI-004 | No overflow | AC-011 |
| NF-001 | One catalog query | AC-012 |
| NF-002 | Value reads unchanged | AC-012 |
