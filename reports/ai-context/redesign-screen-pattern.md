# Redesign Screen Pattern

## Scope

How to build a **new or redesigned MARLO screen** on the redesign layer: `marlo-redesign.css` (shared
tokens, loaded after `global.css`) plus one stylesheet per screen, scoped to its own namespace class.

Use this runbook when you add a screen, or when you move a legacy screen onto the redesign layer. It is
a procedure, not a rulebook: the rules live in `docs/ux-ui/design.md` as numbered clauses, and every step
below cites them by ID. **This file never holds a colour, a size or a breakpoint value.** Read the value
at its source (the section named in the step), so a change to the design system lands in one place only.

It does not cover business rules, the save pipeline or specificities. See
`reports/ai-context/save-validation-matrix.md` for those.

## Quick path

1. Read `design.md` §7.5 and §8.5 (step 1), pick a namespace (step 2).
2. Create the screen stylesheet: scope, resets, tokens, components (steps 2-5).
3. Wire forms, save bar and dialogs so the page scripts still find their hooks (steps 6-8).
4. Check accessibility and responsive behaviour (steps 9-10).
5. Cache-bust and i18n (step 11), then compare against a reference screen (step 12).

## Step map

| # | Step | Clauses it rests on |
|---|---|---|
| 1 | When to use it, what to read first | `7-07`, `7-08`, `7-09`, `7-10` |
| 2 | Namespace and scoping | `7-08`, `7-10` |
| 3 | `global.css` collisions to reset | `7-09` |
| 4 | Tokens | `7-01`, `7-07`, `7-04`, `7-06` |
| 5 | Component anatomy | `7-06`, `8-03` |
| 6 | Forms | `8-01`, `8-02`, `5-01`, `5-02` |
| 7 | Save bar and autosave | `8-02` |
| 8 | Dialog | `10-04`, `7-07` |
| 9 | Accessibility | `10-01` to `10-08` |
| 10 | Responsive | `9-01`, `9-02`, `9-03` |
| 11 | Delivery | `1-08` |
| 12 | Reference screens | `7-07`, `8-01` |

## 1. When to use it, what to read first

Use it for any screen that is new, or that you are moving onto `marlo-redesign.css`. A legacy screen you
only touch for a bug fix stays on its legacy rules (`7-01` to `7-05`); do not half-migrate it.

Read, in this order:

1. `docs/ux-ui/design.md` §7.5 (rule for new screens): clauses `7-07` to `7-10`.
2. §8.5 (redesign components, with a reference selector each) and §8.6 (screen namespaces).
3. §7.2 (token names by category) and §7.4 (typography).
4. §12.1 (Design Waivers): if you must break a clause, the waiver is recorded there, never silently.

## 2. Namespace and scoping

- Choose one short namespace class and put it on the screen's root element. Check §8.6 first so you do not
  reuse one that exists.
- Every selector in the screen stylesheet starts with that class (`7-08`).
- On the root, set `box-sizing: border-box` and re-apply it to descendants. The shared layer does not do it
  for you.
- Make `[hidden]` win inside the namespace (`display: none !important` on `.<ns> [hidden]`). Component
  `display` rules otherwise override the attribute and a "hidden" element shows.
- Declare **no palette variable** of your own (`7-10`). A screen-local `--xyz-*` colour is exactly the debt
  recorded in §13 #10 (frozen copies; do not add to them, do not "fix" them in passing).

## 3. `global.css` collisions to reset at class weight

`global.css` styles bare elements. Inside your namespace, re-declare what you need at class weight
(`.<ns> table`, `.<ns> label`), the resets themselves never use `!important` (`7-09`).

| Element | Rule in `global.css` to neutralise |
|---|---|
| `table` | `global.css:30` |
| `del` | `global.css:39` |
| `label` | `global.css:43` |
| `button` | `global.css:683` |

If a new collision turns up, add it to this table and to the namespace map in §8.6. Line numbers drift:
re-read the file before trusting a cite.

## 4. Tokens

- Typography, colour (brand, neutrals, status, top bar, today marker), radii and elevation come from `var(--marlo-*)`
  (`7-07`). Look the name up in §7.2; the value stays in `:root` of `marlo-redesign.css`.
- Spacing has no shared token: follow `7-01` (Bootstrap spacing utilities).
- No raw colour literal in the screen stylesheet. If no token fits, that is a gap to raise (§7.3 and §13),
  not a licence to hard-code (`7-07`).
- Status colours on a redesigned screen use the `--marlo-*` status tokens, not Bootstrap alert classes
  (`7-04`).
- Headings take their size from the namespace stylesheet; a new heading scale is a constitutional change
  (`7-06`). Typeface and weights: §7.4.
- `--marlo-guide-lift` is a layout variable, not a token. Do not copy it as an example of a token.

## 5. Component anatomy

For each component you need (button, tag, toast, card, table, tab, empty state, ...), open §8.5, copy the
markup shape from the **reference selector** in its row, and restyle it under your namespace with tokens.

- Copy the structure and the class names' roles; do not copy another namespace's colours (`7-10`).
- A component that exists only on your screen lives in your stylesheet. Add a row to §8.5 in the next
  constitution update (`8-03`).
- A reusable **macro** goes under `WEB-INF/global/macros/` in its own file, never inline in a view (`8-03`).

