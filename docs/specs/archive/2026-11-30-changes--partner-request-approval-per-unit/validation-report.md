# Validation Report — Partner request approval per Global Unit

> **Verdict: WARN — the code passes; archive waits on two owner actions.** Every requirement and every acceptance
> clause has code and test evidence; the build is clean and **1,483 tests pass**; nothing is FAIL. What keeps the spec
> from archive is process, not code: **(1)** the owner's HITL confirmation of the T08 screenshots (T08 `[~]`), and
> **(2)** the design-detector hand-off from T07 → T08, which was never run nor waived. Four cross-document figure
> contradictions found by the audit were corrected in this pass.

> **Update 2026-11-30 (after this audit):** remediation item 2 closed (the owner waived the design detector) and
> follow-up item 5 closed early (T09: alerts fall back to support when the administrators query fails — Reviewer
> PASS, **1,485 tests** green). **Only item 1 — the owner's T08 screenshot confirmation — still blocks archive.**

## 1. Document Control

| Field | Value |
|---|---|
| Spec ID | CHG-PARTUNIT-001 |
| Spec path | `docs/specs/changes/partner-request-approval-per-unit/` |
| Branch / HEAD | `revive-local-partner-request-approval` at `ebb6e1a5c6` (+ this report and the figure corrections) |
| Date | 2026-11-30 |
| Auditor | `akili-reviewer` wrapper, `opus` (T3), read-only — different from the Implementer model `sonnet` (author ≠ auditor holds); Leader `opus` ran the build gates |
| Inputs | proposal, requirements, design, tasks, execution, test-report, judgment; the code files named in design § 2 |
| Approval mode | pre-approved (owner: "sigue con los pasos recomendados") |

## 2. Summary

| Area | Result | One-line reason |
|---|---|---|
| Task completion | **WARN** | T01–T07 `[x]`; T08 `[~]` only for the owner's screenshot HITL |
| File existence | PASS | Every design § 2 file present with the stated change; extra files (new suites, probes, parse test) explained |
| Build integrity | PASS | Clean compile 2433 / 1066 / 154; `Tests run: 1483, Failures: 0` |
| Requirement coverage | PASS (one WARN on evidence form) | Every requirement and § 6 clause owned by a task, with code and test evidence; D8 has PNGs for some steps, `.out` excerpts for others |
| Linting & code quality | PASS | Authorization, logging, NF-001, i18n, headers, Hard rules 2–8 hold; 4R findings advisory |
| Design conformance | PASS | Routes, gates, § 7.1–§ 7.5 (as amended), DD-1…DD-9 honoured; one minor drift (design § 14 query count) |
| Cross-document figures | WARN → **corrected** | Four contradictions (budget and HEAD references) fixed in this pass |
| Constitution impact | PASS | No shared or constitutional file touched; TRD § 8.2 update is a pending item for `staging` |
| Design review (UI) | **WARN** | Spec not UI-heavy, but the T07 → T08 detector hand-off is open (not run, not waived) |
| Remediation | 2 must-fix (owner), 6 follow-ups | § 11 |

## 3. Task Completion

| Task | Status | Evidence (`execution.md`) |
|---|---|---|
| T01 "Administers" queries and `ReviewerScope` | PASS `[x]` | Reviewer PASS, falsifiers (a)–(d) red → green, Leader re-run VERIFIED |
| T02 Manager scope and listing | PASS `[x]` | PASS on attempt 2 (GPL header), falsifiers quoted, DAO probe through Hibernate |
| T03 Duplicate guard | PASS `[x]` | Two parallel lens reviewers PASS; P-18 verified live; spec amended (owner) |
| T04 Actions | PASS `[x]` | PASS on attempt 2 (D9 test made able to fail) |
| T05 Routes | PASS `[x]` | Two lens reviewers PASS; config load proven in T08 step 1 |
| T06 Alerts | PASS `[x]` | Reviewer PASS; `newPartner` wording routed to T07 (amendment) |
| T07 Views | PASS `[x]` | Attempt 1 PASS; reopened for a FreeMarker parse defect found live; attempt 2 PASS (`3944ce7b1c`); now guarded by the G1 parse test |
| T08 Live proof and docs | **WARN `[~]`** | All ten steps PASS (attempt 2); `Done when` requires the owner's screenshot confirmation |

`tasks.md` § 10 Definition of Done: 4 of 6 boxes ticked; "All acceptance criteria verified (… owner-confirmed
screenshots)" and "Each task marked done" wait on T08; "Merged to `staging`" waits on the owner.

