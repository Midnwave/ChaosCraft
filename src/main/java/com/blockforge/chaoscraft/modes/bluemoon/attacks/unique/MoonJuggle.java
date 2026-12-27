package com.blockforge.chaoscraft.modes.bluemoon.attacks.unique;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.bluemoon.attacks.display.MoonJob;

import java.util.ArrayList;
import java.util.List;

import static com.blockforge.chaoscraft.modes.bluemoon.attacks.display.MoonKit.*;

/**
 * A little moon falls slowly, as things do when gravity is weak. It must not touch the ground: get under
 * it and punch it back up, again and again, while its chips rain where you stand.
 */
final class MoonJuggle extends MoonJob {
    private static final float ARC = 3.5f, LOW = 4.2f, SLAM = 2.2f;

    private final List<float[]> chips = new ArrayList<>();
    private final Bone[] shards = new Bone[4];
    private Bone ball, shade, stars;
    private int need, touched, flight, gap, nextChip, served, takes, struck = -100;
    private float fx, fy, fz, tx, tz;
    private boolean dropped, flying;

    @Override
    protected void make() {
        need = Math.round(stage.option("touches"));
        flight = ticks(stage.option("flight-ticks"), 34);
        gap = ticks(stage.option("chip-gap-ticks"), 22);
        nextChip = stage.warn() + 20;
        ball = bone();
        orb(ball, "calcite", 0.8f * stage.size(), 0, 0, 0);
        ball.add(box("light_gray_concrete", 0.35f, 0.25f, -0.55f, 0.35f, 0.35f, 0.14f));
        ball.add(box("light_gray_concrete", -0.4f, -0.2f, -0.52f, 0.25f, 0.25f, 0.14f));
        ring(ball, "light_blue_stained_glass", 1.15f * stage.size(), 16, 0.1f, 0.1f, 0);
        shade = bone();
        shade.add(box("black_concrete", 0, 0.02f, 0, 1f, 0.03f, 1f));
        shade.add(box("black_concrete", 0, 0.015f, 0, 1f, 0.03f, 1f).rotY(PI / 4));
        stars = bone();
        for (int i = 0; i < 10; i++) {
            float a = TAU * i / 10;
            star(stars, "sea_lantern", sin(a) * 11, 6 + i % 3, cos(a) * 11, 0.35f);
        }
        for (int i = 0; i < shards.length; i++) {
            shards[i] = bone();
            spike(shards[i], "packed_ice", "light_blue_stained_glass", 0, -0.7f, 0, 1.5f, 0.55f);
        }
    }

    @Override
    protected float yardRadius() {
        return 10;
    }

    @Override
    protected int window() {
        return Math.round((need * (stage.option("flight-ticks") + 25) + 240) * Math.max(1, stage.speed()));
    }

    @Override
    protected String task() {
        return "Keep the moon off the ground!";
    }

    /** Where the moonlet is, {x, y, z}. */
    private float[] place(int t) {
        float k = clamp((t - served) / (float) takes, 0, 1);
        return new float[]{lerp(fx, tx, k), lerp(fy, 0.7f, k) + ARC * 4 * k * (1 - k), lerp(fz, tz, k)};
    }

    private boolean punchable(int t) {
        return flying && (t - served) / (float) takes >= 0.45f && place(t)[1] <= LOW;
    }

    private void serve(int t, float x, float y, float z, int length) {
        float[] to = UniqueKit.spot(stage.random, 3.5f, 7, x, z, 4.5f);
        fx = x;
        fy = y;
        fz = z;
        tx = to[0];
        tz = to[1];
        served = t;
        takes = length;
        flying = true;
        replan();
    }

    @Override
    protected void work(int t, Frame f) {
        if (t < stage.warn()) return;
        if (!flying) {
            serve(t, 0, 8, 6, Math.round(flight * 1.3f));
            f.sound("block.beacon.activate", 0, 8, 6, 4f, 1.6f);
        }
        if (punchable(t)) {
            float[] at = place(t);
            f.target("moon", at[0], at[1], at[2], 1f);
        }
        if (t >= served + takes) {
            // It hit the ground: the moon takes that personally, once
            burst(f, tx, 0.5f, tz, 3f);
            f.notice("The moon fell! Catch the next one", BLOOD);
            if (!dropped) f.affect(UniqueKit.STATUS, 1, tx, tz, 3.5f);
            dropped = true;
            serve(t, tx * 0.3f, 8, tz * 0.3f, Math.round(flight * 1.3f));
        }
        if (t >= nextChip) {
            float[] at = UniqueKit.ahead(stage.target, 8, 8.5f);
            // Not on the landing spot just as the moon arrives there
            if (far(at[0], at[1], tx, tz) > 3.2f || Math.abs(t + 30 - (served + takes)) > 18) {
                chips.add(new float[]{t + 30, at[0], at[1]});
                replan();
                nextChip = t + gap;
                f.sound("block.amethyst_block.break", at[0], 5, at[1], 2f, 0.7f);
            }
        }
    }

