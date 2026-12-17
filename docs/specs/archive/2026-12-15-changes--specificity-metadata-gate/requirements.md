# Specificity Metadata Gate — Requirements

> A unit test fails when a migration added after a fixed baseline creates a specificity without an entry in
> `specificity-metadata.json`. It fails closed: a change to the `parameters` table that it cannot read is a failure,
> not a pass.

## Document Control

| Field | Value |
|---|---|
| Spec Path | `changes/specificity-metadata-gate` |
| Spec ID | CHG-SPECGATE-001 |
| Type | Change |
| Deliverable | software |
| AI Agent | no |
| Depth | Standard (raised from Lite at the design budget, `design.md` §12) |
| Approval Mode | gated |
| Branch | `feature/specificity-previews`, shared with the previews spec: both are one development and go to QA together (Kenji, 2026-12-15) |
| Source | `proposal.md` (approved 2026-12-15, Option B; R1 decided: local `mvn test` + AKILI gates, no CI) |
| Depends on | `changes/specificity-previews` (archived; same branch, not yet merged into `staging`) |

## Glossary

| Term | Meaning here |
|---|---|
| Specificity | A `parameters` row with `category = 2` |
| Stored key | `parameters.key` as written in the migration (`crp_…` keys keep their stored form) |
| Metadata file | `marlo-web/src/main/resources/specificities/specificity-metadata.json` |
| Baseline | The version of the newest migration that existed when the gate was added. Migrations at or before it are never read |
| Gated migration | A migration file whose version is newer than the baseline |
| Statement on `parameters` | Any `INSERT`, `REPLACE`, `UPDATE` or `DELETE` whose target table is `parameters`. `custom_parameters` and other tables are not this |
| Exemption | A reviewed entry naming one gated migration file and the reason the gate skips it |

## 1. Overview

The archived spec `changes/specificity-previews` gave every specificity an optional metadata entry and left its
upkeep unenforced (pending item D3). Since `1ac97f539d` a missing entry only produces a runtime `WARN`. This spec
adds a build-time check over **new** migrations only. A whole-history check was measured and rejected
(`proposal.md` §3 row 5).

## 2. Problem Statement

A developer who adds a specificity and skips the JSON entry ships a row under *Other* with no chips. Nothing fails
before merge (`proposal.md` §3 rows 1–3). Re-playing all 1,628 migrations cannot answer the question: it finds 59
of the 87 keys and reports 13 false positives (`probes/history-parse-probe.py`, run at `1ac97f539d`).

## 3. In-Scope Requirements

### Functional

- **CHG-SPECGATE-001-FN-001** — For every gated migration, each row a statement inserts into `parameters` with
  category 2 MUST have its stored key in the metadata file. Otherwise the test MUST fail and name the key and the
  migration file. Every row of a multi-row insert is checked.
- **CHG-SPECGATE-001-FN-002** — The gate MUST fail closed. A statement on `parameters` in a gated migration fails
  the test when it could make a key a specificity and the gate cannot resolve it to literal keys and categories.
  This covers:
  - an insert whose key or category is not a literal;
  - an insert in a shape the gate does not recognise;
  - an `UPDATE` that sets `category` or `key`;
  - a write to `parameters` hidden from the statement head: an `INSERT`, `REPLACE` or `UPDATE` on `parameters`
    inside a string literal (dynamic SQL run with `PREPARE` / `EXECUTE`), or anywhere in a statement that does not
    itself start as a write on `parameters` (a stored-procedure body, an `IF … THEN` block). *(Amended 2026-12-15,
    T01 gate, Kenji: option (a).)*

  The failure MUST name the file and say why.
- **CHG-SPECGATE-001-FN-003** — Statements that cannot create a specificity MUST NOT fail the test:
  - a `DELETE` on `parameters`;
  - an `UPDATE` that sets neither `category` nor `key`;
  - an insert whose literal category is not 2;
  - any statement on another table, `custom_parameters` included;
  - any statement inside an SQL comment.
- **CHG-SPECGATE-001-FN-004** — Migrations at or before the baseline MUST NOT be read. The baseline MUST name a
  migration file that exists. A baseline that matches no file fails the test.
- **CHG-SPECGATE-001-FN-005** — A gated migration listed in the exemption list MUST be skipped. Every exemption
  MUST carry a non-empty reason and MUST name a gated migration file that exists. An exemption that breaks either
  rule fails the test. The list starts empty.
- **CHG-SPECGATE-001-FN-006** — Every failure message MUST say how to fix it:
  - add the stored key to the metadata file, with an existing area and the effects it has;
  - or, for an unreadable statement, rewrite it in a supported shape or add an exemption with a reason.
- **CHG-SPECGATE-001-FN-007** — The insert shapes found in the 2026 migrations MUST each be recognised and covered
  by a test of their own:
  - `VALUES` with one row and with several rows;
  - `INSERT … SELECT` with literal values, with and without `FROM` / `WHERE NOT EXISTS`;
  - any column order, with or without backticks;
  - quoted and unquoted category values;
  - strings containing commas, parentheses and escaped quotes.

### Documentation

- **CHG-SPECGATE-001-DOC-001** — `docs/specs/domain/parameters/agent-context.md` MUST describe the metadata entry
  as a **required** step when adding a specificity, name the gate and the exemption list, and keep the preview
  images optional.
- **CHG-SPECGATE-001-DOC-002** — The TRD scenario MO-1 (`docs/trd/trd.md:950`) and the `AGENTS.md` "Specificity
  Implementation Guide" MUST NOT be edited on this branch. Both changes MUST be recorded as pending items for
  `staging`, subject to lead review (Shared-File Write Discipline).

