# Project Activities Save Performance And Future-Phase Duplication — Requirements

**Spec ID:** BUG-ACTIVITIES-SAVE-001
**Status:** Approved — 2026-09-29 by Kenji Tanaka
**Owner:** IBD Team — Kenji Tanaka
**Reviewers:** Tech lead, QA lead
**Last Updated:** 2026-09-29
**Depth:** Full — Bug Mode (data migration on production data + shared managers)
**Approval Mode:** gated (inherited from `proposal.md`)
**Related PRD sections:** docs/prd.md — cluster reporting (Activities section)
**Related UX/UI Design sections:** not applicable — no UI change
**Related TRD sections:** docs/trd/trd.md §3 (data model, phase replication), §5 (save pipeline)
**Companion ai-context docs:** `reports/ai-context/persistence-replication-managerimpl.md`, `reports/ai-context/save-validation-matrix.md`, `docs/specs/domain/activities/agent-context.md`
**Source:** `proposal.md` (approved 2026-09-29, Option B; R1 settled: keep the newest copy)

---

## 1. Overview

**Saving the cluster Activities section must update, not duplicate, the activity copies in later phases,
must leave unchanged deliverable links alone, and must stay fast as the project accumulates saves. The
duplicates the bug already created must be cleaned up once, safely.**

The fix keeps forward replication exactly as it is designed: current phase forward, never backward.
Only the defect in *how* the copies are found and written changes.

## 2. Problem Statement

The root cause is confirmed in `proposal.md` → *Bug Diagnosis*. Every claim below was verified at
`12e063e323` against the local snapshot `aiccradb2` (2026-05-15).

| Symptom | Evidence |
|---|---|
| A save inserts a new copy of each activity into every later phase | `ActivityMySQLDAO.java:126,138` build an unquoted `composed_id=` comparison; `composed_id=2077-23192` returns 0 rows, the quoted form returns 9 |
| Future phases fill up with active duplicates | 2,329 surplus active copies in 1,016 `(project, composed_id, phase)` groups; project 102077 has 9 → 81 active copies between phases 429 and 430 |
| Deliverable links are deactivated and re-inserted on every save | `ActivityManagerImpl.java:315–358` together with the id-based `DeliverableActivity.equals()`; `deliverable_activities` has 1,240,637 inactive rows against 222,129 active |
| Links point at another phase's activity | 16,490 active links have `id_phase` ≠ their activity's phase; all 16,490 have an active same-phase copy by `composed_id` |
| The save is slow and gets slower over time | Nested phase walks (`DeliverableActivityManagerImpl.java:56,81,140,176`), view-only loads in the POST `prepare()` (`ProjectActivitiesAction.java:302–541`), one transaction per activity. End-to-end latency: `UNVERIFIED — confirm at source before relying on it` (owner: baseline task) |

Duplicates by Global Unit and phase (active rows only, `aiccradb2`):

| Global Unit | Phases holding duplicates | Surplus rows |
|---|---|---|
| 45 (AICCRA) | Progress 2026 → AR 2030 (current and future phases) | 839 in Progress 2026; 120 in each later phase |
| 1, 11, 24 | 2019–2022 (legacy; stale `editable` flags end 2019–2020) | 169 in total, 1–27 per phase |

## 3. In-Scope Requirements

Prefix `BUG-ACTSAVE`. The *future copy* of an activity is the active row in a later phase with the same
`project_id` and `composed_id`. The *current phase* is the phase the save is made in.

### Functional

- **BUG-ACTSAVE-FN-001** — When a save replicates an activity to a later phase, the system MUST update
  that phase's existing future copy. It MUST create a copy only when that phase has none.
- **BUG-ACTSAVE-FN-002** — When a later phase holds more than one active future copy of the same
  activity, the save MUST update the newest one (the same rule as MIG-001) and MUST NOT create another.
- **BUG-ACTSAVE-FN-003** — Saving the section without any change MUST NOT insert, deactivate, or
  re-activate any `activities` or `deliverable_activities` row in any phase.
