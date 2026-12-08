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
            requirements(Category.crafting, with(Items.copper, 80, Items.lead, 60, Items.graphite, 40));
            size = 2;
            hasItems = true;
            hasLiquids = true;
            hasPower = true;
            liquidCapacity = 24f;
            craftTime = 60f;
            consumePower(1.2f);
            consumeLiquid(Liquids.oil, 0.2f);
            consumeItems(with(Items.sporePod, 2));
            outputItem = new ItemStack(SItems.plastic, 2);
            craftEffect = Fx.smeltsmoke;
            updateEffect = Fx.pulverizeSmall;
            ambientSound = Sounds.loopMachine;
            ambientSoundVolume = 0.04f;
        }};

        batteryFactory = new GenericCrafter("battery-factory"){{
            requirements(Category.crafting, with(Items.copper, 90, Items.lead, 90, Items.graphite, 30));
            size = 2;
            hasItems = true;
            hasLiquids = true;
            hasPower = true;
            liquidCapacity = 24f;
            craftTime = 75f;
            consumePower(0.9f);
            consumeLiquid(Liquids.water, 0.15f);
            consumeItems(with(Items.copper, 1, Items.lead, 3));
            outputItem = new ItemStack(SItems.batteryEmpty, 1);
            craftEffect = Fx.pulverizeMedium;
            ambientSound = Sounds.loopMachine;
            ambientSoundVolume = 0.04f;
        }};

        batteryCharger = new BatteryCharger("battery-charger"){{
            requirements(Category.crafting, with(Items.copper, 120, Items.lead, 100, Items.silicon, 40, Items.graphite, 40));
            size = 2;
            hasItems = true;
            hasPower = true;
            itemCapacity = 4;
            craftTime = 60f * 60f;
            consumePower(1000f / 3600f);
            consumeItem(SItems.batteryEmpty, 1);
            outputItem = new ItemStack(SItems.batteryCharged, 1);
            craftEffect = Fx.none;
            updateEffect = Fx.sparkShoot;
            ambientSound = Sounds.loopElectricHum;
            ambientSoundVolume = 0.05f;
        }};

        shahedFactory = new GenericCrafter("shahed-factory"){{
            requirements(Category.crafting, with(Items.copper, 160, Items.lead, 120, Items.silicon, 60, Items.titanium, 60, Items.metaglass, 40));
            size = 3;
            hasItems = true;
            hasPower = true;
            itemCapacity = 80;
            craftTime = 120f;
            consumePower(2.5f);
            consumeItems(with(SItems.batteryCharged, 1, SItems.plastic, 30, Items.graphite, 15, Items.metaglass, 25, SItems.warhead, 1));
            outputItem = new ItemStack(SItems.payload, 1);
            craftEffect = Fx.producesmoke;
            updateEffect = Fx.smoke;
            ambientSound = Sounds.loopMachine;
            ambientSoundVolume = 0.05f;
        }};

        warheadFactory = new GenericCrafter("warhead-factory"){{
            requirements(Category.crafting, with(Items.copper, 200, Items.lead, 180, Items.silicon, 100, Items.titanium, 80, Items.metaglass, 60));
            size = 3;
            hasItems = true;
            hasPower = true;
            itemCapacity = 60;
            craftTime = 180f;
            consumePower(3f);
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
