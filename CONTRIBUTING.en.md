# Contributing

[繁體中文](CONTRIBUTING.md) | **English**

## Reporting a problem

Fill in the form under [Issues](https://github.com/laqian2/RandomEvents/issues/new/choose). If there was an error, include that part of `logs/latest.log`.

## Building

You need JDK 25 and Maven.

```
mvn package
```

The result is `target/RandomEvents.jar`.

## Where things are

| Path | Contents |
| --- | --- |
| `src/main/java/me/qian2/events/` | The code |
| `src/main/java/me/qian2/events/api/` | For other plugins |
| `src/main/java/me/qian2/shared/` | Shared by all four Random plugins. **This is the master copy.** After a change, run `bash .github/shared.sh` in the other three |
| `src/main/resources/` | Default settings |
| `dev/models.py` | Makes `models.yml`. Change prop shapes here |
| `dev/list.py` | Makes the event list |
| `dev/real/` | Fake players for a test server only. **Never use it on a real server** |
| `release/` | Read by the updater. Please do not edit by hand |

## Before you change things

- Use only what both Paper and Spigot have. There is no platform-specific code yet. If some is needed, keep it in one file.
- Never place or break blocks. Spawn entities through `Model.Puppet` so they are tagged, not saved, and cleaned up.
- Write new text as "Chinese | English".
- Contributions are licensed under [GPL v3](LICENSE).
- Documents come in Chinese and English pairs. Change both.
