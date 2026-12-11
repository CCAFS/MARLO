# PR #2733 Review Defects (A2-2835..A2-2839) — Design

**Spec ID:** BUG-PR2733-REVIEW-001
**Status:** Approved by the owner after judgment-day escalation (2026-12-10; R3-C-1, R3-S-1 fixed, not re-judged; see `judgment.md`)
**Owner:** IBD team (spec owner)
**Last Updated:** 2026-12-10
**Implements requirements:** BUG-PR2733-FN-001..FN-005, NF-001..NF-003, OPS-001
**Touches modules:** marlo-web only

**Answer first:** the production change is the existing diff on the branch, unchanged: 7 files, 34 insertions and
17 deletions (`git diff --shortstat 865ea70385`). This design adds
two JUnit FreeMarker render tests (A2-2835 and A2-2837) that run red on `865ea70385` and green on the fix; a third
render test (`OicrCommunicationsReadOnlyDisplayRenderTest`, A2-2837) was added during `/akili-test` and is recorded
in `test-report.md` §3.2. The
two JS defects get an out-of-repo browser harness that loads the old and new JS, and every defect gets a live
check on a local instance.

## 1. Architecture Summary

```
A2-2835  projectStudy|projectDeliverable|projectInnovation|projectContributionCrp|safeguard.ftl
           └─ customForm.qaPopUpMultiple (forms.ftl:1486) ─ New comment textarea  editable=(editable || canLeaveComments)
A2-2836  {crp}/activities → projectActivities.ftl → projectActivities.js addActivity → nextActivityIndex (floor)
A2-2837  projectStudy.ftl → studies.oicrCommunications (!editable filter) → oicrLink / oicrPublication value=element
A2-2838  projectStudy.ftl → oicrForm.js refreshAid (input present ? input.val() : chip.text())
A2-2839  {crp}/study save() → SUCCESS only: session["studyIndexTab:<expectedID>"] → redirect → prepare() removes it
```

## 2. Module Footprint

### marlo-web, production (already on the branch; no further change)
- Modified: `webapp/WEB-INF/global/macros/forms.ftl` (A2-2835, the *New comment* line only)
- Modified: `webapp/crp/js/projects/projectActivities.js` (A2-2836, `cacIndexFloor`) + `projectActivities.ftl:7` cache-bust
- Modified: `webapp/WEB-INF/global/macros/studiesTemplates.ftl` (A2-2837, `value=` on `oicrLink` / `oicrPublication`)
- Modified: `webapp/crp/js/projects/oicrForm.js` (A2-2838, `refreshAid`) + `projectStudy.ftl:11` cache-bust
- Modified: `java/.../action/projects/ProjectExpectedStudiesAction.java` (A2-2839, keyed tab, SUCCESS-only write)

### marlo-web, tests (new)
- New: `src/test/java/org/cgiar/ccafs/marlo/ftl/QaPopUpNewCommentRenderTest.java` (A2-2835)
- New: `src/test/java/org/cgiar/ccafs/marlo/ftl/OicrCommunicationsReadOnlyRenderTest.java` (A2-2837)
- New (added during `/akili-test`): `src/test/java/org/cgiar/ccafs/marlo/ftl/OicrCommunicationsReadOnlyDisplayRenderTest.java` (A2-2837, +191 LOC)

### Outside the repository (evidence only, never committed)
- A browser harness page per JS defect, loading `git show 865ea70385:<file>` (old) and the working-tree file
  (new), driven by Playwright. The previous session's `actjs` page is the starting point. The harness lives in
  the session scratchpad and its outputs are quoted in `execution.md`.

### marlo-data / marlo-core / marlo-utils
- Not applicable.

## 3. Data Model Changes

Not applicable: no schema, entity or migration change.

## 4. API / Action Surface

No new action, route, result or parameter. A2-2839 changes only the session key name (`studyIndexTab` →
`studyIndexTab:<expectedID>`) and the point inside `save()` where it is written.

