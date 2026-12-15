# Validation Report — Specificity Previews (CHG-SPECPREV-001)

## 1. Document Control

| Field | Value |
|---|---|
| Spec path | `docs/specs/changes/specificity-previews` |
| Branch / HEAD | `feature/specificity-previews` @ `dd174cb112`, compared with `origin/staging` |
| Date | 2026-12-15 |
| Validator | Leader session (Opus, T3). The implementing worker was Sonnet, so author ≠ auditor holds. The Leader orchestrated execution, which this report states openly |
| Inputs | `proposal.md`, `requirements.md`, `design.md`, `tasks.md`, `execution.md`, `probes/*`. No `test-report.md` exists (`/akili-test` was not run) |

## 2. Summary

**Verdict: PASS with accepted WARNs. There are no FAIL findings. R1 was fixed during validation; R2 and R3 were accepted by Kenji Tanaka on 2026-12-15, R3 deferred to the dev check (see §11). Archive-ready.**

| Area | Result |
|---|---|
| Tasks (7/7 `[x]` with evidence) | PASS |
| Build gates: compile, Checkstyle, full suite, i18n, cache-bust, FTL parse | PASS |
| Requirement coverage (22 requirements, AC-001 to AC-010) | PASS on 20 (CT-001 after R1) · WARN on 2, accepted (AC-009 / SEC-002, UI-002 partial) |
| Design conformance | PASS, with two recorded execute-time amendments |
| Design review (Impeccable) | WARN, accepted: URL scan and first-visit pass `Unevaluated` because the dev server is stopped; deferred to dev |

## 3. Task Completion

| Task | Status | Evidence in `execution.md` | Result |
|---|---|---|---|
| Pre-flight AC-005 baseline | `[x]` | `probes/baseline-save.md`, `baseline-names.txt` | PASS |
| T01 Metadata loader + test | `[x]` | PASS attempt 1; three falsifier reds quoted | PASS |
| T02 Action getters | `[x]` | PASS attempt 2 | PASS |
| T03 FTL grouping, chips, preview markup | `[x]` | PASS; live name-list equals baseline (1744); falsifier 2720 diff lines | PASS |
| T04 JS filters, counts, toggles | `[x]` | PASS; AC-002/003 walkthrough, two live falsifier reds | PASS |
| T05 Scoped CSS | `[x]` | PASS attempt 2 (token FAIL fixed) | PASS |
| T06 Content: 85 keys, 4 previews | `[x]` | PASS attempt 2 (sign-off note FAIL fixed) | PASS |
| T07 Parity, degraded mode, docs | `[x]` | PASS; falsifier 86 soft-deletes | PASS |
| §9 Definition of Done | unchecked | Its boxes are ticked at the merge into `staging`, together with the Status rows | WARN (expected at this stage) |

## 4. File Existence

| Design §2 file | Expected | Found |
|---|---|---|
| `utils/specificity/SpecificityMetadata.java` | new | yes |
| `utils/specificity/SpecificityMetadataLoader.java` | new | yes |
| `action/superadmin/CrpParametersAction.java` | modified | yes |
| `resources/specificities/specificity-metadata.json` | new | yes (87 keys after R1) |
| `views/superadmin/marloParameters.ftl` | modified | yes |
| `global/js/superadmin/marloParameters.js` | modified | yes |
| `global/css/superadmin/superadmin.css` | modified | yes |
| `global/images/specificities/*.png` | new | 8 files, 4 pairs |
| `global.properties` | modified | yes |
| `SpecificityMetadataTest`, `MarloParametersTemplateParseTest` | new | yes |
| `docs/specs/domain/parameters/agent-context.md` | modified | yes |
| `marlo-web/pom.xml` | **must be unchanged** | unchanged against `origin/staging`; the temporary ports were reverted and `skip-worktree` cleared |

No unexpected file appears in `git diff --name-only origin/staging...HEAD`.

## 5. Build Integrity

