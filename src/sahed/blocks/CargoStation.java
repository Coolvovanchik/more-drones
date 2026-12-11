package sahed.blocks;

import arc.Core;
import arc.graphics.g2d.Draw;
import arc.graphics.g2d.Fill;
import arc.graphics.g2d.TextureRegion;
import arc.math.Angles;
import arc.math.Interp;
import arc.math.Mathf;
import arc.math.geom.Point2;
import arc.math.geom.Vec2;
import arc.scene.ui.Label;
import arc.scene.ui.layout.Table;
import arc.struct.Seq;
import arc.util.Nullable;
import arc.util.Time;
import arc.util.io.Reads;
import arc.util.io.Writes;
import mindustry.content.Fx;
import mindustry.gen.Building;
import mindustry.gen.Groups;
import mindustry.gen.Unit;
import mindustry.graphics.Layer;
import mindustry.graphics.Pal;
import mindustry.type.Category;
import mindustry.type.Item;
import mindustry.type.ItemSeq;
import mindustry.type.Liquid;
import mindustry.ui.Bar;
import mindustry.world.Block;
import mindustry.world.meta.BlockGroup;
import sahed.ai.CargoAI;
import sahed.content.SEffects;
import sahed.content.SItems;
import sahed.content.SUnitTypes;
import sahed.ui.RouteMap;

import static mindustry.Vars.*;

/**
 * One block for both ends of a cargo line: link it to a station of the same type
 * and it ships its contents there with a cargo drone.
 *
 * <p>The drone is stored as a folded kit in the station while it is parked, and
 * becomes a unit only while it flies. All trip state lives on the sending
 * station, so saving and loading does not lose the cargo.</p>
 */
public class CargoStation extends Block{
    public static final int maxRoutePoints = 8;

    /** true for the liquid variant. */
    public final boolean liquidMode;
    /** How many items one trip moves. */
    public int cargoCapacity = 200;
    /** How much liquid one trip moves (liquid variant). */
    public float cargoLiquidCapacity = 400f;
    public int maxCharged = 4, maxEmpty = 10, maxKits = 1;
    public float minItems = 40f, minLiquid = 200f;
    public float cooldownTime = 20f * 60f;
    /** Pause at the receiving station after unloading, before the return leg. */
    public float returnDelay = 20f * 60f;
    public float arrivalPad = 8f;
    /** Ticks a flying drone may stay missing before it counts as shot down. */
    public float missingGrace = 30f;
    /** Ticks the station waits for a drone to fly over to a waypoint before skipping it. */
    public float waypointGrace = 10f * 60f;

    public CargoStation(String name, boolean liquidMode){
        super(name);
        this.liquidMode = liquidMode;
        size = 3;
        solid = true;
        update = true;
        sync = true;
        configurable = true;
        saveConfig = false;
        hasItems = true;
        hasLiquids = liquidMode;
        hasPower = true;
        itemCapacity = liquidMode ? maxKits + maxCharged + maxEmpty : cargoCapacity + maxKits + maxCharged + maxEmpty;
        liquidCapacity = liquidMode ? cargoLiquidCapacity : 0f;
        destructible = true;
        health = 900;
        category = Category.distribution;
        group = BlockGroup.transportation;
        consumePower(3f);
    }

    @Override
    public void setBars(){
        super.setBars();
        addBar("more-drones-cargo", (CargoStationBuild b) -> new Bar(
            () -> Core.bundle.get(liquidMode ? "bar.more-drones-cargo-liquid" : "bar.more-drones-cargo-items"),
            () -> Pal.items,
            () -> liquidMode
                ? Mathf.clamp(b.liquids.currentAmount() / liquidCapacity)
                : Mathf.clamp(b.cargoCount() / (float)cargoCapacity)
        ));
        addBar("more-drones-cooldown", (CargoStationBuild b) -> new Bar(
            () -> Core.bundle.get("bar.more-drones-cooldown"),
            () -> Pal.ammo,
            () -> 1f - Mathf.clamp(b.cooldown / cooldownTime)
        ));
    }

    public class CargoStationBuild extends Building implements RouteMap.RouteHost{
        public static final int phaseIdle = 0, phaseOut = 1, phaseBack = 2;

        public Seq<Vec2> route = new Seq<>();
        public int link = -1;
        public int droneId = -1;
        public int jobLink = -1;
        public int phase = phaseIdle;
        public int navIndex;
        public float cooldown;
        /** Time left before the drone leaves the receiver and flies home. */
        public float returnWait;
        public float missing;
        public float navWait;

