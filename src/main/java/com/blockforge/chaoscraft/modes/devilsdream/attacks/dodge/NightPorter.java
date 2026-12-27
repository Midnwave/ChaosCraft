package com.blockforge.chaoscraft.modes.devilsdream.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;
import org.joml.Vector3f;

import java.util.List;

/**
 * The porter of a hotel nobody leaves. It slams the door off its back ahead and to both sides, whirls
 * its key ring round your ankles, knocks so that moving is fatal and rings at head height. Ring its
 * call bells in the order of their lamps and it has to answer them. Times match cc_dd_night_porter.
 */
final class NightPorter extends NightBoss {
    private static final int MOST = 5;

    private Bone[] ripple;
    private final Bone[] bells = new Bone[MOST], pressed = new Bone[MOST];
    private Bone key, suitcase;
    private final float[][] places = new float[MOST][2];

    private Tasks.WeakPoints calls;
    private int rung, heard;
    private Actor wronged;
    private final float[] drop = new float[2];
    private int dropAt = -1000;

    private int count() {
        return Math.round(stage.option("bells"));
    }

    @Override
    public String model() {
        return "cc_dd_night_porter";
    }

    @Override
    protected List<Move> moves() {
        return List.of(new Move("doorslam", 1.2f, 3.0f), new Move("keys", 1.2f, 3.0f),
                new Move("knock", 1.3f, 3.0f), new Move("bell", 1.2f, 3.0f));
    }

    @Override
    protected float jobSeconds() {
        return 4 + 3 * count();
    }

    @Override
    protected String task() {
        return "Ring its call bells in order: one lamp first, then two, then more.";
    }

    @Override
    protected String voice() {
        return "block.bell.resonate";
    }

    @Override
    protected void blocks() {
        ripple = wave(40, "waxed_copper_block", "gold_block", 0.34f, 0.3f);
        for (int i = 0; i < MOST; i++) {
            bells[i] = bone();
            pressed[i] = bone();
            for (Bone bell : new Bone[]{bells[i], pressed[i]}) {
                Dream.box(bell, "dark_oak_planks", 0, 0.3f, 0, 0.5f, 0.6f, 0.5f);
                Dream.box(bell, "crimson_planks", 0, 0.66f, 0, 0.85f, 0.12f, 0.85f);
            }
            Dream.box(bells[i], "gold_block", 0, 0.86f, 0, 0.62f, 0.3f, 0.62f);
            Dream.box(bells[i], "gold_block", 0, 1.08f, 0, 0.4f, 0.16f, 0.4f);
            Dream.box(bells[i], "iron_block", 0, 1.24f, 0, 0.14f, 0.18f, 0.14f);
            Dream.box(pressed[i], "waxed_copper_block", 0, 0.82f, 0, 0.62f, 0.2f, 0.62f);
            // One lamp for the first, two for the second, and so on
            for (int k = 0; k <= i; k++) {
                float x = (k - i / 2f) * 0.42f;
                Dream.box(bells[i], "shroomlight", x, 2.3f, 0, 0.28f, 0.28f, 0.28f);
                Dream.box(pressed[i], "sea_lantern", x, 2.3f, 0, 0.28f, 0.28f, 0.28f);
            }
        }
        key = bone();
        Dream.box(key, "gold_block", 0, 0, 3.1f, 0.16f, 0.16f, 6.2f);
        Dream.box(key, "gold_block", 0, 0, 6.3f, 0.7f, 0.2f, 0.5f);
        Dream.box(key, "gold_block", 0.4f, 0, 5.6f, 0.45f, 0.18f, 0.2f);
        Dream.box(key, "gold_block", 0.4f, 0, 5.1f, 0.3f, 0.18f, 0.2f);
        suitcase = bone();
        Dream.box(suitcase, "brown_wool", 0, 0.5f, 0, 1.8f, 1, 1.1f);
        Dream.box(suitcase, "waxed_copper_block", -0.6f, 0.5f, 0, 0.2f, 1.04f, 1.14f);
        Dream.box(suitcase, "waxed_copper_block", 0.6f, 0.5f, 0, 0.2f, 1.04f, 1.14f);
        Dream.box(suitcase, "black_concrete", 0, 1.14f, 0, 0.6f, 0.2f, 0.16f);
    }

