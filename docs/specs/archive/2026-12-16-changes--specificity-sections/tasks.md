# Specificity Sections Catalog — Tasks

**Spec ID:** CHG-SPECSECT-001
**Status:** Done (validated 2026-12-16)
**Owner:** IBD Team — Kenji Tanaka
**Last Updated:** 2026-12-15
**Implements design:** docs/specs/changes/specificity-sections/design.md
**Branching:** `feature/specificity-previews` (worktree `../MARLO-specificity-previews`), shared with previews + gate, one QA cycle
**Target merge:** staging, together with CHG-SPECPREV-001 and CHG-SPECGATE-001

> **Answer first.** Twelve tasks in four groups.
>
> | Group | Tasks |
> |---|---|
> | Data | T01 schema + entities, T02 seed, T04 managers + history |
> | Sections screen | T05 action + validator, T06 FTL/JS/CSS |
> | Parameters screen | T07 DB grouping + reassignment, T03 JSON without area, T08 filter bar markup + wiring, T09 new filter behaviour + fragment |
> | Gate, docs, live | T10 gate rewrite, T11 docs sweep, T12 live verification |
>
> Run **sequentially** in one session, in the order of §4. Every task's commit leaves both screens working
> (judgment round 1, W-4). No task is `skip-eligible`.

## 1. Execution Context

| Item | Value |
|---|---|
| Approval | Tasks gate approved by the owner 2026-12-15 (after judgment-day APPROVED) |
| Worktree | `../MARLO-specificity-previews`. Never switch branches in the main checkout |
| Java | 17 (`marlo-parent/pom.xml`) |
| Local run | `mvn -q -o -pl marlo-web -am package -DskipTests`, then `mvn -o -pl marlo-web cargo:run` (memory: second instance; **never** `run-marlo-java17.sh`) on `127.0.0.1:8080`, DB `zz_specprev` |
| Throwaway DBs | `zz_specprev` (AICCRA copy) for live checks. For T02 (D6): a real-data copy, a `marlo-migration` clean copy (schema without the assumed rows), and a
  fork-like copy with keys deleted. Copy and drop through `marlo-migration` |
| **Concurrency** | **Stop the running `cargo:run` before any Maven build or test run** (CLAUDE.md *Concurrency*: builds compete for `target/`). Restart it only for live checks |
| Migration filenames | `V2_6_0_<date +%Y%m%d_%H%M>__CreateParameterSections.sql` and `…__SeedParameterSections.sql`, taken from the real clock at T01/T02 (`marlo-migration`); the seed's minute is later than the DDL's |

## 2. Pre-flight Checklist

- [x] `requirements.md`, `design.md`, `tasks.md` approved by the owner.
- [x] **Before-state baseline (blocks T02), captured by the Leader** read-only on `zz_specprev` at `32ecfac691`:
  - the key → area map the current code computes (JSON entry, else `other`) for every `parameters.key` with
    `category = 2`;
  - the group order;
  - saved to `docs/specs/changes/specificity-sections/probes/before-groups.tsv`, with credentials and paths
    scrubbed (hard rule 12).
- [x] **Save-parity baseline (blocks T07):** the `custom_parameters` dump after the AC-005 save script run on a
  fresh copy at `32ecfac691`, kept in `probes/`.
- [x] Working tree clean apart from this spec folder; branch 2 commits ahead of origin, not pushed (owner: no push).

## 3. Task List

### CHG-SPECSECT-001-T01 — Schema migration, entities, mappings, DAOs

- **Status:** [x] · **Size:** M · **Depends on:** —
- **Requirements:** DA-001; DA-006 (column sizes, unique code); OPS-001/002 (history table exists); FN-001
- **Design:** §5.1–5.3, §4 (data rows), DD-1, DD-3; P-13, P-14
- **Scope:**
  - `V2_6_0_<ts>__CreateParameterSections.sql`, DDL only:
    - `parameter_sections`, `parameter_section_history`, and `parameters.section_id` with FK and index;
    - every statement guarded (`IF NOT EXISTS`, `information_schema` checks);
    - no DML, no numeric ids;
    - engine, charset and constraint names per `V2_6_0_20261022_0058…:12-29`.
  - `ParameterSection` (extends `MarloAuditableEntity`; **no** `IAuditLog`, design §7.2 / W-2) and
    `ParameterSectionHistory` models, with hbm.xml mappings. Audit columns are mapped **without**
    `not-null` (design §5.1, W-8). `active_since` is `NULL DEFAULT CURRENT_TIMESTAMP`. The code index is
    unique on the table's case-insensitive collation.
  - `Parameter.section` many-to-one, lazy. Register both hbm files in `hibernate.cfg.xml`.
  - DAOs and MySQL impls: `ParameterSectionDAO` (`find`, `findAll` ordered by `sort_order`, `findByCode`,
    `save`, plain `saveEntity` / `update` only), `ParameterSectionHistoryDAO` (`save`), and
    `ParameterDAO.findAllByKey(key)` (HQL, all unit types, `category = 2`).
    `findAll` returns an empty list, never null (unlike `ParameterMySQLDAO.java:62-68`).
  - GPL header on every new Java file.
  - Backend route: `stack other; implement lead existing design support none — project conventions; test-suite lead the spec's scenarios support none — project conventions`
