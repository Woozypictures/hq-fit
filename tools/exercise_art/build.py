"""Build exercise_art.tsv and assets/art/ from a GymMane checkout.

Usage: python3 build.py /path/to/GymMane

The drawings are Workout Guide / Everkinetic art (CC BY-SA 4.0) as GymMane ships them: one text file per exercise,
one SVG path per line (one line per pose). Woozy Fit's names are matched to GymMane's catalogue (exact, then the same
words in any order), plus a hand list for the exercises in Mahesh's own plans. Only matched drawings are copied.
"""
import os, re, shutil, sys

gm = sys.argv[1]
here = os.path.dirname(os.path.abspath(__file__))
root = os.path.abspath(os.path.join(here, '..', '..'))
fit_tsv = os.path.join(root, 'core/data/src/main/assets/exercises.tsv')
out_dir = os.path.join(root, 'app/src/main/assets/art')
out_tsv = os.path.join(root, 'app/src/main/assets/exercise_art.tsv')

src = open(os.path.join(gm, 'lib/catalog/exercise_catalog.dart')).read()
cat = {}
for b in re.split(r'\n  [A-Za-z]*\(\n', src):
    n = re.search(r"name: '([^']+)'", b); a = re.search(r"art: '([^']+)'", b)
    if n and a: cat[n.group(1)] = a.group(1)
arts = {f[:-4] for f in os.listdir(os.path.join(gm, 'assets/art')) if f.endswith('.txt')}

def norm(s):
    s = re.sub(r'[^a-z0-9 ]', '', s.lower().replace('-', ' '))
    return ' '.join(s.split())
def key(s): return ' '.join(sorted(norm(s).split()))

# GymMane's own list of other names for the same exercise.
al = open(os.path.join(gm, 'lib/catalog/exercise_aliases.dart')).read()
for m in re.finditer(r"'([^']+)': \[([^\]]*)\]", al):
    if m.group(1) in cat:
        for x in re.findall(r"'([^']+)'", m.group(2)): cat.setdefault(x, cat[m.group(1)])

exact, loose = {}, {}
for name, slug in cat.items():
    if slug in arts: exact[norm(name)] = slug; loose[key(name)] = slug
for slug in arts: exact.setdefault(norm(slug), slug); loose.setdefault(key(slug), slug)

# Mahesh's own exercises (names as they are in his plans), checked by hand.
HAND = {
    'Barbell Curl': 'ez-bar-curl', 'Barbell Hip Thrust': 'hip-thrust', 'Barbell Reverse Curl': 'reverse-curl',
    'Barbell Skullcrusher': 'skull-crusher', 'Cable Bent-Over Triceps Extension': 'overhead-tricep-extension',
    'Cable Rope Overhead Tricep Extension': 'overhead-tricep-extension', 'Cable Triceps Pushdown': 'tricep-pushdown',
    'Decline Chest Press Machine': 'decline-chest-press-machine', 'External Rotation with Cable': 'cable-internal-rotation',
    'Face Pull': 'face-pull', 'Front Cable Raise': 'cable-front-raise', 'Hack Squat': 'hack-squat', 'Hammer Curl': 'hammer-curl',
    'Hyperextensions (Back Extensions)': 'back-extension', 'Leg Extensions': 'leg-extension', 'Leg Press': 'leg-press',
    'Leverage Chest Press': 'machine-chest-press', 'Leverage Incline Chest Press': 'incline-chest-press-machine',
    'Leverage Shoulder Press': 'machine-shoulder-press', 'Low Cable Crossover': 'cable-fly', 'Lying Leg Curls': 'leg-curl',
    'Machine Fly': 'pec-deck', 'Machine Hip Abduction': 'hip-abduction-machine', 'Machine Hip Adduction': 'hip-adduction-machine',
    'Machine Lateral Raise': 'machine-lateral-raise', 'Machine-Assisted Pull-Up': 'assisted-pull-up', 'Preacher Curl': 'preacher-curl',
    'Reverse Machine Flyes': 'reverse-pec-deck', 'Romanian Deadlift With Dumbbells': 'dumbbell-romanian-deadlift',
    'Seated Cable Rows': 'seated-row', 'Seated Calf Raise': 'seated-calf-raise', 'Smith Machine Shrug': 'smith-shrug',
    'Standing Calf Raises': 'standing-calf-raise', 'Monster Walk': 'banded-monster-walk', 'Straight Arm Pulldown': 'straight-arm-pulldown', 'Treadmill Walk': 'walking',
    'Tricep Dip (Assisted)': 'assisted-dip', 'Wide-Grip Lat Pulldown': 'wide-grip-lat-pulldown',
}

