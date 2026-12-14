(function() {
  if (typeof userLogged === 'undefined' || !userLogged) {
    return;
  }

  var WARNING_BEFORE_MS = 5 * 60 * 1000;
  var timeout = (typeof sessionTimeoutMs !== 'undefined') ? sessionTimeoutMs : 7200000;

  // When timeout is negative or zero the session never expires; skip all timers
  // but keep the modal code intact so re-enabling a finite timeout reactivates it.
  if (timeout <= 0) {
    return;
  }

  var warningAt = timeout - WARNING_BEFORE_MS;
  var warningTimer, logoutTimer;
  var modalShown = false;

  var styleBlock =
    '<style id="sessionTimeoutStyles">' +
      '.sto-modal { font-family: Figtree, system-ui, -apple-system, "Segoe UI", sans-serif; color: #1F2A37; }' +
      '.sto-modal *, .sto-modal *::before, .sto-modal *::after { box-sizing: border-box; }' +
      '.sto-modal .modal-dialog { max-width: 460px; margin: 48px auto; }' +
      '.sto-modal .modal-content { overflow: hidden; border: 0; border-radius: 16px; background: #fff; box-shadow: 0 12px 32px rgba(31,42,55,.22); }' +
      '.sto-head { display: flex; align-items: center; justify-content: space-between; gap: 12px; padding: 14px 18px; background: #0277A2; }' +
      '.sto-title { margin: 0; font: 600 16px/1.4 Figtree, sans-serif; color: #fff; }' +
      '.sto-body { padding: 18px; }' +
      '.sto-body p { margin: 0 0 8px; font: 400 14px/1.55 Figtree, sans-serif; color: #4B5563; }' +
      '.sto-body p:last-child { margin-bottom: 0; }' +
      '.sto-body strong { color: #1F2A37; }' +
      '.sto-countdown { font-variant-numeric: tabular-nums; }' +
      '.sto-foot { display: flex; justify-content: flex-end; gap: 8px; padding: 12px 18px; border-top: 1px solid #E5E9EF; }' +
      '.sto-btn { display: inline-flex; align-items: center; justify-content: center; height: 36px; padding: 0 14px; border: 0; border-radius: 8px; font: 600 13.5px Figtree, sans-serif; cursor: pointer; white-space: nowrap; text-decoration: none; }' +
      '.sto-btn--ghost { background: #fff; border: 1px solid #CBD5DE; color: #4B5563; }' +
      '.sto-btn--ghost:hover { background: #F7F9FB; }' +
      '.sto-btn--primary { background: #0277A2; color: #fff; }' +
      '.sto-btn--primary:hover { background: #015C7D; color: #fff; }' +
      '@media (max-width: 540px) { .sto-modal .modal-dialog { margin: 12px; max-width: none; } .sto-foot .sto-btn { flex: 1; } }' +
    '</style>';

  var modalHtml =
    '<div id="sessionTimeoutModal" class="modal fade sto-modal" tabindex="-1" role="dialog" data-backdrop="static" data-keyboard="false">' +
      '<div class="modal-dialog" role="document">' +
        '<div class="modal-content">' +
          '<div class="sto-head">' +
            '<h4 class="sto-title">' + (typeof i18nSessionExpiring !== 'undefined' && i18nSessionExpiring ? i18nSessionExpiring : 'Session Expiring') + '</h4>' +
          '</div>' +
          '<div class="sto-body">' +
            '<p id="sessionExpireMsg"></p>' +
            '<p>' + (typeof i18nSessionUnsavedChanges !== 'undefined' && i18nSessionUnsavedChanges ? i18nSessionUnsavedChanges : 'Any unsaved changes will be lost.') + '</p>' +
          '</div>' +
          '<div class="sto-foot">' +
            '<button type="button" class="sto-btn sto-btn--ghost" id="sessionLogoutBtn">' + (typeof i18nLogout !== 'undefined' && i18nLogout ? i18nLogout : 'Logout') + '</button>' +
            '<button type="button" class="sto-btn sto-btn--primary" id="sessionExtendBtn">' + (typeof i18nExtendSession !== 'undefined' && i18nExtendSession ? i18nExtendSession : 'Extend Session') + '</button>' +
          '</div>' +
        '</div>' +
      '</div>' +
    '</div>';

  $(document).ready(function() {
    $('head').append(styleBlock);
    $('body').append(modalHtml);

    $('#sessionExtendBtn').on('click', function() {
      extendSession();
    });

    $('#sessionLogoutBtn').on('click', function() {
      window.location.href = baseURL + '/logout.do';
    });

    resetTimers();
  });

  function resetTimers() {
    clearTimeout(warningTimer);
    clearTimeout(logoutTimer);

    warningTimer = setTimeout(showWarning, warningAt);
    logoutTimer = setTimeout(forceLogout, timeout);
  }

  function showWarning() {
    if (modalShown) {
      return;
    }
    modalShown = true;
    $('#sessionTimeoutModal').modal('show');
    startCountdown();
  }

  function startCountdown() {
    var remaining = WARNING_BEFORE_MS / 1000;
    updateCountdownDisplay(remaining);

    var interval = setInterval(function() {
      remaining--;
      if (remaining <= 0) {
        clearInterval(interval);
        forceLogout();
        return;
      }
      updateCountdownDisplay(remaining);
    }, 1000);

    $('#sessionTimeoutModal').data('countdownInterval', interval);
  }

  function updateCountdownDisplay(seconds) {
    var min = Math.floor(seconds / 60);
    var sec = seconds % 60;
    var time = '<strong class="sto-countdown">' + min + ':' + (sec < 10 ? '0' : '') + sec + '</strong>';
    var msgTemplate = (typeof i18nSessionExpireMessage !== 'undefined' && i18nSessionExpireMessage)
      ? i18nSessionExpireMessage
      : 'Your session will expire in {0} due to inactivity.';
    $('#sessionExpireMsg').html(msgTemplate.replace('{0}', time));
  }

  function extendSession() {
    $.ajax({
      url: baseURL + '/home.do',
      method: 'HEAD',
      cache: false,
      success: function() {
        hideWarning();
        resetTimers();
      },
      error: function() {
        forceLogout();
      }
    });
  }

  function hideWarning() {
    var interval = $('#sessionTimeoutModal').data('countdownInterval');
    if (interval) {
      clearInterval(interval);
    }
    modalShown = false;
    $('#sessionTimeoutModal').modal('hide');
  }

  function forceLogout() {
    window.location.href = baseURL + '/logout.do';
  }

  $(document).on('ajaxComplete', function(event, xhr, settings) {
    if (modalShown) {
      return;
    }
    resetTimers();
  });
})();