- **Tests:**
  - migration applied twice on a throwaway copy of `zz_specprev` and on a clean DB; the second run changes
    nothing (`CHECKSUM TABLE` before/after);
  - on the copy, one HQL query through each new or changed mapping (`from ParameterSection`,
    `from ParameterSectionHistory`, `from Parameter p where p.section is null`). Boot alone proves nothing,
    because `hbm2ddl` validate is off (design P-24).
- **Falsifier:**
  - remove the `information_schema` guard around `ADD COLUMN` → the second run fails with `Duplicate column
    name 'section_id'`;
  - misspell the `section_id` column in `Parameters.hbm.xml` → the `from Parameter` query fails with an
    unknown-column SQL error, while boot still succeeds.
- **Red run:** `predicted — greenfield artifact (observed in T01)`. Both reds are quoted verbatim in `execution.md`.
- **Disqualifier:** a "second run changes nothing" claim made on a database where the first run failed half-way
  is not evidence. Show the first run's success line first.
- **Consumers:** `parameters` readers, P-9: 3 comment-only hits for `from parameters`; native SQL with explicit
  columns in `OtpChallengeMySQLDAO.java:78-83` and `RoleMySQLDAO.java:53`. Both stay compatible with a new
  nullable column, and T12 re-checks them by logging in and through the roles screen.
- **Review:** `full`. Schema change on a hot table.
- **Skills:** `marlo-migration`, `marlo-verify`
- **Done when:** clean compile; Checkstyle delta 0; both runs on both DBs quoted; the three mapping queries
  quoted; no hardcoded id (`grep -nE "[^_a-z]id *= *[0-9]" <file>` → 0); `grep -c IAuditLog` on the new model
  → 0.

### CHG-SPECSECT-001-T02 — Seed + backfill migration

- **Status:** [x] · **Size:** M · **Depends on:** T01, Pre-flight baseline
- **Requirements:** DA-002, DA-003 (incl. BUT: no numeric id), DA-004 (seeded state), FN-002, FN-007 (English names)
- **Design:** §5.4, DD-2; P-3, P-19
- **Scope:**
  - `V2_6_0_<ts>__SeedParameterSections.sql`, DML only:
    - 12 `INSERT … SELECT v.* FROM (SELECT '<code>' AS code, '<name>' AS name, <n> AS sort_order) v WHERE NOT
      EXISTS (code)` statements, in JSON order. Each name equals the value of `marloParameters.area.<code>` at
      `32ecfac691` (`global.properties:2505-2516`);
    - one `UPDATE … JOIN … WHERE category = 2 AND key IN (…) AND section_id IS NULL` per section.
  - The key lists are generated from `specificity-metadata.json` at `32ecfac691` by a throwaway script kept
    outside the repo; the script's output is pasted into the SQL.
  - Backend route: `stack other; implement lead existing design support none — project conventions; test-suite lead the spec's scenarios support none — project conventions`
- **Tests:**
  - (1) `zz_specprev` copy: after the seed, the computed key → section-code → **section name** map equals
    `probes/before-groups.tsv` (every key, the order, and the visible group name), via `diff` (I-2);
  - (2) clean DB in the `marlo-migration` sense (schema + T01, no `parameters` rows) and the real-data copy of
    (1): the seed succeeds; on the real-data copy every category-2 row of a listed key gets its section (D6);
  - (3) fork-like copy with 10 keys deleted: the seed succeeds and those keys match nothing;
  - (4) second run on each DB: 0 rows affected.
- **Falsifier:**
  - move `crp_lp6_active` into the `reports` list → diff (1) shows exactly that line;
  - drop `AND section_id IS NULL` and pre-set one key to `reports` → rerun (4) reports 1 affected row.
- **Red run:** `predicted — greenfield artifact (observed in T02)`. Both reds are quoted.
- **Disqualifier:** a diff against a baseline captured after T01 ran is no evidence, because the baseline must
  come from `32ecfac691`. A coverage count of 87 from the script alone does not count; count the keys in the
  SQL itself.
- **Consumers:** none outside the DB. The gate (T10) reads this file as its new baseline. *Correction
  2026-12-15 (T02 follow-up):* `PartnerRoutingSpecificityParityTest` also reads the migrations folder and counted
  this file as a second seed of `partner_requests_to_clarisa`; its detector was narrowed to `INSERT INTO parameters`.
- **Review:** `full`. Production-data migration.
- **Skills:** `marlo-migration`, `marlo-verify`
- **Done when:** the four tests and the two reds are quoted; `grep -c` of keys in the SQL = 87; no numeric id.

