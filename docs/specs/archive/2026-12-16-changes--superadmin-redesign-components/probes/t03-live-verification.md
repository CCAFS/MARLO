# T03 — Live verification evidence

| Field | Value |
|---|---|
| Task | CHG-SUPREDES-001-T03 |
| Date | 2026-12-16 |
| Build | worktree HEAD `2b243e3151`, `cargo:run` on `127.0.0.1:8080`; the Specificity sections checks were re-run after T01b (uncommitted in the tree, `superadmin.css?20261216-2`) with cargo restarted from the worktree; the *PTF Parameters* checks were re-run after T01c and T01d (uncommitted, `superadmin.css?20261216-4`, `marloParameters.js?20261216-2`) |
| Database | throwaway copy `zz_specprev`; hashes equal to the Pre-flight start dump before the first save |
| Browser | Chrome, page 1864 wide. All 1280 and 1024 **measurements** (both screens, both runs) were taken in a same-origin iframe of fixed size. The Specificity sections captures are iframes too. The PTF captures after T01c + T01d were taken by resizing the browser window until the page itself was 1280 or 1024 wide (`innerWidth` read back: 1280, 1024); earlier in the session a window resize had no effect, later it did |
| Fonts | `document.fonts.status` = `loaded` in every measured frame |
| Screenshots | session scratch only, not committed (they show the session header) |

Every check below was run on the live screens. Geometry comes from bounding rects, scroll metrics and computed
style, never from class names. Saves were clicked only after the page JS had initialised.

## AC-001 — Specificity sections: card, variants, hooks

| Check | Result |
|---|---|
| Assets | `superadmin.css?20261216-2`, `specificitySections.js?20261216` (re-read on the T01b build; the first run read `superadmin.css?20261216`) |
| Form | 1 form, id `specificitySections`; the save bar is a direct child of the form; 0 `.buttons` elements |
| Card, buttons | card head and body render; add is primary, up/down are ghost (screenshot checked) |
| Ends | first row's up disabled, last row's down disabled |
| Move | "Section moved to position 2 of 13." announced; focus stays on `.spsec-up` |
| Toggle | flips active and marks the page dirty |
| Add | "A new section was added at position 14."; rows 13 → 14; focus on the new code input |
| Accessible names | "Add section" (button text), "Move section up", "Move section down", "Save", "Section is active" |

### Fields (T01b, owner amendment to UI-001 of 2026-12-16)

Re-run after T01b on a fresh load; the page loads `superadmin.css?20261216-2`.

| Check | 1280 | 1024 |
|---|---|---|
| Code field (h × w) | 36 × 120 | 36 × 120 |
| Name field | 36 × 212 | 36 × 160 |
| Description (`rows="2"`) | 63 × 318 | 63 × 177 |
| Overflow; fields past their row | 0; 0 | 0; 0 |

| Check | Result |
|---|---|
| Shape | radius 8px (`--marlo-radius-md`), border 1px solid, font 13.5px, no box-shadow |
| Tokens | computed values compared with probe elements carrying the tokens: border = `--marlo-border-strong`, background = `--marlo-surface`, text = `--marlo-ink`, readonly code background = `--marlo-surface-alt`; all equal |
| Focus, code field: stored (readonly) and new row (editable), each reached by a real Shift+Tab from its name field | `:focus-visible` true; border rgb(2, 119, 162) = brand; outline solid 2px rgb(1, 92, 125), offset 2px; no shadow; background readonly rgb(250, 251, 252), new row white; new-row height 36px |
| Focus, name and description, reached by a real Tab | `:focus-visible` true; border rgb(2, 119, 162) = brand; outline solid 2px rgb(1, 92, 125), offset 2px; no shadow |
| Field in error (refused save, below) | `ul.fieldError` "The name is required." precedes the input; border rgb(199, 64, 28) = `--marlo-danger-solid`; the other rows keep rgb(203, 213, 222) |
| `customForm` markup | `name`, `label[for]` and the `fielderror` output unchanged (T01b diff is CSS plus one cache-busting parameter) |

