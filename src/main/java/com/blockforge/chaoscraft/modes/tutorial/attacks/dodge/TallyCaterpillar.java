package com.blockforge.chaoscraft.modes.tutorial.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Tally, the counting-bead caterpillar. It lunges and snaps (step aside), humps and slams two rings
 * out (jump) and flicks beads off in five straight lines (stand between them). Its lesson: it counts
 * out an order of colours; punch the posts in that order. Times match the cc_tu_abacus_caterpillar
 * model's animations.
 */
public class TallyCaterpillar extends ClassBoss {
    private static final float POST_AT = 6f;
    private static final String[] COLOURS = {"red_concrete", "yellow_concrete", "lime_concrete",
            "light_blue_concrete", "purple_concrete"};
    private static final String[] NAMES = {"Red", "Yellow", "Green", "Blue", "Purple"};

    private Bone[] first, second;
    private final Bone[] posts = new Bone[5], beads = new Bone[5], done = new Bone[5], flung = new Bone[5];
    private final float[][] places = new float[5][2];
    private final List<Integer> order = new ArrayList<>();
    private final int[] struckAt = new int[5];
    private final List<float[]> drops = new ArrayList<>();
    private Bone falling;
    private int count, next, showAt, shownBy, nextDrop, waveAt;

    @Override
    public String model() {
        return "cc_tu_abacus_caterpillar";
    }

    @Override
    protected List<Move> moves() {
        return List.of(new Move("chomp", 1.2f, 2.4f), new Move("ripple", 1.2f, 3.0f),
                new Move("beadshot", 1.4f, 2.6f));
    }

    @Override
    protected float jobSeconds() {
        return 16;
    }

    @Override
    protected String task() {
        return "Watch the beads count, then punch the posts in that order!";
    }

    @Override
    protected void blocks() {
        count = Math.round(stage.option("posts"));
        float turned = stage.random.nextFloat() * (float) (Math.PI * 2);
        for (int i = 0; i < 5; i++) {
            double a = turned + Math.PI * 2 * i / count;
            places[i][0] = sin(a) * POST_AT;
            places[i][1] = cos(a) * POST_AT;
            Bone post = posts[i] = bone();
            post.add(Props.box("stripped_oak_log", 0, 0.6f, 0, 0.36f, 1.2f, 0.36f));
            post.add(Props.box("oak_planks", 0, 0.08f, 0, 0.9f, 0.16f, 0.9f));
            post.add(Props.box(COLOURS[i], 0, 1.65f, 0, 0.9f, 0.9f, 0.9f));
            post.add(Props.box(COLOURS[i], 0, 1.65f, 0, 1.1f, 0.5f, 0.5f));
            post.add(Props.box(COLOURS[i], 0, 1.65f, 0, 0.5f, 0.5f, 1.1f));
            done[i] = bone().add(Props.box("sea_lantern", 0, 0, 0, 0.4f, 0.4f, 0.4f));
            Bone bead = beads[i] = bone();
            bead.add(Props.box(COLOURS[i], 0, 0, 0, 0.85f, 0.6f, 0.6f));
            bead.add(Props.box(COLOURS[i], 0, 0, 0, 0.6f, 0.85f, 0.6f));
            bead.add(Props.box("stripped_oak_log[axis=x]", 0, 0, 0, 1.1f, 0.12f, 0.12f));
            flung[i] = bone();
            flung[i].add(Props.box(COLOURS[i], 0, 0, 0, 0.8f, 0.55f, 0.55f));
            flung[i].add(Props.box(COLOURS[i], 0, 0, 0, 0.55f, 0.8f, 0.55f));
        }
        falling = bone();
        falling.add(Props.box("orange_concrete", 0, 0, 0, 0.9f, 0.65f, 0.65f));
        falling.add(Props.box("orange_concrete", 0, 0, 0, 0.65f, 0.9f, 0.65f));
        first = waveBones("orange_wool");
        second = waveBones("orange_wool");
        List<Integer> all = new ArrayList<>();
        for (int i = 0; i < count; i++) all.add(i);
        Collections.shuffle(all, stage.random);
        order.addAll(all);
    }

    @Override
    protected Vector3f spot(Act act) {
        return switch (act.kind) {
            case "chomp", "ripple" -> beside(4);
            case "job" -> super.spot(act);
            default -> beside(5);
        };
    }

    private float lane(Act act, int i) {
        return act.yaw + (float) (Math.PI * 2 * i / 5);
    }

