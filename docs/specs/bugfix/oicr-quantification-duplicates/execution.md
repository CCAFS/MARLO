# OICR quantifications duplicated in later phases — Execution Log

| Field | Value |
|---|---|
| Spec ID | BUG-OICR-QUANT-001 |
| Spec path | `bugfix/oicr-quantification-duplicates` |
| Branch | `A2-2840-Fix-read-only-OICR-Alliance-tab` (worktree `MARLO-A2-2840`) |
| Base | `b5c2bf87dc` (spec committed in `e1e0b8ae41`) |
| Approval Mode | pre-approved (Kenji Tanaka, 2026-12-16) |
| Leader | opus (session) · Implementer `akili-implementer` (sonnet) · Reviewer `akili-reviewer` (opus) |

## Task Execution History

### BUG-OICR-QUANT-001-T01 — Regression test suite — status: PASS

- Date: 2026-12-16
- Leader narrowing in the brief: FN-003 written against the existing one-argument save (T03 switches it to the
  overload); FN-003 clear case (`quantificationType` id `-1`) skipped, owned by T03.
- Skills assigned: `tdd`, `marlo-verify`. Effort: medium.
- **Attempt 1** — files changed: `marlo-web/src/test/java/org/cgiar/ccafs/marlo/data/manager/impl/ProjectExpectedStudyQuantificationManagerImplReplicationTest.java` (new).
  - Implementer verification: clean compile exit 0 (marlo-data 2429, marlo-web 1073, 181 test files); suite 36 runs,
    27 failures, 0 errors on the base; Checkstyle 8.18 0 violations; hygiene `ok`.
  - Red on the base (assertion-level), stale / refreshing: FN-001 569 red/red (`phase 2 rows expected:<1> but was:<3>`
    / `expected:<1> but was:<2>`); 44 red/green (in the `Long` cache); 0, null number, null kind, null comments, null
    unit red/red; FN-003 four edits red/red (`expected:<1> but was:<2>`); FN-004 red/red (`expected:<0> but was:<1>`);
    FN-005 red/red (`expected same:<Activity [id=7, ...]> was not:<null>`); type-only collapse red/red. Green on both:
    FN-002 single value, FN-002 two identical values, FN-006 both cases.
  - Implementer note (fixture lesson): one shared `Long` instance made `==` match; every row now gets its own
    `Long.valueOf` instance, as rows loaded from the database do.
  - Not Done / Assumptions (verbatim summary): "on a refreshing DAO, a fix that deletes everything matching the saved
    value and adds one row would turn the two-identical-rows case red … The spec asks for two ("once per occurrence"),
    so I kept the assertion as written. Design P-3 or the T02 fix has to handle this."
  - Evidence re-run: not run yet — held until the spec tension is decided (the assertion under question may change).
  - Reviewer: not spawned yet.
- spawns: implementer `not reported by host` (17 tool calls, ~126k tokens), ended partial.
- **Re-issued brief after the FN-002 amendment and DD-7** (owner-approved; no attempt consumed): case renamed
  `twoIdenticalNewValuesInPlanningGiveOneRowPerLaterPhase`, assertion 2 → 1 row.
  - Implementer verification: clean compile (2429 / 1073 / 181); 36 runs, 29 failures, 0 errors; Checkstyle 0. The
    amended case is red on both variants (`phase 2 rows expected:<1> but was:<2>`).
  - **Evidence re-run (Leader-inline, non-author): VERIFIED** — wiped classes, `mvn -o -pl marlo-web -am test
    -Dtest=ProjectExpectedStudyQuantificationManagerImplReplicationTest` → exit 1, `Tests run: 36, Failures: 29,
    Errors: 0`; compiled 2429 / 1073 / 181.
  - Reviewer (`akili-reviewer`, opus, full): **STATUS: PASS** — every case tests its clause; the stale variant is the
    real check for amended FN-002 / DD-7; green-on-base cases are legitimate preservation cases; no assertion a correct
    DD-1/DD-2/DD-7 fix would fail spuriously.
  - ADVISORY (recorded, not tasks): FN-003 cases stay red until T03 moves them to the overload (T03 must also prove
    its same-reference disqualifier); "every FN case red" read per FN requirement — preservation cases green on base:
    FN-002 single value, both FN-006 cases, 44 on the refreshing DAO; the delete walk's `==` is not pinned
    independently (FN-004 uses 0); FN-001 checks counts, not the surviving value; the refreshing DAO throws
    `ConcurrentModificationException` if T02 deletes while iterating the live set — collect matches first.
