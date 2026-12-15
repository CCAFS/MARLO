# Specificity Sections Catalog — Execution Log

## Document Control

| Field | Value |
|---|---|
| Spec | CHG-SPECSECT-001 (`changes/specificity-sections`) |
| Branch | `feature/specificity-previews` (worktree `../MARLO-specificity-previews`) |
| Approval Mode | gated |
| Leader | Claude Code session (opus); Implementer `akili-implementer` (sonnet); Reviewer `akili-reviewer` (opus) |
| Started | 2026-12-15 |
| Budget (design §12) | ~2,750 LOC, 12 tasks, 18–24 review rounds |

## Pre-flight (Leader, 2026-12-15)

- **Before-state baseline** → `probes/before-groups.tsv`. Computed as `SpecificityMetadata` does at `32ecfac691`
  (JSON entry, else `other`) over `SELECT DISTINCT key FROM parameters WHERE category = 2` on the local AICCRA
  copy `zz_specprev` (266 rows, 87 keys, 5 unit types). 87 keys: projects 25, deliverables 13, system 9,
  innovations 6, reports 6, fundingSources 5, impactPathway 5, feedback 5, oicrs 4, login 4, emails 3, home 2,
  other 0. Group labels from `global.properties` at `32ecfac691`.
- **Save-parity baseline** → `probes/parity-run1-after.tsv`, `probes/parity-run2-after.tsv`. The pre-change
  build (source = `32ecfac691`) ran on `127.0.0.1:8080`; starting state snapshotted in
  `zz_specprev.zz_parity_cp_start` (1,738 rows, 2 inactive) and restored after each run.
  - Run 1: expand block 0 (AICCRA); Screen effect filter on; collapse innovations + oicrs; open the
    `deliverable_melia_module_active` preview; flip `show_contribution_performance_indicator_deprecated_tab_active`
    false → true; Save. Diff vs start: 1 changed value (id 2333), 0 inserted, 0 removed, 0 soft-deleted.
  - Run 2: the block list is an **accordion** (opening one block closes the other), so "two blocks expanded"
    is run as block 1 opened first, then block 0; same actions. Same diff; full dumps of run 1 and run 2 identical.
  - Observation for T07/T12: AC-005's "two Global Unit blocks expanded" cannot hold simultaneously on this
    screen; the equivalent is both blocks visited before the save.
- Probes scrubbed (no credentials, personal data or home paths).

## Task Execution History

### CHG-SPECSECT-001-T01 — Schema migration, entities, mappings, DAOs — PASS (2026-12-15)

- **Attempts:** 1. Effort high. Skills: `marlo-migration`, `marlo-verify`.
- **Files changed:** `V2_6_0_20261215_1502__CreateParameterSections.sql` (new); `ParameterSection.java`,
  `ParameterSectionHistory.java`, `ParameterSectionDAO.java`, `ParameterSectionHistoryDAO.java`,
  `ParameterSectionMySQLDAO.java`, `ParameterSectionHistoryMySQLDAO.java`, `ParameterSections.hbm.xml`,
  `ParameterSectionHistories.hbm.xml` (new); `Parameter.java`, `Parameters.hbm.xml`, `hibernate.cfg.xml`,
  `ParameterDAO.java`, `ParameterMySQLDAO.java` (modified; CRLF endings kept).
- **Implementer verification:** migration run twice on a full copy of `zz_specprev` and on a zero-row schema
  copy — exit 0 both runs; `CHECKSUM TABLE` of `parameters` (25132494 on the copy), `parameter_sections`,
  `parameter_section_history` unchanged on run 2. Hibernate harness (outside the repo): `from ParameterSection`
  → 0, `from ParameterSectionHistory` → 0, `from Parameter p where p.section is null` → 332; `findAll()` → `[]`;
  `findByCode` case-insensitive; insert/update with NULL `created_by`/`modified_by` OK; duplicate `abc`/`ABC` →
  `ERROR 1062 … parameter_sections_code_uk`. Clean compile 2440 + 1079 files; Checkstyle delta 0; id grep 0;
  `IAuditLog` grep 0.
- **Falsifier reds (observed, greenfield):**
  - guard removed → `ERROR 1060 (42S21) at line 53: Duplicate column name 'section_id'`;
  - `section_idd` in `Parameters.hbm.xml` → boot OK, then
    `Unknown column 'parameter0_.section_idd' in 'field list'`.
- **Evidence re-run (Leader, non-author): VERIFIED.** Clean compile: same counts (2440 / 1079 / 175 test),
  BUILD SUCCESS. Migration twice on a fresh schema + `parameters` copy: checksums identical, `section_id` present.
  Greps 0 / 0. Extra: `SpecificityMetadata*Test` (gate + metadata) 27 tests green with the new migration in the
  scanned window.
- **Reviewer:** parallel lens mode (migration). Reliability/resilience: PASS. Risk/readability: PASS.
- **ADVISORY (recorded, not actioned):** `findAllByKey` not exercised yet (T04/T07 tests should cover 5 rows per
  key and category ≠ 2 exclusion); `ParameterSectionHistory.createdAt = new Date()` is set at construction (set
  it just before save in T04); `ParameterSectionMySQLDAO.save` returns the merged copy on update (T04/T05 must
  use the return value); FK add on `parameters` takes a brief write lock (332 rows — negligible); recovery after a
  failed run is `flyway repair` + re-run (every statement guarded); `category = 2` literal could carry a comment.
- **Not Done / Assumptions (carried verbatim in substance):** the "clean DB" was a zero-row schema dump, not a
  replay of all migrations — accepted for a DDL-only file whose guards read only `information_schema`;
  **T02 must use a real clean DB built from all migrations** (its backfill depends on rows). History columns:
  `event varchar(50)`, `parameter_key varchar(500)`, `old_value`/`new_value text`. `findAllByKey` ordered by `p.id`.
- **Requirements covered:** DA-001; DA-006 (sizes, unique code); OPS-001/002 (table exists); FN-001.
- **Decisions:** Pre-flight checklist ticks in `tasks.md` are Leader bookkeeping, committed with T01.
- **spawns:** implementer 31 calls, 142,813 tokens, ended complete; reviewer A 21 calls, 88,754 tokens, ended
  complete; reviewer B 14 calls, 84,077 tokens, ended complete.
- **Running budget:** tasks 1/12; LOC ~700 diff lines (~420 added production lines incl. SQL/XML) of ~2,750;
  review rounds 2 of 18–24.