## 5. Frontend Composition

| Defect | Surface | Change and why it is the decision point |
|---|---|---|
| A2-2835 | `qaPopUpMultiple` *New comment* textarea | The control shown must follow the comment permission, not the page's edit mode. `qaCommentReplyBlock` (`forms.ftl:1528`) is left as is |
| A2-2836 | `nextActivityIndex` / `removeActivity` | A monotonic floor that also reserves the index of a card detached for Undo, so the next index is above everything handed out |
| A2-2837 | `oicrLink` / `oicrPublication` | Pass the row's own value instead of letting `customForm.input` re-read `expectedStudy.links[<filtered index>]` from the unfiltered list |
| A2-2838 | `refreshAid` | An empty input is a real value; fall back to the chip only when there is no input |

## 6. Persistence & Phase Replication Plan

Not applicable: no save chain change.

## 7. Validation & Save Pipeline

Unchanged. In A2-2839, `save()` still runs `hasPermission("canEdit") || creator` first. The session write
moves from the first line of `save()` into the SUCCESS branch. At base the write is `:2342`, the first statement
of `save()` (`:2338`); on the branch it is `:2642`, just before `return SUCCESS` (`:2643`). `prepare()` (base
`:904`) now parses `expectedID` before reading the key, so the read is per OICR (base `:910`, branch `:917`).

## 8. Permissions & Edit Gates

No gate changes. FN-001 makes the *New comment* box follow `action.canLeaveComments(projectID)`, which every
caller already passes (`projectStudy.ftl:48,51`, `projectDeliverable.ftl:113,116`, `projectInnovation.ftl:89,92`,
`projectContributionCrp.ftl:51,54`, `safeguard.ftl:44,47`). The server does not re-check that permission when a comment is saved.
That gap predates the fix (security lead S-2) and is out of scope.

## 9. Specificity / Feature-Flag Strategy

Not applicable: the fixes ship unconditionally. The *New comment* textarea stays `disabled` unless
`feedback_new_comment_field_active` is set (`forms.ftl:1505`), exactly as before. The render test stubs that
specificity as on, so the textarea is rendered in its usable state.

## 10. Integration Points

Not applicable.

## 11. Observability

No logging change. Evidence lives in `execution.md` and `test-report.md`.

## 12. Performance & Scalability

Not applicable.

## 13. Security Considerations

`/akili-security` run-1 (index `docs/specs/audits/security-2026-12-10.md`) found no `confirmed` record and no
regression in the fix hunks. FreeMarker auto-escaping covers the explicit `value="${...}"` of A2-2837. A2-2838
writes only with `.text()`. A2-2839's key is per user session, numeric, and written only on SUCCESS. S-1..S-3 are
pre-existing and out of scope.

## 14. Backwards Compatibility & Rollout

- Sessions created before the deploy may hold the old unkeyed `studyIndexTab` attribute. Nothing reads or
  removes it any more. It is inert and expires with the session.
- Rollback: revert the per-ticket commit. Each ticket's commit is independent of the others.

## 15. Decision Records

### DR-1 — Keep the five minimal fixes as they are (Option A)
- Decision: no further production edits. Tasks add evidence only.
- Rationale: each fix is the narrowest change at the decision point that went wrong (`proposal.md` §11).
- Status: Accepted.

