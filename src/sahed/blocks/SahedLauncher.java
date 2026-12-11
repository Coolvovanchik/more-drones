package sahed.blocks;

import arc.Core;
import arc.graphics.Color;
import arc.graphics.g2d.Draw;
import arc.graphics.g2d.TextureRegion;
import arc.math.Angles;
import arc.math.Mathf;
import arc.math.geom.Vec2;
import arc.scene.ui.Label;
import arc.scene.ui.layout.Table;
import arc.struct.Seq;
import arc.util.Nullable;
import arc.util.Time;
import arc.util.io.Reads;
import arc.util.io.Writes;
import mindustry.content.Fx;
import mindustry.content.Items;
import mindustry.gen.Building;
import mindustry.gen.Call;
import mindustry.gen.Player;
import mindustry.gen.Unit;
import mindustry.graphics.Pal;
import mindustry.net.Administration.ActionType;
import mindustry.type.Category;
import mindustry.type.Item;
import mindustry.ui.Bar;
import mindustry.world.Block;
import sahed.ai.WaypointAI;
import sahed.content.SItems;
import sahed.content.SUnitTypes;
import sahed.ui.RouteMap;

import static mindustry.Vars.*;
import static mindustry.type.ItemStack.with;

/**
 * 3x3 fixed-direction launcher: stores one payload and launches it either along a
 * saved route or under direct player control.
 */
public class SahedLauncher extends Block{
    public static final int maxRoutePoints = 8;

    public float cooldownTime = 40f * 60f;
    public float launchDuration = 90f;

    public TextureRegion emptyRegion, loadedRegion, payloadRegion;

    public SahedLauncher(String name){
        super(name);
        size = 3;
        solid = true;
        update = true;
        sync = true;
        configurable = true;
        saveConfig = false;
        hasItems = true;
        itemCapacity = 1;
        acceptsItems = true;
        rotate = true;
        destructible = true;
        health = 900;
        category = Category.units;
        requirements(Category.units, with(
            Items.copper, 160,
            Items.lead, 140,
            Items.silicon, 110,
            Items.titanium, 90,
            Items.metaglass, 60
        ));
    }

    @Override
    public void load(){
        super.load();
        emptyRegion = Core.atlas.find(name);
        loadedRegion = Core.atlas.find(name + "-loaded");
        payloadRegion = Core.atlas.find(SItems.payload.name);
    }

    @Override
    public TextureRegion[] icons(){
        return new TextureRegion[]{emptyRegion};
    }

    @Override
    public void setBars(){
        super.setBars();
        addBar("launchcooldown", (SahedLauncherBuild e) -> new Bar(
            () -> Core.bundle.get("bar.launchcooldown"),
            () -> Pal.ammo,
            () -> 1f - Mathf.clamp(e.cooldown / cooldownTime)
        ));
    }

    public class SahedLauncherBuild extends Building implements RouteMap.RouteHost{
        public Seq<Vec2> route = new Seq<>();
        public boolean confirmed;
        public float cooldown;
        public float launchAnim;

        /** Only used on the server between the launch command and the unit spawn. */
        public boolean pendingAuto;
        public Seq<Vec2> pendingRoute = new Seq<>();
        public @Nullable Player pendingPlayer;

        @Override
        public boolean acceptItem(Building source, Item item){
            return item == SItems.payload && items.get(SItems.payload) <= 0 && launchAnim <= 0f;
        }

        @Override
        public void updateTile(){
            if(cooldown > 0f){
                cooldown = Math.max(cooldown - Time.delta, 0f);
            }

            if(launchAnim > 0f){
                // A normal launch() always sets pending state before the next tick; if it is missing,
                // the save was taken mid-animation (pending fields are transient) and the payload is already consumed.
                if(!net.client() && pendingPlayer == null && !pendingAuto && pendingRoute.isEmpty()){
                    refundPayload();
                    launchAnim = 0f;
                    cooldown = 0f;
                    syncNow();
                    return;
                }

                float progress = 1f - launchAnim / launchDuration;
                float dist = progress * size * tilesize / 2f;
                if(!headless && Mathf.chanceDelta(0.35f)){
                    Fx.rocketSmoke.at(
                        x + Angles.trnsx(rotation * 90f, dist) + Mathf.range(size * tilesize / 3f),
                        y + Angles.trnsy(rotation * 90f, dist) + Mathf.range(size * tilesize / 3f),
                        Mathf.random(360f)
                    );
                }

                launchAnim -= Time.delta;
                if(launchAnim <= 0f){
                    launchAnim = 0f;
                    if(!net.client()) spawnDrone();
                }
            }
        }

