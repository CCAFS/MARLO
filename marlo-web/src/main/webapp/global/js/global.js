/** * Handle jQuery plugin naming conflict between jQuery UI and Bootstrap ** */
$.widget.bridge('uibutton', $.ui.button);
$.widget.bridge('uitooltip', $.ui.tooltip);

// Global Vars
var yesnoEvent;
var isProgress;
var notyDefaultOptions = {
  text: '',
  layout: 'bottomRight',
  type: 'error',
  theme: 'relax',
  timeout: 6000,
  progressBar: true,
  animation: {
    open: 'animated bounceInRight',
    close: 'animated bounceOutRight'
  },
  closeWith: [
    'click'
  ]
};


/**
 * Global javascript must be here.
 */
$(document).ready(function () {

  // Sanitize form inputs before submission
  $('form').on('submit', function(e) {
    // Sanitize text inputs and textareas
    $('input[type="text"], textarea').sanitizeInputs();
    return true;
  });

  
  showHelpText();
  // isProgressActive.do answers 403 without a session user, so pages without one skip it
  if (userLogged) {
    validatePhase().then(function(isProgress){
      showNotificationMessages();
    }).catch(function(error){});
  }

  // Set elementsListComponent
  setElementsListComponent();

  // Changes detected
  $('p.changesDetected strong').text($('.changedField').length);

  // Help text in each section
  $('.scrollup').click(function () {
    $("html, body").animate({
      scrollTop: 0
    }, 600);
    return false;
  });
  setViewMore();
  setViewMoreCollapse();
  $('.viewMore').on("click", expandViewMoreBlock);
  $('.viewMoreCollapse').on("click", expandViewMoreBlockCollapse);

  // View More link button
  $('#helpViewMoreLink').on("click", expandViewMoreLink);

  $('.primarySelect').on("change", function () {
    $($(this).parents('.panel-body')).find(".radio-input").each(function (i, e) {
      if ($(this).parents('.panel-body').find('.list').find('li').size() == 1) {
        $(e).attr('checked', true);
      }
    });
  });

  // View More link button
  $('.in-radio-list').on("click", function () {
    $list = $(this).parents('.list');
    $($list).find(".radio-input").each(function (i, e) {
      // console.log(e.value);
      $(e).val('false');
      $(e).removeAttr('checked')
      // var option =
      //     $("#regionSelect").find(
      //         "option[value='" + $(e).find("input.rId").val() + "-" + $(e).find("input.regionScope").val() + "']");
      // option.prop('disabled', true);
    });

    $(this).parents('.radioFlat').find('.radio-input').val('true');

    $(this).parents('.radioFlat').find('.radio-input').attr('checked');
  });

  $(".removeHelp").on("click", function () {
    $(this).parent().parent().fadeOut(function () {
      $(this).remove();
    });
  });

  // Save Button click (Loading state)
  $('button[name=save]').on('click', function (e) {
    $('.container_page_load').show();
    if ($(this).hasClass('disabled')) {
      e.preventDefault();
      return;
    }
    // Validate if there ia a justification
    var justification = $("form:first").find("textarea.justification");
    if (justification.exists() && justification.val().trim().length == 0) {
      e.preventDefault();
      return;
    }

    // Turn save button in saving button
    turnSavingStateOn(this);

    // Cancel Auto Save
    autoSaveActive = false;

  });

  // Yes / No Event
  $('input.onoffswitch-radio').on('change', function (e) {
    // yesnoEvent($(this));
  });

  // hash url animation
  if (window.location.hash) {
    if ($(window.location.hash).exists() && hashScroll) {
      $('html, body').animate({
        scrollTop: $(window.location.hash).offset().top - 110
      }, 1500);
    }
  }

  // Main Menu always visible. The bar is pinned by `position: sticky` on
  // #mainMenu (marlo-redesign.css), so this only toggles the pinned shadow:
  // there is no scroll threshold to measure, which is what used to go stale
  // whenever the header above the bar changed height after ready().
  // The old `.loginPage` guard is dropped — that class is never rendered, so
  // the bar already stuck on the login page too.
  if ($('#mainMenu').exists()) {
    var $mainMenu = $('#mainMenu');
    var syncMainMenuStuck = function () {
      $mainMenu.toggleClass('is-stuck', $(window).scrollTop() > 0);
    };
    $(window).on('scroll.mainMenu', syncMainMenuStuck);
    syncMainMenuStuck();
  }

  // Phase tag visible
  if ($('#phaseTag').exists()) {
    var phaseTagPos = $('#timelineScroll').parent().position().top + 20;

    $('#phaseTag').find('span').css({
      right: $(document).width() - ($('.phaseTag').offset().left + $('.phaseTag').width())
    });

    $(window).scroll(function () {
      if ($(window).scrollTop() >= phaseTagPos) {
        $('#phaseTag span').fadeIn();
      } else {
        $('#phaseTag span').hide();
      }
    });
  }

  // Function that set the interface buttons always visible
  var $buttons = $('.buttons');
  if ($buttons.exists()) {
    var menuOffset = function () {
      return $(document).height() - ($buttons.offset().top + $buttons.height());
    }
    // Set the initial position
    $buttons.find('.buttons-content').css({
      right: $(document).width() - ($buttons.offset().left + $buttons.width())
    });
    
    // Update position when window is resized
    $(window).on('resize', function() {
      $buttons.find('.buttons-content').css({
      right: $(document).width() - ($buttons.offset().left + $buttons.width())
      });
    });

    setTimeout(function () {
      setFixedElement($(window).scrollBottom() >= menuOffset());
    }, 500);

    $(document).on('updateComponent', function () {
      setFixedElement($(window).scrollBottom() >= menuOffset());
    });

    $(window).scroll(function () {
      setFixedElement($(window).scrollBottom() >= menuOffset());
    });
  }

  function setFixedElement(isFixed) {
    if (isFixed) {
      $buttons.find('.buttons-content').addClass('positionFixedBot animated flipInX');
    } else {
      $buttons.find('.buttons-content').removeClass('positionFixedBot animated flipInX');
    }
  }
  
  function validatePhase() {
    return new Promise(function(resolve, reject) {
      // Ajax
      $.ajax({
        url: baseURL + '/isProgressActive.do',   
        success: function(data) {
          isProgress = data.status.isProgress;
          resolve();
        },
        error: function(xhr, status, error) {
          reject(error);
        }
      });
    });
  }

  // Animate help text
  function showHelpText() {
    $('.helpMessage').addClass('animated flipInX');
    $('.helpMessage').show();
  }

  function showNotificationMessages() {
    var messageSelector = $('#generalMessages').find("#message");

    let [$clustersSubmitted,$clustersWithInfo,$clusterWithInfoAndSubmitted] = getInformationFromAllClusterTrainnes(); 

    var remainingPending = $(`input[name="deliverable.deliverableInfo.remainingPending"]`).val();
    // VALIDATE IF IS ERROR O SUCCES CLASS
    if ($(messageSelector).hasClass("success")) {
      // SUCCESS MESSAGE
      if (messageSelector.length == 1 && messageSelector.html().split(":")[0] === "message") {
        var message = $(messageSelector).html().split(":")[1];
        message+=alertAdminForChangingStatusWithTrainess();

        var messageType = "success";
        notifyErrorMessage(messageType, message);
      } else if (messageSelector.length == 1 && messageSelector.html().split(":")[0] === "draft") {
        // DRAFT MESSAGE
        var message = $(messageSelector).html().split(":")[1];
        var messageType = "success";
        notifyErrorMessage(messageType, message);
      } else if (messageSelector.length >= 1 && messageSelector.html().split(":")[0] != "message" && ($clusterWithInfoAndSubmitted.length > 0)) {
        // SHOW CLUSTER SUBMITTED BASED ON THE DISABLED INPUT

        var message = "";

        const $stringClusterSubmit = $clusterWithInfoAndSubmitted.reduce((prev,curr) => prev +$(curr).find("p[issubmit]").attr("name")+",","");
        const stringFixed = $stringClusterSubmit.substring(0, $stringClusterSubmit.length - 1);
        message += "The Information was correctly saved. <br> ";
        message += "It seems that the following cluster(s) were submitted: <b>"+stringFixed+ "</b>. We suggest the following actions so you can save the information correctly: <br> ";
        message += "<ul style='padding-left: 32px;'>";
        message += "<li>Contact cluster(s) leader to unsubmit them and update the information. </li> ";
        message += "</ul> ";
        
        var messageType = "warning";
        notifyErrorMessage(messageType, message);
      } else if(messageSelector.length >= 1 && messageSelector.html().split(":")[0] != "message" && remainingPending == "true") {

        var message = "";
        var messageType = "warning";

        let sumRemaining = 0;
        var remainingAfrican = $(".remainingAfrican").html() || "0";
        var remainingTrainees = $(".remainingTrainees").html() || "0";
        var remainingFemales = $(".remainingFemales").html() || "0";
        var remainingYouth = $(".remainingYouth").html() || "0";

        sumRemaining = parseInt(remainingAfrican) + parseInt(remainingTrainees) + parseInt(remainingFemales) + parseInt(remainingYouth);

        if (sumRemaining < 0) {
          message += "The Information was correctly saved. <br> ";
          message += "It seems that the information for the <b>Remaining participants/trainees information</b> is inconsistence (value must be zero). We suggest to correct the information to avoid inconsistences in the system. ";
          message += "You could also contact the cluster(s) leader to verificate the information. ";
        } else {
          // $clusterSubmitted does not exist, do something else
          message += "The Information was correctly saved. <br> ";
          message += "It seems that the information for the <b>Remaining participants/trainees information</b> is incompleted. We suggest to fill the information to avoid inconsistences in the system.";
          message += "You could also contact the cluster(s) leader to verificate the information. ";
        }

        notifyErrorMessage(messageType, message);

      } else if (messageSelector.length >= 1 && messageSelector.html().split(":")[0] != "message") {
        // WARNING MESSAGE
        var message = ""
        var messageType = "warning";

        message += "The Information was correctly saved. <br> ";
        message += "Please keep in mind that the fields highlighted below are missing or incorrect.";
        message += alertAdminForChangingStatusWithTrainess();
        
        notifyErrorMessage(messageType, message);
      }
    } else if ($(messageSelector).hasClass("error")) {
      // ERROR MESSAGE
      var message = $(messageSelector).html();
      var messageType = "error";
      notifyErrorMessage(messageType, message);
    }

  }

  function notifyErrorMessage(messageType, message) {
    var containerAlert = document.getElementsByClassName("globalContainerAlert")
    var containerLine = document.getElementsByClassName("globalContainerLine")
    var containerIcon = document.getElementsByClassName("globalContainerIcon")
    var iconAlert = document.getElementById("iconAlert")
    var messages = document.getElementsByClassName("messages")
    var element = $('.messages');

    switch (messageType) {
      case "success":
        $(element).find('.alertText').html(message);
        $(iconAlert).attr("src", baseURL + '/global/images/icon-done.png');
        $(containerAlert).addClass("alertColorBackgroundSucces");
        $(containerLine).addClass("alertColorSucces");
        $(containerIcon).addClass("alertColorSucces");
        $(messages).removeClass("displayNone");
        break;
      case "warning":
        $(element).find('.alertText').html(message);
        $(iconAlert).attr("src", baseURL + '/global/images/icon-alert.png');
        $(containerAlert).addClass("alertColorBackgroundWarning");
        $(containerLine).addClass("alertColorWarning");
        $(containerIcon).addClass("alertColorWarning");
        $(messages).removeClass("displayNone");
        break;
      case "error":
        //Declaraciones ejecutadas cuando el resultado de expresión coincide con valorN
        break;
    }


    // $('#generalMessages').noty({
    //     theme: 'relax',
    //     layout: 'top',
    //     theme: 'relax', // or 'relax'
    //     type: messageType,
    //     text: message, // can be html or string
    //     dismissQueue: true, // If you want to use
    //     // queue feature set
    //     // this true
    //     animation: {
    //         open: 'animated flipInX', // Animate.css
    //         // class names
    //         close: 'animated flipInX' // Animate.css
    //     // class names
    //     },
    //     timeout: 10000, // delay for closing event.
    //     // Set false for sticky
    //     // notifications
    //     force: false, // adds notification to the
    //     // beginning of queue when set
    //     // to true
    //     modal: false,
    //     maxVisible: 5, // you can set max visible
    //     // notification for dismissQueue
    //     // true option,
    //     killer: false, // for close all notifications
    //     // before show
    //     closeWith: [
    //       'click'
    //     ]

    // });
  }


  /**
   * Alerts the admin when changing the status with trainees.
   * 
   * This condition MUST only be used in the deliverables component.
   * This function checks if the user is an admin and if certain conditions are met,
   * it generates a message to alert the admin about the potential impact of changing the status.
   * 
   * @returns {string} - A message to alert the admin or an empty string if no alert is needed.
   */
  function alertAdminForChangingStatusWithTrainess() {
    const isAdmin = (document.getElementById("adminRole") !== null) ? document.getElementById("adminRole").value:  "false";
    
    //WARNING: This condition is created to avoid error with the system in components different to deliverables like OICR or innovations
    if(isAdmin === "false"){
      return "";
    }

    $statuses = $('select.status') || null;
    const statusValue = $statuses.val() || null;


    let message = "";

    let [ $clustersSubmitted, $clustersWithInfo] = getInformationFromAllClusterTrainnes();  

    if(isAdmin === "true"){
      if((isStatusCancelled(statusValue) || isStatusExtended(statusValue)) && ($clustersSubmitted.length > 0 || $clustersWithInfo.length > 0)){
        message = "<br>";
        message += "The status has been changed to <b>"+$statuses.find('option:selected').text()+"</b>. <br> ";
        message += "Attention, Admin User, please proceed with caution as altering the status may impact the information shared among the Trainees.";
      }
    }
    
    return message;
  }

  function getInformationFromAllClusterTrainnes() {
    var $clustersInformation = $(`div[clusteridparticipant]`);

    var $clustersSubmitted = $clustersInformation.filter((index, ele) => $(ele).find("p[issubmit]").attr("issubmit") === "true").get();

    var $clustersWithInfo = $clustersInformation.filter((index, ele) => $(ele).find("input").val() > 0).get();
    
    var $clusterWithInfoAndSubmitted = $clustersInformation.filter((index, ele) => $(ele).find("input").val() > 0 && $(ele).find("p[issubmit]").attr("issubmit") === "true").get();

    return [ $clustersSubmitted, $clustersWithInfo, $clusterWithInfoAndSubmitted];

  }

  /* Tooltips with JQuery UI */
  $(this).tooltip({
    track: true,
    content: function () {
      return $(this).attr('title');
    },
    position: {
      my: "left+15 center",
      at: "right center"
    }
  });

  /* ADD TITLE TOOLTIP TO ALL REQUIRED SIGN */
  $(".requiredTag").attr('title', 'This is a required field');

  yesnoEvent = function (target) {

  }

  /**
   * Tick Box functions
   */
  var $tickBoxWp = $('.tickBox-wrapper input[type=checkbox]');

  $tickBoxWp.on('change', toggleInputs);
  $tickBoxWp.each(function () {
    var $toggle = $(this).closest('.tickBox-wrapper').find('.tickBox-toggle');
    if ($(this).is(':checked')) {
      $toggle.show();
    } else {
      $toggle.hide();
    }
  });

  function toggleInputs(e) {
    $(this).parent().parent().parent().find('.tickBox-toggle').slideToggle($(e.target).is(':checked'));
  }

  // History log pop up
  $('.button-history').on('click', function () {

    $('#log-history').dialog({
      modal: true,
      maxWidth: 500,
      closeText: "",
      width: '70%',
      buttons: {
        Cancel: function () {
          $(this).dialog("close");
        }
      }
    });

  });

  // Datatables language
  if ($.fn.dataTable) {
    $.extend(true, $.fn.dataTable.defaults, {
      "language": {
        "infoFiltered": "(filtered from a total of _MAX_ entries)"
      }
    });
  }

  // Cancel button
  $('#cancelButton').on('click', function () {
    $('button[name="cancel"]').trigger('click');
  });

  // Set autogrow
  $("textarea[id!='justification']").autoGrow();

  $('form .allowTextEditor').setTrumbowyg();

  $('.decodeHTML').each(function (i, e) {
    $(this).html($(this).text());
  });

  // Accessible enter click when button is focus
  $("input[type='submit']").keyup(function (event) {
    if (event.keyCode === 13) {
      $(this).click();
    }
  });

  // Remove concurrency block
  $('.removeConcurrenceBlock').on('click', function (e) {
    e.preventDefault();
    $('#concurrenceBlock').fadeOut();
  });

  //hide page load
  $('.container_page_load').hide();

  $('.button-save').on("click", openLoadPage);
  $(".deliverableId a").on("click", openLoadPage);
  $("tbody .left a").on("click", openLoadPage);
	
  /* ===== User dropdown by click (avatar + caret) ===== */
  (function initUserMenuToggle() {
    var $userInfo = $('#userInfo');
    if (!$userInfo.length) {
      return;
    }

    var $toggle = $userInfo.find('.userToggle');
    var $menu = $('#userInfo-drop');
    var $focusableItems = $menu.find('a, button, [tabindex]:not([tabindex="-1"])');

    if (!$toggle.length || !$menu.length) {
      return;
    }

    $toggle.off('.userMenu');
    $menu.off('.userMenu');
    $(document).off('.userMenu');
    $(window).off('.userMenu');

    function openMenu() {
      $userInfo.addClass('open');
      $toggle.attr('aria-expanded', 'true');
      $menu.attr('aria-hidden', 'false').show();
    }

    function closeMenu() {
      $userInfo.removeClass('open');
      $toggle.attr('aria-expanded', 'false');
      $menu.attr('aria-hidden', 'true').hide();
    }

    function toggleMenu() {
      if ($userInfo.hasClass('open')) {
        closeMenu();
      } else {
        openMenu();
        if ($focusableItems.length) {
          $focusableItems.first().trigger('focus');
        }
      }
    }

    $toggle.attr('aria-expanded', 'false');
    $menu.attr('aria-hidden', 'true');

    $toggle.on('click.userMenu', function (e) {
      e.preventDefault();
      e.stopPropagation();
      toggleMenu();
    });

    $toggle.on('keydown.userMenu', function (e) {
      if (e.key === 'Enter' || e.key === ' ') {
        e.preventDefault();
        toggleMenu();
        return;
      }

      if (e.key === 'Escape') {
        closeMenu();
        $toggle.trigger('focus');
      }
    });

    $menu.on('click.userMenu', 'a', function () {
      closeMenu();
    });

    $menu.on('keydown.userMenu', function (e) {
      if (e.key === 'Escape') {
        closeMenu();
        $toggle.trigger('focus');
      }
    });

    $(document).on('click.userMenu touchstart.userMenu', function (e) {
      if (!$userInfo.is(e.target) && $userInfo.has(e.target).length === 0) {
        closeMenu();
      }
    });

    $(document).on('keydown.userMenu', function (e) {
      if (e.key === 'Escape') {
        closeMenu();
        return;
      }

      if (e.key === 'Tab' && $userInfo.hasClass('open')) {
        setTimeout(function () {
          var activeElement = document.activeElement;
          if (!$userInfo.is(activeElement) && $userInfo.has(activeElement).length === 0) {
            closeMenu();
          }
        }, 0);
      }
    });

    $(window).on('resize.userMenu scroll.userMenu', function () {
      closeMenu();
    });
  })();

	
});

