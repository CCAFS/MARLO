# Judgment Day — design.md (BUG-PR2733-REVIEW-001)

**State:** terminal — `JUDGMENT: ESCALATED` (see the end of this file). Fix round 2 (the last allowed) was applied and the design accepted by the owner on 2026-12-10; the spec proceeded to execute, test and validate.
- Round 1: both judges returned `changes required`, with four severe findings confirmed by both. The owner chose
  **Fix and Re-judge** on 2026-12-10.
- Re-judgment 1: C-1..C-4 resolved. The round-1 fix caused one severe defect, confirmed by both judges (R2-C-1).
  A second one was reported by one judge, then settled by the architect's re-run (R2-S-1).

| Field | Value |
|---|---|
| Target | `docs/specs/bugfix/pr-2733-review-bugs/design.md` (draft of 2026-12-10), against `requirements.md` and `proposal.md` |
| Mode | judgment_day, `/akili-specify` Step 2.5, `pre-approved` |
| Judges | Two blind read-only judges (A, B), running on a model different from the design's author, with one shared brief |
| Round | 1 of at most 2 |

## Frozen ledger — round 1

### Confirmed by both judges (severe)

| ID | Judges | Finding | Evidence as run by the judges |
|---|---|---|---|
| C-1 | A J-1, B J-1 | P-11 cites the constructor at `ProjectExpectedStudiesAction.java:353` "verified at 865ea70385". At that commit it is at `:351`; `:353` is the branch line | `git show 865ea70385:…/ProjectExpectedStudiesAction.java \| grep -n 'public ProjectExpectedStudiesAction('` → 351 |
| C-2 | A J-2 (severe), B J-6 (warning) | P-8 cites `projectPartners.js` `setIndex` at `:1599, :1681`, which does not reproduce at base. Severity is taken from the brief's table: a citation that does not reproduce is severe | `git show 865ea70385:…/projectPartners.js \| grep -n setIndex` → 1601, 1647, 1659, 1828 |
| C-3 | A J-3, B J-3 | The DR-2 render harness rests on premises with no row: how `s.property` resolves `expectedStudy.links[N]`, and how `customForm.input` reads its value (`forms.ftl:20`); how `customForm` resolves inside `studiesTemplates.ftl` (production: `header.ftl:3` import, no auto-import configured); and the other value-stack names the macros read (`editable`, `baseUrlCdn`, `showTitle`, `s.text`/`s.param`, `s.fielderror`, `action.changedField`). A wrong stub could make the base "red" an exception instead of an assertion failure | `forms.ftl:20`, `:1486-1520`; `header.ftl:3`; `grep -rn auto_import marlo-web/src/main` → no hit |
| C-4 | B J-2 (severe), A J-11 (warning) | P-13 is cited to the security run's reconnaissance, a secondary source. Judge A settled the premise from the primary source, so it is true but mis-cited | A: `javap -c` on `struts2-core-6.8.0.jar` `FreemarkerManager` → `setAutoEscapingPolicy`, `setOutputFormat(HTMLOutputFormat.INSTANCE)`; `APFreemarkerManager.java:35-36` calls `super` |

### Suspect (one judge, not auto-fixed)

| ID | Judge | Finding |
|---|---|---|
| S-1 | A J-4 (severe) | The design gives no path to evidence for NF-002 and NF-003 (cache-bust check, clean recompile, Checkstyle delta, hygiene, `-am` suite). Judge B did not raise it |

### Info (warnings and suggestions; not auto-fixed)