| Gate | Command | Result |
|---|---|---|
| Clean compile | classes wiped, then `mvn -o -pl marlo-data,marlo-web -am test-compile -DskipTests` | exit 0. Compiled 2434 + 1079 + 172 test files, so this was a full recompile. **PASS** |
| Checkstyle 8.18 | `checkstyle.sh` on the 3 Java files and 2 test files; `CrpParametersAction` at `origin/staging` = 0 | 0 violations; delta 0. **PASS** |
| Java hygiene | `java-hygiene-check.sh` on the 3 Java files | ok ×3. **PASS** |
| Unit tests | `mvn -q -o -pl marlo-web -am test` | `Tests run: 1722, Failures: 0, Errors: 0, Skipped: 6`. **PASS** |
| FTL parse | `MarloParametersTemplateParseTest` (inside the suite) | 4/4. **PASS** |
| i18n | 31 added `global.properties` lines against `origin/staging`, read by hand: no single `'`, no `{` other than an argument | **PASS** |
| Cache-bust | FTL `marloParameters.js?20261214` (JS edited 2026-12-14), `superadmin.css?20261215` (CSS edited 2026-12-15); staging carried `?20260827` for both | **PASS** |
| Environment boot | 8081 instance from this worktree, used through T03–T07. It is stopped now and cannot restart without the port edit in `pom.xml`, which the user asked to avoid | Not re-run; T07 is the last boot evidence |

## 6. Requirement Coverage

Scenario- and clause-level ownership. The evidence cited is in `execution.md` unless stated otherwise.

| ID | Clause / scenario | Owner | Evidence | Result |
|---|---|---|---|---|
| FN-001 / FN-002 / FN-003 (AC-001) | Groups in fixed order, *Other* last, `visible / total`, initially expanded, an unknown key goes to *Other* | T03, T01 | T03 live render; T06 live: 13 groups, Other last, "3 of 3"; T01 case I (unknown area → Other) | PASS |
| FN-004 / FN-005 (AC-002) | Login + `otp` AND, counts, empty headings hidden, clear restores | T04 | T04 walkthrough: 3 → 2 rows, "2 of 3", 87 restored; OR-mutation falsifier red | PASS |
| FN-005 (AC-003, amended 2026-12-14) | Only-enabled follows the live value | T04 | T04 walkthrough: "43 of 82"; the amendment was approved and recorded | PASS |
| FN-006 (AC-004) | Preview opens with OFF/ON + "Appears in", closes again; no control without images | T03, T04, T06 | T04: open, close and `aria-expanded`; T06 live: 4 controls, 8 images, 4 "Appears in" texts | PASS |
| DA-002 (AC-005) | Same diff as baseline; **BUT** no soft delete of hidden or collapsed rows; **AND IT MUST** repeat with a second block | T07 | 1 updated row ×2 runs, 0 inserted, 0 soft-deleted, 0 `is_active` flips; second block run; falsifier 86 | PASS |
| FN-007 (AC-006) | Missing or invalid JSON: renders, all *Other*, one error, Save works | T01, T07 | Both states live; `SpecificityMetadataLoader.java:84` | PASS |
| FN-008 (AC-007) | Stored-key lookup | T01, T07 | case J; live `system_has_contact_point` with its chip | PASS |
| OPS-001 (AC-008) | Each of the four defects fails naming the key | T01, T06 | cases B, C (area/effect), D (lone image), E (image with no entry), F (missing i18n label); real-file reds `notAnArea` and the removed image | PASS |
| UI-003 / SEC-002 (AC-009) | Settings and Roles unchanged; non-super-admin gets `NOT_AUTHORIZED` | T03, T04, T07 | Code-level: FTL branch untouched, `superAdminStack` (`struts-superadmin.xml:103`), `CrpParametersAction.java:208`; search parity on Settings and Roles (T04); row counts 10 and 12 (T07). **No live non-super-admin request and no HTML diff against a staging render** | WARN (accepted, R2) |
| SEC-001 / NF-002 / UI-004 (AC-010) | Every image: no personal data, ≤ 200 KB, cropped | T06 | Reviewer opened all 8; largest 108,736 B; widths ≥ 600 px | PASS |
| UI-001 | All visible text i18n-keyed | T01, T03, T06 | `marloParameters.area/effect/filter/preview/appearsIn.*` keys | PASS |
| UI-002 | Keyboard and `aria-expanded`; chips readable without colour | T03–T05 | T04 keyboard check; T05 contrast 6.98:1 with a text label and border. Screen-reader pass not run | WARN (partial) |
| NF-001 | No extra DB queries | T02 | T02 review: metadata comes from a classpath resource, no DAO call | PASS |
| DA-001 | No schema change | all | No migration in the diff | PASS |
| OPS-002 | `agent-context.md` documents the file, naming, optional step and catalog | T06, T07 | Sections "Specificity Preview Images", "Specificity metadata notes", "Specificity metadata file…" | PASS |
| CT-001 | **Every specificity key** has an area | T06 | 85 keys = every `category = 2 AND format = 1` key. Two `category = 2` rows the Specificities tab renders, `project_website_year_value` (format 3) and `system_otp_excluded_email_domains` (format 4), had no entry and fell under *Other*; T06 had enumerated `format = 1` keys only. **Fixed in validation (R1):** `projects`/`screen` and `login`/`login` added. `comm -3` of the JSON keys against the 87 `category = 2` rows of the AICCRA global unit type on `zz_specprev` prints nothing; metadata + parse tests 17/17 | PASS (after R1) |
| CT-002 | ≥ `innovation_section_active` + the gate's choice | T06 | 4 previews, user-approved list, capture method recorded | PASS |

