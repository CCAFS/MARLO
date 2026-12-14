# Project Activities Save Performance And Future-Phase Duplication — Design

**Spec ID:** BUG-ACTIVITIES-SAVE-001
**Status:** Approved — 2026-09-29 by Kenji Tanaka (Judgment Day APPROVED, 2 rounds)
**Owner:** IBD Team — Kenji Tanaka
**Last Updated:** 2026-09-29
**Depth:** Full — Bug Mode
**Implements requirements:** FN-001…FN-010, NF-001…NF-005, MIG-001…MIG-007 (all of `requirements.md` §3)
**Touches modules:** marlo-data, marlo-web
**Verified at:** `7a75da236a` (code; round-1 fixes checked at `ceae5507a4`) · `aiccradb2` snapshot of 2026-05-15 (data) · local MySQL 8.0.43

---

## 1. Architecture Summary

**The fix keeps MARLO's recursive ManagerImpl replication. It corrects three things: the lookup that
finds a future copy, the rule that decides which deliverable links changed, and the nesting that made
each phase trigger its own replication walk.** No new layer, no new entity, no UI change.

```text
POST {crp}/activities
  └─ ProjectActivitiesAction.prepare()      ── POST: load project + permission only (DD-7)
  └─ validate()  → ProjectActivitiesValidator (unchanged)
  └─ save()  → ONE call: ActivityManager.saveSectionActivities(...)   @Transactional, rollbackFor Exception (DD-11)
       ├─ per removed activity → deleteActivity ── row + own links, then walk: fixed lookup,
       │                                           deactivate copy + its links (DD-5)
       └─ per submitted activity → saveActivity
             ├─ current phase: save row, reconcile links by deliverable id (DD-2) via DAO
             └─ walk each target phase ONCE (DD-3):
                   find copy by composed_id, bound + newest first (DD-1)
                   update or create copy; reconcile its links via DAO (no second walk)
  exception → leaves saveSectionActivities (whole section rolled back, DD-11) → propagates out of
              the action → Struts global exception-mapping → UnhandledExceptionAction, which logs it
              and sends the exception email (DD-8; corrected 2026-09-29 per T02)

Deliverable page → DeliverableActivityManager.save/delete ── walk resolves each phase's copy by
                                                              composed_id before looking up links (DD-4)
```

## 2. Module Footprint

### marlo-data

- Modified: `data/dao/mysql/ActivityMySQLDAO.java` — the two `composed_id` lookups (DD-1)
- Modified: `data/manager/ActivityManager.java` + `data/manager/impl/ActivityManagerImpl.java` — new
  section-level method `saveSectionActivities` (DD-11); `saveActivity`, `saveActvityPhase`,
  `saveCurrentPhaseDeliverables`, `deleteActivity`, `deletActivityPhase` (DD-2, DD-3, DD-5, DD-6)
- Modified: `data/manager/impl/DeliverableActivityManagerImpl.java` — `saveDeliverableActivityPhase`,
  `deleteDeliverableActivityPhase` (DD-4)
- New: a package-level pure helper that computes the link difference (keep / deactivate / add) from the
  existing links and the desired deliverable ids (DD-2). Name settled at T03; it has no Hibernate dependency.

### marlo-web

- Modified: `action/projects/ProjectActivitiesAction.java` — `prepare()` POST branch; `save()` builds the
  delete and save lists and calls `saveSectionActivities` once; exception handling (DD-7, DD-8, DD-11)
- New: `database/migrations/V2_6_0_<YYYYMMDD>_<HHMM>__AddActivityReplicationIndexes.sql` (DD-9)
- New: `database/migrations/V2_6_0_<YYYYMMDD>_<HHMM>__CleanDuplicatedActivityCopies.sql` (DD-10)
- New tests under `src/test/java/org/cgiar/ccafs/marlo/data/manager/impl/`. They live in `marlo-web`
  because `marlo-data` has no test tree (see P-12), which means they need `-am`.

### Docs

