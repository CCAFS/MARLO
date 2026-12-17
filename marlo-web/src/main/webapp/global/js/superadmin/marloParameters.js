/*
 * ROOT CAUSE NOTE (CHG-SPECSECT-001 T09, FN-017): global.js runs $(window.location.hash) in its ready handler (to
 * scroll to an anchor). A fragment such as '#sf-45=s:projects;on:1' is not a valid selector, so Sizzle throws
 * there. With jQuery 1.12.4 an exception in a ready handler aborts every ready handler registered after it, so this
 * page's init() (events, restore) never ran when the page was opened or reloaded with a filter fragment.
 * This script is evaluated synchronously before DOM ready, so it takes the filter entries out of the URL right here
 * (kept in specificityInitialFragment) and init() puts them back once the page has finished loading.
 */
var specificityInitialFragment = takeSpecificityFragmentFromUrl();

$(document).ready(init);

function init() {

  $(".parameterValue.type-2").datepicker({
      dateFormat: "yy-mm-dd",
      minDate: '2012-01-01',
      maxDate: '2031-12-31',
      changeMonth: true,
      numberOfMonths: 1,
      changeYear: true
  });

  $(".parameterValue.type-3").numericInput();

  registerParameterValueOrder();

  /* Declaring Events */
  attachEvents();

  // CHG-SPECSECT-001 (FN-017): restore the filter state kept in the URL fragment (taken out of the URL at script load,
  // see the note above), write it back, and follow a fragment that is edited by hand later.
  restoreSpecificityFilters(specificityInitialFragment);
  writeSpecificityFragment();
  $(window).on('hashchange', onSpecificityHashChange);

}

function attachEvents() {

  $('.addParameter').on('click', addParameter);
  $('.removeParameter').on('click', removeParameter);
  $('.parameter-search').on('input', filterParametersBySearch);
  // CHG-SPECPREV-001: Specificities tab controls. Delegated, so they cover every Global Unit block.
  // CHG-SPECSECT-001: the section chips, "All sections" (aria-pressed), the switch (aria-checked),
  // "Clear all" and "Expand all" / "Collapse all" all change the state object of their pane (T09).
  $('.crps-list').on('click', '.spec-filter-section, .spec-filter-all-sections, '
      + '.spec-filter-only-enabled, .spec-filter-clear', onSpecificityFilterChange);
  $('.crps-list').on('click', '.spec-expand-all, .spec-collapse-all', onSpecificityExpandCollapseAll);
  // "Only enabled" is re-evaluated when a row's value changes (AC-003).
  $('.crps-list').on('change', 'tr.parameter input[type="radio"]', onSpecificityValueChange);
  $('.crps-list').on('click', '.spec-group-toggle', toggleSpecificityGroup);
  // CHG-SPECSIMP-001 (FN-007, DD-7, DD-8): the section is changed through the pencil. A `change` on the select applies
  // nothing: only Confirm mirrors the value, writes the hidden input and marks the form dirty.
  $('.crps-list').on('click', '.spec-section-edit', openSectionEditor);
  $('.crps-list').on('click', '.spec-section-cancel', onSectionCancel);
  $('.crps-list').on('mousedown', '.spec-section-cancel', preventSectionCancelFocusLoss);
  $('.crps-list').on('keydown', '.spec-section-editor', onSectionEditorKeydown);
  $('.crps-list').on('focusout', '.spec-section-editor', onSectionEditorFocusout);
  // CHG-SUPREDES-001 (UI-006, DD-3, DD-10): save state. A whitelist, not "every input": only a posted control (it has
  // a name) marks the form dirty. The section select has no name and does not mark it: its Confirm does (DD-7). The
  // search box, the chips, the switch, the expand / collapse controls, the tabs and the sort have no name, and the
  // hidden sectionAssignments inputs written by script raise no event, so none of them is a trigger.
  $('.crpParametersForm').on('change input', ':input[name]:not([type="hidden"]):not([type="submit"])'
      + ':not([type="button"]):not(button)', markParametersDirty);
  $('.crps-list').on('click', '.spec-preview-toggle', toggleSpecificityPreview);
  // CHG-SPECVIEW-001 (FN-001, FN-002): one native dialog, outside the form, filled from the clicked thumbnail's panel.
  $('.crps-list').on('click', '.spec-preview-zoom', openSpecificityViewer);
  $('.spec-preview-viewer').on('click', '.spec-preview-viewer__close', closeSpecificityViewer);
  $('.spec-preview-viewer').on('click', onSpecificityViewerBackdropClick);
  $('.spec-preview-viewer').on('cancel', onSpecificityViewerCancel);
  $('.spec-preview-viewer').on('close', onSpecificityViewerClosed);
  // The tables live inside collapsed blocks and hidden tabs, so each one is initialized the first time it
  // becomes visible instead of initializing every CRP table on page load.
  $('.crpParameters').on('shown.bs.tab', 'a[data-toggle="tab"]', function() {
    initializeParametersTables($($(this).attr('href')));
  });

  $('.blockTitle.closed').on('click keydown', function(event) {
    // The head is a div with role="button": Enter and Space run the same handler as a click
    if(event.type === 'keydown') {
      if(event.key !== 'Enter' && event.key !== ' ' && event.key !== 'Spacebar') {
        return;
      }
      event.preventDefault();
      if(event.originalEvent && event.originalEvent.repeat) {
        return;
      }
    }
    if($(this).hasClass('closed')) {
      $('.blockContent').slideUp();
      $('.blockTitle').removeClass('opened').addClass('closed').attr('aria-expanded', 'false');
      $(this).removeClass('closed').addClass('opened').attr('aria-expanded', 'true');
    } else {
      $(this).removeClass('opened').addClass('closed').attr('aria-expanded', 'false');
    }
    $(this).next().slideToggle('slow', function() {
      $(this).find('textarea').autoGrow();
      initializeParametersTables($(this).find('.tab-pane.active'));
    });
  });

}

