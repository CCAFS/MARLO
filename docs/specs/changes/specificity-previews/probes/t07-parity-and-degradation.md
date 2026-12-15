# T07 evidence: save parity (AC-005), degradation (AC-006), stored key (AC-007), access (AC-009)

**Captured:** 2026-12-15. **Code:** `feature/specificity-previews` at `88435889f8` (T01-T06). **Instance:** second local
instance, `http://localhost:8081/marlo-web/`, super admin. **Database:** the same throwaway copy `zz_specprev` that
`baseline-save.md` used (1738 `custom_parameters` rows, `MAX(id)` 2868, `auditlog` 961). Mail went to `127.0.0.1:1`
(`was sent after` count in the run log = 0).

## AC-005 parity (method and value change identical to `baseline-save.md`)

Before each run the two rows were put back to the baseline's starting values (id 2192 = false, id 2298 = true) and the
table was dumped (`id, global_unit_id, parameter_id, value, is_active, modified_by, active_since`, ordered by id);
compared with `diff` after each save. Both dumps cover the `is_active` flips because the column is in the dump.

**Run 1, AICCRA block.** Collapsed `projects` and `deliverables`, filtered the Specificities search to `button_guide`
(1 of 87 rows visible), opened a preview, set `button_guide_active` No -> Yes, Save. `crps[` inputs in the form before
Save: 1744 (equals the baseline's 1744).

| id | global_unit_id | parameter | value | is_active | modified_by / active_since |
|---|---|---|---|---|---|
| 2192 | 45 | 291 `button_guide_active` | false -> true | 1 -> 1 | unchanged |

Updated 1, inserted 0, soft-deleted 0, `is_active` flips 0. Rows 1738 -> 1738, `MAX(id)` 2868, `auditlog` 961.

**Run 2, AICCRA expanded then AICCRA_III expanded** (AICCRA had one group collapsed; the accordion closed it when
AICCRA_III opened). In AICCRA_III: collapsed `projects` and `deliverables`, filter `button_guide`, preview opened,
`button_guide_active` Yes -> No, Save. Inputs before Save: 1744.

| id | global_unit_id | parameter | value | is_active | modified_by / active_since |
|---|---|---|---|---|---|
| 2298 | 47 | 291 `button_guide_active` | true -> false | 1 -> 1 | unchanged |

Updated 1, inserted 0, soft-deleted 0, `is_active` flips 0. Rows 1738, `MAX(id)` 2868, `auditlog` 961.

Result: both diffs equal the baseline's diffs row for row. AC-005 PASS, including both clauses.

### Falsifier (T04 mutation)

In the exploded `marloParameters.js` only, `$row.hide()` in `applyParameterFilters` was replaced by `$row.remove()`.
Run 1 was repeated (preview opened first, because the filter removes the preview's row). Inputs before Save 1744,
after the filter 1056. Diff against the pre-run dump:

- soft-deleted rows (`is_active` 1 -> 0): **86**, all in the AICCRA block (`global_unit_id` 45); `is_active = 0` total 2 -> 88;
- the changed value (id 2192) and one `modified_by` change on id 2330 (global unit 47).

RED observed: 86 soft-deleted rows. The mutation was reverted (`cmp` against the source file: identical) and the
database restored from the pre-run dump: the full table equals the Run 2 dump byte for byte (`cmp`), 1738 rows, 2
inactive.

## AC-006 degradation

The loader is called once per request by `CrpParametersAction.getSpecificityMetadata()` and is not cached across
requests. It is inside the packaged jar, so "removed" was tested with the entry deleted from the exploded
`marlo-web-4.5.1-SNAPSHOT.jar` and the instance restarted; "corrupt" with a malformed
`WEB-INF/classes/specificities/specificity-metadata.json` (`{ "areas": [ not valid json`) that shadows the jar copy.

| State | Screen | Rows / groups / chips / previews | ERROR lines | Save |
|---|---|---|---|---|
| corrupt file | renders | 87 rows, one group `Other 87 of 87`, 0 chips, 0 previews, 1744 inputs | 1 per load | works: id 2192 true -> false written, 1738 rows, 2 inactive |
| file removed | renders | 87 rows, one group `Other 87 of 87`, 0 chips, 0 previews, 1744 inputs | 1 per load | works: id 2192 written, 1738 rows, 2 inactive |

The emitting call is `SpecificityMetadataLoader.java:84`:
`LOG.error("Specificity metadata unavailable, every specificity falls under Other. Source: {}, cause: {}", sourceName, e.getClass().getName());`
Log lines (ids shortened):

```
[ERROR] [SpecificityMetadataLoader] ...marloParameters.do: Specificity metadata unavailable, every specificity falls under Other. Source: /specificities/specificity-metadata.json, cause: com.fasterxml.jackson.core.JsonParseException
[ERROR] [SpecificityMetadataLoader] ... Source: /specificities/specificity-metadata.json, cause: java.io.IOException   (removed; 2 lines = the GET load and the Save request)
```

"One per load" means one per request that builds the action: the corrupt-file page load produced 1 line, the Save
request 1 line; the removed-file run produced 1 line for the page load and 1 for the Save request. State restored: jar
re-expanded from the unmodified WAR (entry present), shadow file deleted, WAR `cmp` identical to its backup.

## AC-007 stored key

With metadata loaded, the row displayed as `system_has_contact_point` (AICCRA, Specificities) sits in the `system`
group and carries one chip, `screen`. The metadata entry is `"crp_has_contact_point": {"area": "system", "effects":
["screen"]}`. No row shows the literal `crp_has_contact_point`. PASS.

## AC-009 Settings and Roles, access

- Runtime on the grouped screen, AICCRA block: Settings (`#type-0-45`) 10 rows, Roles (`#type-2-45`) 12 rows, each 1
  table, 1 search box, and 0 group / chip / filter / preview elements; first rows render `<strong>system_admin_active </strong>`
  and `<strong>system_pmu_rol </strong>`, the shape the unchanged macro produces.
- Code: `git diff origin/staging` on `marloParameters.ftl` removes only the two cache-bust query strings and the
  shared `<strong>` row line (replaced by the same `<strong>` plus branches guarded by the category-2 test); the Settings /
  Roles table branch at `marloParameters.ftl:167` is untouched. `CrpParametersAction.java` adds only metadata getters
  (`prepare()` / `save()` / `canAccessSuperAdmin()` unchanged; `NOT_AUTHORIZED` still returned at `:208`), and
  `struts-superadmin.xml` keeps `superAdminStack` on `marloParameters`.
- **Gap:** a live non-super-admin login was not run. It needs a second account that holds no super-admin role, and the
  only reachable credentials are the local super admin's; changing that user's role on the throwaway DB was judged
  too intrusive for a probe. The claim rests on the unchanged interceptor and `canAccessSuperAdmin()` guard above.
- **Gap:** no `staging` instance was available (port 8080 belongs to another session), so the Settings / Roles
  markup was compared by diff and runtime counts, not by an HTML diff against a staging render.
