package com.blockforge.chaoscraft.modes.doom.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.doom.attacks.display.DoomParts;

import java.util.ArrayList;
import java.util.List;

/**
 * The arena drain opens: spiral arms of churning magma wheel around it. Walk round with the gap
 * between two arms, not too close and not too far, and watch for the moments they swing back.
 * The drain also spits globs at you, so hanging back at the edge is no way out.
 */
public class Maelstrom extends DoomZones {
    private static final float CZ = 4.5f;
    private static final float CORE = 2.2f;
    private static final float REACH = 11.5f;
    private int pieces;
    private static final float CURL = 0.2f;

    private Bone[] arms;
    private Bone core, maw, spout;
    private float[] angles;
    private float spin;
    private int[] reversals;
    /** Globs spat so far: {x, z} of where each lands. */
    private final float[][] sprays = new float[24][];
    private static final int FLIGHT = 30;

    @Override
    protected void build() {
        arms = new Bone[Math.round(stage.option("arms"))];
        spin = (float) (stage.random.nextDouble() * Kit.TAU);
        // Three arms are drawn in fewer, longer pieces, to keep their floor outlines cheap
        pieces = arms.length > 2 ? 6 : 9;
        int length = duration() + 2;
        reversals = new int[Math.round(stage.option("reversals"))];
        for (int i = 0; i < reversals.length; i++) {
            int slice = (length - stage.warn() - 60) / (reversals.length + 1);
            reversals[i] = stage.warn() + 40 + slice * (i + 1) + stage.random.nextInt(21) - 10;
        }
        angles = new float[length];
        float way = stage.random.nextBoolean() ? 1 : -1;
        float rate = Math.min(0.036f, 0.027f * stage.speed());
        float a = 0;
        for (int t = 0; t < length; t++) {
            float now = way;
            boolean held = false;
            for (int at : reversals) {
                if (t >= at) now = -now;
                if (t >= at - 6 && t < at + 6) held = true;
            }
            if (t >= stage.warn() && !held) a += now * rate;
            angles[t] = a;
        }

        for (int k = 0; k < arms.length; k++) {
            arms[k] = bone();
            float x = sin(0) * CORE, z = CORE;
            for (int i = 0; i < pieces; i++) {
                float[] from = point(i), to = point(i + 1);
                float dx = to[0] - from[0], dz = to[1] - from[1];
                float len = (float) Math.hypot(dx, dz);
                double heading = Math.atan2(dx, dz);
                float mx = (from[0] + to[0]) / 2, mz = (from[1] + to[1]) / 2;
                arms[k].add(Kit.block("magma_block", mx, 0.2f + (i % 2) * 0.05f, mz, 1.0f * stage.size(), 0.4f, len).rotY(heading));
                arms[k].add(Kit.block("orange_stained_glass", mx, 0.75f, mz, 0.55f, 0.8f, len * 0.8f).rotY(heading));
                if (i % 2 == 0) {
                    arms[k].add(Kit.block("blackstone", from[0], 0.8f, from[1], 0.7f, 0.7f, 0.7f).rotY(i).rotX(i));
                }
            }
        }
        core = bone();
        for (int ring = 0; ring < 3; ring++) {
            float r = CORE - ring * 0.6f;
            for (int i = 0; i < 10; i++) {
                double at = Kit.TAU * (i + ring * 0.5) / 10;
                core.add(Kit.block(ring == 0 ? "blackstone" : ring == 1 ? "magma_block" : "shroomlight",
                        sin(at) * r, 0.45f - ring * 0.12f, cos(at) * r, r * 0.62f, 0.6f - ring * 0.14f, 0.5f).rotY(at));
            }
        }
        maw = bone();
        maw.add(Kit.block("black_concrete", 0, 0.1f, 0, 1.6f, 0.15f, 1.6f));
        maw.add(Kit.block("black_concrete", 0, 0.11f, 0, 1.6f, 0.15f, 1.6f).rotY(Math.PI / 4));
        spout = bone();
        for (int i = 0; i < 4; i++) {
            spout.add(Kit.block(i % 2 == 0 ? "orange_stained_glass" : "red_stained_glass", 0, 0.8f + i * 1.3f, 0,
                    1.1f - i * 0.2f, 1.3f, 1.1f - i * 0.2f).rotY(i * 0.7));
        }
        rail(fence(0));
    }

    private float[] point(int i) {
        float r = CORE + i * (REACH - CORE) / pieces;
        float a = (r - CORE) * CURL;
        return new float[]{sin(a) * r, cos(a) * r};
    }

    @Override
    public Fence fence(int t) {
        return Fence.circle(0, CZ, 11.5f);
    }

    @Override
    public int duration() {
        return stage.warn() + Math.round(stage.option("active-ticks"));
    }

