# Validation Report — Redesign Components On The Specificity Screens

## Document Control

| Field | Value |
|---|---|
| Spec ID | CHG-SUPREDES-001 |
| Spec path | `changes/superadmin-redesign-components` |
| Validated at | `50f16b208f` (branch `feature/specificity-previews`); the spec's own code is `db72e73caa`, `2b243e3151`, `847d04e06b` |
| Date | 2026-12-16 |
| Validator | Claude Code session, `opus` (T3). The code was written by the `akili-implementer` (`sonnet`), so author ≠ auditor holds |
| Later specs on the same files | CHG-SPECSIMP-001 (`changes/specificity-tab-simplify`) and CHG-SPECVIEW-001 (`changes/specificity-preview-viewer`), both archived. They changed `marloParameters.ftl`, `marloParameters.js` and `superadmin.css` after this spec |

## Summary

**Verdict: PASS with 4 WARN, 0 FAIL.** R1–R3 fixed and R4 accepted by the user on 2026-12-16 (see Remediation). Every requirement has evidence, both at the spec's own T03 run and again live at
HEAD. All four WARNs are documentation or accepted items. None of them is a code defect.

| Area | Result |
|---|---|
| Tasks | PASS: 6/6 `[x]`, each with an `execution.md` entry and a Reviewer `PASS` |
| Files | PASS: every file in design §2 exists and carries the change |
| Build | PASS: clean compile 2442 / 1080 / 184 files. Suite 1867 run, 2 errors in `OtpMailSenderTest`, which is outside this spec and flaky (green 3/3 in isolation, see Build Integrity) |
| Requirements | PASS: UI-001 … UI-006, NF-001 … NF-005 |
| Design review | PASS on the source scan (detector exit 0); the URL scan and first visit are `Unevaluated` (R4) |
| Cross-document | WARN: this spec still states clauses and a baseline that later specs on the branch replaced (R1) |

## Task Completion

| Task | Status | Evidence |
|---|---|---|
| Pre-flight | PASS | `probes/preflight-baselines.md` |
| T01 Sections screen: card, buttons, save bar | PASS | `execution.md` T01 entry, Reviewer PASS |
| T02 Specificity groups as cards | PASS | T02 entry, Reviewer PASS |
| T01b Sections fields as §8.5 fields | PASS | T01b entry, Reviewer PASS |
| T01c PTF cards, tabs, rows, fields | PASS | T01c entry (attempt 1 FAIL, then PASS) |
| T01d PTF save bar with state | PASS | T01d entry, Reviewer PASS |
| T03 Live verification (HITL) | PASS | `probes/t03-live-verification.md`; Reviewer PASS in round 12; owner approval quoted |

Budget: 939 / ~960 LOC, 12 / 12 review rounds. Both budget raises were owner decisions recorded at the tripwires.

## File Existence

| Design §2 path | Present | Change at HEAD |
|---|---|---|
| `specificitySections.ftl` | Yes | Card, `spsec-btn` variants, `spsec-saveBar`, no `.buttons` (grep `class="buttons` = 0) |
| `marloParameters.ftl` | Yes | Form class `crpParametersForm`, head `role="button"` + `tabindex` + `aria-controls`, `crpp-saveBar` + `crpp-live`, no `.buttons` |
| `marloParameters.js` | Yes | Head `click keydown` handler with `aria-expanded` (`js:79–95`); `markParametersDirty` (`js:859`) |
| `superadmin.css` | Yes | Namespaced rules (see NF-001) |
| `specificitySections.js` | Yes | `markSectionsDirty` on input, move, toggle and add (`js:24,34,83,98,111`) |
| `global.properties` | Yes | `specificitySections.saveState.clean/dirty` (`:302–303`), `marloParameters.saveState.clean/dirty` (`:2554–2555`) |
| `SpecificitySectionsTemplateParseTest.java`, `MarloParametersTemplateParseTest.java` | Yes | Hook and save-bar assertions; green in the suite |

## Build Integrity

