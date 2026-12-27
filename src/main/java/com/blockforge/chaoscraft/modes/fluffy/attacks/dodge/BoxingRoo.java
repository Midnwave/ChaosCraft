package com.blockforge.chaoscraft.modes.fluffy.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/**
 * Auntie Boxhop. Right and left jabs at head height and an uppercut down the middle, two great bounds that
 * shake the floor, and a kick followed by a sweep of her tail. Her joeys have hopped out: carry them home.
 */
public class BoxingRoo extends PetBoss {
    private static final float SIDE = 0.8f, HALF = 0.94f, REACH = 6.5f;

    private Bone right, left, straight, home;
    private Bone[] landing, waves, joeys, gloves, fists;

    private Tasks.Carry[] carried;
    private final boolean[] safe = new boolean[2];
    private float nextGlove;
    /** Single punches during the job: the tick they land and the way they go. */
    private final List<float[]> thrown = new ArrayList<>();

    @Override
    public String model() {
        return "cc_fl_kangaroo";
    }

    @Override
    protected List<Move> moves() {
        return List.of(new Move("jab", 1.2f, 3.0f), new Move("leap", 1.2f, 3.4f), new Move("kick", 1.2f, 3.0f));
    }

    @Override
    protected float jobSeconds() {
        return 15;
    }

    @Override
    protected String task() {
        return "Her joeys hopped out! Carry both back to Auntie";
    }

    @Override
    protected String stepSound() {
        return "block.wool.step";
    }

    @Override
    protected void blocks() {
        right = wedgeBone("yellow_stained_glass", HALF, 0.6f, REACH);
        left = wedgeBone("yellow_stained_glass", HALF, 0.6f, REACH);
        straight = stripBone("red_stained_glass");
        landing = new Bone[]{discBone("orange_stained_glass"), discBone("orange_stained_glass")};
        waves = new Bone[]{ringBone("sandstone"), ringBone("sandstone"), ringBone("orange_wool")};
        home = ringBone("pink_wool");
        joeys = new Bone[2];
        for (int i = 0; i < 2; i++) {
            joeys[i] = prop();
            FluffyShapes.add(joeys[i], "brown_wool", 0, 0.45f, 0, 0.6f, 0.7f, 0.55f);
            FluffyShapes.add(joeys[i], "white_terracotta", 0, 0.4f, 0.26f, 0.4f, 0.5f, 0.1f);
            FluffyShapes.add(joeys[i], "brown_wool", 0, 1.0f, 0.08f, 0.54f, 0.46f, 0.5f);
            FluffyShapes.add(joeys[i], "white_terracotta", 0, 0.9f, 0.38f, 0.28f, 0.22f, 0.22f);
            for (int side = -1; side <= 1; side += 2) {
                FluffyShapes.add(joeys[i], "brown_wool", side * 0.18f, 1.4f, 0.04f, 0.16f, 0.46f, 0.12f);
                FluffyShapes.add(joeys[i], "black_concrete", side * 0.13f, 1.08f, 0.34f, 0.09f, 0.11f, 0.04f);
            }
        }
        gloves = new Bone[3];
        fists = new Bone[3];
        for (int i = 0; i < 3; i++) {
            gloves[i] = stripBone("red_stained_glass");
            fists[i] = prop();
            FluffyShapes.ball(fists[i], "red_wool", 0, 0, 0, 0.6f);
            FluffyShapes.add(fists[i], "white_wool", 0, 0, -0.6f, 0.6f, 0.6f, 0.3f);
        }
    }

    @Override
    protected void aim(Act act) {
        if (act.kind.equals("leap")) {
            Vector3f first = within(new Vector3f(act.aim), 9);
            act.v[0] = first.x;
            act.v[1] = first.z;
            act.v[2] = first.x;
            act.v[3] = first.z;
        }
    }

    private static Hit.Circle landing(float x, float z) {
        return new Hit.Circle(x, z, 2.2f, 0, 2.4f);
    }

    private static float spread(float u, float landed) {
        return 2.6f + 8 * (u - landed);
    }

