package com.blockforge.chaoscraft.modes.freezingice.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;
import org.joml.Vector3f;

import java.util.List;

/**
 * A tall mantis of blue ice. Its sickles cross in an X and then stab down the middle; it reaps high (sneak)
 * then low (jump), and it pounces on whoever is coldest. It plants both sickles in the ice to draw the cold
 * up through them: that is your chance to shatter them. Each broken one thaws whoever broke it.
 * Times match the cc_fi_sleet_mantis model's animations.
 */
public class SleetMantis extends FiBoss {
    private static final float HIGH_FROM = 1.1f, HIGH_TO = 1.35f, LOW_FROM = 1.85f, LOW_TO = 2.1f, ARC = 1.6f;
    /** Where the sickle points go into the ice, to its right and ahead. */
    private static final float TIP_RIGHT = 2.0f, TIP_AHEAD = 3.2f;

    private Tasks.WeakPoints blades;
    private final float[][] tips = new float[2][2];
    private final boolean[] shattered = new boolean[2];
    private Bone[] marks;
    private Bone wave;
    private int nextPulse, nextDrop, hurtAt = -1;
    private Actor hurtBy;

    @Override
    public String model() {
        return "cc_fi_sleet_mantis";
    }

    @Override
    protected List<Move> moves() {
        return List.of(new Move("cross", 1.1f, 2.6f), new Move("reap", HIGH_FROM, 2.8f),
                new Move("pounce", 1.5f, 3.0f));
    }

    @Override
    protected float jobSeconds() {
        return 15;
    }

    @Override
    protected int jobFloor() {
        return 100 + 30 * blows();
    }

    private int blows() {
        return Math.round(stage.option("blows"));
    }

    @Override
    protected String task() {
        return "Its sickles are stuck in the ice: shatter them!";
    }

    @Override
    protected void blocks() {
        marks = new Bone[2];
        for (int i = 0; i < 2; i++) {
            Bone mark = marks[i] = bone();
            FrostKit.ring(mark, "sea_lantern", 0.85f, 14, 0.16f, 0.1f, 0.06f);
            FrostKit.spike(mark, 0.55f, 0, 0.2f, 0.7f, 0.24f);
            FrostKit.spike(mark, -0.5f, 0, -0.3f, 0.55f, 0.2f);
        }
        wave = ringBone("blue_ice");
    }

    @Override
    protected Vector3f spot(Act act) {
        return switch (act.kind) {
            case "cross" -> beside(4.5f);
            case "reap" -> beside(3.8f);
            case "pounce" -> beside(6.0f);
            default -> super.spot(act);
        };
    }

    @Override
    protected Actor prey(Act act) {
        return act.kind.equals("pounce") ? coldest() : stage.target;
    }

    @Override
    protected void commit(Act act) {
        super.commit(act);
        if (act.kind.equals("pounce")) {
            float out = (float) Math.hypot(act.aim.x, act.aim.z);
            if (out > EDGE) act.aim.mul(EDGE / out);
        }
    }

    /** The slice of an arc a sickle passes through in one tick. */
    private Hit.Sector reaped(Act act, float u, float from, float to, float start, float yMin, float yMax) {
        if (u < from || u > to + speed / 20) return null;
        float a = clamp01((u - speed / 20 - from) / (to - from)), b = clamp01((u - from) / (to - from));
        if (b - a < 0.001f) return null;
        float way = start > 0 ? -1 : 1;
        float one = act.yaw + start + way * 2 * ARC * a, two = act.yaw + start + way * 2 * ARC * b;
        return new Hit.Sector(act.origin.x, act.origin.z, 0, 6.2f * size, Math.min(one, two) - 0.05f,
                Math.max(one, two) + 0.05f, yMin, yMax);
    }

    private float ringAfter(float u) {
        return u < 1.65f || u > 2.5f ? 0 : (2.5f + (u - 1.65f) * 9) * size;
    }