        /** Landing animation, 1 at touchdown and 0 when finished. */
        public float dockAnim;
        /** Frames left of continuous pad dust after a touchdown or liftoff. */
        public float padFx;
        public float padFxTimer;
        /** The drone is currently parked on this station as a guest (receiver side). */
        public boolean parked;
        /** Cached: another station links here, so this one is a receiver. */
        public boolean receiver;
        /** Cached position of a station that links here, or -1; refreshed by the periodic scan. */
        public int incomingPos = -1;
        public float scanTimer, dumpTimer;

        /** Cargo that is currently on the drone, or waiting to be picked up again. */
        public ItemSeq transit = new ItemSeq();
        public @Nullable Liquid transitLiquid;
        public float transitLiquidAmount;

        // ---- item / liquid acceptance -------------------------------------------------

        boolean special(Item item){
            return item == SItems.droneKit || item == SItems.batteryCharged || item == SItems.batteryEmpty;
        }

        public int cargoCount(){
            int total = items.total();
            total -= items.get(SItems.droneKit) + items.get(SItems.batteryCharged) + items.get(SItems.batteryEmpty);
            return Math.max(total, 0);
        }

        /** The kit and one spent cell are out on a trip: their slots stay reserved. */
        boolean away(){
            return phase != phaseIdle || droneId >= 0;
        }

        /** Free room in the slot that accepts this item, ignoring the global buffer. */
        int slotRoom(Item item){
            int reserved = away() ? 1 : 0;
            if(item == SItems.droneKit) return maxKits - items.get(item) - reserved;
            if(item == SItems.batteryCharged) return maxCharged - items.get(item);
            if(item == SItems.batteryEmpty) return maxEmpty - items.get(item) - reserved;
            if(liquidMode) return 0;
            //keep room for cargo that is already flying here, so a busy receiver cannot
            //fill up while the drone is in the air and force the cargo to fly back
            return cargoCapacity - cargoCount() - inboundCargo();
        }

        /** Normal cargo on an inbound drone owned by the station linked here. */
        int inboundCargo(){
            CargoStationBuild src = incoming();
            if(src == null || src.phase != phaseOut || src.jobLink != pos()) return 0;
            int sum = 0;
            for(Item item : content.items()){
                if(!special(item)) sum += src.transit.get(item);
            }
            return sum;
        }

        @Override
        public boolean acceptItem(Building source, Item item){
            return slotRoom(item) > 0 && items.total() < itemCapacity;
        }

        @Override
        public int getMaximumAccepted(Item item){
            return Math.max(0, Math.min(slotRoom(item), itemCapacity - items.total()));
        }

        @Override
        public boolean acceptLiquid(Building source, Liquid liquid){
            if(!liquidMode) return false;
            //while our own drone is away the tank is booked for its cargo: no other liquid may enter
            if(transitLiquid != null && transitLiquid != liquid) return false;
            CargoStationBuild src = incoming();
            if(src != null && src.phase == phaseOut && src.jobLink == pos() && src.transitLiquid != null){
                //an inbound tank is booked for its cargo: only that liquid, and only into the free part
                if(src.transitLiquid != liquid) return false;
                return (liquids.current() == liquid || liquids.currentAmount() < 0.2f)
                    && liquids.currentAmount() + src.transitLiquidAmount < liquidCapacity - 0.001f;
            }
            return (liquids.current() == liquid || liquids.currentAmount() < 0.2f)
                && liquids.currentAmount() < liquidCapacity - 0.001f;
        }

        // ---- helpers -----------------------------------------------------------------

        public @Nullable CargoStationBuild partner(){
            if(link == -1 || world == null) return null;
            Building b = world.build(link);
            return b instanceof CargoStationBuild c && c != this && c.block == block && c.team == team ? c : null;
        }

        public @Nullable CargoStationBuild dest(){
            if(jobLink == -1 || world == null) return null;
            Building b = world.build(jobLink);
            return b instanceof CargoStationBuild c && c != this && c.block == block && c.team == team ? c : null;
        }

        public @Nullable Unit drone(){
            if(droneId < 0) return null;
            Unit u = Groups.unit.getByID(droneId);
            return u != null && u.isValid() && !u.dead && u.team == team && u.type == SUnitTypes.cargoDrone ? u : null;
        }

        /** The folded drone sits in its slot while parked. */
        boolean hasKit(){
            return items.get(SItems.droneKit) > 0;
        }

        boolean powered(){
            return power != null && power.status > 0.001f;
        }

        void syncNow(){
            if(net.server()) mindustry.core.NetServer.syncBuilding(this);
        }

