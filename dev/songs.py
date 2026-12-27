"""產生 songs.yml。改曲子改這裡，再跑一次。python3 dev/songs.py 資料夾 會另外做出試聽的 mp3（音色是模擬的，要有 numpy 和 ffmpeg）。
曲子都是版權已經過期的老曲子、民謠，或這個插件原創的。每一段都會核對小節拍數、音域和長度。"""
import re, sys, os
N = dict(c=0, d=2, e=4, f=5, g=7, a=9, b=11)
# 每種樂器最低的音，往上兩個八度。piano 會照音高自己換 bass、harp、bell
LOW = dict(bass=30, didgeridoo=30, guitar=42, harp=54, trumpet=54, iron_xylophone=54, flute=66, bell=78, chime=78, xylophone=78)
DRUMS = ('basedrum', 'snare', 'hat')
SONGS = {}
def midi(s): m = re.fullmatch(r'([a-g])([#b]?)(\d)', s); return 12*(int(m[3])+1)+N[m[1]]+{'#': 1, 'b': -1, '': 0}[m[2]]
def size(text): return sum(float(w.split(':')[1]) if ':' in w else 1 for w in text.split() if w != '|' and w[0] != '@')
def song(id, name, beat, bar, *parts, up=0, months=None):
    """parts: (樂器, 音量, 音符)。bar 是一小節幾拍，有 | 的地方會核對"""
    total = set()
    # 吉他伴奏超出音域的音翻一個八度
    parts = [(i, v, re.sub(r'([a-g][#b]?)(\d)', lambda m: m[1]+str(int(m[2])+(midi(m[0])+up < LOW[i])-(midi(m[0])+up > LOW[i]+24)), t) if i == 'guitar' else t) for i, v, t in parts]
    for ins, vol, text in parts:
        bars = [size(b) for b in text.split('|')]
        for i, b in enumerate(bars[1:-1], 1): assert abs(b-bar) < 1e-6, (id, ins, i, b, text.split('|')[i])
        total.add(round(size(text), 3))
        for w in text.split():
            p = w.split(':')[0]
            if p in '|.' or p[0] in '@x': continue
            for q in p.split('+'):
                m = midi(q)+up; lo, hi = (30, 102) if ins == 'piano' else (LOW[ins], LOW[ins]+24); assert lo <= m <= hi, (id, ins, q, m, lo, hi)
    assert max(total)-min(total) <= bar, (id, total)
    SONGS[id] = dict(name=name, beat=beat, up=up, months=months, parts=parts)
def seq(p, names, table): return ' | '.join(p(table[n]) for n in names.split())
def x(s, *notes): return s.format(*notes)

def brass(vol, text, up=0):
    """伴奏分給兩個人：單音給大號，和弦給第二支喇叭"""
    def fold(q, lo):
        o = int(q[-1])
        while midi(q[:-1]+str(o))+up < lo: o += 1
        while midi(q[:-1]+str(o))+up > lo+24: o -= 1
        return q[:-1]+str(o)
    low, high = [], []
    for w in text.split():
        p, _, l = w.partition(':'); l = ':'+l if l else ''
        if w == '|' or p[0] in '.@': low.append(w); high.append(w)
        elif '+' in p: low.append('.'+l); high.append('+'.join(fold(q, 54) for q in p.split('+'))+l)
        else: low.append(fold(p, 30)+l); high.append('.'+l)
    return ('didgeridoo', vol, ' '.join(low)), ('trumpet', vol-.2, ' '.join(high))

# ---------- 鋼琴 ----------
G = 'd3 a2 b2 f#2 g2 d2 g2 a2'.split(); CH = ['d4 f#4 a4', 'a3 c#4 e4', 'b3 d4 f#4', 'f#4 a3 c#4', 'b3 d4 g4', 'a3 d4 f#4', 'b3 d4 g4', 'a3 c#4 e4']
V = ['f#5:2 e5:2 d5:2 c#5:2 b4:2 a4:2 b4:2 c#5:2', 'd5+f#5:2 c#5+e5:2 b4+d5:2 a4+c#5:2 g4+b4:2 f#4+a4:2 g4+b4:2 e4+c#5:2',
 'd4 f#4 a4 g4 f#4 d4 f#4 e4 d4 b3 d4 a4 g4 b4 a4 g4',
 'f#4:.5 d4:.5 e4:.5 c#5:.5 d5:.5 f#5:.5 a5:.5 a4:.5 b4:.5 g4:.5 a4:.5 f#4:.5 d4:.5 d5:.5 d5:.75 c#5:.25 b4:.5 c#5:.5 d5:.5 b4:.5 a4:.5 f#4:.5 g4:.5 a4:.5 g4:.5 b4:.5 d5:.5 b4:.5 c#5:.5 a4:.5 c#5:.5 e5:.5',
 'a5:.5 f#5:.25 g5:.25 a5:.5 f#5:.25 g5:.25 a5:.25 a4:.25 b4:.25 c#5:.25 d5:.25 e5:.25 f#5:.25 g5:.25 f#5:.5 d5:.25 e5:.25 f#5:.5 f#4:.25 g4:.25 a4:.25 b4:.25 a4:.25 g4:.25 a4:.25 f#4:.25 g4:.25 a4:.25 '
 'g4:.5 b4:.25 a4:.25 g4:.5 f#4:.25 e4:.25 f#4:.25 e4:.25 d4:.25 e4:.25 f#4:.25 g4:.25 a4:.25 b4:.25 g4:.5 b4:.25 a4:.25 b4:.5 c#5:.25 d5:.25 a4:.25 b4:.25 c#5:.25 d5:.25 e5:.25 f#5:.25 g5:.25 a5:.25',
 'a5:1.5 f#5:.5 e5:1.5 c#5:.5 d5:1.5 b4:.5 c#5:1.5 a4:.5 b4:1.5 g4:.5 a4:1.5 d5:.5 g4 b4 c#5 e5', 'f#5:2 e5:2 d5:2 c#5:2 b4:2 a4:2 b4:2 c#5:2']
def can(i): return ' '.join((lambda c: f'.:.5 {c[0]}:.5 {c[1]}:.5 {c[2]}:.5' if i in (0, 1, 2, 6) else f'. {c[0]}+{c[1]}')(c.split()) for c in CH)
song('canon', '卡農 帕海貝爾 | Canon in D, Pachelbel', 12, 16, ('harp', 3, '.:16 | '+' | '.join(V)+' | d5+f#5:4'),
     ('harp', 2, ' | '.join(can(i) for i in range(8))+' | d4:.25 f#4:.25 a4:3.5'), ('bass', 2, ' | '.join([' '.join(g+':2' for g in G)]*8)+' | d2:4'), up=-3)

