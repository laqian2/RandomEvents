"""產生 src/main/resources/models/。改造型改這裡。Writes the models folder; edit shapes here."""
import math
O = {}
def r(v): return ('%.3f' % v).rstrip('0').rstrip('.') or '0'
def v3(t): return ' '.join(r(float(x)) for x in t)
class M:
    def __init__(s, id, beat=10, note='', **colors):
        s.beat, s.note, s.colors, s.joints, s.parts = beat, note, colors, [], []; O[id] = s
    def j(s, id, pivot, axis='x', swing=0, rest=0, every=40, phase=0, on=None): s.joints.append((id, pivot, axis, swing, rest, every, phase, on)); return id
    def box(s, b, at, size, turn=(0, 0, 0), on=None, glow=False, kite=False):
        t = f"{b}; at {v3(at)}; size {v3(size)}"
        if any(turn): t += f"; turn {v3(turn)}"
        if kite: t += "; kite"
        if glow: t += "; glow"
        if on: t += f"; on {on}"
        s.parts.append(t)
    def kite(s, b, at, size, turn=(0, 0, 0), on=None, glow=False): s.box(b, at, size, turn, on, glow, True)
S = (-1, 1)
SKIN = ['smooth_sandstone', 'stripped_birch_wood', 'packed_mud', 'white_terracotta', 'brown_terracotta']
CLOTH = ['brown_terracotta', 'green_terracotta', 'cyan_terracotta', 'gray_wool', 'red_terracotta', 'yellow_terracotta', 'light_gray_wool', 'brown_wool', 'blue_terracotta']

# ---------- 天上 ----------
m = M('meteor', note='流星 Meteor'); m.kite('white_concrete', (0, 0, 0), (.9, .5, 1.8), glow=True); m.kite('ochre_froglight', (0, 0, -3), (.55, .3, 7), glow=True); m.kite('white_terracotta', (0, 0, -7), (.24, .15, 13), glow=True)

def whale(id, note, deck=None):
    m = M(id, 20, note); A, B, C, D = 'cyan_terracotta', 'light_gray_terracotta', 'gray_concrete', 'calcite'; A = 'blue_terracotta' if deck == 'old' else 'cyan_terracotta'; A = 'gray_glazed' if 0 else A
    A, B = ('andesite', 'cyan_terracotta') if deck == 'calf' else ('cyan_terracotta', 'cyan_terracotta')
    h = m.j('head', (0, 0, 3.4), rest=4, swing=1.6, every=140)
    a = m.j('rear', (0, .25, -3.4), rest=4, swing=3.5, every=140, phase=-.12)
    t = m.j('tail', (0, .35, -7.7), rest=5, swing=5.5, every=140, phase=-.22, on='rear')
    u = m.j('stem', (0, .4, -11.3), rest=4, swing=8, every=140, phase=-.32, on='tail')
    w = m.j('fluke', (0, .5, -14.4), rest=-6, swing=16, every=140, phase=-.42, on='stem')
    m.box(A, (0, .1, -.2), (6, 4.5, 6.6)); m.box(A, (0, .1, -.2), (6.3, 3.3, 5.4)); m.box(A, (0, 2.4, -.2), (4.2, .6, 6.2)); m.box(A, (0, .12, 3.4), (5.75, 4.1, 2.6)); m.box(A, (0, .2, -4), (5.35, 4.05, 2.6))
    m.box(A, (0, .1, 6), (5.45, 3.6, 4.6), on=h); m.box(A, (0, 1.95, 6), (3.8, .5, 5), on=h); m.box(A, (0, 0, 8.6), (5, 3.05, 2.2), on=h); m.box(A, (0, -.1, 9.9), (4.2, 2.4, 1.5), on=h); m.box(A, (0, -.25, 10.8), (3.1, 1.7, .9), on=h)
    m.box(D, (0, -1.95, 6.3), (4.9, 1.3, 7.4), on=h); m.box(D, (0, -2.3, -.2), (5.3, 1.2, 6.6)); m.box(C, (0, -1.12, 6.5), (5.62, .14, 6.6), on=h)
    for s in S:
        m.box('black_concrete', (s*2.8, -.45, 4.9), (.12, .42, .5), on=h); m.box('white_concrete', (s*2.83, -.32, 5.02), (.12, .13, .14), on=h)
        f = m.j('fin'+'LR'[s < 0], (s*2.8, -1.5, 5.3), 'z', swing=s*12, rest=-s*30, every=160, phase=.1)
        m.kite(B, (s*5.1, -1.5, 4.1), (6.9, .34, 2.7), (0, s*29.5, 0), on=f)
        m.kite(B, (s*1.75, .5, -15.4), (5.6, .3, 2.5), (0, s*27.5, 0), on=w)
    m.box(A, (0, .25, -5.5), (4.7, 3.6, 4.8), on=a); m.box(D, (0, -1.5, -5.1), (3.8, .7, 4.2), on=a); m.kite(B, (0, 2.35, -6), (2.6, .26, 2.2), (-40, 0, 90), on=a)
    m.box(A, (0, .45, -8.3), (3.9, 2.95, 2.2), on=t); m.box(A, (0, .35, -9.9), (3, 2.3, 3.4), on=t); m.box(A, (0, .4, -12.8), (1.7, 1.4, 3.6), on=u)
    if deck in ('old',):
        for x, y, z, q in ((1.5, 2.25, 7, .5), (1, 2.25, 8, .34), (-1.3, 2.25, 6, .42), (-1.8, 2.05, 3.2, .5), (1.9, 2.7, .6, .55), (-.6, 2.72, -1.6, .4), (2.9, .8, 2, .4)): m.box('dead_brain_coral_block', (x, y, z), (q, .22, q))
    if deck == 'garden':
        m.box('moss_block', (0, 2.8, -.2), (3.9, .3, 5.6)); m.box('moss_block', (.4, 3, .3), (2.6, .3, 3.6))
        m.box('oak_log', (.5, 4.2, .6), (.5, 2.4, .5)); m.box('azalea_leaves', (.5, 5.9, .6), (2.6, 1.6, 2.6)); m.box('flowering_azalea_leaves', (.2, 6.9, .4), (1.6, 1, 1.6)); m.box('fern', (-1.1, 3.4, 1.8), (.9, .9, .9)); m.box('oxeye_daisy', (-1, 3.4, -1.4), (.8, .8, .8)); m.box('azure_bluet', (1.1, 3.4, -1.9), (.8, .8, .8))
whale('whale', '鯨魚 Whale'); whale('whale_calf', '小鯨魚 Calf', 'calf'); whale('whale_old', '長滿藤壺的老鯨魚 Old whale', 'old'); whale('whale_garden', '背上長草的鯨魚 Whale with a garden', 'garden')

def crane(id, far, note):
    m = M(id, 6, note); P, Q = 'white_concrete', 'white_wool'
    for s in S:
        f = m.j('wing'+'LR'[s < 0], (s*.02, .1, 0), 'z', swing=s*26, rest=s*8, every=24)
        m.kite(P, (s*.5, .1, -.04), (1.63, .024, .72), (0, s*11.3, 0), on=f)
    if far: m.kite(Q, (0, .16, 0), (.18, .04, 2), (-6, 0, 90)); return
    m.kite(Q, (0, .02, 0), (.54, .024, .92), (0, 0, 90)); m.kite(P, (0, .4, .52), (1.15, .036, .235), (39, 0, 90)); m.kite(P, (0, .4, -.56), (1.15, .036, .2), (-51, 0, 90)); m.kite(Q, (0, .76, .98), (.1, .04, .44), (24, 0, 90))
crane('crane', 0, '紙鶴 Paper crane'); crane('crane_far', 1, '遠處的紙鶴 Paper crane, fewer pieces')
m = M('crane_still', note='停在地上的紙鶴 Paper crane at rest'); P = 'white_concrete'
for s in S: m.kite(P, (s*.3, .42, -.02), (1, .02, .5), (0, s*8, s*38))
m.kite('white_wool', (0, .22, 0), (.4, .02, .7), (0, 0, 90)); m.kite(P, (0, .5, .36), (.8, .03, .17), (39, 0, 90)); m.kite(P, (0, .5, -.38), (.8, .03, .15), (-51, 0, 90)); m.kite('white_wool', (0, .76, .68), (.08, .03, .32), (24, 0, 90))

m = M('ray', 10, '魟魚 Manta ray')
m.kite('gray_concrete', (0, 0, 0), (3, .5, 4.6)); m.kite('calcite', (0, -.22, .2), (2.2, .2, 3.6)); m.box('gray_concrete', (0, 0, -4), (.12, .1, 4.4))
for s in S:
    f = m.j('wing'+'LR'[s < 0], (s*.5, 0, 0), 'z', swing=s*20, rest=s*3, every=80); g = m.j('tip'+'LR'[s < 0], (s*2.6, 0, -.2), 'z', swing=s*16, every=80, phase=-.12, on=f)
    m.kite('gray_concrete', (s*1.7, 0, -.1), (4, .26, 3), (0, s*10, 0), on=f); m.kite('gray_terracotta', (s*3.4, 0, -.7), (2.6, .14, 1.4), (0, s*24, 0), on=g); m.box('gray_concrete', (s*.55, -.05, 2.1), (.2, .16, .9), (0, -s*14, 0))

m = M('turtle', 20, '背著小島的烏龜 Turtle carrying an island')
m.box('green_terracotta', (0, 0, 0), (7, 1.8, 8.4)); m.box('brown_terracotta', (0, 1.2, 0), (6, 1.2, 7.2)); m.box('smooth_sandstone', (0, -1, 0), (6, .5, 7.4)); m.box('grass_block', (0, 2.2, 0), (4.8, 1, 5.8)); m.box('grass_block', (.6, 2.9, -.7), (3, .7, 3.4))
m.box('spruce_planks', (-.9, 3.7, 1.1), (1.7, 1.4, 1.6))
for s in S: m.box('dark_oak_planks', (-.9+s*.5, 4.75, 1.1), (1.35, .16, 2), (0, 0, -s*40))
m.box('ochre_froglight', (-.9, 3.7, 1.92), (.4, .5, .06), glow=True); m.box('spruce_log', (1.2, 4.3, -1), (.4, 2.4, .4)); m.box('spruce_leaves', (1.2, 5.2, -1), (2.2, 1, 2.2)); m.box('spruce_leaves', (1.2, 6, -1), (1.3, 1, 1.3))
h = m.j('head', (0, .2, 4.2), 'x', swing=5, every=160); m.box('green_terracotta', (0, .4, 5.4), (1.7, 1.5, 2.6), on=h)
for s in S:
    m.box('black_concrete', (s*.86, .7, 6.1), (.06, .3, .3), on=h)
    f = m.j('front'+'LR'[s < 0], (s*3.2, -.4, 2.6), 'z', swing=s*20, rest=-s*8, every=110); m.kite('green_terracotta', (s*5.2, -.4, 1.9), (5, .4, 2), (0, s*24, 0), on=f)
    f = m.j('back'+'LR'[s < 0], (s*2.8, -.4, -3.4), 'z', swing=s*12, every=110, phase=.4); m.kite('green_terracotta', (s*3.8, -.4, -4.2), (2.8, .35, 1.5), (0, s*38, 0), on=f)

m = M('dragon_head', 10, '雲龍的頭 Cloud dragon, head'); A = 'light_gray_concrete_powder'; B = 'white_wool'
m.box(A, (0, 0, .2), (1.5, 1.2, 1.9)); m.box(A, (0, -.15, 1.6), (1, .7, 1.4)); m.box(B, (0, -.6, 1.3), (.8, .2, 1.6), (8, 0, 0)); m.box(B, (0, .2, -.9), (2.1, 1.9, .7))
for s in S:
    m.box('bone_block', (s*.5, 1, -.5), (.16, .16, 1.5), (28, 0, 0)); m.box('ochre_froglight', (s*.76, .2, .7), (.05, .16, .26), glow=True)
    f = m.j('whisker'+'LR'[s < 0], (s*.5, -.1, 2.1), 'y', swing=16, rest=s*20, every=60); m.box(B, (s*.6, -.1, .9), (.06, .06, 2.6), on=f)
m = M('dragon_body', 20, '雲龍的身體 Cloud dragon, body'); m.box(A, (0, 0, 0), (1.25, 1.25, 2.7)); m.box(B, (0, -.55, 0), (.9, .3, 2.6)); m.kite(B, (0, .95, 0), (1, .14, 1.6), (0, 0, 90))
m = M('dragon_legs', 20, '雲龍有腳的一節 Cloud dragon, legs'); m.box(A, (0, 0, 0), (1.25, 1.25, 2.7)); m.kite(B, (0, .95, 0), (1, .14, 1.6), (0, 0, 90))
for s in S: m.box(A, (s*.85, -.7, -.4), (.4, .4, 1.4), (24, 0, 0))
m = M('dragon_tail', 20, '雲龍的尾巴 Cloud dragon, tail'); m.box(A, (0, 0, .4), (.8, .8, 2)); m.kite(B, (0, 0, -1.4), (1.6, .2, 3.4), (0, 0, 90))

m = M('airship', 20, '飛船 Airship', sail=['white_wool', 'light_gray_wool', 'brown_wool'], hull=['spruce_planks', 'oak_planks', 'dark_oak_planks'])
m.box('$hull', (0, 0, 0), (3, 1.2, 8)); m.box('$hull', (0, -.8, 0), (1.8, .7, 6.4)); m.box('$hull', (0, .2, 4.6), (1.9, .9, 1.6)); m.box('$hull', (0, 1.1, -3.4), (2.9, 1.3, 1.8)); m.box('stripped_spruce_log', (0, .7, 5.9), (.16, .16, 2.4), (-14, 0, 0))
for s in S:
    m.box('dark_oak_planks', (s*1.5, .75, .6), (.12, .3, 6.4)); m.box('stripped_spruce_log', (s*1.2, 2.6, 1.8), (.1, 4.2, .1)); m.box('stripped_spruce_log', (s*1.2, 2.6, -2.2), (.1, 4.2, .1)); m.box('ochre_froglight', (s*.7, 1.2, -4.32), (.4, .4, .06), glow=True)
m.box('$sail', (0, 6, -.2), (4.2, 3.4, 9)); m.box('$sail', (0, 6, -.2), (3.2, 4.2, 7.4)); m.box('$sail', (0, 6, -.2), (2.6, 2.4, 11.2)); m.box('brown_terracotta', (0, 6, 1.9), (4.34, 3.54, .3)); m.box('brown_terracotta', (0, 6, -2.4), (4.34, 3.54, .3))
f = m.j('prop', (0, .1, -4.3), 'z', swing=80, every=60); m.box('oak_planks', (0, .1, -4.4), (2.2, .26, .1), on=f); m.box('lantern', (0, 1.2, 4.6), (.8, .8, .8), glow=True)

for id, cs, note in (('balloon', ['red_terracotta', 'yellow_terracotta', 'green_terracotta', 'cyan_terracotta', 'brown_wool'], '熱氣球 Hot air balloon'), ('balloon_patched', ['light_gray_wool', 'brown_terracotta'], '補過很多次的熱氣球 Patched balloon')):
    m = M(id, 20, note, main=cs, trim=['white_terracotta', 'light_gray_terracotta', 'bone_block'])
    m.box('$main', (0, 7.4, 0), (4.4, 2.6, 4.4)); m.box('$trim', (0, 7.4, 0), (4.8, 1.3, 3.2)); m.box('$trim', (0, 7.4, 0), (3.2, 1.3, 4.8)); m.box('$main', (0, 9, 0), (3, .8, 3)); m.box('$main', (0, 5.6, 0), (3.2, 1.2, 3.2)); m.box('$trim', (0, 4.7, 0), (1.9, .8, 1.9))
    if 'patched' in id: m.box('red_terracotta', (1.2, 7.9, 2.21), (1, .8, .06), (0, 0, 14)); m.box('yellow_terracotta', (-2.21, 6.9, .7), (.06, .8, 1), (10, 0, 0))
    m.box('stripped_oak_wood', (0, .5, 0), (1.6, 1, 1.6)); m.box('dark_oak_planks', (0, 1.02, 0), (1.7, .12, 1.7))
    for a in S:
        for b in S: m.box('stripped_oak_wood', (a*.74, 2.7, b*.74), (.06, 3.5, .06))
    m.box('ochre_froglight', (0, 3.6, 0), (.35, .35, .35), glow=True); m.box('packed_mud', (.3, 1.8, .1), (.42, .42, .42)); m.box('brown_terracotta', (.3, 1.3, .1), (.5, .6, .36))
    f = m.j('wave', (.55, 1.5, .1), 'z', swing=26, rest=140, every=60); m.box('brown_terracotta', (.55, 1.2, .1), (.16, .6, .16), on=f)
m = M('sky_lantern', 20, '天燈 Sky lantern', paper=['ochre_froglight', 'ochre_froglight', 'pearlescent_froglight']); m.box('$paper', (0, .45, 0), (.56, .7, .56), glow=True); m.box('white_terracotta', (0, .85, 0), (.48, .12, .48)); m.box('stripped_oak_wood', (0, .06, 0), (.6, .06, .6))
m = M('kite', 8, '風箏 Kite', cloth=['red_terracotta', 'yellow_terracotta', 'cyan_terracotta', 'white_terracotta']); m.kite('$cloth', (0, 0, 0), (1.6, .05, 2.2), (-24, 0, 0)); m.box('stripped_oak_wood', (0, .05, 0), (.05, .05, 2.1), (-24, 0, 0)); m.box('stripped_oak_wood', (0, .05, 0), (1.5, .05, .05), (-24, 0, 0))
p = None
for i in range(4): q = m.j(f't{i}', (0, -.45-i*.1, -1-i*.6), 'y', swing=24, every=36, phase=-.16*i, on=p); m.kite('white_wool' if i % 2 else '$cloth', (0, -.45-i*.1, -1.3-i*.6), (.3, .04, .6), on=q); p = q

def lawn(id, wood, note):
    m = M(id, 10, note); f = m.j('sway', (0, .5, 0), 'x', swing=9, every=70); g = m.j('roll', (0, .5, 0), 'z', swing=8, every=94, on=f)
    m.box(wood, (0, .5, 0), (.9, .12, .9), on=g); m.box(wood, (0, 1.1, -.4), (.9, 1.1, .1), on=g)
    for a in S:
        for b in S: m.box('stripped_spruce_wood', (a*.38, .22, b*.38), (.1, .48, .1), on=g)
lawn('chair_fly', 'spruce_planks', '飛行中的椅子 Chair in flight')
m = M('chair', note='放著的椅子 Chair'); m.box('spruce_planks', (0, .5, 0), (.9, .12, .9)); m.box('spruce_planks', (0, 1.1, -.4), (.9, 1.1, .1))
for a in S:
    for b in S: m.box('stripped_spruce_wood', (a*.38, .22, b*.38), (.1, .48, .1))
m = M('bed_fly', 20, '有人在睡覺的床 Bed with somebody asleep', wool=['brown_wool', 'cyan_terracotta', 'green_terracotta']); f = m.j('rock', (0, 0, 0), 'z', swing=5, every=120); g = m.j('snore', (0, .5, .2), 'x', swing=2.5, every=60, on=f)
m.box('spruce_planks', (0, .2, 0), (1.3, .3, 2.4), on=f); m.box('white_wool', (0, .45, 0), (1.2, .24, 2.3), on=f); m.box('$wool', (0, .7, .45), (1.14, .36, 1.4), on=g); m.box('white_concrete', (0, .66, -.86), (.9, .2, .5), on=f); m.box('packed_mud', (0, .86, -.72), (.44, .4, .44), on=f); m.box('spruce_planks', (0, .7, -1.18), (1.3, .9, .1), on=f); m.kite('white_wool', (0, 1.1, -1), (.4, .3, .7), (30, 0, 0), on=f)
m = M('umbrella', 10, '雨傘 Umbrella', cloth=['red_terracotta', 'black_wool', 'cyan_terracotta', 'yellow_terracotta']); f = m.j('sway', (0, 1, 0), 'z', swing=16, every=60); g = m.j('nod', (0, 1, 0), 'x', swing=12, rest=8, every=80, on=f)
m.box('$cloth', (0, 1.5, 0), (1, .1, 1), on=g)
for a in range(4):
    t = math.radians(a*90); m.box('$cloth', (math.sin(t)*.7, 1.38, math.cos(t)*.7), (.98, .06, .56), (24, a*90, 0), on=g)
m.box('stripped_oak_wood', (0, .9, 0), (.06, 1.2, .06), on=g); m.box('stripped_oak_wood', (0, .32, .1), (.06, .06, .26), on=g)
m = M('shirt', 6, '衣服 Shirt', cloth=['white_wool', 'light_blue_terracotta', 'brown_wool', 'red_terracotta']); f = m.j('flap', (0, .6, 0), 'x', swing=34, every=26); m.box('$cloth', (0, .3, 0), (.7, .8, .08), on=f)
for s in S: q = m.j('arm'+'LR'[s < 0], (s*.34, .6, 0), 'z', swing=s*30, rest=s*20, every=18, on=f); m.box('$cloth', (s*.62, .56, 0), (.56, .24, .07), on=q)
m = M('sock', 6, '襪子 Sock', cloth=['white_wool', 'red_terracotta', 'gray_wool']); f = m.j('flap', (0, .3, 0), 'x', swing=50, every=20); m.box('$cloth', (0, .2, 0), (.2, .5, .2), on=f); m.box('$cloth', (0, 0, .14), (.2, .18, .34), on=f)
m = M('hat', 6, '帽子 Hat', felt=['brown_wool', 'black_wool', 'yellow_terracotta']); f = m.j('tumble', (0, .15, 0), 'x', swing=70, every=30); m.box('$felt', (0, .05, 0), (.9, .07, .9), on=f); m.box('$felt', (0, .25, 0), (.48, .36, .48), on=f); m.box('red_terracotta', (0, .14, 0), (.5, .08, .5), on=f)
m = M('paper_plane', 10, '紙飛機 Paper plane')
for s in S: m.kite('white_concrete', (s*.2, .06, 0), (.62, .02, 1.3), (0, 0, s*18))
m.kite('white_wool', (0, -.05, 0), (.3, .02, 1.2), (0, 0, 90))
m = M('jelly', 14, '水母 Jellyfish', bell=['pearlescent_froglight', 'light_blue_stained_glass', 'pink_stained_glass'])
m.box('$bell', (0, .6, 0), (1.2, .5, 1.2), glow=True); m.box('$bell', (0, .92, 0), (.8, .3, .8), glow=True)
for i in range(5):
    t = i*1.257; q = m.j(f'arm{i}', (math.sin(t)*.36, .4, math.cos(t)*.36), 'x' if i % 2 else 'z', swing=16, every=60, phase=i*.2); m.box('white_stained_glass', (math.sin(t)*.36, -.4, math.cos(t)*.36), (.08, 1.6, .08), on=q)
def fish(id, a, b, note, **c):
    m = M(id, 6, note, **c); f = m.j('tail', (0, 0, -.28), 'y', swing=28, every=16); m.box(a, (0, 0, .05), (.2, .4, .75)); m.box(b, (0, -.12, .1), (.21, .14, .6)); m.kite(a, (0, 0, -.52), (.5, .05, .5), (0, 0, 90), on=f)
