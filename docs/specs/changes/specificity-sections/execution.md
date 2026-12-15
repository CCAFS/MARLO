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

### CHG-SPECSECT-001-T02 — Seed + backfill migration — PASS (2026-12-15, attempt 2)

- **Attempts:** 2. Effort high → xhigh. Skills: `marlo-migration`, `marlo-verify`.
- **File:** `V2_6_0_20261215_1512__SeedParameterSections.sql` (new, DML only): 12 guarded
  `INSERT … SELECT v.* … WHERE NOT EXISTS (code)` in JSON order with names from `marloParameters.area.<code>` at
  `32ecfac691`; 12 `UPDATE parameters p JOIN parameter_sections s ON s.code = '<code>' SET p.section_id = s.id
  WHERE p.category = 2 AND p.key IN (…) AND p.section_id IS NULL`. Key lists generated outside the repo from the
  `32ecfac691` JSON.
- **Attempt 1** — Implementer: keys in SQL 87; numeric-id grep 0; test (1) full copy: 266 rows updated, map diff
  vs `probes/before-groups.tsv` empty (87); test (2) on schema + T01 with `parameters` empty: success, no
  orphans; test (3) fork-like (10 keys deleted): success, those keys match nothing; test (4) second run 0 rows on
  all; gate `SpecificityMetadata*Test` 27 green. Reds: (i) `crp_lp6_active` moved to reports →
  `< 0 projects Projects crp_lp6_active` / `> 10 reports Reports crp_lp6_active`; (ii) `IS NULL` guard dropped,
  one row pre-set to reports → `Query OK, 1 row affected` (curated row overwritten); real file → 0 rows.
  Leader re-run: VERIFIED. Reviewers (parallel lenses): risk/readability **PASS**; reliability/resilience
  **FAIL** — verbatim issue: *"Test (2) did not run on 'a clean DB built from all migrations' … On an empty
  `parameters` table the 12 UPDATEs join against nothing, so the backfill on a clean database is never run …
  If a full replay really cannot be done … the Leader must record that as a deviation in `execution.md`, with
  the owner's approval."* The Leader had redefined "clean DB" in the brief without approval — the FAIL was right.
- **Attempt 2** — Implementer: Flyway 4.0.1 replay of `database/v1` + `database/migrations` from an empty schema
  (Flyway version order; 1,873 pending) applied 158 files and failed at
  `database/v1/V1_0_0_20160819_0951__Project_types.sql`: `SQL State: 42S21, Error Code: 1060, Message: Duplicate
  column name 'is_regional'` (already added by `V1_0_0_20160818_1445__ProjectScopes.sql`). No historical file
  patched. `[advisory-grade]` `sort_order` changed 0..11 → 1..12 (design §5.1 "1..n"). Real-data copy: 12 INSERTs
  1 row each; UPDATEs 76+39+18+12+15+15+15+6+15+10+18+27 = 266; category-2 NULL → 0; keys split across sections
  → 0; second run 24× `0 rows affected`; map identical (87).
  **Blocker escalated → owner decision D6 (chat, 2026-12-15): "sí, sigue con la A".**
- **Execute-time spec edits (D6):** `requirements.md` AC-002 amended and Decision Log D6 added; `tasks.md` §1
  *Throwaway DBs* row and T02 Tests (2) amended. Forward sweep: `grep -n "all migrations"` over the spec folder —
  remaining hits are the gate's section-code collector (T10) and DD-9, both about scanning files, not building a DB.
- **Evidence re-run (Leader, non-author): VERIFIED.** Fresh copy + T01 + seed: 278 rows affected (12 + 266);
  map vs baseline (order column dropped) empty, 87; `sort_order` 1..12; category-2 NULL 0; second run 24× 0 rows.
