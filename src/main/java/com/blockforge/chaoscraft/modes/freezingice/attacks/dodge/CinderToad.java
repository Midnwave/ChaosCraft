package com.blockforge.chaoscraft.modes.freezingice.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;
import org.joml.Vector3f;

import java.util.List;

/**
 * A squat frost toad that has swallowed every fire it could find. Its tongue lashes out twice, it leaps,
 * and it croaks three rings across the ice (jump them). It hawks up live coals: stand where they are headed
 * and punch them back down its throat. Each one that goes home thaws whoever sent it.
 * Times match the cc_fi_coal_toad model's animations.
 */
public class CinderToad extends FiBoss {
    private static final float[] CROAKS = {1.1f, 2.1f, 3.1f};
    private static final float SIDE = 0.4f, CATCH = 5.5f;

    private Bone[] waves;
    private Bone mark;

    private Tasks.Volley volley;
    private final Vector3f mouth = new Vector3f(), catchAt = new Vector3f();
    private int launch, flight, pause, returned, nextPulse, struckAt = -1;
    private boolean sent, spat;
    private Actor sender;

    @Override
    public String model() {
        return "cc_fi_coal_toad";
    }

    @Override
    protected List<Move> moves() {
        return List.of(new Move("tongue", 1.1f, 2.8f), new Move("leap", 1.5f, 3.0f), new Move("croak", 1.1f, 3.8f));
    }

    @Override
    protected float jobSeconds() {
        return 18;
    }

    @Override
    protected int jobFloor() {
        return 80 + 90 * coals();
    }

    private int coals() {
        return Math.round(stage.option("coals"));
    }

    @Override
    protected String task() {
        return "It's spitting fire: punch the coals back at it!";
    }

    @Override
    protected void blocks() {
        waves = new Bone[]{ringBone("light_blue_concrete"), ringBone("light_blue_concrete"),
                ringBone("light_blue_concrete")};
        mark = bone();
        FrostKit.ring(mark, "orange_concrete", 1.2f, 18, 0.14f, 0.08f, 0.04f);
    }

    @Override
    protected Vector3f spot(Act act) {
        return switch (act.kind) {
            case "tongue" -> beside(5.5f);
            case "leap" -> beside(6.0f);
            case "croak" -> beside(4.5f);
            default -> super.spot(act);
        };
    }

    @Override
    protected void commit(Act act) {
        super.commit(act);
        if (act.kind.equals("leap")) {
            float out = (float) Math.hypot(act.aim.x, act.aim.z);
            if (out > EDGE) act.aim.mul(EDGE / out);
        }
    }

    private float landRing(float u) {
        return u < 1.65f || u > 2.55f ? 0 : (3 + (u - 1.65f) * 9) * size;
    }

    private float croakRing(float u, int i) {
        float at = CROAKS[i];
        return u < at || u > at + 1.3f ? 0 : (1.6f + (u - at) * 7) * size;
    }

    @Override
    protected void hazards(Act act, int t, float u, List<Hit> hits) {
        Vector3f o = act.origin;
        switch (act.kind) {
            case "tongue" -> {
                if (during(act, t, 1.1f, 1.35f)) hits.add(strip(o, act.yaw, 1.2f, 9 * size, 1.0f * size));
                if (during(act, t, 1.9f, 2.15f)) hits.add(strip(o, act.yaw - SIDE, 1.2f, 9 * size, 1.0f * size));
            }
            case "leap" -> {
                if (during(act, t, 1.5f, 1.65f)) hits.add(new Hit.Circle(act.aim.x, act.aim.z, 3.0f * size, 0, 2.6f));
                float r = landRing(u);
                if (r > 0) hits.add(new Hit.Ring(act.aim.x, act.aim.z, r, 0.45f, 0, 0.6f));
            }
            case "croak" -> {
                for (int i = 0; i < 3; i++) {
                    float r = croakRing(u, i);
                    if (r > 0) hits.add(new Hit.Ring(o.x, o.z, r, 0.45f, 0, 0.6f));
                }
            }
            case "job" -> {
                // Where the coal in the air comes down, unless someone has sent it back
                if (volley != null && !sent && t >= launch + flight && t < launch + flight + 5) {
                    hits.add(new Hit.Circle(catchAt.x, catchAt.z, 1.7f * size, 0, 2.4f));
                }
            }
            default -> {
            }
        }
    }

    @Override
    protected boolean meet(Hit hit) {
        return hit instanceof Hit.Circle c && volley != null && c.x() == catchAt.x && c.z() == catchAt.z;
    }

