# AJAX Save Without Page Reload — Requirements

**Spec ID:** CHG-AJAXSAVE-001
**Status:** Draft
**Type:** Change
**Deliverable:** software
**AI Agent:** no
**Approval Mode:** gated
**Owner:** IBD Team
**Reviewers:** PMU lead, Tech lead
**Last Updated:** 2026-12-04
**Related PRD sections:** docs/prd.md §1 (reliable system of record), §4.3 (coordinator can complete a full cycle)
**Related UX/UI Design sections:** docs/ux-ui/design.md §1 (1-04 Forgiving but auditable, 1-09 Progressive disclosure)
**Related TRD sections:** docs/trd/trd.md §1 (system overview), §5 (validation & save pipeline)
**Companion ai-context docs:** reports/ai-context/save-validation-matrix.md, reports/ai-context/frontend-composition-map.md

---

## 1. Overview

This spec replaces the synchronous full-page-reload save cycle with an AJAX-based save that persists data to the database and updates the page in-place. The save pipeline (interceptor stack → `validate()` → manager save chain) remains identical; only the HTTP transport and the result presentation change.

---

## 2. Problem Statement

Every section save in MARLO triggers a native form POST → Struts `redirectAction` (HTTP 302) → full page GET. This forces a 2–5 second reload that:

- **Loses scroll position** on long forms (POWB, AR, Deliverables) — (confirmed: `redirectAction` issues 302; `global.js:699` only adds spinner, does not intercept submit).
- **Collapses all open accordions and expandable blocks** back to their default state — (confirmed: no client-side state persistence across the redirect).
- **Breaks user flow** — the loading overlay (`container_page_load`) blocks interaction during the entire round-trip.
- **Increases perceived latency** — the full `prepare()` → FTL render cycle reruns for data the user just submitted.

289 `redirectAction` results exist across 18 `struts-*.xml` files (confirmed: `grep -c 'type="redirectAction"'`). 139 FTL templates use `multipart/form-data` (confirmed: `grep -rl 'enctype.*multipart'`). No Struts `TokenInterceptor` is configured (confirmed: absent from `struts.xml` interceptor stacks).

(see docs/prd.md §4.3 — a coordinator should complete a full annual cycle without one-on-one support; constant reloads on every save add friction that works against this goal)

---

## 3. In-Scope Requirements

### Functional Requirements

#### CHG-AJAXSAVE-001-FN-001 — AJAX Form Submission

The system SHALL intercept the native form submit when the user clicks Save, and POST the form data via XMLHttpRequest (AJAX) instead of a synchronous browser POST.

##### Scenario: Standard save on a text-only section

- GIVEN the user is editing Project Description with JavaScript enabled
- WHEN they click the Save button
- THEN the form data is submitted via AJAX POST to the same Struts action URL
- AND the browser does NOT navigate away from the page
- AND the scroll position is preserved
- AND all open accordions remain in their current state
- BUT it must NOT bypass the interceptor stack, `validate()`, or the manager save chain
- AND IT MUST include the same form fields that a native POST would include

##### Scenario: Save on a multipart section (file upload)

- GIVEN the user is editing a Deliverable section with a file attachment field
- WHEN they click Save with a file selected
- THEN the form data is submitted via AJAX using `FormData` with `enctype: multipart/form-data`
- AND the file is uploaded successfully
- AND the response is handled identically to a text-only save
- BUT it must NOT corrupt the file upload or drop form fields

#### CHG-AJAXSAVE-001-FN-002 — JSON Save Response

The system SHALL return a JSON response when the Struts action detects an AJAX request (via `X-Requested-With: XMLHttpRequest` header), containing:

- `success` (boolean): whether the save completed without validation errors
- `messages` (array of strings): action messages (success confirmations, warnings)
- `errors` (map of field path → error message): validation errors from `invalidFields`
- `fieldErrors` (map of field path → error messages): Struts field-level errors
- `updatedFields` (map of field name → value): server-modified values (IDs, timestamps, `modifiedBy`)

