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

## Pivot Record: CHG-SPECSECT-001-T06 (2026-12-15)

- **Trigger:** the T06 Implementer (attempt 1, complete, full suite 1,805 / 0 / 6 skipped) found premise **P-21**
  false. Views run under FreeMarker's HTML output format with auto-escaping (Struts 6.8.0), where `?html` is a parse
  error. The task's escape check ("every interpolation carries `?html`") could not be met without breaking the
  screen. Leader confirmed at source: `MarloParametersTemplateParseTest.java:62-63`, `:90-95`;
  `crp/views/home/dashboard.ftl:212-214`; `marlo-parent/pom.xml:25`.
- **What does not change:** SEC-002's obligation (names and descriptions rendered escaped in text and attributes)
  and AC-010. Only the mechanism and its check change.
- **Amendments (pending owner approval):** `requirements.md` SEC-002 rationale sentence; `design.md` §7.3 escaping
  bullet and P-21 row (corrected, re-cited at 9ffc03f6a8); `tasks.md` T06 Tests + Falsifier, T07 escape bullet +
  Tests, traceability row AC-010. Sweep: forward grep `?html` / `escape grep` across the spec folder → only the
  corrected text remains; backward: SEC-002, §7.3 and P-21 are cited by T06, T07, the AC-010 row — all amended.
- **T06 state:** `[~]` until the owner approves; the T06 code is in the tree unchanged, with an escape test that
  fails on any `?html`, `?no_esc`, `noautoesc` or `output_format` change and a harness check that `${v}` is escaped.
- **Second open point (owner decision):** cache-bust script — the new FTL and `marloParameters.ftl` are `ok`
  (`?20261215-1`); 16 other FTLs referencing the shared `superadmin.css` carry no param and
  `globalUnitManagement.ftl` carries `?20260723b` (pre-existing). The new CSS rules are scoped under
  `.specificitySections`, so those screens are not affected by this change.
- **Owner decision (2026-12-15):** "sí, apruebo, déjalas como están y sigue con el revisor" — escaping amendments
  approved; the 17 pre-existing `superadmin.css` references without a current param stay as they are (pre-existing,
  recorded). T06 resumes at review.

### CHG-SPECSECT-001-T06 — attempt 1 record (in progress)

- **Evidence re-run (Leader): VERIFIED** — wiped-classes `mvn -o -pl marlo-data,marlo-web -am test`: compiled
  2442 / 1081 / 180; 1,805 run, 0 failures, 6 skipped; `SpecificitySectionsTemplateParseTest` 3/3; BUILD SUCCESS.
- **Reviewer (checklist): FAIL** — (1) error colour literal `#b3261e` instead of `var(--marlo-danger-text)`
  (`marlo-redesign.css:78`; `docs/ux-ui/design.md` §7.2 line 450, rule 7-04); (2) code and name inputs render
  hand-written error spans instead of the mandatory `customForm` macro with `.fieldError` (`docs/ux-ui/design.md`
  §8.4 rules 8-01, 8-02; exemplar `marloLocations.ftl:46`). Escaping, save contract (A1), error keys, JS, i18n and
  cache-bust conform. ADVISORY: `maxlength="100"` vs the T01 `name` column; comment on the `{0}` live-region
  templates; T12 should reorder after a rejected save; T12 walkthrough should state an added row cannot be undone
  before saving (FN-006).
- Attempt 2 dispatched at effort high with the report verbatim.

### CHG-SPECSECT-001-T06 — Sections screen view — PASS (2026-12-15)

- **Attempts:** 2 (plus the Pivot on P-21 between attempt 1 and its review). Effort medium → high. Skills:
  `impeccable-bridge`, `marlo-verify`.
- **Files:** new `specificitySections.ftl`, `specificitySections.js`, `SpecificitySectionsTemplateParseTest` (4 tests);
  `superadmin.css` (appended, every selector under `.specificitySections`, `var(--marlo-*)` only);
  `global.properties` (+20 keys incl. `breadCrumb.menu.specificitySections`); `marloParameters.ftl` (CSS param).
- **Attempt 1:** see the attempt-1 record and the Pivot Record above (Reviewer FAIL: literal error colour; hand-written
  error spans instead of `customForm`).
- **Attempt 2:** code and name via `[@customForm.input … readOnly=!isNew showTitle=false /]` (`readonly`, still
  posted; `.fieldError` rendered; `name`/`id` = `sections[i].code|name`); `.spsec-error` rule removed — the error
  style is the shared `.fieldError`; visually hidden `<label for>` per field kept in step by the JS; `maxlength`
  50/100 set by JS matching `code varchar(50)` / `name varchar(100)`; FTL comment on the `{0}`/`{1}` live-region
  templates; CSS param `?20261215-2`, JS `?20261215-1`.
- **Reds (attempt 2, observed and reverted):** macro closed with `/>` → `theSectionsScreenParses … Syntax error in
  template "/WEB-INF/global/views/superadmin/specificitySections.ftl" in line 105, column 115`;
  `value=((section.name)!"")?no_esc` → `the name of a section is passed once to the macro expected:<1> but was:<0>`;
  `?no_esc` on the description → `the template must not use ?no_esc: it opts out of, or breaks, the auto-escaping`.
- **Evidence re-run (Leader): VERIFIED** — wiped classes, `mvn -o -pl marlo-data,marlo-web -am test` exit 0, compiled
  2442 / 1081 / 180; 1,806 run, 0 failures, 6 skipped; parse test 4/4; `cache-bust-check.sh`:
  `ok marloParameters.ftl:11 - ?20261215-2`, `ok specificitySections.ftl:6 - ?20261215-2`,
  `ok specificitySections.ftl:5 - ?20261215-1` (JS). 17 other `superadmin.css` references without a current param
  left as they are (owner decision, pre-existing). i18n: no FIX findings, no apostrophes.
- **Reviewer (attempt 2, checklist):** PASS — both attempt-1 issues closed; 8-01/8-02 hooks hold at source
  (`forms.ftl:9-25`); 7-04 met (no status colour re-encoded; the `.fieldError` literal is frozen legacy debt, §7.3);
  SEC-002/P-21 as amended met; falsifier honestly met; every attempt-1 requirement intact.
- **Design route:** `impeccable-bridge`, page mode Operate (admin data screen), platform web, environment class ENV-2
  (evidence: `docs/ux-ui/design.md` tokens and the `--marlo-*` layer in `marlo-redesign.css`), skill source
  user-installed 4.11.0; engine and detector not run (code-led build) — rows `Unevaluated (engine not probed)`.
- **ADVISORY (recorded):** `specificitySections.code.help` now unused (show it or remove in T12); `maxlength` is
  JS-only — the validator enforces 50/100? (confirm in T12); the macro's `div.input.fieldReference` /
  `feedback-flex-items` wrappers — check alignment at 1366 and 1024 px in T12; wasted `labelTitle` lookup in the
  macro; description textarea has `aria-label` but no `label[for]`; lost `aria-invalid` and no `aria-describedby`
  link to `.fieldError` (T12).
- **Implementer assumptions (verbatim gist):** `--marlo-danger-text` not used — `.fieldError` is `red !important` in
  `global.css`; `aria-invalid` and the code help `title` dropped (macro cannot render them); the macro adds
  `feedback-flex-items` and the `qaComment` block — visibility to be checked in T12.
