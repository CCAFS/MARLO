-- CHG-SPECSECT-001 (T01): sections of the Specificities tab, curated by Super Admin.
-- * parameter_sections: the catalog (code, name, description, display order, active state).
-- * parameters.section_id: the section of a specificity key. NULL means "Other" (no section).
-- * parameter_section_history: insert-only trail of catalog changes and key reassignments.
-- DDL only: the 12 seeded sections and the backfill of parameters.section_id ship in the seed migration.
--
-- Safe in every environment: every statement is guarded, so a second run (or a run after a partial one) changes
-- nothing. No global unit, phase, user or row id is assumed.

CREATE TABLE IF NOT EXISTS parameter_sections (
  id bigint(20) NOT NULL AUTO_INCREMENT,
  code varchar(50) NOT NULL,
  name varchar(100) NOT NULL,
  description text NULL,
  sort_order int(11) NOT NULL,
  is_active tinyint(1) NOT NULL DEFAULT 1,
  active_since timestamp NULL DEFAULT CURRENT_TIMESTAMP,
  created_by bigint(20) NULL,
  modified_by bigint(20) NULL,
  modification_justification text NULL,
  CONSTRAINT parameter_sections_pk PRIMARY KEY (id),
  CONSTRAINT parameter_sections_created_by_fk FOREIGN KEY (created_by) REFERENCES users(id),
  CONSTRAINT parameter_sections_modified_by_fk FOREIGN KEY (modified_by) REFERENCES users(id),
  UNIQUE INDEX parameter_sections_code_uk (code)
)
ENGINE=InnoDB
DEFAULT CHARSET=utf8mb4
COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE IF NOT EXISTS parameter_section_history (
  id bigint(20) NOT NULL AUTO_INCREMENT,
  event varchar(50) NOT NULL,
  section_id bigint(20) NULL,
  parameter_key varchar(500) NULL,
  old_value text NULL,
  new_value text NULL,
  user_id bigint(20) NOT NULL,
  created_at timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP,
  CONSTRAINT parameter_section_history_pk PRIMARY KEY (id),
  CONSTRAINT parameter_section_history_section_id_fk FOREIGN KEY (section_id) REFERENCES parameter_sections(id),
  CONSTRAINT parameter_section_history_user_id_fk FOREIGN KEY (user_id) REFERENCES users(id),
  INDEX parameter_section_history_section_idx (section_id)
)
ENGINE=InnoDB
DEFAULT CHARSET=utf8mb4
COLLATE=utf8mb4_0900_ai_ci;

-- parameters.section_id: nullable, so every existing row stays valid and "no section" means "Other".
SET @has_section_id = (SELECT COUNT(*) FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'parameters' AND COLUMN_NAME = 'section_id');
SET @add_section_id = IF(@has_section_id = 0,
  'ALTER TABLE parameters ADD COLUMN section_id bigint(20) NULL',
  'SELECT 1');
PREPARE add_section_id FROM @add_section_id;
EXECUTE add_section_id;
DEALLOCATE PREPARE add_section_id;

SET @has_section_idx = (SELECT COUNT(*) FROM information_schema.STATISTICS
  WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'parameters' AND INDEX_NAME = 'parameters_section_idx');
SET @add_section_idx = IF(@has_section_idx = 0,
  'ALTER TABLE parameters ADD INDEX parameters_section_idx (section_id)',
  'SELECT 1');
PREPARE add_section_idx FROM @add_section_idx;
EXECUTE add_section_idx;
DEALLOCATE PREPARE add_section_idx;

-- ON DELETE RESTRICT: sections are deactivated, never hard-deleted.
SET @has_section_fk = (SELECT COUNT(*) FROM information_schema.TABLE_CONSTRAINTS
  WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'parameters'
    AND CONSTRAINT_NAME = 'parameters_section_id_fk' AND CONSTRAINT_TYPE = 'FOREIGN KEY');
SET @add_section_fk = IF(@has_section_fk = 0,
  'ALTER TABLE parameters ADD CONSTRAINT parameters_section_id_fk FOREIGN KEY (section_id) REFERENCES parameter_sections(id) ON DELETE RESTRICT',
  'SELECT 1');
PREPARE add_section_fk FROM @add_section_fk;
EXECUTE add_section_fk;
DEALLOCATE PREPARE add_section_fk;
