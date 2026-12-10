# Proposal: Fix Status Justification Validation UX

## Document Control

| Field | Value |
|---|---|
| Spec Path | `changes/fix-status-justification-ux` |
| Type | Bug |
| Deliverable | software |
| Approval Mode | gated |
| Jira | A2-2805 (reported from A2-2791 QA retest by Camila) |
| Stack (detected) | Java 17 / Struts 2 / Hibernate-JPA / FreeMarker / jQuery / Maven (`marlo-parent/pom.xml`) → `error-handling-patterns`, `api-design-principles` (REST only) |
| Author | Kenji Tanaka |
| Date | 2026-12-04 |

## Intent

Restore the validation feedback loop when saving a project description with a required-but-empty status justification (Extended/Cancelled status). The page must show the validation error banner, highlight the missing field, and remain editable — instead of going read-only with no error indication.

## Problem / Current Behavior

Commit `be5f85d6d4` (A2-2791 fix) added `addFieldError()` to `ProjectDescriptionValidator` at line 195 to block saves when the status justification is missing. This correctly prevents data from being saved, but breaks the MARLO frontend feedback chain:

1. **Struts WorkflowInterceptor returns INPUT** when `fieldErrors` is non-empty, skipping `save()` entirely — confirmed by reading `struts-default.xml` WorkflowInterceptor dispatch logic and `ProjectDescriptionAction.validate()` at line 1494.
2. **No validation banner appears** — `generalMessages.ftl` renders `actionMessages` as `<li id="message">`, but `save()` never ran to populate them. `showNotificationMessages()` in `global.js:228` finds no message elements. Confirmed by reading `generalMessages.ftl` and `global.js:228-337`.
3. **No field highlighting** — `fieldsValidation.js:1-37` reads `$("li#message")` to parse field names for the `fieldError` CSS class. With no messages, no fields are highlighted. Confirmed by reading `fieldsValidation.js:1-37`.
4. **Page goes read-only** — `EditProjectInterceptor` at line 329 sets `editableParameter = editParameter && canEdit && phase.getEditable()`. On a save POST, `editParameter` is `false` (no `edit=true` parameter), so `editableParameter = false`. The SUCCESS result normally redirects with `edit=true`, making this invisible — but the INPUT result re-renders in the same request where editableParameter is false. Confirmed by reading `EditProjectInterceptor.java:290-339` and `struts-projects.xml:404-428`.

**Net effect:** after clicking Save with Extended/Cancelled status and no justification, the page re-renders showing the submitted values (e.g. "Extended") with no error message, no field highlighting, and all fields disabled. The user has no indication that anything went wrong.

## Proposed Outcome

When a user saves a project description with Extended or Cancelled status and an empty/missing justification:

1. The data is **not saved** (preserving the A2-2791 fix intent).
2. The page shows the **warning banner** ("Information was correctly saved. Please keep in mind that the fields highlighted below are missing or incorrect." — the standard MARLO validation warning).
3. The **statusJustification field is highlighted** with the `fieldError` class.
4. The page **remains editable** so the user can fill in the justification and retry.

## Scope

- `ProjectDescriptionValidator.java` — remove the `addFieldError()` call (lines 195-196).
- `ProjectDescriptionAction.save()` — add a guard before line 1095 (first data modification) that checks `invalidFields` for the status justification key; when found, skip all save operations, populate actionMessages from invalidFields, and return SUCCESS.
- No FTL changes, no JavaScript changes, no interceptor changes.

## Non-Goals

- Fixing the same `addFieldError` UX issue in `ProjectPartnersValidator` (sibling — see Blast Radius).
- Refactoring the MARLO save-with-warnings pattern globally.
- Changing the INPUT result rendering pipeline.
- Adding Struts `<s:fielderror>` tags to FTL templates.

## Affected Users, Systems, And Specs

- **Users:** Any MARLO user changing a project/cluster status to Extended or Cancelled.
- **Systems:** `ProjectDescriptionValidator`, `ProjectDescriptionAction.save()`.
- **Specs:** No formal spec exists for the project description section. The original A2-2791 spec is `be5f85d6d4`.

## Visual Reference

- Source: None (backend-only validation flow; the existing UI banner and field highlighting are preserved).
- Location: N/A
- Notes: The fix restores existing UI behavior — no new visual elements are introduced.

## Bug Diagnosis

### Observed Symptom

After clicking Save on the project description with Extended or Cancelled status and an empty justification field, the page shows the submitted values in read-only mode with no error banner, no field highlighting, and no indication that the save was blocked. Reported by Camila during QA retest of A2-2791 as A2-2805.

### Reproduction Steps

1. Open a project description in an active (editable) phase.
2. Change the status to "Extended" or "Cancelled".
3. Leave the status justification field empty.
4. Click Save.
5. **Expected:** warning banner + highlighted justification field + form stays editable.
6. **Actual:** page re-renders in read-only mode showing "Extended" status, no banner, no highlighting.

(Could not reproduce in browser — all 21 local phases are closed. Diagnosis confirmed by code path analysis.)

### Root Cause (confirmed)

The `addFieldError()` call in `ProjectDescriptionValidator.java:195` triggers the Struts WorkflowInterceptor to return INPUT, which:
- Prevents `save()` from running (so no actionMessages are populated)
- Re-renders the FTL in the same request (where `editableParameter = false` because the POST has no `edit=true` param)

This is an architectural mismatch: MARLO's validation UI chain (`generalMessages.ftl` → `global.js` → `fieldsValidation.js`) is designed for the SUCCESS result path where `save()` runs and populates `actionMessages`. It has no handling for the Struts INPUT result.