        /** Push the current state to every client immediately instead of waiting for the periodic block snapshot. */
        void syncNow(){
            if(net.server()) mindustry.core.NetServer.syncBuilding(this);
        }

        /** True when the tile just outside the barrel is solid, like a blocked factory output. */
        boolean frontBlocked(){
            if(world == null) return false;
            float angle = rotation * 90f;
            float offset = size * tilesize / 2f + tilesize / 2f;
            var tile = world.tileWorld(x + Angles.trnsx(angle, offset), y + Angles.trnsy(angle, offset));
            return tile != null && tile.solid();
        }

        void launch(@Nullable Player player, boolean auto){
            if(net.client()) return;
            if(items.get(SItems.payload) <= 0 || cooldown > 0f || launchAnim > 0f) return;
            if(frontBlocked()) return;
            if(auto && (!confirmed || route.isEmpty())) return;
            if(!auto && (player == null || !state.rules.possessionAllowed)) return;

            items.remove(SItems.payload, 1);
            cooldown = cooldownTime;
            launchAnim = launchDuration;
            pendingAuto = auto;
            pendingRoute = new Seq<>(route);
            pendingPlayer = player;
            syncNow();
        }

        void spawnDrone(){
            float angle = rotation * 90f;
            float offset = size * tilesize / 2f;
            float sx = x + Angles.trnsx(angle, offset);
            float sy = y + Angles.trnsy(angle, offset);

            SUnitTypes.drone.spawn(team, sx, sy, angle, unit -> {
                if(pendingAuto){
                    unit.controller(new WaypointAI(pendingRoute));
                }else if(pendingPlayer != null && state.rules.possessionAllowed
                    && (!net.server() || netServer.admins.allowAction(pendingPlayer, ActionType.control, action -> action.unit = unit))){
                    //server-side Player.unit() only changes the local controller; the packet tells the owning client to possess too
                    Call.unitControl(pendingPlayer, unit);
                }else{
                    //no valid recipient: do not leave a free-roaming drone behind or waste the payload
                    unit.kill();
                    refundPayload();
                    cooldown = 0f;
                    syncNow();
                }
                pendingAuto = false;
                pendingPlayer = null;
                pendingRoute.clear();
            });

            if(!headless) Fx.spawn.at(sx, sy);
            if(net.server()) Call.effect(Fx.spawn, sx, sy, angle, Color.white);
        }

        /** Return the consumed payload if the launcher has room for it again. */
        void refundPayload(){
            if(items.get(SItems.payload) <= 0 && items.total() < itemCapacity){
                items.add(SItems.payload, 1);
            }
        }

        @Override
        public void onDestroyed(){
            pendingAuto = false;
            pendingPlayer = null;
            pendingRoute.clear();
            launchAnim = 0f;
            super.onDestroyed();
        }

        @Override
        public void configured(@Nullable Unit builder, @Nullable Object value){
            super.configured(builder, value);

            if(value instanceof Vec2[] pts){
                route.clear();
                float maxX = world == null ? Float.MAX_VALUE : world.unitWidth();
                float maxY = world == null ? Float.MAX_VALUE : world.unitHeight();
                for(Vec2 v : pts){
                    if(route.size >= maxRoutePoints) break;
                    if(v == null || !Float.isFinite(v.x) || !Float.isFinite(v.y)) continue;
                    route.add(new Vec2(Mathf.clamp(v.x, 0f, maxX), Mathf.clamp(v.y, 0f, maxY)));
                }
                confirmed = false;
                syncNow();
            }else if(value instanceof String s){
                Player player = builder != null ? builder.getPlayer() : null;
                switch(s){
                    case "confirm" -> {
                        if(!route.isEmpty()) confirmed = true;
                        syncNow();
                    }
                    case "clear" -> {
                        route.clear();
                        confirmed = false;
                        syncNow();
                    }
                    case "launch-auto" -> launch(player, true);
                    case "launch-manual" -> launch(player, false);
                }
            }
        }