- **Forward pointers to T12:** render, keyboard reorder, widths (1366/1024/767); reorder after a rejected save; an
  added row cannot be undone before saving (FN-006) — say so in the walkthrough; screen-reader error cue.
- **Requirements covered:** FN-004, FN-005, FN-006, SEC-002 (as amended), UI-001, UI-002, UI-004 (static);
  AC-003, AC-010 (template level).
- **spawns:** implementer#1 28 calls, 152,036 tokens, ended complete; reviewer#1 28 calls, 96,791 tokens, ended
  fail; implementer#2 17 calls, 116,905 tokens, ended complete; reviewer#2 10 calls, 72,292 tokens, ended complete.
- **Running budget (code lines added since `b950127a5c`):** tasks 5/12; LOC ≈ 2,950 of ≈ 4,000 (amended); review
  rounds 12 of 18–24. Remaining: T07, T03, T08–T12.

### CHG-SPECSECT-001-T07 — attempt 1 record (in progress)

- **Implementer (attempt 1, complete):** P-23 settled at unit level — `SectionAssignmentsBindingTest` through the real
  `params` interceptor and the real `struts.xml`: `P-23 bound map: {crp_has_contact_point=, crp_lp6_active=3}`;
  negative controls `[crp lp6]`, `['a.b']` rejected; Struts 6.8.0 `DefaultAcceptedPatternsChecker` allows
  `\['(\w-?…)+']`, `requireAnnotations` default false and not set. Red: inactive id accepted →
  `anInactiveOrUnknownSectionIdIsSkippedWithNoManagerCall … expected:<0> but was:<1>`. The brief's `data-area`
  pointers into `marloParameters.js` were stale (no `data-area` in the JS; `.spec-group*` hooks unchanged).
- **Evidence re-run (Leader): VERIFIED** — wiped classes, `mvn -o -pl marlo-data,marlo-web -am test` exit 0,
  compiled 2442 / 1081 / 182; 1,825 run, 0 failures, 6 skipped; binding 3/3, template parse 8/8.
- **Reviewer lens 1 (conformance + reliability/resilience): PASS.** ADVISORY: `!-1` default in
  `marloParameters.ftl` could read as "missing minus 1" — check rows without a section live, or write `!(-1)`;
  a select set back to its original value still posts (harmless, §7.2 no-op); `specificityKeys()` adds one
  `parameterManager.findAll()` per save carrying reassignments; a section deactivated between `prepare()` and the
  write is still applied.
