package com.blockforge.chaoscraft.modes.freezingice.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;
import org.joml.Vector3f;

import java.util.List;

/**
 * A great snow moth with a cold lantern in its tail. It stoops along the ground, claps frost rings off its
 * wings (jump them) and shakes its scales down on you. It comes to drink the braziers: stand behind one so
 * that it flies into the flame at you. Enough scorches and it drops. Standing by a lit brazier thaws you.
 * Times match the cc_fi_lantern_moth model's animations.
 */
public class LanternMoth extends FiBoss {
    private static final float DIVE_FROM = 1.0f, DIVE_TO = 1.8f, BRAZIER = 6.5f;

    private final float[][] braziers = new float[4][2];
    private final boolean[] out = new boolean[4];
    private final Vector3f from = new Vector3f();
    private Bone[] lit, burnt;
    private Bone[] waves;

    // The stoop being made while the job is on
    private int aimFrom, goAt = -1, doused = -1, scorched;
    private float heading, length;

    @Override
    public String model() {
        return "cc_fi_lantern_moth";
    }

    @Override
    protected List<Move> moves() {
        return List.of(new Move("dive", DIVE_FROM, 2.8f), new Move("buffet", 1.2f, 2.9f), new Move("dust", 1.2f, 2.8f));
    }

    @Override
    protected float jobSeconds() {
        return 18;
    }

    @Override
    protected int jobFloor() {
        return 80 + 90 * scorches();
    }

    private int scorches() {
        return Math.round(stage.option("scorches"));
    }

    @Override
    protected String task() {
        return "It hungers for flame: put a brazier between you and it!";
    }

    @Override
    protected void blocks() {
        lit = new Bone[4];
        burnt = new Bone[4];
        for (int i = 0; i < 4; i++) {
            Bone on = lit[i] = bone(), dead = burnt[i] = bone();
            for (Bone bone : new Bone[]{on, dead}) {
                FrostKit.box(bone, "polished_blackstone", 0, 0.1f, 0, 1.4f, 0.2f, 1.4f);
                FrostKit.box(bone, "deepslate_tiles", 0, 0.55f, 0, 0.5f, 0.8f, 0.5f);
                FrostKit.box(bone, "cauldron", 0, 1.25f, 0, 1.1f, 0.7f, 1.1f);
            }
            FrostKit.box(on, "campfire", 0, 1.75f, 0, 0.9f, 0.9f, 0.9f);
            FrostKit.box(dead, "coal_block", 0, 1.6f, 0, 0.7f, 0.2f, 0.7f).rotY(0.7);
            float a = (float) (Math.PI / 4 + Math.PI / 2 * i);
            braziers[i][0] = sin(a) * BRAZIER;
            braziers[i][1] = cos(a) * BRAZIER;
        }
        waves = new Bone[]{ringBone("light_blue_concrete"), ringBone("light_blue_concrete")};
    }

    @Override
    protected Vector3f spot(Act act) {
        return switch (act.kind) {
            case "dive" -> beside(6.0f);
            case "buffet" -> beside(4.2f);
            case "dust" -> beside(6.0f);
            default -> super.spot(act);
        };
    }

    @Override
    protected void commit(Act act) {
        super.commit(act);
        if (act.kind.equals("dive")) {
            float past = (float) Math.hypot(act.aim.x - act.origin.x, act.aim.z - act.origin.z) + 3.5f;
            length = Math.min(past, reach(act.origin, act.yaw));
        }
    }

    /** How far along its stoop it is, {@code u} seconds into the dive animation. */
    private static float flown(float u) {
        return smooth(clamp01((u - DIVE_FROM) / (DIVE_TO - DIVE_FROM)));
    }

    /** The strip it sweeps in one tick of a stoop, or null outside it. */
    private Hit.Lane swoop(Vector3f start, float way, float distance, float u) {
        if (u < DIVE_FROM || u > DIVE_TO + speed / 20) return null;
        float a = flown(u - speed / 20) * distance, b = flown(u) * distance;
        if (b - a < 0.01f) return null;
        return strip(start, way, a - 0.4f, b + 0.8f * size, 2.6f * size);
    }

    /** The radius of a clap's ring, or 0 when it is not there. */
    private float clap(float u, int which) {
        float at = which == 0 ? 1.2f : 2.2f;
        float last = which == 0 ? 2.25f : 2.9f;
        return u < at || u > last ? 0 : (1.5f + (u - at) * 8) * size;
    }

    private Vector3f mote(Act act, int i) {
        return ahead(act.aim, act.yaw + (float) (Math.PI / 3 * i), 3.3f);
    }

