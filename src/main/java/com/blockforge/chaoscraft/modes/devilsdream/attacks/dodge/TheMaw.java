package com.blockforge.chaoscraft.modes.devilsdream.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

/**
 * You are standing in a mouth. The upper jaw hangs over you with one gap in its teeth, and only under
 * that gap do you survive the bite. Between bites the tongue lashes round the floor: jump it.
 */
final class TheMaw extends DreamScript {
    private static final float MOUTH = 5.5f;

    private final List<Bone> teeth = new ArrayList<>();
    private final List<float[]> roots = new ArrayList<>();
    private Bone gums, tongue, throat, marker;
    private int bites, first, period;
    private float[][] cavities;
    private float tongueFrom;

    @Override
    protected int lead() {
        return Math.max(34, super.lead());
    }

    @Override
    protected void build() {
        bites = Math.round(stage.option("bites"));
        first = stage.warn();
        period = lead() + ticks(48) + rest();
        cavities = new float[bites][];
        float[] last = {0, 0};
        for (int i = 0; i < bites; i++) {
            float[] spot = last;
            for (int tries = 0; tries < 60; tries++) {
                spot = polar(roll(0, TAU), roll(2.2f, 3.8f));
                if (Math.hypot(spot[0] - last[0], spot[1] - last[1]) > 3.2) break;
            }
            cavities[i] = last = spot;
        }
        tongueFrom = roll(0, TAU);

        for (float x = -5.4f; x <= 5.5f; x += 1.35f) {
            for (float z = -5.4f; z <= 5.5f; z += 1.35f) {
                if (Math.hypot(x, z) > MOUTH + 0.2f) continue;
                Bone tooth = bone();
                Dream.box(tooth, "bone_block", 0, 1.3f, 0, 0.85f, 0.9f, 0.85f);
                Dream.box(tooth, "bone_block", 0, 0.55f, 0, 0.5f, 0.7f, 0.5f);
                Dream.box(tooth, "smooth_quartz", 0, 0.12f, 0, 0.22f, 0.3f, 0.22f);
                Dream.box(tooth, "nether_wart_block", 0, 2.0f, 0, 1.36f, 0.55f, 1.36f);
                teeth.add(tooth);
                roots.add(new float[]{x, z});
            }
        }
        gums = bone();
        Dream.ring(gums, "red_nether_bricks", MOUTH + 1.0f, 34, 1.1f, 0.6f, 0.3f);
        for (int i = 0; i < 26; i++) {
            double a = TAU * i / 26;
            float x = sin(a) * (MOUTH + 0.9f), z = cos(a) * (MOUTH + 0.9f);
            gums.add(Dream.part("bone_block", x, 1.1f + (i % 2) * 0.25f, z, 0.6f, 1.0f, 0.45f).rotY(a));
        }
        tongue = bone();
        for (int i = 0; i < 6; i++) {
            float z = 0.5f + i * 0.95f;
            float wide = i == 5 ? 0.6f : 0.45f;
            Dream.box(tongue, i % 2 == 0 ? "pink_concrete" : "pink_terracotta", 0, 0.28f, z, wide, 0.3f, 0.97f);
        }
        throat = bone();
        Dream.disc(throat, "black_concrete", 1.1f, 0.08f, 0.03f, 5);
        Dream.ring(throat, "crimson_hyphae", 1.25f, 16, 0.4f, 0.2f, 0.1f);
        marker = bone();
        Dream.ring(marker, "lime_stained_glass", 1.2f * stage.size(), 18, 0.14f, 0.08f, 0.08f);
        hold(Fence.circle(0, 0, MOUTH));
    }

    private int biteAt(int i) {
        return first + lead() / 2 + i * period;
    }

    private float cavityRadius() {
        return 1.35f * Math.max(0.9f, Math.min(1.3f, stage.size())) + 0.2f;
    }

    private int lashTicks() {
        return ticks(32);
    }