- **Reviewer lens 2 (conformance + security/risk): FAIL** — a GET with
  `save=true&sectionAssignments['crp_lp6_active']=` reassigns (BaseAction.execute :2016-2019 calls `save()` for any
  method; no POST check) — CSRF-able; violates SEC-001 "whatever the request" (same class as the T05 FAIL).
  Remediation: reassignment POST-only, unit test + falsifier, T12 probe. ADVISORY (pre-existing, widened by this
  spec's `Parameter.section` association): on GET, `crps[i].parameters` holds managed entities, so
  `GET ?save=true&crps[0].parameters[0].parameter.section.name=x` can reach a managed `ParameterSection` and be
  flushed by the `@Transactional` save commit — bypassing FN-005 and the history; a GET with `save=true` already
  inserts default `custom_parameters` rows. Recommended: make the whole `save()` POST-only (follow-up or owner
  decision); T12 probe.
- **Leader adjudication:** lens-2 FAIL in scope (a new write this diff adds) → attempt 2. The whole-`save()` POST
  guard touches the pre-existing values path → owner decision requested before attempt 2.
- **Owner decision (2026-12-15):** "sí, la 1, sigue con el segundo intento" — the whole `CrpParametersAction.save()`
  becomes POST-only. Execute-time spec edit: `tasks.md` T07 scope (+POST-only save bullet) and T12 scope (+GET-with-save
  probes), recorded here at the moment of the edit.
- **Attempt 2:** `save()` refuses non-POST before any write (`SpecificitySectionsAction.isWriteAllowed`), new
  `CrpParametersActionPostOnlyTest` (4); red with the guard removed:
  `org.junit.ComparisonFailure: method GET expected:<[403]> but was:<[success]>`; FTL `!(-1)`; DD-5/P-6 comment.
  **Evidence re-run (Leader): VERIFIED** — compiled 2442 / 1081 / 183; 1,829 run, 0 failures, 6 skipped.
  **Security reviewer (attempt 2): PASS** (403 mapped via `marlo-default` struts.xml:602-604; no non-POST write
  path in this diff; POST parity unchanged). ADVISORY: pre-existing app-wide OSIV binding on GET — T12 should also
  probe a GET *without* `save` carrying `crps[0].parameters[0].parameter.section.name=x`; the refusal WARN could name
  the HTTP method.
- **Live checks (Leader, cargo from this worktree on `zz_specprev`, Flyway applied 1502 + 1512 at start:
  266 category-2 rows, 0 NULL `section_id`, 12 sections):**
  - **P-16 settled:** first load of `marloParameters.do` after a restart (cold cache): 136 Hibernate selects, exactly
    **1** `from parameter_sections` (`… order by parameters0_.sort_order, parameters0_.id`), no per-row section select.
  - **Screen:** 24 groups (2 blocks × 12, JSON order), 174 row selects, none with a `name`; options "None (Other)" +
    12 sections; an effect filter changed a group count (`13 of 13` → `12 of 13`); selecting *System* for
    `crp_lp6_active` mirrored to both blocks and wrote one hidden `sectionAssignments['crp_lp6_active']=12`.
  - **Save (POST) → HTTP 500, defect found:** `applySectionAssignments` (:438) → `reassignSection` →
    `update parameters set key=?, … section_id=? where id=?` → `SQLSyntaxErrorException … near
    'key='crp_lp6_active', …'`. `key` is a MySQL reserved word and `Parameters.hbm.xml:13` maps
    `<column name="key">` unquoted; selects work only because they are alias-qualified. Nothing persisted (the
    transaction rolled back: `section_id` unchanged, 0 history rows, `custom_parameters` diff 0). T04's
    `reassignSection` had only fake-DAO tests, so this real UPDATE never ran before. The 500 queued the standard
    "(TESTING ENVIRONMENT) Exception occurred" mail to the local notification mailbox (attempt 1 failed to send).
  - **Status:** T07 `[~]` pending the owner's decision on the fix.
- **Owner decision (2026-12-15):** "sí, sigue con el tercer intento" — attempt 3 quotes the `key` column in
  `Parameters.hbm.xml` (file outside T07's list, approved), adds a test pinning it, then the Leader repeats the live
  POST reassignment check. Local cargo stopped for the build.
- **Attempt 3:** `Parameters.hbm.xml:13` → ``<column name="`key`" length="500" />`` (CRLF kept; same pattern as
  `CrpParameters.hbm.xml:32`, `Roles.hbm.xml:24`); new `ParametersMappingQuotingTest` (3) builds the real
  `hibernate.cfg.xml` mappings with `MySQLDialect` and asserts the generated INSERT/UPDATE quote `key` for
  `Parameter`, `ParameterSection`, `ParameterSectionHistory`. Red with the backticks removed: `Failures: 3`, message
  carrying `update parameters set key=?`.
  **Evidence re-run (Leader): VERIFIED** — `mvn -o -pl marlo-data,marlo-web -am install` exit 0, compiled
  2442 / 1081 / 184; 1,832 run, 0 failures, 6 skipped; hbm diff exactly the one column line.
  **Reviewer (attempt 3, conformance + reliability/risk): PASS** — one-line fix following the codebase pattern;
  raw-SQL users of `parameters` (`OtpChallengeMySQLDAO.java:81`, `RoleMySQLDAO.java:53`) already backtick `key`;
  HQL uses the property, not the column. ADVISORY: the general reserved-word list in the test is a 21-word subset —
  a full-entity sweep would be a separate change; record the live POST proof here.
- **Live re-check (Leader, cargo rebuilt from this worktree on `zz_specprev`, 2026-12-15):**
  - POST Save with `crp_lp6_active` → *System* (12): no error in the cargo log; SQL
    ``update parameters set `key`=?, … section_id=? where id=?`` ×3 and one
    `insert into parameter_section_history`; `section_id` = 12 for global unit types 1, 3, 4; history row
    `KEY_REASSIGNED crp_lp6_active projects → system` with a user id. After the reload the select reads 12 and sits in
    the `system` group (174 selects).
  - Reassigned back to *Projects* (1): `section_id` = 1 on all three rows; second history row
    `KEY_REASSIGNED crp_lp6_active system → projects`; 0 category-2 rows with NULL `section_id`.
  - `custom_parameters` (`id, value, is_active`, 1,738 rows) diffed against the pre-save snapshot: **0 changed
    lines**. Cargo log since the mark: 0 `ERROR` / `Exception` lines. (History ids start at 2 — id 1 was taken by the
    attempt-2 insert that rolled back.)

### CHG-SPECSECT-001-T07 — Parameters screen: DB grouping and per-key reassignment — PASS (2026-12-15, attempt 3)

- **Attempts:** 3 (attempt 1 security-lens FAIL; attempt 2 PASS on review, live Save 500 on the reserved-word
  `key` column; attempt 3 PASS on review and live). Effort medium → high → xhigh.
- **Files changed:** `CrpParametersAction.java`, `marloParameters.ftl`, `marloParameters.js`, `superadmin.css`,
  `global.properties`, `Parameters.hbm.xml` (owner-approved, outside the original list), tests
  `CrpParametersActionSectionTest` (12), `SectionAssignmentsBindingTest` (3), `CrpParametersActionPostOnlyTest` (4),
  `ParametersMappingQuotingTest` (3), `MarloParametersTemplateParseTest` (+4).
- **Decisions made:** whole `save()` POST-only (owner, option 1); `key` column quoted in the mapping (owner,
  attempt 3); execute-time spec edits to `tasks.md` T07 scope (POST-only bullet) and T12 scope (GET-with-save
  probes).
- **Settled premises:** P-23 (unit, real params interceptor); P-16 (live, one sections select on a cold load).
- **ADVISORY carried:** T07 lens-1 items above; full reserved-word sweep over all entities is out of scope (no new
  task — record only); refusal WARN could name the HTTP method.
- **Forward pointers to T12:** GET-with-save probes on both screens; GET without `save` carrying
  `crps[0].parameters[0].parameter.section.name=x`; reassignment live walkthrough as above.
- **Requirements covered:** FN-007, FN-008, FN-009, FN-010, SEC-001 (POST-only), AC-004 (live), AC-005 parity
  (custom_parameters diff 0), AC-010 (escape test).
- **spawns:** per-spawn call/token figures for attempts 1–2 were not captured before a context compaction —
  not recorded; reviewer#attempt-3 8 calls, 55,435 tokens, ended complete.
- **Kaizen candidate:** fake-DAO tests hid a reserved-word UPDATE; tasks that write through a mapping need a
  mapping-level or live write check.
- **Running budget (code lines added since `b950127a5c`, `git diff --numstat` excluding docs):** tasks 6/12;
  **LOC ≈ 4,095 of ≈ 4,000 (amended) — TRIPWIRE EXCEEDED**; review rounds 16 of 18–24. Remaining: T03, T08–T12.
  Run stopped at this gate for the owner (Budget Tripwire).
- **Owner decision (2026-12-15, Budget Tripwire):** "si" to the Leader's recommendation — commit T07 (no push),
  raise the LOC tripwire to ≈ 6,000 as a firm cap (`design.md` §12, amendment 2), continue with T03.

### CHG-SPECSECT-001-T03 — Metadata without area — PASS (2026-12-15, attempt 1)

- **Attempts:** 1 (effort medium). Skills: `marlo-verify`.
- **Files changed:** `specificity-metadata.json` (top-level `areas` and every `"area"` removed; 87 → 87 keys, 0 keys
  whose `effects` changed — Leader script against HEAD), `SpecificityMetadata.java` (`areas`, `OTHER`,
  `getAreaOrder`, `getKeysWithUnknownArea`, `Entry.getArea`, `getDeclaredArea` removed; constructor
  `(effects, declarations)`, `Declaration(effects)`), `SpecificityMetadataLoader.java` (area parsing and
  unknown-area WARN removed), `SpecificityMetadataTest.java` (area fixtures/assertions dropped; `caseB` deleted;
  `caseF` now deletes an effect label; `caseI` rewritten for effects), `global.properties` (13
  `marloParameters.area.*` keys retired).
- **Red run (unchanged code, `"sms"` on `ai_section_active`):** 14 run, 1 failure —
  `caseARealFilesPass ... inconsistent: [unknown effect for key ai_section_active: [screen, sms]]`.
- **Falsifier (post-change):** 13 run, 1 failure — `AssertionError: real metadata, global.properties and images are
  inconsistent: [unknown effect for key ai_section_active: [screen, sms]]`; mutation reverted.
- **Evidence re-run (Leader): VERIFIED** — wiped classes, `mvn -o -pl marlo-data,marlo-web -am test` exit 0,
  compiled 2442 / 1081 / 184 (test sources unchanged at 184); 1,831 run (baseline 1,832; −1 = the deleted
  `caseBUnknownAreaFailsNamingTheKey`, which the task requires), 0 failures, 6 skipped; `grep '"area'` JSON → 0;
  `areaOrder|areaByIndex` in `marloParameters.ftl` → 0. Checkstyle 8.18 delta 0 (Implementer).
- **Reviewer (lens checklist): PASS** — no remaining reader of the removed API in main/test/FTL/JS/CSS
  (`MarloParametersTemplateParseTest:143` asserts absence; the seed migration mentions the old labels only in a
  comment); effect and preview-pair coverage unchanged or stronger (`caseF` now falsifies the effect i18n check).
  ADVISORY: `SpecificityMetadataTest` Javadoc (:47) still says "cases b to f"; `caseG`/`caseH` could also assert
  `getEffects().isEmpty()`.
- **Decisions / assumptions (Implementer, accepted):** loader ERROR reworded to "no specificity has metadata" (the
  "falls under Other" text is wrong since T07); malformed-JSON fixture `{"areas": [` → `{"effects": [`.
- **Requirements covered:** MIG-004 (JSON half), D2/DD-8.
- **spawns:** implementer#1 16 calls, 101,615 tokens, ended complete; reviewer#1 12 calls, 64,152 tokens, ended
  complete.
- **Running budget (since `b950127a5c`, excluding docs):** tasks 7/12; LOC +4,213 of ≈ 6,000 (amendment 2, firm
  cap); review rounds 17 of 18–24. Remaining: T08–T12.

### CHG-SPECSECT-001-T08 — Filter bar markup and styles — PASS (2026-12-15, attempt 1)

- **Attempts:** 1 (effort medium). Skills: `impeccable-bridge`, `marlo-verify`.
- **Files changed:** `marloParameters.ftl` (sticky `div.spec-filters.spec-filterbar`: search, Expand/Collapse all,
  section chips `button.spec-chip.spec-filter-section[data-section][aria-pressed]` with count badges + "All sections"
  pressed, effect chips `button.spec-filter-effect[data-effect][aria-pressed]`, switch
  `button[role=switch].spec-filter-only-enabled[aria-checked]`, `aria-live=polite` summary with an inner hidden body
  and "Clear all", hidden `.spec-empty` block; all inside the `type.id == 2` branch), `marloParameters.js` (effect
  chips and switch flip their own state and feed the existing `applyParameterFilters`; reads moved from `:checked` to
  `[aria-pressed="true"]` / `aria-checked`), `superadmin.css` (token-only chip/switch/sticky rules, `:focus-visible`
  2px `--marlo-brand-dark`, `top: var(--spec-filterbar-top, 0)`), `global.properties` (6 `marloParameters.filter.*`
  keys), `MarloParametersTemplateParseTest.java` (+3 tests; escape-count 3 → 4). Cache-busting CSS `?20261215-4`,
  JS `?20261215-1`.
- **Design route:** `impeccable-bridge`, page mode Operate (admin data screen), platform web, environment class
  ENV-2 (evidence: `docs/ux-ui/design.md` tokens and the `--marlo-*` layer in `marlo-redesign.css:20-104`, the same
  as T06), skill source vendored 4.11.0; engine ready (0.1.18) but not run, detector not run (code-led build).
  ENV class added by the Leader from the T06 evidence (Implementer report omitted it; Reviewer flagged it).
- **Falsifier (red observed, greenfield):** `aria-pressed` removed from the effect chip → `Tests run: 11, Failures: 1 …
  theFilterBarUsesPressedButtonsAndASwitchInsteadOfCheckboxes … AssertionError: the effect chip exposes
  aria-pressed: <button type="button" class="spec-chip spec-filter-chip spec-filter-effect" data-effect="${effectCode}">`;
  reverted.
- **Evidence re-run (Leader): VERIFIED** — wiped classes, `mvn -o -pl marlo-data,marlo-web -am install` exit 0,
  compiled 2442 / 1081 / 184; 1,834 run (1,831 + 3), 0 failures, 6 skipped; `node --check` ok; cache-bust
  `ok marloParameters.ftl:11 - ?20261215-4`, `ok marloParameters.ftl:6 - ?20261215-1`. Checkstyle delta 0
  (Implementer).
- **Screen-works check (Leader, live on `zz_specprev`, AICCRA pane, 87 rows):** visible rows vs the expected count
  computed from each row's effect chips and enabled radio — Email 5/5; Email + Only enabled 2/2; Only enabled 47/47;
  Screen + Report 13/13 (AND, as the checkboxes); all off 87/87. Keyboard: focus on the Login chip + real Space →
  `aria-pressed=true`, 4 rows, focus kept, outline `solid 2px`. `position: sticky` computed. 12 section chips with
  counts render (inert until T09). Screenshot checked.
- **Reviewer (lens checklist): PASS** — W-4 parity, FN-011/012/014/015, UI-001/002/003 met; tokens exist; no
  Settings/Roles hunk; FN-016 sticking depends on P-17 (T09) and is not claimed here.
  ADVISORY: CSS comment says pressed chips "change border weight" (only colour/fill change); `.spec-filter-toggle*`
  rules now dead (remove in T09 or T12); `aria-atomic` on the summary + `role=status` on the empty state may
  double-announce — settle in T09 (UI-002); check `z-index: 5` against the header and select2/DataTables dropdowns
  when T09 sets the offset.
- **Forward pointers to T09:** toggle the inner `.spec-filter-summary-body` (not the live region); measure
  `--spec-filterbar-top` (P-17); single announcing live region; dead `.spec-filter-toggle*` CSS; z-index check.
- **Requirements covered:** FN-011, FN-012, FN-014 (markup), FN-015, FN-016 (markup), UI-001, UI-002 (roles,
  states, focus), UI-003, UI-004.
- **spawns:** implementer#1 22 calls, 131,109 tokens, ended complete; reviewer#1 13 calls, 70,519 tokens, ended
  complete.
- **Running budget (since `b950127a5c`, excluding docs):** tasks 8/12; LOC +4,476 of ≈ 6,000 (firm cap); review
  rounds 18 of 18–24. Remaining: T09–T12.

### CHG-SPECSECT-001-T09 — attempt 1 record (in progress)

- **P-17 settled (Leader, live, before the spawn):** same-origin iframes at exactly 1366×768 and 1024×768 (the
  browser window ignores resize); MARLO `HEADER.clearfix` is `position: static` (121 px) and scrolls away; no
  fixed or sticky product header (only the dev-only Debug Panel, `ui-draggable`, fixed, 144 px); no overflow
  ancestor; after scrolling to the last group the bar's `getBoundingClientRect().top` = 0 at both widths (bar
  height 145 / 173 px). Sticky offset = 0.
- **Runtime event:** the Implementer's guard found `cargo:run` still up (the Leader stopped it seconds after the
  spawn — Leader sequencing error) and stopped before any edit → resume-by-message (rung 3) once cargo was down.