- spawns: implementer `not reported by host` (8 tool calls, ~85k tokens), ended complete; reviewer `not reported by
  host` (12 tool calls, ~73k tokens), ended complete.
- Requirements covered: FN-001..FN-006 (regression evidence); FN-003 clear case deferred to T03.
- Final verification: 36 / 29 red / 0 errors on the base, VERIFIED.
- **Running totals vs budget:** tasks 1 of 5; test LOC **413 vs ~310 budgeted (+33 %)**; production LOC 0 of ~70;
  review rounds 1 of 7. **Budget tripwire fired on test LOC** — escalated to the owner before T02 (not auto-approved).

## Pivot Record: BUG-OICR-QUANT-001-T01 (proposed, awaiting the owner)

**Tension.** FN-002 says each later phase holds the saved value "once per occurrence in phase P". Design §6 says the
save walk deletes every match in the target phase and adds one row. The two hold together only if the phase
collection is stale within the request (P-3, UNVERIFIED High): with a refreshing collection, the second of two
identical rows in P deletes the first one's copy, so later phases end with one row, not two. MIG-001 already treats
two identical rows of one OICR and phase as duplicates and keeps one.

**Owner decision 2026-12-16:** amendment approved ("sí, aprueba la enmienda de FN-002").

**Proposed amendment (one line).** FN-002: after a save, each later phase holds each distinct saved value **once**;
identical rows in phase P are one value (consistent with MIG-001). T01 case 2 then asserts one row for two identical
1500 rows in P, on both DAO variants; P-3 drops to Low (the result no longer depends on the session).

**Alternative.** Keep FN-002 and change design §6 to replicate the whole multiset (count-aware matching), with more
code in T02 and P-3 still High.

**Applied 2026-12-16.** Closure sweep (`grep -n 'occurrence\|two identical\|P-3\|High 2'` over the spec folder)
found and updated: requirements FN-002, its acceptance (new AND IT MUST), gate table, residual risk; design §6, §16,
P-3, count line; tasks T01 case 2, T05 scope and step 2, coverage row. Proposal O2 already read "once each".

**Correction found during the sweep.** The proposal above said the amended rule makes the result independent of the
session. That is true only if the walk keeps the in-memory set current: with a stale set, two identical rows in P
still yield two copies (the second save does not see the first's new row). Added DD-7 (the walks update the inverse
set in memory) and premise P-17 (`Phases.hbm.xml:543-545`, inverse, no cascade, so no SQL). Owner confirmed DD-7 on
2026-12-16 ("sí, confirmo DD-7, retoma T01"). T01 resumes with a re-issued brief (case 2 expects one row).
- **Tripwire decision 2026-12-16:** owner accepted the overrun ("sí, acepta el exceso y sigue con T02"); design §17
  test budget amended to ~430. T02 starts.

### BUG-OICR-QUANT-001-T02 — Manager: null-safe predicate, match values, type copy — status: PASS

