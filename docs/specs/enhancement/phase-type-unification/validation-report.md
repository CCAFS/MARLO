# Validation Report — Phase Type Unification and Cycle Names

**Verdict: PASS WITH WARNINGS. 0 FAIL, 0 BLOCKED, 12 WARN, 45 PASS.** The code does what the spec asks. Compile,
the full test suite and the Checkstyle delta are green, re-run by the auditor. The phase type is answered only by
`Phase.is*Phase()` and the same-named `BaseAction` methods. The old methods are gone and Checkstyle blocks them. Both
migrations reproduce their expected counts on a throwaway schema. No WARN blocks archiving. Each one is a deferred
release-day item, an evidence gap the owner already saw at a gate, or spec text that is behind the code. All of them
need to be accepted, or turned into follow-ups, before `/akili-archive`.

---

## 1. Document Control

| Item | Value |
|---|---|
| Spec | `docs/specs/enhancement/phase-type-unification` (ENH-PHASE-TYPE-UNIFICATION-001) |
| Validated commit | `d50883cd86` on `phase-type-unification` |
| Base | `575a1c7aff` = `git merge-base origin/staging HEAD`, and also the current `origin/staging` HEAD |
| Spec range | 18 commits, `9e2a9ed838` to `d50883cd86` |
| Auditor | T3, `opus`. Independent: it wrote no code, and the Implementers were `sonnet` |
| Date | 2026-10-29 |
| Build location | Worktree `MARLO-val`, detached at `d50883cd86`. No Maven ran in the main checkout and no server was started |
| DB access | SELECT only on `aiccradb_actsave`, `aiccradb1` and `aiccradb3`. Writes went only to the throwaway `zz_val_m`, which was dropped (0 `zz_val%` schemas left) |
| `test-report.md` | **Absent.** `/akili-test` was not run, so coverage was verified directly from the tests and the `execution.md` evidence |
| Skills loaded | `marlo-verify`, `cognitive-doc-design` |

## 2. Summary

| Area | PASS | WARN | FAIL | BLOCKED |
|---|---|---|---|---|
| Task completion (§3) | 15 | 1 | 0 | 0 |
| File existence (§4) | 1 | 0 | 0 | 0 |
| Build integrity (§5) | 5 | 0 | 0 | 0 |
| Requirement coverage (§6) | 19 | 7 | 0 | 0 |
| Design conformance (§8) | 5 | 3 | 0 | 0 |
| Constitution impact (§10) | 0 | 1 | 0 | 0 |
| **Total** | **45** | **12** | **0** | **0** |

**What the auditor re-verified, rather than copied:**

| Claim in `execution.md` | Re-run result |
|---|---|
| Clean compile: 2415 + 1062 files | 2415 (marlo-data) + 1062 (marlo-web) + 114 test sources; Maven exit 0 |
| Full suite: 1159 / 0 | 110 surefire reports summed: run 1159, fail 0, err 0, skip 0; Maven exit 0 |
| Checkstyle delta 0 | 57 changed Java files: base 86 (base config), tree 86 (new config). Delta 0 and no per-file delta |
| Rule has 0 hits tree-wide | 0 `RegexpSinglelineJava` hits over 3,599 Java files. The same rule gives 150 hits on the base versions of the changed files, so the rule really runs |
| M1 / M2 counts 12 / 66, idempotent | `zz_val_m` built from `aiccradb_actsave`: M1 12 expected = 12 actual; M2 66 = 66; second runs 0 / 0; 0 other columns changed; 0 wrong names; AICCRA keeps `AR` / `AWPB` / `Progress` (12 each); AICCRA_III, TEST, KT and QATEST get `Planning` / `Progress` / `Reporting` (6 each) |
| AC FN-005 grep | Only the §A3 identifiers are left (§6) |
| Name agreement (P-2), including the old `containsIgnoreCase` loop | 0 rows on `aiccradb_actsave`, `aiccradb1` and `aiccradb3` whose name disagrees with its type |
| INT-2 plan-phase falsifier replaced (T15) | Confirmed: `projectDeliverable.ftl:280, 299` gate the tab on `(reportingPhase \|\| actualPhase.upkeep)`, and the participants macro is called at `:312` inside it |

## 3. Task Completion

All 16 tasks are `[x]`, each with an attempt record, a non-author evidence re-run and an observed falsifier in
`execution.md`.

| Task | Result | Note |
|---|---|---|
| T00 | **WARN** | Ran on local copies by owner exception ("Hazlo localmente ya que es una copia de prod"). The task's own Disqualifier says a local copy is not production evidence (W1) |
| T01–T14 | PASS | T01 falsifier reworded at its gate, approved by the owner; T11 PASS on attempt 2 |
| T15 | PASS | Owner-confirmed. The INT-2 plan-phase falsifier was replaced by the reporting phase; the substitution is valid (§6, FN-008) |

## 4. File Existence

**PASS.** 133 non-spec files changed, plus 4 harness files and 1 epic doc. Design §17 estimated ~135.

| Design §2 / §17 item | Found |
|---|---|
| `Phase.java`: three methods, `isReporting()` delegates | Yes, CRLF kept |
| `GlobalUnitCreationManagerImpl.createPhases`, `GlobalUnitCreateAction.parsePhaseLine` | Yes (`resolvePhaseName`, `applyPhaseTypeOfName`) |
| Both `APConstants`: `PROJECT_INDICATOR_PHASE_PREVIOUS_NAME` removed, `POWB_ACRONYM` kept | Yes; 0 references left |
| 42 §A1 Java + 5 §B Java + 4 extra = 51 main Java files | 51 |
| 73 §A1 FTL | 73 |
| 2 migrations, sorted after every migration on `origin/staging` | `V2_6_0_20261028_1817`, `V2_6_0_20261029_0834` |
| 4 new tests (GPL header) + 2 rewritten doubles | Yes; the GPL header is present on all 4 |
| `configuration/marlo-checkstyle.xml` rule | Yes |
| No `rest/`, `ManagerImpl` replication, or `crpPhases.ftl:227` change | Confirmed |
| No JS change | Confirmed |

## 5. Build Integrity

| Gate | Result | Evidence |
|---|---|---|
| Clean compile | PASS | `rm -rf …/target/classes …` then `mvn -o -pl marlo-data,marlo-web -am test-compile -DskipTests`: 2415 / 1062 / 114, exit 0 |
| Unit tests (`-am`) | PASS | `mvn -o -pl marlo-web -am test`: 1159 / 0 / 0 / 0. Spec tests: Characterization 17, Equivalence 15, TruthTable 17, CreationNaming 5, GlobalUnitRules 10, ActivitiesValidatorCancelled 4 |
| Checkstyle delta vs the merge base | PASS | Checkstyle 8.18 run directly; 86 → 86 over 57 files |
| NF-003 rule | PASS | 0 hits tree-wide; 150 hits on the base code |
| Hygiene | PASS | No EOL flip (`Phase.java` and `ProjectOutcomeValidator.java` stay CRLF); no id literal in either migration (the only digits are `upkeep` 0 / 1) |
| Environment boot smoke | Not run | Forbidden to the auditor (PID 47060 on 8080). The T15 boot on 8081 with Flyway applying M2 is the recorded evidence |

## 6. Requirement Coverage

### By requirement

