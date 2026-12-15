# Proposal — Make specificities understandable on the Parameters screen

> **Answer first.** The Specificities tab of Super Admin → Parameters shows 80+ feature flags as one flat,
> sortable list. Each row has a key, an italic description and Yes / No. A super admin cannot see *where*
> a flag acts or *what changes on screen* before turning it on. Add three things, all display-only, with
> no schema change:
>
> 1. **Group** the rows by functional area.
> 2. **Tag** each row with effect chips (Screen / Validation / Email / Login / Report).
> 3. **Preview** flags that change the UI with a cropped OFF / ON screenshot pair, stored by key.
>
> Nothing about how values are saved changes. The save pipeline's one hard constraint is that no row may
> ever leave the DOM, and the design keeps it.

## 1. Document Control

| Field | Value |
|---|---|
| Spec Path | `changes/specificity-previews` |
| Slug | `specificity-previews` — first token of the argument; the rest of the argument is proposal context |
| Type | Change |
| Deliverable | software |
| Stack (detected) | Java 17 / Maven (`marlo-parent/pom.xml`) → no packaged skill (MARLO stack skills: `marlo-verify`, `marlo-commit`). `report-orchestrator/package.json` (Express) matches no row and is not touched |
| Approval Mode | gated |
| Status | Approved — Kenji Tanaka, 2026-12-14 ("apruébala y haz el commit en staging") |
| Requirement source | User request in chat (2026-12-14): "se puede mejorar el entendimiento de las especificidades por ejemplo con una imagen de qué haría?", followed by approval of the mockup and of the real-screenshot preview. No Jira ticket supplied |
| Visual source | Self-contained HTML mockup + real OFF / ON screenshots (§8) |
| Domain context | `docs/specs/domain/parameters/agent-context.md` (read first, per the Mandatory Agent-Context Rule) |
| Depends on | none. Soft overlap with `changes/remove-tip-module` (untracked, in progress): it removes the three `tip_*` specificities, so the catalog shrinks; whichever lands second adjusts the group mapping |
| Parallel-safe | yes — no other active spec touches `marloParameters.ftl` / `.js` / `superadmin.css` |
| Date | 2026-12-14 |

## 2. Intent

Let a super admin understand what a specificity does — where it acts, what kind of effect it has, and
for visual flags what the screen looks like OFF vs ON — before changing it for a Global Unit.

## 3. Problem / Current Behavior

| Claim | Evidence |
|---|---|
| Each Global Unit block has three tabs (Settings, Specificities, Roles); a specificity row renders the display key, the description in `<small><i>` and a Yes / No radio pair | `marloParameters.ftl:80`, `:148-149`, `:154-161` |
| The catalog holds 83–87 distinct specificity keys, depending on the copy | `SELECT count(DISTINCT key) FROM parameters WHERE category = 2` → 83 on `aiccradb_actsave`, 87 on `zz_ptu_prod` (run 2026-12-14) |
| The rows form one flat table per tab with no grouping; DataTables sorts it by the first column | `marloParameters.ftl:92`; `marloParameters.js:90-121` (`"order": [[0,'asc']]`) |
| A per-tab text search already exists and only shows / hides rows | `marloParameters.ftl:86-87`; `marloParameters.js:57-77` (`filterParametersBySearch`) |
| A row that leaves the DOM is soft-deleted on save; that is why paging and DataTables' own filter are deliberately off | `marloParameters.js:83-88`; `parameters/agent-context.md` → *Save Pipeline* |
| Descriptions are already detailed and say what happens when the flag is off (e.g. `homepage_hide_section_map`: "Inverted: on = hidden") | `parameters.description`, same query as above |
| Nothing on the screen says which area a flag touches or whether its effect is visible, a validation, an email, a login path or a report | `marloParameters.ftl:140-170` — only key, description and value are rendered |
| Visible example: `innovation_section_active` adds *Innovations* under *Outputs* in the project side menu, only during Reporting / UpKeep for research clusters | `menu-projects.ftl:58`; screenshot in §8 |
| A value change reaches live sessions only after re-login or `crp_refresh` | `parameters/agent-context.md` → *How A Value Reaches The Running Application* |

