# Fix Status Justification Validation UX — Test Report

**Overall status: PASS.** 7 E2E cases ran and all 7 passed; C7 was only partly exercised. A release combination suite on 2026-12-10 (§6.1) added 4 + 8 browser cases and an independent review. They show that PR #2733 as it stands loses the user's edits behind a false "correctly saved", and that the PR plus this fix saves with warnings. The Testing environment retest of `bd70c94e5b` (§6.2) passed 3 of 3 cases and closes G-5. All five functional requirements have browser and database evidence. No product bug found. Five gaps are accepted and listed in §9; G-5 (the client-side check of A2-2798 was not present in this run) needs a retest on the Testing environment.

## 1. Document Control

| Field | Value |
|---|---|
| Spec ID | CHG-STATUSJUST-001 |
| Spec Path | `changes/fix-status-justification-ux` |
| Branch | `fix/status-justification-ux` (working tree, uncommitted T03 change) |
| Date | 2026-12-09 |
| Command | `/akili-test changes/fix-status-justification-ux` |
| Requirements revision | 2026-12-09 (DD-3, save with warnings) |
| Environment | Local Tomcat (Cargo) built from the branch, local MySQL copy of the AICCRA schema, phase 429 (AWPB 2026) |
| Test project | C102076, description section, `section_statuses` id 113507 |
| Test users | Project Coordinator of C102076 (not SuperAdmin); a local SuperAdmin account for C7 |

## 2. Summary

| Item | Result |
|---|---|
| Suites planned | 1 (E2E, browser + DB). No backend unit, frontend unit or integration suite (see §9) |
| Testers spawned | 1, `akili-tester` on haiku. Implementer models were sonnet (T01) and opus (T03), so author ≠ tester holds |
| Suites run inline | 0 |
| Cases | 7 run, 7 passed; C7 covered up to the SuperAdmin card, the Yes/No confirmation was not clicked |
| Product bugs | 0 |
| Data cleanup | Verified by the Leader after the run: phases 429–443 back to status 2 with empty justification (15 rows), `section_statuses` 113507 `missing_fields` empty, no autosave draft |
| Skills | `systematic-debugging` not needed (no failures). No skill deviations |

## 3. Backend Unit Tests

None run. The change is the removal of a guard block in `ProjectDescriptionAction.save()`, which has no unit-test harness in MARLO (Struts action plus Hibernate session). See gap G-4.

## 4. Frontend Unit Tests

Not applicable. No CSS, JS or FTL changed.

## 5. Integration Tests

None run as a separate suite. The E2E cases exercise the full save pipeline (`validate()` → `ProjectDescriptionValidator` → `save()` → phase replication → redirect) against a real database, which covers the integration path.

## 6. E2E Tests

Run through Playwright against the local server; every case was checked in the page **and** in the database.

| Case | Scenario | Steps | Result | Evidence |
|---|---|---|---|---|
| C1 | Save with warning — Extended | Status Extended, justification empty, Save | **PASS.** `projects_info.status = 4` saved; `missing_fields` lists the justification; textarea has `fieldError`; banner shown; form editable (`canEdit: true`, `Editable: true`, Save visible) | `.playwright-mcp/uat-C1.png`, DB query |
| C2 | Save with warning — Cancelled | Status Cancelled, justification empty, Save | **PASS.** Same as C1 with `status = 5` | `.playwright-mcp/uat-C2.png`, DB query |
| C3 | Save succeeds — justification provided | Status Extended, valid justification, Save | **PASS.** Status and justification saved; `missing_fields` empty; "The Information was correctly saved." | `.playwright-mcp/uat-C3.png`, DB query |
| C4 | Save unaffected — On-going | Status On-going, Save | **PASS.** No justification validation, no warning | `.playwright-mcp/uat-C4.png` |
| C5 | Over-limit justification | 105-word text entered with `fill`, Save | **PASS.** Saved; counted as missing; field highlighted | `.playwright-mcp/uat-C5.png`, DB query |
| C6 | Submit gate, non-SuperAdmin | After C1, open the project menu | **PASS.** `#submitProject-102076` is `display:none`; card "Cluster completeness 5 of 7 sections"; the incomplete-cluster dialog appears | `.playwright-mcp/uat-C6.png` |
| C7 | Submit gate, SuperAdmin | After C1, log in as SuperAdmin | **PASS (partial).** Card reads "2 section(s) still have missing fields. As SuperAdmin you can submit anyway."; the Yes/No confirmation was not clicked, so the link stays hidden | `.playwright-mcp/uat-C7.png` |

