package com.blockforge.chaoscraft.modes.chain.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;
import org.joml.Vector3f;

import java.util.List;

/**
 * Ironhorn, a plated siege beast. It charges, gores and rears up to stamp a ring out (jump). When it
 * starts snorting, stand with an iron pillar between you and it: it charges at you and cracks its skull.
 * Times match the cc_pit_ram model's animations.
 */
public class PitRam extends JailBoss {
    private static final int PILLARS = 4;
    private static final float PILLAR_AT = 6.5f, EDGE = 10.3f;

    private final float[][] pillars = new float[PILLARS][2];
    private final boolean[] broken = new boolean[PILLARS];
    private final Bone[] posts = new Bone[PILLARS], rubble = new Bone[PILLARS];
    private Bone wave;

    // The charge being made while it is being lured
    private final Vector3f from = new Vector3f(), to = new Vector3f();
    private float heading, length;
    private int lockAt = -1, goAt, endAt, nextLock, crashes, hitPillar;

    @Override
    public String model() {
        return "cc_pit_ram";
    }

    @Override
    protected List<Move> moves() {
        return List.of(new Move("charge", 1.0f, 3.0f), new Move("gore", 1.2f, 2.2f), new Move("stomp", 1.2f, 2.4f));
    }

    @Override
    protected float jobSeconds() {
        return 18;
    }

    @Override
    protected String task() {
        return "Get behind a pillar and make it crash, twice!";
    }

    @Override
    protected void blocks() {
        for (int i = 0; i < PILLARS; i++) {
            double a = Math.PI / 4 + Math.PI / 2 * i;
            pillars[i][0] = sin(a) * PILLAR_AT;
            pillars[i][1] = cos(a) * PILLAR_AT;
            Bone post = posts[i] = bone();
            post.add(Part.box("polished_blackstone", 0, 0.25f, 0, 1.6f, 0.5f, 1.6f));
            post.add(Part.box("iron_block", 0, 2.0f, 0, 1.0f, 3.0f, 1.0f));
            post.add(Part.box("yellow_concrete", 0, 1.3f, 0, 1.06f, 0.24f, 1.06f));
            post.add(Part.box("yellow_concrete", 0, 2.5f, 0, 1.06f, 0.24f, 1.06f));
            post.add(Part.box("anvil", 0, 3.75f, 0, 1.3f, 0.6f, 1.3f));
            Bone heap = rubble[i] = bone();
            heap.add(Part.box("polished_blackstone", 0, 0.25f, 0, 1.6f, 0.5f, 1.6f).ghost());
            heap.add(Part.box("iron_block", 0.5f, 0.55f, 0.6f, 0.7f, 1.6f, 0.7f).rotZ(1.2).ghost());
            heap.add(Part.box("iron_block", -0.8f, 0.3f, -0.4f, 0.6f, 0.6f, 0.6f).rotY(0.7).ghost());
            heap.add(Part.box("yellow_concrete", -0.2f, 0.2f, 1.1f, 0.9f, 0.24f, 0.5f).rotY(0.4).ghost());
        }
        wave = bone();
        wave.addAll(Shapes.ring("magma_block", 1, 36, 0.05f, 0.3f, 0.18f));
        wave.parts.forEach(Part::ghost);
    }

    @Override
    protected Vector3f spot(Act act) {
        return switch (act.kind) {
            case "charge" -> beside(8);
            case "job" -> super.spot(act);
            default -> beside(4);
        };
    }

    @Override
    protected void commit(Act act) {
        super.commit(act);
        act.origin.set(pos);
        if (act.kind.equals("charge")) {
            float run = (float) Math.hypot(act.aim.x - pos.x, act.aim.z - pos.z) + 4;
            act.at.set(ahead(pos, act.yaw, Math.min(run, reach(pos, act.yaw))));
        }
    }

    /** How far it can run along a heading before the edge of the yard. */
    private static float reach(Vector3f start, float heading) {
        float dx = sin(heading), dz = cos(heading);
        float along = start.x * dx + start.z * dz;
        float inside = EDGE * EDGE - (start.x * start.x + start.z * start.z);
        return Math.max(0, -along + (float) Math.sqrt(Math.max(0, along * along + inside)));
    }

