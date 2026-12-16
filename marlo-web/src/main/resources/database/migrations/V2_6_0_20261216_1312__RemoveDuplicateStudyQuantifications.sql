-- A2-2841: remove the duplicated quantification rows of the OICR (expected study) quantifications.
-- A row is a duplicate when an older row (smaller id) holds the same OICR, phase and values. The text columns are
-- compared as binary strings, so values differing only by case or by trailing spaces are kept apart, as the
-- application keeps them.
-- Every row to delete is first copied, unchanged, into project_expected_study_quantifications_bkp_a2841, which is
-- kept for a later release to drop. The DELETE removes a row only when its backup copy is identical to it in every
-- column. Safe to run more than once: a second run copies and deletes 0 rows.

CREATE TABLE IF NOT EXISTS project_expected_study_quantifications_bkp_a2841
  LIKE project_expected_study_quantifications;

INSERT INTO project_expected_study_quantifications_bkp_a2841
SELECT a.*
FROM project_expected_study_quantifications a
WHERE EXISTS (
    SELECT 1
    FROM project_expected_study_quantifications b
    WHERE b.id < a.id
      AND b.expected_id <=> a.expected_id
      AND b.id_phase <=> a.id_phase
      AND CAST(b.type_quantification AS BINARY) <=> CAST(a.type_quantification AS BINARY)
      AND b.number <=> a.number
      AND CAST(b.target_unit AS BINARY) <=> CAST(a.target_unit AS BINARY)
      AND CAST(b.comments AS BINARY) <=> CAST(a.comments AS BINARY)
      AND b.quantification_type_id <=> a.quantification_type_id
  )
  AND a.id NOT IN (SELECT k.id FROM project_expected_study_quantifications_bkp_a2841 k);

DELETE a
FROM project_expected_study_quantifications a
JOIN project_expected_study_quantifications_bkp_a2841 k
  ON k.id = a.id
  AND k.expected_id <=> a.expected_id
  AND k.id_phase <=> a.id_phase
  AND CAST(k.type_quantification AS BINARY) <=> CAST(a.type_quantification AS BINARY)
  AND k.number <=> a.number
  AND CAST(k.target_unit AS BINARY) <=> CAST(a.target_unit AS BINARY)
  AND CAST(k.comments AS BINARY) <=> CAST(a.comments AS BINARY)
  AND k.quantification_type_id <=> a.quantification_type_id
JOIN project_expected_study_quantifications b
  ON b.id < a.id
  AND b.expected_id <=> a.expected_id
  AND b.id_phase <=> a.id_phase
  AND CAST(b.type_quantification AS BINARY) <=> CAST(a.type_quantification AS BINARY)
  AND b.number <=> a.number
  AND CAST(b.target_unit AS BINARY) <=> CAST(a.target_unit AS BINARY)
  AND CAST(b.comments AS BINARY) <=> CAST(a.comments AS BINARY)
  AND b.quantification_type_id <=> a.quantification_type_id;
