package com.blockforge.chaoscraft.modes.fluffy.attacks.scenery;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.fluffy.attacks.dodge.FluffyShapes;
import com.blockforge.chaoscraft.modes.fluffy.attacks.kit.FluffyYard;

/**
 * Two teams of cats play cat's cradle with the whole garden. They drag taut strands of yarn across from
 * every side: ankle-high ones are hopped, head-high ones are ducked under.
 */
final class CatsCradle extends FluffyYard {
    private static final float START = 11;

    private Bone posts;
    private Bone[] strands;
    private float[][] pass;
    private boolean[] low;
    private int passes, every, travel;
    private float pace;

    @Override
    protected float yard() {
        return 10;
    }

    @Override
    protected void make() {
        passes = Math.round(stage.option("passes"));
        every = Math.max(18, beat(stage.option("every")));
        // Fast enough to hop, slow enough to see
        pace = Math.max(0.2f, Math.min(0.6f, stage.option("pace") * stage.speed()));
        travel = (int) Math.ceil(START * 2 / pace);
        float width = 0.3f * size;

        pass = new float[passes][];
        low = new boolean[passes];
        float angle = stage.random.nextFloat() * 6.28f;
        boolean height = stage.random.nextBoolean();
        for (int i = 0; i < passes; i++) {
            angle += 1.2f + stage.random.nextFloat() * 1.4f;
            low[i] = height ^ (i % 2 == 1) ^ (stage.random.nextInt(4) == 0);
            float nx = sin(angle), nz = cos(angle);
            pass[i] = new float[]{nx, nz, angle};
            int from = stage.warn() + i * every;
            boolean down = low[i];
            float v = pace;
            dangers.add(from, from + travel, t -> {
                float h = START - (t - from) * v;
                return new Hit.Lane(nx * h - nz * 13, nz * h + nx * 13, nx * h + nz * 13, nz * h - nx * 13, width,
                        down ? 0 : 1.55f, down ? 0.55f : 2.3f);
            });
        }

        posts = bone();
        for (int i = 0; i < 10; i++) {
            double a = Math.PI * 2 * i / 10;
            float x = sin(a) * 11.6f, z = cos(a) * 11.6f;
            FluffyShapes.add(posts, "stripped_oak_log", x, 1.3f, z, 0.5f, 2.6f, 0.5f);
            FluffyShapes.disc(posts, i % 2 == 0 ? "light_blue_wool" : "pink_wool", x, 2.7f, z, 0.8f, 0.3f);
            FluffyShapes.ball(posts, "white_wool", x, 0.2f, z, 0.45f);
        }
        strands = new Bone[6];
        String[] wool = {"red_wool", "purple_wool", "magenta_wool", "cyan_wool", "orange_wool", "lime_wool"};
        for (int i = 0; i < strands.length; i++) {
            strands[i] = bone();
            FluffyShapes.add(strands[i], wool[i], 0, 0, 0, 26, 0.18f, 0.18f);
            FluffyShapes.add(strands[i], "white_wool", -6.5f, 0, 0, 0.5f, 0.3f, 0.3f);
            FluffyShapes.add(strands[i], "white_wool", 6.5f, 0, 0, 0.5f, 0.3f, 0.3f);
        }
    }

    @Override
    public Coach coach(int t, Actor me) {
        return rehearse(t, me);
    }

    @Override
    public int duration() {
        return stage.warn() + passes * every + travel + 20;
    }

    @Override
    protected void play(int t, Frame f) {
        float rise = smooth(t / 18f);
        f.bone(posts).at(0, -3 * (1 - rise), 0);
        for (Bone strand : strands) f.bone(strand).hide();
        for (int i = 0; i < passes; i++) {
            int from = stage.warn() + i * every;
            int since = t - from;
            if (since < -24 || since > travel) continue;
            float nx = pass[i][0], nz = pass[i][1];
            float h = START - Math.max(0, since) * pace;
            float y = (low[i] ? 0.3f : 1.85f) + sin(t * 0.7 + i) * 0.04f;
            float grow = since < 0 ? smooth((since + 24) / 18f) : 1;
            int slot = i % strands.length;
            f.bone(strands[slot]).at(nx * h, y, nz * h).rotY(pass[i][2]).scale(grow, 1, 1);
            for (int side = -1; side <= 1; side += 2) {
                float x = nx * h - nz * 12.5f * side, z = nz * h + nx * 12.5f * side;
                f.prop("cat" + slot + (side < 0 ? "a" : "b"), "mob:cat", x, y - 0.5f, z,
                        (float) Math.atan2(-nx, -nz), 1.6f);
            }
            int colour = low[i] ? 0xFF5A8C : 0x5AB4FF;
            if (since < 0 && t % 4 == 0) {
                f.warn(new Hit.Lane(nx * (START - 1.5f) - nz * 8, nz * (START - 1.5f) + nx * 8,
                        nx * (START - 1.5f) + nz * 8, nz * (START - 1.5f) - nx * 8, 0.4f, 0, 1), colour);
            }
            if (since >= 0 && t % 3 == 0) {
                for (float d = -9; d <= 9; d += 1.5f) {
                    float x = nx * h + nz * d, z = nz * h - nx * d;
                    if (Math.hypot(x, z) < yard() + 0.5f) f.dust(colour, x, 0.05f, z, 1, 0, 0.9f);
                }
            }
            if (since == -20) {
                f.sound(low[i] ? "block.note_block.bass" : "block.note_block.pling", nx * START, 1, nz * START, 4f,
                        low[i] ? 0.8f : 1.6f);
                f.notice(low[i] ? "Low string: hop!" : "High string: duck!", colour);
            }
            if (since == 0) f.sound("entity.cat.ambient", nx * START, 1, nz * START, 3f, 1.2f);
        }
        if (t % 9 == 0) f.particle("END_ROD", 0, 5, 0, 5, 5);
    }
}
