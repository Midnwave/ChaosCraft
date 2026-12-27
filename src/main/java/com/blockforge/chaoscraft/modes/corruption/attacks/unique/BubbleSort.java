package com.blockforge.chaoscraft.modes.corruption.attacks.unique;

import com.blockforge.chaoscraft.api.rig.*;

/**
 * The data is out of order and it shoots while it is. Punch a pillar to swap it with the one on its right,
 * and only when that one is shorter: sort them smallest to tallest, left to right.
 */
public class BubbleSort extends SysJob {
    private static final float Z = 6.5f;
    private static final float GAP = 2.2f;

    private int n, swaps, fireEvery, struckAt = -100, swappedAt = -100;
    private int[] height;
    private int moved = -1, wrong = -1;
    private Actor wrongBy;
    private Bone[] pillars;
    private Bone floor, bars;

    @Override
    protected void make() {
        n = Math.round(stage.option("columns"));
        swaps = Math.max(1, Math.min(Math.round(stage.option("swaps")), n * (n - 1) / 2));
        fireEvery = Math.max(36, ticks(stage.option("fire-ticks")));
        height = new int[n];
        for (int i = 0; i < n; i++) height[i] = i;
        // Each swap of an ordered pair puts it exactly one further from sorted
        for (int done = 0; done < swaps; ) {
            int i = stage.random.nextInt(n - 1);
            if (height[i] > height[i + 1]) continue;
            int keep = height[i];
            height[i] = height[i + 1];
            height[i + 1] = keep;
            done++;
        }
        pillars = new Bone[n];
        for (int h = 0; h < n; h++) {
            pillars[h] = bone();
            float tall = 0.9f + h * 0.7f;
            pillars[h].add(Sys.box("cyan_concrete", 0, tall / 2, 0, 1.2f, tall, 1.2f));
            for (float y = 0.7f; y < tall; y += 0.7f) pillars[h].add(Sys.box("black_concrete", 0, y, 0, 1.24f, 0.08f, 1.24f));
            pillars[h].add(Sys.box("sea_lantern", 0, tall + 0.14f, 0, 0.7f, 0.26f, 0.7f));
        }
        floor = bone();
        for (int i = 0; i < n; i++) floor.add(Sys.box("gray_concrete", x(i), 0.05f, Z, 1.7f, 0.1f, 1.7f));
        floor.add(Sys.box("white_concrete", 0, 0.06f, Z - 1.3f, n * GAP, 0.06f, 0.14f));
        floor.add(Sys.box("white_concrete", x(n - 1) + 0.9f, 0.06f, Z - 1.3f, 0.6f, 0.06f, 0.4f).rotY(0.78));
        bars = bone();
        bars.add(Sys.box("yellow_concrete", 0, 0, 0, GAP, 0.18f, 0.18f));
        for (int s = -1; s <= 1; s += 2) bars.add(Sys.box("yellow_concrete", s * GAP / 2, -0.2f, 0, 0.18f, 0.5f, 0.18f));
    }

    private float x(int i) {
        return (i - (n - 1) / 2f) * GAP;
    }

    @Override
    protected float yardRadius() {
        return 10;
    }

    @Override
    protected int window() {
        return 110 + swaps * 45 + n * 10;
    }

    @Override
    protected String task() {
        return "Punch a pillar to swap it rightward. Sort them, shortest on the left.";
    }

    private boolean sorted() {
        for (int i = 0; i + 1 < n; i++) if (height[i] > height[i + 1]) return false;
        return true;
    }

    @Override
    protected void work(int t, Frame f) {
        if (t < stage.warn()) return;
        for (int i = 0; i + 1 < n; i++) f.target("col" + i, x(i), 1.1f, Z, 0.7f);
        if ((t - stage.warn()) % fireEvery == 0 && t + notice() + 5 < deadline()) {
            // The unsorted data lashes out down the yard, through wherever you are
            float px = stage.target.pos.x, pz = stage.target.pos.z;
            float from = x(stage.random.nextInt(n));
            float dx = px - from, dz = pz - Z;
            float length = Math.max(0.5f, (float) Math.hypot(dx, dz));
            plan(t + notice(), 4, new Hit.Lane(from, Z, from + dx / length * 18, Z + dz / length * 18,
                    1f * stage.size(), 0, Sys.ROOF));
        }
    }

    @Override
    protected boolean done() {
        return sorted();
    }

    @Override
    protected void look(int t, Frame f) {
        hazards(t, f);
        if (wrong >= 0) {
            f.affect("infection", 1, wrongBy.pos.x, wrongBy.pos.z, 0.5f);
            Sys.buzz(f, x(wrong), 2, Z);
            wrong = -1;
        }
        if (succeeded() && t == succeededAt()) stage.release(stage.target);
        float grow = smooth(t / 14f);
        Sys.pose(f, floor).at(0, 0, 0);
        float p = smooth((t - swappedAt) / 8f);
        for (int i = 0; i < n; i++) {
            float at = x(i), dz = 0;
            if (moved >= 0 && p < 1 && (i == moved || i == moved + 1)) {
                at = lerp(x(i == moved ? moved + 1 : moved), x(i), p);
                dz = sin(p * Math.PI) * (i == moved ? -0.9f : 0.9f);
            }
            float tall = 0.9f + height[i] * 0.7f;
            Sys.pose(f, pillars[height[i]]).at(at, -(tall + 0.4f) * (1 - grow), Z + dz);
            if (t % 10 == i && !sorted()) {
                boolean off = i + 1 < n && height[i] > height[i + 1] || i > 0 && height[i - 1] > height[i];
                f.dust(off ? Sys.BAD : Sys.CLEAN, at, tall + 0.6f, Z, 3, 0.2f, 1.5f);
            }
        }
        if (t - swappedAt < 8 && moved >= 0) Sys.pose(f, bars).at((x(moved) + x(moved + 1)) / 2, 5.4f, Z);
        else f.bone(bars).hide();
    }

    @Override
    public void onStrike(String id, Actor by) {
        if (!id.startsWith("col") || now - struckAt < 10 || sorted()) return;
        struckAt = now;
        int i = Integer.parseInt(id.substring(3));
        if (height[i] < height[i + 1]) {
            wrong = i;
            wrongBy = by;
        }
        int keep = height[i];
        height[i] = height[i + 1];
        height[i + 1] = keep;
        moved = i;
        swappedAt = now;
    }

    @Override
    protected Coach job(int t, Actor me) {
        if (t < stage.warn() || t - swappedAt < 10) return Coach.NONE;
        for (int i = 0; i + 1 < n; i++) {
            if (height[i] < height[i + 1]) continue;
            Coach go = Coach.run(x(i), Z - 2.2f, "Swap that one").lookingAt(x(i), Z);
            return me.distanceXZ(x(i), Z) <= 3 ? go.striking("col" + i) : go;
        }
        return Coach.NONE;
    }
}
