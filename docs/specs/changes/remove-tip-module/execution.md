# Remove the TIP module — Execution Log

## Document Control

| Field | Value |
|---|---|
| Spec | `changes/remove-tip-module` (CHG-TIPRM-001) |
| Branch | `feature/remove-tip-module` (no upstream), worked in the worktree `../MARLO-tip` because another session shares the main checkout |
| Base | `6782a7f711` (spec commit on top of `origin/staging` `03def97401`) |
| Approval Mode | gated |
| Leader | Opus 5.5 (T1) · Implementer `akili-implementer` (sonnet, T2) · Reviewer `akili-reviewer` (opus, T3) |
| Persona drift | `akili doctor --agents` 2026-12-14: every section of all four personas reported `UNMARKED` (no version markers). Not auto-fixed: `.agents/*.md` are shared files that a spec branch may not edit (CLAUDE.md shared-file rule) and the tasks do not name them. Reported to the user; rules that matter for this run are stated in the briefs only where the command allows |

### Baseline (Pre-flight, re-run at `6782a7f711` in the worktree)

| Check | Result |
|---|---|
| `G` grep (tasks.md §2) excluding migrations | 33 files / 325 lines |
| Route grep | 4 |
| Constants grep | 8 |
| `ProjectPartnerAction.java` line endings | CRLF (must stay CRLF) |

### Budget Tracking

| Measure | Budget | Actual (running) |
|---|---|---|
| Tasks | 6 | 5 |
| LOC (hand-written diff) | ~230 (+ whole-file deletes ~1,800, amended from ~1,450 at T02, user-approved); ~150 added (amended from ~40, user-approved 2026-12-14) | 132 added (99 = parse test, 18 = migrations, 10 = docs) · 1,729 deleted |
| Review rounds | 7 | 5 |

## Task Execution History

### CHG-TIPRM-001-T01 — Remove TIP routes, actions, views, assets and menu entries

| Field | Value |
|---|---|
| Final status | PASS (attempt 1) |
| Date | 2026-12-14 |
| Requirements covered | FN-001, FN-002, FN-003, FN-005, FN-006 (web surface) |
| Skills / effort | `marlo-verify` · medium (as in tasks.md, no deviation) |

**Attempt 1**
- Files changed: deleted `action/json/superadmin/TipGetTokenServiceAction.java`, `action/json/tip/TipDinamicUrlGenerationAction.java`, `action/superadmin/TIPManagementAction.java`, `action/tip/TIPEmbeddedAction.java`, `resources/struts-tip.xml`, `WEB-INF/crp/views/tip/tipEmbedded.ftl`, `WEB-INF/global/views/superadmin/tipManagement.ftl`, `crp/css/tip/tipEmbedded.css`, `crp/js/tip/tipEmbedded.js`, `global/css/superadmin/tipManagement.css`, `global/js/superadmin/tipManagement.js`; edited `struts.xml`, `struts-json.xml`, `struts-superadmin.xml`, `main-menu.ftl`, `menu-superadmin.ftl`, `reportsManagement.ftl`; new `marlo-web/src/test/java/org/cgiar/ccafs/marlo/action/superadmin/SuperadminMenuTemplatesParseTest.java`.
- Implementer verification: compile gate (classes wiped) EXIT=0, compiled 2434 marlo-data / 1073 marlo-web / 171 test sources; parse test 4 run / 0 failures; Checkstyle 8.18 on the new test 0 violations (one 121-char line split); route grep 0 (baseline 4); `tip_section_active` in webapp 0; `tipManagement` absent from `reportsManagement.js`/`.css` before the id rename.
- Red run (greenfield, observed): trailing comma restored after `marloMessages` → exit 1, `java.lang.AssertionError: global/views/superadmin/menu-superadmin.ftl does not parse, so the screen cannot load: Syntax error in template "/WEB-INF/global/views/superadmin/menu-superadmin.ftl" in line 41, column 3: Encountered "]", but was expecting one of these patterns:` — file restored afterwards.
- Evidence re-run (Leader inline, non-author): compile EXIT=0 with identical counts (2434 / 1073 / 171), parse test 4/0, route grep 0, flag grep 0 → **VERIFIED**.
- Reviewer (`akili-reviewer`, opus, checklist): **PASS** — diff matches T01 "Files touched" line for line; remaining TIP hits all belong to T02–T04; D-4/P-3 honoured by deleting the System Admin entry; parse test loads and names the real templates.
- runtime events: none
- spawns: implementer 9 calls, 93,108 tokens, ended complete; reviewer 8 calls, 53,903 tokens, ended complete

