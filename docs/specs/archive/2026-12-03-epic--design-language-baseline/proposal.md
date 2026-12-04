# Design language baseline — Proposal

> **Answer first.** `docs/ux-ui/design.md` is the single design authority, but it describes MARLO as it looked before
> the August 2026 redesign. It says there is no token system and that the type is Helvetica/Arial. In the code, 65
> `--marlo-*` tokens, Figtree, and about ten redesigned screens have shipped since A2-2398. Agents that read the
> baseline build to a look that no longer exists. Five of the redesigned screens re-declare the palette in local
> variables, and the copies have already drifted from the shared tokens.
>
> It also lacks what AKILI's design commands read from the authority: a page mode and Primary CTA per screen, a
> Design Waivers list, stable clause IDs and declared viewports.
>
> This epic amends `design.md` in place so the baseline matches the shipped redesign and carries those AKILI
> elements. It also adds an operational
> runbook for building a redesigned screen and refreshes the composition map. It changes no code. Because
> `design.md` is constitutional, the epic needs a Decision Log entry and the review `CLAUDE.md` requires before it
> lands in `staging`.

## 1. Document Control

| Field | Value |
|---|---|
| Spec Path | `epic/design-language-baseline` |
| Slug | `design-language-baseline`, derived from the free-text argument (the argument opened with `epic/design-language-baseline` followed by a paragraph of intent) |
| Type | Change |
| Deliverable | software (documentation-only: the artifact is the constitutional UI/UX baseline, not code) |
| Stack (detected) | `Java (pom.xml, marlo-parent/pom.xml, marlo-web/pom.xml) — no packaged skill`. The only `spring-boot` matches in `marlo-web/pom.xml:355` and `marlo-parent/pom.xml:134,709` sit inside XML comments, which detection strips. `CLAUDE.md` *Skill Map* already records the stack as Java 17 / Struts 2 / FreeMarker, not Spring Boot. No `package.json` at the root; `marlo-web/bower.json` and `marlo-web/Gruntfile.js` match no row |
| Status | **Approved** by the owner, 2026-12-02 ("si"), with Q-1 to Q-7 decided in § 12 |
| Approval Mode | gated |
| Owner | Kenji Tanaka (IBD) |
| Requirement source | Owner request in conversation, 2026-12-02: "revisemos si tenemos documentacion de contexto para el front de marlo y linea de diseno", then "tambien revisa si existe informacion de contexto desactualizada", "tambien revisa si akili dice como documentar esto" and "si, arranca con el epic". The audit run in that conversation is the evidence base for § 3. Jira ticket: **not given yet** (asked in the report) |
| Visual source | The shipped code is the source; see § 8 |
| Constitutional | Yes. `CLAUDE.md` *Constitutional change process* lists `docs/ux-ui/design.md`: epic spec, Decision Log entry in `requirements.md`, review by the IBD team lead plus one of PMU, QA or Tech lead, then `staging` |
| Jira | None, by owner decision (2026-12-02): documentation-only work is not tracked in Jira ("como es solo documentación no necesita ticket de jira") |
| Reviewers | None beyond the owner, by owner decision (2026-12-02): "tampoco revisores, es más para desarrollo". This departs from the two-reviewer rule above; `/akili-specify` records it as a Decision Log entry |
| Depends on | none |
| Parallel-safe | yes. No active spec edits `docs/ux-ui/design.md`, `reports/ai-context/frontend-composition-map.md` or `marlo-redesign.css` |
| Branch | `docs/akili-spec-hygiene`, created with `--no-track` from `origin/staging` `f5cbb901e6` in the worktree `../MARLO-akili-docs`, shared with the AKILI documentation clean-up by owner decision (2026-12-02: "haz todo esto en una misma rama"). Another agent holds the main checkout on `feature/session-timeout-improvements` (`CLAUDE.md` *Concurrency*: one AKILI session per checkout) |
| Date | 2026-12-02 |

## 2. Intent

An agent or developer who opens the UI baseline should learn how MARLO screens look and are built today. That means
the tokens, the type, the component anatomy, the breakpoints and the rule for new screens. Each of those should be
learned from the document, not by reverse-engineering the CSS of whichever screen they happen to open first.

## 3. Problem / Current Behavior

### 3.1 The baseline contradicts the shipped code