fish('fish', '$scale', 'white_terracotta', '魚 Fish', scale=['light_gray_terracotta', 'cyan_terracotta', 'light_blue_terracotta']); fish('koi', '$scale', 'white_concrete', '錦鯉 Koi', scale=['orange_terracotta', 'white_terracotta', 'red_terracotta'])
m = M('broken_boat', 20, '雲裡的小船 Rowing boat in the sky', wood=['oak_planks', 'spruce_planks']); f = m.j('rock', (0, 0, 0), 'z', swing=4, every=90)
m.box('$wood', (0, .1, 0), (1.3, .15, 2.8), on=f)
for s in S:
    m.box('$wood', (s*.68, .4, 0), (.1, .6, 2.8), on=f); q = m.j('oar'+'LR'[s < 0], (s*.7, .7, 0), 'y', swing=26, every=60, on=f); m.box('stripped_oak_wood', (s*1.6, .5, 0), (1.9, .07, .1), (0, 0, -s*14), on=q)
for z in S: m.box('$wood', (0, .4, z*1.4), (1.3, .6, .1), on=f)
m.box('brown_terracotta', (0, .8, -.3), (.5, .7, .36), on=f); m.box('packed_mud', (0, 1.36, -.3), (.42, .42, .42), on=f); m.box('yellow_terracotta', (0, 1.6, -.3), (.9, .08, .9), on=f)

# ---------- 人 ----------
def person(id, note, extra=None, legs=20, beat=10, hat=None, arms=True, cloth=CLOTH, k=1):
    m = M(id, beat, note, skin=SKIN, cloth=cloth, cape=['gray_wool', 'brown_wool', 'green_terracotta', 'black_wool', 'light_gray_wool'], pants=['brown_terracotta', 'gray_terracotta', 'black_terracotta'])
    for s in S:
        q = m.j('leg'+'LR'[s < 0], (s*.12, .74, 0), 'x', swing=s*26, every=20); m.box('$pants', (s*.12, .37, 0), (.22, .74, .22), on=q)
    b = m.j('bob', (0, .74, 0), 'x', swing=1.5, rest=3, every=20)
    m.box('$cloth', (0, 1.08, 0), (.52, .74, .3), on=b); m.box('$skin', (0, 1.66, .02), (.42, .44, .42), on=b); m.box('$skin', (0, 1.6, .27), (.1, .18, .1), on=b)
    if arms: m.box('$cloth', (0, 1.14, .2), (.62, .2, .24), (-20, 0, 0), on=b)
    if hat == 'hood': m.box('$cape', (0, 1.72, -.04), (.5, .46, .46), on=b); m.box('$cape', (0, 1.06, -.12), (.62, .84, .26), on=b)
    if hat == 'straw': m.box('hay_block', (0, 1.9, .02), (.92, .07, .92), on=b); m.box('hay_block', (0, 2, .02), (.46, .18, .46), on=b)
    if hat == 'hair': m.box('$cape', (0, 1.88, -.03), (.46, .12, .48), on=b); m.box('$cape', (0, 1.7, -.17), (.46, .4, .12), on=b)
    if hat == 'cap': m.box('red_terracotta', (0, 1.92, .02), (.46, .14, .46), on=b); m.box('red_terracotta', (0, 1.88, .3), (.34, .05, .2), on=b)
    if extra: extra(m, b)
    return m
def lamp(m, b): q = m.j('lamp', (.3, 1.2, .34), 'x', swing=12, every=20, on=b); m.box('stripped_oak_wood', (.3, 1.2, .5), (.05, .05, .7), on=b); m.box('lantern', (.3, .92, .8), (.62, .62, .62), on=q, glow=True)
person('walker_lamp', '提燈趕路的人 Traveller with a lantern', lamp, hat='hood')
def pack(m, b): m.box('brown_terracotta', (0, 1.16, -.34), (.5, .66, .36), on=b); m.box('$cape', (0, 1.58, -.34), (.66, .22, .24), on=b)
person('walker_pack', '背包客 Traveller with a pack', pack, hat='straw'); person('walker', '路人 Passer-by', hat='hair')
person('child', '小孩 Child', hat='cap')
def wardrobe(m, b): m.box('spruce_planks', (0, 2.9, 0), (1.3, 1.9, .8), (0, 0, 3), on=b); m.box('dark_oak_planks', (0, 2.9, .41), (.05, 1.7, .03), (0, 0, 3), on=b); [m.box('gold_block', (s*.12, 2.9, .43), (.06, .12, .04), on=b) for s in S]
person('mover_wardrobe', '扛衣櫃的人 Carrying a wardrobe', wardrobe, hat='hair')
def chairs(m, b): m.box('oak_planks', (0, 2.2, 0), (.8, .1, .8), (0, 0, 6), on=b); [m.box('stripped_oak_wood', (x*.34, 2.5, z*.34), (.08, .55, .08), (0, 0, 6), on=b) for x in S for z in S]
person('mover_table', '頂著桌子的人 Table on the head', chairs, hat=None)
def pot(m, b): m.box('flower_pot', (0, 1.42, .55), (.9, .9, .9), on=b); m.box('azalea', (0, 1.85, .55), (.7, .7, .7), on=b)
person('mover_plant', '抱盆栽的人 Hugging a pot plant', pot, hat='straw')
def door(m, b): m.box('oak_door[half=lower]', (-.5, .75, -.3), (1, 1, 1), on=b); m.box('oak_door[half=upper]', (-.5, 1.75, -.3), (1, 1, 1), on=b)
person('door_man', '背著一扇門的人 Carrying a door', door, hat='hair')
def ladder(m, b): m.box('stripped_oak_wood', (.34, 1.5, -.9), (.06, .1, 4), on=b); m.box('stripped_oak_wood', (.34, 1.85, -.9), (.06, .1, 4), on=b); [m.box('stripped_oak_wood', (.34, 1.67, -2.6+i*.7), (.05, .3, .07), on=b) for i in range(6)]
person('ladder_man', '扛梯子的人 Carrying a ladder', ladder, hat='straw')
def rod(m, b): m.box('stripped_oak_wood', (.3, 2, -.3), (.05, .05, 2.8), (-32, 0, 0), on=b); m.box('barrel', (-.4, .9, .1), (.34, .4, .34), on=b)
person('fisher', '釣魚的人 Angler', rod, hat='straw')
def mail(m, b): m.box('brown_terracotta', (.34, .84, .04), (.2, .4, .46), on=b); m.box('white_concrete', (.34, 1.08, .06), (.05, .16, .3), (12, 0, 0), on=b); m.box('blue_terracotta', (0, 1.92, .02), (.48, .16, .48), on=b)
q = person('postman', '郵差 Postman', mail)
def wood(m, b): [m.box('oak_log', (x, 1.3+y, -.36), (.16, .16, .8), (0, 90, 0), on=b) for x, y in ((-.0, -.2), (0, 0), (0, .2), (0, .4))]
person('woodcutter', '背柴的人 Carrying firewood', wood, hat='cap')
def broom(m, b): m.box('hay_block', (0, 1.2, .9), (.3, .3, .5), on=b); m.box('stripped_oak_wood', (0, 1.2, .3), (.06, .06, 1.4), on=b)
person('sweeper', '拿掃把追東西的人 Chasing with a broom', broom, hat='hair')
def tuba(m, b): m.box('gold_block', (0, 1.4, .5), (.5, .5, .5), on=b); m.box('gold_block', (0, 1.85, .62), (.7, .3, .5), (30, 0, 0), on=b)
person('musician', '吹喇叭的人 Playing a horn', tuba, hat='cap', cloth=['red_terracotta', 'blue_terracotta'])
def drum(m, b): m.box('barrel', (0, 1.1, .5), (.7, .5, .6), on=b)
person('drummer', '打鼓的人 Drummer', drum, hat='cap', cloth=['red_terracotta', 'blue_terracotta'])
m = person('bearer', '抬轎的人 Litter bearer', None, hat='cap', cloth=['red_terracotta'])
m = M('litter', 10, '坐在轎子上的鴨子 Duck on a litter'); f = m.j('sway', (0, 1.5, 0), 'z', swing=3, every=40)
m.box('red_wool', (0, 1.5, 0), (1.1, .16, 1.1), on=f); m.box('gold_block', (0, 1.42, 0), (1.2, .06, 1.2), on=f); [m.box('stripped_oak_wood', (s*.5, 1.4, 0), (.08, .08, 4.4), on=f) for s in S]
m.box('brown_terracotta', (0, 1.78, 0), (.46, .38, .74), on=f); m.box('white_terracotta', (0, 1.98, .24), (.3, .09, .3), on=f); m.box('green_terracotta', (0, 2.18, .27), (.28, .36, .28), on=f); m.box('yellow_terracotta', (0, 2.14, .5), (.2, .08, .22), on=f); [m.box('black_concrete', (s*.142, 2.25, .34), (.012, .05, .05), on=f) for s in S]; m.box('white_terracotta', (0, 1.84, -.42), (.22, .12, .16), on=f); m.box('gold_block', (0, 2.4, .27), (.32, .09, .32), on=f); [m.box('gold_block', (x*.12, 2.48, .27+z*.12), (.07, .1, .07), on=f) for x in S for z in S]
m = M('scarecrow', 10, '下班的稻草人 Scarecrow going home'); f = m.j('hop', (0, 0, 0), 'z', swing=9, every=20)
m.box('stripped_oak_wood', (0, .8, 0), (.12, 1.7, .12), on=f); m.box('stripped_oak_wood', (0, 1.25, 0), (1.5, .1, .1), on=f); m.box('brown_wool', (0, 1.15, 0), (.6, .7, .3), on=f); m.box('carved_pumpkin[facing=south]', (0, 1.8, 0), (.5, .5, .5), on=f); m.box('hay_block', (0, 2.08, 0), (.8, .07, .8), on=f); m.box('hay_block', (0, 2.18, 0), (.4, .16, .4), on=f); m.box('spruce_planks', (.72, .95, 0), (.12, .34, .44), on=f)
m = M('snowman', 10, '自己走路的雪人 Snowman on the move'); f = m.j('hop', (0, 0, 0), 'z', swing=7, every=20); m.box('snow_block', (0, .42, 0), (.86, .8, .86), on=f); m.box('snow_block', (0, 1.08, 0), (.66, .6, .66), on=f); m.box('snow_block', (0, 1.58, 0), (.5, .46, .5), on=f); m.box('orange_terracotta', (0, 1.56, .36), (.09, .09, .3), on=f); [m.box('coal_block', (s*.12, 1.66, .25), (.07, .07, .03), on=f) for s in S]; [m.box('stripped_oak_wood', (s*.55, 1.2, 0), (.6, .05, .05), (0, 0, s*28), on=f) for s in S]; m.box('red_terracotta', (0, 1.34, 0), (.6, .12, .6), on=f)

# ---------- 走路的動物 ----------
def beast(id, note, body, leg, size, legs, col, head, beat=10, every=24, extra=None, stride=24, **c):
    m = M(id, beat, note, **c); w, h, l = size
    for s in S:
        for z in S:
            q = m.j('leg'+'LR'[s < 0]+'FB'[z < 0], (s*w*.32, legs, z*l*.34), 'x', swing=s*z*stride, every=every); m.box(leg, (s*w*.32, legs/2, z*l*.34), (w*.24, legs, w*.24), on=q)
    m.box(body, (0, legs+h/2, 0), (w, h, l)); n = m.j('neck', (0, legs+h*.8, l*.45), 'x', swing=4, every=every); head(m, n)
    if extra: extra(m)
def lh(m, n): m.box('$fur', (0, 1.6, .72), (.4, 1, .32), on=n); m.box('$fur', (0, 2, .9), (.34, .34, .56), on=n); [m.box('$fur', (s*.12, 2.3, .74), (.1, .24, .1), on=n) for s in S]
def lp(m): m.box('$rug', (0, 1.52, -.05), (.84, .1, .8)); [m.box('brown_wool', (s*.52, 1.2, -.15), (.26, .5, .6)) for s in S]
beast('llama_pack', '馱貨的羊駝 Pack llama', '$fur', '$fur', (.72, .66, 1.2), .8, None, lh, extra=lp, fur=['white_terracotta', 'brown_terracotta', 'light_gray_terracotta', 'smooth_sandstone'], rug=['red_terracotta', 'cyan_terracotta', 'green_terracotta'])
def sh(m, n): m.box('$face', (0, .98, .72), (.36, .36, .42), on=n)
beast('sheep', '羊 Sheep', '$wool', '$face', (.76, .66, 1.05), .5, None, sh, wool=['white_wool', 'white_wool', 'light_gray_wool', 'brown_wool'], face=['packed_mud', 'white_terracotta'])
def dh(m, n): m.box('$fur', (0, .74, .5), (.28, .28, .3), on=n); m.box('$fur', (0, .68, .7), (.14, .14, .2), on=n); [m.box('$fur', (s*.1, .92, .46), (.08, .12, .05), on=n) for s in S]
def dt(m): q = m.j('wag', (0, .62, -.4), 'y', swing=36, every=12); m.box('$fur', (0, .74, -.54), (.09, .09, .36), (34, 0, 0), on=q)
beast('dog', '狗 Dog', '$fur', '$fur', (.32, .32, .8), .34, None, dh, beat=6, every=12, extra=dt, fur=['brown_terracotta', 'light_gray_terracotta', 'smooth_sandstone', 'black_terracotta'])
def duck(id, a, note, k=1, chick=False):
    m = M(id, 10, note); q = m.j('waddle', (0, 0, 0), 'z', swing=8, every=20); m.box(a, (0, .2*k, 0), (.26*k, .22*k, .42*k), on=q); m.box(a if chick else 'green_terracotta', (0, .42*k, .18*k), (.17*k, .22*k, .17*k), on=q); m.box('orange_terracotta', (0, .4*k, .31*k), (.12*k, .05*k, .12*k), on=q)
    for s in S: m.box('orange_terracotta', (s*.07*k, .05*k, 0), (.03*k, .1*k, .03*k), on=q); m.box('orange_terracotta', (s*.07*k, .012*k, .04*k), (.08*k, .024*k, .12*k), on=q)
    if not chick: m.box('white_terracotta', (0, .3*k, .15*k), (.2*k, .05*k, .2*k), on=q); m.box('white_terracotta', (0, .28*k, -.24*k), (.14*k, .08*k, .1*k), on=q)
duck('duck', 'brown_terracotta', '鴨子 Duck', 1.2); duck('duckling', 'yellow_terracotta', '小鴨 Duckling', .62, True)
m = M('snail', 20, '很大的蝸牛 Very large snail'); f = m.j('stretch', (0, .2, .6), 'x', swing=8, every=80); m.box('smooth_sandstone', (0, .2, 0), (.8, .36, 3)); m.box('smooth_sandstone', (0, .6, 1.3), (.6, .7, .6), on=f)
for s in S: m.box('smooth_sandstone', (s*.18, 1.2, 1.5), (.08, .6, .08), (14, 0, -s*12), on=f); m.box('black_concrete', (s*.25, 1.5, 1.58), (.14, .14, .14), on=f)
m.box('brown_terracotta', (0, 1.2, -.35), (1, 1.7, 1.7)); m.box('brown_terracotta', (0, 1.2, -.35), (1.2, 1.2, 1.2)); m.box('packed_mud', (0, 1.25, -.35), (1.3, .6, .6)); m.box('spruce_door[half=lower,facing=south]', (0, .95, .06), (.7, .8, .9)); m.box('ochre_froglight', (0, 1.75, .5), (.26, .26, .06), glow=True)
m = M('chicken_fly', 6, '會飛的雞 Chicken in flight'); m.box('white_wool', (0, 0, 0), (.44, .44, .62)); m.box('white_wool', (0, .36, .34), (.24, .4, .2)); m.box('orange_terracotta', (0, .38, .5), (.2, .1, .14)); m.box('red_terracotta', (0, .26, .48), (.1, .12, .08))
for s in S: q = m.j('wing'+'LR'[s < 0], (s*.2, .1, 0), 'z', swing=s*40, rest=s*10, every=12); m.box('white_wool', (s*.5, .1, 0), (.6, .08, .44), on=q)
def flier(id, body, wing, note, span=.5, every=10, tail=None, beat=4, belly=None, neck=0):
    m = M(id, beat, note, **(body if isinstance(body, dict) else {})); b = '$body' if isinstance(body, dict) else body
    m.box(b, (0, 0, 0), (span*.34, span*.3, span*.8)); m.box(b, (0, span*(.16+neck*.3), span*(.5+neck*.4)), (span*.28, span*.26, span*.28)); m.box('orange_terracotta' if belly else 'black_terracotta', (0, span*(.13+neck*.3), span*(.7+neck*.4)), (span*.1, span*.08, span*.2)); m.box(b, (0, 0, -span*.6), (span*.24, span*.06, span*.5))
    if belly: m.box(belly, (0, -span*.13, .02), (span*.3, span*.1, span*.6))
    for s in S: q = m.j('wing'+'LR'[s < 0], (s*span*.1, span*.08, 0), 'z', swing=s*46, rest=s*6, every=every); m.kite(wing if wing != b else b, (s*span*.62, span*.08, -span*.08), (span*1.3, span*.05, span*.6), (0, s*12, 0), on=q)
def sitter(id, main, note, span=.5, belly=None, beak='orange_terracotta', legs=.06, head=None, **c):
    m = M(id, 10, note, **c); m.box(main, (0, legs+span*.3, 0), (span*.44, span*.46, span*.74), (-16, 0, 0)); m.box(head or main, (0, legs+span*.72, span*.26), (span*.38, span*.34, span*.36)); m.box(beak, (0, legs+span*.68, span*.5), (span*.1, span*.09, span*.18)); m.box(main, (0, legs+span*.2, -span*.55), (span*.26, span*.07, span*.5), (18, 0, 0))
    if belly: m.box(belly, (0, legs+span*.26, span*.12), (span*.38, span*.36, span*.56), (-16, 0, 0))
    m.box('black_terracotta', (0, legs/2, 0), (span*.2, max(.03, legs), .03))
SP = dict(body=['brown_terracotta', 'packed_mud', 'light_gray_terracotta'])
sitter('sparrow', '$body', '麻雀 Sparrow', .36, 'smooth_sandstone', **SP); flier('sparrow_fly', SP, 'brown_terracotta', '飛走的麻雀 Sparrow in flight', .36, 8, belly='smooth_sandstone')
sitter('bluebird', 'light_blue_concrete_powder', '藍色小鳥 Bluebird', .36, 'orange_terracotta', 'black_terracotta'); flier('bluebird_fly', 'light_blue_concrete_powder', 'light_blue_concrete_powder', '飛走的藍色小鳥 Bluebird in flight', .36, 8, belly='orange_terracotta')
sitter('crow', 'black_terracotta', '烏鴉 Crow', .6, None, 'black_concrete'); flier('crow_fly', 'black_terracotta', 'black_terracotta', '飛走的烏鴉 Crow in flight', .6, 12)
sitter('gull', 'white_wool', '海鷗 Gull', .62, None, 'yellow_terracotta', .16); flier('gull_fly', 'white_wool', 'light_gray_wool', '飛走的海鷗 Gull in flight', .7, 18, belly='white_wool')
flier('goose', dict(body=['light_gray_terracotta', 'packed_mud', 'gray_terracotta']), 'gray_terracotta', '雁 Goose', 1.1, 16, beat=4, belly='white_terracotta', neck=1)
m = M('owl', 20, '貓頭鷹 Owl'); f = m.j('turn', (0, .5, 0), 'y', swing=70, every=160); m.box('brown_terracotta', (0, .28, 0), (.42, .5, .36)); m.box('smooth_sandstone', (0, .26, .1), (.32, .38, .2)); m.box('brown_terracotta', (0, .66, 0), (.44, .32, .38), on=f); m.box('smooth_sandstone', (0, .66, .14), (.36, .24, .14), on=f); [m.box('ochre_froglight', (s*.09, .69, .22), (.1, .1, .02), on=f, glow=True) for s in S]; [m.box('brown_terracotta', (s*.16, .86, 0), (.08, .12, .08), on=f) for s in S]; m.box('black_terracotta', (0, .6, .23), (.05, .08, .05), on=f)
flier('owl_fly', 'brown_terracotta', 'brown_terracotta', '飛走的貓頭鷹 Owl in flight', .8, 22)
m = M('heron', 20, '白鷺 Heron'); f = m.j('neck', (0, .95, .2), 'x', swing=10, every=120); m.box('white_wool', (0, .9, -.05), (.24, .26, .62), (-12, 0, 0)); m.box('white_wool', (0, 1.2, .26), (.1, .6, .1), (14, 0, 0), on=f); m.box('white_wool', (0, 1.5, .4), (.13, .13, .22), on=f); m.box('yellow_terracotta', (0, 1.48, .62), (.05, .05, .3), on=f); [m.box('black_terracotta', (s*.07, .4, 0), (.04, .8, .04)) for s in S]
flier('heron_fly', 'white_wool', 'white_wool', '飛走的白鷺 Heron in flight', 1, 24, neck=.6)
m = M('squirrel', 10, '松鼠 Squirrel'); f = m.j('tail', (0, .1, -.18), 'x', swing=10, every=30); m.box('brown_terracotta', (0, .15, 0), (.17, .2, .32), (-20, 0, 0)); m.box('brown_terracotta', (0, .34, .15), (.16, .15, .18)); [m.box('brown_terracotta', (s*.06, .45, .12), (.04, .08, .03)) for s in S]; m.box('orange_terracotta', (0, .32, -.24), (.15, .44, .13), (14, 0, 0), on=f); m.box('orange_terracotta', (0, .54, -.32), (.14, .16, .2), on=f); m.box('spruce_planks', (0, .2, .24), (.08, .08, .08))
m = M('hedgehog', 20, '刺蝟 Hedgehog'); m.box('brown_terracotta', (0, .13, -.03), (.28, .22, .36)); m.box('gray_terracotta', (0, .18, -.05), (.32, .2, .3)); m.box('smooth_sandstone', (0, .09, .19), (.16, .13, .14)); m.box('black_concrete', (0, .1, .27), (.04, .04, .04)); m.kite('red_poplar_leaves' if 0 else 'red_terracotta', (.03, .3, -.05), (.2, .02, .26), (0, 30, 8))
m = M('crab', 6, '螃蟹 Crab'); m.box('red_terracotta', (0, .13, 0), (.36, .14, .26)); [m.box('black_concrete', (s*.08, .25, .1), (.04, .1, .04)) for s in S]
for s in S: q = m.j('claw'+'LR'[s < 0], (s*.2, .14, .1), 'x', swing=26, rest=-20, every=30, phase=.25*s); m.box('red_terracotta', (s*.26, .16, .24), (.12, .1, .2), on=q); m.box('orange_terracotta', (s*.24, .05, -.02), (.16, .06, .22))
m = M('frog', 20, '青蛙 Frog', skin=['green_terracotta', 'lime_terracotta', 'brown_terracotta']); f = m.j('puff', (0, .1, .1), 'x', swing=7, every=30); m.box('$skin', (0, .12, 0), (.26, .16, .3), on=f); [m.box('$skin', (s*.09, .23, .08), (.08, .08, .08), on=f) for s in S]; [m.box('$skin', (s*.16, .05, -.08), (.1, .1, .2)) for s in S]
m = M('mouse', 10, '田鼠 Field mouse'); m.box('light_gray_terracotta', (0, .08, 0), (.12, .11, .2)); m.box('light_gray_terracotta', (0, .1, .13), (.09, .09, .1)); [m.box('pink_terracotta', (s*.05, .16, .11), (.06, .06, .02)) for s in S]; m.box('pink_terracotta', (0, .05, -.2), (.02, .02, .22))
m = M('fox', 10, '狐狸 Fox'); f = m.j('tail', (0, .4, -.36), 'y', swing=20, every=50); m.box('orange_terracotta', (0, .42, 0), (.3, .28, .7)); m.box('orange_terracotta', (0, .56, .44), (.34, .28, .26)); m.box('white_terracotta', (0, .48, .62), (.14, .12, .16)); [m.box('black_terracotta', (s*.12, .75, .4), (.09, .12, .05)) for s in S]; m.box('orange_terracotta', (0, .4, -.6), (.2, .2, .5), on=f); m.box('white_terracotta', (0, .4, -.9), (.18, .18, .14), on=f); [m.box('black_terracotta', (a*.1, .14, b*.24), (.09, .28, .09)) for a in S for b in S]
def bug(id, wings, main, k, note, every=8, double=False, **c):
    m = M(id, 4, note, **c); m.box(main, (0, 0, 0), (.04*k, .04*k, (.44 if double else .2)*k))
    for s in S:
        q = m.j('wing'+'LR'[s < 0], (0, .01, 0), 'z', swing=s*(22 if double else 52), rest=s*(0 if double else 24), every=every)
        if double: m.kite(wings, (s*.2*k, .02, .1*k), (.4*k, .008, .11*k), (0, s*6, 0), on=q); m.kite(wings, (s*.19*k, .02, -.03*k), (.36*k, .008, .12*k), (0, -s*8, 0), on=q)
        else: m.kite(wings, (s*.12*k, .01, .02*k), (.26*k, .012, .26*k), (0, s*30, 0), on=q)
