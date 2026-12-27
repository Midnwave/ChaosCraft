package com.blockforge.chaoscraft.modes.doom.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

/**
 * Six broken storm coils throw arcs across the yard from one to another. The colour says how high:
 * jump the yellow arcs, sneak under the blue ones, and get off the line of a purple one.
 */
public class StormConductors extends DoomZones {
    private static final float OUT = 10.5f;
    private static final int TOWERS = 6;
    private static final int[] COLOURS = {0xFFDD22, 0x33CCFF, 0xCC44FF};
    private static final float[][] HEIGHTS = {{0, 0.55f}, {1.6f, 2.6f}, {0, 3}};
    private static final float[] BOLT_Y = {0.3f, 2.1f, 1.3f};

    private final Bone[] towers = new Bone[TOWERS];
    private Bone[][] arcs;
    private Bone[] sparks;
    private int[][][] chords;
    private float turn;

    @Override
    protected void build() {
        int pulses = Math.round(stage.option("pulses"));
        int lines = Math.round(stage.option("arcs"));
        chords = new int[pulses][][];
        turn = (float) (stage.random.nextDouble() * Kit.TAU);
        for (int k = 0; k < TOWERS; k++) {
            Bone tower = bone();
            tower.add(Kit.block("polished_deepslate", 0, 0.4f, 0, 1.6f, 0.8f, 1.6f));
            tower.add(Kit.block("waxed_copper_block", 0, 1.6f, 0, 0.6f, 1.6f, 0.6f));
            tower.add(Kit.block("waxed_exposed_copper", 0, 1.1f, 0, 1.1f, 0.2f, 1.1f));
            tower.add(Kit.block("waxed_exposed_copper", 0, 1.7f, 0, 1.0f, 0.2f, 1.0f));
            tower.add(Kit.block("waxed_exposed_copper", 0, 2.3f, 0, 0.9f, 0.2f, 0.9f));
            tower.add(Kit.block("iron_block", 0, 2.75f, 0, 1.2f, 0.45f, 1.2f).rotY(Math.PI / 4));
            tower.add(Kit.block("lightning_rod", 0, 3.5f, 0, 0.9f, 1.1f, 0.9f));
            towers[k] = tower;
        }
        // Each arc is one unit long and stretched to reach from tower to tower
        String[] glass = {"yellow_stained_glass", "light_blue_stained_glass", "purple_stained_glass"};
        String[] core = {"ochre_froglight", "sea_lantern", "pearlescent_froglight"};
        arcs = new Bone[lines][3];
        sparks = new Bone[lines];
        for (int i = 0; i < lines; i++) {
            for (int h = 0; h < 3; h++) {
                Bone arc = bone();
                for (int s = 0; s < 8; s++) {
                    float x = s % 2 == 0 ? 0.16f : -0.16f;
                    float y = h == 2 ? (s % 2 == 0 ? 0.8f : -0.8f) : 0;
                    arc.add(Kit.block(glass[h], x, y, (s + 0.5f) / 8, 0.5f, h == 0 ? 0.4f : 0.6f, 0.126f));
                    arc.add(Kit.block(core[h], -x, -y * 0.5f, (s + 0.5f) / 8, 0.22f, 0.2f, 0.126f));
                }
                arcs[i][h] = arc;
            }
            Bone spark = bone();
            spark.add(Kit.block("sea_lantern", 0, 0, 0, 0.6f, 0.6f, 0.6f).rotY(0.78).rotX(0.78).glow(0x88CCFF));
            sparks[i] = spark;
        }
        rail(fence(0));
    }

    @Override
    public Fence fence(int t) {
        return Fence.circle(0, 0, 9);
    }

    private int locks(int p) {
        return Math.max(1, stage.warn() - ticks(20)) + p * ticks(40);
    }

    private int fires(int p) {
        return locks(p) + ticks(24);
    }

