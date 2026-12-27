package com.blockforge.chaoscraft.modes.tutorial.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;
import org.joml.Vector3f;

import java.util.List;

/**
 * Atlas, the snail with the school globe on its back. It puts two brass rods out along the ground and
 * spins them round (jump them), spits a wedge of slime (step aside) and thumps the world down so that
 * the floor shakes square by square (hop to a quiet square, then back). Its lesson: pull out all the
 * map pins before the world spins off. Times match the cc_tu_globe_snail model's animations.
 */
public class AtlasSnail extends ClassBoss {
    private static final float PIN_AT = 6f, NEAR = 2.5f, FAR = 7.9f;

    private final Bone[] rods = new Bone[2];
    private final Bone[] pins = new Bone[4];
    private final float[][] places = new float[4][2];

    private Tasks.WeakPoints points;
    private int count, parity, spinAt, nextSpin;
    private float facing;

    @Override
    public String model() {
        return "cc_tu_globe_snail";
    }

    @Override
    protected List<Move> moves() {
        return List.of(new Move("spin", 1.2f, 3.4f), new Move("slime", 1.3f, 2.4f), new Move("quake", 1.5f, 3.2f));
    }

    @Override
    protected float jobSeconds() {
        return 14.5f;
    }

    @Override
    protected String task() {
        return "Pull out every map pin before the world spins off!";
    }

    @Override
    protected void blocks() {
        count = Math.round(stage.option("pins"));
        float turned = stage.random.nextFloat() * (float) (Math.PI * 2);
        String[] heads = {"red_concrete", "yellow_concrete", "lime_concrete", "purple_concrete"};
        for (int i = 0; i < 4; i++) {
            double a = turned + Math.PI * 2 * i / count;
            places[i][0] = sin(a) * PIN_AT;
            places[i][1] = cos(a) * PIN_AT;
            Bone pin = pins[i] = bone();
            pin.add(Props.box("iron_block", 0, 0.6f, 0, 0.16f, 1.2f, 0.16f));
            pin.add(Props.box(heads[i], 0, 1.5f, 0, 0.8f, 0.8f, 0.8f));
            pin.add(Props.box(heads[i], 0, 1.5f, 0, 1.0f, 0.45f, 0.45f));
            pin.add(Props.box(heads[i], 0, 1.5f, 0, 0.45f, 0.45f, 1.0f));
            pin.add(Props.box("white_concrete", 0, 0.04f, 0, 1.3f, 0.06f, 0.3f));
            pin.add(Props.box("white_concrete", 0, 0.04f, 0, 0.3f, 0.06f, 1.3f));
        }
        for (int i = 0; i < 2; i++) {
            rods[i] = bone();
            rods[i].add(Props.box("cut_copper", 0, 0, 0, 1, 1, 1));
        }
    }

    @Override
    protected Vector3f spot(Act act) {
        return act.kind.equals("job") ? super.spot(act) : beside(5);
    }

    @Override
    protected void aimed(Act act) {
        if (act.kind.equals("quake")) parity = stage.random.nextInt(2);
    }

    /** Which way the front rod points, so far into a spin; the other points the opposite way. */
    private static float rod(float yaw, float u) {
        return yaw - (float) Math.toRadians(200 * clamp01((u - 1.2f) / 1.5f));
    }

    private void rodsAt(List<Hit> hits, Vector3f from, float yaw, float u) {
        if (u < 1.2f || u > 2.7f) return;
        float way = rod(yaw, u);
        for (int side = 0; side < 2; side++) {
            hits.add(strip(from, way + side * (float) Math.PI, NEAR, FAR * size, 0.8f, 0.55f));
        }
    }

    /** The squares of floor that jump on one beat of a quake. */
    private static void squares(List<Hit> hits, int even) {
        for (int i = -3; i <= 3; i++) {
            for (int j = -3; j <= 3; j++) {
                if (i * i + j * j > 12 || Math.floorMod(i + j + even, 2) != 0) continue;
                hits.add(new Hit.Rect(3 * i, 3 * j, 1.45f, 1.45f, 0, 0, 2.4f));
            }
        }
    }

    @Override
    protected void hazards(Act act, int t, float u, List<Hit> hits) {
        Vector3f o = act.origin;
        switch (act.kind) {
            case "spin" -> rodsAt(hits, o, act.yaw, u);
            case "slime" -> {
                if (during(act, t, 1.3f, 1.55f)) hits.add(wedge(o, act.yaw, 0.55f, 0, 7.5f * size, 0, 2.4f));
            }
            case "quake" -> {
                if (during(act, t, 1.5f, 1.65f)) squares(hits, parity);
                if (during(act, t, 2.5f, 2.65f)) squares(hits, parity + 1);
            }
            default -> {
            }
        }
    }