        /** Scans for a station that links here; only run by the periodic scan. */
        int findIncomingPos(){
            if(world == null) return -1;
            for(Building b : Groups.build){
                if(b instanceof CargoStationBuild c && c != this && c.block == block && c.team == team && c.link == pos()){
                    return c.pos();
                }
            }
            return -1;
        }

        /** Receiver side resolved from the cached position; cheap enough for the UI. */
        @Nullable
        CargoStationBuild incoming(){
            if(incomingPos == -1 || world == null) return null;
            Building b = world.build(incomingPos);
            return b instanceof CargoStationBuild c && c != this && c.block == block && c.team == team && c.link == pos() ? c : null;
        }

        // ---- server logic ------------------------------------------------------------

        @Override
        public void updateTile(){
            if(cooldown > 0f) cooldown = Math.max(cooldown - Time.delta, 0f);
            if(returnWait > 0f) returnWait = Math.max(returnWait - Time.delta, 0f);
            if(dockAnim > 0f) dockAnim = Math.max(dockAnim - Time.delta / 30f, 0f);

            //dust keeps trickling out of the pad for the whole landing, not just one burst
            if(padFx > 0f){
                padFx = Math.max(padFx - Time.delta, 0f);
                if(!headless){
                    padFxTimer += Time.delta;
                    if(padFxTimer >= 2.5f){
                        padFxTimer = 0f;
                        float angle = Mathf.random(360f);
                        float radius = Mathf.random(size * tilesize * 0.28f, size * tilesize * 0.5f);
                        SEffects.padPuff.at(
                            x + Angles.trnsx(angle, radius),
                            y + Angles.trnsy(angle, radius) + 2f
                        );
                    }
                }
            }

            //kept before the client early-return: clients need the link cache for the UI too
            scanTimer += Time.delta;
            if(scanTimer >= 30f){
                scanTimer = 0f;
                incomingPos = findIncomingPos();
                receiver = link == -1 && incomingPos != -1;
            }

            //the parked guest only exists while its own sender is paused here; repair a
            //stale flag left by a lost sync, a destroyed sender or an unloaded save
            if(parked){
                CargoStationBuild src = incoming();
                //clients only require a valid sender: the receiver's parked flag and the
                //sender's live state arrive in separate packets, so phase/drone checks here
                //would erase a freshly parked drone whenever the packets arrive out of order
                boolean stale = src == null || src.dest() != this;
                if(!net.client()){
                    stale |= src.droneId >= 0 || src.phase != phaseBack;
                }
                if(stale){
                    parked = false;
                    syncNow();
                }
            }

            if(net.client()) return;

            //a corrupt save can land here with an outbound leg but no drone: recover it
            if(phase == phaseOut && droneId < 0){
                loseDrone();
                return;
            }

            dumpTimer += Time.delta;
            if(dumpTimer >= 2f){
                dumpTimer = 0f;
                //a spent cell goes back to a charger or storage next to the station
                if(items.get(SItems.batteryEmpty) > 0) dump(SItems.batteryEmpty);
                //over-capacity empties (legacy saves, failed dumps) must not block launches forever
                if(items.get(SItems.batteryEmpty) > maxEmpty) dump(SItems.batteryEmpty);
                //a receiving station pours what it got into its neighbours
                if(receiver && phase == phaseIdle && droneId < 0) dumpCargo();
            }

            Unit u = drone();
            if(u == null && droneId >= 0){
                //a loaded save restores the unit right after the buildings; do not
                //declare it lost in the first few ticks
                missing += Time.delta;
                if(missing >= missingGrace){
                    loseDrone();
                    return;
                }
            }else{
                missing = 0f;
            }

            if(u != null) checkArrival(u);

            //saves made before the drone was stored as a kit keep the unit parked on the pad
            if(phase == phaseIdle && droneId >= 0 && u != null && u.within(x, y, size * tilesize / 2f + arrivalPad)){
                u.remove();
                droneId = -1;
                if(items.get(SItems.droneKit) < maxKits) items.add(SItems.droneKit, 1);
                dockAnim = 1f;
                syncNow();
                return;
            }

            //the drone is parked at the receiver: wait, then fly the reverse route home
            if(phase == phaseBack && droneId < 0){
                if(returnWait > 0f) return;
                CargoStationBuild target = dest();
                if(target == null){
                    loseDrone();
                    return;
                }
                target.parked = false;
                Unit spawned = spawnUnit(target.x, target.y);
                if(spawned != null){
                    droneId = spawned.id;
                    navIndex = 0;
                    navWait = 0f;
                    target.padEffect(55f);
                    syncNow();
                }
                return;
            }

            if(phase == phaseOut && dest() == null){
                //the destination was destroyed: the drone and its cargo are lost
                if(u != null) u.kill();
                loseDrone();
                return;
            }

            if(phase == phaseIdle && droneId < 0) maybeLaunch();
        }