| Gate | Command | Result |
|---|---|---|
| Clean compile + tests | `rm -rf …/target/classes …` then `mvn -o -pl marlo-data,marlo-web -am test` | Compiling 2442 (marlo-data), 1080 (marlo-web), 184 (tests). `Tests run: 1867, Failures: 0, Errors: 2, Skipped: 6` |
| The 2 errors | `OtpMailSenderTest.aFullQueueLogsEmailFailedAndTheCallerIsNotAffected` and `successDeliversOnceToTheSubmittedRecipientAndLogsDelivered`: `java.util.ConcurrentModificationException at OtpMailSenderTest.deliveryLines(OtpMailSenderTest.java:359)` | Not this spec: the class belongs to the email/OTP code. Re-run 3 times in isolation (`-Dtest=OtpMailSenderTest`): 43/0/0 each time. The test locks `appender.list`, but logback's `ListAppender` adds to that list under the appender's own lock, so an asynchronous delivery can modify the list while the test reads it. The suite was green (0 errors) at `4c780d16fb` on the same code. Reported as a follow-up (F-5) |
| Package | `mvn -q -o -pl marlo-web -am package -DskipTests` | exit 0 |
| Checkstyle | not re-run: this spec changed only the two parse tests in Java, and T01d recorded delta 0 against HEAD | — |
| Cache-bust (NF-005) | `cache-bust-check.sh` on `superadmin.css`, `specificitySections.js`, `marloParameters.js` | `ok marloParameters.ftl:11 ?20261216-7`, `ok specificitySections.ftl:6 ?20261216-2`, `ok marloParameters.ftl:6 ?20261216-6`, `ok specificitySections.ftl:5 ?20261216`. 17 `STALE` lines on other FTLs that load `superadmin.css`; they are outside NF-005's scope and are listed, not failed (AC-008) |

## Requirement Coverage

Live readings at HEAD were taken on 2026-12-16 on `127.0.0.1:8080`, DB `zz_specprev`, viewport 1864 wide, with fonts
`loaded` and real mouse and keyboard input. Nothing was saved.

