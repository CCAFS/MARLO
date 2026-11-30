#!/usr/bin/env python3 -I
"""CHG-PARTUNIT-001 T08 live probe: drives the RUNNING application (HTTP) on partunit_probe (lib.py refuses any other DB).
Usage: python3 -I t08-live-probe.py <case>     cases: step1 step4 step5 step8 sec005
Passwords: personas use the local probe password set on partunit_probe only; the superadmin login is read from
~/.marlo-local-credentials and never printed."""
import json, os, sys
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from lib import *
IDS = json.load(open(os.path.join(SP, "t08-ids.json")))
PH = "431"
RUNLOG = os.environ.get("PROBE_RUNLOG", os.path.join(SP, "run.log"))

def fp():
    return {"partner_requests": one("SELECT CONCAT(COUNT(*),'/',IFNULL(SUM(is_active),0),'/',IFNULL(SUM(IFNULL(acepted,7)),0),'/',IFNULL(SUM(is_modified),0),'/',MAX(id)) FROM partner_requests"),
            "institutions": one("SELECT CONCAT(COUNT(*),'/',MAX(id)) FROM institutions"),
            "institutions_locations": one("SELECT CONCAT(COUNT(*),'/',MAX(id)) FROM institutions_locations"),
            "email_logs_max_id": one("SELECT IFNULL(MAX(id),0) FROM email_logs")}
def rows(ids):
    r = sql("SELECT id,is_active,IFNULL(acepted,'NULL'),IFNULL(institution_id,'NULL'),is_modified,IFNULL(partner_name,'NULL') FROM partner_requests WHERE id IN (%s) ORDER BY id" % ",".join(map(str, ids)))
    return "; ".join("req %s active=%s acepted=%s inst=%s modified=%s name=%r" % tuple(x) for x in r)
def logcount(pattern):
    n = 0; lines = []
    for l in open(RUNLOG, errors="replace"):
        if pattern in l: n += 1; lines.append(l.rstrip()[:260])
    return n, lines
def short(raw, n=240): return re.sub(r"\s+", " ", raw)[:n]
def post(ck, path, data): return http_("POST", path, data, cookie=ck)

def step1():
    print("== step1: four JSON routes + the two admin routes answer (anonymous: requireUser 401; configuration loaded)")
    for r in ("rejectPartnerRequest", "editPartnerRequest", "acceptOfficesRequest", "rejectOfficesRequest"):
        print("  anonymous POST /%s.do -> %s" % (r, post(None, "/%s.do" % r, {})[0]))
    ck, _, _ = login("admin45")
    print("== authenticated as the CRP-Admin of 45 (the partnerRequestReviewer interceptor runs, @Inject RoleManager used):")
    for r in ("rejectPartnerRequest", "editPartnerRequest", "acceptOfficesRequest", "rejectOfficesRequest"):
        st, raw, _ = http_("GET", "/%s.do" % r, cookie=ck)
        print("  GET  /%s.do -> %s %s" % (r, st, short(raw, 120)))
    st, raw, _ = http_("GET", "/admin/AICCRA/marloInstitutions.do", cookie=ck); print("  GET /admin/AICCRA/marloInstitutions.do ->", st)
    st, raw, _ = http_("GET", "/admin/AICCRA/addPartner.do", cookie=ck); print("  GET /admin/AICCRA/addPartner.do ->", st, short(raw, 100))
    n, l = logcount("PartnerRequestReviewerInterceptor")
    print("  run.log lines naming PartnerRequestReviewerInterceptor:", n); [print("   ", x) for x in l[:4]]
    n, l = logcount("Unable to load configuration"); print("  run.log 'Unable to load configuration':", n)

