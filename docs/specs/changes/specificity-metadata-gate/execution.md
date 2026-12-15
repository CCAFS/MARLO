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

### T01 gate decisions (2026-12-15, Kenji)

- **Hidden writes — option (a) approved.** Execute-time spec amendment, recorded as it was made:
  - `requirements.md` FN-002: new bullet for writes hidden in string literals or non-head statements.
  - `design.md` §7.1: the "Anything else" row now yields Unreadable on a hidden write; new "Hidden writes" rule and
    "Accepted limits" (`/*! */`, `sql_mode`); P-9 "If false" column updated.
  - `tasks.md` T02: cases (r)–(u), falsifiers (6)–(7), seven reds, FN-002 in Requirements and Coverage.
  - Correction closure: forward grep for `none of them can create`, `fail-closed covers`, `five reds`,
    `five falsifier`, `three new test files` → 0 hits after the edit; backward: only this spec cites §7.1. Every
    removed line in the `git diff` of the three documents is an intended replacement.
- **Budget re-baselined (approved):** ~1,050 LOC and 7 review rounds (design §12).
- **Commit approved:** T01 committed as `5a9a14f422`.

### CHG-SPECGATE-001-T02 — Gate check and gate test

- **Final status:** PASS (attempt 1)
- **Date:** 2026-12-15
- **Attempts:** 1
- **Requirements covered:** FN-001, FN-002 (hidden writes, amended), FN-004, FN-005, FN-006, NF-001, NF-002, NF-003;
  AC-001…AC-007, AC-009
- **Skills assigned:** `marlo-verify`, `tdd` (task list default). **Effort:** `high`.

#### Attempt 1

- **Files changed** (all under `marlo-web/src/test/java/org/cgiar/ccafs/marlo/utils/specificity/`):
  - `SpecificityMigrationScanner.java` 407 → 568: `gate(Path, String, Map, Set)`, `gatedFiles`, the numeric
    Flyway version compare, the hidden-write rule, and a class Javadoc listing the fail-closed rules.
  - `SpecificityMigrationScannerTest.java` 243 → 274: cases (r)–(u). `assertMigration` now fails with a clear
    message when a real file is missing.
  - `SpecificityMetadataGateTest.java` new, 225 lines: the real run, a permanent falsifier-(5) test, cases (A)–(I),
    a non-version-name case, and the staging fixtures.
- **Implementer verification:**
  - Clean compile: 2434 / 1079 / 175 files, BUILD SUCCESS.
  - Checkstyle 8.18: HEAD 0, tree 0, delta 0 on 3 files. Hygiene: ok.
  - Targeted: ScannerTest 33/0/0, GateTest 13/0/0.
  - Full suite `mvn -q -o -pl marlo-web -am test` → `Tests run: 1769, Failures: 0, Errors: 0, Skipped: 6`.
  - Baseline note: 1,722 (2026-12-15, before T01) + 29 (T01) + 17 (T02) = 1,768. The Implementer could not account
    for the one-test difference. No failure, so there is no regression either way.
  - A scratch run of the scanner over every migration (deleted afterwards) produced no hidden-write finding.
