# Validation Report — Specificity Filter Bar

> **Verdict: PASS with 2 WARN.** Every requirement and clause is met with evidence. Both WARNs come from the design gate
> (the URL scan and the first-visit pass could not run on a super-admin screen) and follow the precedent of the sibling
> specs on the same screen. No FAIL. Archive-ready: the owner accepted the two WARNs (2026-12-17).

## Document Control

| Field | Value |
|---|---|
| Spec | CHG-SPECFILT-001 — `changes/specificity-filter-bar` |
| Validated at | `020a4036f6` (code identical to `39c79d27eb`: `git diff --stat 39c79d27eb..HEAD -- marlo-web marlo-data` is empty) |
| Branch | `feature/specificity-previews` (worktree `../MARLO-specificity-previews`) |
| Date | 2026-12-17 |
| Validator | Claude Code session on opus (T3). Implementer was sonnet, so author ≠ auditor holds for the code. The validator also led the run and made the FN-005 / DD-6 amendment; that edit was audited by an independent Reviewer (T02 attempt 2 PASS) |
| Deliverable / AI Agent | software / no — no video gate, no eval gate |
| test-report.md | none — `/akili-test` was not run; coverage is taken from T01's parse test and T02's live probe |
| Approval Mode | gated |

## Summary

| Area | Result |
|---|---|
| Task completion | PASS (2 / 2) |
| File existence | PASS |
| Build integrity | PASS (verified run on identical code; fresh Maven run deferred while cargo runs) |
| Requirement coverage | PASS (FN-001…FN-006, NF-001…NF-006, every scenario and clause) |
| Code quality | PASS, 7 advisories |
| Design conformance | PASS (documented deviations, owner-approved) |
| Design review gate | **WARN** ×2: URL scan `Unevaluated`, first visit `WARN (unverified first visit)` |
| Constitution impact | none |

## Task Completion

| Task | Status | Evidence |
|---|---|---|
| T01 — Baseline, then the two-row bar | PASS `[x]` | `execution.md` T01: P-8 baseline 1,659 / `cf75f527914f01c2`; attempt 1 FAIL (stale consumer message), attempt 2 Reviewer PASS; Leader re-run VERIFIED; commit `39c79d27eb` |
| T02 — Live verification and owner check | PASS `[x]` | `execution.md` T02, `probes/t02-live-verification.md` + 4 screenshots; owner HITL approval quoted; attempt 1 FAIL (width-free height promise in a spec edit), attempt 2 Reviewer PASS; commit `020a4036f6` |

## File Existence

| File (design / tasks) | Expected | Found |
|---|---|---|
| `WEB-INF/global/views/superadmin/marloParameters.ftl` | modified | yes (+/− 44) |
| `global/js/superadmin/marloParameters.js` | modified | yes (+/− 44) |
| `global/css/superadmin/superadmin.css` | modified | yes (+/− 171) |
| `resources/global.properties` | 2 keys added | yes (`filter.sectionLabel`, `filter.showing`) |
| `docs/specs/domain/parameters/agent-context.md` | one line | yes (6 lines — advisory A-5) |
| `MarloParametersTemplateParseTest.java` | one new test | yes (+ one message updated) |
| `probes/t02-live-verification.md` + screenshots | new | yes (4 PNG) |

## Build Integrity

| Gate | Result | Evidence |
|---|---|---|
| Compile (wiped classes) | PASS | Leader re-run on T01 attempt 2: exit 0, 2437 / 1076 / 194 files — code byte-identical to HEAD |
| Full suite `-am` | PASS | `Tests run: 1911, Failures: 0, Errors: 0, Skipped: 6` |
| FreeMarker parse | PASS | `MarloParametersTemplateParseTest` 18 / 0 |
| Checkstyle (test file) | PASS | 0 → 0 (Implementer, confirmed by Reviewer) |
| JS syntax | PASS | `node --check marloParameters.js` ok (validation run) |
| i18n | PASS | two new lines, no apostrophe, `{0}`/`{1}` are format arguments |
| Cache-busting | PASS | both references in `marloParameters.ftl:6,11` read `?20261217` (edit date); script quoted ok at T01 |
| Boot smoke | PASS | cargo from the worktree answered on `127.0.0.1:8080` within 40 s; page renders the bar |

A fresh Maven run was not taken during validation: cargo (PID 86603) is running from this worktree at the owner's
request, and the concurrency rule forbids a build beside it. The evidence above was produced on the same code.

## Requirement Coverage

