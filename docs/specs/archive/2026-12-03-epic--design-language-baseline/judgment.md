# Design Language Baseline — Judgment Day Ledger

| Field | Value |
|---|---|
| Target | `design.md` (draft 2026-12-02) against `requirements.md` and `proposal.md` |
| Mode | Judgment Day, blind dual review, `/akili-specify` Step 2.5 *Review Design* |
| Judges | A and B: `akili-reviewer` (read-only: Read, Grep, Glob), same model family as the author — independence from fresh context and no write tools |
| Round | 1 (frozen) |
| Judge totals | A: 12 severe, 12 warning, 3 suggestion · B: 12 severe, 10 warning, 3 suggestion |

## Frozen findings — round 1

### Confirmed (both judges, severe)

| ID | Judge A | Judge B | Finding |
|---|---|---|---|
| JD-1 | F4 | F-01 | §4 omits navigable screens that include `header.ftl` — among them `projects/deliverableList.ftl` (the `dlv` screen), `global/pages/partnersSave.ftl` (the `prq` reference screen), `projects/feedbackStatus.ftl`, `admin/homepageBannerManagement.ftl` — so FN-011 "one row per screen" fails; DD-2 has no completeness rule or premise row |
| JD-2 | F4 | F-02 | §4.13 keeps `superadmin/marloInstitutions.ftl`, which does not exist (it is `crp/views/admin/marloInstitutions.ftl`); AC-008 fails on it; pending kaizen item P7 (`changes--partner-request-approval-per-unit`) targets the same line |
| JD-3 | F5 | F-03 | DD-2's "19 files" counts 8 `buttons-*` / `messages-*` partials that §4 excludes; the screens are 11 (studies 2, publications 2, synthesis 5, summaries 1, tip 1) |
| JD-4 | F2 | F-06 | P-17 points to controls hidden on first view; the login CTA is `[name="next"]` (`loginForm.ftl:275`); `.login-form-button` matches six elements |
| JD-5 | F3 | F-07, F-08 | P-11's command does not reproduce its list (backtick before `§` in `prd.md:259`, `trd.md:603`), includes a false positive (`ai-services/tasks.md:312` cites its own design), and misses `trd.md:364`, which restates the macro rule DD-6 changes — FN-018 must sweep it |
| JD-6 | F11 | F-09 | §9.3's breakpoint list omits ones redesigned stylesheets use (`outcomes.css` 1199/575/480, `dashboard.css` 1100/860/900/768/440, `projectsList.css` 1100/600, form sheets 600, `partnersSave.css` 520); no scope rule |
| JD-7 | F6 | F-10 | DD-7's "1300px container switch / 95% band below 1300px" is false: `global.css:79-82` sets 95% unconditionally and `marlo-redesign.css:122-124` overrides it; no 1300px rule exists |
| JD-8 | F7, F8 | F-11 | AC-003 needs one divergence per namespace; only `ptn`/`dlf` are evidenced; the `opi` citation covers 3 of 33 lines (`outcomes.css:380-416`, `:1425`); `cpi` (7 vars) may have **no** divergence (only `--cpi-soft #F7F9FB` lacks a counterpart) |
| JD-9 | F12 | F-12 | FN-014 "never reused once retired" has no design element (no retired-ID register); AC-010's in-section ordering would reject later inserts |

### Confirmed, severity split

| ID | Severe in | Warning in | Finding |
|---|---|---|---|
| JS-10 | B F-04 | A F14 | P-18 refuted: forms with no save control — `synthesis/coasSynthesis.ftl:66`, `synthesis/outcomeSynthesis.ftl:25`, `projects/feedbackStatus.ftl:44` (A, B); B adds `qualityAssessment.ftl`, `admin/marloUsers.ftl`, `admin/marloInstitutions.ftl`, `summaries/boardSummaries.ftl`, `tip/tipEmbedded.ftl`, `superadmin/marloEmails.ftl`, `marloNotifications.ftl`. DD-2 would flip them to Read against FN-011 / Q-7 without owner sign-off |
| JS-11 | B F-13 | A F23 | DD-9 has no AC → check mapping; AC-002, AC-005, AC-006, AC-007, AC-009, AC-011, AC-012 have neither a script check nor a named human check |
| JS-12 | A F10 | B F-15 | `:root` has 15 category headings, not 16 (line 91 is a per-token note); AC-001 needs a definition of "category" |

### Settled contradiction

