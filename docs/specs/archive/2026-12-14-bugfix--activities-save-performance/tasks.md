# Project Activities Save Performance And Future-Phase Duplication — Tasks

**Spec ID:** BUG-ACTIVITIES-SAVE-001
**Status:** Closed and archived 2026-12-14 — T01–T02 done; T03–T04 superseded by A2-2614; T05–T10 descoped
**Owner:** IBD Team — Kenji Tanaka
**Last Updated:** 2026-12-14

> **Closed on 2026-12-14 (owner decision).** S1–S4 are in `main` through the A2-2614 line (Jira: Released Into Live).
> T05–T10 (S5–S9) were descoped: no branch in `dev` or `staging` addresses them, and their effects are not visible to
> users. Their open risks moved to `docs/specs/domain/activities/agent-context.md` (Latent Traps). The two
> `archive/activities-save-performance*` refs named below were deleted on 2026-12-14: S1–S4 are superseded and the
> T05 attempt failed review, so it is not a base for future work. That attempt survives only in a local stash.

> **Reconciled against `staging` on 2026-12-10.** The branch `bugfix/activities-save-performance` was deleted
> without merging. Its six spec commits (`0c8e578715`..`2841dda085`) and the paused T05 attempt (stash
> `9dc4c40c61`) are kept on the local refs `archive/activities-save-performance` and
> `archive/activities-save-performance-wip-stash`; these files were restored from them. S1–S4 reached `staging` by
> a different route, the A2-2614 line (`bd86841b2e`, `0c474f73a4`, `30602ed255`, `7c7061877a`, `ecd0b231e7`, `cbd157e794`,
> 2026-10-06..07), with its own constructor and `ActivityManagerImplReplicationTest`. T03 and T04 never merged and
> are superseded by it. Remaining scope: S5–S9 (T07–T10), plus T05 ported to `staging`'s code. Execute on a
> feature branch from `staging`, never on `staging`.
**Implements design:** docs/specs/bugfix/activities-save-performance/design.md (Approved 2026-09-29)
**Depth:** Full — Bug Mode
**Branching:** feature branch from `staging`, proposed `bugfix/activities-save-performance` (confirm at `/akili-execute`)
**Target merge:** staging (then promoted to main per release process)

---

## 1. Execution Context

| Item | Value |
|---|---|
| Java / build | Java 17. Build and run through `scripts/run-marlo-java17.sh`, following `docs/infrastructure.md` §6. Never run it while another agent is building (CLAUDE.md *Concurrency*) |
| Verification gates | `marlo-verify` skill: a clean recompile of `marlo-data` + `marlo-web`, the Checkstyle jar with zero delta vs HEAD, and the Java hygiene check. The test suite runs with `-am` (the test-suite memory) |
| Throwaway database | **`aiccradb_actsave`**: a copy of `aiccradb2` on the local MySQL 8.0.43 (socket `/tmp/mysql.sock`), created at T01 and never used for anything else. A second copy **`marlo_actsave_nogu45`**, which has no GU 45 rows, is created at T09 for the portability run. The two AICCRA source schemas are never written |
| Measurement | MySQL `general_log`, switched on for the throwaway session only, three runs per measurement. Its tables must be empty before each run |
| Run record | Every scripted check appends its commands and their output to `execution.md` under a section named by task ID |

## 2. Pre-flight Checklist

- [ ] `requirements.md` and `design.md` are Approved (design: 2026-09-29; requirements: approve with this task list).
- [ ] `staging` pulled; feature branch created.
- [ ] No other AKILI session is active in this checkout. One ran during specify (`ceae5507a4`); use a `git worktree` if it resumes.
- [ ] Local stack starts per `docs/infrastructure.md` §6, with `marlo-dev.properties` pointing at `aiccradb_actsave`.

## 3. Task List

**Legend.** Review values: `full` = a full independent Reviewer; `lenses` = full review plus a data-safety lens; `checklist` = checklist review. **No task is `skip-eligible`.**

