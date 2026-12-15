# Validation Report — Remove the TIP module (CHG-TIPRM-001)

## 1. Document Control

| Field | Value |
|---|---|
| Spec | `docs/specs/changes/remove-tip-module/` (CHG-TIPRM-001) |
| Branch / HEAD | `feature/remove-tip-module` @ `74e8288d42` (worktree `../MARLO-tip`, not pushed) |
| Date | 2026-12-14 |
| Validator | Opus 5.5 (T3). The Implementer ran on sonnet, so author ≠ auditor holds. Requirement coverage was audited by a separate read-only `akili-reviewer` (opus) that had not reviewed the tasks' diffs as a whole |
| `test-report.md` | Not present. `/akili-test` was not run; coverage is verified directly from `execution.md` evidence |
| Deliverable / AI Agent | software / no, so there is no eval gate |

## 2. Summary

**Verdict: PASS (after remediation).** The implementation conforms. The 10 spec-document findings (F1–F10) were corrected on the user's instruction the same day, with a closure sweep (§11). NF-003 stays BLOCKED by design until archive fills the commit hashes.

| Area | Result |
|---|---|
| Tasks (6) | PASS: all `[x]`, each with execution evidence |
| Files (design §2) | PASS: every listed file deleted or edited; one extra file (parse test), approved |
| Build integrity | PASS: fresh clean compile and suite on `74e8288d42` |
| Requirement coverage | 21 PASS · 1 WARN (FN-005 "as before", argued not reproduced) · 1 BLOCKED (NF-003, filled at archive) · 0 FAIL |
| Design conformance | PASS after remediation: 10 spec-document findings fixed (no code change needed) |
| Archive readiness | **Ready**, see §12 |

## 3. Task Completion

| Task | Status | Evidence in `execution.md` | Result |
|---|---|---|---|
| T01 routes, actions, views, menus | `[x]` attempt 1 | compile, parse test 4/0 plus a red run, route grep 0, Reviewer PASS | PASS |
| T02 data layer, constants, PP email | `[x]` attempt 1 | compile, falsifier (cannot find symbol), Checkstyle delta 0, Reviewer PASS | PASS |
| T03 i18n | `[x]` attempt 1 | 19 → 0 keys ×6, suite 1709/0/0/6, Reviewer PASS | PASS |
| T04 migrations | `[x]` attempt 1 | throwaway counts, idempotency, 2 falsifiers, Leader re-run, Reviewer full PASS | PASS |
| T05 docs | `[x]` attempt 1 | sweep 17 → 7, Reviewer PASS | PASS |
| T06 verification and smoke | `[x]` signed off | static gates, local boot with migrations, routes, menus, PP save, falsifier (P-9 refuted) | PASS |

## 4. File Existence

All 38 code files in design §2 match `git diff --name-status 6782a7f711 HEAD`: 18 deleted, 17 modified, 3 added. The added files are the two migrations and `SuperadminMenuTemplatesParseTest.java`; the parse test comes from T01 and its budget was approved. The TIP package and asset folders are absent on disk. The 7 docs named in design §10 were edited.

## 5. Build Integrity (fresh, `74e8288d42`)

| Gate | Command | Result |
|---|---|---|
| Clean compile | classes wiped; `mvn -o -pl marlo-utils,marlo-data,marlo-web -am test-compile -DskipTests` | EXIT=0; 5 / 2429 / 1073 / 171 sources compiled |
| Unit suite | `mvn -q -o -pl marlo-web -am test` | EXIT=0; 1709 run / 0 fail / 0 err / 6 skipped |
| Checkstyle | delta against base (T06) | 0. Code unchanged since T06 (`git diff a9f2414122 HEAD -- marlo-*` empty) |
| Boot smoke | T06, second instance on a throwaway copy | Flyway applied both migrations; app up |

## 6. Requirement Coverage

Clause-level audit by the independent reviewer. Every scenario and every `BUT` / `AND IT MUST` clause is owned by a named task.