def step4():
    print("== step4: admin of 45 (session 45) crafts decisions for UNIT 47 requests; nothing may be written")
    ck, _, _ = login("admin45")
    copy47 = IDS["p47_a"]; off47 = IDS["o_mix2"][1]; host = IDS["h_mix2"]
    ids = [copy47, copy47 - 1, off47]
    before = fp(); print("  fingerprint before:", before); print("  rows before:", rows(ids))
    w0, _ = logcount("refused: user")
    calls = [
        ("rejectPartnerRequest", "/rejectPartnerRequest.do", {"requestID": copy47, "justification": "T08 crafted", "sendNotification": "false", "phaseID": PH}),
        ("editPartnerRequest", "/editPartnerRequest.do", {"requestID": copy47, "institutionName": "T08 crafted edit", "institutionAcronym": "X", "institutionWebPage": "https://x.example", "institutionTypeID": "31", "countryID": "FR", "justification": "T08", "phaseID": PH, "edit": "true"}),
        ("addPartner (admin route)", "/admin/AICCRA/addPartner.do", {"requestID": copy47, "edit": "true", "phaseID": PH}),
        ("acceptOfficesRequest", "/acceptOfficesRequest.do", {"countryOfficePOJO.institution.id": host, "countryOfficePOJO.ids": str(off47), "phaseID": PH, "edit": "true"}),
        ("rejectOfficesRequest", "/rejectOfficesRequest.do", {"countryOfficePOJO.institution.id": host, "countryOfficePOJO.ids": str(off47), "justification": "T08 crafted", "sendNotification": "false", "phaseID": PH, "edit": "true"}),
    ]
    for name, path, data in calls:
        st, raw, hd = post(ck, path, data)
        loc = [v for k, v in hd if k.lower() == "location"]
        leaked = [w for w in ("T08 probe Crafted 47", "AICCRA_III", "Requester45") if w in raw]
        print("  POST %-26s -> HTTP %s %s loc=%s leaked_request_data=%s" % (name, st, short(raw, 150), loc, leaked))
    after = fp(); print("  fingerprint after: ", after); print("  rows after: ", rows(ids))
    print("  RESULT:", "NOTHING WRITTEN" if before == after and rows(ids) == rows(ids) else "CHANGED")
    n, l = logcount("refused: user"); print("  WARN lines 'refused: user ... of unit': +%d" % (n - w0)); [print("   ", x) for x in l[w0:]]
    print("== session-unit does not decide (SEC-001): admin of 47 whose session points to 47: no separate evidence in this run (step 4b was never run)")

def step5():
    print("== step5: user holding only DM (permission 'crp:{0}:admin:canAcess', not CRP-Admin) in 45 -- probe-t08-dm45b")
    for who in ("admin45", "dm45"):
        ck, _, _ = login(who)
        st, raw, _ = http_("GET", "/admin/AICCRA/crpUsers.do", cookie=ck)
        print("  %-8s Admin-area page /admin/AICCRA/crpUsers.do -> HTTP %s, menu entry 'Request Institutions' present: %s" % (who, st, "Request Institutions" in raw))
    ck, _, _ = login("dm45")
    before = fp()
    for path in ("/admin/AICCRA/marloInstitutions.do", "/admin/AICCRA/addPartner.do?requestID=abc"):
        st, raw, _ = http_("GET", path, cookie=ck)
        t = text(raw)
        i = max(t.find("Forbidden!"), t.find("You are not allowed to review"))
        print("  GET %-46s -> HTTP %s | request cards %d | accept forms %d | 'T08 probe' in body: %s | notice: %r" % (
            path, st, raw.count("partnerRequestItem-"), raw.count("acceptRequestForm"), "T08 probe" in raw, t[i:i + 95] if i >= 0 else None))
    st, raw, hd = post(ck, "/admin/AICCRA/addPartner.do", {"requestID": str(IDS["p45_accept"] + 1), "edit": "true", "phaseID": PH})
    print("  POST /admin/AICCRA/addPartner.do requestID=<a 45 request> -> HTTP %s loc=%s | %r" % (st, [v for k, v in hd if k.lower() == "location"], re.search(r"(Forbidden!|You are not allowed to review)[^<]{0,80}", text(raw)).group(0) if re.search(r"(Forbidden!|You are not allowed to review)", text(raw)) else None))
    print("  request still pending (acepted NULL):", one("SELECT IFNULL(acepted,'NULL') FROM partner_requests WHERE id=%d" % (IDS["p45_accept"] + 1)))
    print("  fingerprint unchanged:", before == fp())

