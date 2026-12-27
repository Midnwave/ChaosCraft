package com.blockforge.chaoscraft.modes.doom.attacks.reflex;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

import static com.blockforge.chaoscraft.modes.doom.attacks.display.DoomParts.*;

/**
 * A colossus keeps watch. While its back is turned it drops a block on everyone, so get out from under;
 * when it swings round to look, stop dead and stay stopped. Sometimes it only pretends to turn.
 */
class SentinelTurns extends Dart {
    private static final float Z = 14;
    private static final int MARKS = 6;

    private Bone legs, torso, eyes;
    private Bone[] stones;
    private boolean[] feint;
    private float[][][] at;

    @Override
    protected void build() {
        int n = count("turns");
        feint = new boolean[n];
        at = new float[n][][];
        for (int i = 1; i < n; i++) feint[i] = stage.random.nextFloat() < 0.4f;

        legs = bone();
        for (float side : new float[]{-1, 1}) {
            legs.add(block("polished_blackstone_bricks", side * 1.5f, 2.3f, 0, 1.8f, 4.6f, 2));
            legs.add(block("polished_blackstone", side * 1.5f, 0.35f, -0.5f, 2.2f, 0.7f, 3));
        }
        legs.add(block("gilded_blackstone", 0, 4.9f, 0, 5, 0.9f, 2.4f));
        torso = bone();
        torso.add(block("deepslate_bricks", 0, 7.4f, 0, 4.8f, 4, 2.2f));
        torso.add(block("chiseled_deepslate", 0, 7.6f, -1.2f, 2, 2, 0.3f));
        torso.add(block("magma_block", 0, 7.6f, -1.38f, 0.9f, 0.9f, 0.15f));
        for (float side : new float[]{-1, 1}) {
            torso.add(block("polished_blackstone", side * 3.2f, 9, 0, 1.8f, 1.6f, 2.4f));
            torso.add(block("deepslate_bricks", side * 3.4f, 6.6f, 0, 1.2f, 3.6f, 1.3f));
            torso.add(block("polished_blackstone", side * 3.4f, 4.4f, -0.3f, 1.6f, 1.2f, 1.7f));
            torso.add(block("bone_block", side * 1.3f, 12.4f, 0, 0.45f, 1.6f, 0.45f).rotZ(-side * 0.55));
        }
        torso.add(block("deepslate_tiles", 0, 10.8f, 0, 2.6f, 2.6f, 2.4f));
        torso.add(block("black_concrete", 0, 11.1f, -1.22f, 2, 0.6f, 0.1f));
        torso.add(block("polished_blackstone", 0, 10.1f, -1.25f, 1.2f, 0.5f, 0.2f));
        // The back of its head is plain, with a single seam
        torso.add(block("polished_deepslate", 0, 10.8f, 1.22f, 0.3f, 2.2f, 0.1f));
        eyes = bone();
        for (float side : new float[]{-1, 1}) {
            eyes.add(block("redstone_block", side * 0.55f, 11.1f, -1.3f, 0.6f, 0.4f, 0.1f).glow(0xFF0000));
        }
        stones = new Bone[MARKS];
        for (int k = 0; k < MARKS; k++) {
            stones[k] = bone();
            ball(stones[k], "cobbled_deepslate", 1.0f, 0, 1, 0);
            stones[k].add(block("magma_block", 0, 1, 0, 0.6f, 2.2f, 0.6f).rotY(PI / 4));
        }
        rail(fence(0));
    }

    @Override
    float yard() {
        return 10;
    }

    private int back() {
        return ticks(40, 30);
    }

    private int turning() {
        return ticks(10, 8);
    }

    private int freeze() {
        return ticks(stage.option("freeze-ticks"), 16);
    }

    private int cycle() {
        return back() + turning() + freeze() + ticks(10, 8);
    }

    private int start(int i) {
        return stage.warn() + i * cycle();
    }

    private int falls(int i) {
        return start(i) + 2 + ticks(24, 18);
    }

    private int stares(int i) {
        return start(i) + back() + turning();
    }

    @Override
    public int duration() {
        return start(feint.length) + 20;
    }

    private float radius() {
        return stage.option("mark-size") * stage.size();
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        for (int i = 0; i < feint.length; i++) {
            if (at[i] != null && t >= falls(i) && t < falls(i) + BITE) {
                for (float[] p : at[i]) hits.add(new Hit.Circle(p[0], p[1], radius(), 0, 3));
            }
            if (t >= stares(i) && t < stares(i) + freeze()) hits.add(new Hit.Motion(0, 0, 40));
        }
        return hits;
    }

    @Override
    protected void draw(int t, Frame f) {
        float rise = smooth(t / 26f);
        // 0 = facing the players, PI = back turned
        double yaw = PI;
        boolean looking = false;
        for (Bone stone : stones) f.bone(stone).hide();
        for (int i = 0; i < feint.length; i++) {
            int since = t - start(i);
            if (since == 2) {
                int many = Math.min(MARKS, stage.actors.size());
                at[i] = new float[many][];
                for (int k = 0; k < many; k++) {
                    Actor a = stage.actors.get(k);
                    at[i][k] = within(a.pos.x, a.pos.z, 0, 0, yard() - 1);
                }
                replan();
                f.sound("block.deepslate.break", 0, 2, 0, 3f, 0.5f);
            }
            if (since >= 0 && since < cycle()) {
                int to = t - (start(i) + back());
                if (feint[i] && since > 6 && since < 26) yaw = PI - 0.8 * sin(PI * (since - 6) / 20.0);
                if (feint[i] && since == 8) f.sound("block.grindstone.use", 0, 8, Z, 4f, 0.5f);
                if (to >= 0) yaw = PI * (1 - smooth(to / (float) turning()));
                int out = t - stares(i) - freeze();
                if (out >= 0) yaw = PI * smooth(out / (float) turning());
                if (to == 0) {
                    f.sound("entity.warden.roar", 0, 8, Z, 4f, 0.6f);
                    f.notice("It is turning - STOP!", 0xFF3333);
                }
                looking = t >= stares(i) && t < stares(i) + freeze();
                if (out == 0) f.notice("Move!", 0x88FF88);
            }
            if (at[i] == null) continue;
            int drop = t - falls(i);
            for (int k = 0; k < at[i].length; k++) {
                float x = at[i][k][0], z = at[i][k][1];
                if (drop >= -14 && drop < 8) {
                    Frame.State s = f.bone(stones[k]);
                    s.visible = true;
                    s.at(x, drop < 0 ? -drop * 0.9f : -0.25f * drop, z).scale(radius() / 2).rotY(k + t * 0.05);
                }
                if (drop < 0 && drop >= -22 && t % 4 == 0) halo(f, 0xFF5522, x, z, radius(), 0.15f, 14);
                if (drop == 0) boom(f, "entity.generic.explode", x, z, radius() * 0.5f);
            }
        }
        float sink = -13 * (1 - rise);
        f.bone(legs).at(0, sink, Z);
        f.bone(torso).at(0, sink, Z).rotY(yaw);
        Frame.State glare = f.bone(eyes).at(0, sink, Z).rotY(yaw);
        if (!looking) glare.hide();
        if (looking && t % 3 == 0) {
            f.dust(0xFF0000, 0, 11.1f, Z - 2, 8, 0.8f, 2);
            halo(f, 0xFF2222, 0, 0, yard() - 0.3f, 0.4f, 40);
        }
        if (t == 0) f.sound("entity.wither.spawn", 0, 6, Z, 2f, 0.5f);
    }
}