- **Reviewer (attempt 2):** PASS — D6 matches the evidence; names, order, 87 keys, UPDATE scope conform.
- **ADVISORY:** TIP keys (`tip_*`) stay in the seed because DA-002 binds it to the `32ecfac691` JSON — a comment
  could say so; the non-replayable `database/v1` history should stay visible as a known pre-existing issue
  (kaizen candidate); a partly assigned key could split under the row-level `IS NULL` guard only on an
  out-of-order manual replay — AC-004's live consistency query covers it; a fork that pre-created a section code
  keeps its stored name (correct under FN-007).
- **Requirements covered:** DA-002, DA-003, DA-004 (seeded state), FN-002, FN-007, AC-002 (as amended).
- **spawns:** implementer#1 15 calls, 100,534 tokens, ended complete; reviewer A 13 calls, 67,181 tokens, ended
  fail; reviewer B 17 calls, 62,773 tokens, ended complete; implementer#2 23 calls, 103,496 tokens, ended partial
  (blocker); reviewer#2 11 calls, 54,704 tokens, ended complete.
- **Running budget:** tasks 2/12; LOC ~830 diff lines of ~2,750; review rounds 5 of 18–24.

### T02 follow-up — missed consumer `PartnerRoutingSpecificityParityTest` — PASS (2026-12-15)

- **Found by:** T04's full-suite run: 1,781 run, 3 failures, all
  `exactly one migration seeds partner_requests_to_clarisa expected:<1> but was:<2>` listing
  `V2_6_0_20261120_1306__AddPartnerRequestsToClarisaSpecificity.sql` and the T02 seed. T02's verification ran only
  `SpecificityMetadata*Test`, not the full suite, so commit `a0f4309eb3` left the suite red (Leader gap).
- **Root cause:** the CHG-PARTROUTE-001 test treated any migration that mentions the key as seeding it; the T02 seed
  lists the key in `UPDATE parameters … WHERE key IN (…)`.
- **Fix (Implementer, test only):** `migrationsSeedingTheKey()` now counts a file only when an
  `INSERT INTO parameters` statement (case-insensitive, optional backticks, not `parameter_sections`) carries the
  key. Assertions unchanged; no migration edited. Siblings `PasswordSwitchConstantParityTest` /
  `OtpSpecificityConstantParityTest` key on `SELECT gut.id, '<key>'` — unaffected (12 green).
- **Falsifier reds:** fix + scratch `INSERT INTO parameters … 'partner_requests_to_clarisa'` migration →
  `expected:<1> but was:<2>` listing the scratch file; fix reverted → the original three reds listing the seed.
- **Evidence re-run (Leader): VERIFIED** — full suite `mvn -o -pl marlo-data,marlo-web -am test`: 1,781 run,
  0 failures, 6 skipped, BUILD SUCCESS (with T04 in the tree).
- **Reviewer:** PASS. ADVISORY: the detector no longer counts `INSERT IGNORE`, `REPLACE INTO`, `INSERT` without
  `INTO` or schema-qualified names (none used in the folder; repo convention is `INSERT INTO … WHERE NOT EXISTS`).
- **Spec edit:** `tasks.md` T02 *Consumers* corrected with a dated note.
- **Process lesson (kaizen candidate):** a task that adds a migration runs the full suite, not only its own tests —
  other specs' parity tests read the migrations folder.

### CHG-SPECSECT-001-T04 — Managers and history (catalog save, reassignment) — PASS (2026-12-15)

- **Attempts:** 1. Effort high. Skills: `marlo-verify`, `error-handling-patterns`, `tdd`.
- **Files:** new `ParameterSectionManager`, `ParameterSectionManagerImpl` (`saveCatalog` `@Transactional` :72);
  `ParameterManager` (+`reassignSection`, CRLF kept), `ParameterManagerImpl` (`reassignSection` `@Transactional`
  :102; constructor injects `ParameterSectionDAO`, `ParameterSectionHistoryDAO`); tests
  `ParameterSectionManagerImplTest` (7), `ParameterManagerImplReassignSectionTest` (5); throwing
  `reassignSection` stubs in 8 auth test files (9 classes) that implement `ParameterManager`.