`AI Agent` row: absent, so no eval gate applies.

## 7. Linting & Code Quality

Spec violations: none.

**4R advisory findings**, carried from `execution.md` and new. None of them blocks archiving.

| Lens | Finding | Source |
|---|---|---|
| Reliability | The metadata test does not check that every key has an entry; CT-001 completeness rests on a one-off `comm` check. Decision D3 (an enforcement epic, option B) addresses it | T06 Reviewer, D3 |
| Reliability | The `modified_by` write on id 2330, seen only under the mutated JS, is unexplained. Probable cause: a hardcoded `getModifiedBy()` | T07 Reviewer |
| Reliability | `check()` skips image checks when the images directory is absent | T01 Reviewer |
| Resilience | The checker does not reject `other` listed in `areas` | T01 Reviewer |
| Readability | The "Appears in" colon is hardcoded (`marloParameters.ftl:254`); the T07 probe's run order and the "every request" wording in `agent-context.md` need a touch-up | T03, T07 Reviewers |
| Risk | Previews render at 247 px per image in the panel. The 1121-px dashboard crops are hard to read at that size | Leader live check, T06 |
| Risk | The timeline ON preview shows an empty grid with a fixed "Today" date | T06 Reviewer |
| Process | The T07 Implementer reported ~62 calls against the 60-call bound with no checkpoint; personas are UNMARKED (accepted 2026-12-14) | T07 |

### Design Review

| Item | Value |
|---|---|
| Skill source | `vendored (4.11.0, modified: 1 files: scripts/bin/darwin-arm64/impeccable)`. The one unlisted file is a locally placed engine binary, an environment finding. All 63 listed files hash-verify |
| Copy / Home / Other copies | `~/.claude/skills/impeccable` · `HOME` = the user's home · `/usr/local/bin/impeccable` (engine 0.1.18) |
| Engine state | `ready (location 2, engine 0.1.18)`; this differs from `scripts/VERSION` 0.1.30 |
| Page mode | Operate (`docs/ux-ui/design.md:315`) |
| Source scan | `detect --json` on `marloParameters.ftl`, `superadmin.css`, `marloParameters.js` → exit 0, 0 findings. Unverified whether engine 0.1.18 parses `.ftl` |
| URL scan (desktop 1280x800, mobile 390x844) | `Unevaluated (dev server stopped; restarting the worktree instance needs the temporary port edit in marlo-web/pom.xml, which the user asked to avoid)` |
| First-visit pass (1280x800, 390x844, 1366x768, 375x667) | `Unevaluated (dev server stopped)`. Partial manual evidence: T05 measured no document or filter-bar overflow at 1366 and 1024 CSS px. No fold or CTA hit-test was taken |
| Critique / audit | No separate `critique` run. T05 Reviewer and live measurements: tokens only (DD-10), chips with text plus border, no overflow at two widths, preview inside its cell |
| Waivers | none |
| **Design gate** | **WARN (unverified first visit; URL scan Unevaluated)**, accepted by Kenji Tanaka 2026-12-15, with the run deferred to dev together with P-6 |

