#!/usr/bin/env python3 -I
"""CHG-PARTUNIT-001 T13b -- fixtures on partunit_probe (refuses on any other DB). Marked PROBE-T13 / 'T13 probe'.
Usage: t13-fixtures.py normal <name>            one pending unit-45 request pair (France, no active institution of that name)
       t13-fixtures.py dup <name> [country]     an ACTIVE institution with a headquarters in <country> (default 78) and a
                                                 pending unit-45 request pair of the same name and country
Prints the institution id (dup only) and the request original / copy ids."""
import sys, os
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from lib import sql, one
REQ = int(one("SELECT id FROM users WHERE email='probe-t08-req45@example.invalid'"))
COLS = ("partner_name, acronym, institution_type_id, loc_element_id, web_page, is_office, request_source, is_active, "
        "active_since, created_by, global_unit_id, id_phase")
def q(s): return "'" + s.replace("\\", "\\\\").replace("'", "''") + "'"
def pair(name, country):
    vals = "%s, 'T13P', 31, %d, 'https://t13.example', 0, 'PROBE-T13', 1, NOW(), %d, 45, 431" % (q(name), country, REQ)
    sql("INSERT INTO partner_requests (%s) VALUES (%s);" % (COLS, vals))
    o = int(one("SELECT MAX(id) FROM partner_requests"))
    sql("INSERT INTO partner_requests (%s, partner_request_id, is_modified) VALUES (%s, %d, 0);" % (COLS, vals, o))
    return o, int(one("SELECT MAX(id) FROM partner_requests"))
mode, name = sys.argv[1], sys.argv[2]
country = int(sys.argv[3]) if len(sys.argv) > 3 else 78
if mode == "dup":
    sql("INSERT INTO institutions (name, acronym, institution_type_id, is_active, created_by) VALUES (%s,'T13I',31,1,%d);" % (q(name), REQ))
    i = int(one("SELECT MAX(id) FROM institutions"))
    sql("INSERT INTO institutions_locations (institution_id, loc_element_id, is_headquater) VALUES (%d,%d,1);" % (i, country))
    print("institution", i)
print("request original/copy", pair(name, country))
