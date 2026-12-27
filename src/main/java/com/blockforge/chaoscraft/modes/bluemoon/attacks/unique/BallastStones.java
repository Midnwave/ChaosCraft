package com.blockforge.chaoscraft.modes.bluemoon.attacks.unique;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.bluemoon.attacks.display.MoonJob;

import java.util.ArrayList;
import java.util.List;

import static com.blockforge.chaoscraft.modes.bluemoon.attacks.display.MoonKit.*;

/**
 * The moon is slipping its chains and taking the ground's weight with it. Carry iron ballast to each
 * anchor to drag it back down, while its lifting rings and torn-off rock come for you.
 */
final class BallastStones extends MoonJob {
    private static final float OUT = 8.5f, RING_SPEED = 0.4f;

    private final List<Integer> rings = new ArrayList<>();
    private final List<float[]> rocks = new ArrayList<>();
    private final Bone[] falling = new Bone[4];
    private Bone moon;
    private Bone[] anchors, stones, loose, taut;
    private Tasks.Carry[] loads;
    private float[][] spots;
    private int count, at, ringGap, rockGap, nextRing, nextRock;

    @Override
    protected void make() {
        count = Math.round(stage.option("stones"));
        ringGap = ticks(stage.option("ring-gap-ticks"), 30);
        rockGap = ticks(stage.option("rock-gap-ticks"), 20);
        nextRing = stage.warn() + 24;
        nextRock = stage.warn() + 36;
        float turn = stage.random.nextFloat() * TAU;
        spots = new float[count][];
        loads = new Tasks.Carry[count];
        anchors = new Bone[count];
        stones = new Bone[count];
        loose = new Bone[count];
        taut = new Bone[count];
        for (int i = 0; i < count; i++) {
            spots[i] = around(i, count, OUT, turn);
            // Each weight starts across the yard from its anchor
            loads[i] = new Tasks.Carry(-spots[i][0] * 0.6f, -spots[i][1] * 0.6f, spots[i][0], spots[i][1]);
            anchors[i] = bone();
            anchors[i].add(box("polished_deepslate", 0, 0.2f, 0, 2f, 0.4f, 2f));
            anchors[i].add(box("iron_block", 0, 0.9f, 0, 0.4f, 1.4f, 0.4f));
            ring(anchors[i], "iron_block", 0.55f, 10, 0.18f, 0.18f, 1.7f);
            stones[i] = bone();
            stones[i].add(box("iron_block", 0, 0.45f, 0, 0.9f, 0.7f, 0.9f));
            stones[i].add(box("iron_block", 0, 0.9f, 0, 0.55f, 0.3f, 0.55f).rotY(PI / 4));
            ring(stones[i], "polished_deepslate", 0.28f, 8, 0.12f, 0.12f, 1.2f);
            loose[i] = link(bone(), "iron_chain[axis=z]", 0.35f);
            taut[i] = link(bone(), "gold_block", 0.14f);
        }
        moon = bone();
        UniqueKit.greatMoon(moon, "light_blue_concrete", "blue_concrete", 2.4f * stage.size(), 70);
        for (int i = 0; i < falling.length; i++) {
            falling[i] = bone();
            orb(falling[i], "end_stone", 0.65f, 0, 0, 0);
        }
    }

    @Override
    protected float yardRadius() {
        return 12;
    }

    @Override
    protected int window() {
        return Math.round((count * 150 + 200) * Math.max(1, stage.speed()));
    }

    @Override
    protected String task() {
        return "Carry ballast to the anchors before the moon breaks loose";
    }

    @Override
    protected void work(int t, Frame f) {
        if (at >= count) return;
        Tasks.Carry load = loads[at];
        boolean held = load.held();
        if (t >= stage.warn()) load.update(stage.actors);
        if (!held && load.held()) f.sound("block.anvil.place", load.x(), 1, load.z(), 2f, 1.4f);
        if (load.delivered()) {
            f.sound("block.anvil.land", spots[at][0], 1, spots[at][1], 4f, 0.7f);
            f.particle("WAX_ON", spots[at][0], 1.5f, spots[at][1], 30, 0.8f);
            // Weight settles the one who carried it
            Actor nearest = stage.actors.get(0);
            for (Actor actor : stage.actors) {
                if (actor.distanceXZ(spots[at][0], spots[at][1]) < nearest.distanceXZ(spots[at][0], spots[at][1])) {
                    nearest = actor;
                }
            }
            stage.release(nearest);
            at++;
            if (at < count) f.notice(at + " of " + count + " chains drawn tight", GOLD);
        }
        if (t >= nextRing) {
            rings.add(t + 16);
            nextRing = t + ringGap;
            replan();
            f.sound("entity.warden.heartbeat", 0, 8, 0, 5f, 0.6f);
        }
        if (t >= nextRock) {
            float[] spot = UniqueKit.ahead(stage.target, 9, 10.5f);
            rocks.add(new float[]{t + 30, spot[0], spot[1]});
            nextRock = t + rockGap;
            replan();
        }
    }

