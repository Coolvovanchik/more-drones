package sahed.ui;

import arc.Core;
import arc.scene.Group;
import arc.scene.event.Touchable;
import arc.scene.ui.Label;
import arc.scene.ui.layout.Table;
import arc.util.Align;
import mindustry.Vars;
import mindustry.ui.Styles;
import sahed.session.ManualSession;

/** Bottom overlay shown only while a kamikaze drone is manually piloted. */
public class DroneHudFragment{
    private final Label timer = new Label("");
    private final DroneJoystick joystick = new DroneJoystick();

    public void build(Group parent){
        timer.setAlignment(Align.center);

        Table box = new Table(Styles.black6);
        box.margin(8f);
        box.add(timer).padBottom(6f).row();
        box.button("@sahed.manual.explode", Styles.defaultt, ManualSession::explode).size(180f, 52f);

        parent.fill(t -> {
            t.name = "sahed-drone-hud";
            t.touchable = Touchable.childrenOnly;
            t.bottom();
            t.visible(ManualSession::isActive);
            t.update(() -> {
                if(!ManualSession.isActive()) return;
                int seconds = Math.max((int)(ManualSession.timeLeft() / 60f), 0);
                timer.setText(Core.bundle.format("sahed.manual.timer") + ": " + seconds);
            });
            t.add(box).padBottom(150f);
        });

        //on phones the unit follows the camera by default, which is unusable for a kamikaze run
        if(!Vars.mobile) return;

        parent.fill(t -> {
            t.name = "sahed-drone-joystick";
            t.touchable = Touchable.childrenOnly;
            t.bottom().left();
            t.visible(ManualSession::isActive);
            t.add(joystick).size(160f).padLeft(28f).padBottom(36f);
            t.update(() -> ManualSession.setMobileAxis(joystick.axisX(), joystick.axisY()));
        });
    }
}
