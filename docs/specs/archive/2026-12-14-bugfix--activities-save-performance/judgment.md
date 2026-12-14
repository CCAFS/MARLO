# Judgment Day — Design Review Ledger

| Field | Value |
|---|---|
| **Target** | `design.md` (draft, uncommitted) judged against `requirements.md` + `proposal.md` |
| **Mode** | judgment_day, `/akili-specify` Step 2.5 **Review Design** |
| **Judges** | Two blind, read-only judges on `sonnet` (author: `opus`), identical prompt and scope |
| **Code base** | `ceae5507a4` (staging HEAD at review time; one commit past `7a75da236a`, touching only another spec) |
| **Round** | 1 — frozen ledger |
| **State** | **approved** (2 rounds) |

## Ledger

| ID | Finding | Judge A | Judge B | Status |
|---|---|---|---|---|
| **JD-1** | **P-7 refuted.** `OpenSessionInViewFilter` (`web.xml:26-38`) binds the session, while `MARLOCustomPersistFilter` begins its transaction through the raw Hibernate API (`:115`), outside Spring's synchronization. So each `@Transactional` manager call (`ActivityManagerImpl.saveActivity:238`, `deleteActivity:142`, …) is treated by `HibernateTransactionManager` as a new transaction and commits physically on return (`HibernateTransactionManager.doCommit`). DD-8 alone cannot deliver NF-004 / AC-10. Also, proposal S6 (one transaction for the whole save) has no DD | SEVERE (J-1) | SEVERE (J-1) | **confirmed severe** |
| **JD-2** | §6.3 step 6 scope is ambiguous. For mismatched links, "in scope" must be decided by the **link's** `id_phase`, which reproduces 15,425; deciding it by the activity's phase gives 1,941. The re-application of step 4 after step 6 also needs its target set pinned, with a duplicate-link check after step 6 | WARNING (J-4) | SEVERE (J-2) | **confirmed, severity contradicts** |
| JD-3 | §6.2 says `deleteActivity` deactivates the current row's own links, but no DD adds it: DD-5 covers future copies only. Today `deleteActivity` deactivates the activity row only (`ActivityMySQLDAO.deleteActivity:42-47`; TODO at `ProjectActivitiesAction.java:145`) | SEVERE (J-2) | — | suspect |
| JD-4 | NF-005 / AC-11 (audit) has no design coverage. The design needs to confirm the audit listener works at flush level, independent of which manager does the write, now that DD-2/DD-3 write through DAOs | WARNING (J-3) | — | info |
| JD-5 | "1.46 M rows" applies to `deliverable_activities` (1,462,766); `activities` has 36,542. The maintenance-window caution applies to one index only | — | WARNING (J-3) | info |
| JD-6 | DD-6 should state that `activity == resultActivity` by reference today; that aliasing is why the Reporting branch works | SUGGESTION (J-5) | — | info |
| JD-7 | S6 dropped without a Decision Log line | SUGGESTION (J-6) | (inside J-1) | folded into JD-1 |
| JD-8 | P-8 citation drift: the source-id lookup is at `DeliverableActivityManagerImpl.java:172-174`, not `:176` | — | SUGGESTION (J-4) | info |

## Premise verdicts (both judges)

| P | A | B |
|---|---|---|
| P-1…P-5, P-8…P-12, P-14 | confirmed | confirmed (P-8 minor drift) |
| P-6, P-13 | not re-run | not re-run |
| **P-7** | **refuted** | **refuted** |

## Counts

Confirmed severe: 1 · confirmed with severity contradiction: 1 · suspect: 1 · info: 5.

---

## Round 1 — fix delta and scoped re-judgment

**Fix delta (round 0 → 1):**
- DD-11 added: one section-level `@Transactional` method, which reinstates S6.
- P-7 rewritten as refuted.
- P-15 added (the audit listener is registered on the SessionFactory).
- §6.3 step 6 now scoped by the link's phase, with steps 6a and 6b added.
- DD-5 now deactivates the current-phase links too.
- DD-6 states the aliasing.
- Row counts per table corrected.
- P-8 citation corrected.

| ID | Judge A | Judge B | Status |
|---|---|---|---|
| JD-1 | PARTIAL | PARTIAL | **open.** Both judges: how DD-11 interacts with the filter's raw `beginTransaction()`/`commit()` is unresolved statically. Hibernate 5.6.15 `TransactionImpl.begin()` should throw on an active non-JTA transaction, yet `@Transactional` saves on this path succeed today. Judge B also noted that DD-11 did not say whether its inner calls are same-instance calls or go through the proxy |
| JD-2…JD-8 | RESOLVED | RESOLVED | closed |
| JR1-A2 / JR1-A3 | SUGGESTION: DD-6 should name the edit; P-15 citation should be `:47-52` | — | info |

## Round 2 — final bounded fix (delta round 1 → 2)

- DD-11 requires plain same-instance inner calls (a single boundary) and is made conditional on P-16.
- New P-16 (`UNVERIFIED`, High): the transaction mechanics, settled by a **T02 runtime spike** before any code. A negative result goes to the Pivot Protocol.
- requirements.md §7 gains a success-path check for transaction wiring errors.
- DD-6 names the edit (`resultActivity`), and the P-15 citation is corrected.

## Round 2 — final scoped re-judgment

| ID | Judge A | Judge B | Status |
|---|---|---|---|
| JD-1 | RESOLVED | RESOLVED | **closed.** DD-11 is conditional on P-16, P-16 is a visible `UNVERIFIED` High row settled by the T02 runtime spike before any code, the Pivot Protocol is the named fallback, and the success-path gate is present |
| JR2-A1 | SUGGESTION: the budget should list the new T02 slot | — | applied (§17 now lists T01–T10) |
| JR2-B6 | — | WARNING: the §7 prose said "four classes" after the fifth manual row was added | applied ("Five classes…") |

**Totals:** 2 fix rounds (the ceiling). Confirmed severe fixed: JD-1 (with its runtime proof deferred to T02). Confirmed with severity contradiction fixed: JD-2. Suspect fixed: JD-3. All info items applied.

**State: approved**

JUDGMENT: APPROVED ✅