M = '.:3 | .:3 | .:3 | .:3 | . f#5 a5 | g5 f#5 c#5 | b4 c#5 d5 | a4:3 | f#4:3 | .:3 | .:3 | .:3 | . f#5 a5 | g5 f#5 c#5 | b4 c#5 d5 | a4:3 | c#5:3 | f#5:3 | e4:3 | .:3 | .:3 '
A = {'g': 'g2 b3+d4+f#4:2', 'd': 'd2 a3+c#4+f#4:2', 'f': 'f#2 a3+c#4+f#4:2', 'b': 'b1 b3+d4+f#4:2', 'e': 'e2 b3+e4+g4:2', 'E': 'd3 d4+f#4+a4:2', 'z': 'd2+a3+d4+f#4:3'}
song('gymnopedie', '吉諾佩第一號 薩提 | Gymnopedie No. 1, Satie', 17, 3, ('piano', 3, M+'| '+M.split('.:3 | .:3 | .:3 | .:3 | ', 1)[1]+'| d4+a4:3'), ('piano', 2, seq(lambda t: t, 'g d g d '*4+'f b e e E '+'g d g d '*3+'f b e e E z', A)))

P = '''c4 e4 g4 c5 e5|c4 d4 a4 d5 f5|b3 d4 g4 d5 f5|c4 e4 g4 c5 e5|c4 e4 a4 e5 a5|c4 d4 f#4 a4 d5|b3 d4 g4 d5 g5|b3 c4 e4 g4 c5|a3 c4 e4 g4 c5|d3 a3 d4 f#4 c5|g3 b3 d4 g4 b4|g3 bb3 e4 g4 c#5|f3 a3 d4 a4 d5|f3 ab3 d4 f4 b4|e3 g3 c4 g4 c5|e3 f3 a3 c4 f4|d3 f3 a3 c4 f4|g2 d3 g3 b3 f4|c3 e3 g3 c4 e4|c3 g3 bb3 c4 e4|f2 f3 a3 c4 e4|f#2 c3 a3 c4 eb4|ab2 f3 b3 c4 d4|g2 f3 g3 b3 d4|g2 e3 g3 c4 e4|g2 d3 g3 c4 f4|g2 d3 g3 b3 f4|g2 eb3 a3 c4 f#4|g2 e3 g3 c4 g4|g2 d3 g3 c4 f4|g2 d3 g3 b3 f4|c2 c3 g3 bb3 e4'''
def pre(l): a, b, c, d, e = l.split(); return ' '.join([a, b, c, d, e, c, d, e]*2)
song('prelude', 'C 大調前奏曲 巴哈 | Prelude in C, Bach', 3, 16, ('piano', 3, ' | '.join(pre(l) for l in P.split('|'))+' | c2 c3 f3 a3 c4 f4 c4 a3 c4 a3 f3 a3 f3 d3 f3 d3 | c2 b2 g4 b4 d5 f5 d5 b4 d5 b4 g4 b4 d4 f4 e4 d4 | c2+c3+e4+g4+c5:16'))

R1 = 'e5 d#5 e5 b4 d5 c5 | a4:2 . c4 e4 a4 | b4:2 . e4 g#4 b4 | c5:2 . e4 e5 d#5 | e5 d#5 e5 b4 d5 c5 | a4:2 . c4 e4 a4 | b4:2 . e4 c5 b4 | '
B1 = 'e5:3 g4 f5 e5 | d5:3 f4 e5 d5 | c5:3 e4 d5 c5 | b4:2 . e4 e5 . | . e5 e6 . . d#5 | e5 d#5 e5 d#5 e5 d#5 | '
AM, EM, CM, GM = 'a2 e3 a3 .:3', 'e2 e3 g#3 .:3', 'c3 g3 c4 .:3', 'g2 g3 b3 .:3'
La = f'.:6 | {AM} | {EM} | {AM} | .:6 | {AM} | {EM} | '; Lb = f'{CM} | {GM} | {AM} | e2 e3 e4 .:3 | .:6 | .:6 | '
song('elise', '給愛麗絲 貝多芬 | Fur Elise, Beethoven', 5, 6, ('piano', 3, 'e5 d#5 | '+R1+'a4:2 .:2 e5 d#5 | '+R1+'a4:2 . b4 c5 d5 | '+B1+R1+'a4:2 . b4 c5 d5 | '+B1+R1+'a4:6'),
     ('piano', 2, '.:2 | '+La+AM+' | '+La+AM+' | '+Lb+La+AM+' | '+Lb+La+'a2 e3 a3:4'))

Ma = 'd5 g4:.5 a4:.5 b4:.5 c5:.5 | d5 g4 g4 | e5 c5:.5 d5:.5 e5:.5 f#5:.5 | g5 g4 g4 | c5 d5:.5 c5:.5 b4:.5 a4:.5 | b4 c5:.5 b4:.5 a4:.5 g4:.5 | '
Mb = 'b5 g5:.5 a5:.5 b5:.5 g5:.5 | a5 d5:.5 e5:.5 f#5:.5 d5:.5 | g5 e5:.5 f#5:.5 g5:.5 d5:.5 | c#5 b4:.5 c#5:.5 a4 | a4:.5 b4:.5 c#5:.5 d5:.5 e5:.5 f#5:.5 | g5 f#5 e5 | f#5 a4 c#5 | d5:3 | d5 g4:.5 f#4:.5 g4 | e5 g4:.5 f#4:.5 g4 | d5 c5 b4 | a4:.5 g4:.5 f#4:.5 g4:.5 a4 | d4:.5 e4:.5 f#4:.5 g4:.5 a4:.5 b4:.5 | c5 b4 a4 | b4:.5 d5:.5 g4 f#4 | g4:3'
Mc = Ma+'f#4 g4:.5 a4:.5 b4:.5 g4:.5 | a4:3 | '+Ma+'a4 b4:.5 a4:.5 g4:.5 f#4:.5 | g4:3 | '
Lc = 'g3:2 a3 | b3:3 | c4:3 | b3:3 | a3:3 | g3:3 | d4 b3 g3 | d4 d3:.5 c4:.5 b3:.5 a3:.5 | b3:2 a3 | g3 b3 g3 | c4:3 | b3 c4:.5 b3:.5 a3:.5 g3:.5 | a3:2 f#3 | g3:2 b3 | c4 d4 d3 | g3:2 g2 | '
Ld = 'g3:3 | f#3:3 | e3 g3 e3 | a3:2 a2 | a3:3 | b3 d4 c#4 | d4 f#3 a3 | d4 d3 c4 | b3:2 b3 | c4:2 c4 | b3 a3 g3 | d4:3 | d3:2 f#3 | e3 g3 f#3 | g3 b2 d3 | g3 d3 g2'
song('minuet', 'G 大調小步舞曲 佩佐爾德 | Minuet in G, Petzold', 10, 3, ('piano', 3, '| '+Mc+Mc+Mb), ('piano', 2, '| '+Lc+Lc+Ld))

