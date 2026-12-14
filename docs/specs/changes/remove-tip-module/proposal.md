# Proposal — Remove the TIP module and its specificities

> **Answer first.** TIP (the "Dissemination" tab that embedded the CGSpace TIP tool, its System Admin
> management screen, and the TIP-team notification email) is switched off in every local database copy
> and has no live caller outside itself. Delete the whole vertical — Java, Hibernate mapping, Struts
> routes, views, JS/CSS, i18n keys, the three `tip_*` specificities — and ship one safe Flyway migration
> that removes the specificity rows, plus a second one that drops the `tip_parameters` table. The code
> stays recoverable from git history (§12, Recovery); the table's single row is not, and by owner decision
> (2026-12-14) it is not kept: no dump is taken.

## 1. Document Control

| Field | Value |
|---|---|
| Spec Path | `changes/remove-tip-module` |
| Slug | `remove-tip-module` — derived from the request. Scope history, all 2026-12-14: full removal → narrowed to "keep code, remove routes and specificities" (folder briefly `disconnect-tip-module`) → back to full removal → table drop added |
| Type | Change (removal) |
| Deliverable | software |
| Stack (detected) | Java 17 / Maven (`marlo-parent/pom.xml`) → no packaged skill (MARLO stack skills: `marlo-verify`, `marlo-migration`, `marlo-commit`) |
| Approval Mode | gated |
| Requirement source | User request in chat (2026-12-14): "borra lo referente a tip incluida su especificidad, revisa esto con akili"; final scope: "quita todo lo de tip, si en algun futuro se necesita se puede recuperar por los commits" and "la tabla tip parameters deberia de eliminarse". No Jira ticket supplied |
| Visual source | None — removal only |
| Depends on | none |
| Parallel-safe | yes — no other active spec touches TIP; it overlaps other work only line by line in shared files (`ProjectPartnerAction`, `APConstants`, `global.properties`, `struts*.xml`) |
| Date | 2026-12-14 |

## 2. Intent

Retire TIP completely so MARLO no longer carries an unused external integration, its admin screen, its
credential-table wiring, or its three specificity flags.

## 3. Problem / Current Behavior

| Claim | Evidence |
|---|---|
| TIP is reachable through four Struts mappings: `/tip/{crp}/tip` (`struts-tip.xml`, included at `struts.xml:652`), `tipGenerateUrlAction` and `tipTokenService` (`struts-json.xml:1393-1408`), `tipManagement` (`struts-superadmin.xml:230-237`) | the cited files |
| The main menu shows "Dissemination" only when `tip_section_active` is true; System Admin shows "TIP Management" when it is true **or the key is absent** | `main-menu.ftl:74-75`; `menu-superadmin.ftl:39`; `BaseAction.specificityValue` returns null for a missing key (`BaseAction.java:9087-9093`) |
| All three TIP specificities are `false` for AICCRA (45), AICCRA_III (47) and 48–50 where they exist, in all 16 local schema copies | `SELECT … FROM parameters p LEFT JOIN custom_parameters cp … WHERE p.key LIKE 'tip\_%'`, run 2026-12-14 on every schema holding `tip_parameters` |
| Production state of the flags in other forks (REAP/MASTERCARD, PABRA, FSRP) | Settled 2026-12-14: AICCRA production checked by query (all `false`); forks closed by owner decision, "TIP will not be used in any environment" (design P-5) |
| `tip_parameters` holds exactly 1 row (endpoints, token, private key, encryption key, team email) | `SELECT count(*) FROM tip_parameters` = 1 in every local copy |
| The only TIP code reached from outside TIP is the notification in `ProjectPartnerAction` (PL/PC assigned + `tip_notification_email_active` → `sendRequestEmailToTIP`) | `ProjectPartnerAction.java:1005-1008, 2749-2775`; injection `:211, :259, :298` |
| `TIP_SECURITY_ACTIVE` is read only by `TipDinamicUrlGenerationAction:79`; `TIP_SECTION_ACTIVE` has no Java reader | `grep` over `marlo-web/src/main/java` |
| `AESConvert` (marlo-utils) is used only by `TipDinamicUrlGenerationAction` | `grep -rl AESConvert` → those two files |
| `parameters` is referenced only by `custom_parameters.parameter_id`; no `auditlog` rows for `TipParameters` | `information_schema.key_column_usage` + `auditlog` count on `aiccradb`, 2026-12-14 |
| ~~Hibernate runs `hbm2ddl.auto=validate`~~ False: the property is commented out, so the schema is not validated at boot (Corrected 2026-12-14 after the T06 falsifier, design P-9) | `hibernate.cfg.xml:16-20` |

## 4. Proposed Outcome

- No TIP tab, no TIP Management screen, no `/tip/*`, `tipGenerateUrlAction.do`, `tipTokenService.do` or `tipManagement.do` route.
- Assigning a PL/PC in Project Partners never sends a TIP email.
- The three `tip_*` keys no longer exist in `parameters` / `custom_parameters` after the migration, and no constant references them.
- The `tip_parameters` table no longer exists after the migrations.
- No TIP source, view, asset or i18n key remains under `marlo-*/src/main` (historical migrations excepted).
- The build compiles, the Checkstyle delta is clean, nothing else in MARLO changes behavior.

