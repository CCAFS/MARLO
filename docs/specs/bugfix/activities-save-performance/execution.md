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

### BUG-ACTIVITIES-SAVE-001-T02 — Transaction-mechanics spike — PASS

#### Attempt 1 — 2026-09-29 — Reviewer `FAIL`

- **Implementer:** `akili-implementer` (sonnet), effort high, skills `systematic-debugging` and `error-handling-patterns`. It ran in two legs, and the user logged in again between them.
- **Files changed (temporary, all reverted):**
  - `T02ForcedFailureException.java` (new, marlo-data) and `T02SpikeMode.java` (new, marlo-web);
  - `ActivityManager.java` / `ActivityManagerImpl.java`: the temporary `saveSectionActivitiesSpikeT02`;
  - `ProjectActivitiesAction.java`: the mode switch, the throw in (b) and a marker-only rethrow in `save()`;
  - `logback.xml`: the DEBUG loggers.
  - The sentinel `<scratchpad>/t02-mode`.
  - After the revert, `git status` is clean and the app was restarted on clean code.
- **Implementer result:**
  - (a) The normal save succeeded, with no transaction exceptions.
  - (b) The first activity `2077-23192` was committed across its 14 phases, and the other 8 were never attempted.
  - (c) The outer `@Transactional` with same-instance calls left zero survivors.
  - The falsifier was not triggered, and P-16 is verified.
  - Self-reported gaps: the Spring DEBUG lines never printed, and the filter's rollback path was not exercised, because the Struts global `exception-mapping` absorbs the exception.
- **Evidence re-run (Leader-inline):** `VERIFIED`.
  - Per-phase counts moved from 430=162 / 431–432=90 / 433–443=99 to 172 / 100 / 109. That is +10 per phase, which is (a) 9 + (b) 1 + (c) 0.
  - `count(*) activities where id>42076 and project_id=102077` = 140 = (9+1)×14.
  - The log has `T02-FORCED-FAILURE mode=b` at 12:53:36 and `mode=c` at 12:55:31.
  - The sentinel is gone, the tree is clean, and the health check returns 302.
- **runtime events:** none.
- **Reviewer (`akili-reviewer`, opus) — FAIL (issue condensed; the full report went verbatim to attempt 2):**

> 1. Run (b) is claimed as direct proof that P-7 is refuted, but in (b) Struts absorbed the exception and the filter's `tr.commit()` ran normally, so per-call commit and filter end-of-request commit explain the surviving rows equally — (b) is not discriminating. Violates `.agents/reviewer.md` §3 / T02 Red run + P-7. Reword (b), and cite the discriminating evidence already in the log: `marlo-dev.log:365436-365444` (a Spring `processCommit → doCommit` on return from proxied `saveProject` in the (a) window).
>
> Answers: gap 1 is an honest gap, not a FAIL (the stack above partly fills it). P-16(c) is evidenced for run (c): no `MARLOCustomPersistFilter` ERROR line, zero transaction exceptions in the file, SessionFactory closed normally. (c)'s zero survivors prove a Spring rollback (identity ids, so INSERTs executed; the filter then committed). The (b) placement is faithful. **Gap 2 is a wording correction to DD-8 / §7 / the flow diagram / §11, not a Pivot:** `UnhandledExceptionAction` logs and emails, and the filter's rollback never takes part. The record is missing its snapshot SQL and grep commands verbatim.
>
> ADVISORY: **the T07 Falsifier cannot fire.** `saveActivity` / `deleteActivity` use REQUIRED propagation and there is no `REQUIRES_NEW` / `NESTED` in marlo-data, so a proxied call inside `saveSectionActivities` joins the outer transaction and rolls back with it; DD-11's "never through the proxy" rationale needs the same rewording. T07's Red run says "first two activities committed, recorded in T02", but T02 recorded only the first. The missing DEBUG output is more likely a Log4j 2 API jar without `log4j-to-slf4j` than commons-logging; settle it before T07 relies on it. The P-16(b) bullet says "refuted" and "verified" at once.

- **Leader adjudication:** Issue 1 is in scope and is fixed in the record, with no re-run. Attempt 2 also gets the Q1/Q5 notes: cite the (a)/(c) log evidence, and inline the SQL and grep commands. Effort goes up to xhigh.
  - **The spec corrections are not attempt-2 work.** They are the DD-8 / §7 / diagram / §11 wording, DD-11's proxy rationale, and T07's Falsifier and Red run.
  - The T07 Falsifier cannot fire as written, so T07 cannot be verified as approved. That is a spec gap, so it goes to the user at the T02 continue gate before any edit, following the brief contract's *narrow-never-widen* rule.
  - These are carried as **forward pointers to T07**.

#### Attempt 2 — 2026-09-29 — Reviewer `FAIL`

- **Implementer:** the same worker, resumed. Effort xhigh. Only the record was rewritten; there were no runs, no code changes and no spec edits.
- **Implementer result:**
  - (b) reworded as non-discriminating.
  - The P-7 evidence moved to `marlo-dev.log:365436-365444`, the Spring `doCommit` returning from `$Proxy178.saveProject`.
  - The basis for (c) restated.
  - SQL and greps inlined.
  - DD-8 and T07 moved to "Findings for the Leader".
- **Evidence re-run (Leader-inline):** `VERIFIED`.
  - `sed -n 365436,365444p` shows the stack.
  - `grep -c MARLOCustomPersistFilter` = 6, all shutdown lines.
  - Transaction-exception grep = 0.
  - `Activities.hbm.xml:10` uses the identity generator.
- **runtime events:** none.
- **Reviewer — FAIL (condensed; the full report went verbatim to attempt 3):**

  > Issue 1, Q1 and Q5 closed. New logic error in the run (c) basis, point 4: "if the INSERTs had executed, `max_activity_id` would have moved; it did not" argues the INSERTs never ran — which would make (c) evidence of nothing. `MAX(id)` cannot distinguish the cases; the absence of the already-inserted rows is the proof. Also: line 303 says "already-committed" (should be "already-inserted"), and line 323 says the SessionFactory closed after every run (the log shows run (c) only). Violates T02 Falsifier/Disqualifier. Text fix; no re-run. `AUTO_INCREMENT` would distinguish; record it as a gap if not captured.

- **Leader adjudication:** in scope. The Leader measured the discriminator the Reviewer named, read-only:
  - `information_schema.tables.AUTO_INCREMENT` for `aiccradb_actsave.activities` = **42231**, while `MAX(id)` = 42216.
  - The ids reconcile exactly: the max before (a) was 42076; (a) +126 gives 42202; (b) +14 gives 42216; (c) consumed 14 ids (42217–42230) that do not exist now.
  - InnoDB does not reuse auto-increment values after a rollback, and MySQL 8 persists the counter. So (c)'s INSERTs **ran and were rolled back**.
  - No save has run since (c). The only event after it was the clean restart.
  - This measurement goes to attempt 3 to verify and record. Effort stays at xhigh.

#### Attempt 3 — 2026-09-29 — Reviewer `PASS`

