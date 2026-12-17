# Parameters (Super Admin → Parameters) — Agent Context

Read this before changing anything in the Super Admin **Parameters** screen (`/superadmin/marloParameters.do`) or in
the `parameters` / `custom_parameters` layer behind it. This is a compact, as-built operational guide; inspect the
target source files after reading it.

**Pairs with `AGENTS.md` → "Specificity Implementation Guide".** That guide is the recipe for *creating* a new
specificity (migrations + `APConstants` + usage). This file describes the *screen* that operates them and the runtime
plumbing that carries a value from the database into `hasSpecificities()`. Do not duplicate the AGENTS.md templates
here — link to them.

## The Two Tables, And Which One The Screen Writes

| Table | What it holds | Who writes it |
|---|---|---|
| `parameters` | The **catalog**: one row per (key, global unit type). Key, description, `format`, `default_value`, `category`, and `section_id` (the section a specificity is grouped under; `NULL` = *Other*). | **Flyway migrations** create and define rows. The screen never inserts or deletes one; its only write here is the `section_id` reassignment described under "Specificity Sections". |
| `custom_parameters` | The **value per Global Unit**: `parameter_id` + `global_unit_id` + `value`. | The screen (and migrations). |
| `parameter_sections` | The **section catalog** that groups specificities on the Specificities tab (see "Specificity Sections"). | Flyway (DDL + seed) and the Super Admin sections screen. |
| `parameter_section_history` | Insert-only audit of every section change and every key reassignment. | `ParameterSectionManagerImpl` and `ParameterManagerImpl` only. |

So: **the Parameters screen assigns values, it does not define parameters.** Adding a new flag is always a migration
(see AGENTS.md); the screen only lets a super admin turn it on/off per Global Unit afterwards, and move a specificity
to another section.

`custom_parameters` joins the catalog by `parameter_id`, never by key string — which is why renaming a
`parameters.key` preserves every configured value.

## Primary Files

- Route: `marlo-web/src/main/resources/struts-superadmin.xml` (`marloParameters`, namespace `/superadmin`)
- Action: `marlo-web/src/main/java/org/cgiar/ccafs/marlo/action/superadmin/CrpParametersAction.java`
- View: `marlo-web/src/main/webapp/WEB-INF/global/views/superadmin/marloParameters.ftl`
- JS: `marlo-web/src/main/webapp/global/js/superadmin/marloParameters.js`
- CSS: `marlo-web/src/main/webapp/global/css/superadmin/superadmin.css`
- Menu: `marlo-web/src/main/webapp/WEB-INF/global/views/superadmin/menu-superadmin.ftl` (slug `parameters`)
- Sections screen: action `SpecificitySectionsAction` (`specificitySections`, namespace `/superadmin`, in
  `struts-superadmin.xml`), validator `validation/superadmin/SpecificitySectionValidator.java`, view
  `WEB-INF/global/views/superadmin/specificitySections.ftl`, JS `global/js/superadmin/specificitySections.js`,
  menu slug `specificitySections`
- Entities: `Parameter`, `CustomParameter`, `ParameterSection`, `ParameterSectionHistory`; enums
  `ParameterCategoryEnum`, `ParameterFormatEnum`
- HBM: `marlo-data/src/main/resources/xmls/Parameters.hbm.xml`, `CustomParameters.hbm.xml`, `ParameterSections.hbm.xml`,
  `ParameterSectionHistories.hbm.xml`
- DAO / Manager: `ParameterMySQLDAO`, `CustomParameterMySQLDAO`, `ParameterSectionMySQLDAO`,
  `ParameterSectionHistoryMySQLDAO`, `ParameterManagerImpl` (`reassignSection`), `CustomParameterManagerImpl`,
  `ParameterSectionManagerImpl` (`saveCatalog`)
- Runtime readers: `BaseAction.hasSpecificities(String)`, `BaseAction.specificityValue(String)`
- Session loaders: `action/home/LoginAction.java`, `interceptor/InternationalitazionFileInterceptor.java`,
  `interceptor/ValidSessionCrpInterceptor.java`, `interceptor/center/ValidSessionInterceptor.java`
