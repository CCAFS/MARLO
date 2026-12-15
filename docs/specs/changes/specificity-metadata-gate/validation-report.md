# Validation Report — Specificity Metadata Gate

> **Final verdict (Run 2): PASS, archive-ready.** Run 1 found 1 FAIL and 5 WARN. The remediation fixed the FAIL and
> closed every WARN. The validator re-ran the build gates and its own probes against that working tree. The fix is
> still uncommitted on top of `bf1f940f4b`; commit it before `/akili-archive`.
>
> The Run 1 record (sections 2–12) is kept below unchanged. It describes the tree at `bf1f940f4b`.

## Run 2 — Re-validation of the remediation (2026-12-15)

**Scope:** the uncommitted working tree on `bf1f940f4b`:
- `SpecificityMigrationScanner.java` (`scanUpdate` reads `:=`);
- `SpecificityMigrationScannerTest.java` (new assertions in cases (j) and (k));
- `design.md` §4, §7.1 and §12;
- `execution.md` "Validation Remediation" and Summary.

| Result | Check rows |
|---|---|
| PASS | 47 (the 40 PASS rows of Run 1, plus the 7 Run 1 rows closed below) |
| WARN | 0 |
| FAIL | 0 |
| BLOCKED | 0 |

### Finding closure

| Run 1 | Closure evidence (checked by the validator) | Run 2 |
|---|---|---|
| F1 `:=` silent pass | The code reads the column two tokens back when `=` follows `:`. Probe P1 `UPDATE parameters SET category := 2` → `Unreadable(an UPDATE sets category or key)`. P1b ``p.`key`:='x'`` → Unreadable. P1c `description := 'd'` → `[]`, so no false red. New assertions sit in (j) ×2 and (k) ×1. `execution.md` quotes the red-before-green run and falsifier (8) | PASS |
| W1 | Design §4 lists `CrpParametersAction.java` "(Javadoc only … no behaviour change)" | PASS |
| W2 | Falsifiers (9) column order, (10) quoted category (8 failures), (11) `\'`, (12) top-level `UNION`. Each red is quoted with its assertion in `execution.md`. The scanner was restored byte-identical (md5 recorded) | PASS |
| W3 | Design §7.1: the multi-table bullet is removed. Probe P2 is still detected. The new limits cover a trigger on `parameters` itself (probe P3 `[]`, as listed), `CALL`, `RENAME TABLE`, `LOAD DATA`, a view insert and Flyway out-of-order (Run 1 advisories A1, A2). The new claim "a trigger on another table … the hidden-write rule flags it" was verified two ways: probe P23 (single statement → Unreadable) and probe P24 (`BEGIN … DECLARE …; UPDATE parameters SET category = 2` → Unreadable) | PASS |
| W4 | Design §12: "Continued … at ~1,100 LOC … T03 closed at ~1,096" | PASS |
| W5 | `execution.md` Summary lists `59cef6bfbf` and `bf1f940f4b`, records the 1,769 explanation and marks the remediation commit as pending | PASS |
| FN-007 / AC-008 rows | Closed by W2 | PASS |

### Build gates (validator run, the only Maven process)

| Gate | Observed | Result |
|---|---|---|
| Clean compile (classes wiped) | Maven exit 0, BUILD SUCCESS. `Compiling 2434` / `1079` / `175` | PASS |
| Checkstyle 8.18 `--baseline`, 2 changed files | `violations: HEAD=0  working tree=0  delta=0` | PASS |
| Java hygiene, 2 files | `ok` ×2. 0 CR, 0 lines over 120 | PASS |
| Full suite `mvn -q -o -pl marlo-web -am test` | Maven exit 0. `Tests run: 1769, Failures: 0, Errors: 0, Skipped: 6`. The count is unchanged because the new checks are assertions in existing tests | PASS |
| Surefire | ScannerTest `tests="33" failures="0" errors="0"`. GateTest `tests="13" failures="0" errors="0"` | PASS |

The probe class was added temporarily, run alone and deleted, together with its class file and Surefire report.
Afterwards `git status` shows only the Leader's four remediation files and this report.

### Advisory nits (non-blocking, for `/akili-archive`)

- Design line 4 still says "No production class changes". §4 now lists the Javadoc-only edit; reword line 4 to "No
  production behaviour changes".
