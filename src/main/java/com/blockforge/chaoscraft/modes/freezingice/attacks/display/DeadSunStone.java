package com.blockforge.chaoscraft.modes.freezingice.attacks.display;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

import static com.blockforge.chaoscraft.modes.freezingice.attacks.display.IceShapes.*;

/**
 * An old sundial that once held back the winter. Stand on its plate until the sun stone burns again,
 * stepping between its quarters as each one falls into killing shadow.
 */
public class DeadSunStone extends FrostJob {
    private static final float RADIUS = 3.3f, FUSE = 30;

    private int gap;
    private float cx, cz;
    private Tasks.Charge charge;
    private final List<int[]> shadows = new ArrayList<>();
    private Bone plate, gnomon, sun, arches;
    private Bone[] lamps, shade;

    @Override
    protected void make() {
        gap = Math.max(34, Math.round(stage.option("shadow-gap") / stage.speed()));
        double a = stage.random.nextDouble() * Math.PI * 2;
        cx = sin(a) * 5.2f;
        cz = cos(a) * 5.2f;
        charge = new Tasks.Charge(cx, cz, RADIUS, Math.round(stage.option("charge-ticks")));
        float s = clamp(stage.size(), 0.85f, 1.25f);

        plate = bone();
        disc(plate, "smooth_stone", RADIUS + 0.2f, 0.1f, 0.03f, 6);
        ring(plate, "chiseled_stone_bricks", RADIUS + 0.35f, 28, 0.4f, 0.22f, 0.12f);
        for (int i = 0; i < 4; i++) {
            double line = i * Math.PI / 2 + Math.PI / 4;
            beam(plate, "gold_block", 0, 0.13f, 0, sin(line) * RADIUS, 0.13f, cos(line) * RADIUS, 0.14f);
        }

        gnomon = bone();
        box(gnomon, "chiseled_deepslate", 0, 0.35f, 0, 0.7f, 0.5f, 0.7f);
        spike(gnomon, 0, 0.55f, 0, 2.6f * s, 0.45f);

        sun = bone();
        orb(sun, "orange_stained_glass", 0, 0, 0, 0.55f);
        box(sun, "shroomlight", 0, 0, 0, 0.55f, 0.55f, 0.55f).glow(0xFFAA22);
        for (int i = 0; i < 8; i++) {
            double r = i * Math.PI / 4;
            box(sun, "gold_block", sin(r) * 1.0f, cos(r) * 1.0f, 0, 0.14f, 0.45f, 0.14f).rotZ(-r);
        }

        arches = bone();
        for (int i = 0; i < 4; i++) {
            double r = i * Math.PI / 2;
            float x = sin(r) * (RADIUS + 1.1f), z = cos(r) * (RADIUS + 1.1f);
            box(arches, "stone_bricks", x, 1.4f * s, z, 0.7f, 2.8f * s, 0.7f);
            box(arches, "snow_block", x, 2.85f * s, z, 0.85f, 0.16f, 0.85f);
            icicle(arches, x * 0.93f, 2.7f * s, z * 0.93f, 0.9f, 0.22f);
        }

        lamps = new Bone[12];
        for (int i = 0; i < 12; i++) {
            double r = i * Math.PI / 6;
            lamps[i] = bone();
            box(lamps[i], "shroomlight", sin(r) * (RADIUS + 0.35f), 0.42f, cos(r) * (RADIUS + 0.35f), 0.35f, 0.35f, 0.35f)
                    .glow(0xFFCC33);
        }

        shade = new Bone[2];
        for (int k = 0; k < 2; k++) {
            shade[k] = bone();
            // One quarter of the dial, opening toward +z
            for (int i = -3; i <= 3; i++) {
                double r = i * 0.215;
                box(shade[k], "black_concrete", sin(r) * RADIUS * 0.6f, 0.17f + Math.abs(i) * 0.002f,
                        cos(r) * RADIUS * 0.6f, 0.46f, 0.05f, RADIUS * 0.8f).rotY(r);
            }
        }
    }

    @Override
    protected int window() {
        return Math.round(stage.option("charge-ticks") * 2f) + 140;
    }

    @Override
    protected String task() {
        return "Hold the sun stone's plate. Step out of the shadowed quarter";
    }

    @Override
    protected float yardRadius() {
        return 10;
    }

    /** The middle of a quarter, as a heading. */
    private static float way(int quarter) {
        return quarter * (float) (Math.PI / 2);
    }

    @Override
    protected List<Hit> hazards(int t) {
        List<Hit> zones = new ArrayList<>();
        for (int[] shadow : shadows) {
            if (t < shadow[0] || t >= shadow[0] + 4) continue;
            for (int k = 1; k < shadow.length; k++) {
                float a = way(shadow[k]);
                zones.add(new Hit.Sector(cx, cz, 0, RADIUS + 1.2f, a - 0.6f, a + 0.6f, 0, 3));
            }
        }
        return zones;
    }