function openLoadPage() {
  //show page load
  $('.container_page_load').show();
}

function closeLoadPage() {
  //show page load
  $('.container_page_load').hide();
}

// The overlay is shown on click, right before the browser leaves the page. Going back restores that page
// from the back/forward cache exactly as it was left -- overlay visible -- and document.ready does not run
// again, so nothing would ever hide it. pageshow fires on every show, including bfcache restores.
$(window).on('pageshow', function (e) {
  if (e.originalEvent && e.originalEvent.persisted) {
    closeLoadPage();
  }
});

$(document).ajaxError(function (event, jqxhr, settings, exception) {
  if (production && (jqxhr.status == 500)) {
    var slackMessage = {
      "text": "MARLO Ajax Exception",
      "attachments": [
        {
          "color": "#e74c3c",
          "author_name": $('.login-input-container.username span').text(),
          "text": jqxhr.status + " - " + jqxhr.statusText,
          "fields": [
            {
              "title": "Section URL",
              "value": window.location.href,
              "short": true
            }, {
              "title": "User Name",
              "value": currentUserName,
              "short": true
            }
          ],
          "footer": settings.url,
        }
      ]
    };
    postMessageToSlack(JSON.stringify(slackMessage));
  }
});

jQuery.fn.setTrumbowyg = function () {
  var $editor = $(this);
  if ($.fn.trumbowyg) {
    $editor.trumbowyg({
      btns: [
        [
          'strong', 'link', 'italic'
        ]
      ],
      allowTagsFromPaste: [
        'a', 'p', 'br', 'b', 'i'
      ],
      urlProtocol: true,
      autogrow: true,
      minimalLinks: true,
      semantic: true,
      defaultLinkTarget: '_blank'
    });

    $editor.trumbowyg().on('tbwpaste ', function () {
    });
  }
};

