# Specificity Metadata Gate — Tasks

**Spec ID:** CHG-SPECGATE-001
**Status:** Approved (Kenji Tanaka, 2026-12-15)
**Owner:** IBD Team — Kenji Tanaka
**Last Updated:** 2026-12-15
**Implements design:** docs/specs/changes/specificity-metadata-gate/design.md
**Branching:** `feature/specificity-previews`, shared with the previews spec: both are one development and go to QA together (Kenji, 2026-12-15)
**Target merge:** staging, together with the previews spec

> **Answer first.** Three tasks:
> 1. SQL scanner and its shape tests (T01).
> 2. Gate check and gate test over the real migrations and JSON (T02).
> 3. Documentation and pending staging items (T03).
>
> T01 → T02 → T03. No task is `skip-eligible`.

## 1. Execution Context

| Item | Value |
|---|---|
| Worktree | `../MARLO-specificity-previews`. The main checkout is shared with another session, so never switch branches there |
| Java | 17 (`marlo-parent/pom.xml`) |
| Local run | Not needed: test-only change, no server, no database |
| Exemplar | `marlo-web/src/test/java/org/cgiar/ccafs/marlo/action/projects/PartnerRoutingSpecificityParityTest.java:56`. It already reads the real migration folder by relative path (`Paths.get("src/main/resources/database/migrations")`) |

## 2. Pre-flight Checklist

- [x] `requirements.md` approved (2026-12-15).
- [x] `design.md` approved (2026-12-15).
- [x] `tasks.md` approved (2026-12-15).
- [x] Work on `feature/specificity-previews` in the worktree; working tree clean apart from this spec folder.

## 3. Task List

### CHG-SPECGATE-001-T01 — SQL scanner and shape tests

- **Status:** [x] · **Size:** M · **Depends on:** —
- **Requirements:** FN-002 (unreadable → finding), FN-003 (harmless statements ignored), FN-007 (all shapes)
- **Design:** §7.1, §7.2, DD-2, DD-3, DD-6; P-5, P-6, P-9
- **Scope:**
  - `marlo-web/src/test/java/org/cgiar/ccafs/marlo/utils/specificity/SpecificityMigrationScanner.java` (new, GPL
    header, package-private, no `@Test`). It turns SQL text into findings (`Category2Insert(key)` or
    `Unreadable(reason)`) per §7.1 and §7.2:
    - strips comments outside string literals;
    - splits statements on `;` outside string literals;
    - matches the target table by its exact name;
    - parses `VALUES` and top-level `SELECT … UNION [ALL] SELECT` rows;
    - accepts literal keys and integer categories, quoted or not.
  - `SpecificityMigrationScannerTest.java` (new, GPL header). The synthetic cases, each a string in the test:
    - (a) single-row `VALUES`, category `'2'`;
    - (b) multi-row `VALUES` with categories 2 and 1 → only the category-2 key;
    - (c) a different column order with backticks;
    - (d) a description with commas, parentheses, `''` and `\'`;
    - (e) `INSERT … SELECT '<k>', …, 2 FROM … WHERE NOT EXISTS (…)`;
    - (f) `SELECT … UNION ALL SELECT …` → one row per select;
    - (g) a commented-out category-2 insert (`--`, `#` and `/* */`) → nothing;
    - (h) inserts into `custom_parameters` and `tip_parameters` → nothing;
    - (i) `DELETE FROM parameters …` and `UPDATE parameters SET description = …` → nothing;
    - (j) `UPDATE parameters SET category = 2 WHERE id = 99` → Unreadable;
    - (k) `UPDATE parameters SET \`key\` = 'x' …` → Unreadable;
    - (l) a key taken from a column (`SELECT p.key, …`) → Unreadable;
    - (m) a non-literal category → Unreadable;
    - (n) no column list → Unreadable;
    - (o) `INSERT INTO parameters SET …` → Unreadable.
  - The held-out real files (DD-6), read-only. Each must yield exactly its category-2 keys:
    - `V2_6_0_20261009_1025__AddEmailOtpLogin.sql`;
    - `V2_6_0_20261016_1525__AddPasswordLoginSwitch.sql`;
    - `V2_6_0_20261120_1306__AddPartnerRequestsToClarisaSpecificity.sql`;
    - `V2_6_0_20261120_2222__AddLocalPdfReportEngineSpecificity.sql`;
    - `V2_6_0_20261130_1534__CreateOicrAlignmentSpecificities.sql`.

    Before writing each expected key list, the Implementer reads the file and quotes the keys it inserts in
    `execution.md`, and states whether any of them are not category 2.
  - Backend route: `stack other; implement lead existing design support none — project conventions; test-suite lead the spec's scenarios support none — project conventions`