- **Implementer:** the same worker, resumed. Effort xhigh. It fixed the record only: the run (c) point 4 now uses the `AUTO_INCREMENT` discriminator, and lines 303 and 323 are corrected. No runs, code or spec edits.
- **Evidence re-run (Leader-inline):** `VERIFIED`. `AUTO_INCREMENT` = 42231 and `MAX(id)` = 42216, both measured before this attempt. `git status` shows only this log.
- **runtime events:** none.
- **Reviewer — PASS:**
  - Point 4 now reasons the right way round, and the id arithmetic reconciles: 42076 → 42202 → 42216, then (c) used 42217–42230, and the next id is 42231.
  - A stale `information_schema` cache can only under-report, so 42231 is a floor.
  - Rollback by Spring's outer boundary is the only remaining mechanism.
  - Every "Done when" item is met.
  - The Leader's observation is **factually right and non-gating**. The 14 inserts are one copy per future phase (430–443), and the phase-429 row is updated. The Reviewer required that the Leader correct this wording when transcribing, and that is done below, marked `[Leader correction]`.
- **ADVISORY:**
  - *Readability:* the `marlo-dev.log:386729-386729+` citation was malformed. It is corrected in the transcription.
  - *Risk (carried):* the DD-8 / §7 / §11 wording, the T07 Falsifier and the T07 Red run. See the forward pointers below.

#### Final — `PASS` (3 attempts)

- **Requirements covered:** the precondition for NF-004 / AC-10, that a single boundary *can* be all-or-nothing. It is demonstrated by run (c). The requirements §7 success-path row is covered by run (a): no transaction exception, rows persisted.
- **P-16: verified.** DD-11's shape holds:
  - (a) the first `@Transactional` call begins without throwing;
  - (b) a failure inside the outer boundary rolls back everything it wrote, shown in run (c) by 14 inserted-then-rolled-back ids and zero survivors;
  - (c) the filter's end-of-request `commit()` does not throw afterwards: there is no filter ERROR line and zero transaction exceptions in the log.
  - P-7's refutation is supported by the runtime Spring `processCommit → doCommit` stack returning from the proxied `saveProject` (`marlo-dev.log:365436-365444`). Run (b) is consistent with it but does not discriminate.
  - **T07 is unblocked.**
- **Decisions made:**
  - Instrumentation used a runtime sentinel file, so one build and one login served all three runs.
  - (b) needed a rethrow in `save()` for the marker exception only, because the catch-and-continue (DD-8) would otherwise swallow it.
  - `design.md` §16 P-16 got the Leader note that "Done when" requires. This is an execute-time spec edit that records a verification result and does not change what DD-11 decides.
- **Issues encountered:**
  - The Spring transaction DEBUG lines never printed. The cause is unknown; a Log4j 2 API jar without `log4j-to-slf4j` is an untested hypothesis.
  - The filter's own rollback branch is never exercised, because Struts' global `exception-mapping` (`struts.xml:540-546`) absorbs the exception and routes it to `UnhandledExceptionAction`.
- **Final verification:** re-run `VERIFIED` and Reviewer `PASS`. The instrumentation is fully reverted and the app was restarted on clean code (302).

#### Forward pointers → T07 (to be copied into T07's Implementer brief)

1. **DD-8 / §7 / flow diagram / §11 wording.** A failure that leaves the section save does **not** reach `MARLOCustomPersistFilter`. The Struts global `exception-mapping` catches it, and `UnhandledExceptionAction` logs "There was an unexpected exception" (without the request description) and sends the exception email every time on AICCRA (`isAiccra()`). The filter then commits normally. This is not a Pivot: run (c) went through exactly this path and still rolled back fully. **It needs a user-approved wording correction.**
2. **The T07 Falsifier cannot fire as written.** "Calling `saveActivity` through the injected proxy inside `saveSectionActivities` must make (b) leave committed rows" is false: `saveActivity` / `deleteActivity` use REQUIRED propagation, and there is no `REQUIRES_NEW` / `NESTED` in marlo-data, so a proxied call joins the outer transaction. DD-11's "never through the proxy" rationale needs rewording in the same way. **This is a spec gap; the user decides before T07.**
3. **The T07 Red run** cites "the first two activities committed, recorded in T02". T02 recorded **one**, because the throw came after the first.
4. Settle why the Spring DEBUG output is missing before T07 relies on it.

#### T02 run record (transcribed from the Implementer's record; `[Leader correction]` marks the edits the Reviewer required)

#### BUG-ACTIVITIES-SAVE-001-T02 — Transaction-mechanics spike run record

**Attempt 2 (rework of the record only).** Attempt 1 failed review on one point: the run (b) verdict
claimed direct proof of P-7's refutation, but run (b) cannot tell a per-call Spring commit apart from
the filter's own end-of-request commit (Struts' global exception mapping caught the forced failure
before it reached the filter, so the filter committed normally either way). This rework corrects that
claim, cites the log evidence that *does* discriminate between the two mechanisms (found inside the
run (a) window), restates the (c) verdict against re-verified facts, inlines every query and command
verbatim, and moves the DD-8/T07 spec-wording corrections out of the P-16 conclusion into their own
section for the Leader. **No new saves were run for this rework — every number below is either carried
over unchanged from attempt 1 or newly re-derived from the same, already-captured
`/Users/ktanaka/Documents/logs/marlo-dev.log` and the already-taken DB snapshots**, per the Leader's
instruction not to touch code, spec files, or run any new saves.

Spec: `docs/specs/bugfix/activities-save-performance`. Throwaway DB: `aiccradb_actsave` on local MySQL
8.0.43 (socket `/tmp/mysql.sock`). Project 102077, phase 429 (AWPB 2026, GU 45 AICCRA), phase range
429–443. App: `./scripts/run-marlo-java17.sh`, `http://localhost:8080/marlo-web/`. Activities URL:
`http://localhost:8080/marlo-web/clusters/AICCRA/activities.do?edit=true&phaseID=429&projectID=102077`.
App log: `/Users/ktanaka/Documents/logs/marlo-dev.log` (cumulative across restarts — every excerpt below
is taken strictly after the line-count mark recorded immediately before that run).

**Helper** `<scratchpad>/mysql.sh`, verbatim except the password (kept out of this record; it is read
once from `marlo-web/src/main/resources/config/marlo-dev.properties`, key `mysql.password`):
```bash
#!/bin/bash
# Helper to invoke the local MySQL client with the throwaway-copy credentials.
# Usage: ./mysql.sh [extra mysql args...] < sql_file
#        ./mysql.sh -e "SQL STATEMENT"
export MYSQL_PWD="<redacted>"
exec /usr/local/mysql/bin/mysql --socket=/tmp/mysql.sock -u root "$@"
```

##### Leg 1 — instrumentation (unchanged from attempt 1; summarized for the full record)

Six files touched, all reverted at the end of Leg 2:

1. **New** `marlo-data/src/main/java/org/cgiar/ccafs/marlo/data/manager/impl/T02ForcedFailureException.java`
   — a `RuntimeException` marker so the forced failure can be told apart from a real error.
2. **New** `marlo-web/src/main/java/org/cgiar/ccafs/marlo/action/projects/T02SpikeMode.java` — reads
   the sentinel `<scratchpad>/t02-mode`; returns `"a"` if absent/unrecognized, else `"b"`/`"c"`.
3. **Modified** `marlo-data/.../data/manager/ActivityManager.java` — added interface method
   `saveSectionActivitiesSpikeT02(List<Activity>)`.
4. **Modified** `marlo-data/.../data/manager/impl/ActivityManagerImpl.java` — added
   `@Transactional(rollbackFor = Exception.class)` method `saveSectionActivitiesSpikeT02`: loops the
   given activities, calls `this.saveActivity(activity)` (same-instance, not through the proxy — DD-11's
   shape), and **right after the first call returns**, logs `T02-FORCED-FAILURE mode=c` and throws.
   This is mode (c)'s exact placement.
