# Validation Report — Design Language Baseline

## 1. Document Control

| Field | Value |
|---|---|
| Spec | `epic/design-language-baseline` (EPIC-DESIGN-LANGUAGE-BASELINE, prefix `DLB`) |
| Command | `/akili-validate epic/design-language-baseline` |
| Auditor | T3, `opus`, independent of the Implementer (`sonnet`) and of the per-task Reviewers |
| Validated at | HEAD `47cfd322ee` on `docs/design-language-baseline` (worktree `MARLO-akili-docs`), 2026-12-03 |
| Epic commits | 16, first `572c8578c4`, last `47cfd322ee` (`git log --grep 'SPEC:epic/design-language-baseline'`) |
| Inputs read | `proposal.md`, `requirements.md`, `design.md`, `tasks.md`, `execution.md`, `tools/check-baseline.sh`, `tools/inventory.tsv`; the six deliverables; source under `marlo-web/src/main/webapp/` |
| Status legend | PASS = verified · WARN = holds with a defect or a pending item that does not block archive · FAIL = requirement not met · BLOCKED = cannot be verified |

## 2. Summary

**Verdict: PASS WITH WARNINGS.** No FAIL, no BLOCKED. Archive can proceed once the bookkeeping WARNs are closed (§11).

| Phase | Result |
|---|---|
| Task completion | PASS (11/11 `[x]`, each with attempts, evidence re-run and a Reviewer verdict) — 1 WARN (bookkeeping) |
| File existence | PASS — 1 WARN (file table incomplete) |
| Build integrity | PASS (script exit 0; no code touched) |
| Requirement coverage | PASS on 18 FN, 5 NF, 13 AC — 2 WARN (FN-014, FN-016 clause level), 1 WARN advisory (NF-004) |
| Quality (4R, advisory) | 4 WARN advisory + carried ADVISORY list |
| Design conformance | PASS — 2 WARN (stale figures in the log) |
| Test evidence | PASS (script + owner-review ACs; no `test-report.md`, by design) |
| Agent guide / constitution | PASS (CLAUDE.md row) — 1 WARN pending (`.agents/*`, `AGENTS.md:218`) |

**Counts (result cells in §3–§10):** PASS 77 · WARN 13 · FAIL 0 · BLOCKED 0.

## 3. Task Completion

| Task | `tasks.md` | Attempts | Evidence re-run | Reviewer | Owner gate | Result |
|---|---|---|---|---|---|---|
| T01 Script | `[x]` :39 | 2 | VERIFIED (red run + mutation quoted) | FAIL → PASS | yes | PASS |
| T02 Worksheet + CTAs | `[x]` :58 | 1 + continuation | VERIFIED | PASS | `execution.md:165` | PASS |
| T03 §4 tables | `[x]` :78 | 1 | VERIFIED | PASS | yes | PASS |
| T04 §7, §13 | `[x]` :94 | 2 | VERIFIED | FAIL → PASS | `execution.md:284` | PASS |
| T05 §8, §5.2 | `[x]` :111 | 2 | VERIFIED | FAIL → PASS | `execution.md:397` | PASS |
| T06 §5.1, §9 | `[x]` :130 | 1 | VERIFIED | PASS | `execution.md:436` | PASS |
| A1 Innovations (amends T05) | — | 2 | VERIFIED | FAIL → PASS | `execution.md:459` | PASS |
| A2 Side navs (amends T06) | — | 2 | VERIFIED | FAIL → PASS | `execution.md:489` | PASS |
| A3 Coverage gaps (amends T04–T06) | — | 2 | VERIFIED | FAIL → PASS | `execution.md:528` | PASS |
| T07 §12, header | `[x]` :147 | 2 | VERIFIED | FAIL → PASS | `execution.md:597` | PASS |
| T08 Clause IDs | `[x]` :163 | 1 | VERIFIED | PASS | ten-ID sample, `execution.md:612` | PASS |
| T09 Runbook + map | `[x]` :178 | 2 | VERIFIED | FAIL → PASS | `execution.md:647` | PASS |
| T10 Pointer sweep | `[x]` :193 | 1 | VERIFIED | PASS | `execution.md:687` | PASS |
| T11 Final verification | `[x]` :208 | checklist | AC-013 falsifier run | n/a (`checklist`) | `execution.md:718` | PASS |