- **Implementer (attempt 1):** JS per-pane state, OR within sections and effects (FN-013 verbatim; the archived
  CHG-SPECPREV-001 AND-within-effects behaviour is replaced as the requirement says), counts, summary, Clear all,
  expand/collapse, fragment with `replaceState`, `hashchange` restore; `.spec-empty` lost `role=status`; dead
  `.spec-filter-toggle*` CSS removed; probe `probes/t09-filter-walkthrough.js`.
- **Evidence re-run (Leader): VERIFIED** — clean install exit 0, 2442 / 1081 / 184, 1,834 run, 0 failures,
  6 skipped; `node --check` ok (JS and probe); cache-bust `?20261215-5` / `?20261215-2`; probe scrubbed.
- **Live walkthrough (Leader, AICCRA pane `type-1-45`, 87 rows): FAIL on AC-007.** Clicking works: Projects → 25
  rows, + Validation → 9, fragment written. After `location.reload()` with `#sf-45=s:projects;e:validation` in the
  URL: 87 rows, nothing pressed (fragment intact). Calling `restoreSpecificityFiltersFromUrl()` by hand on that page
  → 9 rows, no error. Probe stage 2: `FAIL E1 (AC-007 reload) after reload 87 rows shown, 0 before, of 87`;
  `FAIL E2`; `FAIL E3 unknown codes: 87 rows … console errors 0`. (Stage 1's AC-006 combination
  projects+deliverables / validation / "gender" left 0 rows — INCONCLUSIVE data, not a code fault.)