bug('butterfly', '$wing', 'black_terracotta', 1, '蝴蝶 Butterfly', wing=['white_terracotta', 'yellow_terracotta', 'light_blue_terracotta', 'orange_terracotta', 'magenta_terracotta']); bug('moth', '$wing', 'brown_terracotta', .9, '飛蛾 Moth', wing=['light_gray_terracotta', 'packed_mud', 'white_terracotta']); bug('dragonfly', 'light_blue_stained_glass', '$body', 1.1, '蜻蜓 Dragonfly', 4, True, body=['cyan_terracotta', 'red_terracotta', 'green_terracotta'])

# ---------- 放著的 ----------
m = M('meteorite', note='涼掉的隕石 Cold meteorite'); m.box('blackstone', (0, .3, 0), (1.3, 1, 1.2), (12, 20, 8)); m.box('basalt', (.2, .5, .1), (.9, .8, .9), (30, 50, 10)); m.box('magma_block', (-.1, .32, .3), (.7, .6, .7), (12, 34, 8)); [m.box('coarse_dirt', (math.sin(i*1.05)*1.2, .06, math.cos(i*1.05)*1.2), (.8, .3, .5), (18, i*60, 0)) for i in range(6)]
m = M('snowman_still', note='沒有人堆的雪人 Snowman nobody built'); O['snowman_still'].parts = [p.split('; on ')[0] for p in O['snowman'].parts]
m = M('picnic', note='剛走的野餐 Picnic, just left', cloth=['red_terracotta', 'yellow_terracotta', 'cyan_terracotta']); m.box('$cloth', (0, .02, 0), (2.4, .03, 1.9)); m.box('white_terracotta', (0, .025, 0), (.4, .032, 1.9)); m.box('white_terracotta', (0, .027, 0), (2.4, .032, .4)); m.box('stripped_oak_wood', (.7, .2, .5), (.6, .34, .4), (0, 20, 0)); m.box('item:bread', (-.4, .07, .2), (.5, .5, .5), (90, 30, 0)); m.box('item:apple', (.1, .07, -.4), (.4, .4, .4), (90, 0, 0)); m.box('flower_pot', (-.7, .2, -.5), (.6, .4, .6)); m.box('item:book', (.5, .07, -.4), (.5, .5, .5), (90, -40, 0))
m = M('campfire_cold', note='剛熄的營火 Fire, just out'); m.box('campfire[lit=false]', (0, .5, 0), (1, 1, 1)); m.box('stripped_spruce_log[axis=x]', (0, .22, -1.4), (1.8, .44, .44)); m.box('stripped_spruce_log[axis=x]', (-1.5, .22, .3), (1.6, .44, .44), (0, 74, 0)); m.box('flower_pot', (.7, .2, -1), (.4, .4, .4)); m.box('item:stick', (.5, .05, .8), (.6, .6, .6), (90, 40, 0))
m = M('bucket_chair', note='釣到一半的位子 Fishing spot, half used'); m.box('spruce_planks', (0, .36, 0), (.6, .08, .5)); [m.box('stripped_spruce_wood', (a*.24, .17, b*.18), (.07, .34, .07)) for a in S for b in S]; m.box('cauldron', (.8, .24, .2), (.5, .48, .5)); m.box('item:fishing_rod', (-.5, .35, .2), (1, 1, 1), (0, 30, 20)); m.box('item:cod', (.8, .5, .2), (.4, .4, .4), (0, 40, 30))
m = M('laundry', 10, '曬到一半的衣服 Half-hung washing', a=['white_wool', 'light_blue_terracotta'], b=['red_terracotta', 'brown_wool'], c=['light_gray_wool', 'yellow_terracotta'])
for x in S: m.box('stripped_oak_wood', (x*1.6, .95, 0), (.1, 1.9, .1))
m.box('white_wool', (0, 1.8, 0), (3.2, .03, .03))
for i, (x, c, w, h) in enumerate(((-1, '$a', .6, .8), (-.2, '$b', .5, .7), (.55, '$c', .2, .5), (.85, '$c', .2, .5))): q = m.j(f's{i}', (x, 1.8, 0), 'x', swing=9, every=60, phase=i*.2); m.box(c, (x, 1.8-h/2, 0), (w, h, .06), on=q)
m.box('barrel', (1.3, .2, .6), (.5, .4, .5))
m = M('lost_shoe', note='一隻鞋 One shoe'); m.box('brown_terracotta', (0, .1, 0), (.2, .16, .44)); m.box('brown_terracotta', (0, .26, -.13), (.2, .24, .18)); m.box('black_terracotta', (0, .02, 0), (.22, .04, .46))
m = M('sign_post', note='走錯路的路牌 Signpost'); m.box('stripped_spruce_log', (0, 1, 0), (.18, 2, .18)); m.box('oak_planks', (.3, 1.7, .1), (1.2, .32, .08), (0, 16, 0)); m.box('oak_planks', (-.3, 1.3, .1), (1.2, .32, .08), (0, -34, 0))
m = M('oasis', 20, '海市蜃樓 Mirage'); m.box('light_blue_stained_glass', (0, .06, 0), (6, .1, 4.6)); m.box('light_blue_stained_glass', (.6, .05, .4), (4.4, .1, 6))
for i, (x, z, h) in enumerate(((-2.6, -1.6, 4), (2.4, -2.2, 5), (3, 1.6, 3.4))):
    m.box('jungle_log', (x, h/2, z), (.4, h, .4), (3, 0, 4))
    for a in range(4): m.kite('jungle_leaves', (x+math.sin(a*1.57)*.9, h, z+math.cos(a*1.57)*.9), (.8, .12, 2.2), (18, a*90, 0))
m.box('white_terracotta', (.4, .7, -3), (1.8, 1.3, 1.4)); m.box('red_terracotta', (.4, 1.42, -3), (2.1, .14, 1.7))
m = M('door_alone', note='一扇門 A door'); m.box('oak_door[half=lower]', (0, .5, 0), (1, 1, 1)); m.box('oak_door[half=upper]', (0, 1.5, 0), (1, 1, 1)); [m.box('stripped_oak_wood', (0 if 0 else -.42, 1.02, s*.56), (.24, 2.1, .12)) for s in S]; m.box('stripped_oak_wood', (-.42, 2.1, 0), (.24, .14, 1.24)); m.box('brown_wool', (-.95, .03, 0), (.6, .05, .9))
m = M('ship_far', 20, '霧裡的船 Ship in the mist', sail=['white_wool', 'light_gray_wool']); f = m.j('roll', (0, 0, 0), 'z', swing=2.5, every=140); m.box('dark_oak_planks', (0, .7, 0), (3, 1.7, 9.4), on=f); m.box('dark_oak_planks', (0, 1.4, 5.2), (1.8, 1.2, 1.8), on=f); m.box('spruce_planks', (0, 2.1, -3.8), (3.1, 1.4, 2), on=f)
for z, h in ((2, 8), (-1.6, 9.4)): m.box('spruce_log', (0, h/2+1, z), (.26, h, .26), on=f); m.box('$sail', (0, h*.62+1, z+.25), (4.6, h*.42, .12), on=f); m.box('$sail', (0, h*.92+.8, z+.2), (3.2, h*.18, .1), on=f)
m.box('lantern', (0, 3.4, -4.9), (.9, .9, .9), on=f, glow=True)
m = M('sleigh', 10, '雪橇 Sleigh'); f = m.j('rock', (0, 0, 0), 'x', swing=3, every=60); m.box('red_terracotta', (0, .6, 0), (1.3, .7, 2.2), on=f); m.box('red_terracotta', (0, 1.1, -1), (1.3, .9, .2), on=f); [m.box('stripped_spruce_wood', (s*.55, .06, .1), (.1, .1, 3), on=f) for s in S]; m.box('brown_wool', (0, 1.3, -.5), (1, .9, .8), on=f); m.box('green_terracotta', (.2, 1.8, -.4), (.4, .4, .4), (0, 20, 0), on=f); m.box('green_terracotta', (0, 1.3, .4), (.5, .7, .4), on=f); m.box('packed_mud', (0, 1.86, .4), (.42, .42, .42), on=f); m.box('green_terracotta', (0, 2.12, .4), (.46, .14, .46), on=f); m.box('lantern', (.5, 1.2, 1.1), (.7, .7, .7), on=f, glow=True)
def rh(m, n): m.box('brown_terracotta', (0, 1.6, .9), (.28, .7, .3), on=n); m.box('brown_terracotta', (0, 1.95, 1.1), (.3, .3, .6), on=n); [m.box('stripped_oak_wood', (s*.22, 2.4, .9), (.06, .7, .06), (0, 0, -s*24), on=n) for s in S]
beast('reindeer', '馴鹿 Reindeer', 'brown_terracotta', 'brown_terracotta', (.6, .6, 1.3), .9, None, rh, beat=6, every=20)

# ---------- 聲音的來源：走過去真的看得到 ----------
def folk(m, sit=True, hat='hair', arm=(-40, -40), move=(0, 0), every=30, lean=4, k='', ph=.5):
    """坐著或站著做事的人，兩手各自會動。回傳 (身體, 左手, 右手)"""
    h = .13 if sit == 'floor' else .5 if sit else .74
    for s in S:
        if sit == 'floor': m.box('$pants', (s*.17, .12, .36), (.22, .22, .72), (0, s*14, 0))
        elif sit: m.box('$pants', (s*.13, h, .24), (.22, .22, .56)); m.box('$pants', (s*.13, .25, .44), (.2, .5, .2))
        else: m.box('$pants', (s*.13, .37, 0), (.22, .74, .22))
    b = m.j('body'+k, (0, h, 0), 'x', swing=2, rest=lean, every=max(40, every*2)); m.box('$cloth', (0, h+.36, 0), (.52, .74, .3), on=b)
    n = m.j('neck'+k, (0, h+.74, 0), 'y', swing=10, every=170, on=b); m.box('$skin', (0, h+.95, .02), (.42, .44, .42), on=n); m.box('$skin', (0, h+.89, .27), (.1, .18, .1), on=n)
    top = h+1.17
    if hat == 'hair': m.box('$cape', (0, top, -.03), (.46, .12, .48), on=n); m.box('$cape', (0, top-.18, -.17), (.46, .4, .12), on=n)
    if hat == 'straw': m.box('hay_block', (0, top+.02, .02), (.92, .07, .92), on=n); m.box('hay_block', (0, top+.12, .02), (.46, .18, .46), on=n)
    if hat == 'cap': m.box('red_terracotta', (0, top+.04, .02), (.46, .14, .46), on=n); m.box('red_terracotta', (0, top, .3), (.34, .05, .2), on=n)
    if hat == 'hood': m.box('$cape', (0, top-.14, -.04), (.5, .46, .46), on=n); m.box('$cape', (0, h+.34, -.12), (.62, .8, .26), on=b)
    a = []
    for i, s in enumerate((-1, 1)): j = m.j('arm'+'RL'[i]+k, (s*.34, h+.64, 0), 'x', swing=move[i], rest=arm[i], every=every, phase=ph*i, on=b); m.box('$cloth', (s*.34, h+.46, 0), (.17, .42, .18), on=j); m.box('$skin', (s*.34, h+.2, 0), (.15, .12, .16), on=j); a.append(j)
    return b, a[1], a[0]
def F(id, note, beat=10): return M(id, beat, note, skin=SKIN, cloth=CLOTH, cape=['gray_wool', 'brown_wool', 'green_terracotta', 'black_wool', 'light_gray_wool'], pants=['brown_terracotta', 'gray_terracotta', 'black_terracotta'])
m = F('pianist', '彈琴的人 Playing a piano', 6); folk(m, arm=(-68, -68), move=(9, 9), every=14, lean=9)
m.box('spruce_planks', (0, .42, 0), (.8, .1, .5)); [m.box('stripped_spruce_wood', (a*.32, .18, b*.18), (.07, .4, .07)) for a in S for b in S]
m.box('dark_oak_planks', (0, .9, 1.12), (1.9, .16, .7)); m.box('dark_oak_planks', (0, .95, 1.42), (1.9, 1.5, .34)); m.box('white_concrete', (0, .99, .92), (1.6, .05, .28)); [m.box('black_concrete', (-.7+i*.2, 1.03, 1), (.08, .04, .15)) for i in range(8) if i not in (2, 6)]; [m.box('dark_oak_planks', (s*.86, .42, .9), (.12, .84, .12)) for s in S]; m.box('white_terracotta', (0, 1.42, 1.23), (.5, .36, .03), (-10, 0, 0)); m.box('lantern', (.7, 1.95, 1.42), (.6, .6, .6), glow=True)
m = F('flutist', '吹笛子的人 Playing a flute'); b, l, r_ = folk(m, hat='straw', arm=(-112, -104), move=(3, 3), every=24, lean=3); m.box('stripped_oak_wood', (.24, 1.4, .36), (.9, .06, .06), (0, 12, 0), on=b); m.box('andesite', (0, .22, -.05), (.95, .44, .8), (0, 14, 0)); m.box('mossy_cobblestone', (.45, .14, -.2), (.5, .3, .5), (0, 40, 0))
m = M('music_box', 20, '音樂盒 Music box'); m.box('stripped_spruce_log', (0, .28, 0), (.7, .56, .7), (0, 18, 0)); m.box('dark_oak_planks', (0, .68, 0), (.46, .24, .36)); m.box('gold_block', (0, .69, .18), (.1, .08, .02)); m.box('dark_oak_planks', (0, .94, -.2), (.46, .34, .04), (-14, 0, 0)); q = m.j('spin', (0, .8, 0), 'y', swing=170, every=160); m.box('white_wool', (0, .87, 0), (.1, .14, .1), on=q); m.box('white_terracotta', (0, .99, 0), (.08, .08, .08), on=q); m.box('pink_terracotta', (.09, .92, 0), (.14, .03, .03), on=q); m.box('pink_terracotta', (0, .83, 0), (.2, .04, .2), on=q)
m = F('ringer', '敲鐘的人 Ringing a bell'); b, l, r_ = folk(m, sit=False, hat='hood', arm=(-150, -135), move=(20, 20), every=46, ph=0, lean=0)
[m.box('stripped_spruce_log', (s*.95, 1.5, .75), (.2, 3, .2)) for s in S]; m.box('stripped_spruce_log', (0, 2.95, .75), (2.4, .2, .2)); [m.box('spruce_planks', (0, 3.25, .75+s*.34), (2.7, .1, .86), (s*32, 0, 0)) for s in S]
q = m.j('bell', (0, 2.85, .75), 'x', swing=20, every=46); m.box('gold_block', (0, 2.45, .75), (.46, .5, .46), on=q); m.box('gold_block', (0, 2.2, .75), (.64, .12, .64), on=q); m.box('stripped_oak_wood', (0, 2.05, .75), (.1, .2, .1), on=q); m.box('white_wool', (0, 1.75, .6), (.04, .7, .04), (10, 0, 0), on=q)
m = F('chopper', '劈柴的人 Chopping wood', 6); b, l, r_ = folk(m, sit=False, hat='cap', arm=(-95, -95), move=(58, 58), every=22, ph=0, lean=12); m.box('stripped_oak_wood', (0, .62, .1), (.06, .06, .9), on=l); m.box('iron_block', (0, .56, .56), (.07, .34, .2), on=l)
m.box('oak_log', (0, .3, 1.15), (.7, .6, .7)); m.box('oak_log', (.05, .82, 1.15), (.26, .44, .26)); [m.box('oak_log[axis=x]', (1.4, .14+y*.26, .6+z*.27+(y % 2)*.13), (.9, .25, .25)) for y, n in ((0, 3), (1, 2), (2, 1)) for z in range(n)]; [m.box('stripped_oak_wood', (x, .07, z), (.5, .12, .16), (0, t, 0)) for x, z, t in ((-.6, 1, 30), (-.8, 1.4, 80), (.5, 1.7, -20))]
m = F('smith', '打鐵的人 Blacksmith', 6); b, l, r_ = folk(m, sit=False, hat='hair', arm=(-80, -52), move=(44, 3), every=12, ph=0, lean=8); m.box('brown_terracotta', (0, .86, .17), (.44, .9, .05), on=b); m.box('stripped_oak_wood', (-.34, .92, .14), (.06, .06, .5), on=r_); m.box('iron_block', (-.34, .92, .42), (.16, .28, .16), on=r_)
m.box('anvil[facing=east]', (0, .5, .95), (1, 1, 1)); m.box('magma_block', (-.05, 1.04, .95), (.5, .07, .12), glow=True); m.box('blast_furnace[lit=true,facing=south]', (1.4, .5, .3), (1, 1, 1), glow=True); m.box('cauldron', (-1.3, .4, .7), (.8, .8, .8)); m.box('light_blue_terracotta', (-1.3, .66, .7), (.6, .04, .6))
for id, hat, arm, mv, note in (('sit_laugh', 'hair', (-40, -120), (6, 26), '坐著大笑的人 Sitting and laughing'), ('sit_drink', 'straw', (-88, -30), (22, 3), '坐著喝東西的人 Sitting with a cup'), ('sit_warm', 'hood', (-70, -70), (4, 4), '坐著烤火的人 Warming hands')):
    m = F(id, note); b, l, r_ = folk(m, hat=hat, arm=arm, move=mv, every=26); m.box('stripped_spruce_log[axis=x]', (0, .2, -.05), (1.1, .42, .46))
    if id == 'sit_drink': m.box('flower_pot', (-.34, .62, .12), (.34, .34, .34), on=r_)
m = M('fire_pot', note='煮著東西的營火 Fire with a pot'); m.box('campfire[lit=true]', (0, .5, 0), (1, 1, 1), glow=True); [m.box('stripped_oak_wood', (math.sin(t)*.42, .85, math.cos(t)*.42), (.06, 1.8, .06), (-26*math.cos(t), 0, 26*math.sin(t))) for t in (.3, 2.4, 4.5)]; m.box('cauldron', (0, 1, 0), (.5, .44, .5))
m = M('rooster', 10, '公雞 Rooster'); q = m.j('neck', (0, 1.4, .12), 'x', swing=14, rest=-10, every=60); m.box('brown_terracotta', (0, 1.34, 0), (.34, .34, .5)); m.box('orange_terracotta', (0, 1.6, .22), (.2, .4, .2), on=q); m.box('red_terracotta', (0, 1.86, .22), (.05, .14, .22), on=q); m.box('red_terracotta', (0, 1.58, .34), (.08, .12, .05), on=q); m.box('yellow_terracotta', (0, 1.7, .36), (.08, .07, .12), on=q); [m.box('green_terracotta', (0, 1.55+i*.05, -.3-i*.07), (.06, .42, .14), (-28-i*18, 0, 0)) for i in range(3)]; [m.box('yellow_terracotta', (s*.08, 1.08, 0), (.04, .18, .04)) for s in S]
m = M('woodpecker', 4, '啄木鳥 Woodpecker'); q = m.j('peck', (0, 1.58, .34), 'x', swing=16, rest=-4, every=8); m.box('black_concrete', (0, 1.68, .42), (.15, .36, .16), (-14, 0, 0), on=q); m.box('white_concrete', (0, 1.66, .36), (.12, .26, .1), (-14, 0, 0), on=q); m.box('black_concrete', (0, 1.94, .46), (.14, .13, .16), on=q); m.box('red_terracotta', (0, 2.03, .47), (.1, .08, .16), on=q); m.box('gray_concrete', (0, 1.94, .34), (.03, .03, .14), on=q)
m = M('wolf_howl', 20, '嚎叫的狼 Howling wolf', fur=['light_gray_terracotta', 'light_gray_wool', 'gray_wool']); [m.box('$fur', (s*.14, .85, .28), (.13, .62, .13)) for s in S]; m.box('$fur', (0, .92, -.12), (.4, .42, .8), (-34, 0, 0)); m.box('$fur', (0, .68, -.4), (.42, .3, .42)); q = m.j('howl', (0, 1.25, .26), 'x', swing=9, rest=-46, every=100); m.box('$fur', (0, 1.36, .32), (.34, .34, .32), on=q); m.box('$fur', (0, 1.32, .58), (.16, .16, .26), on=q); m.box('black_concrete', (0, 1.37, .72), (.07, .07, .04), on=q); [m.box('$fur', (s*.11, 1.58, .24), (.09, .14, .06), on=q) for s in S]; m.box('$fur', (0, .66, -.76), (.14, .14, .46), (18, 0, 0))
m = M('cricket', 6, '蟋蟀 Cricket'); m.box('brown_terracotta', (0, .06, 0), (.07, .06, .16)); m.box('black_terracotta', (0, .07, .1), (.06, .05, .05)); [m.box('brown_terracotta', (s*.05, .08, -.03), (.02, .02, .14), (32, 0, 0)) for s in S]; [m.box('black_terracotta', (s*.02, .11, .17), (.008, .008, .12), (-30, s*16, 0)) for s in S]
m = M('bush_person', 20, '草叢裡的人 Somebody in a bush', skin=SKIN); m.box('azalea_leaves', (0, .5, 0), (1.6, 1, 1.4), (0, 14, 0)); m.box('azalea_leaves', (.5, .4, .2), (1.1, .8, 1.1), (0, 40, 0)); m.box('oak_leaves[persistent=true]', (-.5, .4, -.1), (1.1, .8, 1.2), (0, -24, 0)); q = m.j('peek', (0, .8, 0), 'y', swing=26, every=120); m.box('$skin', (0, 1.12, .1), (.42, .44, .42), on=q); m.box('$skin', (0, 1.08, .36), (.12, .2, .12), on=q); m.box('red_terracotta', (0, 1.04, .43), (.1, .08, .03), on=q); m.box('azalea_leaves', (0, 1.42, .06), (.6, .26, .6), (0, 30, 0), on=q)
m = M('rocket_stand', note='煙火架 Firework stand'); m.box('oak_planks', (0, .2, 0), (1.5, .12, .5)); [m.box('red_terracotta' if i % 2 else 'yellow_terracotta', (-.55+i*.37, .55, 0), (.18, .6, .18), (0, 0, (i-1.5)*-7)) for i in range(4)]; [m.box('stripped_oak_wood', (s*.6, .08, 0), (.1, .16, .5)) for s in S]; m.box('barrel', (1.2, .35, -.2), (.7, .7, .7)); [m.box('item:firework_rocket', (1.2+x, .85, -.2), (.5, .5, .5), (0, x*200, 0)) for x in (-.12, .14)]
m = F('cheerer', '舉手歡呼的人 Cheering'); folk(m, sit=False, hat='cap', arm=(-160, -160), move=(16, 16), every=24, lean=-4)

