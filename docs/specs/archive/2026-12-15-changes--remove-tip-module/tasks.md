# Remove the TIP module — Tasks

**Spec ID:** CHG-TIPRM-001
**Status:** Ready (approved 2026-12-14)
**Owner:** IBD team (Kenji Tanaka)
**Last Updated:** 2026-12-14
**Implements design:** docs/specs/changes/remove-tip-module/design.md
**Branching:** feature branch `feature/remove-tip-module` from `staging`, created with `--no-track` (the name in this line was corrected at validation 2026-12-14).
**Target merge:** staging (then promoted to main per release process — never by an agent).

## 1. Execution Context

- Java 17, Maven offline (`-o`), modules `marlo-utils`, `marlo-data`, `marlo-web`.
- Local stack per `docs/infrastructure.md` §6; run script `scripts/run-marlo-java17.sh` — **only in T6**, never while another agent builds (CLAUDE.md *Concurrency*).
- Local MySQL copies for the migration test; never a shared or production database.
- Gates (CLAUDE.md *Agent-Lean Verification Commands*): clean compile, Checkstyle delta vs HEAD, unit tests with `-am`, FreeMarker parse test, i18n review. No CSS/JS is edited (files are only deleted), so the cache-busting gate does not apply.

## 2. Pre-flight Checklist

- [ ] `requirements.md`, `design.md`, `tasks.md` approved.
- [ ] `git fetch && git switch --no-track -c remove-tip-module origin/staging`.
- [ ] Baseline captured by the Leader before T1 (read-only, already run at `a02861fa54`, re-run on the branch head):
  - success-criteria grep (below, `G`) excluding migrations → **33 files / 325 lines**;
  - route grep `grep -rnE "tipGenerateUrlAction|tipTokenService|name=\"tipManagement\"|struts-tip" marlo-web/src/main/resources/*.xml` → **4**;
  - constants grep `grep -rnE "TIP_(SECTION|SECURITY|NOTIFICATION_EMAIL)_ACTIVE" marlo-*/src` → **8**;
  - i18n grep (T3) → **19 per file × 6 files**;
  - docs grep (T5) → **15 lines** as estimated; **17** observed at T05 (2 are "dissemination" false positives in `ux-ui/design.md`).

`G` = `TipParameters|tip_section_active|tip_security_active|tip_notification_email_active|struts-tip|TIPEmbedded|TIPManagement|tipTokenService|tipGenerateUrlAction|menu\.tip|tipParameter|tipSection|AESConvert|tipManagement|tipEmbedded`, run as `grep -rniE "$G" marlo-*/src | grep -v "/database/migrations/"`.

## 3. Task List

### CHG-TIPRM-001-T01 — Remove TIP routes, actions, views, assets and menu entries

- **Status:** [x] done (PASS attempt 1, 2026-12-14) · **Size:** M · **Depends on:** —
- **Requirements:** FN-001 (all four routes, "BUT must NOT return 200 with TIP content"), FN-002, FN-003 ("for any program or specificity state"), FN-005, FN-006 (partial: web surface)
- **Design:** §2 marlo-web Java (the four actions), Struts, views and assets; §4; §5; D-4; P-1, P-3, P-11
- **Module:** marlo-web
- **Files touched:**
  - delete `action/tip/TIPEmbeddedAction.java`, `action/json/tip/TipDinamicUrlGenerationAction.java`, `action/json/superadmin/TipGetTokenServiceAction.java`, `action/superadmin/TIPManagementAction.java`
  - delete `resources/struts-tip.xml`; edit `struts.xml` (include), `struts-json.xml` (2 actions), `struts-superadmin.xml` (1 action)
  - delete `WEB-INF/crp/views/tip/tipEmbedded.ftl`, `WEB-INF/global/views/superadmin/tipManagement.ftl`, `crp/js/tip/tipEmbedded.js`, `crp/css/tip/tipEmbedded.css`, `global/js/superadmin/tipManagement.js`, `global/css/superadmin/tipManagement.css` (empty folders go too)
  - edit `main-menu.ftl:74-75`, `menu-superadmin.ftl:38-39` (entry + preceding comma), `reportsManagement.ftl:9,38`
  - new test `marlo-web/src/test/java/org/cgiar/ccafs/marlo/action/superadmin/SuperadminMenuTemplatesParseTest.java` (GPL header), parse-only over `main-menu.ftl`, `menu-superadmin.ftl`, `reportsManagement.ftl`, modelled on `PartnerRequestReviewTemplatesParseTest`