O1 = 'e4 e4 f4 g4 | g4 f4 e4 d4 | c4 c4 d4 e4 | '; O2 = 'd4 d4 e4 c4 | d4 e4:.5 f4:.5 e4 c4 | d4 e4:.5 f4:.5 e4 d4 | c4 d4 g3:2 | '
def oct(s, k): return re.sub(r'([a-g][#b]?)(\d)', lambda m: m[1]+str(int(m[2])+k), s)
OA = O1+'e4:1.5 d4:.5 d4:2 | '+O1+'d4:1.5 c4:.5 c4:2 | '; OB = O2+O1+'d4:1.5 c4:.5 c4:2 | '
al = lambda t: ' '.join(f'{q}:.5' for q in t.split()); AL = {'C': al('c3 g3 e3 g3 c3 g3 e3 g3'), 'G': al('g2 g3 d3 g3 g2 g3 d3 g3'), 'x': al('c3 g3 e3 g3 g2 g3 d3 g3'), 'y': al('g2 g3 d3 g3 c3 g3 e3 g3'), 'z': al('a2 e3 a2 e3 d3 a3 g2 g3')}
W1 = 'C G C x C G C y '; W2 = 'G G G z C G C y '
song('ode', '快樂頌 貝多芬 | Ode to Joy, Beethoven', 10, 4, ('piano', 3, '| '+OA+OB+oct(OA, 1)+oct(OB, 1)+'c5+e5:4'), ('piano', 2, '| '+seq(lambda t: t, W1+W2+W1+W2, AL)+' | c2+c3+g3:4'))

F1 = 'g4 e4:.5 g4:.5 c5:2 | a4 c5 g4:2 | g4 c4:.5 d4:.5 e4 d4:.5 c4:.5 | d4:4 | '; F2 = 'g4 e4:.5 g4:.5 c5:1.5 b4:.5 | a4 c5 g4:2 | g4 d4:.5 e4:.5 f4:1.5 b3:.5 | c4:4 | '
F3 = 'a4 c5 c5:2 | b4 a4:.5 b4:.5 c5:2 | a4:.5 b4:.5 c5:.5 a4:.5 a4:.5 g4:.5 e4:.5 c4:.5 | d4:4 | '
FL = {'C': al('c3 g3 c4 g3 e3 g3 c4 g3'), 'F': al('f2 c3 f3 c3 c3 g3 c4 g3'), 'G': al('g2 d3 g3 d3 b2 d3 g3 d3'), 'H': al('g2 d3 g3 d3 c3 g3 c4 g3'), 'f': al('f2 c3 f3 a3 f2 c3 f3 a3')}
song('farewell', '送別（夢見家和母親） 奧德威 | Dreaming of Home and Mother, Ordway', 14, 4, ('piano', 3, '.:4 | '+F1+F2+F3+F2+F3+oct(F2, 1)+'c4+e4+c5:4'), ('piano', 2, seq(lambda t: t, 'C C F C G C F G C f H F G C F G C f H F G C F G C', FL)+' | c2 g2 c3:2'))

song('after_the_snow', '雪停之後（原創） | After the Snow, original', 13, 5, ('piano', 3, '.:5 | .:5 | . . e5:3 | b4:2 f#4:3 | . . g4 a4 e4 | d4:5 | . . e5:2 g5 | f#5:3 b4:2 | a4 . c#5:3 | .:5 | . b5:2 a5:2 | e5:5 | . g5:2 f#5:2 | c#5:5 | . e5 d5 b4 a4 | f#4:5 | . . e5:3 | b4:2 f#4:3 | . . a4 b4 d4 | e4:5 | .:3 b5:2 | e4+b4:5'),
     ('piano', 2, seq(lambda t: t, 'a b a b c d a b e e c d f e g b a b g c a', {'a': 'e2 b2 g3 d4:2', 'b': 'd2 a2 f#3 e4:2', 'c': 'c3 g3 b3 e4:2', 'd': 'g2 d3 b3 a3:2', 'e': 'a2 e3 c#4 b3:2', 'f': 'e3 b3 g4 d4:2', 'g': 'c2 g2 e3 d4:2'})+' | e2+b2+g3:5'))
S1 = 'g4:1.5 a4:.5 g4 | e4:3 | '
SN = S1*2+'d5:2 d5 | b4:3 | c5:2 c5 | g4:3 | '+'a4:2 a4 | c5:1.5 b4:.5 a4 | g4:1.5 a4:.5 g4 | e4:3 | '*2+'d5:2 d5 | f5:1.5 d5:.5 b4 | c5:3 | e5:3 | c5 g4 e4 | g4:1.5 f4:.5 d4 | c4:3 | .:3 | '
SL = dict(C=al('c3 g3 c4 e4 c4 g3'), G=al('g2 d3 g3 b3 g3 d3'), F=al('f2 c3 f3 a3 f3 c3')); SC = 'C C C C G G C C F F C C F F C C G G C C C G C C '
song('silent_night', '平安夜 葛魯伯 | Silent Night, Gruber', 14, 3, ('piano', 3, '| '+SN+SN+'c4+e4+c5:3'), ('piano', 2, '| '+seq(lambda t: t, SC*2, SL)+' | c2+g2+c3:3'), months=[12])

