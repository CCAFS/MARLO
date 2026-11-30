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


## T08 -- live proof on `partunit_probe` (the running application, not a unit test)

MARLO ran from `scripts/run-marlo-java17.sh` with `marlo-dev.properties` pointing at `partunit_probe` (restored to the
original after the run). Browser steps: Playwright, 1280 px, driven after the page JS initialised. HTTP steps: the
scripts below, which refuse unless `SELECT DATABASE()` is `partunit_probe`. To re-run a script, copy `t08-lib.py` to
`lib.py` next to it, and put a shell wrapper named `m` there that runs the mysql client with a defaults file (credentials
never in the command line). Step 5 runs as `probe-t08-dm45b`, which `t08-setup.sql` does not create: the file records it as a
commented replacement block reconstructed from the DB state (the sibling `probe-t08-dm45` was deactivated; why was not
recorded), so a fresh re-run must apply that block first. Step 4's "step 4b" pointer was never backed by a run. Marked rows: users `probe-t08-*@example.invalid`, requests `PROBE-T08`, names `T08 probe*`.

| Step | Result | Evidence |
|---|---|---|
| Setup | users, requests, offices, MARLO mode for 45 | `t08-setup.sql`, `t08-fixtures.py`, `t08-fixtures-47b.py` (fresh unit-47 rows for the falsifier's green repeat), `t08-ids.json` |
| 1 Config loads, four JSON routes answer | PASS | `t08-s1-routes-config.out`, again on the rebuilt server `t08-s1-routes-config-after-restore.out` |
| 2 Render probe (`A <b>B</b>` shown as text; both shells parse) | PASS | `t08-s2-duplicate-markup-as-text-1280.png`; text in `t08-s2-s3-s7-decisions.out` |
| 3 CRP-Admin of 45: menu, list of 45 only, accept, reject, edit, accept offices, reject offices, all on the admin route | PASS | `t08-s3-admin45-list-1280.png`, `t08-s3-accept-confirm-1280.png`, `t08-s3-after-accept-1280.png`, `t08-s3-reject-dialog-1280.png`, `t08-s3-edit-form-1280.png`, `t08-s3-after-offices-1280.png`, `t08-s2-s3-s7-decisions.out` |
| 4 Crafted POST for 47 as admin of 45 | PASS (green); falsifier red then green | `t08-s4-crafted-47-refused.out`; red `t08-s4-falsifier-red-scope-any.out` with `t08-s4-falsifier-mutation.patch`; green `t08-s4-falsifier-green-after-restore.out` |
| 5 DM-only user, plus the `addPartner.do?requestID=abc` amendment | PASS | `t08-s5-dm-only.out`; persona measured by SELECT in `t08-s5-dm-persona.out` (user `probe-t08-dm45b`: one active membership in 45, role DM only, no CRP-Admin, only `crp:{0}:admin:canAcess`) |
| 6 Superadmin: global list, chips, unit filter, mixed office group, decides 47 | PASS | `t08-s6-superadmin.out`, `t08-s6-superadmin-global-list-1280.png`, `t08-s6-superadmin-filter-47-1280.png` |
| 7 Duplicate refused with the message | PASS | `t08-s7-duplicate-refused-1280.png`, `t08-s2-s3-s7-decisions.out` |
| 8 Alerts (mail log) | PASS | `t08-s8-alerts-unit45.out`, `t08-s8-alerts-unit47.out` |
| 9 CLARISA mode hides the entry after re-login | PASS | `t08-s9-clarisa-mode-entry-hidden.out` (script `t08-s9-s10.py`) |
| 10 `crp_admin_active=false`: no entry, alert to support only | PASS | `t08-s10-admin-area-off.out` (script `t08-s9-s10.py`) |
| SEC-005 GET on every decision route | PASS | `t08-sec005-get-nothing-written.out` |
| Defect found by the live run | fixed under T07 rework `3944ce7b1c` | `t08-defect-1-macro-parse.patch` (a `/>` that must be `/]` in `institutionRequestMacro.ftl`; the pin tests were text-only and never parsed the macro) |

**Falsifier (step 4).** `BaseAction.buildReviewerScope` returned `ReviewerScope.any()` for everyone (patch file above),
rebuilt and restarted: the admin of 45 rejected a unit-47 request (`outcome: done`), accepted a unit-47 office request,
fingerprint `CHANGED`, no WARN. The file was restored (`git diff` empty), rebuilt and restarted: all five decisions for
unit 47 answer `notAuthorized`, fingerprint unchanged, five WARN lines. The mutation was never committed.

**Observations, not defects of this spec.**
- A GET without parameters on `editPartnerRequest.do` logs an ERROR ("could not read the posted fields of request
  null") before the non-POST refusal; the stack names the reviewer interceptor only as a frame. Pre-existing behaviour.
- The "403" result is rendered with HTTP 200 and the "Forbidden!" page (design P-37).
- In CLARISA mode the entry is hidden, but the admin route typed by hand still lists the unit's pending requests
  (step 9). That matches the documented FN-009 leftover behaviour.
- Step 8's first line in `t08-live-probe.py` lists administrators by SQL without `crp_admin_active`; step 10 prints the
  admin-area-honouring count (0) separately.
- Accepting two office requests for the same country in one batch closes the second as `acepted=0` with "location
  already exists" (existing `SKIPPED_EXISTING` behaviour).

**Owner confirmation (HITL) of the screenshots is pending** and is not part of this evidence.

## T11 -- live re-check after T10 (superadmin review screen removed), `partunit_probe`

Same setup as T08 (`marlo-dev.properties` pointed at `partunit_probe`, restored and `cmp`-verified afterwards; server stopped).
Fixtures added: two pending unit-45 request pairs marked `PROBE-T11` (`t11-fixtures.py`): originals 5376 / 5378, copies 5377 / 5379.
Sessions: `probe-t08-admin45` and the superadmin (logged in by HTTP, session cookie handed to the browser; login never printed). Screenshots 1280 px, taken after `networkidle` plus a wait for the page JS.

| Step | Result | Evidence |
|---|---|---|
| 1 Stack starts (Struts config loads) | PASS | `t11-s1-startup.out` |
| 2 Admin of 45: list shows only unit 45 (6 partner + 2 office requests), no unit chip, no unit filter (filters: search and All / Partners / Offices only); a decision stays on the admin screen | PASS, with observation 1 | `t11-s2-admin45-list-1280.png`, `t11-s2-admin45-reject-dialog-1280.png`, `t11-s2-admin45-after-reject-1280.png`; DB `t11-db-state.out` (5377 `is_active=0`, `acepted=0`) |
| 3a System Admin shows no *Request Institutions* | PASS | `t11-s3-system-admin-menu-1280.png` (entries: Target Units, Locations, Notifications, Emails on track, PTF Parameters, Bulk Replication, Global Unit Management, MARLO Messages Management) |
| 3b `/superadmin/marloInstitutions.do` | PASS: HTTP 404, Tomcat "There is no Action mapped for namespace [/superadmin] and action name [marloInstitutions]" (also for `?crp=AICCRA`) | `t11-s3-http-routes.out`, `t11-s3-removed-route-404-1280.png` |
| 3c Superadmin: Admin -> *Request Institutions* lists the session unit (45) only, a decision works and returns to the admin route | PASS | `t11-s3-superadmin-admin-screen-1280.png`, `t11-s3-superadmin-reject-dialog-1280.png`, `t11-s3-superadmin-after-reject-1280.png`; `t11-db-state.out` (5379 `is_active=0`, `acepted=0`) |
| 4 Duplicate message renders as text (`t08 A <b>B</b>` shown escaped, no `<b>` element in the note; request stays pending) | PASS | `t11-s4-accept-confirm-1280.png`, `t11-s4-duplicate-message-as-text-1280.png`; note `innerHTML` is `t08 A &lt;b&gt;B&lt;/b&gt; (institution ID 11957) already exists ...` |

**Observation 1 (settled by design).** Each request's detail block on the admin screen keeps its read-only *Unit: AICCRA* row (`institutionRequestMacro.ftl`, key `marloRequestInstitution.ui.unit`). This is intended: `design.md` § 20 lists "Each card's 'Unit' detail row (pre-existing, P-22)" under *Kept*; only the chip and the filter were removed.

**Owner confirmation (HITL) of the T11 screenshots, together with T08's, is pending** and is not part of this evidence.

## T12 -- live re-check of decisions and alerts after T09 / T10, `partunit_probe`

Same setup as T08 / T11 (`marlo-dev.properties` pointed at `partunit_probe`, restored and `cmp`-verified; server stopped).
Browser: Playwright, 1280 px, driven after `networkidle` plus a wait for the page JS; session logged in as `probe-t08-admin45`.
Fixtures (`t12-fixtures.py`, ids in `t12-ids.json`, marked `PROBE-T12` / `T12 probe`): partner request pair 5380 / 5381
(unit 45, France, no active institution of that name); office hosts 11998 (accept) and 11999 (reject), three requested
countries each (Kenya, France, United Kingdom): requests 5382-5384 and 5385-5387.

| Step | Result | Evidence |
|---|---|---|
| 1 Accept a non-duplicate partner request: one institution, one HQ location, request closed as accepted, page stays on the admin route with the success message | PASS: institutions 10999 -> 11000, locations 11317 -> 11318 (institution 12000, location 13011, `is_headquater=1`); 5381 `is_active=0 acepted=1 institution_id=12000`, original 5380 closed | `t12-s1-accept-confirm-1280.png`, `t12-s1-after-accept-1280.png`, `t12-s1-s2-db-state.out` |
| 2a *Accept selected* with 2 of 3 rows checked | PASS: 5382 / 5383 `acepted=1`, locations 13012 / 13013 created, 5384 (unchecked) still pending; admin route | `t12-s2-accept-selected-checked-1280.png`, `t12-s2-accept-selected-confirm-1280.png`, `t12-s2-after-accept-selected-1280.png` |
| 2b *Reject selected* with 2 of 3 rows checked (requester notification unticked) | PASS: 5385 / 5387 `is_active=0 acepted=0`, 5386 (unchecked) still pending; admin route | `t12-s2-reject-selected-checked-1280.png`, `t12-s2-reject-selected-dialog-1280.png`, `t12-s2-after-reject-selected-1280.png` |
| 3 Alerts from a partner request and a country-office request of a unit-45 user, judged from `email_logs` | PARTNER alert PASS (id 18288); the office alert (id 18287) is superseded by the T13 redo (wrong parameter, empty country). Both: To = the unit's administrators, CC = support, BCC NULL, link `/admin/AICCRA/marloInstitutions.do`, text "Review the request in the Institutions list" | `t12-s3-alerts-unit45.out` (script `t12-s3-alerts-probe.py`; real addresses redacted) |

Notes: step 3's partner alert (id 18288) stands. Its office alert (id 18287) is **superseded by T13**: that run posted the parameter
`countries=113`, but `RequestCountryOfficeAction.prepare()` reads `countriesID=<ISO alpha-2>`, so the office subject shows an empty
country `()`. The corrected office alert is in T13 below (`t13-s3-office-alert.out`); `t12-s3-alerts-probe.py` now sends `countriesID`.

## T13 -- live check of the review shell's own messages, and the office alert redone (`partunit_probe`)

Same setup as T08 / T11 / T12 (`marlo-dev.properties` pointed at `partunit_probe`, restored and `cmp`-verified; server stopped). Browser:
Playwright, 1280 px, session `probe-t08-admin45`. Fixtures: `t13-fixtures.py` (marked `PROBE-T13` / `T13 probe`).

| Step | Result | Evidence |
|---|---|---|
| Red 1a: shell without `[#assign prqOwnMessages = true /]` (edited in the running Cargo webapp only), normal accept | The misleading toast appears: "The Information was correctly saved. Please keep in mind that the fields highlighted below are missing or incorrect." | `t13-red-1a-accept-confirm-1280.png`, `t13-red-1a-after-accept-1280.png`, `t13-red.out` |
| Red 1b: duplicate refusal for an active institution named `T13 <img src=x onerror="window.__xss=1">` (id 12001) | `window.__xss` undefined; `#generalMessages img[onerror]` = 0; document `img[onerror]` = 0. The hidden `<li id="message" class="error">` holds the name already HTML-escaped (`&lt;img ... &gt;`), so the `escape="false"` sink did not execute it. Second safeguard: `global.js` `showNotificationMessages()` reads an error `<li>` with `.html()`, but the `"error"` case of `notifyErrorMessage` is empty, so no error toast is ever built. Not exploitable on this path; the opt-out still removes the misleading toast and the hidden duplicate of the message | `t13-red-1b-xss-refusal-1280.png`, `t13-red.out` |
| Green 1a: shell restored (`cmp` identical), normal accept | No misleading toast; `#generalMessages` empty; inline success note | `t13-green-1a-after-accept-1280.png`, `t13-green.out` |
| Green 1b: same duplicate refusal (request 5393 still pending) | Inline warning note shows the name as text; `window.__xss` undefined; no `img[onerror]` in the DOM | `t13-green-1b-xss-refusal-1280.png`, `t13-green.out` |
| Step 3 redo: country-office request of a unit-45 user, `countriesID=GB` through `/requestCountryOffice.do` | `partner_requests` 5134 -> 5135 (one office request, id 5396, unit 45, loc_element 80); `email_logs` 18291: subject `[AICCRA] Add office location (GB) to T13 probe office host (no offices)`, To = the unit's administrators, CC = support, BCC NULL, link `/admin/AICCRA/marloInstitutions.do`, "Review the request in the Institutions list" | `t13-s3-office-alert.out` (script `t13-s3-office-alert-probe.py`; real addresses redacted) |

Notes: the XSS fixture institution 12001 stays in `partunit_probe` (with pending request pair 5392 / 5393). Other T13 rows: 12002 / 12003 (accepted
normal requests, closing pairs 5390 / 5391 and 5394 / 5395), 12005 (office host), office request 5396. Institution id 12004 has no row: it is an
auto-increment gap, not a missing fixture. "`#generalMessages` empty" means the first `<section id="generalMessages">` of `generalMessages.ftl` (the
hidden message list); the second section with the same pre-existing id always holds the `displayNone` alert shell. In the red/green PNGs, the
"Debug Mode" list renders only outside production and is not part of the measured section. The office-alert To list matches the unit-45
administrators measured in `t12-s3-alerts-unit45.out` on the same database.

## T14 -- live check that other pages keep the global messages (`partunit_probe`)

Same setup as T08 / T11 / T12 / T13 (`marlo-dev.properties` pointed at `partunit_probe`, restored and `cmp`-verified; server stopped). Browser:
Playwright, 1280 px, local superadmin. Each measure is taken after the post-save page load and after `global.js` ran
`showNotificationMessages()`. "Hidden list" = `<ul class="messages" style="display: none;">` in the first `section#generalMessages`.

| Step | Result | Evidence |
|---|---|---|
| 1 Normal save, Cluster Description, project 102076, phase 431 | PASS. Hidden list present, 1 `li class="success"` = `message:The Information was correctly saved.`; green toast "The Information was correctly saved." | `t14-1-description-save-success-1280.png`, `t14-global-messages.out` |
| 2 Save with required fields empty (same section; `challengesSolutions` was already empty in the data, then `clusterType`) | PASS. Hidden list present, 1 `li` = `input-project.projectInfo.challengesSolutions: Required Field`; warning toast "The Information was correctly saved. Please keep in mind that the fields highlighted below are missing or incorrect." | `t14-2-description-missing-fields-1280.png`, `t14-global-messages.out` |
| 3 Different kind of page: superadmin PTF Parameters, Save with no edits | PASS. Hidden list present, 1 `li` = `message:The Information was correctly saved.`; green toast; no FreeMarker error; `custom_parameters` fingerprint unchanged (1662 rows, same md5). GET of `/admin/AICCRA/management.do`: hidden list present, 0 `li` | `t14-3-superadmin-parameters-save-1280.png`, `t14-global-messages.out` |
| 4 Control: `/admin/AICCRA/marloInstitutions.do` | PASS. No hidden list (0 in the DOM, 0 in the server HTML); the alert shell stays `displayNone` | `t14-4-control-marloinstitutions-1280.png`, `t14-global-messages.out` |

Notes: server HTML counts of the hidden list: marloInstitutions 0; management, marloParameters, description 1 each. Rows left in
`partunit_probe`: `projects_info` 23242 (phase 431) gains `challenges_solutions` "T14 probe text: ..." and cluster type 1 (Country).
