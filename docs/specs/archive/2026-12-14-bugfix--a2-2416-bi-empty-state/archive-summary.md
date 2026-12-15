# BI Module Empty State — Archive Summary

**Outcome: delivered.** An instance with no BI dashboards configured now shows a "BI dashboards coming soon"
placeholder on `bi.do` and `feedback.do`, instead of a blank page and an uncaught `TypeError`. A missing
`bi_widget_url` no longer causes a FreeMarker 500. The fix has been on `main` since 2026-09-01 (PR #2721) and on
`staging` and `dev` since late August. The original failure was reproduced in a browser on 2026-12-14 and the fix
removes it on identical data. One criterion, AC-010 (`feedback.do` in the browser after the merge), was verified only
before the merge and is accepted as a follow-up.

## 1. Document Control

| Field | Value |
|---|---|
| Spec ID | BUG-BI-EMPTY-001 |
| Jira | A2-2416 (subtask of A2-2407); scope addition A2-2428 |
| Owner | IBD Team — Kevin Collazos |
| Archived by | `/akili-archive bugfix/a2-2416-bi-empty-state` on `staging`, with the owner's approval to archive without `test-report.md`, `validation-report.md` or a QA re-run |

## 2. Original Spec Path

`docs/specs/bugfix/a2-2416-bi-empty-state/`

## 3. Archive Date

2026-12-14

## 4. Final Status

| Task | State |
|---|---|
| T01 Reproduce the failure | Done — JS control flow 2026-08-24; rendered page in a browser 2026-12-14 |
| T02 i18n keys | Done, `eb2bdfde50` |
| T03 Placeholder branch in `biDashboard.ftl` | Done, `eb2bdfde50` (layout fix `b127eb4903`) |
| T04 Guard the widget `<script>` | Done, `eb2bdfde50` |
| T05 Guard `biDashboard.js` | Done, `eb2bdfde50` |
| T06 Cache-busting bump | Done, `?20260824` |
| T07 Regression pass with reports | Done, browser 2026-08-24 and 2026-08-26 |
| T08 Direct URL with the module disabled | Done 2026-12-10 (AC-005) |
| T09 ai-context check | Done — no BI section exists in either runbook |
| T10 PR and QA hand-off | PR superseded: the fix reached `main` through PR #2721. QA re-run not done; see F-1 |

## 5. Requirements Delivered

| Requirement | Delivered as | Evidence |
|---|---|---|
| F-001 Placeholder on `bi.do` (AC-001, AC-007) | `[#else]` arm in `biDashboard.ftl` | Browser 2026-08-24, 2026-08-26, 2026-12-14 |
| F-002, F-003 No uncaught exception, handlers registered (AC-002) | Guards in `addEvents()` and `executePetition()` | 0 → 4 handlers (2026-08-24); 0 → 1 `message` handler in the browser (2026-12-14) |
| F-004 Missing `bi_widget_url` does not 500 (AC-004) | `[#if BiAppURL?has_content]` | Browser 2026-08-26 under AICCRA_III |
| F-005 Same copy for every role (AC-007) | No role branching in the view | By construction |
| F-006 Direct URL with the module disabled (AC-005) | Route stays reachable; flag hides the menu entry only (DR-004) | `curl` with session, 2026-12-10, with a flag-on control |
| N-001 No regression with reports (AC-003) | Guards inert when reports exist | Browser 2026-08-24, 2026-08-26 |
| N-002 Cache busting (AC-006) | `biDashboard.js?20260824` | Requested by the page, 2026-08-24 |
| F-007 No literal `undefined` (A2-2428, AC-008, AC-009) | `setReportTitle()` selector and `|| ''` | Live control 2026-08-26 |
| F-008–F-010 Same empty state on `feedback.do` (AC-010) | `feedbackStatus.ftl`, `feedbackStatus.js` | Pre-merge only; see F-1 |
| F-011, F-012 Null-tolerant `findAll()` callers (AC-011) | `FeedbackStatusAction`, `BiReportsAction` | Pre-merge, 2026-08-24 |

## 6. Files Changed Summary

| Commit | Files |
|---|---|
| `eb2bdfde50` | `biDashboard.ftl`, `biDashboard.js`, `global.properties`, `custom/aiccra3.properties`, `custom/aicrra.properties` |
| `3c0fb2405e` (A2-2428) | `biDashboard.js` |
| `e782d25a90` | `BiReportsAction.java`, `FeedbackStatusAction.java`, `feedbackStatus.ftl`, `feedbackStatus.js` |
| `b127eb4903` | `biDashboard.ftl`, `feedbackStatus.ftl`, `header.ftl`, `global.css` |

No migration. No change in git to any of these BI files after 2026-08-26.

## 7. Test Evidence Summary

Manual only; MARLO has no FTL or JS unit-test infrastructure (tasks.md §5). The Verification Log in `tasks.md` §9
holds the offline JS control-flow checks, four browser passes (2026-08-24, 2026-08-26, 2026-12-14) and the
direct-URL check (2026-12-10). No automated test was kept.

## 8. Validation Summary

`/akili-validate` was not run.

## 9. Accepted Warnings Or Follow-Ups

| ID | Item | Route |
|---|---|---|
| F-1 | AC-010: `feedback.do` empty state in a browser after the merge, and QA's A2-2407-TC07 re-run. The reasoning chain was closed by inspection on 2026-08-26 and the code has been in production since 2026-09-01 with no report | Accepted; the 2026-12-14 Playwright method (own cookie jar) can verify it in one pass if wanted |
| F-2 | Re-enabling BI for FSRP: set `crp_bi_module_active=true` for its global unit; users with an open session must log in again | Operational decision for the owners (tasks.md §6) |
| F-3 | `BiReportsMySQLDAO.findAll()` returns `null` on no rows; guarded at the call sites only | Its own ticket, with the wider DAO `return null` audit (requirements §9) |
| F-4 | `$('.setFullScreen')` in `addEvents()` matches no element; the binding is dead | Its own ticket |

## 10. Historical Notes

- The spec stayed active for 104 days after its code reached `main`, because its last tasks were a QA hand-off and a
  manual check. The 2026-12-10 drift audit flagged it (M31).
- Two local database mishaps during the August verification: four `bi_reports` rows deleted without a backup (fully
  restored from the ROW binlog), and an emptied Flyway `schema_version` (re-baselined). Both were caused by multi-line
  SQL executed partially. See the Verification Log for the recovery and the process fix.
- AC-005 was reworded on 2026-12-10 (`8015a317fc`) to match the route's real behaviour: the flag hides the menu entry,
  it does not block the route.

## 11. Diagrams

None.
