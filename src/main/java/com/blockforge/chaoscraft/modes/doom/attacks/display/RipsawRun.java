package com.blockforge.chaoscraft.modes.doom.attacks.display;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

import static com.blockforge.chaoscraft.modes.doom.attacks.display.DoomParts.*;

/**
 * Saw blades roll down glowing tracks through the yard. Step aside from the tall ones and jump the
 * small ones.
 */
public class RipsawRun extends DoomShow {
    private static final int LOCK = 32;
    private static final float HALF = 11;

    private Bone[] big, small;
    private Wave[] waves;
    private int blades;

    private static final class Wave {
        float x, z, heading;
        boolean locked;
        boolean[] tall;
    }

    @Override
    protected void build() {
        blades = Math.round(stage.option("blades"));
        waves = new Wave[Math.round(stage.option("waves"))];
        float heading = stage.random.nextFloat() * TAU;
        for (int w = 0; w < waves.length; w++) {
            waves[w] = new Wave();
            heading += 1.2f + stage.random.nextFloat() * 1.6f;
            waves[w].heading = heading;
            waves[w].tall = new boolean[blades];
            for (int j = 0; j < blades; j++) waves[w].tall[j] = stage.random.nextFloat() < 0.6f;
        }
        big = new Bone[blades * 2];
        small = new Bone[blades * 2];
        for (int i = 0; i < big.length; i++) {
            big[i] = saw(1.6f, 14, 0.3f);
            small[i] = saw(0.42f, 8, 0.3f);
        }
        rail(fence(0));
    }

    /** A disc standing in the plane it rolls along, ringed with teeth. */
    private Bone saw(float radius, int teeth, float thick) {
        Bone saw = bone();
        float side = radius * 1.62f;
        for (int k = 0; k < 3; k++) {
            saw.add(block("iron_block", 0, 0, 0, thick - k * 0.02f, side, side).rotX(PI / 6 * k));
        }
        saw.add(block("netherite_block", 0, 0, 0, thick + 0.12f, radius * 0.5f, radius * 0.5f));
        for (int k = 0; k < teeth; k++) {
            float a = TAU * k / teeth;
            saw.add(block("light_gray_concrete", 0, cos(a) * radius, sin(a) * radius, thick * 0.6f, radius * 0.24f,
                    radius * 0.24f).rotX(a + PI / 4));
        }
        return saw;
    }

    @Override
    public Fence fence(int t) {
        return Fence.circle(0, 0, 10);
    }

    private float speed() {
        return stage.option("roll-speed") * stage.speed();
    }

    private int period() {
        return LOCK + ticks(52);
    }

    private int lock(int w) {
        return stage.warn() + w * period();
    }

    private int start(int w, int j) {
        return lock(w) + LOCK + j * ticks(7);
    }

    @Override
    public int duration() {
        return start(waves.length - 1, blades - 1) + (int) Math.ceil(HALF * 2 / speed()) + 14;
    }

    private float offset(int j) {
        return (j % 2 == 0 ? 1 : -1) * ((j + 1) / 2) * 2.9f;
    }

    /** Where blade j of wave w is on tick t, {x, z, distance rolled}, or null when it is not rolling. */
    private float[] blade(int w, int j, int t) {
        Wave wave = waves[w];
        float rolled = (t - start(w, j)) * speed();
        if (!wave.locked || rolled < 0 || rolled > HALF * 2) return null;
        float s = sin(wave.heading), c = cos(wave.heading);
        float along = rolled - HALF;
        return new float[]{wave.x + c * offset(j) + s * along, wave.z - s * offset(j) + c * along, rolled};
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        for (int w = 0; w < waves.length; w++) {
            for (int j = 0; j < blades; j++) {
                float[] at = blade(w, j, t);
                if (at == null) continue;
                float s = sin(waves[w].heading), c = cos(waves[w].heading);
                boolean tall = waves[w].tall[j];
                float half = tall ? 0.8f : 0.15f;
                hits.add(new Hit.Lane(at[0] - s * half, at[1] - c * half, at[0] + s * half, at[1] + c * half,
                        tall ? Math.min(1.1f, 0.6f * stage.size()) : 0.7f, 0, tall ? 3.2f : 0.7f));
            }
        }
        return hits;
    }

    @Override
    protected void draw(int t, Frame f) {
        for (int i = 0; i < big.length; i++) {
            f.bone(big[i]).hide();
            f.bone(small[i]).hide();
        }
        for (int w = 0; w < waves.length; w++) {
            Wave wave = waves[w];
            if (t == lock(w)) {
                float[] spot = within(stage.target.pos.x, stage.target.pos.z, 0, 0, 10);
                wave.x = spot[0];
                wave.z = spot[1];
                wave.locked = true;
                replan();
                f.sound("block.grindstone.use", wave.x, 1, wave.z, 2.5f, 0.6f);
                f.sound("block.chain.place", wave.x, 1, wave.z, 3f, 0.5f);
            }
            if (!wave.locked) continue;
            float s = sin(wave.heading), c = cos(wave.heading);
            for (int j = 0; j < blades; j++) {
                int slot = (w % 2) * blades + j;
                boolean tall = wave.tall[j];
                Bone bone = tall ? big[slot] : small[slot];
                float radius = tall ? 1.6f : 0.42f;
                if (t >= lock(w) && t < start(w, j)) {
                    // Waiting at the end of its track, spinning up
                    float x = wave.x + c * offset(j) - s * HALF, z = wave.z - s * offset(j) - c * HALF;
                    Frame.State state = f.bone(bone).at(x, radius * smooth((t - lock(w)) / 12f), z)
                            .rotY(wave.heading).rotX(t * 0.5);
                    state.visible = true;
                    if (t % 4 == 0) {
                        for (float d = -8 + (t % 8) / 4f; d <= 9; d += 2) {
                            f.dust(tall ? 0xFF3311 : 0xFFDD33, x + s * (d + HALF), 0.15f, z + c * (d + HALF), 1, 0,
                                    tall ? 1.6f : 1.1f);
                        }
                    }
                }
                float[] at = blade(w, j, t);
                if (at == null) continue;
                Frame.State state = f.bone(bone).at(at[0], radius, at[1]).rotY(wave.heading).rotX(at[2] / radius);
                state.visible = true;
                if (t % 2 == 0) {
                    f.particle("CRIT", at[0], 0.2f, at[1], 5, 0.3f);
                    f.particle("LAVA", at[0] - s, 0.2f, at[1] - c, 1, 0.2f);
                }
                if (t == start(w, j)) f.sound("block.grindstone.use", at[0], 1, at[1], 2f, tall ? 0.7f : 1.6f);
            }
        }
    }
}