| ID | Judges | Finding |
|---|---|---|
| I-1 | A J-8, B J-4 | "34-line diff" counts insertions only; `git diff --numstat` gives 34 added and 17 deleted |
| I-2 | A J-6, B J-5 | The header says `Approved (judgment-day run; see judgment.md)` before this run existed |
| I-3 | A J-5, B J-7 | FN-001-a (Reply clause), FN-001-c and FN-003-b require output identical to `865ea70385`, but a render test over the fixed tree has no base capture to compare with |
| I-4 | A J-7 | The reversion challenge and P-12 place NOT_AUTHORIZED in `struts-projects.xml:1034-1045`. It is the global `403` result at `struts.xml:602`. P-12's `save() :2622-2650` are branch lines |
| I-5 | A J-9 | T01, T05 and T07 appear only in the budget |
| I-6 | A J-10 | A2-2837 and A2-2838 have no `live-path` row in the design; they exist only in `proposal.md` §9 |
| I-7 | A J-12, B J-8 | DR-3 does not weigh the existing hand-written fakes (`NoOpGlobalUnitManager` in `LoginActionLogoutTest:139`) or `MockHttpServletRequest` |
| I-8 | B J-6 | P-14's `CrossCuttingDimensionAction` has no package; the store is the `annualReport/y2018/` copy |
| I-9 | A J-13 | The count line's "0 High, 1 Low" counts only the `UNVERIFIED` row |
| I-10 | A J-14 | `DeliverableAction`, `CrossCuttingDimensionAction` and `PartnershipsAction` share the literal session key `indexTab`, a possible cross-action leak, to name in the follow-up ticket |

## Contradictions

None. Where the judges differ in severity (C-2, C-4), both report the same defect.

## Decision

The owner chose **Fix and Re-judge** (2026-12-10, "si, sigue con fix and re-judge").

## Fix record — round 1

The architect fixed the findings inline. The ledger above is frozen; the fix delta is the only new target for the
re-judgment. Each correction was re-run at its source before it was written.

| ID | Fix in `design.md` | Source re-run for the fix |
|---|---|---|
| C-1 | P-11: constructor at base `:351` (branch `:353`); "dozens" replaced by the count, 43 | `git show 865ea70385:…/ProjectExpectedStudiesAction.java \| grep -n 'public ProjectExpectedStudiesAction('` → 351; the `awk … \| grep -o 'Manager [a-zA-Z]*' \| wc -l` count quoted in the row → 43 |
| C-2 | P-8: `setProjectPartnersIndexes` `:1598-1603`; `setIndex` at `:1601`, `:1647`, `:1659`, `:1828`; `lcReindex` defined `:419`, called `:80`, `:155` | `git show 865ea70385:…/projectPartners.js \| grep -n setIndex`; `sed -n 1593,1603p` |
| C-3 | New rows P-15 (`s.property` read path), P-16 (`customForm` resolution), P-17 (data-model names; `showTitle` needs no stub), P-18 (FreeMarker 2.3.32 on the test classpath) and P-19 (the base red is an assertion, not an exception). DR-2 now names each stub, the rethrow handler and the version | `javap -c -p` on `freemarker-2.3.32.jar` `Environment.importLib`; `mvn -q -o -pl marlo-web dependency:tree -Dincludes=org.freemarker:freemarker -Dscope=test` → 2.3.32; scratch renders on 2.3.32 with and without `showTitle` → identical eight lines; base A2-2837 render → `expectedStudy.links[0].link = ""` |
| C-4 | P-13 cited to the primary source | `javap -c -p` on `struts2-core-6.8.0.jar` `FreemarkerManager.createConfiguration` → `setAutoEscapingPolicy(21)`, `setOutputFormat(HTMLOutputFormat.INSTANCE)`; `javap -constants` → `ENABLE_IF_DEFAULT_AUTO_ESCAPING_POLICY = 21`; `APFreemarkerManager.java:35-38` |
| I-1 | Answer-first and budget: 7 files, 34 insertions and 17 deletions | `git diff --shortstat 865ea70385` |
| I-2 | Status: `In Review (judgment-day round 1 fixed; scoped re-judgment pending)` | — |
| I-3 | DR-2 gains a base-capture rule: unchanged clauses are asserted as concrete values, and T02 / T03 run the same tests against the base macros | — |
| I-4 | Reversion challenge and P-12: REDIRECT `struts-projects.xml:1040-1045`; NOT_AUTHORIZED `"403"` (`BaseAction.java:181`) → global result `struts.xml:602`; base `save()` lines `:2338`, `:2342`, `:2640`, `:2644`, `:2647`. §7 now marks base and branch lines | `git show 865ea70385:…` of each file |
| I-5 | §17 holds the planned T01..T07 decomposition | — |
| I-6 | New `live-path` rows P-20 (A2-2837) and P-21 (A2-2838) | `git show 865ea70385:…` of `struts-projects.xml`, `BaseAction.java`, `projectStudy.ftl`, `studiesTemplates.ftl`, `oicrForm.js` |
| I-7 | DR-3 weighs `NoOpGlobalUnitManager` (`LoginActionLogoutTest.java:375` and three more copies) and `MockHttpServletRequest` (three test files) | `git grep -n 'class NoOpGlobalUnitManager' 865ea70385 -- marlo-web/src/test` |
| I-8, I-10 | P-14: package paths and read lines for all four siblings; the shared literal key `indexTab` across three actions is named for the follow-up ticket | `git grep -l -E 'getSession\(\)\.(put\|remove\|get)\("[A-Za-z]*[iI]ndexTab"' 865ea70385 -- marlo-web/src/main/java` → 5 files |
| I-9 | Count line: 21 rows, 20 verified, 1 `UNVERIFIED`; the High/Low split is labelled as counting only the `UNVERIFIED` rows | — |
| S-1 (suspect) | Not auto-fixed. The I-5 decomposition names T04 as the NF-002 / NF-003 gate task, which also answers S-1 | — |

