# Specificity Metadata Gate — Execution Log

## 1. Document Control

| Item | Value |
|---|---|
| Spec ID | CHG-SPECGATE-001 |
| Spec path | `docs/specs/changes/specificity-metadata-gate/` |
| Branch / worktree | `feature/specificity-previews` in `../MARLO-specificity-previews` |
| Approval mode | `gated` (proposal Document Control) |
| Leader | Claude Code session, `opus` (T1) |
| Implementer / Reviewer | `akili-implementer` (`sonnet`, T2) / `akili-reviewer` (`opus`, T3) |
| Started | 2026-12-15 |

## 2. Task Execution History

### CHG-SPECGATE-001-T01 — SQL scanner and shape tests

- **Final status:** PASS (attempt 2)
- **Date:** 2026-12-15
- **Attempts:** 2
- **Requirements covered:** FN-002, FN-003, FN-007; NF-003 (test tree only)
- **Skills assigned:** `marlo-verify`, `tdd` (task list default, no deviation)
- **Effort:** attempt 1 `high` (parser with silent-pass risk), attempt 2 `xhigh` (rework bump)

#### Attempt 1

- **Files changed:** `marlo-web/src/test/java/org/cgiar/ccafs/marlo/utils/specificity/SpecificityMigrationScanner.java`
  (new, 387 lines), `…/SpecificityMigrationScannerTest.java` (new, 217 lines).
- **Implementer verification:**
  - Clean compile after wiping classes: `Compiling 2434 source files` (marlo-data), `1079` (marlo-web), `174`
    (test-classes), BUILD SUCCESS.
  - Checkstyle 8.18 direct: `violations: HEAD=0 working tree=0 delta=0`. Hygiene: `ok` on both files.
  - `mvn -q -o -pl marlo-web -am test -Dtest=SpecificityMigrationScannerTest -Dsurefire.failIfNoSpecifiedTests=false`
    → `Tests run: 25, Failures: 0, Errors: 0, Skipped: 0`.
- **Real-file keys, read from the SQL before writing the expectations (DD-6):**

  | File | Keys inserted into `parameters` | Any not category 2? |
  |---|---|---|
  | `V2_6_0_20261009_1025__AddEmailOtpLogin.sql` | `crp_otp_allowed_email_domains` (`INSERT … SELECT gut.id, …, 2 FROM global_unit_types gut WHERE … NOT EXISTS`) | No |
  | `V2_6_0_20261016_1525__AddPasswordLoginSwitch.sql` | `system_password_login_active` (two `UPDATE parameters SET description` are ignored) | No |
  | `V2_6_0_20261120_1306__AddPartnerRequestsToClarisaSpecificity.sql` | `partner_requests_to_clarisa` | No |
  | `V2_6_0_20261120_2222__AddLocalPdfReportEngineSpecificity.sql` | `local_pdf_report_engine_active` ×3 (types `'1'`, `'3'`, `'4'`, category `'2'`) | No |
  | `V2_6_0_20261130_1534__CreateOicrAlignmentSpecificities.sql` | `oicr_alliance_alignment_active`, `oicr_cross_cutting_alignment_active` (derived-table `UNION ALL`, category `'2'`) | No |

