package com.blockforge.chaoscraft.modes.fluffy.attacks.unique;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.fluffy.attacks.dodge.FluffyShapes;
import com.blockforge.chaoscraft.modes.fluffy.attacks.kit.Dangers;
import com.blockforge.chaoscraft.modes.fluffy.attacks.kit.Rehearsal;

/**
 * You are inside a snow globe, and whoever holds it has hiccups. Each "hic" hurls everybody into the
 * candy thorns on one side, unless they hold their breath or are already at the far side. Sugar falls.
 */
final class SnowGlobe extends DodgeScript {
    private static final float YARD = 11;
    private static final float THORNS = 7.5f;
    private static final int FLAKES = 6;

    private final Dangers dangers = new Dangers();
    private final Rehearsal rehearsal = new Rehearsal(dangers::at);
    private Bone glass, thorns, base;
    private final Bone[] flakes = new Bone[FLAKES];
    private final float[][] falling = new float[FLAKES][];
    private int shakes, cycle, first, sent;
    private float[] side;

    @Override
    protected void build() {
        rail(Fence.circle(0, 0, YARD));
        shakes = Math.round(stage.option("shakes"));
        cycle = Math.max(48, Math.round(stage.option("shake-every") / stage.speed()));
        first = stage.warn() + 34;
        side = new float[shakes];
        float a = stage.random.nextFloat() * 6.28f;
        for (int i = 0; i < shakes; i++) {
            a += 1.8f + stage.random.nextFloat() * 2.6f;
            side[i] = a;
            float to = a;
            int at = shake(i);
            dangers.add(at + 2, at + 14, new Hit.Sector(0, 0, THORNS, YARD + 3, to - 1.25f, to + 1.25f, 0, 3));
        }

        glass = bone();
        for (int i = 0; i < 20; i++) {
            double r = Math.PI * 2 * i / 20;
            glass.add(FluffyShapes.box("glass_pane", sin(r) * (YARD + 0.8f), 2.5f, cos(r) * (YARD + 0.8f), 3.4f, 5, 0.1f)
                    .rotY(r));
            glass.add(FluffyShapes.box("glass", sin(r) * (YARD - 1), 6.4f, cos(r) * (YARD - 1), 3.2f, 0.12f, 3.2f)
                    .rotY(r).rotX(0.55 * cos(r)).rotZ(-0.55 * sin(r)));
        }
        base = bone();
        FluffyShapes.ring(base, "dark_oak_planks", 0, 0.2f, 0, YARD + 1.4f, 32, 1.2f, 0.4f);
        FluffyShapes.ring(base, "gold_block", 0, 0.5f, 0, YARD + 1.4f, 32, 0.3f, 0.2f);
        thorns = bone();
        for (int row = 0; row < 3; row++) {
            for (int i = 0; i < 9; i++) {
                double r = -1.15 + 2.3 * (i + (row % 2) * 0.5) / 9;
                float far = THORNS + 0.5f + row * 1.3f;
                thorns.add(FluffyShapes.box(i % 2 == 0 ? "red_concrete" : "white_concrete", sin(r) * far, 0.55f,
                        cos(r) * far, 0.22f, 1.3f, 0.22f).rotX(-0.35 * cos(r)).rotZ(0.35 * sin(r)));
            }
        }
        for (int i = 0; i < FLAKES; i++) {
            flakes[i] = bone();
            for (int arm = 0; arm < 3; arm++) {
                flakes[i].add(FluffyShapes.box("snow_block", 0, 0, 0, 2.2f, 0.3f, 0.34f).rotY(Math.PI / 3 * arm));
            }
            FluffyShapes.ball(flakes[i], "white_wool", 0, 0, 0, 0.45f);
        }
    }

    private int shake(int i) {
        return first + i * cycle;
    }

    @Override
    public int duration() {
        return shake(shakes - 1) + 30;
    }

    @Override
    public Fence fence(int t) {
        return Fence.circle(0, 0, YARD);
    }

    /** The shake that is coming, or has only just happened. */
    private int coming(int t) {
        return Math.max(0, Math.min(shakes - 1, Math.floorDiv(t - 16 - first, cycle) + 1));
    }

