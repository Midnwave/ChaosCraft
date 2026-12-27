package com.blockforge.chaoscraft.modes.bluemoon.attacks.scenery;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.bluemoon.attacks.display.MoonJob;

import java.util.ArrayList;
import java.util.List;

import static com.blockforge.chaoscraft.modes.bluemoon.attacks.display.MoonKit.*;

/**
 * Frozen hearts feed the winter and only a falling star can break them. The star follows you: draw it
 * beside a heart, let it lock on, and get out.
 */
final class StarfallLure extends MoonJob {
    private static final float OUT = 7.5f, BLAST = 2.4f, CRACK = 2.7f;

    private final List<float[]> stars = new ArrayList<>();
    private final List<float[]> splinters = new ArrayList<>();
    private final Bone[] rocks = new Bone[3];
    private Bone[] hearts, cracks, broken;
    private Bone meteor, woods;
    private float[][] spots;
    private int[] left;
    private int count, each, gone, track, lock, since, nextSplinter;
    private boolean locked;
    private float x, z, follow;

    @Override
    protected void make() {
        count = Math.round(stage.option("cores"));
        each = Math.round(stage.option("cracks"));
        track = ticks(44, 30);
        lock = ticks(28, 24);
        follow = 0.32f * clamp(stage.speed(), 0.8f, 1.4f);
        since = stage.warn();
        nextSplinter = stage.warn() + 30;
        float turn = stage.random.nextFloat() * TAU;
        spots = new float[count][];
        left = new int[count];
        hearts = new Bone[count];
        cracks = new Bone[count];
        broken = new Bone[count];
        for (int i = 0; i < count; i++) {
            spots[i] = around(i, count, OUT, turn);
            left[i] = each;
            float hx = spots[i][0], hz = spots[i][1];
            hearts[i] = bone();
            hearts[i].add(box("packed_ice", hx, 0.2f, hz, 1.6f, 0.4f, 1.6f).rotY(PI / 4));
            for (int k = 0; k < 4; k++) {
                float q = PI / 4 + TAU * k / 4;
                hearts[i].add(box("blue_ice", hx + sin(q) * 0.75f, 1.2f, hz + cos(q) * 0.75f, 0.35f, 2.2f, 0.35f)
                        .rotY(q).rotX(-0.3));
            }
            hearts[i].add(box("light_blue_stained_glass", hx, 1.3f, hz, 1.2f, 1.2f, 1.2f).rotY(PI / 4).rotX(PI / 4));
            cracks[i] = bone();
            cracks[i].add(box("black_concrete", hx, 1.4f, hz, 1.5f, 0.09f, 0.09f).rotZ(0.6).rotY(0.4));
            cracks[i].add(box("black_concrete", hx, 1.2f, hz, 0.09f, 1.5f, 0.09f).rotX(0.5).rotZ(0.3));
            broken[i] = bone();
            for (int k = 0; k < 6; k++) {
                float q = TAU * k / 6;
                broken[i].add(box(k % 2 == 0 ? "blue_ice" : "packed_ice", hx + sin(q) * 0.9f, 0.2f,
                        hz + cos(q) * 0.9f, 0.55f, 0.4f, 0.3f).rotY(q).rotZ(0.5));
            }
        }
        meteor = bone();
        orb(meteor, "magma_block", 1.3f, 0, 0, 0);
        meteor.add(box("shroomlight", 0.7f, 0.6f, -0.6f, 0.8f, 0.8f, 0.8f).rotY(0.7));
        meteor.add(box("blackstone", -0.8f, -0.4f, 0.5f, 0.9f, 0.9f, 0.9f).rotX(0.7));
        for (int i = 0; i < rocks.length; i++) {
            rocks[i] = bone();
            orb(rocks[i], "packed_ice", 0.55f, 0, 0, 0);
        }
        woods = bone();
        Frostland.trees(woods, stage.random, 13.5f, 14);
    }

    @Override
    protected float yardRadius() {
        return 12;
    }

    @Override
    protected int window() {
        return count * each * 120 + 200;
    }

    @Override
    protected String task() {
        return "Draw the falling stars onto the frozen hearts";
    }

    @Override
    protected List<Hit> hazards(int t) {
        List<Hit> hits = new ArrayList<>();
        for (float[] star : stars) {
            if (t >= star[0] && t < star[0] + 3) hits.add(new Hit.Circle(star[1], star[2], BLAST, 0, 4));
        }
        for (float[] fall : splinters) {
            if (t >= fall[0] && t < fall[0] + 3) hits.add(new Hit.Circle(fall[1], fall[2], 1.1f, 0, 3));
        }
        return hits;
    }

