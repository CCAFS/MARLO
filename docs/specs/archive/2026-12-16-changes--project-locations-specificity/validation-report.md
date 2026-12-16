# Validation Report — Projects Locations section per Global Unit

**Verdict: PASS. No FAIL.** Every requirement and acceptance clause has code evidence and a test or a recorded manual
check. The build is clean, the full suite is green, and Checkstyle adds nothing against staging. Of the 11 warnings
found, the owner chose to fix R1 and sync R3–R10 (done 2026-12-16, see §11); R2 (AC-2's submit half) is now proved
at the menu decision by two render tests (only an optional live click-through stays with the owner), and R11 goes to a
separate ticket. **Archive readiness: ready.**

## 1. Document Control

| Field | Value |
|---|---|
| Spec Path | `changes/project-locations-specificity` |
| Spec ID | CHG-LOCSPEC-001 |
| Commit validated | `a6fb513bed` on `feature/project-locations-specificity`; base `a07604d367` (staging) |
| Date | 2026-12-16 |
| Validator | Leader (opus) for build, files and tasks. An independent auditor (`akili-reviewer`, opus, fresh context, read-only) for coverage, design and figures. The Implementer was sonnet, so author ≠ auditor holds |
| Skills | `marlo-verify` (gates). Skill Map stack skills: `error-handling-patterns` is not needed, since no validator or interceptor flow changed beyond early returns. No UI design review: no visual change |

## 2. Summary

| Check | Result |
|---|---|
| Task completion | PASS — T01–T04 `[x]`, each with Reviewer PASS and quoted reds in `execution.md` |
| File existence | PASS — every file in design §3 exists |
| Build integrity | PASS — clean compile, full suite green, Checkstyle delta 0 |
| Requirement coverage | PASS — FN-003 edge case fixed (R1); AC-2 submit half proved by render tests (R2) |
| Code quality | PASS — 4R advisories only |
| Design conformance | PASS — 4 stale-document WARNs synced (R3–R5, R10) |
| Cross-document figures | PASS — 5 WARNs synced (R6–R9) |
| Constitution impact | PASS — no module created or reshaped; domain docs updated |

## 3. Task Completion

| Task | Status | Evidence | Result |
|---|---|---|---|
| T01 Foundation | `[x]` | Two Reviewer PASS; migration double run on a throwaway DB; 9 tests | PASS |
| T02 Missing fields + Open for Project Leaders | `[x]` | Reviewer PASS; 4 falsifier reds; tripwire decision recorded | PASS |
| T03 Direct access | `[x]` | Reviewer PASS; 3 falsifier reds | PASS |
| T04 Menu, docs, manual acceptance | `[x]` | Reviewer PASS; render test; manual table, AC-2 submit half handed off | PASS |
| Pre-flight: AC-7 baseline (`tasks.md` §2) | `[ ]` in `tasks.md` | Baseline taken and recorded (`execution.md` → Pre-flight) | WARN — checkbox not ticked |

## 4. File Existence

| Design §3 file | Present |
|---|---|
| `marlo-web/.../action/BaseAction.java` | yes (+30) |
| `marlo-web/.../action/json/project/ValidateProjectSectionAction.java` | yes (+8) |
| `marlo-web/.../action/json/project/ProjectLeaderEditAction.java` | yes (switch moved to `validateSection`) |
| `marlo-web/.../action/projects/ProjectLocationAction.java` | yes (+16) |
| `APConstants.java` in `marlo-data` and `marlo-web` | yes (+2 each) |
| `V2_6_0_20261216_0834__CreateProjectLocationsSectionHiddenSpecificity.sql` | yes |
| `menu-projects.ftl` | yes (+1/−1) |
| `docs/specs/domain/projects/agent-context.md`, `requirements.md` | yes |

No unexpected production file changed.

## 5. Build Integrity

| Gate | Command | Result |
|---|---|---|
| Clean compile | wipe target dirs, then `mvn -o -pl marlo-data,marlo-web -am test-compile -DskipTests` | exit 0; compiled 2,429 (marlo-data), 1,073 (marlo-web), 186 (tests) — no stale classes |
| Checkstyle vs staging | checkstyle 8.18 per file, at `a07604d367` and in the tree | 12 Java files, delta 0 (BaseAction 9→9, ValidateProjectSectionAction 1→1, ProjectLocationAction 1→1, the rest 0) |
| Full suite | `mvn -o -pl marlo-web -am test` (`/akili-test`, same tree) | 1,774 run, 0 failures, 0 errors, 6 skipped |
| FreeMarker parse | `MenuProjectsLocationsRenderTest` loads the real template | PASS |
| i18n | no `.properties` change | n/a |
| Boot smoke | T04 ran the app locally per `docs/infrastructure.md` §6.1 | PASS (Flyway applied the migration; app served) |

## 6. Requirement Coverage

Primary evidence is the clause matrix in `test-report.md` §7, cross-checked against `requirements.md` by the auditor.

| Requirement | Result | Note |
|---|---|---|
| FN-001, AC-1 (incl. BUT), FN-005, AC-5 | PASS | Resolver and section-status branch; BA tests |
| FN-002, AC-2 (menu, completeness) | PASS | Render test; manual 8 → 7 sections |
| AC-2 "AND an otherwise-complete project can be submitted" | PASS | Two render tests of the real menu (Submit shown with the flag on and Locations never filled; hidden with the flag off), falsifier red; `ProjectSubmissionAction.execute()` has no completeness check. Live click-through optional (owner) |
| FN-003, AC-3 | PASS (was WARN; fixed by R1) | The guard compares `sectionName` case-sensitively, while `validSection` ignores case. A hand-crafted `sectionName=Locations` runs the validator and writes a `locations` status, against "MUST NOT write a `locations` section status". The UI sends lowercase only, and G2 ignores stored rows, so the user-visible impact is nil. A one-line `equalsIgnoreCase` (or `ProjectSectionStatusEnum.value(...) == LOCATIONS`) closes it |
| FN-004, AC-4 (incl. BUT) | PASS | Per-section and through `execute()` |
| SEC-001, AC-6 (incl. AND IT MUST) | PASS | Both guards; single route; manual GET and POST refused |
| DA-001, DA-002, AC-7, AC-8 | PASS | Migration seeds no `custom_parameters`; checksums identical to baseline; toggle checked |
| NF-001, NF-002, NF-003, AC-9 | PASS | Flag-off halves; unit-switch unit test and manual row |

No `PRODUCT_BUG` was recorded.

## 7. Linting & Code Quality

Checkstyle delta 0 (§5); GPL headers on all 6 new test files; English only; no new user-facing string.

**4R advisory findings (not spec violations):**

- Reliability: the resolver runs twice per Locations request (`validate()` and `execute()`) and twice per menu render
  when shown. Correct; cache per action if more gates appear.
- Resilience: the resolver's catch logs at `debug`, so a lasting lookup failure is invisible at default levels; it
  fails safe to "shown". Consider `warn`.
- Risk (pre-existing, out of scope): the Superadmin Parameters screen binds values by list position and saves every
  unit in one post; positions shift once a parameter gets its first row. It flipped `local_pdf_report_engine_active`
  during the T04 check (restored). Admins will enable this flag on that screen: worth its own ticket.
- Risk: `ProjectLocationAction.prepare()` runs before the guards. Nothing persists today; keep the hidden branch free
  of `@Transactional` calls.
- Reliability: no test fails if the `validateSection(...)` call is removed from `ProjectLeaderEditAction.execute()`;
  the gap tests F2/F2b cover the loop's guard behaviour partly.
- Readability: `getProjectSectionStatus` computes `ProjectSectionStatusEnum.value(section.toUpperCase())` three times.

## 8. Design Conformance

| Item | Result | Evidence / note |
|---|---|---|
| G1–G5, DD-1..DD-5 | PASS | Built as designed; DD-3 check before the "not in phase" return; DD-5 move verbatim |
| "403" wording | WARN | `design.md` §2 (G5), §5 and `agent-context.md` say 403. The global `403` result renders "Permission denied!" with HTTP 200 (`execution.md` T04 table). The AC's "not-authorized" is met; the docs over-claim a status code |
| DD-1 cost claim | WARN | `design.md` DD-1 says the menu calls the resolver once per render; with the section shown it is called twice (`show` and `getProjectSectionStatus`) |
| Premise Ledger | WARN | `design.md` §12 count line still says 2 UNVERIFIED; P-4 and P-13 rows still read UNVERIFIED and §14 lists P-4 as open. Settlements are in `execution.md` (P-13 at T01, P-4 and P-16 at T04) but not synced into the ledger |
| Proposal alignment | PASS | No Activities change; no seeded `custom_parameters`; no `crp` in new identifiers |
| Cross-document figures | WARN ×4 | `tasks.md` closing line still says "about 60 production and 300–380 test"; total test LOC (~1,108 incl. the gap test) is stated nowhere. `execution.md` budget header names only the T02 amendment and still reads "over by ~150 (tripwire)", though `design.md` §13 records the accepted ~840. `tasks.md` Definition of Done boxes are open (only "Status Done after merge" should stay open). `test-report.md` §7 cites `BA#aHiddenSectionIsComplete…` for "completeness drops Locations"; the count drop is proved by the MENU test and the manual 8 → 7 |

## 9. Test Evidence Summary

`test-report.md`: PASS. 1 suite, 1 Tester (opus). 26 spec tests + 6 consumer tests = 32 green; 5 new gap tests with
executed falsifiers; full suite 1,774 / 0 / 0 / 6 skipped. Accepted gaps: AC-2 submit half (handed off), AC-7 and
AC-8 toggle (manual only), indirect proof of "nothing written".

## 10. Agent Guide / Constitution Impact

No `## Constitution Impact` block in `execution.md`: no module was created or reshaped. `docs/specs/domain/projects/`
was updated in T04. The `agent-context.md` note needs the 403 wording fixed, and should name both completeness gates
(`getProjectSectionStatus` and "Check for missing fields"). A CodeGraph re-index is recommended at archive.

## 11. Remediation

| # | Finding | Kind | Suggested action | Status (2026-12-16) |
|---|---|---|---|---|
| R1 | FN-003 case-sensitive guard | Behaviour (edge case) | One-line case-insensitive comparison in `ValidateProjectSectionAction`, plus a test for `sectionName=Locations` | Fixed: case-insensitive guard + test, Reviewer PASS (`execution.md` → R1) |
| R2 | AC-2 submit half | Acceptance | Prove the submit decision; live click-through optional | Proved by render tests (2026-12-16); live click-through optional (owner) |
| R3 | 403 vs HTTP 200 wording | Docs | Amend `design.md` §2/§5 and `agent-context.md` to "not-authorized page (global `403` result)" | Synced |
| R4 | DD-1 call count | Docs | Amend DD-1 to "once or twice per render" | Synced |
| R5 | Premise Ledger stale | Docs | Sync P-4, P-13, P-16 settlements and the count line into §12; close P-4 in §14 | Synced (17 verified, 0 UNVERIFIED) |
| R6 | `tasks.md` LOC line | Docs | Update to the accepted actuals | Synced |
| R7 | `execution.md` budget header | Docs | Name the T04 acceptance (~90 / ~840) and clear "tripwire" | Synced |
| R8 | `tasks.md` checkboxes | Docs | Tick the pre-flight baseline and the met DoD boxes | Synced (only "Status Done after merge" stays open) |
| R9 | `test-report.md` citation | Docs | Cite MENU + manual for the count drop | Synced |
| R10 | `agent-context.md` note | Docs | Name both completeness gates | Synced |
| R11 | Parameters screen positional binding | Out of scope | Separate ticket (pre-existing) | Out of scope — separate ticket |

R3–R10 are documentation corrections and need the correction-closure sweep when applied.

## 12. Archive Readiness Recommendation

**Ready.** No FAIL remains. R1 is fixed, R3–R10 are synced (correction closure: forward grep for the superseded
values and backward grep over the spec folder and `docs/specs/domain/projects/` — the only remaining hits are the
amendment notes and the original plan text, which stays true). R2 is proved at the menu decision (live click-through optional) and R11 goes to a
separate ticket. The full suite was green at `a6fb513bed`; after R1 and the R2 follow-up the spec and consumer tests
(35) were re-run green.

Next command once accepted: `/akili-archive changes/project-locations-specificity`
