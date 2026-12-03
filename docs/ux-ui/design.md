# MARLO — System Design (UI/UX Blueprint)

**Status:** Living document. Version: 1.1 (Constitutional Baseline), amended by `epic/design-language-baseline`.
**Owner:** IBD Team — Alliance of Bioversity International and CIAT.
**Last Updated:** 2026-12-02.
**Related:** [docs/prd.md](../prd.md), [docs/trd/trd.md](../trd/trd.md), [reports/ai-context/frontend-composition-map.md](../../reports/ai-context/frontend-composition-map.md).

> This document defines MARLO's **UI/UX system**: how pages are composed, how forms behave, what visual and interaction primitives exist, and what the platform commits to in terms of consistency and accessibility. It is *not* a brand book; it is the rule set the codebase already follows and that future contributions must respect.

---

## 1. Product Experience Principles

These are the experience principles that guide every UI decision in MARLO. They are derived from the platform's role as a multi-stakeholder, evidence-driven research-management tool.

- 1-01 **Evidence over decoration.** The interface exists to capture and surface auditable data. Visual flourish must never obscure the data, the validation state, or the audit trail.
- 1-02 **Phase-aware by default.** Every screen that touches phased data MUST make the active phase explicit and MUST signal when an action will replicate forward. Users should never lose data because they did not realize they were in a different phase.
- 1-03 **Quality is part of the workflow.** QA feedback is a peer of the data, not a separate tool. Validation messages and reviewer comments live next to the field they describe.
- 1-04 **Forgiving but auditable.** Save states are explicit (`Save` vs. `Save & Continue`). Drafts are common. The audit log captures what changed — the UI captures who is about to change it.
- 1-05 **Multi-tenant clarity.** A user who works across more than one Global Unit (CRP / Platform / Center) MUST always see *which* one they are operating on, in the page chrome.
- 1-06 **Accessibility as a constraint, not a feature.** WCAG 2.1 AA is the floor; new components MUST be keyboard-navigable and announce state changes.
- 1-07 **Stable navigation.** Major menus are predictable across releases. Adding a section is a constitutional event; renaming or moving one is a notice-required change.
- 1-08 **Internationalization-first.** No string lives in a `.ftl` or `.java` file. Every label, message, tooltip, and validation hint is i18n-keyed.
- 1-09 **Progressive disclosure.** Long forms (POWB, AR, OICRs) use accordions, expandable blocks, and stepwise sections to keep cognitive load manageable.
- 1-10 **Power BI is part of the experience.** When analytical context is more useful than a transactional view, link out to or embed the relevant dashboard rather than rebuild it inside the form.

---

## 2. Information Architecture

MARLO's information architecture mirrors the lifecycle of a research program.

### 2.1 Top-level zones

1. **Home / Dashboard** — landing page per Global Unit, with active-phase summary and quick links to current cluster work.
2. **Impact Pathway** — strategic structure: SLOs, IDOs, outcomes, cross-cutting issues, country collaborations.
3. **POWB (Plan of Work and Budget)** — annual planning per cluster + program-level synthesis (Financial Plan, Management Governance, etc.).
4. **Projects / Clusters** — operational layer: Description, Partners, Locations, Activities, Deliverables, Innovations, OICRs, Studies, Highlights, Case Studies.
5. **Funding Sources** — donor and budget-line management, linked to deliverables and clusters.
6. **Quality Assurance (QA)** — feedback queue, validation states, dashboards.
7. **Annual Report (AR)** — narrative + indicator synthesis per cluster + program-wide.
8. **Synthesis / Summaries** — cross-cutting aggregations (CRP indicators, MELIA, governance, communications).
9. **Publications / Studies / TIP** — specialized output flows (publications, expected studies, technology innovation profile).
10. **Business Intelligence (BI)** — dashboard hub (`/bi/{crp}/bi`).
11. **AI** — entry points to text mining, report generator, chatbot.
12. **Admin** — Program-level configuration: portfolios, partners, roles, locations, parameters, specificities, notifications, email tracking, bulk replication, system messages.
13. **Super Admin** — System-level governance: Global Units, phases, system parameters.

### 2.2 Multi-tenant scoping

URLs are scoped by `{crp}` (the Global Unit acronym). Examples:

- `/projects/{crp}/description.do`
- `/powb/{crp}/financialPlan.do`
- `/annualReport/{crp}/melia.do`
- `/admin/{crp}/portfolioManagement.do`
- `/bi/{crp}/bi.do`
- `/api/v2/...` — Spring MVC REST (out of `.do` namespace).

`{crp}` validation is enforced by interceptors (`validCrp`, `validSessionCrp`).

### 2.3 Phase context

Every phased screen renders the **active phase chip** in the page header (e.g., `POWB 2026`, `AR 2025`, `UpKeep 2026`). The chip exposes a phase switcher when the user has rights to view past phases (read-only) or work in future phases.

---

## 3. Primary User Flows

### 3.1 Annual planning flow (Cluster Coordinator)

1. Land on Home Dashboard → see active POWB phase chip and incomplete sections list.
2. Open Project Description → fill required fields, save.
3. Open Project Partners → add partner institutions (CLARISA-backed selector).
4. Open Activities → register activities with timelines and partner ownership.
5. Open Deliverables → add deliverables with metadata, expected dissemination, and Open Access intent.
6. Open Innovations → register innovations with Scaling Readiness 0–9.
7. Open OICRs → register outcome impact case reports with maturity classification.
8. Submit cluster plan → status moves to *Awaiting QA*.

### 3.2 Annual reporting flow (Cluster Coordinator)

1. Phase chip shows AR 2025.
2. Open Project Description (Reporting view) → confirm or update fields.
3. Open Deliverable → upload the deliverable artifact / DOI / dissemination evidence.
4. Open OICR → mark maturity, attach evidence.
5. Open AR Synthesis sections (MELIA, Governance, Communications, Cross-Cutting).
6. Submit → QA reviewers receive items in their queue.

### 3.3 QA flow (QA Reviewer)

1. Open QA queue → filter by cluster + section + status.
2. Open item → review fields side-by-side with previous-phase values when available.
3. Add structured feedback comments (one comment can be field-scoped).
4. Mark item *Validated* / *Needs revision*.
5. QA dashboard refreshes (≤ 30 minutes during active periods).

### 3.4 PMU synthesis & report generation

1. Open BI hub → cluster completeness dashboard.
2. Use AI Reports Generator → produce a cluster-specific narrative grounded in MARLO data.
3. Edit, validate, export the donor-ready report.

### 3.5 Public consumption

1. Public reader visits embedded dashboards (Power BI JS API).
2. Drill-through links resolve to other public dashboards or to public-safe MARLO views.

---

## 4. Screen Inventory

A screen is a routed view that includes `global/pages/header.ftl`, minus the error pages. Supporting partials,
`*_TEMPLATE.ftl` files and the legacy `center/views` folder are excluded. Every screen is a row below.

- **Page mode:** `Operate` (the page changes data or triggers an action) or `Read`.
- **Primary CTA:** an `Operate` row names its one primary control as a selector, otherwise `—`. Notes carry the
  evidence for any CTA that is not the standard `button[name="save"]` and for `Read` rows.
- **Paths:** short paths are relative to `marlo-web/src/main/webapp/WEB-INF/crp/views/` or
  `marlo-web/src/main/webapp/WEB-INF/global/views/`; a path starting with `global/pages/` is relative to `WEB-INF/`.

Module specs may add screens, but renaming or removing a screen here is a constitutional event.

### 4.1 Home

| Screen | Page mode | Primary CTA | Notes |
|---|---|---|---|
| `home/dashboard.ftl` | Read | — | Landing page with active-phase summary; no action of its own (`#scheduleJump` is navigation). |