    private static float dash(float u) {
        return smooth((u - 1.0f) / 0.9f);
    }

    /** The stretch of floor a charge sweeps between two distances along it. */
    private Hit.Lane swept(Vector3f start, float way, float before, float after) {
        return strip(start, way, before - 1.0f, after + 1.6f, 3.0f * size);
    }

    @Override
    protected void hazards(Act act, int t, float u, List<Hit> hits) {
        if (act.kind.equals("job")) {
            if (lockAt < 0 || t < goAt || t > endAt) return;
            float run = endAt - goAt;
            hits.add(swept(from, heading, length * clamp01((t - 1 - goAt) / run), length * clamp01((t - goAt) / run)));
            return;
        }
        Vector3f start = act.origin;
        switch (act.kind) {
            case "charge" -> {
                if (u < 1.0f || u > 1.9f) return;
                float total = start.distance(act.at);
                hits.add(swept(start, act.yaw, total * dash(u - speed / 20), total * dash(u)));
            }
            case "gore" -> {
                if (during(act, t, 1.2f, 1.45f)) hits.add(wedge(start, act.yaw, 1.25f, 0, 5.2f * size, 0, 2.2f));
            }
            case "stomp" -> {
                if (during(act, t, 1.2f, 1.35f)) hits.add(new Hit.Circle(start.x, start.z, 3.2f * size, 0, 2.2f));
                if (u >= 1.3f && u <= 2.3f) {
                    hits.add(new Hit.Ring(start.x, start.z, (3 + (u - 1.3f) * 9) * size, 0.45f, 0, 0.6f));
                }
            }
            default -> {
            }
        }
    }

    @Override
    protected void attack(Act act, int t, float u, Frame f) {
        switch (act.kind) {
            case "charge" -> {
                pos.set(act.origin).lerp(act.at, dash(u));
                if (moment(act, t, 0.3f) || moment(act, t, 0.7f)) {
                    f.sound("entity.ravager.step", pos.x, 0, pos.z, 3f, 0.5f);
                    f.particle("LARGE_SMOKE", pos.x, 0.2f, pos.z, 8, 0.8f);
                }
                if (moment(act, t, 1.0f)) f.sound("entity.ravager.roar", pos.x, 2, pos.z, 3f, 0.7f);
                if (u > 1.0f && u < 1.9f) f.particle("CLOUD", pos.x, 0.2f, pos.z, 8, 0.7f);
            }
            case "gore" -> {
                if (moment(act, t, 1.2f)) {
                    Vector3f tip = ahead(act.origin, act.yaw, 3.5f);
                    f.sound("entity.ravager.attack", tip.x, 1, tip.z, 3f, 0.6f);
                    f.particle("SWEEP_ATTACK", tip.x, 1.4f, tip.z, 8, 1.6f);
                }
            }
            case "stomp" -> {
                if (moment(act, t, 0.5f)) f.sound("entity.ravager.roar", pos.x, 3, pos.z, 2f, 0.9f);
                if (moment(act, t, 1.2f)) {
                    f.sound("item.mace.smash_ground_heavy", pos.x, 0, pos.z, 3f, 0.7f);
                    burst(f, "EXPLOSION", pos.x, pos.z, 2.5f, 8);
                }
            }
            default -> {
            }
        }
    }

    // ---- the lure ----

    @Override
    protected void begin(Act act, Frame f) {
        crashes = 0;
        lockAt = -1;
        nextLock = now + 8;
        for (int i = 0; i < PILLARS; i++) {
            broken[i] = false;
            f.particle("LARGE_SMOKE", pillars[i][0], 0.3f, pillars[i][1], 14, 0.8f);
            f.sound("block.anvil.land", pillars[i][0], 0, pillars[i][1], 1.5f, 0.8f);
        }
        animate(null, 0);
    }