- **Edit sites:** 6 (three Struts files, three FTLs) + whole-file deletes + one new test.
- **Backend route:** none — project conventions
- **Design route:** n/a — menu entries removed, no UI built
- **Tests:** new parse test; compile (the deleted actions are referenced by nothing else — the compile proves it).
- **Verification:**
  - clean compile gate; Checkstyle delta on the new test; `mvn -q -o -pl marlo-web -am test -Dtest=SuperadminMenuTemplatesParseTest -DfailIfNoTests=false`
  - route grep → **0** (baseline 4)
  - `grep -rnE "action\.hasSpecificities\('tip_section_active'\)|tip_section_active" marlo-web/src/main/webapp` → **0**
- **Falsifier:** leave the trailing comma after the `marloMessages` entry (or drop the `]`) → parse test red; re-add one of the four `<action>` blocks → route grep 1.
- **Red run:** route grep observed **4** at `a02861fa54`. Parse test: `predicted — greenfield artifact (observed in T01)` — the Implementer runs the new test once against a copy of `menu-superadmin.ftl` with a deliberately broken list and quotes the parse error in `execution.md` before closing.
- **Disqualifier:** a parse test that passes on a template it never loaded (wrong path, empty reader) is not evidence — the test asserts the template name it parsed; a green compile with stale classes is not evidence (wipe per the compile gate and check ~1040 files compiled in marlo-web).
- **Consumers:** P-13 readers of `menu.tip` / `tipManagement` (`main-menu.ftl`, `menu-superadmin.ftl`, `reportsManagement.ftl`, the deleted TIP files); test sweep → none for these symbols.
- **Review:** `checklist` — deletions plus three small FTL edits, gated by a parse test.
- **Done when:** gates green; route grep 0; parse test green and its red quoted; menus' other entries byte-identical (diff shows only the TIP lines and the one comma).
- **Skills:** `marlo-verify`

### CHG-TIPRM-001-T02 — Cut the Project Partners edge and remove the TIP data layer and constants

- **Status:** [x] done (PASS attempt 1, 2026-12-14) · **Size:** M · **Depends on:** T01
- **Requirements:** FN-004 ("MUST NOT send a TIP-team email", "AND IT MUST still send the role-assignment notifications"), FN-006 (data layer, constants), FN-007 (`AESConvert` only)
- **Design:** §2 marlo-utils, marlo-data, `ProjectPartnerAction`, `APConstants`; §9; P-2, P-6, P-9, P-14
- **Modules:** marlo-utils, marlo-data, marlo-web
- **Files touched:**
  - `ProjectPartnerAction.java`: remove `:1005-1008` block, `sendRequestEmailToTIP` (`:2748-2775`), field `:211`, constructor param `:259`, assignment `:298`, imports `:53`, `:95`
  - delete `TipParameters.java`, `TipParametersDAO.java`, `TipParametersMySQLDAO.java`, `TipParametersManager.java`, `TipParametersManagerImpl.java`, `xmls/TipParameters.hbm.xml`, `marlo-utils/.../AESConvert.java`
  - edit `hibernate.cfg.xml:435`; both `APConstants.java` (3 constants each)
- **Edit sites:** 4 (PPA, hibernate.cfg, 2 × APConstants) + deletes.
- **Backend route:** none — project conventions
- **Tests:** compile; no automated test covers `ProjectPartnerAction` (P-14 → manual check in T06).
- **Verification:**
  - clean compile gate including marlo-utils (`-pl marlo-utils,marlo-data,marlo-web -am`); Checkstyle delta on `ProjectPartnerAction.java` and both `APConstants.java`
  - constants grep → **0** (baseline 8); `grep -rln "TipParameters\|AESConvert" marlo-*/src` → **0**
  - diff of `ProjectPartnerAction` shows the role email call (`sendMail.send` at the former `:998-1001`) untouched
  - hygiene pass from `marlo-verify` (CRLF preserved on `ProjectPartnerAction.java` if it is CRLF)
