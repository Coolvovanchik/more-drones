package sahed.ai;

import arc.math.geom.Vec2;
import arc.util.Time;
import mindustry.entities.units.AIController;
import mindustry.gen.Building;
import mindustry.gen.Groups;
import mindustry.gen.Unit;
import sahed.blocks.CargoStation.CargoStationBuild;

import static mindustry.Vars.*;

/**
 * Dumb follower: the cargo station owns the route, the phase and every waypoint
 * index, this controller only flies to the point the station hands it.
 */
public class CargoAI extends AIController{
    public int home = -1;

    /** How long the station may stay unfound before the drone counts as orphaned. */
    public float lostGrace = 120f;

    private final Vec2 move = new Vec2();
    private final Vec2 target = new Vec2();
    private float lost;

    public CargoAI(){}

    public CargoAI(int home){
        this.home = home;
    }

    /** The station that owns this drone, found by id so it survives a save/load. */
    private CargoStationBuild homeStation(){
        if(world == null) return null;

        if(home >= 0){
            Building b = world.build(home);
            if(b instanceof CargoStationBuild station && station.team == unit.team && station.droneId == unit.id){
                return station;
            }
        }

        //controllers are not saved with the unit: after loading, look the owner up again
        for(Building b : Groups.build){
            if(b instanceof CargoStationBuild station && station.team == unit.team && station.droneId == unit.id){
                home = station.pos();
                return station;
            }
        }

        return null;
    }

    @Override
    public void updateMovement(){
        Unit unit = this.unit;
        if(unit == null || unit.dead || net.client()) return;

        CargoStationBuild station = homeStation();
        if(station == null){
            //do not kill the drone on a single transient frame: the station may be
            //being rebuilt, synced or reloaded; only orphan it after a short grace period
            lost += Time.delta;
            if(lost >= lostGrace) unit.kill();
            return;
        }
        lost = 0f;

        if(!station.navTarget(target)) return;
        if(target.dst(unit.x, unit.y) <= Math.max(10f, unit.hitSize * 0.5f)) return;

        move.set(target).sub(unit.x, unit.y).limit(unit.speed());
        unit.movePref(move);
        unit.lookAt(target);
    }
}
