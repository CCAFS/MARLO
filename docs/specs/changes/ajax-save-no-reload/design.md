# AJAX Save Without Page Reload — Design

**Spec ID:** CHG-AJAXSAVE-001
**Status:** Draft
**Owner:** IBD Team
**Last Updated:** 2026-12-04
**Implements requirements:** FN-001 through FN-011, NF-001 through NF-004
**Touches modules:** marlo-web

---

## 1. Architecture Summary

The design introduces two components — one Java class and one JS module — that together reroute the save response without changing the save pipeline itself.

```
                      CURRENT FLOW
  ┌──────────┐  native POST   ┌──────────────────┐  302 redirect   ┌──────────────────┐
  │  Browser  │ ─────────────> │  Struts Action    │ ──────────────> │  Full page GET   │
  │  (form)   │                │  save() → SUCCESS │                 │  prepare() + FTL │
  └──────────┘                 └──────────────────┘                 └──────────────────┘

                      NEW FLOW (AJAX)
  ┌──────────┐  AJAX POST      ┌──────────────────┐  JSON 200       ┌──────────────────┐
  │  Browser  │ ─────────────> │  Struts Action    │ ──────────────> │  ajaxSave.js     │
  │  (form)   │  X-Requested-  │  save() → SUCCESS │  {success,     │  - noty message  │
  │  ajaxSave │  With: XMLHttp │  (unchanged)      │   messages,    │  - field errors  │
  │  .js      │                │                   │   errors,      │  - field sync    │
  └──────────┘                 └──────────────────┘   updatedFields}│  - validateThis  │
                                                                    └──────────────────┘
  Pipeline: interceptors → validate() → manager save chain — IDENTICAL in both flows.
  Only the result type changes: AjaxAwareRedirectResult checks the request header.
```

---

## 2. Module Footprint

### marlo-web

- **New:** `src/main/java/org/cgiar/ccafs/marlo/result/AjaxAwareRedirectResult.java` — custom Struts result type
- **New:** `src/main/webapp/global/js/ajaxSave.js` — client-side AJAX save module
- **Modified:** `src/main/resources/struts.xml` — register the new result type in `<result-types>`
- **Modified:** `src/main/resources/struts-projects.xml` — pilot: change Project Description's `type="redirectAction"` to `type="ajaxAwareRedirect"` (Phase 1)
- **Modified:** `src/main/webapp/WEB-INF/global/pages/footer.ftl` — include `ajaxSave.js` after `global.js`
- **Modified:** `src/main/java/org/cgiar/ccafs/marlo/action/BaseAction.java` — `isAjaxSaveEnabled()`, true when the current action's success result is `AjaxAwareRedirectResult` (DD-7)
- **Modified:** `src/main/webapp/WEB-INF/global/pages/javascript-constants.ftl` — exposes it as `ajaxSaveEnabled`
- **Modified (phases 2–4):** remaining `struts-*.xml` files — mechanical `type` swap per section

### marlo-data / marlo-core / marlo-utils

Not applicable.

---

## 3. Data Model Changes

Not applicable — no schema changes, no migrations.

---

## 4. API / Action Surface

No new Struts actions, REST endpoints, or JSON endpoints. The existing save actions are reused unchanged. The difference is the **result type** that runs after `save()` returns `SUCCESS`.

### AjaxAwareRedirectResult behavior

| Request header | Result behavior |
|---|---|
| `X-Requested-With: XMLHttpRequest` present | Serialize JSON response → HTTP 200 |
| Header absent (native POST, JS disabled) | Delegate to standard `ServletActionRedirectResult` → HTTP 302 |

### JSON response schema

```json
{
  "success": true,
  "messages": ["message:The information was correctly saved."],
  "errors": {},
  "fieldErrors": {},
  "updatedFields": {
    "modifiedBy": "Kenji Tanaka",
    "activeSince": "2026-12-04 10:30:00"
  },
  "concurrency": false
}
```

Field mapping from the action:

| JSON field | Source on BaseAction / ActionSupport |
|---|---|
| `success` | `getInvalidFields().isEmpty() && !hasActionErrors()` |
| `messages` | `getActionMessages()` — same strings the redirect path carries |
| `errors` | `getInvalidFields()` — HashMap<String, String> of field path → message |
| `fieldErrors` | `getFieldErrors()` — from ActionSupport, map of field → list of errors |
| `updatedFields` | New method `getAjaxUpdatedFields()` on BaseAction (default: empty map; overridable per action) |
| `concurrency` | Read from session attribute set by `AutoSaveReaderInterceptor` or equivalent |

---

## 5. Frontend Composition

### ajaxSave.js module

Loaded after `global.js` via `footer.ftl`. Activates only when `ajaxSaveEnabled` is true (DD-7) and the page has a `[name="save"]` button.

**Initialization flow:**

1. On `document.ready`, return unless `ajaxSaveEnabled` and a save button exist
2. Capture-phase `submit` listener on `window`: when the submitter is the save button, snapshot value and readonly state of `.currencyInput, .percentageInput` (before `utils.js` strips their format)
3. Bubble-phase `submit` listener on `window` (DD-6): it runs after every click handler, HTML constraint validation and jQuery `submit` handler. It leaves the native submit alone when the submit was cancelled, has no `SubmitEvent.submitter`, is not from the save button, or `#redirectionUrl` holds a value (FN-011). Otherwise it calls `preventDefault()`
4. Build `FormData` from the submitted form (plus the submitter's name/value) — handles both text-only and multipart forms
5. POST via `$.ajax` with `X-Requested-With: XMLHttpRequest` (jQuery sets this by default)
6. On a JSON answer: restore the snapshot, then apply the response (table below)
7. On anything else: classify it (DD-5)

**Response handling:**

| Response | Meaning | Client action |
|---|---|---|
| JSON, `success: true` | Saved | Bookkeeping + success noty |
| JSON, `success: false` | Saved, fields missing | Bookkeeping + the reload's "correctly saved, fields missing" warning + field highlighting |
| HTML with `.errorContent` (500/403/404 pages, HTTP 200) | Exception or permission error; part of the save may have run | Error noty, page and edits kept |
| HTML with the same form action and a save button | `input` result; nothing saved | Native resubmit of the form (`HTMLFormElement.prototype.submit`, hidden `save` input) |
| Other HTML (login page) | Session timeout | Reload without `#fragment` |
| Status 0 / other errors | Network or server failure | Error noty, page and edits kept |

Bookkeeping = clear old field errors, `syncUpdatedFields`, `resetDraftState`, concurrency notice, `validateThisSection()`, `setFormHash()` (after the inputs are reformatted), `pushSave()`, and `autoSaveActive` restored to its page-load value.

**Message rendering** (replaces `showNotificationMessages()` for the AJAX path; `global.js` keeps that function and `notifyErrorMessage()` inside its ready closure, and the top alert bar would be out of view at the save button):

| Message format | Display |
|---|---|
| `"message:..."` | Green success noty (same text as the `showNotificationMessages()` success branch, rendered as HTML like the reload) |
| `"draft:..."` | Blue info noty (same as current draft branch) |
| Other strings on `success: true` | Orange warning noty |
| `success: false` | One orange warning noty with the reload's text; the `"field: text"` messages are shown as field highlights, not as notifications |

**Field error rendering:**

1. Clear all previous AJAX `.fieldError` markers (tracked with `data-ajax-field-error`)
2. For each entry in `errors` (and flattened `fieldErrors`): parse the `list-` / `add-` / `input-` prefix, find the target (`div[listname]`, `label[for]`, or the input/textarea/select by `name`), add `.fieldError` and the message as `title`
3. Scroll to the first error if not in viewport

**Save button state:**

| Phase | Button state |
|---|---|
| Click | `turnSavingStateOn(button)` — existing function in `global.js:699` (the `global.js` click handler also shows `.container_page_load` and clears `autoSaveActive`) |
| AJAX success | `turnSavingStateOff(button)` — existing function in `global.js:705`, overlay hidden |
| AJAX error | `turnSavingStateOff(button)` + error noty, overlay hidden |
| Resubmit or reload | Saving state kept until the next page arrives |

### No changes to FTL macros

`forms.ftl` macros continue to generate the same DOM structure. The `fieldError` CSS class and the `[@s.fielderror]` tags are the same in both paths. The AJAX path adds/removes these classes client-side instead of server-side.

### No changes to generalMessages.ftl

The hidden `<ul class="messages">` list remains for the non-AJAX path. The AJAX path does not read it — it reads from the JSON response instead.

---

## 6. Persistence & Phase Replication Plan

Not applicable — the save pipeline is unchanged. Phase replication continues to run inside the manager save chain, which executes identically regardless of whether the HTTP result is a 302 redirect or a JSON response.

---

## 7. Validation & Save Pipeline

**Unchanged.** The interceptor stack, `Action.validate()`, Validator class, and manager save chain all run before the result type executes. The result type is the last step in the Struts request lifecycle — it determines how to send the response, not whether or how validation runs.

```
Request → Interceptor Stack → prepare() → ParametersInterceptor → validate() → save() → [Result Type]
                                                                                              ↓
                                                                              AjaxAwareRedirectResult
                                                                              ├── AJAX? → JSON 200
                                                                              └── Not AJAX? → 302 redirect
```

---

## 8. Permissions & Edit Gates

Unchanged. The same interceptors (`EditProjectInterceptor`, `AccessibleStageInterceptor`, etc.) run on the AJAX POST. A user without edit rights receives the same `NOT_AUTHORIZED` result.

`AjaxAwareRedirectResult` only runs for the success result. A permission or exception outcome goes through the global results (`401`, `403`, `404`, `unhandledException` → `500.ftl`), which render HTML with HTTP 200 (neither `ErrorStatusLogInterceptor` nor `UnhandledExceptionAction` sets the status). `ajaxSave.js` classifies that HTML (DD-5): `.errorContent` pages → error noty with the edits kept; the login page → reload.

---

## 9. Specificity / Feature-Flag Strategy

Not applicable — no specificity needed. The rollout is controlled by the Struts XML `type` attribute per section, not by a runtime flag.

---

## 10. Integration Points

Not applicable — no CLARISA, CGSpace, BI, AI, S3, or Pusher changes.

---

## 11. Observability

The existing audit columns (`modified_by`, `modification_justification`, `active_since`) continue to be set by the save chain. No new logging is needed beyond the standard Struts request logging.

---

## 12. Performance & Scalability

The AJAX save eliminates the full `prepare()` + FTL render cycle on the response. Expected improvement:

| Metric | Current (redirect) | After (AJAX) |
|---|---|---|
| Server-side work per save | save() + redirect + prepare() + execute() + FTL render | save() + JSON serialization |
| Response payload | Full HTML page (~200–500 KB) | JSON (~1–5 KB) |
| Client-side render | Full DOM replacement + JS re-init | Partial DOM update (messages + errors + metadata) |
| Perceived latency | 2–5 seconds | < 1 second |

---

## 13. Security Considerations

- **Same interceptor stack:** auth, session, edit rights all run before the result type.
- **No CSRF token needed:** confirmed `TokenInterceptor` is not configured in any stack.
- **XSS:** JSON response values are set from `actionMessages` which contain i18n strings, not raw user input. `ajaxSave.js` MUST use `.text()` (not `.html()`) when inserting error messages into the DOM, except for messages that the current `showNotificationMessages()` already renders with `.html()` (the `message:` prefix messages).
- **Session fixation:** no change — session handling is unchanged.

---

## 14. Backwards Compatibility & Rollout

### Rollout plan

| Phase | Sections | XML files | Action |
|---|---|---|---|
| Phase 1 (pilot) | Project Description | `struts-projects.xml` (1 mapping) | Validate full AJAX cycle end-to-end |
| Phase 2 | Partners, Deliverables, Funding Sources | `struts-projects.xml`, `struts-fundingSources.xml` (3 mappings) | Validate multipart file upload path |
| Phase 3 | POWB, Annual Report | `struts-powb.xml`, `struts-powb2019.xml`, `struts-annualReport.xml`, `struts-annualReport2018.xml` (~12 mappings) | Validate long-form sections with many accordions |
| Phase 4 | All remaining | All `struts-*.xml` (~273 remaining mappings) | Complete the mechanical swap |

### Rollback path

For any section: change `type="ajaxAwareRedirect"` back to `type="redirectAction"` in the Struts XML. No code changes needed: `BaseAction.isAjaxSaveEnabled()` reads the result type, so `ajaxSaveEnabled` turns false for that section and `ajaxSave.js` does not intercept its save.

### Prerequisites before a section joins (Phase 2+)

Changing the result type is the only switch, but a section is ready only when the reload behaviour it relies on is covered:

| Check | Why |
|---|---|
| `autoSave.js` is in the section's `customJS` | `validateThisSection()` lives there; without it the sidebar status is not refreshed after the save (Project Partners does not load it) |
| No section-specific notice in `showNotificationMessages()` | Deliverables add cluster-submitted, remaining-trainees and `alertAdminForChangingStatusWithTrainess()` notices that need server data the JSON does not carry |
| Action errors are not needed on the page | `actionErrors` are not in the payload |
| Currency / percentage inputs, page submit handlers | Covered generically by FN-010; verify once per section in the browser |

### Migration

None — no database changes, no data migration.

---

## 15. Design Decisions

### DD-1: Custom result type over per-action conditional

**Decision:** Create `AjaxAwareRedirectResult` extending `ServletActionRedirectResult` rather than modifying each action's `save()` method.

**Rationale:** One implementation point. Actions remain unchanged — they still return `SUCCESS`. The result type handles the AJAX/non-AJAX fork. 289 XML mappings change one `type` attribute; no Java code changes per action.

**Alternative rejected:** Per-action conditional (Option A from proposal): each `save()` checks `isAjax()` and returns a different result code. Would require modifying every action's `save()` method (60+ Java files).

### DD-2: Extend ServletActionRedirectResult rather than implement Result from scratch

**Decision:** `AjaxAwareRedirectResult` extends `org.apache.struts2.result.ServletActionRedirectResult`.

**Rationale:** For non-AJAX requests, we call `super.execute()` which performs the exact same 302 redirect as today. Zero risk of breaking the non-AJAX path. For AJAX requests, we override to serialize JSON instead.

### DD-3: Use FormData for all AJAX submissions

**Decision:** Always use `new FormData(form)` instead of `$.serialize()`.

**Rationale:** `FormData` handles both text-only and `multipart/form-data` forms transparently. No need to detect whether the form has file inputs. jQuery's `$.ajax` with `processData: false, contentType: false` sends it correctly.

### DD-4: Error messages use the existing field-name keying

**Decision:** The JSON `errors` map uses the same field path keys that `invalidFields` uses (e.g., `project.projectInfo.title`).

**Rationale:** These keys match the `name` attributes on the form inputs, which are the same names that `forms.ftl` macros use in `[@s.fielderror fieldName="..."]`. The client-side error renderer can use `$('[name="' + key + '"]')` to find the target input.

### DD-5: Classify HTML answers instead of always reloading

**Decision:** An HTML answer (HTTP 200, `text/html`) is parsed with `DOMParser` (inert: no scripts run) and classified: `.errorContent` → error page; a form with the same `action` that contains a save button → `input` result; anything else → login page (session timeout) → reload without `#fragment`.

**Rationale:** The first version reloaded on any HTML, which is right for the login page but loses the user's edits for the `input` result and hides an exception page behind a silent reload. The HTTP status cannot tell these apart: every one of them is served with 200. The `input` result saved nothing, so resubmitting it natively is safe and shows the server-rendered errors exactly as the reload flow did. An error page may follow a partial save, so it is never resubmitted.

**Alternative rejected:** Writing the HTML into the current document (`document.write`): it re-runs every script on top of the live page (Pusher connection, autosave timers).

### DD-6: Intercept the form submit, not the button click

**Decision:** `ajaxSave.js` listens to `submit` on `window`, bubble phase, and posts only when the submit was not cancelled and its `SubmitEvent.submitter` is the save button.

**Rationale:** The first version handled the button click with `preventDefault()` + `stopImmediatePropagation()`. That skipped what a native submit runs: the justification check of the `global.js` click handler (it posted even when that handler cancelled), the click handlers bound later, HTML constraint validation, `sanitizeInputs` (it strips the non-BMP characters a utf8 column rejects) and the `utils.js` currency/percentage unformatting. A `window` bubble listener runs after all of them, including jQuery handlers bound later, because jQuery dispatches through one native listener per element. Browsers without `SubmitEvent.submitter` (Safari < 15.4) keep the native submit.

### DD-7: Activation derived from the result type

**Decision:** `BaseAction.isAjaxSaveEnabled()` returns true when the current action's `success` `ResultConfig` class is `AjaxAwareRedirectResult`; `javascript-constants.ftl` exposes it as `ajaxSaveEnabled`.

**Rationale:** `ajaxSave.js` is loaded on every page. Without a gate it intercepted every section. On a `redirectAction` section the XHR followed the 302, and that GET consumed the messages `RedirectMessageInterceptor` kept in the session. The reload that followed showed no saved message and no missing fields. Deriving the flag from the result type keeps the XML attribute as the single switch (NF-003, NF-004). It assumes the section form posts to its own action (`[@s.form action=actionName]`).

### DD-8: Clear the messages after writing the JSON

**Decision:** `AjaxAwareRedirectResult` calls `clearErrorsAndMessages()` once the JSON is written.

**Rationale:** `RedirectMessageInterceptor.after()` stores messages for any `ServletActionRedirectResult`, and `AjaxAwareRedirectResult` extends it. Without the clear, the JSON's messages stayed in the session until the next request through that interceptor, which can be the next page the user opens (shown again there, out of context).

---

## 16. Premise Ledger

**Verified: 15 | UNVERIFIED: 0**
**UNVERIFIED split: High: 0, Low: 0**
**Blast-radius triggers: `live-path` (save button → result type → response), `shared-state` (289 XML mappings share the result type), `consumer` (ajaxSave.js consumes the JSON schema)**

| # | Claim | Class | Citation (as run) | Verified at | If false | Settled by |
|---|---|---|---|---|---|---|
| P-1 | `invalidFields` is a `HashMap<String, String>` on `BaseAction` with public getter/setter | `location` | `codegraph_explore`: `BaseAction.java:4323` `getInvalidFields()`, `BaseAction.java:8949` `setInvalidFields()` | `feab710698` | DD-4 field-name keying changes (Low) | — |
| P-2 | No Struts `TokenInterceptor` is configured in any interceptor stack | `existence` | `grep -rn 'tokenInterceptor\|token.*interceptor\|TokenInterceptor' struts*.xml` → 0 hits | `feab710698` | FN-001 must include CSRF token in AJAX request (High) | — |
| P-3 | `showNotificationMessages()` reads from `#generalMessages #message` and shows via noty | `live-path` | `global.js:228-306`: function reads `$('#generalMessages').find("#message")`, branches on `.hasClass("success")` / `.hasClass("error")`, calls `notifyErrorMessage()` | `feab710698` | FN-003 message format assumptions change (Low) | — |
| P-4 | `RedirectMessageInterceptor` carries action messages across the 302 redirect | `live-path` | `struts.xml:70-71`: interceptor registered as `keepRedirectMessages`; used in 8+ stacks (lines 260, 274, 287, 300, 314, 328, 342, 357) | `feab710698` | DD-1 must handle message transport differently (Low) | — |
| P-5 | `type="redirectAction"` resolves to Struts' `ServletActionRedirectResult` | `data-env` | Struts 2.5 source: `struts-default.xml` registers `redirectAction` → `org.apache.struts2.result.ServletActionRedirectResult` | `feab710698` | DD-2 extends the wrong class (High) | — |
| P-6 | 139 FTL templates use `enctype="multipart/form-data"` | `shared-state` | `grep -rl 'enctype.*multipart\|multipart/form-data' marlo-web/src/main/webapp/WEB-INF/ \| wc -l` → 139 | `feab710698` | DD-3 FormData approach scope changes (Low) | — |
| P-7 | `autoSave.js` successfully POSTs via `$.ajax` and handles JSON responses | `existence` | `codegraph_explore`: `autoSave.js:33-86` — `$.ajax({dataType: 'json', method: 'POST', url: baseURL + '/autosaveWriter.do', ...})` | `feab710698` | jQuery AJAX infrastructure assumption changes (Low) | — |
| P-8 | `save()` on BaseAction returns `SUCCESS`; some actions also return `REDIRECT` for URL-based redirect | `live-path` | `BaseAction.java:8722-8724`: `public String save() { return SUCCESS; }`; `ProjectDescriptionAction.java:1390`: `return SUCCESS;`, `ProjectDescriptionAction.java:1397`: `return REDIRECT;` | `feab710698` | AjaxAwareRedirectResult must handle both result codes (Low) | — |
| P-9 | The `marlo-default` package's `<result-types>` currently only defines `freemarker` | `location` | `struts.xml:43-47`: `<result-types><result-type name="freemarker" ... /></result-types>` | `feab710698` | Registration of the new result type may conflict (Low) | — |
| P-10 | jQuery is globally available on all MARLO pages via `header.ftl` | `existence` | `header.ftl:4`: `globalLibs` includes `jquery`, `noty` (execution.md pre-flight) | `68e585f815` | DD-3 and the entire JS module design change (Low) | — |
| P-11 | `RedirectMessageInterceptor` stores messages for any `ServletActionRedirectResult`, subclasses included | `live-path` | `RedirectMessageInterceptor.java` `after()`: `result instanceof ServletRedirectResult \|\| result instanceof ServletActionRedirectResult` → `session.put(...)`; `before()` removes and re-adds them | `ce24ab6eee` | DD-7 and DD-8 are unneeded (Low) | — |
| P-12 | The 500, 403 and 404 pages share `.errorContent`; the 401 page is the login form | `location` | `WEB-INF/global/pages/error/{500,403,404}.ftl`: `<div class="borderBox errorContent">`; `401.ftl` includes `loginForm.ftl` | `ce24ab6eee` | DD-5 misclassifies an error page as a session timeout and reloads (Low) | — |
| P-13 | Project Description's `input` result renders the same section FTL | `location` | `struts-projects.xml:406`: `<result name="input">/WEB-INF/crp/views/projects/projectDescription.ftl` | `ce24ab6eee` | The resubmit branch of DD-5 never fires on the pilot (Low) | — |
| P-14 | The native submit runs `sanitizeInputs` and the currency/percentage unformatting as jQuery `submit` handlers | `live-path` | `global.js:31` `$('form').on('submit', … sanitizeInputs())`; `utils.js:66-71` and `utils.js:93-98` `$("form").submit(…)` set readonly + strip the format | `ce24ab6eee` | DD-6 snapshot/restore is unneeded (Low) | — |
| P-15 | The error and permission outcomes are served with HTTP 200 | `live-path` | `struts.xml:595-632` global results; `ErrorStatusLogInterceptor` and `UnhandledExceptionAction` only log the code, no `setStatus` | `ce24ab6eee` | DD-5 could branch on the status code instead (Low) | — |

---

## 17. Open Risks

| # | Risk | Likelihood | Impact | Mitigation |
|---|---|---|---|---|
| R-1 | A section's `save()` returns a non-standard result code the custom result doesn't handle | Low | Medium | P-8 identifies `REDIRECT` as the known alternative; the result type delegates unknown codes to the parent class |
| R-2 | Some sections' save logic populates `actionMessages` with HTML that breaks JSON serialization | Low | Low | Messages are i18n strings; HTML content in messages is already escaped by Struts |
| R-3 | A browser extension or corporate proxy strips `X-Requested-With` header | Low | Low | Graceful degradation: native POST fires as fallback |
| R-4 | After a save that completes the last missing section, the project Submit button stays hidden until a reload: `validateThisSection()` only hides it | Medium | Low | The menu's Check button (`projectSubmit.js`) still reveals it in place; revisit if users miss it |
| R-5 | The `concurrency` flag reads session key `concurrenceMessage`, which no Java code sets | High | Low | FN-009 is inert today, as the field was before; decide in Phase 2 whether to wire it |
| R-6 | `ajaxSave.js` strings are hardcoded English, like the ones in `global.js` | High | Low | i18n debt shared with `global.js`; move both to i18n keys in a later change |
| R-7 | A section form that posts to another action would get its flag from the rendering action (DD-7) | Low | Medium | Convention `[@s.form action=actionName]`; check per section before it joins |

---

## Budget

| Metric | Estimate |
|---|---|
| Expected tasks | 7 |
| Expected LOC | ~350 (Java ~150, JS ~150, XML ~50) |
| Expected review rounds | 2 per task (new infrastructure with no precedent in this codebase) |
