# Retire The COVID-19 Impact Section — Tasks

**Spec ID:** CHG-RETIRE-COVID19
**Status:** Done — archived 2026-12-10
**Owner:** Kenji Tanaka
**Last Updated:** 2026-12-10
**Implements design:** docs/specs/changes/retire-covid19-impact-section/design.md
**Branching:** `staging`, by the user's choice for this session's work
**Target merge:** already on `staging`; promoted to `main` per the release process

---

## 1. Execution Context

| Item | Value |
|---|---|
| Java | 17 — `scripts/run-marlo-java17.sh` only for the manual checks, never while another agent builds (`CLAUDE.md` → *Concurrency*) |
| Compile gate | `~/.claude/skills/marlo-verify/scripts/clean-compile.sh` (clean recompile of marlo-data + marlo-web) |
| Checkstyle gate | `~/.claude/skills/marlo-verify/scripts/checkstyle.sh --baseline <changed .java files>` — delta must be 0 |
| Hygiene gate | `~/.claude/skills/marlo-verify/scripts/java-hygiene-check.sh` |
| Local DB | `aiccradb1`–`aiccradb4`, read-only except a throwaway schema created and dropped by T04 |
| Unit tests | Not claimed: no test covers this feature (`grep -rln "ProjectImpacts\|Covid19" marlo-*/src/test` → 0) |

## 2. Pre-flight Checklist

- [x] `requirements.md` and `design.md` approved; `judgment.md` reads `JUDGMENT: APPROVED ✅`. — Evidence:
      `execution.md` → *Pre-flight* "Confirmed"; `judgment.md` closes on `JUDGMENT: APPROVED ✅` (round 1 of 2).
- [x] Working tree clean apart from the user's own `docs/specs/bugfix/activities-save-performance/`, which no task touches.
      — Evidence: `execution.md` → *Pre-flight* "Confirmed (`git status --short` empty)", at `dc16189ea6`.
- [ ] **Baseline for FN-004**: record the project menu entries and completeness marks of one AICCRA project from the
      currently deployed test environment, or from a local run taken before T01. Owner: the user, at the first HITL pause.
      — not captured; waived at archive (2026-12-10): the change reached `staging` in `8eb54b733d` (2026-10-01) with
      this item still pending, and the completeness logic it would be compared against was changed on purpose
      afterwards (`d5538b6e5f` … `dbcb21ae57`, 2026-10-23..25), so no faithful before-state can be taken any more.

## 3. Task List

### [x] CHG-RETIRE-COVID19-T01 — Remove the screen, the report and their routes

- **Size:** S · **Depends on:** none · **Module:** marlo-web
- **Requirements:** FN-002, FN-003 (scenario *Summaries board*; scenario *Retired routes* — route removal only, the
  404 is observed in T05)
- **Design:** §3 marlo-web, §5, §9, DD-1
- **Files touched:**
  - delete `action/projects/ProjectImpactsAction.java`, `action/summaries/ImpactCovid19SummaryAction.java`
  - delete `webapp/WEB-INF/crp/views/projects/projectImpacts.ftl`, `webapp/crp/js/projects/projectImpacts.js`,
    `resources/pentaho/crp/ImpactCovid19.prpt`
  - edit `resources/struts-projects.xml` — remove `{crp}/impacts` and `{crp}/impactCovid19Summary`
  - edit `webapp/WEB-INF/crp/views/projects/menu-projects.ftl` — remove the `covid19` entry (line 38)
  - edit `webapp/WEB-INF/crp/views/summaries/boardSummaries.ftl` — remove the report card (line 74)
- **Constitutional checks:** keep each file's line endings — `menu-projects.ftl` and `boardSummaries.ftl` are LF
  (`grep -c $'\r'` → 0 for both at `12e063e323`); `struts-projects.xml` is checked the same way before editing.
