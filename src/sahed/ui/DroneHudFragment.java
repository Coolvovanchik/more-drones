package sahed.ui;

import arc.Core;
import arc.scene.Group;
import arc.scene.ui.Label;
import arc.scene.ui.layout.Table;
import arc.util.Align;
import mindustry.ui.Styles;
import sahed.session.ManualSession;

/** Bottom overlay shown only while a kamikaze drone is manually piloted. */
public class DroneHudFragment{
    private final Label timer = new Label("");

    public void build(Group parent){
        timer.setAlignment(Align.center);

        Table box = new Table(Styles.black6);
        box.margin(8f);
        box.add(timer).padBottom(6f).row();
        box.button("@sahed.manual.explode", Styles.defaultt, ManualSession::explode).size(180f, 52f);

        parent.fill(t -> {
            t.name = "sahed-drone-hud";
            t.bottom();
            t.visible(ManualSession::isActive);
            t.update(() -> {
                if(!ManualSession.isActive()) return;
                int seconds = Math.max((int)(ManualSession.timeLeft() / 60f), 0);
                timer.setText(Core.bundle.format("sahed.manual.timer") + ": " + seconds);
            });
            t.add(box).padBottom(150f);
        });
    }
}
