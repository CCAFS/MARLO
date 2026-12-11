# Proposal — Fix the five QA-confirmed PR #2733 review defects

**Answer first:** five independent defects that PR #2733 put on `staging` have a confirmed root cause and a
one-to-three-line fix each. The fixes already exist, uncommitted, on branch `A2-2835-Fix-PR-2733-review-bugs`.
This spec governs their verification (security audit, regression tests, live browser test) and their commits.
Next: `/akili-specify bugfix/pr-2733-review-bugs` in **Bug Mode**.

## 1. Document Control

| Field | Value |
|---|---|
| Spec Path | `bugfix/pr-2733-review-bugs` |
| Type | Bug |
| Deliverable | software |
| Approval Mode | `pre-approved (spec owner, 2026-12-10)` through `/akili-validate`. The owner first asked "usa todo el proceso de akili" (*use the whole AKILI process*), which was read as `gated`. At the proposal gate, offered the switch, the owner answered "si, sigue así" (*yes, carry on like that*). Exceptions still stop: HALT, Pivot, budget tripwire, `FATAL_FAIL`, `PRODUCT_BUG`, destructive actions, every save to a local database, every commit and every push |
| Proposal gate | Approved 2026-12-10, Option A (§10). Q2 settled: Spring Framework 5.3.39 without Spring Boot, so `java-springboot` does not apply |
| Security audit | `/akili-security` run-1 (scoped, quick, static-only), index `docs/specs/audits/security-2026-12-10.md`: no `confirmed` record and no regression in the fix hunks. Its three pre-existing `needs_validation` leads (S-1..S-3) stay out of scope (§6) |
| Requirement source | Jira A2-2835, A2-2836, A2-2837, A2-2838, A2-2839 (epic *Bugs 2026*, A2-2054); A2-2835..A2-2838 carry a reproduction video (`F-1`..`F-4`) and all five carry QA's screenshots; review runs `pr-2733/run-2` and `range-9c3502d598/run-1` (local AKILI review directories, outside the repo) |
| Stack (detected) | `Java (marlo-parent/pom.xml) → unconfirmed — no Spring marker found`; `Java (marlo-web/pom.xml) → unconfirmed — no Spring marker found` (no `org.springframework.boot` marker; Spring Framework 5.3.39 without Boot, per `marlo-parent/pom.xml`) |
| Branch | `A2-2835-Fix-PR-2733-review-bugs`, created with `--no-track` from `origin/staging` at `865ea70385` |
| Related specs | `domain/feedback` (AC-001, FN-005), `domain/projects` (Study detail flow), `domain/activities` (agent-context only) |
| Kaizen lessons applied | `KZ-enhancement--homepage-schedule-1`, `KZ-changes--partner-request-routing-specificity-1`, `KZ-changes--partner-request-approval-per-unit-2`, `KZ-changes--local-pdf-report-engine-2` (see §12) |

## 2. Intent

Restore five behaviours that worked, or were meant to work, before PR #2733, without widening any permission
and without touching the redesigned screens beyond the defective lines.

## 3. Problem / Current Behavior

| Ticket | Screen | Today on `staging` (`865ea70385`) |
|---|---|---|
| A2-2835 | QA comment pop-up on any form that is read-only (OICR, deliverable, innovation, contribution) | A reviewer allowed to comment sees no *New comment* box: `forms.ftl:1507` passes the page's `editable` (false) to the textarea, which then renders a hidden input |
| A2-2836 | Cluster Activities | Remove a card, Add a new one, then Undo: both cards post `projectActivities[N]` with the same N (`projectActivities.js:860-869` computes the next index from the cards in the DOM only; `:959` detaches the removed card) |
| A2-2837 | OICR, read-only, Communications | A blank link (or publication) row before a filled one makes the filled row show *Not provided*: `studiesTemplates.ftl:1372-1373` filters the list, and `:1498` / `:1512` give `customForm.input` no `value`, so it reads `expectedStudy.links[N]` from the unfiltered list with the filtered index |
| A2-2838 | OICR, Alliance OICR ID | Emptying the field leaves the old ID in the header chip: `oicrForm.js:108` is `$aidInput.val() \|\| $aidChip.text()`, and an empty value is falsy |
| A2-2839 | OICR | After a save that redirects elsewhere or is refused, the next OICR opened in the session starts on the tab of the earlier one: `ProjectExpectedStudiesAction.java:2342` stores the tab under one session key before the permission and redirect decision, and `prepare()` (`:910`) reads it on whichever OICR loads next |

QA reproduced all five on aiccratest; A2-2839 with a real save. The publications half of
A2-2837 was confirmed by a FreeMarker render of the macro, not by QA.

## 4. Proposed Outcome