## 6. Forms

The rule is by purpose, not by habit (`8-01`):

| The field... | Then |
|---|---|
| carries the QA feedback hook, or shows a server-side field error | use a `customForm` macro from `forms.ftl` (`8-01`) |
| needs neither (search box, filter, toggle) | may be a namespace component from §8.5 |

Either way, **every control keeps the hooks the page scripts find it by** (`8-02`). Open the hook table in
§8.4 and check each row against your markup:

- `name` equals the Struts model path.
- A list component carries `div[listname]`.
- The label carries `label[for="<name>"]` where `for` is the Struts `name`, not an element id.
- A field the QA flow comments on keeps `img.qaComment` and `.feedback-flex-items`.
- A field with a server-side error renders the `.fieldError` element.

`autoSave.js` and `fieldsValidation.js` read these hooks from the page; they do not care whether a macro
emitted them. Repeated blocks follow the hidden-template pattern (`5-02`); the macro conventions are in
`5-01`.

## 7. Save bar and autosave

A sticky save bar is a redesigned component, but it still has to satisfy the autosave contract (`8-02`):

- The save control stays a button with `name="save"` and keeps its `.draft` span inside it
  (`autoSave.js:7`).
- The `#lastUpdateMessage` element stays in the page (`autoSave.js:8`).
- The main form stays the **first** `<form>` on the page: autosave serialises that one
  (`autoSave.js:13,40`). Never put a search form or a dialog form before it in the DOM.
- The floating help button can overlap a bottom-right save bar (A2-2595). Check the corner at the
  viewports in §9.4.

## 8. Dialog

A dialog uses the brand header and the radius the reference component in §8.5 (`prq-dialog`) defines; take
both from tokens (`7-07`). It traps focus and returns it to the trigger on close (`10-04`). A dialog form
never precedes the main form in the DOM (step 7).

## 9. Accessibility

WCAG 2.1 AA is the floor. Check each item before you call the screen done:

- Every field has an associated `<label>`, as `10-01` requires of the macros.
- Colour is never the only state indicator: add icon and text (`10-02`).
- Everything interactive works by keyboard, in visual order (`10-03`).
- Form-level errors reach the `role="alert"` region (`10-05`); field errors tie to their input with
  `aria-describedby` (`10-06`).
- Tables use `<th scope>` (`10-07`); meaningful images carry `alt` (`10-08`).
- Give every interactive element a visible `:focus-visible` style, and honour `prefers-reduced-motion` for
  any transition. The tokens already solve the contrast pairs; use the pairs the token categories in §7.2
  group together instead of mixing arbitrary ones.

## 10. Responsive

- Page chrome collapses to the hamburger below `md` (`9-01`). That is the shell's job, not yours.
- Keep the desktop column structure; stack columns below `md` and let tables scroll horizontally (`9-02`).
- Do not design BI dashboards for `xs` (`9-03`).
- Shared breakpoints and the page cap: §9.3. They live in `marlo-redesign.css` only. **A screen's own
  breakpoints** go in its stylesheet and in its row of §8.6, so the map stays true.
- Verify at the viewports listed in §9.4 (desktop and mobile).

## 11. Delivery

- **Cache-busting.** After editing any CSS or JS asset, bump the `?YYYYMMDD` parameter in every FTL that
  references it. Run Gate 3 of the project skill `marlo-verify`
  (`.claude/skills/marlo-verify/SKILL.md`); it lists every stale reference, including the shared ones.
- **i18n.** Every user-facing string is an i18n key (`1-08`). Double every apostrophe in `.properties`
  (`getText` runs `MessageFormat`).
- Update §8.5 or §8.6 of `design.md` when you add a component or a namespace; that is a constitutional
  change and follows the process in `CLAUDE.md`.

## 12. Reference screens

Copy structure from these, never values (`7-07`):

| Screen | What it shows |
|---|---|
| `prq` | a pure token consumer, plus the dialog |
| `ptn` | the sticky save bar, toast and tag (`8-02` contract) |
| `dlf` | a form whose fields stay on `customForm` macros (`8-01`) |

The exact stylesheet and root class of each is in §8.6. If a reference disagrees with a clause, the clause
wins and the reference is debt (§13).

## Checklist

- [ ] One namespace class on the root; every selector under it (`7-08`).
- [ ] The `global.css` collisions in step 3 are reset at class weight (`7-09`).
- [ ] No colour literal and no own palette variable (`7-07`, `7-10`).
- [ ] Fields needing QA feedback or field errors use `customForm`; every control keeps its hooks
      (`8-01`, `8-02`).
- [ ] Save button, `.draft`, `#lastUpdateMessage` present; main form first in the DOM.
- [ ] Accessibility items of step 9 pass.
- [ ] Checked at the §9.4 viewports.
- [ ] `marlo-verify` Gate 3 clean; i18n keys added with doubled apostrophes.

## Related documents

- `docs/ux-ui/design.md` (clauses, §7.2 tokens, §8.5 components, §8.6 namespaces, §9.3 breakpoints, §12.1
  waivers, §13 debt)
- `reports/ai-context/frontend-composition-map.md` ("Redesign Layer")
- `docs/specs/epic/design-language-baseline/` (the spec behind the clause IDs)