    @Override
    protected void hazards(Act act, int t, float u, List<Hit> hits) {
        Vector3f o = act.origin;
        switch (act.kind) {
            case "chomp" -> {
                if (during(act, t, 1.2f, 1.45f)) hits.add(strip(o, act.yaw, 0, 5.8f * size, 2.4f, 2.4f));
            }
            case "ripple" -> {
                wave(hits, o.x, o.z, u, 1.2f, 2.2f, 2.0f);
                wave(hits, o.x, o.z, u, 2.0f, 3.0f, 2.0f);
            }
            case "beadshot" -> {
                if (!during(act, t, 1.4f, 1.6f)) return;
                for (int i = 0; i < 5; i++) hits.add(strip(o, lane(act, i), 1.0f, 12, 1.1f, 2.4f));
            }
            default -> {
            }
        }
    }

    @Override
    protected void attack(Act act, int t, float u, Frame f) {
        switch (act.kind) {
            case "chomp" -> {
                if (moment(act, t, 0.5f)) f.sound("entity.fox.ambient", pos.x, 2, pos.z, 3f, 0.7f);
                if (moment(act, t, 1.2f)) {
                    Vector3f tip = ahead(act.origin, act.yaw, 4f);
                    f.sound("entity.generic.eat", tip.x, 1, tip.z, 3f, 0.6f);
                    f.particle("CRIT", tip.x, 1f, tip.z, 20, 1.2f);
                }
            }
            case "ripple" -> {
                if (moment(act, t, 1.2f) || moment(act, t, 2.0f)) {
                    f.sound("block.wood.fall", pos.x, 0, pos.z, 3f, 0.7f);
                    f.sound("block.note_block.xylophone", pos.x, 1, pos.z, 3f, 0.6f);
                    f.particle("CLOUD", pos.x, 0.2f, pos.z, 16, 1.6f);
                }
            }
            case "beadshot" -> {
                if (moment(act, t, 0.6f)) f.sound("block.note_block.xylophone", pos.x, 2, pos.z, 3f, 1.0f);
                if (moment(act, t, 1.4f)) {
                    f.sound("entity.snowball.throw", pos.x, 2, pos.z, 3f, 0.6f);
                    f.sound("block.note_block.xylophone", pos.x, 2, pos.z, 3f, 1.8f);
                }
            }
            default -> {
            }
        }
    }

    // ---- the lesson: in the right order ----

    @Override
    protected void begin(Act act, Frame f) {
        drops.clear();
        next = 0;
        countOut(now + 8, 16);
        nextDrop = now + Math.max(stage.warn(), 40) + 10;
        waveAt = shownBy + 40;
        for (int i = 0; i < count; i++) struckAt[i] = -100;
    }

    /** Counts the order out from a tick, a bead every so many ticks. */
    private void countOut(int from, int apart) {
        showAt = from;
        shownBy = from + count * Math.round(apart / speed) + 8;
    }

    @Override
    protected void work(Act act, int t, Frame f) {
        yaw = (float) Math.PI;
        int apart = Math.max(1, (shownBy - 8 - showAt) / count);
        for (int k = 0; k < count; k++) {
            if (t == showAt + k * apart) {
                int colour = order.get(k);
                f.sound("block.note_block.xylophone", 0, 4, 0, 3f, 0.8f + 0.2f * colour);
                f.notice((k + 1) + ": " + NAMES[colour], 0xFFFFFF);
            }
        }
        if (t >= shownBy) {
            for (int i = 0; i < count; i++) {
                if (order.indexOf(i) >= next) f.target("post" + i, places[i][0], 1.6f, places[i][1], 0.8f);
            }
        }
        int fall = Math.max(36, lead());
        if (t >= nextDrop && t + fall + 4 < failAt(act)) {
            drops.add(new float[]{t + fall, stage.target.pos.x, stage.target.pos.z});
            nextDrop = t + Math.round(56 / speed);
            replan();
        }
        for (float[] drop : drops) {
            if (t == (int) drop[0]) {
                f.sound("block.note_block.xylophone", drop[1], 0, drop[2], 2f, 0.5f);
                f.particle("CRIT", drop[1], 0.4f, drop[2], 14, 0.8f);
            }
        }
        if (t == waveAt - ticks(1.2f) && waveAt + 24 < failAt(act)) animate("ripple", t);
        if (t == waveAt + 16) animate(null, 0);
    }

    @Override
    protected void struck(String id, Actor by) {
        if (!id.startsWith("post") || now < shownBy) return;
        int i = id.charAt(4) - '0';
        if (i < 0 || i >= count || now - struckAt[i] < 8) return;
        struckAt[i] = now;
        int at = order.indexOf(i);
        if (at < next) return;
        if (at == next) {
            next++;
        } else {
            next = 0;
            countOut(now + 16, 10);
            replan();
        }
    }