    @Override
    protected boolean done() {
        return at >= count;
    }

    @Override
    protected List<Hit> hazards(int t) {
        List<Hit> hits = new ArrayList<>();
        for (int born : rings) {
            float r = 1.5f + (t - born) * RING_SPEED;
            if (t >= born && r < 12.5f) hits.add(new Hit.Ring(0, 0, r, 0.4f, 0, 0.55f));
        }
        for (float[] rock : rocks) {
            if (t >= rock[0] && t < rock[0] + 3) hits.add(new Hit.Circle(rock[1], rock[2], 1.15f, 0, 3));
        }
        return hits;
    }

    @Override
    protected void pose(int t, Frame f) {
        float rise = smooth(t / 24f);
        float lift = succeeded() ? 0 : urgency() * 6;
        float height = 9 + lift - at * 0.9f + 0.25f * sin(t * 0.08);
        f.bone(moon).at(0, height - 8 * (1 - rise), 0).rotY(t * 0.01);
        for (int i = 0; i < count; i++) {
            float x = spots[i][0], z = spots[i][1];
            f.bone(anchors[i]).at(x, -2 * (1 - rise), z);
            boolean done = i < at || succeeded();
            float bottom = height - 2.2f;
            if (done) {
                stretch(f.bone(taut[i]), x, 1.7f, z, 0, bottom, 0);
                f.bone(loose[i]).hide();
                f.bone(stones[i]).at(x, 0.4f, z);
            } else {
                stretch(f.bone(loose[i]), x, 1.7f, z, x * 0.6f, 1.7f + 0.5f * sin(t * 0.1 + i), z * 0.6f);
                f.bone(taut[i]).hide();
                if (i == at) {
                    Tasks.Carry load = loads[i];
                    float y = load.held() ? 2.1f : 0;
                    f.bone(stones[i]).at(load.x(), y, load.z()).rotY(load.held() ? 0 : t * 0.03);
                    if (t % 6 == 0) {
                        if (!load.held()) dustRing(f, GOLD, load.x(), 0.15f, load.z(), 1.2f, 14);
                        dustRing(f, VIOLET, x, 0.3f, z, 1.6f, 18);
                        f.particle("END_ROD", load.x(), y + 1.6f, load.z(), 3, 0.2f);
                    }
                } else {
                    f.bone(stones[i]).hide();
                }
            }
        }
        for (Hit hit : hurting(t)) {
            if (hit instanceof Hit.Ring r && t % 2 == 0) {
                dustRing(f, TIDE, 0, 0.3f, 0, r.radius(), Math.min(48, Math.round(r.radius() * 6)));
            }
        }
        int slot = 0;
        for (float[] rock : rocks) {
            float left = rock[0] - t;
            if (left < -5 || left > 30 || slot >= falling.length) continue;
            f.bone(falling[slot++]).at(rock[1], Math.max(0.3f, left * 0.4f), rock[2]).rotX(t * 0.3).rotY(t * 0.2);
            if (left > 0 && t % 5 == 0) dustRing(f, BLOOD, rock[1], 0.15f, rock[2], 1.15f, 12);
            if (left == 0) burst(f, rock[1], 0.3f, rock[2], 1.5f);
        }
        for (int i = slot; i < falling.length; i++) f.bone(falling[i]).hide();
        if (!succeeded() && t > stage.warn() && t % 40 == 0) f.sound("block.chain.hit", 0, 5, 0, 5f, 0.5f);
        if (succeeded() && t == succeededAt() + 1) {
            f.sound("block.anvil.land", 0, 8, 0, 5f, 0.5f);
            f.notice("The moon is held fast", GOLD);
        }
        if (t % 4 == 0) UniqueKit.motes(f, stage.random, 11, 5);
    }

    @Override
    protected Coach goal(int t, Actor me) {
        if (at >= count) return Coach.NONE;
        return loads[at].coach(me, "Pick up the ballast", "Chain it to the anchor");
    }
}