/*
 * NOTE (developers): this filter matches the RENDERED text of each row, and the key is rendered with the
 * display-only 'crp_' -> 'system_' relabeling done in marloParameters.ftl. A parameter stored in the
 * `parameters` table as 'crp_has_contact_point' is therefore found here by typing 'system_has_contact_point'.
 * The stored key is unchanged: never reuse the text typed or shown here as a key for SQL queries,
 * hasSpecificities()/specificityValue() calls or APConstants constants.
 */
function filterParametersBySearch() {
  // data-target is the id of a tab pane (Specificities) or of a table (Settings, Roles).
  var $target = $('#' + $(this).attr('data-target'));

  if(!$target.length) {
    return;
  }

  applyParameterFilters($target, $(this).val() || '');
  // Only the Specificities pane (it has the filter bar) keeps its state in the URL.
  if($target.find('.spec-filterbar').length) {
    writeSpecificityFragment();
  }
}

/*
 * CHG-SPECSECT-001 (FN-011..FN-014, DD-10): single visibility pass over the rows of $scope (a pane or a table).
 * The Specificities pane keeps one state object {sections, onlyEnabled, q} (in $pane.data('specState')) and
 * the controls only mirror it. A row is visible when ALL of these hold (AND between filter types):
 *   - its section is one of the selected sections (OR within sections; no selection = every section),
 *   - "Only enabled" is off OR its checked radio is true,
 *   - the search term matches its key or description.
 * Settings and Roles have no filter bar, so for them this is the plain search they always had.
 *
 * IMPORTANT (developers): rows, group sections and previews are only ever shown or hidden here, never removed,
 * detached, emptied or cloned. A hidden row still submits its inputs, and CrpParametersAction.save() deletes
 * every custom parameter missing from the submitted list (see the note on initializeParametersTables).
 * When searchTerm is given it becomes the search text of the pane (any case); otherwise the stored one is used.
 */
