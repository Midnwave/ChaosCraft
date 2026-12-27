package com.blockforge.chaoscraft.modes.doom.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;
import org.joml.Vector3f;

/**
 * Wreckage rains down, then the warhead goes off on one side. Only a slab between you and the blast
 * saves you: watch which side the bomb hangs over, then pick the wreck on that side of you.
 */
public class GroundZero extends DoomScript {
    private static final float EYE = 22;
    private static final float TALL = 3.2f;

    private final Bone[] wrecks = new Bone[3];
    private final Bone[] marks = new Bone[3];
    private Bone bomb, pillar, cap, front;
    private double[] sides;
    private float[][][] spots;

    @Override
    protected void build() {
        int rounds = Math.round(stage.option("rounds"));
        sides = new double[rounds];
        spots = new float[rounds][][];
        sides[0] = stage.random.nextDouble() * Kit.TAU;
        for (int r = 1; r < rounds; r++) sides[r] = sides[r - 1] + 1.6 + stage.random.nextDouble() * 3;
        float wide = stage.option("wreck-width");
        String[][] looks = {{"iron_block", "red_concrete"}, {"deepslate_bricks", "cracked_deepslate_bricks"},
                {"polished_blackstone_bricks", "yellow_concrete"}};
        for (int i = 0; i < 3; i++) {
            Bone wreck = bone();
            wreck.add(Kit.block(looks[i][0], 0, TALL / 2, 0, wide, TALL, 0.8f));
            wreck.add(Kit.block(looks[i][1], 0, TALL * 0.7f, 0, wide + 0.1f, 0.35f, 0.9f));
            wreck.add(Kit.block(looks[i][0], wide * 0.3f, TALL + 0.3f, 0, wide * 0.3f, 0.7f, 0.6f).rotZ(0.3));
            wreck.add(Kit.block("polished_basalt[axis=x]", 0, 0.25f, 0.55f, wide * 1.1f, 0.5f, 0.5f).rotY(0.12));
            wreck.add(Kit.block("magma_block", -wide * 0.3f, 0.2f, -0.6f, 0.7f, 0.4f, 0.5f).rotY(0.6));
            wrecks[i] = wreck;
            Bone mark = bone();
            mark.add(Kit.block("black_stained_glass", 0, 0.05f, 0, 3.6f, 0.06f, 3.6f));
            mark.add(Kit.block("black_stained_glass", 0, 0.055f, 0, 3.6f, 0.06f, 3.6f).rotY(Math.PI / 4));
            marks[i] = mark;
        }
        bomb = bone();
        bomb.add(Kit.block("netherite_block", 0, 0, 0, 2, 4, 2));
        bomb.add(Kit.block("netherite_block", 0, 0, 0, 1.98f, 3.98f, 1.98f).rotY(Math.PI / 4));
        bomb.add(Kit.block("yellow_concrete", 0, 0.4f, 0, 2.3f, 0.5f, 2.3f));
        bomb.add(Kit.block("iron_block", 0, 2.6f, 0, 2.8f, 1.2f, 0.25f));
        bomb.add(Kit.block("iron_block", 0, 2.6f, 0, 0.25f, 1.2f, 2.8f));
        bomb.add(Kit.block("redstone_block", 0, -2.3f, 0, 0.9f, 0.7f, 0.9f));
        pillar = bone();
        for (int i = 0; i < 6; i++) {
            pillar.add(Kit.block(i % 2 == 0 ? "orange_stained_glass" : "brown_concrete_powder", 0, 1 + i * 2, 0, 3, 2, 3).rotY(i * 0.6));
        }
        cap = bone();
        Kit.ball(cap, "magma_block", 3.6f, 0);
        for (int i = 0; i < 10; i++) {
            double a = Kit.TAU * i / 10;
            cap.add(Kit.block("light_gray_concrete_powder", sin(a) * 4, -0.4f, cos(a) * 4, 2.6f, 2.0f, 2.6f).rotY(a));
        }
        front = bone();
        for (int i = -7; i <= 7; i++) {
            front.add(Kit.block(i % 2 == 0 ? "orange_stained_glass" : "yellow_stained_glass", i * 1.6f, 1.6f, -Math.abs(i) * 0.12f, 1.6f, 3.2f, 0.5f));
        }
        rail(fence(0));
    }

