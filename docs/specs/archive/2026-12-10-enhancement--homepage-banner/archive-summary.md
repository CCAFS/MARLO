# Homepage Banner — Archive Summary

**Outcome: delivered.** The homepage banner is no longer hardcoded AICCRA content. Each Global Unit's administrator sets its title, description and image from `/admin/{crp}/homepageBannerManagement`. The banner is hidden when all three are empty, and the Africa map with its hotspots is gone. All 13 tasks shipped on 2026-08-28 and 2026-08-31 under A2-2398, reached `main` on 2026-09-01 (PR #2722), and the Jira issue is "Released Into Live". The spec stayed in Draft until this archive. It was amended to match the code, and the owner accepted that no test or validation report exists.

## 1. Document Control

| Field | Value |
|---|---|
| Spec ID | ENH-HOMEPAGE-BANNER-001 |
| Jira | A2-2398 (US1 – Re-design MARLO home page), Released Into Live |
| Owner | IBD Team — Alliance of Bioversity International and CIAT |
| Archived by | `/akili-archive enhancement/homepage-banner` on `staging`, with the owner's approval to archive without `test-report.md` / `validation-report.md` |

## 2. Original Spec Path

`docs/specs/enhancement/homepage-banner/`

## 3. Archive Date

2026-12-10

## 4. Final Status

| Item | State |
|---|---|
| Tasks | T01–T13 done |
| Code on `staging` | `c0898f1b91` (T01–T02), `689e92f3c0` (T03–T08, T11 i18n), `385151a02e` (T09–T11), `282cf46e27` (T12), `ca994f7b86` (empty-row fix), `738d510146` (field spacing) |
| Code on `main` | `d575d81eb9`, merge of PR #2722, 2026-09-01 |
| Verification | Manual QA in `tasks.md` §3b (T13), recorded by `248fce26f7`, `340ab4a28d`, `c569a5f160` |
| Tests | 26 unit tests in 3 classes |
| Validation | Not run; the owner accepted its absence |
| Pre-AKILI | Yes. No `proposal.md`, `execution.md`, `test-report.md` or `validation-report.md` |

## 5. Requirements Delivered

| Requirement | Delivered as | Evidence |
|---|---|---|
| FN-001, FN-002 one banner per Global Unit, edited from `/admin` | `HomepageBannerManagementAction` + `crpAdminStack`; upsert of a single row | §3b T06, T07/T08 |
| FN-003, FN-005 rendered from data, each field optional | `dashboard.ftl:50`, `DashboardAction.loadHomepageBanner()` | §3b T10/T11 (seven content combinations), T09/T10 in situ |
| FN-004 hidden when empty | `HomepageBanner.isEmpty()`; no markup emitted | §3b FN-004 re-verified on AICCRA |
| FN-006 `homepage_hide_section_map` override kept | Template condition unchanged | §3b "FN-006 … verified" |
| FN-007 remove image | `removeImage` handled before upload | §3b FN-007 |
| FN-008 collapse persists | New key `marlo.homepageBanner.collapsed` | §3b T10/T11 |
| FN-009, NF-003 hotspots and `cluster` names removed | `385151a02e`, `689e92f3c0` | `grep -i cluster` re-run 2026-12-10: only `namespace="/clusters"` |
| DA-001…DA-005, MIG-001 table + AICCRA seed by acronym | `V2_6_0_20260828_0900__CreateHomepageBannerTable.sql` | §3b T01 |
| MIG-002 image uploaded after deploy | Manual step, `tasks.md` §6 | Done locally (§3b); production not evidenced |
| SEC-001…SEC-005 admin stack, content check, path safety, 2 MB cap, public route | `HomepageBannerImageStore`, validator, `struts-data.xml` | 20 unit tests; §3b format/size rejection |
| OPS-001 unwritable uploads folder keeps the text | Error key + two ERROR log lines | §3b "OPS-001 … verified" |
| NF-001 one extra query per homepage render | One `findByGlobalUnit` call | Not measured |

## 6. Files Changed Summary

From `git diff --stat c0898f1b91^ 738d510146` over `marlo-web`, `marlo-data` and `reports`: 27 files, +1776 / −162.

