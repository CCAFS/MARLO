/*
 * CHG-SPECVIEW-001 T02 viewer walkthrough: the scripted half of the live verification.
 * Browser-console script for a super admin on PTF Parameters (marloParameters.do). It contains no addresses, names,
 * paths or credentials, never saves, and leaves the page untouched: every check runs in a hidden same-origin iframe.
 * Esc, Tab, focus return, the editor case and Cmd-click are driven by real key and pointer input and are recorded in
 * t02-live-verification.md; a scripted click() is evidence only for the hash and the geometry readings below.
 *
 * Checks: H1 fresh-load hash (1707 / f39d3699b5c9db3b); H2 the same after opening and closing the viewer from OFF and
 * ON; F3 T01 falsifier 3 (a named Close button outside the form keeps H1; the dialog moved into the form adds one
 * control); G1-G3 image boxes inside the viewport at 1280x800, 1024x768 and 700x900 (stacked below 768 px).
 */
(async function() {
  var BASE = '1707 / f39d3699b5c9db3b', PANEL = '#spec-preview-0-9', URL = location.pathname;
  function wait(ms) { return new Promise(function(r) { setTimeout(r, ms); }); }
  async function hash(form) {
    var rows = Array.prototype.filter.call(form.elements, function(e) { return e.name && !e.disabled; })
      .map(function(e) {
        var v = (e.type === 'radio' || e.type === 'checkbox') ? e.value + ':' + e.checked : e.value;
        return [e.name, e.type, v].join('\u0001');
      });
    var buf = await crypto.subtle.digest('SHA-256', new TextEncoder().encode(rows.join('\n')));
    var hex = Array.prototype.map.call(new Uint8Array(buf), function(b) { return b.toString(16).padStart(2, '0'); });
    return rows.length + ' / ' + hex.join('').slice(0, 16);
  }
  async function frame(w, h) {
    var f = document.createElement('iframe');
    f.style.cssText = 'position:fixed;left:-6000px;top:0;border:0;width:' + w + 'px;height:' + h + 'px';
    document.body.appendChild(f);
    await new Promise(function(r) { f.onload = r; f.src = URL; });
    await wait(2500);
    return f;
  }
  function report(ok, id, detail) { console.log((ok ? 'PASS' : 'FAIL') + '  ' + id + '  ' + detail); }

  var f = await frame(1280, 800), d = f.contentDocument, v = d.querySelector('dialog.spec-preview-viewer');
  report(await hash(d.forms[0]) === BASE, 'H1', await hash(d.forms[0]));
  d.querySelector(PANEL).style.display = 'block';
  var opened = 0;
  for (var a of d.querySelectorAll(PANEL + ' a.spec-preview-zoom')) {
    a.click(); await wait(200); opened += v.open ? 1 : 0;
    v.querySelector('.spec-preview-viewer__close').click(); await wait(200);
  }
  if (opened !== 2) { report(false, 'H2', 'viewer opened ' + opened + ' of 2 times'); }
  report(opened === 2 && await hash(d.forms[0]) === BASE, 'H2', await hash(d.forms[0]) + ' after two open/close cycles');
  v.querySelector('.spec-preview-viewer__close').setAttribute('name', 'close');
  var outside = await hash(d.forms[0]);
  d.forms[0].appendChild(v);
  var inside = await hash(d.forms[0]);
  report(outside === BASE && inside.indexOf('1708 ') === 0, 'F3', 'named outside: ' + outside + '; inside: ' + inside);
  f.remove();

  for (var vp of [[1280, 800, 'G1'], [1024, 768, 'G2'], [700, 900, 'G3']]) {
    f = await frame(vp[0], vp[1]); d = f.contentDocument; v = d.querySelector('dialog.spec-preview-viewer');
    d.querySelector(PANEL).style.display = 'block';
    d.querySelector(PANEL + ' a.spec-preview-zoom').click(); await wait(600);
    var boxes = Array.prototype.map.call(v.querySelectorAll('img'), function(i) { return i.getBoundingClientRect(); });
    var inside2 = boxes.every(function(b) { return b.left >= 0 && b.top >= 0 && b.right <= vp[0] && b.bottom <= vp[1]; });
    if (boxes.length !== 2) { report(false, vp[2], boxes.length + ' images rendered'); f.remove(); continue; }
    var stacked = boxes[1].top >= boxes[0].bottom;
    report(v.open && inside2 && stacked === (vp[0] < 768), vp[2], vp[0] + 'x' + vp[1] + ' stacked=' + stacked + ' ' +
      boxes.map(function(b) { return [b.left, b.top, b.right, b.bottom].map(Math.round).join(','); }).join(' | '));
    f.remove();
  }
})();