ADVISORY (not gating):
- Readability: `struts-json.xml` keeps a whitespace-only line before `</package>` where the blocks were removed.
- Risk: the parse test resolves `src/main/webapp/WEB-INF` relative to the module dir (Surefire default, same as `PartnerRequestReviewTemplatesParseTest`); an IDE run from the repo root fails red, never green.

Decisions: none beyond the spec.
Running totals: tasks 1/6 · LOC added 102 (99 of them the new parse test), deleted 934 (33 in edited files) · review rounds 1/7.
**Budget note:** design §15 budgeted "~40 added" lines for the whole spec; T01 alone adds 102 because the parse test is 99 lines. Hand-written diff to review is 3 added / 33 deleted in edited files plus the test. Escalated to the user at the continue gate (budget tripwire on the added-LOC measure). User accepted 2026-12-14 ("sí, acepta el presupuesto"): design.md §15 Budget amended to ~150 added / ~230 hand-written.

### CHG-TIPRM-001-T02 — Cut the Project Partners edge and remove the TIP data layer and constants

| Field | Value |
|---|---|
| Final status | PASS (attempt 1) |
| Date | 2026-12-14 |
| Requirements covered | FN-004, FN-006 (data layer, constants), FN-007 |
| Skills / effort | `marlo-verify` · medium (no deviation) |

**Attempt 1**
- Files changed: edited `marlo-web/.../action/projects/ProjectPartnerAction.java` (TIP block, `sendRequestEmailToTIP` + javadoc, field, constructor param + assignment, 2 imports; CRLF kept), `marlo-data/.../config/APConstants.java`, `marlo-web/.../config/APConstants.java` (3 constants each), `marlo-data/src/main/resources/hibernate.cfg.xml` (mapping line); deleted `TipParameters.java`, `TipParametersDAO.java`, `TipParametersMySQLDAO.java`, `TipParametersManager.java`, `TipParametersManagerImpl.java`, `xmls/TipParameters.hbm.xml`, `marlo-utils/.../utils/AESConvert.java`.
- Implementer verification: clean compile incl. marlo-utils EXIT=0 (5 / 2429 / 1073 / 171 sources); Checkstyle 8.18 HEAD=12 tree=12 delta 0; hygiene ok; constants grep 0 (baseline 8); `TipParameters|AESConvert` grep 0 (9 after T01); role email `sendMail.send(` only as diff context.
- Falsifier executed: temporary `String dummy = APConstants.TIP_NOTIFICATION_EMAIL_ACTIVE;` → compile exit 1, `ProjectPartnerAction.java:[258,31] cannot find symbol … symbol: variable TIP_NOTIFICATION_EMAIL_ACTIVE … location: class org.cgiar.ccafs.marlo.config.APConstants`; restored (CRLF kept).
- Evidence re-run (Leader inline): compile EXIT=0 same counts; constants 0; classes 0; CRLF kept; Checkstyle `checkstyle.sh --baseline` on the 3 Java files HEAD=12 tree=12 delta=0 → **VERIFIED**.
- Reviewer (`akili-reviewer`, opus, checklist): **PASS** — role email path intact (`ProjectPartnerAction.java:996-999`), no remaining reference to any removed symbol repo-wide (docs excluded), both APConstants copies updated together; Hibernate boot correctly deferred to T06.
- runtime events: none
- spawns: implementer 13 calls, 91,748 tokens, ended complete; reviewer 7 calls, 51,554 tokens, ended complete

Decisions: none.
Running totals: tasks 2/6 · LOC added 103, deleted 1,588 (T02: +1/−654) · review rounds 2/7. Deleted lines exceeded the ~1,450 estimate; escalated at the continue gate, user accepted 2026-12-14 ("sí, acepta el presupuesto"): design.md §15 amended to ~1,800 deleted.

### CHG-TIPRM-001-T03 — Remove TIP i18n keys and rename the test sample

| Field | Value |
|---|---|
| Final status | PASS (attempt 1) |
| Date | 2026-12-14 |
| Requirements covered | FN-006 (i18n), NF-002 |
| Skills / effort | `marlo-verify` · low (mechanical; deviation from the medium default, reason: line deletions only) |