    @Override
    protected void hazards(Act act, int t, float u, List<Hit> hits) {
        switch (act.kind) {
            case "jab" -> {
                if (during(act, t, 1.2f, 1.35f)) {
                    hits.add(wedge(act.origin, act.yaw - SIDE, HALF, 0.6f, REACH, 1.5f, 3));
                }
                if (during(act, t, 1.6f, 1.75f)) {
                    hits.add(wedge(act.origin, act.yaw + SIDE, HALF, 0.6f, REACH, 1.5f, 3));
                }
                if (during(act, t, 2.2f, 2.45f)) hits.add(lane(act.origin, act.yaw, 0.5f, 7, 2.2f, 2.4f));
            }
            case "leap" -> {
                if (during(act, t, 1.2f, 1.4f)) hits.add(landing(act.v[0], act.v[1]));
                if (u >= 1.2f && u < 1.9f) {
                    hits.add(new Hit.Ring(act.v[0], act.v[1], spread(u, 1.2f), 0.5f, 0, 0.55f));
                }
                if (act.v[4] == 0) return;
                if (during(act, t, 2.6f, 2.8f)) hits.add(landing(act.v[2], act.v[3]));
                if (u >= 2.6f && u < 3.3f) {
                    hits.add(new Hit.Ring(act.v[2], act.v[3], spread(u, 2.6f), 0.5f, 0, 0.55f));
                }
            }
            case "kick" -> {
                if (during(act, t, 1.2f, 1.4f)) hits.add(lane(act.origin, act.yaw, 0.5f, 7, 2.4f, 2.4f));
                if (u >= 2.2f && u < 2.9f) {
                    hits.add(new Hit.Ring(act.origin.x, act.origin.z, 1.2f + 10 * (u - 2.2f), 0.5f, 0, 0.55f));
                }
            }
            case "job" -> {
                for (float[] punch : thrown) {
                    if (t >= punch[0] && t < punch[0] + 4) hits.add(lane(new Vector3f(), punch[1], 2.4f, 12, 1.6f, 2.4f));
                }
            }
            default -> {}
        }
    }

    @Override
    protected void attack(Act act, int t, float u, Frame f) {
        switch (act.kind) {
            case "jab" -> {
                if (moment(act, t, 0.3f)) f.sound("entity.rabbit.ambient", pos.x, 3, pos.z, 4f, 0.6f);
                if (moment(act, t, 1.2f) || moment(act, t, 1.6f) || moment(act, t, 2.2f)) {
                    f.sound("entity.player.attack.strong", pos.x, 3, pos.z, 4f, 0.8f);
                    float side = moment(act, t, 1.2f) ? -SIDE : moment(act, t, 1.6f) ? SIDE : 0;
                    Vector3f at = ahead(act.origin, act.yaw + side, 3);
                    f.particle("POOF", at.x, 2.2f, at.z, 14, 1.2f);
                }
            }
            case "leap" -> {
                Vector3f first = new Vector3f(act.v[0], 0, act.v[1]), second = new Vector3f(act.v[2], 0, act.v[3]);
                if (moment(act, t, 1.5f)) {
                    Vector3f at = within(new Vector3f(stage.target.pos.x, 0, stage.target.pos.z), 9);
                    act.v[2] = at.x;
                    act.v[3] = at.z;
                    act.v[4] = 1;
                    replan();
                    f.sound("entity.rabbit.jump", pos.x, 1, pos.z, 4f, 0.5f);
                }
                if (u < 1.2f) hop(act.origin, first, (u - 0.6f) / 0.6f);
                else if (u < 2.0f) hop(first, first, 1);
                else hop(first, second, (u - 2.0f) / 0.6f);
                if (u >= 2.0f) face(second, 30);
                if (moment(act, t, 0.6f) || moment(act, t, 2.0f)) {
                    f.sound("entity.rabbit.jump", pos.x, 1, pos.z, 4f, 0.7f);
                }
                if (moment(act, t, 1.2f) || moment(act, t, 2.6f)) {
                    f.sound("entity.hoglin.step", pos.x, 0, pos.z, 4f, 0.5f);
                    f.sound("entity.generic.explode", pos.x, 0, pos.z, 1f, 1.8f);
                    f.particle("LARGE_SMOKE", pos.x, 0.3f, pos.z, 24, 1.8f);
                }
            }
            case "kick" -> {
                if (moment(act, t, 0.3f)) f.sound("entity.rabbit.ambient", pos.x, 3, pos.z, 4f, 0.5f);
                if (moment(act, t, 1.2f)) {
                    Vector3f at = ahead(act.origin, act.yaw, 3);
                    f.sound("entity.player.attack.knockback", at.x, 1, at.z, 4f, 0.6f);
                    f.particle("EXPLOSION", at.x, 1, at.z, 1, 0);
                }
                if (moment(act, t, 2.2f)) f.sound("entity.player.attack.sweep", pos.x, 0, pos.z, 4f, 0.6f);
            }
            default -> {}
        }
    }

    private void hop(Vector3f from, Vector3f to, float along) {
        float k = clamp01(along);
        pos.set(lerp(from.x, to.x, k), 0, lerp(from.z, to.z, k));
        height = from == to ? 0 : 3 * sin(PI * k);
    }