### CHG-SPECSECT-001-T03 — Metadata without area

- **Status:** [x] · **Size:** S · **Depends on:** T07 (grouping must already come from the DB, so the FTL no
  longer reads `areaOrder` when area is removed; W-4)
- **Requirements:** MIG-004 (JSON half), D2/DD-8 (area removed)
- **Design:** §9, DD-8; P-15
- **Scope:**
  - Remove `areas` and `area` from `specificity-metadata.json`.
  - Remove area handling from `SpecificityMetadata` / `SpecificityMetadataLoader` (`areas`, `areaOf`,
    `Declaration.area`, `unknownAreaKeys`, area-order output).
  - Rewrite `SpecificityMetadataTest`: drop the area assertions and the `marloParameters.area.*` i18n-key
    assertions; keep effects, preview-pair and i18n checks for effects.
  - Retire the `marloParameters.area.*` keys from `global.properties` in the same commit as the test rewrite
    (moved here from T07, R-1), so no intermediate commit leaves the suite red.
  - Backend route: `stack other; implement lead existing design support none — project conventions; test-suite lead the spec's scenarios support none — project conventions`
- **Tests:** `SpecificityMetadataTest`, run with `-am`.
- **Falsifier:** put an unknown effect `"sms"` on one key → the test fails naming the key (this falsifier
  exists at specify time: the effect-validity assertion is already in the suite).
- **Red run:** Not run at specify time, because the running `cargo:run` shares `target/` (Concurrency). The
  first step of T03 runs it on unchanged code and quotes the red before any edit.
- **Disqualifier:** a green suite in which the test class count dropped (a deleted test class) is no evidence.
  Quote the Surefire count before and after.
- **Consumers:** P-15 grep. `SpecificityMetadata.java`, `SpecificityMetadataLoader.java`,
  `SpecificityMetadataTest.java`, `specificity-metadata.json`, `global.properties` (area keys) here; `marloParameters.ftl`,
  `marloParameters.js`, `superadmin.css`, `global.properties` (`section.*` keys) in T07–T09; `SpecificityMetadataGateTest` in T10.
- **Review:** `checklist`
- **Skills:** `marlo-verify`
- **Done when:** clean compile, suite green with counts quoted, falsifier red quoted, `grep -n '"area' <json>` → 0;
  `grep -n "areaOrder\|areaByIndex" marlo-web/src/main/webapp/WEB-INF/global/views/superadmin/marloParameters.ftl`
  → 0 before the edit (screen-works check).

### CHG-SPECSECT-001-T04 — Managers and history (catalog save, reassignment)

- **Status:** [x] · **Size:** M · **Depends on:** T01
- **Requirements:** FN-004, FN-005 (code never copied), FN-006 (no delete; deactivation keeps links), FN-009,
  DA-004, OPS-001, OPS-002
- **Design:** §5.3, §7.2, DD-3, DD-4; P-3, P-4, P-20, P-22
- **Scope:**
  - `ParameterSectionManager` + impl: `findAll`, `findByCode`, and `saveCatalog(posted, user)`, which is
    `@Transactional`. It creates from a whitelist (code, name, description, active, order from position), updates,
    never deletes, and writes history rows per the event table in design §5.3. A reorder writes one
    `CATALOG_REORDERED` row.
  - `ParameterManager.reassignSection(key, sectionId, user)`, `@Transactional`: loads the rows with
    `findAllByKey`, returns early when there is no change, unifies mixed rows, and writes `KEY_REASSIGNED`.
  - Unit tests with mocked DAOs (Mockito, per existing manager tests).
  - Backend route: `stack other; implement lead existing design support error-handling-patterns; test-suite lead the spec's scenarios support none — project conventions`
- **Tests:**
  - `saveCatalog`: create (only whitelisted fields copied); rename + reorder → two history rows
    (`SECTION_RENAMED`, one `CATALOG_REORDERED`); a code change attempted on an existing row is ignored; an
    unposted row is not deleted; deactivate → one row.
  - `reassignSection`: 3 rows of one key → all 3 updated plus one history row; same target → no write; mixed
    rows → unified, old value `mixed`; target null → section cleared, new value `none`.
- **Falsifier:**
  - copy `code` on update → the "code change ignored" test fails;
  - update only the first row of the key → the "all 3 updated" test fails;
  - delete unposted rows → the "not deleted" test fails.
- **Red run:** `predicted — greenfield artifact (observed in T04)`. The reds are quoted.
- **Disqualifier:** a test that asserts the mock was called, without asserting the arguments (section on each
  row, history event and values), proves the plumbing, not the behaviour.
- **Consumers:** `ParameterManager` implementers and mocks: `grep -rln "ParameterManager" marlo-web/src/test
  marlo-data/src/test`, run in the first step. Any test that implements the interface gets the new method.
- **Review:** `full`. Audited write path, transactions.
- **Skills:** `marlo-verify`, `error-handling-patterns`, `tdd`
- **Done when:** clean compile; Checkstyle delta 0; tests green with `-am`; three reds quoted;
  `@Transactional` present on both write methods (grep quoted).

