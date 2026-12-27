package com.blockforge.chaoscraft.modes.bluemoon.attacks.display;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

import static com.blockforge.chaoscraft.modes.bluemoon.attacks.display.MoonKit.*;

/**
 * A great clockwork sky has shed its planets. Carry each one home to the socket under the sun while the
 * brass arms swing overhead and loose bits of the sky come down.
 */
final class BrokenOrrery extends MoonJob {
    private static final float IN = 3f, OUT = 8.8f, FAR = 7.6f;
    private static final String[] COLOURS = {"prismarine", "orange_concrete", "amethyst_block", "red_sandstone"};

    private Tasks.Carry[] loads;
    private Bone socket, sun, works, brass;
    private Bone[] planets;
    private final Bone[] rocks = new Bone[4];
    private final List<float[]> falls = new ArrayList<>();
    private int count, home, gap, sent, nextFall;
    private float start, pace;

    @Override
    protected void make() {
        count = Math.round(stage.option("planets"));
        pace = (stage.random.nextBoolean() ? 1 : -1) * clamp(0.032f * stage.option("arm-speed") * stage.speed(), 0.012f, 0.075f);
        gap = ticks(34, 20);
        start = stage.random.nextFloat() * TAU;
        float turn = stage.random.nextFloat() * TAU;
        float s = stage.size();
        loads = new Tasks.Carry[count];
        planets = new Bone[count];
        for (int i = 0; i < count; i++) {
            float[] at = around(i, count, FAR, turn);
            loads[i] = new Tasks.Carry(at[0], at[1], 0, 0);
            planets[i] = bone();
            orb(planets[i], COLOURS[i], 0.55f * s, 0, 0, 0);
            ring(planets[i], "waxed_cut_copper", 0.85f * s, 14, 0.12f, 0.1f, 0);
        }
        socket = bone();
        ring(socket, "gold_block", 1.5f, 20, 0.25f, 0.2f, 0.1f);
        ring(socket, "waxed_copper_block", 0.8f, 12, 0.25f, 0.14f, 0.08f);
        for (int i = 0; i < 4; i++) {
            float a = TAU * i / 4;
            beam(socket, "lightning_rod", sin(a) * 1.5f, 0.1f, cos(a) * 1.5f, sin(a) * 1.9f, 1f, cos(a) * 1.9f, 0.35f);
        }
        sun = bone();
        orb(sun, "ochre_froglight", 0.9f, 0, 6, 0);
        ring(sun, "gold_block", 1.6f, 18, 0.16f, 0.16f, 6);
        sun.add(box("waxed_cut_copper", 0, 4.2f, 0, 0.3f, 2.4f, 0.3f));
        // Cogs turning under the sun
        works = bone();
        for (int k = 0; k < 2; k++) {
            float y = 3.3f + k * 0.55f, r = 1.6f - k * 0.5f;
            ring(works, "waxed_exposed_copper", r, 16, 0.25f, 0.2f, y);
            for (int i = 0; i < 10; i++) {
                float a = TAU * i / 10;
                works.add(box("waxed_copper_block", sin(a) * (r + 0.25f), y, cos(a) * (r + 0.25f), 0.25f, 0.2f, 0.3f).rotY(a));
            }
        }
        brass = bone();
        for (int side = -1; side <= 1; side += 2) {
            brass.add(box("waxed_cut_copper", 0, 1.95f, side * (IN + OUT) / 2, 0.45f, 0.45f, OUT - IN));
            brass.add(box("gold_block", 0, 1.95f, side * (OUT - 0.2f), 0.9f, 0.8f, 0.9f).rotY(PI / 4));
            orb(brass, "light_gray_concrete", 0.4f, 0, 2.6f, side * 5.5f);
            beam(brass, "lightning_rod", 0, 2f, side * IN, 0, 3.8f, 0, 0.3f);
        }
        for (int i = 0; i < rocks.length; i++) {
            rocks[i] = bone();
            orb(rocks[i], i % 2 == 0 ? "end_stone" : "blackstone", 0.7f, 0, 0, 0);
        }
    }

    @Override
    protected float yardRadius() {
        return 10;
    }

    @Override
    protected int window() {
        return count * 160 + 120;
    }

    @Override
    protected String task() {
        return "Carry the planets back to the sun. Duck the arms!";
    }

    private float arm(int t) {
        return start + pace * Math.max(0, t - stage.warn());
    }

    /** Whether an arm is over this spot in the last second or so before something lands there. */
    private boolean pinned(int lands, float x, float z) {
        float r = (float) Math.hypot(x, z);
        if (r < IN - 1 || r > OUT + 1) return false;
        float at = (float) Math.atan2(x, z), wide = (float) Math.asin(Math.min(1f, 1.3f / r));
        for (int t = lands - 24; t <= lands + 2; t += 2) {
            double off = Math.IEEEremainder(arm(t) - at, Math.PI);
            if (Math.abs(off) < wide) return true;
        }
        return false;
    }