# ---------- 笛子 ----------
A1 = 'c5:2 d5 e5:1.5 f#5:.5 e5 | d5:2 b4 g4:1.5 a4:.5 b4 | '; GV = A1+'c5:2 a4 a4:1.5 g#4:.5 a4 | b4:2 g#4 e4:2 a4 | '+A1+'c5:1.5 b4:.5 a4 g#4:1.5 f#4:.5 g#4 | a4:6 | '
Bq = 'd5:2 b4 g4:1.5 a4:.5 b4 | '; GC = 'g5:3 g5:1.5 f#5:.5 e5 | '+Bq+'c5:2 a4 a4:1.5 g#4:.5 a4 | b4:2 g#4 e4:3 | g5:3 g5:1.5 f#5:.5 e5 | '+Bq+'c5:1.5 b4:.5 a4 g#4:1.5 f#4:.5 g#4 | '
TR = {'Am': 'a2 e3 a3 c4 a3 e3', 'G': 'g2 d3 g3 b3 g3 d3', 'E': 'e2 b2 e3 g#3 e3 b2', 'C': 'c3 e3 g3 c4 g3 e3', 'AE': 'a2 e3 a3 e2 b2 e3'}
song('greensleeves', '綠袖子 英國民謠 | Greensleeves, English traditional', 8, 6, ('flute', 3, '.:6 | .:5 a4 | '+GV+GC+'a4:5 a4 | '+GV+GC+'a4:6'), ('guitar', 2, seq(lambda t: t, 'Am Am '+'Am G Am E Am G AE Am C G Am E C G AE Am '*2, TR)+' | a2 e3 a3 c4:3'), up=5)
SF = 'a4:2 a4 | e5:2 e5 | b4:1.5 c5:.5 b4 | a4:3 | . e5 g5 | a5:2 g5 | e5 f#5 d5 | e5:3 | .:2 a5 | a5:2 a5 | g5:2 e5 | e5 d5 c5 | b4:1 g4:2 | a4:2 e5 | d5:2 c5 | b4 a4 g4 | a4:3 | .:3 | '
SG = {'A': 'a2 e3 a3', 'G': 'g2 d3 g3', 'C': 'c3 g3 c4', 'D': 'd3 a3 d4', 'E': 'e2 b2 e3'}
song('scarborough', '史卡博羅市集 英國民謠 | Scarborough Fair, English traditional', 12, 3, ('flute', 3, '.:3 | .:3 | '+SF+SF+'a4:3'), ('guitar', 2, seq(lambda t: t, 'A A '+'A A G A C A D A A A G C G A G G A A '*2, SG)+' | a2+e3+a3:3'), up=2)
def ten(s): return s
J = 'e5 e5:.5 g5:.5 a5:.5 c6:.5 c6:.5 a5:.5 | g5 g5:.5 a5:.5 g5:2 | '*2+'g5 g5 g5 e5:.5 g5:.5 | a5 a5 g5:2 | e5 d5:.5 e5:.5 g5 e5:.5 d5:.5 | c5 c5:.5 d5:.5 c5:2 | e5:.5 d5:.5 c5:.5 e5:.5 d5:1.5 e5:.5 | g5 a5:.5 c6:.5 g5:2 | d5 e5:.5 g5:.5 d5:.5 e5:.5 c5:.5 a4:.5 | g4:2 a4 c5 | d5:1.5 e5:.5 c5:.5 d5:.5 c5:.5 a4:.5 | g4:4 | '
JL = {'C': 'c3 g3 c4:2', 'G': 'g2 d3 g3:2', 'A': 'a2 e3 a3:2', 'D': 'd3 a3 d4:2', 'F': 'f2 c3 f3:2'}
song('jasmine', '茉莉花 中國民謠 | Jasmine Flower, Chinese traditional', 13, 4, ('flute', 3, '.:4 | '+J+J+'g4:4'), ('guitar', 2, seq(lambda t: t, 'C '+'C G C G C F C C D C D G D G '*2, JL)+' | g2 d3 g3:2'))
SK = 'a4 a4 b4:2 | a4 a4 b4:2 | a4 b4 c5 b4 | a4 b4:.5 a4:.5 f4:2 | e4 c4 e4 f4 | e4 e4:.5 c4:.5 b3:2 | a4 b4 c5 b4 | a4 b4:.5 a4:.5 f4:2 | e4 c4 e4 f4 | e4 e4:.5 c4:.5 b3:2 | a4 a4 b4:2 | a4 a4 b4:2 | e4 f4 b4:.5 a4:.5 f4 | e4:4 | '
KT = {'a': 'a2:2 e3 a3', 'f': 'f2:2 c3 f3', 'e': 'e2:2 b2 e3', 'c': 'e2 b2:.5 c3:.5 e3 b2'}
song('sakura', '櫻花 日本民謠 | Sakura, Japanese traditional', 13, 4, ('flute', 3, '.:4 | '+SK+'.:4 | '+SK+'e4:4'), ('guitar', 2, seq(lambda t: t, 'c '+'a a f f a e f f a e a a f c '+'c '+'a a f f a e f f a e a a f e', KT)+' | e2 b2 e3:2'), up=7)
AU = 'c5:1.5 c5:.5 c5 e5 | d5:1.5 c5:.5 d5 e5 | c5:1.5 c5:.5 e5 g5 | a5:3 a5 | g5:1.5 e5:.5 e5 c5 | d5:1.5 c5:.5 d5 e5 | c5:1.5 a4:.5 a4 g4 | c5:3 a5 | g5:1.5 e5:.5 e5 c5 | d5:1.5 c5:.5 d5 a5 | g5:1.5 e5:.5 e5 g5 | a5:3 c6 | g5:1.5 e5:.5 e5 c5 | d5:1.5 c5:.5 d5 e5 | c5:1.5 a4:.5 a4 g4 | '
AC = {'C': 'c3 g3 c4 g3', 'G': 'g2 d3 g3 d3', 'F': 'f2 c3 f3 c3', 'x': 'f2 c3 g2 d3'}
song('auld_lang_syne', '驪歌（友誼萬歲） 蘇格蘭民謠 | Auld Lang Syne, Scottish traditional', 11, 4, ('flute', 3, '.:3 g4 | '+AU+'c5:3 g4 | '+AU+'c5:4'), ('guitar', 2, seq(lambda t: t, 'C '+'C G C F C G x C C G C F C G x C '*2, AC)+' | c3+g3+c4:4'))
AG = 'g4:2 b4:.5 g4:.5 | b4:2 a4 | g4:2 e4 | d4:2 d4 | g4:2 b4:.5 g4:.5 | b4:2 a4 | d5:3 | .:2 b4 | d5:2 b4:.5 g4:.5 | b4:2 a4 | g4:2 e4 | d4:2 d4 | g4:2 b4:.5 g4:.5 | b4:2 a4 | g4:3 | '
AT = {'G': 'g2 d3 g3', 'C': 'c3 g3 c4', 'D': 'd3 a3 d4', 'E': 'e2 b2 e3'}
song('amazing_grace', '奇異恩典 美國聖詩 | Amazing Grace, American traditional', 13, 3, ('flute', 3, '.:2 d4 | '+AG+'.:2 d4 | '+AG+'.:3 | g4:3'), ('guitar', 2, seq(lambda t: t, 'G '+'G G C G G E D D G G C G E D G G '*2, AT)+' | g2+d3+g3:3'), up=5)

