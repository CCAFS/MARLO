/*
 * CHG-SPECSECT-001 T09 walkthrough: AC-006 (FN-011..FN-016) and AC-007 (FN-017).
 * Browser-console script, run on the Parameters screen of a super admin (Specificities tab of one Global Unit block).
 * It contains no addresses, names, paths or credentials.
 *
 * How to run (stage 1, then stage 2 after the reload the script triggers):
 *   1. Open one Global Unit block, its Specificities tab, and leave the page as it loaded (no filters, no edits).
 *   2. Paste this whole file into the console and press Enter. It prints one PASS / FAIL / INCONCLUSIVE line per check,
 *      then reloads the page.
 *   3. After the reload, paste the file again. It detects the stored stage-1 result and runs stage 2 (AC-007).
 * Options (edit CONFIG below): section codes, effect codes and search text to combine. Defaults aim at the AC text
 * (two sections, "validation", "gender"). When that combination is not conclusive on the pane (zero rows, or not fewer than
 * each filter alone) the script picks the first conclusive combination by itself and prints which one it used.
 *
 * Every expected count is recomputed from the DOM (row text, the row's group section, the row's effect chips, the checked
 * radio), never from the state object the page script keeps, so the page script cannot grade itself.
 *
 * INCONCLUSIVE (never PASS): a combination that cannot tell a right answer from a wrong one. The AC-006 combination must
 * leave fewer rows than each of its filters alone and more than zero; on a pane where every row matches, or where the
 * combination is empty, the check reports INCONCLUSIVE and says which count was wrong, so pick another combination.
 *
 * Falsifiers (each one makes a named check FAIL):
 *   F1 "sections combined with AND": with two sections selected the page would show 0 rows. Checks A2 and B1 compare the
 *      two-section count with n(S1) + n(S2) recomputed from the DOM and require it to be above zero; the AC-006
 *      combination (B1) must equal the independently computed intersection of the four filters, which is above zero.
 *   F2 "fragment written with pushState": check C1 counts history.pushState calls (must be 0) and C2 compares
 *      history.length before and after all the clicks (must not grow); Back would otherwise step through every click.
 */
