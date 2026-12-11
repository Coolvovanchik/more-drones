# More Drones

A Mindustry **v160** (Serpulo) Java mod: a small production chain and a kamikaze drone launcher.

> **Disclaimer:** this mod is fully AI-generated and is still **unfinished**. It works, but expect rough edges, missing polish and possible bugs. Use at your own risk, especially in multiplayer saves you care about.

## Status

Current release: **0.4.1**. The **balance pass is done**: production times, power draw, block costs and research costs are final for now. Build costs match vanilla blocks of the same tier, and the tech tree attaches to vanilla and ECLIPSE nodes. The mod is not abandoned - development continues with new content, fixes and further balance tweaks in later versions.

0.4.0 adds a cargo drone logistics line - a drone factory produces cargo drones as items, and a pair of cargo/liquid stations ships up to 200 items or 400 liquid per automatic round trip - and a 3x3 electro station with a 1000 power buffer.

0.4.1 hardens that line for multiplayer: station links, flight phase, drone position, cooldown and the parked drone now travel in a compact sync packet instead of a full save blob, and several edge cases were fixed (stale parked drones after a destroyed sender, receivers filling up mid-flight, corrupt saved flight state, and the missing no-power status).

## Content

- **Items:** plastic, empty/charged battery, warhead, Shahed payload, cargo drone
- **Blocks:** plastic factory, battery factory, battery charger (25 s per cell), electro station (1000 power), warhead factory, Shahed factory, Shahed launcher, cargo drone factory, cargo station, liquid station
- **Units:** Shahed drone - flies a saved route (up to 8 points) or is possessed by the player; cargo drone - flies a fixed A-to-B route automatically and never fights
- **Explosion:** GVS-style blast with waves, shockwave and scattered fire; the Shahed blast does 2x damage in a 1.5x radius. A shot-down cargo drone only pops with a small transport-sized blast
- **Hazards:** charged batteries, warheads (explosiveness 10) and Shahed payloads (12) are explosive items - they detonate with the core, conveyor or factory holding them

The launcher is rotatable: it launches in the direction it faces and refuses to fire when the tile in front is blocked. The route map supports panning, pinch zoom and +/- buttons (the mouse wheel is left to the camera).

Cargo stations work in pairs: pick the second station from the list in the first station's menu (or tap it), then draw up to 8 waypoints on the map. The link is shown only in the station menu (no world line) and survives save/load. The sending station keeps one cargo drone, 4 charged batteries and 10 empty ones; one charged battery lasts a full round trip, and a full empty buffer stops shipments until the empties are taken out. The drone parks on the station pad between flights (it only exists as a unit while flying), and a receiving station hands the delivered cargo to its neighbours.

On phones the manual flight uses an on-screen analog joystick instead of dragging the camera: the stick drives the drone and the camera follows it smoothly, so the drone stays centered and never stutters.

## Tech tree

Most of the branch is pure research. The two cargo stations additionally require the first cargo drone kit to be produced before they can be researched.

| Our node | Parent |
|---|---|
| Plastic factory | ECLIPSE polyethylene, or the vanilla oil extractor without ECLIPSE |
| Battery factory | vanilla **large battery**, research paid in titanium |
| Battery charger | child of the battery factory |
| Warhead factory | vanilla **pyratite mixer** |
| Shahed factory | vanilla **air factory** |
| Shahed launcher | child of the Shahed factory |
| Shahed drone | child of the launcher |
| Cargo drone factory | child of our **Shahed factory** |
| Cargo drone (item) | child of the cargo drone factory |
| Cargo station | vanilla **titanium conveyor**, requires one produced cargo drone |
| Liquid station | vanilla **pulse conduit**, requires one produced cargo drone |

The warhead is a pyratite recipe (30 pyratite, 30 lead, 10 metaglass), so it opens together with pyratite production. The battery line follows the large battery and costs 500 titanium / 1000 lead / 500 silicon (charger: 250 titanium / 600 lead / 300 silicon). The cargo drone factory follows the Shahed branch. Both stations are placed next to the vanilla titanium conveyor and pulse conduit and cost 1800 titanium / 3000 lead / 1200 silicon, but they cannot be researched until the first cargo drone kit has been produced. Full numbers are in [BALANCE.md](BALANCE.md).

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

For multiplayer, install the same mod version on the host and on every client; Mindustry refuses to connect when the mod versions differ.

## Links

- Repository: https://github.com/Pinaplast/more-drones
- Releases: https://github.com/Pinaplast/more-drones/releases
- Mindustry: https://mindustrygame.github.io/
