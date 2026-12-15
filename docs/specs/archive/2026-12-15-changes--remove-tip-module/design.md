# Remove the TIP module — Design

**Spec ID:** CHG-TIPRM-001
**Status:** Approved (2026-12-14)
**Last Updated:** 2026-12-14
**Requirements:** `requirements.md` (CHG-TIPRM-001)
**Verified at:** `a02861fa54` (staging)

## Document Control

| Field | Value |
|---|---|
| Depth | Standard + rollback |
| Skills | `marlo-verify` (all code tasks), `marlo-migration` (migration task), `marlo-commit` (commit step). Stack: none packaged — project conventions |
| Backend route | none — project conventions (pure deletion, no new backend behavior) |
| Design route | n/a — no UI built; two menu entries removed |

## 1. Architecture Summary

TIP is a self-contained vertical with one inbound edge from the rest of MARLO. The design deletes the
vertical and cuts that edge.

```
main-menu.ftl ─┐                     ┌─ TIPEmbeddedAction ── tipEmbedded.ftl/js/css
menu-superadmin.ftl ─┤  Struts routes ─┼─ TIPManagementAction ── tipManagement.ftl/js/css
                     │  (4 mappings)   ├─ TipGetTokenServiceAction ─┐
                     │                 └─ TipDinamicUrlGenerationAction ─┼─ TipParametersManager → DAO → tip_parameters
ProjectPartnerAction ── sendRequestEmailToTIP ─────────────────────────────┘        (+ AESConvert)
        (only inbound edge; gated by tip_notification_email_active)
```

After the change nothing in the diagram exists except `ProjectPartnerAction`, minus the edge.

## 2. Module Footprint

### marlo-utils
- delete `utils/AESConvert.java`

### marlo-data
- delete `data/model/TipParameters.java`, `data/dao/TipParametersDAO.java`, `data/dao/mysql/TipParametersMySQLDAO.java`, `data/manager/TipParametersManager.java`, `data/manager/impl/TipParametersManagerImpl.java`, `resources/xmls/TipParameters.hbm.xml`
- edit `resources/hibernate.cfg.xml` — remove the `TipParameters.hbm.xml` mapping line (`:435`)
- edit `config/APConstants.java` — remove `TIP_NOTIFICATION_EMAIL_ACTIVE` (`:149`), `TIP_SECTION_ACTIVE` (`:180`), `TIP_SECURITY_ACTIVE` (`:181`)

### marlo-web — Java
- delete `action/tip/TIPEmbeddedAction.java`, `action/json/tip/TipDinamicUrlGenerationAction.java`, `action/json/superadmin/TipGetTokenServiceAction.java`, `action/superadmin/TIPManagementAction.java` (and the now-empty `action/tip`, `action/json/tip` packages)
- edit `action/projects/ProjectPartnerAction.java` — remove the `// TIP notification email` block (`:1005-1008`), `sendRequestEmailToTIP` (`:2748-2775`), the `tipParametersManager` field (`:211`), its constructor parameter (`:259`) and assignment (`:298`), and the two imports (`:53`, `:95`)
- edit `config/APConstants.java` — remove `TIP_NOTIFICATION_EMAIL_ACTIVE` (`:138`), `TIP_SECTION_ACTIVE` (`:186`), `TIP_SECURITY_ACTIVE` (`:187`)

### marlo-web — Struts
- delete `resources/struts-tip.xml`; remove `<include file="struts-tip.xml" />` (`struts.xml:652`)
- `struts-json.xml` — remove actions `tipGenerateUrlAction` and `tipTokenService` (`:1393-1408`)
- `struts-superadmin.xml` — remove action `tipManagement` (`:230-237`)

### marlo-web — views and assets
- delete `WEB-INF/crp/views/tip/tipEmbedded.ftl` (and the folder), `WEB-INF/global/views/superadmin/tipManagement.ftl`, `crp/js/tip/tipEmbedded.js`, `crp/css/tip/tipEmbedded.css` (and both folders), `global/js/superadmin/tipManagement.js`, `global/css/superadmin/tipManagement.css`
- `WEB-INF/global/pages/main-menu.ftl` — remove the `[#-- TIP Module --]` comment and the `tip` entry (`:74-75`)
- `WEB-INF/global/views/superadmin/menu-superadmin.ftl` — remove the `tipManagement` entry (`:39`) **and the trailing comma on the `marloMessages` entry (`:38`)**, which becomes the last item of the list
- `WEB-INF/global/views/superadmin/reportsManagement.ftl` — `currentStage` `tipManagement` → `reportsManagement` (`:9`); `id="tipManagement"` → `id="reportsManagement"` (`:38`)

