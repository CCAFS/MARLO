# CHG-SPECSIMP-001 T06 — Live Verification

**Run:** 2026-12-16 on `127.0.0.1:8080`, local cargo/Tomcat 9. The WAR was packaged at the T04 tree; T05 changed
docs only, so the running code equals branch head `88b4ac3b29`. The database is the throwaway copy `zz_specprev`.
Chrome on macOS, signed in as a super admin. Panes `type-1-45` and `type-1-47` are the Specificities tabs of the two
Global Unit blocks; each has 87 rows.

**Result:** every AC holds. One AC-007 path (switching browser tabs) cannot be driven by the tool; it goes to the
owner at the HITL pause. `zz_specprev` is back to its pre-flight hashes. History has 6 more audit rows, explained
under AC-007.

| AC | Verdict | Evidence (below) |
|---|---|---|
| AC-001 | PASS | Walkthrough 12/12 from a fresh load; the falsifier turns E1 red |
| AC-002 | PASS | Real reload with an `e:` fragment: filters applied, `e:` dropped, 0 console errors |
| AC-003 | PASS | T02/T03 evidence; re-run here: 1 hit |
| AC-004 | PASS | 4 keys × 2 panes, both images loaded; the key without images has no toggle |
| AC-005 | PASS | T01 evidence |
| AC-006 | PASS | T03 evidence |
| AC-007 | PASS, one path for the owner | Esc, Cancel, Enter and blur from fresh loads with real key picks; real save, reload, DB, restore; *Other* group live |
| AC-008 | PASS | 1707 / `f39d3699b5c9db3b` after all saves; the falsifier goes red |
| AC-009 | PASS | Greps, i18n, keyboard and focus ring, overflow 0 at 1280×800 and 1024×768, cache-bust |

Screenshots stay outside the repo, in the scratch folder `tasks.md` names. They are listed at the end.

## How the checks were driven

- **Keys and clicks are real** (`computer` key and click events on the tab).
- **Section picks are real.** P-16 showed that a native select popup cannot be driven by the tool. Type-ahead on the
  focused, closed select works: typing `O`, `D`, `I` or `N` picks OICRs, Deliverables, Innovations or *None
  (Other)*, and fires one native `change` (counted by a listener).
- **Disqualifier note.** An earlier save pair in this run (history rows 7 and 8) used a scripted pick (`value` plus a
  dispatched `change`). The tasks disqualify that, so it is not counted as AC-007 evidence. It was re-run with real
  picks (rows 9 to 12). The DB outcome was the same in both runs.
- Every non-save path ran with a capturing submit guard on `forms[0]`. The guard counted 0 submits on every path.
- `document.fonts.status` read `loaded` at every capture. Every Save was clicked at least 3 s after load, once
  `readyState` was `complete`.

## AC-001 — Walkthrough (`probes/t06-tab-walkthrough.js`)

The probe was served on the local probe port. It ran from a fresh load with the first block open on pane 45.

| Check | Reading |
|---|---|
| E1 | 0 effect buttons, effect chips or effect rows |
| W1 | Switch on: 47 shown, 47 expected of 87; `aria-checked=true` |
| S1 | 12 section chips, every count correct |
| S2 | projects + deliverables: 38 shown = n(S1) + n(S2) |
| S3 | the two sections + switch + "active": 7 shown, 7 expected. The word is chosen only when the full combination is smaller than each filter alone (38, 47, 46) **and** than each pair that drops one filter: sections + "active" without the switch = 14, sections + switch without the search = 22. A page that ignored the switch would show 14, one that ignored the search 22, so both are refused |
| S4 | groups shown only when they have visible rows (0 wrong) |
| U1–U5 | summary, fragment without `e:`, empty state, collapse/expand all (12 groups), clear all |
| Y1 | chip computed style equals the pre-flight reading: border-top `rgb(203, 213, 222)`, background `rgb(255, 255, 255)`, radius `999px` |

Output: `T06 WALKTHROUGH DONE {"PASS":12}`. It was re-run after the Reviewer's attempt-1 finding added the pair
conditions to the S3 word choice, from a fresh load after a cargo restart: 12/12 again.

**Refusal (falsifier):** a `button.spec-filter-effect` was injected into pane 45 and the probe re-run:
`FAIL E1 effect buttons, effect chips and their rows on the page: 1`. The other checks still passed. The button
was then removed.

**Switch name (T02 forward pointer):** `button[role=switch]` takes its accessible name from its content, "Only
enabled", with `aria-checked` set. The removed `role="group"` label is not needed. This is read from the DOM; no
screen reader was run.

## AC-002 — Old link with `e:`

A real reload with `#sf-45=s:deliverables;e:screen;q:system`:

