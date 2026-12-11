# Balance (0.4.1)

This file records the numbers shipped in the More Drones production chain.

## Power model

Mindustry power is stored per **tick**:

- `consumePower(x)` means `x` power units per tick.
- The UI shows `x * 60` as "power/second".
- Total energy spent by a craft is roughly `x * craftTime` (ticks).

So `consumePower(3f)` is displayed as **180 power/s**, not 3/s.

Reference points:

- vanilla `impact-reactor` and `tetrative-reconstructor`: 25/tick (1500/s shown), `advanced-launch-pad`: 8/tick (480/s), `overdrive-dome`: 10/tick (600/s);
- ECLIPSE `chip-fabricator`: 8/tick (480/s), `titan-manufacturing-complex`: 40/tick (2400/s), most ECLIPSE machines: 0.5-6/tick.

Our line is deliberately in the upper mid-game range: each machine is a real grid investment, not a free add-on.

## Recipes and power

| Block | Craft time | Inputs | Output | Power (tick) | Power (shown /s) |
|---|---|---|---|---|---|
| Plastic factory | 120f (2 s) | 3 spore pod, 0.25 oil/s | 2 plastic | 4.0 | 240 |
| Battery factory | 150f (2.5 s) | 2 copper, 4 lead, 1 silicon, 0.2 water/s | 1 empty battery | 4.0 | 240 |
| Battery charger | 1500f (25 s) | 1 empty battery | 1 charged battery | 1.667 (2500 total) | 100 |
| Warhead factory | 300f (5 s) | 30 pyratite, 30 lead, 10 metaglass | 1 warhead | 8.0 | 480 |
| Shahed factory | 600f (10 s) | 1 charged battery, 30 plastic, 20 silicon, 15 graphite, 25 metaglass, 1 warhead | 1 shahed payload | 18.0 | 1080 |

Warhead recipe (0.3.4): 30 pyratite replaces blast compound, lead and metaglass are unchanged. The charger cycle is 25 s from 0.3.4 (was 60 s), so one battery costs 2500 power instead of 6000.

Energy per craft (power/tick x craftTime): plastic 480, battery 600, warhead 2400, shahed payload 10800, charged battery 2500.

Shahed factory gains **silicon** (20) compared to 0.2.0: the airframe is electronics, and silicon is a vanilla mid-tier gate. Warhead recipe stays as requested.

Item capacities: shahed factory 100 (inputs total 92), warhead factory 60 (inputs 50), charger 4.

## Throughput budget

One drone needs:

- 30 plastic -> 30 s of one plastic factory
- 20 silicon -> 30 s of one silicon smelter
- 15 graphite -> 22.5 s of one graphite press
- 25 metaglass -> 12.5 s of one kiln
- 1 warhead -> 5 s craft, limited by pyratite supply
- 1 charged battery -> 25 s per charger

With one factory of each and one charger: about **30 s per drone**. The launcher cooldown stays at 40 s, so one launcher stays slightly slower than one production line and does not outrun it.

Total power draw of a fully running line: 240 + 240 + 480 + 1080 + 100 = **2140/s** (35.67/tick). That is about six and a half steam generators (or one small impact-reactor setup) and is meant to be the main cost of the chain, on par with ECLIPSE's heavy machinery.

## Block build costs

| Block | Cost |
|---|---|
| Plastic factory | 60 copper, 50 lead, 40 graphite |
| Battery factory | 60 copper, 90 lead, 40 graphite, 30 titanium |
| Battery charger | 70 copper, 100 lead, 50 silicon, 40 titanium |
| Warhead factory | 120 copper, 100 lead, 80 silicon, 60 titanium, 40 metaglass |
| Shahed factory | 140 copper, 120 lead, 100 silicon, 80 titanium, 50 metaglass |
| Shahed launcher | 160 copper, 140 lead, 110 silicon, 90 titanium, 60 metaglass |

## Research placement

With ECLIPSE installed, the entry points hang off ECLIPSE resource nodes instead of generic vanilla nodes. Node names below were checked against the installed `palle00eclipse-build.zip` (content names are prefixed with the mod name `eclipse-`; ECLIPSE builds a TechNode for every content in its families, so all of these exist).

| Our node | Parent (both vanilla and ECLIPSE) |
|---|---|
| Plastic factory | `eclipse-polyethylene` (ECLIPSE) / `oil-extractor` (vanilla) |
| Battery factory | `battery-large` (vanilla) |
| Charger | child of battery factory node |
| Shahed factory | `air-factory` (vanilla mid-game) |
| Warhead factory | `pyratite-mixer` (vanilla) |
| Launcher | child of shahed factory node |
| Drone unit | child of launcher node |

Why these parents:

- `eclipse-polyethylene` is ECLIPSE's first plastic, so "we make our own plastic" follows it naturally; without ECLIPSE the plastic factory uses `oil-extractor`;
- the battery line is gated by the vanilla **large battery**: a rechargeable cell is the exact analogue of our empty battery, and it puts the line at the titanium tier without needing ECLIPSE's electronics;
- `eclipse-control-unit` was the original gate for the Shahed branch, but it sits at the end of ECLIPSE's electronics chain; the drone line is mid-game content, so it hangs off the vanilla `air-factory` in both trees;
- the warhead is a pyratite recipe, so its factory hangs off the vanilla `pyratite-mixer`;
- the rest of the chain stays attached to our own nodes, so it reads as one branch instead of five unrelated roots.

Research costs (items):