## 5. Scope

| Layer | Items to delete or edit |
|---|---|
| marlo-data | `TipParameters.java`, `TipParametersDAO`, `TipParametersMySQLDAO`, `TipParametersManager`, `TipParametersManagerImpl`, `xmls/TipParameters.hbm.xml`, the mapping line in `hibernate.cfg.xml:435`, `TIP_*` constants in `APConstants.java:149,180,181` |
| marlo-utils | `AESConvert.java` (only TIP uses it — Q3) |
| marlo-web Java | `action/tip/TIPEmbeddedAction`, `action/json/tip/TipDinamicUrlGenerationAction`, `action/json/superadmin/TipGetTokenServiceAction`, `action/superadmin/TIPManagementAction`; in `ProjectPartnerAction` the TIP condition, `sendRequestEmailToTIP`, the field, constructor argument and imports; `TIP_*` constants in `APConstants.java:138,186,187` |
| Struts | `struts-tip.xml` + its `<include>` (`struts.xml:652`); `tipGenerateUrlAction` and `tipTokenService` in `struts-json.xml`; `tipManagement` in `struts-superadmin.xml` |
| Views / assets | `WEB-INF/crp/views/tip/tipEmbedded.ftl`, `WEB-INF/global/views/superadmin/tipManagement.ftl`, `crp/js/tip/tipEmbedded.js`, `crp/css/tip/tipEmbedded.css`, `global/js/superadmin/tipManagement.js`, `global/css/superadmin/tipManagement.css`; menu entries in `main-menu.ftl` and `menu-superadmin.ftl`; the copy-pasted `tipManagement` stage/id in `reportsManagement.ftl:9,38` renamed to `reportsManagement` |
| i18n | `menu.tip`, `menu.superadmin.tipManagement`, `breadCrumb.menu.tipManagement`, `tipParameterManagement.*`, `tipParameter.*`, `tipSection.*` in `global.properties` and `custom/{aiccra3,aicrra,pabra,reap,test}.properties` — whole lines only |
| Migrations | Two new files, kept apart because MySQL DDL commits implicitly and a mixed file can half-apply: (1) `V2_6_0_<now>__RemoveTipSpecificities.sql` — `DELETE custom_parameters` joined on `parameters.key IN (...)`, then `DELETE parameters WHERE key IN (...)`; no ids, idempotent, DML-only, FK order. (2) `V2_6_0_<now+1>__DropTipParametersTable.sql` — `DROP TABLE IF EXISTS tip_parameters;` (no FK points at it). Historical TIP migrations stay untouched (Flyway checksums) |
| Test | `ExceptionEmailTest:40` sample parameter `tipParameter.tokenValue` → a neutral name that still contains `token` (e.g. `apiParameter.tokenValue`); masking assertion unchanged |
| Docs (same change, per KZ-enhancement--homepage-schedule-1) | `docs/specs/domain/admin/design.md:121`, `admin/roles-permissions-catalog.md:439`, `parameters/agent-context.md:232`, `bi/agent-context.md:13,90-93` (already stale: BI deps removed in `ab20051835`), `ai-services/agent-context.md:281`; shared files `docs/trd/trd.md:121,229` and `docs/ux-ui/design.md:43,256-264,319` — named as deliverables in `tasks.md` (shared-file rule). Each stops describing TIP as present: it records the removal or drops the TIP-only inventory entry; the recovery commits are recorded in `parameters/agent-context.md` and `archive-summary.md` (clarified at validation 2026-12-14) |

## 6. Non-Goals

- Rewriting historical migrations or `V2_6_0_20260925_1543__RewriteSpecificityDescriptions.sql`.
- Any change to `ClientIpResolver`, `IP*` impact-pathway classes or other `tip`-substring false positives.
- Removing the `marlo-*/bin/` copies (gitignored IDE output, not in the repository).

## 7. Affected Users, Systems, And Specs

| Who / what | Effect |
|---|---|
| End users | None visible (tab hidden today) |
| System admins | "TIP Management" disappears (hidden today while the flag is `false`) |
| Direct URL users | A bookmarked `/tip/...` or `tipManagement.do` stops working |
| External TIP/CGSpace service | MARLO stops calling its token / login / status endpoints |
| Specs | admin, parameters, bi, ai-services agent contexts; TRD; UX/UI design |

## 8. Visual Reference

- Source: None
- Notes: backend + menu removal; no new UI.

## 9. Requirement Delta Preview

### REMOVED Requirements

- R-1 The TIP "Dissemination" tab and `/tip/{crp}/tip` embedded page.
- R-2 The System Admin "TIP Management" screen and its token refresh / URL generation JSON endpoints.
- R-3 The TIP-team email on PL/PC assignment in Project Partners.
- R-4 The specificities `tip_section_active`, `tip_security_active`, `tip_notification_email_active` (constants and database rows).
- R-5 The `TipParameters` entity, DAO, manager, Hibernate mapping, `AESConvert`, and the `tip_parameters` table.

