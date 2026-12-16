# Archive Summary — Projects Locations section per Global Unit

**Outcome: delivered and validated (PASS, no FAIL).** A superadmin can now hide Projects > Locations for one Global
Unit through the Parameters screen. When hidden, the section leaves the menu and the completeness count, every
validator skips it, direct URLs return the "Permission denied!" page, and a cluster that is complete except for
Locations can be submitted. When not hidden, nothing changes.

## 1. Document Control

| Field | Value |
|---|---|
| Spec | Projects Locations section per Global Unit |
| Original spec path | `changes/project-locations-specificity` |
| Archive date | 2026-12-16 |
| Archive path | `docs/specs/archive/2026-12-16-changes--project-locations-specificity/` |
| Branch | `feature/project-locations-specificity` (from `staging` `a07604d367`) |
| Approval Mode | gated |
| Final status | PASS: implemented, tested and validated; waiting to be merged into `staging` |

## 2. Requirements Delivered

| Requirement | Delivered behaviour | Evidence |
|---|---|---|
| FN-001 Specificity | Parameter `project_locations_section_hidden` (false by default, no `custom_parameters` rows seeded); resolver `BaseAction.isProjectLocationsSectionHidden()`, read for each unit with no cache, false if the read fails | T01 |
| FN-002 Menu and completeness | Locations item, its check and its place in `sectionsForChecking` are hidden | T04, render tests |
| FN-003 Validators | Check for missing fields and Open for Project Leaders skip Locations, matching the section name in any case (R1) | T02, R1 |
| FN-004 Direct access | `ProjectLocationAction` returns `NOT_AUTHORIZED` and does not validate | T03 |
| AC-2 Submit | A complete cluster can be submitted with Locations hidden | R2 follow-up render tests; `ProjectSubmissionAction` has no completeness check |
| NF-001 Safe default | Flag off means current behaviour; the migration is safe on any database | T01 static check, manual AC-7 checksums |

## 3. Files Changed Summary

| Area | Files |
|---|---|
| Migration | `V2_6_0_20261216_0834__CreateProjectLocationsSectionHiddenSpecificity.sql` |
| Constants | both `APConstants.java` (`PROJECT_LOCATIONS_SECTION_HIDDEN`) |
| Actions | `BaseAction`, `ValidateProjectSectionAction`, `ProjectLeaderEditAction`, `ProjectLocationAction` |
| View | `menu-projects.ftl` (one `show` key) |
| Tests | 7 test classes, 35 spec tests |
| Docs | `docs/specs/domain/projects/agent-context.md`, `docs/specs/domain/projects/requirements.md` (FN-002 qualifier) |

Size: about 92 production lines and 1,174 test lines across 14 code files. The owner accepted the overrun on the test-line budget twice.

## 4. Test Evidence Summary

- Full `marlo-web` suite at `a6fb513bed`: 1,774 run, 0 failures, 0 errors, 6 skipped.
- Spec and consumer tests after R1 and R2: 35, all green. Every guard has a falsifier whose red is quoted in `execution.md`.
- Manual acceptance on the local instance: AC-6, AC-7, AC-8, AC-9 and the unit switch passed; no emails were sent.

## 5. Validation Summary

Verdict PASS, 0 FAIL, 11 WARN: R1 fixed, R2 proved, R3–R10 synced, R11 out of scope. Build clean; Checkstyle
adds no violations against `staging`.

## 6. Accepted Warnings Or Follow-Ups

| Item | Status |
|---|---|
| AC-2 live click-through as a non-superadmin on an unsubmitted, otherwise-complete cluster | Optional, owner |
| R11: the Parameters screen binds fields by list position, so after a save the positions shift onto other rows | Pre-existing; separate Jira ticket proposed (not created) |
| DoD "Status set to Done after the merge" | Pending the merge into `staging` |
| Full suite not re-run after R1 and R2 (test-only and guard-only changes) | Accepted; spec tests re-run green |

## 7. Historical Notes

- The design reads the flag for each unit with no cache (DD-1), so a change takes effect on the next request without a restart (P-4, verified manually).
- During the manual check, a positional-index save flipped `local_pdf_report_engine_active` by mistake. It was restored the same session, and the checksums were unchanged (see `execution.md`, R11).
- The global `403` result renders the "Permission denied!" page with HTTP 200, not an HTTP 403.

## 8. Diagrams

None. The spec has no `diagrams/` folder, and its design made no baseline diagram slot stale.
