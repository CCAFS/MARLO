# Specificity Previews on the Parameters Screen — Execution Log

## 1. Document Control

| Item | Value |
|---|---|
| Spec ID | CHG-SPECPREV-001 |
| Spec path | `docs/specs/changes/specificity-previews/` |
| Branch / worktree | `feature/specificity-previews` in `../MARLO-specificity-previews` (base `792eeb7b7b`, on `origin/staging` `03def97401`) |
| Approval Mode | `gated` |
| Leader | Claude Code session, `opus` (T1) |
| Implementer / Reviewer | `.claude/agents/akili-implementer.md` (`sonnet`) / `.claude/agents/akili-reviewer.md` (`opus`, Read/Grep/Glob) |
| Persona state | `akili doctor --agents` v2.48.0 reports all four `.agents/` personas UNMARKED. Accepted by Kenji Tanaka, 2026-12-14: no `--fix` on a spec branch (constitutional change, pending on `staging`); the 60-call / 3-cycle bounds and the seven checkpoint fields are copied into every brief |
| Budget (design.md) | 7 tasks · ~580 prod + ~280 test + ~60 docs LOC · 11 review rounds |
| Started | 2026-12-14 |

## 2. Task Execution History

### CHG-SPECPREV-001-T01 — Metadata loader, value class and consistency test

- **Final status:** PASS · **Date:** 2026-12-14 · **Implementer attempts:** 1
- **Requirements covered:** FN-003 (unknown area → Other), FN-007, FN-008, OPS-001, UI-001 (labels)
- **Skills assigned:** `marlo-verify`, `tdd`, `error-handling-patterns` (task defaults, no deviation) · **Effort:** medium

#### Attempt 1

- **Files changed:**
  - `marlo-web/src/main/resources/specificities/specificity-metadata.json` (new, 10 lines)
  - `marlo-web/src/main/java/org/cgiar/ccafs/marlo/utils/specificity/SpecificityMetadata.java` (new, 234 lines)
  - `marlo-web/src/main/java/org/cgiar/ccafs/marlo/utils/specificity/SpecificityMetadataLoader.java` (new, 125 lines)
  - `marlo-web/src/test/java/org/cgiar/ccafs/marlo/utils/specificity/SpecificityMetadataTest.java` (new, 220 lines, 11 tests: cases a–j plus `validFixturePasses`)
  - `marlo-web/src/main/resources/global.properties` (+17: 11 `marloParameters.area.*` + `other`, 5 `marloParameters.effect.*`)
- **Implementer verification:** clean compile exit 0 (2434 marlo-data, 1079 marlo-web, 171 test files); Checkstyle 8.18 `delta=0` on the three new Java files; `mvn -q -o -pl marlo-web -am test -Dtest=SpecificityMetadataTest` → `Tests run: 11, Failures: 0, Errors: 0, Skipped: 0`; `i18n-check.sh` no FIX findings (no `'` or `{` in the 17 lines).
- **Falsifier reds (verbatim, run before the `a_…`→`caseA…` rename required by Checkstyle `MethodName`; only names changed afterwards):**
  1. Checker skips the pair rule →
     `d_loneOnImageFails(org.cgiar.ccafs.marlo.utils.specificity.SpecificityMetadataTest)  <<< FAILURE!`
     `java.lang.AssertionError: problems: [] expected:<1> but was:<0>`
  2. Lookup applies the `crp_`→`system_` relabel →
     `j_lookupIsByStoredKey(org.cgiar.ccafs.marlo.utils.specificity.SpecificityMetadataTest)  <<< FAILURE!`
     `java.lang.AssertionError: crp_has_contact_point must find its entry`
  3. Loader rethrows →
     `h_malformedJsonGivesEmptyMetadata(...)  <<< ERROR!` `java.lang.IllegalStateException: com.fasterxml.jackson.core.io.JsonEOFException: Unexpected end-of-input: expected close marker for Array ...`
     `g_missingResourceGivesEmptyMetadata(...)  <<< ERROR!` `java.lang.IllegalStateException: java.io.IOException: resource not found`
     (an error, not an assertion failure: the thrown exception is the defect under test.)
