package com.blockforge.chaoscraft.modes.corruption.attacks.scenery;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.corruption.attacks.display.BlightJob;
import com.blockforge.chaoscraft.modes.corruption.attacks.display.Rot;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * A graveyard wakes a few graves at a time, each reaching for you. The one that never opens is where
 * it all comes from. Work out which by what is left, and break it.
 */
public class WakingGraves extends BlightJob {
    private final Tasks.WeakPoints source = new Tasks.WeakPoints();
    private float[][] grave;
    private int[] opens;
    private Bone[] stones, lamps, hands;
    private Bone trees;
    private int count, waves, health, origin, wave;

    @Override
    protected void make() {
        count = Math.round(stage.option("graves"));
        waves = Math.min(Math.round(stage.option("waves")), count - 1);
        health = Math.round(stage.option("source-health"));
        origin = stage.random.nextInt(count);
        wave = notice() + Math.max(14, ticks(22));
        grave = new float[count][];
        opens = new int[count];
        float turn = stage.random.nextFloat() * 6.283f;
        List<Integer> others = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            grave[i] = around(i, count, 7.6f, turn);
            opens[i] = -1000;
            if (i != origin) others.add(i);
        }
        Collections.shuffle(others, stage.random);
        for (int i = 0; i < others.size(); i++) opens[others.get(i)] = stage.warn() + 4 + (i % waves) * wave + notice();
        source.add("source", grave[origin][0], 1.3f, grave[origin][1], 0.85f, health);
        stones = new Bone[count];
        lamps = new Bone[count];
        hands = new Bone[count];
        for (int i = 0; i < count; i++) {
            stones[i] = bone();
            stones[i].add(Rot.box("mossy_cobblestone", 0, 0.9f, 0, 1.3f, 1.8f, 0.35f));
            stones[i].add(Rot.box("mossy_stone_bricks", 0, 1.95f, 0, 0.9f, 0.35f, 0.34f));
            stones[i].add(Rot.box("sculk", 0.2f, 0.9f, -0.19f, 0.5f, 0.7f, 0.05f));
            stones[i].add(Rot.box("coarse_dirt", 0, 0.14f, -1.1f, 1.2f, 0.28f, 1.8f));
            lamps[i] = bone();
            lamps[i].add(Rot.box("soul_lantern", 0.85f, 0.45f, -0.3f, 0.45f, 0.55f, 0.45f));
            lamps[i].add(Rot.box("dark_oak_fence", 0.85f, 0.1f, -0.3f, 0.2f, 0.3f, 0.2f));
            hands[i] = bone();
            hands[i].add(Rot.box("bone_block", 0, 0.7f, 0, 0.35f, 1.4f, 0.35f));
            hands[i].add(Rot.box("bone_block", 0, 1.55f, 0, 0.8f, 0.4f, 0.3f));
            for (int k = -2; k <= 1; k++) {
                hands[i].add(Rot.box("bone_block", k * 0.22f + 0.11f, 2.05f, 0.05f, 0.14f, 0.65f, 0.14f).rotZ((k + 0.5) * -0.2));
            }
        }
        trees = bone();
        for (int i = 0; i < 8; i++) {
            float[] at = around(i, 8, 13.6f, turn + 0.4f);
            Rot.deadTree(trees, at[0], at[1], i);
        }
    }

    /** When every grave but the source has shown itself. */
    private int reveal() {
        return stage.warn() + 4 + (waves - 1) * wave + notice() + 6;
    }

    @Override
    protected int window() {
        // The graves open at their own pace, so only the rest is hurried
        return Math.round((waves * wave) * stage.speed()) + 180 + health * 12;
    }

    @Override
    protected float yardRadius() {
        return 12;
    }

    @Override
    protected String task() {
        return "One grave never opens. Watch, then break that one.";
    }

    /** A grave reaches for you: the ground round it, and a line to where you are. */
    private void reach(int i, int when) {
        float dx = stage.target.pos.x - grave[i][0], dz = stage.target.pos.z - grave[i][1];
        float length = Math.max(0.5f, (float) Math.hypot(dx, dz));
        plan(when, 3, new Hit.Circle(grave[i][0], grave[i][1], 2.2f * stage.size(), 0, 2.6f),
                new Hit.Lane(grave[i][0], grave[i][1], grave[i][0] + dx / length * (length + 3),
                        grave[i][1] + dz / length * (length + 3), 1.3f * stage.size(), 0, 2.2f));
    }

    @Override
    protected void work(int t, Frame f) {
        for (int i = 0; i < count; i++) {
            if (i != origin && t == opens[i] - notice()) reach(i, opens[i]);
        }
        int every = Math.max(notice() + 10, ticks(stage.option("grab-ticks")));
        if (t >= reveal() && (t - reveal()) % every == 8 && t + notice() < deadline()) {
            int i = stage.random.nextInt(count);
            reach(i == origin ? (i + 1) % count : i, t + notice());
        }
    }

    @Override
    public void onStrike(String id, Actor by) {
        if (id.equals("source")) {
            source.strike(id, now);
            return;
        }
        int i = Integer.parseInt(id.substring(5));
        plan(now + notice(), 3, new Hit.Circle(grave[i][0], grave[i][1], 3.2f * stage.size(), 0, 2.6f));
    }

    @Override
    protected void look(int t, Frame f) {
        hazards(t, f);
        boolean open = !succeeded() && t >= reveal();
        if (open) {
            for (int i = 0; i < count; i++) {
                if (i == origin) source.declare(f);
                else f.target("grave" + i, grave[i][0], 1.3f, grave[i][1], 0.85f);
            }
        }
        float rise = smooth(t / 24f);
        Rot.pose(f, trees).at(0, -8 * (1 - rise), 0);
        for (int i = 0; i < count; i++) {
            float x = grave[i][0], z = grave[i][1];
            float yaw = (float) Math.atan2(x, z);
            boolean isSource = i == origin;
            int until = opens[i] - t;
            boolean trembling = !isSource && until > 0 && until <= notice();
            boolean opened = !isSource && until <= 0;
            boolean broken = isSource && succeeded();
            float shake = trembling ? 0.08f * sin(t * 2.1 + i) : 0;
            float fall = broken ? smooth((t - succeededAt()) / 20f) : 0;
            Rot.pose(f, stones[i]).at(x + shake, -3 * (1 - rise) - fall * 1.6f, z).rotY(yaw)
                    .rotX(opened ? 0.3 : fall * 0.9).rotZ(shake * 1.5);
            if (opened || broken) f.bone(lamps[i]).hide();
            else Rot.pose(f, lamps[i]).at(x, -3 * (1 - rise), z).rotY(yaw);
            if (opened) {
                float out = smooth(-until / 6f);
                Rot.pose(f, hands[i]).at(x - sin(yaw) * 1.1f, -2.2f * (1 - out), z - cos(yaw) * 1.1f)
                        .rotY(yaw).rotX(-0.25 + 0.15 * sin(t * 0.1 + i));
                if (-until < 30) f.prop("ghost" + i, "mob:vex", x, 1 - until * 0.15f, z, t * 12, 1.4f);
                if (until == 0) {
                    Rot.boom(f, x, 0.6f, z);
                    f.sound("entity.skeleton.ambient", x, 1, z, 3f, 0.5f);
                }
            } else {
                f.bone(hands[i]).hide();
                if (t % 7 == i) f.particle("SOUL_FIRE_FLAME", x + cos(yaw) * 0.85f, 0.8f, z - sin(yaw) * 0.85f, 2, 0.1f);
            }
            if (trembling && t % 4 == 0) {
                f.particle("DUST_PLUME", x, 0.4f, z, 8, 0.8f);
                if (t % 8 == 0) f.sound("block.gravel.hit", x, 0, z, 3f, 0.5f);
            }
        }
        if (t == reveal()) {
            f.notice("WHICH NEVER OPENED?", Rot.SOUL);
            f.sound("block.bell.use", 0, 3, 0, 3f, 0.6f);
        }
        if (succeeded() && t == succeededAt()) {
            float x = grave[origin][0], z = grave[origin][1];
            f.particle("SOUL", x, 1.5f, z, 80, 1.5f);
            f.lightning(x, 0, z);
            f.sound("entity.wither.death", x, 2, z, 2f, 1.4f);
        }
        if (t % 6 == 0) f.particle("WHITE_ASH", 0, 2, 0, 50, 8f);
        if (t == 1) f.sound("entity.zombie.ambient", 0, 0, 0, 4f, 0.4f);
    }

    @Override
    protected boolean done() {
        return source.allBroken();
    }

    @Override
    protected Coach job(int t, Actor me) {
        if (t < reveal()) return Coach.NONE;
        return source.coach(me, "source", "That one never opened");
    }
}
