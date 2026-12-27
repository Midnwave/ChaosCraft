package com.blockforge.chaoscraft.modes.freezingice.attacks.scenery;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.freezingice.attacks.display.FrostJob;

import java.util.ArrayList;
import java.util.List;

import static com.blockforge.chaoscraft.modes.freezingice.attacks.display.IceShapes.*;

/**
 * A flock stands frozen in the snow and one of them is not a sheep. The rest never move; the other
 * one turns its head to follow you. Strike it before it has you.
 */
public class WrongSheep extends FrostJob {
    private static final int FLOCK = 6, MOVE = 30, REACHING = 30;

    private int rounds, gap, found;
    private int real, movedAt = -MOVE, shownAt = -100;
    private float[][] spots;
    private int[] slot, from;
    private float[] facing;
    private float turn, gazeX, gazeZ = 6;
    private final List<float[]> limbs = new ArrayList<>();
    private Bone horror, fence, pen;
    private Bone[] tendrils;

    @Override
    protected void make() {
        rounds = Math.round(stage.option("rounds"));
        gap = Math.max(34, Math.round(stage.option("lash-gap") / stage.speed()));
        turn = (float) (stage.random.nextDouble() * Math.PI * 2);
        spots = new float[FLOCK][];
        slot = new int[FLOCK];
        from = new int[FLOCK];
        facing = new float[FLOCK];
        for (int i = 0; i < FLOCK; i++) {
            spots[i] = around(i, FLOCK, i % 2 == 0 ? 6.2f : 8.6f, turn);
            slot[i] = from[i] = i;
            facing[i] = (float) (stage.random.nextDouble() * Math.PI * 2);
        }
        real = stage.random.nextInt(FLOCK);

        horror = bone();
        box(horror, "crimson_hyphae", 0, 1.5f, 0, 1.4f, 1.8f, 1.2f).rotY(0.5).rotZ(0.2);
        box(horror, "white_wool", 0.7f, 0.9f, 0.2f, 0.8f, 0.8f, 0.8f).rotX(0.6);
        box(horror, "black_wool", -0.6f, 2.7f, 0, 0.6f, 0.6f, 0.6f).rotZ(0.5);
        for (int i = 0; i < 9; i++) {
            double a = i * 0.7;
            beam(horror, i % 2 == 0 ? "crimson_stem" : "sculk", 0, 1.6f, 0, sin(a) * 2.2f, 1.0f + (i % 4) * 0.8f,
                    cos(a) * 2.2f, 0.2f);
        }
        for (int i = 0; i < 6; i++) {
            box(horror, "ochre_froglight", sin(i * 1.3) * 0.7f, 1.2f + i * 0.25f, cos(i * 1.3) * 0.7f, 0.18f, 0.18f, 0.18f)
                    .glow(0xFFCC00);
        }
        tendrils = new Bone[3];
        for (int i = 0; i < tendrils.length; i++) bar(tendrils[i] = bone(), "crimson_hyphae", 0.55f);
        fence = bone();
        for (int i = 0; i < 22; i++) {
            float[] at = around(i, 22, 11.6f, 0.1f);
            box(fence, "spruce_fence", at[0], 0.6f, at[1], 1.0f, 1.2f, 1.0f).rotY(i * Math.PI * 2 / 22);
            if (i % 3 == 0) box(fence, "snow_block", at[0], 1.3f, at[1], 0.5f, 0.18f, 0.5f);
        }
        pen = bone();
        disc(pen, "snow_block", 2.6f, 0.04f, 0.03f, 5);
        box(pen, "hay_block", 1.4f, 0.3f, 0.6f, 1.0f, 0.6f, 0.7f).rotY(0.5);
        box(pen, "hay_block", -0.9f, 0.3f, -1.2f, 1.0f, 0.6f, 0.7f).rotY(1.9);
        box(pen, "redstone_block", 0.3f, 0.07f, 0.9f, 0.8f, 0.03f, 0.5f).rotY(0.8);
    }

    @Override
    protected int window() {
        return rounds * 130 + 130;
    }

    @Override
    protected String task() {
        return "One of the flock is watching you. Strike it";
    }

    @Override
    protected float yardRadius() {
        return 13;
    }

    private float[] where(int i, int t) {
        float u = smooth((t - movedAt) / (float) MOVE);
        float[] a = spots[from[i]], b = spots[slot[i]];
        float swirl = sin(Math.PI * u) * 2.0f;
        float dx = b[0] - a[0], dz = b[1] - a[1];
        float d = Math.max(0.1f, length(dx, dz));
        return new float[]{lerp(a[0], b[0], u) - dz / d * swirl, lerp(a[1], b[1], u) + dx / d * swirl};
    }

    @Override
    protected List<Hit> hazards(int t) {
        List<Hit> zones = new ArrayList<>();
        for (float[] limb : limbs) {
            if (t >= limb[4] && t < limb[4] + 3) zones.add(new Hit.Lane(limb[0], limb[1], limb[2], limb[3], 1.4f, 0, 3));
        }
        return zones;
    }

    /** A limb shoots out of one of the flock, through where someone stands and on. */
    private void lash(int sheep, Actor prey, int at) {
        float[] p = where(sheep, at);
        float dx = prey.pos.x - p[0], dz = prey.pos.z - p[1];
        float d = Math.max(0.1f, length(dx, dz));
        limbs.add(new float[]{p[0], p[1], p[0] + dx / d * (d + 6), p[1] + dz / d * (d + 6), at});
        replan();
    }

    private void shuffle(int t) {
        System.arraycopy(slot, 0, from, 0, FLOCK);
        for (int i = FLOCK - 1; i > 0; i--) {
            int k = stage.random.nextInt(i + 1);
            int swap = slot[i];
            slot[i] = slot[k];
            slot[k] = swap;
        }
        real = stage.random.nextInt(FLOCK);
        movedAt = t;
    }

