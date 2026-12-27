package com.blockforge.chaoscraft.modes.tutorial.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/**
 * Doodle, the chameleon from the art cupboard. Its tongue shoots a long way (step aside), it spits blobs
 * of paint (leave the circles) and drags its paintbrush tail across the floor in front (jump). Its
 * lesson: it hides behind one of three paintings; punch the one with its brush wagging over the top.
 * Times match the cc_tu_paint_chameleon model's animations.
 */
public class DoodleChameleon extends ClassBoss {
    private static final float CANVAS_AT = 8f, HIDE_AT = 9.7f;
    /** Ticks after a round starts before a painting can be punched. */
    private static final int RISEN = 22;
    private static final String[][] PAINT = {{"red_concrete", "yellow_concrete"},
            {"blue_concrete", "lime_concrete"}, {"purple_concrete", "orange_concrete"}};

    private final Vector3f[] spots = new Vector3f[3];
    private final Bone[] blobs = new Bone[3], splats = new Bone[3];
    private final Bone[] canvases = new Bone[3];
    private Bone brushTip;

    private float base, turned;
    private final Vector3f stood = new Vector3f(), hidden = new Vector3f();
    private final List<float[]> drips = new ArrayList<>();
    private int real, found, roundAt, burstAt, bursting, nextDrip;

    @Override
    public String model() {
        return "cc_tu_paint_chameleon";
    }

    @Override
    protected List<Move> moves() {
        return List.of(new Move("tongue", 1.2f, 2.4f), new Move("splat", 1.8f, 2.6f), new Move("brush", 1.0f, 2.6f));
    }

    @Override
    protected float jobSeconds() {
        return 15;
    }

    @Override
    protected String task() {
        return "Where did it go? Punch the painting with the wagging brush!";
    }

    @Override
    protected void blocks() {
        base = stage.random.nextFloat() * (float) (Math.PI * 2);
        for (int i = 0; i < 3; i++) {
            spots[i] = new Vector3f();
            blobs[i] = bone();
            blobs[i].add(Props.box(PAINT[i][0], 0, 0, 0, 0.8f, 0.8f, 0.8f));
            blobs[i].add(Props.box(PAINT[i][1], 0.2f, 0.2f, 0.1f, 0.6f, 0.6f, 0.6f));
            splats[i] = bone();
            splats[i].add(Props.box(PAINT[i][0], 0, 0.06f, 0, 1.7f, 0.1f, 1.2f));
            splats[i].add(Props.box(PAINT[i][0], 0, 0.07f, 0, 1.1f, 0.1f, 1.9f));
            splats[i].add(Props.box(PAINT[i][1], 0.3f, 0.1f, -0.2f, 0.8f, 0.1f, 0.8f));
            // A painting on an easel, its front toward +z
            Bone canvas = canvases[i] = bone();
            canvas.add(Props.box("white_concrete", 0, 2.05f, 0, 3.0f, 2.9f, 0.18f));
            canvas.add(Props.box("stripped_oak_log", -1.6f, 1.8f, 0, 0.2f, 3.6f, 0.26f));
            canvas.add(Props.box("stripped_oak_log", 1.6f, 1.8f, 0, 0.2f, 3.6f, 0.26f));
            canvas.add(Props.box("oak_planks", 0, 0.55f, 0.16f, 3.4f, 0.2f, 0.34f));
            canvas.add(Props.box(PAINT[i][0], -0.5f, 2.4f, 0.11f, 1.1f, 0.9f, 0.04f));
            canvas.add(Props.box(PAINT[i][1], 0.55f, 1.8f, 0.12f, 1.0f, 1.0f, 0.04f));
            canvas.add(Props.box(PAINT[(i + 1) % 3][1], 0.2f, 2.6f, 0.13f, 0.5f, 0.5f, 0.04f));
            canvas.add(Props.box(PAINT[(i + 2) % 3][0], -0.6f, 1.4f, 0.13f, 0.6f, 0.4f, 0.04f));
        }
        brushTip = bone();
        brushTip.add(Props.box("stripped_oak_log", 0, 0.45f, 0, 0.18f, 0.9f, 0.18f));
        brushTip.add(Props.box("iron_block", 0, 1.0f, 0, 0.34f, 0.24f, 0.34f));
        brushTip.add(Props.box("red_wool", 0, 1.38f, 0, 0.44f, 0.56f, 0.44f));
        brushTip.add(Props.box("red_wool", 0, 1.76f, 0, 0.22f, 0.26f, 0.22f));
    }

    @Override
    protected Vector3f spot(Act act) {
        return switch (act.kind) {
            case "brush" -> beside(3.5f);
            case "job" -> super.spot(act);
            default -> beside(6);
        };
    }

    @Override
    protected void aimed(Act act) {
        if (!act.kind.equals("splat")) return;
        spots[0].set(act.aim);
        double a = stage.random.nextFloat() * Math.PI * 2;
        for (int i = 1; i < 3; i++) {
            double b = a + Math.PI * i + (stage.random.nextFloat() - 0.5f);
            spots[i].set(act.aim.x + sin(b) * 3.2f, 0, act.aim.z + cos(b) * 3.2f);
        }
    }