### marlo-web — i18n (whole lines only)
- `global.properties`, `custom/aiccra3.properties`, `custom/aicrra.properties`, `custom/pabra.properties`, `custom/reap.properties`, `custom/test.properties`: `menu.superadmin.tipManagement`, `menu.tip`, `breadCrumb.menu.tipManagement`, the `# TIP Management` / `# TIP Module` comment lines, `tipParameterManagement.title`, every `tipParameter.*`, `tipSection.header`

### marlo-web — migrations (new)
- `V2_6_0_<YYYYMMDD>_<HHMM>__RemoveTipSpecificities.sql`
- `V2_6_0_<YYYYMMDD>_<HHMM+1>__DropTipParametersTable.sql`
(timestamps from `date +%Y%m%d_%H%M` at authoring time, per `marlo-migration`)

### marlo-web — tests
- `logging/ExceptionEmailTest.java:40` — `tipParameter.tokenValue` → `apiParameter.tokenValue` (the name must still contain `token`; the masked value `abc` and its assertion stay)

### docs
- see §10 Documentation amendments.

## 3. Data Model Changes

### Migration 1 — RemoveTipSpecificities (DML only)
- Delete `custom_parameters` rows whose `parameter_id` belongs to a `parameters` row with `key` in the three TIP keys (join on `parameter_id`, never on ids).
- Then delete the `parameters` rows with those keys.
- FK order: `custom_parameters.parameter_id → parameters` is the only FK on `parameters` (P-7), so children first is sufficient.
- Idempotent by construction: a `DELETE … WHERE key IN (…)` on absent rows affects zero rows.

### Migration 2 — DropTipParametersTable (DDL only)
- `DROP TABLE IF EXISTS tip_parameters;` — no FK references the table (P-8).
- Separate file because MySQL DDL commits implicitly; a mixed file that fails after the DDL leaves Flyway's history and the schema out of step (MIG-004).

### Entity changes
- `TipParameters` entity and mapping removed (§2).

### Backfill
- None.

## 4. API / Action Surface

| Route | Before | After |
|---|---|---|
| `/tip/{crp}/tip` | `TIPEmbeddedAction` (homeStack) | unmapped |
| `/tipGenerateUrlAction` (json package) | `TipDinamicUrlGenerationAction` | unmapped |
| `/tipTokenService` (json package) | `TipGetTokenServiceAction` | unmapped |
| `/tipManagement` (superadmin) | `TIPManagementAction` | unmapped |

No route is in `reports/ai-context/struts-critical-routing-catalog.md` (P-10). No REST change.

## 5. Frontend Composition

Only the two menu lists and the Reports Management stage change. The menus are FreeMarker sequence
literals; deleting an item must leave a syntactically valid list, which is why `menu-superadmin.ftl`
also loses the comma that preceded the removed last item (P-11). `main-menu.ftl` removes a middle item
together with its comment; the separators around it are left as they are (the line before ends with a
comma, the removed line had none, matching how the file already separates its items — P-11).

## 6. Persistence & Phase Replication Plan

Not applicable — no save or delete chain changes. The only touched save path (`ProjectPartnerAction`)
loses a post-save notification branch; persistence order is untouched.

## 7. Validation & Save Pipeline

Not applicable — no validator or interceptor change. `ProjectPartnerAction.validate()` is not touched.

## 8. Permissions & Edit Gates

Not applicable — removed actions take their interceptor declarations with them; no other action changes.

## 9. Specificity / Feature-Flag Strategy

Inverse of Hard rule 4: the three keys leave both `APConstants.java` files and the `parameters` /
`custom_parameters` tables in the same change. After the change `BaseAction.specificityValue('tip_section_active')`
would return null — the reason the System Admin entry must be deleted, not left behind its flag (P-3).

## 10. Integration Points and Documentation amendments

