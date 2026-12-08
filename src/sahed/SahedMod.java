package sahed;

import arc.Events;
import mindustry.Vars;
import mindustry.game.EventType;
import mindustry.mod.Mod;
import sahed.compat.EclipseTree;
import sahed.content.SBlocks;
import sahed.content.SItems;
import sahed.content.SUnitTypes;
import sahed.session.ManualSession;

public class SahedMod extends Mod{
    public SahedMod(){
        if(Vars.headless) return;

        Events.run(EventType.Trigger.update, ManualSession::update);
        Events.on(EventType.ClientLoadEvent.class, e -> ManualSession.initUi());
        Events.on(EventType.WorldLoadEvent.class, e -> ManualSession.reset());
    }

    @Override
    public void loadContent(){
        SItems.load();
        SUnitTypes.load();
        SBlocks.load();
        EclipseTree.register();
    }
}