function applyParameterFilters($scope, searchTerm) {
  if(!$scope.find('.spec-filterbar').length) {
    applyPlainSearch($scope, searchTerm === undefined
        ? ($scope.find('.parameter-search').first().val() || '') : searchTerm);
    return;
  }

  var state = getSpecificityState($scope);
  if(searchTerm !== undefined) {
    state.q = searchTerm;
  }
  var term = $.trim(state.q).toLowerCase();
  var filterActive = term !== '' || state.sections.length > 0 || state.onlyEnabled;
  var sectionCounts = {};
  var matchingOtherFilters = 0;
  var visibleTotal = 0;
  var $rows = $scope.find('tbody tr.parameter');

  $rows.each(function() {
    var $row = $(this);
    var section = $row.closest('.spec-group').attr('data-section');
    var keyText = ($row.find('strong').text() || '').toLowerCase();
    var descText = ($row.find('small i').text() || '').toLowerCase();
    var matches = (keyText + ' ' + descText).indexOf(term) !== -1;

    if(matches && state.onlyEnabled) {
      matches = $row.find('input[type="radio"]:checked').val() === 'true';
    }

    // The chip counts say how many rows each section would show, so the section filter itself is not applied to them.
    if(matches) {
      matchingOtherFilters++;
      sectionCounts[section] = (sectionCounts[section] || 0) + 1;
    }

    var visible = matches && (!state.sections.length || state.sections.indexOf(section) !== -1);
    if(visible) {
      visibleTotal++;
    }

    // Remembered for the group counts: a collapsed group has no :visible rows to count.
    $row.data('specVisible', visible);
    if(visible) {
      $row.show();
    } else {
      $row.hide();
    }
  });

  $scope.find('.spec-group').each(function() {
    var $group = $(this);
    var visibleCount = $group.find('tbody tr.parameter').filter(function() {
      return $(this).data('specVisible') !== false;
    }).length;
    var $count = $group.find('.spec-group-count').first();
    // The pattern is the i18n text '{0} of {1}', rendered by the template.
    var pattern = $count.attr('data-pattern') || '{0} of {1}';
    $count.text(pattern.split('{0}').join(visibleCount).split('{1}').join($count.attr('data-total')));

    if(filterActive && visibleCount === 0) {
      $group.hide();
    } else {
      $group.show();
    }
  });

  // Controls mirror the state; the section chips show how many rows they would leave.
  var $search = $scope.find('.parameter-search').first();
  if($search.val() !== state.q) {
    $search.val(state.q);
  }
  $scope.find('.spec-filter-all-sections').attr('aria-pressed', state.sections.length ? 'false' : 'true')
      .find('.spec-chip-count').text(matchingOtherFilters);
  $scope.find('.spec-filter-section').each(function() {
    var code = $(this).attr('data-section');
    var pressed = state.sections.indexOf(code) !== -1;
    var sectionCount = sectionCounts[code] || 0;
    $(this).attr('aria-pressed', pressed ? 'true' : 'false')
        .find('.spec-chip-count').text(sectionCount);
    // A chip with no rows looks unavailable and ignores activation, unless it is pressed (it can always be unpressed).
    if(sectionCount === 0 && !pressed) {
      $(this).attr('aria-disabled', 'true');
    } else {
      $(this).removeAttr('aria-disabled');
    }
  });
  $scope.find('.spec-filter-only-enabled').attr('aria-checked', state.onlyEnabled ? 'true' : 'false');

  // The visible count is written on every apply; Clear all is shown only while a filter is active.
  var $count = $scope.find('.spec-filter-count').first();
  var countPattern = $count.attr('data-pattern') || '{0} of {1}';
  $count.text(countPattern.split('{0}').join(visibleTotal).split('{1}').join($rows.length))
      .toggleClass('spec-filter-count-active', filterActive);
  $scope.find('.spec-filter-clear').prop('hidden', !filterActive);

  // One announcing region only (UI-002): the summary (aria-live) carries the filters and the result count, including
  // "0 of N" when nothing matches. The empty-state block is visible text without a live role, so it is not read twice.
  $scope.find('.spec-empty').prop('hidden', !(filterActive && visibleTotal === 0));
  scheduleSpecificitySummary($scope, state, filterActive, visibleTotal, $rows.length, searchTerm !== undefined);
}

/*
 * The text written to the visually hidden .spec-filter-announce node is the only thing screen readers are told about a
 * result-count change (UI-002). While typing it is written 300 ms after the last keystroke (the rows are filtered at
 * once); every other control writes it at once. While a filter is active it holds the filters and the count; when the
 * last filter goes away it holds the restored count. The visible count (.spec-filter-count) sits outside the live
 * region.
 */
function scheduleSpecificitySummary($scope, state, filterActive, visibleTotal, total, delayed) {
  var timer = $scope.data('specSummaryTimer');
  if(timer) {
    window.clearTimeout(timer);
    $scope.removeData('specSummaryTimer');
  }
  var write = function() {
    $scope.removeData('specSummaryTimer');
    writeSpecificitySummary($scope, state, filterActive, visibleTotal, total);
  };
  if(delayed) {
    $scope.data('specSummaryTimer', window.setTimeout(write, 300));
  } else {
    write();
  }
}

