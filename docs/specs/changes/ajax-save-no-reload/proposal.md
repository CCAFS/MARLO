# Proposal: AJAX Save Without Page Reload

## Document Control

| Field | Value |
|---|---|
| Spec Path | `changes/ajax-save-no-reload` |
| Slug | `ajax-save-no-reload` — derived from free-text argument ("AJAX-based save without page reload") |
| Type | Change |
| Deliverable | software |
| Approval Mode | gated |
| Stack (detected) | Java 17 / Struts 2.5 / Hibernate-JPA / FreeMarker / jQuery / Maven / Tomcat 9 (`marlo-parent/pom.xml`) → `error-handling-patterns`, `api-design-principles` |
| Author | AKILI `/akili-propose` |
| Date | 2026-12-04 |

---

## Intent

Replace the synchronous full-page-reload save cycle (native form POST → Struts `redirectAction` 302 → full GET) with an AJAX-based save that persists data to the database and updates the page in-place, so users never lose their scroll position, open accordions, or mental context.

---

## Problem / Current Behavior

Every section save in MARLO forces a full page reload. The cycle is:

1. User clicks **Save** → native `<form>` POST fires (confirmed: `global.js:699` only adds spinner/disabled state, does not intercept the submit).
2. The Struts action's `save()` method runs the interceptor stack → `validate()` → manager save chain, then returns `SUCCESS`.
3. Struts resolves `SUCCESS` to `type="redirectAction"` (confirmed: **289 `redirectAction` results** across 18 `struts-*.xml` files; `struts-projects.xml` alone has 91).
4. The browser follows the HTTP 302, triggering a full GET → `prepare()` → `execute()` → FTL render.

**Consequences for the user:**

- Scroll position is lost (long forms like POWB, Annual Report, Deliverables).
- All open accordions / expandable blocks collapse back to default state.
- The 2–5 second reload breaks flow, especially on slower connections or large sections.
- The loading overlay (`container_page_load`) blocks interaction during the entire round-trip.

**Existing AJAX precedent in the codebase:** `struts-json.xml` already has **155 JSON-type actions** under the `json-default` package with their own `jsonStack` interceptor stack (`struts-json.xml:1–50`). These use `type="json"` results and return `Map<String, Object>` via getters. The autoSave mechanism (`autoSave.js:33–86`) successfully POSTs via `$.ajax` — but writes to a flat file on disk, not to the database.

---

## Proposed Outcome

After this change, clicking **Save** on any MARLO section form will:

1. Intercept the native form submit via JavaScript.
2. POST the form data via AJAX to the **same Struts action** (same interceptor stack, same `validate()`, same manager save chain — no bypass).
3. Receive a JSON response containing: save status (success/failure), action messages, validation errors with field paths, and any server-updated field values (IDs, timestamps, modified-by).
4. Update the page in-place: show success/error notifications (using the existing `noty` library), highlight invalid fields, update server-generated values — **without reloading**.
5. Preserve scroll position, accordion state, and all client-side UI state.

---

## Scope

### In scope

| # | Item | Detail |
|---|---|---|
| S1 | **New Struts result type or result adapter** | A reusable `type="json"` (or custom) result that serializes action messages, field errors, and a small data payload as JSON when the request is AJAX, while preserving the existing `redirectAction` for non-AJAX (graceful degradation). |
| S2 | **Global JS save interceptor** | Modify `global.js` (or a new `ajaxSave.js`) to intercept the save button's form submit, POST via `$.ajax`, and handle the JSON response (messages, errors, field updates). |
| S3 | **Validation error rendering on the client** | Map `invalidFields` from the JSON response to the existing field-error CSS classes and DOM elements that `forms.ftl` macros generate. |
| S4 | **Action message rendering on the client** | Show save-success and save-warning messages via `noty` notifications (already used by autoSave) instead of the server-rendered `generalMessages.ftl`. |
| S5 | **Server-updated field sync** | For fields the server modifies on save (auto-generated IDs, `modifiedBy`, `activeSince`, section validation status), include them in the JSON payload and update the DOM. |
| S6 | **Pilot: Project Description section** | Implement and validate the full cycle end-to-end on `ProjectDescriptionAction` first, then generalize. |
| S7 | **Graceful degradation** | If JavaScript fails or is disabled, the native POST + `redirectAction` path continues to work unchanged. |

### Phased rollout (recommended)

