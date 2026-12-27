package com.blockforge.chaoscraft.modes.bluemoon.attacks.display;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

import static com.blockforge.chaoscraft.modes.bluemoon.attacks.display.MoonKit.*;

/**
 * A giant brass telescope that burns whatever it locks on to. Stand in front of a star mirror so the
 * beam runs on into the glass and comes back into the lens, and get off the line before it fires.
 */
final class Stargazer extends MoonJob {
    private static final float SCOPE = 11.5f, WIDTH = 1.1f;
    /** Where mirrors may stand, as headings; none of them is behind the spot the attack starts on. */
    private static final float[] PLACES = {-125, 125, -80, 80, 152};

    private float[][] mirrors;
    private boolean[] cracked;
    private Bone[] panes, broken;
    private Bone legs, tube, beam;
    private final List<float[]> rings = new ArrayList<>();
    private int need, lockFor, lock, fireAt = -1, struck = -1, done;
    private float endX, endZ, yaw = PI;

    @Override
    protected void make() {
        need = Math.round(stage.option("cracks"));
        lockFor = ticks(stage.option("lock-ticks"), 18);
        lock = stage.warn() + 20;
        int count = Math.min(PLACES.length, need + 1);
        mirrors = new float[count][];
        cracked = new boolean[count];
        panes = new Bone[count];
        broken = new Bone[count];
        float flip = stage.random.nextBoolean() ? 1 : -1;
        float s = stage.size();
        for (int i = 0; i < count; i++) {
            float a = flip * PLACES[i] * PI / 180;
            mirrors[i] = new float[]{sin(a) * 7, cos(a) * 7};
            panes[i] = bone();
            panes[i].add(box("light_blue_stained_glass", 0, 1.45f * s, 0, 2f * s, 2.5f * s, 0.14f));
            panes[i].add(box("white_stained_glass", -0.35f, 1.7f * s, 0.09f, 0.25f, 1.6f * s, 0.04f).rotZ(0.5));
            panes[i].add(box("smooth_quartz", 0, 0.12f, 0, 2.5f * s, 0.24f, 0.5f));
            panes[i].add(box("smooth_quartz", 0, 2.8f * s, 0, 2.3f * s, 0.22f, 0.3f));
            panes[i].add(box("quartz_pillar", -1.1f * s, 1.45f * s, 0, 0.24f, 2.7f * s, 0.3f));
            panes[i].add(box("quartz_pillar", 1.1f * s, 1.45f * s, 0, 0.24f, 2.7f * s, 0.3f));
            star(panes[i], "pearlescent_froglight", 0, 3.3f * s, 0, 0.6f);
            broken[i] = bone();
            for (int k = 0; k < 7; k++) {
                broken[i].add(box(k % 2 == 0 ? "light_blue_stained_glass" : "smooth_quartz",
                        (k - 3) * 0.32f, 0.1f + (k % 3) * 0.06f, (k * 5 % 7 - 3) * 0.14f, 0.5f, 0.12f, 0.3f)
                        .rotY(k * 1.3).rotZ(0.2 * (k % 3)));
            }
        }
        legs = bone();
        beam(legs, "dark_oak_log", -1.6f, 0, 1f, 0, 2.8f, 0, 0.35f);
        beam(legs, "dark_oak_log", 1.6f, 0, 1f, 0, 2.8f, 0, 0.35f);
        beam(legs, "dark_oak_log", 0, 0, -1.6f, 0, 2.8f, 0, 0.35f);
        orb(legs, "waxed_copper_block", 0.5f, 0, 2.8f, 0);
        ring(legs, "waxed_cut_copper", 1.5f, 16, 0.25f, 0.2f, 0.1f);
        tube = bone();
        for (int i = 0; i < 7; i++) {
            float thick = 1.3f - i * 0.1f;
            tube.add(box(i % 2 == 0 ? "waxed_cut_copper" : "waxed_exposed_copper", 0, 0, 1.9f - i * 0.75f,
                    thick, thick, 0.78f));
            tube.add(box("gold_block", 0, 0, 2.28f - i * 0.75f, thick + 0.14f, thick + 0.14f, 0.12f));
        }
        tube.add(box("sea_lantern", 0, 0, 2.4f, 1.15f, 1.15f, 0.12f));
        tube.add(box("tinted_glass", 0, 0, -3.1f, 0.4f, 0.4f, 0.7f));
        tube.add(box("lightning_rod", 0, 0.9f, 0.4f, 0.4f, 0.9f, 0.4f));
        beam = link(bone(), "sea_lantern", 0.55f);
    }

    @Override
    protected float yardRadius() {
        return 10;
    }

    @Override
    protected int window() {
        return need * 120 + 160;
    }

    @Override
    protected String task() {
        return "Line it up with a star mirror, then step aside";
    }

