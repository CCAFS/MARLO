# OICR quantifications duplicated in later phases — Requirements

**Spec ID:** BUG-OICR-QUANT-001
**Status:** Approved — auto-approved (pre-approved mode), 2026-12-16
**Owner:** Kenji Tanaka
**Reviewers:** Tech lead; QA (Maria Camila Giraldo)
**Last Updated:** 2026-12-16
**Related PRD sections:** docs/prd.md — OICR (outcome impact case report) reporting
**Related UX/UI Design sections:** not applicable — no screen changes
**Related TRD sections:** docs/trd/trd.md §3 (data model), §5 (save pipeline, phase replication)
**Related Infrastructure sections:** not applicable
**Companion ai-context docs:** reports/ai-context/persistence-replication-managerimpl.md

| Control | Value |
|---|---|
| Type | Bug (Bug Mode) |
| Deliverable | software |
| AI Agent | no |
| Depth | **Full** — data cleanup migration on production data |
| Approval Mode | pre-approved (Kenji Tanaka, 2026-12-16) — inherited from `proposal.md`; the destructive cleanup was decided explicitly (proposal D1) |
| Jira | A2-2841 |
| Proposal | `proposal.md` (root cause confirmed, Blast Radius run at `b5c2bf87dc`) |

## 1. Overview

Saving an OICR appends a copy of each quantification to every later phase instead of updating the copy already there.
This spec fixes the forward replication of quantifications (save, edit, delete), keeps the quantification type on
replicated rows, and removes the duplicates already stored, with a backup of every deleted row.

## 2. Problem Statement

- Each save, even with no change, adds a full copy of the OICR's quantifications to every later phase whose values
  fall outside -128..127, are 0, or have no quantification kind (proposal §9, *Root Cause*).
- Local copy `aiccradb` (2026-12-16): 22,748 rows, 18,201 surplus duplicates, 100 OICRs (proposal §3).
- Replicated rows lose the quantification type: 22,650 of 22,748 rows have none (proposal §3).
- An edited value survives in later phases next to the new one (proposal §9, *Edit path*, from the code).

## 3. In-Scope Requirements

### Functional

- **BUG-OICR-QUANT-001-FN-001 — Unchanged save adds no rows.** Saving an OICR whose quantifications did not change
  MUST leave the number of quantification rows of every phase unchanged, whatever the numeric value (any magnitude,
  0 or empty) and whether or not the quantification kind (`typeQuantification`), comments or target unit are empty.
- **BUG-OICR-QUANT-001-FN-002 — One copy per value forward.** After a save in phase P, each phase the save replicates
  to MUST hold each distinct saved value once; identical rows in phase P are one value, as in MIG-001 (proposal O2;
  amended 2026-12-16, see `execution.md` Pivot Record T01).
- **BUG-OICR-QUANT-001-FN-003 — Edit replaces forward.** Changing a quantification's number, quantification kind
  (`typeQuantification`, the A/B selector), target unit or comments in phase P MUST replace the old value in the phases
  the save replicates to; the old value MUST NOT remain there. Changing only the quantification type
  (`quantificationType`) updates the copied type of the forward row (FN-005). Clearing the type in the form (id `-1`)
  keeps the stored type, as today.
- **BUG-OICR-QUANT-001-FN-004 — Delete removes forward.** Removing a quantification in phase P MUST remove its copy
  from the phases the save replicates to, including copies with empty comments, empty target unit, number 0 or no
  quantification kind (`typeQuantification`).
- **BUG-OICR-QUANT-001-FN-005 — Type is replicated.** A row created by the forward replication MUST carry the
  quantification type (`quantificationType`) of its source row. The quantification type is copied, never matched.
- **BUG-OICR-QUANT-001-FN-006 — Replication targets unchanged.** The set of phases a save replicates to MUST stay as
  today (Planning → every later phase; Reporting → its upkeep phase onwards). Rows that exist only in a later phase
  and match no saved, edited or deleted value MUST NOT be touched. Known consequence: rows of one OICR and phase that
  differ only by quantification type are one value for the match (FN-005: the type is not matched), so the next save of
  that value leaves one row carrying the saved type.

### Data / Migration

- **BUG-OICR-QUANT-001-MIG-001 — Remove stored duplicates.** A migration MUST delete every quantification row that is
  identical to an older row (smaller id) of the same OICR and phase — same quantification kind, number, target unit,
  comments and quantification type, text compared byte for byte (case and trailing spaces significant), NULL equal to
  NULL, and an empty string a value distinct from NULL — keeping the oldest row of each group.
- **BUG-OICR-QUANT-001-MIG-002 — Backup first.** Every row the migration deletes MUST first be copied, unchanged and
  with its id, into a backup table; a row is deleted only if its copy exists.
- **BUG-OICR-QUANT-001-MIG-003 — Safe on any database.** The migration MUST assume no ids or rows, MUST succeed on an
  empty table and on a database where it already ran, and a second run MUST copy and delete 0 rows.

### Non-Functional

- **BUG-OICR-QUANT-001-NF-001 — Other callers keep working.** Every existing caller of the quantification manager
  (the OICR action and the REST `ExpectedStudiesItem`) MUST compile and keep its current call shape.
- **BUG-OICR-QUANT-001-NF-002 — Constitution.** Phased data stays forward-only (past phases untouched); the save
  pipeline order is unchanged; the migration follows the Flyway naming rule.

### UI / Security

Not applicable — no screen, permission or authentication change.

## 4. Out-of-Scope