| Node | Cost |
|---|---|
| Plastic factory | 60 copper, 50 lead, 40 graphite |
| Battery factory | 500 titanium, 1000 lead, 500 silicon |
| Battery charger | 250 titanium, 600 lead, 300 silicon |
| Shahed factory | 120 copper, 110 lead, 90 silicon, 90 titanium, 60 metaglass |
| Warhead factory | 130 copper, 110 lead, 90 silicon, 80 titanium, 60 metaglass |
| Launcher | 150 copper, 130 lead, 100 silicon, 90 titanium, 60 metaglass |
| Drone unit | 50 silicon, 40 titanium |
| Cargo drone factory | 700 titanium, 1100 lead, 550 silicon, 220 metaglass |
| Cargo drone (item) | 100 silicon, 80 titanium |
| Cargo station | 1800 titanium, 3000 lead, 1200 silicon, 500 metaglass + produce one cargo drone |
| Liquid station | 1800 titanium, 3000 lead, 1200 silicon, 700 metaglass + produce one cargo drone |

## 0.4.1 changes

Multiplayer sync and edge-case fixes; no recipe, power, cost or stat changes.

- Cargo and liquid stations send a compact snapshot (base health/items/power plus phase, link, drone id, job target, cooldown, return timer, parked flag and pad animation) instead of re-sending the whole save block every 6 seconds.
- The receiving station reserves room for cargo that is already in the air, so it cannot fill up mid-flight and force the shipment to fly back.
- A destroyed sender clears its parked drone on the receiver immediately; stale parked flags are repaired on load and during play.
- Corrupt saved flight state (outbound leg with no drone) recovers to idle instead of wedging the station; a station can no longer deliver to itself through a corrupt job link.
- Stations now report **No power** instead of looking ready while unable to launch.
- Excess empty batteries are dumped back to neighbours, and legacy saves cannot put a kit or battery into the transit buffer.
- Electro station: discharging now reports active, the base draw runs so the team/status overlay is visible, and the leftover sprite debug log was removed.

## 0.4.0 changes

Cargo drone logistics line (capsules were dropped; normal items and liquids are carried):

| Item / block | Numbers |
|---|---|
| Cargo drone (item) | 80 silicon, 60 titanium, 40 metaglass, 1 charged battery |
| Drone factory | 3x3, 10 s craft, 3/tick (180/s), item capacity 200 |
| Cargo station | 3x3, 3/tick (180/s), 200 items per trip, minimum 40 to launch |
| Liquid station | 3x3, 3/tick (180/s), 400 liquid per trip, minimum 200 to launch |
| Cargo drone | 350 HP, hitSize 12, speed 1.9, no weapons, not counted in the unit cap |

- One charged battery powers a full round trip (there and back), swapped only at the sending station; 4 charged and 10 empty slots; 20 s cooldown after the drone parks; one drone per linked pair.
- While parked the drone is a folded kit on its pad (the station draws it); it becomes a unit only in flight, so it never circles the station. The receiving station dumps the delivered cargo to adjacent blocks.
- The receiver must have room for the whole cargo, otherwise the drone stays home; the battery, cargo and current leg survive save/load.
- Death blast uses the pre-0.3.4 Shahed numbers: explosiveness 198, radius 8, no fire scatter.
- Item slots per station: 1 drone + 4 charged + 10 empty + 200 cargo = 215 item capacity; the liquid station has 15 item slots and 400 liquid.
- Build costs: cargo station 160/140/120/100/60, liquid station 150/130/120/100/70, drone factory 170/140/120/100/60 (copper/lead/silicon/titanium/metaglass).
- Research: the drone factory is a child of our **Shahed factory**; the drone kit is its child. The cargo station is attached to the vanilla **titanium conveyor** and the liquid station to the vanilla **pulse conduit**, with a deliberately huge price tag (1800 titanium / 3000 lead / 1200 silicon); both also require the first produced cargo drone kit before they can be researched. Research costs: factory 700 titanium / 1100 lead / 550 silicon / 220 metaglass, kit 100 silicon / 80 titanium, cargo station 1800 titanium / 3000 lead / 1200 silicon / 500 metaglass, liquid station 1800 titanium / 3000 lead / 1200 silicon / 700 metaglass.

## 0.3.5 changes

- Warhead factory is researched after the vanilla **pyratite mixer**, not after the Shahed factory: the warhead is a pyratite recipe, so it opens with pyratite production.
- Warhead item explosiveness raised to 10 (payload stays 12), and its description now warns that it detonates with its container.
- Battery factory and charger now sit after the vanilla **large battery**, with titanium-heavy research costs.
- Battery factory and charger build costs were lowered to vanilla factory level and now require titanium: factory 60 copper / 90 lead / 40 graphite / 30 titanium, charger 70 copper / 100 lead / 50 silicon / 40 titanium.
- All block build costs were rescaled to vanilla tiers: plastic factory 60/50/40, warhead factory 120/100/80/60/40, Shahed factory 140/120/100/80/50, launcher 160/140/110/90/60 (copper/lead/silicon/titanium/metaglass).

## 0.3.4 changes

- Drone kamikaze blast: **2x damage** (~4950 total, was ~2478) and **1.5x radius** (8 -> 12). The blast still arrives in GVS-style waves with fire.
- Charged batteries are **explosive items** (`explosiveness = 2`), so a destroyed core or conveyor carrying them detonates like blast compound.
- The Shahed payload item is explosive too (`explosiveness = 12`), so stored payloads go off with the container.
- Charger effects: the random `sparkShoot` spray is replaced with short electric arcs across the cell plus a soft pulsing light while charging.
- Tech tree: the `Produce ...` objectives on charger / Shahed factory / warhead factory / launcher are removed, so once the ECLIPSE anchor opens the branch only needs research, not production quotas.

## Not changed

- launcher cooldown: 40 s;
- shahed factory recipe and item capacities;
- production recipes and power draw;
- drone lifetime: 60 s.

## Rollout

Published as release `More Drones v0.4.1 [v160]` with `MoreDrones.jar`, built with `classes.dex`.
