package com.blockforge.chaoscraft.modes.devilsdream.attacks.scenery;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.devilsdream.attacks.display.NightTask;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import static com.blockforge.chaoscraft.modes.devilsdream.attacks.display.Toys.*;

/**
 * A child nobody can see chalks squares on the floor and lights them one by one. Hop on them in that
 * order while the skipping rope comes round, sometimes at your shins and sometimes at your neck.
 */
final class Hopscotch extends NightTask {
    private static final float RING = 7.2f;
    private static final float ROPE = 11.5f;
    private static final int LINKS = 10;

    private Bone swing;
    private Bone[] squares, beacons, rope;
    private float[][] places;
    private int[][] orders;
    private int[] standingOn;
    private int count, rounds, round, step, shown;
    private float omega, start;
    private boolean[] high;

    @Override
    protected void make() {
        count = Math.round(stage.option("squares"));
        rounds = Math.round(stage.option("rounds"));
        omega = Math.min(0.09f, 0.042f * stage.speed() * stage.option("rope-speed"))
                * (stage.random.nextBoolean() ? 1 : -1);
        start = roll(0, TAU);
        high = new boolean[64];
        for (int i = 1; i < high.length; i++) high[i] = stage.random.nextFloat() < 0.4f;
        places = new float[count][];
        float turn = roll(0, TAU);
        squares = bones(count);
        beacons = bones(count);
        for (int i = 0; i < count; i++) {
            places[i] = polar(turn + TAU * i / count, RING);
            Bone square = squares[i];
            box(square, "white_concrete", 0, 0.03f, -1.05f, 2.2f, 0.04f, 0.14f);
            box(square, "white_concrete", 0, 0.03f, 1.05f, 2.2f, 0.04f, 0.14f);
            box(square, "white_concrete", -1.05f, 0.03f, 0, 0.14f, 0.04f, 2.0f);
            box(square, "white_concrete", 1.05f, 0.03f, 0, 0.14f, 0.04f, 2.0f);
            // Chalk dots, one more for each square round the ring
            for (int k = 0; k <= i; k++) {
                box(square, "light_blue_concrete", -0.55f + (k % 3) * 0.55f, 0.03f, -0.55f + (k / 3) * 0.55f,
                        0.28f, 0.04f, 0.28f);
            }
            box(beacons[i], "yellow_stained_glass", 0, 1.6f, 0, 0.45f, 3.2f, 0.45f);
            box(beacons[i], "shroomlight", 0, 0.12f, 0, 1.7f, 0.1f, 1.7f);
        }
        orders = new int[rounds][count];
        for (int r = 0; r < rounds; r++) {
            List<Integer> mix = new ArrayList<>();
            for (int i = 0; i < count; i++) mix.add(i);
            Collections.shuffle(mix, stage.random);
            // A new round never starts on the square the last one ended on
            if (r > 0 && mix.get(0) == orders[r - 1][count - 1]) Collections.swap(mix, 0, 1);
            for (int i = 0; i < count; i++) orders[r][i] = mix.get(i);
        }
        standingOn = new int[8];
        for (int i = 0; i < standingOn.length; i++) standingOn[i] = -1;
        rope = bones(LINKS);
        for (Bone link : rope) box(link, "red_wool", 0, 0, 0, 0.22f, 0.22f, 1);
        swing = bone();
        box(swing, "stripped_oak_wood", -2.4f, 3, 0, 0.35f, 6, 0.35f);
        box(swing, "stripped_oak_wood", 2.4f, 3, 0, 0.35f, 6, 0.35f);
        box(swing, "stripped_oak_wood", 0, 6.0f, 0, 5.2f, 0.35f, 0.35f);
        box(swing, "iron_chain[axis=y]", -0.6f, 3.7f, 0, 0.4f, 4.4f, 0.4f);
        box(swing, "iron_chain[axis=y]", 0.6f, 3.7f, 0, 0.4f, 4.4f, 0.4f);
        box(swing, "oak_planks", 0, 1.45f, 0, 1.6f, 0.16f, 0.6f);
        shown = stage.warn() - 8;
    }

    @Override
    protected int window() {
        return rounds * count * 50 + 200;
    }

    @Override
    protected String task() {
        return "Hop the squares in the order they light";
    }

    @Override
    protected float yardRadius() {
        return 12;
    }

    private float angle(int t) {
        return start + omega * t;
    }

    private boolean highRope(int t) {
        int lap = (int) Math.floor(Math.abs(omega) * t / TAU);
        return high[Math.floorMod(lap, high.length)];
    }

    private Hit ropeHit(int t) {
        float[] from = polar(angle(t), 2.2f), to = polar(angle(t), ROPE);
        boolean up = highRope(t);
        return new Hit.Lane(from[0], from[1], to[0], to[1], 0.3f, up ? 1.55f : -1, up ? 2.5f : 0.7f);
    }

    @Override
    protected List<Hit> zones(int t) {
        List<Hit> hits = new ArrayList<>(count + 1);
        if (t >= stage.warn() && t < deadline()) hits.add(ropeHit(t));
        // Only for the coach: stay off every square but the next and the one just left
        if (round < rounds) {
            int next = orders[round][step];
            int was = step > 0 ? orders[round][step - 1] : -1;
            for (int i = 0; i < count; i++) {
                if (i != next && i != was && i != standingOn[0]
                        && stage.target.distanceXZ(places[i][0], places[i][1]) > 1.45f) {
                    hits.add(new Hit.Circle(places[i][0], places[i][1], 1.0f, -1, 4));
                }
            }
        }
        return hits;
    }

