# Design Language Baseline — Requirements

**Spec ID:** EPIC-DESIGN-LANGUAGE-BASELINE (prefix `DLB`)
**Status:** Approved (owner, 2026-12-02)
**Owner:** Kenji Tanaka (IBD)
**Reviewers:** none beyond the owner — owner decision 2026-12-02, see Decision Log
**Last Updated:** 2026-12-02
**Related PRD sections:** docs/prd.md §9 #2 (frontend modernization), §9 #8 (per-program visual identity)
**Related UX/UI Design sections:** docs/ux-ui/design.md §4, §5, §7, §8, §9, §12, §13 (the document this spec amends)
**Related TRD sections:** docs/trd/trd.md §6.1 (frontend stack), §6.4 (macro rule, `trd.md:364`)
**Companion ai-context docs:** reports/ai-context/frontend-composition-map.md
**Proposal:** `proposal.md` (Approved 2026-12-02, Q-1 to Q-7 decided)

| Field | Value |
|---|---|
| Type | Change |
| Deliverable | software (documentation-only) |
| AI Agent | no |
| Depth | Standard |
| Approval Mode | gated |
| Constitutional | Yes — amends `docs/ux-ui/design.md`, `docs/prd.md`, `docs/trd/trd.md` and `CLAUDE.md` |

## 1. Overview

`docs/ux-ui/design.md` is MARLO's single design authority (`impeccable-bridge` → *Design source of truth*), but it
describes the product before the August 2026 redesign and lacks the fields AKILI's design commands read from it.
This spec brings it up to date with the shipped design language, adds those fields, and gives agents a runbook for
building a redesigned screen. Nothing in the application changes.

## 2. Problem Statement

An agent or developer who follows the baseline today builds to a look that no longer exists, and has no rule for
the one that does. The evidence is in `proposal.md` § 3: `design.md` §7 says there is no token system while
`marlo-redesign.css:13-112` defines 65 `--marlo-*` tokens; §7.2 names Helvetica while every page loads Figtree
(`header.ftl:39-41`); and five redesigned screens re-declare the palette in local variables that already diverge
from the shared tokens. AKILI's design gate also cannot run as designed: no screen has a page mode or a Primary
CTA, there is no *Design Waivers* list, no clause carries a stable ID, and no viewport is declared (`proposal.md`
§ 3.3). PRD problem area: §9 #2 and #8 (open questions on the frontend and visual identity).

## 3. In-Scope Requirements

### Functional — the design language (`design.md` content)

- **DLB-FN-001 — Token source of truth.** `design.md` §7 MUST name the `:root` block of
  `global/css/marlo-redesign.css` as the source of truth for colour, typography, radius and elevation, list every
  token category with its token names, and state the loading order that makes it override `global.css`.
- **DLB-FN-002 — Typography.** §7 MUST state the Figtree family and the weights the pages load, and the role that
  `global.css` keeps for screens not yet redesigned.
- **DLB-FN-003 — Rule for new screens.** `design.md` MUST state, as a normative clause, that a new or redesigned
  screen styles itself with `var(--marlo-*)` tokens, scopes its CSS under one namespace class, and resets the
  `global.css` element rules it collides with at class weight; and that it MUST NOT declare its own palette
  variables.
- **DLB-FN-004 — Palette-copy debt.** `design.md` MUST record each namespace that re-declares the palette
  (`ptn`, `dlf`, `dlv`, `cpi`, `opi`) as known debt in §13, with one measured divergence quoted for each namespace
  that has one, and `cpi` recorded as a copy with no divergence yet (owner decision 2026-12-02, `design.md` DD-10); MUST state that the copies are frozen (no new copies, no new variables in them); and MUST name the
  migration as a separate code-bearing spec.
- **DLB-FN-005 — Component inventory.** §8 MUST describe the redesign components — button variants, field (label,
  input, help, error), chip, tag, note, card, sticky save bar, toast, dialog — each with a one-line anatomy and the
  stylesheet and selector of a reference implementation on `staging`.
