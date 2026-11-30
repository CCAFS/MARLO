# Partner request approval per Global Unit — Test Report

> **Answer first.** **PASS.** Every acceptance criterion and every `BUT it must NOT` / `AND IT MUST` clause of
> `requirements.md` § 6 has test evidence. The full `marlo-web` suite is green with `-am`: **1483 tests, 0 failures**.
> Five coverage gaps found during execution are now closed by new tests, each shown red under a falsifier. No product
> defect found. **One item stays open:** the owner's visual confirmation (HITL) of the T08 screenshots (D8).

## 1. Document Control

| Field | Value |
|---|---|
| Spec ID | CHG-PARTUNIT-001 |
| Spec path | `docs/specs/changes/partner-request-approval-per-unit/` |
| Branch / HEAD | `revive-local-partner-request-approval`; tests and this report committed at `ebb6e1a5c6` (code under test: `3944ce7b1c` and earlier) |
| Date | 2026-11-30 |
| Approval mode | pre-approved (owner: "sigue con los pasos recomendados") |
| Leader | Opus (T1) |
| Tester | `akili-tester` wrapper, model `opus` — distinct from the Implementer model `sonnet` (author ≠ tester holds) |
| Environment | Local only: Maven offline build in this checkout; MySQL throwaway copy `partunit_probe`; the live MARLO evidence is T08's (local Cargo on `localhost:8080`) |

## 2. Summary

| Item | Value |
|---|---|
| Overall status | **PASS** (D8 visual check awaiting owner HITL) |
| Suites run | 2: backend unit (G1–G4, plus the full regression suite) and integration probe (G5); E2E cited from T08, not re-run |
| Testers spawned | 1, sequential — the suites share the Maven `target/`, so parallel runs would corrupt each other (Deployment Rule: shared fixtures → one Tester) |
| Inline work | none (Leader re-ran the full suite as a non-author check) |
| New tests | 18 (G1: 8 parse tests in a new class; G2–G4: 10 in `PartnerRequestReviewGuardTest`) + 1 DB probe (G5, 4 cases) |
| Full suite | `Tests run: 1483, Failures: 0, Errors: 0, Skipped: 0` (1465 before this report) |
| Product bugs | **0** |
| Skills | Tester: `marlo-verify` (+ `systematic-debugging` on standby, not needed) |
| Lookup note | The Tester's first full run also wiped `marlo-data/target/classes` and failed at test-compile with `cannot access GlobalUnitManager` — the known stale-tree failure, not a code problem; the re-run with the standard wipe was green |