- `tasks.md` §9 Definition of Done items 1–3 are still `[ ]`.
- The `agent-context.md` pointer to this spec folder must follow the archive move (Run 1 A7).

### Archive readiness (final)

**Ready**, once the remediation is committed (`marlo-commit`, `[SPEC:changes/specificity-metadata-gate]`). Then:

```text
/akili-archive changes/specificity-metadata-gate
```

---

# Run 1 record (at `bf1f940f4b`)

## 1. Document Control

| Field | Value |
|---|---|
| Spec | `changes/specificity-metadata-gate` (CHG-SPECGATE-001) |
| Validated at | Run 1: `bf1f940f4b` on `feature/specificity-previews` (code range `2493487440..bf1f940f4b`). Run 2: the uncommitted remediation on top of it |
| Date | 2026-12-15 (both runs) |
| Validator | `/akili-validate`, T3 (`opus`). Independent: it neither wrote nor orchestrated this work |
| Inputs | `proposal.md`, `requirements.md`, `design.md`, `tasks.md`, `execution.md`. No `test-report.md` exists, so coverage was checked directly |
| AI Agent / Deliverable | `no` / `software`. No eval gate, no final look |
| UI design review | Not applicable: test-only spec, no screen (proposal §8) |

## 2. Summary (Run 1 verdict: FAIL on one clause; superseded by Run 2 above)

| Result | Check rows | Distinct issues |
|---|---|---|
| PASS | 40 | — |
| WARN | 6 | 5 (W1–W5) |
| FAIL | 1 | 1 (F1) |
| BLOCKED | 0 | 0 |

| ID | Result | Finding | Remediation |
|---|---|---|---|
| F1 | FAIL | FN-002 "an `UPDATE` that sets `category` or `key`" is missed when the assignment is written `:=`. Probe: `UPDATE parameters SET category := 2 WHERE id = 99;` gives `[]`. Confirmed on MySQL 8.0.43 against a temporary table: `UPDATE zz_probe SET c := 2` runs and sets `c = 2`. The shape is not listed in design §7.1 "Accepted limits" | In `scanUpdate`, also match `:` `=` after `category` or `key`. Add a fixture to case (j) and run a falsifier that removes the new branch. **Or** the owner amends §7.1 "Accepted limits" (0 of 1,628 migrations use `:=`) |
| W1 | WARN | `CrpParametersAction.java` (production) was changed, but design §4 does not list it and design §1 says "No production class changes". The change is Javadoc only (lines 121–122) and is recorded in `execution.md` | Add the file to design §4 as "edited, Javadoc only, user request after T03" |
| W2 | WARN | AC-008 "AND removing one shape's handling turns that shape's test red" has an executed falsifier for only 3 shapes: top-level `FROM`, `''`, and multi-row `VALUES`. Column order and backticks, quoted category, `\'` and top-level `UNION` each have a fixture test but no executed red | Run the falsifiers for the remaining shapes, or have the owner accept fixture-only evidence for them |
| W3 | WARN | Design §7.1 "Accepted limits" says a multi-table `UPDATE custom_parameters cp, parameters p SET p.category = 2` "is not detected". Probe P2 shows it is: `Unreadable(an UPDATE sets category or key)` | Delete that bullet. The limit does not exist |
| W4 | WARN | Design §12 records the ~1,050 re-baseline but not the ~1,100 continuation approved at the T02 gate (`execution.md`, "T02 gate decisions") | Add the continuation line to §12 |
| W5 | WARN | The `execution.md` Summary is stale. It still says "T03 pending approval", it omits commits `59cef6bfbf` (T03) and `bf1f940f4b` (Javadoc), and it lists the 1-test difference as open, although it is explained (§9) | Update the Summary |

## 3. Task Completion

| Task | Status | Evidence | Closing Reviewer | Result |
|---|---|---|---|---|
| T01 SQL scanner and shape tests | `[x]` | 6 falsifier reds quoted, plus falsifier 7 for the upsert. Leader re-run: 29/29 | PASS (attempt 2, after a FAIL on `ON DUPLICATE KEY UPDATE`) | PASS |
| T02 Gate check and gate test | `[x]` | 7 falsifier reds quoted. Disqualifier checks recorded. Surefire 33 + 13 | PASS (attempt 1) | PASS |
| T03 Docs and pending staging items | `[x]` | Pre- and post-change sweeps quoted. Name-only diff shows one file | PASS (attempt 1) | PASS |