- **Tests:** none exist; see Verification.
- **Done when:** clean recompile succeeds, and the sweep below returns no hit outside the i18n keys owned by T05.
- **Verification:**
  - `grep -rnI -E "ProjectImpactsAction|ImpactCovid19SummaryAction|projectImpacts\.(ftl|js)|ImpactCovid19\.prpt|impactCovid19Summary|'covid19'|\{crp\}/impacts\b" marlo-web/src/main` → only the
    i18n keys `summaries.board.report.impactCovid19Summary[.description]` in `global.properties` and the
    `custom/*.properties` files (owned by T05, DD-4); quote the unfiltered result, then the same command piped through
    `grep -v '\.properties:'` → 0 hits. *(Amended 2026-10-01 at execute time; was "→ 0 hits", which DD-4 and the
    T01 → T05 order made unreachable — see `execution.md` T01.)*
  - Clean recompile of marlo-data + marlo-web: BUILD SUCCESS.
- **Falsifier:** restoring only the `covid19` line in `menu-projects.ftl` makes the sweep return 1 hit while the build
  stays green — the grep, not the compiler, is the gate for FTL and XML.
- **Red run:** n/a — no automated test exists for this surface.
- **Disqualifier:** a sweep run with a pattern other than the one above, or scoped to fewer directories, is not
  evidence; quote the command as run.
- **Consumers:** `menu-projects.ftl:38` and `boardSummaries.ftl:74` are the only readers of the two screens (P-5);
  `ProjectImpactsAction.java:295` is the only reader of `Permission.PROJECT_COVID19_*` (P-6), deleted here.
- **Review:** `checklist` — whole-file deletions plus three small edits; the grep and the compile carry the evidence.
- **Skills:** `marlo-verify`.

### [x] CHG-RETIRE-COVID19-T02 — Remove the section from web validation and completeness

- **Size:** M · **Depends on:** T01 · **Module:** marlo-web
- **Requirements:** FN-001 (scenarios *Project menu of an active unit* and *A stale section name reaches the
  validator*, including `BUT it must NOT change the completeness of any project` and `AND IT MUST NOT raise a server
  error`), FN-004
- **Design:** §3 marlo-web, §7, DD-5, P-3, P-4
- **Files touched:**
  - delete `validation/projects/ProjectImpactsValidator.java`
  - edit `validation/projects/ProjectSectionValidator.java` — remove `validateProjectImpactCovid()`, the
    `ProjectImpactsManager` and `ProjectImpactsValidator` fields, constructor parameters and imports
  - edit `validation/BaseValidator.java` — remove the `saveMissingFields(ProjectImpacts, …)` overload and its import
  - edit `action/json/project/ValidateProjectSectionAction.java` — remove both `case IMPACTS` blocks (`:136`, `:538`)
  - edit `action/BaseAction.java` — remove `isYearToShowSectionCovid19()`
  - edit `config/APConstants.java` — remove `CRP_COVID_REQUIRED`, `CRP_SHOW_SECTION_IMPACT_COVID19`,
    `CRP_SHOW_SECTION_IMPACT_COVID19_RANGES_YEARS`
- **Constitutional checks:** save pipeline of every surviving section untouched (Hard rule 2).
- **Tests:** none exist; see Verification.
- **Done when:** clean recompile, Checkstyle delta 0 and the hygiene check are all green; the diff of
  `ValidateProjectSectionAction` and `ProjectSectionValidator` touches only `IMPACTS` / impact-covid lines.
- **Verification:**
  - Clean recompile of marlo-data + marlo-web: BUILD SUCCESS.
  - `checkstyle.sh --baseline` on the five edited Java files: delta 0.
  - `java-hygiene-check.sh`: no `FIX` line (pre-existing findings in these files are fixed or reported, per the skill).
  - `git diff -U0` of `ValidateProjectSectionAction.java` and `ProjectSectionValidator.java`: every removed line
    belongs to the impacts/COVID branch — read and quoted in the task report.
  - `ValidateProjectSectionAction.java:709` still sets `validSection` from `ProjectSectionStatusEnum.value(…) != null`
    before any `switch` (unchanged line, re-read).
