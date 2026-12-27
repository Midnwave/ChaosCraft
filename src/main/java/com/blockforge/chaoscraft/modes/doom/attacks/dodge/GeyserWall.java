package com.blockforge.chaoscraft.modes.doom.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;

/**
 * Walls of fire too tall to jump roll across the arena. Steam vents crack open in their path: stand
 * on a live one and it throws you over. The smoking black vent is dead.
 */
public class GeyserWall extends DoomScript {
    private static final float HALF = 9;
    private static final float FAR = 16;
    /** Peaks under 3 blocks, so landing never costs health. */
    private static final float THROW = 0.65f;

    private Bone wall;
    private final Bone[] vents = new Bone[3];
    private final Bone[] jets = new Bone[2];
    private int[] sides;
    private float[][][] spots;

    @Override
    protected void build() {
        int walls = Math.round(stage.option("walls"));
        sides = new int[walls];
        spots = new float[walls][][];
        for (int w = 0; w < walls; w++) {
            sides[w] = stage.random.nextInt(4);
            while (w > 0 && sides[w] == sides[w - 1]) sides[w] = stage.random.nextInt(4);
        }
        wall = bone();
        for (int i = 0; i < 16; i++) {
            float x = -11.25f + i * 1.5f;
            wall.add(Kit.block("magma_block", x, 0.45f, 0, 1.5f, 0.9f, 0.8f));
            wall.add(Kit.block("orange_stained_glass", x, 1.35f, 0, 1.4f, 1.3f, 0.7f));
            wall.add(Kit.block(i % 3 == 0 ? "shroomlight" : "red_stained_glass", x + (i % 2) * 0.3f, 2.1f + (i % 3) * 0.08f, 0,
                    0.7f, 0.45f, 0.5f).rotY(i));
        }
        for (int i = 0; i < 3; i++) {
            Bone vent = bone();
            boolean live = i < 2;
            for (int k = 0; k < 6; k++) {
                double a = Kit.TAU * k / 6;
                vent.add(Kit.block(live ? "polished_diorite" : "blackstone", sin(a) * 0.95f, 0.18f, cos(a) * 0.95f, 0.9f, 0.36f, 0.45f).rotY(a));
            }
            vent.add(Kit.block(live ? "sea_lantern" : "coal_block", 0, 0.08f, 0, 1.3f, 0.16f, 1.3f));
            if (live) vent.add(Kit.block("light_blue_stained_glass", 0, 0.2f, 0, 0.8f, 0.3f, 0.8f).rotY(0.78));
            vents[i] = vent;
        }
        for (int i = 0; i < 2; i++) {
            jets[i] = bone();
            jets[i].add(Kit.block("white_stained_glass", 0, 1.2f, 0, 1.0f, 2.4f, 1.0f));
            jets[i].add(Kit.block("light_blue_stained_glass", 0, 2.6f, 0, 1.3f, 0.6f, 1.3f).rotY(0.78));
        }
        rail(fence(0));
    }

    @Override
    public Fence fence(int t) {
        return Fence.box(0, 0, HALF, HALF);
    }

    private float speed() {
        return Math.max(0.36f, Math.min(0.55f, stage.option("wall-speed") * stage.speed()));
    }

    private int apart() {
        return ticks(88);
    }

    private int starts(int w) {
        return Math.max(1, stage.warn() - 10) + w * apart();
    }

    private int ends(int w) {
        return starts(w) + (int) Math.ceil((FAR + 11) / speed());
    }

    @Override
    public int duration() {
        return ends(sides.length - 1) + 12;
    }

    private float[] toward(int w) {
        float a = sides[w] * Kit.PI / 2;
        return new float[]{sin(a), cos(a)};
    }

    private float along(int w, int t) {
        return FAR - (t - starts(w)) * speed();
    }

    /** When the wall of a round reaches a spot. */
    private int arrives(int w, float[] spot) {
        float[] d = toward(w);
        return starts(w) + Math.round((FAR - (spot[0] * d[0] + spot[1] * d[1])) / speed());
    }

    private void open(int w) {
        float[] d = toward(w);
        spots[w] = new float[3][];
        float px = stage.target.pos.x, pz = stage.target.pos.z;
        for (int i = 0; i < 3; i++) {
            float[] best = null;
            for (int tries = 0; tries < 60; tries++) {
                double a = stage.random.nextDouble() * Kit.TAU;
                // Live vents a short run off, the dud closer and tempting
                float far = i == 2 ? 2.4f + stage.random.nextFloat() : 3.5f + stage.random.nextFloat() * 2;
                float[] p = {px + sin(a) * far, pz + cos(a) * far};
                if (Math.abs(p[0]) > 6.5f || Math.abs(p[1]) > 6.5f || Math.hypot(p[0], p[1]) < 2.4) continue;
                // A live vent must be one you can get to before it blows
                if (i < 2 && (arrives(w, p) - 8 - starts(w)) * 0.22f < far + 0.6f) continue;
                boolean clear = true;
                for (int j = 0; j < i; j++) clear &= Math.hypot(p[0] - spots[w][j][0], p[1] - spots[w][j][1]) > 3.2;
                best = p;
                if (clear) break;
            }
            if (best == null || i < 2 && (arrives(w, best) - 8 - starts(w)) * 0.22f < Math.hypot(best[0] - px, best[1] - pz)) {
                // Straight away from the wall is always in time
                float a = sides[w] * Kit.PI / 2 + Kit.PI + (i == 0 ? -0.5f : i == 1 ? 0.5f : 0);
                best = Kit.within(px + sin(a) * 4, pz + cos(a) * 4, 0, 0, 7.5f);
            }
            spots[w][i] = best;
        }
    }