| Area | Files | Task |
|---|---|---|
| Migration | `V2_6_0_20260828_0900__CreateHomepageBannerTable.sql` | T01 |
| Data layer (marlo-data) | `HomepageBanner` model + `.hbm.xml`, DAO, MySQL DAO, Manager, ManagerImpl, `hibernate.cfg.xml` | T02 |
| Admin write path | `HomepageBannerImageStore`, `HomepageBannerManagementValidator`, `HomepageBannerManagementAction`, `DownloadHomepageBannerImageAction`, `struts-admin.xml`, `struts-data.xml`, `menu-admin.ftl`, `homepageBannerManagement.ftl`, `homepageBanner.css` | T03–T08 |
| Homepage | `DashboardAction.java`, `dashboard.ftl`, `dashboard.css`, `dashboard.js` | T09–T11 |
| i18n | `global.properties` (7 `dashboard.cluster.*` keys retired, banner keys added), `custom/test.properties` | T07, T11 |
| Tests | `HomepageBannerImageStoreTest`, `HomepageBannerManagementValidatorTest`, `HomepageBannerTest` | T03, T05, fix |
| Docs | `reports/ai-context/struts-critical-routing-catalog.md` | T12 |

## 7. Test Evidence Summary

| Suite | Result | Source |
|---|---|---|
| `HomepageBannerImageStoreTest` | 13 passing | §3b T03 (13 `@Test` on `staging`) |
| `HomepageBannerManagementValidatorTest` | 7 passing | §3b T05 (7 `@Test`) |
| `HomepageBannerTest` | 6 passing (written after the code, so they describe what it already does) | §3b defect section (6 `@Test`) |
| Manual QA, local Tomcat + MySQL, authenticated AICCRA admin | All §6 acceptance criteria, failure paths exercised | `tasks.md` §3b |
| Checkstyle 8.18, run directly | Zero violations on new and modified Java files | §3b |

The suite was not re-run at archive.

## 8. Validation Summary

| Area | Result |
|---|---|
| `/akili-validate` | Not run; the owner accepted its absence |
| Drift audit | `audits/drift-2026-12-10.md` H12 flagged the spec as Draft although it had shipped. Closed by this archive |

## 9. Accepted Warnings Or Follow-Ups

| Id | Item | Disposition |
|---|---|---|
| A-1 | No `test-report.md` / `validation-report.md` | Accepted by the owner; §3b plus the three test classes stand in |
| A-2 | DoD items with no evidence: constitutional checklist in a PR description, SonarCloud, Snyk, PMU sign-off, production check | Accepted at archive; marked in `tasks.md` §8 |
| A-3 | Not recorded in §3b although the Testing Plan lists them: non-admin denial, remove + new file in one save, NF-001 query count, keyboard activation of the toggle, widths 1200 / 1920 | Accepted; no ACs depend on them |
| F-1 | `DownloadHomepageBannerImageAction` logs "… is not on disk" when the folder is unreadable | Follow-up outside this spec; behaviour is correct (302) |
| F-2 | MIG-002 post-deploy upload of the AICCRA image in production | Owner check; not evidenced here |
| F-3 | The image route keeps serving while `homepage_hide_section_map` hides the banner | By design (SEC-005); recorded so nobody reads the flag as access control |

## 10. Historical Notes

- Written and implemented in one day (2026-08-28) on the existing `A2-2398-US1-Re-design-MARLO-home-page` branch rather than a dedicated one. The branch reached `staging` by fast-forward.
- Manual QA found that `save()` inserted an all-NULL row for a Global Unit with no banner. Fixed in `ca994f7b86`: the insert is skipped only when the row is new and empty.
- A misattributed FN-004 observation came from a Global Unit switch in another tab. `getCurrentGlobalUnit()` reads the session, not the URL acronym. Re-verified on AICCRA.
- Commits that touched the banner but are not in the task list: `738d510146` (field spacing). `465864a210`, `2f6d048160` and the other A2-2398 UI commits predate this spec.
- Kaizen retrospective: `docs/specs/kaizen/enhancement--homepage-banner.md`.

## 11. Diagrams

None. The spec has no `diagrams/` folder, and its design made no baseline diagram slot stale.
