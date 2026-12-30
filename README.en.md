# RandomEvents

[繁體中文](README.md) | **English**

A Minecraft server plugin for Paper and Spigot 26.3

[Download](https://github.com/laqian2/RandomEvents/raw/main/release/RandomEvents.jar) | [Report a problem](https://github.com/laqian2/RandomEvents/issues/new/choose)

By qian2

![Artwork, not a screenshot](docs/cover.png)

The world goes about its day. A whale swims overhead, a family moves house with a wardrobe on somebody's head, sparrows leave the fence as you walk up. No announcements, no quests, no rewards. Look down and you miss it.

Everything uses vanilla mechanics, so players install nothing.

## Features

- **144 events, 237 variants**: in the sky, on the road, small creatures, distant sounds, strong winds and blowing snow, and traces of people who just left
- **A touch of fantasy**: dragons, griffin riders, a castle in the sky, treants out for a walk, dwarves going home. Off by default, `/event fantasy` turns it on
- **The Nether and the End have their own**: a serpent in the lava, a stone ferry, a ship on the void, somebody fishing off a drifting rock
- **Nothing pops out of sight**: nothing leaves while somebody is looking, and when it must, it fades
- **Causes and effects**: wind rises before rain and takes somebody's washing, with somebody chasing it. After rain the trees keep dripping, and sometimes there is a rainbow. A meteorite may turn up the day after shooting stars
- **People remember**: merchants from [RandomCaravan](https://github.com/laqian2/RandomCaravan), people from [RandomEncounters](https://github.com/laqian2/RandomEncounters) and fishermen with [RandomFishing](https://github.com/laqian2/RandomFishing) talk about the last few days. None of them is required
- **Every sound has a source**: follow the piano and somebody is playing it
- **Real dates**: lanterns and fireworks turn up on ordinary nights, and are sure to every night of New Year and the lunar festivals
- **Absurd things are rare**: the king is a chicken

## Vanilla stays vanilla

- Blocks, weather, time, spawning, crops and trades are never changed, and villagers and mobs are never touched
- Only display entities, particles and sounds: no collision, no pressure plates or tripwires, no sculk sensors, no mob cap
- Chunks are never loaded, and nothing happens around idle players
- Nothing is left behind after a restart, crash or disconnect

## Install

1. [Download RandomEvents.jar](https://github.com/laqian2/RandomEvents/raw/main/release/RandomEvents.jar) into the server's `plugins` folder
2. Restart the server

The default language is Traditional Chinese. For English, set `language` to `en_us` in `config.yml`.

## Commands

| Command | Use |
| --- | --- |
| `/event sound` | Turn these sounds off or on, only for you |

Admins (permission `event.admin`, given to operators):

| Command | Use |
| --- | --- |
| `/event list` | List every event |
| `/event menu [word]` | Open the test chest and click an event to make it happen |
| `/event come [event] [variant]` | Make one happen now, with Tab completion |
| `/event song <link>` | Add a song from a link to a `.mid` or `.nbs` file |
| `/event song [name]` | Have it played, or see every song |
| `/event stage` | Type it on a stage, facing the audience, and a house band plays there. `pick` lets you point out a spot for each player, `come` calls them now, `skip` moves on to the next song, `remove` takes the stage away |
| `/event tour [sort]` | Show them one by one |
| `/event today` | What is still planned today |
| `/event recent` | What happened lately and who saw it |
| `/event off <event>`, `on <event>` | Switch one event off or back on. `off` alone lists what is off. Shift-click in the test chest does the same |
| `/event fantasy` | Switch fantasy events on or off. Off by default |
| `/event status`, `clear`, `reload`, `update` | What is on now, remove it, reload settings, update every Random plugin (add `only` for just this one) |

## Files

| File | Contents |
| --- | --- |
| `config.yml` | How often, how absurd, what to turn off. Usually all you need |
| `events/` | Every event. Add your own |
| `models/` | What things look like |
| `songs/` | Songs people play on the road. Put your own MIDI (`.mid`) and note block files (`.nbs`) in here. The built-in ones are in `example` |
| `talk.yml` | How people from other plugins bring things up |
| `advanced.yml` | Limits, volume, messages |

More: [all events (spoilers)](docs/EVENTS.en.md), [customizing](docs/CUSTOMIZE.en.md), [changelog](CHANGELOG.en.md)

## For developers

- `HappeningEvent` fires before each event and can be cancelled. `EventsApi` tells you what happened lately. See [customizing](docs/CUSTOMIZE.en.md#other-plugins)
- To build, install JDK 25 and Maven and run `mvn package`

License: [GPL v3](LICENSE)