def sec005():
    print("== SEC-005: GET on every decision route as the admin of 45 -> nothing written")
    ck, _, _ = login("admin45"); before = fp()
    for path in ("/rejectPartnerRequest.do?requestID=%d" % IDS["p45_reject"], "/editPartnerRequest.do?requestID=%d" % IDS["p45_edit"],
                 "/acceptOfficesRequest.do?countryOfficePOJO.ids=%d" % IDS["o_acc"][0], "/rejectOfficesRequest.do?countryOfficePOJO.ids=%d" % IDS["o_acc"][0],
                 "/admin/AICCRA/addPartner.do?requestID=%d&edit=true" % IDS["p45_accept"]):
        st, raw, _ = http_("GET", path, cookie=ck); print("  GET %-70s -> %s %s" % (path, st, short(raw, 90)))
    print("  fingerprint unchanged:", before == fp())

def mails(since):
    r = sql("SELECT id,IFNULL(to_email,'NULL'),IFNULL(cc_email,'NULL'),IFNULL(bbc_email,'NULL'),IFNULL(global_unit_id,'NULL'),IFNULL(source_action,''),subject,succes_email FROM email_logs WHERE id>%d ORDER BY id" % since)
    return r
def link_of(mid):
    msg = one("SELECT message FROM email_logs WHERE id=%s" % mid)
    return re.findall(r'href="([^"]*marloInstitutions[^"]*)"', msg), ("Review the request in the Institutions list" in msg), len(msg)

def step8(who="req45", crp="AICCRA", project="102076", label="45"):
    print("== step8 (%s): alerts for unit %s, submitted as %s; evidence = email_logs rows (to / cc / bbc as recorded by SendMailS)" % (label, crp, who))
    print("   administrators of the unit read by findUnitAdministrators (same definition, via SQL):",
          [r[0] for r in sql("SELECT u.email FROM users u JOIN crp_users cu ON cu.user_id=u.id AND cu.is_active=1 JOIN global_units g ON g.id=cu.global_unit_id WHERE g.acronym='%s' AND u.is_active=1 AND EXISTS (SELECT 1 FROM user_roles ur JOIN roles r ON r.id=ur.role_id WHERE ur.user_id=u.id AND r.global_unit_id=g.id AND r.acronym='CRP-Admin')" % crp)])
    ck, _, _ = login(who, crp)
    m0 = int(one("SELECT IFNULL(MAX(id),0) FROM email_logs"))
    st, raw, hd = post(ck, "/projects/%s/partnerSave.do" % crp, {"activityPartner.partner.name": "T08 probe alert partner %s" % label, "activityPartner.partner.institutionType.id": "31",
         "activityPartner.partner.acronym": "T08A", "locationId": "78", "activityPartner.partner.websiteLink": "https://t08.example", "projectID": project, "context": "project", "phaseID": PH if crp == "AICCRA" else "449", "save": ""})
    print("   POST /projects/%s/partnerSave.do -> HTTP %s %s" % (crp, st, [v for k, v in hd if k.lower() == "location"]))
    st, raw, hd = post(ck, "/requestCountryOffice.do", {"projectID": project, "institutionID": "11958", "countries": "113", "phaseID": PH if crp == "AICCRA" else "449"})
    print("   POST /requestCountryOffice.do -> HTTP %s %s" % (st, short(raw, 120)))
    import time; time.sleep(4)
    for r in mails(m0):
        links, newtext, ln = link_of(r[0])
        print("   email_logs id=%s unit=%s source=%s succes=%s\n      subject=%r\n      to=%r\n      cc=%r bbc=%r\n      links to review screen=%s | 'Review the request in the Institutions list' text=%s" % (r[0], r[4], r[5], r[7], r[6], r[1], r[2], r[3], links, newtext))
    n, l = logcount("has no administrator to alert"); print("   run.log fallback INFO lines so far:", n); [print("    ", x[x.find("["):][:200]) for x in l[-2:]]

if __name__ == "__main__":
    globals()[sys.argv[1]](*sys.argv[2:])