### CHG-SPECSECT-001-T05 — Sections action, validator, mapping, menu

- **Status:** [x] · **Size:** M · **Depends on:** T04
- **Requirements:** FN-004, FN-005, FN-006 (AND: no delete, no code edit), DA-006 (BUT: duplicate code, duplicate
  name any case, empty name, bad code), SEC-001
- **Design:** §6, §7.3, DD-6; P-11, P-12
- **Scope:**
  - `SpecificitySectionsAction` modelled on `CustomLocationsAdminAction`, without `deleteRemoved…`:
    - `prepare` loads on GET and leaves the list empty on POST;
    - `validate()` runs only when saving;
    - `save()` checks `canAccessSuperAdmin()`.
  - `SpecificitySectionValidator`: field errors under `specificitySections.error.*` keys. The package follows
    the closest existing superadmin validator, or `validation/` root (quote the choice).
  - Struts mapping in `struts-superadmin.xml` (`superAdminStack`, `input`, redirect `success`).
  - Menu entry in both branches of `menu-superadmin.ftl`.
  - Backend route: `stack other; implement lead existing design support error-handling-patterns; test-suite lead the spec's scenarios support none — project conventions`
- **Tests:** validator unit test for each BUT clause of DA-006: duplicate code against the DB in a different
  case (`Projects` vs `projects`); duplicate code in the post; reserved codes `other`, `none`, `mixed`, and `Other` / `MIXED` in mixed case (R-4B); name
  duplicated with different case against the post and against the DB; blank / whitespace name; 101-char name;
  codes `1abc`, `a`, `a-b`, and a 51-char code; plus one valid row.
- **Falsifier:**
  - compare names case-sensitively → the case test fails;
  - drop the reserved list → the `other` test fails;
  - skip the trim → the whitespace test fails;
  - widen the regex to `^[a-z]\w*$` → `a` and the 51-char code pass, and the tests fail.
- **Red run:** `predicted — greenfield artifact (observed in T05)`. The reds are quoted.
- **Disqualifier:** validator tests alone do not prove `validate()` runs only on save, or that errors block
  persistence. T12 checks that live (AC-003 refusals persist nothing).
- **Consumers:** `menu-superadmin.ftl` is included by every superadmin screen. T12 opens two of them, in both
  the AICCRA and the non-AICCRA branch.
- **Review:** `full`. New write action and authorization.
- **Skills:** `marlo-verify`, `error-handling-patterns`
- **Done when:** clean compile; Checkstyle delta 0; validator tests green; reds quoted; mapping uses
  `superAdminStack` (quoted).

### CHG-SPECSECT-001-T06 — Sections screen view

- **Status:** [x] · **Size:** M · **Depends on:** T05
- **Requirements:** FN-004, FN-005 (reorder, toggle, read-only code), FN-006 (no delete control), SEC-002
  (escaped), UI-001, UI-002 (keyboard reorder, switch state), UI-004
- **Design:** §8.2, §8.3
- **Scope:**
  - `specificitySections.ftl`, with the layout of `marloLocations.ftl`:
    - HTML escaping on name and description;
    - code input `readonly` for persisted rows.
  - `specificitySections.js`:
    - add row; move up/down; active switch;
    - `updateIndexes` before submit.
  - CSS in `superadmin.css`, and i18n keys (doubled apostrophes).
  - Cache-busting params on the new and changed assets.
  - FreeMarker parse-only test for the new FTL (precedent `MarloParametersTemplateParseTest`).
  - Design route: `impeccable-bridge`, page mode admin data screen. Environment class recorded per
    `design-routing.md`. `platform: web`.
- **Tests:** FTL parse test; cache-bust check; i18n review; **escape check** (amended 2026-12-15, T06 pivot,
  P-21): a template test asserts every section name / description interpolation keeps the auto-escaping — no
  `?html`, `?no_esc`, `noautoesc` or `output_format` change — and the harness escapes `${v}` in text and in an
  attribute (design §7.3, C-1).
- **Falsifier:**
  - close one macro with `/>` → the parse test fails (CHG-PARTUNIT-001 T07 class);
  - make one name interpolation opt out (`?no_esc`) → the escape test fails on that interpolation.
- **Red run:** `predicted — greenfield artifact (observed in T06)`. The red is quoted.
- **Disqualifier:** a parse-green FTL is not a rendered screen. Rendering, escaping, keyboard and widths are
  proven in T12.
- **Consumers:** none (new files). `superadmin.css` is shared by every superadmin screen, so new rules are
  scoped under a screen class (grep the selectors, 0 hits outside the new markup).
- **Review:** `checklist`
- **Skills:** `impeccable-bridge`, `marlo-verify`
- **Done when:** parse test green; cache-bust ok line quoted; i18n reviewed; the Design-route evidence sentence is
  recorded in `execution.md`.

