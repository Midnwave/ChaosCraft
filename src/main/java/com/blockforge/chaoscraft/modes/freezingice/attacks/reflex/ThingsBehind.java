package com.blockforge.chaoscraft.modes.freezingice.attacks.reflex;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

import static com.blockforge.chaoscraft.modes.freezingice.attacks.display.IceShapes.*;

/**
 * Frozen dead claw their way up wherever you are not looking. Each one pounces unless you have turned to
 * face it, and some crack the floor under you while your back is to it.
 */
final class ThingsBehind extends Reflex {
    private static final float AWAY = 5.5f, CRACK = 1.6f;
    private static final int POUNCE = 6, POOL = 2;

    private float[][] spot, mark;
    private boolean[] cracks;
    private int gap, look;
    private final Bone[] wraiths = new Bone[POOL];
    private Bone frost;

    @Override
    protected float yard() {
        return 7;
    }

    @Override
    protected void make() {
        int n = count("wraiths"), marks = count("marks");
        spot = new float[n][];
        mark = new float[n][];
        cracks = new boolean[n];
        for (int left = Math.min(marks, n - 1), i = n - 1; left > 0 && i > 0; i -= 2, left--) cracks[i] = true;
        look = paced(stage.option("look-ticks"), 18);
        gap = Math.max(paced(44, 30), look + 12);
        for (int p = 0; p < POOL; p++) {
            Bone wraith = wraiths[p] = bone();
            box(wraith, "packed_ice", 0, 1.0f, 0, 0.8f, 1.2f, 0.5f).rotX(0.35);
            box(wraith, "blue_ice", 0, 1.9f, 0.35f, 0.6f, 0.6f, 0.55f);
            for (int side = -1; side <= 1; side += 2) {
                box(wraith, "sea_lantern", side * 0.15f, 1.95f, 0.64f, 0.14f, 0.1f, 0.06f).glow(0x66FFFF);
                beam(wraith, "packed_ice", side * 0.45f, 1.45f, 0.1f, side * 0.8f, 1.0f, 0.8f, 0.18f);
                for (int k = -1; k <= 1; k++) {
                    beam(wraith, "light_blue_stained_glass", side * 0.8f, 1.0f, 0.8f, side * (0.8f + k * 0.2f), 0.7f, 1.3f, 0.07f);
                }
                spike(wraith, side * 0.3f, 1.3f, -0.3f, 0.8f, 0.24f);
            }
            beam(wraith, "ice", 0, 0.6f, 0, 0, 0, -0.4f, 0.4f);
        }
        frost = bone();
        disc(frost, "blue_ice", 1, 0.06f, 0.04f, 4);
    }

    private int rises(int i) {
        return stage.warn() + 4 + i * gap;
    }

    private int pounce(int i) {
        return rises(i) + look;
    }

    @Override
    public int duration() {
        return pounce(spot.length - 1) + POUNCE + 14;
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        for (int i = 0; i < spot.length; i++) {
            if (spot[i] != null && t >= pounce(i) && t < pounce(i) + POUNCE) {
                hits.add(new Hit.Unseen(spot[i][0], spot[i][1], 0, 0, 24));
            }
            if (mark[i] != null && t >= pounce(i) && t < pounce(i) + 3) {
                hits.add(new Hit.Circle(mark[i][0], mark[i][1], CRACK, 0, 3));
            }
        }
        return hits;
    }

    @Override
    protected void pose(int t, Frame f) {
        f.bone(frost).hide();
        for (Bone wraith : wraiths) f.bone(wraith).hide();
        Actor prey = stage.target;
        for (int i = 0; i < spot.length; i++) {
            if (t == rises(i)) {
                float a = heading(prey.facing.x, prey.facing.z) + (float) Math.PI + random(-0.7f, 0.7f);
                spot[i] = new float[]{prey.pos.x + sin(a) * AWAY, prey.pos.z + cos(a) * AWAY};
                if (cracks[i]) mark[i] = new float[]{prey.pos.x, prey.pos.z};
                replan();
                f.sound("block.powder_snow.break", spot[i][0], 0.5f, spot[i][1], 4f, 0.5f);
                f.sound("entity.vex.ambient", spot[i][0], 1, spot[i][1], 4f, 0.5f);
                f.sound("block.glass.break", spot[i][0], 1, spot[i][1], 2f, 0.5f);
            }
            if (spot[i] == null) continue;
            int u = t - rises(i);
            if (u < 0 || t >= pounce(i) + POUNCE + 8) continue;
            float x = spot[i][0], z = spot[i][1];
            float yaw = heading(prey.pos.x - x, prey.pos.z - z);
            float leap = smooth((t - pounce(i)) / (float) POUNCE);
            float px = lerp(x, prey.pos.x, leap * 0.75f), pz = lerp(z, prey.pos.z, leap * 0.75f);
            float up = smooth(u / 9f);
            if (t < pounce(i) + POUNCE) {
                f.bone(wraiths[i % POOL]).at(px, -2.4f * (1 - up) + 1.2f * sin(Math.PI * leap), pz).rotY(yaw)
                        .rotX(0.5f * leap);
                f.prop("shade" + i, "mob:vex", px, 2.7f - 2.4f * (1 - up), pz, yaw, 1.4f);
            } else if (t == pounce(i) + POUNCE) {
                shatter(f, px, 1.2f, pz);
            }
            if (t < pounce(i) && t % 4 == 0) f.dust(0x66FFFF, x, 2.0f, z, 4, 0.4f, 1.6f);
            if (t == pounce(i) - 8) f.sound("entity.vex.charge", x, 1, z, 4f, 0.7f);
            if (t == pounce(i)) f.sound("entity.player.attack.sweep", prey.pos.x, 1, prey.pos.z, 3f, 0.6f);
            if (mark[i] != null && t < pounce(i) + 8) {
                float grow = clamp01(u / (float) look);
                f.bone(frost).at(mark[i][0], 0, mark[i][1]).scale(CRACK * grow, 1, CRACK * grow);
                if (t == pounce(i)) {
                    ice(f, mark[i][0], mark[i][1]);
                }
            }
        }
    }

    private static void ice(Frame f, float x, float z) {
        f.particle("ITEM_SNOWBALL", x, 0.5f, z, 20, 0.8f);
        f.sound("block.glass.break", x, 0.5f, z, 3f, 0.6f);
        chill(f, 3, x, z, CRACK);
    }
}
