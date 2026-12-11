package sahed.ai;

import mindustry.content.Fx;
import mindustry.entities.Damage;
import mindustry.entities.abilities.Ability;
import mindustry.gen.Unit;

import static mindustry.Vars.net;

/**
 * Small death blast for the cargo drone: it never attacks and never self-destructs,
 * but a shot-down transport should still go up with a bang. Numbers are the
 * pre-0.3.4 shahed blast, without the fire scatter.
 */
public class CargoBlastAbility extends Ability{
    public float explosiveness = 198f;
    public float radius = 8f;

    public CargoBlastAbility(){
        display = false;
    }

    @Override
    public void death(Unit unit){
        boolean server = !net.client();
        Damage.dynamicExplosion(unit.x, unit.y, 0f, explosiveness, 0f, radius, server, false, unit.team, Fx.dynamicExplosion, 2f);
    }
}
