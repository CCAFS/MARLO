# Design Language Baseline — Execution Log

## Document Control

| Field | Value |
|---|---|
| Spec | `epic/design-language-baseline` |
| Approval Mode | gated (from `requirements.md`) |
| Branch | `docs/akili-spec-hygiene` (worktree `MARLO-akili-docs`) |
| Execution start | 2026-12-02, HEAD `fcf7cbb28d` |
| Leader | Claude Code, `opus` (T1) |
| Implementer / Reviewer | `.claude/agents/akili-implementer.md` (`sonnet`) / `.claude/agents/akili-reviewer.md` (`opus`) |
| Budget (design.md §18) | 11 tasks · ~1,030 LOC · ~20 review rounds |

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
