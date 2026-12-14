# Test Report — Phase Type Unification and Cycle Names

**Spec:** `docs/specs/enhancement/phase-type-unification` (ENH-PHASE-TYPE-UNIFICATION-001)

---

## 2026-12-14 browser E2E (pre-prod)

**STATUS: PASS** (with 3 non-blocking findings, none caused by this branch)
**SUITE:** e2e (browser, manual-scripted with Playwright)
**Tester:** AKILI Tester (`opus`); the code was written by `sonnet` Implementers, so the author and the tester are different.

### 1. Scope and set-up

| Item | Value |
|---|---|
| Branch / commit | `phase-type-unification` @ `36ade10461` (worktree `MARLO-ptu-prod`) |
| App | Already running at `http://localhost:8080/marlo-web/`. Not started, stopped or rebuilt by the tester. No Maven run |
| DB | Throwaway copy `zz_ptu_prod`, with M1 and M2 already applied by Flyway. Unit 45 AICCRA = AWPB / Progress / AR; unit 47 AICCRA_III = Planning / Progress / Reporting |
| Login | Local dev credentials, read from the local file and sent by `curl` straight to `login.do`. The `JSESSIONID` was then put into an isolated Playwright context. The credentials appear in no tool argument, file, log or screenshot |
| Browser | Playwright (Chromium), 1400x900. Every save waited ≥ 5 s after `networkidle` so the page JS could finish loading before Save was clicked |
| Render sweep | `curl` with the session cookie on every screen × phase. Each page was checked for HTTP status, page title, phase labels, phase-dependent markup and new server log lines (`ERROR|Exception|FreeMarker|TemplateException`, without the cache "Unable to add the resource" warning) |
| Save round trip | In the browser: change one harmless field, click Save, wait for the navigation or the "All changes saved" state, reload, assert the value is still there. Then check the DB |
| Evidence dir | local session scratch folder (not committed) (`shots/` holds 48 screenshots; `html/` holds the rendered pages; `sweep_45.txt`, `sweep_47.txt`, `sweep_studies.txt`) |

Projects used:
- **Unit 45:** cluster 102077 (activities, locations, contributions, studies, innovation 1557, study 3548) and cluster 102084 (deliverable list, deliverable 24930, which has 12 shared-cluster participants).
- **Unit 47:** cluster 102093, the only project of AICCRA_III on this copy. It had no deliverable, study or activity, so for this test the UI created **deliverable 27310** and **OICR 3750**.

Phases: 45 → 429 AWPB 2026, 430 Progress 2026, 431 AR 2026. 47 → 444 Planning 2026, 445 Progress 2026, 446 Reporting 2026.

### 2. Results: screen × unit × phase

`R` = renders: HTTP 200, the correct phase appears in the title and header, no server error and no FreeMarker error. `S` = a save round trip persisted the change. All cells below are **PASS** unless they say otherwise.

| # | Screen | 45 AWPB (429) | 45 Progress (430) | 45 AR (431) | 47 Planning (444) | 47 Progress (445) | 47 Reporting (446) |
|---|---|---|---|---|---|---|---|
| 1 | Project Activities | R S | R S | R S | R S¹ | R S¹ | R S¹ |
| 2 | Project Locations | R S² | R S² | R S² | R S² | R S² | R S² |
| 3 | Contributions to outcomes list | R³ | R³ | R³ | R³ | R³ | R³ |
| 4a | OICR list (`studies.do`) | R | R | R | R | R | R |
| 4b | Expected studies list (`expectedStudies.do`) | R | R | R | R | R | R |
| 4c | Study / OICR form | R S | R S | R S | R S (new 3750) | R S | R S |
| 5 | Deliverable list | R | R | R | R | R | R |
| 6a | Deliverable form: general info | R S | R S | R S | R S (new 27310) | R S | R S |
| 6b | Deliverable form: dissemination tab | absent (correct) | R S | R S | absent (correct) | R | R |
| 6c | Participants / INT-2 shared-cluster lock | n/a (tab not drawn in plan) | **PASS** (unlocked) | **PASS** (locked) | n/a | **PASS** (unlocked) | **PASS** (locked) |
| 7 | Innovation form | R S | R S | R S | R S | R S | R S |
| — | Phase selector names and switching | PASS | PASS | PASS | PASS | PASS | PASS |

