# Remove the TIP module — Requirements

**Spec ID:** CHG-TIPRM-001
**Status:** Approved (2026-12-14)
**Owner:** IBD team (Kenji Tanaka)
**Reviewers:** Tech lead
**Last Updated:** 2026-12-14
**Related PRD sections:** not applicable — TIP is not a PRD capability
**Related UX/UI Design sections:** docs/ux-ui/design.md §1 (item 9), §4.9, superadmin screen inventory
**Related TRD sections:** docs/trd/trd.md §2 (module list, `action/tip`), Struts mapping files list
**Companion ai-context docs:** reports/ai-context/struts-critical-routing-catalog.md (routes removed, none critical)

## Document Control

| Field | Value |
|---|---|
| Type | Change (removal) |
| Deliverable | software |
| AI Agent | no |
| Depth | Standard — plus a rollback note because one migration is destructive |
| Approval Mode | gated |
| Source | `proposal.md` (approved 2026-12-14, commit `a02861fa54`) |

## 1. Overview

TIP is a 2024 pilot that embedded the CGSpace "TIP" dissemination tool in MARLO, with a System Admin
screen for its endpoints and token and an email to the TIP team on PL/PC assignment. It is switched off
everywhere we can check. This spec removes it entirely — code, routes, views, i18n, its three
specificities and its `tip_parameters` table — leaving git history as the recovery path.

## 2. Problem Statement

MARLO carries a dead integration: four Struts routes, four actions, a credential table, two screens and
three specificities that no program uses (all `false` in every local copy, see `proposal.md` §3). Dead
routes and a stored token/private key are attack surface and maintenance cost with no user value.

## 3. In-Scope Requirements

### Functional

- CHG-TIPRM-001-FN-001 — The system MUST NOT expose any TIP route: `/tip/{crp}/tip`, `tipGenerateUrlAction`, `tipTokenService`, `tipManagement`.
- CHG-TIPRM-001-FN-002 — The main menu MUST NOT render a TIP ("Dissemination") entry, for any program or specificity state.
- CHG-TIPRM-001-FN-003 — The System Admin menu MUST NOT render a "TIP Management" entry, for any program or specificity state.
- CHG-TIPRM-001-FN-004 — Saving Project Partners with a non-CGIAR user assigned as Project Leader or Project Coordinator MUST NOT send a TIP-team email, and MUST otherwise behave as before (same persistence, same other notifications).
- CHG-TIPRM-001-FN-005 — The Reports Management screen MUST keep rendering and saving as before after the TIP menu entry it referenced (`currentStage`) is gone.

### Data / Migration

- CHG-TIPRM-001-MIG-001 — After migration, `parameters` and `custom_parameters` MUST hold no row for the keys `tip_section_active`, `tip_security_active`, `tip_notification_email_active`.
- CHG-TIPRM-001-MIG-002 — After migration, the table `tip_parameters` MUST NOT exist.
- CHG-TIPRM-001-MIG-003 — Both migrations MUST succeed on a database where the rows or the table are already absent (clean database, other fork, second run), and MUST NOT reference any `global_unit_id` or row id.
- CHG-TIPRM-001-MIG-004 — The specificity-row removal MUST ship in a migration separate from the table drop, so a failure in one cannot leave the other half-applied.
- CHG-TIPRM-001-MIG-005 — Historical TIP migrations MUST stay byte-identical (Flyway checksums).

### Code hygiene

- CHG-TIPRM-001-FN-006 — No TIP source, mapping, view, script, style, i18n key or constant MUST remain under `marlo-*/src` except the historical migrations and the two new ones.
- CHG-TIPRM-001-FN-007 — Code shared with non-TIP features MUST keep working; only the TIP-only utility `AESConvert` is removed with TIP.

### Non-Functional

- CHG-TIPRM-001-NF-001 — The build MUST compile clean (full recompile) and the Checkstyle delta against HEAD MUST be zero new violations.
- CHG-TIPRM-001-NF-002 — The unit suite MUST stay green with `-am`.
- CHG-TIPRM-001-NF-003 — The removal of code MUST be revertible as one unit: it lands on one branch, and the commit(s) are recorded in `archive-summary.md` and the touched domain specs.