- i18n: `global.properties` → `menu.superadmin.parameters`, `marloParameters.title`

## Route And Gates

```
/superadmin/marloParameters.do  ->  CrpParametersAction  ->  superAdminStack
                                ->  /WEB-INF/global/views/superadmin/marloParameters.ftl
```

- `superAdminStack` = `i18nFile`, `requireUser`, `superAdminValidation` (`SuperAdminInterceptor`),
  `keepRedirectMessages`, `accessibleStage`, `trimInputs`, `defaultStack`.
- `save()` re-checks `canAccessSuperAdmin()` (`Permission.FULL_PRIVILEGES`) and returns `NOT_AUTHORIZED` otherwise.
- Menu visibility uses the opt-out idiom
  `(action.specificityValue('parameters')?has_content)?then(action.hasSpecificities('parameters'), true)` — i.e.
  visible unless a parameter literally keyed `parameters` exists and is `false`. **No such row exists today**, so the
  entry is always visible to super admins. The same idiom is used for every super-admin menu entry.

## What The Screen Renders

One collapsible block per Global Unit (`crps`), filtered in `prepare()` to `isMarlo() && isActive()`. Inside each
block, three tabs — the `ParameterCategoryEnum` values sorted by id **descending**, so the first (and active)
tab is Settings, then Specificities, then Roles:

| Category id | Enum | Tab label | Meaning |
|---|---|---|---|
| 1 | `Roles` | Roles | Value is a **role id**; rendered as a `<select>` fed by `crps[i].roles`. |
| 2 | `Specificities` | Specificities | Feature flags. This is the category AGENTS.md's guide creates (`category = '2'`). |
| 3 | `Settings` | Settings | Operational values (phases, years, file names, …). |

The input widget comes from `parameters.format` (`ParameterFormatEnum`):

| `format` | Enum | Widget |
|---|---|---|
| 1 | `Boolean` | Yes / No radio pair, submitting the strings `"true"` / `"false"`. |
| 2 | `Date` | Text input upgraded by `marloParameters.js` to a jQuery datepicker (`yy-mm-dd`, 2012–2031). |
| 3 | `Int` | Text input upgraded to `numericInput()`. |
| 4 (or anything else) | `Text` | Plain text input, placeholder = the catalog `default_value`. |

The `format == 1` check comes **first**, so a Roles-category parameter renders the role `<select>` only when its
format is *not* boolean; a Roles parameter stored with `format = 1` would render Yes/No radios instead.

A Roles parameter stores a **`roles.id` as a string** and is consumed by parsing it back, e.g.
`Long.parseLong((String) getSession().get(APConstants.CRP_PMU_ROLE))` in `BaseAction`. The catalog keys follow the
`crp_<acronym>_rol` / `_role` pattern (`crp_pmu_rol`, `crp_admin_rol`, `crp_pl_rol`, `crp_pc_rol`, `crp_fpl_rol`,
`crp_rpl_rol`, `crp_cl_rol`, `crp_cd_rol`, `crp_cp_role`, `crp_fpm_rol`, `crp_rpm_rol`, `center_coord_role`). Pointing
one of these at the wrong role silently changes who passes the corresponding permission check, and the parse throws
(caught upstream) when the value is empty — so treat the Roles tab as higher risk than the other two.

Values are stored as **strings** in `custom_parameters.value` (`varchar(500)`). `hasSpecificities()` is just
`Boolean.parseBoolean(session value)`, so anything that is not the literal `"true"` reads as false.

### The list is a union of stored rows and synthetic defaults

`prepare()` builds `globalUnit.parameters` (a **transient** field on `GlobalUnit`, not a Hibernate mapping — the mapped
collection is `customParameters`) as:

1. every **active** `custom_parameters` row of that Global Unit; plus
2. one **synthetic, unsaved** `CustomParameter` (no id, `value = parameters.default_value`) for every catalog row that
   matches the unit's `global_unit_type_id` and has no active row yet.