The checkboxes in `tasks.md` §9 "Definition of Done" are still `[ ]`. Items 1–3 are met; item 4, the merge, is the
owner's call. Advisory: tick items 1–3 at archive time.

## 4. File Existence

| File (design §4) | Expected | Found | Result |
|---|---|---|---|
| `marlo-web/src/test/java/…/utils/specificity/SpecificityMigrationScanner.java` | new, no `@Test` | 568 lines, package-private, GPL header | PASS |
| `…/SpecificityMigrationScannerTest.java` | new | 274 lines, 33 `@Test` | PASS |
| `…/SpecificityMetadataGateTest.java` | new | 225 lines, 13 `@Test` | PASS |
| `docs/specs/domain/parameters/agent-context.md` | edited | +21 / −8 | PASS |
| `src/main/resources/database/migrations` | no file added | 1,628 files, unchanged; newest is still the baseline | PASS |
| `marlo-web/src/main/java/…/superadmin/CrpParametersAction.java` | not in design | Javadoc only, +2 / −1 | WARN (W1) |

## 5. Build Integrity

All of these were run by the validator. No other Maven process was active.

| Gate | Command / source | Observed | Result |
|---|---|---|---|
| Clean compile | Wipe classes, then `mvn -o -pl marlo-data,marlo-web -am test-compile -DskipTests` | Maven exit 0, BUILD SUCCESS. `Compiling 2434` (marlo-data), `1079` (marlo-web), `175` (test-classes) | PASS |
| Checkstyle 8.18 delta | `checkstyle.sh --baseline` on the 4 changed `.java` files | `violations: HEAD=0  working tree=0  delta=0` | PASS |
| Java hygiene | `java-hygiene-check.sh` on the same 4 files | `ok` ×4. 0 CR, 0 lines over 120 | PASS |
| Full suite | `mvn -q -o -pl marlo-web -am test` | Maven exit 0. `Tests run: 1769, Failures: 0, Errors: 0, Skipped: 6` | PASS |
| Surefire discovery | `target/surefire-reports/TEST-*.xml` | ScannerTest `tests="33" failures="0" errors="0"`. GateTest `tests="13" failures="0" errors="0"` | PASS |
| Environment boot | — | Not applicable: no server, DB or network (NF-001) | — |

## 6. Requirement Coverage

### 6.1 Requirements

| ID | Clause checked (quoted) | Owner (test / check) | Result |
|---|---|---|---|
| FN-001 | "each row … with category 2 MUST have its stored key"; "Every row of a multi-row insert is checked" | Scanner (a), (b), multi-row case; Gate (A), (B) | PASS |
| FN-002 | "an insert whose key or category is not a literal" | Scanner (l), (m); Gate (D) | PASS |
| FN-002 | "an insert in a shape the gate does not recognise" | Scanner (n), (o), (Q)×3; probes P9, P11, P12, P17, P20 → Unreadable | PASS |
| FN-002 | "an `UPDATE` that sets `category` or `key`" | Scanner (j), (k); Gate (C). **Gap:** the `:=` assignment is missed (F1) | **FAIL** |
| FN-002 | "a write … hidden from the statement head" (amended) | Scanner (r), (s), (t), (u); probe P10 (`WITH … UPDATE`) → Unreadable | PASS |
| FN-002 | "The failure MUST name the file and say why" | Gate (C), (D) assert the file and the reason | PASS |
| FN-003 | `DELETE`; `UPDATE` without category or key; category ≠ 2; other tables; comments | Scanner (b), (g), (h), (i); Gate (E); staging fixtures | PASS |
| FN-004 | "MUST NOT be read" at or before the baseline; "A baseline that matches no file fails" | Gate (G) with the `V2_10`/`V2_9` pair, falsifier 1; Gate (F), falsifier 2 | PASS |
| FN-005 | Exempted file skipped; "non-empty reason"; "a gated migration file that exists" | Gate (H); Gate (I) asserts all three failures; falsifier 3 | PASS |
| FN-006 | "add the stored key … with an existing area and the effects"; "rewrite … or add an exemption with a reason" | Gate (A) `add it`; Gate (C) `rewrite it` + `add an exemption with a reason`. Code text matches design §7.3 | PASS |
| FN-007 | Each 2026 shape "recognised and covered by a test of their own" | Scanner (a)–(f) plus 5 real files (DD-6) | WARN (W2, falsifier half) |
| DOC-001 | "required step … name the gate and the exemption list … keep the preview images optional" | `agent-context.md` 269–288: "Required step", `SpecificityMetadataGateTest`, `BASELINE`, `EXEMPTIONS`, "Preview images stay optional" | PASS |
| DOC-002 | TRD MO-1 and `AGENTS.md` "MUST NOT be edited"; "recorded as pending items" | `git diff --name-only` shows neither file. Both recorded in `execution.md` "Pending items for staging" | PASS |
| NF-001 | Runs in the normal unit suite, no DB or network | Both classes in the 1,769-test run; pure file I/O | PASS |
| NF-002 | Green on the current tree; reads the real folder and the real JSON | `realRunPassesOnTheRealFolderAndTheRealMetadata`; `realRunCanFailWhenAKeyIsMissingFromTheMetadata` (permanent falsifier 5) | PASS |
| NF-003 | GPL header; Checkstyle delta; "No production class changes behaviour" | Headers present; delta 0; the only production diff is a Javadoc comment | PASS |