    @Override
    public Fence fence(int t) {
        return Fence.circle(0, 0, 10);
    }

    private int starts(int r) {
        return Math.max(1, stage.warn() - ticks(34)) + r * (ticks(26) + ticks(46) + ticks(22));
    }

    private int lands(int r) {
        return starts(r) + ticks(26);
    }

    private int flash(int r) {
        return lands(r) + ticks(46);
    }

    @Override
    public int duration() {
        return flash(sides.length - 1) + 30;
    }

    private int current(int t) {
        int r = 0;
        while (r < sides.length - 1 && t >= starts(r + 1)) r++;
        return r;
    }

    @Override
    public boolean givesCover(Bone bone) {
        for (Bone wreck : wrecks) if (wreck == bone) return true;
        return false;
    }

    /** Three wrecks round wherever you are: two that will lie between you and the blast, one behind. */
    private void scatter(int r) {
        spots[r] = new float[3][];
        float px = stage.target.pos.x, pz = stage.target.pos.z;
        float[] middle = Kit.within(px, pz, 0, 0, 4);
        double[] turns = {0.95, -0.95, Math.PI};
        for (int i = 0; i < 3; i++) {
            double a = sides[r] + turns[i] + (stage.random.nextDouble() - 0.5) * 0.3;
            spots[r][i] = Kit.within(middle[0] + sin(a) * 4.6f, middle[1] + cos(a) * 4.6f, 0, 0, 7.6f);
        }
    }

