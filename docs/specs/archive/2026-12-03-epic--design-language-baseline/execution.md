# Design Language Baseline — Execution Log

## Document Control

| Field | Value |
|---|---|
| Spec | `epic/design-language-baseline` |
| Approval Mode | gated (from `requirements.md`) |
| Branch | `docs/design-language-baseline` (renamed from `docs/akili-spec-hygiene` on 2026-12-03, owner; worktree `MARLO-akili-docs`) |
| Execution start | 2026-12-02, HEAD `fcf7cbb28d` |
| Leader | Claude Code, `opus` (T1) |
| Implementer / Reviewer | `.claude/agents/akili-implementer.md` (`sonnet`) / `.claude/agents/akili-reviewer.md` (`opus`) |
| Budget (design.md §18) | 11 tasks · ~2,000 LOC cap · ~28 review rounds (raised from ~1,030 LOC / ~20 rounds by the owner, 2026-12-03) |

### Pre-run decisions

- 2026-12-02 — **Persona drift acknowledged; run continues on the current personas.** `akili doctor --agents`
  (akili-specs v2.47.0) reports all four `.agents/*.md` personas `UNMARKED`; the deployed `implementer.md` carries
  no 60-call checkpoint bound and no `STATUS: CHECKPOINT` report. `--fix` was not run: it rewrites shared
  constitutional files on a spec branch. Owner decision ("sí, sigue con los personajes actuales"). Risk accepted:
  documentation-only epic.
- **Pending items for `staging`** (not edited on this branch): (1) persona upgrade of `.agents/*.md` via
  `akili doctor --agents --fix`, preserving the MARLO-specific sections; (2) the doctor's `RETIRED nestjs-expert`
  notices at `AGENTS.md:447` and `CLAUDE.md:363`.

## Task Execution History

### EPIC-DLB-T01 — Verification script — PASS (attempt 2)

- **Attempt 1** (2026-12-02) — Implementer `sonnet`, effort `high`.
  - Skills: none assigned. Deviation from the task list: `cognitive-doc-design` was dropped because this task writes a shell
    script, not a document; `marlo-commit` is used at the Leader's commit step.
  - Files changed: `docs/specs/epic/design-language-baseline/tools/check-baseline.sh` (new, 620 lines).
  - Implementer verification: baseline run exit 1 — FAIL AC-001, 003, 004, 005, 006, 007, 008, 009, 010, 011, 012
    (prd pointer only); PASS AC-013. Mutation (`--marlo-brand` removed, `--css`) → AC-001 FAIL.
  - Evidence re-run (Leader inline): same verdict lines, exit 1; mutation reproduced → **VERIFIED**.
  - Not Done / Assumptions (verbatim summary): worksheet cross-check exercised on a scratch worksheet only (T02
    creates `tools/inventory.tsv`); the script header's FORMAT CONTRACT is what T03–T10 must write to; drift guards
    `EXPECT_TOKENS`/`EXPECT_HEADINGS`/`EXPECT_SCREENS`; checks beyond the DD-9 text (AC-007 lists every `@media`
    value, AC-006 required shell elements, AC-012 NF-002 titles); heuristics (autoSave negation window, literal
    include closure). Leader adjudication: no owed item within T01's scope. The worksheet cross-check is carried
    forward to T02.
  - Reviewer (`opus`): **FAIL**
    1. Discovered Issue: §9.3 breakpoint extraction (l.334–335) and §8.6 Breakpoint-column extraction (l.252) treat
       every 3–4-digit number as a breakpoint. The spec's own cite style (`marlo-redesign.css:594,752`,
       `:433,1473,1522`) and dates (`2026-12-02`) would produce false FAILs, and the FORMAT CONTRACT says nothing
       about §9.3 or cites inside the §8.6 cell. Violated: design.md §15 DD-9 AC-007 / AC-004 rows. Remediation: strip
       `file.css:N[,N…][-N]` and `:N[,N…]` cite runs and ISO dates, or extract only `px`-suffixed or declared-list
       numbers; state the shape in the FORMAT CONTRACT; add a mutation where §9.3 holding `:594,752` must PASS.
    2. Discovered Issue: AC-004 reports "names no selector" only for §8.5 (l.245); a §8.6 row with no selector passes,
       so that half of AC-004 cannot fail. Line 236 also drops backticked tokens that contain a space, so descendant
       selectors are never checked. Violated: requirements §6 AC-004; the task's disqualifier. Remediation: require
       at least one resolving selector on each §8.6 row (the namespace root class) and keep selectors that contain
       spaces.
    - ADVISORY: copy the FORMAT CONTRACT into the T03–T10 briefs; AC-006 skips negated lines even for required
      terms (l.306); AC-001 silently skips `--marlo-x-*` shorthand (l.147); AC-007 does not check that the 1500 cap is
      listed in §9.3 (FN-009); the AC-005 regex (l.264) may flag compliant DD-6 wording, so test it against the T05
      text; AC-013 prints its `ok` line on fail (l.603); `ret_pat` is unused; l.486 is a no-op.
- **Attempt 2** (2026-12-02) — fresh Implementer `sonnet`, effort `xhigh` (bumped one level after the FAIL). The brief carried
  the Reviewer report verbatim plus the attempt history.
  - Files changed: `docs/specs/epic/design-language-baseline/tools/check-baseline.sh` (edited in place, 632 lines).
    Added `strip_cites()` (removes A2-N keys, ISO dates and `:N[,N…][-N]` cite runs, keeps `:768px`), applied before
    number extraction in AC-007 §9.3 and the AC-004 §8.6 Breakpoint cell. AC-004 now reports "names no selector" for
    every §8.5 and §8.6 row. Descendant selectors are kept and each part is checked. The FORMAT CONTRACT now states the
    AC-004 and AC-007 shapes.
  - Implementer verification: baseline verdicts identical to attempt 1, exit 1. `--marlo-brand` mutation → AC-001
    FAIL. Mutations: (a) §9.3 with `marlo-redesign.css:594,752 and :433,1473,1522 and :12-40, reviewed 2026-12-02` →
    AC-007 PASS, control bare `4321` → FAIL; (b) §8.6 cell `file.css:12,40` → AC-004 PASS; (c) §8.6 row with no
    selector → AC-004 FAIL; (d) `.prq-btn .nosuch` → FAIL; (e) `.prq-btn .prq-badge` → PASS. Full good fixture → all
    PASS, exit 0.
  - Not Done / Assumptions (verbatim summary): only `:N` cite runs are stripped (`lines 594, 752` is not; the contract
    says write `:594,752`); widths must be written `768px`; the attempt-1 good fixture lacked §8.6 selectors and now
    correctly fails. No owed item.
  - Evidence re-run (Leader inline): baseline verdict lines and exit 1 identical; brand mutation FAIL; fixtures a–e
    re-run and reproduced (a, b, e PASS; c, d FAIL) → **VERIFIED**.
  - Reviewer (`opus`): **PASS** — both attempt-1 issues closed, no regression in the delta. The strip cannot hide a
    real unlisted breakpoint: a bare number next to a cite survives, and §9.3's reverse completeness check still FAILs.
    - ADVISORY: a cite with a space after the comma (`:594, 752`) is not stripped and would false-FAIL; either tolerate
      it or state the no-space rule explicitly. The AC-004 contract lines are dense; split them into §8.5 and §8.6
      sub-bullets.

