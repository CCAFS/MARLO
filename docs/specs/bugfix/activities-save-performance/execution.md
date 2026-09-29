# Project Activities Save Performance And Future-Phase Duplication — Execution Log

## Document Control

| Field | Value |
|---|---|
| **Spec Path** | `bugfix/activities-save-performance` |
| **Spec ID** | BUG-ACTIVITIES-SAVE-001 |
| **Approval Mode** | `gated` (inherited from `proposal.md`) |
| **Branch** | `bugfix/activities-save-performance`, branched from `staging` (`ceae5507a4` is an ancestor; verified with `git merge-base --is-ancestor`) |
| **Started** | 2026-09-29 |
| **Leader model** | Opus 5.5 (T1) |
| **Implementer / Reviewer** | `akili-implementer` (`sonnet`, T2) / `akili-reviewer` (`opus`, T3) |
| **Budget (tripwire)** | 10 tasks · ≈ 790 LOC · ≈ 14 review rounds (`design.md` §17, revised in `tasks.md` §9) |

### Pre-flight (2026-09-29)

- Branch from `staging`: verified. Only one worktree exists and no other AKILI session is active.
- JDK 17: `/Library/Java/JavaVirtualMachines/jdk-17.jdk/Contents/Home`.
- MySQL 8.0.43 on `/tmp/mysql.sock` is up. `aiccradb1`–`aiccradb4` are present; `aiccradb_actsave` does not exist yet.
- Nothing is listening on port 8080 and no `cargo:run` process is running.
- Project 102077 on `aiccradb2`: 9 active activities in phase 429 and 81 in phase 430, so the bug shows in the data.
- **Login:** the app authenticates through Cognito, so no agent can log in headless. User decision (2026-09-29): the user logs in once in Chrome on `localhost:8080`, and the Implementer drives the saves through that session.
- **Serialization:** T01, T03 and T08 have no dependencies, but they run one at a time. `run-marlo-java17.sh` deletes `target/`, which collides with T03's compile, and T08 writes to the DB that T01 measures.

## Task Execution History

### BUG-ACTIVITIES-SAVE-001-T01 — Baseline and reproduction on the throwaway copy — PASS

#### Attempt 1 — 2026-09-29 — Reviewer `FAIL`

- **Implementer:** `akili-implementer` (sonnet), effort medium, skill `systematic-debugging`. It ran in two legs, and the user logged in through Cognito in Chrome between them.
- **Files changed:** no tracked file. Gitignored `marlo-dev.properties`: `mysql.database` went from `aiccradb2` to `aiccradb_actsave`. On the local MySQL instance: new schema `aiccradb_actsave`, and `SET GLOBAL log_bin_trust_function_creators=1` (still on).
- **Implementer result:** falsifier not triggered, and the bug reproduced. Each save added +9 rows per phase in 430–443. Writes counted: 11,758 per unchanged save 2 and 11,760 per edit. Wall time was 47.5 / 53.6 / 59.7 s.
- **Evidence re-run (Leader-inline):** `VERIFIED`. Final per-phase counts are 429=9, 430=162, 431/432=90, 433–443=99, all equal to the record. `general_log`=0, the app returns 302, and the tree is clean.
- **runtime events:** none. Chrome extension disconnects were handled inside the attempt; one wall time was discarded.
- **Reviewer (`akili-reviewer`, opus) — FAIL (issue list condensed here; the full report went verbatim to attempt 2):**

> 1. Write counts include `Prepare` rows (138 = 126 Execute + 12 Prepare; 11,620 = 11,610 Execute + 10 Prepare) — violates NF-002 / AC-08; recount with `command_type` in (`Execute`,`Query`).
> 2. The record never shows the commands that produced its numbers (grep patterns, per-phase SQL, link SQL, log scripts) — violates T01 "Done when" and §1 "Run record"; inline them in `execution.md` §T01.
> 3. Repeats 1–2 were snapshotted only before save 1 and after save 2, so "+9 per single save" is inferred; the direct evidence is 126 `Execute insert into activities` per save-2 log — violates the T01 Falsifier wording; cite it, soften the overclaim.
> 4. The AC-08 baseline data state is not recorded (no link count after edits; the Leader's 112,432 uses `da.id_phase` vs the record's `a.id_phase`) — violates AC-08 "on the same data" and design §12; record the state per edit with its query, and state how T10 compares like for like.
> ADVISORY: stale "+4 per phase" notes in `leg2/`; `general_log` is global, so record `SHOW PROCESSLIST` (a possible cause of the 56.5K/62.4K split); P-6 range includes the cold run; revert `log_bin_trust_function_creators` at teardown.

