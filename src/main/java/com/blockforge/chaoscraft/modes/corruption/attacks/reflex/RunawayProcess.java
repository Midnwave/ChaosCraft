package com.blockforge.chaoscraft.modes.corruption.attacks.reflex;

import com.blockforge.chaoscraft.api.rig.*;

/**
 * A runaway process rolls up, slides about to keep you in its sights, then locks and charges. Stepping
 * aside early does nothing, it just follows: wait for the roar, then get off the line.
 */
public class RunawayProcess extends Quick {
    private static final float BACK = 11, RUN = 23;
    private static final int CHARGE = 7;

    private int count, length;
    private float width;
    private int[] start, lock, strike;
    private float[] yaw;
    /** Where each stands once locked, and the way it goes. */
    private float[][] from, aim;
    private Bone[] engines;
    private final float[] slide = new float[2];

    @Override
    protected void build() {
        int rounds = Math.round(stage.option("rounds"));
        int doubles = Math.min(Math.round(stage.option("doubles")), rounds - 1);
        width = stage.option("lane-width") * stage.size();
        count = rounds + doubles;
        start = new int[count];
        lock = new int[count];
        strike = new int[count];
        yaw = new float[count];
        from = new float[count][];
        aim = new float[count][];
        int at = Math.max(2, stage.warn() - 16);
        int n = 0;
        float last = 0;
        for (int r = 0; r < rounds; r++) {
            float way = (float) (Math.PI / 2 * stage.random.nextInt(4));
            if (r > 0 && Math.abs(wrap(way - last)) < 0.1f) way += (float) (Math.PI / 2);
            last = way;
            start[n] = at;
            lock[n] = at + Math.max(12, ticks(18));
            yaw[n] = way;
            strike[n] = lock[n] + notice();
            int end = strike[n] + CHARGE;
            n++;
            if (r >= rounds - doubles) {
                // A second one, from the side, that waits to see where you went
                start[n] = at + 6;
                lock[n] = lock[n - 1] + 12;
                yaw[n] = way + (float) (Math.PI / 2) * (stage.random.nextBoolean() ? 1 : -1);
                strike[n] = lock[n] + notice();
                end = strike[n] + CHARGE;
                n++;
            }
            at = end - 6;
        }
        length = strike[count - 1] + CHARGE + 14;

        engines = new Bone[2];
        for (int e = 0; e < 2; e++) {
            Bone engine = engines[e] = bone();
            for (int i = 0; i < 12; i++) {
                int a = i % 2, b = i / 2 % 2, c = i / 4;
                engine.add(box((a + b + c) % 2 == 0 ? "magenta_concrete" : "black_concrete",
                        (a - 0.5f) * 0.9f, 0.75f + b * 0.8f, (c - 1) * 0.95f, 0.9f, 0.8f, 0.95f));
            }
            engine.add(box("iron_bars", 0, 1.0f, 1.5f, 1.9f, 1.1f, 0.12f));
            engine.add(box("iron_block", 0, 0.35f, 1.55f, 2.0f, 0.35f, 0.3f));
            for (int side = -1; side <= 1; side += 2) {
                engine.add(box("redstone_block", side * 0.55f, 1.75f, 1.45f, 0.4f, 0.4f, 0.2f));
                for (int w = -1; w <= 1; w += 2) {
                    engine.add(box("polished_blackstone", side * 1.0f, 0.4f, w * 0.85f, 0.3f, 0.8f, 0.8f));
                    engine.add(box("polished_blackstone", side * 1.0f, 0.4f, w * 0.85f, 0.29f, 0.8f, 0.8f).rotX(0.78));
                }
            }
            engine.add(box("blackstone", 0, 2.45f, -0.8f, 0.45f, 0.9f, 0.45f));
            engine.add(box("crying_obsidian", 0, 2.95f, -0.8f, 0.6f, 0.2f, 0.6f));
        }
        yard(Fence.circle(0, 0, 6.5f));
    }

    @Override
    public int duration() {
        return length;
    }

    @Override
    protected void paint(int t, Frame f) {
        for (Bone engine : engines) f.bone(engine).hide();
        for (int n = 0; n < count; n++) {
            if (t < start[n] || t >= strike[n] + CHARGE) continue;
            float dx = sin(yaw[n]), dz = cos(yaw[n]);
            float sx = cos(yaw[n]), sz = -sin(yaw[n]);
            Bone engine = engines[n % 2];
            float scale = width / 2.4f;
            if (t < lock[n]) {
                float want = px() * sx + pz() * sz;
                slide[n % 2] = t == start[n] ? want : lerp(slide[n % 2], want, 0.3f);
                float in = 3 * (1 - smooth((t - start[n]) / 8f));
                float x = -dx * (BACK + in) + sx * slide[n % 2], z = -dz * (BACK + in) + sz * slide[n % 2];
                pose(f, engine).at(x, 0, z).rotY(yaw[n]).scale(scale, 1, 1);
                if (t % 3 == 0) f.particle("LARGE_SMOKE", x, 3.1f, z, 2, 0.2f);
                if (t % 7 == 0) f.sound("block.note_block.bass", x, 1, z, 1.6f, 0.6f);
                continue;
            }
            if (t == lock[n]) {
                float x = -dx * BACK + sx * slide[n % 2], z = -dz * BACK + sz * slide[n % 2];
                from[n] = new float[]{x, z};
                float way = towards(x, z, px(), pz());
                aim[n] = new float[]{sin(way), cos(way), way};
                plan(strike[n], CHARGE, new Hit.Lane(x, z, x + aim[n][0] * RUN, z + aim[n][1] * RUN, width, 0, FULL));
                f.sound("entity.ravager.roar", x, 1, z, 2.5f, 0.8f);
            }
            float go = t < strike[n] ? 0 : RUN * (t - strike[n] + 1) / CHARGE;
            float shake = t < strike[n] ? sin(t * 2.9f) * 0.08f : 0;
            float x = from[n][0] + aim[n][0] * go + aim[n][1] * shake, z = from[n][1] + aim[n][1] * go - aim[n][0] * shake;
            pose(f, engine).at(x, 0, z).rotY(aim[n][2]).scale(scale, 1, 1);
            if (t < strike[n] && t % 3 == 0) {
                float far = 2 + (t - lock[n]) % 9 * 1.8f;
                f.dust(0xFF2040, from[n][0] + aim[n][0] * far, 0.2f, from[n][1] + aim[n][1] * far, 4, 0.2f, 1.6f);
                f.particle("FLAME", x, 1.8f, z, 3, 0.3f);
            }
            if (t == strike[n]) {
                f.sound("item.mace.smash_ground_heavy", 0, 1, 0, 2f, 0.7f);
                f.sound("entity.generic.explode", 0, 1, 0, 1.2f, 0.9f);
                for (float far = 4; far < RUN; far += 2) {
                    f.particle("SOUL_FIRE_FLAME", from[n][0] + aim[n][0] * far, 0.4f, from[n][1] + aim[n][1] * far, 3, 0.3f);
                }
            }
        }
    }

    @Override
    public int immunityTicks() {
        return 14;
    }
}
