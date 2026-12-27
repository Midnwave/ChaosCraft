package com.blockforge.chaoscraft.modes.devilsdream.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

/**
 * Patches of listening dark drift across the floor. Inside one, the slightest movement is heard. Outside
 * them, skulls scream down on wherever you are.
 */
final class ListeningDark extends DreamScript {
    private static final float YARD = 9;
    private static final float[] ORBIT = {4.2f, 5.8f, 7.4f};
    private static final float[] WIDE = {2.6f, 2.5f, 2.5f};

    private final Bone[] patches = new Bone[3];
    private final Bone[] ears = new Bone[3];
    private final Bone[] shriekers = new Bone[6];
    private final Bone[] skulls = new Bone[4];
    private Bone marker;
    private final float[][] target = new float[4][];
    private final int[] thrown = new int[4];
    private final float[] angle = new float[3];
    private final float[] spin = new float[3];
    private int first, end, next, count;

    @Override
    protected void build() {
        first = stage.warn();
        end = first + Math.round(stage.option("active-ticks"));
        float pace = Math.min(1.4f, stage.speed());
        for (int i = 0; i < 3; i++) {
            angle[i] = roll(0, TAU);
            spin[i] = (i % 2 == 0 ? 1 : -1) * (i == 0 ? 0.03f : i == 1 ? 0.018f : 0.014f) * pace;
        }
        float s = Math.max(0.85f, Math.min(1.2f, stage.size()));
        for (int i = 0; i < 3; i++) {
            patches[i] = bone();
            Dream.disc(patches[i], "sculk", WIDE[i] * s, 0.08f, 0.05f, 6);
            Dream.ring(patches[i], "black_concrete", WIDE[i] * s, 24, 0.2f, 0.14f, 0.09f);
            ears[i] = bone();
            for (int k = 0; k < 6; k++) {
                double a = TAU * k / 6;
                float x = sin(a) * WIDE[i] * s * 0.7f, z = cos(a) * WIDE[i] * s * 0.7f;
                Dream.beam(ears[i], "warped_hyphae", x, 0, z, x * 1.1f, 0.9f + (k % 2) * 0.4f, z * 1.1f, 0.14f);
                Dream.box(ears[i], "sea_lantern", x * 1.1f, 1.05f + (k % 2) * 0.4f, z * 1.1f, 0.18f, 0.18f, 0.18f);
            }
        }
        for (int i = 0; i < shriekers.length; i++) {
            shriekers[i] = bone();
            Dream.box(shriekers[i], "deepslate_tiles", 0, 1.0f, 0, 0.9f, 2.0f, 0.9f);
            Dream.box(shriekers[i], "sculk_catalyst", 0, 2.25f, 0, 1.3f, 0.5f, 1.3f);
            for (int k = 0; k < 4; k++) {
                double a = PI / 4 + PI / 2 * k;
                Dream.beam(shriekers[i], "bone_block", sin(a) * 0.5f, 2.5f, cos(a) * 0.5f,
                        sin(a) * 0.25f, 3.3f, cos(a) * 0.25f, 0.18f);
            }
        }
        for (int i = 0; i < skulls.length; i++) {
            skulls[i] = bone();
            Dream.skull(skulls[i], 0, 1.0f, 0, 1.9f);
            Dream.flame(skulls[i], 1.0f, "light_blue_stained_glass", "sea_lantern");
            skulls[i].parts.subList(skulls[i].parts.size() - 2, skulls[i].parts.size())
                    .forEach(p -> p.center.add(0, 2.0f, 0));
            thrown[i] = -1000;
        }
        marker = bone();
        Dream.ring(marker, "light_blue_stained_glass", 1.7f, 20, 0.16f, 0.08f, 0.12f);
        next = Math.max(6, first - 8);
        hold(Fence.circle(0, 0, YARD));
    }

    private float[] patch(int i, int t) {
        return polar(angle[i] + spin[i] * t, ORBIT[i]);
    }

