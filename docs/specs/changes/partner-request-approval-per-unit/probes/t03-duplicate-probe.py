#!/usr/bin/env python3 -I
"""CHG-PARTUNIT-001 T03 -- two-session probe of the duplicate guard (design 7.3, P-18, DD-6, D5).

Two threads, each with its own Hibernate session and its own transaction, call the REAL
PartnerRequestManagerImpl.acceptPartnerRequest (real DAOs, compiled marlo-data classes) for two DIFFERENT requests
that carry the same name and the same country (T03DaoProbe.java).  Nothing of the sequence is re-implemented here, so
a mutation of the shipped code is a mutation of the probe: compile the mutated file into a directory and pass it as
PROBE_OVERLAY, which is put in front of marlo-data/target/classes.

Scenarios (fixture rows are marked request_source = 'PROBE-T03'; institutions are named 'PROBE-T03 ...'):
  same-country   two requests, same name, Kenya.  Shipped code: exactly one institution; the second session waits for
                 the country row lock, then its guard read sees the first session's committed institution and
                 returns DUPLICATE naming it.  The second session starts before the first commits (both timestamps
                 are printed), and the second one's country lock is only granted after that commit.
  other-country  two requests, same name, Kenya and Ghana.  Two institutions, neither session waits (R-6: accepts for
                 different countries do not wait on each other).

Every check prints MATCH or MISMATCH; exit code 1 when any check does not match.  Deletes exactly the rows it created.
Refuses unless SELECT DATABASE() is exactly partunit_probe.

    PROBE_MYSQL='<mysql client command with a defaults file>' PROBE_CP='<marlo-data dependency classpath>' \
    [PROBE_OVERLAY=<dir of mutated classes>] [PROBE_OUT=<scratch dir>] python3 -I t03-duplicate-probe.py
"""
import os
import re
import subprocess
import sys

DB = "partunit_probe"
HERE = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.abspath(os.path.join(HERE, "..", "..", "..", "..", ".."))
MARK = "PROBE-T03"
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


def run_java(user, req_a, req_b):
    cp = os.environ.get("PROBE_CP")
    if not cp:
        raise SystemExit("PROBE_CP is not set")
    parts = []
    overlay = os.environ.get("PROBE_OVERLAY")
    if overlay:
        parts.append(overlay)
    parts += [os.path.join(ROOT, "marlo-data/target/classes"), cp]
    out_dir = os.path.join(os.environ.get("PROBE_OUT", "/tmp"), "t03-probe-classes")
    os.makedirs(out_dir, exist_ok=True)
    full_cp = os.pathsep.join(parts + [out_dir])
    compiled = subprocess.run(["javac", "-nowarn", "-cp", full_cp, "-d", out_dir,
                               os.path.join(HERE, "T03DaoProbe.java")], capture_output=True, text=True)
    if compiled.returncode != 0:
        raise SystemExit("javac failed: " + compiled.stderr[-800:])
    props = os.environ.get("PROBE_PROPS", os.path.join(ROOT, "marlo-web/src/main/resources/config/marlo-dev.properties"))
    res = subprocess.run(["java", "-cp", full_cp, "T03DaoProbe", props, str(user), str(req_a), str(req_b)],
                         capture_output=True, text=True)
    if res.returncode != 0:
        raise SystemExit("java probe failed (%d): %s" % (res.returncode, (res.stdout + res.stderr)[-800:]))
    return res.stdout.splitlines()


def millis(clock):
    h, m, rest = clock.split(":")
    s, ms = rest.split(".")
    return ((int(h) * 60 + int(m)) * 60 + int(s)) * 1000 + int(ms)