### Blast Radius

| Check | Recorded as | Result |
|---|---|---|
| **Already fixed?** | `git log --all --oneline --grep="A2-2805"` across all branches + `git log --all --oneline` on `ProjectDescriptionValidator.java` | No fix exists. The only relevant commit is `be5f85d6d4` which introduced the problem. |
| **Live path?** | Traced: Save POST → `validate()` (line 1494) → `ProjectDescriptionValidator.validate()` → `addFieldError` (line 195) → WorkflowInterceptor → INPUT result → `projectDescription.ftl` with `editableParameter=false` | Confirmed live. The dispatch chain is: user clicks Save → Struts filters → `editProjectsStack` interceptor → `validate()` → WorkflowInterceptor checks `fieldErrors` → returns INPUT. |
| **Siblings on the same state** | `grep -rn "addFieldError" marlo-web/src/main/java/org/cgiar/ccafs/marlo/validation/` → 14 calls total | Two siblings in `ProjectPartnersValidator.java` (lines 184, 316) use `addFieldError` for institution selection and contact type. `GlobalUnitCreateValidator` has 9 calls but serves a different UI (superadmin panel, not the project save-with-warnings flow). The Partners siblings likely have the same UX issue but are out of scope. |
| **Downstream consumers** | `ProjectDescriptionAction.save()` lines 1362-1384 (actionMessages population), `generalMessages.ftl`, `global.js:228-337` (`showNotificationMessages()`), `fieldsValidation.js:1-37` (`missingFields()`) | All downstream consumers expect actionMessages populated by `save()`. None handle the INPUT result independently. |

### Fix Strategy

**Block the save inside `save()` instead of using `addFieldError()`** — this follows the existing MARLO save-with-warnings pattern:

1. **Remove `addFieldError()`** from `ProjectDescriptionValidator.java` (lines 195-196). Keep the `addMessage()` and `invalidFields.put()` calls that are already there.
2. **Add a guard in `ProjectDescriptionAction.save()`** before line 1095 (first data modification). When `invalidFields` contains `"input-project.projectInfo.statusJustification"`, skip all save operations, populate actionMessages from invalidFields, and return SUCCESS.

This ensures:
- `validate()` runs, populates `missingFields`/`invalidFields` (for the UI chain)
- No `fieldErrors` → Struts proceeds to `save()` (no INPUT result)
- `save()` checks the guard → skips the actual save → returns SUCCESS
- SUCCESS triggers the redirect with `edit=true` → page re-renders in edit mode
- The redirect carries the actionMessages → banner and field highlighting work

Route: **`/akili-specify`** (Lite, Bug Mode) — the fix has logic (a guard in save()) and needs a regression test.

## Approach Options

### Option A: Guard inside `save()` (Recommended)

Remove `addFieldError()`, add an early-return guard in `save()` that checks invalidFields before data modification.

- **Pro:** follows the existing MARLO save pattern exactly; no FTL/JS/interceptor changes; minimal diff.
- **Pro:** banner, field highlighting, and edit mode all work without any frontend changes.
- **Con:** slightly non-obvious that a "save" method can return without saving — but this is already the MARLO pattern (the post-save invalidFields check at line 1366 already returns SUCCESS-with-warnings).

### Option B: Handle INPUT result in `validate()`

Keep `addFieldError()`, populate actionMessages in `validate()`, and add `edit=true` as a hidden field.

- **Pro:** uses Struts' intended validation mechanism.
- **Con:** works against MARLO's grain — the entire frontend chain expects SUCCESS, not INPUT.
- **Con:** requires FTL changes (hidden field), JS changes (handle INPUT messages), and interceptor awareness.
- **Con:** higher risk of regression in other sections that share the template.

### Option C: Override interceptor for INPUT

Keep `addFieldError()`, modify `EditProjectInterceptor` to set `editableParameter=true` on INPUT when save params are present.

- **Pro:** fixes the read-only issue at the source.
- **Con:** does not fix the missing banner/highlighting (still needs actionMessages population).
- **Con:** modifies a shared interceptor used by all project sections — high blast radius.

## Recommended Approach

**Option A** — the guard in `save()`. It is the smallest safe path: two files touched (validator and action), no frontend changes, no shared component changes. It follows the established MARLO pattern where `save()` controls what gets saved and what warning the user sees.

## Risks, Dependencies, And Open Questions

| Risk | Mitigation |
|---|---|
| Other invalidFields may also need to block saves in the future | The guard is specific to the status justification key; it can be generalized later if needed |
| The Partners section has the same `addFieldError` UX issue (lines 184, 316) | Out of scope for this fix; note as a follow-up ticket |
| The guard duplicates the actionMessages population code from line 1366 | Extract into a helper only if a third site appears; two is acceptable |

**Open question:** Should the message shown be "saved with warnings" (current wording) or a clearer "not saved" message? The current MARLO pattern always says "saved" even when warnings exist. For a blocked save, this is misleading. Recommend keeping the existing wording for now and addressing the copy in a separate change.

## Success Criteria

1. Saving with Extended/Cancelled status and empty justification does **not** persist any data changes.
2. The validation warning banner appears with the status justification field listed.
3. The status justification field is highlighted with the `fieldError` CSS class.
4. The form remains editable after the failed save attempt.
5. Saving with a valid justification continues to work normally.
6. All other project description validations (flagships, regions, etc.) continue to show warnings as before.

## Next Step

```
/akili-specify changes/fix-status-justification-ux
```

Bug Mode — convert the confirmed root cause into a fix plan with a mandatory regression test.
