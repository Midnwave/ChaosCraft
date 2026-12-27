package com.blockforge.chaoscraft.modes.doom.attacks.unique;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.doom.attacks.display.DoomFree;

import java.util.ArrayList;
import java.util.List;

import static com.blockforge.chaoscraft.modes.doom.attacks.display.DoomParts.*;

/**
 * The floor boils over with scalding ash and only floating pumice will bear you. A stone you stand on
 * too long goes under, so keep hopping, and clear the rings that sweep in. The blue stone cools.
 */
class PumiceStones extends DoomFree {
    private static final float YARD = 9.6f;
    private static final float SPACE = 3.0f;
    private static final float ON = 1.75f;

    private final List<float[]> spots = new ArrayList<>();
    private Bone[] stones;
    private Bone slurry;
    private int[] load, down;
    private int blue;
    private boolean drunk;

    @Override
    protected void build() {
        float turn = stage.random.nextFloat() * TAU;
        float row = SPACE * sin(PI / 3);
        for (int j = -4; j <= 4; j++) {
            for (int i = -5; i <= 5; i++) {
                float x = i * SPACE + (j % 2 == 0 ? 0 : SPACE / 2), z = j * row;
                if (Math.hypot(x, z) > 9.2f) continue;
                spots.add(new float[]{x * cos(turn) + z * sin(turn), -x * sin(turn) + z * cos(turn)});
            }
        }
        List<Integer> far = new ArrayList<>();
        for (int i = 0; i < spots.size(); i++) {
            double d = Math.hypot(spots.get(i)[0], spots.get(i)[1]);
            if (d > 4 && d < 8) far.add(i);
        }
        blue = far.get(stage.random.nextInt(far.size()));
        stones = new Bone[spots.size()];
        load = new int[spots.size()];
        down = new int[spots.size()];
        java.util.Arrays.fill(down, -1);
        for (int i = 0; i < stones.length; i++) {
            stones[i] = bone();
            String main = i == blue ? "blue_ice" : "tuff";
            String top = i == blue ? "light_blue_concrete_powder" : "andesite";
            add(stones[i], Shapes.disc(main, 1.35f, 0.24f, 0.14f, 2));
            stones[i].add(block(top, 0, 0.27f, 0, 1.3f, 0.06f, 1.3f).rotY(i));
        }
        slurry = bone();
        add(slurry, Shapes.disc("gray_stained_glass", 10.2f, 0.06f, 0.05f, 4));
        rail(fence(0));
    }

    @Override
    public Fence fence(int t) {
        return Fence.circle(0, 0, YARD);
    }

    private int rises() {
        return stage.warn() + 20;
    }

    private int ends() {
        return rises() + Math.round(stage.option("flood-ticks"));
    }

    @Override
    public int duration() {
        return ends() + 30;
    }

    private int bears() {
        return Math.max(20, ticks(stage.option("sink-ticks")));
    }

    private int surfaces() {
        return Math.max(60, ticks(stage.option("surface-ticks")));
    }

    private int every() {
        return Math.max(44, ticks(stage.option("ring-every")));
    }

    /** The rings come in from the rim, so you always see them coming. */
    private List<Hit> rings(int t) {
        List<Hit> hits = new ArrayList<>();
        float v = Brands.limit(0.32f * stage.speed(), 0.28f, 0.45f);
        for (int s = rises() + 30; s < ends() - 30; s += every()) {
            float radius = 11 - (t - s) * v;
            if (t >= s && radius > 0.2f) hits.add(new Hit.Ring(0, 0, radius, 0.6f, 0, 0.6f));
        }
        return hits;
    }

    private boolean up(int i) {
        return down[i] < 0;
    }

    /** The stone that is bearing someone at this spot, or -1. */
    private int under(float x, float z) {
        int best = -1;
        double nearest = ON;
        for (int i = 0; i < spots.size(); i++) {
            double d = Math.hypot(x - spots.get(i)[0], z - spots.get(i)[1]);
            if (up(i) && d <= nearest) {
                nearest = d;
                best = i;
            }
        }
        return best;
    }

    /** Whether there is stone underfoot all the way there. */
    private boolean bridged(float x, float z, float[] to) {
        for (int k = 1; k <= 10; k++) {
            if (under(lerp(x, to[0], k / 10f), lerp(z, to[1], k / 10f)) < 0) return false;
        }
        return true;
    }

