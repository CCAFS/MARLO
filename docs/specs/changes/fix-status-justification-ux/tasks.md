# Fix Status Justification Validation UX — Tasks

**Spec ID:** CHG-STATUSJUST-001
**Status:** Draft
**Owner:** Kenji Tanaka
**Last Updated:** 2026-12-04
**Implements design:** docs/specs/changes/fix-status-justification-ux/design.md
**Branching:** feature branch from staging, named `fix/status-justification-ux`
**Target merge:** staging

## 1. Execution Context

- Java 17, Maven, Tomcat 9 via `scripts/run-marlo-java17.sh`
- Local MySQL: `partroute_local` (AICCRA global_unit_id=45)
- Verification: `marlo-verify` skill (Gates 1, 2, 4)
- Browser test: local MARLO instance on `localhost:8080`

## 2. Pre-flight Checklist

- [ ] `requirements.md` and `design.md` approved
- [ ] Pull latest `staging`
- [ ] Create feature branch: `git switch -c fix/status-justification-ux --no-track origin/staging`

## 3. Task List

### CHG-STATUSJUST-001-T01 — Remove addFieldError and add save guard

- **Status:** done [x]
- **Size:** S (~20 LOC)
- **Depends on:** none
- **Requirements covered:** FN-001 (data not saved), FN-002 (banner), FN-003 (highlighting), FN-004 (editable), FN-005 (normal save)
- **Design references:** §7 (Validation & Save Pipeline — Fixed flow), §2 (Module Footprint), DD-1, DD-2
- **Scope:**
  1. In `ProjectDescriptionValidator.java`: remove lines 195-196 (the `addFieldError` call). Keep line 194 (`addMessage`) and lines 197-198 (`invalidFields.put`) untouched.
  2. In `ProjectDescriptionAction.save()`: add a guard between line 1093 and line 1095 that checks `this.getInvalidFields().containsKey("input-project.projectInfo.statusJustification")`. When true: populate `actionMessages` from `invalidFields` (same pattern as lines 1366-1375), delete the draft autosave file if it exists, and `return SUCCESS`.
  - Backend route: `error-handling-patterns` — save-pipeline guard; `none — project conventions` for stack support
- **Tests:** Browser regression test (T02)
- **Falsifier:** Revert the guard addition in `save()` → save with Extended + empty justification persists the data and shows no warning banner. Red run: observed — before this fix, the page goes read-only with no banner (the current bug state, reproduced locally 2026-12-04).
- **Red run:** observed — the current codebase IS the red state (save with Extended + empty justification → read-only page, no banner, no highlighting; reproduced and recorded as GIF `A2-2805-status-justification-bug-live.gif` on 2026-12-04)
- **Disqualifier:** If after applying the fix, the page shows the banner but the DB also shows updated `status`/`status_justification` values, the guard is not blocking — the evidence is worthless.
- **Consumers:** `ProjectDescriptionAction.save()` lines 1366-1375 (reads `invalidFields` post-save), `generalMessages.ftl` (renders `actionMessages`), `global.js:228` (`showNotificationMessages`), `fieldsValidation.js:1` (`missingFields`). No test files pin `addFieldError` in the validator: `grep -rn "addFieldError" marlo-web/src/test/` → 0 hits.
- **Review:** checklist — small diff in 2 files, known pattern, confirmed root cause
- **Done criteria:**
  1. `marlo-verify` Gate 1: clean recompile passes (marlo-data ~2403 + marlo-web ~1043 files)
  2. `marlo-verify` Gate 2: Checkstyle delta — no new violations vs HEAD
  3. `marlo-verify` Gate 4: java hygiene check on changed files
  4. Browser test (T02) passes
- **Skills:** `marlo-verify`, `error-handling-patterns`

### CHG-STATUSJUST-001-T02 — Browser regression test

- **Status:** done [x]
- **Size:** S
- **Depends on:** T01
- **Requirements covered:** FN-001 (Scenario: Save blocked), FN-004 (Scenario: Save blocked — editable), FN-005 (Scenario: Save succeeds)
- **Design references:** §7 (Fixed flow)
- **Scope:**
  1. Enable a phase for editing (`UPDATE phases SET editable = 1 WHERE id = 429`)
  2. **Blocked save test:** Navigate to C102076 description, change status to Extended via JS (`$('#..._status').val('4').trigger('change').trigger('chosen:updated')`), leave justification empty, click Save. Verify:
     - DB: `project_info.status` unchanged (still 2/Ongoing), `status_justification` unchanged (NULL)
     - Page: warning banner visible with justification field name
     - Page: justification field has `fieldError` class
     - Debug panel: `canEdit: true`, `Editable: true`
  3. **Normal save test:** Fill justification with "Extended due to delays", click Save. Verify:
     - DB: `project_info.status = 4`, `status_justification = 'Extended due to delays'`
     - Page: success message visible
  4. **Cleanup:** Restore project data (`UPDATE project_info SET status = 2, status_justification = NULL WHERE ...`), restore phase (`UPDATE phases SET editable = 0 WHERE id = 429`), delete autosave file
- **Falsifier:** Run the blocked-save test against the pre-fix code → page goes read-only with no banner (the bug). Red run: already observed (the current bug state, GIF recorded 2026-12-04).
- **Red run:** observed — same as T01; the pre-fix code is the red baseline
- **Disqualifier:** If the browser test reports "banner visible" but the page actually shows no `<li id="message">` elements in the DOM, the check was against a cached page or wrong tab.
- **Consumers:** none — this is a manual verification step, not consumed by other code
- **Review:** skip-eligible — manual browser test with DB verification; the evidence is visual + DB query, not code to review. Skip claim: the test is executed and recorded (GIF), not committed as code.
- **Done criteria:**
  1. Blocked save: DB unchanged, banner visible, field highlighted, form editable — all verified
  2. Normal save: DB updated, success message visible
  3. Environment cleaned up (phase, project data, autosave file)
- **Skills:** `marlo-verify`

## 4. Dependency Graph

```
T01 (remove addFieldError + add save guard)
  └── T02 (browser regression test)
```

## 5. Testing Plan

### Regression (manual, browser)
- Blocked save: Extended + empty justification → banner + highlighting + editable (T02 step 2)
- Normal save: Extended + valid justification → data persisted + success message (T02 step 3)

### Compile gate
- `marlo-verify` Gate 1: clean recompile of marlo-data + marlo-web

### Style gate
- `marlo-verify` Gate 2: Checkstyle delta on changed files vs HEAD

### Hygiene gate
- `marlo-verify` Gate 4: null-safety, log arguments, EOL, Spanish comments

## 6. Operational Steps

Not applicable — no migration, no configuration change, no coordination needed.

## 7. Rollback Plan

### Code
- Revert the commit on staging.

### Data
- Not applicable — no schema changes.

## 8. Definition of Done

- [ ] T01 code changes applied and all gates green
- [ ] T02 browser regression test passed (both scenarios)
- [ ] Commit on feature branch with `marlo-commit` skill
- [ ] Merged to staging
