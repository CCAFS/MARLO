# OICR quantifications duplicated in later phases — Tasks

**Spec ID:** BUG-OICR-QUANT-001
**Status:** Ready — auto-approved (pre-approved mode), 2026-12-16
**Owner:** Kenji Tanaka
**Last Updated:** 2026-12-16
**Implements design:** docs/specs/bugfix/oicr-quantification-duplicates/design.md (`JUDGMENT: APPROVED`, `judgment.md`)
**Branching:** existing branch `A2-2840-Fix-read-only-OICR-Alliance-tab` (owner decision: same branch as A2-2840), worktree
`MARLO-A2-2840` (git worktree). Never the main checkout.
**Target merge:** staging (then main per release process; never pushed to main by an agent).

> **Answer first.** Five tasks: regression tests red on the base (T01), the manager fix (T02), the action edit path
> (T03), the backup-first cleanup migration (T04), live verification on a throwaway instance plus the ai-context line
> (T05). T05 is blocking (P-3). No task is `skip-eligible`.

## 1. Execution Context

| Item | Value |
|---|---|
| Base commit | `b5c2bf87dc` |
| Java | 17 (`marlo-parent/pom.xml`) |
| Compile gate | wipe classes, then `mvn -q -o -pl marlo-data,marlo-web -am test-compile -DskipTests` (root `CLAUDE.md`) |
| Tests | `mvn -q -o -pl marlo-web -am test -Dtest=ProjectExpectedStudyQuantificationManagerImplReplicationTest -DfailIfNoTests=false` (keep `-am`) |
| Checkstyle | checkstyle 8.18 jar with `configuration/marlo-checkstyle.xml` on changed files, delta vs HEAD (`marlo-verify`) |
| Live instance (T05) | throwaway DB copy + cargo on port 8081 in the worktree, launched per memory "Second MARLO instance in a worktree"; **never** `scripts/run-marlo-java17.sh`; stop own cargo by PID |
| Databases | migrations run only against throwaway copies (`aiccradb_a2841_*`); never `aiccradb`, `aiccradb1–4`. Check the DB name before any `DROP` |
| Concurrency | no Maven run while a delegated agent builds; measure after it reports |

## 2. Pre-flight Checklist

- [x] `requirements.md`, `design.md` approved (pre-approved mode; judgment round 2 APPROVED).
- [x] Worktree clean except this spec folder; base `b5c2bf87dc` (spec committed on top as `e1e0b8ae41`).
- [x] **Baseline (blocks T04):** the Leader captures, read-only on `aiccradb`, the per-(OICR, phase) binary distinct-value
      counts and the surplus count (P-8 query) into `execution.md`. Expected: 22,748 rows, 18,201 surplus, 2,371 groups,
      100 OICRs.

## 3. Task List

### BUG-OICR-QUANT-001-T01 — Regression test suite (red on the base)

- **Status:** [x] — PASS 2026-12-16 (see `execution.md`)