¹ Unit 47 has no activities, and creation is off (`project_activity_creation_active = false`). The save was an empty one: POST sent, "All changes saved", no error. No field value could be round-tripped.
² Toggled `locationGlobal`, saved, reloaded and checked; then toggled it back, saved, reloaded and checked again. The original value is restored.
³ A list page with no Save button. The phase-dependent behaviour was checked instead (see §3).

**Not run:** the Contributions *form* (`contributionCrp.do`), because the brief names only the list. Project submission was never triggered.

### 3. Phase-dependent behaviour observed

**Phase names (INT-1 / FN-006).** The phase selector pills and the page `<title>` show:
- unit 45: `AWPB - 2026`, `Progress - 2026`, `AR - 2026`;
- unit 47: `Planning - 2026`, `Progress - 2026`, `Reporting - 2026`.

Clicking each pill moved to that phase, and the title changed to match, for both units (`shots/AICCRA-phase-switch.png`, `shots/AICCRA_III-phase-switch.png`). The selector's fixed caption reads "Reporting phase" in every phase. That text is the i18n key `phaseSelector.label`, which this branch does not change.

**Activities.** `data-reporting` is `false` / `false` / `true` for plan / progress / reporting, the same in both units.

**Contributions list.** The planning-cycle removal confirmation ("…removed from {2} and every following phase") appears in AWPB, Progress, Planning-47 and Progress-47. The reporting text appears in AR and Reporting-47. The reporting-only `dlv-report` badge and `fieldFocus` appear only in AR and Reporting.

**Study form.** Required markers (`ocf-label__req`) rise by phase, and the two units match:

| Phase | Unit 45 | Unit 47 |
|---|---|---|
| Plan | 27 | 27 |
| Progress | 32 | 32 |
| Reporting | 42 | 42 |

This matches `!isPlanningPhase()` in progress and reporting, and `reportingPhase` in reporting only. On staging, `isPOWB()` / `isAWPBActive()` match both `POWB` and `APConstants.POWB_ACRONYM`, so AICCRA's `AWPB` also counted as the plan phase there. The two branches therefore behave the same.

**Deliverable form.**

| Phase | Tabs | Participants block | Narrative field |
|---|---|---|---|
| Plan | General Information only | — | `shfrmContributionNarrative` |
| Progress | General Information, Dissemination & Metadata (unit 45 also shows Quality check) | Present | `shfrmContributionNarrative` |
| Reporting | General Information, Dissemination & Metadata (unit 45 also shows Quality check) | Present | `shfrmContributionNarrativeAR` |

The participants block appears in progress and reporting (`showDisseminationTabs = (reportingPhase || actualPhase.upkeep)`).

**Deliverable list, FAIR legend** (`fairLegendActive`, which reads `actualPhase.upkeep`): absent in plan, present in progress and reporting, in both units.

**Innovation form, visible required markers:**

| Phase | Unit 45 | Unit 47 |
|---|---|---|
| Plan | 10 | 10 |
| Progress | 7 | 8 |
| Reporting | 11 | 11 |

Progress hides the `!isProgressPhase` markers (centers, performance indicators, countries), and reporting adds Geographic Scope. This is the same pattern on both units; the difference in counts comes from unit-specific fields such as Value chain(s).

**Section statuses** written by the deliverable saves (`section_statuses`, deliverable 24930, 2026):
- `Planning / upkeep 0`
- `Planning / upkeep 1`
- `Reporting / upkeep 0`

So `getCurrentCycle()` still writes exactly `Planning` / `Reporting` (FN-009).

**Forward-only replication.**

| Save | Result |
|---|---|
| Activity, AWPB 429 | Copied to 430–443. 0 rows before 429 touched (`past_touched = 0`) |
| Study 3548 (AWPB, Progress, AR) | Phases 421–428 unchanged. The AR save skipped 432 (AWPB 2027) and wrote from 433 on, which is the existing `REPORTING → next.next` rule of `ProjectExpectedStudyInfoManagerImpl` |
| New deliverable 27310, created in Planning 444 | `deliverables_info` for 444–461 |

