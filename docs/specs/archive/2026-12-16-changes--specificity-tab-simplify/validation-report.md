# Validation Report — Simplify The Specificities Tab (CHG-SPECSIMP-001)

## Document Control

| Field | Value |
|---|---|
| Spec | `changes/specificity-tab-simplify` (CHG-SPECSIMP-001) |
| Validated at | `11688cdbe0` on `feature/specificity-previews` (worktree `../MARLO-specificity-previews`) |
| Date | 2026-12-16 |
| Validator | Session on `opus` (T3). Conformance audit by an independent `akili-reviewer` (`opus`, read-only); the Implementer ran on `sonnet` |
| Inputs | proposal, requirements, design, tasks, execution, `probes/t06-live-verification.md`. No `test-report.md` exists: `/akili-test` was not run for this spec |

## Summary

**Verdict: WARN, with no FAIL.** The code meets every functional requirement.

> **Remediation status (2026-12-16):** R1 to R8 are fixed in the spec documents and `agent-context.md`; R9 is accepted as a known gap by the user. The rows below record the findings as audited.

- Build, the full suite and Checkstyle are green.
- The T06 live run covers AC-001 to AC-009.
- Every warning is about the spec documents, not the code. They hold figures that went stale during execution (an old hash, an old budget, an old expected count), plus `UNVERIFIED` rows that were settled but not updated.
- `agent-context.md` has three small gaps.
- Two requirements were evidenced by a narrower check than their wording promised.
- The design gate is WARN: the screen is behind login, so the detector's URL scan and the first-visit pass could not run.

| Area | Result |
|---|---|
| Tasks | 5 PASS, 1 WARN (T06: HITL items approved without a report) |
| Files | PASS |
| Build integrity | PASS |
| Requirements | FN-001, FN-002, FN-003, FN-005, FN-006, FN-007 and NF-001 to NF-005 PASS. FN-004, FN-008 and NF-006 WARN |
| Quality | PASS. 4R advisories are listed below |
| Design conformance | WARN: 10 figure or status mismatches in the spec documents |
| Design review | WARN: no URL scan, no first-visit pass, no Impeccable critique or audit |
| Constitution impact | WARN: the `AGENTS.md` staging item is not in the pending list |

## Task Completion

| Task | Verdict | Evidence | Note |
|---|---|---|---|
| T01 | PASS | execution.md T01 entry | Four falsifiers quoted. P-15 was settled by the Leader after the build; the order change is recorded |
| T02 | PASS | T02 entry | The Done item "greps quoted as 0" ended at 6, then 1; the task scope allowed it. The amended AC-003 = 1 |
| T03 | PASS | T03 entry | Red before the change, plus 3 falsifiers |
| T04 | PASS | T04 entry | Picks were scripted (a T06 Disqualifier). This was cured by the T06 re-run with real type-ahead picks |
| T05 | PASS | T05 entry | FAIL, then PASS |
| T06 | WARN | T06 entry, probe | Reviewer PASS and owner approval. The live readings have no non-author re-run (a Leader-run task; recorded). The owner approved without reporting on the browser-tab switch or VoiceOver |

## File Existence

**PASS.** Every new, modified and deleted file in the design tree matches the repository.

- **Deleted:** `specificity-metadata.json`, the `specificities/` folder, `SpecificityMetadata.java`, `SpecificityMetadataLoader.java` and `SpecificityMetadataTest.java`.
- **New:** `SpecificityPreviewImages.java` (with the GPL header), `SpecificityPreviewImagesTest.java`, `SpecificityMigrationGateTest.java` (renamed) and the two T06 probes.
- **Explained difference:** `SpecificityMigrationScannerTest` was listed as updated but needed no edit, because it has 0 `gate(` calls.

## Build Integrity

**PASS.** These were run by the validator after cargo was stopped, with no other build running.

| Gate | Command | Result |
|---|---|---|
| Clean compile + suite | Classes wiped, then `mvn -o -pl marlo-data,marlo-web -am test` | exit 0. Compiled 2442 / 1080 / 184 files. `Tests run: 1866, Failures: 0, Errors: 0, Skipped: 6` |
| Checkstyle | `checkstyle.sh` on the 6 changed Java files, compared with the same files at `4bcdab7535` | 0 now and 0 at base for all 6 (2 new files: 0). Sensitivity check: `BaseAction.java` → 9, as `CLAUDE.md` records |
| FreeMarker parse | `MarloParametersTemplateParseTest` (in the suite) | green |
| i18n | Added lines in `global.properties` | 2 keys, no apostrophes, no stray braces |
| Cache-busting | `cache-bust-check.sh` on the 2 changed assets | `marloParameters.ftl` ok (`?20261216-6`, `?20261216-4`). The STALE lines belong to other screens (advisory) |

## Requirement Coverage

