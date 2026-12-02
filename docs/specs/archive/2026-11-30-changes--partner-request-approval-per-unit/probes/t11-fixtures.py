#!/usr/bin/env python3 -I
"""CHG-PARTUNIT-001 T11 -- two extra pending unit-45 request pairs on partunit_probe (refuses on any other DB).
Marked: request_source 'PROBE-T11', names 'T11 probe ...'. Prints the original/copy ids."""
import sys, os
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from lib import sql, one
REQ = int(one("SELECT id FROM users WHERE email='probe-t08-req45@example.invalid'"))
COLS = ("partner_name, acronym, institution_type_id, loc_element_id, web_page, is_office, request_source, is_active, "
        "active_since, created_by, global_unit_id, id_phase")
def pair(name, gu=45, country=78, phase=431):
    vals = "'%s', 'T11P', 31, %d, 'https://t11.example', 0, 'PROBE-T11', 1, NOW(), %d, %d, %d" % (name, country, REQ, gu, phase)
    sql("INSERT INTO partner_requests (%s) VALUES (%s);" % (COLS, vals))
    o = int(one("SELECT MAX(id) FROM partner_requests"))
    sql("INSERT INTO partner_requests (%s, partner_request_id, is_modified) VALUES (%s, %d, 0);" % (COLS, vals, o))
    return o, int(one("SELECT MAX(id) FROM partner_requests"))
for n in ("T11 probe Reject Admin 45", "T11 probe Reject Superadmin 45"):
    print(n, pair(n))
