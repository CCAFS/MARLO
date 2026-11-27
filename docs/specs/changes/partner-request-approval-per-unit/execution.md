# Partner request approval per Global Unit — Execution Log

## 1. Document Control

| Field | Value |
|---|---|
| Spec ID | CHG-PARTUNIT-001 |
| Spec path | `docs/specs/changes/partner-request-approval-per-unit/` |
| Branch | `revive-local-partner-request-approval` (pushed at `a25f444e2d`) |
| Approval Mode | gated (from `proposal.md`) |
| Budget (design § 16) | 8 tasks · ~1,450 LOC · 13 review rounds — tripwire |
| Agent wrappers | `.claude/agents/akili-implementer.md` (sonnet), `akili-reviewer.md` (opus, `Read, Grep, Glob`) |
| Persona state | **Drift accepted by the owner — see § 1.1** |
| Started | not yet — no task spawned (2026-11-27) |

### 1.1 Approved deviation: persona drift (before the first spawn)

| Item | Value |
|---|---|
| Check | `akili doctor --agents` (akili-specs v2.46.0), run 2026-11-27 on `e365e6a950` / `a25f444e2d` |
| Finding | All four personas (`leader`, `implementer`, `reviewer`, `tester`) `UNMARKED`. Content predates the current templates: `implementer.md` has no checkpoint bound (3 same-failure cycles / 60 tool calls) and no `STATUS: CHECKPOINT` report; no persona knows `[advisory-grade]` (`grep -c` → 0 in each). Same drift as `CHG-PARTROUTE-001` W-7 |
| Why not fixed now | `akili doctor --agents --fix --dry-run` only adds version fences around the existing sections (24 `FENCED`), no content change; it also refuses off `staging`. Bringing the content up to date rewrites MARLO-scoped persona text, and `.agents/*.md` is a constitutional document (`CLAUDE.md` *Constitutional change process*): epic spec, Decision Log, IBD lead review |
| Decision | **Run with the current personas.** Owner, 2026-11-27: "sí, opción 2, anótalo y lo lanzo en sesión nueva" |
| Mitigation (Leader, no brief change) | The missing rules are **not** added to briefs (`/akili-execute` forbids papering over drift). The Leader watches each spawn's reported tool calls and tokens (`spawns:` line); a spawn that runs long without reporting, or a worker that dies of context, stops the task and goes to the owner instead of being retried blindly. Highest-risk tasks: T03 (two-session probe), T04 (size L) |
| Follow-up | Persona refresh as a separate epic spec on `staging` (W-7 stays open). Unrelated pending items noted at the same time and left out: `docs/akili.md` still states 2.27.0; `nestjs-expert` retired skill named at `CLAUDE.md:363` and `AGENTS.md:447` |

## 2. Task Execution History

_No task executed yet. Next eligible: **T01** (no dependencies). T06 becomes eligible in parallel once T01 is `[x]`._
