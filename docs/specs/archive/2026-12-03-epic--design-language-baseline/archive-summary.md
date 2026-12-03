# Archive Summary — Design Language Baseline

## Document Control

| Field | Value |
|---|---|
| Spec | `epic/design-language-baseline` |
| Original Spec Path | `docs/specs/epic/design-language-baseline/` |
| Archive Path | `docs/specs/archive/2026-12-03-epic--design-language-baseline/` |
| Archive Date | 2026-12-03 |
| Branch | `docs/design-language-baseline` (spec branch; Default Branch `staging`) |
| Final Status | **Done — PASS WITH WARNINGS** (validation 77 PASS, 13 WARN, 0 FAIL, 0 BLOCKED; R-1 … R-5 applied) |

## Outcome

`docs/ux-ui/design.md` now describes the redesign the code ships: tokens, components, namespaces, shell, side navs,
responsive rules, screen inventory with page modes and CTAs, decisions, waiver and retired-ID registers, and 40 stable
clause IDs. A new runbook (`reports/ai-context/redesign-screen-pattern.md`) tells an agent how to build a redesigned
screen, and the PRD, TRD, composition map and `CLAUDE.md` point at both. Documentation only: no code changed.

## Requirements Delivered

| Group | Delivered | Evidence |
|---|---|---|
| FN-001 … FN-018 | All | `validation-report.md` §6 |
| NF-001 … NF-005 | All (NF-004 advisory WARN) | `validation-report.md` §6 |
| AC-001 … AC-013 | Script PASS (exit 0) or owner-accepted | `tools/check-baseline.sh`; `execution.md` T11 entry |
| Execute-time amendments | A1 Innovations, A2 side navs, A3 coverage-audit gaps | `execution.md` A1 … A3 entries |

## Files Changed Summary

| File | Change |
|---|---|
| `docs/ux-ui/design.md` | v1.1: §4, §5.1, §5.2, §7, §8.4–8.6, §9, §12, §13 amended; clause IDs throughout |
| `reports/ai-context/redesign-screen-pattern.md` | New runbook, 12 steps |
| `reports/ai-context/frontend-composition-map.md` | New "Redesign Layer" section; `forms.ftl` note aligned |
| `docs/prd.md` | §9 #8 pointer |
| `docs/trd/trd.md` | §6.1 redesign-layer bullet; §6.4 macro rule by purpose |
| `CLAUDE.md` | UI row names the runbook |
| Spec folder | proposal, requirements, design, tasks, execution log, judgment ledger, `tools/check-baseline.sh`, `tools/inventory.tsv`, validation report |

Size outside the spec folder: 6 files, +637/−170. Review rounds: 21 of ~28.

## Test Evidence Summary

No `test-report.md` by design: a documentation-only epic has no `/akili-test` phase. Evidence is the DD-9 script
(`tools/check-baseline.sh`, exit 0, with falsifier runs per task) plus the owner-review ACs collected at each gate.

## Validation Summary

PASS WITH WARNINGS. After remediation R-1 … R-5, the remaining WARNs are advisory or pending items for `staging`.

## Accepted Warnings Or Follow-Ups

| Item | Kind | Where it lives |
|---|---|---|
| FN-014: `design.md:421` "Module specs MUST consume the tokens" without ID (owner decision) | Accepted | `execution.md` T08 entry |
| 5-01 / 7-02 duplication | Next constitution update | `validation-report.md` R-5 |
| NF-004 FTL fragments in §8.4; §13 #10 title; phase-chip row title; "Last Updated" date; runbook §8.6 pointer; §4 intro (R-6) | Optional clean-up | `validation-report.md` §7, R-6 |
| `.agents/implementer.md:62`, `.agents/reviewer.md:111` restate the old macro rule | Pending for `staging` | kaizen entry P3 |
| `AGENTS.md` "Frontend & Composition" lacks the runbook pointer | Pending for `staging` | kaizen entry P4 |
| `akili doctor --agents --fix`; nestjs-expert notices | Pending for `staging` | `execution.md` pending list |
| Kaizen P7 of `changes--partner-request-approval-per-unit` satisfied by T03 | Mark applied on `staging` | `execution.md` T03 entry |
| Stale comment `marlo-redesign.css:1688-1694` (says the project side nav is legacy) | Code follow-up | `execution.md` A2 entry |
| Poppins fetched on every page via `global.css:5` → `customLogin.css` | Code follow-up | `execution.md` A3 entry |

## Historical Notes

- The first redesign sweep read only `marlo-redesign.css` and its variables, and trusted a stale CSS comment. The owner
  found Innovations, the side navs and the login/home blocks; a systematic coverage audit then produced A3.
- The owner raised the LOC cap (~1,030 → ~2,000) and the review-round cap (~20 → ~28) during execution.
- The branch merges into `staging` only after this archive (owner rule); no push without asking.

## Diagrams

The spec has no `diagrams/` folder and made no baseline diagram slot stale.
