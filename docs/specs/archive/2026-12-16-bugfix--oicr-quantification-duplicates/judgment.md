# Judgment Day — BUG-OICR-QUANT-001 design

| Field | Value |
|---|---|
| Target | `proposal.md`, `requirements.md`, `design.md` (draft, uncommitted) at `b5c2bf87dc` |
| Mode | judgment_day, blind dual, read-only judges (`akili-reviewer`, model `sonnet` ≠ author `opus`) |
| Round | 1 — ledger frozen 2026-12-16 |
| Approval Mode | pre-approved; severe confirmed findings stop for the owner before round-one correction |
| Skills passed to judges | `marlo-migration` (path), `reports/ai-context/persistence-replication-managerimpl.md` |

## Frozen ledger

| ID | Judge A | Judge B | Status | Finding | Correction |
|---|---|---|---|---|---|
| C-1 | J-1 SEVERE | J-1 SEVERE | **confirmed severe** | P-1 / proposal §9 cite the recursion at `:190`; it is at `:193-194`; the walk calls are at `:208` / `:217` | Fix the citations |
| C-2 | J-3 SEVERE | J-5 SEVERE | **confirmed severe** | The migration compares `text` columns with `<=>` under the table's latin1 case-insensitive, pad-space collation; it would merge "Trained"/"trained" that Java `Objects.equals` keeps apart, and the distinct-count gate shares the blindness | Compare with `BINARY`; gate counts distinct values in binary; premise row for collation |
| C-3 | J-4 SEVERE | J-3 WARNING | confirmed (severity split) | P-3 (stale phase collection) rated Low; FN-002 "once per occurrence" and in-phase duplicates depend on it; the unit fake bakes it in | Raise P-3 to High; T05 live check with duplicates in P blocking; add a refreshing-DAO unit case |
| C-4 | J-5 WARNING | J-4 WARNING | confirmed warning | Statement 3 form not fixed; a single-table `DELETE … WHERE EXISTS (same table)` fails with MySQL 1093; "older" undefined | Multi-table self-join `DELETE`, "older" = smaller `id` |
| C-5 | J-2 SEVERE | J-7 WARNING | confirmed (severity split) | P-8 cites the proposal's numbers, not the query; its key is unstated and may differ from the migration key | Paste the query; re-count with the migration key (binary) |
| C-6 | J-10 WARNING | J-10 SUGGESTION | confirmed info | FN-003/FN-005 "type" ambiguous between `typeQuantification` (matched) and `quantificationType` (copied, not matched); clearing the type (`id == -1`) keeps the old one | Name both fields; state the clear case |
| S-1 | — | J-2 SEVERE | suspect → **settled by re-run** | No row for when queued deletes are flushed (save method not `@Transactional`) | Re-run: `ProjectExpectedStudiesAction.java:2617` calls `ProjectExpectedStudyManagerImpl.save` (`@Transactional`, `:408-409`) after `saveQuantifications` `:2371`; the reproduction's control (OICR 3600 count unchanged) shows the deletes reach the DB. New premise P-14; the edit case is confirmed live at T05 |
| S-2 | J-6 WARNING | — | suspect, accepted | Flyway `repair()` before `migrate()` (`MarloFlywayConfiguration.java:94`) and CREATE privilege are unstated premises; placeholder prefix `$[` (`:81`) must not appear in the SQL | Premise rows P-15, P-16 |
| S-3 | J-8 WARNING | — | suspect, accepted | Data-env rows say "verified at `<commit>`" for DB facts | Mark DB, date and query instead |
| S-4 | J-9 WARNING | — | suspect, accepted | Rows differing only by `quantification_type_id` survive the migration and the next save collapses them into one | State in §16 and FN-006 |
| S-5 | — | J-6 WARNING | suspect, accepted | MIG-001 "empty values compared as equal" vs `<=>` (NULL ≠ '') | Reword: NULL equals NULL; '' is a value |
| S-6 | — | J-8 WARNING | suspect, accepted | §10 understates the REST path: its edits are save-new + delete-old, so the widened delete matcher now removes the old value forward | Correct §10 |
| S-7 | J-11 WARNING | — | suspect, accepted | Proposal lists 3 values for OICR 3577 but it has 6 | Say "three of the six shown" |
| I-1 | J-7, J-12, J-13 | J-9, J-11 | info | P-11 unverified (T04 settles); REST multi-phase loop; budget/count consistency confirmed; restore round trip untested | T04 checks `SHOW CREATE TABLE` and a restore round trip |

Counts: confirmed severe 2 (C-1, C-2); confirmed with severity split 2 (C-3, C-5); confirmed warning/info 2; suspect 7
(1 settled by re-run); contradictions 0.

