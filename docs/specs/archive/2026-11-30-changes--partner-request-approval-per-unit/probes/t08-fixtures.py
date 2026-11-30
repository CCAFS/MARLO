#!/usr/bin/env python3 -I
"""CHG-PARTUNIT-001 T08 -- request fixtures on partunit_probe (refuses on any other database).
Creates marked rows ('T08 probe', request_source 'PROBE-T08'); prints a JSON map of the ids."""
import json, sys, os
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from lib import sql, one
REQ = int(one("SELECT id FROM users WHERE email='probe-t08-req45@example.invalid'"))
COLS = ("partner_name, acronym, institution_type_id, loc_element_id, web_page, is_office, request_source, is_active, "
        "active_since, created_by, global_unit_id, id_phase")
def q(s): return "'" + s.replace("\\", "\\\\").replace("'", "''") + "'"
def pair(name, gu, country=78, phase=431):
    g = "NULL" if gu is None else str(gu)
    vals = "%s, 'T08P', 31, %d, 'https://t08.example', 0, 'PROBE-T08', 1, NOW(), %d, %s, %d" % (q(name), country, REQ, g, phase)
    sql("INSERT INTO partner_requests (%s) VALUES (%s);" % (COLS, vals))
    o = int(one("SELECT MAX(id) FROM partner_requests"))
    sql("INSERT INTO partner_requests (%s, partner_request_id, is_modified) VALUES (%s, %d, 0);" % (COLS, vals, o))
    return int(one("SELECT MAX(id) FROM partner_requests"))
def inst(name, country=None):
    sql("INSERT INTO institutions (name, acronym, institution_type_id, is_active, created_by) VALUES (%s,'T08I',31,1,%d);" % (q(name), REQ))
    i = int(one("SELECT MAX(id) FROM institutions"))
    if country:
        sql("INSERT INTO institutions_locations (institution_id, loc_element_id, is_headquater) VALUES (%d,%d,1);" % (i, country))
    return i
def office(host, gu, label, country=113):
    cols = ("partner_name, acronym, institution_type_id, loc_element_id, is_office, institution_id, request_source, is_active, "
            "active_since, created_by, global_unit_id, id_phase")
    phase = 431 if gu == 45 else 449
    sql("INSERT INTO partner_requests (%s) VALUES (%s,'T08P',31,%d,1,%d,'PROBE-T08',1,NOW(),%d,%d,%d);" % (cols, q(label), country, host, REQ, gu, phase))
    return int(one("SELECT MAX(id) FROM partner_requests"))
ids = {}
ids["p45_accept"] = pair("T08 probe Accept 45", 45)
ids["p45_reject"] = pair("T08 probe Reject 45", 45)
ids["p45_edit"] = pair("T08 probe Edit 45", 45)
ids["p45_dup"] = pair("t08  PROBE duplicate institute ", 45, 80)
ids["p45_html"] = pair("t08 a <b>b</b>", 45, 113)
ids["p47_a"] = pair("T08 probe Crafted 47", 47, 78, 449)
ids["p47_b"] = pair("T08 probe SA decides 47", 47, 78, 449)
ids["p47_c"] = pair("T08 probe Filter 47", 47, 78, 449)
ids["p_nounit"] = pair("T08 probe No Unit", None)
ids["inst_dup"] = inst("T08 Probe Duplicate Institute", 80)
ids["inst_html"] = inst("T08 A <b>B</b>", 113)
ids["inst_dup_lc"] = None
# the html institution is matched by the normalized name of the request: lower-case, same spaces
sql("UPDATE institutions SET name='t08 A <b>B</b>' WHERE id=%d;" % ids["inst_html"])
for k in ("h_acc", "h_rej", "h_mix1", "h_mix2"):
    ids[k] = inst("T08 probe host " + k)
ids["o_acc"] = [office(ids["h_acc"], 45, "T08 probe office accept A"), office(ids["h_acc"], 45, "T08 probe office accept B")]
ids["o_rej"] = [office(ids["h_rej"], 45, "T08 probe office reject A"), office(ids["h_rej"], 45, "T08 probe office reject B")]
ids["o_mix1"] = [office(ids["h_mix1"], 45, "T08 probe mixed1 45"), office(ids["h_mix1"], 47, "T08 probe mixed1 47")]
ids["o_mix2"] = [office(ids["h_mix2"], 45, "T08 probe mixed2 45"), office(ids["h_mix2"], 47, "T08 probe mixed2 47")]
json.dump(ids, open(os.path.join(os.path.dirname(os.path.abspath(__file__)), "t08-ids.json"), "w"), indent=1)
print(json.dumps(ids))
