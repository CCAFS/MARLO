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

_Committed `eec8ca98a5` (owner: "sí, haz el commit y sigue con T02"). Owner chose serial execution: T02 next, T06 later._

### CHG-PARTUNIT-001-T02 — Manager: scope after the lock, listing by scope

| Field | Value |
|---|---|
| Final status | **PASS** (attempt 2 of 2) |
| Date | 2026-11-27 |
| Requirements covered | SEC-001 (manager authority, nothing written), SEC-002 (outcome carries no request), SEC-004, FN-008 (per-id office batches), FN-001 / FN-004 (listing by scope, DAO side), NF-002 (refusal order, lock) |
| Effort / models | Implementer `sonnet` at `xhigh` both attempts — **effort ceiling: held xhigh** on the rework (T2 ceiling; no Reviewer model distinct from the T3 pick exists on this host, so no escalation); Reviewer `opus` at `high`, lens checklist, both attempts |
| Skills | attempt 1: `marlo-verify`, `error-handling-patterns`, `tdd` (`marlo-commit` dropped, same reason as T01); attempt 2: `marlo-verify` only (header fix) |
| spawns | implementer 63 calls, 238,593 tokens, ended partial (assumptions only); reviewer 24 calls, 121,038 tokens, ended complete (FAIL); implementer 10 calls, 92,463 tokens, ended partial (assumptions only); reviewer 5 calls, 49,969 tokens, ended complete (PASS) |

**Attempt 1 — Reviewer FAIL**

- **Files changed:** marlo-data `model/PartnerRequestOutcome.java` (`NOT_AUTHORIZED`, `DUPLICATE`, neither notifiable; `notAuthorized(requestId, unitId)` factory; getter-only `getRequestUnitId()`), `model/ReviewerScope.java` (`isAny()`, `getUnitIds()` returning the unmodifiable copy), `dao/PartnerRequestDAO.java`, `dao/mysql/PartnerRequestMySQLDAO.java` (`findPendingForReview`), `manager/PartnerRequestManager.java`, `manager/impl/PartnerRequestManagerImpl.java` (five decision methods take `ReviewerScope`; order NOT_FOUND → NOT_AUTHORIZED → WRONG_KIND → ALREADY_HANDLED after `findForUpdate`; null scope → NOT_AUTHORIZED; office ids checked one by one; `findPendingForReview` pass-through); marlo-web `action/superadmin/PartnerRequestAction.java`, `action/json/superadmin/EditPartnerRequestAction.java`, `RejectPartnerRequestAction.java` (temporary `ReviewerScope.any()`, marked `// TEMP-T02`); tests `PartnerRequestManagerGuardTest.java` (15 updated + 11 new), `PartnerRequestReviewGuardTest.java` (one exact-argument assertion now expects `any()`), `ReviewerScopeTest.java` (+1); probes `T02DaoProbe.java`, `t02-pending-probe.py`, `t02-green-baseline.out`, `t02-green-after-restore.out`, `t02-falsifier-d-empty-scope-lists-everything.out`, `t02-falsifier-e-drop-is-active.out`, `README.md` extended. CRLF kept where present.
- **DAO approach:** native SELECT constants `FIND_PENDING_ANY_SQL` / `FIND_PENDING_OF_UNITS_SQL` (`addEntity(PartnerRequest.class)`, `IN (:unitIds)` bound), filters = `PartnerRequestAction.java:251-255` at HEAD (active; partner copy = not office with a parent; office = office with an institution; `acepted` not checked, as before). Empty scope → empty list, no query; null → `IllegalArgumentException`. `T02DaoProbe.java` runs **the real DAO through a real Hibernate session** on `partunit_probe` and counts the SQL statements; the probe deletes only the ids it created.
- **Implementer verification:** compile gate (classes wiped) exit 0 — 2432 / 1065 / 150 (one earlier run failed copying a jar into `target/classes`, attributed to the IDE language server; rerun clean); `mvn -o -pl marlo-web -am test` 1412, 0 failures (+12); `PartnerRequestManagerGuardTest` 26, `PartnerRequestReviewGuardTest` 29, `ReviewerScopeTest` 8; Checkstyle on the 12 changed module `.java` files delta 0; hygiene ok.
- **Falsifiers — red, restored (`diff` clean), green:**
  - (a) scope check moved after the pending check → `theUnitIsCheckedBeforeTheKindAndBeforeThePendingState` `expected:<NOT_AUTHORIZED> but was:<ALREADY_HANDLED>`.
  - (b) request attached to the `NOT_AUTHORIZED` outcome → 9 tests red, e.g. `the refusal must not hand the request back expected null, but was:<...PartnerRequest@6622fc65>`.
  - (c) null unit permitted → 2 red: `expected:<NOT_AUTHORIZED> but was:<DONE>`, `expected:<NOT_AUTHORIZED> but was:<WRONG_KIND>`.
  - (d) empty scope runs the any query → `MISMATCH empty … got [5142, 5143, 5144, 5145, 5146]`, `SQL statements issued: 1 (expected 0)`.
  - extra (e) drop `is_active` → 3 `MISMATCH` lines.