function writeSpecificitySummary($scope, state, filterActive, visibleTotal, total) {
  var $announce = $scope.find('.spec-filter-announce');
  var wasActive = $scope.data('specSummaryActive') === true;

  if(filterActive) {
    $announce.text(buildSpecificitySummary($scope, state, visibleTotal, total));
  } else if(wasActive) {
    var pattern = $announce.attr('data-pattern') || '{0} of {1}';
    $announce.text(pattern.split('{0}').join(visibleTotal).split('{1}').join(total));
  }
  $scope.data('specSummaryActive', filterActive);
}

function applyPlainSearch($scope, searchTerm) {
  var term = searchTerm.toLowerCase();
  $scope.find('tbody tr.parameter').each(function() {
    var $row = $(this);
    var keyText = ($row.find('strong').text() || '').toLowerCase();
    var descText = ($row.find('small i').text() || '').toLowerCase();
    if((keyText + ' ' + descText).trim().indexOf(term) !== -1) {
      $row.show();
    } else {
      $row.hide();
    }
  });
}

function getSpecificityState($pane) {
  var state = $pane.data('specState');
  if(!state) {
    state = emptySpecificityState();
    $pane.data('specState', state);
  }
  return state;
}

function emptySpecificityState() {
  return {
    sections: [],
    onlyEnabled: false,
    q: ''
  };
}

function chipLabel($chip) {
  // The chip text without its count badge.
  return $.trim($chip.clone().children().remove().end().text());
}

function buildSpecificitySummary($pane, state, visibleTotal, total) {
  var $text = $pane.find('.spec-filter-announce');
  var groups = [];
  if(state.sections.length) {
    groups.push($pane.find('.spec-filter-section').filter(function() {
      return state.sections.indexOf($(this).attr('data-section')) !== -1;
    }).map(function() {
      return chipLabel($(this));
    }).get().join(', '));
  }
  if(state.onlyEnabled) {
    groups.push($.trim($pane.find('.spec-filter-only-enabled .spec-switch-label').text()));
  }
  if($.trim(state.q) !== '') {
    groups.push('"' + $.trim(state.q) + '"');
  }
  var pattern = $text.attr('data-pattern') || '{0} of {1}';
  var count = pattern.split('{0}').join(visibleTotal).split('{1}').join(total);
  return ($text.attr('data-prefix') || '') + ' ' + groups.join(' · ') + ' (' + count + ')';
}

/*
 * One handler for every bar control; the pane's state object is the single source of truth (FN-011..FN-014).
 * Chips and the switch are native buttons, so Space/Enter come for free.
 */
function onSpecificityFilterChange() {
  var $control = $(this);
  if($control.is('[aria-disabled="true"]')) {
    // A section chip with no rows stays focusable but does nothing; a pressed chip is never disabled.
    return;
  }
  var $pane = $control.closest('.tab-pane');
  var state = getSpecificityState($pane);

  if($control.hasClass('spec-filter-clear')) {
    $pane.data('specState', emptySpecificityState());
  } else if($control.hasClass('spec-filter-all-sections')) {
    // "All sections" is pressed when no section is selected; pressing it clears the selection.
    state.sections = [];
  } else if($control.hasClass('spec-filter-section')) {
    toggleInList(state.sections, $control.attr('data-section'));
  } else if($control.is('[role="switch"]')) {
    state.onlyEnabled = !state.onlyEnabled;
  }

  applyParameterFilters($pane);
  writeSpecificityFragment();

  if($control.hasClass('spec-filter-clear')) {
    // The "Clear all" button disappears with the filter: keep the keyboard focus on the bar.
    $pane.find('.parameter-search').first().focus();
  }
}

function toggleInList(list, value) {
  var position = list.indexOf(value);
  if(position === -1) {
    list.push(value);
  } else {
    list.splice(position, 1);
  }
}

function onSpecificityExpandCollapseAll() {
  var expand = $(this).hasClass('spec-expand-all');
  $(this).closest('.tab-pane').find('.spec-group-toggle').each(function() {
    setSpecificityGroupExpanded($(this), expand);
  });
}