function turnSavingStateOn(button) {
  $(button).addClass('disabled animated flipInY');
  $(button).find('.glyphicon').hide();
  $(button).find('.saveText').html('Saving ... <img src="' + baseURL + '/global/images/loading_3.gif" />');
}

function turnSavingStateOff(button) {
  $(button).removeClass('disabled animated flipInY');
  $(button).find('.glyphicon').show();
  $(button).find('.saveText').html('Save');
}

function isReportingCycle() {
  return false;
}

setWordCounterToInputs('limitWords');
/* Set word counter to inputs list where cssName could be limitWords */
function setWordCounterToInputs(cssName) {
  // Attribute contains certain value somewhere -> [class*="limitWords"]
  var check = cssName + "-";
  $('input[type=text][class*="' + cssName + '"], textarea[class*="' + cssName + '"]').each(function (i, input) {
    var className = $(input).attr('class') || '';
    var cls = $.map(className.split(' '), function (val, i) {
      if (val.indexOf(check) > -1) {
        return val.slice(check.length, val.length);
      }
    });
    applyWordCounter($(input), (cls.join(' ')) || 100);
  });
}

/** secondaryMenu * */

$('.selectedProgram, selectedProject').on('click', function () {
  $(this).parent().next().slideToggle('slow');
});

// event to inputs in login form
/*
 * $('input[name="user.email"] , input[name="user.password"]').on("keypress", function(event) { if(event.keyCode === 10 ||
 * event.keyCode === 13) { event.submit(); } });
 */

