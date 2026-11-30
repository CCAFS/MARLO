import sys,os,json
sys.path.insert(0,os.path.dirname(os.path.abspath(__file__)))
from lib import *
def short(s,n=300): return re.sub(r"\s+"," ",s)[:n]
for who in ("admin45","sa"):
    ck,st,loc=login(who)
    open(os.path.join(SP,"cookie-"+who),"w").write(ck.split("=",1)[1])
    print("login",who,"->",st,loc)
ck=open(os.path.join(SP,"cookie-sa")).read(); ck="JSESSIONID="+ck
print("== superadmin")
for p in ("/superadmin/marloInstitutions.do","/superadmin/marloInstitutions.do?crp=AICCRA","/superadmin/superadmin.do","/admin/AICCRA/marloInstitutions.do"):
    st,raw,hd=http_("GET",p,cookie=ck)
    t=text(raw)
    print(p,"->",st,[v for k,v in hd if k.lower()=="location"],"len",len(raw),"|",short(t,200))
    print("   has 'Request Institutions':", "Request Institutions" in raw, " unit chip/filter markers:", [m for m in ("unitFilter","unit-chip","globalUnitFilter") if m in raw])
print("== System Admin page link scan")
st,raw,hd=http_("GET","/superadmin/superadmin.do",cookie=ck)
print("marloInstitutions refs:",re.findall(r'[^"\']*marloInstitutions[^"\']*',raw)[:5], "'Request Institutions' in page:", "Request Institutions" in raw)
