package com.blockforge.chaoscraft.modes.tutorial.attacks.reflex;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.tutorial.attacks.display.Toy;

import java.util.ArrayList;
import java.util.List;

/**
 * A giant pinwheel stand spins its arms round through the yard. Jump the low red arm, duck the high
 * blue one, and keep the count as it winds up faster.
 */
class GiantPinwheel extends Drill {
    private static final float HZ = 3.5f, IN = 2.0f, OUT = 6.6f;

    private Bone post, wheel;
    private Bone[] arms;
    private float[] angle;
    private int spin;

    @Override
    protected void build() {
        spin = Math.round(stage.option("spin-ticks"));
        float base = stage.option("spin") * stage.speed();
        float speedUp = stage.option("speed-up");
        int count = Math.round(stage.option("arms"));
        angle = new float[stage.warn() + spin + 24];
        // It starts with the player between two arms
        float a = (float) (Math.PI + Math.PI / count);
        for (int t = 0; t < angle.length; t++) {
            angle[t] = a;
            if (t < stage.warn()) continue;
            float pace = base * (1 + speedUp * clamp01((t - stage.warn()) / (float) spin));
            a += Math.max(0.066f, Math.min(0.098f, pace));
        }
        post = bone();
        post.add(Kit.box("stripped_oak_log", 0, 1.9f, 0, 0.6f, 3.8f, 0.6f));
        post.add(Kit.box("gray_concrete", 0, 0.15f, 0, 1.8f, 0.3f, 1.8f));
        post.add(Kit.box("gray_concrete", 0, 0.15f, 0, 1.8f, 0.29f, 1.8f).rotY(Math.PI / 4));
        wheel = bone();
        wheel.add(Kit.box("gold_block", 0, 0, -0.14f, 0.5f, 0.5f, 0.3f));
        for (int i = 0; i < 6; i++) {
            double r = Math.PI * 2 * i / 6;
            wheel.add(Kit.box(Toy.BRIGHT[i], cos(r) * 0.95f, sin(r) * 0.95f, 0, 1.5f, 0.55f, 0.1f).rotZ(r));
            wheel.add(Kit.box(Toy.BRIGHT[i], cos(r + 0.3) * 1.5f, sin(r + 0.3) * 1.5f, 0.02f, 0.6f, 0.5f, 0.1f)
                    .rotZ(r + 0.9));
        }
        arms = new Bone[count];
        float thick = 0.24f * Math.min(1.2f, stage.size());
        for (int k = 0; k < count; k++) {
            Bone arm = bone();
            boolean low = k % 2 == 0;
            float y = low ? 0.25f : 1.95f;
            float length = OUT - 1.2f;
            arm.add(Kit.box(low ? "red_concrete" : "blue_concrete", 0, y, 1.2f + length / 2, thick, thick, length));
            arm.add(Kit.beam("stripped_oak_log", 0, y, 0.25f, 0, y, 1.3f, 0.16f));
            for (int i = 0; i < 4; i++) {
                float z = 2.3f + i * 1.2f;
                // Little flags: under the low arm they lie on the floor, on the high one they stand up
                arm.add(Kit.box(low ? "orange_concrete" : "light_blue_concrete", 0, low ? 0.06f : y + 0.34f, z,
                        0.08f, low ? 0.1f : 0.42f, 0.5f));
            }
            arm.add(Kit.box("yellow_concrete", 0, y, OUT - 0.1f, thick * 1.7f, thick * 1.7f, thick * 1.7f));
            arms[k] = arm;
        }
        yard(Fence.ring(0, HZ, 2.6f, 6.2f));
    }

    @Override
    public int duration() {
        return stage.warn() + spin + 22;
    }

    private double arm(int k, int t) {
        return angle[Math.min(t, angle.length - 1)] + Math.PI * 2 * k / arms.length;
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        if (t >= stage.warn() + spin) return hits;
        for (int k = 0; k < arms.length; k++) {
            double a = arm(k, t);
            boolean low = k % 2 == 0;
            hits.add(new Hit.Lane(sin(a) * IN, HZ + cos(a) * IN, sin(a) * OUT, HZ + cos(a) * OUT, 0.4f,
                    low ? 0 : 1.6f, low ? 0.45f : 2.4f));
        }
        return hits;
    }

    @Override
    protected void show(int t, Frame f) {
        countIn(t, f);
        float y = -sunk(t);
        f.bone(post).at(0, y, HZ);
        f.bone(wheel).at(0, y + 4.2f, HZ - 0.4f).rotZ(angle[Math.min(t, angle.length - 1)] * 1.5);
        for (int k = 0; k < arms.length; k++) {
            double a = arm(k, t);
            f.bone(arms[k]).at(0, y, HZ).rotY(a);
            if (t % 3 == 0 && t > stage.warn()) {
                boolean low = k % 2 == 0;
                f.dust(low ? 0xFF5040 : 0x50A0FF, sin(a) * OUT, low ? 0.25f : 1.95f, HZ + cos(a) * OUT, 2, 0.1f, 1.5f);
            }
            // A swish as an arm comes by the player
            double mine = Math.atan2(stage.target.pos.x, stage.target.pos.z - HZ);
            if (t > stage.warn() && t < stage.warn() + spin && Kit.wrapTurn(mine - a) < 0.5f
                    && Kit.wrapTurn(mine - arm(k, t - 1)) >= 0.5f) {
                f.sound("entity.player.attack.sweep", stage.target.pos.x, 1, stage.target.pos.z, 1.2f,
                        k % 2 == 0 ? 0.6f : 1.5f);
            }
        }
        if (t == stage.warn() - 30) f.notice("Red is low: jump. Blue is high: duck.", 0xFFD040);
        cheer(t, f);
    }

    @Override
    public int immunityTicks() {
        return 12;
    }
}