- **Not Done / Assumptions (Implementer, verbatim):**
  - "I wrote the new tests and the implementation together. The code could not compile without the new types, so there was no red-before-green run. The reds above come from mutation after the fact."
  - "The manager tests that reach the DAO double use `findPendingForReview` only for the pass-through case. No existing decision test reaches a new DAO call, so the `answering` proxy needed nothing beyond that."
  - "The three `statusName` copies in the actions do not know the two new statuses yet. That is T04."
  - "`partner_requests.is_office` is nullable in the database, although the mapping says not-null. A row with NULL there is excluded by the new query. The old HQL path would have mapped it differently. This is out of scope."
  - "The probe's baseline set is empty for every scope on `partunit_probe` (no real active partner or office rows), so "baseline plus fixture rows" is effectively fixture-only. Falsifier (e) exercises the filters against real inactive rows."
  - **Leader adjudication:** assumptions only, no blocker, no owed item. `is_office` NULL checked inline: `partroute_local`, `aiccradb`, `aiccradb4` each hold 5079 rows, **0** with `is_office` NULL — no carry-over impact (FN-011).
- **Evidence re-run (Leader-inline): `VERIFIED`.** Compile gate exit 0, `Compiling 2432` / `1065` / `150`; `mvn -o -pl marlo-web -am test` exit 0, `Tests run: 1412, Failures: 0, Errors: 0, Skipped: 0`; `PartnerRequestManagerGuardTest` 26 / 0; `ReviewerScopeTest` 8 / 0; probe (`PROBE_CP` from `dependency:build-classpath`) → 5 scopes `MATCH`, statements 1/1/1/1/0/0, null throws, `fixture rows created: 8, left behind: 0`, `mismatches: 0`.
- **Reviewer verdict: FAIL** (verbatim issue):
  1. **Discovered Issue:** `docs/specs/changes/partner-request-approval-per-unit/probes/T02DaoProbe.java` is a new Java file, and it starts straight with `import java.io.FileInputStream;`. It has no GPL header. The Implementer's Checkstyle run covered only the 12 changed module files, so this file was never checked.
     * **Violated Rule:** `CLAUDE.md` Hard rule 6 ("GPL header on every new Java file"). `AGENTS.md` line 37 ("Use the GPL header for new Java files"). `requirements.md` §8 ("License header: any new Java file carries the GPL header"). `tasks.md` §3 Common Done criteria ("GPL header on new Java files").
     * **Remediation Suggestion:** Put the standard MARLO GPL block (the same one as in `ReviewerScope.java:1-14`) at the top of `T02DaoProbe.java`. Nothing else needs to change. Re-run the probe once to confirm it still compiles with `javac`.
  - Summary: "The T02 code meets the spec. The refusal order is right in all five decision methods, a refused row is never changed or saved, SEC-002, SEC-004 and FN-008 hold, the DAO filters match the old in-memory filters exactly, and the falsifier evidence is real."
  - **Leader adjudication:** in scope (Hard rule 6 names every new Java file; T02's Common Done criteria repeat it). Attempt consumed.
- **runtime events:** none.

**Attempt 2 — Reviewer PASS**

- **Files changed:** `probes/T02DaoProbe.java` only (the 14-line GPL block + one blank line before the imports; LF kept).
- **Implementer verification:** header `diff` against `ReviewerScope.java:1-14` empty; every new `.java` in the diff starts with the block; probe recompiled with javac and ran — all `MATCH`, `left behind: 0`, `mismatches: 0`.
- **Not Done / Assumptions (verbatim):** "`EditPartnerRequestAction.java` is the thirteenth listed file and starts with `package`, not the GPL block. It already had no header at HEAD, and it is modified here, not new. Hard rule 6 covers new files only, so I left it alone." / "I did not re-run Checkstyle or the compile gate; the only change this attempt was the probe's header." — assumptions only.
- **Evidence re-run (Leader-inline): `VERIFIED`.** `HEADER_SAME`; probe re-run → `fixture rows created: 8, left behind: 0`, `mismatches: 0`. Module code unchanged since attempt 1's VERIFIED compile and suite run.
- **Reviewer verdict: PASS.** "The attempt-1 FAIL is fixed. `T02DaoProbe.java` now opens with a GPL block that matches `ReviewerScope.java:1-14` line for line, and the rest of the attempt still conforms to T02." Only two new files in the patch; refusal order (DD-3), SEC-002, null scope, per-id office batches, DAO listing and the parameter binding re-confirmed.
- **runtime events:** one — the attempt-2 Implementer deleted the Leader's scratchpad MySQL defaults file (same path) when cleaning up its own; recreated under a Leader-only name. No effect on the tree or the DBs.

**ADVISORY (4R, recorded, not tasks):**
- Attempt 1 — Risk / Reliability: a native `createSQLQuery` with no synchronized query space makes Hibernate auto-flush the whole session before it runs; T04 calls the listing from `prepare()`. Suggest `.addSynchronizedEntityClass(PartnerRequest.class)` or HQL.
- Attempt 1 — Risk: the public 4-argument `PartnerRequestOutcome` constructor still lets code build `NOT_AUTHORIZED` with a request attached; SEC-002 depends on convention.
- Attempt 1 — Readability: the probe shebang `#!/usr/bin/env python3 -I` does not split on macOS.
- Attempt 1 — Reliability: no probe fixture pins "an active row with `acepted` set is still listed".
- Attempt 2 — Reliability: `PartnerRequestManagerImpl.findPendingForReview` has no `@Transactional(readOnly = true)`; it relies on an open session, like the manager's other reads.
- Attempt 2 — Readability: the package-private SQL constants could carry a "visible for tests" note.

**Forward pointers**
- → **T04 brief (owed, from the task's Done-when):** remove the temporary `ReviewerScope.any()` call sites, each marked `// TEMP-T02`: `PartnerRequestAction.java:152` (accept offices), `:180` (accept partner), `:318` (reject offices); `EditPartnerRequestAction.java:84`; `RejectPartnerRequestAction.java:109`; and rewrite the `PartnerRequestReviewGuardTest` exact-argument assertion (~`:797`) that pins `any()`.
- → **T04 brief** (`[advisory-grade]`): the auto-flush advisory above — the listing now runs as a native query from `prepare()`.

**Decisions made:** none; no spec edit.
**Issues encountered:** one compile run failed copying a jar into `target/classes` (IDE language server suspected); clean on rerun. Scratchpad defaults-file collision (see runtime events).
**Running totals vs budget (design § 16):** tasks 2 / 8 · LOC ≈ 1,240 (T01 ≈ 510; T02 ≈ 730: main +179 / −32, tests +274, probes and README ≈ 275) / ~1,450 · review rounds 3 / 13. **Within budget, but LOC is at ~85 % after 2 of 8 tasks** — tests and probes run heavier than the § 16 split (≈ 640 for the whole spec). Main Java ≈ 285 of ≈ 560. The tripwire is expected to fire during T03 or T04; flagged to the owner at this gate.
**Final verification:** PASS — compile, full suite, manager suite, DAO probe.

_Next eligible: **T03** (depends on T02) and **T06** (depends on T01)._
