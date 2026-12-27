package com.blockforge.chaoscraft.modes.corruption.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;

/**
 * Two scanlines cross the screen at once, one from the side and one from the front: a magenta one at
 * your ankles (jump) and a cyan one at your head (sneak). Where they cross they arrive together, so
 * stand where one reaches you well before the other.
 */
public class Scanlines extends Planned {
    private static final float HALF = 6;

    private final Bone[] bars = new Bone[4];
    private final java.util.Map<java.util.UUID, int[]> sides = new java.util.HashMap<>();
    private int passes, every;
    private float speed, away;
    private int[] dirX, dirZ;
    private boolean[] highX, highZ;

    @Override
    protected void build() {
        passes = Math.round(stage.option("passes"));
        speed = Math.max(0.2f, 0.3f * stage.speed());
        away = speed * (stage.warn() + 12) + HALF;
        every = Math.round((away + HALF + 1) / speed) + Math.round(stage.option("gap-ticks"));
        dirX = new int[passes];
        dirZ = new int[passes];
        highX = new boolean[passes];
        highZ = new boolean[passes];
        for (int n = 0; n < passes; n++) {
            dirX[n] = stage.random.nextBoolean() ? 1 : -1;
            dirZ[n] = stage.random.nextBoolean() ? 1 : -1;
            highX[n] = stage.random.nextBoolean();
            // Mostly one of each, sometimes both the same
            highZ[n] = stage.random.nextFloat() < 0.75f ? !highX[n] : highX[n];
            for (int i = 0; i < every - 2; i++) {
                float px = place(dirX[n], i), pz = place(dirZ[n], i);
                if (Math.abs(px) <= HALF + 1.5f) plan(start(n) + i, 1, lane(true, px, highX[n]));
                if (Math.abs(pz) <= HALF + 1.5f) plan(start(n) + i, 1, lane(false, pz, highZ[n]));
            }
        }
        // Low and high version of the bar for each direction
        for (int k = 0; k < 4; k++) {
            boolean high = k % 2 == 1;
            boolean alongZ = k < 2;
            Bone b = bone();
            float y = high ? 1.85f : 0.3f;
            String glow = high ? "cyan_concrete" : "magenta_concrete";
            b.add(Glitch.box(glow, 0, y, 0, alongZ ? 0.22f : 14, 0.22f, alongZ ? 14 : 0.22f));
            for (int i = 0; i < 14; i++) {
                float o = i - 6.5f;
                b.add(Glitch.box(high ? "sea_lantern" : "pearlescent_froglight", alongZ ? 0 : o,
                        y + (high ? 0.2f : -0.17f), alongZ ? o : 0, 0.4f, 0.14f, 0.4f));
            }
            for (int side = -1; side <= 1; side += 2) {
                b.add(Glitch.box("purpur_pillar", alongZ ? 0 : side * 7.2f, 1.2f, alongZ ? side * 7.2f : 0,
                        0.5f, 2.4f, 0.5f));
            }
            bars[k] = b;
        }
        yard(Fence.box(0, 0, HALF, HALF));
    }

    private int start(int n) {
        return 4 + n * every;
    }

    private float place(int dir, int into) {
        return dir * (-away + speed * into);
    }

    private Hit lane(boolean alongZ, float p, boolean high) {
        float y0 = high ? 1.55f : 0, y1 = high ? 2.3f : 0.6f;
        return alongZ ? new Hit.Lane(p, -HALF - 1, p, HALF + 1, 0.5f, y0, y1)
                : new Hit.Lane(-HALF - 1, p, HALF + 1, p, 0.5f, y0, y1);
    }

    @Override
    public int duration() {
        return start(passes - 1) + every + 4;
    }

    @Override
    protected void paint(int t, Frame f) {
        for (Bone b : bars) f.bone(b).hide();
        int since = t - 4;
        if (since < 0 || since / every >= passes) return;
        int n = since / every, i = since % every;
        float px = place(dirX[n], i), pz = place(dirZ[n], i);
        Glitch.pose(f, bars[highX[n] ? 1 : 0]).at(px, 0, 0);
        Glitch.pose(f, bars[highZ[n] ? 3 : 2]).at(0, 0, pz);
        if (i == 0) {
            f.sound("block.note_block.bit", 0, 2, 0, 2f, highX[n] ? 1.6f : 0.6f);
            f.sound("block.beacon.ambient", 0, 2, 0, 2f, 1.8f);
        }
        if (t % 3 == 0) {
            f.particle("ELECTRIC_SPARK", px, highX[n] ? 1.85f : 0.3f, (stage.random.nextFloat() - 0.5f) * 12, 3, 0.2f);
            f.particle("ELECTRIC_SPARK", (stage.random.nextFloat() - 0.5f) * 12, highZ[n] ? 1.85f : 0.3f, pz, 3, 0.2f);
        }
    }

    @Override
    public int immunityTicks() {
        return 10;
    }

    @Override
    public Coach coach(int t, Actor me) {
        int since = t - 4;
        if (since < 0) return Coach.NONE;
        int n = Math.min(passes - 1, since / every), i = since - n * every;
        float needed = 14 * speed + 0.3f;
        float diff = dirX[n] * me.pos.x - dirZ[n] * me.pos.z;
        float aheadX = dirX[n] * (me.pos.x - place(dirX[n], i));
        float aheadZ = dirZ[n] * (me.pos.z - place(dirZ[n], i));
        boolean jump = false, sneak = false;
        for (int k = 0; k < 2; k++) {
            float ahead = k == 0 ? aheadX : aheadZ;
            boolean high = k == 0 ? highX[n] : highZ[n];
            float edge = ahead - 0.55f;
            if (edge <= 2 * speed && ahead > -0.6f - speed) {
                if (high) sneak = true;
                else if (ahead > -0.3f) jump = true;
            }
        }
        Float x = null, z = null;
        // One side of the crossing is picked for each pass and kept to
        int[] side = sides.computeIfAbsent(me.id, id -> new int[]{-1, 1});
        if (side[0] != n) {
            float one = dirX[n] * (needed + dirZ[n] * me.pos.z), two = dirX[n] * (-needed + dirZ[n] * me.pos.z);
            boolean first = Math.abs(one - me.pos.x) <= Math.abs(two - me.pos.x);
            if (Math.abs(first ? one : two) > HALF && Math.abs(first ? two : one) < Math.abs(first ? one : two)) {
                first = !first;
            }
            side[0] = n;
            side[1] = first ? 1 : -1;
        }
        if (side[1] * diff < needed && Math.max(aheadX, aheadZ) > 1) {
            x = clampTo(dirX[n] * (side[1] * (needed + 0.1f) + dirZ[n] * me.pos.z), HALF - 0.1f);
            z = me.pos.z;
        }
        return new Coach(x, z, jump, sneak, x != null, jump ? "Jump!" : sneak ? "Sneak!"
                : "Jump magenta, sneak under cyan. Stay off the crossing");
    }
}