- **Falsifier:** removing the `IMPACTS` enum value in T03 while one `case IMPACTS` is left here makes the T03 compile
  red; deleting a neighbouring `case` by mistake shows up in the `git diff -U0` read.
- **Red run:** n/a — no automated test exists for section validation.
- **Disqualifier:** a green compile does not prove FN-004. The FN-004 claim rests on the diff read above plus the
  T05 human check; if the diff removes any line outside the impacts branch, the task is not done.
- **Consumers:** `ProjectLeaderEditAction.java:94` iterates `ProjectSectionStatusEnum.values()` with no `IMPACTS`
  case; `BaseAction.java:4906` and `:6819` guard `value() == null` (P-4). `menu-projects.ftl:38`, the only caller of
  `isYearToShowSectionCovid19()`, is removed by T01.
- **Review:** `full` — touches `BaseAction`, `BaseValidator` and the section validator that every project section
  shares.
- **Skills:** `marlo-verify`, `error-handling-patterns`.

### [x] CHG-RETIRE-COVID19-T03 — Remove the persistence layer in marlo-data

- **Size:** M · **Depends on:** T02 · **Module:** marlo-data
- **Requirements:** FN-001, NF-002, DA-004 (tables kept, only unmapped)
- **Design:** §3 marlo-data, §4 *Entity changes*, DD-2, DD-5, P-7
- **Files touched:**
  - delete `data/model/ProjectImpacts.java`, `ProjectImpactsCategories.java`, `ReportProjectImpactsCovid19DTO.java`
  - delete `data/dao/ProjectImpactsDAO.java`, `ProjectImpactsCategoriesDAO.java`, `mysql/ProjectImpactsMySQLDAO.java`,
    `mysql/ProjectImpactsCategoriesMySQLDAO.java`
  - delete `data/manager/ProjectImpactsManager.java`, `ProjectImpactsCategoriesManager.java`,
    `impl/ProjectImpactsManagerImpl.java`, `impl/ProjectImpactsCategoriesManagerImpl.java`
  - delete `resources/xmls/ProjectImpacts.hbm.xml`, `ProjectImpactsCategories.hbm.xml`
  - edit `data/model/SectionStatus.java` — field, getter, setter and the `toString()` term (`:67`, `:127`,
    `:219-220`, `:271`)
  - edit `data/dao/SectionStatusDAO.java`, `mysql/SectionStatusMySQLDAO.java`, `data/manager/SectionStatusManager.java`,
    `impl/SectionStatusManagerImpl.java` — remove `getSectionStatusByProjectImpacts()`
  - edit `resources/xmls/SectionStatuses.hbm.xml` — remove the `projectImpact` association
  - edit `resources/hibernate.cfg.xml` — remove the two mapping entries
  - edit `data/model/ProjectSectionStatusEnum.java` — remove `IMPACTS("impacts")`
  - edit `config/APConstants.java` — remove the two `CRP_SHOW_SECTION_IMPACT_COVID19*` constants
  - edit `security/Permission.java` — remove `PROJECT_COVID19_BASE_PERMISSION`, `PROJECT_COVID19_EDIT_PERMISSION`
- **Constitutional checks:** constants removed from **both** `APConstants` files between T02 and T03 (Hard rule 4).
- **Tests:** none exist; see Verification.
- **Done when:** clean recompile, Checkstyle delta 0 and the hygiene check are all green, and the sweep returns 0.
- **Verification:**
  - Clean recompile of marlo-data + marlo-web: BUILD SUCCESS, with the file counts printed by the script (a
    marlo-web count far below the usual ~1,046 means stale classes were reused and the run is not evidence).
  - `grep -rnI -E "ProjectImpacts|project_impact|IMPACTS\(|PROJECT_COVID19|CRP_SHOW_SECTION_IMPACT_COVID19" marlo-data/src/main marlo-web/src/main | grep -v "/database/"` → 0 hits.
  - `checkstyle.sh --baseline` on the edited Java files: delta 0.
