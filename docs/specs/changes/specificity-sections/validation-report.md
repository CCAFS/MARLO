# Validation Report — Specificity Sections Catalog

## Document Control

| Field | Value |
|---|---|
| Spec ID | CHG-SPECSECT-001 |
| Spec path | `changes/specificity-sections` |
| Validated at | `fdf27d8900` (branch `feature/specificity-previews`). Code and tests are identical to `50f16b208f`, where the build below ran; only `docs/` changed since |
| Date | 2026-12-16 |
| Validator | Claude Code session, `opus` (T3). The code was written by the `akili-implementer` (`sonnet`), so author ≠ auditor holds |
| Later specs on the same code | CHG-SUPREDES-001 (`superadmin-redesign-components`), CHG-SPECSIMP-001 (`specificity-tab-simplify`) and CHG-SPECVIEW-001 (`specificity-preview-viewer`), all archived. Each records what it superseded in its own documents |

## Summary

**Verdict: PASS with 5 WARN, 0 FAIL.** R1–R4 fixed and R5 accepted by the user on 2026-12-16. The catalog, the migrations, the audit, the security guard and the gate are in
place at HEAD, and their tests are green. Every WARN concerns documentation or an accepted check. No code change is
needed.

| Area | Result |
|---|---|
| Tasks | PASS: 12/12 `[x]`, each closed on a Reviewer PASS; the T12 PRODUCT_BUG was fixed in `d8bb4de9e5`, and the owner approved T12 at the HITL pause |
| Files | PASS |
| Build | PASS: clean compile 2442 / 1080 / 184 files; 1867 tests, 2 errors in `OtpMailSenderTest`, which is outside this spec and flaky (3/3 green in isolation; CHG-SUPREDES-001 F-5) |
| Migrations | PASS: unedited since their own commits, idempotent, no numeric ids, no `global_unit_id` |
| Requirements | PASS; several clauses were later superseded and are not yet recorded here (R1) |
| Design review | Source scan exit 0; first visit `Unevaluated` (R5) |

## Task Completion

| Task | Status | Evidence |
|---|---|---|
| T01 Schema, entities, DAOs | PASS | `execution.md` T01 |
| T02 Seed + backfill | PASS (attempt 2, plus a consumer follow-up) | T02 entries |
| T03 Metadata without area | PASS | T03 |
| T04 Managers and history | PASS | T04 |
| T05 Sections action, validator, menu | PASS | T05 |
| T06 Sections screen view | PASS (after a Pivot: P-21 refuted, auto-escaping exists) | Pivot Record T06, T06 |
| T07 DB grouping and reassignment | PASS (attempt 3) | T07 |
| T08 Filter bar markup | PASS | T08 |
| T09 Filter logic and URL fragment | PASS (attempt 2) | T09 |
| T10 Gate rewrite | PASS (attempt 2) | T10 |
| T11 Docs and supersession sweep | PASS | T11, staging items 1–3 |
| T12 Live verification (HITL) | PASS | `probes/t12-live-verification.md`; reviewer rounds 25 FAIL → 26 PASS; owner approval quoted |

Budget: LOC +5,667 of ≈ 6,000; review rounds 26 against 18–24, with the overrun to ~26 accepted by the owner.

## File Existence

| Area | At HEAD |
|---|---|
| Migrations | `V2_6_0_20261215_1502__CreateParameterSections.sql` (one commit, `4e8ebdc5bf`), `V2_6_0_20261215_1512__SeedParameterSections.sql` (one commit, `a0f4309eb3`) |
| Action / routing | `SpecificitySectionsAction` on `superAdminStack` (`struts-superadmin.xml:113–115`); guard `canAccessSuperAdmin() && isWriteAllowed` at `SpecificitySectionsAction.java:102`, and in `CrpParametersAction.java:250,301` |
| Managers / validation | `ParameterSectionManagerImpl` (with `blankToNull`), `SpecificitySectionValidator` |
| Views | `specificitySections.ftl`; section grouping and reassignment in `marloParameters.ftl` |
| Tests | `SpecificityMigrationGateTest` 25/0, `SpecificityMigrationScannerTest` 43/0, `ParameterSectionManagerImplTest` 12/0, `SpecificitySectionValidatorTest` 17/0, `SpecificitySectionsActionTest` 4/0, `SpecificitySectionsTemplateParseTest` 8/0, `CrpParametersActionSectionTest`, `CrpParametersActionPostOnlyTest` |

