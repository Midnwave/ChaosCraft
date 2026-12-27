package com.blockforge.chaoscraft.modes.fluffy.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;
import org.joml.Vector3f;

import java.util.List;

/**
 * Baroness Nibbles. Rolls across the yard and back, spits seeds you have to keep moving from and squeaks
 * so shrill you have to get behind a seed sack. Lure her over the giant seeds and she gets the hiccups.
 */
public class WheelHamster extends PetBoss {
    private static final float[] SPITS = {1.2f, 1.8f, 2.4f};
    private static final float FLIGHT = 0.3f;
    /** How far in front of her the squeak comes from, and how high. */
    private static final float MOUTH = 1.6f, EYE = 1.8f;

    private Bone[] tracks, marks, spat, sacks, giants;
    private Bone reach;

    private Vector3f[] seeds;
    private final boolean[] eaten = new boolean[3];
    /** The tick she stops choking and rolls on. */
    private int rolls;
    private boolean choking;

    @Override
    public String model() {
        return "cc_fl_hamster";
    }

    @Override
    protected List<Move> moves() {
        return List.of(new Move("roll", 1.2f, 4.0f), new Move("seeds", 1.2f, 3.0f), new Move("squeak", 1.4f, 3.0f));
    }

    @Override
    protected float jobSeconds() {
        return 16;
    }

    @Override
    protected String task() {
        return "Lure her over all three giant seeds!";
    }

    @Override
    protected String stepSound() {
        return "block.wood.step";
    }

    @Override
    public boolean givesCover(Bone bone) {
        if (sacks == null) return false;
        for (Bone sack : sacks) {
            if (bone == sack) return true;
        }
        return false;
    }

    @Override
    protected void blocks() {
        tracks = new Bone[]{stripBone("orange_stained_glass"), stripBone("yellow_stained_glass")};
        marks = new Bone[3];
        spat = new Bone[3];
        sacks = new Bone[3];
        giants = new Bone[3];
        for (int i = 0; i < 3; i++) {
            marks[i] = discBone("brown_stained_glass");
            spat[i] = prop();
            FluffyShapes.ball(spat[i], "stripped_oak_wood", 0, 0, 0, 0.35f);
            sacks[i] = prop();
            FluffyShapes.add(sacks[i], "brown_wool", 0, 0.9f, 0, 1.4f, 1.8f, 1.4f);
            FluffyShapes.add(sacks[i], "hay_block", 0, 1.9f, 0, 0.7f, 0.25f, 0.7f);
            FluffyShapes.add(sacks[i], "brown_wool", 0, 2.15f, 0, 0.9f, 0.3f, 0.9f);
            giants[i] = prop();
            FluffyShapes.ball(giants[i], "stripped_oak_wood", 0, 0.6f, 0, 0.6f);
            FluffyShapes.add(giants[i], "bone_block", 0, 1.15f, 0, 0.35f, 0.4f, 0.35f);
            FluffyShapes.add(giants[i], "bone_block", 0, 0.6f, 0, 0.28f, 0.9f, 1.3f);
        }
        reach = ringBone("red_stained_glass");
    }

    /** Where a straight roll along a heading reaches the edge. */
    private static Vector3f edge(Vector3f from, float heading, float radius) {
        float dx = sin(heading), dz = cos(heading);
        float along = from.x * dx + from.z * dz;
        float far = -along + (float) Math.sqrt(Math.max(0, along * along - from.x * from.x - from.z * from.z
                + radius * radius));
        return ahead(from, heading, far);
    }

    @Override
    protected void aim(Act act) {
        switch (act.kind) {
            case "roll" -> {
                Vector3f first = edge(act.origin, act.yaw, 10.2f);
                double a = Math.atan2(first.x, first.z) + (stage.random.nextBoolean() ? 2.4 : -2.4);
                act.v[0] = first.x;
                act.v[1] = first.z;
                act.v[2] = sin(a) * 10.2f;
                act.v[3] = cos(a) * 10.2f;
            }
            case "seeds" -> {
                float[] off = {0, 2.4f, -2.4f};
                for (int i = 0; i < 3; i++) {
                    Vector3f at = within(local(act.aim, act.yaw, off[i], 0), YARD - 1);
                    act.v[i * 2] = at.x;
                    act.v[i * 2 + 1] = at.z;
                }
                clearOfSeeds(act);
            }
            case "squeak" -> {
                // None of the sacks stands between her and you: you have to go to one
                float[] turns = {0.8f, -0.8f, stage.random.nextBoolean() ? 1.8f : -1.8f};
                for (int i = 0; i < 3; i++) {
                    Vector3f at = within(ahead(act.origin, act.yaw + turns[i], 3.8f), 9.5f);
                    act.v[i * 2] = at.x;
                    act.v[i * 2 + 1] = at.z;
                }
            }
            default -> {}
        }
    }

