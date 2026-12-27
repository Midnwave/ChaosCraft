package com.blockforge.chaoscraft.modes.bluemoon.attacks.display;

import com.blockforge.chaoscraft.api.rig.*;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

import static com.blockforge.chaoscraft.modes.bluemoon.attacks.display.MoonKit.*;

/**
 * A jellyfish from the space between stars drifts after you. Its arms stab down where you are and where
 * you are heading, leaving stinging pools, and now and then the whole bell drops. Never stop, never
 * double back.
 */
final class VoidMedusa extends ZoneScript {
    private static final int ARMS = 8, LINKS = 5;
    private static final float BELL = 6.5f, POOL = 1.35f;
    private static final int WARN = 20, POOL_TICKS = 30;

    private static final class Lash {
        int strike, arm;
        float x, z;
        boolean set;
    }

    private static final class Drop {
        int strike;
        float x, z;
        boolean set;
    }

    private final List<Lash> lashes = new ArrayList<>();
    private final List<Drop> drops = new ArrayList<>();
    private Bone bell, core;
    private final Bone[][] arms = new Bone[ARMS][LINKS];
    private final Bone[] pools = new Bone[6];
    private final Vector3f drift = new Vector3f(0, 0, 7);
    private int end;

    @Override
    protected void build() {
        int count = Math.round(stage.option("lashes"));
        int gap = Math.max(9, Math.round(stage.option("lash-gap-ticks") / stage.speed()));
        int at = stage.warn() + 6;
        for (int i = 0; i < count; i++) {
            Lash lash = new Lash();
            lash.strike = at;
            lash.arm = (i * 3) % ARMS;
            lashes.add(lash);
            at += gap;
            if (i % 8 == 7) {
                Drop drop = new Drop();
                drop.strike = at + 30;
                drops.add(drop);
                at += 52;
            }
        }
        end = at + POOL_TICKS;
        float s = stage.size();
        bell = bone();
        // A dome: stacked rings closing to a cap, with a frill round the mouth
        float[][] layers = {{3f, 0}, {2.8f, 0.6f}, {2.35f, 1.15f}, {1.7f, 1.6f}, {0.95f, 1.9f}};
        String[] skin = {"magenta_stained_glass", "purple_stained_glass", "purple_stained_glass", "blue_stained_glass",
                "blue_stained_glass"};
        for (int i = 0; i < layers.length; i++) {
            ring(bell, skin[i], layers[i][0] * s, Math.max(10, Math.round(layers[i][0] * 8)), 0.7f, 0.6f, layers[i][1] * s);
        }
        ghosts(bell, Shapes.disc("blue_stained_glass", 0.8f * s, 0.3f, 2.1f * s, 3));
        ring(bell, "pearlescent_froglight", 3.05f * s, 16, 0.25f, 0.2f, -0.35f);
        core = bone();
        orb(core, "sea_lantern", 0.7f, 0, 0, 0);
        orb(core, "magenta_stained_glass", 1.1f, 0, 0, 0);
        for (int a = 0; a < ARMS; a++) {
            for (int k = 0; k < LINKS; k++) {
                arms[a][k] = link(bone(), k == LINKS - 1 ? "amethyst_block" : k % 2 == 0 ? "purple_stained_glass"
                        : "magenta_stained_glass", 0.5f - k * 0.06f);
            }
        }
        for (int i = 0; i < pools.length; i++) {
            pools[i] = bone();
            ghosts(pools[i], Shapes.disc("purple_stained_glass", POOL, 0.06f, 0.06f, 3));
            ring(pools[i], "crying_obsidian", POOL * 0.95f, 12, 0.18f, 0.1f, 0.08f);
        }
        rail(fence(0));
    }

    @Override
    public Fence fence(int t) {
        return Fence.circle(0, 0, 10);
    }

    @Override
    public int duration() {
        return end + 20;
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        for (Lash lash : lashes) {
            if (!lash.set) continue;
            if (t >= lash.strike && t < lash.strike + 3) hits.add(new Hit.Circle(lash.x, lash.z, POOL + 0.25f, 0, 3));
            else if (t >= lash.strike + 3 && t < lash.strike + POOL_TICKS) {
                hits.add(new Hit.Circle(lash.x, lash.z, POOL, 0, 0.95f));
            }
        }
        for (Drop drop : drops) {
            if (drop.set && t >= drop.strike && t < drop.strike + 4) hits.add(new Hit.Circle(drop.x, drop.z, 4.2f, 0, 4));
        }
        return hits;
    }

    private void commit(int t) {
        for (int i = 0; i < lashes.size(); i++) {
            Lash lash = lashes.get(i);
            if (t != lash.strike - WARN) continue;
            // Every other arm aims ahead of you
            float lead = i % 2 == 0 ? 0 : WARN * 0.6f;
            float x = stage.target.pos.x + stage.target.velocity.x * lead;
            float z = stage.target.pos.z + stage.target.velocity.z * lead;
            float far = (float) Math.hypot(x, z);
            if (far > 9.8f) {
                x *= 9.8f / far;
                z *= 9.8f / far;
            }
            lash.x = x;
            lash.z = z;
            lash.set = true;
            replan();
        }
        for (Drop drop : drops) {
            if (t != drop.strike - 32) continue;
            drop.x = stage.target.pos.x;
            drop.z = stage.target.pos.z;
            drop.set = true;
            replan();
        }
    }