- **CGSpace TIP service** — MARLO stops calling its token, login and status endpoints. No other MARLO integration uses them.
- **Docs amended in this change** (DOC-001, KZ-enhancement--homepage-schedule-1): `docs/specs/domain/admin/design.md:121`, `domain/admin/roles-permissions-catalog.md:439`, `domain/parameters/agent-context.md:232`, `domain/bi/agent-context.md:13,90-93`, `domain/ai-services/agent-context.md:281`, and the shared files `docs/trd/trd.md:121,229` and `docs/ux-ui/design.md:43,256-264,319`. Shared files are named as deliverables in `tasks.md`, so the spec-branch shared-file rule treats them as the spec's product. `changes/migrate-ad-authentication-to-cognito/analysis/adauth-retirement-analysis.md:482` is a dated analysis of another spec — left as history (Decision D-6).

## 11. Observability

Nothing added. Removed: `LOG.error("Could not get the TIP parameters")` and the TIP actions' logs.

## 12. Performance & Scalability

Not applicable.

## 13. Security Considerations

Net reduction: four routes, a stored token, private key and encryption key, and an outbound integration
disappear. No pre-drop dump is kept (OPS-001 withdrawn 2026-12-14), so those secrets leave the database with the
table.

## 14. Backwards Compatibility & Rollout

- **Release coupling.** Code removal and Migration 2 ship in the same release. An older build started against a database without `tip_parameters` still boots, because Hibernate does not validate the schema (P-9, refuted in T06). Only the Project Partners TIP email sits behind a specificity (`TIP_NOTIFICATION_EMAIL_ACTIVE`, skipped once Migration 1 runs). `tipManagement.do`, `tipTokenService.do` and `tipGenerateUrlAction.do` call `TipParameters` `findAll()` with no specificity guard. They would fail: the token and URL actions catch the exception and return ERROR, TIP Management shows an empty form, and saving it throws. Once `tip_section_active` is deleted, `menu-superadmin.ftl:39` *shows* the TIP Management entry to super admins, because a missing value defaults to visible. The reverse (new code, table still present) is harmless. Shipping both in one release remains the plan. Corrected 2026-12-14 after the T06 falsifier.
- **Order on deploy.** Deploy build → Flyway applies Migration 1 then 2. No pre-drop dump (OPS-001 withdrawn 2026-12-14).
- **Rollback.**
  - Code: `git revert` of the **code** commits (T01–T03; T05 for the docs) restores the Java, XML, FTL, JS, CSS and i18n in §2. **Do not revert the migration commit (T04):** Flyway has already applied `…1533` and `…1534`, and deleting applied migration files leaves `schema_version` pointing at files that no longer exist. How `repair()` (run at boot by `MarloFlywayConfiguration`) treats that is unverified. Restore the data through the new forward migrations below (validation 2026-12-14).
  - Specificities: a new forward migration re-inserting the three `parameters` rows and their `custom_parameters` (all `false`).
  - Table: a new forward migration re-creating `tip_parameters` from `V2_6_0_20240305_1400` plus the four `ALTER` migrations, empty: no dump is kept (OPS-001 withdrawn). The TIP configuration would have to be re-entered.
  - Reverting code without restoring the table does **not** fail at boot (P-9). Instead the TIP Management entry reappears for super admins (missing `tip_section_active` defaults to visible), and `tipManagement.do`, `tipTokenService.do` and `tipGenerateUrlAction.do` error on the missing table. Restore the specificities and the table (empty) together with the code (Corrected 2026-12-14 after the T06 falsifier).

## 15. Decision Records

- **D-1 — Delete, not disable.** Disabling (routes + flags only) was proposed and withdrawn by the user on 2026-12-14; git history keeps the code.
- **D-2 — Drop the table.** User decision. ~~Mitigation: OPS-001 dump.~~ Dump withdrawn 2026-12-14 by owner decision; the data is not kept.
- **D-3 — Two migrations.** DML and DDL apart (MIG-004).
- **D-4 — Delete the System Admin menu entry explicitly.** Its visibility defaults to `true` when the key is absent, so removing the flag alone would expose a dead link (P-3).
- **D-5 — Rename the `ExceptionEmailTest` sample, keep the test.** The test checks masking of names containing `token`, not TIP; a neutral name keeps the same coverage (P-12).
- **D-6 — Leave other specs' historical analyses.** `adauth-retirement-analysis.md` records a past state of the code; amending it would falsify its date.

### Reversion challenge (Step 2.3)

Reverted behaviors and the question "what does removing this break?":