def parse(lines):
    """Per session: begin, country-lock requested / acquired, commit, outcome."""
    sessions = {}
    outcomes = {}
    for line in lines:
        m = re.match(r"EVENT (\S+) (S\d) (.*)", line)
        if m:
            clock, who, event = m.groups()
            s = sessions.setdefault(who, {})
            if event.startswith("transaction begin"):
                s["begin"] = (clock, millis(clock))
            elif event.startswith("lockForUpdate start"):
                s["lock_requested"] = (clock, millis(clock))
            elif event.startswith("lockForUpdate done"):
                s["lock_acquired"] = (clock, millis(clock))
            elif event.startswith("findActiveHeadquarteredIn done"):
                s["guard_read"] = (clock, millis(clock))
            elif event.startswith("barrier passed"):
                s["barrier"] = "passed"
            elif event.startswith("barrier timeout"):
                s["barrier"] = "timeout"
            elif event.startswith("barrier broken"):
                s["barrier"] = "broken"
            elif event.startswith("commit done"):
                s["commit"] = (clock, millis(clock))
            elif event.startswith("failed"):
                s["failed"] = event
        m = re.match(r"OUTCOME (S\d) request=(\d+) (status|error)=(\S+)(?: institution=(\S+))?", line)
        if m:
            who, request, kind, value, inst = m.groups()
            outcomes[who] = (kind, value, None if inst in (None, "None") else int(inst))
    return sessions, outcomes


def deadlock_excerpt():
    """When a session failed: the engine's own account of the last deadlock (lock modes, no row data)."""
    rows = mysql("SHOW ENGINE INNODB STATUS")
    text = (rows[0][2] if rows and len(rows[0]) > 2 else "").replace("\\n", "\n")
    start = text.find("LATEST DETECTED DEADLOCK")
    end = text.find("WE ROLL BACK TRANSACTION", start)
    if start < 0 or end < 0:
        print("   (no deadlock section in SHOW ENGINE INNODB STATUS)")
        return
    for line in text[start:end + 40].splitlines():
        if re.search(r"TRANSACTION|HOLDS THE LOCK|WAITING FOR THIS LOCK|lock_mode|index |ROLL BACK|insert into|INSERT", line):
            print("   INNODB " + re.sub(r"values \(.*", "values (...)", line.strip())[:200])


