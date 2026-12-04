# Fix Status Justification Validation UX — Requirements

**Spec ID:** CHG-STATUSJUST-001
**Status:** Draft
**Type:** Bug
**Deliverable:** software
**AI Agent:** no
**Approval Mode:** gated
**Owner:** Kenji Tanaka
**Reviewers:** QA (Camila)
**Last Updated:** 2026-12-04
**Jira:** A2-2805 (reported from A2-2791 QA retest)
**Related PRD sections:** N/A — bug in existing save pipeline
**Related UX/UI Design sections:** N/A
**Related TRD sections:** docs/trd/trd.md §5 (save pipeline pattern)
**Companion ai-context docs:** reports/ai-context/save-validation-matrix.md, reports/ai-context/interceptor-validator-playbook.md

## 1. Overview

The `addFieldError()` call added in commit `be5f85d6d4` (A2-2791 fix) blocks saves correctly when status justification is missing, but breaks the MARLO frontend feedback chain: the page goes read-only with no validation banner and no field highlighting. This spec restores the feedback loop while preserving the data-protection intent of A2-2791.

## 2. Problem Statement

When a user saves a project/cluster description with Extended or Cancelled status and an empty justification, Struts' WorkflowInterceptor returns INPUT (because `fieldErrors` is non-empty), which skips `save()` entirely. No `actionMessages` are populated, the page re-renders in read-only mode (no `edit=true` on the POST), and the user is left staring at a frozen form with no indication of what went wrong.

## 3. In-Scope Requirements

### Functional

- **CHG-STATUSJUST-001-FN-001** — The system MUST NOT persist any project data changes when status is Extended or Cancelled and status justification is empty or exceeds 100 words.
- **CHG-STATUSJUST-001-FN-002** — The system MUST display the standard MARLO validation warning banner listing the missing status justification field when the save is blocked.
- **CHG-STATUSJUST-001-FN-003** — The system MUST highlight the status justification field with the `fieldError` CSS class when the save is blocked.
- **CHG-STATUSJUST-001-FN-004** — The system MUST keep the form editable (Save button visible, fields active) after a blocked save so the user can correct and retry.
- **CHG-STATUSJUST-001-FN-005** — The system MUST save normally when status justification is provided and valid (≤ 100 words).

### Scenario: Save blocked — missing justification

- GIVEN the user is on an editable project description page
- AND the status is set to Extended or Cancelled
- AND the status justification field is empty
- WHEN the user clicks Save
- THEN the data MUST NOT be persisted (DB unchanged)
- AND the page MUST show the validation warning banner with the justification field name
- AND the justification field MUST be highlighted with `fieldError`
- AND the form MUST remain editable with the Save button visible
- BUT it MUST NOT trigger the Struts INPUT result (no `addFieldError()` in the validation path)

### Scenario: Save succeeds — justification provided

- GIVEN the user is on an editable project description page
- AND the status is set to Extended or Cancelled
- AND the status justification field has a valid string ≤ 100 words
- WHEN the user clicks Save
- THEN the data MUST be persisted including the status and justification
- AND the page MUST show the standard "saved" success message

### Scenario: Save unaffected — non-Extended/non-Cancelled status

- GIVEN the status is Ongoing, Complete, or Pipeline
- WHEN the user clicks Save
- THEN the status justification validation MUST NOT trigger at all
- AND the save MUST behave identically to before A2-2791

## 4. Out-of-Scope

- Fixing `addFieldError` UX in `ProjectPartnersValidator` (sibling — same class of bug, separate ticket).
- Refactoring the global MARLO save-with-warnings pattern.
- Changing the INPUT result rendering pipeline.
- Changing the validation warning message copy ("saved" vs "not saved").

## 5. Personas Affected

- **Cluster Coordinator / Project Lead** — directly affected; they trigger the bug when changing status.
- **QA Reviewer** — reported the bug (Camila, A2-2805).

## 6. Acceptance Criteria

AC for FN-001 through FN-004 (blocked save):
- Given a project in an editable phase with status = Extended and empty justification,
- When the user saves,
- Then no row in `project_info` is updated (verify with a DB query before/after),
- And the page shows the warning banner with `project.statusJustification` in a `<li id="message">`,
- And the justification textarea has the `fieldError` CSS class,
- And the debug panel shows `canEdit: true`, `Editable: true`.

AC for FN-005 (normal save):
- Given status = Extended and justification = "Project extended due to delays",
- When the user saves,
- Then `project_info.status = 4` and `status_justification` is updated in the DB,
- And the success message appears.

## 7. Defect Classes and Gates

| Defect class | Gate | Automated? |
|---|---|---|
| Data still saved when it should be blocked | DB query before/after save in browser test | Manual (browser test at HITL pause) |
| No warning banner / no field highlighting | Visual check on the page after save | Manual (browser test at HITL pause) |
| Page goes read-only after blocked save | Debug panel check (`canEdit`/`Editable`) | Manual (browser test at HITL pause) |
| Compile error from code change | `marlo-verify` Gate 1 (clean recompile) | Yes |
| Checkstyle regression | `marlo-verify` Gate 2 (checkstyle delta) | Yes |
| Normal save regressed | Browser test: save with valid justification | Manual (browser test at HITL pause) |

No defect class lacks a gate. All manual checks happen at the browser test step in the task.

## 8. Constitutional Compliance Checklist

- [x] Phase replication: not applicable — no new data model, no new persistence path.
- [x] Save validation: fix restores the MARLO pattern (validate → invalidFields → save guard → SUCCESS with warnings).
- [x] Permissions: no new actions, no interceptor changes.
- [x] Specificity: not applicable — fix is unconditional.
- [x] Migrations: not applicable — no schema changes.
- [x] i18n: no new strings — reuses existing `project.statusJustification` key.
- [x] License header: no new files.
- [x] Code style: Checkstyle verified via `marlo-verify` Gate 2.
- [x] REST: not applicable.
- [x] Audit: not applicable — no new auditable writes.
- [x] Dependency floors: not applicable.
- [x] Branching: feature branch from staging.

## 9. Open Questions

None — root cause confirmed, fix strategy approved in proposal.

## 10. Decision Log

- 2026-12-04 — Use guard-in-save() pattern (Option A) over INPUT-handling (Option B) or interceptor override (Option C). Rationale: follows existing MARLO save-with-warnings pattern; smallest diff; no shared component changes.