- Backfilling the quantification type of rows already stored without one (proposal Q3).
- The latent `Boolean ==` in `ProjectExpectedStudySdgAllianceLeverManagerImpl` (proposal §9, siblings).
- Skipping the replication of unchanged rows; changing which phases are replication targets.
- Dropping the backup table (a later release, proposal D1).
- Reports, summaries and REST read paths (they read clean data once the table is clean).

## 5. Personas Affected

| Persona | Effect |
|---|---|
| Cluster leaders / OICR editors | Later phases stop showing repeated quantification values |
| PMU / reporting | Summaries and exports read one row per value |
| Admin / DBA | A backup table `project_expected_study_quantifications_bkp_a2841` appears until a later release drops it |

## 6. Acceptance Criteria

**FN-001 — the reproduction (regression scenario)**
- GIVEN an OICR in a Planning phase with later phases, holding one quantification with number 569
- AND each later phase already holds one copy of it
- WHEN the OICR is saved twice without changes
- THEN each later phase holds exactly one row with number 569
- BUT it must NOT add a row in any phase
- AND IT MUST behave the same for number 44, number 0, an empty number and an empty quantification kind (`typeQuantification`)

**FN-002 — replication of a new value**
- GIVEN phase P holds a new quantification with number 1,500 that no later phase has
- WHEN the OICR is saved
- THEN each later phase holds one row with number 1,500
- AND IT MUST hold one row, not two, when phase P holds two identical rows with number 1,500

**FN-003 — edit**
- GIVEN phase P and every later phase hold one quantification with number 569, unit "trained"
- WHEN the user changes it in phase P to 600, unit "trained", and saves
- THEN every later phase holds one row with 600
- BUT it must NOT keep the row with 569 in any later phase
- AND IT MUST leave exactly one row with 600 in a later phase that already held 600 before the edit (amended
  2026-12-16)
- AND IT MUST behave the same when only the comments, the target unit or the quantification kind (`typeQuantification`) change

**FN-004 — delete**
- GIVEN phase P and every later phase hold one quantification with number 0 and empty comments
- WHEN the user removes it in phase P and saves
- THEN no later phase holds it

**FN-005 — type**
- GIVEN phase P holds a quantification with quantification type T
- WHEN the save replicates it to a later phase
- THEN the later phase's row has quantification type T

**FN-006 — untouched rows**
- GIVEN a later phase holds a quantification that does not exist in phase P
- WHEN the OICR is saved in phase P
- THEN that row is still there, unchanged

**MIG-001 / MIG-002 / MIG-003**
- GIVEN a copy of the AICCRA data with 2,371 duplicate groups (18,201 surplus rows)
- WHEN the migration runs
- THEN 0 duplicate groups remain, every distinct (OICR, phase, value) is still present once, and the backup table holds
  exactly the 18,201 deleted rows
- AND IT MUST, on a second run, copy and delete 0 rows
- AND IT MUST, on a database with an empty table, succeed and change nothing
- BUT it must NOT delete a row whose copy is not in the backup table

### Defect classes and their gates

| Defect class this spec can produce | Gate |
|---|---|
| Replication still adds rows (matching wrong) | Unit regression suite, red on base `b5c2bf87dc`, green after (FN-001..006) |
| Edit path leaves the old value | Unit case FN-003, plus the live edit check on a throwaway copy |
| Signature change breaks a caller | Clean compile of `marlo-data` + `marlo-web` (the REST caller included) |
| Migration deletes a distinct row | Per-(OICR, phase) distinct-value counts, text compared with `BINARY`, before vs after on a throwaway copy of real data, must be equal |
| Migration not idempotent / fails on clean DB | Second run counts (0/0) and a run on an empty-table copy |
| Stale Hibernate collection re-creates rows within one request | Unit cases with a stale and a refreshing DAO (must agree), plus the blocking live save on a throwaway copy with two identical values in phase P |
| Checkstyle / style | Checkstyle 8.18 delta against HEAD = 0 |

Residual risk: the save walk keeps the phase's in-memory collection in step with its own deletes and adds (design
DD-7), so the result does not depend on whether Hibernate refreshes that collection; the unit suite proves both DAO
variants agree and the live check confirms it on a real session (design P-3, Low).

## 7. Constitutional Compliance Checklist

| Rule | Status |
|---|---|
| Phased data forward-only | Honored — only the save phase and later phases are written (FN-006) |
| Save pipeline pattern | Unchanged — `validate()` and the validator are not touched |
| Spring MVC owns `/api/*` | Not touched |
| Specificities | Not applicable |
| Flyway migration naming | Honored — name from `date` via `marlo-migration` |
| GPL header | Applies to the new test file |
| Code style / Checkstyle | Delta 0 required |
| English only | Honored |
| DML-only migrations (`marlo-migration` §4.3) | **Deliberate deviation** — the backup table is DDL (Decision Log 2026-12-16) |

## 8. Open Questions

None blocking. Q3 (backfill of the quantification type) is out of scope.

## 9. Decision Log

- 2026-12-16 — Option B (match fix + edit by previous values) — fixes every confirmed path without touching rows that
  exist only in later phases (proposal §11).
- 2026-12-16 — The migration copies deleted rows to a backup table first (DDL) — owner decision D1; the backup table is
  created with `IF NOT EXISTS` before any DML, so a failure leaves at most an empty table (see design §14).
- 2026-12-16 — Cleanup ships in the same change as the code fix — owner decision D1; without the fix the duplicates
  return on the next save.