    @Override
    protected void frame(int t, Frame f) {
        float rise = smooth(t / 20f);
        int next = coming(t);
        int at = shake(next);
        float to = side[next];
        float jolt = 0;
        for (int i = 0; i < shakes; i++) {
            int since = t - shake(i);
            if (since < -12 || since > 10) continue;
            jolt = sin(since * 2.4) * (since < 0 ? 0.008f * (12 + since) : 0.01f * (10 - since));
        }
        f.bone(glass).at(0, -7 * (1 - rise), 0).rotZ(jolt);
        f.bone(base).at(0, -2 * (1 - rise), 0).rotZ(jolt * 0.5f);
        f.bone(thorns).at(0, -2 * (1 - rise), 0).rotY(to);

        if (t % 4 == 0 && at - t > 0 && at - t <= 34) {
            f.warn(new Hit.Sector(0, 0, THORNS, YARD, to - 1.25f, to + 1.25f, 0, 3), 0xFF4060);
        }
        if (t == at - 22) {
            f.sound("entity.fox.sniff", sin(to) * -6, 3, cos(to) * -6, 3f, 1.4f);
            f.notice("hic... it's about to shake! (sneak)", 0x9FE8FF);
        }
        if (t == at) {
            Hics.hic(f, 0, 3, 0);
            f.sound("block.glass.hit", 0, 3, 0, 4f, 0.6f);
            f.sound("entity.generic.explode", 0, 2, 0, 1.5f, 1.8f);
            f.particle("SNOWFLAKE", 0, 3, 0, 150, 7);
            for (Actor actor : stage.actors) {
                if (!actor.sneaking) {
                    f.push(actor.pos.x, actor.pos.z, 0.1f, sin(to) * 3.3f, 0, cos(to) * 3.3f);
                } else if (next % 2 == 1) {
                    stage.release(actor);
                }
            }
        }
        for (int i = 0; i < shakes; i++) {
            // Between shakes the sugar settles on whoever is about
            if (t != shake(i) - cycle + 18) continue;
            for (Actor actor : stage.actors) {
                int lands = shake(i) - Math.max(16, cycle / 3);
                float x = actor.pos.x, z = actor.pos.z;
                float out = (float) Math.hypot(x, z);
                if (out > YARD - 1) {
                    x *= (YARD - 1) / out;
                    z *= (YARD - 1) / out;
                }
                dangers.add(lands, lands + 3, new Hit.Circle(x, z, 1.4f * stage.size(), 0, 3));
                falling[sent++ % FLAKES] = new float[]{x, z, t, lands};
            }
        }
        if (t >= stage.warn()) {
            for (Hit hit : dangers.at(t)) f.hit(hit);
        }
        if (t % 4 == 0) {
            for (Hit hit : dangers.at(t + 16)) {
                if (hit instanceof Hit.Circle && f.warnings.size() < 30) f.warn(hit, 0x9FE8FF);
            }
        }
        for (int i = 0; i < FLAKES; i++) {
            float[] flake = falling[i];
            Frame.State state = f.bone(flakes[i]);
            if (flake == null || t > flake[3] + 6) {
                state.hide();
                continue;
            }
            float left = clamp01((flake[3] - t) / Math.max(1, flake[3] - flake[2]));
            state.at(flake[0], 0.3f + left * 9, flake[1]).rotY(t * 0.2).scale(stage.size());
            if (t == (int) flake[3]) {
                f.sound("block.snow.break", flake[0], 0, flake[1], 3f, 0.7f);
                f.particle("ITEM_SNOWBALL", flake[0], 0.4f, flake[1], 30, 1.2f);
            }
        }
        if (t % 5 == 0) f.particle("SNOWFLAKE", 0, 5, 0, 12, 7);
    }

    @Override
    public Coach coach(int t, Actor me) {
        int at = shake(coming(t));
        if (t >= at - 3 && t <= at) return new Coach(null, null, false, true, false, "Hold your breath!");
        return rehearsal.coach(t, me, leash(t));
    }
}