- **Falsifier:** keep the `hibernate.cfg.xml` mapping line while deleting the `.hbm.xml` → startup is expected to fail on the missing mapping resource (not exercised; not on `validate`, which is commented out: design P-9); keep one `TIP_*` reference in `ProjectPartnerAction` → compile red.
- **Red run:** constants grep observed **8** at `a02861fa54`; `grep -rln "TipParameters\|AESConvert" marlo-*/src` observed **12** files at `a02861fa54` (9 expected after T01 deletes the three referencing actions).
- **Disqualifier:** a compile that reports far fewer than ~2400 (marlo-data) / ~1040 (marlo-web) files compiled reused stale classes — not evidence; a whole-file line-ending flip in `ProjectPartnerAction` buries the diff — not reviewable, redo.
- **Consumers:** P-2 (`TipParameters*` — 3 of the actions removed in T01, and `ProjectPartnerAction`), P-6 (`AESConvert` — `TipDinamicUrlGenerationAction`, removed in T01). Test sweep → none.
- **Review:** `checklist` — touches a save-path action, but only removes a post-save branch; reviewer confirms the role email path is unchanged.
- **Done when:** gates green; both greps 0; role email untouched in the diff.
- **Skills:** `marlo-verify`

### CHG-TIPRM-001-T03 — Remove TIP i18n keys and rename the test sample

- **Status:** [x] done (PASS attempt 1, 2026-12-14) · **Size:** S · **Depends on:** T01, T02
- **Requirements:** FN-006 (i18n), NF-002
- **Design:** §2 i18n and tests; D-5; P-12, P-13
- **Module:** marlo-web
- **Files touched:** `global.properties`, `custom/aiccra3.properties`, `custom/aicrra.properties`, `custom/pabra.properties`, `custom/reap.properties`, `custom/test.properties`; `logging/ExceptionEmailTest.java:40`
- **Tests:** unit suite with `-am` (`ExceptionEmailTest` is touched).
- **Verification:**
  - `grep -cE "^(menu\.superadmin\.tipManagement|menu\.tip|breadCrumb\.menu\.tipManagement|tipParameterManagement\.|tipParameter\.|tipSection\.|# TIP )" <each file>` → **0** in all six (baseline 19 each)
  - `git diff --stat` on the six files: deletions only, no `+` lines
  - `mvn -q -o -pl marlo-web -am test`
  - the overall `G` grep now returns only `.properties`-free hits outside migrations → **0** lines
- **Falsifier:** rename the sample to a name without `token` (e.g. `apiParameter.value`) → `credentialsAreMaskedAndOtherParametersKept` fails on `assertFalse(html.contains("abc"))`; leave one `tipParameter.` line → the per-file count is 1.
- **Red run:** per-file count observed **19** in each of the six files at `a02861fa54`. The masking falsifier is run by the Implementer and its failing assertion quoted in `execution.md`.
- **Disqualifier:** a `.properties` diff with any added or modified line (encoding re-save, reordered keys) is not a deletion — redo with line-level removal; a green suite run without `-am` is against a stale marlo-data jar — not evidence.
- **Consumers:** P-13 (all readers deleted in T01/T02). `ExceptionEmailTest` is the only test pinning a TIP name.
- **Review:** `checklist` — mechanical deletions plus a one-line test rename.
- **Done when:** counts 0; suite green; `G` grep 0 outside migrations.
- **Skills:** `marlo-verify`

### CHG-TIPRM-001-T04 — Migrations: remove the specificities, drop the table

- **Status:** [x] done (PASS attempt 1, 2026-12-14) · **Size:** S · **Depends on:** T02
- **Requirements:** MIG-001, MIG-002, MIG-003 ("no `global_unit_id` or row id", "succeed where absent"), MIG-004, MIG-005; scenario "BUT it must NOT delete any other `parameters` row"
- **Design:** §3; §14 release coupling; D-3; P-7, P-8
- **Module:** marlo-web
- **Files touched:** new `V2_6_0_<YYYYMMDD>_<HHMM>__RemoveTipSpecificities.sql`, new `V2_6_0_<YYYYMMDD>_<HHMM+1>__DropTipParametersTable.sql` (timestamps from `date +%Y%m%d_%H%M` when written)
- **Tests:** throwaway DB copy (create from a local AICCRA schema, e.g. `CREATE DATABASE tiprm_probe` + dump/restore), never the configured dev schema.
- **Verification:**
  - before: `SELECT COUNT(*) FROM parameters WHERE \`key\` NOT LIKE 'tip\_%'` and same for `custom_parameters` joined → record N1, N2; TIP rows: 9 `parameters`, `custom_parameters` count recorded; `tip_parameters` exists
  - apply both files with `mysql < file` in order; after: TIP rows 0, `SHOW TABLES LIKE 'tip_parameters'` empty, N1/N2 unchanged
  - apply both again → no error, counts unchanged
  - apply both on a database where neither the rows nor the table exist → no error
  - `grep -nE "global_unit_id|[^_]id *(=|IN)" <both files>` → **0**
  - `git diff --stat` on historical migrations → none (MIG-005)
  - drop the throwaway database afterwards