**Red run (baseline on today's `docs/ux-ui/design.md`, HEAD `fcf7cbb28d`, exit 1) — verdict lines verbatim:**

```
FAIL AC-001 4 sub-check(s) failed
FAIL AC-003 11 sub-check(s) failed
FAIL AC-004 3 sub-check(s) failed
FAIL AC-005 8 sub-check(s) failed
FAIL AC-006 8 sub-check(s) failed
FAIL AC-007 2 sub-check(s) failed
FAIL AC-008 12 sub-check(s) failed
FAIL AC-009 1 sub-check(s) failed
FAIL AC-010 2 sub-check(s) failed
FAIL AC-011 2 sub-check(s) failed
FAIL AC-012 1 sub-check(s) failed
PASS AC-013 2 epic commits touch only docs/, reports/ and CLAUDE.md
```

Key sub-lines later tasks cite: AC-008 `ok derived universe = 136 screens (P-19)`; AC-012 `BAD prd.md §9 #8 does not
cite design.md §13 #3 (reads: design.md` §12.)`, with every P-11 citer and the §1–§13 titles `ok`; AC-005 flags the
unconditional macro wording at `design.md:283, 359, 407, 464`; AC-006 flags the language selector at §5.1 (header and
footer lines). AC-002 has no script part (OWNER line).

**Mutation run** (`--marlo-brand` line removed from a scratch copy of `marlo-redesign.css`, `--css <copy> --only AC-001`):

```
FAIL AC-001 6 sub-check(s) failed
  BAD  :root declares 64 --marlo-* tokens, P-1 says 65 (re-verify NF-001)
  BAD  §7.2 lists no --marlo-* token name
  BAD  category headings in :root are [14 18 25 32 39 46 55 61 67 73 79 84 93 97 105] (15), P-1 says [14 18 26 33 40 47 56 62 68 74 80 85 94 98 106]
  BAD  §7 does not state the number of token categories
  BAD  §7 does not cite the :root range 13-111
  BAD  §7 never names Figtree (header.ftl loads weights: 400 500 600 700)
```

- **Final status:** PASS (attempt 2 of 3). Requirements covered: NF-001 and the script half of AC-001 … AC-013.
- **Decisions made:** dropped `cognitive-doc-design` (script task). Attempt 1's "worksheet cross-check exercised on
  a scratch worksheet only" was judged not owed by T01.
- **Forward pointers:**
  - T02: run AC-008 against the real `tools/inventory.tsv`.
  - T03–T10: copy the script header's FORMAT CONTRACT into every brief. Cites are written `:594,752` (no space);
    widths are written `768px`.
  - T05: test the AC-005 wording regex (script l.264) against the DD-6 text.
  - T06: AC-007 does not check that the 1500 cap is listed in §9.3; the owner review covers it.
- **Issues encountered:** the deployed persona has no checkpoint bound (see Pre-run decisions); no runtime events.
- **spawns:**
  - Implementer: 47 calls, 243,866 tokens, ended partial.
  - Reviewer: 18 calls, 94,757 tokens, ended complete (FAIL).
  - Implementer: 11 calls, 119,333 tokens, ended partial.
  - Reviewer: 3 calls, 43,794 tokens, ended complete (PASS).
- **Running totals vs budget (design.md §18):**
  - Tasks: 1 / 11.
  - LOC: ~632 script + log lines / ~1,030. Over its line: the script estimate was ~160.
  - Review rounds: 2 / ~20.
  - Tripwire not crossed.
- **Gate:** gated mode — waiting for the owner.

### EPIC-DLB-T02 — Derive the §4 universe and settle CTAs with the owner — PASS (attempt 1)

- **Bridge Step 0 record:** `vendored (4.11.0, modified: 1 files: scripts/bin/darwin-arm64/impeccable)`.
  - Copy `/Users/ktanaka/.claude/skills/impeccable`; Home `/Users/ktanaka`.
  - Hash method: `shasum -a 256` over the 63 paths of the `UPSTREAM.md` checksum block. `SKILL.md` was hashed with the
    bridge's reference `node -e` command, which strips the `metadata:` block. All 63 match. The only unlisted file
    (beyond `LICENSE`, `NOTICE`, `UPSTREAM.md`) is the engine binary.
  - Engine probe: `~/.claude/skills/impeccable/scripts/bin/darwin-arm64/impeccable engine-probe` → `impeccable-engine
    0.1.18`, exit 0 → `ready (location 2, engine 0.1.18)`. `scripts/VERSION` says 0.1.30 (environment finding, as
    design.md's header predicts).
  - Second copy `/Users/ktanaka/.agents/skills/impeccable`: not selected, not hashed.
- **Attempt 1** (2026-12-02) — Implementer `sonnet`, effort `high`.
  - Skills: none assigned; same deviation as T01, because this task writes a TSV worksheet.
  - Files: `docs/specs/epic/design-language-baseline/tools/inventory.tsv` (new, 136 data rows + header).
  - Counts: 111 Operate `button[name="save"]`; 15 Operate with another CTA; 10 Read (3 by decision, 7 by fallback).
  - Implementer verification:
    - `comm -3` of the worksheet paths against the script universe → 0 lines.
    - AC-008 (uncapped copy): only `ok worksheet 136 screens compared` among the worksheet lines.
    - Falsifiers: dropping `deliverableList.ftl` → `screen missing from the worksheet`; a bad CTA `.no-such-class` →
      worksheet BAD; `.addButton` on a save screen → BAD.
  - Evidence re-run (Leader inline):
    - `wc -l` = 137; every row has 6 fields.
    - Mode/CTA counts reproduced.
    - Uncapped AC-008 → `ok worksheet 136 screens compared`, no worksheet BAD line.
    - Dropping the `projectsList.ftl` row → `BAD screen missing from the worksheet: crp/views/projects/projectsList.ftl`.
    - Result: **VERIFIED**.
  - Waiting for the owner's per-row decisions (DD-2 owner check); the Reviewer runs after them.
- **Owner decisions at the DD-2 owner check** (2026-12-02, "sigue con lo recomendado"):
  - Accepted as proposed: rows 1–5, 7–10, 12, 23–25 of the owner list. `ai/aiDashboard.ftl` stays Operate with
    `button[name="save"]`: the save button renders (`buttons-projects.ftl:46`) and the page JS looks it up
    (`aiDashboard.ftl:152`).
  - #11 `crp/views/home/dashboard.ftl` → **Read**. Its only control, `#scheduleJump`, is navigation. Execute-time spec
    edit: `requirements.md` FN-011 now defers to DD-2 rule 4 for the home dashboard. Decision Log entry written,
    including the closure sweep.
  - #6 `crp/views/admin/marloInstitutions.ftl` → **Operate `[data-prq-action="accept"]`**, the row-level accept the user
    sees, instead of the dialog's `[data-prq-confirm]`. It is rendered only while requests are pending (note). It is
    rendered through `[#import]` (`reviewBody.ftl:5` → `institutionRequestMacro.ftl`), so the owner approved
    extending `check-baseline.sh`'s CTA lookup to follow `[#import]` (a change to the T01 artifact, reviewed under
    T02).
  - #13–22 list screens: use a selector unique to the "Add" control within each view where one exists; otherwise keep
    the class and say so. Notes record that the Add controls render only with `canEdit`.
  - Execute-time spec edit: `design.md` DD-2 rule 3 and P-17 now cite `global/pages/loginForm.ftl` (included by
    `global/views/login/login.ftl:17`). This is a path clarification; the meaning is unchanged. Closure sweep:
    `loginForm` appears elsewhere only in `judgment.md` (a historical review record, not edited) and the worksheet
    (already full path).
- **Continuation 1** (Implementer `sonnet`, effort `high`) applied the owner decisions.
  - `check-baseline.sh`: `build_clo` splits the edges into `inc.map` (includes only) and `all.map` (includes and imports);
    `walk_clo` is shared; `closure_cta` feeds only `cta_missing`; save detection stays on the include closure. FORMAT
    CONTRACT AC-008 line updated.
  - Save-control set before and after: identical, 111 screens.
  - `projectInnovationList.ftl` CTA narrowed to `.dlv-toolbar__end .dlv-btn--primary` (the old one also matched the
    empty-state link, l.187). Two rows are kept and noted as not unique: `projectContributionsCrpList.ftl` (l.328 and
    l.380, identical blocks under exclusive conditions) and `studiesList.ftl` (two Add links, l.34–35).
  - Falsifiers: `[data-prq-nosuch]` → BAD; with imports disabled `[data-prq-action="accept"]` → BAD;
    `.addButtonNoSuch` → BAD.
  - Leader edit: replaced 19 stale "Proposed, owner to confirm" note fragments with "Owner decided 2026-12-02".