- Date: 2026-12-16. Skills: `marlo-verify`. Effort: xhigh (phase replication). Review mode: parallel lens reviewers (2).
- **Attempt 1** — files changed: `ProjectExpectedStudyQuantificationManager.java` (overload, CRLF kept),
  `ProjectExpectedStudyQuantificationManagerImpl.java` (predicate `isSameQuantification`, match values, type copy, DD-7).
  - Implementer verification: clean compile 2429 / 1073 / 181; replication suite 36 runs, 8 failures (the four FN-003
    edit cases × 2 variants, red by design until T03); `ExpectedStudiesItemValidationTest` 6/6; Checkstyle delta 0
    (2 line-length violations before and after, lines 92 and 144, both pre-existing lines); hygiene ok.
  - Falsifiers executed on the post-change code, each red: (1) number `==` → 20/36 red, e.g.
    `savingTwiceAnUnchangedRowWithNumber569AddsNoRow[stale DAO]: phase 2 rows expected:<1> but was:<2>`; (2) type copy
    removed → FN-005 red on both (`expected same:<Activity [id=7, ...]> was not:<null>`); (3) `c.getComments() != null`
    restored in the delete walk → FN-004 red on both (`expected:<0> but was:<1>`); (4) DD-7 add removed → 16/36 red,
    incl. `twoIdenticalNewValuesInPlanningGiveOneRowPerLaterPhase[stale DAO]: expected:<1> but was:<2>`.
  - **Evidence re-run (Leader-inline): VERIFIED** — wiped classes; `mvn -o -pl marlo-web -am test
    -Dtest=ProjectExpectedStudyQuantificationManagerImplReplicationTest,ExpectedStudiesItemValidationTest` → compiled
    2429 / 1073 / 181; replication 36 run / 8 failures (all `editing…` cases, both variants); validation 6/6.
  - Reviewer A (reliability + risk, opus): **PASS**. Reviewer B (readability + resilience, opus): **PASS**.
  - ADVISORY (recorded, not tasks): `previousValues` must be a separate copy taken before the setters (same managed
    object → overload silently behaves as one-arg; T03 owns the snapshot, T05 checks it live); interface Javadoc should
    state that; predicate Javadoc says "copied by the walks" — only the save walk copies; double blank line before
    the closing brace; the save walk still swallows a failed delete without logging (pre-existing); an edit A→B where
    B already exists only in a later phase leaves two B rows there (design §6 as written — raised to the owner as a
    spec tension); deleting one of two identical rows in P removes the single forward copy until the next save
    (consistent with amended FN-002).
  - Implementer assumptions: `previousValues` typed `ProjectExpectedStudyQuantification`; public
    `saveExpectedStudyQuantificationPhase` gained a 4th parameter (only internal caller).
- spawns: implementer `not reported by host` (15 tool calls, ~116k tokens), ended complete; reviewer A (14 calls,
  ~85k), reviewer B (8 calls, ~60k), both ended complete.
- Requirements covered: FN-001, FN-002, FN-004, FN-005, FN-006, NF-001.
- **Running totals vs budget:** tasks 2 of 5; production LOC (`git diff --numstat marlo-data/`): interface +14/−0,
  impl +68/−59 → **82 lines added (net +23) vs ~55 budgeted for these two files (manager ~50, interface ~5)**; test
  LOC 413 of ~430; review rounds 3 of 7 (T01 1, T02 2 parallel). **Budget tripwire fired on production LOC added**
  (the rewrite of the save walk replaces ~59 lines) — escalated to the owner before T03 (not auto-approved).
- **Owner decision 2026-12-16** ("sí, acepta el exceso y aplica la enmienda"): production-LOC overrun accepted; spec
  tension resolved by amendment — design §6 (edit through the overload matches previous **and** new values),
  requirements FN-003 acceptance (new AND IT MUST: one 600 row where 600 already existed), tasks T02 scope. Closure
  sweep: `grep -n 'match values\|previous values' design.md requirements.md tasks.md` — §1 diagram and DD-3 describe
  the previous-value match and stay true (the new-value match is additive). T02 reopened for an amendment re-issue
  (no attempt consumed).
- **Amendment re-issue (no attempt consumed)** — files: impl (+70/−59 vs HEAD total), interface (+16/−0, CRLF),
  test (+1 case `editingToAValueALaterPhaseAlreadyHoldsLeavesOneRow`, 438 lines).
  - Red before: new case on both variants `phase 2 rows expected:<1> but was:<2>`.
  - Implementer verification: compile 2429 / 1073 / 181; replication 38 runs / 8 failures (the four one-arg FN-003
    cases × 2); validation 6/6; falsifier A (new-values match removed) → new case red both; falsifier B (number `==`)
    → 22/38 red; Checkstyle delta 0; hygiene ok.
  - **Evidence re-run (Leader-inline): VERIFIED** — 38 / 8 failures (all `editing…` one-arg cases), validation 6/6,
    compiled 2429 / 1073 / 181.
  - Reviewer (opus, lens checklist): **PASS** — the union never deletes a row matching neither value (FN-006 holds);
    one-arg path unchanged; snapshot in the test is a genuinely separate object.
  - ADVISORY: interface Javadoc first sentence still says "previous values … instead of the row's own values" (both
    sets are replaced now); failed delete still unlogged (pre-existing); later-phase rows equal to old or new value are
    replaced by design (DD-3); T03 must pass a snapshot built before the setters.