| `design.md` says | The code has | Evidence (read 2026-12-02 on `origin/staging` `f5cbb901e6`) |
|---|---|---|
| §7: "MARLO does not have a formal design-token system today" | A single `:root` block with 65 `--marlo-*` tokens: font, brand, text and surface neutrals, borders, top bar, five status families with solid variants, six radii, five shadows | `marlo-web/src/main/webapp/global/css/marlo-redesign.css:13-112` |
| §7.2: Typography is "Helvetica / Arial fallback stack, base size ~14px" | Figtree 400/500/600/700 loaded from Google Fonts on every page | `WEB-INF/global/pages/header.ftl:39-41`; token `--marlo-font-sans` at `marlo-redesign.css:15` |
| §7.1: source files are `global.css` and widget skins | `marlo-redesign.css` is loaded after `global.css` to override it, and is not listed | `header.ftl:44,50-51` |
| §13 #1: "Design tokens are implicit … deferred to a future `enhancement/design-tokens/` spec" | Tokens are explicit and already extended by a spec: `homepage-schedule` ADR-6 added four tokens to the same `:root` | `homepage-schedule` `design.md` §2 and ADR-6 (archived 2026-12-02 to `docs/specs/archive/2026-12-02-enhancement--homepage-schedule/`) |
| §8, §8.4: the component inventory is `forms.ftl` plus `global/macros/`; new components go there | Every redesigned screen carries its components as CSS under its own namespace: buttons, chips, tags, notes, cards, a sticky save bar, toasts, and dialogs with a brand-filled header and a 16px radius | `crp/css/projects/projectPartners.css:56-240,816-870,1002-1040` |
| §7.2 and §5.2: "All inputs MUST go through the `forms.ftl` macros" | `projectPartners.ftl` renders 31 raw `<input>`/`<select>`/`<textarea>` against 8 `customForm.` calls | `grep -c` on `WEB-INF/crp/views/projects/projectPartners.ftl` |
| §9: Bootstrap default breakpoints; phone is not a primary use case | The redesign layer defines 767px, 992px and 1335px; the main menu turns into a hamburger below 992px; the redesigned forms add 767px and 991px rules | `marlo-redesign.css:433,594,603,752`; `deliverableForm.css:1540,1762,2292` |
| §12: no redesign decisions recorded | The redesign shipped through A2-2398 (global chrome), A2-2437 (OPI), A2-2439 (contribution), A2-2440 (partners), A2-2607 (deliverables) and A2-2613 (innovations) | file header comments of each CSS file listed in § 3.2 |
| §5.1: the header has a language selector; the footer has version, licence and language switch | `UNVERIFIED — confirm at source before relying on it`: no language selector was found in `header.ftl` or `main-menu.ftl`, and the footer was restyled as link columns (`marlo-redesign.css` §5, line 1333). To confirm on screen at specify time | — |

### 3.2 The redesign has no shared contract, so the screens drifted

| Namespace | Screen | Tokens | Evidence |
|---|---|---|---|
| `.prq` | Institutions review and partner request page | consumes `var(--marlo-*)` | `global/css/superadmin/marloInstitutions.css:1-13` (164 uses); `global/css/partnersSave.css:1-6` (62 uses) |
| `.phaseCycles` | Planning / Reporting cycles | consumes `var(--marlo-*)` | `crp/css/admin/crpPhases.css:1-14` (120 uses) |
| `.clustersPage` | Projects / clusters list | consumes `var(--marlo-*)` | `crp/css/projects/projectsList.css:1-7` (116 uses) |
| home dashboard | Home | consumes `var(--marlo-*)` | `crp/css/home/dashboard.css` (193 uses) |
| `.ptn` | Project partners (A2-2440) | local copy `--ptn-*`, 30 variables | `projectPartners.css:9-41` |
| `.dlf` / `.dlv` | Deliverable form and list (A2-2607) | local copies `--dlf-*`, `--dlv-*`, 29 each | `deliverableForm.css:20-48`; `deliverableList.css` |
| `.inf` / `.inv` | Innovation form and list (A2-2613) | reuse `.dlf` / `.dlv` | `innovationForm.css:1-6`; `innovationList.css:1-6` |
| `.cpi-page` | Contribution to performance indicators (A2-2439) | local copy `--cpi-*` | `crp/css/projects/projectContributionCrpRedesign.css:1-6` |
| `.opi-page` | Overall performance indicators (A2-2437) | local copy `--opi-*` | `crp/css/impactPathway/outcomes.css:372-382` |