- **Falsifier:** leaving the `ProjectImpacts.hbm.xml` entry in `hibernate.cfg.xml` after deleting the class compiles
  but fails at Hibernate start-up — the grep above catches it (`ProjectImpacts` in `hibernate.cfg.xml` → 1 hit);
  leaving the `toString()` term makes the compile red.
- **Red run:** n/a — no automated test exists for the mappings.
- **Disqualifier:** an incremental compile is not evidence (`marlo-verify` Gate 1); only the clean recompile counts.
- **Consumers:** every consumer of the deleted symbols is inside T01–T03 (P-3); no Spring XML bean wiring
  (annotation-driven, both judges).
- **Review:** `checklist` — deletions of self-contained classes plus mechanical edits; compile and grep carry the
  evidence.
- **Skills:** `marlo-verify`.

### [x] CHG-RETIRE-COVID19-T04 — Migration that removes the configuration rows

- **Size:** S · **Depends on:** none (applies with the same deploy) · **Module:** marlo-web (migrations)
- **Requirements:** DA-001, DA-002, DA-003, DA-004, MIG-001 (scenarios *First run of the migration* — including
  `AND IT MUST match rows by key, permission string or section name` — and *Second run, or a database without the
  rows* — including `BUT it must NOT delete a parameter or permission whose key merely starts with a retired key`)
- **Design:** §4, §8, DD-3, DD-6, P-8, P-12
- **Files touched:** new `V2_6_0_<YYYYMMDD>_<HHMM>__RetireCovid19ImpactSection.sql`, name from
  `~/.claude/skills/marlo-migration/scripts/new-migration.sh RetireCovid19ImpactSection`.
- **Constitutional checks:** real-clock filename (Hard rule 5); DML only; no id, global unit or user assumed.
- **Tests:** two runs on a throwaway schema, below.
- **Done when:** the table below is filled from the two runs and matches the expected counts.
- **Verification:** create `zz_mig_test` with `CREATE TABLE … LIKE` + `INSERT … SELECT` copies from `aiccradb2` of
  `parameters`, `custom_parameters`, `permissions`, `role_permissions`, `center_role_permissions`, `section_statuses`,
  `project_impacts`, `project_impacts_categories`; re-add the five FKs of P-8; add decoys — a parameter
  `crp_covid_required_other`, a permission `crp:{0}:project:{1}:impactsOther` with one role grant, and one
  `section_statuses` row named `impacts` (the environment-we-cannot-see case). Run the migration twice; record, before
  and after each run: rows of the three keys, the two permissions, their grants, `impacts` statuses, both decoys,
  `project_impacts` (9) and `project_impacts_categories` (5). `DROP DATABASE zz_mig_test`; confirm it is gone.
  Expected: run 1 removes 3 keys × 3 types, their `custom_parameters`, 2 permissions, 276 grants (in `aiccradb2`),
  and the synthetic `impacts` status; decoys and both data tables unchanged; run 2 changes 0 rows.
- **Falsifier:** replacing one `=` with `LIKE '<key>%'` deletes a decoy — the decoy count drops from 1 to 0 and the
  task fails; swapping the `custom_parameters` and `parameters` deletes makes run 1 fail on the FK
  (`custom_parameters_ibfk_1` is `ON DELETE RESTRICT`). *(Amended 2026-10-01 at execute time; was "swapping the
  `role_permissions` and `permissions` deletes makes run 1 fail on the FK" — false on the real schema, whose two grant
  FKs are `ON DELETE CASCADE`; see `execution.md` T04. The explicit child-first order stays, since an unseen
  environment may lack the cascade.)*
- **Red run:** execute the falsifier above once on the throwaway schema and record the red result before
  reverting it.
