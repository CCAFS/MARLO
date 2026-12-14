# Fix Status Justification Validation UX — Design

**Spec ID:** CHG-STATUSJUST-001
**Status:** Done — archived 2026-12-10
**Owner:** Kenji Tanaka
**Last Updated:** 2026-12-09 (revision: save-blocking guard removed, DD-3)
**Implements requirements:** CHG-STATUSJUST-001-FN-001 through FN-005
**Touches modules:** marlo-web

## 1. Architecture Summary

The fix removes the Struts-level save block (`addFieldError`) so the status justification follows MARLO's save-with-warnings pattern, like every other required field: the data is saved, the justification is recorded as a missing field, and the requirement is enforced at Submit (hidden for non-SuperAdmin users; SuperAdmin can override and the server does not re-check completeness, as for every other required field). No new components, no frontend changes, no interceptor changes. On the redesigned page, a client-side check from A2-2798 stops an empty justification before the save is sent (DD-4); the flow below is the server path.

```
validate() → Validator populates addMessage + invalidFields + saveMissingFields (NO addFieldError)
         → Struts proceeds to save() (fieldErrors is empty)
save()   → persists the submitted data (no guard)
         → post-save block turns invalidFields into actionMessages
         → SUCCESS redirects with edit=true → saved values shown, banner + highlighting work
Submit   → hidden for non-SuperAdmin users while the section has missing fields
```

*History:* T01 (2026-12-04) first moved the block into a guard in `save()`; T03 (2026-12-09) removed that guard (DD-3).

## 2. Module Footprint

### marlo-web
- Modified: `validation/projects/ProjectDescriptionValidator.java` — remove lines 195-196 (`addFieldError` call)
- `action/projects/ProjectDescriptionAction.java` — net unchanged: T01 added an invalidFields guard before the flagship save and T03 removed it (DD-3)

### marlo-data
- Not applicable.

## 3. Data Model Changes

Not applicable — no schema changes.

## 4. API / Action Surface

No new actions or endpoints. After T03, `ProjectDescriptionAction.save()` is the same as before A2-2791; only the validator changed (no `addFieldError`).

## 5. Frontend Composition

Not applicable — the existing `generalMessages.ftl` → `global.js` → `fieldsValidation.js` chain works correctly once `save()` populates `actionMessages`. No FTL, JS, or CSS changes.

## 6. Persistence & Phase Replication Plan

Not applicable — no new entities or persistence paths.

## 7. Validation & Save Pipeline

This is the core of the fix.

### Current flow (broken)

1. `validate()` calls `ProjectDescriptionValidator.validate()`
2. Validator calls `addMessage()` + `addFieldError()` + `invalidFields.put()`
3. WorkflowInterceptor sees `fieldErrors` non-empty → returns INPUT
4. `save()` never runs → no `actionMessages` → no banner/highlighting
5. INPUT re-renders with `editableParameter=false` → page read-only

### Fixed flow

1. `validate()` calls `ProjectDescriptionValidator.validate()`
2. Validator calls `addMessage()` + `invalidFields.put()` only (no `addFieldError`)
3. WorkflowInterceptor sees `fieldErrors` empty → proceeds to `save()`
4. `save()` checks `invalidFields` for `"input-project.projectInfo.statusJustification"` before line 1095
5. Guard matched → populates `actionMessages` from `invalidFields` → returns SUCCESS
6. SUCCESS redirects with `edit=true` → page editable, banner + highlighting work

> **Superseded 2026-12-09 (DD-3).** Step 6 holds only when `save()` has persisted the data: the redirect reloads the form from the database or the draft. With the guard, nothing was persisted and the guard deleted the draft, so the reload showed the stored values, the user's edits were lost and the banner read "correctly saved".

### Revised flow (2026-12-09)

1. `validate()` calls `ProjectDescriptionValidator.validate()`
2. Validator calls `addMessage()` + `invalidFields.put()` only (no `addFieldError`), and `saveMissingFields()` records the justification for the description section
3. WorkflowInterceptor sees `fieldErrors` empty → proceeds to `save()`
4. `save()` persists the submitted data with no guard (same as before A2-2791)
5. The post-save block (`invalidFields` → `actionMessages`) populates the warning banner
6. SUCCESS redirects with `edit=true` → the reloaded form shows the saved Extended/Cancelled status, the justification field visible and highlighted
7. Submit is hidden for non-SuperAdmin users while the description section has missing fields (`menu-projects.ftl`, `completed`); SuperAdmin can override and the server does not re-check, as for every other required field

