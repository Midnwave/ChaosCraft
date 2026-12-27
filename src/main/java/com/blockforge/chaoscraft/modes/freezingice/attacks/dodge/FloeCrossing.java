package com.blockforge.chaoscraft.modes.freezingice.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.Arrays;

import static com.blockforge.chaoscraft.modes.freezingice.attacks.dodge.FrostKit.*;

/**
 * The floor turns to black water with rings of ice floes drifting on it. Ride them, and when the one
 * under you cracks, leap to another before it goes under.
 */
public class FloeCrossing extends DodgeScript {
    private static final int FLOES = 17, CRACK = 34;
    private static final float INNER = 4.7f, OUTER = 8.8f, YARD = 10.5f;

    private float[] ringOf, angle0, size;
    private int[] sinksAt;
    private int down, interval;
    private final Bone[] floes = new Bone[FLOES];
    private final Bone[] cracks = new Bone[FLOES];
    private Bone sea, rim;

    @Override
    protected void build() {
        float s = clamp(stage.size(), 0.9f, 1.15f);
        ringOf = new float[FLOES];
        angle0 = new float[FLOES];
        size = new float[FLOES];
        float turn = (float) (stage.random.nextDouble() * Math.PI);
        for (int i = 0; i < FLOES; i++) {
            if (i == 0) {
                size[i] = 2.3f * s;
            } else if (i <= 6) {
                ringOf[i] = INNER;
                angle0[i] = turn + (i - 1) * (float) (Math.PI / 3);
                size[i] = 1.85f * s;
            } else {
                ringOf[i] = OUTER;
                angle0[i] = turn + (i - 7) * (float) (Math.PI / 5);
                size[i] = 1.75f * s;
            }
        }
        sinksAt = new int[FLOES];
        Arrays.fill(sinksAt, Integer.MAX_VALUE);
        down = Math.round(stage.option("sunk-ticks"));
        interval = Math.max(24, Math.round(stage.option("sink-gap") / stage.speed()));

        sea = bone();
        disc(sea, "black_concrete", YARD + 0.6f, 0.03f, 0.015f, 6);
        disc(sea, "blue_stained_glass", YARD + 0.4f, 0.03f, 0.05f, 6);
        for (int i = 0; i < FLOES; i++) {
            Bone floe = floes[i] = bone();
            disc(floe, "snow_block", size[i], 0.14f, 0.1f, 3);
            disc(floe, "packed_ice", size[i] * 0.86f, 0.3f, -0.08f, 2);
            for (int k = 0; k < 5; k++) {
                double a = k * 1.3 + i;
                box(floe, "ice", sin(a) * size[i] * 0.85f, 0.12f, cos(a) * size[i] * 0.85f, 0.45f, 0.18f, 0.3f).rotY(a);
            }
            if (i % 4 == 2) spike(floe, size[i] * 0.6f, 0.15f, 0, 0.7f, 0.25f);
            Bone crack = cracks[i] = bone();
            for (int k = 0; k < 3; k++) {
                box(crack, "black_concrete", 0, 0.2f, 0, size[i] * 1.8f, 0.04f, 0.12f).rotY(k * Math.PI / 3 + i);
            }
            box(crack, "redstone_block", 0, 0.22f, 0, 0.3f, 0.04f, 0.3f).glow(0xFF4040);
        }
        rim = bone();
        FrostKit.rim(rim, YARD + 0.6f);
    }

    @Override
    public int duration() {
        return stage.warn() + Math.round(stage.option("active-ticks")) + 12;
    }

    @Override
    public Fence fence(int t) {
        return Fence.circle(0, 0, YARD);
    }

    private float angle(int i, int t) {
        if (i == 0) return 0;
        float rate = (i <= 6 ? 0.011f : -0.006f) * clamp(stage.speed(), 0.75f, 1.4f);
        return angle0[i] + Math.max(0, t - stage.warn()) * rate;
    }

    private float x(int i, int t) {
        return sin(angle(i, t)) * ringOf[i];
    }

    private float z(int i, int t) {
        return cos(angle(i, t)) * ringOf[i];
    }

    private boolean under(int i, int t) {
        return t >= sinksAt[i] && t < sinksAt[i] + down;
    }

    /** Due to sink (or already sunk) at this tick. */
    private boolean doomed(int i, int t) {
        return t >= sinksAt[i] - CRACK && t < sinksAt[i] + down;
    }

    private boolean onFloe(float px, float pz, int t, float slack) {
        for (int i = 0; i < FLOES; i++) {
            if (!under(i, t) && length(px - x(i, t), pz - z(i, t)) <= size[i] + slack) return true;
        }
        return false;
    }

    /** The floe nearest a player that has not started to crack. */
    private int nearestSound(Actor a, int t, int except) {
        int best = -1;
        float far = Float.MAX_VALUE;
        for (int i = 0; i < FLOES; i++) {
            if (i == except || doomed(i, t)) continue;
            float d = length(a.pos.x - x(i, t + 10), a.pos.z - z(i, t + 10));
            if (d < far) {
                far = d;
                best = i;
            }
        }
        return best;
    }