    private int under(Actor actor) {
        if (actor.air > 0.3f) return -2;
        for (int i = 0; i < count; i++) {
            if (Math.abs(actor.pos.x - places[i][0]) <= 1 && Math.abs(actor.pos.z - places[i][1]) <= 1) return i;
        }
        return -1;
    }

    @Override
    protected void work(int t, Frame f) {
        if (t < stage.warn()) return;
        for (int a = 0; a < Math.min(standingOn.length, stage.actors.size()) && round < rounds; a++) {
            int here = under(stage.actors.get(a));
            // In the air nothing changes
            if (here == -2 || here == standingOn[a]) continue;
            standingOn[a] = here;
            if (here < 0) continue;
            int next = orders[round][step];
            if (here == next) {
                step++;
                f.sound("block.note_block.xylophone", places[here][0], 1, places[here][1], 3, 0.7f + step * 0.12f);
                f.particle("HAPPY_VILLAGER", places[here][0], 0.8f, places[here][1], 14, 0.8f);
                if (step >= count) {
                    step = 0;
                    round++;
                    shown = t + 16;
                    f.sound("entity.player.levelup", places[here][0], 1, places[here][1], 3, 1.5f);
                }
            } else if (step > 0 && here != orders[round][step - 1]) {
                // Starting again from the first square counts, if that is the one landed on
                step = here == orders[round][0] ? 1 : 0;
                shown = t + 10;
                f.sound("block.note_block.didgeridoo", places[here][0], 1, places[here][1], 4, 0.5f);
                f.particle("ANGRY_VILLAGER", places[here][0], 1, places[here][1], 8, 0.8f);
            } else if (step == 0) {
                shown = t + 10;
            }
        }
    }

    @Override
    protected boolean done() {
        return round >= rounds;
    }

    @Override
    protected void pose(int t, Frame f) {
        float rise = smooth(t / 20f);
        boolean on = !succeeded() && t < deadline();
        for (int i = 0; i < count; i++) put(f, squares[i], places[i][0], -0.4f * (1 - rise), places[i][1]);
        // The order, one square after another
        int showing = -1;
        if (on && round < rounds && t >= shown) {
            int k = (t - shown) / 12;
            if (k < count) {
                showing = orders[round][k];
                if ((t - shown) % 12 == 0) {
                    f.sound("block.note_block.bell", places[showing][0], 2, places[showing][1], 4, 0.7f + k * 0.14f);
                }
            }
        }
        for (int i = 0; i < count; i++) {
            if (i == showing) put(f, beacons[i], places[i][0], 0, places[i][1]).rotY(t * 0.2);
            else hide(f, beacons[i]);
            boolean done = false;
            for (int k = 0; k < step && round < rounds; k++) done |= orders[round][k] == i;
            if (done && t % 6 == 0) f.dust(0x60FF80, places[i][0], 0.5f, places[i][1], 6, 0.6f, 1.2f);
        }
        if (on && t >= 12) {
            float a = angle(t);
            boolean up = highRope(t);
            float wasHeight = highRope(t - 10) ? 1.9f : 0.35f;
            float height = lerp(wasHeight, up ? 1.9f : 0.35f, smooth(1));
            for (int i = 0; i < LINKS; i++) {
                float r0 = 2.2f + i * (ROPE - 2.2f) / LINKS, r1 = 2.2f + (i + 1) * (ROPE - 2.2f) / LINKS;
                float[] p = polar(a, r0), q = polar(a, r1);
                float sag0 = sin(PI * i / LINKS) * (up ? 0.25f : -0.15f);
                float sag1 = sin(PI * (i + 1) / LINKS) * (up ? 0.25f : -0.15f);
                stretch(f, rope[i], p[0], height + sag0, p[1], q[0], height + sag1, q[1]);
            }
            float[] hand = polar(a, 1.9f), end = polar(a, ROPE + 0.3f);
            float yaw = (float) Math.toDegrees(-a);
            f.prop("hand", "mob:armor_stand", hand[0], 0, hand[1], yaw, 0.8f);
            f.prop("end", "mob:armor_stand", end[0], 0, end[1], yaw + 180, 0.8f);
            if (t >= stage.warn()) f.hit(ropeHit(t));
            if (t % 3 == 0) {
                float[] mid = polar(a, 7);
                f.dust(up ? 0xFF60C0 : 0x60C0FF, mid[0], height, mid[1], 6, 0.8f, 1.1f);
            }
            float[] tip = polar(a, 8);
            if (highRope(t + 20) != up && t % 6 == 0) {
                f.notice(up ? "Low rope next: jump" : "High rope next: sneak", up ? 0x60C0FF : 0xFF60C0);
            }
            if (t % 12 == 0) f.sound("entity.phantom.flap", tip[0], 1, tip[1], 2, up ? 1.6f : 1.0f);
        } else {
            for (Bone link : rope) f.bone(link).hide();
        }
        put(f, swing, 0, -7 * (1 - rise), 14.5f);
        if (t % 90 == 30) f.sound("entity.allay.ambient_without_item", 0, 2, 14, 4, 0.8f);
        if (t % 5 == 0) {
            float[] mote = polar(t * 0.29, 2 + (t % 19) / 2f);
            f.particle("WHITE_ASH", mote[0], 2, mote[1], 10, 1.2f);
        }
    }

    @Override
    protected Coach job(int t, Actor me) {
        if (t < stage.warn() || round >= rounds) return Coach.NONE;
        float[] next = places[orders[round][step]];
        return Coach.run(next[0], next[1], "Hop to the next square");
    }
}
