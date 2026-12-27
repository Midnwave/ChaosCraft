package com.blockforge.chaoscraft.modes.fluffy.attacks.unique;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.fluffy.attacks.dodge.FluffyShapes;

/**
 * Walls of jelly far too tall to jump. The only way over is a hiccup big enough to throw you, and only
 * the one bottle that is still fizzing can give it: stand on it when it goes off.
 */
final class FizzLift extends DodgeScript {
    private static final float YARD = 11;
    private static final float TALL = 2.0f;
    /** A rise of just under three blocks, so coming down again never hurts. */
    private static final float LAUNCH = 0.68f;
    private static final int PADS = 3;

    private Bone wall, fizzy;
    private final Bone[] flat = new Bone[PADS - 1];
    private int[] starts, arrives;
    private float[] dirs;
    private float[][][] pads;
    private float pace;
    private int waves;

    @Override
    protected void build() {
        rail(Fence.circle(0, 0, YARD));
        waves = Math.round(stage.option("walls"));
        pace = 0.3f * stage.speed();
        int lead = Math.max(46, Math.round(stage.option("fizz-ticks") / stage.speed()));
        starts = new int[waves + 1];
        arrives = new int[waves];
        dirs = new float[waves];
        pads = new float[waves][PADS][];
        starts[0] = stage.warn() - 6;
        for (int w = 0; w < waves; w++) {
            dirs[w] = stage.random.nextFloat() * 6.28f;
            float turn = stage.random.nextFloat() * 6.28f;
            // The first is the one that still fizzes
            for (int p = 0; p < PADS; p++) {
                float a = turn + p * 6.2832f / PADS;
                float far = 5 + stage.random.nextFloat() * 1.5f;
                pads[w][p] = new float[]{sin(a) * far, cos(a) * far};
            }
            arrives[w] = starts[w] + lead + 14;
            float along = pads[w][0][0] * sin(dirs[w]) + pads[w][0][1] * cos(dirs[w]);
            starts[w + 1] = arrives[w] + (int) ((YARD + 1 - along) / pace) + 6;
        }

        wall = bone();
        String[] jelly = {"pink_stained_glass", "lime_stained_glass", "orange_stained_glass", "magenta_stained_glass"};
        for (int i = 0; i < 12; i++) {
            FluffyShapes.add(wall, jelly[i % jelly.length], (i - 5.5f) * 2, TALL / 2, 0, 2, TALL, 0.8f);
        }
        for (int i = -2; i <= 2; i += 4) {
            for (int side = -1; side <= 1; side += 2) {
                FluffyShapes.add(wall, "black_concrete", i + side * 0.5f, 1.5f, 0.45f, 0.3f, 0.45f, 0.1f);
            }
            FluffyShapes.add(wall, "black_concrete", i, 0.8f, 0.45f, 0.9f, 0.18f, 0.1f);
        }
        fizzy = bone();
        float r = 1.3f * stage.size();
        FluffyShapes.disc(fizzy, "magenta_concrete", 0, 0.12f, 0, r, 0.2f);
        FluffyShapes.disc(fizzy, "pearlescent_froglight", 0, 0.24f, 0, r * 0.6f, 0.1f);
        FluffyShapes.add(fizzy, "green_stained_glass", 0, 0.9f, 0, 0.6f, 1.2f, 0.6f);
        FluffyShapes.add(fizzy, "red_concrete", 0, 1.65f, 0, 0.35f, 0.3f, 0.35f);
        for (int i = 0; i < flat.length; i++) {
            flat[i] = bone();
            FluffyShapes.disc(flat[i], "light_gray_concrete", 0, 0.08f, 0, r, 0.14f);
            flat[i].add(FluffyShapes.box("green_stained_glass", 0, 0.45f, 0, 0.6f, 1.2f, 0.6f).rotZ(Math.PI / 2));
        }
    }

    @Override
    public int duration() {
        return starts[waves] + 16;
    }