    private static Vector3f spot(Act act, int i) {
        return new Vector3f(act.v[i * 2], 0, act.v[i * 2 + 1]);
    }

    private Vector3f rolling(Act act, float u) {
        Vector3f first = spot(act, 0), second = spot(act, 1);
        if (u < 2.2f) {
            float k = clamp01(u - 1.2f);
            return new Vector3f(lerp(act.origin.x, first.x, k), 0, lerp(act.origin.z, first.z, k));
        }
        float k = clamp01(u - 2.2f);
        return new Vector3f(lerp(first.x, second.x, k), 0, lerp(first.z, second.z, k));
    }

    @Override
    protected void hazards(Act act, int t, float u, List<Hit> hits) {
        switch (act.kind) {
            case "roll" -> {
                if (during(act, t, 1.2f, 3.2f)) {
                    Vector3f a = rolling(act, u - speed / 20), b = rolling(act, u);
                    hits.add(new Hit.Lane(a.x, a.z, b.x, b.z, 2.6f, 0, 2.4f));
                }
            }
            case "seeds" -> {
                if (during(act, t, 1.2f, 2.7f)) hits.add(new Hit.Idle(act.origin.x, act.origin.z, 20));
                for (int i = 0; i < 3; i++) {
                    float lands = SPITS[i] + FLIGHT;
                    if (during(act, t, lands, lands + 0.15f)) hits.add(circle(spot(act, i), 1.2f));
                }
            }
            case "squeak" -> {
                if (during(act, t, 1.4f, 2.2f)) {
                    Vector3f eye = ahead(act.origin, act.yaw, MOUTH);
                    eye.y = EYE;
                    hits.add(new Hit.Gaze(eye, act.origin.x, act.origin.z, 20));
                }
            }
            case "job" -> hits.add(circle(pos, 1.8f));
            default -> {}
        }
    }

    @Override
    protected void attack(Act act, int t, float u, Frame f) {
        switch (act.kind) {
            case "roll" -> {
                Vector3f at = rolling(act, u);
                pos.set(at.x, 0, at.z);
                if (u >= 1.2f) {
                    yaw = u < 2.2f ? heading(act.origin, spot(act, 0)) : heading(spot(act, 0), spot(act, 1));
                }
                if (moment(act, t, 0.2f)) f.sound("entity.rabbit.ambient", pos.x, 2, pos.z, 4f, 1.4f);
                if (moment(act, t, 1.2f) || moment(act, t, 2.2f)) {
                    f.sound("entity.armadillo.roll", pos.x, 1, pos.z, 4f, 0.6f);
                }
                if (u >= 0.3f && u < 3.2f && t % 2 == 0) f.particle("POOF", pos.x, 0.3f, pos.z, 6, 0.8f);
            }
            case "seeds" -> {
                if (moment(act, t, 0.2f)) {
                    f.notice("Keep moving!", 0xFFD060);
                    f.sound("entity.generic.eat", pos.x, 2, pos.z, 4f, 1.6f);
                }
                for (int i = 0; i < 3; i++) {
                    if (moment(act, t, SPITS[i])) f.sound("entity.llama.spit", pos.x, 2, pos.z, 4f, 1.4f);
                    if (moment(act, t, SPITS[i] + FLIGHT)) {
                        Vector3f at = spot(act, i);
                        f.sound("block.wood.step", at.x, 0, at.z, 3f, 0.6f);
                        f.particle("POOF", at.x, 0.3f, at.z, 10, 0.8f);
                    }
                }
            }
            case "squeak" -> {
                if (moment(act, t, 0.2f)) {
                    f.notice("Hide behind a seed sack!", 0xFFD060);
                    f.sound("entity.rabbit.ambient", pos.x, 2, pos.z, 4f, 1.8f);
                }
                if (moment(act, t, 1.4f)) f.sound("entity.bat.ambient", pos.x, 2, pos.z, 4f, 0.6f);
                if (during(act, t, 1.4f, 2.2f) && t % 3 == 0) {
                    float out = 2 + 9 * (u - 1.4f);
                    for (int i = -3; i <= 3; i++) {
                        Vector3f at = ahead(act.origin, act.yaw + i * 0.3f, out);
                        f.particle("NOTE", at.x, 1.8f, at.z, 1, 0.2f);
                    }
                }
            }
            default -> {}
        }
    }