| Phase | Sections | Count |
|---|---|---|
| Phase 1 (pilot) | Project Description | 1 |
| Phase 2 | Project Partners, Deliverables, Funding Sources | 3 |
| Phase 3 | POWB sections, Annual Report sections | ~12 |
| Phase 4 | All remaining sections (Impact Pathway, Admin, etc.) | ~20+ |

---

## Non-Goals

| # | Explicitly excluded |
|---|---|
| NG1 | **Replacing the autoSave draft mechanism.** AutoSave continues to work as a crash-recovery draft-to-file. This change is about the real database save. |
| NG2 | **Converting `prepare()` to a partial-load model.** `prepare()` continues to load the full entity on GET. The AJAX save avoids calling it again after save. |
| NG3 | **SPA or client-side routing.** Pages continue to be server-rendered by FTL. Only the save round-trip becomes AJAX. |
| NG4 | **Replacing the interceptor / validator pipeline.** The same interceptor stack, `validate()`, and manager save chain run on every save — AJAX or not. |
| NG5 | **Modifying the REST API (`/api/*`).** This change is in the Struts layer only. |

---

## Affected Users, Systems, And Specs

| Affected | Impact |
|---|---|
| **All MARLO users** (coordinators, PL, PMU, QA, admins) | Positive: faster saves, no scroll/state loss |
| **global.js / autoSave.js** | Modified: save button handler changes from native POST to AJAX |
| **All `struts-*.xml` files** (18 files, 289 `redirectAction` results) | Modified: add conditional JSON result for AJAX requests |
| **BaseAction.java** | Modified: add method to serialize messages/errors as JSON |
| **FTL message templates** (`generalMessages.ftl`, section-specific message includes) | Minimal: continue to work for non-AJAX path; AJAX path renders messages client-side |
| **forms.ftl macros** | No change: existing `fieldError` CSS classes are reused by the client-side error renderer |
| **MessageStoreInterceptor** | Not used: messages in MARLO are stored directly on the action via `addActionMessage()`; not transported by an interceptor. AJAX path reads them from the JSON response instead of the redirect target. |
| `docs/trd/trd.md` §5 (Save Pipeline) | Should document the AJAX alternative after implementation |
| `reports/ai-context/save-validation-matrix.md` | Should note that the pipeline is now reachable via AJAX |

---

## Visual Reference

- Source: None
- Location: n/a
- Notes: This is a backend + JS infrastructure change. The visual outcome is the *absence* of a page reload — the user stays on the same page with their scroll and state preserved. No new UI components are introduced; existing `noty` notifications and field-error styles are reused.

---

## Requirement Delta Preview

### ADDED Requirements

- **AJAX save path:** When the save button is clicked and JavaScript is active, the form is submitted via `$.ajax` POST instead of a native form POST.
- **JSON save response:** The Struts action returns a JSON payload (`{success, messages[], errors{}, updatedFields{}}`) when it detects an AJAX request (`X-Requested-With: XMLHttpRequest`).
- **Client-side message rendering:** Success/error/warning messages display via `noty` toast notifications without page reload.
- **Client-side validation error rendering:** Field-level errors from `invalidFields` are mapped to the existing `fieldError` DOM elements generated by `forms.ftl` macros.
- **Server-updated field sync:** Fields modified server-side (IDs, timestamps, section status) are pushed back to the DOM via the JSON payload.

### MODIFIED Requirements

- **Save button handler** (`global.js` or new `ajaxSave.js`): `turnSavingStateOn()` / `turnSavingStateOff()` are called around the AJAX call instead of relying on the page reload to reset them.
- **Struts result configuration:** Each save action gains a conditional JSON result alongside its existing `redirectAction`, selected based on request headers.
- **`BaseAction` or a mixin:** Gains a method to build the JSON response map from `actionMessages`, `invalidFields`, `fieldErrors`, and any server-updated values.

### REMOVED Requirements

- None. The `redirectAction` path is preserved for graceful degradation.

---

## Approach Options

### Option A: Conditional result type per action (incremental)

Add a `type="json"` result named `"ajax_success"` to each action mapping in the Struts XML. The action's `save()` method checks `isAjax()` (via `X-Requested-With` header) and returns `"ajax_success"` instead of `SUCCESS`. The JSON result serializes the action's messages and a small data map.

**Pros:** Incremental rollout per section. No framework change. Each action explicitly opts in.
**Cons:** Touches every action's `save()` method and every Struts XML mapping. 289 mappings to update eventually.

### Option B: Custom Struts result type with auto-detection (recommended)