- **Tests:** cases (a)–(o) plus the five real files.
- **Falsifier:** each mutation is on the scanner, with the fixture row that diverges:
  - (1) Treat a top-level `FROM` as part of the select list → (e) and the real files AddEmailOtpLogin and
    CreateOicrAlignment go red (wrong or missing key).
  - (2) Stop honouring `''` inside strings → (d) goes red.
  - (3) Match the table with a substring instead of the exact name → (h) goes red.
  - (4) Return "ignored" instead of Unreadable for an `UPDATE` setting `category` → (j) goes red.
  - (5) Skip comment stripping → (g) goes red.
  - (6) Read only the first `VALUES` tuple → (b) goes red.
- **Red run:** `predicted — greenfield artifact (observed in T01)`. Done requires each falsifier's red quoted
  verbatim in `execution.md`, with the assertion it failed on.
- **Disqualifier:** a case does not count as evidence:
  - if its expected list was written from the scanner's own output and not from the file or fixture text;
  - if a falsifier leaves its named case green. The case then does not exercise the defect: fix the fixture, do
    not drop the falsifier.
- **Consumers:** none. `grep -rln "SpecificityMigrationScanner\|SpecificityMetadataGate" marlo-web/src/test` → no
  hits (run 2026-12-15). `PartnerRoutingSpecificityParityTest`, `OtpSpecificityConstantParityTest` and
  `PasswordSwitchConstantParityTest` also read the migration folder, but none of them is touched.
- **Review:** `full`. The parser is the dominant defect class (silent pass).
- **Skills:** `marlo-verify`, `tdd`
- **Done when:**
  - clean compile;
  - Checkstyle delta 0 on the new files;
  - Java hygiene ok;
  - `mvn -q -o -pl marlo-web -am test -Dtest=SpecificityMigrationScannerTest -Dsurefire.failIfNoSpecifiedTests=false`
    green, with the Surefire report showing the class and its test count;
  - six falsifier reds quoted.

### CHG-SPECGATE-001-T02 — Gate check and gate test

- **Status:** [x] · **Size:** M · **Depends on:** T01
- **Requirements:** FN-001, FN-002 (hidden writes, amended 2026-12-15), FN-004, FN-005, FN-006, NF-001, NF-002, NF-003
- **Design:** §7.3, §7.4, DD-4, DD-5, DD-7; P-1, P-2, P-3, P-4, P-8
- **Scope:**
  - Add to `SpecificityMigrationScanner` a pure gate method taking a folder, a baseline file name, an
    exemption map (file → reason) and the metadata keys. It returns failure messages per §7.3:
    - the baseline must exist;
    - versions are compared numerically by segment;
    - exemptions are validated, then skipped;
    - message text follows §7.3, with both fixes for Unreadable.
  - `SpecificityMetadataGateTest.java` (new, GPL header):
    - constants `BASELINE = "V2_6_0_20261130_1534__CreateOicrAlignmentSpecificities.sql"` and an empty `EXEMPTIONS`;
    - **real run:** `src/main/resources/database/migrations` plus the real JSON through
      `SpecificityMetadataLoader.load(InputStream, name)`. It asserts the keys are not empty and the failure list
      is empty (AC-009).
  - The fixture cases run the gate on a `TemporaryFolder` holding a baseline file plus gated files:
    - (A) a category-2 insert of `new_flag` not in the keys → one failure naming `new_flag`, the file and "add it"
      (AC-001); with `new_flag` in the keys → no failure;
    - (B) multi-row `a`, `b` with only `a` known → a failure names `b`, and no failure names `a` (AC-002);
    - (C) `UPDATE … SET category = 2` → a failure naming the file and both fixes (AC-003);
    - (D) a key from a column → an unreadable failure (AC-004);
    - (E) the harmless-only file → no failure (AC-005);
    - (F) a baseline with no matching file → a failure (AC-006);
    - (G) a category-2 insert in a file **at** and one **before** the baseline → no failure. The fixture includes
      a version that sorts wrongly as a string, e.g. `V2_10_…` after `V2_9_…` (AC-006);
    - (H) an exemption with a reason for (C)'s file → no failure (AC-007);
    - (I) an exemption with an empty reason, one naming a missing file, and one naming a file before the baseline
      → one failure each (AC-007).
  - **Hidden writes (design §7.1, amended 2026-12-15, Kenji: option (a)).** Extend `SpecificityMigrationScanner`
    and add cases to `SpecificityMigrationScannerTest`:
    - (r) `SET @s = 'INSERT INTO parameters (…) VALUES (…)'; PREPARE stmt FROM @s; EXECUTE stmt;` → Unreadable;
    - (s) a `CREATE PROCEDURE … BEGIN INSERT INTO parameters … ; END` body split by `DELIMITER` → Unreadable;
    - (t) `IF … THEN UPDATE parameters SET category = 2 …` → Unreadable;
    - (u) the `PREPARE` idiom for `ALTER TABLE … ADD COLUMN`, and a string mentioning `custom_parameters` or
      `SELECT … FROM parameters` → nothing;
    - the five held-out real files still yield exactly their T01 keys.
  - The two `origin/staging` migrations (P-4) as fixtures: `DELETE FROM parameters …` and
    `DROP TABLE IF EXISTS tip_parameters` → no failure, so the staging merge cannot turn the gate red.
  - Backend route: `stack other; implement lead existing design support none — project conventions; test-suite lead the spec's scenarios support none — project conventions`
