package com.blockforge.chaoscraft.modes.bluemoon.attacks.display;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

import static com.blockforge.chaoscraft.modes.bluemoon.attacks.display.MoonKit.*;

/**
 * Drowned bells hang round you and ring a tune. Punch them back in the order they rang, while the great
 * bell overhead throws rings of tide along the floor. One wrong note and the tune starts again.
 */
final class TideCarillon extends MoonJob {
    private static final float RADIUS = 6.5f;

    private final Tasks.WeakPoints order = new Tasks.WeakPoints();
    private Bone great;
    private Bone[] frames, bells, pips;
    private float[][] spot;
    private int[] tune;
    private int count, each, ringGap, listenUntil, replayAt;

    @Override
    protected void make() {
        count = Math.round(stage.option("bells"));
        ringGap = ticks(stage.option("ring-gap-ticks"), 30);
        each = ticks(14, 9);
        replayAt = stage.warn();
        listenUntil = stage.warn() + count * each + 10;
        spot = new float[count][];
        frames = new Bone[count];
        bells = new Bone[count];
        tune = new int[count];
        float turn = stage.random.nextFloat() * TAU;
        for (int i = 0; i < count; i++) tune[i] = i;
        for (int i = count - 1; i > 0; i--) {
            int k = stage.random.nextInt(i + 1), kept = tune[i];
            tune[i] = tune[k];
            tune[k] = kept;
        }
        float s = stage.size();
        for (int i = 0; i < count; i++) {
            spot[i] = around(i, count, RADIUS, turn);
            frames[i] = bone();
            frames[i].add(box("stripped_dark_oak_log", -1.2f, 1.6f, 0, 0.3f, 3.2f, 0.3f));
            frames[i].add(box("stripped_dark_oak_log", 1.2f, 1.6f, 0, 0.3f, 3.2f, 0.3f));
            frames[i].add(box("dark_prismarine", 0, 3.3f, 0, 3f, 0.3f, 0.5f));
            frames[i].add(box("prismarine_bricks", -1.2f, 0.15f, 0, 0.6f, 0.3f, 0.9f));
            frames[i].add(box("prismarine_bricks", 1.2f, 0.15f, 0, 0.6f, 0.3f, 0.9f));
            // Hung from its bone's origin so it can swing
            bells[i] = bone();
            bells[i].add(box("iron_chain[axis=y]", 0, -0.3f, 0, 0.8f, 0.6f, 0.8f));
            bells[i].add(box("waxed_oxidized_copper", 0, -0.75f, 0, 0.75f * s, 0.35f * s, 0.75f * s));
            bells[i].add(box("waxed_oxidized_cut_copper", 0, -1.2f, 0, 1.05f * s, 0.65f * s, 1.05f * s));
            bells[i].add(box("gold_block", 0, -1.6f, 0, 1.35f * s, 0.2f, 1.35f * s));
            bells[i].add(box("sea_lantern", 0, -1.85f, 0, 0.3f, 0.3f, 0.3f));
        }
        // How many stars a bell wears is its place in the tune
        pips = new Bone[count];
        for (int k = 0; k < count; k++) {
            int i = tune[k];
            pips[i] = bone();
            for (int p = 0; p <= k; p++) star(pips[i], "pearlescent_froglight", (p - k / 2f) * 0.55f, 4f, 0, 0.3f);
            order.add("bell" + i, spot[i][0], 1.7f, spot[i][1], 0.8f, 1);
        }
        great = bone();
        great.add(box("waxed_oxidized_copper", 0, 7.2f, 0, 1.4f, 0.6f, 1.4f));
        great.add(box("waxed_oxidized_cut_copper", 0, 6.4f, 0, 2.1f, 1.1f, 2.1f));
        great.add(box("waxed_oxidized_copper", 0, 5.6f, 0, 2.7f, 0.5f, 2.7f));
        ring(great, "gold_block", 1.6f, 18, 0.3f, 0.25f, 5.3f);
        great.add(box("sea_lantern", 0, 5f, 0, 0.6f, 0.6f, 0.6f));
    }