## 8. Design Conformance

| Check | Result |
|---|---|
| Execute-time amendments | AC-003 (2026-12-14), §17 budget twice (2026-12-14, 2026-12-15), §3 `oicrs` area (2026-12-15). All were user-approved, recorded in the spec and audited by the next Reviewer |
| D1: codes in JSON, text in `global.properties`, action reads once | Matches |
| D2: `agent-context.md` only, no `AGENTS.md` or TRD edit | Matches: neither file is in the diff |
| D3: enforcement deferred | Recorded in `execution.md` as a pending item for `/akili-archive` |
| Proposal intent and Visual Reference | Grouping, chips, search and filters, OFF/ON preview, all as in the mockup; no DB change; non-goals respected |
| Cross-document figures | `requirements.md`/`proposal.md` state "83–87 distinct `category = 2` keys depending on the copy"; the JSON now holds all 87 keys the tab renders on `zz_specprev` (85 `format = 1` + 2 others, R1). The figures agree |
| Budget | 7/7 tasks · prod 959 (~1000) · test 366 (~450) · docs 56 (~60) · review rounds 10/11. Within the revised budget |

## 9. Test Evidence Summary

| Kind | Evidence |
|---|---|
| Automated | `SpecificityMetadataTest` (13), `MarloParametersTemplateParseTest` (4); full suite 1722 / 0 failures |
| Falsifiers observed red | Pair rule, stored-key relabel, loader rethrow (T01); FTL parse; name-list index (T03); OR-filter and `.remove()` (T04); unknown area and lone image (T06); `.remove()` save soft-deletes 86 (T07) |
| Manual / live | AC-001–AC-007 and AC-009 walkthroughs on a throwaway DB copy; probes scrubbed (hard rule 12) |
| Not run | `/akili-test`; a screen-reader pass; a live non-super-admin request; the detector URL scan |

## 10. Agent Guide / Constitution Impact

No `## Constitution Impact` block in `execution.md`: no new module or boundary, and `utils/specificity` is an internal package. `agent-context.md` is updated in the change itself. CodeGraph re-index is pending, as usual, at `/akili-archive`.

## 11. Remediation

| # | Finding | Severity | Proposed action |
|---|---|---|---|
| R1 | CT-001: `project_website_year_value` and `system_otp_excluded_email_domains` rendered under *Other* | **Fixed** 2026-12-15 | Two JSON entries added (`projects`/`screen`, `login`/`login`); tests 17/17; `comm -3` empty against the 87 rendered rows. Production LOC 961 (~1000) |
| R2 | AC-009: no live non-super-admin request | **Accepted** (Kenji Tanaka, 2026-12-15) | Code-level evidence stands: access path unchanged |
| R3 | Design gate URL scan and first-visit pass `Unevaluated` | **Accepted, deferred to dev** (Kenji Tanaka, 2026-12-15) | Run the detector URL scan at both viewports and the first-visit pass on dev, together with P-6 |
| R4 | P-6 CDN check | Handed off (Kenji, 2026-12-15) | One image URL under `baseUrlCdn` returns 200 on dev |
| R5 | Advisory items (§7) | advisory | Kaizen candidates at `/akili-archive`: the inert scope falsifier, the P-11 regex undercount, the persona call bound |

## 12. Archive Readiness Recommendation

**Archive-ready.** No FAIL remains: R1 is fixed, R2 accepted, R3 and P-6 deferred to the dev check owned by Kenji. Next:

```text
/akili-archive changes/specificity-previews
```

Merge into `staging` is the owner's call. Flip the Status rows and §9 Definition of Done boxes in the same merge.
