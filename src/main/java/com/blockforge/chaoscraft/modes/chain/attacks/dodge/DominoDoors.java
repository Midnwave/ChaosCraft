package com.blockforge.chaoscraft.modes.chain.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

/**
 * Cell doors stand themselves up in long winding lines, like dominoes, and topple one after another.
 * Each line bends toward you as it is laid: get out of its way, and watch for the second one.
 */
public class DominoDoors extends ZoneScript {
    private static final int LINES = 2;
    private static final int STANDS = 24;
    private static final float SPACING = 2.2f;

    private int count, step;
    private final int[] start = new int[LINES];
    private final int[] made = new int[LINES];
    private float[][] x, z, heading;
    private Bone[][] doors;
    private float yard, reach, width, steer;

    @Override
    protected void build() {
        count = Math.round(stage.option("doors"));
        steer = stage.option("steering");
        step = Math.max(5, Math.round(7 / stage.speed()));
        yard = 10 * stage.size();
        reach = 3 * stage.size();
        width = 2.2f * stage.size();
        x = new float[LINES][count];
        z = new float[LINES][count];
        heading = new float[LINES][count];
        doors = new Bone[LINES][count];
        double from = stage.random.nextDouble() * Math.PI * 2;
        for (int line = 0; line < LINES; line++) {
            start[line] = Math.max(0, stage.warn() - STANDS) + line * 44;
            x[line][0] = sin(from + line * Math.PI) * yard;
            z[line][0] = cos(from + line * Math.PI) * yard;
            for (int k = 0; k < count; k++) {
                Bone door = bone();
                IronWorks.box(door, "iron_block", 0, 1.45f, 0, 1.9f * stage.size(), 2.9f, 0.22f);
                IronWorks.box(door, "netherite_block", 0, 0.55f, 0, 2.0f * stage.size(), 0.2f, 0.3f);
                IronWorks.box(door, "netherite_block", 0, 2.35f, 0, 2.0f * stage.size(), 0.2f, 0.3f);
                IronWorks.box(door, "black_concrete", 0, 1.95f, 0, 0.7f, 0.45f, 0.26f);
                IronWorks.box(door, line == 0 ? "gold_block" : "waxed_copper_block", 0.55f, 1.35f, 0, 0.22f, 0.22f, 0.36f);
                doors[line][k] = door;
            }
        }
        rail(fence(0));
    }

    @Override
    public Fence fence(int t) {
        return Fence.circle(0, 0, yard + 0.6f);
    }

    private int born(int line, int k) {
        return start[line] + k * step;
    }

    @Override
    public int duration() {
        return born(LINES - 1, count - 1) + STANDS + 16;
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        for (int line = 0; line < LINES; line++) {
            for (int k = 0; k < made[line]; k++) {
                int fall = born(line, k) + STANDS;
                if (t < fall || t >= fall + 3) continue;
                hits.add(new Hit.Lane(x[line][k], z[line][k], x[line][k] + sin(heading[line][k]) * reach,
                        z[line][k] + cos(heading[line][k]) * reach, width, 0, 2.5f));
            }
        }
        return hits;
    }

    /** Stands door k up: one step on from the last, turned a little toward the player. */
    private void lay(int line, int k) {
        if (k > 0) {
            x[line][k] = x[line][k - 1] + sin(heading[line][k - 1]) * SPACING;
            z[line][k] = z[line][k - 1] + cos(heading[line][k - 1]) * SPACING;
        }
        float to = (float) Math.atan2(stage.target.pos.x - x[line][k], stage.target.pos.z - z[line][k]);
        if (k == 0) {
            heading[line][k] = to;
            return;
        }
        float turn = wrap(to - heading[line][k - 1]);
        heading[line][k] = heading[line][k - 1] + Math.max(-steer, Math.min(steer, turn));
    }

    @Override
    protected void show(int t, Frame f) {
        for (int line = 0; line < LINES; line++) {
            while (made[line] < count && t >= born(line, made[line])) {
                int k = made[line]++;
                lay(line, k);
                replan();
                f.sound("block.iron_door.close", x[line][k], 1, z[line][k], 2f, 1.4f);
                f.particle("CRIT", x[line][k], 0.2f, z[line][k], 10, 0.6f);
            }
            for (int k = 0; k < count; k++) {
                Frame.State door = f.bone(doors[line][k]);
                int since = t - born(line, k);
                if (k >= made[line] || since > STANDS + 14) {
                    door.hide();
                    continue;
                }
                float tip = clamp01((since - STANDS + 8) / 8f);
                float y = -3 * (1 - smooth(since / 6f)) - 0.8f * smooth((since - STANDS - 6) / 8f);
                door.at(x[line][k], y, z[line][k]).rotY(heading[line][k]).rotX(tip * tip * Math.PI / 2);
                if (since == STANDS) {
                    float mx = x[line][k] + sin(heading[line][k]) * reach / 2;
                    float mz = z[line][k] + cos(heading[line][k]) * reach / 2;
                    f.sound("block.anvil.land", mx, 0, mz, 1.6f, 0.6f + 0.5f * k / count);
                    f.particle("CAMPFIRE_COSY_SMOKE", mx, 0.2f, mz, 6, 0.8f);
                }
            }
        }
        if (t == 0) f.sound("block.chain.place", 0, 3, 0, 3f, 0.5f);
        if (t == Math.max(1, stage.warn() - 20)) f.notice("The doors are lining up on you: get out of the row", 0xFFA030);
    }

    @Override
    public int immunityTicks() {
        return 14;
    }
}