| Ticket | After the fix |
|---|---|
| A2-2835 | On a read-only form, a user for whom `action.canLeaveComments(projectID)` is true sees and can use the *New comment* box; a user without it still sees none |
| A2-2836 | A removed card keeps its index reserved while Undo is offered; no two cards ever post the same `projectActivities[N]` |
| A2-2837 | Read-only Communications shows each filled link and publication with its own value, whatever blank rows precede it |
| A2-2838 | An emptied Alliance OICR ID field empties the chip |
| A2-2839 | The saved tab reopens only when SUCCESS reloads the same OICR; any other OICR opens on its default tab |

## 5. Scope

- The five defects above, in the seven files already changed on the branch: `forms.ftl`,
  `projectActivities.js` (+ cache-bust in `projectActivities.ftl`), `studiesTemplates.ftl`, `oicrForm.js`
  (+ cache-bust in `projectStudy.ftl`), `ProjectExpectedStudiesAction.java`.
- Verification of those fixes: `/akili-security` (quick, scoped, static-only), regression tests through
  `/akili-test`, and a live test in a local browser.
- One commit per ticket on the branch, each approved from its message text.

## 6. Non-Goals

- The other defects of `range-9c3502d598/run-1` (session timeout, QA icons on cross-cutting markers, ungated
  `C` prefix, OICR header counts, activities search, Locations level change, `study.help`, hardcoded
  *cluster* strings). They get their own tickets and specs.
- The sibling session-tab stores listed in §9 Blast Radius; they were not reported and are a follow-up.
- Any server-side authorization change to the feedback comment endpoint. If the security audit confirms a gap
  there, it routes to its own `bugfix/security-*` spec.
- Promotion to `dev`, `main` or aiccratest; that is the owner's release call.

## 7. Affected Users, Systems, And Specs

| Who / what | Effect |
|---|---|
| Reviewers with feedback permission (PMU, leaders, managers) | Can leave comments on read-only forms again |
| Cluster / project leaders and coordinators | Activities Undo no longer corrupts a save; OICR chip and tab behave |
| Anyone viewing a read-only OICR | Sees the right links and publications |
| `domain/feedback` spec | Behaviour restored to AC-001 / FN-005; no amendment expected (checked in `/akili-specify`) |
| `domain/projects` spec | Study detail flow unchanged in contract; no amendment expected |

## 8. Visual Reference

- Source: None.
- Location: n/a.
- Notes: the fixes restore existing behaviour on existing screens; no layout or style changes. The
  before-the-fix reproduction videos (A2-2835..A2-2838) and QA's screenshots (all five) are attached to the Jira tickets.

## 9. Bug Diagnosis

### Observed Symptom

See §3, one row per ticket.

### Reproduction Steps

| Ticket | Steps (expected vs actual) |
|---|---|
| A2-2835 | Log in as a user with feedback permission on a cluster whose OICR is read-only for them → open the OICR → open a QA comment pop-up. Expected: *New comment* box. Actual: none |
| A2-2836 | Cluster Activities, edit mode → Remove an activity → Add activity → Undo within 7 s → inspect the posted names. Expected: distinct indices. Actual: two cards with the same `projectActivities[N]` |
| A2-2837 | An OICR with link rows `["", "https://example.org"]` → open it read-only → Communications. Expected: the URL. Actual: *Not provided* |
| A2-2838 | OICR edit mode with an Alliance OICR ID → clear the field. Expected: chip empties. Actual: chip keeps the old ID |
| A2-2839 | OICR A, move to a later tab → Save in a way that does not return SUCCESS (for example, a save that redirects) → open OICR B. Expected: B opens on its default tab. Actual: B opens on A's tab |

### Root Cause (confirmed)

| Ticket | Root cause | Confirmed by |
|---|---|---|
| A2-2835 | `qaPopUpMultiple` (`forms.ftl:1486`) renders the *New comment* textarea with `editable=editable` (`:1507`). On a read-only form `editable` is false, so `customForm.textArea` renders a hidden input and `feedbackAutoImplementation.js` (`:307`, `:389`) finds no `textarea[id="New comment"]`. The `#local editable = canLeaveComments??` at `:1528` (in `qaCommentReplyBlock`) is the earlier scope-leak fix and is correct | FreeMarker render, old vs new, editable and read-only; QA on aiccratest |
| A2-2836 | `nextActivityIndex()` (`projectActivities.js:860`) takes the max `.index` of the cards in the DOM. `removeActivity()` (`:950`) detaches the card (`:959`) and keeps it for Undo (`cacUndo`, `:960`), so its index is no longer in the DOM and Add reuses it | Browser reproduction, old vs new test page; QA |
| A2-2837 | `oicrCommunications` filters `links` / `publications` only when read-only (`studiesTemplates.ftl:1371-1374`); `oicrLink` (`:1498`) and `oicrPublication` (`:1512`) pass no `value`, so `customForm.input` reads `s.property` of `expectedStudy.links[<filtered index>]` from the unfiltered list | FreeMarker render of both macros, old vs new; QA for links |
| A2-2838 | `refreshAid()` (`oicrForm.js:107-108`) falls back to the chip's own text when the input value is empty, because `''` is falsy | Code read + QA |
| A2-2839 | `save()` puts `studyIndexTab` in the session at its first line (`ProjectExpectedStudiesAction.java:2342`), before the `canEdit` check and before the SUCCESS / REDIRECT / NOT_AUTHORIZED decision (`:2640`, `:2644`, `:2647`); the key carries no OICR id, and `prepare()` (`:910`) takes it on the next OICR loaded | Code trace of `struts-projects.xml:1034-1045` (SUCCESS redirects to the same study; `redirect` goes to `${url}`); QA with a real save |

