# NOTE: the office step of the first run (t12-s3-alerts-unit45.out) sent the wrong parameter (`countries=113`; the action reads
# `countriesID=<ISO alpha-2>`), so its office alert had an empty "()" country. Superseded for the office alert by
# t13-s3-office-alert-probe.py / t13-s3-office-alert.out; this script now sends countriesID.
import sys,os,time
sys.path.insert(0,os.path.dirname(os.path.abspath(__file__)))
from lib import *
PH="431"; project="102076"
print("== T12 step 3: alerts for unit AICCRA (45), submitted as req45; evidence = email_logs (to/cc/bbc as recorded)")
print("   unit administrators (SQL, same definition as findUnitAdministrators):",[r[0] for r in sql("SELECT u.email FROM users u JOIN crp_users cu ON cu.user_id=u.id AND cu.is_active=1 JOIN global_units g ON g.id=cu.global_unit_id WHERE g.acronym='AICCRA' AND u.is_active=1 AND EXISTS (SELECT 1 FROM user_roles ur JOIN roles r ON r.id=ur.role_id WHERE ur.user_id=u.id AND r.global_unit_id=g.id AND r.acronym='CRP-Admin')")])
ck,_,_=login("req45","AICCRA")
m0=int(one("SELECT IFNULL(MAX(id),0) FROM email_logs"))
st,raw,hd=http_("POST","/projects/AICCRA/partnerSave.do",{"activityPartner.partner.name":"T12 probe alert partner","activityPartner.partner.institutionType.id":"31","activityPartner.partner.acronym":"T12A","locationId":"78","activityPartner.partner.websiteLink":"https://t12.example","projectID":project,"context":"project","phaseID":PH,"save":""},cookie=ck)
print("   POST partnerSave ->",st,[v for k,v in hd if k.lower()=="location"])
st,raw,hd=http_("POST","/requestCountryOffice.do",{"projectID":project,"institutionID":"11998","countriesID":"GB","phaseID":PH},cookie=ck)
print("   POST requestCountryOffice ->",st,re.sub(r"\s+"," ",raw)[:120])
time.sleep(5)
for r in sql("SELECT id,IFNULL(to_email,'NULL'),IFNULL(cc_email,'NULL'),IFNULL(bbc_email,'NULL'),IFNULL(global_unit_id,'NULL'),IFNULL(source_action,''),subject,succes_email FROM email_logs WHERE id>%d ORDER BY id"%m0):
    msg=one("SELECT message FROM email_logs WHERE id=%s"%r[0])
    links=re.findall(r'href="([^"]*marloInstitutions[^"]*)"',msg)
    print("   email_logs id=%s unit=%s source=%s succes=%s\n      subject=%r\n      to=%r\n      cc=%r bbc=%r\n      links to review screen=%s | 'Review the request in the Institutions list'=%s"%(r[0],r[4],r[5],r[7],r[6],r[1],r[2],r[3],links,"Review the request in the Institutions list" in msg))