---

### BUG-ACTIVITIES-SAVE-001-T01 — Baseline and reproduction on the throwaway copy

- **Status:** [x] done (2026-09-29, PASS on attempt 2) · **Size:** S · **Depends on:** — · **Module:** none (data + measurement)
- **Requirements covered:**
  - AC-01, the red half: "the count of active `activities` rows per phase is identical…" and "BUT it must NOT insert any row".
  - AC-08: "GIVEN a recorded baseline of statements".
  - P-6 (latency).
- **Design refs:** §12, §16 P-6, §17
- **Scope:**
  1. Create `aiccradb_actsave` from `aiccradb2` (dump and restore).
  2. Start the app against it.
  3. Pick project 102077 in phase 429 (AWPB 2026).
  4. Save the Activities section twice without changes. Record the active rows per phase in `activities`, the active link ids in `deliverable_activities`, the wall time per save, and the statement count of the second save (general log).
  5. Repeat step 4 three times.
  6. Repeat the one-field edit of AC-08 three times.
- **Tests:** none authored. This is the recorded red.
- **Falsifier:** if the second unchanged save adds **no** rows in phases 430–443 on current code, the root cause is not reproduced; the diagnosis reopens (Pivot Protocol).
- **Red run:** the expected red is phases 430–443 each gaining one active row per activity (9) and the link ids changing.
- **Disqualifier:** if the three statement counts vary by more than 10 %, or the wall times by more than 30 %, report the spread instead of a single number. A warm-versus-cold first run is discarded and recorded as such.
- **Consumers:** none.
- **Review:** `checklist` — a measurement task with no code.
- **Done when:** `execution.md` §T01 holds the commands, the per-phase counts before and after, three statement counts, and three latencies, or the recorded spread. P-6 is settled.
- **Skills:** `systematic-debugging`.

---

### BUG-ACTIVITIES-SAVE-001-T02 — Transaction-mechanics spike (settles P-16)

- **Status:** [x] done (2026-09-29, PASS on attempt 3) · **Size:** S · **Depends on:** T01 · **Module:** none (runtime observation; temporary instrumentation reverted)
- **Requirements covered:**
  - NF-004 / AC-10: the precondition that a boundary *can* be all-or-nothing.
  - requirements §7 row *Transaction wiring error on the success path*.
- **Design refs:** DD-11, §16 P-7 and P-16
- **Scope:**
  1. On `aiccradb_actsave`, with DEBUG logging for `org.springframework.orm.hibernate5` and `org.springframework.transaction`:
     - (a) a normal section save — record the begin/commit sequence and confirm no `IllegalStateException`, `TransactionSystemException` or `CannotCreateTransactionException` is logged;
     - (b) a forced failure (a temporary `RuntimeException` thrown after the first `saveActivity` of the loop) — record which rows survive;
     - (c) the same forced failure inside a temporary outer `@Transactional` method calling `saveActivity` as a same-instance call — record which rows survive.
  2. Revert all instrumentation. `git diff` is empty afterwards.
- **Tests:** none kept (spike).
- **Falsifier:** (c) leaving the first activity's rows committed means DD-11 cannot deliver NF-004. This outcome is **Pivot Protocol**, not a pass.
- **Red run:** (b) is expected to show the first activity's rows committed (P-7 refuted). If (b) shows everything rolled back, P-7's refutation is itself wrong; record that and re-read DD-11 with the Leader.
- **Disqualifier:** a run in which the forced exception never fires (no log line of it) is not evidence.
- **Consumers:** none.
- **Review:** `full` — the result decides DD-11.
- **Done when:** `execution.md` §T02 records the sequences and surviving rows for (a), (b) and (c); P-16 is marked verified or refuted in design.md via Leader note; instrumentation reverted.
- **Skills:** `systematic-debugging`, `error-handling-patterns`.

---

### BUG-ACTIVITIES-SAVE-001-T03 — Link reconciliation helper