| ID | Judges | Settlement (architect re-run) |
|---|---|---|
| JC-1 | A F1 (severe: skill source is `vendored`) vs B P-12 (confirmed `user-installed`) | `ls ~/.claude/skills/impeccable/` → `UPSTREAM.md` present; `UPSTREAM.md`: skill 4.11.0, engine 0.1.30, vendored 2026-11-24; bridge Step 0 table: `UPSTREAM.md` beside `SKILL.md` ⇒ `vendored (<version>)`. **A is right.** Engine state must be recorded as a real state, not "not probed" |

### Suspect (single judge, severe)

| ID | Judge | Finding |
|---|---|---|
| SS-1 | A F9 | DD-6 understates what `fieldsValidation.js` reads: also `div[listname]` and `label[for=<name>]` (`fieldsValidation.js:158,213`); and DD-6 narrows fieldsValidation as well as autoSave — the owner must confirm both |
| SS-2 | B F-07 (part) | `.agents/implementer.md:62-63` and `.agents/reviewer.md:110-111` restate the macro-first rule; shared files, so pending staging items, not edits |

### Info (warnings and suggestions)

| Topic | Judges |
|---|---|
| Bold clause ID (`**7-05**`) not justified against "first token of its line" | A F13, B F-14 |
| `prq` has no tag; DD-5 leaves `tag` without a reference (`.ptn-tag`) | A F15, B F-18 |
| Q-7's 500 ms capture note not carried into the design | A F21, B F-19 |
| §5.1 shell list drops the Global Unit switcher (Principle 5), breadcrumb, messages; shell template set undefined | A F24, B F-17 |
| Fate of legacy §7.2 rows (Spacing, Tables, Iconography, Status colors) unstated | A F19, B F-16 |
| Runbook cites private `memory/` | A F25, B F-24 |
| P-14 citation range misses `setFixedElement` (`global.js:198-204`) | A F26, B F-25 |
| Home and AI dashboards have no CTA rule | B F-05 |
| `retire-covid19` citer: AC-012 outcome undefined | B F-20 |
| AC-013 diff gate on a branch shared with the clean-up | B F-21 |
| §9.1 and §7.3 title handling vs NF-002 | B F-22 |
| `autoSave.js` also needs `.draft` inside `[name="save"]`, `#lastUpdateMessage`, `form:first` | B F-23 |
| A2-2398 has no source in code | A F16 |
| §12 "phase chip in header.ftl" and §8 intro would stay false | A F17 |
| Where login/glossary/legal go; legacy globs `powb2019/*`, `annualReport2018/*` | A F18 |
| §13 #5 depends on #1, which closes | A F20 |
| FN-007 edited before the owner confirmed DD-6 | A F22 |
| `--marlo-guide-lift` declared outside `:root` | A F27 |

## Round 1 correction (2026-12-02)