### 4.2 Impact Pathway

| Screen | Page mode | Primary CTA | Notes |
|---|---|---|---|
| `impactPathway/clusterActivities.ftl` | Operate | `button[name="save"]` |  |
| `impactPathway/outcomes.ftl` | Operate | `button[name="save"]` |  |

### 4.3 POWB

| Screen | Page mode | Primary CTA | Notes |
|---|---|---|---|
| `powb/powb_adjustmentsChanges.ftl` | Operate | `button[name="save"]` |  |
| `powb/powb_collaborationIntegration.ftl` | Operate | `button[name="save"]` |  |
| `powb/powb_crossCuttingDimensions.ftl` | Operate | `button[name="save"]` |  |
| `powb/powb_crpStaffing.ftl` | Operate | `button[name="save"]` |  |
| `powb/powb_evidenceRelevant.ftl` | Operate | `button[name="save"]` |  |
| `powb/powb_expectedProgress.ftl` | Operate | `button[name="save"]` |  |
| `powb/powb_financialPlan.ftl` | Operate | `button[name="save"]` |  |
| `powb/powb_managementGovernance.ftl` | Operate | `button[name="save"]` |  |
| `powb/powb_managementRisks.ftl` | Operate | `button[name="save"]` |  |
| `powb/powb_mel.ftl` | Operate | `button[name="save"]` |  |
| `powb/powb_plansByFlagship.ftl` | Operate | `button[name="save"]` |  |
| `powb2019/powb2019_adjustmentsChanges.ftl` | Operate | `button[name="save"]` | (legacy, frozen) |
| `powb2019/powb2019_expectedProgress.ftl` | Operate | `button[name="save"]` | (legacy, frozen) |
| `powb2019/powb2019_plannedBudget.ftl` | Operate | `button[name="save"]` | (legacy, frozen) |
| `powb2019/powb2019_plannedCollaboration.ftl` | Operate | `button[name="save"]` | (legacy, frozen) |
| `powb2019/powb2019_plannedStudies.ftl` | Operate | `button[name="save"]` | (legacy, frozen) |
| `powb2019/powb2019_programChanges.ftl` | Operate | `button[name="save"]` | (legacy, frozen) |

### 4.4 Projects / Clusters

| Screen | Page mode | Primary CTA | Notes |
|---|---|---|---|
| `projects/deliverableList.ftl` | Operate | `.dlv-btn--primary` | Add deliverable link. Rendered only with canEdit. `deliverableList.ftl:206`. |
| `projects/feedbackStatus.ftl` | Read | — | Form wrapper around an embedded BI report; no save or action control. |
| `projects/projectActivities.ftl` | Operate | `button[name="save"]` |  |
| `projects/projectBudgetByFlagships.ftl` | Operate | `button[name="save"]` |  |
| `projects/projectBudgetByPartners.ftl` | Operate | `button[name="save"]` |  |
| `projects/projectCcafsOutcomes.ftl` | Operate | `button[name="save"]` |  |
| `projects/projectCenterPrograms.ftl` | Operate | `button[name="save"]` |  |
| `projects/projectContributionCrp.ftl` | Operate | `button[name="save"]` |  |
| `projects/projectContributionsCrpList.ftl` | Operate | `.addOutcomeBlock .button-blue` | Add outcome link. Rendered only with canEdit. Selector not unique: 2 matches (`projectContributionsCrpList.ftl:328`, `:380`). |
| `projects/projectContributionToLP6.ftl` | Operate | `button[name="save"]` |  |
| `projects/projectDeliverable.ftl` | Operate | `button[name="save"]` |  |
| `projects/projectDescription.ftl` | Operate | `button[name="save"]` |  |
| `projects/projectExpectedStudies.ftl` | Operate | `button[name="save"]` |  |
| `projects/projectHighlight.ftl` | Operate | `button[name="save"]` |  |
| `projects/projectHighlightsList.ftl` | Operate | `.button-blue` | Add highlight link. Rendered only with canEdit. `projectHighlightsList.ftl:61`. |
| `projects/projectInnovation.ftl` | Operate | `button[name="save"]` |  |
| `projects/projectInnovationList.ftl` | Operate | `.dlv-toolbar__end .dlv-btn--primary` | Add innovation link in the toolbar. Rendered only with canEdit. `projectInnovationList.ftl:99`. |
| `projects/projectLeverages.ftl` | Operate | `button[name="save"]` |  |
| `projects/projectLocations.ftl` | Operate | `button[name="save"]` |  |
| `projects/projectOtherContributions.ftl` | Operate | `button[name="save"]` |  |
| `projects/projectOutcomes.ftl` | Operate | `button[name="save"]` |  |
| `projects/projectOverviewByMogs.ftl` | Operate | `button[name="save"]` |  |
| `projects/projectPartners.ftl` | Operate | `button[name="save"]` |  |
| `projects/projectPolicies.ftl` | Operate | `.button-blue` | Add policy link. Rendered only with canEdit. `projectPolicies.ftl:56`. |
| `projects/projectPolicy.ftl` | Operate | `button[name="save"]` |  |
| `projects/projectsList.ftl` | Operate | `.cl-btn--primary` | Add research project link. Rendered only with canEdit. `projectsList.ftl:73`. |
| `projects/projectStudies.ftl` | Operate | `.button-blue` | Add outcome case study link. Rendered only with canEdit. `projectStudies.ftl:79`. |
| `projects/projectStudy.ftl` | Operate | `button[name="save"]` |  |
| `projects/projectSubmission.ftl` | Read | — | Submission status page; no submit control rendered. |
| `projects/safeguard.ftl` | Operate | `button[name="save"]` |  |

### 4.5 Funding Sources

| Screen | Page mode | Primary CTA | Notes |
|---|---|---|---|
| `fundingSources/fundingSource.ftl` | Operate | `button[name="save"]` |  |
| `fundingSources/fundingSourcesList.ftl` | Operate | `.addButton` | Add Funding Source (opens the add popup). Rendered only with canEdit. `fundingSourcesList.ftl:69`. |

### 4.6 Quality Assurance

| Screen | Page mode | Primary CTA | Notes |
|---|---|---|---|
| `qualityAssessment/qualityAssessment.ftl` | Read | — | External QA iframe only. |

### 4.7 Annual Report