**Why these five gaps.** They are the coverage holes the Reviewers recorded as advisories during `/akili-execute`, plus
the defect class that reached the live run (T07's FreeMarker parse error). The author's tests are cited, not rewritten.

## 3. Backend Unit Tests

| Suite / class | New or cited | Tests | Result | What it proves |
|---|---|---|---|---|
| `ReviewerScopeTest` | cited (T01) | 8 | PASS | `any()` vs `units(…)`; a request without a unit only under `any()` (SEC-004) |
| `InstitutionNamesTest` | cited (T03) | 5 | PASS | Normalization: case, inner/outer spaces, tab, NBSP, narrow NBSP; accents distinct |
| `PartnerRequestManagerGuardTest` | cited (T02, T03) | 34 | PASS | Refusal order after the row lock; nothing saved on refusal; duplicate guard; mixed office batch |
| `PartnerRequestReviewGuardTest` | cited (T04, T05) + **10 new** | 60 | PASS | Scope per entry point; listing by namespace; log lines; route pins; **G2–G4** |
| `PartnerRequestReviewerInterceptorTest` | cited (T05) | 6 | PASS | Coarse gate; session handover; fail closed |
| `PartnerRequestReviewViewsTest` | cited (T07) | 7 | PASS | Template wiring pins (text level) |
| **`PartnerRequestReviewTemplatesParseTest`** | **new (G1)** | 8 | PASS | The five review templates parse under the app's FreeMarker configuration |
| `PartnersSaveActionRequestTest`, `RequestCountryOfficeActionAlertTest`, `PartnerRequestEmailsTest` | cited (T06) | — | PASS | Alert recipients, fallback, link, per-unit texts; decision emails unchanged |
| Full `marlo-web` suite | regression | 1483 | PASS | NF-002: revive and routing guarantees hold |

### Gap suites — detail

| Gap | Requirement | Tests | Falsifier (red) | After restore |
|---|---|---|---|---|
| **G1** Template parse | UI-002, RM-001, D8 (parse half) | Parses `institutionRequestMacro.ftl`, `reviewBody.ftl`, both shells, `menu-admin.ftl` with FreeMarker 2.3.32 configured as Struts 6.8's `FreemarkerManager` (incompatible improvements 2.3.28, `HTMLOutputFormat`, auto-escaping policy) plus square-bracket syntax; three self-checks prove the setup (`?html` fails, `[@x /]>` fails, unknown `[@s.text /]` parses) | Reversed `t08-defect-1-macro-parse.patch` → *"institutionRequestMacro.ftl in line 49, column 135: The tag shouldn't end with ">"."*; `${message?html}` in `reviewBody.ftl` → *"Using ?html (legacy escaping) is not allowed when auto-escaping is on with a markup output format (HTML)"* | green |
| **G2** Request-less refusal on four entry points | SEC-001, SEC-002, OPS-001 | Accept offices, reject offices, reject partner, edit — each with the outcome the manager really returns (`notAuthorized(31, 47)`, no request): outcome `notAuthorized`, exactly one WARN with user, request 31 and unit 47, no mail, nothing of the request published, manager arguments asserted | `logNotAuthorized` reading `result.getRequest().getCrp().getId()` → all 4 red (offices / edit answered `failed`, reject threw an NPE) while the 4 older tests stayed green — the T04 advisory, closed | green |
| **G3** Superadmin scope pin | FN-005, NF-002 | addPartner, accept offices, reject offices, edit: a superadmin (who also administers 45) decides under `any()`, no role query | `buildReviewerScope` with `if (false && canAccessSuperAdmin())` → all 4 red | green |
| **G4** Role query fails | SEC-001 (fail closed, design § 7.2) | addPartner and reject partner with `findAdministeredUnitIds` throwing: scope empty and not `any`, outcome `notAuthorized`, no mail, the refusal WARN, exactly one ERROR on the `BaseAction` logger naming user 9 with the cause | catch returning `singleton(47L)` → both red; `LOG.error` → `LOG.warn` → both red (*"exactly one ERROR … expected:<1> but was:<0>"*) | green |

## 4. Frontend Unit Tests

Not applicable as a separate suite: MARLO has no JavaScript unit-test runner (test infrastructure is a TRD decision,
not made here). The unit filter, chips and office-batch behaviour of `marloInstitutions.js` are covered by the live
T08 run (step 6) — see § 6 and § 9.

## 5. Integration Tests

| Probe | Requirement | Cases | Result | Evidence |
|---|---|---|---|---|
| `t01-administers-probe.py` (cited, re-run at final verification) | SEC-001 definition, FN-009 | 11 fixture rows, one condition each | `mismatches: 0` | `probes/t01-*` |
| `t02-pending-probe.py` + `T02DaoProbe.java` (cited) | FN-001, FN-004, SEC-004, FN-011 | scopes any / 45 / 47 / 45+47 / empty / null, real DAO through Hibernate | `mismatches: 0` | `probes/t02-*` |
| `t03-duplicate-probe.py` + `T03DaoProbe.java` (cited) | FN-006, NF-002, D5 | two overlapping sessions, same country / other country, real manager | `mismatches: 0`, one institution, one `DUPLICATE` | `probes/t03-*` |
| **`g5-guard-filters-probe.py` + `G5DaoProbe.java` (new, G5)** | FN-006 + AC "BUT other country", "AND inactive" | same name inactive in KE → `DONE`; same name HQ in GH only → `DONE`; same name HQ in GH + non-HQ row in KE → `DONE`; `"  probe-g5   HOME institute "` vs an active HQ in KE → `DUPLICATE` naming it; every accept rolled back, nothing left behind | PASS | `probes/g5-green-after-restore.out` |

G5 falsifiers (compiled overlays; the shipped tree never touched): drop `i.active = true` → 2 mismatches
(`g5-falsifier-a-no-active.out`); drop `l.headquater = true` → 2 mismatches (`…-b-no-headquarters.out`); country
condition always true → 4 mismatches (`…-c-no-country.out`). Green after restore.

## 6. E2E Tests

Cited from T08 (`/akili-execute`), not re-run: a local MARLO run on `partunit_probe` after the last code change
(`3944ce7b1c`). Ten steps plus the render probe, the input-path check and the non-POST check, all PASS; evidence and
screenshots under `probes/t08-*`, index in `probes/README.md` § T08. **The screenshots await the owner's HITL
confirmation** (D8 has no automated gate).

## 7. Coverage & Traceability

`MT` = `PartnerRequestManagerGuardTest`, `GT` = `PartnerRequestReviewGuardTest`, `VT` = `PartnerRequestReviewViewsTest`,
`PT` = `PartnerRequestReviewTemplatesParseTest`.

| Requirement | Scenario / clause | Test type | Evidence | Result | Gap / notes |
|---|---|---|---|---|---|
| FN-001 / SEC-003 | admin of 45 sees 45; BUT not 47 | unit + probe + live | GT listing tests (incl. `crpID=47` cannot widen); t02; T08 s3 | PASS | — |
| SEC-003 | AND IT MUST refuse a non-administrator before any request is read | unit + live | GT "reads nothing and answers 403"; interceptor test; T08 s5 (+ `requestID=abc` input path) | PASS | — |
| FN-002 / FN-003 | accept creates one institution + HQ, requester emailed with admin in CC; AND no further approval | unit + live | MT accept tests; GT accept-mail tests; T08 s3 | PASS | — |
| FN-002 | edit, reject, accept / reject offices behave as for a superadmin | unit + live | MT decision tests; GT; T08 s3 | PASS | — |
| SEC-001 / SEC-002 / OPS-001 | cross-unit: nothing written, no email, "not allowed" with no request data, exactly one WARN with unit 47 | unit + live | MT refusals; GT `testRefused*`; **G2**; T08 s4 + falsifier | PASS | — |
| SEC-001 | BUT the session unit does not decide | unit | GT 47-in-45 allowed, 45-in-47 refused | PASS | — |
| SEC-001 | fail closed on a role-query failure (design § 7.2) | unit | **G4**; GT empty-scope test; interceptor failed-query test | PASS | — |
| FN-004 / FN-005 / UI-003 | both units listed with acronym; filter to 47; superadmin decides either | unit + live | GT superadmin listing / decisions; **G3**; VT; T08 s6 | PASS | filter behaviour live only (no JS runner) |
| FN-006 / FN-007 / UI-004 / OPS-002 | refused, pending, message names institution and id; exactly one INFO | unit + live | MT duplicate tests; `InstitutionNamesTest`; GT duplicate test; T08 s2, s7 | PASS | — |
| FN-006 | BUT other country accepted; AND inactive accepted | unit + **DB** | MT; **G5** | PASS | — |
| FN-007 | AND IT MUST NOT offer a way to accept anyway | static + live | no bypass path in the action; T08 s7 | PASS | by inspection + live |
| D5 | two concurrent accepts of two requests → one institution | probe | t03 | PASS | — |
| FN-008 | mixed batch: 45 applied, 47 refused | unit + live | MT mixed batch; T08 s6 | PASS | — |
| FN-009 | To admins, CC support, admin link; no admin → support alone; BUT notifications off → none | unit + live | alert tests (global + both per-unit texts); T08 s8, s10 | PASS | — |
| FN-010 | decision emails unchanged | unit | GT decision-mail tests; `PartnerRequestEmailsTest` | PASS | — |
| FN-011 | pending requests carry over with no data script | probe + live | t02; T08 | PASS | — |
| SEC-004 | request without a unit: refused for admins; superadmin list only | unit + probe + live | `ReviewerScopeTest`; MT; t02; T08 s6 | PASS | — |
| SEC-005 | GET → nothing written, "not allowed" | unit + live | GT `testGetTo*`; `t08-sec005-get-nothing-written.out` | PASS | — |
| UI-001 / UI-002 | entry shown, opens admin screen, stays there; BUT hidden in CLARISA mode; AND not shown to non-administrators | static + parse + unit + live | VT menu pin; GT reviewer tests; **G1**; T08 s3, s5, s9, s10 | PASS | rendered look: owner HITL |
| RM-001 | one template serves both routes | static + parse | VT; **G1** | PASS | — |
| NF-001 | no unit-specific code | static | grep of the spec's added lines: no `isAiccra`, unit acronym or 45 / 47 literal deciding anything | PASS | — |
| NF-002 | revive guarantees hold | suite | 1483 green | PASS | — |
| NF-003 | i18n hygiene | gate | per-task i18n gate (`execution.md` T06, T07) | PASS | — |
| NF-004 | compile, Checkstyle delta 0, suite green | gate | clean compile 2433 / 1066 / 154; Checkstyle delta 0 on the new test files; 1483 green | PASS | — |
| D8 | visual render of both screens | live | T08 screenshots | **pending** | owner HITL |

## 8. Remediation

None required: no failing test and no product defect.

## 9. Accepted Gaps

| Gap | Why not automated | Mitigation |
|---|---|---|
| D8 visual render (menu, chips, filter, dialogs) | No FreeMarker render harness and no JS test runner in MARLO; adding one is a TRD stack decision, not this command's | G1 now closes the **parse** half; T08 screenshots cover the look — **owner HITL pending** |
| D7 Struts configuration load and the real Shiro / session path | Needs a running server; unit tests use doubles | Proven live in T08 step 1 (and step 4's rebuild) |
| G5 checks the decision, not the write of a `DONE` accept | The probe rolls back each accept to leave the copy clean | The write is covered by MT and the t03 probe |
| Unit filter / office-batch JavaScript | No JS runner (see D8) | T08 step 6 live |

## 10. Addendum — after T09, T10 and T11 (2026-11-30)

| Change | Effect on this report |
|---|---|
| T09 (alert falls back to support when the administrators query fails) | +2 tests (one per alert suite); FN-009 evidence extended |
| T10 (superadmin review screen removed; FN-004 / UI-003 retired, FN-005 / SEC-004 amended, RM-002 added) | Rows "FN-004 / FN-005 / UI-003" in § 7 are **superseded**: FN-004 and UI-003 no longer exist; FN-005 / RM-002 are covered by `PartnerRequestReviewViewsTest` (superadmin screen gone, no superadmin review route, no unit filter, admin shell keeps the body), `PartnerRequestReviewGuardTest` (`/superadmin` lists nothing; superadmin decisions under `any()` — G3 unchanged), `PartnerRoutingSpecificityParityTest` (admin entry hidden in CLARISA mode). G1 now parses `menu-superadmin.ftl` instead of the deleted shell. SEC-004: superseded wording (no superadmin list) — the admin-refusal half still covered by `ReviewerScopeTest` and MT |
| T11 (live re-check) | E2E for RM-002 / FN-005: admin and superadmin review from the admin screen, `/superadmin/marloInstitutions.do` → HTTP 404, no chip or filter, duplicate text escaped — `probes/t11-*` (owner HITL pending) |

**Full suite after T10:** `Tests run: 1488, Failures: 0, Errors: 0, Skipped: 0` (Leader re-run, clean compile 2433 / 1066 / 154). No product defect.

## 11. Addendum — after T12, T13 and T13b (2026-11-30)

| Change | Effect on this report |
|---|---|
| T12 (live re-check of accept, office batch and alerts after T09 / T10) | E2E for FN-002 / FN-003 (accept → one institution + HQ row), FN-008 (*Accept / Reject selected* decide only the checked rows), UI-002 (stays on the admin route), FN-009 partner alert — `probes/t12-*`. Its office-alert step used a wrong parameter and is superseded by T13b |
| T13 (review screen's outcomes kept out of the global message layer — product defect found by the screenshot review: a misleading "missing or incorrect" toast after every accept) | +2 pins in `PartnerRequestReviewViewsTest` (switch set before `main-menu.ftl`; guard default off), G1 now also parses `generalMessages.ftl`. Falsifier run: switch removed → red, restored → green |
| T13b (live red / green) | Red: toast reproduced; stored-XSS question answered — **not reproduced** (name escaped upstream; `global.js` error branch empty). Green: no toast, duplicate name rendered as text, `window.__xss` undefined. FN-009 office alert re-proven with `countriesID=GB`: request 5396 saved, `email_logs` 18291 subject `(GB)`, To administrators, CC support, admin link — `probes/t13-*` |

**Full suite after T13:** `Tests run: 1491, Failures: 0, Errors: 0, Skipped: 0` (Leader re-run, clean compile 2433 / 1066 / 154). The one product defect found (the misleading toast) is fixed and live-verified. Follow-up outside this spec: `generalMessages.ftl` renders every action message and error with `escape="false"` on every other page (own bugfix spec).

**T14 (post-closure live check, 2026-11-30):** the T13 switch stays scoped. A project section save (success and missing-fields warning) and a superadmin parameters save keep the hidden list and their toasts; only the admin review shell drops it — `probes/t14-*`, 4 / 4 PASS.