- **Independent re-run (2026-10-01, review pass):** the migration was executed again from scratch, because the
  earlier `[x]` was taken on trust rather than reproduced. Throwaway schema `marlo_mig_test`, built from `aiccradb2`
  with the eight tables involved and the **five** foreign keys that bear on this migration recreated with their real
  `DELETE_RULE` (`custom_parameters_ibfk_1` NO ACTION, the two grant FKs CASCADE, `section_statuses_impacts` and
  `project_impact_categories` NO ACTION). Those five are the complete set: an `information_schema` sweep confirms
  nothing else in the schema references `section_statuses`, `custom_parameters`, `role_permissions` or
  `center_role_permissions`, so no incoming FK can break a delete unseen. Dropped afterwards; the five real
  databases were only ever read.
  - *Seeded decoys:* `crp_covid_required_other` and `crp_show_section_impact_covid19_extra` in `parameters`, the
    permission `crp:{0}:project:{1}:impactsOther` with 5 `role_permissions` grants, and one synthetic
    `section_name='impacts'` row pointing at a real `project_impacts` id (none occurs naturally).
  - *Run 1:* 276 / 0 / 2 / 53 / 9 / 1 rows — role_permissions, center_role_permissions, permissions,
    custom_parameters, parameters, section_statuses. No error.
  - *After run 1:* all five targets at 0; **all 8 decoys intact**; `project_impacts` still 9 and
    `project_impacts_categories` still 5; `section_statuses` 28487 → 28486, i.e. only the synthetic row; 0 orphaned
    `custom_parameters` and 0 orphaned `role_permissions`.
  - *Run 2:* **0 rows on all six statements** — idempotent.
  - *Red run A (delete order):* running the `parameters` delete before `custom_parameters` fails with
    `ERROR 1451 ... CONSTRAINT custom_parameters_ibfk_1`. The child-first order is load-bearing, not stylistic.
  - *Red run B (exact match):* swapping `IN` for `LIKE 'crp_show_section_impact_covid19%' OR LIKE
    'crp_covid_required%'` drops both parameter decoys (2 → 0), and `LIKE 'crp:{0}:project:{1}:impacts%'` drops the
    permission decoy (1 → 0). Under the shipped `IN`, all three survive — so the decoys genuinely discriminate.
- **Disqualifier:** a run on copies without the FKs does not test the delete order; a run where the "before" count
  of a target is 0 proves nothing about that target; a run against `aiccradb1`–`4` themselves is forbidden.
- **Consumers:** `GlobalUnitCreationManagerImpl.createGlobalUnit()` → `cloneRolePermissionsByAcronym` reads the
  deleted grants (P-9); it clones nothing for them afterwards.
- **Review:** `full` — data deletion on every environment, including one no one here can see.
- **Skills:** `marlo-migration`, `marlo-verify`.

### [x] CHG-RETIRE-COVID19-T05 — i18n, documentation and closing sweep

- **Size:** S · **Depends on:** T01, T02, T03, T04 · **Module:** marlo-web, docs
- **Requirements:** NF-001 (scenario *Closing sweep*, including `AND IT MUST be run and quoted`), FN-003 (the 404
  observation), FN-004 (human check)
- **Design:** DD-4, §3 *Documentation*, P-10, P-11, P-13
- **Files touched:** `resources/global.properties`, the `custom/*.properties` that hold the keys, `docs/ux-ui/design.md`
  (line 161 only).
