# Kaizen Entry — epic/design-language-baseline

## Document Control

| Field | Value |
|---|---|
| Spec Path | `epic/design-language-baseline` |
| Date | 2026-12-03 |
| Branch | docs/design-language-baseline |
| Archive Run | 1 |
| Approval Mode | gated |

## Metrics

| Signal | Value | Source |
|---|---|---|
| Tasks executed | 11 + 3 execute-time amendments (A1 … A3) | tasks.md, execution.md |
| Reviewer FAIL rework attempts | 8 (T01, T04, T05, T07, T09, A1, A2, A3 — one each) | execution.md task entries |
| HALTs / FATAL_FAILs | 0 | execution.md |
| Pivots | 0 | execution.md |
| PRODUCT_BUGs | n/a (no test phase) | — |
| Judgment-day severe findings | 12 confirmed in round 1; 0 open after round 2 | judgment.md |
| Validation FAIL / WARN | 0 / 13 | validation-report.md |
| Tasks closed under `REVIEW_WAIVED` (by flag) | 0 | execution.md |
| Tasks closed under `REVIEW_SKIPPED` (by task) | 0 | execution.md |
| Escaped defects (§3) | 2 in T09 (Reviewer PASS): runbook rules attributed to `7-09` and `8-03` that those clauses do not state | validation-report.md RC-2 |
| Owner-found scope gaps | 3 amendments (A1 Innovations, A2 side navs, A3 coverage audit) | execution.md A1 … A3 |

## Lessons

- **KZ-epic--design-language-baseline-1 — "Redesigned" was inferred from one stylesheet, so scope came back as three amendments.** (Product, Medium)
  - Root cause: the redesign sweep treated a screen as redesigned only when it used `marlo-redesign.css` variables,
    and it trusted the comment at `marlo-redesign.css:1688` calling the project side nav legacy. Redesigns written
    inside `global.css` (`.clusterMenu`, `global.css:9359-9770`), in their own sheets without variables
    (`innovationForm.css`, `customLogin.css`), or as home blocks were invisible to it.
  - Evidence: execution.md — amendments A1, A2, A3 (each opened by an owner question); the summary's correction of the
    stale CSS comment.
  - Standardization: → P1
- **KZ-epic--design-language-baseline-2 — A clause-ID citation was checked for existence, not for content.** (Product + Methodology, Medium)
  - Root cause: the T09 Reviewer confirmed that each `(<clause-id>)` in the runbook named a real clause, but not that
    the clause states the cited rule. Two invented rules ("resets never use `!important`" → `7-09`; "macro never
    inline in a view" → `8-03`) passed review and escaped to validation; attempt 1 had already failed on the same
    class (an invented "do not edit CSS" rule).
  - Evidence: execution.md — T09, attempts 1–2; validation-report.md — RC-2, R-4.
  - Standardization: → P2 (local), P5 (upstream)

## Noted, not a lesson

- Budget raise (~1,030 → ~2,000 LOC, ~20 → ~28 rounds) recorded in the spec `design.md` but not in `execution.md:13`,
  and the T11 size line was hand-counted (7 files, +639/−172 vs measured 6, +637/−170). Recurrence of
  KZ-changes--migrate-ad-authentication-to-cognito--auth-flow-1 (amendment closure sweep) → P6.
- Validation-time readability WARNs (§13 #10 title, phase-chip row, "Last Updated") — cosmetic, left as R-6.

## Pending Items

### P1

| Field | Value |
|---|---|
| Kind | standardization |
| Target | `reports/ai-context/frontend-composition-map.md` (Redesign Layer section) |
| Edit | Add: *"Redesign coverage is found from the views, not from one stylesheet: a screen is redesigned when its view loads a screen stylesheet or `global.css` carries its namespace block, whether or not it uses `marlo-redesign.css` variables. A CSS comment is not evidence of a screen's state; open the view."* |
| Severity | Medium |
| Status | applied (2026-12-04) |

### P2

| Field | Value |
|---|---|
| Kind | standardization |
| Target | `.agents/reviewer.md` (append) |
| Edit | Add: *"For every clause-ID or section citation in a documentation diff, open the cited clause and confirm it states the claim attributed to it; a citation to a real clause that does not hold the claim is a FAIL."* |
| Severity | Medium |
| Status | applied (2026-12-04) |

### P3

| Field | Value |
|---|---|
| Kind | guide-sync |
| Target | `.agents/implementer.md:62`, `.agents/reviewer.md:111` |
| Edit | Replace "extend an existing FTL macro before introducing a new component" with the DD-6 rule by purpose: a `customForm` macro is mandatory for any field that carries the QA hook or a server-side error; every control keeps `name`, `div[listname]`, `label[for]`, `img.qaComment`, `.fieldError` (`docs/ux-ui/design.md` 5-01, 8-01 … 8-03). |
| Severity | Medium |
| Status | applied (2026-12-04) |

### P4

| Field | Value |
|---|---|
| Kind | guide-sync |
| Target | `AGENTS.md` — "Operational Context Documentation › Frontend & Composition" |
| Edit | Add a bullet `- reports/ai-context/redesign-screen-pattern.md` under `frontend-composition-map.md`. |
| Severity | Low |
| Status | applied (2026-12-04) |

### P5

| Field | Value |
|---|---|
| Kind | upstream |
| Target | methodology |
| Edit | Reviewer persona template: "For every clause-ID or section citation in a documentation diff, open the cited clause and confirm it states the attributed claim; existence of the ID is not enough." |
| Severity | Medium |
| Status | upstreamed (2026-12-04, docs/specs/kaizen/upstream-2026-12-04.md) |

### P6

| Field | Value |
|---|---|
| Kind | digest-update |
| Target | KZ-changes--migrate-ad-authentication-to-cognito--auth-flow-1 |
| Edit | Add source `epic/design-language-baseline`: an owner budget raise amended the spec `design.md` §18 but its closure sweep missed `execution.md` Document Control (validation DC-1). Recurrence; severity stays Low unless already higher. |
| Severity | Low |
| Status | applied (2026-12-04, merged into the digest row KZ-changes--migrate-ad-authentication-to-cognito--auth-flow-1) |

### P7

| Field | Value |
|---|---|
| Kind | factual-sweep |
| Target | `reports/ai-context/redesign-screen-pattern.md` (last section, "the spec behind the clause IDs") |
| Edit | Repoint `docs/specs/epic/design-language-baseline/` → `docs/specs/archive/2026-12-03-epic--design-language-baseline/` (moved by `/akili-archive`). |
| Severity | Low |
| Status | applied (2026-12-04) |