| Screen | Page mode | Primary CTA | Notes |
|---|---|---|---|
| `annualReport/annualReport_ccDimensions.ftl` | Operate | `button[name="save"]` |  |
| `annualReport/annualReport_control.ftl` | Operate | `button[name="save"]` |  |
| `annualReport/annualReport_crossPartnerships.ftl` | Operate | `button[name="save"]` |  |
| `annualReport/annualReport_crpProgress.ftl` | Operate | `button[name="save"]` |  |
| `annualReport/annualReport_efficiency.ftl` | Operate | `button[name="save"]` |  |
| `annualReport/annualReport_externalPartnerships.ftl` | Operate | `button[name="save"]` |  |
| `annualReport/annualReport_financial.ftl` | Operate | `button[name="save"]` |  |
| `annualReport/annualReport_flagshipProgress.ftl` | Operate | `button[name="save"]` |  |
| `annualReport/annualReport_fundingUse.ftl` | Operate | `button[name="save"]` |  |
| `annualReport/annualReport_governance.ftl` | Operate | `button[name="save"]` |  |
| `annualReport/annualReport_influence.ftl` | Operate | `button[name="save"]` |  |
| `annualReport/annualReport_melia.ftl` | Operate | `button[name="save"]` |  |
| `annualReport/annualReport_plannedVariance.ftl` | Operate | `button[name="save"]` |  |
| `annualReport/annualReport_risks.ftl` | Operate | `button[name="save"]` |  |
| `annualReport2018/AR2018_ccDimension.ftl` | Operate | `button[name="save"]` | (legacy, frozen) |
| `annualReport2018/AR2018_control.ftl` | Operate | `button[name="save"]` | (legacy, frozen) |
| `annualReport2018/AR2018_crpProgress.ftl` | Operate | `button[name="save"]` | (legacy, frozen) |
| `annualReport2018/AR2018_efficiency.ftl` | Operate | `button[name="save"]` | (legacy, frozen) |
| `annualReport2018/AR2018_financial.ftl` | Operate | `button[name="save"]` | (legacy, frozen) |
| `annualReport2018/AR2018_flagshipProgress.ftl` | Operate | `button[name="save"]` | (legacy, frozen) |
| `annualReport2018/AR2018_fundingUse.ftl` | Operate | `button[name="save"]` | (legacy, frozen) |
| `annualReport2018/AR2018_governance.ftl` | Operate | `button[name="save"]` | (legacy, frozen) |
| `annualReport2018/AR2018_influence.ftl` | Operate | `button[name="save"]` | (legacy, frozen) |
| `annualReport2018/AR2018_innovations.ftl` | Operate | `button[name="save"]` | (legacy, frozen) |
| `annualReport2018/AR2018_intellectualAssets.ftl` | Operate | `button[name="save"]` | (legacy, frozen) |
| `annualReport2018/AR2018_melia.ftl` | Operate | `button[name="save"]` | (legacy, frozen) |
| `annualReport2018/AR2018_narrative.ftl` | Operate | `button[name="save"]` | (legacy, frozen) |
| `annualReport2018/AR2018_oicr.ftl` | Operate | `button[name="save"]` | (legacy, frozen) |
| `annualReport2018/AR2018_outcomeMilestones.ftl` | Operate | `button[name="save"]` | (legacy, frozen) |
| `annualReport2018/AR2018_partnerships.ftl` | Operate | `button[name="save"]` | (legacy, frozen) |
| `annualReport2018/AR2018_policies.ftl` | Operate | `button[name="save"]` | (legacy, frozen) |
| `annualReport2018/AR2018_publications.ftl` | Operate | `button[name="save"]` | (legacy, frozen) |
| `annualReport2018/AR2018_risks.ftl` | Operate | `button[name="save"]` | (legacy, frozen) |

### 4.8 Synthesis & Summaries

| Screen | Page mode | Primary CTA | Notes |
|---|---|---|---|
| `summaries/boardSummaries.ftl` | Operate | `button[type="submit"]` | Generate (GET form, no save); AI variant `button.generateReport` (`boardSummaries.ftl:631`, `:633`). |
| `synthesis/coasSynthesis.ftl` | Read | — | Form with lessons textarea but no save control. |
| `synthesis/crpIndicators.ftl` | Operate | `button[name="save"]` |  |
| `synthesis/outcomeSynthesis.ftl` | Read | — | Form with lessons textarea but no save control. |
| `synthesis/outcomeSynthesisPandR.ftl` | Operate | `button[name="save"]` |  |
| `synthesis/synthesisByMog.ftl` | Operate | `button[name="save"]` |  |

### 4.9 Studies / Publications / TIP

| Screen | Page mode | Primary CTA | Notes |
|---|---|---|---|
| `publications/publication.ftl` | Operate | `button[name="save"]` |  |
| `publications/publicationsList.ftl` | Operate | `.addButton` | Add publication link. Rendered only with canEdit. `publicationsList.ftl:37`. |
| `studies/studiesList.ftl` | Operate | `.addButton` | Add study links (two). Rendered only with canEdit. Selector not unique: 2 matches, both Add links (`studiesList.ftl:34-35`). |
| `studies/study.ftl` | Operate | `button[name="save"]` |  |
| `tip/tipEmbedded.ftl` | Read | — | Embedded external page only. |

### 4.10 BI

| Screen | Page mode | Primary CTA | Notes |
|---|---|---|---|
| `bi/biDashboard.ftl` | Read | — | Read by decision: embedded BI dashboard. |

### 4.11 AI

| Screen | Page mode | Primary CTA | Notes |
|---|---|---|---|
| `ai/aiDashboard.ftl` | Operate | `button[name="save"]` | Save control comes from the included `buttons-projects.ftl` (`crp/views/projects/buttons-projects.ftl:46`). |

### 4.12 Admin

| Screen | Page mode | Primary CTA | Notes |
|---|---|---|---|
| `admin/activityManager.ftl` | Operate | `button[name="save"]` |  |
| `admin/allianceLeversManagement.ftl` | Operate | `button[name="save"]` |  |
| `admin/crpDeliverables.ftl` | Operate | `button[name="save"]` |  |
| `admin/crpPhases.ftl` | Operate | `button[name="save"]` |  |
| `admin/crpUsers.ftl` | Operate | `button[name="save"]` |  |
| `admin/feedbackManagement.ftl` | Operate | `button[name="save"]` |  |
| `admin/feedbackRolesPermissionsManagement.ftl` | Operate | `button[name="save"]` |  |
| `admin/homepageBannerManagement.ftl` | Operate | `button[name="save"]` |  |
| `admin/locations.ftl` | Operate | `button[name="save"]` |  |
| `admin/management.ftl` | Operate | `button[name="save"]` |  |
| `admin/marloInstitutions.ftl` | Operate | `[data-prq-action="accept"]` | Row-level accept, rendered only while requests are pending; the only partner-request review screen; body `global/views/partnerRequests/reviewBody.ftl`. Evidence: `global/macros/institutionRequestMacro.ftl:213`. |
| `admin/portfoliosManagement.ftl` | Operate | `button[name="save"]` |  |
| `admin/ppaPartners.ftl` | Operate | `button[name="save"]` |  |
| `admin/projectPhases.ftl` | Operate | `button[name="save"]` |  |
| `admin/regionalMapping.ftl` | Operate | `button[name="save"]` |  |
| `admin/siteIntegration.ftl` | Operate | `button[name="save"]` |  |
| `admin/targetUnits.ftl` | Operate | `button[name="save"]` |  |
| `admin/timelineManagement.ftl` | Operate | `button[name="save"]` |  |

### 4.13 Super Admin

| Screen | Page mode | Primary CTA | Notes |
|---|---|---|---|
| `superadmin/buttonGuideManagement.ftl` | Operate | `button[name="save"]` |  |
| `superadmin/globalUnitManagement.ftl` | Operate | `button[name="save"]` |  |
| `superadmin/marloBoard.ftl` | Operate | `button[name="save"]` |  |
| `superadmin/marloBulkReplication.ftl` | Operate | `button[name="save"]` |  |
| `superadmin/marloCrossCutting.ftl` | Operate | `button[name="save"]` |  |
| `superadmin/marloEmails.ftl` | Operate | `.sendEmails` | Resend emails button (`marloEmails.ftl:125`). |
| `superadmin/marloIDOs.ftl` | Operate | `button[name="save"]` |  |
| `superadmin/marloLocations.ftl` | Operate | `button[name="save"]` |  |
| `superadmin/marloMessages.ftl` | Operate | `button[name="save"]` |  |
| `superadmin/marloNotifications.ftl` | Operate | `#simpleNotification .btn-primary` | Send message; a second one at line 45 for System Reset (`marloNotifications.ftl:63`). |
| `superadmin/marloParameters.ftl` | Operate | `button[name="save"]` |  |
| `superadmin/marloSiteIntegration.ftl` | Operate | `button[name="save"]` |  |
| `superadmin/marloSLOs.ftl` | Operate | `button[name="save"]` |  |
| `superadmin/reportsManagement.ftl` | Operate | `button[name="save"]` |  |
| `superadmin/tipManagement.ftl` | Operate | `button[name="save"]` |  |