## AC-002 — Save state

| Check | Result |
|---|---|
| On load | "No unsaved changes" |
| Rename, describe, move, toggle, add | each from a fresh load, clean → "Unsaved changes", and the live region announces it |
| After save + reload | "The Information was correctly saved."; state clean |
| One save control | at the end of the page, `.positionFixedBot` count 0, 1 save control |
| Save posts | yes; the `.container_page_load` overlay shows |

**Falsifier (T01 JS trigger, applied at the DOM layer):** the form's `input` handler unbound, then a section
renamed → the state stays "No unsaved changes". Red observed as expected.

## AC-003 — PTF Parameters, Specificities tab

| Check | Result |
|---|---|
| Asset | `superadmin.css?20261216-4`, `marloParameters.js?20261216-2` (T01c + T01d build; the first run read `?20261216-1`) |
| Groups | 12 groups, each a card: radius 12px, shadow, white background |
| Order and counts | see the table below: the rendered groups equal the database order and counts in both DB states |
| Collapsed card | head only (height 35px, body hidden); head and toggle `border-bottom` 0, radius 11px on all corners |
| `t09-filter-walkthrough.js` | stage 1: 14 PASS; stage 2, after reload: 4 PASS; **18 PASS, 0 FAIL**. Re-run on the T01c + T01d build: again stage 1 14 PASS (A1–A3, B1–B7, C1–C2, D1–D2), stage 2 4 PASS (E1, E1b, E2, E3), **18 PASS, 0 FAIL** |