    @Override
    protected boolean done() {
        return next >= count;
    }

    @Override
    protected void jobHazards(Act act, int t, List<Hit> hits) {
        for (float[] drop : drops) {
            if (t >= drop[0] && t < drop[0] + 3) hits.add(new Hit.Circle(drop[1], drop[2], 1.4f, 0, 2.4f));
        }
        wave(hits, 0, 0, (t - waveAt) * speed / 20f, 0, 1.0f, 2.0f);
    }

    @Override
    protected Coach jobCoach(Act act, int t, Actor me) {
        if (t < shownBy || next >= count) return Coach.NONE;
        int i = order.get(next);
        return punch(me, places[i][0], places[i][1], "post" + i, "Punch the next colour!");
    }

    // ---- what is shown ----

    @Override
    protected void footprint(Act act, int t, List<Hit> out) {
        float u = seconds(act, t);
        Vector3f o = act.origin;
        switch (act.kind) {
            case "chomp" -> {
                if (u < 1.45f) out.add(strip(o, act.yaw, 1.5f, 5.8f * size, 2.4f, 2.4f));
            }
            case "ripple" -> {
                if (u < 2.0f) out.add(new Hit.Circle(o.x, o.z, 2.0f, 0, 0.55f));
            }
            case "beadshot" -> {
                if (u >= 1.6f) return;
                for (int i = 0; i < 5; i++) out.add(strip(o, lane(act, i), 1.8f, 11, 1.1f, 2.4f));
            }
            case "job" -> {
                for (float[] drop : drops) {
                    if (t < drop[0] + 3) out.add(new Hit.Circle(drop[1], drop[2], 1.4f, 0, 2.4f));
                }
                if (t >= waveAt - 40 && t < waveAt) out.add(new Hit.Circle(0, 0, 2.0f, 0, 0.55f));
            }
            default -> {
            }
        }
    }

    @Override
    protected void pose(Act act, int t, Frame f) {
        float u = act.set ? seconds(act, t) : -99;
        boolean lesson = act.kind.equals("job") && t >= act.go && t < failAt(act) && !finished(act);
        if (act.kind.equals("ripple") && act.set) {
            waveBlocks(f, first, act.origin.x, act.origin.z, u, 1.2f, 2.2f, 2.0f);
            waveBlocks(f, second, act.origin.x, act.origin.z, u, 2.0f, 3.0f, 2.0f);
        } else {
            waveBlocks(f, first, 0, 0, lesson ? (t - waveAt) * speed / 20f : -99, 0, 1.0f, 2.0f);
            waveBlocks(f, second, 0, 0, -99, 0, 0, 0);
        }
        for (int i = 0; i < 5; i++) {
            if (!lesson || i >= count) f.bone(posts[i]).hide();
            else {
                float rise = smooth((t - act.go) / 14f);
                f.bone(posts[i]).at(places[i][0], -2.2f * (1 - rise), places[i][1]);
            }
            if (lesson && i < count && order.indexOf(i) < next) {
                f.bone(done[i]).at(places[i][0], 2.6f, places[i][1]).rotY(t * 0.2).rotZ(0.7);
            } else {
                f.bone(done[i]).hide();
            }
        }
        int apart = Math.max(1, (shownBy - 8 - showAt) / Math.max(1, count));
        for (int k = 0; k < 5; k++) {
            // The beads of the order, in a row over its head; they go once it is time to punch
            if (lesson && k < count && t >= showAt + k * apart && t < shownBy + 30) {
                f.bone(beads[order.get(k)]).at((k - (count - 1) / 2f) * 1.25f, 5.4f, 0).scale(1.1f);
            }
        }
        for (int i = 0; i < 5; i++) {
            boolean showing = lesson && i < count && order.indexOf(i) >= 0 && t >= showAt
                    && order.indexOf(i) * apart <= t - showAt && t < shownBy + 30;
            if (!showing) f.bone(beads[i]).hide();
            if (act.kind.equals("beadshot") && u >= 1.4f && u <= 1.75f) {
                Vector3f at = ahead(act.origin, lane(act, i), 1.5f + (u - 1.4f) * 30);
                f.bone(flung[i]).at(at.x, 1.2f, at.z).rotY(lane(act, i));
            } else {
                f.bone(flung[i]).hide();
            }
        }
        float[] dropping = null;
        for (float[] drop : drops) {
            if (lesson && t >= drop[0] - 14 && t < drop[0]) dropping = drop;
        }
        if (dropping == null) f.bone(falling).hide();
        else f.bone(falling).at(dropping[1], 0.4f + (dropping[0] - t) * 0.55f, dropping[2]).rotY(t * 0.3);
    }
}