### CHG-SPECSECT-001-T07 — Parameters screen: DB grouping and reassignment

- **Status:** [x] · **Size:** M · **Depends on:** T02, T04, T06, Pre-flight save-parity baseline (T03 follows T07, W-4)
- **Requirements:** FN-002, FN-003, FN-007, FN-008, FN-009, FN-010 (AND: reassignment alone + with a value change),
  DA-005 (BUT: no soft-delete of hidden rows), NF-001, NF-002, SEC-001 (reassignment server-side)
- **Design:** §7.1, §8.1 (groups, row select), DD-5, DD-7; P-6, P-7, P-8, P-16
- **Scope:**
  - **First step:** settle P-23. Post one `sectionAssignments['<key>']` value through the running action and
    read the bound map (debug log or unit binding test); quote the result. If Struts does not bind it, stop
    and escalate (Pivot), because DD-5 rests on it.
  - `CrpParametersAction`:
    - `sectionGroups` built from one `findAll` of the whole catalog, issued **before**
      `parameterManager.findAll()` (design §7.1);
    - value parsing: null or blank → none, non-numeric → skip;
    - `sectionAssignments` map;
    - reassignment loop in `save()` after the values loop, with the two membership checks and null-safe WARN logs.
  - `marloParameters.ftl`:
    - groups loop over `sectionGroups`, with `data-section`;
    - row `select.spec-section-select[data-key]` with active sections, "None (Other)", and the disabled
      "(inactive)" option.
  - JS kept working in this commit: the group-count and group-toggle selectors in `marloParameters.js`
    (`:85`, `:123-139`, `:155`) move from `data-area` to `data-section`, and the existing filters keep working
    (W-4). Add the mirror of the select to the same key in other blocks, and the hidden
    `sectionAssignments['<key>']` input on change.
  - Every section name in the row select, the group headings and `data-*` attributes keeps the auto-escaping:
    no `?html`, `?no_esc` or `noautoesc` (design §7.3, C-1; amended 2026-12-15, P-21).
  - Add `marloParameters.section.*`. Update the parse test. The `marloParameters.area.*` keys **stay** in this
    commit: `SpecificityMetadataTest` (`:94-95`, run on the real files at `:150`) still asserts them until T03
    (R-1).
  - **POST-only save (owner decision 2026-12-15, T07 attempt 1 security FAIL):** `save()` as a whole refuses any
    non-POST request before any write (values loop and reassignment alike), as T05 does; a unit test shows a
    non-POST call hands nothing to any manager. POST behaviour is unchanged, so DA-005 save parity holds.
  - **Settle P-16:** with the Hibernate SQL log on, one screen load issues exactly one `parameter_sections`
    select and no per-row section select. Quote the counts.
  - Backend route: `stack other; implement lead existing design support error-handling-patterns; test-suite lead the spec's scenarios support none — project conventions`
- **Tests:** `MarloParametersTemplateParseTest` updated; action-level unit test of the assignment checks
  (non-specificity key, inactive or unknown section id, non-numeric value → skipped, no manager call; blank →
  none); escape test as in T06.
- **Falsifier:**
  - put the select inside `crps[i].parameters[j].parameter.section.id` → AC-004's two-block reload shows the
    last block winning;
  - accept an inactive section id → the unit test fails.
- **Red run:** `predicted — greenfield artifact (observed in T07)`. The unit-test red is quoted. The
  binding-falsifier red is observed in the T12 live run.
- **Disqualifier:** a save-parity diff taken against a baseline not from `32ecfac691` is no evidence. A query
  count taken with the second-level cache warm from a previous load is no evidence: restart, then do the first
  load.
- **Consumers:** `.spec-filter-*` and `data-area` hooks (`marloParameters.js`, `superadmin.css`, P-15), adjusted
  here and in T08/T09. `MarloParametersTemplateParseTest` pins the FTL and is updated here.
- **Review:** `full`. Save path.
- **Skills:** `marlo-verify`, `error-handling-patterns`, `impeccable-bridge`
- **Done when:** P-23 settled; clean compile; Checkstyle delta 0; tests green; P-16 counts quoted;
  `hasSpecificities` untouched (`git diff --stat` shows no `BaseAction.java`); screen-works check: search,
  effect filters and group counts still behave as before on the live screen.

### CHG-SPECSECT-001-T08 — Filter bar markup and styles

- **Status:** [x] · **Size:** M · **Depends on:** T07
- **Requirements:** FN-011, FN-012, FN-014 (summary, empty-state markup), FN-015, FN-016, UI-001, UI-002 (roles,
  `aria-pressed`, `role=switch`, `aria-live`, visible focus), UI-003, UI-004