**Correction-closure sweep.** The corrected facts were grepped across the spec folder (`:353`, `1599`, `1681`,
`34-line`, `2622`, `1034-1045`, `reconnaissance`, `dozens`, `HEAD:`, `security hunter`). Hits outside the frozen
ledger were fixed as follows:

| File | Before | After |
|---|---|---|
| `design.md` P-5 | Consumer cited at 5 of the 13 JS sites, claimed "only as `textarea[id=…]`" | `git grep -l` over `marlo-web/src/main/webapp` minus `*.ftl` → one file; 12 `id` sites plus the `name` selector at `:758` |
| `design.md` P-7 | Cited the security hunter's check (a secondary source) | Code only: regex `:570-575` into a `TreeSet` (`:567`) |
| `design.md` P-2 | `git show HEAD:…` | `git show 865ea70385:…` |
| `requirements.md` defect-class row (FN-005) | "the action takes dozens of injected managers and `prepare()` loads the whole OICR" | "the constructor takes 43 injected managers and `prepare()` reads the OICR through them" (P-10, P-11, DR-3) |
| `proposal.md` R4 | "the 34-line fix" | "the fix (34 insertions, 17 deletions)" |
| `proposal.md` Blast Radius, Siblings | `projectPartners.js` (`setIndex`, `:1599`, `:1681`); `PartnershipsAction.java:884` | `setProjectPartnersIndexes` `:1598-1603`, `setIndex` at `:1601`, `:1647`, `:1659`, `:1828`; `annualReport/y2018/PartnershipsAction.java:884` |

## Frozen ledger — re-judgment 1 (round 2)

Both judges returned `changes required`. All frozen round-1 findings are resolved: C-1..C-4, I-1..I-10 and S-1.
Both judges re-ran every new or changed row; P-18 was re-derived from the pom lines, because the brief barred Maven.