| Clause | Task | Evidence | Result |
|---|---|---|---|
| FN-001 routes gone | T01 | no `struts-tip.xml`, 4 actions deleted, route grep 0 | PASS |
| FN-001 THEN "no action mapped" | T06 | only `/superadmin/tipManagement.do` gives 404; the three root routes fall to `default-action-ref login` (P-15). The scenario text was not reworded | PASS after F10 (scenario reworded to the observed behavior) |
| FN-001 BUT no TIP content | T06 | login page or redirect, no TIP content | PASS |
| FN-001 AND no TIP class instantiated | T01/T06 | the classes do not exist | PASS |
| FN-002 no main-menu entry; others intact | T01/T06 | `main-menu.ftl`; smoke menu list | PASS |
| FN-003 no System Admin entry, for any program or flag | T01/T06 | `menu-superadmin.ftl`; parse test plus a red run | PASS |
| FN-004 BUT no TIP-team email | T02/T06 | block and method deleted; smoke sent exactly 2 role emails | PASS |
| FN-004 AND role emails still sent | T02/T06 | `email_logs` 18269/18270 | PASS |
| FN-005 Reports Management renders and saves "as before" | T01/T06 | renders; a small save works; the large-template INPUT is pre-existing by reasoning, not reproduced on base | **WARN** |
| MIG-001..005, "must NOT delete other rows" | T04 | counts 9/6 → 0/0, other rows unchanged, idempotent, no ids, historical files untouched | PASS ×6 |
| FN-006 nothing TIP left | T01–T03 | independent grep: hits only migrations, vendor `qtip2`, test javadoc | PASS |
| FN-007 shared code intact, only `AESConvert` removed | T02 | compile plus suite | PASS |
| NF-001 compile, Checkstyle delta 0 | all | §5 | PASS |
| NF-002 suite `-am` | T03/T06 | §5 | PASS |
| NF-003 recovery commits recorded | T05 / archive | placeholder in `parameters/agent-context.md` | **BLOCKED** (archive fills it) |
| OPS-001 (withdrawn) release note | T06 | draft in `execution.md` | PASS |
| DOC-001 each doc records the removal | T05 | `trd.md` and `roles-permissions-catalog.md` only had TIP deleted, with no removal line | PASS after F9 (DOC-001 wording clarified: inventory lists only drop the entry) |

## 7. Linting & Code Quality

- Checkstyle delta 0; CRLF kept in `ProjectPartnerAction.java`; GPL header on the new test.
- **4R advisory (not spec violations):**
  - *Reliability:* two **pre-existing** Reports Management defects were found in the smoke and left unfixed, out of scope.
    - A 64 KB OICR template exceeds Struts 6.8's default multipart string limit, and the save silently returns INPUT.
    - `save()` calls `setId(reportConfigurationSave.getId())`, which is always null, so every save inserts a new `report_configurations` row.
  - *Risk:* schema validation is off (`hibernate.cfg.xml:16-20`), so boot never proves schema agreement in MARLO. This is a repo-wide fact worth a TRD note (P-9).
  - Carried from `execution.md`: the T01 Reviewer advisories (a whitespace-only line in `struts-json.xml`; a module-relative path in the parse test).

## 8. Design Conformance

The implementation matches design §2–§4. Findings are all in the **spec documents**, mostly left over from the decisions taken after specify: P-5 closed, OPS-001 withdrawn, P-9 refuted.

| # | Sev | Finding | Fix |
|---|---|---|---|
| F1 | MED | `proposal.md` still describes the dump (:8-9, :111, R1 :139), Q1/Q2 open (:136-137) and the forks UNVERIFIED (:39). It was missed by the OPS-001/P-5 amendment | update spec |
| F2 | MED | `design.md` still shows P-5 UNVERIFIED (:174, :220) and the ledger count "13 verified, 2 UNVERIFIED" (:194) is stale (P-9 refuted, P-15 and P-5 settled) | update spec |
| F3 | MED | `requirements.md:165` Q2 still "to be confirmed", although the Decision Log closed it | update spec |
| F4 | MED | `tasks.md` T06 (:153, :163) still asks to draft a "Dump `tip_parameters`" note | update spec |
| F5 | MED | Rollback: design :154 and the recovery note say `git revert` restores everything, but reverting T04 deletes migrations Flyway already applied (behavior after `repair()` is unverified). Correct advice: revert the code commits only (T01–T03, T05), keep T04, and add forward migrations | update spec |
| F6 | LOW-MED | `tasks.md:164` T06 falsifier ("keep `hibernate.cfg.xml:435` → boot fails") is stated as fact but was not run | mark "predicted, not exercised" |
| F7 | LOW | `execution.md:232, :253` still mention "the OPS-001 dump" without an inline correction | add a correction pointer |
| F8 | LOW | Figures: review rounds 7 (design :188) vs 8 (execution); sweep baseline 15 (tasks :27, :139, :143) vs 17 observed; "4 TIP actions" use `TipParameters` (design P-2, T02) vs 3 real; LOC breakdown 99+18+11 = 128 ≠ 133; branch name without `feature/` (tasks :8) | update spec |
| F9 | LOW | DOC-001 and proposal :68 ask each doc to "record the removal (and recovery commit)". `trd.md` and the roles catalog only deleted TIP | add one removal line to the TRD, or reword DOC-001 |
| F10 | LOW | FN-001 scenario (requirements :93) expects "no action mapped" for all 4 routes; observed only for the superadmin one (P-15) | reword the scenario |

