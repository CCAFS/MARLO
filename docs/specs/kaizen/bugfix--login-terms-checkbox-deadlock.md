# Kaizen Entry — bugfix/login-terms-checkbox-deadlock

## Document Control

| Field | Value |
|---|---|
| Spec Path | `bugfix/login-terms-checkbox-deadlock` |
| Date | 2026-12-10 |
| Branch | staging |
| Branch Context | default — apply-capable. No `Integration Branch:` pin; `Default Branch: staging` |
| Archive Run | 1 |
| Approval Mode | gated — every item left `pending` for an apply pass, at the owner's direction |

## Metrics

| Signal | Value | Source |
|---|---|---|
| Tasks executed | 13 (T01–T08, T10, T13 done; T12 not applicable; T09, T11 superseded, not passed) | tasks.md §3.1, Archive note |
| Reviewer FAIL rework attempts | n/a — executed outside `/akili-execute`, no `execution.md` | — |
| HALTs / FATAL_FAILs | none recorded | — |
| Pivots | 0 `## Pivot Record` blocks. 1 post-merge reversal of Pivot weight: A2-2744 (`5e14738f41`) reopened and reversed the closed Q1 | requirements.md Decision Log 2026-11-23 |
| PRODUCT_BUGs | n/a — no `test-report.md` | — |
| Judgment-day severe findings | none run | — |
| Validation FAIL / WARN | n/a — no `validation-report.md`; absence accepted | — |
| Tasks closed under `REVIEW_WAIVED` / `REVIEW_SKIPPED` | n/a — no `execution.md` | — |
| Escaped defects (§3) | 0 known. T13 (message not cleared on tick) was found by the walk before close | tasks.md §3.1 |
| Drift attributable to this spec | H12 row: "Awaiting QA"; design describes the old button behaviour | `audits/drift-2026-12-10.md` H12 |
| Active after merge | 84 days (merged 2026-09-17, archived 2026-12-10) | `d8bd7b1de1`; this archive |

## Lessons

- **KZ-bugfix--login-terms-checkbox-deadlock-1 — A spec whose only open tasks are manual QA stays active after its code merges.** (Product + Methodology, Medium)
  - **Root cause (5W1H):** the code merged on 2026-09-17 with T09 "partial — blocked only on a successful login" and T11 "mostly done". The rows left (A2, A5, A6, A9, A10, B2 AWS half) needed a step the authoring session could not take, and nothing recorded who would run them or when. The work ran outside `/akili-execute`, so no closure gate existed, and the branch merge did not prompt a status change. The spec read "In Progress — awaiting manual QA" for 84 days, A2-2744 changed the same behaviour meanwhile, and only the drift audit surfaced it. The same audit found 7 of 11 active specs misstating their state, two of them (M30 `logging-standardization`, M32 `retire-covid19`) also held open by one QA or `[~]` task after merge.
  - **Evidence:** tasks.md §3.1 status table (T09, T11 rows) and header Status before this archive; `audits/drift-2026-12-10.md` H12 (this spec's row) and M29–M32.
  - **Standardization:** → P3 (local), P4 (upstream)

## Noted, not a lesson

- **Recurrence of `KZ-changes--migrate-ad-authentication-to-cognito--auth-flow-1`** (closure sweep): A2-2744 reversed Q1 and amended only the requirements Decision Log. Q1 itself, FN-003, two acceptance criteria, design §1/§5.2/§5.3, tasks T10 and §5 A1/B1 still described an enabled control until this archive. Recorded as P1.
- **Recurrence of `KZ-enhancement--homepage-schedule-1`** (`[SPEC:]` prefix on changes to specified behaviour): `5e14738f41` edited this spec's folder and behaviour without the prefix, and the spec's own code `73049913e9` also has none. Both predate the 2026-12-04 standardization in the `marlo-commit` skill, so they show the gap, not a failure of the standard. `5e14738f41` came from a teammate; a rule held in a Claude skill does not reach commits made without it. Recorded as P2.
- Requirements Out-of-Scope and the tasks.md regression row named reCAPTCHA after A2-2659 (`47b952bec1`, `f68f13c128`) replaced it with Turnstile; the "Send code" control from `changes/center-email-otp-login` never reached this design. Both are part of P1's missing sweep, not separate root causes.
- The verification log recorded 2026-09-15 results that A2-2744 later contradicted (A1, B1 "button enabled"). They were annotated, not rewritten: a recorded observation stays true for its date.
- DoD carried 12 boxes; 6 were ticked with evidence at archive and 6 accepted without it.

## Pending Items

### P1

| Field | Value |
|---|---|
| Kind | digest-update |
| Target | `KZ-changes--migrate-ad-authentication-to-cognito--auth-flow-1` |
| Edit | Add `bugfix/login-terms-checkbox-deadlock` to the **recurred in** list of the Source Spec cell; severity stays High. Recurrence: A2-2744 (`5e14738f41`) reversed the closed Q1 and amended only the requirements Decision Log; Q1, FN-003, two AC, design §1/§5.2/§5.3 and the tasks.md script stayed stale for 17 days, until this archive. |
| Severity | High |
| Status | applied (2026-12-10) |

### P2

| Field | Value |
|---|---|
| Kind | digest-update |
| Target | `KZ-enhancement--homepage-schedule-1` |
| Edit | Add `bugfix/login-terms-checkbox-deadlock` as a source, with the note: `5e14738f41` (A2-2744) and `73049913e9` changed specified behaviour without the `[SPEC:]` prefix; both predate the 2026-12-04 `marlo-commit` standardization, and the A2-2744 commit came from a teammate outside that skill. Severity stays Medium. |
| Severity | Medium |
| Status | applied (2026-12-10) |

### P3

| Field | Value |
|---|---|
| Kind | standardization |
| Target | `docs/specs/general-setup/task.md` — front matter, below the `**Status:**` line |
| Edit | Add: `When the code merges into staging, update **Status:** in the same change or the next [SPEC:] commit. A manual QA task the authoring session cannot finish is marked "handed off (<owner>, <date>)" with its unrun rows listed — never left "partial".` |
| Severity | Medium |
| Status | applied (2026-12-10) |

### P4

| Field | Value |
|---|---|
| Kind | upstream |
| Target | methodology |
| Edit | Task template: when a spec's code merges into the integration branch, its Status is updated in that change; a manual QA task the authoring session cannot finish is recorded as handed off to a named owner with a date and the unrun cases listed, never left partial. Rationale: specs executed outside `/akili-execute` have no closure gate, and a merge does not prompt one (KZ-bugfix--login-terms-checkbox-deadlock-1). |
| Severity | Medium |
| Status | upstreamed (2026-12-10, docs/specs/kaizen/upstream-2026-12-10.md) |