- **Tests:** none exist; see Verification.
- **Done when:** every step below has its output quoted in the task report.
- **Verification:**
  1. **i18n (DD-4):** for each candidate key (`breadCrumb.menu.projectImpacts`, `projects.menu.impacts.covid19`,
     `summaries.board.report.impactCovid19Summary*`, `projects.impacts.*`, `summaries.impacts.*`), run
     `grep -rnI "<key>" marlo-web/src/main marlo-data/src/main | grep -v "\.properties:"` and delete the key from every
     `.properties` file only when it returns 0. Dynamic prefixes: `breadCrumb.menu.${label}` is only built from a
     `label` a view passes (P-11), so `breadCrumb.menu.projectImpacts` goes once `projectImpacts.ftl` is gone. Keys
     used by surviving files (`saving.missingFields`, `project.summary`, …) stay.
  2. **Documentation:** remove the `projects/projectImpacts.ftl` line from `docs/ux-ui/design.md` §4.
  3. **Closing sweep (NF-001):** `grep -rlIE "ProjectImpacts|projectImpacts|ImpactCovid19|impactCovid19|Covid19|covid19|COVID19|ProjectSectionStatusEnum\.IMPACTS|case IMPACTS|crp_covid_required|CRP_COVID_REQUIRED|PROJECT_COVID19|project_impact" . | grep -vE "/target/|/bin/|\.git/|database/migrations/"`
     → only this spec folder and the out-of-scope features of `requirements.md` §4 (`studiesTemplates.ftl`,
     `AR2018_flagshipProgress.ftl` and their i18n keys, `report-orchestrator` `has_covid_analysis`). Every other hit
     is a defect. *(Archive note 2026-12-10: those out-of-scope fields were later removed by `5fac60cd5c`
     (2026-10-02) from both templates and their i18n keys; the columns and the `report-orchestrator` read at
     `oicr.repository.ts:184` remain.)*
  4. **Human checks (HITL, local stack, run only when no other agent is building):** `/projects/<crp>/impacts.do`
     and `/projects/<crp>/impactCovid19Summary.do` return 404, not 500 (P-10); the AICCRA project menu and
     completeness marks equal the Pre-flight baseline (FN-004).
- **Falsifier:** leaving one retired key in `aicrra.properties` makes the closing sweep return that file — the sweep
  is red on it; a 500 on either retired path fails step 4.
- **Result (2026-10-01):** steps 1–3 done; step 4 **half done** — P-10 (the retired routes) verified on the local
  stack, FN-004 (the menu and completeness marks) still needs a human at a logged-in session, so the task stays
  `[~]` at the HITL pause.