/*
 * URL fragment (FN-017, DD-10): #sf-<globalUnitId>=s:<codes>;on:1;q:<encoded>, one entry per pane that has
 * a non-empty state, joined by '&'. Written with replaceState so the Back button never steps through filter clicks.
 * Anything else in the fragment is kept as it is. An unknown pane or section code is dropped without error, and so
 * is an old 'e:' part (effects were removed): parse skips it, and the rewritten fragment no longer carries it.
 */
function specificityPaneId($pane) {
  var match = /^type-\d+-(\d+)$/.exec($pane.attr('id') || '');
  return match ? match[1] : null;
}

function serializeSpecificityState(state) {
  var parts = [];
  if(state.sections.length) {
    parts.push('s:' + state.sections.join(','));
  }
  if(state.onlyEnabled) {
    parts.push('on:1');
  }
  if(state.q !== '') {
    parts.push('q:' + encodeURIComponent(state.q));
  }
  return parts.join(';');
}

function parseSpecificityState($pane, text) {
  var requested = {
    s: []
  };
  var state = emptySpecificityState();

  $.each((text || '').split(';'), function(i, part) {
    var colon = part.indexOf(':');
    var key = colon === -1 ? part : part.substring(0, colon);
    var value = colon === -1 ? '' : part.substring(colon + 1);

    if(key === 's') {
      requested.s = value.split(',');
    } else if(key === 'on') {
      state.onlyEnabled = value === '1';
    } else if(key === 'q') {
      try {
        state.q = decodeURIComponent(value);
      } catch(e) {
        state.q = '';
      }
    }
  });

  // Kept in the order of the chips; a code with no chip in this pane is dropped silently.
  state.sections = $pane.find('.spec-filter-section').map(function() {
    return $(this).attr('data-section');
  }).get().filter(function(code) {
    return requested.s.indexOf(code) !== -1;
  });
  return state;
}

function specificityFilterPanes() {
  return $('.crps-list .tab-pane').filter(function() {
    return $(this).find('.spec-filterbar').length > 0 && specificityPaneId($(this)) !== null;
  });
}

function writeSpecificityFragment() {
  if(!window.history || !window.history.replaceState) {
    return;
  }
  var segments = [];
  $.each(fragmentSegments(window.location.hash), function(i, segment) {
    if(segment.indexOf('sf-') !== 0) {
      segments.push(segment);
    }
  });
  specificityFilterPanes().each(function() {
    var serialized = serializeSpecificityState(getSpecificityState($(this)));
    if(serialized !== '') {
      segments.push('sf-' + specificityPaneId($(this)) + '=' + serialized);
    }
  });
  try {
    window.history.replaceState(null, '', window.location.pathname + window.location.search
        + (segments.length ? '#' + segments.join('&') : ''));
  } catch(e) {
    // A browser that refuses to rewrite the URL just keeps the filters in the page.
  }
}

// Splits a fragment into its '&' segments, without the leading '#'.
function fragmentSegments(fragment) {
  var segments = [];
  $.each((fragment || '').replace(/^#/, '').split('&'), function(i, segment) {
    if(segment !== '') {
      segments.push(segment);
    }
  });
  return segments;
}

function takeSpecificityFragmentFromUrl() {
  var own = [];
  var others = [];
  $.each(fragmentSegments(window.location.hash), function(i, segment) {
    (segment.indexOf('sf-') === 0 ? own : others).push(segment);
  });
  if(own.length && window.history && window.history.replaceState) {
    try {
      window.history.replaceState(null, '', window.location.pathname + window.location.search
          + (others.length ? '#' + others.join('&') : ''));
    } catch(e) {
      // The URL is left as it is; the filters are still restored from the copy taken here.
    }
  }
  return own.join('&');
}

function onSpecificityHashChange() {
  // A fragment edited by hand or a shared link pasted in the same tab. One without filter entries is not ours.
  var hasEntries = false;
  $.each(fragmentSegments(window.location.hash), function(i, segment) {
    if(segment.indexOf('sf-') === 0) {
      hasEntries = true;
    }
  });
  if(hasEntries) {
    restoreSpecificityFilters(window.location.hash);
  }
}

