"""Even out the exercise drawings so every one animates cleanly (17 Dec 2026).

Run after build.py: python3 tools/exercise_art/normalise.py
- A bold copy of a pose sitting in the middle of three (a preview frame in the source, heavier than the other two and
  the same outline as one of them) is dropped, so the animation does not pulse.
- A pose drawn much fainter than its siblings is thickened (outline offset with shapely) to match them.
- REVERT: poses where the measure misjudged and thickening made them too heavy; these keep their original lines.
Needs: pip install svgpathtools shapely cairosvg opencv-contrib-python pillow numpy
"""
import os, re, io, json, shutil, tempfile, numpy as np, cv2, cairosvg
from PIL import Image
from svgpathtools import parse_path
from shapely.geometry import Polygon
from shapely.validation import make_valid
here = os.path.dirname(os.path.abspath(__file__))
DST = os.path.abspath(os.path.join(here, '..', '..', 'app/src/main/assets/art'))
SRC = tempfile.mkdtemp(); shutil.rmtree(SRC); shutil.copytree(DST, SRC)
REVERT = {'banded-monster-walk.txt','cable-crunch.txt','dumbbell-hip-thrust.txt','dumbbell-side-bend.txt','dumbbell-sumo-squat.txt',
          'hip-adduction-machine.txt','hip-thrust.txt','landmine-press.txt','landmine-romanian-deadlift.txt','landmine-squat.txt',
          'push-press.txt','rack-pull.txt','sumo-deadlift.txt','trap-bar-deadlift.txt','wrist-curl.txt','hip-abduction-machine.txt',
          'machine-shoulder-press.txt','smith-machine-hip-thrust.txt','barbell-glute-bridge.txt','cable-rear-delt-fly.txt',
          'chest-supported-row.txt','kneeling-hip-flexor-stretch.txt','reverse-hyperextension.txt'}
def to_geom(d):
    rings=[]
    for sub in parse_path(d).continuous_subpaths():
        L=sub.length()
        if L<1e-6: continue
        n=max(8,int(L/1.2))
        pts=[sub.point(t) for t in np.linspace(0,1,n,endpoint=False)]
        poly=Polygon([(p.real,p.imag) for p in pts])
        if poly.area<0.5: continue
        rings.append(make_valid(poly))
    g=None
    for r in rings: g=r if g is None else g.symmetric_difference(r)   # even-odd fill
    return make_valid(g)
def to_d(g):
    out=[]
    polys=[g] if isinstance(g,Polygon) else [p for p in getattr(g,'geoms',[]) if isinstance(p,Polygon)]
    for p in polys:
        for ring in [p.exterior,*p.interiors]:
            c=list(ring.coords)[:-1]
            if len(c)<3: continue
            out.append('M'+' '.join(f'{x:.1f} {y:.1f}' for x,y in c)+'Z')
    return ''.join(out)

def bbox(d): return parse_path(d).bbox()
def raster(d, fr, W=1400):
    x0,x1,y0,y1=fr; w=x1-x0+20; h=y1-y0+20; H=int(W*h/w)
    svg=f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="{x0-10} {y0-10} {w} {h}" width="{W}" height="{H}"><path fill-rule="evenodd" fill="#000" d="{d}"/></svg>'
    a=np.array(Image.open(io.BytesIO(cairosvg.svg2png(bytestring=svg.encode()))).convert('RGBA'))[...,3]
    return (a>100).astype(np.uint8), W/w
def width(m,s):
    dt=cv2.distanceTransform(m,cv2.DIST_L2,5); sk=cv2.ximgproc.thinning(m*255); v=dt[sk>0]
    return 2*float(np.median(v))/s if v.size else 0.0
def sil(m):
    ys,xs=np.nonzero(m); c=m[ys.min():ys.max()+1, xs.min():xs.max()+1]
    c=cv2.resize(c,(120,160),interpolation=cv2.INTER_AREA)
    return cv2.dilate((c>0).astype(np.uint8),np.ones((9,9)))
def iou(a,b): return (a&b).sum()/max(1,(a|b).sum())
log={}
for f in sorted(os.listdir(SRC)):
    ls=[l.strip() for l in open(f'{SRC}/{f}') if l.strip()]
    b=[bbox(l) for l in ls]; fr=(min(x[0] for x in b),max(x[1] for x in b),min(x[2] for x in b),max(x[3] for x in b))
    ms=[raster(l,fr) for l in ls]; ws=[width(m,s) for m,s in ms]
    keep=list(range(len(ls)))
    if len(ls)==3 and ws[1]>1.5*max(ws[0],ws[2]):
        s1=sil(ms[1][0]); dup=max(iou(s1,sil(ms[0][0])), iou(s1,sil(ms[2][0])))
        if dup>0.6: keep=[0,2]
    kw=[ws[i] for i in keep]; want=float(np.median(kw)) if len(kw)>2 else max(kw)
    new=[]; ch=[]
    for i in keep:
        r=ws[i]/want
        if r>=0.8 or f in REVERT: new.append(ls[i]); ch.append('ok'); continue
        delta=min((want-ws[i])/2, ws[i]*0.6)
        g=to_geom(ls[i]).buffer(delta, join_style=1).simplify(0.2)
        new.append(re.sub(r'M(-?[\d.]+) (-?[\d.]+) ', r'M\1 \2L', to_d(g))); ch.append(f'thickened {r:.2f}')
    open(f'{DST}/{f}','w').write('\n'.join(new)+'\n')
    log[f]={'kept':keep,'w':[round(w,2) for w in ws],'ch':ch}
json.dump(log,open(os.path.join(SRC,'log.json'),'w'),indent=0)
print('dropped',sum(len(v['kept'])<len(v['w']) for v in log.values()),'thickened',sum(any(c!='ok' for c in v['ch']) for v in log.values()))
print([f for f,v in log.items() if len(v['kept'])<len(v['w'])])