/* prevent enter key to inputs */

$('input').on("keypress", function (event) {

  if (event.keyCode === 10 || event.keyCode === 13) {
    event.preventDefault();
  }

});

function setViewMore() {
  var element = $('.helpText');
  if ($('.helpMessage').height() < 100) {
    $(element).find('.viewMore').hide();
  } else {
    $(element).css({
      "height": 65
    })
    $(element).find('.viewMore').html('View More');
    $(element).find('.viewMore').show();
  }
}

function setViewMoreCollapse() {
  var element = $('#containerAlert');
  if ($(element).height() < 100) {
    $(element).find('.viewMoreCollapse').hide();
  } else {
    $(element).css({
      "height": 65,
      "align-items": "initial",
    })
    $(element).find('.viewMoreCollapse').html('View More');
    $(element).find('.viewMoreCollapse').show();
  }
}

function expandViewMoreBlockCollapse() {
  var element = $('.containerAlert');
  if ($(this).hasClass("closed")) {
    $(element).css({
      "height": '100%',
      "align-items": "center",
      "padding-bottom": 20
    })

    $(this).html('View less');
    $(this).addClass("opened");
    $(this).removeClass("closed");
  } else if ($(this).hasClass("opened")) {
    $(element).css({
      "height": '65',
      "align-items": "initial",
    })
    $(this).html('View More');
    $(this).addClass("closed");
    $(this).removeClass("opened");
  }

}

function expandViewMoreBlock() {
  if ($(this).hasClass("closed")) {
    $(this).parent().css({
      height: $(this).parent().find('.helpMessage').height() + $(this).height() + 5
    });
    $(this).css("border-bottom", "none");
    $(this).html('View less');
    $(this).addClass("opened");
    $(this).removeClass("closed");
  } else if ($(this).hasClass("opened")) {
    $(this).parent().css({
      height: 70
    });
    $(this).css("border-bottom", "1px solid #f2f2f2");
    $(this).html('View More');
    $(this).addClass("closed");
    $(this).removeClass("opened");
  }

}

function expandViewMoreLink() {
  if ($(this).hasClass("viewMoreLinkclosed")) {
    $(this).html('View Less');
    $(this).addClass("viewMoreLinkopened");
    $(this).removeClass("viewMoreLinkclosed");
  } else if ($(this).hasClass("viewMoreLinkopened")) {
    $(this).html('View More');
    $(this).addClass("viewMoreLinkclosed");
    $(this).removeClass("viewMoreLinkopened");
  }
}

/**
 * Justification Status Functions
 */

function isStatusCancelled(statusId) {
  return (statusId == "5");
}

function isStatusComplete(statusId) {
  return (statusId == "3");
}

function isStatusExtended(statusId) {
  return (statusId == "4");
}

function isStatusOnGoing(statusId) {
  return (statusId == "2");
}

/**
 * Search institutions functions
 */

var placeholderText = 'Search the organization here...'
var searchInstitutionsOptions = function (includePPA) {

  return searchInstitutionsOptionsData({
    includePPA: includePPA,
    projectPreSetting: projectPreSetting
  });
}

