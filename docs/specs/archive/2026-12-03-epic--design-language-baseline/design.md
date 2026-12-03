# Design Language Baseline — Design

**Spec ID:** EPIC-DESIGN-LANGUAGE-BASELINE
**Status:** Approved (owner, 2026-12-02) — Judgment Day `APPROVED` after two correction rounds (`judgment.md`)
**Owner:** Kenji Tanaka (IBD)
**Last Updated:** 2026-12-02
**Implements requirements:** DLB-FN-001 … FN-018, DLB-NF-001 … NF-005
**Touches modules:** none (documentation only: `docs/`, `reports/ai-context/`, `CLAUDE.md`)

| Field | Value |
|---|---|
| Design skill | `impeccable-bridge` — skill source **`vendored (4.11.0)`**: `~/.claude/skills/impeccable/SKILL.md` with `UPSTREAM.md` beside it (skill 4.11.0, engine 0.1.30, vendored 2026-11-24). Engine state **`ready (location 2, engine 0.1.18)`** — direct probe `scripts/bin/darwin-arm64/impeccable engine-probe` → `impeccable-engine 0.1.18`, exit 0 (R1-2). *Verify:* Copy `/Users/ktanaka/.claude/skills/impeccable`; Home `/Users/ktanaka`; Other copies `/Users/ktanaka/.agents/skills/impeccable` (no `UPSTREAM.md`, version 4.8.0); copy reads **modified** — the binary is not listed in `UPSTREAM.md`, and `scripts/VERSION` says 0.1.30 while the binary reports 0.1.18. No launcher or detector step runs in this spec |
| Environment class | **ENV-2** for every MARLO web screen — evidence: a coherent token layer in `marlo-redesign.css:13-112` (`design-routing.md` → *Environment classification*, row 3) |
| Stack | Java / Struts 2 / FreeMarker — `none — project conventions` (`CLAUDE.md` *Skill Map*: no packaged frontend stack skill applies) |
| Verified at | `572c8578c4` (docs-only commits on top of `origin/staging` `f5cbb901e6`; application code identical) |

## 1. Architecture Summary

Nothing executes. The "architecture" is where each fact lives so it has exactly one owner:

```
docs/ux-ui/design.md                     the authority: rules (with clause IDs), token categories,
  §4 inventory · §5 shell · §7 tokens      screen inventory with page mode + CTA, waivers, retired IDs,
  §8 components · §9 responsive · §12/13   viewports
        ▲ cites values from                     ▲ is cited by
marlo-redesign.css :root (values)        reports/ai-context/redesign-screen-pattern.md (recipe)
reference stylesheets (anatomy)          frontend-composition-map.md · prd §9 · trd §6.1, §6.4 · CLAUDE.md
```

Rules live in `design.md`; token **values** live in the CSS (cited, not copied, except where a rule needs one);
step-by-step recipes live in the runbook, which cites clause IDs. This split keeps the baseline from going stale
again (proposal R-1).

## 2. Module Footprint

| File | Change | Requirements |
|---|---|---|
| `docs/ux-ui/design.md` | Amended in place: header, §4, §5.1, §5.2, §7, §8, §9, §12, §13; clause IDs across all sections | FN-001 … FN-015, NF-002 |
| `reports/ai-context/redesign-screen-pattern.md` | **New** runbook | FN-016 |
| `reports/ai-context/frontend-composition-map.md` | New "Redesign layer" section; `forms.ftl` note aligned | FN-017 |
| `docs/prd.md` | §9 #8 pointer | FN-018 |
| `docs/trd/trd.md` | §6.1 *Styling* line; §6.4 macro rule (`trd.md:364`) aligned with DD-6 | FN-018 |
| `CLAUDE.md` | *When to consult* UI row | FN-018 |
| `docs/specs/epic/design-language-baseline/tools/check-baseline.sh` | **New** verification script (spec-local, not shipped) | NF-001, DD-9 |
| `docs/specs/epic/design-language-baseline/tools/inventory.tsv` | **New** §4 derivation inventory, T02 deliverable (spec-local, not shipped) | FN-011, FN-012 |
| `docs/specs/epic/design-language-baseline/judgment.md` | **New** `judgment-day` dual-review record (spec-local, not shipped) | — |

No file under `marlo-web/`, `marlo-data/`, `marlo-utils/`, `marlo-core/` changes (NF-003). The `.agents/` personas
restate the old macro rule (`implementer.md:62`, `reviewer.md:111`); they are shared files outside this spec's
scope, so their alignment is recorded as a pending item for `staging` (§14), not edited here (SS-2).