- **BUG-ACTSAVE-FN-004** — Adding a deliverable to an activity MUST add exactly one active link in the
  current phase and one in each future copy that does not already have it.
- **BUG-ACTSAVE-FN-005** — Removing a deliverable from an activity MUST deactivate that link in the
  current phase and in every future copy. The activity's other links MUST keep their row ids.
- **BUG-ACTSAVE-FN-006** — Every link written by replication MUST reference the activity copy that
  belongs to the link's own phase.
- **BUG-ACTSAVE-FN-007** — Deleting an activity in a Planning phase MUST deactivate its future copies
  and their active links.
- **BUG-ACTSAVE-FN-008** — A save MUST NOT write any row that belongs to a phase earlier than the
  current phase (Hard rule 1).
- **BUG-ACTSAVE-FN-009** — The set of target phases MUST stay what it is today: every later phase for a
  Planning save; for a Reporting save, the phase two steps ahead and every phase after it. Only the
  duplicate-versus-update behavior inside that set changes.
- **BUG-ACTSAVE-FN-010** — Linking or unlinking an activity from the Deliverable page
  (`DeliverableAction`) MUST satisfy FN-004, FN-005 and FN-006 as well, since it shares the replication.

### Non-Functional

- **BUG-ACTSAVE-NF-001** — For a save that changes nothing, the number of SQL write statements
  (INSERT/UPDATE on `activities` and `deliverable_activities`) MUST be zero.
- **BUG-ACTSAVE-NF-002** — For a save that changes one field of one activity, the number of SQL
  statements MUST grow at most linearly with the number of target phases. It MUST NOT grow with
  *phases × links × phases*. The change is measured against a recorded baseline of the same save on
  the same data.
- **BUG-ACTSAVE-NF-003** — The POST of the section MUST NOT run the loads the page only needs to render
  (deliverable lists, partner persons, missing-activity list, title catalog). The GET after the redirect
  MUST still render all of them.
- **BUG-ACTSAVE-NF-004** — A failure part-way through a section save MUST leave no partial replication:
  either all activities and their copies are written, or none are.
- **BUG-ACTSAVE-NF-005** — A successful section save MUST still write the project audit-log row with the
  activities relation. The history view (`transaction` parameter) MUST still open.

### Data / Migration

- **BUG-ACTSAVE-MIG-001** — A one-time migration MUST reduce each `(project_id, composed_id, id_phase)`
  group with more than one active activity to one active row. The row with the highest `id` survives and
  the others are deactivated.
- **BUG-ACTSAVE-MIG-002** — Before a copy is deactivated, each of its active links MUST be re-pointed to
  the surviving copy. When the survivor already has an active link to the same deliverable, the link is
  deactivated instead.
- **BUG-ACTSAVE-MIG-003** — Within the MIG-004 scope, every active link whose `id_phase` differs from its
  activity's phase MUST be re-pointed to the active activity in its own phase with the same `composed_id` (the survivor after
  MIG-001). A link for which no such activity exists MUST be left unchanged and counted in the
  verification record.
- **BUG-ACTSAVE-MIG-004** — The cleanup MUST only touch **active programmes**: Global Units that have an
  editable phase in the current calendar year or later. Within each one, it MUST only touch the latest
  editable phase and the phases after it. Every other Global Unit and every earlier phase stay untouched.
  In the snapshot that is GU 45 (and 47, 48, which have no duplicates), while GUs 1, 11 and 24, whose
  stale `editable` flags end in 2019–2020, are excluded.
- **BUG-ACTSAVE-MIG-005** — The cleanup MUST be idempotent (a second run changes zero rows), DML-only,
  free of hardcoded `global_unit_id`, phase or row ids, and it MUST respect FK order.
- **BUG-ACTSAVE-MIG-006** — A separate migration MUST add composite indexes that serve the
  future-copy lookup and the link lookup. It MUST be safe to run on a database where an equivalent index
  already exists.
- **BUG-ACTSAVE-MIG-007** — Inactive history rows MUST NOT be deleted.

## 4. Out-of-Scope

