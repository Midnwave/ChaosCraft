package com.blockforge.chaoscraft.modes.corruption.attacks.reflex;

import com.blockforge.chaoscraft.api.rig.*;

/**
 * A scanner drone bans anything that moves. Stand dead still, even as red lines flash past you, unless
 * one runs through you: then step off it and freeze again.
 */
public class AntiCheat extends Quick {
    private static final int SETTLE = 10;

    private int tags, length;
    private int[] lock, strike, bluff;
    private float[] bluffWay;
    private float width;
    private final float[][] tag = new float[10][], fake = new float[10][];
    private Bone drone, rotor, line, lie, blast;

    @Override
    protected void build() {
        tags = Math.round(stage.option("tags"));
        width = stage.option("lane-width") * stage.size();
        int fakes = Math.round(stage.option("fakes"));
        lock = new int[tags];
        strike = new int[tags];
        int still = stage.warn();
        int at = stage.warn() + 18;
        for (int i = 0; i < tags; i++) {
            lock[i] = at;
            strike[i] = at + notice();
            // Still until the drone marks you, then free to move until a moment after it strikes
            for (int t = still; t < lock[i] + 2; t++) plan(t, 1, new Hit.Motion(0, 0, 9));
            still = strike[i] + 4 + SETTLE;
            at = still + Math.max(14, ticks(20 + stage.random.nextInt(14)));
        }
        for (int t = still; t < at; t++) plan(t, 1, new Hit.Motion(0, 0, 9));
        length = at + 8;
        bluff = new int[fakes];
        bluffWay = new float[fakes];
        for (int k = 0; k < fakes; k++) {
            int i = stage.random.nextInt(tags);
            int from = i == 0 ? stage.warn() : strike[i - 1] + 4 + SETTLE;
            bluff[k] = from + stage.random.nextInt(Math.max(1, lock[i] - from - 6));
            bluffWay[k] = stage.random.nextFloat() * TAU;
        }
        drone = make(box("black_concrete", 0, 0, 0, 1.4f, 0.55f, 1.4f),
                box("iron_block", 0, 0.34f, 0, 0.8f, 0.14f, 0.8f),
                box("redstone_block", 0, -0.34f, 0.3f, 0.45f, 0.2f, 0.45f),
                box("red_stained_glass", 0, -1.1f, 0.3f, 0.16f, 1.4f, 0.16f));
        for (int sx = -1; sx <= 1; sx += 2) {
            for (int sz = -1; sz <= 1; sz += 2) {
                drone.add(box("iron_block", sx * 0.85f, 0.1f, sz * 0.85f, 0.2f, 0.3f, 0.2f));
                drone.add(box("iron_chain[axis=x]", sx * 0.55f, 0.1f, sz * 0.55f, 0.9f, 0.6f, 0.6f).rotY(sx * sz * 0.78));
            }
        }
        rotor = make(box("light_gray_concrete", 0, 0, 0, 0.9f, 0.04f, 0.12f),
                box("light_gray_concrete", 0, 0, 0, 0.12f, 0.04f, 0.9f));
        line = make(box("red_stained_glass", 0, 0.08f, 0, 1, 0.1f, 20), box("redstone_block", 0, 0.12f, 0, 0.12f, 0.08f, 20));
        lie = make(box("red_stained_glass", 0, 0.08f, 0, 1, 0.1f, 20), box("redstone_block", 0, 0.12f, 0, 0.12f, 0.08f, 20));
        blast = make(box("red_stained_glass", 0, 1.2f, 0, 1, 2.4f, 20));
        yard(Fence.circle(0, 0, 6));
    }

    @Override
    public int duration() {
        return length;
    }

    @Override
    protected void paint(int t, Frame f) {
        float rise = smooth(t / 16f);
        float x = sin(t * 0.045f) * 3, z = cos(t * 0.045f) * 3, y = 5 + (1 - rise) * 6 + sin(t * 0.2f) * 0.15f;
        pose(f, drone).at(x, y, z).rotY(towards(x, z, px(), pz()));
        pose(f, rotor).at(x, y + 0.55f, z).rotY(t * 1.3f);
        if (t % 3 == 0) f.dust(0xFF3050, px(), 0.05f, pz(), 2, 0.3f, 0.9f);
        for (int i = 0; i < tags; i++) {
            if (t == lock[i]) {
                float way = stage.random.nextFloat() * TAU;
                tag[i] = new float[]{px(), pz(), way};
                float dx = sin(way) * 10, dz = cos(way) * 10;
                plan(strike[i], 4, new Hit.Lane(px() - dx, pz() - dz, px() + dx, pz() + dz, width, 0, FULL));
                f.sound("block.note_block.pling", px(), 1, pz(), 2.5f, 0.6f);
                f.notice("FLAGGED - MOVE", 0xFF3050);
            }
            if (t == strike[i] + 6) {
                f.sound("block.note_block.bell", 0, 2, 0, 2f, 0.6f);
                f.notice("HOLD STILL", 0xFFFFFF);
            }
        }
        for (int k = 0; k < bluff.length; k++) {
            if (t != bluff[k]) continue;
            // Runs past you, never through
            float side = (k % 2 == 0 ? 1 : -1) * (width / 2 + 1.7f);
            fake[k] = new float[]{px() + cos(bluffWay[k]) * side, pz() - sin(bluffWay[k]) * side, bluffWay[k]};
            f.sound("block.note_block.pling", fake[k][0], 1, fake[k][1], 2.5f, 0.6f);
        }
        f.bone(line).hide();
        f.bone(lie).hide();
        f.bone(blast).hide();
        for (int i = 0; i < tags; i++) {
            if (tag[i] == null || t >= strike[i] + 6) continue;
            if (t < strike[i]) {
                pose(f, line).at(tag[i][0], 0, tag[i][1]).rotY(tag[i][2]).scale(width, 1, 1);
            } else {
                pose(f, blast).at(tag[i][0], 0, tag[i][1]).rotY(tag[i][2]).scale(width, 1, 1);
                if (t == strike[i]) {
                    f.sound("entity.generic.explode", tag[i][0], 1, tag[i][1], 1.3f, 1.5f);
                    for (int k = -4; k <= 4; k++) {
                        f.particle("ELECTRIC_SPARK", tag[i][0] + sin(tag[i][2]) * k * 1.6f, 1,
                                tag[i][1] + cos(tag[i][2]) * k * 1.6f, 6, 0.4f);
                    }
                }
            }
        }
        for (int k = 0; k < bluff.length; k++) {
            if (fake[k] != null && t < bluff[k] + 16) {
                pose(f, lie).at(fake[k][0], 0, fake[k][1]).rotY(fake[k][2]).scale(width, 1, 1);
            }
        }
    }

    @Override
    public int immunityTicks() {
        return 18;
    }
}