## 3. Data Model Changes

Not applicable — no schema, no data.

## 4. API / Action Surface

Not applicable — no action or endpoint.

## 5. Frontend Composition (of the documents)

### 5.1 `design.md` section map

Top-level section numbers and titles stay (NF-002 covers §1–§13; subsection titles may change). New material goes
into subsections.

| Section | Today | After |
|---|---|---|
| Header | v1.0, 2026-04-30 | v1.1, 2026-12-02, "amended by `epic/design-language-baseline`" |
| §1 Principles | numbered 1–10 | same principles, each with a clause ID (DD-3) |
| §4 Screen Inventory | bullet list, 13 areas, ~103 entries; one entry for a file that does not exist | 13 area subsections plus a new §4.14 *Shared pages* (login, glossary, legal information, partner request page), each a table: Screen · Page mode · Primary CTA · Notes (DD-2). The rows are **derived**, not carried over: 136 screens (141 routed views minus the 5 error pages, P-19). The ghost row `superadmin/marloInstitutions.ftl` is **removed**; the existing §4.12 row `admin/marloInstitutions.ftl` gets kaizen P7's note — "the only partner-request review screen; body `global/views/partnerRequests/reviewBody.ftl`" (P-20, P7 absorbed) |
| §5.1 Shell layout | names a language selector and a version/licence footer | the shell as rendered by the shell template set (P-25): top bar with the Global Unit switcher, brand header, main menu (hamburger below 992px), user menu, phase selector (from `main-menu.ftl` → `timeline-phases.ftl`), breadcrumb, general messages, footer link columns, floating help; no language selector (P-8) |
| §5.2 Composition rules | "MUST first try a macro" | macro rule by purpose (DD-6) |
| §7 Design Tokens | "no formal token system"; Helvetica | §7.1 gains `marlo-redesign.css`; §7.2 becomes two parts: **redesign tokens** — 15 categories with token names, citing `:root` lines (P-1) — and the **legacy rows** (Spacing, Tables, Iconography) kept with clause IDs for screens not yet redesigned; the Form-controls row is amended to the DD-6 rule, since its "All inputs MUST go through the `forms.ftl` macros" is the wording AC-005 removes (R1-3); the Status-colors row is amended to "Bootstrap semantics on legacy screens, `--marlo-*` status tokens on redesigned ones"; new §7.4 *Typography*, §7.5 *Rule for new screens*; §7.3 retitled "Token unification" pointing to the §13 debt. `--marlo-guide-lift` is a layout variable declared outside `:root`, not a token |
| §8 Component Inventory | intro and §8.4 say `forms.ftl` defines the inventory | intro amended to "macros for form fields, redesign components for the rest"; §8.1–§8.3 kept; §8.4 constitutional rule aligned with DD-6; new §8.5 *Redesign components*, §8.6 *Screen namespaces* (with each namespace's own breakpoints) |
| §9 Responsive | Bootstrap names; phone secondary | §9.1 amended: Bootstrap breakpoints govern legacy screens; phone stance kept (Q-4); new §9.3 *Breakpoints of the shared layer* (767, 992, 1335, 1500 cap — `marlo-redesign.css` only; per-screen ones live in §8.6), new §9.4 *Viewports* (DD-7) with the first-visit capture note |
| §12 Design Decisions | 10 rows; one says the phase chip lives in `header.ftl` | phase-chip row corrected to `main-menu.ftl` → `timeline-phases.ftl`; "`forms.ftl` as the single source" row amended to DD-6; redesign rows with their Jira keys (P-26); this spec's owner decisions; new §12.1 *Design Waivers* (empty), §12.2 *Retired clause IDs* (empty) |
| §13 Open Gaps | #1 tokens implicit; #5 waits on #1 | #1 closed with a pointer; #5 reworded (token layer exists, dark mode still out of scope); new gap: palette copies (FN-004, DD-10); others kept. Gap numbers stay (cited as "§13 #3" by `prd.md:259` after FN-018) |

### 5.2 Runbook outline (`redesign-screen-pattern.md`)

1. When to use it (new or redesigned screen) and what to read first (`design.md` §7.5, §8.5).
2. Namespace and scoping — one root class, `box-sizing`, `[hidden]`.
3. `global.css` collisions to reset at class weight — `table` (`global.css:30`), `del` (`:39`), `label` (`:43`),
   `button` (`:683`).
4. Tokens — consume `var(--marlo-*)`; cite clause IDs, never values.
5. Component anatomy — per component of §8.5, the reference selector to copy from.
6. Forms — the DD-6 rule: which fields need a `customForm` macro, and the hooks every control keeps (`name`;
   `div[listname]` for list components; `label[for="<name>"]` carrying the Struts name, not an id).
7. Save bar and autosave — a sticky save bar keeps the `[name="save"]` button with its `.draft` span and the
   `#lastUpdateMessage` element (`autoSave.js:7-8`); the main form stays the first `<form>` on the page
   (`autoSave.js:13,40`); the help button overlap (A2-2595).
8. Dialog — brand header, 16px radius (`prq-dialog`).
9. Accessibility — `:focus-visible`, reduced motion, contrast pairs the tokens already solve.
10. Responsive — the §9.3 shared breakpoints; a screen's own breakpoints go in §8.6.
11. Delivery — cache-bust `?YYYYMMDD` on every edited asset (`.claude/skills/marlo-verify` Gate 3); i18n keys.
12. Reference screens — `prq` (token consumer), `ptn` (save bar, toast, tag), `dlf` (fields kept on `customForm`).

### 5.3 Composition map addition

A "Redesign layer" section after the existing flows: `marlo-redesign.css` loads after `global.css`
(`header.ftl:44,51`); a redesigned screen adds its own stylesheet scoped to its namespace; pointer to the runbook.
"Implementation Notes for AI" item 1 is reworded to DD-6.

## 6. Persistence & Phase Replication Plan

Not applicable.

## 7. Validation & Save Pipeline

Not applicable.

## 8. Permissions & Edit Gates

Not applicable.

## 9. Specificity / Feature-Flag Strategy

Not applicable.

## 10. Integration Points

AKILI's design commands are the consumers: `/akili-validate` design gate and `/akili-audit design` read §4 page modes
and CTAs, §9.4 viewports and §12.1 waivers (`impeccable-bridge` → *First-visit pass*, *Scan matrix*,
*Design Waivers*). No runtime integration.

## 11. Observability

Not applicable. Verification evidence goes to `execution.md`.

## 12. Performance & Scalability

Not applicable.

## 13. Security Considerations

None. The documents carry no credentials, hosts or personal data.

## 14. Backwards Compatibility & Rollout

- Top-level section numbers and titles unchanged, so the citers in P-11 keep resolving.
- **AC-012 scope:** the `retire-covid19-impact-section` citation of "line 161" was already stale before this spec
  (the line now holds another view). It is excluded from AC-012 (the retire-covid19 citers, line 161 and §4): that spec owns its own text, and clause IDs are
  the future fix. AC-012 covers the other citers of P-11.
- **AC-013 scope:** the branch also carries the AKILI documentation clean-up, so the diff-scope gate runs over this
  epic's commits only (subject prefix `[SPEC:epic/design-language-baseline]`).
- **Pending items for `staging`** (shared files outside this spec): align `.agents/implementer.md:62` and
  `.agents/reviewer.md:111` with DD-6. Recorded in this spec's kaizen entry at archive time.
- Rollout is the merge of the branch into `staging`; rollback is a revert of the epic's commits.
- Root `DESIGN.md` / `PRODUCT.md` are not created (NF-005).

## 15. Decision Records

- **DD-1 — Amend in place, keep top-level numbering.** New material goes into subsections. *Rejected:* a separate
  `design-system.md` (a second authority `/akili-audit` would report as drift); renumbering (breaks P-11's citers).
- **DD-2 — §4 is derived, then classified.**
  - **Universe (P-19).** A screen is an `.ftl` under `crp/views`, `global/views` or `global/pages` that includes
    `global/pages/header.ftl` **and** is a Struts result, minus the error pages: 141 routed views − 5 error pages
    (`global/pages/error/401`, `403`, `404`, `500`, `privatePage`) = **136** today. Error pages are excluded because
    they are not work screens and have no action. Partials (`buttons-*`, `messages-*`, `menu-*`, `submenu-*`) and the
    two `*_TEMPLATE.ftl` files are excluded. `center/views` is excluded as legacy, as today.
    Globbed entries (`summaries/*`, `studies/*`, `publications/*`, `synthesis/*`, `tip/*`, `powb2019/*`,
    `annualReport2018/*`) become one row per screen — 11 screens for the first five (P-21).
  - **Placement.** Each screen goes in its area's subsection; login, glossary, legal information and the partner
    request page go in a new §4.14 *Shared pages*.
  - **Mode rule (Q-7).** Operate unless the screen has no action of its own; then Read. Read by decision: BI,
    glossary, legal information.
  - **CTA rule.** The CTA cell always holds a selector or attribute (Constitution Step 4); any `file:line` goes in
    Notes. In order: (1) a `name="save"` control in the FTL or an included `buttons-*.ftl` →
    `button[name="save"]`; (2) otherwise a selector for the screen's own main action, found in the FTL (create,
    submit, generate, send…), its `file:line` in Notes; (3) login → `[name="next"]` (`global/pages/loginForm.ftl:275`, P-17); (4) the home and AI
    dashboards → their main action per rule 2. A screen where rules 1–2 find nothing is proposed as Read.
  - **Owner check (JS-10).** Every screen with no save control (P-18 lists the known ones), and
    every screen proposed as Read under the fallback, is listed for the owner at the inventory task's HITL pause
    before the table is written; the owner confirms Operate-with-CTA or Read per row.
- **DD-3 — Clause ID form.** A *clause* is a normative statement: a bullet, numbered item or table row that says
  MUST / MUST NOT / SHOULD / never / always, or states a rule a reviewer can fail. §1 principles are clauses.
  Descriptive prose, inventory rows, §12 decision records and §13 gaps are not (§13 keeps its `#n` numbers, which
  `prd.md` cites). The ID is `<section>-<nn>` in plain text, **without bold**, as the first token of the clause
  text after any list marker (`- 7-05 …`); in a table, in its own first column. *Interpretation:* the Markdown list
  marker stays because removing it breaks rendering; the bridge matches the ID, not its column. Numbered lists
  whose numbers are not cited (§1, §10.1) become bullets.
  - **Ordering.** The backfill assigns IDs in document order. Later, a new clause takes the next free counter of
    its section wherever it is inserted, so counters are unique but need not increase down the page after the
    backfill.
  - **Retirement.** A removed clause's ID moves to §12.2 *Retired clause IDs* with the date and the reason; an ID
    in §12.2 is never assigned again.
- **DD-4 — Token names, not values.** §7.2 lists every category (15, P-1) and its token names, citing `:root`
  lines; a value appears only where a rule needs it (the divergences in §13). *Rejected:* a full value table — it
  would duplicate the CSS and drift.
- **DD-5 — Component references prefer token consumers.** §8.5 names `prq` (`marloInstitutions.css`,
  `partnersSave.css`) wherever it has the component; `ptn` for what `prq` lacks — sticky save bar, toast and tag
  (`.ptn-tag`, `projectPartners.css:162`); `dlf` for fields kept on `customForm` markup (P-13, P-14).
- **DD-6 — `forms.ftl` rule by purpose, readers corrected.** The owner chose option B and confirmed the corrected
  readers on 2026-12-02. A `customForm` macro is **mandatory** for every field that must carry the QA feedback hook
  (`img.qaComment` + `.feedback-flex-items`, read by `feedbackAutoImplementation.js`) or show a server-side field
  error (`s.fielderror`). **Every** form control, macro or not, keeps the hooks the page scripts find it by: its
  Struts model path as `name` (`fieldsValidation.js`, `autoSave.js`), `div[listname]` on a list component, and a
  `label[for="<name>"]` whose `for` equals that Struts `name`, not an element id (`fieldsValidation.js:42,158,213`;
  `forms.ftl` emits `for="${name}"`) (P-3, P-4, P-5, P-23). Controls that need none of
  this (search, filters, toggles) may be namespace components. `autoSave.js` and `fieldsValidation.js` are hook
  readers, not macro readers.
  - **Step 2.3 reversion challenge — "what does removing the unconditional rule break?"** A new screen could render a
    reportable field with raw markup and lose the QA comment icon and the server field error with no failing check —
    what `projectPartners.ftl` shows today (31 raw controls, 8 `customForm` calls). *Addressed:* the rule keeps the
    macro mandatory for exactly those fields, and the runbook lists every hook. No residual breakage.
- **DD-7 — Viewports.** §9.4 declares `desktop 1280x800`, `mobile 390x844`, short-height `1366x768` and `375x667` —
  the bridge's defaults, made explicit. They straddle the shared layer's thresholds: 992px (hamburger,
  `marlo-redesign.css:594,752`), 1335px (`:603`) and the 1500px cap (`:124`), and 767px for the mobile pair. §9.4
  also carries the capture note: a first-visit capture waits for `global.js` to pin `.buttons-content` (about
  500 ms, `global.js:185-187`), or a long legacy form reads a false `below fold`. *Rejected:* `1440x900` — it sits
  between 1335 and 1500 and tests none of the three thresholds below it.
- **DD-8 — Waivers start empty.** No first-visit audit has run, so no waiver has evidence.
- **DD-9 — Spec-local verification script, mapped to every acceptance criterion.** `tools/check-baseline.sh` lives
  in the spec folder and is archived with it. *Rejected:* adding it to `.claude/skills/marlo-verify`.

  | AC | Check |
  |---|---|
  | AC-001 | script: every `--marlo-*` name §7.2 lists as a token exists in `:root` (names §7 marks as layout variables, such as `--marlo-guide-lift`, are exempt); the category headings are exactly the 15 lines of P-1 (a category is a `/* … */` comment preceded by a blank line or by `:root {`); the `:root` line range cited is 13–112; the Figtree weights stated match `header.ftl:41` |
  | AC-002 | owner review at the HITL pause: the §7.5 clause text |
  | AC-003 | script: five namespaces named, each `file:line` resolves and holds the quoted value; owner review of the `cpi` wording (DD-10) |
  | AC-004 | script: every stylesheet path exists, every selector is found in it, and every §8.6 breakpoint is an `@media` value in that namespace's stylesheet |
  | AC-005 | script: no "all inputs" / unconditional macro wording left anywhere in `design.md`, the §7.2 legacy table included; `autoSave.js` not named as a macro reader; the `label[for="<name>"]` hook present; owner review of the rule text |
  | AC-006 | script: every shell element named in §5.1 is found in the shell template set (P-25); no language selector named |
  | AC-007 | script: every §9.3 breakpoint is found in `marlo-redesign.css` (§9.1 keeps Bootstrap's for legacy screens and is not checked); four `WxH` viewports present; owner review that the phone-stance sentence keeps its meaning |
  | AC-008 | script: every §4 row has a mode in {Operate, Read}; no Operate row with `—`; every Read row `—`; every CTA is a selector found in the screen's FTL or its includes; `button[name="save"]` on every screen with a save control, the owner-confirmed action otherwise; every path exists; row count = 136 (P-19) |
  | AC-009 | script: §12.1 heading with exactly the five columns and zero data rows |
  | AC-010 | script: IDs unique; form `<section>-<nn>`; section prefix = enclosing section; no active ID present in §12.2 |
  | AC-011 | owner review: the runbook covers steps 1–12 and cites clause IDs, not values; script: no hex value in the runbook, and `frontend-composition-map.md` links `redesign-screen-pattern.md` |
  | AC-012 | script: each P-11 citer still names an existing top-level section; owner review that each section still holds what the citer claims |
  | AC-013 | script: `git diff --name-only` over the epic's commits limited to `docs/`, `reports/`, `CLAUDE.md`; no root `DESIGN.md` / `PRODUCT.md` |

- **DD-10 — `cpi` is a copy without divergence (owner decision 2026-12-02).** Six of its seven variables equal shared
  tokens apart from letter case; `--cpi-soft #F7F9FB` has no shared counterpart (`projectContributionCrpRedesign.css:25-31`).
  §13 records `cpi` as a frozen copy with no divergence yet, naming `--cpi-soft` as the one value without a token.
  The other four namespaces each carry one quoted divergence (P-6).

## 16. Open Risks

| Risk | Mitigation |
|---|---|
| A CTA selector exists in the FTL but is not what the user sees first | Accepted risk (requirements *Defect classes*); owner review at the HITL pause; settled when `/akili-audit design` runs on a live instance |
| §4 grows to ~136 rows and becomes hard to scan | One table per area; Notes only when needed |
| Clause backfill misses a clause or tags prose | The script checks form and uniqueness; whether a line is a clause is owner-reviewed |
| The redesign keeps moving while the spec executes | NF-001 re-checks every citation at execute time; the final task re-runs the script on the latest `origin/staging` |

## 17. Premise Ledger

**Count:** 26 rows — 26 verified, 0 `UNVERIFIED` (P-17 and P-18 settled by the judges and re-checked).
**Blast-radius triggers:** `consumer` fired (the spec changes contracts other documents cite: `design.md` section
titles and the macro rule) → P-11. `live-path` and `shared-state`: none apply — no code path or runtime state
changes.

| # | Claim | Class | Citation (as run) | Verified at | If false | Settled by |
|---|---|---|---|---|---|---|
| P-1 | `:root` in `marlo-redesign.css` holds 65 `--marlo-*` tokens, lines 13–112, in 15 categories (comment headings at 14, 18, 26, 33, 40, 47, 56, 62, 68, 74, 80, 85, 94, 98, 106; line 91 is a per-token note) | data-env | `sed -n '/^:root/,/^}/p' … \| grep -cE '^\s*--marlo-'` → 65; `grep -n '^:root\|^}'` → 13, 112; headings read at the lines listed (judges A, B) | 572c8578c4 | FN-001 text and AC-001 counts change (Low) | — |
| P-2 | Every page that includes `header.ftl` loads Figtree 400/500/600/700, then `global.css`, then `marlo-redesign.css`; login, glossary and legal information include it | location | `header.ftl:41,44,51`; `login.ftl:8`; `glossary.ftl:11`; `legalInformation.ftl:10` | 572c8578c4 | FN-002 typography statement changes (Low) | — |
| P-3 | `forms.ftl` macros emit `img.qaComment[name]`, `.feedback-flex-items` and `s.fielderror cssClass="fieldError"`; only `feedbackAutoImplementation.js` reads `qaComment` | location | `forms.ftl:10,18,57,62,112,185,347`; `grep -rlE qaComment --include='*.js'` → `crp/js/feedback/feedbackAutoImplementation.js` | 572c8578c4 | DD-6 loses its basis (High) | — |
| P-4 | `autoSave.js` serializes the whole first form and reads `[name="save"] .draft` and `#lastUpdateMessage` | location | `autoSave.js:7,8,13,40` | 572c8578c4 | DD-6 / runbook step 7 change (High) | — |
| P-5 | `fieldsValidation.js` finds inputs by `name` and list components by `div[listname]`, which `forms.ftl` emits | location | `fieldsValidation.js:42,91,96,99`; `forms.ftl:903,986,1052` | 572c8578c4 | DD-6 hook list changes (High) | — |
| P-6 | Five namespaces re-declare the palette — `--ptn-*` 30 (`projectPartners.css:11-40`), `--dlf-*` 29 (`deliverableForm.css:20-48`), `--dlv-*` 29 (`deliverableList.css:10-38`), `--cpi-*` 7 (`projectContributionCrpRedesign.css:25-31`), `--opi-*` 33 (`outcomes.css:380-416`, `:1425`). Divergences: `--ptn-danger #B03028` (`:31`), `--dlf-danger #B03028` (`:42`), `--dlv-danger #B03028` (`deliverableList.css:32`), `--opi-danger #B03028` (`outcomes.css:409`) vs `--marlo-danger-text #b03a18` (`marlo-redesign.css:78`); `cpi` none (DD-10) | data-env | `grep -nE '^\s*--(ptn\|dlf\|dlv\|cpi\|opi)-'` per file; lines read (judges A, B) | 572c8578c4 | FN-004 list and AC-003 change (Low) | — |
| P-7 | Five stylesheets consume `var(--marlo-*)`: `crp/css/home/dashboard.css` 193, `marloInstitutions.css` 164, `crpPhases.css` 120, `projectsList.css` 116, `partnersSave.css` 62 (occurrences) | data-env | `grep -o 'var(--marlo-' <file> \| wc -l` | 572c8578c4 | FN-006 namespace map changes (Low) | — |
| P-8 | No language selector is rendered anywhere under `WEB-INF/global/pages/` | existence | `grep -il 'language\|i18nSelect\|changeLanguage\|locale'` over `global/pages/` → only prose at `legalInformation.ftl:226` (judge B) | 572c8578c4 | §5.1 keeps the selector (Low) | — |
| P-9 | Login, glossary and legal information are absent from today's §4 | existence | `sed -n 111,263p docs/ux-ui/design.md \| grep -iE 'login\|glossary\|legal'` → no hit | 572c8578c4 | DD-2 adds no rows (Low) | — |
| P-10 | Area button templates render the save control as `[@s.submit type="button" name="save" cssClass="button-save"]` | location | `grep -rh 'name="save"' crp/views/*/buttons-*.ftl` → 16 hits | 572c8578c4 | DD-2 CTA rule 1 changes (High) | — |
| P-11 | Citers of `docs/ux-ui/design.md` outside archives: `domain/projects/requirements.md:9` (§3.1, §4.4, §6.1, §6.3); `domain/ai-services/requirements.md:10` (§2, §4, §5); `changes/retire-covid19-impact-section/requirements.md:9`, `design.md:73`, `tasks.md:222` (§4, "line 161" — excluded from AC-012, §14); `general-setup/requirements.md:37,138` (§n, §3, §6.3); `prd.md:259` (§12); `trd.md:364` (§8, restates the macro rule); `trd.md:603` ADR-11 (§11); `.agents/reviewer.md:71` (example `#L45`). Restating the macro rule without citing: `.agents/implementer.md:62`, `.agents/reviewer.md:111` | consumer | ``grep -rnE "ux-ui/design\.md`? ?(§\|\(§\|#L)\|design\.md`? §[0-9]\|ux-ui/design\.md`?\)? ?§" --include='*.md' .`` excluding `archive/` and this spec, hits that cite a spec's own `design.md` dropped (`ai-services/tasks.md:312` and the others); `grep -rnE "extend existing macros\|macro.*before introducing"` over `docs/trd .agents` | 572c8578c4 | NF-002 / AC-012 citer list changes (Low) | — |
| P-12 | Impeccable skill source is `vendored (4.11.0)`; the engine is `ready (location 2, engine 0.1.18)`; a second copy exists at `~/.agents/skills/impeccable` (4.8.0) | data-env | `ls ~/.claude/skills/impeccable/` → `UPSTREAM.md` present (skill 4.11.0); bridge Step 0 table (`impeccable-bridge/SKILL.md:41-42`); `…/scripts/bin/darwin-arm64/impeccable engine-probe` → `impeccable-engine 0.1.18`, exit 0; `find ~/.claude ~/.agents -path '*impeccable/SKILL.md'` → two copies | 572c8578c4 | Header row changes (Low) | — |
| P-13 | `prq` has buttons, field, note, chip, card, dialog, segmented control and badge on shared tokens, and no tag | location | `marloInstitutions.css:370-377,317,123-125,286,163,407,72,229-231`; `grep '\.prq-tag'` → none | 572c8578c4 | DD-5 changes (Low) | — |
| P-14 | Sticky save bars are defined at `projectPartners.css:818-832` (`.ptn-saveBar`) and `outcomes.css:1976` (`.opi-saveBar`), `.cpi-saveBar` in `projectContributionCrpRedesign.css`; the legacy `.buttons-content` is pinned by `global.js` (timer `:185-187`, `setFixedElement` `:198-204`) | location | lines read (judges A, B) | 572c8578c4 | Runbook step 7 changes (Low) | — |
| P-15 | The help button once covered Save (A2-2595) and the layer lifts it | location | `marlo-redesign.css:1508-1517` | 572c8578c4 | §12 row changes (Low) | — |
| P-16 | Shared-layer breakpoints: 767 (`marlo-redesign.css:433,1473,1522`), 992 (`:594`, hamburger `:752`), 1335 (`:603`); page cap 1500 (`:124`). Per-screen breakpoints exist in the namespace stylesheets (e.g. `outcomes.css` 1199/575/480, `dashboard.css` 1250/1100/900/860/768/440, `projectsList.css` 1100/600, `deliverableForm.css` 991/767/600, `partnersSave.css` 520) | data-env | `grep -nE '@media' <file>` (judges A, B) | 572c8578c4 | §9.3 / §8.6 lists change (Low) | — |
| P-17 | On first view only `#login-step-email` is shown; its action is `[name="next"]` | location | `global/pages/loginForm.ftl:23` (visible step; included by `global/views/login/login.ftl`), `:106,:120,:123` (`hidden`), `:275` `[@s.submit key="login.logIn" name="next" …]` (judges A, B) | 572c8578c4 | Login CTA changes (Low) | — |
| P-18 | Nine routed screens have no save control: with a form — `synthesis/coasSynthesis.ftl`, `synthesis/outcomeSynthesis.ftl`, `projects/feedbackStatus.ftl`, `summaries/boardSummaries.ftl`; without one — `qualityAssessment/qualityAssessment.ftl`, `admin/marloInstitutions.ftl`, `tip/tipEmbedded.ftl`, `superadmin/marloEmails.ftl`, `superadmin/marloNotifications.ftl`. (`admin/marloUsers.ftl` also has none but is unrouted, P-19) | existence | grep `buttons-…\.ftl\|name="save"` per file → none; grep `<form\|@s\.form` → 4 of 9; membership in the P-19 universe (judges A, B; architect) | 572c8578c4 | DD-2 owner check list changes (High) | — |
| P-19 | 141 views under `crp/views`, `global/views`, `global/pages` include `header.ftl` and are Struts results; 6 include it but are not routed (incl. `marloUsers.ftl`, two `*_TEMPLATE.ftl`) and 2 are routed without it | data-env | `grep -rl 'global/pages/header\.ftl'` over the three folders, `comm` with result paths from `grep -rhoE "/WEB-INF/(crp\|global)/(views\|pages)/[^<\"]+\.ftl" resources/struts*.xml` → 141 / 6 / 2; the 141 include 5 error pages (`global/pages/error/*`), leaving 136 screens | 572c8578c4 | DD-2 universe changes (High) | — |
| P-20 | `superadmin/marloInstitutions.ftl` does not exist; the view is `crp/views/admin/marloInstitutions.ftl`; kaizen P7 of `changes--partner-request-approval-per-unit` targets that line | existence | Glob `**/marloInstitutions.ftl` → only `crp/views/admin/`; `docs/ux-ui/design.md:253`; `docs/specs/kaizen/changes--partner-request-approval-per-unit.md:120` | 572c8578c4 | §4.13 row stays (Low) | — |
| P-21 | The five globbed folders hold 19 `.ftl` files, 8 of them `buttons-*` / `messages-*` partials: 11 screens | data-env | Glob `{summaries,studies,publications,synthesis,tip}/*.ftl` → 19; partials listed by judge B | 572c8578c4 | §4 row count changes (Low) | — |
| P-22 | `global.css` sets `.container:not(.loginPage)` to 95% unconditionally; the redesign overrides it; no 1300px rule exists under `global/css` | data-env | `global.css:79-83`; `marlo-redesign.css:122-125`; `grep 1300` over `global/css` → none | 572c8578c4 | DD-7 rationale changes (Low) | — |
| P-23 | `fieldsValidation.js` also locates a field's label by `label[for=<name>]` | location | `fieldsValidation.js:158,213` (judge A) | 572c8578c4 | DD-6 hook list changes (Low) | — |
| P-24 | `trd.md:364` restates the macro-first rule and cites §8 | consumer | `trd.md:364` | 572c8578c4 | FN-018 sweep misses it (High) | — |
| P-25 | The shell template set is `header.ftl`, `main-menu.ftl`, `superadmin-menu.ftl` (Global Unit switcher `:56-57`), `timeline-phases.ftl` (phase selector, included at `main-menu.ftl:225`), `breadcrumb.ftl`, `generalMessages.ftl`, `footer.ftl`, `footer-info.ftl`, `guide-button.ftl` | location | `main-menu.ftl:218,225,232`; `superadmin-menu.ftl:56-57`; `header.ftl:54,184,188`; `footer.ftl:11,31,33` (judges A, B) | 572c8578c4 | §5.1 and AC-006 template set change (Low) | — |
| P-26 | Each redesign Jira key has a source: A2-2398 in commits (`git log --grep A2-2398` → `b1a32a38e9`, `0b6340d35c`) and `reports/ai-context/deployment-checklist.md`; A2-2437 in the OPI section comment (`outcomes.css:373`); A2-2439, A2-2440, A2-2607, A2-2613 in the header comments of their stylesheets | other | `git log --oneline --grep A2-2398`; `outcomes.css:373`; header comments of `projectContributionCrpRedesign.css`, `projectPartners.css`, `deliverableForm.css`, `innovationForm.css` | 572c8578c4 | §12 rows lose their keys (Low) | — |

## 18. Budget

| Measure | Estimate |
|---|---|
| Tasks | 11 (10 estimated at design; the §4 inventory was split into T02 / T03 by the rules-document split rule) |
| LOC (documentation lines added + removed) | ~1,030: `design.md` ~+480/−130 (136-row inventory), runbook ~+220, composition map ~+30, script ~+160, pointers ~+15 |
| Review rounds (owner, 2026-12-03, at T07's gate) | **~28** — raised from ~20 after the execute-time amendments A1–A3 took 6 of the first 17 rounds (rules documents: two rounds per task, per Step 2.4) |
| LOC cap (owner, 2026-12-02, at T02's gate) | **~2,000** — raised from ~1,030 after the T01 script came in at ~660 lines against ~160 estimated; the tripwire compares against this cap |

Depth check: Standard holds — ten documentation tasks and a script, no code path.
