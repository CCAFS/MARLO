# AJAX Save Without Page Reload — Tasks

**Spec ID:** CHG-AJAXSAVE-001
**Status:** Draft
**Owner:** IBD Team
**Last Updated:** 2026-12-04
**Implements design:** docs/specs/changes/ajax-save-no-reload/design.md
**Branching:** feature branch from staging, named `fix/ajax-save-no-reload` (or reuse `fix/status-justification-ux` if already on it).
**Target merge:** staging (then promoted to main per release process).

---

## 1. Execution Context

- **Java:** 17 — `scripts/run-marlo-java17.sh`
- **Build:** `mvn -q -o -pl marlo-data,marlo-web -am test-compile -DskipTests` (wipe `target/classes` first)
- **Checkstyle:** checkstyle 8.18 jar directly with `-c configuration/marlo-checkstyle.xml` on changed files, diff against HEAD
- **Module:** marlo-web only (no marlo-data changes)
- **Skills per task:** `marlo-verify` (compile + checkstyle), `error-handling-patterns` (save pipeline adjacency), `marlo-commit` (at commit)

---

## 2. Pre-flight Checklist

- [ ] `requirements.md` and `design.md` approved
- [ ] Pull latest `staging`
- [ ] Create feature branch (or confirm current branch is correct)
- [ ] Confirm P-10: jQuery globally available via `header.ftl` (read the file)

---

## 3. Task List

### CHG-AJAXSAVE-001-T01 — Create AjaxAwareRedirectResult.java [x]

- **Depends on:** none
- **Module:** marlo-web
- **Skills:** `error-handling-patterns`, `marlo-verify`
- **Files touched:**
  - `src/main/java/org/cgiar/ccafs/marlo/result/AjaxAwareRedirectResult.java` (new)
- **What:**
  Custom Struts result type extending `org.apache.struts2.result.ServletActionRedirectResult`.
  - Override `execute(ActionInvocation)`:
    - If `request.getHeader("X-Requested-With")` equals `"XMLHttpRequest"` → serialize JSON response (design §4) and write to `response.getWriter()` with `Content-Type: application/json; charset=UTF-8`
    - Else → `super.execute(invocation)` (standard 302 redirect)
  - JSON payload built from the action: `success`, `messages` (from `getActionMessages()`), `errors` (from `getInvalidFields()`), `fieldErrors` (from `getFieldErrors()`), `updatedFields` (from `getAjaxUpdatedFields()` — new method on BaseAction, see T02), `concurrency` (from session attribute)
  - Use Jackson `ObjectMapper` (already on the classpath via `jackson-databind`) for JSON serialization
  - Set HTTP status 200 for all AJAX responses (validation failures are application-level, not protocol-level — per FN-002)
- **Constitutional checks:**
  - GPL header on new file
  - 2-space indent, 120 char line limit, braces on same line
  - No new dependencies (Jackson is already in `marlo-parent/pom.xml`)
- **Tests:**
  - None for this task (compile gate is the verification; tested end-to-end in T06)
- **Done when:**
  - File compiles with no errors
  - Checkstyle passes (diff against HEAD shows no new violations)

### CHG-AJAXSAVE-001-T02 — Register result type + add BaseAction helper method [x]

- **Depends on:** T01
- **Module:** marlo-web
- **Skills:** `marlo-verify`
- **Files touched:**
  - `src/main/resources/struts.xml` (modified — add `ajaxAwareRedirect` to `<result-types>` at line ~43-47)
  - `src/main/java/org/cgiar/ccafs/marlo/action/BaseAction.java` (modified — add `getAjaxUpdatedFields()`)
- **What:**
  1. In `struts.xml` `<result-types>` section of the `marlo-default` package, add:
     ```xml
     <result-type name="ajaxAwareRedirect" class="org.cgiar.ccafs.marlo.result.AjaxAwareRedirectResult" />
     ```
  2. In `BaseAction.java`, add a public method:
     ```java
     public Map<String, Object> getAjaxUpdatedFields() {
       return new HashMap<>();
     }
     ```
     Actions that need to return server-updated values (modifiedBy, timestamps) will override this in later phases.