##### Scenario: Successful save response

- GIVEN the save completed without validation errors
- WHEN the JSON response is returned
- THEN `success` is `true`
- AND `messages` contains the i18n `saving.saved` text
- AND `errors` is empty
- AND `updatedFields` contains any server-generated values

##### Scenario: Validation failure response

- GIVEN the save triggered validation errors (e.g., required field empty)
- WHEN the JSON response is returned
- THEN `success` is `false`
- AND `errors` contains the field paths and their error messages
- AND the HTTP status code is 200 (not 4xx — Struts validation is application-level, not protocol-level)

#### CHG-AJAXSAVE-001-FN-003 — Client-Side Message Rendering

The system SHALL display save results as in-page notifications without reloading.

##### Scenario: Success notification

- GIVEN a successful AJAX save response
- WHEN the response is processed
- THEN a success notification appears using the `noty` library (already used by autoSave)
- AND the notification auto-dismisses after 3 seconds
- AND the save button returns to its enabled state
- BUT it must NOT show the hidden `#generalMessages` list that the redirect path uses

##### Scenario: Validation error display

- GIVEN a validation failure AJAX save response with field-level errors
- WHEN the response is processed
- THEN each errored field is highlighted using the existing `fieldError` CSS class
- AND the error message text appears next to the field (same DOM position as server-rendered `@s.fielderror`)
- AND the page scrolls to the first error if it is not in the viewport
- AND a summary error notification appears via `noty`
- BUT it must NOT leave stale error indicators from a previous save attempt

#### CHG-AJAXSAVE-001-FN-004 — Graceful Degradation

The system SHALL fall back to the native form POST + `redirectAction` (HTTP 302) path when JavaScript is disabled or when the AJAX request fails.

##### Scenario: JavaScript disabled

- GIVEN the user has JavaScript disabled in their browser
- WHEN they click Save
- THEN the native form POST fires as it does today
- AND the Struts `redirectAction` result issues the 302 redirect
- AND the page reloads with messages rendered via `generalMessages.ftl`
- AND behavior is identical to the current production system

##### Scenario: AJAX request network failure

- GIVEN the AJAX POST fails due to network error (timeout, connection lost)
- WHEN the error handler fires
- THEN the save button is re-enabled
- AND an error notification appears via `noty` informing the user the save failed
- AND the form data is NOT lost (the page remains as-is)
- BUT it must NOT silently fail — the user MUST know the save did not persist

#### CHG-AJAXSAVE-001-FN-005 — Session Timeout Handling

The system SHALL detect when a session has expired during an AJAX save and redirect the user to the login page.

##### Scenario: Session expired during save

- GIVEN the user's session has expired (timed out or logged out in another tab)
- WHEN the AJAX save response arrives
- THEN the system detects a non-JSON response (the HTML login page) or a 302 redirect to login
- AND the user is redirected to the login page
- BUT it must NOT show a garbled notification with HTML content

#### CHG-AJAXSAVE-001-FN-006 — Server-Updated Field Sync

The system SHALL update the DOM with server-modified field values after a successful AJAX save.

##### Scenario: Timestamp and modification metadata update

- GIVEN the user saves a section successfully via AJAX
- WHEN the response `updatedFields` contains `modifiedBy` and `activeSince`
- THEN the "Last edited by" display updates in-place
- AND the modification timestamp updates in-place
- BUT it must NOT overwrite fields the user is currently editing

#### CHG-AJAXSAVE-001-FN-007 — Section Validation Status Update

The system SHALL trigger the existing section validation check (`validateThisSection()` from `autoSave.js`) after a successful AJAX save to update the sidebar completion indicators.

##### Scenario: Section status after save

- GIVEN the user saves a section successfully via AJAX
- WHEN the save response is processed
- THEN `validateThisSection()` is called to refresh the sidebar section status
- AND the section's completion indicator updates without page reload

#### CHG-AJAXSAVE-001-FN-008 — AutoSave Draft Cleanup

