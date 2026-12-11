package sahed.blocks;

import arc.Core;
import arc.graphics.g2d.Draw;
import arc.graphics.g2d.TextureRegion;
import arc.math.Mathf;
import arc.struct.EnumSet;
import arc.util.Eachable;
import mindustry.content.Fx;
import mindustry.entities.units.BuildPlan;
import mindustry.gen.Building;
import mindustry.gen.Sounds;
import mindustry.gen.Teamc;
import mindustry.type.Item;
import mindustry.world.blocks.power.PowerDistributor;
import mindustry.world.meta.BlockFlag;
import mindustry.world.meta.BlockStatus;
import sahed.content.SItems;

import static mindustry.Vars.net;

/**
 * A 3x3 battery buffer that stores 1000 power while a charged battery is inserted.
 * Discharge and recharge are left entirely to the power graph; the block only
 * turns itself on while a charged cell is present and swaps its sprite by charge.
 */
public class ElectroStation extends PowerDistributor{
    public TextureRegion emptyRegion, region1, region2, region3, fullRegion;

    public ElectroStation(String name){
        super(name);
        size = 3;
        health = 700;
        hasItems = true;
        itemCapacity = 1;
        update = true;
        sync = true;
        solid = true;
        consumesPower = true;
        outputsPower = true;
        canOverdrive = false;
        baseExplosiveness = 1f;
        flags = EnumSet.of(BlockFlag.battery);
        consumePowerBuffered(1000f);
        ambientSound = Sounds.loopElectricHum;
        ambientSoundVolume = 0.04f;
    }

    @Override
    public void load(){
        super.load();
        emptyRegion = region;
        region1 = find("-1");
        region2 = find("-2");
        region3 = find("-3");
        fullRegion = find("-full");
    }

    private TextureRegion find(String suffix){
        TextureRegion r = Core.atlas.find(name + suffix);
        return r.found() ? r : emptyRegion;
    }

    @Override
    public TextureRegion[] icons(){
        return new TextureRegion[]{emptyRegion};
    }

    @Override
    public void drawPlanRegion(BuildPlan plan, Eachable<BuildPlan> list){
        Draw.rect(emptyRegion, plan.drawx(), plan.drawy());
    }

    public class ElectroStationBuild extends Building{
        {
            //inactive until a charged battery is inserted
            enabled = false;
        }

        private int lastStage = -1;

        @Override
        public boolean acceptItem(Building source, Item item){
            return item == SItems.batteryCharged && items.total() == 0;
        }

        @Override
        public int getMaximumAccepted(Item item){
            return item == SItems.batteryCharged && items.total() == 0 ? 1 : 0;
        }

        @Override
        public void handleItem(Building source, Item item){
            super.handleItem(source, item);
            if(item == SItems.batteryCharged) activate();
        }

        @Override
        public void handleStack(Item item, int amount, Teamc source){
            //player-controlled units deposit through handleStack, not handleItem
            super.handleStack(item, amount, source);
            if(item == SItems.batteryCharged) activate();
        }

        /** A charged cell arrived: start from a full buffer, no matter how it got here. */
        void activate(){
            power.status = 1f;
            enabled = true;
            syncNow();
        }

        @Override
        public void updateTile(){
            super.updateTile();

            //items and power status are server-authoritative; clients only render the synced state
            if(net.client()) return;

            if(items.has(SItems.batteryCharged)){
                if(power.status <= 0.0001f && !enabled){
                    //inserted through a path that bypassed the handlers above (sandbox edits, legacy saves)
                    activate();
                }else if(power.status <= 0.0001f){
                    items.remove(SItems.batteryCharged, 1);
                    items.add(SItems.batteryEmpty, 1);
                    power.status = 0f;
                    enabled = false;
                    Fx.smoke.at(x, y);
                    syncNow();
                    dump(SItems.batteryEmpty);
                }
            }else{
                if(power.status != 0f) power.status = 0f;
                if(enabled) enabled = false;
                if(items.has(SItems.batteryEmpty)) dump(SItems.batteryEmpty);
            }

            int stage = stage();
            if(stage != lastStage){
                lastStage = stage;
                if(!net.client()) syncNow();
            }
        }

        int stage(){
            if(!items.has(SItems.batteryCharged) || power.status <= 0f) return 0;
            return Mathf.clamp(Mathf.ceil(power.status * 4f), 1, 4);
        }

        @Override
        public void draw(){
            //base pass also draws the team/status overlay that the charge sprite would cover
            super.draw();
            int s = stage();
            if(s > 0){
                Draw.rect(s == 4 ? fullRegion : s == 1 ? region1 : s == 2 ? region2 : region3, x, y);
            }
        }

        @Override
        public BlockStatus status(){
            //a charged cell is active whether it is charging or feeding the grid
            return items.has(SItems.batteryCharged) ? BlockStatus.active : BlockStatus.noInput;
        }

        void syncNow(){
            if(net.server()) mindustry.core.NetServer.syncBuilding(this);
        }
    }
}
