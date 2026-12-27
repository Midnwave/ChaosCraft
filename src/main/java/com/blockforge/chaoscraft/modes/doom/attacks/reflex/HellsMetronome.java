package com.blockforge.chaoscraft.modes.doom.attacks.reflex;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.List;

import static com.blockforge.chaoscraft.modes.doom.attacks.display.DoomParts.*;

/**
 * A metronome the size of a chapel. The half of the floor it leans over is stamped on the tick, so
 * swap sides before it gets there. It speeds up, and now and then it swings back to the same side.
 */
class HellsMetronome extends Dart {
    private static final float Z = 6.5f;

    private Bone body, arm;
    private Bone[] plates;
    private int[] beat, side;
    private boolean[] fake;

    @Override
    protected void build() {
        int n = count("beats");
        beat = new int[n];
        side = new int[n];
        fake = new boolean[n];
        beat[0] = stage.warn() + ticks(30, 18);
        side[0] = stage.random.nextBoolean() ? 1 : -1;
        for (int i = 1; i < n; i++) {
            float gap = lerp(stage.option("first-beat"), stage.option("fastest"), (i - 1f) / Math.max(1, n - 2));
            beat[i] = beat[i - 1] + ticks(gap, 12);
            side[i] = stage.random.nextFloat() < 0.72f ? -side[i - 1] : side[i - 1];
            fake[i] = i > 1 && side[i] == side[i - 1];
        }
        body = bone();
        for (int k = 0; k < 6; k++) {
            float w = 4.6f - k * 0.6f;
            body.add(block(k % 2 == 0 ? "dark_oak_planks" : "stripped_dark_oak_wood", 0, 0.55f + k * 1.1f,
                    Z + 0.6f, w, 1.1f, 1.8f - k * 0.18f));
        }
        body.add(block("gold_block", 0, 6.85f, Z + 0.6f, 1.2f, 0.3f, 0.9f));
        body.add(block("gold_block", 0, 1.3f, Z - 0.35f, 1.8f, 1.4f, 0.15f));
        body.add(block("black_concrete", 0, 1.3f, Z - 0.45f, 0.15f, 1.1f, 0.06f));
        arm = bone();
        arm.add(block("polished_basalt", 0, 3.8f, 0, 0.3f, 7.6f, 0.2f));
        arm.add(block("gold_block", 0, 5.6f, 0, 1.3f, 1.1f, 0.45f));
        arm.add(block("redstone_block", 0, 5.6f, -0.26f, 0.45f, 0.45f, 0.1f).glow(0xFF3300));
        plates = new Bone[2];
        for (int k = 0; k < 2; k++) {
            Bone p = plates[k] = bone();
            p.add(block("polished_blackstone", 0, 0.3f, 0, 3.8f, 0.5f, 8));
            for (float z = -3; z <= 3; z += 2) p.add(block("iron_block", 0, 0.62f, z, 3.9f, 0.18f, 0.35f));
            for (float x = -1.2f; x <= 1.2f; x += 1.2f) {
                for (float z = -3; z <= 3; z += 1.5f) p.add(block("netherite_block", x, 0, z, 0.3f, 0.24f, 0.3f));
            }
            for (float z : new float[]{-3.5f, 3.5f}) p.add(block("iron_chain[axis=y]", 0, 3.5f, z, 0.45f, 5.8f, 0.45f));
        }
        rail(fence(0));
    }

    @Override
    public Fence fence(int t) {
        return Fence.box(0, 0, 4, 4);
    }

    @Override
    public int duration() {
        return beat[beat.length - 1] + 24;
    }

    /** Only warn once the arm has made up its mind, so the arm is what you read. */
    @Override
    protected int lead() {
        return 16;
    }

    @Override
    protected List<Hit> danger(int t) {
        for (int i = 0; i < beat.length; i++) {
            if (t >= beat[i] && t < beat[i] + BITE) {
                return List.of(new Hit.Rect(side[i] * 2.25f, 0, 2.05f, 4.6f, 0, 0, 3));
            }
        }
        return List.of();
    }

    /** How far the arm leans, -1 to 1. */
    private float lean(int t) {
        int i = 0;
        while (i < beat.length - 1 && t > beat[i]) i++;
        float from = i == 0 ? 0 : side[i - 1];
        int start = i == 0 ? stage.warn() : beat[i - 1];
        float k = clamp01((t - start) / (float) (beat[i] - start));
        if (!fake[i]) return lerp(from, side[i], smooth(k * 1.25f));
        return k < 0.55f ? lerp(from, -side[i] * 0.45f, smooth(k / 0.55f))
                : lerp(-side[i] * 0.45f, side[i], smooth((k - 0.55f) / 0.25f));
    }

    @Override
    protected void draw(int t, Frame f) {
        float rise = smooth(t / 22f);
        f.bone(body).at(0, -7 * (1 - rise), 0);
        float lean = lean(t);
        f.bone(arm).at(0, 0.8f - 8 * (1 - rise), Z - 0.55f).rotZ(-lean * 0.62);
        for (int k = 0; k < 2; k++) {
            int s = k == 0 ? -1 : 1;
            float y = 4.6f;
            for (int i = 0; i < beat.length; i++) {
                if (side[i] != s) continue;
                int since = t - beat[i];
                if (since >= -5 && since < 0) y = Math.min(y, lerp(4.6f, 0, (since + 5) / 5f));
                else if (since >= 0 && since < 4) y = 0;
                else if (since >= 4 && since < 10) y = Math.min(y, lerp(0, 4.6f, (since - 4) / 6f));
                if (since == 0) {
                    f.sound("block.anvil.land", s * 2.2f, 1, 0, 2f, 0.6f);
                    f.sound("block.note_block.hat", 0, 2, Z, 4f, 1);
                    f.particle("LARGE_SMOKE", s * 2.2f, 0.4f, 0, 30, 1.6f);
                    f.particle("LAVA", s * 2.2f, 0.3f, 0, 12, 1.6f);
                }
            }
            f.bone(plates[k]).at(s * 2.2f, y + 8 * (1 - rise), 0);
        }
        // The side it leans over glows
        if (t % 3 == 0 && Math.abs(lean) > 0.4f && t >= stage.warn()) {
            float s = Math.signum(lean);
            for (float z = -3.5f; z <= 3.5f; z += 1) f.dust(0xFF8800, s * 0.35f, 0.15f, z, 1, 0.05f, 1.2f);
            f.dust(0xFF8800, s * 2.2f, 0.15f, 0, 8, 1.4f, 1.4f);
        }
    }
}