### 4.14 Shared pages

| Screen | Page mode | Primary CTA | Notes |
|---|---|---|---|
| `global/pages/glossary.ftl` | Read | — | Read by decision: glossary. |
| `global/pages/legalInformation.ftl` | Read | — | Read by decision: legal information. |
| `global/pages/partnersSave.ftl` | Operate | `button[name="save"]` |  |
| `login/login.ftl` | Operate | `[name="next"]` | Only `#login-step-email` is visible on first view (`global/pages/loginForm.ftl:275`). |

---

## 5. Navigation Model

### 5.1 Shell layout

The page shell is composed by global FTL fragments under `WEB-INF/global/pages/`:

- `header.ftl` — the brand header; it includes `superadmin-menu.ftl`, the top bar that carries the Global Unit switcher (`superadmin-menu.ftl:56-57`).
- `main-menu.ftl` — the main menu (Home, Impact Pathway, POWB, Projects, Funding Sources, QA, AR, BI, AI, Admin), collapsing to a hamburger below 992px, and the user menu. It also includes `breadcrumb.ftl` (`:218`), `timeline-phases.ftl` (`:225`, the phase selector) and `generalMessages.ftl` (`:232`).
- `breadcrumb.ftl` — context trail (e.g., `Admin > Portfolios > Cluster A`).
- `generalMessages.ftl` — global success/info/error banner. Per-area banners are `messages-<area>.ftl` next to the views (e.g., `messages-projects.ftl`, `messages-powb.ftl`).
- `footer.ftl` — the footer; it includes `footer-info.ftl` (`footer.ftl:11`), the footer link columns, and `guide-button.ftl` (`footer.ftl:33`), the floating help button.

**Side navs.** Every module side nav is a `<nav id="secondaryMenu">` rendered by a template next to the module's views. The id is shared; the look is set by a class on the `<nav>` or, for outcomes, by its `.opi-sidebar` wrapper (`outcomes.ftl:139`). Four side navs are redesigned, each in its own stylesheet:

| Side nav | Template | Class | Stylesheet |
|---|---|---|---|
| Projects (cluster) | `menu-projects.ftl:97` | `clusterMenu` | `global.css:9359-9770` ("Cluster menu", A2-2439; status card A2-2440) |
| CRP admin | `menu-admin.ftl:45` | `adminMenu` | `marlo-redesign.css:1684-1825` (section "7. CRP ADMIN SIDE NAV") |
| Superadmin | `menu-superadmin.ftl:54` | `adminMenu superadminMenu` | `marlo-redesign.css:1684-1825` (same section); own rules `:1723` (top margin) and `:1729` (gap between groups) |
| Outcomes (impact pathway) | `sidebar-opi.ftl:41` | `opi-menu` (rules scoped by `.opi-sidebar #secondaryMenu`; only the child classes `.opi-menu__*` are styled) | `outcomes.css:599-776` (A2-2437) |

**Unauthenticated shell.** The sign-in page and the 401 page do not use the module shell above. Both render a two-panel split layout, `<div class="login-split">` (`login.ftl:10`, `401.ftl:12`), with the brand and the sign-in form on the left (`loginForm.ftl`, included by both) and a photo panel on the right. Both set `avoidHeader`. The layout was redesigned under A2-2106 (restored in `feab510fcf`, 2026-08-05) and is styled by `global/css/customLogin.css` (§7.1, §8.6). The 401 page differs only by its headline key, `login.headline.unauthorized`.

The superadmin side nav (`menu-superadmin.ftl`, included by 15 templates) reuses the CRP admin card styling (the template comment at `:52-53` says so). It has several groups, each an eyebrow title over its own card: the SRF group (rendered only when it has visible items), Standards (`:74`), Tools (`:91`) and Section Managers (`:108`). Its own rules set a 20px top margin, because no phase bar sits above it (`marlo-redesign.css:1723`), and a gap between groups (`:1729`).

The admin and superadmin side navs read the shared `--marlo-*` tokens (section 7 of `marlo-redesign.css` holds no hex literal), so the palette-copy debt of §13 #10 does not apply to them. The projects side nav is the contrast: `.clusterMenu` colours are hex literals in `global.css` (§13 #10). The outcomes side nav reads the `--opi-*` copy already counted there.

The other side navs keep the legacy look, with no redesign class on the `<nav>`: POWB (`menu-powb.ftl:46`), POWB 2019 (`menu-powb2019.ftl:54`), Annual Report (`menu-annualReport.ftl:46`), Annual Report 2018 (`menu-AR2018.ftl:53`), Impact Pathway (`menu-impactPathway.ftl:39`) and the Center CapDev nav (`menu-capdev.ftl:25`). Two dead templates also carry `#secondaryMenu` but are included nowhere: `ADRESSED_IN_CRP_menu-impactPathway.ftl:26` and `menu-projects.ftl:29` in the Center monitoring `ADRESED_IN_CRP_project` folder.

### 5.2 Composition rules (from `frontend-composition-map.md`)

- **Includes (`[#include]`)** compose the page from layout fragments.
- **Imports (`[#import ... as alias]`)** bring in macro libraries.
- 5-01 **Macros** are the reusable UI primitives of the FTL layer: `forms.ftl`, `homeDashboard.ftl`, `deliverableMacros.ftl`, `innovationTemplates.ftl`, `studiesTemplates.ftl`, `ARMacros.ftl`, etc. The rule for form fields is by purpose: a `customForm` macro is mandatory for a field that carries the QA feedback hook (`img.qaComment` + `.feedback-flex-items`) or shows a server-side field error (`s.fielderror`); every control, macro or not, keeps `name` (its Struts path), `div[listname]` on a list component and `label[for="<name>"]`; a control that needs none of these may be a namespace component (§8.5). The full hook list is §8.4.
- 5-02 **Expandable blocks** follow the *hidden template + indexed fields* pattern documented in `EXPANDABLE_BLOCKS_AGENT_INSTRUCTIONS.md`.

### 5.3 Linking conventions

- 5-03 Internal navigation uses Struts action URLs (`/{namespace}/{crp}/{action}.do`).
- 5-04 AJAX/JSON is reserved for explicitly approved patterns (see `AGENTS.md`).
- 5-05 BI deep-links use Power BI JS API embedding.

---

## 6. Layout Patterns

### 6.1 Standard form page

```
+---------------------------------------------------------------+
| header.ftl                                                    |
+---------------------------------------------------------------+
| breadcrumb.ftl                                                |
+---------------------------------------------------------------+
| submenu-<area>.ftl  (left or top, area-dependent)             |
+---------------------------------------------------------------+
| messages-<area>.ftl                                           |
+---------------------------------------------------------------+
|                                                               |
|  Section title + active-phase chip + permission state         |
|                                                               |
|  [section content via macros + expandable blocks]             |
|                                                               |
|  buttons-<area>.ftl: [Cancel] [Save] [Save & Continue]        |
+---------------------------------------------------------------+
| footer.ftl                                                    |
+---------------------------------------------------------------+
```

### 6.2 List + detail

Used in QA queues, Funding Sources list, Projects list. Left column = filterable list (DataTables). Right column or detail page = read-only summary or edit form.

### 6.3 Expandable block list

Used for repeated entries (deliverables, innovations, partners, OICRs, comments). One hidden template block + a visible list. JS clones the template, reindexes fields (`items[i].id`, `items[i].name`), and posts a single form. Server reconciles posted IDs against persisted records (delete missing IDs, update existing, create new).

### 6.4 Wizard / step layout

Used for AR/POWB synthesis where the user navigates many sub-sections. The submenu plays the wizard role — each step is a dedicated `.ftl`, but state is shared via the underlying entity (e.g., `powbSynthesis`, `reportSynthesis`).