    @Override
    protected void hazards(Act act, int t, float u, List<Hit> hits) {
        switch (act.kind) {
            case "dive" -> {
                Hit.Lane lane = swoop(act.origin, act.yaw, length, u);
                if (lane != null) hits.add(lane);
            }
            case "buffet" -> {
                for (int i = 0; i < 2; i++) {
                    float r = clap(u, i);
                    if (r > 0) hits.add(new Hit.Ring(act.origin.x, act.origin.z, r, 0.45f, 0, 0.6f));
                }
            }
            case "dust" -> {
                if (during(act, t, 1.2f, 1.35f)) hits.add(new Hit.Circle(act.aim.x, act.aim.z, 1.8f * size, 0, 2.4f));
                if (during(act, t, 1.9f, 2.05f)) {
                    for (int i = 0; i < 6; i++) {
                        Vector3f at = mote(act, i);
                        hits.add(new Hit.Circle(at.x, at.z, 1.5f * size, 0, 2.4f));
                    }
                }
            }
            case "job" -> {
                if (goAt < 0) return;
                Hit.Lane lane = swoop(from, heading, length, (t - goAt) * speed / 20f + DIVE_FROM);
                if (lane != null) hits.add(lane);
            }
            default -> {
            }
        }
    }

    @Override
    protected void attack(Act act, int t, float u, Frame f) {
        switch (act.kind) {
            case "dive" -> {
                if (moment(act, t, 0.35f)) f.sound("entity.phantom.ambient", pos.x, 3, pos.z, 3f, 0.6f);
                if (moment(act, t, DIVE_FROM)) f.sound("entity.phantom.swoop", pos.x, 2, pos.z, 3f, 0.8f);
                fly(act.origin, act.yaw, length, u, f);
            }
            case "buffet" -> {
                if (moment(act, t, 0.5f)) f.sound("entity.phantom.flap", pos.x, 3, pos.z, 3f, 0.5f);
                for (int i = 0; i < 2; i++) {
                    if (!moment(act, t, i == 0 ? 1.2f : 2.2f)) continue;
                    f.sound("entity.breeze.wind_burst", pos.x, 1.5f, pos.z, 3f, 0.8f);
                    burst(f, "SNOWFLAKE", pos.x, pos.z, 1.6f, 14);
                }
            }
            case "dust" -> {
                if (u < 1.0f && t % 4 == 0) {
                    f.sound("block.powder_snow.fall", pos.x, 3, pos.z, 2f, 1.5f);
                    f.particle("SNOWFLAKE", pos.x, 3, pos.z, 8, 2);
                }
                if (moment(act, t, 1.2f)) {
                    f.sound("block.powder_snow.break", act.aim.x, 1, act.aim.z, 3f, 0.6f);
                    f.particle("END_ROD", act.aim.x, 1.2f, act.aim.z, 20, 1.4f);
                    f.particle("SNOWFLAKE", act.aim.x, 1, act.aim.z, 40, 1.6f);
                    chill(f, 6, act.aim.x, act.aim.z, 1.8f * size);
                }
                if (moment(act, t, 1.9f)) {
                    f.sound("block.powder_snow.break", act.aim.x, 1, act.aim.z, 3f, 0.9f);
                    for (int i = 0; i < 6; i++) {
                        Vector3f at = mote(act, i);
                        f.particle("SNOWFLAKE", at.x, 1, at.z, 18, 1.2f);
                        chill(f, 6, at.x, at.z, 1.5f * size);
                    }
                }
            }
            default -> {
            }
        }
    }

    /** Carries the figure along its stoop. */
    private void fly(Vector3f start, float way, float distance, float u, Frame f) {
        if (u < DIVE_FROM) return;
        Vector3f at = ahead(start, way, flown(u) * distance);
        pos.set(at.x, 0, at.z);
        if (u <= DIVE_TO) f.particle("SNOWFLAKE", pos.x, 0.8f, pos.z, 8, 0.8f);
    }

    // ---- the braziers ----

    @Override
    protected void begin(Act act, Frame f) {
        aimFrom = now;
        goAt = -1;
        scorched = 0;
        doused = -1;
        for (int i = 0; i < 4; i++) {
            out[i] = false;
            f.particle("FLAME", braziers[i][0], 1.8f, braziers[i][1], 16, 0.3f);
        }
        f.sound("item.firecharge.use", 0, 2, 0, 3f, 0.6f);
    }