- **Reviewer (lens checklist, effort high): FAIL** — UI-002: when the last active filter goes away the result-count
  change is not announced (summary body hidden, no text written to the only live region). ADVISORY: empty
  `hashchange` wipes filters; per-keystroke announcements (debounce); whitespace-only search reads as an active
  filter; probe E2/E3 order-sensitive compare, E1 FAIL instead of INCONCLUSIVE when B1 expected 0, E3 does not
  observe load-time console errors, B7 reads only `aria-expanded`; P-17 row still `UNVERIFIED` in design.md.
- **Leader adjudication:** both failures in scope (FN-017/AC-007 and UI-002) → attempt 2 at effort xhigh.
- **Attempt 2 (effort xhigh, resume-by-message to the same Implementer):** root cause of A — `global.js:127-128`
  runs `$(window.location.hash)` in a ready handler; `#sf-45=…` is not a valid selector, Sizzle throws, and under
  jQuery 1.12.4 the exception aborts every later ready handler, so `marloParameters.js` `init()` never ran on a page
  opened with a filter fragment. Fix (in `marloParameters.js` only): at script evaluation, before DOM ready, the
  `sf-` segments are taken out of the URL with `replaceState` and kept; `init()` restores from that copy and writes
  the fragment back. B — a visually hidden `span.spec-filter-announce.sr-only` inside the live region, outside the
  hidden body, gets "N of N" when the last filter goes away. Advisory items done: no-`sf-` `hashchange` ignored,
  300 ms debounce on the announcement for search, search trimmed, probe made order-insensitive and
  self-selecting a conclusive combination (new D2, E1b). Implementer proved A in a headless jQuery 1.12.4 harness
  outside the repo (attempt 1 reproduced, attempt 2 fixed).
- **Evidence re-run (Leader): VERIFIED** — clean install exit 0, 2442 / 1081 / 184, 1,834 run, 0 failures,
  6 skipped; `node --check` ok (JS, probe); cache-bust JS `?20261215-3`, CSS `?20261215-5`; probe scrubbed.
- **Live walkthrough (Leader, AICCRA pane `type-1-45`, 87 rows): PASS.**
  - Opening `…/marloParameters.do?edit=true#sf-45=s:projects;e:validation` → 9 rows, Projects + Validation
    pressed, summary `Active filters: Projects · Validation (9 of 87) Clear all`, fragment kept, 0 console errors.
  - `hashchange` to `s:deliverables` → 13 rows; a non-`sf-` hash → filters kept (13); unknown codes
    `s:noSuchSection,projects;e:noSuchEffect,validation` → 9 rows, valid codes applied.
  - Clear all → 87 rows, "All sections" pressed, announce span `87 of 87`, summary body hidden, focus on the
    search box (block open). Zero-match search → 0 rows, empty state shown, 0 groups visible, summary
    `(0 of 87)`; emptying the search → 87, announce `87 of 87`.
  - Collapse all → 12/12 groups `aria-expanded=false`, 0 bodies visible; Expand all → 12/12 `true`.
  - Probe stage 1 (iframe at 1366×768; auto combination projects+deliverables / screen / "system"): A1 25/25;
    A2 (F1) two sections 38 = n(S1)+n(S2) 38; A3 effects union 74/74; B1 combined 25 = expected 25, alone:
    sections 38, effects 74, search 45, all 87 (disqualifier met); B2 empty groups hidden (0 wrong); B3 summary
    `(25 of 87)`; B4 chip counts; B5 fragment; B6 empty state; B7 all 12 groups; C1 (F2) 0 `pushState`; C2 history
    45 → 45 — all PASS (output truncated at D1; Clear all and the announcement were checked by hand above).
    Stage 2 (reload): E1 25/25, E2, E1b fragment back after load, E3 unknown codes 25 rows, 0 console errors —
    all PASS.
- **Reviewer (attempt 2, xhigh, rework): PASS** — A and B fixed; FN-011…017, DA-005, UI-002, UI-003 intact;
  `.sr-only` from Bootstrap 3; script loaded only by `marloParameters.ftl`. ADVISORY: fragment `q:` written from the
  untrimmed state (spaces-only search → `q:%20`); if an earlier ready handler throws, the stripped fragment is lost
  until the original link is reopened; `replaceState(null, …)` could pass `history.state`;
  `specificityInitialFragment` is a page global; **follow-up candidate (out of scope, not a task):** the
  `global.js:128` crash affects any page whose hash is not a valid selector.
- **Execute-time spec edit:** `design.md` Premise Ledger P-17 row settled with the measurement (citation, verified
  at 7ddab9576f, settled by T09/Leader) — a premise settlement, no requirement meaning changed.

### CHG-SPECSECT-001-T09 — Filter logic and URL fragment — PASS (2026-12-15, attempt 2)

- **Attempts:** 2 (attempt 1: Leader live AC-007 failure + Reviewer UI-002 FAIL; attempt 2 PASS). Effort high →
  xhigh. Skills: `impeccable-bridge`, `marlo-verify`.
- **Files changed:** `marloParameters.js`, `marloParameters.ftl`, `superadmin.css`, `global.properties`
  (`marloParameters.filter.activeFilters`), new `probes/t09-filter-walkthrough.js`.
- **Design route:** `impeccable-bridge`, page mode Operate (admin data screen), platform web, ENV-2 (same evidence as
  T06/T08), code-led; engine and detector not run.
- **Behaviour change (spec-mandated):** effects now combine with OR within the effect filter (FN-013 verbatim),
  replacing the AND of the archived CHG-SPECPREV-001; reported to the owner at the T09 gate.
- **Requirements covered:** FN-011, FN-012, FN-013, FN-014, FN-015, FN-016 (P-17 settled, offset 0), FN-017,
  DA-005, UI-002 (toggling, announcements, single live region), AC-006, AC-007 (walkthrough prepared and run live;
  T12 re-runs it).
- **runtime events:** guard stop (cargo up, Leader sequencing) ×1 → rung 3 resume-by-message.
- **spawns:** implementer#1 (attempts 1+2, one context) 6 + 21 + 26 calls, 88,269 + 143,939 + 187,034 tokens as
  reported per turn, ended complete; reviewer#1 12 calls, 88,151 tokens, ended fail; reviewer#2 18 calls,
  93,639 tokens, ended complete.
- **Kaizen candidates:** a shared ready handler that throws (`global.js` `$(location.hash)`) silently disables a
  screen's init — fragment-based state needs a load-time live check, a code review alone passed it; the Leader
  must stop local servers before spawning a building worker, not after.
- **Running budget (since `b950127a5c`, excluding docs):** tasks 9/12; LOC +4,865 of ≈ 6,000 (firm cap); review
  rounds 20 of 18–24. Remaining: T10, T11, T12.

### CHG-SPECSECT-001-T10 — Gate rewrite — attempt 1 FAIL (2026-12-16)

- **Files changed:** `SpecificityMigrationScanner.java`, `SpecificityMetadataGateTest.java`,
  `SpecificityMigrationScannerTest.java` (+744 / −66). Effort high. Skills: `marlo-verify`, `tdd`.
- **Pre-change defect observed (falsifier step 1):** gated `UPDATE parameters SET section_id = 5 WHERE `key` =
  'crp_x';` → old gate `expected:<1> but was:<0>` (passes it).
