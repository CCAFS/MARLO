# Specificity Previews on the Parameters Screen — Design

**Spec ID:** CHG-SPECPREV-001
**Status:** Approved (Kenji Tanaka, 2026-12-14)
**Owner:** IBD Team — Kenji Tanaka
**Last Updated:** 2026-12-14
**Implements requirements:** FN-001–008, DA-001–002, UI-001–004, NF-001–002, SEC-001–002, OPS-001–002, CT-001–002
**Touches modules:** marlo-web only

> **Answer first.** A small read-only loader turns `specificity-metadata.json` into a map keyed by stored key.
> `CrpParametersAction` exposes it, plus the set of keys that have both preview images, through two getters
> the FTL calls only while rendering. The FTL draws the Specificities tab as one sortable table **per
> area group** instead of one flat table. Each row keeps its explicit `crps[i].parameters[j]` index, so the
> submitted form is unchanged. The JS widens the existing search into search + effect filters + "Only
> enabled", always by hiding rows, never by removing them.

## 1. Architecture Summary

```
/superadmin/marloParameters.do ─► CrpParametersAction (superAdminStack, unchanged)
        prepare(): crps + parameters (unchanged)
        getSpecificityMetadata()  ──► SpecificityMetadataLoader ──► classpath:/specificities/specificity-metadata.json
        getSpecificityPreviewKeys() ─► ServletContext.getResource("/global/images/specificities/<key>-off|on.png")
                    │
                    ▼
marloParameters.ftl ── Settings / Roles tabs: unchanged
                    └─ Specificities tab: filter bar + one <table.parametersTable> per area group
                                          rows: parameterMacro (+ chips, + Preview button, + preview panel in the same <td>)
marloParameters.js ── DataTables per table (unchanged init) · combined filter · group counts · preview toggle
```

## 2. Module Footprint

### marlo-web

| File | Change |
|---|---|
| `src/main/resources/specificities/specificity-metadata.json` | **New.** Codes only: ordered `areas`, allowed `effects`, `specificities` map `{storedKey: {area, effects[]}}` |
| `src/main/java/org/cgiar/ccafs/marlo/utils/specificity/SpecificityMetadataLoader.java` | **New.** Parses the JSON with Jackson; returns an immutable result; never throws to the caller |
| `src/main/java/org/cgiar/ccafs/marlo/utils/specificity/SpecificityMetadata.java` | **New.** Immutable value: area order, allowed effects, per-key entry lookup with *Other* fallback |
| `src/main/java/org/cgiar/ccafs/marlo/action/superadmin/CrpParametersAction.java` | Two read-only getters (lazy, memoised per request) |
| `src/main/webapp/WEB-INF/global/views/superadmin/marloParameters.ftl` | Specificities-tab branch of `crpParametersMacro`; chips + preview in `parameterMacro`; cache-bust params bumped |
| `src/main/webapp/global/js/superadmin/marloParameters.js` | Combined filter, counts, group toggle, preview toggle |
| `src/main/webapp/global/css/superadmin/superadmin.css` | New rules, all scoped under `.crpParameters .spec-*` |
| `src/main/webapp/global/images/specificities/` | **New folder.** `<storedKey>-off.png` / `<storedKey>-on.png` |
| `src/main/resources/global.properties` | New `marloParameters.*` keys (§5.4) |
| `src/test/java/org/cgiar/ccafs/marlo/utils/specificity/SpecificityMetadataTest.java` | **New.** OPS-001 consistency gate + loader fallback cases |
| `src/test/java/org/cgiar/ccafs/marlo/action/superadmin/MarloParametersTemplateParseTest.java` | **New.** FreeMarker parse-only test (precedent `PartnerRequestReviewTemplatesParseTest`) |

### Docs

| File | Change |
|---|---|
| `docs/specs/domain/parameters/agent-context.md` | New section: metadata file, image rule, optional step, preview catalog (capture date + method per image) |

marlo-data, marlo-utils: not touched.

## 3. Data Model Changes

Not applicable — no entity, column or migration (DA-001). The JSON is a classpath resource, not data.

### Metadata file shape (conceptual)

