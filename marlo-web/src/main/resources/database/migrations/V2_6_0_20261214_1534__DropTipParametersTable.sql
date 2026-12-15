-- Spec changes/remove-tip-module: drop the tip_parameters table. DDL-only and idempotent:
-- IF EXISTS makes it a no-op where the table is absent.
DROP TABLE IF EXISTS tip_parameters;
