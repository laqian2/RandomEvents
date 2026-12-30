# Customizing

[繁體中文](CUSTOMIZE.md) | **English**

Save, then type `/event reload`. A broken entry is skipped and the console says which one. `/event menu` lets you click one to see it at once.

- [An event in three minutes](#an-event-in-three-minutes)
- [What every event can have](#what-every-event-can-have)
- [Options by type](#options-by-type)
- [Writing units, sounds and particles](#writing-units-sounds-and-particles)
- [Your own models](#your-own-models)
- [Other settings](#other-settings)
- [Other plugins](#other-plugins)

## An event in three minutes

Add a file to the `events` folder, such as `mine.yml`. A file can hold many events, and subfolders work too. Use the id of a built-in one and yours wins:

```yaml
my_geese:
  name: "一群鵝 | A gaggle of geese"
  type: walk
  size: road
  weight: 10
  when: [day]
  units: ["goose_walk 3~5"]
  speed: 3
  tell: ["{when}一群鵝往{dir}跑了，沒有人在追。 | A gaggle of geese ran {dir} {when}. Nobody was chasing them."]
```

Save, `/event reload`, `/event come my_geese`, and there they are. The test chest picks it up by itself.

The quickest way to learn is to copy: every built-in event is written this way.

## What every event can have

| Option | Meaning | If left out |
| --- | --- | --- |
| `name` | The name, "Chinese \| English". Writing just one is fine | The id |
| `type` | `fly` `walk` `drift` `perch` `flutter` `still` `sound` `air` `wind` `rain` `meteor` `arc` | Required |
| `size` | Which schedule it follows: `big` `road` `small` `sound` `weather`. `later` only happens after another event | `small` |
| `weight` | How common it is within its size | 10 |
| `absurd` | `true` for the absurd ones, see the chance in `config.yml` | No |
| `when` | When it can happen, see below | Any time |
| `town` | `true` only in towns, judged by how much around you is built | No |
| `biomes`, `not-in` | Only in, or never in, these biomes. `*` matches anything, as in `"*forest*"` | Anywhere |
| `dates` | Real dates: `12-24~12-26` every year, `2027-02-20~2027-02-22` once. `big` and `road` ones are sure to happen once a day on their date | Every day |
| `variants` | Variants, each with an id of your own. What they set wins over the event, `weight` included | None |
| `then` | What follows: `event days chance`, such as `chair_owner 1 90` | Nothing |
| `tell`, `see`, `missed` | What people from other plugins say: afterwards, at the moment, when nobody saw it | Nothing |
| `view` | How far it shows. 1 is about 64 blocks | 1.2 |
| `light` | Brightness of the models, 1 to 15, to see them in the dark | Surroundings |
| `scale` | Makes everything this many times larger | 1 |
| `poof` | Particle when it fades, `none` for nothing | White smoke |
| `notice` | Ticks before people nearby say a `see` line | 160 |
| `icon` | Item shown in the test chest | Picked for you |
| `name` | The name in `/event song`. Can be "中文 \| English" | file name |
| `enabled` | `false` turns it off | `true` |
| `theme` | `fantasy` to go on and off with `/event fantasy` | None |

Any number can be a range like `3~7`, rolled each time. 20 ticks are one second.

`when` takes several. One match per row is enough:

| Sort | Values | If left out |
| --- | --- | --- |
| Time | `dawn` `day` `dusk` `night` | Any |
| Weather | `clear` `rain` `thunder` `before-rain` `after-rain` | Only while dry |
| Place | `cold` `hot` `cave` | Anywhere above ground |
| World | `nether` `end` | Overworld only |
| Moon | `full-moon`. `big` and `road` ones are sure to happen once on that night | Any day |

`tell`, `see` and `missed` can use `{when}`, `{dir}` for the direction and `{who}` for who saw it.

## Options by type

Defaults are in brackets.

### fly: passes overhead

| Option | Meaning |
| --- | --- |
| `units` | What flies past |
| `form`, `gap` | Formation: `v`, `line`, `loose` (loose); blocks between them (2.5) |
| `ring`, `turn`, `tilt` | With `form: ring`: radius in blocks (8), degrees a second (8), slant in degrees (24). The first of `units` is the outer ring, the second an inner one turning the other way. It breaks up at the end |
| `speed` | Blocks per second (4) |
| `height`, `highest` | Blocks above ground (20); picks another way if this far above the player (62) |
| `aside`, `width` | How far to the side it passes (16); how wide the group is, to clear hills (6) |
| `reach` | How far away it starts and ends (104) |
| `bend`, `wave`, `wave-length` | How much the path curves (6); blocks it bobs (0.6) and how long one bob is (40) |
| `rise`, `sink`, `spin` | Climbs, sinks or turns along the way (0) |
| `nose` | `true` to tip up and down with the bobbing; with `form: ring`, to face the way they circle |
| `lean` | Degrees it leans towards the player, so high flyers show their back (0) |
| `over-water` | `true` to follow the water, or lava in the Nether |
| `late` | `true` for a last one that falls behind and catches up |
| `trail`, `noise`, `noise-after` | Particles along the way; sounds; ticks before the first sound (60) |
| `pace` | Ticks between position updates (20). Larger is cheaper, smaller only for tight turns |

### walk: passes on foot

| Option | Meaning |
| --- | --- |
| `units`, `gap` | The group, in order; blocks between them (1.8) |
| `spread` | Blocks to either side (0.25). In a wide group each one follows the ground under its own feet |
| `speed` | Blocks per second (2) |
| `from` | How far away they start (32) |
| `pass`, `keep` | How close they come to you; never closer than `keep` (7) |
| `say`, `speaker` | What they say up close; who says it |
| `trail`, `noise` | Particles and sounds along the way |
| `songs` | Songs they may play: `main` for everything directly inside `songs`, a folder in it, or a single song. One is picked and played once, see "Songs". Each is a variant, so `/event come music canon` works |
| `tune`, `pause`, `repeat` | Or a short melody, written as for `sound`; ticks between rounds (40); times it is played (3) |
| `players` | `true` to bring people for the instruments the song needs, as listed under `players` in `advanced.yml` (no, uses `units`) |
| `full` | With `players`, the chance that everyone turns up (0.5). Otherwise only a few do, always with whoever has the melody, and missing instruments stay silent |
| `front`, `back` | With `players: true`, who walks first and last without playing, written like `units` |
| `wear` | Colours of their clothes: a list of blocks each for `cloth`, `pants`, `cape` and `skin`. Everybody picks one |
| `off-key`, `off-key-chance` | Out of tune by roughly this many semitones per note (0); how likely that is (1) |
| `off-key-say` | What they say about it while playing, once. Needs a `speaker` |
| `click` | What they say when right-clicked, or `passing` in `talk.yml` if left out. Needs a `speaker` |
| `hit` | What they say when hit, or `hit` in `talk.yml` if left out. They stop and hurry off |
| `tall` | How tall it is. Keeps to paths with that much room overhead (2.2) |
| `climb` | `true` only takes ways that go uphill, so nothing happens without a slope |

With `stops`, they walk up, stop, do their thing and walk off again:

| Option | Meaning |
| --- | --- |
| `stops` | The model each one turns into while stopped, in the order of `units`, keeping their colours. `same` leaves them as they are |
| `stop-at` | Blocks from the player where they stop (26) |
| `face-each-other` | `true` to face one another, otherwise they face the player |
| `stay` | Seconds they stay at least (0) |
| `songs`, `tune`, `steps`, `repeat`, `pause`, `lasts`, `mistakes`, `finish` | Played only while stopped, written as for `sound` |
| `burst`, `burst-every`, `bang` | For fireworks: particles when they burst, ticks between rockets (40), sounds when they burst. A rocket climbs first, with `launch` as its sound |
| `indoors` | Whether people inside hear it. On by default with `size: sound` |

They keep to natural ground and streets, stay out of houses and keep clear of redstone. `streets` and `machines` in `advanced.yml` say which blocks count, and `walk-in-town: false` in `config.yml` keeps them out of towns. A line longer than 9 blocks forms up out of sight before it walks out.

### drift  Floating along the water

| Key | Meaning |
| --- | --- |
| `units`, `gap` | What floats by; blocks between them, roughly (2.4) |
| `spread` | Blocks to either side (1.6). Anything too near the bank moves inwards |
| `speed` | Blocks a second (0.9) |
| `faces` | `true` points ahead, for boats. Otherwise it turns slowly |
| `from`, `pass`, `keep`, `noise` | As for `walk` |

It follows the bends of a river and fades at the end. Without water nearby it does not happen. With `nether` in `when` it floats on lava.

### perch: sits nearby, flees when you come close

| Option | Meaning |
| --- | --- |
| `units` | What it looks like sitting |
| `spots` | Blocks it settles on, first ones preferred, `*` allowed |
| `flies` | What it looks like flying. With this it flies in from afar and lands |
| `flee` | How it leaves: `fly` `run` `dive` (fly) |
| `shy` | How close scares it (6), sooner if you sprint |
| `distance`, `minutes` | Blocks away (18); minutes it stays (2.5) |
| `swims` | `true` to float on water, coming up from below |
| `ring` | Sit in a ring of this radius, all facing the middle (0 for no ring) |
| `startled`, `noise` | Sound when scared; everyday sounds |
| `particles` | What rises in the middle |

### flutter: flies about one small spot

| Option | Meaning |
| --- | --- |
| `units`, `spots` | What flies; which blocks it circles |
| `roam`, `low`, `high` | How far it strays (2.6); lowest and highest above ground (0.5, 1.8) |
| `pace`, `minutes` | Ticks between moves (14); minutes it lasts (1.5) |

### still: lies on the ground

| Option | Meaning |
| --- | --- |
| `units`, `distance` | What is there; blocks away (36) |
| `spots` | Blocks it has to lie on, natural ground if left out |
| `minutes` | Minutes it stays (12), longer while somebody looks |
| `vanish` | Vanishes when you come this close, for mirages (0 is never) |
| `ahead` | `true` to appear only in front |
| `loot` | Right-click or hit to pick it up and get one of these at random: `item amount`, such as `bone 4~8`. Only the first person gets it |
| `touch` | Size you can click, `width height`, worked out from the model if left out |
| `particles`, `noise` | Particles and sounds it gives off |

### sound: something in the distance

| Option | Meaning |
| --- | --- |
| `steps` | Sounds on a timer: `tick sound volume pitch` |
| `tune` | Or a melody: `sound volume ticks-per-note : note note . note`. Numbers are semitones with 12 as normal pitch, `.` rests, `+` plays together |
| `repeat`, `pause` | Times it plays (1); ticks in between (40) |
| `lasts` | With somebody nearby it may go on until this second (0) |
| `units`, `room` | What is really there; flat blocks it needs around it (2) |
| `say`, `speaker` | What they say up close |
| `shy` | How close makes it stop, 0 for never (10) |
| `distance` | Blocks away (34, or 14 in caves) |
| `mistakes`, `finish` | `true` to hit a wrong note now and then; sounds at the end |
| `indoors` | Whether people inside hear it. Left out, those with `units` are heard |
| `on-trunk` | `true` to sit on the trunk of a real tree nearby |
| `under`, `in-wall` | Comes from this far below ground (0); `true` for only from inside rock |

### air: particles only

| Option | Meaning |
| --- | --- |
| `particles` | What drifts |
| `shape` | `around` the player, a `column` of smoke, a small `whirl`, or a `burst` in the sky (around) |
| `over` | What it appears above: `ground` `water` `leaves` `air` or a block (ground) |
| `count`, `beat` | How many at once (3); ticks in between (10) |
| `radius`, `low`, `high` | Range (14); lowest and highest (0.5, 2.5) |
| `wind` | How hard it is blown along (0) |
| `minutes`, `distance` | Minutes (2); blocks away for shapes other than `around` (40) |
| `gap`, `bang` | Ticks between each `burst` (40) and its sounds |
| `units`, `noise` | What is really under the smoke; sounds |

### wind: gusts

They come from upwind: trees far off shed first, then those around the player, and then it has passed. Everything stays put in the world and does not follow anyone.

| Option | Meaning |
| --- | --- |
| `units`, `from` | What gets carried off and how many at once, 32 at most is best; the blocks they come from, such as `*_leaves`. Leaves look like the tree they came from. Without `from` they arrive from far upwind |
| `particles`, `count` | Particles along the ground; how many at once (3) |
| `over`, `particle-high` | Blocks the particles appear on, any if left out; highest above the ground (same as `high`) |
| `speed` | Blocks per second (7) |
| `radius`, `high` | Range (38, up to 48); highest (6) |
| `calm` | Seconds between gusts (7) |
| `steady` | How much wind is left between gusts, 0 to 1 (0). For sandstorms and blowing snow |
| `gust`, `noise` | Sound of a gust arriving, heard from afar first; sounds while it blows |
| `minutes` | Minutes (2.5) |

### rain: a sunshower

People nearby see the game's own light rain while the real weather stays the same. It gives way when it really rains.

| Option | Meaning |
| --- | --- |
| `rain` | How heavy, 0 to 1 (0.3). Below 0.2 there is no sound, and too much hides the sun |
| `minutes` | Minutes (1.5) |

### meteor: shooting stars, arc: rainbows

| Option | Meaning |
| --- | --- |
| `model` | Which model a star uses (meteor) |
| `gap`, `huge`, `up` | Average ticks between stars (90); % that are huge (6); `true` to fly upwards |
| `bands`, `span` | Blocks of the rainbow from the outside in; radius (42) |
| `minutes` | Minutes (5 for stars, 2.5 for rainbows) |

### stage

An admin stands on the stage facing the audience and types `/event stage`. At night, with somebody within 40 blocks, the band walks in from outside, even through closed doors. Up to 16 places are kept in `stages.yml`. The band itself is in `events/stage.yml`.

To place them yourself, type `/event stage pick`. Look at the floor and click to put somebody there, even from afar, and click again to take one away. The first is the lead, the rest follow the order of `band`, then `more`. Only as many come as you point out. Then stand where the audience will be and sneak, and they all turn to face you.

| Option | Meaning |
| --- | --- |
| `band` | Who comes, by their names under `players` in `advanced.yml`. The first sits in the middle, and those without room stay away |
| `chance` | Chance for each night (100) |
| `set` | Songs they play when nobody asks for any (6) |
| `pause` | Ticks between songs (80) |
| `carry` | How far it carries, 1 is 16 blocks (3) |
| `arrange` | `true` shares piano pieces out among the whole band (`false`) |
| `more` | Who comes next when `/event stage pick` has more spots than `band` |
| `petals` | Particles after each song, `[]` for none |
| `crowd`, `guests` | How many listeners stop by (0), and how they look: `walking listening clapping` |
| `each`, `line` | Requests waiting for one player (2), and altogether (12) |
| `next`, `wish`, `bye` | What they say before a song, before a request and on leaving. `{song}` is the song, `{player}` whoever asked |

Everybody can right-click a musician to ask for a song. Take away the permission `event.request` to stop that. Instruments the band does not have are played on the closest one they do.

## Writing units, sounds and particles

| Where | Format | Example |
| --- | --- | --- |
| `units` | `model count size` | `goose_walk 3~5`, `leaf 20 1.3~1.8` |
| `units` at a spot | `model count size at x y z face degrees` | `sit_warm at 1.9 0 0 face 90` |
| `noise` | `sound volume pitch every-ticks` | `minecraft:entity.wolf.ambient 0.8 1 80~160` |
| Other sounds | `sound volume pitch` | `minecraft:block.bell.use 2 0.8` |
| `particles` | `particle count x y z speed`, the rest optional | `smoke 2 0.3 0.2 0.3 0.01` |
| Coloured particles | `dust:#colour:size`, `block:block` | `dust:#d9c690:2.2` |

Spots work for `fly`, `sound` and `air`. Model names are in `models/`.

## Songs

Your own songs go straight into `songs`, and every musician on the road knows them. The built-in ones are in `songs/example`. Delete the ones you do not like, and they stay gone.

| Where | Who plays |
| --- | --- |
| `songs/` | Musicians on the road, sitting down or on the move |
| `songs/wedding/` | The wedding procession |
| `songs/nether/` | The drummers in the Nether |
| `songs/end/` | The stargazer in the End |

Make the last three yourself if they are not there. Other folders are only for keeping things tidy, and their songs count for the musicians on the road. A song of yours wins over a built-in one of the same name.

### Add a song from a link

`/event song add <link> [name]`. Once it is here, somebody comes to play it for you.

- Takes `.mid` (MIDI) and `.nbs` (Note Block Studio), up to 2 MB. The link has to lead to the file itself. Share links from GitHub, Dropbox and Google Drive work too
- Sites that want a login do not work. Download the file yourself, put it on Discord and copy the link of the file
- YouTube, Spotify and mp3 do not work, as they hold sound, not notes. Search for the song name and "midi"
- Adding a song with the same name replaces it. `/event song rename <name> <new name>` renames one
- Do not like it? `/event song remove <name>` deletes it, files and all. `/event song remove all` deletes every song you added, after asking once more

The songs stay on your server. Mind the copyright of other people's music if you play it in public.

### Your own files (.mid, .nbs)

1. Put them in `songs` and run `/event reload`
2. A `.mid` becomes an `.nbs` of the same name, once. Delete the `.nbs` to have it made again
3. A `.yml` of the same name shows up next to it. Change it if you like, then run `/event reload` again

Up to 6 minutes, and 8 notes at the same tick. Notes out of range move by octaves. Custom instruments with a known name such as `Trumpet` are kept, others become a harp.

### What MIDI instruments turn into

| MIDI | Becomes |
| --- | --- |
| Piano, harp | `bass`, `harp`, `bell`, by pitch |
| Guitar; shamisen, koto, banjo | `guitar`, `banjo` |
| Bass | `bass` |
| Strings, choir, organ | `flute` up high, `harp` and `bass` down low |
| Woodwinds, saxophones | `flute`, low notes `didgeridoo` |
| Brass | `trumpet`, low notes `didgeridoo` |
| Synths | `pling` |
| Glockenspiel, xylophone, vibraphone | `bell`, `xylophone`, `iron_xylophone` |
| The drum channel | `basedrum`, `snare`, `hat` |

Long notes of strings and the like are gently repeated. Flutes and trumpets play one note at a time and leave the rest to the piano. Where it gets crowded, the melody, the bass and the loud notes stay. The game has 20 ticks a second, so some songs run up to 6% faster or slower to keep an even beat. If the wrong melody was picked, change `lead` in the `.yml`.

### Settings

For the `.yml` of a note block file and for songs you write. All are optional:

| Option | Meaning | Default |
| --- | --- | --- |
| `enabled` | `false` to leave it out | `true` |
| `when` | Time of day: `day`, `night`, `dusk`, `dawn` | Any |
| `months` | Only in these months, such as `[12]` | Any |
| `weight` | How often it is picked | 10 |
| `speed` | `2` is twice as fast | 1 |
| `transpose` | Semitones up or down | 0 |
| `volume` | Volume, which is also how far it carries | 1 |
| `off-key` | Out of tune by this many semitones. `0` for never, `-1` for whatever the event does. The sour band skips songs set to `0` | -1 |
| `players` | `all` for everyone, `mixed` for sometimes only a few, `alone` for just the melody | `mixed` |
| `meter` | Beats in a bar, for the drums on a stage: 3, 4, 1 for loose, 0 to work it out | 0 |
| `lead` | Which instrument has the melody, such as `flute`. Whoever plays it always turns up | Worked out |

### Writing one

Copy `songs/example/example.yml` into `songs`. The file name is the song's id:

```yaml
enabled: true
name: "我的曲子 | My song"
beat: 10          # ticks per beat, 20 ticks are a second
parts:            # one instrument per line, all starting together, melody first
  - "harp 3 : c4 e4 g4:2 . c4+e4+g4:2"
  - "bass 2 : c2:4 g2:3"
```

- A line is `instrument volume : notes`. A note is `name octave:beats`, with one beat if left out, such as `c4`, `f#4:0.5` or `bb3:2`. `.` rests, `+` plays together, `|` is only there for reading, and `@8` makes a beat 8 ticks from there on
- Instruments: `piano` (switches by pitch), `harp`, `bass`, `guitar`, `flute`, `bell`, `chime`, `xylophone`, `iron_xylophone`, `cow_bell`, `didgeridoo`, `bit`, `banjo`, `pling`, `trumpet`. Each covers two octaves, and notes beyond that move by an octave. Drums are `basedrum`, `snare` and `hat`, with `x` as the note

### Who plays what

Under `players` in `advanced.yml`, named after the walking model:

| Option | Meaning | Default |
| --- | --- | --- |
| `plays` | Instruments. Whoever knows fewest goes first | Required |
| `sits` | The model that plays while stopped, `none` to stay away then | Standing |
| `marches` | The model that plays on the move, `none` to stay away then | The walking model |
| `sounds` | Swaps a sound for the one in their hands, such as `{harp: guitar}` | None |
| `turn` | Degrees they sit sideways, so a big piano does not hide its player | 0 |

A song one person can manage mostly brings one person. When somebody is missing, whoever can play chords covers for them. Instruments with a tenth or more of the notes in a `.mid` or `.nbs` always come.

## Your own models

Add a file to `models/`, one line per piece:

```yaml
my_bird:
  beat: 6
  colors:
    body: [white_wool, gray_wool]
  joints:
    wing: {pivot: "0.1 0.3 0", axis: "z", swing: 35, every: 8}
  parts:
    - "$body; at 0 0.25 0; size 0.25 0.25 0.5"
    - "$body; at 0.35 0.3 0; size 0.5 0.05 0.3; on wing"
```

| Where | Option | Meaning |
| --- | --- | --- |
| Model | `beat` | Ticks between joint updates, larger is cheaper (10) |
| Model | `colors` | Picks one block each time, used as `$name` in `parts` |
| `joints` | `pivot`, `axis` | Centre it turns around; which axis, `x` `y` `z` |
| `joints` | `swing`, `rest`, `every`, `phase` | Degrees it swings; resting angle; ticks per swing; offset from 0 to 1 |
| `joints` | `in` | The joint it hangs on and moves with |
| `parts` | `at`, `size`, `turn` | Centre; width, height, length; degrees |
| `parts` | `on` | Which joint it moves with |
| `parts` | `glow`, `kite` | Always bright; squeezed into a diamond, good for wings and tails |

Models face +z and y 0 is the ground. `item:apple` uses an item instead of a block. Fewer pieces are cheaper, so stay within 40 even for big ones.

## Other settings

| File | What is in it |
| --- | --- |
| `config.yml` | Language, how often things happen, absurd chance, events you do not want (`never`, which `/event off` writes to), worlds (`worlds`), Nether and End (`nether-and-end`), sounds indoors (`indoors-sounds`), breath and dripping (`cold-breath`, `dripping`), people talking (`npc-talk`), the pick-up hint (`hints`), updates (`updates`) |
| `advanced.yml` | Most events and pieces at once (`most-at-once`, `most-pieces`), idle players (`idle-minutes`), loudness (`sound`), how often people talk (`talk`), natural ground (`ground`, `ground-nether-end`), what counts as lived in (`built`, `built-count`), every text (`messages`) |
| `talk.yml` | General lines for people from other plugins: `seen`, `missed` and `replies`, and `hit` for people on the road, and `passing` for when they are right-clicked |

Every setting is explained in the file itself, in both languages.

## Other plugins

What happened lately:

```java
for (Happening h : EventsApi.recent()) h.name();
String line = EventsApi.gossip(npc.getLocation()); // one line to say, may be null
```

To block events, listen for `HappeningEvent` and cancel it.

To make your own plugin's characters talk, give them a scoreboard tag and add that tag to `talk.tags` in `advanced.yml`.

## Rules of thumb

- Anything standing on the ground only appears where nobody can see it. `/event come` ignores this
- This plugin is for what passes by, flies over, animals and weather. People who stay in one place and can be used belong in [Random Encounters](https://github.com/laqian2/RandomEncounters)
- Do not use the voices of hostile mobs, and do not let one sound go on and on