# ---------- 風和天空 ----------
def bit(id, note, b, w, l, beat=6, **c): m = M(id, beat, note, **c); f = m.j('roll', (0, 0, 0), 'x', swing=150, every=34); g = m.j('tip', (0, 0, 0), 'z', swing=70, every=46, phase=.3, on=f); m.kite(b, (0, 0, 0), (w, .02, l), on=g)
bit('leaf', '被風吹走的葉子 Leaf', '$leaf', .16, .3, leaf=['yellow_terracotta', 'orange_terracotta', 'brown_terracotta', 'green_terracotta', 'lime_terracotta'])
bit('petal', '花瓣 Petal', '$petal', .13, .18, petal=['pink_concrete_powder', 'white_wool', 'pink_wool'])
m = M('fluff', 10, '蒲公英的絮 Dandelion fluff'); f = m.j('nod', (0, .1, 0), 'x', swing=24, every=60); m.box('brown_terracotta', (0, 0, 0), (.02, .05, .02), on=f); m.box('white_wool', (0, .08, 0), (.012, .12, .012), on=f); [m.kite('white_wool', (0, .15, 0), (.16, .008, .035), (0, a, 0), on=f) for a in (0, 60, 120)]
m = M('tumbleweed', 6, '風滾草 Tumbleweed'); f = m.j('roll', (0, .36, 0), 'x', swing=170, every=50); [m.box('dead_bush', (0, .36, 0), (.9, .9, .9), t, on=f) for t in ((0, 0, 0), (90, 30, 0), (0, 40, 90))]

# ---------- 地獄 ----------
ASH = ['gray_wool', 'gray_terracotta', 'cyan_terracotta']
m = M('lava_serpent_head', 20, '岩漿大蛇的頭 Lava serpent, head'); j = m.j('jaw', (0, -.3, .3), 'x', swing=7, rest=9, every=90)
m.box('blackstone', (0, .1, .1), (2, 1.3, 2.2)); m.box('blackstone', (0, .02, 1.7), (1.5, .9, 1.7)); m.box('basalt', (0, .02, 2.7), (1.05, .62, .7)); m.box('blackstone', (0, -.62, 1.2), (1.35, .36, 2.5), on=j); m.box('magma_block', (0, -.38, 1.1), (1.2, .16, 2.3), on=j, glow=True); m.box('basalt', (0, .84, -.1), (1.1, .34, 1.9), (6, 0, 0))
for s in S:
    m.box('shroomlight', (s*.98, .28, .85), (.1, .2, .42), (0, s*10, 0), glow=True); m.box('basalt', (s*.95, .5, .8), (.3, .2, .9), (0, s*10, -s*14))
    m.kite('basalt', (s*.75, 1.15, -1.3), (.5, .3, 2.4), (24, s*14, 0)); m.kite('blackstone', (s*1.3, .1, -1.1), (.4, .3, 1.8), (0, s*26, 0))
def seg(id, k, note, tail=False):
    m = M(id, 20, note); m.box('blackstone', (0, 0, 0), (1.9*k, 1.5*k, 3.2)); m.box('basalt', (0, .62*k, 0), (1.3*k, .6*k, 3)); m.box('magma_block', (0, -.1*k, 0), (2*k, .22*k, 2.5), glow=True); m.kite('basalt', (0, 1.25*k, -.2), (1.5*k, .2, 2.1), (-16, 0, 90))
    for s in S: m.box('basalt', (s*.86*k, .3*k, .5), (.36*k, .55*k, 1.3), (0, -s*7, 0))
seg('lava_serpent_body', 1.1, '岩漿大蛇的身體 Lava serpent, body'); seg('lava_serpent_thin', .74, '岩漿大蛇細的一節 Lava serpent, thinner')
m = M('lava_serpent_tail', 20, '岩漿大蛇的尾巴 Lava serpent, tail'); m.box('blackstone', (0, 0, .5), (.85, .7, 2.4)); m.box('basalt', (0, 0, -1), (.5, .45, 1.6)); m.kite('basalt', (0, .1, -2.2), (2, .16, 2.6), (0, 0, 90)); m.box('magma_block', (0, 0, .5), (.92, .12, 1.8), glow=True)
m = F('lava_ferry', '岩漿上的渡船人 Ferryman on the lava', 10); m.colors['cloth'] = ASH; m.colors['cape'] = ['black_wool', 'gray_wool']
b, l, r_ = folk(m, sit=False, hat='hood', arm=(-86, -64), move=(14, 14), every=60, ph=0, lean=6)
m.box('blackstone', (0, -.12, .9), (1.7, .28, 4)); [m.box('polished_basalt[axis=z]', (s*.86, .16, .9), (.2, .42, 4.2)) for s in S]; m.box('blackstone', (0, .1, 3.2), (1.15, .5, .8), (-16, 0, 0)); m.box('polished_basalt', (0, .9, 3.45), (.16, 1.9, .16), (12, 0, 0)); m.box('polished_basalt', (0, 1.75, 3.3), (.12, .12, .7)); m.box('soul_lantern', (0, 1.42, 3.06), (.7, .7, .7), glow=True)
m.box('basalt', (0, .1, -1.2), (1.3, .5, .5), (14, 0, 0)); q = m.j('pole', (.42, 1.2, .5), 'x', swing=10, rest=-16, every=60); m.box('polished_basalt', (.42, .75, .5), (.09, 3.6, .09), on=q); m.box('barrel', (-.3, .3, 2.1), (.6, .6, .6), (0, 20, 0)); m.box('brown_wool', (.35, .22, 2.2), (.6, .4, .5), (0, -14, 0))
def soul(m, b): q = m.j('lamp', (.3, 1.2, .34), 'x', swing=12, every=20, on=b); m.box('polished_basalt', (.3, 1.2, .5), (.05, .05, .7), on=b); m.box('soul_lantern', (.3, .92, .8), (.62, .62, .62), on=q, glow=True)
for id, ex, note in (('ash_walker_lamp', soul, '提著靈魂燈的灰衣人 Grey walker with a soul lantern'), ('ash_walker', None, '灰衣人 Grey walker')):
    m = person(id, note, ex, hat='hood', cloth=ASH); m.colors['cape'] = ['gray_wool', 'light_gray_wool', 'black_wool']; m.colors['pants'] = ['black_terracotta', 'gray_terracotta']
def sack(m, b):
    m.box('brown_wool', (0, 1.5, -.62), (.95, 1.05, .8), (10, 0, 0), on=b); m.box('brown_wool', (0, 1.4, -.62), (1.1, .7, .95), (10, 0, 0), on=b)
    [m.box('gold_block', (x, 2.02+y, -.72+z), (q, q, q), (t, t*2, 0), on=b) for x, y, z, q, t in ((-.22, .04, .1, .3, 20), (.18, .08, -.06, .34, 50), (.02, .02, .22, .22, 10), (-.05, .2, -.1, .22, 33))]; m.box('gold_block', (.5, 1.2, -.3), (.1, .3, .2), on=b)
person('gold_sneak', '背著一大袋金子的人 Carrying a sack of gold', sack, hat='hood')
def shroom(id, cap, stem, k, note):
    m = M(id, 10, note); b = m.j('sway', (0, .3*k, 0), 'z', swing=9, every=20)
    for s in S: q = m.j('leg'+'LR'[s < 0], (s*.17*k, .36*k, 0), 'x', swing=s*34, every=20); m.box(stem, (s*.17*k, .17*k, .03*k), (.2*k, .34*k, .28*k), on=q)
    m.box(stem, (0, .78*k, 0), (.56*k, .95*k, .56*k), on=b); m.box(cap, (0, 1.5*k, 0), (1.62*k, .5*k, 1.62*k), on=b); m.box(cap, (0, 1.42*k, 0), (1.9*k, .3*k, 1.3*k), on=b); m.box(cap, (0, 1.42*k, 0), (1.3*k, .3*k, 1.9*k), on=b); m.box(cap, (0, 1.86*k, 0), (1.05*k, .36*k, 1.05*k), on=b)
    [m.box('shroomlight', (x*k, y*k, z*k), (.26*k, .2*k, .26*k), on=b, glow=True) for x, y, z in ((.5, 1.7, .52), (-.6, 1.68, .3), (.1, 2, -.28))]; [m.box('shroomlight', (s*.14*k, .92*k, .285*k), (.09*k, .16*k, .03*k), on=b, glow=True) for s in S]
shroom('shroom_red', 'nether_wart_block', 'crimson_stem', .8, '會走路的緋紅蕈菇 Walking crimson fungus'); shroom('shroom_blue', 'warped_wart_block', 'warped_stem', .8, '會走路的扭曲蕈菇 Walking warped fungus')
sitter('cinder_bird', 'gray_concrete_powder', '灰燼鳥 Cinder bird', .5, 'magma_block', 'black_terracotta', .1); flier('cinder_bird_fly', 'gray_concrete_powder', 'black_concrete_powder', '飛走的灰燼鳥 Cinder bird in flight', .55, 10, belly='magma_block')
bug('ember_moth', '$wing', 'black_terracotta', 1.2, '餘燼蛾 Ember moth', wing=['shroomlight', 'orange_terracotta', 'yellow_terracotta', 'red_nether_bricks'])
m = M('basalt_crab', 6, '玄武岩螃蟹 Basalt crab'); m.box('basalt', (0, .2, 0), (.56, .2, .4)); m.box('blackstone', (0, .32, -.03), (.42, .14, .3)); m.box('magma_block', (0, .19, .02), (.58, .06, .4), glow=True); [m.box('shroomlight', (s*.11, .38, .17), (.06, .1, .06), glow=True) for s in S]
for s in S: q = m.j('claw'+'LR'[s < 0], (s*.3, .2, .15), 'x', swing=26, rest=-20, every=30, phase=.25*s); m.box('blackstone', (s*.4, .24, .36), (.2, .16, .3), on=q); [m.box('basalt', (s*.36, .08, z), (.22, .09, .08), (0, 0, -s*24)) for z in (-.14, 0, .14)]
fish('lava_fish', '$scale', 'shroomlight', '岩漿魚 Lava fish', scale=['red_nether_bricks', 'orange_terracotta', 'gilded_blackstone'])
m = F('bone_drummer', '敲骨頭鼓的人 Playing a bone drum', 6); m.colors['cloth'] = ASH; folk(m, hat='hood', arm=(-62, -62), move=(24, 24), every=20, lean=8); m.box('basalt', (0, .2, -.05), (1, .42, .7), (0, 12, 0))
m.box('crimson_stem', (0, .44, 1.02), (.92, .86, .92)); m.box('crimson_stem', (0, .44, 1.02), (.74, .86, 1.08)); m.box('smooth_sandstone', (0, .9, 1.02), (.98, .08, .98)); m.box('bone_block', (0, .74, 1.02), (1.04, .08, 1.04)); [m.box('bone_block', (s*.34, .92, .5), (.06, .06, .5), (24, 0, 0)) for s in S]
m.box('blackstone', (1.3, .16, .5), (.7, .32, .7), (0, 30, 0)); m.box('soul_lantern', (1.3, .62, .5), (.7, .7, .7), (0, 30, 0), glow=True)
m = F('horn_blower', '吹骨號角的人 Blowing a bone horn', 10); m.colors['cloth'] = ASH; b, l, r_ = folk(m, sit=False, hat='hood', arm=(-108, -100), move=(4, 4), every=60, lean=-6)
for i, (y, z, w, t) in enumerate(((1.62, .5, .16, -8), (1.66, .95, .24, -16), (1.84, 1.42, .34, -34), (2.16, 1.78, .46, -52))): m.box('bone_block[axis=z]', (0, y, z), (w, w, .58), (t, 0, 0), on=b)
m.box('black_concrete', (0, 2.36, 1.93), (.34, .34, .04), (-52, 0, 0), on=b); m.box('basalt', (0, 1.72, .98), (.28, .3, .08), (-16, 0, 0), on=b); [m.box('blackstone', (x, .12, z), (.6, .26, .5), (0, t, 0)) for x, z, t in ((-.8, .3, 20), (.7, -.4, 50))]
m = M('burnt_camp', note='燒剩的營地 A burnt camp'); m.box('soul_campfire[lit=false]', (0, .5, 0), (1, 1, 1)); m.box('cauldron', (.1, .75, 0), (.6, .5, .6), (0, 20, 12))
for i, (x, z, t, h) in enumerate(((-1.7, -1.1, 12, 1.7), (-1.6, 1, -8, 1), (1.6, -1.2, 16, .7))): m.box('stripped_dark_oak_wood', (x, h/2, z), (.12, h, .12), (t, 0, -t))
m.box('gray_wool', (-1.75, .62, -.1), (.06, .9, 1.8), (8, 0, 14)); m.box('black_wool', (-1.3, .05, .1), (1.2, .06, 1.7), (0, 8, 0)); m.box('coal_block', (.9, .05, -1), (.7, .1, .5), (0, 30, 0)); m.box('item:bread', (.9, .06, .9), (.45, .45, .45), (90, 20, 0)); m.box('barrel', (1.5, .3, .3), (.6, .6, .6), (0, 0, 84))
m = M('giant_ribs', note='半埋的大骨頭 Half-buried bones')
for i in range(6): m.box('bone_block[axis=z]', (math.sin(i*.5)*.2, .28+math.sin(i*.55)*.3, 4-i*1.65), (.85-.05*i, .7-.03*i, 1.35), (math.cos(i*.55)*8, i*3, 0))
def bone(m, p, q, w): dx, dy = q[0]-p[0], q[1]-p[1]; m.box('bone_block', ((p[0]+q[0])/2, (p[1]+q[1])/2, (p[2]+q[2])/2), (w, math.hypot(dx, dy)+w*.5, w), (0, 0, math.degrees(math.atan2(-dx, dy))))
for i, (z, k) in enumerate(((3.2, .92), (1.6, 1.06), (0, 1), (-1.6, .78))):
    for s in S:
        if (i, s) == (2, 1): bone(m, (.3, .4, z), (1.5*k, 1*k, z), .36); m.box('bone_block[axis=x]', (3, .14, z+.5), (1.7, .3, .32), (0, 24, 0)); continue
        bone(m, (s*.3, .4, z), (s*1.7*k, 1.1*k, z), .38); bone(m, (s*1.7*k, 1.1*k, z), (s*2*k, 2.5*k, z), .34); bone(m, (s*2*k, 2.5*k, z), (s*1.35*k, 3.5*k, z), .28); bone(m, (s*1.35*k, 3.5*k, z), (s*.5*k, 3.9*k, z), .2)
m.box('soul_soil', (0, .02, .6), (3.4, .24, 5.4), (0, 8, 0)); m.box('soul_sand', (-1.6, .02, 2.6), (1.6, .3, 1.5), (0, 30, 0))
m = M('ice_stand', note='賣冰水的攤子，沒有人 Iced drinks, nobody there'); [m.box('stripped_warped_stem', (a*.8, .45 if b > 0 else 1.05, b*.36), (.1, .9 if b > 0 else 2.1, .1)) for a in S for b in S]; m.box('warped_planks', (0, .92, 0), (1.9, .1, 1)); m.box('warped_planks', (0, .5, .4), (1.7, .5, .06))
for i in range(5): m.box('white_wool' if i % 2 else 'light_blue_terracotta', (-.8+i*.4, 2, 0), (.4, .06, 1.3), (22, 0, 0))
m.box('packed_ice', (-.45, 1.2, 0), (.5, .46, .5), (0, 16, 0)); m.box('packed_ice', (-.35, 1.52, .04), (.28, .22, .28), (0, 40, 0)); [m.box('light_blue_stained_glass', (x, 1.1, z), (.16, .26, .16)) for x, z in ((.25, .15), (.5, -.1), (.68, .2))]; m.box('red_terracotta', (.28, 1.28, .15), (.03, .3, .03), (0, 0, -14)); m.box('oak_planks', (.1, .5, .46), (.8, .3, .04), (0, 0, 4))
bit('cinder', '飄著的火星 Drifting cinder', '$c', .11, .16, c=['shroomlight', 'magma_block', 'gray_concrete_powder', 'black_concrete_powder', 'gray_concrete_powder'])

# ---------- 終界 ----------
m = M('void_ship', 20, '虛空上的帆船 Ship sailing the void'); f = m.j('roll', (0, 0, 0), 'z', swing=3, every=180)
for y, w, h, z in ((.4, 3.2, 1, 8.6), (-.45, 2.6, .9, 7.6), (-1.15, 1.5, .7, 6)): m.box('purpur_block', (0, y, -.2), (w, h, z), on=f)
m.box('purpur_block', (0, .75, 4.7), (2.1, 1.2, 1.8), on=f); m.box('purpur_pillar[axis=z]', (0, 1.5, 6.3), (.22, .22, 3), (-18, 0, 0), on=f); m.box('end_stone_bricks', (0, .98, .2), (2.9, .14, 7.6), on=f); m.box('purpur_block', (0, 1.75, -3.5), (3.1, 1.6, 2), on=f); m.box('end_stone_bricks', (0, 2.62, -3.5), (3.3, .16, 2.2), on=f)
for s in S: m.box('end_stone_bricks', (s*1.6, 1.15, .6), (.14, .4, 6.6), on=f); m.box('pearlescent_froglight', (s*.75, 1.85, -4.53), (.55, .6, .06), on=f, glow=True)
for k, (z, h) in enumerate(((2.1, 7.6), (-1.5, 9))):
    m.box('purpur_pillar', (0, h/2+1, z), (.28, h, .28), on=f); q = m.j(f'sail{k}', (0, h*.6+1, z), 'x', swing=3, rest=-3, every=130, phase=k*.2, on=f)
    m.box('$sail', (0, h*.52+1, z+.42), (5, h*.42, .1), on=q); m.box('$sail', (0, h*.5+1, z+.56), (3.6, h*.32, .1), on=q); m.box('$sail', (0, h*.86+1, z+.36), (3.3, h*.2, .1), on=q); m.box('purpur_pillar[axis=x]', (0, h*.74+1, z+.2), (5.4, .16, .16), on=f); m.box('end_rod', (0, h+1.4, z), (1, 1, 1), on=f, glow=True)
m.colors['sail'] = ['white_wool', 'light_gray_wool', 'magenta_terracotta']; m.box('soul_lantern', (0, 3.3, -4.4), (.9, .9, .9), on=f, glow=True)
m = F('void_angler', '坐在浮石上釣魚的人 Angler on a drifting rock', 20); b, l, r_ = folk(m, hat='straw', arm=(-60, -46), move=(5, 3), every=80, lean=6)
m.box('end_stone', (0, -.5, -.75), (4.2, 1, 3)); m.box('end_stone', (-.3, -.5, -.9), (3, 1, 4)); m.box('end_stone', (-.2, -1.4, -.9), (2.9, 1, 2.4)); m.box('end_stone', (-.35, -2.2, -1), (1.7, .9, 1.4)); m.box('end_stone', (-.45, -2.9, -1.05), (.8, .8, .7), (0, 24, 0)); m.box('end_stone', (1.3, .16, -1.6), (.9, .5, .8), (0, 30, 0))
m.box('stripped_oak_wood', (.36, 1.3, 1.15), (.05, .05, 2.4), (-26, 0, 0), on=b); m.box('white_wool', (.36, -1.1, 2.24), (.016, 5.8, .016)); m.box('red_terracotta', (.36, -4, 2.24), (.12, .16, .12))
m.box('purpur_pillar', (-1.35, .8, -1.7), (.24, 1.7, .24), (0, 0, 5)); m.box('purpur_pillar[axis=x]', (-1.75, 1.5, -1.7), (.8, .2, .2)); m.box('chorus_flower', (-1.42, 1.95, -1.7), (.75, .75, .75)); m.box('chorus_flower', (-2.15, 1.75, -1.7), (.55, .55, .55)); m.box('barrel', (.95, .26, .1), (.5, .5, .5)); m.box('lantern', (1.3, .72, -1.6), (.7, .7, .7), glow=True)
m = M('light_fish', 6, '發光的小魚 Fish of light'); f = m.j('tail', (0, 0, -.25), 'y', swing=30, every=14); m.kite('pearlescent_froglight', (0, 0, .1), (.22, .34, 1), glow=True); m.kite('$fin', (0, 0, -.5), (.44, .05, .5), (0, 0, 90), on=f, glow=True); m.colors['fin'] = ['magenta_stained_glass', 'purple_stained_glass', 'pearlescent_froglight']
def chorus(id, k, note):
    m = M(id, 14, note); b = m.j('sway', (0, .4*k, 0), 'z', swing=5, every=56)
    for i, (x, z) in enumerate(((.3, .3), (-.3, .3), (.3, -.3), (-.3, -.3))): q = m.j(f'leg{i}', (x*k*.6, .7*k, z*k*.6), 'x', swing=20 if i in (0, 3) else -20, every=28); m.box('purpur_pillar', (x*k*.95, .36*k, z*k*.95), (.17*k, .86*k, .17*k), (-z*75, 0, x*75), on=q)
    m.box('purpur_pillar', (0, 1.5*k, 0), (.42*k, 1.8*k, .42*k), on=b)
    for s, y, h, l in ((1, 2, .8, 1), (-1, 1.45, 1, .9)): m.box('purpur_pillar[axis=x]', (s*l*.5*k, y*k, 0), (l*k, .32*k, .32*k), on=b); m.box('purpur_pillar', (s*l*k, (y+h/2)*k, 0), (.32*k, h*k, .32*k), on=b); m.box('chorus_flower', (s*l*k, (y+h+.25)*k, 0), (.72*k, .72*k, .72*k), on=b)
    m.box('chorus_flower', (0, 2.7*k, 0), (.8*k, .8*k, .8*k), on=b); [m.box('black_concrete', (s*.11*k, 1.3*k, .22*k), (.07*k, .14*k, .02*k), on=b) for s in S]