var searchInstitutionsOptionsData = function (optionsData) {
  var minimumInputLength = optionsData.minimumInputLength;
  if(minimumInputLength === undefined || minimumInputLength === null) {
    minimumInputLength = 0;
  }

  var customLanguage = {
    noResults: function () {
      // The request page is opened in the Global Unit of the session: a fixed unit in the link would switch the
      // session to that unit and file the request there. Both values go into an onclick attribute, so only an
      // acronym and a numeric id are accepted; without a valid unit the link is left out.
      var crp = (typeof currentCrpSession === 'string') ? currentCrpSession : '';
      if (!/^[A-Za-z0-9_-]+$/.test(crp) || crp === '-1') {
        return "The partner was not found.";
      }
      var projectID = $('input[type="hidden"][name="projectID"]').val();
      var query = /^\d+$/.test(projectID || '') ? "?projectID=" + projectID : "";
      return "The partner was not found, <a class='popupInstitutions' onclick='window.open(\"" + baseUrl + "/projects/" + crp + "/partnerSave.do" + query + "\", \"popup\", \"width=600,height=600\")'>request to be added to this list.</a>";
    }
  };

  return {
    ajax: {
      url: baseURL + '/searchInstitutions.do',
      dataType: 'json',
      delay: 350,
      data: function (params) {
        return {
          q: params.term || '', // search term
          withPPA: optionsData.includePPA ? 1 : 0,
          onlyPPA: optionsData.projectPreSetting,
          phaseID: phaseID
        };
      },
      processResults: function (data, params) {
        return {
          results: data.institutions,
        };
      }
    },
    escapeMarkup: function (markup) {
      return markup;
    }, // let our custom formatter work
    language: customLanguage,
    minimumInputLength: minimumInputLength,
    templateResult: formatRepo,
    templateSelection: formatRepoSelection,
    placeholder: placeholderText,
    width: '100%'
  };

}

function formatRepo(repo) {
  if (repo.loading) {
    return repo.text;
  }
  var markup = "";
  markup += "<div class='select2-result-repository clearfix'>";

  // Is PPA
  markup += "<small class='pull-right'>";
  if (repo.isPPA) {
    markup += "<span class='label label-warning'>Managing Partner</span>"
  } else {
    markup += "<span class='label label-default'>Partner</span>";
  }
  markup += "</small>";
  // Acronym & Title
  if (repo.acronym) {
    markup += "<strong>" + repo.acronym + "</strong> - " + repo.name;
  } else {
    markup += "<strong>" + repo.name + "</strong>";
  }

  // Partner type
  markup += "<br>";
  markup += "<small> <i>" + repo.type + " </i></small> ";
  markup += "</div>";
  return markup;
}

function formatRepoSelection(repo) {
  return repo.composedName;
}

function notificationError(message) {
  var notyOptions = jQuery.extend({}, notyDefaultOptions);
  notyOptions.text = message;
  noty(notyOptions);
}

/**
 * One to Many component
 * 
 * @description elementsListComponent function to the functioning of the customForm macro
 */
function setElementsListComponent() {
  // Settings
  $('select[class*="elementType-"]').each(function (i, e) {
    $(this).setOneToManyComponent();
  });
  $('select[class*="primarySelectorField"]').each(function (i, e) {
    $(this).setPrimarySelectorFunction();
  });
}

jQuery.fn.setOneToManyComponent = function () {
  var $parent = $(this).parents('.elementsListComponent');
  var $select = $parent.find('select');
  var elementType = $select.classParam('elementType');
  var maxLimit = $select.classParam('maxLimit');
  var $list = $parent.find('ul.list');
  var counted = $list.find('li').length;
  var updateIndex = 0;


  // Disabled elements already selected
  $list.find("li").each(function (index, domElement) {
    var id = $(domElement).find('.elementRelationID').val();
    $select.find('option[value="' + id + '"]').prop("disabled", true);

    // Verify if already exist and remove
    if (($list.find('.elementRelationID[value="' + id + '"]').length) > 1) {
      // $(domElement).remove();
      updateIndex++;
    }
  });

  // Update indexes
  if (updateIndex) {
    $list.find('li.relationElement').each(function (i, element) {
      var indexLevel = $(element).classParam('indexLevel');
      $(element).setNameIndexes(indexLevel, i);
    });
  }

  // Validate limit reached
  if ((maxLimit > 0) && (counted >= maxLimit)) {
    $select.prop('disabled', true).trigger('change.select2');
  }

  // Set placeholder
  if ((maxLimit == 0)) {
    $select.find('option[value="-1"]').text("Select multiple options...");
  } else if ((maxLimit > 1)) {
    $select.find('option[value="-1"]').text("Select multiple options (Max " + maxLimit + ")...");
  } else if ((maxLimit == 1)) {
    $select.find('option[value="-1"]').text("Select a single option...");
  }

  // On select element
  $select.on('change', onSelectElement);

  // On click remove button
  $parent.find('[class*="removeElementType-"]').on('click', onClickRemoveElement);
};

//Function for Primary selector fields
jQuery.fn.setPrimarySelectorFunction = function () {
  var $parent = $(this).parents('.elementsListComponent');
  var $select = $parent.find('select');

  $select.on('change', onSelectElementPrimary);

  // On click remove button
  $parent.find('[class*="removeElementType-"]').on('click', onClickRemoveElementPrimary);

}

function onSelectElement() {
  var $select = $(this);
  var $parent = $(this).parents('.elementsListComponent');
  var $option = $select.find('option:selected');
  var elementType = $select.classParam('elementType');
  var maxLimit = $select.classParam('maxLimit');
  var $list = $parent.find('ul.list');
  var counted = $list.find('li').length;
  var className = $list.attr('class');

  // Select an option. A select cleared with .val(null) has no selected option at all: nothing to add then, or an
  // empty row is appended and select2 is initialised a second time over the live instance.
  if (!$option.length || $option.val() == "-1") {
    return;
  }

  // Clone the new element
  var $element = $parent.find('.relationElement-template').clone(true);
  $element.removeClass('relationElement-template');
  $element.attr('class', ' ' + $element.attr('class'));

  // Remove template tag
  $element.find('input').each(function (i, e) {
    e.name = (e.name).replace("_TEMPLATE_", "");
    e.id = (e.id).replace("_TEMPLATE_", "");
  });
  // Set attributes
  var id = $option.val();
  var name = $option.text();
  $element.find('.elementRelationID').val(id);
  $element.find('.elementName').html(name);

  // Add Item
  // console.log("Add item: " + id);
  // console.log($element);

  // Show the element
  $element.appendTo($list).hide().show(350, function () {
    $select.val('-1').trigger('change.select2');

    // Disabled option in select component
    $select.find('option[value="' + id + '"]').prop("disabled", true);
    $select.select2();

    // Create event addElement
    $select.trigger("addElement", [
      id, name
    ]);
  });

  // Validate limit reached
  if ((maxLimit > 0) && ((counted + 1) >= maxLimit)) {
    $select.prop('disabled', true).trigger('change.select2');
  }

  // Update indexes
  $list.find('li.relationElement').each(function (i, element) {
    var indexLevel = $(element).classParam('indexLevel');
    $(element).setNameIndexes(indexLevel, i);
    // Find all labels in the element and ensure they have the correct 'for' attribute
    $(element).find('label').each(function() {
      var $label = $(this);
      var $input = $label.closest('.inputsFlat').find('input');
      if ($input.length) {
      $label.attr('for', $input.attr('id'));
      }
    });
  });
  $element.find('label.radio-label').attr('for', $element.find('label.radio-label').parents('.radioFlat').find('input').attr("id"));
  //Validate if is a primary radioButton group
  if (className.indexOf("primary") >= 0) {
    if (($list.children().length < 3 && $list.children().first().is('label')) || $list.children().length < 2) {
      $element.find('input.radio-input').attr('checked', true);
    } else {
      $element.find('input.radio-input').attr('checked', false);
    }

    $element.find('label.radio-label').attr('for',
      $element.find('label.radio-label').parents('.radioFlat').find('input').attr("id"));
    $element.find('input.radio-input').on('change', onSelectElementPrimary);
  }
}

