package com.blockforge.chaoscraft.modes.tutorial.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;
import org.joml.Vector3f;

import java.util.List;

/**
 * Scribbles, the class porcupine, whose quills are pencils. It tosses them in the air (step out of the
 * circles), shakes ankle-high rings off its feet (jump) and swings its great pencil tail round at head
 * height (sneak). Its lesson: it fires a pencil at you, so get a party balloon in the way and it pops.
 * Times match the cc_tu_pencil_porcupine model's animations.
 */
public class ScribblesPorcupine extends ClassBoss {
    private static final float BALLOON_AT = 4.5f, BEHIND = 6.9f;
    private static final String[] COLOURS = {"red_wool", "yellow_wool", "lime_wool", "light_blue_wool"};

    private final Vector3f[] spots = new Vector3f[5];
    private final Bone[] falling = new Bone[5];
    private final Bone[] balloons = new Bone[4];
    private final float[][] places = new float[4][2];
    private final boolean[] popped = new boolean[4];
    private Bone[] first, second;
    private Bone shot;

    // The pencil being aimed or flying
    private final Vector3f from = new Vector3f();
    private float way, length;
    private int lockAt = -1, goAt, endAt, nextLock, pops, hitBalloon;

    @Override
    public String model() {
        return "cc_tu_pencil_porcupine";
    }

    @Override
    protected float modelScale() {
        return 1.15f;
    }

    @Override
    protected List<Move> moves() {
        return List.of(new Move("scatter", 1.8f, 2.6f), new Move("shake", 1.2f, 3.0f), new Move("swipe", 1.2f, 2.4f));
    }

    @Override
    protected float jobSeconds() {
        // Each balloon takes a walk round to it and a shot
        return 4 + 4 * stage.option("pops");
    }

    @Override
    protected String task() {
        return "Stand with a balloon between you and Scribbles, so its pencil pops it!";
    }

    @Override
    protected void blocks() {
        for (int i = 0; i < spots.length; i++) {
            spots[i] = new Vector3f();
            falling[i] = pencil();
        }
        shot = pencil();
        for (int i = 0; i < balloons.length; i++) {
            double a = Math.PI / 4 + Math.PI / 2 * i;
            places[i][0] = sin(a) * BALLOON_AT;
            places[i][1] = cos(a) * BALLOON_AT;
            Bone balloon = balloons[i] = bone();
            balloon.add(Props.box(COLOURS[i], 0, 1.9f, 0, 1.0f, 1.2f, 1.0f));
            balloon.add(Props.box(COLOURS[i], 0, 1.9f, 0, 1.22f, 0.8f, 0.8f));
            balloon.add(Props.box(COLOURS[i], 0, 1.9f, 0, 0.8f, 0.8f, 1.22f));
            balloon.add(Props.box("white_wool", 0.2f, 2.2f, 0.52f, 0.18f, 0.26f, 0.1f));
            balloon.add(Props.box(COLOURS[i], 0, 1.22f, 0, 0.2f, 0.18f, 0.2f));
            balloon.add(Props.box("iron_chain", 0, 0.66f, 0, 0.3f, 0.96f, 0.3f));
            balloon.add(Props.box("bookshelf", 0, 0.12f, 0, 0.6f, 0.24f, 0.6f));
        }
        first = waveBones("yellow_concrete");
        second = waveBones("yellow_concrete");
    }

    /** A pencil standing on its point at the bone's origin. */
    private Bone pencil() {
        Bone bone = bone();
        bone.add(Props.box("black_concrete", 0, 0.08f, 0, 0.1f, 0.16f, 0.1f));
        bone.add(Props.box("stripped_oak_log", 0, 0.28f, 0, 0.24f, 0.26f, 0.24f));
        bone.add(Props.box("yellow_concrete", 0, 1.02f, 0, 0.36f, 1.24f, 0.36f));
        bone.add(Props.box("iron_block", 0, 1.72f, 0, 0.4f, 0.18f, 0.4f));
        bone.add(Props.box("pink_concrete", 0, 1.95f, 0, 0.38f, 0.3f, 0.38f));
        return bone;
    }

    @Override
    protected Vector3f spot(Act act) {
        return switch (act.kind) {
            case "swipe" -> beside(3);
            case "shake" -> beside(4);
            case "job" -> super.spot(act);
            default -> beside(5.5f);
        };
    }

    @Override
    protected void aimed(Act act) {
        if (!act.kind.equals("scatter")) return;
        spots[0].set(act.aim);
        double turned = stage.random.nextFloat() * Math.PI * 2;
        for (int i = 1; i < spots.length; i++) {
            double a = turned + Math.PI * 2 * i / (spots.length - 1);
            float r = 2.8f + stage.random.nextFloat() * 1.6f;
            spots[i].set(act.aim.x + sin(a) * r, 0, act.aim.z + cos(a) * r);
        }
    }

