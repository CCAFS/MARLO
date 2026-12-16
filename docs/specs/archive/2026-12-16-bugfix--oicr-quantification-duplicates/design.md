# OICR quantifications duplicated in later phases — Design

**Spec ID:** BUG-OICR-QUANT-001
**Status:** Approved — auto-approved (pre-approved mode), 2026-12-16, after judgment-day round 2 (`JUDGMENT: APPROVED`, see `judgment.md`)
**Owner:** Kenji Tanaka
**Last Updated:** 2026-12-16
**Implements requirements:** FN-001..FN-006, MIG-001..MIG-003, NF-001, NF-002
**Touches modules:** marlo-data (manager), marlo-web (action, migration, test)

> **Answer first.** Match replicated rows by value with null-safe equality, replicate an edit by the row's previous
> values, copy the quantification type, and remove the stored duplicates with a backup-first migration. Six files,
> about 70 production lines, one new test class, one migration.

## 1. Architecture Summary

```
ProjectExpectedStudiesAction.save()
  └─ saveQuantifications(study, phase)                       (action)
       ├─ removed row  → manager.deleteProjectExpectedStudyQuantification(id)
       │                    └─ delete forward: rows matching the removed row's values      [match fixed]
       ├─ new row      → manager.saveProjectExpectedStudyQuantification(row)
       │                    └─ save forward: match by the row's values                    [match fixed, type copied]
       └─ existing row → snapshot previous values, apply form values
                         → manager.saveProjectExpectedStudyQuantification(row, previous)    [new overload]
                              └─ save forward: match by the PREVIOUS values, add the new values
```

One private predicate decides "same quantification" for save and delete: same OICR, and `Objects.equals` on
`typeQuantification` (the A/B kind), `number`, `targetUnit` and `comments`. `quantificationType` is copied, not matched
(DD-2). Nothing is excluded because it is 0 or empty. Java `String.equals` is case- and space-sensitive, which the
migration mirrors with `BINARY` (DD-4).

## 2. Module Footprint

### marlo-data
- `data/manager/ProjectExpectedStudyQuantificationManager.java` — add the overload
  `saveProjectExpectedStudyQuantification(row, previousValues)`; the one-argument method stays.
- `data/manager/impl/ProjectExpectedStudyQuantificationManagerImpl.java` — null-safe predicate used by the save and
  delete walks; the save walk takes the values to match separately from the row to copy; copy `quantificationType`.

### marlo-web
- `action/projects/ProjectExpectedStudiesAction.java` — in `saveQuantifications`, existing-row branch: take the
  snapshot before the setters and call the overload.
- `resources/database/migrations/V2_6_0_<YYYYMMDD>_<HHMM>__RemoveDuplicateStudyQuantifications.sql` — new.
- `test/java/.../data/manager/impl/ProjectExpectedStudyQuantificationManagerImplReplicationTest.java` — new.
- `reports/ai-context/persistence-replication-managerimpl.md` — one line: value-matched replication compares boxed
  values with `equals`, never `==`.

### marlo-core / marlo-utils
Not applicable.

## 3. Data Model Changes

### Migration

One file, order of statements:

| # | Statement | Purpose |
|---|---|---|
| 1 | Create the backup table `project_expected_study_quantifications_bkp_a2841` like the source table, only if it does not exist | MIG-002; DDL first so a failure leaves at most an empty table |
| 2 | Copy into the backup every source row `a` for which a row `b` exists with `b.id < a.id` and the same key — `expected_id`, `id_phase`, `number`, `quantification_type_id` compared with `<=>`; `type_quantification`, `target_unit`, `comments` compared as binary strings (`CAST(… AS BINARY) <=> CAST(… AS BINARY)`; the `BINARY expr` shorthand is deprecated since MySQL 8.0.27) — and whose id is not already in the backup | MIG-001/002, idempotent |
| 3 | Multi-table self-join `DELETE a FROM source a JOIN backup k ON k.id = a.id AND <every other column equal, null-safe, text binary> JOIN source b ON b.id < a.id AND <same key as statement 2>` (full-row backup join amended 2026-12-16 after the T04 review) | MIG-001; never deletes a row without an identical copy (MIG-002), even when a re-run follows an in-place edit, never the oldest (smallest id) of a group. A single-table `DELETE … WHERE EXISTS (SELECT … same table)` is rejected by MySQL (error 1093) |

