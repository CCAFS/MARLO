-- T08 fixtures, partunit_probe ONLY. Marker: emails probe-t08-*@example.invalid, names 'T08 probe*', request_source 'PROBE-T08'.
SET @pw = MD5('t08-probe-local');
INSERT INTO users (first_name,last_name,username,email,password,is_cgiar_user,is_active,auto_save,agree_terms,active_since) VALUES
 ('Probe','Admin45','probe-t08-admin45','probe-t08-admin45@example.invalid',@pw,0,1,0,1,NOW()),
 ('Probe','Dm45','probe-t08-dm45','probe-t08-dm45@example.invalid',@pw,0,1,0,1,NOW()),
 ('Probe','Requester45','probe-t08-req45','probe-t08-req45@example.invalid',@pw,0,1,0,1,NOW()),
 ('Probe','Admin47','probe-t08-admin47','probe-t08-admin47@example.invalid',@pw,0,1,0,1,NOW());
INSERT INTO crp_users (user_id,is_active,global_unit_id) SELECT id,1,45 FROM users WHERE email IN ('probe-t08-admin45@example.invalid','probe-t08-dm45@example.invalid','probe-t08-req45@example.invalid');
INSERT INTO crp_users (user_id,is_active,global_unit_id) SELECT id,1,47 FROM users WHERE email='probe-t08-admin47@example.invalid';
INSERT INTO user_roles (user_id,role_id) SELECT id,417 FROM users WHERE email='probe-t08-admin45@example.invalid';
INSERT INTO user_roles (user_id,role_id) SELECT id,429 FROM users WHERE email='probe-t08-dm45@example.invalid';
INSERT INTO user_roles (user_id,role_id) SELECT id,422 FROM users WHERE email='probe-t08-req45@example.invalid';
INSERT INTO user_roles (user_id,role_id) SELECT id,479 FROM users WHERE email='probe-t08-admin47@example.invalid';
-- unit 45 to MARLO mode (was true = CLARISA mode)
UPDATE custom_parameters SET value='false' WHERE id=2725 AND global_unit_id=45;
SELECT id,email FROM users WHERE email LIKE 'probe-t08-%';

-- Step 5 persona replacement. Reconstructed from the DB state (users 4009 / 4012, active_since 27 s apart). Reason (recorded
-- in execution.md, T08 checkpoint 1): Shiro's authorization cache kept stale permissions for dm45, so a new principal was needed. Step 5 runs as probe-t08-dm45b, NOT as probe-t08-dm45 created above.
-- UPDATE users SET is_active=0 WHERE email='probe-t08-dm45@example.invalid';
-- INSERT INTO users (first_name,last_name,username,email,password,is_cgiar_user,is_active,auto_save,agree_terms,active_since)
--   VALUES ('Probe','Dm45b','probe-t08-dm45b','probe-t08-dm45b@example.invalid',@pw,0,1,0,1,NOW());
-- INSERT INTO crp_users (user_id,is_active,global_unit_id) SELECT id,1,45 FROM users WHERE email='probe-t08-dm45b@example.invalid';
-- INSERT INTO user_roles (user_id,role_id) SELECT id,429 FROM users WHERE email='probe-t08-dm45b@example.invalid';
-- Measured persona (rows): t08-s5-dm-persona.out.
