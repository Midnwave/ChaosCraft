package com.blockforge.chaoscraft.modes.freezingice.attacks.unique;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import static com.blockforge.chaoscraft.modes.freezingice.attacks.display.IceShapes.*;

/**
 * A snowflake is the same six ways round. One shard shows where it will land, long before the other five
 * come down, each a sixth of a turn further round the great flake in the floor. Work out where they will
 * not be. The colder you are, the bigger the shards.
 */
public class Sixfold extends DodgeScript {
    private static final float YARD = 10;
    private static final int FIRST = 46, SECOND = 24, MOST_SEEDS = 3;

    private int rounds, seeds, gap;
    private float size;
    /** For each round, x and z of each seed. */
    private float[][][] spots;
    private Bone flake;
    private final Map<UUID, float[]> picked = new HashMap<>();
    private final Bone[] shards = new Bone[MOST_SEEDS * 6], marks = new Bone[MOST_SEEDS * 6];

    @Override
    protected void build() {
        rounds = Math.round(stage.option("rounds"));
        seeds = Math.round(stage.option("shards"));
        gap = Math.max(FIRST + 8, Math.round(stage.option("round-gap") / stage.speed()));
        spots = new float[rounds][][];
        rail(Fence.circle(0, 0, YARD));
        flake = bone();
        for (int k = 0; k < 6; k++) {
            double a = k * Math.PI / 3;
            float s = sin(a), c = cos(a);
            beam(flake, "light_blue_concrete", 0, 0.04f, 0, s * 9, 0.04f, c * 9, 0.3f);
            for (int j = 1; j <= 3; j++) {
                float r = j * 2.4f;
                for (int side = -1; side <= 1; side += 2) {
                    double b = a + side * 0.7;
                    beam(flake, "white_concrete", s * r, 0.045f, c * r, s * r + sin(b) * 1.3f, 0.045f,
                            c * r + cos(b) * 1.3f, 0.2f);
                }
            }
        }
        for (int i = 0; i < seeds * 6; i++) {
            shards[i] = bone();
            icicle(shards[i], 0, 2.8f, 0, 2.8f, 0.85f);
            marks[i] = bone();
            ring(marks[i], "blue_concrete", 1, 14, 0.14f, 0.05f, 0.06f);
        }
    }

    private int fallAt(int r) {
        return stage.warn() + FIRST + r * gap;
    }

    @Override
    public int duration() {
        return fallAt(rounds - 1) + 30;
    }

    @Override
    public Fence fence(int t) {
        return Fence.circle(0, 0, YARD);
    }

    private void choose(int r) {
        Actor prey = ColdKit.coldest(stage);
        size = Math.min(2.0f, (1.45f + ColdKit.cold(stage, prey) * 0.004f) * stage.size());
        size = Math.max(1.0f, size);
        spots[r] = new float[seeds][];
        float x = prey.pos.x + prey.velocity.x * 20, z = prey.pos.z + prey.velocity.z * 20;
        float out = length(x, z);
        if (out > YARD - 1) {
            x *= (YARD - 1) / out;
            z *= (YARD - 1) / out;
        }
        for (int i = 0; i < seeds; i++) {
            float px, pz;
            if (i == 0) {
                // One of its six copies lands on them
                double turn = (1 + stage.random.nextInt(5)) * Math.PI / 3;
                px = x * cos(turn) + z * sin(turn) + stage.random.nextFloat() * 0.8f - 0.4f;
                pz = -x * sin(turn) + z * cos(turn) + stage.random.nextFloat() * 0.8f - 0.4f;
            } else {
                double a = stage.random.nextDouble() * Math.PI * 2;
                float far = 3 + stage.random.nextFloat() * 2 + (i - 1) * 2.6f;
                px = sin(a) * far;
                pz = cos(a) * far;
            }
            spots[r][i] = new float[]{px, pz};
        }
    }

    /** Copy j of a seed, turned j sixths of the way round. */
    private static float[] copy(float[] seed, int j) {
        double turn = j * Math.PI / 3;
        return new float[]{seed[0] * cos(turn) + seed[1] * sin(turn), -seed[0] * sin(turn) + seed[1] * cos(turn)};
    }

    @Override
    protected void frame(int t, Frame f) {
        for (int r = 0; r < rounds; r++) if (t == fallAt(r) - FIRST) choose(r);
        f.bone(flake).at(0, -0.1f * (1 - smooth(t / 20f)), 0);
        for (int i = 0; i < seeds * 6; i++) {
            f.bone(shards[i]).hide();
            f.bone(marks[i]).hide();
        }
        int r = -1;
        for (int k = 0; k < rounds; k++) if (spots[k] != null) r = k;
        if (r < 0) return;
        int left = fallAt(r) - t;
        if (left < -10) return;
        for (int i = 0; i < seeds; i++) {
            for (int j = 0; j < 6; j++) {
                // Each seed shows first; its five copies only later
                if (j > 0 && left > SECOND) continue;
                float[] at = copy(spots[r][i], j);
                int n = i * 6 + j;
                float u = clamp01(left / (float) (j == 0 ? FIRST : SECOND));
                Frame.State shard = f.bone(shards[n]);
                shard.visible = true;
                shard.at(at[0], 9 * u * u, at[1]);
                Frame.State mark = f.bone(marks[n]);
                if (left > 0) {
                    mark.visible = true;
                    mark.at(at[0], 0, at[1]).scale(size, 1, size);
                    if (t % 4 == 0) {
                        f.warn(new Hit.Circle(at[0], at[1], size, 0, 3), j == 0 ? 0xFFD84A : 0xFF4030);
                    }
                }
                if (left == 0) {
                    shatter(f, at[0], 0.4f, at[1]);
                    chill(f, 3, at[0], at[1], size);
                }
                if (left <= 0 && left > -4) f.hit(new Hit.Circle(at[0], at[1], size, 0, 3));
            }
        }
        if (left == FIRST - 1) f.sound("block.amethyst_block.chime", spots[r][0][0], 3, spots[r][0][1], 4f, 1.4f);
        if (left == SECOND) f.sound("block.amethyst_block.chime", 0, 3, 0, 4f, 0.8f);
        if (left == 0) f.sound("block.glass.break", 0, 1, 0, 5f, 0.6f);
        if (t == 2) f.notice("One shard shows the way all six will fall", 0x9FE8FF);
    }

    @Override
    public Coach coach(int t, Actor me) {
        int r = -1;
        for (int k = 0; k < rounds; k++) if (spots[k] != null && t < fallAt(k) + 4) r = k;
        if (r < 0) return Coach.NONE;
        float[][] round = spots[r];
        Spot clear = (x, z) -> {
            if (Math.hypot(x, z) > YARD - 0.4f) return false;
            for (float[] seed : round) {
                for (int j = 0; j < 6; j++) {
                    float[] at = copy(seed, j);
                    if (Math.hypot(x - at[0], z - at[1]) < size + 0.65f) return false;
                }
            }
            return true;
        };
        // Stick to one spot, or it would dither between two equally near ones
        float[] to = picked.get(me.id);
        if (to == null || !clear.is(to[0], to[1])) {
            to = nearest(me, clear, 16);
            if (to != null) picked.put(me.id, to);
        }
        return to == null ? Coach.NONE : Coach.run(to[0], to[1], "Count round the six");
    }
}