- **Falsifier reds** (mutation applied, suite run, scanner restored; `diff` identical):
  1. Top-level `FROM` treated as part of the select list → 6 failures.
     - (e) `expected:<[Category2Insert(k_select)]> but was:<[Unreadable(the category of 'k_select' is not an integer literal)]>`
     - AddEmailOtpLogin `expected:<[Category2Insert(crp_otp_allowed_email_domains)]> but was:<[Unreadable(the category of 'crp_otp_allowed_email_domains' is not an integer literal)]>`
     - CreateOicrAlignment `expected:<[Category2Insert(oicr_alliance_alignment_active), Category2Insert(oicr_cross_cutting_alignment_active)]> but was:<[Unreadable(…), Unreadable(…)]>`
  2. `''` not honoured inside strings → (d) `expected:<[Category2Insert(it's_key), Category2Insert(after)]> but was:<[Unreadable(the key is not a single string literal), Category2Insert(after)]>`
  3. Table matched by substring → (h) `expected:<[]> but was:<[Unreadable(the column list lacks key or category), Category2Insert(k_tip), Category2Insert(k_other)]>` (plus two real files).
  4. `UPDATE` setting `category` returns ignored → (j) and (k) `AssertionError: [] expected:<1> but was:<0>`.
  5. Comment stripping skipped → (g) `expected:<[Category2Insert(k_real), Category2Insert(k_after)]> but was:<[Category2Insert(k_commented), Category2Insert(k_commented), Category2Insert(k_commented)]>` (real files also red).
  6. Only the first `VALUES` tuple read → (b) `expected:<[Category2Insert(x_two)]> but was:<[]>` and `expected:<[Category2Insert(k_a), Category2Insert(k_b)]> but was:<[Category2Insert(k_a)]>`.
- **Evidence re-run (Leader inline, non-author):** VERIFIED — same command, `Tests run: 25, Failures: 0, Errors: 0`,
  mvn exit 0; Surefire XML `tests="25" failures="0"` for `…SpecificityMigrationScannerTest`.
- **Reviewer verdict:** FAIL (verbatim issue):

  > 1. **Discovered Issue:** `INSERT … SELECT … ON DUPLICATE KEY UPDATE category = 2` produces neither finding. The cause is in `selectRows` (lines 256–268): once a select list ends at `FROM`/`WHERE`, every token up to the next top-level `UNION` is skipped. That leaves the `ON DUPLICATE KEY UPDATE` assignment list unexamined, so a statement that sets `category = 2` on an existing row passes silently. The `VALUES` form of the same statement already comes back Unreadable ("unexpected text after VALUES", line 245), so the two forms behave differently. Neither form is tested.
  >    - **Violated Rule:** design.md §10 DD-2; design.md §7.1 `UPDATE` row; design.md §7.2 "`INSERT … SET col = …` or any other form | Unreadable".
  >    - **Remediation Suggestion:** mark any statement with a top-level `ON DUPLICATE KEY UPDATE` as Unreadable (or scan its assignments like `scanUpdate`); add a `VALUES` and a `SELECT … FROM` fixture; name a falsifier that removes the check and quote its red.

- **Advisory (attempt 1):**
  - RISK (spec premise): §7.1 says `SET`, `DELIMITER` and `CREATE` statements are ignored because "none of them can
    create a `parameters` row". Dynamic SQL (`SET @s = 'INSERT INTO parameters …'; PREPARE …; EXECUTE …`) and
    stored-procedure bodies can. Leader check: 8 migrations use `PREPARE … FROM @`, none writes `parameters`; the
    `DELIMITER` procedures only read it. No current file is affected. **Raised to the user at the T01 gate as an
    amendment proposal (see Decisions).**
  - RISK: MySQL executable comments `/*! … */` are dropped as comments; the lexer assumes the default `sql_mode`
    (`ANSI_QUOTES`, `NO_BACKSLASH_ESCAPES`). Low likelihood.
  - READABILITY: the schema-qualified match (`marlo.parameters`) goes beyond the §7.1 wording; it can only add
    findings. Recorded as a deliberate decision below.
  - RELIABILITY: a missing held-out file surfaces as `NoSuchFileException`, not a clear assertion message.
- **runtime events:** none

#### Attempt 2

- **Attempt history given to the Implementer:** attempt 1 skipped all trailing top-level text after a select list;
  do not skip unknown trailing text silently.
- **Files changed:** `SpecificityMigrationScanner.java` 387 → 407 lines (`hasOnDuplicateKey`, called first in
  `scanInsert` after the exact table match; comment in `selectRows`), `SpecificityMigrationScannerTest.java`
  217 → 243 lines (four `caseQ…` tests).
