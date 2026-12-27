package com.blockforge.chaoscraft.modes.tutorial.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;
import org.joml.Vector3f;

import java.util.List;

/**
 * Stretch, the referee. It sweeps its long neck round at head height (sneak), stamps rings out (jump),
 * flicks a red card down a line (step aside) and blows a long whistle that means freeze. Its lesson:
 * win the events. Stand in the winner's circle until your flag is right up the pole. Times match the
 * cc_tu_referee_giraffe model's animations.
 */
public class StretchGiraffe extends ClassBoss {
    private static final float CIRCLE_AT = 4.6f, CIRCLE = 1.6f;

    private Bone[] first, second;
    private Bone card, ring, pole, flag;

    private Tasks.Charge spot;
    private int won, nextAt, nextPlay, played, sweepAt, waveAt;
    private float facing;

    @Override
    public String model() {
        return "cc_tu_referee_giraffe";
    }

    @Override
    protected List<Move> moves() {
        return List.of(new Move("neck", 1.2f, 2.8f), new Move("stomp", 1.2f, 3.0f), new Move("whistle", 1.4f, 2.8f),
                new Move("card", 1.2f, 2.4f));
    }

    @Override
    protected float jobSeconds() {
        return 15.5f;
    }

    @Override
    protected String task() {
        return "Stand in the winner's circle until your flag is up!";
    }