## Build Integrity

| Gate | Result |
|---|---|
| Clean compile + `-am` tests (run at `50f16b208f` for CHG-SUPREDES-001; same code) | Compiling 2442 / 1080 / 184; `Tests run: 1867, Failures: 0, Errors: 2, Skipped: 6`. The 2 errors are `OtpMailSenderTest` (`ConcurrentModificationException at OtpMailSenderTest.deliveryLines:359`), green 3/3 in isolation, outside this spec |
| Checkstyle | Not re-run: T12 fix recorded delta 0, and no Java of this spec has changed since except by later specs, which ran their own gates |
| Cache-bust | `ok` on `specificitySections.ftl` and `marloParameters.ftl` for `superadmin.css` and both JS files (run during CHG-SUPREDES-001 validation at the same code) |
| Detector source scan | `impeccable detect --json` on both FTLs, `superadmin.css` and both JS files → exit 0, `[]` |

## Requirement Coverage

| Requirement | Evidence | Result |
|---|---|---|
| FN-001 … FN-007 (catalog, grouping, *Other*, create / rename / reorder / deactivate, no delete, code read-only) | T12 AC-001, AC-003 (5 refusals, nothing persisted); manager and validator tests | PASS |
| FN-008 … FN-010 (reassignment across blocks, with or without a value change) | T12 AC-004 (3 rows moved, 1 `KEY_REASSIGNED`, 0 `custom_parameters` lines changed of 1,738); `CrpParametersActionSectionTest`. The control is now the pencil editor (CHG-SPECSIMP-001), validated there | PASS |
| FN-011, FN-014 … FN-016 | T12 AC-006 (14/14), sticky bar at 1366 and 1024; the section chips, switch and search worked live at HEAD during CHG-SUPREDES-001 validation | PASS |
| FN-012, FN-013, FN-017 (effect parts) | Removed by CHG-SPECSIMP-001 (its *Supersedes* row) | Superseded — WARN (R1) |
| FN-003 "chips, preview" in the row content | Effect chips removed by CHG-SPECSIMP-001 | Superseded — WARN (R1) |
| DA-001 … DA-006 | Migrations reviewed above; AC-002 (three databases, second run changes nothing); AC-005 save parity; validator tests | PASS |
| MIG-001 | Section by code, never by id: still enforced. "Fail when the section is missing" relaxed by CHG-SPECSIMP-001 | PASS in part; superseded part — WARN (R1) |
| MIG-002, MIG-003, MIG-005 | `SpecificityMigrationGateTest` 25/0 | PASS |
| MIG-004 | Removed with the JSON by CHG-SPECSIMP-001 | Superseded — WARN (R1) |
| SEC-001 | `superAdminStack` + action guards; T12 non-admin session: *Permission denied* on both screens and both saves, nothing persisted; `CrpParametersActionPostOnlyTest` | PASS |
| SEC-002 | No `?no_esc` / `noautoesc` / `output_format` in either FTL; T12 XSS probe rendered as text | PASS |
| OPS-001, OPS-002 | `parameter_section_history`; T12 history probe; the NULL-vs-"" fix stops phantom description rows | PASS |
| OPS-003 | `agent-context.md` updated (T11; later corrected by SPECSIMP and SPECVIEW); `AGENTS.md` and TRD recorded as staging items 1–3 | PASS |
| UI-001, UI-002, UI-004 | T12 AC-011; i18n keys | PASS |
| UI-003 "Settings and Roles render as on `staging`" and the matching AC-012 clause | Replaced by CHG-SUPREDES-001 UI-004 (owner amendment: the whole screen restyled) | Superseded — WARN (R1) |
| NF-001 | One `parameterSectionManager.findAll()` in `CrpParametersAction.java:203`; T12 cold load: exactly 1 `from parameter_sections` | PASS |
| NF-002 | `hasSpecificities` path untouched (T12 AC-012) | PASS |

## Linting & Code Quality (4R, advisory)