        void checkArrival(Unit u){
            if(phase != phaseOut && phase != phaseBack) return;

            if(navIndex < route.size){
                Vec2 wp = route.get(phase == phaseBack ? route.size - 1 - navIndex : navIndex);
                if(u.within(wp.x, wp.y, Math.max(12f, u.hitSize))){
                    navIndex++;
                    navWait = 0f;
                    syncNow();
                }else{
                    navWait += Time.delta;
                    //never circle a point forever: skip it and keep the flight going
                    if(navWait >= waypointGrace){
                        navIndex++;
                        navWait = 0f;
                        syncNow();
                    }
                }
                return;
            }

            if(phase == phaseOut){
                CargoStationBuild target = dest();
                if(target != null && u.within(target.x, target.y, target.block.size * tilesize / 2f + arrivalPad)){
                    tryUnload(target);
                    u.remove();
                    droneId = -1;
                    phase = phaseBack;
                    returnWait = returnDelay;
                    navIndex = 0;
                    navWait = 0f;
                    target.parked = true;
                    target.dockAnim = 1f;
                    target.padEffect(60f);
                    syncNow();
                }
            }else if(u.within(x, y, size * tilesize / 2f + arrivalPad)){
                arriveHome(u);
            }
        }

        void arriveHome(Unit u){
            //put the folded drone back first so the returned cargo cannot fill its slot
            if(items.get(SItems.droneKit) < maxKits) items.add(SItems.droneKit, 1);
            unloadTransitHome();
            //if the buffer filled up while the drone was away, keep the returned
            //cell instead of silently deleting it; flights stay blocked either way
            if(items.get(SItems.batteryEmpty) >= maxEmpty){
                //the slot is reserved for the whole trip, so this is a last-resort guard:
                //hand the cell to a neighbour once, then keep it even if nothing accepted it
                dump(SItems.batteryEmpty);
            }
            items.add(SItems.batteryEmpty, 1);
            u.remove();
            droneId = -1;
            phase = phaseIdle;
            jobLink = -1;
            navIndex = 0;
            navWait = 0f;
            returnWait = 0f;
            cooldown = cooldownTime;
            dockAnim = 1f;
            padEffect(60f);
            syncNow();
        }

        void maybeLaunch(){
            if(cooldown > 0f || phase != phaseIdle || droneId >= 0 || !hasKit()) return;
            CargoStationBuild target = partner();
            if(target == null || target == this) return;
            if(!powered()) return;
            if(items.get(SItems.batteryCharged) <= 0 || items.get(SItems.batteryEmpty) >= maxEmpty) return;

            if(liquidMode){
                if(transitLiquidAmount <= 0f){
                    Liquid liquid = liquids.current();
                    float amount = liquids.currentAmount();
                    if(liquid == null || amount < minLiquid) return;
                    if(!target.canAcceptLiquidAll(liquid, amount)) return;
                    transitLiquid = liquid;
                    transitLiquidAmount = amount;
                    liquids.clear();
                }else if(transitLiquid == null || !target.canAcceptLiquidAll(transitLiquid, transitLiquidAmount)){
                    return;
                }
            }else{
                if(transit.total <= 0){
                    if(cargoCount() < minItems) return;
                    collectCargo();
                    if(transit.total <= 0) return;
                    if(!target.canAcceptItemsAll(transit)){
                        restoreCargo();
                        return;
                    }
                }else if(!target.canAcceptItemsAll(transit)){
                    return;
                }
            }

            items.remove(SItems.batteryCharged, 1);
            items.remove(SItems.droneKit, 1);
            Unit spawned = spawnUnit(x, y);
            if(spawned == null){
                //do not eat the kit, the cell or the collected cargo if the unit could not be created
                items.add(SItems.batteryCharged, 1);
                items.add(SItems.droneKit, 1);
                if(liquidMode){
                    if(transitLiquid != null && transitLiquidAmount > 0f){
                        liquids.add(transitLiquid, transitLiquidAmount);
                        transitLiquid = null;
                        transitLiquidAmount = 0f;
                    }
                }else{
                    restoreCargo();
                }
                return;
            }

            droneId = spawned.id;
            jobLink = target.pos();
            phase = phaseOut;
            navIndex = 0;
            navWait = 0f;
            dockAnim = 0f;
            syncNow();
            if(!headless) Fx.spawn.at(x, y);
            padEffect(45f);
        }

