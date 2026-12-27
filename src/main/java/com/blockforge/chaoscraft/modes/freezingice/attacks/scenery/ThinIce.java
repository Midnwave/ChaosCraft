package com.blockforge.chaoscraft.modes.freezingice.attacks.scenery;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.freezingice.attacks.display.FrostJob;

import java.util.ArrayList;
import java.util.List;

import static com.blockforge.chaoscraft.modes.freezingice.attacks.display.IceShapes.*;

/**
 * Something huge in armour of ice walks you down. You cannot hurt it, but the lake can: put a patch of
 * thin ice between you and let it walk in. The hole it leaves will drown you just as well.
 */
public class ThinIce extends FrostJob {
    private static final float RING = 5.8f, PATCH = 2.3f;
    private static final int PATCHES = 3, RISE = 30, FUSE = 30;

    private int need, sunk;
    private float pace, turn;
    private float x, z;
    private int born, fellAt = -100;
    private boolean falling;
    private float fx, fz;
    private final int[] broke = new int[PATCHES];
    private final List<float[]> stomps = new ArrayList<>();
    private Bone armour, shoulders;
    private Bone[] sheets, holes, floes;

    @Override
    protected void make() {
        need = Math.round(stage.option("sinkings"));
        pace = stage.option("walk-speed") * clamp(stage.speed(), 0.75f, 1.3f);
        turn = (float) (stage.random.nextDouble() * Math.PI * 2);
        place(0);

        sheets = new Bone[PATCHES];
        holes = new Bone[PATCHES];
        for (int i = 0; i < PATCHES; i++) {
            Bone sheet = sheets[i] = bone();
            disc(sheet, "black_stained_glass", PATCH, 0.04f, 0.04f, 5);
            for (int k = 0; k < 7; k++) {
                double a = k * 0.9 + i;
                beam(sheet, "white_stained_glass", 0, 0.09f, 0, sin(a) * PATCH * 0.95f, 0.09f, cos(a) * PATCH * 0.95f, 0.08f);
                beam(sheet, "white_stained_glass", sin(a) * PATCH * 0.5f, 0.1f, cos(a) * PATCH * 0.5f,
                        sin(a + 0.6) * PATCH * 0.8f, 0.1f, cos(a + 0.6) * PATCH * 0.8f, 0.06f);
            }
            Bone hole = holes[i] = bone();
            disc(hole, "black_concrete", PATCH, 0.05f, 0.05f, 5);
            disc(hole, "blue_stained_glass", PATCH * 0.92f, 0.04f, 0.1f, 4);
            for (int k = 0; k < 9; k++) {
                double a = k * Math.PI * 2 / 9;
                box(hole, "packed_ice", sin(a) * PATCH, 0.18f, cos(a) * PATCH, 0.8f, 0.3f, 0.4f).rotY(a).rotZ(0.2);
            }
        }
        armour = bone();
        box(armour, "blue_ice", 0, 4.3f, 0, 1.6f, 0.9f, 1.3f);
        box(armour, "packed_ice", 0, 3.0f, 0.62f, 1.9f, 1.5f, 0.4f);
        box(armour, "packed_ice", 0, 3.0f, -0.62f, 1.9f, 1.8f, 0.4f);
        for (int i = 0; i < 5; i++) spike(armour, (i - 2) * 0.35f, 4.7f, 0, 0.8f + (i % 2) * 0.5f, 0.25f);
        shoulders = bone();
        for (int side = -1; side <= 1; side += 2) {
            box(shoulders, "packed_ice", side * 1.55f, 4.0f, 0, 1.1f, 0.9f, 1.2f).rotZ(side * -0.2);
            spike(shoulders, side * 1.6f, 4.4f, 0, 1.3f, 0.45f);
            icicle(shoulders, side * 1.7f, 3.55f, 0.3f, 1.0f, 0.3f);
            icicle(shoulders, side * 1.5f, 3.55f, -0.3f, 0.7f, 0.26f);
        }
        floes = new Bone[12];
        for (int i = 0; i < floes.length; i++) {
            float[] at = around(i, floes.length, 13.4f, 0.1f);
            Bone floe = floes[i] = bone();
            box(floe, "packed_ice", at[0], 0.15f, at[1], 2.6f, 0.3f, 1.8f).rotY(i * 0.7);
            spike(floe, at[0], 0.3f, at[1], 1.4f + (i % 4) * 0.4f, 0.55f);
        }
    }