    @Override
    protected void hazards(Act act, int t, float u, List<Hit> hits) {
        Vector3f o = act.origin;
        switch (act.kind) {
            case "cross" -> {
                if (during(act, t, 1.1f, 1.25f)) {
                    hits.add(strip(o, act.yaw + 0.45f, 0.8f, 9 * size, 1.4f * size));
                    hits.add(strip(o, act.yaw - 0.45f, 0.8f, 9 * size, 1.4f * size));
                }
                if (during(act, t, 1.7f, 1.85f)) hits.add(strip(o, act.yaw, 0.8f, 7 * size, 1.6f * size));
            }
            case "reap" -> {
                Hit.Sector high = reaped(act, u, HIGH_FROM, HIGH_TO, -ARC, 1.5f, 2.6f);
                if (high != null) hits.add(high);
                Hit.Sector low = reaped(act, u, LOW_FROM, LOW_TO, ARC, 0, 0.6f);
                if (low != null) hits.add(low);
            }
            case "pounce" -> {
                if (during(act, t, 1.5f, 1.65f)) hits.add(new Hit.Circle(act.aim.x, act.aim.z, 2.6f * size, 0, 2.6f));
                float r = ringAfter(u);
                if (r > 0) hits.add(new Hit.Ring(act.aim.x, act.aim.z, r, 0.45f, 0, 0.6f));
            }
            default -> {
            }
        }
    }

    @Override
    protected void attack(Act act, int t, float u, Frame f) {
        switch (act.kind) {
            case "cross" -> {
                if (moment(act, t, 0.5f)) f.sound("item.trident.return", pos.x, 3, pos.z, 3f, 0.5f);
                if (moment(act, t, 1.1f)) {
                    f.sound("item.trident.throw", pos.x, 2, pos.z, 3f, 0.6f);
                    cut(f, act.origin, act.yaw + 0.45f, 9);
                    cut(f, act.origin, act.yaw - 0.45f, 9);
                }
                if (moment(act, t, 1.7f)) {
                    f.sound("item.trident.hit_ground", pos.x, 1, pos.z, 3f, 0.5f);
                    f.sound("block.glass.break", pos.x, 0, pos.z, 3f, 0.6f);
                    cut(f, act.origin, act.yaw, 7);
                }
            }
            case "reap" -> {
                if (moment(act, t, 0.5f)) f.sound("item.trident.return", pos.x, 3, pos.z, 3f, 0.6f);
                if (moment(act, t, HIGH_FROM)) {
                    f.sound("entity.player.attack.sweep", pos.x, 2.4f, pos.z, 4f, 0.7f);
                    for (float a = -ARC; a <= ARC; a += 0.4f) {
                        Vector3f at = ahead(act.origin, act.yaw + a, 4.5f);
                        f.particle("SWEEP_ATTACK", at.x, 2.1f, at.z, 1, 0);
                    }
                }
                if (moment(act, t, LOW_FROM)) {
                    f.sound("entity.player.attack.sweep", pos.x, 0.4f, pos.z, 4f, 0.5f);
                    for (float a = -ARC; a <= ARC; a += 0.4f) {
                        Vector3f at = ahead(act.origin, act.yaw + a, 4.0f);
                        f.particle("SWEEP_ATTACK", at.x, 0.4f, at.z, 1, 0);
                    }
                }
            }
            case "pounce" -> {
                if (moment(act, t, 0.5f)) f.sound("entity.spider.ambient", pos.x, 2, pos.z, 3f, 1.6f);
                if (moment(act, t, 1.0f)) f.sound("entity.phantom.flap", pos.x, 2, pos.z, 4f, 1.2f);
                float k = clamp01((u - 1.0f) / 0.5f);
                pos.set(act.origin.x + (act.aim.x - act.origin.x) * k, 0, act.origin.z + (act.aim.z - act.origin.z) * k);
                height = (float) Math.sin(k * Math.PI) * 3.2f;
                if (moment(act, t, 1.5f)) {
                    f.sound("item.mace.smash_ground", pos.x, 0, pos.z, 4f, 0.6f);
                    FrostKit.thud(f, pos.x, pos.z);
                    chill(f, 7, pos.x, pos.z, 2.6f * size);
                }
            }
            default -> {
            }
        }
    }

