package com.blockforge.chaoscraft.modes.freezingice.attacks.reflex;

import com.blockforge.chaoscraft.api.rig.*;

import static com.blockforge.chaoscraft.modes.freezingice.attacks.display.IceShapes.*;

/**
 * Three igloos on the slick ice, one with a lantern in it. They slide round each other in the dark, and
 * then the storm takes everything that is not inside the right one. A shell game you play with your feet.
 */
final class IglooShuffle extends DodgeScript {
    private static final float ORBIT = 4.8f, YARD = 7.8f;
    private static final int SHOW = 34, REST = 20, BLAST = 4;

    private int rounds, swaps, swapTicks, run;
    private float safe;
    private int[] lit;
    private int[][][] moves;
    private int[][][] slots;
    private final Bone[] igloos = new Bone[3];
    private Bone rim;

    @Override
    protected void build() {
        rounds = Math.round(stage.option("rounds"));
        swaps = Math.round(stage.option("swaps"));
        swapTicks = Math.max(12, Math.round(stage.option("swap-ticks") / stage.speed()));
        run = Math.max(30, Math.round(36 / stage.speed()));
        safe = Math.max(1.7f, Math.min(2.6f, 2.1f * stage.size()));
        lit = new int[rounds];
        moves = new int[rounds][swaps][];
        slots = new int[rounds][swaps + 1][];
        int[] now = {0, 1, 2};
        for (int r = 0; r < rounds; r++) {
            lit[r] = stage.random.nextInt(3);
            slots[r][0] = now.clone();
            for (int s = 0; s < swaps; s++) {
                int a = stage.random.nextInt(3), b = (a + 1 + stage.random.nextInt(2)) % 3;
                // The lantern's own igloo moves in most swaps
                if (s % 2 == 0 && a != lit[r] && b != lit[r]) a = lit[r];
                moves[r][s] = new int[]{a, b};
                int swap = now[a];
                now[a] = now[b];
                now[b] = swap;
                slots[r][s + 1] = now.clone();
            }
        }
        for (int i = 0; i < 3; i++) {
            Bone igloo = igloos[i] = bone();
            for (Part part : Shapes.sphere("snow_block", 1.55f, 44)) {
                // Keep the dome, and leave the front open as a door
                if (part.center.y < 0 || part.center.z < -0.9f && part.center.y < 1.0f) continue;
                igloo.add(part.ghost());
            }
            ring(igloo, "packed_ice", 1.55f, 14, 0.3f, 0.24f, 0.12f);
            box(igloo, "snow_block", -0.65f, 0.55f, -1.7f, 0.3f, 1.1f, 0.8f);
            box(igloo, "snow_block", 0.65f, 0.55f, -1.7f, 0.3f, 1.1f, 0.8f);
            box(igloo, "snow_block", 0, 1.2f, -1.7f, 1.6f, 0.3f, 0.8f);
        }
        rim = bone();
        rim(rim, YARD + 0.5f);
    }

    @Override
    public Fence fence(int t) {
        return Fence.circle(0, 0, YARD);
    }

    private int round() {
        return SHOW + swaps * swapTicks + run + BLAST + REST;
    }

    private int startOf(int r) {
        return stage.warn() + r * round();
    }

    private int blast(int r) {
        return startOf(r) + SHOW + swaps * swapTicks + run;
    }

    @Override
    public int duration() {
        return startOf(rounds) + 10;
    }

    private int roundAt(int t) {
        return Math.max(0, Math.min(rounds - 1, (t - stage.warn()) / round()));
    }

    private static float[] slot(int i) {
        double a = Math.PI * 2 * i / 3;
        return new float[]{sin(a) * ORBIT, cos(a) * ORBIT};
    }

