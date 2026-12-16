# Validation Report — OICR quantification duplicates (A2-2841)

## 1. Document Control

| Item | Value |
|---|---|
| Spec path | `bugfix/oicr-quantification-duplicates` |
| Jira | A2-2841 (Ready For UAT) |
| Branch / HEAD | `A2-2840-Fix-read-only-OICR-Alliance-tab` at `3ae878cddd`; merged into `dev` as `2b62c56bca` |
| Base | `b5c2bf87dc` |
| Date | 2026-12-16 |
| Validator | Claude Opus (T3); the Implementer ran on Sonnet, so author ≠ auditor holds on the model axis |
| Approval Mode | pre-approved (routine gate) |
| Deliverable / AI Agent | software / no (no eval gate, no video gates) |

## 2. Summary

**Verdict: PASS with 3 WARN — archive-ready once the owner accepts the WARNs.**

| Result | Count |
|---|---|
| PASS | 13 requirements and checks |
| WARN | 3 (deploy-time premise P-15, dev deploy not yet observed, no `/akili-test` report) |
| FAIL | 0 |
| BLOCKED | 0 |

Two spec-text drifts were found and corrected during validation (§8).

## 3. Task Completion

| Task | Status | Evidence in `execution.md` | Result |
|---|---|---|---|
| T01 regression suite | [x] | red on base (36 runs, 29 failures), Reviewer PASS | PASS |
| T02 manager predicate, type copy, DD-7 | [x] | Leader re-run, 4 falsifiers red, 2 lens Reviewers + amendment Reviewer PASS | PASS |
| T03 action snapshot / overload | [x] | Leader re-run 38/0, 6/0; Checkstyle delta 0; Reviewer PASS | PASS |
| T04 backup-first migration | [x] | Implementer + two independent Leader re-runs; F1/F2/F3 red; Reviewer PASS (2 rounds) | PASS |
| T05 live verification + ai-context | [x] | live steps 1–4, falsifier on `b5c2bf87dc` (+112 rows), teardown; Reviewer FAILs fixed (see note) | PASS |

