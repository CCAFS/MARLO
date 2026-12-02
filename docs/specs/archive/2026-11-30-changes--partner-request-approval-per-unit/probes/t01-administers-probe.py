#!/usr/bin/env python3 -I
"""CHG-PARTUNIT-001 T01 -- fixture probe for the two "administers" queries.

It runs the EXACT SQL of RoleMySQLDAO: the two constants are extracted from the Java source at run time (string
literals and constant references are resolved, the named parameters are substituted), so a mutation of the DAO
shows up here.  Usage:

    PROBE_MYSQL='<shell command that opens a mysql client, without a database>' python3 -I t01-administers-probe.py

Safety: it connects only to a database named exactly "partunit_probe" and refuses otherwise.  Credentials come from
whatever PROBE_MYSQL reads (a defaults file); the script never reads or prints them.  Every fixture row is created
with a marker (email probe-t01-*@example.invalid, role acronym PROBE-T01) and removed again; the unit-45
crp_admin_active row is restored after each case.  Exit code 1 when any case does not match its expectation.
"""
import os
import re
import subprocess
import sys

DB = "partunit_probe"
ROOT = os.path.abspath(os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "..", "..", "..", ".."))
DAO = os.path.join(ROOT, "marlo-data/src/main/java/org/cgiar/ccafs/marlo/data/dao/mysql/RoleMySQLDAO.java")
APC = os.path.join(ROOT, "marlo-data/src/main/java/org/cgiar/ccafs/marlo/config/APConstants.java")
PERM = os.path.join(ROOT, "marlo-data/src/main/java/org/cgiar/ccafs/marlo/security/Permission.java")
UNIT = 45
OTHER_UNIT = 47
MARK = "PROBE-T01"


def mysql(sql):
    cmd = os.environ.get("PROBE_MYSQL")
    if not cmd:
        raise SystemExit("PROBE_MYSQL is not set")
    out = subprocess.run(cmd + " -N -B " + DB, shell=True, input=sql, capture_output=True, text=True)
    if out.returncode != 0:
        raise SystemExit("mysql failed: " + out.stderr.replace("\n", " ")[:400])
    return [line.split("\t") for line in out.stdout.splitlines()]


def const(path, name):
    m = re.search(r'\b%s\s*=\s*"([^"]*)"' % name, open(path, newline="").read())
    if not m:
        raise SystemExit("constant not found: " + name)
    return m.group(1)


def java_string_constants(path):
    src = open(path, newline="").read().replace("\r\n", "\n")
    values = {}
    for m in re.finditer(r"(?:private\s+)?static\s+final\s+String\s+(\w+)\s*=\s*(.*?);\n", src, re.S):
        name, expr = m.group(1), m.group(2)
        parts = re.findall(r'"((?:[^"\\]|\\.)*)"|(\w+)', expr)
        text = ""
        for lit, ident in parts:
            if ident:
                text += values[ident]
            else:
                text += lit.replace('\\"', '"').replace("\\\\", "\\")
        values[name] = text
    return values


def sql_of(name, binds):
    sql = java_string_constants(DAO)[name]
    unbound = set(re.findall(r":([a-zA-Z]\w*)", sql)) - set(binds)
    if unbound:
        raise SystemExit("unbound parameters: %s" % sorted(unbound))
    return re.sub(r":([a-zA-Z]\w*)", lambda m: binds[m.group(1)], sql)


def quote(text):
    return "'" + text.replace("\\", "\\\\").replace("'", "''") + "'"


def bound_value(param):
    """The value the DAO binds to :param, read from its .setParameter("param", EXPR) calls (all must agree)."""
    src = open(DAO, newline="").read()
    found = set()
    for m in re.finditer(r'\.setParameter\("%s",\s*([^)]*?)\)' % param, src):
        expr = m.group(1).strip()
        lit = re.fullmatch(r'"([^"]*)"', expr)
        ref = re.fullmatch(r"(APConstants|Permission)\.(\w+)", expr)
        if lit:
            found.add(lit.group(1))
        elif ref:
            found.add(const(APC if ref.group(1) == "APConstants" else PERM, ref.group(2)))
        else:
            raise SystemExit("cannot resolve the binding of :%s: %s" % (param, expr))
    if len(found) != 1:
        raise SystemExit("the DAO binds :%s to %d different values" % (param, len(found)))
    return found.pop()


ADMIN_KEY = bound_value("adminActiveKey")
ADMIN_PERM = bound_value("adminPermission")
# The fixture is built from the canonical text, never from what the DAO binds, so a wrong binding cannot move it.
FIXTURE_PERM = const(PERM, "CRP_ADMIN_EDIT_PRIVILEGES")


def ids_for(user_id):
    sql = sql_of("FIND_ADMINISTERED_UNIT_IDS_SQL",
                 {"adminActiveKey": quote(ADMIN_KEY), "adminPermission": quote(ADMIN_PERM), "userId": str(user_id)})
    return sorted(int(r[0]) for r in mysql(sql))


def admins_for(unit_id):
    sql = sql_of("FIND_UNIT_ADMINISTRATORS_SQL",
                 {"adminActiveKey": quote(ADMIN_KEY), "adminPermission": quote(ADMIN_PERM), "unitId": str(unit_id)})
    return [int(r[0]) for r in mysql(sql)]


def role_id(unit, acronym):
    return int(mysql("SELECT id FROM roles WHERE global_unit_id=%d AND acronym=%s LIMIT 1" % (unit, quote(acronym)))[0][0])


