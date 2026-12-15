# Kaizen Entry — changes/remove-tip-module

## Document Control

| Field | Value |
|---|---|
| Spec Path | `changes/remove-tip-module` |
| Date | 2026-12-15 |
| Branch | feature/remove-tip-module (spec branch; apply-capable branch is `staging`) |
| Archive Run | 1 |
| Approval Mode | gated |

## Metrics

| Signal | Value | Source |
|---|---|---|
| Tasks executed | 6 (all PASS attempt 1) | tasks.md, execution.md |
| Reviewer FAIL rework attempts | 1. The post-T06 P-9 amendment: the release-coupling reasoning did not match the source | execution.md — P-9 amendment, round 7 |
| HALTs / FATAL_FAILs | 0 | execution.md |
| Pivots | 0 | execution.md |
| PRODUCT_BUGs | n/a (no `test-report.md`) | — |
| Judgment-day severe findings | none recorded | — |
| Validation FAIL / WARN | 0 / 3 before remediation (plus 10 spec-document findings F1–F10, all fixed); 0 / 1 after | validation-report.md |
| Premises refuted | 1 (P-9) | design.md §16, execution.md T06 |
| Budget tripwires | 3 (added LOC, deleted LOC, review rounds 7 → 8), all user-approved | execution.md Budget Tracking |
| Tasks closed under `REVIEW_WAIVED` (by flag) | 0 | execution.md |
| Tasks closed under `REVIEW_SKIPPED` (by task) | 0 (T06 was skip-eligible, but its file edits got a checklist review) | execution.md |
| Escaped defects (§3) | 0 code defects. 10 spec-document defects surfaced at validation, none in a `REVIEW_SKIPPED` task | validation-report.md |

## Lessons

- **KZ-changes--remove-tip-module-1 — Rollback advice that says "`git revert` the change" would delete migrations Flyway has already applied.** (Product, Medium)
  - Root cause: the design template's "rollback path" (general-setup `design.md` §14) does not separate code commits from migration commits. design.md §14 and the recovery note in `parameters/agent-context.md` both said a single revert restores everything, including the commit adding `…1533` / `…1534`. Reverting it leaves `schema_version` pointing at deleted files, and `MarloFlywayConfiguration` runs `repair()` on that at boot with unverified behavior.
  - Evidence: validation-report.md §8 F5. Fixed in design.md §14, proposal.md Recovery, tasks.md rollback, `parameters/agent-context.md`.
  - Standardization: → P1
- **KZ-changes--remove-tip-module-2 — Boot was taken as schema validation, but MARLO's Hibernate never validates the schema.** (Product, Medium)
  - Root cause: no baseline document states that `hibernate.hbm2ddl.auto=validate` sits inside an XML comment in `hibernate.cfg.xml:16-20`. The proposal and design took the commented line as active (P-9). T02's falsifier and the T06 boot check rested on it, and design §14 overstated the release-coupling risk.
  - Evidence: execution.md T06, "Falsifier (P-9 refuted)": a restored `TipParameters` mapping booted against the dropped table. design.md §16 P-9.
  - Standardization: → P2

## Noted, not a lesson

- **A dated snapshot was nearly "fixed" as stale.** A one-line edit to `logging-standardization/agent-context.md` was proposed and applied, then reverted when the Reviewer showed the line sat in a "kept as history" section. Below the bar; a near-miss of editing history.
- **Pre-existing defects found by the smoke.** Reports Management: a large template exceeds the Struts multipart string limit, and `save()` inserts a new row on every save. Out of scope; no follow-up opened yet.
- **Sweep baseline estimate.** 15 was estimated, 17 observed (two "dissemination" false positives in an obligation-keyed regex). Friction only.

## Pending Items

### P1

| Field | Value |
|---|---|
| Kind | standardization |
| Target | `AGENTS.md` (§ Database Migrations) |
| Edit | `- A rollback never reverts a commit that added an already-applied migration: revert the code commits only and restore data or schema through a new forward migration.` |
| Severity | Medium |
| Status | pending |