- **DLB-FN-006 — Namespace map.** §8 MUST carry a table with one row per redesigned screen namespace: namespace,
  screen, stylesheet, whether it consumes the shared tokens or a local copy, and the namespace's own breakpoints.
- **DLB-FN-007 — `forms.ftl` rule by purpose.** §5.2 and §8 MUST replace "all inputs go through `forms.ftl`" with the
  owner's option B: a `customForm` macro is mandatory for every field that must carry the QA feedback hook or show
  a server-side field error; every form control, macro or not, MUST keep the hooks the page scripts find it by —
  its Struts model path as `name` (`fieldsValidation.js`, `autoSave.js`), `div[listname]` on a list component and a
  `label[for="<name>"]` whose `for` equals that Struts name, not an element id (`fieldsValidation.js`); a namespace component is allowed for controls that need none of
  this. (Corrected at design, 2026-12-02: `autoSave.js` serializes the whole form and does not read macro markup —
  `design.md` P-4, DD-6.)
- **DLB-FN-008 — Page shell.** §5.1 MUST describe the shell the code renders today — top bar, brand header, main
  menu, phase selector, footer, floating help — and MUST NOT name an element the shell templates do not render.
- **DLB-FN-009 — Responsive behaviour.** §9 MUST list the breakpoints of the shared redesign layer
  (`marlo-redesign.css`) and the 1500px page cap, leaving each screen's own breakpoints to the §8 namespace map, and
  MUST keep the product stance that phones are not a primary data-entry target, describing the narrow-screen rules
  as graceful degradation (owner decision Q-4).
- **DLB-FN-010 — Decisions and gaps.** §12 MUST record the redesign's design decisions with their Jira keys, and the
  owner decisions of this spec; §13 MUST close gap #1 (tokens implicit) and keep every other gap that is still open.

### Functional — what AKILI reads from `design.md`

- **DLB-FN-011 — Page mode per screen.** §4 Screen Inventory MUST list every routed screen (the derivation rule of
  `design.md` DD-2), drop entries for files that do not exist, and become a table with one row per screen and a page
  mode per row: Operate for forms, lists, admin, superadmin and login; the home dashboard is Operate only if it has
  an action of its own (`design.md` DD-2 rule 4), otherwise Read; Read for the Power BI page, glossary and legal
  information; no Persuade or Experience rows (owner decision Q-7; home dashboard amended at execute, 2026-12-02).
  The help guide is a floating panel, not a screen, so it has no row (`design.md` DD-2).
- **DLB-FN-012 — Primary CTA per Operate screen.** Every Operate row MUST carry a `Primary CTA` selector or
  attribute naming its main action: `button[name="save"]` on every screen with a save control; on an Operate screen
  without one, a selector for the action the owner confirmed at the inventory pause (`design.md` DD-2). An Operate
  row MUST NOT carry `—`; a screen with no action of its own is Read. Read rows carry `—`.
- **DLB-FN-013 — Design Waivers.** §12 MUST contain a *Design Waivers* list with the columns Rule, Scope, Reason,
  Approver, Date, and no rows until a waiver is approved.
- **DLB-FN-014 — Clause IDs.** Every approved clause of `design.md` MUST start with a stable ID `<section>-<nn>`,
  backfilled in document order (owner decision Q-6). IDs MUST be unique and MUST NOT be reused once retired: a
  retired ID is listed in a *Retired clause IDs* register in §12 and never assigned again.
- **DLB-FN-015 — Viewports.** §9 MUST declare `desktop`, `mobile` and the short-height pair as `WxH`.

### Functional — companions and references

- **DLB-FN-016 — Redesign runbook.** A new `reports/ai-context/redesign-screen-pattern.md` MUST give the
  step-by-step recipe for a redesigned screen: namespace, `global.css` resets, token use, component anatomy, save
  bar, dialog, focus and reduced-motion rules, cache-busting, and the reference screens. It MUST defer to
  `design.md` for tokens and rules rather than restating their values.
