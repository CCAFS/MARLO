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
| Started | 2026-11-27 (T01) |
| Throwaway DB | `partunit_probe` — `mysqldump --single-transaction` of `partroute_local`, created in T01 (623 tables, 3596 users; routines not restored, ERROR 1418 — no probe needs them). Reused by T02, T03, T08 |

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

### CHG-PARTUNIT-001-T01 — "Administers": the two queries and `ReviewerScope`

| Field | Value |
|---|---|
| Final status | **PASS** (attempt 1 of 1) |
| Date | 2026-11-27 |
| Requirements covered | SEC-001 (definition), SEC-004 (`permits(null)` only for `any`), FN-009 (administrators of a unit), NF-001 |
| Effort / models | Implementer `sonnet` at `xhigh` (authorization definition); Reviewer `opus` at `high`, lens checklist |
| Skills | `marlo-verify`, `error-handling-patterns`, `tdd`. **Deviation:** `marlo-commit` dropped from the Implementer's set — the Leader commits after review, with owner approval (gated mode, memory "ask before committing") |
| spawns | implementer 37 calls, 161,668 tokens, ended partial (`Not Done / Assumptions`, assumptions only); reviewer 31 calls, 110,623 tokens, ended complete |

**Attempt 1**

- **Files changed:** `marlo-data/.../dao/RoleDAO.java`, `.../dao/mysql/RoleMySQLDAO.java`, `.../manager/RoleManager.java` (CRLF kept on these three), `.../manager/impl/RoleManagerImpl.java`, `.../model/ReviewerScope.java` (new, GPL header); `marlo-web/src/test/.../data/model/ReviewerScopeTest.java` (new), `.../action/crp/admin/CrpUsersActionDirectoryTest.java` (`NoOpRoleManager` +2 methods); `probes/README.md`, `probes/t01-administers-probe.py`, `probes/t01-green-baseline.out`, `probes/t01-green-after-restore.out`, `probes/t01-falsifier-{a-drop-membership-active,b-drop-admin-active,c-permission-422}.out`.
- **What was built:** one shared SQL fragment `ADMINISTERS_FROM_WHERE` (active user; active membership of U; active `custom_parameters` row of U for `APConstants.CRP_ADMIN_ACTIVE` with `LOWER(value) = 'true'`; a role of U with acronym `'CRP-Admin'` or an `EXISTS` on `role_permissions → permissions` bound to `Permission.CRP_ADMIN_EDIT_PRIVILEGES`). `findAdministeredUnitIds(long)` → `Set<Long>`; `findUnitAdministrators(long)` → `List<User>` via `addEntity(User.class)`, one row per user, non-blank email. `ReviewerScope`: `any()`, `units(Set<Long>)` (unmodifiable copy, null-safe, null elements dropped), `permits(GlobalUnit)`, `isEmpty()`.
- **Implementer verification:** compile gate (classes wiped) BUILD SUCCESS — 2432 marlo-data, 1065 marlo-web, 150 test files; full `mvn -o -pl marlo-web -am test` 1400 run, 0 failures, 0 errors; Checkstyle vs HEAD 0 violations on the 7 changed Java files; hygiene clean; grep → one line, `:57 + "AND (r.acronym = 'CRP-Admin' OR EXISTS ( "`.
- **Probe** (reads the SQL and the bound values from `RoleMySQLDAO.java` at run time; fixture grants 421 from `Permission.java`; refuses to run unless `SELECT DATABASE()` = `partunit_probe`): baseline and after-restore, 11 cases, `mismatches: 0`.
- **Falsifiers — red observed, then restored (`cmp`) and green:**
  - (a) drop `cu.is_active = 1` → `MISMATCH membership inactive ids=[45] expected_45=False listed=True` (`mismatches: 1`).
  - (b) drop the `crp_admin_active` join → `MISMATCH admin area off (crp_admin_active=false) ids=[45] … listed=True`; `MISMATCH crp_admin_active row inactive ids=[45] … listed=True` (`mismatches: 2`).
  - (c) bind 422 instead of 421 → `MISMATCH DM role of 45 (holds 422 only, not 421) ids=[45] … listed=True`; `MISMATCH role holding 421 under another acronym (PROBE-T01) ids=[] expected_45=True listed=False` (`mismatches: 2`). The Implementer's first (c) run did not discriminate (the fixture followed the mutated binding); the probe was fixed and rerun — the quoted red is the fixed probe's.
  - (d) `permits(null)` true for `units(...)` (`return unit == null || …`) → `ReviewerScopeTest` `Tests run: 7, Failures: 2` (`nullAndEmptySetsPermitNothingAndAreEmpty`; `aUnitScopeNeverPermitsARequestWithoutAUnit ReviewerScopeTest.java:52 java.lang.AssertionError`); restored → 7/7.
