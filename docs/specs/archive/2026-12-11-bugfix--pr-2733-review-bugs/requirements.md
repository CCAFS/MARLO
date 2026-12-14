# PR #2733 Review Defects (A2-2835..A2-2839) — Requirements

**Spec ID:** BUG-PR2733-REVIEW-001
**Status:** Approved (auto-approved, pre-approved mode, 2026-12-10)
**Owner:** IBD team (spec owner)
**Reviewers:** QA lead (retest on the test environment), Tech lead
**Last Updated:** 2026-12-10
**Related PRD sections:** docs/prd.md (project reporting; QA review)
**Related UX/UI Design sections:** none. The fixes restore existing behaviour on existing screens
**Related TRD sections:** docs/trd/trd.md §5 (save pipeline; FreeMarker views)
**Companion ai-context docs:** `reports/ai-context/frontend-composition-map.md` (read only; no contract changes)

| Document Control | Value |
|---|---|
| Spec path | `bugfix/pr-2733-review-bugs` |
| Type | Bug |
| Deliverable | software |
| AI Agent | no |
| Depth | Lite, Bug Mode (five independent defects, each a 1–3 line fix that already exists on the branch) |
| Approval Mode | `pre-approved (spec owner, 2026-12-10)` through `/akili-validate`, inherited from `proposal.md` §1 |
| Phase 1 gate | auto-approved (pre-approved mode), 2026-12-10 |
| Source | Jira A2-2835..A2-2839 (epic *Bugs 2026*), QA reproductions attached; `proposal.md` §9 Bug Diagnosis |
| Branch | `A2-2835-Fix-PR-2733-review-bugs`, from `origin/staging` at `865ea70385`, `--no-track` |

## 1. Overview

PR #2733 put five defects on `staging`. QA confirmed all five on the test environment. Each has a confirmed root
cause (`proposal.md` §9) and a minimal fix that already exists, uncommitted, on the branch. This spec states the
corrected behaviour and requires the evidence that each defect is gone and stays gone. That evidence is a
regression test where MARLO has a harness, and a recorded browser check where it has none.

## 2. Problem Statement

| Ticket | Who is hurt | Today on `staging` (`865ea70385`) |
|---|---|---|
| A2-2835 | Reviewers allowed to comment | No *New comment* box on any read-only form (`forms.ftl:1507` passes `editable=editable`) |
| A2-2836 | Cluster and project leaders | Remove → Add → Undo posts two activity cards with the same index, so one card's data is lost or mixed on save (`projectActivities.js:860-869`, `:959`) |
| A2-2837 | Anyone reading an OICR | A blank link or publication row before a filled one makes the filled row read *Not provided* (`studiesTemplates.ftl:1371-1374`, `:1498`, `:1512`) |
| A2-2838 | OICR editors | Emptying the Alliance OICR ID leaves the old ID in the header chip (`oicrForm.js:108`) |
| A2-2839 | OICR editors | After a save that redirects elsewhere or is refused, the next OICR opened starts on the earlier OICR's tab (`ProjectExpectedStudiesAction.java:2342`, `:910`) |

## 3. In-Scope Requirements

### Functional

- **BUG-PR2733-FN-001 (A2-2835)** — On a read-only form, the QA comment pop-up MUST render an editable *New
  comment* textarea for a user for whom the page passes `canLeaveComments` as true, and MUST NOT render one for a
  user for whom it is false. In edit mode, the *New comment* box MUST render as it does today. The *Reply* box of
  `qaCommentReplyBlock` MUST NOT change.
- **BUG-PR2733-FN-002 (A2-2836)** — In Cluster Activities, no two activity cards in one form MAY ever post the
  same `project.projectActivities[N]` index. This MUST hold after any sequence of Remove, Add and Undo, including
  a card restored by Undo after another card was added.
- **BUG-PR2733-FN-003 (A2-2837)** — On a read-only OICR, the Communications section MUST show each filled link
  and each filled publication with its own stored value, whatever blank rows precede it. Blank rows MUST stay
  hidden in read-only mode, as today. In edit mode, the posted inputs MUST be the same as today.
- **BUG-PR2733-FN-004 (A2-2838)** — When the Alliance OICR ID input is emptied, the header chip MUST become
  empty. When the input holds a value, the chip MUST show that value. On a read-only page the input is a hidden
  field carrying the saved value; there, and on a page that renders no input at all, the chip MUST keep its
  server-rendered text.
  *Correction 2026-12-11 (T05 Pivot, proposed 2026-12-10, approved by the spec owner 2026-12-11):* the first version read "When the page has no
  such input (read-only)". A read-only OICR does render the input, as a hidden field (`design.md` §16 P-22).
