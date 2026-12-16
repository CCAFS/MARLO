# T12 live verification (2026-12-16)

**Instance:** cargo from this worktree at `e4553d54e2` for the run-1 table below (later sections name their own build), `http://127.0.0.1:8080/marlo-web/`, Super Admin session.
**Database:** throwaway copy `zz_specprev` restored to its pre-spec state before the run: `section_id` column,
`parameter_sections`, `parameter_section_history` and their two `schema_version` rows dropped; 266 category-2 rows,
87 keys, `custom_parameters` equal to the Pre-flight start snapshot (`zz_parity_cp_start`, 1,738 rows). Flyway then
applied `V2_6_0_20261215_1502` and `V2_6_0_20261215_1512` at startup on the clean baseline.
DB state hashes come from `md5(group_concat(...))` over `parameter_sections`, `parameters.(id, section_id)` and
`custom_parameters.(id, value, is_active)`, plus the history row count.

| AC | Check | Result |
|---|---|---|
| AC-001 | key → section code → section name after the seed vs `before-groups.tsv` (87 keys) | `diff` empty: identical. Group order: see *Re-review evidence* |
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
| AC-010 non-admin | anonymous POST to both saves (no session cookie) | login page; state unchanged. Logged-in non-Super-Admin: see *Non-admin session* below |
| GET with `save=true` | `specificitySections.do` (3 probes: new code, rename, sortOrder) and `marloParameters.do` (`sectionAssignments` blank and 12, `parameter.section.name`) | 0 changes to sections, `section_id`, `custom_parameters`, history; `marloParameters.do` answers *Permission denied* |
| AC-011 keyboard | Tab through the bar; Space / Enter on a chip; Space on the switch; Enter on *Clear all* and *Collapse all* | search, expand/collapse, 13 section chips, 5 effect chips, switch reachable in order; `aria-pressed` / `role=switch aria-checked` flip; 2 px focus ring on `:focus-visible` |
| AC-011 geometry | `innerWidth` 1366 and 1024 (rects, not classes), Parameters and sections screens | `scrollWidth == clientWidth` at both widths, 0 elements past the pane / box right edge |
| AC-012 Settings / Roles | both blocks | flat table + search as before, 10 and 12 rows, 0 `spec-*` controls; template diff vs merge base: the two tabs take the unchanged `[#else]` branch |
| AC-012 queries / `hasSpecificities` | SQL log over one Parameters load (warm cache); diff vs merge base | 134 selects, exactly 1 `from parameter_sections`, 0 per-row section selects. The warm count is not the AC-012 evidence: the cold first load is in *Re-review evidence*. `BaseAction` and the `CustomParameter*` read path unchanged; `ParameterManagerImpl` only gained methods and a constructor argument |
| T01 consumers | login, admin *Management*, projects list, impact-pathway outcomes | all render |

**T07 binding falsifier:** run after the fix, see *T07 binding falsifier* below.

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

## Non-admin session (2026-12-16)

The local account's 10 `SuperAdmin` `user_roles` rows were copied to a backup table and deleted, leaving its 2
CRP-Admin roles; logout, login.

| Request | Answer | Stored state |
|---|---|---|
| GET dashboard | 200 | — |
| GET `specificitySections.do` | *Permission denied* | — |
| GET `marloParameters.do` | *Permission denied* | — |
| POST `specificitySections.do` (rename *Projects*) | *Permission denied* | section 1 still "Projects" |
| POST `marloParameters.do` (`sectionAssignments['crp_lp6_active']`) | *Permission denied* | `crp_lp6_active` still section 1, no history row |

Restored afterwards: the 10 rows re-inserted from the backup (12 roles, diff 0), backup table dropped.

## T07 binding falsifier (2026-12-16)

Mutation applied to the live request, equivalent at the HTTP layer to the FTL mutation: on the Parameters page the
section change handler was unbound and the two `crp_lp6_active` selects were given row names,
`crps[0].parameters[72].parameter.section.id` = 11 (*Reports*) and `crps[1].parameters[7].parameter.section.id` = 2
(*Deliverables*); no `sectionAssignments` input; the normal *Save* button was clicked after the page JS had
initialised. No source file was changed (`git status` clean).

| Read after the save | Result |
|---|---|
| `parameters.section_id` for the 3 `crp_lp6_active` rows | 1, 1, 1 (unchanged) |
| `parameter_section_history` rows | 3 before, 3 after |
| Reloaded page, both selects | *Projects* |

**Red observed, different from the prediction.** The prediction was "the last block wins". The observed red is that
the reassignment is lost entirely: `CrpParametersAction.save()` replaces each posted `Parameter` with the one read by
id (`CrpParametersAction.java:321`), so a row-bound section never reaches the database. Either way AC-004 fails under
the mutation; the shipped `sectionAssignments` path (AC-004 above) is the only path that persists a reassignment.

## Re-review evidence (2026-12-16, build `d8bb4de9e5`)

Taken for the T12 Reviewer round-1 findings, on the same `zz_specprev` (post-fix re-check state). Every save was
clicked after the page JS had initialised (the delegated `change` handler was bound before the click).

| Clause | Check | Result |
|---|---|---|
| AC-001 group order | seeded `parameter_sections.sort_order` vs the `group_order` column of `before-groups.tsv`; key → section code over 87 keys again | order identical: projects, deliverables, innovations, oicrs, fundingSources, impactPathway, feedback, home, login, emails, reports, system (`group_order` 0–11 = `sort_order` 1–12); key map `diff` empty |
| AC-012 one catalog query (cold) | cargo restarted at `d8bb4de9e5`, login, then the **first** load of `marloParameters.do`; Hibernate SQL log from a line mark taken just before the load | 135 selects, exactly **1** `from parameter_sections … order by parameters0_.sort_order, parameters0_.id`, no per-row section select. T07's cold count (136) was taken on an earlier build (T03, T07 attempt 3 and the T12 fix changed code since), so it is history, not this evidence |
| AC-004 reassignment only, no `custom_parameters` change | `custom_parameters` dumped (1,738 rows); `crp_has_regions` *System* → *Home* in the AICCRA block, no value touched, Save | the AICCRA_III select mirrored; one hidden `sectionAssignments['crp_has_regions']=8`; all 3 rows → section 8; 1 history row `KEY_REASSIGNED` system → home; `custom_parameters` dump after vs before: **0** changed lines, 1,738 rows |
| AC-006 sticky bar | Specificities tab of the AICCRA block, last group (*System*) scrolled into view; rects | 1366 × 697: bar `position: sticky`, top 0, bottom 145, inside the viewport, `scrollY` 12,822, last group bottom 697; 1024 × 697: top 0, bottom 173, inside, `scrollY` 14,130; horizontal overflow 0 at both |
| AC-003 move to first place | sections screen, *Move section up* on *Deliverables* (second), Save | client order deliverables, projects, innovations; first row's up control disabled, focus kept on the row's controls; stored `sort_order` deliverables 1, projects 2; history `CATALOG_REORDERED` old `projects,deliverables,innovations,oicrs,fundingSources,impactPathway,feedback,home,login,emails,reports,system,zzFixCheck` → new `deliverables,projects,innovations,oicrs,fundingSources,impactPathway,feedback,home,login,emails,reports,system,zzFixCheck` |
