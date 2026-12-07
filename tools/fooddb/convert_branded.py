import collections, sys, re
S='/mnt/user-data/uploads/FoodData/slim'
c=collections.Counter()
with open(f'{S}/off_uk.tsv',errors='replace') as f:
    h=f.readline().rstrip('\n').split('\t'); bi=h.index('brands')
    for l in f:
        p=l.rstrip('\n').split('\t')
        if len(p)>bi:
            for b in p[bi].split(','):
                b=b.strip().lower()
                if len(b)>=3: c[b]+=1
US={'great value','good & gather','kroger','whole foods market','h-e-b','publix','marketside','meijer','food lion','hy-vee','wegmans','safeway','signature select','365','365 everyday value','kirkland signature','trader joe\'s','simple truth','simple truth organic','market pantry','member\'s mark','giant','stop & shop','shoprite','harris teeter','winn-dixie','weis','price chopper','hannaford','food club','best choice','clover valley','great value organic','up & up','archer farms','private selection','o organics','lucerne','essential everyday','spartan','our family','brookshire\'s','schnucks','smart & final','first street','food 4 less','raley\'s','sprouts farmers market','harvest farms','aldi','lidl','iceland','tesco','asda','sainsbury\'s','morrisons','waitrose','co-op','m&s'}
brands={b for b,n in c.items() if n>=15 and b not in US}
ID={1003:"protein",1005:"carbs",1079:"fibre",1009:"starch",1004:"fat",1258:"sat_fat",1292:"mono_fat",1293:"poly_fat",1257:"trans_fat",1253:"cholesterol",1093:"sodium",1092:"potassium",1087:"calcium",1089:"iron",1090:"magnesium",1095:"zinc",1091:"phosphorus",1103:"selenium",1098:"copper",1101:"manganese",1100:"iodine",1106:"vit_a",1162:"vit_c",1114:"vit_d",1109:"vit_e",1185:"vit_k",1165:"thiamin",1166:"riboflavin",1167:"niacin",1170:"pantothenic",1175:"vit_b6",1178:"vit_b12",1176:"biotin",1057:"caffeine",1018:"alcohol",1051:"water"}
keep={}; latest={}
for l in open(f'{S}/branded_keep.tsv',encoding='utf-8'):
    p=l.rstrip('\n').split('\t')
    if len(p)<6 or p[1].strip().lower() not in brands: continue
    fid,brand,ss,su,hh,gtin=p
    k=gtin or fid
    if k in latest and int(latest[k])>int(fid): continue
    latest[k]=fid; keep[fid]=(brand,ss,su,hh)
keep={latest[k]:keep[latest[k]] for k in latest}
names={}
for l in open(f'{S}/branded_names.tsv',encoding='utf-8'):
    p=l.rstrip('\n').split('\t')
    if len(p)>=2 and p[0] in keep: names[p[0]]=p[1]
vals=collections.defaultdict(dict)
for l in open(f'{S}/branded_nutrients.tsv',encoding='utf-8'):
    f,n,a=l.rstrip('\n').split('\t')
    if f in keep:
        try: vals[f][int(n)]=float(a)
        except: pass
def tc(s):
    s=s.strip()
    if s.isupper() or s.islower(): s=re.sub(r"[A-Za-z]+('[A-Za-z]+)?", lambda m: m.group(0).capitalize(), s.lower())
    return s
def r(v): v=round(v,3); return int(v) if v==int(v) else v
rows=[]; seen=set()
for fid,(brand,ss,su,hh) in keep.items():
    v=vals.get(fid); nm=names.get(fid)
    if not v or not nm: continue
    kcal=v.get(1008) or v.get(2048) or v.get(2047)
    if kcal is None or not (0<=kcal<=902): continue
    n={k:v[i] for i,k in ID.items() if i in v}; n['energy']=kcal
    if 2000 in v: n['sugars']=v[2000]
    if 1177 in v or 1190 in v: n['folate']=v.get(1177,v.get(1190))
    if 'vit_a' not in n and 1104 in v: n['vit_a']=v[1104]*0.3
    if 'vit_d' not in n and 1110 in v: n['vit_d']=v[1110]/40
    if any(n.get(k,0)>100 for k in ('protein','carbs','fat')): continue
    name=tc(nm); b=tc(brand); key=(name.lower(),b.lower())
    if key in seen: continue
    seen.add(key)
    try: sg=float(ss)
    except: sg=None
    sg=r(sg) if sg and su.lower() in ('g','grm','ml','mlt') and 0<sg<2000 else ''
    sl=tc(hh)[:40] if sg else ''
    rows.append((f"b{fid}",name,b,sg,sl,";".join(f"{k}={r(x)}" for k,x in sorted(n.items()) if x is not None and x>=0)))
with open('out/branded.tsv','w') as w:
    for x in rows: w.write('\t'.join(map(str,x))+'\n')
print(len(rows), len(brands))