    @Override
    public void onStrike(String id, Actor by) {
        if (!id.equals("moon") || !punchable(now) || now - struck < 8) return;
        struck = now;
        touched++;
        float[] at = place(now);
        serve(now, at[0], at[1], at[2], flight);
    }

    @Override
    protected boolean done() {
        return touched >= need;
    }

    @Override
    protected List<Hit> hazards(int t) {
        List<Hit> hits = new ArrayList<>();
        if (flying && t >= served + takes && t < served + takes + 3) hits.add(new Hit.Circle(tx, tz, SLAM, 0, 3));
        for (float[] chip : chips) {
            if (t >= chip[0] && t < chip[0] + 3) hits.add(new Hit.Circle(chip[1], chip[2], 1.15f, 0, 3));
        }
        return hits;
    }

    @Override
    protected void pose(int t, Frame f) {
        float rise = smooth(t / 24f);
        f.bone(stars).at(0, -10 * (1 - rise), 0).rotY(t * 0.004);
        if (succeeded()) {
            int since = t - succeededAt();
            if (since == 1) {
                UniqueKit.relieve(stage);
                chime(f, 0, 3, 0, 4f, 1.6f);
                f.notice("The moon takes its sickness back", GOLD);
            }
            float[] at = place(succeededAt());
            f.bone(ball).at(at[0], at[1] + since * 0.6f, at[2]).rotY(t * 0.3).scale(Math.max(0.05f, 1 - since / 30f));
            f.bone(shade).hide();
        } else if (flying) {
            float[] at = place(t);
            f.bone(ball).at(at[0], at[1], at[2]).rotY(t * 0.12).rotX(t * 0.07);
            float wide = clamp(2.6f - at[1] * 0.25f, 0.6f, 2.4f);
            f.bone(shade).at(tx, 0, tz).scale(wide, 1, wide);
            if (t % 3 == 0) {
                dustRing(f, punchable(t) ? GOLD : FROST, at[0], at[1], at[2], 1.3f, 14);
                dustRing(f, t > served + takes - 14 ? BLOOD : TIDE, tx, 0.2f, tz, SLAM, 18);
            }
            if (t % 2 == 0) f.particle("END_ROD", at[0], at[1], at[2], 2, 0.3f);
            f.prop("orbit", "item:nether_star", at[0] + sin(t * 0.3) * 1.4f, at[1], at[2] + cos(t * 0.3) * 1.4f,
                    t * 12f, 0.9f);
            if (punchable(t) && t % 5 == 0) f.sound("block.note_block.bell", at[0], at[1], at[2], 2f, 1.6f);
            if (t == struck + 1) {
                f.sound("block.bell.resonate", at[0], at[1], at[2], 3f, 1.5f);
                f.particle("FIREWORK", at[0], at[1], at[2], 20, 0.3f);
                f.notice(touched + " of " + need, GOLD);
            }
        } else {
            f.bone(ball).at(0, 8, 6).scale(rise);
            f.bone(shade).hide();
        }
        int slot = 0;
        for (float[] chip : chips) {
            float left = chip[0] - t;
            if (left < -5 || left > 30 || slot >= shards.length) continue;
            f.bone(shards[slot++]).at(chip[1], Math.max(0.7f, 0.7f + left * 0.45f), chip[2]).rotZ(PI).rotY(t * 0.1);
            if (left > 0 && t % 5 == 0) dustRing(f, FROST, chip[1], 0.15f, chip[2], 1.15f, 12);
            if (left == 0) burst(f, chip[1], 0.3f, chip[2], 1.2f);
        }
        for (int i = slot; i < shards.length; i++) f.bone(shards[i]).hide();
        if (t % 4 == 0) UniqueKit.motes(f, stage.random, 10, 6);
    }

    @Override
    protected Coach goal(int t, Actor me) {
        if (!flying) return Coach.NONE;
        float dx = me.pos.x - tx, dz = me.pos.z - tz;
        float length = (float) Math.hypot(dx, dz);
        if (length < 0.1f) {
            dx = -tx;
            dz = -tz;
            length = Math.max(0.1f, (float) Math.hypot(dx, dz));
        }
        Coach go = Coach.run(tx + dx / length * 2.8f, tz + dz / length * 2.8f, "Get under the moon");
        float[] at = place(t);
        return punchable(t) && me.distanceXZ(at[0], at[2]) <= 3.5f ? go.striking("moon") : go;
    }
}