    @Override
    protected void draw(int t, Frame f) {
        int w = 0;
        while (w < sides.length - 1 && t >= starts(w + 1)) w++;
        if (t == starts(w)) {
            open(w);
            float[] d = toward(w);
            sound(f, "entity.blaze.shoot", d[0] * 10, d[1] * 10, 4f, 0.5f);
            sound(f, "block.lava.ambient", d[0] * 10, d[1] * 10, 4f, 0.5f);
            f.notice(w == 0 ? "Stand on a live vent!" : "Another wall!", 0xFF8833);
        }
        float[] d = toward(w);
        float heading = sides[w] * Kit.PI / 2;
        float pos = along(w, t);
        boolean rolling = t >= starts(w) && t <= ends(w);
        Frame.State fire = put(f, wall, d[0] * pos, 0, d[1] * pos).rotY(heading);
        if (!rolling) fire.hide();
        if (rolling) {
            fire.scale(1, smooth((t - starts(w)) / 8f), 1);
            f.hit(new Hit.Rect(d[0] * pos, d[1] * pos, 12, 0.5f, heading, 0, 2.35f));
            if (t % 4 == 0) f.warn(new Hit.Rect(d[0] * (pos - 4), d[1] * (pos - 4), 9, 0.5f, heading, 0, 2.35f), 0xFF5500);
            for (float x = -9; x <= 9; x += 3) {
                if (t % 2 == 0) {
                    burst(f, "FLAME", d[0] * pos + d[1] * x, 1.6f, d[1] * pos - d[0] * x, 4, 0.7f);
                }
            }
            if (t % 8 == 0) sound(f, "block.fire.ambient", d[0] * pos, d[1] * pos, 4f, 0.6f);
        }
        for (int i = 0; i < 3; i++) {
            Frame.State vent = put(f, vents[i], 0, 0, 0);
            Frame.State jet = i < 2 ? put(f, jets[i], 0, 0, 0) : null;
            if (spots[w] == null) {
                vent.hide();
                if (jet != null) jet.hide();
                continue;
            }
            float[] spot = spots[w][i];
            vent.pos.set(spot[0], ground, spot[1]);
            vent.scale(smooth((t - starts(w)) / 6f));
            int due = arrives(w, spot);
            if (jet == null) {
                if (t % 3 == 0) burst(f, "LARGE_SMOKE", spot[0], 0.5f, spot[1], 2, 0.3f);
                continue;
            }
            // Steam builds, then the vent blows just ahead of the wall
            int blows = due - 8;
            if (t < blows && t % Math.max(2, (blows - t) / 4) == 0) {
                burst(f, "CLOUD", spot[0], 0.4f, spot[1], 2, 0.3f);
                if (blows - t < 16) sound(f, "block.lava.extinguish", spot[0], spot[1], 1f, 1.6f);
            }
            jet.pos.set(spot[0], ground, spot[1]);
            int since = t - blows;
            if (since < 0 || since > 9) jet.hide();
            else jet.scale(1, Math.min(1, (since + 1) / 3f), 1);
            if (since == 0 || since == 1) {
                f.push(spot[0], spot[1], 1.15f, 0, THROW, 0);
                if (since == 0) {
                    sound(f, "entity.breeze.wind_burst", spot[0], spot[1], 3f, 0.6f);
                    sound(f, "entity.firework_rocket.blast", spot[0], spot[1], 2f, 0.6f);
                    burst(f, "CLOUD", spot[0], 1, spot[1], 40, 0.8f);
                }
            }
        }
    }

    @Override
    public Coach coach(int t, Actor me) {
        for (int w = 0; w < sides.length; w++) {
            if (spots[w] == null || t > ends(w)) continue;
            float[] best = null;
            float near = 1e9f;
            for (int i = 0; i < 2; i++) {
                int due = arrives(w, spots[w][i]);
                if (t > due + 3) continue;
                float away = me.distanceXZ(spots[w][i][0], spots[w][i][1]);
                boolean reachable = (due - 8 - t) * 0.26f >= away - 0.4f;
                boolean flying = me.air > 0.3f;
                if (away < near && (reachable || flying || away < 0.5f)) {
                    near = away;
                    best = spots[w][i];
                }
            }
            if (best == null) continue;
            return Coach.run(best[0], best[1], "Onto the vent!");
        }
        return Coach.NONE;
    }

    @Override
    public int immunityTicks() {
        return 16;
    }
}
