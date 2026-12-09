/**
 * AJAX save: when the save button submits the section form, posts it via XHR and renders the JSON response in place
 * (no page reload). Active only where the success result is ajaxAwareRedirect (ajaxSaveEnabled, set from
 * BaseAction.isAjaxSaveEnabled in javascript-constants.ftl); every other section keeps the native submit.
 * Spec: docs/specs/changes/ajax-save-no-reload
 */
$(document).ready(function() {
  if (typeof ajaxSaveEnabled === 'undefined' || !ajaxSaveEnabled) {
    return;
  }
  var SAVE_SELECTOR = '[name="save"]';
  if ($(SAVE_SELECTOR).length === 0) {
    return;
  }

  // Same wording as the missing-fields notice global.js shows after a reload
  var MISSING_FIELDS_MESSAGE = 'The Information was correctly saved. <br> '
    + 'Please keep in mind that the highlighted fields are missing or incorrect.';
  var NETWORK_ERROR_MESSAGE = 'Save failed. Please check your connection and try again.';
  var SERVER_ERROR_MESSAGE = 'Save failed on the server. Your changes are still on this page, please try again.';

  var saving = false;
  // global.js clears autoSaveActive on the save click and a full reload would recompute it from
  // javascript-constants.ftl (user preference, edit rights), so keep the page-load value to restore
  var pageAutoSaveActive = typeof autoSaveActive !== 'undefined' ? autoSaveActive : null;
  // Currency and percentage inputs as they were before the utils.js submit handlers made them readonly and stripped
  // their format; the page stays after an AJAX save, so they get that state back
  var formattedInputs = [];

  function showNoty(text, type, timeout) {
    noty({
      text: text,
      type: type,
      timeout: timeout,
      layout: 'bottomRight'
    });
  }

  function clearFieldErrors() {
    $('.ajaxFieldError').removeClass('fieldError');
    $('.ajaxFieldError').removeAttr('title');
    $('[data-ajax-field-error]').removeClass('fieldError missingSelect missingSelect2').removeAttr('title');
    $('[data-ajax-field-error]').removeAttr('data-ajax-field-error');
    $('.ajaxFieldError').remove();
  }

  // Success path: the action adds "message:<saved text>" (or "draft:<text>"), which the reload showed in the top
  // alert bar. The texts are server i18n values that may hold markup (saving.savednotSubmit), as on the reload
  function renderSavedMessages(messages) {
    $.each(messages || [], function(i, msg) {
      if (typeof msg !== 'string') {
        return;
      }
      if (msg.indexOf('message:') === 0) {
        showNoty(msg.substring(8), 'success', 3000);
      } else if (msg.indexOf('draft:') === 0) {
        showNoty(msg.substring(6), 'information', 3000);
      } else if (msg.length > 0) {
        showNoty(msg, 'warning', 5000);
      }
    });
  }

  function parseFieldKey(key) {
    var idx = String(key).indexOf('-');
    if (idx < 0) {
      return { type: 'input', field: key };
    }
    return { type: String(key).substring(0, idx), field: String(key).substring(idx + 1) };
  }

  function markFieldError($el, message) {
    if ($el.length === 0) {
      return;
    }
    $el.addClass('fieldError').attr('title', message).attr('data-ajax-field-error', '1');
  }

  function highlightInputField(fieldName, message) {
    var $el = $('input[name="' + fieldName + '"]');
    if ($el.length === 0) {
      $el = $('textarea[name="' + fieldName + '"]');
    }
    if ($el.length === 0) {
      $el = $('select[name="' + fieldName + '"]');
      if ($el.length > 0) {
        var $span = $el.parent().find('span.selection span.select2-selection');
        if ($span.length > 0) {
          markFieldError($span, message);
        } else {
          markFieldError($el.parent(), message);
        }
      }
    }
    if ($el.length > 0) {
      markFieldError($el, message);
      var $label = $('label[for="' + fieldName + '"]');
      markFieldError($label, message);
      markFieldError($el.parents('.trumbowyg-box'), message);
    }
    return $el;
  }

  function highlightListField(fieldName, message) {
    var $el = $('div[listname="' + fieldName + '"]');
    if ($el.length === 0) {
      return $el;
    }
    markFieldError($el.find('span.select2'), message);
    markFieldError($el.find('label:first'), message);
    $el.find('input[type="checkbox"]').next('label').each(function() {
      markFieldError($(this), message);
    });
    return $el;
  }

  function highlightAddField(fieldName, message) {
    var $label = $('label[for="' + fieldName + '"]');
    if ($label.length === 0) {
      $label = $('label[for="' + fieldName + '[]"]');
    }
    markFieldError($label, message);
    return $label;
  }

  function renderFieldErrors(errors) {
    var firstError = null;
    $.each(errors || {}, function(key, message) {
      var parsed = parseFieldKey(key);
      var $el;
      if (parsed.type === 'list') {
        $el = highlightListField(parsed.field, message);
      } else if (parsed.type === 'add') {
        $el = highlightAddField(parsed.field, message);
      } else {
        $el = highlightInputField(parsed.field, message);
      }
      if ($el && $el.length > 0 && firstError === null) {
        firstError = $el;
      }
    });
    if (firstError !== null) {
      var top = firstError.offset().top;
      var viewTop = $(window).scrollTop();
      if (top < viewTop || top > viewTop + $(window).height()) {
        $('html, body').animate({
          scrollTop: Math.max(top - 100, 0)
        }, 300);
      }
    }
  }

  // Struts fieldErrors is Map<String, List<String>>: flatten each list into one message per field
  function mergeFieldErrors(errors, fieldErrors) {
    var merged = $.extend({}, fieldErrors ? flattenFieldErrors(fieldErrors) : {}, errors || {});
    return merged;
  }

  function flattenFieldErrors(fieldErrors) {
    var flat = {};
    $.each(fieldErrors, function(fieldPath, list) {
      flat[fieldPath] = $.isArray(list) ? list.join('; ') : String(list);
    });
    return flat;
  }

  function syncUpdatedFields(updatedFields) {
    if (!updatedFields) {
      return;
    }
    var $editedBy = $('#lastUpdateMessage');
    if (updatedFields.activeSince !== undefined && updatedFields.activeSince !== null) {
      $editedBy.find('.datetime').text(updatedFields.activeSince);
    }
    if (updatedFields.modifiedBy !== undefined && updatedFields.modifiedBy !== null) {
      $editedBy.find('.modifiedBy').text(updatedFields.modifiedBy);
    }
  }

  function resetDraftState() {
    // draft and forceChange are implicit globals declared by autoSave.js
    if (typeof draft !== 'undefined') {
      draft = false;
    }
    if (typeof forceChange !== 'undefined') {
      forceChange = false;
    }
    $(SAVE_SELECTOR).find('.draft').text('');
  }

  function snapshotFormattedInputs() {
    formattedInputs = $('.currencyInput, .percentageInput').map(function() {
      return { input: this, value: this.value, readonly: this.hasAttribute('readonly') };
    }).get();
  }

  function restoreFormattedInputs() {
    $.each(formattedInputs, function(i, item) {
      item.input.value = item.value;
      if (!item.readonly) {
        item.input.removeAttribute('readonly');
      }
    });
    formattedInputs = [];
  }

  // The request is over and the page stays: undo what the save click and the submit handlers changed
  function endRequest(submitter) {
    saving = false;
    restoreFormattedInputs();
    turnSavingStateOff(submitter);
    $('.container_page_load').hide();
    if (pageAutoSaveActive !== null) {
      autoSaveActive = pageAutoSaveActive;
    }
  }

  // Every JSON answer comes from the success result, so the save already ran, including success:false (fields still
  // missing). Both get the bookkeeping the reload did: last update, draft state, section status, change baseline and
  // the push to the other editors
  function applySavedResponse(response) {
    clearFieldErrors();
    syncUpdatedFields(response.updatedFields);
    resetDraftState();
    if (response.concurrency) {
      $('#concurrenceMessage').fadeIn();
    }
    if (response.success) {
      renderSavedMessages(response.messages);
    } else {
      // The messages hold one "field: text" entry per missing field; the highlighting shows them instead
      showNoty(MISSING_FIELDS_MESSAGE, 'warning', 8000);
      renderFieldErrors(mergeFieldErrors(response.errors, response.fieldErrors));
    }
    if (typeof validateThisSection === 'function') {
      validateThisSection();
    }
    if (typeof setFormHash === 'function') {
      setFormHash();
    }
    if (typeof pushSave === 'function') {
      pushSave();
    }
  }

  function reloadPage() {
    // Assigning the same URL with a #fragment would only scroll; drop it so the browser requests the page again
    window.location.href = window.location.href.split('#')[0];
  }

  function parseHtml(html) {
    try {
      return new DOMParser().parseFromString(html || '', 'text/html');
    } catch (e) {
      return null;
    }
  }

  function isSameSectionForm(doc, form) {
    var action = form.getAttribute('action');
    return action !== null && Array.prototype.some.call(doc.forms, function(candidate) {
      return candidate.getAttribute('action') === action && candidate.querySelector(SAVE_SELECTOR) !== null;
    });
  }

  function resubmitNatively(form, submitter) {
    var name = submitter.getAttribute('name');
    if (name) {
      $('<input type="hidden" />').attr('name', name).val($(submitter).val() || '').appendTo(form);
    }
    // The prototype method does not fire the submit handlers again (these values already went through them) and is
    // not shadowed by a form control named "submit"
    HTMLFormElement.prototype.submit.call(form);
  }

  // An HTML answer means the success result never ran:
  // - an error page (500, 403 and 404 share .errorContent): keep the page and the user's edits, report the failure
  // - the section form again: the input result (conversion or validation errors), nothing was saved. Submit it
  //   natively so the server renders those errors with the user's values, exactly as the reload flow did
  // - anything else, such as the login page after a session timeout: reload so the server can redirect
  function handleHtmlResponse(html, form, submitter) {
    var doc = parseHtml(html);
    if (doc && doc.querySelector('.errorContent') !== null) {
      endRequest(submitter);
      showNoty(SERVER_ERROR_MESSAGE, 'error', 8000);
      return;
    }
    if (doc && isSameSectionForm(doc, form)) {
      resubmitNatively(form, submitter);
      return;
    }
    reloadPage();
  }

  function onFailure(jqXHR, form, submitter) {
    var contentType = jqXHR.getResponseHeader('Content-Type') || '';
    if (jqXHR.status === 200 && contentType.indexOf('text/html') !== -1) {
      handleHtmlResponse(jqXHR.responseText, form, submitter);
      return;
    }
    endRequest(submitter);
    showNoty(jqXHR.status === 0 ? NETWORK_ERROR_MESSAGE : SERVER_ERROR_MESSAGE, 'error', 8000);
  }

  function submitViaAjax(form, submitter) {
    var formData = new FormData(form);
    // The submitter is not part of a programmatic FormData, so send its name as the native submit would
    var name = submitter.getAttribute('name');
    if (name && !formData.has(name)) {
      formData.append(name, $(submitter).val() || '');
    }

    saving = true;
    turnSavingStateOn(submitter);
    $.ajax({
      url: $(form).attr('action'),
      type: 'POST',
      data: formData,
      processData: false,
      contentType: false,
      dataType: 'json'
    }).done(function(response) {
      if (!response || typeof response !== 'object') {
        // Not the ajaxAwareRedirect payload: show the state the server really has
        reloadPage();
        return;
      }
      endRequest(submitter);
      applySavedResponse(response);
    }).fail(function(jqXHR) {
      onFailure(jqXHR, form, submitter);
    });
  }

  // Browsers without SubmitEvent.submitter keep the native submit
  function isSaveSubmission(event) {
    return !!event.submitter && $(event.submitter).is(SAVE_SELECTOR);
  }

  // Capture phase on window: runs before the utils.js submit handlers strip the currency and percentage format
  window.addEventListener('submit', function(event) {
    if (isSaveSubmission(event) && !saving) {
      snapshotFormattedInputs();
    }
  }, true);

  // Bubble phase on window: runs after every jQuery submit handler (global.js sanitizeInputs, the utils.js currency
  // and percentage handlers, page handlers) and only when none of them cancelled the submit, so the form is posted
  // with the values a native submit would send. The save click handlers (justification check) ran before the submit
  window.addEventListener('submit', function(event) {
    if (!isSaveSubmission(event) || event.defaultPrevented) {
      return;
    }
    if (saving) {
      event.preventDefault();
      return;
    }
    // "Save Changes?" modal (changes.js acceptChanges): the redirect result must take the user to the chosen section
    if ($.trim($('#redirectionUrl').val() || '') !== '') {
      return;
    }
    event.preventDefault();
    submitViaAjax(event.target, event.submitter);
  }, false);
});