| Requirement | Clause | Evidence | Result |
|---|---|---|---|
| UI-001 | Card, primary add, ghost moves, §8.5 fields | T03 AC-001; live at HEAD: the card is present, add is `spsec-btn spsec-btn--primary spsec-add`, up is `spsec-btn spsec-btn--ghost spsec-move spsec-up`; the field rules are at `superadmin.css:1103–1120` (brand border on focus, 2px `:focus-visible` ring, danger border after `.fieldError`) | PASS |
| UI-001 BUT | Labels, keyboard order, disabled ends, focus kept | T03 AC-001 / AC-007; live: the first row's up is `disabled` | PASS |
| UI-001 MUST | Hooks kept | Grep at HEAD: `spsec-row`, `spsec-up`, `spsec-down`, `spsec-switch`, `spsec-add`, `specificitySection-template`, `sections[` all present; parse test green | PASS |
| UI-002 | Sticky bar, clean on load, dirty on 4 edit kinds, announced, clean after reload | T03 AC-002 (all 4 kinds, each from a fresh load); live at HEAD: "No unsaved changes" on load | PASS |
| UI-002 BUT / MUST | No second floating save; `name="save"` in the first form | Live at HEAD: `document.forms` = 1, `.buttons` = 0, `.positionFixedBot` = 0 at the bottom of the page | PASS |
| UI-003 | Groups are cards, same order and counts | T03 AC-003 | PASS |
| UI-003 MUST | `spec-group*`, `data-section`, `data-total`, `aria-*` hooks kept | Grep at HEAD: all present | PASS |
| UI-003 BUT | "must NOT change … the effect chips" | Removed later by CHG-SPECSIMP-001 FN-001 (owner decision). The clause held when this spec closed | WARN (R1) |
| UI-004 | Global Unit card, keyboard head, tabs, rows, fields, radios on tokens | Live at HEAD: both heads `role=button tabindex=0 aria-controls=crpParameters-content-N`; a real **Enter** on the focused head set `aria-expanded=true` and `opened` and showed the body; the focused head's computed outline is `2px solid` | PASS |
| UI-004 BUT | Posted field set unchanged | T03: `12e6e2b231d0d6e1` = baseline. Live at HEAD: 1707 / `f39d3699b5c9db3b`, the baseline CHG-SPECSIMP-001 re-took (its P-14: a T03 section move had changed the row order in the DB) | PASS; baseline figure WARN (R1) |
| UI-004 MUST | Script, DataTables and `spec-*` hooks kept | Grep at HEAD: `crpParameters`, `blockTitle`, `blockContent`, `parametersTable`, `parameter-search`, `table-*`, `type-*`, `parameterValue`, `radioFlat`, `yes-*`, `no-*` present; a sort header click gave `sorting_asc` | PASS |
| UI-005 | Same persistence, refusals, permissions | T03 AC-005 (DB hashes after the scripted saves, one refusal persisted nothing) | PASS |
| UI-006 | Clean on load, dirty on a value change, announced | Live at HEAD: "No unsaved changes" on load; a real click on a *No* radio → state "Unsaved changes" and `crpp-live` (`role=status`, `aria-live=polite`) reads "Unsaved changes" | PASS |
| UI-006 | "dirty after … a section select" | CHG-SPECSIMP-001 DD-7 moved this to the pencil's Confirm (`marloParameters.js` comment at the `spec-section-select` binding). Covered by that spec's validation | WARN (R1) |
| UI-006 BUT | Not dirty on search, chips, switch, expand/collapse, tab, sort | Live at HEAD, real input, state read after each: Enter on the head, the Specificities tab, typing and deleting "mel" in search, the *Projects* chip, the *Only enabled* switch, a sort header → "No unsaved changes" every time | PASS |
| UI-006 BUT | No second floating save | Live at HEAD after the page was scrolled to the bottom: `.positionFixedBot` = 0, one `[name=save]` | PASS |
| UI-006 MUST | `name="save"`, `button-save`, inside the main form | Live: the save has class `button-save`, its `form` is `forms[0]`, and the bar is a direct child of the form | PASS |
| NF-001 | Namespaces, tokens only | Diff `60d057f8ea..847d04e06b` on `superadmin.css`: 578 added lines, 0 hex, 0 `rgb/hsl`, 0 named colours, 0 `--` declarations; every added selector starts with `.specificitySections`, `.specificitySectionsForm`, `.crpParameters` or `.crpParametersForm`. The whole file keeps 29 hex and 2 `rgb` literals, the same counts as at `60d057f8ea` (legacy rules). 23 `--marlo-*` tokens used, 0 undefined in `marlo-redesign.css` | PASS |
| NF-002 | Keyboard, 2px ring, text + dot, polite announcement, reduced motion | T03 AC-007; live head outline `2px solid`; the two `outline: none` on `:focus` are followed by `:focus-visible` rings (`css:1111–1115`, `1480–1483`); both new transitions have a `prefers-reduced-motion` reset (`css:1278`, `1643`) | PASS |
| NF-003 | No overflow at 1280 and 1024; bar does not cover the last row | T03 AC-007; live at HEAD (1864 wide): `scrollWidth − clientWidth` = 0 on both screens | PASS |
| NF-004 | i18n keys, apostrophes doubled | 4 keys, no apostrophe in any of them | PASS |
| NF-005 | Cache-bust on the in-scope FTLs | See Build Integrity | PASS |

Accepted gap, carried from T03 with owner approval: no server path marks a *PTF Parameters* value in error
(`CrpParametersAction` has no validation), so the danger border was verified at the DOM layer only.

## Linting & Code Quality (4R, advisory)

| Lens | Note |
|---|---|
| Readability | The save-state code is small and mirrors on both screens; the PTF whitelist is documented at its binding |
| Reliability | `markParametersDirty` keys off named controls, so a later spec that adds a named control inside the form turns dirty on it. That is the intended rule, not a defect |
| Resilience | No `beforeunload` guard by design (DD-3), so a navigation drops unsaved edits silently. This is an accepted decision |
| Risk | The position-bound form (peer R11) is unchanged here and was carried to CHG-SPECSIMP-001 |
| Carried advisories | The Debug Panel covers the Settings tab in expanded captures; the value column cuts long values at 1024 (owner follow-up) |