### DR-2 — FreeMarker render tests load the real macro files with the Struts view configuration
- Decision: each render test builds a FreeMarker `Configuration` the way Struts 6.8 does (P-13): HTML output
  format, auto-escape policy `ENABLE_IF_DEFAULT` (`21`), square-bracket syntax; precedent
  `ProjectLocationsPreservedInputsTest.strutsLikeConfiguration`. It runs on FreeMarker 2.3.32, the app's version
  (P-18), and uses the rethrow exception handler, so a template error ends the test as an error, never as output.
  - **Templates.** It loads `src/main/webapp` through a file template loader. `forms.ftl` is auto-imported as
    `customForm`, which gives the same visibility as production's main-namespace import (P-16).
  - **Data model.** Each test supplies the names its macros read (P-17), and no `showTitle`, because production
    supplies none.
    - A2-2835 supplies `editable`, `baseUrlCdn`, the tag hash `s` (`text`, `param`, `property`, `fielderror`) and an
      `action` with `hasSpecificities` and `changedField`.
    - A2-2837 renders all of `oicrCommunications`, so it adds the names that macro and the `deliverableMacros`
      blocks it calls read: `partners`, `crpSession`, `baseUrl`, more `s` tags (`url` and the form tags), and an
      `action` whose other methods (`getUserList`) return an empty list. In edit mode it also loads the real
      `urlGlobalParams.ftl`, never an empty stand-in, so it supplies `logged` as well.
  - **The A2-2837 read.** `s.property` resolves OGNL-like paths against the model, so the test reproduces the base
    read of `expectedStudy.links[<filtered index>]` from the unfiltered list (P-15).
  - **Base capture (FN-001-a Reply, FN-001-c, FN-003-b).** These clauses require output identical to
    `865ea70385`, so every case asserts concrete values, not a diff. The values for the unchanged clauses are the
    ones the base renders. T02 and T03 run the same test files against the base macros: the unchanged cases must
    pass there, and only the defect cases may fail, on their assertions (P-19).