    @Override
    protected void work(Act act, int t, Frame f) {
        int warning = Math.max(lead(), ticks(1.0f) + 6);
        if (lockAt < 0 && t >= nextLock && t + warning + 24 < failAt(act)) lock(t, warning);
        if (lockAt < 0) return;
        yaw = heading;
        if (t == goAt - ticks(1.0f)) animate("charge", t);
        if (t < goAt) {
            if (t % 4 == 0) {
                for (float d = 2; d < length; d += 2) {
                    Vector3f mark = ahead(from, heading, d);
                    f.particle("SMOKE", mark.x, 0.2f, mark.z, 2, 0.2f);
                }
            }
            return;
        }
        pos.set(from).lerp(to, clamp01((t - goAt) / (float) (endAt - goAt)));
        f.particle("CLOUD", pos.x, 0.2f, pos.z, 8, 0.7f);
        if (t == goAt) f.sound("entity.ravager.roar", pos.x, 2, pos.z, 3f, 0.7f);
        if (t < endAt) return;
        if (hitPillar >= 0) {
            broken[hitPillar] = true;
            crashes++;
            float x = pillars[hitPillar][0], z = pillars[hitPillar][1];
            f.sound("block.anvil.destroy", x, 1, z, 3f, 0.6f);
            f.sound("entity.ravager.stunned", pos.x, 2, pos.z, 3f, 0.8f);
            f.particle("EXPLOSION", x, 2, z, 8, 0.8f);
        }
        lockAt = -1;
        nextLock = t + Math.round(18 / speed);
    }

    /** Lowers its head at where you are and works out what it will run into. */
    private void lock(int t, int warning) {
        lockAt = t;
        goAt = t + warning;
        from.set(pos);
        heading = heading(from, stage.target.pos);
        length = reach(from, heading);
        hitPillar = -1;
        float dx = sin(heading), dz = cos(heading);
        for (int i = 0; i < PILLARS; i++) {
            if (broken[i]) continue;
            float along = (pillars[i][0] - from.x) * dx + (pillars[i][1] - from.z) * dz;
            float off = Math.abs((pillars[i][0] - from.x) * dz - (pillars[i][1] - from.z) * dx);
            if (along > 1.5f && off < 1.5f && along - 1.4f < length) {
                length = along - 1.4f;
                hitPillar = i;
            }
        }
        to.set(ahead(from, heading, length));
        endAt = goAt + Math.max(8, Math.round(length / (0.8f * speed)));
        replan();
    }

    @Override
    protected boolean done() {
        return crashes >= 2;
    }

    @Override
    protected Coach jobCoach(Act act, int t, Actor me) {
        int best = -1;
        float near = 0;
        for (int i = 0; i < PILLARS; i++) {
            if (broken[i]) continue;
            float d = me.distanceXZ(pillars[i][0], pillars[i][1]);
            if (best < 0 || d < near) {
                best = i;
                near = d;
            }
        }
        if (best < 0) return Coach.NONE;
        Vector3f ram = lockAt < 0 ? pos : from;
        float dx = pillars[best][0] - ram.x, dz = pillars[best][1] - ram.z;
        float away = Math.max(0.1f, (float) Math.hypot(dx, dz));
        float x = pillars[best][0] + dx / away * 2.2f, z = pillars[best][1] + dz / away * 2.2f;
        float out = (float) Math.hypot(x, z);
        if (out > 10.8f) {
            x *= 10.8f / out;
            z *= 10.8f / out;
        }
        return Coach.run(x, z, "Get behind a pillar!");
    }

    // ---- blocks ----

    @Override
    protected void pose(Act act, int t, Frame f) {
        float rise = smooth(t / 30f);
        for (int i = 0; i < PILLARS; i++) {
            if (broken[i]) {
                f.bone(posts[i]).hide();
                f.bone(rubble[i]).at(pillars[i][0], 0, pillars[i][1]);
            } else {
                f.bone(rubble[i]).hide();
                f.bone(posts[i]).at(pillars[i][0], -4.2f * (1 - rise), pillars[i][1]);
            }
        }
        float u = act.set ? seconds(act, t) : -99;
        if (act.kind.equals("stomp") && u >= 1.3f && u <= 2.3f) {
            float r = (3 + (u - 1.3f) * 9) * size;
            f.bone(wave).at(act.origin.x, 0, act.origin.z).scale(r, 1, r);
        } else {
            f.bone(wave).hide();
        }
    }
}