- the fragment was rewritten without `e:` (`s:deliverables` and `q:system` kept);
- the `deliverables` chip was pressed and the search held "system": 5 rows shown, 5 expected;
- 0 console errors.

**Observation, not a defect:** pasting the link into the same tab (a `hashchange`, not a load) applies the filters
but keeps `e:` in the address bar until the next filter change. FN-002 scopes the rewrite to "WHEN the page loads",
and the behaviour predates this spec (CHG-SPECSECT-001).

## AC-003, AC-005, AC-006 — Cited

- **AC-003:** `grep -rn "specificity-metadata\|SpecificityMetadata\|marloParameters.effect" marlo-web/src
  --exclude-dir=migrations` → 1 hit, the negative assertion in `MarloParametersTemplateParseTest` (AC-003 as amended).
  Re-run here: 1. Baseline at `4bcdab7535`: 71.
- **AC-005:** T01 entry in `execution.md`. Bad extension, mixed extensions and oversize each go red;
  `guardOnRealFolderReportsNothing` passes on the real folder.
- **AC-006:** T03 entry. No section passes (`ac008aAnInsertWithNoSectionPasses`), a numeric id fails, MIG-002,
  MIG-003 and MIG-005 cases stay red, and no JSON case exists. Suite `Tests run: 1865, Failures: 0`, later 1866
  after T04.

## AC-004 — Previews

| Pane | Key | OFF / ON `naturalWidth` |
|---|---|---|
| 47 | `deliverable_melia_module_active` | 834 / 834 |
| 47 | `innovation_section_active` | 600 / 600 |
| 47 | `homepage_hide_section_map` | 1121 / 1121 |
| 47 | `homepage_timeline_active` | 1121 / 1121 |
| 45 | `deliverable_melia_module_active` | 834 / 834 |
| 45 | `innovation_section_active` | 600 / 600 |
| 45 | `homepage_hide_section_map` | 1121 / 1121 |
| 45 | `homepage_timeline_active` | 1121 / 1121 |

- Each pane has 4 preview toggles for 87 rows.
- `deliverable_completed_in_previous_phases_active` has no images and 0 toggles on both panes.
- A first reading of `innovation_section_active` on pane 45 timed out. The images are `loading="lazy"` and the block
  was collapsed. With the row in view, both read `complete` and 600 px. This was the lazy load, not a defect.

## AC-007 — Pencil editor

Each path starts from a fresh load. The key is `innovation_section_active` (section Innovations, id 3). Its row is
mirrored on panes 45 and 47.

| Path | What was done | Result |
|---|---|---|
| Esc | pencil click → type `O` → Esc | text "Innovations" on both rows, value 3, editor closed, no `sectionAssignments` input, "No unsaved changes", 0 submits |
| Cancel | pencil click → type `O` → Cancel click | the same as Esc |
| Enter | pencil click → type `O` → Enter | "OICRs" on both rows; one input `sectionAssignments['innovation_section_active']=4`; "Unsaved changes"; the row keeps its index (4 → 4); focus back on the pencil; 0 submits |
| Blur | pencil click → type `D` → click on empty page | "Deliverables" on both rows; one input `=2`; dirty; same index |
| Browser-tab switch | a new tab was opened by the tool | **Not reproducible:** the tool opens the tab in the background, so no `focusout` fired and the editor stayed open. Left to the owner at the HITL pause |

**Real save, reload, DB** (blur path, pick `D`; no submit guard):

- DB: the 3 `parameters` rows of the key → `section_id` 2. `parameter_section_history` row
  `KEY_REASSIGNED, section 2, innovations → deliverables`. `custom_parameters` unchanged (`ef692c3a5c8c8f69`).
- After the reload, the key sits in the `deliverables` group on both panes (`data-total` 14, chip "Deliverables 14";
  it was 13).
- Restore: pencil → type `I` → Enter → Save. All 3 rows back to `section_id` 3, history row
  `deliverables → innovations`.

***Other* group (T03 forward pointer):** pencil → type `N` (*None (Other)*) → Enter → Save:

- the 3 rows hold `section_id` NULL; history row `innovations → none`;
- after the reload the key sits in the `other` group, the last group, "1 of 1", on both panes, and a chip "Other 1"
  appears;
- restored with `I` → Enter → Save (history `none → innovations`).

**DB end state** (`hash.sh`):

| Table | Pre-flight | After T06 |
|---|---|---|
| `parameter_sections` | `4bf219c132aff2b1` | `4bf219c132aff2b1` |
| `parameters` (key, section) | `d778e64a8ee7f30c` | `d778e64a8ee7f30c` |
| `custom_parameters` | `ef692c3a5c8c8f69` | `ef692c3a5c8c8f69` |
| `parameter_section_history` rows | 6 | 12 |

