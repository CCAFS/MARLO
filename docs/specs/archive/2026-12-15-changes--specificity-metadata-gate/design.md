# Specificity Metadata Gate — Design

> Test-only. A pure SQL scanner reads the gated migrations and reports category-2 keys and unreadable statements.
> A gate test runs it over the real migration folder against the real metadata file. No production behaviour changes (one Javadoc comment only).

## 1. Document Control

| Field | Value |
|---|---|
| Spec Path | `changes/specificity-metadata-gate` (CHG-SPECGATE-001) |
| Requirements | `requirements.md` (Phase 1 approved by Kenji, 2026-12-15) |
| Depth | **Standard** (raised from Lite at Step 2.4; see §12) |
| Verified at | `1ac97f539d` (branch), `origin/staging` at `0ecb627c40` |
| Stack | Java 17 / JUnit 4 / Maven; skills `marlo-verify`, `marlo-commit` (project Skill Map); backend route: none — project conventions (test-only code) |

## 2. Executive Summary

| Piece | What it is | Requirements |
|---|---|---|
| `SpecificityMigrationScanner` (test tree) | Pure: SQL text → findings (category-2 keys, unreadable statements); plus the gate check over a folder | FN-001…FN-007 |
| `SpecificityMigrationScannerTest` | Shape tests: synthetic fixtures and five real 2026 migrations as held-out shapes | FN-002, FN-003, FN-007 |
| `SpecificityMetadataGateTest` | Baseline and exemption constants; gate cases on temporary folders; one run on the real folder and JSON | FN-001, FN-004, FN-005, FN-006, NF-001, NF-002 |
| `agent-context.md` | The JSON entry becomes a required step | DOC-001 |
| Pending items | TRD MO-1 and `AGENTS.md` guide, applied on `staging` after lead review | DOC-002 |

## 3. Architecture Overview

```
real migrations folder ──► gate check(folder, baseline, exemptions, metadata keys)
   (only files with version > baseline, not exempted)
        │ for each file: scanner.scan(sql text)
        ▼
   findings: Category2Insert(key) | Unreadable(reason)
        │ Category2Insert with key ∉ metadata keys ─► failure "add the entry"
        │ Unreadable                              ─► failure "rewrite or exempt"
        ▼
   list of failure messages (empty = pass)
```

The scanner works per statement:
1. Strip comments outside string literals.
2. Split on `;` outside string literals.
3. Classify each statement by its head and target table.
4. Parse only `INSERT`/`REPLACE` into `parameters` and inspect the `SET` list of `UPDATE parameters`.

## 4. Extended Directory Structure

```
marlo-web/src/test/java/org/cgiar/ccafs/marlo/utils/specificity/
  SpecificityMigrationScanner.java        (new, helper; no @Test)
  SpecificityMigrationScannerTest.java    (new)
  SpecificityMetadataGateTest.java        (new)
docs/specs/domain/parameters/agent-context.md   (edited)
marlo-web/src/main/java/org/cgiar/ccafs/marlo/action/superadmin/CrpParametersAction.java   (Javadoc only, 2026-12-15, user request; no behaviour change)
```

Synthetic fixture SQL is written as strings in the tests or into a `TemporaryFolder`. **No file is added under
`src/main/resources/database/migrations`.**

## 5. Data Model

None. No table, migration or resource changes.

## 6. API Design

None. No endpoint and no production symbol. The scanner lives in the test tree.

## 7. Backend Module Design

### 7.1 Statement classification (FN-002, FN-003)

The target table matches when the name is exactly `parameters`, with or without backticks, and bounded by
whitespace, `(` or end of text. So `custom_parameters`, `tip_parameters` and `parameters_x` never match.

| Statement head (case-insensitive) | Target `parameters`? | Result |
|---|---|---|
| `INSERT [IGNORE] INTO` / `REPLACE INTO` | yes | Parse (§7.2) |
| `UPDATE` | yes | `SET` list assigns `category` or `key` → **Unreadable**; otherwise ignored |
| `DELETE FROM` | yes | Ignored |
| Any of the above | no | Ignored |
| Anything else (`CREATE`, `ALTER`, `DROP`, `SELECT`, `SET`, `DELIMITER`, `PREPARE`, `IF` …) | — | **Unreadable** when the statement holds a hidden write (below); otherwise ignored |

**Hidden writes (amended 2026-12-15, T01 gate, Kenji: option (a)).** A head-only classification misses a write that
does not start the statement. Dynamic SQL (`SET @s = 'INSERT INTO parameters …'; PREPARE stmt FROM @s; EXECUTE stmt`)
and stored-procedure bodies (`CREATE PROCEDURE … BEGIN INSERT INTO parameters …`, `IF … THEN UPDATE parameters …`)
can both create a specificity. So:
- any **string literal**, in any statement, whose text contains `INSERT [IGNORE] INTO`, `REPLACE INTO` or
  `UPDATE` followed by the table `parameters` (exact name, optional backticks or schema prefix) → **Unreadable**;
