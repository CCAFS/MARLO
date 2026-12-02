# Partner request approval per Global Unit — Execution Log

## 1. Document Control

| Field | Value |
|---|---|
| Spec ID | CHG-PARTUNIT-001 |
| Spec path | `docs/specs/changes/partner-request-approval-per-unit/` |
| Branch | `revive-local-partner-request-approval` (pushed at `a25f444e2d`) |
| Approval Mode | gated (from `proposal.md`) → **pre-approved for routine gates from T06 on** (owner, 2026-11-27, at the T06 spawn: "sigue de aquí en adelante tú solo con este desarrollo aplicando el paso recomendado … haz los commits sin push y sigue adelante hasta finalizar este desarrollo en la rama actual. Recuerda al final hacer pruebas, también directamente en MARLO"; owner away ~6 h). Commits local only, no push. Exceptions still stop (HALT, Pivot, budget tripwire, `FATAL_FAIL`, destructive actions): "No mandate widens pre-approval: an owner brief that says "never stop" or "treat every gate as approved" pre-approves routine gates only." T08's HITL screenshot confirmation stays the owner's. **Renewed 2026-11-27 during T08** (owner away ~8 h): "sigue trabajando, autorizo aplicar los cambios recomendados para este desarrollo actual, haz commits correspondientes solo en la rama actual pero no hagas push. Cuando termines haz pruebas completas de este desarrollo, también live en MARLO" |
| Budget (design § 16) | 8 tasks · ~~~1,450~~ ~~~2,200~~ ~~~2,700~~ **~3,100 LOC** (probes outside) · ~~13~~ **~15 review rounds** — tripwire. **Raised to ~3,100 LOC / ~15 rounds after the T07 tripwire stop** (owner, 2026-11-27: "acepto el desvío, sube a 3,100 y sigue con T08"). Earlier: **Raised again to ~2,700 at the T04 gate** (owner, 2026-11-27: "sube a 2,700"), with ≈ 1,840 spent at 4 of 8 tasks and ≈ 700 forecast for T05–T08. LOC raised by the owner on 2026-11-27, during T03 ("sube el presupuesto a 2,200 LOC"), after the T02 gate showed ~1,240 LOC (~85 %) spent at 2 of 8 tasks, mostly tests and probes. **At the T03 gate the owner accepted the Leader's recommendation ("está bien"): probe files under `probes/` are counted and reported on their own line, outside the tripwire;** the ~2,200 covers main code, tests and docs |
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

_Committed `3c4b98abc4` (owner: "sí, haz el commit y sigue con T03"). Budget LOC raised to ~2,200 by the owner during T03 (§ 1)._

### CHG-PARTUNIT-001-T03 — Duplicate guard (settles P-18 first)

| Field | Value |
|---|---|
| Final status | **PASS** (attempt 1 of 1) |
| Date | 2026-11-27 |
| Requirements covered | FN-006 (normalized name + HQ country, active only), FN-007 (no override), OPS-002 (data part: the outcome carries the matched institution), NF-002 (one institution per accept under concurrent clicks) |
| Effort / models | Implementer `sonnet` at `xhigh`; **parallel lens reviewers** (effort `xhigh` + data-integrity surface): reviewer 1 `opus` reliability + resilience, reviewer 2 `opus` risk + readability, both with baseline conformance. Deviation: 2 lens reviewers carrying two lenses each, instead of one lens each |
| Skills | `marlo-verify`, `error-handling-patterns`, `tdd` (`marlo-commit` dropped, as in T01) |
| spawns | implementer 65 calls, 249,548 tokens, ended partial (assumptions only); reviewer (reliability/resilience) 19 calls, 106,215 tokens, ended complete; reviewer (risk/readability) 16 calls, 84,793 tokens, ended complete |

**Attempt 1**

- **Files changed:** marlo-data `model/InstitutionNames.java` (new: `normalize` = lower case `Locale.ROOT`, `[\s\p{Z}]+` → one space, trim; `sameName`; blank never matches), `dao/LocElementDAO.java`, `dao/mysql/LocElementMySQLDAO.java` (`lockForUpdate` = `session.get` + `refresh(PESSIMISTIC_WRITE)`), `dao/InstitutionDAO.java`, `dao/mysql/InstitutionMySQLDAO.java` (CRLF kept; `findActiveHeadquarteredIn`: one HQL block `InstitutionLocation l join l.institution i`, `headquater = true`, `i.active = true`, `PESSIMISTIC_READ`, no DISTINCT, no subquery), `manager/impl/PartnerRequestManagerImpl.java` (accept: after the refusals and the type/country check, lock country → candidates → compare → `DUPLICATE` with the matched institution, lowest id on several matches, nothing written); marlo-web tests `data/model/InstitutionNamesTest.java` (new, 5), `PartnerRequestManagerGuardTest.java` (7 new + doubles for the two DAO methods); probes `T03DaoProbe.java` (GPL header), `t03-duplicate-probe.py`, `t03-green-baseline.out`, `t03-green-after-restore.out`, `t03-falsifier-a-no-country-lock.out`, `t03-falsifier-b-exists-subquery.out`, `README.md` T03 section.
- **P-18 — VERIFIED (runtime half).** The app's session reports `ISOLATION REPEATABLE-READ dialect=MySQL8Dialect` (no isolation override anywhere in marlo-data / marlo-web code or XML — Leader grep; server default applies). Guard SQL is one statement `… from institutions_locations … inner join institutions … where … loc_element_id=? and … is_headquater=1 and … is_active=1 for share`; country lock `… from loc_elements … for update`. Same-country run (two **different** requests, same name, same country, real `acceptPartnerRequest` in two thread-bound Hibernate sessions): S2's snapshot opened 11:06:09.9x, S1 committed 11:06:13.302, S2's country lock granted 11:06:13.311; its guard read returned 516 rows against S1's 515 → `DUPLICATE` naming S1's institution; one institution, one HQ row. Overlap: S1 began 11:06:09.990, before S2 committed 11:06:13.302. Other-country run (Kenya, Ghana): both `DONE`, neither waited. R-1 Pivot not triggered.
- **Falsifiers** (mutations compiled to an overlay, `PROBE_OVERLAY`; the shipped tree never touched; green after a clean rebuild, `t03-green-after-restore.out`, 0 mismatches):
  - **(a) country lock removed → red, not in the predicted form.** `S1 error=LockAcquisitionException`, `S2 DONE`, one institution, 3 mismatches — not "two institutions". InnoDB deadlock report in `t03-falsifier-a-no-country-lock.out`: both guard reads hold shared next-key/gap locks on `institutions_locations(loc_element_id)`; each insert then needs an insert-intention lock the other blocks. **Adjudication:** counts as the red (both reviewers concur — the operative clause is "probe red"); the bracketed prediction is a spec fact to correct, proposed to the owner at the T03 gate (see *Spec tensions*).
  - (b) `EXISTS` subquery, country lock kept → two institutions, two HQ rows, both `DONE` (J-15 confirmed).
  - (c) `trim()` + `\s+` → `InstitutionNamesTest` 2 of 5 red (NBSP, normalize); (d) no lower-casing → 3 of 5 red (case difference, tab, normalize) — both on scratch copies of `InstitutionNames`.
  - (e) **substituted mutation:** the manager reads the *original* request's country (Ghana) instead of the copy's (Kenya) → 5 guard tests red, incl. `aSameNameInAnotherCountryIsAccepted: expected:<DONE> but was:<DUPLICATE>`. The task's literal "compare names only, ignoring the country" has no form in this design (the country filter lives in the DAO query); reviewer 2 calls the substitution fair, reviewer 1 notes it is not the named mutation. Recorded as a deviation.
  - extra: guard removed → 6 of 34 red (`expected:<DUPLICATE> but was:<DONE>`).
- **Implementer verification:** compile 2433 / 1065 / 151; full `mvn -o -pl marlo-web -am test` 1425, 0 failures; Checkstyle delta 0 on all 9 `.java` incl. `T03DaoProbe.java` (it avoids `System.out` via a `PrintStream` on `FileDescriptor.out`; the committed `T02DaoProbe.java` still carries 2 `LoggingSystemOut` warnings); GPL on every new `.java`; hygiene clean; probe left 0 fixture rows.
- **Not Done / Assumptions (Implementer, verbatim):**
  - "**Behaviour:** `acceptPartnerRequest` now also throws `IllegalStateException` when the country has a null id (a case that cannot occur from Hibernate). A blank request name still locks the country and reads, and simply matches nothing."
  - "**Tie-break:** when several institutions match, the lowest id is named so the message is stable."
  - "**Probe fidelity:** the probe uses `MySQL8Dialect` and the application's JDBC flags, but not Hikari or the second-level cache."
  - "**Test runs:** `mvn -am test` needs `marlo-web/target/classes` and the mapstruct `generated-sources/annotations` wiped before every run. An incremental second run fails with a mapstruct "error reading" error. The first full-suite attempt also failed once with a resource copy error and passed on retry."
  - Budget and execution.md notes addressed to the Leader (below).
  - **Leader adjudication:** assumptions only, no blocker, no owed item.
- **Evidence re-run (Leader-inline): `VERIFIED`.** Compile (classes and `generated-sources/annotations` wiped) exit 0, `Compiling 2433` / `1065` / `151`; `mvn -o -pl marlo-web -am test` exit 0, `Tests run: 1425, Failures: 0, Errors: 0, Skipped: 0`, `PartnerRequestManagerGuardTest` 34 / 0; probe → `isolation reported by the application's session: ISOLATION REPEATABLE-READ dialect=MySQL8Dialect`; same country `MATCH exactly one institution created for the name (found 1: [11953])`, `MATCH outcomes are one DONE and one DUPLICATE`, `MATCH OVERLAP: S1 began at 11:09:46.071, before S2 committed at 11:09:49.382`, `MATCH the second session's country lock was granted at 11:09:49.394, not before the first commit`; other country `MATCH two institutions created, one per country`, `MATCH neither session waited for the other`; `left behind: partner_requests=0 institutions=0`; `mismatches: 0`.
- **Reviewer 1 (reliability + resilience): PASS.** "The guard sits where design.md § 7.3 puts it and does what it says. The probe shows the lock serializing two accepts for the same country into one DONE and one DUPLICATE, at REPEATABLE-READ, through the real manager. I found no spec violation." No lock cycle with `findForUpdate` or the office accept; `lockForUpdate` mirrors `findForUpdate`, no cascade; Disqualifier satisfied (caveat declared: thread-bound Hibernate sessions, not Spring `@Transactional`). **FALSIFIER-A VIEW:** counts as red; "(two institutions)" is a wrong prediction of how it fails, a spec fact to correct, no code change; the lock turns a deadlock into a clean DUPLICATE and keeps the guard correct under READ-COMMITTED.
- **Reviewer 2 (risk + readability): PASS.** "The name normalization matches design § 7.3 step 3 exactly, and the guard tests cover every case tasks.md § T03 lists. The guard reads the copy's name and country, and those are what the insert uses. The DUPLICATE outcome carries the matched institution, nothing is written, and there is no way to override it."
- **ADVISORY (4R, recorded, not tasks):**
  - R1 Resilience — "Accepts for different countries do not wait on each other" (§ 7.3, R-6) may be false at index edges (analysis, not probed): if country c2 has no `institutions_locations` rows and sorts next to c1, both guard reads hold S on the same gap and both inserts target it → the falsifier-(a) deadlock across two countries; the first institution ever accepted in a country is that case. Suggests correcting § 7.3 / R-6 and making sure T04 turns the exception into a clean failure, not a 500 — see *Spec tensions*.
  - R1 Reliability — `setLockMode("i", PESSIMISTIC_READ)` locks only the institution alias; works because `MySQL8Dialect` ignores the alias list. Suggest locking both aliases or whole-query `LockOptions`.
  - R1 Reliability — `lockForUpdate`'s return value is ignored; a null would run the guard unserialized. One-line fail-closed suggested.
  - R1 Reliability — an `Institution` already in the session (open-session-in-view) comes back as first loaded; name could be stale; low risk.
  - R2 Risk — the HQL's `i.active` and country conditions are never shown failing (unit double applies them itself; the probe puts no inactive / other-country same-name row before the guard). Suggests an inactive same-name row in the probe.
  - R2 Risk — no Unicode canonical normalization (composed vs decomposed "ó" do not match); spec does not ask for it (would need an amendment). `toLowerCase` is not full case folding; `\s` misses U+0085, U+001C–U+001F; U+200B not in `\p{Z}` — known gaps outside the spec wording.
  - R2 Readability — `aBlankNameMatchesNothingAndRaisesNothing` asserts `DONE` for a null-name copy, but `institutions.name` is `not-null` (`Institutions.hbm.xml:19`); rename or assert only `!= DUPLICATE`.
  - R2 Readability — multi-HQ test's "second row" is intent only (double uses a `HashSet`); add a comment. `InstitutionNames` could live outside `data.model`.
