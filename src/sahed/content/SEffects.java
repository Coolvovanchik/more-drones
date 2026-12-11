package sahed.content;

import arc.graphics.Blending;
import arc.graphics.Color;
import arc.graphics.g2d.Draw;
import arc.graphics.g2d.Fill;
import arc.math.Angles;
import arc.math.Rand;
import mindustry.entities.Effect;
import mindustry.graphics.Layer;

/**
 * Pad effects for the cargo stations.
 *
 * <p>They are drawn at {@link Layer#blockOver} on purpose: the vanilla dust
 * effects live on {@code Layer.debris}, which is below blocks, so a 3x3 station
 * simply covers them and the landing looks silent.</p>
 */
public final class SEffects{
    private static final Rand rand = new Rand();
    private static final Color dustLight = Color.valueOf("d5dbe4");
    private static final Color dustDark = Color.valueOf("9aa3b2");
    private static final Color emberHot = Color.valueOf("ffd27a");
    private static final Color emberCold = Color.valueOf("ff5f14");

    /** Ring of dust pushed out of the pad in every direction. */
    public static final Effect padDust = new Effect(34f, 110f, e -> {
        rand.setSeed(e.id);
        for(int i = 0; i < 12; i++){
            float angle = i * 30f + rand.range(12f);
            float reach = rand.random(10f, 30f);
            float dist = 6f + e.fin() * reach;
            float size = rand.random(1.4f, 3.2f) * (0.4f + e.fout());

            Draw.color(i % 2 == 0 ? dustLight : dustDark);
            Draw.alpha(0.55f * e.fout());
            Fill.circle(e.x + Angles.trnsx(angle, dist), e.y + Angles.trnsy(angle, dist), size);
        }
        Draw.color();
    }).layer(Layer.blockOver + 0.05f);

    /** Thick smoke rising off the pad, with a short burst of embers mixed in. */
    public static final Effect padSmoke = new Effect(85f, 120f, e -> {
        rand.setSeed(e.id);

        for(int i = 0; i < 8; i++){
            float angle = rand.random(360f);
            float dist = rand.random(4f, 17f);
            float rise = e.fin() * rand.random(8f, 20f);

            Draw.color(dustDark);
            Draw.alpha(0.34f * e.fout(0.35f));
            Fill.circle(
                e.x + Angles.trnsx(angle, dist) + rand.range(2f),
                e.y + Angles.trnsy(angle, dist) + rise,
                2.4f + e.fin() * 3.2f
            );
        }

        //fire lives for the first half a second only
        e.scaled(30f, f -> {
            rand.setSeed(e.id + 7);
            Draw.blend(Blending.additive);
            for(int i = 0; i < 6; i++){
                float angle = rand.random(360f);
                float dist = rand.random(3f, 14f);
                float rise = f.fin() * rand.random(6f, 18f);

                Draw.color(emberHot, emberCold, f.fin());
                Draw.alpha(0.6f * f.fout(0.2f));
                Fill.circle(
                    f.x + Angles.trnsx(angle, dist),
                    f.y + Angles.trnsy(angle, dist) + rise,
                    0.9f + f.fout() * 1.8f
                );
            }
            Draw.blend();
            Draw.color();
        });
        Draw.color();
    }).layer(Layer.blockOver + 0.06f);

    /** Small puff emitted around the pad ring while the landing dust is running. */
    public static final Effect padPuff = new Effect(26f, 50f, e -> {
        rand.setSeed(e.id);
        float angle = rand.random(360f);
        float dist = rand.random(0f, 5f);

        Draw.color(rand.chance(0.5f) ? dustLight : dustDark);
        Draw.alpha(0.35f * e.fout());
        Fill.circle(
            e.x + Angles.trnsx(angle, dist),
            e.y + Angles.trnsy(angle, dist) - e.fin() * 3f,
            1.1f + e.fin() * 2.2f
        );

        if(rand.chance(0.2f)){
            Draw.blend(Blending.additive);
            Draw.color(emberHot, emberCold, e.fin());
            Draw.alpha(0.4f * e.fout());
            Fill.circle(
                e.x + Angles.trnsx(angle, dist),
                e.y + Angles.trnsy(angle, dist) - e.fin() * 4f,
                0.7f + e.fout() * 1.1f
            );
            Draw.blend();
        }
        Draw.color();
    }).layer(Layer.blockOver + 0.05f);

    private SEffects(){}
}
