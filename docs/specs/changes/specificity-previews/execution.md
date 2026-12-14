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