- **Design:** §8.1, DD-10
- **Scope:**
  - Replace the effect checkboxes and the "Only enabled" checkbox in `marloParameters.ftl` with chips + switch,
    and rewire `marloParameters.js` in the same commit so they filter exactly as the checkboxes did (W-4).
  - Add the section chip row with count badges and "All sections", the summary region with "Clear all", the
    empty-state block, and the "Expand all" / "Collapse all" buttons.
  - CSS for chips, switch, sticky bar and focus ring, scoped under the Specificities pane.
  - i18n keys `marloParameters.filter.*`. Cache-busting.
  - Settings and Roles markup untouched.
  - Design route: `impeccable-bridge`, page mode admin data screen. Environment class recorded. `platform: web`.
- **Tests:** parse test; cache-bust; i18n review; `git diff` shows no change inside the Settings and Roles tab
  blocks of the FTL.
- **Falsifier:** drop `aria-pressed` from the chip macro → the T12 keyboard/AT check reports no pressed state
  (and the FTL grep `aria-pressed` → 0).
- **Red run:** `predicted — greenfield artifact (observed in T08)`.
- **Disqualifier:** markup presence (`aria-pressed` in the FTL) does not prove the state toggles. That is T09
  behaviour, checked in T12.
- **Consumers:** `.spec-filter-effect` and `.spec-filter-only-enabled` (`marloParameters.ftl:108-111`), read only
  by `marloParameters.js` (P-15 grep), which T09 rewrites.
- **Review:** `checklist`
- **Skills:** `impeccable-bridge`, `marlo-verify`
- **Done when:** gates above quoted; the Design-route evidence sentence is in `execution.md`; screen-works
  check: effect chips and the switch filter as the checkboxes did.

### CHG-SPECSECT-001-T09 — Filter logic and URL fragment

- **Status:** [x] · **Size:** M · **Depends on:** T08
- **Requirements:** FN-011…FN-017 (incl. AND between types, OR within; empty groups hidden; unknown code ignored),
  DA-005 (show/hide only), UI-002 (state toggling, live announcement)
- **Design:** §8.1, DD-10; P-17
- **Scope:**
  - `marloParameters.js`:
    - per-pane state object; `applyParameterFilters` extended (sections OR, effects OR, AND across);
    - chip counts and group counts;
    - summary text + "Clear all"; empty state;
    - expand/collapse all;
    - fragment read on load and written with `replaceState`;
    - unknown codes dropped silently.
  - **Settle P-17:** measure the header height and the bar's `getBoundingClientRect().top` after scrolling to the
    last group, at 1366 and 1024 px. Set the sticky offset from the measurement.
  - Cache-busting.
  - Design route: `impeccable-bridge`, `platform: web`.
- **Tests:** No JS harness exists. Walkthrough scripts for AC-006 and AC-007 are prepared here and run in T12. A
  `node --check` syntax pass on the JS file.
- **Falsifier:**
  - combine sections with AND → AC-006 with two sections shows zero rows;
  - write the fragment with `pushState` → Back steps through every filter click.
- **Red run:** `predicted — greenfield artifact (observed in T12)`.
- **Disqualifier:** a walkthrough on a pane where every row matches (no filter narrows anything) cannot fail.
  The AC-006 combination must leave fewer rows than each filter alone; quote the counts.
- **Consumers:** the existing search (`filterParametersBySearch` :63) and DataTables init (`:194`), shared with the
  Settings and Roles tabs. T12 re-runs search on those tabs.
- **Review:** `checklist`
- **Skills:** `impeccable-bridge`, `marlo-verify`
- **Done when:** P-17 measured and quoted; `node --check` ok; cache-bust ok; walkthrough script committed in
  `probes/`.

### CHG-SPECSECT-001-T10 — Gate rewrite

- **Status:** [x] · **Size:** L · **Depends on:** T02, T03
- **Requirements:** MIG-001, MIG-002, MIG-003 (incl. ordering), MIG-004 (gate half), MIG-005 (failure messages say
  how to fix)
- **Design:** §7.4, DD-9; P-10, P-18, P-25
- **Scope:**
  - `SpecificityMigrationScanner`:
    - `section_id` value parsing (code sub-select / numeric / missing / other);
    - `section_id` in `scanUpdate`;
    - a section-code collector over all migrations: a new parse path for `INSERT INTO parameter_sections`
      (code column position, `VALUES` or derived-table `SELECT`), recording file version and statement
      position; unreadable → fail closed;
    - the ordering check: a used code must be created earlier (MIG-003).
  - `SpecificityMetadataGateTest`:
    - baseline = the T02 seed file;
    - window assertion: only the DDL and seed files lie between the old baseline and the seed (I-8);
    - `realRunCanFailWhenAKeyIsMissingFromTheMetadata` (`:103-112`) rewritten over a fixture folder, so it no
      longer gates the seed (P-25);
    - `gate()` takes the declared key → effects map and the allowed effects; the loader exposes declared
      effects, unknown values included (MIG-004);
    - new messages.
  - Shape tests for every new case. Existing case methods A–I (`caseA…`–`caseI…`) kept, and their category-2 inserts gain a
    `section_id` where the gate requires it.
  - Backend route: `stack other; implement lead existing design support none — project conventions; test-suite lead the spec's scenarios support none — project conventions`