## 4. File Existence

| Area | Result | Notes |
|---|---|---|
| marlo-data (`RoleDAO` / `RoleMySQLDAO`, `RoleManager(Impl)`, `PartnerRequestDAO` / MySQL, `InstitutionDAO` / MySQL, `LocElementDAO` / MySQL, `PartnerRequestManager(Impl)`, `PartnerRequestOutcome`, `ReviewerScope`, `InstitutionNames`) | PASS | `InstitutionNames` sits in `data/model`, as design § 2 allowed |
| marlo-web Java (`BaseAction`, three actions, `PartnerRequestReviewerInterceptor`, `PartnersSaveAction`, `RequestCountryOfficeAction`, `PartnerRequestEmails`) | PASS | — |
| Routing (`struts-json.xml`, `struts-admin.xml`) | PASS | — |
| Views (`reviewBody.ftl`, both shells, macro, `menu-admin.ftl`, JS, CSS) | PASS | — |
| Texts (`global.properties`, `custom/aicrra.properties`, `custom/aiccra3.properties`) | PASS | — |
| Tests touched (design § 2 list + new suites) | PASS | Plus `PartnerRequestReviewTemplatesParseTest` (test-report G1) |
| Docs (admin agent-context, email catalog § 17, routing catalog) | PASS | tasks.md-named deliverables |
| Probes | PASS | Not in design § 2; required by tasks T01–T03, T08 and test-report G5; GPL headers on all Java probes |

## 5. Build Integrity

| Gate | Command | Result |
|---|---|---|
| Clean compile | `rm -rf marlo-web/target/classes marlo-web/target/test-classes marlo-data/target/classes marlo-web/target/generated-sources/annotations && mvn -o -pl marlo-data,marlo-web -am test-compile -DskipTests` | exit 0 — `Compiling 2433` / `1066` / `154` |
| Full suite | `mvn -o -pl marlo-web -am test` | exit 0 — `Tests run: 1483, Failures: 0, Errors: 0, Skipped: 0` |
| Checkstyle | checkstyle 8.18 jar on changed files vs HEAD (`mvn checkstyle:check` cannot run in this checkout — CLAUDE.md) | Delta 0 per task (`execution.md`) and on the new test files (`test-report.md`) |
| Environment boot | `scripts/run-marlo-java17.sh` on `partunit_probe` | Booted and health-checked in T08 (steps 1, 4); not re-booted for validation |

## 6. Requirement Coverage

Primary evidence: `test-report.md` § 7 (reused, cross-checked against `requirements.md` and `tasks.md` § 5 at clause
level). No `PRODUCT_BUG`, no unremediated `FAIL`.

| Requirement / clause | Task(s) | Code evidence | Test evidence | Result |
|---|---|---|---|---|
| FN-001 / SEC-003: lists 45 only; BUT not 47; AND refused before any request is read | T02, T04, T07 | `PartnerRequestAction:283-289` (listing only with a scope); admin shell guard `admin/marloInstitutions.ftl:36-43` | GT listing + refusal tests; t02; T08 s3, s5 | PASS |
| FN-002 / FN-003: accept → one institution + HQ, admin in CC; AND no further approval; other decisions as superadmin | T02–T04 | Manager decision methods | MT; GT; T08 s3 | PASS |
| SEC-001 / SEC-002 / OPS-001: cross-unit refused, nothing written, no email, no request data, one WARN | T02, T04 | `PartnerRequestManagerImpl:291-341` (order after lock); `PartnerRequestAction:361-367` | MT; GT + G2; T08 s4 + falsifier | PASS |
| SEC-001: BUT the session unit does not decide | T04 | `BaseAction` scope from `findAdministeredUnitIds` | GT D2 pair | PASS |
| SEC-001: fail closed (design § 7.2) | T04, T05 | `BaseAction:722-774`; interceptor `:53-74` | G4; interceptor test | PASS |
| FN-004 / FN-005 / UI-003: global list with unit; filter; superadmin decides any | T02, T04, T07 | `listingScope` `/superadmin` → `any()`; JS filter | GT; G3; VT; T08 s6 | PASS |
| FN-006 / FN-007 / UI-004 / OPS-002 (incl. BUT other country, AND inactive, AND no override) | T03, T04, T07 | § 7.3 sequence; `PartnerRequestAction:374-377` | MT; `InstitutionNamesTest`; G5; T08 s2, s7 | PASS |
| FN-008 mixed batch | T02, T07 | per-id loop | MT; T08 s6 | PASS |
| FN-009: To admins, CC support, link; none → support alone; BUT switch off → none | T01, T06 | `PartnersSaveAction:677-687`; `RequestCountryOfficeAction:210-219` | alert tests (global + per-unit texts); T08 s8, s10 | PASS |
| FN-010 decision emails unchanged | T06 | unchanged paths | GT; `PartnerRequestEmailsTest` | PASS |
| FN-011 carry-over | T02 | `findPendingForReview` | t02 (fixture rows; baseline empty on the throwaway copy); T08 | PASS |
| SEC-004 no-unit request | T01, T02 | `ReviewerScope.permits` | `ReviewerScopeTest`; MT; t02; T08 | PASS |
| SEC-005 POST-only | T04 | unchanged POST checks | GT; T08 SEC-005 | PASS |
| UI-001 / UI-002 (incl. BUT CLARISA hidden, AND not to non-admins) | T04, T05, T07 | `menu-admin.ftl:29` | VT; G1; T08 s3, s5, s9, s10 | PASS |
| RM-001 one template | T07 | `reviewBody.ftl` included by both shells | VT; G1 | PASS |
| NF-001 … NF-004 | all | only `'CRP-Admin'` acronym literal (P-21) | gates | PASS |
| D8 visual (requirements § 7) | T07, T08 | — | T08 PNGs for s2, s3, s6, s7; **`.out` excerpts only** for s5, s9, s10 | **WARN** — owner to accept that form at the HITL session |

