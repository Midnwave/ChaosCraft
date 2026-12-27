package com.blockforge.chaoscraft.modes.freezingice.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

import static com.blockforge.chaoscraft.modes.freezingice.attacks.dodge.FrostKit.*;

/**
 * A ghost icebreaker ploughs through the pack ice, turns round and comes again. Get out of its course,
 * then weave between the slabs its bow flings out to both sides, and hop the wake.
 */
public class Icebreaker extends ZoneScript {
    private static final float YARD = 11, RUN = 20, BEAM = 3.6f;

    private float[] ways, sides;
    private float[][] through;
    private int[] sails;
    private Bone hull, sail, wake, rim;
    private final Bone[] slabs = new Bone[8];

    @Override
    protected void build() {
        int passes = Math.round(stage.option("passes"));
        ways = new float[passes];
        sides = new float[passes];
        through = new float[passes][];
        sails = new int[passes];
        float way = (float) (stage.random.nextDouble() * Math.PI * 2);
        for (int i = 0; i < passes; i++) {
            ways[i] = way;
            way = wrap(way + (stage.random.nextBoolean() ? 1.9f : -1.9f) + stage.random.nextFloat() * 0.6f);
        }

        // Built with the bow toward +z
        hull = bone();
        box(hull, "dark_oak_planks", 0, 1.1f, -1.2f, BEAM - 0.4f, 1.8f, 5.4f);
        box(hull, "spruce_planks", 0, 2.1f, -1.2f, BEAM, 0.25f, 5.6f);
        for (int side = -1; side <= 1; side += 2) {
            box(hull, "dark_oak_planks", side * 0.75f, 1.1f, 2.1f, 0.5f, 1.8f, 2.4f).rotY(-side * 0.62);
            box(hull, "iron_block", side * 0.75f, 0.45f, 2.15f, 0.56f, 0.5f, 2.45f).rotY(-side * 0.62);
            box(hull, "iron_block", side * (BEAM / 2 - 0.2f), 0.45f, -1.2f, 0.12f, 0.5f, 5.4f);
            for (int k = 0; k < 4; k++) {
                box(hull, "sea_lantern", side * (BEAM / 2 - 0.18f), 1.5f, -3 + k * 1.3f, 0.1f, 0.35f, 0.35f).glow(0x66FFFF);
                icicle(hull, side * (BEAM / 2), 2, -3.5f + k * 1.5f, 0.8f, 0.2f);
            }
        }
        beam(hull, "iron_block", 0, 0.2f, 3.5f, 0, 2.6f, 2.6f, 0.45f);
        box(hull, "spruce_planks", 0, 2.9f, -2.8f, 2.2f, 1.4f, 1.6f);
        box(hull, "snow_block", 0, 3.7f, -2.8f, 2.4f, 0.2f, 1.8f);
        sail = bone();
        for (int m = 0; m < 2; m++) {
            float mz = 0.9f - m * 2.2f;
            box(sail, "spruce_log", 0, 4.4f, mz, 0.3f, 4.6f, 0.3f);
            for (int row = 0; row < 3; row++) {
                box(sail, "white_wool", 0, 3.6f + row * 0.85f, mz + 0.2f, 3.0f - row * 0.55f, 0.7f, 0.1f)
                        .rotZ((row - 1) * 0.06);
            }
        }
        for (int i = 0; i < slabs.length; i++) {
            slabs[i] = bone();
            box(slabs[i], "packed_ice", 0, 0.45f, 0, 1.5f, 0.9f, 0.5f);
            box(slabs[i], "blue_ice", 0.2f, 0.85f, 0.05f, 0.8f, 0.5f, 0.45f).rotZ(0.4);
            box(slabs[i], "snow_block", -0.35f, 0.95f, 0, 0.5f, 0.2f, 0.55f);
        }
        wake = bone();
        for (int side = -1; side <= 1; side += 2) {
            for (int k = 0; k < 9; k++) {
                orb(wake, "snow_block", side * (1.2f + k * 0.75f), 0.1f, -k * 0.75f, 0.32f);
            }
        }
        rim = bone();
        FrostKit.rim(rim, YARD + 0.4f);
    }

    private float speed() {
        return 0.5f * clamp(stage.speed(), 0.7f, 1.35f);
    }

    private int period() {
        return lead() + (int) (RUN * 2 / speed()) + 6;
    }

    private int lockAt(int i) {
        return stage.warn() + i * period();
    }

    @Override
    public int duration() {
        return lockAt(ways.length) + 8;
    }

    @Override
    public Fence fence(int t) {
        return Fence.circle(0, 0, YARD);
    }

    /** Distance of the ship along its course: -RUN at the start, +RUN at the end; NaN when not sailing. */
    private float along(int i, int t) {
        float s = -RUN + (t - lockAt(i) - lead() + 6) * speed();
        return through[i] == null || s < -RUN - 4 || s > RUN ? Float.NaN : s;
    }

