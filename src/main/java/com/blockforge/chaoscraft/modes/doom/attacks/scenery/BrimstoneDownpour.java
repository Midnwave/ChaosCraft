package com.blockforge.chaoscraft.modes.doom.attacks.scenery;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.doom.attacks.display.DoomFree;
import org.joml.Vector3f;

import static com.blockforge.chaoscraft.modes.doom.attacks.display.DoomParts.*;

/**
 * Burning rain in squalls. Get under a stone canopy, and watch which one is smoking: the rain eats it
 * through, so it is gone before the next squall.
 */
public class BrimstoneDownpour extends DoomFree {
    private static final float RING = 6;

    private Bone[] shelters;
    private float[][] spots;
    private int[] order;
    private int count;

    @Override
    protected void build() {
        count = Math.round(stage.option("shelters"));
        shelters = new Bone[count];
        spots = new float[count][];
        order = new int[count];
        float turn = stage.random.nextFloat() * TAU;
        float wide = stage.option("roof");
        for (int i = 0; i < count; i++) {
            order[i] = i;
            double a = turn + TAU * i / count;
            spots[i] = new float[]{sin(a) * RING, cos(a) * RING};
            shelters[i] = bone();
            float half = wide / 2;
            for (int c = 0; c < 4; c++) {
                shelters[i].add(block("blackstone_wall", c % 2 == 0 ? -half : half, 1.5f, c < 2 ? -half : half,
                        0.4f, 3, 0.4f));
            }
            shelters[i].add(block("polished_blackstone", 0, 3.15f, 0, wide + 0.3f, 0.3f, wide + 0.3f));
            shelters[i].add(block("polished_blackstone_bricks", 0, 3.45f, 0, wide * 0.65f, 0.3f, wide * 0.65f));
            shelters[i].add(block("soul_lantern", 0, 2.75f, 0, 0.45f, 0.45f, 0.45f));
        }
        for (int i = count - 1; i > 0; i--) {
            int j = stage.random.nextInt(i + 1);
            int swap = order[i];
            order[i] = order[j];
            order[j] = swap;
        }
        rail(fence(0));
    }

    @Override
    public Fence fence(int t) {
        return Fence.circle(0, 0, 12);
    }

    private int squalls() {
        return count - 1;
    }

    private int rain() {
        return ticks(stage.option("rain-ticks"));
    }

    private int lull() {
        return Math.round(stage.option("lull-ticks"));
    }

    private int start(int k) {
        return stage.warn() + 34 + k * (rain() + lull());
    }

    @Override
    public int duration() {
        return start(squalls() - 1) + rain() + 30;
    }

    /** The squall falling now or next to fall. */
    private int squall(int t) {
        for (int k = 0; k < squalls(); k++) if (t < start(k) + rain()) return k;
        return squalls() - 1;
    }

    private boolean raining(int t) {
        int k = squall(t);
        return t >= start(k) && t < start(k) + rain();
    }

    private boolean fallen(int i, int t) {
        for (int k = 0; k < squalls(); k++) {
            if (order[k] == i && t >= start(k) + rain()) return true;
        }
        return false;
    }

    @Override
    protected void draw(int t, Frame f) {
        float rise = smooth(t / 26f);
        int k = squall(t);
        boolean wet = raining(t);
        if (wet) f.hit(new Hit.Gaze(new Vector3f(0, 160, 0), 0, 0, 14));
        for (int i = 0; i < count; i++) {
            Frame.State roof = f.bone(shelters[i]).at(spots[i][0], -4 * (1 - rise), spots[i][1]);
            if (fallen(i, t)) roof.hide();
            if (i == order[k] && !fallen(i, t) && t > stage.warn() && t % 3 == 0) {
                f.particle("LARGE_SMOKE", spots[i][0], 3.8f, spots[i][1], 6, 1.2f);
                halo(f, 0xFF2222, spots[i][0], spots[i][1], 1, 3.9f, 10);
            } else if (!fallen(i, t) && t % 8 == 0) {
                halo(f, 0x55FF66, spots[i][0], spots[i][1], 1, 0.15f, 10);
            }
        }
        for (int j = 0; j < squalls(); j++) {
            if (t == start(j) - 30) {
                f.notice("Get under cover!", 0xFFAA33);
                f.sound("entity.lightning_bolt.thunder", 0, 10, 0, 3f, 0.6f);
            }
            if (t == start(j)) f.sound("item.firecharge.use", 0, 6, 0, 4f, 0.5f);
            if (t == start(j) + rain()) {
                int i = order[j];
                f.sound("block.deepslate.break", spots[i][0], 2, spots[i][1], 4f, 0.5f);
                f.sound("entity.generic.explode", spots[i][0], 2, spots[i][1], 2f, 1.2f);
                f.particle("EXPLOSION", spots[i][0], 2.5f, spots[i][1], 8, 1.3f);
                f.particle("LAVA", spots[i][0], 2, spots[i][1], 30, 1.3f);
            }
        }
        if (wet) {
            if (t % 2 == 0) {
                for (int i = 0; i < 60; i++) {
                    float a = stage.random.nextFloat() * TAU, r = (float) Math.sqrt(stage.random.nextFloat()) * 12;
                    float x = sin(a) * r, z = cos(a) * r;
                    boolean under = false;
                    for (int s = 0; s < count; s++) {
                        under |= !fallen(s, t) && Math.hypot(x - spots[s][0], z - spots[s][1]) < stage.option("roof") / 2;
                    }
                    f.particle(i % 3 == 0 ? "FLAME" : "FALLING_LAVA", x, under ? 3.7f : stage.random.nextFloat() * 5 + 0.2f,
                            z, 1, 0.15f);
                }
            }
            if (t % 7 == 0) f.sound("block.fire.ambient", 0, 3, 0, 4f, 0.7f);
        } else if (t % 5 == 0) {
            f.particle("ASH", 0, 5, 0, 40, 8);
        }
        for (int i = 0; i < 14; i++) {
            float phase = (t * 0.055f + i * 0.37f) % 1;
            float a = i * 2.39f, r = 3 + (i % 5) * 2;
            if (wet) f.prop("drop" + i, "item:fire_charge", sin(a) * r, 11 - 10.6f * phase, cos(a) * r, 0, 1.1f);
        }
    }

    @Override
    public Coach coach(int t, Actor me) {
        int k = squall(t);
        int best = -1;
        for (int i = 0; i < count; i++) {
            boolean doomed = false;
            for (int j = 0; j <= k; j++) doomed |= order[j] == i;
            if (!doomed && (best < 0 || me.distanceXZ(spots[i][0], spots[i][1])
                    < me.distanceXZ(spots[best][0], spots[best][1]))) {
                best = i;
            }
        }
        return best < 0 ? Coach.NONE : Coach.run(spots[best][0], spots[best][1], "Under the sound roof");
    }

    @Override
    public boolean givesCover(Bone bone) {
        for (Bone shelter : shelters) if (shelter == bone) return true;
        return false;
    }
}
