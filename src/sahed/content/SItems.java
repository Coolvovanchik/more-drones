package sahed.content;

import arc.graphics.*;
import mindustry.type.*;

public final class SItems {
    public static Item plastic;
    public static Item batteryEmpty;
    public static Item batteryCharged;
    public static Item payload;
    public static Item warhead;
    public static Item droneKit;

    private SItems(){}

    public static void load(){
        plastic = new Item("plastic", Color.valueOf("d7d7d7")){{
            cost = 0.8f;
        }};

        batteryEmpty = new Item("battery-empty", Color.valueOf("8a8f98")){{
            cost = 0.6f;
        }};

        batteryCharged = new Item("battery-charged", Color.valueOf("f2d06b")){{
            cost = 1f;
            explosiveness = 2f;
        }};

        payload = new Item("payload", Color.valueOf("c94b4b")){{
            cost = 1.4f;
            flammability = 0.6f;
            explosiveness = 12f;
        }};

        warhead = new Item("warhead", Color.valueOf("d8d8de")){{
            cost = 2f;
            explosiveness = 10f;
            flammability = 0.2f;
        }};

        droneKit = new Item("drone-kit", Color.valueOf("9aa4b2")){
            {
                cost = 1.2f;
            }

            @Override
            public void loadIcon(){
                //the kit is drawn with the drone sprite, which is already packed at this point
                var region = SUnitTypes.cargoDrone == null
                    ? null
                    : arc.Core.atlas.find(SUnitTypes.cargoDrone.name);
                fullIcon = uiIcon = region != null && region.found() ? region : arc.Core.atlas.find(name);
            }
        };
    }
}