### Guard placement (superseded by DD-3)

The guard goes between line 1093 (cluster type null-cleanup, last safe read-only operation) and line 1095 (flagship save — first data modification). It reuses the same `actionMessages` population pattern already at lines 1366-1375.

### Guard scope (superseded by DD-3)

The guard checks specifically for the status justification key in `invalidFields`. It does NOT block saves for other invalidFields (e.g., missing flagships, missing regions) — those follow the existing pattern of saving with warnings. Only status justification requires a hard block because it is a data-integrity constraint (A2-2791).

## 8. Permissions & Edit Gates

No changes. The existing `editProjectsStack` interceptor chain and `EditProjectInterceptor` logic remain unchanged.

## 9. Specificity / Feature-Flag Strategy

Not applicable — fix ships unconditionally for all Global Units.

## 10. Integration Points

Not applicable.

## 11. Observability

No new logging. The `actionMessages` filled by the post-save block are visible in the page's banner, same as any other MARLO validation warning.

## 12. Performance & Scalability

No impact.

## 13. Security Considerations

The A2-2791 intent is enforced at Submit, as for every other required field (DD-3). An Extended or Cancelled status without justification can be saved when the save reaches the server (on the redesigned page the browser stops it first, DD-4); Submit is hidden for non-SuperAdmin users while the section has missing fields (`completed`, `menu-projects.ftl`). SuperAdmin can submit regardless, and `ProjectSubmissionAction` does not check completeness server-side — the same as for every other required field.

*History:* the 2026-12-04 design blocked the save in `save()` so that no data was persisted; superseded by DD-3.

## 14. Backwards Compatibility & Rollout

- No migration required.
- No feature flag required.
- The fix is a behavioral correction, not a new feature.
- Rollback: revert the T03 commit to return to the blocking guard, or the validator change of `be5f85d6d4`/`fae62abc31` to return to the pre-A2-2791 behaviour.

## 15. Design Decisions

### DD-1 — Guard in save() instead of removing the validation entirely

- **Decision:** Keep the validation logic in `ProjectDescriptionValidator` (addMessage + invalidFields), and add a save-blocking guard in `save()`.
- **Rationale:** Removing the validation entirely would let invalid data through (undoing A2-2791). The guard pattern is already established in MARLO — lines 1366-1375 of `save()` already handle the case where invalidFields is non-empty post-save.
- **Status:** Superseded by DD-3 (2026-12-09). The validation stays in the validator; the guard is removed.

### DD-2 — Guard checks only the status justification key

- **Decision:** The guard blocks saves only when `invalidFields` contains `"input-project.projectInfo.statusJustification"`. Other invalidFields do not block.
- **Rationale:** Status justification is a data-integrity constraint (A2-2791). Other validations (flagships, regions) are advisory warnings that allow saving. Applying the guard globally would change the behavior of unrelated validations.
- **Status:** Superseded by DD-3 (2026-12-09).

### DD-3 — Save with warnings; enforce the justification through the Submit gate

- **Decision:** Remove the save-blocking guard from `ProjectDescriptionAction.save()`. Keep the validator as is (`addMessage` + `invalidFields.put`, no `addFieldError`), so the justification is a missing field like any other required field.
- **Rationale:** The guard was the only save-blocking guard in MARLO (`grep "getInvalidFields().containsKey" action/` → 1 hit). Its SUCCESS redirect cannot show unsaved values: the browser test of 2026-12-09 showed the status reverting to On-going, the user's other edits and the draft lost, and the banner reading "correctly saved". MARLO enforces required fields at Submit (hidden for non-SuperAdmin users; SuperAdmin can override and the server does not re-check completeness, as for every other required field), and the validator already records the justification in `section_statuses.missing_fields`. A2-2791 accepted "counted toward the fields still missing" as an expected result.
- **Consequence:** An Extended/Cancelled status with no justification is persisted, counted as missing and hides Submit for non-SuperAdmin users. QA test cases TC01/TC02 of A2-2791 ("save blocked") change expectation.
- **Status:** Accepted; narrowed by DD-4 to the server path.