async function onClickRemoveElement() {
  var removeElementType = $(this).classParam('removeElementType');
  var $parent = $(this).parent();
  var $select = $(this).parents(".panel-body").find('select');
  var $primaryRadioElement = $(this).parents('.elementsListComponent').find('ul.primaryRadio');
  var $list = $(this).parents('.elementsListComponent').find('ul.list');
  var className = $list.attr('class');
  var counted = $list.find('li').length;
  var maxLimit = $select.classParam('maxLimit');
  var id = $parent.find(".elementRelationID").val();
  var name = $parent.find(".elementName").text();
  var $parentCluster = $(this).parent().parents().eq(3);
  var hasListClusters = $parentCluster.hasClass('listClusters');
  var $primaryDisplay = $(this).parents(".elementsListComponent").find('div.primarySelectorDisplayBox');
  var eventData = [
    id, name
  ];

  var eventRemove = jQuery.Event("beforeRemoveElement");
  $select.trigger(eventRemove, eventData);
  if (eventRemove.isDefaultPrevented()) {
    return;
  }

  // check if the indicator IPI2.3 has information, to avoid removing, it in the Performance Indicator
  if (name.includes("IPI 2.3")) {

    //Represents a collection of input elements that contain the information of the total participants for each shared clusters.
   var sumData = getSumTotalParticipants();

   //Check the amount of rows (clusters) inside the shared clusters list
   const listClusterDM = document.querySelectorAll(".listClusterDM div.form-group.row");

    if (sumData > 0 && listClusterDM.length > 1) { 
      try {
        // Wait for the user to click on the modal
        await alertRemoveIndicatorIPI2_3();
      } catch (error) {
        // User clicked on the close button instead of the remove button
        console.log("Not removed");
        return;
      }
    }
    removeCluster(id);
  }

  // check if the shared cluster has information, to avoid removing it, in the listClustersDM
  if (hasListClusters) {
    const inputs = document.querySelectorAll("div.form-group.row[clusteridparticipant='" + id + "'] input");
    const values = [];
    inputs.forEach(input => {
      values.push(parseInt(input.value));
    })
    var sumData = values.reduce((a, b) => a + b, 0);
    if (sumData > 0) {
      try {
        // Wait for the user to click on the modal
        await alertRemoveCluster();
      } catch (error) {
        // User clicked on the close button instead of the remove button
        return;
      }

    }
    removeCluster(id);

  }



  $parent.slideUp(300, function () {
    $parent.remove();

    // Enabled option in select component
    $select.find('option[value="' + id + '"]').prop("disabled", false);
    $select.select2();

    // Create event removeElement
    $select.trigger("removeElement", [
      id, name
    ]);

    // Update indexes
    $list.find('li.relationElement').each(function (i, element) {
      var indexLevel = $(element).classParam('indexLevel');
      $(element).setNameIndexes(indexLevel, i);
      $(element).find('label.radio-label').attr('for', $(element).find('label.radio-label').parents('.radioFlat').find('input').attr("id"));

      if (className.indexOf("primary") >= 0) {
        $(element).find('label.radio-label').attr('for', $(element).find('label.radio-label').parents('.radioFlat').find('input').attr("id"));

        //$(element).find('input.radio-input').attr('checked', true);
        /*
        if ($list.children().length < 3){
          $(element).find('input.radio-input').attr('checked', true);
        }
        */
      }
    });

    // Enabled select component if needed
    if ((maxLimit > 0) && (counted >= maxLimit)) {
      $select.prop('disabled', false).trigger('change.select2');
    }
  });
}

/**
 * Calculates the sum of total participants.
 * 
 * @returns {number} The sum of total participants.
 */
function getSumTotalParticipants() {
  let sumTotal = 0;

  const inputs = document.querySelectorAll("div.form-group.row[clusteridparticipant] .participantsNumbers input");
    
  const values = [];
  inputs.forEach(input => {
    values.push(parseInt(input.value));
  });
  sumTotal = values.reduce((a, b) => a + b, sumTotal);

  return sumTotal;
}

function alertRemoveCluster() {
  return new Promise(function (resolve, reject) {
    let modal = $('.modal-evidences');
    modal.show();

    $('.close-modal-evidences').on('click', function () {
      modal.hide();
      reject(true);
      // In case that we allow the user to close the modal rwemoving the cluster
    /*       if ($(this).hasClass('remove-cluster-alert')) {
        resolve(false);
      } else {
        reject(true);
      } */
    });
  });
}

function alertRemoveIndicatorIPI2_3() {
  return new Promise(function (resolve, reject) {
    let modal = $('.modal-indicator');
    modal.show();

    $('.close-modal-indicator').on('click', function () {
      modal.hide();
      reject(true);
    });


  });
}

function alertChangeStatusWithSubmittedCluster() {
  return new Promise(function (resolve, reject) {
    let modal = $('.modal-status');
    modal.show();

    $('.close-modal-status').on('click', function () {
      modal.hide();
      reject(true);
    });

  });
}

