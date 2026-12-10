# Fix Status Justification Validation UX — Requirements

**Spec ID:** CHG-STATUSJUST-001
**Status:** Done — archived 2026-12-10
**Type:** Bug
**Deliverable:** software
**AI Agent:** no
**Approval Mode:** gated
**Owner:** Kenji Tanaka
**Reviewers:** QA (Camila)
**Last Updated:** 2026-12-09
**Jira:** A2-2805 (reported from A2-2791 QA retest)
**Revision:** 2026-12-09 — FN-001 changed from "block the save" to "save with warnings" on the server; the browser-side block of A2-2798 is kept on the redesigned page (Decision Log, 2026-12-09, DD-4)
**Related PRD sections:** N/A — bug in existing save pipeline
**Related UX/UI Design sections:** N/A
**Related TRD sections:** docs/trd/trd.md §5 (save pipeline pattern)
**Companion ai-context docs:** reports/ai-context/save-validation-matrix.md, reports/ai-context/interceptor-validator-playbook.md

## 1. Overview

The `addFieldError()` call added in commit `be5f85d6d4` (A2-2791 fix) blocks saves when status justification is missing, but breaks the MARLO frontend feedback chain: the page goes read-only with no validation banner and no field highlighting. This spec restores the feedback loop while preserving the data-protection intent of A2-2791.

**Revision 2026-12-09.** The first implementation blocked the save inside `save()` and returned SUCCESS. Because the SUCCESS redirect reloads the form from the database (or the draft, which the guard deleted), the user's edits were discarded, the status reverted to its stored value and the banner still read "The Information was correctly saved" (reproduced in the browser on 2026-12-09). MARLO has no other save-blocking guard: every other required field follows save-with-warnings, and the data-integrity rule is enforced at Submit, which is hidden while any section has missing fields (hidden for non-SuperAdmin users; SuperAdmin can override and the server does not re-check completeness, the same as for every other required field). The justification now follows that same pattern.

## 2. Problem Statement

When a user saves a project/cluster description with Extended or Cancelled status and an empty justification, Struts' WorkflowInterceptor returns INPUT (because `fieldErrors` is non-empty), which skips `save()` entirely. No `actionMessages` are populated, the page re-renders in read-only mode (no `edit=true` on the POST), and the user is left staring at a frozen form with no indication of what went wrong.

## 3. In-Scope Requirements

### Functional

- **CHG-STATUSJUST-001-FN-001** — When status is Extended or Cancelled and the status justification is empty or exceeds 100 words, the server MUST save the submitted data (save-with-warnings) and MUST record the status justification as a missing field of the description section, so the project cannot be submitted until it is filled (hidden for non-SuperAdmin users; SuperAdmin can override and the server does not re-check completeness, the same as for every other required field). *(Revised 2026-12-09; previously "MUST NOT persist any project data changes".)*
- **CHG-STATUSJUST-001-FN-002** — The system MUST display the standard MARLO validation warning banner listing the missing status justification field after such a save.
- **CHG-STATUSJUST-001-FN-003** — The system MUST highlight the status justification field with the `fieldError` CSS class after such a save.
- **CHG-STATUSJUST-001-FN-004** — The system MUST keep the form editable (Save button visible, fields active) after such a save, showing the values the user submitted, so the user can complete the justification.
- **CHG-STATUSJUST-001-FN-005** — The system MUST save normally when status justification is provided and valid (≤ 100 words).

> **Scope note (2026-12-09, DD-4).** FN-001 to FN-004 govern what the server does with a save that reaches it. On the redesigned General Information page (A2-2734), `projectDescription.js` stops a Save click with Extended or Cancelled and an empty justification before the form is sent, and shows an inline message next to the field (A2-2798, commit `e19614fdcd`, not part of this spec). That browser check is the accepted user-facing rule. The server path applies when the check is not present: the pre-redesign page, which production still runs until A2-2734 ships, a justification over 100 words (the browser check tests only for an empty value), or a submit that bypasses the page script.