## 7. Linting & Code Quality

**Spec-relevant checks — PASS.** Scope built in `prepare()` in a private field with no setter (not bindable); listing
reads `getCurrentGlobalUnit()`, never `getCrpID()`; manager check after `findForUpdate`; coarse gate hands the session
over first and fails closed; one log line per refusal / duplicate, no email or request content, null-safe arguments;
NF-001; new i18n keys carry no apostrophes and only `{n}`; GPL headers on all nine new Java files; English only.

**4R advisory findings (new in validation — advisory, not gating):**

| # | Lens | Finding | Where |
|---|---|---|---|
| A1 | Risk | The admin menu entry exists only in the `[#else]` branch of `[#if !action.isAiccra()]`; it works because `isAiccra()` always returns true (P-29). If that method is ever corrected, non-AICCRA units lose the entry (the route still works) | `menu-admin.ftl:2,29` |
| A2 | Resilience | If `findUnitAdministrators` throws, the action's catch drops the whole alert, support copy included — before this change support always got it | `PartnersSaveAction:688` (and the office alert) |
| A3 | Readability | Stale "superadmin" comments | `PartnerRequestManagerImpl:133,197` |
| A4 | Reliability | `reviewUrl` does not URL-encode the unit acronym | `PartnerRequestEmails:149` |

**Advisories carried forward from `execution.md` (unresolved, grouped):** locking — `setLockMode` locks only alias
`i`, `lockForUpdate`'s return value ignored; Hibernate — native queries without a synchronized space auto-flush,
`findPendingForReview` without `readOnly`; SEC-002 by convention — the public 4-argument `PartnerRequestOutcome`
constructor can still carry a request on `NOT_AUTHORIZED`; mail — `SendMailS:360` treats an address as a regex, the
session-unit switch caveat (R-5), To addresses not de-duplicated; UI — office-group chips / badge not recomputed after
a decision, no "No unit" filter option, redundant chip on the admin shell; tests / probes — `ActionContext` not
cleared in the interceptor test, the T01 probe's `cleanup()` would delete pre-existing empty-email users, dead Javadoc
link `PartnerRequestManager.java:131`, Shiro caches the DM gate's permissions; pre-existing — `?save=true` on the
admin route has no `success` result.

## 8. Design Conformance