    /** Where the brush on its tail points, so far into the sweep. */
    private float brush(Act act, float u) {
        float turn = (float) Math.toRadians(90 + 360 * (Math.max(1.0f, Math.min(1.5f, u)) - 1.0f));
        return act.yaw + (float) Math.PI - turn;
    }

    @Override
    protected void hazards(Act act, int t, float u, List<Hit> hits) {
        Vector3f o = act.origin;
        switch (act.kind) {
            case "tongue" -> {
                if (during(act, t, 1.2f, 1.45f)) hits.add(strip(o, act.yaw, 0, 8.5f * size, 1.4f, 2.4f));
            }
            case "splat" -> {
                if (!during(act, t, 1.8f, 2.0f)) return;
                for (Vector3f spot : spots) hits.add(new Hit.Circle(spot.x, spot.z, 1.6f * size, 0, 2.4f));
            }
            case "brush" -> {
                if (u < 1.0f || u > 1.5f) return;
                hits.add(sweep(o, brush(act, u - speed / 20), brush(act, u), 1.0f, 5.2f * size, 0, 0.55f));
            }
            default -> {
            }
        }
    }

    @Override
    protected void attack(Act act, int t, float u, Frame f) {
        switch (act.kind) {
            case "tongue" -> {
                if (moment(act, t, 0.5f)) f.sound("entity.frog.ambient", pos.x, 2, pos.z, 3f, 0.6f);
                if (moment(act, t, 1.2f)) {
                    f.sound("entity.frog.tongue", pos.x, 2, pos.z, 3f, 0.6f);
                    Vector3f tip = ahead(act.origin, act.yaw, 8f);
                    f.particle("ITEM_SLIME", tip.x, 1.6f, tip.z, 14, 0.5f);
                }
            }
            case "splat" -> {
                if (moment(act, t, 1.0f)) f.sound("entity.llama.spit", pos.x, 2, pos.z, 3f, 0.6f);
                if (moment(act, t, 1.8f)) {
                    for (Vector3f spot : spots) {
                        f.sound("entity.slime.squish", spot.x, 0, spot.z, 2.5f, 0.8f);
                        f.particle("SPLASH", spot.x, 0.4f, spot.z, 30, 0.8f);
                    }
                }
            }
            case "brush" -> {
                if (moment(act, t, 1.0f)) f.sound("entity.player.attack.sweep", pos.x, 1, pos.z, 3f, 0.7f);
                if (u >= 1.0f && u <= 1.5f) {
                    Vector3f tip = ahead(act.origin, brush(act, u), 4.6f);
                    f.particle("SPLASH", tip.x, 0.4f, tip.z, 12, 0.4f);
                }
            }
            default -> {
            }
        }
    }

    // ---- the lesson: which painting? ----

    private Vector3f at(int i, float radius) {
        double a = base + Math.PI * 2 * i / 3 * 0.92;
        return new Vector3f(sin(a) * radius, 0, cos(a) * radius);
    }

    @Override
    protected void begin(Act act, Frame f) {
        found = 0;
        real = -1;
        burstAt = -1;
        drips.clear();
        nextDrip = now + Math.max(stage.warn(), 40) + 6;
        round();
    }

    /** Sinks into the floor and comes up behind a painting, a different one each time. */
    private void round() {
        int was = real;
        real = was < 0 ? stage.random.nextInt(3) : (was + 1 + stage.random.nextInt(2)) % 3;
        roundAt = now;
        stood.set(pos);
        turned = yaw;
        hidden.set(at(real, HIDE_AT));
    }

    @Override
    protected void work(Act act, int t, Frame f) {
        int k = t - roundAt;
        if (k == 1) {
            f.sound("entity.bat.takeoff", stood.x, 2, stood.z, 3f, 0.6f);
            f.particle("SPLASH", stood.x, 0.6f, stood.z, 40, 1.4f);
        }
        if (k < 10) {
            pos.set(stood);
            yaw = turned;
            height = -5 * k / 10f;
        } else {
            pos.set(hidden);
            yaw = heading(pos, new Vector3f());
            height = -5 * (1 - smooth((k - 10) / 12f));
        }
        if (k >= RISEN) {
            for (int i = 0; i < 3; i++) {
                Vector3f p = at(i, CANVAS_AT - 0.3f);
                f.target("canvas" + i, p.x, 1.8f, p.z, 0.9f);
            }
        }
        if (k % 30 == 24) f.sound("entity.frog.ambient", hidden.x, 2, hidden.z, 2f, 1.3f);
        int fall = Math.max(36, lead());
        if (t >= nextDrip && t + fall + 4 < failAt(act)) {
            drips.add(new float[]{t + fall, stage.target.pos.x, stage.target.pos.z});
            nextDrip = t + Math.round(52 / speed);
            replan();
        }
        for (float[] drip : drips) {
            if (t == (int) drip[0]) {
                f.sound("entity.slime.squish", drip[1], 0, drip[2], 2f, 1.2f);
                f.particle("SPLASH", drip[1], 0.3f, drip[2], 24, 0.8f);
            }
        }
        if (burstAt >= 0 && t == burstAt) {
            Vector3f p = at(bursting, CANVAS_AT);
            f.sound("entity.slime.death", p.x, 2, p.z, 3f, 0.7f);
            f.particle("SPLASH", p.x, 1.5f, p.z, 60, 2f);
        }
    }