    @Override
    protected void work(int t, Frame f) {
        if (t >= stage.warn() - 10 && Math.floorMod(t - stage.warn(), gap) == 0 && t - movedAt >= MOVE) {
            Actor prey = stage.actors.get(limbs.size() % stage.actors.size());
            lash(stage.random.nextInt(FLOCK), prey, t + REACHING);
        }
    }

    @Override
    public void onStrike(String id, Actor by) {
        if (now - movedAt < MOVE) return;
        int i = Integer.parseInt(id.substring(5));
        if (i == real) {
            found++;
            shownAt = now;
            float[] p = where(i, now);
            gazeX = p[0];
            gazeZ = p[1];
            shuffle(now);
        } else {
            lash(i, by, now + 26);
        }
    }

    @Override
    protected boolean done() {
        return found >= rounds;
    }

    @Override
    protected void pose(int t, Frame f) {
        float rise = smooth(t / 24f);
        f.bone(fence).at(0, -2 * (1 - rise), 0);
        f.bone(pen).at(0, 0, 0).scale(rise, 1, rise);
        boolean still = t - movedAt >= MOVE;
        for (int i = 0; i < FLOCK; i++) {
            float[] p = where(i, t);
            float yaw = still ? facing[i] : heading(spots[slot[i]][0] - p[0], spots[slot[i]][1] - p[1]);
            if (still && i == real && !succeeded()) yaw = heading(stage.target.pos.x - p[0], stage.target.pos.z - p[1]);
            f.prop("sheep" + i, "mob:sheep", p[0], -1.5f * (1 - rise), p[1], yaw, 1.4f);
            if (still && !succeeded() && t > 6) f.target("sheep" + i, p[0], 1.0f, p[1], 0.8f);
            if (!still && t % 2 == 0) frost(f, p[0], 0.5f, p[1], 6, 0.6f);
            if (still && t % 12 == i * 2) f.particle("WHITE_SMOKE", p[0] + sin(yaw) * 0.8f, 1.4f, p[1] + cos(yaw) * 0.8f, 2, 0.08f);
        }

        Frame.State beast = f.bone(horror).at(gazeX, 0, gazeZ);
        int since = t - shownAt;
        if (since < 0 || since > 16) beast.hide();
        else {
            float u = smooth(since / 4f) * (1 - smooth((since - 9) / 7f));
            beast.rotY(since * 0.3).scale(0.3f + u * 1.1f);
            if (since == 0) {
                f.sound("entity.sheep.hurt", gazeX, 1.5f, gazeZ, 5f, 0.3f);
                f.sound("entity.warden.death", gazeX, 1.5f, gazeZ, 3f, 1.6f);
                f.particle("SQUID_INK", gazeX, 1.5f, gazeZ, 60, 1);
                f.particle("DAMAGE_INDICATOR", gazeX, 1.8f, gazeZ, 30, 1);
            }
        }

        for (Bone tendril : tendrils) f.bone(tendril).hide();
        int used = 0;
        for (float[] limb : limbs) {
            int left = (int) limb[4] - t;
            if (succeeded() || left > REACHING || left < -8) continue;
            if (left > 0 && t % 3 == 0) {
                for (float u = 0.06f; u < 1; u += 0.08f) {
                    f.dust(0x991122, lerp(limb[0], limb[2], u), 0.2f, lerp(limb[1], limb[3], u), 2, 0.2f, 1.3f);
                }
                f.particle("SCULK_SOUL", limb[0], 1.5f, limb[1], 2, 0.2f);
            }
            if (left == REACHING - 1) f.sound("block.sculk.spread", limb[0], 1, limb[1], 4f, 0.5f);
            if (left <= 0 && used < tendrils.length) {
                float out = 1 - smooth((-left - 3) / 5f);
                stretch(f, tendrils[used++], limb[0], 1.0f, limb[1], lerp(limb[0], limb[2], out), 0.7f,
                        lerp(limb[1], limb[3], out)).visible = true;
                if (left == 0) {
                    f.sound("entity.player.attack.sweep", limb[0], 1, limb[1], 4f, 0.5f);
                    for (float u = 0.1f; u < 1; u += 0.12f) {
                        f.particle("CRIMSON_SPORE", lerp(limb[0], limb[2], u), 1, lerp(limb[1], limb[3], u), 12, 0.6f);
                        frost(f, lerp(limb[0], limb[2], u), 0.4f, lerp(limb[1], limb[3], u), 4, 0.5f);
                    }
                    chill(f, 1, 0, 0, 13);
                }
            }
        }
        if (t % 5 == 0) frost(f, sin(t * 0.06) * 8, 5, cos(t * 0.05) * 8, 18, 4);
        if (t % 45 == 12 && !succeeded()) f.sound("entity.sheep.ambient", spots[real][0], 1, spots[real][1], 3f, 0.4f);
        if (t == movedAt + 2) f.sound("entity.breeze.wind_burst", 0, 1, 0, 4f, 0.7f);
    }

    @Override
    protected Coach wish(int t, Actor me) {
        if (t - movedAt < MOVE || t < 14) return Coach.NONE;
        float[] p = spots[slot[real]];
        float d = Math.max(0.1f, length(p[0], p[1]));
        Coach go = Coach.run(p[0] - p[0] / d * 2.2f, p[1] - p[1] / d * 2.2f, "Strike the one watching you")
                .lookingAt(p[0], p[1]);
        return me.distanceXZ(p[0], p[1]) <= 3.5f ? go.striking("sheep" + real) : go;
    }
}