- **Falsifier reds:**
  1. String version compare → `caseGOnlyMigrationsAfterTheBaselineAreReadAndVersionsCompareNumerically`
     `java.lang.AssertionError: expected:<[V2_10_0_20260101_0000__After.sql]> but was:<[]>`
  2. Skip baseline-exists → `caseFABaselineThatMatchesNoFileFails` `java.lang.AssertionError: [] expected:<1> but was:<0>`
  3. Skip exemption validation → `caseIABadExemptionFailsOnceEach` `java.lang.AssertionError: [] expected:<3> but was:<0>`
  4. Real run on an empty folder (`Paths.get("target")`) → `realRunPassesOnTheRealFolderAndTheRealMetadata`
     `java.lang.AssertionError: the baseline is not in …/marlo-web/target`; `realRunCanFailWhenAKeyIsMissingFromTheMetadata`
     `java.lang.AssertionError: the gate read no real file to fail on`
  5. Baseline → `V2_6_0_20261120_2222__…` with `oicr_alliance_alignment_active` dropped → `realRunPassesOnTheRealFolderAndTheRealMetadata`
     `java.lang.AssertionError: expected:<[]> but was:<[V2_6_0_20261130_1534__CreateOicrAlignmentSpecificities.sql: specificity 'oicr_alliance_alignment_active' has no entry in specificity-metadata.json — add it with an existing area and its effects.]>`
  6. Skip the string-literal hidden-write check → `caseRDynamicSqlInAStringIsUnreadable` `java.lang.AssertionError: [] expected:<1> but was:<0>`
  7. Skip the non-head hidden-write check → `caseTWriteInsideAnIfBlockIsUnreadable` and
     `caseSProcedureBodyAfterDelimiterIsUnreadable` `java.lang.AssertionError: [] expected:<1> but was:<0>`
- **Disqualifier checks:**
  - Under the falsifier-(5) setup the gate read 2 files:
    `V2_6_0_20261127_1044__HideInnovationCrossCuttingAlignmentForAiccraIII.sql` and `…20261130_1534__CreateOicrAlignmentSpecificities.sql`.
  - Metadata keys non-empty: asserted.
  - Surefire lists `SpecificityMetadataGateTest`.
- **Evidence re-run (Leader inline, non-author):** VERIFIED.
  - Full suite: `Tests run: 1769, Failures: 0, Errors: 0, Skipped: 6`, mvn exit 0.
  - Surefire: ScannerTest `tests="33" failures="0" errors="0"`, GateTest `tests="13" failures="0" errors="0"`.
  - `git status` shows no change under `marlo-web/src/main`.
- **Reviewer verdict:** PASS. "The diff matches the spec in every point you asked me to scrutinise." It also
  checked the execute-time spec edits (FN-002 hidden-write bullet, design §7.1 "Hidden writes", tasks T02 (r)–(u))
  as named conformance checks.
- **Advisory (final verdict):**
  - READABILITY: §7.3 used `…`; the code writes ASCII `...` → design §7.3 aligned (below).
  - RISK: the non-version-name failure is a message form §7.3 did not list → added to §7.3 (below).
  - RELIABILITY: a description literal such as `'Update parameters for X'` fails closed → recorded in design §7.1
    "Accepted limits"; T03 may mention it in agent-context.
  - RELIABILITY: a multi-table `UPDATE custom_parameters cp, parameters p SET p.category = 2` is not detected →
    recorded in design §7.1 "Accepted limits".
- **runtime events:** none
- **spawns:** implementer not reported by host (153,785 tokens, 37 tool uses), ended complete; reviewer not reported
  by host (69,349 tokens, 9 tool uses), ended complete (PASS)
- **Decisions made:**
  - The Implementer added one check beyond the task text: a `.sql` file whose name is not a Flyway version fails the
    gate. The Reviewer accepted it, because it turns P-1 and P-8 into a check and follows DD-2 (fail closed). It does
    not fire on the current tree.
  - Falsifier (5) is kept as a permanent test that drops the key in memory. The real JSON is untouched.
  - **Execute-time spec edit, design §7.3 and §7.1 (2026-12-15).** This aligns the design with the shipped text; no
    approved requirement changes meaning:
    - §7.3: ASCII `INSERT ... (cols)`, plus the five structural messages (baseline, three exemption forms,
      non-version file name);
    - §7.1 "Accepted limits": `CONCAT`-split dynamic SQL, the multi-table `UPDATE`, and the fail-closed
      description prose.
    - Correction closure: `grep -n "INSERT … (cols)"` over the spec folder → 0 hits outside this log.
