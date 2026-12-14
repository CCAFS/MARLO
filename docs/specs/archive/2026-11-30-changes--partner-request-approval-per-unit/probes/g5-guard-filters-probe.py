#!/usr/bin/env python3 -I
"""CHG-PARTUNIT-001 /akili-test G5 -- the filters of the duplicate guard's HQL on the real database (D4, FN-006).

The unit doubles of PartnerRequestManagerGuardTest apply "active", "headquarters" and "country" themselves, so the HQL
conditions `i.active = true`, `l.headquater = true` and `l.locElement.id = :locElementId` of
InstitutionMySQLDAO.findActiveHeadquarteredIn had never been shown filtering.  This probe writes one same-name
institution per filter, then runs the REAL PartnerRequestManagerImpl.acceptPartnerRequest (G5DaoProbe.java, real DAOs
through Hibernate, each accept rolled back) for a request of that name in Kenya:

  inactive   same name, headquarters in Kenya, is_active = 0          -> DONE (accepted)
  abroad     same name, headquarters in Ghana only                    -> DONE
  branch     same name, headquarters in Ghana, a NON-HQ row in Kenya  -> DONE
  home       same name (other case and spacing), headquarters Kenya   -> DUPLICATE naming that institution (control)

A mutation of the shipped DAO is compiled into a directory passed as PROBE_OVERLAY (in front of
marlo-data/target/classes), so the shipped tree is never touched.  Every check prints MATCH or MISMATCH; exit code 1
when any does not match.  Fixture rows: requests with request_source = 'PROBE-G5', institutions named 'PROBE-G5 ...';
exactly those are deleted at the end.  Refuses unless SELECT DATABASE() is exactly partunit_probe.

    PROBE_MYSQL='<mysql client command with a defaults file>' PROBE_CP='<marlo-data dependency classpath>' \
    [PROBE_OVERLAY=<dir of mutated classes>] [PROBE_OUT=<scratch dir>] python3 -I g5-guard-filters-probe.py
"""
import os
import re
import subprocess
import sys

DB = "partunit_probe"
HERE = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.abspath(os.path.join(HERE, "..", "..", "..", "..", ".."))
MARK = "PROBE-G5"
UNIT = 45
KENYA = "KE"
GHANA = "GH"


def quote(text):
    return "'" + text.replace("\\", "\\\\").replace("'", "''") + "'"


def mysql(sql):
    cmd = os.environ.get("PROBE_MYSQL")
    if not cmd:
        raise SystemExit("PROBE_MYSQL is not set")
    out = subprocess.run(cmd + " -N -B " + DB, shell=True, input=sql, capture_output=True, text=True)
    if out.returncode != 0:
        raise SystemExit("mysql failed: " + out.stderr.replace("\n", " ")[:400])
    return [line.split("\t") for line in out.stdout.splitlines()]


def run_java(user, country, requests):
    cp = os.environ.get("PROBE_CP")
    if not cp:
        raise SystemExit("PROBE_CP is not set")
    parts = []
    overlay = os.environ.get("PROBE_OVERLAY")
    if overlay:
        parts.append(overlay)
    parts += [os.path.join(ROOT, "marlo-data/target/classes"), cp]
    out_dir = os.path.join(os.environ.get("PROBE_OUT", "/tmp"), "g5-probe-classes")
    os.makedirs(out_dir, exist_ok=True)
    full_cp = os.pathsep.join(parts + [out_dir])
    compiled = subprocess.run(["javac", "-nowarn", "-cp", full_cp, "-d", out_dir,
                               os.path.join(HERE, "G5DaoProbe.java")], capture_output=True, text=True)
    if compiled.returncode != 0:
        raise SystemExit("javac failed: " + compiled.stderr[-800:])
    props = os.environ.get("PROBE_PROPS", os.path.join(ROOT, "marlo-web/src/main/resources/config/marlo-dev.properties"))
    res = subprocess.run(["java", "-cp", full_cp, "G5DaoProbe", props, str(user), str(country)]
                         + [str(r) for r in requests], capture_output=True, text=True)
    if res.returncode != 0:
        raise SystemExit("java probe failed (%d): %s" % (res.returncode, (res.stdout + res.stderr)[-800:]))
    return res.stdout.splitlines()