| Reverted behavior | What could break | Answer |
|---|---|---|
| TIP email on PL/PC assignment | Someone relying on TIP being told about new non-CGIAR leaders | Flag is `false` everywhere checked (P-4) and in AICCRA production; forks closed by owner decision (P-5, settled 2026-12-14) |
| System Admin "TIP Management" | Admins editing the TIP token | Screen hidden while the flag is `false`; data not kept (OPS-001 withdrawn) |
| `AESConvert` | Another caller | None: only `TipDinamicUrlGenerationAction` (P-6) |
| `ExceptionEmailTest` sample name | Masking coverage | Same coverage with a renamed `token`-bearing name (P-12) |
| `reportsManagement.ftl` stage | Menu highlight | The page is not in the menu (entry commented out at `menu-superadmin.ftl:40`), so nothing highlights either way |

No concrete breakage left unaddressed.

### Budget (Step 2.4)

| Measure | Estimate |
|---|---|
| Tasks | 6 |
| LOC | ~1,800 deleted (amended from ~1,450 during T02, user-approved 2026-12-14) / ~150 added (parse test ~100, 2 migrations ~20, edits ~30); hand-written diff to review ≈ 230 lines, the rest whole-file deletions. *Amended 2026-12-14 during T01, approved by the user: the original "~40 added" did not count the T01 parse test (99 lines).* |
| Review rounds | 7 (one per task, plus one spare for the menu/FTL task); *amended to 8 on 2026-12-14, user-approved, after the P-9 amendment needed a second round* |

Depth check: Standard matches — many files, one concept, low logic, one destructive migration.

## 16. Premise Ledger

Count (updated at validation 2026-12-14): 15 premises; 13 verified, 1 settled in T06 (P-15), 1 refuted and corrected (P-9). P-5 settled (AICCRA query plus owner decision for the forks). None open.
Blast-radius triggers: `consumer` fires (removed exported symbols, i18n keys, menu entries, routes); `live-path` fires (Project Partners save named as a user action); `shared-state` fires (the specificity keys are read by more than one component).