def main():
    db = mysql("SELECT DATABASE()")[0][0]
    if db != DB:
        raise SystemExit("refusing to run: database is %r, expected %r" % (db, DB))
    if mysql("SELECT COUNT(*) FROM partner_requests WHERE request_source=%s" % quote(MARK))[0][0] != "0" \
       or mysql("SELECT COUNT(*) FROM institutions WHERE name LIKE 'PROBE-T03 %'")[0][0] != "0":
        raise SystemExit("leftover %s rows from an earlier run: remove them by hand first" % MARK)
    user = mysql("SELECT MIN(id) FROM users")[0][0]
    itype = mysql("SELECT MIN(id) FROM institution_types")[0][0]
    country = {iso: mysql("SELECT id FROM loc_elements WHERE iso_alpha_2=%s" % quote(iso))[0][0] for iso in (KENYA, GHANA)}
    print("database: %s  (the manager's own sequence, two sessions, MySQL %s, isolation reported below)"
          % (db, mysql("SELECT @@version")[0][0]))
    created = []
    bad = 0

    def pair(name, tag, loc):
        cols = "partner_name,acronym,institution_type_id,loc_element_id,web_page,is_office,request_source," \
               "partner_request_id,is_modified,is_active,active_since,created_by,global_unit_id"
        base = "%s,%s,%s,%s,%s,0,%s," % (quote(name), quote("PT3"), itype, loc, quote("http://probe.invalid"),
                                         quote(MARK))
        orig = int(mysql("INSERT INTO partner_requests (%s) VALUES (%sNULL,0,1,NOW(),%s,%d); SELECT LAST_INSERT_ID();"
                         % (cols, base, user, UNIT))[0][0])
        copy = int(mysql("INSERT INTO partner_requests (%s) VALUES (%s%d,0,1,NOW(),%s,%d); SELECT LAST_INSERT_ID();"
                         % (cols, base, orig, user, UNIT))[0][0])
        created.extend([orig, copy])
        return copy

    def check(ok, text):
        nonlocal bad
        bad += 0 if ok else 1
        print("%-8s %s" % ("MATCH" if ok else "MISMATCH", text))

    def show(lines):
        for line in lines:
            if line.startswith(("EVENT", "OUTCOME", "ISOLATION", "SQL")):
                print("   " + line)

    try:
        for scenario, name, locs in (("same-country", "PROBE-T03 Same Country Institute", (KENYA, KENYA)),
                                     ("other-country", "PROBE-T03 Other Country Institute", (KENYA, GHANA))):
            print("\n== scenario %s ==" % scenario)
            req = [pair(name, i, country[loc]) for i, loc in enumerate(locs)]
            lines = run_java(user, req[0], req[1])
            show(lines)
            sessions, outcomes = parse(lines)
            ids = [int(r[0]) for r in mysql("SELECT id FROM institutions WHERE name=%s ORDER BY id" % quote(name))]
            hq = mysql("SELECT COUNT(*) FROM institutions_locations il JOIN institutions i ON i.id=il.institution_id"
                       " WHERE i.name=%s AND il.is_headquater=1" % quote(name))[0][0]
            iso = [l for l in lines if l.startswith("ISOLATION")]
            print("isolation reported by the application's session: %s" % (iso[0] if iso else "?"))
            kinds = sorted(v[1] for v in outcomes.values())
            if any(v[0] == "error" for v in outcomes.values()):
                deadlock_excerpt()
            if scenario == "same-country":
                check(len(ids) == 1, "exactly one institution created for the name (found %d: %s)" % (len(ids), ids))
                check(kinds == ["DONE", "DUPLICATE"],
                      "outcomes are one DONE and one DUPLICATE (found %s)" % ([(k, v[0], v[1]) for k, v in sorted(outcomes.items())],))
                done = [v for v in outcomes.values() if v[1] == "DONE"]
                dup = [v for v in outcomes.values() if v[1] == "DUPLICATE"]
                check(bool(done) and bool(dup) and dup[0][2] == done[0][2] and done[0][2] in ids,
                      "the DUPLICATE outcome names the institution the other session created")
                check(hq == "1", "one headquarters row written (found %s)" % hq)
                committed = sorted((s["commit"][1], who) for who, s in sessions.items() if "commit" in s)
                if len(committed) == 2:
                    first, second = committed[0][1], committed[1][1]
                    t_begin = sessions[second]["begin"]
                    t_commit = sessions[first]["commit"]
                    check(t_begin[1] < t_commit[1],
                          "OVERLAP: %s began at %s, before %s committed at %s" % (second, t_begin[0], first, t_commit[0]))
                    got = sessions[second].get("lock_acquired")
                    check(got is not None and got[1] >= t_commit[1],
                          "the second session's country lock was granted at %s, not before the first commit at %s"
                          % (got[0] if got else "never", t_commit[0]))
                else:
                    check(False, "both sessions committed (found %d)" % len(committed))
            else:
                check(len(ids) == 2, "two institutions created, one per country (found %d: %s)" % (len(ids), ids))
                check(kinds == ["DONE", "DONE"], "both outcomes DONE (found %s)" % kinds)
                check(all(s.get("barrier") == "passed" for s in sessions.values()),
                      "neither session waited for the other: both reached the barrier after their guard read")
        print("\nfixture rows created: %d" % len(created))
    finally:
        mysql("DELETE FROM partner_requests WHERE request_source=%s AND partner_request_id IS NOT NULL" % quote(MARK))
        mysql("DELETE FROM partner_requests WHERE request_source=%s" % quote(MARK))
        mysql("DELETE FROM institutions_locations WHERE institution_id IN "
              "(SELECT id FROM institutions WHERE name LIKE 'PROBE-T03 %')")
        mysql("DELETE FROM institutions WHERE name LIKE 'PROBE-T03 %'")
    left = mysql("SELECT (SELECT COUNT(*) FROM partner_requests WHERE request_source=%s),"
                 " (SELECT COUNT(*) FROM institutions WHERE name LIKE 'PROBE-T03 %%')" % quote(MARK))[0]
    print("left behind: partner_requests=%s institutions=%s" % (left[0], left[1]))
    print("mismatches: %d" % bad)
    sys.exit(1 if bad else 0)


main()
