#!/usr/bin/env python3 -I
"""CHG-PARTUNIT-001 T02 -- fixture probe for PartnerRequestMySQLDAO.findPendingForReview.

It runs the REAL DAO (compiled marlo-data classes, a real Hibernate session) through T02DaoProbe.java against the
throwaway database, so a mutation of the DAO is a mutation of the probe (recompile marlo-data first).  Method:
  1. baseline run (rows that already exist in the database),
  2. create marked fixture rows (request_source = 'PROBE-T02'), one per case, each differing from the listed shape in
     one condition: unit 45 / unit 47 / no unit / office / inactive / no parent / office without institution,
  3. run again: for every scope the result must equal baseline + the fixture rows that scope is expected to list,
  4. delete exactly the rows it created (by id, children first).
Expected fixture rows are written here by hand from the design (7.4), never derived from the DAO.

    PROBE_MYSQL='<mysql client command, credentials from a defaults file>' \
    PROBE_CP='<marlo-data dependency classpath>' python3 -I t02-pending-probe.py

Safety: refuses unless SELECT DATABASE() is exactly partunit_probe (checked here and again inside the Java probe).
Credentials are never read or printed here; the Java probe reads mysql.user / mysql.password from
marlo-web/src/main/resources/config/marlo-dev.properties (override: PROBE_PROPS) and prints nothing of them.
Exit code 1 when any case does not match.
"""
import os
import subprocess
import sys

DB = "partunit_probe"
HERE = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.abspath(os.path.join(HERE, "..", "..", "..", "..", ".."))
MARK = "PROBE-T02"
UNIT_A = 45
UNIT_B = 47


def mysql(sql):
    cmd = os.environ.get("PROBE_MYSQL")
    if not cmd:
        raise SystemExit("PROBE_MYSQL is not set")
    out = subprocess.run(cmd + " -N -B " + DB, shell=True, input=sql, capture_output=True, text=True)
    if out.returncode != 0:
        raise SystemExit("mysql failed: " + out.stderr.replace("\n", " ")[:400])
    return [line.split("\t") for line in out.stdout.splitlines()]


def run_java():
    cp = os.environ.get("PROBE_CP")
    if not cp:
        raise SystemExit("PROBE_CP is not set")
    classes = os.path.join(ROOT, "marlo-data/target/classes")
    out_dir = os.path.join(os.environ.get("PROBE_OUT", "/tmp"), "t02-probe-classes")
    os.makedirs(out_dir, exist_ok=True)
    full_cp = os.pathsep.join([classes, cp, out_dir])
    compiled = subprocess.run(["javac", "-nowarn", "-cp", full_cp, "-d", out_dir,
                               os.path.join(HERE, "T02DaoProbe.java")], capture_output=True, text=True)
    if compiled.returncode != 0:
        raise SystemExit("javac failed: " + compiled.stderr[-600:])
    props = os.environ.get("PROBE_PROPS", os.path.join(ROOT, "marlo-web/src/main/resources/config/marlo-dev.properties"))
    res = subprocess.run(["java", "-cp", full_cp, "T02DaoProbe", props], capture_output=True, text=True)
    if res.returncode != 0:
        raise SystemExit("java probe failed (%d): %s" % (res.returncode, (res.stdout + res.stderr)[-600:]))
    scopes = {}
    for line in res.stdout.splitlines():
        if line.startswith("SCOPE "):
            _, name, result, stmts = line.split(" ")
            scopes[name] = (result, int(stmts.split("=")[1]))
    return scopes


def ids_of(result):
    value = result.split("=", 1)[1]
    return [int(v) for v in value.split(",")] if value else []


def insert(created, name, unit, office=0, active=1, parent=None, institution=None):
    cols = "partner_name,request_source,is_office,is_active,active_since,created_by,global_unit_id,partner_request_id,institution_id"
    vals = "%s,%s,%d,%d,NOW(),%s,%s,%s,%s" % (
        quote("probe-t02-" + name), quote(MARK), office, active, USER,
        "NULL" if unit is None else unit, "NULL" if parent is None else parent,
        "NULL" if institution is None else institution)
    rid = int(mysql("INSERT INTO partner_requests (%s) VALUES (%s); SELECT LAST_INSERT_ID();" % (cols, vals))[0][0])
    created.append(rid)
    return rid


def quote(text):
    return "'" + text.replace("\\", "\\\\").replace("'", "''") + "'"


def main():
    global USER
    db = mysql("SELECT DATABASE()")[0][0]
    if db != DB:
        raise SystemExit("refusing to run: database is %r, expected %r" % (db, DB))
    if mysql("SELECT COUNT(*) FROM partner_requests WHERE request_source=%s" % quote(MARK))[0][0] != "0":
        raise SystemExit("leftover %s rows from an earlier run: remove them by hand first" % MARK)
    USER = mysql("SELECT MIN(id) FROM users")[0][0]
    institution = int(mysql("SELECT MIN(id) FROM institutions")[0][0])
    print("database: %s  (the DAO's own queries, run through Hibernate)" % db)
    baseline = run_java()
    created = []
    bad = 0
    try:
        orig = insert(created, "original", UNIT_A)  # no parent: not a partner copy, never listed
        c45 = insert(created, "copy-45", UNIT_A, parent=orig)
        c47 = insert(created, "copy-47", UNIT_B, parent=orig)
        cnull = insert(created, "copy-nounit", None, parent=orig)
        o45 = insert(created, "office-45", UNIT_A, office=1, institution=institution)
        o47 = insert(created, "office-47", UNIT_B, office=1, institution=institution)
        insert(created, "copy-45-inactive", UNIT_A, active=0, parent=orig)
        insert(created, "office-45-no-institution", UNIT_A, office=1)
        expected = {
            "any": [c45, c47, cnull, o45, o47],
            "u45": [c45, o45],
            "u47": [c47, o47],
            "u45_47": [c45, c47, o45, o47],
            "empty": [],
        }
        got = run_java()
        for name, rows in expected.items():
            want = sorted(ids_of(baseline[name][0]) + rows)
            have = ids_of(got[name][0])
            ordered = have == sorted(have)
            ok = have == want and ordered
            bad += 0 if ok else 1
            print("%-8s %-7s fixture rows expected %-34s baseline %-10s got %s%s"
                  % ("MATCH" if ok else "MISMATCH", name, rows, ids_of(baseline[name][0]), have,
                     "" if ordered else "  (NOT ascending)"))
        # no query for an empty scope, exactly one for every other scope
        for name, count in (("any", 1), ("u45", 1), ("u47", 1), ("u45_47", 1), ("empty", 0), ("null", 0)):
            ok = got[name][1] == count
            bad += 0 if ok else 1
            print("%-8s %-7s SQL statements issued: %d (expected %d)" % ("MATCH" if ok else "MISMATCH", name,
                                                                        got[name][1], count))
        ok = got["null"][0] == "error=IllegalArgumentException"
        bad += 0 if ok else 1
        print("%-8s %-7s a null scope throws: %s" % ("MATCH" if ok else "MISMATCH", "null", got["null"][0]))
    finally:
        for rid in sorted(created, reverse=True):
            mysql("DELETE FROM partner_requests WHERE id=%d AND request_source=%s" % (rid, quote(MARK)))
    left = mysql("SELECT COUNT(*) FROM partner_requests WHERE request_source=%s" % quote(MARK))[0][0]
    print("fixture rows created: %d, left behind: %s" % (len(created), left))
    print("mismatches: %d" % bad)
    return 1 if bad or left != "0" else 0


USER = None

if __name__ == "__main__":
    sys.exit(main())