    /** Stands the colossus at the rim, well off any patch still whole. */
    private void place(int tick) {
        int gap = 0;
        for (int i = 0; i < PATCHES; i++) {
            float a = turn + (i + 0.5f) * (float) (Math.PI * 2 / PATCHES);
            float best = turn + (gap + 0.5f) * (float) (Math.PI * 2 / PATCHES);
            if (stage.target.distanceXZ(sin(a) * 11.5f, cos(a) * 11.5f) > stage.target.distanceXZ(sin(best) * 11.5f,
                    cos(best) * 11.5f)) gap = i;
        }
        float a = turn + (gap + 0.5f) * (float) (Math.PI * 2 / PATCHES);
        x = sin(a) * 11.5f;
        z = cos(a) * 11.5f;
        born = tick;
        falling = false;
    }

    private float[] patch(int i) {
        return around(i, PATCHES, RING, turn);
    }

    @Override
    protected int window() {
        return need * 230 + 160;
    }

    @Override
    protected String task() {
        return "Lead the colossus onto the thin ice";
    }

    @Override
    protected float yardRadius() {
        return 14;
    }

    private boolean up(int t) {
        return !falling && t >= born + RISE;
    }

    @Override
    protected List<Hit> hazards(int t) {
        List<Hit> zones = new ArrayList<>();
        if (up(t)) zones.add(new Hit.Circle(x, z, 1.5f, 0, 3));
        for (int i = 0; i < PATCHES; i++) {
            if (broke[i] > 0 && t > broke[i] + 30) {
                float[] p = patch(i);
                zones.add(new Hit.Circle(p[0], p[1], PATCH - 0.5f, 0, 1.5f));
            }
        }
        for (float[] stomp : stomps) {
            float r = 1.6f + (t - stomp[2]) * 0.3f;
            if (t >= stomp[2] && r < 9) zones.add(new Hit.Ring(stomp[0], stomp[1], r, 0.4f, 0, 0.6f));
        }
        return zones;
    }

    @Override
    protected void work(int t, Frame f) {
        if (falling) {
            if (t >= fellAt + 36 && sunk < need) {
                place(t);
                f.sound("entity.warden.emerge", x, 1, z, 4f, 1.2f);
            }
            replan();
            return;
        }
        replan();
        if (t < born + RISE || t < stage.warn()) return;
        boolean winding = false;
        for (float[] stomp : stomps) winding |= t >= stomp[2] - FUSE && t < stomp[2];
        if (!winding) {
            Actor prey = stage.target;
            float dx = prey.pos.x - x, dz = prey.pos.z - z;
            float d = length(dx, dz);
            if (d > 0.3f) {
                x += dx / d * pace;
                z += dz / d * pace;
            }
            if ((t - born) % 80 == 60) {
                stomps.add(new float[]{x, z, t + FUSE});
                f.sound("entity.iron_golem.damage", x, 3, z, 4f, 0.5f);
            }
        }
        for (int i = 0; i < PATCHES; i++) {
            float[] p = patch(i);
            if (broke[i] == 0 && length(x - p[0], z - p[1]) <= PATCH - 0.3f) {
                broke[i] = t;
                sunk++;
                falling = true;
                fellAt = t;
                fx = x;
                fz = z;
                thud(f, p[0], p[1]);
                f.sound("entity.generic.splash", p[0], 1, p[1], 5f, 0.5f);
                f.sound("entity.iron_golem.death", p[0], 1, p[1], 4f, 0.6f);
                f.particle("SPLASH", p[0], 0.5f, p[1], 200, 1.8f);
                f.particle("BUBBLE_POP", p[0], 0.5f, p[1], 80, 1.6f);
            }
        }
    }

    @Override
    protected boolean done() {
        return sunk >= need;
    }