**Proposal alignment:** scope delivered and non-goals respected. Success criteria were met; the compile count is 1073 against the "~1040" estimate. Two approved changes from the proposal (dump withdrawn, P-5 by owner decision) are not reflected in its text (F1).

## 9. Test Evidence Summary

- **Automated:**
  - `SuperadminMenuTemplatesParseTest` 4/0, with a recorded red run.
  - `ExceptionEmailTest` still masks the renamed sample, with a recorded red run.
  - Full suite 1709/0/0/6.
- **Migrations:** throwaway schemas (T04 Implementer and Leader), plus boot-time Flyway on a staging-level copy (T06).
- **Manual or scripted smoke (T06):** routes, menus, Reports Management, Project Partners PL save with an `email_logs` check.
- **Gap:** no `test-report.md`. Acceptable for a removal with no new behavior; `/akili-test` is not recommended.

## 10. Agent Guide / Constitution Impact

- `execution.md` has no `## Constitution Impact` block. No module was created or reshaped, so no child guide is needed.
- **Constitutional edits** to `docs/trd/trd.md` and `docs/ux-ui/design.md` are recorded in the Decision Log, with the condition that the IBD team lead plus one other lead review them **before the merge into `staging`**. This is open.
- Pending for `/akili-archive`: fill the recovery commit hash (NF-003); consider a TRD note that `hbm2ddl` validation is off (P-9), applied on `staging` as a side effect.

## 11. Remediation

**Applied 2026-12-14 (user: "corrige todo").** R1 and R2 done; R3 and R4 remain open.

| Finding | Where fixed |
|---|---|
| F1 | `proposal.md` standfirst, flags row, option C, Recovery (code commits only, never T04; row not kept), Q1–Q3 closed, R1, the one-revert note |
| F2 | `design.md` reverted-behavior row, ledger count, Open Risks (P-5 settled; constitutional review added) |
| F3 | `requirements.md` Q2 closed |
| F4 | `tasks.md` T06 requirements line and release-note line |
| F5 | `design.md` §14 Rollback, `proposal.md` Recovery, `tasks.md` rollback and T05 "Done when", `parameters/agent-context.md` recovery note: revert the code commits only, never the migration commit; restore through forward migrations |
| F6 | `tasks.md` T06 falsifier: states what ran and marks the mapping-only variant as predicted, not exercised |
| F7 | `execution.md` :133, :232, :253 marked superseded |
| F8 | review rounds amended to 8 in design §15; sweep baseline 15 estimated / 17 observed in tasks; P-2 and T02 consumers say 3 actions; LOC corrected to 132 added (code 122 + docs 10) / 1,729 deleted; branch name `feature/remove-tip-module` |
| F9 | DOC-001 and proposal Docs row: a doc either records the removal or drops the TIP-only inventory entry |
| F10 | FN-001 scenario reworded to the T06 observation (P-15), `/superadmin/tipManagement.do` added |

Closure sweep run after editing: `dump`, `UNVERIFIED`, `fails at boot`, `validate`, `15 lines`, `git revert`, `4 actions` across proposal, requirements, design, tasks and `parameters/agent-context.md`. Remaining hits are only the Decision Log entry withdrawing OPS-001 and the new rollback text, both correct. The fixes are documentation-only and were not sent to another review round: the execution review budget (8/8) was spent, and validation is not an execute task.


| # | Action | Type | Blocks archive |
|---|---|---|---|
| R1 | Fix F1–F5 (stale P-5 / OPS-001 text, rollback advice) | spec edit | yes |
| R2 | Fix F6–F10 (falsifier wording, figures, DOC-001, FN-001 scenario) | spec edit | no (recommended) |
| R3 | Record the two Reports Management defects as follow-up work (Jira or a bugfix spec) | follow-up | no |
| R4 | Constitutional review of `trd.md` and `ux-ui/design.md` | human gate | blocks merge, not archive |

Correction closure applies to R1/R2: after editing, search the whole spec folder for `dump`, `UNVERIFIED`, `validate`, `fails at boot`, `15 lines` and `git revert` (forward sweep), and for references to the edited sections (backward sweep).

## 12. Archive Readiness Recommendation

**Ready to archive.** The code is done and verified, no FAIL remains, the spec documents match the delivered state, and the only WARN (FN-005) is accepted as the documented pre-existing Reports Management defect. Open items that do not block archive: R3 (follow-up for the two Reports Management defects) and R4 (constitutional review before the merge into `staging`).

```text
/akili-archive changes/remove-tip-module
```

Archive after merging into `staging`, or archive on the branch first and merge after the constitutional review.