- **Implementer verification:** clean compile 2442 / 1079 / 177; Checkstyle delta 0 on 14 files; 12 T04 tests green.
  Tests assert values written (section per row, event, old/new values, user, key), not mere calls.
- **Falsifier reds (mutations of the finished code, reverted):** code copied on update →
  `expected:<[projects]> but was:<[hacked]>`; only first row updated →
  `expected same:<ParameterSection [id=1, code=projects …]> was not:<null>`; unposted rows deactivated + saved (no
  delete path exists) → `anUnpostedRowIsNotDeletedNorTouched … AssertionError`.
- **Evidence re-run (Leader): VERIFIED** — clean compile same counts; 12 tests green; `@Transactional` on both write
  methods; full suite green after the T02 follow-up (1,781 / 0 / 6 skipped).
- **Reviewer:** PASS (lens checklist).
- **ADVISORY (recorded):** A1 a post that omits stored sections can leave duplicate `sort_order` — **T05's validator
  should reject a post missing a stored id** (forward pointer to T05), and `findAll` should tie-break on `id`;
  A2 `saveCatalog` silently skips a null row or unknown id (T05 rejects unknown ids first); A3 the "created
  inactive" test passes only with fakes — `AuditColumnHibernateListener` forces `active = true` on insert, which
  still satisfies FN-004; A4 a section created ahead of existing ones shifts positions without a
  `CATALOG_REORDERED` row (UI appends new rows last per FN-004); A5 Mockito is not in the repo — hand-written fakes
  used (deviation from the task text); A6 stub placement in test classes.
- **Implementer assumptions:** reorder = relative order of posted existing sections changed; positions 1-based;
  null user → `IllegalArgumentException` before any write; unknown target section throws; key without rows → no-op;
  `findAllByKey` real HQL stays for T07/T12.
- **Requirements covered:** FN-004, FN-005, FN-006, FN-009, DA-004, OPS-001, OPS-002 (manager level).
- **spawns:** implementer 36 calls, 152,911 tokens, ended complete; reviewer 11 calls, 83,501 tokens, ended
  complete; fix implementer 10 calls, 90,375 tokens, ended complete; fix reviewer 7 calls, 46,980 tokens, ended
  complete.
- **Running budget (added lines since `b950127a5c`):** tasks 3/12 (+1 follow-up); LOC ≈ 1,730 of ≈ 2,750
  (SQL 327 vs 200 est.; data layer 813 vs 450 est.; tests 593 vs 850 est.); review rounds 7 of 18–24.
  **Tripwire watch:** total not exceeded, but SQL + data layer run ≈ 75 % over their estimate; at this rate the
  spec lands ≈ 3,500–4,000 LOC. Reported to the owner at the T04 gate.

### CHG-SPECSECT-001-T05 — Sections action, validator, mapping, menu — PASS (2026-12-15)

- **Attempts:** 2. Effort medium → high (attempt 2). Skills: `marlo-verify`, `error-handling-patterns`, `tdd`.
  Review mode: parallel lens reviewers (security surface) — reliability + security/risk.
- **Files:** new `SpecificitySectionsAction` (superadmin), `SpecificitySectionValidator`, tests
  `SpecificitySectionValidatorTest` (17), `SpecificitySectionsActionTest` (4); `struts-superadmin.xml` (action
  `specificitySections` on `superAdminStack`), `menu-superadmin.ftl` (entry after `parameters`, both branches),
  `global.properties` (`menu.superadmin.specificitySections` + `specificitySections.error.*`, no apostrophes or braces).
  The FTL is T06's; the menu link is dead until T06 lands.
- **Attempt 1:** reliability reviewer PASS; security reviewer **FAIL** (core of the report, verbatim):
  > A GET request with save parameters writes straight onto Hibernate-managed entities. On GET, `prepare()` sets
  > `sections = new ArrayList<ParameterSection>(stored)`. These are the session's managed entities. […] Example:
  > `GET specificitySections.do?save=true&sections[0].code=other` changes the managed `projects` entity. […] The OSIV
  > session is shared (`web.xml:49`), so the `@Transactional` commit flushes the changed code to the database. […] It
  > also writes no history […] A GET that writes data can also be triggered by a link (CSRF) against a logged-in Super
  > Admin. Violated: FN-005, AC-003, DA-006, `design.md` §7.3, §7.2. Remediation: refuse a save that is not a POST
  > before anything is written […] and keep the managed list out of bindable fields.
  Also in attempt 1: a real first red on check order (pattern checked before reserved/duplicate) — fixed by the
  Implementer before reporting.