**Attempt 1**
- Files changed: `marlo-web/src/main/resources/global.properties`, `custom/aiccra3.properties`, `custom/aicrra.properties`, `custom/pabra.properties`, `custom/reap.properties`, `custom/test.properties` (19 TIP lines each + 1–2 doubled blank lines); `marlo-web/src/test/java/org/cgiar/ccafs/marlo/logging/ExceptionEmailTest.java:40` (`tipParameter.tokenValue` → `apiParameter.tokenValue`).
- Implementer verification: per-file count 19 → 0 ×6; numstat 0 added (global −21, custom −20 each); encoding unchanged; `i18n-check.sh` "no changed i18n lines"; `G` grep 0 outside migrations; full suite `-am` 1709 run / 0 fail / 0 err / 6 skip.
- Falsifier executed: sample `apiParameter.value` → `credentialsAreMaskedAndOtherParametersKept(org.cgiar.ccafs.marlo.logging.ExceptionEmailTest) <<< FAILURE! java.lang.AssertionError at …ExceptionEmailTest.java:48` (`assertFalse(html.contains("abc"))`); final name green 7/0.
- Evidence re-run (Leader inline): counts 0 ×6, numstat identical, `G` grep 0, full suite `-am` 1709/0/0/6 → **VERIFIED**.
- Reviewer (`akili-reviewer`, opus, checklist): **PASS** — exactly the 19 listed keys per file, blank-line removals only the doubled gaps, rename keeps masking coverage (P-12 confirmed at `ExceptionEmail.java:57-58`).
- runtime events: none
- spawns: implementer 8 calls, 83,127 tokens, ended complete; reviewer 7 calls, 68,587 tokens, ended complete

Decisions: none.
Running totals: tasks 3/6 · LOC added 104, deleted 1,710 · review rounds 3/7. Within the amended budget.

### CHG-TIPRM-001-T04 — Migrations: remove the specificities, drop the table

| Field | Value |
|---|---|
| Final status | PASS (attempt 1) |
| Date | 2026-12-14 |
| Requirements covered | MIG-001, MIG-002, MIG-003, MIG-004, MIG-005; scenario "must NOT delete any other `parameters` row" |
| Skills / effort | `marlo-migration`, `marlo-verify` · medium (no deviation) |

**Attempt 1**
- An earlier Implementer spawn was interrupted by the user after it had written both files. The re-spawned Implementer audited them, left them unchanged and ran the verification.
- Files added: `marlo-web/src/main/resources/database/migrations/V2_6_0_20261214_1533__RemoveTipSpecificities.sql` (15 lines, DML: delete `custom_parameters` through a derived-table subquery on the three exact keys, then delete the `parameters` rows by key) and `V2_6_0_20261214_1534__DropTipParametersTable.sql` (3 lines, DDL: `DROP TABLE IF EXISTS tip_parameters;`).
- Implementer verification:
  - Setup: `tiprm_probe` holds `parameters`, `custom_parameters` and `tip_parameters` copied from `aiccradb` with `mysqldump`, keeping the real FK `custom_parameters_ibfk_1`. `tiprm_empty` holds the same data minus the TIP rows and minus the table.
  - Counts, shown as tip params / tip custom / other params N1 / other custom N2 / table:
    - `tiprm_probe` before: 9 / 6 / 310 / 1610 / 1. After `mysql < 1533` then `mysql < 1534`: 0 / 0 / 310 / 1610 / 0.
    - Re-applied: no error, counts unchanged.
    - `tiprm_empty`, both applied: no error, 0 / 0 / 310 / 1610 / 0.
- Falsifiers executed:
  - (a) `IF EXISTS` removed, run on `tiprm_empty`: `ERROR 1051 (42S02) at line 3: Unknown table 'tiprm_empty.tip_parameters'`.
  - (b) Delete order reversed, run on a fresh copy: `ERROR 1451 (23000) at line 1: Cannot delete or update a parent row: a foreign key constraint fails (... CONSTRAINT custom_parameters_ibfk_1 ...)`. Counts stayed unchanged and no orphan rows were left.
  - (c) The `LIKE 'tip%'` variant was not run. Exact `key IN` makes it moot, and the Reviewer confirmed that statically.