> Re-verified 2026-12-15 (true; `MarloFlywayConfiguration.java:94-96`, Flyway 4.0.1). Still `pending`: it targets `AGENTS.md`, a constitutional document, and waits for its review. Amended text to apply instead of the Edit above:
> `- Never roll back by reverting a commit that added a migration Flyway may already have applied: the revert does not undo the SQL it ran, and its schema_version row stays behind with no file (MarloFlywayConfiguration's repair() does not remove it). Revert the code commits only and undo the schema or data with a new forward migration.`

### P2

| Field | Value |
|---|---|
| Kind | standardization |
| Target | `docs/trd/trd.md` (§3 data model / persistence) |
| Edit | `Hibernate does not validate the schema at boot: hibernate.hbm2ddl.auto=validate is commented out in marlo-data/src/main/resources/hibernate.cfg.xml (INT vs BIGINT keys). App startup proves mappings load, not that tables and columns exist.` |
| Severity | Medium |
| Status | pending |

> Re-verified 2026-12-15 (true; `hibernate.cfg.xml:16-21` is one XML comment, and no other `hbm2ddl` setting exists). Still `pending`: it targets `docs/trd/trd.md`, a constitutional document, and waits for its review. Amended text for a TRD §3.1 bullet after "Schema migrations":
> `- **Schema validation:** none at boot. hibernate.hbm2ddl.auto=validate sits inside an XML comment in marlo-data/src/main/resources/hibernate.cfg.xml:16-21 (some tables use INT keys where mappings expect BIGINT), and nothing else sets hbm2ddl. A clean startup proves the mappings load, not that the mapped tables and columns exist.`
> When applied, it supersedes `docs/specs/audits/drift-2026-12-10.md` L6, whose premise (validate is active) is false. Do not apply L6 as written.

### P3

| Field | Value |
|---|---|
| Kind | digest-update |
| Target | KZ-epic--design-language-baseline-2 |
| Edit | Add `changes/remove-tip-module` as a source. Recurrence: premise P-9 cited `hibernate.cfg.xml:20` as proof that `validate` is active. The line exists but sits inside an XML comment: the citation was checked for existence, not content. Keep severity Medium. |
| Severity | Medium |
| Status | applied (2026-12-15) |

> Re-verified 2026-12-15 and applied amended: the `:20` citation could not be confirmed (P-9 cites `:16-20` after its amendment), and the audit `drift-2026-12-10` L6 was a second recurrence. The merged text is in the digest note "Apply pass 2026-12-15".

### P4

| Field | Value |
|---|---|
| Kind | digest-update |
| Target | KZ-changes--migrate-ad-authentication-to-cognito--auth-flow-1 |
| Edit | Add `changes/remove-tip-module` as a source. Recurrence: the P-5 / OPS-001 amendments during execute swept design, requirements and tasks but skipped `proposal.md` and three `execution.md` lines. Validation found 7 surviving contradictions (validation-report F1–F4, F7). |
| Severity | Medium |
| Status | applied (2026-12-15) |

> Re-verified 2026-12-15 and applied amended: the original text said design, requirements and tasks were swept, but stale text survived in all three. `proposal.md` was missed entirely, and validation recorded 5 findings, not 7. The `tasks.md` rollback line (`execution.md:266`) was added.

### P5

| Field | Value |
|---|---|
| Kind | digest-update |
| Target | KZ-changes--partner-request-routing-specificity-1 |
| Edit | Add `changes/remove-tip-module` as a source. Recurrence: the design budgeted "~40 added" and left out the T01 parse test (99 lines). The tripwire fired at T01 and the budget was amended to ~150. |
| Severity | Low |
| Status | applied (2026-12-15) |

> Re-verified 2026-12-15 and applied amended: the digest row stays **High**, so this item's Low does not lower it. The text also records that `general-setup/design.md:48` already held the rule when it recurred.