| Clause | Implemented | Verified by | Result |
|---|---|---|---|
| FN-001 two rows, label column | ftl rows 1/2, `spec-filterbar-sections-label` | parse test; T02 AC-001 (first chip `left` 562 at 1061 px, 146 at 640 px) | PASS |
| FN-001 AND end group wraps as one unit (640 px) | `spec-filter-end` nowrap group | T02: all items centre 947.6 on their own line | PASS |
| FN-001 BUT no pill border on Expand/Collapse | CSS | T02: `border-style: none` | PASS |
| FN-002 ≥ 24 px, badge, check mark, "All sections" separated | ftl + CSS, `spec-filter-divider` | T02 AC-002 (28 px, 2 check icons); parse test (divider, `aria-hidden` icon) | PASS |
| FN-002 AND IT MUST keep `aria-pressed` | JS unchanged contract | T02: true / true / false | PASS |
| FN-003 zero chip inert, `aria-disabled` | JS DD-4 guard | T02 AC-003; falsifier (a) red with the guard removed | PASS |
| FN-003 AND IT MUST stay focusable | `<button>`, no `disabled` | T02: tabIndex 0, real Enter | PASS |
| FN-003 BUT pressed chip never disabled | JS | T02: pressed chip made 0 by search unpresses | PASS |
| FN-003 AND "All sections" never disabled | JS | T02 | PASS |
| FN-004 count always visible, Clear all only while filtered | ftl + JS | T02: "Showing 84 of 84" → "31 of 84"; Clear all `hidden` with no filter | PASS (scenario's "17 of 84" used a different filter set; intent met) |
| FN-004 AND screen reader hears filters + count | `.spec-filter-announce` in live region | T02: "Active filters: Projects, Innovations (31 of 84)" | PASS |
| FN-004 THEN focus to search after Clear all | JS | T02 `document.activeElement` | PASS |
| FN-004 BUT count not announced twice | visible count outside live region (DD-2) | T02 live-region text holds the count once | PASS |
| FN-005 constant height at desktop width (amended) | DD-6 | T02: 124 / 124 px at 1061 px (was 130 / 170) | PASS |
| FN-005 AND narrower widths MAY grow one line | — | T02: +34 px at 640, +35.5 px at 806.75 | PASS (as amended) |
| FN-006 same posted fields | no named control | T02 AC-006: 1,659 / `cf75f527914f01c2` on two loads = baseline | PASS |
| FN-006 BUT no named control, no re-index | ftl | added `<input/select/textarea/button>` with `name=`: 0 (validation grep) | PASS |
| NF-001 scoped, tokens only | CSS | validation grep: 0 hex / rgb / hsl literals added; every new selector under `.crpParameters` | PASS |
| NF-002 i18n | properties | 2 keys, reviewed | PASS |
| NF-003 brand focus ring, decorative check | CSS `:611–615`, `aria-hidden` icon | **validation live check, real Tab:** switch, Expand all, Collapse all, chip → `2px solid rgb(1, 92, 125)`, `:focus-visible` true; parse test for `aria-hidden` | PASS |
| NF-004 cache-busting | ftl | `?20261217` on both | PASS |
| NF-005 gates green | — | Build Integrity above | PASS |
| NF-006 filtering, fragment, Expand/Collapse | — | T02: fragment reload restores count 6 of 84, chips, switch, search; `aria-expanded` toggles | PASS |

## Linting & Code Quality

No spec violation. **Advisory (4R)**, carried from `execution.md` and this run:

| # | Lens | Finding |
|---|---|---|
| A-1 | Reliability | A hovered zero-count chip's border turns tint (rgb(190, 223, 236)): looks hoverable though inert. Owner accepted |
| A-2 | Risk | `color-mix()` at `superadmin.css` 594 and 951 has no fallback for Chrome / Edge < 111; the pressed badge would lose contrast there. Owner accepted |
| A-3 | Readability | Active count styles the whole "Showing X of N" text, the mockup bolds only the number. Owner accepted |
| A-4 | Readability | `marloParameters.filter.sections=Filter by section` is no longer read by any template, script or class |
| A-5 | Readability | `agent-context.md` addition is 6 lines where the task asked for one |
| A-6 | Readability | `tasks.md` T02 step 1 still says "share one `top`"; the ruling (one line, equal centres) is recorded in `execution.md` only. The probe's AC-005 heading and a mockup CSS comment also say "height does not change" without a width, scoped by the rows beside them |
| A-7 | Risk | The FN-006 hash was taken in the page's default view state both times (Debug Panel `canEdit: false`); no baseline exists for `?edit=true`. The diff adds no named control in any state (grep above), so the risk is low |

## Design Conformance

| Item | Result |
|---|---|
| DD-1 classes kept | PASS — every listed class present; removed classes (`spec-filter-summary-text`, `-summary-body`, `spec-filterbar-actions`, `spec-filter-label`, `spec-filter-toggles`) have no remaining reader |
| DD-2 announcement | PASS — visible count outside, hidden announce node inside the live region; the node keeps `data-prefix` / `data-pattern` (Implementer choice, recorded) |
| DD-3 Clear all | PASS — row 1, `hidden`, focus to search |
| DD-4 zero-count rule | PASS — from `sectionCounts`, early return in `onSpecificityFilterChange` |
| DD-5 Expand/Collapse | PASS — restyled only |
| DD-6 height | PASS as amended 2026-12-17 (owner option A) |
| Visual reference (`mockup/filter-bar-mockup.html`) | PASS — owner compared the live bar and approved it at the T02 HITL pause |
| Proposal | none (Lite spec from an approved mockup) |
| Budget | 2 tasks (=), ~213 LOC added vs ~260 (within), **4 review rounds vs 3** — tripwire hit, stopped, owner authorized |

**Cross-document figure check.** Baseline 130 / 170 px appears identically in requirements (Executive Summary), tasks
(T02 Red run) and the probe; 1,659 / `cf75f527914f01c2` identically in execution, probe and tasks' pointer to T01; the
archived 1,707 / `f39d3699b5c9db3b` is cited only as superseded with its cause. FN-004's scenario "17 of 84" and the
Executive Summary's "(17 of 84)" agree. No contradiction found.

### Design Review

| Item | Value |
|---|---|
| Skill source | `vendored (4.11.0)` — global copy with `UPSTREAM.md`; hash verification not run |
| Engine state | `ready (location 2, <skill-dir>/scripts/bin/darwin-arm64, engine 0.1.18)`; differs from `scripts/VERSION` 0.1.30; no download |
| Source scan | `detect --json` on `marloParameters.ftl`, `superadmin.css`, `marloParameters.js` → exit 0, **0 findings** |
| URL scan (desktop, mobile) | `Unevaluated` — the screen needs a super-admin session the detector does not have → **WARN** |
| First-visit pass | `Unevaluated (not run)`. PTF Parameters is an admin Operate screen; the bar is sticky and sits above the list; the sticky Save bar is the primary CTA and was visible in the T02 screenshots at 1061 px. **Gate reads `WARN (unverified first visit)`**, as in CHG-SPECSIMP-001 |
| Critique / audit | Not run as Impeccable commands. The owner reviewed the built bar against the approved mockup at the HITL pause and approved it; the T01 Reviewer audited the CSS against the design table |
| Waivers | none |

## Test Evidence Summary

- Automated: 1,911 tests green, including `MarloParametersTemplateParseTest` (18: the new two-row test red first on
  `row 1 holds the visible count`, falsifiers 1 and 2 red and reverted).
- Live: `probes/t02-live-verification.md` — AC-001…AC-006 and NF-006 with readings, falsifier (a) red, disqualifier
  checks (cache-busted references, new-only rule applied, script initialised), 4 screenshots.
- Validation run: NF-003 focus ring measured with real Tab presses; named-control and colour-literal greps.
- Not run: a screen reader (accepted in the defect-classes table), `/akili-test`.

## Agent Guide / Constitution Impact

No `## Constitution Impact` block in `execution.md`; no module created or reshaped. The domain guide
`docs/specs/domain/parameters/agent-context.md` was updated as a task deliverable. Nothing pending for archive.

## Remediation

| # | Severity | Item | Recommendation |
|---|---|---|---|
| R1 | WARN | Design gate URL scan `Unevaluated` | Accept (precedent CHG-SPECSIMP-001), or run the detector against a session-bearing URL in a later design audit |
| R2 | WARN | First visit unverified | Accept, or do a manual fold check at 1366×768 and 375×667 |
| R3 | Advisory | A-4 unused key, A-6 wording | Optional doc / key cleanup in a later change — not in this spec's scope |

## Archive Readiness Recommendation

**Ready to archive.** The owner accepted R1 and R2 in chat on 2026-12-17 ("adelante", after the recommendation to accept both WARNs as in CHG-SPECSIMP-001). All tasks are `[x]`, no FAIL, the spec documents carry the one
execute-time amendment (FN-005 / DD-6), and the advisories are recorded for the kaizen retrospective.

```text
/akili-archive changes/specificity-filter-bar
```