That is why a brand-new parameter shows up on the screen for every Global Unit immediately after its migration runs,
already displaying its default, with nothing in `custom_parameters`.

## Save Pipeline — Read This Before Touching `save()`

There is no `Validator` and no `Action.validate()` here; the screen is super-admin-only free-form editing.

Order of events on POST (`defaultStack` runs `prepare` before `params`):

1. `prepare()` rebuilds `crps`, then — because `isHttpPost()` — **clears** each unit's parameter list, so Struts
   repopulates it purely from the submitted `crps[i].parameters[j].*` inputs.
2. `save()`, per Global Unit:
   - reloads the unit from the DB and **soft-deletes** every active `custom_parameters` row that is not in the
     submitted list (`CustomParameter.equals` compares **ids only**);
   - for each submitted row with `id == null` or `-1` → **inserts** a new `custom_parameters` row (resolving
     `parameter_id` from the submitted `parameter.id`);
   - for each submitted row with an id → loads it and updates **only `value`**.

Two consequences worth knowing:

- **Saving materializes every default.** The form renders *all* Global Units and *all* their parameters (collapsed
  blocks are `display:none`, so their inputs still submit). Every synthetic row has an empty id, so one click on Save
  inserts a real `custom_parameters` row for each parameter that had none — across every Global Unit on the screen.
  This is normal MARLO behaviour, not a bug, but it means the table grows by hundreds of rows on the first save and
  that "no row" (implicit default) becomes "explicit row" permanently.
- **Nothing is deleted in normal use**, because every rendered row submits its id. The delete branch only fires if a
  row disappears from the DOM.

`CustomParameterManagerImpl.saveCustomParameter` and `deleteCustomParameter` are both `@Transactional`, and
`CustomParameters.hbm.xml` maps `active` / `activeSince` / `createdBy` / `modifiedBy`, so the soft delete works here
(unlike some other MARLO tables).

## The `crp` → `System` Relabel Is Display-Only

`marloParameters.ftl` rewrites the key and description **for display only**, and `CrpParametersAction`,
`marloParameters.ftl` and `marloParameters.js` each carry an in-code note about it. The rules:

| Rendered | Rule | Stored (unchanged) |
|---|---|---|
| `system_has_contact_point` | `^crp_` → `system_` (regex, prefix only) | `crp_has_contact_point` |
| `crp_email_pl_systemAdmin_fl` | `crpAdmin` → `systemAdmin` (literal, mid-key special case) | `crp_email_pl_crpAdmin_fl` |
| description text | word-boundary `CRP` → `System`, `CRPs` → `Systems` (case-insensitive) | original wording |

The hidden inputs (`…parameter.key`, `…parameter.description`, `…parameter.category`) submit the **original** values,
so saving never rewrites the catalog.

**Always use the stored key** in SQL, in `hasSpecificities()` / `specificityValue()` calls and in `APConstants`:

```sql
SELECT * FROM parameters WHERE `key` = 'crp_has_contact_point';    -- correct
SELECT * FROM parameters WHERE `key` = 'system_has_contact_point'; -- no rows
```

The search box (`filterParametersBySearch` in `marloParameters.js`) matches the **rendered** text, so on screen you
find that parameter by typing `system_has_contact_point`. Do not copy what you typed into code.

Renaming a key for real is a different job: a Flyway `UPDATE parameters SET \`key\` = …`, both `APConstants.java`
files (the constant value MUST equal `parameters.key`), and every usage — see
`V2_6_0_20260826_1000__RenameUserIdeaSectionActiveParameter.sql` for a worked example.

## How A Value Reaches The Running Application

Parameters are not read from the database at use time. They are flattened into the **HTTP session map**, keyed by
`parameters.key`, and `BaseAction` reads that map:

```java
hasSpecificities(key)  -> Boolean.parseBoolean(session.get(key).toString());  // false on any exception
specificityValue(key)  -> session.get(key).toString();                        // null on any exception
```

A missing key therefore silently reads as `false` / `null` — a typo in a key never fails loudly.

The session map is (re)populated at four moments:

| When | Where |
|---|---|
| Login | `LoginAction` (~line 247) — puts every active custom parameter of the logged Global Unit. |
| Switching Global Unit | `ValidSessionCrpInterceptor` (removes the old unit's keys, then puts the new unit's), `center/ValidSessionInterceptor` for centers. |
| **On demand, without re-login** | `InternationalitazionFileInterceptor` — if the unit's `crp_refresh` parameter is `true`, it reloads **all** parameters into the session, clears the cached phases, and flips `crp_refresh` back to `false`. |
| CRP admin save | `CrpAdminManagmentAction` (~line 1032) re-puts them after its own save. |

**This is the key operational fact for the screen: changing a value does not affect anyone already logged in.** After
editing parameters, either have users re-login, or set that Global Unit's `crp_refresh` to `true` (it is itself a
parameter, `APConstants.CRP_REFRESH`, editable on this same screen) so the next request of each session reloads
everything and resets the flag.

## Known Gaps And Traps

1. **`addParameter` / `removeParameter` / `#parameter-template` in `marloParameters.js` are dead.** The FTL never
   renders a template row and has no `.addParameter` / `.removeParameter` controls, so the whole "create a parameter
   from the UI" path (including the `category = 4` hidden input in the `isTemplate` branch) is unreachable. Creating a
   catalog row is a migration. The `isTemplate` branch also has two typo'd names (`paramater.description`,
   `paramater.key`) — harmless while it stays unreachable.
2. **`${customName}.paramater.key` is typo'd in the live branch too** (line ~117 of the FTL) — it is a second, misnamed
   hidden input next to the correct `${customName}.parameter.key`. It binds to nothing. Leave it or remove it
   deliberately; do not "fix" the spelling, which would start binding an unintended property.
3. **`CrpParameters.hbm.xml` (entity `CrpParameter`, legacy table `crp_parameters`) is not registered in
   `hibernate.cfg.xml`** — dead mapping, superseded by `custom_parameters` in 2017
   (`V2_5_0_20171103_*` migrations). Do not extend it.
4. **`parameters` rows are per `global_unit_type_id`.** The same logical key exists as several rows (types `1`, `3`,
   `4`). `ParameterManager.getParameterByKey(key, globalUnitId)` disambiguates; a bare `WHERE key = …` returns
   several rows. New specificity migrations must insert **one row per type**.
5. Both `Parameter` and `CustomParameter` mappings declare `<cache usage="read-write"/>` — second-level cached.
   Changing rows directly in the database will not be visible until the cache entry is evicted or the app restarts.
6. `custom_parameters.value` is `varchar(500)`. Do not plan to store JSON or long text here.
7. **`prepare()` compares global unit type ids with `==` on boxed `Long`s**
   (`c.getGlobalUnitType().getId() == globalUnit.getGlobalUnitType().getId()`). That is reference equality; it only
   works because the ids in use (`1`, `3`, `4`, `5`) fall inside the JVM's `Long` cache. It will silently start
   dropping synthetic defaults if a `global_unit_types.id` ever exceeds 127. Use `.equals()` if you touch that line.
8. The action's `crps` list excludes non-MARLO and inactive Global Units, so a unit missing from the screen is a
   `global_units.is_marlo` / `is_active` question, not a parameters question.

## Change Recipes

**Create a new specificity / setting** → follow `AGENTS.md` → "Specificity Implementation Guide": one `parameters`
`INSERT` per `global_unit_type_id` (`1`, `3`, `4`), `category = '2'` and `format = '1'` for a boolean flag, plus the
constant in **both** `APConstants.java` files with value identical to `parameters.key`. It then appears on this screen
automatically, showing its default.

**Enable it for one Global Unit** → either this screen (Specificities tab → Yes → Save), or a `custom_parameters`
migration (template in AGENTS.md §2). Then make it visible to live sessions via `crp_refresh` (above).

**Change a value and see it immediately** → edit the value, set `crp_refresh = true` for that Global Unit, save; the
next request per session reloads the map and resets the flag.