    /** Where the great pencil tail points, so far into the swipe. */
    private float tail(Act act, float u) {
        return act.yaw + (float) Math.PI - clamp01((u - 1.2f) / 0.6f) * (float) (Math.PI * 2);
    }

    @Override
    protected void hazards(Act act, int t, float u, List<Hit> hits) {
        Vector3f o = act.origin;
        switch (act.kind) {
            case "scatter" -> {
                if (!during(act, t, 1.8f, 2.0f)) return;
                for (Vector3f spot : spots) hits.add(new Hit.Circle(spot.x, spot.z, 1.2f * size, 0, 2.4f));
            }
            case "shake" -> {
                wave(hits, o.x, o.z, u, 1.2f, 2.2f, 1.5f);
                wave(hits, o.x, o.z, u, 2.0f, 3.0f, 1.5f);
            }
            case "swipe" -> {
                if (u < 1.2f || u > 1.8f) return;
                hits.add(sweep(o, tail(act, u - speed / 20), tail(act, u), 1.0f, 3.9f * size, 1.55f, 2.4f));
            }
            default -> {
            }
        }
    }

    @Override
    protected void attack(Act act, int t, float u, Frame f) {
        switch (act.kind) {
            case "scatter" -> {
                if (moment(act, t, 0.2f)) f.sound("entity.villager.work_cartographer", pos.x, 2, pos.z, 3f, 1.2f);
                if (moment(act, t, 1.3f)) {
                    f.sound("entity.arrow.shoot", pos.x, 3, pos.z, 3f, 0.7f);
                    f.particle("CRIT", pos.x, 3, pos.z, 30, 1.2f);
                }
                if (moment(act, t, 1.8f)) {
                    for (Vector3f spot : spots) {
                        f.sound("block.wood.place", spot.x, 0, spot.z, 2f, 0.8f);
                        f.particle("CRIT", spot.x, 0.3f, spot.z, 10, 0.5f);
                    }
                }
            }
            case "shake" -> {
                if (moment(act, t, 1.2f) || moment(act, t, 2.0f)) {
                    f.sound("block.wood.fall", pos.x, 0, pos.z, 3f, 0.6f);
                    f.particle("CLOUD", pos.x, 0.2f, pos.z, 16, 1.4f);
                }
            }
            case "swipe" -> {
                if (moment(act, t, 1.2f)) f.sound("entity.player.attack.sweep", pos.x, 2, pos.z, 3f, 0.6f);
                if (u >= 1.2f && u <= 1.8f) {
                    Vector3f tip = ahead(act.origin, tail(act, u), 3.2f);
                    f.particle("SWEEP_ATTACK", tip.x, 1.9f, tip.z, 1, 0.2f);
                }
            }
            default -> {
            }
        }
    }

    // ---- the lesson: pop the balloons ----

    @Override
    protected void begin(Act act, Frame f) {
        pops = 0;
        lockAt = -1;
        nextLock = now + Math.round(30 / speed);
        for (int i = 0; i < popped.length; i++) {
            popped[i] = false;
            f.particle("CLOUD", places[i][0], 0.4f, places[i][1], 10, 0.6f);
            f.sound("entity.item.pickup", places[i][0], 1, places[i][1], 1.5f, 0.6f + i * 0.2f);
        }
    }

    @Override
    protected void work(Act act, int t, Frame f) {
        int warning = Math.max(lead(), ticks(1.2f) + 6);
        if (lockAt < 0 && t >= nextLock && t + warning + 12 < failAt(act)) lock(t, warning);
        if (lockAt < 0) return;
        yaw = way;
        if (t == goAt - ticks(1.2f)) animate("aim", t);
        if (t == goAt) {
            animate("fire", t);
            f.sound("entity.arrow.shoot", pos.x, 2, pos.z, 3f, 0.5f);
        }
        if (t < goAt) {
            if (t % 4 == 0) {
                for (float d = 2; d < length; d += 1.5f) {
                    Vector3f mark = ahead(from, way, d);
                    f.dust(0xFFC020, mark.x, 0.2f, mark.z, 1, 0.1f, 1.1f);
                }
            }
            return;
        }
        if (t < endAt) return;
        if (hitBalloon >= 0 && !popped[hitBalloon]) {
            popped[hitBalloon] = true;
            pops++;
            float x = places[hitBalloon][0], z = places[hitBalloon][1];
            f.sound("entity.firework_rocket.blast", x, 2, z, 3f, 1.4f);
            f.particle("FIREWORK", x, 1.9f, z, 30, 0.6f);
        }
        // After a pop, time enough to get round behind the next balloon
        nextLock = t + (hitBalloon >= 0 ? 44 : 14);
        lockAt = -1;
        animate(null, 0);
    }

