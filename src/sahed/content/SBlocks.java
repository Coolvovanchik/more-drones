package sahed.content;

import mindustry.content.*;
import mindustry.gen.Sounds;
import mindustry.type.*;
import mindustry.world.Block;
import mindustry.world.blocks.production.GenericCrafter;
import sahed.blocks.BatteryCharger;
import sahed.blocks.CargoStation;
import sahed.blocks.ElectroStation;
import sahed.blocks.SahedLauncher;

import static mindustry.type.ItemStack.with;

public final class SBlocks{
    public static Block plasticFactory;
    public static Block batteryFactory;
    public static Block batteryCharger;
    public static Block electroStation;
    public static Block shahedFactory;
    public static Block warheadFactory;
    public static Block launcher;
    public static Block droneFactory;
    public static Block cargoStation;
    public static Block liquidStation;

    private SBlocks(){}

    public static void load(){
        plasticFactory = new GenericCrafter("plastic-factory"){{
            requirements(Category.crafting, with(Items.copper, 60, Items.lead, 50, Items.graphite, 40));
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
            requirements(Category.crafting, with(Items.copper, 60, Items.lead, 90, Items.graphite, 40, Items.titanium, 30));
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
            requirements(Category.crafting, with(Items.copper, 70, Items.lead, 100, Items.silicon, 50, Items.titanium, 40));
            size = 2;
            hasItems = true;
            hasPower = true;
            itemCapacity = 4;
            craftTime = 25f * 60f;
            consumePower(100f / 60f);
            consumeItem(SItems.batteryEmpty, 1);
            outputItem = new ItemStack(SItems.batteryCharged, 1);
            craftEffect = Fx.none;
            updateEffect = Fx.none;
            ambientSound = Sounds.loopElectricHum;
            ambientSoundVolume = 0.05f;
        }};

        electroStation = new ElectroStation("electro-station"){{
            requirements(Category.power, with(Items.copper, 120, Items.lead, 160, Items.silicon, 110, Items.titanium, 90, Items.metaglass, 60));
        }};

        shahedFactory = new GenericCrafter("shahed-factory"){{
            requirements(Category.crafting, with(Items.copper, 140, Items.lead, 120, Items.silicon, 100, Items.titanium, 80, Items.metaglass, 50));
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
            requirements(Category.crafting, with(Items.copper, 120, Items.lead, 100, Items.silicon, 80, Items.titanium, 60, Items.metaglass, 40));
            size = 3;
            hasItems = true;
            hasPower = true;
            itemCapacity = 60;
            craftTime = 300f;
            consumePower(8f);
            consumeItems(with(Items.pyratite, 30, Items.lead, 30, Items.metaglass, 10));
            outputItem = new ItemStack(SItems.warhead, 1);
            craftEffect = Fx.producesmoke;
            updateEffect = Fx.smoke;
            ambientSound = Sounds.loopMachine;
            ambientSoundVolume = 0.05f;
        }};

        launcher = new SahedLauncher("launcher");

        droneFactory = new GenericCrafter("drone-factory"){{
            requirements(Category.crafting, with(
                Items.copper, 170,
                Items.lead, 140,
                Items.silicon, 120,
                Items.titanium, 100,
                Items.metaglass, 60
            ));
            size = 3;
            hasItems = true;
            hasPower = true;
            itemCapacity = 200;
            craftTime = 10f * 60f;
            consumePower(3f);
            consumeItems(with(Items.silicon, 80, Items.titanium, 60, Items.metaglass, 40, SItems.batteryCharged, 1));
            outputItem = new ItemStack(SItems.droneKit, 1);
            craftEffect = Fx.producesmoke;
            updateEffect = Fx.smoke;
            ambientSound = Sounds.loopMachine;
            ambientSoundVolume = 0.05f;
        }};

        cargoStation = new CargoStation("cargo-station", false){{
            requirements(Category.distribution, with(
                Items.copper, 160,
                Items.lead, 140,
                Items.silicon, 120,
                Items.titanium, 100,
                Items.metaglass, 60
            ));
        }};

        liquidStation = new CargoStation("liquid-station", true){{
            requirements(Category.distribution, with(
                Items.copper, 150,
                Items.lead, 130,
                Items.silicon, 120,
                Items.titanium, 100,
                Items.metaglass, 70
            ));
        }};
    }
}