Screenshots are under `.playwright-mcp/` (gitignored) and are not committed.

### 6.1 Release combination suite (2026-12-10)

PR #2733 merges `staging` into `main` and carries the guard (`fae62abc31`), so the release would ship whatever `staging` holds when the PR merges. This suite compared the two candidate releases on the pre-redesign page, which is the page production runs. Each state was a clean run-script build of `staging` at `70feb40dd6`, the PR head (2434 + 1076 files, BUILD SUCCESS):

- **S1** is the PR as it stands, with the guard.
- **S2** is the PR plus this fix.

Testers: two `akili-tester` runs on haiku. The DB was reset with a backup-table restore before every case and verified at 0 differences afterwards.

**S1: PR #2733 as it stands**

| Case | Steps | Observed |
|---|---|---|
| P1 | Extended, empty justification, other field edited, Save | **Nothing saved** in any phase. The status reverts to On-going and the other edit is lost. The banner reads "The Information was correctly saved. Please keep in mind that the fields highlighted below are missing or incorrect." The menu keeps General information green |
| P2 | Extended, 105-word justification, Save | Same as P1, and the 105-word text is lost |
| P3 | Extended, valid justification, Save | Saved and replicated to phases 429–443 |
| P4 | Cancelled, empty justification, Save | Same as P1 |

P1 and P2 used a summary marker that pushed the summary over its 250-word limit, which added a "summary: Required Field" message. That message is a test artifact. S2 used the Challenges field instead.

**S2: PR #2733 plus this fix**

| Case | Steps | Observed |
|---|---|---|
| Q1 | Extended, empty justification, Challenges edited, Save | Saved: status 4 and the edit, replicated to 429–443. Warning banner; the justification is highlighted and the page stays editable |
| Q2 | Extended, 105-word justification | Saved (731 characters, replicated) and highlighted |
| Q3 | Extended, valid justification | Saved and replicated |
| Q4 | Cancelled, empty justification | Saved, status 5, with the warning banner |
| Q5 | On-going, Challenges edited | Saved; the justification block is hidden |
| Q6 | **Reporting phase 431**, Extended, empty justification | Saved in phase 431 only, with no forward replication in Reporting. Phase 431 was made editable for the test and reset afterwards |
| Q7 | **Autosave draft present**, then Save | The draft `102076_Project_AWPB_2026_AICCRA_description.json` appeared and was deleted after the Save. The data and the edit were saved |
| Q8 | Submit gate after a Q1-style save | `section_statuses` 113507 lists "Cluster status description/ justification". `#submitProject-102076` is hidden. The card reads "Cluster completeness 5 of 7 sections", down from 6 of 7 |

Screenshots: `.playwright-mcp/combo-S1-P1…P4.png` and `combo-S2-Q1…Q8.png`, which are gitignored. Not exercised: a save that navigates away with the hidden `url` field set. It returns REDIRECT with the messages cleared, the same path every other missing field takes. This is listed for the Testing retest.

**Independent review.** An `akili-reviewer` (opus, read-only, fresh context) analysed `main` (A), the PR head (B) and the PR head plus the fix (C), and returned **STATUS: PASS** for shipping C inside PR #2733.

- It judged B critical: B is worse than production today. It deletes the draft, loses every edit, reverts the status and shows a false "correctly saved".
- In C, `ProjectDescriptionAction` is byte-identical to `main`, and the validator differs from `main` only by the two removed `addFieldError` lines.
- Its warnings concern behaviour that MARLO already has, not regressions:
  - Submit has no server-side completeness check.
  - Later replicated phases keep a stale section status until their next save or Check.
  - The validate-time `saveMissingFields` write.
  - The navigate-away path above.

### 6.2 Testing environment retest (2026-12-10)

`dev` was deployed to the Testing environment at `bd70c94e5b`, which holds this fix and the client-side check of A2-2798 (`e19614fdcd`); the `marlo-dev-cicd` run succeeded. Setup:

- Cluster C102079 "MT: Management Activities", phase AR 2026 (Reporting, so there is no forward replication). This is the cluster QA used.
- Redesigned page, SuperAdmin account, driven in Chrome.
- Starting state: On-going, empty justification, empty Challenges.

