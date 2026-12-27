package com.blockforge.chaoscraft.modes.devilsdream.attacks.scenery;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.devilsdream.attacks.display.NightTask;

import java.util.ArrayList;
import java.util.List;

import static com.blockforge.chaoscraft.modes.devilsdream.attacks.display.Toys.*;

/**
 * Grandmother's footsteps in the dark. Gather the sweets while the great doll head faces away, and be
 * stone still when it turns round. Its marbles roll at your ankles while its back is turned.
 */
final class GrandmotherSteps extends NightTask {
    private static final int TURN = 20;
    private static final float[][] LAMPS = {{-11, 11}, {11, 11}, {-11, -11}, {11, -11}};
    private static final String[] SWEETS = {"item:cookie", "item:apple", "item:melon_slice", "item:sweet_berries"};

    private Bone pillar, head, lids, marble;
    private Bone[] lamps;
    private final Tasks.Pickups sweets = new Tasks.Pickups();
    private int count, away, watch, rolled = -1;
    private float rollZ, rollFrom;
    private int rollAt = -100;

    @Override
    protected void make() {
        count = Math.round(stage.option("sweets"));
        away = Math.max(46, ticks(stage.option("away-ticks")));
        watch = ticks(stage.option("watch-ticks"));
        float turn = roll(0, TAU);
        for (int i = 0; i < count; i++) {
            float[] at = polar(turn + TAU * i / count, i % 2 == 0 ? 9.2f : 6.4f);
            sweets.add(at[0], at[1]);
        }
        float s = Math.max(0.85f, Math.min(1.3f, stage.size()));
        pillar = bone();
        box(pillar, "polished_blackstone", 0, 0.6f, 0, 4 * s, 1.2f, 3 * s);
        box(pillar, "red_wool", 0, 2.6f, 0, 3.4f * s, 2.8f, 2.2f * s);
        box(pillar, "white_wool", 0, 4.1f, 0, 3.8f * s, 0.35f, 2.6f * s);
        head = bone();
        box(head, "quartz_block", 0, 0, 0, 4.0f * s, 3.8f * s, 3.4f * s);
        for (int side = -1; side <= 1; side += 2) {
            box(head, "white_concrete", side * 0.9f * s, 0.4f * s, -1.73f * s, 1.0f * s, 0.8f * s, 0.06f);
            box(head, "black_concrete", side * 0.9f * s, 0.4f * s, -1.78f * s, 0.42f * s, 0.5f * s, 0.05f);
            box(head, "pink_concrete", side * 1.35f * s, -0.45f * s, -1.73f * s, 0.6f * s, 0.4f * s, 0.05f);
            box(head, "brown_wool", side * 2.2f * s, -0.2f * s, 0.2f, 0.5f, 3.6f * s, 2.6f * s);
            box(head, "red_wool", side * 2.25f * s, 1.7f * s, -0.6f, 0.7f, 0.7f, 0.7f);
        }
        box(head, "red_concrete", 0, -1.05f * s, -1.73f * s, 1.3f * s, 0.28f * s, 0.06f);
        box(head, "brown_wool", 0, 2.05f * s, 0, 4.5f * s, 0.6f * s, 3.8f * s);
        box(head, "brown_wool", 0, 0.2f, 1.85f * s, 4.3f * s, 3.9f * s, 0.4f);
        for (int i = -3; i <= 3; i++) box(head, "brown_wool", i * 0.56f * s, 1.55f * s, -1.76f * s, 0.5f, 0.6f, 0.08f);
        lids = bone();
        for (int side = -1; side <= 1; side += 2) {
            box(lids, "redstone_block", side * 0.9f * s, 0.4f * s, -1.83f * s, 0.7f * s, 0.5f * s, 0.05f);
        }
        lamps = bones(LAMPS.length);
        for (Bone lamp : lamps) {
            box(lamp, "dark_oak_log", 0, 1.6f, 0, 0.3f, 3.2f, 0.3f);
            box(lamp, "shroomlight", 0, 3.4f, 0, 0.8f, 0.8f, 0.8f);
            box(lamp, "red_stained_glass", 0, 3.4f, 0, 1.0f, 1.0f, 1.0f);
        }
        marble = bone();
        for (int i = 0; i < 3; i++) {
            marble.add(com.blockforge.chaoscraft.modes.devilsdream.attacks.display.Toys
                    .part(i == 0 ? "light_blue_stained_glass" : "blue_stained_glass", 0, 0, 0, 0.9f, 0.9f, 0.9f)
                    .rotZ(PI / 4 * i).rotX(PI / 7 * i));
        }
        box(marble, "gold_block", 0, 0, 0, 0.5f, 0.5f, 0.5f);
    }

    private int cycle() {
        return away + TURN + watch;
    }

    /** Ticks into the present cycle of turning away and looking. */
    private int into(int t) {
        return Math.floorMod(t - stage.warn(), cycle());
    }

    private boolean watching(int t) {
        return t >= stage.warn() && into(t) >= away + TURN;
    }

    @Override
    protected int window() {
        return Math.round(count * 100 + 320);
    }

    @Override
    protected String task() {
        return "Gather the sweets. Freeze when it looks";
    }

    @Override
    protected float yardRadius() {
        return 13;
    }

    @Override
    protected List<Hit> zones(int t) {
        List<Hit> hits = new ArrayList<>(threats.at(t));
        if (watching(t) && t < deadline()) hits.add(new Hit.Motion(0, 0, 15));
        return hits;
    }