- **Issues encountered:** the one-test difference against the computed baseline (above).
- **Budget (running):** tasks 2 of 3; LOC 1,067 (scanner 568, scanner tests 274, gate test 225) against the
  re-baselined ~1,050 for the whole spec (T01 650 + T02 ~350 + T03 ~30). **Tripwire exceeded by 17 LOC before T03.**
  Cause: T02 came in at 417 LOC against ~350, from the extra non-version check, the permanent falsifier-(5) test and
  the Javadoc. Review rounds: 3 of 7. Escalated to the user at the T02 gate.
- **Final verification:** PASS. Full suite green, Checkstyle delta 0, clean compile, hygiene ok.

### T02 gate decisions (2026-12-15, Kenji)

- Budget tripwire (1,067 LOC against ~1,050): continuation approved at ~1,100 LOC total.
- T02 commit approved. T03 approved to start.

### CHG-SPECGATE-001-T03 — Documentation and pending staging items

- **Final status:** PASS (attempt 1)
- **Date:** 2026-12-15
- **Attempts:** 1
- **Requirements covered:** DOC-001, DOC-002
- **Skills assigned:** `cognitive-doc-design`. **Effort:** `medium`.

#### Attempt 1

- **Files changed:** `docs/specs/domain/parameters/agent-context.md` (+21 / −8).
  - The heading says "required" instead of "optional".
  - The step is required; preview images stay optional.
  - A new "The gate" paragraph names `BASELINE`, the `EXEMPTIONS` map and its validation, and the fail-closed
    shapes with their fix.
  - The `WARN` paragraph is kept as a "Runtime safety net".
  - Removed: "No build or test fails on a missing entry" and the pointer to the archived previews D3 item (that
    pending gate is now delivered).
- **Pre-change sweep (red):** `grep -n "optional\|Nothing enforces\|Skipping it is allowed" docs/specs/domain/parameters/agent-context.md` →
  `251:### Specificity metadata file and the optional "describe a new specificity" step` and
  `271:images. Skipping it is allowed: the row simply lands under *Other* without chips. The only signal is a log line:`.
  The widened sweep (`not required|may skip|unenforced|not enforced|skip|enforce|nothing .*check|if you want|you can|allowed|only signal|no gate|not validated|without (a|the) (json|metadata)`)
  added 257 (areas vocabulary, unrelated) and 270 ("if you can", rewritten).
- **Post-change sweep:** the same grep returns only
  `270:entry to the JSON (pick an existing area and the effects it really has). Preview images stay optional: without them`.
  The widened sweep returns 275 and 277. **Intentionally kept:**
  - 270: preview images are optional.
  - 275: "CI skips tests".
  - 277: "The `EXEMPTIONS` map … skips a migration".
  - ~262: "Optional "Appears in" text" (`global.properties`; capital O, so the sweep does not match it).
- **DOC-002:** `git diff --name-only` → `docs/specs/domain/parameters/agent-context.md` only. No `docs/trd/trd.md`,
  no `AGENTS.md`.
- **Evidence re-run (Leader inline, non-author):** VERIFIED. Both sweeps reproduce the post-change output above,
  and the name-only diff lists the one file.
- **Reviewer verdict:** PASS. "None is wrong and none contradicts the `design.md` §7.1 and §7.3 amendments."
  - It verified "no Preview control without images" (`SpecificityMetadata.previewKeys`, `marloParameters.ftl:195,228,236`).
  - It verified "procedure body" against `scanHiddenWrites`.
  - It verified the exemption rules, `BASELINE` and the TRD quote at `docs/trd/trd.md:950`.
- **Advisory:**
  - The `CrpParametersAction.java:121` Javadoc (production) still says "a new specificity that skipped the optional
    "describe it" step". It is outside T03 scope, and NF-003 forbids production changes in this spec. Recorded as
    a follow-up below and not done here.
  - The agent-context pointer to `docs/specs/changes/specificity-metadata-gate/` must be updated at archive time.
- **runtime events:** none
- **spawns:** implementer not reported by host (86,634 tokens, 7 tool uses), ended complete; reviewer not reported
  by host (67,277 tokens, 18 tool uses), ended complete (PASS)