- **Implementer verification:** clean compile (2434 / 1079 / 174 files, BUILD SUCCESS); Checkstyle
  `HEAD=0 working tree=0 delta=0`; hygiene `ok`; 0 lines over 120, 0 CR; `Tests run: 29, Failures: 0, Errors: 0, Skipped: 0`.
  `grep` for `on\s+duplicate\s+key` over every migration → 0 hits.
- **Red before green:** the new tests run against the unchanged scanner failed:
  `caseQOnDuplicateKeyUpdateAfterSelectIsUnreadable java.lang.AssertionError: [] expected:<1> but was:<0>` and
  `caseQOnDuplicateKeyUpdateAfterValuesIsUnreadable java.lang.AssertionError: [Unreadable(unexpected text after VALUES)]`.
- **Falsifier (7), remove the `ON DUPLICATE KEY` check** → `Tests run: 29, Failures: 3`:
  - `caseQOnDuplicateKeyUpdateAfterSelectFromIsUnreadable` `AssertionError: [] expected:<1> but was:<0>`
  - `caseQOnDuplicateKeyUpdateAfterSelectWithoutFromIsUnreadableInAnyCaseAndSpacing` `AssertionError: [] expected:<1> but was:<0>`
  - `caseQOnDuplicateKeyUpdateAfterValuesIsUnreadable` `AssertionError: [Unreadable(unexpected text after VALUES)]` (reason assertion)
- **Falsifier (3) re-run** (adjacent code) → 4 failures, including (h) with the attempt-1 message and the new
  not-flagged case. Falsifiers (1), (2), (4), (5), (6) not re-run: their code paths are unchanged; attempt-1 reds stand.
- **Evidence re-run (Leader inline, non-author):** VERIFIED — `Tests run: 29, Failures: 0, Errors: 0, Skipped: 0`, mvn exit 0.
- **Reviewer verdict:** PASS — "The attempt-1 issue is fixed. Any `INSERT`/`REPLACE` into `parameters` that
  contains `ON DUPLICATE KEY` is now reported as Unreadable … Nothing else regressed."
- **Advisory (final verdict):**
  - READABILITY: the class Javadoc lists the fail-closed rules but not the upsert rule.
  - RELIABILITY: trailing `GROUP BY` / `ORDER BY` / `LIMIT` after a select list is skipped, not rejected; safe
    because none can write. A future writing clause belongs in a statement-level check like `hasOnDuplicateKey`.
- **runtime events:** none

- **spawns:** implementer not reported by host (152,456 tokens, 20 tool uses), ended complete; reviewer not
  reported by host (90,962 tokens, 15 tool uses), ended complete (FAIL); implementer not reported by host
  (131,791 tokens, 30 tool uses), ended complete; reviewer not reported by host (55,376 tokens, 5 tool uses),
  ended complete (PASS)
- **Decisions made:**
  - The scanner also matches a schema-qualified `parameters` (`marlo.parameters`), `REPLACE INTO` and
    `INSERT IGNORE INTO`, and treats the table after `UPDATE` (including in a join) as the target. All are
    fail-closed widenings of §7.1: they can only add findings. Kept deliberately; not drift.
  - `ON DUPLICATE KEY` is matched at any depth, not only top level (stricter, fail-closed).
  - Case (d) uses the key `'it''s_key'` so falsifier (2) can bite (adjacent `''` does not change statement splitting).
  - Pending user decision (spec premise, attempt-1 advisory): amend §7.1/P-9 so dynamic SQL and procedure bodies
    that write `parameters` become Unreadable, or record them as an accepted limit.
- **Issues encountered:** none beyond the attempt-1 FAIL.
- **Budget (running):** tasks 1 of 3; LOC 650 (scanner 407 + tests 243) against ~480 estimated for T01 and ~700
  for the spec; review rounds 2 of 5. Not exceeded yet, but T02 (~180 estimated) will take the spec over ~700 LOC.
  Flagged at the T01 gate.
- **Final verification:** PASS — 29/29 green, Checkstyle delta 0, hygiene ok, clean compile.