- any statement whose head is **not** a write on `parameters`, but whose tokens contain that same sequence
  outside its head → **Unreadable**.

The rule is narrow on purpose: the common `PREPARE` idiom for idempotent `ALTER TABLE` holds no such sequence and
stays ignored (DD-3). As of `5a9a14f422` no migration matches it: the 8 that use `PREPARE … FROM @` never write
`parameters`, and the `DELIMITER` procedures only read it.

**Accepted limits.** MySQL executable comments (`/*! … */`) are dropped as comments, and the lexer assumes the default
`sql_mode` (no `ANSI_QUOTES`, backslash escapes on). Neither appears in a migration that writes `parameters`.
Further limits, found in T02 and in validation (2026-12-15). No migration uses any of these shapes to write
`parameters`:
- dynamic SQL whose write is split across `CONCAT` pieces is not detected, because each string literal is checked
  on its own;
- writes that reach `parameters` without an `INSERT`, `REPLACE` or `UPDATE` directly followed by the table name:
  - a trigger defined **on `parameters` itself** that assigns `NEW.category` or `NEW.key` (for example
    `BEFORE INSERT ON parameters … SET NEW.category = 2`);
  - `CALL` of a stored procedure created in an earlier migration;
  - `RENAME TABLE`;
  - `LOAD DATA … INTO TABLE parameters`;
  - an insert through a view.

  A trigger on another table whose body writes `parameters` is not a limit: the hidden-write rule flags it;
- **Flyway out-of-order.** `MarloFlywayConfiguration.java:95` sets `setOutOfOrder(true)`. A migration versioned at
  or before the baseline but merged later still runs in Flyway, yet the gate never reads it. The runtime `WARN`
  stays as the safety net for it.

In the other direction, a description literal whose prose reads like a write (`'Update parameters for X'`) fails
closed. Reword it or exempt the file.

### 7.2 Insert parsing (FN-001, FN-002, FN-007)

| Condition | Result |
|---|---|
| No explicit column list, or the list lacks `key` or `category` | Unreadable |
| `VALUES (…), (…)` | One row per tuple |
| `SELECT list [FROM …] [UNION [ALL] SELECT list [FROM …]]…` | One row per top-level `SELECT` list; each list ends at the top-level `FROM`, `WHERE`, `UNION` or the end of the statement |
| `INSERT … SET col = …` or any other form | Unreadable |
| Row whose `key` value is not a single string literal | Unreadable |
| Row whose `category` value is not an integer literal, quoted or not | Unreadable |
| Row with category ≠ 2 | Ignored |
| Row with category 2 | Finding `Category2Insert(key)` |

The tokenizer respects these, so commas, parentheses and comment markers inside strings never split or end
anything:
- single- and double-quoted strings, with `''` and `\'` escapes;
- backticks;
- parenthesis depth.

### 7.3 Gate check (FN-001, FN-004, FN-005, FN-006)

Inputs: the migration folder, the baseline file name, the exemption map (file → reason), and the metadata keys.

1. The baseline must be the name of a file in the folder → otherwise a failure.
2. Versions are compared numerically, segment by segment (`V2_6_0_20261130_1534` → `2, 6, 0, 20261130, 1534`).
   This matches Flyway's own ordering, never a string comparison. Files at or before the baseline are not read.
3. Each exemption needs a non-empty reason and must name a gated file in the folder → otherwise a failure.
   Exempted files are not read.
4. Each remaining gated file is scanned:
   - a `Category2Insert` whose key is not in the metadata keys → a failure;
   - an `Unreadable` → a failure.

Message forms (FN-006):
- `<file>: specificity '<key>' has no entry in specificity-metadata.json — add it with an existing area and its effects.`
- `<file>: cannot read a statement on parameters (<reason>) — rewrite it as INSERT ... (cols) VALUES/SELECT with literal key and category, or add an exemption with a reason.`

The code writes `INSERT ... (cols)` with three ASCII dots, which is the shipped text (T02, 2026-12-15).

Structural failures (T02, 2026-12-15; the last one turns P-1 and P-8 into a check, so a misnamed file cannot be
skipped silently):
- `<baseline>: the baseline is not a file in <folder> — name an existing migration.`
- `<file>: the exemption has no reason — state why this migration may skip the gate.`
- `<file>: the exemption names no such migration in the folder.`
- `<file>: the exemption names a file that is not gated (at or before the baseline).`
- `<file>: not a Flyway version file name (V<n>_<n>...__<description>.sql), so the gate cannot place it against the baseline.`

