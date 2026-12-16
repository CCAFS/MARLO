# OICR quantifications duplicated in later phases — Execution Log

| Field | Value |
|---|---|
| Spec ID | BUG-OICR-QUANT-001 |
| Spec path | `bugfix/oicr-quantification-duplicates` |
| Branch | `A2-2840-Fix-read-only-OICR-Alliance-tab` (worktree `MARLO-A2-2840`) |
| Base | `b5c2bf87dc` (spec committed in `e1e0b8ae41`) |
| Approval Mode | pre-approved (Kenji Tanaka, 2026-12-16) |
| Leader | opus (session) · Implementer `akili-implementer` (sonnet) · Reviewer `akili-reviewer` (opus) |

## Task Execution History

### BUG-OICR-QUANT-001-T01 — Regression test suite — status: PASS

- Date: 2026-12-16
- Leader narrowing in the brief: FN-003 written against the existing one-argument save (T03 switches it to the
  overload); FN-003 clear case (`quantificationType` id `-1`) skipped, owned by T03.
- Skills assigned: `tdd`, `marlo-verify`. Effort: medium.
- **Attempt 1** — files changed: `marlo-web/src/test/java/org/cgiar/ccafs/marlo/data/manager/impl/ProjectExpectedStudyQuantificationManagerImplReplicationTest.java` (new).
  - Implementer verification: clean compile exit 0 (marlo-data 2429, marlo-web 1073, 181 test files); suite 36 runs,
    27 failures, 0 errors on the base; Checkstyle 8.18 0 violations; hygiene `ok`.
  - Red on the base (assertion-level), stale / refreshing: FN-001 569 red/red (`phase 2 rows expected:<1> but was:<3>`
    / `expected:<1> but was:<2>`); 44 red/green (in the `Long` cache); 0, null number, null kind, null comments, null
    unit red/red; FN-003 four edits red/red (`expected:<1> but was:<2>`); FN-004 red/red (`expected:<0> but was:<1>`);
    FN-005 red/red (`expected same:<Activity [id=7, ...]> was not:<null>`); type-only collapse red/red. Green on both:
    FN-002 single value, FN-002 two identical values, FN-006 both cases.
  - Implementer note (fixture lesson): one shared `Long` instance made `==` match; every row now gets its own
    `Long.valueOf` instance, as rows loaded from the database do.
  - Not Done / Assumptions (verbatim summary): "on a refreshing DAO, a fix that deletes everything matching the saved
    value and adds one row would turn the two-identical-rows case red … The spec asks for two ("once per occurrence"),
    so I kept the assertion as written. Design P-3 or the T02 fix has to handle this."
  - Evidence re-run: not run yet — held until the spec tension is decided (the assertion under question may change).
  - Reviewer: not spawned yet.
- spawns: implementer `not reported by host` (17 tool calls, ~126k tokens), ended partial.
- **Re-issued brief after the FN-002 amendment and DD-7** (owner-approved; no attempt consumed): case renamed
  `twoIdenticalNewValuesInPlanningGiveOneRowPerLaterPhase`, assertion 2 → 1 row.
  - Implementer verification: clean compile (2429 / 1073 / 181); 36 runs, 29 failures, 0 errors; Checkstyle 0. The
    amended case is red on both variants (`phase 2 rows expected:<1> but was:<2>`).
  - **Evidence re-run (Leader-inline, non-author): VERIFIED** — wiped classes, `mvn -o -pl marlo-web -am test
    -Dtest=ProjectExpectedStudyQuantificationManagerImplReplicationTest` → exit 1, `Tests run: 36, Failures: 29,
    Errors: 0`; compiled 2429 / 1073 / 181.
  - Reviewer (`akili-reviewer`, opus, full): **STATUS: PASS** — every case tests its clause; the stale variant is the
    real check for amended FN-002 / DD-7; green-on-base cases are legitimate preservation cases; no assertion a correct
    DD-1/DD-2/DD-7 fix would fail spuriously.
  - ADVISORY (recorded, not tasks): FN-003 cases stay red until T03 moves them to the overload (T03 must also prove
    its same-reference disqualifier); "every FN case red" read per FN requirement — preservation cases green on base:
    FN-002 single value, both FN-006 cases, 44 on the refreshing DAO; the delete walk's `==` is not pinned
    independently (FN-004 uses 0); FN-001 checks counts, not the surviving value; the refreshing DAO throws
    `ConcurrentModificationException` if T02 deletes while iterating the live set — collect matches first.