    @Override
    protected float yardRadius() {
        return 9.5f;
    }

    @Override
    protected int window() {
        return count * 14 + count * 70 + 150;
    }

    @Override
    protected String task() {
        return "Listen, then punch the bells in the order they rang";
    }

    private float ringRadius(int t) {
        int since = t - stage.warn() - 30;
        if (since < 0) return -1;
        // Faster than a sprint, so it cannot be ridden along with
        float r = 0.8f + (since % ringGap) * 0.43f * Math.max(0.9f, Math.min(1.3f, stage.speed()));
        return r < 10.5f ? r : -1;
    }

    @Override
    protected List<Hit> hazards(int t) {
        List<Hit> hits = new ArrayList<>();
        float r = ringRadius(t);
        if (r > 0) hits.add(new Hit.Ring(0, 0, r, 0.45f, 0, 0.55f));
        return hits;
    }

    @Override
    public void onStrike(String id, Actor by) {
        boolean right = order.strikeInOrder(id, now);
        // A wrong note mends the lot: play the tune again
        if (!right && !order.broken(id)) {
            replayAt = now + 4;
            listenUntil = now + count * each + 14;
        }
    }

    @Override
    protected boolean done() {
        return order.allBroken();
    }

    @Override
    protected void pose(int t, Frame f) {
        float rise = smooth(t / 24f);
        if (!succeeded() && t >= listenUntil && t < deadline()) order.declare(f);
        int playing = t >= replayAt && t < replayAt + count * each ? (t - replayAt) / each : -1;
        boolean showing = t < listenUntil;
        for (int k = 0; k < count; k++) {
            int i = tune[k];
            float x = spot[i][0], z = spot[i][1], face = heading(x, z);
            float swing = 0;
            boolean rung = order.broken("bell" + i);
            if (playing == k) swing = 0.6f * sin((t - replayAt) % each * PI / each * 2);
            f.bone(frames[i]).at(x, -4 * (1 - rise), z).rotY(face);
            f.bone(bells[i]).at(x, 3.3f - 4 * (1 - rise), z).rotY(face).rotZ(swing).scale(rung ? 0.7f : 1);
            if (showing) f.bone(pips[i]).at(x, -0.1f + 0.1f * sin(t * 0.2 + i), z).rotY(face);
            else f.bone(pips[i]).hide();
            if (playing == k && (t - replayAt) % each == 0) {
                f.sound("block.note_block.bell", x, 2, z, 5f, 0.6f + k * 0.18f);
                f.particle("NOTE", x, 3.6f, z, 3, 0.4f);
                dustRing(f, GOLD, x, 0.2f, z, 1.4f, 14);
            }
            if (rung && t % 8 == 0) f.particle("END_ROD", x, 2, z, 3, 0.5f);
        }
        float toll = ringRadius(t);
        float shake = toll >= 0 && toll < 2 ? 0.25f * sin(t * 2.4) : 0.06f * sin(t * 0.15);
        f.bone(great).at(shake, 6 * (1 - rise), 0).rotZ(shake * 0.3);
        if (toll >= 0 && toll < 1 && !succeeded()) {
            f.sound("block.bell.use", 0, 5, 0, 4f, 0.5f);
            f.particle("BUBBLE_POP", 0, 1, 0, 20, 1f);
        }
        if (toll > 0 && t % 3 == 0 && !succeeded()) dustRing(f, TIDE, 0, 0.2f, 0, toll, 30);
        if (t == listenUntil && !succeeded()) f.notice("Now ring them back", GOLD);
    }

    @Override
    protected Coach goal(int t, Actor me) {
        if (t < listenUntil) return Coach.go(me.pos.x, me.pos.z, "Listen to the tune");
        return order.coach(me, "Ring them in order");
    }

    @Override
    protected int warningColour() {
        return TIDE;
    }
}
