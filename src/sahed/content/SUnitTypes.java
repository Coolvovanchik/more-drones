package sahed.content;

import mindustry.content.Fx;
import mindustry.gen.UnitEntity;
import mindustry.type.UnitType;
import sahed.ai.DroneAbility;
import sahed.ai.WaypointAI;

public final class SUnitTypes{
    public static UnitType drone;

    private SUnitTypes(){}

    public static void load(){
        drone = new UnitType("drone"){{
            constructor = UnitEntity::create;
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
    }
}