    private float radius(int i) {
        return WIDE[i] * Math.max(0.85f, Math.min(1.2f, stage.size()));
    }

    @Override
    public int duration() {
        return end + 14;
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>(5);
        if (t < end) {
            for (int i = 0; i < 3; i++) {
                float[] at = patch(i, t);
                hits.add(new Hit.Motion(at[0], at[1], radius(i)));
            }
        }
        for (int i = 0; i < skulls.length; i++) {
            int into = t - (thrown[i] + lead());
            if (target[i] != null && into >= 0 && into < 5) {
                hits.add(new Hit.Circle(target[i][0], target[i][1], 1.7f, 0, 3));
            }
        }
        return hits;
    }

    /** A skull is never dropped where the dark would be holding you still. */
    private boolean heard(float x, float z, int from, int to) {
        for (int t = from; t <= to; t += 2) {
            for (int i = 0; i < 3; i++) {
                float[] at = patch(i, t);
                if (Math.hypot(x - at[0], z - at[1]) < radius(i) + 0.5f) return true;
            }
        }
        return false;
    }

    @Override
    protected void show(int t, Frame f) {
        if (t >= next && t + lead() < end) {
            float x = stage.target.pos.x, z = stage.target.pos.z;
            if (!heard(x, z, t, t + lead() + 6)) {
                int slot = count++ % skulls.length;
                target[slot] = new float[]{x, z};
                thrown[slot] = t;
                next = t + ticks(stage.option("skull-ticks"));
                replan();
                f.sound("entity.vex.charge", x, 7, z, 3, 0.5f);
            }
        }
        float rise = smooth(t / 18f);
        for (int i = 0; i < 3; i++) {
            float[] at = patch(i, t);
            float grow = t < end ? rise : 1 - smooth((t - end) / 12f);
            put(f, patches[i], at[0], 0, at[1]).rotY(t * 0.01).scale(grow, 1, grow);
            put(f, ears[i], at[0], -1.4f * (1 - grow), at[1]).rotY(-t * 0.02).scale(1, 1 + 0.25f * sin(t * 0.2 + i), 1);
            if (t % 9 == i * 3 && t < end) f.particle("SCULK_SOUL", at[0], 0.3f, at[1], 3, radius(i) * 0.5f);
        }
        for (int i = 0; i < shriekers.length; i++) {
            float[] at = polar(TAU * i / shriekers.length, YARD + 1.6f);
            put(f, shriekers[i], at[0], -3.6f * (1 - rise), at[1]).rotY(i);
        }
        Frame.State mark = f.bone(marker);
        mark.hide();
        for (int i = 0; i < skulls.length; i++) {
            Frame.State skull = f.bone(skulls[i]);
            skull.hide();
            if (target[i] == null) continue;
            int into = t - (thrown[i] + lead());
            if (into < -lead() || into > 10) continue;
            float x = target[i][0], z = target[i][1];
            float height = into < 0 ? 10 * smooth(-into / (float) lead()) : -into * 0.12f;
            skull.visible = true;
            skull.at(x, height, z).rotY(t * 0.2);
            if (into < 0) put(f, marker, x, 0, z).visible = true;
            if (into == 0) {
                f.sound("entity.generic.explode", x, 0.5f, z, 2, 1.2f);
                f.sound("block.sculk_shrieker.shriek", x, 0.5f, z, 2, 1.4f);
                f.particle("SOUL", x, 0.6f, z, 30, 1.2f);
            }
        }
        if (t % 24 == 0) f.sound("entity.warden.heartbeat", 0, 2, 0, 3, 0.6f);
        if (t % 70 == 35) f.sound("entity.warden.listening", 0, 3, 0, 3, 0.7f);
        if (t == 4) f.notice("Inside the dark, not one step. Outside it, never linger", 0x2FD6C3);
    }

    @Override
    public int immunityTicks() {
        return 16;
    }
}