- **Tests:** the real run plus fixture cases (A)–(I) and the staging fixtures.
- **Falsifier:**
  - (1) Compare versions as strings → (G) goes red on the `V2_10` / `V2_9` pair.
  - (2) Skip the baseline-exists check → (F) goes red.
  - (3) Skip exemption validation → (I) goes red.
  - (4) Point the real run at an empty temporary folder. It must still assert that the baseline file is found,
    so it goes red instead of passing vacuously.
  - (5) In a scratch copy of the real JSON used only for this falsifier, drop
    `oicr_alliance_alignment_active` and move the baseline back to
    `V2_6_0_20261120_2222__AddLocalPdfReportEngineSpecificity.sql` → the real-folder gate goes red, naming that
    key. This shows the real run can fail.
  - (6) Skip the string-literal hidden-write check → (r) goes red.
  - (7) Skip the non-head hidden-write check → (s) and (t) go red.
- **Red run:** `predicted — greenfield artifact (observed in T02)`. Done requires the seven reds quoted verbatim
  in `execution.md`.
- **Disqualifier:** the real run is not evidence if any of these holds:
  - it read zero gated files when the falsifier (5) setup was in place;
  - the metadata keys came back empty;
  - the Surefire report does not list `SpecificityMetadataGateTest`.
- **Consumers:** none (same grep as T01, run 2026-12-15).
- **Review:** `full`. It decides what the whole gate reads.
- **Skills:** `marlo-verify`, `tdd`
- **Done when:**
  - clean compile;
  - Checkstyle delta 0;
  - hygiene ok;
  - the full suite `mvn -q -o -pl marlo-web -am test` green, with no new failure against the 1,722-test baseline
    of 2026-12-15;
  - seven falsifier reds quoted;
  - the JSON and every migration file left byte-identical (`git status` shows only test files under
    `marlo-web/src/test/java/org/cgiar/ccafs/marlo/utils/specificity/`).

### CHG-SPECGATE-001-T03 — Documentation and pending staging items

- **Status:** [x] · **Size:** S · **Depends on:** T02
- **Requirements:** DOC-001, DOC-002
- **Design:** §2, §13
- **Scope:**
  - `docs/specs/domain/parameters/agent-context.md`, section "Specificity metadata file and the optional
    'describe a new specificity' step" (~line 251):
    - the JSON entry becomes **required**, enforced by `SpecificityMetadataGateTest` (local `mvn test` and AKILI
      gates; CI skips tests);
    - name the baseline and the exemption map, and state that exemptions need a reason;
    - keep the preview images optional;
    - keep the runtime `WARN` paragraph;
    - rename the heading so it no longer says "optional".
  - Sweep the file for every other sentence calling the step optional, unenforced or "Nothing enforces it". Update
    each hit or record it as intentionally kept.
  - Record DOC-002's two pending items (design §13) in `execution.md` under "Pending items for staging". Do
    **not** edit `docs/trd/trd.md` or `AGENTS.md`.
