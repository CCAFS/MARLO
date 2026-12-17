[#ftl]
[#assign title = "MARLO Admin" /]
[#assign currentSectionString = "${actionName?replace('/','-')}-phase-${(actualPhase.id)!}" /]
[#assign pageLibs = [] /]
[#assign customJS = [
  "${baseUrlCdn}/global/js/superadmin/marloParameters.js?20261217",
  "//cdn.datatables.net/1.13.1/js/jquery.dataTables.min.js"
  ]
/]
[#assign customCSS = [
  "${baseUrlCdn}/global/css/superadmin/superadmin.css?20261217",
  "//cdn.datatables.net/1.13.1/css/jquery.dataTables.min.css"
  ] /]
[#assign currentSection = "superadmin" /]
[#assign currentStage = "parameters" /]

[#assign breadCrumb = [
  {"label":"superadmin", "nameSpace":"", "action":"marloBoard"},
  {"label":"parameters", "nameSpace":"", "action":""}
]/]

[#include "/WEB-INF/global/pages/header.ftl" /]
<hr />

<div class="container">
  [#include "/WEB-INF/global/pages/breadcrumb.ftl" /]
</div>
[#include "/WEB-INF/global/pages/generalMessages.ftl" /]


<section class="marlo-content">
  <div class="container"> 
    <div class="row">
      <div class="col-md-3">
        [#include "/WEB-INF/global/views/superadmin/menu-superadmin.ftl" /]
      </div>
      <div class="col-md-9">
        [@s.form action=actionName enctype="multipart/form-data" cssClass="crpParametersForm" ]
        
          [#-- MARLO CRPs--]
          <h4 class="sectionTitle">[@s.text name="marloParameters.title" /]</h4>
          <div class="crps-list">
          [#if crps?has_content]
            [#list crps as crp]
              [@crpParametersMacro element=crp name="crps" index=crp_index  /]
            [/#list]
          [/#if]
          </div>
          
          [#-- Save bar: a direct child of the form, never inside .buttons, so global.js does not float a second save
               control. The state texts are server rendered; the script only switches between them. The state and the
               live region carry no name and are no form controls, so the Save stays the last posted control. --]
          <div class="crpp-saveBar">
            <span class="crpp-saveBar__state" data-crpp-save-state="clean"
              data-text-clean="[@s.text name="marloParameters.saveState.clean" /]"
              data-text-dirty="[@s.text name="marloParameters.saveState.dirty" /]">
              <span class="crpp-saveBar__dot" aria-hidden="true"></span>
              <span class="crpp-saveBar__text">[@s.text name="marloParameters.saveState.clean" /]</span>
            </span>
            <div class="crpp-live sr-only" role="status" aria-live="polite"></div>
            <div class="crpp-saveBar__actions">
              [@s.submit type="button" name="save" cssClass="button-save"]<span class="glyphicon glyphicon-floppy-disk" aria-hidden="true"></span> [@s.text name="form.buttons.save" /][/@s.submit]
            </div>
          </div>

        [/@s.form]

        [#-- CHG-SPECVIEW-001: the preview viewer is rendered once, outside the form: it adds no posted control and
             the script fills it from the activated thumbnail's own panel. Its Close button has no name. --]
        <dialog class="spec-preview-viewer" aria-labelledby="spec-preview-viewer-title">
          <div class="spec-preview-viewer__head">
            <h4 class="spec-preview-viewer__title" id="spec-preview-viewer-title">[@s.text name="marloParameters.preview.viewerTitle" /]: <span class="spec-preview-viewer__name"></span></h4>
            <button type="button" class="spec-preview-viewer__close">[@s.text name="marloParameters.preview.close" /]</button>
          </div>
          <div class="spec-preview-viewer__pair">
            <figure class="spec-preview-viewer__figure">
              <figcaption class="spec-preview-viewer__caption"></figcaption>
            </figure>
            <figure class="spec-preview-viewer__figure">
              <figcaption class="spec-preview-viewer__caption"></figcaption>
            </figure>
          </div>
        </dialog>
      </div>
    </div>
  </div>
</section>

[#include "/WEB-INF/global/pages/footer.ftl" /]

[#-- MACROS --]
[#macro crpParametersMacro element name index isTemplate=false]
  <div id="crpParameters-${isTemplate?string('template',index)}" class="crpParameters borderBox" style="display:${isTemplate?string('none','block')}">
    [#local customName = "${name}[${index}]"]
    [#-- CRP Title --]
    <div class="blockTitle closed" tabindex="0" role="button" aria-expanded="false" aria-controls="crpParameters-content-${isTemplate?string('template',index)}">
      <strong>${(element.acronym?upper_case)!}</strong> - ${(element.name)!} <small>(Parameters: ${(element.parameters?size)!0})</small>
    </div>
     
    <div class="blockContent" id="crpParameters-content-${isTemplate?string('template',index)}" style="display:none">
      <hr />
      [#if element.parameters??]
        [#-- Roles(1, "Roles"), Specificities(2, "Specificities"), Settings(3, "Settings"); --]
        <ul class="nav nav-tabs" role="tablist">
        [#list parametersTypes as type]
          <li class="${type?is_first?string('active','')}"><a href="#type-${type_index}-${element.id}" role="tab" data-toggle="tab">${type.format}</a></li>
        [/#list]
        </ul>
        <div class="tab-content">
          [#list parametersTypes as type]
            <div role="tabpanel" class="tab-pane ${type?is_first?string('active','')}" id="type-${type_index}-${element.id}">
              [#if type.id == 2]
                [#--
                  CHG-SPECPREV-001 / CHG-SPECSECT-001: the Specificities tab shows one sortable table per section group instead of one
                  flat table. The groups come from the database through the action (sectionGroups, one catalog query), never from the
                  JSON. Presentation only. Every row still goes through parameterMacro with index=crpParameter_index, the row's
                  position in the Global Unit's FULL parameter list, so each row keeps submitting the same
                  crps[i].parameters[j] names as the flat table did. Never replace that index with a per-group counter.
                  Groups are found by the STORED key (element.parameter.key), never by the displayed system_ label.
                  Section names are interpolated with the auto-escaping on: no ?no_esc, no noautoesc, no output-format change.
                --]
                [#local sectionByIndex = []]
                [#list element.parameters as crpParameter]
                  [#local sectionByIndex = sectionByIndex + [action.getSectionCodeOf(crpParameter.parameter)]]
                [/#list]
                [#--
                  CHG-SPECSECT-001: filter bar markup. The chips and the switch are buttons that expose their state with
                  aria-pressed / aria-checked; the page script (T09) wires them to one state object per pane. The summary
                  (aria-live) is the single announcing region: its hidden node carries the filters and the result count (CHG-SPECFILT-001
                  keeps no visible summary text). The visible count sits outside it, and the empty-state block is plain visible text
                  without a live role, so the result is not announced twice.
                --]
                [#local sectionTotals = []]
                [#local paneTotal = 0]
                [#list action.sectionGroups as countGroup]
                  [#local countValue = 0]
                  [#list element.parameters as countParameter]
                    [#if type.id == countParameter.parameter.category && sectionByIndex[countParameter_index] == countGroup.code]
                      [#local countValue = countValue + 1]
                    [/#if]
                  [/#list]
                  [#local sectionTotals = sectionTotals + [countValue]]
                  [#local paneTotal = paneTotal + countValue]
                [/#list]
                [#local barKey = "${type_index}-${element.id}"]
                <div class="spec-filters spec-filterbar">
                  <div class="spec-filterbar-row">
                    <div class="parameter-search-wrap">
                      <input type="text" class="form-control parameter-search" placeholder="[@s.text name="marloParameters.filter.search" /]" aria-label="[@s.text name="marloParameters.filter.search" /]" data-target="type-${type_index}-${element.id}" />
                      <div class="iconSearch parameter-search-icon">
                        <span class="glyphicon glyphicon-search" aria-hidden="true"></span>
                      </div>
                    </div>
                    <button type="button" role="switch" class="spec-switch spec-filter-only-enabled" aria-checked="false"><span class="spec-switch-track" aria-hidden="true"><span class="spec-switch-thumb"></span></span><span class="spec-switch-label">[@s.text name="marloParameters.filter.onlyEnabled" /]</span></button>
                    <div class="spec-filter-end">
                      <span class="spec-filter-count" data-pattern="[@s.text name="marloParameters.filter.showing"][@s.param]{0}[/@s.param][@s.param]{1}[/@s.param][/@s.text]">[@s.text name="marloParameters.filter.showing"][@s.param]${paneTotal?c}[/@s.param][@s.param]${paneTotal?c}[/@s.param][/@s.text]</span>
                      <button type="button" class="spec-filter-action spec-filter-clear" hidden>[@s.text name="marloParameters.filter.clearAll" /]</button>
                      <span class="spec-filter-sep" aria-hidden="true"></span>
                      <button type="button" class="spec-filter-action spec-expand-all">[@s.text name="marloParameters.filter.expandAll" /]</button>
                      <span class="spec-filter-sep" aria-hidden="true"></span>
                      <button type="button" class="spec-filter-action spec-collapse-all">[@s.text name="marloParameters.filter.collapseAll" /]</button>
                    </div>
                  </div>
                  <div class="spec-filterbar-sections">
                    <span class="spec-filterbar-sections-label" id="spec-section-label-${barKey}">[@s.text name="marloParameters.filter.sectionLabel" /]</span>
                    <div class="spec-filter-bar spec-filter-sections" role="group" aria-labelledby="spec-section-label-${barKey}">
                      <button type="button" class="spec-chip spec-filter-chip spec-filter-all-sections" aria-pressed="true"><svg class="spec-chip-check" viewBox="0 0 12 12" aria-hidden="true" focusable="false"><path d="M2 6.5l2.5 2.5L10 3.5" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round"></path></svg>[@s.text name="marloParameters.filter.allSections" /] <span class="spec-chip-count">${paneTotal?c}</span></button>
                      <span class="spec-filter-divider" aria-hidden="true"></span>
                      [#list action.sectionGroups as sectionGroup]
                        [#if sectionTotals[sectionGroup_index] > 0]
                          <button type="button" class="spec-chip spec-filter-chip spec-filter-section" data-section="${sectionGroup.code}" aria-pressed="false"><svg class="spec-chip-check" viewBox="0 0 12 12" aria-hidden="true" focusable="false"><path d="M2 6.5l2.5 2.5L10 3.5" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round"></path></svg>[#if sectionGroup.other][@s.text name="marloParameters.section.other" /][#else]${sectionGroup.name!""}[/#if] <span class="spec-chip-count">${sectionTotals[sectionGroup_index]?c}</span></button>
                        [/#if]
                      [/#list]
                    </div>
                  </div>
                  <div class="spec-filter-summary" aria-live="polite" aria-atomic="true">
                    <span class="spec-filter-announce sr-only" data-prefix="[@s.text name="marloParameters.filter.activeFilters" /]" data-pattern="[@s.text name="marloParameters.group.count"][@s.param]{0}[/@s.param][@s.param]{1}[/@s.param][/@s.text]"></span>
                  </div>
                </div>
                [#list action.sectionGroups as sectionGroup]
                  [#local sectionCode = sectionGroup.code]
                  [#local groupTotal = 0]
                  [#list element.parameters as crpParameter]
                    [#if type.id == crpParameter.parameter.category && sectionByIndex[crpParameter_index] == sectionCode]
                      [#local groupTotal = groupTotal + 1]
                    [/#if]
                  [/#list]
                  [#if groupTotal > 0]
                    [#local groupKey = "${type_index}-${element.id}-${sectionCode}"]
                    <section class="spec-group" data-section="${sectionCode}" data-total="${groupTotal?c}" aria-labelledby="spec-group-title-${groupKey}">
                      <h5 class="spec-group-title" id="spec-group-title-${groupKey}">
                        <button type="button" class="spec-group-toggle" aria-expanded="true" aria-controls="spec-group-body-${groupKey}">
                          <span class="glyphicon glyphicon-chevron-down spec-group-icon" aria-hidden="true"></span>
                          <span class="spec-group-name">[#if sectionGroup.other][@s.text name="marloParameters.section.other" /][#else]${sectionGroup.name!""}[/#if]</span>
                          <span class="spec-group-count" data-total="${groupTotal?c}" data-pattern="[@s.text name="marloParameters.group.count"][@s.param]{0}[/@s.param][@s.param]{1}[/@s.param][/@s.text]">[@s.text name="marloParameters.group.count"][@s.param]${groupTotal?c}[/@s.param][@s.param]${groupTotal?c}[/@s.param][/@s.text]</span>
                        </button>
                      </h5>
                      <div class="spec-group-body" id="spec-group-body-${groupKey}">
                        <table class="table table-striped table-hover parametersTable" id="table-${type_index}-${element.id}-${sectionCode}" width="100%">
                          <thead>
                            <tr>
                              <th id="parameterNames-${type_index}-${element.id}-${sectionCode}">[@s.text name="marloParameters.table.parameter" /]</th>
                              <th id="parameterValues-${type_index}-${element.id}-${sectionCode}" class="col-md-3 text-center">[@s.text name="marloParameters.table.value" /]</th>
                            </tr>
                          </thead>
                          <tbody>
                          [#list element.parameters as crpParameter]
                            [#if type.id == crpParameter.parameter.category && sectionByIndex[crpParameter_index] == sectionCode]
                              [@parameterMacro element=crpParameter name="${customName}.parameters" index=crpParameter_index crpIndex=index/]
                            [/#if]
                          [/#list]
                          </tbody>
                        </table>
                      </div>
                    </section>
                  [/#if]
                [/#list]
                <div class="spec-empty" hidden>[@s.text name="marloParameters.filter.empty" /]</div>
              [#else]
              <div class="parameter-search-wrap">
                <input type="text" class="form-control parameter-search" placeholder="Search parameter..." data-target="table-${type_index}-${element.id}" />
                <div class="iconSearch parameter-search-icon">
                  <span class="glyphicon glyphicon-search" aria-hidden="true"></span>
                </div>
              </div>
              <table class="table table-striped table-hover parametersTable" id="table-${type_index}-${element.id}" width="100%">
                <thead>
                  <tr>
                    <th id="parameterNames-${type_index}-${element.id}">[@s.text name="marloParameters.table.parameter" /]</th>
                    <th id="parameterValues-${type_index}-${element.id}" class="col-md-3 text-center">[@s.text name="marloParameters.table.value" /]</th>
                  </tr>
                </thead>
                <tbody>
                [#list element.parameters as crpParameter]
                  [#if type.id ==crpParameter.parameter.category]
                    [@parameterMacro element=crpParameter name="${customName}.parameters" index=crpParameter_index crpIndex=index/]
                  [/#if]
                [/#list]
                </tbody>
              </table>
              [/#if]
            </div>
          [/#list]
        </div>
      [/#if]
      
    </div>
  </div>
[/#macro]

[#macro parameterMacro element name index crpIndex=-1 isTemplate=false]
  [#local customName = "${name}[${index}]"]
  [#-- CHG-SPECPREV-001: the preview is for Specificities rows only (category 2). Images are keyed by the STORED key. --]
  [#local isSpecificity = !isTemplate && ((element.parameter.category)!0) == 2]
  [#local storedKey = (element.parameter.key)!""]
  [#local hasPreview = false]
  [#if isSpecificity]
    [#local previewPair = action.getSpecificityPreview(storedKey)]
    [#local hasPreview = previewPair.isPresent()]
  [/#if]
  <tr id="parameter-${isTemplate?string('template',index)}" class="parameter" style="display:${isTemplate?string('none','table-row')}">
    <td>
      <input type="hidden" name="${customName}.id" value="${(element.id)!}" />
      <input type="hidden" name="${customName}.parameter.key" value="${(element.parameter.key)!}" />
      <input type="hidden" name="${customName}.parameter.id" value="${(element.parameter.id)!}" />
      
      [#if isTemplate]
        [@customForm.input name="${customName}.paramater.description" placeholder="Description" showTitle=false /]
        [@customForm.input name="${customName}.paramater.key" placeholder="Key" showTitle=false /]
        <input type="hidden" name="${customName}.category" value="4" />
      [#else]
        <input type="hidden" name="${customName}.parameter.description" value="${(element.parameter.description)!}" />
        <input type="hidden" name="${customName}.paramater.key" value="${(element.parameter.key)!}" />
        <input type="hidden" name="${customName}.parameter.category" value="${(element.parameter.category)!}" />
        [#--
          IMPORTANT (developers): the label rendered below is a DISPLAY-ONLY relabeling of 'crp' to 'System'.
          Nothing is renamed in the database: the `parameters` table keeps the original `crp_` prefix in
          `key` and the original wording in `description`, and the hidden inputs above submit them verbatim,
          so saving this form never rewrites them.

          To look a parameter up, ALWAYS use the stored key, never the label shown on screen:
            SELECT * FROM parameters WHERE `key` = 'crp_has_contact_point';    -- correct
            SELECT * FROM parameters WHERE `key` = 'system_has_contact_point'; -- returns no rows
          Same rule for custom_parameters (joined through parameter_id) and for the APConstants constants in
          marlo-data and marlo-web: their value MUST keep matching parameters.key, so they stay 'crp_...'.

          Only relabel here. Renaming a key for real means a Flyway migration plus both APConstants files
          plus every usage, and it is out of scope for this view.
        --]
        [#local displayKey = (element.parameter.key?replace(r'^crp_', 'system_', 'r'))!'' ]
        [#local displayDescription = (element.parameter.description?replace('\n', '<br>')?replace(r'\bCRPs\b', 'Systems', 'ri')?replace(r'\bCRP\b', 'System', 'ri'))!'' ]
        <strong>${displayKey} </strong>[#if hasPreview] <button type="button" class="spec-preview-toggle" aria-expanded="false" aria-controls="spec-preview-${crpIndex?c}-${index?c}">[@s.text name="marloParameters.preview" /]</button>[/#if] <br /> <small><i>(${displayDescription})</i></small>
        [#if isSpecificity]
          [#--
            Section cell (CHG-SPECSIMP-001 FN-007). The view shows the section name and a pencil; the editor holds the
            select, which has no name attribute: it is never submitted by itself. On Confirm the script mirrors the
            value to every select of the same stored key and writes one hidden sectionAssignments['<key>'] input
            (CHG-SPECSECT-001 DD-5). data-saved is the value rendered here. The text is a plain span, outside strong and
            small i, so the row search does not read it. No control here has a name. It shows no server field error, so
            the select is a plain control with a label[for] (design 8.4), not a customForm field.
          --]
          [#local ownSectionId = action.getSectionIdOf(element.parameter)!(-1)]
          [#local inactiveSection = action.getInactiveSectionOf(element.parameter)!]
          [#local savedValue = ""]
          [#local savedName = ""]
          [#list action.sectionGroups as optionGroup]
            [#if !optionGroup.other && optionGroup.id == ownSectionId]
              [#local savedValue = optionGroup.id?c]
              [#local savedName = optionGroup.name!""]
            [/#if]
          [/#list]
          [#if inactiveSection?has_content]
            [#local savedValue = inactiveSection.id?c]
            [#local savedName = inactiveSection.name!""]
          [/#if]
          <div class="spec-section-field">
            <span class="spec-section-view">
              <span class="spec-section-name">[#if savedName?has_content]${savedName}[#if inactiveSection?has_content] [@s.text name="marloParameters.section.inactive" /][/#if][#else][@s.text name="marloParameters.section.other" /][/#if]</span>
              <button type="button" class="spec-section-edit" aria-label="[@s.text name="marloParameters.section.edit"][@s.param]${displayKey}[/@s.param][/@s.text]"><span class="glyphicon glyphicon-pencil" aria-hidden="true"></span></button>
            </span>
            <span class="spec-section-editor">
              <label class="spec-section-label" for="spec-section-${crpIndex?c}-${index?c}">[@s.text name="marloParameters.section.select.label" /]</label>
              <select class="spec-section-select" id="spec-section-${crpIndex?c}-${index?c}" data-key="${storedKey}" data-saved="${savedValue}" data-text-other="[@s.text name="marloParameters.section.other" /]">
                <option value="">[@s.text name="marloParameters.section.none" /]</option>
                [#list action.sectionGroups as optionGroup]
                  [#if !optionGroup.other]
                    <option value="${optionGroup.id?c}"[#if optionGroup.id == ownSectionId] selected="selected"[/#if]>${optionGroup.name!""}</option>
                  [/#if]
                [/#list]
                [#if inactiveSection?has_content]
                  <option value="${inactiveSection.id?c}" selected="selected" disabled="disabled">${inactiveSection.name!""} [@s.text name="marloParameters.section.inactive" /]</option>
                [/#if]
              </select>
              <button type="button" class="spec-section-cancel">[@s.text name="marloParameters.section.cancel" /]</button>
            </span>
          </div>
        [/#if]
        [#if hasPreview]
          [#--
            The panel stays in this same cell: DataTables sorting moves it with its row and no extra row enters the table.
            Do not use strong or small i inside it: the row search reads those two elements as the row text.
          --]
          [#local appearsIn = (action.getText("marloParameters.appearsIn." + storedKey, ""))!""]
          <div class="spec-preview" id="spec-preview-${crpIndex?c}-${index?c}" style="display:none">
            <div class="spec-preview-pair">
              <figure class="spec-preview-figure spec-preview-off">
                <figcaption class="spec-preview-caption">[@s.text name="marloParameters.preview.off" /]</figcaption>
                <a class="spec-preview-zoom" href="${baseUrlCdn}/global/images/specificities/${previewPair.get().off}" target="_blank" rel="noopener"><img class="spec-preview-img" src="${baseUrlCdn}/global/images/specificities/${previewPair.get().off}" alt="[@s.text name="marloParameters.preview.alt"][@s.param]${displayKey}[/@s.param][@s.param][@s.text name="marloParameters.preview.off" /][/@s.param][/@s.text]" loading="lazy" /></a>
              </figure>
              <figure class="spec-preview-figure spec-preview-on">
                <figcaption class="spec-preview-caption">[@s.text name="marloParameters.preview.on" /]</figcaption>
                <a class="spec-preview-zoom" href="${baseUrlCdn}/global/images/specificities/${previewPair.get().on}" target="_blank" rel="noopener"><img class="spec-preview-img" src="${baseUrlCdn}/global/images/specificities/${previewPair.get().on}" alt="[@s.text name="marloParameters.preview.alt"][@s.param]${displayKey}[/@s.param][@s.param][@s.text name="marloParameters.preview.on" /][/@s.param][/@s.text]" loading="lazy" /></a>
              </figure>
            </div>
            [#-- CHG-SPECVIEW-001: the hint sits outside strong and small i, which the row search reads. --]
            <p class="spec-preview-hint"><span class="glyphicon glyphicon-zoom-in" aria-hidden="true"></span> [@s.text name="marloParameters.preview.enlarge" /]</p>
            [#if appearsIn?has_content]
              <p class="spec-preview-where"><span class="spec-preview-where-label">[@s.text name="marloParameters.preview.appearsIn" /]:</span> ${appearsIn}</p>
            [/#if]
          </div>
        [/#if]
      [/#if]
    </td>
    <td class="col-md-3 text-center">
      [#--  Boolean(1, "Boolean"), Date(2, "Date"), Int(3, "Int"), Text(4, "Text"); --]
      [#if (element.parameter.format == 1)!false]
        <div class="radioFlat radio-inline">
          <input id="yes-${(element.id)!}" type="radio" name="${customName}.value" value="true" [#if (element.value == "true")!false]checked[/#if] />
          <label for="yes-${(element.id)!}" class="radio-label radio-label-yes"> Yes</label>
        </div>
        <div class="radioFlat radio-inline">
          <input id="no-${(element.id)!}" type="radio" name="${customName}.value" value="false"  [#if (element.value == "false")!false]checked[/#if]/>
          <label for="no-${(element.id)!}" class="radio-label radio-label-no"> No</label>
        </div>
      [#else]
        [#if element.parameter.category == 1]
          [@customForm.select name="${customName}.value" i18nkey="" className="parameterValue type-${element.parameter.format}" listName="crps[${crpIndex}].roles" keyFieldName="id" displayFieldName="description" showTitle=false  /]
        [#else]
          [@customForm.input name="${customName}.value" className="parameterValue type-${element.parameter.format}" placeholder="${(element.parameter.defaultValue)!'Value'}" showTitle=false /]
        [/#if]
      [/#if]
    </td>
  </tr>
[/#macro]