        @Nullable
        Unit spawnUnit(float px, float py){
            return SUnitTypes.cargoDrone.spawn(team, px, py, 90f, unit -> unit.controller(new CargoAI(pos())));
        }

        void collectCargo(){
            int budget = cargoCapacity;
            for(Item item : content.items()){
                if(budget <= 0) break;
                if(special(item)) continue;
                int take = Math.min(items.get(item), budget);
                if(take <= 0) continue;
                items.remove(item, take);
                transit.add(item, take);
                budget -= take;
            }
        }

        void restoreCargo(){
            transit.each((item, amount) -> items.add(item, amount));
            transit.clear();
        }

        boolean canAcceptItemsAll(ItemSeq seq){
            if(liquidMode) return false;
            int sum = 0;
            for(var stack : seq){
                if(stack.amount <= 0) continue;
                if(special(stack.item)) return false;
                sum += stack.amount;
            }
            return cargoCount() + sum <= cargoCapacity && items.total() + sum <= itemCapacity;
        }

        boolean canAcceptLiquidAll(Liquid liquid, float amount){
            if(!liquidMode) return false;
            return (liquids.current() == liquid || liquids.currentAmount() < 0.2f)
                && liquids.currentAmount() + amount <= liquidCapacity + 0.001f;
        }

        /** Unloads into the destination if it has room; otherwise the cargo flies back home. */
        void tryUnload(CargoStationBuild target){
            if(liquidMode){
                if(transitLiquid == null || transitLiquidAmount <= 0f) return;
                if(!target.canAcceptLiquidAll(transitLiquid, transitLiquidAmount)) return;
                target.liquids.add(transitLiquid, transitLiquidAmount);
                transitLiquid = null;
                transitLiquidAmount = 0f;
            }else{
                if(transit.total <= 0) return;
                if(!target.canAcceptItemsAll(transit)) return;
                transit.each((item, amount) -> target.items.add(item, amount));
                transit.clear();
            }
        }

        /**
         * Puts cargo that could not be delivered back into this station, up to its
         * capacity. Anything that still does not fit stays in transit and is retried
         * on the next launch; the station must never exceed its own capacity.
         */
        void unloadTransitHome(){
            if(liquidMode){
                if(transitLiquid != null && transitLiquidAmount > 0f){
                    float room = Math.max(0f, liquidCapacity - liquids.get(transitLiquid));
                    float moved = Math.min(transitLiquidAmount, room);
                    if(moved > 0f) liquids.add(transitLiquid, moved);
                    transitLiquidAmount -= moved;
                    if(transitLiquidAmount <= 0.001f){
                        transitLiquid = null;
                        transitLiquidAmount = 0f;
                    }
                }
            }else{
                int room = Math.max(0, Math.min(cargoCapacity - cargoCount(), itemCapacity - items.total()));
                for(Item item : content.items()){
                    int amount = transit.get(item);
                    if(amount <= 0) continue;
                    int moved = Math.min(amount, room);
                    if(moved > 0){
                        items.add(item, moved);
                        transit.remove(item, moved);
                        room -= moved;
                    }
                    if(room <= 0) break;
                }
                if(transit.total <= 0) transit.clear();
            }
        }

        /** Receiving stations hand their cargo to adjacent blocks instead of hoarding it. */
        void dumpCargo(){
            if(!liquidMode){
                for(Item item : content.items()){
                    if(special(item) || items.get(item) <= 0) continue;
                    for(int i = 0; i < 8 && items.get(item) > 0; i++){
                        if(!dump(item)) break;
                    }
                }
            }else if(liquids.currentAmount() > 0f && liquids.current() != null){
                dumpLiquid(liquids.current(), 10f);
            }
        }

        void loseDrone(){
            CargoStationBuild d = dest();
            if(d != null){
                d.parked = false;
                d.syncNow();
            }
            droneId = -1;
            phase = phaseIdle;
            navIndex = 0;
            navWait = 0f;
            returnWait = 0f;
            jobLink = -1;
            missing = 0f;
            dockAnim = 0f;
            transit.clear();
            transitLiquid = null;
            transitLiquidAmount = 0f;
            syncNow();
        }

        @Override
        public void onDestroyed(){
            CargoStationBuild d = dest();
            if(d != null){
                d.parked = false;
                d.syncNow();
            }
            super.onDestroyed();
        }

        @Override
        public void afterReadAll(){
            super.afterReadAll();
            //resolve the pair right after the save is loaded instead of waiting for the scan
            if(world != null){
                incomingPos = findIncomingPos();
                receiver = link == -1 && incomingPos != -1;
            }
        }