### 6.5 Dashboard / BI page

Embedded Power BI report inside a host FTL view (`bi/biDashboard.ftl`), parameterized via `BiParameters`.

---

## 7. Design Tokens

MARLO has a token layer: the `:root` block of `marlo-redesign.css`. Redesigned screens consume it; screens not yet redesigned still render from `global.css` and Bootstrap. Module specs MUST consume the tokens below and not introduce parallel palettes (§7.5).

### 7.1 Source files

- `marlo-web/src/main/webapp/global/css/marlo-redesign.css` — the redesign layer: the `--marlo-*` token block (`:root`, lines 13-112), the layout cap and the shared redesign components. Loaded after `global.css` (§7.4).
- `marlo-web/src/main/webapp/global/css/global.css` — base typography, layout, brand color usage for screens not yet redesigned.
- `global/css/custom.bootstrap.css` — Bootstrap overrides.
- `global/css/custom-forms-min.css` — form input visuals.
- `global/css/customDataTable.css`, `customDataTable-flat.css` — tables.
- `global/css/customChosen.css`, `customInputsFlat.css`, `customTrumbowyg.css`, `custom.pickadate.css` — third-party widget skins.
- `global/css/customLogin.css` — the login redesign stylesheet (A2-2106, §5.1, §8.6): 779 lines, one `@media` block. It is not a widget skin. `global.css` pulls it in with `@import` (`global.css:5`), so it reaches every page that loads `global.css`, not only the login page.
- `global/css/global-center.css` — centers (CGIAR center) layout overrides.
- `global/css/jquery-ui.custom.css`, `glossary.css`, `legalInformation.css`, `403.css` / `404.css` / `500.css` — auxiliary screens.

### 7.2 Token categories

**Redesign tokens.** The `:root` block of `marlo-redesign.css` (lines 13-112) declares 65 tokens in 15 categories. Names only: read a value in the stylesheet, never copy it into a doc or a screen stylesheet.

| Category | Tokens | `:root` lines |
|---|---|---|
| Typography | `--marlo-font-sans`, `--marlo-font-mono` | 14-16 |
| Brand | `--marlo-brand`, `--marlo-brand-dark`, `--marlo-brand-light`, `--marlo-brand-tint`, `--marlo-brand-tint-hover`, `--marlo-brand-tint-border` | 18-24 |
| Neutrals — text | `--marlo-ink`, `--marlo-text`, `--marlo-text-muted`, `--marlo-text-subtle`, `--marlo-text-disabled` | 26-31 |
| Neutrals — surfaces | `--marlo-surface`, `--marlo-surface-alt`, `--marlo-surface-sunken`, `--marlo-surface-rail`, `--marlo-surface-header` | 33-38 |
| Neutrals — borders | `--marlo-border-strong`, `--marlo-border`, `--marlo-border-soft`, `--marlo-border-faint`, `--marlo-border-table` | 40-45 |
| Top bar | `--marlo-topbar-bg`, `--marlo-topbar-fg`, `--marlo-topbar-fg-strong`, `--marlo-topbar-hover-bg`, `--marlo-topbar-pill-bg`, `--marlo-topbar-pill-bg-hover`, `--marlo-topbar-pill-border` | 47-54 |
| Status — success / open / completed | `--marlo-success`, `--marlo-success-bg`, `--marlo-success-border`, `--marlo-success-text` | 56-60 |
| Status — warning / not started / upcoming | `--marlo-warning`, `--marlo-warning-bg`, `--marlo-warning-border`, `--marlo-warning-text` | 62-66 |
| Status — info / in progress | `--marlo-info`, `--marlo-info-bg`, `--marlo-info-border`, `--marlo-info-text` | 68-72 |
| Status — danger / today / deadline | `--marlo-danger`, `--marlo-danger-bg`, `--marlo-danger-border`, `--marlo-danger-text` | 74-78 |
| Status — neutral / closed | `--marlo-neutral-bg`, `--marlo-neutral-border`, `--marlo-neutral-text` | 80-83 |
| Status — solid bars (a bar that carries a label under white text) | `--marlo-info-solid`, `--marlo-success-solid`, `--marlo-warning-ink`, `--marlo-danger-solid` | 85-92 |
| Today marker | `--marlo-today-line` | 94-96 |
| Radii | `--marlo-radius-xs`, `--marlo-radius-sm`, `--marlo-radius-md`, `--marlo-radius-lg`, `--marlo-radius-xl`, `--marlo-radius-pill` | 98-104 |
| Elevation | `--marlo-shadow-card`, `--marlo-shadow-frame`, `--marlo-shadow-popover`, `--marlo-shadow-brand`, `--marlo-shadow-fab` | 106-111 |

`--marlo-guide-lift` is a layout variable declared outside `:root` (it lifts the floating help button), not a token. Do not use it as one.

**Legacy rows.** These rows still govern screens not yet redesigned.

| ID | Category | Where it lives today | Constitutional rule |
|---|---|---|---|
| 7-01 | Spacing | Bootstrap grid (`col-md-*`) + utility classes | Use Bootstrap spacing utilities; avoid inline pixel values. |
| 7-02 | Form controls | `custom-forms-min.css` + `forms.ftl` macros | A `customForm` macro is mandatory for a field that carries the QA feedback hook or a server-side field error; every control, macro or not, keeps the hooks listed in §8.4; a control that needs none of them may be a namespace component. |
| 7-03 | Tables | `customDataTable*.css` + DataTables configuration | All structured tables use DataTables; raw `<table>` is for trivial layout only. |
| 7-04 | Status colors (success / warn / error / info) | Bootstrap alert / label classes on legacy screens; `--marlo-*` status tokens on redesigned ones | Bootstrap semantics on legacy screens, `--marlo-*` status tokens on redesigned ones; do not re-encode either. |
| 7-05 | Iconography | Font Awesome (`bower_components/components-font-awesome`) + flag-icons | Reuse existing icon sets. |

### 7.3 Token unification

The legacy stylesheets (`global.css`, Bootstrap overrides) do not read the `--marlo-*` tokens, and five screen namespaces re-declare the palette in their own variables. Unifying them is the palette-copy debt in §13 #10. Until a dedicated spec lands, do not refactor tokens incrementally.

### 7.4 Typography

- The redesign typeface is Figtree, loaded by `header.ftl:41` at weights 400, 500, 600 and 700; no other weight is loaded. The token is `--marlo-font-sans`; the monospace token is `--marlo-font-mono`.
- Load order on every page that includes `header.ftl`: the Figtree stylesheet (`header.ftl:41`), then `global.css` (`header.ftl:44`), then `marlo-redesign.css` (`header.ftl:51`). The redesign layer overrides `global.css` by coming after it.
- `global.css` keeps its role for screens not yet redesigned: it is the base for their typography and layout. It is no longer the source of the typeface on redesigned screens.
- Exception: the login screen (§5.1) is set in Poppins at weights 400, 500 and 700, not in Figtree. `customLogin.css:2` loads it with an `@import`, and its rules name `"Poppins"` (for example `customLogin.css:123`). Because `global.css:5` imports `customLogin.css`, the Poppins request is made on every page that loads `global.css`, not only the login page. This is a load-cost note, frozen like §13 #10; any change belongs to a separate code-bearing spec.
- 7-06 Headings on a redesigned screen take their size from the screen's namespace stylesheet; a new heading scale needs a constitutional update.

### 7.5 Rule for new screens

- 7-07 A new or redesigned screen MUST style itself with `var(--marlo-*)` tokens from §7.2.
- 7-08 A new or redesigned screen MUST scope its CSS under one namespace class.
- 7-09 A new or redesigned screen MUST reset, at class weight, the `global.css` element rules it collides with.
- 7-10 A new or redesigned screen MUST NOT declare its own palette variables.

