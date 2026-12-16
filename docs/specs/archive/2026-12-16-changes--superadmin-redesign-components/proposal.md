# Proposal — Redesign components on the specificity screens

## 1. Document Control

| Field | Value |
|---|---|
| Spec ID | CHG-SUPREDES-001 |
| Spec Path | `changes/superadmin-redesign-components` |
| Type | Change |
| Deliverable | software |
| Stack (detected) | Java 17 / Maven (`marlo-parent/pom.xml`) → no packaged stack skill applies. MARLO's Skill Map excludes the packaged frontend skills. This change is FreeMarker, CSS and jQuery only |
| Approval Mode | gated |
| Requirement source | Owner conversation 2026-12-16, after the CHG-SPECSECT-001 T12 screen review: "verifica si puedes aplicar esas mejoras aqui mismo", then a separate spec on the same branch. No Jira issue |
| Branch | `feature/specificity-previews` (worktree `../MARLO-specificity-previews`). Same QA cycle as the three specs already on it. No push without approval |
| Depends on | `changes/specificity-sections` (all tasks done, commit `cc197acb36`) |
| Date | 2026-12-16 |
| Status | Approved by the owner 2026-12-16 ("sí, apruebo con lo recomendado"): Option A; OQ-1 other superadmin screens stay legacy; OQ-2 texts as proposed; OQ-3 code-led, no mockup |

## 2. Intent

Two screens were built for CHG-SPECSECT-001: *Specificity sections* and the *Specificities* tab of *PTF Parameters*.
Both should look like the redesigned MARLO screens (Institutions, Partners, Deliverables, Innovations). Today they
look like legacy superadmin screens. The change copies the shapes of the reference components in
`docs/ux-ui/design.md` §8.5. It does not change any behaviour.

## 3. Problem / Current Behavior

Each claim below cites its source as run on 2026-12-16 at `cc197acb36`.

| # | Today | Evidence |
|---|---|---|
| 1 | Both screens use only the shared `--marlo-*` tokens: 12 distinct, all defined in `marlo-redesign.css`, and no colour literal. The token layer is already aligned | `grep -o "var(--marlo-[a-z0-9-]*" superadmin/superadmin.css \| sort -u`, then each checked against `marlo-redesign.css` (0 undefined) |
| 2 | Save is the legacy `.button-save` inside `.buttons-content`. `global.js` floats it with `positionFixedBot` on scroll. Partners uses `.ptn-saveBar`, which has a save state | `specificitySections.ftl:66-69`, `marloParameters.ftl:52`, `global.js:200-202`; reference `projectPartners.ftl:164-180`, `projectPartners.css:818-860` |
| 3 | The order buttons (`spsec-move spsec-up/down`) and the active switch (`spsec-switch`) are styled on their own, not with the §8.5 button variants. The add button is legacy `button-blue` | `specificitySections.ftl:55,92-93,112`; reference `.prq-btn` at `marloInstitutions.css:30` |
| 4 | Specificity groups are `section.spec-group`, a heading plus a body, with no card anatomy. The sections list is a plain `ul.spsec-list` | `marloParameters.ftl:166-174`, `specificitySections.ftl:47`; reference `.prq-card` at `marloInstitutions.css:163-197` |
| 5 | The `prq` classes live only in `marloInstitutions.css`, scoped to the Institutions screen. §8.5 says to copy the reference structure, not import it | `marloInstitutions.css:25-27` (the `.prq` root rules); `design.md` §8.5 intro; `redesign-screen-pattern.md` step 5 |
| 6 | `superadmin.css` is loaded by 18 views. The other superadmin screens (Notifications, Emails, Bulk Replication…) keep the legacy look | `grep -rln "superadmin.css" marlo-web/src/main/webapp/WEB-INF \| wc -l` → 18 |

## 4. Proposed Outcome

- **Specificity sections:**
  - **Card.** The list sits in a card with a head (title and help text), a body (the rows) and a foot.
  - **Buttons.** The add, move up and move down controls use the button variants: primary for add, ghost for move.
  - **Save bar.** A sticky bar shows the save state: "No unsaved changes" or "Unsaved changes". It turns dirty on
    any edit, reorder, toggle or new row. It holds the Save button, which keeps `name="save"`.
- **PTF Parameters › Specificities:**
  - **Cards.** Each specificity group is a card: the head holds the toggle, the name and the count; the body holds
    the rows. The filter bar keeps its components.
  - **Save bar.** The page keeps its legacy Save bar. The bar serves all three tabs, and AC-012 of CHG-SPECSECT-001
    keeps Settings and Roles unchanged.
- Every new rule lives in `superadmin.css`, under `.specificitySections` / `.crpParameters`, with tokens only.

## 5. Scope

- `specificitySections.ftl`, `marloParameters.ftl`: the *Specificities* branch only; Settings and Roles keep the
  `[#else]` branch.
- `superadmin.css`, the JS of the two screens (save-state on *Specificity sections*), and the cache-bust parameters.
- The i18n keys for the save-state texts.
- Updates to the existing template parse and escape tests.
- A partial live re-check: keyboard, the §9.4 viewports, a save on both screens, and the filter walkthrough.

## 6. Non-Goals