        /** Where the flying drone should go; the station owns every waypoint index. */
        public boolean navTarget(Vec2 out){
            if(phase == phaseOut){
                if(navIndex < route.size){
                    out.set(route.get(navIndex));
                    return true;
                }
                CargoStationBuild target = dest();
                if(target == null) return false;
                out.set(target.x, target.y);
                return true;
            }

            if(phase == phaseBack){
                if(navIndex < route.size){
                    out.set(route.get(route.size - 1 - navIndex));
                    return true;
                }
            }

            out.set(x, y);
            return true;
        }

        // ---- drawing -----------------------------------------------------------------

        @Override
        public void draw(){
            super.draw();

            boolean home = phase == phaseIdle && droneId < 0 && hasKit();
            if(home || (parked && droneId < 0)) drawParkedDrone();
        }

        /** One burst plus continuous dust puffs for the next few frames. */
        void padEffect(float duration){
            padFx = duration;
            padFxTimer = 0f;
            //the receiver's clients replay the burst when they see padFx rise
            syncNow();
            if(headless) return;
            SEffects.padDust.at(x, y);
            SEffects.padSmoke.at(x, y);
        }

        @Nullable
        TextureRegion droneRegion(){
            var region = SUnitTypes.cargoDrone == null ? null : SUnitTypes.cargoDrone.region;
            if(region == null || !region.found()){
                region = SItems.droneKit == null ? null : SItems.droneKit.fullIcon;
            }
            return region == null || !region.found() ? null : region;
        }

        void drawParkedDrone(){
            //the real unit sprite, exactly as the drone looks in flight
            TextureRegion region = droneRegion();
            if(region == null) return;

            float s = size * tilesize * 0.7f;
            float t = Interp.pow2Out.apply(dockAnim);
            float scale = s * (1f + t * 0.28f);

            Draw.z(Layer.blockOver + 0.1f);
            Draw.color(0f, 0f, 0f, 0.2f * (1f - t));
            Fill.circle(x, y - 4f, s * 0.3f);
            Draw.color();
            Draw.rect(region, x, y + 2f + t * 16f, scale, scale, 0f);
            Draw.reset();
        }

        // ---- configuration -----------------------------------------------------------

        @Override
        public void configured(@Nullable Unit builder, @Nullable Object value){
            super.configured(builder, value);

            if(value instanceof Point2 p){
                setLink(Point2.pack(p.x + tileX(), p.y + tileY()));
                syncNow();
            }else if(value instanceof Vec2[] points){
                setRoute(points);
            }else if(value instanceof String command){
                switch(command){
                    case "unlink" -> {
                        link = -1;
                        //refresh right away so the receiver flag cannot stay stale for half a second
                        incomingPos = findIncomingPos();
                        receiver = incomingPos != -1;
                    }
                    case "clear" -> {
                        route.clear();
                        navIndex = 0;
                        navWait = 0f;
                    }
                }
                syncNow();
            }
        }

        /**
         * Sets the outgoing link and drops the reverse link on the other station, so a
         * pair always ships one way (A to B) and the other end stays a pure receiver
         * that dumps what it gets. This keeps "last link wins" predictable.
         */
        void setLink(int target){
            link = target;
            //this station now sends, so it stops acting as a receiver immediately
            receiver = false;
            if(world == null) return;
            Building b = world.build(target);
            if(b instanceof CargoStationBuild c && c != this && c.block == block && c.team == team){
                if(c.link == pos()){
                    c.link = -1;
                }
                //the target's incoming cache must point at this station before the first
                //drone leaves, not half a second later when its periodic scan runs
                c.incomingPos = pos();
                c.receiver = c.link == -1;
                c.syncNow();
            }
        }

        void setRoute(Vec2[] points){
            route.clear();
            float maxX = world == null ? Float.MAX_VALUE : world.unitWidth();
            float maxY = world == null ? Float.MAX_VALUE : world.unitHeight();
            for(Vec2 v : points){
                if(route.size >= maxRoutePoints) break;
                if(v == null || !Float.isFinite(v.x) || !Float.isFinite(v.y)) continue;
                route.add(new Vec2(Mathf.clamp(v.x, 0f, maxX), Mathf.clamp(v.y, 0f, maxY)));
            }
            navIndex = Math.min(navIndex, route.size);
            navWait = 0f;
            syncNow();
        }

        @Override
        public boolean onConfigureBuildTapped(Building other){
            //tapping the same station opens/keeps its panel; never unlink here
            if(this == other) return false;

            if(other.block == block && other.team == team){
                configure(new Point2(other.tileX() - tileX(), other.tileY() - tileY()));
                return false;
            }

            return true;
        }