- **Status:** superseded (2026-12-10) — passed on the branch 2026-09-29, never merged; S1–S4 shipped through A2-2614 instead · **Size:** S · **Depends on:** — · **Module:** marlo-data (+ test in marlo-web)
- **Requirements covered:**
  - FN-003, FN-004, FN-005.
  - AC-04: "D1's links keep their ids", "D2's links are inactive", "D3 has exactly one active link", "BUT it must NOT deactivate and re-insert D1".
- **Design refs:** DD-2, §2
- **Scope:** a package-level pure helper next to `ActivityManagerImpl`. From the existing active links and the desired set of deliverable ids it returns three sets: keep, deactivate, add. It has no Hibernate dependency, and GPL header.
- **Tests:** `marlo-web/src/test/java/org/cgiar/ccafs/marlo/data/manager/impl/<Helper>Test.java`, JUnit 4:
  - unchanged set → only keeps;
  - add one;
  - remove one;
  - swap (AC-04);
  - duplicate existing links for one deliverable → one keep + the rest deactivate;
  - desired ids repeated → a single add;
  - empty desired set → deactivate all;
  - null desired set → deactivate all. This keeps today's rule (`ActivityManagerImpl.java:352-358`, the
    `else` branch): `ProjectActivitiesAction` sets deliverables only when the list is non-empty, so null
    is how "all deliverables removed" arrives.
- **Falsifier:** a mutation that compares links by entity id instead of deliverable id turns *unchanged set → only keeps* red. The fixture uses fresh links with null ids, mirroring `bindDeliverablesForActivity`.
- **Red run:** n/a (new code). The falsifier mutation must be executed once and observed red.
- **Disqualifier:** a fixture whose "unchanged" links carry the same ids as the DB links cannot distinguish the two keys; not evidence.
- **Consumers:** none (new symbol).
- **Review:** `checklist`.
- **Done when:** tests are green; the falsifier mutation was observed red and reverted; `marlo-verify` is green.
- **Skills:** `tdd`, `marlo-verify`.

---

### BUG-ACTIVITIES-SAVE-001-T04 — Fixed lookup and single-pass save walk

- **Status:** superseded (2026-12-10) — passed on the branch 2026-09-29, never merged; the A2-2614 line replaced the walk and its tests · **Size:** M · **Depends on:** T03 · **Module:** marlo-data (+ tests in marlo-web)
- **Requirements covered:**
  - FN-001, FN-002, FN-003, FN-006, FN-008, FN-009; NF-001.
  - AC-01, AC-02 (all clauses, including "BUT it must NOT create a second copy").
  - AC-03 (fake level; DB level in T10).
  - AC-06, save half.
- **Design refs:** DD-1, DD-2, DD-3, DD-6, §6.1
- **Scope:**
  1. `ActivityMySQLDAO`: both `composed_id` lookups use a named parameter, ordered by `id` descending.
  2. `ActivityManagerImpl.saveActivity` / `saveActvityPhase` / `saveCurrentPhaseDeliverables`:
     - reconcile links with the T03 helper;
     - write links through `DeliverableActivityDAO` only;
     - one walk per target phase;
     - update `activities.get(0)` or create;
     - the Reporting branch passes `resultActivity`.
  3. *(Added 2026-09-29, user-approved at the T04 gate.)* After each link is saved through the DAO, add it to that copy's in-memory `getDeliverableActivities()` collection, so a second walk over the same managed copy in one request sees it. This restores what the removed line did. Test: two walks over the same copy in one request produce exactly one active link per deliverable (FN-004).
