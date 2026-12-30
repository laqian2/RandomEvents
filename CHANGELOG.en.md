# Changelog

[繁體中文](CHANGELOG.md) | **English**

## 1.24.0

- `/event off <event>` switches one event off and `/event on <event>` brings it back. Ids, names and parts of names all work. Whoever is there at the time walks off
- `/event off` alone lists what is off
- Shift-click in the test chest does the same, and events that are off are struck through
- Fixed events listed in `never` still turning up as a follow-up to another, such as the man looking for his chair. The house band can be switched off too

## 1.23.1

- Fixed the house band skipping the next evening. After playing past midnight they stayed away until the following midnight, or all night if everybody slept before that. Now they turn up every evening, still once a night

## 1.23.0

- 16 fantasy events, all in `events/fantasy.yml`: red, green, frost and black dragons, griffins and their riders, pegasus, the phoenix, a castle in the sky, witches on brooms, treants, stone giants, knights on patrol, dwarves going home, a wizard and his flying books, fairies in the flowers and will-o'-the-wisps
- Fantasy events are off by default. `/event fantasy` switches them on and off, and so does `fantasy` in `config.yml`. `/event come` works either way
- Once on, things happen as often as before, with more to pick from
- `walk` takes `tall`, so that very tall walkers keep to open ground instead of passing through leaves and eaves

## 1.22.0

- No more animals that the game already has, so nothing is mistaken for the real thing. Gone: wild horses, both fox events, bats, salmon, howling, distant dogs, the rooster, both frog events, the cat on its rounds and the llamas
- The shepherd now drives geese (`goose_herder`). Geese also take over from the dogs that walked along, the one in earmuffs and the cat in front of the stage
- There is a new king. He is a duck
- If your own events use models such as `dog`, `sheep` or `cat`, switch to `goose_walk` or add your own to the `models` folder

## 1.21.0

- New: the band that is out of tune (`/event come sour_band`). The conductor has wool in his ears, a dog in earmuffs follows behind, and every song is off. All other musicians now play in tune
- MIDI files convert better: each tempo section lines up with game ticks, so fast songs keep an even beat. Music boxes, xylophones and bells keep their real pitch instead of moving by an octave, and fuller chords survive
- Songs added before 1.18 are converted again by themselves, and `songs/.original` is then removed. Add later ones again under the same name to improve them
- Fewer musicians: about 40% less often on the road, and none near a stage on nights when its band is due
- Fixed: musicians, crickets or any other sound nearby kept the house band from coming. The house band now goes first and other musicians leave
- Events take `front` and `back`, who walks before and after a band, and `wear` for the colours of their clothes

## 1.20.2

- Woodpeckers that fly in before landing on the trunk no longer turn black either

## 1.20.1

- The woodpecker on a tree trunk could turn completely black. Fixed

## 1.20.0

- Looking at something you can pick up (the meteorite, the paper crane, the chair, the luggage in the End) says so above the hotbar. Turn it off with `hints` in `config.yml`
- `models.yml` is now a `models` folder with the same names as `events`: what `events/sky.yml` uses is in `models/sky.yml`. Your changes, additions and deletions move over by themselves, and the old file is in `backup/before-split`

## 1.19.1

- Musicians on the road are out of tune again now and then, one time in ten, and say so themselves. Songs you ask for and the band on a stage never are
- The ribbons, rings and fireflies on the stage are gone. It was too much to look at. Petals still fall after a song, see `petals`
- "Next song" now sits in the bottom row of the song list
- `off-key-say`: what they say about it

## 1.19.0

- The stage has a mood: the melody draws two ribbons of light above the band, higher for higher notes. Bass and drums push rings across the floor, fireflies and motes drift around, and petals fall at the end. Each song has its own colour. Turn it off with `glow` in `events/stage.yml`
- `/event stage pick` takes up to 10 musicians, as few or as many as you point out, now with trumpet, xylophone, keyboard, tuba and music box. They take turns with the melody and the chords
- People and animals no longer slide into the ground and turn black. They lift their feet on slopes
- No more wrong notes: the performances that were out of tune on purpose are gone, and a melody handed to another instrument moves by whole octaves together
- MIDI files convert better: bends and slides are heard, drums on other channels are no longer read as notes, and quick grace notes no longer clash. Add an older song again under the same name to improve it
- Other events go on as usual while the band plays

## 1.18.0

- The band on a stage shares piano pieces out: the flute takes the melody, the guitar the chords, and the drums keep the beat, in three or four. Where that is guessed wrong, set `meter` in the song's `.yml`
- Music draws a crowd: passers-by and cats come over, clap after a song and move on after a few
- `/event stage pick`: point out where each musician goes, the lead first, then sneak and they all face you
- Skip a song with the first button in the song list, or `/event stage skip`
- New animals: a herd of deer, a bear with cubs, wild horses, a fox after a rabbit, starlings at dusk, bats going out, salmon heading upstream and otters afloat. And mist spilling over at dawn
- `/event song remove <name>` now deletes a song for good, without a backup. `/event song remove all` deletes every song you added. `songs/.original` is no longer kept
- Messages laid out anew, so lines no longer break in odd places
- `walk` takes `spread` for a looser group

