# Struts Critical Routing Catalog

## Scope
Operational routing catalog for MARLO internal flows using Struts Actions (`.do`) and Struts JSON (`.json`) only when explicitly configured.

## Global Routing Rules
1. `struts.action.extension = do,,json` allows `.do` and `.json` routes.
2. `struts.action.excludePattern = /api/*` keeps Spring MVC API outside Struts internal routing.
3. Internal module routing should prioritize Struts action mappings in `struts-*.xml` files.

## Critical Modules Catalog

| Module | Struts Package / Namespace | Representative Action Route | Action Class | Interceptor Stack | View Result |
|---|---|---|---|---|---|
| Projects | `projects` / `/projects` | `{crp}/description` | `ProjectDescriptionAction` | `editProjectsStack` | `/WEB-INF/crp/views/projects/projectDescription.ftl` |
| Projects | `projects` / `/projects` | `{crp}/partners` | `ProjectPartnerAction` | `editProjectsStack` | `/WEB-INF/crp/views/projects/projectPartners.ftl` |
| Projects | `projects` / `/projects` | `{crp}/deliverable` | `DeliverableAction` | `editProjectListStack` + `editDeliverable` + `defaultStack` | `/WEB-INF/crp/views/projects/projectDeliverable.ftl` |
| Funding Sources | `fundingSources` / `/fundingSources` | `{crp}/fundingSource` | `FundingSourceAction` | `editFSStack` | `/WEB-INF/crp/views/fundingSources/fundingSource.ftl` |
| POWB | `powb` / `/powb` | `{crp}/financialPlan` | `FinancialPlanAction` | `editPowbStack` | `/WEB-INF/crp/views/powb/powb_financialPlan.ftl` |
| POWB | `powb` / `/powb` | `{crp}/managementGovernance` | `ManagementGovernanceAction` | `editPowbStack` | `/WEB-INF/crp/views/powb/powb_managementGovernance.ftl` |
| Impact Pathway | `impactPathway` / `/impactPathway` | `{crp}/outcomes` | `OutcomesAction` | `impactPathwayStack` | `/WEB-INF/crp/views/impactPathway/outcomes.ftl` |
| Annual Report | `annualReport` / `/annualReport` | `{crp}/melia` | `MeliaAction` | `editReportSynthesisStack` | `/WEB-INF/crp/views/annualReport/annualReport_melia.ftl` |
| Annual Report | `annualReport` / `/annualReport` | `{crp}/governance` | `ManagementGovernanceAction` | `editReportSynthesisStack` | `/WEB-INF/crp/views/annualReport/annualReport_governance.ftl` |
| Admin | `admin` / `/admin` | `{crp}/portfolioManagement` | `PortfolioManagementAction` | `crpAdminStack` | `/WEB-INF/crp/views/admin/portfoliosManagement.ftl` |
| Admin | `admin` / `/admin` | `{crp}/homepageBannerManagement` | `HomepageBannerManagementAction` | `crpAdminStack` | `/WEB-INF/crp/views/admin/homepageBannerManagement.ftl` |
| Admin | `admin` / `/admin` | `{crp}/marloInstitutions` | `PartnerRequestAction` | `i18nFile`, `requireUser`, `crpAdminStack` (no `superAdminValidation`) | `input`: `/WEB-INF/crp/views/admin/marloInstitutions.ftl` (admin shell over `global/views/partnerRequests/reviewBody.ftl`); refusal: global `403` result |
| Admin | `admin` / `/admin` | `{crp}/addPartner` (method `addPartner`) | `PartnerRequestAction` | `i18nFile`, `requireUser`, `crpAdminStack` | `success`: redirect `${crpSession}/marloInstitutions` (`edit=true`, `phaseID`); `input`: the admin shell |
| Partner request decisions (JSON) | `json` / `/` | `rejectPartnerRequest`, `editPartnerRequest`, `acceptOfficesRequest`, `rejectOfficesRequest` | `RejectPartnerRequestAction`, `EditPartnerRequestAction`, `PartnerRequestAction` (`addCountryOffices`, `rejectCountryOffices`) | `logErrorStatus`, `requireUser`, `validPhase`, **`partnerRequestReviewer`**, `defaultStack`, `SecurityControl` | JSON `{success, outcome, outcomes}` |
| Home (OTP sign-in, JSON) | `homeOtp` / `/` (extends `marlo-default,json-default`) | `otpRequestCode`, `otpVerifyCode` (POST only) | `OtpRequestCodeAction`, `OtpVerifyCodeAction` | `otpUnloggedStack` | `json` |
| Data (public) | `data` / `/data` | `homepageBannerImage` | `DownloadHomepageBannerImageAction` | none (public stream) | `stream` result, dynamic `contentType` |