| Req | Verdict | Evidence | Note |
|---|---|---|---|
| FN-001 (and BUT: shared chip styles) | PASS | FTL filter bar; probe AC-001 12/12, Y1; E1 falsifier red | |
| FN-002 (and AND IT MUST: no console error) | PASS | JS restore path; probe AC-002 | A same-tab `hashchange` keeps `e:` until the next change. The scenario is "WHEN the page loads", so this is not a defect |
| FN-003 | PASS | AC-003 grep = 1 (amended); loader and WARN removed | The "no log line" clause has only static evidence |
| FN-004 | **WARN** | `SpecificityPreviewImages`; helper test; probe AC-004 (4 keys × 2 panes) | (a) "Appears in shown when its i18n key exists, absent otherwise" has no live reading, though tasks §5 says T06 covers it. (b) AC-004 says the test proves preview keys come from category-2 rows; only the helper test exists, and category-2 comes from the FTL `isSpecificity` guard. (c) Mixed extensions are proven only by the unit test |
| FN-005 | PASS | `SpecificityPreviewImagesTest` | "Say how to fix it" is not asserted, only the leading file name |
| FN-006 (and BUT: an existing `section_id` stays) | PASS | Gate test, scanner; *Other* shown live | Shown through the pencil (NULL), not through a migration insert; the grouping reads NULL the same way |
| FN-007 (both scenarios; BUT: the row must not move) | PASS | JS editor; probe AC-007 | Real input on all four paths; the row index is unchanged; save, reload and DB agree |
| FN-008 (and AND IT MUST: a fresh load) | **WARN** | probe AC-008 | The behaviour holds against the re-taken baseline `f39d3699b5c9db3b` (P-14 allows this), but FN-008 and AC-008 still name `12e6e2b231d0d6e1` |
| NF-001 to NF-004 | PASS | probe AC-009; CSS under `.crpParameters`, tokens only | |
| NF-005 | PASS | Build Integrity, above | |
| NF-006 | **WARN** | `docs/specs/domain/parameters/agent-context.md` | (a) One passage still says previews are `.png` only, against rule 3. (b) "Switching browser tabs while editing also confirms" was never observed. (c) The heading "Specificity metadata notes" is stale |

Clause-level closure: every scenario and every BUT / AND IT MUST clause is owned by a named task. The only gaps are the evidence-scope gaps listed under FN-004.

## Linting & Code Quality

- **Architecture:** the save pipeline is untouched. The action change only replaces the preview-key lookup.
- **R11 (form binds by position):** the risk does not grow. The section cell has no `name`, and the parse test enforces it. The single hidden input is appended only on confirm. The DB hashes after three round trips show that only `section_id` changed.
- **Accessibility:** the pencil is 32 px with an `aria-label`. The pencil and Cancel have a 2px `:focus-visible` ring. The switch takes its name from its content.
- **JS re-entry:** a second focusout is stopped by the `is-editing` guard.

**4R ADVISORY (does not gate):**

- **Readability:** `superadmin.css` still has a comment about "effect toggles". The scanner and gate-test Javadocs still cite the metadata check.
- **Reliability:** `confirmSectionEdit` reads `options[selectedIndex]` without checking for −1. The risk is low.
- **Resilience / UX:** the pencil has no hover state.
- **Carried from execution.md:**
  - T01: the real-folder test path depends on the working directory, and a local `.DS_Store` would fail the guard.
  - T04: Safari Save-while-editing; focus always returns to the pencil; the saved section is worked out twice; the nesting-depth assertion is weak.
  - T06: 15 other FTLs load `superadmin.css` without a cache-bust parameter.

## Design Conformance

The proposal's intent and non-goals hold: no schema change, no capture script, `AGENTS.md` untouched, and R11 deferred as planned.

Cross-document figure check:

| # | Finding | Verdict |
|---|---|---|
| F1 | FN-008 and AC-008 name hash `12e6e2b231d0d6e1`; the baseline in force is `f39d3699b5c9db3b` (P-14, pre-flight) | WARN |
| F2 | DD-5 says AC-003 "expects 0"; AC-003 was amended to 1 | WARN |
| F3 | The T02 Red run says "post-change both are 0"; the result was 6, then 1 | WARN |
| F4 | AC-003 baseline 71 (pre-flight) vs "70 → 6" in the T02 entry | WARN |
| F5 | Budget ~1650 in design §10 vs ~800 in the depth check, tasks §6 and the execution header | WARN |
| F6 | The Premise Ledger header says "UNVERIFIED 3", but P-14 was refuted and re-taken and P-15 / P-16 were settled. The P-14 and P-15 rows still read UNVERIFIED | WARN |
| F7 | The T04 entry says two new tests; there is one (15 → 16, 1865 → 1866) | WARN (minor) |
| F8 | The summary says the tripwire fired at T03, but T03 was an early escalation at 782 / 800 | WARN (minor) |
| F9 | The proposal's "action tests for preview keys and Other" and the Defect Classes row "action test with mixed extensions: Yes" were delivered as helper tests | WARN |
| F10 | Status still reads "Draft" in requirements, design and tasks | WARN (minor) |

