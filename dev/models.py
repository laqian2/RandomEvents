"""產生 src/main/resources/models.yml。改造型改這裡。Writes models.yml; edit shapes here."""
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
m = M('litter', 10, '坐在轎子上的雞 Chicken on a litter'); f = m.j('sway', (0, 1.5, 0), 'z', swing=3, every=40)
m.box('red_wool', (0, 1.5, 0), (1.1, .16, 1.1), on=f); m.box('gold_block', (0, 1.42, 0), (1.2, .06, 1.2), on=f); [m.box('stripped_oak_wood', (s*.5, 1.4, 0), (.08, .08, 4.4), on=f) for s in S]
m.box('white_wool', (0, 1.82, 0), (.44, .44, .6), on=f); m.box('white_wool', (0, 2.18, .32), (.24, .4, .2), on=f); m.box('orange_terracotta', (0, 2.2, .46), (.2, .1, .14), on=f); m.box('red_terracotta', (0, 2.07, .44), (.1, .12, .08), on=f); m.box('gold_block', (0, 2.43, .32), (.28, .1, .24), on=f)
m = M('scarecrow', 10, '下班的稻草人 Scarecrow going home'); f = m.j('hop', (0, 0, 0), 'z', swing=9, every=20)
m.box('stripped_oak_wood', (0, .8, 0), (.12, 1.7, .12), on=f); m.box('stripped_oak_wood', (0, 1.25, 0), (1.5, .1, .1), on=f); m.box('brown_wool', (0, 1.15, 0), (.6, .7, .3), on=f); m.box('carved_pumpkin[facing=south]', (0, 1.8, 0), (.5, .5, .5), on=f); m.box('hay_block', (0, 2.08, 0), (.8, .07, .8), on=f); m.box('hay_block', (0, 2.18, 0), (.4, .16, .4), on=f); m.box('spruce_planks', (.72, .95, 0), (.12, .34, .44), on=f)
m = M('snowman', 10, '自己走路的雪人 Snowman on the move'); f = m.j('hop', (0, 0, 0), 'z', swing=7, every=20); m.box('snow_block', (0, .42, 0), (.86, .8, .86), on=f); m.box('snow_block', (0, 1.08, 0), (.66, .6, .66), on=f); m.box('snow_block', (0, 1.58, 0), (.5, .46, .5), on=f); m.box('orange_terracotta', (0, 1.56, .36), (.09, .09, .3), on=f); [m.box('coal_block', (s*.12, 1.66, .25), (.07, .07, .03), on=f) for s in S]; [m.box('stripped_oak_wood', (s*.55, 1.2, 0), (.6, .05, .05), (0, 0, s*28), on=f) for s in S]; m.box('red_terracotta', (0, 1.34, 0), (.6, .12, .6), on=f)