    @Override
    protected List<Hit> hazards(int t) {
        List<Hit> hits = new ArrayList<>();
        float a = arm(t), x = sin(a), z = cos(a);
        hits.add(new Hit.Lane(x * IN, z * IN, x * OUT, z * OUT, 0.55f, 1.6f, 2.5f));
        hits.add(new Hit.Lane(-x * IN, -z * IN, -x * OUT, -z * OUT, 0.55f, 1.6f, 2.5f));
        for (float[] fall : falls) {
            if (t >= fall[0] && t < fall[0] + 3) hits.add(new Hit.Circle(fall[1], fall[2], 1.4f, 0, 3));
        }
        return hits;
    }

    @Override
    protected void work(int t, Frame f) {
        // Nothing is dropped on someone an arm is about to pin down to a creep
        if (t >= stage.warn() && t >= nextFall && !pinned(t + 42, stage.target.pos.x, stage.target.pos.z)) {
            float a = stage.random.nextFloat() * TAU, off = sent % 2 == 0 ? 0 : 2.5f;
            float x = stage.target.pos.x + sin(a) * off, z = stage.target.pos.z + cos(a) * off;
            if (!pinned(t + 42, x, z)) {
                // Warned long enough to creep clear of even while ducking
                falls.add(new float[]{t + 42, x, z});
                nextFall = t + gap;
                sent++;
                replan();
                f.sound("item.trident.throw", x, 6, z, 2f, 0.5f);
            }
        }
        if (home >= count) return;
        Tasks.Carry load = loads[home];
        boolean held = load.held();
        load.update(stage.actors);
        if (!held && load.held()) f.sound("block.amethyst_block.chime", load.x(), 2, load.z(), 4f, 0.8f);
        if (load.delivered()) {
            home++;
            f.sound("block.beacon.power_select", 0, 2, 0, 3f, 1.2f);
            f.particle("TOTEM_OF_UNDYING", 0, 1.5f, 0, 30, 0.8f);
            if (home < count) f.notice(home + " of " + count + " home", GOLD);
        }
    }

    @Override
    protected boolean done() {
        return home >= count;
    }

    @Override
    protected void pose(int t, Frame f) {
        float rise = smooth(t / 24f);
        f.bone(socket).at(0, 0, 0).rotY(t * 0.02).scale(rise);
        f.bone(sun).at(0, 5 * (1 - rise), 0).rotY(t * 0.03);
        f.bone(works).at(0, 5 * (1 - rise), 0).rotY(-t * (succeeded() ? 0.15 : 0.03));
        float a = arm(t);
        f.bone(brass).at(0, 5 * (1 - rise), 0).rotY(a);
        for (int i = 0; i < count; i++) {
            if (loads[i].delivered()) {
                // Back in the sky, going round the sun
                float g = TAU * i / count + t * 0.07f;
                f.bone(planets[i]).at(sin(g) * 2.8f, 6 + 0.4f * sin(g * 2), cos(g) * 2.8f);
            } else if (loads[i].held()) {
                f.bone(planets[i]).at(loads[i].x(), 2.9f, loads[i].z()).rotY(t * 0.1);
                if (t % 4 == 0) f.particle("END_ROD", loads[i].x(), 2.4f, loads[i].z(), 3, 0.3f);
            } else {
                boolean next = i == home;
                float y = next ? 1f + 0.25f * sin(t * 0.15) : 0.5f;
                f.bone(planets[i]).at(loads[i].x(), y + 8 * (1 - rise), loads[i].z()).rotY(t * 0.05 + i).rotZ(next ? 0 : 0.5);
                if (next && t % 8 == 0) dustRing(f, GOLD, loads[i].x(), 0.15f, loads[i].z(), 1.3f, 14);
            }
        }
        int slot = 0;
        for (float[] fall : falls) {
            float left = fall[0] - t;
            if (left < -4 || left > 42 || slot >= rocks.length) continue;
            float high = Math.max(0.3f, left * 0.38f);
            if (t % 5 == 0 && left > 0) dustRing(f, BLOOD, fall[1], 0.15f, fall[2], 1.4f, 14);
            f.bone(rocks[slot]).at(fall[1], high, fall[2]).rotX(t * 0.3).rotY(t * 0.2);
            slot++;
            if (t % 4 == 0 && left > 0) f.particle("SMOKE", fall[1], high + 0.6f, fall[2], 4, 0.2f);
            if (left == 0) burst(f, fall[1], 0.5f, fall[2], 2f);
        }
        for (int i = slot; i < rocks.length; i++) f.bone(rocks[i]).hide();
        if (!succeeded() && t >= stage.warn() && t % 20 == 0) f.sound("block.chain.place", 0, 4, 0, 3f, 0.5f);
        if (t == 2) f.sound("block.anvil.land", 0, 4, 0, 2f, 0.6f);
    }

    @Override
    protected Coach goal(int t, Actor me) {
        if (home >= count) return Coach.NONE;
        return loads[home].coach(me, "Pick up the planet", "Bring it to the sun");
    }
}
