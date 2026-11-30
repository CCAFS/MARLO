[#ftl]
[#assign title = "MARLO Institutions" /]
[#assign currentSectionString = "${actionName?replace('/','-')}-phase-${(actualPhase.id)!}" /]
[#assign pageLibs = [ "flag-icon-css", "datatables.net", "datatables.net-bs"] /]
[#assign customJS = [ 
  "${baseUrlCdn}/global/js/superadmin/marloInstitutions.js?20261130"
  ] 
/]
[#assign customCSS = [ 
  "${baseUrlCdn}/global/css/superadmin/superadmin.css",
  "${baseUrlCdn}/global/css/superadmin/marloInstitutions.css?20261130"
  ]
 /]
[#assign currentSection = "admin" /]
[#assign currentStage = "institutions" /]

[#assign breadCrumb = [
  {"label":"admin", "nameSpace":"", "action":"adminManagement"},
  {"label":"institutions", "nameSpace":"", "action":""}
]/]

[#include "/WEB-INF/global/pages/header.ftl" /]
[#-- The review body shows its outcomes in its own escaped inline notes: keep them out of the global message layer
     (main-menu.ftl includes generalMessages.ftl), which would toast a misleading notice and print errors unescaped. --]
[#assign prqOwnMessages = true /]
[#include "/WEB-INF/global/pages/main-menu.ftl" /]

[#-- Admin shell of the shared review screen (CHG-PARTUNIT-001 UI-002, RM-001). The body is the one the superadmin sees;
     decisions post to this unit's admin routes. --]
<section class="marlo-content">
  <div class="container"> 
    <div class="row">
      <div class="col-md-3">
        [#include "/WEB-INF/crp/views/admin/menu-admin.ftl" /]
      </div>
      <div class="col-md-9">
        [#-- The input result (a type-conversion error) renders this view without execute()'s refusal: a user who does
             not administer the unit gets the notice, never the list or an accept form (SEC-003) --]
        [#if action.isPartnerRequestReviewer()]
          [#assign prqReviewBase = "admin/${crpSession}" /]
          [#include "/WEB-INF/global/views/partnerRequests/reviewBody.ftl" /]
        [#else]
          <div class="prq">
            <p class="prq-note prq-note--warning" role="alert"><span class="prq-note__text">[@s.text name="marloRequestInstitution.ui.outcome.notAuthorized" /]</span></p>
          </div>
        [/#if]
      </div>
    </div>
  </div>
</section>

[#include "/WEB-INF/global/pages/footer.ftl" /]
