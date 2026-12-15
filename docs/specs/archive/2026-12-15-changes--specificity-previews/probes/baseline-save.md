# Baseline: Parameters screen save (AC-005), unchanged screen

**Captured:** 2026-12-14, by the Leader, before T03.
**Code:** `feature/specificity-previews` at `d3bd1b6a84` (T01 + T02 only; `marloParameters.ftl`, `.js` and `.css` identical to `origin/staging`).
**Instance:** second local instance from the spec worktree, `http://localhost:8081/marlo-web/`, logged in as the local super admin.
**Database:** throwaway copy `zz_specprev` of a local AICCRA schema at migration `V2_6_0_20261130_1534` (623 tables, 30 views, 31 routines, 1738 `custom_parameters` rows; counts equal to the source).
**Mail:** `email.host` / `email.hostbackup` pointed at `127.0.0.1:1`; `was sent after` count in the run log = 0.

## Screen shape observed

- Two Global Unit blocks: AICCRA (`global_unit_id` 45, `crps[0]`) and AICCRA_III (47, `crps[1]`).
- The blocks are an **accordion**: opening one block closes the other, so "two blocks expanded" at once is not reachable. Run 2 therefore opens both in sequence (AICCRA, then AICCRA_III) and saves with AICCRA_III open.
- Specificities tab: 87 rows per block.
- Server HTML (`fetch(location.href)` of the GET page): **1744** `name="crps[…]"` attributes (872 per block; 1526 distinct). The sorted list is `baseline-names.txt`, the reference for the T03 name-list comparison.

## Method

`custom_parameters` dumped (`id, global_unit_id, parameter_id, value, is_active, modified_by, active_since`, ordered by `id`) before run 1, after run 1 and after run 2, then compared with `diff`. `auditlog` row count read at each point.

## Run 1 — AICCRA expanded

- Action: open AICCRA → Specificities → `button_guide_active` No → Yes → Save (clicked after page init).
- `custom_parameters` diff: **1 row updated, 0 inserted, 0 deleted / deactivated.**

  | id | global_unit_id | parameter (key) | value before | value after | is_active | modified_by / active_since |
  |---|---|---|---|---|---|---|
  | 2192 | 45 | 291 (`button_guide_active`) | false | true | 1 → 1 | unchanged |

- Row count 1738 → 1738; `MAX(id)` 2868 → 2868; `auditlog` 961 → 961.

## Run 2 — AICCRA, then AICCRA_III expanded

- Action: reload; open AICCRA, then AICCRA_III (AICCRA closes) → Specificities → `button_guide_active` Yes → No → Save. The first click on Save was intercepted by the cookie banner (no request sent, diff 0); the banner was hidden with `display:none` (not accepted) and Save clicked again.
- `custom_parameters` diff vs run 1: **1 row updated, 0 inserted, 0 deleted / deactivated.**

  | id | global_unit_id | parameter (key) | value before | value after | is_active | modified_by / active_since |
  |---|---|---|---|---|---|---|
  | 2298 | 47 | 291 (`button_guide_active`) | true | false | 1 → 1 | unchanged |

- Row count 1738 → 1738; `MAX(id)` 2868 → 2868; `auditlog` 961 → 961.

## Reading for T07 (AC-005 parity)

On the unchanged screen, a save that changes one Specificities value writes exactly that one `custom_parameters` row, in either block, and nothing else: no insert, no soft delete, no `modified_by` / `active_since` change, no audit row. T07 repeats both runs on the grouped screen and must reproduce this diff shape exactly.