    /** Aims a pencil at where you are and works out whether a balloon is in the way. */
    private void lock(int t, int warning) {
        lockAt = t;
        goAt = t + warning;
        from.set(pos);
        way = heading(from, stage.target.pos);
        length = YARD;
        hitBalloon = -1;
        float dx = sin(way), dz = cos(way);
        for (int i = 0; i < places.length; i++) {
            if (popped[i]) continue;
            float along = (places[i][0] - from.x) * dx + (places[i][1] - from.z) * dz;
            float off = Math.abs((places[i][0] - from.x) * dz - (places[i][1] - from.z) * dx);
            if (along > 1f && off < 1.0f && along - 0.2f < length) {
                length = along - 0.2f;
                hitBalloon = i;
            }
        }
        endAt = goAt + Math.max(6, Math.round(length / (0.9f * speed)));
        replan();
    }

    @Override
    protected boolean done() {
        return pops >= Math.round(stage.option("pops"));
    }

    @Override
    protected void jobHazards(Act act, int t, List<Hit> hits) {
        if (lockAt < 0 || t < goAt || t > endAt) return;
        float run = endAt - goAt;
        float before = length * clamp01((t - 1 - goAt) / run), after = length * clamp01((t - goAt) / run);
        hits.add(strip(from, way, before, after, 1.2f, 2.4f));
    }

    @Override
    protected Coach jobCoach(Act act, int t, Actor me) {
        int best = -1;
        float near = 0;
        for (int i = 0; i < places.length; i++) {
            if (popped[i]) continue;
            float x = places[i][0] * BEHIND / BALLOON_AT, z = places[i][1] * BEHIND / BALLOON_AT;
            float d = me.distanceXZ(x, z);
            if (lockAt >= 0 && hitBalloon == i) d = -1;
            if (best < 0 || d < near) {
                best = i;
                near = d;
            }
        }
        if (best < 0) return Coach.NONE;
        return Coach.run(places[best][0] * BEHIND / BALLOON_AT, places[best][1] * BEHIND / BALLOON_AT,
                "Get behind a balloon!");
    }

    // ---- what is shown ----

    @Override
    protected void footprint(Act act, int t, List<Hit> out) {
        float u = seconds(act, t);
        switch (act.kind) {
            case "scatter" -> {
                if (u >= 2.0f) return;
                for (Vector3f spot : spots) out.add(new Hit.Circle(spot.x, spot.z, 1.2f * size, 0, 2.4f));
            }
            case "shake" -> {
                if (u < 1.2f) out.add(new Hit.Circle(act.origin.x, act.origin.z, 1.5f, 0, 0.55f));
            }
            case "swipe" -> {
                if (u < 1.8f) out.add(new Hit.Circle(act.origin.x, act.origin.z, 3.9f * size, 1.55f, 2.4f));
            }
            case "job" -> {
                if (lockAt >= 0 && t <= endAt) out.add(strip(from, way, 1.5f, length, 1.2f, 2.4f));
            }
            default -> {
            }
        }
    }

    @Override
    protected void pose(Act act, int t, Frame f) {
        float u = act.set ? seconds(act, t) : -99;
        boolean scatter = act.kind.equals("scatter") && u >= 1.3f && u <= 2.5f;
        for (int i = 0; i < falling.length; i++) {
            if (!scatter) {
                f.bone(falling[i]).hide();
                continue;
            }
            float drop = clamp01((u - 1.3f) / 0.5f);
            f.bone(falling[i]).at(spots[i].x, 9 * (1 - drop * drop), spots[i].z).rotZ(0.12 * (i - 2)).scale(1.2f);
        }
        if (act.kind.equals("shake") && act.set) {
            waveBlocks(f, first, act.origin.x, act.origin.z, u, 1.2f, 2.2f, 1.5f);
            waveBlocks(f, second, act.origin.x, act.origin.z, u, 2.0f, 3.0f, 1.5f);
        } else {
            waveBlocks(f, first, 0, 0, -99, 0, 0, 0);
            waveBlocks(f, second, 0, 0, -99, 0, 0, 0);
        }
        boolean lesson = act.kind.equals("job") && t >= act.go && !finished(act) && t < failAt(act);
        for (int i = 0; i < balloons.length; i++) {
            if (!lesson || popped[i]) f.bone(balloons[i]).hide();
            else {
                float rise = smooth((t - act.go) / 16f);
                f.bone(balloons[i]).at(places[i][0], -3 * (1 - rise) + 0.08f * sin(t * 0.14 + i), places[i][1]);
            }
        }
        if (lesson && lockAt >= 0 && t >= goAt && t <= endAt) {
            Vector3f at = ahead(from, way, length * clamp01((t - goAt) / (float) (endAt - goAt)));
            // Lying flat, point first
            f.bone(shot).at(at.x, 1.3f, at.z).rotY(way).rotX(-Math.PI / 2).scale(1.3f);
        } else {
            f.bone(shot).hide();
        }
    }
}