function restoreSpecificityFilters(fragment) {
  var entries = {};
  $.each(fragmentSegments(fragment), function(i, segment) {
    var match = /^sf-(\d+)=(.*)$/.exec(segment);
    if(match) {
      entries[match[1]] = match[2];
    }
  });

  specificityFilterPanes().each(function() {
    var $pane = $(this);
    var text = entries[specificityPaneId($pane)];
    var previous = serializeSpecificityState(getSpecificityState($pane));
    var state = text === undefined ? emptySpecificityState() : parseSpecificityState($pane, text);
    // Untouched panes are not re-filtered on load: only a restored or a changed pane is.
    if(serializeSpecificityState(state) !== '' || previous !== '') {
      $pane.data('specState', state);
      applyParameterFilters($pane);
    }
  });
}

function onSpecificityValueChange() {
  var $pane = $(this).closest('.tab-pane');
  // Only the Specificities pane has filters: Settings and Roles are left alone.
  if($pane.find('.spec-filters').length) {
    applyParameterFilters($pane);
  }
}

/*
 * CHG-SPECSECT-001 (FN-008, FN-010, DD-5): a specificity key is one row in every Global Unit block of its unit type,
 * so the chosen section is mirrored to every select of the same stored key in the page, and written once as a hidden
 * sectionAssignments['<key>'] input of the form. Only the keys changed here are posted. The row is NOT moved to
 * another group: it changes group after the save and the reload. The selects have no name, so nothing else is
 * submitted for them.
 */
function onSpecificitySectionChange() {
  var key = $(this).attr('data-key');
  var value = $(this).val();
  var $form = $(this).closest('form');

  if(!key || !$form.length) {
    return;
  }

  $('.spec-section-select').filter(function() {
    return $(this).attr('data-key') === key;
  }).each(function() {
    $(this).val(value);
    $(this).closest('tr.parameter').addClass('spec-section-changed');
  });

  var inputName = "sectionAssignments['" + key + "']";
  var $input = $form.find('input[type="hidden"].spec-section-assignment').filter(function() {
    return $(this).attr('name') === inputName;
  });
  if(!$input.length) {
    $input = $('<input type="hidden" class="spec-section-assignment" />').attr('name', inputName).appendTo($form);
  }
  $input.val(value);
}

/*
 * CHG-SPECSIMP-001 (FN-007, design 6.3): the section cell. The pencil opens the editor (the existing nameless select
 * plus Cancel); Enter or leaving the editor confirms; Esc or Cancel restores. The row is not moved: it changes group
 * after the save and the reload. The native select value is read on purpose: jQuery val() returns null for a
 * disabled selected option, and an inactive saved section is exactly that.
 */
function openSectionEditor() {
  var $field = $(this).closest('.spec-section-field');

  $field.addClass('is-editing');
  $field.find('.spec-section-select').trigger('focus');
}

function closeSectionEditor($field) {
  $field.removeClass('is-editing');
  $field.find('.spec-section-edit').trigger('focus');
}

function confirmSectionEdit($field) {
  var $select = $field.find('.spec-section-select');
  var select = $select[0];
  var saved = $select.attr('data-saved') || '';
  var value = select.value;

  if(!$field.hasClass('is-editing')) {
    return;
  }
  closeSectionEditor($field);
  if(value === saved) {
    return;
  }

  var text = value === '' ? ($select.attr('data-text-other') || '') : $.trim(select.options[select.selectedIndex].text);
  onSpecificitySectionChange.call(select);
  $('.spec-section-select').filter(function() {
    return $(this).attr('data-key') === $select.attr('data-key');
  }).each(function() {
    $(this).attr('data-saved', value);
    $(this).closest('.spec-section-field').find('.spec-section-name').text(text);
  });
  markParametersDirty();
}

function restoreSectionEdit($field) {
  var $select = $field.find('.spec-section-select');

  if(!$field.hasClass('is-editing')) {
    return;
  }
  $select[0].value = $select.attr('data-saved') || '';
  closeSectionEditor($field);
}

function onSectionEditorKeydown(event) {
  var key = event.key || '';
  var $field = $(this).closest('.spec-section-field');

  if(key === 'Escape' || key === 'Esc' || event.which === 27) {
    event.preventDefault();
    event.stopPropagation();
    restoreSectionEdit($field);
  } else if((key === 'Enter' || event.which === 13) && $(event.target).is('.spec-section-select')) {
    // Chrome submits the form implicitly on Enter in a focused select (P-16): Enter only confirms.
    event.preventDefault();
    event.stopPropagation();
    confirmSectionEdit($field);
  }
}

