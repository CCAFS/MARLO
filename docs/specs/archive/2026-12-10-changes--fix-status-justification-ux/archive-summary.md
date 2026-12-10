# Fix Status Justification Validation UX — Archive Summary

**Outcome: delivered.** A project status of Extended or Cancelled with a missing or over-long justification is now saved with a warning, the justification is recorded as a missing field, and Submit enforces it — the same save-with-warnings rule as every other required field. The save-blocking guard of the first iteration was removed after it was shown to discard the user's edits behind a false "correctly saved". Validation PASS with 4 warnings (2 closed, 2 accepted), retested on the Testing environment 3 of 3.

## 1. Document Control

| Field | Value |
|---|---|
| Spec ID | CHG-STATUSJUST-001 |
| Jira | A2-2805 (from the A2-2791 QA retest) |
| Owner | Kenji Tanaka |
| Archived by | `/akili-archive changes/fix-status-justification-ux` on `staging` |

## 2. Original Spec Path

`docs/specs/changes/fix-status-justification-ux/`

## 3. Archive Date

2026-12-10

## 4. Final Status

| Item | State |
|---|---|
| Tasks | T01–T04 done (T01/T02 superseded by T03/T04, kept as history) |
| Code on `staging` | `fae62abc31` (T01), `fbb3fa3771` (T03); merges `2b7cdf6615`, `45d1a3398a` |
| Code on `dev` / Testing | Deployed and retested at `bd70c94e5b` together with the A2-2798 client check |
| Validation | PASS, 4 warnings, 0 FAIL |
| Tests | 7 of 7 local E2E + release-combination suite (4 + 8 cases) + Testing retest 3 of 3 |

## 5. Requirements Delivered

| Requirement | Delivered as | Evidence |
|---|---|---|
| FN-001 Save with the justification recorded as missing; Submit hidden for non-SuperAdmin | Guard removed; validator keeps `invalidFields` | test-report C1, C2, C5, C6 |
| FN-002 Warning banner | Existing post-save block | C1, C2 |
| FN-003 Field highlighted | Existing `fieldError` | C1, C2, C5 |
| FN-004 Page stays editable with the submitted values | SUCCESS redirect with `edit=true`; no `addFieldError` | C1, C2 |
| FN-005 Normal save unaffected | — | C3, C4 |

## 6. Files Changed Summary

| File | Net change | Task |
|---|---|---|
| `marlo-web/.../validation/projects/ProjectDescriptionValidator.java` | −2 lines (`addFieldError` removed) | T01 |
| `marlo-web/.../action/projects/ProjectDescriptionAction.java` | +14 (T01), −14 (T03): net 0 against the state before `fae62abc31` | T01, T03 |

No schema, FTL, CSS, JS or `.properties` change.

## 7. Test Evidence Summary

| Suite | Result | Source |
|---|---|---|
| Local E2E, browser + DB (haiku Tester) | 7/7 PASS; C7 partial | test-report §5–§6 |
| Release combination (PR #2733 with and without this fix) | Confirms the fix is required for the release | test-report §6.1 |
| Testing environment retest | 3/3 PASS | test-report §6.2 |

## 8. Validation Summary

| Area | Result |
|---|---|
| Task completion, files, build, requirements, design, tests | PASS |
| Gates | Clean compile 2434 + 1076 files; Checkstyle delta 0; hygiene ok |

## 9. Accepted Warnings Or Follow-Ups

| Id | Item | Disposition |
|---|---|---|
| W-1 | Validation ran in the session that wrote T03 | Accepted; T03 had an independent Reviewer (3 rounds) and a haiku Tester |
| W-2 / G-5 | Tests without the A2-2798 client check | Closed by the Testing retest |
| W-3 | Status rows and Definition of Done open | Closed at this archive |
| W-4 / G-4 | No unit test for `ProjectDescriptionValidator` | Accepted; separate task if wanted |
| G-1, G-2 | `limitWords` limiter and SuperAdmin confirmation click not exercised | Accepted; unchanged existing behaviour |
| G-3 | Banner copy `{0} are required` | Follow-up outside this spec (shared by ~130 fields) |
| — | QA (Camila) to be told on A2-2791 that TC01/TC02 expected a blocked save | Owner action, recorded in requirements Decision Log |

## 10. Historical Notes

- The spec was revised on 2026-12-09 (DD-3) after finding F-5 of the `/akili-review` of PR #2733: the T01 guard's SUCCESS redirect reverted the status, lost the user's other edits, deleted the draft and reported "correctly saved". DD-4 keeps the A2-2798 browser check on the redesigned page as the user-facing rule.
- The 2026-12-04 T02 cleanup restored only the edited phase row; the save had replicated to phases 430–443 locally. Corrected during T04 cleanup.
- Kaizen retrospective: `docs/specs/kaizen/changes--fix-status-justification-ux.md`.

## 11. Diagrams

None. The spec has no `diagrams/` folder and its design made no baseline diagram slot stale.
