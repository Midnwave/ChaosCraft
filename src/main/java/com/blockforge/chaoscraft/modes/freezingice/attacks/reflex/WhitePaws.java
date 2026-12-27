package com.blockforge.chaoscraft.modes.freezingice.attacks.reflex;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import static com.blockforge.chaoscraft.modes.freezingice.attacks.display.IceShapes.*;

/**
 * A white bear bigger than the floe plays with you. A raised paw covers the half it is about to swat,
 * two raised paws leave only the middle, and it is not above changing paws at the last moment.
 */
final class WhitePaws extends Reflex {
    private static final float WIDE = 5.5f, DEEP = 4;
    private static final int UP = 34, SWAP = 24, BLOW = 4;

    private int[] side;
    private boolean[] feint;
    private int gap;
    private Bone head;
    private final Bone[] paws = new Bone[2], arms = new Bone[2];

    @Override
    public Fence fence(int t) {
        return Fence.box(0, 0, WIDE, DEEP);
    }

    @Override
    protected void edge(Bone bone) {
        rimBox(bone, WIDE + 0.5f, DEEP + 0.4f);
    }

    @Override
    protected int lead() {
        // The outline must not show the real half before the bear has settled on it
        return 20;
    }

    @Override
    protected void make() {
        int n = count("slams");
        int feints = Math.min(count("feints"), n - 1), doubles = Math.min(count("doubles"), n - 1);
        side = new int[n];
        feint = new boolean[n];
        for (int i = 0; i < n; i++) side[i] = sign();
        List<Integer> places = new ArrayList<>();
        for (int i = 1; i < n; i++) places.add(i);
        Collections.shuffle(places, stage.random);
        for (int i = 0; i < doubles; i++) side[places.get(i)] = 0;
        Collections.shuffle(places, stage.random);
        for (int i : places) {
            if (feints > 0 && side[i] != 0) {
                feint[i] = true;
                feints--;
            }
        }
        gap = paced(stage.option("gap"), 40);

        head = bone();
        orb(head, "white_wool", 0, 3.2f, 0, 1.7f);
        box(head, "snow_block", 0, 2.6f, -1.7f, 1.5f, 1.1f, 1.2f);
        box(head, "black_concrete", 0, 3.0f, -2.35f, 0.6f, 0.4f, 0.2f);
        box(head, "black_concrete", 0, 2.25f, -2.3f, 1.0f, 0.16f, 0.1f);
        for (int s = -1; s <= 1; s += 2) {
            box(head, "black_concrete", s * 0.65f, 3.8f, -1.6f, 0.28f, 0.28f, 0.16f).glow(0x66CCFF);
            orb(head, "white_wool", s * 1.3f, 4.7f, 0, 0.45f);
        }
        box(head, "white_wool", 0, 1.0f, 0.6f, 3.4f, 2.0f, 2.0f);
        for (int p = 0; p < 2; p++) {
            Bone paw = paws[p] = bone();
            box(paw, "white_wool", 0, 0.7f, -0.3f, 4.6f, 1.2f, 5.4f);
            box(paw, "snow_block", 0, 1.45f, -0.6f, 3.6f, 0.5f, 4.0f);
            box(paw, "gray_concrete", 0, 0.08f, -0.8f, 2.6f, 0.14f, 2.4f);
            for (int k = 0; k < 4; k++) {
                float x = -1.8f + k * 1.2f;
                box(paw, "white_wool", x, 0.65f, -3.4f, 1.0f, 1.1f, 1.4f);
                box(paw, "gray_concrete", x, 0.08f, -3.4f, 0.6f, 0.14f, 0.7f);
                beam(paw, "black_concrete", x, 0.7f, -4.0f, x, 0.05f, -4.6f, 0.2f);
            }
            arms[p] = bone();
            bar(arms[p], "white_wool", 1.5f);
        }
    }

    private int hit(int i) {
        return stage.warn() + UP + 6 + i * gap;
    }

    @Override
    public int duration() {
        return hit(side.length - 1) + 24;
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        for (int i = 0; i < side.length; i++) {
            if (t < hit(i) || t >= hit(i) + BLOW) continue;
            if (side[i] == 0) {
                for (int s = -1; s <= 1; s += 2) hits.add(new Hit.Rect(s * 3.8f, 0, 2.0f, 4.6f, 0, 0, 3));
            } else {
                hits.add(new Hit.Rect(side[i] * 2.9f, 0, 2.9f, 4.6f, 0, 0, 3));
            }
        }
        return hits;
    }