- Evidence re-run (Leader inline): uncapped AC-008 → only `ok worksheet 136 screens compared`; full-run verdicts equal
  to T01's red run; the HEAD (pre-change) script → `BAD worksheet crp/views/admin/marloInstitutions.ftl: CTA
  [data-prq-action="accept"] not found…`, which proves the import path → **VERIFIED**.
- **Final counts (corrected):** 136 rows — 111 Operate `button[name="save"]`, 15 Operate with another CTA, 10 Read.
  The Reviewer brief said 16/9 by mistake; the worksheet is right.
- Reviewer (`opus`): **PASS**.
  - Checked: shape; no Operate `—`; no `file:line` in a CTA cell; owner decisions match the rows.
  - Evidence verified at source for 26 rows: all 25 owner-list rows and a cross-area sample of save rows.
  - The import extension stays within the owner approval and the check can still fail.
  - The FN-011 edit sits within the approved meaning (FN-012 and Q-7 already said that a screen with no action of
    its own is Read), so it is not a Pivot. The DD-2/P-17 edit is a path clarification.
  - ADVISORY:
    1. Correct the 16/9 counts to 15/10 (done above).
    2. Following `[#import]` weakens the presence check for generic class names, which can be found in a library the
       screen never renders.
    3. The two non-unique rows resolve to the first match at runtime. Carry this into the §4 Notes (T03).
    4. Two notes say "Owner decided" without a date.
    5. The new header line of the script is about 150 chars.
- **Final status:** PASS. Requirements covered: FN-011 and FN-012 (worksheet half); the AC-008 worksheet checks.
- **Decisions made (execute-time spec edits):**
  - `requirements.md` FN-011 and its Decision Log entry.
  - `design.md` DD-2 rule 3 and P-17 path.
  - Script CTA lookup follows `[#import]` (owner-approved).
- **Forward pointers:**
  - T03: copy the worksheet rows as they stand. Carry the not-unique notes (`projectContributionsCrpList`,
    `studiesList`), the canEdit notes and the `marloInstitutions` "pending requests" note into §4 Notes.
  - T03: the kaizen P7 note on `admin/marloInstitutions.ftl`.
  - Next Reviewer brief: carry the FN-011 and DD-2/P-17 edits once more as named conformance checks.
- **spawns:**
  - Implementer: 38 calls, 159,756 tokens, ended partial (owner pause).
  - Implementer: 19 calls, 140,114 tokens, ended complete.
  - Reviewer: 29 calls, 94,141 tokens, ended complete (PASS).
- **continuations:** 1 (apply the owner decisions; not a rework).
- **Running totals vs budget (design.md §18):**
  - Tasks: 2 / 11.
  - LOC: ~820 (script ~660, worksheet 137, spec edits ~20) / ~1,030.
  - Review rounds: 3 / ~20.
  - Tripwire not crossed, but LOC is at about 80% after 2 of 11 tasks; the owner was warned at T01.
- **Gate:** gated mode — waiting for the owner.
- **Owner gate (T02, 2026-12-02):** commit approved, and the LOC cap was raised to ~2,000 ("tope 2000 líneas"). The
  execute-time spec edit adds a row to `design.md` §18. The tripwire now compares against ~2,000 LOC.

### EPIC-DLB-T03 — Write §4 Screen Inventory — PASS (attempt 1)

- **Attempt 1** (2026-12-02) — Implementer `sonnet`, effort `medium`, skill `cognitive-doc-design`.
  - Files: `docs/ux-ui/design.md`, §4 only (+177/−110).
  - §4 intro rewritten to the DD-2 derivation rule, with Page mode, Primary CTA and path bases; it keeps the
    constitutional-event sentence. §4.1–§4.13 are tables (Screen · Page mode · Primary CTA · Notes), and the new §4.14
    *Shared pages* has 4 rows. The 136 rows are copied from `tools/inventory.tsv`; legacy rows are marked
    "(legacy, frozen)".
  - Implementer verification:
    - `--only AC-008` → `PASS AC-008` (`ok §4 has 136 screen rows`, `ok worksheet 136 screens compared`).
    - Own (path, mode, CTA) diff of §4 against the worksheet → empty.
    - Falsifier: the `impactPathway/clusterActivities.ftl` CTA set to `—` → FAIL.
    - `^## ` lines identical to HEAD.
  - Evidence re-run (Leader inline):
    - Full run: `PASS AC-008 §4 rows = the 136-screen universe, modes and CTAs valid and found in the views`. Every
      other verdict is unchanged from T01's red run (AC-013 PASS).
    - Independent falsifier: the `powb/powb_crpStaffing.ftl` CTA set to `—` → `FAIL AC-008 2 sub-check(s) failed`.
    - Result: **VERIFIED**.
  - Reviewer (`opus`): **PASS**.
    - Rows match the worksheet per subsection.
    - Notes verified at source: `institutionRequestMacro.ftl:213`, `boardSummaries.ftl:631/633`,
      `projectContributionsCrpList.ftl:328/380`, `dashboard.ftl:263`, `marloNotifications.ftl:45/63`, login, aiDashboard.
    - Ghost row gone; P7 text carried word for word; no clause IDs on rows.
    - Both citers resolve: `domain/projects` §4.4, `domain/ai-services` §4.
    - The dropped old entries (`projectBudgetByCoAs`, `projectCaseStudies`, `projectCaseStudy`) are unrouted, so they
      are correctly outside the universe.
    - The FN-011 and DD-2/P-17 amendments conform.
    - ADVISORY (wording only):
      - The `marloNotifications.ftl` note order makes `:63` read as the System Reset button.
      - The `boardSummaries.ftl` note leaves `:633` unexplained.
      - The intro says Notes carry evidence for Read rows; they carry a reason.
- **Final status:** PASS. Requirements covered: FN-011, FN-012; AC-008 (script part PASS).
- **Kaizen P7** (`changes--partner-request-approval-per-unit`, `### P7`) is satisfied by this commit: the ghost
  `superadmin/marloInstitutions.ftl` row is removed and the review-screen note is on `admin/marloInstitutions.ftl`. The
  kaizen apply pass on `staging` can mark P7 applied; its entry file is not edited here.
- **Decisions made:** none beyond the brief.
- **spawns:**
  - Implementer: 11 calls, 98,585 tokens, ended complete.
  - Reviewer: 18 calls, 70,072 tokens, ended complete (PASS).
- **Running totals vs budget** (design.md §18, cap ~2,000 LOC):
  - Tasks: 3 / 11.
  - LOC: ~1,110 / ~2,000.
  - Review rounds: 4 / ~20.
  - Tripwire not crossed.
- **Gate:** gated mode — waiting for the owner.

### EPIC-DLB-T04 — §7 Design Tokens and §13 gaps — PASS (attempt 2)

- **Owner decisions** (2026-12-03, "si"):
  - **§7.5 approved with MUST on all four rules.** The Leader applied the owner-dictated wording verbatim: "MUST
    style", "MUST scope", "MUST reset", alongside the existing "MUST NOT declare". This is an owner-dictated text
    change to the deliverable, so it goes to the Reviewer as a delta.
  - **`cpi` entry in §13 #10 approved as written** (DD-10).
  - **Branch renamed** (local only, never pushed) from `docs/akili-spec-hygiene` to `docs/design-language-baseline`.
    Live references updated in `tasks.md` (Branching), `requirements.md` §7 and this log's Document Control.
    Historical mentions are left unedited: `proposal.md`, `archive/`, `kaizen/`, and
    `enhancement/logging-standardization/execution.md`.
- **Attempt 1** (2026-12-02/03) — Implementer `sonnet`, effort `high`, skill `cognitive-doc-design`.
  - Files: `docs/ux-ui/design.md` §7 and §13 (+53/−11).
  - Implementer verification:
    - AC-001 PASS (65 tokens, 15 headings, `13-112`, Figtree 400/500/600/700).
    - AC-003 PASS.
    - AC-005 still FAIL (T05 scope), but its Form-controls BAD line is gone.
    - Falsifiers `--marlo-nonexistent` → AC-001 FAIL, `#B03029` → AC-003 FAIL.
    - `^## ` unchanged.
  - Evidence re-run (Leader inline):
    - Full run: PASS AC-001, 003, 008, 013.
    - Independent falsifiers: `--dlv-danger #B03020` → `FAIL AC-003 … quoted #b03020 is on none of the cited
      lines`; table `--marlo-danger-txt` → `FAIL AC-001 … token not declared in :root`.
    - Result: **VERIFIED**.
  - Reviewer (`opus`): **FAIL**
    1. Discovered Issue: the §7.2 Form-controls row says "for other fields the macro is the default". DD-6 says no
       such thing, so it adds an unapproved preference to a constitutional rule cell. It also omits DD-6's permissive
       clause that a control needing none of the hooks may be a namespace component, so the row reads stricter than
       option B. AC-005 cannot catch it. Violated: design.md §5.1 §7 row ("the Form-controls row is amended to the
       DD-6 rule"); §15 DD-6 ("Controls that need none of this … may be namespace components"); requirements
       DLB-FN-007. Remediation: "A `customForm` macro is mandatory for a field that carries the QA feedback hook or a
       server-side field error; every control, macro or not, keeps the hooks listed in §8.4; a control that needs
       none of them may be a namespace component." No preference word.
    - Conformant:
      - Every `file:line` holds (`:root` 13–112, `header.ftl:41,44,51`, `--marlo-guide-lift` l.1516/1524 outside
        `:root`, the four `#B03028`, `cpi` 25–31).
      - FN-004/DD-10; FN-002 (no Helvetica left); the heading-scale sentence is carried from the old row, not new
        scope.
      - §13 numbering kept; `prd` §13 #3 holds in meaning.
      - DD-4 values only in §13; `^## ` unchanged.
    - ADVISORY:
      - The §8.4 pointer is broken until T05; do not accept T05 until §8.4 lists `name`, `div[listname]` and
        `label[for="<name>"]`.
      - §7.4 "headings take their size from the namespace stylesheet" is uncited; consider
        `projectContributionCrpRedesign.css:43`.
      - The AC-002 owner review was still open at review time (it has since been approved).
- **Attempt 2** (2026-12-03) — fresh Implementer `sonnet`, effort `xhigh`; the brief carried the Reviewer report verbatim
  and the attempt history.
  - Files: `docs/ux-ui/design.md`, §7.2 Form-controls row only. New text: "A `customForm` macro is mandatory for a
    field that carries the QA feedback hook or a server-side field error; every control, macro or not, keeps the hooks
    listed in §8.4; a control that needs none of them may be a namespace component."
  - Implementer verification: AC-001 and AC-003 PASS; AC-005 has no BAD on the row (remaining at l.350, 510, 567 and
    the hook mentions, T05 scope); no "default" in §7.
  - Evidence re-run (Leader inline): full-run PASS on AC-001, 003, 008, 013; row 448 as quoted; `default` count in §7 =
    0 → **VERIFIED**.
  - Reviewer (`opus`): **PASS**.
    - The Form-controls issue is closed: the row uses DD-6's terms, includes the permissive clause and has no
      preference word.
    - §7.5 MUST wording matches FN-003 one for one; AC-002 holds; no new obligation is added (strength of wording only).
    - ADVISORY:
      - T05 must write the hook list (`name`, `div[listname]`, `label[for="<name>"]`) into §8.4 itself, or the §7.2
        cross-reference breaks.
      - "a field that carries" vs DD-6 "every field that must carry": same meaning.
      - The §13 #10 hex values can drift; `/akili-audit` should re-measure them.
- **Final status:** PASS (attempt 2 of 3). Requirements covered: FN-001 … FN-004, FN-010 (§13 part); AC-001 and AC-003
  (script PASS), AC-002 (owner approved 2026-12-03).
- **Forward pointers:**
  - T05 (copied into its brief):
    - Write the hook list into §8.4 itself.
    - Test the AC-005 regex against the DD-6 text.
    - Remaining AC-005 BADs to clear: `design.md:350` (§5.2), `:510` (§8.4), `:567` (§12 row, which belongs to T07).
- **spawns:**
  - Implementer: 14 calls, 115,210 tokens, ended complete.
  - Reviewer: 17 calls, 69,475 tokens, ended complete (FAIL).
  - Implementer: 5 calls, 83,496 tokens, ended complete.
  - Reviewer: 9 calls, 49,683 tokens, ended complete (PASS).
- **Running totals vs budget** (cap ~2,000 LOC):
  - Tasks: 4 / 11.
  - LOC: ~1,180 / ~2,000.
  - Review rounds: 6 / ~20.
  - Tripwire not crossed.
- **Gate:** gated mode — waiting for the owner.

### EPIC-DLB-T05 — §8 Components and §5.2 macro rule — PASS (attempt 2)

- **Attempt 1** (2026-12-03) — Implementer `sonnet`, effort `high`, skill `cognitive-doc-design`.
  - Files: `docs/ux-ui/design.md` §5.2 "Macros" bullet, §8 intro, §8.4 rewritten (rule by purpose + hook table), new
    §8.5 *Redesign components* (10 rows), new §8.6 *Screen namespaces* (10 rows). +53/−3.
  - Red run (T01): AC-004 FAIL (§8.5/§8.6 missing); AC-005 FAIL, 7 BADs.
  - Implementer verification: AC-004 PASS; AC-005 FAIL on one BAD, `design.md:617` (§12 row "`forms.ftl` as the
    single source of form macros", T07 scope); AC-001, 003, 008, 013 PASS.
  - Evidence re-run (Leader inline): same output → **VERIFIED**.
  - Reviewer (`opus`): **FAIL**
    1. Discovered Issue: §8.4 hook row "`s.fielderror` … no script reads it" is false. The tag renders `.fieldError`,
       read by `fieldsValidation.js:250` (`verifyMissingFields`) and `globalUnitManagement.js:479`
       (`highlightServerValidationErrors`). Violated: DD-6, P-3, FN-007.
    2. Discovered Issue: the retained "A new component MUST be added under `WEB-INF/global/macros/`" contradicts
       DD-5/DD-6 and §8.5/§8.6 (namespace components live in screen stylesheets). Violated: DD-6, DD-5, §5.1 §8 row.
    - Conformant: rule text in DD-6 terms with no added preference; all `fieldsValidation.js`, `autoSave.js`,
      `forms.ftl` cites hold; only `feedbackAutoImplementation.js` reads `qaComment`; §8.5 namespaces per DD-5;
      sampled selectors and every `@media` value resolve; §8.6 palette matches §13 #10; leaving the §12 row is
      correct (T07 Scope "amend the `forms.ftl` row to DD-6").
    - ADVISORY: "Tests: AC-005 PASS" cannot hold in T05 while the §12 row is T07's; record AC-005 as known-red owned
      by T07.
- **Attempt 2** (2026-12-03) — fresh Implementer `sonnet`, effort `xhigh`; brief carried both findings.
  - Files: `docs/ux-ui/design.md` §8.4 only. Hook row now `s.fielderror` → `.fieldError` citing
    `fieldsValidation.js:250`; hook-readers bullet lists `.fieldError`; Components paragraph narrowed to "A new
    **macro** MUST be added under `WEB-INF/global/macros/` … §8.1–§8.2. A new redesign component lives in its
    screen's namespace stylesheet and gets a §8.5 row; a new namespace gets a §8.6 row."
  - Evidence re-run (Leader inline): AC-004 PASS; AC-005 single BAD `:617`; AC-001, 003, 008, 013 PASS;
    `fieldsValidation.js:250` and `globalUnitManagement.js:479` read as cited → **VERIFIED**.
  - Reviewer (`opus`, resumed): **PASS**. Both findings closed; the Components sentence is bookkeeping and adds no
    preference beyond DD-5/DD-6.
    - ADVISORY: `outcomes.js:1323`, `projectLocations.js:707` (and likely `innovationFormRedesign.js:368`) read a
      JS-painted `.fieldError`, not the server-rendered element.
- **Owner decisions** (2026-12-03, "si"): rule text in §5.2 and §8.4 approved; the ADVISORY applied by the Leader
  (one cell): the three JS-painted readers dropped, leaving `fieldsValidation.js:250` and
  `globalUnitManagement.js:479`. Re-run after the edit: AC-004 PASS; AC-005 single BAD `:617`.
- **Final status:** PASS (attempt 2 of 3). Requirements covered: FN-005 … FN-007; AC-004 (script PASS); AC-005
  **known-red owned by T07** — every sub-check passes except the §12 row at `design.md:617`; owner reviewed the rule
  text.
- **Forward pointers:**
  - T07: amend the §12 `forms.ftl` row to DD-6; AC-005 must turn PASS there.
  - T10: `trd.md:364` points to §8 — align it with the rule by purpose.
  - Pending items (staging): `.agents/implementer.md:62`, `.agents/reviewer.md:111` alignment with DD-6 (unchanged).
- **spawns:**
  - Implementer: 19 calls, 129,796 tokens, ended complete.
  - Reviewer: 24 calls, 69,977 tokens, ended complete (FAIL).
  - Implementer: 7 calls, 89,227 tokens, ended complete.
  - Reviewer (resumed): 3 calls, 73,755 tokens, ended complete (PASS).
- **Running totals vs budget** (cap ~2,000 LOC):
  - Tasks: 5 / 11.
  - LOC: ~1,290 / ~2,000.
  - Review rounds: 8 / ~20.
  - Tripwire not crossed.
- **Gate:** gated mode — owner approved commit 2026-12-03.

### EPIC-DLB-T06 — §5.1 Shell and §9 Responsive — PASS (attempt 1)

- **Attempt 1** (2026-12-03) — Implementer `sonnet`, effort `medium`, skill `cognitive-doc-design`.
  - Files: `docs/ux-ui/design.md` §5.1 (shell list rewritten from the P-25 template set), §9.1 amended, new §9.3
    *Breakpoints of the shared layer*, new §9.4 *Viewports*. +28/−4.
  - Red run (T01): AC-006 FAIL (8 BADs: language selector named in the `header.ftl` and `footer.ftl` bullets; Global
    Unit switcher, phase selector, main menu, help not named; "version" and "licen" absent from `footer-info.ftl`);
    AC-007 FAIL (§9.3, §9.4 not found).
  - Implementer verification: AC-006, AC-007 PASS; falsifiers — a language selector in §5.1 → AC-006 FAIL; `1300` in
    §9.3 → AC-007 FAIL. `marlo-redesign.css` matches the design row (767 `:433,1473,1522`; 992 `:594`; 1335 `:603`;
    cap `max-width: 1500px` `:124`); `:752` is the hamburger comment, cited beside `:594` as DD-7 does.
  - Evidence re-run (Leader inline): full run PASS AC-001, 003, 004, 006, 007, 008, 013; AC-005 single BAD (§12
    `forms.ftl` row, T07); the @media lines and `global.js:185-187` (500 ms `setTimeout`) as cited → **VERIFIED**.
  - Reviewer (`opus`): **PASS**, no advisories. §5.1 matches P-25 and the l.70 row with every cite holding; phone
    stance unchanged (Q-4); §9.3 lists only `marlo-redesign.css` values and points per-screen breakpoints to §8.6;
    §9.4 matches DD-7 with the capture note and without 1440x900; the straddle sentence restates DD-7 and adds no
    obligation.
- **Owner decision** (2026-12-03): the phone-stance sentence in the §9 intro is confirmed as written ("MARLO targets
  desktop-first, with graceful degradation to tablet. Phone-sized screens are *not* a primary use case for data
  entry …").
- **Final status:** PASS (attempt 1 of 3). Requirements covered: FN-008, FN-009, FN-015; AC-006, AC-007 (script PASS;
  owner confirmed the phone stance).
- **spawns:**
  - Implementer: 10 calls, 102,563 tokens, ended complete.
  - Reviewer: 17 calls, 54,658 tokens, ended complete (PASS).
- **Running totals vs budget** (cap ~2,000 LOC):
  - Tasks: 6 / 11.
  - LOC: ~1,350 / ~2,000.
  - Review rounds: 9 / ~20.
  - Tripwire not crossed.
- **Gate:** gated mode — owner approved commit 2026-12-03.

### Execute-time amendment A1 — Innovations in §8.6 and §13 #10 (amends EPIC-DLB-T05) — PASS (attempt 2)

- **Trigger** (2026-12-03): the owner asked whether Innovations and OICRs were covered. The Leader found the
  Innovations redesign (A2-2613: `innovationForm.css` on `.dlf.inf`, `innovationList.css` on `.dlv.inv`) recorded in
  `proposal.md:72` but absent from §8.6 and §13 #10. OICRs (`projectStudy.ftl`, `study.ftl`, `projectStudies.css`)
  are legacy and correctly appear only in §4. A sweep of every stylesheet carrying custom properties or
  `var(--marlo-*)` found no other screen missing from §8.6; the owner's follow-up (homepage, project list,
  deliverables) was already covered by the `(home)`, `(clusters)`, `dlf` and `dlv` rows.
- **Owner decision** (2026-12-03): "sí, aplica la enmienda de Innovations"; separate commit approved.
- **Attempt 1** — Implementer `sonnet`, effort `medium`. Two §8.6 rows (`dlf` + `inf` Innovation form, 600/767/991;
  `inv` on `dlv` Innovations list, `none`) and a §13 #10 paragraph (`--inf-rl` scale; `%23B03028` in five SVG data
  URIs, `innovationForm.css:1064,1389,1496,1550,1636`). Falsifier: `inf` breakpoint `1300` → AC-004 FAIL.
  - Evidence re-run (Leader inline): PASS AC-001, 003, 004, 006, 007, 008, 013; AC-005 single T07 BAD; the five
    literals and the @media set confirmed → **VERIFIED**.
  - Reviewer (`opus`): **FAIL** — 1. Discovered Issue: §13 #10 says "two further items" and misses the list's
    hardcoded copy of the readiness scale (`innovationList.css:45,50-58`, same ten values as
    `innovationForm.css:1255-1264`). Violated: design.md §13 #10 freeze; spec DD-4. Both §8.6 rows and the `inv`
    palette claim (`projectInnovationList.ftl:10-11` loads `deliverableList.css`; root `.dlv.inv`) confirmed. Not
    blocking: `innovationList.css:97` `#DCC4BF` is not a palette copy.
- **Attempt 2** — same Implementer resumed, effort `high`. "three further items" with the `.inv-rl` literals; `inv`
  Palette cell ends "; readiness scale hardcoded, §13 #10". `#DCC4BF` not added.
  - Evidence re-run (Leader inline): same PASS set; `innovationList.css:45,50-58` confirmed → **VERIFIED**.
  - Reviewer (`opus`, resumed): **PASS**. "Five namespaces" wording (l.455, l.663) stays honest: the innovation screens
    reuse the `dlf` / `dlv` copies and add no namespace that re-declares the palette.
- **Final status:** PASS (attempt 2 of 3). FN-006 / AC-004 still PASS; §13 #10 record complete for A2-2613.
- **Forward pointer:** T07 — the A2-2613 §12 row now has §8.6 rows to point to.
- **spawns:**
  - Implementer: 9 calls, 92,140 tokens, ended complete; resumed: 2 calls, 96,133 tokens, ended complete.
  - Reviewer: 13 calls, 56,390 tokens, ended complete (FAIL); resumed, ended complete (PASS).
- **Running totals vs budget:** LOC ~1,400 / ~2,000; review rounds 11 / ~20; tripwire not crossed.

### Execute-time amendment A2 — Side navs in §5.1 and `.clusterMenu` in §13 #10 (amends EPIC-DLB-T06) — PASS (attempt 2)

- **Trigger** (2026-12-03): the owner asked whether the projects and admin menus were covered, then corrected the
  Leader ("creo que el de projects sí está actualizado"): the Leader had trusted the stale comment at
  `marlo-redesign.css:1688-1694` ("project … side navs … keep their own look"). Source shows
  `menu-projects.ftl:97` `class="clusterMenu"`, styled at `global.css:9359-9770` (A2-2439; status card A2-2440). The
  owner then asked to cover the superadmin nav explicitly.
- **Owner decision** (2026-12-03): "sí, aplica la enmienda de los menús".
- **Attempt 1** — Implementer `sonnet`, effort `medium`. §5.1 "Module-specific submenus…" line replaced by a side-nav
  paragraph, a table of the four redesigned navs (projects `.clusterMenu`, CRP admin `.adminMenu`, superadmin
  `.adminMenu.superadminMenu` with its own row, groups and rules `:1723,1729`, outcomes `opi-menu`), a palette-contrast
  paragraph and the legacy list; §13 #10 paragraph on the `.clusterMenu` hex literals ("a palette copy outside the
  five namespaces").
  - Evidence re-run (Leader inline): PASS AC-001, 003, 004, 006, 007, 008, 013; AC-005 single T07 BAD → **VERIFIED**.
  - Reviewer (`opus`): **FAIL** — 1. Discovered Issue: "the look is set by the class on the `<nav>`" / Outcomes class
    `opi-menu` is false for outcomes: no `.opi-menu` rule exists; nav rules are scoped by the wrapper
    `.opi-sidebar #secondaryMenu` (`outcomes.css:599-680`, `outcomes.ftl:139`). Non-blocking: range ends at 9770, not
    9767; two dead `#secondaryMenu` templates unmentioned.
- **Attempt 2** — same Implementer resumed, effort `high`. Sentence now names the `.opi-sidebar` wrapper; Outcomes row
  "`opi-menu` (rules scoped by `.opi-sidebar #secondaryMenu`; only the child classes `.opi-menu__*` are styled)",
  `outcomes.css:599-776`; `global.css:9359-9770` in both places; dead templates named (bare basename
  `menu-projects.ftl:29` with its folder in prose, because AC-006 resolves backticked templates by basename).
  - Evidence re-run (Leader inline): same PASS set; `outcomes.ftl:139`, `outcomes.css:599` confirmed → **VERIFIED**.
  - Reviewer (`opus`, resumed): **PASS**. All 12 `<nav id="secondaryMenu">` under WEB-INF accounted for (4 redesigned,
    6 legacy, 2 dead). ADVISORY: `outcomes.css:713-776` is scoped by `.opi-sidebar .projectValidateButton…`, not
    `#secondaryMenu`; still wrapper-scoped, claim holds.
- **Pending item for staging (code, out of scope):** the comment at `marlo-redesign.css:1688-1694` wrongly says the
  project side nav keeps its own look.
- **Final status:** PASS (attempt 2 of 3). FN-008 / AC-006 still PASS.
- **spawns:**
  - Implementer: 13 calls, 101,945 tokens, ended complete; resumed: 3 calls, 108,006 tokens, ended complete.
  - Reviewer: 22 calls, 62,323 tokens, ended complete (FAIL); resumed, ended complete (PASS).
- **Running totals vs budget:** LOC ~1,450 / ~2,000; review rounds 13 / ~20; tripwire not crossed.

### Execute-time amendment A3 — Coverage-audit gaps in §5.1, §7.1, §7.4, §8.5, §8.6, §13 #10 (amends T04, T05, T06) — PASS (attempt 2)

- **Trigger** (2026-12-03): the owner asked whether every section had been analysed or only the ones they named. The
  Leader answered that §4 is exhaustive (AC-008) but the §8.6 / §13 #10 map was not: the T05 stylesheet sweep keyed on
  custom properties and `var(--marlo-*)`, which missed redesigns written inside `global.css` and redesigns with no
  variables. Owner approved a systematic read-only audit ("sí, lanza la auditoría").
- **Audit** — `Explore` agent: every A2 key in CSS comments and in `git log` since 2026-08-01, Figtree declarations,
  post-August `global.css` blocks, popups, Center, summaries. Classified each lead as redesign / fix / not UI.
  Not redesigns: A2-2620, A2-2623 (fixes in `cpi`); A2-2497, 2501, 2505, 2469, 2470, 2609 (fixes in `opi`); A2-2752
  (overflow fix in `.dashboardBrowse`); A2-2595 (floating help, already §5.1/§7.2); A2-2274, A2-2272 (pre-August
  grids); A2-2416 (empty states); A2-2452, 2022, 2631, 2614, 2657, 2484 (no webapp UI); A2-2457, A2-2395. Center and
  summaries carry no redesign namespace; popups use `prq-dialog` (covered).
- **Owner decision** (2026-12-03): apply audit items 1–7 as A3; item 8 (legacy side-nav polish, c2feaacce3) left out
  as polish, not redesign.
- **Attempt 1** — Implementer `sonnet`, effort `high`. +19/−4:
  - §5.1 "Unauthenticated shell": sign-in and 401 render `.login-split` (`login.ftl:10`, `401.ftl:12`), A2-2106.
  - §7.1: `customLogin.css` moved out of "third-party widget skins" (it is the login redesign, `@import`ed at
    `global.css:5`).
  - §7.4: Poppins 400/500/700 (`customLogin.css:2`) recorded as the one exception to Figtree, frozen, with a
    load-cost note.
  - §8.6: login row (`.login-split`, 767); Home row widened to `.homepageBanner`, `.scheduleCard`; home, cycles,
    clusters palette "shared tokens + hex literals (§13 #10)".
  - §8.5: "Radio card" row (`.dlf .dlf-scopeRadios`, A2-2706; `.dlf .inf-radioCards`).
  - §13 #10: hex debt outside the five namespaces (white excluded): `customLogin.css` 40 lines, `projectsList.css`
    16 (incl. `#b03028` `:155,:749`), `crpPhases.css` 4, `dashboard.css` 10; `marlo-redesign.css` outside `:root`
    `:880,:1121,:1157`.
  - Audit claims corrected by the Implementer: login path is `global/views/login/login.ftl`; raw counts 48 / ~20
    included white (40 / 16 non-white); `dashboard.css` has ten non-white lines, not three groups.
  - Falsifier: login breakpoint `1300` → AC-004 FAIL.
  - Evidence re-run (Leader inline): PASS AC-001, 003, 004, 006, 007, 008, 013; AC-005 single T07 BAD;
    `login.ftl:10`, single @media 767 at `customLogin.css:719`, non-white counts 40 / 16, `header.ftl:181` avoidHeader
    → **VERIFIED**.
  - Reviewer (`opus`): **FAIL** — 1. "Three more stylesheets" heads four bullets (FN-004). 2. The new text starts at
    column 0, closing the numbered list, so it renders outside #10 although §8.6 cites "§13 #10". All cites and counts
    spot-checked correct; §7.4 exception does not weaken FN-002 / AC-001 or §7.5; no hex outside §13 (DD-4).
- **Attempt 2** — same Implementer resumed, effort `xhigh`: "Four more"; tail indented under #10.
  - Evidence re-run (Leader inline): same PASS set; no column-0 prose after the numbered items → **VERIFIED**.
  - Reviewer (`opus`, resumed): **PASS**.
- **Pending items for staging (code, out of scope):**
  - Poppins is fetched on every page because `global.css:5` imports `customLogin.css`; only the login uses it.
  - `marlo-redesign.css:1688-1694` stale comment (from A2).
- **Final status:** PASS (attempt 2 of 3). FN-002, FN-004, FN-006, FN-008 and AC-001, 003, 004, 006 still PASS.
- **spawns:**
  - Explore (audit): 40 calls, 99,955 tokens, ended complete.
  - Implementer: 18 calls, 115,229 tokens, ended complete; resumed: 1 call, 118,119 tokens, ended complete.
  - Reviewer: 26 calls, 72,920 tokens, ended complete (FAIL); resumed, ended complete (PASS).
- **Running totals vs budget:** Tasks 6 / 11 plus amendments A1–A3; LOC ~1,520 / ~2,000; review rounds 15 / ~20;
  tripwire not crossed, but the review-round headroom is now 5 for T07–T11.

### EPIC-DLB-T07 — §12 Decisions, waivers, retired IDs; header — PASS (attempt 2)

- **Attempt 1** (2026-12-03) — Implementer `sonnet`, effort `medium`, skill `cognitive-doc-design`. +32/−4.
  - Phase-chip row corrected to `main-menu.ftl:225` → `timeline-phases.ftl` (§5.1); `forms.ftl` row amended to DD-6 in
    §8.4's terms; 14 rows added — nine Jira rows (A2-2398, 2437, 2439, 2440, 2595, 2607, 2613 per P-26, plus A2-2106
    and A2-2706 from amendment A3, added to the brief by the Leader) and five owner-decision rows (§7.5 MUST ×4,
    `forms.ftl` by purpose, phone stance kept, home dashboard as Read per DD-2 rule 4, palette copies frozen); §12.1
    *Design Waivers* (Rule · Scope · Reason · Approver · Date, no rows); §12.2 *Retired clause IDs* (Clause ID ·
    Retired on · Reason, empty); header v1.1, 2026-12-02.
  - Red run (T01): AC-009 FAIL (§12.1 heading not found); AC-005 FAIL on the §12 `forms.ftl` row (known-red since
    T05).
  - Implementer verification: AC-005 and AC-009 PASS; falsifier — a §12.1 data row → "BAD §12.1 has 1 data row(s),
    DD-8 starts it empty".
  - Evidence re-run (Leader inline): PASS AC-001, 003–009, 013; AC-010 only "no clause ID" (T08); header as reported;
    `git log --grep A2-2106` → `feab510fcf`, `fd3ac4022d` → **VERIFIED**.
  - Reviewer (`opus`): **FAIL** — 1. Header lacks "amended by `epic/design-language-baseline`" (spec design.md §5.1
    header row, l.67), so §12's EPIC-DLB / DD-n references have no named owner. 2. The palette row's "Five namespaces
    and four stylesheets" undercounts §13 #10 (innovation items, `.clusterMenu`, `marlo-redesign.css` literals);
    violates FN-004. Conformant: all nine keys true to source; phase-chip row per P-25; `forms.ftl` row adds no
    preference; owner-decision rows faithful, none invented; §12.1 / §12.2 per DD-8 / DD-3.
- **Attempt 2** — same Implementer resumed, effort `high`: header note added; first EPIC-DLB in §12 names the spec;
  palette row now "Every palette copy listed in §13 #10 stays frozen (no new copies, no new variables) until a
  code-bearing spec migrates it to `--marlo-*`."
  - Evidence re-run (Leader inline): same PASS set; old count gone → **VERIFIED**.
  - Reviewer (`opus`, resumed): **PASS**.
- **Final status:** PASS (attempt 2 of 3). Requirements covered: FN-010 (§12 part), FN-013, FN-014 (register);
  AC-009 PASS; AC-005 now PASS (closes the T05 known-red).
- **spawns:**
  - Implementer: 14 calls, 103,823 tokens, ended complete; resumed: 1 call, 106,696 tokens, ended complete.
  - Reviewer: 18 calls, 92,012 tokens, ended complete (FAIL); resumed, ended complete (PASS).
- **Running totals vs budget:** Tasks 7 / 11; LOC ~1,560 / ~2,000; review rounds 17 / ~20 — the cap does not cover
  T08–T11 (4 tasks, ≥4 rounds); owner asked to raise it before T08.
- **Owner decision** (2026-12-03, "sí, haz el commit, sube el tope y sigue con T08"): review-round cap raised from
  ~20 to ~28. Reason: 6 of the 17 rounds went to the owner-requested amendments A1–A3; T08–T11 need about 2 rounds
  each plus margin. LOC cap unchanged (~2,000).
- **Gate:** gated mode — owner approved commit 2026-12-03.

### EPIC-DLB-T08 — Clause-ID backfill — PASS (attempt 1)

- **Attempt 1** (2026-12-03) — Implementer `sonnet`, effort `high`, skill `cognitive-doc-design`.
  - Files: `docs/ux-ui/design.md` only. IDs prefixed in document order; §1 and §10.1 numbered lists → bullets; §7.2
    legacy-rules table gained an `ID` first column. No clause reworded. 38 IDs; twelve borderline items reported
    without IDs.
  - Red run (T01): AC-010 FAIL ("design.md carries no clause ID"; §12.2 register missing — the latter closed by T07).
  - Implementer verification: AC-010 PASS ("38 IDs unique, well formed, prefixed by their section, none retired"); all
    other ACs as before; `^##` and `^###` diffs empty. Falsifiers: duplicate `1-01` → "duplicate ID 1-01 at lines 16
    17"; `8-08` in §7 → "line 484: ID 8-08 sits in section 7".
  - **Owner review** (2026-12-03, "si"): sampled ten IDs (1-02, 1-10, 5-01, 5-04, 7-02, 7-06, 7-10, 8-02, 9-03, 10-02)
    and approved the clause boundaries. Borderline decisions: §8.4 "Components." MUST paragraph → bullet `8-03`; §11
    "Module specs MUST NOT introduce dark-only colors" split out of its paragraph → bullet `11-01` (words unchanged);
    §7 intro MUST paragraph left without ID (repeats 7-07 / 7-10); the other borderline items stay without IDs. Applied
    by the same Implementer, resumed.
  - Evidence re-run (Leader inline): PASS AC-001, 003–010 ("40 IDs unique…"), 013; AC-011/012 later tasks; `^##` diff
    empty; word-level diff shows only removed list numbers, added IDs and bullet markers, the §7.2 `ID` column
    (header + separator) and the §11 split — no clause text changed → **VERIFIED**.
  - Reviewer (`opus`): **PASS**. All 40 IDs on DD-3 clauses; no normative bullet / row without an ID; order and
    prefixes correct; no citation of §1 / §10.1 numbers broken (repo-wide grep); NF-002 holds.
    - ADVISORY: l.437 "Names only … never copy it" is a prose "never" rule without an ID; 5-01 and 7-02 repeat the
      8-01/8-02 rule (three IDs for one rule can drift — point them to 8-0x at the next rule change); the 8-02 hook
      table belongs to the clause only by adjacency.
- **Final status:** PASS (attempt 1 of 3). Requirements covered: FN-014, NF-002; AC-010 PASS; owner sampled the
  clause boundaries.
- **Forward pointers:** T09 — the runbook cites clause IDs as `` `7-05` `` or §7-05 (AC-011): the redesign rules are
  7-07…7-10 (§7.5), 8-01…8-03 (§8.4), 5-01 (§5.2). Advisories above are candidates for a later constitution update,
  not for this epic.
- **spawns:**
  - Implementer: 6 calls, 119,024 tokens, ended complete; resumed: 1 call, 122,602 tokens, ended complete.
  - Reviewer: ended complete (PASS).
- **Running totals vs budget:** Tasks 8 / 11; LOC ~1,650 / ~2,000; review rounds 18 / ~28; tripwire not crossed.
- **Gate:** gated mode — waiting for the owner.

### EPIC-DLB-T09 — Runbook and composition map — PASS (attempt 2)

- **Attempt 1** (2026-12-03) — Implementer `sonnet`, effort `high`, skill `cognitive-doc-design`.
  - Files: new `reports/ai-context/redesign-screen-pattern.md` (205 lines: Scope, Quick path, Step map, steps 1–12 per
    spec §5.2, Checklist, Related documents; 25 distinct clause IDs cited; `marlo-verify` Gate 3 by pointer); edited
    `reports/ai-context/frontend-composition-map.md` (note 1 reworded; new "Redesign Layer" section).
  - Red run (T01): AC-011 FAIL (runbook not found; map does not link it).
  - Implementer verification: AC-011 PASS; falsifiers — `#0277a2` appended → "BAD hex value: runbook line 206";
    link removed → "BAD frontend-composition-map.md does not link redesign-screen-pattern.md".
  - Evidence re-run (Leader inline): PASS AC-001, 003–011, 013; cited IDs all exist; `global.css:30,39,43,683` are the
    bare `table` / `del` / `label` / `button` rules → **VERIFIED**.
  - **Owner review** (2026-12-03, "ok"): the 12 step titles approved.
  - Reviewer (`opus`): **FAIL** — 1. Map note 1 "Reuse a macro before adding raw HTML fields." reintroduces the
    macro-first preference DD-6 removed (FN-017, spec §5.3). 2. Map "it does not edit `global.css` or
    `marlo-redesign.css`" states a rule design.md does not have (FN-016). 3. Runbook step 4 names a spacing token
    category §7.2 does not have. Five advisories (7-07 vs 7-10 cite, `!important` scope, 10-01 wording, step-map row
    9, heading case).
- **Attempt 2** — same Implementer resumed, effort `xhigh`: the three fixes and the five advisories; the Leader also
  had "and never edit global.css" cut from step 3 (same defect class as finding 2).
  - Evidence re-run (Leader inline): same PASS set; no macro-first or edit-prohibition wording left in either file →
    **VERIFIED**.
  - Reviewer (`opus`, resumed): **PASS**. ADVISORY: step 4's colour list omits "today marker"; map cites bare
    "(7-09)" while note 1 uses the `docs/ux-ui/design.md 8-01` form. Both applied by the Leader as one-phrase edits
    (mechanical, no rule change); AC-011 and the full run re-checked: same PASS set.
- **Final status:** PASS (attempt 2 of 3). Requirements covered: FN-016, FN-017; AC-011 PASS (script part); owner
  reviewed the 12 steps.
- **spawns:**
  - Implementer: 8 calls, 123,982 tokens, ended complete; resumed twice: 2 + 2 calls, ended complete.
  - Reviewer: 13 calls, 84,007 tokens, ended complete (FAIL); resumed: 2 calls, 90,264 tokens, ended complete (PASS).
- **Running totals vs budget:** Tasks 9 / 11; LOC ~1,880 / ~2,000; review rounds 20 / ~28; tripwire not crossed —
  LOC headroom ~120 for T10 (pointer sweep, ~15) and T11 (verification, log only).
- **Gate:** gated mode — waiting for the owner.

### EPIC-DLB-T10 — Pointer sweep — PASS (attempt 1)

- **Attempt 1** (2026-12-03) — Implementer `sonnet`, effort `medium`, skill `cognitive-doc-design`. +6/−5 in five files:
  - `docs/prd.md` §9 #8: "See `docs/ux-ui/design.md` §12." → "§13 #3." (Per-program visual identity scope).
  - `docs/trd/trd.md` §6.1: new "Redesign layer" bullet (load order `header.ftl:44,51`; namespace + `--marlo-*`;
    pointers to design.md §7 / §8.6 and the runbook).
  - `docs/trd/trd.md` §6.4 (now `:365`): "extend existing macros before introducing new components" → the rule by
    purpose citing 8-01 / 8-02.
  - `CLAUDE.md:28` UI row: runbook appended (shared file; named by the approved task, so the exemption applies).
  - Spec `design.md` §14 and `requirements.md` AC-012: exclusion written as "the retire-covid19 citers (line 161 and
    §4)".
  - Red run (T01): AC-012 FAIL ("prd.md §9 #8 does not cite design.md §13 #3 (reads: design.md` §12.)").
  - Implementer verification: full run exit 0, every AC PASS; falsifier — prd back to §12 → AC-012 FAIL.
  - Evidence re-run (Leader inline): full run exit 0, PASS AC-001, 003–013 → **VERIFIED**.
  - Reviewer (`opus`): **PASS**. Each edit true to source and to design.md 7-07 / 7-08 / 8-01 / 8-02; every P-11
    citer still holds its claim; CLAUDE.md edit confined to the row; spec edits consistent. The §6.4 summary omits the
    permissive clause but forbids nothing §8.4 allows and points to it. The spec's P-11 row keeps `trd.md:364` /
    `prd.md:259 (§12)` as a frozen evidence snapshot at 572c8578c4 (AC-012 resolves by section) — not edited.
