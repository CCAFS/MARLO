#!/usr/bin/env python3 -I
"""T08 step 4 green repeat: fresh pending unit-47 fixtures (a partner pair and an office row), after the falsifier consumed the first ones.
partunit_probe only (lib refuses any other database). Updates t08-ids.json: p47_a and o_mix2[1] now point at the new rows."""
import json, os, sys
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from lib import sql, one
REQ = int(one("SELECT id FROM users WHERE email='probe-t08-req45@example.invalid'"))
ids = json.load(open(os.path.join(os.path.dirname(os.path.abspath(__file__)), "t08-ids.json")))
COLS = "partner_name, acronym, institution_type_id, loc_element_id, web_page, is_office, request_source, is_active, active_since, created_by, global_unit_id, id_phase"
vals = "'T08 probe Crafted 47 (second)', 'T08P', 31, 78, 'https://t08.example', 0, 'PROBE-T08', 1, NOW(), %d, 47, 449" % REQ
sql("INSERT INTO partner_requests (%s) VALUES (%s);" % (COLS, vals)); o = int(one("SELECT MAX(id) FROM partner_requests"))
sql("INSERT INTO partner_requests (%s, partner_request_id, is_modified) VALUES (%s, %d, 0);" % (COLS, vals, o)); cp = int(one("SELECT MAX(id) FROM partner_requests"))
sql("INSERT INTO partner_requests (partner_name, acronym, institution_type_id, loc_element_id, is_office, institution_id, request_source, is_active, active_since, created_by, global_unit_id, id_phase) VALUES ('T08 probe mixed2 47 (second)','T08P',31,113,1,%d,'PROBE-T08',1,NOW(),%d,47,449);" % (ids["h_mix2"], REQ)); off = int(one("SELECT MAX(id) FROM partner_requests"))
ids["p47_a_used_by_falsifier"] = ids["p47_a"]; ids["o_mix2_used_by_falsifier"] = ids["o_mix2"][1]
ids["p47_a"] = cp; ids["o_mix2"] = [ids["o_mix2"][0], off]
json.dump(ids, open(os.path.join(os.path.dirname(os.path.abspath(__file__)), "t08-ids.json"), "w"), indent=1)
print("new unit-47 fixtures: copy", cp, "office", off)