chorus('chorus_walker', 1, '會走路的紫頌樹 Walking chorus tree'); chorus('chorus_small', .5, '小紫頌樹 Little chorus tree')
def survey(m, b): pack(m, b); m.box('stripped_birch_wood', (.36, 1.5, .1), (.07, 2.9, .07), (6, 0, 0), on=b); [m.box('red_terracotta', (.36, .5+i*.55, .0+i*.06), (.09, .24, .09), (6, 0, 0), on=b) for i in range(5)]; m.box('white_concrete', (-.1, 1.22, .46), (.62, .03, .46), (28, 0, 0), on=b)
person('surveyor', '量終界的人 Measuring the End', survey, hat='straw')
m = F('stargazer', '看星星的人 Stargazer', 10); b, l, r_ = folk(m, hat='cap', arm=(-96, -30), move=(3, 5), every=70, lean=-6); m.box('end_stone_bricks', (0, .2, -.08), (1, .42, .74))
q = m.j('scope', (.1, 1.5, .85), 'y', swing=12, every=300); m.box('waxed_cut_copper', (.1, 1.62, 1.05), (.2, .2, 1.1), (-32, 0, 0), on=q); m.box('waxed_copper_block', (.1, 2, 1.65), (.28, .28, .4), (-32, 0, 0), on=q); m.box('gold_block', (.1, 1.3, .55), (.13, .13, .24), (-32, 0, 0), on=q); m.box('light_blue_stained_glass', (.1, 2.11, 1.83), (.22, .22, .03), (-32, 0, 0), on=q)
[m.box('stripped_dark_oak_wood', (.1+math.sin(t)*.32, .74, .95+math.cos(t)*.32), (.06, 1.56, .06), (-24*math.cos(t), 0, 24*math.sin(t))) for t in (.4, 2.5, 4.6)]; m.box('white_concrete', (-.9, .03, .5), (.8, .03, .6), (0, 20, 0)); m.box('item:book', (-.95, .08, 0), (.5, .5, .5), (90, 30, 0)); m.box('music_box' if 0 else 'dark_oak_planks', (-.85, .16, 1.1), (.4, .3, .32), (0, -16, 0)); m.box('candle[lit=true,candles=3]', (.9, .5, .2), (1, 1, 1), glow=True)
m = M('wind_chime', 10, '沒有風的風鈴 Chimes with no wind'); [m.box('purpur_pillar', (s*1, 1.4, 0), (.18, 2.8, .18)) for s in S]; m.box('purpur_pillar[axis=x]', (0, 2.8, 0), (2.6, .2, .2)); [m.box('end_stone_bricks', (s*1, .12, 0), (.5, .26, .5)) for s in S]
for i, (x, h) in enumerate(((-.62, .9), (-.31, 1.2), (0, 1.5), (.31, 1.15), (.62, .8))): q = m.j(f'c{i}', (x, 2.72, 0), 'x', swing=13, every=64+i*7, phase=i*.17); m.box('white_wool', (x, 2.55, 0), (.02, .34, .02), on=q); m.box('amethyst_block', (x, 2.38-h/2, 0), (.13, h, .13), on=q)
m = M('stone_mite', 6, '石頭小蟲 Stone mite'); m.box('end_stone', (0, .13, -.03), (.28, .2, .34)); m.box('end_stone', (0, .22, -.05), (.2, .12, .24)); m.box('purpur_block', (0, .11, .19), (.18, .13, .1)); [m.box('pearlescent_froglight', (s*.05, .14, .245), (.04, .04, .01), glow=True) for s in S]
for i, z in enumerate((-.12, 0, .12)):
    for s in S: q = m.j(f'l{i}'+'LR'[s < 0], (s*.12, .1, z), 'y', swing=20, every=12, phase=i*.33); m.box('purpur_pillar', (s*.2, .05, z), (.16, .04, .04), (0, 0, -s*24), on=q)
bug('chorus_moth', '$wing', 'black_terracotta', 1.3, '紫頌蛾 Chorus moth', 12, wing=['magenta_terracotta', 'purple_wool', 'pearlescent_froglight', 'purpur_block'])
m = M('float_stone', 20, '浮著的石頭 Floating stone'); f = m.j('spin', (0, 0, 0), 'y', swing=60, every=400); m.box('end_stone', (0, 0, 0), (.44, .3, .38), (12, 20, 8), on=f); m.box('end_stone', (.1, .1, .04), (.26, .26, .28), (30, 50, 10), on=f)
m = M('luggage', note='等船的行李 Luggage, waiting for a ship'); m.box('brown_terracotta', (0, .34, 0), (1.1, .66, .42)); m.box('packed_mud', (0, .34, 0), (.1, .68, .44)); [m.box('gold_block', (x, .5, .22), (.09, .12, .03)) for x in (-.3, .3)]; m.box('stripped_dark_oak_wood', (0, .73, 0), (.34, .05, .06)); m.box('red_terracotta', (.75, .24, .3), (.6, .46, .34), (0, 34, 0)); m.box('brown_wool', (-.1, .74, .02), (.5, .06, .46), (0, 10, 0))
m.box('stripped_spruce_log', (-1.1, .95, -.2), (.12, 1.9, .12)); m.box('oak_planks', (-1.1, 1.72, -.12), (.9, .5, .07)); m.box('light_blue_terracotta', (-1.1, 1.72, -.08), (.4, .16, .03)); m.box('white_terracotta', (-.98, 1.86, -.08), (.05, .2, .03)); m.box('lantern', (-.75, 1.2, .1), (.6, .6, .6), glow=True); m.box('red_terracotta', (.3, .98, .0), (.07, .9, .07), (0, 0, 62)); m.box('white_concrete', (.9, .5, .36), (.14, .01, .2), (0, 34, 0))

# 已經沒有事件在用的
for i in 'snowman_still picnic campfire_cold bucket_chair laundry sign_post door_alone ringer smith burnt_camp ice_stand chopper'.split(): O.pop(i)

# ---------- 有儀式感的 ----------
m = M('lotus_lamp', 20, '水燈，蓮花的 Water lantern, lotus', petal=['pink_terracotta', 'white_terracotta', 'pink_terracotta', 'smooth_sandstone']); q = m.j('bob', (0, 0, 0), 'z', swing=5, every=90)
m.box('green_terracotta', (0, .02, 0), (.44, .06, .44), (0, 45, 0), on=q)
for i in range(4): a = i*math.pi/2; m.kite('$petal', (math.sin(a)*.24, .17, math.cos(a)*.24), (.36, .05, .4), (-46, math.degrees(a), 0), on=q)
m.box('$petal', (0, .13, 0), (.36, .12, .36), (0, 45, 0), on=q); m.box('ochre_froglight', (0, .27, 0), (.13, .24, .13), on=q, glow=True)
m = M('paper_lamp', 20, '水燈，紙罩的 Water lantern, paper', paper=['ochre_froglight', 'ochre_froglight', 'pearlescent_froglight']); q = m.j('bob', (0, 0, 0), 'x', swing=4, every=100); m.box('stripped_spruce_wood', (0, .04, 0), (.6, .09, .6), on=q); m.box('$paper', (0, .32, 0), (.34, .46, .34), on=q, glow=True); m.box('white_terracotta', (0, .57, 0), (.38, .05, .38), on=q); [m.box('stripped_oak_wood', (s*.18, .32, z*.18), (.04, .5, .04), on=q) for s in S for z in S]

def deer_antler(m):
    for s in S: m.box('packed_mud', (s*.16, 1.92, .5), (.05, .42, .05), (0, 0, -s*24), on='neck'); m.box('packed_mud', (s*.3, 2.06, .56), (.05, .3, .05), (24, 0, -s*40), on='neck')
def deer_head(m, n): m.box('$fur', (0, 1.36, .52), (.2, .62, .22), (22, 0, 0), on=n); m.box('$fur', (0, 1.68, .72), (.22, .24, .4), (-24, 0, 0), on=n); m.box('white_terracotta', (0, 1.72, .92), (.14, .13, .1), (-24, 0, 0), on=n); [m.box('$fur', (s*.17, 1.78, .54), (.16, .09, .05), (0, 0, s*18), on=n) for s in S]
def deer_tail(m): m.box('white_terracotta', (0, 1.08, -.5), (.12, .16, .07), (-20, 0, 0)); m.box('white_terracotta', (0, .74, 0), (.26, .06, .7))
for id, ant, note in (('moon_deer', True, '看月亮的鹿 Deer at the moon'), ('moon_doe', False, '看月亮的母鹿 Doe at the moon')): beast(id, note, '$fur', '$fur', (.38, .42, .92), .72, None, deer_head, every=160, stride=0, extra=lambda m, a=ant: (deer_tail(m), a and deer_antler(m)), fur=['brown_terracotta', 'packed_mud'])
m = M('moon_fox', 20, '看月亮的狐狸 Fox at the moon'); q = m.j('tail', (0, .1, -.22), 'y', swing=16, every=110); m.box('orange_terracotta', (0, .3, -.04), (.28, .54, .3), (-24, 0, 0)); m.box('white_terracotta', (0, .34, .14), (.17, .34, .1), (-20, 0, 0)); m.box('orange_terracotta', (0, .68, .14), (.33, .27, .27), (-24, 0, 0)); m.box('white_terracotta', (0, .7, .33), (.13, .11, .16), (-24, 0, 0)); m.box('black_terracotta', (0, .76, .41), (.05, .05, .04), (-24, 0, 0))
for s in S: m.box('black_terracotta', (s*.11, .86, .06), (.09, .13, .05), (-24, 0, 0)); m.box('black_terracotta', (s*.08, .11, .2), (.08, .22, .08))
m.box('orange_terracotta', (.16, .11, -.34), (.17, .17, .5), (0, -30, 0), on=q); m.box('white_terracotta', (.3, .11, -.54), (.15, .15, .14), (0, -30, 0), on=q)
m = M('moon_hare', 20, '看月亮的兔子 Hare at the moon', fur=['brown_terracotta', 'light_gray_terracotta', 'white_terracotta', 'packed_mud']); q = m.j('ears', (0, .52, .06), 'x', swing=5, rest=-6, every=130); m.box('$fur', (0, .19, -.06), (.24, .34, .27), (-18, 0, 0)); m.box('$fur', (0, .45, .07), (.2, .19, .21), (-22, 0, 0)); m.box('white_wool', (0, .12, -.22), (.1, .1, .08)); m.box('pink_terracotta', (0, .47, .185), (.05, .04, .03), (-22, 0, 0))
for s in S: m.box('$fur', (s*.06, .67, .03), (.06, .28, .05), (-8, 0, -s*7), on=q); m.box('$fur', (s*.07, .05, .12), (.07, .1, .1))

def pilgrim(id, note, extra):
    m = M(id, 10, note, skin=SKIN, robe=['gray_wool', 'brown_wool', 'light_gray_wool', 'brown_terracotta'], hood=['gray_wool', 'brown_wool', 'black_wool']); b = m.j('bob', (0, 0, 0), 'z', swing=2.4, every=40)
    m.box('$robe', (0, .5, 0), (.52, 1, .4), on=b); m.box('$robe', (0, 1.14, .02), (.44, .5, .34), on=b); m.box('$hood', (0, 1.62, -.05), (.44, .5, .42), on=b); m.box('$skin', (0, 1.58, .14), (.28, .32, .1), on=b); m.box('$hood', (0, 1.22, .22), (.56, .17, .2), (-16, 0, 0), on=b); extra(m, b)
def hand_lamp(m, b): q = m.j('lamp', (.16, 1.22, .66), 'x', swing=9, every=40, on=b); m.box('stripped_spruce_wood', (.16, 1.24, .46), (.05, .05, .5), on=b); m.box('lantern', (.16, .95, .7), (.7, .7, .7), on=q, glow=True)
def hand_bell(m, b): m.box('stripped_spruce_wood', (.3, 1.3, .3), (.07, 2.7, .07), on=b); q = m.j('bell', (.3, 2.5, .5), 'x', swing=20, every=40, on=b); m.box('stripped_spruce_wood', (.3, 2.5, .45), (.05, .05, .4), on=b); m.box('gold_block', (.3, 2.3, .58), (.2, .22, .2), on=q); m.box('gold_block', (.3, 2.2, .58), (.27, .06, .27), on=q); m.box('lantern', (-.24, 1, .42), (.7, .7, .7), on=b, glow=True)
pilgrim('hill_lamp', '提燈上山的人 Climbing with a lantern', hand_lamp); pilgrim('hill_bell', '走在最前面搖鈴的人 Leading with a bell', hand_bell)

RED = ['red_terracotta', 'red_wool']
def pole_lamp(m, b): m.box('stripped_dark_oak_wood', (.32, 1.6, .24), (.06, 2.6, .06), on=b); m.box('stripped_dark_oak_wood', (.32, 2.86, .42), (.05, .05, .44), on=b); q = m.j('lamp', (.32, 2.84, .6), 'x', swing=11, every=20, on=b); m.box('red_wool', (.32, 2.48, .6), (.36, .4, .36), on=q); m.box('shroomlight', (.32, 2.48, .6), (.3, .28, .375), on=q, glow=True); m.box('gold_block', (.32, 2.7, .6), (.24, .05, .24), on=q); m.box('gold_block', (.32, 2.2, .6), (.05, .18, .05), on=q)
person('wedding_lamp', '打紅燈籠的人 Carrying a red lantern', pole_lamp, hat='cap', cloth=RED)
def suona(m, b): m.box('stripped_dark_oak_wood', (0, 1.52, .55), (.07, .07, .5), (-14, 0, 0), on=b); m.box('gold_block', (0, 1.62, .84), (.17, .17, .14), (-14, 0, 0), on=b); m.box('gold_block', (0, 1.65, .94), (.3, .3, .07), (-14, 0, 0), on=b)
person('wedding_piper', '吹嗩吶的人 Playing the suona', suona, hat='cap', cloth=RED)
def horse_head(m, n): m.box('$coat', (0, 1.72, .72), (.28, .74, .36), (28, 0, 0), on=n); m.box('$coat', (0, 2.06, 1.06), (.27, .3, .62), (20, 0, 0), on=n); m.box('black_terracotta', (0, 1.86, .56), (.09, .74, .12), (28, 0, 0), on=n); m.box('red_wool', (0, 1.98, 1.3), (.31, .1, .1), (20, 0, 0), on=n); m.box('red_wool', (0, 1.34, .74), (.26, .26, .14), on=n)
def groom(m):
    m.box('red_wool', (0, 1.56, -.05), (.7, .08, .7)); m.box('red_terracotta', (0, 1.98, -.06), (.48, .72, .32)); [m.box('black_terracotta', (s*.36, 1.36, .06), (.18, .6, .24), (-14, 0, 0)) for s in S]; m.box('$skin', (0, 2.52, -.04), (.4, .42, .4)); m.box('$skin', (0, 2.46, .2), (.09, .16, .09)); m.box('black_wool', (0, 2.76, -.04), (.46, .16, .46)); m.box('gold_block', (0, 2.86, -.04), (.62, .04, .18)); m.box('red_wool', (0, 2.06, .14), (.26, .26, .1)); m.box('red_terracotta', (0, 1.96, .2), (.6, .18, .22), (-18, 0, 0))
    q = m.j('tail', (0, 1.5, -.72), 'x', swing=10, every=40); m.box('black_terracotta', (0, 1.14, -.8), (.14, .76, .14), (10, 0, 0), on=q)
beast('wedding_groom', '騎馬的新郎 Groom on horseback', '$coat', '$coat', (.6, .62, 1.4), .9, None, horse_head, every=20, extra=groom, coat=['white_terracotta', 'brown_terracotta', 'packed_mud'], skin=SKIN)
m = M('sedan', 10, '花轎 Bridal sedan chair'); f = m.j('sway', (0, 1.1, 0), 'z', swing=2.6, every=40)
m.box('red_terracotta', (0, 1.1, 0), (1.16, 1.36, 1.2), on=f); m.box('red_wool', (0, .98, 0), (1.22, .8, 1.04), on=f); m.box('red_wool', (0, 1.02, .02), (.72, 1.04, 1.26), on=f); m.box('gold_block', (0, 1.6, .02), (.8, .07, 1.29), on=f); m.box('stripped_dark_oak_wood', (0, .4, 0), (1.26, .1, 1.3), on=f); [m.box('gold_block', (s*.6, 1.2, 0), (.06, .4, .46), on=f) for s in S]; [m.box('pearlescent_froglight', (s*.605, 1.2, 0), (.07, .3, .36), on=f, glow=True) for s in S]
m.box('gold_block', (0, 1.8, 0), (1.36, .07, 1.4), on=f); m.box('red_terracotta', (0, 1.92, 0), (1.24, .2, 1.28), on=f); m.box('red_terracotta', (0, 2.1, 0), (.8, .2, .84), on=f); m.box('gold_block', (0, 2.3, 0), (.2, .26, .2), (0, 45, 0), on=f)
for s in S:
    m.box('stripped_dark_oak_wood', (s*.66, 1.2, 0), (.09, .09, 4.4), on=f)
    for z in S: m.box('red_wool', (s*.62, 1.58, z*.66), (.1, .34, .1), on=f)
def wdrum(m, b): m.box('red_wool', (0, 1.08, .5), (.66, .44, .6), on=b); m.box('white_terracotta', (0, 1.31, .5), (.6, .03, .54), on=b); q = m.j('sticks', (0, 1.2, .2), 'x', swing=16, every=16, on=b); [m.box('stripped_oak_wood', (s*.18, 1.42, .44), (.05, .05, .46), (22, 0, 0), on=q) for s in S]
person('wedding_drummer', '打鼓的人 Playing the drum', wdrum, hat='cap', cloth=RED)
def chest(m, b): m.box('red_terracotta', (0, 1.36, -.5), (.8, .56, .5), on=b); m.box('gold_block', (0, 1.36, -.5), (.12, .6, .54), on=b); m.box('gold_block', (0, 1.66, -.5), (.82, .05, .52), on=b); m.box('red_wool', (0, 1.76, -.5), (.24, .16, .24), (0, 45, 0), on=b)
person('wedding_chest', '背嫁妝的人 Carrying the dowry', chest, hat='cap', cloth=RED)

m = F('bell_ringer', '敲鐘的人 Ringing the bell', 10); b, l, r_ = folk(m, sit=False, hat='hood', arm=(-72, -58), move=(16, 16), every=80, lean=4); m.colors['cape'] = ['gray_wool', 'brown_wool']
for s in S: m.box('stripped_dark_oak_wood', (s*.95, 1.5, 1.7), (.18, 3, .18), (0, 0, s*4)); m.box('cobblestone', (s*1.02, .1, 1.7), (.42, .24, .5))
m.box('stripped_dark_oak_wood', (0, 2.92, 1.7), (2.5, .2, .24)); m.box('stripped_dark_oak_wood', (0, 2.5, 1.7), (1.9, .1, .12)); m.box('dark_oak_planks', (0, 3.18, 1.42), (2.9, .1, .76), (24, 0, 0)); m.box('dark_oak_planks', (0, 3.18, 1.98), (2.9, .1, .76), (-24, 0, 0))
q = m.j('bell', (0, 2.45, 1.7), 'x', swing=5, every=80); m.box('waxed_cut_copper', (0, 1.96, 1.7), (.66, .8, .66), on=q); m.box('waxed_cut_copper', (0, 1.96, 1.7), (.82, .7, .48), on=q); m.box('waxed_cut_copper', (0, 1.96, 1.7), (.48, .7, .82), on=q); m.box('waxed_copper_block', (0, 1.55, 1.7), (.9, .12, .9), on=q); m.box('waxed_copper_block', (0, 2.38, 1.7), (.24, .16, .24), on=q)
q = m.j('log', (0, 2.5, .75), 'x', swing=12, every=80); m.box('stripped_oak_wood', (0, 1.72, .8), (.16, .16, 1), on=q); m.box('white_wool', (0, 2.1, .8), (.03, .7, .03), on=q); m.box('lantern', (1.24, .5, 1.3), (.8, .8, .8), glow=True)
m = M('soul_boat', 20, '靈魂船 Soul boat'); q = m.j('rock', (0, 0, 0), 'z', swing=5, every=90); m.box('blackstone', (0, .06, 0), (.56, .16, 1.3), on=q); [m.box('polished_basalt[axis=z]', (s*.3, .2, 0), (.09, .2, 1.24), (0, 0, -s*14), on=q) for s in S]; [m.box('basalt', (0, .28, z*.72), (.34, .44, .16), (-z*24, 0, 0), on=q) for z in S]; m.box('soul_lantern', (0, .42, 0), (.72, .72, .72), on=q, glow=True); m.box('soul_sand', (0, .17, 0), (.4, .08, .8), on=q)
m = M('soul_boat_flame', 20, '載著火的靈魂船 Soul boat with a flame'); q = m.j('rock', (0, 0, 0), 'z', swing=5, every=100); m.box('blackstone', (0, .06, 0), (.5, .16, 1.1), on=q); [m.box('polished_basalt[axis=z]', (s*.27, .2, 0), (.09, .2, 1.04), (0, 0, -s*14), on=q) for s in S]; m.box('basalt', (0, .3, .62), (.3, .5, .14), (-24, 0, 0), on=q); m.box('soul_soil', (0, .2, -.05), (.34, .14, .5), on=q); m.box('soul_fire', (0, .5, -.05), (.44, .56, .44), on=q, glow=True)
m = M('ring_stone', 20, '光環上的石頭 Stone of the ring'); q = m.j('turn', (0, 0, 0), 'y', swing=30, every=300); m.box('end_stone_bricks', (0, 0, 0), (.62, 1.5, .5), (0, 0, 10), on=q); m.box('end_stone', (.05, -.7, .03), (.46, .5, .42), (14, 20, 10), on=q); m.box('pearlescent_froglight', (0, .12, 0), (.2, .8, .56), (0, 0, 10), on=q, glow=True)
m = M('ring_light', 20, '光環裡的光 Light of the ring'); q = m.j('turn', (0, 0, 0), 'y', swing=60, every=200); m.box('pearlescent_froglight', (0, 0, 0), (.26, .26, .26), (45, 0, 45), on=q, glow=True); m.box('purple_stained_glass', (0, 0, 0), (.46, .46, .46), (45, 0, 45), on=q, glow=True)