The table has 16 rows, but FN-002 is split by clause, so the counts are per requirement: 10 PASS, 1 WARN, 1 FAIL.

### 6.2 Acceptance criteria

| AC | Clause | Owner | Result |
|---|---|---|---|
| AC-001 | names `new_flag` and the file and "says to add the entry"; "with the entry added, it passes" | Gate (A), both halves | PASS |
| AC-002 | "**BUT it must NOT** name `a`" | Gate (B) `assertFalse(…contains("flag_a"))` | PASS |
| AC-003 | fails naming the file; "the message names both fixes" | Gate (C) | PASS |
| AC-004 | key from a column → unreadable | Gate (D) | PASS |
| AC-005 | all five harmless statements → pass | Gate (E) covers all five | PASS |
| AC-006 | baseline with no file fails; "**AND IT MUST NOT** read any migration at or before a valid baseline" | Gate (F); Gate (G): the before and at files carry unknown category-2 keys and produce no failure | PASS |
| AC-007 | exemption with a reason passes; empty reason, missing file or not-gated file fails | Gate (H), (I) | PASS |
| AC-008 | each shape yields exactly the expected keys; "**AND** removing one shape's handling turns that shape's test red" | Fixtures: PASS. Executed falsifiers for 3 of 7 shape families only | WARN (W2) |
| AC-009 | current tree passes against the real folder and JSON | Real-run test | PASS |

## 7. Linting & Code Quality

Checkstyle and hygiene are clean (§5).

### 7.1 Adversarial probe (scanner silent-pass sweep)

22 probes ran as a throwaway JUnit class. It was added temporarily, run alone, then deleted, together with its class
file and Surefire report. `git status` was clean afterwards.

| Probe | Input (abridged) | Scanner output | Verdict |
|---|---|---|---|
| P1 | `UPDATE parameters SET category := 2 WHERE id = 99` | `[]` | **Silent pass → F1** |
| P2 | `UPDATE custom_parameters cp, parameters p SET p.category = 2` | `Unreadable(an UPDATE sets category or key)` | Detected. Design says otherwise → W3 |
| P3 | `CREATE TRIGGER … BEFORE INSERT ON parameters … SET NEW.category = 2`, then a category-1 insert | `[]` | Silent pass; outside the FN-002 glossary (advisory A1) |
| P4 | `CALL add_specificity('k', 2)` | `[]` | Silent pass; outside the glossary (A1) |
| P5 | `RENAME TABLE … parameters_new TO parameters` | `[]` | Silent pass; outside the glossary (A1) |
| P6 | `LOAD DATA … INTO TABLE parameters` | `[]` | Silent pass; outside the glossary (A1) |
| P14 | `CREATE VIEW pv AS SELECT * FROM parameters`, then `INSERT INTO pv …` | `[]` | Silent pass; outside the glossary (A1) |
| P7, P9, P11, P12, P13, P16, P17, P20, P21 | hex category, `VALUES ROW`, `DISTINCT`, `LIMIT`, alias upsert, unterminated string, `PARTITION`, qualified columns, `ALTER … DEFAULT 2` + insert without category | Unreadable | Fail-closed, correct |
| P8, P15 | category `02`; `--` followed by a newline | `Category2Insert` | Correct (MySQL semantics) |
| P10, P18 | `WITH … UPDATE parameters SET category = 2`; `UPDATE LOW_PRIORITY IGNORE parameters …` | Unreadable | Correct |
| P19 | `UPDATE parameters SET (category) = 2` | `[]` | Discarded: MySQL rejects it (`ERROR 1064`) |
| P22 | description `'Update parameters for X'` | Unreadable | Documented false red (§7.1) |