- **Tests:** one gated fixture per AC-008 case (a)–(f), plus the valid insert, plus the seed itself passing. That
  is 8 cases × ~30 LOC (KZ-…partner-request-routing-specificity-1), plus the window assertion.
- **Falsifier:** each AC-008 case is its own falsifier. Remove the corresponding check, and its fixture must go
  green-when-it-should-fail.
  Observed at specify time? No: the running instance shares `target/`. The first step of T10 runs the current
  suite with fixture (c) `UPDATE parameters SET section_id = …` and quotes that the old gate **passes** it (the
  defect).
- **Red run:** `predicted — greenfield artifact (observed in T10)`. Each red is quoted with its message.
- **Disqualifier:**
  - a fixture whose expected failure text was copied from the gate's own output is no evidence;
  - a gate that passes on the real tree because the baseline is the newest file proves nothing about the new
    rules. The fixtures must be gated (named after the baseline).
- **Consumers:** `grep -rln "SpecificityMigrationScanner\|SpecificityMetadataGate\|BASELINE" marlo-web/src/test`
  in the first step. The parity tests that read the migration folder
  (`PartnerRoutingSpecificityParityTest`, `OtpSpecificityConstantParityTest`,
  `PasswordSwitchConstantParityTest`) are re-run.
- **Review:** `full`. A silent-pass gate is the dominant defect.
- **Skills:** `marlo-verify`, `tdd`
- **Done when:** clean compile; Checkstyle delta 0; `-am` suite green with counts; every red quoted.

### CHG-SPECSECT-001-T11 — Docs and supersession sweep

- **Status:** [x] · **Size:** S · **Depends on:** T01–T10
- **Requirements:** OPS-003; the Decision Log supersession sweep (KZ-…auth-flow-1, KZ-…directory-abstraction-1,
  KZ-enhancement--homepage-schedule-1)
- **Design:** §13
- **Scope:**
  - Amend `docs/specs/domain/parameters/agent-context.md`: catalog, migration rule, screens, history table,
    JSON effects-only.
  - Forward sweep in **active** docs and code for `area`, `areaOrder` and `marloParameters.area`, and for the
    old gate message "existing area". Every hit is updated or recorded as kept.
  - Backward sweep: every active doc citing CHG-SPECPREV-001 D1 / DA-001 or the gate's area rule.
  - Write the §13 pending items into `execution.md` for staging. **No edit** to `AGENTS.md`, `CLAUDE.md`, the TRD,
    or archived specs.
- **Tests:** the sweep commands quoted with their hit lists.
- **Falsifier:** leave one `marloParameters.area` reference in `agent-context.md` → the forward grep shows it.
- **Red run:** Observable now. `grep -n "area" docs/specs/domain/parameters/agent-context.md` is run in the first
  step and its hits quoted before any edit.
- **Disqualifier:** a sweep that greps only the literal identifiers misses paraphrases ("functional area",
  "grouping by area"). Grep those too.
- **Consumers:** n/a (docs).
- **Review:** `checklist`
- **Skills:** `cognitive-doc-design`
- **Done when:** sweeps quoted; pending items recorded; `git diff --stat` shows no shared or constitutional file.

### CHG-SPECSECT-001-T12 — Live verification (HITL)

- **Status:** [x] · **Size:** M · **Depends on:** T01–T11
- **Requirements:** AC-001 … AC-012 at clause level (see §5)
- **Design:** §5–§8
- **Scope:** on a fresh throwaway copy built at the branch head, `127.0.0.1:8080`, the Leader runs:
  - **AC-001** before/after groups (from T02);
  - **AC-003** sections CRUD, including every refusal (nothing persisted), no delete control, and the code read-only;
  - **AC-004** reassignment across two blocks, with the binding falsifier from T07;
  - **AC-005** save parity against the Pre-flight dump;
  - **AC-006 / AC-007** walkthroughs;
  - **AC-009** a `parameter_section_history` query;
  - **AC-010** non-admin HTTP requests plus the XSS name;
  - **GET-with-save probes (T05, T07):** `GET specificitySections.do?save=true&sections[0].code=x`,
    `GET marloParameters.do?save=true&sectionAssignments['<key>']=` and
    `GET marloParameters.do?save=true&crps[0].parameters[0].parameter.section.name=x` change no stored row
    (`parameter_sections`, `parameters.section_id`, `custom_parameters`) and write no history row;
  - **AC-011** keyboard and the 1366 / 1024 geometry read;
  - **AC-012** Settings/Roles unchanged, the query count, and `hasSpecificities` untouched (login works,
    flag-gated screens render as before);
  - the T01 consumer re-check (login, roles screen).

  Evidence goes to `probes/`, scrubbed.
- **Tests:** as listed. Screenshots are opened and inspected by the Reviewer (KZ-…partner-request-approval-per-unit-2).
- **Falsifier:** each AC carries its negative clause. A run in which no refusal or denial was observed fails
  this task.