# ---------- 走過來坐下的人：走路的樣子和坐著的樣子，帽子要一樣，手上只拿一樣東西 ----------
def lute(m, on, at, turn): m.box('stripped_spruce_wood', at, (.46, .4, .16), turn, on=on); m.box('black_terracotta', (at[0]+.02, at[1]+.01, at[2]+(.085 if turn[1] == 0 else -.085)), (.13, .13, .01), turn, on=on); r = math.radians(turn[2]); [m.box('stripped_dark_oak_wood', (at[0]+math.cos(r)*d, at[1]+math.sin(r)*d, at[2]), (w, h, .06), turn, on=on) for d, w, h in ((.48, .62, .07), (.82, .14, .13))]
person('lutist', '背著琴的人 Walking with a lute', lambda m, b: lute(m, b, (0, 1.05, -.26), (0, 0, 58)), hat='hair')
m = F('sit_lute', '坐在地上彈琴的人 Sitting with a lute', 6); b, l, r_ = folk(m, sit='floor', arm=(-52, -78), move=(9, 3), every=14, lean=4); lute(m, b, (-.1, .4, .3), (0, 0, 20))
person('piper', '拿著笛子的人 Walking with a flute', lambda m, b: m.box('stripped_oak_wood', (.2, 1.1, .36), (.8, .06, .06), (0, 0, 32), on=b), hat='straw')
m = F('sit_flute', '坐在地上吹笛子的人 Sitting with a flute'); b, l, r_ = folk(m, sit='floor', hat='straw', arm=(-112, -104), move=(3, 3), every=24, lean=3); m.box('stripped_oak_wood', (.24, 1.03, .36), (.8, .06, .06), (0, 12, 0), on=b)
def tune_box(m, b, y, z): m.box('dark_oak_planks', (0, y, z), (.42, .22, .32), on=b); m.box('gold_block', (0, y+.01, z+.165), (.1, .08, .01), on=b)
person('box_walker', '抱著音樂盒的人 Carrying a music box', lambda m, b: tune_box(m, b, 1.12, .42), hat='hood')
m = F('sit_box', '坐著聽音樂盒的人 Listening to a music box'); b, l, r_ = folk(m, sit='floor', hat='hood', arm=(-46, -40), move=(2, 6), every=40, lean=9); tune_box(m, None, .35, .46); m.box('dark_oak_planks', (0, .6, .62), (.42, .3, .04), (16, 0, 0)); q = m.j('spin', (0, .5, .46), 'y', swing=170, every=160); m.box('white_wool', (0, .54, .46), (.09, .15, .09), on=q); m.box('pink_terracotta', (0, .5, .46), (.18, .04, .18), on=q); m.box('white_terracotta', (0, .65, .46), (.07, .07, .07), on=q); m.box('pink_terracotta', (.08, .58, .46), (.12, .03, .03), on=q)
for id, arm, mv, ev, note in (('sit_talk', (-30, -70), (8, 30), 22, '坐在地上講話的人 Sitting and talking'), ('sit_listen', (-34, -34), (3, 3), 50, '坐在地上聽的人 Sitting and listening')): m = F(id, note); folk(m, sit='floor', arm=arm, move=mv, every=ev, lean=2)
def bundle(m, b): m.box('barrel', (0, 1.12, -.36), (.46, .56, .4), on=b); [m.box(c, (x, 1.6, -.36+z), (.1, .5, .1), (z*60, 0, -x*60), on=b) for c, x, z in (('red_terracotta', -.12, .06), ('yellow_terracotta', .1, .08), ('red_terracotta', .02, -.1))]
person('rocket_carrier', '背著煙火的人 Carrying fireworks', bundle, hat='cap')
def drum_back(m, b): m.box('crimson_stem', (0, 1.12, -.42), (.6, .6, .5), on=b); m.box('smooth_sandstone', (0, 1.12, -.69), (.62, .62, .05), on=b); m.box('bone_block', (0, 1.12, -.62), (.66, .66, .05), on=b)
m = person('drum_walker', '背著鼓的人 Carrying a drum', drum_back, hat='hood', cloth=ASH)
m = F('sit_drum', '坐在地上打鼓的人 Sitting with a drum', 6); m.colors['cloth'] = ASH; folk(m, sit='floor', hat='hood', arm=(-58, -58), move=(24, 24), every=20, lean=8); m.box('crimson_stem', (0, .27, .62), (.6, .52, .6)); m.box('smooth_sandstone', (0, .55, .62), (.62, .05, .62)); m.box('bone_block', (0, .48, .62), (.66, .05, .66))
def horn(m, b, y, z, k): [m.box('bone_block[axis=z]', (0, y+a*k, z+c*k), (w*k, w*k, .58*k), (t, 0, 0), on=b) for a, c, w, t in ((0, 0, .16, -8), (.04, .45, .24, -16), (.22, .92, .34, -34), (.54, 1.28, .46, -52))]
person('horn_walker', '扛著骨號角的人 Carrying a bone horn', lambda m, b: horn(m, b, 1.05, .1, .7), hat='hood', cloth=ASH)
m = F('stand_horn', '站著吹骨號角的人 Blowing a bone horn, standing'); m.colors['cloth'] = ASH; b, l, r_ = folk(m, sit=False, hat='hood', arm=(-108, -100), move=(4, 4), every=60, lean=-6); horn(m, b, 1.62, .45, .7)
person('scope_walker', '帶著望遠鏡的人 Walking with a spyglass', lambda m, b: (m.box('waxed_cut_copper', (.06, 1.14, .42), (.7, .15, .15), (0, 0, 16), on=b), m.box('gold_block', (-.31, 1.03, .42), (.1, .18, .18), (0, 0, 16), on=b)), hat='cap')
m = F('sit_scope', '坐在地上看星星的人 Watching the stars'); b, l, r_ = folk(m, sit='floor', hat='cap', arm=(-124, -20), move=(3, 4), every=70, lean=-12); m.box('waxed_cut_copper', (-.08, 1.22, .55), (.15, .15, .7), (-26, 0, 0), on=b); m.box('gold_block', (-.08, 1.38, .87), (.19, .19, .1), (-26, 0, 0), on=b)
def chimes(m, b):
    m.box('stripped_spruce_wood', (0, 1.98, .1), (1.9, .07, .07), on=b)
    for i, (x, h) in enumerate(((-.85, .3), (-.68, .42), (-.51, .26), (.51, .36), (.68, .24), (.85, .44))): q = m.j(f'c{i}', (x, 1.96, .1), 'x', swing=15, every=24+i*6, phase=i*.17, on=b); m.box('white_wool', (x, 1.84, .1), (.02, .24, .02), on=q); m.box('amethyst_block', (x, 1.72-h/2, .1), (.09, h, .09), on=q)
person('chime_seller', '扛著風鈴的人 Carrying wind chimes', chimes, hat='hair')
def clapper(m, b): lamp(m, b); m.box('stripped_spruce_wood', (-.3, 1.24, .42), (.12, .34, .12), (0, 0, 10), on=b); m.box('stripped_dark_oak_wood', (-.14, 1.24, .48), (.06, .38, .06), (0, 0, -24), on=b)
person('watchman', '打更的人 Night watch', clapper, hat='straw')

# ---------- 城鎮裡的動物 ----------
def ch(m, n): m.box('$fur', (0, .5, .32), (.24, .22, .22), on=n); [m.box('$fur', (s*.08, .64, .3), (.07, .09, .05), on=n) for s in S]; [m.box('ochre_froglight', (s*.06, .52, .435), (.04, .04, .01), on=n, glow=True) for s in S]; m.box('pink_terracotta', (0, .47, .435), (.04, .03, .01), on=n)
def ct(m): q = m.j('tail', (0, .44, -.3), 'z', swing=16, every=50); m.box('$fur', (0, .62, -.36), (.06, .44, .06), (-14, 0, 0), on=q)
beast('cat', '貓 Cat', '$fur', '$fur', (.2, .2, .62), .24, None, ch, beat=6, every=16, extra=ct, stride=20, fur=['black_wool', 'orange_terracotta', 'white_wool', 'gray_wool', 'light_gray_terracotta'])
PG = dict(body=['light_gray_wool', 'light_gray_wool', 'gray_wool', 'white_wool'])
sitter('pigeon', '$body', '鴿子 Pigeon', .46, None, 'gray_terracotta', .05, 'gray_terracotta', **PG); flier('pigeon_fly', PG, '$body', '飛走的鴿子 Pigeon in flight', .5, 10)
m = flier('swallow', 'black_terracotta', 'black_terracotta', '燕子 Swallow', .42, 10, belly='white_wool')

# 合奏的人，有幾種樂器就有幾個人
def guitar(m, on, at, turn): m.box('acacia_planks', at, (.4, .44, .14), turn, on=on); r = math.radians(turn[2]); m.box('black_terracotta', (at[0], at[1], at[2]+.075), (.12, .12, .01), turn, on=on); m.box('stripped_dark_oak_wood', (at[0]+math.cos(r)*.46, at[1]+math.sin(r)*.46, at[2]), (.56, .08, .06), turn, on=on); m.box('dark_oak_planks', (at[0]+math.cos(r)*.78, at[1]+math.sin(r)*.78, at[2]), (.13, .16, .06), turn, on=on)
person('guitarist', '背著吉他的人 Walking with a guitar', lambda m, b: guitar(m, b, (0, 1.05, -.26), (0, 0, 122)), hat='cap')
m = F('sit_guitar', '坐在地上彈吉他的人 Sitting with a guitar', 6); b, l, r_ = folk(m, sit='floor', hat='cap', arm=(-50, -74), move=(4, 14), every=10, lean=3); guitar(m, b, (-.1, .4, .3), (0, 0, 16))
BANDC = ['red_terracotta', 'blue_terracotta']
def horn2(m, b): m.box('gold_block', (0, 1.52, .62), (.08, .08, .7), on=b); m.box('gold_block', (0, 1.52, 1.0), (.24, .24, .1), on=b); m.box('gold_block', (0, 1.44, .62), (.06, .14, .3), on=b)
person('trumpeter', '吹小喇叭的人 Playing a trumpet', horn2, hat='cap', cloth=BANDC)
def snare(m, b): m.box('white_wool', (0, 1.06, .46), (.5, .06, .44), on=b); m.box('red_terracotta', (0, .94, .46), (.52, .18, .46), on=b); [m.box('stripped_oak_wood', (s_*.12, 1.2, .5), (.04, .04, .34), (24, s_*18, 0), on=b) for s_ in S]
person('snare_player', '打小鼓的人 Playing a snare drum', snare, hat='cap', cloth=BANDC)

# 邊走邊彈的，和站著吹打的
person('walk_lute', '邊走邊彈琴的人 Playing a lute on the move', lambda m, b: lute(m, b, (-.08, 1.02, .34), (0, 0, 22)), hat='hair')
person('walk_guitar', '邊走邊彈吉他的人 Playing a guitar on the move', lambda m, b: guitar(m, b, (-.08, 1.02, .34), (0, 0, 18)), hat='cap')
person('walk_flute', '邊走邊吹笛子的人 Playing a flute on the move', lambda m, b: m.box('stripped_oak_wood', (.24, 1.52, .36), (.8, .06, .06), (0, 12, 0), on=b), hat='straw')
def standing(id, note, put, arm, mv, ev):
    m = F(id, note); m.colors['cloth'] = BANDC; b, l, r_ = folk(m, sit=False, hat='cap', arm=arm, move=mv, every=ev, lean=2); put(m, b)
standing('stand_trumpet', '站著吹小喇叭的人 Standing with a trumpet', horn2, (-100, -92), (3, 3), 40)
standing('stand_tuba', '站著吹大號的人 Standing with a tuba', tuba, (-60, -60), (3, 3), 40)
standing('stand_drum', '站著打大鼓的人 Standing with a drum', drum, (-62, -62), (18, 18), 20)
standing('stand_snare', '站著打小鼓的人 Standing with a snare drum', lambda m, b: (m.box('white_wool', (0, 1.06, .46), (.5, .06, .44), on=b), m.box('red_terracotta', (0, .94, .46), (.52, .18, .46), on=b)), (-58, -58), (16, 16), 10)

# 走音樂隊：高帽子歪掉、耳朵塞棉花、背後插一面破音符旗的指揮，和戴耳罩的鵝
def sour(m, b):
    [m.box('white_wool', (s*.25, 1.68, .04), (.12, .14, .14), on=b) for s in S]
    m.box('black_wool', (.03, 1.91, .02), (.62, .06, .62), (0, 0, -9), on=b); m.box('black_wool', (.08, 2.16, .02), (.38, .46, .38), (0, 0, -9), on=b); m.box('red_terracotta', (.05, 1.99, .02), (.4, .09, .4), (0, 0, -9), on=b); m.box('yellow_terracotta', (.2, 2.12, .2), (.12, .12, .05), (0, 0, 20), on=b)
    f = m.j('flag', (-.1, 1.2, -.3), 'z', swing=4, rest=7, every=50, on=b); m.box('stripped_oak_wood', (-.1, 1.95, -.3), (.06, 2.3, .06), on=f); m.box('white_wool', (-.1, 2.66, -.3), (.98, .8, .05), on=f)
    for z in (-.335, -.265): m.box('black_concrete', (.1, 2.5, z), (.2, .16, .02), (0, 0, 18), on=f); m.box('black_concrete', (.19, 2.62, z), (.05, .2, .02), on=f); m.box('black_concrete', (.12, 2.83, z), (.05, .22, .02), (0, 0, 34), on=f); m.box('black_concrete', (-.0, 2.93, z), (.24, .06, .02), (0, 0, -14), on=f); m.box('red_terracotta', (-.36, 2.66, z), (.08, .52, .02), (0, 0, 40), on=f)
    a = m.j('beatR', (-.34, 1.38, 0), 'x', swing=34, rest=-112, every=15, on=b); m.box('$cloth', (-.34, 1.18, 0), (.17, .44, .18), on=a); m.box('$skin', (-.34, .93, 0), (.15, .12, .16), on=a); m.box('white_concrete', (-.34, .74, .06), (.035, .46, .035), (-18, 0, 0), on=a)
    a = m.j('beatL', (.34, 1.38, 0), 'x', swing=46, rest=-84, every=23, phase=.3, on=b); m.box('$cloth', (.34, 1.18, 0), (.17, .44, .18), on=a); m.box('$skin', (.34, .93, 0), (.15, .12, .16), on=a)
person('sour_leader', '走音樂隊的指揮 Conductor of the sour band', sour, arms=False)
def gander(id, note, muffs=False):
    m = M(id, 6, note, body=['white_wool', 'white_wool', 'light_gray_wool']); w = m.j('waddle', (0, 0, 0), 'z', swing=6, every=16)
    for s in S: q = m.j('leg'+'LR'[s < 0], (s*.11, .3, 0), 'x', swing=s*30, every=16, on=w); m.box('orange_terracotta', (s*.11, .16, 0), (.06, .3, .06), on=q); m.box('orange_terracotta', (s*.11, .02, .07), (.16, .04, .22), on=q)
    m.box('$body', (0, .5, -.02), (.42, .38, .74), (-6, 0, 0), on=w); m.box('$body', (0, .62, -.42), (.26, .16, .3), (24, 0, 0), on=w); [m.box('$body', (s*.23, .54, -.08), (.07, .27, .58), (-8, 0, 0), on=w) for s in S]
    n = m.j('neck', (0, .62, .28), 'x', swing=9, rest=2, every=16, on=w); m.box('$body', (0, .84, .34), (.15, .56, .16), (8, 0, 0), on=n); m.box('$body', (0, 1.14, .42), (.2, .2, .27), on=n); m.box('orange_terracotta', (0, 1.11, .62), (.11, .09, .18), on=n); m.box('orange_terracotta', (0, 1.2, .54), (.09, .07, .08), on=n)
    [m.box('black_concrete', (s*.102, 1.17, .47), (.012, .045, .045), on=n) for s in S]
    if muffs: m.box('red_terracotta', (0, 1.27, .4), (.28, .045, .08), on=n); [m.box('red_wool', (s*.14, 1.16, .39), (.08, .17, .17), on=n) for s in S]
m = M('goose_sit', 10, '坐著聽的鵝 Goose sitting and listening', body=['white_wool', 'white_wool', 'light_gray_wool']); m.box('$body', (0, .2, -.02), (.46, .38, .74), (-4, 0, 0)); m.box('$body', (0, .3, -.42), (.26, .16, .3), (24, 0, 0)); [m.box('$body', (s*.25, .23, -.08), (.07, .26, .58), (-6, 0, 0)) for s in S]
n = m.j('listen', (0, .3, .28), 'z', swing=9, every=44); m.box('$body', (0, .54, .32), (.15, .56, .16), (6, 0, 0), on=n); m.box('$body', (0, .84, .39), (.2, .2, .27), on=n); m.box('orange_terracotta', (0, .81, .59), (.11, .09, .18), on=n); m.box('orange_terracotta', (0, .9, .51), (.09, .07, .08), on=n); [m.box('black_concrete', (s*.102, .87, .44), (.012, .045, .045), on=n) for s in S]
gander('goose_walk', '走路的鵝 Goose on foot'); gander('muffled_goose', '戴耳罩的鵝 Goose in earmuffs', True)

# 鋼琴手、貝斯手、木琴手、鍵盤手。走路時帶著、停下來才擺好，一個人只有一樣樂器
def reach(m, b, y, z, y2=None): [m.box('$cloth', (s*.31, y, z/2+.06), (.17, .17, z), (0 if y2 is None else y2, 0, 0), on=b) for s in S]; [m.box('$skin', (s*.31, y, z+.1), (.15, .15, .12), on=b) for s in S]
def piano(m, z):
    m.box('dark_oak_planks', (0, .64, z), (1.46, 1.04, .34)); m.box('stripped_dark_oak_wood', (0, 1.19, z-.01), (1.56, .06, .42)); m.box('dark_oak_planks', (0, .77, z-.3), (1.46, .11, .32)); m.box('white_concrete', (0, .84, z-.33), (1.26, .04, .2))
    [m.box('black_concrete', (x*.13, .865, z-.28), (.06, .04, .12)) for x in (-4, -3, -1, 0, 1, 3, 4)]; [m.box('stripped_dark_oak_wood', (s*.68, .84, z-.31), (.1, .12, .3)) for s in S]; [m.box('stripped_dark_oak_wood', (s*.67, .4, z-.4), (.08, .64, .08)) for s in S]
    m.box('white_terracotta', (0, 1.02, z-.19), (.44, .26, .02), (-8, 0, 0)); [m.box('black_terracotta', (s*.64, .06, z+w), (.07, .13, .13)) for s in S for w in (-.4, .08)]
def push(m, b): reach(m, b, 1.12, .46); piano(m, .92); m.box('spruce_planks', (0, 1.26, .92), (.48, .08, .34)); [m.box('stripped_spruce_wood', (s*.19, 1.45, .92), (.06, .32, .26)) for s in S]
person('piano_pusher', '推著鋼琴走的人 Pushing a piano along', push, hat='hair', arms=False)
m = F('sit_piano', '坐著彈鋼琴的人 Sitting at a piano', 6); folk(m, arm=(-62, -62), move=(8, 8), every=14, lean=5); piano(m, .8); m.box('spruce_planks', (0, .35, -.02), (.48, .08, .36)); [m.box('stripped_spruce_wood', (s*.19, .16, -.02), (.06, .32, .28)) for s in S]
def bass(m, on, x, y, z, d=1):
    W, D = 'packed_mud', 'stripped_dark_oak_wood'
    m.box(W, (x, y+.36, z), (.68, .5, .24), on=on); m.box(W, (x, y+.36, z), (.54, .62, .22), on=on); m.box(W, (x, y+.76, z), (.42, .3, .2), on=on); m.box(W, (x, y+1.0, z), (.52, .3, .22), on=on); m.box(W, (x, y+1.0, z), (.4, .4, .2), on=on)
    m.box(D, (x, y+1.5, z+d*.06), (.1, .84, .09), on=on); m.box(D, (x, y+1.98, z), (.16, .2, .12), on=on); m.box('white_concrete', (x, y+1.18, z+d*.128), (.07, 1.4, .012), on=on); m.box(D, (x, y+.5, z+d*.13), (.2, .05, .03), on=on); m.box(D, (x, y+.03, z), (.05, .1, .05), on=on)
person('bass_walker', '背著低音大提琴的人 Carrying a double bass', lambda m, b: bass(m, b, 0, .42, -.36, -1), hat='cap')
m = F('stand_bass', '站著彈低音大提琴的人 Playing a double bass, standing', 6); b, l, r_ = folk(m, sit=False, hat='cap', arm=(-64, -128), move=(12, 4), every=20, lean=1); m.parts = [x for x in m.parts if not x.endswith('on armR')]; m.joints = [x for x in m.joints if x[0] != 'armR']; q = m.j('pluck', (-.34, 1.36, 0), 'y', swing=5, every=20, on=b); m.box('$cloth', (-.05, 1.18, .28), (.17, .17, .72), (18, 58, 0), on=q); m.box('$skin', (.27, 1.05, .49), (.15, .13, .14), (18, 58, 0), on=q); q = m.j('sway', (.48, 0, .46), 'z', swing=1.6, rest=2, every=60); bass(m, q, .48, 0, .46)
def bars(m, on, y, z, n=8):
    for i in range(n): m.box('stripped_oak_wood' if i % 2 else 'stripped_spruce_wood', ((i-(n-1)/2)*.135, y, z), (.115, .05, .56-i*.036), on=on)
    [m.box('dark_oak_planks', (0, y-.06, z+s*.15), (n*.137, .06, .06), on=on) for s in S]
def rack(m, b):
    for i in range(7): m.box('stripped_oak_wood' if i % 2 else 'stripped_spruce_wood', (0, .74+i*.14, -.34), (.84-i*.07, .11, .05), on=b)
    [m.box('dark_oak_planks', (s*.17, 1.16, -.28), (.06, 1, .06), on=b) for s in S]
def mallets(m, l, r_, h, n=.42): [(m.box('stripped_birch_wood', (s*.34, h+.2-n/2, 0), (.035, n, .035), on=a), m.box('red_terracotta', (s*.34, h+.2-n, 0), (.09, .09, .09), on=a)) for s, a in ((1, l), (-1, r_))]
person('xylo_walker', '背著木琴的人 Carrying a xylophone', rack, hat='straw')
m = F('sit_xylo', '坐在地上敲木琴的人 Sitting with a xylophone', 6); b, l, r_ = folk(m, sit='floor', hat='straw', arm=(-60, -60), move=(13, 13), every=12, lean=6); bars(m, None, .34, .78); [m.box('dark_oak_planks', (s*.5, .15, .78), (.06, .3, .42)) for s in S]; mallets(m, l, r_, .13)
m = person('walk_xylo', '邊走邊敲木琴的人 Playing a xylophone on the move', lambda m, b: (reach(m, b, 1.16, .3), bars(m, b, 1, .62, 7), [m.box('brown_terracotta', (s*.2, 1.24, .3), (.05, .05, .5), (32, 0, 0), on=b) for s in S], [(m.box('stripped_birch_wood', (s*.24, 1.18, .56), (.035, .035, .34), (12, -s*16, 0), on=b), m.box('red_terracotta', (s*.19, 1.13, .74), (.09, .09, .09), on=b)) for s in S]), hat='straw', arms=False)
def keys(m, on, y, z, t=0, back=False):
    if back:
        m.box('polished_blackstone', (0, y, z), (.3, 1.1, .1), (0, 0, 24), on=on); m.box('white_concrete', (.05, y-.03, z-.055), (.15, .86, .02), (0, 0, 24), on=on); m.box('redstone_block', (-.1, y+.1, z-.055), (.05, .3, .02), (0, 0, 24), on=on); return
    m.box('polished_blackstone', (0, y, z), (1.16, .1, .36), (t, 0, 0), on=on); c, d = math.cos(math.radians(t)), math.sin(math.radians(t)); at = lambda x, u, w: (x, y+u*c-w*d, z+w*c+u*d)
    m.box('white_concrete', at(0, .055, -.07), (1.04, .03, .18), (t, 0, 0), on=on); [m.box('black_concrete', at(x*.13, .075, -.03), (.06, .03, .1), (t, 0, 0), on=on) for x in (-3, -2, 0, 1, 2)]; [m.box('redstone_block', at(x*.12-.34, .055, .11), (.07, .03, .06), (t, 0, 0), on=on) for x in range(3)]; m.box('shroomlight', at(.3, .055, .11), (.3, .03, .07), (t, 0, 0), on=on, glow=True)
person('keys_walker', '背著鍵盤的人 Carrying a keyboard', lambda m, b: keys(m, b, 1.12, -.32, back=True), hat='hood')
m = F('stand_keys', '站著彈鍵盤的人 Standing at a keyboard', 6); folk(m, sit=False, hat='hood', arm=(-56, -56), move=(9, 9), every=16, lean=6); keys(m, None, .98, .52, -8); [m.box('polished_basalt', (0, .48, .52+z), (.92, .06, .06), (0, 0, t), on=None) for t, z in ((44, .05), (-44, -.05))]
person('walk_keys', '邊走邊彈鍵盤的人 Playing a keyboard on the move', lambda m, b: (reach(m, b, 1.16, .26), keys(m, b, 1.02, .46, -14), [m.box('brown_terracotta', (s*.24, 1.26, .2), (.05, .05, .42), (34, 0, 0), on=b) for s in S]), hat='hood', arms=False)

# 來聽歌的人和貓
for hat in ('hair', 'straw', 'hood'):
    person(f'guest_{hat}', '路過的人 Passer-by', hat=hat)
    folk(F(f'guest_{hat}_stand', '停下來聽的人 Stopping to listen'), sit=False, hat=hat, arm=(-8, -8), move=(3, 3), every=60, lean=2)
    folk(F(f'guest_{hat}_clap', '拍手的人 Clapping', 4), sit=False, hat=hat, arm=(-82, -82), move=(16, 16), every=8, lean=3, ph=.5)