    private void cut(Frame f, Vector3f from, float way, float length) {
        for (float d = 1.5f; d < length; d += 1.2f) {
            Vector3f at = ahead(from, way, d);
            f.particle("SNOWFLAKE", at.x, 0.5f, at.z, 6, 0.25f);
            f.particle("CRIT", at.x, 0.8f, at.z, 3, 0.2f);
        }
    }

    // ---- the planted sickles ----

    @Override
    protected void begin(Act act, Frame f) {
        blades = new Tasks.WeakPoints();
        for (int i = 0; i < 2; i++) {
            Vector3f at = local(pos, act.yaw, (i == 0 ? 1 : -1) * TIP_RIGHT * size, TIP_AHEAD * size);
            tips[i][0] = at.x;
            tips[i][1] = at.z;
            blades.add("blade" + i, at.x, 0.8f, at.z, 0.9f, blows());
            shattered[i] = false;
            f.particle("ITEM_SNOWBALL", at.x, 0.4f, at.z, 30, 0.6f);
            f.sound("item.trident.hit_ground", at.x, 0.4f, at.z, 3f, 0.5f);
        }
        nextPulse = now + 50;
        nextDrop = now + 30;
        hurtAt = -1;
    }

    @Override
    protected void work(Act act, int t, Frame f) {
        yaw = act.yaw;
        blades.declare(f);
        if (hurtAt >= 0) {
            for (int i = 0; i < 2; i++) {
                if (shattered[i] || !blades.broken("blade" + i)) continue;
                shattered[i] = true;
                f.sound("block.glass.break", tips[i][0], 1, tips[i][1], 4f, 0.5f);
                f.sound("entity.spider.hurt", pos.x, 3, pos.z, 3f, 0.6f);
                f.particle("ITEM_SNOWBALL", tips[i][0], 1, tips[i][1], 50, 0.8f);
                thaw(f, hurtBy, 12);
            }
            f.sound("block.glass.hit", hurtBy.pos.x, 1, hurtBy.pos.z, 2f, 1.3f);
            f.particle("CRIT", hurtBy.pos.x, 1.2f, hurtBy.pos.z, 8, 0.4f);
            hurtAt = -1;
        }
        if (t >= nextPulse) {
            pulse(act, t, pos.x, pos.z);
            nextPulse = t + Math.round(84 / speed);
        }
        if (t >= nextDrop) {
            Actor who = stage.actors.get((t / 40) % stage.actors.size());
            drop(act, t, who.pos.x, who.pos.z, 1.4f);
            nextDrop = t + Math.round(72 / speed);
        }
    }

    @Override
    protected void struck(String id, Actor by) {
        if (blades != null && blades.strike(id, now)) {
            hurtAt = now;
            hurtBy = by;
        }
    }

    @Override
    protected boolean done() {
        return blades != null && blades.allBroken();
    }

    @Override
    protected Coach jobCoach(Act act, int t, Actor me) {
        return blades == null ? Coach.NONE : blades.coach(me, "Shatter the sickle");
    }

    // ---- blocks ----

    @Override
    protected void pose(Act act, int t, Frame f) {
        float r = act.kind.equals("pounce") && act.set ? ringAfter(seconds(act, t)) : 0;
        ringAt(f, wave, act.aim, r);
        boolean job = working(act, t);
        for (int i = 0; i < 2; i++) {
            if (!job || shattered[i]) f.bone(marks[i]).hide();
            else f.bone(marks[i]).at(tips[i][0], 0, tips[i][1]).rotY(t * 0.07);
        }
    }
}
