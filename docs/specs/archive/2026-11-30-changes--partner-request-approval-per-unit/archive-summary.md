# Archive Summary — Partner request approval per Global Unit

> **Outcome: delivered.** Each Global Unit's administrators now review that unit's partner and country-office requests on the admin screen.
>
> - **Per-request check:** who may decide is checked per request, against the request's own unit, after the row lock. A crafted id or a stale tab cannot reach another unit's request.
> - **Duplicate guard:** an accept is refused when the same normalized name already exists in the same headquarters country.
> - **Alerts:** new-request alerts go to the unit's administrators, with support in CC. They fall back to support when the lookup fails.
> - **Superadmin screen removed (T10):** a superadmin decides from the admin screen of the unit they are working in.
>
> **Validation: 0 FAIL.** Every WARN was closed or accepted. 1,491 tests are green, and five live rounds ran on a throwaway DB.

## 1. Document Control

| Field | Value |
|---|---|
| Spec ID | CHG-PARTUNIT-001 |
| Original spec path | `docs/specs/changes/partner-request-approval-per-unit/` |
| Archive path | `docs/specs/archive/2026-11-30-changes--partner-request-approval-per-unit/` (citations in the admin agent-context and the email catalog are repointed by kaizen P9 on `staging`) |
| Archive date | 2026-11-30 |
| Branch | `revive-local-partner-request-approval`. Origin is at `76a53f11a5`; the T13, T13b, T14 and archive commits are local, **not pushed** |
| Owner | Kenji Tanaka (IBD) |
| Approval mode | Gated. Routine gates were pre-approved from T06 on, while the owner was away |
| Depends on | `archive/2026-11-20-changes--revive-local-partner-request-approval` (CHG-PARTREQ-001), `archive/2026-11-20-changes--partner-request-routing-specificity` (CHG-PARTROUTE-001) |

## 2. Final Status

| Item | Result |
|---|---|
| Tasks | T01–T13b all `[x]`, plus a post-closure live check (T14) |
| Validation | **Archive-ready.** First pass: WARN, no FAIL. All WARNs are closed: screenshot HITL delegated to the Leader and done, design detector waived by the owner, cross-document figures corrected, design § 14 sentence corrected at archive |
| Tests | `Tests run: 1491, Failures: 0, Errors: 0, Skipped: 0`, clean compile 2433 / 1066 / 154, Checkstyle delta 0 |
| Live | Local MARLO on `partunit_probe`: T08 (10 steps), T11, T12, T13b red/green, T14. `marlo-dev.properties` was restored and `cmp`-verified after each round |

## 3. Requirements Delivered

| Group | IDs | Evidence |
|---|---|---|
| Functional | FN-001 to FN-003, FN-005 (amended in T10), FN-006 to FN-011 | Manager, action and alert suites; T08, T12 and T13b live |
| Retired | FN-004, UI-003 (the superadmin global list and its screen; owner decision, T10) | `requirements.md` Decision Log 2026-11-30 |
| Security | SEC-001 to SEC-003, SEC-004 (amended), SEC-005 | Guard tests; T08 step 4 crafted cross-unit POST, with a falsifier run red then green |
| UI | UI-001, UI-002, UI-004 | View pins; parse test G1; screenshots; T13 (no misleading global toast) |
| Removal | RM-001 (one route), RM-002 (superadmin screen gone, `/superadmin/marloInstitutions.do` → 404) | `PartnerRequestReviewViewsTest`; T11 |
| Non-functional / Ops | NF-001 to NF-004, OPS-001, OPS-002 | No unit-specific code; suite green; i18n gate; one INFO / WARN line per outcome |

## 4. Files Changed Summary

From `git diff e365e6a950^..HEAD` outside `docs/`: 52 files, +3,293 / −356.