- **Evidence re-run (Leader-inline, after the worker reported):** `mvn -q -o -pl marlo-web -am test -Dtest=SpecificityMetadataTest -DfailIfNoTests=false` → exit 0, `Tests run: 11, Failures: 0, Errors: 0, Skipped: 0`; `checkstyle.sh --baseline` → `HEAD=0 working tree=0 delta=0`; `i18n-check.sh` → no FIX findings. **VERIFIED.**
- **Reviewer verdict:** `STATUS: PASS` (opus, lens checklist) — conforms to FN-003/007/008, OPS-001, UI-001 and design §2, §3, §11, DD-1/DD-2; checker lives in the test per §2; one ERROR per failure path, one WARN per load; exact-key `Map.get`; 11 area codes in §3 order without `other`; fixtures differ from the valid base by exactly one defect (`assertOneProblemNaming`).
- **runtime events:** none
- **spawns:** Implementer 17 calls, 133,526 tokens, ended complete; Reviewer 8 calls, 66,415 tokens, ended complete
- **ADVISORY (recorded, not gating):**
  - RELIABILITY: `check()` skips every image check when `src/main/webapp/global/images/specificities` is absent; once images ship (T06), a wrong path would pass silently — assert the directory exists in case (a) then.
  - RELIABILITY: in `load(String)`, a `close()` failure after a good parse discards the metadata and logs WARN instead of ERROR.
  - RESILIENCE: the checker does not reject `other` listed in `areas` (design §3 forbids it); `getAreaOrder()` would then return two *Other* groups.
  - READABILITY: no fixture for a missing `marloParameters.effect.*` label (the checker handles it; outside the task's case list).
  - RISK: no test pins "exactly one ERROR / one WARN"; AC-006 checks it at screen level later.
- **Decisions made / assumptions (Implementer, verbatim in substance):** `SpecificityMetadata.find` returns `Optional<Entry>`; pair rule is `previewKeys(Predicate<String> imageExists)` where the predicate takes a file name such as `k-off.png`; loader exposes `load()`, `load(String)`, `load(InputStream, String)` and never throws; unknown-area and unknown-effect WARN is one line listing both key sets; an explicit `other` area in the JSON counts as unknown in the test checker; the images folder does not exist yet and is treated as empty; case (j)'s `crp_has_contact_point` entry is an in-test fixture.
- **Issues encountered:** Checkstyle `MethodName` rejected `a_xxx` test names → renamed `caseA…`.
- **Running totals vs budget:** tasks 1/7 · LOC prod 386 (~580 budget) · test 220 (~280) · docs 0 (~60) · review rounds 1/11. Not exceeded. Note: T01 alone used 67 % of the prod LOC budget and 79 % of the test budget while FTL/JS/CSS/getters are still ahead — overrun likely by T03/T04; the tripwire will stop the run there if it fires.
- **Final verification:** green.

### CHG-SPECPREV-001-T02 — Action getters

#### Attempt 1 — Reviewer FAIL

- **Files changed:** `marlo-web/src/main/java/org/cgiar/ccafs/marlo/action/superadmin/CrpParametersAction.java` (+36: imports, field `specificityMetadata`, `getSpecificityMetadata()`, `getSpecificityPreviewKeys()`, private `previewImageExists`); `marlo-web/src/test/java/org/cgiar/ccafs/marlo/utils/specificity/SpecificityMetadataTest.java` (+20: cases k, l)
- **Implementer verification:** clean compile exit 0; Checkstyle delta 0; `SpecificityMetadataTest` 13/13.
- **Falsifier (`&&`→`||` in `previewKeys`), Leader re-run:** `Tests run: 13, Failures: 2` — `caseKPreviewNeedsBothImages ... java.lang.AssertionError: only OFF present must be excluded` and `caseDLoneOnImageFails ... java.lang.AssertionError: problems: [] expected:<1> but was:<0>` (the T01 checker reuses `previewKeys`); reverted → 13/13. **VERIFIED.**
- **Reviewer verdict:** `STATUS: FAIL` (opus, checklist). Verbatim issue:
  1. **Discovered Issue:** `getSpecificityPreviewKeys()` recomputes the set on every call. The task text only requires memoising `getSpecificityMetadata()`, but design §12 also requires memoising the preview-key result. This matters because design §5.2 has the FTL check each row with "the stored key is in `action.specificityPreviewKeys`". Struts/FreeMarker calls a getter each time the template reads it. So each Specificities row triggers about 2 × (keys with metadata) `getResource` lookups. With about 100 rows and entries, that is roughly 20,000 lookups per render, against the documented ceiling of about 200. T03 could avoid this by assigning the value once in the FTL, but that would make the action depend on the template to meet §12. The contract belongs on the action's getter.
     **Violated Rule:** `design.md` §12: "Preview-key detection is up to 2 × (number of keys with metadata) `ServletContext.getResource` lookups per render, which are in-memory lookups in the WAR. The result is memoised per request."
     **Remediation Suggestion:** Add a field `private Set<String> specificityPreviewKeys;` and compute it lazily in `getSpecificityPreviewKeys()`, the same way `specificityMetadata` is handled. Struts creates a new action instance per request, so this is memoised per request and not across requests, which keeps DD-2 intact. Do not add a setter. The Javadoc should state the memoisation. Keep `prepare()` and `save()` untouched. Re-run the gates.
- **Leader note:** the private helper `previewImageExists` exceeded the Leader's own brief narrowing ("imports, one field, two getters"); the Reviewer judged it in scope against the task text. Accepted.
- **runtime events:** none
- **spawns:** Implementer 11 calls, 95,245 tokens, ended complete; Reviewer 6 calls, 52,201 tokens, ended fail

#### Attempt 2 — PASS (rework, effort high)

- **Files changed:** `CrpParametersAction.java` only — field `specificityPreviewKeys`; `getSpecificityPreviewKeys()` now lazy and memoised per action instance (= per request); Javadoc states it. Tests unchanged from attempt 1.
- **Implementer verification:** clean compile exit 0; Checkstyle delta 0; hygiene ok; `SpecificityMetadataTest` 13/13; falsifier (`&&`→`||`) red again: `caseKPreviewNeedsBothImages ... java.lang.AssertionError: only OFF present must be excluded` (+ `caseDLoneOnImageFails`); restored.
- **Evidence re-run (Leader-inline):** `mvn -q -o -pl marlo-web -am test -Dtest=SpecificityMetadataTest -DfailIfNoTests=false` → exit 0, `Tests run: 13, Failures: 0, Errors: 0, Skipped: 0`; `checkstyle.sh --baseline CrpParametersAction.java` → `delta=0`; `git diff marlo-web | grep "prepare\|save("` → only the unchanged context line `public void prepare() throws Exception {`. **VERIFIED.**
- **Reviewer verdict:** `STATUS: PASS` (opus, checklist) — whole file checked against T02: both getters lazy per instance (DD-2, §12), pair rule via `previewKeys` + `ServletContext.getResource` (FN-006, DD-3), no setters (SEC-002), `prepare()`/`save()` read in full with nothing of this feature, null-safe log argument. ADVISORY: none.
- **runtime events:** none
- **spawns:** Implementer 10 calls, 86,117 tokens, ended complete; Reviewer 6 calls, 45,440 tokens, ended complete

**T02 summary**
- **Final status:** PASS · **Date:** 2026-12-14 · **Implementer attempts:** 2 (attempt 1 Reviewer FAIL on design §12 memoisation)
- **Requirements covered:** FN-006, NF-001, SEC-002
- **Skills assigned:** `marlo-verify` (task default) · **Effort:** medium → high on rework
- **Decisions made:** private helper `previewImageExists(String)` resolves `/global/images/specificities/<file>` via `ServletActionContext.getServletContext().getResource`; null context or `MalformedURLException` (logged WARN) means absent.
- **Assumptions (Implementer):** the action getters themselves have no unit test (no Struts context in the suite); the pair rule is covered through `previewKeys`.
- **Running totals vs budget:** tasks 2/7 · LOC prod 427 (~580) · test 240 (~280) · docs 0 (~60) · review rounds 3/11. Not exceeded.
- **Final verification:** green.

### Pre-flight — AC-005 baseline (Leader, 2026-12-14)

- **Instance:** second local instance from this worktree on `http://localhost:8081/marlo-web/` (cargo ports 8081 / 8444 / 8206 / 8010 set **temporarily** in `marlo-web/pom.xml`, marked `git update-index --skip-worktree`; revert and clear the flag before the branch is merged). Gitignored `marlo-dev.properties`: DB `zz_specprev`, own autosave folder, mail host/backup at `127.0.0.1:1`.
- **DB:** `zz_specprev`, copy of the local AICCRA schema at `V2_6_0_20261130_1534`; table / view / routine / `custom_parameters` counts equal to the source.
- **Result:** `probes/baseline-save.md` — two runs (AICCRA open; AICCRA then AICCRA_III open). Each save of one changed Specificities value updated exactly one `custom_parameters` row and nothing else (no insert, no soft delete, no `modified_by` / `active_since` change, `auditlog` unchanged). `probes/baseline-names.txt` — 1744 sorted `name="crps[…]"` attributes from the server HTML (872 per block), the T03 reference.
- **Finding for T03 / T07:** the Global Unit blocks are an accordion (opening one closes the other). "Second block expanded" was run as both blocks opened in sequence. Recorded, no spec change.
- **Mail:** `was sent after` = 0. Probe files scrubbed for emails, names, home paths and credentials (hard rule 12): no hits.

### CHG-SPECPREV-001-T03 — FTL: grouped Specificities tab, chips, preview markup

- **Final status:** PASS · **Date:** 2026-12-14 · **Implementer attempts:** 1
- **Requirements covered:** FN-001, FN-002 (count markup, initially expanded), FN-003, FN-004, FN-006 (markup only — no images until T06), FN-008, DA-002, UI-001, UI-002, UI-003, UI-004 (hook)
- **Skills assigned:** `impeccable-bridge`, `marlo-verify` (task defaults) · **Effort:** high (Leader raised from the medium default: form-binding risk)

#### Attempt 1

- **Files changed:** `marlo-web/src/main/webapp/WEB-INF/global/views/superadmin/marloParameters.ftl` (+109/−1); `marlo-web/src/main/resources/global.properties` (+9); `marlo-web/src/test/java/org/cgiar/ccafs/marlo/action/superadmin/MarloParametersTemplateParseTest.java` (new, 126 lines, 4 tests). No CSS/JS changed → cache params unchanged (bump owed when T04/T05 land).
- **Implementer verification:** clean compile exit 0; Checkstyle delta 0 on the new test; `Tests run: 17, Failures: 0, Errors: 0` (13 + 4); `i18n-check.sh` no FIX; hygiene ok; Settings/Roles: only removed line re-emitted with an `[#if hasPreview]` insert; offline harness rendered Settings and Roles panes byte-identical HEAD vs new for both blocks.
- **Parse-test falsifier red (Implementer, verbatim):** `theParametersScreenParses ... java.lang.AssertionError: marloParameters.ftl does not parse, so the screen cannot load: Syntax error in template "/WEB-INF/global/views/superadmin/marloParameters.ftl" in line 174, column 11: Encountered "[/#list]", but at this place only this can be closed: "#if".` Restored → green. Extra test `everyRowKeepsTheIndexOfTheFullParameterList` red with `index=row_index`: `AssertionError: parameterMacro must keep index=crpParameter_index, the form field names derive from it: [@parameterMacro ... index=row_index crpIndex=index/]`.
- **Evidence re-run (Leader, live, non-author):**
  - `mvn -q -o -pl marlo-web -am test -Dtest='MarloParametersTemplateParseTest,SpecificityMetadataTest'` → exit 0, `Tests run: 17, Failures: 0, Errors: 0, Skipped: 0`; `i18n-check.sh` → no FIX; `checkstyle.sh --baseline` → delta 0.
  - 8081 instance repackaged and restarted with T03 (only the instance whose cwd is this worktree; 8080 untouched). Full server HTML of `/superadmin/marloParameters.do`, both Global Unit blocks present: **1744** `name="crps[…]"` attributes; sorted list **identical** to `probes/baseline-names.txt` (1744 lines each). 4 `spec-group` sections (Innovations + Other per block), 0 preview buttons (no images yet).
  - **Name-list falsifier (live red, observed in T03):** line 142 `index=crpParameter_index` → `index=areaCode_index`, repackaged + restarted → sorted list vs baseline: `diff` exit 1, **2720** differing lines (first: `< crps[0].parameters[0].id` missing). Reverted, redeployed the real T03.
  - **VERIFIED.**
- **Reviewer verdict:** `STATUS: PASS` (opus, full, lens checklist) — no new control carries a `name` (DA-002); every row in exactly one group, Other last, empty groups suppressed; `aria-expanded` / `aria-controls` ids exist and are unique across blocks; stored key for lookups/URLs, display key only for label and alt `{0}` (FN-008); all new strings keyed; the two extra keys fill UI-001's "all filter-bar text keyed" and add no behaviour; inline `display:none` matches existing file practice and §5.3.
- **ADVISORY (recorded, not gating):**
  - RELIABILITY: `updateParametersIndexes()` (`marloParameters.js:172-178`) renumbers rows by DOM order; with grouped tables that would remap values to the wrong parameters. No caller today. A guard comment fits T04.
  - READABILITY: the `:` after "Appears in" is hardcoded (`marloParameters.ftl:254`).
  - RESILIENCE: the view calls `Optional.isPresent()` / `get()` directly; works under BeansWrapper (live render confirmed).
  - RISK: FN-006 is markup-only until T06 images land; keep AC-004 open until T05 + T06.
- **Decisions made:** the live name-list check and its falsifier were run by the Leader (the Implementer was barred from restarting Tomcat); Implementer added i18n keys `marloParameters.filter.search` and `marloParameters.preview.appearsIn` (Reviewer: within UI-001); alt text `{0}` = display key.
- **Design route evidence (Implementer):** `design-routing.md` → *Environment classification* row 3 ("`docs/ux-ui/design.md` defines tokens or components … | ENV-2"); Operate from `docs/ux-ui/design.md:315` (`superadmin/marloParameters.ftl | Operate`). Engine ready (0.1.18), skill `user-installed (4.11.0)`; `context` launcher call failed `spawnSync … EAGAIN` (not retried); finish review and MWG not run.
- **runtime events:** none
- **spawns:** Implementer 50 calls, 222,900 tokens, ended complete; Reviewer 15 calls, 73,824 tokens, ended complete
- **Running totals vs budget:** tasks 3/7 · LOC prod 545 (~580) · **test 366 (~280) — EXCEEDED by 86 (+31 %)** · docs 0 (~60) · review rounds 4/11.
- **Final verification:** green.

## Budget tripwire: after CHG-SPECPREV-001-T03 (2026-12-14)

- **Delta:** test LOC 366 against a budget of ~280 (+86, +31 %). Production LOC 545 against ~580 (94 % used) with T04 (JS), T05 (CSS) and T06 (JSON content for every key + images) still ahead, so production will also overrun.
- **Cause:** the test suite runs ~3× its own production code per falsifier-backed case — exactly the pattern in kaizen KZ-changes--partner-request-routing-specificity-1 (budget test LOC per gate-map case, ~25–30 each). The design budgeted ~280 for ~19 cases plus the parse test; T01 alone needed 220. T03 added a parse test with an extra index-pinning test (126 lines). Production: T01's value class (234) is larger than estimated; T06's JSON for ~87 keys is not yet counted.
- **Status:** run stopped for the user. Not auto-approved. No mandate widens pre-approval: an owner brief that says "never stop" or "treat every gate as approved" pre-approves routine gates only. The exceptions in `/akili-propose` Step 1 *Approval Mode* (HALT, Pivot, budget tripwire, `FATAL_FAIL`, `PRODUCT_BUG`, destructive actions) still stop, and the stop message quotes this sentence.

- **Resolution (Kenji Tanaka, 2026-12-14):** option 1 — budget enlarged, scope unchanged. `design.md` §17 amended (execute-time spec edit; no requirement meaning changed): production ~900, test ~450, docs ~60, review rounds 11. Carried as a named conformance check into the T04 Reviewer brief.


### CHG-SPECPREV-001-T04 — JS: combined filter, counts, toggles

- **Final status:** PASS · **Date:** 2026-12-14 · **Implementer attempts:** 1
- **Requirements covered:** FN-002 (counts, collapse), FN-005 (AND with search, counts follow, empty groups hidden only while a filter is active), FN-006 (toggle), DA-002 (hide only), UI-002 (keyboard, `aria-expanded`), UI-003 (Settings / Roles search unchanged)
- **Skills assigned:** `marlo-verify`, `impeccable-bridge` (task defaults) · **Effort:** high

#### Attempt 1

- **Files changed:** `marlo-web/src/main/webapp/global/js/superadmin/marloParameters.js` (+120/−10); `marlo-web/src/main/webapp/WEB-INF/global/views/superadmin/marloParameters.ftl` (+1/−1, JS cache param `?20260827` → `?20261214`).
- **Implementer verification:** `node --check` SYNTAX_OK; `cache-bust-check.sh` → `ok marlo-web/src/main/webapp/WEB-INF/global/views/superadmin/marloParameters.ftl:6 - ?20261214`; `git diff -U0 … | grep -nE "\.(remove|detach|empty|clone|html)\("` → no hits (the file keeps HEAD's `clone(true)` in `addParameter` and `$parent.remove()` in `removeParameter`; neither is wired on this view).
- **Evidence re-run (Leader, non-author):**
  - The same three commands re-run in the worktree: SYNTAX_OK; the same cache-bust `ok` line; grep exit 1 (no hits). **VERIFIED.**
  - **Live walkthrough** on the 8081 instance (`zz_specprev`), after DataTables had initialised. A **temporary fixture** was deployed for this walkthrough only and removed afterwards; it is not in the diff. It held four extra metadata entries (`cognito_auth_active`, `system_otp_login_active`, `system_password_login_active` → area `login`; `deliverable_melia_module_active` → `deliverables`) and the mockup images for `innovation_section_active`.
    - **Init:** 87 Specificities rows, 4 groups expanded, 1 preview button; the form held **1706** `crps[` elements, and that count stayed 1706 through every step below.
    - **AC-002:** the Login filter showed 3 rows, all carrying the Login chip; groups with no matching row were hidden. Adding the search `otp` left 2 rows, and the Login count read "2 of 3". Clearing restored 87 rows and every group. PASS.
    - **AC-003:** "Only enabled" showed 47 rows, all set to Yes. A hidden No row set to Yes became visible. A real click on Yes→No hid the row at once and updated the counts ("43 of 82"). PASS, with the spec tension recorded below.
    - **AC-004 (partial):** the Preview click set `aria-expanded=true`, showed both images with `naturalWidth>0`, the OFF/ON captions and alt text "Screenshot of the affected screen with innovation_section_active OFF|ON" (`loading=lazy`). A second click closed it. Only a key with both images has the control. The "Appears in" line is absent because the key does not exist yet (T06 content), so AC-004 stays open until T05 and T06.
    - **Keyboard:** Enter and Space toggle the group and the preview; `aria-expanded` flips and focus stays on the button.
    - **UI-003:** for Settings (`table-0-45`) and Roles (`table-2-45`), the search returned the same row sets as the staging algorithm for the terms `a`, `e`, `report`, `url`, `email`, `zzzz` and empty.
    - **Falsifier 1 (live, function replaced in the page):** combining search and effect with OR instead of AND gave Login + `otp` = 4 rows, including `system_otp_excluded_email_domains`, which has no Login chip → **RED**. Restored.
    - **Falsifier 2:** replacing `$row.hide()` with `$row.remove()` dropped the `crps[` count from 1706 to 1036 after the Login filter → **RED**. Restored.
    - **Clean-up:** fixture reverted, instance repackaged and restarted with the real T04, stale fixture images deleted from `target/marlo-web` and from the cargo copy (0 `specificities` entries left; the JSON in both jars carries 1 `"area"`). `was sent after` = 0.
  - **VERIFIED.**
- **Reviewer verdict:** `STATUS: PASS` (opus, full, lens checklist). Visibility is the AND of search, every selected effect and "Only enabled". Rows and groups only use `.show()` / `.hide()`. Counts come from `data('specVisible')`, so they are right in collapsed groups. Empty groups are hidden only while a filter is active. The radio handler is limited to the pane holding `.spec-filters`. Native buttons cover Enter and Space. Settings and Roles keep today's search. The count text is written with `.text()` from the server-rendered `data-pattern`. The `design.md` §17 budget amendment changes no requirement meaning.
- **ADVISORY (recorded, not gating):**
  - READABILITY / RISK: the fallback `'{0} of {1}'` (`marloParameters.js:132`) is hard-coded English. It never runs today, because the template always renders `data-pattern`.
  - RELIABILITY: under "Only enabled", a row with no radio is always hidden (§5.3 wording, Implementer assumption). Confirm category 2 holds only format-1 parameters, or note the rule in `agent-context.md` (T07).
  - EVIDENCE GAP: "Appears in" is re-checked in T06. DA-002's real gate is AC-005 save parity in T07; the `crps[` count is only a stand-in for it.
  - PROCESS: the FreeMarker parse-only gate was not re-run for the `.ftl` change. Reason: the change is one query-string literal (`?20260827` → `?20261214`) inside an attribute, and the live render on 8081 shows the template parses. `MarloParametersTemplateParseTest` runs again with T05.
- **Spec tension (for the gate):** AC-003 says the user "changes a row from No to Yes" while "Only enabled" is on. Under that filter a No row is hidden, so a user cannot reach it. Only the programmatic path could be shown. The amendment proposal goes to the user at this gate.
- **Decisions made:** the Leader added a guard comment above `updateParametersIndexes()` (T03 advisory; comment only, Reviewer confirmed). The live walkthrough and both falsifiers were run by the Leader, because the Implementer was barred from restarting Tomcat. Execute-time spec edit carried: `design.md` §17 Budget, amended 2026-12-14; it goes once more into the T05 Reviewer brief.
- **runtime events:** none
- **spawns:** Implementer — counts not recorded (lost at a context compaction before this entry was written; not estimated), ended complete; Reviewer 11 calls, 66,439 tokens, ended complete
- **Running totals vs budget (revised §17):** tasks 4/7 · LOC prod 666 (~900) · test 366 (~450) · docs 0 (~60) · review rounds 5/11. Within budget.
- **Final verification:** green.

- **Gate decision (Kenji Tanaka, 2026-12-15):** AC-003 amendment approved and applied to `requirements.md` (AC-003) and `tasks.md` (T04 walkthrough line). Execute-time spec edit, carried as a named conformance check into the T05 Reviewer brief. Both amended clauses were already exercised in the T04 walkthrough (Yes→No hid the row at once; a row set to Yes became visible under the filter). Commit approved.

### CHG-SPECPREV-001-T05 — CSS: scoped styles

- **Final status:** PASS · **Date:** 2026-12-15 · **Implementer attempts:** 2
- **Requirements covered:** UI-002 (chips readable without colour: text label + 1px border + weight 600; contrast 6.98:1), UI-004 (images capped at 480 px)

- **Skills assigned:** `impeccable-bridge`, `marlo-verify` · **Effort:** medium (attempt 1)

#### Attempt 1 — FAIL

- **Files changed:** `superadmin.css` (+196/−0, one block headed `@akili-spec changes/specificity-previews`); `marloParameters.ftl` line 11 (`superadmin.css?20260827` → `?20261215`).
- **Implementer verification:** cache-bust `ok … marloParameters.ftl:11 - ?20261215`; 28 selectors, all `.crpParameters`-prefixed; chip contrast 6.98:1 / 7.43:1.
- **Evidence re-run (Leader, live 8081 with a temporary fixture since removed):** cache-bust line identical; no added selector line without `.crpParameters`; in-browser 26 `spec-` rules all scoped. `MarloParametersTemplateParseTest` 4/4 green. Specificities at 1366 and 1024 CSS px (dpr 1): document overflow 0, preview inside its cell (628 ≤ 650; 436 ≤ 458), images ≤ 480 (a 1400-px image rendered 298), group bodies and filter bar no overflow, chips inside their cells, `crps[` names 1744. Global Units: old vs new CSS swapped in the same DOM, computed-style fingerprint over 33,497 elements equal at both widths; Settings + Roles panes equal. Sensitivity probe (`.blockTitle{padding-top:1px}`) changed the fingerprint. **Falsifier finding:** the task's falsifier is inert on Global Units — every spec selector, unscoped, matches 0 elements there. **VERIFIED.**
- **Reviewer verdict (verbatim issue):** `STATUS: FAIL` — 1. Discovered Issue: every color and radius literal in the 196 added lines duplicates a `--marlo-*` token defined in `marlo-redesign.css` (`#015c7d` = `--marlo-brand-dark` :20, `#f2f9fc` = `--marlo-brand-tint` :22, `#1f2a37` = `--marlo-ink` :27, `#4b5563` = `--marlo-text` :28, `#fafbfc` = `--marlo-surface-alt` :35, `#e5e9ef` = `--marlo-border` :42, `999px` = `--marlo-radius-pill`, `4px` = `--marlo-radius-xs`); the tokens load on every page via `header.ftl:51`. Violated Rule: `docs/ux-ui/design.md` §7 line 421 ("Module specs MUST consume the tokens below and not introduce parallel palettes (§7.5)") and line 685 (DD-10 "no new copies"). Remediation: replace each literal with its `var(--marlo-*)` token; keep `#fff`/`3px` only where no token exists; re-run the width checks, the Global Units fingerprint and quote the cache-bust line.
- **ADVISORY:** hover and open preview toggle share one style; `width:100%` upscales 300-px captures to 416 at 1024 (T06 should capture ≥ 480 px or prefer `max-width:100%`); budget likely to trip at T06 (prod 863 vs ~900); AC-003 amendment keeps FN-005's meaning; inert falsifier = test-design gap, kaizen candidate, not a user stop; the floating Save button covering a radio and stacked radios at 1024 predate T05.
- **spawns:** Implementer 11 calls, 110,016 tokens, ended complete; Reviewer 19 calls, 72,707 tokens, ended fail

#### Attempt 2 — PASS

- **Effort:** high (bumped after the FAIL).
- **Files changed:** `superadmin.css` (block edited in place; +199/−0 vs HEAD); `marloParameters.ftl` unchanged in this attempt (`?20261215`, same day).
- **Implementer:** literal → token: `#015c7d`→`--marlo-brand-dark`, `#f2f9fc`→`--marlo-brand-tint`, `#1f2a37`→`--marlo-ink`, `#4b5563`→`--marlo-text`, `#fafbfc`→`--marlo-surface-alt`, `#e5e9ef`→`--marlo-border`, `999px`→`--marlo-radius-pill`, `4px` radius ×3→`--marlo-radius-xs`, `#fff` ×2→`--marlo-surface`. No hex left; remaining literals are px lengths with no token in §7 (spacing, font sizes, 1px borders, 2px focus outline, 3px image radius, the 480px cap). `[advisory-grade]` hover split: `.spec-preview-toggle:hover` now uses `--marlo-brand-tint-hover`; only `[aria-expanded="true"]` gets the dark fill.
- **Evidence re-run (Leader, live 8081, non-author):** cache-bust `ok     marlo-web/src/main/webapp/WEB-INF/global/views/superadmin/marloParameters.ftl:11 - ?20261215`. Specificities block (2441 elements): attempt-1 vs attempt-2 CSS swapped in the same DOM, fingerprint over 24 computed properties equal at 1024 (355245783) and 1366 (−2140061274); pre-T05 CSS differs (1370066760), so the check sees these rules. Chip resolves to rgb(1,92,125) / rgb(242,249,252) / 999px under both (tokens load on this page). Document and filter-bar overflow 0. Global Units (33,497 elements) pre-T05 vs attempt 2 equal at 1366 (1180266630) and 1024 (1317416376). Preview panel not rendered in this run (no images without the fixture); covered by the text delta (literal→var + hover split) and attempt 1's live measurements. **VERIFIED.**
- **Reviewer verdict:** `STATUS: PASS` (opus, checklist) — every exact-match literal now a token (checked against `marlo-redesign.css` `:root` 13–112); §7 line 421 met; delta is token swaps + hover split only; same-specificity hover/expanded order keeps an open toggle dark; scoping intact; Global Units unchanged.
- **ADVISORY:** image radius 3px vs `--marlo-radius-xs` 4px — optional.
- **Decisions made:** the task falsifier ("drop the scope → Global Units changes") is inert on that screen: all 26 spec selectors, unscoped, match 0 elements there. Isolation is shown instead by the all-scoped check (grep + in-browser), equal fingerprints at both widths, and a sensitivity probe that does move the fingerprint. Kaizen candidate: a scope falsifier needs a selector that exists on the comparison screen. Not a user stop (Reviewer concurs).
- **Screenshots (attempt 1 CSS, renders identically):** `probes/t05-1366-filters-fixture.png`, `probes/t05-1366-preview-fixture.png`, `probes/t05-1024-filters-fixture.png` — 1366 and 1024 CSS px, dpr 1, no zoom, temporary fixture (removed; instance redeployed with the real JSON, no images).
- **Pre-existing (not T05):** the floating Save button can cover the "No" radio of a row; the Yes/No radios stack at 1024.
- **runtime events:** none
- **spawns:** Implementer 7 calls, 98,280 tokens, ended complete; Reviewer 6 calls, 49,121 tokens, ended complete
- **Running totals vs budget (revised §17):** tasks 5/7 · LOC prod 866 (~900) · test 366 (~450) · docs 0 (~60) · review rounds 7/11. Within budget, but T06 (metadata for every key + i18n "Appears in" + images) will very likely push production past ~900.
- **Final verification:** green.

### CHG-SPECPREV-001-T06 — Content: areas for every key, first preview batch

- **Final status:** PASS · **Date:** 2026-12-15 · **Implementer attempts:** 2 (attempt 1 in parts A and B)
- **Requirements covered:** CT-001 (85 keys, one area each), CT-002 (first batch of 4), SEC-001 / NF-002 (no personal data, images < 200 KB), UI-004 (crops ≥ 600 px), FN-006 ("Appears in" for each previewed key)
- **Skills assigned:** `marlo-verify` · **Effort:** medium
- **Leader narrowing:** attempt 1 split into part A (P-11, the area/effect assignment draft, `appearsIn` for `innovation_section_active`, test + falsifier) and part B (captures and image checks), which runs after the HITL pause.

#### Attempt 1, part A — complete, awaiting the HITL sign-off

- **Files changed:** `specificity-metadata.json` (+85/−1); `global.properties` (+1, `marloParameters.appearsIn.innovation_section_active`, confirmed from `menu-projects.ftl:58` and `dashboard.ftl:382`). Review table: `probes/t06-area-assignment.md` (85 rows, 16 low-confidence).
- **P-11 settled (Implementer):** the task's literal regex finds 49 distinct keys in the migrations. It undercounts, because many seeds use other INSERT shapes (column lists, `INSERT … SELECT`, 2017-baseline keys). DB command: `/tmp/sp-q.sh <db> -e "SELECT DISTINCT \`key\` FROM parameters WHERE category=2 AND format=1"`. Results: `zz_specprev` 85 keys / 259 rows; `aiccradb` 81 keys / 246 rows (a strict subset). Keys only in a database: none, every one of the 85 appears in the migration text. Removed or renamed keys present only in old migrations: 11, not assigned. Repository set = 85.
- **`tip_*`:** kept. `feature/remove-tip-module` is not merged into `origin/staging`.
- **Verification (Implementer):** `Tests run: 17, Failures: 0`; falsifier: `notAnArea` on `innovation_section_active` → `AssertionError: real metadata, global.properties and images are inconsistent: [unknown area for key innovation_section_active: notAnArea]`, reverted → green; `i18n check: no FIX findings`; JSON valid.
- **Evidence re-run (Leader):** JSON has 85 keys; `comm -3` against the `zz_specprev` key list printed nothing (the sets are identical); `mvn -q -o -pl marlo-web -am test -Dtest='SpecificityMetadataTest,MarloParametersTemplateParseTest'` → exit 0, `Tests run: 17, Failures: 0, Errors: 0, Skipped: 0`; `i18n check: no FIX findings`; numstat 85/1 + 1/0. **VERIFIED.**
- **Gap noted by the Implementer:** case (a) checks that declared areas are valid, not that every key has an entry. CT-001 completeness rests on the `comm` check above.
- **spawns:** Implementer 19 calls, 123,758 tokens, ended partial (part B owed by design)

## Budget tripwire: during CHG-SPECPREV-001-T06 (2026-12-15)

- **Delta:** production LOC 952 against the revised ~900 (+52, +6 %). Test 366 (~450), review rounds 7 (11), tasks 5 of 7.
- **Cause:** the metadata JSON for the 85 keys (+85) on top of T05's CSS (~199 against a ~90 estimate). Still ahead: `appearsIn` keys for each further preview key (~1 line each), the image files (binary, not counted), T07's docs, and the `pom.xml` revert.
- **Status:** run stopped for the user. Not auto-approved. No mandate widens pre-approval: an owner brief that says "never stop" or "treat every gate as approved" pre-approves routine gates only. The exceptions in `/akili-propose` Step 1 *Approval Mode* (HALT, Pivot, budget tripwire, `FATAL_FAIL`, `PRODUCT_BUG`, destructive actions) still stop, and the stop message quotes this sentence.
- **Pending at the same stop:** (1) sign-off of the area assignment (CT-001, Q2); (2) the first-batch preview list (CT-002, Q1), which the tasks gate never decided.
- **Resolution (Kenji Tanaka, 2026-12-15, "sí a todo"):**
  1. Budget: production cap raised to ~1000, scope unchanged. Recorded in `design.md` §17 (execute-time spec edit).
  2. Area assignment signed off with three changes: a new area `oicrs` holding the four `oicr_*` keys (recorded in `design.md` §3, execute-time spec edit, no requirement meaning changed: CT-001 still assigns one area per key); `crp_project_page` → `projects`; `partner_requests_to_clarisa` → `projects`. All other rows stand. `crp_lessons_active` gets the `email` effect only if `SendEmails` is shown to change an email; `crp_multiple_coa` is to be noted in `agent-context.md` as having no reader found.
  3. First preview batch (Q1 / CT-002): `innovation_section_active`, `homepage_timeline_active`, `homepage_hide_section_map`, `deliverable_melia_module_active`. Each is captured by toggling the real value on the throwaway DB, at ≥ 480 px, with role and phase recorded.

#### Attempt 1, part B — FAIL (after the sign-off)

- **Files changed:** `specificity-metadata.json` (area `oicrs` added after `innovations`; four `oicr_*` → `oicrs`; `crp_project_page`, `partner_requests_to_clarisa` → `projects`; four previewed keys; +86/−2 vs HEAD in total); `global.properties` (+4: `marloParameters.area.oicrs`, `appearsIn` for `homepage_timeline_active`, `homepage_hide_section_map`, `deliverable_melia_module_active`); 8 PNGs under `marlo-web/src/main/webapp/global/images/specificities/`; `docs/specs/domain/parameters/agent-context.md` (new "Specificity Preview Images" section); `design.md` §3 and §17 (execute-time edits, see Decisions).
- **Capture method:** AICCRA (45), Reporting 2026 (phaseID 431), super admin, on the throwaway DB `zz_specprev`. States: A (current values), B (`homepage_timeline_active`, `innovation_section_active`, `deliverable_melia_module_active` = false), C (`homepage_hide_section_map` = true). Each state was set by toggling `custom_parameters` and logging in again, because the session caches specificities. Element counts confirmed each state: B schedule 0 / banner 1 / MELIA 0 / Innovations 0; C schedule 1 / banner 0. Values were restored afterwards (ids 2191, 2209, 2210 back to `true`; 2339 back to `false`) and auditlog is unchanged at 961. Crops: `#secondaryMenu` of cluster C102076 at deviceScaleFactor 2; the top 600 px of `.marlo-content` at a 1366 viewport; the "Contribution" card of deliverable D24545. `homepage_hide_section_map-off.png` is byte-identical to `homepage_timeline_active-on.png` (both are state A), as documented in `agent-context.md`.
- **Image falsifier (Leader):** removing `homepage_timeline_active-on.png` → `AssertionError: … [key homepage_timeline_active has only one of its two preview images]`, `Failures: 1`. With the file restored: `Tests run: 17, Failures: 0`.
- **Evidence re-run (Leader, non-author):**
  - `mvn -q -o -pl marlo-web -am test -Dtest=SpecificityMetadataTest,MarloParametersTemplateParseTest -Dsurefire.failIfNoSpecifiedTests=false` → `Tests run: 17, Failures: 0`. i18n check clean. JSON has 85 keys.
  - Repackaged and redeployed on 8081. All 8 image URLs return HTTP 200. (An earlier 404 came from Leader test URLs with a wrong path; the app was fine.)
  - Live, AICCRA block, Specificities tab: 4 Preview buttons. All 8 images load at their natural sizes (innovation 600×1098 / 600×1176, dashboard 1121×600, MELIA 834×525 / 834×630) and render at 247 px each, OFF and ON side by side. "Appears in" text shows for all 4 keys. Visible groups: Projects, Deliverables, Innovations, OICRs, Funding sources, Impact pathway, Feedback, Home, Login, Emails, Reports, System, Other.
  - Screenshot: `.playwright-mcp/t06-live-2.png` in the main checkout's scratch folder, not committed.
  - **VERIFIED.**
- **Reviewer verdict (verbatim issue):** `STATUS: FAIL` — 1. Discovered Issue: the user's sign-off condition is missing from the diff. Execution.md Resolution item 2 records the area assignment as approved with `crp_multiple_coa` "noted in `agent-context.md` as having no reader found". The `agent-context.md` hunk adds only the "Specificity Preview Images" section, and a grep for `crp_multiple_coa` returns nothing. Violated Rule: tasks.md CHG-SPECPREV-001-T06 Scope item 2 and Done when ("the assignment is signed off"); the sign-off was conditional and the condition is unmet. Remediation: add a short note in `agent-context.md` saying `crp_multiple_coa` has no code reader and that its `projects`/`screen` assignment comes from the description only, and that `crp_lessons_active`'s `email` effect is deliberately excluded. All 8 images were opened. Every state matches its flag; crops are legible and focused; no personal data is visible; sizes and widths are within limits. The §17 and §3 amendments both conform.
- **ADVISORY:**
  - The probe table still shows the draft from before the sign-off.
  - Test case (a) does not check that every key has an entry; CT-001 rests on the `comm` check.
  - The timeline ON image shows an empty 8-week grid with a fixed "Today" date. A recapture with visible bars would explain the flag better.
  - The two byte-identical copies must be recaptured together.
- **spawns:**
  - part B Implementer: count not recorded, lost when the context was compacted mid-task.
  - Reviewer: 17 calls, 68,926 tokens, ended fail.

#### Attempt 2 — PASS

- **Effort:** high (bumped after the FAIL).
- **Files changed:**
  - `docs/specs/domain/parameters/agent-context.md`: new "Specificity metadata notes" subsection before "## Boundaries". It records that `crp_multiple_coa` has no code reader, so its `projects` / `screen` assignment rests on the description only, and that `crp_lessons_active` deliberately carries no `email` effect.
  - `[advisory-grade]` `probes/t06-area-assignment.md`: header line saying the table is the pre-sign-off draft and naming the six changed rows.
- **Implementer verification:** baseline grep for `crp_multiple_coa` in agent-context.md → 0 hits; after the change → 2 hits (lines 253, 256). `SendEmails.java:101/192` only put `CRP_LESSONS_ACTIVE=true` into the session; the sole reader is `BaseAction.java:7719`. No test reads agent-context.md.
- **Evidence re-run (Leader):** the same grep → lines 253, 256. `grep -rln "multiple_coa\|MULTIPLE_COA" marlo-web/src marlo-data/src` → the 2 `APConstants.java` files, the JSON and 4 seed/description migrations; no Java/FTL/JS reader. **VERIFIED.**
- **Reviewer verdict:** `STATUS: PASS` (opus, checklist). The sign-off condition is met. Both notes match the code, and "the constant exists only in the two `APConstants.java` files" is accurate as a claim about code readers. The probe header names the right six rows. Earlier checks hold.
- **Decisions made:** two execute-time spec edits, both user-approved at the tripwire stop. `design.md` §17: the production cap is ~1000. `design.md` §3: area `oicrs` added. Neither changes what a requirement means.
- **runtime events:** none
- **spawns:**
  - Implementer: 4 calls, 76,938 tokens, ended complete.
  - Reviewer: 10 calls, 43,501 tokens, ended complete.
- **Running totals vs budget (revised §17):** 6 of 7 tasks done. Production LOC 959 (~1000): 866 + JSON 88 + properties 5. Test LOC 366 (~450). Docs 34 (~60): agent-context +30 and design.md 4. Review rounds 9 of 11. Within budget. The images are binary and not counted.
- **Forward pointers to T07:**
  - Revert the temporary `marlo-web/pom.xml` cargo ports and clear `skip-worktree` before the merge.
  - D2 metadata step in `agent-context.md`.
  - D3 pending item.
  - P-6 CDN check.
  - Save parity against the AC-005 baseline.
- **Final verification:** green.

## Pending items recorded by T07 (2026-12-15), for `/akili-archive` to write into the kaizen entry

- **D3 (enforcement of metadata upkeep, deferred epic).** Option B is the leaning: a test that scans the migrations and
  fails when a new specificity has no entry in `specificity-metadata.json`; it changes TRD MO-1 and needs lead review.
  Option A is a step in AGENTS.md's Specificity Implementation Guide. Neither is edited by this spec (D2); apply on `staging`.
- **P-6 (production image URLs).** Not settled: dev has not received the branch at the close of T07. Handed off
  (Kenji, 2026-12-15): after the branch reaches dev, confirm one `${baseUrlCdn}/global/images/specificities/<key>-off.png`
  returns 200. The local instance returns 200 for all 8 images (`cdn.url` empty).
- **Unrelated diff vs `origin/staging`:** `struts-superadmin.xml` shows a `tipManagement` action only on this branch
  because `origin/staging` moved; not a change of this spec.

### CHG-SPECPREV-001-T07 — Save parity, degraded mode, docs

- **Final status:** PASS · **Date:** 2026-12-15 · **Implementer attempts:** 1
- **Requirements covered:** DA-002 / AC-005 (both clauses), FN-007 / AC-006, FN-008 / AC-007, UI-003 + SEC-002 / AC-009 (code-level, gap recorded), AC-010 (T06 evidence), OPS-002, P-6 (handed off)
- **Skills assigned:** `marlo-verify` (`systematic-debugging` on standby, not needed) · **Effort:** high

#### Attempt 1 — PASS

- **Files changed:**
  - `probes/t07-parity-and-degradation.md` (new);
  - `docs/specs/domain/parameters/agent-context.md` (+26, OPS-002 subsection: the metadata file, the image naming rule, the optional "describe a new specificity" step, the preview catalog);
  - this file (the "Pending items recorded by T07" block: D3 and the P-6 hand-off).
  - No source change. AGENTS.md and the TRD are untouched (D2).
- **Implementer verification:**
  - **AC-005**, two runs on `zz_specprev` with the baseline's value changes (id 2192 false → true, unit 45; id 2298 true → false, unit 47, both blocks opened in sequence). Each run collapsed two groups, filtered to 1 of 87 rows, opened a preview and saved with 1744 `crps[` inputs. Each updated 1 row; 0 inserted, 0 soft-deleted, 0 `is_active` flips; `modified_by` / `active_since` unchanged; 1738 rows, `MAX(id)` 2868, `auditlog` 961. Both diffs equal the baseline row for row.
  - **Falsifier** (T04 mutation `$row.hide()` → `$row.remove()`, exploded JS only): inputs 1744 → 1056, **86 soft-deleted rows** (unit 45), `is_active = 0` 2 → 88. RED observed. The JS was reverted (`cmp` identical) and the DB restored from the pre-run dump (`cmp` equal to the Run 2 dump).
  - **AC-006:** with the JSON corrupt (a shadowing file) and with it removed (the entry deleted from the packaged jar, then a restart), the screen renders 87 rows under one "Other 87 of 87" group with 0 chips and 0 previews. One ERROR is logged per load, from `SpecificityMetadataLoader.java:84` (`LOG.error("Specificity metadata unavailable, every specificity falls under Other. Source: {}, cause: {}", …)`); the logged causes are `JsonParseException` and `IOException`. Save writes id 2192 in both states. WAR and jar were restored (`cmp`) and the shadow file deleted.
  - **AC-007:** the `system_has_contact_point` row sits in the `system` group with a `screen` chip, as in its metadata entry.
  - **AC-009:** Settings shows 10 rows and Roles 12, with no new elements. The FTL diff against `origin/staging` leaves the Settings/Roles branch untouched. `superAdminStack` is still on `marloParameters` (`struts-superadmin.xml:103`), and `NOT_AUTHORIZED` remains at `CrpParametersAction.java:208`.
  - **P-6:** handed off (Kenji, 2026-12-15), because dev has not received the branch.
  - Probe scrub: `grep -rnE "@|/Users/|ktanaka|password" probes/t07-*` → no matches.
- **Evidence re-run (Leader, non-author):**
  - DB `zz_specprev`: 1738 rows, `MAX(id)` 2868, 2 inactive; ids 2192 true, 2298 false, 2330 false and active; `auditlog` 961.
  - Exploded `marloParameters.js` `cmp`-identical to the source; no shadow JSON present.
  - After a fresh login the live screen shows 13 groups, 8 previews and 1744 `crps[` inputs, which equals `probes/baseline-names.txt`.
  - `NOT_AUTHORIZED` confirmed in the `save()` else-branch at `CrpParametersAction.java:208`.
  - **VERIFIED.**
- **Reviewer verdict:** `STATUS: PASS` (opus, full). No disqualifier applies: same DB copy, same value changes, and the dump includes `is_active` and `modified_by`. Both AC-005 clauses are met and the falsifier went red. Its answers to the three questions:
  1. AC-009 code-level evidence is acceptable, because the guard code, interceptor stack and Settings/Roles markup are unchanged. The gap stays on record. A live non-super-admin check is optional: remove the role on the throwaway DB, request the page, restore the role.
  2. The id 2330 `modified_by` change during the mutated run is not a parity concern: both real runs captured `modified_by` and it did not change.
  3. The P-6 hand-off meets "Done when".
- **ADVISORY:**
  - Explain or label as unexplained the id 2330 `modified_by` write seen only under the mutated JS (likely the hardcoded-`getModifiedBy()` class).
  - State the run order (preview opened before the filter) so the run can be repeated.
  - In agent-context.md, "reads it on every request that builds `CrpParametersAction`" should read "on first use per request".
  - Check whether the "Save request" ERROR line came from the POST or from the page load after the redirect.
  - AC-009: `superAdminStack` is the first barrier; `:208` is the save-level backstop.
- **Gaps recorded:**
  - AC-009 has no live non-super-admin request and no HTML diff against a `staging` render; port 8080 belongs to another session.
  - The Implementer reported about 62 tool calls against the 60-call bound and did not stop at a checkpoint. Recorded as a persona-bound overrun; the personas are UNMARKED, an accepted 2026-12-14 item.
- **runtime events:** none
- **spawns:** Implementer 66 calls, 154,407 tokens, ended complete; Reviewer 16 calls, 67,080 tokens, ended complete
- **Running totals vs budget (revised §17):**

  | Measure | Actual | Budget |
  |---|---|---|
  | Tasks | 7 | 7 |
  | Production LOC | 959 | ~1000 |
  | Test LOC | 366 | ~450 |
  | Docs LOC, agent-context section | 56 | ~60 |
  | Review rounds | 10 | 11 |

  Within budget. Spec, execution and probe files are not counted, per the §17 basis.
- **Open before merge:** revert the temporary cargo ports in `marlo-web/pom.xml` and clear `skip-worktree`; P-6 after dev deploy.
- **Final verification:** green.