- Rationale: an extracted-macro harness (the precedent's other technique) would not exercise the cross-file call
  from `studiesTemplates.ftl` into `customForm.input`, which is where A2-2837 lives.
- Alternatives considered: a full Struts container render, rejected because no harness exists for it.
- Status: Accepted.

### DR-3 — A2-2839 is verified by a live check, not a unit test (settles proposal Q1)
- Decision: no unit test for FN-005. T06 runs the negative case (REDIRECT, then another OICR) and the positive
  case (SUCCESS reload restores the tab once) on a local instance. QA's reproduction on `865ea70385` is the
  recorded red.
- Rationale: see premises P-10 and P-11. There is no mocking library, and the constructor takes 66 manager
  parameters (68 in all). `prepare()` (base `:904`) reads the OICR through them before it reaches the tab key at `:910`.
- Weighed: the suite does use hand-written fakes and Spring's servlet mocks. `NoOpGlobalUnitManager` is copied in
  four login tests (`LoginActionLogoutTest.java:375` and three more), and `MockHttpServletRequest` appears in three
  test files. That makes a unit test possible, but it would need a fake for every manager `prepare()` touches plus a
  Struts session. That harness is larger than the whole fix, so the decision stands.
- Status: Accepted. The missing automated regression is an accepted gap.

### DR-4 — JS defects get an out-of-repo old-vs-new browser harness
- Decision: there is no committed JS test (P-9). A scratch page loads each JS file twice, base and fix, against
  the same DOM fixture. The base must show the defect (red) and the fix must not (green); outputs are quoted.
- Status: Accepted. The missing committed JS test is an accepted gap.

### DR-5 — Cache-bust-only views are parse-checked once, not by a committed test
- Decision: `projectActivities.ftl` and `projectStudy.ftl` changed only a query-string literal. T04 parses them
  once with the Struts-like configuration and quotes the result, and T06 renders both views live. The two macro
  files get committed parse cases inside their render tests.
- Rationale: a committed parse test that spans two tickets would break the one-commit-per-ticket rule (OPS-001).
- Status: Accepted.

### Reversion challenge (Step 2.3)
- Trigger: DR-1 keeps the A2-2839 hunk, which removes the session write from the first line of `save()`.
  That reverts delivered behaviour for one path.
- Question: what does removing it break? It breaks the tab restore after a save that ends in REDIRECT or
  NOT_AUTHORIZED. Neither result reloads the same OICR (P-12):
  - REDIRECT goes to `${url}` (`struts-projects.xml:1040-1045`).
  - NOT_AUTHORIZED is `"403"` (`BaseAction.java:181`), the global result that renders `403.ftl` (`struts.xml:602`).
  So the restore on those paths was the defect itself. The SUCCESS path keeps it (FN-005-b, checked live in T06).
- Outcome: no breakage the design does not address.

## 16. Premise Ledger

Count: 23 rows — 22 verified, 1 `UNVERIFIED`; the `UNVERIFIED` rows by Impact: 0 High, 1 Low.
Blast-radius triggers: `live-path` (each fix names a user action: P-3, P-12, P-20, P-21; A2-2836 is P-6),
`shared-state` (A2-2839 changes a session value; A2-2835 changes a macro five screens share),
`consumer` (A2-2835 changes the DOM hook `textarea#New comment`).

Rows P-1..P-14 come from the first draft. Rows P-15..P-21 were added in judgment-day round 1 (C-3, I-6). Row P-22
was added on 2026-12-11 by the T05 Pivot (proposed 2026-12-10, approved by the spec owner 2026-12-11). Row P-23 was
added on 2026-12-11 by the second T06 Pivot (approved by the spec owner the same day), from the T06 L4 live check. Every
`Verified at` names the base commit. Branch line numbers are marked "branch" where a row needs them.

| # | Claim | Class | Citation (as run) | Verified at | If false | Settled by |
|---|---|---|---|---|---|---|
| P-1 | The defect is not already fixed on any branch | existence | `git log --all --oneline --grep='A2-283[5-9]'` → no output; the only later refs on the five files are `orca checkpoint` snapshots of this uncommitted fix (`proposal.md` §9) | 865ea70385 | High: the spec is unnecessary | — |
| P-2 | At base, the *New comment* textarea gets the page's `editable` | location | `git show 865ea70385:…/forms.ftl` line 1507: `[@customForm.textArea name="New comment" … editable=editable …]` | 865ea70385 | High: FN-001's fix and T02 target the wrong line | — |
| P-3 | The five QA-instrumented screens reach the textarea through `qaPopUpMultiple` | live-path | `projectStudy.ftl:48,51` / `projectDeliverable.ftl:113,116` / `projectInnovation.ftl:89,92` / `projectContributionCrp.ftl:51,54` / `safeguard.ftl:44,47` → `customForm.qaPopUpMultiple` → `forms.ftl:1507` (`proposal.md` §9 Live path). Corrected 2026-12-10 in T01: the T01 Reviewer found the fifth caller; `git grep -n qaPopUpMultiple 865ea70385 -- "*.ftl"` → 10 call lines in 5 views plus the definition `forms.ftl:1486` | 865ea70385 | Low: T06 checks one more screen | — |
| P-4 | `qaCommentReplyBlock` scopes its own `editable` and is correct as is | shared-state | `forms.ftl:1528` `[#local editable = canLeaveComments??]` (base; `:1529` on the branch) | 865ea70385 | Low: FN-001-a's Reply clause needs a fix | — |
| P-5 | The feedback JS finds the box only by its `id` or its `name`, both `New comment` | consumer | `git grep -l 'New comment' 865ea70385 -- marlo-web/src/main/webapp ':!*.ftl'` → `feedbackAutoImplementation.js` only; in it, `textarea[id="New comment"]` at `:86,214,218,307,389,404,438,644,739,986,1016,1017` and `textarea[name="New comment"]` at `:758`; test-file grep `grep -rln -E "qaPopUpMultiple\|New comment" marlo-web/src/test` → no hit | 865ea70385 | Low: T02 asserts on the selector the JS uses | — |
| P-6 | Removed cards are detached and kept for Undo, so their index leaves the DOM | location | base `projectActivities.js:860` (`nextActivityIndex` from DOM `.index`), `:959` (`detach`), `:960` (`cacUndo`) | 865ea70385 | High: FN-002's fix does not address the cause | — |
| P-7 | The server accepts index gaps and duplicate-free sorted indices | consumer | `ProjectActivitiesAction.bindActivitiesFromRequest` (`:563`): indices parsed by the regex at `:570-575` into a `TreeSet` (`:567`), which sorts and de-duplicates them | 865ea70385 | High: a floor that skips indices would break saves | — |
| P-8 | Sibling list UIs reindex every row and cannot reuse an index | shared-state | `projectLocations.js` `lcReindex` (defined `:419`, called `:80`, `:155`) renames every posted row from its position; `projectPartners.js` `setProjectPartnersIndexes` (`:1598-1603`) calls `setIndex` on every `.projectPartner` in DOM order (`git show 865ea70385:…/projectPartners.js \| grep -n setIndex` → `1601`, `1647`, `1659`, `1828`) | 865ea70385 | Low: more JS files in scope | — |
| P-9 | MARLO has no JS test runner for `marlo-web` | data-env | `find . -name package.json -not -path "*/node_modules/*"` → `report-orchestrator/package.json` (a separate Node service) and vendored `bower_components` packages only; `grep -rln -E "jest\|karma\|mocha\|vitest\|jasmine" --include=pom.xml .` → no hit | 865ea70385 | High: DR-4 would add a committed JS test instead | — |
| P-10 | No mocking library is on the `marlo-web` test classpath | data-env | `grep -c -i mockito marlo-web/pom.xml marlo-parent/pom.xml` → `0` and `0` | 865ea70385 | High: DR-3 would add a unit test | — |
| P-11 | `ProjectExpectedStudiesAction` takes 66 injected managers and is not instantiated by any test | existence | constructor at `ProjectExpectedStudiesAction.java:351` (`git show 865ea70385:… \| grep -n 'public ProjectExpectedStudiesAction('` → 351; branch `:353`); its signature closes at `:399` (`PortfolioPhaseManager portfolioPhaseManager) {`); parameters: `git show 865ea70385:… \| sed -n '351,399p' \| tr -d '\n' \| sed 's/) *{.*//;s/^[^(]*(//' \| tr ',' '\n' \| awk 'END{print NR}'` → 68 (66 managers, `APConfig config` and the `ProjectExpectedStudiesValidator`), the same pipeline ending `grep -c Manager` → 66; `grep -rl ProjectExpectedStudiesAction marlo-web/src/test` → no hit | 865ea70385 | High: DR-3 would add a unit test | — |
| P-12 | SUCCESS reloads the same OICR; REDIRECT and NOT_AUTHORIZED do not | live-path | `struts-projects.xml:1027-1045`: `success` (`:1034-1039`) → `${crpSession}/study` with `expectedID=${expectedStudy.id}`; `redirect` (`:1040-1045`) → `${url}`. `NOT_AUTHORIZED = "403"` (`BaseAction.java:181`) → global result `struts.xml:602` → `403.ftl`. Base `save()` `:2338` writes the tab at `:2342` and returns SUCCESS `:2640`, REDIRECT `:2644`, NOT_AUTHORIZED `:2647` | 865ea70385 | High: FN-005's keying is wrong | — |
| P-13 | The view config in Struts 6.8 is HTML output format with auto-escape on, and `APFreemarkerManager` keeps it | other | `javap -c -p -classpath ~/.m2/…/struts2-core-6.8.0.jar org.apache.struts2.views.freemarker.FreemarkerManager`: `createConfiguration` calls `setAutoEscapingPolicy(21)` (`ENABLE_IF_DEFAULT_AUTO_ESCAPING_POLICY = 21`, `javap -constants` on `freemarker-2.3.32.jar` `Configuration`) and `setOutputFormat(HTMLOutputFormat.INSTANCE)`; `APFreemarkerManager.java:35-38` calls `super.createConfiguration` (`:36`) and returns it unchanged (`:38`) | 865ea70385 | High: the render tests could pass on escaping the real app does not do | — |
| P-14 | The four sibling tab stores never reload a different item | shared-state | `git grep -l -E 'getSession\(\)\.(put\|remove\|get)\("[A-Za-z]*[iI]ndexTab"' 865ea70385 -- marlo-web/src/main/java` → 5 files: this action plus `projects/DeliverableAction.java` (write `:3339`, read `:2562`), `projects/ProjectInnovationAction.java` (`innovationIndexTab`, write `:2450`, read `:2432`), `annualReport/y2018/CrossCuttingDimensionAction.java` (write `:463`, read `:452`), `annualReport/y2018/PartnershipsAction.java` (write `:884`, read `:799`). All are unkeyed, and three of them share the literal key `indexTab`, so one action may consume another's tab (a possible cross-action leak, for the follow-up ticket). `UNVERIFIED — confirm at source before relying on it` whether any result reloads a different item | — | Low: a follow-up ticket, out of scope | Follow-up Jira ticket (owner: spec owner) |
| P-15 | At base, read-only `oicrLink` / `oicrPublication` give `customForm.input` no value, so it reads `expectedStudy.links[<filtered index>]` from the action's unfiltered list | location | base `studiesTemplates.ftl:1371-1374` filters `links` / `publications` when `!editable`; `:1397` calls `oicrLink` with `index=link_index` (the filtered position); `:1498` and `:1512` call `customForm.input` with no `value`; `forms.ftl:9` defaults `value="-NULL"`, and `:20` then renders `[@s.property value="${name?string}"/]`, an OGNL read on the value stack | 865ea70385 | High: the `s.property` stub models a read the app does not do, and T03's red is inert | — |
| P-16 | `customForm` reaches the macros of `studiesTemplates.ftl` as a global, so a test auto-import resolves it the same way | location | `projectStudy.ftl:43` includes `header.ftl`, whose `:3` imports `forms.ftl` as `customForm` in the main namespace; `studiesTemplates.ftl:2` imports only `deliverableMacros.ftl`; `grep -rn auto_import marlo-web/src/main` → no hit. `javap -c -p` on `freemarker-2.3.32.jar` `freemarker.core.Environment`: private `importLib(String, Template, String)` compares `currentNamespace` with `mainNamespace` and then calls `globalNamespace.put`, so a main-namespace import is also a global. An auto-import runs in the main namespace too | 865ea70385 | High: DR-2's harness resolves `customForm` differently from the app | — |
| P-17 | The data model each render test supplies covers every name its macros read, and `showTitle` needs no stub | data-env | **A2-2835** (`qaPopUpMultiple` → `textArea`): `forms.ftl` `input` (`:9-60`) and `textArea` (`:61-120`): `grep -o "action\.[a-zA-Z]*\|@s\.[a-z]*\|baseUrl[A-Za-z]*"` → `@s.text`, `@s.param`, `@s.property`, `@s.fielderror`, `baseUrlCdn`; `changedField` (`:863-869`) reads `action.changedField`; `qaPopUpMultiple` reads `action.hasSpecificities` (`:1505`) and `baseUrlCdn`. `showTitle` (base `:1507`, branch `:1508`): `grep -rn showTitle --include='*.ftl' marlo-web/src/main/webapp \| grep -E "#(assign\|global)"` → no hit; `grep -rln showTitle marlo-web/src/main/java marlo-data/src/main/java` → 0 files. A missing argument takes `textArea`'s default `showTitle=true` (`:61`): a scratch render on FreeMarker 2.3.32 without `showTitle` in the model gave the same eight result lines as with it. **A2-2837** (`oicrCommunications`, base `studiesTemplates.ftl:1365-1490`) also reads `partners` (listed without a guard, `:1458`), `action.getUserList` (`:1460`, per partner), `@s.url`, `crpSession`, `projectID` and `expectedID` (`:1477-1479`, edit mode, `!` defaults on the ids), and calls `deliverableMacros.deliverableUserMacro` (`:1463`, per partner user) and `deliverablePartnerMacro` (`:1484`, when `isOutcomeCaseStudy`). In edit mode it includes `urlGlobalParams.ftl` inside `[@s.url]` (`:1477`); that file reads `logged` without a guard (`urlGlobalParams.ftl:3`) and `actualPhase.id` only behind `(actualPhase.id)?has_content` (`:8-9`), so the test supplies `logged` and needs no `actualPhase`. The scratch A2-2837 render (`ftlcomms/Comms.java:32-54`) supplies `s` (`text`, `param`, `url`, `fielderror`, `property` and the form tags), `action` (`changedField` → null, any other method → empty list), `editable`, `baseUrlCdn`, `baseUrl`, `crpSession`, `expectedStudy` (study type 1, so `deliverablePartnerMacro` renders) and an empty `partners`. On FreeMarker 2.3.32 it completed for base and branch, read-only and edit, with no `TemplateException`. Two limits apply to that render: its `urlGlobalParams.ftl` is an empty stand-in (0 bytes), and the empty `partners` leaves `deliverableUserMacro` unrendered. The committed test loads the real include, and like the scratch render it uses an empty `partners` | 865ea70385 | High: a stub masks a name production does not supply, or a missing stub turns the red into an exception | — |
| P-18 | The `marlo-web` test classpath runs FreeMarker 2.3.32, the app's version | data-env | `mvn -q -o -pl marlo-web dependency:tree -Dincludes=org.freemarker:freemarker -Dscope=test` → `org.freemarker:freemarker:jar:2.3.32:compile`; pinned at `marlo-parent/pom.xml:783-784`, declared without a version at `marlo-web/pom.xml:426` | 865ea70385 | Low: the tests pin the version they run on | — |
| P-19 | With the DR-2 configuration, the base macros render without an exception, so each defect case fails on its assertion | other | scratch render of the base macros (session scratchpad, outside the repo; T02 and T03 re-observe it in the committed test): A2-2835 read-only with `canLeave=true` → `New comment: HIDDEN`; A2-2837 read-only → `expectedStudy.links[0].link = ""` | 865ea70385 | High: the red is a setup failure, not evidence (`/akili-specify` Falsifiability 2) | — |
| P-20 | Opening an OICR read-only reaches the filtered Communications list | live-path | GET `{crp}/study` (`struts-projects.xml:1027`) → `BaseAction.execute()` returns `INPUT` when no action flag is set (`:2016-2031`) → `input` result (`struts-projects.xml:1032`) → `projectStudy.ftl` tab panel `:178`, branch `isOicr` (`:179`) → `studies.oicrCommunications` (`:180`) → `studiesTemplates.ftl:1365`, branch `!editable` (`:1371`) → `oicrLink` (`:1397`) / `oicrPublication` (`:1438`) → `customForm.input` (`:1498` / `:1512`) | 865ea70385 | High: FN-003's fix sits off the path QA used | — |
| P-21 | Typing in the Alliance OICR ID field reaches `refreshAid` | live-path | `projectStudy.ftl:11` loads `oicrForm.js`; `$(document).ready` binds to `[data-ocf]` (`oicrForm.js:10-11`); `$aidField` is `#allianceOICRIdContainer` (`:96`), rendered at `projectStudy.ftl:334` with the input at `:336`; `$aidInput` (`:106`) gets `on('input change', refreshAid)` (`:112`); `refreshAid` (`:107-108`) writes the chip `[data-ocf-aid-chip]` (`:105`, markup `projectStudy.ftl:264`) | 865ea70385 | High: FN-004's fix sits off the path QA used | — |
| P-22 | A read-only OICR renders the Alliance OICR ID input as a hidden field carrying the saved value, the same value the chip shows | location | base `forms.ftl:28` opens the `!editable` branch of `customForm.input`, and `:33` writes `<input type="hidden" id="${name}" name="${name}" value="${customValue}" …/>`; `projectStudy.ftl:336` calls `customForm.input` for `${customName}.projectExpectedStudyInfo.allianceOicr` with `editable=editable`; the chip `[data-ocf-aid-chip]` renders `${(info.allianceOicr)!}` (`:264`), with `info = (element.projectExpectedStudyInfo)!` (`:243`). So on a read-only page `$aidInput.length` is 1 and `refreshAid` reads the hidden value | 865ea70385 | Low: the T05 B3b fixture and the FN-004 read-only clause | — |
| P-23 | On a read-only OICR the Alliance OICR ID field is collapsed after load, even when an Alliance center contributes, so the chip is hidden there | location | `updateAllianceTab()` (`projectStudy.js:748-766`, unchanged on the branch: `git diff --stat 865ea70385 -- marlo-web/src/main/webapp/crp/js/projects/projectStudy.js` → empty) reads the contributing centers only from `div[listname="expectedStudy.centers"] select.elementType-institution` `option[disabled]`; a read-only page renders that list as text with no `select`, so it calls `$('#allianceOICRIdContainer').slideUp()`. Live on OICR 3636, phase 429, read-only (T06 L4, 2026-12-11): 0 selects, CIAT (Alliance) listed as text, `#allianceOICRIdContainer` and `#allianceTab` at inline `display: none`, chip text `KEN-2401` with `hidden`. `refreshAid()` hides the chip while that container is not displayed (`oicrForm.js:107-112`, branch) | 865ea70385 | Low: the T06 L4 read-only expectation (amended); the defect itself is out of scope, tracked as A2-2840 | — |

## 17. Budget

| Measure | Estimate |
|---|---|
| Tasks | 7 (planned decomposition below; `tasks.md` holds the full task fields) |
| LOC | ~380 new test LOC, priced per case (`KZ-changes--partner-request-routing-specificity-1`): T02 4 cases × ~28 + ~70 harness ≈ 180; T03 4 cases × ~28 + ~85 harness ≈ 200. Production: the existing 34 insertions and 17 deletions, no change |
| Review rounds | 9: T01 1, T02 2, T03 2, T04 1, T05 1, T06 2 (screenshots), T07 0 |

**Revised 2026-12-11 (budget tripwire at T03, accepted by the spec owner).** Actual test LOC was 482: T02 228 and
T03 254, each +27 % over its estimate. The cause is the harness each render test needs to load the real templates,
which the per-case estimate under-counted. No scope was added. The accepted test-LOC budget is now ~480. No remaining
task writes test code. Tasks (7) and review rounds (9) are unchanged.

Planned decomposition:

| Task | Content | Covers |
|---|---|---|
| T01 | Reviewer audit of the existing fix diff against FN-001..FN-005 and NF-001 | DR-1, NF-001 |
| T02 | A2-2835 render test: red on the base `forms.ftl` line, green on the fix | FN-001, DR-2 |
| T03 | A2-2837 render test, including the edit-mode values pinned from the base render | FN-003, DR-2 |
| T04 | Gates: clean recompile, Checkstyle delta against HEAD, Java hygiene, cache-bust check, the one-off parse of `projectActivities.ftl` and `projectStudy.ftl`, and the `-am` suite | NF-002, NF-003, DR-5 |
| T05 | Old-vs-new JS harness for A2-2836 and A2-2838, outputs quoted | FN-002, FN-004, DR-4 |
| T06 | Live local checks of all five defects, asking before each local database save | FN-001..FN-005, DR-3 |
| T07 | Per-ticket commits plus the spec-documents commit, each approved; push asked for separately | OPS-001 |

## 18. Open Risks

- Live evidence is local, not the target platform. QA's retest on the test environment closes each ticket.
- The live checks of A2-2836 and A2-2839 save data. Each save to the local database waits for the owner's
  go-ahead (`proposal.md` §1).