- spawns: implementer `not reported by host` (8 tool calls, ~85k tokens), ended complete; reviewer `not reported by
  host` (12 tool calls, ~73k tokens), ended complete.
- Requirements covered: FN-001..FN-006 (regression evidence); FN-003 clear case deferred to T03.
- Final verification: 36 / 29 red / 0 errors on the base, VERIFIED.
- **Running totals vs budget:** tasks 1 of 5; test LOC **413 vs ~310 budgeted (+33 %)**; production LOC 0 of ~70;
  review rounds 1 of 7. **Budget tripwire fired on test LOC** — escalated to the owner before T02 (not auto-approved).

## Pivot Record: BUG-OICR-QUANT-001-T01 (proposed, awaiting the owner)

**Tension.** FN-002 says each later phase holds the saved value "once per occurrence in phase P". Design §6 says the
save walk deletes every match in the target phase and adds one row. The two hold together only if the phase
collection is stale within the request (P-3, UNVERIFIED High): with a refreshing collection, the second of two
identical rows in P deletes the first one's copy, so later phases end with one row, not two. MIG-001 already treats
two identical rows of one OICR and phase as duplicates and keeps one.

**Owner decision 2026-12-16:** amendment approved ("sí, aprueba la enmienda de FN-002").

**Proposed amendment (one line).** FN-002: after a save, each later phase holds each distinct saved value **once**;
identical rows in phase P are one value (consistent with MIG-001). T01 case 2 then asserts one row for two identical
1500 rows in P, on both DAO variants; P-3 drops to Low (the result no longer depends on the session).

**Alternative.** Keep FN-002 and change design §6 to replicate the whole multiset (count-aware matching), with more
code in T02 and P-3 still High.

**Applied 2026-12-16.** Closure sweep (`grep -n 'occurrence\|two identical\|P-3\|High 2'` over the spec folder)
found and updated: requirements FN-002, its acceptance (new AND IT MUST), gate table, residual risk; design §6, §16,
P-3, count line; tasks T01 case 2, T05 scope and step 2, coverage row. Proposal O2 already read "once each".

**Correction found during the sweep.** The proposal above said the amended rule makes the result independent of the
session. That is true only if the walk keeps the in-memory set current: with a stale set, two identical rows in P
still yield two copies (the second save does not see the first's new row). Added DD-7 (the walks update the inverse
set in memory) and premise P-17 (`Phases.hbm.xml:543-545`, inverse, no cascade, so no SQL). Owner confirmed DD-7 on
2026-12-16 ("sí, confirmo DD-7, retoma T01"). T01 resumes with a re-issued brief (case 2 expects one row).
- **Tripwire decision 2026-12-16:** owner accepted the overrun ("sí, acepta el exceso y sigue con T02"); design §17
  test budget amended to ~430. T02 starts.

### BUG-OICR-QUANT-001-T02 — Manager: null-safe predicate, match values, type copy — status: PASS