| Field | Meaning | Rule |
|---|---|---|
| `areas` | Ordered list of area codes; order = group order on screen | `other` is implicit and always last; never listed |
| `effects` | Allowed effect codes | Initial set: `screen`, `validation`, `email`, `login`, `report` |
| `specificities.<storedKey>.area` | One area code | Must be in `areas` (test); unknown at runtime → *Other* |
| `specificities.<storedKey>.effects` | Zero or more effect codes | Each must be in `effects` (test); unknown at runtime → dropped |

Initial area codes (final assignment in T6): `projects`, `deliverables`, `innovations`, `fundingSources`,
`impactPathway`, `feedback`, `home`, `login`, `emails`, `reports`, `system`, plus `oicrs` (added 2026-12-15 at the T06 sign-off: the AICCRA menu labels the section "OICRs", so the four `oicr_*` keys belong there rather than under `projects`).

## 4. API / Action Surface

| Surface | Change |
|---|---|
| Struts actions | None new. `CrpParametersAction` gains `getSpecificityMetadata()` and `getSpecificityPreviewKeys()` — getters only, no setter, so nothing binds from request parameters |
| REST / JSON | None |

## 5. Frontend Composition

### 5.1 Tab rendering

- **Settings and Roles tabs:** the current branch of `crpParametersMacro`, byte-for-byte (UI-003).
- **Specificities tab** (`type.id == 2`):
  1. Filter bar: the existing search input, one toggle per effect, and "Only enabled". `data-target` points at
     the tab pane, not at a table.
  2. For each area in `areas` order, then *Other*: a group section with a heading button (`aria-expanded`,
     area label, `visible / total` count) and one `table.parametersTable` holding that group's rows. Groups
     with no rows are not rendered.
  3. Rows keep `parameterMacro` with **`index=crpParameter_index`** (the position in the Global Unit's full
     list), so each row submits the same `crps[i].parameters[j]` names it does today (P-1).
- Group membership and chips come from `action.specificityMetadata`, looked up by
  `element.parameter.key`. That is the stored key: the display relabel is computed after it and never feeds
  the lookup (FN-008, P-10).

### 5.2 Row additions (Specificities tab only)

- Under the description: one chip per declared effect (text from i18n).
- After the key: a Preview `<button type="button">` with `aria-expanded` / `aria-controls`, rendered only when
  the stored key is in `action.specificityPreviewKeys`.
- Inside the **same `<td>`**: a hidden panel with the OFF and ON `<img>`, each with caption and alt text, plus
  "Appears in" when that i18n key exists. Keeping the panel in the same cell means DataTables sorting moves
  it together with its row, and no extra `<tr>` enters the table.
- Image URL: `${baseUrlCdn}/global/images/specificities/<storedKey>-off.png` / `-on.png` (P-6).

### 5.3 JS behaviour