| # | Claim | Class | Citation (as run) | Verified at | If false | Settled by |
|---|---|---|---|---|---|---|
| P-1 | TIP is reachable only through four Struts mappings | location | `struts-tip.xml:10`, `struts.xml:652`, `struts-json.xml:1393-1408`, `struts-superadmin.xml:230-237`; `grep -rnE "tipGenerateUrlAction\|tipTokenService\|tipManagement\|/tip" marlo-web/src/main/resources/*.xml` → those hits only | a02861fa54 | Another entry point stays live → scope grows (High) | — |
| P-2 | Consumers of `TipParameters`/`TipParametersManager` are only three TIP actions (`TipDinamicUrlGenerationAction`, `TipGetTokenServiceAction`, `TIPManagementAction`; `TIPEmbeddedAction` does not use it, corrected at validation 2026-12-14) and `ProjectPartnerAction` | consumer | `grep -rlnE "TipParameters" marlo-*/src` → the 5 data-layer files, `hibernate.cfg.xml`, 3 actions, `ProjectPartnerAction.java` | a02861fa54 | Another class breaks at compile → task T2 grows (Low) | — |
| P-3 | The System Admin TIP entry is visible when `tip_section_active` is absent | live-path | `menu-superadmin.ftl:39` (`specificityValue(..)?has_content ? hasSpecificities(..) : true`); `BaseAction.java:9087-9093` returns null for a missing key | a02861fa54 | D-4 unnecessary (Low) | — |
| P-4 | All three `tip_*` specificities are `false` for 45/47 (and 48–50 where present) in all local copies | data-env | `SELECT p.id,p.key,cp.global_unit_id,cp.value … WHERE p.key LIKE 'tip\_%'` over every schema containing `tip_parameters` (16 schemas), MySQL local, 2026-12-14 | a02861fa54 | TIP live for AICCRA → user-visible removal (High) | — |
| P-5 | TIP is off in production for every fork (REAP, PABRA, FSRP) and AICCRA prod | data-env | **AICCRA prod verified 2026-12-14:** Kenji ran `SELECT gu.acronym, p.key, cp.value FROM custom_parameters cp JOIN parameters p … JOIN global_units gu … WHERE p.key IN (the three keys)` → AICCRA and AICCRA_III, all three `false`. Forks (REAP, PABRA, FSRP): settled by owner decision, "TIP will not be used in any environment" (Kenji, 2026-12-14) | 86a6a8c8a3 | Removal is user-visible there; release note and owner sign-off needed (High) | Settled: AICCRA by query, forks by owner decision |
| P-6 | `AESConvert` has no caller besides `TipDinamicUrlGenerationAction` | consumer | `grep -rln "AESConvert" --include='*.java' marlo-*/src` → `AESConvert.java`, `TipDinamicUrlGenerationAction.java` | a02861fa54 | Deleting it breaks compile → keep it (Low) | — |
| P-7 | `parameters` is referenced only by `custom_parameters.parameter_id` | data-env | `information_schema.key_column_usage … referenced_table_name in ('parameters','tip_parameters','custom_parameters')` on `aiccradb` → one row | a02861fa54 | Migration 1 fails on FK → add child deletes (Low) | — |
| P-8 | No FK references `tip_parameters` | data-env | same query as P-7 → no row for `tip_parameters` | a02861fa54 | Migration 2 fails → drop child FK first (Low) | — |
| P-9 | ~~Hibernate runs `hbm2ddl.auto=validate`~~ **False.** Hibernate does not validate the schema at boot: the `validate` property is inside an XML comment (INT vs BIGINT keys) | other | `hibernate.cfg.xml:16-20` (property commented out). T06 falsifier: restoring `TipParameters` and its mapping against a database without `tip_parameters` booted normally | a9f2414122 (T06) | Boot evidence proves mappings load, not schema agreement; release coupling is looser (Low) | Settled (refuted) in T06 — see §14 and `execution.md` T06 |
| P-10 | No TIP route is in the critical-routing catalog | consumer | `grep -rniE "\btip\b\|tipManagement" reports/ai-context/` → no hit | a02861fa54 | Catalog needs amending (Low) | — |
| P-11 | FreeMarker sequence literals in the menus tolerate items without a separating comma (existing `main-menu.ftl:75` has none before `:77`), but a trailing comma before `]` is not a pattern the files use | other | `main-menu.ftl:73-78`; `menu-superadmin.ftl:37-41` | a02861fa54 | FTL parse error at render → caught by the parse test (Low) | — |
| P-12 | `ExceptionEmail` masks any parameter name containing `token` | location | `ExceptionEmail.java:57-58` (`SENSITIVE_PARAMETER` regex) | a02861fa54 | Renamed sample unmasked → test fails (Low) | — |
| P-13 | i18n TIP keys are read only by TIP views/actions, the two menus and `reportsManagement.ftl`'s stage | consumer | `grep -rnoE "tipSection\.[a-zA-Z.]+\|tipParameter[a-zA-Z.]*\|menu\.tip\|tipManagement\|tipParameterManagement\.title" marlo-web/src/main/webapp marlo-web/src/main/java` → 10 files, all in §2 | a02861fa54 | A screen shows a raw key (Low) | — |
| P-14 | Project Partners save reaches the TIP branch only through the PL/PC assignment notification method; removing it leaves the role email intact | live-path | `ProjectPartnerAction.java:960-1009` — role email sent at `:998-1001`, TIP branch after it at `:1005-1008` in the same method | a02861fa54 | Role email path changes → FN-004 at risk (High) | — |
| P-15 | ~~An unmapped `.do` request renders MARLO's 404 handling~~ Observed: in the root namespace, the removed actions fall to `default-action-ref name="login"`. Without a session that is the login page (200); with one, a 302 to the dashboard. `/superadmin/tipManagement.do` gives a plain 404 "There is no Action mapped". No TIP content, no email | other | `struts.xml:593`; T06 local smoke | a9f2414122 (T06) | FN-001 scenario wording adjusts (Low) | Settled in T06 |

`consumer` rows are copied into the owning tasks' `Consumers` field. Test-file sweep for removed symbols:
`grep -rlnE "Tip[A-Z]|tip_|tipParam|AESConvert|tipManagement|tipEmbedded" marlo-*/src/test` → `ExceptionEmailTest.java` only.

## 17. Open Risks

- ~~P-5 (High, UNVERIFIED) — owner Kenji, before merge.~~ Settled 2026-12-14 (AICCRA query; forks by owner decision).
- Constitutional review of `docs/trd/trd.md` and `docs/ux-ui/design.md` before the merge into `staging` (requirements Decision Log).
- ~~OPS-001 dump owner/storage (requirements Q1).~~ Closed 2026-12-14: OPS-001 withdrawn.
