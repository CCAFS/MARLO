# Fix Status Justification Validation UX — Execution Log

**Spec ID:** CHG-STATUSJUST-001
**Spec Path:** `changes/fix-status-justification-ux`
**Branch:** `fix/status-justification-ux`
**Started:** 2026-12-04
**Last Updated:** 2026-12-09
**Budget (design.md §17):** 2 tasks, ~20 LOC, 1 review round; revised 2026-12-09 to 4 tasks, 1 review round per revision

## Task Execution History

### CHG-STATUSJUST-001-T01 — Remove addFieldError and add save guard

- **Status:** PASS
- **Date:** 2026-12-04
- **Attempts:** 1

#### Attempt 1

- **Files changed:**
  - `marlo-web/src/main/java/org/cgiar/ccafs/marlo/validation/projects/ProjectDescriptionValidator.java` (-2 lines: removed `addFieldError` call at lines 195-196)
  - `marlo-web/src/main/java/org/cgiar/ccafs/marlo/action/projects/ProjectDescriptionAction.java` (+14 lines: guard after clusterType null-cleanup, before flagship save)
- **Implementer verification:**
  - Gate 1: BUILD SUCCESS — clean recompile, 2434 (marlo-data) + 1076 (marlo-web) source files
  - Gate 2: Checkstyle delta = 0 (3 pre-existing violations at HEAD, 3 in working tree)
  - Gate 4: Java hygiene — both files ok (no EOL, log, Spanish, or null-list findings)
- **Evidence re-run (Leader, non-author):** VERIFIED — all three gates re-executed with identical results
- **Reviewer verdict:** PASS — "The diff conforms exactly to the approved spec. The two-line addFieldError removal in the validator and the 14-line invalidFields guard in save() match the design (section 7, DD-1, DD-2), use the established actionMessages pattern, are placed at the correct point before any data modification, and introduce no null-safety, style, or pipeline-order issues."
- **spawns:** Implementer 8 calls, ended complete; Reviewer 22 calls, ended complete
- **checkpoints:** 0
- **continuations:** 0
- **Requirements covered:** FN-001 (data not saved), FN-002 (banner), FN-003 (highlighting), FN-004 (editable), FN-005 (normal save)
- **Decisions made:** none — implementation followed design exactly
- **Issues encountered:** Implementer noted the guard returns SUCCESS even when `getUrl()` is non-empty (redirect case). This is correct: when status justification is missing, we block the save and stay on the page regardless of whether a navigation redirect was pending.
- **Budget running totals:** 1 task, +14/-2 LOC (net 12), 1 review round

### CHG-STATUSJUST-001-T02 — Browser regression test

- **Status:** PASS
- **Date:** 2026-12-04
- **Attempts:** 1

#### Attempt 1

- **Test environment:** localhost:8080, phase 429 (AWPB 2026, editable=1), project C102076, DB row `projects_info.id=23240`
- **Blocked save test (FN-001, FN-002, FN-003, FN-004):**
  - Set status to Extended (4) via JS, left justification empty, clicked Save
  - DB query: status=2 (unchanged), status_justification empty (unchanged) — **PASS (FN-001)**
  - Warning banner visible with action messages listing `input-project.projectInfo.statusJustification` — **PASS (FN-002)**
  - `fieldError` CSS class on statusJustification textarea confirmed — **PASS (FN-003)**
  - Form editable: Save button visible, canEdit=true, Editable=true — **PASS (FN-004)**
- **Success save test (FN-005):**
  - Set status to Extended (4), filled justification "Project extended due to delays in field activities", clicked Save
  - DB query: status=4, status_justification="Project extended due to delays in field activities" — **PASS (FN-005)**
  - Page remained in edit mode, 1 message (challengesSolutions required — preexisting, unrelated)
- **Cleanup:**
  - DB restored: `UPDATE projects_info SET status=2, status_justification='' WHERE id=23240` — confirmed
  - No autosave files found
- **Review:** REVIEW_SKIPPED — manual browser test, skip-eligible per tasks.md
- **Budget running totals:** 2 tasks, +14/-2 LOC (net 12), 1 review round

## Revision 2026-12-09 — DD-3 (save with warnings)

