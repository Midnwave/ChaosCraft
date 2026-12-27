package com.blockforge.chaoscraft.modes.devilsdream.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

/**
 * A red moon with a single eye wheels round the sky. When the eye is open you must not look at it, but
 * its tears fall where you stand, so you have to move without watching the sky.
 */
final class BleedingMoon extends DreamScript {
    private static final float YARD = 9;
    private static final float ORBIT = 15;
    private static final int DROPS = 9;

    private Bone moon, iris, lidTop, lidBottom;
    private final Bone[] tears = new Bone[DROPS];
    private final Bone[] pools = new Bone[DROPS];
    private final float[][] spot = new float[DROPS][];
    private final int[] shed = new int[DROPS];
    private int first, end, next, count, way;
    private float turned, size;

    @Override
    protected void build() {
        first = stage.warn();
        end = first + Math.round(stage.option("active-ticks"));
        turned = roll(0, TAU);
        way = stage.random.nextBoolean() ? 1 : -1;
        size = 3.2f * stage.size();
        moon = bone();
        Dream.orb(moon, "red_nether_bricks", 0, 0, 0, size);
        for (int i = 0; i < 12; i++) {
            double a = i * 2.4;
            Dream.box(moon, "magma_block", sin(a) * size * 0.75f, cos(a * 1.7) * size * 0.8f, -size * 0.75f,
                    size * 0.18f, size * 0.18f, size * 0.3f);
        }
        iris = bone();
        Dream.box(iris, "smooth_quartz", 0, 0, -size * 1.08f, size * 1.3f, size * 0.7f, 0.2f);
        Dream.box(iris, "shroomlight", 0, 0, -size * 1.14f, size * 0.55f, size * 0.55f, 0.2f);
        Dream.box(iris, "black_concrete", 0, 0, -size * 1.2f, size * 0.14f, size * 0.5f, 0.2f);
        lidTop = bone();
        lidBottom = bone();
        Dream.box(lidTop, "nether_wart_block", 0, 0, -size * 1.24f, size * 1.45f, size * 0.42f, 0.25f);
        Dream.box(lidBottom, "nether_wart_block", 0, 0, -size * 1.24f, size * 1.45f, size * 0.42f, 0.25f);
        for (int i = 0; i < DROPS; i++) {
            tears[i] = bone();
            Dream.orb(tears[i], "redstone_block", 0, 0.5f, 0, 0.55f);
            tears[i].add(Dream.part("red_stained_glass", 0, 1.35f, 0, 0.45f, 0.9f, 0.45f).rotY(PI / 4));
            Dream.box(tears[i], "red_stained_glass", 0, 2.0f, 0, 0.2f, 0.6f, 0.2f);
            pools[i] = bone();
            Dream.disc(pools[i], "red_concrete", 1.6f, 0.08f, 0.05f, 4);
            shed[i] = -1000;
        }
        next = Math.max(6, first - 6);
        hold(Fence.circle(0, 0, YARD));
    }

    private float[] moonAt(int t) {
        return polar(turned + way * 0.011f * t, ORBIT);
    }

    private int cycle() {
        return openTicks() + Math.max(20, ticks(28));
    }

    private int openTicks() {
        return Math.max(22, ticks(stage.option("open-ticks")));
    }

    private boolean open(int t) {
        int since = t - first;
        return since >= 0 && t < end && since % cycle() < openTicks();
    }

    @Override
    public int duration() {
        return end + 20;
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>(6);
        if (open(t) && open(t - 6)) {
            float[] at = moonAt(t);
            hits.add(new Hit.Stare(at[0], at[1], 0, 0, YARD + 2));
        }
        for (int i = 0; i < DROPS; i++) {
            int into = t - (shed[i] + lead());
            if (spot[i] != null && into >= 0 && into < 5) {
                hits.add(new Hit.Circle(spot[i][0], spot[i][1], 1.6f, 0, 3));
            }
        }
        return hits;
    }

    private void shed(int t, float x, float z) {
        int slot = count++ % DROPS;
        spot[slot] = within(x, z, YARD - 0.5f);
        shed[slot] = t;
    }

    @Override
    protected void show(int t, Frame f) {
        if (t == next && t + lead() < end) {
            float x = stage.target.pos.x, z = stage.target.pos.z;
            shed(t, x, z);
            for (int i = 0; i < 2; i++) {
                float a = roll(0, TAU), r = roll(3, 5);
                shed(t, x + sin(a) * r, z + cos(a) * r);
            }
            replan();
            next = t + Math.max(20, ticks(30));
            f.sound("block.pointed_dripstone.drip_lava", x, 6, z, 3, 0.5f);
        }
        float rise = smooth(t / (float) Math.max(16, first));
        float[] at = moonAt(t);
        float height = -3 + 12 * rise;
        float yaw = (float) Math.atan2(at[0], at[1]);
        put(f, moon, at[0], height, at[1]).rotY(yaw);
        put(f, iris, at[0], height, at[1]).rotY(yaw);
        int since = t - first;
        float gap = open(t) ? smooth((since % cycle()) / 6f) * (1 - smooth((since % cycle() - openTicks() + 5) / 5f)) : 0;
        float twitch = !open(t) && open(t + 14) && t % 4 < 2 ? 0.25f : 0;
        put(f, lidTop, at[0], height + size * (0.18f + 0.4f * gap) + twitch, at[1]).rotY(yaw);
        put(f, lidBottom, at[0], height - size * (0.18f + 0.4f * gap) - twitch, at[1]).rotY(yaw);
        if (open(t) && t % 4 == 0) {
            for (int k = 1; k < 8; k++) {
                float u = k / 10f;
                f.dust(0xFF1010, lerp(at[0], stage.target.pos.x, u), lerp(height, 1.5f, u),
                        lerp(at[1], stage.target.pos.z, u), 1, 0.05f, 1.6f);
            }
        }
        for (int i = 0; i < DROPS; i++) {
            Frame.State tear = f.bone(tears[i]);
            Frame.State pool = f.bone(pools[i]);
            tear.hide();
            pool.hide();
            if (spot[i] == null) continue;
            int into = t - (shed[i] + lead());
            if (into < -lead() || into > 14) continue;
            float x = spot[i][0], z = spot[i][1];
            if (into < 0) {
                tear.visible = true;
                tear.at(x, 11 * smooth(-into / (float) lead()), z);
            } else {
                pool.visible = true;
                pool.at(x, 0, z).scale(into < 6 ? 1 : 1 - (into - 6) / 8f, 1, into < 6 ? 1 : 1 - (into - 6) / 8f);
            }
            if (into == 0) {
                f.sound("block.slime_block.break", x, 0.3f, z, 3, 0.5f);
                f.particle("LAVA", x, 0.3f, z, 10, 0.6f);
            }
        }
        if (since >= 0 && t < end && since % cycle() == 0) f.sound("entity.elder_guardian.ambient", at[0], height, at[1], 4, 0.5f);
        if (!open(t) && open(t + 14) && !open(t + 13)) {
            f.sound("block.conduit.ambient.short", at[0], height, at[1], 4, 0.5f);
            f.notice("The moon is waking. Do not look up at it", 0xFF3030);
        }
        if (t == 0) f.sound("entity.wither.ambient", 0, 8, 0, 3, 0.5f);
    }

    @Override
    public int immunityTicks() {
        return 16;
    }
}