- **Tests:** none (docs).
- **Falsifier:** leave one "optional" sentence about the JSON entry → the sweep below reports it.
- **Red run:** observed at specify time (2026-12-15, `1ac97f539d`):
  `grep -n "optional\|Nothing enforces\|Skipping it is allowed" docs/specs/domain/parameters/agent-context.md` →
  `251:### Specificity metadata file and the optional "describe a new specificity" step` and
  `271:images. Skipping it is allowed: the row simply lands under *Other* without chips. …`. The Implementer
  re-runs it before editing and quotes the hits.
- **Disqualifier:** if the sweep pattern returns no hits on the pre-change file, it cannot detect the defect.
  Widen it and re-run before claiming green.
- **Consumers:** none (documentation).
- **Review:** `checklist`. Doc-only, but it changes a rule agents follow.
- **Skills:** `cognitive-doc-design`
- **Done when:**
  - the post-change sweep hits only sentences that are intentionally kept (the optional images), each named in
    `execution.md`;
  - `git diff --name-only` shows no `docs/trd/trd.md` and no `AGENTS.md`;
  - the pending items are recorded.

## 4. Dependency Graph

```
T01 ──► T02 ──► T03
```

## 5. Coverage (scenario and clause level)

| Clause | Owner |
|---|---|
| FN-001 "each row … MUST have its stored key"; "every row of a multi-row insert" | T01 (b), T02 (A), (B) |
| AC-001 "names the key and the file and says to add" / "with the entry added, it passes" | T02 (A) |
| AC-002 "BUT it must NOT name `a`" | T02 (B) |
| FN-002 key or category not literal | T01 (l), (m); T02 (D) |
| FN-002 unrecognised insert shape | T01 (n), (o) |
| FN-002 `UPDATE` setting `category` or `key` | T01 (j), (k); T02 (C) |
| FN-002 "name the file and say why" | T02 (C), (D) |
| FN-002 hidden write (string literal, non-head statement; amended 2026-12-15) | T02 (r), (s), (t), (u) |
| FN-003 `DELETE`; `UPDATE` without category/key; category ≠ 2; other tables; comments | T01 (i), (b), (h), (g); T02 (E), staging fixtures |
| FN-004 "MUST NOT be read" at or before the baseline | T02 (G) |
| FN-004 baseline matches no file → fails | T02 (F) |
| FN-005 exempted file skipped | T02 (H) |
| FN-005 empty reason / missing file / not gated → fails | T02 (I) |
| FN-006 both fixes in each message | T02 (A), (C) |
| FN-007 each shape, own test; removing a shape turns it red | T01 (a)–(f), real files, falsifiers (1), (2), (6) |
| DOC-001 required step; gate and exemptions named; images optional | T03 |
| DOC-002 TRD and `AGENTS.md` untouched; pending items recorded | T03 |
| NF-001 runs in the unit suite, no database or network | T02 real run in `mvn … test` |
| NF-002 real artifacts; green on the current tree | T02 real run, falsifier (5) |
| NF-003 GPL header, Checkstyle, no production change | T01, T02 Done criteria (`git status` shows test files only) |

## 6. Testing Plan

| Layer | Command |
|---|---|
| Scanner | `mvn -q -o -pl marlo-web -am test -Dtest=SpecificityMigrationScannerTest -Dsurefire.failIfNoSpecifiedTests=false` |
| Gate | Same with `-Dtest=SpecificityMetadataGateTest` |
| Regression | `mvn -q -o -pl marlo-web -am test` (full suite, keep `-am`) |
| Build | Clean compile per `CLAUDE.md` |

## 7. Operational Steps

None. Nothing is deployed and no configuration is involved.

## 8. Rollback Plan

Delete the three test files and revert the `agent-context.md` edit. No production or data impact.

## 9. Definition of Done

- [x] T01–T03 `[x]` with PASS evidence in `execution.md`.
- [x] Full suite green; Checkstyle delta 0; clean compile.
- [x] Pending staging items (TRD MO-1, `AGENTS.md`) recorded.
- [ ] Merged into `staging` with `feature/specificity-previews` after QA (owner's call).
