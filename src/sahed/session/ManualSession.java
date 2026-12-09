package sahed.session;

import arc.Core;
import arc.math.Mathf;
import mindustry.Vars;
import mindustry.gen.Call;
import mindustry.gen.Player;
import mindustry.gen.Unit;
import sahed.ai.DroneAbility;
import sahed.content.SUnitTypes;
import sahed.ui.DroneHudFragment;

/** Client-side state of a manually piloted kamikaze drone. */
public final class ManualSession{
    /** how quickly the camera catches up with the drone; lower = smoother */
    private static final float cameraSmoothing = 0.5f;

    private static Unit controlled;
    private static boolean active;
    private static DroneHudFragment hud;

    private static float axisX, axisY;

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
            if(!active) Core.camera.position.set(unit.x, unit.y);
            controlled = unit;
            active = true;
        }else if(active){
            reset();
            return;
        }

        if(!active || !Vars.mobile) return;

        //a lost touch must never leave the drone flying on its own
        if(!Core.input.isTouched()){
            axisX = axisY = 0f;
        }

        //the stick drives the drone, so the camera has to travel with it
        Unit drone = controlled;
        if(drone != null && drone.isValid() && !drone.dead){
            Core.camera.position.lerpDelta(drone, cameraSmoothing);
        }
    }

    public static boolean isActive(){
        return active && controlled != null && controlled.isValid() && !controlled.dead;
    }

    /** True for the drone this client is currently piloting by hand. */
    public static boolean isManual(Unit unit){
        return active && controlled == unit && Vars.player != null && Vars.player.unit() == unit;
    }

    public static Unit unit(){
        return controlled;
    }

    /** Mobile only: axes from the on-screen stick, read by the drone in its own update. */
    public static void setMobileAxis(float x, float y){
        if(!Vars.mobile) return;
        axisX = Mathf.clamp(x, -1f, 1f);
        axisY = Mathf.clamp(y, -1f, 1f);
    }

    public static float axisX(){
        return axisX;
    }

    public static float axisY(){
        return axisY;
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

    public static void reset(){
        active = false;
        controlled = null;
        axisX = axisY = 0f;
    }
}