# ---------- 音樂盒 ----------
BR = 'g5:2 e5:.5 e5:.5 | g5:2 e5:.5 g5:.5 | c6 b5:1.5 a5:.5 | a5 g5 d5:.5 e5:.5 | f5 d5 d5:.5 e5:.5 | f5:2 d5:.5 f5:.5 | b5:.5 a5:.5 g5 b5 | c6:2 c5:.5 c5:.5 | c6:2 a5:.5 f5:.5 | g5:2 e5:.5 c5:.5 | f5 g5 a5 | g5:2 c5:.5 c5:.5 | c6:2 a5:.5 f5:.5 | g5:2 e5:.5 c5:.5 | f5 e5 d5 | '
BC = {'C': 'c4 e4+g4 e4+g4', 'G': 'g3 d4+f4 d4+f4', 'F': 'f3 a3+c4 a3+c4'}
song('lullaby', '搖籃曲 布拉姆斯 | Lullaby, Brahms', 13, 3, ('chime', 2.6, '.:2 e5:.5 e5:.5 | '+BR+'c5:2 e5:.5 e5:.5 | '+BR+'@17 c5:3'), ('iron_xylophone', 1.8, seq(lambda t: t, 'C '+'C C C C G G G C F C G C F C G C '+'C C C C G G G C F C G C F C G', BC)+' | @17 c4+e4+g4:3'), up=7)
SW = 'f#5:2 b4:.5 c#5:.5 d5:.5 e5:.5 | f#5:1.5 d5:.5 f#5:1.5 d5:.5 | f#5:1.5 b4:.5 d5:.5 b4:.5 g4:.5 d5:.5 | b4:2 e5:.5 d5:.5 c#5:.5 b4:.5 | f#5:2 b4:.5 c#5:.5 d5:.5 e5:.5 | f#5:1.5 d5:.5 f#5:1.5 d5:.5 | f#5:1.5 b4:.5 d5:.5 b4:.5 g4:.5 d5:.5 | b4:4 | '
ST = {'b': al('b3 d4 f#4 d4 b3 d4 f#4 d4'), 'g': al('b3 d4 g4 d4 b3 d4 g4 d4'), 'e': al('b3 d4 f#4 d4 g3 b3 e4 b3')}
song('swan_lake', '天鵝湖 柴可夫斯基 | Swan Lake, Tchaikovsky', 12, 4, ('chime', 2.6, '.:4 | '+oct(SW, 0)+oct(SW, 1)+'.:4 | '+SW+'@17 b4:4'), ('iron_xylophone', 1.8, oct(seq(lambda t: t, 'b '+'b b g e b b g b '*2+'b '+'b b g e b b g b', ST)+' | @17 b3+d4+f#4:4', -1)), up=12)
TW = 'c5 c5 g5 g5 | a5 a5 g5:2 | f5 f5 e5 e5 | d5 d5 c5:2 | '; TM = 'g5 g5 f5 f5 | e5 e5 d5:2 | '*2
TV = 'd5:.25 c5:.25 b4:.25 c5:.25 b4:.25 c5:.25 b4:.25 c5:.25 a5:.25 g5:.25 f#5:.25 g5:.25 f#5:.25 g5:.25 f#5:.25 g5:.25 | g#5:.25 a5:.25 c6:.25 b5:.25 d6:.25 c6:.25 b5:.25 a5:.25 g5:.5 e5:.5 g5 | g5:.5 f5:.5 f5:.5 d5:.5 f5:.5 e5:.5 e5:.5 c5:.5 | e5:.5 d5:.5 d5:.5 b4:.5 c5:2 | '
TC = {'C': 'c4 e4+g4 c4 e4+g4', 'F': 'f3 a3+c4 e3 g3+c4', 'G': 'f3 a3+d4 c4 e4+g4', 'H': 'g3 b3+d4 c4 e4+g4', 'M': 'c4 e4+g4 b3 d4+g4'}
song('twinkle', '小星星 法國民謠，照莫札特的變奏 | Twinkle Twinkle, French traditional after Mozart', 11, 4, ('chime', 2.6, '| '+TW+TM+TW+TV+TM+TV+'@16 c5:4'), ('iron_xylophone', 1.8, '| '+seq(lambda t: t, 'C F G H M M M M C F G H '*2, TC)+' | @16 c4+e4+g4:4'), up=7)
JB = 'e5 e5 e5:2 | e5 e5 e5:2 | e5 g5 c5:1.5 d5:.5 | e5:4 | f5 f5 f5:1.5 f5:.5 | f5 e5 e5 e5:.5 e5:.5 | '; JC = JB+'e5 d5 d5 e5 | d5:2 g5:2 | '+JB+'g5 g5 f5 d5 | c5:4 | '
JD = 'g4 e5 d5 c5 | g4:3 g4:.5 g4:.5 | g4 e5 d5 c5 | a4:4 | a4 f5 e5 d5 | b4:4 | g5 g5 f5 d5 | e5:4 | g4 e5 d5 c5 | g4:4 | g4 e5 d5 c5 | a4:3 a4 | a4 f5 e5 d5 | g5 g5 g5 g5 | a5 g5 f5 d5 | c5:2 g5:2 | '
JK = {'C': 'c4 e4+g4 c4 e4+g4', 'F': 'f3 a3+c4 f3 a3+c4', 'G': 'g3 b3+d4 g3 b3+d4'}
song('jingle_bells', '聖誕鈴聲 皮爾彭特 | Jingle Bells, Pierpont', 8, 4, ('chime', 2.6, '| '+JC+JD+JC+'c5+c6:4'), ('iron_xylophone', 1.8, '| '+seq(lambda t: t, 'C C C C F C G G C C C C F C G C '+'C C C F F G G C C C C F F G G C '+'C C C C F C G G C C C C F C G C', JK)+' | c4+e4+g4:4'), up=11, months=[12])