- Modified: `docs/specs/domain/activities/agent-context.md` — Forward Replication section.
- Modified: `reports/ai-context/persistence-replication-managerimpl.md` — only if it describes the
  lookup (check at T10).

## 3. Data Model Changes

- **No entity, column, or FK changes.**
- **Backup table (DD-9):** created by the same DDL migration, empty, for DD-10's rollback record.
- **Indexes (DD-9):** `activities (project_id, composed_id, id_phase, is_active)` and
  `deliverable_activities (activity_id, deliverable_id, id_phase, is_active)`. Each is created only
  when no index with that name exists, checked in `information_schema.statistics`. No migration in the
  repo does this yet, so the pattern is new (P-10).
- **Data cleanup (DD-10):** one DML migration, described in §6.3.

## 4. API / Action Surface

Not applicable. The route `{crp}/activities` (`struts-projects.xml:948`, `editProjectsStack`) and its
results are unchanged.

## 5. Frontend Composition

Not applicable. There is no FTL, JS, or CSS change. The GET render must stay identical (AC-09),
verified visually at the HITL pause.

## 6. Persistence & Phase Replication Plan

Pattern: the standard ManagerImpl recursive replication (`reports/ai-context/persistence-replication-managerimpl.md`),
kept exactly as it is. What changes is correctness inside each step.

### 6.1 Save flow (`ActivityManagerImpl.saveActivity`)

1. Persist the current-phase row. Assign `composed_id` when it is empty (unchanged).
2. Reconcile the current phase's links against the submitted deliverable ids (DD-2), writing through
   `DeliverableActivityDAO`:
   - A deliverable already linked stays untouched and keeps its id.
   - A link to a deliverable that is no longer submitted is deactivated.
   - A newly submitted deliverable gets a new link.
3. Choose the target phases exactly as today (FN-009):
   - Planning → `next` and every phase after it.
   - Reporting → `next.next` and every phase after it.
4. For each target phase, **once**:
   - Find the copy with the fixed lookup (DD-1), newest first.
   - If it exists, copy the fields onto it (`cloneActivity`). If not, create it.
   - Reconcile that copy's links by deliverable id (DD-2). Each link is written with that phase and
     that copy (FN-006).
   - **No call into `DeliverableActivityManager` from inside the walk** (DD-3).
5. Never write to a phase earlier than the current one. The walk only moves forward through `next`
   (FN-008).

### 6.2 Delete flow

- **`ActivityManagerImpl.deleteActivity`** deactivates the row **and its own active links in the current
  phase** — new behavior, today only the row is deactivated (`ActivityMySQLDAO.deleteActivity:42-47`;
  open TODO at `ProjectActivitiesAction.java:145`) (DD-5).
  - In a Planning phase, it walks every later phase with the fixed lookup, deactivating each copy and
    each copy's active links (FN-007).
  - The Reporting delete walk stays commented out, as it is today. Parity with save is **not** extended
    here: this is out of scope and recorded as risk OR-4.
