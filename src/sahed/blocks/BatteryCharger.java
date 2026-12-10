package sahed.blocks;

import arc.Core;
import arc.graphics.Color;
import arc.graphics.g2d.*;
import arc.math.Mathf;
import arc.math.geom.Vec2;
import arc.util.Time;
import mindustry.content.Fx;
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
        float arcTimer;

        @Override
        public void updateTile(){
            super.updateTile();

            //electric arcs across the cell while a battery is actually charging
            if(warmup > 0.05f && progress > 0.02f){
                arcTimer += Time.delta * warmup;
                if(arcTimer > 70f){
                    arcTimer = 0f;
                    float sx = x + Mathf.range(6f), sy = y + Mathf.range(5f);
                    Fx.chainLightning.at(
                        sx, sy, 0f, Color.valueOf("a9d7ff"),
                        new Vec2(x + Mathf.range(7f), y + Mathf.range(7f))
                    );
                }
            }
        }

        @Override
        public void draw(){
            Draw.rect(emptyRegion, x, y);

            if(items.has(SItems.batteryCharged) || progress > 0.99f){
                Draw.rect(chargedRegion, x, y);
            }else if(items.has(SItems.batteryEmpty)){
                Draw.rect(unchargedRegion, x, y);
            }

            if(warmup > 0.001f){
                float pulse = 1f + Mathf.sin(Time.time * 0.06f) * 0.12f;
                Drawf.light(x, y, 26f * warmup * pulse, Color.valueOf("ffd37f"), 0.26f * warmup);
            }
        }
    }
}