    @Override
    public int duration() {
        return fires(chords.length - 1) + 22;
    }

    private float[] tower(int k) {
        float a = turn + Kit.TAU * k / TOWERS;
        return new float[]{sin(a) * OUT, cos(a) * OUT};
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        for (int p = 0; p < chords.length; p++) {
            if (chords[p] == null || t < fires(p) || t >= fires(p) + 3) continue;
            for (int[] chord : chords[p]) {
                float[] a = tower(chord[0]), b = tower(chord[1]);
                hits.add(new Hit.Lane(a[0], a[1], b[0], b[1], 0.8f * stage.size(),
                        HEIGHTS[chord[2]][0], HEIGHTS[chord[2]][1]));
            }
        }
        return hits;
    }

    @Override
    protected int warningColour() {
        return 0x55AAFF;
    }

    private void charge(int p) {
        int lines = arcs.length;
        chords[p] = new int[lines][];
        float px = stage.target.pos.x, pz = stage.target.pos.z;
        // The first arc takes the chord running closest to you, the rest are anyone's
        int bestA = 0, bestB = 3;
        float near = 1e9f;
        for (int a = 0; a < TOWERS; a++) {
            for (int b = a + 1; b < TOWERS; b++) {
                float d = fromLine(px, pz, tower(a)[0], tower(a)[1], tower(b)[0], tower(b)[1])
                        + stage.random.nextFloat() * 0.6f;
                if (d < near) {
                    near = d;
                    bestA = a;
                    bestB = b;
                }
            }
        }
        chords[p][0] = new int[]{bestA, bestB, p == 0 ? 2 : stage.random.nextInt(3)};
        for (int i = 1; i < lines; i++) {
            int a, b;
            do {
                a = stage.random.nextInt(TOWERS);
                b = (a + 2 + stage.random.nextInt(3)) % TOWERS;
            } while (taken(chords[p], i, a, b));
            chords[p][i] = new int[]{a, b, i == 1 ? (chords[p][0][2] + 1) % 3 : stage.random.nextInt(2)};
        }
    }

    private boolean taken(int[][] used, int count, int a, int b) {
        for (int i = 0; i < count; i++) {
            if (Math.min(used[i][0], used[i][1]) == Math.min(a, b)
                    && Math.max(used[i][0], used[i][1]) == Math.max(a, b)) return true;
        }
        return false;
    }

