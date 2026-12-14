# Read-Only Selects Never Resolve Their Label — Archive Summary

**Outcome: delivered in two parts, one of them outside this spec.** Read-only selects now show the label instead of the
raw key or "Not provided". This spec fixed the map branch (`ea846fe8d0`, 2026-09-14). The entity branch, which the spec
deferred as T03, was fixed by A2-2613 (`8cda5bb8cb`, 2026-10-23) with a different idiom. Both are on `staging`, `dev`
and `main`. The runtime and performance pass (T04) was never run; the owner accepted it as a residual risk. Retiring the
two workarounds (T06) is the one follow-up.

## 1. Document Control

| Field | Value |
|---|---|
| Spec ID | BUG-FORMS-READONLY-SELECT-001 |
| Jira | None for this spec; the entity-branch fix belongs to A2-2613 |
| Owner | IBD Team — Kenji Tanaka |
| Archived by | `/akili-archive bugfix/readonly-select-label-not-resolved` on `staging`, with the owner's approval to archive without `test-report.md`, `validation-report.md` or T04 |

## 2. Original Spec Path

`docs/specs/bugfix/readonly-select-label-not-resolved/`

## 3. Archive Date

2026-12-10

## 4. Final Status

| Item | State |
|---|---|
| T01, T02 Map branch: key normalised, sentinel and value exclusive | Done, `ea846fe8d0` |
| T03 Entity branch | Superseded: shipped by `8cda5bb8cb` (A2-2613), plain assigns instead of captures, without T03's query-count measurement |
| T04 Runtime verification and performance | Not run, accepted as residual risk |
| T05 Runbook | Done 2026-12-10, `reports/ai-context/frontend-composition-map.md` › *forms.ftl Usage Pattern* |
| T06 Retire the workarounds | Follow-up F-1 |
| Tests / validation | FreeMarker harness during the spec (tasks.md §5); no automated test kept; validation not run |

## 5. Requirements Delivered

| Requirement | Delivered as | Evidence |
|---|---|---|
| F-001 Label shown for a known key (map branch) | `forms.ftl` ~:295-297 | Harness matrix, tasks.md §5 |
| F-002 Entity branch (deferred in this spec) | `forms.ftl` ~:312-318, A2-2613 | A2-2613; not verified by this spec |
| F-003, F-004 `-1` and null show "Not provided" | Exclusive sentinel check | Harness matrix |
| F-005, F-006 Unknown-key fallback, `stringKey` quoting | Unchanged paths | Harness matrix |
| N-001, N-002, UI-001, UI-002, SEC-001 | No editable-path, markup or escaping change | Harness; diff read |

## 6. Files Changed Summary

`marlo-web/src/main/webapp/WEB-INF/global/macros/forms.ftl` (`+5 / -3` in this spec; A2-2613 also touched it and
`innovationTemplates.ftl`). Docs: the frontend composition runbook.

## 7. Test Evidence Summary

A FreeMarker harness covered the map branch with and without a `-1` entry, the editable path and the POST payload.
No browser pass on the deployed screens (T04).

## 8. Validation Summary

Not run.

## 9. Accepted Warnings Or Follow-Ups

| ID | Item | Route |
|---|---|---|
| F-1 | T06: remove `forcedValue` at `outcomes.ftl` ~:970 and the hand-written `[#list]` at `projectDescription.ftl` ~:203-207, after a browser check that both fields render through the macro | `/akili-quick` |
| F-2 | T04 performance: the entity branch runs one `@s.property` lookup per read-only select; never measured. In production since 2026-10-23 with no performance fix in git since | Accepted risk; revisit if a read-only screen with many selects is reported slow |

## 10. Historical Notes

- T03's patch was verified and then withdrawn in this spec pending a query-count measurement. A2-2613 shipped an
  equivalent fix five weeks later without the measurement and without amending this spec, which kept describing the
  entity branch as unfixed until 2026-12-10.

## 11. Diagrams

None.
