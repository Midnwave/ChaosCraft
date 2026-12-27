package com.blockforge.chaoscraft.modes.doom.attacks.reflex;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.doom.attacks.display.DoomParts;

import java.util.ArrayList;
import java.util.List;

import static com.blockforge.chaoscraft.modes.doom.attacks.display.DoomParts.*;

/**
 * A spark races round you laying a burning fuse. When the loop closes, everything inside it goes up.
 * Get out through the part that is not yet lit, or hop the fuse if you have left it late.
 */
class ClosingFuse extends Dart {
    private static final int BITS = 32, SPIKES = 7;

    private Bone[] fuse;
    private Bone burst, keg;
    private float[] from;
    private int[] way;
    private float[][] at;
    private boolean[] known;
    private float radius;

    @Override
    protected void build() {
        int n = count("rings");
        radius = Math.min(4.4f, stage.option("radius") * stage.size());
        from = new float[n];
        way = new int[n];
        at = new float[n][];
        known = new boolean[n];
        for (int i = 0; i < n; i++) {
            from[i] = stage.random.nextFloat() * TAU;
            way[i] = stage.random.nextBoolean() ? 1 : -1;
        }
        fuse = new Bone[BITS];
        float length = TAU * radius / BITS * 1.1f;
        for (int k = 0; k < BITS; k++) {
            fuse[k] = bone();
            fuse[k].add(block("blackstone", 0, 0.14f, radius, length, 0.24f, 0.3f));
            fuse[k].add(block("shroomlight", 0, 0.32f, radius, length * 0.4f, 0.16f, 0.16f).glow(0xFF6600));
        }
        burst = bone();
        for (int k = 0; k < SPIKES; k++) {
            double a = TAU * k / (SPIKES - 1);
            float r = k == SPIKES - 1 ? 0 : radius * 0.62f;
            burst.add(block("magma_block", sin(a) * r, 1, cos(a) * r, 0.7f, 2, 0.7f).rotY(a));
            burst.add(block("magma_block", sin(a) * r, 2.3f, cos(a) * r, 0.4f, 0.8f, 0.4f).rotY(a + PI / 4));
        }
        keg = bone();
        keg.add(block("barrel[facing=up]", 0, 0.55f, 0, 0.9f, 1.1f, 0.9f));
        keg.add(block("tnt", 0, 1.2f, 0, 0.55f, 0.35f, 0.55f));
        rail(fence(0));
    }

    private int lap() {
        return ticks(stage.option("lap-ticks"), 24);
    }

    private int start(int i) {
        return stage.warn() + i * (lap() + 8 + BITE + ticks(16, 14));
    }

    private int lit(int i) {
        return start(i) + ticks(6, 4);
    }

    private int blows(int i) {
        return lit(i) + lap() + 2;
    }

    @Override
    public int duration() {
        return blows(from.length - 1) + 24;
    }

    private float progress(int i, int t) {
        return clamp01((t - lit(i)) / (float) lap());
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        for (int i = 0; i < from.length; i++) {
            if (!known[i]) continue;
            float x = at[i][0], z = at[i][1];
            float p = progress(i, t);
            if (t >= lit(i) && t < blows(i) && p > 0.03f) {
                hits.add(new Hit.Sector(x, z, radius - 0.2f, radius + 0.2f, from[i], from[i] + way[i] * TAU * p,
                        0, LOW));
            }
            if (t >= blows(i) && t < blows(i) + BITE) hits.add(new Hit.Circle(x, z, radius, 0, 3));
        }
        return hits;
    }

    @Override
    protected void draw(int t, Frame f) {
        for (Bone bit : fuse) f.bone(bit).hide();
        Frame.State fire = f.bone(burst).hide();
        Frame.State barrel = f.bone(keg).hide();
        for (int i = 0; i < from.length; i++) {
            if (t == start(i)) {
                at[i] = headed(7, blows(i) - start(i));
                known[i] = true;
                replan();
                f.sound("item.flintandsteel.use", at[i][0], 1, at[i][1], 3f, 0.8f);
                f.notice("Get out of the loop!", 0xFF8822);
            }
            if (!known[i] || t < start(i) || t >= blows(i) + 8) continue;
            float x = at[i][0], z = at[i][1];
            float p = progress(i, t);
            if (t < blows(i)) {
                for (int k = 0; k < BITS; k++) {
                    if ((k + 0.5f) / BITS > p) break;
                    Frame.State bit = f.bone(fuse[k]);
                    bit.visible = true;
                    bit.at(x, 0, z).rotY(from[i] + way[i] * TAU * (k + 0.5f) / BITS);
                }
                double head = from[i] + way[i] * TAU * p;
                f.prop("spark", "item:fire_charge", x + sin(head) * radius, 0.55f, z + cos(head) * radius, t * 30, 1.4f);
                barrel.visible = true;
                barrel.at(x + sin(from[i]) * radius, 0, z + cos(from[i]) * radius);
                if (t % 2 == 0) f.particle("LAVA", x + sin(head) * radius, 0.4f, z + cos(head) * radius, 3, 0.1f);
                if (t % 5 == 0) f.sound("entity.tnt.primed", x, 1, z, 1f, 1 + p);
                if (t % 6 == 0) halo(f, 0xFFEE88, x, z, radius, 0.12f, 20);
            } else {
                int since = t - blows(i);
                fire.visible = true;
                fire.at(x, since < 4 ? 0 : -(since - 3) * 0.6f, z);
                if (since == 0) {
                    boom(f, "entity.generic.explode", x, z, radius * 0.5f);
                    f.particle("EXPLOSION", x, 1, z, 12, radius * 0.5f);
                    f.particle("FLAME", x, 0.8f, z, 90, radius * 0.45f);
                }
            }
        }
    }

    @Override
    public Coach coach(int t, Actor me) {
        int i = from.length - 1;
        while (i >= 0 && !(known[i] && t < blows(i) + BITE)) i--;
        if (i < 0) return Coach.NONE;
        float cx = at[i][0], cz = at[i][1];
        if (Math.hypot(me.pos.x - cx, me.pos.z - cz) > radius + 0.7f) return Coach.NONE;
        // The nearest way out that the spark will not have reached first
        float x = cx, z = cz;
        double best = 1e9;
        for (float q = 0.04f; q < 1; q += 0.04f) {
            double a = from[i] + way[i] * TAU * q;
            float px = cx + sin(a) * (radius + 1), pz = cz + cos(a) * (radius + 1);
            if (Math.hypot(px, pz) > yard() - 0.4f) continue;
            double far = Math.hypot(px - me.pos.x, pz - me.pos.z);
            boolean open = t + far / 0.26 < lit(i) + q * lap();
            double score = open ? far : far + 100 - q;
            if (score < best) {
                best = score;
                x = px;
                z = pz;
            }
        }
        return DoomParts.weave(t, me, Coach.run(x, z, "Out before it closes"), this::at, fence(t));
    }
}
