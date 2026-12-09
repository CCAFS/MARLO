[#ftl]
<script type="text/javascript">
  var currentPlanningYear, currentReportingYear;
  var formBefore;
  var justificationLimitWords = 100;
  var errorMessages = [];
  var hashScroll = true;
  var forceChange = false;
  
  var TURNSTILE_SITE_KEY = "${(config.turnstileSiteKey)!}";
  var PUSHER_KEY = "${config.pushApiKey}";
  
  var MIN_DATE = '2000-01-01';
  var MAX_DATE = '2031-12-31';
  
  var actionName = "${actionName}";
  var production = ${config.production?string};
  var baseURL = "${baseUrl}";
  var baseUrl = "${baseUrl}";
  var baseUrlMedia = "${baseUrlMedia}";
  var baseCdnUrl = "${baseUrlCdn}";
  var debugMode = ${config.debug?string};
  var editable = ${editable?string};
  var canEdit = ${canEdit?string};
  var draft = ${draft?string};
  var autoSaveActive =  ${(((autoSaveActive)!true) && ((currentUser.autoSave)!false) && editable)?string};
  [#-- The AJAX save script intercepts the save only where the success result is ajaxAwareRedirect (BaseAction) --]
  var ajaxSaveEnabled = ${((action.ajaxSaveEnabled)!false)?string};
  var currentCrpID=${(crpID)!'-1'};
  var currentCrpSession='${(crpSession)!'-1'}';
  var currentCycleYear = ${(currentCycleYear)!1999};
  var reportingActive= ${((reportingActive)!false)?string};
  var upKeepActive= ${((upKeepActive)!false)?string};
  var projectPreSetting= ${((project.projectInfo.projectEditLeader)!false)?string('0','1')};
  var currentUserName = "${(currentUser.composedCompleteName)!}";
  var userLogged = ${((logged)!false)?string};
  var phaseID = "${(actualPhase.id)!''?js_string}";

  
  var currentCenterID=${(centerID)!'-1'};
  var centerSession="${(centerSession)!}";
  
  var centerGlobalUnit = ${((centerGlobalUnit)!false)?string};

  var sessionTimeoutMs = ${(sessionTimeoutMs)!7200000};

  var i18nSessionExpiring = "${((getText('session.timeout.title'))!'')?js_string}";
  var i18nSessionExpireMessage = "${((getText('session.timeout.message'))!'')?js_string}";
  var i18nSessionUnsavedChanges = "${((getText('session.timeout.unsavedChanges'))!'')?js_string}";
  var i18nLogout = "${((getText('session.timeout.logout'))!'')?js_string}";
  var i18nExtendSession = "${((getText('session.timeout.extendSession'))!'')?js_string}";

</script>
