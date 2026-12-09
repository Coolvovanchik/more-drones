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

        TechNode batteryFactory = attach(
            eclipse ? "eclipse-lead-acid-cell" : null,
            "silicon-smelter",
            SBlocks.batteryFactory,
            with(mindustry.content.Items.copper, 80, mindustry.content.Items.lead, 80, mindustry.content.Items.silicon, 40)
        );
        node(batteryFactory, SItems.batteryEmpty, with());

        TechNode charger = node(
            batteryFactory,
            SBlocks.batteryCharger,
            with(mindustry.content.Items.copper, 80, mindustry.content.Items.lead, 70, mindustry.content.Items.silicon, 50, mindustry.content.Items.graphite, 40)
        );
        charger.objectives.add(new Produce(SItems.batteryEmpty));
        node(charger, SItems.batteryCharged, with());

        TechNode shahedFactory = attach(
            eclipse ? "eclipse-control-unit" : null,
            "air-factory",
            SBlocks.shahedFactory,
            with(mindustry.content.Items.copper, 120, mindustry.content.Items.lead, 110, mindustry.content.Items.silicon, 90, mindustry.content.Items.titanium, 90, mindustry.content.Items.metaglass, 60)
        );
        shahedFactory.objectives.add(new Produce(SItems.batteryCharged));
        shahedFactory.objectives.add(new Produce(SItems.plastic));
        node(shahedFactory, SItems.payload, with());

        TechNode warheadFactory = node(
            shahedFactory,
            SBlocks.warheadFactory,
            with(mindustry.content.Items.copper, 130, mindustry.content.Items.lead, 110, mindustry.content.Items.silicon, 90, mindustry.content.Items.titanium, 80, mindustry.content.Items.metaglass, 60)
        );
        warheadFactory.objectives.add(new Produce(SItems.batteryCharged));
        node(warheadFactory, SItems.warhead, with());

        TechNode launcher = node(
            shahedFactory,
            SBlocks.launcher,
            with(mindustry.content.Items.copper, 150, mindustry.content.Items.lead, 130, mindustry.content.Items.silicon, 100, mindustry.content.Items.titanium, 90, mindustry.content.Items.metaglass, 60)
        );
        launcher.objectives.add(new Produce(SItems.payload));
        node(launcher, SUnitTypes.drone, with(mindustry.content.Items.silicon, 50, mindustry.content.Items.titanium, 40));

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
