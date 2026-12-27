package com.blockforge.chaoscraft.modes.doom.attacks.display;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

import static com.blockforge.chaoscraft.modes.doom.attacks.display.DoomParts.*;

/**
 * Tombstones of different heights push up round you. Strike them from the shortest to the tallest
 * before the bell of the dead stops; a wrong one raises them all again. Hands grab from below.
 */
public class GraveTally extends DoomJob {
    private static final int REACH = 30;

    private final Tasks.WeakPoints order = new Tasks.WeakPoints();
    private Bone[] stones, hands;
    private float[][] spots;
    private final List<float[]> grabs = new ArrayList<>();
    private int count, mended = -100;

    @Override
    protected void make() {
        count = Math.round(stage.option("graves"));
        spots = new float[count][];
        stones = new Bone[count];
        float turn = stage.random.nextFloat() * TAU;
        List<Integer> places = new ArrayList<>();
        for (int i = 0; i < count; i++) places.add(i);
        java.util.Collections.shuffle(places, stage.random);
        // Stone 0 is the shortest; they are added in the order they must be struck
        for (int i = 0; i < count; i++) {
            spots[i] = around(places.get(i), count, 6.5f, turn);
            float height = 1.2f + i * 0.75f;
            stones[i] = bone();
            stones[i].add(block("cobbled_deepslate", 0, 0.2f, 0, 1.9f, 0.4f, 1));
            stones[i].add(block("deepslate_tiles", 0, 0.4f + height / 2, 0, 1.3f, height, 0.45f));
            stones[i].add(block("deepslate_tiles", 0, 0.4f + height, 0, 0.92f, 0.92f, 0.43f).rotZ(PI / 4));
            stones[i].add(block("cracked_deepslate_bricks", 0, 0.4f + height * 0.55f, -0.25f, 0.9f, 0.14f, 0.1f));
            stones[i].add(block("cracked_deepslate_bricks", 0, 0.4f + height * 0.55f, -0.25f, 0.14f, 0.55f, 0.1f));
            stones[i].add(block("soul_lantern", 0.75f, 0.65f, -0.2f, 0.45f, 0.45f, 0.45f));
            order.add("grave" + i, spots[i][0], 1.2f, spots[i][1], 0.9f, Math.round(stage.option("hits")));
        }
        hands = new Bone[3];
        for (int h = 0; h < hands.length; h++) {
            hands[h] = bone();
            for (int k = 0; k < 4; k++) {
                double a = TAU * k / 4;
                hands[h].add(block("bone_block", sin(a) * 0.6f, 0.6f, cos(a) * 0.6f, 0.24f, 1.2f, 0.24f)
                        .rotX(cos(a) * 0.3).rotZ(-sin(a) * 0.3));
                hands[h].add(block("bone_block", sin(a) * 0.55f, 1.35f, cos(a) * 0.55f, 0.18f, 0.6f, 0.18f)
                        .rotX(-cos(a) * 0.7).rotZ(sin(a) * 0.7));
            }
            hands[h].add(block("soul_soil", 0, 0.12f, 0, 1.6f, 0.24f, 1.6f));
        }
    }

    @Override
    protected float yardRadius() {
        return 9.5f;
    }

    @Override
    protected int window() {
        return 170 + count * (50 + Math.round(stage.option("hits")) * 14);
    }

    @Override
    protected String task() {
        return "Strike the graves, shortest to tallest!";
    }

    private float grabRadius() {
        return Math.min(2f, stage.option("hand-size") * stage.size());
    }

    @Override
    protected List<Hit> hazard(int t) {
        List<Hit> hits = new ArrayList<>();
        for (float[] grab : grabs) {
            int at = (int) grab[2] + REACH;
            if (t >= at && t < at + 4) hits.add(new Hit.Circle(grab[0], grab[1], grabRadius(), 0, 2));
        }
        return hits;
    }

    @Override
    protected int colour() {
        return 0x55DDDD;
    }

    @Override
    protected void work(int t, Frame f) {
        int every = ticks(stage.option("hands-every"));
        if (t >= stage.warn() && (t - stage.warn()) % every == 0 && t < deadline() - REACH) {
            float[] at = within(stage.target.pos.x, stage.target.pos.z, 0, 0, 9);
            grabs.add(new float[]{at[0], at[1], t});
            f.sound("entity.skeleton.ambient", at[0], 0, at[1], 1.5f, 0.5f);
        }
    }

    @Override
    public void onStrike(String id, Actor by) {
        int before = standing();
        if (!order.strikeInOrder(id, now) && standing() > before) mended = now;
    }

    private int standing() {
        int standing = 0;
        for (int i = 0; i < count; i++) if (!order.broken("grave" + i)) standing++;
        return standing;
    }

    @Override
    protected boolean done() {
        return order.allBroken();
    }

    @Override
    protected void draw(int t, Frame f) {
        if (!succeeded() && t < deadline()) order.declare(f);
        float rise = smooth(t / 24f);
        for (int i = 0; i < count; i++) {
            boolean broken = order.broken("grave" + i);
            float x = spots[i][0], z = spots[i][1];
            float height = 1.6f + i * 0.75f;
            f.bone(stones[i]).at(x, broken ? -height + 0.35f : -height * (1 - rise), z).rotY(angle(x, z));
            if (!broken && t % 8 == 0) f.particle("SOUL", x, height + 0.3f, z, 2, 0.3f);
        }
        if (t == 0) f.sound("block.bell.use", 0, 2, 0, 3f, 0.5f);
        if (t == mended + 1) {
            f.notice("Wrong grave! Shortest first.", 0xFF5555);
            f.sound("entity.wither.ambient", 0, 2, 0, 2f, 0.6f);
        }
        if (!succeeded() && t % 30 == 15) f.sound("block.bell.use", 0, 3, 0, 2f, 0.6f);
        for (Bone hand : hands) f.bone(hand).hide();
        for (int i = 0; i < grabs.size(); i++) {
            float[] grab = grabs.get(i);
            int since = t - (int) grab[2];
            if (since < 0 || since > REACH + 14 || succeeded()) continue;
            float up = since < REACH ? -1.8f + 0.5f * since / REACH : since < REACH + 4 ? 0 : -(since - REACH - 4) * 0.18f;
            f.bone(hands[i % hands.length]).at(grab[0], up, grab[1]).rotY(i);
            if (since < REACH && since % 4 == 0) f.particle("SOUL", grab[0], 0.2f, grab[1], 6, grabRadius() * 0.5f);
            if (since == REACH) {
                f.sound("entity.evoker_fangs.attack", grab[0], 0, grab[1], 2f, 0.6f);
                f.particle("LARGE_SMOKE", grab[0], 0.4f, grab[1], 12, 0.5f);
            }
        }
    }

    @Override
    protected Coach job(int t, Actor me) {
        return order.coach(me, "Next tallest");
    }
}
