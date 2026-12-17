# Archive Summary — Specificity Sections Catalog (CHG-SPECSECT-001)

**Outcome:** delivered and validated (0 FAIL; R1–R4 fixed, R5 accepted). A specificity's section is now a database
catalog instead of the classpath JSON "area". Super Admins curate sections on a new *Specificity sections* screen and
move a specificity between sections from *PTF Parameters*, with an audit trail. The Specificities tab is grouped by
section and has a section filter bar. Several parts were later reshaped by CHG-SPECSIMP-001 and CHG-SUPREDES-001
(§7).

## 1. Document Control

| Field | Value |
|---|---|
| Original spec path | `docs/specs/changes/specificity-sections` |
| Archive date | 2026-12-16 |
| Archive path | `docs/specs/archive/2026-12-16-changes--specificity-sections/` |
| Branch | `feature/specificity-previews`, a spec branch. The apply-capable branch is `staging` |
| Depth / approval | Full; gated |
| Final status | Complete: 12/12 tasks; validation 0 FAIL, 5 WARN (4 fixed, 1 accepted) |

## 2. Requirements Delivered

| Group | Delivered | Evidence |
|---|---|---|
| Catalog (FN-001 … FN-007) | `parameter_sections` with code, name, description, order and active state; grouping by section with *Other* last; create, rename, reorder and deactivate; no delete; code read-only | T12 AC-001, AC-003; manager and validator tests |
| Reassignment (FN-008 … FN-010) | Per stored key, across every Global Unit block, with or without a value change | T12 AC-004; `CrpParametersActionSectionTest` |
| Filter bar (FN-011 … FN-017) | Section chips with counts, "Only enabled", search, summary with "Clear all", expand / collapse, sticky bar, URL fragment | T12 AC-006, AC-007 |
| Data (DA-001 … DA-006) | Two Flyway migrations, idempotent, no numeric ids; save parity | T12 AC-002, AC-005 |
| Gate (MIG-001 … MIG-005) | Section by code, no section `UPDATE` outside the seed, known and earlier-created codes | `SpecificityMigrationGateTest` 25/0 |
| Security, audit, UI, NF | Super Admin and POST only; HTML auto-escaping kept; `parameter_section_history`; i18n; one catalog query | T12 AC-009 … AC-012 |

## 3. Files Changed Summary

| Area | Files |
|---|---|
| Migrations | `V2_6_0_20261215_1502__CreateParameterSections.sql`, `V2_6_0_20261215_1512__SeedParameterSections.sql` |
| Data layer | `ParameterSection`, `ParameterSectionHistory` entities, mappings and DAOs; `ParameterSectionManagerImpl` |
| Web | `SpecificitySectionsAction`, `SpecificitySectionValidator`, `CrpParametersAction` (grouping, reassignment, guards), `struts-superadmin.xml`, menu |
| Views / assets | `specificitySections.ftl`, `marloParameters.ftl`, `specificitySections.js`, `marloParameters.js`, `superadmin.css` |
| Resources | `global.properties` |
| Tests | gate, scanner, manager, validator, action and template tests (listed in `validation-report.md`) |
| Docs | `docs/specs/domain/parameters/agent-context.md` |

About +5,667 LOC. Commits from `32ecfac691` (proposal) through `d8bb4de9e5` (T12 fix) and `47cd8c06fa` (validation).
None pushed.

## 4. Test Evidence Summary

- Automated: at `50f16b208f` (same code as HEAD), a clean compile of 2442 / 1080 / 184 files and 1867 tests, with
  the 2 `OtpMailSenderTest` errors outside this spec (flaky, green 3/3 alone). All of this spec's suites were green.
- Live: T12 on `zz_specprev` (`probes/t12-live-verification.md` and the TSV probes); one PRODUCT_BUG was found and
  fixed; the owner approved both screens.
- No `test-report.md`: `/akili-test` was not run, and T12 was the verification task.

## 5. Validation Summary

| Finding | Result |
|---|---|
| R1: clauses later replaced by CHG-SPECSIMP-001 and CHG-SUPREDES-001 not recorded | WARN → fixed |
| R2: DD-5 rejected-alternative reason inexact | WARN → fixed |
| R3: `Draft` status headers | WARN → fixed |
| R4: `execution.md` summary listed closed items as open | WARN → fixed |
| R5: URL scan and first visit not evaluated | WARN → accepted |

## 6. Accepted Warnings Or Follow-Ups

- `global.js:128` throws on a URL hash that is not a valid selector, on any page (outside this spec).
- `blankToNull` uses `trim()`, which does not strip U+00A0.
- The position-bound *PTF Parameters* form (peer R11) is documented by CHG-SPECSIMP-001.
- Cleanup of `zz_specprev` (including `zz_parity_cp_start`) and the worktree after the merge.
- Staging items 1–6 (TRD MO-1, `AGENTS.md`, `docs/ux-ui/design.md`): moved to the kaizen entry as pending items.

## 7. Historical Notes

- Later on the branch: CHG-SPECSIMP-001 removed effects and the JSON (FN-012, FN-013 and FN-017 effect parts,
  MIG-004), made the section optional in new migrations (MIG-001 in part) and turned the reassignment select into
  a pencil editor. CHG-SUPREDES-001 restyled the whole *PTF Parameters* screen (UI-003). Recorded in
  `requirements.md` at validation.
- Pivot at T06: the premise "no automatic escaping" (P-21) was refuted, because Struts 6.8 turns FreeMarker HTML
  auto-escaping on. SEC-002 was rewritten to "never opt out", with a template test.
- T12 PRODUCT_BUG: the seed stored NULL descriptions and the form posts "", so the first save audited 12 changes
  nobody made. Fixed by normalizing blank to NULL before compare and store.
- The T07 binding falsifier observed a lost reassignment rather than "last block wins"; the DD-5 reason was
  corrected at validation.
- Constitution sync: no module created or moved, and no ADR overturned. TRD MO-1, `AGENTS.md` and
  `docs/ux-ui/design.md` are stale, recorded as pending items (spec branch). CodeGraph re-index recommended (new
  entities, DAOs, managers and action).

## 8. Diagrams

None. The spec has no `diagrams/` folder.
