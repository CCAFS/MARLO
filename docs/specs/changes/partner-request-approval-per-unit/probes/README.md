# CHG-PARTUNIT-001 — probes

Throwaway database: `partunit_probe`, a `mysqldump --single-transaction` copy of `partroute_local` taken 2026-11-27
(623 tables, 3596 users, 1662 `custom_parameters`; the routines were not restored, no probe needs them). T01, T02, T03
and T08 reuse it. Never run a probe against `partroute_local` or a source database: every probe refuses unless
`SELECT DATABASE()` is exactly `partunit_probe`.

## T01 — the two "administers" queries

| File | What it is |
|---|---|
| `t01-administers-probe.py` | Fixture probe. Reads the two SQL constants (and the values the DAO binds to `:adminActiveKey` / `:adminPermission`) from `RoleMySQLDAO.java` at run time, so a mutation of the DAO is a mutation of the probe. One user per case, each case differing from the baseline (CRP-Admin of unit 45, all conditions true) in exactly one condition. Every row it creates is removed again, and the unit-45 `crp_admin_active` row is restored. Run: `PROBE_MYSQL='<mysql client command, credentials from a defaults file>' python3 -I t01-administers-probe.py` |
| `t01-green-baseline.out`, `t01-green-after-restore.out` | All 11 cases `MATCH` on the shipped DAO (before and after the falsifiers) |
| `t01-falsifier-a-drop-membership-active.out` | Falsifier (a): `AND cu.is_active = 1` removed → "membership inactive" is listed (`MISMATCH`) |
| `t01-falsifier-b-drop-admin-active.out` | Falsifier (b): the `custom_parameters` / `parameters` join on `crp_admin_active` removed → "admin area off" and "parameter row inactive" are listed |
| `t01-falsifier-c-permission-422.out` | Falsifier (c): the DAO binds `crp:{0}:admin:canAcess` (422) instead of `Permission.CRP_ADMIN_EDIT_PRIVILEGES` (421) → the `DM` role is listed and the role holding 421 under another acronym is not. The fixture grants 421 from `Permission.java`, never from the DAO's binding |

Falsifier (d) (`permits(null)` true for `units(...)`) is the unit test `ReviewerScopeTest`, not a probe.

## T02 -- `PartnerRequestMySQLDAO.findPendingForReview`

Unlike T01 this probe runs the **real DAO** (compiled `marlo-data/target/classes`, a real Hibernate session built from
`hibernate.cfg.xml`, the JDBC credentials read at run time from `marlo-dev.properties` and never printed), so a mutation
of the DAO is a mutation of the probe once `marlo-data` is recompiled (`mvn -o -pl marlo-data compile`). A statement
inspector counts the SQL each call issues, which is how "an empty scope runs no query" is observed.

| File | What it is |
|---|---|
| `t02-pending-probe.py` | Orchestrator. Baseline run, then 8 marked fixture rows (`request_source = 'PROBE-T02'`: copy of unit 45, of unit 47, without a unit, office of 45, office of 47, inactive copy, a row without parent, an office without institution), then one run per scope; each must equal baseline + the fixture rows written by hand in the script. Deletes exactly the ids it created, children first. Refuses unless `SELECT DATABASE()` is `partunit_probe`. Run: `PROBE_MYSQL='<mysql client command with a defaults file>' PROBE_CP="$(cat <marlo-data dependency classpath file>)" python3 -I t02-pending-probe.py` (the classpath file comes from `mvn -o -q -pl marlo-data dependency:build-classpath -Dmdep.outputFile=<file>`) |
| `T02DaoProbe.java` | The Java side: prints `SCOPE <name> ids=... statements=N` for `any`, `{45}`, `{47}`, `{45,47}`, `{}` and `null` (read-only, rolled back) |
| `t02-green-baseline.out`, `t02-green-after-restore.out` | All cases `MATCH` on the shipped DAO (before and after the falsifiers) |
| `t02-falsifier-d-empty-scope-lists-everything.out` | Falsifier (d): the empty-scope branch runs the "any" query instead of returning an empty list -> the `empty` scope lists every fixture row and issues 1 statement |
| `t02-falsifier-e-drop-is-active.out` | Extra: `pr.is_active = 1` removed from the row filter -> inactive rows are listed (the baseline in that file is itself polluted, which is the point) |


## T03 -- the duplicate guard under two concurrent accepts (P-18, D5)

Two threads, each with its own Hibernate session and transaction (dialect `MySQL8Dialect`, as the application applies it),
call the **real** `PartnerRequestManagerImpl.acceptPartnerRequest` with the real DAOs for two different requests with
the same name. After the guard read each session is held at a barrier for at most 3 s, so that both have read before
either writes whenever the code allows it. Every event is logged with a timestamp. A mutation of the shipped code is
compiled into a directory passed as `PROBE_OVERLAY` (put in front of `marlo-data/target/classes`), so the shipped tree
is never touched.

| File | What it is |
|---|---|
| `t03-duplicate-probe.py` | Orchestrator. Scenarios `same-country` (Kenya, Kenya) and `other-country` (Kenya, Ghana); fixture rows marked `request_source = 'PROBE-T03'` and institutions named `PROBE-T03 ...`, all deleted at the end; refuses unless `SELECT DATABASE()` is `partunit_probe`. Run: `PROBE_MYSQL='<mysql client command with a defaults file>' PROBE_CP="$(cat <classpath file>)" [PROBE_OVERLAY=<dir>] python3 -I t03-duplicate-probe.py` |
| `T03DaoProbe.java` | The Java side: the two sessions, the timestamped event log, the isolation level the session reports, the SQL of the country lock and the guard read |
| `t03-green-baseline.out`, `t03-green-after-restore.out` | Shipped code: one institution, the second session waits for the country lock, then returns `DUPLICATE` naming the first's institution; Kenya and Ghana do not wait on each other |
| `t03-falsifier-a-no-country-lock.out` | (a) the country lock removed: both sessions read, both insert, InnoDB reports a deadlock (shared gap locks of the two guard reads block each other's insert) and one session fails with `LockAcquisitionException` instead of `DUPLICATE`. No second institution is written at REPEATABLE-READ |
| `t03-falsifier-b-exists-subquery.out` | (b) the query rewritten as `EXISTS`, country lock kept: the subquery reads the snapshot, the second session does not see the first's committed headquarters row and a second institution is created |