        // ---- route UI ----------------------------------------------------------------

        @Override
        public Seq<Vec2> route(){
            return route;
        }

        @Override
        public void routeChanged(Vec2[] points){
            configure(points);
        }

        @Override
        public float hostX(){
            return x;
        }

        @Override
        public float hostY(){
            return y;
        }

        @Override
        public float destX(){
            CargoStationBuild p = partner();
            if(p == null) p = incoming();
            return p == null ? Float.NaN : p.x;
        }

        @Override
        public float destY(){
            CargoStationBuild p = partner();
            if(p == null) p = incoming();
            return p == null ? Float.NaN : p.y;
        }

        @Override
        public float droneX(){
            Unit u = drone();
            return u == null ? Float.NaN : u.x;
        }

        @Override
        public float droneY(){
            Unit u = drone();
            return u == null ? Float.NaN : u.y;
        }

        String partnerText(){
            CargoStationBuild p = partner();
            if(p == null) p = incoming();
            if(p == null) return Core.bundle.get("more-drones.station.not-linked");
            return Core.bundle.get("more-drones.station.linked-prefix") + " "
                + distanceTo(p) + " " + Core.bundle.get("more-drones.station.tiles");
        }

        String pickText(CargoStationBuild other){
            return Core.bundle.get("more-drones.station.pick-prefix") + " "
                + distanceTo(other) + " " + Core.bundle.get("more-drones.station.tiles");
        }

        /** Distance to another station in tiles, used for the compact link labels. */
        int distanceTo(Building other){
            return Math.round(dst(other) / tilesize);
        }

        Seq<CargoStationBuild> linkOptions(){
            Seq<CargoStationBuild> out = new Seq<>();
            if(world == null) return out;
            for(Building b : Groups.build){
                if(b instanceof CargoStationBuild c && c != this && c.block == block && c.team == team){
                    out.add(c);
                }
            }
            out.sort((a, b) -> Float.compare(a.dst2(x, y), b.dst2(x, y)));
            while(out.size > 6) out.pop();
            return out;
        }

        @Override
        public void buildConfiguration(Table table){
            Label status = new Label("");
            Label partner = new Label("");
            RouteMap map = new RouteMap(this);

            table.table(t -> {
                t.add(status).growX().left();
                t.button("-", map::zoomOut).size(42f, 34f).padLeft(4f);
                t.button("+", map::zoomIn).size(42f, 34f).padLeft(4f);
            }).colspan(2).padBottom(4f).row();

            table.add(partner).left().colspan(2).pad(2f).row();
            table.update(() -> {
                status.setText(statusText());
                partner.setText(partnerText());
            });

            table.table(t -> {
                t.add(new Label(Core.bundle.get("more-drones.station.pick-title"))).left().colspan(2).padBottom(2f).row();
                Seq<CargoStationBuild> options = linkOptions();
                if(options.isEmpty()){
                    t.add(Core.bundle.get("more-drones.station.none")).left().colspan(2);
                }else{
                    for(CargoStationBuild o : options){
                        t.button(pickText(o), () ->
                            configure(new Point2(o.tileX() - tileX(), o.tileY() - tileY()))
                        ).growX().height(38f).pad(2f).row();
                    }
                }
            }).colspan(2).padBottom(4f).row();

            table.add(map).size(300f).colspan(2).pad(4f).row();

            table.table(t -> {
                t.defaults().size(120f, 44f).pad(3f);
                t.button("@more-drones.station.undo", () -> map.undo());
                t.button("@more-drones.station.clear", () -> map.clear());
                t.button("@more-drones.station.unlink", () -> {
                    configure("unlink");
                    deselect();
                });
            }).colspan(2).row();
        }

        String statusText(){
            if(link == -1){
                if(receiver) return Core.bundle.get("more-drones.station.status.receiving");
                return Core.bundle.get("more-drones.station.status.no-link");
            }
            if(partner() == null) return Core.bundle.get("more-drones.station.status.dest-lost");
            if(phase == phaseOut || (phase == phaseBack && droneId >= 0)) return Core.bundle.get("more-drones.station.status.flying");
            if(phase == phaseBack) return Core.bundle.get("more-drones.station.status.unloading");
            if(droneId < 0 && !hasKit() && !parked) return Core.bundle.get("more-drones.station.status.no-drone");
            if(cooldown > 0f) return Core.bundle.get("more-drones.station.status.cooldown");
            if(items.get(SItems.batteryCharged) <= 0) return Core.bundle.get("more-drones.station.status.no-battery");
            if(items.get(SItems.batteryEmpty) >= maxEmpty) return Core.bundle.get("more-drones.station.status.empties-full");
            if(!powered()) return Core.bundle.get("more-drones.station.status.no-power");
            boolean empty = liquidMode ? liquids.currentAmount() < minLiquid : cargoCount() < minItems;
            if(empty) return Core.bundle.get("more-drones.station.status.waiting");
            return Core.bundle.get("more-drones.station.status.ready");
        }