    @Override
    protected void work(int t, Frame f) {
        if (t < stage.warn()) return;
        int taken = sweets.take(stage.actors);
        if (taken >= 0) {
            f.sound("entity.generic.eat", sweets.x(taken), 1, sweets.z(taken), 3, 1.4f);
            f.sound("block.amethyst_block.chime", sweets.x(taken), 1, sweets.z(taken), 3, 1.6f);
            f.particle("HEART", sweets.x(taken), 1.6f, sweets.z(taken), 4, 0.5f);
        }
        // One marble each time its back is turned
        int turnNo = (t - stage.warn()) / cycle();
        if (into(t) == 1 && turnNo != rolled && away >= 46) {
            rolled = turnNo;
            Actor prey = victim(turnNo);
            rollZ = prey.pos.z;
            rollFrom = stage.random.nextBoolean() ? 13 : -13;
            rollAt = t + 8;
            float speed = 26f / (away - 14);
            for (int k = 0; k <= away - 14; k++) {
                float x = rollFrom - Math.signum(rollFrom) * k * speed;
                threats.addUnmarked(new Hit.Lane(x - 0.3f, rollZ, x + 0.3f, rollZ, 0.8f, -1, 0.7f), rollAt + k, 1);
            }
        }
    }

    @Override
    protected boolean done() {
        return sweets.all();
    }

    @Override
    protected void pose(int t, Frame f) {
        float rise = smooth(t / 24f);
        float sunk = -10 * (1 - rise);
        boolean on = !succeeded() && t >= stage.warn() && t < deadline();
        int s = into(t);
        float facing;
        if (!on) facing = succeeded() ? 1 : 0;
        else if (s < away) facing = 1 - smooth(s / 8f);
        else if (s < away + TURN) facing = smooth((s - away) / (float) TURN);
        else facing = 1;
        // Facing 1: her face to the room. Facing 0: the back of her head
        put(f, pillar, 0, sunk, 15.5f);
        double yaw = PI * (1 - facing);
        float tilt = succeeded() ? smooth((t - succeededAt()) / 20f) * 0.35f : 0;
        float rattle = on && s >= away && s < away + TURN ? sin(t * 2.8f) * 0.05f : 0;
        put(f, head, 0, sunk + 6.3f, 15.5f).rotY(yaw).rotZ(tilt + rattle);
        Frame.State red = put(f, lids, 0, sunk + 6.3f, 15.5f).rotY(yaw).rotZ(tilt + rattle);
        if (!(on && watching(t))) red.hide();
        for (int i = 0; i < LAMPS.length; i++) put(f, lamps[i], LAMPS[i][0], sunk, LAMPS[i][1]);

        for (int i = 0; i < sweets.size(); i++) {
            if (sweets.taken(i) || t < 16) continue;
            float bob = sin(t * 0.15f + i) * 0.12f;
            f.prop("sweet" + i, SWEETS[i % SWEETS.length], sweets.x(i), 0.8f + bob, sweets.z(i), t * 5 + i * 60, 1.4f);
            if (t % 8 == i % 8) f.particle("END_ROD", sweets.x(i), 1.5f, sweets.z(i), 2, 0.3f);
        }

        int since = t - rollAt;
        if (on && since >= -8 && since <= away - 14) {
            float speed = 26f / (away - 14);
            float x = rollFrom - Math.signum(rollFrom) * Math.max(0, since) * speed;
            put(f, marble, x, 0.45f, rollZ).rotZ(-x * 1.6);
            if (since < 0 && t % 3 == 0) {
                for (int k = -6; k <= 6; k += 2) f.dust(0x40A0FF, k * 1.8f, 0.15f, rollZ, 1, 0, 1.1f);
            }
            if (since % 6 == 0) f.sound("block.glass.step", x, 0.5f, rollZ, 3, 0.6f);
        } else {
            hide(f, marble);
        }

        if (on) {
            if (s == 0) {
                f.sound("block.note_block.flute", 0, 6, 15, 4, 1.0f);
                f.notice("Her back is turned", 0x80FF90);
            }
            if (s == away) {
                f.sound("block.bell.use", 0, 6, 15, 4, 1.4f);
                f.notice("She's turning...", 0xFFD040);
            }
            if (s > away && s < away + TURN && s % 4 == 0) f.sound("block.wooden_button.click_on", 0, 6, 15, 4, 0.6f);
            if (s == away + TURN) {
                f.sound("entity.elder_guardian.curse", 0, 6, 15, 4, 1.4f);
                f.notice("FREEZE", 0xFF3030);
            }
            if (watching(t)) {
                f.hit(new Hit.Motion(0, 0, 15));
                // Her gaze lies across the room
                for (int k = 0; k < 90; k++) {
                    float[] at = polar(k * 2.39996 + t * 0.01, (float) Math.sqrt(k / 90.0) * 13);
                    if (k % 3 == t % 3) f.dust(0xFF2020, at[0], 0.15f, at[1], 1, 0.1f, 1.4f);
                }
            }
        }
        if (t % 4 == 0) {
            float[] mote = polar(t * 0.21, 3 + (t % 29) / 3f);
            f.particle("WHITE_ASH", mote[0], 3, mote[1], 8, 1.5f);
        }
    }

    @Override
    protected Coach job(int t, Actor me) {
        if (t < stage.warn()) return Coach.NONE;
        return sweets.coach(me, "Grab the sweets");
    }
}