    @Override
    protected void draw(int t, Frame f) {
        int r = current(t);
        if (t == starts(r)) {
            scatter(r);
            sound(f, "entity.firework_rocket.launch", 0, 0, 3f, 0.4f);
            if (r == 0) f.notice("Hide behind wreckage from the flash!", 0xFFAA33);
        }
        double side = sides[r];
        float dx = sin(side), dz = cos(side);
        for (int i = 0; i < 3; i++) {
            Frame.State wreck = put(f, wrecks[i], 0, 0, 0);
            Frame.State mark = put(f, marks[i], 0, 0, 0);
            if (spots[r] == null) {
                wreck.hide();
                mark.hide();
                continue;
            }
            float x = spots[r][i][0], z = spots[r][i][1];
            float u = clamp01((t - starts(r)) / (float) (lands(r) - starts(r)));
            boolean leaving = r + 1 < sides.length && t > starts(r + 1) - 8;
            wreck.pos.set(x, ground + 16 * (1 - u * u) - (leaving ? (t - starts(r + 1) + 8) * 0.4f : 0), z);
            // Each slab turns to face the blast it will have to stop
            wreck.rotY(side).rotZ((1 - u) * 2.5);
            mark.pos.set(x, ground, z);
            mark.scale(0.3f + 0.7f * u);
            if (t >= lands(r)) mark.hide();
            if (t >= starts(r) && t < lands(r) && t % 3 == 0) burst(f, "FLAME", x, 16 * (1 - u * u) + 2, z, 6, 0.6f);
            if (t >= lands(r) && t < lands(r) + 2) f.hit(new Hit.Circle(x, z, 2.1f, 0, 3));
            if (t == lands(r)) {
                sound(f, "block.anvil.land", x, z, 3f, 0.5f);
                burst(f, "EXPLOSION", x, 0.4f, z, 4, 1.2f);
                burst(f, "CAMPFIRE_COSY_SMOKE", x, 0.3f, z, 12, 1.4f);
            }
            if (t < lands(r) && t % 4 == 0) f.warn(new Hit.Circle(x, z, 2.1f, 0, 3), 0xFFCC22);
        }

        int blast = flash(r);
        float ex = dx * EYE, ez = dz * EYE;
        boolean coming = t >= lands(r) && t < blast;
        float fall = clamp01((t - lands(r)) / (float) (blast - lands(r)));
        Frame.State shell = put(f, bomb, ex, 3 + 24 * (1 - fall), ez).rotY(t * 0.1);
        if (!coming) shell.hide();
        if (coming) {
            if (t % 3 == 0) {
                for (int i = 1; i < 9; i++) dust(f, 0xFF2222, dx * i * 1.2f, 0.25f, dz * i * 1.2f, 1, 0.1f, 2f);
                burst(f, "LARGE_SMOKE", ex, 5 + 24 * (1 - fall), ez, 6, 0.6f);
            }
            int left = blast - t;
            if (t % Math.max(3, left / 5) == 0) sound(f, "block.note_block.bit", dx * 7, dz * 7, 3f, left > 16 ? 0.8f : 1.5f);
        }
        if (t == blast) {
            f.hit(new Hit.Gaze(new Vector3f(ex, 5 + ground, ez), 0, 0, 16));
            sound(f, "entity.generic.explode", dx * 8, dz * 8, 4f, 0.4f);
            sound(f, "entity.lightning_bolt.thunder", 0, 0, 4f, 0.5f);
            sound(f, "entity.warden.sonic_boom", 0, 0, 2f, 0.5f);
            burst(f, "EXPLOSION_EMITTER", ex, 3, ez, 6, 3);
            burst(f, "FLASH", dx * 9, 4, dz * 9, 3, 2);
        }
        int after = t - blast;
        boolean cloud = after >= 0 && after < 26;
        float grow = clamp01(after / 20f);
        Frame.State stem = put(f, pillar, ex, -4 * (1 - grow), ez).scale(1 + grow * 0.3f, 0.4f + grow * 0.6f, 1 + grow * 0.3f);
        Frame.State top = put(f, cap, ex, 3 + grow * 11, ez).scale(0.5f + grow).rotY(t * 0.03);
        if (!cloud) {
            stem.hide();
            top.hide();
        }
        Frame.State wall = put(f, front, ex - dx * after * 3f, 0, ez - dz * after * 3f).rotY(side);
        if (after < 1 || after > 14) wall.hide();
    }

    @Override
    public Coach coach(int t, Actor me) {
        int r = current(t);
        if (spots[r] == null || t > flash(r)) return Coach.NONE;
        double side = sides[r];
        float dx = sin(side), dz = cos(side);
        float[] best = null;
        float near = 1e9f;
        for (int i = 0; i < 3; i++) {
            // The shadow of a wreck is on its far side from the blast
            float x = spots[r][i][0] - dx * 1.5f, z = spots[r][i][1] - dz * 1.5f;
            if (Math.hypot(x, z) > 9.6) continue;
            float away = me.distanceXZ(x, z);
            if (away < near) {
                near = away;
                best = new float[]{x, z};
            }
        }
        if (best == null) return Coach.NONE;
        if (t < lands(r) + 2) {
            // Do not get under one that is still falling
            for (float[] spot : spots[r]) {
                float away = me.distanceXZ(spot[0], spot[1]);
                if (away < 2.9f && t > starts(r)) {
                    float ux = away < 0.05f ? 1 : (me.pos.x - spot[0]) / away;
                    float uz = away < 0.05f ? 0 : (me.pos.z - spot[1]) / away;
                    return Coach.run(spot[0] + ux * 3.2f, spot[1] + uz * 3.2f, "Out from under it!");
                }
            }
            return Coach.NONE.saying("Watch where they land");
        }
        return Coach.run(best[0], best[1], "Get behind the wreck!");
    }

    @Override
    public int immunityTicks() {
        return 14;
    }
}
