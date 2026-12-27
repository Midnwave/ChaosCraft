package com.blockforge.chaoscraft.modes.bluemoon.attacks.scenery;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.bluemoon.attacks.display.MoonJob;

import java.util.ArrayList;
import java.util.List;

import static com.blockforge.chaoscraft.modes.bluemoon.attacks.display.MoonKit.*;

/**
 * The sky splits open in burning seams, and each spits embers at you. Punch them back to weld the seams
 * shut with ice while the ash rains down.
 */
final class EmberHail extends MoonJob {
    private static final float FAR = 13.5f, HIGH = 5.5f;

    private final List<float[]> lands = new ArrayList<>();
    private final List<float[]> ash = new ArrayList<>();
    private final Bone[] rocks = new Bone[5];
    private Bone[] rims, cores, plugs;
    private Bone burnt;
    private float[][] seams;
    private int[] left;
    private Tasks.Volley volley;
    private float aimX, aimZ;
    private int count, each, flight, shot = -1, landing, nextShot, nextAsh, sealed;

    @Override
    protected void make() {
        count = Math.round(stage.option("fissures"));
        each = Math.round(stage.option("returns"));
        flight = ticks(stage.option("flight-ticks"), 24);
        nextShot = stage.warn();
        nextAsh = stage.warn() + 20;
        float turn = stage.random.nextFloat() * TAU;
        seams = new float[count][];
        left = new int[count];
        rims = new Bone[count];
        cores = new Bone[count];
        plugs = new Bone[count];
        for (int i = 0; i < count; i++) {
            seams[i] = around(i, count, FAR, turn);
            left[i] = each;
            rims[i] = bone();
            for (int k = 0; k < 9; k++) {
                float q = TAU * k / 9;
                float out = 1.5f + (k % 3) * 0.35f;
                rims[i].add(box(k % 3 == 0 ? "magma_block" : "crying_obsidian", sin(q) * out, cos(q) * out * 0.8f, 0,
                        1.1f, 0.6f, 0.5f).rotZ(-q));
            }
            cores[i] = bone();
            cores[i].add(box("orange_stained_glass", 0, 0, 0.1f, 2.2f, 1.6f, 0.2f).rotZ(0.3));
            cores[i].add(box("shroomlight", 0, 0, 0.2f, 1.1f, 0.9f, 0.2f).rotZ(PI / 4));
            plugs[i] = bone();
            plugs[i].add(box("packed_ice", 0, 0, 0, 2.6f, 2f, 0.6f).rotZ(0.2));
            plugs[i].add(box("blue_ice", 0.2f, 0.1f, -0.2f, 1.5f, 1.2f, 0.6f).rotZ(-0.5));
        }
        burnt = bone();
        for (int i = 0; i < 16; i++) {
            float a = stage.random.nextFloat() * TAU, r = 3 + stage.random.nextFloat() * 9;
            burnt.add(box(i % 3 == 0 ? "magma_block" : "blackstone", sin(a) * r, 0.03f, cos(a) * r,
                    0.6f + stage.random.nextFloat(), 0.06f, 0.6f + stage.random.nextFloat()).rotY(a));
        }
        Frostland.trees(burnt, stage.random, 13.5f, 9);
        for (int i = 0; i < rocks.length; i++) {
            rocks[i] = bone();
            orb(rocks[i], i % 2 == 0 ? "blackstone" : "basalt", 0.6f, 0, 0, 0);
        }
    }

    @Override
    protected float yardRadius() {
        return 12;
    }

    @Override
    protected int window() {
        return count * each * (Math.round(stage.option("flight-ticks")) * 3 / 2 + 30) + 140;
    }

    @Override
    protected String task() {
        return "Punch the embers back into the sky!";
    }

    @Override
    protected List<Hit> hazards(int t) {
        List<Hit> hits = new ArrayList<>();
        if (volley != null && !volley.returning() && t >= landing && t < landing + 3) {
            hits.add(new Hit.Circle(aimX, aimZ, 1.8f, 0, 3));
        }
        for (float[] land : lands) {
            if (t >= land[0] && t < land[0] + 3) hits.add(new Hit.Circle(land[1], land[2], 1.8f, 0, 3));
        }
        for (float[] fall : ash) {
            if (t >= fall[0] && t < fall[0] + 3) hits.add(new Hit.Circle(fall[1], fall[2], 1.3f, 0, 3));
        }
        return hits;
    }