- **BUG-PR2733-FN-005 (A2-2839)** — A tab remembered by an OICR save MUST be restored only on the reload that a
  successful save of that same OICR triggers. A refused save or a save that redirects elsewhere MUST NOT leave a
  remembered tab for any OICR. The tab of a successful save MUST still reopen on the reload, and only once.

### Non-Functional

- **BUG-PR2733-NF-001** — The fixes MUST NOT widen any server-side permission or add any endpoint, parameter or
  session value other than the per-OICR tab key. `/akili-security` run-1 recorded no `confirmed` record against
  the fix hunks; its three pre-existing leads (S-1..S-3) are out of scope (§4).
- **BUG-PR2733-NF-002** — Every changed JS asset MUST be served with a bumped `?YYYYMMDD` cache-bust parameter
  in the FTL that references it.
- **BUG-PR2733-NF-003** — The change MUST pass MARLO's verification gates: clean recompile of `marlo-data` and
  `marlo-web`; Checkstyle delta 0 against HEAD; Java hygiene with no `FIX` line; a FreeMarker parse of every
  changed `.ftl`; and the unit suite run with `-am`.

### Operations

- **BUG-PR2733-OPS-001** — The work MUST land as one commit per ticket on the branch, plus a commit for the spec
  documents. Each commit MUST carry the `[SPEC:bugfix/pr-2733-review-bugs]` prefix and no AI attribution, and the
  owner MUST approve it from its message text.

## 4. Out-of-Scope

- The other defects of the week-range review (`range-9c3502d598/run-1`); they get their own tickets.
- The four unkeyed tab stores that are siblings of A2-2839 (`DeliverableAction`, `ProjectInnovationAction`,
  `CrossCuttingDimensionAction`, `PartnershipsAction`); this is a follow-up (`proposal.md` §9 Blast Radius).
- Server-side authorization or CSRF protection of the feedback endpoints, and the id scoping of the activities
  save (security leads S-1..S-3). These become separate Jira tickets.
- A JavaScript test runner for `marlo-web`. That is a TRD stack decision, not this spec's.
- Promotion to `dev`, `main` or the test environment, which is the owner's release call.

## 5. Personas Affected

| Persona | Effect |
|---|---|
| QA reviewer, PMU, leaders with `can_leave_comments` | Can comment on read-only forms again (FN-001) |
| Cluster / project leader and coordinator | Activities Undo can no longer corrupt a save (FN-002); the OICR chip and tab behave (FN-004, FN-005) |
| Any reader of a read-only OICR | Sees the right links and publications (FN-003) |

## 6. Acceptance Criteria

### Scenario FN-001-a — Read-only form, commenter

- GIVEN a read-only form (`editable` false) whose QA pop-up is rendered with `canLeaveComments` true
- WHEN the pop-up is rendered
- THEN it contains a `textarea` with id `New comment`
- AND IT MUST NOT be a hidden input
- BUT the *Reply* template MUST render exactly as before the fix (same control, same attributes)

### Scenario FN-001-b — Read-only form, not a commenter

- GIVEN a read-only form whose QA pop-up is rendered with `canLeaveComments` false
- WHEN the pop-up is rendered
- THEN it contains no `textarea` with id `New comment`
- BUT it must NOT render one in any other form (for example, an enabled input)

### Scenario FN-001-c — Edit mode is unchanged

- GIVEN an editable form, with `canLeaveComments` true and with it false
- WHEN the pop-up is rendered
- THEN the *New comment* control is the same as at `865ea70385` for the same inputs

### Scenario FN-002-a — Remove, Add, Undo

- GIVEN Cluster Activities in edit mode with saved cards at indices 0..k
- WHEN the user removes the card at index i, adds a card, then presses Undo
- THEN all `project.projectActivities[N]` names in the form use distinct values of N
- AND IT MUST give the added card an index above every index rendered or reserved so far
- BUT the restored card must NOT share its index with the added card

### Scenario FN-002-b — Repeated cycles

- GIVEN the state after FN-002-a
- WHEN the user repeats Remove → Add → Undo on another card, and adds two cards in a row
- THEN every card still carries a distinct index, and Save succeeds without merging two cards

### Scenario FN-003-a — Blank row before a filled one

- GIVEN a read-only OICR whose links are `["", "https://example.org/a?x=1&y=2"]` and whose publications are
  `[blank, {name: "Jane <Doe>", position: "Lead", affiliation: "CIAT"}]`
- WHEN Communications is rendered
- THEN the shown link value is `https://example.org/a?x=1&amp;y=2` in the HTML (escaped exactly once)
- AND the shown publication values are `Jane &lt;Doe&gt;`, `Lead` and `CIAT`
- BUT no *Not provided* placeholder appears for the filled rows
- AND IT MUST NOT show a row for the blank link or the blank publication

### Scenario FN-003-b — Edit mode is unchanged