Review rounds counted from the log: 21 (matches `execution.md:727`; cap ~28, `design.md:287`).

**Amendments A1–A3** — justified: each has a trigger (an owner coverage question), a quoted owner decision, an Implementer → Reviewer loop and a re-run; A3 is backed by a recorded read-only audit with its exclusions listed (`execution.md:516-563`). Recorded only in `execution.md` and `design.md:287`.

| # | Finding | Status |
|---|---|---|
| TC-1 | `tasks.md:4` still "Ready"; Definition of Done boxes unticked (`tasks.md:254-257`); A1–A3 have no `tasks.md` row or traceability entry (`tasks.md:259-276`) | WARN |

## 4. File Existence

| File (spec `design.md:36-44`) | Exists | Epic commits | Result |
|---|---|---|---|
| `docs/ux-ui/design.md` | yes (732 lines) | 9 | PASS |
| `reports/ai-context/redesign-screen-pattern.md` | yes, new (206 lines) | 1 | PASS |
| `reports/ai-context/frontend-composition-map.md` | yes | 1 | PASS |
| `docs/prd.md` | yes | 1 | PASS |
| `docs/trd/trd.md` | yes | 1 | PASS |
| `CLAUDE.md` | yes (one row, l.28) | 1 | PASS |
| `tools/check-baseline.sh` | yes (647 lines) | 2 | PASS |
| `tools/inventory.tsv` | yes (136 rows + header) | 1 | WARN FE-1 |
| Root `DESIGN.md` / `PRODUCT.md` | absent (NF-005) | 0 | PASS |

FE-1 (WARN): `tools/inventory.tsv` (T02 deliverable, `tasks.md:63`) and `judgment.md` are missing from the spec file table `design.md:36-44`.

## 5. Build Integrity

| Check | Evidence | Result |
|---|---|---|
| Gate script | `sh docs/specs/epic/design-language-baseline/tools/check-baseline.sh` → PASS AC-001, 003–013; OWNER lines AC-002, 003, 005, 007, 008, 011, 012; exit 0 (re-run by this audit) | PASS |
| Epic files stay in scope | `git log --grep 'SPEC:epic/design-language-baseline' --name-only`: 14 distinct paths, all under `docs/`, `reports/` or `CLAUDE.md`; zero outside | PASS |
| No code in range | `git diff --name-only 572c8578c4^..HEAD -- marlo-web marlo-data marlo-utils marlo-core` → 0 lines. One non-epic commit in range, `99516cc553` (`docs/akili.md` only), covered by `design.md:143-144` | PASS |
| Maven build | Not run: no Java, FTL, CSS, JS or `.properties` changed, so compile and Checkstyle have nothing to check (`CLAUDE.md` Agent-Lean table gates code changes) | PASS (N/A) |

## 6. Requirement Coverage