function onSectionEditorFocusout(event) {
  var related = event.relatedTarget || (event.originalEvent && event.originalEvent.relatedTarget);

  // Focus moving between the select and Cancel stays inside the editor: nothing happens.
  if(related && $.contains(this, related)) {
    return;
  }
  confirmSectionEdit($(this).closest('.spec-section-field'));
}

function onSectionCancel() {
  restoreSectionEdit($(this).closest('.spec-section-field'));
}

function preventSectionCancelFocusLoss(event) {
  // Keeps focus in the editor, so pressing Cancel is not read as leaving it (Safari does not focus a button on click).
  event.preventDefault();
}

function toggleSpecificityGroup() {
  var $button = $(this);
  setSpecificityGroupExpanded($button, $button.attr('aria-expanded') !== 'true');
}

function setSpecificityGroupExpanded($button, expand) {
  var $body = $('#' + $button.attr('aria-controls'));

  if(expand) {
    $body.show();
  } else {
    $body.hide();
  }
  $button.attr('aria-expanded', expand ? 'true' : 'false');
  $button.find('.spec-group-icon').toggleClass('glyphicon-chevron-down', expand)
      .toggleClass('glyphicon-chevron-right', !expand);
}

function toggleSpecificityPreview() {
  var $button = $(this);
  var $panel = $('#' + $button.attr('aria-controls'));
  var expanded = $button.attr('aria-expanded') === 'true';

  if(expanded) {
    $panel.hide();
  } else {
    $panel.show();
  }
  $button.attr('aria-expanded', expanded ? 'false' : 'true');
}

// The thumbnail link that opened the viewer: focus returns to it when the viewer closes (FN-002).
var specPreviewOpener = null;

function openSpecificityViewer(event) {
  var dialog = $('.spec-preview-viewer')[0];
  var $link = $(this);
  var $figures;
  var $slots;

  // A modified or non-primary click, or a browser without <dialog>, follows the link to the image file (FN-003).
  if(event.ctrlKey || event.metaKey || event.shiftKey || event.altKey || (event.button && event.button !== 0)
      || !dialog || typeof dialog.showModal !== 'function') {
    return;
  }
  event.preventDefault();
  // The images come from the panel next to the clicked link, so another row's images cannot be shown (DD-3).
  $figures = $link.closest('.spec-preview').find('.spec-preview-figure');
  $slots = $(dialog).find('.spec-preview-viewer__figure');
  $slots.each(function(index) {
    var $figure = $figures.eq(index);
    var $image = $figure.find('.spec-preview-img');

    $(this).find('.spec-preview-viewer__caption').text($figure.find('.spec-preview-caption').text());
    // The image is created on open, after the caption, and replaced each time so a slot never holds two
    // (validation R1: an empty <img> in the template is a broken-image finding).
    $(this).find('.spec-preview-viewer__img').remove();
    $('<img class="spec-preview-viewer__img" />').attr({
      'src': $image.attr('src'),
      'alt': $image.attr('alt')
    }).appendTo(this);
  });
  $(dialog).find('.spec-preview-viewer__name')
      .text($.trim($link.closest('tr.parameter').find('strong').first().text()));
  specPreviewOpener = $link[0];
  $('body').addClass('spec-preview-viewer-open');
  dialog.showModal();
}

function closeSpecificityViewer() {
  var dialog = $('.spec-preview-viewer')[0];

  if(dialog && dialog.open) {
    dialog.close();
  }
}

function onSpecificityViewerBackdropClick(event) {
  // The dialog has no padding, so a click whose target is the dialog itself landed on the backdrop.
  if(event.target === this) {
    closeSpecificityViewer();
  }
}

function onSpecificityViewerCancel(event) {
  // Esc: the viewer closes and nothing else reacts to it (the section editor listens on its own element only).
  event.preventDefault();
  closeSpecificityViewer();
}

function onSpecificityViewerClosed() {
  $('body').removeClass('spec-preview-viewer-open');
  if(specPreviewOpener) {
    specPreviewOpener.focus();
  }
}

