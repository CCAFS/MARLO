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