### Scenario: Save with warning — missing justification

- GIVEN the user is on an editable project description page
- AND the status is set to Extended or Cancelled
- AND the status justification field is empty
- AND the save reaches the server (no client-side check on the page; on the redesigned page the browser stops it first, DD-4)
- WHEN the user clicks Save
- THEN the submitted data MUST be persisted, including the Extended or Cancelled status
- AND the description section MUST list the status justification among its missing fields
- AND the page MUST show the validation warning banner with the justification field name
- AND the justification field MUST be visible and highlighted with `fieldError`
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

AC for FN-001 through FN-004 (save with warning):
- Given a project in an editable phase with status = Extended and empty justification,
- When the user saves,
- Then `projects_info.status = 4` and `status_justification` is empty in the DB (verify with a DB query before/after),
- And `section_statuses.missing_fields` for the description section of that phase contains the status justification,
- And the page shows the warning banner naming the status justification field (it reads `input-project.projectInfo.statusJustification: {0} are required`, the existing post-save wording shared by every required field; out of scope per §4),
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
| User edits lost or justification not counted as missing | DB query (`projects_info`, `section_statuses`) before/after save in browser test | Manual (browser test at HITL pause) |
| No warning banner / no field highlighting | Visual check on the page after save | Manual (browser test at HITL pause) |
| Page goes read-only after the save | Debug panel check (`canEdit`/`Editable`) | Manual (browser test at HITL pause) |
| Compile error from code change | `marlo-verify` Gate 1 (clean recompile) | Yes |
| Checkstyle regression | `marlo-verify` Gate 2 (checkstyle delta) | Yes |
| Normal save regressed | Browser test: save with valid justification | Manual (browser test at HITL pause) |

No defect class lacks a gate. All manual checks happen at the browser test step in the task.

## 8. Constitutional Compliance Checklist

- [x] Phase replication: not applicable — no new data model, no new persistence path.
- [x] Save validation: fix restores the MARLO pattern (validate → invalidFields → save → SUCCESS with warnings); no save-blocking guard.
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

- 2026-12-04 — Use guard-in-save() pattern (Option A) over INPUT-handling (Option B) or interceptor override (Option C). Rationale: follows existing MARLO save-with-warnings pattern; smallest diff; no shared component changes. *(Superseded 2026-12-09.)*
- 2026-12-09 — Remove the save-blocking guard; the status justification follows save-with-warnings like every other required field. Rationale: (1) MARLO enforces required fields at Submit, not at Save — `menu-projects.ftl` shows Submit to non-SuperAdmin users only when every section is complete (SuperAdmin override; no server-side completeness check, as for every other required field), and the validator already records the justification in `section_statuses.missing_fields` (observed in the local DB for C102076, Reporting 2026); (2) the guard was the only save-blocking guard in the codebase, and its SUCCESS redirect discarded the user's edits, deleted the draft and showed "correctly saved" for a save that did not happen (finding F-5 of the `/akili-review` of PR #2733, reproduced in the browser 2026-12-09); (3) A2-2791 accepted "at minimum, counted toward the fields still missing" as an expected result. The reported "counter did not change" was the section counter, which does not move when the section already has other missing fields. Decided by Kenji Tanaka; QA (Camila) to be informed on A2-2791 because test cases TC01/TC02 expected a blocked save.
- 2026-12-09 — Keep the browser-side block added for A2-2798 (`e19614fdcd`, in `dev` only) and keep the server without a save guard (DD-4). Rationale: (1) the inline message before saving shows the user what is missing before anything is sent, which was judged correct for this field; (2) the server guard (`fae62abc31`, in `staging`) would be the only check in production until the A2-2734 redesign ships, and its path shows "correctly saved", reverts the status and does not highlight the field (A2-2805 TC06, finding F-5); (3) without the guard, any save that reaches the server is stored with the justification listed as a missing field, so Submit still enforces it. Decided by Kenji Tanaka.