m = M('cat_sit', 10, '坐著的貓 Sitting cat', fur=['black_wool', 'orange_terracotta', 'white_wool', 'gray_wool', 'light_gray_terracotta']); m.box('$fur', (0, .22, -.04), (.24, .42, .28), (-14, 0, 0)); [m.box('$fur', (s*.07, .1, .13), (.07, .2, .08)) for s in S]; n = m.j('neck', (0, .42, .06), 'y', swing=16, every=130); ch(m, n) if 0 else None
m.box('$fur', (0, .53, .08), (.24, .22, .22), on=n); [m.box('$fur', (s*.08, .67, .06), (.07, .09, .05), on=n) for s in S]; [m.box('ochre_froglight', (s*.06, .55, .195), (.04, .04, .01), on=n, glow=True) for s in S]; m.box('pink_terracotta', (0, .5, .195), (.04, .03, .01), on=n); q = m.j('tail', (0, .06, -.2), 'y', swing=30, every=70); m.box('$fur', (0, .05, -.36), (.07, .07, .36), on=q)

# ---------- 動物過境 ----------
DEER = dict(fur=['brown_terracotta', 'packed_mud'])
def deer_head(big, horn):
    def f(m, n):
        m.box('$fur', (0, 1.5*big, .58*big), (.2*big, .62*big, .24*big), (24, 0, 0), on=n); m.box('$fur', (0, 1.8*big, .8*big), (.22*big, .24*big, .3*big), on=n); m.box('$fur', (0, 1.75*big, 1.0*big), (.13*big, .13*big, .18*big), on=n); m.box('black_terracotta', (0, 1.77*big, 1.1*big), (.08*big, .06*big, .03*big), on=n); [m.box('$fur', (s*.17*big, 1.93*big, .7*big), (.16*big, .07*big, .07*big), (0, 0, s*24), on=n) for s in S]
        if horn:
            for s in S: m.box('stripped_spruce_wood', (s*.19, 2.16, .66), (.055, .6, .055), (-12, 0, -s*30), on=n); m.box('stripped_spruce_wood', (s*.24, 2.36, .73), (.045, .36, .045), (40, 0, -s*20), on=n); m.box('stripped_spruce_wood', (s*.38, 2.54, .58), (.045, .4, .045), (-16, 0, -s*12), on=n); m.box('stripped_spruce_wood', (s*.44, 2.42, .6), (.045, .3, .045), (10, 0, -s*62), on=n)
    return f
def deer_tail(k): return lambda m: m.box('white_wool', (0, 1.08*k, -.6*k), (.12*k, .16*k, .08*k), (20, 0, 0))
beast('deer', '公鹿 Stag', '$fur', '$fur', (.46, .5, 1.14), .82, None, deer_head(1, True), beat=6, every=20, extra=deer_tail(1), stride=26, **DEER); beast('doe', '母鹿 Doe', '$fur', '$fur', (.42, .46, 1.04), .78, None, deer_head(.94, False), beat=6, every=18, extra=deer_tail(.94), stride=26, **DEER)
beast('fawn', '小鹿 Fawn', '$fur', '$fur', (.27, .29, .62), .5, None, deer_head(.6, False), beat=6, every=12, extra=lambda m: (deer_tail(.6)(m), [m.box('white_terracotta', (s*.137, .7+(i%2)*.07, -.2+i*.12), (.01, .04, .04)) for s in S for i in range(3)]), stride=28, **DEER)
def bear_head(k):
    def f(m, n): m.box('$fur', (0, 1.02*k, .92*k), (.5*k, .46*k, .42*k), on=n); m.box('packed_mud', (0, .93*k, 1.2*k), (.26*k, .22*k, .22*k), on=n); m.box('black_terracotta', (0, 1.0*k, 1.315*k), (.12*k, .07*k, .02*k), on=n); [m.box('$fur', (s*.19*k, 1.28*k, .86*k), (.14*k, .13*k, .08*k), on=n) for s in S]; [m.box('black_concrete', (s*.12*k, 1.09*k, 1.135*k), (.05*k, .05*k, .01*k), on=n) for s in S]
    return f
beast('bear', '熊 Bear', '$fur', '$fur', (.86, .76, 1.4), .5, None, bear_head(1), beat=10, every=36, extra=lambda m: m.box('$fur', (0, 1.24, .3), (.7, .2, .6)), stride=20, fur=['brown_terracotta', 'spruce_planks'] if 0 else ['brown_terracotta', 'gray_terracotta']); beast('bear_cub', '小熊 Bear cub', '$fur', '$fur', (.44, .4, .7), .26, None, bear_head(.56), beat=6, every=16, stride=26, fur=['brown_terracotta', 'gray_terracotta'])
def horse_h(m, n): m.box('$coat', (0, 1.72, .78), (.28, .8, .36), (30, 0, 0), on=n); m.box('$coat', (0, 2.1, 1.14), (.26, .3, .6), (24, 0, 0), on=n); m.box('$mane', (0, 1.88, .6), (.1, .82, .14), (30, 0, 0), on=n); [m.box('$coat', (s*.09, 2.32, .94), (.07, .15, .06), on=n) for s in S]
def horse_t(m): q = m.j('tail', (0, 1.5, -.76), 'x', swing=14, rest=16, every=18); m.box('$mane', (0, 1.16, -.84), (.13, .76, .13), (12, 0, 0), on=q)
COAT = dict(coat=['white_terracotta', 'brown_terracotta', 'packed_mud', 'gray_terracotta', 'light_gray_terracotta'], mane=['black_terracotta', 'brown_wool', 'light_gray_wool'])
beast('horse_run', '奔跑的野馬 Wild horse at a run', '$coat', '$coat', (.58, .6, 1.44), .9, None, horse_h, beat=4, every=12, extra=horse_t, stride=42, **COAT); beast('foal_run', '小馬 Foal', '$coat', '$coat', (.36, .36, .84), .68, None, lambda m, n: (m.box('$coat', (0, 1.16, .5), (.18, .48, .22), (30, 0, 0), on=n), m.box('$coat', (0, 1.4, .72), (.17, .2, .38), (24, 0, 0), on=n), m.box('$mane', (0, 1.26, .39), (.07, .46, .08), (30, 0, 0), on=n)), beat=4, every=10, stride=44, **COAT)
m = M('rabbit_run', 4, '逃跑的兔子 Rabbit on the run', fur=['packed_mud', 'light_gray_terracotta', 'white_wool']); f = m.j('hop', (0, 0, -.5), 'x', swing=20, rest=-12, every=10); m.box('$fur', (0, .22, -.02), (.2, .2, .36), (-8, 0, 0), on=f); m.box('$fur', (0, .35, .2), (.16, .16, .18), on=f); [m.box('$fur', (s*.05, .48, .1), (.05, .24, .04), (-38, 0, 0), on=f) for s in S]; m.box('white_wool', (0, .28, -.22), (.1, .1, .08), on=f); [m.box('$fur', (s*.08, .07, -.12), (.06, .12, .16), on=f) for s in S]
for i in range(3):
    m = M('starlings_'+'abc'[i], 6, '黃昏的鳥群 Starlings at dusk'); a = m.j('turn', (0, 0, 0), 'y', swing=58, every=150+i*22, phase=i*.3); b = m.j('fold', (0, 0, 0), 'z', swing=34, every=110+i*16, phase=i*.21, on='turn')
    c = m.j('left', (-1.4, 0, 0), 'x', swing=66, every=96+i*14, phase=.15, on='fold'); d = m.j('right', (1.4, 0, 0), 'x', swing=-66, every=104+i*12, phase=.4, on='fold')
    import random as _r; g = _r.Random(40+i)
    for n in range(16): x, y, z = (g.gauss(0, 2.1), g.gauss(0, .8), g.gauss(0, 1.5)); m.kite('black_terracotta' if n % 3 else 'gray_terracotta', (x, y, z), (.34, .05, .3), (g.uniform(-20, 20), g.uniform(0, 90), 0), on=c if x < -.7 else d if x > .7 else b)
m = M('bat', 4, '蝙蝠 Bat'); q = m.j('bob', (0, 0, 0), 'x', swing=10, every=14); m.box('black_terracotta', (0, 0, 0), (.13, .15, .24), on=q); m.box('black_terracotta', (0, .09, .15), (.13, .12, .12), on=q); [m.box('black_terracotta', (s*.05, .18, .14), (.04, .09, .03), on=q) for s in S]
for s in S: w = m.j('wing'+'LR'[s < 0], (s*.05, .04, 0), 'z', swing=s*52, every=8, on=q); m.box('gray_terracotta', (s*.25, .04, -.02), (.4, .025, .26), (0, s*10, 0), on=w)
m = M('salmon_leap', 4, '逆流跳起來的鮭魚 Salmon leaping upstream'); q = m.j('leap', (1.4, .2, 0), 'z', swing=36, rest=14, every=44); m.box('red_terracotta', (0, .2, 0), (.15, .24, .62), on=q); m.box('green_terracotta', (0, .19, .39), (.14, .19, .22), on=q); w = m.j('tail', (0, .2, -.3), 'y', swing=30, every=8, on=q); m.kite('red_terracotta', (0, .2, -.44), (.04, .3, .3), on=w); m.box('red_terracotta', (0, .35, -.02), (.03, .1, .2), on=q)
m = M('otter', 10, '仰著漂的水獺 Otter floating on its back'); f = m.j('bob', (0, .1, 0), 'x', swing=4, every=70); r2 = m.j('roll', (0, .1, 0), 'z', swing=7, every=110, on=f); m.box('brown_terracotta', (0, .1, 0), (.3, .22, .8), on=r2); m.box('packed_mud', (0, .19, .04), (.22, .08, .6), on=r2); m.box('brown_terracotta', (0, .2, .5), (.24, .22, .22), (-22, 0, 0), on=r2); m.box('smooth_sandstone', (0, .28, .44), (.15, .1, .1), on=r2); m.box('black_terracotta', (0, .335, .46), (.05, .03, .05), on=r2); m.box('brown_terracotta', (0, .1, -.58), (.12, .08, .42), (8, 0, 0), on=r2); [m.box('brown_terracotta', (s*.1, .22, -.36), (.09, .1, .14), on=r2) for s in S]
h = m.j('paws', (0, .22, .18), 'x', swing=14, every=22, on=r2); [m.box('brown_terracotta', (s*.09, .28, .22), (.07, .07, .16), on=h) for s in S]; m.box('white_terracotta', (0, .33, .26), (.12, .06, .1), on=h)

m = M('rocket', 4, '一支煙火 A firework rocket'); m.box('stripped_birch_wood', (0, .35, 0), (.07, .7, .07)); m.box('red_terracotta', (0, .85, 0), (.26, .6, .26)); m.box('white_terracotta', (0, .72, 0), (.27, .1, .27)); m.box('white_terracotta', (0, .98, 0), (.27, .1, .27)); m.box('gold_block', (0, 1.2, 0), (.2, .14, .2)); m.box('gold_block', (0, 1.32, 0), (.1, .12, .1)); m.box('ochre_froglight', (0, .5, 0), (.18, .1, .18), glow=True)

# 以前站在乾草和石頭上，現在直接站在地上
import re as _re
def lower(id, d):
    m = O[id]; f = lambda t: f'at {t[1]} {r(float(t[2])-d)} {t[3]}'; m.parts = [_re.sub(r'at (\S+) (\S+) ([^\s;]+)', f, p) for p in m.parts]
    m.joints = [(j[0], (j[1][0], j[1][1]-d, j[1][2]), *j[2:]) for j in m.joints]
# ---------- 奇幻世界 ----------
def dragon(id, note, skin, belly, web, eye, horn='bone_block'):
    m = M(id, 6, note); P = lambda b, at, size, turn=(0, 0, 0), on=None, glow=False: m.box(b, at, size, turn, on, glow)
    P(skin, (0, 0, -.3), (1.5, 1.4, 3.2)); P(skin, (0, .08, 1.35), (1.75, 1.65, 1.7), (-6, 0, 0)); P(skin, (0, -.02, -2.2), (1.2, 1.15, 1.3)); P(belly, (0, -.68, .1), (1.1, .3, 4.2))
    n = m.j('neck', (0, .3, 2), 'x', swing=5, rest=-4, every=80); P(skin, (0, .72, 2.75), (.95, 1, 1.6), (-34, 0, 0), n); P(belly, (0, .34, 2.95), (.62, .3, 1.5), (-34, 0, 0), n)
    q = m.j('neck2', (0, 1.2, 3.4), 'x', swing=6, rest=2, every=80, phase=-.12, on=n); P(skin, (0, 1.5, 3.9), (.74, .78, 1.5), (-22, 0, 0), q)
    h = m.j('head', (0, 1.75, 4.5), 'x', swing=5, rest=8, every=80, phase=-.24, on=q); P(skin, (0, 1.9, 5), (.98, .74, 1.1), on=h); P(skin, (0, 1.8, 5.95), (.64, .44, 1.05), on=h); P(horn, (0, 2.1, 6.25), (.14, .2, .2), (-20, 0, 0), h)
    j = m.j('jaw', (0, 1.6, 5.1), 'x', swing=7, rest=9, every=160, on=h); P(belly, (0, 1.5, 5.85), (.56, .16, 1.15), on=j)
    for s in S:
        P(eye, (s*.47, 2.02, 5.3), (.08, .16, .26), (0, 0, s*14), h, True); P(horn, (s*.34, 2.45, 4.3), (.18, .18, 1.2), (24, s*10, 0), h); P(horn, (s*.52, 2, 4.35), (.12, .12, .7), (8, s*30, 0), h)
        P(skin, (s*.72, -.62, -1.7), (.46, .95, .85), (38, 0, s*8)); P(skin, (s*.76, -.98, -2.3), (.3, .28, .95), (14, 0, 0)); P(skin, (s*.8, -.75, 1.35), (.32, .8, .4), (52, 0, s*6)); P(horn, (s*.8, -.98, .85), (.3, .12, .3))
        w = m.j('wing'+'LR'[s < 0], (s*.72, .7, 1.3), 'z', swing=s*30, rest=s*10, every=46); P(skin, (s*2.25, .72, 1.55), (3.2, .32, .36), (0, -s*8, 0), w); P(web, (s*2.25, .68, .15), (3.1, .07, 2.7), on=w); P(web, (s*1.3, .67, -1.4), (1.5, .06, .7), on=w)
        t = m.j('tip'+'LR'[s < 0], (s*3.75, .72, 1.7), 'z', swing=s*30, rest=-s*4, every=46, phase=-.16, on=w); P(skin, (s*5.3, .74, 1.35), (3.3, .22, .24), (0, s*14, 0), t); P(web, (s*4.65, .7, .3), (1.8, .06, 2.4), on=t); P(web, (s*6.05, .7, .2), (1.3, .06, 1.5), on=t); P(skin, (s*3.8, .72, .1), (.16, .16, 3.1), (0, s*3, 0), t); P(skin, (s*5.5, .73, -.15), (.13, .13, 2.3), (0, -s*8, 0), t); P(horn, (s*3.8, .82, 1.95), (.14, .14, .5), on=t)
    o = None
    for i, (z, w_, l) in enumerate(((-3.55, .82, 1.8), (-5.2, .58, 1.8), (-6.8, .38, 1.8))): o = m.j(f't{i}', (0, 0, z+.85), 'y', swing=9+i*3, every=100, phase=-.13*i, on=o); P(skin, (0, -.02-i*.04, z), (w_, w_*.95, l), on=o)
    m.kite(web, (0, -.1, -8.1), (1.5, .1, 1.7), on=o)
    for i, (z, y, k_) in enumerate(((1.4, 1.02, .5), (.4, .86, .56), (-.7, .82, .52), (-1.9, .7, .42))): P(horn if i % 2 else web, (0, y, z), (.12, k_, .5), (-32, 0, 0))
dragon('dragon_red', '紅龍 Red dragon', 'red_terracotta', 'smooth_sandstone', 'brown_terracotta', 'ochre_froglight'); dragon('dragon_green', '森林的綠龍 Green dragon', 'green_terracotta', 'mossy_cobblestone', 'brown_mushroom_block', 'ochre_froglight', 'dark_oak_planks')
dragon('dragon_frost', '雪山的冰龍 Frost dragon', 'packed_ice', 'calcite', 'snow_block', 'sea_lantern', 'blue_ice'); dragon('dragon_black', '黑龍 Black dragon', 'black_terracotta', 'gray_terracotta', 'polished_blackstone', 'shroomlight', 'polished_basalt')

def pinions(m, y, z, root, mem, tip, a, b, chord, sw, every):
    """羽毛翅膀：裡外兩節，外節的羽毛散開"""
    for s in S:
        w = m.j('wing'+'LR'[s < 0], (s*root, y, z), 'z', swing=s*sw, rest=s*8, every=every); m.box(mem, (s*(root+a/2), y, z+chord*.32), (a, .2, chord*.36), on=w); m.box(mem, (s*(root+a/2), y-.03, z-chord*.12), (a*.96, .1, chord*.62), on=w)
        t = m.j('tip'+'LR'[s < 0], (s*(root+a), y, z), 'z', swing=s*sw*.9, every=every, phase=-.15, on=w); m.box(mem, (s*(root+a+b*.4), y, z+chord*.26), (b*.85, .15, chord*.36), (0, s*8, 0), on=t)
        for i in range(4): m.box(tip, (s*(root+a+b*(.12+i*.24)), y-.03, z-chord*(.2-i*.05)), (b*.2, .06, chord*(.72-i*.1)), (0, -s*(4+i*9), 0), on=t)
def griffin(id, note, rider=None):
    m = M(id, 6, note, coat=['brown_terracotta', 'yellow_terracotta', 'packed_mud'], cloth=['red_terracotta', 'blue_terracotta', 'green_terracotta'])
    m.box('$coat', (0, 0, -.35), (.95, .95, 2.1)); m.box('white_terracotta', (0, .14, .85), (1.02, 1.05, .95), (-16, 0, 0)); m.box('$coat', (0, -.02, -1.35), (.85, .85, .5))
    n = m.j('neck', (0, .4, 1.1), 'x', swing=5, every=60); m.box('white_wool', (0, .78, 1.45), (.62, .95, .62), (32, 0, 0), on=n); m.box('white_wool', (0, 1.2, 1.85), (.64, .56, .72), on=n); m.box('yellow_terracotta', (0, 1.16, 2.35), (.26, .26, .4), on=n); m.box('yellow_terracotta', (0, 1, 2.5), (.2, .2, .14), on=n)
    for s in S:
        m.box('black_concrete', (s*.325, 1.28, 2.02), (.02, .1, .12), on=n); m.box('white_wool', (s*.22, 1.54, 1.6), (.12, .32, .14), (-24, 0, -s*8), on=n)
        m.box('yellow_terracotta', (s*.32, -.68, .95), (.2, .75, .2), (34, 0, 0)); m.box('black_terracotta', (s*.32, -.98, .75), (.28, .1, .36)); m.box('$coat', (s*.34, -.55, -1.25), (.32, .7, .5), (36, 0, 0)); m.box('$coat', (s*.34, -.84, -1.75), (.22, .22, .62), (12, 0, 0))
    t = m.j('tail', (0, .1, -1.5), 'y', swing=16, every=70); m.box('$coat', (0, .02, -2.2), (.13, .13, 1.5), (8, 0, 0), on=t); m.box('dark_oak_planks', (0, -.12, -3), (.3, .3, .46), on=t)
    pinions(m, .5, .35, .42, '$coat', 'white_terracotta', 1.7, 2.1, 1.7, 34, 34)
    if rider:
        m.box('$cloth', (0, .52, -.3), (1.06, .12, .95)); m.box('iron_block', (0, 1.08, -.28), (.52, .66, .32)); m.box('$cloth', (0, 1.02, -.1), (.36, .6, .05)); m.box('iron_block', (0, 1.62, -.24), (.42, .44, .42)); m.box('black_concrete', (0, 1.63, -.02), (.3, .07, .03)); m.box('$cloth', (0, 1.95, -.34), (.1, .26, .36), (-20, 0, 0))
        for s in S: m.box('gray_terracotta', (s*.55, .3, -.2), (.2, .66, .28), (-14, 0, 0)); m.box('iron_block', (s*.34, 1.12, .02), (.17, .17, .56), (-10, 0, 0))
        m.box('stripped_oak_wood', (.52, 1.75, -.1), (.07, 3, .07), (12, 0, 0)); f = m.j('flag', (.52, 2.9, -.25), 'y', swing=20, rest=6, every=24); m.box('$cloth', (.52, 2.8, -.8), (.04, .6, 1), on=f)
griffin('griffin', '獅鷲 Griffin'); griffin('griffin_rider', '騎著獅鷲的騎士 Knight on a griffin', True)

m = M('pegasus', 6, '天馬 Pegasus', mane=['light_gray_wool', 'smooth_sandstone', 'light_blue_terracotta']); m.box('white_concrete', (0, 0, 0), (.72, .78, 1.75)); n = m.j('neck', (0, .3, .75), 'x', swing=6, every=26); m.box('white_concrete', (0, .72, 1.08), (.36, 1.05, .46), (26, 0, 0), on=n); m.box('white_concrete', (0, 1.2, 1.5), (.36, .4, .78), (18, 0, 0), on=n); m.box('light_gray_wool', (0, 1.08, 1.9), (.3, .3, .16), (18, 0, 0), on=n); m.box('$mane', (0, .88, .82), (.14, 1.05, .28), (26, 0, 0), on=n); m.box('$mane', (0, 1.44, 1.4), (.14, .14, .4), (18, 0, 0), on=n)
for s in S:
    m.box('white_concrete', (s*.12, 1.5, 1.24), (.09, .2, .08), on=n); m.box('black_concrete', (s*.185, 1.25, 1.5), (.02, .09, .1), on=n)
    for z in S: q = m.j('leg'+'LR'[s < 0]+'FB'[z < 0], (s*.24, -.3, z*.66), 'x', swing=z*34, rest=-z*14, every=26, phase=.08*s); m.box('white_concrete', (s*.24, -.68, z*.66), (.2, .8, .22), on=q); m.box('light_gray_wool', (s*.24, -1.12, z*.66), (.22, .16, .24), on=q)
t = m.j('tail', (0, .25, -.9), 'x', swing=10, rest=-34, every=40); m.box('$mane', (0, -.2, -1), (.2, 1.05, .22), on=t); pinions(m, .38, .1, .34, 'white_wool', 'white_concrete', 1.4, 1.9, 1.4, 36, 26)

m = M('phoenix', 6, '鳳凰 Phoenix'); m.box('orange_terracotta', (0, 0, 0), (.62, .6, 1.4), glow=True); m.box('red_terracotta', (0, -.16, .3), (.5, .5, .9), glow=True); n = m.j('neck', (0, .2, .6), 'x', swing=8, every=40); m.box('orange_terracotta', (0, .55, .9), (.3, .85, .32), (30, 0, 0), on=n, glow=True); m.box('shroomlight', (0, .98, 1.16), (.34, .32, .42), on=n, glow=True); m.box('gold_block', (0, .92, 1.5), (.12, .12, .34), (10, 0, 0), on=n, glow=True)
for i in range(3): m.box('ochre_froglight', (0, 1.28+i*.05, 1.06-i*.16), (.05, .42, .07), (-24-i*20, 0, 0), on=n, glow=True)
for s in S: m.box('black_concrete', (s*.175, 1.03, 1.24), (.02, .07, .07), on=n)
for i, x in enumerate((-1, 0, 1)):
    t = m.j(f'tail{i}', (x*.1, 0, -.6), 'x', swing=9, every=50, phase=i*.13); m.box('red_terracotta', (x*.3, -.05, -1.6), (.2, .06, 2.1), (0, x*9, 0), on=t, glow=True); m.box('shroomlight', (x*.62, -.05, -2.95), (.28, .07, .9), (0, x*12, 0), on=t, glow=True); m.kite('ochre_froglight', (x*.76, -.05, -3.6), (.42, .06, .7), (0, x*12, 0), on=t, glow=True)