**Order and counts against the database.** The "before" reading is the database itself: T02 changed CSS and a
cache-busting parameter only, so the group order and counts come from the same server data as before the change.
Query, on `zz_specprev`:
`select s.sort_order, s.code, count(p.id) from parameter_sections s left join parameters p on p.section_id = s.id
and p.category = 2 and p.global_unit_type_id = 3 group by s.id order by s.sort_order`
(category 2 = specificities, 87 in total; AICCRA's global unit type is 3).

| # | Section | DB, start dump | Page, start dump | DB, after the parameters save | Page, after the parameters save |
|---|---|---|---|---|---|
| 1 | Deliverables | 13 | 13 | 13 | 13 |
| 2 | Projects | 25 | 25 | 25 | 25 |
| 3 | Innovations | 6 | 6 | 6 | 6 |
| 4 | OICRs | 4 | 4 | 4 | 4 |
| 5 | Funding sources | 5 | 5 | 5 | 5 |
| 6 | Impact pathway | 5 | 5 | 5 | 5 |
| 7 | Feedback | 5 | 5 | 5 | 5 |
| 8 | Home | 3 | 3 | 2 | 2 |
| 9 | Login | 4 | 4 | 4 | 4 |
| 10 | Emails | 3 | 3 | 3 | 3 |
| 11 | Reports | 6 | 6 | 6 | 6 |
| 12 | System | 8 | 8 | 9 | 9 |
| 13 | zzFixCheck | 0 | not rendered (no specificities) | 0 | not rendered |

- The "after" columns follow the AC-005 parameters save, which moves `crp_has_regions` from Home to System. The
  first group reading in this run was taken in that state.
- The "start dump" columns were read after `zz_specprev` was restored to `preflight-start.sql` (hashes
  `4bf219c132aff2b1` / `bd9b4d4f8c7bf27e` / `ef692c3a5c8c8f69` / history 5), with a fresh page load.

## AC-004 — PTF Parameters: posted field set and redesign (amended 2026-12-16)

AC-004 was amended by the T01c pivot: the Settings and Roles rows are restyled, so the server-markup signatures of
the first run (`preflight-baselines.md` §1, all 5 matched before T01c) no longer apply. The gate is now the posted
field set: the ordered `name`, type and value (or checked state) of every named, enabled control of the form.

| Check | Result |
|---|---|
| Posted field set | the whole form in document order, so every Global Unit block's controls are included (first `crps[0]…`, then `crps[1]…`); 1,707 controls, first `crps[0].parameters[18].id`, last `save`; hash `12e6e2b231d0d6e1` = baseline (taken at `2b243e3151` + T01b, stable over two loads) |
| Forms | 1 form, class `crpParametersForm`; 0 `.buttons` elements |
| Global Unit cards | 2 blocks, each radius 12px, shadow, white background, 1px solid border; head background rgb(250, 251, 252) |
| Head attributes | `tabindex="0"`, `role="button"`, `aria-expanded="false"` on load, `aria-controls` names an existing `blockContent` id |
| Head by keyboard | reached by a real Tab: `:focus-visible`, solid 2px rgb(1, 92, 125), offset −2px; Enter opens it (`opened`, `aria-expanded` true, body shown, the other head stays false), Space closes it; `scrollY` stays 0; save state stays clean |
| Text value fields | 36px high, radius 8px = `--marlo-radius-md`, border 1px solid rgb(203, 213, 222) = `--marlo-border-strong`, background white = `--marlo-surface`, text rgb(31, 42, 55) = `--marlo-ink` (each token read from a probe element); on focus `:focus-visible`, border brand rgb(2, 119, 162), outline solid 2px rgb(1, 92, 125), offset 2px |
| Role selects (Roles tab, reached by Enter on the focused Roles tab, then real Tab) | 36px, radius 8px, border rgb(203, 213, 222), white; the focused select `crps[0].parameters[20].value`: `:focus-visible`, border brand rgb(2, 119, 162), outline solid 2px rgb(1, 92, 125), offset 2px |
| Yes/No radios | the radio is pinned under its label (opacity 0), the label carries the ring, solid 2px rgb(1, 92, 125) (screenshot `ptf-1864-radio-focus`) |
| Tabs | Settings, Specificities, Roles; a tab reached by a real Tab: solid 2px rgb(1, 92, 125); active tab: text rgb(31, 42, 55), weight 600, bottom border 2px solid rgb(2, 119, 162) = `--marlo-brand`; inactive: text rgb(75, 85, 99), bottom border transparent |
| Field in error | **Gap, cannot be produced live.** `CrpParametersAction` has no `validate()` and calls no `addFieldError` (grep `validate\|addFieldError` over `action/superadmin/CrpParametersAction.java`: 0 hits), and the values bind to strings, so the server never marks a PTF value in error. The `customForm` macros print `ul.fieldError` before the input (`forms.ftl`, `input` macro) and before `div.selectList` for a select. Read at the DOM layer: an empty `ul.fieldError` inserted in that position turns the border of a text value (`crps[0].parameters[59].value`) and of a role select to rgb(199, 64, 28) = `--marlo-danger-solid`, read after Bootstrap's 0.15s border transition; removing it restores rgb(203, 213, 222); save state stays clean |
| Radio hit areas | 20 `elementFromPoint` probes across Yes/No labels, 0 mismatches; a real click 3px inside the right edge of "Yes" on `system_closed` selected Yes (page reloaded without saving) |
| One parameters save | see AC-005, fourth row (the T01c + T01d parameters save) |

## AC-005 — Persistence unchanged

| Step | sections | params | custom | history |
|---|---|---|---|---|
| Before the first save (= Pre-flight start) | `4bf219c132aff2b1` | `bd9b4d4f8c7bf27e` | `ef692c3a5c8c8f69` | 5 |
| After the catalog save (`zzFixCheck` moved up) | `6f1d72269eee572a` | `bd9b4d4f8c7bf27e` | `ef692c3a5c8c8f69` | 6 |
| After the parameters save (`crp_has_regions` → section 12) | `6f1d72269eee572a` | `d778e64a8ee7f30c` | `ef692c3a5c8c8f69` | 7 |
| After a parameters save on the T01c + T01d build (`crp_has_regions` → System, id 12, from a fresh load of the start dump; real click on the bar's Save) | `4bf219c132aff2b1` | `d778e64a8ee7f30c` | `ef692c3a5c8c8f69` | 6 |
| After a save with no change on the T01c + T01d build (fresh load, real click on the bar's Save) | `4bf219c132aff2b1` | `d778e64a8ee7f30c` | `ef692c3a5c8c8f69` | 6 |

The first run's two end states equal the Pre-flight end states. The T01c + T01d parameters save gives the same params
hash as the first run's parameters save and the same history increment (+1); sections and custom stay at the start
dump because this run made no catalog save. The save with no change leaves every hash as it was. After the T01c + T01d parameters save
and its reload the bar read "No unsaved changes". The overlay and the success
message were captured on the save with no change (AC-009). `zz_specprev` stays in this after-save state.

**Refusal:** a blank name on the `oicrs` row, then Save → hashes unchanged (nothing persisted); the page shows
"Please fill-in the required fields…" and marks the row in error. Re-run after T01b: the save was clicked once the
bar read "Unsaved changes"; the hashes stayed `4bf219c132aff2b1` / `bd9b4d4f8c7bf27e` / `ef692c3a5c8c8f69` / 5.

## AC-006 — Literal and namespace greps over the spec diff (`60d057f8ea..HEAD`)

| Grep over added CSS lines | Hits |
|---|---|
| Colour literals (`#hex`, `rgb(`, `rgba(`) | 0 |
| Custom-property declarations (`--x:`) | 0 |
| Selectors outside `.specificitySections`, `.specificitySectionsForm`, `.crpParameters` | 0 |

Re-run on the T01c + T01d tree, with `.crpParametersForm` added to the namespaces (NF-001 as amended): 0 / 0 / 0.

Spec diff size over `marlo-web` (`git diff 60d057f8ea --shortstat`): 8 files, 873 insertions, 66 deletions
(first run: 6 files, 336 / 48).

## AC-007 — Keyboard, focus, geometry

| Check | Specificity sections | PTF Parameters |
|---|---|---|
| Keyboard order | DOM order matches visual order (78 focusables, 0 out of order, checked with the bar static) | real Tab ×14 from the open Global Unit head: head → 3 tabs → search → 2 sort headers → value controls in row order (text, radio, radio, radio, text, text, text, radio); first run: Tab from the "Only enabled" switch reaches the first group toggle |
| `:focus-visible` ring | solid 2px on add, up, down, save and the switch | head, tabs, text values: solid 2px rgb(1, 92, 125); radios: on the label, solid 2px rgb(1, 92, 125); group toggle (first run): solid 2px rgb(1, 92, 125), offset −2px. Outside AC-007's list: the search box keeps the Bootstrap focus (border rgb(102, 175, 233), blue glow), the sort headers the browser ring (auto 1px) |
| Overflow at 1280 | 0 | T01c + T01d build: `scrollWidth − clientWidth` 0 collapsed and with the first block open; 0 elements of the form past the right edge |
| Overflow at 1024 | 0 | same as 1280 |
| Save bar vs last row | re-measured on the T01b build, scrolled to the end: bar top 602, last row bottom 525, no overlap (viewport height 940; first run, before T01b: 462 / 385 at 800) | T01d bar, first block open, scrolled to the end: 1280×800 bar top 462, last visible row bottom 350; 1024×768 bar top 430, row bottom 318; overlap 0 at both |
| Sticky mid-scroll | `position: sticky`, pinned at bottom 928 of 940 on the T01b build (first run: 788 of 800) | `position: sticky`, bottom 788 of 800 at 1280 and 756 of 768 at 1024; bar height 58 |

The Pre-flight overflow baseline was 0 on both screens at both widths, so no width increased.

## AC-008 — Cache-busting and i18n

- `cache-bust-check.sh` over the two assets the spec changed:
  - `ok marlo-web/src/main/webapp/WEB-INF/global/views/superadmin/marloParameters.ftl:11 - ?20261216-4` (after T01d; was `?20261216-1`)
  - `ok marlo-web/src/main/webapp/WEB-INF/global/views/superadmin/marloParameters.ftl:6 - ?20261216-2` (`marloParameters.js`, T01c + T01d)
  - `ok marlo-web/src/main/webapp/WEB-INF/global/views/superadmin/specificitySections.ftl:6 - ?20261216-2` (after T01b; was `?20261216`)
  - `ok marlo-web/src/main/webapp/WEB-INF/global/views/superadmin/specificitySections.ftl:5 - ?20261216`
- The script also lists 16 other superadmin FTLs as `STALE` for `superadmin.css`. 15 of them carry no
  cache-busting parameter at all, and `globalUnitManagement.ftl` carries `?20260723b`; both states were already
  there at `60d057f8ea`. None of those screens renders the `.specificitySections`, `.specificitySectionsForm` or
  `.crpParameters` namespaces (grep over `WEB-INF/**/*.ftl` finds them only in `marloParameters.ftl`,
  `specificitySections.ftl` and `menu-superadmin.ftl`, the menu link). A stale copy of `superadmin.css` on those
  screens therefore lacks only rules they never match. Recorded, not changed: NF-005 / AC-008 as amended on
  2026-12-16 scope the check to the FTLs that render these namespaces, and list the others without failing them.
- i18n lines added, both reviewed (no apostrophe, no brace):
  - `specificitySections.saveState.clean=No unsaved changes`
  - `specificitySections.saveState.dirty=Unsaved changes`
  - `marloParameters.saveState.clean=No unsaved changes` (T01d)
  - `marloParameters.saveState.dirty=Unsaved changes` (T01d)
- Re-run on the T01d tree: the same 16 `STALE` FTLs as above, no new one.

## AC-009 — PTF Parameters save state (T01d)

| Check | Result |
|---|---|
| On load | "No unsaved changes"; live region `aria-live="polite"`, empty |
| Bar | sticky, a direct child of the form, not inside `.buttons`; `.positionFixedBot` count 0 while scrolling; 1 save control |
| Must stay clean | expand, sort, tab change, chip, switch, expand all, collapse all, typing "deliverable" in the search box: all clean, live region empty |
| Must turn dirty, each from a fresh load | radio (label click) → dirty, announced "Unsaved changes"; numeric text value (typed "1") → dirty; role select `crps[0].parameters[26].value` → dirty; section select change → dirty |
| After save + reload | clean (AC-005, fourth row: the T01c + T01d parameters save, bar "No unsaved changes" after the reload; also clean after the save with no change, fifth row) |
| Save posts | yes; the DB hashes change as expected (AC-005). On the save with no change, a 10 ms poller saw `.container_page_load` displayed (display block, opacity 1, 1849px wide) right after the real click; the page then redirected and showed "The Information was correctly saved." with the bar clean |

**Falsifier at the DOM layer:** the search box given a `name`, then "s" typed → "Unsaved changes" and the live region
announced it: the whitelist is what keeps the filter controls clean. Red observed as expected; page reloaded.

A text value typed with a letter on an Int parameter (`type-3`) stays clean, because the field rejects the letter;
a digit turns it dirty.

## Screenshots

Session scratch only (not committed). The Specificity sections 1280 and 1024 captures are same-origin iframes of that
width, drawn with a red border over the 1864-wide page. The PTF 1280 and 1024 captures are the page itself in a
resized window (see the Browser row above).

| Screen | 1864 page | 1280 | 1024 |
|---|---|---|---|
| Specificity sections (after T01b) | `sections-1864-fields-focus` (focus ring on a description), `sections-1864-refused-save-error` (name in error) | `sections-1280-iframe-fields` | `sections-1024-iframe-fields` |
| PTF Parameters (T01c + T01d), block open, Settings tab | `ptf-1864-radio-focus` (ring on the "Yes" label of `system_impPath_active`) | `ptf-1280-expanded` | `ptf-1024-expanded` |
| PTF Parameters (T01c + T01d), blocks collapsed | — | — | `ptf-1024-collapsed` |

The PTF captures were taken after the T01c + T01d build, with the browser window sized so the page itself is 1280 or
1024 wide (not an iframe, no red border); the DB was in the state after the parameters save. The "2 user(s) online"
badge in them carries the same account's initials twice; the DB hashes before and after each save of this run match
the expected values, so no concurrent write is visible. The PTF captures of the first run
(before T01c) are superseded and kept aside, not listed. The "Debug Panel" in the top-left corner
of every capture is the local environment's overlay, not part of the redesign.
The Specificity sections captures taken before T01b (legacy fields) are superseded and kept aside, not listed.
Captures taken earlier in the session, while port 8080 was served by another session's instance from the main
checkout, are **not evidence** for this build and are excluded.

## Deviations from the task text

- **AC-004 baseline form.** `tasks.md` names `probes/baseline-other-tabs.html`. The Pre-flight recorded the same
  five elements as normalized signatures in `preflight-baselines.md` §1 instead, and T03 compares against those.
- **Baseline commit.** The Pre-flight ran at HEAD `9d86208fbe`, not `60d057f8ea`. `git diff 60d057f8ea 9d86208fbe`
  touches 3 files, all under `docs/specs/`, and `git diff --quiet 60d057f8ea 9d86208fbe -- marlo-web` exits 0, so
  the code measured is the code at `60d057f8ea`. `requirements.md` AC-004 names `cc197acb36`:
  `git diff --quiet cc197acb36 60d057f8ea -- marlo-web` also exits 0, so all three commits carry the same code.
- **Rows not re-run after T01b.** The AC-001 move, toggle, add and label rows, the AC-002 state rows and the AC-007
  keyboard-order row (78 focusables) were
  measured on the first run. T01b changed CSS on the three field classes and one cache-busting parameter only
  (no JS, no markup), so those behaviours cannot change; the geometry rows that depend on field height were
  re-measured. No section is inactive in the data, so the muted inactive row has no reading.

## Findings for the HITL pause

- **F-1 (spec gap, follow-up).** After a refused save, the re-rendered page shows the unsaved blank name, yet the
  save bar reads "No unsaved changes" (still so after T01b). UI-002 defines the state only on load and after an
  edit. Owner decision 2026-12-16: a follow-up, not fixed in this spec.
- **F-2 (AC-008 wording, amended).** 16 superadmin FTLs reference `superadmin.css` and are `STALE`
  (pre-existing; none renders the changed namespaces). Owner decision 2026-12-16: NF-005 / AC-008 narrowed to the
  FTLs that render the changed rules; the others are listed, not failed.
- **Owner screen review (resolved by T01b).** The owner found the Specificity sections inputs still legacy; UI-001
  was amended to require the §8.5 Field and T01b restyled them. Evidence: AC-001 → *Fields*.
- **Observation resolved by T01d.** The legacy floating Save that covered the PTF radios at 1280 and 1024 is gone:
  the sticky bar sits after the last row (AC-007).
- **Gap (AC-004, PTF field in error).** No server path marks a PTF value in error (`CrpParametersAction` has no
  validation), so the danger border was read at the DOM layer only (AC-004 table). For the owner to accept or not.
- **Observation (outside AC-007's list).** On PTF Parameters the search box keeps the Bootstrap focus glow and the
  sort headers the browser's default ring; both are visible but not on the brand ring. Candidate follow-up only.
- **Peer risk (follow-up spec).** The form binds by position (`crps[i].parameters[j]`); a stale index on a second
  save could write another parameter. Every T03 save used a fresh load; carried to `changes/specificity-tab-simplify`.