    /** Which half the bear is threatening at tick t: during a feint, the wrong one. */
    private int shown(int i, int t) {
        return feint[i] && t < hit(i) - SWAP ? -side[i] : side[i];
    }

    @Override
    public Coach coach(int t, Actor me) {
        for (int i = 0; i < side.length; i++) {
            if (t >= hit(i) + BLOW) continue;
            if (t < hit(i) - UP) return Coach.NONE;
            float z = clamp(me.pos.z, -DEEP + 0.5f, DEEP - 0.5f);
            int threat = shown(i, t);
            if (threat == 0) return steer(me, 0, z, "Into the middle!");
            return steer(me, -threat * 2.2f, z, "Other half!");
        }
        return Coach.NONE;
    }

    @Override
    protected void pose(int t, Frame f) {
        float rise = smooth(t / 22f);
        f.bone(head).at(0, -6 * (1 - rise), DEEP + 3.4f);
        float[] height = {3.4f, 3.4f};
        float[] over = {0, 0};
        boolean[] struck = new boolean[2];
        for (int i = 0; i < side.length; i++) {
            int u = t - hit(i);
            if (u == -UP) {
                f.sound("entity.polar_bear.ambient", 0, 3, DEEP + 3, 4f, 0.6f);
            }
            if (feint[i] && u == -SWAP) {
                f.sound("entity.polar_bear.warning", 0, 3, DEEP + 3, 4f, 1.4f);
                f.notice("It changed paws!", 0xFFCC66);
                f.particle("ENCHANTED_HIT", 0, 4, DEEP + 1.5f, 30, 1.2f);
            }
            if (u < -UP || u > 16) continue;
            for (int p = 0; p < 2; p++) {
                int s = p == 0 ? -1 : 1;
                int threat = shown(i, t);
                boolean raised = threat == 0 || threat == s;
                if (!raised) {
                    // The paw that was pretending sinks back
                    if (feint[i] && s == -side[i] && u >= -SWAP && u < -SWAP + 8) {
                        float k = (u + SWAP) / 8f;
                        height[p] = lerp(7.2f, 3.4f, k);
                        over[p] = 1 - k;
                    }
                    continue;
                }
                int since = feint[i] && threat == side[i] && u < 0 ? u + SWAP : u + UP;
                float k = smooth(since / 9f);
                if (u < -4) {
                    height[p] = lerp(3.4f, 7.2f, k);
                    over[p] = k;
                } else if (u < 0) {
                    height[p] = lerp(7.2f, 0, (u + 4) / 4f);
                    over[p] = 1;
                } else {
                    float back = smooth((u - 6) / 10f);
                    height[p] = 3.4f * back;
                    over[p] = 1 - back;
                    struck[p] = u == 0;
                }
                if (u < 0 && t % 4 == 0) {
                    float x = threat == 0 ? s * 3.8f : s * 2.9f;
                    f.dust(0x99CCFF, x, 0.2f, 0, 10, 1.5f, 1.8f);
                }
            }
            if (u == 0) {
                f.sound("block.glass.break", 0, 1, 0, 4f, 0.5f);
                f.sound("entity.generic.explode", 0, 1, 0, 3f, 0.5f);
            }
        }
        for (int p = 0; p < 2; p++) {
            int s = p == 0 ? -1 : 1;
            float x = s * lerp(5.6f, 2.95f, over[p]), z = lerp(DEEP + 2.2f, 0.4f, over[p]);
            float y = height[p] * rise - 5 * (1 - rise);
            f.bone(paws[p]).at(x, y, z);
            stretch(f, arms[p], s * 1.8f, 2.4f - 6 * (1 - rise), DEEP + 3.2f, x, y + 0.8f, z + 2.2f);
            if (struck[p]) {
                for (int k = -1; k <= 1; k++) thud(f, x, k * 2.6f);
                // Under the middle of the paw only, so the middle of the floor stays warm when both fall
                chill(f, 3, x, 0, 1.4f);
            }
        }
    }
}