| Req | Clause checked | Evidence (independent) | Owner task | Result |
|---|---|---|---|---|
| FN-001 | `:root` named; every category with names; load order | `design.md:437-457`; 65 tokens, `:root` 13–112 (`grep -c` = 65; `marlo-redesign.css:13,112`); load order `design.md:476`, `header.ftl:41,44,51` | T04 | PASS |
| FN-002 | Figtree + weights; `global.css` role | `design.md:475-477`; `header.ftl:41` 400;500;600;700 | T04 | PASS |
| FN-003 | MUST tokens / one namespace / class-weight resets; MUST NOT own palette | `design.md:483-486` (7-07…7-10) | T04 | PASS |
| FN-004 | 5 namespaces; one divergence each for ptn/dlf/dlv/opi; cpi no divergence; frozen; separate spec | `design.md:714-719`; `#B03028` at `projectPartners.css:31`, `deliverableForm.css:42`, `deliverableList.css:32`, `outcomes.css:409` vs `#b03a18` `marlo-redesign.css:78`; `--cpi-soft #F7F9FB` `:31`, absent from `:root` | T04 | PASS |
| FN-005 | 10 components with anatomy, stylesheet, selector | `design.md:549-561` (11 rows incl. radio card, A3); selectors resolve (AC-004) | T05 | PASS |
| FN-006 | Namespace table: 5 columns asked | `design.md:567-581` (13 rows) | T05, A1, A3 | PASS |
| FN-007 | Macro MUST for QA hook / field error; every control keeps `name`, `div[listname]`, `label[for]`; namespace component allowed; `autoSave.js` not a macro reader | `design.md:362`, `:529-541`; cites hold: `forms.ftl:10,57,62,112,185,347,18,95,139,198`, `fieldsValidation.js:42,91,96,99,158,213,215,250`, `autoSave.js:7,8,13,40` | T05 | PASS |
| FN-008 | Shell as rendered; MUST NOT name a non-rendered element | `design.md:338-342`; `header.ftl:188`, `superadmin-menu.ftl:56-57`, `main-menu.ftl:218,225,232`, `footer.ftl:11,33`; no language selector | T06, A2, A3 | PASS |
| FN-009 | Shared breakpoints + 1500 cap; phone stance; graceful degradation | `design.md:587`, `:603-608`; `marlo-redesign.css:124,433,594,603,1473,1522` | T06 | PASS |
| FN-010 | §12 redesign rows with Jira keys + owner decisions; §13 #1 closed, others kept | `design.md:670-684`, `:705-713` | T04, T07 | PASS |
| FN-011 | Every routed screen; ghost dropped; modes; no Persuade/Experience | 136 rows (126 Operate, 10 Read); `superadmin/marloInstitutions` absent; 0 Persuade/Experience hits | T02, T03 | PASS |
| FN-012 | Operate has selector, never `—`; save screens `button[name="save"]` | `inventory.tsv`: 111 save, 15 other, 10 Read; `loginForm.ftl:275`, `institutionRequestMacro.ftl:213` spot-checked | T02, T03 | PASS |
| FN-013 | Waivers: 5 columns, no rows | `design.md:687-692` | T07 | PASS |
| FN-014 | Every clause has an ID; unique; retired register | 40 IDs, unique (AC-010); `design.md:694-699`. Gaps: see RC-1 | T07, T08 | WARN |
| FN-015 | 4 viewports `WxH` | `design.md:614-617` | T06 | PASS |
| FN-016 | Runbook steps; defers to `design.md` for rules | `redesign-screen-pattern.md` steps 1–12 match spec `design.md:80-95`; no hex. Gaps: see RC-2 | T09 | WARN |
| FN-017 | Map describes layer, links runbook, note 1 = DD-6 | `frontend-composition-map.md` "Redesign Layer" + note 1 (diff read) | T09 | PASS |
| FN-018 | prd §9 #8 → §13 #3; trd §6.1, §6.4; CLAUDE.md row | `prd.md:259`; `trd.md:347,365`; `CLAUDE.md:28` | T10 | PASS |
| NF-001 | Claims cite code | 30 cites re-checked at source (§8 below), all hold | all | PASS |
| NF-002 | §1–§13 numbers/titles kept | AC-012 sub-check; `grep '^## '` matches | T08, T10 | PASS |
| NF-003 | No code files | §5 | T11 | PASS |
| NF-004 | English; tables; no snippets beyond selectors/tokens | FTL fragments at `design.md:529,536,538` (RC-3) | all | WARN (advisory) |
| NF-005 | No root DESIGN/PRODUCT | absent | T11 | PASS |
| AC-001, 004, 006, 009, 010, 013 | script | PASS lines re-run | — | PASS |
| AC-002, 003, 005, 007, 008, 011, 012 | script part (where any) + owner decision | script PASS; owner decisions `execution.md:284` (AC-002, 003), `:397` (005), `:436` (007), `:165` (008), `:647` (011), `:687` (012), consolidated `:718-725` | — | PASS |