- **Closed (2026-12-10, archive):** `[x]`. Steps 1–3 and 4a shipped in `8eb54b733d` (2026-10-01). Step 4b
  **not run — superseded** (baseline never captured; completeness logic changed in `d5538b6e5f`..`dbcb21ae57`;
  static evidence in *Step 4b* below). Closing sweep re-run 2026-12-10: no hit in any source file; the only hits
  outside this folder are documents that cite this spec's own path (`docs/specs/audits/drift-2026-12-10.md`,
  `archive/2026-12-03-epic--design-language-baseline/`). See `execution.md` → T05.
  - *Step 1:* 17 keys resolved, each with `grep -rnIF "<key>" marlo-web/src/main marlo-data/src/main | grep -v
    "\.properties:"` → **0 hits for all 17**, so all 17 were deleted from `global.properties` and the five
    `custom/*.properties` that held them (`aiccra3`, `aicrra`, `alliance`, `pabra`, `test`) — 20 lines per file
    (17 keys, the orphaned `#Impacts projects` / `#Impacts clusters` section comment, and the two blank lines its
    removal doubled up), **120 deletions and 0 insertions**, LF preserved (`grep -c $'\r'` → 0 for all six).
    Two checks the key grep cannot make were run as well: no code concatenates these prefixes
    (`grep -rnI -E '"(summaries\.impacts|projects\.impacts|breadCrumb\.menu|summaries\.board\.report)\.?"'` → 0),
    and the 39 Pentaho `.prpt` files, which `grep -I` skips as binary, were unzipped and searched → 0 hits.
    `summaries.impacts.managementLiasionAcronym` traces to the deleted report's column list
    (`ImpactCovid19SummaryAction:207` at HEAD), not to a surviving view.
  - *Step 2:* `docs/ux-ui/design.md` line 161 removed (1 deletion). Allowed on a spec branch under the
    shared-file exemption: T05's approved **Files touched** names the file and the line.
  - *Step 3:* the closing sweep returns **only this spec folder** (6 files) — cleaner than the anticipated result,
    since the sweep's pattern never matched the out-of-scope `covidAnalysis` keys. Those were confirmed intact
    anyway: `study.general.covidAnalysis` (10 occurrences), `annualReport2018.flagshipProgress.covidAnalysis` (5),
    `has_covid_analysis` and `relevance_covid` in their `.hbm.xml` mappings. *(Archive note 2026-12-10: intact on
    2026-10-01 only — later removed by `5fac60cd5c` (2026-10-02): the keys, both `.hbm.xml` mappings and both
    templates. The database columns stay.)*
  - *i18n gate:* `i18n-check.sh` → "no changed i18n lines" (deletions only, no value was authored).
  - *Step 4a — P-10, retired routes (run 2026-10-01 against the stack the user started, PID 59353, 11:47:52,
    deployed from this working tree):*

    | URL under `/marlo-web/projects/` | Status |
    |---|---|
    | `aiccra/impacts.do` | **404** |
    | `aiccra/impactCovid19Summary.do` | **404** |
    | `aiccra/description.do` (live control) | 200 (login page) |
    | `aiccra/noSuchActionZZZ.do` (unknown control) | 404 |

    The two controls are what make this evidence rather than a coincidence: a route Struts still knows reaches the
    security interceptor and answers with the login page, while the retired ones are indistinguishable from an action
    that never existed. Neither returned 500, which is what P-10 asks. The deployment was confirmed to be this tree:
    no `ProjectImpacts*.class`, `ImpactCovid19SummaryAction.class`, `ProjectImpactsValidator.class`,
    `projectImpacts.ftl`, `projectImpacts.js` or `ImpactCovid19.prpt` under `marlo-web/target`, and 0 retired keys in
    the deployed `target/classes/global.properties` — so the step-1 deletions are in the running build.
  - *Step 4b — FN-004, menu and completeness marks:* **not run.** It needs an authenticated session on an AICCRA
    project, which no automated check here can stand in for. The menu entry itself cannot come back (the line is gone
    from `menu-projects.ftl`); what a human is checking for is collateral damage to the *rest* of the menu and to the
    completeness marks, which `ValidateProjectSectionAction` feeds.
    **Closed 2026-12-10 as not run — superseded:** the Pre-flight baseline was never captured, and
    `ValidateProjectSectionAction` was changed on purpose afterwards (`d5538b6e5f` 2026-10-23 through `dbcb21ae57`
    2026-10-25), so a before/after comparison is no longer possible. The static evidence above stands: the menu line
    is gone and `IMPACTS` is removed from `ProjectSectionStatusEnum` (T03), and the T02 `git diff -U0` read shows only
    impacts-branch lines removed. Waiver accepted by the owner at archive.
- **Carried out of T04 (same run):** the migration header claimed "four local copies"; there are **five**
  (`aiccradb1`–`aiccradb4` plus `aiccradb_actsave`), all re-measured 2026-10-01. The header was corrected, and the
  measurement that `section_statuses.project_impact_id` is non-null on **0 rows in all five** was added — it is the
  direct evidence that unmapping the column (T03) loses nothing. Comment-only; no statement changed.
- **Red run:** n/a — the closing sweep is itself the negative check.
- **Disqualifier:** if the stack cannot be started, step 4 is reported as **not run**, never as passed; the spec then
  stays open at the HITL pause.
- **Consumers:** the `.properties` keys shared with surviving views (P-3 list of shared keys; re-derived by step 1).
- **Review:** `checklist` — text removals gated by the per-key and closing greps.
- **Skills:** `marlo-verify`, `marlo-commit` (for the commit proposal).

## 4. Dependency Graph

```
T01 ──► T02 ──► T03 ──┐
                      ├──► T05
T04 ──────────────────┘
```