## 1.17.1

- Tells floating islands from the ground. Under an island, passers-by and animals walk on the ground below it. On an island, things happen on the island and not far below where you cannot see them
- Balloons, meteors and fireworks still pass above the islands and never through them

## 1.17.0

- A house band: stand on a stage facing the audience and type `/event stage`. At night, with somebody around, five musicians walk in from outside, sit down, play and walk out again
- Anybody can right-click a musician to open the song list. Requests are played in turn, two waiting for each player
- Instruments the band does not have are played on the closest one, so they can play any song
- Hit a musician to skip a song, unless somebody else asked for it
- No other bands turn up near a stage. `/event stage come` calls them now, `remove` takes the stage away

## 1.16.0

- Long notes of strings, choirs and wind instruments in a MIDI are gently repeated instead of stopping at once
- Low and high piano notes are blended with the piano's own sound, so they sound like one piano
- Flutes and trumpets play one note at a time and leave the rest to the piano
- On the move, the lute sounds like a guitar
- Songs over 6 minutes fade out
- `/event song rename <name> <new name>`. When a site only gives files a number, the title inside the file is used
- `/event song add` with the name of a song you added replaces it. The old files are in `backup/songs`. The MIDI itself is kept in `songs/.original`

## 1.15.1

- Piano music played sitting down is always played on a piano, no longer on a lute. The lute only takes over on the move, where nobody can play a piano

## 1.15.0

- Four new musicians: a pianist pushing the piano along, a double bass player, a xylophone player and a keyboard player. Songs with many instruments bring up to 11 people
- Songs one person can manage, such as piano solos, mostly bring one person
- Fixed MIDI and nbs songs often missing notes: soft notes now carry as far as loud ones, important instruments always come, and whoever can play chords covers for anyone missing
- Large bands no longer stand on top of each other
- Built-in songs moved to `songs/example`, so `songs` only holds your own. Songs you changed, turned off or deleted stay that way
- `players` in `advanced.yml` takes `turn` and `none`

## 1.14.1

- Fixed the lava ferry sometimes floating in the air or sinking. It now sits on the lava and its pole reaches in. The ship in the mist and the leaping lava fish are fixed too

## 1.14.0

- New command `/event song`: click a song and the whole band comes to play it
- `/event song add <link>` adds a song from a link to a `.mid` or `.nbs` file. `/event song remove <name>` moves it to `backup/songs`
- `.mid` files can also go straight into `songs`. They become note block files, with instruments, drums and tempo carried over
- Custom instruments with a known name such as `Trumpet` are kept instead of turning into a harp

## 1.13.0

- Sunshowers use the game's own rain, light enough to keep the sun and reaching as far as you can see. It is only on screen. The real weather, crops, mobs and redstone builds are untouched
- Strong wind is remade. Gusts roll in from afar: distant trees shed first, then those around you, then it passes and goes quiet. It no longer follows you about like a bubble
- Leaves only come off real trees and look like the tree they left. Dandelion fluff comes off flowers and grass. The white smoke is gone, with bits of grass along the ground instead
- Wind now reaches 38 blocks instead of 15. Sandstorms, blowing snow, forest fog, the glowing sea, light in the woods and diamond dust reach further too
- New type `rain`; `wind` can use `from`, `over`, `calm`, `steady`, `gust` and `particle-high`

## 1.12.0

- The `events` folder takes subfolders and has an `example.yml` to copy
- An event of yours with the id of a built-in one now wins. It used to be skipped

## 1.11.0

- Right-click somebody on the road and they answer, so it is clear they are only passing by and have nothing to sell. Musicians ask you to let them finish
- Events can have `click`. The shared lines are `passing` in `talk.yml`

## 1.10.1

- Notes rise above the people playing, coloured by pitch. Set `music-notes` in `advanced.yml` to `false` to turn them off

## 1.10.0

- Musicians on the road are now one group that knows every song, and the song decides who comes: sometimes everyone, sometimes only a few, always with whoever has the melody. Some sit down to play, others play on the move
- No more sorting songs. Put them all in `songs`, with only `wedding`, `nether` and `end` kept apart. The folders from 1.9.1 are moved for you, along with your own files and changes
- Note block files get a settings file of the same name, for time of day, months, speed, pitch, volume, being out of tune and how many people come
- Being out of tune now happens now and then, to any song
- Quiet songs are for dusk and night, lively ones for the day
- Everyone has their own lines when chased off
- Fixed note block songs with a lot of drums losing everything but the drums
- `/event come music <song>` sits down to play and `/event come band <song>` plays on the move. `piano`, `flute` and `music_box` are now `music`

