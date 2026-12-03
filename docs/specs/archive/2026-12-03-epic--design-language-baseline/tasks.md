# Design Language Baseline — Tasks

**Spec ID:** EPIC-DESIGN-LANGUAGE-BASELINE
**Status:** Done — T01 … T11 `[x]`, executed 2026-12-02 … 2026-12-03; validated PASS WITH WARNINGS 2026-12-03 (`validation-report.md`)
**Owner:** Kenji Tanaka (IBD)
**Last Updated:** 2026-12-02
**Implements design:** docs/specs/epic/design-language-baseline/design.md (Judgment Day `APPROVED`, `judgment.md`)
**Branching:** `docs/design-language-baseline` (renamed from `docs/akili-spec-hygiene` on 2026-12-03; from `staging`, `--no-track`), shared with the AKILI documentation clean-up by owner decision.
**Target merge:** staging, once the epic is archived (owner decision 2026-12-02: one merge at the end).

## 1. Execution Context

- Documentation only. Worktree `/Users/ktanaka/Documents/MARLO-PROJECT/GitHub/MARLO-akili-docs`. No Maven build, no
  run script, no app start: another session holds the main checkout and a `cargo:run` (`CLAUDE.md` *Concurrency*).
- Gate: `docs/specs/epic/design-language-baseline/tools/check-baseline.sh` (T01). It reads the repository at the
  worktree's HEAD; T11 re-runs it after rebasing onto the latest `origin/staging`.
- Commits: one per task, subject `[SPEC:epic/design-language-baseline] 📝 docs(design): …`, no AI trailer
  (`marlo-commit`). The owner approves each commit message.
- Skills for every task: `cognitive-doc-design` (documents); `marlo-commit` (commit step). The Skill Map has no
  frontend stack skill for MARLO; no task builds UI, so no `Design route:` line applies.
- Carried info from `judgment.md` (round 2): the bridge *Verify* hash pass (T02), the ~26-row owner list (T02), the
  AC-007 subsections (T06), the retire-covid19 citer wording (T10), the split `fieldsValidation.js` citations (T05).

## 2. Pre-flight Checklist

- [x] `requirements.md` approved by the owner (2026-12-02, Phase 1 gate).
- [x] `design.md` approved: Judgment Day `APPROVED` after two rounds (`judgment.md`).
- [x] `tasks.md` approved (owner, 2026-12-02).
- [x] Branch from `staging`; no other AKILI session in this worktree.

## 3. Task List

Field notes, applying to every task: **Red run** for script checks is observed by T01 against today's
`docs/ux-ui/design.md` (the baseline fails every new-structure check) and quoted in T01's `execution.md` entry;
later tasks cite it. **Consumers** lists documents outside the spec that read the edited text.

### EPIC-DLB-T01 — Verification script

- **Status:** `[x]` · **Size:** M · **Depends on:** — · **Review:** `full` — every later task's evidence runs through it
- **Requirements:** NF-001; the script half of AC-001 … AC-013 · **Design:** DD-9 (AC → check table), P-1, P-19
- **Scope:** create `docs/specs/epic/design-language-baseline/tools/check-baseline.sh` (POSIX shell + `grep`/`awk`;
  no network). One function per AC row of DD-9 that has a script part; each prints `PASS|FAIL <AC> <detail>`; exit
  non-zero on any FAIL. AC-011 also checks that every clause ID the runbook cites exists in `design.md`. AC-013
  takes the commit list from `git log --format=%H --grep '^\[SPEC:epic/design-language-baseline\]'`.
- **Tests:** run on today's `docs/ux-ui/design.md`; every structural check must FAIL (no §4 tables, no §12.1, no IDs,
  no §9.4), and the path/selector checks on unchanged content must PASS.
- **Falsifier:** a check that passes on today's document for a property it lacks (e.g. AC-009 PASS with no §12.1)
  is broken. Mutation: delete the `--marlo-brand` line from a scratch copy of `marlo-redesign.css` passed by
  argument → AC-001 must FAIL.
- **Red run:** `predicted — greenfield artifact (observed in T01)`; T01 quotes each FAIL line verbatim.
- **Disqualifier:** any check that cannot fail (no input makes it print FAIL) is not evidence; report it as a gap.
- **Consumers:** none.
- **Done when:** baseline run quoted in `execution.md` with one FAIL per structural AC and PASS on the rest; the
  mutation run quoted; script committed.