    @Override
    protected void attack(Act act, int t, float u, Frame f) {
        switch (act.kind) {
            case "tongue" -> {
                if (moment(act, t, 0.45f)) f.sound("entity.frog.ambient", pos.x, 1, pos.z, 4f, 0.5f);
                for (int i = 0; i < 2; i++) {
                    if (!moment(act, t, i == 0 ? 1.1f : 1.9f)) continue;
                    float way = i == 0 ? act.yaw : act.yaw - SIDE;
                    f.sound("entity.frog.tongue", pos.x, 1, pos.z, 4f, 0.6f);
                    f.sound("entity.player.attack.crit", pos.x, 1, pos.z, 3f, 0.6f);
                    for (float d = 2; d < 9; d += 1.2f) {
                        Vector3f at = ahead(act.origin, way, d);
                        f.particle("FLAME", at.x, 0.9f, at.z, 3, 0.15f);
                    }
                    Vector3f end = ahead(act.origin, way, 8.8f);
                    chill(f, 4, end.x, end.z, 1);
                }
            }
            case "leap" -> {
                if (moment(act, t, 0.6f)) f.sound("entity.frog.ambient", pos.x, 1, pos.z, 4f, 0.6f);
                if (moment(act, t, 1.05f)) f.sound("entity.frog.long_jump", pos.x, 1, pos.z, 4f, 0.5f);
                float k = clamp01((u - 1.05f) / 0.45f);
                pos.set(act.origin.x + (act.aim.x - act.origin.x) * k, 0, act.origin.z + (act.aim.z - act.origin.z) * k);
                height = (float) Math.sin(k * Math.PI) * 4;
                if (moment(act, t, 1.5f)) {
                    f.sound("item.mace.smash_ground_heavy", pos.x, 0, pos.z, 4f, 0.5f);
                    FrostKit.thud(f, pos.x, pos.z);
                    burst(f, "SNOWFLAKE", pos.x, pos.z, 3, 18);
                    chill(f, 6, pos.x, pos.z, 3.0f * size);
                }
            }
            case "croak" -> {
                for (int i = 0; i < 3; i++) {
                    if (moment(act, t, CROAKS[i] - 0.4f)) f.sound("entity.frog.ambient", pos.x, 1.5f, pos.z, 4f,
                            0.5f + 0.1f * i);
                    if (!moment(act, t, CROAKS[i])) continue;
                    f.sound("block.bell.resonate", pos.x, 1, pos.z, 3f, 0.6f + 0.15f * i);
                    f.sound("entity.frog.death", pos.x, 1, pos.z, 3f, 0.5f);
                    burst(f, "SNOWFLAKE", pos.x, pos.z, 1.8f, 14);
                }
            }
            default -> {
            }
        }
    }

    // ---- the coals ----

    @Override
    protected void begin(Act act, Frame f) {
        float way = heading(pos, stage.target.pos);
        if (stage.target.distanceXZ(pos.x, pos.z) < 0.5f) way = yaw;
        catchAt.set(ahead(pos, way, CATCH));
        mouth.set(ahead(pos, way, 1.5f * size));
        flight = Math.max(30, Math.round(40 / speed));
        pause = Math.round(16 / speed);
        launch = now + Math.max(24, ticks(1.0f));
        volley = new Tasks.Volley(mouth.x, 1.3f, mouth.z, catchAt.x, catchAt.z, launch, flight, pause);
        returned = 0;
        sent = false;
        spat = false;
        struckAt = -1;
        nextPulse = now + 80;
        replan();
    }

    @Override
    protected void work(Act act, int t, Frame f) {
        yaw = heading(pos, catchAt);
        if (!spat && t >= launch - ticks(0.45f)) {
            spat = true;
            animate("spit", launch - ticks(0.45f));
        }
        if (t == launch) {
            f.sound("entity.blaze.shoot", mouth.x, 1.3f, mouth.z, 3f, 0.7f);
            f.particle("FLAME", mouth.x, 1.3f, mouth.z, 16, 0.3f);
        }
        if (t == launch + ticks(0.55f)) animate(null, 0);
        if (volley.update(f, t)) {
            // It got through
            f.sound("entity.generic.explode", catchAt.x, 0.5f, catchAt.z, 2f, 1.2f);
            f.particle("FLAME", catchAt.x, 0.5f, catchAt.z, 30, 1.2f);
            chill(f, 8, catchAt.x, catchAt.z, 1.7f * size);
            launch = t + pause;
            spat = false;
            replan();
        }
        if (volley.returned() > returned) {
            returned = volley.returned();
            sent = false;
            launch = t + pause;
            spat = false;
            f.sound("block.lava.extinguish", mouth.x, 1.3f, mouth.z, 3f, 0.8f);
            f.sound("entity.frog.hurt", mouth.x, 1.3f, mouth.z, 4f, 0.5f);
            f.particle("LARGE_SMOKE", mouth.x, 1.5f, mouth.z, 20, 0.5f);
            f.particle("FLAME", mouth.x, 1.5f, mouth.z, 30, 0.8f);
            if (sender != null) thaw(f, sender, 12);
            if (!done()) f.notice("Down its throat! " + (coals() - returned) + " more", 0xFFB040);
            replan();
        }
        if (volley.flying(t) && !done()) {
            float[] at = volley.at(t);
            f.prop("coal", "item:magma_block", at[0], at[1], at[2], t * 0.4f, 2.0f);
            f.particle("FLAME", at[0], at[1], at[2], 3, 0.15f);
            f.particle("SMOKE", at[0], at[1], at[2], 2, 0.15f);
        }
        if (t >= nextPulse) {
            pulse(act, t, pos.x, pos.z);
            nextPulse = t + Math.round(100 / speed);
        }
    }

    @Override
    protected void struck(String id, Actor by) {
        if (volley != null && id.equals(Tasks.Volley.ID) && volley.strike(now)) {
            sent = true;
            sender = by;
            struckAt = now;
            replan();
        }
    }

    @Override
    protected boolean done() {
        return volley != null && volley.returned() >= coals();
    }

    @Override
    protected Coach jobCoach(Act act, int t, Actor me) {
        return volley == null || done() ? Coach.NONE : volley.coach(me, t, "Punch the coal back");
    }

    // ---- blocks ----

    @Override
    protected void pose(Act act, int t, Frame f) {
        float u = act.set ? seconds(act, t) : -99;
        for (int i = 0; i < 3; i++) {
            float r = 0;
            Vector3f at = act.origin;
            if (act.kind.equals("croak")) r = act.set ? croakRing(u, i) : 0;
            if (act.kind.equals("leap") && i == 0) {
                r = act.set ? landRing(u) : 0;
                at = act.aim;
            }
            ringAt(f, waves[i], at, r);
        }
        if (working(act, t) && volley != null) f.bone(mark).at(catchAt.x, 0, catchAt.z).rotY(t * 0.1);
        else f.bone(mark).hide();
    }
}