No ids, users or global units are referenced. Statements 2 and 3 affect 0 rows on an empty table and on a second run
(MIG-003). The SQL contains no `$[` (Flyway placeholder prefix, P-16).

The text columns are `latin1_swedish_ci` (case-insensitive, pad-space). Without `BINARY`, "Trained" and "trained"
would be deleted as duplicates while Java keeps them apart. On `aiccradb` (2026-12-16) the binary and the
case-insensitive keys both count 18,201 surplus rows over 100 OICRs (P-8), so `BINARY` changes nothing locally but is
required on other databases.

### Entity changes / Indices, FKs, enums
None on the source table. The backup table has no foreign keys (premise P-11), so it never blocks a later delete of an
OICR or phase.

### Backfill / data migration
The cleanup above. No backfill of `quantification_type_id` (out of scope).

## 4. API / Action Surface
No new action or endpoint. The manager gains one overload (NF-001: existing callers unchanged).

## 5. Frontend Composition
Not applicable.

## 6. Persistence & Phase Replication Plan

### Save flow
- Targets unchanged (FN-006): Planning → `getNext()` onwards; Reporting → `getNext().getNext()` onwards
  (`ProjectExpectedStudyQuantificationManagerImpl.java:206-221`).
- In each target phase: find the rows of the same OICR equal to the **match values** (the previous values for an
  edit, the row's own values otherwise); delete them; add one row with the row's current values and its
  quantification type (FN-002, FN-003, FN-005). Rows matching nothing are untouched (FN-006).
- Edit through the overload: in each target phase the walk deletes the rows equal to the previous values **and** the
  rows equal to the new values, then adds one row, so a later phase that already held the new value ends with one
  (FN-002, FN-003; amended 2026-12-16 after the T02 review).
- The walk removes the rows it deletes from the target phase's in-memory collection and adds the row it creates, so a
  later save in the same request sees the current state whether or not Hibernate refreshed it (DD-7, P-17).

### Delete flow
- Same targets; delete the rows of the same OICR equal to the removed row's values, with the null-safe predicate
  (FN-004).

### Section-specific skip rules
None added.

### Tests
Unit suite with an in-memory DAO built like `ProjectFocusManagerImplReplicationTest` (proxy stubs). Two DAO variants:
one that does not refresh the phase collection and one that does, so the result does not depend on which one the
Hibernate session matches (P-3). Cases in `tasks.md` T01.

## 7. Validation & Save Pipeline
Unchanged. `validate()`, `ProjectExpectedStudiesValidator` and the order of `save()` are not touched (NF-002).

## 8. Permissions & Edit Gates
Unchanged.

## 9. Specificity / Feature-Flag Strategy
Not applicable — a correctness fix applies to every global unit.

## 10. Integration Points
REST `ExpectedStudiesItem` calls the one-argument save and the delete (`:1028`, `:2493`, `:2499`). Its edits are a
save of the new value plus a delete of the old one. With the fix its saves stop duplicating (better match), and the
widened delete matcher now also removes the old value forward when it has empty comments, target unit, number 0 or no
kind — rows the old delete filter skipped. It does not use the edit overload.

## 11. Observability
No new logs. The existing `logger.error("error in quantification save method", e)` in the action stays. Evidence is
the row counts in §13 of `tasks.md`.

## 12. Performance & Scalability
Same number of phase walks as today. The migration self-joins about 23k rows on the indexed `expected_id` (`SHOW INDEX` on `aiccradb`, 2026-12-16: `expected_id`, `id_phase`, `quantification_type_id`, `PRIMARY`); it runs
once.

## 13. Security Considerations
None. No user input reaches SQL in the changed code.

## 14. Backwards Compatibility & Rollout
- Code and migration ship together (D1). Flyway runs the migration at startup, before any save.
- Rollback: code by revert; data by copying the backup rows back (`INSERT … SELECT` from the backup table whose id is
  not in the source). T04 rehearses this round trip on the throwaway copy. The backup table is dropped in a later
  release.
- MySQL DDL auto-commits: if statement 2 or 3 fails, the backup table exists, possibly partly filled; a re-run is safe
  because both DML statements are idempotent.

## 15. Decision Records

| ID | Decision | Why | Rejected |
|---|---|---|---|
| DD-1 | One null-safe predicate (`Objects.equals` on `typeQuantification`, `number`, `targetUnit`, `comments` + same OICR) for save and delete | The root cause is the comparison; one predicate keeps save and delete consistent | Fix only line 149 — leaves the 0 / empty-type exclusions and the delete filter |
| DD-2 | `quantificationType` is **not** part of the match key, but it is copied into the new row | 22,650 stored rows have no type; matching on it would make every stored copy unmatched and duplicate again | Matching on it |
| DD-3 | Edit is replicated by the previous values through a new overload; the one-argument method stays and matches by the row's own values | Covers FN-003 without changing the REST caller (NF-001) | Option C (replace the whole set forward) — deletes later-phase-only rows (FN-006) |
| DD-4 | Migration key includes `quantification_type_id`; text columns compared as binary strings (`CAST(… AS BINARY)`); "older" = smaller `id` | Conservative and never wider than the Java match: rows that differ only by type or by case are both kept; the next save of such a value leaves one row (§16) | Excluding the type — would pick one type arbitrarily; collation compare — merges values Java keeps apart |
| DD-5 | Backup table created with `IF NOT EXISTS`, no FKs, dropped in a later release | Owner decision D1; irreversible delete otherwise | Relying on the database backup |
| DD-7 | The save and delete walks update the target phase's in-memory `projectExpectedStudyQuantifications` set with their own deletes and adds | FN-002 (amended) must not depend on Hibernate refreshing an inverse collection within one request (P-3); the set is `inverse="true"` with no cascade, so changing it issues no SQL (P-17) | Querying the DAO per phase — needs a new DAO query; count-aware multiset matching — more code, P-3 stays High |
| DD-6 | No `@Transactional` added to the save method | Out of scope: today's saves persist (P-10); adding it changes the transaction boundary of the whole action save | Adding it |

**Reversion challenge (Step 2.3):** DD-1 removes the `number != 0` and non-null filters, which is a reversion of
delivered behavior. *What does removing them break?* With them gone, a row with number 0 or no quantification kind is now matched and
replaced instead of skipped-then-duplicated; nothing relied on the skip (it only ever produced duplicates, P-8). The
`c.getNumber() != 0` guard also protected nothing against division or lookup — the value is only compared. No breakage
found.

## 16. Open Risks

| Risk | Mitigation |
|---|---|
| Hibernate's phase collection is stale or refreshed within one request; two identical values in phase P each walk the phase list | DD-7 keeps the set current; unit cases for both DAO variants must agree; T05 live save with two identical values in P (P-3, Low) |
| Rows of one OICR and phase that differ only by quantification type (or by kind/case, kept by the binary key) survive the migration | The next save of that value deletes all matches and adds one row with the saved type (FN-006 consequence); accepted |
| Production holds more or different duplicates than the local copy | Same SQL; counts reported at deploy (tasks Operational Steps) |
| The REST caller edits by save-new + delete-old, not through the overload | With the fixed save and the widened delete its edits replace forward too (§10); `/api/*` routing state is a separate finding (P-13) |

## 17. Budget (tripwire for `/akili-execute`)

| Measure | Expected |
|---|---|
| Tasks | 5 |
| Production LOC | ~100 (amended 2026-12-16 by the owner at the T02 tripwire: 99 actual — impl +70, interface +16, action +13; was ~70) |
| Test LOC | ~450 (amended twice on 2026-12-16 by the owner: 413 after T01, 448 after T03; was ~310) |
| Migration LOC | ~50 (amended 2026-12-16 by the owner after the T04 rework: 48 actual; was ~35) |
| Review rounds | 8 (amended 2026-12-16 by the owner before T05; was 7, T02 and T04 budget 2 each) |

## 18. Premise Ledger

Premises: 17 — verified 15, `UNVERIFIED` 2 (High 0, Low 2: P-13, P-15). P-3 and P-11 settled on 2026-12-16 (T05, T04).
Database rows (`data-env` on `aiccradb`) record the database, the date and the query in *Verified at* instead of a commit.
Blast-radius triggers: `live-path` (the design names the OICR save action), `shared-state` (the manager's save and
delete walks share the match logic and the phase collection), `consumer` (a manager signature changes) — all fired,
rows P-1, P-4, P-5.

| # | Claim | Class | Citation (as run) | Verified at | If false | Settled by |
|---|---|---|---|---|---|---|
| P-1 | Saving an OICR reaches the forward replication: `save()` `:2340` → `saveQuantifications` `:2371` → action call sites `:4145` / `:4171` → `saveProjectExpectedStudyQuantification` `:199` → walk `:208` (Planning) / `:217` (Reporting) → recursion `:193-194` | live-path | `grep -n 'saveQuantifications(\|saveProjectExpectedStudyQuantification' ProjectExpectedStudiesAction.java` → `:2371`, `:4145`, `:4171`; manager lines read; reproduction +756 rows | b5c2bf87dc | Fix on the wrong path; whole design (High) | — |
| P-2 | The lookup compares `Long number` with `==` | location | `ProjectExpectedStudyQuantificationManagerImpl.java:149`; `ProjectExpectedStudyQuantification.java:24` `private Long number;` | b5c2bf87dc | Root cause wrong; DD-1 (High) | — |
| P-3 | Within one request the phase's quantification collection is not refreshed by DAO saves/deletes | data-env | DAO `save`/`delete` (`ProjectExpectedStudyQuantificationMySQLDAO.java:39-46, 86-95`) never touch `Phase.projectExpectedStudyQuantifications`; Hibernate refresh itself not observed; settled as *outcome independent of refresh*: T01 stale and refreshing DAO cases agree, and live, two identical new values in phase 429 of OICR 3577 gave exactly one row in each of phases 430–443 (8 / 7 each) | `aiccradb_a2841_live`, 2026-12-16 (T05) | With DD-7 the result no longer depends on it; only §16 wording (Low) | — |
| P-4 | The delete walk filters with `equals` but requires non-null comments, unit and type | shared-state | `ProjectExpectedStudyQuantificationManagerImpl.java:86-97` | b5c2bf87dc | FN-004 scope (Low) | — |
| P-5 | Callers of the manager save/delete: action `:4115`, `:4145`, `:4171`; REST `ExpectedStudiesItem.java:1028`, `:2493`, `:2499` | consumer | `grep -rn 'saveProjectExpectedStudyQuantification\|deleteProjectExpectedStudyQuantification(' --include='*.java' marlo-web/src/main marlo-data/src/main` (excluding the manager, DAO) → 6 hits; test files: `grep -rln ProjectExpectedStudyQuantification marlo-web/src/test` → `ExpectedStudiesItemValidationTest.java` only | b5c2bf87dc | NF-001; a caller breaks (High) | — |
| P-6 | No table has a foreign key to `project_expected_study_quantifications` | data-env | `SELECT … FROM information_schema.key_column_usage WHERE referenced_table_name='project_expected_study_quantifications'` → 0 rows | `aiccradb`, local MySQL, 2026-12-16 | Migration must delete children first (High) | — |
| P-7 | The table has no `is_active` column; a delete is physical | data-env | `SHOW CREATE TABLE project_expected_study_quantifications`; entity `isActive()` returns `true` (`ProjectExpectedStudyQuantification.java:115`, at b5c2bf87dc) | `aiccradb`, local MySQL, 2026-12-16 | Soft-delete instead (Low) | — |
| P-8 | Local data: 22,748 rows; 2,371 duplicate groups and 18,201 surplus rows over 100 OICRs under the migration key (binary); the case-insensitive key gives the same 18,201; text columns and table are `latin1_swedish_ci` | data-env | `SELECT COUNT(*) surplus, COUNT(DISTINCT a.expected_id) oicrs FROM project_expected_study_quantifications a WHERE EXISTS (SELECT 1 FROM project_expected_study_quantifications b WHERE b.id < a.id AND b.expected_id <=> a.expected_id AND b.id_phase <=> a.id_phase AND BINARY b.type_quantification <=> BINARY a.type_quantification AND b.number <=> a.number AND BINARY b.target_unit <=> BINARY a.target_unit AND BINARY b.comments <=> BINARY a.comments AND b.quantification_type_id <=> a.quantification_type_id)` → 18201, 100; same without `BINARY` → 18201; `SELECT COUNT(*) FROM (… GROUP BY expected_id, id_phase, BINARY type_quantification, number, BINARY target_unit, BINARY comments, quantification_type_id HAVING COUNT(*)>1) g` → 2371; `information_schema.columns.collation_name` → `latin1_swedish_ci` | `aiccradb`, local MySQL, 2026-12-16 | Migration expectations and the MIG acceptance counts (Low) | — |
| P-9 | No branch already fixes it | existence | `git log --all --grep='A2-2841'`; loop over `git branch -r` for the `==` line → present on all | b5c2bf87dc | Spec unnecessary (High) | — |
| P-10 | Quantification saves persist today although `saveProjectExpectedStudyQuantification` has no `@Transactional` | other | `grep -n '@Transactional' …QuantificationManagerImpl.java` → `:52`, `:81` only; live reproduction persisted +756 rows | b5c2bf87dc | DD-6 (Low) | — |
| P-11 | `CREATE TABLE … LIKE` copies columns and indexes but no foreign keys | data-env | MySQL 8.0.43: `SHOW CREATE TABLE project_expected_study_quantifications_bkp_a2841` → `PRIMARY KEY` + 3 plain `KEY`s, no `FOREIGN KEY`; `information_schema.table_constraints` FOREIGN KEY count on it → 0; restore round trip byte-exact (full-row MD5 = `aiccradb`) | throwaway copies `aiccradb_a2841_*`, 2026-12-16 (T04) | Backup table would block deletes (High) | T04: `SHOW CREATE TABLE` of the backup table on the throwaway copy, plus a restore round trip (copy the backup rows back, compare counts) |
| P-12 | In the edit branch the action reads the stored row before overwriting its fields | location | `ProjectExpectedStudiesAction.java:4150-4168`: `getProjectExpectedStudyQuantificationById` then setters | b5c2bf87dc | DD-3 snapshot point (High) | — |
| P-13 | `/api/*` REST is not routed in this build, so the REST caller is not reachable | other | `UNVERIFIED — confirm at source before relying on it` — user-stated memory ("/api/* not routed since 821fa5cd0e") | — | Only §16 wording (Low) | Owner (Kenji) |
| P-14 | The deletes and saves the manager queues are flushed in the same request: after `saveQuantifications` (`:2371`) the action calls `ProjectExpectedStudyManagerImpl.save` (`:2617`), which is `@Transactional` | other | `ProjectExpectedStudiesAction.java:2371`, `:2617`; `ProjectExpectedStudyManagerImpl.java:409-410` (`@Transactional` on `save(…, section, relationsName, phase)`); reproduction control (OICR 3600 count unchanged) | b5c2bf87dc | DD-6; edit and delete cases would not persist (High) | — |
| P-15 | On a database with a Flyway history Flyway runs `repair()` before `migrate()` at startup (a first run baselines at 2.0 and migrates without repair), and the application DB user can `CREATE TABLE` | other | `MarloFlywayConfiguration.java:87-97`: `repair()` at `:94` only in the `else` branch (current version exists); CREATE privilege `UNVERIFIED — confirm at source before relying on it` on shared environments | — | Statement 1 fails on deploy; a half-applied run is re-run after repair (Low) | T04 run on the throwaway copy with the app user; owner confirms for test/prod at deploy |
| P-16 | Flyway placeholders use the prefix `$[`, so the migration SQL must not contain it | other | `MarloFlywayConfiguration.java:81` `flyway.setPlaceholderPrefix("$[")` | b5c2bf87dc | Migration fails to parse (Low) | — |
| P-17 | `Phase.projectExpectedStudyQuantifications` is an inverse set with no cascade, so adding to or removing from it in memory issues no SQL | location | `marlo-data/src/main/resources/xmls/Phases.hbm.xml:543-545` `inverse="true" lazy="true" fetch="select"`, no `cascade` attribute | e1e0b8ae41 | DD-7 would write or delete rows (High) | — |
