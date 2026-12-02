#!/usr/bin/env python3 -I
"""CHG-PARTUNIT-001 T12 -- fixtures on partunit_probe (refuses on any other DB). Marked PROBE-T12 / 'T12 probe'."""
import sys, os, json
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from lib import sql, one
REQ = int(one("SELECT id FROM users WHERE email='probe-t08-req45@example.invalid'"))
COLS = ("partner_name, acronym, institution_type_id, loc_element_id, web_page, is_office, request_source, is_active, "
        "active_since, created_by, global_unit_id, id_phase")
vals = "'T12 probe Accept 45', 'T12P', 31, 78, 'https://t12.example', 0, 'PROBE-T12', 1, NOW(), %d, 45, 431" % REQ
sql("INSERT INTO partner_requests (%s) VALUES (%s);" % (COLS, vals))
o = int(one("SELECT MAX(id) FROM partner_requests"))
sql("INSERT INTO partner_requests (%s, partner_request_id, is_modified) VALUES (%s, %d, 0);" % (COLS, vals, o))
ids = {"p45_accept_original": o, "p45_accept_copy": int(one("SELECT MAX(id) FROM partner_requests"))}
def inst(name):
    sql("INSERT INTO institutions (name, acronym, institution_type_id, is_active, created_by) VALUES ('%s','T12I',31,1,%d);" % (name, REQ))
    return int(one("SELECT MAX(id) FROM institutions"))
def office(host, label, country):
    c = ("partner_name, acronym, institution_type_id, loc_element_id, is_office, institution_id, request_source, is_active, "
         "active_since, created_by, global_unit_id, id_phase")
    sql("INSERT INTO partner_requests (%s) VALUES ('%s','T12P',31,%d,1,%d,'PROBE-T12',1,NOW(),%d,45,431);" % (c, label, country, host, REQ))
    return int(one("SELECT MAX(id) FROM partner_requests"))
ids["host_accept"] = inst("T12 probe host accept")
ids["host_reject"] = inst("T12 probe host reject")
ids["o_accept"] = [office(ids["host_accept"], "T12 probe office accept %s" % n, c) for n, c in (("A", 113), ("B", 78), ("C", 80))]
ids["o_reject"] = [office(ids["host_reject"], "T12 probe office reject %s" % n, c) for n, c in (("A", 113), ("B", 78), ("C", 80))]
json.dump(ids, open(os.path.join(os.path.dirname(os.path.abspath(__file__)), "t12-ids.json"), "w"), indent=1)
print(json.dumps(ids))
