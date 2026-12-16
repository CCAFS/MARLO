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

}

function attachEvents() {

  $('.addParameter').on('click', addParameter);
  $('.removeParameter').on('click', removeParameter);
  $('.parameter-search').on('input', filterParametersBySearch);
  // CHG-SPECPREV-001: Specificities tab controls. Delegated, so they cover every Global Unit block.
  // CHG-SPECSECT-001 T08: the effect chips (aria-pressed) and the switch (aria-checked) replaced the checkboxes.
  $('.crps-list').on('click', '.spec-filter-effect, .spec-filter-only-enabled', onSpecificityFilterChange);
  // "Only enabled" is re-evaluated when a row's value changes (AC-003).
  $('.crps-list').on('change', 'tr.parameter input[type="radio"]', onSpecificityValueChange);
  $('.crps-list').on('click', '.spec-group-toggle', toggleSpecificityGroup);
  // CHG-SPECSECT-001: moving a specificity to another section (FN-008, FN-010).
  $('.crps-list').on('change', '.spec-section-select', onSpecificitySectionChange);
  $('.crps-list').on('click', '.spec-preview-toggle', toggleSpecificityPreview);
  // The tables live inside collapsed blocks and hidden tabs, so each one is initialized the first time it
  // becomes visible instead of initializing every CRP table on page load.
  $('.crpParameters').on('shown.bs.tab', 'a[data-toggle="tab"]', function() {
    initializeParametersTables($($(this).attr('href')));
  });

  $('.blockTitle.closed').on('click', function() {
    if($(this).hasClass('closed')) {
      $('.blockContent').slideUp();
      $('.blockTitle').removeClass('opened').addClass('closed');
      $(this).removeClass('closed').addClass('opened');
    } else {
      $(this).removeClass('opened').addClass('closed');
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

  applyParameterFilters($target, ($(this).val() || '').toLowerCase());
}

/*
 * CHG-SPECPREV-001: single visibility pass over the rows of $scope (a pane or a table).
 * A row is visible when the search term matches AND it carries every selected effect AND ("Only enabled" is off
 * OR its checked radio is true). Settings and Roles have no filter controls, so for them this is the plain
 * search they always had.
 *
 * IMPORTANT (developers): rows, group sections and previews are only ever shown or hidden here, never removed,
 * detached, emptied or cloned. A hidden row still submits its inputs, and CrpParametersAction.save() deletes
 * every custom parameter missing from the submitted list (see the note on initializeParametersTables).
 * When searchTerm is omitted it is read from the search box of the pane.
 */
function applyParameterFilters($scope, searchTerm) {
  if(searchTerm === undefined) {
    searchTerm = ($scope.find('.parameter-search').first().val() || '').toLowerCase();
  }

  var effects = $scope.find('.spec-filter-effect[aria-pressed="true"]').map(function() {
    return $(this).attr('data-effect');
  }).get();
  var onlyEnabled = $scope.find('.spec-filter-only-enabled').attr('aria-checked') === 'true';
  var filterActive = searchTerm !== '' || effects.length > 0 || onlyEnabled;

  $scope.find('tbody tr.parameter').each(function() {
    var $row = $(this);
    var keyText = ($row.find('strong').text() || '').toLowerCase();
    var descText = ($row.find('small i').text() || '').toLowerCase();
    var fullText = (keyText + ' ' + descText).trim();
    var visible = fullText.indexOf(searchTerm) !== -1;

    if(visible && effects.length) {
      var rowEffects = $row.find('.spec-chip').map(function() {
        return $(this).attr('data-effect');
      }).get();
      visible = effects.every(function(effect) {
        return rowEffects.indexOf(effect) !== -1;
      });
    }

    if(visible && onlyEnabled) {
      visible = $row.find('input[type="radio"]:checked').val() === 'true';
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
}

function onSpecificityFilterChange() {
  // Chips toggle aria-pressed, the switch toggles aria-checked. Native buttons give Space/Enter for free.
  var $control = $(this);
  var attribute = $control.is('[role="switch"]') ? 'aria-checked' : 'aria-pressed';
  $control.attr(attribute, $control.attr(attribute) === 'true' ? 'false' : 'true');
  applyParameterFilters($(this).closest('.tab-pane'));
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

function toggleSpecificityGroup() {
  var $button = $(this);
  var $body = $('#' + $button.attr('aria-controls'));
  var expanded = $button.attr('aria-expanded') === 'true';

  if(expanded) {
    $body.hide();
  } else {
    $body.show();
  }
  $button.attr('aria-expanded', expanded ? 'false' : 'true');
  $button.find('.spec-group-icon').toggleClass('glyphicon-chevron-down', !expanded)
      .toggleClass('glyphicon-chevron-right', expanded);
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