def main():
    db = mysql("SELECT DATABASE()")[0][0]
    if db != DB:
        raise SystemExit("refusing to run: database is %r, expected %r" % (db, DB))
    if mysql("SELECT COUNT(*) FROM partner_requests WHERE request_source=%s" % quote(MARK))[0][0] != "0" \
       or mysql("SELECT COUNT(*) FROM institutions WHERE name LIKE 'PROBE-G5 %'")[0][0] != "0":
        raise SystemExit("leftover %s rows from an earlier run: remove them by hand first" % MARK)
    user = mysql("SELECT MIN(id) FROM users")[0][0]
    itype = mysql("SELECT MIN(id) FROM institution_types")[0][0]
    country = {iso: mysql("SELECT id FROM loc_elements WHERE iso_alpha_2=%s" % quote(iso))[0][0] for iso in (KENYA, GHANA)}
    print("database: %s  (the manager's own guard, one session per accept, each rolled back)" % db)
    bad = 0

    def check(ok, text):
        nonlocal bad
        bad += 0 if ok else 1
        print("%-8s %s" % ("MATCH" if ok else "MISMATCH", text))

    def institution(name, active, locations):
        iid = int(mysql("INSERT INTO institutions (name,acronym,institution_type_id,is_active,created_by)"
                        " VALUES (%s,'PG5',%s,%d,%s); SELECT LAST_INSERT_ID();"
                        % (quote(name), itype, 1 if active else 0, user))[0][0])
        for iso, hq in locations:
            mysql("INSERT INTO institutions_locations (institution_id,loc_element_id,is_headquater)"
                  " VALUES (%d,%s,%d)" % (iid, country[iso], 1 if hq else 0))
        return iid

    def request(name):
        cols = "partner_name,acronym,institution_type_id,loc_element_id,web_page,is_office,request_source," \
               "partner_request_id,is_modified,is_active,active_since,created_by,global_unit_id"
        base = "%s,'PG5',%s,%s,%s,0,%s," % (quote(name), itype, country[KENYA], quote("http://probe.invalid"),
                                           quote(MARK))
        orig = int(mysql("INSERT INTO partner_requests (%s) VALUES (%sNULL,0,1,NOW(),%s,%d); SELECT LAST_INSERT_ID();"
                         % (cols, base, user, UNIT))[0][0])
        return int(mysql("INSERT INTO partner_requests (%s) VALUES (%s%d,0,1,NOW(),%s,%d); SELECT LAST_INSERT_ID();"
                         % (cols, base, orig, user, UNIT))[0][0])

    def snapshot():
        return mysql("SELECT id, is_active, IFNULL(acepted,''), IFNULL(acepted_date,''), IFNULL(rejected_date,''),"
                     " IFNULL(institution_id,''), IFNULL(modified_by,'') FROM partner_requests"
                     " WHERE request_source=%s ORDER BY id" % quote(MARK))

    try:
        fixtures = {
            "inactive": institution("PROBE-G5 Inactive Institute", False, [(KENYA, True)]),
            "abroad": institution("PROBE-G5 Abroad Institute", True, [(GHANA, True)]),
            "branch": institution("PROBE-G5 Branch Institute", True, [(GHANA, True), (KENYA, False)]),
            "home": institution("PROBE-G5 Home Institute", True, [(KENYA, True)]),
        }
        requests = {
            "inactive": request("PROBE-G5 Inactive Institute"),
            "abroad": request("PROBE-G5 Abroad Institute"),
            "branch": request("PROBE-G5 Branch Institute"),
            "home": request("  probe-g5   HOME institute "),
        }
        print("fixture institutions: %s" % fixtures)
        print("fixture request copies: %s" % requests)
        before = snapshot()
        order = ["inactive", "abroad", "branch", "home"]
        lines = run_java(user, country[KENYA], [requests[k] for k in order])
        cand = [l for l in lines if l.startswith("CANDIDATES")]
        listed = set(re.findall(r"\d+", cand[0].split("ids=")[1])) if cand else set()
        print("   CANDIDATES in Kenya: %d rows; fixtures listed: %s" % (
            len(listed), sorted(k for k, v in fixtures.items() if str(v) in listed)))
        for line in lines:
            if line.startswith(("OUTCOME", "REFUSED")):
                print("   " + line)
        outcomes = {}
        for line in lines:
            m = re.match(r"OUTCOME request=(\d+) (status|error)=(\S+)(?: institution=(\S+))?", line)
            if m:
                outcomes[int(m.group(1))] = (m.group(2), m.group(3), m.group(4))
        check(str(fixtures["home"]) in listed, "the HQL lists the active HQ-in-Kenya institution (home)")
        check(str(fixtures["inactive"]) not in listed, "the HQL drops the inactive institution (i.active = true)")
        check(str(fixtures["abroad"]) not in listed, "the HQL drops the institution headquartered in Ghana (country)")
        check(str(fixtures["branch"]) not in listed, "the HQL drops the non-HQ Kenya location (l.headquater = true)")
        for key in ("inactive", "abroad", "branch"):
            got = outcomes.get(requests[key])
            check(got is not None and got[0] == "status" and got[1] == "DONE",
                  "%s: a same-name request in Kenya is accepted (found %s)" % (key, got))
        got = outcomes.get(requests["home"])
        check(got is not None and got[1] == "DUPLICATE" and got[2] == str(fixtures["home"]),
              "home: the request is refused as DUPLICATE naming institution %d (found %s)" % (fixtures["home"], got))
        check(snapshot() == before, "every accept was rolled back: the request rows are unchanged")
        count = mysql("SELECT COUNT(*) FROM institutions WHERE name LIKE 'PROBE-G5 %' OR name LIKE '%probe-g5%'")[0][0]
        check(count == "4", "no institution beyond the four fixtures exists (found %s)" % count)
    finally:
        mysql("DELETE FROM partner_requests WHERE request_source=%s AND partner_request_id IS NOT NULL" % quote(MARK))
        mysql("DELETE FROM partner_requests WHERE request_source=%s" % quote(MARK))
        mysql("DELETE FROM institutions_locations WHERE institution_id IN "
              "(SELECT id FROM institutions WHERE name LIKE 'PROBE-G5 %')")
        mysql("DELETE FROM institutions WHERE name LIKE 'PROBE-G5 %'")
    left = mysql("SELECT (SELECT COUNT(*) FROM partner_requests WHERE request_source=%s),"
                 " (SELECT COUNT(*) FROM institutions WHERE name LIKE 'PROBE-G5 %%')" % quote(MARK))[0]
    print("left behind: partner_requests=%s institutions=%s" % (left[0], left[1]))
    print("mismatches: %d" % bad)
    sys.exit(1 if bad else 0)


main()