| # | Finding | Status |
|---|---|---|
| RC-1 | FN-014 "every approved clause MUST start with an ID": `design.md:437` "never copy it into a doc or a screen stylesheet" is a never-rule without ID (T08 ADVISORY, unresolved); `design.md:421` "Module specs MUST consume the tokens" left without ID by owner decision (`execution.md:612`) | WARN |
| RC-2 | FN-016 "defer to design.md … rather than restating": the runbook attributes rules the cited clauses do not hold — `redesign-screen-pattern.md:68` "resets never use `!important` (`7-09`)"; `:101` "never inline in a view (`8-03`)". Same defect class as T09 finding 2 | WARN |
| RC-3 | NF-004: `s.fielderror cssClass="fieldError"` and `for="${name}"` (`design.md:529,536,538`) are markup fragments, not selectors or token names | WARN (advisory) |

## 7. Linting & Code Quality (4R — advisory)

No code, so no linter or Checkstyle applies. **UI design review: N/A** — no UI code changed.

| R | Finding | Evidence | Status |
|---|---|---|---|
| Readability | §13 #10 is headed "five screen namespaces" but its body also holds `.clusterMenu`, four more stylesheets and the innovation items | `design.md:714`, `:721-731` | WARN (advisory) |
| Readability | §12 decision still titled "Phase chip in the header" while its cell says `main-menu.ftl:225` | `design.md:664` | WARN (advisory) |
| Reliability | Runbook asks to add a new collision to "the namespace map in §8.6", which has no collision column | `redesign-screen-pattern.md:77` | WARN (advisory) |
| Resilience | `design.md` header "Last Updated: 2026-12-02" though T05–T10 and A1–A3 landed 2026-12-03 | `design.md:5` | WARN (advisory) |
| Risk | CTA = real main action is unproven without a live first-visit pass (accepted gap) | `requirements.md:131`, `tasks.md:239-240` | accepted |

**Carried ADVISORY items from `execution.md` (unresolved):**

| Source | Item |
|---|---|
| T01 `:55,:78` | Script: a cite with a space after the comma is not stripped; AC-006 skips negated lines for required terms; AC-001 skips `--marlo-x-*` shorthand; AC-013 prints its `ok` line even after a BAD (`check-baseline.sh:630`); `ret_pat` unused (`:507`) |
| T02 `:205` | Following `[#import]` weakens CTA presence for generic classes; `projectContributionsCrpList.ftl` and `studiesList.ftl` CTAs resolve to the first match |
| T03 `:263` | `marloNotifications.ftl` note order; `boardSummaries.ftl` `:633` unexplained; §4 intro says Notes carry evidence for Read rows, they carry a reason (`design.md:117`) |
| T04 `:341` | §13 #10 hex values can drift; `/akili-audit` should re-measure |
| T08 `:622` | 5-01 and 7-02 restate 8-01/8-02 (three IDs, one rule); the 8-02 hook table belongs to the clause by adjacency only |
| A2 `:506` | `outcomes.css:713-776` scoped by `.opi-sidebar .projectValidateButton…`, not `#secondaryMenu` (claim still holds) |

## 8. Design Conformance

| DD / section | Check | Result |
|---|---|---|
| DD-1 | Top-level sections kept; new material in subsections (§4.14, §7.4, §7.5, §8.5, §8.6, §9.3, §9.4, §12.1, §12.2) | PASS |
| DD-2 | Universe 136 = 141 − 5 (script `derived universe = 136`); placement §4.1–§4.14; mode / CTA rules; owner check recorded | PASS |
| DD-3 | ID form, no bold, first token; §1 and §10.1 bulleted; §13 keeps `#n` | PASS |
| DD-4 | Names only in §7.2; values only in §13 | PASS |
| DD-5 | `prq` first, `ptn` for save bar/toast/tag, `dlf` for `customForm` fields | PASS |
| DD-6 | Rule text and corrected readers | PASS |
| DD-7 | 4 viewports, capture note, no 1440x900 | PASS |
| DD-8 | Waivers empty | PASS |
| DD-9 | One check per AC row with a script part | PASS |
| DD-10 | `cpi` wording | PASS |
| §5.1 map | Every row applied; §5.1 and §8.6 grew by A1–A3 beyond the map, recorded | PASS |
| §5.2 outline | Runbook steps 1–12 in order; step 8 omits the "16px" value on purpose (no-value rule) | PASS |
| §5.3 | Map section after the flows; note 1 reworded | PASS |