# ---------- 走路的動物 ----------
def beast(id, note, body, leg, size, legs, col, head, beat=10, every=24, extra=None, **c):
    m = M(id, beat, note, **c); w, h, l = size
    for s in S:
        for z in S:
            q = m.j('leg'+'LR'[s < 0]+'FB'[z < 0], (s*w*.32, legs, z*l*.34), 'x', swing=s*z*24, every=every); m.box(leg, (s*w*.32, legs/2, z*l*.34), (w*.24, legs, w*.24), on=q)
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
    h = .5 if sit else .74
    for s in S:
        if sit: m.box('$pants', (s*.13, h, .24), (.22, .22, .56)); m.box('$pants', (s*.13, .25, .44), (.2, .5, .2))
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
m = M('rooster', 10, '公雞 Rooster'); m.box('hay_block', (0, .5, 0), (1, 1, 1), (0, 20, 0)); q = m.j('neck', (0, 1.4, .12), 'x', swing=14, rest=-10, every=60); m.box('brown_terracotta', (0, 1.34, 0), (.34, .34, .5)); m.box('orange_terracotta', (0, 1.6, .22), (.2, .4, .2), on=q); m.box('red_terracotta', (0, 1.86, .22), (.05, .14, .22), on=q); m.box('red_terracotta', (0, 1.58, .34), (.08, .12, .05), on=q); m.box('yellow_terracotta', (0, 1.7, .36), (.08, .07, .12), on=q); [m.box('green_terracotta', (0, 1.55+i*.05, -.3-i*.07), (.06, .42, .14), (-28-i*18, 0, 0)) for i in range(3)]; [m.box('yellow_terracotta', (s*.08, 1.08, 0), (.04, .18, .04)) for s in S]
m = M('woodpecker', 4, '啄木鳥 Woodpecker'); m.box('stripped_oak_log', (0, 1.2, 0), (.56, 2.4, .56), (0, 12, 2)); m.box('oak_log', (.08, .2, .05), (.8, .4, .8), (0, 30, 0)); m.box('stripped_oak_wood', (.4, 1.75, 0), (.6, .12, .12), (0, 0, 24)); q = m.j('peck', (0, 1.58, .34), 'x', swing=16, rest=-4, every=8); m.box('black_concrete', (0, 1.68, .42), (.15, .36, .16), (-14, 0, 0), on=q); m.box('white_concrete', (0, 1.66, .36), (.12, .26, .1), (-14, 0, 0), on=q); m.box('black_concrete', (0, 1.94, .46), (.14, .13, .16), on=q); m.box('red_terracotta', (0, 2.03, .47), (.1, .08, .16), on=q); m.box('gray_concrete', (0, 1.94, .34), (.03, .03, .14), on=q)
m = M('wolf_howl', 20, '嚎叫的狼 Howling wolf', fur=['light_gray_terracotta', 'light_gray_wool', 'gray_wool']); m.box('stone', (0, .25, 0), (1.5, .6, 1.7), (0, 22, 0)); m.box('andesite', (.4, .2, -.4), (1.2, .5, 1.1), (0, 50, 0)); [m.box('$fur', (s*.14, .85, .28), (.13, .62, .13)) for s in S]; m.box('$fur', (0, .92, -.12), (.4, .42, .8), (-34, 0, 0)); m.box('$fur', (0, .68, -.4), (.42, .3, .42)); q = m.j('howl', (0, 1.25, .26), 'x', swing=9, rest=-46, every=100); m.box('$fur', (0, 1.36, .32), (.34, .34, .32), on=q); m.box('$fur', (0, 1.32, .58), (.16, .16, .26), on=q); m.box('black_concrete', (0, 1.37, .72), (.07, .07, .04), on=q); [m.box('$fur', (s*.11, 1.58, .24), (.09, .14, .06), on=q) for s in S]; m.box('$fur', (0, .66, -.76), (.14, .14, .46), (18, 0, 0))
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
m = M('aurora', 20, '極光 Aurora')
for c, (off, up, n) in enumerate(((0, 0, 11), (12, 6, 9))):
    for i in range(n):
        z = (i-(n-1)/2)*5; a = i*.75+c*2; x = off+math.sin(a)*4; q = m.j(f'c{c}{i}', (x, up, z), 'y', swing=6, rest=math.degrees(math.atan(math.cos(a)*3/5)), every=260, phase=-i*.09); h = 13+math.sin(i*1.7+c)*4
        m.box('green_stained_glass', (x, up+1.5, z), (.08, 1.8, 5.7), on=q, glow=True); m.box('ice', (x, up+2.4+h/2, z), (.08, h, 5.7), on=q, glow=True)

o = open('src/main/resources/models.yml', 'w')
o.write('''# 每個東西長什麼樣子，用方塊拼的  What things look like, built from blocks
# 每一片寫成：方塊; at 左右 上下 前後; size 寬 高 長; turn 轉幾度（x y z）; kite 壓成菱形; glow 自己發亮; on 哪個關節
# Each piece: block; at x y z; size x y z; turn degrees x y z; kite makes a diamond; glow is always bright; on names a joint
# 面向 z 的正方向。$名字 是從 colors 裡隨機挑一個，item: 開頭是用物品
# Everything faces +z. $name picks at random from colors, and item: uses an item instead of a block
# joints 會來回擺：pivot 轉的中心、axis 軸、swing 幅度、rest 平常的角度、every 幾 tick 擺一次、phase 先後
# joints swing to and fro: pivot, axis, swing in degrees, rest angle, every so many ticks, phase
''')
for id, m in O.items():
    o.write(f"\n{id}:  # {m.note}\n  beat: {m.beat}\n")
    if m.colors: o.write('  colors:\n' + ''.join(f"    {k}: [{', '.join(v)}]\n" for k, v in m.colors.items() if any('$'+k in p for p in m.parts)))
    if m.joints: o.write('  joints:\n' + ''.join('    %s: {%s}\n' % (a, ', '.join(x for x in (f'in: {n}' if n else '', f'pivot: "{v3(p)}"', f'axis: "{ax}"', f'swing: {r(float(sw))}', f'rest: {r(float(re))}' if re else '', f'every: {ev}', f'phase: {r(float(ph))}' if ph else '') if x)) for a, p, ax, sw, re, ev, ph, n in m.joints))
    o.write('  parts:\n' + ''.join(f'    - "{p}"\n' for p in m.parts))
o.close(); print(len(O), 'models', sum(len(m.parts) for m in O.values()), 'pieces', max((len(m.parts), k) for k, m in O.items()))