- **Decisions made:** none beyond the scope.
- **Issues encountered:** none.
- **Budget (running):** tasks 3 of 3; LOC ~1,096 (1,067 + 29 docs) against the approved ~1,100; review rounds 4 of 7.
  Within budget.
- **Final verification:** PASS.

## Pending items for staging

Do not apply these on the spec branch (CLAUDE.md, Shared-File Write Discipline). Both need lead review, because they
are constitutional changes.

1. **TRD MO-1, `docs/trd/trd.md:950`.** Current Measure cell: "**Exactly 5 change sites, all enumerated in
   `AGENTS.md`: one Flyway migration, both `APConstants.java` copies, the `BaseAction.hasSpecificities` guard, the
   FTL condition. No other file changes**". Proposed:
   > **Exactly 6 change sites, all enumerated in `AGENTS.md`: one Flyway migration, both `APConstants.java` copies,
   > the `BaseAction.hasSpecificities` guard, the FTL condition, and the `specificity-metadata.json` entry (enforced
   > by `SpecificityMetadataGateTest`). No other file changes** [derived from `AGENTS.md` "Specificity Implementation Guide"]

   The closing "No other file changes" stays true only because the JSON is now counted as the sixth site.
2. **`AGENTS.md` Specificity Implementation Guide.** Insert `### 6. Add the metadata entry` and renumber the
   checklist to `### 7. Validation checklist`:
   > - Add the key to `marlo-web/src/main/resources/specificities/specificity-metadata.json`: an existing `area` and the `effects` it really has.
   > - `SpecificityMetadataGateTest` fails when a migration newer than its `BASELINE` inserts a category-2 `parameters` key with no entry. It runs in local `mvn test` and the AKILI gates; CI skips tests.
   > - A migration the gate cannot read must be rewritten as `INSERT ... (cols) VALUES/SELECT` with a literal key and category, or added to the `EXEMPTIONS` map in that test with a reason.
   > - Preview images are optional (see `docs/specs/domain/parameters/agent-context.md`).

   Checklist line: "- The key has an entry in `specificity-metadata.json` (`SpecificityMetadataGateTest` passes)."

**Follow-up outside this spec (advisory, not scope):** the `CrpParametersAction.java:121` Javadoc still called the
step optional. **Done 2026-12-15 at the user's request, after T03:** a comment-only edit, with no behaviour change,
so NF-003's "no production change" still holds for behaviour. Checkstyle `HEAD=0 working tree=0 delta=0`; hygiene `ok`.

## Validation Remediation (2026-12-15)

The first `/akili-validate` run (`validation-report.md`, at `bf1f940f4b`) reported 1 FAIL and 5 WARN. The user
asked to fix all of them.

| Finding | Fix | Evidence |
|---|---|---|
| F1: `UPDATE parameters SET category := 2` passed silently | `scanUpdate` reads the column before `:=` as well as `=` (the lexer emits `:` then `=`); new assertions in cases (j) and (k) | Red before green: `caseJUpdateThatSetsCategoryIsUnreadable` / `caseKUpdateThatSetsKeyIsUnreadable` `java.lang.AssertionError: [] expected:<1> but was:<0>`. Falsifier (8), remove the `:=` branch → the same two reds |
| W1: `CrpParametersAction.java` missing from design §4 | Added as a Javadoc-only row | — |
| W2: AC-008 falsifiers run for 3 shape families only | Falsifiers (9)–(12) run; scanner restored byte-identical (md5 `2e18f6fc…`) | (9) fixed column order → `caseCAnyColumnOrderWithBackticks` `expected:<[Category2Insert(k_reordered)]> but was:<[Unreadable(the category of 'k_reordered' is not an integer literal)]>`. A first attempt pinning only the key stayed green; the faithful mutation pins both columns. (10) unquoted categories only → 8 failures, e.g. `caseASingleRowValuesWithQuotedCategory` `expected:<[Category2Insert(k_single)]> but was:<[Unreadable(the category of 'k_single' is not an integer literal)]>`. (11) `\'` not honoured → `caseDStringsWithCommasParenthesesAndEscapedQuotes` `expected:<[Category2Insert(it's_key), Category2Insert(after)]> but was:<[Unreadable(unbalanced parentheses), Unreadable(a string literal holds a write on parameters (dynamic SQL))]>`. (12) first SELECT of a UNION only → `caseFOneRowPerSelectOfAUnion` `expected:<[Category2Insert(k_top_a), Category2Insert(k_top_c)]> but was:<[Category2Insert(k_top_a)]>` |
| W3: design §7.1 listed the multi-table `UPDATE` as undetected (it is detected) | Bullet removed. The T02 entries above that call it undetected are history, corrected here | Validation probe P2: `Unreadable(an UPDATE sets category or key)` |
| W4: §12 lacked the ~1,100 LOC continuation | Recorded | — |
| W5: this summary was stale | Rewritten below | — |
| Validation advisories | Added to design §7.1 "Accepted limits": a trigger on `parameters` itself setting `NEW.category` or `NEW.key`, `CALL`, `RENAME TABLE`, `LOAD DATA … INTO TABLE parameters`, an insert through a view, and Flyway `setOutOfOrder(true)` (`MarloFlywayConfiguration.java:95`) | — |

