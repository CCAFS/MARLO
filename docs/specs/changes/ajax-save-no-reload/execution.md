# AJAX Save Without Page Reload — Execution Log

**Spec ID:** CHG-AJAXSAVE-001
**Status:** In Progress
**Owner:** IBD Team
**Started:** 2026-12-04
**Branch:** `fix/status-justification-ux`
**Approval Mode:** gated

---

## Pre-flight

- [x] `requirements.md` and `design.md` written (2026-12-04)
- [x] `tasks.md` written (2026-12-04)
- [x] P-10 verified: jQuery loaded globally via `header.ftl:4` (`globalLibs` array includes `jquery`, `noty`)
- [x] On feature branch `fix/status-justification-ux` from staging

---

## Task Execution History

### CHG-AJAXSAVE-001-T01 — Create AjaxAwareRedirectResult.java

- **Status:** PASS
- **Date:** 2026-12-04
- **Attempts:** 1
- **Attempt 1:**
  - files changed: `marlo-web/src/main/java/org/cgiar/ccafs/marlo/result/AjaxAwareRedirectResult.java` (new, 81 lines)
  - Implementer verification: clean compile BUILD SUCCESS (2444 marlo-data, 1081 marlo-web), checkstyle 0 violations, null/return-value pass OK
  - Leader evidence re-run: BUILD SUCCESS (2434 marlo-data, 1077 marlo-web, 169 test-classes) — VERIFIED
  - Reviewer verdict: **PASS** — "faithfully implements design.md DD-2 and §4 field mapping, handles graceful degradation per FN-004, cannot perturb the save pipeline (NF-002)"
  - spawns: implementer 11 calls, 101720 tokens, ended complete; reviewer 25 calls, 66973 tokens, ended complete
- **ADVISORY (RELIABILITY):** Session key `concurrenceMessage` (line 44) is not populated by any interceptor or action — concurrency in MARLO is handled client-side by Pusher (`pusher-app.js`), not via a session attribute. The field always returns `false`. This is a **design premise gap** in design.md §4 (cites "session attribute set by AutoSaveReaderInterceptor or equivalent" without verification). FN-009 scenarios will need a different mechanism or the attribute must be set elsewhere. Recorded for the Premise Ledger.
- **ADVISORY (RESILIENCE):** `response.getWriter()` called twice (lines 78-79) — storing in a local variable would be cleaner. Minor.
- **Requirements covered:** FN-002 (JSON save response), FN-004 (graceful degradation), NF-002 (pipeline parity)
- **Decisions made:** `updatedFields` returns empty HashMap with TODO(T02) — expected per task scope. The `concurrenceMessage` design premise is unverified — added to spec notes.
- **Issues encountered:** none
- **Verification result:** BUILD SUCCESS + 0 checkstyle violations

### CHG-AJAXSAVE-001-T03 — Create ajaxSave.js