    private float[] place(int i, float along, float across) {
        float sn = sin(ways[i]), cs = cos(ways[i]);
        return new float[]{through[i][0] + sn * along + cs * across, through[i][1] + cs * along - sn * across};
    }

    /** Where slab k of a pass is, or null before the bow has thrown it. */
    private float[] slab(int i, int k, int t) {
        float at = -7.5f + (k / 2) * 4.6f;
        float since = (along(i, t) + 2 - at) / speed();
        if (!(since >= 0) || since > 26) return null;
        int side = k % 2 == 0 ? 1 : -1;
        return place(i, at + since * 0.1f, side * (2.2f + since * 0.3f));
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        for (int i = 0; i < ways.length; i++) {
            float s = along(i, t);
            if (Float.isNaN(s)) continue;
            float[] a = place(i, s - 3.6f, 0), b = place(i, s + 2.8f, 0);
            hits.add(new Hit.Lane(a[0], a[1], b[0], b[1], BEAM, 0, 3));
            for (int k = 0; k < slabs.length; k++) {
                float[] p = slab(i, k, t);
                if (p != null) hits.add(new Hit.Circle(p[0], p[1], 0.75f, 0, 1.4f));
            }
            // The wake: two low ridges spreading back from the stern
            for (int side = -1; side <= 1; side += 2) {
                float[] c = place(i, s - 4, side * 1.2f), d = place(i, s - 10, side * 7.2f);
                hits.add(new Hit.Lane(c[0], c[1], d[0], d[1], 0.5f, 0, 0.55f));
            }
        }
        return hits;
    }

    @Override
    protected void show(int t, Frame f) {
        f.bone(rim).at(0, -1.2f * (1 - smooth(t / 18f)), 0);
        int now = -1;
        for (int i = 0; i < ways.length; i++) {
            if (t == lockAt(i)) {
                Actor prey = stage.actors.get(i % stage.actors.size());
                float x = prey.pos.x, z = prey.pos.z;
                float far = length(x, z);
                if (far > 6) {
                    x *= 6 / far;
                    z *= 6 / far;
                }
                through[i] = new float[]{x, z};
                replan();
                float[] from = place(i, -14, 0);
                f.sound("item.goat_horn.sound.0", from[0], 3, from[1], 4f, 0.6f);
                f.sound("entity.zombie_villager.converted", from[0], 3, from[1], 1.5f, 0.5f);
                f.notice("Out of its course!", 0x9FE8FF);
            }
            if (t >= lockAt(i) && t < lockAt(i) + period()) now = i;
        }
        for (Bone slab : slabs) f.bone(slab).hide();
        float s = now < 0 ? Float.NaN : along(now, t);
        if (Float.isNaN(s)) {
            f.bone(hull).hide();
            f.bone(sail).hide();
            f.bone(wake).hide();
            // Its course glows on the ice until it arrives
            if (now >= 0 && t % 4 == 0 && t < lockAt(now) + lead()) {
                for (float d = -10; d <= 10; d += 1.5f) {
                    float[] p = place(now, d, 0);
                    f.dust(0x9FE8FF, p[0], 0.2f, p[1], 3, 0.2f, 1.6f);
                }
            }
            return;
        }
        float[] at = place(now, s, 0);
        float roll = sin(t * 0.3) * 0.05f;
        f.bone(hull).at(at[0], 0, at[1]).rotY(ways[now]).rotZ(roll);
        f.bone(sail).at(at[0], 0, at[1]).rotY(ways[now]).rotZ(roll * 1.8f);
        float[] stern = place(now, s - 4, 0);
        f.bone(wake).at(stern[0], 0, stern[1]).rotY(ways[now]);
        for (int k = 0; k < slabs.length; k++) {
            float[] p = slab(now, k, t);
            if (p != null) {
                Frame.State slab = f.bone(slabs[k]);
                slab.visible = true;
                slab.at(p[0], 0, p[1]).rotY(ways[now] + t * 0.25f * (k % 2 == 0 ? 1 : -1));
                if (t % 4 == 0) frost(f, p[0], 0.4f, p[1], 3, 0.4f);
            }
        }
        float[] bow = place(now, s + 3, 0);
        if (t % 3 == 0) {
            f.particle("ITEM_SNOWBALL", bow[0], 0.6f, bow[1], 25, 1.2f);
            frost(f, stern[0], 0.4f, stern[1], 12, 1.5f);
        }
        if (t % 5 == 0) {
            f.sound("block.glass.break", bow[0], 0.5f, bow[1], 3f, 0.5f);
            f.sound("block.wood.break", at[0], 1, at[1], 2f, 0.5f);
        }
    }
}