**Rename a key** → Flyway `UPDATE parameters`, both `APConstants.java`, every usage (including FTL string literals,
which often hardcode the key instead of the constant). `custom_parameters` needs no change.

**Retire a parameter** → deactivate the `custom_parameters` rows (`is_active = 0`) and remove the code usages. Deleting
the catalog row breaks the screen's synthetic-default rendering for other units of the same type, so prefer leaving it.

## Specificity Preview Images

<!-- @akili-spec changes/specificity-previews (T06) -->

OFF / ON screenshots shown by the Preview control on the Specificities tab. They live in
`marlo-web/src/main/webapp/global/images/specificities/` as `<storedKey>-off.<ext>` and `<storedKey>-on.<ext>`, with
`<ext>` one of `png`, `jpg` or `webp` (see the previews rule below). A key gets a Preview control only when both files exist. "OFF" and "ON" name the flag value (`false` / `true`),
not whether the element is visible: for `homepage_hide_section_map`, ON hides the banner.

| Key | Captured | Global Unit | Phase | Role | Method | Crop |
|---|---|---|---|---|---|---|
| `innovation_section_active` | 2026-12-15 | AICCRA (45) | Reporting 2026 (431) | super admin | real toggle of `custom_parameters` on a throwaway DB copy, re-login | project side menu `#secondaryMenu`, cluster C102076, 2× device scale |
| `homepage_timeline_active` | 2026-12-15 | AICCRA (45) | Reporting 2026 (431) | super admin | real toggle, re-login | top 600 px of the dashboard content (`.marlo-content`), 1366 px viewport |
| `homepage_hide_section_map` | 2026-12-15 | AICCRA (45) | Reporting 2026 (431) | super admin | real toggle, re-login; banner "What is a Cluster?" stored for the unit | same crop as the timeline pair; its OFF image is the timeline ON image |
| `deliverable_melia_module_active` | 2026-12-15 | AICCRA (45) | Reporting 2026 (431) | super admin | real toggle, re-login | "Contribution" card of deliverable D24545 (cluster C102076) |