- Date: 2026-12-16. Skills: `marlo-verify`. Effort: xhigh (phase replication). Review mode: parallel lens reviewers (2).
- **Attempt 1** — files changed: `ProjectExpectedStudyQuantificationManager.java` (overload, CRLF kept),
  `ProjectExpectedStudyQuantificationManagerImpl.java` (predicate `isSameQuantification`, match values, type copy, DD-7).
  - Implementer verification: clean compile 2429 / 1073 / 181; replication suite 36 runs, 8 failures (the four FN-003
    edit cases × 2 variants, red by design until T03); `ExpectedStudiesItemValidationTest` 6/6; Checkstyle delta 0
    (2 line-length violations before and after, lines 92 and 144, both pre-existing lines); hygiene ok.
  - Falsifiers executed on the post-change code, each red: (1) number `==` → 20/36 red, e.g.
    `savingTwiceAnUnchangedRowWithNumber569AddsNoRow[stale DAO]: phase 2 rows expected:<1> but was:<2>`; (2) type copy
    removed → FN-005 red on both (`expected same:<Activity [id=7, ...]> was not:<null>`); (3) `c.getComments() != null`
    restored in the delete walk → FN-004 red on both (`expected:<0> but was:<1>`); (4) DD-7 add removed → 16/36 red,
    incl. `twoIdenticalNewValuesInPlanningGiveOneRowPerLaterPhase[stale DAO]: expected:<1> but was:<2>`.
  - **Evidence re-run (Leader-inline): VERIFIED** — wiped classes; `mvn -o -pl marlo-web -am test
    -Dtest=ProjectExpectedStudyQuantificationManagerImplReplicationTest,ExpectedStudiesItemValidationTest` → compiled
    2429 / 1073 / 181; replication 36 run / 8 failures (all `editing…` cases, both variants); validation 6/6.
  - Reviewer A (reliability + risk, opus): **PASS**. Reviewer B (readability + resilience, opus): **PASS**.
  - ADVISORY (recorded, not tasks): `previousValues` must be a separate copy taken before the setters (same managed
    object → overload silently behaves as one-arg; T03 owns the snapshot, T05 checks it live); interface Javadoc should
    state that; predicate Javadoc says "copied by the walks" — only the save walk copies; double blank line before
    the closing brace; the save walk still swallows a failed delete without logging (pre-existing); an edit A→B where
    B already exists only in a later phase leaves two B rows there (design §6 as written — raised to the owner as a
    spec tension); deleting one of two identical rows in P removes the single forward copy until the next save
    (consistent with amended FN-002).
  - Implementer assumptions: `previousValues` typed `ProjectExpectedStudyQuantification`; public
    `saveExpectedStudyQuantificationPhase` gained a 4th parameter (only internal caller).
- spawns: implementer `not reported by host` (15 tool calls, ~116k tokens), ended complete; reviewer A (14 calls,
  ~85k), reviewer B (8 calls, ~60k), both ended complete.
- Requirements covered: FN-001, FN-002, FN-004, FN-005, FN-006, NF-001.
- **Running totals vs budget:** tasks 2 of 5; production LOC (`git diff --numstat marlo-data/`): interface +14/−0,
  impl +68/−59 → **82 lines added (net +23) vs ~55 budgeted for these two files (manager ~50, interface ~5)**; test
  LOC 413 of ~430; review rounds 3 of 7 (T01 1, T02 2 parallel). **Budget tripwire fired on production LOC added**
  (the rewrite of the save walk replaces ~59 lines) — escalated to the owner before T03 (not auto-approved).
- **Owner decision 2026-12-16** ("sí, acepta el exceso y aplica la enmienda"): production-LOC overrun accepted; spec
  tension resolved by amendment — design §6 (edit through the overload matches previous **and** new values),
  requirements FN-003 acceptance (new AND IT MUST: one 600 row where 600 already existed), tasks T02 scope. Closure
  sweep: `grep -n 'match values\|previous values' design.md requirements.md tasks.md` — §1 diagram and DD-3 describe
  the previous-value match and stay true (the new-value match is additive). T02 reopened for an amendment re-issue
  (no attempt consumed).