5. **Modified** `marlo-web/.../action/projects/ProjectActivitiesAction.java`:
   - `saveActivitiesNewData()`: reads `T02SpikeMode` once per call. Mode `"c"` maps every submitted
     activity (field-mapping logic duplicated into this branch, unchanged from today's code, to avoid
     touching the mode-a/b path) then calls the new manager method once through the injected
     `activityManager` proxy. Modes `"a"`/`"b"` keep the original single-pass loop verbatim; in mode
     `"b"`, **right after `activityManager.saveActivity(...)` returns for the first activity in the
     loop** (before the second iteration), it logs `T02-FORCED-FAILURE mode=b` and throws
     `T02ForcedFailureException`. This is mode (b)'s exact placement.
   - `save()`: added one `catch (T02ForcedFailureException e)` in front of the existing
     `catch (Exception e)` (DD-8's catch-and-continue), which logs and **rethrows**. Only the marker
     type is rethrown; every other exception keeps today's swallow-and-continue unchanged, so mode "a"
     (or a missing sentinel) is byte-for-byte today's production path.
6. **Modified** `marlo-web/src/main/resources/logback.xml` — added `org.springframework.orm.hibernate5`
   and `org.springframework.transaction` at `DEBUG` (more specific than, so overriding, the existing
   `org.springframework` `INFO` logger).

Clean recompile (`rm -rf */target/classes && mvn -q install -DskipTests -pl marlo-web -am`) — BUILD
SUCCESS, no output. App restarted via `./scripts/run-marlo-java17.sh`; health check `HTTP 302`;
`mysql.database=aiccradb_actsave` confirmed; sentinel confirmed absent (mode `a` default); `general_log`
confirmed OFF (T02 did not need it and never enabled it).

**A limitation, reworded per this attempt's instruction — cause is unknown, not diagnosed:** despite the
added `DEBUG` loggers, Spring's own internal transaction-lifecycle log statements
(`AbstractPlatformTransactionManager`, `HibernateTransactionManager`, `TransactionInterceptor`) **never
appear in `marlo-dev.log` as their own log lines, at any level, anywhere in the file** — only as stack
frames captured inside an unrelated `HibernateAuditLogListener` WARN (see below). **The cause of this is
not established.** Attempt 1 guessed a missing `commons-logging`/`jcl-over-slf4j` bridge; that guess was
reviewed and rejected, because Spring 5.3.x's own `spring-jcl` shim needs neither jar to route into
SLF4J/Logback. A Log4j 2 API jar present on the classpath without `log4j-to-slf4j` is a more likely
candidate, but **this was not investigated** — the Leader's instruction for this rework is grep-only, no
classpath work. This is recorded as **cause unknown, Log4j 2 hypothesis untested**, and T07 should
settle it before relying on this DEBUG output again.

##### Leg 2 — runs (a), (b), (c)

Login: the user was already authenticated through Cognito and on the AICCRA project when leg 2 began
(no login page encountered). A stale "someone is working on it" edit lock (from the earlier T01 session)
was released via "click here", then "Edit" was clicked to re-enter edit mode.

###### Snapshot SQL used for every run (verbatim)

Per-phase active count (`q_per_phase_counts.sql`):
```sql
SELECT id_phase, COUNT(*) AS active_activities
FROM aiccradb_actsave.activities
WHERE project_id = 102077 AND is_active = 1 AND id_phase BETWEEN 429 AND 443
GROUP BY id_phase
ORDER BY id_phase;
```
Run as: `"$SCRATCH/mysql.sh" -t < "$SCRATCH/q_per_phase_counts.sql"`

Max ids, to mark "new since" thresholds (`q_max_ids.sql`):
```sql
SELECT
  (SELECT MAX(id) FROM aiccradb_actsave.activities) AS max_activity_id,
  (SELECT MAX(id) FROM aiccradb_actsave.deliverable_activities) AS max_link_id;
```
Run as: `"$SCRATCH/mysql.sh" -t < "$SCRATCH/q_max_ids.sql"`

New activity rows since a threshold, grouped by `composed_id` (`q_new_activities_grouped.sql`):
```sql
-- Usage: replace :THRESHOLD with the max_activity_id captured immediately before the run.
-- Groups new rows by composed_id so "which activity's future copies survived" is directly visible.
SELECT composed_id, COUNT(*) AS new_row_count, GROUP_CONCAT(id_phase ORDER BY id_phase) AS phases,
       MAX(is_active) AS any_active, MIN(is_active) AS all_active_if_1
FROM aiccradb_actsave.activities
WHERE id > :THRESHOLD AND project_id = 102077
GROUP BY composed_id
ORDER BY composed_id;
```
Run as: `sed "s/:THRESHOLD/<n>/" "$SCRATCH/q_new_activities_grouped.sql" | "$SCRATCH/mysql.sh" -t`

Log-line marks: `wc -l /Users/ktanaka/Documents/logs/marlo-dev.log`, taken immediately before and after
each run. Log excerpts: `sed -n '<start>,<end>p' /Users/ktanaka/Documents/logs/marlo-dev.log`, piped to
`grep` for the specific strings named in each run below.

###### Run (a) — normal save

Sentinel: absent (mode a, confirmed).

Pre-run mark: `marlo-dev.log` line 331813. DB before-snapshot (project 102077, phases 429–443):

| id_phase | active | | | max_activity_id | max_link_id |
|---|---|---|---|---|---|
| 429 | 9 | 430 | 162 | 42076 | 2134262 |
| 431–432 | 90 each | 433–443 | 99 each | | |

Action: clicked **Save** on the Activities page. Page returned "The Information was correctly saved."
(no error).

Post-run mark: `marlo-dev.log` line 367643 (35,830 new lines).

After-snapshot: 429=9, 430=171, 431=99, 432=99, 433–443=108 each — every phase gained exactly +9
(consistent with the still-unfixed lookup bug T04–T09 will fix; irrelevant to the transaction question).
`max_activity_id`=42202, `max_link_id`=2143937.

Command run against this window:
```bash
sed -n '331814,367643p' /Users/ktanaka/Documents/logs/marlo-dev.log \
  | grep -c "IllegalStateException\|TransactionSystemException\|CannotCreateTransactionException"
sed -n '331814,367643p' /Users/ktanaka/Documents/logs/marlo-dev.log | grep -c "T02-FORCED-FAILURE"
```
Result: `0` dangerous exceptions; `0` forced-failure lines (correct — mode a must not force anything).

**The evidence that settles P-7, re-verified in this rework by grep against the exact cited lines:**
```bash
sed -n '365436,365444p' /Users/ktanaka/Documents/logs/marlo-dev.log
```
output:
```
	at org.springframework.orm.hibernate5.HibernateTransactionManager.doCommit(HibernateTransactionManager.java:645)
	at org.springframework.transaction.support.AbstractPlatformTransactionManager.processCommit(AbstractPlatformTransactionManager.java:744)
	at org.springframework.transaction.support.AbstractPlatformTransactionManager.commit(AbstractPlatformTransactionManager.java:712)
	at org.springframework.transaction.interceptor.TransactionAspectSupport.commitTransactionAfterReturning(TransactionAspectSupport.java:654)
	at org.springframework.transaction.interceptor.TransactionAspectSupport.invokeWithinTransaction(TransactionAspectSupport.java:407)
	at org.springframework.transaction.interceptor.TransactionInterceptor.invoke(TransactionInterceptor.java:119)
	at org.springframework.aop.framework.ReflectiveMethodInvocation.proceed(ReflectiveMethodInvocation.java:186)
	at org.springframework.aop.framework.JdkDynamicAopProxy.invoke(JdkDynamicAopProxy.java:241)
	at jdk.proxy4/jdk.proxy4.$Proxy178.saveProject(Unknown Source)
```
This is a stack frame trail captured *inside* a `HibernateAuditLogListener` WARN ("Could not load a
lazy relation, so the audit record is incomplete") that itself fired during `flushBeforeTransactionCompletion`
for `Project [id=102077]` — i.e., it is the call stack live at the moment of a real commit, not a thrown
exception's own path. Read bottom-up: `$Proxy178.saveProject(...)` is the JDK dynamic proxy for
`ProjectManager.saveProject(...)`, called from `ProjectActivitiesAction.save():789`
(`projectManager.saveProject(project, this.getActionName(), relationsName, this.getActualPhase())`).
`ProjectManagerImpl.saveProject(Project, String, List<String>, Phase)` carries `@Transactional`
(verified: `grep -n "@Transactional" -B2 ... ProjectManagerImpl.java` shows it at line 199, directly
above the four-argument overload at line 200 that this call signature matches). The trail then shows
`TransactionInterceptor.invoke` → `TransactionAspectSupport.invokeWithinTransaction` →
`commitTransactionAfterReturning` → `AbstractPlatformTransactionManager.commit` → `processCommit` →
`HibernateTransactionManager.doCommit` → `TransactionImpl.commit()`. `processCommit` only reaches
`doCommit` for a transaction Spring itself started (a new, non-participating transaction) — so this is a
**Spring-driven commit, executing mid-request, on return from a proxied `@Transactional` manager call**,
independently of anything the filter does. This is the direct evidence for P-7's refutation: a
`@Transactional` manager method commits through Spring's own machinery when it returns, not only (or
necessarily) at the filter's end-of-request `commit()`.

**Verdict (a):** the save completed successfully, its rows persisted after the request ended, no
`IllegalStateException`/`TransactionSystemException`/`CannotCreateTransactionException` was logged
anywhere in the window, and the stack above shows a genuine Spring-managed commit occurring mid-request
on return from a proxied manager call. P-16(a) holds.

###### Run (b) — forced failure, per-call `@Transactional` (through the proxy)

Sentinel: `echo -n "b" > <scratchpad>/t02-mode`.

Pre-run mark: line 367643. DB before-snapshot: 429=9, 430=171, 431=99, 432=99, 433–443=108 each.
`max_activity_id`=42202, `max_link_id`=2143937.

Action: clicked **Save**. Result: a Struts "Oops! Internal server error." page, with Debug Mode showing
`org.cgiar.ccafs.marlo.data.manager.impl.T02ForcedFailureException: T02 spike forced failure (mode=b)`.

Post-run mark: line 378211 (10,568 new lines).

Commands run against this window:
```bash
sed -n '367644,378211p' /Users/ktanaka/Documents/logs/marlo-dev.log > /tmp/t02_b_excerpt_full.txt
grep -n "T02-FORCED-FAILURE" /tmp/t02_b_excerpt_full.txt
grep -c "IllegalStateException\|TransactionSystemException\|CannotCreateTransactionException" /tmp/t02_b_excerpt_full.txt
grep -n "MARLOCustomPersistFilter" /tmp/t02_b_excerpt_full.txt
```
Output:
```
ProjectActivitiesAction [ERROR]: T02-FORCED-FAILURE mode=b
ProjectActivitiesAction [ERROR]: T02-FORCED-FAILURE propagating past save() catch
0
(no MARLOCustomPersistFilter lines)
```

DB after-snapshot: 429=9, 430=**172**, 431=**100**, 432=**100**, 433–443=**109** each (each phase +1,
not +9). New-rows-since-42202, grouped by `composed_id`:
```
composed_id  new_row_count  phases                                                      any_active  all_active_if_1
2077-23192   14             430,431,432,433,434,435,436,437,438,439,440,441,442,443       1           1
```
Exactly **one** activity (`composed_id=2077-23192`, the first one in submission order) got its full
14-phase replication walk committed; the other 8 activities in the section were never even attempted
(the loop stopped after the first iteration). `max_activity_id`=42216, `max_link_id`=2147230.

**Verdict (b) — corrected per review.** Run (b) shows today's per-call-through-the-proxy code is **not**
all-or-nothing: the first activity's rows survive a mid-section failure. It does **not**, by itself, tell
apart *why* they survive: `struts.xml:540-546` has a `<global-exception-mappings>` block
(`<exception-mapping exception="java.lang.Exception" ...>`) that catches the propagating
`T02ForcedFailureException` before it becomes an uncaught `Throwable` at the servlet-filter level — so
`MARLOCustomPersistFilter`'s own `tr.commit()` (`:122`) still runs normally at the end of this request,
same as it would on any other request. Two mechanisms fit the surviving row equally well from run (b)
alone: a per-call Spring commit (P-7's refutation), or the filter's ordinary end-of-request commit. **Run
(b) is consistent with P-7 refuted; it does not discriminate, because the filter committed either way.**
The stack quoted under run (a) above is what discriminates: it shows a Spring-driven commit occurring
mid-request, independent of the filter, so P-7's refutation is what run (a) demonstrates directly and run
(b) is consistent with, not something run (b) proves on its own.

###### Run (c) — forced failure, single outer `@Transactional` boundary, same-instance calls (DD-11's shape)

Sentinel: `echo -n "c" > <scratchpad>/t02-mode`.

Pre-run mark: line 378211. DB before-snapshot: 429=9, 430=172, 431=100, 432=100, 433–443=109 each.
`max_activity_id`=42216, `max_link_id`=2147230.

Action: navigated back to the edit URL (the error page from run (b) is a dead end with no Save button),
re-entered edit mode, clicked **Save**. Result: the same "Oops! Internal server error." page, Debug Mode
showing `org.cgiar.ccafs.marlo.data.manager.impl.T02ForcedFailureException: T02 spike forced failure
(mode=c)`.

Post-run mark: line 387189 (8,978 new lines).

Commands run against this window:
```bash
sed -n '378212,387189p' /Users/ktanaka/Documents/logs/marlo-dev.log > /tmp/t02_c_excerpt_full.txt
grep -n "T02-FORCED-FAILURE" /tmp/t02_c_excerpt_full.txt
grep -c "IllegalStateException\|TransactionSystemException\|CannotCreateTransactionException" /tmp/t02_c_excerpt_full.txt
grep -n "MARLOCustomPersistFilter" /tmp/t02_c_excerpt_full.txt
```
Output:
```
ActivityManagerImpl [ERROR]: T02-FORCED-FAILURE mode=c
ProjectActivitiesAction [ERROR]: T02-FORCED-FAILURE propagating past save() catch
0
(no MARLOCustomPersistFilter lines)
```

DB after-snapshot: 429=9, 430=172, 431=100, 432=100, 433–443=109 each — **unchanged from the
before-snapshot in every phase.** `max_activity_id`=42216 (unchanged), `max_link_id`=2147230 (unchanged).
New-rows-since-42216, grouped by `composed_id`: **zero rows returned** — no new `activities` row of any
kind was left behind, not even the first activity's.

**Verdict (c) — falsifier NOT triggered, basis re-verified against the whole log file (not just this
run's window), as the review asked:**

1. `MARLOCustomPersistFilter` never logs an ERROR/rollback line in run (c)'s own window, **and across
   the entire log file it logs only six lines total, all `INFO: Closing MARLO Hibernate SessionFactory`**
   (verified: `grep -n "MARLOCustomPersistFilter" /Users/ktanaka/Documents/logs/marlo-dev.log` returns
   exactly lines 58, 59 (an earlier session's shutdown), 331701, 331702 (the restart before Leg 2), and
   387190, 387191 (the shutdown immediately after run (c), before the clean-code restart) — never its
   `LOG.error("...failed and its transaction is being rolled back...")` branch, anywhere).
2. Zero `IllegalStateException`/`TransactionSystemException`/`CannotCreateTransactionException` appear
   anywhere in the whole file (verified: `grep -n "IllegalStateException\|TransactionSystemException\|CannotCreateTransactionException" /Users/ktanaka/Documents/logs/marlo-dev.log` returns no lines).
3. The SessionFactory closed normally right after run (c), at lines 387190–387191, with no error logged
   between the forced-failure line (386954, `UnhandledExceptionAction [ERROR]: There was an unexpected
   exception` / `T02ForcedFailureException: T02 spike forced failure (mode=c)`) and the shutdown —
   confirmed by reading lines 386950–387195 directly.
4. `Activity`'s id generator is `<generator class="identity" />`
   (`marlo-data/src/main/resources/xmls/Activities.hbm.xml:10`, verified by direct read), so each
   `activities` INSERT executes immediately against the database, in the same statement that assigns the
   id — it is not batched or deferred to commit time. The log shows the first (and only) `saveActivity`
   call completing — its `DeliverableActivity` link inserts (ids 2150003–2150005) are logged immediately
   before the `T02-FORCED-FAILURE mode=c` line at `12:55:31.303` (the link-insert lines immediately preceding `marlo-dev.log:386729`) [Leader correction: malformed range] — so its
   14 future-phase copies (phases 430–443; its phase-429 row is updated, not inserted) [Leader correction, see T02 Final] had already been sent to MySQL, with ids
   assigned, before the throw. **`MAX(id)` alone cannot distinguish "the inserts ran and were rolled
   back" from "the inserts never ran": a rolled-back INSERT leaves `MAX(id)` exactly where it was, the
   same as an INSERT that was never attempted.** This was not captured live in the original runs; at the
   Leader's request it was re-checked afterward (this rework), read-only, against the surviving state:
   `select auto_increment from information_schema.tables where table_schema='aiccradb_actsave' and
   table_name='activities';` → **42231**; `select max(id) from aiccradb_actsave.activities;` → **42216**.
   InnoDB never reuses an auto-increment value once a statement has consumed it, even when that
   statement's transaction rolls back, and MySQL 8 persists the counter across restarts; no save has run
   since (c), only the later clean-code app restart. The gap between 42231 (next id to be issued) and
   42216 (highest id that still exists) is exactly 14 — the same 14 ids the identity generator would have
   assigned to the first activity's 14 future-phase copies (phases 430–443) [Leader correction]. This reconciles cleanly against this
   record's own before/after snapshots: 42076 before (a); +126 through (a) → 42202; +14 through (b) →
   42216; (c) consumed ids 42217–42230 (14 ids, matching (b)'s per-activity count) and rolled all of them
   back, leaving 42216 as the highest surviving id and 42231 as the next one to be issued. **This is what
   proves the 14 inserts ran and were then undone — not the unchanged `MAX(id)` by itself.**

Taken together — the forced exception fired and was logged (disqualifier satisfied), the request ended
via `UnhandledExceptionAction`'s ordinary logging (not the filter's rollback branch, and not any
transaction exception), the SessionFactory closed cleanly afterward, the consumed-but-vacant id range
42217–42230 shows the first activity's 14 inserts genuinely ran, and no new row of any kind exists above
the pre-run threshold — the only mechanism consistent with all of this is that Spring's own transactional
proxy rolled back the single outer `@Transactional(rollbackFor = Exception.class)` boundary before
returning control to the caller. Nothing else in this request path (Struts' exception mapping only logs
and renders a page; `UnhandledExceptionAction` only logs and, on AICCRA, emails) removes an
already-inserted row. **The falsifier is not triggered: DD-11's shape delivers all-or-nothing for run
(c).**

##### P-16 verdict

**P-16 is verified, not refuted — DD-11's mechanism holds.**

- **(a) the first `@Transactional` call begins without throwing:** verified — a real save completed and
  persisted, no dangerous exception was logged, and the quoted stack under run (a) shows a genuine
  Spring-managed commit occurring mid-request on return from a proxied `@Transactional` call. Spring's own
  begin/commit *log* sequence (as opposed to this stack-frame evidence) could not be captured — see the
  "cause unknown" note above.
- **(b)/(c), reworded per review — not "refuted, then verified" (an internal contradiction), but two
  different shapes tested against the same failure:** **DD-11's shape (run c: one outer boundary,
  same-instance calls) satisfies all-or-nothing; today's per-call-through-the-proxy shape (run b) does
  not.** Run (b) alone cannot say *why* it does not (see the corrected verdict above); the "why" is
  supplied by run (a)'s stack evidence (a `@Transactional` call commits through Spring's own machinery on
  return, independent of the filter), which is consistent with, and supports, treating run (b)'s surviving
  row as a per-call commit rather than an artifact of the filter's ordinary end-of-request commit.
- **(c) the filter's end-of-request `commit()` does not throw afterwards:** verified — zero dangerous
  exceptions logged in any of the three runs' windows or in the whole file. The app was not restarted
  between runs (a), (b) and (c), so the SessionFactory shutdown log only exists once in this stretch,
  right after run (c) (`marlo-dev.log:387190-387191`, before the clean-code restart) — it closed normally
  there, with nothing to indicate otherwise for (a) or (b) either (no restart occurred after them to
  produce a shutdown line either way).

**Falsifier check:** "if (c) leaves the first activity's rows committed, DD-11 cannot deliver NF-004" —
**did not occur.** Zero rows survived in run (c), re-verified against the whole log file. DD-11 is not
sent to Pivot Protocol by this spike.

**Disqualifier check:** the forced exception's log line fired and was captured in both (b) and (c) —
`T02-FORCED-FAILURE mode=b` / `mode=c` both present. Neither run is disqualified for evidence.

##### Findings for the Leader (spec-wording corrections and risks; not part of the P-16 conclusion above)

These are corrections to spec text and risks the Leader should carry forward — none of them change the
P-16 verdict above, and none required a new save to establish (they come from reading `struts.xml`,
`UnhandledExceptionAction.java`, and `ActivityManagerImpl.java`, plus the log lines already captured).

- **DD-8, `design.md` §7 (lines 177–181), the flow diagram (lines 32–33), and §11 (line 208)** describe
  the failure path as "reaches `MARLOCustomPersistFilter`, which logs it and shows the error page." Runs
  (b) and (c) both show this is inaccurate: `struts.xml:540-546`'s global exception mapping absorbs the
  exception first, and `UnhandledExceptionAction` (`ERROR: "There was an unexpected exception"`,
  `marlo-dev.log:386954` for run c) is what logs it and shows the error page — the filter's rollback
  branch never runs on this path. On AICCRA, `UnhandledExceptionAction.execute()` also unconditionally
  emails the exception (`isAiccra()` → `sendExceptionMessage()`, `UnhandledExceptionAction.java:58-59`).
  This is a wording correction, not a Pivot: run (c) went through exactly this Struts-absorbs,
  filter-commits-normally path and still rolled back everything.
- **`tasks.md` T07's *Falsifier* (line 231)** — "calling `saveActivity` through the injected proxy
  (`activityManager.`) inside `saveSectionActivities` must make (b) leave committed rows" — cannot fire
  as written. `ActivityManagerImpl.saveActivity`/`deleteActivity` use the default `REQUIRED` propagation
  (`ActivityManagerImpl.java:142,238`), and no `REQUIRES_NEW`/`NESTED` exists anywhere in `marlo-data`,
  so a proxied call inside an already-open `saveSectionActivities` transaction simply joins it rather than
  opening an independent one — it would not reproduce (b)'s per-call-commits-independently behavior. DD-11's
  rationale ("never through the proxy") needs the same rewording.
- **`tasks.md` T07's *Red run* (same area)** cites "first two activities committed, recorded in T02" —
  T02 only ever recorded the **first** activity committing (9 activities submitted, loop stopped after
  index 0 in both b and c). The "first two" figure does not match this record and should be corrected to
  "first activity."

##### Not settled by direct observation (Not Done / Assumptions, carried into the final report)

- Spring's own transaction-lifecycle DEBUG log lines never appeared anywhere in `marlo-dev.log`, in any
  of the three runs or in the wider historical log, despite the added loggers. **Cause unknown** — a
  Log4j 2 API jar without `log4j-to-slf4j` is a plausible untested hypothesis; the `commons-logging`/
  `jcl-over-slf4j` explanation from attempt 1 was reviewed and rejected as unlikely (`spring-jcl` needs
  neither). Not investigated further in this rework, per the Leader's grep-only instruction.
- `MARLOCustomPersistFilter`'s own rollback path (`LOG.error("...failed and its transaction is being
  rolled back...")`) was never exercised in any of the three runs, because Struts' global
  `<exception-mapping>` intercepts the propagating exception first (see Findings above). P-16(c) is
  therefore evidenced for "no uuncaught `Throwable` reaches the filter, and the filter's ordinary commit
  never throws" — not for "the filter's rollback branch itself is exception-safe," which remains untested.
- Both forced-failure runs were only exercised once each; T02's scope asked for one run per mode, which
  was delivered.

##### Teardown confirmed

- All 6 instrumented files reverted; two new files deleted; `git status --short` clean (verified).
- Sentinel `<scratchpad>/t02-mode` deleted (verified absent).
- App rebuilt and restarted on the clean tree: health check `HTTP 302`.
- `marlo-web/src/main/resources/config/marlo-dev.properties`: `mysql.database=aiccradb_actsave`
  (unchanged, per T01's teardown note this still needs restoring to `aiccradb2` whenever the whole
  spec's throwaway environment is finally torn down — not done here, out of scope for T02).
- `general_log`: left OFF (was OFF throughout; T02 did not need it and never enabled it).

## Execute-time spec edits — 2026-09-29 (user-approved at the T02 continue gate)

These edits correct the facts behind approved text found by T02. None changes what an approved requirement means: NF-004, AC-10 and DD-11's decision stand. **They must be carried as named conformance checks into the next Reviewer brief that touches them (T07).**

| File § | Edit | Reason |
|---|---|---|
| `design.md` §1 flow diagram, §7 "Change (DD-11 + DD-8)", §11 Observability, DD-8 row | A failure leaves the action and goes to the Struts global `exception-mapping` → `UnhandledExceptionAction` (log + AICCRA exception email). It does not reach `MARLOCustomPersistFilter`, which commits normally | T02 runs (b)/(c): the filter's rollback branch never logged, and there are zero transaction exceptions |
| `design.md` DD-11 row (rationale) | The all-or-nothing guarantee comes from the outer boundary. A proxied call would also join it (REQUIRED, and there is no `REQUIRES_NEW` / `NESTED` in marlo-data). The same-instance form is kept so the guarantee does not depend on propagation settings | Reviewer T02 attempt 1 advisory, verified from code |
| `design.md` §16 P-5 row | A note that the filter's rollback is not reached on this path | Same as above |
| `tasks.md` T07 Falsifier | Replaced: temporarily removing `@Transactional` from `saveSectionActivities` must make (b) leave committed rows | **User decision:** the old proxy-call falsifier could not fire |
| `tasks.md` T07 Red run | "first two activities" became "first activity (its 14 future-phase copies)" | T02 threw after the first activity |

- **Closure sweep.**
  - Forward: grep for "reaches the filter", "logged by `MARLOCustomPersistFilter`", "first two activities" and "through the injected proxy" across the spec folder. The only hit left is the corrected §7 text itself ("never reaches").
  - Backward: references to DD-8 / DD-11 / §7 / P-5 in `requirements.md`, `proposal.md`, `tasks.md` and `judgment.md`.
    - `requirements.md` §7 success-path row: still accurate.
    - `tasks.md` T07 refs: still accurate.
    - `judgment.md`: a historical review record, left unchanged.

### BUG-ACTIVITIES-SAVE-001-T03 — Link reconciliation helper — PASS

#### Attempt 1 — 2026-09-29 — Reviewer `PASS`

- **Implementer:** `akili-implementer` (sonnet), effort medium, skills `tdd` and `marlo-verify`. The skills are the task's own list, with no deviation.
- **Files changed (new):**
  - `marlo-data/src/main/java/org/cgiar/ccafs/marlo/data/manager/impl/DeliverableActivityLinkReconciler.java`: package-private, pure, GPL header.
  - `marlo-web/src/test/java/org/cgiar/ccafs/marlo/data/manager/impl/DeliverableActivityLinkReconcilerTest.java`: JUnit 4, 8 cases.
- **Helper contract:** `static Result reconcile(Collection<DeliverableActivity> existingActiveLinks, Collection<Long> desiredDeliverableIds)` → `getKeep()` / `getDeactivate()` (identity-based `Set<DeliverableActivity>`) and `getAdd()` (`Set<Long>`). The key is `link.getDeliverable().getId()`. A null or empty desired set deactivates everything.
- **Implementer verification:**
  - Initial red: a naive stub made 8/8 fail on behavioral assertions.
  - Green: `Tests run: 8, Failures: 0`.
  - **Falsifier executed:** `link.getDeliverable().getId()` → `link.getId()` at line 63 turned 5/8 red. `unchangedSetOnlyKeeps` failed with "no link should be deactivated when the desired set matches exactly expected:<[]> but was:<[DeliverableActivity@1f, DeliverableActivity@1f]>". It was reverted, and the file is byte-identical.
  - `marlo-verify`: clean recompile BUILD SUCCESS (2417 marlo-data / 1046 marlo-web / 41 test files), Checkstyle `HEAD=0 working tree=0 delta=0`, hygiene ok.
- **Evidence re-run (Leader-inline):** `VERIFIED`. `mvn -q -pl marlo-web -am test -Dtest=DeliverableActivityLinkReconcilerTest -DfailIfNoTests=false -Dsurefire.failIfNoSpecifiedTests=false` → `Tests run: 8, Failures: 0, Errors: 0, Skipped: 0`. `git status` shows only the two new files.
- **runtime events:** none.
- **Reviewer (`akili-reviewer`, opus) — PASS:**
  - The 8 tests map one for one to T03's list.
  - The null-id fixture honours the Disqualifier.
  - The falsifier genuinely fires, and the size checks also catch a plain-`HashSet` mutation.
  - The contract fits T04 (DB link ids are ignored by the key).
  - Package-private access across the jar boundary works under Surefire.
  - No conflict with the 2026-09-29 spec edits.
- **ADVISORY (4R — recorded, not gating, and not new tasks):**
  1. *Reliability:* `link.getDeliverable().getId()` throws an NPE on a link with a null `deliverable`, or on a null element. `DeliverableActivities.hbm.xml:20-22` does not declare `deliverable_id` not-null. Under DD-11, such a row would roll back that save. **Relevant to T04's inputs.**
  2. *Reliability (AC-04):* which duplicate is kept depends on the input order, which is not documented or pinned. T04's DAO list order decides which link survives.
  3. *Readability:* in the duplicate test, the "the deactivated link must be the other original" assertion is weaker than its label. The size and `disjoint` checks make the test correct anyway.
  4. *Risk:* low. There are no callers until T04.
- **Requirements covered:** FN-003, FN-004, FN-005 and AC-04, at helper level.
- **Decisions made:**
  - Helper name: `DeliverableActivityLinkReconciler`.
  - Identity-based output sets, because `DeliverableActivity.equals()` is id-based.
  - Size-plus-contains assertions instead of `assertEquals(singleton(x), set)`.
  - The local app was stopped (Leader) before this task, so the build could not collide with Cargo's `target/`.
- **Final verification:** re-run `VERIFIED`, Reviewer `PASS`.

### BUG-ACTIVITIES-SAVE-001-T04 — Fixed lookup and single-pass save walk — PASS

#### Attempt 1 — 2026-09-29 — Reviewers `PASS` (two parallel lens reviewers)

- **Implementer:** `akili-implementer` (sonnet), effort xhigh, skills `tdd`, `marlo-verify` and `error-handling-patterns` (the task's own list).
- **Files changed:**
  - `marlo-data/.../dao/mysql/ActivityMySQLDAO.java`: both `composed_id` lookups bind `:composedID` with `order by id desc` (DD-1). The file stays CRLF (HEAD 215 CRs, now 223).
  - `marlo-data/.../manager/impl/ActivityManagerImpl.java`:
    - `saveCurrentPhaseDeliverables` uses `DeliverableActivityLinkReconciler`, writing through `DeliverableActivityDAO` only (DD-2, DD-3).
    - `saveActvityPhase` updates `activities.get(0)` or creates a copy, walking each phase once, with a debug line per phase.
    - The Reporting branch passes `resultActivity` (DD-6).
    - The file stays LF.
  - `marlo-web/src/test/.../ActivityManagerImplSaveTest.java` (new): 7 cases, with hand-written fakes of `ActivityDAO`, `DeliverableActivityDAO`, `PhaseDAO`, `ProjectDAO`, `ProjectPartnerPersonDAO` and `DeliverableActivityManager`.
- **Test-file sweep, before the tests were written:** `grep -rln "ActivityManagerImpl\|ActivityMySQLDAO\|saveActivity(" marlo-web/src/test` matched only `DeliverableActivityLinkReconcilerTest.java`, as a doc-comment mention.
- **Red run** on the pre-change `ActivityManagerImpl`: "a second save of an unchanged activity must not insert or deactivate any deliverable_activities row expected:<6> but was:<12>". It failed on the write-count assertion, not on setup.
- **Falsifiers** (each executed, observed red and reverted):
  1. Entity `equals()` restored: `expected:<6> but was:<18>`.
  2. `saveDeliverableActivity` re-added in the walk: "saveActivity must never call DeliverableActivityManager (DD-3) expected:<0> but was:<6>".
  3. `desc` removed in the fake lookup, with fixture ids 20/30/10: "the highest id is updated expected:<[current phase edit]> but was:<[stale-30]>".
- **Implementer totals:**
  - New class 7/7; full suite 298/298.
  - Clean recompile BUILD SUCCESS.
  - Checkstyle delta 0.
  - Hygiene: 6 `REVIEW LOG-NULL` notes, checked safe by the reviewers.
- **Evidence re-run (Leader-inline):** `VERIFIED`.
  - `mvn -q -pl marlo-web -am test` gave `Tests run: 298, Failures: 0, Errors: 0, Skipped: 0`.
  - Line endings were checked per file against HEAD.
- **runtime events:** none.
- **Review mode:** effort xhigh, so two lens-scoped reviewers ran in parallel, both `akili-reviewer` (opus).
  - **Reviewer A (reliability + risk + conformance): PASS.**
    - Forward-only (FN-008), target set unchanged including `'Planing'` (FN-009, P-4), own-phase links (FN-006), and the P-9 consumers keep their behavior (`ActivitiesReplicationAction`'s id-carrying links are now kept).
    - **Falsifier 3 is a manager-side falsifier only.** It is not a falsifier of the HQL `order by id desc`, which no unit test can reach. That matches T04's "AC-03 fake level; DB level in T10". It is recorded as a gap, not a FAIL.
    - The red run proves link churn, not the P-1 lookup (the fake's lookup is correct), and T10 covers the lookup.
  - **Reviewer B (readability + resilience + conformance): PASS.**
    - All 5 scope items and all 7 cases are present.
    - The log arguments are null-safe, and there is no leftover code.
    - GPL header and style are fine, and no T07 / DD-11 scope was implemented.
- **ADVISORY (4R — recorded, not gating, not new tasks):**
  - *A-Reliability:* **the dropped line `activityUI.getDeliverableActivities().add(deliverableActivityNew)` ("to generate correct auditlog").**
    - (1) The project audit snapshot may omit the links added in that request. To be checked at T10 AC-11.
    - (2) In one Hibernate session, a second walk over the same managed copy sees a stale collection and inserts the same link again. That happens with two current-phase activities sharing a `composed_id` before the T09 cleanup, or with a repeated id in `ActivitiesReplicationAction`, and it breaks FN-004's "exactly one".
    - Suggested fix: `activityDB.getDeliverableActivities().add(deliverableActivityAdd)` after the DAO save. **Escalated to the user at the T04 gate.**
  - *A-Reliability (T03 advisory 1, still open):* DB links are not filtered for a null `deliverable`, so an NPE in the reconciler would roll back the section under DD-11.
  - *A-Risk, interim state:* the fixed DAO is shared. **Between the T04 and T05 commits**, `deletActivityPhase` matches real future copies and deactivates them but leaves their links active. This branch is not deployed, and T05 closes the gap.
  - *A-Risk, DD-1:* T10 Stage 1 AC-03 should assert that only the highest id was modified, and should observe one run with `desc` removed **from the HQL** going red. T10's current falsifier reverts the whole DAO change, which tests the binding, not the ordering. **Forward pointer → T10.**
  - *A/B-Risk, NF-001:* the fakes cannot model Hibernate dirty-checking, so the zero-UPDATE half of NF-001 is provable only by T10's statement count. **Forward pointer → T10.**
  - *A-Risk:* the reconciler keeps the lowest-id duplicate link (`order-by="id"`), while MIG step 4 keeps the highest. No spec fixes which one survives, and after T09 there are no in-scope duplicates.
  - *A/B:* test 5's `earlier` phase is never chained, so its assertions are structurally true. `earlier.setNext(current)` would make it realistic.
  - *B-Readability:* `deliverableActivityManager` is still injected but unused in `ActivityManagerImpl`; decide at T05/T06. There is no `@akili-spec` traceability comment. Test 3's comment is hard to follow.
  - *B-Resilience:* §11 names "skipped", which cannot happen in `saveActivity` (it belongs to DD-4 / T06). Test 6's `onlyActiveLinkFor` does not assert uniqueness.
- **Requirements covered:** FN-001, FN-002, FN-003, FN-006, FN-008, FN-009 and NF-001 (the links half), at fake level. AC-01, AC-02, AC-03 (fake level) and AC-06 (save half). DB level is in T10.
- **Decisions made:** parallel lens review, because the effort is xhigh. No execute-time spec edit.
- **Final verification:** re-run `VERIFIED`, both reviewers `PASS`.

#### Forward pointers → T10 (copy into the T10 brief)

1. AC-03 at DB level: assert that only the highest-id copy is modified. Observe one run with `desc` removed from the HQL go red.
2. NF-001: the zero UPDATEs on `activities` is proven only by the Execute-only statement count (T01 method).
3. AC-11: check that the project audit snapshot includes links added in the same request (the dropped in-memory `add`).

#### T04 scope extension — 2026-09-29 (user-approved at the T04 gate)

- **Decision (user):** apply the "One-line fix now" option. After each DAO link save, add the link to the copy's in-memory `getDeliverableActivities()`, and add a test with two walks over the same copy in one request, expecting exactly one active link per deliverable (FN-004). `tasks.md` T04 Scope item 3 was added and marked user-approved.
- **Reason:** Reviewer A's advisory. The in-memory collection goes stale after the DAO write, so a second walk over the same managed copy (two current-phase activities sharing a `composed_id` before T09, or a repeated id in `ActivitiesReplicationAction`) inserts the same link again.
- **Reviewer A's expanded report (received after the Leader's addendum) on the audit question:** dropping the line does **not** break NF-005 / AC-11. `Activity.deliverableActivities` has no `@Expose`, and it is not in the action's relation list (`ProjectActivitiesAction.java:780-782`), so the audit JSON never reads it. The new link rows are still observed via DAO `saveEntity` (P-15). T10 AC-11 remains the runtime proof. The earlier forward pointer 3 is therefore downgraded to "confirm at T10".
- **T04 status:** reopened for the extension. It is `[~]` until the extension closes, and the commit is held until then.

#### Attempt 2 (user-approved Scope 3 extension) — 2026-09-29 — Reviewer `PASS`

- **Implementer:** the same worker, resumed, with effort high.
- **Files changed:**
  - `ActivityManagerImpl.java`: in `saveCurrentPhaseDeliverables`, the line `activityDB.getDeliverableActivities().add(deliverableActivityAdd);` now follows the DAO save, with a javadoc paragraph explaining it.
  - `ActivityManagerImplSaveTest.java`: new Test 8, `twoWalksOverTheSameFutureCopyInOneRequestProduceExactlyOneActiveLinkPerDeliverable`.
  - `ActivityMySQLDAO.java`: not touched.
- **Red run / falsifier** (the new line removed): "exactly one active link per deliverable on the shared future copy (FN-004) expected:<1> but was:<2>".
- **Implementer totals:** class 8/8, suite 299/299. Clean recompile BUILD SUCCESS, Checkstyle delta 0, no new hygiene findings, CRLF preserved.
- **Evidence re-run (Leader-inline):** `VERIFIED`. `mvn -q -pl marlo-web -am test` gave `Tests run: 299, Failures: 0`, with the class at 8/8. `ActivityMySQLDAO` still has 223 CRs. The delta was extracted as a diff of the two diffs (45 lines).
- **runtime events:** none.
- **Reviewer (`akili-reviewer`, opus) — PASS:**
  - The line sits on the reconciled copy, and one helper serves both the current-phase and the future-phase calls.
  - There are no side effects. `Activities.hbm.xml:70-71` maps the set as `inverse="true"` with no cascade. The identity id is set before `add`, so the hash is stable. The set is already initialized before the add.
  - Test 8 can fail for the right reason: the fake is passive and the shared copy is the same instance.
  - Everything is within Scope 3.

#### Final — `PASS` (attempt 1 + the user-approved extension)

- **Requirements covered:** FN-001, FN-002, FN-003, FN-004 (the double-walk case, extension), FN-006, FN-008, FN-009, and NF-001 (links), at fake level. DB level is in T10, via the forward pointers above.
- **Final verification:** re-run `VERIFIED`, and all three reviews `PASS`.

### BUG-ACTIVITIES-SAVE-001-T05 — Delete walk (in progress, PAUSED by user 2026-09-29)

#### Attempt 1 — 2026-09-29 — Reviewer pending

- **Implementer:** `akili-implementer` (sonnet), effort high, skills `tdd` and `marlo-verify`.
- **Files changed (uncommitted in the working tree):**
  - `ActivityManagerImpl.java`: +25 lines. `deleteActivity` and `deletActivityPhase` now deactivate the row's own active links through a private `deactivateActiveDeliverables`.
  - The new `ActivityManagerImplDeleteTest` (4 cases).
  - Six extracted package-level fakes (`Fake*.java`).
  - `ActivityManagerImplSaveTest`, edited to use the extracted fakes.
- **Implementer result:**
  - The red run on HEAD `2841dda085` failed on the links assertion ("expected:<0> but was:<2>").
  - Falsifier 1 was observed red.
  - **Falsifier 2 was run and stayed green.** A walk starting at `current` finds no active row, because the row is already deactivated and the lookup filters on `is_active`. The test was renamed to `currentRowIsDeactivatedExactlyOncePerDelete`.
  - Suite 303/303, Checkstyle delta 0.
- **Evidence re-run (Leader-inline):** `VERIFIED`. `mvn -q -pl marlo-web -am test` gave `Tests run: 303, Failures: 0`, with Delete 4/4 and Save 8/8.
- **Reviewer (`akili-reviewer`, opus) — FAIL (finished during the pause; condensed, and the full report is to be relayed verbatim to attempt 2):**

  > The production change conforms: FN-008 / AC-05 pass (the earlier phase is chained and untouched), Reporting parity holds, the new method is null-safe, the fake extraction preserves T04 behaviour, and the constitution rules are met. **Falsifier 2 verdict (iii): a mix of (i) and (ii).** The spec's "double deactivation" check can never fire, with any fixture, because the row is deactivated first and the lookup filters `is_active=1` (Hibernate flushes before the query). That is a tasks.md wording defect. The mutation is still a real difference, though: with an active same-`composed_id` sibling in the *current* phase (a pre-T09 duplicate), a walk starting at `current` deactivates the sibling and its links, which contradicts §6.2 "walks every later phase". It gates, because nothing that can fail backs the claim that the walk starts at `next`. **Remediation:** add a case with an active current-phase sibling (same `composed_id`, lower id, one active link), delete the edited row, and assert that the sibling and its link stay active; re-run falsifier 2 and observe it red; fix the `FakeActivityDAO.getDeleteCallCount` Javadoc; the Leader adds a dated correction note to the tasks.md T05 Falsifier.
  > ADVISORY: remove the unused `Collections` import in the DeleteTest. When T07 combines deletes and saves in one request, check that `deactivateActiveDeliverables` never runs on a stale in-memory link collection. Deleting a source activity deactivates links left behind by the old DD-4 fallback in later phases, which is a forward write and acceptable.

- **Leader adjudication (recorded during the pause, not acted on):** the issue is in scope, and attempt 2 is owed with effort bumped to xhigh. The tasks.md T05 Falsifier needs a dated correction note, an execute-time spec edit that restates the mechanism and does not change FN-007 / AC-05. Both are held until the user resumes.
- **Resume point:** start T05 attempt 2 (the rework above, with the full Reviewer report relayed verbatim to the Implementer) and add the T05 Falsifier correction note. Then run the evidence re-run and the re-review, and close T05. The next tasks are T06 and T08. The local app is stopped, and `aiccradb_actsave` is still the dev DB.