- **DLB-FN-017 — Composition map.** `reports/ai-context/frontend-composition-map.md` MUST describe the redesign layer
  and point to the runbook; its "reuse `forms.ftl`" note MUST match DLB-FN-007.
- **DLB-FN-018 — Pointer sweep.** `docs/prd.md` §9 #8 MUST point to the section of `design.md` that holds the
  per-program visual identity question; `docs/trd/trd.md` §6.1 MUST name the redesign layer and §6.4 (`trd.md:364`)
  MUST state the macro rule of DLB-FN-007 instead of "extend existing macros before introducing new components"; the
  `CLAUDE.md` row
  for UI work MUST name the runbook.

### Non-functional

- **DLB-NF-001 — Every claim cites the code.** Every token, path, selector, breakpoint and count the new text states
  MUST match `origin/staging` at execute time, with a `file:line` or a command recorded in `execution.md`.
- **DLB-NF-002 — Section numbers stay.** Sections §1 to §13 of `design.md` MUST keep their numbers and titles; new
  content goes in subsections. Every external citation listed in `design.md` of this spec MUST still resolve.
- **DLB-NF-003 — Documentation only.** The diff MUST NOT change any file under `marlo-web/`, `marlo-data/`,
  `marlo-utils/` or `marlo-core/`.
- **DLB-NF-004 — Writing.** English; `cognitive-doc-design` (rules first, tables over prose); no code snippets in
  `design.md` beyond selectors and token names.
- **DLB-NF-005 — Derived files untouched.** No root `DESIGN.md` or `PRODUCT.md` is created or edited by hand.

### Defect classes and their gates

| Defect class | Gate | Automated? |
|---|---|---|
| A cited token, path, selector or breakpoint does not exist or has another value | A verification script over the new text: every backticked path exists, every `--marlo-*` name exists in `marlo-redesign.css` with the stated value, every selector is found in its stated stylesheet or FTL | Yes |
| A section citation from another document breaks | `grep` of the citers listed in `design.md` against the new section titles | Yes |
| An inventory row lacks a mode or CTA, or an Operate row carries `—` | A table check over §4 | Yes |
| Clause IDs duplicated, malformed, missing, or a retired ID reused | A script over `design.md` and its §12 register | Yes |
| A `Primary CTA` selector is not the screen's real main action | `grep` the selector in the screen's FTL proves presence only; the rendered first-visit check needs the running app | **No** — substituted by the owner's review at the HITL pause; accepted risk until `/akili-audit design` runs on a live instance |
| Guidance is wrong or misleading although every citation resolves | Owner review at each phase gate | **No** — human check |
| Application code changed by mistake | `git diff --name-only` over this epic's commits (subject prefix `[SPEC:epic/design-language-baseline]`) limited to `docs/`, `reports/`, `CLAUDE.md` | Yes |

## 4. Out-of-Scope