The local copies have drifted from the shared tokens. For example, `--ptn-danger` and `--dlf-danger` are `#B03028`
while `--marlo-danger-text` is `#b03a18`, and `--ptn-warn-bg` and `--dlf-warn-bg` are `#FDF3E4` while
`--marlo-warning-bg` is `#fef6e7` (`projectPartners.css:28-32`, `deliverableForm.css:39-43`,
`marlo-redesign.css:57-79`). The baseline gives no rule for which to follow, so each new screen picks one.

### 3.3 What AKILI expects of `design.md` and is missing

`/akili-constitution` Step 4 and `impeccable-bridge` → *Design source of truth* name what the design authority
must carry so `/akili-specify`, `/akili-validate` (design gate) and `/akili-audit design` can read it. The 13-section
structure is already right; these five elements are absent (grep of `docs/ux-ui/design.md`, 2026-12-02: no match
for `page mode`, `Persuade`, `Operate`, `Primary CTA`, `Waiver`, a `WxH` viewport or a `<n>-<nn>` clause ID):

| Expected element | Where | Consumer | Today |
|---|---|---|---|
| Page mode per screen (Persuade, Operate, Read, Experience) | §4 Screen Inventory | design gate decides which screens get the first-visit pass | §4 is a bullet list of `.ftl` files |
| `Primary CTA` column: a selector or attribute per Persuade / Operate screen, `—` when none | §4 Screen Inventory | first-visit pass identifies the CTA from it before guessing | absent |
| *Design Waivers* list: Rule, Scope, Reason, Approver, Date | §12 Design Decisions | detector findings match against it (`waived (design.md)`) | absent |
| Stable clause IDs `<n>-<nn>` on approved clauses, backfilled in document order | every section | waivers and findings cite a clause instead of a line number | absent |
| Viewports `desktop`, `mobile` and the short-height pair as `WxH` (optional) | §9 Responsive Behavior | scan matrix and first-visit pass; defaults `1280x800`, `390x844`, `1366x768`, `375x667` apply when absent | Bootstrap breakpoint names only |

`PRODUCT.md` / `DESIGN.md` at the root are **derived** views that Impeccable generates from the authority; they are
never hand-written, so they stay out of scope (§ 6).

### 3.4 Other context documents

| Document | State |
|---|---|
| `reports/ai-context/frontend-composition-map.md` | Flows A to C still match the code (`dashboard.ftl:22-25`, `powb_financialPlan.ftl:16-76`, `portfoliosManagement.ftl:16-66`). It has no redesign layer, and its rule "reuse `forms.ftl` before raw HTML" no longer describes how redesigned screens are built |
| `reports/ai-context/relations-popup-pattern.md`, `EXPANDABLE_BLOCKS_AGENT_INSTRUCTIONS.md` | Current: every referenced path exists |
| `docs/trd/trd.md` §6.1 | "Styling: custom CSS over Bootstrap" — true, but silent on the redesign layer |
| `docs/prd.md` §9 #8 | Points to `design.md` §12 for per-program visual identity; the open question lives in §13 #3 |

## 4. Proposed Outcome

- `design.md` describes the shipped design language: the tokens as the source of truth for colour, type, radius and
  elevation, the redesigned component anatomy, the page shell, and the breakpoints.
- `design.md` says what a **new** screen must do: consume `var(--marlo-*)`, scope under one namespace, and reset
  `global.css` at class weight. The local palette copies are recorded as known debt with their drift, not erased.
- A runbook in `reports/ai-context/` gives the step-by-step recipe for building a redesigned screen, with pointers
  to the reference implementations.
- Every section number other documents cite stays where it is, so no citer breaks.
- `design.md` carries what AKILI's design commands read from it: a page mode and Primary CTA per screen, a
  Design Waivers list, stable clause IDs and declared viewports (§ 3.3).

## 5. Scope

