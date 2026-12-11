package sahed.content;

import arc.graphics.Color;
import arc.math.Angles;
import arc.math.Mathf;
import arc.util.Log;
import mindustry.Vars;
import mindustry.content.Fx;
import mindustry.gen.Unit;
import mindustry.type.UnitType;
import sahed.ai.CargoAI;
import sahed.ai.CargoBlastAbility;
import sahed.ai.DroneAbility;
import sahed.ai.WaypointAI;
import sahed.type.DroneUnit;

public final class SUnitTypes{
    public static UnitType drone;
    public static UnitType cargoDrone;

    /** Nozzle positions in the 64px cargo sprite, in world units (1 sprite pixel = 0.25). */
    private static final float podX = 5.9f, podFrontY = 2.2f, podBackY = -3.6f, rearY = -6.2f;
    /** Warm ember colour for the exhaust streaks. */
    private static final Color streakColor = Color.valueOf("ffb066");

    private SUnitTypes(){}

    public static void load(){
        drone = new UnitType("drone"){{
            constructor = DroneUnit::create;
            aiController = WaypointAI::new;
            flying = true;
            lowAltitude = true;
            omniMovement = false;
            health = 300f;
            hitSize = 11f;
            speed = 2.6f;
            accel = 0.08f;
            drag = 0.04f;
            rotateSpeed = 6f;
            engineOffset = 7f;
            engineSize = 0f;
            itemCapacity = 0;
            targetAir = false;
            targetGround = false;
            targetFlags = new mindustry.world.meta.BlockFlag[0];
            faceTarget = false;
            circleTarget = false;
            logicControllable = false;
            playerControllable = true;
            physics = false;
            useUnitCap = false;
            createWreck = false;
            buildSpeed = -1f;
            drawCell = false;
            deathExplosionEffect = Fx.massiveExplosion;
            abilities.add(new DroneAbility());
        }};

        cargoDrone = new UnitType("cargo-drone"){{
            aiController = CargoAI::new;
            flying = true;
            lowAltitude = true;
            omniMovement = false;
            health = 350f;
            hitSize = 12f;
            speed = 1.9f;
            accel = 0.08f;
            drag = 0.04f;
            rotateSpeed = 5f;
            engineOffset = 7f;
            engineSize = 0f;
            itemCapacity = 0;
            targetAir = false;
            targetGround = false;
            targetFlags = new mindustry.world.meta.BlockFlag[0];
            faceTarget = false;
            circleTarget = false;
            logicControllable = false;
            playerControllable = false;
            physics = false;
            useUnitCap = false;
            createWreck = false;
            buildSpeed = -1f;
            drawCell = false;
            //the blast is handled by the ability, so no extra visual on death
            deathExplosionEffect = Fx.none;
            abilities.add(new CargoBlastAbility());
        }

            @Override
            public void update(Unit unit){
                super.update(unit);
                if(Vars.headless || unit.dead) return;

                float moving = Mathf.clamp(unit.vel.len() / Math.max(speed, 0.01f));
                if(moving < 0.2f) return;

                //the sprite faces up, so its local up axis is the drone heading
                float angle = unit.rotation - 90f;

                //thin exhaust streaks in the style of the line trails on Erekir units:
                //rare and short, so the drone leaves a hint of motion instead of a fireball
                for(int i = 0; i < 4; i++){
                    if(!Mathf.chanceDelta(0.04f * moving)) continue;
                    float dx = (i % 2 == 0 ? -podX : podX) + Mathf.range(0.4f);
                    float dy = (i < 2 ? podFrontY : podBackY) + Mathf.range(0.4f);
                    Fx.disperseTrail.at(
                        unit.x + Angles.trnsx(angle, dx, dy),
                        unit.y + Angles.trnsy(angle, dx, dy),
                        unit.rotation, streakColor
                    );
                }

                //the rear engine streaks a little more often
                if(Mathf.chanceDelta(0.09f * moving)){
                    float dx = Mathf.range(0.5f), dy = rearY + Mathf.range(0.4f);
                    Fx.disperseTrail.at(
                        unit.x + Angles.trnsx(angle, dx, dy),
                        unit.y + Angles.trnsy(angle, dx, dy),
                        unit.rotation, streakColor
                    );
                }
            }

            @Override
            public void load(){
                super.load();
                Log.info("cargo drone sprite: @ found=@ @x@", name, region.found(), region.width, region.height);
                //the folded kit is drawn with the real unit sprite once the unit region exists
                if(SItems.droneKit != null && region.found()){
                    SItems.droneKit.fullIcon = SItems.droneKit.uiIcon = region;
                }
            }
        };
    }
}