    @Override
    protected void draw(int t, Frame f) {
        int pulse = 0;
        while (pulse < chords.length - 1 && t >= locks(pulse + 1)) pulse++;
        if (t == locks(pulse)) {
            charge(pulse);
            replan();
            sound(f, "block.beacon.power_select", stage.target.pos.x, stage.target.pos.z, 2f, 1.6f);
            sound(f, "block.copper_bulb.turn_on", stage.target.pos.x, stage.target.pos.z, 3f, 0.6f);
            if (pulse == 0) f.notice("Yellow: jump. Blue: sneak. Purple: move", 0x88CCFF);
        }
        float rise = smooth(t / 14f);
        for (int k = 0; k < TOWERS; k++) {
            float[] at = tower(k);
            put(f, towers[k], at[0], -4 * (1 - rise), at[1]).rotY(Kit.TAU * k / TOWERS + turn);
        }
        boolean live = chords[pulse] != null;
        int until = fires(pulse) - t;
        for (int i = 0; i < arcs.length; i++) {
            Frame.State spark = put(f, sparks[i], 0, 0, 0);
            for (int h = 0; h < 3; h++) {
                Frame.State arc = put(f, arcs[i][h], 0, 0, 0);
                if (!live || chords[pulse][i][2] != h || until > 0 || until < -4) {
                    arc.hide();
                    continue;
                }
                float[] a = tower(chords[pulse][i][0]), b = tower(chords[pulse][i][1]);
                float dx = b[0] - a[0], dz = b[1] - a[1];
                arc.pos.set(a[0], ground + BOLT_Y[h], a[1]);
                arc.rotY(Kit.angle(dx, dz)).scale(1 + (t % 2) * 0.3f, 1, (float) Math.hypot(dx, dz));
            }
            if (!live || until < -4) {
                spark.hide();
                continue;
            }
            int[] chord = chords[pulse][i];
            float[] a = tower(chord[0]), b = tower(chord[1]);
            float y = BOLT_Y[chord[2]];
            // A spark runs the path at the height the arc will take
            float u = clamp01(1 - until / (float) ticks(24));
            spark.pos.set(lerp(a[0], b[0], u), ground + y, lerp(a[1], b[1], u));
            spark.rotY(t * 0.5);
            if (until > 0 && t % 3 == 0) {
                for (float d = 0.04f; d < 1; d += 0.055f) {
                    dust(f, COLOURS[chord[2]], lerp(a[0], b[0], d), y, lerp(a[1], b[1], d), 1, 0.05f, 1.2f);
                }
            }
        }
        if (live && until == 0) {
            sound(f, "entity.lightning_bolt.impact", stage.target.pos.x, stage.target.pos.z, 3f, 1.2f);
            sound(f, "item.trident.thunder", stage.target.pos.x, stage.target.pos.z, 1.5f, 1.5f);
            for (int[] chord : chords[pulse]) {
                float[] a = tower(chord[0]), b = tower(chord[1]);
                for (float d = 0.1f; d < 1; d += 0.1f) {
                    burst(f, "ELECTRIC_SPARK", lerp(a[0], b[0], d), BOLT_Y[chord[2]], lerp(a[1], b[1], d), 8, 0.3f);
                }
            }
        }
        if (live && until > 0 && until < 16 && until % 4 == 0) {
            sound(f, "block.note_block.pling", stage.target.pos.x, stage.target.pos.z, 2f, 2f - until / 16f);
        }
    }

    /** Off the purple lines and the crossings of yellow and blue, then hop or duck as the arc arrives. */
    @Override
    public Coach coach(int t, Actor me) {
        int p = 0;
        while (p < chords.length - 1 && t >= locks(p + 1)) p++;
        if (chords[p] == null || t >= fires(p) + 3) return Coach.NONE;
        float x = me.pos.x, z = me.pos.z;
        search:
        for (float far = 0; far <= 6; far += 0.4f) {
            for (int k = 0; k < 16; k++) {
                float sx = me.pos.x + sin(Kit.TAU * k / 16) * far, sz = me.pos.z + cos(Kit.TAU * k / 16) * far;
                if (Math.hypot(sx, sz) <= 8.7 && safe(chords[p], sx, sz, 0.2f)) {
                    x = sx;
                    z = sz;
                    break search;
                }
            }
        }
        boolean there = me.distanceXZ(x, z) < 0.15f;
        Coach coach = there ? Coach.NONE.saying("Wait for it") : Coach.run(x, z, "Off the crossing!");
        if (t >= fires(p) - 3 && under(chords[p], me.pos.x, me.pos.z, 0, 0.05f)) return coach.andJump();
        if (t >= fires(p) - 4 && under(chords[p], me.pos.x, me.pos.z, 1, 0.05f)) return coach.andSneak();
        return coach;
    }

    private boolean under(int[][] live, float x, float z, int height, float margin) {
        for (int[] chord : live) {
            if (chord[2] != height) continue;
            float[] a = tower(chord[0]), b = tower(chord[1]);
            if (fromLine(x, z, a[0], a[1], b[0], b[1]) <= 0.4f * stage.size() + Actor.RADIUS + margin) return true;
        }
        return false;
    }

    private boolean safe(int[][] live, float x, float z, float margin) {
        return !under(live, x, z, 2, margin) && !(under(live, x, z, 0, margin) && under(live, x, z, 1, margin));
    }
    @Override
    public int immunityTicks() {
        return 12;
    }
}
