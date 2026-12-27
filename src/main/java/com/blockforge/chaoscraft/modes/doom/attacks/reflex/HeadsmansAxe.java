package com.blockforge.chaoscraft.modes.doom.attacks.reflex;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

import static com.blockforge.chaoscraft.modes.doom.attacks.display.DoomParts.*;

/**
 * A headsman's axe as long as a cart follows you about. When its edge turns white it has chosen its
 * line: step off it. Then it wrenches free and swings flat round at neck height: duck.
 */
class HeadsmansAxe extends Dart {
    private Bone head, edge, arm;
    private float[][] at;
    private float[] way;
    private boolean[] known;
    private float reach;

    @Override
    protected void build() {
        int n = count("chops");
        at = new float[n][];
        way = new float[n];
        known = new boolean[n];
        for (int i = 0; i < n; i++) way[i] = stage.random.nextFloat() * TAU;
        reach = Math.min(7, stage.option("swing-reach") * stage.size());

        head = bone();
        head.add(block("iron_block", 0, 1.1f, 0, 0.3f, 1.8f, 4.4f));
        head.add(block("netherite_block", 0, 2.1f, 0, 0.45f, 0.5f, 3.2f));
        head.add(block("light_gray_concrete", 0, 0.16f, 0, 0.18f, 0.3f, 5.2f));
        for (float end : new float[]{-1, 1}) {
            head.add(block("iron_block", 0, 0.75f, end * 2.45f, 0.28f, 1.1f, 0.5f).rotX(end * 0.35));
        }
        head.add(block("polished_blackstone", 0, 2.75f, 0, 0.8f, 0.9f, 1));
        head.add(block("stripped_dark_oak_log", 0, 5.2f, -0.6f, 0.45f, 4.4f, 0.45f).rotX(-0.25));
        head.add(block("gold_block", 0, 3.6f, -0.18f, 0.56f, 0.25f, 0.56f).rotX(-0.25));

        edge = bone().add(block("white_concrete", 0, 0.14f, 0, 0.24f, 0.28f, 5.3f).glow(0xFFFFFF));

        arm = bone();
        arm.add(block("stripped_dark_oak_log[axis=z]", 0, 0, reach / 2, 0.32f, 0.32f, reach));
        arm.add(block("gold_block", 0, 0, reach * 0.35f, 0.45f, 0.45f, 0.3f));
        arm.add(block("iron_block", 0.55f, 0, reach - 0.65f, 1.0f, 0.22f, 1.1f));
        arm.add(block("light_gray_concrete", 1.15f, 0, reach - 0.65f, 0.25f, 0.16f, 1.7f).glow(0xFF3311));
        arm.add(block("netherite_block", -0.35f, 0, reach - 0.65f, 0.5f, 0.3f, 0.5f));
        rail(fence(0));
    }

    private int follow() {
        return ticks(26, 14);
    }

    private int wait_() {
        return ticks(stage.option("lock-ticks"), 12);
    }

    private int pause() {
        return ticks(18, 12);
    }

    private int sweep() {
        return ticks(26, 18);
    }

    private int lock(int i) {
        return stage.warn() + follow() + i * (follow() + wait_() + pause() + sweep() + 6);
    }

    private int chop(int i) {
        return lock(i) + wait_();
    }

    private int swing(int i) {
        return chop(i) + pause();
    }

    @Override
    public int duration() {
        return swing(at.length - 1) + sweep() + 24;
    }

    private double turn(int i, int t) {
        return way[i] + PI / 2 + TAU * Math.max(0, t - swing(i)) / sweep();
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        for (int i = 0; i < at.length; i++) {
            if (!known[i]) continue;
            float x = at[i][0], z = at[i][1];
            if (t >= chop(i) && t < chop(i) + BITE) {
                hits.add(along(x, z, way[i], -2.6f, 2.6f, 1.5f * stage.size(), 0, 3));
            }
            if (t >= swing(i) && t < swing(i) + sweep()) {
                hits.add(along(x, z, turn(i, t), 0, reach, 0.7f, HIGH, 2.3f));
            }
        }
        return hits;
    }

    @Override
    protected void draw(int t, Frame f) {
        Frame.State big = f.bone(head).hide();
        Frame.State lit = f.bone(edge).hide();
        Frame.State flat = f.bone(arm).hide();
        for (int i = 0; i < at.length; i++) {
            int from = i == 0 ? 0 : lock(i) - follow();
            if (t < from || t >= swing(i) + sweep() + 6) continue;
            if (t == lock(i)) {
                at[i] = headed(7, wait_() * 0.5f);
                known[i] = true;
                replan();
                f.sound("block.anvil.place", at[i][0], 2, at[i][1], 2f, 1.6f);
            }
            float x = known[i] ? at[i][0] : stage.target.pos.x;
            float z = known[i] ? at[i][1] : stage.target.pos.z;
            if (t < swing(i) - 6) {
                float high = 3.6f + 0.2f * sin(t * 0.3);
                int fall = t - chop(i) + 6;
                if (fall > 0) high = lerp(3.6f, 0, clamp01(fall / 6f));
                if (i == 0) high += 6 * (1 - smooth(t / 20f));
                big.visible = true;
                big.at(x, high, z).rotY(way[i]);
                if (known[i] && t < chop(i)) {
                    lit.visible = true;
                    lit.at(x, high, z).rotY(way[i]);
                }
            } else {
                flat.visible = true;
                flat.at(x, 1.9f, z).rotY(turn(i, t));
                if (t % 2 == 0 && t >= swing(i)) {
                    double a = turn(i, t);
                    f.particle("SWEEP_ATTACK", x + sin(a) * reach, 1.9f, z + cos(a) * reach, 1, 0);
                }
            }
            if (t == chop(i)) {
                boom(f, "item.mace.smash_ground_heavy", x, z, 1.2f);
                for (float d = -2; d <= 2; d += 1) f.particle("LAVA", x + sin(way[i]) * d, 0.3f, z + cos(way[i]) * d, 3, 0.2f);
            }
            if (t == swing(i) - 10) {
                f.notice("Duck!", 0xFF5533);
                f.sound("item.trident.return", x, 2, z, 2.5f, 0.5f);
            }
            if (t == swing(i)) f.sound("entity.player.attack.sweep", x, 2, z, 3f, 0.5f);
        }
        if (t == 0) f.sound("block.bell.resonate", 0, 3, 0, 2f, 0.6f);
    }
}
