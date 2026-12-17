# Adds Everkinetic drawings (github.com/everkinetic/data, CC BY-SA 4.0) for exercises with no drawing. Clone the repo to /tmp/ek first.
# Part 1 converts each exercise's relaxation and tension SVG (the #333 ink) to one path per pose; part 2 matches names.
import json,re,os,collections,io
d=json.load(open('/tmp/ek/exercises.json'))
exec(open('/tmp/ekmatch.py').read()) if os.path.exists('/tmp/ekmatch.py') else None
def ink(fn):
    s=open(fn).read()
    vb=re.search(r'viewBox="([^"]+)"',s).group(1)
    g=re.search(r'<g fill="#333"[^>]*>(.*?)</g>',s,re.S)
    if not g: return None,vb
    ds=re.findall(r'<path[^>]*\sd="([^"]+)"',g.group(1))
    return ''.join(x.strip() for x in ds), vb
out={}
for e in d:
    a=f"/tmp/ek/dist/svg/{e['id_num']}-relaxation.svg"; b=f"/tmp/ek/dist/svg/{e['id_num']}-tension.svg"
    if not (os.path.exists(a) and os.path.exists(b)): continue
    pa,va=ink(a); pb,vb=ink(b)
    if pa and pb: out[e['title']]=(pa,pb,va,vb)
json.dump(out,open('/tmp/ekout/paths.json','w'))
print(len(out),'exercises converted;', sum(1 for v in out.values() if v[2]!=v[3]),'with different canvases')
import json,re,collections
d=json.load(open('/tmp/ek/exercises.json'))
STOP={'with','using','the','a','on','of','to','and','or','an'}
SYN={'dumbbells':'dumbbell','barbells':'barbell','deadlifts':'deadlift','flys':'fly','flyes':'fly','biceps':'bicep','triceps':'tricep','curls':'curl','raises':'raise','rows':'row','squats':'squat','lunges':'lunge','presses':'press','shrugs':'shrug','extensions':'extension','ups':'up','bands':'band','exercise':'','lever':'machine','leverage':'machine'}
def toks(s):
    s=s.lower().replace("’","").replace("'","").replace('-',' ').replace('dead lift','deadlift').replace('pull down','pulldown').replace('push up','pushup')
    t=[SYN.get(w,w) for w in re.sub('[^a-z0-9 ]',' ',s).split()]
    t=[w[:-1] if len(w)>3 and w.endswith('s') and not w.endswith('ss') else w for w in t]
    return frozenset(w for w in t if w and w not in STOP)
paths=json.load(open('/tmp/ekout/paths.json'))
ek={}
for e in d:
    if e['title'] in paths: ek.setdefault(toks(e['title']),e['title'])
fit={}
for l in open('/home/claude/hq-fit/core/data/src/main/assets/exercises.tsv').read().splitlines()[1:]:
    p=l.split('\t')
    if len(p)>3: fit[p[1].lower()]=p
art={l.split('\t')[0] for l in open('/home/claude/hq-fit/app/src/main/assets/exercise_art.tsv') if '\t' in l}
hits={}
for n in fit:
    if n in art: continue
    k=toks(re.sub(r'\s*v\.\s*\d+$','',n))
    if k in ek: hits[n]=ek[k]
def slug(t): return 'ek-'+re.sub('[^a-z0-9]+','-',t.lower()).strip('-')
json.dump({n:(t,slug(t)) for n,t in hits.items()},open('/tmp/ekout/hits.json','w'),indent=0)
print(len(hits),'names ->',len(set(hits.values())),'drawings')
