package sahed.ai;

import arc.math.*;
import arc.util.Time;
import mindustry.content.Fx;
import mindustry.entities.Damage;
import mindustry.entities.abilities.Ability;
import mindustry.gen.Unit;

import static mindustry.Vars.net;

/** Per-drone 60 second lifetime, rear exhaust and kamikaze explosion. */
public class DroneAbility extends Ability{
    /** Ticks of flight before self-destruction (60 s at 60 fps). */
    public float lifetime = 60f * 60f;
    /** 2x the 0.3.3 blast (~4950 total), delivered in GVS-style waves. */
    public float blastExplosiveness = 396f;
    /** Fireball count for the GVS-style fire scatter (flammability / 4). */
    public float blastFlammability = 80f;
    /** 1.5x the 0.3.3 radius. */
    public float blastRadius = 12f;

    public float timer;

    public DroneAbility(){
        display = false;
    }

    @Override
    public void update(Unit unit){
        timer += Time.delta;

        if(timer >= lifetime){
            if(!net.client()) unit.kill();
            return;
        }

        if(Mathf.chanceDelta(0.3f)){
            float a = unit.rotation + 180f;
            Fx.fire.at(
                unit.x + Angles.trnsx(a, unit.hitSize * 0.6f),
                unit.y + Angles.trnsy(a, unit.hitSize * 0.6f)
            );
        }
    }

    @Override
    public void death(Unit unit){
        //damage and fire bullets are server-authoritative, but the blast visuals must run on clients too
        boolean server = !net.client();
        Damage.dynamicExplosion(unit.x, unit.y, blastFlammability, blastExplosiveness, 0f, blastRadius, server, server, unit.team, Fx.dynamicExplosion, 3f);
    }
}
