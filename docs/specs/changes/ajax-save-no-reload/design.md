# AJAX Save Without Page Reload — Design

**Spec ID:** CHG-AJAXSAVE-001
**Status:** Draft
**Owner:** IBD Team
**Last Updated:** 2026-12-04
**Implements requirements:** FN-001 through FN-009, NF-001 through NF-004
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
- **Modified:** `src/main/webapp/WEB-INF/global/pages/header.ftl` — include `ajaxSave.js` after `global.js`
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

Loaded after `global.js` via `header.ftl`. Activates when it detects the standard Struts save button (`[name="save"]` or `.button-save`).

**Initialization flow:**

1. On `document.ready`, find the form's save button(s)
2. Attach a click handler that calls `event.preventDefault()` before the native submit
3. Build `FormData` from `$('form:first')` — handles both text-only and multipart forms
4. POST via `$.ajax` with `X-Requested-With: XMLHttpRequest` (jQuery sets this by default)
5. On success: parse JSON, render messages, render errors, sync fields, call `validateThisSection()`
6. On error: show noty error, re-enable save button
7. On non-JSON response (session timeout): `window.location.href = loginUrl`

**Message rendering** (replaces `showNotificationMessages()` for the AJAX path):

| Message format | Display |
|---|---|
| `"message:..."` | Green success noty (same as current `showNotificationMessages()` success branch) |
| `"draft:..."` | Blue info noty (same as current draft branch) |
| Other strings with errors present | Orange warning noty: "saved with warnings" |
| `success: false` | Red error noty with error summary |

**Field error rendering:**

1. Clear all previous `.fieldError` markers and error `<span>` elements
2. For each entry in `errors`: find the input by `name` attribute, add `.fieldError` class to its container, inject error `<span>` after the input
3. Scroll to the first error if not in viewport

**Save button state:**

| Phase | Button state |
|---|---|
| Click | `turnSavingStateOn(button)` — existing function in `global.js:699` |
| AJAX success | `turnSavingStateOff(button)` — existing function in `global.js:705` |
| AJAX error | `turnSavingStateOff(button)` + error noty |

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

For AJAX requests that hit a non-200 result (401, 403, 404), the `AjaxAwareRedirectResult` returns a JSON error body with the appropriate status code, and `ajaxSave.js` handles it (redirect to login for 401, show error for others).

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

For any section: change `type="ajaxAwareRedirect"` back to `type="redirectAction"` in the Struts XML. No code changes needed. The `ajaxSave.js` module detects the form submission succeeded (the native POST navigates away) and does nothing.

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

### DD-5: Session timeout detection via content-type sniffing

**Decision:** `ajaxSave.js` detects session timeout by checking the response `Content-Type`. If it's not `application/json`, the response is assumed to be the HTML login page, and the user is redirected.

**Rationale:** When the session expires, Shiro/Struts redirects to the login page. The AJAX call follows this redirect transparently (browsers follow 302s on XHR), receiving the login HTML as the response body. Checking `Content-Type` is simpler and more reliable than parsing the response body.

---

## 16. Premise Ledger

**Verified: 7 | UNVERIFIED: 1**
**UNVERIFIED split: High: 0, Low: 1**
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
| P-10 | jQuery is globally available on all MARLO pages via `header.ftl` | `existence` | UNVERIFIED — confirm at source before relying on it | — | DD-3 and the entire JS module design change (Low) | T01 implementer confirms during pilot |

---

## 17. Open Risks

| # | Risk | Likelihood | Impact | Mitigation |
|---|---|---|---|---|
| R-1 | A section's `save()` returns a non-standard result code the custom result doesn't handle | Low | Medium | P-8 identifies `REDIRECT` as the known alternative; the result type delegates unknown codes to the parent class |
| R-2 | Some sections' save logic populates `actionMessages` with HTML that breaks JSON serialization | Low | Low | Messages are i18n strings; HTML content in messages is already escaped by Struts |
| R-3 | A browser extension or corporate proxy strips `X-Requested-With` header | Low | Low | Graceful degradation: native POST fires as fallback |

---

## Budget

| Metric | Estimate |
|---|---|
| Expected tasks | 7 |
| Expected LOC | ~350 (Java ~150, JS ~150, XML ~50) |
| Expected review rounds | 2 per task (new infrastructure with no precedent in this codebase) |