    @Override
    protected void work(int t, Frame f) {
        if (t >= nextSplinter) {
            float a = stage.random.nextFloat() * TAU, off = 1.5f + stage.random.nextFloat() * 2;
            splinters.add(new float[]{t + 30, stage.target.pos.x + sin(a) * off, stage.target.pos.z + cos(a) * off});
            nextSplinter = t + ticks(40, 26);
            replan();
        }
        if (t < since) return;
        if (t == since) {
            x = stage.target.pos.x;
            z = stage.target.pos.z;
            locked = false;
            f.sound("item.trident.throw", x, 8, z, 4f, 0.5f);
        }
        if (!locked) {
            float dx = stage.target.pos.x - x, dz = stage.target.pos.z - z;
            float length = (float) Math.hypot(dx, dz), step = Math.min(follow, length) / Math.max(0.001f, length);
            x += dx * step;
            z += dz * step;
            if (t % 8 == 0) f.sound("block.note_block.hat", x, 1, z, 3f, 1.4f);
            if (t - since >= track) {
                locked = true;
                stars.add(new float[]{t + lock, x, z});
                replan();
                f.sound("block.beacon.power_select", x, 1, z, 6f, 2f);
            }
            return;
        }
        float[] star = stars.get(stars.size() - 1);
        if (t < star[0]) return;
        since = t + 14;
        for (int i = 0; i < count; i++) {
            if (left[i] <= 0 || far(x, z, spots[i][0], spots[i][1]) > CRACK) continue;
            f.sound("block.glass.break", spots[i][0], 1, spots[i][1], 8f, 0.4f);
            f.particle("SNOWFLAKE", spots[i][0], 1.4f, spots[i][1], 40, 1.2f);
            if (--left[i] <= 0) {
                gone++;
                f.sound("entity.elder_guardian.curse", spots[i][0], 1, spots[i][1], 4f, 1.8f);
                if (gone < count) f.notice(gone + " of " + count + " hearts broken", GOLD);
            }
            break;
        }
    }

    @Override
    protected boolean done() {
        return gone >= count;
    }

    private int next() {
        for (int i = 0; i < count; i++) {
            if (left[i] > 0) return i;
        }
        return -1;
    }

    @Override
    protected void pose(int t, Frame f) {
        float rise = smooth(t / 26f);
        f.bone(woods).at(0, -5 * (1 - rise), 0);
        int wanted = next();
        for (int i = 0; i < count; i++) {
            float hx = spots[i][0], hz = spots[i][1];
            if (left[i] > 0) {
                f.bone(hearts[i]).at(0, -3 * (1 - rise), 0);
                if (left[i] < each) f.bone(cracks[i]).at(0, 0, 0);
                else f.bone(cracks[i]).hide();
                f.bone(broken[i]).hide();
                f.prop("heart" + i, "end_crystal", hx, 0.7f, hz, t * 0.05f, 1f);
                if (t % 9 == 0) f.particle("SNOWFLAKE", hx, 2.4f, hz, 4, 0.5f);
                if (i == wanted && t % 10 == 0) dustRing(f, GOLD, hx, 0.2f, hz, CRACK, 30);
            } else {
                f.bone(hearts[i]).hide();
                f.bone(cracks[i]).hide();
                f.bone(broken[i]).at(0, 0, 0);
            }
        }
        boolean aiming = !succeeded() && t >= since && t >= stage.warn() && t < deadline();
        float[] star = stars.isEmpty() ? null : stars.get(stars.size() - 1);
        if (aiming && t % 2 == 0) {
            dustRing(f, locked ? BLOOD : GOLD, x, 0.2f, z, BLAST, locked ? 32 : 20);
            dustRing(f, locked ? BLOOD : GOLD, x, 0.2f, z, 0.6f, 8);
        }
        if (aiming && locked && star != null) {
            float fall = Math.max(0, star[0] - t) / lock;
            float y = 1 + 15 * fall;
            f.bone(meteor).at(x + 4 * fall, y, z + 4 * fall).rotX(t * 0.3).rotY(t * 0.2);
            f.particle("FLAME", x + 4 * fall, y + 1, z + 4 * fall, 12, 0.7f);
            f.particle("LARGE_SMOKE", x + 4.6f * fall, y + 2, z + 4.6f * fall, 4, 0.5f);
            for (int k = 0; k < 3; k++) {
                float q = t * 0.3f + TAU * k / 3;
                f.prop("ember" + k, "item:fire_charge", x + 4 * fall + sin(q) * 1.8f, y, z + 4 * fall + cos(q) * 1.8f,
                        q, 1.3f);
            }
        } else f.bone(meteor).hide();
        for (float[] hit : stars) {
            if (t == (int) hit[0]) {
                burst(f, hit[1], 0.6f, hit[2], 5f);
                f.particle("EXPLOSION_EMITTER", hit[1], 1, hit[2], 1, 0);
                f.particle("LAVA", hit[1], 0.5f, hit[2], 30, 1.4f);
            }
        }
        int slot = 0;
        for (float[] fall : splinters) {
            float to = fall[0] - t;
            if (to < -4 || to > 30 || slot >= rocks.length) continue;
            f.bone(rocks[slot++]).at(fall[1], Math.max(0.3f, to * 0.4f), fall[2]).rotX(t * 0.3);
            if (to > 0 && t % 5 == 0) dustRing(f, FROST, fall[1], 0.15f, fall[2], 1.1f, 10);
            if (to == 0) burst(f, fall[1], 0.3f, fall[2], 1.2f);
        }
        for (int i = slot; i < rocks.length; i++) f.bone(rocks[i]).hide();
        if (t % 4 == 0) Frostland.flurry(f, stage.random, 12, 6);
    }

    @Override
    protected Coach goal(int t, Actor me) {
        int wanted = next();
        if (wanted < 0) return Coach.NONE;
        float back = 1 - 1.5f / OUT;
        return Coach.run(spots[wanted][0] * back, spots[wanted][1] * back,
                locked ? "Get out of the ring!" : "Lead the star to the heart");
    }
}
