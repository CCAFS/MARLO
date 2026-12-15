# Archive Summary — Specificity Metadata Gate

> **Outcome: delivered.** A test-only gate now fails `mvn test` when a migration newer than the baseline creates a
> specificity (a category-2 `parameters` row) that has no entry in `specificity-metadata.json`. It also fails on any
> statement on `parameters` it cannot read. Validation Run 2: 47 PASS, 0 WARN, 0 FAIL.

## 1. Document Control

| Field | Value |
|---|---|
| Spec ID | CHG-SPECGATE-001 |
| Original spec path | `docs/specs/changes/specificity-metadata-gate/` |
| Archive path | `docs/specs/archive/2026-12-15-changes--specificity-metadata-gate/` |
| Archive date | 2026-12-15 |
| Branch | `feature/specificity-previews`, shared with `changes/specificity-previews`; both go to QA together |
| Final commit before archive | `a45a018dbf` (pushed) |
| Final status | **Complete.** Not yet merged into `staging` (owner's call after QA) |

## 2. Requirements Delivered

| Requirement | Delivered by |
|---|---|
| FN-001 category-2 insert needs a JSON entry (every row of a multi-row insert) | `SpecificityMigrationScanner.gate`, gate test (A), (B) |
| FN-002 fail closed: non-literal key or category, unknown shape, `UPDATE` of `category` / `key` (`=` and `:=`), hidden writes | Scanner (j)–(o), (q)–(t); gate test (C), (D) |
| FN-003 harmless statements pass | Scanner (b), (g)–(i), (u); gate test (E); staging fixtures |
| FN-004 baseline, numeric version compare | Gate test (F), (G) |
| FN-005 exemptions with a reason, validated | Gate test (H), (I) |
| FN-006 actionable messages with both fixes | Design §7.3; gate test (A), (C) |
| FN-007 / AC-008 each shape tested, and removing it turns its test red | Scanner (a)–(f) plus 5 real files; falsifiers (1)–(12) |
| NF-001 – NF-003 unit suite, real artifacts, no production behaviour change | Real run on the real folder and JSON; the only production edit is a Javadoc |
| DOC-001 required step documented | `docs/specs/domain/parameters/agent-context.md` |
| DOC-002 TRD and `AGENTS.md` untouched; pending items recorded | `execution.md` "Pending items for staging"; kaizen entry |

## 3. Files Changed

| File | Change |
|---|---|
| `marlo-web/src/test/java/org/cgiar/ccafs/marlo/utils/specificity/SpecificityMigrationScanner.java` | New, 570 lines: lexer, statement classifier, insert parser, hidden-write rule, gate method |
| `…/SpecificityMigrationScannerTest.java` | New, 277 lines, 33 tests |
| `…/SpecificityMetadataGateTest.java` | New, 225 lines, 13 tests: real run plus fixtures |
| `docs/specs/domain/parameters/agent-context.md` | The metadata step is now required and gated |
| `marlo-web/src/main/java/org/cgiar/ccafs/marlo/action/superadmin/CrpParametersAction.java` | Javadoc only (user request) |

Commits: `5a9a14f422`, `6ee98e556e`, `59cef6bfbf`, `bf1f940f4b`, `a45a018dbf`.

## 4. Test Evidence

- **Full suite:** `Tests run: 1769, Failures: 0, Errors: 0, Skipped: 6`. Clean compile; Checkstyle delta 0.
- **Falsifiers:** 12 of them, each turning its named case red. The reds are quoted in `execution.md`.
- **`test-report.md`:** not produced, because `/akili-test` was not run. Validation checked coverage directly at
  clause level, in both runs.

## 5. Validation

| Run | Result |
|---|---|
| 1 | 1 FAIL (`UPDATE … SET category := 2` passed silently) and 5 WARN (documentation drift, AC-008 falsifier gap) |
| 2 | 47 PASS, 0 WARN, 0 FAIL. Archive-ready |

## 6. Accepted Warnings Or Follow-Ups

- **CI never runs the gate** (decision R1, accepted at proposal). Only local `mvn test` and the AKILI gates do.
- **Accepted limits** (design §7.1):
  - `/*! */` executable comments and a non-default `sql_mode`;
  - dynamic SQL split across `CONCAT` pieces;
  - a trigger on `parameters` itself;
  - `CALL`, `RENAME TABLE`, `LOAD DATA` and an insert through a view;
  - Flyway `setOutOfOrder(true)`: migrations versioned at or before the baseline but merged later.
- **Pending for `staging`** (lead review):
  - TRD MO-1 changes from 5 to 6 change sites;
  - `AGENTS.md` gets the new step 6.

  Both are recorded in the kaizen entry.
- **Merge** into `staging` together with `feature/specificity-previews` after QA.

## 7. Historical Notes

- The design was re-baselined from Lite to Standard. LOC grew from ~700 to ~1,100, both approved at gates.
- **Execute-time amendment, approved at the T01 gate:** "hidden writes" (dynamic SQL and procedure bodies), option (a).
- **Defects that escaped full review:**
  - `ON DUPLICATE KEY UPDATE`: caught by the T01 Reviewer.
  - The `:=` assignment: caught only at validation.
  - Two wrong accepted-limit claims written by the Leader: caught at validation and in the remediation review.

## 8. Diagrams

None: the spec has no `diagrams/` folder and no baseline diagram slot.
