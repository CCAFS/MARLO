# T12 live verification (2026-12-16)

**Instance:** cargo from this worktree at `e4553d54e2`, `http://127.0.0.1:8080/marlo-web/`, Super Admin session.
**Database:** throwaway copy `zz_specprev` restored to its pre-spec state before the run: `section_id` column,
`parameter_sections`, `parameter_section_history` and their two `schema_version` rows dropped; 266 category-2 rows,
87 keys, `custom_parameters` equal to the Pre-flight start snapshot (`zz_parity_cp_start`, 1,738 rows). Flyway then
applied `V2_6_0_20261215_1502` and `V2_6_0_20261215_1512` at startup on the clean baseline.
DB state hashes come from `md5(group_concat(...))` over `parameter_sections`, `parameters.(id, section_id)` and
`custom_parameters.(id, value, is_active)`, plus the history row count.

| AC | Check | Result |
|---|---|---|
| AC-001 | key → section code → section name after the seed vs `before-groups.tsv` (87 keys) | `diff` empty: identical |
| AC-003 refusals | `projectS` (dup code, other case), `other` (reserved), `DELIVERABLES` (dup name, other case), blank name, `9bad-code` | each refused with its message; state hashes and history count unchanged after all five |
| AC-003 no delete, code read-only | sections screen | 0 delete controls; the 12 saved codes `readonly` |
| AC-003 create / rename / reorder / deactivate | create `zzTwelve`; rename *Home* → *Home page*; move *System* above *Reports*; deactivate *Feedback* | persisted (`sort_order` 11/12 swapped, `is_active` 0); history `SECTION_CREATED`, `SECTION_RENAMED`, `CATALOG_REORDERED`, `SECTION_DEACTIVATED` |
| AC-003 deactivated → *Other* | Parameters screen | *Other* chip 5 (the 5 feedback keys); *Feedback* not offered in the selects; stored `section_id` still feedback for 15 rows / 5 keys |
| AC-004 | `crp_lp6_active` → *Reports* in the AICCRA block, with a value change in the same Save; `crp_has_regions` → *Home page* from the AICCRA_III block, no value change | both selects mirrored, one hidden `sectionAssignments` input each; after reload both blocks show the new section; all 3 rows of each key updated; `KEY_REASSIGNED` rows 17, 18 |
| AC-005 | AICCRA_III then AICCRA visited, *Innovations* and *OICRs* collapsed, `deliverable_melia_module_active` preview opened, *Projects* filter, `show_contribution_performance_indicator_deprecated_tab_active` false → true, Save | `custom_parameters` vs start: 1 changed (id 2333), 0 inserted, 0 removed — same as the `32ecfac691` baseline runs |
| AC-006 | `t09-filter-walkthrough.js` stage 1 (automatic combination *Projects + Deliverables*, *Screen*, "system") | 14 / 14 PASS (A1–A3, B1–B7, C1–C2, D1–D2) |
| AC-007 | stage 2 after the reload; same URL in a new tab | 4 / 4 PASS (E1, E1b, E2, E3: unknown code ignored, 0 console errors); new tab: same three filters pressed, 24 of 87 |
| AC-009 | `t12-history.tsv` | every action present with a user and a time; reassignments carry key, old and new section. **Defect:** 12 spurious `SECTION_DESCRIPTION_CHANGED` rows (NULL → empty) on the first save |
| AC-010 XSS | section named `<img src=x onerror="window.__xss=1">T12 sec` | text on the sections screen and in all 174 select options; 0 `img[src=x]`, flag never set |
| AC-010 non-admin | anonymous POST to both saves (no session cookie) | login page; state unchanged. A logged-in non-Super-Admin session was **not** run (one local account) |
| GET with `save=true` | `specificitySections.do` (3 probes: new code, rename, sortOrder) and `marloParameters.do` (`sectionAssignments` blank and 12, `parameter.section.name`) | 0 changes to sections, `section_id`, `custom_parameters`, history; `marloParameters.do` answers *Permission denied* |
| AC-011 keyboard | Tab through the bar; Space / Enter on a chip; Space on the switch; Enter on *Clear all* and *Collapse all* | search, expand/collapse, 13 section chips, 5 effect chips, switch reachable in order; `aria-pressed` / `role=switch aria-checked` flip; 2 px focus ring on `:focus-visible` |
| AC-011 geometry | `innerWidth` 1366 and 1024 (rects, not classes), Parameters and sections screens | `scrollWidth == clientWidth` at both widths, 0 elements past the pane / box right edge |
| AC-012 Settings / Roles | both blocks | flat table + search as before, 10 and 12 rows, 0 `spec-*` controls; template diff vs merge base: the two tabs take the unchanged `[#else]` branch |
| AC-012 queries / `hasSpecificities` | SQL log over one Parameters load; diff vs merge base | 134 selects, exactly 1 `from parameter_sections`, 0 per-row section selects (warm cache; the cold count of 1 is T07's P-16, no Java change since). `BaseAction` and the `CustomParameter*` read path unchanged; `ParameterManagerImpl` only gained methods and a constructor argument |
| T01 consumers | login, admin *Management*, projects list, impact-pathway outcomes | all render |

**Not run:** the T07 binding falsifier (a code mutation that puts the select inside
`crps[i].parameters[j].parameter.section.id`, then the two-block reload). It needs a rebuild of mutated code.

**Defect found (PRODUCT_BUG):** the seed leaves `parameter_sections.description` NULL; the sections form posts an
empty string; `ParameterSectionManagerImpl` (`Objects.equals(oldDescription, saved.getDescription())`, line 143)
treats NULL vs "" as a change. The first save of the screen therefore rewrites all 12 descriptions to "" and writes
12 `SECTION_DESCRIPTION_CHANGED` history rows nobody made.

## Re-check after the blank-description fix (2026-12-16)

Database restored to the pre-spec state again (`custom_parameters` reloaded from `zz_parity_cp_start`); cargo rebuilt
with the fix; Flyway applied 1502 + 1512 at startup.

| Step | History rows written | Stored descriptions |
|---|---|---|
| First save: create `zzFixCheck`, the 12 seeded descriptions posted as "" | 1: `SECTION_CREATED` | 13 of 13 NULL |
| *Projects* description NULL → "Project screens" | 1: `SECTION_DESCRIPTION_CHANGED` NULL → Project screens | "Project screens" |
| *Projects* description cleared to "" | 1: `SECTION_DESCRIPTION_CHANGED` Project screens → NULL | 13 of 13 NULL |