- spawns (amendment): implementer (13 calls, ~108k tokens) complete; reviewer (9 calls, ~61k) complete.
- **Running totals vs budget:** tasks 2 of 5; production lines added 86 (impl 70 + interface 16) vs ~55 for these
  files — overrun accepted by the owner; test LOC 438 vs ~430 (+8, the test case the owner approved with the
  amendment); review rounds 4 of 7.
- Status: **PASS** (T02 closed 2026-12-16). Continue gate: auto-approved (pre-approved mode); owner asked to continue
  to T03.

### BUG-OICR-QUANT-001-T03 — Action: replicate an edit by its previous values — status: PASS

- Date: 2026-12-16. Skills: `marlo-verify`, `error-handling-patterns`. Effort: medium. Review: checklist (1 reviewer).
- Decision: T03's Falsifier field corrected before the spawn — the action's snapshot order is not reachable from the
  unit suite (it does not run the action); checked by reading and live in T05 step 3 (`tasks.md` amended).
- **Attempt 1** — files changed: `ProjectExpectedStudiesAction.java` (+13/−1, LF; snapshot at :4156-4164 inside
  `if (studyQuantificationSave != null)`, first setter :4168, overload call :4183; `getId() != -1` branch untouched);
  interface Javadoc first sentence (CRLF kept); test: four FN-003 cases switched to `snapshotOf(row)` + overload
  (448 lines).
  - Implementer verification: compile 2429 / 1073 / 181; replication 38 / 0; validation 6 / 0; falsifier (mutated
    row itself as `previousValues` in `editingTheNumber…`) → red both `phase 2 rows expected:<1> but was:<2>`,
    restored byte-identical; hygiene ok.
  - **Evidence re-run (Leader-inline): VERIFIED** — wiped classes; mvn exit 0; replication 38 / 0, validation 6 / 0;
    `checkstyle.sh --baseline` on action, interface, impl, test → HEAD 15, working tree 15, delta 0.
  - Reviewer (opus, checklist): **PASS** — order confirmed by reading (lookup :4150-4152 → snapshot :4156-4164 →
    setters :4168 → call :4183); snapshot holds exactly the matched fields; no new NPE path; clear case byte-identical;
    `snapshotOf` runs before the setter in all five `editing*` cases.
- spawns: implementer (13 calls, ~98k tokens) complete; reviewer (13 calls, ~58k) complete.
- Requirements covered: FN-003 (incl. clear case and amended clause), NF-001, NF-002.
- **Running totals vs budget:** tasks 3 of 5; production lines added: impl 70, interface 16, action 13 = 99 (net +39)
  vs ~70 — over, impl/interface overrun already accepted; action within its ~15; test LOC **448 vs ~430 (+18)**;
  review rounds 5 of 7. **Budget tripwire fired on test LOC** — escalated to the owner (not auto-approved).
- **Tripwire decision 2026-12-16:** owner accepted the test-LOC overrun (448) and approved the T01-T03 commit
  ("sí, acepta el exceso y haz el commit").

## Pre-flight baseline (blocks T04) — 2026-12-16

Captured by the Leader, read-only, on local `aiccradb` (queries in the P-8 shape, binary key incl. `quantification_type_id`):

| Reading | Value |
|---|---|
| Total rows | 22,748 |
| Surplus rows (older identical row exists) / OICRs | 18,201 / 100 |
| Duplicate groups | 2,371 |
| (OICR, phase) pairs / distinct values | 2,052 / 4,547 |
| Fingerprint `MD5(GROUP_CONCAT(expected_id:id_phase:n ORDER BY expected_id,id_phase))` over the binary distinct-value counts | `9eb2c4b4736e6fe5abde2189a2b77770` |

