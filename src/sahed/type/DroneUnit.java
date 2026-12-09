package sahed.type;

import arc.math.Angles;
import arc.math.Mathf;
import arc.math.geom.Vec2;
import arc.util.Time;
import mindustry.Vars;
import mindustry.gen.UnitEntity;
import sahed.session.ManualSession;

/**
 * Drone unit that can be flown with the on-screen stick.
 *
 * <p>Vanilla mobile input steers a possessed unit towards the camera, which fights the stick and
 * makes the drone jerk. While the stick is in use this unit ignores {@link #movePref(Vec2)} and
 * applies its own smoothly accelerated velocity instead.</p>
 */
public class DroneUnit extends UnitEntity{
    private static final Vec2 targetVelocity = new Vec2();

    public static DroneUnit create(){
        return new DroneUnit();
    }

    @Override
    public void movePref(Vec2 movement){
        if(Vars.mobile && ManualSession.isManual(this)) return;
        super.movePref(movement);
    }

    @Override
    public void update(){
        if(Vars.mobile && ManualSession.isManual(this)) updateStick();
        super.update();
    }

    private void updateStick(){
        float axisX = ManualSession.axisX(), axisY = ManualSession.axisY();
        float power = Math.min(Mathf.len(axisX, axisY), 1f);

        if(power < 0.01f || (Vars.state != null && Vars.state.isPaused())){
            targetVelocity.setZero();
        }else{
            float angle = Mathf.angle(axisX, axisY);
            //face the stick direction a bit faster than the default hull turn rate
            rotation = Angles.moveToward(rotation, angle, type.rotateSpeed * 1.5f * Time.delta);
            float speed = speed() * power;
            targetVelocity.set(Angles.trnsx(angle, speed), Angles.trnsy(angle, speed));
        }

        //accelerate towards the target instead of snapping the velocity: this removes the stutter
        vel.approachDelta(targetVelocity, speed() * type.accel * 2f);
    }
}