- **Gates:**
  - clean compile 2434 / 1079 / 175 files, exit 0;
  - Checkstyle `HEAD=0 working tree=0 delta=0`; hygiene ok;
  - full suite `Tests run: 1769, Failures: 0, Errors: 0, Skipped: 6`. The new checks are assertions inside
    existing tests, so the count is unchanged.
- **Evidence re-run (Leader inline):** VERIFIED. Targeted scanner and gate tests: `Tests run: 46, Failures: 0, Errors: 0`, mvn exit 0.
- **Reviewer, round 1: FAIL.** The code was correct, but the Leader's new §7.1 bullet repeated the W3 error. It
  listed "a trigger defined on another table" as undetected, and the hidden-write rule does flag it. It also left out
  the trigger on `parameters` itself, which really is missed (probe P3).
- **Reviewer, round 2: PASS.** After the bullet was corrected, every listed limit was checked against
  `writeOnParameters` / `scanHiddenWrites` and confirmed undetected.
- **1,769 vs 1,768 tests:** explained by validation. Commit `1ac97f539d` added
  `SpecificityMetadataTest.caseMKeysWithoutEntryAreReportedSortedAndDistinct` after the 1,722 baseline was measured.
  1,722 + 1 + 46 = 1,769.
- **spawns:** validator not reported by host (184,064 tokens, 34 tool uses), ended complete; implementer not reported
  by host (106,655 tokens, 12 tool uses), ended complete; reviewer not reported by host (66,685 + 69,977 tokens,
  10 + 1 tool uses), ended complete (FAIL, then PASS)

## Summary

- **Tasks:** T01–T03 PASS.
  - T01 passed on attempt 2, after one FAIL for `ON DUPLICATE KEY UPDATE`.
  - T02 and T03 passed on the first attempt.
  - Validation remediation done: F1 fixed, W1–W5 closed.
- **Commits:** `5a9a14f422` (T01), `6ee98e556e` (T02 and spec amendments), `59cef6bfbf` (T03), `bf1f940f4b` (Javadoc
  follow-up), all pushed 2026-12-15. The validation remediation is pending its commit.
- **Verification:** clean compile; Checkstyle delta 0; full suite `Tests run: 1769, Failures: 0, Errors: 0, Skipped: 6`.
- **Spec amendments, all approved:**
  - hidden writes, option (a): FN-002, §7.1;
  - §7.3 message forms;
  - §7.1 accepted limits, corrected in validation;
  - budget continued at ~1,100 LOC.
- **Budget:** ~1,100 LOC; review rounds 6 (4 task rounds and 2 remediation rounds) of 7.
- **Open:**
  - the two pending staging items above;
  - re-run `/akili-validate`;
  - merge into `staging` together with `feature/specificity-previews` after QA (owner's call).