    @Override
    protected void work(int t, Frame f) {
        boolean standing = charge.update(stage.actors);
        if (standing && t % 10 == 0) f.sound("block.beacon.ambient", cx, 1, cz, 2f, 0.6f + charge.fraction());
        if (t >= stage.warn() && (t - stage.warn()) % gap == 0) {
            // The quarter someone is standing in, and every third time the one across from it too
            Actor prey = stage.actors.get(shadows.size() % stage.actors.size());
            float a = heading(prey.pos.x - cx, prey.pos.z - cz);
            int quarter = prey.distanceXZ(cx, cz) <= RADIUS + 1
                    ? Math.floorMod(Math.round(a / (float) (Math.PI / 2)), 4) : stage.random.nextInt(4);
            int at = t + (int) FUSE;
            shadows.add(shadows.size() % 3 == 2 ? new int[]{at, quarter, (quarter + 2) % 4} : new int[]{at, quarter});
            replan();
        }
    }

    @Override
    protected boolean done() {
        return charge.full();
    }

    @Override
    protected void pose(int t, Frame f) {
        float rise = smooth(t / 22f);
        float full = charge.fraction();
        f.bone(plate).at(cx, -0.6f * (1 - rise), cz);
        f.bone(gnomon).at(cx, -4 * (1 - rise), cz).rotY(t * 0.02);
        f.bone(arches).at(cx, -4 * (1 - rise), cz).rotY(Math.PI / 4);
        float high = 4.2f + (succeeded() ? smooth((t - succeededAt()) / 20f) * 3 : 0);
        f.bone(sun).at(cx, lerp(-1, high, rise), cz).rotZ(t * 0.04).rotY(t * 0.02)
                .scale(0.35f + 0.9f * full + (succeeded() ? 0.8f : 0));
        for (int i = 0; i < 12; i++) {
            Frame.State lamp = f.bone(lamps[i]).at(cx, 0, cz);
            if (i >= full * 12) lamp.hide();
        }
        if (full > 0 && t % 4 == 0) f.particle("FLAME", cx, 4.2f, cz, (int) (3 + 10 * full), 0.5f + full * 0.5f);
        if (t % 4 == 0 && !succeeded()) dustRing(f, cx, cz, RADIUS, 0xFFC040, 24);
        if (succeeded() && t == succeededAt()) {
            f.sound("block.respawn_anchor.charge", cx, 3, cz, 4f, 1.2f);
            f.particle("END_ROD", cx, 4, cz, 80, 2.5f);
        }

        for (Bone quarter : shade) f.bone(quarter).hide();
        for (int[] shadow : shadows) {
            int left = shadow[0] - t;
            if (succeeded() || left > FUSE || left < -5) continue;
            for (int k = 1; k < shadow.length && k <= 2; k++) {
                float a = way(shadow[k]);
                Frame.State dark = f.bone(shade[k - 1]).at(cx, 0, cz).rotY(a);
                dark.visible = true;
                dark.scale(left > 0 ? 0.35f + 0.65f * smooth((FUSE - left) / FUSE) : 1.05f, 1, left > 0
                        ? 0.35f + 0.65f * smooth((FUSE - left) / FUSE) : 1.05f);
                if (left > 0 && t % 4 == 0) f.particle("SMOKE", cx + sin(a) * 2, 0.4f, cz + cos(a) * 2, 8, 0.8f);
                if (left == 0) {
                    for (int i = 0; i < 4; i++) {
                        float r = 1 + i * 0.8f;
                        f.particle("LARGE_SMOKE", cx + sin(a) * r, 0.6f, cz + cos(a) * r, 8, 0.4f);
                        frost(f, cx + sin(a) * r, 1.2f, cz + cos(a) * r, 8, 0.6f);
                    }
                    f.sound("entity.wither.shoot", cx + sin(a) * 2, 1, cz + cos(a) * 2, 2.5f, 0.5f);
                    f.sound("block.glass.break", cx, 1, cz, 2f, 0.6f);
                    chill(f, 2, cx + sin(a) * 2, cz + cos(a) * 2, 2);
                }
            }
            if (left == (int) FUSE) f.sound("entity.elder_guardian.ambient", cx, 2, cz, 2f, 0.7f);
        }
        if (t == 2) f.sound("block.respawn_anchor.deplete", cx, 2, cz, 4f, 0.5f);
        if (t % 40 == 0 && !succeeded()) chill(f, 1, 0, 0, 10);
    }

    @Override
    protected Coach wish(int t, Actor me) {
        return charge.coach("Stay on the sun stone's plate");
    }
}