Fixed overlays (chat widget, help button, cookie banner) were hidden before capture. All images are under
200 KB (the recommended size; the guard's hard limit is 400 KB), at least 600 px wide, and show no personal data.
To add a preview: capture both states the same way, crop to the affected area, name the files after the stored key
(rule 3 below), optionally add `marloParameters.appearsIn.<storedKey>` to `global.properties`, and run
`SpecificityPreviewImagesTest` (it fails on a bad name, an unpaired image, two files for one state, or a file over
400 KB).

### Specificity Sections

<!-- @akili-spec changes/specificity-sections (T11) -->

Since CHG-SPECSECT-001 the grouping of the Specificities tab lives in the database. This replaces the `area` grouping
of CHG-SPECPREV-001 (its D1 / DA-001) and the area rule of CHG-SPECGATE-001.

| Piece | What it is |
|---|---|
| `parameter_sections` | One row per section: `code` (unique, case-insensitive, immutable, `^[a-z][a-zA-Z0-9]{1,49}$`; `other`, `none`, `mixed` are reserved), `name` (English, unique case-insensitive, up to 100 chars), `description`, `sort_order`, `is_active`. Never hard-deleted: a section is deactivated, and an inactive section's rows show under *Other*. |
| `parameters.section_id` | Nullable FK to `parameter_sections.id` (`ON DELETE RESTRICT`), mapped lazily as `Parameter.section` (`Parameters.hbm.xml:30`). `NULL` = *Other*. |
| Seed | `V2_6_0_20261215_1502__CreateParameterSections.sql` (DDL) and `V2_6_0_20261215_1512__SeedParameterSections.sql` (12 sections and the backfill of existing keys, joined by section **code**, never by numeric id). |
| `parameter_section_history` | Insert-only audit. Events: `SECTION_CREATED`, `SECTION_RENAMED`, `SECTION_DESCRIPTION_CHANGED`, `CATALOG_REORDERED`, `SECTION_ACTIVATED`, `SECTION_DEACTIVATED`, `KEY_REASSIGNED`. Each row carries the acting Super Admin, old and new value, and for a reassignment the stored key. `none` and `mixed` stand in for "no section" and "rows disagreed" in old/new codes. |

**Two screens, both Super Admin only and POST-only for writes** (a GET never writes):

- **Specificities tab** (`/superadmin/marloParameters.do`): `CrpParametersAction.prepare()` loads the whole section
  catalog once (`ParameterSectionManager.findAll()`) and builds the groups: active sections in `sort_order`, then
  *Other*. Each row shows its section name as text with a pencil button; the pencil opens the section select
  (`marloParameters.js`, `.spec-section-*`). Enter or leaving the editor confirms; Esc or Cancel restores the saved
  value. Leaving the editor by any means confirms. A specificity with no
  section lands under *Other* with no warning. The page posts only the rows whose value changed, as
  `sectionAssignments['<storedKey>']`. `save()` keeps the `custom_parameters` loop as is, then
  `applySectionAssignments` calls `ParameterManager.reassignSection(key, sectionId, user)`, which updates **every**
  `parameters` row with that key (all global unit types) and writes one `KEY_REASSIGNED` history row.
- **Specificity sections** (`/superadmin/specificitySections.do`, menu entry in both menu branches): edit the
  catalog (create, rename, describe, reorder, activate or deactivate). `SpecificitySectionValidator` runs under
  `validate()` guarded by `save`; the code of a stored section cannot change.

**Reassigning a key is a screen action, never a migration.** A later migration must not `UPDATE parameters SET
section_id`; the seed is the single exception, and only because it is the gate baseline.

### Specificity migrations and previews (no metadata file)

<!-- @akili-spec changes/specificity-tab-simplify (T05) -->

Since CHG-SPECSIMP-001 three rules hold. Each replaces a rule of the metadata-file era (CHG-SPECPREV-001,
CHG-SPECGATE-001, CHG-SPECSECT-001).

**1. No JSON; the metadata-derived chips and filter are gone, the section chips and filter stay.** The metadata
file, its loader class, the chips and the filter built from it, and the i18n labels those chips used are gone. The
section chips, the section filter and their labels (`marloParameters.filter.sections`, `marloParameters.section.*`)
are unchanged. A specificity is a row like any other: nothing beyond the migration, the two `APConstants` files and
the usage is needed, and no log line is written about missing metadata. Section names come from
`parameter_sections.name`.

**Filter bar layout (CHG-SPECFILT-001).** The bar has two rows: row 1 = search, *Only enabled* switch and an end group
(`spec-filter-count` "Showing X of N", Clear all shown only while a filter is active, Expand/Collapse); row 2 = the
"Section" label and the chips. A section chip whose count is 0 and that is not pressed gets `aria-disabled="true"` and
ignores activation; a pressed chip and "All sections" are never disabled. The visible "Active filters" text is gone: the
full text goes to the hidden `.spec-filter-announce` node of the live region.

**2. The section is optional in a new-specificity migration.** A new `parameters` INSERT with no `section_id`
passes the gate, and the row shows under *Other* (no warning on screen; the Super Admin can assign a section later
with the pencil). The gate still fails, naming key and file, when a migration newer than its `BASELINE`
(`V2_6_0_20261215_1512__SeedParameterSections.sql`, `SpecificityMigrationGateTest.java:49`):

| Case | Fails |
|---|---|
| Section set by **numeric id** | Always. Use the code sub-select: `section_id` = `(SELECT id FROM parameter_sections WHERE code = '<code>')` |
| `UPDATE parameters` that moves a section | Always. Reassigning a key is a screen action |
| Section code **unknown or created later** | Create the section with `INSERT INTO parameter_sections` earlier in the same file or in an earlier migration |
| A statement that writes `parameters` but cannot be read (dynamic SQL, a procedure body, `UPDATE` of `category` or `key`, a non-literal key or category) | Fails closed. Rewrite it as `INSERT ... (cols) VALUES/SELECT` with a literal key and category, or exempt the file. A description literal that reads like a write (`'Update parameters for X'`) is flagged too |

`SpecificityMigrationGateTest` (with `SpecificityMigrationScanner`) runs in local `mvn test` and in the AKILI gates;
CI skips tests, so it does not run there. Versions are compared numerically, as Flyway orders them. The
`EXEMPTIONS` map in that test (file name to reason) skips a migration; every entry needs a non-empty reason and a
gated file that exists. It is empty today.

**3. Previews by file name.** A category-2 key shows a Preview control when both `<storedKey>-off.<ext>` and
`<storedKey>-on.<ext>` exist in `marlo-web/src/main/webapp/global/images/specificities/`, with `<ext>` one of `png`,
`jpg` or `webp`, lowercase (the two files may differ). The stored key is used (`crp_has_contact_point`, not the
displayed `system_has_contact_point`). `CrpParametersAction.getSpecificityPreview(storedKey)` lists the folder once
per action instance through `SpecificityPreviewImages`; a missing folder gives no previews and no error. The
"Appears in" text stays optional: `marloParameters.appearsIn.<storedKey>` in `global.properties`.
Clicking a thumbnail opens a native `<dialog class="spec-preview-viewer">` (rendered once, after the form, filled from the
clicked thumbnail's own panel) with both images at full size; each thumbnail is also a link, so without JavaScript or
with a modified click the file opens in a new tab (CHG-SPECVIEW-001).

The guard is `SpecificityPreviewImagesTest` (rule in `SpecificityPreviewImages.java`, shared with the page). It
fails, naming the file and the fix, on:

| Limit | Rule |
|---|---|
| Name pattern | `^<key>-(off\|on)\.<ext>$`, key = lowercase letters, digits, `_` |
| Extension | `png`, `jpg`, `webp` only |
| Pairing | An image with no partner of the other state |
| Ambiguity | More than one OFF or more than one ON for a key. The page shows **no** preview for that key |
| Size | Over 400 KB (`MAX_SIZE_BYTES` = 409,600 bytes) |

**Accepted gap (DD-11).** The guard does **not** check that the key exists. A correctly paired image for a
misspelled key passes and simply never shows, because no test can read a complete key list. Check live that your
pair shows on its row.

**Steps when you add a specificity** (after the two `APConstants` files and the usage):

1. In the migration, optionally set the section with the code sub-select above. Without it the row shows under
   *Other*.
2. Preview images stay optional: without them the row simply has no Preview control.

**Preview catalog (2026-12-15).** `innovation_section_active`, `homepage_timeline_active`,
`homepage_hide_section_map`, `deliverable_melia_module_active`. Capture method per key is in the table above.

**Archived history.** The metadata-file gate and its runtime safety net are in the archived CHG-SPECGATE-001 spec
(2026-12-15). The runtime WARN is gone with the file.

### Notes on individual specificities

- `crp_multiple_coa`: no code reader was found under its constant (P-11 search, 2026-12-15); the constant exists
  only in the two `APConstants.java` files. Its `projects` section rests on the parameter description only.
  Re-check it if a reader appears, or remove the key if it is retired.

## Boundaries — What This Spec Does *Not* Cover

- `bi_parameters` (`BiParameters`) — a separate table for the BI module, with its own manager and screens.
  The TIP module, its `tip_parameters` table (`TipParameters`) and the three `tip_*_active` specificities were removed 2026-12-14, spec `changes/remove-tip-module`.
  Recovery: the code is recoverable from git history; restore it with `git revert` of the code commits `c2054e92e1` (routes, views, menus), `ef787724a0` (data layer, constants, PP email), `f66240fa09` (i18n), branch hashes, see `docs/specs/archive/2026-12-15-changes--remove-tip-module/archive-summary.md`. Never revert the migration commit: its files are already applied. Re-create the table (empty, no data was kept) and re-insert the specificities with new forward migrations.
- The CRP-admin-level screens (`crp/admin/*`), which edit a different set of per-CRP configuration.
- Roles and permissions themselves (only the Roles-category *parameter values*, which are role ids, are in scope).
