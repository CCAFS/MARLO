[#ftl]
[#assign title = "MARLO Admin" /]
[#assign currentSectionString = "${actionName?replace('/','-')}-phase-${(actualPhase.id)!}" /]
[#assign pageLibs = [ "flag-icon-css", "datatables.net", "datatables.net-bs"] /]
[#assign customJS = [ 
  "${baseUrlCdn}/global/js/superadmin/marloInstitutions.js?20261127" 
  ] 
/]
[#assign customCSS = [ 
  "${baseUrlCdn}/global/css/superadmin/superadmin.css",
  "${baseUrlCdn}/global/css/superadmin/marloInstitutions.css?20261127"
  ] 
/]
[#assign currentSection = "superadmin" /]
[#assign currentStage = "institutions" /]

[#assign breadCrumb = [
  {"label":"superadmin", "nameSpace":"", "action":"marloBoard"},
  {"label":"institutions", "nameSpace":"", "action":""}
]/]

[#include "/WEB-INF/global/pages/header.ftl" /]
<hr />

<div class="container">
  [#include "/WEB-INF/global/pages/breadcrumb.ftl" /]
</div>
[#-- The generic "saved" notification of generalMessages.ftl is not used here: the outcome of a decision is shown as a note below. --]
[#import "/WEB-INF/global/macros/utils.ftl" as utilities/]

<section class="marlo-content">
  <div class="container"> 
    <div class="row">
      <div class="col-md-3">
        [#include "/WEB-INF/global/views/superadmin/menu-superadmin.ftl" /]
      </div>
      <div class="col-md-9">
        [#assign prqReviewBase = "superadmin" /]
        [#assign prqUnitFilter = true /]
        [#include "/WEB-INF/global/views/partnerRequests/reviewBody.ftl" /]
      </div>
    </div>
  </div>
</section>

[#include "/WEB-INF/global/pages/footer.ftl" /]