# ---------- 樂隊、迎親 ----------
T1 = 'c5:2 .:2 d5 c5 b4 c5 | e5:2 .:2 f5 e5 d#5 e5 | b5 a5 g#5 a5 b5 a5 g#5 a5 | '; TA = T1+'c6:4 a5:2 c6:2 | b5:2 a5:2 g5:2 a5:2 | b5:2 a5:2 g5:2 a5:2 | b5:2 a5:2 g5:2 f#5:2 | '
TB = 'g5:2 g5:2 a5 g5 f5 e5 | d5:4 e5:2 f5:2 | g5:2 g5:2 a5 g5 f5 e5 | d5:4 c5:2 d5:2 | e5:2 e5:2 f5 e5 d5 c5 | b4:4 c5:2 d5:2 | e5:2 e5:2 f5 e5 d5 c5 | b4:4 b4 a4 g#4 a4 | '+T1+'c6:4 a5:2 b5:2 | c6:2 b5:2 a5:2 g#5:2 | a5:2 e5:2 f5:2 d5:2 | c5:4 b4:4 | '
pu = '| b4 a4 g#4 a4'; TD = {'A': 'a3:2 c4+e4:2 c4+e4:2 c4+e4:2', 'E': 'e3:2 b3+e4:2 b3+e4:2 b3+e4:2', 'C': 'c3:2 c4+e4:2 e3:2 c4+e4:2', 'G': 'g2:2 b3+d4:2 b2:2 b3+d4:2', 'e': 'e3:2 g#3+b3:2 e3:2 g#3+b3:2', 'D': 'd3:2 f3+a3:2 a2:2 f3+a3:2', 'x': 'a2:2 c4+e4:2 e3:2 g#3+b3:2'}
song('turkish_march', '土耳其進行曲 莫札特 | Turkish March, Mozart', 3.5, 8, ('trumpet', 2.4, '.:4 '+oct('b4 a4 g#4 a4 | '+TA+'e5:4 b4 a4 g#4 a4 | '+TA+'e5:4 e5:2 f5:2 | '+TB+'a4:4 e5:2 f5:2 | '+TB+'a4:8', -1)),
     *brass(1.8, '.:8 | '+seq(lambda t: t, 'A A A A E E E E '*2+'C G C G A e A e A A A A A D x A '*2, TD)), ('basedrum', 1.6, '.:8 | '+' | '.join(['x:4 x:4']*48)), ('snare', 1.3, '.:8 | '+' | '.join(['.:2 x:4 x:2']*48)))