Phases 435–442 are the former `Planing` rows that M1 repaired. They now take part in planning replication, which is INT-4 as intended.

### 4. INT-2: shared-cluster trainees lock (FN-008)

The probe used temporary `submissions` rows, marked `modification_justification = 'e2e-INT2-probe'` and deleted afterwards. The lock flag is `.clusterSubmitted[isSubmit]`, and a locked cluster also has its participant inputs disabled.

| Unit / phase | Planning-cycle submission | Reporting-cycle submission | Observed | Expected |
|---|---|---|---|---|
| 45 Progress 430, deliverable 24930 | 102077 (Theme 2), probe | 102077, 102082, 102084 (real) | 0 of 12 clusters locked, 0 of 96 inputs disabled, no "Cluster submitted." label | Unlocked: progress exemption |
| 45 AR 431, deliverable 24930 | same | same | Theme 1, Theme 2, Zambia locked; 12 inputs disabled | Locked in reporting (BUT clause) |
| 47 Progress 445, deliverable 27310 | 102093, probe | 102093, probe | `isSubmit="false"`; inputs enabled | Unlocked: progress exemption |
| 47 Reporting 446, deliverable 27310 | same | same | `isSubmit="true"`, "Cluster submitted." shown, inputs disabled | Locked in reporting |

Positive control: with the Planning probe in place, the plan-phase description page showed "…was submitted on December 14, 2026", so `isSubmit()` really was true in the planning cycle. The unlocked state in progress is therefore the exemption at work, not a probe that had no effect.

Evidence: `html/int2_430.html`, `html/int2_431.html`, `html/int2b_47_445.html`, `html/int2b_47_446.html`, `shots/AICCRA_III-445-INT2-fullpage.png`, `shots/AICCRA_III-446-INT2-fullpage.png`.

### 5. Findings

| # | Finding | Classification | User-visible | Blocks prod? |
|---|---|---|---|---|
| F1 | `ERROR InstantiatingNullHandler - Could not create and/or set value back on to object` → `ConversionNotSupportedException: … rest.controller.v2.controllist.ExpectedStudies … to required type … for property 'expectedStudies'`. 30 occurrences, on study and deliverable saves. When Struts' `InstantiatingNullHandler` builds a model object, `SpringObjectFactory.autoWireBean` autowires it by name, and the REST bean `expectedStudies` matches a property of the same name. The save still persisted every time | PRE_EXISTING (reasoned: the branch diff touches no Struts or Spring configuration, no model class, and none of the actions involved. Not reproduced on a staging instance) | No (log only) | No |
| F2 | `WARN HibernateAuditLogListener … Could not load a lazy relation, so the audit record …` (`UnknownEntityTypeException: Activity$HibernateProxy`), 2 occurrences, on activity saves. The save persisted | PRE_EXISTING (`HibernateAuditLogListener`, `ProjectActivitiesAction` and `ActivityManagerImpl` are not in the diff) | No (audit record is incomplete) | No |
| F3 | The i18n string `project.oicrList.redesign.continued=OICR {0} continues in AR {1}` (`global.properties:3690`, used at `projectStudies.ftl:75`) hardcodes `AR`. After M2, an AICCRA_III user who continues an OICR sees "continues in AR 2026", while that unit's reporting phase is now called **Reporting** | PRE_EXISTING (the same line is on `origin/staging`), but INT-1 is what exposes it. It is the only `AR`/`AWPB` + year/placeholder literal in `global.properties`, and `aiccra3.properties` does not override it | Yes, a toast text on unit 47 | No; a cosmetic follow-up (derive the name from the phase, or override it in `custom/aiccra3.properties`) |
| — | `DeliverableMetadataByWOS … Clarisa WOS fetch failed` (56) | ENV (an external service called on a page load) | No | No |
| — | Data-quality note: project 102077 has up to 9 active copies of the same activity in phase 430 ("88 activities" in Progress), left by earlier duplicate replication. A save in one phase updates only the matched row | PRE_EXISTING data | Yes, on that cluster | No |