- **Owner review** (2026-12-03, "sí"): each citer confirmed to hold its claim.
- **Pending items for staging** (shared files, not named by this spec's tasks):
  - Align `.agents/implementer.md:62` and `.agents/reviewer.md:111` with DD-6 (rule by purpose) — carried from the
    pre-run decisions.
  - Add `reports/ai-context/redesign-screen-pattern.md` beside the `frontend-composition-map.md` bullet at
    `AGENTS.md:218` (AGENTS.md has no "When to consult" table).
- **Final status:** PASS (attempt 1 of 3). Requirements covered: FN-018, NF-002; AC-012 PASS; owner review done.
- **spawns:**
  - Implementer: 6 calls, 87,069 tokens, ended complete.
  - Reviewer: 17 calls, 56,671 tokens, ended complete (PASS).
- **Running totals vs budget:** Tasks 10 / 11; LOC ~1,940 / ~2,000; review rounds 21 / ~28; tripwire not crossed.
- **Gate:** gated mode — owner approved commit 2026-12-03.

### EPIC-DLB-T11 — Final verification — PASS (Leader checklist)

- **Run** (2026-12-03, Leader inline; `Review: checklist`, no spawn).
  - **Staging freshness:** `git fetch origin staging` → `origin/staging` = merge-base = `f5cbb901e6`; 0 commits ahead
    of the branch. The script ran on the current view; no merged-view re-run needed (disqualifier not triggered).
  - **Full script** (`check-baseline.sh`, exit 0): PASS AC-001, 003, 004, 005, 006, 007, 008, 009, 010 ("40 IDs
    unique…"), 011, 012, 013 ("15 epic commits touch only docs/, reports/ and CLAUDE.md").
  - **AC-013 falsifier:** throwaway detached worktree, one line appended to `global/js/autoSave.js`, committed with the
    epic prefix → "FAIL AC-013 … BAD commit 9f19c76f76 touches marlo-web/src/main/webapp/global/js/autoSave.js";
    worktree removed, no branch left, live tree untouched.
  - **Red run (T01):** AC-013 PASS at T01 on the epic commits then present; every other AC was red at T01 and is
    green now.
  - **NF checks:** NF-001 every claim cites the code (reviewed per task, AC-001/003/004/006/007/011 resolve cites);
    NF-002 `^## ` headings unchanged (AC-012 sub-check); NF-003 documentation only (AC-013); NF-004 English,
    tables over prose (per-task reviews); NF-005 no root `DESIGN.md` / `PRODUCT.md` in the epic's diff.
  - **Size:** epic deliverables outside the spec folder — 6 files, +637/−170 (`design.md`, runbook, composition map,
    `prd.md`, `trd.md`, `CLAUDE.md`; `AGENTS.md` untouched); spec folder (proposal, requirements, design,
    tasks, execution log, script, inventory) separately.
- **Owner-review ACs** (collected at the T11 HITL pause; each already decided at its task's gate):
  - AC-002 §7.5 clause text — approved 2026-12-03 (T04, MUST on all four).
  - AC-003 `cpi` entry wording — approved 2026-12-03 (T04).
  - AC-005 `forms.ftl` rule text — approved 2026-12-03 (T05).
  - AC-007 phone-stance sentence — confirmed 2026-12-03 (T06).
  - AC-008 per-row CTA decisions — decided 2026-12-02 (T02 pause).
  - AC-011 runbook steps 1–12 — approved 2026-12-03 (T09).
  - AC-012 each citer holds its claim — confirmed 2026-12-03 (T10).
- **Final status:** PASS. All ACs PASS (script) or owner-accepted.
- **Running totals:** Tasks 11 / 11 plus amendments A1–A3; review rounds 21 / ~28; tripwire never crossed.
- **Pending items for staging (consolidated):**
  - `akili doctor --agents --fix` persona upgrade; the nestjs-expert notices; kaizen P7 marked applied (pre-run).
  - `.agents/implementer.md:62`, `.agents/reviewer.md:111` aligned with DD-6 (T10).
  - Runbook pointer beside `frontend-composition-map.md` at `AGENTS.md:218` (T10).
  - Code (out of this epic): stale comment `marlo-redesign.css:1688-1694` (A2); Poppins fetched on every page via
    `global.css:5` → `customLogin.css` (A3).
- **Next:** `/akili-validate epic/design-language-baseline`, then `/akili-archive`; the branch merges to `staging`
  only after the epic is archived (owner rule); no push without asking.
