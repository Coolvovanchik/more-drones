package sahed.session;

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

    public static void reset(){
        active = false;
        controlled = null;
    }
}