### Non-Functional

- **CHG-SPECGATE-001-NF-001** — The gate MUST run in the normal unit suite (`mvn -q -o -pl marlo-web -am test`)
  with no database, network or running server.
- **CHG-SPECGATE-001-NF-002** — On the current tree (no gated migration) the gate MUST pass, and it MUST read the
  real migration folder and the real metadata file, not copies.
- **CHG-SPECGATE-001-NF-003** — New Java files carry the GPL header and pass the Checkstyle delta gate. No
  production class changes behaviour.

## 4. Out-of-Scope

- CI wiring: tests stay skipped in the staging and dev pipelines (decided 2026-12-15, R1).
- Re-playing or validating migrations at or before the baseline.
- Stale metadata entries for deleted specificities.
- Requiring preview images.
- Editing `docs/trd/trd.md` or `AGENTS.md` (DOC-002).

## 5. Personas Affected

| Persona | Effect |
|---|---|
| Developer / AKILI Implementer adding a specificity | A local test run fails until the JSON entry exists |
| Reviewer of a migration PR | Sees every exemption, with its reason, in the diff |

## 6. Acceptance Criteria

**AC-001 (FN-001, FN-006)**

- GIVEN a gated migration inserting `new_flag` with category 2,
- AND `new_flag` absent from the metadata file,
- WHEN the suite runs,
- THEN the gate fails, naming `new_flag` and the file and saying to add the entry;
- AND with the entry added, it passes.

**AC-002 (FN-001)**

- GIVEN a multi-row insert of `a` (category 2) and `b` (category 2) with only `a` in the metadata file,
- THEN the gate fails naming `b`,
- BUT it must NOT name `a`.

**AC-003 (FN-002, FN-006)**

- GIVEN a gated migration with `UPDATE parameters SET category = 2 WHERE id = 99`,
- THEN the gate fails naming the file, and the message names both fixes.

**AC-004 (FN-002)**

- GIVEN a gated insert into `parameters` whose key comes from a column (`SELECT p.key …`),
- THEN the gate fails as unreadable.

**AC-005 (FN-003)**

- GIVEN a gated migration containing only:
  - `DELETE FROM parameters …`;
  - `UPDATE parameters SET description = …`;
  - an insert with category 1;
  - inserts into `custom_parameters`;
  - a commented-out category-2 insert;
- THEN the gate passes.

**AC-006 (FN-004)**

- GIVEN the baseline renamed to a version with no file, THEN the gate fails.
- AND IT MUST NOT read any migration at or before a valid baseline.

**AC-007 (FN-005)**

- GIVEN an exemption for the failing file in AC-003 with a reason, THEN the gate passes.
- AND an exemption with an empty reason, or naming a file that does not exist or is not gated, fails the gate.

**AC-008 (FN-007)**

- GIVEN each shape of FN-007 written as a fixture, THEN each yields exactly the expected keys and categories.
- AND removing one shape's handling turns that shape's test red.

**AC-009 (NF-002)**

- GIVEN the current tree, THEN the gate passes against the real migration folder and metadata file.

## 7. Defect Classes And Their Gates

| Defect class | Gate | Automated? |
|---|---|---|
| Parser misses a shape and lets a specificity through silently (the dominant risk) | Per-shape fixture tests (FN-007) plus fail-closed classification (FN-002); each with an executed falsifier | Yes |
| Gate passes because it reads nothing: wrong folder, empty file list, baseline after every file | NF-002 plus a check that the migration folder and the baseline file are found (FN-004) | Yes |
| False red on a legitimate migration | FN-003 fixtures; actionable message and exemption (FN-005, FN-006) | Yes |
| Exemption list rots (dead files, no reason) | FN-005 checks | Yes |
| Test class not discovered by Surefire | Surefire report shows the class and its test count | Yes, read at verification |
| Java does not compile / Checkstyle violation | Clean compile; Checkstyle 8.18 delta vs HEAD (`CLAUDE.md` gates) | Yes |
| Gate never runs in CI | None. Accepted risk (R1, 2026-12-15): local `mvn test` and AKILI gates only | No — accepted |

## 8. Constitutional Compliance Checklist

- [x] Phase replication: not applicable.
- [x] Save validation: not applicable.
- [x] Specificity: none added; the gate guards future ones.
- [x] Migrations: none added. Fixture SQL lives under test resources, never in the migrations folder.
- [x] i18n: not applicable (test-only messages, English).
- [x] License header: every new Java file.
- [x] Code style: Checkstyle delta gate.
- [x] Shared files: TRD and `AGENTS.md` untouched; pending items recorded (DOC-002).
- [x] Branching: feature branch `feature/specificity-previews`, shared with the previews spec; merge target `staging`.

## 9. Requirement ID Index

| ID | Short name | AC |
|---|---|---|
| FN-001 | Category-2 insert needs a metadata entry | AC-001, AC-002 |
| FN-002 | Fail closed on unreadable statements | AC-003, AC-004 |
| FN-003 | Harmless statements pass | AC-005 |
| FN-004 | Baseline: real file, nothing before it read | AC-006 |
| FN-005 | Reviewed exemptions | AC-007 |
| FN-006 | Actionable messages | AC-001, AC-003 |
| FN-007 | Shape coverage | AC-008 |
| DOC-001 | agent-context step required | — (task review) |
| DOC-002 | TRD / AGENTS.md as pending items | — (task review) |
| NF-001 | Runs in the unit suite | AC-009 |
| NF-002 | Real artifacts, green on current tree | AC-009 |
| NF-003 | Header, Checkstyle, no production change | — (gates) |