(function() {
  var CONFIG = {
    sections: ['projects', 'deliverables'],
    effects: ['validation'],
    search: 'gender'
  };
  var STORE = 'specSectProbeT09';
  var results = [];

  function report(status, id, detail) {
    results.push(status);
    console.log(status + '  ' + id + '  ' + detail);
  }

  function pane() {
    var panes = $('.crps-list .tab-pane').filter(function() {
      return $(this).find('.spec-filterbar').length > 0 && $(this).is(':visible');
    });
    return panes.first();
  }

  function rowsOf($p) {
    return $p.find('tbody tr.parameter');
  }

  // Visible = the row's own inline display is not none (a collapsed group or block would hide it by an ancestor).
  function shown($p) {
    return rowsOf($p).filter(function() {
      return this.style.display !== 'none';
    }).length;
  }

  function rowInfo($row) {
    var effects = $row.find('.spec-chip').map(function() {
      return $(this).attr('data-effect');
    }).get();
    return {
      section: $row.closest('.spec-group').attr('data-section'),
      text: (($row.find('strong').text() || '') + ' ' + ($row.find('small i').text() || '')).toLowerCase(),
      effects: effects,
      enabled: $row.find('input[type="radio"]:checked').val() === 'true'
    };
  }

  // Row facts read once from the DOM (section, text, effects, checked radio), so a search over combinations stays fast.
  var infoCache = null;

  function infos($p) {
    if(!infoCache) {
      infoCache = rowsOf($p).map(function() {
        return rowInfo($(this));
      }).get();
    }
    return infoCache;
  }

  // Independent expectation: AND between types, OR within sections and within effects.
  function expected($p, f) {
    var n = 0;
    var term = $.trim(f.q || '').toLowerCase();
    infos($p).forEach(function(r) {
      var ok = (!f.sections.length || f.sections.indexOf(r.section) !== -1)
          && (!f.effects.length || f.effects.some(function(e) {
            return r.effects.indexOf(e) !== -1;
          }))
          && (!f.onlyEnabled || r.enabled)
          && r.text.indexOf(term) !== -1;
      if(ok) {
        n++;
      }
    });
    return n;
  }

  function none(sections, effects, q) {
    return {sections: sections, effects: effects, onlyEnabled: false, q: q};
  }

  // A combination can tell right from wrong only when it leaves 1 or more rows and fewer than each filter alone.
  function conclusive($p, c) {
    var e = expected($p, c);
    return e > 0 && e < expected($p, none(c.sections, [], '')) && e < expected($p, none([], c.effects, ''))
        && e < expected($p, none([], [], c.q));
  }

  // The configured combination if it is conclusive here, else the first conclusive one found automatically.
  function chooseCombo($p, present) {
    var cfg = {sections: CONFIG.sections.filter(function(c) {
      return present.indexOf(c) !== -1;
    }), effects: CONFIG.effects, onlyEnabled: false, q: CONFIG.search};
    if(cfg.sections.length >= 2 && conclusive($p, cfg)) {
      return {combo: cfg, source: 'configured'};
    }
    var bySize = present.slice().sort(function(a, b) {
      return expected($p, none([b], [], '')) - expected($p, none([a], [], ''));
    }).slice(0, 5);
    var allEffects = $p.find('.spec-filter-effect').map(function() {
      return $(this).attr('data-effect');
    }).get();
    var freq = {};
    infos($p).forEach(function(r) {
      r.text.split(/[^a-z0-9]+/).forEach(function(w) {
        if(w.length >= 4) {
          freq[w] = (freq[w] || 0) + 1;
        }
      });
    });
    var words = Object.keys(freq).sort(function(a, b) {
      return freq[b] - freq[a];
    }).slice(0, 120);
    for(var i = 0; i < bySize.length; i++) {
      for(var j = i + 1; j < bySize.length; j++) {
        for(var k = 0; k < allEffects.length; k++) {
          for(var w = 0; w < words.length; w++) {
            var c = {sections: [bySize[i], bySize[j]], effects: [allEffects[k]], onlyEnabled: false, q: words[w]};
            if(conclusive($p, c)) {
              return {combo: c, source: 'automatic (the configured combination is not conclusive on this pane)'};
            }
          }
        }
      }
    }
    return null;
  }

  function clickClear($p) {
    var $b = $p.find('.spec-filter-clear');
    if($b.is(':visible')) {
      $b.click();
    }
  }

  function chip($p, cls, attr, value) {
    return $p.find('.' + cls).filter(function() {
      return $(this).attr(attr) === value;
    });
  }

  function paneId($p) {
    return /^type-\d+-(\d+)$/.exec($p.attr('id'))[1];
  }

  function fragmentOf($p) {
    var id = paneId($p);
    var m = new RegExp('(?:^#|&)sf-' + id + '=([^&]*)').exec(window.location.hash);
    return m ? m[1] : null;
  }

  function stage1() {
    var $p = pane();
    if(!$p.length) {
      console.log('FAIL  setup  no visible Specificities pane with a filter bar: open a Global Unit block first');
      return;
    }
    clickClear($p);
    var total = rowsOf($p).length;
    var pushes = 0;
    var origPush = window.history.pushState;
    window.history.pushState = function() {
      pushes++;
      return origPush.apply(this, arguments);
    };
    var historyBefore = window.history.length;

    infoCache = null;
    var present = $p.find('.spec-filter-section').map(function() {
      return $(this).attr('data-section');
    }).get();
    var chosen = chooseCombo($p, present);
    if(!chosen) {
      report('INCONCLUSIVE', 'setup', 'no combination of two sections, one effect and a search word leaves fewer rows than each '
          + 'filter alone on this pane; use a pane with more rows');
      window.history.pushState = origPush;
      return;
    }
    var sections = chosen.combo.sections;
    var effects = chosen.combo.effects;
    var q = chosen.combo.q;
    console.log('pane rows=' + total + ' combination (' + chosen.source + '): sections=' + sections.join('+')
        + ' effects=' + effects.join('+') + ' q="' + q + '"');

    // A1/A2: sections alone, OR within the section filter (F1).
    chip($p, 'spec-filter-section', 'data-section', sections[0]).click();
    var n1 = shown($p);
    chip($p, 'spec-filter-section', 'data-section', sections[1]).click();
    var n12 = shown($p);
    var e1 = expected($p, {sections: [sections[0]], effects: [], onlyEnabled: false, q: ''});
    var e2 = expected($p, {sections: [sections[1]], effects: [], onlyEnabled: false, q: ''});
    report(n1 === e1 ? 'PASS' : 'FAIL', 'A1', 'one section: ' + n1 + ' shown, ' + e1 + ' expected');
    if(e1 + e2 === 0) {
      report('INCONCLUSIVE', 'A2', 'both sections are empty here; pick sections with rows');
    } else {
      report(n12 === e1 + e2 && n12 > 0 ? 'PASS' : 'FAIL', 'A2 (falsifier F1: AND across sections)',
          'two sections: ' + n12 + ' shown, n(S1)+n(S2)=' + (e1 + e2));
    }
    clickClear($p);

    // A3: effects alone, OR within the effect filter.
    var allEffects = $p.find('.spec-filter-effect').map(function() {
      return $(this).attr('data-effect');
    }).get();
    if(allEffects.length >= 2) {
      var pair = allEffects.slice(0, 2);
      chip($p, 'spec-filter-effect', 'data-effect', pair[0]).click();
      chip($p, 'spec-filter-effect', 'data-effect', pair[1]).click();
      var nU = shown($p);
      var eU = expected($p, {sections: [], effects: pair, onlyEnabled: false, q: ''});
      var eA = expected($p, {sections: [], effects: [pair[0]], onlyEnabled: false, q: ''});
      var eB = expected($p, {sections: [], effects: [pair[1]], onlyEnabled: false, q: ''});
      report(nU === eU ? (eU > Math.min(eA, eB) ? 'PASS' : 'INCONCLUSIVE') : 'FAIL', 'A3',
          'effects ' + pair.join('+') + ': ' + nU + ' shown, union expected ' + eU + ' (alone: ' + eA + ', ' + eB + ')');
      clickClear($p);
    }

    // B: the AC-006 combination, with counts for each filter alone.
    var combo = {sections: sections, effects: effects, onlyEnabled: false, q: q};
    var alone = {
      sections: expected($p, {sections: sections, effects: [], onlyEnabled: false, q: ''}),
      effects: expected($p, {sections: [], effects: effects, onlyEnabled: false, q: ''}),
      q: expected($p, {sections: [], effects: [], onlyEnabled: false, q: q})
    };
    var eCombo = expected($p, combo);
    sections.forEach(function(c) {
      chip($p, 'spec-filter-section', 'data-section', c).click();
    });
    effects.forEach(function(c) {
      chip($p, 'spec-filter-effect', 'data-effect', c).click();
    });
    $p.find('.parameter-search').first().val(q).trigger('input');
    var nCombo = shown($p);
    var fewer = eCombo < alone.sections && eCombo < alone.effects && eCombo < alone.q;
    var line = 'combined ' + nCombo + ' shown, ' + eCombo + ' expected; alone: sections ' + alone.sections
        + ', effects ' + alone.effects + ', search ' + alone.q + ', all rows ' + total;
    if(nCombo !== eCombo) {
      report('FAIL', 'B1 (falsifier F1)', line);
    } else if(eCombo === 0 || !fewer) {
      report('INCONCLUSIVE', 'B1', line + ' -- the combination must leave 1 or more rows and fewer than each filter alone');
    } else {
      report('PASS', 'B1', line);
    }
    var $groups = $p.find('.spec-group');
    var badGroups = $groups.filter(function() {
      var hasRows = $(this).find('tbody tr.parameter').filter(function() {
        return this.style.display !== 'none';
      }).length > 0;
      return this.style.display === 'none' ? hasRows : !hasRows;
    }).length;
    report(badGroups === 0 ? 'PASS' : 'FAIL', 'B2', 'groups with zero visible rows hidden, others shown (' + badGroups + ' wrong)');
    // The summary text is written 300 ms after the last keystroke (live-region debounce), so the checks that read it wait.
    setTimeout(function() {
      var summaryText = $p.find('.spec-filter-summary-text').text();
      var summaryShown = !$p.find('.spec-filter-summary-body').prop('hidden');
      report(summaryShown && summaryText.indexOf('"' + q + '"') !== -1 ? 'PASS' : 'FAIL', 'B3', 'summary: ' + summaryText);
      var allChipCount = Number($p.find('.spec-filter-all-sections .spec-chip-count').text());
      report(allChipCount === expected($p, {sections: [], effects: effects, onlyEnabled: false, q: q}) ? 'PASS' : 'FAIL',
          'B4', 'chip count "All sections" = rows matching the other filters (' + allChipCount + ')');
      var fragment = fragmentOf($p);
      report(fragment && fragment.indexOf('s:' + sections.join(',')) === 0 ? 'PASS' : 'FAIL', 'B5', 'fragment sf-' + paneId($p) + '=' + fragment);

      // B6: a combination with no match shows the empty state.
      $p.find('.parameter-search').first().val('zzzz-no-such-parameter').trigger('input');
      report(shown($p) === 0 && !$p.find('.spec-empty').prop('hidden') ? 'PASS' : 'FAIL', 'B6', 'empty state shown when nothing matches');
      $p.find('.parameter-search').first().val(q).trigger('input');

      // Expand all / Collapse all act on every group.
      $p.find('.spec-collapse-all').click();
      var bodyHidden = function($t) {
        return $('#' + $t.attr('aria-controls'))[0].style.display === 'none';
      };
      var collapsed = $p.find('.spec-group-toggle[aria-expanded="false"]').length === $groups.length
          && $p.find('.spec-group-toggle').filter(function() {
            return !bodyHidden($(this));
          }).length === 0;
      $p.find('.spec-expand-all').click();
      var expanded = $p.find('.spec-group-toggle[aria-expanded="true"]').length === $groups.length
          && $p.find('.spec-group-toggle').filter(function() {
            return bodyHidden($(this));
          }).length === 0;
      report(collapsed && expanded ? 'PASS' : 'FAIL', 'B7', 'Collapse all then Expand all reach all ' + $groups.length + ' groups');

      // C: the fragment must be written with replaceState (falsifier F2).
      report(pushes === 0 ? 'PASS' : 'FAIL', 'C1 (falsifier F2: pushState)', 'history.pushState calls during the clicks: ' + pushes);
      report(window.history.length === historyBefore ? 'PASS' : 'FAIL', 'C2 (falsifier F2: pushState)',
          'history.length ' + historyBefore + ' before, ' + window.history.length + ' after');
      window.history.pushState = origPush;

      // D: Clear all restores everything; keep the AC-006 state for the AC-007 stage.
      var stored = {id: paneId($p), hash: window.location.hash, expected: eCombo, sections: sections, effects: effects, q: q};
      $p.find('.spec-filter-clear').click();
      report(shown($p) === total && fragmentOf($p) === null ? 'PASS' : 'FAIL', 'D1', 'Clear all: ' + shown($p) + ' of ' + total + ' shown, fragment gone');
      // D2: the last filter going away is announced through the live region (UI-002).
      var announced = $p.find('.spec-filter-announce').text();
      report(announced === total + ' of ' + total ? 'PASS' : 'FAIL', 'D2', 'announcement after Clear all: "' + announced + '"');
      // Re-apply the combination through the fragment alone, then reload (stage 2).
      window.history.replaceState(null, '', window.location.pathname + window.location.search + stored.hash);
      window.sessionStorage.setItem(STORE, JSON.stringify(stored));
      var summary = results.reduce(function(acc, s) {
        acc[s] = (acc[s] || 0) + 1;
        return acc;
      }, {});
      console.log('STAGE 1 DONE ' + JSON.stringify(summary) + ' -- reloading; paste the script again for stage 2 (AC-007)');
      window.location.reload();
    }, 450);
  }

  function stage2(stored) {
    window.sessionStorage.removeItem(STORE);
    var errors = [];
    window.addEventListener('error', function(e) {
      errors.push(e.message);
    });
    var origError = console.error;
    console.error = function() {
      errors.push(Array.prototype.join.call(arguments, ' '));
      return origError.apply(console, arguments);
    };
    var $p = $('.crps-list .tab-pane').filter(function() {
      return new RegExp('^type-\\d+-' + stored.id + '$').test(this.id) && $(this).find('.spec-filterbar').length > 0;
    }).first();
    var summaryRows = rowsOf($p);
    var nAfter = shown($p);
    report(stored.expected === 0 ? 'INCONCLUSIVE' : (nAfter === stored.expected ? 'PASS' : 'FAIL'), 'E1 (AC-007 reload)',
        'after reload ' + nAfter + ' rows shown, ' + stored.expected + ' before, of ' + summaryRows.length);
    var pressed = $p.find('.spec-filter-section[aria-pressed="true"]').map(function() {
      return $(this).attr('data-section');
    }).get().join('+');
    var effPressed = $p.find('.spec-filter-effect[aria-pressed="true"]').map(function() {
      return $(this).attr('data-effect');
    }).get().join('+');
    var sortedJoin = function(list) {
      return list.slice().sort().join('+');
    };
    report(sortedJoin(pressed.split('+')) === sortedJoin(stored.sections)
        && sortedJoin(effPressed.split('+')) === sortedJoin(stored.effects)
        && $p.find('.parameter-search').first().val() === stored.q ? 'PASS' : 'FAIL', 'E2',
        'sections ' + pressed + ', effects ' + effPressed + ', search "' + $p.find('.parameter-search').first().val() + '"');

    // E1b: the fragment is back in the URL after the load (it is taken out before DOM ready and written back by init).
    report(fragmentOf($p) !== null ? 'PASS' : 'FAIL', 'E1b', 'fragment after load: ' + fragmentOf($p));

    // E3: an unknown section code in the fragment is ignored, with no error.
    var id = stored.id;
    var withUnknown = '#sf-' + id + '=s:noSuchSection,' + stored.sections.join(',') + ';e:' + stored.effects.join(',')
        + ',noSuchEffect;q:' + encodeURIComponent(stored.q);
    window.history.replaceState(null, '', window.location.pathname + window.location.search + withUnknown);
    $(window).trigger('hashchange');
    var nUnknown = shown($p);
    var pressedUnknown = $p.find('.spec-filter-section[aria-pressed="true"]').map(function() {
      return $(this).attr('data-section');
    }).get().join('+');
    report(nUnknown === stored.expected && sortedJoin(pressedUnknown.split('+')) === sortedJoin(stored.sections)
        && errors.length === 0 ? 'PASS' : 'FAIL',
        'E3', 'unknown codes: ' + nUnknown + ' rows, sections ' + pressedUnknown + ', console errors ' + errors.length
        + (errors.length ? ' (' + errors[0] + ')' : ''));
    // Leave the page clean.
    $p.find('.spec-filter-clear').click();
    console.error = origError;
    console.log('STAGE 2 DONE (the same page opened in a new tab with the stage-1 URL must also show ' + stored.expected
        + ' rows: open it and read the count in the summary)');
  }

  var stored = window.sessionStorage.getItem(STORE);
  if(stored) {
    stage2(JSON.parse(stored));
  } else {
    stage1();
  }
})();