SA = 'g4:4 | . c4 e4 f4 | g4:4 | . c4 e4 f4 | g4:2 e4:2 | c4:2 e4:2 | d4:4 | . e4 e4 d4 | c4:3 c4 | e4:2 g4 g4 | f4:4 | . . e4 f4 | g4:2 e4:2 | c4:2 d4:2 | c4:4 | '
SB = {'C': 'c3 e3+g3 g2 e3+g3', 'G': 'g2 d3+f3 d3 d3+f3', 'F': 'f2 c3+f3 c3 c3+f3', 'D': 'c3 e3+bb3 g2 e3+bb3'}
SO = 'C C C C C C G G C D F F C G C C '
song('the_saints', '聖者的行進 美國民謠 | When the Saints Go Marching In, American traditional', 7, 4, ('trumpet', 2.4, '. c4 e4 f4 | '+SA+'. c4 e4 f4 | '+SA+'. c4 e4 f4 | '+oct(SA, 0)+'c5:4'), *brass(1.8, 'c3:4 | '+seq(lambda t: t, SO*3, SB), 3), ('basedrum', 1.6, '.:4 | '+' | '.join(['x:2 x:2']*48)), ('snare', 1.3, '.:4 | '+' | '.join(['. x . x']*48)), up=3)
CC = 'c4:4 | d4 f4 e4 d4 | g4:2 g4:2 | g4 a4 e4 f4 | d4:2 d4:2 | d4 f4 e4 d4 | c4 c5 b4 a4 | g4 f4 e4 d4 | '
def tr(s, k):
    names = 'c c# d d# e f f# g g# a a# b'.split(); return re.sub(r'([a-g][#b]?\d)', lambda m: (lambda v: names[v % 12]+str(v//12-1))(midi(m[1])+k), s)
CL = {'C': 'c3 e3+g3 g2 e3+g3', 'G': 'g2 d3+f3 d3 d3+f3'}; CB = seq(lambda t: t, 'C G C C G G C G', CL)+' | '
song('can_can', '康康舞曲 奧芬巴哈 | Can-Can, Offenbach', 4, 4, ('trumpet', 2.4, '| '+CC*2+tr(CC, 2)*2+tr(CC, 5)*2+CC*2+'c5:4'), *brass(1.8, '| '+CB*2+tr(CB, 2)*2+tr(CB, 5)*2+CB*2+'c3:4'), ('basedrum', 1.6, '| '+' | '.join(['x:2 x:2']*64)+' | x:4'), ('snare', 1.3, '| '+' | '.join(['. x . x']*64)+' | x:4'))
BD = 'c4 f4:.75 f4:.25 f4:2 | c4 g4:.75 e4:.25 f4:2 | c4 f4:.75 bb4:.25 bb4 a4:.75 g4:.25 | f4 e4:.75 f4:.25 g4:2 | c4 f4:.75 f4:.25 f4:2 | c4 g4:.75 e4:.25 f4:2 | c4 f4:.75 a4:.25 c5 a4:.75 f4:.25 | d4 g4:.75 a4:.25 f4:2 | '
BE = {'F': 'f2 a3+c4 c3 a3+c4', 'C': 'c3 bb3+e4 f2 a3+c4', 'B': 'f2 a3+c4 bb2 d4+f4', 'D': 'd3 a3+f4 c3 bb3+e4', 'G': 'g2 bb3+d4 f2 a3+c4'}; BS = seq(lambda t: t, 'F C B D F C F G', BE)+' | '
song('bridal_chorus', '結婚進行曲 華格納 | Bridal Chorus, Wagner', 11, 4, ('trumpet', 2.2, '.:4 | '+BD*3+'f4+a4:4'), brass(1.8, 'f2 a3+c4 c3 a3+c4 | '+BS*3+'f2+c3+a3:4')[1], ('basedrum', 1.6, 'x:2 x:2 | '+'x:2 x:2 | '*24+'x:4'), ('snare', 1.2, '. x . x | '+'. x . x:.5 x:.5 | '*24+'x:4'))

# ---------- 地獄 ----------
def king(o): return oct('b1 c#2 d2 e2 f#2 d2 f#2:2 | f2 c#2 f2:2 e2 c2 e2:2 | b1 c#2 d2 e2 f#2 d2 f#2 b2 | a2 f#2 d2 f#2 a2:4 | ', o)
def kin2(o): return oct('f#2 g#2 a#2 b2 c#3 a#2 c#3:2 | d3 a#2 d3:2 c#3 a#2 c#3:2 | f#2 g#2 a#2 b2 c#3 a#2 c#3:2 | d3 a#2 d3:2 c#3:4 | ', o)
SP = [9, 8, 7, 6, 5, 4]; dr = 'x:2 x:2 x:2 x:2 | '; d2 = 'x x x x x x x x | '
song('mountain_king', '山魔王的宮殿 葛利格 | In the Hall of the Mountain King, Grieg', 9, 8,
     ('didgeridoo', 2.8, '| '+''.join(f'@{t} '+(king(0)*2 if i % 2 == 0 else kin2(0)+king(0)) for i, t in enumerate(SP))+'b1:2 .:6 | b1:2 .:6 | b1:8'),
     ('trumpet', 2.4, '| '+''.join(f'@{t} '+('.:8 | '*8 if i < 2 else (king(2)*2 if i % 2 == 0 else kin2(2)+king(2))) for i, t in enumerate(SP))+'b3+d4+f#4:2 .:6 | b3+d4+f#4:2 .:6 | b3+f#4:8'),
     ('basedrum', 2.4, '| '+''.join(f'@{t} '+(dr if i < 3 else d2)*8 for i, t in enumerate(SP))+'x:2 .:6 | x:2 .:6 | x:8'),
     ('snare', 1.6, '| '+''.join(f'@{t} '+('.:8 | ' if i < 2 else '. x . x . x . x | ')*8 for i, t in enumerate(SP))+'x:2 .:6 | x:2 .:6 | x x x x x:4'))
EH = 'd2:3 d2:3 f2:2 | g2:3 f2:3 a2:2 | bb2:3 a2:3 f2:2 | e2:3 g2:3 e2:2 | '
ET = 'a3:6 d4:2 | c4:3 bb3:3 g3:2 | f3:4 g3:2 bb3:2 | a3:8 | d4:6 f4:2 | e4:3 c4:3 a3:2 | bb3:4 g3:2 c#4:2 | d4:8 | '
EB = 'x:3 x:3 x:2 | '; ER = 'x x . x x . x . | '
song('ember_march', '餘燼進行曲（原創） | Ember March, original', 5, 8, ('didgeridoo', 2.8, '| '+EH*8+'d2:8'), ('basedrum', 2.6, '| '+EB*32+'x:8'), ('snare', 1.6, '| '+'.:8 | '*8+ER*24+'x:8'),
     ('trumpet', 2.6, '| '+'.:8 | '*8+ET+'.:8 | '*4+'d4+f4:3 d4+f4:3 f4+a4:2 | e4+g4:3 d4+f4:3 c4+e4:2 | d4+bb4:3 d4+a4:3 d4+f4:2 | c#4+e4:3 e4+g4:3 e4+a4:2 | '+oct(ET, 0).replace('d4:8', 'd4+a4:8')+'d4+f4+a4:8'), up=1)

# ---------- 終界 ----------
t3 = lambda s, n: ' '.join([s]*n)
ML = [t3('g#3 c#4 e4', 4)]*2+[t3('a3 c#4 e4', 2)+' '+t3('a3 d4 f#4', 2), 'g#3 c4 f#4 g#3 c#4 e4 g#3 c#4 d#4 f#3 c4 d#4', 'e3 g#3 c#4 '+t3('g#3 c#4 e4', 3), t3('g#3 d#4 f#4', 4), t3('g#3 c#4 e4', 2)+' '+t3('a3 c#4 f#4', 2), t3('g#3 b3 e4', 2)+' '+t3('a3 b3 d#4', 2), t3('g#3 b3 e4', 4)]
MB = ['c#2:12', 'b1:12', 'a2:6 f#2:6', 'g#2:6 g#2:6', 'c#2+c#3:12', 'c2+c3:12', 'c#2:6 f#2:6', 'b1:6 b1:6', 'e2+e3:12']
MM = ['.:12']*4+['.:9 g#4:2.25 g#4:.75', 'g#4:9 g#4:2.25 g#4:.75', 'g#4:6 a4:6', 'g#4:6 f#4:3 b4:3', 'e4:12']
o1, o2 = list(range(9)), [0, 4, 5, 6, 7, 8, 2, 3]
song('moonlight', '月光奏鳴曲第一樂章 貝多芬，節錄改編 | Moonlight Sonata, first movement, Beethoven, abridged', 7, 12, ('piano', 3, ' | '.join(MM[i] for i in o1+o2)+' | c#4+e4+g#4:12'), ('piano', 2, ' | '.join(ML[i] for i in o1+o2)+' | g#3 c#4 e4:10'), ('piano', 2, ' | '.join(MB[i] for i in o1+o2)+' | c#2+c#3:12'))

def notes(s):
    out = []
    for ins, vol, text in s['parts']:
        t, unit = 0, s['beat']
        for w in text.split():
            if w == '|': continue
            if w[0] == '@': unit = float(w[1:]); continue
            p, _, l = w.partition(':')
            if p != '.':
                for q in p.split('+'): out.append((round(t), ins, vol, None if q == 'x' else midi(q)+s['up']))
            t += (float(l) if l else 1)*unit
    return sorted(out, key=lambda n: n[0])

# 哪個資料夾放哪些。空的是直接放在 songs 底下，路上的樂手都會
FOLDERS = {
    '': (('路上的樂手', 'the musicians on the road'), 'canon gymnopedie prelude elise minuet ode farewell after_the_snow silent_night greensleeves scarborough jasmine sakura auld_lang_syne amazing_grace lullaby swan_lake twinkle jingle_bells turkish_march the_saints can_can', 'harp'),
    'wedding': (('迎親隊伍', 'the wedding procession'), 'bridal_chorus', 'trumpet'),
    'nether': (('地獄的鼓隊', 'the drummers in the Nether'), 'mountain_king ember_march', 'trumpet'),
    'end': (('終界看星星的人', 'the stargazer in the End'), 'moonlight', 'harp')}
# 安靜的晚上，熱鬧的白天，沒寫的都可以
WHEN = {**dict.fromkeys('canon gymnopedie prelude elise farewell after_the_snow silent_night lullaby swan_lake twinkle auld_lang_syne'.split(), 'dusk, night'), **dict.fromkeys('minuet ode jasmine sakura jingle_bells turkish_march the_saints can_can amazing_grace'.split(), 'dawn, day, dusk')}
# 自己判斷會猜錯的
METER = {'minuet': 3, 'elise': 1}
EXAMPLE = """# 範本，給「{zh}」演奏的。你自己的歌放到 {put}，不用放在 example 裡
# 有 .mid 或 .nbs 的不用看這份：丟進去打 /event reload 就會演奏，旁邊會多一個同名的 .yml 可以調設定
# 想自己寫一首：把這個檔複製過去、改檔名（檔名就是曲子的代號）、把 enabled 改成 true，再打 /event reload
# An example for {en}. Your own songs go into {put}, not into example
# With a .mid or .nbs you can skip this: put it there and run /event reload. A .yml of the same name appears next to it for its settings
# To write one yourself: copy this file there, rename it (the name is the song's id), set enabled to true and run /event reload
enabled: false
name: "範本 | Example"
# 一拍幾刻，20 刻是一秒  Ticks per beat, 20 ticks are a second
beat: 10
# 一行一個樂器：「樂器 音量 : 音名八度:幾拍」。. 休息，+ 一起彈，第一行是主旋律，完整寫法在 docs/CUSTOMIZE.md 的「曲子」
# One instrument per line: "instrument volume : note octave:beats". . rests, + plays together, the first line is the melody. See "Songs" in docs/CUSTOMIZE.en.md
parts:
  - "{ins} 3 : c4 d4 e4 f4 g4:2 . g4 e4 c4:2"
  - "bass 2 : c2:4 g2:2 . c2:4"

# 下面都可以不寫  All of these are optional
# 什麼時段演奏，空的就都可以：day night dusk dawn  Time of day, empty for any
when: []
# 只在幾月，例如 [12]  Only in these months, such as [12]
months: []
# 多常抽到  How often it is picked
weight: 10
# 快慢、升降幾個半音、音量  Speed, semitones up or down, volume
speed: 1
transpose: 0
volume: 1
# 走音幾個半音。0 是永遠不走音，-1 是偶爾走音  Out of tune by this many semitones. 0 for never, -1 for now and then
off-key: -1
# all 全部湊齊、mixed 有時少幾個、alone 只來拿主旋律的  all: everyone, mixed: sometimes a few are missing, alone: just the melody
players: mixed
# 幾拍子，舞台上的鼓會用：3、4，1 是不分，0 是自己判斷  Beats in a bar for the drums on a stage: 3, 4, 1 for loose, 0 to work it out
meter: 0
"""

if __name__ == '__main__':
    import shutil
    R = 'src/main/resources/songs/'; shutil.rmtree(R, ignore_errors=True); files = []
    for d, (who, ids, ins) in FOLDERS.items():
        d = 'example/'+d+('/' if d else ''); os.makedirs(R+d, exist_ok=True)
        files += [f'{d}example.yml']+[f'{d}{x}.yml' for x in ids.split()]
        open(f'{R}{d}example.yml', 'w', encoding='utf-8').write(EXAMPLE.format(put="songs"+("/"+d.split("/")[1] if d.count("/") > 1 else ""), zh=who[0], en=who[1], ins=ins))
    assert sorted(x.split('/')[-1][:-4] for x in files if not x.endswith('example.yml')) == sorted(SONGS), '有曲子沒分到資料夾'
    open(R+'files.txt', 'w').write('\n'.join(files)+'\n')
    where = {x.split('/')[-1][:-4]: x for x in files}
    for id, s in SONGS.items():
        n = notes(s); s['secs'] = n[-1][0]/20+1.5
        o = open(R+where[id], 'w', encoding='utf-8')
        o.write(f'name: "{s["name"]}"\nbeat: {s["beat"]}\n'+(f'transpose: {s["up"]}\n' if s['up'] else '')+(f'when: [{WHEN[id]}]\n' if id in WHEN else '')+(f'months: {s["months"]}\n' if s['months'] else '')+(f'meter: {METER[id]}\n' if id in METER else '')+'parts:\n')
        for ins, vol, text in s['parts']: o.write(f'  - "{ins} {vol} : {" ".join(text.replace("|", " ").split())}"\n')
        o.close()
        busy = {}
        for a in n: busy[a[0]] = busy.get(a[0], 0)+1
        # 重拍上旋律和伴奏差半音的地方，多半是寫錯
        sound = {}
        for a in n:
            if a[3]: sound.setdefault(a[0], set()).add(a[3] % 12)
        bad = [t for t, v in sound.items() if any((p+1) % 12 in v for p in v)]
        print(f'{id:16}{s["secs"]:6.0f} 秒 {len(n):5} 音 同刻最多 {max(busy.values())} 半音相撞 {len(bad)}')
    if len(sys.argv) > 1:
        import numpy as np, subprocess
        SR = 32000
        def tone(ins, m):
            if m is None:
                L = {'basedrum': .25, 'snare': .16, 'hat': .05}[ins]; t = np.arange(int(SR*L))/SR; e = np.exp(-t*(16 if ins == 'basedrum' else 26))
                return (np.sin(2*np.pi*(60+70*np.exp(-t*40))*t) if ins == 'basedrum' else np.random.default_rng(1).normal(0, .5, len(t)))*e
            f = 440*2**((m-69)/12); L = 1.0 if ins in ('trumpet', 'didgeridoo', 'flute') else 1.6; t = np.arange(int(SR*L))/SR
            d, r, a = dict(harp=(3.2, 1.7, .003), bass=(3.4, 1.3, .004), guitar=(4, 1.2, .003), bell=(2.4, 2.4, .002), iron_xylophone=(2.2, 2.2, .002), chime=(1.9, 2.8, .002), flute=(2.8, 2.2, .03), trumpet=(3, .9, .02), didgeridoo=(3, .8, .02))[ins]
            return sum(np.sin(2*np.pi*f*k*t)*np.exp(-t*d*(1+.45*(k-1)))/k**r for k in range(1, 9) if f*k < SR/2)*np.minimum(1, t/a)*np.minimum(1, (L-t)/.05)
        os.makedirs(sys.argv[1], exist_ok=True)
        for id, s in SONGS.items():
            n = notes(s); y = np.zeros(int(SR*(s['secs']+2)))
            for t, ins, vol, m in n:
                if ins == 'piano': ins = 'bass' if m < 54 else 'harp' if m <= 78 else 'bell'
                w = tone(ins, m)*vol*.1; k = int(t/20*SR); y[k:k+len(w)] += w
            y = y/np.abs(y).max()*.85
            subprocess.run(['ffmpeg', '-y', '-loglevel', 'error', '-f', 's16le', '-ar', str(SR), '-ac', '1', '-i', '-', '-b:a', '96k', f'{sys.argv[1]}/{s["name"].split(" | ")[0].replace("（原創）", "").rsplit(" ", 1)[0].replace(" ", "")}.mp3'], input=(y*32767).astype('<i2').tobytes(), check=True)