- **Implementer verification:** wipe + compile exit 0 (2442 / 1081 / 184); `-am` suite 1857 run / 0 F / 0 E / 6 S;
  Checkstyle delta 0; 11 mutation reds quoted (a–g, unreadable insert, effects, ordering, window intruder).
- **Evidence re-run (Leader, non-author): VERIFIED** — wipe + `mvn -o -pl marlo-data,marlo-web -am test`: exit 0,
  2442 / 1081 / 184, 1857 / 0 / 0 / 6.
- **Consumers:** grep hit only the three changed files; parity tests (Partner 7, Otp 3, PasswordSwitch 2) green.
- **Reviewer: FAIL** —
  1. **Discovered Issue:** For AC-008 case (c), the MIG-002 failure message names the file but never the key
     (`"<file>: an UPDATE on parameters sets section_id — set the section in the INSERT that creates the key, and
     move an existing key from the Super Admin Specificities screen."`). The fixture has a literal key `k_c`; the
     gate does not report it, and `ac008cAnUpdateThatSetsTheSectionFails` asserts only `GATED, "UPDATE",
     "section_id", "Specificities screen"`. **Violated Rule:** `requirements.md` §6 AC-008 "then the gate fails
     naming file and key, and says how to fix it". **Remediation:** in `scanUpdate`, when the `WHERE` holds
     `[alias.]key = '<literal>'` or `` `key` IN (…) ``, carry the literal key(s) into the finding and message;
     otherwise state that the key is the one(s) its WHERE selects, still failing; add `"k_c"` to the ac008c
     assertion.
  - **ADVISORY:** conditional SELECT creations count as created (`WHERE 1 = 0`); sub-select alias qualifier not
    matched to FROM alias (fails loudly at migrate); later UPDATE/DELETE on `parameter_sections` renaming a code not
    tracked; loader drops non-text effect values (T03 loader, outside diff); comment why `Finding.equals` omits
    `position`.
- **spawns:** implementer#1 33 calls, 180,093 tokens, ended complete; reviewer#1 14 calls, 97,310 tokens, ended fail.

### CHG-SPECSECT-001-T10 — Gate rewrite — PASS (2026-12-16, attempt 2)

- **Attempts:** 2 (attempt 1 Reviewer FAIL: MIG-002 message without the key, AC-008 (c); attempt 2 PASS). Effort
  high → xhigh. Skills: `marlo-verify`, `tdd`.
- **Files changed:** `SpecificityMigrationScanner.java`, `SpecificityMetadataGateTest.java`,
  `SpecificityMigrationScannerTest.java` (all test sources; cumulative +795 / −66, net +729).
- **Attempt 2:** `scanUpdate` reads literal keys from the `WHERE` (`[alias.]key = '<lit>'`, `key IN (…)`), one
  finding per key; otherwise the message reads "for the key(s) its WHERE selects" and still fails. Tests: ac008c
  asserts `'k_c'` (plain, join, `:=`); `IN ('k_c1','k_c2')` → 2 failures; `WHERE id > 3` → fallback; the
  seed-gated-from-DDL test now checks every failure's prefix and `'crp_activities_module'`.
- **Reds (attempt 2):** before the code, 3 failures on the behavioural assertions (`… should contain 'k_c'`,
  `expected:<2> but was:<1>`, `should contain the key(s) its WHERE selects`); falsifier `sectionUpdate(key)` →
  `sectionUpdate(null)` → 3 reds (ac008c, IN test, seed test), restored (`cmp` identical).
- **Implementer verification:** wipe + `-am test` exit 0, Compiling 2442 / 1081 / 184; 1859 run / 0 F / 0 E / 6 S;
  Checkstyle 8.18 delta 0; hygiene ok.
- **Evidence re-run (Leader, non-author): VERIFIED** — same wipe + `mvn -o -pl marlo-data,marlo-web -am test`:
  exit 0, 2442 / 1081 / 184, 1859 / 0 / 0 / 6.
- **Reviewer: PASS** — key extraction only shapes the wording of a finding that is always added; every AC-008
  case (a)–(f) names file + key + fix and has a reverted version that passes. ADVISORY: `whereKeys` may name a
  sub-select's key or only part of an `OR` (gate still fails; restrict to the WHERE's depth and fall back on `OR`);
  comment the early `return` after a `section_id` hit. Attempt-1 advisories stand (conditional SELECT creations,
  alias qualifier, later rename/delete of a code untracked, loader drops non-text effects, `Finding.equals`
  comment).
- **Requirements covered:** MIG-001, MIG-002, MIG-003 (incl. ordering), MIG-004 (gate half), MIG-005, AC-008
  (a)–(f), I-8 window; P-25 settled (real run over a fixture folder).
- **Implementer assumptions (verbatim gist):** exempted files skip the unreadable-insert failure but their readable
  creations count; dynamic-SQL / procedure inserts are not seen (fails safe); a sub-select with extra conditions or
  `LIMIT 1` is unreadable (per design); one finding per key, so a gated many-key UPDATE lists many lines.
- **spawns:** implementer#1 33 calls, 180,093 tokens, ended complete; reviewer#1 14 calls, 97,310 tokens, ended
  fail; implementer#2 36 calls, 155,839 tokens, ended complete; reviewer#2 7 calls, 65,001 tokens, ended complete.
- **Running budget (since `b950127a5c`, excluding docs):** tasks 10/12; LOC +5,594 of ≈ 6,000 (firm cap); review
  rounds 22 of 18–24. Remaining: T11 (docs), T12 (live HITL).

## Pending Items For staging (T11)

Recorded by the T11 docs sweep. None is applied on this spec branch: each site is a shared or constitutional file
(`CLAUDE.md` "Default Branch & Shared-File Write Discipline"). Apply them on `staging`.

| # | File | Stale text | Change to apply |
|---|---|---|---|
| 1 | `docs/trd/trd.md:950` (MO-1) | "Exactly 5 change sites, all enumerated in `AGENTS.md`: one Flyway migration, both `APConstants.java` copies, the `BaseAction.hasSpecificities` guard, the FTL condition" | A specificity's change sites gain "its migration assigns `section_id` by code" and "its entry in `specificity-metadata.json` (effects)". Supersedes the CHG-SPECGATE-001 wording "metadata entry with area" (design.md section 13) |
| 2 | `AGENTS.md` "Specificity Implementation Guide" (lines 89-190: steps 1-6 and the step 6 checklist) | The guide has no metadata or section step | Add a step: "assign a section by code in the `parameters` INSERT (`(SELECT id FROM parameter_sections WHERE code = '<code>')`, never a numeric id; create a new section with `INSERT INTO parameter_sections` in an earlier migration); add an effects entry in `specificity-metadata.json`". Add the matching checklist line; step 1's INSERT template gains the `section_id` column |
| 3 | Kaizen entry `docs/specs/kaizen/changes--specificity-metadata-gate.md:143` (pending apply item for `AGENTS.md`) | Proposes a guide step "Add the key to `specificity-metadata.json` with an existing `area` and its real `effects`" | When that kaizen item is applied on `staging`, use the sections wording of item 2 instead of "an existing `area`". Fold items 2 and 3 into one `AGENTS.md` edit |

Other sites swept and found current (no pending edit): `CLAUDE.md` (only a pointer to the guide, line 31), `docs/prd.md`,
`docs/ux-ui/design.md`, `docs/infrastructure.md`, `docs/akili.md`, `reports/ai-context/*` (no hit for area,
metadata or sections of the Specificities tab).