## 4. Proposed Outcome

- On the Specificities tab, rows appear under **collapsible area groups**, each with a count (e.g.
  Projects, Deliverables, Innovations, Funding sources, Feedback & QA, Home dashboard, Login &
  authentication, Emails & notifications, Reports & summaries, Other).
- Each row carries **effect chips**: Screen, Validation, Email, Login, Report. A flag can carry several.
- **Effect filters** beside the existing search narrow the list. An "Only enabled" filter shows what is
  ON for that Global Unit.
- Flags that have a preview show a **👁 Preview** control. It opens an inline panel with the cropped
  **OFF** and **ON** screenshots, the changed area outlined, and an "Appears in" line.
- A flag with no metadata still renders exactly as today, under *Other*, with no chips and no preview.

## 5. Scope

| In | Detail |
|---|---|
| Specificities tab of `/superadmin/marloParameters.do` | Grouping, chips, filters, preview panel (FTL + JS + CSS) |
| Metadata per key | Area, effects, "Appears in" text — one static source keyed by `parameters.key` |
| Preview images | Cropped OFF / ON PNGs under `global/images/specificities/<key>-off.png` / `-on.png` |
| First preview batch | The flags with the clearest visual effect (candidates: `innovation_section_active`, `innovation_value_chains_active`, `crp_activities_module`, `feedback_active`, `homepage_hide_section_map`, `homepage_timeline_active`, `deliverable_melia_module_active`, `portfolio_feature_active`). Final list decided in `/akili-specify` |
| i18n | Group names, chip labels, filter labels and preview captions as `global.properties` keys |
| Docs | Amend `docs/specs/domain/parameters/agent-context.md` in the same change (KZ-enhancement--homepage-schedule-1) |

## 6. Non-Goals

- No change to `parameters` / `custom_parameters` schema, values, or the save pipeline.
- No change to the Settings or Roles tabs.
- No rewrite of `parameters.description` texts.
- No screenshots for flags without a visible effect (Login, Email, most Report flags); their chips carry the meaning.
- No change to how a value reaches live sessions (`crp_refresh` / re-login).
- Not a preview for CRP-admin screens (`crp/admin/*`), `bi_parameters` or `tip_parameters`.

## 7. Affected Users, Systems, And Specs

| Item | Impact |
|---|---|
| Super Admin (PRD §6.5; US-ADM-03) | Primary user; understands a flag before toggling it |
| `marloParameters.ftl`, `marloParameters.js`, `superadmin.css` | Modified; cache-busting params bumped |
| `global/images/specificities/` | New folder of PNGs |
| `global.properties` | New label keys |
| `docs/specs/domain/parameters/agent-context.md` | Amended |
| `AGENTS.md` → *Specificity Implementation Guide*; TRD MO-1 ("exactly 5 change sites") | **Unchanged.** Metadata stays optional, so the 5 sites stay valid. Whether to add an optional sixth "describe it on the screen" step is an open question (§12); answering yes is a constitutional edit |

## 8. Visual Reference

- **Source:** self-contained HTML mockup + real cropped screenshots from a local instance.
- **Location:**
  - `docs/specs/changes/specificity-previews/mockup/specificities-tab-mockup.html` — interactive mockup:
    groups, chips, search, filters, preview panel with wireframe OFF / ON.
  - `docs/specs/changes/specificity-previews/mockup/real-preview-innovation_section_active.html` — the
    preview panel with real screenshots.
  - `docs/specs/changes/specificity-previews/mockup/innovation_section_active-on.png` / `-off.png`.
- **Notes:** screenshots come from AICCRA, Reporting 2026, project side menu, 2026-12-14. ON is real;
  the green dashed outline was added for emphasis. OFF was produced by removing `#menu-innovationsList`
  from the DOM, which matches what the FTL renders when the flag is false (`menu-projects.ftl:58`,
  `show: false` → item not rendered). The only data visible is "AICCRA Research Cluster" and section names.

## 9. Requirement Delta Preview

### ADDED Requirements

