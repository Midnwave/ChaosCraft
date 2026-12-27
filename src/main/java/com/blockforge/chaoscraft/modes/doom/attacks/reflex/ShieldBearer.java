package com.blockforge.chaoscraft.modes.doom.attacks.reflex;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.doom.attacks.display.DoomParts;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

import static com.blockforge.chaoscraft.modes.doom.attacks.display.DoomParts.*;

/**
 * A furnace maw pours a killing glare across the field. A deserting giant strides about with a tower
 * shield: stay in its shadow wherever it goes, and hop the shock when it stamps.
 */
class ShieldBearer extends Dart {
    private static final Vector3f MAW = new Vector3f(0, 3.2f, 16);

    private Bone maw, shield, bearer;
    private Bone[] boots;
    private float[][] stops;
    private int[] begin, walk;
    private boolean[] stamps;

    @Override
    protected void build() {
        int n = count("strides");
        stops = new float[n + 1][];
        begin = new int[n + 1];
        walk = new int[n];
        stamps = new boolean[n + 1];
        float side = stage.random.nextBoolean() ? 1 : -1;
        stops[0] = new float[]{side * (width() / 2 + 1.6f), 2};
        for (int i = 1; i <= n; i++) {
            float x;
            do {
                x = (stage.random.nextFloat() - 0.5f) * 10;
            } while (Math.abs(x - stops[i - 1][0]) < 2.5f);
            stops[i] = new float[]{x, 0.5f + stage.random.nextFloat() * 3};
        }
        int stomps = Math.min(count("stomps"), n);
        for (int k = 0; k < stomps; k++) stamps[1 + k * n / stomps] = true;
        begin[0] = stage.warn();
        for (int i = 0; i < n; i++) {
            float d = (float) Math.hypot(stops[i + 1][0] - stops[i][0], stops[i + 1][1] - stops[i][1]);
            walk[i] = Math.max(12, (int) Math.ceil(d / Math.min(0.2f, 0.13f * stage.speed())));
            begin[i + 1] = begin[i] + wait(i) + walk[i];
        }
        maw = bone();
        maw.add(block("polished_blackstone_bricks", 0, 3, 1.4f, 6, 6, 1.8f));
        maw.add(block("black_concrete", 0, 3.2f, 0.4f, 3.4f, 2.6f, 0.3f));
        maw.add(block("shroomlight", 0, 3.2f, 0.2f, 1.6f, 1.2f, 0.2f).glow(0xFFAA00));
        for (float x = -1.4f; x <= 1.5f; x += 0.7f) {
            maw.add(block("bone_block", x, 4.45f, 0.15f, 0.35f, 0.7f, 0.3f));
            maw.add(block("bone_block", x, 1.95f, 0.15f, 0.35f, 0.7f, 0.3f));
        }
        for (float s : new float[]{-1, 1}) {
            maw.add(block("basalt", s * 3.2f, 4.5f, 1.2f, 0.9f, 3.5f, 0.9f).rotZ(-s * 0.35));
        }
        float w = width();
        shield = bone();
        shield.add(block("iron_block", 0, 1.75f, 0, w, 3.3f, 0.3f));
        shield.add(block("netherite_block", 0, 3.5f, 0, w + 0.3f, 0.25f, 0.4f));
        shield.add(block("netherite_block", 0, 0.14f, 0, w + 0.3f, 0.25f, 0.4f));
        for (float s : new float[]{-1, 1}) {
            shield.add(block("netherite_block", s * w / 2, 1.8f, 0, 0.3f, 3.4f, 0.4f));
        }
        // The face it turns to the players behind it: straps and a grip
        shield.add(block("stripped_dark_oak_log[axis=x]", 0, 1.4f, -0.3f, w * 0.6f, 0.22f, 0.22f));
        shield.add(block("brown_wool", -w * 0.2f, 1.9f, -0.2f, 0.25f, 1.4f, 0.12f).rotZ(0.3));
        shield.add(block("gold_block", 0, 2.1f, 0.2f, 1.1f, 1.1f, 0.15f).rotZ(PI / 4));
        bearer = bone();
        bearer.add(block("deepslate_bricks", 0, 2.6f, -0.9f, 1.5f, 1.8f, 0.8f));
        bearer.add(block("iron_block", 0, 3.95f, -0.9f, 0.9f, 0.9f, 0.9f));
        bearer.add(block("black_concrete", 0, 3.95f, -1.36f, 0.65f, 0.18f, 0.04f));
        bearer.add(block("deepslate_bricks", 0.95f, 2.6f, -0.55f, 0.45f, 0.45f, 1.4f));
        boots = new Bone[2];
        for (int k = 0; k < 2; k++) {
            boots[k] = bone();
            boots[k].add(block("polished_deepslate", 0, 0.9f, 0, 0.55f, 1.7f, 0.6f));
            boots[k].add(block("netherite_block", 0, 0.14f, -0.12f, 0.65f, 0.28f, 0.9f));
        }
        rail(fence(0));
    }

    @Override
    float yard() {
        return 10;
    }

    private float width() {
        return Math.min(5.6f, stage.option("shield-width") * Math.max(0.8f, stage.size()));
    }

    /** How long it stands before stride i. */
    private int wait(int i) {
        return stamps[i] ? ticks(26, 20) : ticks(12, 8);
    }

