package com.blockforge.chaoscraft.modes.corruption.attacks.reflex;

import com.blockforge.chaoscraft.api.rig.*;

/**
 * The floor under you is freed: get out. Then it is handed out again and everything round it is wiped:
 * get back in. Out, in, out, on the same patch.
 */
public class UseAfterFree extends Quick {
    private int blocks, echoes, gap;
    private int[] picked;
    private float radius;
    private final float[][] spot = new float[8][];
    private Bone claw, wall, red, blue;

    @Override
    protected void build() {
        blocks = Math.round(stage.option("blocks"));
        echoes = Math.round(stage.option("echoes"));
        radius = stage.option("radius") * stage.size();
        gap = Math.max(16, ticks(stage.option("gap-ticks")));
        picked = new int[blocks];
        int at = Math.max(2, stage.warn() - notice() + 4);
        for (int i = 0; i < blocks; i++) {
            picked[i] = at;
            at = strike(i, echoes - 1) + Math.max(8, ticks(12));
        }
        claw = bone();
        for (int k = 0; k < 8; k++) {
            float a = TAU * k / 8;
            claw.add(beam("iron_block", sin(a) * 0.95f, 0.2f, cos(a) * 0.95f, sin(a) * 0.5f, 1.3f, cos(a) * 0.5f, 0.14f));
            claw.add(box("red_concrete", sin(a), 0.15f, cos(a), 0.78f, 0.3f, 0.16f).rotY(a));
        }
        claw.add(box("black_concrete", 0, 1.45f, 0, 1.1f, 0.4f, 1.1f));
        claw.add(box("crying_obsidian", 0, 2.1f, 0, 0.5f, 0.9f, 0.5f));
        wall = bone();
        for (int k = 0; k < 18; k++) {
            float a = TAU * k / 18;
            wall.add(box(k % 2 == 0 ? "light_blue_stained_glass" : "cyan_stained_glass", sin(a) * 1.22f, 1.1f,
                    cos(a) * 1.22f, 0.44f, 2.2f, 0.06f).rotY(a));
        }
        red = disc("red_stained_glass");
        blue = disc("light_blue_stained_glass");
        yard(Fence.circle(0, 0, 6));
    }

    private Bone disc(String block) {
        Bone disc = bone();
        for (Part part : Shapes.disc(block, 1, 0.04f, 0.05f, 5)) disc.add(part.ghost());
        return disc;
    }

    private int strike(int i, int k) {
        return picked[i] + notice() + k * gap;
    }

    @Override
    public int duration() {
        return strike(blocks - 1, echoes - 1) + 18;
    }

    @Override
    protected void paint(int t, Frame f) {
        for (int i = 0; i < blocks; i++) {
            if (t != picked[i]) continue;
            spot[i] = new float[]{px(), pz()};
            for (int k = 0; k < echoes; k++) {
                plan(strike(i, k), 4, k % 2 == 0 ? new Hit.Circle(px(), pz(), radius, 0, FULL)
                        : Hit.outside(px(), pz(), radius, 0, FULL));
            }
            f.sound("block.sculk_sensor.clicking", px(), 1, pz(), 2.5f, 0.8f);
        }
        for (Bone bone : new Bone[]{claw, wall, red, blue}) f.bone(bone).hide();
        for (int i = 0; i < blocks; i++) {
            if (spot[i] == null || t >= strike(i, echoes - 1) + 6) continue;
            float x = spot[i][0], z = spot[i][1];
            int k = 0;
            while (k < echoes - 1 && t >= strike(i, k) + 6) k++;
            boolean out = k % 2 == 0;
            int left = strike(i, k) - t;
            pose(f, out ? red : blue).at(x, 0, z).rotY(t * 0.04f).scale(radius, 1, radius);
            float near = 1 - clamp01(left / 14f);
            if (out) {
                // The claw hangs, then drops to land on the beat
                float y = left > 0 ? 6 - 5.9f * near * near : 0.1f;
                pose(f, claw).at(x, y, z).rotY(t * 0.1f).scale(radius);
            } else {
                // The wall of the new block rises around you
                float high = left > 0 ? 0.12f + 0.88f * near * near : 1;
                pose(f, wall).at(x, 0, z).rotY(t * -0.05f).scale(radius, high, radius);
            }
            if (left == 14) {
                f.sound(out ? "block.note_block.bass" : "block.note_block.pling", x, 1, z, 2.5f, out ? 0.6f : 1.6f);
                f.notice(out ? "FREE - GET OUT" : "REUSED - GET IN", out ? 0xFF3050 : 0x20E0FF);
            }
            if (left == 0) {
                if (out) {
                    f.sound("item.mace.smash_ground_heavy", x, 0.5f, z, 2f, 0.9f);
                    f.particle("EXPLOSION", x, 0.5f, z, 3, radius * 0.4f);
                } else {
                    f.sound("block.sculk_shrieker.shriek", x, 0.5f, z, 0.8f, 1.7f);
                    for (int q = 0; q < 18; q++) {
                        float[] p = off(x, z, TAU * q / 18, radius + 1.3f);
                        f.particle("REVERSE_PORTAL", p[0], 0.8f, p[1], 9, 0.5f);
                    }
                }
            }
        }
    }

    @Override
    public Coach coach(int t, Actor me) {
        for (int i = 0; i < blocks; i++) {
            if (spot[i] == null) continue;
            for (int k = 0; k < echoes; k++) {
                if (t >= strike(i, k) + 4) continue;
                float x = spot[i][0], z = spot[i][1];
                float far = dist(me.pos.x, me.pos.z, x, z);
                float way = far < 0.1f ? towards(x, z, 0, 0) : towards(x, z, me.pos.x, me.pos.z);
                if (k % 2 == 0) {
                    if (far > radius + 0.6f) return Coach.NONE;
                    float[] to = off(x, z, way, radius + 0.9f);
                    if (Math.hypot(to[0], to[1]) > 5.8f) to = off(x, z, towards(x, z, 0, 0), radius + 0.9f);
                    return Coach.run(to[0], to[1], "Get out!");
                }
                if (far < radius - 0.6f) return Coach.NONE;
                float[] to = off(x, z, way, Math.max(0, radius - 0.9f));
                return Coach.run(to[0], to[1], "Back in!");
            }
        }
        return Coach.NONE;
    }

    @Override
    public int immunityTicks() {
        return 12;
    }
}