    private float turned(int t) {
        return spin + angles[Math.max(0, Math.min(angles.length - 1, t))];
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        hits.add(new Hit.Circle(0, CZ, CORE, 0, 3));
        for (int k = 0; k < arms.length; k++) {
            float a = turned(t) + Kit.TAU * k / arms.length;
            float s = sin(a), c = cos(a);
            for (int i = 0; i < pieces; i++) {
                float[] from = point(i), to = point(i + 1);
                hits.add(new Hit.Lane(from[0] * c + from[1] * s, CZ - from[0] * s + from[1] * c,
                        to[0] * c + to[1] * s, CZ - to[0] * s + to[1] * c, 0.95f * stage.size(), 0, 2.5f));
            }
        }
        for (int i = 0; i < sprays.length; i++) {
            if (sprays[i] != null && t >= land(i) && t < land(i) + 3) hits.add(glob(i));
        }
        return hits;
    }

    private int land(int i) {
        return stage.warn() + 20 + i * ticks(46) + FLIGHT;
    }

    private Hit glob(int i) {
        return new Hit.Circle(sprays[i][0], sprays[i][1], 1.4f * stage.size(), 0, 2.5f);
    }

    /** Spits, flies and bursts. */
    private void spit(int t, Frame f) {
        for (int i = 0; i < sprays.length && land(i) < duration() - 4; i++) {
            int since = t - land(i) + FLIGHT;
            if (since == 0) {
                sprays[i] = new float[]{stage.target.pos.x, stage.target.pos.z};
                replan();
                sound(f, "entity.magma_cube.squish", 0, CZ, 4f, 0.6f);
            }
            if (sprays[i] == null || since < 0 || since > FLIGHT + 2) continue;
            float u = Math.min(1, since / (float) FLIGHT);
            float x = sprays[i][0] * u, z = CZ + (sprays[i][1] - CZ) * u, y = 0.8f + 26 * u * (1 - u);
            if (since < FLIGHT) {
                f.prop("glob" + i % 4, "item:magma_block", x, y + ground, z, t * 0.3f, 2.2f);
                burst(f, "FLAME", x, y, z, 4, 0.3f);
                if (since % 4 == 0) f.warn(glob(i), 0xFFDD22);
            }
            if (since == FLIGHT) {
                sound(f, "entity.generic.explode", x, z, 2.5f, 1.1f);
                burst(f, "EXPLOSION", x, 0.6f, z, 4, 0.8f);
                burst(f, "LAVA", x, 0.4f, z, 14, 1f);
            }
        }
    }

    @Override
    protected int warningColour() {
        return 0xFF6600;
    }

    @Override
    protected void draw(int t, Frame f) {
        float grow = smooth(t / (stage.warn() * 0.8f));
        float sunk = -1.2f * (1 - grow);
        for (int k = 0; k < arms.length; k++) {
            put(f, arms[k], 0, sunk, CZ).rotY(turned(t) + Kit.TAU * k / arms.length);
        }
        put(f, core, 0, sunk, CZ).rotY(turned(t) * 2);
        put(f, maw, 0, 0, CZ).rotY(t * 0.15).scale(grow);
        Frame.State up = put(f, spout, 0, 0, CZ).rotY(t * 0.3).scale(1, grow * (1 + sin(t * 0.2) * 0.25f), 1);
        if (grow <= 0.05f) up.hide();
        if (t % 2 == 0) {
            burst(f, "LAVA", 0, 0.6f, CZ, 4, 1.2f);
            burst(f, "LARGE_SMOKE", 0, 4.5f, CZ, 3, 0.6f);
        }
        if (t % 4 == 0 && t >= stage.warn()) {
            for (int k = 0; k < arms.length; k++) {
                float a = turned(t) + Kit.TAU * k / arms.length;
                float[] p = point(2 + (t / 4) % (pieces - 2));
                burst(f, "FLAME", p[0] * cos(a) + p[1] * sin(a), 0.8f, CZ - p[0] * sin(a) + p[1] * cos(a), 6, 0.4f);
            }
        }
        for (int at : reversals) {
            if (t == at - 24) {
                f.notice("It swings back!", 0xFFAA33);
                sound(f, "block.beacon.deactivate", 0, CZ, 4f, 0.6f);
            }
            if (t == at + 6) sound(f, "block.piston.extend", 0, CZ, 4f, 0.5f);
        }
        spit(t, f);
        if (t == 0) {
            f.notice("Walk round with the gap!", 0xFF8833);
            sound(f, "entity.warden.roar", 0, CZ, 3f, 0.6f);
        }
        if (t % 16 == 0) sound(f, "block.lava.ambient", 0, CZ, 4f, 0.6f);
        if (t % 11 == 0) sound(f, "entity.breeze.whirl", 0, CZ, 3f, 0.6f);
    }

    @Override
    public Coach coach(int t, Actor me) {
        // Stay midway between two arms, close enough in that they turn slower than you walk
        float r = 6;
        float middle = turned(t + 4) + (r - CORE) * CURL + Kit.PI / arms.length;
        float step = Kit.TAU / arms.length;
        float a = middle + step * Math.round(wrap(Kit.angle(me.pos.x, me.pos.z - CZ) - middle) / step);
        Coach go = Coach.run(sin(a) * r, CZ + cos(a) * r, "Stay in the gap");
        return DoomParts.weave(t, me, go, this::at, fence(t));
    }

    @Override
    public int immunityTicks() {
        return 18;
    }
}