### Operations

- ~~CHG-TIPRM-001-OPS-001 — Before the table-drop migration runs in a real environment, the `tip_parameters` row MUST be dumped and stored outside the repository. The release note for the deploy MUST say so.~~ **Withdrawn 2026-12-14 by owner decision (Kenji): the `tip_parameters` data does not need to be kept.** The release note still states that the table and the three specificities are removed.

### Documentation

- CHG-TIPRM-001-DOC-001 — Every active spec or baseline document that describes TIP as present (admin design and roles catalog, parameters / bi / ai-services agent contexts, TRD, UX/UI design) MUST be amended in this change so it no longer describes TIP as present. It either records the removal (date and spec path) or drops the TIP-only inventory entry; inventory lists (TRD package and mapping lists, the roles catalog table) only drop the entry (KZ-enhancement--homepage-schedule-1; wording clarified at validation 2026-12-14).

## 4. Out-of-Scope

- Rewriting historical migrations or `V2_6_0_20260925_1543__RewriteSpecificityDescriptions.sql`.
- `ClientIpResolver`, `IP*` impact-pathway classes and other `tip`-substring false positives.
- The gitignored `marlo-*/bin/` IDE copies.
- ~~Taking the production dumps themselves~~ No dumps are taken (OPS-001 withdrawn 2026-12-14).

## 5. Personas Affected

- System Admin — loses a screen that is hidden today.
- Cluster Coordinator / Project Leader — none visible; Project Partners save unchanged.
- TIP team (external) — no longer a possible email recipient.

## 6. Acceptance Criteria

### Scenario: TIP routes are gone (FN-001)

- GIVEN a logged-in super admin on a build with this change
- WHEN they request `/tip/<crp>/tip.do`, `/tipGenerateUrlAction.do`, `/tipTokenService.do`, `/tipManagement.do` or `/superadmin/tipManagement.do`
- THEN no TIP page or JSON is served: `/superadmin/tipManagement.do` answers Struts' "no action mapped" 404, and the root-namespace routes fall to `default-action-ref login` (login page without a session, redirect to the dashboard with one), as observed in T06 (design P-15; reworded at validation 2026-12-14)
- BUT it must NOT return HTTP 200 with TIP content
- AND IT MUST log no TIP class instantiation

### Scenario: menus without TIP regardless of data (FN-002, FN-003)

- GIVEN a database where the `tip_*` keys are absent (post-migration) — the state in which the old System Admin menu defaulted the entry to visible
- WHEN the main menu and the System Admin menu render
- THEN neither shows a TIP entry
- AND IT MUST render every other entry exactly as before

### Scenario: PL assignment sends no TIP email (FN-004)

- GIVEN a project in an editable phase and a non-CGIAR user
- WHEN the user is assigned as Project Leader and Project Partners is saved
- THEN the save succeeds and the assignment persists
- BUT it must NOT send any email addressed to the TIP team
- AND IT MUST still send the role-assignment notifications it sent before

### Scenario: Reports Management still works (FN-005)

- GIVEN a super admin
- WHEN they open and save Reports Management
- THEN the page renders and saves as before

### Scenario: migrations are safe anywhere (MIG-001..004)

- GIVEN a throwaway copy of a local AICCRA database with the three `tip_*` keys and `tip_parameters` present
- WHEN Flyway applies the two new migrations
- THEN the keys and their `custom_parameters` rows are gone and `tip_parameters` does not exist
- AND IT MUST succeed again when the same SQL is re-run on the result (idempotent)
- AND IT MUST succeed on a database where none of those objects exist
- BUT it must NOT delete any `parameters` / `custom_parameters` row whose key is not one of the three

### Scenario: nothing left behind (FN-006, FN-007)

- GIVEN the branch after the change
- WHEN the success-criteria grep from `proposal.md` §13 runs over `marlo-*/src`
- THEN it returns only historical migrations and the two new ones
- AND IT MUST compile with no reference to a removed symbol

## 7. Defect classes and their gates