### MODIFIED Requirements

- Project Partners save: identical behavior, minus the TIP branch (already inert with the flag `false`).

## 10. Approach Options

| Option | What | Trade-off |
|---|---|---|
| A. Disconnect only | Remove routes, menus and specificities, keep code | Considered and dropped by the user on 2026-12-14: git history already preserves the code |
| B. Remove everything, keep the table | All of Scope except the drop | Considered; the user chose to drop the table on 2026-12-14 |
| **C. B + `DROP TABLE tip_parameters`** | Full cleanup | Irreversible for the stored TIP config/credentials. ~~Mitigated by a dump before deploy~~ dump withdrawn 2026-12-14 by owner decision: the data is not kept |

## 11. Recommended Approach

**Option C** (user decision, 2026-12-14). Tasks roughly: (1) data layer + constants + `AESConvert`,
(2) web Java + Struts, (3) views/assets/menus/i18n, (4) the two migrations, (5) test rename, (6) docs.
Land the removal as **one commit** (or a contiguous set on one branch) so recovery is a single revert of the code commits. (Note from validation 2026-12-14: it landed as one commit per task; the migration commit is never reverted — see Recovery.)
Verification: clean compile, Checkstyle delta, FreeMarker parse test for `main-menu.ftl`,
`menu-superadmin.ftl` and `reportsManagement.ftl`, unit tests with `-am` (`ExceptionEmailTest` changes),
migration run twice on a throwaway DB copy, local smoke (menus render without TIP, Project Partners save
with a PL assignment succeeds).

## 12. Risks, Dependencies, And Open Questions

### Recovery

| What | Recoverable from git? | How |
|---|---|---|
| Java, XML, FTL, JS, CSS, i18n keys | Yes | `git revert` of the code commits only (T01–T03, and T05 for docs), or `git checkout <commit>^ -- <paths>` for parts. **Never revert the migration commit (T04)**: Flyway has already applied those files, so they stay and the restore goes through new forward migrations (design §14). The commit hashes are recorded in `archive-summary.md` and the touched specs |
| Historical TIP migrations | Not affected | They stay in the repo |
| Specificity rows (`parameters` / `custom_parameters`) | Only their definition | A new forward migration re-inserting them; Flyway never re-runs the old ones. Per-unit values were all `false` locally |
| `tip_parameters` table and row (endpoints, token, keys, team email) | **No** — data, never in git | Table structure: re-create from `V2_6_0_20240305_1400` + the four `ALTER` migrations in a new migration. Row: not kept (no dump, owner decision 2026-12-14); only a regular DB backup would hold it. A restored table starts empty |

| # | Item |
|---|---|
| Q1 | ~~Who takes the pre-deploy dump of the row in each environment, and where is it stored?~~ Closed 2026-12-14: no dump (OPS-001 withdrawn) |
| Q2 | ~~Is TIP enabled in production for any fork (REAP, PABRA, FSRP)?~~ Closed 2026-12-14: TIP will not be used in any environment (owner decision); AICCRA production checked, all `false` |
| Q3 | ~~`AESConvert` is now included as TIP-only code. Confirm, or keep it as a generic utility~~ Closed: removed (requirements Decision Log, 2026-12-14) |
| R1 | Order on deploy: the code that no longer maps `TipParameters` must ship with or before the drop; an old build running against a dropped table boots (no schema validation, design P-9) and errors only on the TIP endpoints that query `TipParameters` without a specificity guard (`tipManagement.do`, whose menu entry becomes visible once `tip_section_active` is gone, `tipTokenService.do`, `tipGenerateUrlAction.do`). Rolling back the code therefore also needs the table re-created (empty: no dump is kept) and the specificities re-inserted by forward migrations. Both land in the same release, so this holds (Corrected 2026-12-14 after the T06 falsifier) |
| R2 | `ProjectPartnerAction` constructor signature changes; no test constructs it (`grep "new ProjectPartnerAction" marlo-web/src/test` → none) |
| R3 | Shared files (`trd.md`, `ux-ui/design.md`) must be named in `tasks.md`, else they become pending items |
| R4 | `.properties` edits remove whole lines only; no new strings, so the apostrophe rule is not triggered |

## 13. Success Criteria

- `grep -rniE "TipParameters|tip_section_active|tip_security_active|tip_notification_email_active|struts-tip|TIPEmbedded|TIPManagement|tipTokenService|tipGenerateUrlAction|menu\.tip|tipParameter|tipSection|AESConvert"`
  over `marlo-*/src` returns only historical migrations and the two new ones.
- Clean compile (~2400 / ~1040 files), zero Checkstyle delta, unit tests green with `-am`.
- Both migrations applied twice on a throwaway DB copy: rows and table gone, second run is a no-op.
- Local smoke as in §11.

## 14. Next Step

```text
/akili-specify changes/remove-tip-module
```
