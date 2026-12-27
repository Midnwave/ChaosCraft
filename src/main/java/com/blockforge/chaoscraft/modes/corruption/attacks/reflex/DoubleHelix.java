package com.blockforge.chaoscraft.modes.corruption.attacks.reflex;

import com.blockforge.chaoscraft.api.rig.*;

/**
 * A twisted strand of data swung like a skipping rope between two pylons. Hop it each time it comes
 * under. It quickens, and now and then it catches, rattles and only then comes through.
 */
public class DoubleHelix extends Quick {
    private static final int LINKS = 14;

    private int beats;
    /** The first tick the rope is under your feet, each swing. */
    private int[] pass;
    private boolean[] stall;
    private float halfX, radius, span;
    private Bone rope, pylons;

    @Override
    protected void build() {
        beats = Math.round(stage.option("beats"));
        int fakes = Math.min(Math.round(stage.option("fakes")), beats - 1);
        float fastest = stage.option("fastest-ticks");
        halfX = 2.3f * stage.size();
        float halfZ = 1.2f;
        radius = 2.5f * stage.size();
        span = halfX + 1.3f;
        stall = new boolean[beats];
        for (int left = fakes; left > 0; ) {
            int i = 1 + stage.random.nextInt(beats - 1);
            if (!stall[i]) {
                stall[i] = true;
                left--;
            }
        }
        pass = new int[beats];
        int at = stage.warn() + 18;
        for (int i = 0; i < beats; i++) {
            if (i > 0) {
                float gap = lerp(30, fastest, i / (float) (beats - 1)) / stage.speed();
                at += Math.max(15, Math.round(gap)) + (stall[i] ? 11 : 0);
            }
            pass[i] = at;
            plan(at, 4, new Hit.Rect(0, 0, halfX + 0.3f, halfZ + 0.3f, 0, 0, LOW));
        }

        rope = bone();
        float[][] one = new float[LINKS + 1][], two = new float[LINKS + 1][];
        for (int i = 0; i <= LINKS; i++) {
            float x = -span + 2 * span * i / LINKS;
            float r = radius * (1 - 0.14f * (x / span) * (x / span));
            float twist = i * 0.8f;
            one[i] = new float[]{x, -r + sin(twist) * 0.24f, cos(twist) * 0.24f};
            two[i] = new float[]{x, -r - sin(twist) * 0.24f, -cos(twist) * 0.24f};
        }
        for (int i = 0; i < LINKS; i++) {
            rope.add(beam("cyan_concrete", one[i][0], one[i][1], one[i][2], one[i + 1][0], one[i + 1][1], one[i + 1][2], 0.17f));
            rope.add(beam("magenta_concrete", two[i][0], two[i][1], two[i][2], two[i + 1][0], two[i + 1][1], two[i + 1][2], 0.17f));
            if (i % 2 == 1) {
                rope.add(beam("sea_lantern", one[i][0], one[i][1], one[i][2], two[i][0], two[i][1], two[i][2], 0.08f));
            }
        }
        pylons = bone();
        float top = radius + 0.12f;
        for (int side = -1; side <= 1; side += 2) {
            float x = side * (span + 0.3f);
            pylons.add(box("crying_obsidian", x, 0.25f, 0, 1.1f, 0.5f, 1.1f));
            pylons.add(box("purpur_pillar", x, top / 2 + 0.2f, 0, 0.45f, top - 0.2f, 0.45f));
            pylons.add(box("amethyst_block", x, top, 0, 0.7f, 0.7f, 0.7f).rotX(0.78));
            pylons.add(box("sculk", x, top * 0.45f, 0, 0.65f, 0.3f, 0.65f).rotY(0.6));
        }
        yard(Fence.box(0, 0, halfX, halfZ));
    }

    @Override
    public int duration() {
        return pass[beats - 1] + 26;
    }

    /** The rope's swing: 0 is under your feet, PI straight overhead. It comes down from the front. */
    private float swing(float t) {
        float mid = 1.5f;
        if (t <= pass[0] + mid) {
            return (float) (Math.PI * (1 + clamp01((t - (pass[0] + mid - 18)) / 18f)));
        }
        for (int i = 1; i < beats; i++) {
            float end = pass[i] + mid;
            if (t > end) continue;
            float start = pass[i - 1] + mid;
            if (!stall[i]) return TAU * (t - start) / (end - start);
            // It swings at the old pace, catches just short of the bottom, then whips through late
            float usual = end - 11 - start, stop = TAU - 0.85f;
            if (t < start + usual * stop / TAU) return TAU * (t - start) / usual;
            if (t < end - 5) return stop + sin(t * 2.5f) * 0.09f;
            return stop + 0.85f * (t - (end - 5)) / 5f;
        }
        return (float) Math.PI * smooth((t - pass[beats - 1] - mid) / 18f);
    }

    @Override
    protected void paint(int t, Frame f) {
        float rise = smooth(t / 16f);
        float axle = radius + 0.12f;
        pose(f, pylons).at(0, -4 * (1 - rise), 0);
        float a = swing(t);
        pose(f, rope).at(0, axle - 4 * (1 - rise), 0).rotX(a);
        for (int side = -1; side <= 1; side += 2) {
            f.prop("pylon" + side, "end_crystal", side * (span + 0.3f), axle - 4 * (1 - rise), 0, 0, 0.7f);
        }
        for (int i = 0; i < beats; i++) {
            if (t == pass[i] - 8) f.sound("block.note_block.hat", 0, 1, 0, 1.4f, 1f + i * 0.06f);
            if (t == pass[i]) {
                f.sound("entity.player.attack.sweep", 0, 0.5f, 0, 2f, 0.6f + i * 0.04f);
                for (float x = -halfX; x <= halfX; x += 0.9f) f.particle("ELECTRIC_SPARK", x, 0.2f, 0, 2, 0.2f);
            }
            if (stall[i] && t == pass[i] - 12) f.sound("block.sculk_sensor.clicking", 0, 2, 0, 2f, 1.6f);
            if (stall[i] && t > pass[i] - 12 && t < pass[i] - 4 && t % 2 == 0) {
                f.dust(0xFF3050, 0, axle + radius * -cos(a) * 0.9f, -radius * sin(a) * 0.9f, 6, 0.6f, 1.4f);
            }
        }
        if (t % 6 == 0) {
            f.particle("REVERSE_PORTAL", -span - 0.3f, axle, 0, 4, 0.2f);
            f.particle("REVERSE_PORTAL", span + 0.3f, axle, 0, 4, 0.2f);
        }
    }

    @Override
    public int immunityTicks() {
        return 10;
    }
}