| Req | Result | Owner task | Evidence |
|---|---|---|---|
| FN-001 | PASS | T03 | Three methods on `Phase`; no fourth "cycle" method |
| FN-002 (amended) | PASS | T02, T03, T04 | `PhaseTypeEquivalenceTest`; T03 SQL comparison 0 differences; auditor name-agreement check 0 |
| FN-003 | PASS | T03, T04 | Empty-phase rows false on all four |
| FN-004 | PASS | T03, T04 | Null-field rows do not throw; `getCurrentCycle()` can no longer return null |
| FN-005 | PASS | T05, T06, T08–T11 | AC grep re-run: only `struts-json.xml:74`, `global.js:39, 210`, `javascript-constants.ftl:30-31` (left-hand side), the 7 JS reads and the `V2_6_0_20260930_0948` comment. Name-literal grep: only `crpPhases.ftl:227` plus `GlobalUnitCreateAction:499` (see W5) |
| FN-006 | PASS | T13 | Auditor dry run, see §2 |
| FN-007 | PASS | T12 | `GlobalUnitCreationPhaseNamingTest`: AICCRA after M1, AICCRA_III, unknown type, pre-M1 `Planing`, text path |
| FN-008 | PASS | T08, T15 | `deliverableMacros.ftl:367, 411` → `!progressPhase`. Browser: AICCRA_III 445 unlocked (0/0/0), 446 locked (1/2/18), AICCRA 430 unchanged |
| FN-009 | PASS | T02, T04 | Characterization rows: `Planning` / `Planning` / `Reporting` / `Planning` |
| DA-001 | PASS | T01 | 12 / 12, `Planing` left 0 |
| DA-002 | PASS | T13 | 66 / 66; the type guard is present |
| MIG-001 | PASS | T01, T13 | 8 scenarios recorded (12/66, 0/0, 0/0, 0/0, 6/0, 12/48, 1/0, 12/65); the auditor reproduced scenarios 1 and 2 |
| MIG-002 | PASS | T01, T13 | No id literal; DML only; only `description` / `name` written |
| NF-001 | **WARN** | T02–T10 | Holds by tests plus the HTML diff, with recorded reach gaps (W4) |
| NF-002 | **WARN** | T07–T10 | 186 pages `IDENTICAL` per batch, recorded and re-run by the Leader. The auditor could not re-capture (no server). Gaps in W4 |
| NF-003 | PASS | T11 | Re-verified (§5) |
| NF-004 | PASS | all | Per-task gates recorded; final state re-run |
| NF-005 | **WARN** | T05, T06 | Truth tables exist for every §B and guarded site, but T06 evaluates written-out copies rather than the production lines (W3) |
| OPS-001 | PASS | T13 | M2 sorts last; its header names T11 and M1 |
| OPS-002 | **WARN** | T13, T15 | Command in the release checklist; the production listing is deferred to release day. The local listing is **not empty** (2 drafts) (W2) |
| OPS-003 | **WARN** | T00 | Local copies, not production (W1) |
| OPS-004 | **WARN** | T01, T13 | Capture SELECTs are in both migration headers and in the checklist; the capture itself is deferred to release day (W2) |
| INT-1 | PASS | T12, T13, T15 | M2 applied by Flyway in the T15 rehearsal; OQ1 confirmed |
| INT-2 | PASS | T08, T15 | As FN-008 |
| INT-3 | **WARN** | T04–T08 | The behavior is correct, but the "Known sites" list in requirements §3 is incomplete (W5) |
| INT-4 | PASS | T01 | 12 rows repaired |

### Clause-level (`BUT` / `AND IT MUST`)

| Clause | Owner | Result | Clearance |
|---|---|---|---|
| AC FN-001/002 "BUT plan-phase answer MUST NOT be true for a progress phase" | T03 | PASS | `Phase.isPlanningPhase()` requires `Boolean.FALSE.equals(upkeep)`; covered by test rows |
| AC FN-001/002 "AND IT MUST be shown on the real data … 0 differences after DA-001" | T03 | PASS | `execution.md` T03 table; auditor check 0 |
| AC NF-005 "BUT `ProjectOutcomeValidator:191-194` and `OutcomesMilestonesAction:426-428` MUST NOT become true on the empty or a null phase" | T05 | PASS | Both are `isProgressPhase() \|\| isReportingPhase()`, false on empty and null; falsifier observed red |
| AC FN-003/004 "BUT a page rendered with no session or no global unit MUST NOT change its output" | T07–T10 | PASS | NOGU `login.do` / `glossary.do` in every batch diff |
| AC FN-005 "AND IT MUST be shown that no phase-name literal decides a type outside `rest/` and `crpPhases.ftl:227`" | T11 | PASS with drift | Re-run: one more literal at `GlobalUnitCreateAction:499`. It parses a typed name into the type of a new phase (owner decision, T12) and does not classify an existing phase. Not named in FN-005 (W5) |
| AC FN-006 "BUT a row whose description / upkeep does not match its name's type MUST keep its name" | T13 | PASS | Scenario 8 (65); falsifier 66 red |
| AC FN-007 "BUT a template phase of an unknown type MUST be copied unchanged" | T12 | PASS | `Pilot` / `Special` and pre-M1 `AWPB/Planing` rows |
| AC FN-008 "BUT the lock MUST NOT change in any plan or reporting phase" | T08, T15 | PASS | Reporting observed locked. The plan phase cannot render the deliverable tab, and `!progressPhase` reads only `upkeep`, which is 0 in both plan and reporting, so the reporting case covers the plan case (advisory A6 notes the `publication.ftl:240` path) |
| AC DA-001/MIG "AND IT MUST be shown that neither migration contains a numeric id literal" | T01, T13 | PASS | Auditor grep of the non-comment SQL |
| AC OPS-004 "BUT a rollback MUST NOT be attempted by cutoff and type alone" | T13 | PASS | Both headers and checklist step 5 say so |
| AC NF-001/002 "BUT a difference MUST NOT be waved through as cosmetic" | T08–T10 | PASS | Every batch `IDENTICAL`; no waved difference |

## 7. Linting & Code Quality

Checkstyle delta 0 (§5). Null and return-value pass: every new method is null-safe on `getActualPhase()` (P-1).
`getCurrentCycle()` lost its dead `catch → null`. No "not found" return value changed.

**4R advisory findings** carried forward from `execution.md`. None was taken, and none drives the verdict:

| # | Lens | Advisory | Source |
|---|---|---|---|
| A1 | Risk | M1 must ship with or before the T04+ code: the out-of-domain flips rely on it. M2 ships only after the code (OPS-001) | T04 |
| A2 | Reliability | T05 summary builders are never executed; the sites are proven only by a truth table plus a source match | T05 |
| A3 | Reliability | Pre-existing NPEs in `getNextPOWBMilestone` (`getNext()` null; null id unboxed). Bugfix candidate | T05 |
| A4 | Reliability | T06 truth tables do not pin the production lines; the class Javadoc overclaims | T06 |
| A5 | Resilience | Checkstyle rule severity is `warning`. It gates only through the delta-vs-HEAD practice; a CI that fails only at `error` would treat it as advisory. The regex misses method references and split calls | T11 |
| A6 | Readability / evidence | `publication.ftl:240` also renders the shared-cluster macro, in any phase. The T15 claim "tab absent in plan" holds for `projectDeliverable.ftl` only. Equivalence on plan holds by code reading (`upkeep = 0`) | Auditor |
| A7 | Readability | Test `aMisspelledPlaningDescriptionIsNotAPlanningPhaseButStillAPlanningCycle` asserts the opposite of its name; class Javadoc still says "as they answer today" | T04, T11 |
| A8 | Readability | Local `isUpkeepCycle` (`projectContributionCrp.ftl:559`) could become `isProgressCycle`; `"Progress"` is written in two places (manager constant, action literal) | T09, T12 |
| A9 | Risk | M2 compares `description` with the table collation (case-insensitive), while Java compares exactly; `BINARY` would align them | T13 |
| A10 | Resilience | `PhaseNameSiteTruthTableTest` reads `src/main/java` relative to the working directory, so it fails from an IDE or the repo root | T05 |
| A11 | Out of scope | `\n` in the shared-cluster name cell (pre-existing; separate bugfix); the hardcoded "Cluster submitted." label | T15 |