### 7.2 4R advisory (does not drive the verdict)

| ID | Lens | Finding | Suggestion |
|---|---|---|---|
| A1 | Risk | Triggers, `CALL`, `RENAME TABLE`, `LOAD DATA … INTO TABLE parameters` and inserts through a view can create a category-2 row without producing a finding. None of these is a "statement on `parameters`" under the requirements glossary, so this is not a violation. No migration since the baseline uses them. History has triggers, on other tables (`V2_0_0_20170103_1151__MogsP&R.sql:710`) | List them in design §7.1 "Accepted limits", or fail closed on any `CREATE TRIGGER … ON parameters`, `RENAME TABLE … parameters`, `LOAD DATA … parameters` |
| A2 | Risk | `MarloFlywayConfiguration.java:95` sets `flyway.setOutOfOrder(true)`. A migration versioned at or before the baseline but merged later is applied by Flyway and never read by the gate. Three such files exist today on `dev` (`V2_6_0_20260826_2215…`, `…20261028_1817…`, `…20261029_0834…`); none touches `parameters`. FN-004 mandates this behaviour, so it is a premise risk, not a defect | Pin the pre-baseline file set (a count or a manifest) so a newly appearing pre-baseline file fails, or record it as an accepted limit |
| A3 | Reliability (carried from T01) | `/*! … */` executable comments and non-default `sql_mode` | Already in design §7.1 "Accepted limits" |
| A4 | Reliability (carried from T02) | `CONCAT`-split dynamic SQL; description prose that reads like a write fails closed | Already in §7.1; the prose case is also in `agent-context.md` |
| A5 | Readability (carried from T01) | The class Javadoc lacked the upsert rule | Resolved: `SpecificityMigrationScanner.java:42` lists `ON DUPLICATE KEY UPDATE` |
| A6 | Reliability (carried from T01) | Trailing `GROUP BY` / `ORDER BY` / `LIMIT` in a `FROM` body is skipped, not rejected. None of them can write | Keep. A future writing clause belongs in a statement-level check |
| A7 | Doc (carried from T03) | The `agent-context.md` pointer `docs/specs/changes/specificity-metadata-gate/` goes stale at archive | Update it in `/akili-archive` |

## 8. Design Conformance

| Area | Check | Result |
|---|---|---|
| §7.1 classification | Exact table match (backticks, schema), `DELETE` ignored, the `UPDATE` `SET` scan, the hidden-write rule | PASS |
| §7.1 "Accepted limits" | The multi-table `UPDATE` bullet is false (P2) | WARN (W3) |
| §7.2 insert parsing | `VALUES`, top-level `SELECT … UNION`, literal key, integer category quoted or not, column-count check | PASS |
| §7.3 gate check and messages | Numeric segment compare; baseline-exists check; exemption validation; two finding messages plus five structural messages, word for word | PASS |
| §7.4 wiring | `BASELINE` = `V2_6_0_20261130_1534__…`; empty `EXEMPTIONS`; real folder and real JSON through `SpecificityMetadataLoader.load`; non-empty-keys assertion | PASS |
| DD-1…DD-7 | Test tree; fail closed; head plus exact table; constant baseline; constant exemption map; held-out real files; pure gate method | PASS |
| §12 budget | ~1,096 LOC delivered. §12 still shows ~1,050 as the last tripwire | WARN (W4) |
| `execution.md` summary | Stale commit list and open items | WARN (W5) |
| Proposal intent and non-goals | Forward-only fail-closed gate (Option B). No CI change (R1). No history replay. Images optional. TRD and `AGENTS.md` untouched | PASS |
| Cross-document figures | See the table below | PASS |