- Evidence re-run (Leader inline, on its own throwaway schema `tiprm_leader` dumped from `aiccradb`) → **VERIFIED**:
  - Before: 9 / 6 / 310 / 1610 / 1. After both files: 0 / 0 / 310 / 1610 / 0. Re-run: identical.
  - `grep -nE "global_unit_id|[^_]id *(=|IN)" V2_6_0_20261214_153*`: 0 hits (exit 1).
  - `git diff --stat -- marlo-web/src/main/resources/database/migrations`: empty, so no historical migration was touched (MIG-005).
  - `drop database tiprm_leader`. `show databases like 'tiprm%'` is empty, so the Implementer's `tiprm_probe` and `tiprm_empty` are gone too.
- Reviewer (`akili-reviewer`, opus, full): **PASS**.
  - Naming and ordering are correct, and no later migration re-seeds `tip_*`.
  - 9 = 3 keys × 3 rows from the historical CREATE migrations.
  - P-8 holds: no FK points at `tip_parameters`.
  - The §14 rollback list of four ALTER migrations matches the tree.
  - Non-gating: OPS-001 dump owner (Q1) remains a release blocker.
- runtime events: first Implementer spawn interrupted by the user (no DB side effects found: no `tiprm%` schema, no client process)
- spawns: implementer 7 calls, 81,288 tokens, ended complete; reviewer 13 calls, 59,078 tokens, ended complete

Decisions: none.
Running totals: tasks 4/6 · LOC added 122, deleted 1,710 · review rounds 4/7. Within the amended budget.

### CHG-TIPRM-001-T05 — Amend the specs and baseline docs

| Field | Value |
|---|---|
| Final status | PASS (attempt 1) |
| Date | 2026-12-14 |
| Requirements covered | DOC-001, NF-003 (recovery note; hash filled at archive) |
| Skills / effort | `cognitive-doc-design` · medium (no deviation) |

**Attempt 1**
- Files changed (+10 / −19), all named by T05:
  - `docs/specs/domain/admin/design.md`: flag list trimmed, removal sentence added.
  - `docs/specs/domain/admin/roles-permissions-catalog.md`: TIP row deleted.
  - `docs/specs/domain/parameters/agent-context.md`: boundary bullet split, removal statement and recovery note `git revert <commit>` added.
  - `docs/specs/domain/bi/agent-context.md`: scope line restated, vestigial `TIPEmbeddedAction` high-risk bullet deleted.
  - `docs/specs/domain/ai-services/agent-context.md`: boundary bullet restated.
  - `docs/trd/trd.md`: `action/tip` line deleted, `struts-tip.xml` dropped from the mapping list.
  - `docs/ux-ui/design.md`: IA item 9 and heading 4.9 restated; `tipEmbedded.ftl` and `tipManagement.ftl` rows deleted.
- Implementer verification:
  - Sweep on the seven files: 17 → 7. Every remaining hit is a removal statement, except `ux-ui/design.md:76,85`, which are deliverable "dissemination" false positives. The task's baseline of 15 missed those two.
  - Backward sweep: no active doc in the seven files asserts TIP is present.
  - `adauth-retirement-analysis.md` unchanged (D-6).
- Falsifier: reasoned, not executed. Keeping the `tip/tipEmbedded.ftl` row would leave a non-removal hit in the sweep.
- Evidence re-run (Leader inline) → **VERIFIED**:
  - Sweep: HEAD 17 / now 7, same classification.
  - `git diff --stat`: 7 files, +10 / −19.
  - `git diff --quiet` on `migrate-ad-authentication-to-cognito`: clean.
- Reviewer (`akili-reviewer`, opus, checklist): **PASS**.
  - No other obligation was lost: the BI fact stays covered at `bi/agent-context.md` lines 21–22 and 32–33, and `trd.md` keeps the other mapping files.
  - The `ux-ui/design.md` edit stays within design §10.
- Gate raised by the Reviewer (non-gating for T05): `trd.md` and `ux-ui/design.md` edits are constitutional (`ux-ui/design.md:122`; CLAUDE.md "Constitutional change process"). The shared-file exemption settles the branch, not the review. Put to the user before merge.
- Out of scope, reported, not edited: `docs/specs/enhancement/logging-standardization/agent-context.md:191` still lists `TIPManagementAction`.
- runtime events: none
- spawns: implementer 11 calls, 87,678 tokens, ended complete; reviewer 10 calls, 54,529 tokens, ended complete

Decisions: none taken by the Leader; constitutional-review gate escalated to the user.
Running totals: tasks 5/6 · LOC added 132, deleted 1,729 · review rounds 5/7. Within the amended budget.
