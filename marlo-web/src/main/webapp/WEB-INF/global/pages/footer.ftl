[#ftl]
    <!-- The errorTag is DEPRECIATED right now it's not being use -->
    <!-- <span id="test" class="errorTag glyphicon glyphicon-info-sign" style="display:none;"> </span>-->
    <!-- ${actionName} Content end-->
    [#-- Closes #pageContent, opened by header.ftl. --]
    </div>
    [#if !(avoidFooter!false)]
    <footer class="footer">
      <div class="container">
        [#-- Importing footer information --]
        [#include "/WEB-INF/global/pages/footer-info.ftl" /]
      </div>
    </footer>
    [/#if]

    [#compress]
    [#-- Importing JavaScript files --]
    [#if globalLibs??]
      [#list globalLibs as libraryName][@components.js_imports libraryName=libraryName/][/#list]
    [/#if]
    
    [#-- Importing JavaScript files --]
    [#if pageLibs??]
      [#list pageLibs as libraryName][@components.js_imports libraryName=libraryName/][/#list]
    [/#if]
    
    [#-- Importing JavaScript constants --]
    [#include "/WEB-INF/global/pages/javascript-constants.ftl" /]
    
    [#-- Importing Tawk.to Widget configuration --]
    [#include "/WEB-INF/global/pages/tawkto-widget.ftl" /]
    [#if action.hasSpecificities('button_guide_active') ]
      [#include "/WEB-INF/global/pages/guide-button.ftl" /]
    [/#if]
    [#if baseUrl = "http://marlodev.ciat.cgiar.org"]
      <!-- Hotjar Tracking Code for http://marlodev.ciat.cgiar.org/ -->
      <script>
          (function(h,o,t,j,a,r){
              h.hj=h.hj||function(){(h.hj.q=h.hj.q||[]).push(arguments)};
              h._hjSettings={hjid:303261,hjsv:5};
              a=o.getElementsByTagName('head')[0];
              r=o.createElement('script');r.async=1;
              r.src=t+h._hjSettings.hjid+j+h._hjSettings.hjsv;
              a.appendChild(r);
          })(window,document,'//static.hotjar.com/c/hotjar-','.js?sv=');
      </script>
    [/#if]
    
    [#-- Global Javascript --]
    <script type="text/javascript" src="${baseUrlCdn}/global/js/utils.js?20260928" ></script>
    <script type="text/javascript" src="${baseUrlCdn}/global/js/global.js?20261201" ></script>
    [#if logged]
      [#-- Pusher app --]
      <script type="text/javascript" src="${baseUrlCdn}/global/js/pusher-app.js?20261112" ></script>
      [#-- Session timeout warning --]
      <script type="text/javascript" src="${baseUrlCdn}/global/js/sessionTimeout.js?20261202" ></script>
    [/#if]
    [#-- import the custom JS and CSS --]
    [#if customJS??][#list customJS as js]<script src="${js}"></script>[/#list][/#if]

    [#if moduleJS??]
      [#list moduleJS as jsFile]
        <script type="module" src="${jsFile}"></script>
      [/#list]
    [/#if]
    
    [#-- Changes on Save --]
    <script type="text/javascript" src="${baseUrlCdn}/global/js/changes.js?20220105" ></script>

    [#-- HellDots comment overlay: authenticated users, non-production only --]
    [#if ((currentUser??)!false) && !config.production]
      <div id="helldots-config"
           data-user-id="${currentUser.id?c}"
           data-user-name="${(currentUser.composedName)!'Unknown'}"
           data-base-url="${baseUrl}"></div>
      <script defer src="${baseUrlCdn}/global/js/vendor/helldots-0.10.0.umd.min.js"></script>
      <script defer src="${baseUrlCdn}/global/js/helldots-init.js?20260824"></script>
    [/#if]

    [/#compress]
    
    
    
    [#if !config.production && config.debug]
      <div id="debugPanel" class="ui-widget-content hidden-print">
        <div id="accordion">
          <h3>Debug Panel</h3>
          <div>
            <ul class="list-unstyled">
              <li><strong>canEdit:</strong> ${canEdit?string}</li>
              <li><strong>Editable:</strong> ${editable?string}</li>
              <li><strong>currentSectionString:</strong> ${(currentSectionString)!}</li>
              <li><strong>canEditPhase:</strong> ${canEditPhase?string}</li>
            </ul> 
          </div>
          <h3>Form outputs</h3>
          <div>
            <div class="getSerializeForm">
          </div> 
        </div> 
      </div>
    [/#if]
  </body>
</html>