- **Amendment re-issue (no attempt consumed)** — files: impl (+70/−59 vs HEAD total), interface (+16/−0, CRLF),
  test (+1 case `editingToAValueALaterPhaseAlreadyHoldsLeavesOneRow`, 438 lines).
  - Red before: new case on both variants `phase 2 rows expected:<1> but was:<2>`.
  - Implementer verification: compile 2429 / 1073 / 181; replication 38 runs / 8 failures (the four one-arg FN-003
    cases × 2); validation 6/6; falsifier A (new-values match removed) → new case red both; falsifier B (number `==`)
    → 22/38 red; Checkstyle delta 0; hygiene ok.
  - **Evidence re-run (Leader-inline): VERIFIED** — 38 / 8 failures (all `editing…` one-arg cases), validation 6/6,
    compiled 2429 / 1073 / 181.
  - Reviewer (opus, lens checklist): **PASS** — the union never deletes a row matching neither value (FN-006 holds);
    one-arg path unchanged; snapshot in the test is a genuinely separate object.
  - ADVISORY: interface Javadoc first sentence still says "previous values … instead of the row's own values" (both
    sets are replaced now); failed delete still unlogged (pre-existing); later-phase rows equal to old or new value are
    replaced by design (DD-3); T03 must pass a snapshot built before the setters.
- spawns (amendment): implementer (13 calls, ~108k tokens) complete; reviewer (9 calls, ~61k) complete.
- **Running totals vs budget:** tasks 2 of 5; production lines added 86 (impl 70 + interface 16) vs ~55 for these
  files — overrun accepted by the owner; test LOC 438 vs ~430 (+8, the test case the owner approved with the
  amendment); review rounds 4 of 7.
- Status: **PASS** (T02 closed 2026-12-16). Continue gate: auto-approved (pre-approved mode); owner asked to continue
  to T03.

### BUG-OICR-QUANT-001-T03 — Action: replicate an edit by its previous values — status: PASS

- Date: 2026-12-16. Skills: `marlo-verify`, `error-handling-patterns`. Effort: medium. Review: checklist (1 reviewer).
- Decision: T03's Falsifier field corrected before the spawn — the action's snapshot order is not reachable from the
  unit suite (it does not run the action); checked by reading and live in T05 step 3 (`tasks.md` amended).
- **Attempt 1** — files changed: `ProjectExpectedStudiesAction.java` (+13/−1, LF; snapshot at :4156-4164 inside
  `if (studyQuantificationSave != null)`, first setter :4168, overload call :4183; `getId() != -1` branch untouched);
  interface Javadoc first sentence (CRLF kept); test: four FN-003 cases switched to `snapshotOf(row)` + overload
  (448 lines).
  - Implementer verification: compile 2429 / 1073 / 181; replication 38 / 0; validation 6 / 0; falsifier (mutated
    row itself as `previousValues` in `editingTheNumber…`) → red both `phase 2 rows expected:<1> but was:<2>`,
    restored byte-identical; hygiene ok.
  - **Evidence re-run (Leader-inline): VERIFIED** — wiped classes; mvn exit 0; replication 38 / 0, validation 6 / 0;
    `checkstyle.sh --baseline` on action, interface, impl, test → HEAD 15, working tree 15, delta 0.
  - Reviewer (opus, checklist): **PASS** — order confirmed by reading (lookup :4150-4152 → snapshot :4156-4164 →
    setters :4168 → call :4183); snapshot holds exactly the matched fields; no new NPE path; clear case byte-identical;
    `snapshotOf` runs before the setter in all five `editing*` cases.
- spawns: implementer (13 calls, ~98k tokens) complete; reviewer (13 calls, ~58k) complete.
- Requirements covered: FN-003 (incl. clear case and amended clause), NF-001, NF-002.
- **Running totals vs budget:** tasks 3 of 5; production lines added: impl 70, interface 16, action 13 = 99 (net +39)
  vs ~70 — over, impl/interface overrun already accepted; action within its ~15; test LOC **448 vs ~430 (+18)**;
  review rounds 5 of 7. **Budget tripwire fired on test LOC** — escalated to the owner (not auto-approved).
- **Tripwire decision 2026-12-16:** owner accepted the test-LOC overrun (448) and approved the T01-T03 commit
  ("sí, acepta el exceso y haz el commit").
