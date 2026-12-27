package com.blockforge.chaoscraft.modes.doom.attacks.reflex;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

import static com.blockforge.chaoscraft.modes.doom.attacks.display.DoomParts.*;

/**
 * A man-trap as wide as a room crawls along under your feet. It twitches to fool you; when its teeth
 * glow it has set, and you jump as it snaps.
 */
class IronJaws extends Dart {
    private static final int SEGMENTS = 9;

    private Bone plate, near, far, shine;
    private boolean[] twitch, known;
    private float[][] at;
    private float radius;

    @Override
    protected void build() {
        int n = count("snaps");
        twitch = new boolean[n];
        known = new boolean[n];
        at = new float[n][];
        for (int i = 0; i < n; i++) twitch[i] = i == 1 || stage.random.nextFloat() < 0.5f;
        radius = Math.min(4.4f, stage.option("radius") * stage.size());

        plate = bone();
        for (float a = 0; a < TAU - 0.1f; a += TAU / 8) {
            plate.add(block("iron_block", sin(a) * 0.45f, 0.06f, cos(a) * 0.45f, 0.5f, 0.1f, 0.6f).rotY(a));
        }
        plate.add(block("redstone_block", 0, 0.1f, 0, 0.4f, 0.14f, 0.4f));
        for (float side : new float[]{-1, 1}) {
            plate.add(block("polished_blackstone", side * radius, 0.15f, 0, 0.7f, 0.35f, 0.7f));
        }
        near = jaw(1);
        far = jaw(-1);
        shine = bone();
        for (int k = 0; k < 16; k++) {
            double a = TAU * (k + 0.5) / 16;
            shine.add(block("shroomlight", sin(a) * radius, 0.12f, cos(a) * radius, 0.35f, 0.16f, 0.35f)
                    .glow(0xFF2200));
        }
        rail(fence(0));
    }

    /** Half a ring of iron with its teeth, hinged along the x axis. */
    private Bone jaw(int side) {
        Bone b = bone();
        float length = PI * radius / SEGMENTS * 1.1f;
        for (int k = 0; k < SEGMENTS; k++) {
            double a = PI * (k + 0.5) / SEGMENTS - PI / 2;
            float x = sin(a) * radius, z = side * cos(a) * radius;
            // Turned so its long side runs round the ring
            float turn = angle(x, z);
            b.add(block("netherite_block", x, 0.14f, z, length, 0.22f, 0.35f).rotY(turn));
            b.add(block("iron_block", x * 0.95f, 0.5f, z * 0.95f, 0.24f, 0.55f, 0.24f).rotY(turn));
            b.add(block("light_gray_concrete", x * 0.94f, 0.88f, z * 0.94f, 0.12f, 0.3f, 0.12f).rotY(turn));
        }
        return b;
    }

    private int follow() {
        return ticks(24, 16);
    }

    private int cock() {
        return ticks(stage.option("cock-ticks"), 8);
    }

    private int cycle() {
        return follow() + cock() + ticks(10, 8);
    }

    private int set(int i) {
        return stage.warn() + follow() + i * cycle();
    }

    private int snap(int i) {
        return set(i) + cock();
    }

    @Override
    public int duration() {
        return snap(at.length - 1) + 26;
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        for (int i = 0; i < at.length; i++) {
            if (known[i] && t >= snap(i) && t < snap(i) + BITE) {
                hits.add(new Hit.Circle(at[i][0], at[i][1], radius, 0, LOW));
            }
        }
        return hits;
    }

    @Override
    protected void draw(int t, Frame f) {
        float x = stage.target.pos.x, z = stage.target.pos.z;
        float shut = 0;
        boolean glow = false;
        for (int i = 0; i < at.length; i++) {
            if (t == set(i)) {
                at[i] = spot(8);
                known[i] = true;
                replan();
                f.sound("block.iron_trapdoor.close", at[i][0], 0, at[i][1], 4f, 0.5f);
                f.sound("block.note_block.chime", at[i][0], 0, at[i][1], 3f, 1.8f);
            }
            if (twitch[i] && t >= set(i) - ticks(12, 9) && t < set(i)) {
                int in = t - (set(i) - ticks(12, 9));
                shut = 0.3f * sin(PI * Math.min(1, in / 6f));
                if (in == 0) f.sound("block.chain.hit", x, 0, z, 3f, 1.6f);
            }
            if (known[i] && t >= set(i) && t < snap(i) + 10) {
                x = at[i][0];
                z = at[i][1];
                int since = t - snap(i);
                glow = since < 0;
                shut = since < -2 ? 0.08f : since < 1 ? lerp(0.08f, 1, (since + 2) / 2f) : since < 5 ? 1
                        : 1 - (since - 5) / 5f;
                if (since == 0) {
                    boom(f, "block.anvil.land", x, z, 1.4f);
                    f.sound("entity.zombie.attack_iron_door", x, 0, z, 3f, 0.5f);
                }
            }
        }
        float rise = -2 * (1 - smooth(t / 16f));
        f.bone(plate).at(x, rise, z);
        f.bone(near).at(x, rise, z).rotX(-1.4 * shut);
        f.bone(far).at(x, rise, z).rotX(1.4 * shut);
        Frame.State lit = f.bone(shine).at(x, 0, z);
        if (!glow) lit.hide();
        if (t % 4 == 0 && glow) halo(f, 0xFF2200, x, z, radius, 0.15f, 24);
        if (t % 8 == 0) f.particle("SMOKE", x, 0.15f, z, 4, radius * 0.4f);
    }
}