    @Override
    protected Vector3f spot(Act act) {
        return switch (act.kind) {
            case "doorslam" -> beside(4);
            case "keys" -> beside(3.5f);
            default -> beside(6);
        };
    }

    private Hit.Rect slam(Act act, float turn, float half) {
        Vector3f c = ahead(act.origin, act.yaw + turn, 3.4f * size);
        return new Hit.Rect(c.x, c.z, half * size, 3.0f * size, act.yaw + turn, 0, 3);
    }

    private float whirl(Act act, float u) {
        return act.yaw + TAU * 1.25f * clamp01((u - 1.2f) / 1.2f);
    }

    @Override
    protected void hazards(Act act, int t, float u, List<Hit> hits) {
        Vector3f o = act.origin;
        switch (act.kind) {
            case "doorslam" -> {
                if (during(act, t, 1.2f, 1.4f)) hits.add(slam(act, 0, 1.8f));
                if (during(act, t, 2.0f, 2.2f)) {
                    hits.add(slam(act, PI / 2, 1.5f));
                    hits.add(slam(act, -PI / 2, 1.5f));
                }
            }
            case "keys" -> {
                if (u >= 1.2f && u < 2.4f) {
                    float now = whirl(act, u), before = whirl(act, Math.max(1.2f, u - speed / 20));
                    hits.add(new Hit.Sector(o.x, o.z, 0.5f, 6.5f * size, before - 0.1f, now + 0.1f, 0, 0.6f));
                }
            }
            case "knock" -> {
                if (during(act, t, 1.3f, 1.6f) || during(act, t, 2.1f, 2.4f)) {
                    hits.add(new Hit.Motion(o.x, o.z, YARD * 2.5f));
                }
            }
            case "bell" -> {
                for (float start = 1.2f; start < 2.0f; start += 0.7f) {
                    if (u >= start && u < start + 0.9f) {
                        hits.add(new Hit.Ring(o.x, o.z, 0.8f + (u - start) * 8, 0.45f, 1.55f, 2.7f));
                    }
                }
            }
            case "job" -> {
                // Lost luggage falls on you, and the lift bell rings at head height
                if (t >= dropAt && t < dropAt + 3) hits.add(new Hit.Circle(drop[0], drop[1], 1.7f, 0, 3));
                int q = jobTick(act, t) % ticks(70) - ticks(38);
                if (q >= 0 && q < ticks(30)) {
                    hits.add(new Hit.Ring(0, 0, 1.5f + q * 0.38f * speed, 0.45f, 1.55f, 2.7f));
                }
            }
            default -> {
            }
        }
    }

    @Override
    protected void attack(Act act, int t, float u, Frame f) {
        Vector3f o = act.origin;
        switch (act.kind) {
            case "doorslam" -> {
                if (moment(act, t, 0.4f)) f.sound("block.wooden_door.open", o.x, 3, o.z, 3, 0.5f);
                for (float at : new float[]{1.2f, 2.0f}) {
                    if (!moment(act, t, at)) continue;
                    f.sound("entity.zombie.attack_wooden_door", o.x, 1, o.z, 3, 0.6f);
                    f.sound("block.wooden_door.close", o.x, 1, o.z, 4, 0.5f);
                    for (float turn : at < 1.5f ? new float[]{0} : new float[]{PI / 2, -PI / 2}) {
                        Vector3f c = ahead(o, act.yaw + turn, 3.4f * size);
                        f.particle("LARGE_SMOKE", c.x, 0.3f, c.z, 30, 1.6f);
                        f.particle("EXPLOSION", c.x, 0.4f, c.z, 3, 1.2f);
                    }
                }
            }
            case "keys" -> {
                if (moment(act, t, 0.5f)) f.sound("block.chain.hit", o.x, 2, o.z, 4, 1.5f);
                if (u >= 0.9f && u < 2.4f) {
                    on(f, key, o.x, 0.3f, o.z).rotY(whirl(act, Math.max(1.2f, u)));
                    if (u >= 1.2f && t % 3 == 0) f.sound("block.chain.break", o.x, 0.5f, o.z, 2, 1.5f);
                }
            }
            case "knock" -> {
                if (moment(act, t, 0.3f)) f.notice("Knock, knock: freeze when it knocks!", 0xFFD060);
                for (float at : new float[]{0.6f, 1.3f, 2.1f}) {
                    if (moment(act, t, at)) f.sound("entity.zombie.attack_wooden_door", o.x, 2, o.z, 4, 0.5f);
                }
                if (u >= 0.6f && u < 2.4f && t % 4 == 0) f.particle("ENCHANT", o.x, 3, o.z, 20, 2);
            }
            case "bell" -> {
                for (float start = 1.2f; start < 2.0f; start += 0.7f) {
                    if (moment(act, t, start)) f.sound("block.bell.use", o.x, 3, o.z, 4, 0.7f);
                    if (u >= start && u < start + 0.9f && (start > 1.5f || u < 1.9f)) {
                        arc(f, ripple, o.x, o.z, 0.8f + (u - start) * 8, 0, TAU, 1.9f);
                    }
                }
            }
            default -> {
            }
        }
    }

