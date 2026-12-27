package com.blockforge.chaoscraft.modes.bluemoon.attacks.unique;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.bluemoon.attacks.display.MoonJob;

import java.util.ArrayList;
import java.util.List;

import static com.blockforge.chaoscraft.modes.bluemoon.attacks.display.MoonKit.*;

/**
 * Moonflowers only open under the moon. Its beam trails after you: lead it onto a shut bud and keep it
 * there, but step out before the moon flashes. An opened flower throws a ring of frost.
 */
final class MoonflowerVigil extends MoonJob {
    private static final float OUT = 6.5f, BEAM = 2f, ON = 1.6f, RING_SPEED = 0.34f;

    private final List<float[]> flashes = new ArrayList<>();
    private final List<float[]> rings = new ArrayList<>();
    private Bone beam, moon, woods;
    private Bone[] shut, open, stems;
    private float[][] spots;
    private int count, need, filled, at, gap, tell, lockUntil = -1, nextFlash;
    private float bx = 0, bz = 9, chase;

    @Override
    protected void make() {
        count = Math.round(stage.option("buds"));
        need = ticks(stage.option("charge-ticks"), 16);
        gap = Math.max(34, ticks(stage.option("flash-gap-ticks"), 34));
        tell = ticks(18, 14);
        chase = 0.14f * stage.option("chase-speed") * clamp(stage.speed(), 0.8f, 1.3f);
        nextFlash = stage.warn() + gap;
        float turn = stage.random.nextFloat() * TAU;
        spots = new float[count][];
        stems = new Bone[count];
        shut = new Bone[count];
        open = new Bone[count];
        float s = stage.size();
        for (int i = 0; i < count; i++) {
            spots[i] = around(i, count, OUT, turn);
            stems[i] = bone();
            stems[i].add(box("moss_block", 0, 0.1f, 0, 1.6f * s, 0.2f, 1.6f * s).rotY(PI / 4));
            stems[i].add(box("prismarine", 0, 0.45f, 0, 0.3f, 0.7f, 0.3f));
            shut[i] = bone();
            open[i] = bone();
            for (int k = 0; k < 6; k++) {
                float a = TAU * k / 6;
                shut[i].add(box("light_blue_stained_glass", sin(a) * 0.28f, 1.3f, cos(a) * 0.28f, 0.34f, 1f, 0.14f)
                        .rotY(a));
                open[i].add(box(k % 2 == 0 ? "white_stained_glass" : "light_blue_stained_glass",
                        sin(a) * 0.85f * s, 0.85f, cos(a) * 0.85f * s, 0.55f, 0.1f, 1.2f * s).rotY(a));
            }
            shut[i].add(box("blue_ice", 0, 1.1f, 0, 0.35f, 0.6f, 0.35f).rotY(PI / 4));
            open[i].add(box("pearlescent_froglight", 0, 1f, 0, 0.55f, 0.45f, 0.55f).rotY(PI / 4));
        }
        beam = bone();
        for (int k = 0; k < 8; k++) {
            float a = TAU * k / 8;
            beam.add(box("white_stained_glass", sin(a) * BEAM, 3.6f, cos(a) * BEAM, 0.12f, 7f, 0.12f).rotY(a));
        }
        ring(beam, "white_stained_glass", BEAM, 20, 0.14f, 0.05f, 0.05f);
        moon = bone();
        UniqueKit.greatMoon(moon, "white_concrete", "light_gray_concrete", 2f, 60);
        woods = UniqueKit.henge(bone(), 12.5f, 12);
    }

    @Override
    protected float yardRadius() {
        return 11;
    }

    @Override
    protected int window() {
        return Math.round((count * (stage.option("charge-ticks") + 130) + 240) * Math.max(1, stage.speed()));
    }

    @Override
    protected String task() {
        return "Lead the moonbeam onto the buds. Step out when it flashes!";
    }

    private boolean locked(int t) {
        return t < lockUntil;
    }

