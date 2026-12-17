# Archive Summary — Specificity Filter Bar

> **Delivered.** The Specificities tab of PTF Parameters has a two-row filter bar: larger section chips with a check
> mark when pressed, an always-visible "Showing X of N", Clear all only while filtering, inert zero-count chips, and a
> constant 124 px bar at the desktop width. The posted field set is unchanged. Validation PASS with 2 owner-accepted
> design-gate WARNs.

## Document Control

| Field | Value |
|---|---|
| Spec ID | CHG-SPECFILT-001 |
| Original Spec Path | `docs/specs/changes/specificity-filter-bar/` |
| Archive Path | `docs/specs/archive/2026-12-17-changes--specificity-filter-bar/` |
| Archive Date | 2026-12-17 |
| Branch | `feature/specificity-previews` (spec branch; `staging` is apply-capable) |
| Depth / Approval | Lite / gated |
| Final Status | **Complete — validated PASS (2 WARN accepted)** |

## Requirements Delivered

| Requirement | Outcome |
|---|---|
| FN-001 Two-row bar | Delivered — chip lines share one left edge; end group wraps as a unit; borderless Expand/Collapse |
| FN-002 Section chip | Delivered — 28 px, count badge, check mark, divider after "All sections", `aria-pressed` kept |
| FN-003 Chips with no rows | Delivered — `aria-disabled`, focusable, activation ignored; pressed chips and "All sections" never disabled |
| FN-004 Count and announcement | Delivered — visible count outside the live region, filters announced once, focus to search after Clear all |
| FN-005 Height | Delivered **as amended** — constant at the desktop width (124 / 124 px); may grow one line at narrower widths |
| FN-006 Posted fields | Delivered — 1,659 controls, `cf75f527914f01c2`, equal before and after |
| NF-001…NF-006 | Delivered — tokens only, i18n, brand focus ring (measured), cache-busting, gates green, regression walk |

## Files Changed Summary

| File | Change |
|---|---|
| `marlo-web/.../views/superadmin/marloParameters.ftl` | Two-row markup, check icons, divider, count, Clear all moved, refs `?20261217` |
| `marlo-web/.../js/superadmin/marloParameters.js` | Visible count, announce node, Clear all toggle, zero-count `aria-disabled` + guard |
| `marlo-web/.../css/superadmin/superadmin.css` | Bar and chip rules replaced, focus ring, dead rules removed |
| `marlo-web/src/main/resources/global.properties` | `marloParameters.filter.sectionLabel`, `marloParameters.filter.showing` |
| `MarloParametersTemplateParseTest.java` | New two-row test; one consumer message updated |
| `docs/specs/domain/parameters/agent-context.md` | Bar layout and zero-count rule |

Commits: `d2e5037972` (spec), `39c79d27eb` (T01), `020a4036f6` (T02), plus the validation and archive commits.

## Test Evidence Summary

- Automated: 1,911 tests, 0 failures; parse test 18 / 18 with the new test red first on its assertion; falsifiers 1–2 red.
- Live: `probes/t02-live-verification.md` + 4 screenshots; falsifier (a) red with the zero-count guard removed; bar
  height 130 / 170 px before → 124 / 124 px after at 1061 px.
- No `/akili-test` run and no `test-report.md`: accepted with the validation report (coverage from T01 + T02).

## Validation Summary

PASS. 0 FAIL, 2 WARN (design gate: URL scan `Unevaluated`, first visit unverified), both accepted by the owner on
2026-12-17. 7 advisories recorded (`validation-report.md` → Linting & Code Quality).

## Accepted Warnings Or Follow-Ups

| Item | Disposition |
|---|---|
| R1, R2 design-gate WARNs | Accepted (precedent CHG-SPECSIMP-001) |
| A-1 hovered zero chip tint border, A-2 `color-mix` without fallback, A-3 whole count text styled | Accepted by the owner at the HITL check |
| A-4 unused key `marloParameters.filter.sections` | Optional cleanup in a later change |
| A-5 agent-context note longer than one line, A-6 "share one `top`" wording | Documentation only; no action |
| A-7 FN-006 hash not baselined in `?edit=true` | Low risk: no named control added in any state |

## Historical Notes

- **P-8 settled at T01's pre-flight:** the staging merge removed the TIP specificities, so the posted-field baseline
  moved from 1,707 / `f39d3699b5c9db3b` to 1,659 / `cf75f527914f01c2`.
- **FN-005 amended (owner option A):** T02 measured +34 px at 640 px and +35.5 px at 806.75 px with a filter; reserving
  the check-mark and Clear all widths (option B) was rejected.
- **Review rounds 4 of 3:** T01 and T02 each needed one rework; the tripwire stopped the run and the owner authorized the
  fourth round. LOC stayed within budget (~213 added vs ~260).

## Diagrams

None — the spec has no `diagrams/` folder and its design altered no baseline diagram slot.