- **Depends on:** none
- **Module:** marlo-web (test)
- **Files touched:** `marlo-web/src/test/java/org/cgiar/ccafs/marlo/data/manager/impl/ProjectExpectedStudyQuantificationManagerImplReplicationTest.java` (new, GPL header)
- **Requirements:** FN-001, FN-002, FN-003, FN-004, FN-005, FN-006 (every scenario, `BUT` and `AND IT MUST` clause of §6)
- **Design refs:** §6 Tests, P-3, DD-1..DD-3
- **Scope:** in-memory DAO via `java.lang.reflect.Proxy`, built like `ProjectFocusManagerImplReplicationTest`; a Planning
  phase P with two later phases; **two DAO variants** (stale phase collection, refreshing phase collection) and every
  case run on both. Cases:
  1. FN-001: number 569 saved twice unchanged → each later phase holds 1 row; repeat for 44, 0, null number, null
     `typeQuantification`, null comments and target unit.
  2. FN-002: new value 1500 → one row per later phase; two identical 1500 rows in P → one row per later phase (FN-002 as amended), on both DAO variants.
  3. FN-003: 569→600 via the overload → later phases hold 600 only; same for comments-only, unit-only, kind-only edits.
  4. FN-003 clear case: `quantificationType` id `-1` keeps the stored type (asserted at T03's action level, see T03).
  5. FN-004: delete a row with number 0 and null comments → removed from later phases.
  6. FN-005: replicated row carries the source `quantificationType`.
  7. FN-006: a later-phase-only row is untouched; Reporting saves skip the next phase and start at the upkeep phase.
  8. Rows differing only by `quantificationType` in a later phase collapse to one on save (FN-006 consequence).
- **Backend route:** `none — project conventions` (Skill Map has no stack skill for manager tests)
- **Skills:** `tdd`, `marlo-verify`
- **Falsifier:** on the base, case 1 with 569: the stale DAO yields 2 rows in each later phase (the `==` mismatch adds a
  row); the fix's predicate reverted to `==` re-yields 2.
- **Red run:** predicted — greenfield artifact (observed in T01). Done requires the assertion-level red quoted verbatim
  in `execution.md` (e.g. `expected:<1> but was:<2>`), not a compile error, NPE or setup failure. The overload call of
  case 3 does not compile on the base: the red for case 3 is observed after T02 adds the overload signature with an
  empty body (or the case is written against the one-argument method first and switched in T03).
- **Disqualifier:** a red caused by a missing class, a proxy `UnsupportedOperationException` or an NPE in the fake is not
  a red; a suite that is green on the base for case 1 means the fixture does not exercise `Long` outside -128..127 —
  rewrite it. A case green on only one DAO variant is a failure, not a pass.
- **Consumers:** `grep -rln ProjectExpectedStudyQuantification marlo-web/src/test` → `ExpectedStudiesItemValidationTest.java` (uses `Fakes.fake(ProjectExpectedStudyQuantificationManager.class)`, a proxy; unaffected by a new interface method — verified in T02's compile)
- **Review:** `full` — the regression evidence of a Bug Mode spec.
- **Done when:** suite compiles; every FN case red on `b5c2bf87dc` for the assertion; red quoted in `execution.md`.

### BUG-OICR-QUANT-001-T02 — Manager: null-safe predicate, match values, type copy

- **Status:** [x] — PASS 2026-12-16, amendment included (see `execution.md`)

- **Depends on:** T01
- **Module:** marlo-data
- **Files touched:** `data/manager/ProjectExpectedStudyQuantificationManager.java`, `data/manager/impl/ProjectExpectedStudyQuantificationManagerImpl.java`
- **Requirements:** FN-001, FN-002, FN-004, FN-005, FN-006, NF-001
- **Design refs:** §1, §2, §6, DD-1, DD-2, DD-3, DD-6; P-2, P-4, P-10
- **Scope:** one private predicate (same OICR + `Objects.equals` on `typeQuantification`, `number`, `targetUnit`,
  `comments`), used by the save walk (`:143-156`) and the delete walk (`:86-97`); drop the `!= 0` and non-null
  exclusions; the save walk takes the match values separately from the row it copies; the new row copies
  `quantificationType`; keep the target phase's in-memory set in step with the walk's deletes and adds (DD-7); with the overload, match
  both the previous and the new values (design §6, amended 2026-12-16); add the overload `saveProjectExpectedStudyQuantification(row, previousValues)`; the
  one-argument method matches by the row's own values. No `@Transactional` added (DD-6). Replication targets
  unchanged (`:199-221`).
- **Backend route:** `none — project conventions` (persistence-replication-managerimpl.md)
- **Skills:** `marlo-verify`
- **Falsifier:** revert the predicate to `c.getNumber() == …getNumber()` → T01 case 1 red (2 rows); remove the type copy
  → case 6 red; restore `c.getComments() != null` in the delete walk → case 5 red.
- **Red run:** T01's quoted reds are this task's red.
- **Disqualifier:** a green obtained by editing T01's expected values; a compile that did not rebuild ~2400 marlo-data
  files (stale classes).
- **Consumers:** callers `ProjectExpectedStudiesAction.java:4115`, `:4145`, `:4171`; `ExpectedStudiesItem.java:1028`, `:2493`, `:2499` (P-5); test `ExpectedStudiesItemValidationTest.java`.
- **Review:** `full` — shared replication logic used by two callers.
- **Done when:** clean compile of marlo-data + marlo-web (REST caller included); T01 green on both DAO variants except
  case 3 (edit, needs T03); Checkstyle delta 0; each falsifier executed and observed red, quoted in `execution.md`.

### BUG-OICR-QUANT-001-T03 — Action: replicate an edit by its previous values

- **Status:** [x] — PASS 2026-12-16 (see `execution.md`)

- **Depends on:** T02
- **Module:** marlo-web
- **Files touched:** `action/projects/ProjectExpectedStudiesAction.java` (`saveQuantifications`, existing-row branch `:4148-4172`)
- **Requirements:** FN-003 (incl. the clear case), NF-001, NF-002
- **Design refs:** §1, DD-3; P-12, P-14
- **Scope:** snapshot the stored row's matched values (`typeQuantification`, `number`, `targetUnit`, `comments`)
  right after `getProjectExpectedStudyQuantificationById` and before the setters; call the overload with it. Nothing
  else in `save()` or `validate()` changes.
- **Backend route:** `none — project conventions`
- **Skills:** `marlo-verify`, `error-handling-patterns`
- **Falsifier:** in the unit suite, pass the mutated row itself as `previousValues` → the switched FN-003 cases go red
  (569 survives next to 600). The action's own ordering (snapshot after the setters) is not reachable from the unit
  suite, which does not run the action; it is observed live in T05 step 3 (corrected 2026-12-16).
- **Red run:** T01 case 3 red on the end state of T02, quoted.
- **Disqualifier:** a snapshot holding the same object reference as the row (not a copy of the values) passes
  nothing — the case must be red under that mutation.
- **Consumers:** none beyond the action itself (private method); T05 exercises it live.
- **Review:** `checklist` — ~15 lines, one branch, covered by T01 case 3 and T05.
- **Done when:** T01 fully green on both variants; falsifier observed red; compile and Checkstyle delta 0.

### BUG-OICR-QUANT-001-T04 — Backup-first cleanup migration

- **Status:** [x] — PASS 2026-12-16 (see `execution.md`; P-11 settled, P-15 stays an owner check at deploy)
- **Depends on:** Pre-flight baseline (independent of T01–T03 code)
- **Module:** marlo-web (resources)
- **Files touched:** `marlo-web/src/main/resources/database/migrations/V2_6_0_<YYYYMMDD>_<HHMM>__RemoveDuplicateStudyQuantifications.sql` (new; name from `~/.claude/skills/marlo-migration/scripts/new-migration.sh`)
- **Requirements:** MIG-001, MIG-002, MIG-003, NF-002
- **Design refs:** §3, §14, DD-4, DD-5; P-6, P-8, P-11, P-15, P-16
- **Scope:** the three statements of design §3 (CREATE TABLE IF NOT EXISTS … LIKE; INSERT … SELECT with the binary
  key and `b.id < a.id`, excluding ids already backed up; multi-table self-join DELETE restricted to rows whose backup copy is identical in every column).
  No `$[`, no hardcoded ids or global units.
- **First step (settles P-11, P-15):** on a throwaway copy, as the application DB user: `SHOW CREATE TABLE` of the
  backup table → no `FOREIGN KEY`; the CREATE succeeds. Outcome recorded in Done.
- **Backend route:** `none — project conventions`
- **Skills:** `marlo-migration`
- **Verification (throwaway copy `aiccradb_a2841_m`, created from `aiccradb`):**
  1. Run 1: backup rows = 18,201; surplus query → 0; per-(OICR, phase) binary distinct counts equal to the baseline;
     total rows 22,748 − 18,201 = 4,547.
  2. Run 2: 0 copied, 0 deleted.
  3. Empty-table copy: succeeds, 0/0.
  4. Restore round trip: `INSERT … SELECT` backup rows not in source → 22,748 rows, distinct counts equal to baseline.
  5. Case check: insert two rows differing only by case ("Trained"/"trained") on the copy → both survive.
- **Falsifier:** drop the binary cast from the key → check 5 red (one of the two rows deleted); change `b.id < a.id` to
  `b.id <> a.id` → every row of a group deleted, distinct counts drop (check 1 red).
- **Red run:** predicted — greenfield artifact (observed in T04): both mutations run on a fresh throwaway copy and the
  red counts quoted in `execution.md`.
- **Disqualifier:** any run against a database whose name is not `aiccradb_a2841_*`; counts taken on a copy made before
  the baseline; a pass on run 1 with distinct counts compared case-insensitively.
- **Consumers:** Flyway at startup (`MarloFlywayConfiguration.java:87-97`); the 2 earlier migrations touching the table
  (read-only for ordering).
- **Review:** `full` — irreversible delete on production data.
- **Done when:** checks 1–5 and both falsifiers recorded with their numbers; throwaway DBs dropped (name checked first).

### BUG-OICR-QUANT-001-T05 — Live verification (blocking) and ai-context line

- **Status:** [x] — PASS 2026-12-16 (live steps 1–4 and falsifier, see `execution.md`; item 6 fixed to the Reviewer's
  text, committed on the owner's decision without a tenth round)
- **Depends on:** T03, T04
- **Module:** marlo-web (runtime) + `reports/ai-context/persistence-replication-managerimpl.md`
- **Requirements:** FN-001..FN-004 end to end; confirms P-3 (Low) and P-14
- **Design refs:** §6, §16; P-3, P-14
- **Scope:** throwaway DB copy (migration applied by Flyway at startup) + cargo on 8081 in the worktree. On OICR 3577
  (Planning phase editable):
  1. Save unchanged twice → every later phase count unchanged (FN-001).
  2. Add two identical new quantifications in P and save → each later phase gains exactly 1 row (FN-002 as amended, P-3).
  3. Edit 569→600 and save → later phases hold 600 and no 569 (FN-003, P-14 flush).
  4. Remove a row with number 0 / empty comments and save → gone from later phases (FN-004).
  Then add one line to the ai-context doc: value-matched replication compares boxed values with `equals`, never `==`.
- **Skills:** `marlo-verify`
- **Falsifier:** run step 1 against a build of `b5c2bf87dc` on the same copy → later phases grow (+756 as in the
  reproduction); step 2 with the stale-collection model wrong (DD-7 removed) shows 2 rows instead of 1 in a later phase (amended FN-002;
  corrected by `/akili-validate` 2026-12-16).
- **Red run:** the proposal's reproduction (+756 on `b5c2bf87dc`) is the observed baseline red; re-observed if the copy
  differs.
- **Disqualifier:** a check run before the page JS initialised (memory: browser save tests wait for JS init); a 500 on
  save (counts unchanged for the wrong reason — and it sends a real email: ask first before provoking one).
- **Consumers:** none.
- **Review:** `checklist` — evidence task; the ai-context line is one sentence.
- **Done when:** steps 1–4 pass with counts quoted; P-3 and P-14 rows updated to verified (or Pivot if refuted);
  instance stopped by PID, throwaway DB dropped, pom/port changes reverted, 0 emails.

## 4. Dependency Graph

```
Pre-flight baseline ──┐
T01 → T02 → T03 ──────┼─→ T05
                T04 ──┘
```
T04 is parallel-safe with T01–T03 (different files) but runs after them in one session (no concurrent Maven).

## 5. Testing Plan

| Layer | What | Task |
|---|---|---|
| Unit | Replication cases on stale and refreshing DAO | T01–T03 |
| Migration | Run twice, empty table, restore, case check, two falsifiers | T04 |
| Live | Save, duplicate add, edit, delete on a throwaway instance | T05 |
| Compile / style | Clean compile, Checkstyle delta 0 | T02, T03 |
| Regression (QA) | Camila: OICR save in Planning and Reporting, later-phase counts | after merge to dev |

## 6. Operational Steps

- Flyway applies the migration at startup on each environment; report the backup row count per environment.
- Before deploy to production, the owner confirms the DB user can `CREATE TABLE` (P-15).
- The backup table `project_expected_study_quantifications_bkp_a2841` is dropped in a later release (separate change).

## 7. Rollback Plan

- Code: revert the commits.
- Data: `INSERT INTO project_expected_study_quantifications SELECT * FROM …_bkp_a2841 WHERE id NOT IN (SELECT id FROM project_expected_study_quantifications)` (rehearsed in T04 check 4).

## 8. Definition of Done

- T01–T05 done with evidence in `execution.md`; P-3, P-11, P-15 settled; Reviewer PASS on T01, T02, T04.
- Compile clean, Checkstyle delta 0, suite green with `-am`.
- Commits with `[SPEC:bugfix/oicr-quantification-duplicates]`, approved by the owner; push only with separate approval.

## 9. Coverage (scenario / clause → task)

| Clause | Task |
|---|---|
| FN-001 THEN / BUT no row added / AND IT MUST 44, 0, empty number, empty kind | T01 case 1, T05 step 1 |
| FN-002 THEN one per later phase / AND IT MUST one row for two identical rows in P | T01 case 2, T05 step 2 |
| FN-003 THEN 600 / BUT no 569 / AND IT MUST comments, unit, kind | T01 case 3, T03, T05 step 3 |
| FN-003 clear case (id `-1` keeps type) | T03 (unchanged branch `:4161-4164`), T01 case 4 |
| FN-004 THEN removed (0, empty comments) | T01 case 5, T05 step 4 |
| FN-005 THEN type T | T01 case 6 |
| FN-006 THEN untouched; targets unchanged; type-only collapse | T01 cases 7, 8 |
| MIG-001 0 groups, distinct preserved, binary key, oldest kept | T04 checks 1, 5 |
| MIG-002 backup holds deleted rows / BUT no delete without copy | T04 check 1, 4 |
| MIG-003 second run 0/0; empty table | T04 checks 2, 3 |
| NF-001 callers compile | T02 compile |
| NF-002 forward-only, pipeline order, Flyway name | T02, T03, T04 |

## Approval

auto-approved (pre-approved mode), 2026-12-16 — `skip-eligible` tasks: none.
