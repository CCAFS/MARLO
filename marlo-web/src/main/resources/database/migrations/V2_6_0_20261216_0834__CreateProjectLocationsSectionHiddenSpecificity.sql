-- Specificity project_locations_section_hidden: hides the Locations section of projects for a global unit.
--
-- ON  -> the section leaves the project menu, completeness and submission, is not validated, and its page is refused.
--        Stored locations are kept, so turning the flag off restores the section with its data.
-- OFF -> the section behaves as before. This is the default.
--
-- No custom_parameters rows are created on purpose: the flag is OFF for every global unit until a superadmin enables
-- it for a unit in Superadmin > Parameters. The flag is read uncached, per unit, from its custom_parameters row, so a
-- missing row means OFF (see docs/specs/changes/project-locations-specificity).
--
-- Safe in every environment:
-- * the parameter insert is guarded, because parameters has no unique index on `key`;
-- * no global unit, parameter or user id is assumed: one row per global unit type;
-- * DML only and idempotent: a second run inserts nothing.

INSERT INTO parameters (global_unit_type_id, `key`, `description`, `format`, default_value, category)
SELECT t.type_id, 'project_locations_section_hidden', 'Hides the Locations section of projects: it leaves the project menu, completeness and submission, is not validated, and its page is refused. Stored locations are kept.', '1', 'false', '2'
FROM (SELECT '1' AS type_id UNION ALL SELECT '3' UNION ALL SELECT '4') AS t
WHERE NOT EXISTS (SELECT 1 FROM parameters WHERE `key` = 'project_locations_section_hidden' AND global_unit_type_id = t.type_id);