### EPIC-DLB-T02 — Derive the §4 universe and settle CTAs with the owner

- **Status:** `[x]` · **Size:** M · **Depends on:** T01 · **Review:** `full`
- **Requirements:** FN-011, FN-012; AC-008 · **Design:** DD-2 (universe, mode rule, CTA rule, owner check), P-17 …
  P-19, P-21; judgment info rows 1–2
- **Scope:** first step — record the bridge Step 0 as `vendored (4.11.0, verified | modified: <n> files: …)` after
  hashing every file `UPSTREAM.md` lists, plus the engine probe, in `execution.md`. Then write the worksheet
  `docs/specs/epic/design-language-baseline/tools/inventory.tsv` (path · area · mode · CTA selector · evidence
  `file:line` · note) for the 136 screens; apply CTA rules 1–4; list every screen with no save control (P-18's nine
  plus the lists, dashboards, glossary, legal, login — about 26) and **stop at the HITL pause** for the owner to
  confirm Operate-with-CTA or Read per row.
- **Tests:** `wc -l` of the worksheet = 136 data rows; the script's AC-008 universe check against the worksheet.
- **Falsifier:** drop one routed view (e.g. `projects/deliverableList.ftl`) from the worksheet → the universe check
  FAILs with that path; a CTA not present in the FTL or its includes → FAIL with the path.