- **Leader adjudication:** all four issues are in scope and can be fixed from the logs already captured, with no new saves. Issue 1's "in `execution.md`" is met by the Leader transcribing the record, following the brief. Effort for attempt 2 goes up to high.

#### Attempt 2 — 2026-09-29 — Reviewer `PASS`

- **Implementer:** the same worker resumed by message, effort high. The record was rewritten from the existing `leg2/` logs, and no new saves were run.
- **Files changed:** no tracked file. The run record (scratchpad) is transcribed below.
- **Implementer result:** Execute-only write metric: 11,736 on every unchanged second save and 11,737 on every edit, zero variance. Each second save shows 126 `Execute insert into activities` (9 × 14 phases). All commands are inlined. The AC-08 state is recorded per edit.
- **Evidence re-run (Leader-inline):** `VERIFIED`. The Leader counted `Execute` rows matching `(insert into|update) (activities|deliverable_activities)` in each TSV: `repeat{1,2,3}_save2` gave 11,736 each and `edit{1,2,3}` gave 11,737 each. The password is redacted in the record.
- **runtime events:** none.
- **Reviewer (`akili-reviewer`, opus) — PASS:** all four attempt-1 issues are closed, and the key counts were re-checked against the TSVs. Two recorded gaps do not block "Done when" or AC-08 as T10's baseline: the link counts after edits 1–2, and `SHOW PROCESSLIST`. The write total is table-filtered and has zero variance across six runs.
- **ADVISORY (4R — recorded, not gating):**
  - *Reliability:* the 34,191 / 40,125 split in the all-Execute total is app-internal, not a logging artifact. It moves in step with the `deliverable_activities` insert/update mix: 11,481 / 129 on edits 1 and 3, 9,675 / 1,935 on edit 2. So T10 must compare the write total and the insert/update mix separately, and must never use the all-Execute total as a single baseline. The record's "pooled connection / background thread" explanation is superseded by this.
  - *Readability:* the `grep -iv "deliverable_activities|activities_titles"` stage in the counting pipeline is a no-op on macOS BRE. The counts are unaffected. `log_disable_and_read.sh` in the record shows an `IFS` join, while the file on disk uses a loop; the two behave the same.
  - *Risk:* the teardown items are recorded below as an open item.

#### Final — `PASS` (2 attempts)

- **Requirements covered:** AC-01, the red half: every second unchanged save inserts 126 activity rows and rewrites links (`Execute update deliverable_activities` 1,935 plus about 9.7 K inserts). AC-08 baseline: 11,737 write statements per one-field edit, on the recorded state. P-6 is settled.
- **P-6 (latency) settled:** warm save latency for project 102077 / phase 429 is **47.5–59.7 s**, and it rises as duplicates accumulate. The cold first save (40.6 s) was discarded. Design §16 P-6 can move from `UNVERIFIED` to verified at the next design touch; this record is its citation.
- **Decisions made:**
  - Measurement ran through the user's Chrome session, because login goes through Cognito (user decision).
  - The NF-002 metric is Execute-only INSERT/UPDATE on the two tables. `Prepare` / `Close stmt` rows are excluded. **T10 must count the same way.**
  - T10 must compare on a **fresh copy of `aiccradb2` replaying the same sequence**. The T01 saves inflated `aiccradb_actsave` (phase 430: 81 → 162), so its current state is not the baseline state.
- **Issues encountered:** the Chrome extension disconnected in repeat 3, and that save's wall time was discarded. A leg-1 `GROUP_CONCAT` checksum was truncated and replaced with file-based ids. The restore needed `SET GLOBAL log_bin_trust_function_creators=1`.
- **Final verification:** re-run `VERIFIED`, Reviewer `PASS`. `git status` shows only this log.

#### Open item — local environment teardown (after T10, or when the user asks)