| Behaviour | Rule |
|---|---|
| Visibility | A row is visible ⇔ search matches (today's key + description text rule) ∧ the row has every selected effect ∧ ("Only enabled" off ∨ its checked radio is `true`) |
| Hiding | `.hide()` / `.show()` only; nothing is detached, re-parented or cloned (DA-002, P-2) |
| Counts | Each group heading shows visible / total. When any filter or search term is active, a group with 0 visible rows hides its section; with none active, every section shows |
| "Only enabled" | Re-evaluated on the change event of the row's radios (AC-003) |
| Group toggle | Collapses / expands the group's table; flips `aria-expanded`; does not change filter state |
| Preview toggle | Shows / hides the panel; flips `aria-expanded` |
| Settings / Roles search | Same function; `data-target` resolves to their table as today, and no filters exist there, so the result equals today's (UI-003) |
| DataTables | `initializeParametersTables` already initialises **every** `table.parametersTable` in the shown pane (`marloParameters.js:94`), so each group table becomes sortable within itself without change (P-3) |

### 5.4 i18n keys (`global.properties`)

| Key pattern | Use |
|---|---|
| `marloParameters.area.<code>`, `marloParameters.area.other` | Group headings |
| `marloParameters.effect.<code>` | Chips and filter toggles |
| `marloParameters.filter.onlyEnabled`, `marloParameters.filter.label` | Filter bar |
| `marloParameters.preview`, `marloParameters.preview.off`, `marloParameters.preview.on` | Control and captions |
| `marloParameters.preview.alt` | Alt text with `{0}` = key and `{1}` = state (MessageFormat argument) |
| `marloParameters.appearsIn.<storedKey>` | Optional per-key "Appears in" text |
| `marloParameters.group.count` | `{0} of {1}` |

The apostrophe rule applies: any `'` is written `''`.

## 6. Persistence & Phase Replication Plan

Not applicable — the save path is untouched. The design's one obligation toward it is DA-002: the set of
submitted inputs must stay the same, which §5.1 item 3 and §5.3 *Hiding* guarantee, and AC-005 measures.

## 7. Validation & Save Pipeline

Unchanged: no Validator, no `validate()`, `save()` untouched (`parameters/agent-context.md` → *Save Pipeline*).

## 8. Permissions & Edit Gates

Unchanged: `superAdminStack`, plus `canAccessSuperAdmin()` in `save()` (SEC-002).

## 9. Specificity / Feature-Flag Strategy

Not gated behind a specificity. The change is display-only, and *Other* is the degraded state. Rollback
is reverting the commit.

## 10. Integration Points

None. Images are served from the WAR through `baseUrlCdn` like every other static asset.

## 11. Observability

The loader logs one `ERROR` per failed load (missing resource, parse error), naming the resource path and
the exception class. A metadata entry with an unknown area or effect logs one `WARN` per load listing the
keys. Log calls are null-safe (no method calls on possibly-null values inside log arguments).

## 12. Performance & Scalability

- No database query is added (NF-001). The JSON (~100 entries, a few KB) is parsed at most once per request,
  and only when the FTL calls the getter. GET renders it; the redirect after a successful POST does not.
- Preview-key detection is up to 2 × (number of keys with metadata) `ServletContext.getResource` lookups per
  render, which are in-memory lookups in the WAR. The result is memoised per request.
- Images are ≤ 200 KB each (NF-002) and load only when the user opens a panel
  (`loading="lazy"` on hidden panels).

## 13. Security Considerations

- No new input binds to the action (getters only).
- The FTL escapes everything it renders from metadata: codes are matched against the allowed set, and keys
  come from the database catalog.
- Committed images follow SEC-001. Each image is captured on a throwaway database with test data, and its
  capture date and method are recorded in `agent-context.md` (KZ-changes--revive-local-partner-request-approval-3).
  The Reviewer opens every image (KZ-changes--partner-request-approval-per-unit-2).

## 14. Backwards Compatibility & Rollout

- Ships to every fork with no configuration. A fork whose catalog has keys the JSON does not know sees them
  under *Other*.
- `changes/remove-tip-module` overlap: if it lands first, T6 omits the three `tip_*` keys. If this spec
  lands first, that spec deletes their JSON entries and any images. The OPS-001 test does not fail on a JSON
  key that is missing from the catalog, because the catalog is not visible to a unit test.
- Rollback: revert; there is no data to undo.

## 15. Decision Records

**DD-1 — Metadata in a classpath JSON with codes only** (user decision D1). Rejected: an FTL map (not
testable) and `.properties` (mixes configuration with i18n, and brings the `MessageFormat` apostrophe trap).

**DD-2 — Read per request, lazily, never cached across requests.** The file is tiny. Reading it in the getter
means a broken file degrades exactly one render (FN-007) and a redeploy picks up changes with no cache to
invalidate. Rejected: a Spring singleton cached at startup, which would log once per JVM instead of per load
and add state for no measurable gain.

**DD-3 — Image presence is detected on the server, not by trial-loading in the browser.** A Preview control
that opens onto a broken image would violate FN-006 ("both images" ⇒ control). `ServletContext.getResource`
answers from the WAR. Rejected: JS `onerror` hiding, which renders the control first and removes it later.

**DD-4 — One sortable table per group, rows keep their list index.** P-1 shows the binding index is explicit,
so moving a row between tables changes no submitted name.
- **Reversion challenge (Step 2.3): "what does removing the single flat table break?"** Two things: sorting
  the *whole* tab by the value column (seeing every Yes together), and the search box targeting one table.
  The first is replaced by the "Only enabled" filter, which answers the same question without crossing
  groups. The second is handled by pointing `data-target` at the pane (§5.3). Nothing else consumes the flat
  table (P-4). Settings and Roles keep their single table.

**DD-5 — Preview panel inside the row's cell, not an extra `<tr>`.** An extra row would be scattered by
DataTables sorting and would be counted by the search's `tr.parameter` loop. Rejected: a modal, which hides
the row being decided on.

**DD-6 — Filters hide, never detach** (DA-002). This is the same rule the existing search and the DataTables
setup already follow (`marloParameters.js:83-88`).

**DD-7 — `agent-context.md` only; enforcement deferred** (user decisions D2, D3). A pending item for
`staging` records option B (a migration-scanning test, which changes TRD MO-1) as the leaning for a
separate epic.

## 16. Premise Ledger

Count: 11 premises — 9 verified, 2 `UNVERIFIED` (1 High, 1 Low).
Blast-radius triggers: `live-path` (opening the Specificities tab), `shared-state` (`superadmin.css` and
the shared search function), and `consumer` (DOM hooks `.parameter-search`, `.parametersTable`,
`.crpParameters`) — all three fire.

| # | Claim | Class | Citation (as run) | Verified at | If false | Settled by |
|---|---|---|---|---|---|---|
| P-1 | Every row submits `crps[i].parameters[j]` with `j = crpParameter_index`, the row's position in the Global Unit's full list, independent of the table it sits in | location | `marloParameters.ftl:102` (`index=crpParameter_index`), `:117` (`customName = "${name}[${index}]"`) | `aa7e601d4c` | DD-4 collapses; grouping would need renumbering — **High** | — |
| P-2 | Hidden (`display:none`) inputs are submitted; the existing search hides with `.hide()` and the save treats every submitted row as kept | shared-state | `marloParameters.js:74` (`$(this).hide()`, inside the loop at `:66-77`); `marloParameters.js:83-88` (developer note: only DOM removal loses rows); HTML form submission excludes only disabled controls | `aa7e601d4c` | DD-6 is unsafe; filters would delete values — **High** | — |
| P-3 | DataTables initialises every `table.parametersTable` inside the shown pane, one instance per table | existence | `marloParameters.js:94` (`$container.find('table.parametersTable').each`) | `aa7e601d4c` | Group tables would stay unsortable; T4 adds init — **Low** | — |
| P-4 | `.parameter-search` and `.parametersTable` are used only by `marloParameters.ftl` / `.js`; `.crpParameters .blockTitle` / `.blockContent` are also styled by two other CSS files, which this design does not change | consumer | `grep -rn -e parameter-search -e parametersTable -e crpParameters marlo-web/src/main/webapp` excluding `superadmin/marloParameters.(js\|ftl)` → hits only in `crp/css/projects/projectInnovations.css:496-516` and `crp/css/impactPathway/outcomes.css:24-51`, all `.blockTitle` / `.blockContent` | `aa7e601d4c` | A hidden consumer of the flat table breaks — **Low** | — |
| P-5 | `superadmin/superadmin.css` is loaded by 17 views, so new rules must be scoped | shared-state | `grep -rln "superadmin/superadmin.css" marlo-web/src/main/webapp \| wc -l` → 17 | `aa7e601d4c` | Unscoped rules restyle other super-admin screens — **Low** | — |
| P-6 | Static assets under `global/` are served from `baseUrlCdn`, which falls back to `baseUrl` when `cdn.url` is empty; production serves the same WAR content there | data-env | `BaseAction.java:2433-2440`; `marlo-test.properties:127` (`cdn.url=` empty). Production `cdn.url` value: `UNVERIFIED — confirm at source before relying on it` | `aa7e601d4c` | Preview images 404 in production while the control shows — **High** | T7, check on the first deployed environment (dev) that one image URL returns 200; owner Kenji |
| P-7 | Jackson databind is on marlo-web's classpath | existence | `marlo-web/pom.xml:102` | `aa7e601d4c` | Loader needs another parser — **Low** | — |
| P-8 | marlo-web tests run with the module directory as working directory and read `src/main/...` by relative path | location | `CognitoI18nKeysTest.java:63` (`"src/main/resources/global.properties"`); `PartnerRequestReviewTemplatesParseTest.java:47` (`Paths.get("src/main/webapp/WEB-INF")`) | `aa7e601d4c` | The test needs classpath-based access — **Low** | — |
| P-9 | Opening the tab reaches the code this design changes: `struts-superadmin.xml:101` `marloParameters` → `CrpParametersAction.prepare()` → result `marloParameters.ftl` (`:104`) → `crpParametersMacro` → per-category branch; Specificities is category id 2, rendered second because `parametersTypes` is sorted by id descending | live-path | `struts-superadmin.xml:101-107`; `CrpParametersAction.java:114-115`; `marloParameters.ftl:79`, `:84`, `:101` (`type.id == crpParameter.parameter.category`) | `aa7e601d4c` | The branch keyed on `type.id == 2` never fires — **High** | — |
| P-10 | Synthetic (unsaved) rows carry their `Parameter`, so `element.parameter.key` is the stored key for every row | location | `CrpParametersAction.java:107` (`customParameter.setParameter(parameter)`); relabel computed later from the same key at `marloParameters.ftl:147` | `aa7e601d4c` | Rows without a saved value would miss metadata — **Low** | — |
| P-11 | The set of specificity keys in the repository's migrations is the set T6 must cover (CT-001); forks may hold keys seeded only in their databases | data-env | `UNVERIFIED — confirm at source before relying on it` | — | T6's key list grows or shrinks; *Other* catches the rest — **Low** | T6 first step: enumerate `category` 2 keys from the migrations and from the local copies, and record the command |

## 17. Budget (tripwire for `/akili-execute`)

| Measure | Estimate | Basis |
|---|---|---|
| Tasks | 7 | §2 footprint split per file family |
| Production LOC | ~580 | Java ~120, FTL ~90, JS ~130, CSS ~90, JSON ~110, properties ~40 |
| Test LOC | ~280 | ~10 gate cases × ~27 LOC (KZ-changes--partner-request-routing-specificity-1) |
| Docs LOC | ~60 | agent-context section |
| Review rounds | 11 | ~1.5 per task; 2 for T4 (JS filter) and T7 (save parity) |

**Revised 2026-12-14 after T03 (budget tripwire, approved by Kenji Tanaka).** Test LOC reached 366 (+31 %) and production 545 of ~580 with T04–T06 still ahead. Cause: estimation, not scope — falsifier-backed cases ran ~25–30 LOC each as KZ-changes--partner-request-routing-specificity-1 predicts, but the original ~10-case count missed T01's 11 cases and T03's parse + index-pinning tests; the Java value class came in at ~400 LOC against ~120. Scope unchanged.

| Measure | Revised estimate | Basis |
|---|---|---|
| Tasks | 7 | unchanged |
| Production LOC | ~900 | Java ~400 (actual), FTL ~110 (actual), JS ~130, CSS ~90, JSON ~100 (one entry per key), properties ~70 |
| Test LOC | ~450 | 366 actual after T03 + T06 content-gate additions |
| Docs LOC | ~60 | unchanged |
| Review rounds | 11 | unchanged (4 used after T03) |

**Revised 2026-12-15 during T06 (budget tripwire, approved by Kenji Tanaka).** Production LOC reached 952 against ~900: the metadata JSON (+85, one line per key) on top of a CSS block of ~199 against ~90. Scope unchanged. Production cap raised to **~1000**; test ~450, docs ~60, review rounds 11 unchanged (7 used after T05).

## 18. Open Risks

| Risk | Note |
|---|---|
| Stale previews | Accepted (requirements §7); capture dates recorded |
| Area assignment quality | 80+ judgement calls; Kenji signs off at the tasks gate (Q2) |
| Production CDN (P-6) | Settled in T7 on the first deployed environment |