Code finding (not edited here, code is out of T11 scope): `CrpParametersAction.java:239` still logs "Specificities
without metadata, shown under Other; ..." although a row without a JSON entry now stays in its section. The log
text is stale; `agent-context.md` documents it as such. Candidate for a later one-line fix.

## T11 — Docs and supersession sweep — PASS (2026-12-16, attempt 1)

- **Status:** PASS · **Attempts:** 1 · **Effort:** medium · **Skills:** `cognitive-doc-design`
- **Files changed:** `docs/specs/domain/parameters/agent-context.md`; `execution.md` (the "Pending Items For staging
  (T11)" section above).
- **Red run (before any edit):** `grep -n "area" docs/specs/domain/parameters/agent-context.md` → lines 248, 257,
  258, 267, 270 (per-key `area`, `areas`, `marloParameters.area.<area>`, "pick an existing area"). After the edit:
  259 (image crop, unrelated), 267 and 298 (supersession statements).
- **Falsifier:** an appended `marloParameters.area.projects` line was listed by `grep -n "marloParameters\.area"`;
  file restored, `cmp` identical to the backup.
- **Sweeps (verbatim commands in the Implementer report; hit dispositions):**
  - Forward `git grep -n -E "areaOrder|marloParameters\.area|existing area" -- . ':!docs/specs/archive'`: kept —
    this spec's own docs (history), `V2_6_0_20261215_1512__SeedParameterSections.sql:3` (comment in an applied
    migration; editing changes its checksum), `MarloParametersTemplateParseTest.java:143` (asserts the retired
    tokens are gone), `agent-context.md:298` (supersession statement). No live reader remains.
  - Code identifiers (`getArea|data-area|"area"|spec-group|…`) over `marlo-web`/`marlo-data`: unrelated uses kept
    (`getAreaID`, POWB areas, innovations `data-area-*`, vendor libraries); `spec-group*` is the new section grouping.
  - Paraphrases ("functional area", "by area", "area chip/filter/order", "existing area", …) over active docs,
    `AGENTS.md`, `CLAUDE.md`, `reports/`: two unrelated hits only.
  - Backward `SPECPREV-001|SPECGATE-001|DA-001|specificity-previews|specificity-metadata-gate`: active docs —
    only `agent-context.md` (updated); `kaizen/changes--specificity-metadata-gate.md:143` stale → pending item 3;
    code comments already current or accurate history.
- **Evidence re-run (Leader-inline):** VERIFIED — `git diff --stat` (2 files, +96 / −28, no shared or constitutional
  file), the forward grep (same 3 non-spec hits) and the backward grep (same hit list).
- **Reviewer:** PASS — every code fact in `agent-context.md` checked against the worktree (DDL and seed names, FK,
  validator pattern and reserved codes, seven history events, both actions and menu entries, POST-only writes, gate
  baseline and rules, effects-only JSON); pending items match design §13.
- **ADVISORY (not gating):** gate paragraph should add "or earlier in the same file" (the scanner accepts it);
  say "no `section_id` (absent or NULL)"; rewrap one ~150-char line; when items 2 and 3 are applied on `staging`,
  make sure the kaizen apply does not also write the old "existing `area`" wording.
- **Requirements covered:** OPS-003; Decision Log supersession sweep (CHG-SPECPREV-001 D1 / DA-001, CHG-SPECGATE-001
  area rule).
- **Issues encountered:** stale log text at `CrpParametersAction.java:239` recorded as a code finding, not edited.
- **spawns:** implementer#1 21 calls, 138,364 tokens, ended complete; reviewer#1 22 calls, 75,475 tokens, ended
  complete.
- **Running budget (since `b950127a5c`, excluding docs):** tasks 11/12; LOC +5,594 of ≈ 6,000 (firm cap, T11 is
  docs only); review rounds 23 of 18–24. Remaining: T12 (live HITL).

## Pending Items For staging — addendum (2026-12-16, found during T12)

The T11 sweep recorded `docs/ux-ui/design.md` as current; it is not. Rule 8-03 asks for the new screen and
components to be listed. The file is constitutional, so the items are recorded here and applied on `staging`.

| # | File | Gap | Change to apply |
|---|---|---|---|
| 4 | `docs/ux-ui/design.md` §4.13 Super Admin | No row for the new screen | Add `superadmin/specificitySections.ftl` · Operate · `button[name="save"]` · note: sections catalog, no delete, code read-only after create |
| 5 | `docs/ux-ui/design.md` §8.6 Screen namespaces | No row for the two scoped stylesheets blocks | Add `.specificitySections` (sections screen) and `.crpParameters` `spec-*` (Specificities tab), both in `superadmin/superadmin.css`, palette: shared tokens (89 `var(--marlo-*)`, 0 literals), breakpoint: none of their own |
| 6 | `docs/ux-ui/design.md` §8.5 Redesign components | New components not listed | Add the filter chip (`button[aria-pressed]` + count), the `role=switch` toggle ("Only enabled"), the active-filter summary with "Clear all" (`aria-live`), and the up/down order control, with their `superadmin.css` selectors |

## T12 — Live verification — run 1 (2026-12-16): PRODUCT_BUG found, owner decision

- **Setup:** `zz_specprev` restored to its pre-spec state (section objects and their two `schema_version` rows
  dropped; 266 rows / 87 keys; `custom_parameters` equal to `zz_parity_cp_start`); clean `install` at `e4553d54e2`
  (2442 / 1081 / 184); Flyway applied 1502 + 1512 at startup. Evidence: `probes/t12-live-verification.md`,
  `probes/t12-history.tsv`.
- **Results:** AC-001, AC-003 (5 refusals with nothing persisted; create / rename / reorder / deactivate), AC-004,
  AC-005, AC-006 (14/14), AC-007 (4/4 + new tab), AC-010 XSS and anonymous POST, the six GET-with-save probes,
  AC-011, AC-012 and the T01 consumers passed as recorded in the probe file.
- **Not run:** logged-in non-Super-Admin session (one local account); the T07 binding-falsifier mutation.
- **PRODUCT_BUG:** the seed leaves `parameter_sections.description` NULL, the sections form posts "", and
  `ParameterSectionManagerImpl` (line 143, `Objects.equals(oldDescription, saved.getDescription())`) treats NULL vs
  "" as a change: the first save rewrites all 12 descriptions to "" and writes 12 `SECTION_DESCRIPTION_CHANGED` rows
  nobody made (history ids 1–12).
- **Budget tripwire:** review rounds 23 of 18–24; the fix plus the T12 review takes the run to about 26.
- **Owner decision (2026-12-16):** "sí, arregla el defecto y añade los pendientes" — fix in this spec, review-round
  overrun to about 26 accepted; pending items 4–6 added above. Questions on the non-admin session and the T07
  mutation run remain open.

## T12 fix — Blank section description stored as NULL — PASS (2026-12-16)

- **Scope:** the PRODUCT_BUG of T12 run 1, owner-approved fix inside this spec. Effort high; skills `marlo-verify`,
  `tdd`, `error-handling-patterns`.
- **Files changed:** `ParameterSectionManagerImpl.java` (new private `blankToNull`; `createSection` stores it;
  `updateSection` stores the normalized value and compares old and new normalized values);
  `ParameterSectionManagerImplTest.java` (+5 cases).