        @Override
        public void buildConfiguration(Table table){
            Label status = new Label("");
            RouteMap map = new RouteMap(this);

            table.table(t -> {
                t.add(status).growX().left();
                t.button("-", map::zoomOut).size(42f, 34f).padLeft(4f);
                t.button("+", map::zoomIn).size(42f, 34f).padLeft(4f);
            }).colspan(3).padBottom(4f).row();
            table.update(() -> status.setText(statusText()));

            table.add(map).size(300f).colspan(3).pad(4f).row();

            table.table(t -> {
                t.defaults().size(92f, 44f).pad(3f);
                t.button("@sahed.launcher.undo", () -> map.undo());
                t.button("@sahed.launcher.clear", () -> map.clear());
                t.button("@sahed.launcher.confirm", () -> map.confirm()).size(140f, 44f);
            }).colspan(3).row();

            table.table(t -> {
                t.defaults().size(150f, 48f).pad(4f);
                t.button("@sahed.launcher.launch", () -> launchFromUi("launch-auto"));
                t.button("@sahed.launcher.manual", () -> launchFromUi("launch-manual"));
            }).colspan(3);
        }

        void launchFromUi(String command){
            configure(command);
            deselect();
        }

        String statusText(){
            if(items.get(SItems.payload) <= 0) return Core.bundle.get("sahed.launcher.status.no-payload");
            if(frontBlocked()) return Core.bundle.get("sahed.launcher.status.blocked");
            if(launchAnim > 0f || cooldown > 0f) return Core.bundle.get("sahed.launcher.status.cooldown");
            if(!confirmed || route.isEmpty()) return Core.bundle.get("sahed.launcher.status.no-route");
            return Core.bundle.get("sahed.launcher.status.ready-auto");
        }

        @Override
        public void draw(){
            float angle = rotation * 90f;
            if(launchAnim > 0f){
                Draw.rect(emptyRegion, x, y, angle);
                float p = 1f - launchAnim / launchDuration;
                float dist = p * size * tilesize * 0.5f;
                //draw the drone at the size it will have as a unit, not as a tiny item icon
                float payloadSize = SUnitTypes.drone.region.width / 4f;
                Draw.rect(
                    payloadRegion,
                    x + Angles.trnsx(angle, dist),
                    y + Angles.trnsy(angle, dist),
                    payloadSize, payloadSize,
                    angle - 90f
                );
            }else if(items.get(SItems.payload) > 0){
                Draw.rect(loadedRegion, x, y, angle);
            }else{
                Draw.rect(emptyRegion, x, y, angle);
            }
        }

        @Override
        public void write(Writes write){
            super.write(write);
            write.f(cooldown);
            write.f(launchAnim);
            write.bool(confirmed);
            write.s((short)route.size);
            for(Vec2 v : route){
                write.f(v.x);
                write.f(v.y);
            }
        }

        @Override
        public void read(Reads read, byte revision){
            super.read(read, revision);
            cooldown = read.f();
            if(!Float.isFinite(cooldown) || cooldown < 0f) cooldown = 0f;
            launchAnim = read.f();
            if(!Float.isFinite(launchAnim) || launchAnim < 0f){
                launchAnim = 0f;
            }else{
                launchAnim = Math.min(launchAnim, launchDuration);
            }
            confirmed = read.bool();
            int length = Mathf.clamp((int)read.s(), 0, maxRoutePoints);
            route.clear();
            for(int i = 0; i < length; i++){
                float px = read.f(), py = read.f();
                if(Float.isFinite(px) && Float.isFinite(py)) route.add(new Vec2(px, py));
            }
        }

        // RouteMap wiring: the launcher confirms its route before it can fire

        @Override
        public Seq<Vec2> route(){
            return route;
        }

        @Override
        public void routeChanged(Vec2[] points){
            configure(points);
            confirmed = false;
        }

        @Override
        public void confirmRoute(){
            if(route.isEmpty()) return;
            configure("confirm");
            confirmed = true;
        }

        @Override
        public boolean canConfirm(){
            return true;
        }

        @Override
        public float hostX(){
            return x;
        }

        @Override
        public float hostY(){
            return y;
        }
    }
}
