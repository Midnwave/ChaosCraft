package com.blockforge.chaoscraft.modes.bluemoon.attacks.scenery;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.bluemoon.attacks.display.MoonJob;

import java.util.ArrayList;
import java.util.List;

import static com.blockforge.chaoscraft.modes.bluemoon.attacks.display.MoonKit.*;

/**
 * The ground breaks into craters, one more than there are players. Each settles in one of their own and
 * stays while a moonbeam swings over at head height, then the craters shift and it begins again.
 */
final class CraterCradles extends MoonJob {
    private static final float OUT = 7.5f;

    private final List<float[]> falls = new ArrayList<>();
    private final Bone[] rocks = new Bone[5];
    private Bone[] craters;
    private Bone arm, hub, sky;
    private float[][] spots, before;
    private int count, cap, rounds, round, need, held, since, gap, next, sent;
    private float turn, start, pace, bowl;

    @Override
    protected void make() {
        rounds = Math.round(stage.option("rounds"));
        need = ticks(stage.option("hold-ticks"), 25);
        gap = ticks(52, 30);
        next = stage.warn() + 10;
        count = Math.min(10, stage.actors.size() + 1);
        cap = (stage.actors.size() + count - 1) / count;
        bowl = 1.7f * clamp(stage.size(), 0.85f, 1.25f);
        turn = stage.random.nextFloat() * TAU;
        start = stage.random.nextFloat() * TAU;
        pace = (stage.random.nextBoolean() ? 1 : -1) * clamp(0.032f * stage.speed(), 0.016f, 0.055f);
        spots = lay();
        before = spots;
        craters = new Bone[count];
        for (int i = 0; i < count; i++) {
            craters[i] = bone();
            craters[i].add(box("light_gray_concrete", 0, 0.03f, 0, bowl * 1.3f, 0.05f, bowl * 1.3f));
            craters[i].add(box("light_gray_concrete", 0, 0.02f, 0, bowl * 1.3f, 0.05f, bowl * 1.3f).rotY(PI / 4));
            ring(craters[i], "end_stone", bowl + 0.2f, 14, 0.45f, 0.35f, 0.14f);
            for (int k = 0; k < 5; k++) {
                float a = TAU * k / 5 + i;
                craters[i].add(box("calcite", sin(a) * (bowl + 0.45f), 0.3f, cos(a) * (bowl + 0.45f),
                        0.45f, 0.55f, 0.45f).rotY(a).rotX(0.35));
            }
        }
        arm = bone();
        arm.add(box("white_stained_glass", 0, 2.05f, 6f, 0.5f, 0.5f, 9.8f));
        arm.add(box("sea_lantern", 0, 2.05f, 6f, 0.18f, 0.18f, 9.8f));
        arm.add(box("sea_lantern", 0, 2.05f, 11.2f, 0.7f, 0.7f, 0.7f).rotY(PI / 4));
        hub = bone();
        hub.add(box("calcite", 0, 0.9f, 0, 0.9f, 1.8f, 0.9f));
        hub.add(box("calcite", 0, 0.9f, 0, 0.9f, 1.78f, 0.9f).rotY(PI / 4));
        hub.add(box("sea_lantern", 0, 2.05f, 0, 0.8f, 0.5f, 0.8f).rotY(PI / 4));
        sky = bone();
        orb(sky, "blue_concrete", 1.8f, -9, 13, 14);
        sky.add(box("green_concrete", -8.4f, 13.6f, 12.3f, 1.3f, 0.9f, 0.4f));
        sky.add(box("green_concrete", -9.7f, 12.4f, 12.35f, 0.9f, 1.1f, 0.4f));
        for (int i = 0; i < 12; i++) {
            float a = TAU * i / 12;
            star(sky, "sea_lantern", sin(a) * (12 + i % 3 * 2), 9 + i % 4, cos(a) * (12 + i % 3 * 2), 0.4f);
        }
        for (int i = 0; i < rocks.length; i++) {
            rocks[i] = bone();
            orb(rocks[i], i % 2 == 0 ? "end_stone" : "cobbled_deepslate", 0.65f, 0, 0, 0);
        }
    }

    private float[][] lay() {
        float[][] out = new float[count][];
        for (int i = 0; i < count; i++) out[i] = around(i, count, OUT, turn);
        return out;
    }

    @Override
    protected float yardRadius() {
        return 12;
    }

    @Override
    protected int window() {
        return rounds * (Math.round(stage.option("hold-ticks")) + 140) + 80;
    }

    @Override
    protected String task() {
        return stage.actors.size() > 1 ? "One crater each! Spread out!" : "Settle in a crater and duck the beam";
    }

    private float angle(int t) {
        return start + pace * Math.max(0, t - stage.warn());
    }

    @Override
    protected List<Hit> hazards(int t) {
        List<Hit> hits = new ArrayList<>();
        float a = angle(t);
        hits.add(new Hit.Lane(sin(a) * 1.4f, cos(a) * 1.4f, sin(a) * 11, cos(a) * 11, 0.7f, 1.55f, 2.6f));
        for (float[] fall : falls) {
            if (t >= fall[0] && t < fall[0] + 3) hits.add(new Hit.Circle(fall[1], fall[2], 1.15f, 0, 3));
        }
        return hits;
    }

