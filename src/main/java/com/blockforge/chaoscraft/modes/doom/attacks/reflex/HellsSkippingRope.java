package com.blockforge.chaoscraft.modes.doom.attacks.reflex;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

import static com.blockforge.chaoscraft.modes.doom.attacks.display.DoomParts.*;

/**
 * Two demons turn a red-hot chain for you to skip. Jump every time it comes round, faster and faster,
 * and when they snap it flat at your throat instead, duck.
 */
class HellsSkippingRope extends Dart {
    private static final int LINKS = 15;
    private static final float HOLD = 1.35f, SWING = 1.3f, REACH = 4.4f;

    private Bone[] links, imps;
    private int[] pass, period;
    private boolean[] whip, known;
    private float[][] at;

    @Override
    protected void build() {
        int n = count("swings");
        pass = new int[n];
        period = new int[n];
        whip = new boolean[n];
        known = new boolean[n];
        at = new float[n][];
        int whips = Math.min(count("whips"), n - 2);
        for (int k = 0; k < whips; ) {
            int i = 2 + stage.random.nextInt(n - 2);
            if (whip[i] || whip[i - 1]) {
                if (stage.random.nextInt(4) == 0) k++;
                continue;
            }
            whip[i] = true;
            k++;
        }
        for (int i = 0; i < n; i++) {
            float quick = lerp(stage.option("first-swing"), stage.option("fastest"), i / Math.max(1f, n - 1));
            period[i] = ticks(quick, 15);
            pass[i] = i == 0 ? stage.warn() + period[0] : pass[i - 1] + (period[i - 1] + period[i] + 1) / 2;
        }
        links = new Bone[LINKS];
        for (int k = 0; k < LINKS; k++) {
            links[k] = bone();
            links[k].add(block("iron_chain[axis=x]", 0, 0, 0, 0.66f, 0.7f, 0.7f));
            links[k].add(block("magma_block", 0, 0, 0, 0.3f, 0.22f, 0.22f));
        }
        imps = new Bone[]{demon(bone(), "nether_wart_block", "polished_blackstone", 2.6f),
                demon(bone(), "crimson_hyphae", "polished_blackstone", 2.6f)};
        rail(fence(0));
    }

    private int lockAt(int i) {
        return pass[i] - ticks(7, 6);
    }

    @Override
    public int duration() {
        return pass[pass.length - 1] + period[period.length - 1] / 2 + 20;
    }

    private double swing(int i, int t) {
        return 2 * Math.PI * (t - pass[i]) / period[i];
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        for (int i = 0; i < pass.length; i++) {
            if (!known[i]) continue;
            float x = at[i][0], z = at[i][1];
            if (whip[i]) {
                if (t >= pass[i] - 4 && t <= pass[i] + 4) {
                    float line = z + (t - pass[i]) * 0.55f;
                    hits.add(new Hit.Lane(x - 3, line, x + 3, line, 0.4f * stage.size(), HIGH, 2.3f));
                }
            } else if (Math.abs(t - pass[i]) * 2 <= period[i]) {
                double a = swing(i, t);
                if (HOLD - SWING * cos(a) < LOW) {
                    float line = z + SWING * sin(a);
                    hits.add(new Hit.Lane(x - 3, line, x + 3, line, 0.35f * stage.size(), 0, LOW));
                }
            }
        }
        return hits;
    }

    @Override
    protected void draw(int t, Frame f) {
        float rise = smooth(t / 20f);
        // The demons walk the rope along with you, then plant their feet just before it lands
        float x = stage.target.pos.x, z = stage.target.pos.z;
        int now = 0;
        while (now < pass.length - 1 && t > pass[now] + period[now] / 2) now++;
        for (int i = 0; i < pass.length; i++) {
            if (t == lockAt(i)) {
                at[i] = headed(8, pass[i] - lockAt(i));
                known[i] = true;
                replan();
            }
            if (whip[i] && t == pass[i] - ticks(16, 13)) {
                f.notice("Flat whip - duck!", 0x66CCFF);
                f.sound("item.trident.return", x, 2, z, 3f, 1.4f);
            }
            if (known[i] && t == pass[i]) {
                f.sound(whip[i] ? "entity.player.attack.sweep" : "block.chain.fall", at[i][0], 0, at[i][1], 3f, 0.7f);
                f.particle(whip[i] ? "SWEEP_ATTACK" : "LAVA", at[i][0], whip[i] ? 1.9f : 0.15f, at[i][1], 8, 1.6f);
            }
        }
        if (known[now] && t >= lockAt(now) && t <= pass[now] + 4) {
            x = at[now][0];
            z = at[now][1];
        }
        double a = t < pass[0] - period[0] / 2 ? Math.PI : swing(now, t);
        boolean flat = whip[now] && t >= pass[now] - ticks(16, 13) && t <= pass[now] + 4;
        float middle = flat ? Math.max(-3, Math.min(3, (t - pass[now]) * 0.55f)) : SWING * sin(a);
        float height = flat ? 1.9f : HOLD - SWING * cos(a);
        for (int k = 0; k < LINKS; k++) {
            float u = -REACH + 2 * REACH * (k + 0.5f) / LINKS;
            float sag = clamp01((REACH - Math.abs(u)) / 1.4f);
            f.bone(links[k]).at(x + u, lerp(HOLD, height, sag) * rise, z + middle * sag);
        }
        for (int k = 0; k < 2; k++) {
            float side = k == 0 ? -1 : 1;
            f.bone(imps[k]).at(x + side * (REACH + 0.5f), -3 * (1 - rise), z).rotY(side * PI / 2);
        }
        if (t % 2 == 0 && t > stage.warn()) f.particle("SMALL_FLAME", x, height, z + middle, 6, 0.9f);
        if (t == 0) {
            f.sound("entity.hoglin.ambient", x, 2, z, 3f, 1.5f);
            f.notice("Skip the chain!", 0xFF7733);
        }
    }
}
