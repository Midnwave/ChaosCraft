package com.blockforge.chaoscraft.modes.fluffy.attacks.unique;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.fluffy.attacks.dodge.FluffyShapes;
import com.blockforge.chaoscraft.modes.fluffy.attacks.kit.FluffyJob;
import org.joml.Vector3f;

/**
 * Move the gold from one end of the rainbow to the other. The rainbow sheds its stripes all the way:
 * red ones skim the floor (jump), violet ones fly at your ears (duck).
 */
final class RainbowErrand extends FluffyJob {
    private static final float END = 8.5f;

    private Bone arch, potA, potB, coin;
    private Tasks.Carry gold;
    private int trips, made, every, next, stripes;
    private float ax, az;

    @Override
    protected void make() {
        size = stage.size();
        trips = Math.round(stage.option("trips"));
        every = Math.max(30, beat(stage.option("stripe-every")));
        next = stage.warn() + 8;
        float turn = stage.random.nextFloat() * 6.28f;
        ax = sin(turn);
        az = cos(turn);
        gold = load();

        arch = bone();
        String[] bands = {"red_wool", "orange_wool", "yellow_wool", "lime_wool", "light_blue_wool", "purple_wool"};
        for (int band = 0; band < bands.length; band++) {
            float wide = END - 0.45f * band, tall = 7.5f - 0.45f * band;
            Vector3f last = null;
            for (int i = 0; i <= 10; i++) {
                double a = Math.PI * i / 10;
                Vector3f point = new Vector3f(ax * cos(a) * wide, sin(a) * tall, az * cos(a) * wide);
                if (last != null) arch.add(Shapes.beam(bands[band], last, point, 0.45f).ghost());
                last = point;
            }
        }
        potA = pot();
        potB = pot();
        coin = bone();
        FluffyShapes.add(coin, "gold_block", 0, 0, 0, 0.8f, 0.8f, 0.2f);
        FluffyShapes.add(coin, "raw_gold_block", 0, 0, 0, 0.4f, 0.4f, 0.26f);
    }

    private Bone pot() {
        Bone b = bone();
        FluffyShapes.disc(b, "black_concrete", 0, 0.5f, 0, 1.1f, 1.0f);
        FluffyShapes.ring(b, "gray_concrete", 0, 1.1f, 0, 1.05f, 12, 0.24f, 0.2f);
        FluffyShapes.disc(b, "gold_block", 0, 1.04f, 0, 0.85f, 0.12f);
        return b;
    }

    private Tasks.Carry load() {
        return new Tasks.Carry(ax * END, az * END, -ax * END, -az * END);
    }

    @Override
    protected float yardRadius() {
        return 11;
    }

    @Override
    protected int window() {
        return Math.round((trips * 190 + 130) * stage.speed());
    }

    @Override
    protected String task() {
        return "Take the gold to the other end, " + trips + " times";
    }

    @Override
    protected void work(int t, Frame f) {
        if (t < stage.warn()) return;
        boolean held = gold.held();
        gold.update(stage.actors);
        if (gold.delivered()) {
            made++;
            for (Actor actor : stage.actors) {
                if (actor.distanceXZ(gold.goalX(), gold.goalZ()) <= 2.2f) stage.release(actor);
            }
            f.sound("block.amethyst_block.chime", gold.goalX(), 2, gold.goalZ(), 3f, 1.4f);
            f.particle("TOTEM_OF_UNDYING", gold.goalX(), 1.5f, gold.goalZ(), 30, 0.8f);
            f.notice(made + " / " + trips + " delivered", 0x7CFF6B);
            if (made < trips) gold = load();
        } else if (!held && gold.held()) {
            f.sound("entity.item.pickup", gold.x(), 1, gold.z(), 3f, 0.8f);
        }
    }

    @Override
    protected boolean done() {
        return made >= trips;
    }

    @Override
    protected void pose(int t, Frame f) {
        float rise = smooth(t / 18f);
        if (!succeeded() && t >= next && t < deadline() - 30) {
            next = t + every;
            stripes++;
            boolean high = stripes % 2 == 0;
            // Each stripe slides the length of the rainbow, one way then the other
            float way = stripes % 4 < 2 ? 1 : -1;
            float pace = Hics.ripple(0.3f, stage.speed());
            int start = t + 10;
            dangers.add(start, start + (int) (22 / pace), tick -> {
                float s = way * (-11 + (tick - start) * pace);
                float x = ax * s, z = az * s;
                return new Hit.Lane(x + az * 9, z - ax * 9, x - az * 9, z + ax * 9, 0.5f,
                        high ? 1.5f : 0, high ? 2.5f : 0.7f);
            });
            f.sound("block.note_block.harp", -ax * way * 10, 2, -az * way * 10, 3f, high ? 1.6f : 0.8f);
        }
        f.bone(arch).at(0, -8 * (1 - rise), 0);
        f.bone(potA).at(ax * END, -2 * (1 - rise), az * END);
        f.bone(potB).at(-ax * END, -2 * (1 - rise), -az * END);
        Frame.State piece = f.bone(coin);
        if (gold.delivered()) piece.hide();
        else {
            piece.at(gold.x(), gold.held() ? 2.5f : 1.9f + sin(t * 0.15) * 0.2f, gold.z()).rotY(t * 0.15);
        }
        if (t % 5 == 0) f.particle("WAX_ON", -ax * END, 1.6f, -az * END, 4, 0.6f);
        if (t % 2 == 0) {
            for (Hit hit : hazards(t)) {
                if (!(hit instanceof Hit.Lane lane)) continue;
                boolean high = lane.yMin() > 1;
                for (int i = 0; i <= 24; i++) {
                    float x = lerp(lane.x1(), lane.x2(), i / 24f), z = lerp(lane.z1(), lane.z2(), i / 24f);
                    if (Math.hypot(x, z) <= yardRadius()) {
                        f.dust(high ? 0x8F00FF : 0xFF2020, x, high ? 1.95f : 0.3f, z, 2, 0.1f, 1.8f);
                    }
                }
            }
        }
    }

    @Override
    protected Coach job(int t, Actor me) {
        return gold.coach(me, "Scoop up the gold", "To the far pot!");
    }
}