Recorded spec tensions:

- **The T05 grep bans "effect"; FN-001 names "effect" chips.** Wording only. Narrow the falsifier at archive.
- **The T02 scope says "the JSON are deleted"; T03 deletes it.** Wording only.

## Design Review

| Item | Value |
|---|---|
| Skill source | `vendored (4.11.0)`: the global copy, with `UPSTREAM.md` present. Hash verification was not run |
| Engine state | `ready (location 2, <skill-dir>/scripts/bin/darwin-arm64, engine 0.1.18)`. This differs from `scripts/VERSION` 0.1.30. No download |
| Source scan | `detect --json` on `marloParameters.ftl`, `superadmin.css` and `marloParameters.js` → exit 0, **0 findings**. Sensitivity check: a fixture with a side accent border → `side-tab` reported |
| URL scan (desktop, mobile) | `Unevaluated`: the screen needs a super-admin session, and the detector has none |
| First-visit pass | `Unevaluated (not run)`. PTF Parameters is an admin Operate screen; the sticky Save bar is the primary CTA. **The gate reads `WARN (unverified first visit)`** |
| Critique / audit | Not run as Impeccable commands. The UI surface of this spec is one control (pencil + select + Cancel). The T04 and T06 Reviewers checked it against design §6 and the screenshots |
| Waivers | none |

## Test Evidence Summary

- Automated: 1866 tests green, including `SpecificityPreviewImagesTest` (9), `SpecificityMigrationGateTest`, the scanner and `MarloParametersTemplateParseTest` (16).
- Live: `probes/t06-live-verification.md`. Walkthrough 12/12 with a falsifier; AC-002; AC-004 on 8 pairs; AC-007 on four paths, a real save and the *Other* group; AC-008 hash with a falsifier; AC-009 keyboard and overflow at 1280 and 1024.
- No `test-report.md`: `/akili-test` was not run. The suite and the T06 probe are the evidence.

## Agent Guide / Constitution Impact

- `execution.md` has no Constitution Impact note: no module was created or moved.
- `docs/specs/domain/parameters/agent-context.md` is accurate apart from the three NF-006 gaps.
- **Pending staging item, not listed:** the `AGENTS.md` specificity template has no `section_id`, still says to add a JSON entry, and should say the section is optional. This must be applied on `staging` (shared file, constitutional).

## Remediation

| # | Finding | Severity | Action |
|---|---|---|---|
| R1 | F1: annotate FN-008 / AC-008 with the re-taken baseline `f39d3699b5c9db3b` (1,707, P-14) | WARN | Fixed (requirements.md) |
| R2 | F2, F3, F5, F6, F10: DD-5 expects 1; T02 Red run; budget figures; Premise Ledger header and the P-14 / P-15 rows; Status | WARN | Fixed (design.md, tasks.md, requirements.md) |
| R3 | F4, F7, F8: execution.md figures (append a correction note; do not rewrite history) | WARN | Fixed (execution.md correction block) |
| R4 | NF-006: `agent-context.md` (a) `.png` only → `.png/.jpg/.webp`; (b) the browser-tab sentence → "leaving the editor by any means confirms"; (c) rename the stale heading | WARN | Fixed (`agent-context.md`; the T05 grep stays 0) |
| R5 | FN-004 (a)/(c): limit the T06 coverage claim for Appears-in and mixed extensions to code and unit evidence, or record a live reading | WARN | Fixed (tasks.md §5) |
| R6 | F9 / FN-004 (b): amend AC-004 and the Defect Classes row to "helper test", or add an action-level test | WARN | Fixed (AC-004 and the Defect Classes row) |
| R7 | T06 HITL: record that the owner accepts the DOM reading for the switch name and the Safari limit | WARN | Fixed (execution.md, owner acceptances) |
| R8 | Add the `AGENTS.md` item to the pending staging items in execution.md | WARN | Fixed (recorded; applied on staging) |
| R9 | Design gate: first-visit pass (Save bar at 4 viewports) and the URL scan with a session | WARN | **Accepted as a known gap** by the user (2026-12-16) |
| R10 | Advisories: CSS comment, Javadocs, `selectedIndex` guard, pencil hover | ADVISORY | Follow-up |

## Archive Readiness Recommendation

**Archivable.** R1 to R8 were applied on 2026-12-16 (spec documents and `agent-context.md`; no code changed). The user accepted R9 as a known gap: the design gate stays WARN (no URL scan, no first-visit pass, no Impeccable critique or audit). R10 stays advisory. Next:

```text
/akili-archive changes/specificity-tab-simplify
```