## Design Conformance

| Check | Result |
|---|---|
| Skill source | `vendored (4.11.0)` |
| Engine | `ready (scripts/bin/darwin-arm64, engine 0.1.18)`; `scripts/VERSION` 0.1.30 (version differs, noted) |
| Source scan | `impeccable detect --json` on `specificitySections.ftl`, `marloParameters.ftl`, `superadmin.css`, `specificitySections.js`, `marloParameters.js` → exit 0, `[]` |
| URL scan (desktop + mobile) and first-visit pass | `Unevaluated (not run in this validation)`. Both are Operate screens behind a Super Admin login; the owner reviewed both live at the T03 HITL pause. The design gate is therefore `WARN (unverified first visit)`, as for CHG-SPECSIMP-001 and CHG-SPECVIEW-001 (R4) |
| Design drift | None: the shapes follow design §6.1–§6.3. Later changes to the same screens are owned by the later specs |
| Cross-document figures | AC-004 and T03 cite the baseline `12e6e2b231d0d6e1`; the branch's current baseline is `f39d3699b5c9db3b` (CHG-SPECSIMP-001 P-14). Both are 1,707 controls. The `execution.md` Summary says "Commits: pending owner approval", but the commits exist (`847d04e06b`, `4bcdab7535`). The status of all three documents still reads `Draft` |

## Test Evidence Summary

There is no `test-report.md`: `/akili-test` was not run for this spec, and that is accepted because T03 was the
verification task. The automated evidence is the two template parse tests (hooks, save bar, `name="save"`,
`button-save`, no checkbox), which are green in the suite. The live evidence is `probes/t03-live-verification.md`
plus the readings at HEAD above.

## Agent Guide / Constitution Impact

`execution.md` holds no `## Constitution Impact` block. The spec adds no module and changes no public surface. Pending
staging items 1–6 and the DD-5 rationale fix are already listed in `execution.md` for the kaizen entry at archive.

## Remediation

| # | Finding | Level | Action |
|---|---|---|---|
| R1 | This spec still states three things that later specs on the branch replaced: the effect chips in UI-003 BUT (CHG-SPECSIMP-001 FN-001), a section-select change marking dirty in UI-006 (CHG-SPECSIMP-001 DD-7, Confirm marks it), and the AC-004 baseline `12e6e2b231d0d6e1` (CHG-SPECSIMP-001 P-14, now `f39d3699b5c9db3b`) | WARN → **Fixed** | Add one *Superseded later on this branch* row to the `requirements.md` Document Control naming the three clauses and the spec that replaced each. Keep the original text, because it was true when this spec closed |
| R2 | `execution.md` Summary row *Commits* reads "pending owner approval; no push" | WARN → **Fixed** | Replace it with `db72e73caa`, `2b243e3151`, `847d04e06b` (code) and `4bcdab7535` (docs); not pushed |
| R3 | `Status: Draft` in `requirements.md`, `design.md` and `tasks.md` | WARN → **Fixed** | Set `Implemented (validated 2026-12-16)` on requirements and design, and `Done (validated 2026-12-16)` on tasks, as for CHG-SPECSIMP-001 |
| R4 | URL scan and first visit not evaluated | WARN → **Accepted** (user, 2026-12-16) | Accept, as for CHG-SPECSIMP-001 and CHG-SPECVIEW-001, or have the owner do a manual fold check at QA |

Follow-ups outside this spec (owner, already listed in `execution.md`): F-1 save state after a refused save on
*Specificity sections*; the PTF search box and sort headers off the brand ring; the PTF value column at 1024; stale
`superadmin.css` cache-busting on other superadmin FTLs. One new item: **F-5**, the flaky `OtpMailSenderTest`
(`deliveryLines` reads the `ListAppender` list without the lock the appender writes under).

## Archive Readiness Recommendation

Ready: R1–R3 are fixed in the spec documents and R4 is accepted. No code change was needed. Next:
`/akili-archive changes/superadmin-redesign-components`.