| Defect class this spec can produce | Gate |
|---|---|
| Dangling Java reference to a removed class/constant | Clean full recompile (CLAUDE.md compile gate) |
| Struts XML pointing to a removed class, or a broken include | App startup (Struts parses config at boot) + direct request to each removed route in the local smoke |
| FTL referencing a removed entry / broken list syntax after removing a menu item | FreeMarker parse-only test over `main-menu.ftl`, `menu-superadmin.ftl`, `reportsManagement.ftl` + render in local smoke |
| Hibernate mapping left without class (or class without mapping) | Clean compile + app startup (a mapping whose `.hbm.xml` or class is missing is expected to fail at boot; not exercised). Startup does **not** validate the schema: `hbm2ddl.auto=validate` is commented out in `hibernate.cfg.xml` (P-9, refuted in T06) |
| Migration deletes too much, fails on clean DB, or half-applies | Run twice on a throwaway DB copy + run on a DB where objects are absent; row counts of non-TIP `parameters` before/after |
| Leftover TIP text (i18n, docs) | Success-criteria grep |
| Behavior regression in Project Partners save | Local smoke: PL assignment save. No automated test covers this action — accepted, checked at the HITL pause |
| Test pinned to a removed name | Unit suite with `-am` (`ExceptionEmailTest` touched) |

## 8. Constitutional Compliance Checklist

- [x] Phase replication: not affected (no save chain changes; the TIP email branch is removed only).
- [x] Save validation: not affected.
- [x] Permissions: no new action; removed actions take their mappings with them.
- [x] Specificity: three specificities removed from both `APConstants.java` and from `parameters` via migration (inverse of Hard rule 4).
- [x] Migrations: two Flyway files with the `V<…>__<Description>.sql` naming, timestamps from the real clock.
- [x] i18n: keys removed only; no new strings.
- [x] License header: no new Java file.
- [x] Code style: Checkstyle delta gate.
- [x] REST: not affected.
- [x] Audit: `TipParameters` audit integration removed with the entity; no `auditlog` rows reference it (proposal §3).
- [x] Dependency floors preserved.
- [x] Branching: feature branch from `staging` with `--no-track`; merge target `staging`.

## 9. Open Questions

- ~~Q1 — Who dumps the `tip_parameters` row in each real environment (AICCRA prod, forks) and where is it stored? (OPS-001)~~ Closed 2026-12-14: no dump (OPS-001 withdrawn).
- ~~Q2 — Is TIP enabled in production for any fork (REAP, PABRA, FSRP)? To be confirmed before merge.~~ Closed 2026-12-14: owner decision "TIP will not be used in any environment"; AICCRA production checked, all `false` (Decision Log).

## 10. Decision Log

- 2026-12-14 — Remove TIP entirely, including the code — Rationale: unused pilot; git history preserves the code (user decision, after briefly considering "disconnect only").
- 2026-12-14 — Drop `tip_parameters` — Rationale: user decision; mitigated by a pre-deploy dump (OPS-001) because data is not recoverable from git. (Mitigation withdrawn later the same day, see below.)
- 2026-12-14 — Remove `AESConvert` — Rationale: only TIP uses it ("quita todo lo de tip").
- 2026-12-14 — TIP will not be used in any environment, forks included — Rationale: owner decision (Kenji). Closes P-5 for REAP, PABRA and FSRP without a per-fork query; AICCRA production was also checked by query (all three flags `false`).
- 2026-12-14 — Withdraw OPS-001 (no pre-deploy dump of `tip_parameters`) — Rationale: owner decision (Kenji), "no hay necesidad de mantener los datos"; TIP will not be used in any environment. Consequence: the table's row (TIP endpoints, token, keys, team email) is lost on deploy, and a rollback re-creates the table empty.
- 2026-12-14 — Edit the constitutional documents `docs/trd/trd.md` and `docs/ux-ui/design.md` (T05): drop the `action/tip` package, `struts-tip.xml`, and the `tip/tipEmbedded.ftl` and `superadmin/tipManagement.ftl` screens — Rationale: DOC-001; the baseline must not describe code that no longer exists. The edit removes inventory only and adds no new rule. It is not raised as a separate epic because it records a removal this spec already approved. **Condition:** the IBD team lead plus one of the PMU, QA or Tech leads review these two files before the branch merges into `staging` (CLAUDE.md "Constitutional change process").