**Leader's known open items, as checked in the browser:**
- **`actualPhase.upkeep` read directly** at `deliverableList.ftl:32` and `projectDeliverable.ftl:32`. Not a user-visible defect. The expression is guarded by `(...)!false`; the FAIR legend and the dissemination tabs render correctly in all six phases, and no FreeMarker error appeared. It is a consistency clean-up only, since it reads the field rather than `progressPhase`.
- **`ProjectExpectedStudyInfoManagerImpl:173-175`** decides by `getDescription()`. In the browser the study year/tag replication behaves as described in §3; after M1 the descriptions are consistent, so its result equals `isPlanningPhase() || isProgressPhase()` / `isReportingPhase()`. No user-visible defect.
- **`PhaseNameSiteTruthTableTest` row `ProjectSubmissionAction:304`**: code only, not checked in the browser (as instructed).

No **PRODUCT_BUG** was found.

### 6. DB changes made in `zz_ptu_prod` and their reversal

| Change | Reverted? |
|---|---|
| `phases` 430: visible 0→1, editable 0→1 | Yes, back to 0 / 0 |
| `phases` 431: editable 0→1 (visible stayed 1) | Yes, back to 1 / 0 |
| `phases` 445, 446: visible 0→1, editable 0→1 | Yes, back to 0 / 0 |
| `submissions`: 3 probe rows (102077 Planning 2026; 102093 Planning 2026; 102093 Reporting 2026) | Yes, deleted (0 rows left with the marker) |
| Test data written through the UI: `e2e…` suffixes on activity 24918 / 24925 / 33800 and their replicas; study 3548 `scope_comments`; deliverable 24930 description and metadata element 21; innovation 1557 / 1775 narrative; new deliverable 27310 and OICR 3750 with their replicas; `locationGlobal` toggled and restored | Left in place. This is the throwaway copy; it is not phase configuration |

Original phase values were captured before any change in `e2e/phases_orig.tsv`, and the final state was re-queried after the revert: 430 = 0/0, 431 = 1/0, 445 = 0/0, 446 = 0/0. No schema other than `zz_ptu_prod` was written.

### 7. Mail

- `grep -c "was sent after" cargo.log` = **0**.
- Lines matching `SendMail|Sending email|MailException|javax.mail|jakarta.mail|SMTP` = **0**, both in the whole log and since the test started (line 9909).
- No submission or notify action was triggered.

### 8. Verdict from the test angle

**Safe to promote, from the browser E2E angle.** Every covered screen renders in all six phases of both units with no server or FreeMarker error that this branch introduced. Every save round trip persisted. The phase-dependent fields, required markers, tabs and read-only locks behave the same way in the matching phases of AICCRA and AICCRA_III. AICCRA keeps AWPB / Progress / AR, and AICCRA_III shows Planning / Progress / Reporting. INT-2 holds in both units, including its negative clause (reporting stays locked). Replication stays forward-only.

Recommended follow-up, not a release blocker: fix the F3 string for units after AICCRA.

```text
STATUS: PASS
SUITE: e2e
COMMAND: curl render sweep (e2e/sweep.sh) + Playwright save round trips against http://localhost:8080/marlo-web (zz_ptu_prod)
EVIDENCE: 48 sweep renders (8 screens x 6 phases) + 13 targeted re-renders, 0 branch-attributable server errors; 38 saves (35 value round trips + 3 empty saves), all persisted
COVERAGE:
- INT-1 / FN-006 phase names, unit 45 and 47 → phase selector + title → PASS
- FN-001/002 plan/progress/reporting answers on screens → activities, contributions, study, deliverable, innovation markers → PASS
- FN-008 / INT-2 progress exemption (+ BUT reporting locked) → deliverable 24930 (45), 27310 (47) with probe submissions → PASS
- FN-009 cycle strings → section_statuses Planning/0, Planning/1, Reporting/0 → PASS
- NF-001 no regression on save → 38 saves → PASS
- Phase replication forward-only → activities 24918 chain, study 3548 → PASS
- Contributions form save → not in brief → GAP (not run)
```
