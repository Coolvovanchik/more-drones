package sahed.content;

import mindustry.content.*;
import mindustry.gen.Sounds;
import mindustry.type.*;
import mindustry.world.Block;
import mindustry.world.blocks.production.GenericCrafter;
import sahed.blocks.BatteryCharger;
import sahed.blocks.SahedLauncher;

import static mindustry.type.ItemStack.with;

public final class SBlocks{
    public static Block plasticFactory;
    public static Block batteryFactory;
    public static Block batteryCharger;
    public static Block shahedFactory;
    public static Block warheadFactory;
    public static Block launcher;

    private SBlocks(){}

    public static void load(){
        plasticFactory = new GenericCrafter("plastic-factory"){{
            requirements(Category.crafting, with(Items.copper, 120, Items.lead, 90, Items.graphite, 70));
            size = 2;
            hasItems = true;
            hasLiquids = true;
            hasPower = true;
            liquidCapacity = 24f;
            craftTime = 120f;
            consumePower(4f);
            consumeLiquid(Liquids.oil, 0.25f);
            consumeItems(with(Items.sporePod, 3));
            outputItem = new ItemStack(SItems.plastic, 2);
            craftEffect = Fx.smeltsmoke;
            updateEffect = Fx.pulverizeSmall;
            ambientSound = Sounds.loopMachine;
            ambientSoundVolume = 0.04f;
        }};

        batteryFactory = new GenericCrafter("battery-factory"){{
            requirements(Category.crafting, with(Items.copper, 130, Items.lead, 120, Items.graphite, 60, Items.silicon, 30));
            size = 2;
            hasItems = true;
            hasLiquids = true;
            hasPower = true;
            liquidCapacity = 24f;
            craftTime = 150f;
            consumePower(4f);
            consumeLiquid(Liquids.water, 0.2f);
            consumeItems(with(Items.copper, 2, Items.lead, 4, Items.silicon, 1));
            outputItem = new ItemStack(SItems.batteryEmpty, 1);
            craftEffect = Fx.pulverizeMedium;
            ambientSound = Sounds.loopMachine;
            ambientSoundVolume = 0.04f;
        }};

        batteryCharger = new BatteryCharger("battery-charger"){{
            requirements(Category.crafting, with(Items.copper, 180, Items.lead, 150, Items.silicon, 80, Items.graphite, 70));
            size = 2;
            hasItems = true;
            hasPower = true;
            itemCapacity = 4;
            craftTime = 60f * 60f;
            consumePower(100f / 60f);
            consumeItem(SItems.batteryEmpty, 1);
            outputItem = new ItemStack(SItems.batteryCharged, 1);
            craftEffect = Fx.none;
            updateEffect = Fx.sparkShoot;
            ambientSound = Sounds.loopElectricHum;
            ambientSoundVolume = 0.05f;
        }};

        shahedFactory = new GenericCrafter("shahed-factory"){{
            requirements(Category.crafting, with(Items.copper, 240, Items.lead, 190, Items.silicon, 120, Items.titanium, 110, Items.metaglass, 70));
            size = 3;
            hasItems = true;
            hasPower = true;
            itemCapacity = 100;
            craftTime = 600f;
            consumePower(18f);
            consumeItems(with(SItems.batteryCharged, 1, SItems.plastic, 30, Items.silicon, 20, Items.graphite, 15, Items.metaglass, 25, SItems.warhead, 1));
            outputItem = new ItemStack(SItems.payload, 1);
            craftEffect = Fx.producesmoke;
            updateEffect = Fx.smoke;
            ambientSound = Sounds.loopMachine;
            ambientSoundVolume = 0.05f;
        }};

        warheadFactory = new GenericCrafter("warhead-factory"){{
            requirements(Category.crafting, with(Items.copper, 260, Items.lead, 230, Items.silicon, 140, Items.titanium, 110, Items.metaglass, 80));
            size = 3;
            hasItems = true;
            hasPower = true;
            itemCapacity = 60;
            craftTime = 300f;
            consumePower(8f);
            consumeItems(with(Items.blastCompound, 10, Items.lead, 30, Items.metaglass, 10));
            outputItem = new ItemStack(SItems.warhead, 1);
            craftEffect = Fx.producesmoke;
            updateEffect = Fx.smoke;
            ambientSound = Sounds.loopMachine;
            ambientSoundVolume = 0.05f;
        }};

        launcher = new SahedLauncher("launcher");
    }
}