1. Restore `mysql.database=aiccradb2` in `marlo-web/src/main/resources/config/marlo-dev.properties`. It is currently `aiccradb_actsave`.
2. `SET GLOBAL log_bin_trust_function_creators=0` on the local MySQL instance.
3. `DROP DATABASE aiccradb_actsave` (and `marlo_actsave_nogu45`, once T08/T09 create it).
4. The 1.05 GB dump `aiccradb2_dump.sql` lives in the session scratchpad, which does not persist. T10 recreates its fresh copy from `aiccradb2` directly.

#### T01 run record (transcribed verbatim from the Implementer's record)

#### BUG-ACTIVITIES-SAVE-001-T01 — Baseline and reproduction run record

**Attempt 2 (rework).** Attempt 1 failed review on three points: write counts included JDBC `Prepare`
rows alongside `Execute` rows; the counting commands and query bodies were not inlined; and the
AC-08 edit-baseline state (in particular the link count) was not recorded at each edit, and used a
different phase filter than the one already cited elsewhere. All three are corrected below **from
the general_log TSVs and DB snapshots already on disk — no new browser saves were run for this
rework.** Where a number cannot be honestly derived from what is on disk (the link count immediately
after edit 1 and after edit 2), that gap is stated plainly rather than reconstructed.

Spec: `docs/specs/bugfix/activities-save-performance`. Throwaway DB: `aiccradb_actsave` (dump/restore
copy of `aiccradb2`). Project 102077, phase 429 (AWPB 2026, GU 45 AICCRA), phase range 429–443.
App: `./scripts/run-marlo-java17.sh`, `http://localhost:8080/marlo-web/`.
Activities URL: `http://localhost:8080/marlo-web/clusters/AICCRA/activities.do?edit=true&phaseID=429&projectID=102077`
(equivalently under `/projects/AICCRA/...` or `/ai/AICCRA/...` — `clusters`/`ai` Struts packages
`extend="projects"` with no overrides).

No code was changed in this task. `git status --short` at the end shows only the pre-existing
untracked `docs/specs/bugfix/activities-save-performance/execution.md` (from an earlier task).

##### Leg 1 — environment setup

- Helper `<scratchpad>/mysql.sh` (password never repeated in this record; it is read once from
  `marlo-web/src/main/resources/config/marlo-dev.properties` and set as `MYSQL_PWD` inside the script):
  ```bash
  #!/bin/bash
  export MYSQL_PWD="<redacted — see marlo-dev.properties mysql.password>"
  exec /usr/local/mysql/bin/mysql --socket=/tmp/mysql.sock -u root "$@"
  ```
- `mysqldump --routines --triggers --single-transaction --set-gtid-purged=OFF aiccradb2 > aiccradb2_dump.sql`
  (~1.05 GB). Restore required `SET GLOBAL log_bin_trust_function_creators=1` (one routine lacked a
  determinism declaration). **This is a MySQL-instance-wide setting and is still ON** — see Teardown.
- Row-count parity verified: `activities` 36542 = 36542, `deliverable_activities` 1462766 = 1462766.
- `marlo-dev.properties`: `mysql.database` changed from `aiccradb2` (original) to `aiccradb_actsave` —
  see Teardown to restore.
- App started in background; health check `curl -s -o /dev/null -w "%{http_code}"` → `302`.
- `aiccradb1`–`aiccradb4` were never opened for write, only listed via `SHOW DATABASES`.

###### Before-snapshot (once, general_log OFF), project 102077, phases 429–443

Query (`q_per_phase_counts.sql`):
```sql
SELECT id_phase, COUNT(*) AS active_activities
FROM aiccradb_actsave.activities
WHERE project_id = 102077 AND is_active = 1 AND id_phase BETWEEN 429 AND 443
GROUP BY id_phase
ORDER BY id_phase;
```

| id_phase | active activities |
|---|---|
| 429 | 9 |
| 430 | 81 |
| 431 | 9 |
| 432 | 9 |
| 433–443 | 18 each |

Link query (`q_link_ids.sql`, filters on the **activity's own** `id_phase` via the join — call this
**Filter A** throughout this record):
```sql
SELECT da.id
FROM aiccradb_actsave.deliverable_activities da
JOIN aiccradb_actsave.activities a ON a.id = da.activity_id
WHERE a.project_id = 102077 AND da.is_active = 1 AND a.id_phase BETWEEN 429 AND 443
ORDER BY da.id;
```
Active links under Filter A: **23,311**. Full sorted id list saved to `<scratchpad>/before_link_ids.txt`.