- **`DeliverableActivityManagerImpl`** save and delete walks (used by `DeliverableAction` and
  `ActivitiesReplicationAction` through `ActivityManager`):
  - In each later phase, first resolve **that phase's copy** of the link's activity by `composed_id`
    (fixed lookup).
  - Then look up or deactivate the link by (deliverable, that copy's id, phase).
  - When no copy exists in that phase, skip the phase instead of falling back to the source-phase
    activity (DD-4).

### 6.3 Cleanup migration (MIG-001…MIG-005, MIG-007)

**Scope set.**
- Active programmes are the Global Units that have a phase with `editable = 1` and
  `year >= YEAR(CURDATE())`.
- For each of them, the phases in scope are its latest editable phase (ordered by `year`, then
  `start_date`, then `id`, per the module's phase-semantics rule) and every phase after it.
- The set is computed into a temporary table, so the steps below share one definition.

**Steps, in FK-safe order.** Every step is an `UPDATE … SET is_active = 0` or an `activity_id`
re-point. None is a `DELETE`.

0. **Backup.** Record every row steps 2–6 will change into the backup table (DD-9), skipping rows that
   are already recorded, so a re-run adds nothing.
1. **Survivors.** For every in-scope `(project_id, composed_id, id_phase)` group with more than one
   active row, the survivor is the row with the highest `id`.
2. **Re-point links from losers to the survivor.** This applies to every active link of a non-survivor
   copy, except when the survivor already holds an active link to the same deliverable in that phase.
3. **Deactivate the links step 2 skipped**: the duplicates of a link the survivor already has.
4. **Collapse the survivor's duplicate links.** Keep the highest id for each
   `(activity, deliverable, phase)` and deactivate the rest.
5. **Deactivate the non-survivor copies.**
6. **Re-point phase-mismatched links.** A link is in scope when **the link's own `id_phase`** is in the
   scope set. Where its activity lives does not matter, because the activity is usually an older copy in
   an out-of-scope phase. That rule reproduces the 15,425 of AC-12; scoping by the activity's phase
   would give 1,941. Each such active link whose phase differs from its activity's phase moves to the
   active copy with the same `composed_id` in the link's phase, which after step 5 is the survivor.
   Links with no such copy are left as they are.
6a. **Collapse again.** Apply step 4 to every `(activity, deliverable, phase)` triple that step 6 wrote
   into: keep the highest id and deactivate the rest.
6b. **Post-condition check** (verification query, run after 6a, not only after step 4): within the scope,
   zero triples with more than one active link, zero active links on an inactive copy, and zero
   in-scope mismatched links that have a same-phase copy.
7. The verification queries (counts before and after, and the mismatches left without a copy) live in
   the task's run record, not in the migration.

**Idempotence.** A second run finds no group with more than one row and no mismatched link that has a
copy, so every `UPDATE` matches zero rows. The migration uses no ids, no `global_unit_id` literal and no
dates, and it works on a database without AICCRA (MIG-005, AC-13).

**Audit columns.** Plain SQL skips `HibernateAuditLogListener`. The migration stamps `modification_justification` on
every row it changes, naming this spec. Both tables have the column (P-11).

## 7. Validation & Save Pipeline

- Interceptor stack `editProjectsStack`, unchanged.
- `validate()` stays guarded by `if (save)` and calls `ProjectActivitiesValidator`. The validator is
  not modified; the bug where it runs before binding is out of scope.
- **Change (DD-11 + DD-8):** `save()` calls a single transactional manager method for all the section's
  deletes and saves. It stops catching and logging failures of that call, so a failure rolls back the
  Spring-managed section transaction. The exception then leaves the action and is caught by the Struts
  global `exception-mapping` (`struts.xml:540-546`), which routes it to `UnhandledExceptionAction`: that
  action logs "There was an unexpected exception" and, on AICCRA (`isAiccra()`), sends the exception
  email (`UnhandledExceptionAction.java:54-66`). The exception never reaches `MARLOCustomPersistFilter`
  as an uncaught `Throwable`, so the filter's rollback branch (`:136–147`) does not take part and the
  filter commits normally at the end of the request, with nothing left to commit from the section
  (observed in T02 run (c)). The filter's rollback would not protect the section anyway, because each
  `@Transactional` manager call commits by itself (P-7, refuted). *Corrected 2026-09-29 per T02; the
  earlier text said the exception reached the filter.* The narrow parse-level catches in the manual binding stay where they are.
- The project audit row (`projectManager.saveProject`, `ProjectActivitiesAction.java:789`) runs after the
  section transaction, in its own call, unchanged. If it fails, the section data is already committed,
  which is the same exposure the page has today. Recorded as OR-6.

## 8. Permissions & Edit Gates

Unchanged. `hasPermission("canEdit")` in `save()` and `PROJECT_ACTIVITIES_BASE_PERMISSION` in `prepare()`.
`prepare()` keeps loading the project and setting the base permission on POST.

## 9. Specificity / Feature-Flag Strategy

Not applicable. The fix ships unconditionally. It is a correctness fix, and a flag would keep the
duplicate-producing path alive.

## 10. Integration Points

Not applicable. There is no external system.
- **Internal readers of the changed data:** summaries, BI, the Admin popup (`getActivityTitleRelations`
  groups by `composed_id`) and `canBeDeleted`. They read fewer rows after the cleanup, and their queries
  are unchanged (consumer rows P-8, P-9).

## 11. Observability

- The existing `logger.info` calls in `prepare()` stay.
- `saveActivity` logs one debug line per target phase with the result: updated, created or skipped.
- A propagated failure is logged by `UnhandledExceptionAction` ("There was an unexpected exception", without the request description) and, on AICCRA, emailed. *Corrected 2026-09-29 per T02.*
- No new metric. The statement count is measured once, at T01 and T10.

## 12. Performance & Scalability

| Cost driver today | After |
|---|---|
| Lookup misses, so an INSERT per future phase per activity per save | Update in place; zero writes when nothing changed (NF-001) |
| All links deactivated and re-inserted per phase | Only real changes are written (NF-001) |
| Link save/delete walk nested inside the activity walk (phases²) | One walk (NF-002) |
| Link lookups filter `deliverable_activities` (1,462,766 rows) and copy lookups filter `activities` (36,542 rows), both through single-column indexes | Composite indexes (DD-9) |
| POST runs the GET loads, then discards them | Skipped on POST (NF-003) |

- **Target:** the statement count of a one-field edit grows linearly with the number of target phases,
  and it is below the T01 baseline.
- **Latency:** no absolute latency target is set, because no baseline exists yet (P-6).

## 13. Security Considerations

- **DD-1 removes a string-concatenated HQL value.** It reduces injection surface, although
  `composed_id` is server-generated.
- There is no new input, permission, or sensitive data.

## 14. Backwards Compatibility & Rollout

1. The code change and the two migrations ship in the same release. Order: indexes first, then the
   cleanup.
   - If the cleanup ran without the code fix, the next save would recreate duplicates.
   - If the code fix ran without the cleanup, FN-002 keeps saves correct (newest copy updated), but the
     duplicates stay visible. So the code must not ship without the cleanup, and the cleanup must not
     ship without the code.
2. **Index DDL.** The `deliverable_activities` index is built on about 1.46 M rows, so run it in a
   low-traffic window and check `ALGORITHM=INPLACE, LOCK=NONE` support on the production RDS engine
   (P-13). The `activities` index is built on about 36.5 K rows and needs no window.
3. **Rollback.**
   - Code: revert the commit.
   - Indexes: drop them, which is harmless.
   - Cleanup: it only deactivates and re-points rows. It first records every row it will change (table,
     id, old `activity_id`, old `is_active`) in a backup table. The rows can then be restored with one
     `UPDATE … JOIN`. The backup table is **created by the DDL migration (DD-9)**, so the cleanup stays
     DML-only (MIG-005). It is kept for one release and dropped by a later migration.

## 15. Decision Records

| DD | Decision | Satisfies | Alternatives rejected |
|---|---|---|---|
| **DD-1** | Bind `composed_id` as a named HQL parameter in both lookups, ordered by `id` descending, so the first element is the newest copy. Precedent: `ActivityTitleMySQLDAO.java:102` | FN-001, FN-002 | Quoting the concatenation (still string-built HQL) |
| **DD-2** | Reconcile links by deliverable id with a pure helper: existing active links + desired deliverable ids → keep / deactivate / add. Entity `equals()` is not used | FN-003, FN-004, FN-005 | Changing `DeliverableActivity.equals()` (shared by every Set of that entity; audit relation comparison would change) |
| **DD-3** | Inside the activity walk, write links through `DeliverableActivityDAO` directly, never through `DeliverableActivityManager` save/delete, which walk again | NF-002, FN-006 | Keeping the manager calls and de-duplicating afterwards |
| **DD-4** | `DeliverableActivityManagerImpl` walks resolve each phase's activity copy by `composed_id` first. With no copy in that phase, the phase is skipped | FN-006, FN-010 | Keeping the fallback to the source activity (it is what produced the 16,490 mismatches) |
| **DD-5** | `deleteActivity` deactivates the current-phase row **and its own active links**. `deletActivityPhase` uses the fixed lookup and deactivates each future copy and that copy's active links | FN-007, FN-008 | Leaving the links active (the views filter them by `activity.isActive()`, but the rows would stay wrong) |
| **DD-6** | The Reporting branch passes `resultActivity` (the saved entity, with `composed_id` set) into the walk instead of the raw `activity` parameter, the same as the Planning branch. Today the two branches only behave the same because `ActivityMySQLDAO.save` returns the same instance it was given (`activity == resultActivity`); DD-6 removes the dependence on that aliasing. Target phases are unchanged | FN-009 | Disabling the branch (behavior change, non-goal) |
| **DD-7** | `prepare()` on POST loads only the project, the permission and what `save()` and the validator need. The GET-only loads (deliverable list, partner persons, titles, missing-activity list, deliverables per activity) are skipped | NF-003 | Lazy getters (touch the FTL contract) |
| **DD-8** | Remove the catch-and-continue around the section persistence call in `save()`, so a failure leaves the DD-11 boundary as an exception and reaches the Struts global exception-mapping (`UnhandledExceptionAction`: log + exception email) — *corrected 2026-09-29 per T02; it does not reach the filter's error handling* | NF-004 | Keeping the catch (the page would report "saved" after a rolled-back section) |
| **DD-11** | One section-level manager method, `@Transactional(rollbackFor = Exception.class)`, that runs every delete and every save of the submitted section. Inside it, `deleteActivity` / `saveActivity` are **plain same-instance calls** (`this.…`), never calls through the injected `ActivityManager` proxy. So the section has exactly one Spring transaction boundary, and the all-or-nothing guarantee comes from that outer boundary alone, not from the propagation settings of the inner methods. (A proxied call would also join the outer transaction, since `saveActivity` / `deleteActivity` use REQUIRED propagation and marlo-data has no `REQUIRES_NEW` / `NESTED`; the same-instance form is kept so the guarantee does not depend on that. *Rationale corrected 2026-09-29 per T02.*) This reinstates proposal S6. **Conditional on P-16:** the mechanics are settled at runtime by T02 before any code is written; if T02 shows the outer boundary cannot be all-or-nothing, the Pivot Protocol applies | NF-004, AC-10 | Relying on `MARLOCustomPersistFilter` (refuted: each `@Transactional` call commits on its own, P-7); restoring `current_session_context_class=thread` and rewriting the filter (request-wide change, far outside this bug) |
| **DD-9** | Separate DDL migration for two composite indexes and the cleanup's backup table, each guarded by an `information_schema` existence check | MIG-006, NF-002 | Folding the indexes into the cleanup migration (mixes DDL and DML, and a DDL failure would half-apply it) |
| **DD-10** | DML cleanup with a computed scope, survivor = highest id, links re-pointed before copies are deactivated, a backup table of the changed ids, no deletes | MIG-001…MIG-005, MIG-007 | A Java-side repair action (not versioned, not repeatable per environment) |

### Reversion challenges (Step 2.3)

Question asked of each: *what does removing this break?*

- **DD-8 removes the swallowed exceptions.**
  - Breakage found: a failure that used to let the other activities save, with a "saved" message, now
    ends in an error page and saves nothing.
  - Addressed: this is the intended NF-004 behavior (with DD-11 the rollback covers the whole section). The only realistic thrower, the partner-person
    lookup, keeps its own catch (`getValidPartnerPerson`), so a bad partner id does not abort the save.
    T07 records the check.
- **DD-7 removes the loads on POST.**
  - Breakage checked: the `input` result renders the FTL straight from the POST.
  - Not a regression: `prepare()` already replaces those lists with empty ones on POST
    (`ProjectActivitiesAction.java:524–540`), so the input render already lacks them today.
  - The validator reads `project.getCurrentDeliverables(...)` from the DB-loaded project, which is still
    loaded.
- **DD-3 removes the replication in the manager calls.**
  - Breakage checked: the walk already visits every target phase that the manager walk visited.
  - The manager walk only re-entered phases the outer walk also reaches, with one exception: the
    `'Planing'` phases (2028+) stopped the manager walk's own root check but not the outer walk (P-4).
    The phase coverage therefore stays the same or grows to what the outer walk already does for
    activities.
- **DD-4 removes the fallback to the source activity.**
  - Breakage checked: a link in a phase where the activity has no copy is no longer created.
  - Correct: a link whose activity lives in another phase is exactly the corruption being fixed.

## 16. Premise Ledger

**Count:** 16 premises — 13 verified (P-7 verified as **refuted**, which is why DD-11 exists), 3 `UNVERIFIED` (High: 1, Low: 2).
**Blast-radius triggers fired:** `live-path` (the design names a user action), `shared-state`
(`DeliverableActivityManagerImpl` is shared by several callers), and `consumer` (stored rows change
shape through the cleanup).

| # | Claim | Class | Citation (as run) | Verified at | If false | Settled by |
|---|---|---|---|---|---|---|
| P-1 | The unquoted lookup never matches: MySQL evaluates `composed_id=2077-23192` arithmetically | existence | SQL on `aiccradb2`: `…composed_id=2077-23192 and id_phase=430 and project_id=102077 and is_active=1` → 0 rows; `…='2077-23192'…` → 9 | `7a75da236a` | DD-1 is moot and the root cause reopens (High) | — |
| P-2 | The section save reaches the lookup | live-path | `struts-projects.xml:948` → `ProjectActivitiesAction.save():746` → `saveActivitiesNewData()` → `activityManager.saveActivity` `:872` → `ActivityManagerImpl.saveActivity:239` → branch `PLANNING` `:251` (phase 429 `description='Planning'`) → `saveActvityPhase:274` → `:277` → `ActivityMySQLDAO:138` | `7a75da236a` | The fix misses the reported path (High) | — |
| P-3 | Not fixed on any branch | existence | `git log --all --since=2025-01-01 -- ActivityMySQLDAO.java ActivityManagerImpl.java DeliverableActivityManagerImpl.java` → no change to `:126`/`:138` after `622916c3d0` (2025-08-08); `git grep "composed_id='\|composed_id=:"` over all refs → 0 hits | `7a75da236a` | Spec unnecessary (High) | — |
| P-4 | Phases 2028–2030 of GU 45 have `description='Planing'`, so root checks for `PLANNING` fail there, while `saveActvityPhase` recursion follows `getNext()` regardless | data-env | `select id,name,year,description,next_phase from phases where global_unit_id=45` → 435–442 `Planing`; recursion `ActivityManagerImpl.java:305–307` (`if (phase.getNext() != null)`) | `7a75da236a` | DD-3's phase-coverage argument changes (Low) | — |
| P-5 | The request already runs in one Hibernate transaction that is rolled back on any propagated Throwable. *T02 note 2026-09-29: on this path an action exception is absorbed by the Struts global exception-mapping first, so the filter's rollback branch is not reached (the filter commits); DD-11, not the filter, provides NF-004* | location | `MARLOCustomPersistFilter.java:115` `beginTransaction`, `:122` `commit`, `:136–147` rollback | `7a75da236a` | DD-8 must add its own transactional boundary (High) | — |
| P-6 | End-to-end save latency today | data-env | `UNVERIFIED — confirm at source before relying on it` | — | NF-002 target and the budget change (Low) | T01 baseline run, three repetitions |
| P-7 | ~~Spring `@Transactional` on the manager methods joins the filter's transaction~~ **Refuted:** each `@Transactional` manager call is committed by `HibernateTransactionManager` on return. The session is bound by `OpenSessionInViewFilter` (`web.xml:28-36`), while `MARLOCustomPersistFilter` begins its transaction through the raw Hibernate API (`MARLOCustomPersistFilter.java:115`), which Spring does not track; `HibernateTransactionManager` is wired with `@EnableTransactionManagement` (`MarloDatabaseConfiguration.java:44`). Found by both Judgment Day judges from the spring-orm 5.3.39 sources; not yet executed | other | `web.xml:28-36`; `MARLOCustomPersistFilter.java:115`; `MarloDatabaseConfiguration.java:44`; `WebAppInitializer.java:76` (filter registration) | `ceae5507a4` | Already acted on: DD-11. A runtime check still confirms it (T07 forced failure) (High) | — |
| P-8 | Siblings sharing the replication state: `ActivityManagerImpl.deletActivityPhase:124/128` (same lookup); `DeliverableActivityManagerImpl.saveDeliverableActivityPhase:172-174,186` (source-id lookup + fallback); `DeliverableActivityManagerImpl.deleteDeliverableActivityPhase:81` (source-id lookup). Other entities' `composed_id` lookups are not concatenated this way | shared-state | `grep -rn 'composed_id\s*=\s*"\s*+' marlo-data/src/main/java` → only `ActivityMySQLDAO.java:126,138`; the `DeliverableActivityManagerImpl` lines read directly | `7a75da236a` | Scope misses a sibling (High) | — |
| P-9 | Consumers of the changed managers and lookups: `DeliverableAction` (`deliverableActivityManager.save/deleteDeliverableActivity`, `:3857,:3887`); `ActivitiesReplicationAction:111` (`saveActivity`, passes existing links with ids); `ProjectInfoManagerImpl:256` (`copyActivity`); `ProjectActivitiesAction:131,147,872`. Lookup callers: only `ActivityManagerImpl` and `DeliverableActivityManagerImpl` | consumer | `grep -rn "deliverableActivityManager\.\(save\|delete\)DeliverableActivity\|activityManager\.\(saveActivity\|deleteActivity\|copyActivity\)\|getActivitiesByComposedID" marlo-web/src/main/java marlo-data/src/main/java` | `7a75da236a` | A caller breaks unnoticed (High) | — |
| P-10 | No existing migration guards `CREATE INDEX` with an `information_schema` check | existence | `grep -l "information_schema.statistics\|INFORMATION_SCHEMA.STATISTICS" marlo-web/src/main/resources/database/migrations/*.sql` → 0 files | `7a75da236a` | DD-9 reuses the existing pattern instead (Low) | — |
| P-11 | `activities` and `deliverable_activities` both carry `modification_justification` and `modified_by`, which the cleanup can stamp | data-env | `information_schema.columns` for both tables in `aiccradb2` → `created_by, active_since, modified_by, modification_justification` on each | `7a75da236a` | §6.3 audit-column step is dropped (Low) | — |
| P-12 | Tests for `marlo-data` classes live in `marlo-web/src/test` (precedent `UserMySQLDAOEmailNormalizationTest`), run with JUnit 4, and there is no mocking library | location | `ls marlo-data/src/test/java` → only `org`, no manager tests; `grep -rh "^import" marlo-web/src/test/java \| grep -i mock` → 0 | `7a75da236a` | T03/T04 test placement changes (Low) | — |
| P-13 | Production is MySQL on AWS RDS. Its exact engine version, and so its support for online index DDL and window functions, is unknown | data-env | `docs/infrastructure.md:85` (RDS MySQL); the version is `UNVERIFIED — confirm at source before relying on it` | — | DD-10 must avoid window functions/CTEs, and the DD-9 lock plan changes (Low) | T08/T09 are written without CTEs and window functions; the version is asked at the HITL release pause (owner: Kenji Tanaka) |
| P-15 | The audit listener is registered on the SessionFactory, so link writes that go straight through `DeliverableActivityDAO` (DD-2/DD-3) are still observed. The listener writes its audit rows at transaction completion | location | `MyIntegrator.java:44-52` (instantiation `:44`, listener registration `:47-52`); `META-INF/services/org.hibernate.integrator.spi.Integrator` lists `MyIntegrator`; `HibernateAuditLogListener.java:82-83` (`PostInsert/PostUpdate/PostDelete/Flush` listener); `:196` `doBeforeTransactionCompletion` | `ceae5507a4` | AC-11 needs a manager-level audit call (Low) | — |
| P-16 | The transaction mechanics on this request path. Static reading of Hibernate 5.6.15 (`TransactionImpl.begin()`, `:61-82`) says a second `begin()` on the filter's active non-JTA transaction throws `IllegalStateException`. Yet `@Transactional` manager saves on this path commit successfully in production, as the accumulated rows show (P-1 data). Neither judge could resolve that contradiction from source. What DD-11 depends on: (a) the first `@Transactional` call begins without throwing, (b) a failure inside it rolls back everything it wrote, and (c) the filter's end-of-request `commit()` does not throw afterwards | other | `UNVERIFIED — confirm at source before relying on it` | — | DD-11 does not deliver NF-004, and the Pivot Protocol applies (High) | **T02 runtime spike** on the throwaway copy, before any code: DEBUG logging for `org.springframework.orm.hibernate5` and `org.springframework.transaction` during (1) a normal save and (2) a forced failure inside a `@Transactional` call; record the begin/commit/rollback sequence and which rows survive. **Leader note 2026-09-29: VERIFIED by T02** — run (c), one outer `@Transactional` with same-instance calls, rolled back all 14 inserted rows (AUTO_INCREMENT 42231 vs MAX(id) 42216, zero survivors), no transaction exception, the filter commit did not throw. Caveat: a failure reaches `UnhandledExceptionAction` via the Struts global exception-mapping, not `MARLOCustomPersistFilter` (see execution.md §T02 forward pointers) |
| P-14 | In the snapshot, the cleanup scope covers GU 45 only: 2,159 surplus copies and 15,425 mismatched links. GUs 1/11/24 are excluded by the active-programme rule | data-env | Scope query on `aiccradb2` (latest editable phase per GU; GUs with an editable phase in year ≥ 2026 = 45, 47, 48) → the counts above; `editable=1` rows per GU listed | `7a75da236a` | AC-12 expected counts change (Low) | — |

**Hand-off.**
- P-9 is copied into the `Consumers` field of T04 and T06.
- P-6 is settled by T01, P-16 by the T02 spike (it gates T07), and P-13 by T08/T09 plus the release pause.
- P-7 is refuted. T07 re-runs the P-16 checks against the implemented DD-11, on both the success path and the failure path.

## 17. Budget (tripwire for `/akili-execute`)

| Measure | Estimate |
|---|---|
| Tasks | 10: T01 baseline, **T02 transaction spike (P-16)**, T03 link helper, T04 lookup fix + save walk, T05 delete walk, T06 deliverable-manager walks, T07 action + DD-11, T08 index migration, T09 cleanup migration, T10 end-to-end verification |
| LOC | ≈ 790 (Java ≈ 290, tests ≈ 310, SQL ≈ 130, docs ≈ 30) — revised at tasks decomposition from ≈ 550; the hand-written test fakes cost more than estimated |
| Review rounds | ≈ 2 on T04, T06 and T09; 1 elsewhere, about 14 in total |

The estimate matches the Full depth. At ≈ 790 LOC it goes above the ~400 LOC single-PR threshold, so
see the PR strategy in `tasks.md`.

## 18. Open Risks

| # | Risk | Mitigation |
|---|---|---|
| OR-1 | Production counts differ from the snapshot | T09 re-measures on a fresh copy before the release |
| OR-2 | Index DDL locks a large table | Low-traffic window; P-13 |
| OR-3 | `DeliverableAction` behavior changes through DD-4 | AC-07 run; P-9 consumer list |
| OR-4 | The Reporting delete walk stays disabled while the Reporting save walk is live, a pre-existing asymmetry | Recorded, not changed (FN-009 keeps the target set) |
| OR-5 | An edit made directly on an older duplicate copy is lost by the cleanup | Accepted in the proposal's R1; backup table allows restore |
| OR-6 | The project audit row is written after the section commits, in a separate call, so a failure there leaves the section saved without its audit row | Same exposure as today; AC-11 checks the row on the success path |