    @Override
    protected void begin(Act act, Frame f) {
        seeds = around(3, 5);
        for (int i = 0; i < 3; i++) {
            eaten[i] = false;
            f.particle("WAX_ON", seeds[i].x, 1, seeds[i].z, 12, 0.6f);
        }
        rolls = act.go + stage.warn();
        choking = false;
        animate("walk", act.go);
    }

    @Override
    protected void work(Act act, int t, Frame f) {
        if (t < rolls) return;
        if (choking) {
            choking = false;
            animate("walk", t);
        }
        Vector3f target = new Vector3f(stage.target.pos.x, 0, stage.target.pos.z);
        float away = flat(pos, target);
        if (away > 0.3f) {
            float step = Math.min(away, 0.15f * Math.max(0.8f, Math.min(1.2f, speed)));
            yaw = heading(pos, target);
            pos.x += sin(yaw) * step;
            pos.z += cos(yaw) * step;
        }
        if (t % 6 == 0) f.sound("block.wood.step", pos.x, 0, pos.z, 2f, 0.7f);
        for (int i = 0; i < 3; i++) {
            if (eaten[i] || flat(pos, seeds[i]) > 1.8f) continue;
            eaten[i] = true;
            choking = true;
            rolls = t + ticks(0.9f);
            animate("hiccup", t);
            Actor nearest = null;
            for (Actor actor : stage.actors) {
                if (nearest == null || actor.distanceXZ(pos.x, pos.z) < nearest.distanceXZ(pos.x, pos.z)) {
                    nearest = actor;
                }
            }
            if (nearest != null) stage.release(nearest);
            f.notice("Hic!", 0x60FF80);
            f.sound("entity.generic.eat", pos.x, 2, pos.z, 4f, 0.8f);
            f.sound("entity.rabbit.hurt", pos.x, 2, pos.z, 4f, 1.8f);
            f.particle("CRIT", pos.x, 2.5f, pos.z, 16, 1);
            break;
        }
        replan();
    }

    @Override
    protected boolean done() {
        return eaten[0] && eaten[1] && eaten[2];
    }

    @Override
    protected Coach jobCoach(Act act, int t, Actor me) {
        int best = -1;
        for (int i = 0; i < 3; i++) {
            if (!eaten[i] && (best < 0 || flat(pos, seeds[i]) < flat(pos, seeds[best]))) best = i;
        }
        if (best < 0) return Coach.NONE;
        // Stand on the far side of a seed from her, so she has to roll over it to reach you
        float past = flat(pos, seeds[best]) < 0.1f ? 0 : heading(pos, seeds[best]);
        Vector3f at = within(ahead(seeds[best], past, 3), 10.5f);
        return around(me, at, "Stand past a seed so she rolls over it!");
    }

    /** Heads for a spot, going wide round her rather than through her: she comes to meet you. */
    private Coach around(Actor me, Vector3f to, String tip) {
        Vector3f here = new Vector3f(me.pos.x, 0, me.pos.z);
        float dx = to.x - here.x, dz = to.z - here.z, length = dx * dx + dz * dz;
        float k = length < 0.01f ? 0 : clamp01(((pos.x - here.x) * dx + (pos.z - here.z) * dz) / length);
        float out = heading(pos, here);
        Vector3f way = to;
        if (flat(here, pos) < 3.4f) {
            // Too close: give ground, still working round toward the spot
            float turn = Math.max(-0.8f, Math.min(0.8f, wrap(heading(here, to) - out)));
            way = ahead(here, out + turn, 3);
            if (Math.hypot(way.x, way.z) > 10.8) way = ahead(here, out + (turn < 0 ? 1.4f : -1.4f), 3);
        } else if (Math.hypot(here.x + dx * k - pos.x, here.z + dz * k - pos.z) < 3.4) {
            float turn = Math.max(-0.8f, Math.min(0.8f, wrap(heading(pos, to) - out)));
            way = ahead(pos, out + turn, 4.4f);
            if (Math.hypot(way.x, way.z) > 10.8) way = ahead(pos, out - turn, 4.4f);
        }
        return Coach.run(way.x, way.z, tip);
    }