    /** The tongue's angle during the lash after a bite, or NaN. */
    private float lash(int t) {
        for (int i = 0; i < bites; i++) {
            int into = t - (biteAt(i) + 12);
            if (into >= 0 && into <= lashTicks()) {
                return tongueFrom + i * 2 + (i % 2 == 0 ? 1 : -1) * TAU * into / lashTicks();
            }
        }
        return Float.NaN;
    }

    @Override
    public int duration() {
        return biteAt(bites - 1) + lashTicks() + 30;
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>(2);
        for (int i = 0; i < bites; i++) {
            int into = t - biteAt(i);
            if (into >= 0 && into < 4) hits.add(Hit.outside(cavities[i][0], cavities[i][1], cavityRadius(), 0, 3));
        }
        float a = lash(t);
        if (!Float.isNaN(a)) {
            hits.add(new Hit.Lane(sin(a) * 1.2f, cos(a) * 1.2f, sin(a) * MOUTH, cos(a) * MOUTH, 0.5f, 0, 0.55f));
        }
        return hits;
    }

    @Override
    protected void show(int t, Frame f) {
        float rise = smooth(t / 18f);
        int next = 0;
        while (next < bites - 1 && t >= biteAt(next) + 14) next++;
        float[] gap = cavities[next];
        // Height of the upper jaw: hanging, shuddering, snapping shut, lifting
        int to = biteAt(next) - t;
        float height;
        if (to > 8) height = 6.5f;
        else if (to > 0) height = 6.5f + 0.4f * smooth((8 - to) / 4f) - 6.9f * smooth((4 - to) / 4f);
        else if (to > -6) height = 0;
        else height = 6.5f * smooth((-to - 6) / 8f);
        height += 6 * (1 - rise);
        float shudder = to > 0 && to < 14 ? sin(t * 2.6) * 0.07f : 0;
        for (int i = 0; i < teeth.size(); i++) {
            float[] root = roots.get(i);
            Frame.State tooth = put(f, teeth.get(i), root[0] + shudder, height, root[1]);
            if (Math.hypot(root[0] - gap[0], root[1] - gap[1]) < cavityRadius() + 0.45f) tooth.hide();
            if (t >= biteAt(bites - 1) + 30) tooth.hide();
        }
        put(f, gums, 0, -2 * (1 - rise), 0);
        put(f, throat, 0, -0.4f * (1 - rise), 0).rotY(t * 0.04);
        Frame.State mark = put(f, marker, gap[0], 0, gap[1]);
        if (to <= 0 || to > lead()) mark.hide();
        float a = lash(t);
        if (Float.isNaN(a)) {
            put(f, tongue, 0, -0.1f, 0).rotY(tongueFrom + sin(t * 0.05)).scale(1, 1, 0.3f);
        } else {
            put(f, tongue, 0, 0, 0).rotY(a);
            if (t % 3 == 0) f.particle("SPIT", sin(a) * 4, 0.4f, cos(a) * 4, 5, 0.4f);
        }
        for (int i = 0; i < bites; i++) {
            if (t == biteAt(i) - lead()) {
                f.sound("entity.ravager.ambient", 0, 6, 0, 3, 0.4f);
                f.notice("Get under the gap in its teeth", 0x7CFC00);
            }
            if (t == biteAt(i)) {
                f.sound("entity.ravager.attack", 0, 1, 0, 3, 0.5f);
                f.sound("block.anvil.land", 0, 0, 0, 2, 0.5f);
                f.particle("CLOUD", 0, 0.3f, 0, 60, 3.5f);
            }
            if (t == biteAt(i) + 12) f.sound("entity.hoglin.attack", 0, 1, 0, 3, 0.6f);
        }
        if (t % 50 == 0) f.sound("entity.warden.heartbeat", 0, 0, 0, 2, 0.6f);
    }

    @Override
    public int immunityTicks() {
        return 14;
    }
}
