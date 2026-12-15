-- Spec changes/remove-tip-module: remove the three TIP specificities (tip_section_active,
-- tip_security_active, tip_notification_email_active). DML-only and idempotent: it matches by key
-- (never by id or global unit) and affects 0 rows where the keys are absent.

-- Children first: custom_parameters.parameter_id references parameters.id.
DELETE FROM custom_parameters
WHERE parameter_id IN (
  SELECT p.id FROM (
    SELECT id FROM parameters
    WHERE `key` IN ('tip_section_active', 'tip_security_active', 'tip_notification_email_active')
  ) p
);

DELETE FROM parameters
WHERE `key` IN ('tip_section_active', 'tip_security_active', 'tip_notification_email_active');
