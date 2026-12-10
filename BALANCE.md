# Balance plan (0.3.0)

This file records the intended numbers for the More Drones production chain. Source is not changed until the code audit is finished.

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
| Plastic factory | 120 copper, 90 lead, 70 graphite |
| Battery factory | 130 copper, 120 lead, 60 graphite, 30 silicon |
| Battery charger | 180 copper, 150 lead, 80 silicon, 70 graphite |
| Warhead factory | 260 copper, 230 lead, 140 silicon, 110 titanium, 80 metaglass |
| Shahed factory | 240 copper, 190 lead, 120 silicon, 110 titanium, 70 metaglass |
| Shahed launcher | 260 copper, 220 lead, 150 silicon, 130 titanium, 80 metaglass |

## Research placement

With ECLIPSE installed, the entry points hang off ECLIPSE resource nodes instead of generic vanilla nodes. Node names below were checked against the installed `palle00eclipse-build.zip` (content names are prefixed with the mod name `eclipse-`; ECLIPSE builds a TechNode for every content in its families, so all of these exist).

| Our node | ECLIPSE parent | Vanilla fallback |
|---|---|---|
| Plastic factory | `eclipse-polyethylene` | `oil-extractor` |
| Battery factory | `eclipse-lead-acid-cell` | `silicon-smelter` |
| Charger | child of battery factory node | same |
| Shahed factory | `eclipse-control-unit` | `air-factory` |
| Warhead factory | child of shahed factory node | same |
| Launcher | child of shahed factory node | same |
| Drone unit | child of launcher node | same |

Why these parents:

- `eclipse-polyethylene` is ECLIPSE's first plastic, so "we make our own plastic" follows it naturally;
- `eclipse-lead-acid-cell` is ECLIPSE's rechargeable cell, the direct analogue of our empty battery;
- `eclipse-control-unit` is ECLIPSE's controller item - the right tier for an autonomous kamikaze airframe, and it already requires microchips;
- the rest of the chain stays attached to our own nodes, so it reads as one branch instead of five unrelated roots.

The `attach` helper must log a warning when the preferred ECLIPSE node is not found and it had to use the vanilla fallback, so a future ECLIPSE rename does not silently move the branch.

Research costs (items):

| Node | Cost |
|---|---|
| Plastic factory | 60 copper, 50 lead, 40 graphite |
| Battery factory | 80 copper, 80 lead, 40 silicon |
| Battery charger | 80 copper, 70 lead, 50 silicon, 40 graphite |
| Shahed factory | 120 copper, 110 lead, 90 silicon, 90 titanium, 60 metaglass |
| Warhead factory | 130 copper, 110 lead, 90 silicon, 80 titanium, 60 metaglass |
| Launcher | 150 copper, 130 lead, 100 silicon, 90 titanium, 60 metaglass |
| Drone unit | 50 silicon, 40 titanium |

## 0.3.4 changes

- Drone kamikaze blast: **2x damage** (~4950 total, was ~2478) and **1.5x radius** (8 -> 12). The blast still arrives in GVS-style waves with fire.
- Charged batteries are **explosive items** (`explosiveness = 2`), so a destroyed core or conveyor carrying them detonates like blast compound.
- The Shahed payload item is explosive too (`explosiveness = 12`), so stored payloads go off with the container.
- Charger effects: the random `sparkShoot` spray is replaced with short electric arcs across the cell plus a soft pulsing light while charging.
- Tech tree: the `Produce ...` objectives on charger / Shahed factory / warhead factory / launcher are removed, so once the ECLIPSE anchor opens the branch only needs research, not production quotas.

## Not changed

- launcher cooldown: 40 s;
- shahed factory recipe and item capacities;
- block build costs and research costs;
- drone lifetime: 60 s.

## Rollout

Apply together with the audit fixes, rebuild with `classes.dex`, bump to 0.3.0, publish release `More Drones v0.3.0 [v160]` with `MoreDrones.jar`.