## 8. Design Conformance

| Check | Result | Note |
|---|---|---|
| Architecture (DD-1, DD-2): two layers, same three names | PASS | `Phase` + `BaseAction`, null-safe |
| DD-3 strict definitions | PASS | Code matches word for word |
| DD-11 negation rules and guarded sites | PASS | Bare negations kept; complements only at the raw-field guarded sites |
| Migrations (design §3, DD-10) | PASS | As designed; the stricter M2 guard differs from DD-3 only on combinations OPS-003 forbids |
| Proposal success criteria (§13) | PASS | All met except the production run of the migrations, which is release-day work |
| Cross-document figures | **WARN** | See below (W7) |
| Requirements text vs code | **WARN** | INT-3 list and FN-005 exception list are behind the code (W5) |
| Status bookkeeping | **WARN** | `tasks.md` and `execution.md` are inconsistent with the facts (W6) |

**Cross-document figure check**

| Figure | Claimed | Measured / other doc | Status |
|---|---|---|---|
| Tests | 1159 (T06, T11) | 1159 | Agrees |
| Compile files | 2415 / 1062 | 2415 / 1062 | Agrees |
| Harness pages | 186 (T10) | `pages.txt` 186; **design §17 says "114 pages"** | Drift |
| M2 scenarios | 66 / 48 / 65 (req §6, tasks T13, exec T13) | 66 reproduced | Agrees |
| §A1 files | 117 = 44 Java + 73 FTL | 42 main Java + 73 FTL in the diff (the other 2 are tests) | Agrees |
| Total files | ~135 (design §17, req §9) | 133 + 4 harness + 1 doc | Agrees |
| LOC | ~3,287 vs ~3,500 (exec close) | **3,018** churn (code, tests, config, harness, epic doc); 2,680 without harness and docs | Drift (overstated; under budget either way) |
| LOC | ~1,270 (`tasks.md` §9 and PR strategy) | Superseded twice in `design.md` §17, never updated in `tasks.md` | Drift |

## 9. Test Evidence Summary

| Evidence | Kind | Status |
|---|---|---|
| 4 new test classes + 2 rewritten doubles (54 spec tests) | Unit, characterization, equivalence, truth table, creation | Green in the 1159 run |
| Falsifiers T01–T15 | Observed red, quoted | Recorded per task |
| HTML diff harness, 186 pages, 3 batches | Rendered | `IDENTICAL` per batch (recorded) |
| M1 / M2 8-scenario dry runs | Data | Recorded; scenarios 1–2 reproduced by the auditor |
| T15 browser check, Flyway rehearsal | Manual / HITL | Owner-confirmed |
| `test-report.md` | — | Absent; `/akili-test` not run. Not required for archive, but the gaps in W3 and W4 are what such a run would close |

## 10. Agent Guide / Constitution Impact

**WARN (W8).** `execution.md` has no `## Constitution Impact` section, and no module boundary moved. Pending
shared-file items for `staging`:

- PRD `:157`, `:214` and TRD `:170`, `:570` (POWB / UpKeep / AR wording). **Also TRD `:176`**, which names
  `UpKeep` in the replication rule and is not on the pending list.
- Persona drift: `akili doctor --agents --fix`.
- A Kaizen candidate: worktree Implementers started from a stale base (`9a2cf412ef`) in five tasks.

The epic `phase-topology/agent-context.md` was updated as the spec's own deliverable (T14). `reports/ai-context/` has
no old names.

## 11. Remediation

| # | Result | Finding | Recommendation |
|---|---|---|---|
| W1 | WARN | OPS-003 (T00) and OQ4 part 2 ran on local copies, not production; the T00 Disqualifier says that is not evidence | Accept the owner exception explicitly, **or** run the T00 GROUP BY read-only on production before the first deploy of T03+ code and record it. **Update the spec** to record the exception in OPS-003 |
| W2 | WARN | Release-day items not yet done: OPS-004 capture for M1 and M2, OPS-002 draft listing (locally 2 drafts, so not empty), `qa_innovations_data` shape check | Execute steps 1–3 of the T13 release checklist and record them in the release notes. **Follow-up (release task)**, not a code change |
| W3 | WARN | NF-005 evidence: T06 tables evaluate copies, not the production lines; T05 summary builders are not executed | **Follow-up** test task: source-read pins as in T05, or narrow the Javadoc |
| W4 | WARN | NF-001/002 reach gaps: true branch of `!reportingPhase` in 33 annual report files not rendered; 4 project FTL files rest on delegation identity; INT-2 visible only in the manual check | Accept (mechanical rename; the false branch renders, so the name resolves). Optional `/akili-test` |
| W5 | WARN | Requirements behind the code: INT-3 "Known sites" misses the six year filters and `getExpectedStudiesYears`; FN-005 exceptions miss `GlobalUnitCreateAction:499` (owner-approved T12 parsing) | **Update the spec** (requirements §3 INT-3 and FN-005) at archive, with a closure sweep |
| W6 | WARN | Status drift: `tasks.md` pre-flight boxes unticked although `575a1c7aff` **is** the `origin/staging` HEAD and T00 is done; DoD §8 all unticked; `execution.md` T15 header says `[~]` but closes "done" | **Update the spec** docs: tick the facts, fill the DoD |
| W7 | WARN | Figure drift: design §17 "114 pages" (actual 186); execution LOC ~3,287 (measured 3,018); `tasks.md` §9 ~1,270 and its 5-PR plan never revised | **Update the spec**: record the measured totals in design §17 and tasks §9 |
| W8 | WARN | Shared-file pending items (PRD / TRD wording, including the extra TRD `:176`; persona drift) | Apply on `staging` through the constitutional process (pending list in `execution.md` T14 + TRD `:176`) |

No FAIL. No BLOCKED.

## 12. Archive Readiness Recommendation

**Ready to archive once the WARNs are accepted or ticketed.**

| Archive criterion | State |
|---|---|
| All tasks `[x]` | Yes |
| No unresolved FAIL | Yes |
| WARNs accepted or followed up | Pending owner: W1 accept; W2 release task; W3 follow-up; W4 accept; W5–W7 spec edits at archive; W8 `staging` items |
| Tests cover the key scenarios | Yes, with the gaps in W3 and W4 |
| Drift reflected in the spec docs | Not yet (W5–W7) |
| Owner reviewed this report | Pending |

The merge gate is separate from the archive gate. Before merging to `staging`, the release notes must say that M1
ships with or before the code, and M2 only after it (A1, OPS-001).

```text
/akili-archive enhancement/phase-type-unification
```

---

## Addendum A — Re-verification after the staging merge and T11a (2026-10-29)

> Written by the Leader, not the auditor. It re-runs the gates on the new HEAD; it does not re-audit the spec.

**Verdict:** the gates hold on `c0c9cbdade`. FN-005 and NF-003 are now met **with a recorded, time-limited exception**
(T11a); every other row of this report stands.

| Item | Value |
|---|---|
| Re-verified commit | `c0c9cbdade` on `phase-type-unification` |
| What changed since `d50883cd86` | `581858f937` (W5–W7 spec fixes, this report); `d3c539cbbd` merge of `staging` (8 files: project focus replication, project list, partner emails, i18n; no phase names, no old methods); `c0c9cbdade` T11a deprecated aliases (`execution.md` T11a) |
| Where | Temporary detached worktree at `c0c9cbdade`, removed afterwards; no build in the main checkout |