    /** Whether the beam is over this spot shortly before something lands there, when you could only creep. */
    private boolean pinned(int lands, float x, float z) {
        float r = (float) Math.hypot(x, z);
        // Wide enough to cover stepping aside into the beam's path as well
        float at = heading(x, z), wide = 0.25f + (float) Math.asin(Math.min(1f, 1.3f / Math.max(1.3f, r)));
        for (int t = lands - 24; t <= lands + 8; t += 2) {
            if (Math.abs(Math.IEEEremainder(angle(t) - at, Math.PI * 2)) < wide) return true;
        }
        return false;
    }

    @Override
    protected void work(int t, Frame f) {
        if (t >= next && t >= stage.warn()) {
            Actor at = stage.actors.get(sent % stage.actors.size());
            if (!pinned(t + 34, at.pos.x, at.pos.z)) {
                falls.add(new float[]{t + 34, at.pos.x, at.pos.z});
                sent++;
                next = t + gap;
                replan();
                f.sound("item.trident.throw", at.pos.x, 7, at.pos.z, 2f, 0.6f);
            }
        }
        if (round >= rounds || t < stage.warn() || t < since + 16) return;
        int[] inside = new int[count];
        boolean settled = true;
        for (Actor actor : stage.actors) {
            boolean found = false;
            for (int i = 0; i < count && !found; i++) {
                if (actor.distanceXZ(spots[i][0], spots[i][1]) <= bowl) {
                    found = true;
                    settled &= ++inside[i] <= cap;
                }
            }
            settled &= found;
        }
        if (!settled) return;
        if (held % 10 == 0) f.sound("block.amethyst_block.chime", 0, 3, 0, 4f, 0.7f + held / (float) need);
        if (++held >= need) {
            held = 0;
            round++;
            since = t;
            f.sound("block.beacon.power_select", 0, 3, 0, 4f, 1.3f);
            if (round < rounds) {
                before = spots;
                turn += PI / count + (stage.random.nextFloat() - 0.5f) * 0.5f;
                spots = lay();
                f.notice("The craters shift!", GOLD);
                f.sound("block.deepslate.break", 0, 1, 0, 6f, 0.5f);
            }
        }
    }

    @Override
    protected boolean done() {
        return round >= rounds;
    }

    @Override
    protected void pose(int t, Frame f) {
        float rise = smooth(t / 24f);
        float glide = round == 0 ? 1 : smooth((t - since) / 16f);
        for (int i = 0; i < count; i++) {
            float x = lerp(before[i][0], spots[i][0], glide), z = lerp(before[i][1], spots[i][1], glide);
            f.bone(craters[i]).at(x, -1.2f * (1 - rise) - 0.9f * sin(PI * glide), z);
            if (!succeeded() && t % 5 == 0) {
                boolean taken = false;
                for (Actor actor : stage.actors) taken |= actor.distanceXZ(x, z) <= bowl;
                dustRing(f, taken ? GOLD : FROST, x, 0.35f, z, bowl, 24);
            }
            if (!succeeded() && t % 8 == 0 && held > 0) f.particle("END_ROD", x, 0.6f, z, 4, 0.8f);
        }
        float a = angle(t);
        f.bone(arm).at(0, 5 * (1 - rise), 0).rotY(a).scale(succeeded() ? 0.01f : 1);
        f.bone(hub).at(0, -3 * (1 - rise), 0).rotY(a);
        f.bone(sky).at(0, 0, 0).rotY(t * 0.002);
        f.prop("heart", "end_crystal", 0, 2.3f, 0, a, 1f);
        if (!succeeded() && t >= stage.warn() && t % 3 == 0) {
            for (int i = 2; i <= 11; i += 3) f.particle("END_ROD", sin(a) * i, 2.05f, cos(a) * i, 1, 0.1f);
        }
        if (!succeeded() && t >= stage.warn() && t % 20 == 0) {
            f.sound("block.beacon.activate", sin(a) * 6, 2, cos(a) * 6, 2f, 1.8f);
        }
        int slot = 0;
        for (float[] fall : falls) {
            float left = fall[0] - t;
            if (left < -5 || left > 34 || slot >= rocks.length) continue;
            float high = Math.max(0.3f, left * 0.4f);
            f.bone(rocks[slot++]).at(fall[1], high, fall[2]).rotX(t * 0.3).rotY(t * 0.2);
            if (left > 0 && t % 5 == 0) dustRing(f, BLOOD, fall[1], 0.2f, fall[2], 1.15f, 12);
            if (left > 0 && t % 3 == 0) f.particle("SMOKE", fall[1], high + 0.6f, fall[2], 3, 0.2f);
            if (left == 0) burst(f, fall[1], 0.4f, fall[2], 1.5f);
        }
        for (int i = slot; i < rocks.length; i++) f.bone(rocks[i]).hide();
        if (t % 10 == 0) f.particle("WHITE_ASH", 0, 3, 0, 30, 6f);
    }

    @Override
    protected Coach goal(int t, Actor me) {
        if (round >= rounds) return Coach.NONE;
        int seat = Frostland.seat(stage.actors, me) % count;
        return Coach.run(spots[seat][0], spots[seat][1], "Get in your crater");
    }
}
