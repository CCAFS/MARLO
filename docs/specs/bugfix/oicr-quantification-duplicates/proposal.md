# Proposal — OICR quantifications are duplicated in later phases on every save

> **Answer first.** Saving an OICR adds another copy of every quantification to each later phase. The cause is a
> `Long` compared with `==` in the forward replication. Two more filters block the match in the same way, and the
> replica drops the quantification type. The local copy of the data holds 18,201 surplus rows (80% of the table)
> across 100 OICRs. Fix the matching in the manager, replicate an edit by its previous values, and clean up the
> stored duplicates with a safe migration.

## 1. Document Control

| Field | Value |
|---|---|
| Spec Path | `bugfix/oicr-quantification-duplicates` |
| Slug | `oicr-quantification-duplicates` — derived from the free-text argument (`fix-oicr-quantification-duplicates`); `bugfix/` taxonomy chosen because the request is a bug |
| Type | **Bug** |
| Deliverable | software |
| Jira | A2-2841 (parent epic A2-2054 "Bugs 2026") |
| Branch | `A2-2840-Fix-read-only-OICR-Alliance-tab`, worktree `MARLO-A2-2840`. The owner chose to keep this work on the A2-2840 branch, the same QA cycle |
| Base | `b5c2bf87dc` |
| Stack (detected) | Java 17 / Maven (`marlo-parent/pom.xml`) → `error-handling-patterns`, `marlo-verify`, `marlo-migration`, `marlo-commit`; Struts 2 + Hibernate + FreeMarker → no packaged skill |
| Approval Mode | `pre-approved (Kenji Tanaka, 2026-12-16)` — mandate: "analiza el problema con akili y aplica las correcciones correspondientes, hazlo en esta misma rama". Routine gates auto-pass; the destructive data cleanup and the HALT / Pivot / FATAL_FAIL / PRODUCT_BUG gates still stop for the owner |
| Requirement source | Jira A2-2841 description (written by the owner) plus the live reproduction recorded below; no visual source |
| Source questions | skipped — supplied by the brief (pre-approved mode) |
| Author | Claude (T1) for Kenji Tanaka |
| Date | 2026-12-16 |

## 2. Intent

After a save, each later phase holds the same quantifications as the saved phase, with no duplicates. Saving twice
without changes adds no rows. The duplicates already stored are removed, keeping one row per distinct value.

## 3. Problem / Current Behavior

- Every OICR save calls the forward replication for **every** quantification, changed or not
  (`ProjectExpectedStudiesAction.java:2371` → `saveQuantifications` `:4102` → `saveProjectExpectedStudyQuantification`
  `:4145` and `:4171`).
- The replication looks for the same row in each later phase and, when it finds none, adds one
  (`ProjectExpectedStudyQuantificationManagerImpl.java:139-192`). The lookup fails for most real rows, so a row is added
  on every save (see §9).
- One save of OICR 3577 in phase 429 with no change added 54 rows to each of phases 430–443: 756 rows (Jira A2-2841,
  local copy 2026-12-11; reproduced again on a throwaway copy on 2026-12-16, +756 rows). OICR 3600, whose value is 44,
  replaced its rows instead of adding them on the same test.
- Local copy `aiccradb`, measured 2026-12-16: 22,748 rows; 2,371 duplicate groups holding **18,201 surplus rows**
  across **100 OICRs**. OICR 3577 holds 54 rows for 6 distinct values in every phase from 427 to 443.
- The replica never copies `quantification_type_id` (`ProjectExpectedStudyQuantificationManagerImpl.java:160-188` set
  number, comments, target unit and type only). 22,650 of 22,748 rows have it null; for OICR 3577 the 2 rows of phase
  425 carry it and all 918 rows of phases 427–443 do not.
- Production runs the same code: the comparison line is identical on every remote branch, `main` included (§9,
  *Already fixed?*). Production data itself was not queried — `UNVERIFIED — confirm at source before relying on it`
  (owner: Kenji, on the production read replica).

## 4. Proposed Outcome

| # | Behavior after the fix |
|---|---|
| O1 | Saving an OICR without changes leaves the row count of every phase unchanged |
| O2 | Each later phase holds exactly the saved phase's quantification values, once each |
| O3 | Editing a value in phase P replaces that value in the later phases; the old value does not survive |
| O4 | Deleting a quantification in phase P removes it from the later phases, including rows with empty comments, number 0 or no quantification kind (`typeQuantification`) |
| O5 | A replicated row keeps the quantification type of its source |
| O6 | The stored duplicates are removed by a migration that keeps one row per distinct value per OICR and phase, is idempotent and safe on any database |

## 5. Scope

- `ProjectExpectedStudyQuantificationManagerImpl`: null-safe value matching in the save and delete replication, no
  exclusion of number 0 or null type, copy `quantificationType` into the replica.
- `ProjectExpectedStudyQuantificationManager` + `ProjectExpectedStudiesAction.saveQuantifications`: replicate an edit
  by the row's previous values (old value removed forward, new value added).
