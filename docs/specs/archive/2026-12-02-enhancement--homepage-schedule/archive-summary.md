# Homepage Schedule Card — Archive Summary

> **Outcome.** The homepage shows a compact Schedule card: platform-wide timeline activities packed into four
> fixed lanes plus an overflow strip, four zoom stops, a today marker, and a column naming the next one or two
> upcoming items. It shipped through A2-2398 in August 2026 and was reshaped by five later Jira changes.
> Validation on 2026-12-02 passed after the spec was amended to the shipped card. **One gap is archived as
> accepted:** the card was never verified in a running MARLO against real data.

## 1. Document Control

| Field | Value |
|---|---|
| Spec ID | `ENH-HOMEPAGE-SCHEDULE-001` |
| Original Spec Path | `docs/specs/enhancement/homepage-schedule` |
| Archive Path | `docs/specs/archive/2026-12-02-enhancement--homepage-schedule` |
| Archive Date | 2026-12-02 |
| Archived on branch | `docs/akili-spec-hygiene` (from `origin/staging` `f5cbb901e6`) — a spec branch, so shared-file edits are recorded as pending items |
| Jira | A2-2398 (build); A2-2424, A2-2425, A2-2426, A2-2427, A2-2453 (later changes and QA follow-ups) |
| Lifecycle note | Pre-AKILI spec: no `proposal.md`, `execution.md` or `test-report.md`. Validation and archive ran under AKILI |

## 2. Final Status

| Gate | Result | Source |
|---|---|---|
| Requirements / Design | Implemented; amended 2026-12-02 | `requirements.md` Decision Log; `design.md` header |
| Tasks | T01–T13 done; DoD live check accepted as a gap | `tasks.md` §3, §8, §10 |
| Tests | Out-of-repo harness (FreeMarker 2.3.32 configured as Struts 6.8.0, browser harness on the real CSS and JS); no automated test in the repo | `tasks.md` §5 |
| Validation | **PASS** after remediation (0 FAIL; V-1, V-2, V-9 accepted) | `validation-report.md` §13 |
| Merged to `staging` | Yes, through A2-2398 and the later tickets | `git log origin/staging` |

## 3. Requirements Delivered

| Requirement | Delivered as |
|---|---|
| FN-004, FN-005 | Four packed lanes by greedy first-fit, overflow chips in their own row with a popover |
| FN-006 | Single-day activities as 178px dashed capsules that keep their status colour |
| FN-007, FN-008, FN-010 | Zoom 2 / 4 / 8 / 16 weeks, default 8, stored in `localStorage`, position kept on zoom |
| FN-009, FN-011 | Today marker aligned with its badge; honest placed-of-total footer |
| FN-012, FN-014 | One or two upcoming panels beside the timeline, moving below it at 1250px |
| FN-013 | Behind `homepage_timeline_active` |
| NF-001 to NF-007 | 176px lane region; measured track; WCAG AA with a zoom live region; escaped payload and `textContent` only; ES5; no schema, action or endpoint |

## 4. Files Changed Summary

From `tasks.md` §7: `DashboardAction.java`, `global.properties`, `dashboard.ftl`, `dashboard.css`, `dashboard.js`,
`marlo-redesign.css`, and the new `schedule.js`. Later Jira changes touched the same files.

## 5. Test Evidence Summary

- Harness matrix in `tasks.md` §5, including a control run that reproduces the production `?html` parse error.
- Adversarial review: 15 of 46 agents finished; the `ftl` and `integration` dimensions were run by hand instead.
- 2026-12-02 validation: `node --check` on both scripts, Checkstyle 0 on `DashboardAction.java`, 31 i18n keys
  defined and referenced, no `innerHTML` or `?html` on the card path.

## 6. Validation Summary

| Finding | Outcome |
|---|---|
| V-1 never verified live | Accepted gap |
| V-2 no compile in the validation run | Accepted |
| V-3 to V-8 spec drift and figures | Fixed by the 2026-12-02 amendment |
| V-9 no UI design review | Accepted |

## 7. Accepted Warnings Or Follow-Ups

| Item | Where |
|---|---|
| Live render against real data never done | Accepted; a future change to the card should start with it |
| hbm/DDL nullability drift on `timeline.start_date` / `end_date` | `requirements.md` §8 question 2; needs its own bugfix spec |
| `?html` latent in other templates | Tracked in the open threads, outside this spec |
| `docs/ux-ui/design.md` does not record the four tokens of ADR-6 | In scope of `epic/design-language-baseline` |

## 8. Historical Notes

- First Tomcat run blanked the dashboard: `?html` is a parse error under Struts 6.8.0's auto-escaping (ADR-7).
- QA found three defects the harness missed: the milestone colour, the stuck jQuery UI tooltip, and an unclosed
  `</section>` (`tasks.md` §1, Decision Log).
- The spec was not amended when A2-2424, A2-2425, A2-2426, A2-2453 and `118cfcc535` changed the card; the
  2026-12-02 amendment caught it up.

## 9. Diagrams

No `diagrams/` folder and no baseline diagram slot made stale.