- **Constitutional checks:**
  - `struts.xml` change is minimal and contained within existing `<result-types>` block
  - BaseAction method follows existing getter pattern
- **Tests:**
  - None (compile gate; functional test in T06)
- **Done when:**
  - Compiles cleanly
  - Checkstyle passes on both files

### CHG-AJAXSAVE-001-T03 — Create ajaxSave.js [x]

- **Depends on:** none (can run in parallel with T01/T02)
- **Module:** marlo-web
- **Skills:** `error-handling-patterns`
- **Files touched:**
  - `src/main/webapp/global/js/ajaxSave.js` (new)
- **What:**
  Client-side AJAX save module per design §5. On `$(document).ready`:
  1. Find the save button (`[name="save"], .button-save`)
  2. Attach click handler: `event.preventDefault()` → build `FormData` from `$('form:first')` → `$.ajax` POST with `processData: false, contentType: false`
  3. Success handler: parse JSON, render messages via noty (green success / red error / orange warning), render field errors (clear previous `.fieldError`, add new ones by field `name` attribute, scroll to first error), call `validateThisSection()` if available, call `setFormHash()` to reset dirty-form detection
  4. Error handler: `turnSavingStateOff(button)` + red noty error notification
  5. Session timeout detection: check response `Content-Type` — if not `application/json`, redirect to login URL
  6. Save button state: `turnSavingStateOn()` before POST, `turnSavingStateOff()` after response
  7. XSS safety: use `.text()` for error messages, `.html()` only for `message:` prefix messages (matching existing `showNotificationMessages()` behavior)
- **Constitutional checks:**
  - 2-space indent, 120 char line limit
  - English-only comments (if any)
  - No jQuery version dependency beyond what's already loaded
- **Tests:**
  - None (manual verification in T06)
- **Done when:**
  - File is syntactically valid JS
  - No lint errors (if linter configured)

### CHG-AJAXSAVE-001-T04 — Include ajaxSave.js in footer.ftl [x]

- **Depends on:** T03
- **Module:** marlo-web
- **Skills:** `marlo-verify`
- **Files touched:**
  - `src/main/webapp/WEB-INF/global/pages/header.ftl` (modified — add `<script>` tag for `ajaxSave.js`)
- **What:**
  Add `<script src="${baseUrl}/global/js/ajaxSave.js?20261204"></script>` after the `global.js` include.
  The `?20261204` cache-buster parameter follows the existing convention (memory: css-cache-busting-reference).
- **Constitutional checks:**
  - Cache-buster timestamp matches the date
  - Placed after `global.js` (dependency on `turnSavingStateOn/Off`, `noty`, jQuery)
- **Tests:**
  - None (verified in T06)
- **Done when:**
  - FTL is syntactically valid
  - Script tag is after `global.js` in the include order

### CHG-AJAXSAVE-001-T05 — Pilot: swap Project Description result type [x]

- **Depends on:** T02, T04
- **Module:** marlo-web
- **Skills:** `marlo-verify`
- **Files touched:**
  - `src/main/resources/struts-projects.xml` (modified — change Project Description save result `type`)
- **What:**
  In `struts-projects.xml`, find the `description` save action's `<result name="SUCCESS" type="redirectAction">` and change `type="redirectAction"` to `type="ajaxAwareRedirect"`.

  Keep all existing `<param>` elements (actionName, edit, phaseID) — they are used by the non-AJAX fallback path (`super.execute()` reads them for the 302 redirect).
- **Constitutional checks:**
  - Only the `type` attribute changes; all other XML stays identical
  - The `REDIRECT` result (for URL-based redirects) is NOT changed — only the `SUCCESS` result
- **Tests:**
  - None (end-to-end test in T06)
- **Done when:**
  - XML is well-formed
  - Only the `type` attribute changed on the target result

### CHG-AJAXSAVE-001-T06 — Compile gate + Checkstyle [x]