### Blast Radius

| Check | Recorded as | Result |
|---|---|---|
| **Already fixed?** | `git log --all --oneline --grep='A2-283[5-9]'` → no output. `git log --all --oneline --since=2026-12-09 -- <the 5 source files>` → only `orca checkpoint` refs on `forms.ftl` (`8f8c4c8a79`, `b5784d0eca`, …); `git show 8f8c4c8a79:…/forms.ftl \| grep -c 'editable \|\| canLeaveComments'` → `1`. Those refs are working-tree snapshots of this same uncommitted fix, not a commit on any branch | **Not fixed** on any branch. The spec proceeds |
| **Live path?** | A2-2835: `projectStudy.ftl:48,51` / `projectDeliverable.ftl:113,116` / `projectInnovation.ftl:89,92` / `projectContributionCrp.ftl:51,54` / `safeguard.ftl:44,47` → `customForm.qaPopUpMultiple` → `forms.ftl:1507`. A2-2836: `{crp}/activities` (`struts-projects.xml`) → `projectActivities.ftl` → `projectActivities.js` `addActivity` (`:871`) → `nextActivityIndex` (`:860`). A2-2837: `projectStudy.ftl` → `oicrCommunications` (`studiesTemplates.ftl:1365`, `!editable` branch `:1371`) → `oicrLink` / `oicrPublication`. A2-2838: `projectStudy.ftl` loads `oicrForm.js` → `$aidInput.on('input change', refreshAid)` (`:112`). A2-2839: `{crp}/study` (`struts-projects.xml:1027`) → `save()` `:2342` → result → next request `prepare()` `:910` | Every patched line is on the path the reproduction travels |
| **Siblings on the same state** | A2-2835: all five screens (`safeguard.ftl` included) share the one macro, so one fix covers them; `qaCommentReplyBlock` `:1528` stays as is. A2-2836: `projectLocations.js` (`lcReindex`, `:419`) and `projectPartners.js` (`setProjectPartnersIndexes` `:1598-1603`, `setIndex` at `:1601`, `:1647`, `:1659`, `:1828`) rename every row after each change, so they cannot reuse an index — not affected. A2-2837: legacy `studyLink` (`studiesTemplates.ftl:965-970`) is fed the unfiltered list (`:817`) — not affected. A2-2838: the other `val() \|\|` fallbacks in `crp/js/projects` (`innovationFormRedesign.js:569`, `projectActivities.js:502`, `projectLocations.js:1127`, `oicrForm.js:420,528`) fall back to `''` or to another source, not to the field's own stale display — not affected. A2-2839: `DeliverableAction.java:3339` (`indexTab`), `ProjectInnovationAction.java:2450` (`innovationIndexTab`), `annualReport/y2018/CrossCuttingDimensionAction.java:463`, `annualReport/y2018/PartnershipsAction.java:884` store a tab under an unkeyed session name inside `canEdit` but before the result is decided | Only the five named sites are fixed here. The four A2-2839 siblings are a follow-up (§6): `UNVERIFIED — confirm at source before relying on it` whether any of them can end in a result that reloads a different item; owner: the follow-up ticket |
| **Downstream consumers** | A2-2835: `feedbackAutoImplementation.js:86,214,218,307,389` select `textarea[id="New comment"]` and now find it on read-only forms exactly as in edit mode; the comment is posted to `/saveFeedbackComments` (`SaveFeedbackCommentsAction`). A2-2836: `ProjectActivitiesAction.bindActivitiesFromRequest` (`:563`, regex `:571`) collects unique indices into a sorted set, so gaps are accepted. A2-2837: read-only only, no posted field changes. A2-2838: display only; the posted value is the input. A2-2839: the user's own session map (possibly memcached-backed in Docker); key and value are numeric. Tests: none cover these paths today | No consumer needs a change. The comment endpoint's own authorization is outside this spec (§6) and is the security audit's to judge |