Matches the spec expectations (22,748 / 18,201 / 2,371 / 100); 22,748 − 18,201 = 4,547.

### BUG-OICR-QUANT-001-T04 — Backup-first cleanup migration — Implementer report (awaiting Reviewer)

- Date: 2026-12-16. Skills: `marlo-migration`. Effort: high. Review: full.
- File created: `marlo-web/src/main/resources/database/migrations/V2_6_0_20261216_1312__RemoveDuplicateStudyQuantifications.sql`
  (name from `new-migration.sh`, real clock; `V2_6_0` is the prefix of the newest existing migration).
- Statements (design §3, in order): `CREATE TABLE IF NOT EXISTS …_bkp_a2841 LIKE …`; `INSERT … SELECT a.*` of every row
  with an older identical row (key: `expected_id`, `id_phase`, `number`, `quantification_type_id` with `<=>`;
  `type_quantification`, `target_unit`, `comments` with `BINARY … <=> BINARY …`) and not already backed up; multi-table
  `DELETE a FROM source a JOIN backup k ON k.id = a.id JOIN source b ON b.id < a.id AND <same key>`. No `$[`, no ids,
  no global units, no line over 120 characters. `SELECT a.*` is safe: `LIKE` preserves column order, and the source
  table has no generated columns (`SHOW CREATE TABLE`: 8 plain columns).
- Environment: throwaway databases `aiccradb_a2841_*` built from `aiccradb` after the baseline (the table plus its three
  parent tables `phases`, `project_expected_studies`, `quantification_types`, loaded with `FOREIGN_KEY_CHECKS=0` only for
  the load; foreign keys enforced afterwards). Copy baseline equals the Leader baseline: 22,748 / 18,201 / 100 / 2,371 /
  2,052 / 4,547 / `9eb2c4b4736e6fe5abde2189a2b77770`.

| # | Check | Result |
|---|---|---|
| 0 | P-11: `SHOW CREATE TABLE` of the backup table after the migration ran as the application DB user | no `FOREIGN KEY`; only `PRIMARY KEY` and the three plain `KEY` lines; `information_schema.table_constraints` FOREIGN KEY count for the backup table = 0. P-11 confirmed |
| 0 | P-15: CREATE as the application DB user | succeeded, but `CURRENT_USER()` is `root@localhost` (the local `mysql.user`), so this proves nothing about a restricted user on shared environments; stays an owner check at deploy |
| 1 | Run 1 on `_m` | backup 18,201; surplus 0 (OICRs 0); dup groups 0; total 4,547; pairs 2,052 / distinct 4,547; fingerprint `9eb2c4b4736e6fe5abde2189a2b77770` (binary key) |
| 2 | Run 2 on `_m`, same file | `ROW_COUNT()` 0 after each of the three statements; source 4,547 → 4,547, backup 18,201 → 18,201; fingerprint unchanged |
| 3 | Empty-table copy `_e` | succeeds; `ROW_COUNT()` 0 / 0 / 0; source 0, backup 0 |
| 4 | Restore on `_m` (`INSERT … SELECT * FROM backup WHERE id NOT IN (source)`, foreign keys enforced) | 18,201 rows restored; total 22,748; surplus 18,201 / 100; dup groups 2,371; distinct 4,547; fingerprint `9eb2c4b4736e6fe5abde2189a2b77770` |
| 5 | Case rows ("Trained" / "trained", same OICR, phase, number 987654.32, unit, comments) added to a fresh copy `_c` (total 22,750) | after the migration both survive (`Trained,trained`), total 4,549 = 4,547 + 2. Meaningful: `COUNT(DISTINCT type_quantification)` under the default collation = 1, `COUNT(DISTINCT BINARY …)` = 2 |
| F1 | Mutated copy: every `BINARY` removed from the key (INSERT and DELETE), fresh copy `_f1` | RED: case rows 2 → 1 (only `Trained` left), binary distinct 2 → 1, total 4,548 (check 5 fails) |
| F2 | Mutated copy: `b.id < a.id` → `b.id <> a.id` in INSERT and DELETE, fresh copy `_f2` | RED: backup 20,572; total 2,178; distinct values 2,178 (expected 4,547); pairs 1,232 (expected 2,052); fingerprint `7b2d4e5d83edea0ee0a51f5e3c46eb9a` (expected `9eb2…`). Every group of 2 or more rows was deleted whole; only singleton rows survived. (Copy included the 2 case rows, so 22,750 start rows) |