- **Red before the fix:** `Tests run: 12, Failures: 4` — "NULL to empty is not a change, so nothing is audited",
  "NULL to blank is not a change, so nothing is audited", `expected null, but was:<>` ×2.
- **Falsifier:** `updateSection` without `blankToNull` on the posted value → `Failures: 3`; restored, `cmp` identical.
- **Implementer verification:** wiped `install` exit 0, compiled 2442 / 1081 / 184; 1864 run, 0 failures, 6 skipped;
  Checkstyle delta 0.
- **Evidence re-run (Leader-inline):** VERIFIED — same command, exit 0, 2442 / 1081 / 184, 1864 / 0 / 0 / 6,
  `ParameterSectionManagerImplTest` 12 / 0.
- **Reviewer (conformance + reliability/risk):** PASS — both write paths normalize; NULL / "" / whitespace never
  audited; real changes audited once; a stored "" normalized to NULL is a storage-form change, not a description
  change under OPS-001; no other writer of `ParameterSection.description`.
- **ADVISORY:** `trim()` does not strip U+00A0 (consider `isBlank()`); history rows 1–12 written in the T12 run-1
  environment are known noise (that database was reset, so they no longer exist there); an optional test for a stored
  "" posted as "".
- **Live re-check:** see the re-check table in `probes/t12-live-verification.md`: first save writes only
  `SECTION_CREATED`, the 13 descriptions stay NULL; a real change and its clearing write one row each.
- **Implementer assumption (verbatim gist):** the stored old value is normalized too, so a legacy stored "" vs a
  posted "" writes no row; databases already holding "" are not repaired (no migration).
- **spawns:** implementer#1 15 calls, 102,299 tokens, ended complete; reviewer#1 8 calls, 51,286 tokens, ended
  complete.
- **Running budget (since `b950127a5c`, excluding docs):** tasks 11/12 (T12 open); LOC +5,667 of ≈ 6,000 (+73 net
  for the fix); review rounds 24 of 18–24 (overrun to ~26 accepted by the owner 2026-12-16). Remaining: the T12
  review and HITL pause; open questions on the non-admin session and the T07 mutation run.

## T12 — Live verification — PASS, HITL pending (2026-12-16)

- **Scope:** all AC rows of tasks.md §5 on `zz_specprev`; evidence in `probes/t12-live-verification.md` (run 1 on
  `e4553d54e2`, re-check, non-admin session, T07 falsifier and re-review evidence on `d8bb4de9e5`),
  `probes/t12-history.tsv`, `probes/before-groups.tsv`, `probes/parity-run*-after.tsv`, `probes/t09-filter-walkthrough.js`.
- **Non-admin (AC-010):** the local account's SuperAdmin roles removed temporarily (backup, restore, diff 0); both
  screens and both saves answer *Permission denied*; nothing persisted.
- **T07 binding falsifier:** mutation applied at the HTTP layer (selects named `crps[i].parameters[j].parameter.section.id`,
  mirror handler unbound, no `sectionAssignments`). **Observed red differs from the prediction:** not "last block
  wins" but the reassignment lost entirely (3 rows unchanged, 0 history rows), because `CrpParametersAction.save()`
  replaces each posted `Parameter` with the one read by id (`CrpParametersAction.java:321`). Recorded as the observed
  value (Falsifiability item 8). The DD-5 rationale in design.md ("last block wins") is therefore inexact: recorded
  here as a pending correction for the owner, not edited (no approved-meaning change).
- **Reviewer round 1 (round 25): FAIL**, evidence gaps only:
  1. AC-012 count was warm, and the probe claimed "no Java change since" (false);
  2. AC-004 "no `custom_parameters` row changed" not observed;
  3. AC-006 sticky bar, AC-001 group order and AC-003 "move to first place" not shown.
- **Leader evidence added (no code change):** cold first load after restart 135 selects / exactly 1
  `from parameter_sections`; reassignment-only save of `crp_has_regions` → 3 rows section 8, 1 `KEY_REASSIGNED`,
  `custom_parameters` 0 changed lines of 1,738; sticky bar top 0 inside the viewport at 1366 and 1024 with the last
  group in view, overflow 0; group order identical to `group_order`; *Deliverables* moved to first (`sort_order` 1,
  `CATALOG_REORDERED` quoted in full, first up control disabled).
- **Reviewer round 2 (round 26): PASS** — every T12 AC clause has evidence, each negative clause observed, no
  Disqualifier triggered, scrub clean.
- **ADVISORY:** quote the stored `crp_lp6_active` value change from run 1 (or check at the owner review); correct
  DD-5's stated reason in design.md; non-admin sections POST lacks a history count; AC-006 fallback-combination
  counts not quoted; one-block AC-005 run not repeated; owner to check the dimmed Save button on the sections screen
  and the dev debug panel's `canEdit: false`.
- **Screenshots inspected by the Reviewer:** sections screen and Parameters › Specificities (local scratch, not
  committed: they show the session header).
- **spawns:** reviewer#1 27 calls, 85,492 tokens, ended fail; reviewer#1 (resumed) 1 call, 92,857 tokens, ended complete.
- **Running budget:** tasks 12/12 (T12 awaiting HITL); LOC +5,667 of ≈ 6,000; review rounds 26 (overrun to ~26
  accepted by the owner 2026-12-16) — at the accepted ceiling, no headroom left.
- **HITL (2026-12-16):** the owner reviewed the live screens (`specificitySections.do`, `marloParameters.do`
  Specificities tab) and approved them: "sí, apruebo las pantallas, cierra T12 y haz el commit". T12 closes **PASS**.
- **Pending items recorded at closure (not in this spec's scope):**
  - **Visual alignment debt.** Both screens follow the approved "existing superadmin look" (design §8) with shared
    `--marlo-*` tokens only, but do not reuse the §8.5 component shapes: the legacy `.button-save` fixed bar instead
    of a sticky save bar with state, own move/switch buttons instead of `.prq-btn`, no `.prq-card`. Owner decision
    2026-12-16: handle it in a follow-up spec on this same branch, before the staging merge (one QA cycle).
  - **DD-5 rationale.** design.md DD-5 says row binding would make "the last block win"; the T07 falsifier showed the
    row-bound section is discarded at `CrpParametersAction.java:321`. Correct the stated reason when the spec is
    archived (the decision itself stands).

## Summary (2026-12-16)

- **Tasks:** 12 of 12 `[x]` (T01–T12), all closed on a Reviewer PASS; one PRODUCT_BUG found live in T12 and fixed in
  `d8bb4de9e5`.
- **Budget:** LOC +5,667 of ≈ 6,000; review rounds 26 against a budget of 18–24, overrun to ~26 accepted by the owner
  on 2026-12-16.
- **Open after execution:** joint QA and the merge decision (owner); kaizen apply; the staging pending items 1–6
  recorded at T11; the `global.js:128` follow-up; cleanup of `zz_specprev` (incl. `zz_parity_cp_start`) and the
  worktree.
- **Closed since (validation 2026-12-16, R4):** the visual-alignment follow-up was delivered as CHG-SUPREDES-001
  (archived); the `CrpParametersAction:239` stale log text was removed with the metadata code by CHG-SPECSIMP-001.