    @Override
    protected void pose(int t, Frame f) {
        float rise = smooth(t / 24f);
        for (int i = 0; i < PATCHES; i++) {
            float[] p = patch(i);
            Frame.State sheet = f.bone(sheets[i]).at(p[0], -0.3f * (1 - rise), p[1]);
            Frame.State hole = f.bone(holes[i]).at(p[0], 0, p[1]);
            if (broke[i] > 0) {
                sheet.hide();
                if (t % 5 == 0) {
                    f.particle("BUBBLE_POP", p[0], 0.3f, p[1], 10, 1.3f);
                    f.particle("CLOUD", p[0], 0.3f, p[1], 3, 1.2f);
                }
            } else {
                hole.hide();
                if (t % 10 == i * 3) f.particle("WHITE_ASH", p[0], 0.3f, p[1], 8, 1.4f);
            }
        }
        for (Bone floe : floes) f.bone(floe).at(0, -3 * (1 - rise) + 0.06f * sin(t * 0.05), 0);

        float y = 0, gx = x, gz = z;
        if (falling) {
            float u = clamp01((t - fellAt) / 20f);
            y = -6 * u * u;
            gx = fx;
            gz = fz;
        } else if (t < born + RISE) {
            y = -5.5f * (1 - smooth((t - born) / (float) RISE));
            if (t % 3 == 0) f.particle("DUST_PLUME", x, 0.3f, z, 14, 1.2f);
        }
        float way = heading(stage.target.pos.x - gx, stage.target.pos.z - gz);
        boolean stepping = up(t) && t >= stage.warn();
        float sway = stepping ? sin(t * 0.3f) * 0.07f : 0;
        float lift = 0;
        for (float[] stomp : stomps) {
            int left = (int) stomp[2] - t;
            if (left > 0 && left <= FUSE) {
                lift = 0.9f * sin(Math.PI * (FUSE - left) / FUSE);
                if (t % 4 == 0) dustRing(f, stomp[0], stomp[1], 1.8f, 0xFF7755, 16);
            }
            if (left == 0 && !succeeded()) {
                thud(f, stomp[0], stomp[1]);
                chill(f, 2, stomp[0], stomp[1], 3);
            }
            float r = 1.6f + (t - stomp[2]) * 0.3f;
            if (left <= 0 && r < 9 && t % 2 == 0 && !succeeded()) dustRing(f, stomp[0], stomp[1], r, 0xCFF4FF, 44);
        }
        boolean gone = falling && t > fellAt + 22;
        if (!gone) f.prop("golem", "mob:iron_golem", gx, y + lift, gz, way, 2.0f);
        Frame.State chest = f.bone(armour).at(gx, y + lift, gz).rotY(way).rotZ(sway);
        Frame.State arms = f.bone(shoulders).at(gx, y + lift, gz).rotY(way).rotZ(-sway);
        if (gone) {
            chest.hide();
            arms.hide();
        }
        if (stepping) {
            if (t % 14 == 0) f.sound("entity.iron_golem.step", x, 0.5f, z, 4f, 0.5f);
            if (t % 3 == 0) frost(f, x, 0.4f, z, 8, 1.0f);
            chill(f, 1, x, z, 1.6f);
        }
        if (t % 6 == 0) frost(f, sin(t * 0.05) * 10, 5, cos(t * 0.04) * 10, 18, 4);
        if (t == 2) f.sound("block.glass.hit", 0, 1, 0, 5f, 0.4f);
    }

    @Override
    protected Coach wish(int t, Actor me) {
        if (falling) return Coach.NONE;
        int best = -1;
        float[] spot = null;
        float least = 0;
        for (int i = 0; i < PATCHES; i++) {
            if (broke[i] > 0) continue;
            float[] p = patch(i);
            float dx = p[0] - x, dz = p[1] - z;
            float d = Math.max(0.1f, length(dx, dz));
            float[] beyond = {p[0] + dx / d * 3.8f, p[1] + dz / d * 3.8f};
            float far = length(beyond[0], beyond[1]);
            if (far > 13) {
                beyond[0] *= 13 / far;
                beyond[1] *= 13 / far;
            }
            float cost = me.distanceXZ(beyond[0], beyond[1]) + d * 0.5f;
            if (best < 0 || cost < least) {
                best = i;
                spot = beyond;
                least = cost;
            }
        }
        return spot == null ? Coach.NONE : Coach.run(spot[0], spot[1], "Put thin ice between you");
    }
}