- **Tests:** `ActivityManagerImplSaveTest`, with hand-written in-memory fakes of `ActivityDAO`, `DeliverableActivityDAO`, `PhaseDAO`, `ProjectDAO`, `ProjectPartnerPersonDAO` and `DeliverableActivityManager`. The fake lookup matches `composed_id` correctly and returns newest first. Cases:
  - **Regression (Bug Mode):** second save of an unchanged activity records zero inserts and zero deactivations in the fakes. It is **red on current code** because of link churn.
  - One-field edit → each target phase's copy updated, same id.
  - A phase holding 3 copies → the highest id updated, no fourth copy.
  - A Planning save reaches `next…end`; a Reporting save reaches `next.next…end`. Asserted by the phase ids written.
  - No write to a phase before the current one.
  - Each link written carries its own phase's copy.
  - The fake `DeliverableActivityManager` records **zero** calls from inside the walk (DD-3).
- **Falsifier:**
  - Restoring the entity-`equals()` check turns the regression test red.
  - Re-adding a `deliverableActivityManager.saveDeliverableActivity` call in the walk turns the zero-calls assertion red.
  - Removing the `desc` order leaves the 3-copies case updating the lowest id, which is red; the fixture ids are 10/20/30 inserted out of order.
- **Red run:** the regression test is run on the pre-change `ActivityManagerImpl` first and observed failing **on its zero-writes assertion**, not on setup.
- **Disqualifier:** a fake lookup that returns rows by insertion order can make the newest-first case pass by accident. The fixture inserts the newest in the middle.
- **Consumers (P-9):**
  - `ProjectActivitiesAction:872`;
  - `ActivitiesReplicationAction:111` (passes existing links with ids; covered by the helper's keep path);
  - `ProjectInfoManagerImpl:256` (`copyActivity`, unchanged method, reads `getDeliverables()`).
  - Test-file sweep: `grep -rln "ActivityManagerImpl\|ActivityMySQLDAO\|saveActivity(" marlo-web/src/test` — the result is recorded in execution.md before writing the tests.
- **Review:** `full` — the core replication change, xhigh effort.
- **Done when:** tests are green; the red run and the three falsifiers were observed; `marlo-verify` is green (clean recompile, Checkstyle zero delta, CRLF preserved).
- **Skills:** `tdd`, `marlo-verify`, `error-handling-patterns`.

---

### BUG-ACTIVITIES-SAVE-001-T05 — Delete walk

- **Status:** descoped (2026-12-14, spec closed) — was: pending — re-scoped 2026-12-10. Attempt 1 (stash) failed review: falsifier 2 could not fire. Port `deactivateActiveDeliverables` to `staging`'s `ActivityManagerImpl` and the delete test to its 5-argument constructor, adding the active current-phase sibling case the Reviewer asked for; `deleteActivity` / `deletActivityPhase` still never deactivate the links on `staging` · **Size:** S · **Depends on:** A2-2614 commits (was T04) · **Module:** marlo-data (+ tests)
- **Requirements covered:**
  - FN-007, FN-008.
  - AC-05: "it and every future copy are inactive, along with their active links", "AND IT MUST NOT touch the copy in any earlier phase".
- **Design refs:** DD-5, §6.2
- **Scope:**
  - `deleteActivity` deactivates the row and its own active links.
  - `deletActivityPhase` uses the fixed lookup and deactivates each future copy and that copy's active links, through the DAOs.
  - The Reporting delete walk stays commented out.
- **Tests:** `ActivityManagerImplDeleteTest`, with the T04 fakes:
  - Planning delete → current row, current links, every future copy and its links inactive;
  - an earlier-phase copy untouched;
  - a Reporting delete → only the current row and its links (today's target set).
- **Falsifier:** removing the current-phase link deactivation turns the first case red; a walk starting at `current` instead of `next` shows as a double deactivation of the current row (the fake counts calls).
- **Red run:** the first case run on pre-change code fails on the "links inactive" assertion.
- **Disqualifier:** none beyond T04's.
- **Consumers:** `ProjectActivitiesAction:131,147` (`deleteActivity`).
- **Review:** `full`.
- **Done when:** tests are green; the red run was observed; `marlo-verify` is green.
- **Skills:** `tdd`, `marlo-verify`.

---

### BUG-ACTIVITIES-SAVE-001-T06 — Deliverable-manager walks resolve the phase copy

- **Status:** descoped (2026-12-14, spec closed) — was: pending — check first against `staging`'s `DeliverableActivityManagerImpl` (the R8 note says its link lookup was fixed there); likely superseded · **Size:** S · **Depends on:** A2-2614 commits (was T04) · **Module:** marlo-data (+ tests)
- **Requirements covered:**
  - FN-006, FN-010.
  - AC-07: "each later phase has exactly one active link, pointing at that phase's copy", "a second save without changes adds no link".
- **Design refs:** DD-4, §6.2
- **Scope:** in `DeliverableActivityManagerImpl.saveDeliverableActivityPhase` and `deleteDeliverableActivityPhase`:
  - resolve the phase copy by `composed_id` (fixed lookup);
  - look up or deactivate by (deliverable, copy id, phase);
  - skip the phase when there is no copy;
  - remove the fallback to the source activity.
- **Tests:** `DeliverableActivityManagerImplTest`, with fakes:
  - a link saved in a Planning phase → one link per later phase on that phase's copy;
  - saved again → no new link;
  - a phase with no copy → skipped;
  - a delete → deactivated in every later phase's copy.
- **Falsifier:** restoring the fallback makes the no-copy case write a link onto the source activity, which is red; restoring the source-id lookup makes the second save add links, which is red.
- **Red run:** "saved again → no new link" run on pre-change code fails on its assertion.
- **Disqualifier:** a fake whose lookup by source activity id happens to return the copy would mask the bug; the fixture uses distinct ids per phase.
- **Consumers (P-9):**
  - `DeliverableAction:3857,3887`;
  - `ActivitiesReplicationAction:111` (through `ActivityManager`, now DAO-level; recorded as not affected by this task).
  - Test sweep: `grep -rln "DeliverableActivityManager" marlo-web/src/test`.
- **Review:** `full`.
- **Done when:** tests are green; the red run was observed; `marlo-verify` is green.
- **Skills:** `tdd`, `marlo-verify`.

---

### BUG-ACTIVITIES-SAVE-001-T07 — Action: section transaction, error propagation, lean POST

- **Status:** descoped (2026-12-14, spec closed) — was: pending · **Size:** M · **Depends on:** T02 (must be positive), A2-2614 commits (was T04), T05 · **Module:** marlo-data + marlo-web
- **Requirements covered:**
  - NF-003 / AC-09: "the view-only loads are not executed".
  - NF-004 / AC-10: "no activity or link written by that save remains".
  - requirements §7 success-path row.
- **Design refs:** DD-7, DD-8, DD-11, §7, P-16
- **Scope:**
  - `ActivityManager.saveSectionActivities` is `@Transactional(rollbackFor = Exception.class)` and makes same-instance calls to `deleteActivity` / `saveActivity`.
  - `ProjectActivitiesAction.save()` builds the delete and save lists and makes one call, with no catch-and-continue around it.
  - `prepare()` on POST skips the GET-only loads while keeping the project load and the base permission.
  - `getValidPartnerPerson` keeps its catch.
- **Tests:**
  - The scripted T02 checks, rerun against the implemented code on `aiccradb_actsave`:
    - (a) the success path shows no transaction exception, and its rows persist after the request;
    - (b) a forced failure on the 3rd activity leaves zero rows from that save.
  - A POST general-log excerpt shows none of the view-only queries (deliverable list, partner persons, titles).
- **Falsifier:** temporarily removing `@Transactional` from `saveSectionActivities` must make (b) leave committed rows. Run it once, observe it, revert it. *(Replaced 2026-09-29, user-approved: the earlier proxy-call falsifier could not fire, because `saveActivity` uses REQUIRED propagation and a proxied call joins the outer transaction; see execution.md §T02.)*
- **Red run:** (b) on pre-change code leaves the first activity committed (its 14 future-phase copies), recorded in T02. *(Corrected 2026-09-29: T02's throw came after the first activity, so one, not two.)*
- **Disqualifier:** (b) is not evidence unless the forced exception's log line appears.
- **Consumers:** `ProjectActivitiesAction` only; `saveSectionActivities` is new.
- **Review:** `full` — transaction semantics, xhigh effort.
- **Done when:** (a) and (b) are recorded in execution.md; the POST excerpt is recorded; `marlo-verify` is green; the forced-failure instrumentation is removed.
- **Skills:** `error-handling-patterns`, `marlo-verify`.

---

### BUG-ACTIVITIES-SAVE-001-T08 — Index and backup-table migration

- **Status:** descoped (2026-12-14, spec closed) — was: pending · **Size:** S · **Depends on:** — · **Module:** marlo-web (migration)
- **Requirements covered:**
  - MIG-006 / AC-13: "zero rows change and no error is raised" on the second run, and "IT MUST run on a copy where AICCRA does not exist".
- **Design refs:** DD-9, §3, §14 step 2, P-10, P-13
- **Scope:** `V2_6_0_<date +%Y%m%d_%H%M>__AddActivityReplicationIndexes.sql`:
  - two composite indexes;
  - the empty backup table for T09;
  - each guarded by an `information_schema` existence check;
  - no CTEs or window functions (P-13).
- **Tests:** scripted, on `aiccradb_actsave`:
  1. Run it.
  2. `show index` shows both indexes.
  3. Run it a second time: no error, no change.
  4. `EXPLAIN` on the two lookups uses the new indexes.
  5. Run it on `marlo_actsave_nogu45`, created here if T09 has not yet created it.
- **Falsifier:** removing the existence guard makes run 2 fail with `Duplicate key name`, which is red.
- **Red run:** n/a (new file). Run the falsifier once.
- **Disqualifier:** an `EXPLAIN` on an empty or tiny copy may ignore any index; use `aiccradb_actsave`.
- **Consumers:** none.
- **Review:** `full`.
- **Done when:** runs 1–5 are recorded; the filename timestamp comes from `date` (the `marlo-migration` skill); the P-13 lock note is recorded for the release pause.
- **Skills:** `marlo-migration`.

---

### BUG-ACTIVITIES-SAVE-001-T09 — Duplicate cleanup migration

- **Status:** descoped (2026-12-14, spec closed) — was: pending · **Size:** M · **Depends on:** T08 · **Module:** marlo-web (migration)
- **Requirements covered:**
  - MIG-001, MIG-002, MIG-003, MIG-004, MIG-005, MIG-007.
  - AC-12:
    - "no group inside the MIG-004 scope has more than one active copy, and each survivor is the highest id";
    - "no active link inside the scope references an activity from another phase, except the counted exceptions";
    - "active link count per (survivor, deliverable, phase) is at most one";
    - "BUT it must NOT change any row outside the scope";
    - "AND IT MUST NOT delete any row".
  - AC-13 (idempotence, no hardcoded ids).
- **Design refs:** DD-10, §6.3 steps 0–6b, §14 rollback, P-14, OR-1
- **Scope:** `V2_6_0_<date>__CleanDuplicatedActivityCopies.sql`, implementing §6.3 steps 0 → 6a in order:
  - the scope in a temporary table;
  - the backup recorded first;
  - `UPDATE` statements only, with `modification_justification` stamped.
  - The 6b checks are written in `execution.md`, not in the migration.
- **Tests:** scripted, on `aiccradb_actsave` after T08.
  1. Capture the pre-counts: surplus copies and mismatched links in scope and out of scope, the total row counts of both tables, and a checksum of out-of-scope rows (id, is_active, activity_id).
  2. Run the migration.
  3. Run the 6b post-conditions.
     - The expected numbers on the snapshot are 2,159 copies deactivated and 15,425 links re-pointed or collapsed. Re-measure them on the copy first, because the T01 saves added rows.
  4. Confirm the out-of-scope checksum is unchanged, the total row counts are unchanged (no deletes), and the backup table rows equal the rows changed.
  5. Run it a second time: 0 rows changed.
  6. Restore from the backup on a scratch copy: the state equals pre-run.
  7. Run it on `marlo_actsave_nogu45`: no error, 0 rows changed.
- **Falsifier:**
  - Choosing `min(id)` as the survivor makes the "survivor is the highest id" check red.
  - Scoping step 6 by the activity's phase leaves about 13 K mismatched links, so 6b is red.
  - Dropping the 6a collapse makes the "at most one active link" check red.
  - Each falsifier is run on a scratch copy.
- **Red run:** the pre-counts are non-zero (the red state).
- **Disqualifier:** a post-check run on the same session before the migration's temporary tables are dropped can read stale scope; use a new connection.
- **Consumers (design §10):** `CrpActivityAction.groupRelations` and `getActivityTitleRelations`, summaries, BI, and `canBeDeleted`. Their row counts drop, and the change is recorded for the release notes.
- **Review:** `lenses` — full review plus a data-safety lens, max effort (production data).
- **Done when:** steps 1–7 are recorded with their queries; the counts are reconciled; the migration is re-measured on a fresh production-like copy if one is available (OR-1), otherwise that gap is recorded for the release pause.
- **Skills:** `marlo-migration`.

---

### BUG-ACTIVITIES-SAVE-001-T10 — End-to-end verification and docs

- **Status:** descoped (2026-12-14, spec closed) — was: pending · **Size:** M · **Depends on:** T04, T05, T06, T07 (for the pre-cleanup stage); T08, T09 (for the post-cleanup stage) · **Module:** none (verification) + docs
- **Requirements covered:**
  - AC-01, the green half, all clauses, including "AND IT MUST produce zero INSERT/UPDATE statements".
  - AC-02, AC-03 (DB level), AC-04, AC-05, AC-06, AC-07.
  - AC-08: "lower than the baseline", "grows at most linearly", "BUT a measurement whose repeated runs vary by more than the difference claimed is not evidence".
  - AC-09: the GET renders "exactly as before" (visual check at the HITL pause).
  - AC-11: the audit row and the history view.
  - Requirement IDs owned here: NF-001, NF-002 (via AC-08), NF-003 (render half of AC-09), NF-005 (via AC-11).
- **Design refs:** §12, §14, P-15
- **Scope:**
  - **Stage 1** is a fresh copy with duplicates and the new code:
    - AC-03 on real duplicates;
    - AC-01 and AC-02 on project 102077;
    - AC-04 (swap one deliverable);
    - AC-05 (delete one activity), with earlier-phase `modified` values unchanged (AC-06);
    - AC-07 through the Deliverable page.
  - **Stage 2** runs after T08 and T09, and repeats AC-01, then AC-08 three times.
    - Linearity: compare the statement counts of a project whose target phase count differs (a phase-429 save against a phase-430 save).
  - AC-11: query `auditlog` and open `?transaction=`.
  - Update `docs/specs/domain/activities/agent-context.md` (Forward Replication), and `reports/ai-context/persistence-replication-managerimpl.md` if it describes the lookup.
- **Tests:** scripted checks; no new automated test.
- **Falsifier:** running Stage 1 with T04's DAO change reverted must reproduce T01's row growth. That run is done once.
- **Red run:** T01's recorded numbers.
- **Disqualifier:** the AC-08 disqualifier (a spread wider than the claimed difference) is reported as inconclusive, never as a pass.
- **Consumers:** the doc readers of `agent-context.md`.
- **Review:** `checklist` for the records; the AC-09 visual check is **human, at the HITL pause**.
- **Done when:** every AC above has a recorded result in execution.md; the docs are updated; the HITL visual check is recorded.
- **Skills:** `marlo-verify`, `cognitive-doc-design` (docs), `marlo-commit` (commit step).

---

## 4. Dependency Graph

```text
T01 baseline ──► T02 tx spike ─────────────────────────┐
T03 helper ──► T04 lookup + save walk ─┬─► T05 delete  ├─► T07 action + DD-11 ─┐
                                       └─► T06 deliv. walks ───────────────────┤
T08 index migration ──► T09 cleanup migration ─────────────────────────────────┤
                                                                               ▼
                                                              T10 end-to-end + docs
```

- There are no cycles.
- T03 and T08 can start in parallel with T01.
- **T07 cannot start unless T02 is positive.** A negative T02 invokes the Pivot Protocol.

## 5. Testing Plan

| Layer | What | Tasks |
|---|---|---|
| Unit (JUnit 4, fakes) | Link diff; save walk (regression red → green); delete walk; deliverable-manager walks | T03, T04, T05, T06 |
| Runtime scripted (throwaway DB) | Reproduction, transaction mechanics, success/failure paths, POST statement log | T01, T02, T07 |
| Migration scripted | Index idempotence and portability; cleanup counts, scope checksum, idempotence, restore, portability | T08, T09 |
| End-to-end scripted | AC-01…AC-08, AC-11 on real data, before and after cleanup | T10 |
| Human (HITL) | AC-09 GET render; P-13 engine version and index window | T10, release pause |

Gate for every Java task: `marlo-verify`, which runs a clean recompile, the Checkstyle jar with zero delta, the hygiene checks and `mvn -q -pl marlo-web -am test`.

## 6. Operational Steps

- **Release order:** code, then the T08 and T09 migrations, all in the same release. Flyway runs T08 before T09 by filename timestamp.
- **Before release:**
  - Confirm the RDS MySQL version and `ALGORITHM=INPLACE, LOCK=NONE` support (P-13).
  - Schedule the `deliverable_activities` index in a low-traffic window.
  - Confirm a production backup from the last 24 h.
- **Release notes:** Activities and summaries counts drop in AICCRA future phases; the numbers come from T09.
- **After release:** keep the backup table for one release; a later migration drops it.

## 7. Rollback Plan

| Part | Rollback |
|---|---|
| Code | Revert the merge on `staging` and redeploy the previous artifact. With the cleanup applied and the code reverted, duplicates would re-accumulate, so roll the code back only together with a restore decision |
| Indexes | Drop them. This is harmless |
| Cleanup | One `UPDATE … JOIN` from the backup table, rehearsed at T09 step 6 |

## 8. Definition of Done

- [ ] AC-01…AC-13 each have a recorded result in `execution.md`, with AC-09 recorded as a human check.
- [ ] The Bug Mode regression test (T04) was observed red on pre-change code and is green after.
- [ ] Every falsifier listed was executed and observed red.
- [ ] `marlo-verify` is green on the final tree.
- [ ] P-6 and P-16 are settled; P-13 is settled at the release pause.
- [ ] `agent-context.md` is updated.
- [ ] Merged to `staging`, then promoted to `main` by the release pipeline.

## 9. Estimates And PR Strategy

| Task | LOC (≈) |
|---|---|
| T01, T02, T10 | 0 code (run records + ~30 doc) |
| T03 | 40 + 80 test |
| T04 | 120 + 120 test (fakes shared) |
| T05 | 30 + 50 test |
| T06 | 40 + 60 test |
| T07 | 60 |
| T08 | 40 SQL |
| T09 | 90 SQL |
| **Total** | **≈ 790**: Java 290, tests 310, SQL 130, docs 30 |

The total is above the design budget of ≈ 550, because the hand-written fakes cost more than estimated. It is **recorded here as a budget revision, not an overrun**, and `/akili-execute` trips against 790.

**Recommended: two PRs**, both merged to `staging` before the release is cut:
1. **PR 1 — Code** (T03–T07, ≈ 560). Review first: T04 (`ActivityManagerImpl`), then T07.
2. **PR 2 — Migrations** (T08–T09, ≈ 130). It links to PR 1, and its description carries T09's counts.

PR 2 must not merge without PR 1 (design §14).