    @Override
    protected void work(Act act, int t, Frame f) {
        if (t % 20 == 0) {
            for (Actor actor : stage.actors) {
                for (int i = 0; i < 4; i++) {
                    if (!out[i] && actor.distanceXZ(braziers[i][0], braziers[i][1]) < 2.5f) {
                        thaw(f, actor, 2);
                        break;
                    }
                }
            }
        }
        if (goAt < 0) {
            // Hanging over the yard, turning to whoever is warmest
            Actor prey = warmest();
            face(prey.pos, 14);
            if (t - aimFrom >= Math.max(20, ticks(1.0f))) lock(t, prey, f);
            return;
        }
        yaw = heading;
        float u = (t - goAt) * speed / 20f + DIVE_FROM;
        fly(from, heading, length, u, f);
        if (doused >= 0 && u >= DIVE_TO && !out[doused]) {
            out[doused] = true;
            scorched++;
            float x = braziers[doused][0], z = braziers[doused][1];
            f.sound("block.fire.extinguish", x, 1.5f, z, 3f, 0.7f);
            f.sound("entity.phantom.hurt", x, 2, z, 3f, 0.6f);
            f.particle("LARGE_SMOKE", x, 2, z, 30, 0.6f);
            f.particle("FLAME", x, 1.8f, z, 30, 0.8f);
            if (!done()) f.notice("Scorched! " + (scorches() - scorched) + " more", 0xFFB040);
        }
        if (u >= 2.8f) {
            goAt = -1;
            doused = -1;
            aimFrom = t;
            animate(null, 0);
            replan();
        }
    }

    /** Commits to a stoop at someone: if a lit brazier stands in the way it flies into it. */
    private void lock(int t, Actor prey, Frame f) {
        goAt = t + Math.max(lead(), ticks(DIVE_FROM) + 6);
        if (goAt + ticks(DIVE_TO - DIVE_FROM) >= failAt(act(t))) {
            goAt = -1;
            return;
        }
        from.set(pos);
        heading = heading(from, prey.pos);
        float dx = sin(heading), dz = cos(heading);
        doused = -1;
        float nearest = 99;
        for (int i = 0; i < 4; i++) {
            if (out[i]) continue;
            float bx = braziers[i][0] - from.x, bz = braziers[i][1] - from.z;
            float along = bx * dx + bz * dz, off = Math.abs(bx * dz - bz * dx);
            if (along > 1.5f && off < 1.6f && along < nearest) {
                nearest = along;
                doused = i;
            }
        }
        if (doused >= 0) length = nearest - 1.4f;
        else {
            float past = (float) Math.hypot(prey.pos.x - from.x, prey.pos.z - from.z) + 3.5f;
            length = Math.min(past, reach(from, heading));
        }
        animate("dive", goAt - ticks(DIVE_FROM));
        f.sound("entity.phantom.ambient", pos.x, 3, pos.z, 3f, 0.6f);
        replan();
    }

    @Override
    protected boolean done() {
        return scorched >= scorches();
    }

    @Override
    protected Coach jobCoach(Act act, int t, Actor me) {
        // Behind the nearest flame still burning, seen from the moth
        Vector3f start = goAt < 0 ? pos : from;
        int best = -1;
        float nearest = 99;
        for (int i = 0; i < 4; i++) {
            if (out[i] || i == doused) continue;
            float away = me.distanceXZ(braziers[i][0], braziers[i][1]);
            float gap = (float) Math.hypot(braziers[i][0] - start.x, braziers[i][1] - start.z);
            if (gap > 3 && away < nearest) {
                nearest = away;
                best = i;
            }
        }
        if (doused >= 0 && goAt >= 0 && !out[doused]) best = doused;
        if (best < 0) return Coach.NONE;
        float dx = braziers[best][0] - start.x, dz = braziers[best][1] - start.z;
        float away = Math.max(0.1f, (float) Math.hypot(dx, dz));
        float x = braziers[best][0] + dx / away * 2.2f, z = braziers[best][1] + dz / away * 2.2f;
        return Coach.run(x, z, "Put the brazier between you and it");
    }

    // ---- blocks ----

    @Override
    protected void pose(Act act, int t, Frame f) {
        for (int i = 0; i < 2; i++) {
            float r = act.kind.equals("buffet") && act.set ? clap(seconds(act, t), i) : 0;
            ringAt(f, waves[i], act.origin, r);
        }
        boolean job = act.kind.equals("job") && act.set && t >= act.go && t < failAt(act);
        for (int i = 0; i < 4; i++) {
            if (!job) {
                f.bone(lit[i]).hide();
                f.bone(burnt[i]).hide();
                continue;
            }
            float sink = -2.4f * (1 - smooth((t - act.go) / 12f));
            boolean dead = out[i];
            f.bone(dead ? burnt[i] : lit[i]).at(braziers[i][0], sink, braziers[i][1]);
            f.bone(dead ? lit[i] : burnt[i]).hide();
            if (!dead && t % 5 == i) f.particle("FLAME", braziers[i][0], 2.2f, braziers[i][1], 2, 0.2f);
        }
    }
}