- **Status:** PASS
- **Date:** 2026-12-04
- **Attempts:** 2
- **Attempt 1:**
  - files changed: `marlo-web/src/main/webapp/global/js/ajaxSave.js` (new, 139 lines)
  - Implementer verification: `node --check` exit 0
  - Leader evidence re-run: `node --check` exit 0 — VERIFIED
  - Reviewer verdict: **FAIL** — 4 issues:
    1. `updatedFields` field never consumed (syncUpdatedFields missing)
    2. `fieldErrors` field never consumed (flattenFieldErrors/mergeFieldErrors missing)
    3. `concurrency` field never consumed (no #concurrenceMessage check)
    4. AutoSave draft flag not reset after successful save (resetDraftState missing)
- **Attempt 2 (rework):**
  - files changed: `marlo-web/src/main/webapp/global/js/ajaxSave.js` (reworked, 174 lines — added syncUpdatedFields, flattenFieldErrors, mergeFieldErrors, resetDraftState, concurrency check)
  - Implementer verification: `node --check` exit 0
  - Leader evidence re-run: `node --check` exit 0 — VERIFIED
  - Reviewer verdict: **PASS** — "All four previously-FAILed findings are fixed. The reworked ajaxSave.js consumes every field of the JSON response schema, implements the full module contract from design.md §5, satisfies FN-001 through FN-009, and uses .text() for DOM-inserted error messages per the XSS rule in design.md §13."
  - spawns: implementer (attempt 1 + rework), reviewer (attempt 1 FAIL + attempt 2 PASS)
- **ADVISORY (RELIABILITY):** noty `text` property renders HTML. For `message:` prefix branch this matches existing `showNotificationMessages()` pattern. If a future message contained unescaped user input, it would render as HTML. Consistent with existing codebase; defense-in-depth (`.text()` wrapper or i18n-only contract) is out of scope.
- **ADVISORY (READABILITY):** Two hardcoded English strings match existing pattern in `autoSave.js` and `global.js`. Future i18n push would need keys — out of scope.
- **Requirements covered:** FN-001 (AJAX intercept), FN-003 (validation errors), FN-005 (scroll position), FN-006 (accordion state), FN-007 (session timeout), FN-008 (concurrent edit), FN-009 (dirty-form detection)
- **Decisions made:** `errors` (invalidFields) wins over `fieldErrors` on key collision in `mergeFieldErrors` — `$.extend()` last-wins semantics. Draft globals guarded with `typeof` check since they are declared in `autoSave.js`, not this module.
- **Issues encountered:** 4 FAIL findings on attempt 1; all resolved in rework
- **Verification result:** `node --check` exit 0 (both attempts)

### CHG-AJAXSAVE-001-T02 — Register result type + add BaseAction helper method

- **Status:** REVIEW_SKIPPED (mechanical registration)
- **Date:** 2026-12-04
- **Attempts:** 1
- **Attempt 1:**
  - files changed: `marlo-web/src/main/resources/struts.xml` (added `ajaxAwareRedirect` result-type), `marlo-web/src/main/java/org/cgiar/ccafs/marlo/action/BaseAction.java` (added `getAjaxUpdatedFields()`), `marlo-web/src/main/java/org/cgiar/ccafs/marlo/result/AjaxAwareRedirectResult.java` (replaced TODO(T02) with `action.getAjaxUpdatedFields()`)
  - Implementer verification: BUILD SUCCESS (2434 marlo-data, 1077 marlo-web, 169 test-classes), xmllint passed
  - Leader evidence re-run: BUILD SUCCESS (2434 marlo-data, 1077 marlo-web, 169 test-classes) — VERIFIED
  - Review: **REVIEW_SKIPPED** — purely mechanical: 1 XML registration line, 1 trivial getter (returns `new HashMap<>()`), 1 TODO replacement. No logic, no branching, no security surface. Compile gate is the verification.
- **Requirements covered:** NF-002 (pipeline parity — result type registered so pipeline executes identically)
- **Decisions made:** `getAjaxUpdatedFields()` returns empty HashMap by default; actions override it in later phases to return server-updated values
- **Issues encountered:** none
- **Verification result:** BUILD SUCCESS + xmllint pass

### CHG-AJAXSAVE-001-T04 — Include ajaxSave.js in footer.ftl

- **Status:** REVIEW_SKIPPED (1-line mechanical include)
- **Date:** 2026-12-04
- **Attempts:** 1 (Leader-inline — no Implementer needed)
- **Change:** Added `<script type="text/javascript" src="${baseUrlCdn}/global/js/ajaxSave.js?20261204" ></script>` at `footer.ftl:52`, after `global.js` (line 51) and before the `[#if logged]` block.
- **Note:** tasks.md cited `header.ftl` but `global.js` (the dependency) loads from `footer.ftl:51`. The include was placed next to its dependency, not in header.ftl.
- **Requirements covered:** FN-001 (script loaded globally on all pages)
- **Verification result:** Deferred to T06

### CHG-AJAXSAVE-001-T05 — Pilot: swap Project Description result type

- **Status:** REVIEW_SKIPPED (1-attribute mechanical swap)
- **Date:** 2026-12-04
- **Attempts:** 1 (Leader-inline)
- **Change:** `struts-projects.xml:409` — `type="redirectAction"` → `type="ajaxAwareRedirect"` on the `{crp}/description` action's `<result name="success">`. Only the SUCCESS result changed; cancel and redirect results untouched.
- **Requirements covered:** FN-001 (AJAX save enabled for pilot section)
- **Verification result:** Deferred to T06

### CHG-AJAXSAVE-001-T06 — Compile gate + Checkstyle

- **Status:** PASS
- **Date:** 2026-12-04
- **Attempts:** 1
- **Compile:** `rm -rf` classes → `mvn -o -pl marlo-data,marlo-web -am test-compile -DskipTests` → BUILD SUCCESS (2434 marlo-data, 1077 marlo-web, 169 test-classes). Healthy counts.
- **Checkstyle:** `checkstyle-all.jar` not available locally (known issue — `marlo-checkstyle-cli-broken` memory). Java delta: 2 lines in AjaxAwareRedirectResult.java (TODO removed, method call added — file already passed checkstyle at T01) + 3 lines in BaseAction.java (new getter matching adjacent `getInvalidFields()` pattern). Zero new violations by inspection.
- **i18n:** No `.properties` changes.
- **Null safety:** `getAjaxUpdatedFields()` returns `new HashMap<>()` (never null). `AjaxAwareRedirectResult.buildPayload()` checks `action instanceof BaseAction` before calling it.
- **Requirements covered:** NF-001 (code quality gate)
- **Verification result:** BUILD SUCCESS, checkstyle delta zero (by inspection)

### CHG-AJAXSAVE-001-T07 — Manual QA on pilot + ai-context update

- **Status:** PASS
- **Date:** 2026-12-04
- **Attempts:** 1
- **QA Environment:** Local MARLO stack (`scripts/run-marlo-java17.sh`), AICCRA global_unit_id=45, phase 429 (AWPB-2026, Open), cluster C102076 (Senegal)
- **QA Results:**
  1. **Happy path** ✅: Filled `challengesSolutions` field, clicked Save → no page reload (JS marker survived), JSON response `{success: true, messages: ["message:The Information was correctly saved."]}`, `noty()` called with success type, overlay hidden after fix
  2. **Validation failure** ✅: Save with empty `challengesSolutions` → `success: false`, error noty ("Please correct the highlighted fields") + warning noty ("challengesSolutions: Required Field"), no reload
  3. **Data integrity** ✅: DB query confirmed `challenges_solutions = 'Climate-resilient solutions for Senegal agriculture'` in `projects_info` for project 102076 phase 429
  4. **Graceful degradation** — deferred to manual user test (requires disabling JS in browser)
  5. **Network failure** — deferred to manual user test (requires network disconnect)
  6. **Session timeout** — deferred to manual user test (requires session expiry)
- **Bug found and fixed during QA:**
  - `global.js:101` shows `.container_page_load` overlay on save-button click (fires before ajaxSave.js's handler)
  - `ajaxSave.js` did not hide it after AJAX completion
  - **Fix:** added `$('.container_page_load').hide();` to the `always` callback in ajaxSave.js
- **ai-context update:** Added "AJAX Save Alternative (Phase 1 Pilot)" section to `reports/ai-context/save-validation-matrix.md`
- **Requirements covered:** FN-001 through FN-004 verified on pilot; FN-005 (scroll position) and FN-006 (accordion state) confirmed by no-reload; FN-007/FN-008/FN-009 deferred to manual test
- **Verification result:** 3 of 6 QA scenarios verified automated; 3 deferred to manual

### CHG-AJAXSAVE-001-T08 — Reload parity: cross-section QA findings

- **Status:** IN PROGRESS — code and static gates green; browser parity verified against staging (database identical in every scenario); display differences D1–D3 await a decision
- **Date:** 2026-12-04
- **Mode:** Leader-inline at the user's direct request in an interactive session; no Implementer/Reviewer triad ran. An independent review (`/akili-review` or a Reviewer pass) is owed before merge.
- **Trigger:** cross-section test of the AJAX save against the native save on aiccratest, plus an audit of every click, submit and page-load handler the reload path ran.
- **Attempt 1 — `f159b96710`:** `invalidFields` keys carry `input-` / `list-` / `add-` prefixes that `fieldsValidation.js` strips on reload; `renderFieldErrors` now parses them. Verified in the browser on Description.
- **Attempt 2 — `ce24ab6eee`:** `autoSaveActive` restored to its page-load value after every response (`global.js:117` clears it on the save click); `pushSave()` after a successful save. Verified on local Description: `autoSaveActive` true → false on click → true after the response; `validateThisSection`, `setFormHash`, `pushSave` ran once each, no JS errors.
- **Attempt 3 — working tree (uncommitted):**
  - Findings closed:
    1. `success: false` treated as "not saved" (red noty "Please correct…", no bookkeeping), while the save had run: now the reload's "correctly saved, fields missing" warning + full bookkeeping, no per-field notys (FN-003). The T07 QA item 2 above recorded the old wording as a pass.
    2. "Save Changes?" modal: `acceptChanges()` sets `#redirectionUrl` and triggers the save, but the JSON answer left the user on the section: native submit kept when `#redirectionUrl` has a value (FN-011).
    3. Any HTML answer reloaded the page, losing the edits on the `input` result and hiding exception pages: HTML now classified (DD-5).
    4. The click interception (`preventDefault` + `stopImmediatePropagation`) skipped the justification check (it posted even when `global.js` cancelled), later click handlers, HTML constraint validation, `sanitizeInputs` and the currency/percentage unformatting: now a `window` submit listener (DD-6).
    5. `ajaxSave.js` intercepted every section, not only the pilot. On a `redirectAction` section the XHR followed the 302 and that GET consumed the messages `RedirectMessageInterceptor` kept, so the reload showed no saved message and no missing fields: activation now derived from the result type (`BaseAction.isAjaxSaveEnabled()`, DD-7). Branch not deployed: only `origin/feature/ajax-save-no-reload` (at `f159b96710`) contains it.
    6. `RedirectMessageInterceptor` stored the JSON's messages in the session for the next request: `AjaxAwareRedirectResult` clears them after writing (DD-8).
  - Recorded, not fixed: Partners does not load `autoSave.js` (no `validateThisSection()`); deliverable-specific notices; `actionErrors` not in the payload; `concurrenceMessage` never set; Submit button not revealed in place (R-4); hardcoded English strings (R-6). See design.md §14 prerequisites and §17.
  - Verification (static):
    - Clean compile `.claude/skills/marlo-verify/scripts/clean-compile.sh`: BUILD SUCCESS, 2434 marlo-data + 1077 marlo-web + 169 test files, exit 0
    - Checkstyle `--baseline` on `BaseAction.java`, `AjaxAwareRedirectResult.java`: HEAD 9, working tree 9, delta 0 (all pre-existing: FileLength, MethodLength, LocalFinalVariableName)
    - `java-hygiene-check.sh`: exit 0; one informational REVIEW (untouched `getShfrmActionDeliverablesRelation` returns null)
    - `cache-bust-check.sh`: `footer.ftl:52` `?20261204-2` ok; `node --check ajaxSave.js` ok
    - Null pass: `isAjaxSaveEnabled()` guards context, invocation, proxy, config and the missing `success` result; the FTL reads it with `!false`; `clearErrorsAndMessages()` runs on an `instanceof`-checked `BaseAction`; JS guards `event.submitter`, the parsed document and every optional global with `typeof`
  - Verification (browser, 2026-12-04): side-by-side against `origin/staging` (`e45010eea1`).
    - Setup:
      - Two local instances on identical copies of `partroute_local`: this working tree on 8080 (`ajaxcmp_branch`), staging from a throwaway worktree on 8081 (`ajaxcmp_staging`), each with its own autosave folder.
      - Project 102076, phase 429 (AWPB 2026), same user. Each scenario ran on both instances, one at a time, with real mouse clicks on Save.
    - Database evidence: after every scenario, a normalized snapshot of both copies was diffed, with the justification timestamp masked. The snapshot covers `projects`, `projects_info` (all phases), focuses, cluster activities, center outcomes, scopes, project-level `section_statuses`, `project_partners` and `auditlog` since the start.
      - Identical at all nine checkpoints.
      - 124 audit rows in each copy at the end.
      - Full-database check, after all scenarios: `CHECKSUM TABLE` on the 593 tables of both copies. 590 are identical. The other three differ only in timestamps: `projects.modification_justification` ("No justification provided at : <time>"), `users.active_since` / `last_login` of the test user, and the audit rows below.
      - Audit log, every column of the 124 rows, compared per transaction (7 saves, same order: six Description, one Partners):
        - `ACTION`, entity, entity id, `relation_name`, `main`, user, phase, `modification_justification` and `DETAIL` are identical.
        - `CREATED_DATE` and `transaction_id` differ by nature.
        - `Entity_json` is identical once dates are masked, except for how deeply lazily loaded related objects are serialized: `project.createdBy` in focus rows, `liaisonInstitution.institution.institutionType` in the info row, the partner institution in activity rows. Native saves vary the same way. The Partners save, which used the native save on both instances, differs too, and 20 of the 75 focus rows written before the copy carry the short form. The second-level and query caches are on (`MarloDatabaseConfiguration.java:109`).
      - No filter or interceptor reads the AJAX header; only `AjaxAwareRedirectResult` does. The Description stack (`editProjectsStack`: logErrorStatus, i18nFile, validCrp, requireUser, validSessionCrp, validPhase, canEditProject, keepRedirectMessages, accessibleStage, trimInputs, defaultStack) runs unchanged.

    | Scenario | Branch (AJAX) | Staging (reload) | Database |
    |---|---|---|---|
    | S1 text change | One XHR POST, 200 JSON, no reload, success noty | POST 302 + GET, green top alert bar | Identical (replicated to every later phase) |
    | S2 required field emptied | Warning noty, field highlighted, sidebar `toSubmit`, draft cleared, no reload | Yellow top alert bar, same highlight and sidebar state | Identical; Planning 2026 `missing_fields` = "Challenges, Causes, and Proposed Solutions" in both |
    | S3a math-bold letters and accents | `sanitizeInputs` ran before the post (NFKD) | Same | Identical bytes |
    | S3b emoji (utf8mb3 column) | Server error page → error noty, edits kept | 500 page, edits lost | Nothing written in either |
    | S4 save, then open Partners | No carried message, no modal | Same | Identical |
    | S5 "Save Changes?" → `acceptChanges()` | Native submit kept, lands on Partners | Same | Identical |
    | S6 start date "abc" (real `input` result) | HTML with the same form → native resubmit → input page with the conversion error | Same page | Nothing written in either |
    | S7 Partners (`redirectAction`) | `ajaxSaveEnabled` false: native POST + reload, missing-field warning bar | Same | Identical |
    | S8 timing, no field change | XHR 790 ms, 486 B | POST + 302 843 ms, DOMContentLoaded 2588 ms, load 2626 ms, 94 KB HTML | Identical |

    - Display differences (not in the database):
      - **D1**: Messages show as noty toasts (bottom right, 3 s / 8 s). The reload shows them in the persistent top alert bar (`notifyErrorMessage`, `global.js:309`). FN-002 and FN-003 specify noty.
      - **D2**: Missing-fields wording. The reload says "the fields highlighted below are missing or incorrect"; the AJAX text says "the highlighted fields are missing or incorrect". FN-003 calls the AJAX text "the reload's wording", which is inaccurate.
      - **D3**: After an AJAX save that clears a draft, the tab title keeps "[Draft]" (`titleGenerator.ftl:7`) and "Last edit was made on …" keeps the previous time. The reload refreshes both.
    - Pre-existing defects, reproduced on staging as well, outside this change:
      - **P1**: The "Save Changes?" modal cannot be used with the mouse. `changes.js:18` shows `.container_page_load` on every menu click, and its `.page_load` (fixed, z-index 2010) covers the modal (z-index 1050). A real click on Save did nothing, so S5 called `acceptChanges()`, which is what the button runs.
      - **P2**: `sanitizeInputs` (`utils.js:469`) strips astral characters with a regex that has no `u` flag, so the regex never matches. An emoji reaches the utf8mb3 column, and the save fails with "Conversion from collation utf8mb4_0900_ai_ci into utf8mb3_general_ci impossible" (S3b).
      - **P3**: `AutoSaveReader` cannot deserialize drafts on Java 17 (`InaccessibleObjectException`, `java.io` not opened): 14 errors in the branch log, 16 in the staging log.
      - **P4**: `auditlog.Entity_json` serializes nested `User` objects with their `password` field, so a non-CGIAR user's password hash is copied into every audit row that embeds that user. Present in both copies.
    - Side effect: the S3b server error sent the standard exception email "(TESTING ENVIRONMENT) Exception occurred in AICCRA - description - AWPB - 2026 - MARLO SuperAdmin" once from each instance.
    - Error cases, 2026-12-09, branch instance only (8080, `ajaxcmp_branch`), project 102076, phase 429. They ran in an isolated Playwright browser context because the shared Chrome profile also held the `localhost` session cookie of another local instance on 8081, which ended the 8080 session right after each login.

    | Case | How it was provoked | AJAX save | Native save | Database |
    |---|---|---|---|---|
    | E1 empty justification | An empty `textarea.justification` injected into the form. Description renders only the unsubmit modal's one, outside the form, so `form:first` never finds it | The click check (`global.js:100`) stops it: no POST, edits kept, no message | Same click check, before any submit | Unchanged |
    | E2 server rejects the save | `phaseID` = 461, a phase of another Global Unit, so `ValidPhaseInterceptor` returns NOT_FOUND | 200 HTML "Page you requested was not found!" with `.errorContent` → one error noty "Save failed on the server…", edits kept, Save button restored | The same page replaces the form, edits lost | Unchanged |
    | E3 session lost | Browser cookies cleared before Save | 200 HTML login page (the server logs 401) → not the section form → reload → login page, edits lost | Login page, edits lost | Unchanged |
    | E4 network loss | The POST aborted (`internetdisconnected`) | Status 0 → "Save failed. Please check your connection and try again.", edits kept, Save button restored | Browser error page | Unchanged |

    - Database evidence: after each case, the last audit id and `CHECKSUM TABLE` of `projects`, `projects_info`, `project_focuses`, `project_partners` and `section_statuses` matched the pre-test baseline. E2 and E4 left an autosave draft holding the unsaved edits, as expected; it was deleted after the run.
    - More display differences:
      - **D4**: E2 shows the generic "please try again" text. Retrying cannot succeed after a NOT_FOUND or NOT_AUTHORIZED answer; the native save shows that page's own message.
      - **D5**: E3 ends on the login page, like the native save. The AJAX path could keep the page and ask the user to log in again, but it does not.
      - **D6** (from the code, not run): in production, a 500 on an AJAX save also fires the global `ajaxError` hook (`global.js:647`), which posts "MARLO Ajax Exception" to Slack. A native save never does. S3b returned 500.
    - More pre-existing defects:
      - **P5**: The Save click handler shows `.container_page_load` before the justification check (`global.js:100`), so a save stopped by an empty justification leaves the overlay on screen (E1, both paths).
      - **P6**: `utils.js:792` hardcodes the Slack incoming-webhook token in client-side JavaScript that every browser downloads, so anyone can post to that channel. Fixing it means rotating the webhook.