| Figure | Where claimed | Measured | Match |
|---|---|---|---|
| 1,628 migrations | proposal §3, requirements §2, design P-1/P-8 | `ls … \| wc -l` = 1628; 0 non-version names; 1 directory | Yes |
| 87 JSON keys | proposal §3, requirements §2 | `specificities` entries = 87 | Yes |
| "Exactly 5 change sites" | proposal §7, design §13, execution pending item 1 | `docs/trd/trd.md:950` says it, word for word | Yes |
| 5 held-out real files | design §2, tasks T01 | 5 `real…` tests | Yes |
| 6 falsifiers (T01), 7 (T02) | tasks T01/T02 | 6 and 7 reds quoted in `execution.md` | Yes |
| 33 + 13 tests | execution T02 | 33 + 13 `@Test`; Surefire 33 + 13 | Yes |
| LOC 568 / 274 / 225 / +29 docs | execution | `wc -l` 568 / 274 / 225; diff +21/−8 | Yes |

## 9. Test Evidence Summary

| Item | Value |
|---|---|
| Full suite | 1,769 run, 0 failures, 0 errors, 6 skipped (validator run, Maven exit 0) |
| This spec's tests | 46 = `SpecificityMigrationScannerTest` 33 + `SpecificityMetadataGateTest` 13 |
| 1,769 vs the computed 1,768 | **Explained.** The 1,722 baseline comes from the previews spec's validation (`docs/specs/archive/2026-12-15-changes--specificity-previews/validation-report.md:145`), measured before commit `1ac97f539d`. That commit added one test, `SpecificityMetadataTest.caseMKeysWithoutEntryAreReportedSortedAndDistinct`. Surefire now shows that class with 14 tests, against 13 in the archived report. 1,722 + 1 + 46 = 1,769. No unexplained test |
| Falsifiers | 14 executed reds quoted in `execution.md` (6 + 1 in T01, 7 in T02). They were not re-run here; the validator ran its own 22 probes (§7.1) |

## 10. Agent Guide / Constitution Impact

| Check | Result |
|---|---|
| `execution.md` has no `## Constitution Impact` section; no module boundary or public surface moved | PASS |
| Shared files untouched on the spec branch (TRD, `AGENTS.md`, personas); both edits recorded as pending items for `staging`, with lead review | PASS |

Pending for `staging` (unchanged by this validation): TRD MO-1 "5 → 6 change sites" and the `AGENTS.md` Specificity
Implementation Guide step 6. These are constitutional, so they need lead review.

## 11. Remediation

| # | Fixes | Action | Size |
|---|---|---|---|
| 1 | F1 | `scanUpdate`: treat `:=` like `=` after `category` or `key`. Add a fixture `UPDATE parameters SET category := 2 …` to case (j). Run a falsifier that removes the branch and quote its red. **Alternative:** owner amends design §7.1 "Accepted limits" | ~5 LOC + 1 assertion |
| 2 | W3 | Delete the multi-table `UPDATE` bullet from design §7.1 "Accepted limits" (correction closure: grep `multi-table` across the spec folder) | Doc |
| 3 | W1, W4, W5 | Design §4: add the Javadoc-only file. Design §12: add the ~1,100 continuation. `execution.md` Summary: add commits `59cef6bfbf` and `bf1f940f4b`, mark T03 committed, close the 1-test item with the §9 explanation | Doc |
| 4 | W2 | Run falsifiers for column order, quoted category, `\'` and top-level `UNION`, or have the owner accept fixture-only evidence | Small |
| 5 | A1, A2 (advisory) | Record them as accepted limits, or add the checks | Optional |

## 12. Archive Readiness Recommendation

**Run 2: ready after the remediation commit (see the top of this report).** Run 1 recommendation, kept for the record:

**Not ready.** F1 is unresolved on a MUST clause of FN-002. After remediation 1 (either the fix or an owner-approved
amendment to the accepted limits) and items 2–3, re-run `/akili-validate changes/specificity-metadata-gate`. The WARN
items do not block archive once accepted. Merging into `staging` together with `feature/specificity-previews` after QA
remains the owner's call.