| Area | Files |
|---|---|
| marlo-data | `RoleDAO` / `RoleMySQLDAO` (`findAdministeredUnitIds`, `findUnitAdministrators`), `RoleManager(Impl)`, `PartnerRequestDAO` / `MySQLDAO` (`findPendingForReview(ReviewerScope)`), `LocElementDAO.lockForUpdate`, `InstitutionDAO.findActiveHeadquarteredIn`, `PartnerRequestManager(Impl)`; new `ReviewerScope`, `InstitutionNames`; `PartnerRequestOutcome` (NOT_AUTHORIZED, DUPLICATE) |
| marlo-web Java | `BaseAction` (`buildReviewerScope`, `isPartnerRequestReviewer`), `PartnerRequestAction`, `RejectPartnerRequestAction`, `EditPartnerRequestAction`, `PartnersSaveAction`, `RequestCountryOfficeAction`, `PartnerRequestEmails`; new `PartnerRequestReviewerInterceptor` |
| Config / i18n | `struts-json.xml`, `struts-admin.xml`, `struts-superadmin.xml`, `global.properties`, `custom/aicrra.properties`, `custom/aiccra3.properties` |
| Views | New `global/views/partnerRequests/reviewBody.ftl`; admin shell `crp/views/admin/marloInstitutions.ftl`; `menu-admin.ftl`; `institutionRequestMacro.ftl`; `generalMessages.ftl` (opt-in `prqOwnMessages`); `marloInstitutions.js`. **Deleted:** `global/views/superadmin/marloInstitutions.ftl` |
| Tests | 5 new suites (`ReviewerScopeTest`, `InstitutionNamesTest`, `PartnerRequestReviewerInterceptorTest`, `PartnerRequestReviewViewsTest`, `PartnerRequestReviewTemplatesParseTest`) and 9 extended (manager and action guards, alert suites, `PartnersSaveAction*`, routing parity, `CrpUsersActionDirectoryTest`) |
| Docs | `docs/specs/domain/admin/agent-context.md` § Partner Requests; `reports/ai-context/role-assignment-email-catalog.md` § 17; `reports/ai-context/struts-critical-routing-catalog.md` |

## 5. Test Evidence Summary

| Layer | Evidence |
|---|---|
| Unit | 1,491 green. Manager guard (order NOT_FOUND → NOT_AUTHORIZED → WRONG_KIND → ALREADY_HANDLED), duplicate normalization, alert recipients and fallback, view pins, template parse (G1) |
| Probes (throwaway DB) | t02 listing by scope; t03 concurrent accepts → one institution; G5 duplicate decision against real data |
| Live | T08 (cross-unit refusal, duplicates, alerts for units 45 and 47, GET writes nothing); T11 (superadmin route 404); T12 (accept, office batch, partner alert); T13b (toast gone, XSS not reproduced, office alert with `(GB)`); T14 (other pages keep their global messages) |

## 6. Validation Summary

- **Verdict:** archive-ready (`validation-report.md` §§ 12–14). The first pass was WARN.
- **Closed WARNs:**
  - T08 / T11 screenshot HITL: delegated by the owner and reviewed.
  - Design detector: waived by the owner.
  - Four cross-document figures: corrected.
  - D8 evidence form: accepted at the HITL.
  - Design § 14 query count: corrected at archive.
- **Post-validation work:**
  - T09: alert fallback.
  - T10: superadmin screen removed.
  - T11 / T12: live re-checks.
  - T13 / T13b: the misleading toast, found by the screenshot review, fixed and live-verified.
  - T14: live check of other pages.

## 7. Accepted Warnings Or Follow-Ups

| # | Follow-up | Where |
|---|---|---|
| 1 | `generalMessages.ftl` renders every action message and error with `escape="false"` on every other page. This may be a stored-XSS path wherever a message carries user text | Its own bugfix spec |
| 2 | `RequestCountryOfficeAction` reports success and sends the alert even with an empty country list | Backlog |
| 3 | The old `/superadmin/marloInstitutions.do` gives a raw 404; consider a redirect to the admin screen | Backlog |
| 4 | R-8: forks (icipe/FSRP, MARLO + REAP) must check unit administrators and the `menu-admin.ftl` `[#else]` branch before this reaches them | Release / fork owners |
| 5 | R-7: run a production query confirming every active unit has an active administrator with an email | Before production deploy |
| 6 | TRD § 8.2, the UX screen inventory and the repointed citations | Pending items in `docs/specs/kaizen/changes--partner-request-approval-per-unit.md`, applied on `staging` |
| 7 | Carried advisories A3 / A4 and the per-task advisories | `validation-report.md` § 7, `execution.md` |

## 8. Historical Notes

- **Owner-approved amendments:**
  - T03 falsifier (a) and design § 7.3 / R-6 (observed lock behaviour: deadlock, not two institutions);
  - the admin-shell guard (SEC-003);
  - the new-partner alert wording;
  - T09;
  - T10;
  - the budget, raised three times (~1,450 → ~2,200 → ~2,700 → ~3,100 LOC), with probes counted outside the tripwire.
- **Defects found in-run:**
  - T02: missing GPL header on a probe;
  - T04: a test that could not fail;
  - T07: a FreeMarker parse error, found only by the live run;
  - T08: an unmeasured persona claim;
  - T10: two stale catalog sentences;
  - T12: wrong probe parameter;
  - the misleading toast after every accept, which was visible in the T08 screenshots from the start.
- **Evidence privacy:** the repository is public. Every email address in `probes/` is redacted to a placeholder or is a `*@example.invalid` probe address.
- `judgment.md` records the dual review held at specify time.

## 9. Diagrams

The spec has no `diagrams/` folder and fills no baseline diagram slot, so there is nothing to link or mark stale.