---

## 8. Component Inventory

The component inventory has two parts: macros for form fields and cross-cutting UI (§8.1-§8.4, under `marlo-web/src/main/webapp/WEB-INF/global/macros/`), and redesign components for the rest (§8.5), each living in a screen namespace (§8.6).

### 8.1 Form macros (`forms.ftl`)

- `input` — single-line text input.
- `textArea` — multi-line text input (often with Trumbowyg rich-text).
- `select` — dropdown (Chosen / Bootstrap-Select backed).
- `checkbox` — boolean control.
- `radioButtonGroup` — grouped radio buttons.
- `datepicker` — pickadate-backed.
- (Specialized macros for indicators, milestones, geolocations are layered on top of these.)

### 8.2 Cross-cutting macros

- `homeDashboard.ftl` — dashboard widgets (deliverables list, OICR list, etc.).
- `deliverableListTemplate.ftl`, `deliverableMacros.ftl` — deliverable rendering primitives.
- `innovationTemplates.ftl` — innovation block rendering.
- `studiesTemplates.ftl` — expected-study rendering.
- `ARMacros.ftl` — Annual Report rendering primitives.
- `usersPopup.ftl`, `allInstitutionsPopup.ftl`, `fundingSourcesPopup.ftl`, `rejectInstitutionPopup.ftl`, `institutionRequestMacro.ftl` — modal pickers.
- `discardChangesPopup.ftl`, `draftMessage.ftl` — guardrails for unsaved-state UX.
- `historyDiff.ftl`, `logHistory.ftl` — audit visualization.

### 8.3 Patterns

- **Auto-save** (`global/js/autoSave.js`) — long forms periodically autosave to draft state.
- **Field validation** (`global/js/fieldsValidation.js`) — client-side validation surfaces errors before submit.
- **Sortable lists** (`global/js/sortableList.js`) — for ordered collections.
- **Expandable blocks** — see §6.3 and `EXPANDABLE_BLOCKS_AGENT_INSTRUCTIONS.md`.
- **Cytoscape graphs** — `bower_components/cytoscape*` for impact-pathway visualization.
- **Pusher** (`global/js/pusher-app.js`) — real-time notifications channel.
- **Intro.js** — guided tours.

### 8.4 Constitutional rule

**Form fields: the rule is by purpose.**

- 8-01 A `customForm` macro (`forms.ftl`) is **mandatory** for a field that carries the QA feedback hook or shows a server-side field error. Both come from the macro: it emits `img.qaComment[name]` and `.feedback-flex-items` (`forms.ftl:10,57,62,112,185,347`) and `s.fielderror cssClass="fieldError"` (`forms.ftl:18,95,139,198`).
- 8-02 **Every** control, macro or not, keeps the hooks the page scripts find it by:

| Hook | Where it must be | Read by |
|---|---|---|
| `name` | the control's Struts model path | `fieldsValidation.js:91,96,99` (finds `input`, `textarea`, `select` by `name`); `autoSave.js:13,40` (serializes the first form of the page) |
| `div[listname]` | a list component | `fieldsValidation.js:42` |
| `label[for="<name>"]` | the field's label; `for` equals the Struts `name`, not an element id (`forms.ftl` emits `for="${name}"`) | `fieldsValidation.js:158,213,215` (`:215` is the `<name>[]` variant) |
| `img.qaComment` + `.feedback-flex-items` | fields the QA feedback flow comments on | `feedbackAutoImplementation.js` (the only script that reads `qaComment`) |
| `s.fielderror` → `.fieldError` | fields that show a server-side error; the macro renders `s.fielderror cssClass="fieldError"`, so the hook is the `.fieldError` element | `fieldsValidation.js:250` (`verifyMissingFields` opens collapsed blocks that contain `.fieldError`); `globalUnitManagement.js:479` (`highlightServerValidationErrors`) reads the server-rendered error text |

- A control that needs none of these (search, filters, toggles) may be a namespace component from §8.5.
- `autoSave.js` and `fieldsValidation.js` are hook readers, not macro readers: they read `name`, `div[listname]`, `label[for]`, `.fieldError`, `[name="save"] .draft` and `#lastUpdateMessage` (`autoSave.js:7,8`) from the page, whoever emitted it.

- 8-03 **Components.** A new **macro** MUST be added under `WEB-INF/global/macros/` with its own file and an entry under §8.1–§8.2 of this document in the next constitution update. A new redesign component lives in its screen's namespace stylesheet and gets a §8.5 row; a new namespace gets a §8.6 row.

### 8.5 Redesign components

Reference implementations on `staging`: the component to copy, not a library to import. `prq` comes first because it consumes the shared tokens (§7.2); `ptn` covers what `prq` lacks (sticky save bar, toast, tag); `dlf` covers fields kept on `customForm` markup. Selectors are cited from the stylesheet they live in.

| Component | Anatomy | Stylesheet | Reference selectors |
|---|---|---|---|
| Button variants | one base button, a variant modifier per purpose: primary, ghost, danger, danger outline | `marloInstitutions.css` | `.prq-btn`, `.prq-btn--primary`, `.prq-btn--ghost`, `.prq-btn--danger`, `.prq-btn--danger-outline` |
| Field | label, input, help text, error text | `marloInstitutions.css` | `.prq-field`, `.prq-label`, `.prq-input`, `.prq-help`, `.prq-error` |
| Field on `customForm` markup | the field wrapper around the macro's own label, control and `fielderror` | `deliverableForm.css` | `.dlf .dlf-field`, `.dlf .dlf-field .form-group` |
| Chip | small pill that states a value or status | `marloInstitutions.css` | `.prq-chip`, `.prq-chips` |
| Tag | inline role label with a colour per role | `projectPartners.css` | `.ptn-tag`, `.ptn-tag--managing`, `.ptn-tag--partner` |
| Note | inline message block | `marloInstitutions.css` | `.prq-note` |
| Card | head, body and foot container | `marloInstitutions.css` | `.prq-card`, `.prq-card__head`, `.prq-card__foot` |
| Sticky save bar | save state, info and actions pinned to the page | `projectPartners.css` | `.ptn-saveBar`, `.ptn-saveBar__state`, `.ptn-saveBar__actions` |
| Toast | transient message with an undo action | `projectPartners.css` | `.ptn-toast`, `.ptn-toast__undo` |
| Radio card | a group of radio options laid out as selectable cards, one choice per group | `deliverableForm.css`, `innovationForm.css` | `.dlf .dlf-scopeRadios` (`deliverableForm.css:976`, A2-2706), `.dlf .inf-radioCards` (`innovationForm.css:285`) |
| Dialog | modal panel with a title and a close control | `marloInstitutions.css` | `.prq-dialog`, `.prq-dialog__panel`, `.prq-dialog__title`, `.prq-dialog__x` |

### 8.6 Screen namespaces

