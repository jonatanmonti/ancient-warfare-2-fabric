# Ancient Warfare 2: Unofficial Fabric Port

Source code of an unofficial port of [Ancient Warfare 2](https://github.com/P3pp3rF1y/AncientWarfare2) to Fabric for Minecraft 26.4.1, built on [Ancient Warfare Legacy](https://github.com/Steaf23/AncientWarfare).

It is not made, endorsed or supported by the authors of those projects. Please do not report problems with this port to them. Most of the porting code was written with an AI assistant.

## Requirements to play

Fabric Loader, Fabric API and [Trinkets Updated](https://modrinth.com/mod/trinkets-updated), for Minecraft 26.4.1.

## Build

You need JDK 25.

```
./gradlew :26.4.1:runDatagen
./gradlew :26.4.1:build
```

The first command creates the generated files and has to run before the second. The jar is in `versions/26.4.1/build/libs`.

## Folders

- `src`: the code and the resources
- `aw2_data`: resources of the original mod that the structures, towns and other data are converted from. Its sound files are left out
- `tools`: scripts that convert recipes, sounds, decoration and the manual of the original

## Credits and license

`CREDITS.md` and `STRUCTURE-CREDITS.md` name the authors. Licensed under the GNU General Public License, version 3 or later: see `LICENSE`.