    @Override
    protected void begin(Act act, Frame f) {
        Vector3f[] spots = around(2, 8);
        carried = new Tasks.Carry[2];
        for (int i = 0; i < 2; i++) {
            carried[i] = new Tasks.Carry(spots[i].x, spots[i].z, 0, 0);
            safe[i] = false;
            f.particle("HEART", spots[i].x, 2, spots[i].z, 4, 0.4f);
        }
        nextGlove = 2.0f;
        thrown.clear();
    }

    @Override
    protected void work(Act act, int t, Frame f) {
        float u = seconds(act, t);
        for (int i = 0; i < 2; i++) {
            boolean had = carried[i].held();
            carried[i].update(stage.actors);
            if (!had && carried[i].held()) f.sound("entity.rabbit.ambient", carried[i].x(), 1, carried[i].z(), 3f, 1.6f);
            if (!safe[i] && carried[i].delivered()) {
                safe[i] = true;
                for (Actor actor : stage.actors) {
                    if (actor.distanceXZ(0, 0) <= 1.9f) {
                        stage.release(actor);
                        break;
                    }
                }
                f.sound("entity.player.levelup", 0, 2, 0, 3f, 1.6f);
                f.particle("HEART", 0, 3, 0, 12, 1);
            }
        }
        if (u >= nextGlove) {
            thrown.add(new float[]{t + ticks(1.4f),
                    heading(new Vector3f(), new Vector3f(stage.target.pos.x, 0, stage.target.pos.z))});
            nextGlove += 2.1f;
            replan();
        }
        for (float[] punch : thrown) {
            if (t == (int) punch[0]) f.sound("entity.player.attack.strong", 0, 2, 0, 4f, 0.7f);
        }
    }

    @Override
    protected boolean done() {
        return safe[0] && safe[1];
    }

    @Override
    protected Coach jobCoach(Act act, int t, Actor me) {
        for (Tasks.Carry joey : carried) {
            if (!joey.delivered()) return joey.coach(me, "Grab the joey!", "Take it to Auntie!");
        }
        return Coach.NONE;
    }

    @Override
    protected void pose(Act act, int t, Frame f) {
        float u = seconds(act, t);
        if (!act.set || t < act.commit) return;
        switch (act.kind) {
            case "jab" -> {
                if (u < 1.35f) fan(f, right, act.origin, act.yaw - SIDE);
                if (u >= 1.35f && u < 1.75f) fan(f, left, act.origin, act.yaw + SIDE);
                if (u < 2.45f) strip(f, straight, act.origin, act.yaw, 0.5f, 7, u < 1.75f ? 0.3f : 2.2f);
            }
            case "leap" -> {
                if (u < 1.4f) disc(f, landing[0], act.v[0], act.v[1], 2.2f);
                if (act.v[4] != 0 && u < 2.8f) disc(f, landing[1], act.v[2], act.v[3], 2.2f);
                if (u >= 1.2f && u < 1.9f) ring(f, waves[0], act.v[0], act.v[1], spread(u, 1.2f));
                if (u >= 2.6f && u < 3.3f) ring(f, waves[1], act.v[2], act.v[3], spread(u, 2.6f));
            }
            case "kick" -> {
                if (u < 1.4f) strip(f, straight, act.origin, act.yaw, 0.5f, 7, 2.4f);
                if (u >= 1.4f && u < 2.9f) {
                    ring(f, waves[2], act.origin.x, act.origin.z, u < 2.2f ? 1.2f : 1.2f + 10 * (u - 2.2f));
                }
            }
            case "job" -> poseJoeys(act, t, f);
            default -> {}
        }
    }

    private void poseJoeys(Act act, int t, Frame f) {
        if (t < act.go || carried == null || t >= failAt(act)) return;
        for (int i = 0; i < 2; i++) {
            Tasks.Carry joey = carried[i];
            if (joey.delivered()) continue;
            float y = joey.held() ? 2.2f : Math.abs(sin(t * 0.2f + i)) * 0.3f;
            put(f, joeys[i]).at(joey.x(), y, joey.z()).rotY(Math.atan2(-joey.x(), -joey.z()));
        }
        if (finished(act)) return;
        ring(f, home, 0, 0, 1.8f);
        for (int i = thrown.size() - 1, n = 0; i >= 0 && n < gloves.length; i--) {
            float[] punch = thrown.get(i);
            if (t >= punch[0] + 4) continue;
            strip(f, gloves[n], new Vector3f(), punch[1], 2.4f, 12, t >= punch[0] ? 1.6f : 0.35f);
            if (t >= punch[0]) {
                Vector3f head = ahead(new Vector3f(), punch[1], 4 + (t - punch[0]) * 2.5f);
                put(f, fists[n]).at(head.x, 1.4f, head.z).rotY(punch[1]);
            }
            n++;
        }
    }
}