- **Falsifier:** write migration 1 as `DELETE FROM parameters WHERE \`key\` LIKE 'tip%'` (no `\_`) → would also match any future `tip…` key; write `DROP TABLE tip_parameters` without `IF EXISTS` → second run errors; reverse the delete order → FK error on the first run.
- **Red run:** before-state on `aiccradb` at `a02861fa54`: 9 `parameters` rows with `tip\_%` keys, `tip_parameters` present with 1 row (observed in the proposal's query).
- **Disqualifier:** a test run against the configured dev schema instead of a throwaway copy is not acceptable (writes to a shared fixture); counts taken from different databases before and after are not a comparison.
- **Consumers:** none outside Hibernate (removed in T02).
- **Review:** `full` — destructive DDL; reviewer checks idempotency, FK order, no ids, file split.
- **Done when:** all verification rows recorded in `execution.md` with the commands as run.
- **Skills:** `marlo-migration`, `marlo-verify`

### CHG-TIPRM-001-T05 — Amend the specs and baseline docs

- **Status:** [x] done (PASS attempt 1, 2026-12-14) · **Size:** S · **Depends on:** T01–T04
- **Requirements:** DOC-001; NF-003 (recovery commit recorded)
- **Design:** §10; D-6
- **Files touched (deliverables of this spec, including the shared files):** `docs/specs/domain/admin/design.md`, `docs/specs/domain/admin/roles-permissions-catalog.md`, `docs/specs/domain/parameters/agent-context.md`, `docs/specs/domain/bi/agent-context.md`, `docs/specs/domain/ai-services/agent-context.md`, `docs/trd/trd.md`, `docs/ux-ui/design.md`
- **Verification:**
  - sweep keyed on the obligation, not the identifier: `grep -niE "\bTIP\b|tip_section|TipParameters|tipManagement|tipEmbedded|Technology Innovation Profile|Dissemination" <the seven files>` → every remaining hit states the removal (date 2026-12-14, spec path); baseline 15 lines estimated, 17 observed
  - backward sweep: `grep -rn "remove-tip-module\|tip_section_active" docs/specs --include=*.md` read in full; no active doc asserts TIP is present
  - `adauth-retirement-analysis.md` untouched (D-6)
- **Falsifier:** leave `docs/ux-ui/design.md:264` (`tip/tipEmbedded.ftl` row) as is → the sweep shows a hit not stating removal.
- **Red run:** sweep observed **15** lines at `a02861fa54` per the proposal; 17 at T05 (two false positives), none stating removal.
- **Disqualifier:** a hit "fixed" by deleting the sentence that carried another obligation (e.g. the module list line in `trd.md:229` also lists other Struts files) is a loss, not a fix — edit the TIP part only.
- **Consumers:** none.
- **Review:** `checklist` — documentation, two shared files.
- **Done when:** sweep clean; the recovery note ("restore with `git revert <commit>`") is placed in `parameters/agent-context.md` and filled with the hashes at archive (code commits only, never the migration commit — validation 2026-12-14).
- **Skills:** `cognitive-doc-design`

### CHG-TIPRM-001-T06 — Full verification and local smoke (HITL)

- **Status:** [x] done (PASS attempt 1, signed off by Kenji 2026-12-14) · **Size:** S · **Depends on:** T01–T05
- **Requirements:** FN-001..005 scenarios, NF-001..003, OPS-001 (release note text; OPS-001 withdrawn 2026-12-14, the note states the removal only); settles P-5 and P-15
- **Design:** §14; P-5, P-15
- **Verification (Leader, nobody else building):**
  - full gates once more: clean compile of the three modules, Checkstyle delta on all changed Java, unit suite `-am`, parse test, `G` grep → 0 outside migrations
  - start the local stack per `docs/infrastructure.md` §6 against a throwaway copy with the two migrations applied; confirm Flyway applied them and the app boots (mappings load; no schema validation, design P-9)
  - request `/tip/<crp>/tip.do`, `/tipGenerateUrlAction.do`, `/tipTokenService.do`, `/tipManagement.do` as super admin → record the observed response (settles P-15); none renders TIP content
  - main menu and System Admin menu: no TIP entry; other entries present
  - open and save Reports Management
  - Project Partners: assign a non-CGIAR user as PL and save (wait for page JS init before Save) → save succeeds; check mail log / `email_logs` for the role email and no TIP-team email. Local 500s send real mail — ask before provoking errors
  - P-5: Kenji confirms the TIP flags in each production database (AICCRA, REAP, PABRA, FSRP) or records the decision to proceed
  - draft the release note line. ~~"Dump `tip_parameters` before deploying …"~~ No dump since OPS-001 was withdrawn; the note states the removal of the specificities and the table
- **Falsifier:** ~~run the smoke on a build where T02 kept `hibernate.cfg.xml:435` → boot fails~~ The falsifier actually run restored the class, the `.hbm.xml` and the mapping line together against the dropped table, and the app **booted** (P-9 refuted, schema validation is commented out). The "mapping line only" variant is predicted to fail on the missing resource but was not exercised (validation 2026-12-14).
- **Red run:** n/a — verification task, no code; observed values recorded in `execution.md`.
- **Disqualifier:** smoke run on a database without the migrations applied does not test MIG + boot together; a save clicked before page JS init is not evidence (it produced a false failure before).
- **Consumers:** n/a.
- **Review:** `skip-eligible` — claim to prove: the task produces no diff (only `execution.md` evidence); if any file changes, it gets a `checklist` review.
- **Done when:** every row recorded; user signs off at the HITL pause.
- **Skills:** `marlo-verify`

## 4. Dependency Graph

```
T01 ──► T02 ──► T04
  │       │
  └──►  T03
T01..T04 ──► T05 ──► T06
```

## 5. Testing Plan

- **Unit:** new `SuperadminMenuTemplatesParseTest` (T01); `ExceptionEmailTest` with renamed sample (T03); full suite `-am` (T03, T06).
- **Integration:** migrations on a throwaway copy, twice, plus on an empty-of-TIP database (T04); app boot (T06; proves mappings load, not schema agreement, design P-9).
- **Regression (manual):** Project Partners PL assignment, Reports Management, both menus (T06).
- **Non-functional:** compile and Checkstyle gates per task.

## 6. Operational Steps

- ~~**Before deploy (each environment):** dump `tip_parameters`~~ No dump: OPS-001 withdrawn 2026-12-14 by owner decision.
- **Deploy:** code and both migrations in the same release (design §14).
- **After deploy:** verify `SHOW TABLES LIKE 'tip_parameters'` is empty and no `tip\_%` key remains.

## 7. Rollback Plan

- **Code:** `git revert` the code commits only (T01–T03; T05 for docs). Never the migration commit (T04): its files are already applied (design §14).
- **Data:** restore the table first (new forward migration re-creating it, empty, from the 2024 migrations; no dump exists), then re-insert the three specificities with a new forward migration — before redeploying reverted code. Otherwise the app still boots (design P-9), but the TIP Management entry reappears and the TIP endpoints fail.

## 8. Definition of Done

- All six tasks done with evidence in `execution.md`.
- `G` grep → 0 outside migrations; clean compile; zero Checkstyle delta; suite green.
- P-5 settled or explicitly accepted by Kenji; release note drafted (OPS-001 withdrawn, no dump).
- Docs amended; Status updated when merged into `staging`.

## Coverage map (scenario / clause → task)

| Clause | Task |
|---|---|
| FN-001 routes gone; "BUT must NOT return 200 with TIP content"; "AND IT MUST log no TIP class instantiation" | T01 (removal), T06 (observed) |
| FN-002 / FN-003 "for any program or specificity state"; "AND IT MUST render every other entry" | T01 (removal + parse test), T06 (render) |
| FN-004 no TIP email; "AND IT MUST still send the role-assignment notifications" | T02 (diff), T06 (smoke) |
| FN-005 Reports Management | T01, T06 |
| MIG-001 / MIG-002 | T04 |
| MIG-003 idempotent, absent objects, no ids | T04 |
| MIG-004 split | T04 |
| MIG-005 historical untouched | T04 |
| Scenario "BUT must NOT delete any other row" | T04 (N1/N2) |
| FN-006 nothing left | T01, T02, T03 (grep), T06 |
| FN-007 shared code works, only `AESConvert` | T02 |
| NF-001 compile + Checkstyle | every code task, T06 |
| NF-002 suite | T03, T06 |
| NF-003 revertible, commits recorded | T05 (note), archive |
| ~~OPS-001 dump~~ (withdrawn 2026-12-14) + release note | T06 (note) |
| DOC-001 | T05 |
