# More Drones

A Mindustry **v160** (Serpulo) Java mod: a small production chain and a kamikaze drone launcher.

> **Disclaimer:** this mod is fully AI-generated and is still **unfinished**. It works, but expect rough edges, missing polish and possible bugs. Use at your own risk, especially in multiplayer saves you care about.

## Status

Current release: **0.3.5**. The **balance pass is done**: production times, power draw, block costs and research costs are final for now. Build costs match vanilla blocks of the same tier, and the tech tree attaches to vanilla and ECLIPSE nodes. The mod is not abandoned - development continues with new content, fixes and further balance tweaks in later versions.

## Content

- **Items:** plastic, empty/charged battery, warhead, Shahed payload
- **Blocks:** plastic factory, battery factory, battery charger (25 s per cell), warhead factory, Shahed factory, Shahed launcher
- **Unit:** Shahed drone — flies a saved route (up to 8 points) or is possessed by the player
- **Explosion:** GVS-style blast with waves, shockwave and scattered fire; the Shahed blast does 2x damage in a 1.5x radius
- **Hazards:** charged batteries, warheads (explosiveness 10) and Shahed payloads (12) are explosive items - they detonate with the core, conveyor or factory holding them

The launcher is rotatable: it launches in the direction it faces and refuses to fire when the tile in front is blocked. The route map supports panning, pinch zoom and +/- buttons (the mouse wheel is left to the camera).

On phones the manual flight uses an on-screen analog joystick instead of dragging the camera: the stick drives the drone and the camera follows it smoothly, so the drone stays centered and never stutters.

## Tech tree

The branch opens without any `Produce ...` objectives: once the anchor is researched, the rest is pure research.

| Our node | Parent |
|---|---|
| Plastic factory | ECLIPSE polyethylene, or the vanilla oil extractor without ECLIPSE |
| Battery factory | vanilla **large battery**, research paid in titanium |
| Battery charger | child of the battery factory |
| Warhead factory | vanilla **pyratite mixer** |
| Shahed factory | vanilla **air factory** |
| Shahed launcher | child of the Shahed factory |
| Shahed drone | child of the launcher |

The warhead is a pyratite recipe (30 pyratite, 30 lead, 10 metaglass), so it opens together with pyratite production. The battery line follows the large battery and costs 500 titanium / 1000 lead / 500 silicon (charger: 250 titanium / 600 lead / 300 silicon). Full numbers are in [BALANCE.md](BALANCE.md).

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

- Repository: https://github.com/Pinaplast/more-drones
- Releases: https://github.com/Pinaplast/more-drones/releases
- Mindustry: https://mindustrygame.github.io/
