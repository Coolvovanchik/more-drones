package sahed.blocks;

import arc.Core;
import arc.graphics.Color;
import arc.graphics.g2d.*;
import mindustry.graphics.Drawf;
import mindustry.world.blocks.production.GenericCrafter;
import sahed.content.SItems;

/** Charging station that swaps between three textures as the battery charges. */
public class BatteryCharger extends GenericCrafter{
    public TextureRegion emptyRegion, unchargedRegion, chargedRegion;

    public BatteryCharger(String name){
        super(name);
    }

    @Override
    public void load(){
        super.load();
        emptyRegion = Core.atlas.find(name);
        unchargedRegion = Core.atlas.find(name + "-uncharged");
        chargedRegion = Core.atlas.find(name + "-charged");
    }

    @Override
    public TextureRegion[] icons(){
        return new TextureRegion[]{emptyRegion};
    }

    public class BatteryChargerBuild extends GenericCrafterBuild{
        @Override
        public void draw(){
            Draw.rect(emptyRegion, x, y);

            if(items.has(SItems.batteryCharged) || progress > 0.99f){
                Draw.rect(chargedRegion, x, y);
            }else if(items.has(SItems.batteryEmpty)){
                Draw.rect(unchargedRegion, x, y);
            }

            if(warmup > 0.001f){
                Drawf.light(x, y, 30f * warmup, Color.valueOf("ffd37f"), 0.35f * warmup);
            }
        }
    }
}