    @Override
    protected void work(int t, Frame f) {
        if (t >= nextAsh) {
            float a = stage.random.nextFloat() * TAU, off = stage.random.nextFloat() * 2.5f;
            ash.add(new float[]{t + 34, stage.target.pos.x + sin(a) * off, stage.target.pos.z + cos(a) * off});
            nextAsh = t + ticks(46, 28);
            replan();
        }
        if (volley == null && t >= nextShot && sealed < count) {
            do shot = (shot + 1) % count;
            while (left[shot] <= 0);
            float[] aim = Frostland.ahead(stage.target, 8, 8);
            aimX = aim[0];
            aimZ = aim[1];
            volley = new Tasks.Volley(seams[shot][0], HIGH, seams[shot][1], aimX, aimZ, t, flight, 0);
            landing = t + flight;
            replan();
            f.sound("entity.blaze.shoot", seams[shot][0], HIGH, seams[shot][1], 6f, 0.6f);
        }
        if (volley == null) return;
        if (volley.update(f, t)) {
            lands.add(new float[]{t, aimX, aimZ});
            volley = null;
            nextShot = t + 14;
            replan();
        } else if (volley.returned() > 0) {
            volley = null;
            nextShot = t + 10;
            replan();
            float[] seam = seams[shot];
            f.particle("EXPLOSION", seam[0], HIGH, seam[1], 4, 0.8f);
            f.sound("block.fire.extinguish", seam[0], HIGH, seam[1], 6f, 0.6f);
            if (--left[shot] <= 0) {
                sealed++;
                f.sound("block.glass.place", seam[0], HIGH, seam[1], 6f, 0.5f);
                if (sealed < count) f.notice(sealed + " of " + count + " seams shut", GOLD);
            }
        }
    }

    @Override
    public void onStrike(String id, Actor by) {
        if (volley == null || !id.equals(Tasks.Volley.ID) || !volley.strike(now)) return;
        replan();
    }

    @Override
    protected boolean done() {
        return sealed >= count;
    }

    @Override
    protected void pose(int t, Frame f) {
        float rise = smooth(t / 30f);
        f.bone(burnt).at(0, -4 * (1 - rise), 0);
        for (int i = 0; i < count; i++) {
            float x = seams[i][0], z = seams[i][1], face = heading(x, z);
            f.bone(rims[i]).at(x, HIGH, z).rotY(face).scale(rise);
            if (left[i] > 0) {
                float beat = 1 + 0.12f * sin(t * 0.3 + i);
                f.bone(cores[i]).at(x, HIGH, z).rotY(face).scale(rise * beat * (0.6f + 0.4f * left[i] / each));
                f.bone(plugs[i]).hide();
                if (t % 4 == 0) {
                    f.particle("LAVA", x * 0.95f, HIGH, z * 0.95f, 2, 0.6f);
                    f.particle("LARGE_SMOKE", x * 0.95f, HIGH + 1.4f, z * 0.95f, 2, 0.5f);
                }
                // A guardian hangs in each open seam
                f.prop("blaze" + i, "mob:blaze", x * 0.9f, HIGH + 1.6f + 0.3f * sin(t * 0.1 + i), z * 0.9f,
                        face + PI, 1.3f);
            } else {
                f.bone(cores[i]).hide();
                f.bone(plugs[i]).at(x * 0.98f, HIGH, z * 0.98f).rotY(face);
                if (t % 10 == 0) f.particle("SNOWFLAKE", x * 0.95f, HIGH, z * 0.95f, 3, 0.8f);
            }
        }
        if (volley != null && !succeeded()) {
            float[] at = volley.at(t);
            f.prop("ember", "item:fire_charge", at[0], at[1], at[2], t * 0.4f, 2f);
            f.particle("FLAME", at[0], at[1], at[2], 6, 0.3f);
            f.particle("SMOKE", at[0], at[1] + 0.2f, at[2], 3, 0.2f);
            if (volley.returning() && t % 2 == 0) f.particle("SOUL_FIRE_FLAME", at[0], at[1], at[2], 8, 0.3f);
            if (!volley.returning() && t % 5 == 0) dustRing(f, BLOOD, aimX, 0.15f, aimZ, 1.8f, 18);
        }
        for (float[] land : lands) {
            if (t == (int) land[0]) {
                burst(f, land[1], 0.5f, land[2], 3f);
                f.particle("FLAME", land[1], 0.4f, land[2], 30, 1.2f);
            }
        }
        int slot = 0;
        for (float[] fall : ash) {
            float to = fall[0] - t;
            if (to < -5 || to > 34 || slot >= rocks.length) continue;
            float high = Math.max(0.3f, to * 0.4f);
            f.bone(rocks[slot++]).at(fall[1], high, fall[2]).rotX(t * 0.3).rotZ(t * 0.2);
            if (to > 0 && t % 5 == 0) dustRing(f, 0xFF8030, fall[1], 0.15f, fall[2], 1.3f, 12);
            if (to > 0 && t % 2 == 0) f.particle("FLAME", fall[1], high + 0.5f, fall[2], 2, 0.2f);
            if (to == 0) burst(f, fall[1], 0.4f, fall[2], 1.5f);
        }
        for (int i = slot; i < rocks.length; i++) f.bone(rocks[i]).hide();
        if (t % 3 == 0) {
            for (int i = 0; i < 6; i++) {
                float a = stage.random.nextFloat() * TAU, r = stage.random.nextFloat() * 12;
                f.particle("ASH", sin(a) * r, 2 + stage.random.nextFloat() * 4, cos(a) * r, 2, 0.5f);
            }
        }
    }

    @Override
    protected Coach goal(int t, Actor me) {
        if (volley != null && !volley.returning()) return volley.coach(me, t, "Punch the ember back!");
        float out = (float) Math.hypot(me.pos.x, me.pos.z);
        return out > 4 ? Coach.run(0, 0, "Watch the seams") : Coach.go(me.pos.x, me.pos.z, "Watch the seams");
    }
}