    // ---- the call bells ----

    @Override
    protected void begin(Act act, Frame f) {
        calls = new Tasks.WeakPoints();
        rung = 0;
        heard = 0;
        wronged = null;
        dropAt = -1000;
        int count = count();
        float turn = roll(0, TAU);
        // Shuffled round the yard, so the next one is never simply the next along
        int[] seat = new int[count];
        for (int i = 0; i < count; i++) seat[i] = i;
        for (int i = count - 1; i > 0; i--) {
            int j = stage.random.nextInt(i + 1);
            int swap = seat[i];
            seat[i] = seat[j];
            seat[j] = swap;
        }
        for (int i = 0; i < count; i++) {
            float a = turn + TAU * seat[i] / count;
            places[i] = polar(a, 6.5f);
            calls.add("bell" + i, places[i][0], 0.9f, places[i][1], 0.8f, 1);
        }
        f.sound("block.bell.resonate", pos.x, 3, pos.z, 4, 1.2f);
    }

    @Override
    protected void work(Act act, int t, Frame f) {
        calls.declare(f);
        for (int i = 0; i < count(); i++) {
            on(f, calls.broken("bell" + i) ? pressed[i] : bells[i], places[i][0], 0, places[i][1])
                    .rotY(Math.atan2(places[i][0], places[i][1]));
        }
        if (jobTick(act, t) < 0) return;
        int p = jobTick(act, t) % ticks(70);
        if (p == 0) {
            drop[0] = stage.target.pos.x;
            drop[1] = stage.target.pos.z;
            dropAt = t + ticks(32);
            replan();
            f.sound("block.barrel.open", drop[0], 4, drop[1], 3, 0.5f);
        }
        if (t < dropAt + 8) {
            float k = clamp01((dropAt - t) / (float) Math.max(1, ticks(32)));
            on(f, suitcase, drop[0], k * k * 9, drop[1]).rotY(k * 4);
        }
        if (t == dropAt) {
            f.sound("block.wood.break", drop[0], 0, drop[1], 3, 0.6f);
            f.particle("POOF", drop[0], 0.4f, drop[1], 20, 1);
        }
        int q = p - ticks(38);
        if (q == 0) f.sound("block.bell.use", 0, 3, 0, 4, 0.5f);
        if (q >= 0 && q < ticks(30)) arc(f, ripple, 0, 0, 1.5f + q * 0.38f * speed, 0, TAU, 1.9f);
    }

    @Override
    protected void struck(String id, Actor by) {
        if (calls.strikeInOrder(id, now)) {
            rung++;
        } else if (!calls.broken(id)) {
            rung = 0;
            wronged = by;
        }
    }

    /** Punches arrive between ticks, so what they sounded like is played on the next one. */
    @Override
    protected void pose(Act act, int t, Frame f) {
        if (wronged != null) {
            f.sound("block.note_block.bass", pos.x, 3, pos.z, 4, 0.5f);
            f.notice("Wrong bell: they all spring back!", 0xFF5050);
            frighten(f, wronged);
            wronged = null;
            heard = 0;
        } else if (rung > heard) {
            f.sound("block.note_block.bell", pos.x, 3, pos.z, 4, 0.7f + 0.2f * rung);
            f.particle("END_ROD", places[rung - 1][0], 2, places[rung - 1][1], 16, 0.4f);
            heard = rung;
        }
    }

    @Override
    protected boolean done() {
        return calls != null && calls.allBroken();
    }

    @Override
    protected Coach jobCoach(Act act, int t, Actor me) {
        return calls.coach(me, "Ring the next bell!");
    }
}
