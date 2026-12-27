package com.blockforge.chaoscraft.modes.doom.attacks.reflex;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

import static com.blockforge.chaoscraft.modes.doom.attacks.display.DoomParts.*;

/**
 * A demon's knife-throwing act. A whole fan of blades lands all round you: do not flinch. The single
 * knife with the red grip is meant for you: step. The order is never promised and the act speeds up.
 */
class KnifeAct extends Dart {
    private static final float Z = 10, SAFE = 0.75f, WIDE = 4.6f;
    private static final float[] RINGS = {1.2f, 2.45f, 3.9f};

    private Bone thrower, big;
    private Bone[] fan;
    private int[] begin;
    private boolean[] hold, known;
    private float[][] at;

    @Override
    protected void build() {
        int n = count("throws");
        begin = new int[n];
        hold = new boolean[n];
        known = new boolean[n];
        at = new float[n][];
        hold[0] = true;
        for (int i = 2; i < n; i++) {
            boolean next = stage.random.nextBoolean();
            if (hold[i - 1] == hold[i - 2]) next = !hold[i - 1];
            hold[i] = next;
        }
        hold[n - 1] = false;
        int t = stage.warn();
        for (int i = 0; i < n; i++) {
            begin[i] = t;
            float quicken = 1.2f - 0.6f * i / Math.max(1, n - 1);
            t = lands(i) + ticks(stage.option("beat") * quicken, 12);
        }
        thrower = demon(bone(), "crimson_hyphae", "gold_block", 5);
        fan = new Bone[RINGS.length];
        for (int k = 0; k < RINGS.length; k++) {
            fan[k] = bone();
            int many = 7 + k * 4;
            for (int i = 0; i < many; i++) {
                double a = TAU * (i + k * 0.5) / many;
                knife(fan[k], sin(a) * RINGS[k], cos(a) * RINGS[k], a, 1, "dark_oak_planks");
            }
        }
        big = bone();
        knife(big, 0, 0, 0, 2, "redstone_block");
        rail(fence(0));
    }

    /** A knife standing point down in the floor, its flat turned to face the middle. */
    private void knife(Bone bone, float x, float z, double turn, float s, String grip) {
        bone.add(block("iron_block", x, 0.4f * s, z, 0.22f * s, 0.6f * s, 0.06f * s).rotY(turn));
        bone.add(block("light_gray_concrete", x, 0.05f * s, z, 0.1f * s, 0.25f * s, 0.05f * s).rotY(turn));
        bone.add(block("gold_block", x, 0.74f * s, z, 0.34f * s, 0.08f * s, 0.14f * s).rotY(turn));
        bone.add(block(grip, x, 1.0f * s, z, 0.13f * s, 0.45f * s, 0.13f * s).rotY(turn));
    }

    private int flight() {
        return ticks(stage.option("flight-ticks"), 11);
    }

    private int lands(int i) {
        return begin[i] + flight();
    }

    @Override
    public int duration() {
        return lands(begin.length - 1) + 26;
    }

    @Override
    protected int warningColour() {
        return 0xDD2222;
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        for (int i = 0; i < begin.length; i++) {
            if (!known[i] || t < lands(i) || t >= lands(i) + BITE) continue;
            float x = at[i][0], z = at[i][1];
            if (hold[i]) hits.add(new Hit.Sector(x, z, SAFE, WIDE, -PI, PI, 0, 3));
            else hits.add(new Hit.Circle(x, z, 0.75f * stage.size(), 0, 3));
        }
        return hits;
    }

    @Override
    protected void draw(int t, Frame f) {
        float rise = smooth(t / 20f);
        for (Bone ring : fan) f.bone(ring).hide();
        Frame.State one = f.bone(big).hide();
        double arm = 0;
        for (int i = 0; i < begin.length; i++) {
            if (t == begin[i]) {
                at[i] = hold[i] ? spot(8) : headed(8, flight() * 0.85f);
                known[i] = true;
                replan();
                if (hold[i]) {
                    f.notice("Don't flinch!", 0xFFFFFF);
                    f.sound("block.note_block.chime", at[i][0], 2, at[i][1], 3f, 0.6f);
                } else {
                    f.notice("That one's yours - move!", 0xFF4444);
                    f.sound("block.note_block.bass", at[i][0], 2, at[i][1], 3f, 1.8f);
                }
            }
            if (!known[i] || t < begin[i] || t > lands(i) + 8) continue;
            float x = at[i][0], z = at[i][1];
            int to = lands(i) - t;
            if (to > 5) {
                float u = (t - begin[i]) / (float) Math.max(1, flight() - 5);
                arm = sin(PI * Math.min(1, u * 2));
                f.prop("flying" + i, "item:iron_sword", lerp(1.6f, x, u), lerp(3.5f, 7, sin(PI * u * 0.5)),
                        lerp(Z, z, u), t * 40, hold[i] ? 1.2f : 2);
            } else {
                float y = Math.max(0, to) * 1.4f;
                if (hold[i]) {
                    for (Bone ring : fan) {
                        Frame.State s = f.bone(ring);
                        s.visible = true;
                        s.at(x, y, z);
                    }
                } else {
                    one.visible = true;
                    one.at(x, y, z).rotY(angle(x, z - Z));
                }
            }
            if (to == 0) {
                f.sound("item.trident.hit_ground", x, 0, z, 3f, hold[i] ? 1.3f : 0.7f);
                f.particle("CRIT", x, 0.3f, z, hold[i] ? 60 : 20, hold[i] ? 2.5f : 0.5f);
            }
            if (to > 0 && t % 4 == 0 && !hold[i]) halo(f, 0xFF2222, x, z, 0.75f * stage.size(), 0.15f, 10);
        }
        f.bone(thrower).at(0, -5.5f * (1 - rise) + (float) arm * 0.3f, Z).rotY(arm * 0.3);
        if (t == 0) f.sound("entity.evoker.prepare_summon", 0, 3, Z, 3f, 0.7f);
    }
}
