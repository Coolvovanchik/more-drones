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
            eclipse ? find("eclipse-polyethylene") : null,
            "oil-extractor",
            SBlocks.plasticFactory,
            with(mindustry.content.Items.copper, 40, mindustry.content.Items.lead, 30, mindustry.content.Items.graphite, 20)
        );
        node(plasticFactory, SItems.plastic, with());

        TechNode batteryFactory = attach(
            eclipse ? find("eclipse-industrial-battery") : null,
            "silicon-smelter",
            SBlocks.batteryFactory,
            with(mindustry.content.Items.copper, 50, mindustry.content.Items.lead, 50, mindustry.content.Items.silicon, 20)
        );
        node(batteryFactory, SItems.batteryEmpty, with());

        TechNode charger = node(
            batteryFactory,
            SBlocks.batteryCharger,
            with(mindustry.content.Items.copper, 40, mindustry.content.Items.lead, 40, mindustry.content.Items.silicon, 20)
        );
        charger.objectives.add(new Produce(SItems.batteryEmpty));
        node(charger, SItems.batteryCharged, with());

        TechNode shahedFactory = attach(
            eclipse ? find("eclipse-microchip") : null,
            "air-factory",
            SBlocks.shahedFactory,
            with(mindustry.content.Items.copper, 60, mindustry.content.Items.lead, 50, mindustry.content.Items.silicon, 40, mindustry.content.Items.titanium, 40)
        );
        shahedFactory.objectives.add(new Produce(SItems.batteryCharged));
        shahedFactory.objectives.add(new Produce(SItems.plastic));
        node(shahedFactory, SItems.payload, with());

        TechNode warheadFactory = node(
            shahedFactory,
            SBlocks.warheadFactory,
            with(mindustry.content.Items.copper, 80, mindustry.content.Items.lead, 70, mindustry.content.Items.silicon, 50, mindustry.content.Items.titanium, 40)
        );
        warheadFactory.objectives.add(new Produce(SItems.batteryCharged));
        node(warheadFactory, SItems.warhead, with());

        TechNode launcher = node(
            shahedFactory,
            SBlocks.launcher,
            with(mindustry.content.Items.copper, 80, mindustry.content.Items.lead, 70, mindustry.content.Items.silicon, 50, mindustry.content.Items.titanium, 50, mindustry.content.Items.metaglass, 20)
        );
        launcher.objectives.add(new Produce(SItems.payload));
        node(launcher, SUnitTypes.drone, with(mindustry.content.Items.silicon, 30, mindustry.content.Items.titanium, 20));

        Log.info("sahed: tech tree attached (@)", eclipse ? "ECLIPSE" : "vanilla");
    }

    private static TechNode attach(TechNode preferred, String fallbackName, Block content, ItemStack[] costs){
        TechNode parent = preferred != null ? preferred : find(fallbackName);
        if(parent == null){
            Log.warn("sahed: tech parent '@' not found, placing at the tree root", fallbackName);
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