    /** Every so often the floe someone is riding cracks, as long as there is another to go to. */
    private void schedule(int t, Frame f) {
        int since = t - stage.warn() - 8;
        if (since < 0 || since % interval != 0 || t > duration() - 12 - CRACK) return;
        Actor prey = stage.actors.get((since / interval) % stage.actors.size());
        int pick = -1;
        for (int i = 0; i < FLOES; i++) {
            if (!doomed(i, t) && length(prey.pos.x - x(i, t), prey.pos.z - z(i, t)) <= size[i] + 0.3f) pick = i;
        }
        if (pick < 0) {
            int from = stage.random.nextInt(FLOES);
            if (!doomed(from, t)) pick = from;
        }
        if (pick < 0) return;
        int near = 0;
        for (int i = 0; i < FLOES; i++) {
            if (i != pick && !doomed(i, t + CRACK)
                    && length(x(i, t + CRACK) - x(pick, t + CRACK), z(i, t + CRACK) - z(pick, t + CRACK)) < 6.2f) {
                near++;
            }
        }
        if (near < 2) return;
        sinksAt[pick] = t + CRACK;
        f.sound("block.glass.hit", x(pick, t), 0.3f, z(pick, t), 3f, 0.5f);
        f.sound("block.deepslate.break", x(pick, t), 0.3f, z(pick, t), 3f, 0.6f);
    }

    @Override
    protected void frame(int t, Frame f) {
        float rise = smooth(t / 20f);
        boolean wet = t >= stage.warn() && t < duration() - 12;
        schedule(t, f);
        f.bone(rim).at(0, -1.2f * (1 - rise), 0);
        f.bone(sea).at(0, -0.1f * (1 - rise), 0).scale(rise, 1, rise);
        for (int i = 0; i < FLOES; i++) {
            float x = x(i, t), z = z(i, t);
            float sunk = 0;
            if (t >= sinksAt[i]) sunk = smooth((t - sinksAt[i]) / 5f) - smooth((t - sinksAt[i] - down + 8) / 8f);
            float shake = t >= sinksAt[i] - CRACK && t < sinksAt[i] ? sin(t * 1.9) * 0.04f : 0;
            f.bone(floes[i]).at(x + shake, -1.3f * sunk - 0.3f * (1 - rise) + 0.03f * sin(t * 0.1 + i), z)
                    .rotY(angle(i, t)).scale(rise);
            Frame.State crack = f.bone(cracks[i]);
            if (t >= sinksAt[i] - CRACK && t < sinksAt[i]) {
                crack.at(x + shake, 0, z).scale(0.3f + 0.7f * smooth((t - sinksAt[i] + CRACK) / (float) CRACK));
                if (t % 5 == 0) f.sound("block.amethyst_block.hit", x, 0.2f, z, 2f, 0.5f + (t - sinksAt[i] + CRACK) / 40f);
            } else {
                crack.hide();
            }
            if (t == sinksAt[i]) {
                f.sound("entity.generic.splash", x, 0.2f, z, 3f, 0.6f);
                f.particle("SPLASH", x, 0.3f, z, 60, size[i]);
                shatter(f, x, 0.3f, z);
            }
            if (t == sinksAt[i] + down + 1) sinksAt[i] = Integer.MAX_VALUE;
        }
        if (t == 4) f.notice("The ice breaks up: stay on the floes!", 0x9FE8FF);
        if (t == stage.warn() - 8) f.sound("entity.dolphin.splash", 0, 0, 0, 4f, 0.5f);
        if (!wet) return;
        if (t % 5 == 0) {
            double a = stage.random.nextDouble() * Math.PI * 2;
            float r = stage.random.nextFloat() * YARD;
            f.particle("BUBBLE_POP", sin(a) * r, 0.15f, cos(a) * r, 6, 0.6f);
        }
        for (Actor actor : stage.actors) {
            if (actor.air < 0.2f && length(actor.pos.x, actor.pos.z) < YARD + 1
                    && !onFloe(actor.pos.x, actor.pos.z, t, 0.15f)) {
                f.hit(new Hit.Circle(actor.pos.x, actor.pos.z, 0.02f, 0, 0.2f));
                f.particle("SPLASH", actor.pos.x, 0.3f, actor.pos.z, 20, 0.4f);
                f.sound("entity.player.hurt_freeze", actor.pos.x, 1, actor.pos.z, 1.5f, 0.8f);
                chill(f, 6, actor.pos.x, actor.pos.z, 0.5f);
            }
        }
    }

    private final java.util.Map<java.util.UUID, Integer> goals = new java.util.HashMap<>();

    @Override
    public Coach coach(int t, Actor me) {
        Integer goal = goals.get(me.id);
        if (goal == null || doomed(goal, t)) {
            int here = 0;
            for (int i = 0; i < FLOES; i++) {
                if (length(me.pos.x - x(i, t), me.pos.z - z(i, t)) <= size[i] + 0.2f) here = i;
            }
            goal = goal == null && !doomed(here, t) ? Integer.valueOf(here) : Integer.valueOf(nearestSound(me, t, here));
            goals.put(me.id, goal);
        }
        int g = goal;
        if (g < 0) return Coach.NONE;
        float gx = x(g, t + 4), gz = z(g, t + 4);
        Coach coach = Coach.run(gx, gz, "Stay on the floes; leave the cracked ones");
        float dx = gx - me.pos.x, dz = gz - me.pos.z;
        float d = length(dx, dz);
        if (me.air <= 0.001f && d > 0.3f) {
            for (float step : new float[]{0.28f, 0.55f}) {
                float nx = me.pos.x + dx / d * Math.min(d, step), nz = me.pos.z + dz / d * Math.min(d, step);
                if (!onFloe(nx, nz, t + 1, 0.05f)) {
                    coach = coach.andJump();
                    break;
                }
            }
        }
        return coach;
    }
}