/*
 * DataTables setup for the parameters tables, using the same table format as the evidencies popup
 * (relationsPopupMacro.ftl / projectContributionsCrpList.js).
 *
 * IMPORTANT (developers): paging, searching and the length menu are intentionally OFF. DataTables detaches the
 * rows it is not drawing from the DOM, and every row here carries the form inputs of one CustomParameter. A
 * detached row is not submitted, and CrpParametersAction.save() DELETES every DB custom parameter missing from
 * the submitted list, so paging or DataTables' own search would silently wipe parameters on save. Sorting is
 * safe because it only reorders the rows that are already in the tbody. The search box above the table is the
 * custom one in filterParametersBySearch(), which only shows/hides rows and never removes them.
 */
function initializeParametersTables($container) {
  if(!$.fn.dataTable) {
    return;
  }
  $container.find('table.parametersTable').each(function() {
    var $table = $(this);
    if($.fn.dataTable.isDataTable($table)) {
      return;
    }
    $table.DataTable({
      "bPaginate": false, // Keep every row in the DOM: see the note above
      "bLengthChange": false,
      "bFilter": false, // The custom parameter search is used instead
      "bInfo": false,
      "bSort": true, // This option enables the sort of contents by columns
      "bAutoWidth": false, // This option enables the auto adjust columns width
      "order": [
        [0, 'asc']
      ],
      aoColumnDefs: [
        {
          orderDataType: "parameter-value",
          aTargets: [1]
        }
      ]
    });
  });
}

/*
 * The value column holds form controls instead of text, so DataTables is told how to read each cell: the checked
 * radio for booleans, the selected option for the role selects and the typed text for the remaining inputs.
 */
function registerParameterValueOrder() {
  if(!$.fn.dataTable) {
    return;
  }
  $.fn.dataTable.ext.order['parameter-value'] = function(settings, colIndex) {
    return this.api().column(colIndex, {
      order: 'index'
    }).nodes().map(function(cell) {
      var $cell = $(cell);

      var $checkedRadio = $cell.find('input[type="radio"]:checked');
      if($checkedRadio.length) {
        return $checkedRadio.val() === 'true' ? 'Yes' : 'No';
      }

      var $select = $cell.find('select');
      if($select.length) {
        return ($select.find('option:selected').text() || '').trim();
      }

      var $input = $cell.find('input[type="text"], input:not([type]), textarea');
      if($input.length) {
        return ($input.val() || '').trim();
      }

      return ($cell.text() || '').trim();
    });
  };
}

function addParameter() {
  var $item = $('#parameter-template').clone(true).removeAttr('id');
  var $list = $(this).parents('.crpParameters').find("table tbody");
  // Adding item to the list
  $list.append($item);
  // Update Indexes
  updateParametersIndexes();
  // Show item
  $item.show('slow');
}

function removeParameter() {
  var $parent = $(this).parents('tr');
  $parent.hide('slow', function() {
    $parent.remove();
    updateParametersIndexes();
  });
}

/*
 * WARNING (developers): this renumbers rows by their position in the DOM. That is only valid for the flat tables
 * of Settings and Roles. On the Specificities tab the rows sit in several group tables and keep the index of the
 * Global Unit's full parameter list, so renumbering them by DOM order would remap values to the wrong parameters.
 * Do not call it for a Specificities row without reworking it first.
 */
function updateParametersIndexes() {
  $('.crpParameters').each(function(i,crpParameters) {
    $(crpParameters).find('.parameter').each(function(j,parameter) {
      $(parameter).setNameIndexes(1, i);
      $(parameter).setNameIndexes(2, j);
    });
  });
}

/*
 * Save state (CHG-SUPREDES-001 UI-006, DD-3): clean when the page loads, dirty after the first edit, announced once
 * through the live region. The texts are rendered by the server in the state element. A reload resets it, and an edit
 * that is undone still reads dirty.
 */
function markParametersDirty() {
  var $state = $('.crpParametersForm [data-crpp-save-state]');
  if($state.length === 0 || $state.attr('data-crpp-save-state') === 'dirty') {
    return;
  }
  var text = $state.attr('data-text-dirty') || '';
  $state.attr('data-crpp-save-state', 'dirty');
  $state.find('.crpp-saveBar__text').text(text);
  $('.crpParametersForm .crpp-live').text(text);
}