| Case | Steps | Observed | Result |
|---|---|---|---|
| R1 | Extended, empty justification, Save | No request sent. The inline message "Explain why the status is Extended or Cancelled before saving." shows, the field is highlighted and focused, the status stays Extended and the page shows "Unsaved changes" | PASS (DD-4 client check) |
| R2 | Extended, 105-word justification, Save | Request sent and **saved**. After the redirect: status Extended, the 105 words kept, the field and label have `fieldError`, the warning banner shows, and the page stays editable. The guard of `fae62abc31` would have refused this save | PASS: proves the deployed server change |
| R3 | Extended, valid justification, Save | Saved, field not flagged. A fresh page load shows status 4 and the justification text | PASS |
| Restore | On-going, empty justification, Save | A fresh page load shows On-going, an empty justification and an empty Challenges, which is the starting state | Done |

The banner in R2 and R3 also lists `challengesSolutions: Required Field`, because Challenges was already empty in the starting state. That is not caused by this change. Still not exercised: a save made while navigating away (`url` set). Every missing field shares that path.

## 7. Coverage & Traceability

| Requirement | Scenario | Test Type | Test | Result | Gap or Notes |
|---|---|---|---|---|---|
| FN-001 save persists | Save with warning | E2E + DB | C1, C2, C5 | PASS | — |
| FN-001 recorded as missing field | Save with warning | E2E + DB | C1, C2, C5 | PASS | — |
| FN-001 Submit blocked for non-SuperAdmin | Save with warning | E2E | C6 | PASS | — |
| FN-001 SuperAdmin override | Save with warning | E2E | C7 | PASS (partial) | G-2 |
| FN-002 warning banner | Save with warning | E2E | C1, C2 | PASS | Banner text differs from AC wording, G-3 |
| FN-003 `fieldError` highlight | Save with warning | E2E | C1, C2, C5 | PASS | — |
| FN-004 form stays editable, shows submitted values | Save with warning | E2E | C1, C2 | PASS | — |
| Negative: MUST NOT trigger Struts INPUT | Save with warning | E2E | C1, C2 (editable page, not the read-only INPUT page) | PASS | — |
| FN-005 normal save with success message | Save succeeds | E2E + DB | C3 | PASS | — |
| Strict: > 100 words counted as missing | Save with warning | E2E + DB | C5 | PASS | Keystroke limiter not exercised, G-1 |
| Non-Extended status unaffected | Save unaffected | E2E | C4 | PASS | Complete and Pipeline not run; same code path as On-going |

Every functional requirement has at least one passing case.

## 8. Remediation

None needed for this spec. No case failed.

## 9. Accepted Gaps

| Id | Gap | Why accepted | Follow-up |
|---|---|---|---|
| G-1 | The front-end `limitWords` keystroke limiter was not exercised: C5 set the 105-word text with `fill`, which skips key events | The server-side check is what this spec changed and it was proven; the limiter is unchanged code | None |
| G-2 | C7 did not click the SuperAdmin Yes/No confirmation, so the Submit link becoming visible was not observed | The override is existing behaviour that this spec does not touch; the card confirms the path is offered | Optional manual check on aiccratest |
| G-3 | The banner reads `input-project.projectInfo.statusJustification: {0} are required`, while the AC expects `project.statusJustification` in a `<li id="message">` | The text comes from the existing post-save block and `InvalidFieldsMessages.EMPTYLIST`, used by about 130 fields; copy changes are out of scope (requirements §4) | AC wording aligned by `/akili-validate` on 2026-12-09; the banner copy is a separate follow-up |
| G-4 | No automated unit test for `ProjectDescriptionValidator` (PR review finding F-12) | MARLO has no precedent for unit-testing this validator with the Struts action context; manual E2E evidence covers the behaviour | Separate task if wanted |
| G-5 | These cases ran without `e19614fdcd` (A2-2798), the client-side check that is only in `dev`. With it, C1 and C2 are stopped in the browser on the redesigned page; the server path tested here still applies to the pre-redesign page, justifications over 100 words, and submits that bypass the script (DD-4) | The branch is cut from `staging`, which does not hold the A2-2734 redesign; the server path is what this spec changes | **Closed 2026-12-10:** retested on the Testing environment with both changes deployed (§6.2) |
