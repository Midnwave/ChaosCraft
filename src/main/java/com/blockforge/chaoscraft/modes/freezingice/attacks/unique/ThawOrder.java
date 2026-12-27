package com.blockforge.chaoscraft.modes.freezingice.attacks.unique;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.freezingice.attacks.display.FrostJob;

import java.util.ArrayList;
import java.util.List;

import static com.blockforge.chaoscraft.modes.freezingice.attacks.display.IceShapes.*;

/**
 * Old braziers frozen under different depths of ice, and the warmth of each one freed helps with the next.
 * Read the ice and strike them from the thinnest to the thickest. One blow out of turn and they all freeze over.
 */
public class ThawOrder extends FrostJob {
    private static final float RING = 5.5f;

    private int count, wrongAt = -100, wrong = -1, gone;
    private float turn;
    /** Which pillar stands at each place in the order, thinnest first. */
    private int[] order;
    private final Tasks.WeakPoints points = new Tasks.WeakPoints();
    private Bone[] braziers, ice, flames;
    private Bone shard;
    private final List<float[]> shards = new ArrayList<>();
    private Actor blamed;

    @Override
    protected void make() {
        count = Math.round(stage.option("pillars"));
        turn = (float) (stage.random.nextDouble() * Math.PI * 2);
        order = new int[count];
        for (int i = 0; i < count; i++) order[i] = i;
        for (int i = count - 1; i > 0; i--) {
            int k = stage.random.nextInt(i + 1);
            int swap = order[i];
            order[i] = order[k];
            order[k] = swap;
        }
        braziers = new Bone[count];
        ice = new Bone[count];
        flames = new Bone[count];
        for (int rank = 0; rank < count; rank++) {
            int i = order[rank];
            points.add("seal_" + i, x(i), 1.3f, z(i), 0.85f, 1);
            Bone brazier = braziers[i] = bone();
            box(brazier, "polished_blackstone", 0, 0.15f, 0, 0.9f, 0.3f, 0.9f);
            box(brazier, "chiseled_stone_bricks", 0, 0.75f, 0, 0.4f, 0.9f, 0.4f);
            box(brazier, "iron_block", 0, 1.3f, 0, 0.9f, 0.25f, 0.9f);
            box(brazier, "coal_block", 0, 1.48f, 0, 0.65f, 0.14f, 0.65f);
            Bone shell = ice[i] = bone();
            float width = 0.95f + rank * 0.34f, height = 2.1f + rank * 0.26f;
            box(shell, "light_blue_stained_glass", 0, height / 2, 0, width, height, width);
            box(shell, rank > 1 ? "ice" : "white_stained_glass", 0, height * 0.35f, 0, width * 1.1f, height * 0.4f, width * 1.1f)
                    .rotY(Math.PI / 4);
            // One icicle on the crown for each step of thickness, so they can be counted too
            for (int k = 0; k <= rank; k++) {
                double a = k * Math.PI * 2 / (rank + 1);
                float out = rank == 0 ? 0 : width * 0.34f;
                spike(shell, sin(a) * out, height, cos(a) * out, 0.6f, 0.24f);
            }
            ColdKit.flames(flames[i] = bone(), 0.7f);
        }
        shard = bone();
        icicle(shard, 0, 2.6f, 0, 2.6f, 0.9f);
    }

    @Override
    protected int window() {
        return Math.round((140 + count * 60) * Math.max(1, stage.speed()));
    }

    @Override
    protected String task() {
        return "Strike the frozen braziers from the thinnest ice to the thickest";
    }

    @Override
    protected float yardRadius() {
        return 10;
    }

    private float x(int i) {
        return sin(turn + i * Math.PI * 2 / count) * RING;
    }

    private float z(int i) {
        return cos(turn + i * Math.PI * 2 / count) * RING;
    }

    @Override
    public void onStrike(String id, Actor by) {
        int i = Integer.parseInt(id.substring(id.indexOf('_') + 1));
        if (points.strikeInOrder(id, now)) {
            gone++;
            blamed = null;
        } else if (!points.broken(id) && !next(id)) {
            wrongAt = now;
            wrong = i;
            gone = 0;
            blamed = by;
        }
    }