Note T05: the last fix (ai-context item 6 reworded to the Reviewer's exact text) was committed without a tenth review round by owner decision; the Leader checked the diff against the prescription.

## 4. File Existence

`git diff --stat b5c2bf87dc..HEAD` (12 files):

| Expected by design | Present |
|---|---|
| `ProjectExpectedStudyQuantificationManager.java` (overload) | yes, +16 |
| `ProjectExpectedStudyQuantificationManagerImpl.java` | yes, +70/−59 |
| `ProjectExpectedStudiesAction.java` (snapshot) | yes, +13/−1 |
| `ProjectExpectedStudyQuantificationManagerImplReplicationTest.java` (new) | yes, 448 lines |
| `V2_6_0_20261216_1312__RemoveDuplicateStudyQuantifications.sql` (new) | yes, 48 lines |
| `reports/ai-context/persistence-replication-managerimpl.md` (one item) | yes, +3 |
| Spec documents | proposal, requirements, design, tasks, judgment, execution |

No unexpected files. Result: **PASS**.

## 5. Build Integrity

Run by the validator on HEAD `3ae878cddd`, no other build active.

| Gate | Command | Result |
|---|---|---|
| Clean compile | classes wiped, `mvn -o -pl marlo-data,marlo-web -am test-compile -DskipTests` | exit 0; compiled 2429 / 1073 / 181 files — **PASS** |
| Tests | `mvn -o -pl marlo-web -am test -Dtest=ProjectExpectedStudyQuantificationManagerImplReplicationTest,ExpectedStudiesItemValidationTest` | 44 run, 0 failures, 0 errors (38 + 6) — **PASS** |
| Checkstyle | `marlo-verify/scripts/checkstyle.sh` on the 3 production files at HEAD vs a `b5c2bf87dc` worktree, plus the test file | 15 vs 15, same violations line-shifted (all pre-existing); test file 0 — **PASS** |
| Line endings | CR count interface 81 → 97 (CRLF kept, +16 CRLF lines); impl and action LF unchanged | **PASS** |
| Hygiene | added lines grepped for jfree Log, log calls, `System.out`, `printStackTrace`, `TODO`; two `return null` are in the test's DAO proxy | **PASS** |
| Merged `dev` | clean compile of `dev` + branch before the push | exit 0 — **PASS** |
| Environment boot | instance booted from the branch on a full data copy (T05); Flyway applied 9 migrations incl. this one | **PASS** |

## 6. Requirement Coverage

No `test-report.md` exists (`/akili-test` was not run); coverage is verified directly from the suite, `execution.md` and the code.

| Requirement / clause | Evidence | Result |
|---|---|---|
| FN-001 THEN one row; BUT no row added; AND IT MUST 44, 0, empty number, empty kind | tests `savingTwiceAnUnchangedRowWith{Number569,Number44,Number0}AddsNoRow`, `…Without{Number,Kind,Comments,TargetUnit}AddsNoRow`; T05 step 1 live | PASS |
| FN-002 THEN one per later phase; AND IT MUST one row for two identical rows in P | `aNewValueIsCopiedOnceIntoEveryLaterPhase`, `twoIdenticalNewValuesInPlanningGiveOneRowPerLaterPhase`; T05 step 2 (8 / 7 each) | PASS |
| FN-003 THEN 600; BUT no 569; AND IT MUST one 600 where 600 existed; AND IT MUST comments / unit / kind | `editingThe{Number,Comments,TargetUnit,Kind}ReplacesTheOldValueInLaterPhases`, `editingToAValueALaterPhaseAlreadyHoldsLeavesOneRow`; T05 step 3 | PASS |
| FN-003 clear case (type id `-1` keeps the stored type) | the action's `getId() != -1` branch is untouched (diff `ProjectExpectedStudiesAction.java`); no automated test | PASS (code read; see advisory A1) |
| FN-004 removed incl. number 0 / empty comments | `deletingARowWithNumber0AndNoCommentsRemovesItFromLaterPhases`; T05 step 4 | PASS |
| FN-005 type copied, never matched | `aReplicatedRowCarriesTheQuantificationTypeOfItsSource` | PASS |
| FN-006 later-only rows untouched; targets unchanged; type-only collapse | `aRowOnlyInALaterPhaseIsLeftUntouched`, `aSaveFromReportingSkipsTheNextPhaseAndReplicatesFromTheUpkeepPhase`, `rowsDifferingOnlyByQuantificationTypeCollapseToOneOnSave` | PASS |
| MIG-001 0 groups, distinct preserved, binary key, oldest kept | T04 run 1 (fingerprint = baseline, 0 surplus, 0 non-MIN kept), case check, F1 | PASS |
| MIG-002 backup first; BUT no delete without (identical) copy | backup 18,201 = deleted; restore byte-exact; F3 | PASS |
| MIG-003 second run 0/0; empty table | run 2 0/0/0; empty copy 0/0/0 | PASS |
| NF-001 callers keep compiling and their call shape | clean compile; `ExpectedStudiesItemValidationTest` 6/0; one-arg method kept | PASS |
| NF-002 forward-only, pipeline order, Flyway naming | replication only to later phases (tests); `saveQuantifications` call site unchanged; filename from `new-migration.sh` | PASS |

## 7. Linting & Code Quality

No spec violations. **Advisory (4R):**

| # | Lens | Note |
|---|---|---|
| A1 | Reliability | The FN-003 clear case relies on unchanged code with no test; a future refactor of that branch would not be caught |
| A2 | Risk | `ExpectedStudiesItem` (REST) edits by save-new + delete-old, not the overload; correct with the fixed walks, unreachable while `/api/*` is not routed (P-13) |
| A3 | Readability | Two pre-existing >120-char lines remain in the impl (lines 92, 147); not touched by this spec |
| A4 | Resilience | Rows that differ only by a trailing byte in comments (e.g. OICR 3577's two `569 trained`) stay as two values by design; users may read them as duplicates |

## 8. Design Conformance

| Check | Result |
|---|---|
| DD-1..DD-7 as implemented | PASS — predicate, type copy, overload, binary migration key, backup table, no `@Transactional`, in-memory set kept in step |
| Amendments (FN-002, design §6, T04 rework) recorded with owner decisions | PASS |
| Premise Ledger | 15 verified, 2 `UNVERIFIED` (P-13, P-15, both Low) — see WARN-1 |
| Cross-document figures | Two drifts found and **corrected now**: (1) `tasks.md` T05 falsifier still said "1 or 4 rows instead of 2" against the amended FN-002 (one row) → now "2 rows instead of 1"; (2) design §17 Production LOC still read ~70 although the owner accepted 99 → amended to ~100 with the actuals. Closure sweep: `grep -rnE '1 or 4 rows|instead of 2|LOC \| ~70'` over the folder → 0 hits; historical "~70" mentions in `execution.md` are running totals, left as written |
| Pre-flight checklist | the unticked "worktree clean" item ticked with its true base (`b5c2bf87dc`, spec on top as `e1e0b8ae41`) |
| Proposal alignment | scope, non-goals (no type backfill, no `Boolean ==` sibling, backup kept) respected |

## 9. Test Evidence Summary

| Evidence | Outcome |
|---|---|
| Unit regression suite | 19 cases × stale/refreshing DAO = 38 runs; red on base (29 failures), green now |
| Live (T05) | 4 steps PASS on a full data copy; pre-fix build +112 rows on one unchanged save, fixed build 0 |
| Migration (T04) | run 1/run 2/empty/restore/case + F1/F2/F3 on throwaway copies; Flyway applied it at startup in ~11 s |

## 10. Agent Guide / Constitution Impact

No module created or moved; no `## Constitution Impact` notes. `reports/ai-context/persistence-replication-managerimpl.md` gained item 6 (an approved task deliverable). Nothing pending for `/akili-archive` beyond the normal sync.

## 11. Remediation

| # | Level | Item | Owner / next step |
|---|---|---|---|
| WARN-1 | WARN | P-15: the database user on test/production must be able to `CREATE TABLE`, or the migration fails at deploy | Owner — confirm on the `dev` deploy log and before production |
| WARN-2 | WARN | The `dev` deploy of `2b62c56bca` has not been observed yet (Flyway success, backup table present) | Owner / QA in UAT |
| WARN-3 | WARN | No `test-report.md`; coverage verified directly here | Accept, or run `/akili-test` |
| — | follow-up | Drop `project_expected_study_quantifications_bkp_a2841` in a later release (owner decision D1) | Later release |

## 12. Archive Readiness Recommendation

All tasks `[x]`, no FAIL, build and tests green, drift corrected. **Ready to archive** once the owner accepts WARN-1..3 (they are deploy and process checks, not code defects):

```text
/akili-archive bugfix/oicr-quantification-duplicates
```