**Cross-document figures:**

| Figure | Spec | Deliverable / source | Result |
|---|---|---|---|
| Tokens | 65 (`requirements.md:34`, `design.md:254`) | `design.md:437`; `:root` count 65 | PASS |
| Categories | 15 | `design.md:437`, 15 table rows; headings match P-1 | PASS |
| Screens | 136 (`design.md:69,157`) | 136 §4 rows; 136 worksheet rows | PASS |
| CTA split | 111 / 15 / 10 (`execution.md`) | worksheet recount 111 / 15 / 10 | PASS |
| Namespaces copying palette | five (FN-004) | five variable sets: `--ptn-*` 30, `--dlf-*` 29, `--dlv-*` 29, `--cpi-*` 7, `--opi-*` 33 (recounted = P-6) | PASS |
| Clause IDs | 40 (`execution.md:612`) | 40 (script, recount) | PASS |
| §13 #10 hex counts | 40 / 16 / 4 / 10 | recount, white excluded: 40 / 16 / 4 / 10 | PASS |
| Review rounds | 21 / ~28 | 21 verdicts counted | PASS |
| LOC | ~1,030 est., cap ~2,000 (`design.md:286-288`) | deliverables +637/−170, script 647, worksheet 137 ≈ 1,591; script 4× its estimate, composition map 13 vs ~30 | PASS (within cap) |
| Budget row in log | — | `execution.md:13` still "~1,030 LOC · ~20 review rounds" | WARN DC-1 |
| T11 size line | — | `execution.md:715` "7 files, +639/−172"; measured 6 files, +637/−170 | WARN DC-2 |

**Source spot-checks (30, all hold):** `marlo-redesign.css:13,78,112,124,433,594,603,752,880,1121,1157,1473,1516,1522,1684,1723,1729`; section 7 (`:1684-1825`) has 0 hex literals; `header.ftl:41,44,51,188`; `superadmin-menu.ftl:56-57`; `main-menu.ftl:218,225,232`; `footer.ftl:11,33`; `global.css:5,30,39,43,683`, file ends at 9770; `global.js:185-187` (500 ms); `login.ftl:10`; `401.ftl:12`; `menu-projects.ftl:97`; `menu-admin.ftl:45`; `menu-superadmin.ftl:54`; `sidebar-opi.ftl:41`; `outcomes.ftl:139`; `dashboard.ftl:50,263`; `deliverableForm.css:976`; `innovationForm.css:285,1064,1389,1496,1550,1636,1255-1264`; `innovationList.css:45,50-58`; `crpPhases.css:442,446,450,792`; `projectsList.css:155,749`; `customLogin.css:2` (Poppins 400;500;700), 779 lines, one `@media`; `globalUnitManagement.js:479`.

**Frozen snapshots (not defects):** spec `design.md` P-11 keeps `trd.md:364` and `prd.md:259 (§12)` as evidence at `572c8578c4` (now `trd.md:365`, `§13 #3`); spec §5.1 "Today" column (~103 entries) is the pre-epic state.

## 9. Test Evidence Summary

No `test-report.md`: a documentation-only epic has no `/akili-test` phase. The spec's test evidence is (1) the DD-9 script and (2) the owner-review ACs.

| Evidence | Status |
|---|---|
| Red run at T01 (11 ACs FAIL, AC-013 PASS) quoted verbatim, `execution.md:83-97` | PASS |
| Mutation and per-task falsifiers, each reproduced by the Leader | PASS |
| Full green run, re-run by this audit (exit 0) | PASS |
| AC-013 falsifier (scratch commit touching `autoSave.js` → FAIL), `execution.md:709-711` | PASS |
| Staging freshness: `origin/staging` = merge-base `f5cbb901e6` at T11 | PASS |
| Owner-review ACs (7) recorded with dates | PASS |
| Live first-visit pass | not run — accepted gap (`requirements.md:131`) |

