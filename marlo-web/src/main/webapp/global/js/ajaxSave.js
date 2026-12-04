/**
 * AJAX save: intercepts the standard save button, posts the form via XHR and renders the JSON response in place
 * (no page reload). Spec: docs/specs/changes/ajax-save-no-reload
 */
$(document).ready(function() {
  var $saveButton = $('[name="save"], .button-save');
  if ($saveButton.length === 0) {
    return;
  }

  var saving = false;
  // global.js clears autoSaveActive on the save click and a full reload would recompute it from
  // javascript-constants.ftl (user preference, edit rights), so keep the page-load value to restore
  var pageAutoSaveActive = typeof autoSaveActive !== 'undefined' ? autoSaveActive : null;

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

  function renderMessages(messages) {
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
      if ($el && $el.length > 0) {
        showNoty(parsed.field.split('.').pop() + ': ' + message, 'warning', 5000);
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
    $('[name="save"]').find('.draft').text('');
  }

  function onSuccess(response, $button) {
    clearFieldErrors();
    if (response && response.success) {
      syncUpdatedFields(response.updatedFields);
      resetDraftState();
      if (response.concurrency) {
        $('#concurrenceMessage').fadeIn();
      }
      renderMessages(response.messages);
      if (typeof validateThisSection === 'function') {
        validateThisSection();
      }
      if (typeof setFormHash === 'function') {
        setFormHash();
      }
      if (typeof pushSave === 'function') {
        pushSave();
      }
    } else {
      showNoty('Please correct the highlighted fields', 'error', 5000);
      renderFieldErrors(response ? mergeFieldErrors(response.errors, response.fieldErrors) : null);
      renderMessages(response ? response.messages : null);
    }
  }

  function onError(jqXHR) {
    var contentType = jqXHR.getResponseHeader('Content-Type') || '';
    if (contentType.indexOf('text/html') !== -1) {
      // Session timeout: the server answered with the login page, reload to trigger the login redirect
      window.location.href = window.location.href;
      return;
    }
    showNoty('Save failed. Please check your connection and try again.', 'error', 5000);
  }

  $saveButton.on('click', function(event) {
    event.preventDefault();
    event.stopImmediatePropagation();
    if (saving) {
      return;
    }
    var $button = $(this);
    var $form = $('form:first');
    var formData = new FormData($form[0]);
    // The clicked button is not part of a programmatic FormData, so send its name as the native submit would
    var buttonName = $button.attr('name');
    if (buttonName && !formData.has(buttonName)) {
      formData.append(buttonName, $button.val() || '');
    }

    saving = true;
    turnSavingStateOn($button);
    $.ajax({
      url: $form.attr('action'),
      type: 'POST',
      data: formData,
      processData: false,
      contentType: false,
      dataType: 'json'
    }).done(function(response) {
      onSuccess(response, $button);
    }).fail(function(jqXHR) {
      onError(jqXHR);
    }).always(function() {
      saving = false;
      turnSavingStateOff($button);
      $('.container_page_load').hide();
      if (pageAutoSaveActive !== null) {
        autoSaveActive = pageAutoSaveActive;
      }
    });
  });
});
