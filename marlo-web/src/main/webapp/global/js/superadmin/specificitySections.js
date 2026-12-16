$(document).ready(initSpecificitySections);

/*
 * Specificity sections screen (CHG-SPECSECT-001 FN-004, FN-005, FN-006, UI-002).
 * Every stored row stays in the form and is posted on every save, in the shown order: the posted order becomes the
 * sort order on the server. There is no delete control, a section is only deactivated.
 */

function initSpecificitySections() {
  var $form = $('.specificitySectionsForm');
  if ($form.length === 0) {
    return;
  }

  $form.on('click', '.spsec-up', function() {
    moveSection($(this).closest('.spsec-row'), -1, $(this));
  });
  $form.on('click', '.spsec-down', function() {
    moveSection($(this).closest('.spsec-row'), 1, $(this));
  });
  $form.on('click', '.spsec-switch', toggleSectionActive);
  $form.on('click', '.spsec-add', addSection);
  $form.on('submit', updateSectionIndexes);
  $form.on('input', '.spsec-name-input, .spsec-desc-input', markSectionsDirty);

  updateSectionIndexes();
}

/*
 * Save state (CHG-SUPREDES-001 UI-002, DD-3): clean when the page loads, dirty after the first edit. The texts are
 * rendered by the server in the state element; the transition is announced once through the live region. A reload
 * resets it, and an edit that is undone still reads dirty.
 */
function markSectionsDirty() {
  var $state = $('.specificitySectionsForm [data-spsec-save-state]');
  if ($state.length === 0 || $state.attr('data-spsec-save-state') === 'dirty') {
    return;
  }
  var text = $state.attr('data-text-dirty') || '';
  $state.attr('data-spsec-save-state', 'dirty');
  $state.find('.spsec-saveBar__text').text(text);
  // The move, add and toggle handlers announce their own result: queue the state after it so neither is lost
  window.setTimeout(function() {
    announceSection(text);
  }, 600);
}

function sectionRows() {
  return $('.specificitySectionsForm .spsec-list > .spsec-row');
}

function announceSection(text) {
  $('.specificitySectionsForm .spsec-live').text(text);
}

function liveTemplate(name, values) {
  var text = $('.specificitySectionsForm .spsec-live').attr('data-tpl-' + name) || '';
  $.each(values, function(i, value) {
    text = text.split('{' + i + '}').join(String(value));
  });
  return text;
}

function moveSection($row, step, $button) {
  var $target = step < 0 ? $row.prev('.spsec-row') : $row.next('.spsec-row');
  if ($target.length === 0) {
    return;
  }
  if (step < 0) {
    $row.insertBefore($target);
  } else {
    $row.insertAfter($target);
  }
  updateSectionIndexes();

  // Keep keyboard focus on a usable control of the moved row: the same button, or its sibling at either end
  if ($button.prop('disabled')) {
    $row.find('.spsec-move:not(:disabled)').first().focus();
  } else {
    $button.focus();
  }
  announceSection(liveTemplate('moved', [ $row.index() + 1, sectionRows().length ]));
  markSectionsDirty();
}

function toggleSectionActive() {
  var $switch = $(this);
  if ($switch.prop('disabled')) {
    return;
  }
  var $row = $switch.closest('.spsec-row');
  var active = $switch.attr('aria-checked') !== 'true';
  var $live = $('.specificitySectionsForm .spsec-live');
  $switch.attr('aria-checked', active ? 'true' : 'false');
  $switch.find('.spsec-switch-text').text($live.attr(active ? 'data-label-active' : 'data-label-inactive'));
  $row.find('.spsec-active').val(active ? 'true' : 'false');
  $row.toggleClass('is-inactive', !active);
  markSectionsDirty();
}

function addSection() {
  var $item = $('#specificitySection-template').clone().removeAttr('id');
  $item.find('.spsec-id').val('');
  $item.find('.spsec-code-input, .spsec-name-input, .spsec-desc-input').val('');
  $item.find('.spsec-new-badge').prop('hidden', false);
  $('.specificitySectionsForm .spsec-list').append($item);
  $('.specificitySectionsForm .spsec-empty').prop('hidden', true);
  updateSectionIndexes();
  $item.find('.spsec-code-input').focus();
  announceSection(liveTemplate('added', [ sectionRows().length ]));
  markSectionsDirty();
}

/* Recompute the row index in every field name, and the state of the move buttons (the updateIndexes pattern) */
function updateSectionIndexes() {
  var $rows = sectionRows();
  $rows.each(function(i, row) {
    var $row = $(row);
    $row.find('[name]').each(function() {
      $(this).setNameIndex(1, i);
    });
    // The macro does not render maxlength or a label: keep the column limits and the label targets here
    $row.find('.spsec-code-input').attr('maxlength', 50);
    $row.find('.spsec-name-input').attr('maxlength', 100);
    $row.find('.spsec-label-code').attr('for', $row.find('.spsec-code-input').attr('id'));
    $row.find('.spsec-label-name').attr('for', $row.find('.spsec-name-input').attr('id'));
    $row.find('.spsec-up').prop('disabled', i === 0);
    $row.find('.spsec-down').prop('disabled', i === $rows.length - 1);
  });
  $('.specificitySectionsForm .spsec-empty').prop('hidden', $rows.length > 0);
}
