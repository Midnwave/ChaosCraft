package com.blockforge.chaoscraft.modes.doom.attacks.reflex;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

import static com.blockforge.chaoscraft.modes.doom.attacks.display.DoomParts.*;

/**
 * A scorpion of blackstone holds its sting over your head. It jabs halfway to make you jump; only when
 * the sting turns white has it chosen. Move then, not before, or it strikes where you are running to.
 */
class HellScorpion extends Dart {
    private static final float Z = 10;
    private static final int LINKS = 7;

    private Bone body, stinger, flash;
    private Bone[] links, pincers;
    private int[] feints, begin;
    private float[][] at;
    private boolean[] known;

    @Override
    protected void build() {
        int n = count("stings");
        int most = count("feints");
        feints = new int[n];
        begin = new int[n];
        at = new float[n][];
        known = new boolean[n];
        int t = stage.warn();
        for (int i = 0; i < n; i++) {
            feints[i] = most == 0 ? 0 : i == 0 ? 1 : stage.random.nextInt(most + 1);
            begin[i] = t;
            t = strike(i) + ticks(12, 10);
        }
        body = bone();
        body.add(block("polished_blackstone", 0, 1.1f, 0, 3.2f, 1.2f, 2.6f));
        body.add(block("blackstone", 0, 1.3f, 2, 2.4f, 1, 1.8f));
        body.add(block("polished_blackstone", 0, 1.2f, -1.8f, 2.2f, 1, 1.2f));
        body.add(block("magma_block", 0, 1.75f, 0, 0.6f, 0.2f, 2.4f));
        for (float side : new float[]{-1, 1}) {
            body.add(block("redstone_block", side * 0.55f, 1.55f, -2.42f, 0.3f, 0.25f, 0.1f).glow(0xFF2200));
            for (int k = 0; k < 4; k++) {
                float z = -1.3f + k * 0.95f;
                body.add(block("blackstone", side * 2.3f, 1.35f, z, 1.6f, 0.3f, 0.3f).rotZ(side * -0.4));
                body.add(block("polished_basalt", side * 3.2f, 0.6f, z, 0.28f, 1.4f, 0.28f).rotZ(side * -0.2));
            }
        }
        pincers = new Bone[2];
        for (int k = 0; k < 2; k++) {
            pincers[k] = bone();
            pincers[k].add(block("blackstone", 0, 0, -0.9f, 0.45f, 0.45f, 1.8f));
            pincers[k].add(block("polished_blackstone", 0, 0, -2.3f, 1.1f, 0.6f, 1.2f));
            pincers[k].add(block("bone_block", -0.4f, 0, -3.2f, 0.28f, 0.3f, 0.9f).rotY(0.25));
            pincers[k].add(block("bone_block", 0.4f, 0, -3.2f, 0.28f, 0.3f, 0.9f).rotY(-0.25));
        }
        links = new Bone[LINKS];
        for (int k = 0; k < LINKS; k++) {
            float s = 1.05f - k * 0.08f;
            links[k] = bone();
            links[k].add(block("blackstone", 0, 0, 0, s, s, s));
            links[k].add(block("polished_blackstone", 0, 0, 0, s * 0.95f, s * 0.95f, s * 0.95f).rotY(PI / 4).rotX(PI / 4));
        }
        stinger = bone();
        stinger.add(block("crimson_hyphae", 0, 0.95f, 0, 0.9f, 0.8f, 0.9f));
        stinger.add(block("bone_block", 0, 0.38f, 0, 0.42f, 0.55f, 0.42f));
        stinger.add(block("bone_block", 0, -0.08f, 0, 0.18f, 0.45f, 0.18f));
        flash = bone();
        flash.add(block("white_stained_glass", 0, 0.95f, 0, 1.15f, 1.05f, 1.15f).glow(0xFFFFFF));
        rail(fence(0));
    }

    private int follow() {
        return ticks(18, 12);
    }

    private int jab() {
        return ticks(14, 10);
    }

    private int lockAt(int i) {
        return begin[i] + follow() + feints[i] * jab();
    }

    private int strike(int i) {
        return lockAt(i) + ticks(stage.option("lock-ticks"), 10);
    }

    @Override
    public int duration() {
        return strike(at.length - 1) + 30;
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        for (int i = 0; i < at.length; i++) {
            if (known[i] && t >= strike(i) && t < strike(i) + BITE) {
                hits.add(new Hit.Circle(at[i][0], at[i][1], 1.25f * stage.size(), 0, 3));
            }
        }
        return hits;
    }

    @Override
    protected void draw(int t, Frame f) {
        float rise = smooth(t / 24f);
        float x = stage.target.pos.x, z = stage.target.pos.z, y = 4.4f;
        boolean white = false;
        for (int i = 0; i < at.length; i++) {
            if (t == lockAt(i)) {
                at[i] = headed(8, (strike(i) - lockAt(i)) * 0.85f);
                known[i] = true;
                replan();
                f.sound("block.note_block.chime", at[i][0], 3, at[i][1], 3f, 2f);
                f.sound("entity.warden.sonic_charge", at[i][0], 3, at[i][1], 1.5f, 2f);
            }
            if (t < begin[i] || t >= strike(i) + 12) continue;
            int feint = t - begin[i] - follow();
            if (feint >= 0 && t < lockAt(i)) {
                y -= 2.2f * sin(PI * (feint % jab()) / (double) jab());
                if (feint % jab() == 0) f.sound("entity.spider.ambient", x, 3, z, 2f, 0.6f);
            }
            if (known[i] && t >= lockAt(i)) {
                x = at[i][0];
                z = at[i][1];
                white = t < strike(i);
                int to = strike(i) - t;
                if (to <= 4) y = to > 0 ? lerp(0.3f, 4.8f, to / 4f) : t < strike(i) + 6 ? 0.3f : lerp(0.3f, 4.4f, (t - strike(i) - 6) / 6f);
                else y = 4.8f;
                if (t == strike(i)) {
                    boom(f, "entity.ravager.attack", x, z, 0.7f);
                    f.particle("LAVA", x, 0.3f, z, 16, 0.8f);
                }
            }
        }
        float by = -4 * (1 - rise);
        f.bone(body).at(0, by, Z);
        for (int k = 0; k < 2; k++) {
            float side = k == 0 ? -1 : 1;
            f.bone(pincers[k]).at(side * 2.1f, 1.3f + by, Z - 1.6f).rotY(side * (-0.35 + 0.2 * sin(t * 0.18 + k * PI)));
        }
        float bx = 0, baseY = 1.6f + by, bz = Z + 2.6f;
        float cx = x * 0.5f, cy = 10, cz = (z + Z) * 0.5f + 2;
        float tipY = y + 1.3f;
        for (int k = 0; k < LINKS; k++) {
            float u = (k + 1) / (LINKS + 1f), v = 1 - u;
            f.bone(links[k]).at(v * v * bx + 2 * u * v * cx + u * u * x, v * v * baseY + 2 * u * v * cy + u * u * tipY,
                    v * v * bz + 2 * u * v * cz + u * u * z).scale(Math.max(0.05f, rise));
        }
        f.bone(stinger).at(x, y, z).scale(Math.max(0.05f, rise));
        Frame.State glow = f.bone(flash).at(x, y, z);
        if (!white) glow.hide();
        if (t % 5 == 0) f.particle("SMOKE", x, y, z, 3, 0.2f);
        if (t == 0) f.sound("entity.spider.death", 0, 2, Z, 3f, 0.5f);
    }
}