The system SHALL ensure the autoSave draft file is deleted after a successful real save, whether AJAX or native.

##### Scenario: Draft file deleted on AJAX save

- GIVEN an autoSave draft file exists for the current section
- WHEN the user performs a successful AJAX save
- THEN the draft file is deleted server-side (this already happens in the action's `save()` method)
- AND the autoSave `draft` flag is reset client-side
- AND the draft indicator disappears from the UI

#### CHG-AJAXSAVE-001-FN-009 — Concurrency Detection

The system SHALL report concurrent-edit state in the AJAX response so the concurrency warning can be shown without a reload.

##### Scenario: Another user saved while editing

- GIVEN another user saved the same section while the current user was editing
- WHEN the current user performs an AJAX save
- THEN the JSON response includes a `concurrency` flag
- AND the concurrency warning message is displayed in-page
- BUT it must NOT silently overwrite the other user's changes without notification

### Non-Functional Requirements

#### CHG-AJAXSAVE-001-NF-001 — Save Latency

The perceived save latency (from click to success notification) SHOULD be under 1 second for text-only sections on a typical connection, eliminating the full page render cycle.

#### CHG-AJAXSAVE-001-NF-002 — Zero Data Integrity Regression

The same interceptor stack, `validate()` method, Validator class, and manager save chain MUST execute for every AJAX save — identical to the native POST path. No shortcut, no bypass, no alternative pipeline.

##### Scenario: Pipeline parity verification

- GIVEN the AJAX save and the native POST save for the same section and same input
- WHEN both complete successfully
- THEN the database state is identical
- AND the same validation errors are reported for the same invalid input
- AND the same phase replication occurs
- BUT it must NOT introduce a second save path that diverges from the established pipeline

#### CHG-AJAXSAVE-001-NF-003 — Incremental Rollout

The system MUST support incremental activation per section. Each Struts action mapping can independently use the new result type or retain the existing `redirectAction`.

#### CHG-AJAXSAVE-001-NF-004 — Trivial Revert

Reverting a section from AJAX save to the traditional redirect MUST require only changing the `type` attribute in the Struts XML mapping back to `redirectAction`. No Java code changes, no JS changes, no migration needed.

---

## 4. Out-of-Scope

| # | Item | Rationale |
|---|---|---|
| OS-1 | Replacing autoSave draft-to-file mechanism | AutoSave is a crash-recovery draft; this spec addresses the real database save |
| OS-2 | Converting `prepare()` to partial load | `prepare()` continues to load the full entity on GET; AJAX avoids calling it again after save |
| OS-3 | SPA or client-side routing | Pages remain server-rendered by FTL |
| OS-4 | Modifying the interceptor/validator pipeline | The pipeline is untouched — only the transport and result type change |
| OS-5 | Modifying the REST API (`/api/*`) | This change is in the Struts layer only |
| OS-6 | Phase replication feedback in the response | Replication runs silently as it does today; deferred to a future enhancement |

---

## 5. Personas Affected

| Persona | Impact |
|---|---|
| Cluster / Project Coordinator | Primary beneficiary: saves dozens of times per session across Description, Partners, Deliverables, Activities, Innovations, OICRs |
| PMU | Benefits on POWB and Annual Report synthesis sections |
| QA Reviewer | Benefits when saving feedback on sections |
| Program Admin | Benefits on admin configuration saves |
| All users | Consistent faster save experience across the platform |

---

## 6. Acceptance Criteria

Acceptance criteria are embedded as scenarios in each requirement above. Summary:

| Requirement | Key AC |
|---|---|
| FN-001 | AJAX POST fires, no navigation, scroll preserved, accordions preserved, pipeline not bypassed |
| FN-002 | JSON contains success/messages/errors/updatedFields; validation failures return in JSON |
| FN-003 | Success noty, error noty with field highlighting, scroll to first error, stale indicators cleared |
| FN-004 | JS disabled → native POST works exactly as today; network failure → user notified, data not lost |
| FN-005 | Expired session → redirect to login, no garbled HTML |
| FN-006 | modifiedBy and timestamp update in DOM; user-editing fields not overwritten |
| FN-007 | validateThisSection() fires after save, sidebar updates |
| FN-008 | Draft file deleted server-side, draft flag reset client-side |
| FN-009 | Concurrency flag in response, warning displayed |
| NF-002 | DB state identical between AJAX and native save for same input |
| NF-003 | Each section independently activatable |
| NF-004 | Revert = one XML attribute change |

---

## 7. Defect Classes and Gates

| Defect Class | Gate | Automated? |
|---|---|---|
| **Data integrity** — AJAX save produces different DB state than native save | Compile gate + DB state comparison test (same input → same output for both paths) | Yes (test) |
| **Message rendering** — success/error/validation messages not shown or shown wrong | E2E test on pilot section; manual verification on others | Partial (pilot automated, rest manual at HITL pause) |
| **Graceful degradation** — JS failure leaves form unable to save | Manual test with JS disabled in browser | No — human check at HITL pause |
| **File upload** — multipart forms fail or drop fields via AJAX | E2E test on a file-upload section (Phase 2) | Yes (test) |
| **Session timeout** — AJAX gets HTML login page, shows garbled notification | Manual test with expired session | No — human check at HITL pause |
| **State sync** — server-updated fields not reflected in DOM | Manual verification of modifiedBy/timestamp after save | No — human check at HITL pause |
| **Concurrent edit** — silent overwrite without notification | Manual test with two browsers editing same section | No — human check at HITL pause |

**Accepted risk:** The manual gate defect classes (graceful degradation, session timeout, state sync, concurrent edit) have no automated check. They are covered by manual testing at each phase's HITL pause. This is acceptable because: (a) these edge cases are deterministic and testable, not probabilistic, (b) the pilot phase catches them before broad rollout, (c) the trivial revert (NF-004) is the safety net.

---

## 8. Constitutional Compliance Checklist

| Rule | Compliance |
|---|---|
| Phased data is forward-only | Unchanged — save pipeline is identical |
| Save pipeline pattern is non-negotiable | Unchanged — interceptor → validate() → manager save chain runs for AJAX saves |
| Spring MVC owns `/api/*` | Unchanged — this change is in the Struts layer |
| Specificities via parameters + custom_parameters | Not applicable |
| Schema changes ship as Flyway migrations | Not applicable — no schema changes |
| GPL header on new Java files | Will be applied to `AjaxAwareRedirectResult.java` |
| Code style (2-space, 120 char, braces, Checkstyle) | Will be verified |
| English only in code | Will be followed |
| Never commit to main | Feature branch from staging |
| Java 17 + run-marlo-java17.sh | Will be used |
| No dependency downgrades | Not applicable |
| No credential files | Not applicable |

---

## 9. Open Questions

| # | Question | Impact | Status |
|---|---|---|---|
| OQ-1 | Should `updatedFields` include the section's new `modifiedJustification` text or only metadata? | Affects FN-006 field sync scope | Open |
| OQ-2 | Do any sections have custom redirect logic (e.g., redirect to a different section after save)? | The `REDIRECT` result in `ProjectDescriptionAction.save()` redirects to a URL selected by the user; this path may need special handling | Open — verify at pilot |

---

## 10. Decision Log

| Date | Decision | Rationale |
|---|---|---|
| 2026-12-04 | Custom Struts result type (Option B) over per-action conditional (Option A) | One implementation point, structural graceful degradation, mechanical XML swap. See proposal.md Approach Options |
| 2026-12-04 | Full depth chosen | Cross-cutting change touching all save paths, 289 XML mappings, critical pipeline adjacency |
| 2026-12-04 | Phased rollout starting with Project Description | Lowest-risk section (no file uploads, simple form), validates the full AJAX cycle before broader activation |
| 2026-12-04 | No CSRF token handling needed | Confirmed: Struts `TokenInterceptor` is not configured in any interceptor stack |