## 1.9.1

- One person for every kind of instrument, and each sound comes from whoever plays it. A guitarist joins the flute, a lute player joins the stargazer in the End, and the Nether has one drum and two horns
- Now and then the flute player comes alone, and then you only hear the flute
- Fireworks have rockets: lit beside them, climbing on a trail of sparks, and bursting at the top
- The band finishes its piece before leaving
- Songs are now one file each, sorted into folders inside `songs`, and the folder decides who plays them. Each has an `example.yml` to copy. A `songs.yml` you changed is kept
- Your own note block songs bring the right people too
- No more unseen piano in the band or the wedding. The band is now trumpets, a tuba, a bass drum and a snare. The music box accompanies itself
- `players` in advanced.yml; events can use `players`, `alone` and `launch`

## 1.9.0

- Musicians play whole songs, then leave, instead of repeating a few bars. There are 26: Canon in D, Fur Elise, Gymnopedie, Ode to Joy, Greensleeves, Jasmine Flower, Sakura, Swan Lake, Twinkle Twinkle, the Turkish March, In the Hall of the Mountain King, the Moonlight Sonata and more, with Silent Night and Jingle Bells in December
- A song you just heard is not picked again for a while, and every note lands on its exact tick
- Bring your own note block songs: put `.nbs` files in the `songs` folder and run `/event reload`
- Too loud? Hit them. They stop and hurry off. Distant dogs and roosters go quiet too
- Every sound repeats between one and five times at most
- Removed the person with a cold
- New file `songs.yml`; events can use `songs`, `off-key` and `hit`

## 1.8.0

- Anyone who stops has walked there first. The lute player arrives with the lute on their back, sits down, plays and walks off. So do the flute, the bell, the music box, the fireworks, the drum and horn in the Nether and the stargazer in the End, each carrying one thing
- Town streets have people in them: somebody with a lantern, a wedding, the band that is out of tune. They stay out of houses and off roofs, and keep clear of redstone. Set `walk-in-town` to `false` to keep them out
- New: a night watch, a cat on its rounds, pigeons in the square, swallows over the town, a chime seller, and two friends who sit down to talk. Events are no more frequent than before
- What an event leaves behind can be picked up: the meteorite, the paper crane, the chair that landed and the luggage in the End. Right-click or hit it. The first person gets it
- Nothing turns up for no reason any more: removed the one shoe, the large bones in the Nether, the smoke in the distance and the midwinter cooking
- The woodpecker sits on a real tree, and the rooster and the wolf no longer bring hay and rocks along
- New settings `walk-in-town`, and `streets` and `machines` in advanced.yml; events can use `stops`, `town`, `loot`, `touch` and `on-trunk`

## 1.7.0

- Lanterns on the water: a long line of lights drifting down rivers and along the sea
- A gathering under the full moon: deer, foxes and hares sit in a ring and look up. Every eighth night in the game, and sure to happen
- Lanterns up the hill: a line of people climbing with lights
- A wedding procession with a sedan chair, a groom on horseback, red lanterns and pipes
- The bell at dawn and dusk, with somebody really there to ring it
- Boats of souls in the Nether and a ring over the void in the End
- Water lanterns are sure to appear on the nights of the Ghost Festival
- Removed the underground sounds: knocking, dripping echoes, pebbles, pickaxe, minecart and humming. They startled people who were mining. The game's own cave sounds are untouched
- When a sound stops, whoever made it stays another minute, so you can still walk over and find them
- Long lines form up out of sight before they walk out
- New to write with: `type: drift`, `form: ring`, `ring`, `climb`, `full-moon`, and `tune` for anything that walks

## 1.6.1

- The name of whoever is speaking is always white in chat
- People no longer bring up recent events right after a caravan merchant has made small talk. Change the wait with `talk.gap-seconds` in `advanced.yml`
- Turning update checks off is now written `off`, like the other three plugins. `never` still works
- Events can also be turned off with `enabled: false` on the entry itself
- The parts all four Random plugins share now come from one copy, so a fix reaches every one of them

## 1.6.0

- Sky lanterns no longer wait for a festival. They come more often on ordinary nights, and now and then they fill the sky
- Somebody may set off fireworks on an ordinary night too
- On a festival the big sight is no longer left to chance. It happens once every night of that day, and waits for somebody to be outside

## 1.5.3

- Fixed: things that appeared while you looked down were tilted, such as a leaning piano. This affected everyone behind a distant sound, and traces
- Fixed: every description in the test chest was hidden
- A few more fireflies, a little more often
- Removed the wood chopping. People who stop to work belong to Random Encounters
- Removed 12 models that no event used
- The customizing guide is rewritten and lists every option with its default