## 10. Agent Guide / Constitution Impact

| Item | Evidence | Status |
|---|---|---|
| `CLAUDE.md` UI row names the runbook | `CLAUDE.md:28`; only that row changed (named by T10, exemption applies) | PASS |
| `.agents/implementer.md:62`, `.agents/reviewer.md:111` still state "extend an existing macro before introducing a new component" | recorded as pending, `execution.md:688-692`, `:732` | WARN (pending for `/akili-archive` → staging) |
| `AGENTS.md:218` has no runbook pointer beside `frontend-composition-map.md` | recorded, `execution.md:733` | WARN (same item) |
| Persona upgrade, `nestjs-expert` notices (`AGENTS.md:447`, `CLAUDE.md:363`), kaizen P7 → applied | `execution.md:22-24`, `:731` | pending, recorded |
| Code follow-ups out of scope: stale comment `marlo-redesign.css:1688-1694`; Poppins on every page via `global.css:5` | `execution.md:734-735` | pending, recorded |
| Constitutional process deviation (no second reviewer) | `requirements.md:204-217` Decision Log | recorded, intentional |

## 11. Remediation

None blocks archive. Order by effort:

| # | Action | Fixes | Where |
|---|---|---|---|
| R-1 | Tick DoD, set `tasks.md` status, add A1–A3 rows to the traceability table | TC-1 | `tasks.md:4,254-276` |
| R-2 | Add `tools/inventory.tsv` and `judgment.md` to the file table | FE-1 | spec `design.md:36-44` |
| R-3 | Update the budget row to the raised caps; correct the T11 size line | DC-1, DC-2 | `execution.md:13,715` |
| R-4 | Drop or re-source the two runbook rules not in the cited clauses | RC-2 | `redesign-screen-pattern.md:68,101` |
| R-5 | Give `design.md:437` a clause ID or rephrase as descriptive; carry the 5-01/7-02 duplication to the next constitution update | RC-1 | `design.md:437` |
| R-6 | Advisory: retitle §13 #10 and the phase-chip row, fix `Last Updated`, fix the runbook's §8.6 collision pointer, fix the §4 intro wording | §7 table | `design.md:5,117,664,714`; runbook `:77` |
| R-7 | At archive: carry personas, `AGENTS.md:218` and the code follow-ups into the kaizen pending list for `staging` | §10 | kaizen entry |

R-4 and R-5 change constitutional text: owner approval required, as for any other edit to `design.md` or the runbook.

## 12. Archive Readiness Recommendation

**Ready for `/akili-archive` after R-1 to R-3** (bookkeeping only, no owner decision needed). R-4 and R-5 are recommended before the merge into `staging`; if deferred, record them as kaizen items. R-6 is optional. R-7 is the archive's own job. The merge into `staging` follows archive, per the owner rule (`tasks.md:9`).

## Remediation Applied (2026-12-03, owner-approved)

| Item | Applied | Where |
|---|---|---|
| R-1 | Status set to Done; DoD ticked except archive and merge; A1 … A3 rows added to the traceability table | `tasks.md:4`, §8, §9 |
| R-2 | `tools/inventory.tsv` and `judgment.md` added to the file table | spec `design.md` §2 |
| R-3 | Budget row shows the raised caps; T11 size line corrected to 6 files, +637/−170 | `execution.md:13`, T11 entry |
| R-4 | Both unsourced rules dropped (owner choice: drop, not re-source) | `redesign-screen-pattern.md` step 3, step 5 |
| R-5 | `design.md` §7.2 sentence rephrased as descriptive, no ID (owner choice); 5-01/7-02 duplication carried to the next constitution update | `docs/ux-ui/design.md` §7.2 |
| R-6 | Deferred (optional) | — |
| R-7 | Left to `/akili-archive` | — |

After remediation: TC-1, FE-1, DC-1, DC-2, RC-1 (the `design.md:437` half) and RC-2 are closed. The verdict stays **PASS WITH WARNINGS** for the WARNs not listed here.