function removeCluster(idCluster) {
  var spanText = $("#existCurrentCluster").text();
  if ($('.listClusters ul.list li').length == 1 && spanText == "false") { //existCurrentCluster
    var projectID = $('input[name="projectID"]').val();
    $('.listClusterDM [clusteridparticipant="' + idCluster + '"]').remove();
    $('.listClusterDM [clusteridparticipant="' + projectID + '"]').remove();
    initialRemaining();
    $('.sharedClustersList').hide();
  }
  if ($('.listClusters ul.list li').length == 1 && spanText == "true") {
    $('.listClusterDM [clusteridparticipant="' + idCluster + '"]').remove();
    initialRemaining();
    $('.sharedClustersList').hide();
  } else {
    $('.listClusterDM [clusteridparticipant="' + idCluster + '"]').remove();
    initialRemaining();
  }


}


/**
 * Checks if there is related information for the trainees cluster.
 * @returns {boolean} True if there is related information, false otherwise.
 */
function hasRelatedInformationTrainnesCluster(){
  let hasRelatedInformation = false;
  if(getSumTotalParticipants() > 0){
    hasRelatedInformation = true;
  }
  return hasRelatedInformation;
}

function initialRemaining() {

  const inputsParticipants = document.querySelectorAll('.listClusterDM input[name^="deliverable.clusterParticipant"][name*=".participants"]');
  const inputsFemales = document.querySelectorAll('.listClusterDM input[name^="deliverable.clusterParticipant"][name*=".females"]');
  const inputsAfrican = document.querySelectorAll('.listClusterDM input[name^="deliverable.clusterParticipant"][name*=".african"]');
  const inputsYouth = document.querySelectorAll('.listClusterDM input[name^="deliverable.clusterParticipant"][name*=".youth"]');

  const valuesParticipants = [];
  const valuesFemales = [];
  const valuesAfrican = [];
  const valuesYouth = [];

  inputsParticipants.forEach(input => {
    valuesParticipants.push(parseInt(input.value));
  });

  inputsFemales.forEach(input => {
    valuesFemales.push(parseInt(input.value));
  });

  inputsAfrican.forEach(input => {
    valuesAfrican.push(parseInt(input.value));
  });

  inputsYouth.forEach(input => {
    valuesYouth.push(parseInt(input.value));
  });

  const sumaParticipants = valuesParticipants.reduce((acumulador, valorActual) => {
    return acumulador + valorActual;
  }, 0);

  const sumaFemales = valuesFemales.reduce((acumulador, valorActual) => {
    return acumulador + valorActual;
  }, 0);

  const sumaAfrican = valuesAfrican.reduce((acumulador, valorActual) => {
    return acumulador + valorActual;
  }, 0);

  const sumaYouth = valuesYouth.reduce((acumulador, valorActual) => {
    return acumulador + valorActual;
  }, 0);

  // console.log('totalTrainees: '+ $('.totalTrainees').text());
  let remainingTrainees = parseInt($('.totalTrainees').text()) - parseInt(sumaParticipants);
  let remainingFemales = parseInt($('.totalFemales').text()) - parseInt(sumaFemales);
  let remainingAfrican = parseInt($('.totalAfrican').text()) - parseInt(sumaAfrican);
  let remainingYouth = parseInt($('.totalYouth').text()) - parseInt(sumaYouth);

  $('.remainingTrainees').text(remainingTrainees);
  $('.remainingFemales').text(remainingFemales);
  $('.remainingAfrican').text(remainingAfrican);
  $('.remainingYouth').text(remainingYouth);

  //Change the colors and messages of the Total and Remaining fields in real time
  if (remainingYouth == 0 && remainingAfrican == 0 && remainingFemales == 0 && remainingTrainees == 0) {
    $('.remaining-container').css('color', '#8ea786');
    $('.alertParticipant').css('display', 'none');
    $('.doneParticipant').css('display', 'flex');
  }
  else {
    $('.remaining-container').css('color', '#FFC300');
    $('.doneParticipant').css('display', 'none');
    $('.alertParticipant').css('display', 'flex');
  }


}

function onSelectElementPrimary() {
  var $select = $(this);
  var $parent = $(this).parents('.elementsListComponent');
  var $option = $select.find('option:selected');
  var elementType = $select.classParam('elementType');
  var maxLimit = $select.classParam('maxLimit');
  var $list = $parent.find('ul.list');
  var counted = $list.find('li').length;
  var id = $option.val();
  var name = $option.text();

  var $primaryList = $parent.find('ul.primaryRadio');
  var $primaryDisplay = $parent.find('div.primarySelectorDisplayBox');
  var className = $primaryDisplay.attr('class');
  var idenfitierClassName = className.split(' ');

  $primaryDisplay.css("display", "block");

  var $contentDiv = $("<div class='radioFlat selectPrimary radioContentBox ID-" + id + "'></div>");
  var $radiobutton = $("<input id='primaryRadioButtonID" + idenfitierClassName[1] + "-" + id + "' class='radio-input assesmentLevels primaryRadioButton option-" + id + "' type='radio' name='" + idenfitierClassName[1] + "' value='" + id + "'/>");
  var $radioLabel = $("<label for='primaryRadioButtonID" + idenfitierClassName[1] + "-" + id + "' class='radio-label'>" + name + "</label>");

  if ($primaryList.children().length < 1) {
    $radiobutton.attr('checked', true);
  }

  $radiobutton.appendTo($contentDiv);
  $radioLabel.appendTo($contentDiv);
  $contentDiv.appendTo($primaryList);
}

function onClickRemoveElementPrimary() {
  var removeElementType = $(this).classParam('removeElementType');
  var $parent = $(this).parent();
  var $select = $(this).parents(".panel-body").find('select');
  var $list = $(this).parents('.elementsListComponent').find('ul.list');
  var counted = $list.find('li').length;
  var maxLimit = $select.classParam('maxLimit');
  var id = $parent.find(".elementRelationID").val();
  var name = $parent.find(".elementName").text();
  var $primaryDisplay = $(this).parents(".elementsListComponent").find('div.primarySelectorDisplayBox');
  var $primaryRadioElement = $(this).parents('.elementsListComponent').find('ul.primaryRadio');

  var $tempo = $primaryRadioElement.find(".radioFlat.selectPrimary.radioContentBox.ID-" + id + "");
  var $input = $tempo.find("input");

  if ($input.is(':checked')) {
    $tempo.remove();

    if ($primaryRadioElement.children().length > 0) {
      $primaryRadioElement.children(":first").find("input").attr('checked', true);
    }
  } else {
    $tempo.remove();
  }

  //$tempo.remove();

  if ($primaryRadioElement.children().length < 1) {
    $primaryDisplay.css("display", "none");
  }
}

/**
 * Geographic Scope Component
 */
function formatStateCountries(state) {
  if (!state.id) {
    return state.text;
  }
  var flag = '<i class="flag-icon flag-icon-' + state.element.value.toLowerCase() + '"></i> ';
  var $state;
  if (state.id != -1) {
    $state = $('<span>' + flag + state.text + '</span>');
  } else {
    $state = $('<span>' + state.text + '</span>');
  }
  return $state;
};