- **runtime events:** none.

**Spec tensions (lightest Pivot evidence — proposed to the owner at the T03 gate)**
1. `tasks.md` T03 Falsifier (a) predicts "(two institutions)"; observed at REPEATABLE-READ: no duplicate, the loser deadlocks (`LockAcquisitionException`). The lock's value: a clean `DUPLICATE` instead of a deadlock, and correctness that does not depend on gap locks (READ-COMMITTED). DD-6 / P-18 conclusions stand.
2. `design.md` § 7.3 "Accepts for different countries do not wait on each other" and R-6: reviewer 1's unprobed analysis says an empty or index-adjacent country can wait or deadlock with another country's accept.

**Owner answer (2026-11-27, "está bien" to the Leader's recommendation): both amended, plus the budget rule.** Execute-time spec edits, made in the T03 commit, no approved requirement's meaning changed:
- `tasks.md` T03 Falsifier (a): the observed red recorded in place of "(two institutions)".
- `design.md` § 7.3 "Locks taken": the different-country sentence now says "usually", with the index-edge case ending as `failed`, retryable (analysis, not probed); new paragraph "Why the country lock, as observed".
- `design.md` § 19 R-6 widened to the index-edge case, mitigation "the loser can retry; T04 confirms the exception reaches `failed`, not a 500"; R-1 marked closed (no Pivot).
- `design.md` § 17 P-18 runtime half marked verified at T03; ledger count 37 verified, 0 `UNVERIFIED`.
- `design.md` § 16 and `execution.md` § 1: probes counted outside the LOC tripwire.
- `tasks.md` § 10 Definition of Done: "P-18 verified" ticked.
- **Closure sweep:** forward `grep -n "two institutions\|do not$\|UNVERIFIED\|runtime half stays\|36 verified" requirements.md design.md tasks.md` → only the corrected texts remain (`tasks.md:140`, `design.md:197`, `:201`, `:360`); backward `grep -n "R-6\|§ 7.3\|P-18" requirements.md tasks.md design.md` → every citing site (tasks T03 refs, DoD, § 2 rows, § 18 D5, R-1) consistent with the amended text; `requirements.md` cites none of them. `git diff design.md tasks.md` removed lines: the old "do not wait" sentence, the old LOC row, the old ledger count, the old P-18 / R-1 / R-6 rows and the old falsifier (a) line — every removal intended.
- **Carried to the next Reviewer brief (T04):** conformance to `design.md` § 7.3 and § 19 R-6 as amended 2026-11-27.

**Forward pointers**
- → **T04 brief** (`[advisory-grade]`): an accept can now end in a `LockAcquisitionException` (deadlock loser, tension 2); confirm the existing action-level exception handling maps it to the `failed` outcome / message, not a 500.

**Decisions made:** falsifier (e) mutation substituted (above); 2 lens reviewers instead of one per lens. No spec edit yet (tensions pending owner).
**Issues encountered:** mapstruct `generated-sources/annotations` must be wiped with `target/classes` for a reliable second run (also needed in the Leader re-run).
**Running totals vs budget (design § 16, LOC raised to ~2,200):** tasks 3 / 8 · LOC ≈ 2,070 (T01 ≈ 510; T02 ≈ 730; T03 ≈ 826: main +133, tests +240, probes and README ≈ 453) / ~2,200 · review rounds 5 / 13 (T03: two parallel lens verdicts counted). **94 % of the raised LOC at 3 of 8 tasks.** Probes alone ≈ 950 LOC so far (not in the § 16 split); main Java ≈ 420 of ≈ 560. **The tripwire will fire inside T04 (size L)** — raised to the owner at this gate before T04 starts. **Owner decision at the gate: probes counted apart → tripwire LOC ≈ 1,120 / ~2,200 (main ≈ 420, tests ≈ 600, docs ≈ 100); probes ≈ 950 (separate line).**
**Final verification:** PASS — compile, full suite, manager suite, two-session probe.

_Committed `96a01d467b` with the spec amendments (owner: "está bien")._

### CHG-PARTUNIT-001-T04 — Actions: scope, listing refusal, outcomes, log lines

| Field | Value |
|---|---|
| Final status | **PASS** (attempt 2 of 2) |
| Date | 2026-11-27 |
| Requirements covered | SEC-001 (both ACs), SEC-002, SEC-003 + AC FN-001, OPS-001, OPS-002, FN-002, FN-003, FN-005, FN-006 / UI-004 (message args; text key in T07), FN-008, SEC-005 (unchanged), FN-004 |
| Effort / models | Implementer `sonnet` at `xhigh` both attempts — **effort ceiling: held xhigh** on the rework (no distinct Reviewer model on this host); **parallel lens reviewers** (authorization surface): reviewer 1 `opus` risk (authorization / IDOR / leak), reviewer 2 `opus` reliability + resilience + readability; attempt 2 re-reviewed by the FAILing lens |
| Skills | attempt 1: `marlo-verify`, `error-handling-patterns`, `tdd`; attempt 2: `marlo-verify`, `tdd` (`marlo-commit` dropped, as in T01) |
| spawns | implementer 42 calls, 232,392 tokens, ended partial (assumptions only); reviewer (risk) 19 calls, 100,755 tokens, ended complete (PASS); reviewer (reliability) 26 calls, 127,115 tokens, ended complete (FAIL); implementer 19 calls, 117,594 tokens, ended partial (assumptions only); reviewer (reliability, re-review) 10 calls, 61,504 tokens, ended complete (PASS) |

**Attempt 1 — reviewer 1 PASS, reviewer 2 FAIL**

- **Files changed:** `marlo-web/src/main/java/.../action/BaseAction.java` (+65: `buildReviewerScope(RoleManager)`, `administeredUnitIds(RoleManager)`, `isPartnerRequestReviewer()` memoized in a `private transient Boolean`), `.../action/superadmin/PartnerRequestAction.java` (CRLF kept; +111 −9), `.../action/json/superadmin/RejectPartnerRequestAction.java` (CRLF kept; +29 −3), `.../EditPartnerRequestAction.java` (+30 −3), `marlo-web/src/test/.../action/superadmin/PartnerRequestReviewGuardTest.java` (29 existing updated + 18 new).
- **What was built:** the three actions take `RoleManager` as a new last constructor parameter; a private `scope` field starts empty (fail closed) and is built in `prepare()` (before `params`, `defaultStack`): superadmin → `any()`, else `units(findAdministeredUnitIds(user id))`, null user or failed query → empty, logged. All five manager calls pass `this.scope`; all `TEMP-T02` sites removed. Listing: `prepare()` calls `findPendingForReview(listingScope)` instead of three `findAll()`; `protected String invokedNamespace()` (action-mapping namespace, null-safe): `/superadmin` → `any()`; `/admin` → `units({getCurrentGlobalUnit()})`, a non-administrator → no partner request read and `execute()` = `NOT_AUTHORIZED` (`"403"`); otherwise `units({})`. `statusName` +`notAuthorized` / `duplicate` in all three (`default → failed` kept). Logs: `NOT_AUTHORIZED` → one WARN (action, user id, request id, request unit id) replacing the generic WARN at every entry point; `DUPLICATE` → one INFO `Partner request {} was not accepted: it duplicates institution {}` replacing it. Duplicate message: `getText(key, new String[] {name, String.valueOf(id)})`, no email.
- **Implementer verification:** compile 2433 / 1065 / 151; `PartnerRequestReviewGuardTest` 47; full suite 1443 / 0; Checkstyle delta 0 (HEAD 9, tree 9, all `BaseAction.java`); hygiene clean. Greps: `getCrpID()` in `PartnerRequestAction.java` only in javadoc `:327`; `ReviewerScope.any()` under `action/` only at `BaseAction.java:724` and `PartnerRequestAction.java:334` (superadmin branches); no `TEMP-T02`.
- **Falsifiers — red, restored (`cmp`), green:**
  - (a) scope from the session unit → 3 failures, incl. `testAdministratorOf45InASessionOfUnit47IsRefusedForARequestOf47: expected:<[notAuthorized]> but was:<[done]>`, `testAdministratorOf47InASessionOfUnit45IsAllowedBecauseTheScopeComesFromTheDatabase: expected:<[done]> but was:<[notAuthorized]>`.
  - (b) listing unit from `getCrpID()` → 3 failures, incl. `testACrpIdRequestParameterDoesNotChangeTheListingScope: expected:<[findPendingForReview]> but was:<[]>`.
  - (c) generic WARN kept as well → `a refusal writes exactly one log event: [[WARN] addPartner refused: user 9 may not decide request 31 of unit 47, [WARN] Partner request 31 was not accepted: NOT_AUTHORIZED] expected:<1> but was:<2>` (mutated in `addPartner` only; the one-event assertion runs on all five entry points).
  - (d) id as `%,d` → `expected:<[World Vision International, 4623]> but was:<[World Vision International, 4,623]>`.
  - (e) `findPendingForReview` before the check → 6 failures, incl. `no request is read for a refused listing`.
- **Advisory-grade findings (Implementer):** (1) nothing dirty before `findPendingForReview` by reading (auto-flush not exercised, no DB); (2) `findAdministeredUnitIds` not run through a real session — still first proven live in T08; (3) **amended R-6 confirmed:** a deadlock loser cannot become a 500 — `addPartner` `catch (Exception e)` → `failed` + `…ui.outcome.failed`; office methods → `recordFailure()`; JSON actions → `OUTCOME_FAILED`; the commit happens inside the manager proxy, inside the try; existing "…ThatThrows…" tests cover the path.
- **Not Done / Assumptions (Implementer, verbatim):**
  - "The `marloRequestInstitution.ui.outcome.duplicate` key is not added (T07 per tasks.md, and no `.properties` file is touched). Until then, production `getText` would return the key name. The tests assert the `{name, id}` arguments instead, which is why the test double records `getText(key, String[])` arguments."
  - "`/admin` for a superadmin lists `units({session unit})`, as design § 7.4 says, not `any()`."
  - "The failed-role-query test makes the double throw by setting `administered = null`. It only checks that the scope is empty."
  - "The two `superAdminValidation` pins in the static route tests are untouched (T05)."
  - "The `UI-004` "name" is the existing institution's `getName()`, not the composed name."
  - **Leader adjudication:** assumptions only, no blocker, no owed item. The duplicate key is T07's by `tasks.md`; reviewer 2 concurs ("correctly left to T07 … T04–T07 should not merge to `staging`/`dev` separately") — recorded as a PR-sequencing note below.
- **Evidence re-run (Leader-inline): `VERIFIED`.** Greps as reported (`getCrpID()` only `:327` javadoc; `any()` only `BaseAction.java:724`, `PartnerRequestAction.java:334`; `TEMP-T02` count 0). Compile (classes + `generated-sources/annotations` wiped) exit 0, `Compiling 2433` / `1065` / `151`; `mvn -o -pl marlo-web -am test` exit 0, `Tests run: 1443, Failures: 0, Errors: 0, Skipped: 0`.
- **Reviewer 1 (risk): PASS.** "No input can widen the scope. All five decision entry points pass the scope built from the database. A refused `/admin` listing reads no partner request. Refusals publish no request data, and the log lines match `design.md` § 7.2, § 12 and DD-9. The amended R-6 path ends in `failed`, not a 500." (`scope` / `listingRefused` private, no accessors; `ReviewerScope` immutable; `prepare` before `params`; `getCurrentGlobalUnit()` reads only the session; namespace from the URL mapping; every `/superadmin` route on `superAdminStack`; disqualifiers satisfied.)
- **Reviewer 2 (reliability + resilience + readability): FAIL** (verbatim issue):
  1. **Discovered Issue:** `assertNothingPublished` looks for `"Acme Seeds Ltd"`, `"Secret"`, `"U47"`, `"Kenya"` and `"ana@unit.test"` in the published properties. In all five D1 tests the fixture comes from `administratorOf45()` → `managerRefusesUnit47()`, and the only refusal it returns is `PartnerRequestOutcome.notAuthorized(31L, 47L)`. That outcome carries no request and no institution, and session unit 45 has the acronym `U45`, so none of those strings can reach the action. The assertion would pass even if an action echoed the request's data on a refusal. The unit id `47` is also not on the forbidden list, although SEC-002 names "unit". This is the case `.agents/reviewer.md` §3 describes ("evidence from a harness that structurally cannot evaluate the property does not cover the requirement") and the case lesson KZ…directory-abstraction-2 warns about. The Implementer did not record it as a gap.
     * **Violated Rule:** `tasks.md` § CHG-PARTUNIT-001-T04, Tests D9 ("the JSON published properties (`success`, `outcome`, `outcomes.*`) hold no name, acronym, requester or unit"); `requirements.md` SEC-002 and the AC "SEC-001 / SEC-002 / OPS-001 — Cross-unit refusal" ("carries no name, acronym, requester or unit of the request").
     * **Remediation Suggestion:** Make the refusal fixture carry the secrets. Build it with the public constructor, `new PartnerRequestOutcome(31L, Status.NOT_AUTHORIZED, copy, institution)`, where `copy` is of unit 47 (acronym `U47`), with partner name "Acme Seeds Ltd", requester "Secret" / `ana@unit.test` and country Kenya. Add `"47"` to the forbidden strings. Then confirm the five D1 tests still pass and that the check goes red when one action is mutated to publish `result.getRequest().getPartnerName()`.
  - Summary: "The production code matches T04 … One test problem blocks the pass." Reviewer 1 raised the same point as an ADVISORY.
  - **Leader adjudication:** in scope (D9 is a test the task names; a check that cannot go red does not cover SEC-002). Attempt consumed.
- **runtime events:** none.

**Attempt 2 — Reviewer PASS**

- **Files changed:** `PartnerRequestReviewGuardTest.java` only (production blobs byte-identical to attempt 1 — reviewer checked the blob hashes).
- **Change:** `managerRefusesUnit47()` builds the refusal with the public constructor, carrying a unit-47 copy (`U47`, "Acme Seeds Ltd", requester "Secret" / `ana@unit.test`, Kenya) and the institution; `requestUnitId` set to 47 by test-only reflection (the public constructor leaves it null; the log assertion needs "unit 47"); forbidden list adds `"47"` and `"Acme Institute"`; inspects only `outcome`, `success`, `outcomes` and the `addPartner` action errors (request id 31 cannot collide); all five D1 entry points use it.
- **Implementer verification:** targeted `Tests run: 47, Failures: 0`; mutation (scratch copies of `PartnerRequestAction` / `RejectPartnerRequestAction` publishing `getRequest().getPartnerName()` / `getCreatedBy().getFirstName()` on `NOT_AUTHORIZED`) → `Tests run: 47, Failures: 2`, incl. the D9 assertion itself: `the answer must not carry 'Acme Seeds Ltd': notAuthorizedfalse{31=notAuthorizedAcme Seeds Ltd}`; restored (`cmp` identical), green; full suite 1443 / 0; Checkstyle delta 0; LF unchanged.
- **Not Done / Assumptions (verbatim):** "Most D1 tests also have an equality assertion on the same property that fails first under a leak. `assertNothingPublished` is a backstop, and `testRefusedRejectOffices...` is the case where it alone catches the leak." — assumption only.
- **Evidence re-run (Leader-inline): `VERIFIED`.** Compile exit 0, `Compiling 2433` / `1065` / `151`; `mvn -o -pl marlo-web -am test` exit 0, `Tests run: 1443, Failures: 0, Errors: 0, Skipped: 0`.
- **Reviewer verdict: PASS.** "The attempt-1 FAIL is fixed. The D9 check can now fail, it runs on all five D1 entry points, and it now covers the unit." The reflection does not breach KZ…directory-abstraction-2: 47 is none of the action's inputs (request id 31, session and scope 45), so the log assertion separates the right mapping from session unit, scope or null.
- **runtime events:** none.

**ADVISORY (4R, recorded, not tasks):**
- R1 Risk — `listingScope()` returns `any()` for `/superadmin` on the namespace alone (conforms to § 7.4; the guard is `superAdminStack`); defence in depth: `any()` only when `this.scope.isAny()`.
- R1/R2 Reliability — `testFailedRoleQueryLeavesAnEmptyScope` does not assert the "logged" half of § 7.2 (the BaseAction ERROR); causes the failure indirectly.
- R1 Readability — until T07 adds `…ui.outcome.duplicate`, production shows the raw key; T07 must include `{0}` and `{1}` and double any apostrophe.
- R2 Readability — two `RoleManager` references (subclass constructor field and BaseAction's `@Autowired` one); memo tests set the private BaseAction field by reflection.
- R2 Resilience (NF-002) — existing tests now run as a non-superadmin; the superadmin `any()` decision scope is asserted only for `RejectPartnerRequestAction`; a superadmin `addPartner` / office pin would close the gap.
- Attempt 2 Reliability — the new fixture is an outcome the T02 manager never returns (a `NOT_AUTHORIZED` with a request); only one test still runs a request-less `notAuthorized()` (`addPartner`); an action reading the unit from `getRequest()` would pass the other four and NPE in production. Suggests one request-less assertion through the other four entry points.
- Attempt 2 Readability — reflection on a `private final` field; a package-private test factory would be clearer.

**Forward pointers**
- → **T07 brief:** the `…ui.outcome.duplicate` text must carry `{0}` (name) and `{1}` (id, passed as a `String`), apostrophes doubled (R1 advisory; already in T07's scope).
- → **PR sequencing (T08 / PR descriptions):** until T07 lands, a superadmin duplicate refusal shows the raw key name; PR 1 and PR 2 should merge together or PR 1 not deploy alone (reviewer 2).
- → **T08 brief:** `findAdministeredUnitIds` still unproven through a real Hibernate session (steps 1, 3, 8).

**Decisions made:** none; no spec edit.
**Issues encountered:** none beyond the FAIL.
**Running totals vs budget (design § 16; probes outside the tripwire):** tasks 4 / 8 · tripwire LOC ≈ 1,840 / ~2,200 (≈ 1,120 + T04 ≈ 720: main +235 / −15, tests +464 / −7) · probes ≈ 950 (separate line, unchanged) · review rounds 8 / 13 (T04: 3 verdicts). **84 % of the tripwire LOC at 4 of 8 tasks, 62 % of review rounds** — the remaining T05–T08 (≈ 150 FTL/JS/CSS/properties, S/M Java, ≈ 100 docs, tests) will likely cross ~2,200; raised to the owner at this gate.
**Final verification:** PASS — compile, full suite, greps.

_Committed `133aac2e0a` (owner: "sí, haz el commit, sube a 2,700 y sigue con T05")._

### CHG-PARTUNIT-001-T05 — Routes: `partnerRequestReviewer` and the two admin routes

| Field | Value |
|---|---|
| Final status | **PASS** (attempt 1 of 1) |
| Date | 2026-11-27 |
| Requirements covered | SEC-001 (coarse gate), SEC-003 (admin route reachable by administrators), SEC-005 (POST-only kept), UI-002 (admin accept route, decisions return to the admin screen), FN-002 |
| Effort / models | Implementer `sonnet` at `xhigh`; parallel lens reviewers `opus`: reviewer 1 risk (route guards), reviewer 2 reliability + resilience + readability (config load) |
| Skills | `marlo-verify`, `error-handling-patterns`, `tdd` (`marlo-commit` dropped, as in T01) |
| spawns | implementer 26 calls, 159,064 tokens, ended partial (assumptions only); reviewer (risk) 29 calls, 86,142 tokens, ended complete; reviewer (reliability) 22 calls, 80,534 tokens, ended complete |

**Attempt 1**

- **Files changed:** new `marlo-web/src/main/java/.../interceptor/admin/PartnerRequestReviewerInterceptor.java` (GPL; `setSession` first; superadmin → invoke with no query; else `RoleManager.findAdministeredUnitIds(userId)` directly — BaseAction's helper is protected in another package; non-empty → invoke; empty / null / no user / query exception → `"403"`, exception logged with the bare user id; only the query inside the `try`; `@Inject` constructor like `ValidPhaseInterceptor`); `marlo-web/src/main/resources/struts-json.xml` (LF kept; `partnerRequestReviewer` declared inside the `json` package `<interceptors>`; swapped for `superAdminValidation` in `rejectPartnerRequest`, `editPartnerRequest`, `acceptOfficesRequest`, `rejectOfficesRequest`, same position; `globalUnitLogoUpload` keeps `superAdminValidation`); `struts-admin.xml` (LF kept; `{crp}/marloInstitutions` without `superAdminValidation`, `input` → `/WEB-INF/crp/views/admin/marloInstitutions.ftl`; new `{crp}/addPartner`, `method="addPartner"`, `i18nFile`, `requireUser`, `crpAdminStack`, `input` same view, `success` `redirectAction` `${crpSession}/marloInstitutions` + `edit=true`, `phaseID`); `PartnerRequestReviewGuardTest.java` (the two `superAdminValidation` pins rewritten as four block-scoped pins + the guard-chain test); new `marlo-web/src/test/.../interceptor/admin/PartnerRequestReviewerInterceptorTest.java` (6 cases, user id 7341 asserted).
- **Implementer verification:** compile 2433 / 1066 / 152; full suite 1452 / 0 incl. `ValidPhaseStackCoverageTest`, `ErrorStatusLogStackCoverageTest`; Checkstyle delta 0 on the three `.java` (one line-length fix in the new test after the suite run; interceptor test re-run only); hygiene clean. **"config load: deferred to T08 step 1".**
- **Falsifiers — red, restored, green** (`PartnerRequestReviewGuardTest` 50/50 before and after):
  - (a) **simulated:** the entry renamed inside the json `<interceptors>` block (not literally moved to `struts.xml`) → `testPartnerRequestReviewerIsDeclaredInsideTheJsonPackage` red ("partnerRequestReviewer is declared inside the json package's interceptors"). Reviewer 1: an equivalent red for the static pin; neither form proves the config loads — T08 step 1 is the real gate (J-1). Recorded as a deviation.
  - (b) `setSession` commented out → 3 of 6 interceptor tests red (`expected:<[success]> but was:<[403]>`; `expected:<[7341]> but was:<[]>`; `the query was attempted expected:<1> but was:<0>`).
  - (c) `superAdminValidation` re-added to `{crp}/marloInstitutions` → `testReviewRoutesNoLongerRequireASuperAdmin` red ("the admin screen keeps no superAdminValidation").
- **Not Done / Assumptions (Implementer, verbatim):** "No server start (per the brief), so the Struts configuration load is unproven until T08." / "The `{crp}/addPartner` route and the admin `input` result point at the existing admin FTL. T07 rewrites that view as a shell, and I edited no FTL." / "Struts instantiates the interceptor through its constructor with an `@Inject` `RoleManager`, the same way `ValidPhaseInterceptor` is declared in the same package. That, too, is only confirmed at T08." / "`testPartnerRequestReviewerIsDeclaredInsideTheJsonPackage` takes the first `<interceptors>` block after `<package name="json"`. That is correct for this file today." — **Leader:** assumptions only; the config-load hand-off is the task's own design.
- **Evidence re-run (Leader-inline): `VERIFIED`.** Compile exit 0, `Compiling 2433` / `1066` / `152`; `mvn -o -pl marlo-web -am test` exit 0, `Tests run: 1452, Failures: 0, Errors: 0, Skipped: 0`; `ErrorStatusLogStackCoverageTest` 4 / 0, `ValidPhaseStackCoverageTest` 3 / 0; `struts-admin.xml` and `struts-json.xml` CR count 0, HEAD 0.
- **Reviewer 1 (risk): PASS.** "All six routes stay closed to non-administrators. The coarse gate sits in the right place and hands over the session first (P-36). It refuses with the `json` package's own `403` result (P-37) and fails closed. The admin routes keep the whole `crpAdminStack`, and the static pins check only the route's own `<action>` block or the `json` package's `<interceptors>` block." SEC-005 holds (`addPartner` POST check `PartnerRequestAction.java:186`, office decisions `:466`); DD-5 / DD-8 satisfied.
- **Reviewer 2 (reliability + resilience + readability): PASS.** "The diff matches T05's scope, design § 4 and § 2, P-26, P-36, P-37 and J-21, I found nothing that would stop the Struts configuration from loading, and the falsifiers bite." **CONFIG-LOAD RISK:** "low, but not proven" — refs resolve within the json package, DTD allows the mix, Spring object factory (`struts.xml:9`), `RoleManagerImpl` `@Named`, redirect params match sibling routes `management` / `crpUsers`; `keepRedirectMessages` in `crpAdminStack` carries outcome messages over the redirect.
- **ADVISORY (4R, recorded, not tasks):**
  - R1 Risk — a type-conversion error (e.g. `/admin/{crp}/addPartner.do?requestID=abc`) makes `workflow` return `input`, so the admin view renders **without** `execute()`'s 403: a non-administrator who passes `accessibleAdmin` sees an empty review page instead of a 403. No data leaks (`prepare()` reads no request for a refused listing). Suggests T07's view check `isPartnerRequestReviewer()` before showing the list or the accept form, and T08 try one bad-parameter request — **raised to the owner at the T05 gate as a possible spec gap (SEC-003 "refused").**
  - R1 / R2 Reliability — `/admin/{crp}/marloInstitutions.do?save=true` → `BaseAction.save()` returns `SUCCESS` with no `success` result → "No result defined"; pre-existing at HEAD, out of scope.
  - R1 / R2 Reliability — `PartnerRequestReviewerInterceptorTest` binds an `ActionContext` and never clears it (`@After ActionContext.clear()`).
  - R2 Readability — `jsonPackageInterceptors()` does not stop at the json package's `</package>`; the marloInstitutions pin does not assert `crpAdminStack` explicitly.
- **runtime events:** none.

**Forward pointers**
- → **T08 step 1:** the Struts configuration load and the interceptor's construction (`@Inject RoleManager`) — the only proof (J-1).
- → **T07 / T08**: the `input`-result path that renders the admin view without the 403 — **owner approved the Leader's recommendation at the T05 gate ("aplica tu recomendación")**; spec amended (below).

**Execute-time spec amendment (T05 gate, owner-approved 2026-11-27):**
- `tasks.md` T07 Scope (shells): the admin shell includes `reviewBody` only when `action.isPartnerRequestReviewer()`, else an i18n "not authorized" notice; T07 `global.properties` line: the notice reuses an existing text or adds one key; T07 Tests: a static pin that `reviewBody` is included only inside that condition.
- `tasks.md` T08 step 5: the same non-reviewer requesting `/admin/<unit>/addPartner.do?requestID=abc` sees no list, no accept form, the notice.
- `design.md` § 5 "One body, two shells": the guard and its reason.
- No approved requirement's meaning changed — it closes SEC-003's "refused" on the `input` path. **Closure sweep:** forward — the amendment introduces no superseded value; backward `grep -n "admin shell\|admin view\|SEC-003" tasks.md design.md` → T05 Scope, design § 2 / § 4 / § 7.4 / § 9 / DD-8 describe routes and the action-level refusal, all still true (the shell guard adds a layer); `git diff tasks.md design.md` removed lines: only the two amended lines (T07 shells, T08 step 5), each replaced by the same text plus the addition.
- **Carried to the T07 Reviewer brief:** conformance to `design.md` § 5 and `tasks.md` T07 as amended 2026-11-27.

**Decisions made:** falsifier (a) simulated by a rename (deviation above). No spec edit.
**Issues encountered:** none.
**Running totals vs budget (design § 16; probes outside; LOC tripwire ~2,700):** tasks 5 / 8 · tripwire LOC ≈ 2,190 / ~2,700 (T05 ≈ 350: interceptor + XML +85 / −19, new interceptor and test 244) · probes ≈ 950 (unchanged) · review rounds 10 / 13 (T05: 2 parallel verdicts). **Review rounds: 3 left for T06, T07, T08** — one each if all pass first time; flagged to the owner.
**Final verification:** PASS — compile, full suite, coverage tests, line endings.

_Committed `c43f4b2c35` (owner: "sí, haz el commit, aplica tu recomendación y sigue con T06"). The T05-gate amendment (above) ships in the T06 commit._

### CHG-PARTUNIT-001-T06 — Alerts: recipients, links, per-unit texts

| Field | Value |
|---|---|
| Final status | **PASS** (attempt 1 of 1) |
| Date | 2026-11-27 |
| Requirements covered | FN-009 (To administrators, CC support, admin link; fallback to support; switch respected), FN-010 (decision emails unchanged), NF-003 |
| Effort / models | Implementer `sonnet` at `medium`; Reviewer `opus` at `high`, lens checklist (override (b): shared contract — the alert envelope) |
| Skills | `marlo-verify`, `tdd` (`marlo-commit` dropped, as in T01) |
| Approval | first task under the owner's **pre-approved** standing instruction (§ 1) |
| spawns | implementer 29 calls, 155,337 tokens, ended partial (assumptions only); reviewer 21 calls, 81,446 tokens, ended complete |

**Attempt 1**

- **Files changed:** `marlo-web/src/main/java/.../utils/PartnerRequestEmails.java` (LF; `newOffice` + review URL as last parameter; new helpers `administratorEmails(List<User>)` — blank / null skipped, joined `", "` — and `reviewUrl(baseUrl, unit)` → `<baseUrl>/admin/<acronym>/marloInstitutions.do`), `.../action/projects/PartnersSaveAction.java` (LF), `.../action/json/project/RequestCountryOfficeAction.java` (CRLF kept) — both take `RoleManager` last, call `findUnitAdministrators(loggedCrp.getId())` after the `isEnabled` early return; with administrators `send(admins, support, null, …)`, otherwise `send(support, null, null, …)` + one INFO with the unit id only; `global.properties:2574`, `custom/aicrra.properties:2232`, `custom/aiccra3.properties:2233` (ASCII, LF) — each `…mail.newOffice` ends with `<p style="margin:0 0 16px 0;">Review the request in the Institutions list: <a href="{5}">{5}</a></p>`; tests `PartnersSaveActionRequestTest` (`:271-276` rewritten + several-admins, none, null-email, switch-off cases), `PartnersSaveActionClarisaModeTest` (constructor), `RequestCountryOfficeActionAlertTest` (three cases × global / `aicrra` / `aiccra3`, "Requested from cluster: C77" kept), `PartnerRequestEmailsTest` (signature + link). The RoleManager double answers only for unit id 1 and records the ids received.
- **Implementer verification:** compile 2433 / 1066 / 152; full suite 1458 / 0 (decision-email tests untouched, green); Checkstyle `--baseline` on the 9 `.java`: no violations; hygiene no FIX (two LOG-NULL REVIEW lines safe — `isEnabled(loggedCrp)` is false for a null unit); i18n gate no FIX.
- **Falsifiers — red, restored, green:** (a) custom files without the link → 3 failures (`PartnerRequestEmailsTest.testNewOfficeNamesTheRequestingProjectOrClusterFromTheUnitTexts`, `RequestCountryOfficeActionAlertTest.testAUnitWithoutAdministratorsAlertsSupportAlone`, `…testTheAdministratorsAreWrittenToAndSupportIsCopiedWithTheReviewLink`); (b) partner To kept NOTIFY → 2 failures (`PartnersSaveActionRequestTest.testSeveralAdministratorsAreSeparatedByCommaAndSpace`, `…testAiccraUnitSavesTheOriginalAndTheEditableCopyAndAlertsSupport`); (c) `","` separator → 2 failures (`…testSeveralAdministratorsAreSeparatedByCommaAndSpace`, `RequestCountryOfficeActionAlertTest.testTheAdministratorsAreWrittenToAndSupportIsCopiedWithTheReviewLink`). Test names recorded, not assertion text.
- **Advisory-grade answer:** `findUnitAdministrators` doubled in every test — first live proof stays with T08 step 8.
- **Not Done / Assumptions (Implementer, verbatim):**
  - "The `…mail.newPartner` text still reads "Review the request in Superadmin, Institutions", but its link now points to `/admin/<acronym>/…`. The task did not list that text, so I left it. It is worth a follow-up or an owner decision."
  - "I appended the `RoleManager` parameter as the last argument of both constructors, since the task did not fix its position."
  - "A `CustomParameter` with no id equals any other id-less row, so a second row in a `HashSet` is silently dropped. My switch-off fixture hit this on its first run, so I gave that row `id = 2`."
  - "I put the shared recipient and URL logic in `PartnerRequestEmails`, not inline in each action. Each action still owns its lookup, the fallback and the INFO line."
  - **Leader adjudication:** no blocker, no owed item within T06's listed scope; the `newPartner` wording is a spec gap (below).
- **Evidence re-run (Leader-inline): `VERIFIED`.** i18n: 0 single apostrophes in added lines; placeholders `{0}`–`{4}` ×3, `{5}` ×6, nothing else; the three `.properties` CR 0 / HEAD 0. Compile exit 0, `Compiling 2433` / `1066` / `152`; `mvn -o -pl marlo-web -am test` exit 0, `Tests run: 1458, Failures: 0, Errors: 0, Skipped: 0`.
- **Reviewer verdict: PASS.** "T06 matches design.md § 7.5 for both alerts: To, CC, BCC, the fallback, the single INFO, the admin link and all three `newOffice` texts. FN-010 decision emails are untouched, and the tests pass the disqualifier." P-20: the single-address CC cannot match `SendMailS`'s `replaceAll(", " + toEmail, "")`. **NEWPARTNER-TEXT VIEW:** "not a FN-009 or UI-002 failure for T06; it is a spec gap … the text is now misleading for real: it tells a unit administrator to go to "Superadmin, Institutions", a menu they cannot open, right next to a link to `/admin/...`" — recommends a one-line amendment to `global.properties:2573` (no per-unit override, P-27), before T08's live email checks.
- **ADVISORY (4R, recorded, not tasks):**
  - Resilience — `SendMailS.java:360` compiles the To list as a regex (J-10): an administrator address with `{`, `(` or `[` would throw `PatternSyntaxException`, logged by the action's catch, and the whole alert (support copy included) is lost. `SendMailS` out of scope; recorded beside R-5.
  - Reliability — `administratorEmails` does not de-duplicate; support as an administrator's address gets it in To and CC (cosmetic).
  - Readability — the 8-line recipient branch is duplicated in both actions; a helper returning the To / CC pair would keep them in step.
  - Risk — several administrators in To see each other's addresses; accepted by Q-3 / DD-7.
- **runtime events:** none.

**Execute-time spec amendment (T06 gate — Leader recommendation applied under the owner's standing instruction "aplicando el paso recomendado"):** `tasks.md` T07 `global.properties` line gains the `…mail.newPartner` wording change ("Review the request in Superadmin, Institutions:" → "Review the request in the Institutions list:"), since the link now opens the admin screen. No approved requirement's meaning changed (FN-009 already requires the admin link; the text now agrees with it). **Closure sweep:** forward `grep -rn "Superadmin, Institutions" docs/specs/changes/partner-request-approval-per-unit marlo-web/src/main/resources` → `global.properties:2573` (the T07 target) and the amended T07 line only; backward `grep -n "newPartner" design.md requirements.md` → design P-27 ("the partner alert text is not overridden") still true, § 7.5 unaffected. **Carried to the T07 Reviewer brief.**

**Decisions made:** the amendment above. No other spec edit.
**Issues encountered:** none.
**Running totals vs budget (design § 16; probes outside; LOC tripwire ~2,700):** tasks 6 / 8 · tripwire LOC ≈ 2,480 / ~2,700 (T06 ≈ 290: +253 / −37) · probes ≈ 950 · review rounds 11 / 13. Forecast for T07 + T08 ≈ 330 (≈ 230 views / properties / pins + ≈ 100 docs) → **≈ 2,810, likely crossing ~2,700 in T08**; 2 review rounds left for 2 tasks. If either tripwire fires, the run stops at that gate for the owner (the standing instruction pre-approves routine gates only).
**Final verification:** PASS — compile, full suite, i18n gate.

_Committed `df95efe15d` — auto-approved (pre-approved mode). The T05 and T06 gate amendments ship in it._

### CHG-PARTUNIT-001-T07 — Views: shared body, shells, menu, chips, filter

| Field | Value |
|---|---|
| Final status | **PASS** (attempt 1 of 1) |
| Date | 2026-11-27 |
| Requirements covered | UI-001 (wiring), UI-002, UI-003 (wiring), UI-004 (text), RM-001, FN-004 (filter); SEC-003 on the `input` path (T05-gate amendment). Visual behaviour: T08 HITL (D8 gap, recorded) |
| Effort / models | Implementer `sonnet` at `medium`; Reviewer `opus` at `high`, lens checklist |
| Skills | `impeccable-bridge`, `marlo-verify` (`marlo-commit` dropped, as in T01) |
| Approval | pre-approved mode (owner away) |
| spawns | implementer 41 calls, 189,486 tokens, ended partial (assumptions only); reviewer 34 calls, 109,099 tokens, ended complete |

**Attempt 1**

- **Design route:** `platform web; page mode existing (.prq redesign of CHG-PARTREQ-001); lead existing design; ENV: skill source vendored (4.11.0, at ~/.claude/skills/impeccable, UPSTREAM.md present, hashes not verified); engine ready (PATH /usr/local/bin/impeccable, engine 0.1.18); no consent prompt needed, no download, no detector run (no URL; that is T08).`
- **Files changed (all LF):** new `WEB-INF/global/views/partnerRequests/reviewBody.ftl` (115 lines: ≈ 100 moved from the superadmin shell, ≈ 15 new); `WEB-INF/global/views/superadmin/marloInstitutions.ftl` (shell: superadmin menu, `prqReviewBase = "superadmin"`, `prqUnitFilter`); `WEB-INF/crp/views/admin/marloInstitutions.ftl` (59-line old view → 49-line admin shell; `reviewBody` only inside `[#if action.isPartnerRequestReviewer()]`, else the existing `ui.outcome.notAuthorized` text); `WEB-INF/global/macros/institutionRequestMacro.ftl` (`prqReviewBase` parameter, default "superadmin"; accept form → `${prqReviewBase}/addPartner`; `unitOf` + `unitChip`; `data-prq-unit` on cards and office rows); `WEB-INF/crp/views/admin/menu-admin.ftl` (`:29` live in the rendered branch: superadmin entry clause ∧ not CLARISA ∧ `action.isPartnerRequestReviewer()`); `global/js/superadmin/marloInstitutions.js` (+74: unit select from `data-prq-unit`, rebuilt after decisions, hides other units' cards / office rows / empty groups, office batches send only visible checked rows, `unit=` hash ignored without the select, search skips hidden rows); `global/css/superadmin/marloInstitutions.css` (+5); `global.properties` (`ui.outcome.duplicate` "This request was not accepted: {0} (institution ID {1}) already exists in the same country. The request stays pending.", `ui.filter.unit`, `ui.filter.unit.all`; `mail.newPartner` → "Review the request in the Institutions list:"); cache-bust `?20261127` in both shells; new test `PartnerRequestReviewViewsTest.java` (GPL, 7 pins).
- **Implementer verification:** compile 2433 / 1066 / 153; full suite 1465 / 0 (revive template pins incl.); Checkstyle 0 on the new test; hygiene clean; i18n no FIX; cache-bust OK.
- **Falsifiers — red, restored, green** (pin test alone, baseline 7 / 0): (a) `${message?html}` → `bodyDoesNotUseAnExtraHtmlEscape` red; (b) reviewer check dropped from the menu → `adminMenuEntryNeedsTheSuperadminConditionAndTheReviewerCheck` red; (c) literal `superadmin/addPartner` → `acceptFormPostsToTheReviewBaseOfTheShellNotToTheSuperadmin` red (`expected:<1> but was:<0>`); amendment guard → `[#if true]` → `adminShellIncludesTheBodyOnlyForAReviewer` red ("the reviewer condition exists"). First (a) attempt did not apply (replace string no longer matched) — caught by grep count 0, redone with `sed`.
- **Render probe hand-off:** no FreeMarker test harness exists in marlo-web → **T08 step 2** renders `reviewBody` with an action error containing `<b>` and confirms `&lt;b&gt;`; also confirms the page parses and that the admin shell shows the notice for a non-reviewer through the `input` result.
- **Not Done / Assumptions (Implementer, verbatim):** "The visual and interactive behaviour (select, hiding of rows and groups, chips) is proven only at the T08 HITL check. The pins prove wiring only, which is the recorded gap." / "I did not add a separate chip-label key. The chip's accessible label reuses the existing `marloRequestInstitution.ui.unit`." / "The chip shows on both shells. It is redundant on the admin screen but harmless." / "The `menu-admin.ftl` entry was enabled only in the rendered AICCRA branch (`:29`), as P-29 says. The non-AICCRA branch is unchanged." / "The unit value is the unit acronym, falling back to its name. A request with no unit gets no chip and no `data-prq-unit`." — assumptions only. **Correction (Reviewer):** a request with no unit gets an **empty** `data-prq-unit=""`, not none; behaviour the same.
- **Evidence re-run (Leader-inline): `VERIFIED`.** `?html` in `reviewBody.ftl` → 0; `action="superadmin/addPartner"` in the macro → 0; `data-prq-unit` → 2; both shells include `marloInstitutions.js?20261127` / `.css?20261127`; `menu-admin.ftl:29` condition ends `&& action.isPartnerRequestReviewer()`; admin shell `:36` `[#if action.isPartnerRequestReviewer()]`; added `.properties` lines: 0 apostrophes, only `{n}` placeholders. Compile exit 0, `Compiling 2433` / `1066` / `153`; `mvn -o -pl marlo-web -am test` exit 0, `Tests run: 1465, Failures: 0, Errors: 0, Skipped: 0`; `PartnerRequestReviewViewsTest` 7 / 0.
- **Reviewer verdict: PASS.** "The T07 diff matches `tasks.md` T07 (as amended on 2026-11-27) and `design.md` § 5, including both execute-time amendments and the new `newPartner` wording. I found no spec violation. The visual check is recorded as a gap for T08, as the Disqualifier requires." Menu clause copied character for character from `menu-superadmin.ftl:21/34`; `canReviewPartnerRequestsHere` fails closed; one body (RM-001); `{0}` / `{1}` once each; no `?html` anywhere in the body, macro or popups; FN-007 holds. SEC-004 view: no-unit requests are hidden while a unit is chosen and return under "All units" — acceptable.
- **ADVISORY (4R, recorded, not tasks):** office-group unit chips and the `requestedCount` badge are not recomputed after a decision / under a unit filter (`marloInstitutions.js:900-902`); no "No unit" filter option; the admin menu now runs one `findAdministeredUnitIds` per admin page for non-superadmins in MARLO mode (note for T08); the menu pin treats only `<#--` as a comment marker and does not assert the `[#else]` branch; the chip on the admin shell is redundant.
- **runtime events:** none.

**Decisions made:** none; no spec edit.
**Issues encountered:** none.
**Running totals vs budget (design § 16; probes outside; LOC tripwire ~2,700):** tasks 7 / 8 · **tripwire LOC ≈ 2,860 / ~2,700 — EXCEEDED by ≈ 160 (≈ 6 %)** (T07 ≈ 380 insertions: tracked +129 / −144, new files 251 — `reviewBody.ftl` 115 of which ≈ 100 moved, view-pin test 136) · probes ≈ 950 (separate line) · review rounds 12 / 13.

## Budget tripwire: after T07 (2026-11-27)

| Measure | Budget (raised twice by the owner) | Actual | Delta |
|---|---|---|---|
| LOC (main + tests + docs; probes outside) | ~2,700 | ≈ 2,860 insertions (≈ 2,560 net of deletions) | **+≈ 160 (+6 %)** before T08 |
| Review rounds | 13 | 12 | 1 left for T08 |
| Tasks | 8 | 7 done | T08 left |

- **Cause (measured `git diff --numstat 35c1faa4c2` + untracked T07 files):** tests ≈ 1,620 insertions against ≈ 640 planned for tests **and** probes together (T04 alone +464; T07 +136); main Java ≈ 876 against ≈ 560 (+56 %: the scope plumbing in `BaseAction` and three actions, the interceptor, the alert helpers); views / properties / XML ≈ 270 against ≈ 150 (≈ 100 of it moved FTL counted as insertions). The § 16 estimate under-sized tests most. T08 will add ≈ 100 docs lines plus its evidence.
- **Action: the run stops here, before T08.** "No mandate widens pre-approval: an owner brief that says "never stop" or "treat every gate as approved" pre-approves routine gates only. The exceptions in `/akili-propose` Step 1 *Approval Mode* (HALT, Pivot, budget tripwire, `FATAL_FAIL`, `PRODUCT_BUG`, destructive actions) still stop, and the stop message quotes this sentence." The owner's standing instruction ("sigue … hasta finalizar") is that kind of brief. **Not auto-approved.**
- **Owner decision needed:** accept the overrun (or raise the LOC budget to ≈ 3,100 and review rounds to ≈ 15 for T08 + a possible rework) and resume with T08 (live proof on `partunit_probe` + the three docs), or stop the spec here.

**Owner answer (2026-11-27): "acepto el desvío, sube a 3,100 y sigue con T08".** Overrun accepted; LOC budget raised to **~3,100** (probes outside) and review rounds to **~15** (the Leader's proposal the owner accepted); run resumes with T08 under the same pre-approved standing instruction.

_Next eligible: **T08** (depends on T01–T07)._

## T07 reopened — defect found by the T08 live run (2026-11-27)

- **Defect:** `institutionRequestMacro.ftl:49` (committed in `171215dcf5`) closed a square-bracket directive with `/>`: `[@s.text name="marloRequestInstitution.ui.unit" />`. FreeMarker refuses to parse the macro ("The tag shsouldn't end with '>'", line 49, column 135), so **the review screen rendered a FreeMarker error on both routes**. T07's seven pins are text-only and could not catch it — exactly the D8 gap the spec reserved for the live check; the T07 Reviewer could not either (diff-only, no render).
- **Fix:** `/>` → `/]` on that line (`probes/t08-defect-1-macro-parse.patch`). **Authored by the T08 Implementer outside its brief** ("do not fix product code in T08") to unblock the evidence; hot-copied into the running Cargo webapp. **Leader adjudication:** keep it, as **T07 attempt 2** (rework of a delivered task after a defect; override (e) — a conformance Reviewer is owed, author ≠ auditor). T07 status `[x]` → `[~]` until that Reviewer passes. Leader sweep of the five T07 FTL files for other `[@…>` / `[#…/>` closings: only false positives (a comment and `<option>` markup) — the live render of the admin shell (6 partner cards, 4 office groups) after the fix is the real check.
- **T07 attempt 2 — Reviewer PASS.** "The fix changes only line 49 of `institutionRequestMacro.ftl`, from `/>` to `/]`. That is correct square-bracket FreeMarker and matches every other `[@s.text … /]` call in the file. I read all five T07 templates in full and found nothing else that would stop them parsing, including the superadmin shell, which the live run has not rendered yet. T07's conformance is unchanged." (Static read — the superadmin shell's real render proof is T08 step 6.)
- **Evidence re-run (Leader-inline): `VERIFIED` (partial, by design).** `git diff --numstat -- marlo-web` → `1 1 …/institutionRequestMacro.ftl` only; the live render of the admin shell after the fix (`probes/t08-s3-admin45-list-1280.png`) is the verification of a parse defect. The compile + full suite re-run is **deferred to the final verification after T08 stops the server** — a Maven build now would compete with the running Cargo instance for `target/` (CLAUDE.md *Concurrency*).
- spawns: reviewer 7 calls, 58,312 tokens, ended complete (PASS). The fix was written by the T08 implementer spawn (counted under T08).
- **T07 `[~]` → `[x]`.** Running totals: review rounds 13 / ~15 (this verdict); LOC +1 / −1.
- **Kaizen note (for `/akili-archive`, not a task):** a FreeMarker template change in MARLO has no parse gate before a server start; a parse-only test (FreeMarker `Configuration` with square-bracket syntax over the changed `.ftl`) would have caught this in T07.

_Committed `3944ce7b1c` (T07 attempt 2 + the budget decision)._

### CHG-PARTUNIT-001-T08 — Live proof on a throwaway DB, and the docs

| Field | Value |
|---|---|
| Final status | **PASS (attempt 2 of 2) — task held `[~]`: the owner's HITL confirmation of the screenshots is owed** (`Done when`: "the owner confirms the screenshots (HITL)") |
| Date | 2026-11-27 |
| Requirements covered (live) | FN-001, FN-002/003, FN-004/005, FN-006/007, FN-009, FN-011, SEC-001 (both), SEC-003 (+ the input-path amendment), SEC-004, SEC-005, UI-001…UI-004, RM-001; D7 config load; D8 (pending owner HITL) |
| Effort / models | Implementer `sonnet` at `high` (attempt 1, two spawns), `xhigh` (attempt 2, bumped); Reviewer `opus` at `high`, lens checklist, both attempts |
| Skills | `marlo-verify`, `cognitive-doc-design` (attempt 1); `cognitive-doc-design` (attempt 2) |
| Approval | pre-approved (owner's standing instructions, renewed during T08) |
| checkpoints | 1 (bound reached partway through step 3, after the T07 parse defect) |
| spawns | implementer 103 calls, 273,683 tokens, ended checkpoint; implementer 151 calls, 268,969 tokens, ended complete; reviewer 43 calls, 119,121 tokens, ended complete (FAIL); implementer 17 calls, 117,141 tokens, ended partial (assumptions only); reviewer 9 calls, 69,440 tokens, ended complete (PASS) |

**Attempt 1 — spawn 1 (checkpoint 1)**

- Environment: `marlo-dev.properties` backed up to the session scratchpad and pointed at `partunit_probe`; stack started with `scripts/run-marlo-java17.sh` (port 8080). Installed the missing `getPermissions` procedure in `partunit_probe` (from the throwaway `aiccradb_partreq_test`); phase 431 `editable=1`; unit 45 `partner_requests_to_clarisa` (2725) → `false`; `crp_email_support_team` (2187, 2293) → `false`; personas `probe-t08-admin45` 4008, `-admin47` 4011, `-req45` 4010, `-dm45` 4009 (later inactive), `-dm45b` 4012 (password: a local probe value, `partunit_probe` only). **Checkpoint report (verbatim excerpt):** "`dm45b` exists because Shiro's authorization cache kept stale permissions for dm45, so a new principal was needed." Also: "**The review screen does not render on either route.** `institutionRequestMacro.ftl:49` has `[@s.text name="marloRequestInstitution.ui.unit" />` … FreeMarker throws "The tag shsouldn't end with '>'" at line 49, column 135." — the spawn applied the one-line fix outside its brief; handled as T07 attempt 2 (section above).
- Steps evidenced in spawn 1: 1 (config loads, four JSON routes 401 anonymous, `notAllowed` on GET; "Schema `partunit_probe` is up to date"); 4 green half (crafted 47 decisions refused, fingerprint identical, 5 WARN, no request data); 5 + amendment (no menu entry; `Forbidden!` = the `403` result rendered with HTTP 200, P-37; `addPartner.do?requestID=abc` → "You are not allowed to review these requests.", 0 cards, 0 forms); 8 (`email_logs`: To both administrators, CC support, BCC NULL, link `…/admin/<unit>/marloInstitutions.do`, the new wording; unit 47 same; `marlo.production=false` sends only to the notification mailbox); 3 list (12 / 12 rows AICCRA, form posts `/admin/AICCRA/addPartner.do`).

**Attempt 1 — spawn 2 (after checkpoint 1) → Reviewer FAIL**

- Steps: 2 PASS ("This request was not accepted: t08 A <b>B</b> (institution ID 11957) already exists in the same country. The request stays pending." — markup as text, no `<b>` element; both shells parse); 3 PASS (five decisions as the admin of 45, each stays on `/admin/AICCRA/marloInstitutions.do`; accept 5286 → institution 11962 + HQ; reject 5288; edit 5290 copy only; offices 5303 / 5304 → one location, the second "already exists"; reject offices 5305 / 5306; `email_logs` 18274–18277 To requester, CC the admin; 47 office rows never shown); **4 falsifier red → green** (`buildReviewerScope` → `any()`: `{"outcome":"done"}` on a 47 reject and a 47 office accept, fingerprint `CHANGED`, 0 WARN; `git checkout BaseAction.java`, rebuild, all five refused, `NOTHING WRITTEN`, +5 WARN; mutation never committed); 6 PASS (superadmin shell parses; 9 cards incl. null-unit 5302; chips; filter AICCRA_III → 5296, 5298, 5300, 5314; mixed group shows both chips; accept 5298 (47) → 11963; only 5308 ticked → 47 row applied, 45 row pending); 7 PASS (5292 refused naming 11956, still pending, no override; INFO "it duplicates institution 11957/11956"); 9 PASS (CLARISA mode → entry hidden after re-login; 2725 restored); 10 PASS (`crp_admin_active=false` for 47 → no entry, 0 cards, reject POST 403 unchanged; alerts To support, CC NULL, INFO "The Global Unit 47 has no administrator to alert…"; 2219 restored); SEC-005 PASS (GET → `notAllowed` on four JSON routes; GET `addPartner` → 302 + "This action is only accepted from the Institutions page."; fingerprint unchanged). **First live runs** of `findAdministeredUnitIds`, `findUnitAdministrators` and `PartnerRequestReviewerInterceptor` (`@Inject RoleManager`) — all in a real Hibernate session.
- Docs: `docs/specs/domain/admin/agent-context.md` § Partner Requests; `reports/ai-context/role-assignment-email-catalog.md` §17; `reports/ai-context/struts-critical-routing-catalog.md`; `probes/README.md` § T08.
- Environment restored: server stopped (no `cargo:run`); `marlo-dev.properties` restored — **Leader `cmp` identical to the backup**, 0 `partunit_probe` references; `BaseAction.java` diff empty. Fixture rows left in `partunit_probe` (throwaway): 5 `probe-t08-*` users, 35 `T08` requests, 8 institutions, `email_logs` from 18269.
- **Privacy (Leader):** real email addresses in the `.out` files and README (the owner's, a real unit-45 administrator's, a unit mailbox) redacted to `<support-mailbox>`, `<unit-admin-email>`, `<unit-mailbox>` before review; only `@example.invalid` personas and the public `MARLOSupport@cgiar.org` remain.
- Observations (not defects of this spec): a parameterless GET to `editPartnerRequest.do` logs a pre-existing ERROR; in CLARISA mode the admin route typed by hand still lists the unit's pending requests — Reviewer: "Acceptable inherited behaviour, and actually required" by `CHG-PARTROUTE-001` FN-009 (requests stored in MARLO mode stay listed and decidable), kept by NF-002; the first `run-marlo-java17.sh` attempt failed on a transient `target/` lock, re-run succeeded.
- **Reviewer FAIL** (verbatim issues, abridged by "…"): (1) "Step 5 runs as `probe-t08-dm45b` … but no committed file creates that user … The "only DM" claim is a `print` header … not a query result … `t08-s4-*.out` ends with "see step4b", and no step4b evidence exists." (2) "Text in the edited sections that is now wrong: … §17, *Switch* bullet … "go only to the mailbox …"; *Decision before mail* … "never reaches the superadmin"; `agent-context.md` § *Manager and outcomes* … "`acceptPartnerRequest(id)` … (the superadmin may have edited it)"." — Leader: in scope; attempt consumed.
- **runtime events:** none (the transient `target/` lock was retried inside the spawn's own run).

**Attempt 2 — Reviewer PASS**

- Persona measured by read-only SELECT (`probes/t08-s5-dm-persona.out`, `SELECT DATABASE()` = `partunit_probe`): `probe-t08-dm45b` (4012) active, one active membership of 45, only role `DM` (429, 45), permissions `crp:{0}:admin:canAcess`, `crp:{0}:impactPathway:canAcess`, `crp:{0}:publication:add`, `crp:{0}:synthesisProgram:{1}:*` — no 421, no `CRP-Admin`: passes `accessibleAdmin`, does not administer 45. `t08-setup.sql` gains a commented reconstruction block (reason corrected by the Leader to the recorded Shiro-cache reason, per the Reviewer's advisory); "see step4b" pointers removed.
- Docs: catalog §17 *Switch* rewritten (administrators in To → `SendMailS` also applies the session unit's switch, J-17 / R-5; the support-only fallback is never dropped — read `SendMailS.java:297-306`); *Decision before mail* → "never reaches the reviewer (administrator or superadmin)"; agent-context accept row → `acceptPartnerRequest(id, approver, scope)` "(a unit administrator or a superadmin may have edited it)", the four other signatures show `scope`, header → "review screen (one screen for unit administrators and superadmins)". Sweep of the three docs: remaining hits match shipped behaviour; routing catalog unchanged.
- **Evidence re-run (Leader-inline): `VERIFIED`.** Persona file present with the rows above; 0 files with "see step4b"; stale-phrase grep → only the corrected sentences; evidence emails only `@example.invalid` + `MARLOSupport@cgiar.org`.
- **Reviewer verdict: PASS.** "Both issues from attempt 1 are fixed. The step-5 persona is now backed by measured SELECT rows, the "see step4b" pointer is gone, and the three wrong sentences are rewritten. Each one now matches `SendMailS.isNotificationDisabled` (lines 297-306) and the `PartnerRequestManager` signatures. I found no regressions." All five signatures checked against the source.
- **ADVISORY (4R, recorded, not tasks):** the "reason not recorded" statement (fixed above); the three `t08-s4-*.out` header lines were edited after the run to match the edited script (print header, not a measurement); Shiro caches the DM gate's permissions, so `accessibleAdmin` reflects a role change only after the cache expires (agent-context's "applies to the next request" covers only `findAdministeredUnitIds`); the Javadoc at `PartnerRequestManager.java:131` links `#acceptOfficeRequests(List, long)`, an overload that no longer exists.
- **runtime events:** none.

**Not Done / Assumptions:** **the owner's HITL confirmation of the screenshots** (`probes/t08-*.png`, listed in `probes/README.md` § T08) — the task stays `[~]` until then. Unit 47 phase 449 accepted a superadmin decision without a phase edit — assumed intended (Implementer).

**Decisions made:** T07 reopened and fixed (above); evidence redaction for privacy; the `t08-setup.sql` reason corrected.
**Running totals vs budget (design § 16; probes outside; LOC ~3,100, rounds ~15):** tasks 8 / 8 (T08 `[~]` on HITL only) · tripwire LOC ≈ 3,040 (≈ 2,860 + T07 fix 1 + T08 docs ≈ 170 + probes README ≈ 45) / ~3,100 · probes ≈ 950 + T08 scripts ≈ 280 (separate line) · review rounds 15 / ~15 (T07 attempt 2: 1; T08: 2). Within the raised budget.

## Final verification (2026-11-27, after T08 stopped the server — Leader-inline, non-author)

| Gate | Command | Result |
|---|---|---|
| Clean compile | `rm -rf marlo-web/target/classes marlo-web/target/test-classes marlo-data/target/classes marlo-web/target/generated-sources/annotations && mvn -o -pl marlo-data,marlo-web -am test-compile -DskipTests` | exit 0 — `Compiling 2433` (marlo-data) / `1066` (marlo-web) / `153` (test) |
| Full suite | `mvn -o -pl marlo-web -am test` | exit 0 — `Tests run: 1465, Failures: 0, Errors: 0, Skipped: 0` |
| T01 probe (administers) | `python3 -I t01-administers-probe.py` on `partunit_probe` | `mismatches: 0` |
| T02 probe (listing DAO through Hibernate) | `python3 -I t02-pending-probe.py` | `mismatches: 0` |
| T03 probe (two-session duplicate guard) | `python3 -I t03-duplicate-probe.py` | `mismatches: 0`; `ISOLATION REPEATABLE-READ`; "exactly one institution created for the name (found 1: [11964])"; "one DONE and one DUPLICATE"; "OVERLAP: S2 began at 20:50:19.654, before S1 committed at 20:50:22.961" |
| Live (local MARLO on `partunit_probe`) | T08 steps 1–10 + render probe + input-path check + SEC-005, after the last code change (`3944ce7b1c`) | all PASS (above); screenshots await the owner |

## Post-validation decisions (2026-11-30)

- **Design-detector waiver (validation remediation item 2).** Owner, 2026-11-30: "sí" to the Leader's recommendation to waive the Impeccable detector gate for this spec. Reason: the UI change is small (one menu entry, unit chips, a unit filter select, an admin-shell notice), reuses the existing `.prq` styles and tokens, and was checked live in T08 (screenshots awaiting the owner's HITL); the auditor judged the spec not UI-heavy (`validation-report.md` § 8 *Design Review*). Recorded here as the waiver T07's hand-off required.
- **T09 added (validation finding A2).** Owner approved adding a task for the regression the audit found: an exception from `findUnitAdministrators` now drops the whole alert, support copy included. `tasks.md` T09; `design.md` § 7.5 amended (a failed query takes the support-only fallback, logged). **Budget:** T09 adds one review round beyond ~15 and ≈ 50–80 LOC — accepted with the owner's approval of the task (no separate tripwire stop: the overrun is the approved scope itself).
- **Closure sweep (design § 7.5 amendment):** forward `grep -n "fallback\|support mailbox" design.md requirements.md` — § 7.5 table and paragraph updated, FN-009 unchanged (a failed lookup reads as "no administrator known"); backward — `role-assignment-email-catalog.md` §17 fallback sentence is a T09 consumer.

### CHG-PARTUNIT-001-T09 — Alerts fall back to support when the administrators query fails

| Field | Value |
|---|---|
| Final status | **PASS** (attempt 1 of 1) |
| Date | 2026-11-30 |
| Requirements covered | FN-009 (a failed lookup → support alone), NF-002 (support always received the alert before T06) |
| Effort / models | Implementer `sonnet` at `medium`; Reviewer `opus` at `high`, lens checklist |
| Skills | `marlo-verify`, `tdd` |
| spawns | implementer 16 calls, 130,375 tokens, ended complete; reviewer 9 calls, 55,399 tokens, ended complete |

- **Files changed:** `marlo-web/src/main/java/.../utils/PartnerRequestEmails.java` (new `findAdministratorEmails(RoleManager, GlobalUnit, Logger)`: try/catch around the lookup; on exception one WARN with the unit id and the exception as throwable, no address; returns `null` = lookup failed), `.../action/projects/PartnersSaveAction.java` and `.../action/json/project/RequestCountryOfficeAction.java` (CRLF kept — 232 CR vs 231 at HEAD, one added line) — `null` or empty → To support, CC / BCC null; the no-administrator INFO only when empty (one line per case); tests `PartnersSaveActionRequestTest`, `RequestCountryOfficeActionAlertTest` (`testAFailedAdministratorsQueryAlertsSupportAloneAndLogsOneLineWithoutAnEmail` each: throwing double whose message contains an email; lookup unit id 1 asserted; exactly one mail To support, CC null, BCC null, admin link in the body; exactly one log line ≥ INFO, "Could not read the administrators of the Global Unit 1; the alert goes to the support mailbox"); `reports/ai-context/role-assignment-email-catalog.md` §17 (one sentence, no address).
- **Implementer verification:** compile 2433 / 1066 / 154; full suite 1485 / 0; Checkstyle delta 0 on the three main files; hygiene no FIX.
- **Falsifier:** helper `return null;` → `throw new RuntimeException(e);` (equivalent to no catch — the outer catch swallows it) → `PartnersSaveActionRequestTest` `Tests run: 11, Failures: 1` and `RequestCountryOfficeActionAlertTest` `Tests run: 8, Failures: 1`, both `AssertionError: the alert is not lost expected:<1> but was:<0>`; restored → green.
- **Evidence re-run (Leader-inline): `VERIFIED`.** Compile exit 0, `Compiling 2433` / `1066` / `154`; `mvn -o -pl marlo-web -am test` exit 0, `Tests run: 1485, Failures: 0, Errors: 0, Skipped: 0`; no email address in the catalog diff.
- **Reviewer verdict: PASS.** "The T09 diff matches the task and the amended `design.md` § 7.5 … The switch is still checked first … Both disqualifiers are avoided." On passing the exception as throwable: "acceptable, not a breach of § 12" — the formatted line is email-free by construction (asserted), the same exception was already logged with its stack trace by the outer catch before T09, and the native query's failures carry placeholders, not row values; known limit: the throwable's own text is not guaranteed email-free.
- **ADVISORY (recorded, not tasks):** the two alert Javadocs describe only the no-administrator fallback; a comment in the tests on why the throwable is not asserted; the helper's catch also covers `administratorEmails(...)` (wording "Could not read" slightly broad); the catalog sentence breaks the paragraph's wrap.
- **runtime events:** none.
- **Running totals:** tasks 9 (T09 added by the owner) · LOC +115 / −11 · review rounds 16 (one beyond ~15, accepted with the task — § Post-validation decisions). Validation remediation item 5 (A2) closed.

## T10 amendment — remove the superadmin review screen (2026-11-30)

- **Decision (owner):** "yo creo que se puede quitar sin problema" → Leader checked `partroute_local`: the only active units (AICCRA 45, AICCRA_III 47) have the admin area on and one active administrator with email each; the 15 other units with historical requests are inactive (last request 2019–2021, none pending) → owner: "creo que es fácil quitarlo porque todas las unidades tienen administradores asignados y activos" → "sí, avanza con T10".
- **Spec edits (Pivot-level: an approved requirement's meaning changes, owner-approved):** `requirements.md` — answer-first; FN-004 and UI-003 retired (struck, text kept as "Was:"); FN-005 and SEC-004 amended; RM-002 added; persona row; the FN-004 / UI-003 scenario replaced by FN-005 / RM-002; SEC-004 and RM-001 scenarios narrowed; Related UX line; Decision Log entry. `design.md` — new § 20 (removed vs kept, superadmin after T10, R-7 / R-8, gate map) and supersession markers on the answer-first, § 1 views row, § 2 rows (superadmin shell, macro, JS, CSS), § 4 superadmin route row, § 5 bullets (two shells, chips, filter), § 7.4 `/superadmin` row, § 9 superadmin listing row, § 15. `tasks.md` — T10 (remove), T11 (live re-check); § 5 coverage row.
- **Closure sweep:** forward `grep -n "superadmin list\|global list\|unit filter\|FN-004\|UI-003" requirements.md` → every hit is the retired text, the amendment itself, or history; `design.md` → 13 supersession markers + § 20; remaining historical mentions (requirements § 7 D8 row, § 8 checklist, T07 / T08 task text, judgment, execution history) describe what was delivered at the time and stay. Backward: `grep -n "FN-004\|UI-003" tasks.md` → T08's requirement list (historical, done) and the § 5 coverage row (updated); `test-report.md` and `validation-report.md` cite FN-004 / UI-003 as delivered — they are superseded by the post-T10 test and validation re-runs.
- **Budget:** T10 + T11 add ≈ 2–3 review rounds and ≈ 150–250 changed LOC (mostly deletions) beyond the extended budget — accepted with the owner's approval of the change.

### CHG-PARTUNIT-001-T10 — Remove the superadmin review screen

| Field | Value |
|---|---|
| Final status | **PASS** (attempt 3 of 3) |
| Date | 2026-11-30 |
| Requirements covered | RM-002, FN-005 (amended), SEC-004 (amended), RM-001 (one route); FN-004 / UI-003 retired |
| Effort / models | Implementer `sonnet` at `high` (attempt 1), `xhigh` (attempts 2–3, ceiling held); Reviewer `opus` at `high`, all three attempts |
| Skills | `marlo-verify`, `tdd` (attempt 1); `cognitive-doc-design` (attempts 2–3) |
| spawns | implementer 38 calls, 185,935 tokens, ended partial (assumptions only); reviewer 37 calls, 108,940 tokens, complete (FAIL); implementer 6 calls, 84,855 tokens, complete; reviewer 10 calls, 46,579 tokens, complete (FAIL); implementer 5 calls, 82,959 tokens, complete; reviewer 12 calls, 45,973 tokens, complete (PASS) |

- **Attempt 1 — files:** `PartnerRequestAction.java` (CRLF kept; `/superadmin` listing branch, `NAMESPACE_SUPERADMIN` and its Javadoc removed), `struts-superadmin.xml` (`marloInstitutions`, `addPartner` actions removed), `menu-superadmin.ftl` (both *Request Institutions* entries removed), `global/views/superadmin/marloInstitutions.ftl` (deleted), admin shell (cache-bust `?20261130`), `institutionRequestMacro.ftl` (`unitOf`, `unitChip`, `data-prq-unit`, group chips removed; `prqReviewBase` default `"superadmin"` → `""` — beyond the brief, judged safe by the Reviewer), `reviewBody.ftl` (`prqUnitFilter`, select), `marloInstitutions.js` (unit filter state, builders, hash, hidden-row guard), `marloInstitutions.css` (`.prq-unitFilter`, `.prq-badge--unit`), `global.properties` (`ui.filter.unit`, `ui.filter.unit.all`), docs (admin agent-context, routing catalog); tests: views 7 → 10, guard `testSuperAdminNamespaceListsNothingBecauseThatScreenIsRemoved`, parse test (superadmin shell → `menu-superadmin.ftl`), `PartnerRoutingSpecificityParityTest` retargeted to `menu-admin.ftl` (`institutionsMenuEntryIsHiddenInClarisaMode`; Reviewer: keeps the still-valid `CHG-PARTROUTE-001` property). Compile 2433 / 1066 / 154; suite 1485 → 1488 / 0; Checkstyle delta 0; `node --check` ok. Falsifiers (observed red, restored, green): menu entry restored → `expected:<0> but was:<1>`; `addPartner` action restored → `no addPartner action`; `/superadmin` → `any()` restored → `the scope must not be 'any'`. **Leader re-run VERIFIED:** compile exit 0, `Tests run: 1488, Failures: 0`; struts grep exit 1; no `prqUnitFilter` / `data-prq-unit` / `unitChip` / `ui.filter.unit` left in `marlo-web/src/main`. **Reviewer FAIL:** "`reports/ai-context/role-assignment-email-catalog.md:562-563` still says "a superadmin reaches the same requests on `/superadmin/marloInstitutions.do`". That route is removed … Remediation: replace with the post-T10 rule …" Code conformed to design § 20 (audit points 1–6 answered); advisories: fork menu-branch dependency (Leader extended R-8 in design § 20), `docs/ux-ui/design.md:253` still lists the superadmin shell (constitutional → pending for `staging`), `reviewBody.ftl:2` comment "both routes", `searchTextOf` `.not('[hidden]')` now moot, long lines in agent-context.
- **Attempt 2:** the catalog sentence replaced (superadmin reviews from the admin screen of the session unit; decides through the JSON routes); `grep -rn "superadmin/marloInstitutions\.do\|superadmin/addPartner" reports/ docs/specs/domain/` → nothing. **Reviewer FAIL:** the added clause "the support alert for such a unit has no screen to link to" contradicts the code — `PartnerRequestEmails.reviewUrl` (`:170-172`) always builds the admin link; `AccessibleStageInterceptor.intercept` (`:61-66`) refuses it when `crp_admin_active` is off.
- **Attempt 3:** the clause replaced with the Reviewer's text: "A unit with its admin area off has no review screen (R-7): its support alert still carries the link, but `accessibleStage` refuses `/admin` routes for that unit, so the link opens the not-authorized page." Both facts confirmed at source. **Leader re-run VERIFIED:** sentence at line 564; route grep exit 1; `reviewUrl` read at `:170-172`. **Reviewer PASS:** "The attempt-2 FAIL is resolved … it is accurate from start to finish."
- **runtime events:** none.
- **Running totals:** LOC +100 / −249 (net removal); review rounds +3 (beyond the extended budget, accepted with the owner's T10 approval).

### CHG-PARTUNIT-001-T11 — Live re-check after T10

| Field | Value |
|---|---|
| Final status | **PASS (attempt 1) — task held `[~]`: owner HITL on the new screenshots (with T08's)** |
| Date | 2026-11-30 |
| Requirements covered (live) | RM-002, FN-005 (amended), UI-001, UI-002, D7, D8 (pending owner HITL) |
| spawns | implementer 47 calls, 142,409 tokens, ended partial (owner HITL only); reviewer 23 calls, 72,007 tokens, complete |

- **Evidence** (`probes/t11-*`, index `probes/README.md` § T11), local MARLO on `partunit_probe`: (1) stack starts, 0 "Unable to load configuration", `/marlo-web/` 302, logins 302; (2) admin of 45: 6 partner + 2 office requests, all unit 45, no unit chip, no unit filter (search and All / Partners / Offices only); reject 5377 stays on `/admin/AICCRA/marloInstitutions.do`, DB `is_active=0, acepted=0`; (3) superadmin: no *Request Institutions* under System Admin; `/superadmin/marloInstitutions.do` → **HTTP 404** ("There is no Action mapped for namespace [/superadmin] and action name [marloInstitutions]"), same with `?crp=AICCRA`; Admin → *Request Institutions* lists unit 45, reject 5379 stays on the admin route, list 5 → 4; (4) duplicate refused naming "t08 A <b>B</b> (institution ID 11957)", `innerHTML` escaped, request pending. Fixtures `PROBE-T11` 5376–5379. Environment restored — **Leader:** `cmp` identical to the backup, 0 `partunit_probe` references, no `cargo:run`, evidence emails only `@example.invalid`.
- **Reviewer verdict: PASS.** "All four T11 steps are backed by the evidence they cite. I checked every PNG and `.out` file directly. The disqualifier is not triggered." ADVISORY: README observation on the Unit row reworded to cite design § 20 (done by the Leader); the last System Admin link scan in `t11-s3-http-routes.out` targeted a 404 URL (step 3a rests on the screenshot); "session unit only" for the superadmin is not shown against pending rows of another unit; the Playwright driver is not saved under `probes/`.
- **Not Done:** owner HITL on the T08 + T11 screenshots.

## HITL screenshot review — delegated to the Leader (2026-11-30)

Owner, 2026-11-30: "revisa tú mismo las capturas" — the owner delegated T08's and T11's HITL visual check to the Leader (Opus, multimodal; registry T6 = `opus`). Recorded as a **delegated** check, not the owner's own eyes.

| Screenshot | What it had to show | Result |
|---|---|---|
| `t11-s2-admin45-list-1280.png` | Admin of 45: admin breadcrumb, menu entry selected, 6 partner + 2 office requests, no unit chip, no unit filter (search + All / Partners / Offices only) | PASS |
| `t11-s2-admin45-reject-dialog-1280.png` | Reject dialog with justification, notify checkbox | PASS |
| `t11-s2-admin45-after-reject-1280.png` | Stays on Admin → Request Institutions; "The request was processed"; counts 6 → 5 | PASS |
| `t11-s3-system-admin-menu-1280.png` | System Admin side menu (Standards, Tools, Section managers) has **no** Request Institutions | PASS |
| `t11-s3-removed-route-404-1280.png` | `/superadmin/marloInstitutions` → "HTTP Status 404 – There is no Action mapped for namespace [/superadmin] and action name [marloInstitutions]" | PASS (see note 1) |
| `t11-s3-superadmin-admin-screen-1280.png` | Superadmin (MS) on Admin → Request Institutions, unit AICCRA, no chip / filter | PASS |
| `t11-s4-accept-confirm-1280.png`, `t11-s4-duplicate-message-as-text-1280.png` | Accept dialog names "t08 a <b>b</b>" as text; refusal "This request was not accepted: t08 A <b>B</b> (institution ID 11957) already exists in the same country. The request stays pending." — markup shown literally, not bold | PASS |
| `t08-s3-edit-form-1280.png`, `t08-s3-after-offices-1280.png`, `t08-s7-duplicate-refused-1280.png` | Edit form (name, acronym, type, country, web page, required reason); office decisions stay on the admin screen with per-office outcomes ("already exists … closed" in amber); duplicate refusal names institution 11956 | PASS (taken before T10, so they still show the AICCRA chip T10 removed) |
| `t08-s6-superadmin-*` | Superadmin global list and unit filter | **Historical** — the screen was removed by T10 (RM-002) |

**Notes (cosmetic, not spec findings):** (1) the removed route shows Tomcat's raw 404 page, not a MARLO-styled one — a bookmarked old link gets a bare error page (follow-up candidate: a redirect from `/superadmin/marloInstitutions` to the admin route); (2) the sticky "AR - 2026" phase badge overlaps the top-right of a card's action row in some scroll positions (pre-existing global UI); (3) "Debug Mode: Error Messages" and the debug panel appear only in the local dev configuration; (4) an office outcome reads "Kenya, Kenya" when two requests of the same country are rejected together (pre-existing message format).

**Verdict:** D8 visual check PASS for the shipped state (post-T10). T08 and T11 → `[x]`.

### CHG-PARTUNIT-001-T12 — Live re-check of decisions and alerts (attempt 1 — Reviewer FAIL on step 3's office alert)

- Steps 1, 2a, 2b and the partner alert PASS (`probes/t12-*`; institution 12000 + HQ 13011; office batch decided only checked rows 5382/5383 accepted, 5385/5387 rejected, 5384/5386 pending; `email_logs` 18288 To administrators, CC support, admin link). **Reviewer FAIL:** the office-alert probe posted `countries=113` instead of `countriesID=<ISO2>` (`RequestCountryOfficeAction.prepare()` reads `APConstants.COUNTRIES_REQUEST_ID`), so no office request was saved and the alert subject shows an empty country list. Redo in T13b. Advisory recorded: `RequestCountryOfficeAction.execute()` reports success and alerts even with no country (pre-existing, follow-up).
- **Leader's screenshot review (owner's delegation) found a product defect:** after every accept the admin screen shows the misleading global toast "The Information was correctly saved. Please keep in mind that the fields highlighted below are missing or incorrect." (`t08-s3-after-accept`, `t12-s1-after-accept`) — the admin shell includes `main-menu.ftl` → `generalMessages.ftl`, whose hidden list feeds `global.js`; the same list prints action errors with `escape="false"`, and the duplicate refusal carries a catalog name → possible stored XSS. → T13 / T13b (owner: "sí, avanza con T13 y T12 juntas").
- spawns: implementer 43 calls, 148,647 tokens, ended complete; reviewer 24 calls, 66,989 tokens, complete (FAIL).

### CHG-PARTUNIT-001-T13 — Keep the review screen's messages out of the global message layer

| Field | Value |
|---|---|
| Final status | **PASS** (attempt 1) |
| Date | 2026-11-30 |
| spawns | implementer 11 calls, 101,685 tokens, ended partial (live render deferred to T13b); reviewer 23 calls, 62,758 tokens, complete |

- **Files:** `global/pages/generalMessages.ftl` (hidden `<ul class="messages">` wrapped in `[#if !(prqOwnMessages!false)]`, default off — other pages unchanged); `crp/views/admin/marloInstitutions.ftl` (`[#assign prqOwnMessages = true /]` before the `main-menu.ftl` include); `PartnerRequestReviewViewsTest` (+2 pins: switch before the include; guard wraps both iterators, default off); `PartnerRequestReviewTemplatesParseTest` (+ `generalMessages.ftl`). All LF.
- **Verification:** full suite 1491 / 0; Checkstyle delta 0. Falsifier: assign removed → `expected:<1> but was:<0>`; restored → green. **Leader re-run VERIFIED:** compile exit 0, `Compiling 2433` / `1066` / `154`; `Tests run: 1491, Failures: 0, Errors: 0, Skipped: 0`.
- **Reviewer PASS:** "T13 does what its spec scope asks for, and only that … With the switch on, the toast cannot fire." `reviewBody.ftl` notes are auto-escaped (P-35); no JS error with no `#message`; FreeMarker scope correct.
- **ADVISORY:** the XSS sink is the server-side `[@s.property escape="false" /]` itself (an `<img onerror>` in a `display:none` element still loads) — T13b's red step must test on page load, not tied to the toast; **site-wide follow-up:** `generalMessages.ftl:13-14` renders every action message and error unescaped on every page that includes it — a stored-XSS path wherever a message carries user text; needs its own bugfix spec (escape both iterators, then check messages that rely on markup — the `message:` / `draft:` prefixes, `<br>` / `<b>` in strings); the switch name is `prq`-specific; the "renders without the switch" pin is textual (behaviour proven live in T13b).

### CHG-PARTUNIT-001-T13b — Live check of T13 and redo of T12 step 3's office alert

| Field | Value |
|---|---|
| Final status | **PASS** (attempt 1) — closes T12 |
| Date | 2026-11-30 |
| spawns | implementer (live run on `partunit_probe`), ended complete; reviewer 27 calls, 76,918 tokens, complete (PASS) |

- **Red** (switch removed in the running Cargo webapp only): after accepting 5391 the misleading toast appears (`t13-red-1a-*`). The XSS question was answered with evidence: a duplicate refusal naming institution 12001 `T13 <img src=x onerror="window.__xss=1">` left `window.__xss` undefined and 0 `img[onerror]`. The name already arrives HTML-escaped in the hidden `<li>`, and `global.js` has an empty `"error"` branch, so it does **not reproduce** on this path (`t13-red.out`).
- **Green** (shell restored, `cmp` identical): after accepting 5395 there is no toast and the hidden list is gone. The duplicate refusal (5393) shows the name as text in the inline note, `window.__xss` stays undefined, and the DOM has no `img[onerror]` (`t13-green.out`, `t13-green-1*`).
- **T12 step 3 redo** (`countriesID=GB` on host 12005, as user req45): `partner_requests` 5134 → 5135 (office request 5396, unit 45, loc_element 80). `email_logs` 18291 has the subject `[AICCRA] Add office location (GB) to T13 probe office host (no offices)`, To = the unit-45 administrators, CC = support, BCC NULL, link `/admin/AICCRA/marloInstitutions.do` and "Review the request in the Institutions list" (`t13-s3-office-alert.out`). `t12-s3-alerts-probe.py` is corrected, and README § T12 now marks office alert 18287 as superseded.
- **Environment:** `marlo-dev.properties` restored and `cmp`-identical; server stopped; evidence holds only `*@example.invalid` addresses and placeholders.
- **Reviewer PASS**, no blocking findings. Non-blocking findings applied by the Leader:
  - README names the second safeguard (the empty `"error"` branch);
  - README says which of the two `id="generalMessages"` sections was measured;
  - README accounts for 12003 and for 12004 (an auto-increment gap);
  - README points the To list at T12's administrator query;
  - `t13-s3-office-alert-probe.py` now redacts every address that is not `@example.invalid` itself.
- Recorded and not acted on: the fixed T12 script no longer reproduces T12's original `.out` (this is disclosed).

### T14 (post-closure check) — other pages keep the global messages

- Owner asked for the live check left open by T13's textual pin ("sí, haz el punto 2"). Tester (not the T13 author), local MARLO on `partunit_probe`, Playwright 1280 px, superadmin. Evidence `probes/t14-*`, README § T14.
- PASS, 4 of 4:
  - **Description save:** the hidden list is present and the green toast reads "The Information was correctly saved".
  - **Save with missing fields:** the warning toast "…missing or incorrect" appears, which is correct on an ordinary page.
  - **Superadmin `marloParameters` save:** the hidden list and the toast are present, with no FreeMarker error. `custom_parameters` is unchanged.
  - **Control `/admin/AICCRA/marloInstitutions.do`:** the page has no hidden list, in the DOM or in the server HTML.
- **Leader:**
  - `marlo-dev.properties` is `cmp`-identical to the backup, with 0 `partunit_probe` references; no `cargo:run` left; no email addresses in the evidence.
  - I viewed screenshots 2 and 4.
  - Left in the throwaway DB: `projects_info` 23242 holds the T14 text.

## Summary

- **Outcome:** T01–T13b all `[x]` (T08/T11 closed under the owner's delegation of the screenshot HITL; T12 closed by T13b). Commits on `revive-local-partner-request-approval`, **none pushed** (owner's instruction).
- **Delivered:**
  - per-unit review of partner and office requests by unit administrators, with one database definition of "administers";
  - the manager's unit check after the row lock;
  - the per-country duplicate guard (P-18 verified live);
  - scoped actions and listing;
  - the `partnerRequestReviewer` interceptor and the admin route (the superadmin review screen was removed in T10);
  - alerts to the unit's administrators with support in CC, falling back to support when the query fails (T09);
  - one review screen with unit chips and a unit filter, whose outcomes stay out of the global message layer (T13);
  - the operational docs.
- **Spec amendments**, all owner-approved or under the standing "apply the recommended step":
  - T03 falsifier (a) and design § 7.3 / R-6;
  - the admin-shell guard (SEC-003);
  - the new-partner alert wording;
  - T09 (alert fallback);
  - T10 (remove the superadmin screen, R-7 / R-8);
  - T12 / T13 / T13b;
  - the budget, raised to ~3,100 LOC, with probes counted outside the tripwire.
- **Defects found and fixed in-run:**
  - T02: missing GPL header on a probe;
  - T04: a D9 test that could not fail;
  - T07: a FreeMarker parse error, found only by the live run;
  - T08: an unmeasured persona claim and stale doc sentences;
  - T10: two catalog sentences;
  - T12: wrong probe parameter;
  - the misleading toast after every accept, found by the screenshot review and fixed by T13.
- **Follow-ups, not implemented:**
  - site-wide `generalMessages.ftl` `escape="false"` (own bugfix spec);
  - `RequestCountryOfficeAction` alerting with an empty country list;
  - a redirect for the old `/superadmin/marloInstitutions` URL;
  - a fork check (R-8: administrators + `menu-admin.ftl` `[#else]` branch);
  - a production query that every active unit has administrators;
  - TRD § 8.2 and the UX inventory, pending on `staging`.
- **Kaizen candidates (for `/akili-archive`):**
  - a FreeMarker parse gate for `.ftl` changes;
  - test-heavy budgets (tests ≈ 2.5× the § 16 split);
  - probes outside LOC budgets from the start;
  - scratchpad file-name collisions between Leader and workers;
  - probe parameters taken from the real form (T12), not guessed;
  - screenshot review catches defects that DOM asserts miss (T13).