    @Override
    protected void attack(Act act, int t, float u, Frame f) {
        switch (act.kind) {
            case "spin" -> {
                if (moment(act, t, 0.5f)) f.sound("block.grindstone.use", pos.x, 2, pos.z, 3f, 0.7f);
                if (moment(act, t, 1.2f)) f.sound("entity.player.attack.sweep", pos.x, 1, pos.z, 4f, 0.5f);
                if (u >= 1.2f && u <= 2.7f) {
                    for (int side = 0; side < 2; side++) {
                        Vector3f tip = ahead(act.origin, rod(act.yaw, u) + side * (float) Math.PI, FAR - 0.4f);
                        f.particle("CRIT", tip.x, 0.3f, tip.z, 3, 0.2f);
                    }
                }
            }
            case "slime" -> {
                if (moment(act, t, 0.6f)) f.sound("entity.slime.squish", pos.x, 2, pos.z, 3f, 0.5f);
                if (moment(act, t, 1.3f)) {
                    f.sound("entity.llama.spit", pos.x, 2, pos.z, 3f, 0.5f);
                    for (float d = 2; d < 7.5f; d += 1.1f) {
                        Vector3f at = ahead(act.origin, act.yaw, d);
                        f.particle("ITEM_SLIME", at.x, 0.8f, at.z, 14, d * 0.2f);
                    }
                }
            }
            case "quake" -> {
                if (moment(act, t, 1.5f) || moment(act, t, 2.5f)) {
                    f.sound("item.mace.smash_ground_heavy", pos.x, 0, pos.z, 3f, 0.6f);
                    int even = parity + (moment(act, t, 2.5f) ? 1 : 0);
                    List<Hit> jumped = new java.util.ArrayList<>();
                    squares(jumped, even);
                    for (Hit hit : jumped) {
                        Hit.Rect r = (Hit.Rect) hit;
                        f.particle("POOF", r.x(), 0.2f, r.z(), 6, 0.9f);
                    }
                }
            }
            default -> {
            }
        }
    }

    // ---- the lesson: out with the pins ----

    @Override
    protected void begin(Act act, Frame f) {
        points = new Tasks.WeakPoints();
        int health = Math.round(stage.option("pin-health"));
        for (int i = 0; i < count; i++) {
            points.add("pin" + i, places[i][0], 1.5f, places[i][1], 0.8f, health);
            f.sound("block.anvil.land", places[i][0], 0, places[i][1], 1f, 1.6f);
            f.particle("CLOUD", places[i][0], 0.3f, places[i][1], 10, 0.6f);
        }
        spinAt = -1000;
        nextSpin = now + Math.max(stage.warn(), 40) + 16;
    }

    @Override
    protected void work(Act act, int t, Frame f) {
        if (t >= act.go + 10) points.declare(f);
        int warning = Math.max(Math.max(36, lead()), ticks(1.2f));
        if (t >= nextSpin && t + warning + ticks(1.5f) < failAt(act)) {
            spinAt = t + warning;
            facing = heading(pos, stage.target.pos);
            nextSpin = spinAt + ticks(1.5f) + Math.round(60 / speed);
            replan();
        }
        if (t == spinAt - ticks(1.2f)) animate("spin", t);
        if (t == spinAt + ticks(2.2f)) animate(null, 0);
        if (t >= spinAt - ticks(1.2f) && t < spinAt + ticks(2.2f)) yaw = facing;
        if (spinAt > 0 && t == spinAt) f.sound("entity.player.attack.sweep", pos.x, 1, pos.z, 4f, 0.5f);
    }

    @Override
    protected void struck(String id, Actor by) {
        points.strike(id, now);
    }

    @Override
    protected boolean done() {
        return points.allBroken();
    }

    @Override
    protected void jobHazards(Act act, int t, List<Hit> hits) {
        rodsAt(hits, new Vector3f(), facing, 1.2f + (t - spinAt) * speed / 20f);
    }

    @Override
    protected Coach jobCoach(Act act, int t, Actor me) {
        return points == null ? Coach.NONE : points.coach(me, "Pull out the pins!");
    }

    // ---- what is shown ----

    @Override
    protected void footprint(Act act, int t, List<Hit> out) {
        float u = seconds(act, t);
        Vector3f o = act.origin;
        switch (act.kind) {
            case "spin" -> {
                if (u < 2.7f) out.add(new Hit.Sector(o.x, o.z, NEAR, FAR * size, (float) -Math.PI,
                        (float) Math.PI, 0, 0.55f));
            }
            case "slime" -> {
                if (u < 1.55f) out.add(wedge(o, act.yaw, 0.55f, 1.5f, 7.5f * size, 0, 2.4f));
            }
            case "quake" -> {
                if (u < 1.65f) squares(out, parity);
                else if (u < 2.65f) squares(out, parity + 1);
            }
            case "job" -> {
                if (spinAt > 0 && t < spinAt + ticks(1.5f)) {
                    out.add(new Hit.Sector(0, 0, NEAR, FAR * size, (float) -Math.PI, (float) Math.PI, 0, 0.55f));
                }
            }
            default -> {
            }
        }
    }

    @Override
    protected void pose(Act act, int t, Frame f) {
        float u = act.set ? seconds(act, t) : -99;
        boolean lesson = act.kind.equals("job") && t >= act.go && t < failAt(act) && !finished(act);
        float way = 0, turning = -99;
        Vector3f from = act.origin;
        if (act.kind.equals("spin") && act.set) {
            way = act.yaw;
            turning = u;
        } else if (lesson && spinAt > 0) {
            way = facing;
            turning = 1.2f + (t - spinAt) * speed / 20f;
            from = new Vector3f();
        }
        for (int side = 0; side < 2; side++) {
            if (turning < 0.6f || turning > 2.75f) {
                f.bone(rods[side]).hide();
                continue;
            }
            float heading = rod(way, turning) + side * (float) Math.PI;
            // Sliding out before the spin starts
            float far = FAR * size * clamp01((turning - 0.6f) / 0.5f);
            float length = Math.max(0.1f, far - 1.2f);
            Vector3f middle = ahead(from, heading, 1.2f + length / 2);
            f.bone(rods[side]).at(middle.x, 0.3f, middle.z).rotY(heading).scale(0.3f, 0.26f, length);
        }
        for (int i = 0; i < pins.length; i++) {
            if (!lesson || i >= count || points.broken("pin" + i)) f.bone(pins[i]).hide();
            else {
                float rise = smooth((t - act.go) / 12f);
                f.bone(pins[i]).at(places[i][0], -2.2f * (1 - rise), places[i][1]);
            }
        }
    }
}