Trigger: finding F-5 of the `/akili-review` of PR #2733 (staging → main). Red run on `staging` 2b7cdf6615, C102076, phase 429: Extended + empty justification + summary edit → after Save the status reverted to On-going, the summary edit was lost, the draft was deleted (scenario with a draft present), the DB was unchanged and the banner read "The Information was correctly saved". Decision recorded in requirements.md Decision Log (2026-12-09) and design.md DD-3.

### CHG-STATUSJUST-001-T03 — Remove the save-blocking guard

- **Status:** PASS
- **Date:** 2026-12-09
- **Change:** `ProjectDescriptionAction.save()` −14 lines (guard removed); the file is now identical to its state before `fae62abc31`. Validator unchanged.
- **Gates:**
  - Clean recompile via `scripts/run-marlo-java17.sh` (target directories deleted first): BUILD SUCCESS — marlo-utils 6, marlo-data 2434, marlo-web 1076, test classes 169 files
  - Checkstyle delta: HEAD=3, working tree=3, delta=0 (MethodLength ×2, LineLength — pre-existing)
  - Java hygiene: ok
- **Review:** independent Reviewer (opus).
  - Round 1 — FAIL: code conforms (FN-001..FN-005, Revised flow; no unused imports; nothing depended on the guard); spec consistency failed — stale "blocked save" text in design §1/§2/§4/§11–§14/§17, tasks §5/§8, requirements §7; Submit claim lacked the SuperAdmin-override qualifier. Fixed.
  - Round 2 — FAIL: qualifier missing in design §1 prose and DD-3 Rationale; T01/T02 bodies unmarked; T03 recorded PASS before review; T04 step 2 claimed FN-005 without the page check; stale budget lines. Fixed.
  - Round 3 — PASS: all round-2 issues resolved; no new contradictions.

### CHG-STATUSJUST-001-T04 — Browser regression test (save with warnings)

- **Status:** PASS
- **Date:** 2026-12-09
- **Environment:** localhost:8080 on the T03 build, phase 429 (Planning 2026), C102076, `projects_info.id=23240`
- **Step 1 (user path, no JS value setting):** Extended chosen in the select2 status selector, ` [F5-T04]` typed at the end of the summary, justification left empty, Save clicked.
  - DB: `status=4`, summary marker saved — **PASS (FN-001)**
  - DB: `section_statuses.missing_fields` (description, Planning 2026) = `Cluster Summary;Cluster status description/ justification` — **PASS (FN-001)**
  - Page: Extended shown, justification textarea visible with `fieldError`, warning banner listing `input-project.projectInfo.statusJustification` — **PASS (FN-002, FN-003)**
  - Debug panel `canEdit: true`, `Editable: true`, Save visible — **PASS (FN-004)**
  - The real Save click reached the server: no browser-side validation stops it, so the pre-T03 F-5 path was reachable through the normal UI.
- **Step 2:** justification typed, Save clicked → DB `status_justification` saved, `missing_fields` = `Cluster Summary` (justification no longer missing); page: Extended + justification shown, justification textarea without `fieldError`, banner "The Information was correctly saved. Please keep in mind that the fields highlighted below are missing or incorrect." listing only `input-project.projectInfo.summary`. **PASS (FN-005, persistence clause).** **Gap:** the plain success message could not be observed because this project's summary is already flagged missing (pre-existing, unrelated); the banner no longer lists the justification. (T02 of 2026-12-04 had the same gap.)
- **Cleanup:**
  - The save replicated forward: phases 430–443 (14 rows) carried the test values. All 15 rows (429–443) restored to the pre-test values of row 23240 (status 2, empty justification, original summary); every other local copy (aiccradb, aiccradb2–4, aiccradb_* ) shows the same invariant (future phases equal phase 429). Verified: 0 rows with the marker or the test justification.
  - Planning 2026 description `missing_fields` reset to empty (its pre-test value). No draft file.
  - Note: the 2026-12-04 T02 cleanup restored only row 23240, so its replicated values may have been left in phases 430–443 until this cleanup.
- **Pre-existing, not in scope:** the banner text `{0} are required` comes from `InvalidFieldsMessages.EMPTYLIST` (used by ~130 validator calls); `summary: Required Field` is reported for this project independently of this change.
- **Budget running totals:** 4 tasks, Java net −2 LOC vs pre-A2-2791 validator, review rounds: 1 (2026-12-04) + 3 (2026-12-09 revision)