| Gate | Result |
|---|---|
| Clean compile | exit 0; 2415 (marlo-data) + 1062 (marlo-web) + 114 test sources |
| Full suite `-am` | 1160 run, 0 failures, 0 errors, 0 skipped (1159 + the T11a alias test) |
| Checkstyle, spec-wide vs base `575a1c7aff` | 55 Java files changed by the spec (the 8 staging-merge files excluded), 51 existing at base. Base 214 = 143 `RegexpSinglelineJava` (the old calls the spec removed) + 71 other; now 71, none `RegexpSinglelineJava`. **No new violation** |
| New rule tree-wide | 0 hits over `marlo-web`, `marlo-data`, `marlo-utils` `src` |
| Migrations after M1 on HEAD | only M1 `V2_6_0_20261028_1817` and M2 `V2_6_0_20261029_0834` |

**Row changes:**

| Row | Was | Now | Why |
|---|---|---|---|
| FN-005 / NF-003 | PASS | **PASS with exception** | Six `@Deprecated` aliases exist until T11b; the rule still fails any new caller; only two exact markers are exempt (requirements §9, 2026-10-29) |
| Task completion | 16/16 | 17/18 (T11b open) | T11b waits for A2-2607 and A2-2613 on `staging` |

**New WARN:**

| # | Finding | Recommendation |
|---|---|---|
| W9 | `staging` `d65ccdcb75` and `dev` `6ec459d8bc` fix the same project-focus duplication differently; a merge with `dev` makes `ProjectFocusManagerImplReplicationTest` fail (2 errors, NPE at `ProjectFocusManagerImpl.addProjectFocusPhase:58`; seen in the T11a merge simulation) | Not this spec's code. Settle with the owner of that fix at the `dev` merge |

**Archive readiness:** unchanged in substance; archive after T11b, or archive with T11b carried as a follow-up spec.

## Addendum B — Re-validation of NF-006 / T16 and the second staging merge (2026-10-29)