- **Attempt 2 (rework):** `static isWriteAllowed(method)` true only for POST; `validate()` adds
  `specificitySections.error.post.required` on a non-POST save (INPUT before `execute()`); `save()` returns
  `NOT_AUTHORIZED` when `!canAccessSuperAdmin() || !isWriteAllowed(...)`; `prepare()` builds detached copies via
  `static copyForView(List)` (scalars only), GET shows copies, POST leaves `sections` empty; `storedSections` has no
  accessor; validator rejects the same id posted twice (`ERROR_ID_DUPLICATE`) and an unknown id.
- **Falsifier reds (attempt 2, mutations reverted):** `copyForView` returning managed entities →
  `expected:<[projects]> but was:<[other]>` and `expected not same`; `isWriteAllowed` always true →
  `onlyAPostMayWrite AssertionError`.
- **Evidence re-run (Leader): VERIFIED** — clean compile 2442 / 1081 / 179; full suite
  `mvn -o -pl marlo-data,marlo-web -am test`: 1,802 run, 0 failures, 6 skipped, BUILD SUCCESS; Checkstyle delta 0.
- **Reviewer (attempt 2, security):** PASS — both fixes in place; no remaining path binds request parameters onto a
  managed `ParameterSection` (POST id → validator + manager `find(id)` copies whitelisted fields only; `storedSections`
  unreachable; `edit`/`phaseID` pre-existing `BaseAction` setters; `NOT_AUTHORIZED` matches
  `CustomLocationsAdminAction:83`, `BoardAction:97`, `CrpParametersAction:240`).
- **ADVISORY (recorded):** RELIABILITY — the unit tests cover the helpers, not a GET-with-save refused end to end;
  **T12 must probe it live** (stored code/name/sortOrder unchanged, no history row, INPUT + `post.required`).
  READABILITY — `prepare()` uses `isHttpPost()` while `save()`/`validate()` use `isWriteAllowed(...)`; a comment on
  why `ERROR_ID_DUPLICATE` replaces a name error would help.
- **Forward pointers to T12:** GET `?save=true&sections[0].code=x` (also name, sortOrder) changes nothing; same id
  posted twice → field error, nothing written; normal POST rename → exactly one `SECTION_RENAMED`. **To T06/T12:**
  T04 A1 — the screen must post the whole catalog (an omitted stored id can duplicate `sort_order`).
- **Requirements covered:** FN-004, FN-005, FN-006, DA-006, AC-003 (server side), SEC (super-admin + POST-only).
- **spawns:** implementer#1 not reported by host, ended complete; reliability reviewer#1 ended complete (PASS);
  security reviewer#1 ended fail; implementer#2 not reported by host, ended complete; security reviewer#2 8 calls,
  64,685 tokens, ended complete.
- **Running budget (added lines since `b950127a5c`, code only):** tasks 4/12 (+1 follow-up); LOC ≈ 2,365 of
  ≈ 2,750 (tracked 1,759 + new T05 files 606); review rounds 10 of 18–24. **Tripwire watch:** not exceeded yet, but
  ≈ 86 % of the LOC budget is spent with 8 tasks left (T06 screen, T07 Parameters screen, T03, T08–T12); the LOC
  budget will be exceeded during T06 or T07. Reported to the owner at this gate.
- **Decision (T05 gate, owner):** "sí, haz el commit, sube a 4.000 y sigue con T06" — LOC tripwire raised to
  ≈ 4,000 (`design.md` §12, budget amendment 2026-12-15); tasks and review rounds unchanged.