    @Override
    protected boolean meet(Hit hit) {
        // The coach keeps clear of her itself: she moves, so her circle of this tick says too little
        return hit instanceof Hit.Circle circle && circle.radius() == 1.8f;
    }

    /** Two spots clear of all three seeds to step between, kept in v[6] to v[9]. */
    private void clearOfSeeds(Act act) {
        float best = -1;
        for (int i = 0; i < 4; i++) {
            Vector3f at = local(act.aim, act.yaw, i < 2 ? 1.2f : -1.2f, i % 2 == 0 ? 3 : -3);
            if (Math.hypot(at.x, at.z) > 10.8) continue;
            float least = Math.min(flat(at, spot(act, 0)), Math.min(flat(at, spot(act, 1)), flat(at, spot(act, 2))));
            if (least > best) {
                best = least;
                act.v[6] = at.x;
                act.v[7] = at.z;
            }
        }
        Vector3f first = spot(act, 3);
        Vector3f a = local(first, act.yaw, 1.6f, 0), b = local(first, act.yaw, -1.6f, 0);
        Vector3f other = a.lengthSquared() < b.lengthSquared() ? a : b;
        act.v[8] = other.x;
        act.v[9] = other.z;
    }

    @Override
    protected Coach moveCoach(Act act, int t, Actor me) {
        float u = seconds(act, t);
        if (act.kind.equals("seeds") && u < 2.75f) {
            // Out from among the seeds, then to and fro so as never to be standing still
            int going = t - act.go - ticks(0.8f);
            Vector3f to = spot(act, going >= 0 && going / 6 % 2 == 0 ? 4 : 3);
            return Coach.run(to.x, to.z, "Keep moving!");
        }
        if (!act.kind.equals("squeak") || u >= 2.25f) return super.moveCoach(act, t, me);
        Vector3f eye = ahead(act.origin, act.yaw, MOUTH);
        int best = 0;
        for (int i = 1; i < 3; i++) {
            if (me.distanceXZ(act.v[i * 2], act.v[i * 2 + 1]) < me.distanceXZ(act.v[best * 2], act.v[best * 2 + 1])) {
                best = i;
            }
        }
        Vector3f sack = spot(act, best);
        Vector3f behind = ahead(sack, heading(eye, sack), 1.3f);
        return Coach.run(behind.x, behind.z, "Get behind a seed sack!");
    }

    @Override
    protected void pose(Act act, int t, Frame f) {
        float u = seconds(act, t);
        if (!act.set || t < act.commit) return;
        switch (act.kind) {
            case "roll" -> {
                Vector3f first = spot(act, 0), second = spot(act, 1);
                if (u < 2.2f) strip(f, tracks[0], act.origin, heading(act.origin, first), 0, flat(act.origin, first), 2.6f);
                if (u < 3.2f) strip(f, tracks[1], first, heading(first, second), 0, flat(first, second), 2.6f);
            }
            case "seeds" -> {
                Vector3f mouth = ahead(act.origin, act.yaw, MOUTH);
                for (int i = 0; i < 3; i++) {
                    float lands = SPITS[i] + FLIGHT;
                    Vector3f at = spot(act, i);
                    if (u < lands + 0.15f) disc(f, marks[i], at.x, at.z, 1.2f);
                    if (u >= SPITS[i] && u < lands) {
                        float k = (u - SPITS[i]) / FLIGHT;
                        put(f, spat[i]).at(lerp(mouth.x, at.x, k), lerp(2, 0.3f, k) + 2 * sin(PI * k),
                                lerp(mouth.z, at.z, k));
                    }
                }
            }
            case "squeak" -> {
                if (u < 2.6f) {
                    for (int i = 0; i < 3; i++) put(f, sacks[i]).at(act.v[i * 2], 0, act.v[i * 2 + 1]);
                }
            }
            case "job" -> {
                if (t < act.go || seeds == null || t >= failAt(act) || finished(act)) return;
                for (int i = 0; i < 3; i++) {
                    if (!eaten[i]) put(f, giants[i]).at(seeds[i].x, 0, seeds[i].z).rotY(t * 0.05f);
                }
                ring(f, reach, pos.x, pos.z, 1.8f);
            }
            default -> {}
        }
    }
}