- Purging the 1.24 M inactive `deliverable_activities` rows (MIG-007).
- The `'Planing'` spelling in `phases.description` for 2028–2030.
- Changing *which* phases a Reporting save replicates to (FN-009 keeps it).
- `ProjectActivitiesValidator` running before the manual binding in `save()`. Separate bugfix.
- Duplicates and mismatched links outside the MIG-004 scope: legacy GUs 1, 11, 24 (169 surplus copies,
  2018–2022) and AICCRA phases before the latest editable one (1,065 mismatched links, 2024–2025).
- The Admin catalog (`CrpActivityAction`) and its deletion rule (module Decision Log 2026-08-28).

## 5. Personas Affected

| Persona | Effect |
|---|---|
| Cluster leader / coordinator (AICCRA) | Faster Activities save; no duplicated activities when later phases open |
| PMU / reporting users | Per-phase activity counts and summaries drop to their true values after the cleanup |
| Deliverable editors | Activity links from the Deliverable page stop multiplying across phases |
| Superadmin (`ActivitiesReplicationAction`) | Replication re-runs update copies instead of adding them |

## 6. Acceptance Criteria

### Scenario AC-01 — Second save creates nothing (the reproduction) — FN-001, FN-003, NF-001

- GIVEN a project in the open Planning phase with activities linked to deliverables, and future copies
  in every later phase
- WHEN the section is saved twice without changes
- THEN the count of active `activities` rows per phase is identical before and after the second save
- AND the set of active `deliverable_activities` ids is identical before and after
- BUT it must NOT insert any row in any phase
- AND IT MUST produce zero INSERT/UPDATE statements on the two tables for the second save

### Scenario AC-02 — Edit propagates to the existing copy — FN-001, FN-009

- GIVEN an activity with a future copy in each later phase
- WHEN its description is changed and the section is saved
- THEN each later phase's copy carries the new description
- AND each copy keeps its row id
- BUT it must NOT create a second copy in any phase

### Scenario AC-03 — Duplicates already present — FN-002

- GIVEN a later phase with three active copies of the same activity
- WHEN the activity is saved
- THEN the copy with the highest id is updated
- BUT it must NOT create a fourth copy

### Scenario AC-04 — Add and remove a deliverable — FN-004, FN-005, FN-006

- GIVEN an activity linked to deliverables D1 and D2 in the current phase and in its future copies
- WHEN D2 is removed and D3 is added, and the section is saved
- THEN D1's links keep their ids in every phase
- AND D2's links are inactive in the current phase and in every future copy
- AND D3 has exactly one active link per phase, each pointing at that phase's copy
- BUT it must NOT deactivate and re-insert D1

### Scenario AC-05 — Delete an activity — FN-007

- GIVEN an activity with future copies
- WHEN it is removed from the section and saved in a Planning phase
- THEN it and every future copy are inactive, along with their active links
- AND IT MUST NOT touch the copy in any earlier phase

### Scenario AC-06 — Past phases stay untouched — FN-008

- GIVEN activities with copies in earlier phases
- WHEN any save in this section runs
- THEN no row whose phase is earlier than the current phase changes (`modified`/`active` unchanged)

### Scenario AC-07 — Deliverable page link — FN-010

- GIVEN a deliverable in the open Planning phase
- WHEN an activity is linked to it from the Deliverable page and saved
- THEN each later phase has exactly one active link, pointing at that phase's copy of the activity
- AND a second save without changes adds no link

### Scenario AC-08 — Statement count — NF-002

- GIVEN a recorded baseline of statements for a one-field edit on a fixed project
- WHEN the same edit is saved after the fix on the same data
- THEN the statement count is lower than the baseline
- AND it grows at most linearly when the number of target phases grows
- BUT a measurement whose repeated runs vary by more than the difference claimed is not evidence

### Scenario AC-09 — POST does not load view data — NF-003

- GIVEN the section is submitted
- WHEN the POST is processed
- THEN the view-only loads are not executed
- AND the redirected GET renders deliverables, partner persons, the missing-activity notice and the title
  list exactly as before

### Scenario AC-10 — All or nothing — NF-004