- Any CSS, FTL, JS or Java change, including migrating the palette copies onto `--marlo-*`.
- New tokens or changed token values.
- Dark mode (§11 stays "light theme only").
- Generating `DESIGN.md` / `PRODUCT.md` with Impeccable.
- The per-program visual identity decision (§13 #3 stays open).
- Running `/akili-audit design` or the first-visit pass on a live instance.

## 5. Personas Affected

| Persona | Effect |
|---|---|
| AI agents building UI | Read one authority that matches the code, plus a runbook |
| Developers (IBD) | Same; a clear rule for when a `customForm` macro is required |
| AKILI design gate (`/akili-validate`, `/akili-audit design`) | Finds page modes, CTAs, waivers, clause IDs and viewports where it looks for them |
| End users | No direct effect |

## 6. Acceptance Criteria

- **AC-001** (FN-001, FN-002, NF-001) — Given the amended §7, when every `--marlo-*` name it lists is looked up in
  `marlo-redesign.css` on `staging`, then each exists, and the category count and font weights match the file and
  `header.ftl`. AND IT MUST cite the `:root` lines.
- **AC-002** (FN-003) — Given the rule clause, when an agent reads it, then it states token use, one namespace, and
  class-weight resets. BUT it must NOT permit a screen-local palette.
- **AC-003** (FN-004) — Given §13, then it lists `ptn`, `dlf`, `dlv`, `cpi` and `opi`; each of `ptn`, `dlf`, `dlv`
  and `opi` with one divergence quoted with both values and both `file:line`s; `cpi` as a copy with no divergence
  yet, naming `--cpi-soft` as its one value without a shared token; and states the copies are frozen.
- **AC-004** (FN-005, FN-006) — Given §8, then each listed component and each namespace row names a stylesheet and
  selector that exist on `staging`.
- **AC-005** (FN-007) — Given §5.2 and §8, then the `forms.ftl` rule names what makes the macro mandatory (the QA
  feedback hook, server-side field errors) and the `name` requirement that `fieldsValidation.js` and `autoSave.js`
  depend on, plus `div[listname]` and `label[for="<name>"]`. BUT it must NOT keep the unconditional "all inputs" wording anywhere in `design.md`, AND IT MUST NOT
  present `autoSave.js` as a reader of macro markup.
- **AC-006** (FN-008) — Given §5.1, when each element it names is searched in the shell templates, then each is
  rendered by them. BUT it must NOT name a language selector unless one is found.
- **AC-007** (FN-009, FN-015) — Given §9.3, then every breakpoint it lists appears in `marlo-redesign.css`, the phone
  stance sentence is unchanged in meaning, and four viewports are declared as `WxH`.
- **AC-008** (FN-011, FN-012) — Given §4, when the table is checked, then every row has a mode from
  {Operate, Read}, every Operate row has a non-`—` CTA selector, every Read row has `—`, every screen with a save
  control has `button[name="save"]`, every other Operate CTA is the owner-confirmed selector, and each CTA is found in
  that screen's FTL or its includes.
- **AC-009** (FN-013) — Given §12, then a *Design Waivers* heading exists with exactly the five columns and no rows.
- **AC-010** (FN-014) — Given `design.md`, when the clause-ID script runs, then every ID is unique, well formed and
  prefixed by its enclosing section, and no active ID appears in the §12 *Retired clause IDs* register. (Document
  order is required of the backfill only; a clause added later takes the next free counter of its section.)
- **AC-011** (FN-016, FN-017) — Given the runbook and the composition map, then the runbook covers every step listed
  in FN-016 and cites `design.md` clause IDs instead of token values, and the map points to it.
- **AC-012** (FN-018, NF-002) — Given the pointer sweep, when every citer recorded in `design.md` of this spec is
  re-read, then each still names a section that holds what it claims. The `retire-covid19-impact-section` citation of
  "line 161" and §4 (the retire-covid19 citers), already stale before this spec, are excluded (`design.md` §14).
- **AC-013** (NF-003, NF-005) — Given the diff of this epic's commits (subject prefix
  `[SPEC:epic/design-language-baseline]`), then no file outside `docs/`,
  `reports/` and `CLAUDE.md` is touched, and no root `DESIGN.md` or `PRODUCT.md` appears.

## 7. Constitutional Compliance Checklist

- [x] Phase replication — not applicable: no data path.
- [x] Save validation — not applicable: no save path.
- [x] Permissions — not applicable: no action.
- [x] Specificity — not applicable: no flag.
- [x] Migrations — not applicable: no schema change.
- [x] i18n — not applicable: no user-facing string.
- [x] License header — not applicable: no Java file.
- [x] Code style — not applicable: no code.
- [x] REST — not applicable.
- [x] Audit — not applicable.
- [x] Dependency floors — untouched.
- [x] Branching — `docs/design-language-baseline` (renamed from `docs/akili-spec-hygiene` on 2026-12-03), from `staging`, merging into `staging`.
- [ ] **Constitutional change process — deliberate deviation:** epic spec and Decision Log entry are present; the
      two-reviewer review is waived by the owner (Decision Log 2026-12-02).

