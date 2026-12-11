package sahed.compat;

import arc.Events;
import arc.util.Log;
import mindustry.content.TechTree;
import mindustry.content.TechTree.TechNode;
import mindustry.game.EventType.ContentInitEvent;
import mindustry.game.Objectives.Produce;
import mindustry.ctype.UnlockableContent;
import mindustry.type.ItemStack;
import mindustry.world.Block;
import sahed.content.SBlocks;
import sahed.content.SItems;
import sahed.content.SUnitTypes;

import static mindustry.Vars.mods;
import static mindustry.type.ItemStack.with;

/**
 * Attaches our production chain to ECLIPSE research when the mod is installed,
 * and to vanilla nodes otherwise. Only public TechTree nodes are created;
 * nothing inside ECLIPSE is patched or modified.
 */
public final class EclipseTree{
    private static boolean loaded;

    private EclipseTree(){}

    public static void register(){
        Events.on(ContentInitEvent.class, e -> load());
    }

    static void load(){
        if(loaded) return;
        loaded = true;

        boolean eclipse = mods.getMod("eclipse") != null;

        TechNode plasticFactory = attach(
            eclipse ? "eclipse-polyethylene" : null,
            "oil-extractor",
            SBlocks.plasticFactory,
            with(mindustry.content.Items.copper, 60, mindustry.content.Items.lead, 50, mindustry.content.Items.graphite, 40)
        );
        node(plasticFactory, SItems.plastic, with());

        //battery line is gated by the vanilla large battery, and paid mostly in titanium
        TechNode batteryFactory = attach(
            null,
            "battery-large",
            SBlocks.batteryFactory,
            with(mindustry.content.Items.titanium, 500, mindustry.content.Items.lead, 1000, mindustry.content.Items.silicon, 500)
        );
        node(batteryFactory, SItems.batteryEmpty, with());

        TechNode charger = node(
            batteryFactory,
            SBlocks.batteryCharger,
            with(mindustry.content.Items.titanium, 250, mindustry.content.Items.lead, 600, mindustry.content.Items.silicon, 300)
        );
        node(charger, SItems.batteryCharged, with());
        node(charger, SBlocks.electroStation, with(mindustry.content.Items.titanium, 300, mindustry.content.Items.lead, 700, mindustry.content.Items.silicon, 350, mindustry.content.Items.metaglass, 200));

        //the Shahed branch is mid-game content: keep it on the vanilla air factory
        //instead of ECLIPSE's late control-unit chain, so it is not locked behind end-game electronics
        TechNode shahedFactory = attach(
            null,
            "air-factory",
            SBlocks.shahedFactory,
            with(mindustry.content.Items.copper, 120, mindustry.content.Items.lead, 110, mindustry.content.Items.silicon, 90, mindustry.content.Items.titanium, 90, mindustry.content.Items.metaglass, 60)
        );
        node(shahedFactory, SItems.payload, with());

        TechNode warheadFactory = attach(
            null,
            "pyratite-mixer",
            SBlocks.warheadFactory,
            with(mindustry.content.Items.copper, 130, mindustry.content.Items.lead, 110, mindustry.content.Items.silicon, 90, mindustry.content.Items.titanium, 80, mindustry.content.Items.metaglass, 60)
        );
        node(warheadFactory, SItems.warhead, with());

        TechNode launcher = node(
            shahedFactory,
            SBlocks.launcher,
            with(mindustry.content.Items.copper, 150, mindustry.content.Items.lead, 130, mindustry.content.Items.silicon, 100, mindustry.content.Items.titanium, 90, mindustry.content.Items.metaglass, 60)
        );
        node(launcher, SUnitTypes.drone, with(mindustry.content.Items.silicon, 50, mindustry.content.Items.titanium, 40));

        //cargo line: the factory follows the Shahed branch. The stations are
        //shown next to the titanium conveyor / pulse conduit, but their research
        //is deliberately huge and stays locked until the first cargo drone kit
        //has actually been produced - the stations are what launch the drone.
        TechNode droneFactory = node(
            shahedFactory,
            SBlocks.droneFactory,
            with(mindustry.content.Items.titanium, 700, mindustry.content.Items.lead, 1100, mindustry.content.Items.silicon, 550, mindustry.content.Items.metaglass, 220)
        );
        node(droneFactory, SItems.droneKit, with(mindustry.content.Items.silicon, 100, mindustry.content.Items.titanium, 80));

        TechNode cargoStation = attach(
            null,
            "titanium-conveyor",
            SBlocks.cargoStation,
            with(mindustry.content.Items.titanium, 1800, mindustry.content.Items.lead, 3000, mindustry.content.Items.silicon, 1200, mindustry.content.Items.metaglass, 500)
        );
        cargoStation.objectives.add(new Produce(SItems.droneKit));

        TechNode liquidStation = attach(
            null,
            "pulse-conduit",
            SBlocks.liquidStation,
            with(mindustry.content.Items.titanium, 1800, mindustry.content.Items.lead, 3000, mindustry.content.Items.silicon, 1200, mindustry.content.Items.metaglass, 700)
        );
        liquidStation.objectives.add(new Produce(SItems.droneKit));

        Log.info("more-drones: tech tree attached (@)", eclipse ? "ECLIPSE" : "vanilla");
    }

    private static TechNode attach(String preferredName, String fallbackName, Block content, ItemStack[] costs){
        TechNode parent = preferredName != null ? find(preferredName) : null;
        if(preferredName != null && parent == null){
            Log.warn("more-drones: ECLIPSE tech node '@' not found, falling back to '@'", preferredName, fallbackName);
        }
        if(parent == null) parent = find(fallbackName);
        if(parent == null){
            Log.warn("more-drones: tech parent '@' not found, placing at the tree root", fallbackName);
            parent = TechTree.all.first();
        }
        return node(parent, content, costs);
    }

    private static TechNode node(TechNode parent, UnlockableContent content, ItemStack[] costs){
        TechNode existing = TechTree.all.find(n -> n.content == content);
        if(existing != null) return existing;

        return new TechNode(parent, content, costs);
    }

    private static TechNode find(String name){
        return TechTree.all.find(n -> n.content.name.equals(name));
    }
}
