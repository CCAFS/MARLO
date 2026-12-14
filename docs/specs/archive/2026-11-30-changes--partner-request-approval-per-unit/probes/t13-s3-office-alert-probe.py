#!/usr/bin/env python3 -I
"""CHG-PARTUNIT-001 T13b -- redo of T12 step 3 (office alert), on partunit_probe. Submitted as req45 (a user of unit 45)
through the real endpoint /requestCountryOffice.do with the real parameter `countriesID=<ISO alpha-2>` (the multiple select of
projectPartners.ftl uses keyFieldName="isoAlpha2"; RequestCountryOfficeAction.prepare() reads APConstants.COUNTRIES_REQUEST_ID).
Evidence: partner_requests before/after and the new email_logs row. Addresses are redacted by the script itself: only
*@example.invalid probe addresses are printed; any other address becomes <redacted>."""
import sys, os, time
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from lib import *
RED = lambda v: re.sub(r"[A-Za-z0-9._%+-]+@(?!example\.invalid\b)[A-Za-z0-9.-]+\.[A-Za-z]{2,}", "<redacted>", v)
PH = "431"; project = "102076"; ISO = "GB"
REQ = int(one("SELECT id FROM users WHERE email='probe-t08-req45@example.invalid'"))
sql("INSERT INTO institutions (name, acronym, institution_type_id, is_active, created_by) VALUES ('T13 probe office host (no offices)','T13H',31,1,%d);" % REQ)
host = one("SELECT MAX(id) FROM institutions")
print("== T13 step 3: office alert, unit AICCRA (45), submitted as req45; host institution %s has no location" % host)
print("   offices of the host before:", one("SELECT COUNT(*) FROM institutions_locations WHERE institution_id=%s" % host),
      "| GB loc_element:", sql("SELECT id,name,iso_alpha_2 FROM loc_elements WHERE iso_alpha_2='%s'" % ISO))
cnt = lambda: one("SELECT COUNT(*) FROM partner_requests WHERE is_office=1 AND global_unit_id=45 AND institution_id=%s" % host)
tot = lambda: one("SELECT COUNT(*) FROM partner_requests")
print("   partner_requests total / office requests of the host (unit 45) before:", tot(), cnt())
ck, _, _ = login("req45", "AICCRA")
m0 = int(one("SELECT IFNULL(MAX(id),0) FROM email_logs"))
st, raw, hd = http_("POST", "/requestCountryOffice.do", {"projectID": project, "institutionID": host, "countriesID": ISO, "phaseID": PH}, cookie=ck)
print("   POST requestCountryOffice (countriesID=%s) ->" % ISO, st, re.sub(r"\s+", " ", raw)[:120])
time.sleep(5)
print("   partner_requests total / office requests of the host (unit 45) after:", tot(), cnt())
for r in sql("SELECT id,is_office,IFNULL(global_unit_id,'NULL'),IFNULL(loc_element_id,'NULL'),is_active,IFNULL(request_source,'') FROM partner_requests WHERE institution_id=%s" % host):
    print("   new request: id=%s is_office=%s unit=%s loc_element=%s is_active=%s source=%r" % tuple(r))
for r in sql("SELECT id,IFNULL(to_email,'NULL'),IFNULL(cc_email,'NULL'),IFNULL(bbc_email,'NULL'),IFNULL(global_unit_id,'NULL'),IFNULL(source_action,''),subject,succes_email FROM email_logs WHERE id>%d ORDER BY id" % m0):
    msg = one("SELECT message FROM email_logs WHERE id=%s" % r[0])
    links = re.findall(r'href="([^"]*marloInstitutions[^"]*)"', msg)
    print("   email_logs id=%s unit=%s source=%s succes=%s\n      subject=%r\n      to=%r\n      cc=%r bbc=%r\n      links to review screen=%s | 'Review the request in the Institutions list'=%s"
          % (r[0], r[4], r[5], r[7], r[6], RED(r[1]), RED(r[2]), RED(r[3]), links, "Review the request in the Institutions list" in msg))