    private boolean next(String id) {
        for (int rank = 0; rank < count; rank++) {
            String key = "seal_" + order[rank];
            if (!points.broken(key)) return key.equals(id);
        }
        return false;
    }

    @Override
    protected List<Hit> hazards(int t) {
        List<Hit> zones = new ArrayList<>();
        for (float[] drop : shards) {
            if (t >= drop[2] && t < drop[2] + 3) zones.add(new Hit.Circle(drop[0], drop[1], 1.3f, 0, 3));
        }
        int age = t - stage.warn() - 46;
        if (age >= 0 && age % 66 < 40) zones.add(new Hit.Ring(0, 0, 9.8f - (age % 66) * 0.23f, 0.5f, 0, 0.55f));
        return zones;
    }

    @Override
    protected void work(int t, Frame f) {
        int gap = Math.max(30, Math.round(stage.option("shard-gap") / stage.speed()));
        if (t >= stage.warn() && (t - stage.warn()) % gap == 10) {
            Actor prey = ColdKit.coldest(stage);
            shards.add(new float[]{prey.pos.x, prey.pos.z, t + 32});
            replan();
        }
        if (t >= stage.warn()) points.declare(f);
        if (blamed != null) {
            ColdKit.freeze(f, blamed, 8);
            f.sound("block.beacon.deactivate", blamed.pos.x, 1, blamed.pos.z, 3f, 0.7f);
            f.sound("block.glass.break", x(wrong), 2, z(wrong), 3f, 0.5f);
            f.notice("Too thick! They freeze over again", 0x9FE8FF);
            blamed = null;
        }
    }

    @Override
    protected boolean done() {
        return points.allBroken();
    }

    @Override
    protected void succeed(Frame f) {
        super.succeed(f);
        for (Actor actor : stage.actors) ColdKit.warm(f, actor, 16);
    }

    @Override
    protected void pose(int t, Frame f) {
        float rise = smooth(t / 20f);
        for (int i = 0; i < count; i++) {
            boolean free = points.broken("seal_" + i);
            f.bone(braziers[i]).at(x(i), -2 * (1 - rise), z(i));
            Frame.State shell = f.bone(ice[i]);
            if (free) shell.hide();
            else {
                float jolt = t - wrongAt < 12 ? sin(t * 2.2 + i) * 0.08f : 0;
                shell.at(x(i) + jolt, -4 * (1 - rise), z(i)).rotY(heading(-x(i), -z(i)));
                if (t % 9 == i) frost(f, x(i), 1.6f, z(i), 2, 0.6f);
            }
            ColdKit.burn(f, t, flames[i], x(i), 1.55f, z(i), free ? 1 : 0);
        }
        float[] drop = shards.isEmpty() ? null : shards.getLast();
        int due = drop == null ? 99 : (int) drop[2] - t;
        if (drop == null || due < -5 || succeeded()) f.bone(shard).hide();
        else {
            float u = clamp01(due / 32f);
            f.bone(shard).at(drop[0], 9 * u * u, drop[1]);
            if (due == 0) shatter(f, drop[0], 0.4f, drop[1]);
        }
        int age = t - stage.warn() - 46;
        if (age >= 0 && age % 66 < 40 && !succeeded()) {
            float r = 9.8f - (age % 66) * 0.23f;
            for (int k = 0; k < 30; k++) {
                float[] at = around(k, 30, r, t * 0.02f);
                frost(f, at[0], 0.25f, at[1], 2, 0.15f);
            }
            if (age % 66 == 0) f.sound("block.glass.break", 0, 1, 0, 3f, 0.6f);
        }
    }

    @Override
    protected Coach wish(int t, Actor me) {
        // A moment to read the ice first
        if (t < stage.warn() + 8) return Coach.NONE;
        return points.coach(me, "The thinnest ice first");
    }
}