for s in S:
    w = m.j('wing'+'LR'[s < 0], (s*.28, .2, .15), 'z', swing=s*36, rest=s*8, every=30); m.box('red_terracotta', (s*1.05, .2, .45), (1.6, .16, .42), on=w, glow=True); m.box('orange_terracotta', (s*1.05, .18, 0), (1.5, .09, .7), on=w, glow=True)
    t = m.j('tip'+'LR'[s < 0], (s*1.8, .2, .2), 'z', swing=s*32, every=30, phase=-.15, on=w); [m.box(('red_terracotta', 'orange_terracotta', 'shroomlight', 'ochre_froglight')[i], (s*(2.05+i*.4), .18, .15-i*.02), (.36, .07, 1.35-i*.2), (0, -s*(4+i*9), 0), on=t, glow=True) for i in range(4)]

m = M('sky_castle', 40, '浮空城 Castle in the sky', roof=['blue_terracotta', 'red_terracotta', 'cyan_terracotta']); K = 'stone_bricks'
m.box('grass_block', (0, 0, 0), (9, 1, 8)); m.box('grass_block', (1.2, .05, .4), (7.4, .9, 10)); m.box('stone', (0, -1.4, 0), (7.6, 1.9, 7.4), (0, 8, 0)); m.box('stone', (.5, -3.1, .2), (5.2, 1.8, 5), (0, 24, 0)); m.box('andesite', (.2, -4.7, .1), (3, 1.7, 2.8), (0, 40, 0)); m.box('andesite', (.4, -6, 0), (1.3, 1.5, 1.3), (0, 12, 0)); m.box('stone', (-3, -1.7, 2), (2.4, 1.8, 2.2), (0, 30, 8)); m.box('stone', (3.4, -1.9, -2), (2.2, 2, 2.4), (0, 50, -8))
m.box(K, (0, 2, -.6), (3.4, 3.2, 3)); m.box(K, (0, 4.2, -.6), (2.4, 1.6, 2.2))
for i, (x, z, r_, t_) in enumerate(((-2.9, 2.4, .75, 3.6), (2.9, 2.4, .75, 3.6), (-2.9, -2.6, .75, 4.2), (2.9, -2.6, .75, 4.2), (0, -.6, .9, 8.2))):
    if i < 4: m.box(K, (x, .4+t_/2, z), (r_*2, t_, r_*2))
    else: m.box(K, (x, 6.2, z), (1.5, 2.6, 1.5))
    m.box('smooth_stone', (x, .4+t_-.1 if i < 4 else 7.45, z), (r_*2+.3, .3, r_*2+.3)); y = .4+t_ if i < 4 else 7.6; m.box('$roof', (x, y+.45, z), (r_*1.9, .8, r_*1.9)); m.box('$roof', (x, y+1.15, z), (r_*1.2, .8, r_*1.2)); m.box('$roof', (x, y+1.8, z), (r_*.5, .8, r_*.5))
for s in S: m.box(K, (s*2.9, 1.5, -.1), (.5, 2.1, 3.6)); m.box(K, (s*1.75, 1.5, 2.4), (1.2, 2.1, .5)); m.box('ochre_froglight', (s*.8, 2.6, .92), (.34, .6, .05), glow=True); m.box('ochre_froglight', (s*2.9, 2.6, 3.16), (.28, .5, .05), glow=True)
m.box(K, (0, 2.35, 2.4), (2.4, .7, .6)); m.box('dark_oak_planks', (0, 1.25, 2.4), (1.2, 1.6, .2)); m.box('ochre_froglight', (0, 5.9, .16), (.36, .6, .05), glow=True)
f = m.j('flag', (0, 10.6, -.6), 'y', swing=22, every=40); m.box('stripped_oak_wood', (0, 10.6, -.6), (.1, 1.6, .1)); m.box('$roof', (.65, 10.95, -.6), (1.2, .7, .06), on=f)
m.box('oak_leaves[persistent=true]', (3.6, 1.2, .4), (1.4, 1.3, 1.4)); m.box('oak_leaves[persistent=true]', (-3.8, 1, .3), (1.1, 1, 1.2)); m.box('light_blue_terracotta', (4.55, -1.6, 1.4), (.1, 3.6, .8), (0, 0, 3)); m.box('white_wool', (4.7, -4, 1.4), (.14, 1.6, .5), (0, 0, 3))

m = M('broom_witch', 10, '騎掃帚的女巫 Witch on a broom', cloth=['purple_terracotta', 'black_wool', 'green_terracotta'], skin=SKIN); f = m.j('sway', (0, 0, 0), 'z', swing=7, every=60); m.box('stripped_oak_wood', (0, 0, .1), (.09, .09, 2.6), (-5, 0, 0), on=f); m.box('hay_block', (0, -.14, -1.5), (.32, .32, .8), (-5, 0, 0), on=f); m.box('hay_block', (0, -.17, -1.95), (.44, .4, .3), (-5, 0, 0), on=f)
m.box('$cloth', (0, .42, -.2), (.5, .74, .34), (12, 0, 0), on=f); m.box('$cloth', (0, .12, .14), (.52, .24, .7), on=f); m.box('$skin', (0, .98, -.06), (.4, .42, .4), on=f); m.box('$skin', (0, .92, .2), (.1, .14, .16), on=f); m.box('orange_terracotta', (0, .9, -.24), (.5, .5, .14), on=f); m.box('black_wool', (0, 1.2, -.06), (.96, .07, .96), (-4, 0, 0), on=f); m.box('black_wool', (0, 1.42, -.1), (.46, .4, .46), (-8, 0, 0), on=f); m.box('black_wool', (0, 1.74, -.2), (.28, .4, .28), (-24, 0, 0), on=f); m.box('black_wool', (0, 1.98, -.38), (.14, .34, .14), (-52, 0, 0), on=f); m.box('gold_block', (0, 1.28, .13), (.16, .1, .04), on=f)
c = m.j('cape', (0, .72, -.36), 'x', swing=12, rest=38, every=20, on=f); m.box('$cloth', (0, .32, -.4), (.6, .95, .06), on=c); q = m.j('lamp', (0, .02, 1.25), 'x', swing=16, every=30, on=f); m.box('lantern', (0, -.22, 1.25), (.6, .6, .6), on=q, glow=True)
for s in S: m.box('$cloth', (s*.3, .5, .16), (.14, .16, .62), (28, -s*10, 0), on=f); m.box('black_terracotta', (s*.17, -.16, .4), (.15, .5, .18), (-16, 0, 0), on=f)

m = M('treant', 10, '樹人 Treant', leaf=['oak_leaves', 'azalea_leaves', 'flowering_azalea_leaves']); W = 'oak_wood'
for s in S: q = m.j('leg'+'LR'[s < 0], (s*.42, 1.5, 0), 'x', swing=s*16, every=60); m.box(W, (s*.44, .8, 0), (.52, 1.7, .56), (0, 0, s*4), on=q); m.box(W, (s*.5, .16, .16), (.72, .32, 1), on=q); m.box('mossy_cobblestone', (s*.5, .34, .4), (.5, .12, .36), on=q)
b = m.j('sway', (0, 1.4, 0), 'z', swing=2.5, every=60); m.box(W, (0, 2.5, 0), (1.35, 2.3, 1.05), on=b); m.box(W, (0, 3.75, .04), (1.1, .9, .95), on=b); m.box('dark_oak_planks', (0, 2.95, .56), (.62, .13, .06), (0, 0, 4), on=b); m.box('stripped_oak_wood', (0, 3.3, .62), (.18, .4, .3), on=b); m.box('hanging_roots', (0, 2.55, .62), (.9, .9, .3), (180, 0, 0), on=b); m.box('moss_block', (.36, 3.95, .3), (.5, .2, .5), on=b)
for s in S:
    m.box('ochre_froglight', (s*.3, 3.45, .53), (.2, .16, .06), (0, 0, -s*12), on=b, glow=True); m.box(W, (s*.3, 3.62, .56), (.36, .12, .14), (0, 0, -s*14), on=b)
    a = m.j('arm'+'LR'[s < 0], (s*.7, 3.3, 0), 'x', swing=-s*18, rest=4, every=60, on=b); m.box(W, (s*1.02, 2.6, .1), (.4, 1.7, .42), (0, 0, s*14), on=a); m.box(W, (s*1.24, 1.5, .24), (.32, 1, .34), (-14, 0, 0), on=a); [m.box('stripped_oak_wood', (s*1.24+x*.14, .9, .4), (.09, .5, .09), (-14, 0, x*14), on=a) for x in (-1, 0, 1)]; m.box('$leaf', (s*.95, 3.5, 0), (.8, .5, .8), on=a)
m.box('$leaf', (0, 4.7, 0), (2.6, 1.3, 2.4), on=b); m.box('$leaf', (.3, 5.5, -.1), (1.7, .9, 1.6), (0, 30, 0), on=b); m.box('$leaf', (-.9, 4.3, .3), (1.1, .8, 1.2), (0, 20, 0), on=b); q = m.j('bird', (.9, 5.4, .6), 'y', swing=50, every=90, on=b); m.box('light_blue_concrete_powder', (.9, 5.45, .6), (.2, .2, .34), on=q); m.box('light_blue_concrete_powder', (.9, 5.62, .74), (.17, .17, .17), on=q); m.box('orange_terracotta', (.9, 5.6, .86), (.05, .05, .1), on=q)

m = M('stone_giant', 10, '石巨人 Stone giant'); R1, R2 = 'cobblestone', 'mossy_cobblestone'
for s in S: q = m.j('leg'+'LR'[s < 0], (s*.55, 1.7, 0), 'x', swing=s*15, every=70); m.box(R1, (s*.58, 1.15, 0), (.8, 1.1, .85), (0, s*6, 0), on=q); m.box(R2, (s*.6, .35, .1), (.95, .75, 1.15), on=q)
b = m.j('sway', (0, 1.6, 0), 'z', swing=2, every=70); m.box(R1, (0, 2.1, 0), (1.7, .9, 1.1), on=b); m.box(R2, (0, 3.15, .02), (2.3, 1.5, 1.4), (4, 0, 0), on=b); m.box('stone', (0, 3.1, .72), (1.1, .8, .12), (4, 0, 0), on=b); m.box('grass_block', (-.55, 3.98, -.1), (1.1, .28, 1.2), (0, 0, 5), on=b); m.box('azalea', (-.75, 4.45, -.2), (.7, .7, .7), on=b); m.box('oxeye_daisy', (-.25, 4.4, .2), (.6, .6, .6), on=b)
h = m.j('head', (0, 3.9, .3), 'y', swing=14, every=200, on=b); m.box('stone', (.25, 4.25, .45), (.95, .85, .9), on=h); m.box(R1, (.25, 4.62, .55), (1.1, .24, .95), on=h); [m.box('sea_lantern', (.25+s*.24, 4.3, .92), (.18, .13, .05), on=h, glow=True) for s in S]
for s in S: a = m.j('arm'+'LR'[s < 0], (s*1.25, 3.6, 0), 'x', swing=-s*16, every=70, on=b); m.box(R1, (s*1.55, 3.35, 0), (.85, .9, .9), (0, 0, -s*8), on=a); m.box('stone', (s*1.65, 2.4, .05), (.62, 1.2, .66), on=a); m.box(R2, (s*1.68, 1.4, .12), (.85, 1, .9), on=a)

def armour(m, b, plume=True):
    m.box('iron_block', (0, 1.68, .06), (.47, .5, .56), on=b); m.box('black_concrete', (0, 1.7, .345), (.32, .06, .02), on=b); m.box('$cloth', (0, 1.02, .165), (.34, .8, .03), on=b); m.box('gold_block', (0, 1.16, .19), (.14, .14, .02), (0, 0, 45), on=b); [m.box('iron_block', (s*.34, 1.36, 0), (.22, .2, .34), on=b) for s in S]
    if plume: m.box('$cloth', (0, 2.02, -.08), (.09, .3, .4), (-18, 0, 0), on=b)
def shield(m, b): m.box('$cloth', (-.42, 1.02, .22), (.08, .62, .48), (0, -18, 0), on=b); m.box('gold_block', (-.47, 1.06, .23), (.03, .2, .2), (45, -18, 0), on=b)
KN = ['red_terracotta', 'blue_terracotta', 'green_terracotta']
def kn1(m, b): armour(m, b); shield(m, b); m.box('stripped_oak_wood', (.36, 1.6, .24), (.06, 3, .06), (4, 0, 0), on=b); f = m.j('flag', (.36, 2.85, .3), 'y', swing=18, every=28, on=b); m.box('$cloth', (.36, 2.68, -.12), (.04, .7, .8), on=f); m.box('gold_block', (.36, 2.7, -.12), (.06, .22, .22), (45, 0, 0), on=f)
def kn2(m, b): armour(m, b, False); shield(m, b); m.box('iron_block', (.36, 1.62, .42), (.07, 1.05, .12), (8, 0, 0), on=b); m.box('gold_block', (.36, 1.1, .36), (.08, .07, .34), (8, 0, 0), on=b); m.box('dark_oak_planks', (.36, .97, .34), (.07, .22, .08), (8, 0, 0), on=b)
person('knight_banner', '拿旗子的騎士 Knight with a banner', kn1, cloth=KN); person('knight', '巡邏的騎士 Knight on patrol', kn2, cloth=KN)

def beard(m, b, c): m.box(c, (0, 1.36, .24), (.36, .5, .16), on=b); m.box(c, (0, 1.12, .28), (.22, .3, .1), on=b)
def helm(m, b): m.box('iron_block', (0, 1.92, .02), (.48, .22, .48), on=b); [m.box('bone_block', (s*.32, 2.06, .02), (.1, .32, .1), (0, 0, -s*24), on=b) for s in S]
def dw1(m, b): beard(m, b, 'orange_terracotta'); helm(m, b); m.box('stripped_oak_wood', (.3, 1.5, -.12), (.07, 1.5, .07), (-24, 0, 0), on=b); m.box('iron_block', (.3, 2.08, -.4), (.08, .12, .8), (-24, 0, 0), on=b)
def dw2(m, b): beard(m, b, 'white_wool'); helm(m, b); lamp(m, b)
def dw3(m, b):
    beard(m, b, 'brown_wool'); helm(m, b); m.box('spruce_planks', (0, .72, 1.15), (.8, .42, 1)); m.box('dark_oak_planks', (0, .3, 1.5), (.12, .56, .56)); [m.box('stripped_oak_wood', (s*.36, .82, .55), (.07, .07, 1.1)) for s in S]
    for x, y, z, c in ((-.18, 1, 1, 'amethyst_block'), (.18, 1, 1.3, 'gold_block'), (.12, 1.02, .92, 'raw_gold_block'), (-.14, 1.02, 1.36, 'emerald_block')): m.box(c, (x, y, z), (.3, .3, .3), (20, 40*x*5, 12), glow=c == 'amethyst_block')
DW = ['brown_terracotta', 'green_terracotta', 'red_terracotta']
person('dwarf_pick', '扛鎬子的矮人 Dwarf with a pickaxe', dw1, cloth=DW); person('dwarf_lamp', '提燈的矮人 Dwarf with a lantern', dw2, cloth=DW); person('dwarf_cart', '推寶石車的矮人 Dwarf with a barrow of gems', dw3, cloth=DW)

def wiz(m, b):
    m.box('$cloth', (0, .55, 0), (.62, .95, .46), on=b); m.box('$cloth', (0, .14, 0), (.72, .2, .56), on=b); m.box('gold_block', (0, .74, .24), (.5, .07, .03), on=b); m.box('white_wool', (0, 1.3, .25), (.36, .62, .14), on=b); m.box('white_wool', (0, .95, .28), (.22, .34, .09), on=b); m.box('white_wool', (0, 1.72, -.14), (.46, .42, .2), on=b)
    m.box('$cloth', (0, 1.92, .02), (.94, .07, .94), on=b); m.box('$cloth', (0, 2.14, 0), (.46, .4, .46), on=b); m.box('$cloth', (0, 2.48, -.06), (.3, .4, .3), (-12, 0, 0), on=b); m.box('$cloth', (0, 2.78, -.18), (.15, .36, .15), (-34, 0, 0), on=b); m.box('gold_block', (.08, 2.2, .235), (.12, .12, .02), (0, 0, 45), on=b); m.box('gold_block', (-.12, 2.08, .235), (.08, .08, .02), (0, 0, 45), on=b)
    m.box('stripped_dark_oak_wood', (.42, 1.2, .3), (.07, 2.4, .07), on=b); [m.box('stripped_dark_oak_wood', (.42+s*.12, 2.48, .3), (.06, .34, .06), (0, 0, -s*22), on=b) for s in S]; m.box('amethyst_block', (.42, 2.56, .3), (.2, .28, .2), (0, 45, 0), on=b, glow=True)
    for i, (x, y, z, c) in enumerate(((-.95, 1.7, .2, 'red_terracotta'), (.2, 2.2, -.95, 'green_terracotta'), (-.7, 1.2, -.7, 'blue_terracotta'))): q = m.j(f'book{i}', (0, y, 0), 'y', swing=38, every=90+i*22, phase=i*.3); r3 = m.j(f'tilt{i}', (x, y, z), 'z', swing=14, every=50, phase=i*.4, on=q); m.box(c, (x, y, z), (.42, .1, .32), on=r3); m.box('white_concrete', (x, y+.01, z+.02), (.38, .07, .31), on=r3)
person('wizard', '帶著飛書的法師 Wizard with books in tow', wiz, cloth=['blue_terracotta', 'purple_terracotta', 'cyan_terracotta'])

m = M('fairy', 4, '小精靈 Fairy', glow=['ochre_froglight', 'verdant_froglight', 'pearlescent_froglight']); m.box('$glow', (0, 0, 0), (.09, .2, .08), glow=True); m.box('smooth_sandstone', (0, .15, 0), (.1, .1, .1), glow=True); m.box('$glow', (0, .22, -.01), (.11, .05, .11), glow=True)
for s in S: q = m.j('wing'+'LR'[s < 0], (s*.03, .06, -.05), 'y', swing=s*44, rest=s*18, every=6); m.kite('white_stained_glass', (s*.17, .13, -.06), (.32, .012, .24), (90, 0, s*24), on=q, glow=True); m.kite('white_stained_glass', (s*.13, -.04, -.06), (.22, .012, .16), (90, 0, -s*24), on=q, glow=True)
m = M('wisp', 6, '鬼火 Will-o-the-wisp', fire=['sea_lantern', 'verdant_froglight', 'light_blue_concrete_powder']); f = m.j('lick', (0, 0, 0), 'z', swing=16, every=18); m.box('$fire', (0, 0, 0), (.24, .24, .24), (0, 45, 0), glow=True); m.box('$fire', (0, .18, 0), (.17, .24, .17), (0, 20, 0), on=f, glow=True); g = m.j('lick2', (0, .28, 0), 'x', swing=22, every=14, on=f); m.box('$fire', (0, .38, 0), (.1, .24, .1), on=g, glow=True)

# 原版遊戲裡已經有的動物不用
for id in 'dog sheep llama_pack fox rabbit_run horse_run foal_run bat salmon_leap cat cat_sit wolf_howl rooster frog chicken_fly muffled_dog'.split(): O.pop(id, None)

HEAD = '''# 每個東西長什麼樣子，用方塊拼的  What things look like, built from blocks
# 每一片寫成：方塊; at 左右 上下 前後; size 寬 高 長; turn 轉幾度（x y z）; kite 壓成菱形; glow 自己發亮; on 哪個關節
# Each piece: block; at x y z; size x y z; turn degrees x y z; kite makes a diamond; glow is always bright; on names a joint
# 面向 z 的正方向。$名字 是從 colors 裡隨機挑一個，item: 開頭是用物品
# Everything faces +z. $name picks at random from colors, and item: uses an item instead of a block
# joints 會來回擺：pivot 轉的中心、axis 軸、swing 幅度、rest 平常的角度、every 幾 tick 擺一次、phase 先後
# joints swing to and fro: pivot, axis, swing in degrees, rest angle, every so many ticks, phase
'''
# 一個檔案一類，跟 events 資料夾同名：先看是哪個檔案的事件在用。樂手在 players
import os, io, yaml as _y
RES = 'src/main/resources/'; NAMES = ('sky', 'weather', 'wildlife', 'small', 'road', 'traces', 'days', 'stage', 'sounds', 'moods', 'nether', 'end', 'fantasy')
WORDS = {f: set(_re.findall(r'[\w]+', open(f'{RES}events/{f}.yml').read())) for f in NAMES}; PLAYERS = set(_y.safe_load(open(RES+'advanced.yml'))['players'])
TITLES = dict(sky='天上的  In the sky', weather='天氣  Weather', wildlife='大一點的動物  Larger animals', small='小動物  Small animals', road='路上的人和動物  On the road', traces='留下來的東西  Things left behind', days='節日  Special days',
 stage='舞台  The stage', sounds='聲音的來源  Where sounds come from', moods='氣氛  Moods', fantasy='奇幻世界  Fantasy', nether='地獄  The Nether', end='終界  The End', players='樂手  Musicians', other='其他  Others')
def group(id): return 'players' if id in PLAYERS or any(id == 'sit_'+p for p in PLAYERS) else next((f for f in NAMES if id in WORDS[f]), 'other')
FILES = {}
for id, m in O.items():
    o = FILES.setdefault(group(id), io.StringIO())
    o.write(f"\n{id}:  # {m.note}\n  beat: {m.beat}\n")
    if m.colors: o.write('  colors:\n' + ''.join(f"    {k}: [{', '.join(v)}]\n" for k, v in m.colors.items() if any('$'+k in p for p in m.parts)))
    if m.joints: o.write('  joints:\n' + ''.join('    %s: {%s}\n' % (a, ', '.join(x for x in (f'in: {n}' if n else '', f'pivot: "{v3(p)}"', f'axis: "{ax}"', f'swing: {r(float(sw))}', f'rest: {r(float(re))}' if re else '', f'every: {ev}', f'phase: {r(float(ph))}' if ph else '') if x)) for a, p, ax, sw, re, ev, ph, n in m.joints))
    o.write('  parts:\n' + ''.join(f'    - "{p}"\n' for p in m.parts))
os.makedirs(RES+'models', exist_ok=True)
for f, o in FILES.items(): open(f'{RES}models/{f}.yml', 'w').write(f'# {TITLES[f]}\n# 寫法和範例看 example.yml  How to write one: see example.yml\n' + o.getvalue())
open(RES+'models/example.yml', 'w').write(HEAD + '''#
# 一個檔案可以寫一種或很多種，檔名隨便取，也可以自己開子資料夾。最外層的名字就是代號
# A file can hold one or many. Name files as you like, use subfolders if it helps. The outermost name is the id
# 改壞了：把整個 models 資料夾刪掉再打 /event reload，內建的會全部回來
# Broke something? Delete the whole models folder and type /event reload to get the built-in ones back
# 新增：複製下面這段到新的檔案，改代號，把 enabled 改成 true，再打 /event reload
# To add one: copy the block below into a new file, change the id, set enabled to true, then /event reload

my_balloon:
  enabled: false
  beat: 10
  colors:
    ball: [red_wool, yellow_wool, light_blue_wool]
  parts:
    - "$ball; at 0 1.2 0; size 0.5 0.6 0.5"
    - "white_wool; at 0 0.5 0; size 0.03 0.8 0.03"
''')
print({f: o.getvalue().count('  beat:') for f, o in FILES.items()})
print(len(O), 'models', sum(len(m.parts) for m in O.values()), 'pieces', max((len(m.parts), k) for k, m in O.items()))