- GIVEN a save whose replication fails on the third activity
- WHEN the failure propagates
- THEN no activity or link written by that save remains in the database

### Scenario AC-11 — Audit trail — NF-005

- GIVEN a successful section save
- THEN one project audit-log row with the activities relation exists for the transaction
- AND opening the page with that `transaction` shows the history

### Scenario AC-12 — Cleanup — MIG-001, MIG-002, MIG-003, MIG-004

- GIVEN a throwaway copy of the database with the duplicates described in §2
- WHEN the cleanup migration runs
- THEN no group inside the MIG-004 scope has more than one active copy, and each survivor is the highest id
- AND no active link inside the scope references an activity from another phase, except the counted
  exceptions of MIG-003 (snapshot expectation: 2,159 copies deactivated, 15,425 links re-pointed)
- AND the active link count per `(survivor, deliverable, phase)` is at most one
- BUT it must NOT change any row outside the scope: the legacy GUs 1, 11, 24 (169 surplus copies) and the
  AICCRA phases before the latest editable one (1,065 mismatched links in 2024–2025) stay as they are
- AND IT MUST NOT delete any row

### Scenario AC-13 — Idempotence and portability — MIG-005, MIG-006

- GIVEN the cleanup and index migrations have run once
- WHEN they run a second time on the same copy
- THEN zero rows change and no error is raised
- AND IT MUST run on a copy where AICCRA does not exist (no hardcoded ids)

## 7. Defect Classes And Gates

| Defect class this spec can produce | Gate that catches it | Automated? |
|---|---|---|
| Code does not compile | Clean recompile of `marlo-data` + `marlo-web` (`marlo-verify`) | Yes |
| Style violation | Checkstyle jar run, zero delta vs HEAD (`marlo-verify`) | Yes |
| Replication logic still duplicates or churns links (AC-01…AC-05, AC-07) | JUnit tests over the manager logic with hand-written in-memory fakes (the repo has JUnit 4 and no mocking library) | Yes |
| **Lookup SQL still does not match in MySQL** (the root cause itself) | **No automated harness talks to MySQL.** Substitute: agent-run check on a throwaway DB copy — run the app, save twice, count rows per phase (red on current code, green after) | No — scripted manual check |
| Past-phase write (AC-06) | Same throwaway-copy run: `modified` timestamps of earlier-phase rows unchanged | No — scripted manual check |
| Statement-count regression (AC-08) | MySQL general log or Hibernate statistics on the throwaway-copy run, three runs each | No — measured, with the disqualifier in AC-08 |
| POST still loads view data (AC-09) / render regression | Statement log of the POST + visual check of the GET at the HITL pause | No — manual |
| Partial write on failure (AC-10) | Fake-based test that throws mid-save **cannot** prove rollback (no real transaction). Substitute: inspection that one transactional boundary wraps the save + forced-failure run on the throwaway copy | No — accepted partial gap |
| Transaction wiring error on the **success** path (a begin/commit collision between the section transaction and `MARLOCustomPersistFilter`) | Throwaway-copy run with Spring transaction DEBUG logging: a normal save logs no `IllegalStateException`, `TransactionSystemException` or `CannotCreateTransactionException`, and its rows persist after the request ends | No — scripted manual check |
| Audit trail lost (AC-11) | `auditlog` row query + history page open on the throwaway copy | No — manual |
| Migration wrong survivor / FK error / non-idempotent (AC-12, AC-13) | Before/after count queries, run twice, on two throwaway copies (one AICCRA snapshot, one copy without GU 45) | No — scripted manual check |

Five classes have no automated gate: the MySQL-level lookup, rollback, success-path transaction wiring,
audit, and migration effects. For
each, the substitute is a scripted run on a throwaway copy, recorded with its queries in `execution.md`.
Those are the dominant defect classes of this spec, so the scripted runs are **required**, not optional.

## 8. Constitutional Compliance Checklist

