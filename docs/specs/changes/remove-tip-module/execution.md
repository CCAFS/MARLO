# Remove the TIP module — Execution Log

## Document Control

| Field | Value |
|---|---|
| Spec | `changes/remove-tip-module` (CHG-TIPRM-001) |
| Branch | `feature/remove-tip-module` (no upstream), worked in the worktree `../MARLO-tip` because another session shares the main checkout |
| Base | `6782a7f711` (spec commit on top of `origin/staging` `03def97401`) |
| Approval Mode | gated |
| Leader | Opus 5.5 (T1) · Implementer `akili-implementer` (sonnet, T2) · Reviewer `akili-reviewer` (opus, T3) |
| Persona drift | `akili doctor --agents` 2026-12-14: every section of all four personas reported `UNMARKED` (no version markers). Not auto-fixed: `.agents/*.md` are shared files that a spec branch may not edit (CLAUDE.md shared-file rule) and the tasks do not name them. Reported to the user; rules that matter for this run are stated in the briefs only where the command allows |

### Baseline (Pre-flight, re-run at `6782a7f711` in the worktree)

| Check | Result |
|---|---|
| `G` grep (tasks.md §2) excluding migrations | 33 files / 325 lines |
| Route grep | 4 |
| Constants grep | 8 |
| `ProjectPartnerAction.java` line endings | CRLF (must stay CRLF) |

### Budget Tracking

| Measure | Budget | Actual (running) |
|---|---|---|
| Tasks | 6 | 1 |
| LOC (hand-written diff) | ~230 (+ whole-file deletes ~1,450); ~150 added (amended from ~40, user-approved 2026-12-14) | 102 added (99 = parse test) · 934 deleted |
| Review rounds | 7 | 1 |

## Task Execution History

### CHG-TIPRM-001-T01 — Remove TIP routes, actions, views, assets and menu entries

| Field | Value |
|---|---|
| Final status | PASS (attempt 1) |
| Date | 2026-12-14 |
| Requirements covered | FN-001, FN-002, FN-003, FN-005, FN-006 (web surface) |
| Skills / effort | `marlo-verify` · medium (as in tasks.md, no deviation) |

**Attempt 1**
- Files changed: deleted `action/json/superadmin/TipGetTokenServiceAction.java`, `action/json/tip/TipDinamicUrlGenerationAction.java`, `action/superadmin/TIPManagementAction.java`, `action/tip/TIPEmbeddedAction.java`, `resources/struts-tip.xml`, `WEB-INF/crp/views/tip/tipEmbedded.ftl`, `WEB-INF/global/views/superadmin/tipManagement.ftl`, `crp/css/tip/tipEmbedded.css`, `crp/js/tip/tipEmbedded.js`, `global/css/superadmin/tipManagement.css`, `global/js/superadmin/tipManagement.js`; edited `struts.xml`, `struts-json.xml`, `struts-superadmin.xml`, `main-menu.ftl`, `menu-superadmin.ftl`, `reportsManagement.ftl`; new `marlo-web/src/test/java/org/cgiar/ccafs/marlo/action/superadmin/SuperadminMenuTemplatesParseTest.java`.
- Implementer verification: compile gate (classes wiped) EXIT=0, compiled 2434 marlo-data / 1073 marlo-web / 171 test sources; parse test 4 run / 0 failures; Checkstyle 8.18 on the new test 0 violations (one 121-char line split); route grep 0 (baseline 4); `tip_section_active` in webapp 0; `tipManagement` absent from `reportsManagement.js`/`.css` before the id rename.
- Red run (greenfield, observed): trailing comma restored after `marloMessages` → exit 1, `java.lang.AssertionError: global/views/superadmin/menu-superadmin.ftl does not parse, so the screen cannot load: Syntax error in template "/WEB-INF/global/views/superadmin/menu-superadmin.ftl" in line 41, column 3: Encountered "]", but was expecting one of these patterns:` — file restored afterwards.
- Evidence re-run (Leader inline, non-author): compile EXIT=0 with identical counts (2434 / 1073 / 171), parse test 4/0, route grep 0, flag grep 0 → **VERIFIED**.
- Reviewer (`akili-reviewer`, opus, checklist): **PASS** — diff matches T01 "Files touched" line for line; remaining TIP hits all belong to T02–T04; D-4/P-3 honoured by deleting the System Admin entry; parse test loads and names the real templates.
- runtime events: none
- spawns: implementer 9 calls, 93,108 tokens, ended complete; reviewer 8 calls, 53,903 tokens, ended complete

ADVISORY (not gating):
- Readability: `struts-json.xml` keeps a whitespace-only line before `</package>` where the blocks were removed.
- Risk: the parse test resolves `src/main/webapp/WEB-INF` relative to the module dir (Surefire default, same as `PartnerRequestReviewTemplatesParseTest`); an IDE run from the repo root fails red, never green.

Decisions: none beyond the spec.
Running totals: tasks 1/6 · LOC added 102 (99 of them the new parse test), deleted 934 (33 in edited files) · review rounds 1/7.
**Budget note:** design §15 budgeted "~40 added" lines for the whole spec; T01 alone adds 102 because the parse test is 99 lines. Hand-written diff to review is 3 added / 33 deleted in edited files plus the test. Escalated to the user at the continue gate (budget tripwire on the added-LOC measure). User accepted 2026-12-14 ("sí, acepta el presupuesto"): design.md §15 Budget amended to ~150 added / ~230 hand-written.