function setGeographicScope(component) {

  var $partner = $(component).parents('.geographicScopeBlock');
  var $scopes = $(component).parents('.elementsListComponent');

  var $regionalBlock = $partner.find('.regionalBlock');
  var $nationalBlock = $partner.find('.nationalBlock');

  var isRegional = $scopes.find('.elementRelationID[value="2"]').exists();
  var isMultiNational = $scopes.find('.elementRelationID[value="3"]').exists();
  var isNational = $scopes.find('.elementRelationID[value="4"]').exists();
  var isSubNational = $scopes.find('.elementRelationID[value="5"]').exists();

  // Regions
  if (isRegional) {
    $regionalBlock.slideDown();
  } else {
    $regionalBlock.slideUp();
    // Clean selected region
    $regionalBlock.find("select").val("-1").trigger('change');
  }

  // Countries
  if (isMultiNational || isNational || isSubNational) {
    if (isMultiNational) {
      $nationalBlock.find("select").select2({
        maximumSelectionLength: 0,
        placeholder: "Select a country(ies)",
        templateResult: formatStateCountries,
        templateSelection: formatStateCountries,
        width: '100%',
      });
    } else {
      var countries = ($nationalBlock.find("select").val()) || [];
      if (countries.length > 1) {
        $nationalBlock.find("select").val(null).trigger('change');
      }
      $nationalBlock.find("select").select2({
        maximumSelectionLength: 1,
        placeholder: "Select a country",
        templateResult: formatStateCountries,
        templateSelection: formatStateCountries,
        width: '100%',
      });
    }
    $nationalBlock.slideDown();
  } else {
    $nationalBlock.slideUp();
  }
}

// The countries field reads "Country" while it takes one country and "Countries" under multi-national. The texts come
// from the block's data-label-* attributes (i18n); a block without them keeps the label it was rendered with
function setCountriesLabel($nationalBlock, multiple) {
  var text = $nationalBlock.attr(multiple ? 'data-label-multiple' : 'data-label-single');
  if (!text) {
    return;
  }
  $nationalBlock.find('label').first().contents().filter(function () {
    return this.nodeType === 3 && $.trim(this.nodeValue) !== '';
  }).first().each(function () {
    // Swap the words only: the spacing before the required mark and any trailing ":" stay as rendered
    this.nodeValue = this.nodeValue.replace(/\S[\s\S]*?(?=:?\s*$)/, text);
  });
}

// userChange: the user picked the scope now (not the page load), so the countries the new scope cannot keep are cleared
function setGeographicScope2(component, userChange) {
  var $value = $(component).val();
  var $partner = $(component).parents('.geographicScopeBlock');
  
  var $message = $('div.geographicScopeMessage');

  var $regionalBlock = $partner.find('.regionalBlock');
  var $nationalBlock = $partner.find('.nationalBlock');
  var $hasSpecifiedOutputCountriesBlock = $partner.find('.block-hasSpecifiedOutputCountries');

  var $isRegional = $value == 2;
  var $isMultiNational = $value == 3;
  var $isNational = $value == 4;
  var $isSubNational = $value == 5;
  var $isGlobal = $value == 1;
  var $isYetToBeDefined = $value == 6;

  if($isGlobal || $isYetToBeDefined || $isRegional) {
    $message.slideUp();
  }

  var Utils = $.fn.select2.amd.require('select2/utils');
  var Dropdown = $.fn.select2.amd.require('select2/dropdown');
  var AttachBody = $.fn.select2.amd.require('select2/dropdown/attachBody');
  var CloseOnSelect = $.fn.select2.amd.require('select2/dropdown/closeOnSelect');
  var CustomAttachBody = $.fn.select2.amd.require('select2/dropdown/customAttachBody');

  // Decorate the base Dropdown adapter with AttachBody and your custom adapter
  var CustomDropdownAdapter = Utils.Decorate(
      Utils.Decorate(
        Utils.Decorate(Dropdown, AttachBody),
        CustomAttachBody
      ), CloseOnSelect);

  if ($isRegional) {
    $regionalBlock.slideDown();

    $hasSpecifiedOutputCountriesBlock.find("select").select2('destroy');

    $hasSpecifiedOutputCountriesBlock.find("select").select2({
      maximumSelectionLength: 0,
      placeholder: "Select a country(ies)",
      templateResult: formatStateCountries,
      templateSelection: formatStateCountries,
      width: '100%',
      dropdownPosition: "above",
      dropdownAdapter: CustomDropdownAdapter
    });
  } else {
    $regionalBlock.slideUp();
    // Clean selected region
    $regionalBlock.find("select").val(null).trigger('change');
    $regionalBlock.find("ul.list li.relationElement").remove();
    //resrt options in the regional select
    $regionalBlock.find("select").find("option").each(function () {
      if ($(this).val() != "-1") {
        $(this).prop("disabled", false);
      }
    });
    $hasSpecifiedOutputCountriesBlock.find("select").val(null).trigger('change');
  }

  if ($isMultiNational || $isNational || $isSubNational) {
    setCountriesLabel($nationalBlock, $isMultiNational);

    if ($isMultiNational) {

      $nationalBlock.find("select").select2('destroy');

      $nationalBlock.find("select").select2({
        maximumSelectionLength: 0,
        placeholder: "Select a country(ies)",
        templateResult: formatStateCountries,
        templateSelection: formatStateCountries,
        width: '100%',
        dropdownPosition: "above",
        dropdownAdapter: CustomDropdownAdapter
      });
    } else {

      // National and sub-national take one country: a choice of several from multi-national does not carry over
      var chosenCountries = ($nationalBlock.find("select").val()) || [];
      if (userChange && chosenCountries.length > 1) {
        $nationalBlock.find("select").val(null).trigger('change');
      }

      $nationalBlock.find("select").select2('destroy');

      $nationalBlock.find("select").select2({
        maximumSelectionLength: 1,
        placeholder: "Select a country",
        templateResult: formatStateCountries,
        templateSelection: formatStateCountries,
        width: '100%',
        dropdownPosition: "above",
        dropdownAdapter: CustomDropdownAdapter
      });

    }
    $nationalBlock.slideDown();
    $message.slideDown();
  } else {
    $nationalBlock.slideUp();

    var countries = ($nationalBlock.find("select").val()) || [];

    console.log("Countries: " + countries);

    if (countries.length > 0) {
      $nationalBlock.find("select").val(null).trigger('change');
    }
  }

}