- [x] Phase replication: forward-only preserved (FN-008, FN-009); save and delete paths covered in design.md.
- [x] Save validation: `ProjectActivitiesAction.validate()` guarded by `if (save)` + `ProjectActivitiesValidator` unchanged.
- [x] Permissions: no new action; `editProjectsStack` unchanged.
- [x] Specificity: none added.
- [x] Migrations: cleanup (DML) and indexes (DDL) ship as Flyway migrations (`marlo-migration`).
- [x] i18n: no user-facing strings added.
- [x] License header: any new Java file (tests, helpers) carries the GPL header.
- [x] Code style: Checkstyle gate.
- [x] REST: not applicable.
- [x] Audit: NF-005 keeps `HibernateAuditLogListener` integration.
- [x] Dependency floors: no dependency change.
- [ ] Branching: the spec is on `staging`; implementation should go on a feature branch from `staging` — to confirm at `/akili-execute`.

## 9. Open Questions

| # | Question | Blocks |
|---|---|---|
| OQ-1 | Production counts differ from the 2026-05-15 snapshot. A fresh copy is needed to size the cleanup and index migrations | Migration tasks (not design) |
| OQ-2 | Maintenance window for the index DDL on a ~1.4 M-row table | Release, not implementation |

## 9a. Requirement ID Index

| ID | Short name | Scenario(s) |
|---|---|---|
| FN-001 | Update existing future copy | AC-01, AC-02 |
| FN-002 | Newest copy among duplicates | AC-03 |
| FN-003 | Unchanged save writes nothing | AC-01 |
| FN-004 | Add link once per phase | AC-04 |
| FN-005 | Remove link everywhere, keep the others | AC-04 |
| FN-006 | Link points at same-phase copy | AC-04, AC-07 |
| FN-007 | Delete reaches future copies | AC-05 |
| FN-008 | No past-phase writes | AC-05, AC-06 |
| FN-009 | Target phase set unchanged | AC-02 |
| FN-010 | Deliverable page parity | AC-07 |
| NF-001 | Zero writes on unchanged save | AC-01 |
| NF-002 | Linear statement growth | AC-08 |
| NF-003 | No view loads on POST | AC-09 |
| NF-004 | All-or-nothing save | AC-10 |
| NF-005 | Audit row preserved | AC-11 |
| MIG-001 | Keep the newest copy | AC-12 |
| MIG-002 | Re-point links of removed copies | AC-12 |
| MIG-003 | Fix phase-mismatched links | AC-12 |
| MIG-004 | Closed phases untouched | AC-12 |
| MIG-005 | Idempotent, portable, DML-only | AC-13 |
| MIG-006 | Composite indexes | AC-13 |
| MIG-007 | No deletes | AC-12 |

## 10. Decision Log

- 2026-09-29 — Option B (targeted fix) approved over lookup-only and set-based rewrite — it removes the
  root cause and the cost multipliers without changing what is replicated (Kenji Tanaka).
- 2026-09-29 — Duplicate cleanup keeps the newest copy, defined as the highest `id` — replication inserts
  copies in order, so the highest id carries the latest source save (Kenji Tanaka; `id` over
  `active_since` recorded here, confirm at review).
- 2026-09-29 — Cleanup limited to active programmes (a GU with an editable phase in the current year or
  later), from its latest editable phase onward — past phases are immutable (Hard rule 1), and the legacy
  GUs carry stale `editable` flags that would otherwise pull their 2021–2022 duplicates into scope
  (Kenji Tanaka). Closure sweep: forward for "earliest open phase" (§3, §6 AC-12, §4 updated); backward:
  `proposal.md` S8 names no phase rule, so it stays accurate.
- 2026-12-14 — Spec closed. S1–S4 shipped through the A2-2614 line (`bd86841b2e`..`cbd157e794`, in `main`), as
  recorded by the 2026-12-10 reconciliation in `tasks.md`; this spec never verified that line against each FN/NF
  item. The rest (S5–S9: T05 delete walk, T06, T07 lean POST and section transaction, T08–T09 migrations, T10) is
  descoped, not delivered: nothing in `dev` or `staging` addresses it, and no screen shows its effects. The residual
  effects are recorded as open risks in `domain/activities/agent-context.md` (Kenji Tanaka).
