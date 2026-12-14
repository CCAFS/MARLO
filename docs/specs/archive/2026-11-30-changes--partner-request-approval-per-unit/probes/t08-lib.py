import http.client, os, re, subprocess, sys, urllib.parse
BASE="http://localhost:8080/marlo-web"; HOST="localhost"; PORT=8080; PREFIX="/marlo-web"
SP=os.path.dirname(os.path.abspath(__file__))
def sql(q):
    out=subprocess.run([SP+"/m","-N","-B","partunit_probe"],input=q,capture_output=True,text=True)
    if out.returncode: raise SystemExit("mysql: "+out.stderr[:300])
    return [l.split("\t") for l in out.stdout.splitlines() if l]
def one(q): return sql(q)[0][0]
assert one("SELECT DATABASE();")=="partunit_probe"
def creds():
    v={}
    for l in open(os.path.expanduser("~/.marlo-local-credentials")):
        if "=" in l and not l.startswith("#"): k,x=l.strip().split("=",1); v[k]=x
    return v["MARLO_LOCAL_USER"],v["MARLO_LOCAL_PASSWORD"]
def http_(method,path,data=None,cookie=None,headers=None):
    c=http.client.HTTPConnection(HOST,PORT,timeout=120); h=dict(headers or {}); body=None
    if data is not None: body=urllib.parse.urlencode(data); h["Content-Type"]="application/x-www-form-urlencoded"
    if cookie: h["Cookie"]=cookie
    c.request(method,PREFIX+path,body,h); r=c.getresponse(); raw=r.read().decode("utf8","replace"); hd=r.getheaders(); c.close()
    return r.status,raw,hd
def cookie_of(hd):
    live=[m for m in re.findall(r"JSESSIONID=([^;]+)","\n".join(v for k,v in hd if k.lower()=="set-cookie")) if m!="deleteMe"]
    return "JSESSIONID="+live[-1] if live else None
PW="t08-probe-local"
PERSONA={"admin45":"probe-t08-admin45@example.invalid","dm45":"probe-t08-dm45b@example.invalid","req45":"probe-t08-req45@example.invalid","admin47":"probe-t08-admin47@example.invalid"}
def login(who,crp="AICCRA"):
    if who=="sa": u,p=creds()
    else: u,p=PERSONA[who],PW
    st,raw,hd=http_("POST","/login.do",{"user.email":u,"user.password":p,"crp":crp})
    ck=cookie_of(hd)
    if not ck: raise SystemExit("login %s: no cookie (HTTP %s) %s"%(who,st,re.sub(r"\s+"," ",raw)[:200]))
    return ck,st,[v for k,v in hd if k.lower()=="location"]
def text(raw): return re.sub(r"\s+"," ",re.sub(r"<script.*?</script>|<style.*?</style>|<[^>]+>"," ",raw,flags=re.S))