def cleanup():
    mysql("DELETE ur FROM user_roles ur JOIN users u ON u.id=ur.user_id WHERE u.email LIKE 'probe-t01-%@example.invalid'")
    mysql("DELETE cu FROM crp_users cu JOIN users u ON u.id=cu.user_id WHERE u.email LIKE 'probe-t01-%@example.invalid'")
    mysql("DELETE FROM users WHERE email LIKE 'probe-t01-%@example.invalid' OR email='' ")
    mysql("DELETE rp FROM role_permissions rp JOIN roles r ON r.id=rp.role_id WHERE r.acronym=%s" % quote(MARK))
    mysql("DELETE FROM roles WHERE acronym=%s" % quote(MARK))


BASE = dict(user_active=1, member=UNIT, member_active=1, role=("CRP-Admin", UNIT), cp_value="true", cp_active=1,
            email="ok", memberships=1, extra_role=None)

# (name, override, administers 45 expected, listed by findUnitAdministrators(45) expected)
CASES = [
    ("baseline: CRP-Admin of 45, all conditions hold", {}, True, True),
    ("user inactive", dict(user_active=0), False, False),
    ("membership inactive", dict(member_active=0), False, False),
    ("membership absent", dict(member=None), False, False),
    ("admin area off (crp_admin_active=false)", dict(cp_value="false"), False, False),
    ("crp_admin_active row inactive", dict(cp_active=0), False, False),
    ("CRP-Admin role of ANOTHER unit (47), member of 45 only", dict(role=("CRP-Admin", OTHER_UNIT)), False, False),
    ("DM role of 45 (holds 422 only, not 421)", dict(role=("DM", UNIT)), False, False),
    ("role holding 421 under another acronym (PROBE-T01)", dict(role=(MARK, UNIT)), True, True),
    ("blank email: administers, but not listed", dict(email=""), True, False),
    ("two memberships and two roles: listed once", dict(memberships=2, extra_role=(MARK, UNIT)), True, True),
]


def build(case, n):
    uid_email = "probe-t01-%d@example.invalid" % n if case["email"] != "" else ""
    mysql("INSERT INTO users (first_name,last_name,username,email,is_active,auto_save) VALUES ('probe','t01',%s,%s,%d,0)"
          % (quote("probe-t01-%d" % n), quote(uid_email), case["user_active"]))
    uid = int(mysql("SELECT id FROM users WHERE username=%s" % quote("probe-t01-%d" % n))[0][0])
    if case["member"] is not None:
        for _ in range(case["memberships"]):
            mysql("INSERT INTO crp_users (user_id,is_active,global_unit_id) VALUES (%d,%d,%d)"
                  % (uid, case["member_active"], case["member"]))
    for r in (case["role"], case["extra_role"]):
        if r:
            mysql("INSERT INTO user_roles (user_id,role_id) VALUES (%d,%d)" % (uid, role_id(r[1], r[0])))
    return uid


def main():
    db = mysql("SELECT DATABASE()")[0][0]
    if db != DB:
        raise SystemExit("refusing to run: database is %r, expected %r" % (db, DB))
    print("database: %s  (SQL read from %s)" % (db, os.path.relpath(DAO, ROOT)))
    cleanup()
    mysql("INSERT INTO roles (description,acronym,global_unit_id) VALUES ('probe',%s,%d)" % (quote(MARK), UNIT))
    mysql("INSERT INTO role_permissions (role_id,permission_id) SELECT r.id,p.id FROM roles r JOIN permissions p "
          "ON p.permission=%s WHERE r.acronym=%s" % (quote(FIXTURE_PERM), quote(MARK)))
    cp = mysql("SELECT cp.id,cp.value,cp.is_active FROM custom_parameters cp JOIN parameters p ON p.id=cp.parameter_id "
               "WHERE p.`key`=%s AND cp.global_unit_id=%d" % (quote(ADMIN_KEY), UNIT))
    assert len(cp) == 1, "expected exactly one crp_admin_active row for unit %d" % UNIT
    cp_id, cp_value, cp_active = cp[0][0], cp[0][1], cp[0][2]
    bad = 0
    try:
        for n, (name, override, want_ids, want_listed) in enumerate(CASES, 1):
            case = dict(BASE)
            case.update(override)
            mysql("UPDATE custom_parameters SET value=%s, is_active=%d WHERE id=%s"
                  % (quote(case["cp_value"]), case["cp_active"], cp_id))
            uid = build(case, n)
            got_ids = ids_for(uid)
            got_listed = uid in admins_for(UNIT)
            count = admins_for(UNIT).count(uid)
            ok = (UNIT in got_ids) == want_ids and got_listed == want_listed and \
                (got_ids in ([UNIT], []) and count <= 1)
            bad += 0 if ok else 1
            print("%-8s %-62s ids=%-6s expected_45=%-5s listed=%-5s expected_listed=%-5s rows=%d"
                  % ("MATCH" if ok else "MISMATCH", name, got_ids, want_ids, got_listed, want_listed, count))
            mysql("UPDATE custom_parameters SET value=%s, is_active=%s WHERE id=%s"
                  % (quote(cp_value), cp_active, cp_id))
            cleanup_user(uid)
    finally:
        mysql("UPDATE custom_parameters SET value=%s, is_active=%s WHERE id=%s" % (quote(cp_value), cp_active, cp_id))
        cleanup()
    print("mismatches: %d" % bad)
    return 1 if bad else 0


def cleanup_user(uid):
    mysql("DELETE FROM user_roles WHERE user_id=%d" % uid)
    mysql("DELETE FROM crp_users WHERE user_id=%d" % uid)
    mysql("DELETE FROM users WHERE id=%d" % uid)


if __name__ == "__main__":
    sys.exit(main())
