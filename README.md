# Sahed Drones

A Mindustry **v160** (Serpulo) Java mod: a small production chain and a kamikaze drone launcher.

> **Disclaimer:** this mod is fully AI-generated and is **not finished**. It works, but expect rough edges, missing polish, unbalanced numbers and possible bugs. Use at your own risk, especially in multiplayer saves you care about.

## Content

- **Items:** plastic, empty/charged battery, warhead, Shahed payload
- **Blocks:** plastic factory, battery factory, battery charger, warhead factory, Shahed factory, Shahed launcher
- **Unit:** Shahed drone — flies a saved route (up to 8 points) or is possessed by the player
- **Explosion:** GVS-style blast with waves, shockwave and scattered fire

The tech tree attaches to **ECLIPSE** when it is installed, otherwise to vanilla nodes.

## Build

Requires JDK 17+.

```
gradlew jar
```

The mod jar is written to `build/libs/sahedDesktop.jar`.

If `libs/dependencies.jar` (Mindustry v160) is present it is used for compilation; otherwise Gradle downloads it.

## Install

Copy `sahedDesktop.jar` into the Mindustry mods folder:

- Steam: `steamapps/common/Mindustry/saves/mods`
- Windows: `%appdata%/Mindustry/mods`
- Linux: `~/.local/share/Mindustry/mods`
- Android: `Android/data/io.anuke.mindustry/files/mods`

## Links

- Repository: https://github.com/Coolvovanchik/sahed-drones
- Releases: https://github.com/Coolvovanchik/sahed-drones/releases
- Mindustry: https://mindustrygame.github.io/