    private int stomp(int i) {
        return begin[i] + ticks(14, 11);
    }

    private int lit() {
        return stage.warn() + ticks(34, 26);
    }

    @Override
    public int duration() {
        int n = count("strides");
        return begin[n] + wait(n) + 26;
    }

    private float[] where(int t) {
        int i = 0;
        while (i < stops.length - 1 && t >= begin[i + 1]) i++;
        if (i == stops.length - 1) return stops[i];
        float k = clamp01((t - begin[i] - wait(i)) / (float) walk[i]);
        return new float[]{lerp(stops[i][0], stops[i + 1][0], k), lerp(stops[i][1], stops[i + 1][1], k)};
    }

    private float shock(int i, int t) {
        float r = 0.3f + (t - stomp(i)) * 0.35f * stage.speed();
        return t < stomp(i) || r > 9 ? -1 : r;
    }

    private List<Hit> shocks(int t) {
        List<Hit> hits = new ArrayList<>();
        for (int i = 0; i < stamps.length; i++) {
            float r = stamps[i] ? shock(i, t) : -1;
            if (r >= 0) hits.add(new Hit.Ring(stops[i][0], stops[i][1], r, 0.5f, 0, LOW));
        }
        return hits;
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = shocks(t);
        if (t >= lit()) hits.add(new Hit.Gaze(MAW, 0, 0, 24));
        return hits;
    }

    @Override
    public boolean givesCover(Bone bone) {
        return bone == shield;
    }

    @Override
    protected int warningColour() {
        return 0xFFAA22;
    }

    @Override
    protected void draw(int t, Frame f) {
        float rise = smooth(t / 24f);
        float[] p = where(t), before = where(t - 1);
        boolean moving = Math.hypot(p[0] - before[0], p[1] - before[1]) > 0.01;
        f.bone(maw).at(0, -8 * (1 - rise), MAW.z);
        double yaw = angle(MAW.x - p[0], MAW.z - p[1]);
        float sink = -5 * (1 - rise);
        f.bone(shield).at(p[0], sink, p[1]).rotY(yaw);
        f.bone(bearer).at(p[0], sink + (moving ? 0.12f * Math.abs(sin(t * 0.4)) : 0), p[1]).rotY(yaw);
        for (int k = 0; k < 2; k++) {
            float s = k == 0 ? -1 : 1;
            float lift = moving ? Math.max(0, s * sin(t * 0.4)) * 0.6f : 0;
            for (int i = 0; i < stamps.length; i++) {
                if (k == 0 && stamps[i] && t >= stomp(i) - 10 && t < stomp(i)) lift = 1.3f * (stomp(i) - t) / 10f;
            }
            f.bone(boots[k]).at(p[0] + cos(yaw) * s * 0.55f - sin(yaw) * 0.9f, sink + lift,
                    p[1] - sin(yaw) * s * 0.55f - cos(yaw) * 0.9f).rotY(yaw);
        }
        if (moving && t % 8 == 0) f.sound("entity.iron_golem.step", p[0], 0, p[1], 3f, 0.5f);
        if (t >= lit() && t % 3 == 0) {
            // The glare streams from the maw and splashes on the shield
            for (float d = 0.1f; d < 1; d += 0.09f) {
                for (float s = -1; s <= 1; s++) {
                    f.particle("FLAME", lerp(MAW.x, p[0] + s * width() * 0.4f, d), lerp(MAW.y, 1.7f + s * 0.6f, d),
                            lerp(MAW.z, p[1] + 0.3f, d), 1, 0.1f);
                }
            }
            for (float s = -1; s <= 1; s += 2) {
                for (float d = 1; d < 9; d += 1.2f) {
                    float edge = p[0] + s * width() / 2;
                    f.dust(0xFFCC33, edge + (edge - MAW.x) / (MAW.z - p[1]) * d, 0.12f, p[1] - d, 1, 0.1f, 1.2f);
                }
            }
        }
        if (t == lit() - 24) {
            f.sound("entity.warden.sonic_charge", 0, 3, 8, 4f, 0.6f);
            f.notice("Get behind the shield!", 0xFFAA22);
        }
        if (t == lit()) f.sound("block.beacon.activate", 0, 3, 8, 4f, 0.5f);
        for (int i = 0; i < stamps.length; i++) {
            if (!stamps[i]) continue;
            if (t == stomp(i) - 10) f.notice("It stamps - jump!", 0xFF6633);
            if (t == stomp(i)) boom(f, "item.mace.smash_ground_heavy", stops[i][0], stops[i][1], 1);
            float r = shock(i, t);
            if (r >= 0 && t % 2 == 0) {
                halo(f, 0xFF6633, stops[i][0], stops[i][1], r, 0.25f, Math.min(40, Math.max(10, Math.round(r * 5))));
            }
        }
    }

    @Override
    public Coach coach(int t, Actor me) {
        float[] p = where(t + 3);
        float dx = p[0] - MAW.x, dz = p[1] - MAW.z;
        float d = (float) Math.hypot(dx, dz);
        Coach go = Coach.run(p[0] + dx / d * 1.6f, p[1] + dz / d * 1.6f, "Stay behind the shield");
        return DoomParts.weave(t, me, go, this::shocks, fence(t));
    }
}