- **Red run:** `predicted — greenfield artifact (observed in T01)` (AC-008 FAILs on today's document).
- **Disqualifier:** a count that matches 136 while the path set differs from P-19's derivation is not evidence —
  compare sets, not counts.
- **Consumers:** none (worksheet is spec-local).
- **Done when:** worksheet complete; owner's per-row decisions recorded in `execution.md`; bridge record written.

### EPIC-DLB-T03 — Write §4 Screen Inventory

- **Status:** `[x]` · **Size:** M · **Depends on:** T02 · **Review:** `full`
- **Requirements:** FN-011, FN-012; AC-008 · **Design:** §5.1 §4 row, DD-2 placement, P-20
- **Scope:** rewrite `docs/ux-ui/design.md` §4.1–§4.13 as tables (Screen · Page mode · Primary CTA · Notes) from the
  approved worksheet; add §4.14 *Shared pages*; remove the ghost `superadmin/marloInstitutions.ftl` row; carry
  kaizen P7's note onto `admin/marloInstitutions.ftl`; keep the §4 intro, updated to the derivation rule.
- **Tests:** `check-baseline.sh` AC-008 PASS.
- **Falsifier:** set one Operate row's CTA to `—` → AC-008 FAIL; restore.
- **Red run:** cite T01's AC-008 FAIL.
- **Disqualifier:** AC-008 PASS while the table and the worksheet differ in any row → re-derive.
- **Consumers:** `domain/projects/requirements.md:9` (§4.4), `domain/ai-services/requirements.md:10` (§4) — section
  numbers unchanged.
- **Done when:** AC-008 PASS; `execution.md` records that kaizen P7 (`changes--partner-request-approval-per-unit`)
  is satisfied by this spec, so the apply pass on `staging` can mark it applied (its entry file is not edited here).

### EPIC-DLB-T04 — §7 Design Tokens and §13 gaps

- **Status:** `[x]` · **Size:** M · **Depends on:** T01 · **Review:** `full`
- **Requirements:** FN-001 … FN-004, FN-010 (§13 part); AC-001 … AC-003 · **Design:** §5.1 §7 and §13 rows, DD-4,
  DD-10, P-1, P-2, P-6, P-22
- **Scope:** §7.1 add `marlo-redesign.css`; §7.2 redesign tokens (15 categories, names, `:root` 13–112) plus legacy
  rows (Spacing, Tables, Iconography kept; Form controls amended to DD-6; Status colors amended); §7.3 retitled;
  new §7.4 *Typography*, §7.5 *Rule for new screens*; `--marlo-guide-lift` noted as a layout variable. §13: close
  #1, reword #5, add the palette-copy gap (four divergences quoted, `cpi` per DD-10).
- **Tests:** AC-001, AC-002 (owner review), AC-003 PASS; AC-005 legacy-table sweep PASS.
- **Falsifier:** rename a listed token to `--marlo-nonexistent` → AC-001 FAIL; change a quoted divergence value →
  AC-003 FAIL.
- **Red run:** cite T01's AC-001 and AC-003 FAILs.
- **Disqualifier:** AC-001 PASS while the category count is not exactly the 15 lines of P-1 → the check is wrong.
- **Consumers:** `changes/center-email-otp-login` (archived, cites §7) — read-only history.
- **Done when:** checks PASS; owner reviewed the §7.5 clause.

### EPIC-DLB-T05 — §8 Components and §5.2 macro rule

- **Status:** `[x]` · **Size:** M · **Depends on:** T01 · **Review:** `full`
- **Requirements:** FN-005 … FN-007; AC-004, AC-005 · **Design:** §5.1 §5.2 and §8 rows, DD-5, DD-6, P-3 … P-5,
  P-7, P-13, P-16, P-23
- **Scope:** §5.2 macro rule by purpose; §8 intro; §8.4 aligned; new §8.5 *Redesign components* (button variants,
  field, chip, tag, note, card, save bar, toast, dialog — reference selector each, `prq` first, `ptn` for save bar /
  toast / tag, `dlf` for `customForm` fields); new §8.6 *Screen namespaces* (namespace, screen, stylesheet, tokens
  or local copy, own breakpoints). Cite `fieldsValidation.js:42` for `div[listname]` and `:158,213,215` for
  `label[for]`.
- **Tests:** AC-004, AC-005 PASS.
- **Falsifier:** reintroduce "All inputs MUST go through the `forms.ftl` macros" anywhere → AC-005 FAIL; cite a
  selector absent from its stylesheet → AC-004 FAIL.
- **Red run:** cite T01's AC-004 / AC-005 FAILs.
- **Disqualifier:** AC-005 PASS with `autoSave.js` described as a macro reader → the check is wrong.
- **Consumers:** `trd.md:364` (§8, updated in T10); `.agents/implementer.md:62`, `.agents/reviewer.md:111` (pending
  items, §14).
- **Done when:** checks PASS; owner reviewed the rule text.

### EPIC-DLB-T06 — §5.1 Shell and §9 Responsive

- **Status:** `[x]` · **Size:** S · **Depends on:** T01 · **Review:** `full`
- **Requirements:** FN-008, FN-009, FN-015; AC-006, AC-007 · **Design:** §5.1 §5.1 and §9 rows, DD-7, P-8, P-16,
  P-25
- **Scope:** §5.1 shell list from the P-25 template set (Global Unit switcher, phase selector, breadcrumb, messages,
  footer, help; no language selector); §9.1 amended (Bootstrap for legacy screens; phone stance kept); new §9.3
  shared-layer breakpoints; new §9.4 viewports `1280x800`, `390x844`, `1366x768`, `375x667` with the 500 ms
  capture note.
- **Tests:** AC-006, AC-007 PASS — AC-007's verification reads §9.3 (breakpoints), §9.1 (phone stance) and §9.4
  (viewports).
- **Falsifier:** add "language selector" to §5.1 → AC-006 FAIL; list `1300` in §9.3 → AC-007 FAIL.
- **Red run:** cite T01's AC-006 / AC-007 FAILs.
- **Disqualifier:** a viewport without a height (`1280`) counts as malformed, never as declared.
- **Consumers:** none outside the spec.
- **Done when:** checks PASS; owner confirmed the phone-stance sentence.

### EPIC-DLB-T07 — §12 Decisions, waivers, retired IDs; header

- **Status:** `[x]` · **Size:** S · **Depends on:** T01 · **Review:** `full`
- **Requirements:** FN-010 (§12 part), FN-013, FN-014 (register); AC-009 · **Design:** §5.1 §12 and header rows,
  DD-3 retirement, DD-8, P-15, P-26
- **Scope:** correct the phase-chip row; amend the `forms.ftl` row to DD-6; add redesign rows with Jira keys
  (A2-2398, A2-2437, A2-2439, A2-2440, A2-2595, A2-2607, A2-2613) and this spec's owner decisions; add §12.1
  *Design Waivers* (Rule · Scope · Reason · Approver · Date, no rows) and §12.2 *Retired clause IDs* (empty); header
  v1.1, 2026-12-02.
- **Tests:** AC-009 PASS.
- **Falsifier:** add a data row to §12.1 → AC-009 FAIL.
- **Red run:** cite T01's AC-009 FAIL.
- **Disqualifier:** none beyond the script.
- **Consumers:** `prd.md:259` (cites §12; repointed in T10).
- **Done when:** AC-009 PASS.

### EPIC-DLB-T08 — Clause-ID backfill

- **Status:** `[x]` · **Size:** M · **Depends on:** T03 … T07 · **Review:** `full`
- **Requirements:** FN-014, NF-002; AC-010 · **Design:** DD-3
- **Scope:** give every clause of `docs/ux-ui/design.md` its `<section>-<nn>` ID in document order, plain text, first
  token after the list marker or in a first table column; convert §1 and §10.1 numbered lists to bullets; leave
  §13 `#n` numbers, decision records and inventory rows without IDs.
- **Tests:** AC-010 PASS; section titles unchanged (diff of `^## ` lines empty).
- **Falsifier:** duplicate one ID → AC-010 FAIL; give a §7 clause a `8-` prefix → FAIL.
- **Red run:** cite T01's AC-010 FAIL.
- **Disqualifier:** an ID on prose that states no rule is a defect even when AC-010 passes — owner review samples
  ten IDs.
- **Consumers:** every P-11 citer (section numbers unchanged).
- **Done when:** AC-010 PASS; owner sampled the clause boundaries.

### EPIC-DLB-T09 — Runbook and composition map

- **Status:** `[x]` · **Size:** M · **Depends on:** T08 · **Review:** `full`
- **Requirements:** FN-016, FN-017; AC-011 · **Design:** §5.2 runbook outline (12 steps), §5.3, P-4, P-14
- **Scope:** create `reports/ai-context/redesign-screen-pattern.md` (steps 1–12, clause IDs instead of values,
  `marlo-verify` Gate 3 for cache-busting); add the "Redesign layer" section to
  `reports/ai-context/frontend-composition-map.md` and reword its note 1.
- **Tests:** AC-011 script part PASS (no hex in the runbook; map links it); owner review of the 12 steps.
- **Falsifier:** paste `#0277a2` into the runbook → AC-011 FAIL; remove the map link → FAIL.
- **Red run:** cite T01's AC-011 FAIL.
- **Disqualifier:** a step that cites a clause ID that does not exist → defect even if AC-011 passes (script also
  checks referenced IDs exist).
- **Consumers:** `CLAUDE.md` UI row (T10).
- **Done when:** checks PASS; owner reviewed.

### EPIC-DLB-T10 — Pointer sweep

- **Status:** `[x]` · **Size:** S · **Depends on:** T07, T09 · **Review:** `full`
- **Requirements:** FN-018, NF-002; AC-012 · **Design:** §2, §14, P-11, P-24
- **Scope:** `prd.md` §9 #8 → `design.md` §13 #3; `trd.md` §6.1 names the redesign layer; `trd.md` §6.4 (`:364`)
  states the DD-6 rule; `CLAUDE.md` *When to consult* UI row names the runbook. Write the §14 / AC-012 exclusion as
  "the retire-covid19 citers (line 161 and §4)". Record the persona alignment (`implementer.md:62`,
  `reviewer.md:111`) as a pending item for `staging` in `execution.md`.
- **Tests:** AC-012 PASS (each P-11 citer names an existing section); owner review that each still holds its claim.
- **Falsifier:** point `prd.md` at `§12` again → AC-012 FAIL on the §13 #3 check.
- **Red run:** cite T01's AC-012 result on today's `prd.md` (points at §12).
- **Disqualifier:** none beyond the script and the owner review.
- **Consumers:** the four edited files are themselves the consumers.
- **Done when:** AC-012 PASS; pending item recorded.

### EPIC-DLB-T11 — Final verification

- **Status:** `[x]` · **Size:** S · **Depends on:** T10 · **Review:** `checklist`
- **Requirements:** NF-001 … NF-005; AC-013; all ACs · **Design:** DD-9, §14
- **Scope:** rebase-check against the latest `origin/staging` (fetch; if it moved, re-run the script on the merged
  view); run `check-baseline.sh` in full; run AC-013 over the epic's commits; collect the owner-review ACs
  (AC-002, AC-005, AC-007, AC-011, AC-012) in one HITL pause.
- **Tests:** full script PASS; AC-013 PASS.
- **Falsifier:** touch a file under `marlo-web/` in a scratch commit with the epic prefix → AC-013 FAIL; drop it.
- **Red run:** cite T01's AC-013 run.
- **Disqualifier:** a PASS on a stale `origin/staging` is not evidence if staging moved and the script was not
  re-run.
- **Consumers:** none.
- **Done when:** all ACs PASS or owner-accepted; evidence in `execution.md`.

## 4. Dependency Graph

```
T01 ──┬── T02 ── T03 ──┐
      ├── T04 ─────────┤
      ├── T05 ─────────┼── T08 ── T09 ──┐
      ├── T06 ─────────┤                ├── T10 ── T11
      └── T07 ─────────┘────────────────┘
```

T04 … T07 are independent after T01; they edit different sections of one file, so they run one after another (one
writer per file).

## 5. Testing Plan

- **Script:** `tools/check-baseline.sh` — one check per DD-9 row with a script part; baseline red in T01.
- **Owner review (HITL):** T02 per-row CTA decisions; AC-002, AC-005, AC-007, AC-011, AC-012 and a ten-ID sample
  (T08).
- **Accepted gap:** whether each CTA is what the user sees first needs a live first-visit pass — not run
  (requirements *Defect classes*).
- **No build or unit tests:** no code changes.

## 6. Operational Steps

Not applicable — no deploy step. Pending items for `staging` (persona alignment; kaizen P7 status) are applied by
the kaizen apply pass after the merge.

## 7. Rollback Plan

Revert the epic's commits on the branch (or on `staging` after the merge). No data, no runtime.

## 8. Definition of Done

- [x] T01 … T11 done with evidence in `execution.md` (plus execute-time amendments A1 … A3).
- [x] `check-baseline.sh` PASS on the latest `origin/staging` view (T11, exit 0).
- [x] Owner-review ACs accepted (T11 HITL pause, `execution.md` T11 entry).
- [ ] `/akili-validate` and `/akili-archive` run; the branch merged into `staging`. (`/akili-validate` done 2026-12-03; archive and merge pending.)

## 9. Traceability (clause level)

| Requirement / AC clause | Task |
|---|---|
| FN-001, FN-002, FN-003, FN-004; AC-001, AC-002, AC-003 (incl. "BUT must NOT permit a screen-local palette", `cpi` wording) | T04 |
| FN-005, FN-006, FN-007; AC-004; AC-005 (incl. "must NOT keep the all-inputs wording", "MUST NOT present autoSave as a macro reader") | T05 (T04 for the §7.2 legacy row) |
| FN-008; AC-006 (incl. "must NOT name a language selector") | T06 |
| FN-009, FN-015; AC-007 | T06 |
| FN-010 | T04 (§13), T07 (§12) |
| FN-011, FN-012; AC-008 (incl. "no Operate row with —") | T02, T03 |
| FN-013; AC-009 | T07 |
| FN-014; AC-010 (incl. retired-ID register) | T07 (register), T08 (backfill) |
| FN-016, FN-017; AC-011 | T09 |
| FN-018; AC-012 (incl. retire-covid19 exclusion) | T10 |
| NF-001 | every task (citations) + T11 |
| NF-002 | T08, T10, T11 |
| NF-003, NF-005; AC-013 | T11 |
| NF-004 | every task |
| FN-006, FN-010 — Innovations namespaces (`inf`, `inv`) in §8.6, §13 #10 | A1 (amends T05; `execution.md` A1 entry) |
| FN-008, FN-010 — side navs (`.clusterMenu`, `.adminMenu`, superadmin, `.opi-sidebar`) in §5.1, §13 #10 | A2 (amends T06; `execution.md` A2 entry) |
| FN-001, FN-005, FN-006, FN-008, FN-010 — coverage-audit gaps (login and Poppins, home blocks, hex debt, radio card) in §5.1, §7.1, §7.4, §8.5, §8.6, §13 #10 | A3 (amends T04, T05, T06; `execution.md` A3 entry) |