- **Red run:** n/a — verification task, no code.
- **Disqualifier:**
  - evidence from a DB where the seed ran on a baseline already touched by a manual edit;
  - geometry read from class names instead of rects;
  - a save clicked before page JS initialised (memory: browser save tests wait for JS init).
- **Consumers:** n/a.
- **Review:** `checklist`
- **Skills:** `marlo-verify`
- **Done when:** every AC row in §5 marked with its evidence file; the owner sees the live screens at the HITL pause.

## 4. Dependency Graph

```
T01 ── T02 ── T04 ── T05 ── T06 ── T07 ── T03 ── T08 ── T09 ── T10 ── T11 ── T12
```

Sequential, in this order. No task pair is run in parallel: T05–T06 and T07–T09 share `global.properties`,
`superadmin.css` and the menu, and CLAUDE.md allows one AKILI session per checkout (W-4). T03 follows T07,
because grouping must come from the DB before area leaves the JSON. T10 needs T02's filename and T03's
effects-only loader.

## 5. Coverage (scenario and clause level)

| AC / clause | Owner task(s) |
|---|---|
| AC-001 groups unchanged after seed | T02 (diff), T12 |
| AC-002 clean + fork + rerun | T01 (DDL), T02 |
| AC-002 BUT no numeric id | T01, T02 (grep) |
| AC-003 create / rename / reorder / deactivate persist | T04, T05, T06, T12 |
| AC-003 BUT dup code (any case), reserved code, dup name (any case), empty name, bad code refused, nothing persisted | T05 (validator), T12 (persistence) |
| AC-003 AND no delete, code not editable | T04 (manager never deletes, never copies code), T06 (no control, readonly), T12 |
| AC-003 deactivated → *Other*, stored section unchanged | T04, T07, T12 |
| AC-004 per-key reassignment, every block, no `custom_parameters` change | T04, T07, T12 |
| AC-004 AND reassignment alone + with value change | T07, T12 |
| AC-005 save parity | T07, T12 |
| AC-005 BUT no soft-delete of hidden rows | T07, T09, T12 |
| AC-005 AND two blocks expanded | T12 |
| AC-006 combination, counts, empty groups, summary, clear, empty state, expand/collapse, sticky | T08, T09, T12 |
| AC-007 fragment restore, unknown code ignored | T09, T12 |
| AC-008 (a)–(f) + valid + seed pass + window assertion | T10 |
| AC-009 audit rows (catalog + reassignment, key/old/new) | T04, T12 |
| AC-010 non-admin refused, nothing persists | T05, T07, T12 |
| AC-010 XSS name shown as text | T06, T07 (escape test), T12 (render) |
| AC-011 keyboard + pressed/on state exposed | T06, T08, T09, T12 |
| AC-011 no overflow at 1366 / 1024 | T06, T08, T09, T12 |
| AC-012 Settings/Roles unchanged | T08, T12 |
| AC-012 one catalog query | T07 (P-16), T12 |
| AC-012 `hasSpecificities` unchanged | T07, T12 |
| OPS-003 docs + pending items | T11 |
| UI-001 i18n | T06, T07, T08 |

## 6. Testing Plan

| Kind | What | Where |
|---|---|---|
| Unit | Managers (T04), validator (T05), assignment checks (T07), metadata (T03), gate + scanner (T10), FTL parse (T06–T08) | `mvn -q -o -pl marlo-web -am test` |
| Migration | Twice on `zz_specprev` copy, clean DB, fork-like copy | T01, T02 |
| Live | AC-001…AC-012 | T12, HITL |
| Accessibility | Keyboard-only pass, pressed/on state, live region | T12 |
| Non-functional | Query count (Hibernate SQL log), geometry at two widths | T07, T09, T12 |

## 7. Operational Steps

- **Deploy:** the two migrations run in order on deploy. They are idempotent. No manual step.
- **After deploy:** each environment's sections equal the seed. Admin curation starts per environment (accepted risk).
- **Notifications:** none.

## 8. Rollback Plan

- **Code:** revert the branch commits. The app runs without reading `section_id`, but the JSON has no `area`
  any more, so a revert must restore the JSON with it (same commits).
- **Data:** the column and tables can stay. They are nullable and unused by older code. A full undo script
  (`DROP FK`, `DROP COLUMN`, `DROP TABLE` × 2) is written in T01's `execution.md` entry and is not shipped as a
  migration.
- **Specificity:** n/a.

## 9. Definition of Done

- [ ] T01–T12 `[x]` with evidence in `execution.md`.
- [ ] Gates: clean compile; Checkstyle delta 0; `-am` suite green; FTL parse; cache-bust; i18n.
- [ ] Budget tallied against design §12 (tasks, LOC, review rounds).
- [ ] Pending staging items recorded (TRD MO-1, `AGENTS.md`).
- [ ] Status rows updated when the branch merges into staging.