    @Override
    protected void work(int t, Frame f) {
        if (t < stage.warn() || at >= count) return;
        if (!locked(t)) {
            float dx = stage.target.pos.x - bx, dz = stage.target.pos.z - bz;
            float d = (float) Math.hypot(dx, dz);
            float step = Math.min(chase, d) / Math.max(0.001f, d);
            bx += dx * step;
            bz += dz * step;
            if (t >= nextFlash) {
                lockUntil = t + tell + 4;
                nextFlash = t + gap;
                flashes.add(new float[]{t + tell, bx, bz});
                replan();
                f.sound("block.beacon.power_select", bx, 1, bz, 4f, 2f);
            }
        }
        float x = spots[at][0], z = spots[at][1];
        if (far(bx, bz, x, z) > ON) return;
        if (filled % 6 == 0) f.sound("block.amethyst_block.chime", x, 1, z, 3f, 0.7f + filled / (float) need);
        if (++filled < need) return;
        rings.add(new float[]{t + 24, x, z});
        replan();
        chime(f, x, 1.2f, z, 4f, 1.8f);
        f.sound("block.flowering_azalea.place", x, 1, z, 4f, 0.8f);
        f.particle("CHERRY_LEAVES", x, 1.5f, z, 30, 1f);
        stage.release(stage.target);
        filled = 0;
        at++;
        if (at < count) f.notice(at + " of " + count + " flowers open", GOLD);
    }

    @Override
    protected boolean done() {
        return at >= count;
    }

    @Override
    protected List<Hit> hazards(int t) {
        List<Hit> hits = new ArrayList<>();
        for (float[] flash : flashes) {
            if (t >= flash[0] && t < flash[0] + 3) hits.add(new Hit.Circle(flash[1], flash[2], BEAM, 0, 5));
        }
        for (float[] ring : rings) {
            float r = (t - ring[0]) * RING_SPEED;
            if (r >= 0 && r < 14) hits.add(new Hit.Ring(ring[1], ring[2], r, 0.4f, 0, 0.55f));
        }
        return hits;
    }

    @Override
    protected void pose(int t, Frame f) {
        float rise = smooth(t / 24f);
        f.bone(woods).at(0, -4 * (1 - rise), 0);
        f.bone(moon).at(0, 13 - 8 * (1 - rise), 10).rotY(PI);
        boolean flashing = locked(t);
        if (succeeded()) f.bone(beam).hide();
        else f.bone(beam).at(bx, 0, bz).rotY(t * (flashing ? 0.3 : 0.03)).scale(1, rise, 1);
        for (int i = 0; i < count; i++) {
            float x = spots[i][0], z = spots[i][1];
            boolean bloomed = i < at || succeeded();
            f.bone(stems[i]).at(x, -2 * (1 - rise), z);
            if (bloomed) {
                f.bone(shut[i]).hide();
                f.bone(open[i]).at(x, 0, z).rotY(t * 0.02);
                if (t % 7 == 0) f.particle("END_ROD", x, 1.4f, z, 2, 0.5f);
            } else {
                f.bone(open[i]).hide();
                float swell = i == at ? 1 + 0.4f * filled / need : 0.9f;
                f.bone(shut[i]).at(x, -2 * (1 - rise), z).rotY(i == at ? t * 0.05 : 0).scale(swell, 1, swell);
                if (i == at && t % 5 == 0) dustRing(f, GOLD, x, 0.2f, z, ON, 18);
            }
        }
        if (!succeeded() && t % 3 == 0 && t >= stage.warn()) {
            f.particle("END_ROD", bx, 1 + (t % 9) * 0.5f, bz, 2, 0.4f);
            if (flashing) {
                dustRing(f, BLOOD, bx, 0.25f, bz, BEAM, 22);
                f.dust(BLOOD, bx, 7, bz, 8, 0.3f, 2f);
            } else {
                dustLine(f, SILVER, 0, 12, 9.5f, bx, 7, bz, 8);
            }
        }
        for (float[] flash : flashes) {
            if (t == (int) flash[0]) {
                f.lightning(flash[1], 0, flash[2]);
                f.sound("entity.generic.explode", flash[1], 1, flash[2], 2f, 1.7f);
                f.particle("FIREWORK", flash[1], 1, flash[2], 40, 1f);
            }
        }
        for (float[] ring : rings) {
            float r = (t - ring[0]) * RING_SPEED;
            if (r > 0.4f && r < 14 && t % 2 == 0) {
                dustRing(f, TIDE, ring[1], 0.3f, ring[2], r, Math.min(40, Math.round(r * 6)));
            }
        }
        if (t % 4 == 0) UniqueKit.motes(f, stage.random, 10, 4);
    }

    @Override
    protected Coach goal(int t, Actor me) {
        if (at >= count) return Coach.NONE;
        return Coach.run(spots[at][0], spots[at][1], "Bring the beam to the bud");
    }
}