    @Override
    public Fence fence(int t) {
        return Fence.circle(0, 0, YARD);
    }

    private int wave(int t) {
        for (int w = 0; w < waves; w++) {
            if (t < starts[w + 1]) return t >= starts[w] ? w : -1;
        }
        return -1;
    }

    @Override
    protected void frame(int t, Frame f) {
        int w = wave(t);
        if (w < 0) {
            f.bone(wall).hide();
            f.bone(fizzy).hide();
            for (Bone b : flat) f.bone(b).hide();
            return;
        }
        float grow = smooth((t - starts[w]) / 8f);
        float[] live = pads[w][0];
        f.bone(fizzy).at(live[0], 0, live[1]).scale(1, grow, 1).rotY(t * 0.1);
        for (int i = 0; i < flat.length; i++) {
            f.bone(flat[i]).at(pads[w][i + 1][0], 0, pads[w][i + 1][1]).scale(1, grow, 1).rotY(i);
        }
        // Early enough that you are at the top as the wall goes under you
        int fire = arrives[w] - 9;
        if (t < fire && t % 2 == 0) {
            f.particle("BUBBLE_POP", live[0], 1.8f + (t % 10) * 0.12f, live[1], 5, 0.4f);
            f.dust(0xFF3FD0, live[0], 0.6f, live[1], 4, 1.0f, 1.4f);
        }
        if (t == starts[w] + 2) f.sound("block.bubble_column.upwards_ambient", live[0], 1, live[1], 4f, 1.6f);
        if (t < fire && fire - t <= 20 && (fire - t) % 5 == 0) {
            f.sound("block.note_block.hat", live[0], 1, live[1], 4f, 2f - (fire - t) / 25f);
        }
        if (t == fire) {
            Hics.hic(f, live[0], 1, live[1]);
            f.sound("entity.firework_rocket.launch", live[0], 1, live[1], 3f, 1.6f);
            f.particle("SPLASH", live[0], 0.8f, live[1], 80, 1.0f);
            f.particle("CLOUD", live[0], 0.4f, live[1], 20, 0.7f);
            for (Actor actor : stage.actors) {
                if (actor.distanceXZ(live[0], live[1]) > 1.4f * stage.size()) continue;
                f.push(actor.pos.x, actor.pos.z, 0.1f, 0, LAUNCH, 0);
                // That hiccup was one of yours, and now it is used up
                stage.release(actor);
            }
        }
        float dx = sin(dirs[w]), dz = cos(dirs[w]);
        float along = live[0] * dx + live[1] * dz;
        float s = along + (t - arrives[w]) * pace;
        Frame.State slab = f.bone(wall);
        if (Math.abs(s) > YARD + 1.5f) slab.hide();
        else {
            float wobble = 1 + sin(t * 0.6) * 0.04f;
            slab.at(dx * s, 0, dz * s).rotY(dirs[w]).scale(1, wobble, 1);
            if (t >= stage.warn()) {
                f.hit(new Hit.Lane(dx * s + dz * 13, dz * s - dx * 13, dx * s - dz * 13, dz * s + dx * 13, 0.8f, 0, TALL));
            }
            if (t % 4 == 0) f.sound("block.slime_block.step", dx * s, 1, dz * s, 2.5f, 0.6f);
        }
        // Where the wall is coming from
        if (s < -YARD && t % 4 == 0) {
            float edge = -YARD + 0.5f;
            f.warn(new Hit.Lane(dx * edge + dz * 7, dz * edge - dx * 7, dx * edge - dz * 7, dz * edge + dx * 7,
                    0.8f, 0, 1), 0xFF55AA);
        }
    }

    @Override
    public Coach coach(int t, Actor me) {
        int w = wave(t);
        if (w < 0 || t > arrives[w] + 6) return Coach.NONE;
        return Coach.run(pads[w][0][0], pads[w][0][1], "Onto the one that fizzes!");
    }
}