- GIVEN the same OICR in edit mode
- WHEN Communications is rendered
- THEN the posted `expectedStudy.links[N]` and `expectedStudy.publications[N]` inputs are the same as at
  `865ea70385`, with names, ids and values unchanged

### Scenario FN-004-a — Emptying the field

- GIVEN an OICR in edit mode whose Alliance OICR ID input holds `OICR-123`, shown in the chip
- WHEN the user clears the input
- THEN the chip text is empty
- AND WHEN the user types `OICR-456` THEN the chip shows `OICR-456`
- BUT the chip must NOT keep `OICR-123` after the input is empty

### Scenario FN-005-a — Refused or redirecting save, then another OICR

- GIVEN OICR A open on a tab other than the default
- WHEN a save of A ends in REDIRECT (the `url` parameter is set) or NOT_AUTHORIZED
- AND the user then opens OICR B
- THEN B opens on its default tab
- BUT no remembered tab must be left in the session for A or B by that save

### Scenario FN-005-b — Successful save still restores the tab

- GIVEN OICR A open on tab T, other than the default
- WHEN a save of A returns SUCCESS
- THEN the reload of A opens on tab T
- AND IT MUST open the next later visit of A on the default tab (the tab is consumed once)

## 7. Defect Classes and Gates

| Defect class this spec can produce | Gate that catches it |
|---|---|
| A template renders the wrong control or value (FN-001, FN-003) | JUnit FreeMarker render tests, red on the base code and green on the fix |
| A changed `.ftl` no longer parses | FreeMarker parse test over the four changed templates |
| Double or missing escaping of a restored value (FN-003) | Render-test assertion on `&amp;` and `&lt;` |
| A JS index collision or a stale chip (FN-002, FN-004) | **No automated runner in MARLO.** Substitute: a browser harness that loads the base and fixed JS on the same page (old red, new green), plus the live local check. The missing committed JS test is an accepted gap |
| Session state left behind by a non-SUCCESS save (FN-005) | **No unit harness** (no mocking library; the constructor takes 66 injected managers and `prepare()` reads the OICR through them, `design.md` P-10, P-11, DR-3). Substitute: a live local check of the negative and positive cases, with QA's reproduction on `865ea70385` as the red. Accepted gap |
| Java does not compile | Clean recompile (`marlo-verify` Gate 1) |
| Style regression | Checkstyle delta against HEAD (`marlo-verify` Gate 2) |
| Log, Spanish-comment or null-collection hygiene | `java-hygiene-check.sh` (`marlo-verify` Gate 4) |
| Browser serves the stale JS | `cache-bust-check.sh` (`marlo-verify` Gate 3) |
| Layout of the restored box on read-only forms looks broken | No automated check. Substitute: screenshots of the live check, opened and examined by the Reviewer (`KZ-changes--partner-request-approval-per-unit-2`) |

Local browser evidence is partial evidence for target-platform behaviour (`KZ-changes--local-pdf-report-engine-2`).
QA's retest on the test environment closes each ticket.

## 8. Constitutional Compliance Checklist

- [x] Phase replication: not applicable. No save chain or manager changes.
- [x] Save validation: unchanged. FN-005 only moves a session write inside `save()` to the SUCCESS branch.
- [x] Permissions: no new action or stack. FN-001 renders a control for a permission the page already computes.
- [x] Specificity: not applicable.
- [x] Migrations: not applicable.
- [x] i18n: no new user-facing string.
- [x] License header: the new test files carry the GPL header.
- [x] Code style: Checkstyle delta 0 (NF-003).
- [x] REST: not applicable.
- [x] Audit: not applicable.
- [x] Dependency floors preserved; no dependency added (the render tests use the FreeMarker and JUnit already on the test classpath).
- [x] Branching: feature branch from `staging`, `--no-track`; merge target `staging`.

## 9. Open Questions

None blocking. Q1 of the proposal is settled in `design.md` DR-3: FN-005 has no unit test, and a live check
verifies it.

## 10. Decision Log

- 2026-12-10 — Specify in Bug Mode at Lite depth — five independent minimal fixes already exist; the spec adds
  evidence, not design.
- 2026-12-10 — JS and session defects verified in a browser, not by unit tests — MARLO has no JS runner and no
  mocking library; adding either is a TRD decision outside a bugfix.
- 2026-12-10 — Covering-spec check (`KZ-enhancement--homepage-schedule-1`) — `domain/feedback/requirements.md`
  FN-024 already requires `can_leave_comments` to gate creating comments. FN-001 restores that on read-only
  forms, so no amendment is needed. A grep of `docs/specs` (archive, kaizen and audits excluded) for
  `studyIndexTab|indexTab|cacUndo|nextActivityIndex|refreshAid|oicrCommunications|Alliance OICR ID` returned no
  file, so no active spec describes the other four behaviours.