- **Not Done / Assumptions (verbatim from the Implementer):**
  - "The probe runs the exact SQL through the `mysql` client, not through Hibernate. The `createSQLQuery` and `addEntity(User.class)` execution in `RoleMySQLDAO`, including binding of `:adminPermission` (`crp:{0}:admin:*`), has not run against a live Hibernate session. Nothing in T01's scope exercises it. I suggest T02, T03 or T08 cover it when the stack is up."
  - "`custom_parameters.value` is matched as `LOWER(value) = 'true'`, which is case-insensitive like `Boolean.parseBoolean` but does not trim. Requiring `cp.is_active = 1` follows the design wording."
  - "`global_units.is_active` is not required, because § 7.1 does not list it."
  - "`permits` treats a `GlobalUnit` with a null id as not permitted under `units(...)`."
  - "`units(...)` drops null elements from the set it is given."
  - "The probe's own cleanup left 0 `probe-t01` users, 0 `PROBE-T01` roles, and the unit-45 `crp_admin_active` row restored to `true` / active."
  - **Leader adjudication:** assumptions only, no owed item and no blocker → not a continuation. The first bullet is satisfied by the task's own verification ("the probe output"; the probe runs the DAO's exact SQL text); the Reviewer confirmed the Hibernate mapping is sound (`User` maps one table, every column real, `us.*` hydrates). Recorded as a forward pointer below.
- **Evidence re-run (Leader-inline, non-author): `VERIFIED`.** Probe re-run (`PROBE_MYSQL=<client with defaults file> python3 -I t01-administers-probe.py`) → 11 × `MATCH`, `mismatches: 0`, database `partunit_probe`. Compile gate (classes wiped) exit 0, `Compiling 2432` / `1065` / `150 source files`. `mvn -o -pl marlo-web -am test` exit 0, `Tests run: 1400, Failures: 0, Errors: 0, Skipped: 0`; `ReviewerScopeTest` 7, 0 failures. Grep → line 57 only.
- **Reviewer verdict: PASS.** "The two native queries match design § 7.1's three rules exactly, no wider and no narrower. `ReviewerScope` meets SEC-004 and the task's whole test list, and the probe evidence meets the Disqualifier: each negative row differs from the positive case in one condition, and the probe is pinned to `partunit_probe`." Rule 2 matches `accessibleStage` (`CustomParameterMySQLDAO.java:86-87`, `Boolean.parseBoolean`); `user_roles` has no active flag; Hibernate native-query use sound; NF-001 holds (only the `CRP-Admin` acronym literal, P-21).
- **ADVISORY (4R, recorded, not tasks):**
  - Risk — the probe's `cleanup()` runs `DELETE FROM users WHERE … OR email=''`, which would also delete pre-existing empty-email users of the copy. **Leader check:** `partroute_local` and `partunit_probe` both hold 3596 users, 0 with `email = ''`, 0 null — nothing lost. The hazard stays in the script for later reuse.
  - Reliability — the Hibernate `createSQLQuery` / `addEntity` path has not run live; first real run is T08 unless an earlier task exercises it.
  - Readability — the Javadoc on `ADMINISTERS_FROM_WHERE` omits "user active", which the SQL enforces.
  - Readability — the shebang `#!/usr/bin/env python3 -I` does not split without `env -S`; harmless (the README runs `python3 -I`).
- **runtime events:** none.

**Forward pointers**
- → **T04, T06 briefs** (`[advisory-grade]`): `findAdministeredUnitIds` / `findUnitAdministrators` have run only as raw SQL; their Hibernate execution is first proven live in T08 (steps 1, 3, 8). Any earlier task that can exercise them through a real session says so.

**Decisions made:** none beyond the skill deviation above. No spec edit.
**Issues encountered:** mysqldump stopped at routines (ERROR 1418); tables complete, no impact.
**Running totals vs budget (design § 16):** tasks 1 / 8 · LOC ≈ 510 (115 tracked-file insertions + 395 new-file lines, probes included) / ~1,450 · review rounds 1 / 13 — within budget.
**Final verification:** PASS — compile, full suite, probe, grep.

_Next eligible: **T02** (depends on T01) and **T06** (depends on T01 only; independent files from T02 — see the Leader note at the T02 gate)._
