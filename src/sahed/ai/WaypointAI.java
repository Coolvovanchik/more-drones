package sahed.ai;

import arc.math.Mathf;
import arc.math.geom.Vec2;
import arc.struct.Seq;
import mindustry.ai.types.FlyingAI;
import mindustry.gen.Unit;

import static mindustry.Vars.net;

/** Flies through a saved route and detonates at the last point. */
public class WaypointAI extends FlyingAI{
    public Seq<Vec2> points = new Seq<>();
    public int index;

    private final Vec2 move = new Vec2();

    public WaypointAI(){}

    public WaypointAI(Seq<Vec2> points){
        this.points = new Seq<>(points);
    }

    @Override
    public void updateMovement(){
        if(unit == null || unit.dead || net.client()) return;

        //a controller may be created before the route arrives; never kill a drone just for that
        if(points == null || points.isEmpty()) return;

        if(index >= points.size){
            unit.kill();
            return;
        }

        Vec2 target = points.get(index);
        if(Mathf.dst(unit.x, unit.y, target.x, target.y) <= Math.max(12f, unit.hitSize)){
            index++;
            return;
        }

        move.set(target).sub(unit.x, unit.y).limit(unit.speed());
        unit.movePref(move);
        unit.lookAt(target);
    }
}