- Deviations/notes: the "app user" locally is `root` (see P-15 above). An attempt to also show a parent `DELETE` is not
  blocked by the backup table hit the unrelated `phases.next_phase` self-FK (error 1451), so it was dropped as a proof;
  P-11 rests on the `SHOW CREATE TABLE` and the `information_schema` count. The mutated SQL lived only in `/tmp`.
- Throwaway databases created and dropped (name checked against `aiccradb_a2841_` first): `_m`, `_e`, `_c`, `_f1`,
  `_f2`, `_p`. `SHOW DATABASES LIKE 'aiccradb_a2841%'` → empty. No other schema touched; no Maven run; nothing committed.
- **Leader evidence re-run (non-author, 2026-12-16):** fresh copy `aiccradb_a2841_leader` of the 4 tables dumped from
  `aiccradb` by the Leader (FKs on during runs). Before = baseline (fingerprint `9eb2c4b4…`). Run 1: 4,547 rows, surplus 0,
  groups 0, 2,052 pairs / 4,547 distinct, fingerprint unchanged, backup 18,201, FOREIGN KEY constraints on the backup
  table 0. Run 2: src 4,547, bkp 18,201. Kept rows whose id is not the MIN(id) of their group in `aiccradb`: 0.
  Restore round trip: 22,748 rows; MD5 over every column (HEX, ordered by id) = `f477a5d26d5c6204aaecb570e0b50fbd` on
  the restored copy and on `aiccradb` — byte-exact. Copy dropped (name checked); no `aiccradb_a2841_*` left.
- **Reviewer (full, opus):** PASS. Advisories, not gating: (1) the DELETE joins the backup by `id` only — a re-run after
  an in-place edit between attempts could delete a row whose backup holds older values; (2) `BINARY expr` is deprecated
  since MySQL 8.0.27 (warning 1287 only; local server 8.0.43 raises it, the statement runs); (3) triggers not covered by
  P-6 — Leader checked: 0 triggers on the table in `aiccradb`.
- **Running totals vs budget:** tasks 4 of 5; migration 35 lines; review rounds 6 of 7.

### BUG-OICR-QUANT-001-T04 rework (Reviewer advisories 1–2) — Implementer report (awaiting Reviewer)

- Date: 2026-12-16. Effort: xhigh (one above the first attempt). Same file name; the SQL was changed in place.
- Advisory 1: the DELETE joins the backup row on the full row — `k.id = a.id` plus the other seven columns of the table
  (`expected_id`, `id_phase`, `type_quantification`, `number`, `target_unit`, `comments`, `quantification_type_id`; 8
  columns in `SHOW CREATE TABLE`), `<=>`, text columns as `CAST(x AS BINARY)`. A row is deleted only when its backup
  copy is identical.
- Advisory 2: every `BINARY x` became `CAST(x AS BINARY)`, same semantics. Header comment updated (case and trailing
  spaces both count; DELETE needs an identical backup copy). No `$[`, no line over 120 characters.
- Environment: fresh dump of `aiccradb` (table plus `phases`, `project_expected_studies`, `quantification_types`), loaded
  with `FOREIGN_KEY_CHECKS=0` for the load only; copy baseline equals the Leader baseline.