`deliverable_activities` also carries its **own** `id_phase` column (not always equal to its
activity's phase — this is exactly the phase-mismatch defect FN-006/MIG-003 describes). Call
filtering on this column directly **Filter B**:
```sql
SELECT da.id
FROM aiccradb_actsave.deliverable_activities da
JOIN aiccradb_actsave.activities a ON a.id = da.activity_id
WHERE a.project_id = 102077 AND da.is_active = 1 AND da.id_phase BETWEEN 429 AND 443
ORDER BY da.id;
```
Filter A and Filter B differ because a mismatched link can fall inside one phase window and outside
the other. **Every count in this record uses Filter A unless stated otherwise** — that was attempt
1's unlabeled choice, which is why it didn't match a Filter‑B figure cited elsewhere (see AC-08
section below for the reconciliation).

The attempt-1 DB-side `MD5(GROUP_CONCAT(id))` checksum is **not trustworthy**: `GROUP_CONCAT`
silently truncates at `group_concat_max_len` (default 1024 bytes) once the id list passes a few
hundred rows, so every later snapshot's DB-side checksum collided on the same truncated prefix. The
**file-based checksum** (`md5` of the full sorted id list, one id per line) does not have this
problem and is what backs every id-count claim below.

##### Leg 2 — general_log methodology (scripts, verbatim)

`log_enable.sh` (truncates and turns general_log on, prints the enabling connection's own thread id
so it can be excluded on read-back):
```bash
#!/bin/bash
SCRATCH="<scratchpad>"
"$SCRATCH/mysql.sh" -N -e "
SELECT CONNECTION_ID();
SET GLOBAL general_log=0;
TRUNCATE TABLE mysql.general_log;
SET GLOBAL log_output='TABLE';
SET GLOBAL general_log=1;
"
```

`log_disable_and_read.sh <exclude_thread_ids...>` (turns general_log off, dumps every row except the
given thread ids, three columns: `thread_id`, `command_type`, `argument`):
```bash
#!/bin/bash
SCRATCH="<scratchpad>"
EXCLUDE_LIST="$(IFS=,; echo "$*")"
[ -z "$EXCLUDE_LIST" ] && EXCLUDE_LIST="-1"
"$SCRATCH/mysql.sh" -e "
SET GLOBAL general_log=0;
SELECT thread_id, command_type, LEFT(argument,200) AS argument
FROM mysql.general_log
WHERE thread_id NOT IN ($EXCLUDE_LIST)
ORDER BY event_time;
"
```

Sequence per measured save: `log_enable.sh` → browser Save click → wait for the redirect/GET to
finish → `log_disable_and_read.sh <thread_id>` → count.

**Attempt-1 defect and its fix.** Attempt 1 counted rows by grepping the `argument` text for
`insert into`/`update`, over **all** rows regardless of `command_type`. The JDBC driver logs a
`Prepare` row and later a `Close stmt` row for every server-side prepared statement in addition to
the `Execute` row that actually runs it, and the grep matched the SQL text inside `Prepare` rows too
— double-counting every write statement whose driver-side statement handle wasn't cached. **Fix:**
filter `command_type='Execute'` first, *then* grep the argument. Exact commands used for every count
in this record:
```bash
# Execute-only rows, activities table (insert or update, excluding deliverable_activities/activities_titles)
awk -F'\t' '$2=="Execute"' <file>.tsv | grep -iE "insert into activities|update activities" \
  | grep -iv "deliverable_activities|activities_titles" | wc -l

# Execute-only rows, deliverable_activities table
awk -F'\t' '$2=="Execute"' <file>.tsv | grep -iE "insert into deliverable_activities|update deliverable_activities" | wc -l

# command_type distribution (sanity check / Prepare-vs-Execute breakdown)
cut -f2 <file>.tsv | tail -n +2 | sort | uniq -c
```

**Scope caveat (advisory, not fully closed).** `general_log` is instance-global; only the harness's
own enabling/reading connection thread ids are excluded, and the counting commands above do not
filter by schema/database. Nothing in this record proves the app was the sole other client of the
MySQL instance during each window — `SHOW PROCESSLIST` was **not** captured before each run and
cannot be reconstructed retroactively without re-running saves, which this rework was told to avoid.
This is recorded as a known gap (see Not Done), not papered over.

##### 3 × (two unchanged saves)

Per-phase active `activities` rows, project 102077 (query above):

| id_phase | before | after repeat 1 | after repeat 2 | after repeat 3 |
|---|---|---|---|---|
| 429 | 9 | 9 | 9 | 9 |
| 430 | 81 | 99 | 117 | 135 |
| 431 | 9 | 27 | 45 | 63 |
| 432 | 9 | 27 | 45 | 63 |
| 433–443 (each) | 18 | 36 | 54 | 72 |

Each repeat (2 saves) added exactly **+18** per phase in 430–443 (aggregate before/after evidence).

**Direct per-save-2 evidence for the falsifier** (this is what actually settles it, not the
aggregate deltas above): every one of the three save-2 general_log captures shows **exactly 126**
`Execute insert into activities` rows, and **zero** `Execute update activities` rows:

| Repeat | `Execute insert into activities` | `Execute update activities` |
|---|---|---|
| 1 | 126 | 0 |
| 2 | 126 | 0 |
| 3 | 126 | 0 |

126 = 9 activities × 14 phases (430…443 inclusive). This is a fresh INSERT into **every** target
phase on **every** unchanged save — the falsifier condition ("adds no rows") is directly and
identically refuted three times, at the statement level, not just via before/after row counts.
Current-phase (429) activity rows are never re-inserted (0 updates too — Hibernate's own dirty
checking skips the UPDATE when nothing changed on that row), so the reproduction is precisely
"future copies duplicate, current phase does not," matching the bug description.

Active `deliverable_activities` links (Filter A) / distinct ids:

| Snapshot | count | new ids added vs previous | ids removed vs previous |
|---|---|---|---|
| before | 23,311 | — | — |
| after repeat 1 | 42,402 | 19,221 | 130 |
| after repeat 2 | 61,494 | 19,092 | (net matches) |
| after repeat 3 | 80,586 | 19,092 | (net matches) |

Ids are both added *and* removed on an "unchanged" save — confirming the second defect (deactivate
and re-insert links even when nothing changed), independent of the phase-duplication defect above.

**Falsifier: NOT triggered**, on both the aggregate and the per-statement evidence.

###### Statement counts — second save of each repeat, Execute-only (corrected)

| Repeat | `Execute` insert/update `activities` | `Execute` insert/update `deliverable_activities` | **Write total (NF-002 metric, Execute only)** | All `Execute` rows (writes + reads) |
|---|---|---|---|---|
| 1 | 126 | 11,610 (9,675 ins + 1,935 upd) | **11,736** | 40,124 |
| 2 | 126 | 11,610 (9,675 ins + 1,935 upd) | **11,736** | 40,124 |
| 3 | 126 | 11,610 (9,675 ins + 1,935 upd) | **11,736** | 40,124 |

**NF-002 metric: zero variance — 11,736 every time, and the all-`Execute` total is also identical
every time (40,124).** The attempt-1 figure of 11,758 (and ~62.4K) was 22 `Prepare`/`Close stmt`
artifacts per run counted as if they were writes (138−126=12 on `activities`, 11,620−11,610=10 on
`deliverable_activities`); those artifacts track the JDBC driver's statement cache, not the save
logic, and would not track a fix the same way — hence the Reviewer's objection. No disqualifier
applies here: the spread is exactly 0%.

###### Wall time — Navigation Timing duration (ms)

| Save | Duration | Note |
|---|---|---|
| Repeat 1, save 1 | 40,634 | Cold start (first request after app boot) — discarded per the warm-vs-cold rule |
| Repeat 1, save 2 | 47,541 | measured |
| Repeat 2, save 1 | 53,354 | measured |
| Repeat 2, save 2 | 53,649 | measured |
| Repeat 3, save 1 | unreliable | Chrome extension disconnected mid-wait during this save; two premature DB checks caught it mid-flight. It completed correctly (see Anomaly note below); only its own wall time is discarded |
| Repeat 3, save 2 | 59,694 | measured |

Warm (non-cold) second-save series: 47,541 / 53,649 / 59,694 ms. Spread = (59,694−47,541)/59,694 =
**20.4%** — under the 30% disqualifier, reportable individually. Rising monotonically across
repeats even though the write-statement count stays exactly flat (11,736 every time) — the added
latency comes from more rows to scan/compare, not more rows written per save; see the P-6 section.

###### Anomaly during repeat 3 (resolved, no data corruption)

Mid-repeat-3 the Chrome extension disconnected twice. Two premature DB checks (taken while the
request was still executing) showed partial progress (+4, then +5 more) that briefly looked like a
broken/partial save. A later check, once the request had genuinely finished, showed the standard
**+9/phase** — the same pattern as every other single save (126 inserts, matches the direct evidence
table above). Nothing was corrupted: no activity was deleted (`On going Activities` list checked
directly — all 9 activities present throughout) and `git status` stayed clean. `leg2/anomaly_note.txt`
and the header of `leg2/repeat3_pre.txt` still contain the original, since-superseded "+4, not one of
the 3 official repeats" reading; both files now carry a correction annotation appended at the end
rather than being rewritten, so the audit trail of what was actually observed in the moment is kept
intact alongside the correction.

##### AC-08 — one-field edit (activity 1.1.3 description), × 3

Each run: expand activity `1.1.3`, append a marker to the end of `Description` (`x1` → `x12` →
`x123`, so each save is a genuine further one-field change), enable general_log, click Save, wait for
completion, disable+read general_log, snapshot DB.

###### Data state at each edit (what's recorded vs. what's a gap)

| Stage | Per-phase `activities` (Filter: table's own `id_phase`) | Active links, Filter A | Active links, Filter B |
|---|---|---|---|
| Before edit 1 (= after repeat 3) | 430=135, 431=63, 432=63, 433–443=72 each | 80,586 | **not captured** |
| After edit 1 | 430=144, 431=72, 432=72, 433–443=81 each | **not captured** | **not captured** |
| After edit 2 | 430=153, 431=81, 432=81, 433–443=90 each | **not captured** | **not captured** |
| After edit 3 (= current DB state, queried just now for this rework) | 430=162, 431=90, 432=90, 433–443=99 each | 111,030 | 112,432 |

**Gap, stated plainly rather than reconstructed:** the active-link count was not snapshotted after
edit 1 or edit 2 — only the per-phase `activities` counts were (those come from `activities` itself,
so there is no filter ambiguity there). Reconstructing the intermediate link counts from the
general_log's aggregate insert/update counts alone is not reliable, because the same total
(11,610 `Execute` writes on `deliverable_activities` for edit 1 vs edit 2, see below) split
differently between inserts and updates in each run (edit 1: 11,481 ins / 129 upd; edit 2: 9,675 ins
/ 1,935 upd) — the net change in *distinct active ids* depends on which specific existing rows each
run's updates hit, which the counts alone don't determine. No number is fabricated for these two
points; T10, which needs a byte-for-byte baseline, should re-create a fresh copy and replay this
exact sequence (3 unchanged saves, 3 one-field edits) with a link-id snapshot after **every** save,
not just before/after the whole sequence.

**Reconciliation of the two filters, on the state that *is* fully captured (current, post-edit-3):**
Filter A (activity's own phase) gives 111,030; Filter B (link's own `id_phase` column) gives
**112,432** — this is the figure cited elsewhere in execution.md, and it now reconciles exactly: it
is Filter B on the same underlying data, not a different measurement. The two filters differ by
1,402 because a mismatched link (own `id_phase` ≠ its activity's `id_phase`, of which there are
72,901 within this project/phase window) only changes the *headcount* when one of its two phase
values falls outside 429–443 while the other falls inside; most mismatches here have both phases
inside the window and so are counted by both filters, just not attributable to the same nominal
phase.

###### Propagation behavior confirmed

Each edit propagated as a **new duplicate copy**, not an in-place update of the existing future
copy: phase 429 (current phase) updates in place; the *newest-id* active copy in phase 430 carries
the edited text, while older active copies in 430 keep the old text (checked directly on DB after
edit 1). This is AC-02's expected green behavior ("must NOT create a second copy") currently being
violated by the bug, exactly as designed to reproduce.

###### Statement counts, Execute-only (corrected)

| Edit | Duration (ms) | `Execute` activities (ins/upd) | `Execute` deliverable_activities (ins/upd) | **Write total (NF-002 metric)** | All `Execute` (writes+reads) |
|---|---|---|---|---|---|
| 1 (`… x1`) | 57,300 | 127 (126 ins + 1 upd) | 11,610 (11,481 ins + 129 upd) | **11,737** | 34,191 |
| 2 (`… x12`) | 57,559 | 127 (126 ins + 1 upd) | 11,610 (9,675 ins + 1,935 upd) | **11,737** | 40,125 |
| 3 (`… x123`) | 57,061 | 127 (126 ins + 1 upd) | 11,610 (11,481 ins + 129 upd) | **11,737** | 34,191 |

Per-save-2-style direct evidence: 126 fresh inserts into `activities` (future phases, same as the
unchanged saves) **plus exactly 1 update** — the current phase's own row, whose description
genuinely changed this time (Hibernate's dirty check fires an UPDATE here, unlike the unchanged
saves).

**Write total (NF-002 metric): zero variance — 11,737 every time.** Clean; no disqualifier. The
"All `Execute`" column shows a real, reproducible split — edits 1 and 3 both land at exactly 34,191,
edit 2 at 40,125 — but this is **not** the NF-002 metric; it is total statements including reads, and
its split is most plausibly explained by the general_log scope caveat above (a pooled connection
being warm/cold, or a background thread) rather than by the save logic itself, since the actual write
counts never move. Not resolved further in this rework (would require `SHOW PROCESSLIST` captured
live, i.e. a new run).

Wall time spread: (57,559−57,061)/57,559 = **0.87%** — clean, ~57.3s average, essentially flat across
all three edits despite the accumulating duplicate volume (contrast with the unchanged-save series,
which does rise — see P-6).

##### Disqualifier summary (corrected)

| Measurement | Spread | Verdict |
|---|---|---|
| Unchanged-save write total (NF-002, Execute-only) | 0% | clean — single number: 11,736 |
| Unchanged-save all-Execute total | 0% | clean — single number: 40,124 |
| Unchanged-save wall time (save 2) | 20.4% | clean — 47.5s / 53.6s / 59.7s (rising trend, not noise) |
| Edit-save write total (NF-002, Execute-only) | 0% | clean — single number: 11,737 |
| Edit-save all-Execute total | 14.8% ((40,125−34,191)/40,125) | exceeds 10% — reported as the bimodal split 34,191/40,125/34,191, not a single number; not the official metric |
| Edit-save wall time | 0.87% | clean — ~57.3s |

##### Final state

- `general_log`: OFF (confirmed: `SELECT @@global.general_log` → 0).
- App: running, health check `302`.
- `git status --short`: only the pre-existing untracked `execution.md`. No tracked-file changes.
- `aiccradb1`–`aiccradb4`: untouched.

##### Teardown (not yet done — recorded for whoever tears this environment down)

- Restore `marlo-web/src/main/resources/config/marlo-dev.properties`: `mysql.database=aiccradb2`
  (currently `aiccradb_actsave`).
- Revert `log_bin_trust_function_creators` to its prior value (currently left at `1`, instance-wide,
  still on) — **not reverted now** per instruction, since flipping instance-wide settings mid-task
  risks affecting anything else running against this MySQL instance.
- Drop/retire `aiccradb_actsave` when no longer needed.

##### P-6 (latency baseline) — settled, with the cold-start caveat separated out

End-to-end save latency, project 102077 / phase 429, on `aiccradb_actsave`: the **warm range is
47.5–59.7 seconds**, rising as accumulated duplicate volume grows across repeats, even though the
write-statement count for a single save never changes (11,736/11,737 throughout) — the added time is
scan/comparison cost over a larger `activities`/`deliverable_activities` footprint, not more writes.
The single cold-start sample (40.6s, first request after app boot) is **faster than every warm
sample**, which is the opposite of what "cold JIT/cache" would predict; it is excluded from the warm
range for that reason and is best read as "the smallest duplicate footprint of the whole session,"
not as a caching effect — the very first save in the session naturally ran with the least prior
duplication.