    @Override
    protected void blocks() {
        first = waveBones("lime_wool");
        second = waveBones("lime_wool");
        card = bone();
        card.add(Props.box("red_concrete", 0, 0, 0, 0.9f, 0.12f, 1.3f).glow(0xFF3030));
        card.add(Props.box("white_concrete", 0, 0.07f, 0, 0.3f, 0.04f, 0.6f));
        ring = bone();
        for (int i = 0; i < 16; i++) {
            double a = Math.PI * 2 * i / 16;
            ring.add(Props.box(i % 2 == 0 ? "lime_concrete" : "white_concrete", cos(a) * CIRCLE, 0.07f,
                    sin(a) * CIRCLE, 0.3f, 0.12f, 0.66f).rotY(-a));
        }
        ring.add(Props.box("gold_block", 0, 0.05f, 0, 0.9f, 0.08f, 0.9f));
        pole = bone();
        pole.add(Props.box("iron_block", 0, 2.0f, 0, 0.16f, 4.0f, 0.16f));
        pole.add(Props.box("gold_block", 0, 4.1f, 0, 0.3f, 0.3f, 0.3f));
        flag = bone();
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 4; col++) {
                flag.add(Props.box((row + col) % 2 == 0 ? "white_wool" : "black_wool", 0.3f + col * 0.36f,
                        row * 0.32f, 0, 0.36f, 0.32f, 0.1f));
            }
        }
    }

    @Override
    protected Vector3f spot(Act act) {
        return switch (act.kind) {
            case "neck" -> beside(3.2f);
            case "stomp" -> beside(4);
            case "job" -> super.spot(act);
            case "card" -> beside(7);
            default -> beside(6);
        };
    }

    /** Where the head is as the neck comes round. */
    private static float neck(float yaw, float u) {
        return yaw - (float) Math.toRadians(-90 + 225 * (Math.max(1.2f, Math.min(2.0f, u)) - 1.2f));
    }

    private void sweepNeck(List<Hit> hits, Vector3f from, float yaw, float u) {
        if (u < 1.2f || u > 2.0f) return;
        hits.add(sweep(from, neck(yaw, u - speed / 20), neck(yaw, u), 1.4f, 4.6f * size, 1.55f, 2.4f));
    }

    private Hit.Sector neckArc(Vector3f from, float yaw) {
        return wedge(from, yaw, (float) (Math.PI / 2), 1.4f, 4.6f * size, 1.55f, 2.4f);
    }

    @Override
    protected void hazards(Act act, int t, float u, List<Hit> hits) {
        Vector3f o = act.origin;
        switch (act.kind) {
            case "neck" -> sweepNeck(hits, o, act.yaw, u);
            case "stomp" -> {
                wave(hits, o.x, o.z, u, 1.2f, 2.2f, 2.0f);
                wave(hits, o.x, o.z, u, 2.0f, 3.0f, 2.0f);
            }
            case "whistle" -> {
                if (during(act, t, 1.4f, 2.1f)) hits.add(new Hit.Motion(o.x, o.z, 32));
            }
            case "card" -> {
                if (u < 1.2f || u > 1.6f) return;
                hits.add(strip(o, act.yaw, flown(u - speed / 20), flown(u), 1.3f, 2.4f));
            }
            default -> {
            }
        }
    }

    private static float flown(float u) {
        return 1.5f + 12 * clamp01((u - 1.2f) / 0.4f);
    }

    @Override
    protected void attack(Act act, int t, float u, Frame f) {
        switch (act.kind) {
            case "neck" -> {
                if (moment(act, t, 0.5f)) f.sound("entity.llama.ambient", pos.x, 4, pos.z, 3f, 0.6f);
                if (moment(act, t, 1.2f)) f.sound("entity.player.attack.sweep", pos.x, 2, pos.z, 3f, 0.5f);
                if (u >= 1.2f && u <= 2.0f) {
                    Vector3f head = ahead(act.origin, neck(act.yaw, u), 3.8f);
                    f.particle("SWEEP_ATTACK", head.x, 2f, head.z, 1, 0.2f);
                }
            }
            case "stomp" -> {
                if (moment(act, t, 1.2f) || moment(act, t, 2.0f)) {
                    f.sound("entity.horse.step_wood", pos.x, 0, pos.z, 3f, 0.6f);
                    f.sound("block.wood.fall", pos.x, 0, pos.z, 3f, 0.6f);
                    f.particle("CLOUD", pos.x, 0.2f, pos.z, 16, 1.4f);
                }
            }
            case "whistle" -> {
                if (moment(act, t, 0.0f)) f.notice("Freeze when the whistle blows!", 0xFFE040);
                if (moment(act, t, 1.4f)) {
                    f.sound("block.note_block.flute", pos.x, 4, pos.z, 4f, 2.0f);
                    f.sound("entity.experience_orb.pickup", pos.x, 4, pos.z, 3f, 1.9f);
                    f.notice("FREEZE!", 0xFF4040);
                }
                if (u >= 1.4f && u <= 2.1f && t % 3 == 0) f.particle("NOTE", pos.x, 6, pos.z, 8, 1.6f);
            }
            case "card" -> {
                if (moment(act, t, 0.55f)) f.sound("block.note_block.pling", pos.x, 2, pos.z, 3f, 0.8f);
                if (moment(act, t, 1.2f)) f.sound("entity.arrow.shoot", pos.x, 2, pos.z, 3f, 1.5f);
            }
            default -> {
            }
        }
    }

    // ---- the lesson: get your flag up ----

    @Override
    protected void begin(Act act, Frame f) {
        won = 0;
        spot = null;
        played = 0;
        sweepAt = -1000;
        waveAt = -1000;
        nextAt = now + 4;
        nextPlay = now + Math.max(stage.warn(), 40) + 8;
    }

    @Override
    protected void work(Act act, int t, Frame f) {
        if (spot == null && t >= nextAt) {
            Vector3f at = circle();
            spot = new Tasks.Charge(at.x, at.z, CIRCLE, Math.round(stage.option("hold-ticks")));
            f.sound("block.note_block.flute", at.x, 1, at.z, 3f, 1.2f);
            f.particle("END_ROD", at.x, 1, at.z, 16, 0.8f);
        }
        if (spot != null) {
            boolean standing = spot.update(stage.actors);
            if (standing && t % 8 == 0) {
                f.sound("block.note_block.chime", spot.x, 1, spot.z, 2f, 0.7f + spot.fraction());
            }
            if (spot.full()) {
                won++;
                f.sound("entity.firework_rocket.twinkle", spot.x, 3, spot.z, 3f, 1.2f);
                f.particle("FIREWORK", spot.x, 3.5f, spot.z, 30, 0.8f);
                spot = null;
                nextAt = t + 8;
            }
        }
        int warning = Math.max(36, lead());
        if (t >= nextPlay && t + warning + ticks(0.8f) < failAt(act)) {
            facing = heading(pos, stage.target.pos);
            if (played++ % 2 == 0) {
                sweepAt = t + Math.max(warning, ticks(1.2f));
                nextPlay = sweepAt + ticks(1.6f);
            } else {
                waveAt = t + Math.max(warning, ticks(1.2f));
                nextPlay = waveAt + ticks(1.4f);
            }
            replan();
        }
        if (t == sweepAt - ticks(1.2f)) animate("neck", t);
        if (t == waveAt - ticks(1.2f)) animate("stomp", t);
        if (t == sweepAt + ticks(1.4f) || t == waveAt + ticks(1.0f)) animate(null, 0);
        if (t >= sweepAt - ticks(1.2f) && t < sweepAt + ticks(1.4f)) yaw = facing;
    }

    /** A new winner's circle, a little way from everyone. */
    private Vector3f circle() {
        Vector3f at = new Vector3f();
        double start = stage.random.nextFloat() * Math.PI * 2;
        float best = -1;
        for (int i = 0; i < 12; i++) {
            double a = start + Math.PI * 2 * i / 12;
            float x = sin(a) * CIRCLE_AT, z = cos(a) * CIRCLE_AT;
            float near = 99;
            for (Actor actor : stage.actors) near = Math.min(near, actor.distanceXZ(x, z));
            if (Math.min(near, 5) > best) {
                best = Math.min(near, 5);
                at.set(x, 0, z);
            }
        }
        return at;
    }

    @Override
    protected boolean done() {
        return won >= Math.round(stage.option("flags"));
    }

    @Override
    protected void jobHazards(Act act, int t, List<Hit> hits) {
        sweepNeck(hits, new Vector3f(), facing, 1.2f + (t - sweepAt) * speed / 20f);
        wave(hits, 0, 0, (t - waveAt) * speed / 20f, 0, 1.0f, 2.0f);
    }

    @Override
    protected Coach jobCoach(Act act, int t, Actor me) {
        return spot == null ? Coach.NONE : spot.coach("Stand in the winner's circle!");
    }

    // ---- what is shown ----

    @Override
    protected void footprint(Act act, int t, List<Hit> out) {
        float u = seconds(act, t);
        Vector3f o = act.origin;
        switch (act.kind) {
            case "neck" -> {
                if (u < 2.0f) out.add(neckArc(o, act.yaw));
            }
            case "stomp" -> {
                if (u < 2.0f) out.add(new Hit.Circle(o.x, o.z, 2.0f, 0, 0.55f));
            }
            case "whistle" -> {
                if (u < 2.1f) out.add(new Hit.Motion(o.x, o.z, 32));
            }
            case "card" -> {
                if (u < 1.6f) out.add(strip(o, act.yaw, 1.5f, 13.5f, 1.3f, 2.4f));
            }
            case "job" -> {
                if (t < sweepAt + ticks(0.8f) && sweepAt > 0) out.add(neckArc(new Vector3f(), facing));
                if (t < waveAt) out.add(new Hit.Circle(0, 0, 2.0f, 0, 0.55f));
            }
            default -> {
            }
        }
    }

    @Override
    protected void pose(Act act, int t, Frame f) {
        float u = act.set ? seconds(act, t) : -99;
        boolean lesson = act.kind.equals("job") && t >= act.go && t < failAt(act) && !finished(act);
        if (act.kind.equals("stomp") && act.set) {
            waveBlocks(f, first, act.origin.x, act.origin.z, u, 1.2f, 2.2f, 2.0f);
            waveBlocks(f, second, act.origin.x, act.origin.z, u, 2.0f, 3.0f, 2.0f);
        } else {
            waveBlocks(f, first, 0, 0, lesson ? (t - waveAt) * speed / 20f : -99, 0, 1.0f, 2.0f);
            waveBlocks(f, second, 0, 0, -99, 0, 0, 0);
        }
        if (act.kind.equals("card") && u >= 1.2f && u <= 1.6f) {
            Vector3f at = ahead(act.origin, act.yaw, flown(u));
            f.bone(card).at(at.x, 1.3f, at.z).rotY(act.yaw).rotZ(t * 0.9);
        } else {
            f.bone(card).hide();
        }
        if (!lesson || spot == null) {
            f.bone(ring).hide();
            f.bone(pole).hide();
            f.bone(flag).hide();
            return;
        }
        f.bone(ring).at(spot.x, 0, spot.z).rotY(t * 0.04);
        // The pole stands on the far side of the circle, out of your way
        float px = spot.x * (1 + CIRCLE / CIRCLE_AT), pz = spot.z * (1 + CIRCLE / CIRCLE_AT);
        f.bone(pole).at(px, 0, pz);
        f.bone(flag).at(px, 0.5f + 2.9f * spot.fraction(), pz).rotY(0.3 * sin(t * 0.2));
    }
}
