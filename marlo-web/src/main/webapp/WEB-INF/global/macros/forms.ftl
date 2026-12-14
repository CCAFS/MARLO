[#ftl]
[#macro text name="" readText=false param=""]
  [#assign customName = (readText)?then(name + ".readText", name)]
  [@s.text name=customName]
    [@s.param]${param}[/@s.param]
  [/@s.text]
[/#macro]

[#macro input name value="-NULL" type="text" i18nkey="" disabled=false required=false errorField="" help="" helpIcon=true display=true className="" paramText="" readOnly=false showTitle=true editable=true placeholder="" inputGroupText="" maxlength="" id="" isMainTitle=false isWidthFull=false]
  <div class="feedback-flex-items" [#if isWidthFull] style="width:100%;" [/#if]></div>
  <div class="input fieldReference ${changedField(name)}" style="display:${display?string('block','none')};">
    [#assign labelTitle][#if i18nkey==""][@s.text name="${name}"][@s.param]${paramText}[/@s.param][/@s.text][#else][@s.text name="${i18nkey}"][@s.param]${paramText}[/@s.param][/@s.text][/#if][/#assign]
    [#if showTitle]
      <label for="${name}" class="${editable?string('editable', 'readOnly')} ${isMainTitle?string('label--2','')}">${labelTitle}:[@req required=required && editable /]</label>
      [#--  Help Text --]
      [@helpLabel name="${help}" paramText="${paramText}" showIcon=helpIcon editable=editable/]
    [/#if]
    [#if errorField==""][@s.fielderror cssClass="fieldError" fieldName="${name}"/][#else][@s.fielderror cssClass="fieldError" fieldName="${errorfield}"/][/#if]
    [#-- Get Custom Value --]
    [#assign customValue][#if value=="-NULL"][@s.property value="${name?string}"/][#else]${value}[/#if][/#assign]
    [#if editable]
      [#-- Condition to add input group to field --]
      [#local isTargetValueNumber = className?contains("targetValueNumber") ]
      [#if inputGroupText != ""]<div class="input-group"><span class="input-group-addon">${inputGroupText}</span>[/#if]
      <input type="${type}" id="${name}" name="${name}" value="${customValue}" class="form-control input-sm ${className} ${required?string('required','optional')} ${disabled?string('fieldDisabled', '')}" [#if readOnly] readonly="readonly"[/#if] [#if disabled]disabled="disabled"[/#if] [#if placeholder?has_content]placeholder="[@s.text name=placeholder /]"[/#if] [#if type == "number"]step="1" oninput="this.value = Math.floor(this.value)"[/#if]  />
      [#if inputGroupText != ""]</div>[/#if]
      [#-- End condition --]
    [#else]
      [#local isCurrencyInput = className?contains("currencyInput") ]
      [#local isTargetValueNumber = className?contains("targetValueNumber") ]
      [#local requiredText][#if required && editable ]<span class="fieldError">[@s.text name="form.values.required" /]</span>[/#if][/#local] 
      [#-- Hidden input --]
      <input type="hidden" id="${name}" name="${name}" value="${customValue}" class="form-control input-sm ${className} ${required?string('required','optional')}"/>
      [#-- Show custom value --]
      <p>
      [#if (customValue?has_content)!false] 
        [#if isCurrencyInput]
          <nobr>US$ ${((customValue?markup_string)!'0')?number?string(",##0.00")}</nobr>
        [#else]
          [#if isTargetValueNumber]
            ${((customValue?markup_string)!'0')?number?string(",##0")}
          [#else]
            ${customValue}
          [/#if]
        [/#if]
      [#else] 
        ${requiredText}<span class="fieldEmpty">[@s.text name="form.values.fieldEmpty" /]</span>
      [/#if]
      
      </p>
    [/#if]
  </div>
  <div class="commentNumberContainer">
    <div class="numberOfCommentsBubble">
      <p></p>
    </div>
    <img src="${baseUrlCdn}/global/images/comment.png" class="qaComment" name="${name}" fieldID="" description="">
  </div>
[/#macro]

[#macro textArea name editable value="-NULL" i18nkey="" disabled=false required=false errorfield="" help="" helpIcon=true  fieldEmptyText="form.values.fieldEmpty" showTitle=true display=true className="-NULL" labelClass="" paramText="" readOnly=false editable=true placeholder="" allowTextEditor=false powbInclude=false isNote=false isMainTitle=false isWidthFull=false]
  <div class="feedback-flex-items" [#if isWidthFull] style="width:100%;" [/#if]></div>
  <div class="textArea fieldReference ${changedField(name)}" [#if !display]style="display: none;"[#else]style="width: 100%;"[/#if]> 
    [#assign customName]${(i18nkey?has_content)?string(i18nkey,name)}[/#assign]  
    [#assign customLabel][#if !editable]${customName}.readText[#else]${customName}[/#if][/#assign]
    [#-- Get Custom Value --]
    [#assign customValue][#if value=="-NULL"][@s.property value="${name?string}"/][#else]${value}[/#if][/#assign]
  	[#if showTitle]
      [#assign markupKey = "markupOutput("]
      <label for="${name}" 
            class="${editable?string('editable', 'readOnly')} ${labelClass} ${isMainTitle?string('label--2','')} [#if powbInclude]powb-label[/#if]">
        
        [#assign labelAsString = (customLabel?is_markup_output)?then(customLabel?markup_string, customLabel!"")]
        [#if labelAsString?has_content && labelAsString?starts_with(markupKey)]
          ${(customLabel?is_markup_output)?then(customLabel?markup_string, customLabel)?no_esc}
        [#else]
          [@s.text name=labelAsString][@s.param]${paramText}[/@s.param][/@s.text]
        [/#if]
        
        :[@req required=required && editable /]
        
        [#-- Help Text --]
        [@helpLabel name="${help}" paramText="${paramText}" showIcon=helpIcon isNote=isNote editable=editable/]
        
        [#if powbInclude]
          <span class="powb-doc badge pull-right" 
                title="[@s.text name='powb.includedField.title' /]">
            [@s.text name='powb.includedField' /] 
            <span class="glyphicon glyphicon-save-file"></span>
          </span>
        [/#if]
      </label>

    [/#if]
    [#if errorfield==""][@s.fielderror cssClass="fieldError" fieldName="${name}"/][#else][@s.fielderror cssClass="fieldError" fieldName="${errorfield}"/][/#if]
    [#if editable]
      <textarea rows="4" name="${name}" id="${name}" [#if readOnly] readonly="readonly"[/#if] [#if disabled]disabled="disabled"[/#if]  class="[#if className != "-NULL"]${className}[/#if] form-control input-sm ${required?string('required','optional')} [#if allowTextEditor]allowTextEditor[/#if]" placeholder="[@s.text name=placeholder /]" />${customValue}</textarea>
    [#else]
      [#assign requiredText][#if required && editable]<span class="fieldError">[@s.text name="form.values.required" /]</span>[/#if][/#assign] 
      [#-- Hidden input --]
      <input type="hidden" name="${name}" id="${name}" value="${customValue}" class="[#if className != "-NULL"] ${className}[/#if]  ${required?string('required','optional')}" />
      [#-- Show custom value --]
      <p class="${allowTextEditor?string('decodeHTML trumbowyg-editor', '')}">
        [#if (customValue?has_content)!false]${customValue?markup_string?replace('\n', '<br>')?no_esc}[#else]${requiredText}<span class="fieldEmpty">[@s.text name=fieldEmptyText /]</span>[/#if]
      </p>
    [/#if] 
  </div>
  <div class="commentNumberContainer">
    <div class="numberOfCommentsBubble">
      <p></p>
    </div>
    <img src="${baseUrlCdn}/global/images/comment.png" class="qaComment" name="${name}" fieldID="" description="">
  </div>
[/#macro]

[#macro button i18nkey class="" id="" editable=true]
  <input type="button" class="form-control ${class}" id="${id}" value="[@s.text name='${i18nkey}' /]" />
[/#macro]

[#macro checkbox name value="-NULL" label="" i18nkey="" disabled=false className="" checked=false required=false display=true help="" helpIcon=true paramText="" editable=true]
  <div class="checkbox ${changedField(name)}" [#if !display]style="display: none;"[/#if]>
    [#if editable]
      <label for="${name}" class="${editable?string('editable', 'readOnly')}">
        <input type="checkbox" id="${name}" class="${className}" name="${name}" value="${value}" [#if checked]checked="checked"[/#if] [#if disabled]disabled="disabled[/#if] />
        [#if i18nkey==""]${label}[#else][@s.text name="${i18nkey}" /][/#if] [@req required=required && editable /]
        <input type="hidden" id="__checkbox_${name}" name="__checkbox_${name}" value="${value}" />
        [#--  Help Text --]
        [@helpLabel name="${help}" paramText="${paramText}" showIcon=helpIcon editable=editable/]
      </label>
    [#else]
      [#if checked]<p class="checked">[#if i18nkey==""]${label}[#else][@s.text name="${i18nkey}.readText" /][/#if]</p>[/#if]
    [/#if]
  </div>
[/#macro]

[#macro checkboxGroup label name listName displayFieldName="" keyFieldName="" value="-NULL" i18nkey="" disabled=false required=false errorField="" checked=false display=true editable=true]
  <div class="checkbox ${changedField(name)}" [#if !display]style="display: none;"[/#if]>
    [#if i18nkey==""]${label}[#else][@s.text name="${i18nkey}" /][/#if]:[@req required=required && editable /]
    [#if errorField==""][@s.fielderror cssClass="fieldError" fieldName="${name}"/][#else][@s.fielderror cssClass="fieldError" fieldName="${errorfield}"/][/#if]
    <div class="checkboxList">
    [#if value=="-NULL"]
      [#assign customValue][@s.property value="${name}" /][/#assign]
    [#else]
      [#assign customValue]${value}[/#assign]
    [/#if]
    [#if editable]
      [#if keyFieldName == ""]
        [@s.checkboxlist name="${name}" list="${listName}" value="${customValue}" disabled="${disabled?string}" /]
      [#else]
        [@s.checkboxlist name="${name}" list="${listName}" listKey="${keyFieldName}" listValue="${displayFieldName}" value="${customValue}" disabled="${disabled?string}" /]
      [/#if]
    [#elseif keyFieldName == ""]  
      [#assign requiredText][#if required && editable]<span class="fieldError">[@s.text name="form.values.required" /]</span>[/#if][/#assign] 
      ${requiredText}  <span class="fieldEmpty">[@s.text name="form.values.fieldEmpty" /]</span>
    [#else]
      ${customValue}
    [/#if] 
    </div>    
  </div> 
[/#macro]

[#macro radioButtonGroup label name listName class="" displayFieldName="" keyFieldName="" value="-NULL" i18nkey="" disabled=false required=false errorField="" checked=false help="" display=true editable=true]
  <div class="radioGroup ${changedField(name)}" [#if !display]style="display: none;"[/#if]>
    [#if i18nkey==""]${label}[#else][@s.text name="${i18nkey}" /][/#if]:[@req required=required && editable /]
    [#if errorField==""][@s.fielderror cssClass="fieldError" fieldName="${name}"/][#else][@s.fielderror cssClass="fieldError" fieldName="${errorfield}"/][/#if]
    <div class="radiosList">
      [#if editable]
        [#if value=="-NULL"][#assign customValue][@s.property value="${name}" /][/#assign][#else][#assign customValue]${value}[/#assign][/#if]
        [#if class==""][#assign className="${name}"][#else][#assign className="${class}"][/#if]
        [#if help!=""][#assign helpTitle][@s.text name="${help}" /][/#assign][#else][#assign helpTitle=""][/#if]
        [#if keyFieldName == ""]
          [@s.radio name="${name}" cssClass="${className}" list="${listName}" value="${customValue}" disabled="${disabled?string}" title="${helpTitle}" /]
        [#else]
          [@s.radio name="${name}" cssClass="${className}" list="${listName}" listKey="${keyFieldName}" listValue="${displayFieldName}" value="${customValue}" disabled="${disabled?string}" title="${helpTitle}" /]
        [/#if]
      [#else]
        [#assign customValue][@s.property value="${name}" /][/#assign]
        [#if customValue?trim?has_content]${customValue}[#else]<div class="select"><p>There is not an option selected yet</p></div>[/#if]
      [/#if]
    </div>
  </div>
[/#macro]

[#macro select name listName label="" keyFieldName="" displayFieldName="" paramText="" value="-NULL" forcedValue="" valueName="" i18nkey="" help="" disabled=false required=false errorField="" selected=false className="" cssClassContainer="" multiple=false help="" helpIcon=true isNote=false header=true display=true showTitle=true stringKey=false placeholder="" isFlex=false editable=true isMainTitle=false isWidthFull=false]
  <div class="feedback-flex-items" [#if isWidthFull] style="width:100%;" [/#if]></div>
  <div class="select fieldReference ${cssClassContainer} ${isFlex?then('select--flex','')} ${changedField(name)}" [#if !display]style="display: none;"[/#if]>
    [#assign labelTitle][#if i18nkey==""][@s.text name="${name}"][@s.param]${paramText}[/@s.param][/@s.text][#else][@s.text name="${i18nkey}"][@s.param]${paramText}[/@s.param][/@s.text][/#if][/#assign]
    [#assign placeholderText][@s.text name="${(placeholder?has_content)?string(placeholder,'form.select.placeholder')}" /][/#assign]
    [#if showTitle]
    <label for="${name}" class="${isMainTitle?string('label--2','')}">
      [#-- Normaliza labelTitle si es markup_output antes de comparar --]
      [#local labelText = (labelTitle?is_markup_output)?then(labelTitle?no_esc, labelTitle)]
      [#if labelText?markup_string?trim != ""]${labelText}:[/#if][@req required=required && editable /]
      [#--  Help Text --]
      [@helpLabel name="${help}" paramText="${paramText}" showIcon=helpIcon isNote=isNote editable=editable/]
    </label>
    [/#if]
    [#if errorField==""][@s.fielderror cssClass="fieldError" fieldName="${name}"/][#else][@s.fielderror cssClass="fieldError" fieldName="${errorfield}"/][/#if]
    <div class="selectList">   
      [#if value=="-NULL"]
        [#assign customValue][@s.property value="${name}" /][/#assign]
      [#else]
        [#-- A plain assign, not a capture: under Struts 6 auto-escaping a capture turned an OGNL string literal
             such as 'cgspace' into &#39;cgspace&#39;, and s.select then preselected nothing. --]
        [#assign customValue = value]
      [/#if]
      [#-- Help text --]
      [#if help!=""][#assign helpText][@s.text name="${help}" /][/#assign][#else][#assign helpText][/#assign][/#if]
      [#if editable]
        [#assign currentValue = (customValue?is_markup_output)?then(customValue?markup_string, customValue)]
        [#assign cleanPlaceholder = (placeholderText?is_markup_output)?then(placeholderText?markup_string, placeholderText)]

        [#if keyFieldName == ""]
          [#if multiple]
            [@s.select 
              name="${name}" 
              list="${listName}" 
              value="${currentValue}" 
              disabled="${disabled?string}" 
              cssClass="${className} form-control input-sm" 
              multiple="true" 
              tooltip="${helpText}" 
            /]
          [#else]
            [#if header]
              [@s.select 
                name="${name}" 
                list="${listName}" 
                value="${currentValue}" 
                disabled="${disabled?string}" 
                cssClass="${className} form-control input-sm" 
                tooltip="${helpText}" 
                headerKey="-1" 
                headerValue=cleanPlaceholder 
              /]
            [#else]
              [@s.select 
                name="${name}" 
                list="${listName}" 
                value="${currentValue}" 
                disabled="${disabled?string}" 
                cssClass="${className} form-control input-sm" 
                tooltip="${helpText}" 
              /]
            [/#if]
          [/#if]
        [#else]
          [#if multiple]
            [@s.select 
              name="${name}" 
              list="${listName}" 
              listKey="${keyFieldName}" 
              listValue="${displayFieldName}" 
              value="${currentValue}" 
              disabled="${disabled?string}" 
              cssClass="${className} form-control input-sm" 
              multiple="true" 
              tooltip="${helpText}" 
            /]
          [#else]
            [#if header]
              [@s.select 
                name="${name}" 
                list="${listName}" 
                listKey="${keyFieldName}" 
                listValue="${displayFieldName}" 
                value="${currentValue}" 
                disabled="${disabled?string}" 
                cssClass="${className} form-control input-sm" 
                tooltip="${helpText}" 
                headerKey="-1" 
                headerValue=cleanPlaceholder 
              /]
            [#else]
              [@s.select 
                name="${name}" 
                list="${listName}" 
                listKey="${keyFieldName}" 
                listValue="${displayFieldName}" 
                value="${currentValue}" 
                disabled="${disabled?string}" 
                cssClass="${className} form-control input-sm" 
                tooltip="${helpText}" 
              /]
            [/#if]
          [/#if]
        [/#if]
      [#else]
        <input type="hidden" name="${name}" value="${customValue}" class="${className}"/>
        [#assign requiredText][#if required && editable]<span class="fieldError">[@s.text name="form.values.required" /]</span>[/#if][/#assign]  
        <p>  
          [#if displayFieldName == "" ]
            
            [#assign key][@s.property value="${name}"/][/#assign]
            [#assign cleanKey = (key?is_markup_output)?then(key?markup_string, key)]
            [#assign customValue][#if !stringKey][@s.property value="${listName}[${cleanKey}]"/][#else][@s.property value="${listName}['${cleanKey}']"/][/#if][/#assign]
            [#if (key?markup_string == "-1") || (customValue?markup_string == "-1")]
              ${requiredText}   <span class="fieldEmpty">[@s.text name="form.values.fieldEmpty" /]</span>
            [#elseif customValue?has_content]
              ${customValue}
            [#else]
              [#if !(key?has_content)]
                ${requiredText}   <span class="fieldEmpty">[@s.text name="form.values.fieldEmpty" /]</span>
              [#else]
                
               [#if key?markup_string!="-1"]
                  ${key}  
               [/#if]

              [/#if]
            [/#if]
          [#else]
            [#-- Plain assigns, not captures: under auto-escaping a capture is markup, and the path built from it below
                 reached OGNL as something it could not resolve, so every read-only select printed "Not provided" --]
            [#if name?contains(".id")]
              [#assign customName = name?replace('.id','')]
            [#else]
              [#assign customName = name]
            [/#if]
            [#assign customValue][@s.property value="${customName}.${displayFieldName}"/][/#assign]
            [#if value=="-NULL"] 
              [#if customValue?has_content] 
                ${customValue}  
              [#elseif forcedValue?has_content]
                ${forcedValue}
              [#else]
                ${requiredText} <span class="fieldEmpty">[@s.text name="form.values.fieldEmpty" /]</span>  
              [/#if]
            [#else]
              [#if customValue?has_content]
                ${customValue}
              [#elseif value=="-1"]
                ${requiredText} <span class="fieldEmpty">[@s.text name="form.values.fieldEmpty" /]</span>
              [#else]
                ${valueName} 
              [/#if] 
            [/#if]
            </p>
          [/#if]
      [/#if]  
    </div> 
  </div>
    <div class="commentNumberContainer">
    <div class="numberOfCommentsBubble">
      <p></p>
    </div>
    <img src="${baseUrlCdn}/global/images/comment.png" class="qaComment" name="${name}" fieldID="" description="">
  </div>
[/#macro]

[#macro selectGroup name list element  subListName="" keyFieldName="" displayFieldName="" i18nkey="" paramText="" disabled=false required=false className="" help="" helpIcon=true header=true showTitle=true placeholder="form.select.placeholder" editable=true isMainTitle=false]
  [#local valueSelected = (element[keyFieldName])!-1 /]
  [#if showTitle]
    <label for="" class="${isMainTitle?string('label--2','')}">[@s.text name=i18nkey /]:[@req required=required && editable /]
      [#--  Help Text --]
      [@helpLabel name="${help}" paramText="${paramText}" showIcon=helpIcon editable=editable/]
    </label>
  [/#if]
  [#if editable]
    <select name="${name}" id="${name}" class="setSelect2 ${className}">
      [#if header]<option value="-1">[@s.text name=placeholder /]</option>[/#if]
      [#list list as groupsList]
        [#if groupsList[subListName]?has_content]
          <optgroup label="${groupsList[displayFieldName]}">
            [#list groupsList[subListName] as option]<option value="${option[keyFieldName]}"  [#if option[keyFieldName] == valueSelected]selected[/#if]>${option[displayFieldName]}</option>[/#list]
          </optgroup>
        [#else]
          [#if !(groupsList['parent']?has_content)]
            <option value="${groupsList[keyFieldName]}" [#if groupsList[keyFieldName] == valueSelected]selected[/#if]>${groupsList[displayFieldName]}</option>
          [/#if]
        [/#if]
      [/#list]
    </select>
  [#else]
    <p>[#if (element[keyFieldName]??)!false]${(element[displayFieldName])!(element.name)!'null'}[#else]<span class="fieldEmpty">[@s.text name="form.values.fieldEmpty" /]</span>[/#if]</p>
    <input type="hidden" name="${name}" value="${valueSelected}" />
  [/#if]
[/#macro]

[#macro inputFile name template=false className="" fileUrl="" fileName="" editable=true]
  [#local customId][#if template]${name}-template[#else]${name}[/#if][/#local]
  [#local customFileName][@s.property value="${fileName}"/][/#local]
  <div id="${customId}" class="${className} ${changedField(name)} form-group" style="${template?string('display:none','block')}">
    [#if customFileName?has_content && !template]
      <p class="inputFile"> 
        <span class="file"></span> <a href="${fileUrl}${customFileName}">${customFileName}</a>  
        [#if editable]<span id="remove-${name}" class="remove"></span>[/#if] 
      </p>
    [#else]
      [#if editable]
       [@s.fielderror cssClass="fieldError" fieldName="${name}"/]
       [@s.file name="${name}" id="" cssClass="upload" cssStyle=""  /]
      [#else]
        <p>[@s.text name="form.values.notFileUploaded" /]</p> 
      [/#if]
    [/#if]
    
    [#if template]
      <input type="hidden" name="${fileName}"  /> 
    [#else]
      <input type="hidden" name="${fileName}" value="${(customFileName)!}" /> 
    [/#if]
  </div>
  
[/#macro] 
 
[#macro req required=true ]<span class="red requiredTag" style="display:${required?string('inline','none')};">*</span>[/#macro]

[#macro confirmJustification action="" namespace="/" nameId="" title="" projectID="" required=true]
  <div id="dialog-justification" title="${title}" style="display:none"> 
    <div class="dialog-content"> 
      [@s.form action=action namespace="${namespace}" cssClass="pure-form"]
        [@textArea name="justification" i18nkey="saving.justification" required=required className="justification"/]
        [#if nameId != ""]
          <input class="nameId" name="${nameId}" type="hidden" value="-1" />
        [/#if]
        <input name="projectID" type="hidden" value="${projectID}" />
        <input type="hidden"  name="phaseID" value="${(actualPhase.id)!}"/>
        <!-- Allow form submission with keyboard without duplicating the dialog button -->
        <input type="submit" tabindex="-1" style="position:absolute; top:-1000px">
      [/@s.form]
    </div>  
  </div>
[/#macro]

[#macro confirmJustificationOutcome action="" namespace="/" nameId="" title="" outcomeID=""]
  <div id="dialog-justification" title="${title}" style="display:none"> 
    <div class="dialog-content"> 
      [@s.form action=action namespace="${namespace}" cssClass="pure-form"]
        [@textArea name="justification" i18nkey="saving.justification.outcome" required=true className="justification"/]
        [#if nameId != ""]
          <input name="${nameId}" type="hidden" value="-1" />
        [/#if]
        <input name="outcomeID" type="hidden" value="${outcomeID}" />
        <input type="hidden"  name="phaseID" value="${(actualPhase.id)!}"/>
        <!-- Allow form submission with keyboard without duplicating the dialog button -->
        <input type="submit" tabindex="-1" style="position:absolute; top:-1000px">
      [/@s.form]
    </div>  
  </div>
[/#macro]


[#macro confirmJustificationOut action="" namespace="/" nameId="" title="" outputID=""]
  <div id="dialog-justification" title="${title}" style="display:none"> 
    <div class="dialog-content"> 
      [@s.form action=action namespace="${namespace}" cssClass="pure-form"]
        [@textArea name="justification" i18nkey="saving.justification.output" required=true className="justification"/]
        [#if nameId != ""]
          <input name="${nameId}" type="hidden" value="-1" />
        [/#if]
        <input name="outputID" type="hidden" value="${outputID}" />
        <input type="hidden"  name="phaseID" value="${(actualPhase.id)!}"/>
        <!-- Allow form submission with keyboard without duplicating the dialog button -->
        <input type="submit" tabindex="-1" style="position:absolute; top:-1000px">
      [/@s.form]
    </div>  
  </div>
[/#macro]

[#macro confirmJustificationProject action="" namespace="/" nameId="" title="" projectID=""]
  <div id="dialog-justification" title="${title}" style="display:none"> 
    <div class="dialog-content"> 
      [@s.form action=action namespace="${namespace}" cssClass="pure-form"]
        [@textArea name="justification" i18nkey="saving.justification.project" required=true className="justification"/]
        [#if nameId != ""]
          <input name="${nameId}" type="hidden" value="-1" />
        [/#if]
        <input name="projectID" type="hidden" value="${projectID}" />
        <input type="hidden"  name="phaseID" value="${(actualPhase.id)!}"/>
        <!-- Allow form submission with keyboard without duplicating the dialog button -->
        <input type="submit" tabindex="-1" style="position:absolute; top:-1000px">
      [/@s.form]
    </div>  
  </div>
[/#macro]

[#macro confirmJustificationDeliverable action="" namespace="/" nameId="" title="" deliverableID=""]
  <div id="dialog-justification" title="${title}" style="display:none"> 
    <div class="dialog-content"> 
      [@s.form action=action namespace="${namespace}" cssClass="pure-form"]
        [@textArea name="justification" i18nkey="saving.justification.deliverable" required=true className="justification"/]
        [#if nameId != ""]
          <input name="${nameId}" type="hidden" value="-1" />
        [/#if]
        <input name="deliverableID" type="hidden" value="${deliverableID}" />
        <input type="hidden"  name="phaseID" value="${(actualPhase.id)!}"/>
        <!-- Allow form submission with keyboard without duplicating the dialog button -->
        <input type="submit" tabindex="-1" style="position:absolute; top:-1000px">
      [/@s.form]
    </div>  
  </div>
[/#macro]

[#macro rank name disabled=false editable=true]
  [#assign score][@s.property value="${name}"/][/#assign]
  <div class="rankingBlock ${changedField(name)}" style="text-align:center;">
    [#if editable]
    <fieldset class="rating">
    <input type="radio" id="star5" name="rating" value="5" /><label class = "full" for="star5" title="5 stars"></label>
    <input type="radio" id="star4half" name="rating" value="4.5" /><label class="half" for="star4half" title="4.5 stars"></label>
    <input type="radio" id="star4" name="rating" value="4" /><label class = "full" for="star4" title="4 stars"></label>
    <input type="radio" id="star3half" name="rating" value="3.5" /><label class="half" for="star3half" title="3.5 stars"></label>
    <input type="radio" id="star3" name="rating" value="3" /><label class = "full" for="star3" title="3 stars"></label>
    <input type="radio" id="star2half" name="rating" value="2.5" /><label class="half" for="star2half" title="2.5 stars"></label>
    <input type="radio" id="star2" name="rating" value="2" /><label class = "full" for="star2" title="2 stars"></label>
    <input type="radio" id="star1half" name="rating" value="1.5" /><label class="half" for="star1half" title="1.5 stars"></label>
    <input type="radio" id="star1" name="rating" value="1" /><label class = "full" for="star1" title="1 star"></label>
    <input type="radio" id="starhalf" name="rating" value="0.5" /><label class="half" for="starhalf" title="0.5 stars"></label>
    </fieldset>
    [#else]
      [#if score?has_content]Rate ${score}[#else]Not rated[/#if]
    [/#if]
  </div>
[/#macro]

[#macro advancedRank name stars=5 split=1 disabled=false editable=true]
  [#assign score][@s.property value="${name}"/][/#assign]
  <div class="rankingBlock ${changedField(name)}" style="text-align:center;">
    <span class="rankSplit" style="display:none">${split}</span>
    [#if editable]
      [#list 1..(stars*split) as star]
        <input class="hover-star [#if star_index = 0]required[/#if] [#if split > 1]{split:${split}}[/#if]" type="radio" name="${name}" value="${star_index+1}" [#if score?number == star_index+1]checked="checked"[/#if] [#if disabled]disabled="disabled"[/#if] title="${(star_index+1)/split}"/>
      [/#list]
      <div class="hover-test" style=""></div> 
      <div class="clearfix"></div>
    [#else]
      [#if score?has_content]Rate ${(score?number)/split}[#else]Not rated[/#if]
    [/#if]
  </div>
[/#macro]

[#macro yesNoInput name label="" disabled=false editable=true inverse=false value="" yesLabel="Yes" noLabel="No" cssClass="" neutral=false yesDisabled=false yesTitle=""]
  [#-- Determinar valor actual --]
  [#if value == ""]
    [#assign customValue][@s.property value="${name}"/][/#assign]
  [#else]
    [#assign customValue = value /]
  [/#if]

  [#-- Corrige markup_output si se genera por accidente --]
  [#assign customValue = (customValue?is_markup_output)?then(customValue?markup_string, customValue) /]

  <div class="onoffswitch ${changedField(name)} ${cssClass}">
    [#if label?has_content]
      <label for="${name}">[@s.text name=label /]</label>
    [/#if]

    [#if editable]
      <div class="button-wrap">
        [#if yesDisabled]
          [#-- Shown but not choosable: no yes-button-label, so page-wide handlers bound to it skip it --]
          <label class="button-label is-disabled" aria-disabled="true" [#if yesTitle?has_content]title="${yesTitle}"[/#if]>${yesLabel}</label>
        [#else]
          <label for="yes-button-${name}" class="yes-button-label button-label [#if neutral]neutral[/#if] [#if (customValue == "true")!false]radio-checked[/#if]">${yesLabel}</label>
        [/#if]
        <label for="no-button-${name}" class="no-button-label button-label [#if neutral]neutral[/#if] [#if (customValue == "false")!false]radio-checked[/#if]">${noLabel}</label>
        <input type="hidden" name="${name}" id="hasCoordinates-${name}" class="onoffswitch-radio" value="${(customValue)!-1}" />
      </div>
      [#if disabled]
        <input type="hidden" name="${name}" value="true" />
      [/#if]
    [#else]
      <p style="text-align:center; display:inline-block">
        [#if customValue == "true"]
          Yes
        [#elseif customValue == "false"]
          No
        [#else]
          Not selected
        [/#if]
      </p>
    [/#if]
  </div>
[/#macro]

[#macro yesNoInputDeliverable name label="" disabled=false editable=true inverse=false value="" yesLabel="Yes" noLabel="No" cssClass="" neutral=false]
  [#if value == ""]
    [#assign customValue][@s.property value="${name}"/][/#assign]
  [#else]
    [#assign customValue = value /]
  [/#if]

  [#assign customValue = (customValue?is_markup_output)?then(customValue?markup_string, customValue) /]

  <div class="feedback-flex-items"></div>
  <div class="onoffswitch fieldReference ${changedField(name)} ${cssClass}">
    [#if label?has_content]
      <label for="${name}">[@s.text name=label /]</label>
    [/#if]
    [#-- The redesigned deliverable form keeps the whole control in read-only, marked and inert --]
    [#local inertChoice = !editable && (deliverableFormRedesign)!false /]
    <div class="button-wrap radio-inline">  
      [#if editable || inertChoice]
        <input id="${name}-yes" class="radio-input yesInput" type="radio" name="${name}" value="true" [#if inertChoice || disabled]disabled[/#if]
               [#if (customValue == "true")!false]checked[/#if] />
        <label for="${name}-yes" class="${neutral?string('neutral','')} yes-button-label button-label value-true [#if (customValue == "true")!false]radio-checked[/#if]">${yesLabel}</label>

        <input id="${name}-no" class="radio-input noInput" type="radio" name="${name}" value="false" [#if inertChoice || disabled]disabled[/#if]
               [#if (customValue == "false")!false]checked[/#if] />
        <label for="${name}-no" class="${neutral?string('neutral','')} no-button-label button-label value-false [#if (customValue == "false")!false]radio-checked[/#if]">${noLabel}</label>
      [#else]
        <p style="text-align:center; display:inline-block">
          [#if customValue == "true"]
            Yes
          [#elseif customValue == "false"]
            No
          [#else]
            Not selected
          [/#if]
        </p>
      [/#if]
    </div>
  </div>

  <div class="commentNumberContainer">
    <div class="numberOfCommentsBubble"><p></p></div>
    <img src="${baseUrlCdn}/global/images/comment.png"
         class="qaComment"
         name="${name}"
         fieldID=""
         description="">
  </div>
[/#macro]

[#macro yesNoInputDeliverableParticipants name label="" disabled=false editable=true inverse=false value="" yesLabel="Yes" noLabel="No" cssClass="" neutral=false]
  [#local capacityEventType = ((deliverable.deliverableInfo?has_content) 
      && (deliverable.deliverableInfo.deliverableType?has_content) 
      && (deliverable.deliverableInfo.deliverableType.id?has_content) 
      && deliverable.deliverableInfo.deliverableType.id == 145)!false]

  [#if value == ""]
    [#assign customValue][@s.property value="${name}"/][/#assign]
  [#else]
    [#assign customValue = value /]
  [/#if]

  [#assign customValue = (customValue?is_markup_output)?then(customValue?markup_string, customValue) /]

  <div class="feedback-flex-items"></div>
  <div class="onoffswitch fieldReference ${changedField(name)} ${cssClass}">
    [#if label?has_content]
      <label for="${name}">[@s.text name=label /]</label>
    [/#if]
    [#-- The redesigned deliverable form keeps the whole control in read-only, marked and inert --]
    [#local inertChoice = !editable && (deliverableFormRedesign)!false /]
    <div class="button-wrap radio-inline">  
      [#if editable || inertChoice]
        <input id="${name}-yes" class="radio-input yesInput" type="radio" name="${name}" value="true" [#if inertChoice || disabled]disabled[/#if]
               [#if (customValue == "true")!false]checked[/#if] />
        <label for="${name}-yes" class="${neutral?string('neutral','')} yes-button-label button-label value-true [#if (customValue == "true")!false]radio-checked[/#if]">${yesLabel}</label>

        [#if capacityEventType]
          <input id="${name}-no" class="radio-input noInput" type="radio" name="${name}" value="false" [#if inertChoice || disabled]disabled[/#if]
                 [#if (customValue != "true")!false]checked[/#if] />
          <label class="button-label no-button-label-disabled">${noLabel}</label>
        [#else]
          <input id="${name}-no" class="radio-input noInput" type="radio" name="${name}" value="false" [#if inertChoice || disabled]disabled[/#if]
                 [#if (customValue != "true")!false]checked[/#if] />
          <label for="${name}-no" class="${neutral?string('neutral','')} no-button-label button-label value-false [#if (customValue != "true")!false]radio-checked[/#if]">${noLabel}</label>
        [/#if]
      [#else]
        <p style="text-align:center; display:inline-block">
          [#if customValue == "true"]
            Yes
          [#elseif customValue == "false"]
            No
          [#else]
            Not selected
          [/#if]
        </p>
      [/#if]
    </div>
  </div>

  <div class="commentNumberContainer">
    <div class="numberOfCommentsBubble"><p></p></div>
    <img src="${baseUrlCdn}/global/images/comment.png"
         class="qaComment"
         name="${name}"
         fieldID=""
         description="">
  </div>
[/#macro]

[#macro radioFlat id name i18nkey="" label="" disabled=false editable=true value="" checked=true cssClass="" cssClassContainer="" cssClassLabel="" canComment=true inline=true columns=0]
  [#if editable]
  <div class="feedback-flex-items radioFlat-flex"></div>
  <div class="fieldReference radioFlat [#if columns > 1]col-md-${columns}[/#if] ${inline?string('radio-inline', '')} ${cssClassContainer} ">
    [#-- disabled arrives as a boolean or, from the Likert macro, as "true" / "false" --]
    [#local isDisabled = (disabled?is_boolean)?then(disabled, (disabled?string == "true")) /]
    <input id="${id}" class="radio-input ${cssClass}" type="radio" name="${name}" value="${value}" [#if checked]checked[/#if] [#if isDisabled]disabled[/#if] />
    [#local labelValue][#if i18nkey?has_content][@s.text name=i18nkey /][#else]${label}[/#if][/#local]
    <label for="${id}" class="radio-label ${cssClassLabel}">
      [#-- Si labelValue es markup_output, convertirlo a texto plano --]
      [#local labelString = (labelValue?is_markup_output)?then(labelValue?markup_string, labelValue)]
      [#if labelString?contains(":")]
        [#local labelArray = labelString?split(":") /]
        <b>${labelArray[0]}</b>:${labelArray[1]}
      [#else]
        ${labelString}
      [/#if]
    </label>
  </div>
  [#if canComment]
    <div class="commentNumberContainer">
      <div class="numberOfCommentsBubble">
        <p></p>
      </div>
      <img src="${baseUrlCdn}/global/images/comment.png" class="qaComment" name="${name}" fieldID="" description="">
    </div>
  [/#if]
  [#elseif checked]
    <p>[#if i18nkey?has_content][@s.text name=i18nkey /][#else]${label}[/#if]</p>
  [/#if]
[/#macro]

[#macro likertScale id name label="" subLabelLeft="" subLabelRight="" i18nkey="" scaleNumber=5 disabled=false editable=true required=false value="" checked=true cssClass="" cssClassLabel="" inline=true]
  <div class="feedback-flex-items"></div>
  <div class="likertScale col-md-12 ${cssClass}">
    <label class="col-md-12 col-sm-12 col-xs-12">
      [@s.text name=label /][@req required=required && editable /]
    </label>
    <label class="col-md-5 col-sm-6 col-xs-6 text-left subLabel ${cssClassLabel}" style="padding: 0;">[@s.text name=subLabelLeft /]</label>
    <label class="col-md-5 col-sm-6 col-xs-6 text-right subLabel ${cssClassLabel}" style="padding: 0;">[@s.text name=subLabelRight /]</label>
    <div class="col-md-12">
      [#if editable]
        [#list 1..scaleNumber as i]
          [#local isChecked = (value?has_content && value == i)!false /]
          [#local widthComponent = (80/scaleNumber) /]
          <div class="[#if i == 1]text-left[#elseif i == scaleNumber]text-right[#else]text-center[/#if]" style="display: flex; justify-content: center; align-items: center; width:${widthComponent}%; float:left;">
            [@radioFlat id="${id}-${i}" name="${name}" i18nkey=i label=i disabled="${disabled?string}" editable=editable value="${i}" checked=isChecked canComment=false inline=true /]
          </div> 
        [/#list]
      [#else]
        [#--        <div class="col-md-4 " style="display: flex;">
          <span> Value selected:&nbsp;</span>
          [#if value?has_content]
            <span class="${cssClass}"><b>${value}</b></span>
          [#else]
            <span class="${cssClass}"><b>No provided</b></span>
          [/#if]
        </div>  --]
          [#list 1..scaleNumber as i]
            [#local isChecked = (value?has_content && value == i)!false /]
            <div class="col-md-1 text-center" style="display: flex; justify-content: center; align-items: center;">
              <div class="fieldReference radioFlat ${inline?string('radio-inline', '')}">
                <input id="${id}" class="radio-input ${cssClass}" type="radio" name="${name}" value="${i}" [#if isChecked]checked[/#if] disabled />
                <label for="${id}" class="radio-label disabled-label ${cssClassLabel}">
                  ${i}
                </label>
              </div>
            </div> 
          [/#list]
      [/#if]
      <div class="clearfix"></div>
    </div>
  </div>
[/#macro]

[#macro checkBoxFlat id name label="" help="" paramText="" helpIcon=true disabled=false editable=true value="" checked=true cssClass="" cssClassLabel="" columns=0 isLabelDB=false]
  <div class="inputsFlat [#if columns > 0]col-md-${columns}[/#if]">
    [#if editable]
    <input id="${id}" class="checkbox-input ${cssClass}" type="checkbox" name="${name}" value="${value}" [#if checked]checked=true[/#if] [#if disabled]readonly onclick="this.checked=!this.checked;"[/#if] />
    <label for="${id}" class="checkbox-label ${cssClassLabel}"> 
      [#-- Convertir markup_output a texto antes de usar ?contains --]
      [#local labelString = (label?is_markup_output)?then(label?markup_string, label)]

      [#if labelString?contains(":")]
        [#local labelArray = labelString?split(":") /]
        <b>[@s.text name=labelArray[0] /]</b>:[@s.text name=labelArray[1] /]
      [#else]
        [#if isLabelDB]
          ${labelString}
        [#else]
          [@s.text name=labelString /]
        [/#if]
      [/#if] 

      [#--  Help Text --]
      [@helpLabel name="${help}" paramText="${paramText}" showIcon=helpIcon editable=editable/]
    </label>
    [#elseif checked]
      <p>${label}</p>
    [/#if]
  </div>
[/#macro]

[#macro checkmark id name label="" i18nkey="" help="" paramText="" helpIcon=true disabled=false editable=true value="true" checked=true cssClass="" cssClassLabel="" centered=false]
  <label class="inputContainer ${cssClassLabel}"> 
    [#if editable]
      <input id="${id}" class="${cssClass}" type="checkbox" name="${name}" value="${value}" [#if checked]checked="checked"[/#if] >
      <span class="checkmark centered-${centered?string}"></span>
       [#if label?has_content || i18nkey?has_content]<label for="${id}" class="labelText ${cssClassLabel}">[#if i18nkey?has_content][@s.text name=i18nkey /][#else]${label}[/#if]</label>[/#if]
    [#else]
      <p class="checked-${checked?string}">
        [#if label?has_content || i18nkey?has_content ]<span class="${cssClassLabel}">[#if i18nkey?has_content][@s.text name=i18nkey /][#else]${label}[/#if]</span>[[/#if] 
      </p>
    [/#if]
  </label>
[/#macro]

[#macro fileUploadAjax fileDB name label="" dataUrl="" path="" required=false isEditable=true cssClass="" labelClass="" image=false imgUrl="" imgClass=""]
  [#assign hasFile = (fileDB.id??)!false /]
  <div class="fileUploadContainer ${cssClass}" >
    <label class="${labelClass}">[@customForm.text name=label readText=!isEditable /]: [@req required=required && isEditable /]</label>
    <input class="fileID" type="hidden" name="${name}" value="${(fileDB.id)!}" />
    [#if image]
    <div class="form-group">
      <img src="${baseUrlCdn}/global/images/${imgUrl}" class="${imgClass}" />
    </div>
    [/#if]
    [#-- Input File --]
    [#if isEditable]
      <div class="fileUpload" style="display:${hasFile?string('none','block')}"> <input class="upload" type="file" name="file" data-url="${dataUrl}"></div>
    [/#if]
    [#if !isEditable && !hasFile]
      <p>Not provided</p>
    [/#if]
    [#-- Uploaded File --]
    <p class="fileUploaded textMessage" style="display:${hasFile?string('block','none')}">
      [#if path?has_content]<a href="${path}/${(fileDB.fileName)!('fileNotFound')}" target="_blank">[/#if]
      <span class="glyphicon glyphicon-file"></span> <span class="contentResult">${(fileDB.fileName)!('No file name')}</span> 
      [#if path?has_content]</a>[/#if]
      [#if isEditable]<span class="removeIcon"> </span>[/#if]
    </p>
    [#-- Progress Bar --]
    <div class="progress" style="height: 5px; display: none;">
      <div class="progress-bar progress-bar-striped active" role="progressbar" aria-valuenow="0" aria-valuemin="0" aria-valuemax="100" style="width: 0%">
        <span class="sr-only"></span>
      </div>
    </div>
  </div>
[/#macro]

[#macro helpLabel name="" paramText="" showIcon=true isNote=false editable=true helpMore=false isNoteCss=""]
  [#local nameValue][@s.text name="${name}"][@s.param]${paramText}[/@s.param][/@s.text][/#local]
  [#--  Help Text --]
  [#if nameValue?has_content && editable]
    [#if showIcon]
      <img src="${baseUrlCdn}/global/images/icon-help2.png" title="${nameValue}" />
      <span class="hint" style="display:none" title="${nameValue}"> [HINT] </span>
    [#else]
      [#if isNote]
        [#local cssInfo = (isNoteCss?has_content)?string(isNoteCss,'note--2  note--2__margin-none col-md-12') /]
        <div class="${cssInfo}"><p>${nameValue}</p></div>
      [#else]
        <br /><i class="helpLabel" style="color: #5f5e5e;">${nameValue}</i>
      [/#if]
    [/#if]
  [/#if]
  [#if editable && helpMore]
    [@helpViewMore name="${name}" /]
  [/#if]
  <div class="commentNumberContainer">
    <div class="numberOfCommentsBubble">
      <p></p>
    </div>
    <img src="${baseUrlCdn}/global/images/comment.png" class="qaComment" name="${name}" fieldID="" description="">
  </div>
[/#macro]

[#function changedField name]
  [#if action.changedField(name)??]
    [#assign fieldObj = action.changedField(name)]
    [#return 'changedField changedFieldId-'+ (fieldObj.id)!]
  [/#if]
  [#return '']
[/#function]

[#macro elementsListComponent name elementType id="" elementList=[] label="" paramText="" help="" helpIcon=true listName="" keyFieldName="" displayFieldName="" maxLimit=0 indexLevel=1 required=true hasPrimary=false forceEditable=false onlyElementIDs=false i18nkey="" showTitle=true isFlex=false isNote=false isMainTitle=false orderById=false cssClass="" cssClassContainer="" hasInnerCheckbox=false argsInnerCheckbox={}]
  
  [#attempt]
    [#if orderById]
      [#local elementList = (elementList?sort_by("id"))![] /] 
    [#else]
      [#local elementList = (elementList)![] /] 
    [/#if]
  [#recover]
    [#local elementList = [] /] 
  [/#attempt]


  [#attempt]
    [#local list = ((listName?eval)?sort_by(displayFieldName))![] /]
  [#recover]
    [#-- If the sort_by failed with the specified field, try to sort by "name" instead --]
    [#attempt]
      [#local list = ((listName?eval)?sort_by("name"))![] /]
    [#recover]
      [#-- If both sorting attempts fail, just use the unsorted list --]
      [#local list = (listName?eval)![] /]
    [/#attempt]
  [/#attempt]

  [#-- Compose ID for the element --]
  
  [#local composedID = "${elementType}" /]
  [#if id?has_content]
    [#local composedID = "${elementType}-${id}" /]
  [/#if]
  <div class="feedback-flex-items"></div>
  <div class="fieldReference panel tertiary elementsListComponent  ${isFlex?then('panel--flex','')} ${cssClassContainer}" listname="${name}" style="position:relative">
    [#if showTitle]
      <div class="panel-head">
        <label for="" class="${isMainTitle?string('label--2','')}">[@s.text name=label /]:[@req required=required && (editable || forceEditable) /]
          [#--  Help Text --]
          [@helpLabel name="${help}" paramText="${paramText}" showIcon=helpIcon isNote=isNote editable=(editable || forceEditable)/]
        </label>
      </div>
    [#else]
      <div class="panel-head"></div>
    [/#if]
    <div class="panel-body" style="min-height: 30px;">
      <div class="loading listComponentLoading" style="display:none"></div>
      <ul class="list">
        [#if elementList?has_content]
          [#if hasPrimary]
            <label class="primary-label">
              [#if editable]Set as primary[#else]Primary[/#if]
            </label>
          [/#if]
          [#list elementList as item]
            [#if hasPrimary]
              [@listElementMacro name=name element=item type=elementType id=id index=item_index keyFieldName=keyFieldName displayFieldName=displayFieldName indexLevel=indexLevel hasPrimary=hasPrimary /]
            [#else]
              [#if hasInnerCheckbox]
                [@listElementMacroWithCheckbox name=name element=item type=elementType id=id index=item_index keyFieldName=keyFieldName displayFieldName=displayFieldName indexLevel=indexLevel argsInnerCheckbox=argsInnerCheckbox /]
              [#else]
                [@listElementMacro name=name element=item type=elementType id=id index=item_index keyFieldName=keyFieldName displayFieldName=displayFieldName indexLevel=indexLevel hasPrimary=hasPrimary /]
              [/#if]
            [/#if]
          [/#list]
        [/#if]
      </ul>
      [#-- The redesigned deliverable form: one boxed empty state, hidden by deliverableFormRedesign.js once a row exists --]
      [#if (editable || forceEditable) && (deliverableFormRedesign)!false]
        [#-- Inside this library `editable` is the action's, true in a closed phase too, so the read-only text is
             printed beside the edit one and deliverableForm.css shows the one that applies (.dlf.is-readonly). --]
        <p class="emptyText dlf-listEmpty"[#if elementList?has_content] hidden[/#if]><span class="dlf-listEmpty__edit">[@s.text name="project.deliverable.redesign.list.empty" /]</span><span class="dlf-listEmpty__ro">[@s.text name="project.deliverable.redesign.notProvided" /]</span></p>
      [/#if]
      [#if editable || forceEditable]
        <select name="" id="" class="setSelect2 maxLimit-${maxLimit} elementType-${composedID} indexLevel-${indexLevel} ${cssClass} [#if (hasPrimary)!false] primarySelect[/#if]">
          <option value="-1">[@s.text name="form.select.placeholder" /]</option>
          [#list list as item]
            <option value="${(item[keyFieldName])!}">${(item[displayFieldName])!'null'}</option>
          [/#list]
        </select>
      [#else]
        [#if !(elementList?has_content)][#if (deliverableFormRedesign)!false]<p class="dlf-roEmpty">[@s.text name="project.deliverable.redesign.notProvided" /]</p>[#else]<p class="font-italic"> No entries added yet.</p>[/#if][/#if]
      [/#if]
    </div>
    [#-- Element item Template --]
    [#if hasInnerCheckbox]
      <ul style="display:none">
        [@listElementMacroWithCheckbox name="${name}" element={} type=elementType id=id index=-1 indexLevel=indexLevel template=true isEditable=(editable || forceEditable) argsInnerCheckbox=argsInnerCheckbox /]
      </ul>
    [#else]
      <ul style="display:none">
        [@listElementMacro name="${name}" element={} type=elementType id=id index=-1 indexLevel=indexLevel template=true hasPrimary=hasPrimary onlyElementIDs=onlyElementIDs isEditable=(editable || forceEditable) /]
      </ul>
    [/#if]
    <input type="hidden" name="${name}[]"/>
  </div>
    <div class="commentNumberContainer">
    <div class="numberOfCommentsBubble">
      <p></p>
    </div>
    <img src="${baseUrlCdn}/global/images/comment.png" class="qaComment" name="${name}" fieldID="" description="">
  </div>
[/#macro]

[#macro listElementMacro element name type id="" index=-1 keyFieldName="id" displayFieldName="composedName" indexLevel=1 template=false onlyElementIDs=false isEditable=true]
[#attempt]
    [#local list = ((listName?eval)?sort_by(displayFieldName))![] /] 
    [#local valueCheck = (((checkName?eval)?eval)) /] 
  [#recover]
    [#local list = [] /] 
  [/#attempt]
  
  [#local composedID = "${elementType}" /]
  [#if id?has_content]
    [#local composedID = "${elementType}-${id}" /]
  [/#if]

  <div class="panel tertiary elementsListComponent" listname="${name}" style="position:relative">
    <div class="panel-head">
      <label for="">[@s.text name=label /]:[@req required=required && editable /]
        [#--  Help Text --]
        [@helpLabel name="${help}" paramText="${paramText}" showIcon=helpIcon editable=editable/]
      </label>
    </div>
    <div class="panel-body" style="min-height: 30px;">
      <div class="loading listComponentLoading" style="display:none"></div>
      <ul class="list">
        [#if elementList?has_content]
          [#list elementList as item][@listElementMacro name=name element=item type=elementType id=id index=item_index keyFieldName=keyFieldName displayFieldName=displayFieldName indexLevel=indexLevel /][/#list]
        [/#if]
      </ul>
      [#if editable]
        <select name="" id="" class="setSelect2 maxLimit-${maxLimit} elementType-${composedID} indexLevel-${indexLevel} primarySelectorField" >
          <option value="-1">[@s.text name="form.select.placeholder" /]</option>
          [#list list as item]
            <option value="${(item[keyFieldName])!}">${(item[displayFieldName])!'null'}</option>
          [/#list]
        </select>
      [#else]
        [#if !(elementList?has_content)][#if (deliverableFormRedesign)!false]<p class="dlf-roEmpty">[@s.text name="project.deliverable.redesign.notProvided" /]</p>[#else]<p class="font-italic"> No entries added yet.</p>[/#if][/#if]
      [/#if]
    </div>
    [#-- Element item Template --]
    <ul style="display:none">
      [@listElementMacro name="${name}" element={} type=elementType id=id index=-1 indexLevel=indexLevel template=true /]
    </ul>
    [#-- Select primary  field --]
    <div class="primarySelectorDisplayBox ${(checkName)}" style="min-height: 30px; margin-top: 10px; display:${(elementList?has_content)?string('block','none')}">
      <div class="panel-head">
        <label for="">${(((checkName?eval)?eval))} [@s.text name=labelPrimary /]:[@req required=required && editable /]
          [#--  Help Text --]
          [@helpLabel name="${help}" paramText="${paramText}" showIcon=helpIcon editable=editable/]
        </label>
      </div>
      <div class="panel-body" style="min-height: 30px;">
        <ul class="primaryRadio">
          [#if elementList?has_content]
            [#list elementList as item]
            <div class="radioFlat selectPrimary radioContentBox ID-${(item[elementType][keyFieldName])}" >
              <input id="primaryRadioButtonID${(checkName)}-${(item[elementType][keyFieldName])}" class="radio-input assesmentLevels primaryRadioButton option-${(item[elementType][keyFieldName])}" type="radio" name="${checkName}" value="${(item[elementType][keyFieldName])!'{0}'}" [#if (valueCheck == (item[elementType][keyFieldName]))!false] checked=true[/#if] />
              <label for="primaryRadioButtonID${(checkName)}-${(item[elementType][keyFieldName])}" class="radio-label">${(item[elementType][displayFieldName])!'{elementNameUndefined}'}</label>
            </div>
             [/#list]
          [/#if]  
        </ul>
      </div>
    </div>
  </div>
[/#macro]

[#macro primaryListComponent name  elementType checkName="" id="" elementList=[] label="" labelPrimary="" label="" paramText="" help="" helpIcon=true listName="" keyFieldName="" displayFieldName="" maxLimit=0 indexLevel=1 required=true checked=true ]
  [#attempt]
    [#local list = ((listName?eval)?sort_by(displayFieldName))![] /] 
    [#local valueCheck = (((checkName?eval)?eval)) /] 
  [#recover]
    [#local list = [] /] 
  [/#attempt]
  
  [#local composedID = "${elementType}" /]
  [#if id?has_content]
    [#local composedID = "${elementType}-${id}" /]
  [/#if]

  <div class="panel tertiary elementsListComponent" listname="${name}" style="position:relative">
    <div class="panel-head">
      <label for="">[@s.text name=label /]:[@req required=required && editable /]
        [#--  Help Text --]
        [@helpLabel name="${help}" paramText="${paramText}" showIcon=helpIcon editable=editable/]
      </label>
    </div>
    <div class="panel-body" style="min-height: 30px;">
      <div class="loading listComponentLoading" style="display:none"></div>
      <ul class="list">
        [#if elementList?has_content]
          [#list elementList as item][@listElementMacro name=name element=item type=elementType id=id index=item_index keyFieldName=keyFieldName displayFieldName=displayFieldName indexLevel=indexLevel /][/#list]
        [/#if]
      </ul>
      [#if editable]
        <select name="" id="" class="setSelect2 maxLimit-${maxLimit} elementType-${composedID} indexLevel-${indexLevel} primarySelectorField" >
          <option value="-1">[@s.text name="form.select.placeholder" /]</option>
          [#list list as item]
            <option value="${(item[keyFieldName])!}">${(item[displayFieldName])!'null'}</option>
          [/#list]
        </select>
      [#else]
        [#if !(elementList?has_content)][#if (deliverableFormRedesign)!false]<p class="dlf-roEmpty">[@s.text name="project.deliverable.redesign.notProvided" /]</p>[#else]<p class="font-italic"> No entries added yet.</p>[/#if][/#if]
      [/#if]
    </div>
    [#-- Element item Template --]
    <ul style="display:none">
      [@listElementMacro name="${name}" element={} type=elementType id=id index=-1 indexLevel=indexLevel template=true /]
    </ul>
    [#-- Select primary  field --]
    <div class="primarySelectorDisplayBox ${(checkName)}" style="min-height: 30px; margin-top: 10px; display:${(elementList?has_content)?string('block','none')}">
      <div class="panel-head">
        <label for="">${(((checkName?eval)?eval))} [@s.text name=labelPrimary /]:[@req required=required && editable /]
          [#--  Help Text --]
          [@helpLabel name="${help}" paramText="${paramText}" showIcon=helpIcon editable=editable/]
        </label>
      </div>
      <div class="panel-body" style="min-height: 30px;">
        <ul class="primaryRadio">
          [#if elementList?has_content]
            [#list elementList as item]
            <div class="radioFlat selectPrimary radioContentBox ID-${(item[elementType][keyFieldName])}" >
              <input id="primaryRadioButtonID${(checkName)}-${(item[elementType][keyFieldName])}" class="radio-input assesmentLevels primaryRadioButton option-${(item[elementType][keyFieldName])}" type="radio" name="${checkName}" value="${(item[elementType][keyFieldName])!'{0}'}" [#if (valueCheck == (item[elementType][keyFieldName]))!false] checked=true[/#if] />
              <label for="primaryRadioButtonID${(checkName)}-${(item[elementType][keyFieldName])}" class="radio-label">${(item[elementType][displayFieldName])!'{elementNameUndefined}'}</label>
            </div>
             [/#list]
          [/#if]  
        </ul>
      </div>
    </div>
  </div>
[/#macro]

[#macro listElementMacro element name type id="" index=-1 keyFieldName="id" displayFieldName="composedName" indexLevel=1 template=false hasPrimary=false isEditable=true onlyElementIDs=false]
  [#local customName = "${template?string('_TEMPLATE_', '')}${name}[${index}]"]
  [#local composedID = "${type}" /]
  [#if id?has_content]
    [#local composedID = "${type}-${id}" /]
  [/#if]
  [#if hasPrimary]
    [#attempt]
     [#if template]
      [#local primaryValue = false /]
     [#else]
      [#local primaryValue = "${customName}.primary"?eval!false /]
     [/#if]
    [#recover]
      [#local primaryValue = false /]
    [/#attempt]
    <li class="[#if template]relationElement-template[/#if] relationElement indexLevel-${indexLevel}">
      [#-- Remove button --]
      [#if editable]<div class="removeElement sm removeIcon removeElementType-${composedID}" title="Remove"></div>[/#if] 
          <div class="form-group row primary-list">
          <div class="col-md-1 primary-radio">
          [#if editable]
            [@radioFlat id="${customName}.primary" name="${customName}.primary" value="true" cssClassLabel="radio-label-yes in-radio-list" editable=editable checked=(primaryValue)!false/]
            [#else]
              [#if primaryValue==true]
                <span class="primary-element glyphicon glyphicon-ok-sign"></span>
              [/#if]
          [/#if]
          </div>
          <div class="col-md-1"></div>
          <div class="col-md-10">
          [#-- Hidden Inputs --]
          <input type="hidden" class="elementID" name="${customName}.id" value="${(element.id)!}" />
          <input type="hidden" class="elementRelationID" name="${customName}.${type}.id" value="${(element[type][keyFieldName])!}" />
          [#-- Title --]
          <span class="elementName">${(element[type][displayFieldName])!'{elementNameUndefined}'}</span>
          </div>
          </div>
      </li>  
  [#else]
  <li class="[#if template]relationElement-template[/#if] relationElement indexLevel-${indexLevel}">
    [#-- Hidden Inputs --]
    <input type="hidden" class="elementID" name="${customName}.id" value="${(element.id)!}" />
    <input type="hidden" class="elementRelationID" name="${customName}.${type}.id" value="${(element[type][keyFieldName])!}" />
    [#-- Remove button --]
    [#if isEditable]
    <div class="removeElement sm removeIcon removeElementType-${composedID}" title="Remove"></div>
    <div class="sortElement sm sortIcon sortElementType-${composedID}" title="Sort" style="display: none;"></div>
    [/#if] 
    [#-- Title --]
    <span class="elementName">${(element[type][displayFieldName])!'{elementNameUndefined}'}</span>
  </li>
  [/#if]
[/#macro]

[#macro listElementMacroWithCheckbox element name type id="" index=-1 keyFieldName="id" displayFieldName="composedName" template=false indexLevel=1 isEditable=true argsInnerCheckbox={} ]
  [#local customName = "${template?string('_TEMPLATE_', '')}${name}[${index}]"]
  [#local composedID = "${type}" /]
  [#if id?has_content]
    [#local composedID = "${type}-${id}" /]
  [/#if]

  [#local listCheckbox = (argsInnerCheckbox.listCheckbox)![] /] 
  [#local subtitleElement = argsInnerCheckbox.subtitleElement!'Element Selected' /]
  [#local subtitleCheckbox = argsInnerCheckbox.subtitleCheckbox!'Checkboxes Available' /]
  [#local customElementType = argsInnerCheckbox.elementType!"elementType" /]

  [#local displayName = '' /]
  [#if element[type]?has_content && element[type][displayFieldName]?has_content]
    [#local displayName = element[type][displayFieldName]!'' /]
  [#elseif element[type]?has_content]
    [#local displayName = element[type].name!'' /]
  [#else]
    [#local displayName = 'elementNameUndefined' /]
  [/#if]

  <li class="[#if template]relationElement-template[/#if] relationElement indexLevel-${indexLevel} col-md-12">
    [#-- Hidden Inputs --]
    <input type="hidden" class="elementID" name="${customName}.id" value="${(element.id)!}" />
    <input type="hidden" class="elementRelationID" name="${customName}.${type}.id" value="${(element[type][keyFieldName])!}" />
    [#-- Remove button --]
    [#if isEditable]
    <div class="removeElement sm removeIcon removeElementType-${composedID}" title="Remove"></div>
    <div class="sortElement sm sortIcon sortElementType-${composedID}" title="Sort" style="display: none;"></div>
    [/#if] 
    [#-- Title --]
    <span class="col-md-4 col-lg-4 col-xlg-5 col-xxlg-6">
      <strong>${(subtitleElement)}:</strong>
      <p class="elementName">${displayName}</p>
    </span>
    <span class="col-md-8 col-lg-8 col-xlg-7 col-xxlg-6">
    <p>${(element[type][customElementType])!}</p>
      [#if isEditable]
        [#if listCheckbox?has_content]
          <div class="checkbox-list">
            <strong class="col-md-12">${(subtitleCheckbox)}:</strong>
            [#list listCheckbox as checkbox]
              <div class="checkbox-list-item col-md-3">
                [#local checkboxName = (checkbox.name!checkbox.name)?lower_case /]
                [#local isChecked = element[checkboxName]!false /]
                [#-- Read-only page: the roles stay visible, marked and unchangeable --]
                [@checkBoxFlat id="${customName}.${checkboxName}" name="${customName}.${checkboxName}" label="${checkbox.name}" disabled=!((editable)!true) editable=true value="true" checked=isChecked cssClass="" cssClassLabel=""/]
              </div>
            [/#list]
        [/#if] 
      [#else]        
      [/#if]
  </li>
[/#macro]

[#macro helpViewMore name=""]
  [#local customName="${name}.more" /]
   <i class="helpLabel"><a id="helpViewMoreLink" class="btn-link viewMoreLinkclosed" data-toggle="collapse" data-target="#helpViewMoreBlock" aria-expanded="false" aria-controls="helpViewMoreBlock">
     [@s.text name="global.viewMore" /]
   </a></i>
   <div id="helpViewMoreBlock" class="collapse" aria-labelledby="helpViewMoreBlock" data-parent="#helpViewMoreLink">
      <i class="helpLabel">[@s.text name="${customName}" /]</i>
   </div>
[/#macro]

[#macro qaPopUp]
  <div id="qaPopup">
    <div class="closeComment"></div>
    <br>
    [@customForm.textArea name="Comment on" required=false className="limitWords-100" editable=editable /]
    <div class="commentCheckContainer">
      <div class="commentContainer">
        <div class="commentTitle"></div>
        <p class="commentReadonly"></p>
      </div>
      <div class="checkContainer">
        <img src="${baseUrlCdn}/global/images/agree.png" class="agreeComment" title="Agree">
        <img src="${baseUrlCdn}/global/images/disagree.png" class="disagreeComment" title="Disagree">
        <img src="${baseUrlCdn}/global/images/question.png" class="clarificationComment" title="Clarification needed">
      </div>
    </div>
    <div class="replyContainer">
      <br>
      [@customForm.textArea name="Reply" required=false className="limitWords-100" editable=editable /]
      <div class="replyTextContainer">
        <div class="replyTitle"></div>
        <p class="replyReadonly"></p>
        <div style="position: absolute; bottom: 50px !important; right: 0;"><div class="deleteReplyBtn qaOptions glyphicon glyphicon-trash" style="display: none;" ></div></div>
      </div>
      <div id="sendReplyContainer" class="sendCommentContainer"><img src="${baseUrlCdn}/global/images/send.png" class="sendComment" title="Send"></div>
    </div>  
    <br>
    <div id="sendCommentContainer" class="sendCommentContainer"><img src="${baseUrlCdn}/global/images/send.png" class="sendComment" title="Send"></div>
    <div class="optionsContainer">
      <img id="agreeCommentBtn" src="${baseUrlCdn}/global/images/agree.png" class="qaOptions" title="Agree">
      <img id="disagreeCommentBtn" src="${baseUrlCdn}/global/images/disagree.png" class="qaOptions" title="Disagree">
      <img id="clarificationCommentBtn" src="${baseUrlCdn}/global/images/question.png" class="qaOptions" title="Clarification needed">
      <img id="replyCommentBtn" src="${baseUrlCdn}/global/images/auto-reply.png" class="qaOptions" title="Reply">
    </div>
  </div>
[/#macro]

[#macro multiInput name element index=-1 template=false class="" placeholder="" field="link"]
  [#local customName = "${template?string('_TEMPLATE_', '')}${name}[${index}]"]
  <div id="multiInput${class?has_content?string('-${class}', '')}-${(template?string('template', ''))}" class="multiInput form-group grayBox ${class}">
    <input type="hidden" name="${customName}.id" value="${(element.id)!}" />
    <span class="pull-left" style="width:4%"><strong><span class="indexTag">${index + 1}</span>.</strong></span>
    <span class="pull-left" style="width:90%">[@customForm.input name="${customName}.${field}" placeholder="${placeholder}" showTitle=false i18nkey="" className="" editable=editable value="${element.link!}" /]</span>
    [#if editable]<div class="removeElement sm removeIcon removeLink ${class}" title="Remove"></div>[/#if]
    <div class="clearfix"></div>
  </div>
[/#macro]

[#macro references name element index=-1 template=false class=""]
  [#local customName = "${template?string('_TEMPLATE_', '')}${name}[${index}]"]
  <div id="multiInput${class?has_content?string('-${class}', '')}-${(template?string('template', ''))}" class="multiInput form-group grayBox ${class}">
    <input type="hidden" name="${customName}.id" value="${(element.id)!}" />
    <span class="pull-left" style="width:4%"><strong><span class="indexTag">${index + 1}</span>.</strong></span>
    <span class="pull-left" style="width:42%">[@customForm.input name="${customName}.reference" placeholder="expectedStudy.reference.placeholder" showTitle=false i18nkey="" className="" editable=editable required=(!action.isPlanningPhase()) /]</span>
    <span class="pull-left" style="width:42%; margin-left: 10px">[@customForm.input name="${customName}.link" placeholder="global.webSiteLink.placeholder" showTitle=false i18nkey="" className="" editable=editable required=(!action.isPlanningPhase()) /]</span>
    [#if element.externalAuthor??]
      <span class="pull-left" style="width:0%; margin-left: 2%">[@customForm.checkBoxFlat id="${customName}.externalAuthor" name="${customName}.externalAuthor" value="true" editable=editable  checked="${element.externalAuthor?string}"?boolean /]</span>
    [#else]
    <span class="pull-left" style="width:0%; margin-left: 2%">[@customForm.checkBoxFlat id="${customName}.externalAuthor" name="${customName}.externalAuthor" value="true" editable=editable  checked="false"?boolean /]</span>
    [/#if]
    
    [#if editable]<div class="removeElement sm removeIcon removeLink ${class}" title="Remove"></div>[/#if]
    <div class="clearfix"></div>
  </div>
[/#macro]

[#macro evidence name element index=-1 template=false class="" isDeliverable=true editable=true ]
  [#local customName = "${template?string('_TEMPLATE_', '')}${name}[${index}]"]
  <div id="evidences${class?has_content?string('-${class}', '')}-${(template?string('template', ''))}" class="evidences form-group grayBox ${class}" data-reference="${class}">
    <input type="hidden" name="${customName}.id" value="${(element.id)!}" />

    [#local evidenceByDeliverable = (element.evidenceByDeliverable)! /]
    [#local labelName = isDeliverable?then("projectInnovations.evidence.evidenceByDeliverable","projectInnovations.evidence.evidenceByInnovation") /]

    [#local blockYesName = "block-yes-${class}_${index}" /]
    [#local blockNoName = "block-no-${class}_${index}" /]

    [#local isGender = (element.gender?has_content && element.gender?c == "true") /]
    [#local isClimateChange = (element.climateChange?has_content && element.climateChange?c == "true") /]
    [#local isNutrition = (element.nutrition?has_content && element.nutrition?c == "true") /]
    [#local isEnvironmental = (element.environmental?has_content && element.environmental?c == "true") /]
    [#local isPoverty = (element.poverty?has_content && element.poverty?c == "true") /]
    [#local isInnovationReadiness = (element.innovationReadiness?has_content && element.innovationReadiness?c == "true") /]


    [#if editable]
      [#-- A2-2613 redesign: the evidence number, then its source as a segmented control (the radios keep their names
           and classes: projectInnovations.js reindexes them) --]
      <div class="evidence__head">
        <span class="evidence__n" aria-hidden="true"></span>
        <label for="${customName}.reference" class="sr-only">[@s.text name="projectInnovations.evidence.title" /]</label>
        <div class="inf-segmented evidence__source" role="radiogroup" aria-label="[@s.text name="projectInnovations.evidence.title" /]">
          <div class="col-md-4">
            [@customForm.radioFlat id="${customName}.evidenceByDeliverable.true" name="${customName}.evidenceByDeliverable" i18nkey=labelName value="true" checked=((element.evidenceByDeliverable??) && (evidenceByDeliverable)) cssClass="radioType-${class}[${index}]" editable=true /]
          </div>
          <div class="col-md-4">
            [@customForm.radioFlat id="${customName}.evidenceByDeliverable.false" name="${customName}.evidenceByDeliverable" i18nkey="projectInnovations.evidence.evidenceByLink" value="false" checked=((element.evidenceByDeliverable??) && (!evidenceByDeliverable)) cssClass="radioType-${class}_${index}" editable=true /]
          </div>
        </div>
      </div>
      
      [#if isDeliverable]
        <div class="evidenceByDeliverable col-md-12 ${blockYesName}" style="display:${((element.evidenceByDeliverable??) && (evidenceByDeliverable))?then('block','none')}">
          [@customForm.select name="${customName}.deliverable.id" i18nkey="projectInnovations.evidence.deliverable" editable=true required=true listName="deliverableList" keyFieldName="id" displayFieldName="InnovationsComposedName" className="evidence evidenceDeliverable${class}" /]
        </div>
      [#else]
        <div class="evidenceByInnovation col-md-12 ${blockYesName}" style="display:${((element.evidenceByDeliverable??) && (evidenceByDeliverable))?then('block','none')}">
          [@customForm.select name="${customName}.innovation.id" i18nkey="projectInnovations.evidence.innovation" editable=true required=true listName="innovationList" keyFieldName="id" displayFieldName="InnovationsComposedName" className="evidence evidenceInnovation${class}" /]
        </div>
      [/#if]
      [#-- A2-2613 redesign: Evidence/Reference | URL, then Evidence type: Category | Sub-category, in two columns.
           .evidenceType holds both selects: projectInnovations.js loads the sub-categories of the chosen category. --]
      <div class="evidenceByLink col-md-12 ${blockNoName}" style="display:${(((element.evidenceByDeliverable??) && (!evidenceByDeliverable)))?then('block','none')}">
        <div class="evidence__grid evidenceType">
          <div class="evidence__field">
            <span class="evidence__label">[@s.text name="projectInnovations.redesign.evidence.reference" /][@customForm.req required=true /]</span>
            [@customForm.input name="${customName}.reference" placeholder="" showTitle=false i18nkey=""  editable=editable required=true /]
          </div>
          <div class="evidence__field">
            <span class="evidence__label">[@s.text name="projectInnovations.redesign.evidence.url" /][@customForm.req required=true /]</span>
            [@customForm.input name="${customName}.link" placeholder="projectInnovations.redesign.evidence.urlPlaceholder" showTitle=false i18nkey="" editable=editable required=true /]
          </div>
          <div class="evidence__field">
            <span class="evidence__label">[@s.text name="projectInnovations.redesign.evidence.category" /][@customForm.req required=true /]</span>
            [@customForm.select name="${customName}.deliverableType.deliverableCategory.id" label="projectInnovations.evidence.category" showTitle=false editable=true required=true listName="deliverableTypeParent" keyFieldName="id" displayFieldName="name" className=" form-control input-sm typeSelect" /]
          </div>
          <div class="evidence__field">
            <span class="evidence__label">[@s.text name="projectInnovations.evidence.subCategory" /][@customForm.req required=true /]</span>
            [@customForm.select name="${customName}.deliverableType.id" label="projectInnovations.evidence.subCategory" showTitle=false editable=true required=true listName="deliverableSubTypes" keyFieldName="id" displayFieldName="name" className=" form-control input-sm subTypeSelect" /]
          </div>
        </div>
      </div>

      <div class="col-md-12">
        <label class="col-md-12" style="margin-top: 15px;">
          [@s.text name="projectInnovations.evidence.impactAreaTagInstruction" /][@customForm.req required=true /]
        </label>
        <div class="col-md-12">
          <div style="width: 11% !important;" class="col-md-2">
            [@customForm.checkBoxFlat id="${customName}.gender" name="${customName}.gender" label="projectInnovations.evidence.gender" value="true" checked=isGender editable=true /]
          </div>
          <div class="col-md-2">
            [@customForm.checkBoxFlat id="${customName}.climateChange" name="${customName}.climateChange" label="projectInnovations.evidence.climateChange" value="true" checked=isClimateChange editable=true /]
          </div>
          <div style="width: 12% !important;" class="col-md-2">
            [@customForm.checkBoxFlat id="${customName}.nutrition" name="${customName}.nutrition" label="projectInnovations.evidence.nutrition" value="true" checked=isNutrition editable=true /]
          </div>
          <div style="width: 16% !important;" class="col-md-2">
            [@customForm.checkBoxFlat id="${customName}.environmental" name="${customName}.environmental" label="projectInnovations.evidence.environmental" value="true" checked=isEnvironmental editable=true /]
          </div>
          <div style="width: 11% !important;" class="col-md-2">
            [@customForm.checkBoxFlat id="${customName}.poverty" name="${customName}.poverty" label="projectInnovations.evidence.poverty" value="true" checked=isPoverty editable=true /]
          </div>
          <div style="width: 23% !important;" class="col-md-2">
            [@customForm.checkBoxFlat id="${customName}.innovationReadiness" name="${customName}.innovationReadiness" label="projectInnovations.evidence.innovationReadiness" value="true" checked=isInnovationReadiness editable=true /]
          </div>
        </div>
      </div>
      
      <div class="form-group">
        [@customForm.textArea name="${customName}.evidenceSource"  i18nkey="projectInnovations.evidence.provideEvidence" placeholder="" className="limitWords-80" isNote=true helpIcon=false required=false editable=editable isMainTitle=false isWidthFull=true /]         
      </div>
    [#else]
      [#-- Read-only (A2-2613 redesign): the evidence number and its source, then label / value rows --]
      [#local notProvided][@s.text name="projectInnovations.redesign.notProvided" /][/#local]
      <div class="evidence__head">
        <span class="evidence__n" aria-hidden="true"></span>
        <span class="evidence__roSource">[#if evidenceByDeliverable][@s.text name=isDeliverable?then("projectInnovations.redesign.ro.sourceDeliverable", "projectInnovations.redesign.ro.sourceInnovation") /][#else][@s.text name="projectInnovations.redesign.ro.sourceLink" /][/#if]</span>
      </div>
      <dl class="inf-ro">
        [#if evidenceByDeliverable]
          [#local evidenceName = isDeliverable?then((element.deliverable.composedName)!"", (element.innovation.composedName)!"") /]
          <div class="inf-ro__row">
            <dt>[@s.text name=isDeliverable?then("projectInnovations.redesign.ro.deliverable", "projectInnovations.redesign.ro.innovation") /]</dt>
            <dd>[#if evidenceName?has_content]${evidenceName}[#else]<span class="inf-ro__empty">${notProvided}</span>[/#if]</dd>
          </div>
        [#else]
          <div class="inf-ro__row">
            <dt>[@s.text name="projectInnovations.redesign.evidence.reference" /]</dt>
            <dd>[#if (element.reference)?has_content]${element.reference}[#else]<span class="inf-ro__empty">${notProvided}</span>[/#if]</dd>
          </div>
          <div class="inf-ro__row">
            <dt>[@s.text name="projectInnovations.redesign.evidence.url" /]</dt>
            <dd>[#if (element.link)?has_content]<a href="${element.link}" target="_blank" rel="noopener" class="inf-ro__link">${element.link}</a>[#else]<span class="inf-ro__empty">${notProvided}</span>[/#if]</dd>
          </div>
          <div class="inf-ro__row">
            <dt>[@s.text name="projectInnovations.redesign.ro.evidenceType" /]</dt>
            <dd>[#if (element.deliverableType.name)?has_content]${(element.deliverableType.deliverableCategory.name)!}[#if (element.deliverableType.deliverableCategory.name)?has_content] / [/#if]${element.deliverableType.name}[#else]<span class="inf-ro__empty">${notProvided}</span>[/#if]</dd>
          </div>
        [/#if]
        <div class="inf-ro__row">
          <dt>[@s.text name="projectInnovations.redesign.ro.tags" /]</dt>
          <dd>
            [#if isGender || isClimateChange || isNutrition || isEnvironmental || isPoverty || isInnovationReadiness]
              <span class="inf-ro__chips">
                [#if isGender]<span class="inf-vc__value">[@s.text name="projectInnovations.evidence.gender" /]</span>[/#if]
                [#if isClimateChange]<span class="inf-vc__value">[@s.text name="projectInnovations.evidence.climateChange" /]</span>[/#if]
                [#if isNutrition]<span class="inf-vc__value">[@s.text name="projectInnovations.evidence.nutrition" /]</span>[/#if]
                [#if isEnvironmental]<span class="inf-vc__value">[@s.text name="projectInnovations.evidence.environmental" /]</span>[/#if]
                [#if isPoverty]<span class="inf-vc__value">[@s.text name="projectInnovations.evidence.poverty" /]</span>[/#if]
                [#if isInnovationReadiness]<span class="inf-vc__value">[@s.text name="projectInnovations.evidence.innovationReadiness" /]</span>[/#if]
              </span>
            [#else]<span class="inf-ro__empty">${notProvided}</span>[/#if]
          </dd>
        </div>
        <div class="inf-ro__row">
          <dt>[@s.text name="projectInnovations.redesign.ro.details" /]</dt>
          <dd>[#if (element.evidenceSource)?has_content]${element.evidenceSource}[#else]<span class="inf-ro__empty">${notProvided}</span>[/#if]</dd>
        </div>
      </dl>
    [/#if]

    [#if editable]<div class="removeElement sm removeIcon removeButtonReference${class}" title="Remove"></div>[/#if]
    <div class="clearfix"></div>

  </div>
    
[/#macro]

[#macro labelText name text="" helpText="" required=false isMainTitle=false isNote=false showIcon=false twoPoints=true className="" classNameLabel="" isNoteCss="" ]
  <div class="feedback-flex-items col-md-12 ${className}">
    <label for="${name}" class="${isMainTitle?string('label--2','')} ${classNameLabel}">[@s.text name=text /]${twoPoints?then(':','')}[@req required=required /] [@helpLabel name="${helpText}" isNote=isNote showIcon=showIcon isNoteCss=isNoteCss /]</label>
    <div class="commentNumberContainer">
      <div class="numberOfCommentsBubble">
        <p></p>
      </div>
      <img src="${baseUrlCdn}/global/images/comment.png" class="qaComment" name="${name}" fieldID="" description="">
    </div>
  </div>
[/#macro]

[#macro textAreaReferences name editable value="-NULL" i18nkey="" disabled=false required=false errorfield="" help="" helpIcon=true  fieldEmptyText="form.values.fieldEmpty" showTitle=true display=true className="-NULL" labelClass="" paramText="" readOnly=false editable=true placeholder="" allowTextEditor=false powbInclude=false oldReference=true isNote=false isMainTitle=false]
  <div class="textArea ${changedField(name)}" [#if !display]style="display: none;"[/#if]> 
    [#assign customName = (i18nkey?has_content)?string(i18nkey, name)]
    [#assign customLabel = (!editable)?string(customName + ".readText", customName)]
    [#-- Get Custom Value --]
    [#assign customValue][#if value=="-NULL"][@s.property value="${name?string}"/][#else]${value}[/#if][/#assign]
    [#if showTitle]
      <label for="${name}" class="${editable?string('editable', 'readOnly')} ${labelClass} [#if powbInclude]powb-label[/#if] ${isMainTitle?string('label--2','')}"> [@s.text name=customLabel][@s.param]${paramText}[/@s.param][/@s.text]:[@req required=required && editable /]
        [#--  Help Text --]
        [@helpLabel name="${help}" paramText="${paramText}" showIcon=helpIcon editable=editable isNote=isNote /]
        [#if powbInclude]
          <span class="powb-doc badge pull-right" title="[@s.text name="powb.includedField.title" /]">[@s.text name="powb.includedField" /] <span class="glyphicon glyphicon-save-file"></span></span>
        [/#if]
      </label>
    [/#if]
    [#if errorfield==""][@s.fielderror cssClass="fieldError" fieldName="${name}"/][#else][@s.fielderror cssClass="fieldError" fieldName="${errorfield}"/][/#if]
    [#if editable]
      [#if oldReference]
        <textarea rows="4" name="${name}" id="${name}" [#if readOnly] readonly="readonly"[/#if] [#if disabled]disabled="disabled"[/#if]  class="[#if className != "-NULL"]${className}[/#if] form-control input-sm ${required?string('required','optional')} [#if allowTextEditor]allowTextEditor[/#if]" placeholder="[@s.text name=placeholder /]" />${customValue}</textarea>
      [/#if] 
    [/#if] 
  </div>
  <div class="commentNumberContainer">
    <div class="numberOfCommentsBubble">
      <p></p>
    </div>
    <img src="${baseUrlCdn}/global/images/comment.png" class="qaComment" name="${name}" fieldID="" description="">
  </div>
[/#macro]

[#macro qaPopUpMultiple fields="" name="" index=-1 canLeaveComments=false template=false]
  [#local customName = "${template?string('TEMPLATE', '')}${name}[${index}]"]
  <div class="containerQaPopup" id="containerQaPopup-${customName}">  
    <div class="headerQaPopup">
      <div id="titleQaPopup" class="titleQaPopup"></div>
      <div class="closeComment" name="${name}" title="Close comments" ><img src="${baseUrlCdn}/global/images/icon_remove_v2.png"></div>
      
    </div>
    <div id="qaPopup-${customName}" class="qaPopup" style="display:none">
      <div class="closeComment" name="${name}"></div>
      <br>
      [#if fields?has_content]
        [#list fields as field]
          [@qaCommentReplyBlock name=name index=field_index canLeaveComments=canLeaveComments/]
        [/#list]
      [#else]
        [@qaCommentReplyBlock name=name canLeaveComments=canLeaveComments/]
      [/#if]
    </div>
    [#local isFeedbackNewCommentFieldActive = action.hasSpecificities('feedback_new_comment_field_active')!false /]
    <div class="containerLeftComment">
      [#-- A reviewer who can leave comments writes one even when the form itself is read-only --]
      [@customForm.textArea name="New comment" required=false className="limitWords-100" editable=(editable || canLeaveComments) showTitle=showTitle placeholder="Leave new comment" disabled=(!isFeedbackNewCommentFieldActive) /]
      <div class="sendCommentContainer" name="${name}"><img src="${baseUrlCdn}/global/images/send.png" class="sendComment" title="Send"></div>
      <div class="sendCommentContainerLoad" name="${name}"><img src="${baseUrlCdn}/global/images/cargando.gif" class="sendComment" title="Sending"></div>
      <div class="containerCommentNotAvailable" style="display: ${(isFeedbackNewCommentFieldActive)?then('none','flex')}; align-items: center;">
        <span class="glyphicon glyphicon-exclamation-sign" style="margin-right: 12px;"></span>
        <p class="commentNotAvailable" style="margin: 0;">According to the process phase, it is not possible to add new comments.</p>
      </div>
    </div>
  </div>
[/#macro]

[#macro qaCommentReplyBlock name="" index=0 canLeaveComments=false]
  [#if index == 0]
    [#local showTitle = true]
  [#else]
    [#local showTitle = false]
  [/#if]

  [#-- #local, not #assign: an #assign changed `editable` for every later macro of this file, so a read-only form drew
       its references (and other fields read after this block) as editable inputs --]
  [#if editable == false]
    [#local editable = canLeaveComments??]
  [/#if]

  <div id="qaCommentReply-${name}[${index}]" class="qaCommentReplyBlock" index="${index}"  style="position:relative">
    <!--  [@customForm.textArea name="New comment" required=false className="limitWords-100" editable=editable showTitle=showTitle /]  -->
    <div class="commentCheckContainer">
      <div class="commentContainer">
        <div class="commentTitle">
          <p class="commentTitleText"></p>
          <p class="commentTitleDate"></p>
        </div>
        <p class="commentReadonly"></p> 
        [#if action.hasSpecificities('highlight_comments_active') ]
          <img src="${baseUrlCdn}/global/images/tracking.png" class="track_icon" title="Track your comment">
        [/#if]
        <textarea class="editCommentReadonly form-control" rows="2" cols="50" style="display:none"></textarea>
        <div class="containerReactionComment" style="display:none">
            <hr />
          <p class="reactionComment"></p>
        </div>
      </div>
      <div class="deleteCommentBtnContainer" title="Delete comment"><div class="deleteCommentBtn qaOptions glyphicon glyphicon-trash" ></div></div>
      <div style="position: absolute; top: 0px !important; right: -2.5px;"><img class="goBackCommentBtn qaOptions" src="${baseUrlCdn}/global/images/go-back.png" title="Go back" style="width: 26px !important;"/></div>
    </div>

        [#-- Replies --]
    <div class="repliesContainer"></div>

    [#-- Reply textarea --]
    <div class="replyTextAreaContainer">
      <p class="replyWarningMessage" style="display: none;">Please write a comment before saving your feedback.</p>
      [@customForm.textArea name="Reply" required=false className="limitWords-100" editable=editable placeholder="A comment is needed to change the status" /]
      <div class="replyTextAreaContainerOptions">
        <div><img class="goBackReplyContainer" src="${baseUrlCdn}/global/images/cancel-reply.png" title="Go back" style="width: 20px !important; cursor: pointer;"/></div>
        <div class="sendReplyContainer" commentId="" style="width: 20px !important; height: 20px !important;"><img src="${baseUrlCdn}/global/images/send.png" class="sendComment" title="Send" style="width: 10px !important;"></div>
      </div>
    </div>

    [#-- Options --]
    <!--  <div class="sendCommentContainer"><img src="${baseUrlCdn}/global/images/send.png" class="sendComment" title="Send"></div>  -->
    <div class="buttonsContainer">
      <div class="optionsContainer">
        <img class="editCommentBtn qaOptionsComment" title="Edit comment" src="${baseUrlCdn}/global/images/icon_edit.png">
        <img class="dismissCommentBtn qaOptionsComment" title="Dismiss comment" src="${baseUrlCdn}/global/images/remove.png">
        <img class="correctCommentBtn qaOptionsComment" title="Admit comment" src="${baseUrlCdn}/global/images/correct.png">
        
        <div class="containerSentCommentBtn" title="Send"><img class="sentCommentBtn" src="${baseUrlCdn}/global/images/send.png"></div>
        <img class="agreeCommentBtn qaOptions" width="20px" commentId="" src="${baseUrlCdn}/global/images/agree_v2.png" title="Agree">
        <img class="disagreeCommentBtn qaOptions" width="20px" commentId="" src="${baseUrlCdn}/global/images/disagree_v2.png" title="Disagree">
        [#if action.hasSpecificities('feedback_clarification_needed_active') ]
        <img class="clarificationCommentBtn qaOptions" width="20px" commentId="" src="${baseUrlCdn}/global/images/question_v2.png" title="Clarification needed">
        [/#if]
        <img class="replyCommentBtn qaOptions" commentId="" src="${baseUrlCdn}/global/images/auto-reply.png" title="Reply">
      </div>
      <!--  <div class="addCommentContainer" index="${index}" title="Clarification needed"><img src="${baseUrlCdn}/global/images/comment.png" class="addCommentBlock" title="Add comment"></div>  -->
    </div>
      
    [#-- Template for reply --]
    [@customForm.qaCommentClarificationBlock /]
  </div>
[/#macro]

[#macro qaCommentClarificationBlock]
  <div class="_TEMPLATE_replyContainer" replyId="">
    <div class="_TEMPLATE_replyTextContainer">
      <div class="_TEMPLATE_replyTitle">
        <p class="_TEMPLATE_replyTitleText"></p>
        <p class="_TEMPLATE_replyTitleDate"></p>
      </div>
      <p class="replyReadonly"></p>
      <div class="deleteCommentBtnContainer" style="right: 0;"><div class="deleteReplyBtn qaOptions glyphicon glyphicon-trash" style="display: none;"></div></div>
      <div style="position: absolute; top: 0px !important; right: -30px;"><img class="goBackReplyBtn qaOptions" src="${baseUrlCdn}/global/images/cancel-reply.png" title="Go back" style="width: 26px !important;"/></div>
    </div>
    <div class="sendReplyContainer" commentId=""><img src="${baseUrlCdn}/global/images/send.png" class="sendComment" title="Send"></div>
  </div>
[/#macro]

[#macro selectableCheckToCheckboxMacro element name="" className="" fieldName="" keyFieldName="" label="" listName=""  isPrimaryLever=false hasInnerCheckbox=true listNameInnerCheckbox="" subtitleInnerCheckbox="" for="" classReferenceInnerCheckbox="" class="" required=true editable=true isRadioButton=true isDirectInfo=false ]
  [#local customName = "${name}"]

  [#if listName?has_content]
    <div class="form-group selectableCheckToCheckboxMacro radioToCheckbox ${isPrimaryLever?then('containerPrimaryLever','')} ${className}">
      [@labelText name="${for}" text=label helpText="" required=(required && editable) showIcon=false className="margin-buttom-10 margin-top-10" /]
      <input type="hidden" name="${customName}.${fieldName}.isPrimary" value="${isPrimaryLever?c}" />
      [#list listName as radioItem]

        [#if radioItem.description?has_content]
          [#local radioItemName = "${radioItem.name}: ${radioItem.description}" /]
        [#else]
          [#local radioItemName = "${radioItem.name}" /]
        [/#if]
      
        [#local isChecked = false]

        [#if element?has_content && element[fieldName]?has_content ]

          [#if isRadioButton && element[fieldName].id?has_content]
            [#if element[fieldName].id == radioItem.id]
              [#local isChecked = true /]
            [/#if]
          [#else]
            [#list element[fieldName] as radioItemChecked]
              [#if radioItemChecked.id == radioItem.id]
                [#local isChecked = true /]
                [#break /]
              [/#if]
            [/#list]
          [/#if]
        [/#if]

        <div class="containerRadioToCheckbox ${(radioItem.name == 'Other')?then('containerRadioToCheckbox--other','')}">
          [#if isRadioButton]
            [#local baseName = "${customName}.${fieldName}" /]
            [@customForm.radioFlat id="radioCheckDisplay_${fieldName}_${radioItem.id}" name="${customName}.${fieldName}.id" value="${radioItem.id}" i18nkey="${radioItemName}" editable=editable checked=isChecked cssClassLabel="innerCheckboxLabel" /]
          [#else]
            [#local baseName = "${customName}.${fieldName}[${radioItem_index}]" /]
            [@customForm.checkBoxFlat id="radioCheckDisplay_${fieldName}_${radioItem.id}" name="${customName}.${fieldName}[${radioItem_index}].id" value="${radioItem.id}" label="${radioItemName}" editable=editable checked=isChecked cssClassLabel="innerCheckboxLabel" /]
          [/#if]


          [#if radioItem.name == 'Other']
            <div class="form-group inputOther"> 
              [#if isPrimaryLever]
                [@input name="${customName}.${fieldName}.leverComments" placeholder="Other" editable=editable showTitle=false /]
              [#else]
                [#local indexWithInformation = 0]
                [#list element.allianceLevers as levers]
                  [#if levers.leverComments?has_content]
                    [#local indexWithInformation = levers_index /]
                    [#break /]
                  [/#if]
                [/#list]
                [@input name="${customName}.${fieldName}[${indexWithInformation}].leverComments" placeholder="Other" editable=editable showTitle=false /]
              [/#if]
            </div> 
          [#else]
            <div class="form-group" id="innerCheckbox" data-radioButton="${radioItem.id}" style="display:${isChecked?string('block','none')}" >
                [#if isPrimaryLever]
                  [#attempt]
                  <!--CONTROL LIST: alliances levers outcomes -->
                    [#local listPrimary = radioItem.allianceLeverOutcomes![] /]
                  [#recover]
                    [#local listPrimary = [] /] 
                  [/#attempt]
                  
                  <div class="form-group" style="padding-left: 20px;">
                    <label for="" class="radio-label"><b>[@s.text name="study.allianceAligment.linkToLevers.options.text.strategicOutcome" /]</b>[@req required=true /]</label>
                    [#list listPrimary as primaryItem]

                      [#local checkedPrimary = false]

                      [#if isChecked]
                        [#local customNameInnerName = "${baseName}.leverOutcomes[${primaryItem_index}].id"]
                        [#local customIdInner = "innerCheckDisplay${fieldName}_outcome_${primaryItem_index}"]
                      [#else]
                        [#local customNameInnerName = "_TEMPLATE_${baseName}.leverOutcomes[${primaryItem_index}].id"]
                        [#local customIdInner= "_TEMPLATE_innerCheckDisplay${fieldName}_outcome_${primaryItem_index}"]
                      [/#if]

                      [#if element?has_content && element.allianceLever?has_content && element.allianceLever.leverOutcomes?has_content]
                        [#list element.allianceLever.leverOutcomes as primaryChecked]
                          [#if primaryChecked.id == primaryItem.id]
                            [#local checkedPrimary = true /]
                            [#break /]
                          [/#if]
                        [/#list]
                      [/#if]

                      [@customForm.checkBoxFlat value="${primaryItem.id}" name=customNameInnerName id=customIdInner label="${primaryItem.description}" editable=editable checked=checkedPrimary /]
                    [/#list]
                  </div>
                [/#if]

                [#if hasInnerCheckbox]
                  <div class="form-group" style="padding-left: 20px;">
                    [#attempt]
                      [#local listInnerContent = radioItem[listNameInnerCheckbox]![] /]
                    [#recover]
                      [#local listInnerContent = [] /] 
                    [/#attempt]

                    [#-- iterate throught the innerContent list --]
                    [#if listInnerContent?has_content]
                      [#if subtitleInnerCheckbox?has_content]
                        <label for="" class="radio-label"><b>[@s.text name=subtitleInnerCheckbox /]</b>[@req required=true /]</label>
                      [/#if]
                      [#list listInnerContent as innerItem]
                        [#local isCheckedInner = false]

                        [#local innerInformartion = isDirectInfo?then(innerItem,innerItem[classReferenceInnerCheckbox]) /]
                        [#-- Set Name and Id for inner content --]
                        [#if isChecked]
                          [#local customNameInnerName = "${baseName}.${keyFieldName}[${innerItem_index}].id" /]
                          [#local customIdInner = "innerCheckDisplay${fieldName}_${radioItem_index}_${keyFieldName}_${innerItem_index}"]
                        [#else]
                          [#local customNameInnerName = "_TEMPLATE_${baseName}.${keyFieldName}[${innerItem_index}].id" /]
                          [#local customIdInner = "_TEMPLATE_innerCheckDisplay${fieldName}_${radioItem_index}_${keyFieldName}_${innerItem_index}"]
                        [/#if]

                        [#-- Validate if inner checkbox are selected --]
                        [#if element?has_content && element[fieldName]?has_content]
                            [#if isRadioButton]
                              [#--  --]
                              [#local innerMultiChecked = element[fieldName][keyFieldName]![] /]
                              [#if innerMultiChecked?has_content]
                                [#list innerMultiChecked as innerChecked]
                                  [#if innerChecked?has_content && innerChecked.id?has_content]
                                    [#if (innerChecked.id == innerInformartion.id) && (isChecked)]
                                      [#local isCheckedInner = true /]
                                    [/#if]
                                  [/#if]
                                [/#list]
                              [/#if]
                            [#else]
                              [#if element[fieldName]?has_content]
                                [#list element[fieldName] as innerChecked]
                                  [#if innerChecked?has_content && innerChecked[keyFieldName]?has_content]
                                    [#list innerChecked[keyFieldName] as innerItemChecked]
                                      [#if innerItemChecked?has_content && innerItemChecked.id?has_content]
                                        [#if (innerItemChecked.id == innerInformartion.id) && (isChecked) && (innerChecked.id == radioItem.id)]
                                          [#local isCheckedInner = true /]
                                        [/#if]
                                      [/#if]
                                    [/#list]
                                  [/#if]
                                [/#list]
                              [/#if]
                            [/#if]
                        [/#if]

                        [#-- label displayed --]
                        [#if innerInformartion.code? has_content]
                          [#local labelInnerCheckbox = "${innerInformartion.code} ${innerInformartion.name}" /]
                        [#else]
                          [#local labelInnerCheckbox = innerInformartion.name /]
                        [/#if]

                        [@customForm.checkBoxFlat value="${innerInformartion.id}" name=customNameInnerName id=customIdInner label=labelInnerCheckbox editable=editable checked=false  checked=isCheckedInner /]
                      [/#list]
                    [/#if]
                  </div>
                [/#if]
            </div>
          [/#if]
        </div>
      [/#list]

    </div>
  [/#if]
  
[/#macro]