        // ---- network sync ------------------------------------------------------------

        @Override
        public void writeSync(Writes write){
            //base state: health, items, power, enabled, liquids (small, and changes constantly)
            writeBase(write);
            //live flight state; the route and the transit buffer are save/config data and
            //never need to be in a periodic snapshot, so they stay out of the sync packet
            write.b((byte)phase);
            write.i(link);
            write.i(droneId);
            write.i(jobLink);
            write.s((short)navIndex);
            write.f(cooldown);
            write.f(returnWait);
            write.bool(parked);
            write.f(dockAnim);
            write.f(padFx);
        }

        @Override
        public void readSync(Reads read, byte revision){
            float oldPadFx = padFx;
            readBase(read);
            phase = Mathf.clamp((int)read.b(), 0, phaseBack);
            link = read.i();
            droneId = read.i();
            jobLink = read.i();
            navIndex = Math.max(0, read.s());
            float newCooldown = read.f();
            cooldown = Float.isFinite(newCooldown) && newCooldown > 0f ? newCooldown : 0f;
            float newReturnWait = read.f();
            returnWait = Float.isFinite(newReturnWait) && newReturnWait > 0f ? newReturnWait : 0f;
            parked = read.bool();
            dockAnim = read.f();
            padFx = read.f();
            //Effect.at is not broadcast: replay the burst when the synced value rises
            if(net.client() && oldPadFx <= 0f && padFx > 0f){
                SEffects.padDust.at(x, y);
                SEffects.padSmoke.at(x, y);
            }
        }

        // ---- persistence -------------------------------------------------------------

        @Override
        public void write(Writes write){
            super.write(write);
            write.f(cooldown);
            write.b((byte)phase);
            write.s((short)navIndex);
            write.i(link);
            write.i(droneId);
            write.i(jobLink);

            write.s((short)route.size);
            for(Vec2 v : route){
                write.f(v.x);
                write.f(v.y);
            }

            int count = 0;
            for(Item item : content.items()){
                if(transit.get(item) > 0) count++;
            }
            write.s((short)count);
            for(Item item : content.items()){
                int amount = transit.get(item);
                if(amount > 0){
                    write.s((short)item.id);
                    write.i(amount);
                }
            }

            write.s((short)(transitLiquid == null ? -1 : transitLiquid.id));
            write.f(transitLiquidAmount);
        }

        @Override
        public void read(Reads read, byte revision){
            super.read(read, revision);
            cooldown = read.f();
            if(!Float.isFinite(cooldown) || cooldown < 0f) cooldown = 0f;
            phase = Mathf.clamp((int)read.b(), 0, phaseBack);
            navIndex = Math.max(0, read.s());
            link = read.i();
            droneId = read.i();
            jobLink = read.i();

            int length = Mathf.clamp((int)read.s(), 0, maxRoutePoints);
            route.clear();
            for(int i = 0; i < length; i++){
                float px = read.f(), py = read.f();
                if(Float.isFinite(px) && Float.isFinite(py)) route.add(new Vec2(px, py));
            }

            int types = Mathf.clamp((int)read.s(), 0, 64);
            transit.clear();
            for(int i = 0; i < types; i++){
                int id = read.s();
                int amount = read.i();
                if(id >= 0 && id < content.items().size && amount > 0){
                    Item item = content.item(id);
                    //a legacy save must never wedge the station with a kit/battery in transit
                    if(!special(item)) transit.add(item, amount);
                }
            }

            int liquidId = read.s();
            transitLiquid = liquidId >= 0 && liquidId < content.liquids().size ? content.liquid(liquidId) : null;
            transitLiquidAmount = read.f();
            if(transitLiquid == null || !liquidMode){
                transitLiquid = null;
                transitLiquidAmount = 0f;
            }else if(!Float.isFinite(transitLiquidAmount)){
                transitLiquidAmount = 0f;
            }else{
                transitLiquidAmount = Mathf.clamp(transitLiquidAmount, 0f, cargoLiquidCapacity);
            }
            if(navIndex > route.size) navIndex = 0;
        }
    }
}