    /** Where igloo i stands at tick t. */
    private float[] at(int i, int t) {
        int r = roundAt(t);
        int u = t - startOf(r) - SHOW;
        if (u < 0) return slot(slots[r][0][i]);
        int s = u / swapTicks;
        if (s >= swaps) return slot(slots[r][swaps][i]);
        int[] pair = moves[r][s];
        float[] a = slot(slots[r][s][i]);
        if (pair[0] != i && pair[1] != i) return a;
        float[] b = slot(slots[r][s + 1][i]);
        float k = smooth((u - s * swapTicks) / (float) swapTicks);
        // One goes round the outside and one cuts across, so they never merge
        float bulge = 1 + (pair[0] == i ? 0.28f : -0.5f) * sin(Math.PI * k);
        return new float[]{lerp(a[0], b[0], k) * bulge, lerp(a[1], b[1], k) * bulge};
    }

    @Override
    protected void frame(int t, Frame f) {
        f.bone(rim).at(0, -1.3f * (1 - smooth(t / 12f)), 0);
        float rise = smooth(t / 18f);
        int r = roundAt(t);
        int u = t - startOf(r);
        int reveal = SHOW + swaps * swapTicks + run;
        for (int i = 0; i < 3; i++) {
            float[] p = at(i, t);
            f.bone(igloos[i]).at(p[0], -2.5f * (1 - rise), p[1]).rotY(heading(p[0], p[1]));
            if (i == lit[r] && (u >= 0 && u < SHOW - 6 || u >= reveal && u < reveal + BLAST + 14)) {
                f.prop("lantern", "item:lantern", p[0], 2.6f, p[1], t * 0.1f, 2.0f);
                f.particle("FLAME", p[0], 2.5f, p[1], 3, 0.25f);
                f.dust(0xFFAA22, p[0], 1.9f, p[1], 6, 0.5f, 1.6f);
            }
            if (t % 3 == 0 && u >= SHOW && u < SHOW + swaps * swapTicks) f.particle("SNOWFLAKE", p[0], 0.3f, p[1], 6, 1f);
        }
        if (t < stage.warn() || t >= startOf(rounds)) return;
        if (u == 0) {
            f.notice("Watch the lantern!", 0xFFAA22);
            f.sound("block.note_block.chime", 0, 2, 0, 4f, 1.2f);
        }
        if (u >= SHOW && u < SHOW + swaps * swapTicks && (u - SHOW) % swapTicks == 0) {
            f.sound("block.snow.place", 0, 1, 0, 4f, 0.6f);
            f.sound("block.note_block.hat", 0, 1, 0, 3f, 1.0f);
        }
        if (u == SHOW + swaps * swapTicks) {
            f.notice("Get inside the right one!", 0x99DDFF);
            f.sound("item.goat_horn.sound.2", 0, 3, 0, 4f, 0.8f);
        }
        // All three doorways are marked alike, so only your eyes tell them apart
        if (u >= SHOW + swaps * swapTicks && u < reveal && t % 4 == 0) {
            for (int i = 0; i < 3; i++) {
                float[] p = at(i, t);
                f.warn(new Hit.Circle(p[0], p[1], safe, 0, 3), 0x99DDFF);
            }
            f.particle("CLOUD", 0, 5, 0, 30, 5);
        }
        if (u >= reveal && u < reveal + BLAST) {
            float[] p = at(lit[r], t);
            f.hit(Hit.outside(p[0], p[1], safe, 0, 4));
        }
        if (u == reveal) {
            f.sound("entity.warden.roar", 0, 3, 0, 3f, 1.6f);
            f.sound("block.glass.break", 0, 1, 0, 4f, 0.5f);
            for (int k = 0; k < 24; k++) {
                double a = Math.PI * 2 * k / 24;
                f.particle("SNOWFLAKE", sin(a) * (3 + k % 3 * 2), 1, cos(a) * (3 + k % 3 * 2), 20, 1.2f);
                if (k % 4 == 0) f.particle("EXPLOSION", sin(a) * 5, 1, cos(a) * 5, 2, 0.8f);
            }
        }
    }

    @Override
    public Coach coach(int t, Actor me) {
        if (t >= startOf(rounds)) return Coach.NONE;
        int r = roundAt(t);
        float[] p = at(lit[r], t + 3);
        if (me.distanceXZ(p[0], p[1]) < 0.4f) return Coach.NONE;
        return Coach.run(p[0], p[1], "Follow the lantern!");
    }
}
