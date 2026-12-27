package com.blockforge.chaoscraft.modes.fluffy.attacks.unique;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.fluffy.attacks.dodge.FluffyShapes;
import com.blockforge.chaoscraft.modes.fluffy.attacks.kit.FluffyJob;

/**
 * Grab your share of the teddy's picnic. Cookies are safe but far apart; the fizzy sweets are close and
 * count double, and give you a hiccup. The host swats, and the ants march through.
 */
final class MidnightFeast extends FluffyJob {
    private static final int FIZZY = 2;

    private Bone blanket, host, swatter;
    private Tasks.Pickups sweets;
    private int need, got, every, next, swats, swatAt = -100;
    private float swatX, swatZ;

    @Override
    protected void make() {
        size = stage.size();
        need = Math.round(stage.option("sweets"));
        every = Math.max(34, beat(stage.option("swat-every")));
        next = stage.warn() + 4;

        sweets = new Tasks.Pickups();
        float turn = stage.random.nextFloat() * 6.28f;
        for (int i = 0; i < FIZZY; i++) {
            float[] at = around(i, FIZZY, 4.4f, turn + 0.9f);
            sweets.add(at[0], at[1]);
        }
        for (int i = 0; i < need + 2; i++) {
            float[] at = around(i, need + 2, i % 2 == 0 ? 8.6f : 7.4f, turn);
            sweets.add(at[0], at[1]);
        }

        blanket = bone();
        for (int x = -2; x <= 2; x++) {
            for (int z = -2; z <= 2; z++) {
                FluffyShapes.add(blanket, Math.floorMod(x + z, 2) == 0 ? "red_wool" : "white_wool", x * 1.9f, 0.04f,
                        z * 1.9f, 1.9f, 0.06f, 1.9f);
            }
        }
        host = bone();
        FluffyShapes.ball(host, "brown_wool", 0, 1.7f, 0, 1.7f);
        FluffyShapes.teddyHead(host, 4.4f, 1.3f, "brown_wool", "white_terracotta");
        for (int side = -1; side <= 1; side += 2) {
            FluffyShapes.ball(host, "brown_wool", side * 1.5f, 0.6f, 1.1f, 0.65f);
        }
        swatter = bone();
        float half = 1.5f * size;
        for (int i = -2; i <= 2; i++) {
            FluffyShapes.add(swatter, "pink_concrete", i * half / 2.2f, 0.1f, 0, 0.18f, 0.16f, half * 2);
            FluffyShapes.add(swatter, "pink_concrete", 0, 0.1f, i * half / 2.2f, half * 2, 0.16f, 0.18f);
        }
        FluffyShapes.add(swatter, "yellow_concrete", 0, 0.2f, half * 2.2f, 0.4f, 0.3f, half * 2.4f);
    }

    @Override
    protected float yardRadius() {
        return 11;
    }

    @Override
    protected int window() {
        return Math.round((need * 55 + 190) * stage.speed());
    }

    @Override
    protected String task() {
        return "Grab " + need + " sweets (fizzy ones count double...)";
    }

    @Override
    protected void work(int t, Frame f) {
        if (t < stage.warn()) return;
        for (Actor actor : stage.actors) {
            int took = sweets.take(java.util.List.of(actor));
            if (took < 0) continue;
            boolean fizzy = took < FIZZY;
            got += fizzy ? 2 : 1;
            float x = sweets.x(took), z = sweets.z(took);
            if (fizzy) {
                Hics.give(f, actor);
                Hics.hic(f, x, 1, z);
                f.sound("entity.player.burp", x, 1, z, 2f, 1.7f);
            } else {
                f.sound("entity.generic.eat", x, 1, z, 2f, 1.3f);
            }
            f.particle("HAPPY_VILLAGER", x, 1, z, 10, 0.5f);
            f.notice(Math.min(got, need) + " / " + need, 0x7CFF6B);
        }
    }

    @Override
    protected boolean done() {
        return got >= need;
    }

    @Override
    protected void pose(int t, Frame f) {
        float rise = smooth(t / 16f);
        if (!succeeded() && t >= next && t < deadline() - 30) {
            next = t + every;
            swats++;
            float[] spot = aim(stage.actors.get(swats % stage.actors.size()), 0.8f);
            swatX = spot[0];
            swatZ = spot[1];
            swatAt = t + beat(28);
            dangers.add(swatAt, swatAt + 3, new Hit.Rect(swatX, swatZ, 1.5f * size, 1.5f * size, 0, 0, 2.5f));
            f.sound("entity.panda.aggressive_ambient", 0, 4, 12, 2f, 1.6f);
            if (swats % 2 == 0) {
                int start = swatAt + 10;
                float pace = Hics.ripple(0.24f, stage.speed());
                float way = stage.random.nextBoolean() ? 1 : -1;
                dangers.add(start, start + (int) (22 / pace), tick -> {
                    float z = way * (-11 + (tick - start) * pace);
                    return new Hit.Lane(-11, z, 11, z, 0.6f, 0, 0.6f);
                });
            }
        }
        f.bone(blanket).at(0, -0.2f * (1 - rise), 0);
        f.bone(host).at(0, -7 * (1 - rise) + (t % 20 < 6 ? 0.15f : 0), 12.5f).rotY(Math.PI);
        Frame.State paddle = f.bone(swatter);
        int left = swatAt - t;
        if (left > beat(28) || left < -10 || succeeded()) paddle.hide();
        else {
            float lift = left > 6 ? 5 : left > 0 ? 5 * left / 6f : 0;
            paddle.at(swatX, lift, swatZ).rotX(left > 6 ? -0.4 : 0);
            if (left == 0) {
                f.sound("entity.slime.squish", swatX, 0, swatZ, 3f, 0.6f);
                f.particle("CLOUD", swatX, 0.3f, swatZ, 25, 1.4f);
            }
        }
        for (int i = 0; i < sweets.size(); i++) {
            if (sweets.taken(i)) continue;
            float x = sweets.x(i), z = sweets.z(i);
            boolean fizzy = i < FIZZY;
            f.prop("sweet" + i, fizzy ? "item:glow_berries" : "item:cookie", x, 0.7f + sin(t * 0.15 + i) * 0.15f, z,
                    t * 0.1f, fizzy ? 1.8f : 1.5f);
            if (t % 6 == i % 6) f.dust(fizzy ? 0xFF3FD0 : 0xFFD23F, x, 1.2f, z, 3, 0.3f, 1.3f);
        }
        if (t % 2 == 0) {
            for (Hit hit : hazards(t)) {
                if (!(hit instanceof Hit.Lane ants)) continue;
                for (float x = -10; x <= 10; x += 1) {
                    if (Math.hypot(x, ants.z1()) <= yardRadius()) {
                        f.dust(0x202020, x + sin(t * 0.5 + x) * 0.2f, 0.2f, ants.z1(), 2, 0.12f, 1.6f);
                    }
                }
            }
        }
    }

    @Override
    protected Coach job(int t, Actor me) {
        int best = -1;
        for (int i = FIZZY; i < sweets.size(); i++) {
            if (!sweets.taken(i) && (best < 0 || me.distanceXZ(sweets.x(i), sweets.z(i))
                    < me.distanceXZ(sweets.x(best), sweets.z(best)))) {
                best = i;
            }
        }
        return best < 0 ? Coach.NONE : Coach.run(sweets.x(best), sweets.z(best), "Cookies don't fizz");
    }
}
