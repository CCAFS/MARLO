# Fix Status Justification Validation UX — Design

**Spec ID:** CHG-STATUSJUST-001
**Status:** Draft
**Owner:** Kenji Tanaka
**Last Updated:** 2026-12-04
**Implements requirements:** CHG-STATUSJUST-001-FN-001 through FN-005
**Touches modules:** marlo-web

## 1. Architecture Summary

The fix moves the save-blocking mechanism from the Struts validation layer (`addFieldError`) to the action's own `save()` method, using the existing MARLO invalidFields guard pattern. No new components, no frontend changes, no interceptor changes.

```
validate() → Validator populates addMessage + invalidFields (NO addFieldError)
         → Struts proceeds to save() (fieldErrors is empty)
save()   → checks invalidFields before first data modification
         → if status justification missing: skip save, populate actionMessages, return SUCCESS
         → SUCCESS redirects with edit=true → page editable, banner + highlighting work
```

## 2. Module Footprint

### marlo-web
- Modified: `validation/projects/ProjectDescriptionValidator.java` — remove lines 195-196 (`addFieldError` call)
- Modified: `action/projects/ProjectDescriptionAction.java` — add invalidFields guard before line 1095

### marlo-data
- Not applicable.

## 3. Data Model Changes

Not applicable — no schema changes.

## 4. API / Action Surface

No new actions or endpoints. The existing `ProjectDescriptionAction.save()` behavior changes only in the pre-save guard logic.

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

### Guard placement

The guard goes between line 1093 (cluster type null-cleanup, last safe read-only operation) and line 1095 (flagship save — first data modification). It reuses the same `actionMessages` population pattern already at lines 1366-1375.

### Guard scope

The guard checks specifically for the status justification key in `invalidFields`. It does NOT block saves for other invalidFields (e.g., missing flagships, missing regions) — those follow the existing pattern of saving with warnings. Only status justification requires a hard block because it is a data-integrity constraint (A2-2791).

## 8. Permissions & Edit Gates

No changes. The existing `editProjectsStack` interceptor chain and `EditProjectInterceptor` logic remain unchanged.

## 9. Specificity / Feature-Flag Strategy

Not applicable — fix ships unconditionally for all Global Units.

## 10. Integration Points

Not applicable.

## 11. Observability

No new logging. The existing validation flow logs are sufficient. The `actionMessages` populated by the guard are visible in the page's banner, same as any other MARLO validation warning.

## 12. Performance & Scalability

No impact — the guard is a single `Map.containsKey()` check.

## 13. Security Considerations

The fix preserves the A2-2791 data-protection intent: no data is saved when status justification is required but missing. The enforcement point moves from the Struts layer to the action layer, which is equally effective (the guard runs before any `Manager.save()` call).

## 14. Backwards Compatibility & Rollout

- No migration required.
- No feature flag required.
- The fix is a behavioral correction, not a new feature.
- Rollback: revert the two-file change. The old behavior (read-only page, no feedback) returns — suboptimal but not data-destructive.

## 15. Design Decisions

### DD-1 — Guard in save() instead of removing the validation entirely

- **Decision:** Keep the validation logic in `ProjectDescriptionValidator` (addMessage + invalidFields), and add a save-blocking guard in `save()`.
- **Rationale:** Removing the validation entirely would let invalid data through (undoing A2-2791). The guard pattern is already established in MARLO — lines 1366-1375 of `save()` already handle the case where invalidFields is non-empty post-save.
- **Status:** Accepted.

### DD-2 — Guard checks only the status justification key

- **Decision:** The guard blocks saves only when `invalidFields` contains `"input-project.projectInfo.statusJustification"`. Other invalidFields do not block.
- **Rationale:** Status justification is a data-integrity constraint (A2-2791). Other validations (flagships, regions) are advisory warnings that allow saving. Applying the guard globally would change the behavior of unrelated validations.
- **Status:** Accepted.

## 16. Premise Ledger

Verified: 5, UNVERIFIED: 0.

Blast-radius triggers: `live-path` (the fix changes code on the save POST path), `shared-state` (invalidFields is read by the post-save block at line 1366), `consumer` (addFieldError result consumed by WorkflowInterceptor).

| # | Claim | Class | Citation (as run) | Verified at | If false | Settled by |
|---|---|---|---|---|---|---|
| P-1 | The only `addFieldError` call in `ProjectDescriptionValidator` is at line 195 | existence | `grep -n "addFieldError" ProjectDescriptionValidator.java` → 1 hit at line 195 | `be5f85d6d4` | DD-2 scope changes — guard may need multiple keys. Impact: Low | — |
| P-2 | `save()` line 1095 (flagship save) is the first data modification after the setup block | live-path | Read `ProjectDescriptionAction.java:1058-1095` — lines 1058-1093 are reads and null-cleanups only; line 1096 calls `projectFocusManager.deleteProjectFocus()` | `staging HEAD` | Guard placement is wrong — data saved before guard. Impact: High | — |
| P-3 | The post-save invalidFields block at lines 1366-1375 populates actionMessages from invalidFields keys | shared-state | Read `ProjectDescriptionAction.java:1366-1375` — iterates `invalidFields.keySet()` and calls `addActionMessage(key + ": " + value)` | `staging HEAD` | The pattern to reuse does not exist. Impact: High | — |
| P-4 | `getStatusJustificationRequired()` returns true only for Extended (4) and Cancelled (5) | existence | Read `ProjectInfo.java:320-329` — checks `status == Extended \|\| status == Cancelled` | `staging HEAD` | The guard fires for wrong statuses. Impact: High | — |
| P-5 | No other validator or action code populates fieldErrors for the description save path | consumer | `grep -rn "addFieldError" marlo-web/src/main/java/org/cgiar/ccafs/marlo/action/projects/ProjectDescriptionAction.java` → 0 hits | `staging HEAD` | Removing addFieldError in the validator is not sufficient. Impact: High | — |

## 17. Budget

- **Expected tasks:** 2 (fix + regression browser test)
- **Expected LOC:** ~20 (2 lines removed, ~15 lines added for guard)
- **Expected review rounds:** 1

## 18. Open Risks

- **Risk:** The Partners section has the same `addFieldError` UX issue (`ProjectPartnersValidator.java` lines 184, 316).
  **Mitigation:** Out of scope; note as follow-up ticket. The pattern used here can be replicated.