## Interceptor Stack Pointers
1. `crpAdminStack`: includes auth/session + admin access + `canEditCrpAdmin`.
2. `impactPathwayStack`: includes auth/session + `canEditImpactPathway`.
3. `editProjectsStack`: includes auth/session + `canEditProject`.
4. `editFSStack`: includes auth/session + `editFunding`.
5. `editPowbStack`: includes auth/session + `canEditPowbSynthesis`.
6. `editReportSynthesisStack`: includes auth/session + `canEditReportSynthesis`.
7. `editProjectListStack`: lightweight stack used before extra action-level interceptors like `editDeliverable`.

## Partner Request Review Guard (CHG-PARTUNIT-001)
Partner requests are reviewed per Global Unit. Both `/admin/{crp}/marloInstitutions` and `/admin/{crp}/addPartner` run
`crpAdminStack`, which switches the session to the URL's unit and refuses the route unless the unit's
`crp_admin_active` is `true`. The four JSON routes use the `partnerRequestReviewer` interceptor
(`PartnerRequestReviewerInterceptor`) **instead of** `superAdminValidation`. It is declared **inside the `json`
package** (J-1: the package must see it; the static pin `PartnerRequestReviewGuardTest` checks it, and T08 step 1 is the
live proof that the configuration loads) and runs **before** `defaultStack`, handing the session to the action first.

| Gate | Rule | Answer |
|---|---|---|
| `requireUser` | no session | 401 |
| `partnerRequestReviewer` (coarse) | superadmin, or `RoleManager.findAdministeredUnitIds(user)` is non-empty; a query failure refuses | 403 (`BaseAction.NOT_AUTHORIZED`) |
| `ReviewerScope` in `PartnerRequestManager` (fine, per request) | the request's own unit is in the caller's units; a request without a unit only for a superadmin | outcome `notAuthorized`, nothing written, no request data returned, one WARN |
| `/admin/{crp}/marloInstitutions` listing | superadmin, or the **session** unit is administered; else nothing is read | global `403` result (rendered with HTTP 200) |
| `isHttpPost()` in each decision action | GET | `notAllowed`, nothing written |

The session unit is read from the session (`getCurrentGlobalUnit()`), never from `getCrpID()`, which a request
parameter can set. There is **no** `/superadmin` review route (removed by T10, RM-002): a superadmin lists the session
unit from the admin screen and decides any unit's request through the JSON routes. Details and log lines:
`docs/specs/domain/admin/agent-context.md` § *Partner Requests*.

## Public Stream Routes
The `data` package is unauthenticated by design and serves binary content through Struts `stream` results:
`globalUnitLogo` (fixed `image/png`, falls back to a default image) and `homepageBannerImage`
(`${contentType}` supplied by the action, since a banner image may be PNG, JPEG or SVG; **no** default-image
fallback — a missing image is a 404, because the homepage only emits the `img` element when a banner names a
file). Both actions derive the file path from a Global Unit acronym and accept no path fragment from the
caller.

## JSON Usage Note
`projectListStack` includes `SecurityControl` and is the key stack for JSON security checks. Use it only for existing JSON endpoints and avoid introducing new JSON paths unless required by current architecture.

## Source References
- `marlo-web/src/main/resources/struts.xml`
- `marlo-web/src/main/resources/struts-projects.xml`
- `marlo-web/src/main/resources/struts-fundingSources.xml`
- `marlo-web/src/main/resources/struts-powb.xml`
- `marlo-web/src/main/resources/struts-impactPathway.xml`
- `marlo-web/src/main/resources/struts-annualReport.xml`
- `marlo-web/src/main/resources/struts-admin.xml`
- `marlo-web/src/main/resources/struts-superadmin.xml`
- `marlo-web/src/main/resources/struts-json.xml` (`partnerRequestReviewer`, the four partner request routes)
