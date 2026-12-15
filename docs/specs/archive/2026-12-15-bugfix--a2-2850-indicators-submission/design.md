# Indicators and Submission Defects (A2-2850..A2-2852) — Design

**Spec ID:** BUG-A2850-INDSUB-001
**Status:** Approved (2026-12-15)
**Last Updated:** 2026-12-15
**Implements requirements:** docs/specs/bugfix/a2-2850-indicators-submission/requirements.md

## 1. Architecture Summary

Three minimal fixes, already committed. No new class, endpoint, table or dependency.

## 2. Module Footprint

| File | Change | Requirement |
|---|---|---|
| `marlo-web/.../action/projects/ProjectOutcomeAction.java` | `saveMilestones`: in the planning branch, when `Boolean.TRUE.equals(getActualPhase().getUpkeep())`, also copy `narrativeAchieved` to the managed milestone | FN-001 |
| `marlo-web/src/main/resources/global.properties` + `custom/{alliance,test,aicrra,pabra,aiccra3,reap}.properties` | Add `projectOutcomeMilestone.requeried.achievedValue` | FN-002 |
| `marlo-web/.../action/projects/ProjectSubmissionAction.java` | `execute()`: refuse (`NOT_AUTHORIZED`) when the actual phase has `upkeep = true`, before the permission check | FN-003 |
| `marlo-web/.../views/projects/projectSubmission.ftl` | Branch on `action.getSubmission()` instead of `completed`; incomplete-sections note; strings to `projectSubmission.*` keys; HTML title from `breadCrumb.menu.projectSubmission` | FN-004 |
| same 7 `.properties` files | 8 `projectSubmission.*` keys worded per programme | FN-004 |

## 3. Key Decisions

### DR-1 — Store the Progress narrative in the action, keep replication as is

`ProjectOutcomeManagerImpl` already replicates achieved data forward from an upkeep phase (`copyAchieved`). The defect
was only that the action did not write the value into the current phase's own row. A read-only narrative textarea
still posts its stored value as a hidden input (`forms.ftl` `textArea` macro), so writing the posted value for every
milestone cannot blank another period's narrative. Whether forward replication should overwrite filled AR data is a
business question (requirements §4).

### DR-2 — Inline upkeep check instead of `hasPersmissionSubmit`

`BaseAction.hasPersmissionSubmit` unboxes `getUpkeep()` without a null check. The action uses a null-safe
`Boolean.TRUE.equals(...)` and keeps the existing `hasPermission("submitProject")` check, which resolves to the same
permission string (`crp:{0}:project:{1}:manage:submitProject`). The rule is the one the menu applies.

### DR-3 — Branch the result page on the stored submission

`execute()` sets `submission` on both paths (new submission or existing one). `completed` is computed by
`menu-projects.ftl` for the menu and is not the submission state; it is now only used for the incomplete-sections note.

### DR-4 — Live checks for the action logic

MARLO has no mocking library and the two actions take dozens of injected managers, so FN-001 and FN-003 are verified
live on a throwaway database copy (`zz_a2850`, cloned from the test-environment copy `pr2733_live`), in a separate
worktree on port 8080, with its own autosave folder and with outgoing mail pointed at an unreachable host (NF-003).

## 4. Security Considerations

FN-003 removes a way to create a submission the UI does not offer. Nothing else changes in authorization.

## 5. Open Risks

- The CRP milestone catalogue year shift (requirements §4) remains; FN-001 does not change where replication lands.