Each redesigned screen scopes its CSS under one namespace class (§7.5). "Palette" says whether the stylesheet reads the shared tokens or re-declares its own copy (frozen, §13 #10); "Breakpoint" lists the screen's own `@media` widths in that stylesheet, in px, apart from the shared layer's (§9.3).

| Namespace | Screen | Stylesheet | Root selector | Palette | Breakpoint |
|---|---|---|---|---|---|
| `prq` | Institutions review (admin) | `marloInstitutions.css` | `.prq` | shared tokens | 600 |
| `prq` | Partner request page | `partnersSave.css` | `.prq` | shared tokens | 520 |
| `ptn` | Project partners | `projectPartners.css` | `.ptn` | local copy (`--ptn-*`, `--ptn-danger`) | 767, 991 |
| `dlf` | Deliverable form | `deliverableForm.css` | `.dlf` | local copy (`--dlf-*`, `--dlf-danger`) | 600, 767, 991 |
| `dlv` | Deliverables list | `deliverableList.css` | `.dlv` | local copy (`--dlv-*`, `--dlv-danger`) | 767 |
| `dlf` + `inf` | Innovation form | `innovationForm.css` | `.dlf.inf` | local copy (`--dlf-*` from `deliverableForm.css`; `--inf-rl` readiness scale, no shared token) | 600, 767, 991 |
| `inv` on `dlv` | Innovations list | `innovationList.css` | `.inv` | local copy (`--dlv-*` from `deliverableList.css`; no variables of its own; readiness scale hardcoded, §13 #10) | none |
| `cpi` | Cluster contribution to performance indicators | `projectContributionCrpRedesign.css` | `.cpi-page` | local copy (`--cpi-*`; `--cpi-soft` has no shared token) | 767 |
| `opi` | Outcomes (impact pathway) | `outcomes.css` | `.opi-page` | local copy (`--opi-*`, `--opi-danger`) | 480, 575, 767, 991, 1199 |
| (home) | Home dashboard: browse panel, banner (`.homepageBanner`, `dashboard.ftl:50`) and schedule card (`.scheduleCard`) | `dashboard.css` | `.dashboardBrowse`, `.homepageBanner`, `.scheduleCard` | shared tokens + hex literals (§13 #10); `--sched-label` and `--sched-axis` (`dashboard.css:249-250`) are layout variables, not palette | 440, 768, 860, 900, 1100, 1250 |
| (cycles) | Planning / Reporting cycles (admin) | `crpPhases.css` | `.phaseCycles` | shared tokens + hex literals (§13 #10) | 991 |
| (clusters) | Projects / clusters list | `projectsList.css` | `.clustersPage` | shared tokens + hex literals (§13 #10) | 600, 1100 |
| (login) | Sign-in and 401 pages (§5.1; A2-2106) | `customLogin.css` | `.login-split` | hex literals (§13 #10) | 767 |

---

## 9. Responsive Behavior

MARLO targets desktop-first, with graceful degradation to tablet. Phone-sized screens are *not* a primary use case for data entry (this is an explicit product decision, given the density of MARLO forms).

### 9.1 Breakpoints

Bootstrap default breakpoints (`xs`, `sm`, `md`, `lg`) govern layout on legacy screens, which are most production pages. Redesigned screens and the shared layer use the pixel thresholds of §9.3 and §8.6. Most production pages target `md` and `lg`.

### 9.2 Rules

- 9-01 Page chrome (header, menu, footer) collapses to a hamburger menu below `md`.
- 9-02 Long forms keep desktop column structure; below `md`, columns stack and DataTables become horizontally scrollable.
- 9-03 BI dashboards are NOT designed for `xs`; users on small screens are routed to the public Power BI URL.

### 9.3 Breakpoints of the shared layer

`marlo-redesign.css` declares these widths; per-screen breakpoints live in §8.6.

| Width | Effect | Cite |
|---|---|---|
| `767px` | mobile layout of the shared components (max-width) | `marlo-redesign.css:433,1473,1522` |
| `992px` | the main menu switches to a flex row; below it the hamburger takes over (min-width) | `marlo-redesign.css:594,752` |
| `1335px` | legacy margin nudge on the main menu row removed (max-width) | `marlo-redesign.css:603` |
| `1500px` | page cap: the `.container` max-width | `marlo-redesign.css:124` |

### 9.4 Viewports

First-visit and visual captures use four viewports, given as `WxH` in pixels:

- `1280x800` — desktop.
- `390x844` — mobile.
- `1366x768` — short-height desktop.
- `375x667` — short-height mobile.

They straddle the thresholds of §9.3: `1280x800` is below 1335px and `1366x768` above it, both between 992px and the 1500px cap; the mobile pair is below 767px. A viewport without a height is malformed, not declared.

Capture note: wait about 500 ms after load before capturing. `global.js` pins `.buttons-content` on a timer (`global.js:185-187`); an earlier capture reads a false "below fold" on a long legacy form.

---

## 10. Accessibility Expectations

WCAG 2.1 AA is the constitutional floor.

### 10.1 Mandatory rules

- 10-01 Every `input`, `textArea`, `select`, `checkbox`, and `radioButtonGroup` macro renders an associated `<label>`.
- 10-02 Color is never the sole indicator of state — use icon + text + color together (e.g., success = green check + "Validated").
- 10-03 All interactive elements are keyboard-operable; tab order follows visual order.
- 10-04 Modals trap focus and restore it on close.
- 10-05 Form-level errors are announced via an alert region (`role="alert"`) tied to the page-level message banner.
- 10-06 Field-level errors are tied to their input via `aria-describedby`.
- 10-07 Tables convey row/column relationships via `<th scope>`.
- 10-08 Non-decorative images (e.g., country flag icons in indicator lists) carry `alt` text.

### 10.2 Audit cadence

Accessibility regressions are caught during QA testing (see PRD §7). A formal automated audit (axe-core or Pa11y) is an open gap.

---

## 11. Dark Mode Behavior

MARLO does NOT ship a dark theme today. The constitutional position is: **light theme only**.

This is a deliberate constraint — adding dark mode is a non-trivial undertaking given the legacy CSS, third-party widget skins (Trumbowyg, Chosen, Pickadate, DataTables), and the tightly coupled stylesheets.

- 11-01 Module specs MUST NOT introduce dark-only colors.

A future `enhancement` spec under `docs/specs/enhancement/dark-mode/` would be required to change this.

---

## 12. Design Decisions

| Decision | Rationale | Where it shows up |
|---|---|---|
| FTL + jQuery + Bootstrap as the UI stack | Long-running platform with deep institutional muscle memory; reliability beats novelty. | All `*.ftl` views, `global/js/*.js`. |
| Forms-first information architecture | MARLO is data-collection software for research teams, not a content site. | Every operational view. |
| Phase chip in the header | Phase awareness is the most common source of "I lost my data" regressions. | `main-menu.ftl:225` includes `timeline-phases.ftl`, the phase selector (§5.1) + per-action context. |
| Expandable blocks for repeated entries | Consistent CRUD pattern for partners, deliverables, comments, etc. | Admin + project sections; see `EXPANDABLE_BLOCKS_AGENT_INSTRUCTIONS.md`. |
| `forms.ftl` macros for form fields, by purpose | A field with the QA feedback hook or a server-side field error takes the `customForm` macro; any control keeps the page-script hooks; a control that needs none of them may be a namespace component. Avoids drift without forcing a macro where none is needed (DD-6). | §8.4; form views. |
| Embedded Power BI over reinventing dashboards | Leverages existing BI pipeline; respects the Bronze/Silver/Gold separation. | `bi/biDashboard.ftl`, public embed tool. |
| Per-program text via `custom/*.properties` | Programs can rename / re-tone strings without forking. | i18n bundles. |
| Per-program behavior via specificities | Feature flags scoped by Global Unit. | `parameters` + `custom_parameters` tables (see `AGENTS.md`). |
| Discard-changes popup before navigating away | Long forms cannot afford accidental loss. | `discardChangesPopup.ftl`. |
| Auto-save drafts | Reduces blast radius of session timeouts. | `global/js/autoSave.js`. |
| Global chrome and home redesign (A2-2398) | One token layer and one shell for every module. | `marlo-redesign.css` (§7), §5.1, home blocks in `dashboard.css` (§8.6). |
| Overall performance indicators redesign (A2-2437) | Outcomes screens get their own namespace. | `outcomes.css`, `.opi-page`, `.opi-sidebar` (§5.1, §8.6). |
| Contribution to performance indicators and cluster menu redesign (A2-2439) | The cluster contribution page and the projects side nav share one look. | `projectContributionCrpRedesign.css`, `.cpi-page`; `.clusterMenu` in `global.css` (§5.1, §8.6). |
| Partners redesign (A2-2440) | The partners section follows the namespace pattern. | `projectPartners.css`, `.ptn` (§8.6). |
| Floating help button lifted clear of Save (A2-2595) | The guide button once covered Save. | `marlo-redesign.css:1508-1517` (§5.1). |
| Deliverables redesign (A2-2607) | Deliverable form and list get their own namespaces. | `deliverableForm.css`, `deliverableList.css` (§8.6). |
| Innovations redesign (A2-2613) | The innovation screens reuse the `dlf` and `dlv` copies instead of a new palette. | `innovationForm.css`, `innovationList.css` (§8.6, §13 #10). |
| Login and 401 redesign (A2-2106) | Unauthenticated pages use a two-panel split, outside the module shell. | `customLogin.css`, `.login-split` (§5.1, §8.6). |
| Radio cards for exclusive choices (A2-2706) | One geographic scope per deliverable, shown as selectable cards. | `deliverableForm.css`, `innovationForm.css` (§8.5). |
| Redesign rules are MUST, all four (owner decision, EPIC-DLB, `epic/design-language-baseline`) | A new or redesigned screen follows tokens, one namespace, class-weight resets and no own palette. | §7.5. |
| Form-field rule by purpose (owner decision, EPIC-DLB) | The macro is mandatory only where it carries a hook or an error. | §8.4 (DD-6). |
| Phone stance kept (owner decision, EPIC-DLB) | The baseline records the existing phone behavior and adds no new promise. | §9. |
| Home dashboard is a read page (owner decision, EPIC-DLB) | Its only control is navigation (`#scheduleJump`); DD-2 rule 4 applies. | §4.1, §4. |
| Palette copies frozen as debt (owner decision, EPIC-DLB) | Every palette copy listed in §13 #10 stays frozen (no new copies, no new variables) until a code-bearing spec migrates it to `--marlo-*`. | §13 #10 (DD-10). |

### 12.1 Design Waivers

A waiver records a rule a screen is allowed to break, with who approved it and when. No first-visit audit has run, so the table starts empty.

| Rule | Scope | Reason | Approver | Date |
|---|---|---|---|---|

### 12.2 Retired clause IDs

A clause ID removed from this document is listed here with the date and the reason, and is never assigned again. The register starts empty.

| Clause ID | Retired on | Reason |
|---|---|---|

---

## 13. Open Gaps / Open Questions

1. **Design tokens — closed.** The token layer exists: `marlo-redesign.css` `:root`, listed in §7.2. What remains is the palette-copy debt in #10.
2. **Component library has no Storybook / catalog.** Discoverability of macros depends on grep + file reading. A static catalog would help onboarding.
3. **Per-program visual identity scope** — beyond strings, what visual customization is allowed per Global Unit (logo, palette)? Constitutional answer is "logo + minor accent only," but scope needs explicit ratification.
4. **Accessibility automation.** No CI-integrated a11y testing today. Adding axe-core or Pa11y to QA is a candidate enhancement.
5. **Dark mode.** The token layer exists (§7.2), but dark mode is still out of scope (ADR-11, light theme only); revisit only by an explicit decision.
6. **Mobile-class data entry.** Out of scope today; revisit if/when MARLO grows a partner program with field-staff data entry needs.
7. **Frontend modernization (FTL → React islands, etc.).** Not committed; tracked as PRD open question §9.2.
8. **Real-time collaborative editing on the same form.** Not in scope; current architecture assumes one editor per cluster section at a time.
9. **Print / export styling consistency.** Pentaho + iText handle exports today; visual parity with the on-screen UI is approximate. A formal export style guide would close the gap.
10. **Palette copies in five screen namespaces.** Five stylesheets re-declare the palette in their own variables. The copies are frozen: no new copies, no new variables in them. Their migration to `--marlo-*` is a separate code-bearing spec. Four carry one divergence each, quoted on one line per namespace:
    - `ptn`: `--ptn-danger #B03028` (`projectPartners.css:31`) against `--marlo-danger-text #b03a18` (`marlo-redesign.css:78`).
    - `dlf`: `--dlf-danger #B03028` (`deliverableForm.css:42`) against `--marlo-danger-text #b03a18` (`marlo-redesign.css:78`).
    - `dlv`: `--dlv-danger #B03028` (`deliverableList.css:32`) against `--marlo-danger-text #b03a18` (`marlo-redesign.css:78`).
    - `opi`: `--opi-danger #B03028` (`outcomes.css:409`) against `--marlo-danger-text #b03a18` (`marlo-redesign.css:78`).
    - `cpi`: a copy with no divergence yet; its one value without a shared token is `--cpi-soft #F7F9FB` (`projectContributionCrpRedesign.css:31`), the other six `--cpi-*` variables (`projectContributionCrpRedesign.css:25-31`) equal shared tokens.

    The innovation screens (A2-2613, §8.6) reuse the frozen `dlf` and `dlv` copies above and carry three further items, frozen on the same terms: the readiness scale `--inf-rl` (ten hex values, `innovationForm.css:1255-1264`, no shared token), repeated as literal values in the list's `.inv-rl` classes (`innovationList.css:45,50-58`), and the hardcoded `#B03028` in five SVG data URIs (`innovationForm.css:1064,1389,1496,1550,1636`, written `%23B03028`), a palette copy outside any variable.

    The projects side nav (`.clusterMenu`, §5.1) is a palette copy outside the five namespaces: its colours are hex literals in `global.css:9359-9770` (for example `#0277A2`, `#2E6B2F`, `#1F2A37`, `#6B7280`), with no variables and no shared token. It is frozen on the same terms: no new literals, no new variables in it, and its migration to `--marlo-*` belongs to the same separate code-bearing spec.

    Four more stylesheets are palette copies outside the five namespaces. They read the shared tokens for most values and carry hex literals for the rest, with no variable and no shared token behind them. They are frozen on the same terms. Counts are lines holding a hex value, `#fff` and `#ffffff` left out as neutral white:

    - The login stylesheet (`.login-split`, §5.1) is the largest: 40 such lines in `customLogin.css`, for example `#d9d9d9` (`:102`), `#f5f5f5` (`:116`) and `#7f7f7f` (`:125`). It declares no variables.
    - `projectsList.css` (`.clustersPage`) has 16 such lines (for example `:155`, `:162`, `:318`, `:748`). Two of them, `#b03028` at `:155` and `:749`, are the same value as the `ptn`, `dlf`, `dlv` and `opi` divergence above, against `--marlo-danger-text`.
    - `crpPhases.css` (`.phaseCycles`) has four: `:442`, `:446`, `:450` and `:792`. The first three match the values of `--marlo-brand`, `--marlo-warning-text` and `--marlo-success-text` but are written as literals; `:792` has no shared token.
    - `dashboard.css` (home) has ten such lines: four in rules before the redesigned blocks (`:41`, `:54`, `:67`, `:76`) and six inside them (`:182`, `:184`, `:220`, `:1232`, `:1236`, `:1402`), among them the banner edge colours at `:182-184`.

    The redesign layer itself has three literal values outside its `:root` block: `#dce2e9` (`marlo-redesign.css:880` and `:1157`) and `#b6c0cc` (`marlo-redesign.css:1121`), all borders with no matching token. Its `color: #fff` declarations are neutral white and are not counted. The three lines are not in section 7 of `marlo-redesign.css` (the admin side nav, §5.1), so §5.1's statement that this section holds no hex literal still holds.