The 6 new history rows are three round trips (rows 7–8 scripted pick, not counted as evidence; rows 9–10 real pick;
rows 11–12 *Other*). The audit table is append-only by design, so the restore cannot remove them. While the key was
moved, `parameters` hashed `a914ff90af999606` (Deliverables) and `8f961381bcb9d029` (Other). The hash going back to
the baseline shows that a save wrote only `section_id` of the moved key. No value of another parameter changed
(risk R11: the form binds by position).

## AC-008 — Posted field set (FN-008)

- From a fresh load in an iframe, after all saves: **1707 controls, `f39d3699b5c9db3b`**. This equals the pre-flight
  baseline. It was also read before the saves, with the same result.
- **Falsifier:** a named hidden input (`falsifier.probe`) added to `forms[0]` in a fresh iframe → 1708 /
  `41fd7ee1e2fb059a` (red). The next clean load gave 1707 / `f39d3699b5c9db3b` again.

## AC-009 — Non-functional

| NF | Reading |
|---|---|
| NF-001 | Added CSS since `4bcdab7535`: 60 lines. Colour literals (`#hex`, `rgb(a)`, `hsl(a)`) 0. New `--*` declarations 0. Selector lines not under `.crpParameters`: 0 |
| NF-002 | Added keys `marloParameters.section.edit=Change the section of {0}` and `marloParameters.section.cancel=Cancel`, with no apostrophes. The 6 removed `marloParameters.effect.*` / `filter.label` keys have 0 references under `marlo-web/src/main` |
| NF-003, keyboard | From the row's Preview button, a real Tab reaches the pencil (`aria-label` "Change the section of innovation_section_active", `:focus-visible`, outline `solid 2px rgb(1, 92, 125)`, offset 2px). Enter opens the editor with focus on the select. Tab reaches Cancel (same 2px ring). Enter on Cancel closes the editor and returns focus to the pencil; 0 submits |
| NF-003, overflow | The window is maximized and does not resize, so each width was loaded in an iframe of that CSS size. 1280×800: `scrollWidth − clientWidth` 0, and 0 pane descendants past the pane's right edge (1216), both with everything closed and with the editor and preview open. 1024×768: 0 and 0 (pane edge 960), both states. Baseline 0 (CHG-SUPREDES-001 pre-flight) |
| NF-004 | `cache-bust-check.sh` over the two changed assets: `marloParameters.ftl:11` `superadmin.css?20261216-6` ok, `marloParameters.ftl:6` `marloParameters.js?20261216-4` ok. The STALE lines are other screens that load `superadmin.css`, kept out of scope (Leader decision at T04); `specificitySections.ftl` has no `.crpParameters` markup |
| NF-005 | Gates as recorded per task: clean compile, suite 1866/0/0/6, Checkstyle delta 0, FreeMarker parse test green (T04 entry) |
| NF-006 | T05 Reviewer PASS (attempt 2) on `docs/specs/domain/parameters/agent-context.md` |

## Known limits carried to the owner

- **Browser-tab switch while editing:** expected to confirm the pick (focusout with a null `relatedTarget`, §6.3). Not
  driven here; the owner checks it at the HITL pause.
  Two outcomes are kept apart. If the owner cannot drive a tab switch either, `docs/specs/domain/parameters/agent-context.md`
  is reworded to "leaving the editor by any means confirms" (the T05 forward pointer's other exit). If the owner does
  switch tabs and the pick is **not** confirmed, that breaks design §6.3 (a focusout with a null `relatedTarget`
  confirms): a code defect in FN-007, not a doc fix.
- **Safari, Save clicked while editing:** no Safari pass was run. This stays the known limit recorded at T04. It is
  harmless for data, because the select has no name.
- **Switch announcement (T02 forward pointer):** the DOM gives the switch its name from its content ("Only
  enabled", `role=switch`, `aria-checked`), but no screen reader was run. The owner confirms the announcement with
  VoiceOver at the HITL pause, or accepts the DOM reading.

## Screenshots (outside the repo)

- `t06-ac004-preview-pane45.jpg`: the preview of `innovation_section_active` open on pane 45.
- `t06-ac007-after-save-deliverables.jpg`: after the real save, the key under Deliverables (chip 14).
- `t06-other-group.jpg`: the key in the *Other* group, chip "Other 1".
- `t06-ac009-cancel-focus-ring.jpg`: the editor open, Cancel with the 2px focus ring.
- `t06-ac009-1024-editor-preview.jpg`: the 1024-wide iframe drawn over the page, with the preview open. The editor
  row is scrolled out of view; the overflow claim rests on the rect readings, not on this image.
