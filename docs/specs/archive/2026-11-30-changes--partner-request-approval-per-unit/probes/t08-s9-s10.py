#!/usr/bin/env python3 -I
"""CHG-PARTUNIT-001 T08 steps 9 and 10 on partunit_probe (the lib refuses any other database). Toggles two custom_parameters
rows and ALWAYS restores them. Usage: python3 -I t08-s9-s10.py step9|step10"""
import os, sys
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
os.environ.setdefault("PROBE_RUNLOG", os.path.join(os.path.dirname(os.path.abspath(__file__)), "run.log"))
from lib import *
import importlib.util
spec = importlib.util.spec_from_file_location("live", os.path.join(os.path.dirname(os.path.abspath(__file__)), "t08-live-probe.py"))
live = importlib.util.module_from_spec(spec); sys.argv = [sys.argv[0]] + sys.argv[1:]; spec.loader.exec_module(live)
def setp(pid, val): sql("UPDATE custom_parameters SET value='%s' WHERE id=%s;" % (val, pid))
def entry(ck, crp):
    st, raw, _ = http_("GET", "/admin/%s/crpUsers.do" % crp, cookie=ck)
    return st, ("Request Institutions" in raw), ("Forbidden" in raw or "not allowed" in raw.lower())
def step9():
    print("== step9: unit 45 in CLARISA mode (custom_parameters 2725 partner_requests_to_clarisa = true) -> admin entry hidden after re-login")
    print("  before (MARLO mode, value=%s): admin45 /admin/AICCRA/crpUsers.do -> HTTP %s, entry present=%s" % ((one("SELECT value FROM custom_parameters WHERE id=2725"),) + entry(login("admin45")[0], "AICCRA")[:2]))
    try:
        setp(2725, "true")
        ck, _, _ = login("admin45")
        st, present, _ = entry(ck, "AICCRA")
        print("  after (CLARISA mode, value=%s), fresh login: HTTP %s, entry 'Request Institutions' present=%s" % (one("SELECT value FROM custom_parameters WHERE id=2725"), st, present))
        print("  admin route direct (GET /admin/AICCRA/marloInstitutions.do): HTTP %s, request cards rendered=%d" % ((lambda r: (r[0], r[1].count("partnerRequestItem-")))(http_("GET", "/admin/AICCRA/marloInstitutions.do", cookie=ck))))
    finally:
        setp(2725, "false"); print("  restored 2725 ->", one("SELECT value FROM custom_parameters WHERE id=2725"))
def step10():
    print("== step10: unit 47 with crp_admin_active=false (custom_parameters 2219) -> its admin sees no entry; the alert goes to support only")
    print("  before (value=%s): admin47 /admin/AICCRA_III/crpUsers.do -> HTTP %s, entry present=%s" % ((one("SELECT value FROM custom_parameters WHERE id=2219"),) + entry(login("admin47", "AICCRA_III")[0], "AICCRA_III")[:2]))
    try:
        setp(2219, "false")
        ck, _, _ = login("admin47", "AICCRA_III")
        st, present, forb = entry(ck, "AICCRA_III")
        print("  after (value=%s): HTTP %s, entry present=%s, forbidden/not-allowed page=%s" % (one("SELECT value FROM custom_parameters WHERE id=2219"), st, present, forb))
        st, raw, _ = http_("GET", "/admin/AICCRA_III/marloInstitutions.do", cookie=ck)
        print("  GET /admin/AICCRA_III/marloInstitutions.do -> HTTP %s, request cards=%d" % (st, raw.count("partnerRequestItem-")))
        st, raw, _ = http_("POST", "/rejectPartnerRequest.do", {"requestID": live.IDS["p47_c"], "justification": "T08 off", "sendNotification": "false", "phaseID": "449"}, cookie=ck)
        print("  POST /rejectPartnerRequest.do (a 47 request) -> HTTP %s %s ; request still pending: %s" % (st, live.short(raw, 80), one("SELECT is_active FROM partner_requests WHERE id=%d" % live.IDS["p47_c"])))
        print("  administrators of the unit by the 'administers' definition (SQL, crp_admin_active honoured): ", end="")
        print(sql("SELECT COUNT(*) FROM users u JOIN crp_users cu ON cu.user_id=u.id AND cu.is_active=1 JOIN global_units g ON g.id=cu.global_unit_id JOIN custom_parameters c ON c.global_unit_id=g.id AND c.is_active=1 AND c.id=2219 WHERE g.acronym='AICCRA_III' AND c.value='true'")[0][0], "(0 = none)")
        live.step8("admin47", "AICCRA_III", "102082", "47, admin area OFF")
    finally:
        setp(2219, "true"); print("  restored 2219 ->", one("SELECT value FROM custom_parameters WHERE id=2219"))
if __name__ == "__main__":
    globals()[sys.argv[1]]()
