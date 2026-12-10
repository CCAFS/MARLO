# Frontend Composition Map

## Scope
This document maps how MARLO composes FTL pages through includes, imports, and macros/components.

## Composition Rules
1. `[#include]` composes page fragments (header, menu, footer, messages, submenus).
2. `[#import ... as alias]` imports macro libraries and template components.
3. Macro calls use aliases (`[@customForm.input ... /]`, `[@projectList.dashboardProjectsList ... /]`).
4. Dynamic list blocks use template macros (`isTemplate=true`) hidden in DOM and cloned by JS.

## Flow A: Home Dashboard (Projects)
- Main view: `marlo-web/src/main/webapp/WEB-INF/crp/views/home/dashboard.ftl`
- Includes:
  - `[#include "/WEB-INF/global/pages/header.ftl" /]`
  - `[#include "/WEB-INF/global/pages/main-menu.ftl" /]`
  - `[#include "/WEB-INF/global/pages/footer.ftl" /]`
- Imports:
  - `[#import "/WEB-INF/crp/macros/projectsListTemplate.ftl" as projectList /]`
  - `[#import "/WEB-INF/global/macros/homeDashboard.ftl" as indicatorLists /]`
- Component calls:
  - `[@projectList.dashboardProjectsList ... /]`
  - `[@indicatorLists.deliverablesHomeList ... /]`

## Flow B: POWB Financial Plan
- Main view: `marlo-web/src/main/webapp/WEB-INF/crp/views/powb/powb_financialPlan.ftl`
- Includes:
  - global layout: header/main-menu/footer
  - POWB partials: `submenu-powb.ftl`, `menu-powb.ftl`, `messages-powb.ftl`, `buttons-powb.ftl`
- Imports:
  - `[#import "/WEB-INF/crp/views/powb/macros-powb.ftl" as powbMacros /]`
- Macro/component usage:
  - Form controls via `forms.ftl` alias `customForm` (inherited from header import)
  - `[@customForm.textArea ... /]`, `[@customForm.input ... /]`
  - `[@powbMacros.projectBudgetsByFlagshipMacro ... /]`

## Flow C: Admin Portfolios Management
- Main view: `marlo-web/src/main/webapp/WEB-INF/crp/views/admin/portfoliosManagement.ftl`
- Includes:
  - `header.ftl`, `breadcrumb.ftl`, `generalMessages.ftl`, `menu-admin.ftl`, `footer.ftl`
- Local template macro in same file:
  - `[#macro feedbackCommentFieldsMacro ... isTemplate=false]`
  - template instance: `[@feedbackCommentFieldsMacro element={} ... isTemplate=true /]`
- Component usage:
  - `[@customForm.input ... /]`
  - `[@customForm.select ... /]`

## forms.ftl Usage Pattern
- Source macro library: `marlo-web/src/main/webapp/WEB-INF/global/macros/forms.ftl`
- Common macros used across sections:
  - `input`, `textArea`, `select`, `checkbox`, `radioButtonGroup`
- Binding convention:
  - Input names mirror Struts model paths (example: `powbSynthesis.financialPlan.financialPlanIssues`).
- Captured blocks are markup, not strings:
  - MARLO renders FreeMarker with the HTML output format, so `[#assign x]…[/#assign]` produces a markup value.
    Printing it with `${x}` is safe. Feeding it back into a Struts tag attribute or an OGNL path
    (`[@s.property value="${list}[${x}]"/]`) is not: the lookup fails silently and read-only fields print
    "Not provided". This bug produced three separate workarounds before it was found.
  - Remedy: build the value with a plain assign (`[#assign x = name?replace('.id','')]`), or convert a capture before
    reusing it: `(x?is_markup_output)?then(x?markup_string, x)`. Both are in `forms.ftl` (`select` macro, read-only
    branches). Sources: `docs/specs/archive/2026-12-10-bugfix--readonly-select-label-not-resolved/`, A2-2613
    (`8cda5bb8cb`).

## Relations Popups
- Macro library: `marlo-web/src/main/webapp/WEB-INF/crp/macros/relationsPopupMacro.ftl`
- Button plus modal with a searchable, sortable, paginated and filterable table.
- Markup contract, shared JS/CSS, DataTables traps and the testing recipe:
  `reports/ai-context/relations-popup-pattern.md`. Read it before adding or upgrading one.

## Redesign Layer
- `marlo-redesign.css` (shared tokens and components) loads after `global.css` on every page that includes
  `header.ftl` (`header.ftl:44,51`).
- A redesigned screen adds its own stylesheet, scoped to one namespace class, and consumes `var(--marlo-*)`
  tokens, and resets, at class weight, the `global.css` element rules it collides with (`docs/ux-ui/design.md` 7-09).
- Redesign coverage is found from the views, not from one stylesheet: a screen is redesigned when its view loads a
  screen stylesheet or `global.css` carries its namespace block, whether or not it uses `marlo-redesign.css`
  variables. A CSS comment is not evidence of a screen's state; open the view.
- Procedure, hooks to keep and delivery checklist: `reports/ai-context/redesign-screen-pattern.md`.
  Read it before adding or redesigning a screen. Rules: `docs/ux-ui/design.md` §7.5, §8.4-§8.6.

## Implementation Notes for AI
1. The macro rule is by purpose (`docs/ux-ui/design.md` 8-01, 8-02): a field that carries the QA feedback
   hook or shows a server-side field error MUST use a `customForm` macro from `forms.ftl`; every control,
   macro or not, keeps the hooks the page scripts read. A control that needs none of these hooks (search,
   filter, toggle) may be a namespace component (`docs/ux-ui/design.md` §8.5).
2. For expandable/dynamic blocks, follow `isTemplate=true` + hidden DOM template pattern.
3. Keep composition in FTL layer (includes/imports) and avoid introducing new rendering stacks.
4. For a relations popup, follow `reports/ai-context/relations-popup-pattern.md` rather than copying
   an existing macro: the older ones query inside the macro, once per related entity type.
