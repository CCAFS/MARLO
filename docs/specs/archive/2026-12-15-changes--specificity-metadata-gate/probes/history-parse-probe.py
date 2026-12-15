import re,sys,os,json
M=sys.argv[1]; J=sys.argv[2]
keys=set(json.load(open(J))["specificities"].keys()) if "specificities" in json.load(open(J)) else None
data=json.load(open(J))
def tok(s):
    out=[];i=0;cur='';depth=0
    while i<len(s):
        c=s[i]
        if c in "'\"":
            q=c;j=i+1;buf=''
            while j<len(s):
                if s[j]=='\\': buf+=s[j+1];j+=2;continue
                if s[j]==q:
                    if j+1<len(s) and s[j+1]==q: buf+=q;j+=2;continue
                    break
                buf+=s[j];j+=1
            cur+='\x00'+buf;i=j+1;continue
        if c=='(' : depth+=1
        if c==')' :
            if depth==0: out.append(cur.strip());return out,i
            depth-=1
        if c==',' and depth==0: out.append(cur.strip());cur='';i+=1;continue
        cur+=c;i+=1
    return out,i
found={};unparsed=[]
pat=re.compile(r"insert\s+into\s+`?parameters`?\s*\(([^)]*)\)\s*(values\s*\(|select\s+)",re.I)
for f in sorted(os.listdir(M)):
    s=open(os.path.join(M,f),encoding='utf-8',errors='replace').read()
    for m in pat.finditer(s):
        cols=[c.strip().strip('`').lower() for c in m.group(1).split(',')]
        vals,_=tok(s[m.end():])
        if 'key' not in cols or 'category' not in cols or len(vals)<len(cols):
            unparsed.append(f);continue
        k=vals[cols.index('key')];cat=vals[cols.index('category')]
        if not k.startswith('\x00'): unparsed.append(f+" key="+k[:30]);continue
        k=k[1:];cat=cat.lstrip('\x00').strip()
        found.setdefault(k,set()).add(cat)
cat2={k for k,v in found.items() if '2' in v}
print("keys parsed",len(found),"cat2",len(cat2),"unparsed",len(unparsed))
print(list(data.keys()))
J2=set(data["specificities"].keys())
print("JSON",len(J2),"cat2 in JSON",len(cat2&J2),"JSON not found as cat2",len(J2-cat2),"cat2 not in JSON",sorted(cat2-J2))
print("JSON missing entirely from parse:",sorted(J2-set(found))[:40])
print("unparsed:",unparsed)
