package com.blockforge.chaoscraft.modes.doom.attacks.reflex;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

import static com.blockforge.chaoscraft.modes.doom.attacks.display.DoomParts.*;

/**
 * Death steps out of nowhere for a duel. When his eyes flare, turn and face him, and watch how he
 * holds the scythe: low and you jump the cut, high and you duck it. Turn your back and you are his.
 */
class DuelWithDeath extends Dart {
    private static final float STAND = 3, LONG = 5.8f;
    private static final double ARC = Math.toRadians(200);
    private static final int CUT = 5;

    private Bone death, flare, scythe;
    private float[] from;
    private boolean[] high, known;
    private float[][] at;
    private int[] hand;

    @Override
    protected void build() {
        int n = count("swings");
        from = new float[n];
        high = new boolean[n];
        known = new boolean[n];
        at = new float[n][];
        hand = new int[n];
        for (int i = 0; i < n; i++) {
            from[i] = stage.random.nextFloat() * TAU;
            high[i] = stage.random.nextBoolean();
            hand[i] = stage.random.nextBoolean() ? 1 : -1;
        }
        if (n > 1) high[1] = !high[0];
        death = bone();
        for (int k = 0; k < 4; k++) {
            float w = 1.5f - k * 0.22f;
            death.add(block("black_concrete", 0, 0.45f + k * 0.75f, 0, w, 0.8f, w * 0.7f));
        }
        death.add(block("black_wool", 0, 3.35f, 0.05f, 0.95f, 0.9f, 0.9f));
        death.add(block("bone_block", 0, 3.25f, -0.35f, 0.55f, 0.6f, 0.2f));
        death.add(block("black_concrete", -0.13f, 3.33f, -0.47f, 0.14f, 0.14f, 0.05f));
        death.add(block("black_concrete", 0.13f, 3.33f, -0.47f, 0.14f, 0.14f, 0.05f));
        death.add(block("black_wool", -0.7f, 2.2f, -0.2f, 0.35f, 1.2f, 0.35f).rotZ(-0.35));
        death.add(block("black_wool", 0.7f, 2.2f, -0.2f, 0.35f, 1.2f, 0.35f).rotZ(0.35));
        flare = bone();
        flare.add(block("sea_lantern", -0.13f, 3.33f, -0.5f, 0.2f, 0.2f, 0.06f).glow(0x66EEFF));
        flare.add(block("sea_lantern", 0.13f, 3.33f, -0.5f, 0.2f, 0.2f, 0.06f).glow(0x66EEFF));
        scythe = bone();
        scythe.add(block("stripped_dark_oak_log[axis=z]", 0, 0, LONG / 2, 0.2f, 0.2f, LONG));
        for (int k = 0; k < 4; k++) {
            scythe.add(block(k < 2 ? "iron_block" : "light_gray_concrete", 0.35f + k * 0.45f, 0,
                    LONG - 0.15f - k * k * 0.14f, 0.55f, 0.12f, 0.5f - k * 0.1f).rotY(0.15 * k));
        }
        rail(fence(0));
    }

    private int appear() {
        return ticks(stage.option("appear-ticks"), 18);
    }

    private int cycle() {
        return appear() + CUT + ticks(12, 10);
    }

    private int strike(int i) {
        return stage.warn() + i * cycle() + appear();
    }

    private int lockAt(int i) {
        return strike(i) - ticks(10, 8);
    }

    @Override
    public int duration() {
        return strike(from.length - 1) + 30;
    }

    /** The way the scythe points, k ticks into cut i; it starts beyond one side and ends beyond the other. */
    private double point(int i, float k) {
        return from[i] + PI + hand[i] * (-ARC / 2 + ARC * k / CUT);
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        for (int i = 0; i < from.length; i++) {
            if (!known[i]) continue;
            if (t >= lockAt(i) + 3 && t < strike(i) + CUT) {
                hits.add(new Hit.Unseen(at[i][0], at[i][1], 0, 0, 20));
            }
            int k = t - strike(i);
            if (k >= 0 && k < CUT) {
                hits.add(new Hit.Sector(at[i][0], at[i][1], 0, LONG + 0.6f, (float) point(i, k), (float) point(i, k + 1),
                        high[i] ? HIGH : 0, high[i] ? 2.3f : LOW));
            }
        }
        return hits;
    }

    @Override
    protected void draw(int t, Frame f) {
        Frame.State body = f.bone(death).hide();
        Frame.State shine = f.bone(flare).hide();
        Frame.State blade = f.bone(scythe).hide();
        for (int i = 0; i < from.length; i++) {
            int start = strike(i) - appear();
            if (t == lockAt(i)) {
                float[] aim = spot(8);
                at[i] = new float[]{aim[0] + sin(from[i]) * STAND, aim[1] + cos(from[i]) * STAND};
                known[i] = true;
                replan();
                f.sound("block.bell.use", at[i][0], 2, at[i][1], 3f, 0.5f);
                f.sound("entity.wither.ambient", at[i][0], 2, at[i][1], 1.5f, 1.6f);
                f.notice("Face him!", 0x66EEFF);
            }
            if (t < start || t >= strike(i) + CUT + 6) continue;
            float x = known[i] ? at[i][0] : stage.target.pos.x + sin(from[i]) * STAND;
            float z = known[i] ? at[i][1] : stage.target.pos.z + cos(from[i]) * STAND;
            // He faces back the way he came from the player
            float yaw = angle(sin(from[i]), cos(from[i]));
            body.visible = true;
            body.at(x, -3.5f * (1 - smooth((t - start) / 8f)), z).rotY(yaw);
            if (known[i] && t < strike(i) + CUT) {
                shine.visible = true;
                shine.at(x, 0, z).rotY(yaw);
            }
            float k = Math.max(0, Math.min(CUT, t - strike(i) + 0.5f));
            float raise = t < strike(i) - 8 ? smooth((t - start) / 8f) : 1;
            blade.visible = true;
            blade.at(x, lerp(1.1f, high[i] ? 1.9f : 0.3f, raise), z).rotY(point(i, k));
            if (t == start) f.particle("SOUL", x, 1.5f, z, 25, 0.6f);
            if (t > start && t < strike(i) && t % 4 == 0) {
                double a = point(i, 0);
                for (float d = 1; d < LONG; d += 1) {
                    f.dust(high[i] ? 0x55CCFF : 0xFF4433, x + sin(a) * d, high[i] ? 1.9f : 0.3f, z + cos(a) * d, 1, 0, 1);
                }
            }
            if (t == strike(i)) {
                f.sound("entity.player.attack.sweep", x, 1, z, 3f, 0.5f);
                f.sound("item.trident.hit_ground", x, 1, z, 2f, 0.6f);
            }
            if (k > 0 && k < CUT) {
                double a = point(i, k);
                f.particle("SWEEP_ATTACK", x + sin(a) * 4, high[i] ? 1.9f : 0.4f, z + cos(a) * 4, 2, 0.4f);
            }
        }
    }
}