- **Depends on:** T01, T02, T03, T04, T05
- **Module:** marlo-web
- **Skills:** `marlo-verify`
- **Files touched:** none (verification only)
- **What:**
  Run the full verification suite per `marlo-verify`:
  1. **Compile:** `rm -rf marlo-web/target/classes marlo-web/target/test-classes marlo-data/target/classes && mvn -q -o -pl marlo-data,marlo-web -am test-compile -DskipTests`
  2. **Checkstyle:** Run checkstyle 8.18 jar on all changed `.java` files, diff against HEAD
  3. **i18n:** Review any changed `.properties` lines (none expected for this spec)
  4. **Null safety:** Verify `getAjaxUpdatedFields()` and `AjaxAwareRedirectResult.execute()` guard against null action references
- **Constitutional checks:**
  - Compile must report ~2400 files in marlo-data and ~1040 in marlo-web (not fewer — that means stale classes)
  - Checkstyle delta against HEAD must be zero new violations
- **Tests:**
  - Compile + Checkstyle are the gate
- **Done when:**
  - BUILD SUCCESS with correct file counts
  - Checkstyle delta is zero

### CHG-AJAXSAVE-001-T07 — Manual QA on pilot + ai-context update [x]

- **Depends on:** T06
- **Module:** marlo-web
- **Skills:** none
- **Files touched:**
  - `reports/ai-context/save-validation-matrix.md` (modified — note AJAX result type alternative)
- **What:**
  **Manual QA (requires running local stack):**
  1. Start MARLO locally with `scripts/run-marlo-java17.sh`
  2. Navigate to any project's Description section
  3. **Happy path:** edit a field, click Save → verify: no page reload, success noty appears, scroll position preserved, accordions remain open
  4. **Validation failure:** clear a required field, click Save → verify: error noty appears, field highlighted with `.fieldError`, scroll to error
  5. **Graceful degradation:** disable JavaScript in browser, click Save → verify: native POST fires, 302 redirect, page reloads with standard messages
  6. **Network failure:** disconnect network after page load, click Save → verify: error noty appears, save button re-enabled, form data not lost
  7. **Session timeout:** let session expire, click Save → verify: redirect to login page, no garbled HTML
  8. **Data integrity:** compare DB state after AJAX save vs. after a traditional save with the same input → verify: identical rows

  **ai-context update:**
  Add a note to `reports/ai-context/save-validation-matrix.md` documenting that the save pipeline is now reachable via AJAX for sections using `type="ajaxAwareRedirect"`, and that the pipeline itself is unchanged.
- **Constitutional checks:**
  - ai-context doc update follows existing format
- **Tests:**
  - All manual QA scenarios above pass
- **Done when:**
  - All 6 QA scenarios verified
  - ai-context doc updated
  - Ready for code review

### CHG-AJAXSAVE-001-T08 — Reload parity: cross-section QA findings [~]

- **Depends on:** T07
- **Module:** marlo-web
- **Skills:** `marlo-verify`, `error-handling-patterns`, `marlo-commit`
- **Files touched:**
  - `marlo-web/src/main/webapp/global/js/ajaxSave.js` (modified — submit-event interception, response classification, bookkeeping on every JSON answer)
  - `marlo-web/src/main/java/org/cgiar/ccafs/marlo/action/BaseAction.java` (modified — `isAjaxSaveEnabled()`)
  - `marlo-web/src/main/java/org/cgiar/ccafs/marlo/result/AjaxAwareRedirectResult.java` (modified — clear messages after the JSON)
  - `marlo-web/src/main/webapp/WEB-INF/global/pages/javascript-constants.ftl` (modified — `ajaxSaveEnabled`)
  - `marlo-web/src/main/webapp/WEB-INF/global/pages/footer.ftl` (modified — cache-bust `?20261204-2`)
  - `reports/ai-context/save-validation-matrix.md` (modified — activation, interception, prerequisites)
- **What:** close the gaps found by comparing the AJAX save with the native save on aiccratest and by auditing the page-load and submit handlers:
  1. `success: false` is a save with missing fields: reload wording + full bookkeeping (FN-003)
  2. "Save Changes?" modal keeps the native submit so the redirect result navigates (FN-011)
  3. HTML answers are classified: `input` result → native resubmit; error page → noty, edits kept; other → reload without `#fragment` (FN-004, FN-005, DD-5)
  4. Submit-event interception, so click handlers, constraint validation, `sanitizeInputs` and currency/percentage unformatting run first, and formatted inputs are restored (FN-010, DD-6)
  5. Activation only where the success result is `ajaxAwareRedirect` (NF-003, DD-7)
  6. Messages cleared after the JSON so they are not carried to the next page (FN-002, DD-8)
