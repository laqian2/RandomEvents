#!/usr/bin/env python3
"""產生 docs/EVENTS.md 和 .en.md。事件有變就重跑"""
import yaml, glob, os
R = os.path.dirname(os.path.abspath(__file__))+'/../'; E = {}
for f in ('sky', 'road', 'small', 'sounds', 'weather', 'moods', 'traces', 'days', 'nether', 'end', 'wildlife', 'fantasy', 'stage'): E.update(yaml.safe_load(open(f'{R}src/main/resources/events/{f}.yml')))
kinds = lambda e: max(1, len(e.get('variants', {}))+sum(len(glob.glob(f"{R}src/main/resources/songs/example/{'' if s == 'main' else s+'/'}*.yml"))-1 if s == 'main' or os.path.isdir(f'{R}src/main/resources/songs/example/{s}') else 1 for s in e.get('songs', [])))
p = lambda s, i: (s.split('|')+[s])[i].strip()
Z = {'big': ('大場面', 'Big sights'), 'road': ('路過和痕跡', 'Travellers and traces'), 'small': ('小動靜', 'Small things'), 'sound': ('聲音', 'Sounds'), 'weather': ('天氣和氣氛', 'Weather and moods'), 'later': ('接著發生的', 'What comes after')}
W = {'day': ('白天', 'day'), 'night': ('晚上', 'night'), 'dusk': ('傍晚', 'dusk'), 'dawn': ('清晨', 'dawn'), 'rain': ('下雨', 'rain'), 'after-rain': ('雨剛停', 'after rain'), 'before-rain': ('快下雨', 'before rain'), 'cave': ('山洞', 'caves'), 'nether': ('地獄', 'the Nether'), 'end': ('終界', 'the End'), 'full-moon': ('滿月', 'a full moon'), 'cold': ('雪地', 'cold places'), 'hot': ('炎熱的地方', 'hot places')}
n = sum(kinds(e) for e in E.values())
for i, (file, head, link) in enumerate((('EVENTS.md', '# 事件總表', '**繁體中文** | [English](EVENTS.en.md)'), ('EVENTS.en.md', '# All events', '[繁體中文](EVENTS.md) | **English**'))):
    L = [head, '', link, '', f'共 {len(E)} 種、{n} 種變化。**會劇透**。★ 是離譜的，很少見。◈ 只在某些地方才有。' if i == 0 else f'{len(E)} events, {n} variants. **Spoilers.** ★ is absurd and rare, ◈ only happens in certain places.', '']
    for z, t in Z.items():
        L += [f'## {t[i]}', '', ('事件 | 什麼時候 | 變化 | 指令' if i == 0 else 'Event | When | Variants | Command'), '--- | --- | --- | ---']
        for k, e in E.items():
            if e.get('size', 'small') != z: continue
            w = [W[x][i] for x in e.get('when', []) if x in W]+list(e.get('dates', []))[:1]
            L.append(f"{p(e['name'], i)}{' ★' if e.get('absurd') else ''}{' ◈' if e.get('biomes') else ''} | {('、' if i == 0 else ', ').join(w) or ('都可以' if i == 0 else 'any time')} | {kinds(e)} | `/event come {k}`")
        L.append('')
    open(R+'docs/'+file, 'w').write('\n'.join(L))
print(len(E), n)
