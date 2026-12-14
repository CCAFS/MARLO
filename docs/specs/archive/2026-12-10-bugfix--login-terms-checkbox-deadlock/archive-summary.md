# Login Deadlocks When the Terms Checkbox Is Left Unchecked — Archive Summary

**Outcome: delivered, then extended outside the spec.** The login form no longer locks when the terms box is
left clear: the gate moved from HTML5 `required` into `login.js`, a refused attempt takes no lock, and
`validateUser.do` records acceptance but never revokes it. All of it shipped in `73049913e9` and reached
`staging` on 2026-09-17. On 2026-11-23 A2-2744 (`5e14738f41`) reversed the spec's "never disable" decision:
the gated controls are now disabled while the box is clear, and the guards are the second line. Manual QA
was partial; no test or validation report was produced, and the owner accepted both absences.

## 1. Document Control

| Field | Value |
|---|---|
| Spec ID | BUG-LOGIN-TERMS-001 |
| Jira | A2-2477 (spec code); A2-2744 (the reversal) |
| Owner | Kenji Tanaka |
| Archived by | `/akili-archive bugfix/login-terms-checkbox-deadlock` on `staging` |

## 2. Original Spec Path

`docs/specs/bugfix/login-terms-checkbox-deadlock/`

## 3. Archive Date

2026-12-10

## 4. Final Status

| Item | State |
|---|---|
| Tasks | T01–T08, T10, T13 done; T12 not applicable (verified); T09, T11 superseded (bookkeeping, not passed) |
| Code on `staging` | `73049913e9` (2026-09-15), via merge `d8bd7b1de1` (2026-09-17) |
| Later changes to the same behaviour | `5e14738f41` A2-2744 (disabled controls); `47b952bec1`, `f68f13c128` A2-2659 (Turnstile) |
| Code on `main` | `73049913e9`, `d8bd7b1de1` and `5e14738f41` are on `origin/main`; no production check recorded |
| Validation | Not run |
| Tests | None authored; manual walk on a local stack, 2026-09-15 (tasks.md §3.1) |

## 5. Requirements Delivered

| Requirement | Delivered as | Evidence |
|---|---|---|
| FN-001 LOCAL refusal before any lock | `termsAccepted()` before `checkPassword()` (`login.js:1204`) | tasks.md §3.1 A1 |
| FN-002 COGNITO refusal before navigation | Guard first in the `#login-cgiar-button` handler | §3.1 B1 |
| FN-003 Form stays operable | Guards + `checkValidity()` net (`login.js:974`); since A2-2744 the controls are disabled, not spinning | §3.1 A1, B1; design ADR-6 |
| FN-004 Retry without reload | Not exercised end to end (A2, B2 AWS half) | — |
| FN-005 `.prop()` | `login.js:839` | §3.1 A7 |
| UI-001 / UI-003 Message and key | `loginForm.ftl:236`; `global.properties:1653` | §3.1 |
| UI-002 No `required` | `#terms` without it (`loginForm.ftl:264`) | §3.1 page render |
| DA-001 Record, never revoke | `ValidateUserAction.java:169` | §3.1 two real logins + bytecode |
| SEC-001 / SEC-002 | `CognitoLoginAction` untouched | §3.1 B3, B4 |
| NF-001 Cache-busting | `?20260915`, now `?20261123` on both FTLs | §3.1 gate |
| NF-002 No double submit | Lock unchanged for started requests; A10 not run | — |
| NF-003 Announced like the others | Same `invalidField` block; A2-2744 adds `aria-describedby` | design ADR-6 |

## 6. Files Changed Summary

No `execution.md`; from `git show --stat`.

| Commit | Files |
|---|---|
| `73049913e9` | `login.js` (+82/−9), `loginForm.ftl` (+15/−2), `ValidateUserAction.java` (+10/−2), `global.properties` (+1), `login.ftl` and `error/401.ftl` (cache-buster) — 110 insertions, 15 deletions |
| `5e14738f41` (out of spec) | `login.js`, `loginForm.ftl`, `login.ftl`, `error/401.ftl`, this spec's `requirements.md` — 63 insertions, 12 deletions |

No schema, migration or Java file beyond `ValidateUserAction.java`.

## 7. Test Evidence Summary

| Suite | Result | Source |
|---|---|---|
| Automated tests | None authored (stated in tasks.md §5) | — |
| Manual walk, Cognito OFF | A1, A7, T13 pass; A2, A5, A6, A9, A10 not run | tasks.md §3.1 |
| Manual walk, Cognito ON | B1, B3, B4, B2 server half pass; B2 AWS half not run | tasks.md §3.1 |
| Real logins | 2 (LOCAL branch): `last_login` advanced, `agree_terms` stayed 1 | tasks.md §3.1 |
| Gates | Clean compile exit 0; Checkstyle delta 0; cache-bust ok | tasks.md §3.1 |

`test-report.md` was never produced; absence accepted by the owner.

## 8. Validation Summary

Not run; absence accepted by the owner. The 2026-12-10 drift audit (H12) flagged the spec as stale; this
archive closes that finding.

## 9. Accepted Warnings Or Follow-Ups

| Id | Item | Disposition |
|---|---|---|
| — | T09 / T11 rows never run (A2, A5, A6, A9, A10, B2 AWS half) | Accepted; A1/B1 expectations reversed by A2-2744 |
| — | DoD: Slack-volume drop, four T07 cases, Q2, `[SPEC:]` prefixes, production check | Accepted without evidence (tasks.md §8) |
| Q2 | One-off report of `agree_terms` rows downgraded since 2026-08-03 | Open; PMU decision |
| Risk | No server-side terms guard on the local `login.do` path | Candidate follow-up spec (design §16) |
| Risk | `postMessageToSlack` is a synchronous XHR on the login path | Separate enhancement (design §16) |

## 10. Historical Notes

- The spec branch choice (all on `staging-cognito-impl`) left the deadlock live on `staging` until 2026-09-17; tasks.md §0 is kept as that record.
- A2-2744 reversed the closed Q1 in a commit outside the spec flow and amended only the requirements Decision Log. The other documents were brought in line at this archive: requirements Q1, FN-003 and two AC, design §1, §5.2, §5.3, §7 and new ADR-6, tasks.md T10, §5 A1/A4/B1 and the captcha regression row.
- Kaizen retrospective: `docs/specs/kaizen/bugfix--login-terms-checkbox-deadlock.md`.

## 11. Diagrams

None. The spec has no `diagrams/` folder and its design made no baseline diagram slot stale.