## Correction work units

Owner decision 2026-12-16: "sí, corrige y re-juzga" (Fix and Re-judge). Round-1 fix actor: the author (opus), only on
the ledger rows below; each citation re-run before it was written.

| Unit | Finding | Files | Change |
|---|---|---|---|
| W-1 | C-1 | proposal §9 Live path, design P-1 | Walk calls `:208` / `:217`, recursion `:193-194` (re-read at b5c2bf87dc) |
| W-2 | C-2 | requirements MIG-001 + gate table, design §1, §3, DD-4, P-8 | `BINARY` on the three text columns in statements 2–3 and in the distinct-count gate; collation stated |
| W-3 | C-3 | requirements gate table + residual risk, design §6 Tests, §16, P-3 | P-3 raised to High; T05 live check with two identical values in P is blocking; stale and refreshing DAO unit variants |
| W-4 | C-4 | design §3 statement 3 | Multi-table self-join `DELETE`; "older" = smaller `id`; error 1093 noted |
| W-5 | C-5 | design P-8 | Query pasted; re-counted with the binary key on `aiccradb` 2026-12-16: 18,201 surplus, 100 OICRs, 2,371 groups; case-insensitive key also 18,201 |
| W-6 | C-6 | requirements FN-003, FN-005, FN-003 acceptance; design §1, DD-1 | `typeQuantification` (kind, matched) vs `quantificationType` (type, copied); clearing with id `-1` keeps the stored type |
| W-7 | S-1 / S-2 | design P-14, P-15, P-16, §3 | Flush at `:2617` → `ProjectExpectedStudyManagerImpl.java:409-410`; `repair()` `:94` + CREATE privilege (UNVERIFIED, Low); `$[` prefix `:81` |
| W-8 | S-3 | design P-6, P-7, P-8, ledger header | DB rows record database, date and query |
| W-9 | S-4 | requirements FN-006, design §16, DD-4 | Type-only-different rows collapse on the next save, stated |
| W-10 | S-5 | requirements MIG-001 | NULL equals NULL; '' is a value |
| W-11 | S-6 | design §10, §16 | REST edits = save-new + delete-old; widened delete now removes the old value forward |
| W-12 | S-7 | proposal reproduction step 1 | "three of the six" |
| W-13 | I-1 | design P-11, §14 | T04 checks `SHOW CREATE TABLE` and a restore round trip |

Ledger count after the fix: 16 premises, 12 verified, 4 `UNVERIFIED` (High 2: P-3, P-11; Low 2: P-13, P-15).

## Round 2 — scoped re-judgment

Two blind `akili-reviewer` judges (`sonnet`) over the frozen ledger plus W-1..W-13. Both re-read every code citation at
`b5c2bf87dc` (all `confirmed`; DB counts `not re-run`). No SEVERE finding, no contradiction, no failed new citation;
both voted `ISSUES` on wording only.

| ID | Judge A | Judge B | Status | Finding | Action (info-level edit, outside the fix protocol) |
|---|---|---|---|---|---|
| R2-1 | W-3 SUGG | W-2 SUGG | confirmed info | proposal §11 still states the key without `BINARY` | Added `BINARY` and the DD-4 pointer |
| R2-2 | W-1 WARN | — | suspect → applied | bare "type" for the A/B kind in FN-001, FN-004, FN-001 acceptance, proposal O4 and root cause | Renamed to "quantification kind (`typeQuantification`)" |
| R2-3 | W-2 WARN | — | suspect → applied | DD-4 "equal to the Java match" is false (key adds `quantification_type_id`) | "never wider than the Java match" |
| R2-4 | — | W-1 WARN | suspect → settled by re-read | P-15: `repair()` is only in the `else` branch (`:87-97`) | P-15 qualified |
| R2-5 | — | W-3 SUGG | suspect → settled by run | "indexed `expected_id`" unverified | `SHOW INDEX` on `aiccradb` 2026-12-16 → index exists; cited in §12 |
| R2-6 | — | W-4 SUGG | info → applied | P-1 calls `:4145`/`:4171` "manager save" | "action call sites" |
| R2-7 | W-5 SUGG | — | info → applied | proposal cites `:155`/`:144-156`; the null check is `:154`, the stream starts `:143` | Corrected (re-read) |
| R2-8 | W-4 SUGG | — | info → carried | T01/T04/T05 commitments bind only once `tasks.md` exists | Carried into `tasks.md` |

Fix rounds used: 1 of 2. Re-judgments used: 1 of 2. Open severe findings: 0. Open `UNVERIFIED` premises: P-3, P-11
(High), P-13, P-15 (Low), each owned by a task or the owner.

JUDGMENT: APPROVED ✅
