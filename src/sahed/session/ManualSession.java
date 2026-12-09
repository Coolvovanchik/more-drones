package sahed.session;

import arc.Core;
import arc.math.Angles;
import arc.math.Mathf;
import arc.util.Time;
import mindustry.Vars;
import mindustry.gen.Call;
import mindustry.gen.Player;
import mindustry.gen.Unit;
import sahed.ai.DroneAbility;
import sahed.content.SUnitTypes;
import sahed.ui.DroneHudFragment;

/** Client-side state of a manually piloted kamikaze drone. */
public final class ManualSession{
    private static Unit controlled;
    private static boolean active;
    private static DroneHudFragment hud;

    private ManualSession(){}

    /** Must be called after the HUD group exists. */
    public static void initUi(){
        if(Vars.headless || hud != null) return;
        hud = new DroneHudFragment();
        hud.build(Vars.ui.hudGroup);
    }

    /** Polled every frame: possession may arrive from the server at any time. */
    public static void update(){
        if(Vars.state == null || !Vars.state.isGame()){
            reset();
            return;
        }

        Player player = Vars.player;
        Unit unit = player == null ? null : player.unit();

        if(unit != null && unit.isValid() && !unit.dead && unit.type == SUnitTypes.drone){
            controlled = unit;
            active = true;
        }else if(active){
            reset();
        }
    }

    public static boolean isActive(){
        return active && controlled != null && controlled.isValid() && !controlled.dead;
    }

    public static Unit unit(){
        return controlled;
    }

    /** Remaining flight time, in ticks, read from the synced drone ability. */
    public static float timeLeft(){
        Unit unit = controlled;
        if(unit == null || unit.abilities == null) return 0f;

        for(var ability : unit.abilities){
            if(ability instanceof DroneAbility drone){
                return Math.max(drone.lifetime - drone.timer, 0f);
            }
        }
        return 0f;
    }

    public static void explode(){
        Unit unit = controlled;
        if(unit == null || unit.dead || !unit.isValid()) return;
        //only ever detonate the drone this client actually controls
        if(Vars.player != null && Vars.player.unit() != unit) return;
        Call.unitDeath(unit.id);
    }

    /**
     * Mobile only: drive the drone with the on-screen stick instead of dragging the camera.
     * Runs from the HUD scene update, i.e. after the vanilla input has moved the unit.
     */
    public static void mobileControl(float axisX, float axisY){
        if(!Vars.mobile || !isActive()) return;
        if(Vars.state == null || !Vars.state.isGame() || Vars.state.isPaused()) return;

        Unit unit = controlled;
        if(unit == null || unit.dead || !unit.isValid()) return;
        if(Vars.player == null || Vars.player.unit() != unit) return;

        float power = Math.min(Mathf.len(axisX, axisY), 1f);
        if(power <= 0.001f){
            unit.vel.setZero();
        }else{
            float angle = Mathf.angle(axisX, axisY);
            unit.rotation = Angles.moveToward(unit.rotation, angle, unit.type.rotateSpeed * Time.delta);
            float speed = unit.speed() * power;
            unit.vel.set(Angles.trnsx(unit.rotation, speed), Angles.trnsy(unit.rotation, speed));
        }

        //the stick drives the drone, not the camera: keep the drone centered so it does not fly off screen
        Core.camera.position.set(unit.x, unit.y);
    }

    public static void reset(){
        active = false;
        controlled = null;
    }
}
