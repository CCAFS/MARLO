# Indicators and Submission Defects (A2-2850..A2-2852) — Requirements

**Spec ID:** BUG-A2850-INDSUB-001
**Status:** Approved (owner request 2026-12-15: "haz todo el proceso de validación necesario con akili")
**Owner:** IBD team (spec owner)
**Reviewers:** QA lead (retest on the test environment), Tech lead
**Last Updated:** 2026-12-15
**Related PRD sections:** docs/prd.md (project reporting; submission)
**Related UX/UI Design sections:** none. The fixes restore existing behaviour on existing screens
**Related TRD sections:** docs/trd/trd.md §5 (save pipeline; FreeMarker views; i18n)

| Document Control | Value |
|---|---|
| Spec path | `bugfix/a2-2850-indicators-submission` |
| Type | Bug |
| Deliverable | software |
| AI Agent | no |
| Depth | Lite, Bug Mode (three independent defects; the fixes already exist as committed code on the branch) |
| Source | Jira A2-2850, A2-2851, A2-2852 (epic A2-2054 *Bugs 2026*); each reproduced by the developer and independently confirmed by QA on the test environment on 2026-12-14 |
| Branch | `A2-2850-Fix-indicators-and-submission-bugs`, from `origin/staging` at `0ecb627c40`, `--no-track` |
| Fix commits | `7fda29dbad` (A2-2851), `f3ad85f579` (A2-2850), `d80894d675` (A2-2852) |

## 1. Overview

QA confirmed three production defects on 2026-12-14. The fixes were committed on 2026-12-15 before this spec
existed; the spec was written afterwards to carry the AKILI test and validation evidence. It states the corrected
behaviour and requires evidence that each defect is gone: a regression test where MARLO has a harness, and a
recorded live check where it has none.

## 2. Problem Statement

| Ticket | Who is hurt | Behaviour on `origin/staging` (`0ecb627c40`) |
|---|---|---|
| A2-2850 | Cluster editors in Progress | *Narrative for the achieved target* typed in a Progress phase is not stored in Progress (`ProjectOutcomeAction.saveMilestones` writes it only in its Reporting branch), while forward replication still copies the posted value into later phases |
| A2-2851 | Anyone reading missing-field results | `ProjectOutcomeValidator` reports an empty AR achieved value with the key `projectOutcomeMilestone.requeried.achievedValue`, which no `.properties` file defines, so the raw key is stored and shown |
| A2-2852 | Programme management | `submit.do` opened directly in a Progress (planning + upkeep) phase stores a submission that the menu never offers; the result page reports a stored SuperAdmin submission of an incomplete cluster as "still incomplete"; its strings are hard-coded English |

## 3. In-Scope Requirements

### Functional

- **BUG-A2850-FN-001 (A2-2850)** — In a planning phase with `upkeep = true` (Progress), saving Contribution to
  Performance Indicators MUST store the posted `narrativeAchieved` of each milestone in that phase's row. Milestones
  whose narrative field is read-only MUST keep their stored narrative unchanged. In a planning phase without upkeep
  (AWPB) the stored narrative MUST NOT change. Reporting MUST behave as before.
- **BUG-A2850-FN-002 (A2-2851)** — `projectOutcomeMilestone.requeried.achievedValue` MUST resolve to readable text
  with the milestone number as `{0}` in every programme: `global.properties` (`Milestone {0} Achieved value`) and each
  `custom/*.properties` that overrides its `requeried.*` siblings, in that file's wording.
- **BUG-A2850-FN-003 (A2-2852)** — `submit.do` MUST return `NOT_AUTHORIZED` and store no submission when the actual
  phase has `upkeep = true`, whatever the user's permissions. In a non-upkeep phase it MUST behave as before.
- **BUG-A2850-FN-004 (A2-2852)** — The submission result page MUST report success whenever a submission exists for
  the phase, including a SuperAdmin submission of an incomplete cluster, and MUST then say that sections were still
  incomplete. It MUST show the not-submitted message only when no submission exists. Every string on the page MUST
  come from an i18n key worded per programme (Project / Cluster / Technical Implementation Team).

### Non-Functional

- **BUG-A2850-NF-001** — No new endpoint, parameter, permission or session value. FN-003 only narrows an existing
  action to the rule the menu already applies (`BaseAction.hasPersmissionSubmit`).
- **BUG-A2850-NF-002** — MARLO's verification gates pass: clean recompile of `marlo-data` + `marlo-web`; Checkstyle
  delta 0 against HEAD; Java hygiene with no `FIX`; i18n gate with no `FIX`; FreeMarker parse of every changed `.ftl`;
  the unit suite with `-am`.