| Lens | Note |
|---|---|
| Reliability | `blankToNull` uses `trim()`, which does not strip U+00A0; a description of only non-breaking spaces would be stored (T12 Reviewer advisory) |
| Resilience | `global.js:128` throws on a URL hash that is not a valid selector, on any page (recorded at T09; outside this spec) |
| Risk | The *PTF Parameters* form binds rows by position (peer R11); carried to and documented by CHG-SPECSIMP-001 |
| Carried | The stale `CrpParametersAction:239` log text listed in the Summary no longer exists: CHG-SPECSIMP-001 removed the metadata code |

## Design Conformance

| Check | Result |
|---|---|
| Skill source / engine | `vendored (4.11.0)`; engine `ready` (0.1.18) |
| Source scan | exit 0 (see Build Integrity) |
| URL scan and first visit | `Unevaluated`; login-only Operate screens; the owner reviewed both live at T12 HITL (R5) |
| DD-5 | The decision stands. Its rejected-alternative reason says that with row-bound fields "the last one wins". The T07 falsifier observed instead that the row-bound section is discarded, because `save()` replaces each posted `Parameter` with the one read by id (`CrpParametersAction.java:321`). The owner asked to correct the reason at archive (R2) |
| Cross-document | `requirements.md` and `tasks.md` headers read `Status: Draft`, while the requirements Document Control and `design.md` read *Approved* (R3). The `execution.md` Summary still lists the visual-alignment follow-up (delivered as CHG-SUPREDES-001) and the stale log text (removed by CHG-SPECSIMP-001) as open (R4) |
| Judgment | `judgment.md`: APPROVED after two scoped re-judgments |

## Test Evidence Summary

There is no `test-report.md`: `/akili-test` was not run, and T12 was the verification task. Automated coverage is
the gate, scanner, manager, validator, action and template tests listed above. Live evidence is in
`probes/t12-live-verification.md`, `t12-history.tsv`, `before-groups.tsv`, `parity-run*-after.tsv` and
`t09-filter-walkthrough.js`. The effect steps of the walkthrough are historical since CHG-SPECSIMP-001.

## Agent Guide / Constitution Impact

There are no `## Constitution Impact` blocks. The staging pending items 1–6 (TRD MO-1, `AGENTS.md` specificity
guide, the metadata-gate kaizen wording, `docs/ux-ui/design.md` §4.13 / §8.5 / §8.6) are recorded in `execution.md`.
They go into the kaizen entry at archive. Items 1–3 should now use CHG-SPECSIMP-001's wording: no JSON, and the
section is optional.

## Remediation

| # | Finding | Level | Action |
|---|---|---|---|
| R1 | Clauses later replaced and not recorded here. By CHG-SPECSIMP-001: FN-003 (effect chips), FN-012, FN-013 and FN-017 (effect parts), MIG-001 (missing section now allowed), MIG-004, AC-006 (*Validation* effect), AC-008 (a) and (e). By CHG-SUPREDES-001: UI-003 and the Settings / Roles clause of AC-012 | WARN → **Fixed** | Add one *Superseded later on this branch* row to the `requirements.md` Document Control; keep the original text |
| R2 | DD-5 rejected-alternative reason inexact | WARN → **Fixed** | Reword the reason in `design.md` to the observed behaviour (the row-bound value is discarded at `CrpParametersAction.java:321`, and blocks could disagree). The decision is unchanged |
| R3 | `Status: Draft` headers | WARN → **Fixed** | Set requirements and design to `Implemented (validated 2026-12-16)` and tasks to `Done (validated 2026-12-16)` |
| R4 | `execution.md` Summary lists two items as open that are closed | WARN → **Fixed** | Mark the visual-alignment follow-up as delivered by CHG-SUPREDES-001 and the stale log as removed by CHG-SPECSIMP-001 |
| R5 | URL scan and first visit not evaluated | WARN → **Accepted** (user, 2026-12-16) | Accept, as for the other specs on the branch, or do a manual fold check at QA |

## Archive Readiness Recommendation

Ready: R1–R4 are fixed in the spec documents and R5 is accepted. No code change was needed. Next: `/akili-archive changes/specificity-sections`.
