[#ftl]
[#assign title = "MARLO Admin" /]
[#assign currentSectionString = "${actionName?replace('/','-')}-phase-${(actualPhase.id)!}" /]
[#assign pageLibs = [] /]
[#assign customJS = [ "${baseUrlCdn}/global/js/superadmin/specificitySections.js?20261216" ] /]
[#assign customCSS = [ "${baseUrlCdn}/global/css/superadmin/superadmin.css?20261216-2" ] /]
[#assign currentSection = "superadmin" /]
[#assign currentStage = "specificitySections" /]

[#assign breadCrumb = [
  {"label":"superadmin", "nameSpace":"", "action":"marloBoard"},
  {"label":"specificitySections", "nameSpace":"", "action":""}
]/]

[#include "/WEB-INF/global/pages/header.ftl" /]
<hr />

<div class="container">
  [#include "/WEB-INF/global/pages/breadcrumb.ftl" /]
</div>
[#include "/WEB-INF/global/pages/generalMessages.ftl" /]

[#-- Section names and descriptions are free text typed by an administrator. Struts 6.8 enables the HTML output format
     with auto-escaping for every view, so each ${...} below is escaped in text and in attribute values. An explicit
     escape built-in is a parse error under that policy and the no-escape built-in must never be used here (SEC-002). --]
<section class="marlo-content">
  <div class="container">
    <div class="row">
      <div class="col-md-3">
        [#include "/WEB-INF/global/views/superadmin/menu-superadmin.ftl" /]
      </div>
      <div class="col-md-9">
        [@s.form action=actionName method="post" cssClass="specificitySectionsForm" ]
        <div class="borderBox specificitySections">
          [#-- Card head: the screen title and its help text. Card body: the column head, the rows and the add control --]
          <div class="spsec-card__head">
            <h4 class="sectionTitle spsec-card__title">[@s.text name="specificitySections.title" /]</h4>
            <p class="spsec-intro">[@s.text name="specificitySections.intro" /]</p>
          </div>

          <div class="spsec-card__body">
            <div class="spsec-head" aria-hidden="true">
              <span class="spsec-h-order">[@s.text name="specificitySections.col.order" /]</span>
              <span class="spsec-h-code">[@s.text name="specificitySections.col.code" /]</span>
              <span class="spsec-h-name">[@s.text name="specificitySections.col.name" /]</span>
              <span class="spsec-h-desc">[@s.text name="specificitySections.col.description" /]</span>
              <span class="spsec-h-active">[@s.text name="specificitySections.col.active" /]</span>
            </div>

            [#-- Every stored section is posted on every save, in the shown order (the order becomes sort_order) --]
            <ul class="spsec-list" aria-label="[@s.text name="specificitySections.list.label" /]">
              [#list (sections)![] as section]
                [@sectionRow section=section index=section_index /]
              [/#list]
            </ul>
            <p class="spsec-empty text-center"[#if (sections)?has_content] hidden[/#if]>[@s.text name="specificitySections.empty" /]</p>

            <div class="spsec-footer">
              <button type="button" class="spsec-btn spsec-btn--primary spsec-add"><span class="glyphicon glyphicon-plus" aria-hidden="true"></span> [@s.text name="specificitySections.button.add" /]</button>
            </div>
            [#-- The {0} and {1} placeholders are passed as parameter values on purpose: the script replaces them. --]
            <div class="spsec-live sr-only" role="status" aria-live="polite"
              data-tpl-moved="[@s.text name="specificitySections.live.moved"][@s.param]{0}[/@s.param][@s.param]{1}[/@s.param][/@s.text]"
              data-tpl-added="[@s.text name="specificitySections.live.added"][@s.param]{0}[/@s.param][/@s.text]"
              data-label-active="[@s.text name="specificitySections.switch.active" /]"
              data-label-inactive="[@s.text name="specificitySections.switch.inactive" /]"></div>
          </div>
        </div>

        [#-- Save bar: a direct child of the form, never inside .buttons, so global.js does not float a second save
             control. The state texts are server rendered; the script only switches between them. --]
        <div class="spsec-saveBar">
          <span class="spsec-saveBar__state" data-spsec-save-state="clean"
            data-text-clean="[@s.text name="specificitySections.saveState.clean" /]"
            data-text-dirty="[@s.text name="specificitySections.saveState.dirty" /]">
            <span class="spsec-saveBar__dot" aria-hidden="true"></span>
            <span class="spsec-saveBar__text">[@s.text name="specificitySections.saveState.clean" /]</span>
          </span>
          <div class="spsec-saveBar__actions">
            [@s.submit type="button" name="save" cssClass="button-save"]<span class="glyphicon glyphicon-floppy-disk" aria-hidden="true"></span> [@s.text name="form.buttons.save" /][/@s.submit]
          </div>
        </div>
        [/@s.form]
      </div>
    </div>
  </div>
</section>

[#-- New section template: outside the form, so it is never posted --]
<ul class="spsec-template" hidden>
  [@sectionRow section={} index=-1 isTemplate=true /]
</ul>

[#include "/WEB-INF/global/pages/footer.ftl" /]

[#macro sectionRow section index isTemplate=false]
  [#local isNew = isTemplate || !(section.id)?? /]
  [#local isActive = isNew || ((section.active)!false) /]
  [#local base = "sections[${index?c}]" /]
  <li class="spsec-row[#if !isActive] is-inactive[/#if][#if isNew] is-new[/#if]"[#if isTemplate] id="specificitySection-template"[/#if]>
    <input type="hidden" class="spsec-id" name="${base}.id" value="${(section.id?c)!}" />
    <input type="hidden" class="spsec-active" name="${base}.active" value="${isActive?string('true','false')}" />
    <div class="spsec-cell spsec-order">
      <button type="button" class="spsec-btn spsec-btn--ghost spsec-move spsec-up" aria-label="[@s.text name="specificitySections.button.up" /]"><span class="glyphicon glyphicon-chevron-up" aria-hidden="true"></span></button>
      <button type="button" class="spsec-btn spsec-btn--ghost spsec-move spsec-down" aria-label="[@s.text name="specificitySections.button.down" /]"><span class="glyphicon glyphicon-chevron-down" aria-hidden="true"></span></button>
    </div>
    <div class="spsec-cell spsec-code">
      [#-- The customForm macro renders the server-side field error (design 8-01); the label is visually hidden, and the
           script keeps its "for" equal to the input id when the row index changes. The code of a stored row is
           readonly, never disabled, so it is still posted. --]
      <label for="${base}.code" class="sr-only spsec-label-code">[@s.text name="specificitySections.col.code" /]</label>
      [@customForm.input name="${base}.code" value=(section.code)!"" className="spsec-code-input" readOnly=!isNew showTitle=false /]
      <span class="spsec-new-badge"[#if !isNew] hidden[/#if]>[@s.text name="specificitySections.row.new" /]</span>
    </div>
    <div class="spsec-cell spsec-name">
      <label for="${base}.name" class="sr-only spsec-label-name">[@s.text name="specificitySections.col.name" /]</label>
      [@customForm.input name="${base}.name" value=(section.name)!"" className="spsec-name-input" showTitle=false /]
    </div>
    <div class="spsec-cell spsec-desc">
      <textarea class="form-control spsec-desc-input" name="${base}.description" rows="2"
        aria-label="[@s.text name="specificitySections.col.description" /]">${(section.description)!}</textarea>
    </div>
    <div class="spsec-cell spsec-switch-cell">
      <button type="button" role="switch" class="spsec-switch" aria-checked="${isActive?string('true','false')}"
        aria-label="[@s.text name="specificitySections.switch.label" /]"[#if isNew] disabled="disabled"[/#if]>
        <span class="spsec-switch-track" aria-hidden="true"><span class="spsec-switch-thumb"></span></span>
        <span class="spsec-switch-text">[#if isActive][@s.text name="specificitySections.switch.active" /][#else][@s.text name="specificitySections.switch.inactive" /][/#if]</span>
      </button>
    </div>
  </li>
[/#macro]