    /** Commits the shot: where the line through the target ends, and whether a mirror catches it. */
    private void aim(int t) {
        float ax = stage.target.pos.x, az = stage.target.pos.z - SCOPE;
        float length = Math.max(1, (float) Math.hypot(ax, az));
        float dx = ax / length, dz = az / length;
        float end = 22, mirrorAt = 99;
        struck = -1;
        for (int i = 0; i < mirrors.length; i++) {
            if (cracked[i]) continue;
            float mx = mirrors[i][0], mz = mirrors[i][1] - SCOPE;
            float along = mx * dx + mz * dz;
            float off = Math.abs(mx * dz - mz * dx);
            if (off <= 1.05f * Math.min(1.2f, stage.size()) && along > 0 && along < mirrorAt) {
                mirrorAt = along;
                // A mirror in front of you only stops the beam; one close behind you sends it back
                struck = along >= length - 0.3f && along <= length + 6 ? i : -1;
                end = along;
            }
        }
        endX = dx * end;
        endZ = SCOPE + dz * end;
        yaw = heading(dx, dz);
        fireAt = t + lockFor;
        replan();
    }

    @Override
    protected void work(int t, Frame f) {
        if (t == lock) {
            aim(t);
            f.sound("item.spyglass.use", 0, 3, SCOPE, 4f, 0.6f);
            f.sound("block.beacon.power_select", 0, 3, SCOPE, 2f, 1.6f);
        }
        if (fireAt >= 0 && t == fireAt) {
            f.sound("entity.warden.sonic_boom", 0, 3, SCOPE, 2f, 1.6f);
            if (struck >= 0) {
                cracked[struck] = true;
                done++;
                float[] m = mirrors[struck];
                rings.add(new float[]{t + 6, m[0], m[1]});
                replan();
                burst(f, m[0], 1.4f, m[1], 3f);
                f.sound("block.bell.resonate", m[0], 2, m[1], 3f, 1.6f);
                f.particle("END_ROD", 0, 3, SCOPE - 2, 30, 0.8f);
                f.notice(done + " of " + need + " reflected", GOLD);
            }
        }
        if (fireAt >= 0 && t == fireAt + 4) lock = t + ticks(18, 10);
    }

    @Override
    protected boolean done() {
        return done >= need;
    }

    @Override
    protected List<Hit> hazards(int t) {
        List<Hit> hits = new ArrayList<>();
        if (fireAt >= 0 && t >= fireAt && t < fireAt + 4) hits.add(new Hit.Lane(0, SCOPE, endX, endZ, WIDTH, 0, 3));
        for (float[] ring : rings) {
            float r = (t - ring[0]) * 0.3f;
            if (r >= 0 && r < 5) hits.add(new Hit.Ring(ring[1], ring[2], 0.6f + r, 0.4f, 0, 0.55f));
        }
        return hits;
    }

    @Override
    protected void pose(int t, Frame f) {
        float rise = smooth(t / 24f);
        boolean locked = fireAt >= 0 && t < fireAt + 4;
        float want = locked ? yaw : heading(stage.target.pos.x, stage.target.pos.z - SCOPE);
        f.bone(legs).at(0, -3 * (1 - rise), SCOPE);
        f.bone(tube).at(0, 3.1f - 4 * (1 - rise), SCOPE).rotY(want).rotX(0.16);
        for (int i = 0; i < mirrors.length; i++) {
            float x = mirrors[i][0], z = mirrors[i][1];
            float face = heading(-x, SCOPE - z);
            if (cracked[i]) {
                f.bone(panes[i]).hide();
                f.bone(broken[i]).at(x, 0, z).rotY(face);
            } else {
                f.bone(broken[i]).hide();
                f.bone(panes[i]).at(x, -3 * (1 - rise), z).rotY(face);
                if (t % 10 == i * 2) f.particle("END_ROD", x, 1.6f, z, 2, 0.6f);
            }
        }
        boolean firing = fireAt >= 0 && t >= fireAt && t < fireAt + 4 && !succeeded();
        if (firing) stretch(f.bone(beam), 0, 3f, SCOPE - 1.5f, endX, 1f, endZ);
        else f.bone(beam).hide();
        if (firing) dustLine(f, SILVER, 0, 3, SCOPE - 1.5f, endX, 1, endZ, 30);
        if (locked && t < fireAt && t % 3 == 0) {
            dustLine(f, struck >= 0 ? GOLD : BLOOD, 0, 0.3f, SCOPE - 1, endX, 0.3f, endZ, 28);
            if (t % 9 == 0) f.sound("block.note_block.pling", 0, 2, SCOPE, 2f, 1.9f - (fireAt - t) / 60f);
        }
        if (t == 2) f.sound("block.conduit.activate", 0, 3, SCOPE, 3f, 1.4f);
    }

    @Override
    protected Coach goal(int t, Actor me) {
        for (int i = 0; i < mirrors.length; i++) {
            if (cracked[i]) continue;
            float dx = mirrors[i][0], dz = mirrors[i][1] - SCOPE;
            float length = (float) Math.hypot(dx, dz);
            return Coach.run(mirrors[i][0] - dx / length * 2.6f, mirrors[i][1] - dz / length * 2.6f,
                    "Stand in front of the mirror");
        }
        return Coach.NONE;
    }
}
