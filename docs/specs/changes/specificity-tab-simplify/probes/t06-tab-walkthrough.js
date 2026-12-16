/*
 * CHG-SPECSIMP-001 T06 walkthrough: AC-001 (FN-001) on the Specificities tab of PTF Parameters.
 * Derived from changes/specificity-sections/probes/t09-filter-walkthrough.js without its effect steps.
 * Browser-console script for a super admin: open one Global Unit block and its Specificities tab, leave the page as it
 * loaded (no filters, no edits), paste the file and press Enter. It contains no addresses, names, paths or credentials.
 * It prints one PASS / FAIL / INCONCLUSIVE line per check and leaves the filters cleared. It never saves.
 *
 * Every expected count is recomputed from the DOM (the row's group section, the row's name and description text, the
 * checked radio), never from the page script's own state, so the page cannot grade itself.
 *
 * Falsifiers (each one makes a named check FAIL):
 *   - an effect button or an effect chip put back in the template -> E1;
 *   - sections combined with AND instead of OR -> S2 (two sections must show n(S1) + n(S2) rows, above zero);
 *   - the switch or the search ignored by the section filter -> S3 (must equal the independent intersection);
 *   - .spec-chip removed or restyled -> Y1 (computed border-top colour, background and radius against the pre-flight).
 */