| # | In scope |
|---|---|
| S-1 | Amend `docs/ux-ui/design.md` in place: §5.1 shell, §5.2 composition rule, §7 tokens (rewritten from `marlo-redesign.css`), §8 component inventory (redesign components and per-screen namespaces), §9 breakpoints, §12 decisions, §13 gaps (close #1, record the token-copy debt), header metadata |
| S-2 | New runbook `reports/ai-context/redesign-screen-pattern.md`: namespace and scoping, the `global.css` resets every redesigned screen repeats, token consumption, component anatomy, save bar, dialog, focus and reduced-motion rules, cache-busting, reference screens |
| S-3 | Refresh `reports/ai-context/frontend-composition-map.md` with the redesign layer and a pointer to S-2 |
| S-4 | Backward closure sweep (KZ auth-flow-1): fix pointers that the amendment makes wrong — `docs/prd.md` §9 #8 (§12 → §13), `docs/trd/trd.md` §6.1 styling line, and the `CLAUDE.md` *When to consult* row for UI work so it names S-2 |
| S-5 | Verify every token, path, line and breakpoint the new text cites against `origin/staging` at execute time |
| S-6 | Turn §4 Screen Inventory into a table with a page mode and a `Primary CTA` selector per screen (§ 3.3) |
| S-7 | Add the *Design Waivers* list under §12, with its five columns and no rows until a waiver is approved |
| S-8 | Give every approved clause a stable `<n>-<nn>` ID, backfilled in document order (see Q-6) |
| S-9 | Declare the `desktop`, `mobile` and short-height viewports as `WxH` in §9, from the breakpoints the redesign uses |

## 6. Non-Goals

- **No CSS or FTL change.** Migrating `ptn`, `dlf`, `dlv`, `cpi` and `opi` onto `--marlo-*` is a separate,
  code-bearing spec; this epic records the debt and the rule for new work.
- **No new tokens and no value changes.** The document describes what ships; it does not redesign.
- **No dark mode.** §11 stays "light theme only" (`design.md:448-452`); no `prefers-color-scheme` rule exists in
  `marlo-web` CSS (grep, 2026-12-02).
- **No generated `DESIGN.md` / `PRODUCT.md`.** Impeccable's derived files can be generated later from the amended
  authority (`impeccable-bridge` → *Design source of truth*).
- **No renumbering of `design.md`.** See R-2.
- **No per-program visual identity decision** (§13 #3 stays open).
- **Not the session-timeout modal** on `feature/session-timeout-improvements`; it is in flight elsewhere.

## 7. Affected Users, Systems, And Specs

| Affected | How |
|---|---|
| AI agents and developers building UI | Read the amended baseline and the runbook before styling a screen |
| `/akili-specify`, `/akili-validate`, `/akili-audit design` | Read `design.md` §7, §9 and the screen inventory as the design authority (`impeccable-bridge` → *Design source of truth*) |
| Specs citing `design.md` by section | `domain/projects` (§3.1, §4.4, §6.1, §6.3), `domain/ai-services` (§2, §4, §5, §9), `changes/retire-covid19-impact-section` (§4), `changes/center-email-otp-login` (§7, §10, §11), template `general-setup/requirements.md` (§3, §6.3). Kept valid by not renumbering |
| `docs/prd.md`, `docs/trd/trd.md`, `CLAUDE.md` | One-line pointer fixes (S-4) |

## 8. Visual Reference

- Source: None. The shipped code is the reference.
- Location: `global/css/marlo-redesign.css` (tokens and global chrome), `crp/css/projects/projectPartners.css`
  (`.ptn`), `global/css/superadmin/marloInstitutions.css` (`.prq`, the cleanest token consumer).
- Notes: the CSS headers name Claude Design canvases as their origin ("MARLO homepage redesign", `MARLO Homepage.dc.html`;
  "MARLO OPI copy"). If those canvases are reachable, specify can cite them; the document still describes the code,
  because the code is what users see.

## 9. Requirement Delta Preview

### ADDED Requirements

- A new screen styles itself with `var(--marlo-*)` tokens; it does not declare its own palette.
- A new screen scopes its CSS under one namespace class and resets the `global.css` element rules it collides with
  (bare `button`, `label`, `del`) at class weight.
- The baseline documents the redesign component anatomy (button variants, chip, tag, note, card, save bar, toast,
  dialog) and names a reference implementation for each.
- The baseline documents the breakpoints the redesign uses (767, 991/992, 1335px) and the 1500px page cap.
- A runbook gives the recipe for building a redesigned screen.

### MODIFIED Requirements

- §7 changes from "no token system" to "`marlo-redesign.css` `:root` is the token source of truth".
- §7.2 typography changes from Helvetica/Arial to Figtree.
- The "all inputs through `forms.ftl`" rule is restated for redesigned screens (see Q-3).
- §13 #1 closes; a new gap records the local palette copies and their drift.

### REMOVED Requirements

- None. Legacy screens keep `global.css` and Bootstrap; their rules stay documented for them.

## 10. Approach Options

| Option | What | For | Against |
|---|---|---|---|
| **A. Amend in place + runbook** | Rewrite the stale sections of `design.md` keeping section numbers; add the ai-context runbook; sweep pointers | One authority, as `impeccable-bridge` requires; no citer breaks; smallest diff that makes the baseline true | `design.md` grows; §7 and §8 get long |
| B. Separate `docs/ux-ui/design-system.md` | Move tokens and components to a new file that `design.md` delegates to | Shorter `design.md` | Two design files: `/akili-audit` reads `design.md` as the authority, so a delegate is a second source to keep in sync; needs a methodology decision |
| C. `/akili-constitution` Safe Update | Regenerate the UI/UX baseline from a full repository ingestion | Most thorough | Re-ingests far more than the drift found; risks rewriting sections that are still correct; heavier review |

## 11. Recommended Approach

**Option A.** The drift is in known sections, and the evidence for each is already cited above. Amending them in
place keeps the single-authority rule and every existing citation intact. The runbook takes the step-by-step detail
out of `design.md`, so the constitutional document holds rules and the runbook holds recipes.

The epic is one bounded spec, not a family: S-1 to S-4 change together and are reviewed together.

## 12. Risks, Dependencies, And Open Questions

| ID | Risk | Mitigation |
|---|---|---|
| R-1 | The document describes CSS that keeps changing; it goes stale again | §7 names `marlo-redesign.css` `:root` as the source of truth and lists categories, with values only where a rule needs them; S-5 verifies at execute time |
| R-2 | Renumbering would break the section citations listed in § 7 | Keep numbers; add subsections (§7.4, §8.5 …) instead |
| R-3 | Writing the drift as debt could read as approval of the local copies | The rule for new screens is normative; the debt row names the migration as a separate spec |
| R-4 | Constitutional review can stall; the only other epic (`epic/phase-topology`) still reads Draft in all three files despite implementation commits | Track review status in `requirements.md` Document Control; do not execute before Approved |

| ID | Open question | Recommendation |
|---|---|---|
| Q-1 | Jira ticket for this work? | **Decided (owner, 2026-12-02): no ticket.** Documentation-only work is not tracked in Jira |
| Q-2 | Who are the two reviewers (IBD team lead + one of PMU, QA, Tech lead)? | **Decided (owner, 2026-12-02): no external reviewers.** Recorded as a Decision Log exception to the constitutional process at specify time |
| Q-3 | How strict is the `forms.ftl` rule for redesigned screens? | **Decided (owner, 2026-12-02): option B, rule by purpose.** `customForm` macros are mandatory for every field the QA feedback module, `fieldsValidation.js` or `autoSave.js` reads; namespace components are allowed for controls those scripts do not read (search, filters, toggles). Decision Log entry at specify |
| Q-4 | Does the 767px work change the product stance that phones are not a primary data-entry target (`design.md` §9, `prd.md:119`)? | **Decided (owner, 2026-12-02): no stance change.** Phones stay outside the primary data-entry target; the 767px and 991/992px rules are documented as graceful degradation |
| Q-5 | Are the Claude Design canvases reachable for citation? | Optional; the code remains the reference |
| Q-6 | Clause IDs touch almost every line of `design.md`. Backfill them in this epic, or only on the sections it rewrites? | **Decided (owner, 2026-12-02): backfill every clause in this epic**, in document order, per `/akili-constitution` Step 4 |
| Q-7 | Page modes: most MARLO screens are data entry (Operate); which, if any, are Persuade (login, public pages)? | **Decided (owner, 2026-12-02).** Operate by default: every form (Primary CTA `button[name="save"]`), every list, the home dashboard, admin and superadmin (their main action, e.g. Add / New), and login (the sign-in button). Read: the Power BI page, glossary, legal information and help guides (no first-visit pass). No Persuade or Experience screens. No Operate screen declares `—`: a screen with no action of its own is Read. First-visit captures wait for `global.js` to pin `.buttons-content` (~500 ms), or a long form reads a false `below fold` |

## 13. Success Criteria

- Every claim in the amended §5, §7, §8, §9, §12 and §13 cites a file and line that exists on `staging`.
- An agent can build a new redesigned screen from `design.md` plus the runbook without opening another screen's CSS.
- No document that cited `design.md` by section points to the wrong place.
- The two required reviewers have approved, and the spec ends archived under `docs/specs/archive/`.

## 14. Next Step

```text
/akili-specify epic/design-language-baseline
```

Standard depth, with a Decision Log entry for the constitutional amendment and for Q-3.