out = {}
for n, s in HAND.items():
    assert s in arts, s
    out[n.lower()] = s
for line in open(fit_tsv).read().splitlines()[1:]:
    name = line.split('\t')[1]
    s = exact.get(norm(name)) or loose.get(key(name))
    if s: out.setdefault(name.lower(), s)

# Same movement on other kit: drop only the equipment words (keep lying, seated, reverse, incline...), and use the
# drawing most often given to that movement. One-word movements ("walk") are too vague, so they need an exact match.
import collections
EQ = set('barbell dumbbell dumbbells cable machine lever leverage smith band banded kettlebell ez bar ezbar weighted v2 v 2 with resistance'.split())
def unify(s): return norm(s.replace('biceps', 'bicep').replace('Biceps', 'bicep').replace('triceps', 'tricep').replace('Triceps', 'tricep'))
def core(s): return ' '.join(w for w in unify(s).split() if w not in EQ)
votes = collections.defaultdict(collections.Counter)
for name, slug in cat.items():
    if slug in arts: votes[core(name)][slug] += 1
cores = {c: cnt.most_common(1)[0][0] for c, cnt in votes.items() if len(c.split()) >= 2}
for line in open(fit_tsv).read().splitlines()[1:]:
    name = line.split('\t')[1]
    s = cores.get(core(name))
    if s: out.setdefault(name.lower(), s)

# A drawing must show the same kit as the exercise (17 Dec): a band row drawn with a barbell is the wrong picture.
# A straight bar and an EZ bar count as the same; a drawing with no kit in its name is fine for anything.
KIT = {'barbell': 'barbell', 'ez': 'barbell', 'dumbbell': 'dumbbell', 'kettlebell': 'kettlebell', 'cable': 'cable',
       'band': 'band', 'banded': 'band', 'smith': 'smith', 'machine': 'machine', 'landmine': 'barbell'}
fit_eq = {l.split('\t')[1].lower(): l.split('\t')[3].lower() for l in open(fit_tsv).read().splitlines()[1:] if l.count('\t') > 3}
def kit_of_eq(eq):
    if 'smith' in eq: return 'smith'
    if 'landmine' in eq: return 'barbell'
    if 'leverage' in eq or 'machine' in eq or 'sled' in eq: return 'machine'
    for k in ('kettlebell', 'dumbbell', 'cable', 'band', 'barbell'):
        if k in eq: return k
    return 'none'
def kit_ok(name, slug):
    eq = fit_eq.get(name)
    if eq is None: return True
    want = kit_of_eq(eq)
    has = [KIT[w] for w in slug.split('-') if w in KIT]
    if not has: return True
    if 'machine' in has and want == 'machine': return True
    return want in has
dropped = [n for n, s in out.items() if n not in {k.lower() for k in HAND} and not kit_ok(n, s)]
for n in dropped: del out[n]
print(len(dropped), 'dropped for showing other kit')

if os.path.isdir(out_dir): shutil.rmtree(out_dir)
os.makedirs(out_dir)
for s in sorted(set(out.values())):
    shutil.copy(os.path.join(gm, 'assets/art', s + '.txt'), os.path.join(out_dir, s + '.txt'))
with open(out_tsv, 'w') as f:
    for n in sorted(out): f.write(f'{n}\t{out[n]}\n')
print(len(out), 'names,', len(set(out.values())), 'drawings')