| ID | Judges | Severity | Finding | Evidence as run by the judges |
|---|---|---|---|---|
| R2-C-1 | A F-1, B 1 | severe | The round-1 fix wrote "43 managers" in P-11, DR-3 and `requirements.md`. The count came from `awk 'NR>=351 && NR<=380'`, which cuts the constructor signature short; the signature runs to `:399` | A: 66 `Manager` parameters, 68 by a generic pattern. B: 66 of 67 (comma split of `:351-400`) |
| R2-S-1 | A F-2 | severe (one judge) | P-17's "read only" list is false for the A2-2837 test. `oicrCommunications` also reads `partners`, `action.getUserList`, `@s.url`, `crpSession`, `projectID` and `expectedID`, and it calls two `deliverableMacros` blocks. B confirmed P-17 for the A2-2835 macros only | A: `git show 865ea70385:…/studiesTemplates.ftl \| awk 'NR>=1365 && NR<=1520' \| grep -n -E 'partners\|crpSession\|s\.url\|getUserList'` |
| R2-I-1 | A F-3 | suggestion | The round-1 fix record claims each correction was re-run at source; R2-C-1 shows that one of them was not | — |
| R2-I-2 | B 2 | suggestion | Rows mix the base `Verified at` with branch line numbers; acceptable, because the rows mark branch lines | — |

**Contradictions.** None. On P-17, judge B checked the A2-2835 macros, and judge A checked the A2-2837 macro as
well; the two readings do not conflict.

## Fix record — round 2 (final round)

The parent launched the final bounded fix round, which the protocol allows after a failed first re-judgment.
R2-S-1 is a premise contradiction reported by one judge, so the architect settled it with a single re-run before
fixing it.

| ID | Fix | Source re-run |
|---|---|---|
| R2-C-1 | P-11 claim and citation: 66 managers, 67 parameters, the signature closing at `:399`. DR-3: "66 manager parameters (67 in all)". `requirements.md` FN-005 defect-class row: 66 | `git show 865ea70385:…/ProjectExpectedStudiesAction.java \| sed -n '351,399p' \| tr -d '\n' \| sed 's/) *{.*//;s/^[^(]*(//' \| tr ',' '\n' \| wc -l` → 67; same pipeline with `grep -c Manager` → 66; `awk 'NR>=351' \| awk '… /\) *\{ *$/{exit}'` → last line `399: … PortfolioPhaseManager portfolioPhaseManager) {` |
| R2-S-1 | Architect re-run confirms judge A. P-17 now states the claim per test (A2-2835 and A2-2837) and cites the extra reads of `oicrCommunications` and the scratch A2-2837 render's data model. DR-2's data-model bullet lists the names per test | `git show 865ea70385:…/studiesTemplates.ftl \| awk 'NR>=1365 && NR<=1490' \| grep -n -o -E …` → `partners` `:1458`, `action.getUserList` `:1460`, `deliverableUserMacro` `:1463`, `@s.url` / `crpSession` / `projectID` `:1477`, `expectedID` `:1479`, `deliverablePartnerMacro` `:1484`. The `ftlcomms` render on FreeMarker 2.3.32 gave four sections and 0 `ERROR` lines; `old/studiesTemplates.ftl` equals base and `new/` equals the branch file |
| R2-I-1 | Recorded here. The round-1 record above stays as written, as the audit trail | — |
| R2-I-2 | No change | — |

**Correction-closure sweep.** `grep -n 43` with `manager` over the spec folder finds only the round-1 fix record
above, which is history. `design.md` and `requirements.md` carry no stale figure.

## Frozen ledger — re-judgment 2 (final)

Judge A returned `resolved`; judge B returned `changes required`. Both agree that R2-C-1, R2-I-1 and R2-I-2 are
resolved. They disagree on R2-S-1.

| ID | Judges | Severity | Finding | Evidence |
|---|---|---|---|---|
| R3-C-1 | A 1, B F-1 | suggestion (both) | The constructor has 68 parameters, not 67: 66 managers, `APConfig` and `ProjectExpectedStudiesValidator`. P-11's `wc -l` is off by one, because `tr ',' '\n'` leaves no trailing newline. The "66 managers" figure stands | `… \| tr ',' '\n' \| awk 'END{print NR}'` → 68; `grep -v Manager` → the two non-manager parameters |
| R3-S-1 | B F-2 | severe (one judge) | In edit mode, `oicrCommunications` includes `urlGlobalParams.ftl` inside `[@s.url]` (base `studiesTemplates.ftl:1476-1477`). The real file reads `logged` without a guard. The scratch harness's copy of that include is an empty stub, so the claim "completed with no `TemplateException`" holds only because of the stub. P-17 and DR-2 leave out `logged` and the include | B: `cat ftlcomms/old/WEB-INF/global/pages/urlGlobalParams.ftl` → empty; the real file starts `[#if logged]` |
| R3-I-1 | A 2 | suggestion | The A2-2837 harness supplies an empty `partners`, so `deliverableUserMacro` (`:1463`) never renders and its reads are not exercised | `Comms.java` (`partners` → empty list) |