### DD-4 — Browser blocks on the redesigned page; the server saves with warnings

- **Decision:** Keep the client-side check that `e19614fdcd` (A2-2798, A2-2734 redesign) added to `projectDescription.js`: a Save click with Extended or Cancelled and an empty justification is not sent, and an inline message is shown next to the field. Keep the server without a save guard (DD-3).
- **Rationale:** Showing the missing justification before anything is sent was judged correct for this field. The server guard is not needed behind it and is harmful without it: until A2-2734 ships, production runs the pre-redesign page with no client check, where the guard showed "correctly saved", reverted the status and did not highlight the field (A2-2805 TC06, finding F-5).
- **Consequence:** On the redesigned page the user cannot save the section with an empty justification. On the pre-redesign page, with a justification over 100 words (the client check tests only for an empty value), or with a submit that bypasses the script, the server saves and lists the justification as a missing field. The FTL part of `e19614fdcd` shows the inline message when `fieldErrors` holds the justification key; no code raises that error since `fae62abc31`, so that branch is inert (harmless, can be removed with A2-2734).
- **Status:** Accepted (2026-12-09).

## 16. Premise Ledger

Verified: 5, UNVERIFIED: 0.

Blast-radius triggers: `live-path` (the fix changes code on the save POST path), `shared-state` (invalidFields is read by the post-save block at line 1366), `consumer` (addFieldError result consumed by WorkflowInterceptor).

| # | Claim | Class | Citation (as run) | Verified at | If false | Settled by |
|---|---|---|---|---|---|---|
| P-1 *(moot under DD-3)* | The only `addFieldError` call in `ProjectDescriptionValidator` is at line 195 | existence | `grep -n "addFieldError" ProjectDescriptionValidator.java` → 1 hit at line 195 | `be5f85d6d4` | DD-2 scope changes — guard may need multiple keys. Impact: Low | — |
| P-2 *(moot under DD-3)* | `save()` line 1095 (flagship save) is the first data modification after the setup block | live-path | Read `ProjectDescriptionAction.java:1058-1095` — lines 1058-1093 are reads and null-cleanups only; line 1096 calls `projectFocusManager.deleteProjectFocus()` | `staging HEAD` | Guard placement is wrong — data saved before guard. Impact: High | — |
| P-3 | The post-save invalidFields block at lines 1366-1375 populates actionMessages from invalidFields keys | shared-state | Read `ProjectDescriptionAction.java:1366-1375` — iterates `invalidFields.keySet()` and calls `addActionMessage(key + ": " + value)` | `staging HEAD` | The pattern to reuse does not exist. Impact: High | — |
| P-4 | `getStatusJustificationRequired()` returns true only for Extended (4) and Cancelled (5) | existence | Read `ProjectInfo.java:320-329` — checks `status == Extended \|\| status == Cancelled` | `staging HEAD` | The guard fires for wrong statuses. Impact: High | — |
| P-5 | No other validator or action code populates fieldErrors for the description save path | consumer | `grep -rn "addFieldError" marlo-web/src/main/java/org/cgiar/ccafs/marlo/action/projects/ProjectDescriptionAction.java` → 0 hits | `staging HEAD` | Removing addFieldError in the validator is not sufficient. Impact: High | — |

## 17. Budget

- **Expected tasks:** 2 (fix + regression browser test); revised 2026-12-09 to 4 (T03 guard removal + T04 browser test)
- **Expected LOC:** ~20 (2 lines removed, ~15 lines added for guard); after T03, net −2 LOC in Java (validator only)
- **Expected review rounds:** 1 per revision

## 18. Open Risks

- **Risk:** The local browser test of this spec ran without `e19614fdcd`, which is only in `dev`. On the Testing environment both changes run together, and the 2026-12-07 retest of A2-2805 exercised the client check, not the server.
  **Mitigation:** After the merge into `dev`, retest on the Testing environment: the redesigned page blocks an empty justification in the browser; a justification over 100 words saves and is listed as missing; a Reporting phase behaves like Planning.

- **Risk:** The Partners section has the same `addFieldError` UX issue (`ProjectPartnersValidator.java` lines 184, 316).
  **Mitigation:** Out of scope; note as follow-up ticket. The pattern used here can be replicated.