T04 is independent of T01–T03 and can run in any order before T05.

## 5. Testing Plan

| Type | Coverage |
|---|---|
| Unit | Not applicable — no test covers this feature, and the change deletes rather than adds behavior |
| Integration | Clean recompile after T01, T02 and T03; migration double-run on a throwaway schema (T04) |
| Regression (manual) | T05 step 4: retired routes return 404; AICCRA project menu and completeness equal the baseline |
| Non-functional | Checkstyle delta 0 on every edited Java file |
| Accessibility | Not applicable — no surviving UI changes |

## 6. Operational Steps

- **Migration deploy:** applies automatically with the next deploy (Flyway, one transaction, P-12).
- **Specificity rollout:** none — three specificities are removed.
- **BI / AI coordination:** none — `report-orchestrator` has no reference to the section (both judges).
- **Backups:** the standard pre-deploy backup; the only deleted rows are configuration rows.
- **Notifications:** none.

## 7. Rollback Plan

- **Code:** revert the task commits; every deleted file comes back from git.
- **Data:** the deleted rows are configuration only — three `parameters` × three types, their `custom_parameters`,
  two `permissions` and their grants. **Primary:** re-insert them from the pre-deploy backup queries listed in the
  migration's header (exact copies). **Fallback, when no backup was taken:** re-run the 2020 migrations' inserts
  (`V2_6_0_20200504_0849`, `V2_6_0_20200509_1015`, `V2_6_0_20200518_1348`, `V2_6_0_20201009_0800`), with the
  descriptions later rewritten by `V2_6_0_20260925_1543`, in a new migration — less faithful, since the seeds copy
  values and grants as they stood in 2020. `project_impacts` and `project_impacts_categories` are never touched.
  *(Amended 2026-10-01 at execute time; was "Restoring them means re-running the 2020 migrations' inserts (…)" as the
  only route — both T04 lens Reviewers advised making the backup the primary route; see `execution.md` T04.)*
- **Specificity:** not applicable after rollback of the data above.

## 8. Definition of Done

- [ ] Every acceptance criterion of `requirements.md` verified, each with its output quoted. — waived at archive
      (2026-12-10) for FN-004's before/after comparison only: the baseline was never captured (T05 step 4b). The
      others are quoted: FN-001/FN-004 diff read (T02, T03), FN-002 and NF-001 sweeps (T01, T05 step 3), FN-003 404
      table (T05 step 4a), NF-002 gates (T01–T03), DA-001…DA-004 and MIG-001 double runs (T04).
- [x] Constitutional compliance checklist confirmed. — `requirements.md` §8, all ticked; the branch line reads
      `staging`, while the commit was made on `A2-2578-…` by user decision and reached `staging` without a merge
      commit (`execution.md` → *Archive note*).
- [x] Clean recompile green; Checkstyle delta 0; hygiene check clean. — `execution.md` T01–T03: BUILD SUCCESS with
      file counts, `delta=0`, hygiene clean apart from one pre-existing JFREE line outside the diff.
- [x] Migration double-run table recorded in T04. — T04 *Independent re-run* above and `execution.md` T04.
- [x] Closing sweep quoted in T05 with only allowed hits. — T05 step 3 (2026-10-01), re-run 2026-12-10 (no source hit).
- [ ] Human checks of T05 step 4 done, or recorded as not run with the spec kept open. — waived at archive
      (2026-12-10): 4a done (404 table); 4b recorded as not run — superseded, and the spec closes instead of staying
      open, by the owner's decision (reason in T05 step 4b).
- [x] This `tasks.md`: every task marked done with verification notes. — T01–T05 `[x]` (T05 closed 2026-12-10).
- [x] Committed on `staging` through `marlo-commit`. — `8eb54b733d` and `0fd11dd9fe` (2026-10-01), both with the
      `[SPEC:docs/specs/changes/retire-covid19-impact-section]` prefix, on `origin/staging`.
