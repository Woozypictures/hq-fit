# Builds the own-*-stretch drawings from Everkinetic figures (17 Dec 2026): erase the kit, trace the result (potrace), add the mirrored side.
# Needs the Everkinetic conversion from everkinetic.py (/tmp/ekout/paths.json).
import json,io,cairosvg,numpy as np,cv2,potrace
from PIL import Image
paths=json.load(open('/tmp/ekout/paths.json'))
W=800
def ras(d, vb):
    x0,y0,w,h=[float(v) for v in vb.split()]; H=int(W*h/w)
    svg=f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="{vb}" width="{W}" height="{H}"><path fill-rule="evenodd" fill="#000" d="{d}"/></svg>'
    a=np.array(Image.open(io.BytesIO(cairosvg.svg2png(bytestring=svg.encode()))).convert('RGBA'))[...,3]
    return (a>110).astype(np.uint8), W/w, (x0,y0)
def line_mask(shape, segs, th):
    m=np.zeros(shape,np.uint8)
    for (a,b) in segs: cv2.line(m,a,b,1,th)
    return m
def trace(m, scale, origin, flip_w=None):
    if flip_w is not None: m=m[:, ::-1]
    bm=potrace.Bitmap(~m.astype(bool)); pl=bm.trace(turdsize=6, opttolerance=0.25, alphamax=1.0)
    ox,oy=origin
    def P(p): x,y=p.x/scale+ox, p.y/scale+oy; return f'{x:.2f} {y:.2f}'
    out=[]
    for c in pl:
        out.append('M'+P(c.start_point))
        for s in c.segments:
            if s.is_corner: out.append('L'+P(s.c)+'L'+P(s.end_point))
            else: out.append('C'+P(s.c1)+' '+P(s.c2)+' '+P(s.end_point))
        out.append('Z')
    return ''.join(out)
# --- Shoulder stretch: crossover pose 2 with the bands taken out; the hips and legs come back from pose 1.
a,b,va,vb=paths['Crossover with Bands']
p0,sc,org=ras(a,va); p1,_,_=ras(b,vb)
def ext(x0,y0,x1,y1,xe):
    k=(y1-y0)/(x1-x0); return (int(x0-(x0-40 if x0>40 else 0)*0), int(y0)), (int(xe), int(y0+k*(xe-x0)))
segs=[ext(64,594,349,409,540), ext(213,592,343,484,560), ext(230,487,351,408,530)]
segs=[((a[0]-8,int(a[1]+ (8*((b[1]-a[1])/(b[0]-a[0]))*-1))),b) for a,b in segs]
band1=line_mask(p1.shape,segs,18)
band0=line_mask(p0.shape,[((-5,440),(130,292)),((176,620),(342,502)),((474,401),(582,336))],20)
clean=p1.copy(); clean[band1>0]=0
restore=p0.copy(); restore[band0>0]=0
# Below the crossing arm the body is the same in both poses: take it whole from pose 1, which has no band across it.
clean[335:, 330:]=restore[335:, 330:]
clean[400:, :330]=np.maximum(clean[400:, :330], restore[400:, :330])
clean=cv2.morphologyEx(clean, cv2.MORPH_OPEN, np.ones((2,2),np.uint8))
n,lab,st,_=cv2.connectedComponentsWithStats(clean)
for i in range(1,n):
    if st[i,cv2.CC_STAT_AREA]<40: clean[lab==i]=0
cv2.imwrite('shoulder.png',255-clean*255)
d1=trace(clean,sc,org)
# mirrored for the other side: flip about the figure's centre line
ys,xs=np.nonzero(clean); cx=(xs.min()+xs.max())//2
mir=np.zeros_like(clean); w=clean.shape[1]
sh=np.roll(clean[:, ::-1], -(w-1-2*cx), axis=1); mir=sh
cv2.imwrite('shoulder_m.png',255-mir*255)
d2=trace(mir,sc,org)
open('shoulder-stretch.txt','w').write(d1+'\n'+d2+'\n')
# --- Triceps stretch: hands behind the head, dumbbell plate above the head taken out; then the mirror (other side).
a,b,va,vb=paths['Standing Triceps Extension']
t0,sc2,org2=ras(a,va)
clean=t0.copy()
poly=np.array([(292,150),(418,150),(418,196),(405,201),(300,192)],np.int32)
m=np.zeros_like(clean); cv2.fillPoly(m,[poly],1); clean[m>0]=0
cv2.ellipse(clean,(388,255),(44,62),0,200,340,1,7)   # the top of the head, where the plate sat
cv2.imwrite('triceps.png',255-clean*255)
ys,xs=np.nonzero(clean); cx=(xs.min()+xs.max())//2; w=clean.shape[1]
mir=np.roll(clean[:, ::-1], -(w-1-2*cx), axis=1)
open('triceps-stretch.txt','w').write(trace(clean,sc2,org2)+'\n'+trace(mir,sc2,org2)+'\n')
cv2.imwrite('triceps_m.png',255-mir*255)
print('ok')