## 8. Open Questions

1. Q-5 of the proposal: are the Claude Design canvases named in the CSS headers reachable for citation? Optional;
   the code stays the reference.

## 9. Decision Log

- 2026-12-02 — **No Jira ticket.** — Owner: documentation-only work is not tracked in Jira.
- 2026-12-02 — **No external reviewers; deviation from `CLAUDE.md` *Constitutional change process*.** — Owner: "es
  más para desarrollo". The owner's approval at each phase gate is the only review. Recorded so `/akili-audit`
  reads it as intentional.
- 2026-12-02 — **`forms.ftl` rule by purpose (option B).** — The macro matters because of what it emits: the QA
  feedback hook and the server-side field error; screens that keep that markup (`deliverableForm.css:1-6`) work,
  and screens that do not lose the QA icon and the field error silently. (Corrected at design: the proposal also
  named `autoSave.js`, which serializes the whole form and only needs each control's `name` — `design.md` P-4.) A rule tied to that purpose replaces one the redesign already broke
  (`projectPartners.ftl`: 31 raw controls, 8 `customForm` calls).
- 2026-12-02 — **Phones stay secondary.** — The 767px rules make pages degrade gracefully; they do not make MARLO a
  phone data-entry product.
- 2026-12-02 — **Clause IDs backfilled in this spec.** — One pass inside a reviewed spec costs less than a second
  constitutional change later.
- 2026-12-02 — **Judgment Day round 1 corrections approved by the owner ("si").** — `judgment.md` JD-1 to JD-9,
  JS-10 to JS-12, JC-1, SS-1 and the shared warnings are applied. Owner decisions taken with it: (1) `cpi` is a frozen
  copy with no divergence yet (DD-10); (2) forms without a save control get their real action as CTA or become Read,
  each confirmed by the owner at the inventory task's pause (DD-2); (3) the DD-6 rule with corrected readers is
  confirmed — `autoSave.js` and `fieldsValidation.js` are hook readers, not macro readers, and every control keeps
  `name`, `div[listname]` and `label[for="<name>"]`; (4) the split-severity findings are fixed in the same round.
- 2026-12-02 — **Judgment Day round 2 corrections approved by the owner ("1").** — R1-1 to R1-4 and the round-1
  re-judgment warnings are applied. Owner decision taken with it: the 5 routed error pages are excluded from the §4
  inventory (not work screens, no action), so the universe is 136 screens.
- 2026-12-02 — **Execute-time amendment of FN-011: the home dashboard follows DD-2 rule 4.** — Owner ("sigue con lo
  recomendado", T02 pause). `crp/views/home/dashboard.ftl` has no action of its own: its only control is the
  navigation button `#scheduleJump` (`dashboard.ftl:263`). FN-011 named it Operate while FN-012 and DD-2 make such a
  screen Read; the clause now defers to DD-2 rule 4, and the home dashboard is Read in §4. Closure sweep: forward —
  "home dashboard" appears elsewhere only in `proposal.md` Q-7 (historical record of the approved proposal, not
  edited); backward — FN-011 is cited by `tasks.md` §9 (row FN-011/AC-008, unaffected) and AC-008 (mode set
  {Operate, Read}, unaffected).
- 2026-12-02 — **Page modes: Operate by default, Read for BI, glossary and legal information; no Persuade.** — MARLO has no marketing
  surface; the Operate first-visit check catches defects MARLO has shipped (A2-2595, the help button covering
  Save). The Power BI page has no action of its own, so as Operate it would read `Unevaluated` forever.
