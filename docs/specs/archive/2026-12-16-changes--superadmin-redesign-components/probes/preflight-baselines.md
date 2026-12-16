# Pre-flight baselines — CHG-SUPREDES-001

**Taken:** 2026-12-16 · **Build:** templates as at `cc197acb36` (HEAD `9d86208fbe`; `git diff --stat cc197acb36 HEAD -- marlo-web` empty) · **DB:** `zz_specprev` · **Server:** cargo on 127.0.0.1:8080

## 1. Markup baseline (AC-004)

Server-rendered markup of `marloParameters.do`, fetched with `fetch(location.pathname)` and parsed with `DOMParser`. Normalisation: `<input …name="*token*"…>` stripped, whitespace collapsed, SHA-256 truncated to 16 hex. The same function is read twice in a row and gives identical output (`stable: true`).

| Element | Length:hash |
|---|---|
| `#type-0-45` (Settings, block 1) | `14944:6efd8b548e7df95b` |
| `#type-2-45` (Roles, block 1) | `27549:e513be51ef94c15c` |
| `#type-0-47` (Settings, block 2) | `14925:0f58b9f290f59717` |
| `#type-2-47` (Roles, block 2) | `27559:d57915a4d776c983` |
| page `div.buttons` | `249:5da12ade6258c13d` |

The panes render DB values, so T03 compares only after restoring the DB start state (section 2).

## 2. DB baseline (AC-005)

A table hash is the SHA-256 (16 hex) of `mysql -N` output.

| Table / query | Start | After catalog save | After + parameters save |
|---|---|---|---|
| `parameter_sections` (id, code, name, description, sort_order, is_active by id) | `4bf219c132aff2b1` | `6f1d72269eee572a` | `6f1d72269eee572a` |
| `parameters` (id, section_id by id) | `bd9b4d4f8c7bf27e` | `bd9b4d4f8c7bf27e` | `d778e64a8ee7f30c` |
| `custom_parameters` (id, value, is_active by id) | `ef692c3a5c8c8f69` | `ef692c3a5c8c8f69` | `ef692c3a5c8c8f69` |
| `parameter_section_history` row count | 5 | 6 | 7 |

The two saves were scripted on the live screens after the page JS had initialised:

1. **Catalog save** (`specificitySections.do`): click `.spsec-up` on the `zzFixCheck` row, then `[name="save"]`. Result: `zzFixCheck` sort 12, `system` sort 13.
2. **Parameters save** (`marloParameters.do`): `jQuery(select.spec-section-select for crp_has_regions).val('12').trigger('change')`. The mirror sets both selects to 12 and `sectionAssignments['crp_has_regions']=12`. Then `[name="save"]` is clicked. Result: 3 `parameters` rows with `section_id` 12.

T03 restores the start dump (`parameter_sections`, `parameter_section_history`, `parameters`, `custom_parameters`, kept in session scratch, not committed) with cargo stopped, repeats both saves on the new screens, and compares against the last column.

## 3. Geometry baseline (AC-007)

Window resizing had no effect in this browser (viewport stayed 1864×940). Geometry was therefore measured in a same-origin `iframe` sized to the target viewport:
- `innerWidth` was confirmed equal to the iframe width;
- fonts were `loaded`;
- the cookie banner was hidden.

| Screen | 1280×800 | 1024×800 |
|---|---|---|
| `marloParameters.do` | overflow 0 | overflow 0 |
| `specificitySections.do` | overflow 0 | overflow 0 |

Overflow is `scrollWidth − clientWidth` of the root element. The baseline is 0 everywhere, so AC-007 asserts 0.
