# Customizing

[繁體中文](CUSTOMIZE.md) | **English**

Save the file and type `/event reload`. Entries with mistakes are skipped and named in the console.

## Add your own event

Create a file in the `events` folder, such as `mine.yml`:

```yaml
my_dogs:
  name: "一群狗 | A pack of dogs"
  type: walk
  size: road
  weight: 10
  when: [day]
  units: ["dog 3~5"]
  speed: 3
  tell: ["{when}一群狗往{dir}跑了，沒有人在追。 | A pack of dogs ran {dir} {when}. Nobody was chasing them."]
```

Type `/event come my_dogs` to see it.

To show who makes a sound, write `units` as `model count size at x y z face degrees`.

| Key | Meaning |
| --- | --- |
| `type` | The sort of event, see below |
| `size` | Which rate it follows: `big` `road` `small` `sound` `weather`. `later` only happens after another event |
| `weight` | Share within its size |
| `when` | `dawn` `day` `dusk` `night`, `clear` `rain` `thunder` `before-rain` `after-rain`, `cave` `cold` `hot`, `nether` `end`. Without weather it needs a dry sky, and `nether` or `end` keep it in that dimension |
| `biomes`, `not-in` | Only here, never here. `*` matches anything |
| `dates` | Real dates, `12-24~12-26` |
| `absurd` | Counts as absurd |
| `indoors` | Whether a sound is heard inside. Left out, those with `units` are |
| `poof` | The particle shown while it fades, `none` for nothing |
| `units` | What appears: `model count size` |
| `variants` | Variants. Keys inside replace the outer ones |
| `then` | What follows: `event days chance` |
| `tell`, `see`, `missed` | Said afterwards, at the moment, and when nobody saw it |

Any number can be a range such as `3~7`.

## Types

| type | What it is | Common keys |
| --- | --- | --- |
| `fly` | Passes overhead | `form` (v, loose, line) `gap` `speed` `height` `aside` `wave` `bend` `lean` |
| `walk` | Passes on the ground | `speed` `gap` `pass` (how close) `say` `speaker` |
| `perch` | Sits nearby and flees | `spots` (blocks) `shy` `flee` (fly, run, dive) `flies` |
| `flutter` | Flits about one spot | `spots` `roam` `pace` |
| `still` | Lies on the ground | `distance` `minutes` `vanish` (gone when this close) |
| `sound` | A distant sound | `steps` or `tune` `repeat` `pause` `distance` `shy` `lasts`, `units` (what is there) |
| `air` | Particles only | `shape` (around, column, whirl, burst) `particles` `over` |
| `wind` | Wind in gusts | `units` (what it carries) `particles` `speed` `count` |
| `meteor`, `arc` | Shooting stars, rainbows | `gap` `huge`, `bands` `span` |

## Your own models

Add a section to `models.yml`, one piece per line:

```yaml
my_box:
  parts:
    - "oak_planks; at 0 0.5 0; size 1 1 1"
    - "lantern; at 0 1.2 0; size 0.6 0.6 0.6; glow"
```

`at` is the centre, y 0 is the ground and +z is forward. Fewer pieces cost less. Try to stay under 40 even for something big.

## Other plugins

What happened lately:

```java
for (Happening h : EventsApi.recent()) h.name();
String line = EventsApi.gossip(npc.getLocation()); // something to say, may be null
```

To stop some events, listen to `HappeningEvent` and cancel it.

To let people from your own plugin join the talk, give them a scoreboard tag and add it to `talk.tags` in `advanced.yml`.