| Area | Result | Notes |
|---|---|---|
| § 4 routes and stacks | PASS | — |
| § 5 frontend (incl. the amended admin-shell guard, no `?html`) | PASS | — |
| § 7.1 "administers" SQL | PASS | rules 1–3 |
| § 7.2 scope, order, fail closed | PASS | — |
| § 7.3 duplicate guard (as amended: observed lock behaviour, index-edge waits) | PASS | T03 probe + G5 |
| § 7.4 namespace table | PASS | — |
| § 7.5 alert recipients | PASS | — |
| § 9 gates, § 12 observability, DD-1 … DD-9 | PASS | — |
| § 14 performance | **WARN (minor drift)** | Design says one administered-units query per page; the admin review page runs two (the action's scope and the menu / shell memo). Harmless; correct the sentence at archive |
| Execute-time amendments | PASS | All recorded with owner approval and closure sweeps (T03, T05, T06 gates; budget) |
| Proposal intent / non-goals | PASS | No REST change, no migration, CLARISA switch untouched, catalog stays shared |

**Cross-document figures.** Consistent: 57 / 42 same-name groups, 5,079 rows, the test totals (1452 → 1458 → 1465 →
1483), compile counts, review rounds 15, ledger 37 verified. **Corrected in this pass** (owner's standing "apply the
recommended changes"; correction closure: forward grep of each superseded value across the spec folder — only the
historically true "raised twice" in the T07 tripwire table remains, correct at that point in time):

| Was | Now | File |
|---|---|---|
| "~1,450 LOC (design budget)" | "~1,450 LOC (design budget at specify time; raised during execution to ~3,100 with probes counted apart …)" | `tasks.md` § 9 |
| Review-rounds row "13 …" | "13 … **Raised to ~15 after the T07 tripwire stop**" | `design.md` § 16 |
| "budget raised twice (~2,200 → ~2,700 → ~3,100 …)" | "budget raised three times (~1,450 → ~2,200 → ~2,700 → ~3,100 LOC; rounds 13 → ~15)" | `execution.md` § Summary |
| HEAD "`6ad0405401` (+ uncommitted)" | "committed at `ebb6e1a5c6` (code under test `3944ce7b1c` and earlier)" | `test-report.md` § 1 |

### Design Review (UI)

| Item | Value |
|---|---|
| UI scope | A menu entry, unit chips, a unit filter select, an admin-shell guard notice — all on the existing `.prq` styles and tokens |
| Skill source / engine (from T07's design route) | Impeccable vendored 4.11.0; engine 0.1.18 ready |
| Detector run | **No.** T07 recorded "no detector run (no URL; that is T08)"; T08 recorded no detector run and no waiver |
| Scan matrix / critique / audit | Not run |
| Waivers | None recorded |
| Verdict | **WARN** — the auditor judges the spec not UI-heavy enough to require a full detector gate on scope, but the hand-off must be closed: run the detector on both screens with the app up at the owner's HITL session, or record the owner's waiver |
| First-visit pass | Not applicable as a gate here; the T08 screenshots are the visual evidence (owner HITL) |

## 9. Test Evidence Summary

From `test-report.md` (PASS): 2 suites, 1 Tester (`opus`, author ≠ tester), 18 new tests + 1 DB probe closing five
execution-time gaps (template parse, request-less refusal on four entry points, superadmin scope, fail-closed logged
path, duplicate-guard filters on the real DB), each red under a falsifier; full suite 1,483 green; E2E cited from T08;
accepted gaps: D8 visual (owner HITL), D7 live-only, JS behaviour live-only, G5 checks the decision not the write.

## 10. Agent Guide / Constitution Impact

| Check | Result |
|---|---|
| Shared / constitutional files touched (`git diff --stat 35c1faa4c2..HEAD -- CLAUDE.md AGENTS.md .agents docs/trd docs/prd.md docs/ux-ui docs/infrastructure.md docs/specs/general-setup .claude`) | **None** (empty diff) |
| Docs changed | Only the three tasks.md-named deliverables (admin agent-context, email catalog § 17, routing catalog) |
| `## Constitution Impact` notes in `execution.md` | None (no module created or reshaped) |
| Pending for `/akili-archive` (applied on `staging`, not on this branch) | TRD § 8.2: record the per-request "administers" layer read from the database (DD-1) and the `partnerRequestReviewer` interceptor; UX design screen inventory: `reviewBody.ftl` partial shared by both review screens; design § 14 query-count sentence |
| Persona drift (§ 1.1 of `execution.md`) | Left to a separate epic on `staging` (owner decision) — unchanged |

## 11. Remediation

| # | Item | Owner | Class |
|---|---|---|---|
| 1 | Confirm the T08 screenshots (`probes/t08-*.png`, index `probes/README.md` § T08), including accepting `.out` excerpts as the evidence form for steps 5, 9 and 10; then T08 → `[x]` and the two DoD boxes ticked | **Owner** | **must-fix before archive** |
| 2 | Close the design-detector hand-off | Owner | **done** — owner waived the detector 2026-11-30 (`execution.md` § Post-validation decisions) |
| 3 | Cross-document figures (four) | Leader | **done in this pass** |
| 4 | Shared-file check | Leader | **done in this pass** (none touched) |
| 5 | A2: fall back to support when the administrators query fails | Leader (T09, owner-approved) | **done** — T09 PASS, 1485 tests green (2026-11-30) |
| 6 | A1: add the menu entry to the non-AICCRA branch, or record the `isAiccra()` coupling as a risk | follow-up | follow-up |
| 7 | TRD § 8.2, UX inventory, design § 14 sentence | `/akili-archive` on `staging` | follow-up |
| 8 | Carried advisories (§ 7), A3, A4 | backlog | follow-up |

## 12. Archive Readiness Recommendation

**Not yet — ready once remediation items 1 and 2 are done.** The code side is ready: clean compile, 1,483 tests green,
every requirement and acceptance clause has code and test evidence, D5 and D7 proven live, no shared file touched.
The remaining blockers are the owner's: the T08 screenshot confirmation and the detector run-or-waive decision. Neither
needs a code change or another review round. Afterwards run:

```text
/akili-archive changes/partner-request-approval-per-unit
```

keeping the TRD § 8.2 and UX-inventory updates as pending items for `staging`. Release note for the PRs: PR 1
(T01–T05) must not deploy without PR 2 (the duplicate text lands with T07); nothing has been pushed.

## 13. Addendum — after T09, T10 and T11 (2026-11-30)

| Item | Result |
|---|---|
| T09 — alerts fall back to support on a failed administrators query (remediation 5) | PASS (Reviewer); 1485 tests |
| T10 — superadmin review screen removed (owner decision; requirements amended: FN-004 / UI-003 retired, FN-005 / SEC-004 amended, RM-002 added; design § 20) | PASS on attempt 3 (two FAILs on stale doc sentences, code conformed from attempt 1); 1488 tests, clean compile |
| T11 — live re-check | PASS (Reviewer); `/superadmin/marloInstitutions.do` → 404; admin screen the only review screen; owner HITL pending |
| Spec amendment closure | Recorded in `execution.md` § T10 amendment (forward and backward sweeps) |
| Shared / constitutional files | Still none touched. **Pending for `staging`:** `docs/ux-ui/design.md` screen inventory still lists `superadmin/marloInstitutions.ftl` (now deleted) — add to the TRD § 8.2 / UX items at archive |
| New risks | R-7 (a future unit without administrators or with the admin area off has no review screen), R-8 (forks: check administrators **and** the `menu-admin.ftl` `[#else]`-branch dependency before this reaches them) |
| Advisories | § 7 A1 (menu branch) now also bears on R-8; A3 / A4 and the carried list unchanged; T10 / T11 advisories in `execution.md` |

**Archive readiness after the addendum:** unchanged in kind — **only the owner's HITL confirmation of the T08 and T11 screenshots blocks `/akili-archive`.** Code side: clean compile, 1,488 tests green, every remaining requirement covered.

**HITL update (2026-11-30):** remediation item 1 closed — the owner delegated the screenshot review to the Leader ("revisa tú mismo las capturas"); T08 / T11 screenshots reviewed, D8 PASS for the post-T10 state, cosmetic notes in `execution.md` § HITL screenshot review. T08 and T11 are `[x]`; the Definition of Done is complete except "Merged to `staging`". **The spec is archive-ready.**

## 14. Addendum — after T12, T13 and T13b (2026-11-30)

| Item | Result |
|---|---|
| T12 — live re-check of decisions and alerts after T09 / T10 | Steps 1–2 and the partner alert PASS; office-alert step FAIL (probe parameter) → redone in T13b. `[x]` |
| T13 — misleading global toast on the admin review screen (UI-002 / UI-004) | Fixed with an opt-in switch in `generalMessages.ftl` set only by the admin shell; other pages unchanged. Reviewer PASS (full); 1,491 tests green |
| T13b — live red / green and office-alert redo | Reviewer PASS; toast gone, duplicate name escaped, stored XSS not reproduced on this path; office alert To administrators / CC support / admin link with a non-empty country |
| Shared / constitutional files | Still none touched; pending items for `staging` unchanged (TRD § 8.2, UX inventory) |
| New follow-ups (not in scope) | Site-wide `generalMessages.ftl` `escape="false"` (bugfix spec); `RequestCountryOfficeAction` succeeds and alerts with no country |

**Archive readiness:** all tasks T01–T13b `[x]`; code side clean compile, 1,491 tests green, every requirement covered. **The spec is archive-ready**; nothing is pushed.
