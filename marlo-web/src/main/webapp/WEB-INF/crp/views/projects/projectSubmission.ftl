[#ftl]
[#assign title = action.getText("breadCrumb.menu.projectSubmission") /]
[#assign currentSectionString = "project-${actionName?replace('/','-')}-${projectID}-phase-${(actualPhase.id)!}" /]
[#assign customJS = [] /]
[#assign currentSection = "projects" /]
[#assign currentStage = "Submission" /]

[#assign breadCrumb = [
  {"label":"projectsList", "nameSpace":"/projects", "action":"${(crpSession)!}/projectsList"},
  {"text":"C${project.id}", "nameSpace":"/projects", "action":"${crpSession}/description", "param": "projectID=${project.id?c}&edit=true&phaseID=${(actualPhase.id)!}"},
  {"label":"projectSubmission", "nameSpace":"/projects", "action":""}
] /]

[#include "/WEB-INF/global/pages/header.ftl" /]
[#include "/WEB-INF/global/pages/main-menu.ftl" /]

[#if (!availabePhase)!false]
  [#include "/WEB-INF/crp/views/projects/availability-projects.ftl" /]
[#else]
<section class="container">
    <div class="row">
      [#-- Project Menu --]
      <div class="col-md-3">
        [#include "/WEB-INF/crp/views/projects/menu-projects.ftl" /]
      </div>
      [#-- Project Section Content --]
      <div class="col-md-9">
        <h1 class="successfullyTitle">[@s.text name="projectSubmission.heading" /]</h1>
        <div class="borderBox">
        [#-- Branch on the stored submission, not on "completed": a SuperAdmin may submit an incomplete cluster
             (A2-482), and the submission is then done although some sections are still open. --]
        [#assign submission = (action.getSubmission())!"" /]
        [#if submission?has_content]
          <h2 class="successTitle">[@s.text name="projectSubmission.success" /]</h2>
          [#if !((completed)!false)]
            <p>[@s.text name="projectSubmission.incompleteSections" /]</p>
          [/#if]
          <div class="fullPartBlock">
            <h6>[@s.text name="projectSubmission.projectTitle" /]</h6>
            <p>${(project.projectInfo.title)!action.getText("projectSubmission.titleNotDefined")}</p>
          </div> 
         
          <div class="fullPartBlock">
              <h6>[@s.text name="projectSubmission.submissionDate" /]</h6>
              <p>[@s.text name="projectSubmission.submittedOn"][@s.param]${(submission.cycle)!}[/@s.param][@s.param]${(submission.year?c)!}[/@s.param][@s.param]${(submission.dateTime?date)!}[/@s.param][@s.param]${(submission.user.composedCompleteName)!}[/@s.param][/@s.text]</p>
          </div> 
          [#--
          <div class="fullPartBlock">
              <h6>Download Full Cluster Report</h6>
              <a href="[@s.url namespace="/projects" action='${(crpSession)!}/reportingSummary'][@s.param name='cycle']${action.getCurrentCycle()}[/@s.param][@s.param name='projectID']${project.id?c}[/@s.param][@s.param name='year']${action.getCurrentCycleYear()}[/@s.param][/@s.url]" class="button-pdf-format" target="__BLANK">PDF Format</a> 
          </div> 
          --]
        [#else]
          <p>[@s.text name="projectSubmission.notSubmitted" /]</p>
        [/#if]
        </div>
      </div>
    </div>  
</section>
[/#if]

[#include "/WEB-INF/global/pages/footer.ftl"]