Create a single custom `ResultType` (e.g., `AjaxAwareRedirectResult`) that checks the request's `X-Requested-With` header. For AJAX requests, it serializes the action's messages/errors as JSON and returns HTTP 200. For non-AJAX requests, it issues the standard 302 redirect. Register it once in `struts.xml` and use it everywhere `redirectAction` is used today.

**Pros:** One implementation point. Each `struts-*.xml` changes the result `type` attribute from `redirectAction` to the new type — a mechanical find-and-replace. The action's `save()` method remains unchanged (still returns `SUCCESS`). Graceful degradation is built into the result type, not scattered across JS and Java.
**Cons:** Requires understanding Struts 2 `Result` internals. Slightly harder to debug. A single bug affects all saves.

### Option C: Interceptor-based AJAX response (rejected)

Add a post-save interceptor that checks for AJAX and rewrites the response. This would violate the established interceptor pipeline (interceptors run *before* the action, not after the result), and would fight Struts' execution model.

---

## Recommended Approach

**Option B — Custom Struts result type with auto-detection.**

Rationale:

1. **Smallest surface area.** One Java class (`AjaxAwareRedirectResult`) + one JS module (`ajaxSave.js`) + a mechanical `type` attribute swap in XML. The action code (`save()`, `validate()`, manager chain) is **untouched**.
2. **Graceful degradation is structural,** not conditional: non-AJAX requests get the exact same 302 they get today.
3. **Incremental rollout** is still possible: swap one mapping at a time, section by section.
4. **Existing precedent:** `struts-json.xml` already extends `json-default` and uses `type="json"` results, proving the JSON serialization pathway works in this Struts version.
5. **Risk is concentrated and testable:** one class to unit-test, one JS module to E2E-test, and the pipeline guarantee (same interceptors, same validate, same manager chain) means no regression in data integrity.

---

## Risks, Dependencies, And Open Questions

| # | Risk / Dependency | Mitigation |
|---|---|---|
| R1 | **File uploads via multipart POST** (deliverable metadata, documents) may not serialize correctly in `$.ajax`. | Use `FormData` with `processData: false, contentType: false` for forms with file inputs. Pilot on a file-upload section in Phase 2. |
| R2 | **CSRF / Struts token interceptor** may reject AJAX POST if the token is not resent. | Include the Struts token in the AJAX request headers or form data. Verify on pilot. |
| R3 | **Session timeout during AJAX save** would return an HTML login page as the "JSON" response. | Detect non-JSON response (or HTTP 401/302) in the AJAX error handler and redirect to login. |
| R4 | **Concurrency message** (`#concurrenceMessage`) currently relies on page reload to show stale-data warnings. | Include concurrency state in the JSON payload; show it client-side. |
| R5 | **Section validation sidebar** (`validateThisSection()` in `autoSave.js`) already fires via AJAX after autoSave. The real save should trigger the same update. | Call `validateThisSection()` on AJAX save success, same as autoSave does. |
| R6 | **289 Struts XML mappings** to update. | Mechanical find-and-replace of `type="redirectAction"` → `type="ajaxAwareRedirect"`. Can be done in one commit per `struts-*.xml` file. |
| OQ1 | **Should the autoSave draft file be deleted on AJAX save success?** Currently it's deleted inside the action's `save()` method before returning `SUCCESS` — this still works with AJAX. Confirm. | Verify on pilot. |
| OQ2 | **Phase replication feedback.** Some saves trigger forward replication to future phases. Should the AJAX response report replication status? | Deferred to Phase 3. For now, replication runs silently as it does today. |

---

## Success Criteria

| # | Criterion | Measurement |
|---|---|---|
| SC1 | Save completes without page reload on the pilot section (Project Description) | Manual verification: scroll position and accordion state preserved after save |
| SC2 | Validation errors display inline on the same page without reload | Trigger a known validation failure; verify field-level errors appear client-side |
| SC3 | Graceful degradation: with JS disabled, the native POST + 302 redirect works exactly as before | Test with JS disabled in browser |
| SC4 | No data integrity regression: the same interceptor stack, validate(), and manager save chain run | Compare DB state after AJAX save vs. traditional save for the same input |
| SC5 | Save latency perceived by user drops (no full page render cycle) | Measure time from click to success notification: target < 1s for Description |
| SC6 | autoSave draft file is correctly deleted after real save | Verify draft file absence after save success |

---

## Next Step

```
/akili-specify changes/ajax-save-no-reload
```