## 1.5.2

- Ducks on the water now come up from below: a few bubbles, then one after another with a splash. Before, they only ever appeared on the water behind you

## 1.5.1

- Fixed: ducks hovered above the water. They now sit in it, and lower where the water runs lower
- Fixed: the ducks crossing the road floated too, as they had no feet. Now they do
- Removed the aurora and the veil in the End. Built from glass, they never looked right

## 1.5.0

- Things no longer pop up in front of you. Anything that stands on the ground only appears where nobody can see it: behind you, a hill or a tree. With no such spot, it does not happen this time
- Birds fly in from a distance and settle instead of appearing on the ground
- Fixed: leaves, petals and tumbleweeds in strong wind jumped back. The ones that get far now shrink away, and new ones drift in from upwind
- Fixed: the first step of everything that moves was a jump
- Fixed: the person in the bush sneezed every three seconds while you were near. Once is enough now
- Distant sounds repeat less and stop when done, and the same one stays away for half an hour. Change `sound.again-minutes` in `advanced.yml`
- Flute and piano music is much rarer
- Removed 9 props, 3 sounds and 1 passer-by that overlapped with Random Encounters: picnic, campfire, washing line, fishing rod, signs, snowman, door in the wild, burnt camp, ice stand, hammering, laughter, bells and the man looking for his door. People who stay in one place belong there now; passers-by, flyers, animals and weather belong here

## 1.4.1

- People from the other plugins bring up recent events less often: 45% down to 30% after a right-click, at most every 120 seconds instead of 60
- Fixed: the same story was told twice when several players were around. Everyone in earshot now counts as having heard it
- Not every remark gets an answer, and answers only repeat after all have been used. Tune it under `talk` in `advanced.yml`

## 1.4.0

- Nothing pops out of sight any more. Nothing leaves while somebody is looking, and when it must go, it fades with a little smoke. Travellers keep walking for as long as you watch
- 18 events only for the Nether: a serpent in the lava, a stone ferry, grey walkers, fungi on the move, a bone drum, a hot wind, drifting souls and more
- 14 events only for the End: a ship on the void, somebody fishing off a drifting rock, a shoal of light, chorus trees out walking, a stargazer, star dust and more
- Indoors at night you faintly hear the piano and the dogs outside, and the frogs after rain. Clearer near a window
- Underground bases no longer hear pickaxes, dripping or minecarts. Enough built blocks around you count as a home
- Outside sounds are muffled by walls
- New settings `nether-and-end` and `indoors-sounds`, and in advanced.yml `sound.indoors`, `built-count`, `built` and `ground-nether-end`

## 1.3.0

- New test chest for admins: type `/event menu`, pick an event by category, left-click to make it happen now, right-click to pick a variant
- `/event menu whale` searches
- Everything in it is read from the settings files. Whatever you add shows up after a `reload`, with an icon picked for you. Write `icon` in the event to choose one
- Admins only. Things come out but never go in, you take copies, and it closes by itself on a reload or shutdown

## 1.2.0

- `/event update` now checks and downloads every installed Random plugin at once. `/event update only` does just this one
- Before a download is used, the Minecraft and Java it needs are checked. If this server is too old, the current version stays and you are told what is missing
- If an even newer version comes out before you restart, that one is downloaded instead

## 1.1.1

- Fireflies are back to the number, frequency and length they had in 1.0

## 1.1.0

- Walk towards a sound and you now find who makes it: a pianist, a flute player, a bell ringer, a blacksmith, a woodcutter, people round a fire, dogs, a rooster, a woodpecker, wolves, frogs. They stay until you leave
- Somebody is cooking under the chimney smoke, and somebody is setting off the fireworks
- 13 kinds of weather and moods: strong wind in woods, on plains, with petals and by the sea, sandstorms, blowing snow, aurora, glowing sea, drifting light, diamond dust, fog between the trees, sunshowers and far thunder. The real weather never changes
- Fireflies come more often and stay longer, and now and then there is a night full of them
- New setting `weather-minutes`

## 1.0.2

- `/event help` now ends with a GitHub line. Click it to open this page

## 1.0.1

- While you run, ride or fly, events now happen on the way ahead instead of behind you
- When you stand still, travellers start from closer by
- More frequent by default: big sights about once a day, travellers about 3 times, small things every 1.5 minutes or so

## 1.0.0

The first version.

- 98 events and 124 variants: in the sky, on the road, small creatures, distant sounds, traces of people
- Events lead to others, and follow weather, time, terrain and real dates
- People from RandomCaravan, RandomEncounters and RandomFishing talk about recent events
- Blocks, weather, time and mobs are never changed, and nothing is left behind