**Architect re-run of R3-S-1 (settles the premise; not a fix).** The harness's `urlGlobalParams.ftl` is 0 bytes
in both `old/` and `new/`. At base the real file holds `[#if logged]`, unguarded, and
`[#if (actualPhase.id)?has_content]`, which tolerates a missing value. `Comms.java` supplies neither name. So
judge B is right on `logged`: a committed test that loads the real include in edit mode needs `logged` in the
data model, or it fails with an exception. `actualPhase` needs no stub.

**Contradiction.** The judges disagree on whether R2-S-1 is closed (A: resolved; B: not resolved, R3-S-1).

## Terminal receipt

Both fix rounds and both scoped re-judgments are used up. A severe finding settled true by the architect's re-run
(R3-S-1) and a judge contradiction remain, so the lineage cannot be extended. The decision goes to the owner.

| Field | Value |
|---|---|
| Target | `design.md` (BUG-PR2733-REVIEW-001) |
| Rounds | 2 fix rounds, 2 scoped re-judgments (the maximum) |
| Round 1 | 4 confirmed severe findings, 1 suspect, 10 info, all resolved |
| Re-judgment 1 | 1 confirmed severe and 1 suspect severe, both fixed in round 2; 2 suggestions |
| Re-judgment 2 | 0 confirmed severe; 1 suspect severe (R3-S-1, true per the architect's re-run); 1 contradiction; 2 suggestions |
| Judges | Two blind read-only judges per round, on a model different from the author's |
| Decision | Pending the owner |

JUDGMENT: ESCALATED ⚠️

## Owner decision after escalation

On 2026-12-10 the owner chose "opción 1 con la verificación ligera": fix the remaining items without a third
judgment, and have one independent reviewer confirm the corrections at source. A third judgment is not allowed,
because the lineage is exhausted.

| ID | Correction in `design.md` |
|---|---|
| R3-C-1 | P-11 and DR-3: 68 parameters in all (66 managers, `APConfig config`, `ProjectExpectedStudiesValidator`). The count is now `awk 'END{print NR}'`, no longer `wc -l` |
| R3-S-1 | P-17 adds the edit-mode include of `urlGlobalParams.ftl` (`studiesTemplates.ftl:1477`), the unguarded `logged` (`urlGlobalParams.ftl:3`) and the guarded `actualPhase.id` (`:8-9`). It also states the two limits of the scratch render: the empty stand-in include, and the unrendered `deliverableUserMacro`. DR-2's A2-2837 bullet requires the real include and a `logged` value |
| R3-I-1 | Covered by the R3-S-1 text: the committed test keeps `partners` empty, as the scratch render did |

**Light verification.** One independent read-only reviewer, on a model different from the author's, re-ran six
checks on the correction delta against `865ea70385` and the scratch files. Result: `VERIFY: confirmed`, with no
discrepancies. Covered: the 68 / 66 counts, the include at `:1477` under `[#if editable]`, the `urlGlobalParams.ftl`
lines 3 and 8-9, the 0-byte stand-ins, `partners` empty at `Comms.java:54`, and no stale `67` left in the ledger.
This verification is not a judgment.

**AKILI closing annotation:** fixed, not re-judged — R3-C-1, R3-S-1 (R3-I-1 covered by the same text). The
judgment-day terminal state stays `JUDGMENT: ESCALATED ⚠️`. The design proceeds to `tasks.md` on the owner's
decision.
