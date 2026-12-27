package com.blockforge.chaoscraft.modes.tutorial.attacks.reflex;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.tutorial.attacks.display.Toy;

import java.util.ArrayList;
import java.util.List;

/**
 * A windy day with a kite that only behaves while you watch it. Turn with it, and hop its long tail
 * each time that comes skimming across the yard, without looking down.
 */
class KiteDay extends Drill {
    private static final float ORBIT = 6, SWEEP = 0.3f, EDGE = 5.5f;

    private Bone kite, bows, ribbon;
    private int fly;
    private float pace, way;
    private int[] snaps;
    private double[] across;

    @Override
    protected void build() {
        fly = Math.round(stage.option("fly-ticks"));
        pace = Math.min(0.065f, stage.option("kite-speed") * stage.speed());
        way = stage.random.nextBoolean() ? 1 : -1;
        int gap = beat(stage.option("snap-ticks"), 32);
        List<Integer> times = new ArrayList<>();
        for (int t = stage.warn() + 24; t < stage.warn() + fly - 36; t += gap) times.add(t);
        snaps = times.stream().mapToInt(Integer::intValue).toArray();
        across = new double[snaps.length];
        for (int i = 0; i < snaps.length; i++) across[i] = stage.random.nextDouble() * Math.PI * 2;

        kite = bone();
        kite.add(Kit.box("red_concrete", 0, 0, 0, 1.3f, 1.3f, 0.08f).rotZ(Math.PI / 4));
        kite.add(Kit.box("yellow_concrete", 0, 0, 0.05f, 0.7f, 0.7f, 0.05f).rotZ(Math.PI / 4));
        kite.add(Kit.box("stripped_oak_log", 0, 0, 0.09f, 0.08f, 1.8f, 0.04f));
        kite.add(Kit.box("stripped_oak_log[axis=x]", 0, 0, 0.09f, 1.8f, 0.08f, 0.04f));
        bows = bone();
        for (int i = 0; i < 5; i++) {
            float y = -1.2f - i * 0.42f;
            bows.add(Kit.box("white_wool", (i % 2) * 0.16f - 0.08f, y + 0.2f, 0, 0.05f, 0.42f, 0.05f));
            bows.add(Kit.box(Toy.BRIGHT[i + 1], (i % 2) * 0.24f - 0.12f, y, 0, 0.42f, 0.14f, 0.1f).rotZ(0.4));
        }
        ribbon = bone();
        for (int i = -7; i <= 7; i++) {
            ribbon.add(Kit.box(Toy.BRIGHT[(i + 7) % Toy.BRIGHT.length], i * 0.75f, (i & 1) * 0.08f, 0, 0.78f, 0.14f,
                    0.3f).rotZ((i & 1) * 0.2 - 0.1));
        }
        yard(Fence.circle(0, 0, 3.5f));
    }

    @Override
    public int duration() {
        return stage.warn() + fly + 26;
    }

    /** The kite's place {x, z, angle}: round you, checking and doubling back in the gusts. */
    private float[] place(int t) {
        float u = Math.max(0, t - stage.warn());
        float a = way * (pace * u + 0.8f * (sin(u / 34.0 + 0.0)));
        return new float[]{sin(a) * ORBIT, cos(a) * ORBIT, a};
    }

    private Hit tail(int i, int t) {
        double a = across[i];
        float gone = -EDGE + (t - snaps[i]) * SWEEP;
        float x = sin(a) * gone, z = cos(a) * gone;
        return new Hit.Lane(x + cos(a) * 5.4f, z - sin(a) * 5.4f, x - cos(a) * 5.4f, z + sin(a) * 5.4f, 0.4f, 0, 0.45f);
    }

    private boolean sweeping(int i, int t) {
        return t >= snaps[i] && (t - snaps[i]) * SWEEP <= EDGE * 2;
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        if (t >= stage.warn() + fly) return hits;
        float[] at = place(t);
        hits.add(new Hit.Unseen(at[0], at[1], 0, 0, 20));
        for (int i = 0; i < snaps.length; i++) {
            if (sweeping(i, t)) hits.add(tail(i, t));
        }
        return hits;
    }

    @Override
    protected void show(int t, Frame f) {
        countIn(t, f);
        float y = -sunk(t);
        float[] at = place(t);
        float away = smooth((t - stage.warn() - fly) / 20f) * 10;
        float high = 3.6f + 0.5f * sin(t * 0.09) + y + away;
        f.bone(kite).at(at[0], high, at[1]).rotY(at[2] + Math.PI).rotZ(sin(t * 0.13) * 0.25);
        f.bone(bows).at(at[0], high, at[1]).rotY(at[2] + Math.PI).rotZ(sin(t * 0.21) * 0.3);
        if (t % 3 == 0) Kit.line(f, 0xFFFFFF, at[0] * 0.2f, at[1] * 0.2f, at[0], at[1], 2.4f, 5);
        hide(f, ribbon);
        for (int i = 0; i < snaps.length; i++) {
            double a = across[i];
            boolean waiting = t >= snaps[i] - 20 && t < snaps[i];
            if (waiting || sweeping(i, t)) {
                float gone = -EDGE + Math.max(0, t - snaps[i]) * SWEEP;
                reveal(f, ribbon).at(sin(a) * gone, 0.18f + (waiting ? 0.05f * sin(t) : 0), cos(a) * gone).rotY(a);
                if (waiting) mark(f, t, tail(i, snaps[i]));
            }
            if (t == snaps[i] - 18) f.sound("entity.wind_charge.wind_burst", sin(a) * -EDGE, 1, cos(a) * -EDGE, 2f, 1.4f);
            if (t == snaps[i]) f.sound("entity.player.attack.sweep", sin(a) * -EDGE, 0, cos(a) * -EDGE, 3f, 0.7f);
        }
        if (t == stage.warn() - 30) f.notice("Watch the kite. Hop its tail.", 0xFFD040);
        if (t % 16 == 0) f.sound("item.book.page_turn", at[0], high, at[1], 3f, 0.6f);
        if (t % 4 == 0) f.particle("SMALL_GUST", at[0], high - 0.5f, at[1], 1, 0.6f);
        cheer(t, f);
    }

    @Override
    public Coach coach(int t, Actor me) {
        float[] at = place(t);
        Coach base = super.coach(t, me);
        if (base.x() == null && me.distanceXZ(0, 0) > 1.2f) {
            base = new Coach(0f, 0f, base.jump(), false, false, base.tip());
        }
        return base.lookingAt(at[0], at[1]);
    }

    @Override
    public int immunityTicks() {
        return 16;
    }
}