### 7.4 Gate test wiring (NF-001, NF-002)

`SpecificityMetadataGateTest` holds two constants and runs the gate against the real artifacts.

| Constant | Value |
|---|---|
| `BASELINE` | `V2_6_0_20261130_1534__CreateOicrAlignmentSpecificities.sql` (P-4) |
| `EXEMPTIONS` | Empty map |

It reads:
- the real folder `src/main/resources/database/migrations`, a relative path as in `SpecificityMetadataTest` (P-2);
- the real JSON through `SpecificityMetadataLoader.load(InputStream, name)` (P-3).

It asserts two things:
- the metadata keys are not empty, so a broken JSON cannot make the gate vacuous;
- the failure list is empty.

The AC-001…AC-007 cases run the same gate check on `TemporaryFolder` copies built from fixture files.

## 8. Frontend / UX Component Architecture

Not applicable.

## 9. Shared Contracts or Package Extensions

None. The scanner is package-private test code in `org.cgiar.ccafs.marlo.utils.specificity` (test tree).

## 10. Design Decisions

| ID | Decision | Rejected alternative | Why |
|---|---|---|---|
| DD-1 | Scanner and gate in the **test tree** | A production utility | No runtime consumer; NF-003 forbids behaviour change; keeps the WAR unchanged |
| DD-2 | **Fail closed** on anything that can create a specificity and is not literal (§7.1–7.2) | Best-effort parsing that skips what it cannot read | A skipped statement is the dominant defect class (silent pass) |
| DD-3 | Classify by statement head and exact target table; ignore `DELETE` and non-key/category `UPDATE` | Fail on every statement touching `parameters` | `DELETE` and description updates are frequent and harmless (P-4: staging's TIP removal is a `DELETE`); failing them would teach people to exempt by reflex |
| DD-4 | Baseline as a reviewed **constant**, numeric version compare | Compare by commit date or git history | No git in the test; filenames are Flyway versions (P-8) |
| DD-5 | Exemptions as a constant map in the gate test | A resource file | One place to review; the diff shows file and reason together |
| DD-6 | Real 2026 migrations as **held-out shape fixtures** (read-only, before the baseline) | Only synthetic fixtures | The real files carry the shapes people actually write (`INSERT … SELECT … FROM global_unit_types`, derived-table `UNION ALL`, unquoted `2`) |
| DD-7 | Gate logic is a pure method on (folder, baseline, exemptions, keys) | Logic inline in the real-folder test | AC-001…007 need it on fixture folders |

**Reversion challenge (Step 2.3):** none. No decision removes or inverts shipped behaviour. The `WARN` from
`1ac97f539d` stays. DOC-001 tightens a documented rule; it removes no code path.

## 11. Premise Ledger

Count: 9 verified, 0 `UNVERIFIED`.
Blast-radius triggers: none apply. No user action or branch point; no shared state; no exported symbol, selector,
event, response shape or stored field changes (new test-tree classes only).

| # | Claim | Class | Citation (as run) | Verified at | If false | Settled by |
|---|---|---|---|---|---|---|
| P-1 | Flyway reads migrations from the classpath folder `database/migrations`; that folder holds only flat `V…__….sql` files (no subfolders, no Java or repeatable migrations) | location | `MarloFlywayConfiguration.java:73` `flyway.setLocations("database/migrations")`; `find marlo-web/src/main/resources/database/migrations -type d` → 1 dir; `ls … \| grep -cvE '^V[0-9]+(_[0-9]+)*__.+\.sql$'` → 0 of 1628 | `1ac97f539d` | §7.3 would need to scan more locations (High) | — |
| P-2 | Surefire runs `marlo-web` tests with `marlo-web/` as the working directory, so relative `src/main/…` paths reach the real files | location | `SpecificityMetadataTest.java:51` `Paths.get("src/main/resources/specificities/specificity-metadata.json")`, green in the 14/14 run of 2026-12-15 | `1ac97f539d` | §7.4 path resolution changes (Low) | — |
| P-3 | `SpecificityMetadataLoader.load(InputStream, String)` parses a given stream; `getKeys()` returns the stored keys | existence | `SpecificityMetadataLoader.java:75`; `SpecificityMetadata.java:106` | `1ac97f539d` | §7.4 reads the JSON another way (Low) | — |
| P-4 | The newest migration on the branch is `V2_6_0_20261130_1534__CreateOicrAlignmentSpecificities.sql`. `origin/staging` adds two newer ones, both harmless under DD-3: a `DELETE FROM parameters` plus a `DELETE FROM custom_parameters`, and `DROP TABLE IF EXISTS tip_parameters` | data-env | `ls … \| sort \| tail -1` on the branch; `git ls-tree --name-only origin/staging …migrations/ \| sort \| tail -3`; `git show origin/staging:…/V2_6_0_20261214_1533__RemoveTipSpecificities.sql` and `…1534__DropTipParametersTable.sql` | `1ac97f539d`, `0ecb627c40` | The baseline choice or the staging merge would turn the gate red (High) | — |
| P-5 | No migration writes `parameters` with a schema-qualified name, `REPLACE INTO`, `INSERT … SET`, `INSERT IGNORE`, or an `UPDATE` that sets `key` | data-env | `grep -ilE "(insert into\|update\|delete from)\s+\`?[a-z_]+\`?\.\`?parameters"` → 0; `grep -ilE "replace\s+into\s+\`?parameters\|insert\s+(ignore\s+)?into\s+\`?parameters\`?\s+set"` → 0; `grep -ilE "insert\s+ignore\s+into\s+\`?parameters"` → 0; `grep -iE "update\s+\`?parameters\`?" … \| grep -ciE "set .*\`?key\`?\s*="` → 0; all over `marlo-web/src/main/resources/database/migrations/*` | `1ac97f539d` | More shapes to support in §7.2 (Low; DD-2 fails closed on them anyway) | — |
| P-6 | 2026 specificity inserts use `INSERT … SELECT gut.id, '<key>', …, 2 FROM global_unit_types gut WHERE … NOT EXISTS (…)`, `INSERT … SELECT '1', '<key>', …, '2' WHERE NOT EXISTS (…)`, and `SELECT t.type_id, '<key>', … FROM (SELECT '1' AS type_id UNION ALL …) AS t`; category appears both as `2` and `'2'` | data-env | `V2_6_0_20261009_1025__AddEmailOtpLogin.sql`, `…20261016_1525__AddPasswordLoginSwitch.sql`, `…20261120_1306__AddPartnerRequestsToClarisaSpecificity.sql`, `…20261120_2222__AddLocalPdfReportEngineSpecificity.sql`, `…20261130_1534__CreateOicrAlignmentSpecificities.sql` (read with `grep -iE -A6 "into \`?parameters\`?"`) | `1ac97f539d` | DD-6 fixtures and §7.2 rules change (High) | — |
| P-7 | No CI pipeline runs the test suite | other | `.github/workflows/marlo-staging-ci.yml:9,55`, `marlo-dev-cicd.yml:16,83` (`-Dmaven.test.skip=true`) | `1ac97f539d` | Nothing in the design; R1 accepted 2026-12-15 | — |
| P-8 | Every migration filename is a purely numeric, underscore-separated Flyway version, so a numeric segment compare orders them as Flyway does | data-env | Same `grep -cvE` as P-1 → 0 non-matching of 1628 | `1ac97f539d` | DD-4 compare rule changes (Low) | — |
| P-9 | No migration with `DELIMITER` (stored procedures) writes `parameters` | data-env | `grep -ilE "^DELIMITER" …/* \| xargs grep -ilE "into \`?parameters\`?\|update \`?parameters\`?"` → 0 | `1ac97f539d` | A procedure body would need handling (Low; the hidden-write rule in §7.1 makes it Unreadable, amended 2026-12-15) | — |

## 12. Budget (Step 2.4)

| Measure | Estimate |
|---|---|
| Tasks | 3 |
| LOC | ~700: scanner ~200, scanner tests ~280, gate test ~180, docs ~30 (KZ-changes--partner-request-routing-specificity-1: tests at 2–3× the code) |
| Review rounds | 5 (one per task + 2 margin) |

The proposal guessed Lite (one task). The design resolves to three tasks and ~700 LOC, so the depth is raised to
**Standard**. This is the tripwire `/akili-execute` compares against.

**Re-baselined 2026-12-15 at the T01 gate (Kenji approved).** T01 closed at 650 LOC (scanner 407, tests 243)
against ~480 estimated, and the hidden-write amendment adds work to T02. New tripwire: **~1,050 LOC** (T01 650,
T02 ~350, T03 ~30) and **7 review rounds** (T01 used 2).

**Continued 2026-12-15 at the T02 gate (Kenji approved).** T02 closed at 1,067 LOC against the ~1,050 tripwire. The
user approved continuing at **~1,100 LOC** for the whole spec. T03 closed at ~1,096.

## 13. Pending Items For `staging` (DOC-002)

| Item | Change | Gate |
|---|---|---|
| TRD MO-1 (`docs/trd/trd.md:950`) | "Exactly 5 change sites" → 6, adding the `specificity-metadata.json` entry, enforced by `SpecificityMetadataGateTest` | Lead review (constitutional) |
| `AGENTS.md` Specificity Implementation Guide | Add the metadata entry step and name the gate | Lead review (constitutional) |