Data integrity: A2-2836 is the only defect that can corrupt saved data (two cards on one index → one card's
fields lost or mixed). Security: A2-2835 makes an existing UI affordance visible to users the page already
grants `canLeaveComments`; it changes no server-side check.

### Fix Strategy

Logic changes in five places, so the route is `/akili-specify` (Lite) in **Bug Mode**, with a regression test
per defect where the stack has a harness:

| Ticket | Fix (already on the branch) | Regression test route |
|---|---|---|
| A2-2835 | `editable=(editable \|\| canLeaveComments)` on the *New comment* textarea only | FreeMarker render test (precedent: `ProjectLocationsPreservedInputsTest`) |
| A2-2836 | Monotonic `cacIndexFloor` that also reserves the index of a card waiting for Undo | No JS test runner in MARLO → live browser test |
| A2-2837 | `value="${(element.link)!}"` and `value="${(element[field[0]])!}"` | FreeMarker render test |
| A2-2838 | `$aidInput.length ? $aidInput.val() : $aidChip.text()` | No JS test runner → live browser test |
| A2-2839 | Key `studyIndexTab:<expectedID>`, stored right before `return SUCCESS`, removed in `prepare()` | Unit test if the action can be isolated, otherwise live browser test (decided in `/akili-specify`) |

## 10. Approach Options

| Option | What | Trade-off |
|---|---|---|
| **A. Keep the five minimal fixes, verify through the full AKILI cycle** | Specify, review, test, validate the existing diff | Smallest change; the code already passed compile, Checkstyle delta 0, FTL renders and a browser check |
| B. Rewrite the affected macros / JS around a shared index or value helper | Removes the class of defect | Touches redesigned screens far beyond the bugs; re-opens review of PR #2733 |
| C. Revert the PR #2733 hunks that introduced the defects | Fast | Throws away the redesign work QA is testing |

## 11. Recommended Approach

Option A. Each fix is the narrowest change at the decision point that went wrong, and none widens a
permission. The full cycle adds what the branch still lacks: an independent security pass, regression tests
for the two template defects (and A2-2839 if feasible), a live browser test of all five, and per-ticket
commits.

## 12. Risks, Dependencies, And Open Questions

| # | Item | Handling |
|---|---|---|
| R1 | MARLO has no JS test runner, so A2-2836 and A2-2838 get no automated regression test | Live browser test with recorded evidence; record as an accepted gap in `test-report.md`. Adding a JS runner is a TRD decision, not this spec's (`/akili-test` rule) |
| R2 | Local browser evidence is not the target platform (`KZ-changes--local-pdf-report-engine-2`) | Local run is partial evidence; QA's retest on aiccratest closes each ticket |
| R3 | Screenshots taken as evidence must be examined, not just stored (`KZ-changes--partner-request-approval-per-unit-2`) | The Reviewer opens every screenshot of the live test |
| R4 | Test LOC is budgeted per case, not as a fraction of the fix (34 insertions, 17 deletions) (`KZ-changes--partner-request-routing-specificity-1`) | `/akili-specify` budgets ~25–30 LOC per render-test case |
| R5 | A covering spec may describe the restored behaviour (`KZ-enhancement--homepage-schedule-1`) | `/akili-specify` re-checks `domain/feedback` and `domain/projects`; amend under this spec's prefix if needed |
| R6 | The security audit may confirm a server-side gap on `/saveFeedbackComments` that the A2-2835 fix makes easier to reach from the UI | Not fixed here; routed to its own spec. The UI fix itself grants nothing the server did not already accept |
| Q1 | Can `ProjectExpectedStudiesAction` be unit-tested in isolation for A2-2839? | Decided in `/akili-specify` from the existing test harnesses |
| Q2 | Stack line: confirm that MARLO uses Spring Framework without Spring Boot (so `java-springboot` does not apply) | Settled at the proposal gate (2026-12-10): no Spring Boot |

## 13. Success Criteria

- Each of the five reproductions in §9 shows the expected result in a local browser, with evidence.
- Render tests for A2-2835 and A2-2837 fail on `865ea70385` and pass on the branch.
- Clean compile of `marlo-data` + `marlo-web`, Checkstyle delta 0 against HEAD, cache-bust check ok.
- The security audit records no `confirmed` record against the fix hunks.
- Five commits, one per ticket, each approved from its message text.

## 14. Next Step

```text
/akili-specify bugfix/pr-2733-review-bugs
```

Bug Mode: specify converts each confirmed root cause into a task with its regression test (red before the
fix, green after) or, where MARLO has no harness, a live-browser verification task.