    @Override
    protected void draw(int t, Frame f) {
        if (t == 3)f.notice("Onto the pumice! It sinks if you linger", 0xFFAA33);
        boolean flooded = t >= rises() && t < ends();
        float tide = smooth((t - stage.warn()) / 20f) * (1 - smooth((t - ends()) / 14f));
        Frame.State sea = f.bone(slurry).at(0, -0.1f * (1 - tide), 0);
        if (t < stage.warn() || tide <= 0) sea.hide();

        if (flooded) {
            boolean[] stood = new boolean[spots.size()];
            for (Actor actor : stage.actors) {
                if (actor.distanceXZ(0, 0) > 20 || actor.air >= 0.45f) continue;
                int i = under(actor.pos.x, actor.pos.z);
                if (i < 0) {
                    Brands.burn(f, actor);
                    continue;
                }
                stood[i] = true;
                if (i == blue && !drunk) {
                    drunk = true;
                    stage.release(actor);
                    Brands.hiss(f, spots.get(i)[0], 1, spots.get(i)[1]);
                }
            }
            for (int i = 0; i < stood.length; i++) {
                if (stood[i]) load[i] += i == blue ? 2 : 1;
                // Left alone, a stone slowly rides back up
                else if (up(i) && load[i] > 0 && t % 4 == 0) load[i]--;
                if (up(i) && load[i] >= bears()) {
                    down[i] = t;
                    f.sound("entity.player.splash", spots.get(i)[0], 0.5f, spots.get(i)[1], 3f, 0.6f);
                    f.particle("LARGE_SMOKE", spots.get(i)[0], 0.3f, spots.get(i)[1], 10, 0.6f);
                }
            }
        }
        float rise = smooth((t - 4) / 20f);
        for (int i = 0; i < stones.length; i++) {
            if (!up(i) && t - down[i] >= surfaces()) {
                down[i] = -1;
                load[i] = 0;
            }
            float worn = clamp01(load[i] / (float) bears());
            float sunk = up(i) ? 0.12f * worn : Math.min(0.9f, 0.3f + (t - down[i]) * 0.05f);
            Frame.State stone = f.bone(stones[i]).at(spots.get(i)[0], -0.6f * (1 - rise) - sunk, spots.get(i)[1]);
            // A stone about to go shudders
            if (up(i) && worn > 0.55f) stone.rotZ(sin(t * 2.3) * 0.06).rotX(cos(t * 1.9) * 0.06);
            if (!up(i) && t - down[i] > 8) stone.hide();
            if (up(i) && worn > 0.55f && t % 3 == 0) f.particle("BUBBLE_POP", spots.get(i)[0], 0.4f, spots.get(i)[1], 6, 0.9f);
        }
        List<Hit> now = rings(t);
        if (t < ends()) {
            now.forEach(f::hit);
            for (Hit hit : now) {
                if (hit instanceof Hit.Ring r && t % 2 == 0) {
                    halo(f, 0xFF7722, 0, 0, r.radius(), 0.45f, Math.min(48, Math.round(r.radius() * 5)));
                }
            }
        }
        if (flooded && t % 3 == 0) {
            for (int i = 0; i < 6; i++) {
                double a = stage.random.nextDouble() * TAU;
                float r = (float) Math.sqrt(stage.random.nextFloat()) * YARD;
                f.particle("LARGE_SMOKE", sin(a) * r, 0.2f, cos(a) * r, 1, 0.2f);
                f.particle("LAVA", -sin(a) * r, 0.2f, -cos(a) * r, 1, 0.1f);
            }
        }
        if (flooded && t % 40 == 0) f.sound("block.bubble_column.upwards_inside", 0, 1, 0, 4f, 0.5f);
        if (t == ends()) Brands.hiss(f, 0, 1, 0);
    }

    @Override
    public Coach coach(int t, Actor me) {
        if (t >= ends() || t < stage.warn() - 10) return Coach.NONE;
        int here = under(me.pos.x, me.pos.z);
        float gx = me.pos.x, gz = me.pos.z;
        String tip = "Stay on the stone";
        boolean move = here < 0 || (t >= rises() && load[here] >= bears() - 14);
        if (move) {
            int best = -1;
            float score = Float.MAX_VALUE;
            for (int i = 0; i < spots.size(); i++) {
                if (!up(i) || i == here || i == blue || Math.hypot(spots.get(i)[0], spots.get(i)[1]) > YARD - 0.4f) continue;
                // The nearest sound one: never back onto a worn one, and never a way over a gap
                float worn = load[i] / (float) bears();
                float s = me.distanceXZ(spots.get(i)[0], spots.get(i)[1]) + 8 * worn + (worn > 0.45f ? 20 : 0)
                        + (bridged(me.pos.x, me.pos.z, spots.get(i)) ? 0 : 100);
                if (s < score) {
                    score = s;
                    best = i;
                }
            }
            if (best >= 0) {
                gx = spots.get(best)[0];
                gz = spots.get(best)[1];
                tip = "Next stone!";
            }
        } else {
            gx = spots.get(here)[0];
            gz = spots.get(here)[1];
        }
        // Plant your feet as a ring arrives: hopping along with one is how you land in it
        float out = me.distanceXZ(0, 0);
        for (Hit hit : rings(t)) {
            if (hit instanceof Hit.Ring ring && here >= 0 && load[here] < bears() - 8
                    && ring.radius() - out > -1.8f && ring.radius() - out < 1.6f) {
                gx = me.pos.x;
                gz = me.pos.z;
            }
        }
        Coach coach = Coach.run(gx, gz, tip);
        if (me.air > 0.001f) return coach;
        // Jump as a ring is about to arrive
        List<Hit> before = rings(t);
        for (int k = 1; k <= 2; k++) {
            List<Hit> next = rings(t + k);
            Hit[] earlier = HitMath.pair(next, before);
            float far = me.distanceXZ(gx, gz);
            float step = far > 1e-3f ? Math.min(Sim.SPRINT * k, far) / far : 0;
            Actor probe = new Actor(me.id);
            probe.pos.set(me.pos.x + (gx - me.pos.x) * step, 0, me.pos.z + (gz - me.pos.z) * step);
            for (int i = 0; i < next.size(); i++) {
                if (HitMath.touches(next.get(i), earlier[i], probe, List.of())) return coach.andJump();
            }
            before = next;
        }
        return coach;
    }
}