| # | Check | Result |
|---|---|---|
| 1 | Run 1 (`ROW_COUNT()` per statement) | 0 / 18,201 copied / 18,201 deleted; backup 18,201; total 4,547; surplus 0; groups 0; 2,052 pairs / 4,547 distinct; fingerprint `9eb2c4b4736e6fe5abde2189a2b77770` |
| 2 | Run 2 | 0 / 0 / 0; source 4,547, backup 18,201 |
| 3 | Empty table | succeeds, 0 / 0 / 0; source 0, backup 0 |
| 4 | Restore round trip | 18,201 restored; 22,748 rows; surplus 18,201 / 100; groups 2,371; distinct 4,547; fingerprint equal to baseline |
| 5 | Case rows "Trained" / "trained" | both survive, total 4,549 = 4,547 + 2 |
| W | `SHOW WARNINGS` after each statement | run 1: none; run 2: only Note 1050 (table already exists, from `IF NOT EXISTS`). No 1287. Control: the old syntax `BINARY comments <=> BINARY 'x'` on the same server returns `Warning 1287 'BINARY expr' is deprecated…`, so the check can see it |
| F1 | casts removed from the a-vs-b key (6 lines, INSERT and DELETE) | RED: case rows 2 → 1 (only `Trained`), total 4,548 |
| F2 | `b.id <> a.id` (INSERT and DELETE) | RED: backup 20,572; total 2,178; distinct 2,178 (expected 4,547); pairs 1,232; fingerprint `7b2d4e5d83edea0ee0a51f5e3c46eb9a` |
| F3 | run statements 1+2, then set `comments` of backup row id 84 to a stale value, then DELETE | new full-row DELETE: that row survives, source 4,548, backup 18,201. Mutated id-only DELETE: row deleted, source 4,547. RED for the old form |

- First F1 attempt with a sed expression failed to parse and ran an empty file (case rows stayed 2, total 22,750); it was
  discarded and redone with perl, which is the reading above.
- Throwaway databases created and dropped, names checked against `aiccradb_a2841_`: `_m`, `_e`, `_r`, `_c`, `_f1`, `_f2`,
  `_gnew`, `_gold`. `SHOW DATABASES LIKE 'aiccradb_a2841%'` → empty. No Maven, no commit, `tasks.md` untouched.
- **Leader evidence re-run of the rework (non-author, 2026-12-16):** fresh dump of the 4 tables from `aiccradb` into
  `aiccradb_a2841_leader2`. Run 1 with `--show-warnings`: no warnings; 4,547 rows, surplus 0, groups 0, 2,052 pairs /
  4,547 distinct, fingerprint `9eb2c4b4…` = baseline, backup 18,201; kept rows not the MIN(id) of their original group:
  0. Run 2: src 4,547, bkp 18,201. Restore round trip: 22,748 rows, full-row MD5 `f477a5d26d5c6204aaecb570e0b50fbd`
  = `aiccradb`. Copy dropped (name checked).
- **Safety sweep (Leader, `marlo-migration` §4, read-only):** 0 foreign keys reference the table in any of 18 local
  schemas (incl. a production copy); 0 triggers, views or routines reference it; the table has the same 8 columns and
  `latin1_swedish_ci` in all 18; it is created by a 2019 migration, so it exists on any database the migration reaches.
- **Reviewer round 2 (full, opus):** PASS — rework is exactly advisories 1–2; no remaining way to delete a row without an
  identical backup, the oldest of a group, or a distinct value; re-run after a failed attempt converges. Spec synced:
  design §3 rows 2–3 and DD-4, tasks §T04 scope and falsifier now describe `CAST(… AS BINARY)` and the full-row join.
- **Running totals vs budget:** tasks 4 of 5; review rounds 7 of 7 (budget reached; T05 needs one more — will flag).
- **Tripwire decision 2026-12-16:** migration 48 lines vs ~35 and review rounds 7 of 7 with T05 pending; owner accepted
  both and approved T05 ("sí, acepta el exceso y sigue con T05"). Budget amended: migration ~50, review rounds 8.

## BUG-OICR-QUANT-001-T05 — Live verification (Leader, 2026-12-16)

- **Setup:** full copy of `aiccradb` into `aiccradb_a2841_live` (623 tables, 19 functions + 12 procedures, functions
  replayed with `READS SQL DATA`); worktree properties pointed at it with their own autosave folder; port 8080 was taken
  by another worktree, so cargo ran on 8081 (pom ports edited under `skip-worktree`, reverted afterwards); clean
  package build (marlo-data 2429, marlo-web 1073, tests 181 files). Phase 429 set editable on the copy only.