(function() {
  var BASE_CHIP = {borderTop: 'rgb(203, 213, 222)', background: 'rgb(255, 255, 255)', radius: '999px'};
  var results = [];

  function report(status, id, detail) {
    results.push(status);
    console.log(status + '  ' + id + '  ' + detail);
  }

  var $p = $('.crps-list .tab-pane').filter(function() {
    return $(this).find('.spec-filterbar').length > 0 && $(this).is(':visible');
  }).first();
  if(!$p.length) {
    console.log('FAIL  setup  no visible Specificities pane: open a Global Unit block and its Specificities tab first');
    return;
  }
  var $rows = $p.find('tbody tr.parameter');
  var total = $rows.length;
  var infos = $rows.map(function() {
    var $r = $(this);
    return {
      section: $r.closest('.spec-group').attr('data-section'),
      text: (($r.find('strong').text() || '') + ' ' + ($r.find('small i').text() || '')).toLowerCase(),
      enabled: $r.find('input[type="radio"]:checked').val() === 'true'
    };
  }).get();

  function shown() {
    return $rows.filter(function() {
      return this.style.display !== 'none';
    }).length;
  }

  function expected(f) {
    return infos.filter(function(r) {
      return (!f.sections.length || f.sections.indexOf(r.section) !== -1) && (!f.onlyEnabled || r.enabled)
          && (!f.q || r.text.indexOf(f.q) !== -1);
    }).length;
  }

  function chip(code) {
    return $p.find('.spec-filter-section').filter(function() {
      return $(this).attr('data-section') === code;
    });
  }

  function clear() {
    var $b = $p.find('.spec-filter-clear');
    if($b.is(':visible')) {
      $b.click();
    }
  }

  clear();
  // E1: no effect control or effect chip anywhere on the page.
  var effects = $('.spec-filter-effect, .spec-filter-effects, [data-effect], .spec-chips').length;
  report(effects === 0 ? 'PASS' : 'FAIL', 'E1', 'effect buttons, effect chips and their rows on the page: ' + effects);

  // W1: the switch filters to enabled rows.
  $p.find('.spec-filter-only-enabled').click();
  var nOn = shown();
  var eOn = expected({sections: [], onlyEnabled: true, q: ''});
  report(nOn === eOn && eOn > 0 && eOn < total ? 'PASS' : 'FAIL', 'W1',
      'switch on: ' + nOn + ' shown, ' + eOn + ' expected of ' + total + ', aria-checked='
      + $p.find('.spec-filter-only-enabled').attr('aria-checked'));
  $p.find('.spec-filter-only-enabled').click();

  // S1: each section chip's count equals its rows.
  var codes = $p.find('.spec-filter-section').map(function() {
    return $(this).attr('data-section');
  }).get();
  var badCounts = codes.filter(function(c) {
    return Number(chip(c).find('.spec-chip-count').text()) !== expected({sections: [c], onlyEnabled: false, q: ''});
  });
  report(badCounts.length === 0 && codes.length > 1 ? 'PASS' : 'FAIL', 'S1',
      codes.length + ' section chips, counts wrong for: [' + badCounts.join(',') + ']');

  // S2: two sections are combined with OR.
  var bySize = codes.slice().sort(function(a, b) {
    return expected({sections: [b], onlyEnabled: false, q: ''}) - expected({sections: [a], onlyEnabled: false, q: ''});
  });
  var s = [bySize[0], bySize[1]];
  chip(s[0]).click();
  chip(s[1]).click();
  var n2 = shown();
  var e2 = expected({sections: [s[0]], onlyEnabled: false, q: ''}) + expected({sections: [s[1]], onlyEnabled: false, q: ''});
  report(n2 === e2 && n2 > 0 ? 'PASS' : 'FAIL', 'S2', 'sections ' + s.join('+') + ': ' + n2 + ' shown, n(S1)+n(S2)=' + e2);

  // S3: sections AND search AND switch; the combination must be smaller than each filter alone and than each pair
  // that drops one filter, so a page ignoring the switch or the search cannot match it.
  var words = ['active', 'system', 'project', 'deliverable', 'report'];
  var chosen = null;
  words.forEach(function(w) {
    if(chosen) {
      return;
    }
    var c = {sections: s, onlyEnabled: true, q: w};
    var e = expected(c);
    if(e > 0 && e < expected({sections: s, onlyEnabled: false, q: ''}) && e < expected({sections: [], onlyEnabled: true, q: ''})
        && e < expected({sections: [], onlyEnabled: false, q: w}) && e < expected({sections: s, onlyEnabled: false, q: w})
        && e < expected({sections: s, onlyEnabled: true, q: ''})) {
      chosen = c;
    }
  });
  if(!chosen) {
    report('INCONCLUSIVE', 'S3', 'no search word makes the combination smaller than each filter alone and each pair on this pane');
  } else {
    $p.find('.parameter-search').first().val(chosen.q).trigger('input');
    $p.find('.spec-filter-only-enabled').click();
    var n3 = shown();
    var e3 = expected(chosen);
    report(n3 === e3 ? 'PASS' : 'FAIL', 'S3', 'sections ' + s.join('+') + ' + switch + "' + chosen.q + '": ' + n3
        + ' shown, ' + e3 + ' expected');
    var badGroups = $p.find('.spec-group').filter(function() {
      var has = $(this).find('tbody tr.parameter').filter(function() {
        return this.style.display !== 'none';
      }).length > 0;
      return this.style.display === 'none' ? has : !has;
    }).length;
    report(badGroups === 0 ? 'PASS' : 'FAIL', 'S4', 'groups shown only when they have visible rows (' + badGroups + ' wrong)');
  }

  // The summary text is debounced (300 ms), so the remaining checks wait.
  setTimeout(function() {
    var summaryShown = !$p.find('.spec-filter-summary-body').prop('hidden');
    var summaryText = $p.find('.spec-filter-summary-text').text();
    report(summaryShown && (!chosen || summaryText.indexOf('"' + chosen.q + '"') !== -1) ? 'PASS' : 'FAIL', 'U1',
        'summary: ' + summaryText);
    var hash = window.location.hash;
    report(/sf-\d+=s:/.test(hash) && hash.indexOf('e:') === -1 ? 'PASS' : 'FAIL', 'U2', 'fragment ' + hash + ' (no e:)');

    $p.find('.parameter-search').first().val('zzzz-no-such-parameter').trigger('input');
    report(shown() === 0 && !$p.find('.spec-empty').prop('hidden') ? 'PASS' : 'FAIL', 'U3', 'empty state when nothing matches');

    var $groups = $p.find('.spec-group');
    $p.find('.spec-collapse-all').click();
    var collapsed = $p.find('.spec-group-toggle[aria-expanded="false"]').length === $groups.length;
    $p.find('.spec-expand-all').click();
    var expanded = $p.find('.spec-group-toggle[aria-expanded="true"]').length === $groups.length;
    report(collapsed && expanded ? 'PASS' : 'FAIL', 'U4', 'Collapse all then Expand all reach all ' + $groups.length + ' groups');

    clear();
    report(shown() === total && !/sf-\d+=/.test(window.location.hash) ? 'PASS' : 'FAIL', 'U5',
        'Clear all: ' + shown() + ' of ' + total + ' shown, fragment ' + (window.location.hash || 'none'));

    // Y1: the section chips keep the shared chip style (computed, not class presence).
    var cs = window.getComputedStyle(chip(codes[0])[0]);
    var style = {borderTop: cs.borderTopColor, background: cs.backgroundColor, radius: cs.borderTopLeftRadius};
    report(style.borderTop === BASE_CHIP.borderTop && style.background === BASE_CHIP.background
        && style.radius === BASE_CHIP.radius ? 'PASS' : 'FAIL', 'Y1', 'section chip style ' + JSON.stringify(style));

    var summary = results.reduce(function(acc, r) {
      acc[r] = (acc[r] || 0) + 1;
      return acc;
    }, {});
    console.log('T06 WALKTHROUGH DONE ' + JSON.stringify(summary));
    window.__t06Walkthrough = {summary: summary, total: total};
  }, 600);
})();