- Specificity rows are grouped by functional area; groups are collapsible and show a visible-row count.
- Each specificity can declare effect types, rendered as chips.
- Effect filters and an "Only enabled" filter combine with the existing text search.
- A specificity with preview images shows a Preview control that opens an OFF / ON panel; one without images shows no control.
- A specificity with no metadata renders under *Other* with today's layout.

### MODIFIED Requirements

- The Specificities tab table is no longer a single flat sortable list. Sorting, if kept, applies within a group.

### REMOVED Requirements

- None.

## 10. Approach Options

| Option | How | For | Against |
|---|---|---|---|
| **A. Static metadata + images by convention** | One metadata source keyed by `parameters.key` (area, effects, appears-in i18n key), read by the FTL; images found by file name | No migration; works on every fork and clean DB; unknown keys degrade to *Other*; reviewable in a diff | Metadata can drift from the catalog. A new flag needs an optional extra entry |
| B. New `parameters` columns (`area`, `effects`) | Flyway migration plus seed for every key and type 1 / 3 / 4 | Data travels with the catalog | Schema change on a cached, per-type table; seeding 80+ keys × 3 types in every fork; the screen stays the only consumer |
| C. Text-only | Better descriptions and chips, no images | Smallest | Misses the core ask: seeing what changes |

## 11. Recommended Approach

**Option A** is the smallest safe path. It touches only presentation, so the save pipeline, the
session plumbing and the Specificity Implementation Guide's five change sites stay as they are. Design
rules for `/akili-specify`:

- **Rows never leave the DOM.** Grouping, collapsing and filtering only hide rows (`display: none`),
  exactly like `filterParametersBySearch`. Input names `crps[i].parameters[j]` keep a continuous index
  per Global Unit. If grouping needs several tables, the index must stay continuous across them.
- **Missing metadata or image = today's behaviour,** never an error.
- **Images are cropped to the affected area,** taken with test data on a throwaway database, and the
  capture method is recorded per image (real toggle vs DOM removal).
- **Metadata location** (FTL-side map, JSON resource read by the action, or `.properties`) is chosen
  in design. All user-facing labels are i18n keys either way.

## 12. Risks, Dependencies, And Open Questions

| # | Item | Note |
|---|---|---|
| R1 | Losing a row on save | Covered by the "never leave the DOM" rule; needs a regression check: save with groups collapsed and filters active, then confirm no `custom_parameters` row was soft-deleted |
| R2 | DataTables sort vs groups | Global sorting would interleave groups. Either sort within a group or turn sorting off on this tab — design decision |
| R3 | Screenshots go stale | Kept cropped and few; each records its capture date. A stale image misleads less than no image, but there is no automated check |
| R4 | Data in committed images | Scrub before commit (KZ-changes--revive-local-partner-request-approval-3); the Reviewer opens every image (KZ-changes--partner-request-approval-per-unit-2) |
| R5 | Metadata drift | A flag added later has no entry and falls into *Other*. Optional mitigation: a unit test listing catalog keys without metadata |
| R6 | `remove-tip-module` overlap | Three `tip_*` keys disappear; the mapping must not reference them if that spec lands first |
| Q1 | Should AGENTS.md's Specificity Implementation Guide gain an optional step "describe it on the Parameters screen"? | Constitutional edit (§ Constitutional change process); can stay a pending item |
| Q2 | Which flags get a preview in the first batch, and who signs off the area grouping of all 80+ keys? | Proposed list in §5; the grouping needs a product read |
| Q3 | Are previews also wanted on the Settings tab (e.g. phase / year settings)? | Out of scope unless asked |

## 13. Success Criteria

- A super admin can find any specificity by area or effect type in two interactions or fewer.
- Every first-batch flag shows an OFF / ON preview that matches what the app renders for that value.
- Saving the screen with groups collapsed and filters active produces the same `custom_parameters` result as today (no soft deletes, no lost values).
- Compile, Checkstyle delta, FreeMarker parse and cache-busting gates pass (`marlo-verify`).

## 14. Next Step

```text
/akili-specify changes/specificity-previews
```