- **Flyway at startup (deploy path):** 9 pending migrations applied, ours included: `Migrating … to version
  2.6.0.20261216.1312 - RemoveDuplicateStudyQuantifications`, `schema_version.success = 1`, `execution_time = 10939` ms.
  After it: 4,547 rows, surplus 0, groups 0, 2,052 pairs / 4,547 distinct, fingerprint `9eb2c4b4…` = baseline, backup
  18,201. OICR 3577 shows 6 rows per phase: six genuinely distinct values (two `569 trained` rows differ in comments by
  one byte, 64 vs 63 characters — kept apart on purpose, as Java does).
- **Browser (Playwright, isolated context; Save clicked after page init):** OICR 3577, phase 429 (Planning 2026).

| Step | Action | Rows per phase 429 / 430–443 | Result |
|---|---|---|---|
| — | Before | 6 / 6 each (control OICR 3600: 2 / 2 each) | — |
| 1 | Save unchanged, twice (2 `auditlog` entries) | 6 / 6 each | PASS (FN-001) |
| 2 | Add two identical rows (1500, `people a2841`, `live check A2-2841`), save | 8 / 7 each — exactly one `1500` row in each of 430–443 | PASS (FN-002 amended; P-3 confirmed live) |
| 3 | Edit row 16768 569→600, save | 8 / 7 each; every later phase holds `600` and the other (distinct) `569`; the edited 569 is gone | PASS (FN-003; P-14 flush confirmed) |
| 4 | Add `0`, `zero a2841`, empty comments → replicated once to each of 430–443; then remove it in 429 and save | 9 / 8 → 8 / 7 each; 0 `zero a2841` rows left; surplus in 430–443 = 0 | PASS (FN-004) |
| — | OICR 3600 (control) throughout | 2 / 2 each | unchanged |

  A row with number 0 and every text field empty is dropped by the action before saving (`isBlankQuantification`,
  `ProjectExpectedStudiesAction.java:5075`), as on `staging`; step 4 therefore used a non-blank zero row.
- **Falsifier (red, re-observed because the copy differs from the proposal's):** a build of `b5c2bf87dc` in a temporary
  detached worktree on the same copy (Flyway: version 2.6.0.20261216.1312 newer than the latest local, no migration
  run). One unchanged save of OICR 3577 in phase 429: 430–443 went 7 → 15 each (+112 rows); control OICR 3600 stayed
  2 each. The fixed build kept them at 7.
- **Teardown:** both instances stopped by PID; temporary worktree removed; `marlo-web/pom.xml` and the properties file
  restored; `aiccradb_a2841_live` dropped (name checked), `SHOW DATABASES LIKE 'aiccradb_a2841%'` empty; no
  `Exception occurred` in either log, so 0 error emails.
- **Premises:** P-3 settled as *outcome independent of refresh* (Hibernate's refresh itself not observed; FN-002 held
  live, DD-7); P-14 confirmed live (edit and delete persisted). Ledger rows P-3 and P-11 updated in design §18.
- **Reviewer round 1 (checklist, opus):** FAIL — P-3 row not updated in the ledger (Done criterion); advisory: the
  cache reason applies to `Long`/`Integer` only. Fixed: P-3 settled and P-11 verified in design §18 (header now
  verified 15, `UNVERIFIED` 2, both Low); ai-context item 6 reworded by the Implementer.
- **Budget:** review rounds 8 of 8 used; the re-review is round 9 — escalated; owner accepted it and the commit on 2026-12-16 ("sí, acepta la ronda y haz el commit").
- **Reviewer round 2 (round 9 overall, scoped):** FAIL — P-3/P-11 fix confirmed; the reworded item 6 added a false
  clause ("`==` on any boxed type also fails on null"; the clause came from the Leader's brief, not the Implementer).
  Fixed to the Reviewer's option 2 verbatim: only (`Long`, `Integer`), clause dropped. A tenth round escalated to the
  owner.
- **Owner decision 2026-12-16:** commit without a tenth review round ("sí, haz el commit ya"); the item-6 text equals the
  Reviewer's option 2 verbatim (diff checked by the Leader, all lines ≤ 120 chars).
