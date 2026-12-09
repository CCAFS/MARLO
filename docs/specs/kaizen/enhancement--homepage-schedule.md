# Kaizen Entry — enhancement/homepage-schedule

## Document Control

| Field | Value |
|---|---|
| Spec Path | `enhancement/homepage-schedule` |
| Date | 2026-12-02 |
| Branch | `docs/akili-spec-hygiene` (spec branch; apply-capable branch is `staging`) |
| Archive Run | 1 |
| Approval Mode | gated |

## Metrics

| Signal | Value | Source |
|---|---|---|
| Tasks executed | 13 | `tasks.md` §3 |
| Reviewer FAIL rework attempts | n/a — pre-AKILI, no `execution.md` | — |
| HALTs / FATAL_FAILs | 0 recorded | — |
| Pivots | 0 recorded; several product reversals logged as decisions (phase lanes, label column, zero-state) | `requirements.md` Decision Log 2026-08-20 |
| PRODUCT_BUGs | n/a — no `test-report.md` | — |
| Escaped defects | 4: `?html` parse error in Tomcat; milestone colour, stuck tooltip and unclosed `</section>` found by QA | `tasks.md` §1; `requirements.md` Decision Log 2026-08-19 |
| Validation FAIL / WARN | 0 / 9 (6 fixed by amendment, 3 accepted) | `validation-report.md` §2, §13 |
| Tasks closed under `REVIEW_WAIVED` / `REVIEW_SKIPPED` | n/a | — |
| Drift attributable | n/a — `docs/specs/audits/` holds no `drift-*.md` | — |

## Lessons

- **KZ-enhancement--homepage-schedule-1 — Behaviour changes to a specified feature were merged without amending its spec.** (Product + Methodology, Medium)
  - Root cause: five Jira changes (A2-2424, A2-2425, A2-2426, A2-2453 and `118cfcc535`) changed lane count,
    panel count, accessibility and layout of a card with an `Implemented` spec, with no `[SPEC:]` prefix and
    no spec edit. Nothing in the commit flow asks whether a change falls under an existing spec, so the drift
    surfaced only at validation, three months later.
  - Evidence: `validation-report.md` §6, §8 (V-3 to V-8); `git log origin/staging -- schedule.js dashboard.css dashboard.ftl`.
  - Standardization: → P1 (local), P2 (upstream)

- **KZ-enhancement--homepage-schedule-2 — Template verification ran against a replica, not the app's render path.** (Product, Medium)
  - Root cause: the harness configured FreeMarker without Struts' output format and rendered a Python replica
    of the markup, so a parse error (`?html`) and an unclosed `</section>` passed verification and reached
    Tomcat and QA.
  - Evidence: `tasks.md` §1 (first Tomcat run; third self-inflicted bug); `design.md` ADR-7.
  - Standardization: → P3

## Noted, not a lesson

- The adversarial review stopped at 15 of 46 agents on a usage limit; two dimensions were replaced by hand checks (`tasks.md` §5).
- The card was never rendered against real data, and the local database copies cannot do it (all 42 activities share one date).

## Pending Items

### P1

| Field | Value |
|---|---|
| Kind | standardization |
| Target | `.claude/skills/marlo-commit/SKILL.md` (§2, "When") |
| Edit | Add: "Before proposing a commit that changes user-visible behaviour, grep `docs/specs/` (active, not `archive/`) for the touched files or feature. If a spec describes that behaviour, amend it in the same change and use its `[SPEC:]` prefix, or say why not." |
| Severity | Medium |
| Status | applied (2026-12-04; the skill lives at ~/.claude/skills/marlo-commit/SKILL.md, outside the repository, so the edit is not in a commit) |

### P2

| Field | Value |
|---|---|
| Kind | upstream |
| Target | methodology |
| Edit | A change that alters behaviour an `Implemented` (not yet archived) spec describes should be routed through that spec: `/akili-quick` and the commit guidance check for a covering spec and require an amendment, so spec drift is caught at commit time rather than at `/akili-validate`. |
| Severity | Medium |
| Status | upstreamed (2026-12-04, docs/specs/kaizen/upstream-2026-12-04.md) |

### P3

| Field | Value |
|---|---|
| Kind | standardization |
| Target | `AGENTS.md` (frontend / FTL guidance) |
| Edit | Add: "An FTL change is verified by rendering it through the running app (Struts' FreeMarker configuration, auto-escaping on). An out-of-repo harness or replica is supporting evidence only and never closes the check." |
| Severity | Medium |
| Status | applied (2026-12-04; AGENTS.md "Operational Context Documentation › Frontend & Composition") |