- One Flyway migration that deletes the stored duplicates.
- A regression test, red before the fix and green after (Bug Mode).
- `reports/ai-context/persistence-replication-managerimpl.md` if the replication contract text changes.

## 6. Non-Goals

- Backfilling the null `quantification_type_id` of rows already stored. Which type a replicated row should have is
  not derivable safely for every row; it is an open question (Q3).
- The latent `Boolean ==` comparison in `ProjectExpectedStudySdgAllianceLeverManagerImpl.java:95,103,182,189` (§9,
  siblings). Recorded as a finding, not fixed here (cleanup scope stays literal).
- Changing which phases a save replicates to (Planning → next; Reporting → upkeep) or making the save skip unchanged
  rows.
- Reports, summaries and the REST API: they read the table and get correct data once it is clean; no code change.

## 7. Affected Users, Systems, And Specs

| Item | Effect |
|---|---|
| OICR editors (cluster leaders, PMU) | Repeated quantification values in later phases stop appearing |
| `project_expected_study_quantifications` | 18,201 surplus rows locally; growth on every save stops |
| Summaries: `ReportingSummaryAction`, `ProjectActivitiesSummaryAction`, `ProjectContributionLP6PDFSummaryAction`, `BaseStudySummaryData` | Read the rows; any of them may list a value several times today — `UNVERIFIED — confirm at source before relying on it` |
| REST: `ExpectedStudiesItem`, `ProjectExpectedStudyMapper`, `ProjectExpectedStudyQuantificationMapper` | Same reading; no code change |
| Validators: `ProjectExpectedStudiesValidator`, `ProjectSectionValidator` | No change |
| Related specs | `bugfix/pr-2733-review-bugs` (found this bug, `execution.md:776`); `bugfix/funding-source-phase-replication` (sibling replication bug, precedent) |

## 8. Visual Reference

- Source: None
- Notes: backend and data change; no screen changes.

## 9. Bug Diagnosis

### Observed Symptom

Each save of an OICR adds a full copy of its quantifications to every later phase. The copies pile up with each save.

### Reproduction Steps

1. Throwaway copy of the AICCRA database; OICR 3577 (six distinct values per phase; three of them shown here: 569, 366, 334), phase 429 editable.
2. Count its rows per phase in `project_expected_study_quantifications`: 54 in each of phases 429–443.
3. Open the OICR in edit mode, Save without changing anything.
4. Count again. **Actual:** each of phases 430–443 has 108 rows (+756). **Expected:** unchanged.
5. Control: OICR 3600 (value 44) on the same save keeps its row count.

### Root Cause (confirmed)

`ProjectExpectedStudyQuantificationManagerImpl.saveExpectedStudyQuantificationPhase()` builds the list of matching rows
in the later phase with this filter (`:143-156`):

- `c.getNumber() == projectExpectedStudyQuantification.getNumber()` (`:149`). `number` is a `Long`
  (`ProjectExpectedStudyQuantification.java:24`). `==` compares references, and Java reuses the boxed object only for
  -128..127. For any other value the match is always false, the list is empty, and the `isEmpty()` branch (`:158`)
  adds a new row without removing the existing one. Confirmed by the control in the reproduction: value 44 matched,
  values 334–569 did not.
- `c.getNumber() != 0` (`:147`): a row with number 0 never matches (1,714 rows have 0 or null).
- `c.getTypeQuantification() != null` (`:154`): a row with no quantification kind never matches (66 rows).

19,791 of 22,748 rows have a number outside -128..127. 2,333 of the 2,371 duplicate groups contain such a value, a 0,
a null or a null type; the other 38 groups (38 surplus rows) match the edit path below.

**Edit path (from the code, not reproduced):** the action loads the stored row, overwrites its values
(`ProjectExpectedStudiesAction.java:4150-4168`) and replicates with the new values. The later phases are searched for
the new value, so the row holding the old value is never found and stays next to the new one.

### Blast Radius