    @Override
    protected void show(int t, Frame f) {
        commit(t);
        float rise = smooth(t / 24f);
        Drop falling = null;
        for (Drop drop : drops) {
            if (drop.set && t >= drop.strike - 32 && t < drop.strike + 14) falling = drop;
        }
        float wantX = stage.target.pos.x, wantZ = stage.target.pos.z + 3, height = BELL;
        if (falling != null) {
            wantX = falling.x;
            wantZ = falling.z;
        }
        float pace = falling != null ? 0.45f : 0.09f;
        float dx = wantX - drift.x, dz = wantZ - drift.z, left = (float) Math.hypot(dx, dz);
        if (left > 0.01f) {
            float step = Math.min(pace, left) / left;
            drift.add(dx * step, 0, dz * step);
        }
        if (falling != null) {
            int since = t - falling.strike;
            height = since < -8 ? BELL + 2 * smooth((since + 32) / 24f)
                    : since < 0 ? lerp(BELL + 2, 0.2f, smooth((since + 8) / 8f)) : lerp(0.2f, BELL, smooth(since / 14f));
            if (since == -30) f.sound("entity.breeze.whirl", falling.x, 4, falling.z, 5f, 0.5f);
            if (since == 0) {
                burst(f, falling.x, 0.5f, falling.z, 4f);
                f.particle("SQUID_INK", falling.x, 0.5f, falling.z, 60, 2f);
            }
            if (since < 0 && t % 4 == 0) dustRing(f, BLOOD, falling.x, 0.2f, falling.z, 4.2f, 34);
        }
        float pulse = 1 + 0.09f * sin(t * 0.22);
        float hy = height + 8 * (1 - rise) + 0.25f * sin(t * 0.08);
        f.bone(bell).at(drift.x, hy, drift.z).rotY(t * 0.012).scale(pulse, 2 - pulse, pulse);
        f.bone(core).at(drift.x, hy + 0.5f, drift.z).rotY(-t * 0.05).scale(1 + 0.15f * sin(t * 0.3));
        for (int a = 0; a < ARMS; a++) {
            float angle = TAU * a / ARMS + t * 0.012f;
            float rootX = drift.x + sin(angle) * 2.3f, rootZ = drift.z + cos(angle) * 2.3f;
            float tipX = drift.x + sin(angle) * 3f + 0.4f * sin(t * 0.1 + a);
            float tipZ = drift.z + cos(angle) * 3f + 0.4f * cos(t * 0.13 + a);
            float tipY = Math.max(0.3f, hy - 4.5f + 0.5f * sin(t * 0.11 + a * 2));
            for (Lash lash : lashes) {
                if (!lash.set || lash.arm != a) continue;
                int since = t - lash.strike;
                if (since < -WARN || since >= 12) continue;
                float out = since < 0 ? smooth((since + WARN) / (float) WARN) : 1 - smooth((since - 3) / 9f);
                float up = since < -6 ? 3.5f * out : since < 0 ? lerp(3.5f, 0.2f, (since + 6) / 6f) : 0.2f;
                tipX = lerp(tipX, lash.x, out);
                tipZ = lerp(tipZ, lash.z, out);
                tipY = since < -6 ? lerp(tipY, up, out) : lerp(tipY, up, since < 0 ? 1 : out);
            }
            float px = rootX, py = hy - 0.2f, pz = rootZ;
            for (int k = 0; k < LINKS; k++) {
                float u = (k + 1f) / LINKS;
                float wave = 0.45f * sin(t * 0.2 + a + k * 1.4) * sin(u * PI);
                float x = lerp(rootX, tipX, u) + wave, y = lerp(hy - 0.2f, tipY, u) + sin(u * PI) * 0.8f;
                float z = lerp(rootZ, tipZ, u) - wave;
                stretch(f.bone(arms[a][k]), px, py, pz, x, Math.max(0.15f, y), z);
                px = x;
                py = Math.max(0.15f, y);
                pz = z;
            }
        }
        int slot = 0;
        for (int i = lashes.size() - 1; i >= 0; i--) {
            Lash lash = lashes.get(i);
            if (!lash.set) continue;
            int since = t - lash.strike;
            if (since == 0) {
                f.sound("entity.player.splash", lash.x, 0.5f, lash.z, 3f, 1.4f);
                f.particle("SQUID_INK", lash.x, 0.3f, lash.z, 14, 0.6f);
            }
            if (since < 0 && since >= -WARN && t % 4 == 0) dustRing(f, VIOLET, lash.x, 0.2f, lash.z, POOL + 0.25f, 16);
            if (since >= 0 && since < POOL_TICKS && slot < pools.length) {
                f.bone(pools[slot]).at(lash.x, 0, lash.z).rotY(since * 0.1).scale(1 - 0.3f * smooth((since - 22) / 8f), 1,
                        1 - 0.3f * smooth((since - 22) / 8f));
                slot++;
                if (since % 6 == 0) f.particle("WITCH", lash.x, 0.4f, lash.z, 5, 0.8f);
            }
        }
        for (int i = slot; i < pools.length; i++) f.bone(pools[i]).hide();
        if (t == 2) f.sound("entity.warden.heartbeat", 0, 6, 7, 5f, 0.5f);
        if (t % 30 == 0) f.sound("block.conduit.ambient", drift.x, hy, drift.z, 4f, 0.6f);
    }

    @Override
    protected int warningColour() {
        return VIOLET;
    }
}