- **Other superadmin screens.** They stay legacy. See open question OQ-1.
- **Settings and Roles.** No change to those tabs, and no change to the *PTF Parameters* save bar.
- **Toast with undo.** There is nothing to undo here.
- **Autosave.** Superadmin has no autosave, so the `.draft` / `#lastUpdateMessage` contract does not apply.
- **Behaviour, data, Java, migrations.** None change.
- **Constitution.** The §8.5 / §8.6 rows for these screens remain the staging pending items of CHG-SPECSECT-001 (4–6).

## 7. Affected Users, Systems, And Specs

| Area | Impact |
|---|---|
| Users | Super Admin only (`superAdminStack`) |
| Specs | `changes/specificity-sections`: its AC-011 (keyboard, no overflow) and AC-012 (Settings/Roles unchanged) must still hold |
| Code | the files in §5. `global.js` `positionFixedBot` must not hit the new bar |
| Tests | `MarloParametersTemplateParseTest`, the parse and escape tests of the sections template, `t09-filter-walkthrough.js` |

## 8. Visual Reference

- Source: None. No mockup. The reference components of `docs/ux-ui/design.md` §8.5 act as the visual: `.prq-btn`
  and `.prq-card` (Institutions review), `.ptn-saveBar` (Project partners).
- Location: `global/css/superadmin/marloInstitutions.css`, `crp/css/projects/projectPartners.css`,
  `WEB-INF/crp/views/projects/projectPartners.ftl:164`.
- Notes: structure and roles are copied, values come from tokens (`7-07`, `7-10`). A mockup can be generated before
  specifying if wanted.

## 9. Requirement Delta Preview

### ADDED Requirements

- The *Specificity sections* screen shows a sticky save bar with a save state that changes on any unsaved edit.
- The sections list and every specificity group render as cards with head and body.

### MODIFIED Requirements

- The move and add controls use the shared button variants. Their keyboard order, `aria-label`s, the disabled first
  "up" and the kept focus all stay as they are.
- The Save control of *Specificity sections* moves into the save bar and no longer floats through `positionFixedBot`.

### REMOVED Requirements

- None.

## 10. Approach Options

| Option | What | Trade-off |
|---|---|---|
| A. Bounded copy (recommended) | Rebuild `prq-btn` / `prq-card` / save-bar shapes under the two namespaces in `superadmin.css`; save bar only on *Specificity sections* | Smallest. AC-012 untouched. The superadmin menu stays mixed |
| B. Shared superadmin kit | Lift `prq` button/card/save bar into a shared superadmin stylesheet and migrate all 18 views | Consistent menu, but ~10 screens, more QA, and a constitutional §8.5/§8.6 change. Its own epic |
| C. Leave as is | Keep "existing superadmin look" | No cost; the new screens stay visually behind Partners/Institutions |

## 11. Recommended Approach

**Option A.** It is the smallest change that makes the two new screens match the redesigned screens. It does not
touch AC-012 or any behaviour. It keeps one QA cycle on this branch. Option B can follow as a separate proposal once
the menu inconsistency is judged worth it.

Depth: **Lite / short Standard**. Estimate: 3 tasks (sections screen, Specificities groups, live re-check), about 200
LOC, about 6 review rounds. Skills: `impeccable-bridge` (design routing), `marlo-verify`.

## 12. Risks, Dependencies, And Open Questions

| # | Item |
|---|---|
| R-1 | **Floating bar.** `global.js:200` adds `positionFixedBot` to any `.buttons-content` on scroll. The sticky bar must not be a `.buttons-content`, or the two bars fight |
| R-2 | **JS hooks.** `marloParameters.js` and the sections script find rows by the `spsec-*` / `spec-*` classes. Restyling must keep every hook (`8-02`), including the `#specificitySection-template` row |
| R-3 | **Prior verification.** CHG-SPECSECT-001 AC-011 (no overflow at 1366/1024, keyboard) and the walkthrough must re-pass. Screenshots are opened by the Reviewer (KZ-changes--partner-request-approval-per-unit-2) |
| R-4 | **Design rows.** New component instances need §8.5 / §8.6 rows, which are already pending items 4–6 of CHG-SPECSECT-001 on staging; the rows will name the shapes this spec adds |
| OQ-1 | **Decided 2026-12-16:** the other superadmin screens stay legacy for now; Option B may come as a later proposal |
| OQ-2 | **Decided 2026-12-16:** save-state texts "No unsaved changes" / "Unsaved changes" (English, i18n) |
| OQ-3 | **Decided 2026-12-16:** code-led from the §8.5 references, no mockup |

## 13. Success Criteria

- Both screens use the §8.5 shapes (button variants, card, and the save bar on *Specificity sections*) with tokens
  only: 0 colour literals, 0 new palette variables.
- Settings and Roles are byte-identical in rendered markup to `cc197acb36`, and the *PTF Parameters* save bar is
  unchanged.
- Keyboard, the 2 px focus ring, no overflow at the §9.4 desktop viewports and 1024, and save and reorder still
  persist exactly as before. Checked live, with screenshots inspected by the Reviewer.
- The save state turns dirty on an edit and is clean after the reload.

## 14. Next Step

```text
/akili-specify changes/superadmin-redesign-components
```
