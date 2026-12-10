-- A2-2743: the Alliance Alignment and Cross-cutting alignment (One CGIAR Alignment) tabs of the OICR form leave
-- AICCRA-FSRP IV, the same way they left its innovation form (A2-2613).
--
-- 1. oicr_alliance_alignment_active: the Alliance Alignment tab (primary and related levers, SDG targets).
--    ON  -> the tab shows when an Alliance center contributes, and Check for missing fields validates it (as before).
--    OFF -> the tab never shows and is not validated. Its fields stay in the form, hidden, so a save posts the stored
--           answers back unchanged and earlier phases and the summary keep them.
-- 2. oicr_cross_cutting_alignment_active: the Cross-cutting alignment (One CGIAR Alignment) tab (CGIAR contribution,
--    Impact Area and 2030 Global Targets). Same ON / OFF behaviour.
--
-- Both are ON for every global unit and OFF for the one with acronym AICCRA_III. To change a unit later, update its
-- custom_parameters row, or use System Admin > Parameters > Specificities.
--
-- Safe in every environment:
-- * the parameter inserts are guarded, because parameters has no unique index on `key`;
-- * no global unit, parameter or user id is assumed: units are matched by global unit type, FSRP IV by acronym;
-- * every unit gets an explicit row: ValidSessionCrpInterceptor only replaces the keys the new unit has rows for, so
--   a missing row would keep a stale value in the session after switching units;
-- * created_by and modified_by resolve the seed account 3 when it exists and NULL when it does not.

-- 1. Alliance Alignment tab
INSERT INTO parameters (global_unit_type_id, `key`, `description`, `format`, default_value, category)
SELECT t.type_id, 'oicr_alliance_alignment_active', 'Show the Alliance Alignment tab of the OICR form when an Alliance center contributes, and validate it.', '1', 'true', '2'
FROM (SELECT '1' AS type_id UNION ALL SELECT '3' UNION ALL SELECT '4') AS t
WHERE NOT EXISTS (SELECT 1 FROM parameters WHERE `key` = 'oicr_alliance_alignment_active' AND global_unit_type_id = t.type_id);

INSERT INTO custom_parameters (parameter_id, `value`, created_by, is_active, active_since, modified_by, modification_justification, global_unit_id)
SELECT p.id, IF(g.acronym = 'AICCRA_III', 'false', 'true'), (SELECT u.id FROM users u WHERE u.id = 3), 1, NOW(),
  (SELECT u.id FROM users u WHERE u.id = 3), 'A2-2743: OICR Alliance Alignment tab (hidden for AICCRA-FSRP IV)', g.id
FROM global_units AS g
INNER JOIN parameters AS p ON p.global_unit_type_id = g.global_unit_type_id
WHERE p.`key` = 'oicr_alliance_alignment_active'
  AND NOT EXISTS (SELECT 1 FROM custom_parameters cp WHERE cp.parameter_id = p.id AND cp.global_unit_id = g.id);

-- 2. Cross-cutting alignment (One CGIAR Alignment) tab
INSERT INTO parameters (global_unit_type_id, `key`, `description`, `format`, default_value, category)
SELECT t.type_id, 'oicr_cross_cutting_alignment_active', 'Show the Cross-cutting alignment (One CGIAR Alignment) tab of the OICR form (CGIAR contribution, Impact Area and Global Targets), and validate it.', '1', 'true', '2'
FROM (SELECT '1' AS type_id UNION ALL SELECT '3' UNION ALL SELECT '4') AS t
WHERE NOT EXISTS (SELECT 1 FROM parameters WHERE `key` = 'oicr_cross_cutting_alignment_active' AND global_unit_type_id = t.type_id);

INSERT INTO custom_parameters (parameter_id, `value`, created_by, is_active, active_since, modified_by, modification_justification, global_unit_id)
SELECT p.id, IF(g.acronym = 'AICCRA_III', 'false', 'true'), (SELECT u.id FROM users u WHERE u.id = 3), 1, NOW(),
  (SELECT u.id FROM users u WHERE u.id = 3), 'A2-2743: OICR Cross-cutting alignment tab (hidden for AICCRA-FSRP IV)', g.id
FROM global_units AS g
INNER JOIN parameters AS p ON p.global_unit_type_id = g.global_unit_type_id
WHERE p.`key` = 'oicr_cross_cutting_alignment_active'
  AND NOT EXISTS (SELECT 1 FROM custom_parameters cp WHERE cp.parameter_id = p.id AND cp.global_unit_id = g.id);