    @Override
    protected void struck(String id, Actor by) {
        if (!id.startsWith("canvas") || now - roundAt < RISEN) return;
        int i = id.charAt(6) - '0';
        if (i == real) {
            found++;
            if (!done()) round();
        } else if (burstAt < 0 || now > burstAt + 10) {
            burstAt = now + Math.max(24, lead());
            bursting = i;
            replan();
        }
    }

    @Override
    protected boolean done() {
        return found >= Math.round(stage.option("finds"));
    }

    @Override
    protected void jobHazards(Act act, int t, List<Hit> hits) {
        for (float[] drip : drips) {
            if (t >= drip[0] && t < drip[0] + 3) hits.add(new Hit.Circle(drip[1], drip[2], 1.4f, 0, 2.4f));
        }
        if (burstAt >= 0 && t >= burstAt && t < burstAt + 3) {
            Vector3f p = at(bursting, CANVAS_AT);
            hits.add(new Hit.Circle(p.x, p.z, 3f, 0, 2.4f));
        }
    }

    @Override
    protected Coach jobCoach(Act act, int t, Actor me) {
        if (real < 0 || t - roundAt < 10) return Coach.NONE;
        Vector3f p = at(real, CANVAS_AT - 0.3f);
        return punch(me, p.x, p.z, "canvas" + real, "Punch the painting with the brush!");
    }

    // ---- what is shown ----

    @Override
    protected void footprint(Act act, int t, List<Hit> out) {
        float u = seconds(act, t);
        Vector3f o = act.origin;
        switch (act.kind) {
            case "tongue" -> {
                if (u < 1.45f) out.add(strip(o, act.yaw, 2.0f, 8.5f * size, 1.4f, 2.4f));
            }
            case "splat" -> {
                if (u >= 2.0f) return;
                for (Vector3f spot : spots) out.add(new Hit.Circle(spot.x, spot.z, 1.6f * size, 0, 2.4f));
            }
            case "brush" -> {
                if (u < 1.5f) {
                    out.add(new Hit.Sector(o.x, o.z, 1.0f, 5.2f * size, act.yaw - (float) (Math.PI / 2),
                            act.yaw + (float) (Math.PI / 2), 0, 0.55f));
                }
            }
            case "job" -> {
                for (float[] drip : drips) {
                    if (t < drip[0] + 3) out.add(new Hit.Circle(drip[1], drip[2], 1.4f, 0, 2.4f));
                }
                if (burstAt >= 0 && t < burstAt + 3) {
                    Vector3f p = at(bursting, CANVAS_AT);
                    out.add(new Hit.Circle(p.x, p.z, 3f, 0, 2.4f));
                }
            }
            default -> {
            }
        }
    }

    @Override
    protected void pose(Act act, int t, Frame f) {
        float u = act.set ? seconds(act, t) : -99;
        boolean splat = act.kind.equals("splat") && act.set;
        for (int i = 0; i < 3; i++) {
            if (splat && u >= 1.0f && u < 1.8f) {
                float k = (u - 1.0f) / 0.8f;
                Vector3f mouth = ahead(act.origin, act.yaw, 2.2f);
                f.bone(blobs[i]).at(lerp(mouth.x, spots[i].x, k), lerp(2.2f, 0.4f, k) + 3.5f * sin(Math.PI * k),
                        lerp(mouth.z, spots[i].z, k)).rotY(t * 0.4).rotX(t * 0.3);
            } else {
                f.bone(blobs[i]).hide();
            }
            if (splat && u >= 1.8f && u < 2.6f) f.bone(splats[i]).at(spots[i].x, 0, spots[i].z).rotY(i * 2.1);
            else f.bone(splats[i]).hide();
        }
        boolean lesson = act.kind.equals("job") && t >= act.go && t < failAt(act) && !finished(act);
        for (int i = 0; i < 3; i++) {
            if (!lesson) {
                f.bone(canvases[i]).hide();
                continue;
            }
            float rise = smooth((t - roundAt - 8) / 14f);
            Vector3f p = at(i, CANVAS_AT);
            f.bone(canvases[i]).at(p.x, -3.8f * (1 - rise), p.z).rotY(heading(p, new Vector3f()));
        }
        if (lesson && t - roundAt >= RISEN) {
            Vector3f p = at(real, CANVAS_AT + 0.2f);
            f.bone(brushTip).at(p.x, 3.3f, p.z).rotY(heading(p, new Vector3f())).rotZ(0.7 * sin(t * 0.45));
        } else {
            f.bone(brushTip).hide();
        }
    }
}