Approved by the owner ("si") with four decisions: `cpi` recorded as a copy with no divergence; forms without a save
control resolved per row at the inventory task's pause; the DD-6 rule confirmed with `div[listname]` and
`label[for]`; split-severity findings fixed in the same round. Applied by the architect (no separate fix actor:
documentation edits to the spec's own files).

| Finding | Fix (location) |
|---|---|
| JD-1 | DD-2 *Universe*: derivation rule (header-including + routed, partials excluded, `center/views` excluded); P-19 (141) |
| JD-2 | §5.1 §4 row; P-20; kaizen P7 absorbed |
| JD-3 | DD-2: 11 screens from the five globs; P-21 |
| JD-4 | DD-2 CTA rule (3) `[name="next"]`; P-17 verified at `loginForm.ftl:275` |
| JD-5 | P-11 re-derived with a backtick-tolerant pattern; `ai-services/tasks.md:312` dropped; `trd.md:364` added (P-24); FN-018 and §2 sweep trd §6.4 |
| JD-6 | §9.3 scoped to the shared layer; per-screen breakpoints in §8.6 (FN-006, FN-009, AC-007); P-16 |
| JD-7 | DD-7 rationale rewritten on 992 / 1335 / 1500; P-22 |
| JD-8 | P-6: one divergence for `ptn`, `dlf`, `dlv`, `opi`; `opi` range `outcomes.css:380-416`; DD-10 for `cpi`; FN-004, AC-003 |
| JD-9 | DD-3 *Retirement* (§12.2 register) and *Ordering*; FN-014, AC-010 |
| JS-10 | DD-2 *Owner check*; P-18 lists the known forms |
| JS-11 | DD-9 AC → check table (script or named owner review per AC) |
| JS-12 | P-1: 15 categories with the heading lines; "category" defined in DD-9 (AC-001) |
| JC-1 | Header: `vendored (4.11.0)`, engine `consent needed`; P-12 |
| SS-1 | DD-6 and FN-007 / AC-005: `div[listname]`, `label[for]`; P-23 |
| SS-2 | §2, §14: persona alignment recorded as a pending item for `staging` |
| Shared warnings | DD-3 no bold; DD-5 `.ptn-tag`; DD-7 500 ms capture note; §5.1 shell with Global Unit switcher, breadcrumb, messages and the template set (P-25); §7.2 legacy rows kept; runbook cites `marlo-verify`, not `memory/`; P-14 range |
| Single warnings also applied | B F-05 dashboards CTA rule; B F-20 AC-012 exclusion; B F-21 AC-013 scope; B F-22 §9.1 and title rule; B F-23 autosave hooks; A F16 P-26; A F17 §12 phase chip, §8 intro; A F18 §4.14, legacy globs; A F20 §13 #5; A F22 Decision Log entry; A F27 `--marlo-guide-lift` |

Forward sweep over the spec folder for the superseded values (`16 categories`, `19 files`, `user-installed`,
`1300px`, `not probed`, `login-form-button`, bold IDs, `counters increase`): one hit left, P-22, which states the
1300px rule's absence. Backward: `proposal.md` keeps its approved Q-3 / Q-7 wording as historical intent.

## Scoped re-judgment — round 1

| Judge | RESOLVED | PARTIAL | NOT RESOLVED | New severe | New warning | New suggestion |
|---|---|---|---|---|---|---|
| A | 12 | 5 | 0 | 4 | 9 | 2 |
| B | 12 (+2 groups) | 3 | 0 | 2 | 7 | 1 |

Every round-1 finding is resolved or partially resolved; the partials trace to the new findings below.

### Confirmed (both judges, severe)

| ID | Judge A | Judge B | Finding |
|---|---|---|---|
| R1-1 | N-3 | N-1 | FN-012 and AC-008 still require `button[name="save"]` on every form, contradicting owner decision (2) and DD-2 *Owner check* |
| R1-2 | N-2 | N-7 | Engine state `consent needed` contradicts the bridge: the binary at probe location 2 answers. Architect re-run: `scripts/bin/darwin-arm64/impeccable engine-probe` → `impeccable-engine 0.1.18`, exit 0 ⇒ `ready (location 2, engine 0.1.18)`. Note: `scripts/VERSION` says 0.1.30 and `UPSTREAM.md` does not list the binary (copy reads `modified`); another copy exists at `~/.agents/skills/impeccable` (no `UPSTREAM.md`, version 4.8.0) |

### Suspect (single judge, severe)

| ID | Judge | Finding | Architect check |
|---|---|---|---|
| R1-3 | A N-1 | The kept §7.2 legacy "Form controls" row says "All inputs MUST go through the `forms.ftl` macros", which AC-005 forbids | Confirmed at `docs/ux-ui/design.md:359` |
| R1-4 | A N-4 | P-11's command also returns `retire-covid19-impact-section/design.md:73` and `tasks.md:222`, not listed | Plausible; both cite §4 of the authority |

### Warnings

| Topic | Judges |
|---|---|
| 5 routed error pages (`401`, `403`, `404`, `500`, `privatePage`) are in the 141 but have no placement or mode | A N-5, B N-2 |
| `admin/marloUsers.ftl` is unrouted (P-19) yet on the P-18 owner-check list; 6 of P-18's 10 files have no form | A N-6, B N-3 |
| "Ghost row replaced by `admin/marloInstitutions.ftl`" would duplicate the existing §4.12 row; P7's note is dropped | A N-7, B N-5 |
| `label[for]` must equal the control's Struts `name`, not an id | A N-8, B N-8 |
| The "category" definition does not mechanically exclude line 91; `--marlo-guide-lift` would fail the AC-001 name check | A N-9, B N-6 |
| The defect-class row still gates on `origin/staging...HEAD`, unlike AC-013 | A N-10, B N-9 |
| Requirements header lists TRD §6.1 only | A N-15, B N-10 |
| AC-007 vs DD-9 scope (§9 vs §9.3) | A N-11 |
| CTA cell must hold a selector; `file:line` belongs in Notes | A N-12 |
| Bridge *Verify* record (Copy, Home, Other copies, verified/modified) missing | A N-13, B N-7 |
| DD-9 table misses AC-001 font weights and `:root` lines, AC-011 map pointer, §8.6 breakpoints | B N-4 |
| §18 LOC parts sum to ~1035, not ~950 | A N-14 |

## Round 2 correction (2026-12-02)

Approved by the owner ("1", Fix and Re-judge). Owner decision taken with it: the 5 routed error pages are excluded
from the §4 inventory, so the universe is 136 screens. Round 2 is the last fix round allowed.

| Finding | Fix (location) |
|---|---|
| R1-1 | FN-012 and AC-008 reworded: `button[name="save"]` on screens with a save control, the owner-confirmed selector otherwise; DD-9 AC-008 row aligned |
| R1-2 | Header: `ready (location 2, engine 0.1.18)` from a direct `engine-probe`; *Verify* record (Copy, Home, Other copies, `modified`); P-12 |
| R1-3 | §5.1 §7 row: the legacy Form-controls row is amended to DD-6, not kept; DD-9 AC-005 sweeps the §7.2 table |
| R1-4 | P-11 adds `retire-covid19-impact-section/design.md:73` and `tasks.md:222` under the §14 exclusion |
| Error pages | DD-2 *Universe*: 141 − 5 = 136; P-19; §5.1; AC-008 row count |
| `marloUsers` | P-18 rewritten as nine routed screens without a save control (4 with a form, 5 without); `marloUsers` noted as unrouted |
| Ghost row | §5.1: ghost row removed; P7's note carried onto the existing `admin/marloInstitutions.ftl` row |
| `label[for]` | DD-6, runbook step 6, FN-007, AC-005, Decision Log: `label[for="<name>"]`, the Struts name, not an id |
| Category / layout variables | DD-9 AC-001: category = comment preceded by a blank line or `:root {`, exactly P-1's 15 lines; layout variables exempt; `:root` range and Figtree weights checked |
| Defect-class gate | requirements *Defect classes* row scoped to the epic's commits |
| TRD header | requirements header lists §6.4 |
| AC-007 scope | AC-007 and DD-9 scoped to §9.3 |
| CTA cell | DD-2: selector in the cell, `file:line` in Notes |
| AC → check gaps | DD-9: AC-001 weights and lines, AC-004 §8.6 breakpoints, AC-011 map pointer |
| LOC | §18: ~1,030 |

Forward sweep (`consent needed`, `141 `, bare `label[for]`, `origin/staging...HEAD`, `forms use`, `every form row`,
`marloUsers`, `~950`, `replaced by admin`): remaining hits are the 141 → 136 derivation (DD-2, P-19, §5.1) and P-18's
unrouted note — intentional.

## Scoped re-judgment — round 2

| Judge | Resolved | Partial | Not resolved | New severe | New warning | New suggestion | Verdict |
|---|---|---|---|---|---|---|---|
| A | 15 | 0 | 0 | 0 | 2 | 1 | APPROVABLE |
| B | 14 | 2 (AC-007 wording, Verify format) | 0 | 0 | 2 | 3 | APPROVABLE |

No severe finding is open. The remaining items stay **info** (the fix ceiling is reached) and are carried into
`tasks.md`:

| Item | Judges | Carried to |
|---|---|---|
| The skill-source value should read `vendored (4.11.0, modified: <n> files: …)` after a hash pass over the files `UPSTREAM.md` lists | A N-1, B N-2 | The first task that records the bridge Step 0 (the §4 inventory task) |
| P-18's nine screens are the known forms and admin screens, not every routed screen without a save control (~17 more: lists, dashboards, glossary, legal, login); the owner-check list will be ~26 rows | A N-2 | The §4 inventory task: list every screen DD-2 rule 2 resolves, for the owner pause |
| AC-007's phone-stance and viewport clauses sit in §9.1 and §9.4, not §9.3 | B N-1 | The §9 task's verification names all three subsections |
| The §14 / AC-012 exclusion should name the retire-covid19 citers (line 161 and §4) | B N-4 | The pointer-sweep task |
| `fieldsValidation.js:42` belongs to `div[listname]`; `:158,213,215` to `label[for]` | B N-5 | The §8 / runbook task cites them split |
| Status line still says round 1 | A N-3, B N-3 | Fixed with this closing note |

JUDGMENT: APPROVED ✅