- **Tests (browser, local stack):**
  - Description, missing field: one warning noty with the reload text, field highlighted, sidebar status refreshed, draft cleared, no reload
  - Description, "Save Changes?" modal: saves and lands on the chosen section
  - Description, simulated `input` HTML: form resubmitted natively (no GET reload); simulated `.errorContent` HTML: error noty, edits kept
  - Description, empty justification (when the field is shown): nothing posted
  - Description, then open Partners: no repeated save message
  - Partners (`redirectAction`): native POST + reload, saved message and missing fields shown
- **Results (2026-12-04):**
  - Every test above passed side by side against a local staging instance, with identical database rows.
  - The `input` and error-page cases ran as real server responses (invalid date, emoji on a utf8mb3 column), not simulated ones.
  - Error cases E1–E4 ran on 2026-12-09: empty justification (field injected, since project 102076 does not show it), server rejection, lost session, network loss. The database was unchanged in all four.
  - Open: display differences D1–D6 in execution.md.
- **Done when:**
  - Clean compile, Checkstyle delta 0, hygiene check, cache-bust check, `node --check` green
  - Browser tests above pass

---

## 4. Dependency Graph

```
T01 (AjaxAwareRedirectResult.java)
  └── T02 (register in struts.xml + BaseAction helper)
        └──┐
T03 (ajaxSave.js)                               ← parallel with T01/T02
  └── T04 (include in header.ftl)
        └──┐
           T05 (pilot XML swap)
              └── T06 (compile gate + checkstyle)
                    └── T07 (manual QA + ai-context)
                          └── T08 (reload parity: cross-section QA findings)
```

T01 and T03 are independent and can run in parallel.
T05 gates on both T02 (result type registered) and T04 (JS included).
T06 is the hard gate before any manual testing.

---

## 5. Testing Plan

### Unit

Not applicable for Phase 1. The custom result type has no unit test precedent in this codebase. The compile gate is the automated verification.

### Integration (manual, end-to-end)

Covered by T07's QA scenarios:
- Happy path save (text-only form)
- Validation failure with field-level errors
- Graceful degradation (JS disabled)
- Network failure resilience
- Session timeout handling
- Data integrity comparison (AJAX vs. native)

### Regression

- Smoke test: Project Partners, Deliverables, Activities (sections NOT on `ajaxAwareRedirect`) to confirm no regression from the `struts.xml` or `footer.ftl` changes: `ajaxSaveEnabled` is false there and the save reloads with its messages (T08).
- Verify autoSave still works (the `ajaxSave.js` must not interfere with `autoSave.js`; `autoSaveActive` returns to its page-load value after the response).

### Non-functional

- Measure perceived save latency: target < 1 second for Project Description (SC5).

---

## 6. Operational Steps

### Migration deploy

Not applicable — no database migrations.

### Configuration changes

None — no new properties, no new environment variables.

### Notifications

- Notify QA team of the AJAX save pilot on Project Description for focused testing.

---

## 7. Rollback Plan

### Code

- Revert merge commit on staging, or:
- Change `type="ajaxAwareRedirect"` back to `type="redirectAction"` in `struts-projects.xml` (1 line).
- The `ajaxSave.js` and `AjaxAwareRedirectResult.java` can remain in the codebase — they are inert when no XML mapping references them.

### Data

Not applicable — no data changes.

---

## 8. Definition of Done

- [ ] All acceptance criteria from requirements.md verified (FN-001 through FN-004 for Phase 1; FN-005 through FN-009 verified where applicable on Description).
- [ ] All constitutional compliance checklist items confirmed.
- [ ] Compile passes with clean classes (marlo-verify).
- [ ] Checkstyle delta against HEAD is zero new violations.
- [ ] Manual QA pass complete on Project Description (T07).
- [ ] No regression on other sections (Partners, Deliverables, Activities smoke test).
- [ ] `reports/ai-context/save-validation-matrix.md` updated.
- [ ] This `tasks.md`: every task marked done with verification notes.
- [ ] Merged to staging.
