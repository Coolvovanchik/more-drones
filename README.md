# More Drones

A Mindustry **v160** (Serpulo) Java mod: a small production chain and a kamikaze drone launcher.

> **Disclaimer:** this mod is fully AI-generated and is still **unfinished**. It works, but expect rough edges, missing polish and possible bugs. Use at your own risk, especially in multiplayer saves you care about.

## Status

The **balance pass is done** (v0.3.0): production times, power draw, block costs and research costs are final for now, and the tech tree attaches to ECLIPSE resources. The mod is not abandoned - development continues with new content, fixes and further balance tweaks in later versions.

## Content

- **Items:** plastic, empty/charged battery, warhead, Shahed payload
- **Blocks:** plastic factory, battery factory, battery charger, warhead factory, Shahed factory, Shahed launcher
- **Unit:** Shahed drone — flies a saved route (up to 8 points) or is possessed by the player
- **Explosion:** GVS-style blast with waves, shockwave and scattered fire
- **Hazards:** charged batteries, warheads and Shahed payloads are explosive items - they detonate with the core, conveyor or factory holding them

The launcher is rotatable: it launches in the direction it faces and refuses to fire when the tile in front is blocked. The route map supports panning, pinch zoom and +/- buttons (the mouse wheel is left to the camera).

On phones the manual flight uses an on-screen analog joystick instead of dragging the camera: the stick drives the drone and the camera follows it smoothly, so the drone stays centered and never stutters.

The tech tree attaches to **ECLIPSE** when it is installed, otherwise to vanilla nodes.

## Build

Requires JDK 17+.

```
gradlew jar
```

The mod jar is written to `build/libs/MoreDrones.jar`.

If `libs/dependencies.jar` (Mindustry v160) is present it is used for compilation; otherwise Gradle downloads it.

### Android

Mindustry on Android loads java mods through `DexClassLoader`, so the jar must also contain `classes.dex`. The `jar` task runs `d8` from the Android SDK when it can find one (`ANDROID_HOME`, `ANDROID_SDK_ROOT` or the default Windows path) and packs `classes.dex` next to the normal class files. One jar then works on both desktop and Android. If no Android SDK is found the build still succeeds, but the jar will not load on Android.

## Install

Copy `MoreDrones.jar` into the Mindustry mods folder:

- Steam: `steamapps/common/Mindustry/saves/mods`
- Windows: `%appdata%/Mindustry/mods`
- Linux: `~/.local/share/Mindustry/mods`
- Android: `Android/data/io.anuke.mindustry/files/mods`

Or install it from the in-game mod browser.

## Links

- Repository: https://github.com/Coolvovanchik/more-drones
- Releases: https://github.com/Coolvovanchik/more-drones/releases
- Mindustry: https://mindustrygame.github.io/