- **BUG-A2850-NF-003** — Live checks MUST NOT send mail outside the machine (a successful submission sends the
  "cluster submitted" notification) and MUST run on a throwaway database copy.

## 4. Out-of-Scope

- Whether a Progress save may overwrite achieved data already filled in AR (A2-2850, business decision).
- A server-side completeness check for roles other than SuperAdmin (A2-2852 Part 2, business decision).
- The same phase guard on the unsubmit action.
- CRP milestone catalogue rows whose year changes from 2026 to 2027 at AR 2026 (6 composed ids in AICCRA). This is a
  data issue that makes Progress 2026 text appear under "Target to 2027" in AR; it needs PMU review.
- A JavaScript test runner or a mocking library for MARLO (TRD stack decisions).

## 5. Acceptance Criteria

### Scenario FN-001-a — Progress save keeps the narrative

- GIVEN a cluster contribution in a Progress phase (planning, upkeep) with an editable current-year milestone
- WHEN the user types a narrative in *Narrative for the achieved target* and saves
- THEN after reload the Progress field shows the typed text
- AND IT MUST be stored in that milestone's Progress row (`project_milestones.narrative_achieved`)
- BUT the stored narratives of the other milestones of the contribution must NOT change

### Scenario FN-001-b — AWPB is unchanged

- GIVEN the same contribution in the AWPB phase (planning, no upkeep)
- WHEN the user saves without touching achieved fields
- THEN no `narrative_achieved` value of that phase changes

### Scenario FN-002-a — Readable missing-field message

- GIVEN an AR contribution whose current-year milestone has no achieved value
- WHEN the section is validated
- THEN the missing-field text is `Year Target <n> Achieved value` (AICCRA) or `Milestone <n> Achieved value` (global)
- BUT it must NOT be the raw key `projectOutcomeMilestone.requeried.achievedValue`

### Scenario FN-003-a — Direct submit in Progress is refused

- GIVEN a cluster with `submitProject` permission for the user, in a Progress phase
- WHEN the user opens `submit.do?projectID=<id>&phaseID=<progress phase>` directly
- THEN the response is the not-authorized page
- AND IT MUST NOT create any `submissions` row
- BUT the AWPB phase must NOT appear submitted afterwards

### Scenario FN-003-b — Submit in AWPB still works

- GIVEN the same cluster in the AWPB phase, not submitted
- WHEN a SuperAdmin submits it
- THEN a submission is stored, as before the fix

### Scenario FN-004-a — Incomplete SuperAdmin submission is reported as done

- GIVEN an incomplete cluster in AWPB submitted by a SuperAdmin
- WHEN the result page renders
- THEN it shows the success heading, the cluster title and the submission date line
- AND IT MUST say that sections were still incomplete
- BUT it must NOT show the not-submitted message

### Scenario FN-004-b — Page strings are keyed

- GIVEN `projectSubmission.ftl`
- WHEN every `[@s.text name="…"]` key it uses is looked up
- THEN each key exists in `global.properties`, and in each programme file with the programme's entity name

## 6. Defect Classes and Gates

| Defect class | Gate |
|---|---|
| A message key used by the code is missing (FN-002, FN-004-b) | JUnit key-existence test over `global.properties` and the custom files, red on base and green on the fix |
| A changed `.ftl` no longer parses | FreeMarker parse test of `projectSubmission.ftl` |
| Action save or permission logic wrong (FN-001, FN-003) | **No unit harness** (no mocking library; the actions take dozens of injected managers). Substitute: live local checks on a throwaway database, with the QA reproductions on the test environment as the red. Accepted gap |
| Result page renders the wrong branch (FN-004-a) | Live local check with a screenshot |
| Java does not compile / style / hygiene | `marlo-verify` Gates 1, 2, 4 |
| Undoubled apostrophe or stray brace in new keys | `marlo-verify` Gate 6 |

## 7. Constitutional Compliance Checklist

- [x] Phase replication: unchanged code; FN-001 only stores the posted value in the current phase.
- [x] Save validation: unchanged.
- [x] Permissions: FN-003 narrows an action to the existing menu rule; nothing widened.
- [x] Specificity: not applicable.
- [x] Migrations: not applicable.
- [x] i18n: new keys in `global.properties` and the overriding custom files; Gate 6 clean.
- [x] Code style: Checkstyle delta 0.
- [x] Branching: feature branch from `staging`, `--no-track`; merge target `staging`.

## 8. Decision Log

- 2026-12-15 — Spec written after the fixes were committed, at the owner's request to run the AKILI validation. The
  three fix commits predate the spec and carry no `[SPEC:]` prefix; rewording them is the owner's call.
- 2026-12-15 — Covering-spec check: `docs/specs/domain/projects/design.md` names the `submit` route only; no active
  spec describes the changed behaviour, so none is amended.