| Check | Recorded as | Result |
|---|---|---|
| **Already fixed?** | `git log --all --oneline -i --grep='A2-2841'` → one hit, `d176135bcd` (`bugfix/pr-2733-review-bugs/execution.md:776`), which only records the discovery. `git log --all -- …QuantificationManagerImpl.java` → last change `3445ca003e` (`@Transactional` on deletes). Loop over every remote branch: the line `c.getNumber() == projectExpectedStudyQuantification.getNumber()` is present on all of them, `main` included | **Not fixed** anywhere |
| **Live path?** | `ProjectExpectedStudiesAction.save()` `:2340` → `saveQuantifications(expectedStudyDB, phase)` `:2371` → `projectExpectedStudyQuantificationManager.saveProjectExpectedStudyQuantification(...)` `:4145` (new row) / `:4171` (existing row) → `saveProjectExpectedStudyQuantification` `:199` → Planning: `saveExpectedStudyQuantificationPhase(next)` `:208`; Reporting: upkeep phase `:217` → recursion over `phase.getNext()` `:193-194` | **On the live path.** The reproduction's +756 rows come out of this chain |
| **Siblings on the same state** | Same method: no `quantificationType` copy `:160-188`. Same class: `deleteProjectExpectedStudyQuiantificationPhase` `:82-108` uses `equals` (correct for `Long`) but requires non-null comments, target unit and type, so such rows are never removed forward. Other managers, `grep -E 'c\.get\w+\(\) == \w+\.get\w+\(\)'` over `manager/impl`: `ProjectExpectedStudySdgAllianceLeverManagerImpl:95,103,182,189` (`Boolean isPrimary`, works only because `Boolean.valueOf` is cached — latent); `ProjectBudgetManagerImpl:105,217,234`, `ProjectBudgetExecutionManagerImpl:76,176` (`int year`), `ProjectHighligthTypeManagerImpl:69,111` (`int idType`) — primitives, correct | Delete path and type copy in scope; `isPrimary` recorded as a non-goal finding |
| **Downstream consumers** | `grep -rln ProjectExpectedStudyQuantification` outside model/DAO/manager: the action, 4 summary classes, 3 REST classes, 2 validators, `ExpectedStudiesItemValidationTest`, 2 migrations | Read-only consumers; they benefit from clean data; no code change |

Data integrity: the cleanup is a hard delete (the table has no `is_active` column). It cannot be undone without a
backup (risk R1).

### Fix Strategy

Not cosmetic: logic plus data. Route `/akili-specify` in **Bug Mode** with a regression test that is red on the base
(a quantification with number 569 saved twice → later phase holds 2 rows) and green after the fix (1 row).

## 10. Approach Options

| Option | What it does | Trade-off |
|---|---|---|
| **A. Fix the match** | `Objects.equals` for every field, drop the 0 / null-type exclusions in save and delete, copy `quantificationType` | Smallest change. Heals duplicates of a value the next time it is saved (the existing branch deletes every match and adds one). Does not fix the edit path (O3) |
| **B. A + edit by previous values** | A, plus the action passes the row's previous values so the manager removes the old value forward before adding the new one | Covers O1–O5. One new manager method; the old one stays for other callers |
| **C. Replace the set forward** | After saving phase P, delete all of the OICR's rows in each later phase and copy P's set | Simplest logic and self-healing, but deletes rows that exist only in a later phase — a behavior change for users who edit later phases directly |

## 11. Recommended Approach

**Option B**, plus the cleanup migration (O6). It fixes every confirmed path (save, delete, edit, type copy) without
changing what a save does to rows that exist only in a later phase. The migration keeps the lowest `id` of each group
of identical rows (`expected_id`, `id_phase`, `type_quantification`, `number`, `target_unit`, `comments`,
`quantification_type_id`, compared null-safe with `<=>`, the text columns byte for byte with `BINARY` — design DD-4), so
rows that differ only by type or by letter case are both kept.

## 12. Risks, Dependencies, And Open Questions

| ID | Item | Mitigation / owner |
|---|---|---|
| R1 | The cleanup hard-deletes about 18,000 rows in production, irreversibly | Q1; test twice on a throwaway copy; count before/after per phase |
| R2 | The edit fix changes a manager signature used only by this action | Keep the old method; check callers with grep before changing |
| R3 | The migration runs on every database, including clean ones with no rows | Pure DML, no assumed ids, idempotent (`marlo-migration` checklist) |
| R4 | Production volume unknown (§3) | Owner confirms on the read replica before release |
| Q1 | Should the migration first copy the rows it deletes into a backup table (DDL), or rely on the database backup? | **Owner decision** — recommended: backup table, dropped in a later release |
| Q2 | Keep the cleanup in the same release as the code fix? | Recommended yes: without the code fix the duplicates come back on the next save |
| Q3 | Backfill the null `quantification_type_id` of replicated rows? | Out of scope; needs a product decision |
| D1 | **Q1 and Q2 decided 2026-12-16 by Kenji Tanaka ("has lo recomendado"):** the migration copies every row it deletes into a backup table first (dropped in a later release), and the cleanup ships in the same change as the code fix | — |
| KZ | `KZ-changes--local-pdf-report-engine-2` (close data-dependent tasks on real data) applies: the regression and the migration are verified on a copy of the real AICCRA data, not fixtures | — |

## 13. Success Criteria

1. Regression test red on `b5c2bf87dc`, green after the fix.
2. On a throwaway copy: saving OICR 3577 twice without changes adds 0 rows in every phase.
3. Editing one value of a test OICR leaves the later phases with the new value only.
4. After the migration: 0 duplicate groups; every (OICR, phase, distinct value) still present once; a second run
   deletes 0 rows.
5. Compile, Checkstyle delta 0, unit tests with `-am`, migration naming from `date`.

## 14. Next Step

```text
/akili-specify bugfix/oicr-quantification-duplicates
```

Bug Mode: the confirmed root cause becomes the fix plan and a mandatory regression test.