> Written by the auditor (T3, `opus`; T16's Implementer was `sonnet`). It re-runs every gate on the new HEAD and
> audits the one requirement added after validation, NF-006. Rows not named below stand as in §2–§12 and
> Addendum A.

**Verdict: PASS WITH WARNINGS stands. NF-006 PASS. 0 FAIL, 0 BLOCKED; 1 new WARN (W10, spec text), closed the same day.**

| Item | Value |
|---|---|
| Validated commit | `e0bb416b52` on `phase-type-unification` |
| Changes since `c0c9cbdade` | `1a233d503e` (Addendum A record); `6c4880ff5c` merge of `staging` (role labels from `.properties`, PMU/PMC → PIU i18n: `Role.java`, `BaseAction.getRoleLabel`, `CrpUsersAction`, `crpUsers.ftl`, `main-menu.ftl`, three `.properties`; no phase code); `2821305719` NF-006 + T16 spec; `e0bb416b52` T16 code |
| Where | Detached worktree `MARLO-val2` at `e0bb416b52`, removed afterwards. No Maven in the main checkout, no server, no DB access |

### Gates (re-run by the auditor)

| Gate | Result |
|---|---|
| Clean compile | Maven exit 0; 2415 (marlo-data) + 1062 (marlo-web) + 115 test sources |
| Full suite `-am` | Maven exit 0; 111 surefire reports summed: 1164 run, 0 failures, 0 errors, 0 skipped (1160 + 4 in `PhaseNameLiteralFtlTest`) |
| Checkstyle, spec-wide vs base `575a1c7aff` | 58 Java files changed by the spec's own first-parent commits (merge-only files excluded; `BaseAction.java` kept, since both sides touch it), 53 existing at base. Base 258 = 150 `[RemovedPhaseTypeMethod]` + 22 `[PhaseNameLiteral]` + 86 other; now 86, none from either rule. **No new violation** |
| Both rules, tree-wide | 0 `[RemovedPhaseTypeMethod]`, 0 `[PhaseNameLiteral]`, 0 `[RegexpSinglelineJava]` over every Java file of `marlo-web`, `marlo-data`, `marlo-utils` `src` (main and test) |
| Rules really run | The base copies above give 150 and 22 hits; the Leader's scratch probe (`execution.md` T16) shows each rule firing and the alias marker exempting only the FN-005 rule |

**Counting note.** Since T16 the NF-003 rule reports as `[RemovedPhaseTypeMethod]`. The `RegexpSinglelineJava`
counts in §2 and Addendum A were taken before that and are not comparable with a new run that greps the old label.

### NF-006 — clause-level coverage

| Clause (AC NF-006) | Evidence | Result |
|---|---|---|
| Java: a phase-name comparison with a literal in `src/main` outside `rest/` → Checkstyle reports it (both AC examples) | Seeded `LoginAction.java:53` → `[PhaseNameLiteral]`; probe `"POWB".equals(this.getActualPhase().getName())` → reported; staging extracts: all expected sites caught (31 hits with variants) | PASS |
| FTL: such a comparison → the suite fails naming file and line | Seeded `zzSeed.ftl:1` → `AssertionError … [WEB-INF/global/macros/zzSeed.ftl:1]`; staging `deliverableMacros.ftl:367, 411` and dev `:385, 429` caught as fixtures | PASS |
| On the tree both gates pass, only the three exceptions allowed | Tree-wide 0 hits (above); FTL test green with exactly one allowance use (`crpPhases.ftl:227`, matched by file and content, required to match once); `rest/` suppressed by id; `applyPhaseTypeOfName` not matched by construction | PASS |
| BUT null check, name-to-name and display MUST NOT be reported | `ProjectExpectedStudiesValidator:760, 774`, `rest/` lookups, summary file names, `${phase.name}` uses: 0 hits on the tree | PASS |
| D11 | Both gates in place; a `dev` merge carrying `deliverableMacros.ftl:385` will fail the suite until it is converted | PASS |
| T16 closing record | Reviewer PASS, attempt 3; two FAILs recorded with their fixes (`execution.md` T16) | PASS |

### Rows changed

| Row | Was | Now |
|---|---|---|
| Task completion | 17/18 (T11b open) | 18/19 (T11b open; T16 done) |
| Requirement coverage | NF-006 did not exist | NF-006 PASS |
| DoD (`tasks.md` §8) "T16 done and re-validated" | open | met by this addendum |

### New WARN

| # | Finding | Recommendation |
|---|---|---|
| W10 | `design.md` has no entry for NF-006. DD-9 describes only the NF-003 rule and its filter "with literal formats"; the T16 design (second rule `PhaseNameLiteral`, the `marlo-checkstyle-suppressions.xml` file scoped by id to `rest/` and `src/test`, the NF-003 rule's new id `RemovedPhaseTypeMethod` and the filter now matching that id because 8.18 matches `checkFormat` against the class name first) lives only in `execution.md` T16. `tasks.md:338` still says the filter covers "only `RegexpSinglelineJava`" | **Closed 2026-10-29:** DD-9 extended with the T16 design, `design.md` §2 repository-root files updated, `tasks.md` T11a filter bullet reworded. Closure sweep: `only \`RegexpSinglelineJava\`` and `checkFormat` grepped across this folder; remaining hits are history (`execution.md`, this report's earlier sections) |

### Advisory (carried from T16, not gating)

- `.claude/skills/marlo-verify/scripts/checkstyle.sh` does not `cd` to the repo root; from a subdirectory the
  relative suppressions file is missed and the run over-reports (never under-reports). Fix on `staging`, shared
  tooling.
- The Java rule is single-line and receiver-name based; its blind spots are listed in the rule comment.

**Archive readiness:** unchanged — archive after T11b, or archive with T11b carried as a follow-up spec; W10 is
closed (spec text updated).

## Addendum C — Integration into `dev` and the DEV deploy (2026-10-30)

> Written by the Leader (T1, `opus`) from the evidence of the merge into `dev`. The independent checks are the
> Reviewer verdicts named below (`opus`, read-only); the Implementers were `sonnet`. Rows not named below stand as in
> §2–§12 and Addenda A and B.

**Verdict: PASS WITH WARNINGS stands. The spec is integrated into `dev` and deployed to DEV; 0 FAIL, 0 BLOCKED, no
new WARN.** `dev` is integration only and never flows into `staging`, so nothing here replaces the verification
owed at the `staging` merge.

| Item | Value |
|---|---|
| Merge commit | `56a79786b7` on `dev`, parents `75f4ccda7f` (dev) and `9138934db4` (this branch), pushed 2026-10-30 |
| Changes on this branch since Addendum B | `b1dbf76e12` (Addendum B record); `9138934db4` M2 `BINARY p.name` → `CAST(p.name AS BINARY)` (MySQL 8.0.43 warning 1287; equivalence evidence in `execution.md` "Post-validation: M2 BINARY → CAST", Reviewer PASS after one docs-only FAIL) |
| Where | Worktree `MARLO-devmerge2` from `origin/dev`. No Maven in the main checkout; the local server ran on 8081 against the throwaway `zz_devmerge` |
| Merge size vs `dev` | 151 files, +7258 / −543. Besides this spec it carries 3 `staging` commits `dev` did not have (`ae2f150772`, `346a6c6a9b`, `76a3e063e8`: role labels, PMC/PMU → PIU), brought in by the earlier `staging` merge into this branch |

### Conflict resolution (owner-approved)

`dev` holds the deliverables and innovations redesign (A2-2607, `xKeCo/a2-2613`). 7 files conflicted. In the 6 FTL, 24
of the 26 hunks (diff3 count) were this spec's pure renames over regions the redesign rewrote.

| File | Resolution |
|---|---|
| `deliverableInfo.ftl`, `deliverableList.ftl`, `projectDeliverable.ftl`, `projectInnovation.ftl`, `innovationTemplates.ftl` | `dev`'s redesign wins in every hunk; its old names (`reportingActive`, `isProgressActive`, …) resolve through the T11a aliases until T11b |
| `deliverableMacros.ftl` (INT-2) | `[#if !progressPhase && !redesign]` (~385); `isSharedCluster = … && (!progressPhase)` plus `dev`'s `anySubmitted` line (~449). These are the only hunks that change behaviour; taking `dev`'s side fails `PhaseNameLiteralFtlTest` |
| `aiccra3.properties` | `deliverable.melia.commissioning.help=e.g. PIU` (staging's PIU, dev's "e.g.") |

The owner chose not to revert this spec's renames in those files to spare the redesign branches the conflicts
(that adaptation was measured to cut them to the 2 INT-2 hunks). Whoever reaches `staging` second resolves the
same hunks again; this resolution is the reference.

`dev` moved three times while the merge was prepared (`bba4a1620e`, `3135257ced`, `75f4ccda7f`). Each time the merge
was redone on the new tip and the new tree was proven equal to the reviewed tree plus exactly `dev`'s new commits
(whole-tree diff compared line for line).

### Gates

| Gate | Result |
|---|---|
| Clean compile | Maven exit 0; 2440 (marlo-data) + 1065 (marlo-web) + 118 test sources |
| Full suite `-am` | 1191 run, 0 failures, 0 errors (with the ProjectFocus stub fix below applied in the worktree; without it `dev`'s own test errors, as it does on `dev` alone) |
| Checkstyle, 61 Java files changed vs `dev` | `dev` 260 → merge 88; `[RemovedPhaseTypeMethod]` 150 → 0, `[PhaseNameLiteral]` 22 → 0. Tree-wide: 0 for both rules |
| Reviewer | PASS on the redone merge (resolution as approved, every changed line resolves to an existing method, none of `dev`'s new copy overwritten, `.properties` apostrophes doubled) |
| Render smoke, local 8081 | PASS: 11 pages 200, no FreeMarker error or raw key; Dissemination tab absent in plan and present in progress/reporting; shared-cluster trainees not locked in progress, locked in reporting; innovation required markers only in reporting; same counts as the first smoke |
| Last tree change (M2 `CAST`, docs) | SQL and Markdown only; covered by the M2 equivalence evidence, not by a new build |

### `dev`'s ProjectFocus test (W9)

`ProjectFocusManagerImplReplicationTest` (xKeCo, `6ec459d8bc`, branch `staging-front-upload`) stubs
`ProjectFocusDAO` and returns `null` for every method but `save`. With `staging`'s `d65ccdcb75` the manager calls
`findActiveByProjectProgramAndPhase`, so both tests error with a NullPointerException wherever the two meet (`dev`
today, `staging` later). Production is unaffected: the real query never returns `null`.

Because `dev` never flows into `staging`, the fix went where the test travels: commit `81ae461abe` on
`staging-front-upload`, pushed with the owner's approval. The stub answers that query with the DAO's filter
(active, project, program, phase) and returns an empty list for any other list method. Evidence: that branch alone
1107 run, 0 failures; merged with `staging` in a throwaway tree, 2 errors without the fix and 2/2 green with it. The
merge into `dev` does not carry it, so the test stays red on `dev` until that branch is merged into `dev` again (the
`dev` deploy does not run tests).

### DEV deploy (OPS-002, OPS-004)

Every push to `dev` now deploys to DEV (`marlo-dev-cicd.yml`, real deploy since `75f4ccda7f`; the build skips
tests). Run `41089045313` succeeded.

| Step | Evidence (owner ran the SELECTs on the DEV database) |
|---|---|
| Before: migrations | Last applied `2.6.0.20261029.0938`; M1 and M2 absent. M1/M2 carry lower versions, and MARLO starts Flyway with `setOutOfOrder(true)` (`MarloFlywayConfiguration.java:95`), so they still apply |
| Before: M1 capture | 30 rows `Planing` (units 45, 49–52, 6 each) |
| Before: M2 capture | 66 rows (unit 47: 18; units 49–52: 12 each), equal to the count predicted from the per-unit summary |
| Reversal prepared | Rule-based by unit (47: Planning/Progress/Reporting → POWB/UpKeep/AR; 49–52: Planning → AWPB, Reporting → AR) plus the 30 M1 ids. Valid only until new phases are created |
| After: migrations | `2.6.0.20261028.1817` and `2.6.0.20261029.0834`, both `success = 1`, applied 2026-10-30 16:28:54 |
| After: data | `Planing` rows 0. AICCRA_III phases 444–446 show Planning / Progress / Reporting - 2026; AICCRA keeps AWPB / Progress / AR |
| After: pages (read-only fetches, no `edit=true`) | Project 102093 deliverable list, deliverable 27311 and innovation 1775 in 444/445/446: all 200, no FreeMarker error, no raw key. Dissemination tab absent in 444, present in 445/446. Innovation visible required markers 7 / 5 / 7 (fewer in progress); deliverable 3 / 3 / 7 |

### Still owed at the `staging` merge

`staging` also receives branches that never went through `dev`, so the `dev` merge is not a rehearsal of it. At
that merge: compile, full suite, Checkstyle delta and a render smoke again; the release-day capture (OPS-004) on
the production databases; and T11b once the redesign is in `staging`.

## Addendum D — Re-validation after the staging merge with the A2-2613 redesign (2026-11-11)

> Written by the auditor (T3, `opus`, read-only on the code). It re-runs the gates on the new HEAD and audits what
> the `staging` merge brought in against the phase-type contract. Rows not named below stand as in §2–§12 and
> Addenda A–C.

**Verdict: PASS WITH WARNINGS stands. 0 FAIL, 0 BLOCKED, 2 new WARN, W9 closed.** Kevin's redesign (A2-2607 /
A2-2613) does not change how a phase type is decided, and does not break any variable the spec introduced. What
it leaves behind is the old-name debt T11b already plans for. T11b is now unblocked.

| Item | Value |
|---|---|
| Validated commit | `0fb0b1e68e` on `phase-type-unification`; tree identical to `d0db816942` (merge of `origin/staging` `460ecbd5be`) |
| `origin/staging` / `origin/main` | `460ecbd5be` / `105dc99d23` (PR #2731 carried `staging` to `main`; the redesign is on `main`, this spec is not) |
| History note | `73525a83e5` + `6f09567ef7` (a local merge that dropped the `staging` content) are on the branch; `0fb0b1e68e` restores the `d0db816942` tree without a force push. Neither commit is on `dev`, `staging` or `main` |
| Where | Worktree `MARLO-val`, detached at `0fb0b1e68e`, fresh (no prior `target/`). No Maven in the main checkout, no server started |
| DB access | SELECT only on `aiccradb1` and `aiccradb_actsave` |

### Gates (re-run by the auditor)

| Gate | Result |
|---|---|
| Clean compile | Maven exit 0; 6 (marlo-utils) + 2430 (marlo-data) + 1063 (marlo-web) + 116 test sources |
| Full suite `-am` | 1166 run, 0 failures, 0 errors, 0 skipped (surefire XML summed); `PhaseNameLiteralFtlTest` 4/0, `PhaseTypeEquivalenceTest` 15/0, `PhaseTypeCharacterizationTest` 18/0, `ProjectFocusManagerImplReplicationTest` 2/0 |
| Checkstyle, the PR's 58 Java files vs `origin/staging` | `staging` versions with `staging`'s config 86 → branch versions with the branch config 86. Delta 0 |
| Phase rules tree-wide | `RemovedPhaseTypeMethod` 0, `PhaseNameLiteral` 0. Both rules fire on probes (`b.isReportingActive()`; `phase.getName().equals("Progress")`), so 0 is a real 0 |
| `CHECKSTYLE.OFF` markers | Only the six T11a aliases in `BaseAction` (8068–8113) and their characterization test |
| Unchanged since the last audited commit `9138934db4` | M1, M2, `Phase.java` and the phase methods of `BaseAction`: no diff |
| Migration order | The PR adds only M1 and M2. `staging` already has `V2_6_0_20261029_0938` (after M2); `MarloFlywayConfiguration:95` runs `setOutOfOrder(true)`, the same situation proven on DEV (Addendum C) |

### What the redesign brought in, against the contract

| Area | Finding | Result |
|---|---|---|
| INT-2 (`deliverableMacros.ftl`) | `staging` / `main` carry `actualPhase.name != 'Progress'` at 412 and 456. The branch has `!progressPhase && !redesign` and `(!progressPhase)` | PASS |
| `menu-projects.ftl` preset toggle | `!reportingPhase` (the redesign dropped `completedPreProject \|\| projectEditLeader` on purpose) | PASS |
| `DeliverableValidator` "On-going at reporting" rule | Uses `action.isReportingPhase()` | PASS |
| Old names in FTL | 32 hits: 3 are §A3-type identifiers (`javascript-constants.ftl:30-31` JS variables fed from `reportingPhase` / `progressPhase`; `main-menu.ftl:4` local `reportingActiveMenu`); 29 are the redesign's `reportingActive` and `isProgressActive` in 6 files. All resolve through the T11a aliases. `origin/staging` has 226 hits; the branch leaves 32, the same count as `dev` | WARN (W11) |
| `actualPhase.upkeep` read directly | `deliverableList.ftl`, `projectDeliverable.ftl` (dissemination tabs), as before the redesign. Same value as `progressPhase` | PASS (cleanup candidate for T11b) |
| Phase name shown as text | `phaseLabel = actualPhase.name + year` in the deliverable and innovation lists. Display only; after M2 units 47–50 show `Planning` / `Progress` / `Reporting` instead of `POWB` / `UpKeep` / `AR`, which is the spec's intent. AICCRA is unchanged | PASS |
| New replication (Java) | `ProjectInnovationCoDeveloperManagerImpl` and `ProjectInnovationValueChainManagerImpl` add `replicationTarget()` with `APConstants.PLANNING/REPORTING.equals(phase.getDescription())`, the pattern of the other 106 managers. Requirements §9 "No `ManagerImpl` is edited" keeps managers out of scope | PASS (advisory A-D1) |
| Migrations from `staging` (11) | None reads or writes `phases.name`, `description` or `upkeep` | PASS |
| JS from `staging` | Only year comparisons (`data-phase-year`); no phase-type logic | PASS |
| Phase-related FTL vs `dev` | The branch and `dev` differ in 8 FTL, none phase-related (CSS/JS cache params, HellDots, captcha). Every phase-related template is byte-identical to the one rendered locally and on DEV in Addendum C | PASS (evidence carried) |

### Rows changed

| Row | Was | Now | Why |
|---|---|---|---|
| W9 (`ProjectFocusManagerImplReplicationTest`) | WARN | **Closed** | `81ae461abe` reached `staging` with the redesign; the test is 2/0 on this tree |
| T11b | Blocked on A2-2607 / A2-2613 reaching `staging` | **Unblocked, pending** | Both are on `staging` `460ecbd5be` (and on `main`) |

### New WARN

| # | Finding | Recommendation |
|---|---|---|
| W11 | FN-005's AC grep is not clean: 29 old-name uses from the redesign (`deliverableList.ftl` 9, `deliverableInfo.ftl` 3, `projectDeliverable.ftl` 2, `deliverableMacros.ftl` 5, `innovationTemplates.ftl` 1 + the `isProgressActive` local at 121 with 7 uses, `projectInnovation.ftl` 113). Allowed only by the time-limited T11a exception | Run T11b next, on this branch or right after it merges to `staging`. T11b is the archive condition stated in Addendum A |
| W12 | The render smoke owed at the `staging` merge (Addendum C) was not re-run on this tree. It rests on byte-identical phase templates (see the table above) and unchanged phase Java | Verify on the `staging` environment after the merge: migrations applied, 0 `Planing` rows, names per unit, one deliverable and one innovation in plan / progress / reporting. Together with W2 (OPS-004 capture on production) |

### Advisory (not gating)

| # | Note |
|---|---|
| A-D1 | The two new managers repeat the `getDescription()` replication pattern. A save made *in* a phase still described `Planing` does not replicate. Today those phases are AWPB / Progress 2028–2030 of units 45 and 50 (local copies), none editable or visible. M1 removes the typo. Feed the pattern into `enhancement/phase-cycle-centralization` |
| A-D2 | Until this spec ships, `main` decides INT-2 by name. In unit 47 the progress phases are still named `UpKeep` (445, 448), so `main` would treat them as non-progress. On `aiccradb1` they are neither editable nor visible, so no user sees it today. Shipping this branch (code + M2) removes the case |
| A-D3 | The redesign moved the 2019 lock to `crpPhases.ftl:224`; earlier rows of this report cite `:227` as the tree stood then. The contract documents now cite it by content (requirements §9, 2026-11-12); the FTL test already matched by content, so no gate changed |

**Archive readiness:** not yet. Archive after T11b (W11), with W1–W8 accepted or ticketed, and W12 / W2 closed
at the `staging` deploy. The branch itself is ready to merge into `staging` (0 conflicts).

## Addendum E — 2026-12-14 pre-prod validation

> Written by the auditor (T3, `opus`, read-only on the code; the Implementers were `sonnet`). Purpose: an independent
> verdict on promoting this branch to `staging` and then to production. Rows not named below stand as in §2–§12
> and Addenda A–D.

**Verdict: READY WITH CONDITIONS. 0 FAIL, 0 BLOCKED, 7 release conditions (C1–C7), 9 non-blocking WARN /
advisory items.** The code is complete: T11b closed W11, the FN-005 grep is now clean, and the gates and the browser
E2E are green on this HEAD. Nothing in the code blocks a merge into `staging`. What is still owed is release work
on real databases: the production read of OPS-003, the OPS-004 captures, the OPS-002 draft listing, and the
`staging` render smoke (W12). It must be done in order (see "Pre-release steps").

| Item | Value |
|---|---|
| Validated commit | `36ade10461` on `phase-type-unification` (worktree `MARLO-ptu-prod`), 3 local commits ahead of the remote branch: `33710909c1` merge of `origin/staging` `03def97401`, `824aa70bed` T11b, `36ade10461` Addendum E record |
| `origin/staging` / `origin/main` | `03def97401` (an ancestor of HEAD) / `1830d2efbe`. The spec is **not** on `main` (`9e2a9ed838` is not an ancestor) |
| Branch vs `staging` | 150 files, +7376 / −533; the only non-doc, non-Java, non-FTL files are the two migrations and the two Checkstyle XML files |
| How | Static only: `git diff origin/staging...HEAD`, greps, reading the evidence. **No Maven, no cargo, no run script, nothing on port 8080, no DB access.** The running instance was not touched |
| Evidence reused (measured today on this HEAD, not re-run) | `execution.md` Addendum E and `test-report.md` "2026-12-14 browser E2E (pre-prod)" |

### Gates (reported as evidence, not re-run)

| Gate | Result | Source |
|---|---|---|
| Clean compile | PASS: 2434 (marlo-data) / 1077 (marlo-web) / 175 test sources | `execution.md` E1/E2, non-author re-run by the Leader |
| Unit tests `-am` | PASS: 1763 run, 0 failures, 0 errors, 6 skipped (`PhantomJsRenderingTest`) | same |
| Checkstyle delta vs HEAD | PASS: 0; the four rule ids are 0 tree-wide, and the probe fires each | same |
| FreeMarker parse | PASS: the 6 changed FTL parse; the negative control is red | same |
| `PhaseNameLiteralFtlTest` | PASS: 4/4 | same |
| M1 / M2 on the throwaway `zz_ptu_prod` | PASS: M1 changed 6 `Planing` rows to `Planning`; M2 renamed 18 rows of unit 47; unit 45 untouched | brief / `test-report.md` §1 |
| Browser E2E | PASS: 8 screens × 6 phases × 2 units, 38 saves persisted, no PRODUCT_BUG | `test-report.md` |

### Static checks done by the auditor

| Check | Result | Evidence |
|---|---|---|
| FN-005 / NF-003 AC grep (old method and property names) over `marlo-web/src/main`, `src/test`, `marlo-data/src/main` | **PASS, no exception left.** Only the §A3 identifiers remain: `struts-json.xml:79`, `javascript-constants.ftl:30-31` (the left-hand JS names), the comment of the `V2_6_0_20260930_0948` migration, and JS readers | `grep -rnwE` as run |
| T11b exemption gone | PASS: 0 `CHECKSTYLE.OFF` in Java; no `SuppressWithNearbyCommentFilter` in `marlo-checkstyle.xml` | grep |
| Phase-name literal comparisons in FTL / JS | PASS: only `crpPhases.ftl:224` `(phase.name == "POWB")`, the allowed 2019 lock | grep for `==`/`!=` against `AR`/`POWB`/`AWPB`/`UpKeep`/`Progress` |
| Phase-name literals in Java / HQL / SQL outside `rest/` and migrations | PASS: only `APConstants.POWB_ACRONYM`, which is used once, in a summary **file name** (display) | grep |
| `ProjectSubmissionAction:362` (staging's new PDF step) | PASS: `isPlanningActive()` became `isPlanningPhase() \|\| isProgressPhase()`, which is the FN-001 cycle form | diff vs `origin/staging` |
| M1 / M2 checksums | PASS: both are byte-identical to `origin/dev`, where DEV applied them on 2026-10-30, so Flyway will see no checksum mismatch there. Their last change is `9138934db4` (CAST), from before the DEV deploy | `git log`, `git diff origin/dev HEAD` |
| Flyway order | PASS: `MarloFlywayConfiguration:94-96` runs `repair()`, `setOutOfOrder(true)` and `migrate()` while the Spring context starts. M1/M2 sort before staging's six later migrations and before `main`'s; out-of-order applies them, as proven on DEV | source |

### Findings F1–F3 of the E2E, checked statically

| # | Claim in `test-report.md` | Auditor check | Result |
|---|---|---|---|
| F1 | `InstantiatingNullHandler` ERROR, `ConversionNotSupportedException … ExpectedStudies … property 'expectedStudies'`. Claimed pre-existing, not reproduced on staging | The mechanism: `struts.xml:9-12` sets `StrutsSpringObjectFactory` with `autoWire = name`, so a model object that `InstantiatingNullHandler` builds is autowired by name. `Project` has `setExpectedStudies(...)`, and the `@RestController` bean `rest.controller.v2.controllist.ExpectedStudies` has the same bean name. **None of these differs between `origin/staging` and HEAD:** the branch changes no `.xml` other than the two Checkstyle files, no `.properties`, nothing under `rest/`, no model class except `Phase.java` (+26 lines, the type methods), and no Spring configuration class. `DeliverableAction` changes only phase-type calls (`isReportingActive() \|\| isUpKeepActive()` → `isReportingPhase() \|\| isProgressPhase()`, and so on). Among setters, only `BaseAction.setPlanningActive` and `setReportingActive` were removed, and both were write-only | **Pre-existence confirmed statically** (WARN, not caused by this branch). Not confirmed at runtime: no staging log was read. Non-blocking: log noise only, and every save persisted |
| F2 | `HibernateAuditLogListener` lazy-proxy WARN | `HibernateAuditLogListener`, `ProjectActivitiesAction` and `ActivityManagerImpl` are not in the diff | Pre-existing, confirmed. Non-blocking |
| F3 | `project.oicrList.redesign.continued=OICR {0} continues in AR {1}` hardcodes `AR` | `global.properties:3690` is identical on `origin/staging` (the branch changes no `.properties`); it is used at `projectStudies.ftl:75`, a line the branch does not change | **Pre-existing, confirmed.** INT-1 exposes it for unit 47 (users see "continues in AR 2026" while the phase is named "Reporting"). WARN, non-blocking. The cheapest fix is an override in `custom/aiccra3.properties`; the clean fix derives the name from the next phase |

### Leader's open questions

| Item | Auditor reading | Result |
|---|---|---|
| `PhaseNameSiteTruthTableTest:692-694`, row `ProjectSubmissionAction:304` | Staging removed the `!isPlanningActive()` guard at old line 304, so the row now pins an expression that no longer exists in the source. It still passes because the table compares two lambdas. The live site (`:362`) has no row of its own, but its form, plan or progress, is the FN-001 cycle that `PhaseTypeEquivalenceTest` covers | WARN (stale test, not a behaviour gap). Follow-up: remove the row or retarget it to `:362` |
| `ProjectExpectedStudyInfoManagerImpl:173-175` decides by `getDescription()` | The file is identical to `origin/staging`; the pattern is A-D1, and managers are out of scope (requirements §4, §7). After M1, `description` is consistent, so the result equals plan-or-progress / reporting. **Before** M1 a `Planing` phase skips replication, but M1 ships in the same WAR and runs before the context serves | Advisory. Not blocking. Feed into `phase-cycle-centralization` |
| `actualPhase.upkeep` read directly at `deliverableList.ftl:32` and `projectDeliverable.ftl:32` | `(reportingPhase \|\| actualPhase.upkeep)…!false`. It equals `reportingPhase \|\| progressPhase` on every phase that OPS-003 allows. It is not a name comparison, so FN-005 and NF-006 hold. The E2E shows the tabs and the FAIR legend correct in all six phases | Advisory (consistency). Not blocking |
| `projectInnovation.ftl:113` `[#assign isProgressPhase = action.isProgressPhase() /]` with no reader | Dead assign, harmless; it shadows no macro local (the local at `innovationTemplates.ftl:121` lives in another scope) | Advisory. Not blocking |

### Operations requirements against the release

| Req | State | Result |
|---|---|---|
| OPS-001: M2 never reaches a DB before the code | Code and M2 ship in **one WAR**, and Flyway runs inside the Spring context start, before any request is served, so on one instance the order holds by construction. The M2 header states the dependency (AC OPS-001), and M2 sorts after T11/T12 (T11b only removed name-free aliases). **Gap:** production is several EC2 instances (`docs/infrastructure.md` §1). The first instance to restart applies M2 while the other instances still run `main`'s name-based code (`isPOWB()` matches only `POWB` / `AWPB`; INT-2 matches the name `Progress`) against renamed unit-47 rows. The same holds in reverse for a WAR rollback: `backup/ROOT.war` brought back after M2 meets renamed rows | **WARN → condition C5/C7** |
| OPS-002: autosave drafts of renamed units | The command exists (`execution.md` T13 "Release checklist for M2", step 2) and the M2 header points to it. It has not been run on production. Locally it found 2 drafts, so an empty listing is not a safe assumption. If each instance has its own autosave folder, run it on each | **WARN → condition C3** |
| OPS-003: production `description` / `upkeep` combinations | Still run only on local copies (W1). No phase code has reached production yet, so the requirement can still be met, but only before the deploy | **WARN → condition C1 (blocking)** |
| OPS-004: capture rows before each migration | **A release checklist exists** (`execution.md` T13), but: (a) it is titled "for M2" and its step 1 captures only M2; M1's capture SELECT lives only in the M1 header; (b) its SQL still uses `BINARY p.name`, while M2 now uses `CAST(p.name AS BINARY)`. Both forms give the same result on MySQL 8, but `BINARY` raises warning 1287; (c) it says nothing about the `staging` database, which receives M1/M2 first | **WARN → condition C2.** Use the M1 and M2 header SELECTs as the capture source of truth |
| OQ2 / OQ3 | OQ2 was answered by the owner (no external reader of `phases.name`). For OQ3 the residual production `qa_innovations_data` shape check is step 3 of the checklist, not yet run | **WARN → condition C4** |

### Carried WARN status

| # | Was | Now |
|---|---|---|
| W1 | Open | **Open, blocking for production** (C1) |
| W2 | Open | **Open, blocking for production** (C2–C4) |
| W3, W4 | Open (accept) | Unchanged; the browser E2E now covers the deliverable, study, innovation, activities, locations and contributions-list screens in all three phase types on both units, which narrows W4 |
| W8 | Open | Unchanged: shared-file items for `staging` (PRD / TRD wording) |
| W11 | Open | **Closed** by T11b (`824aa70bed`); grep above |
| W12 | Open | **Open, blocking for production** (C6). Today's local E2E on this exact HEAD reduces the risk, but it ran on a throwaway copy, not on the governed `staging` environment |

### New items

| # | Result | Finding | Blocks promotion? |
|---|---|---|---|
| W13 | WARN | Multi-instance deploy window and WAR rollback after M2 (OPS-001 at environment level, see above) | Yes, as procedure: C5 / C7 |
| W14 | WARN | Release checklist incomplete: no M1 capture step, `BINARY` instead of `CAST`, no `staging` DB capture | Yes, as procedure: C2 |
| W15 | WARN | F1 pre-existing, confirmed statically only | No |
| W16 | WARN | F3 hardcoded `AR` in a toast for units after AICCRA | No (cosmetic; can ship before or after) |
| W17 | WARN | Stale truth-table row `ProjectSubmissionAction:304` | No |
| W18 | WARN | E2E GAP: the Contributions **form** (`contributionCrp.do`) was not exercised; project submission was not triggered (by design: it sends real mail) | No. Cover it in the `staging` smoke (C6) |
| W19 | WARN | Process: PRD §7.3.4 requires validation in **Test** (CIAT Palmira) before `staging`. No Test deployment is recorded. DEV (Addendum C) ran an older tree, before the staging sync and T11b | Owner decision. The rule is constitutional; waive it explicitly or deploy to Test first |
| W20 | WARN | Tracking: Jira A2-2738 is "Released Into Live", but no commit of this spec is on `main` | No. Fix the Jira status, and only the owner drives transitions |
| A-E1 | Advisory | Promoting `staging` → `main` also carries 70 non-merge commits from other work (85 commits in all) and one more migration (`V2_6_0_20261130_1534`). This validation covers only this spec | Not this spec's verdict; the owner's release call |
| A-E2 | Advisory | `actualPhase.upkeep` direct reads, the unused assign at `projectInnovation.ftl:113`, and `ProjectExpectedStudyInfoManagerImpl` by `description` | No |

### Pre-release steps for production (ordered)

1. **Merge to `staging`** (after the owner approves the push). Before the push, on the `staging` DB: run the M1
   and M2 capture SELECTs from the migration headers and keep the output (C2, staging half).
2. **Staging smoke (W12, C6)** after the Jenkins deploy: `flyway_schema_history` holds `2.6.0.20261028.1817` and
   `2.6.0.20261029.0834` with `success = 1`; `SELECT COUNT(*) FROM phases WHERE description='Planing'` = 0; unit
   47 shows Planning / Progress / Reporting and AICCRA shows AWPB / Progress / AR. One deliverable (tabs, INT-2),
   one study, one innovation and the contributions form (W18), each in plan, progress and reporting. No FreeMarker
   error in the log.
3. **OPS-003 on production, read-only (C1, blocking):**
   `SELECT description, upkeep, COUNT(*) FROM phases GROUP BY 1, 2;` The only combinations allowed are
   `Planning/0`, `Planning/1`, `Reporting/0` and `Planing/*`. Anything else stops the release.
4. **OQ4 part 2 / OQ3 on production, read-only (C4):** the `Planing` count; rows whose name disagrees with their
   type; units after AICCRA that hold `AWPB` / `Progress`; and
   `SELECT phase_name, phase_year, COUNT(*) FROM qa_innovations_data GROUP BY 1, 2` (expected: `AR | 2019` only).
5. **In the release window, just before the `main` push (C2):** run the M1 capture
   (`SELECT id, description FROM phases WHERE description = 'Planing'`) and the M2 capture (the `CAST` SELECT in the
   M2 header) on production. Record both in the release notes; they are the only rollback source.
6. **Autosave drafts (C3):** compute the acronyms after AICCRA on production. List the drafts matching
   `_(POWB|AWPB|UpKeep|AR)_<year>_(<acronyms>)_` on **every** instance's autosave folder, and record the listing.
   Rename each hit to the new phase name before users resume.
7. **Deploy (C5):** promote `staging` → `main` (the owner's call; never by an agent). Restart **all** instances that
   run `marlo-web` in the same short window, preferably with users locked out (a maintenance notice), so that no
   old-code instance serves renamed rows.
8. **Verify:** re-run both capture SELECTs → 0 rows; `Planing` = 0; spot-check unit 47's phase selector and one
   unit-47 deliverable in its progress phase (INT-2 unlocked).
9. **Rollback rule (C7):** never put `backup/ROOT.war` back alone. First restore each `(id, name)` and
   `(id, description)` from step 5, then the WAR. Never reverse by type.
10. **After release, not blocking:** fix F3 (W16); remove or retarget the stale truth-table row (W17); move A2-2738
    to its true status (W20); the W8 shared-file items on `staging`; then `/akili-archive`.

### Archive readiness

Not yet. Every task is `[x]` (T11b done). Archive after the production release closes C1–C7, with W3, W4 and
W15–W20 accepted or ticketed.
