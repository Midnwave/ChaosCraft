package com.blockforge.chaoscraft.modes.freezingice.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;
import org.joml.Vector3f;

import java.util.List;

/**
 * A heron as tall as a house. It stabs three times, drags its beak round the ice and back (jump it), and
 * beats the wind down the yard in lanes, then in the lanes between. When it draws up one leg to gather
 * the cold, stand on the warm spring that opens until it is fully open and the steam topples it.
 * Times match the cc_fi_frost_heron model's animations.
 */
public class Longshanks extends FiBoss {
    private static final float VENT = 2.2f;
    /** Where the beak strikes: {to its right, ahead}, as the jab animation puts it. */
    private static final float[][] STABS = {{0, 3.65f}, {2.65f, 2.65f}, {-2.65f, 2.65f}};
    private static final float[] STAB_AT = {1.1f, 1.6f, 2.1f};

    private Tasks.Charge spring;
    private boolean standing;
    private int nextDrop, nextPulse;
    private Bone vent, plume;

    @Override
    public String model() {
        return "cc_fi_frost_heron";
    }

    @Override
    protected List<Move> moves() {
        return List.of(new Move("jab", 1.1f, 3.0f), new Move("sweep", 1.1f, 3.1f), new Move("gale", 1.2f, 3.0f));
    }

    @Override
    protected float jobSeconds() {
        return 16;
    }

    @Override
    protected int jobFloor() {
        return 100 + holdTicks() * 2;
    }

    private int holdTicks() {
        return Math.round(stage.option("hold-seconds") * 20);
    }

    @Override
    protected String task() {
        return "Stand on the warm spring until it bursts!";
    }

    @Override
    protected void blocks() {
        vent = bone();
        FrostKit.ring(vent, "orange_concrete", VENT, 26, 0.22f, 0.12f, 0.06f);
        FrostKit.ring(vent, "magma_block", VENT * 0.55f, 16, 0.3f, 0.06f, 0.04f);
        for (int i = 0; i < 6; i++) {
            double a = Math.PI * 2 * i / 6;
            FrostKit.boulder(vent, (float) Math.sin(a) * (VENT + 0.35f), (float) Math.cos(a) * (VENT + 0.35f), 0.24f,
                    0.3f);
        }
        // How full it is
        plume = bone();
        FrostKit.box(plume, "white_stained_glass", 0, 0.5f, 0, 0.7f, 1, 0.7f);
        FrostKit.box(plume, "sea_lantern", 0, 1.05f, 0, 0.35f, 0.1f, 0.35f);
    }

    @Override
    protected Vector3f spot(Act act) {
        return switch (act.kind) {
            case "jab" -> beside(3.65f);
            case "sweep" -> beside(3.4f);
            case "gale" -> beside(7.0f);
            default -> super.spot(act);
        };
    }

    private Vector3f stab(Act act, int i) {
        return local(act.origin, act.yaw, STABS[i][0] * size, STABS[i][1] * size);
    }

    /** The slice of the ice its beak drags through in one tick. */
    private Hit.Sector drag(Act act, float u, float from, float to, float start, float finish) {
        if (u < from || u > to + speed / 20) return null;
        float a = clamp01((u - speed / 20 - from) / (to - from)), b = clamp01((u - from) / (to - from));
        if (b - a < 0.001f) return null;
        float one = act.yaw + start + (finish - start) * a, two = act.yaw + start + (finish - start) * b;
        return new Hit.Sector(act.origin.x, act.origin.z, 1.4f, 4.9f * size, Math.min(one, two) - 0.06f,
                Math.max(one, two) + 0.06f, 0, 0.6f);
    }

    private void lanes(Act act, List<Hit> hits, float... offsets) {
        for (float offset : offsets) {
            Vector3f start = local(act.origin, act.yaw, offset, 0.5f);
            hits.add(strip(start, act.yaw, 0, 15, 2.2f));
        }
    }

    @Override
    protected void hazards(Act act, int t, float u, List<Hit> hits) {
        switch (act.kind) {
            case "jab" -> {
                for (int i = 0; i < 3; i++) {
                    if (!during(act, t, STAB_AT[i], STAB_AT[i] + 0.15f)) continue;
                    Vector3f at = stab(act, i);
                    hits.add(new Hit.Circle(at.x, at.z, 1.35f * size, 0, 2.6f));
                }
            }
            case "sweep" -> {
                Hit.Sector first = drag(act, u, 1.1f, 1.4f, -1.45f, 1.45f);
                if (first != null) hits.add(first);
                Hit.Sector second = drag(act, u, 2.2f, 2.5f, 1.45f, -1.45f);
                if (second != null) hits.add(second);
            }
            case "gale" -> {
                if (during(act, t, 1.2f, 1.4f)) lanes(act, hits, -4.4f, 0, 4.4f);
                if (during(act, t, 2.0f, 2.2f)) lanes(act, hits, -2.2f, 2.2f);
            }
            default -> {
            }
        }
    }

    private void wind(Act act, Frame f, float... offsets) {
        f.sound("entity.breeze.wind_burst", pos.x, 3, pos.z, 4f, 0.5f);
        f.sound("entity.phantom.flap", pos.x, 3, pos.z, 4f, 0.5f);
        for (float offset : offsets) {
            for (float d = 2; d < 15; d += 1.6f) {
                Vector3f at = local(act.origin, act.yaw, offset, d);
                if (Math.hypot(at.x, at.z) > YARD + 1) continue;
                f.particle("SNOWFLAKE", at.x, 1, at.z, 6, 0.7f);
                f.particle("CLOUD", at.x, 1.4f, at.z, 1, 0.2f);
            }
        }
    }

    @Override
    protected void attack(Act act, int t, float u, Frame f) {
        switch (act.kind) {
            case "jab" -> {
                if (moment(act, t, 0.4f)) f.sound("entity.parrot.imitate.phantom", pos.x, 4, pos.z, 4f, 0.5f);
                for (int i = 0; i < 3; i++) {
                    if (!moment(act, t, STAB_AT[i])) continue;
                    Vector3f at = stab(act, i);
                    f.sound("item.trident.hit_ground", at.x, 0.5f, at.z, 4f, 0.6f);
                    f.sound("block.glass.break", at.x, 0.5f, at.z, 3f, 0.7f);
                    f.particle("ITEM_SNOWBALL", at.x, 0.3f, at.z, 24, 0.9f);
                    f.particle("CRIT", at.x, 0.6f, at.z, 14, 0.6f);
                    chill(f, 4, at.x, at.z, 1.35f * size);
                }
            }
            case "sweep" -> {
                if (moment(act, t, 0.5f)) f.sound("entity.phantom.ambient", pos.x, 3, pos.z, 3f, 1.2f);
                for (int i = 0; i < 2; i++) {
                    float from = i == 0 ? 1.1f : 2.2f;
                    if (moment(act, t, from)) f.sound("entity.player.attack.sweep", pos.x, 0.5f, pos.z, 4f, 0.5f);
                    if (u < from || u > from + 0.3f) continue;
                    float k = (u - from) / 0.3f;
                    float way = act.yaw + (i == 0 ? -1.45f + 2.9f * k : 1.45f - 2.9f * k);
                    Vector3f at = ahead(act.origin, way, 4.0f * size);
                    f.particle("ITEM_SNOWBALL", at.x, 0.3f, at.z, 12, 0.5f);
                    f.particle("SWEEP_ATTACK", at.x, 0.4f, at.z, 1, 0);
                }
            }
            case "gale" -> {
                if (moment(act, t, 0.6f)) f.sound("entity.phantom.flap", pos.x, 3, pos.z, 4f, 0.7f);
                if (moment(act, t, 1.2f)) wind(act, f, -4.4f, 0, 4.4f);
                if (moment(act, t, 2.0f)) wind(act, f, -2.2f, 2.2f);
            }
            default -> {
            }
        }
    }

    // ---- the warm spring ----

    @Override
    protected void begin(Act act, Frame f) {
        float way = heading(new Vector3f(), stage.target.pos);
        // It opens off to one side of whoever it is after, so there is ground to cross
        way += stage.random.nextBoolean() ? 1.3f : -1.3f;
        Vector3f at = ahead(new Vector3f(), way, 6.0f);
        spring = new Tasks.Charge(at.x, at.z, VENT, holdTicks());
        standing = false;
        nextDrop = now + 55;
        nextPulse = now + 80;
        f.particle("CAMPFIRE_COSY_SMOKE", at.x, 0.4f, at.z, 10, 0.6f);
        f.sound("block.lava.pop", at.x, 0.4f, at.z, 4f, 0.6f);
    }

    @Override
    protected void work(Act act, int t, Frame f) {
        standing = spring.update(stage.actors);
        if (t % 4 == 0) f.particle("CLOUD", spring.x, 0.3f, spring.z, 2, 0.8f);
        if (standing) {
            if (t % 10 == 0) {
                f.sound("block.lava.pop", spring.x, 0.4f, spring.z, 2f, 0.7f + spring.fraction());
                f.particle("SMALL_FLAME", spring.x, 0.3f, spring.z, 8, 1.2f);
            }
            if (t % 15 == 0) {
                for (Actor actor : stage.actors) {
                    if (actor.distanceXZ(spring.x, spring.z) <= VENT) thaw(f, actor, 3);
                }
            }
        }
        if (spring.full()) {
            for (int i = 0; i < 5; i++) {
                f.particle("CLOUD", spring.x, 0.5f + i, spring.z, 25, 0.8f);
            }
            f.sound("block.fire.extinguish", spring.x, 1, spring.z, 4f, 0.5f);
            f.sound("entity.phantom.hurt", pos.x, 4, pos.z, 4f, 0.5f);
        }
        if (t >= nextDrop) {
            Actor who = stage.actors.get((t / 30) % stage.actors.size());
            drop(act, t, who.pos.x, who.pos.z, 1.2f);
            nextDrop = t + Math.round(70 / speed);
        }
        if (t >= nextPulse) {
            pulse(act, t, pos.x, pos.z);
            nextPulse = t + Math.round(96 / speed);
        }
    }

    @Override
    protected boolean done() {
        return spring != null && spring.full();
    }

    @Override
    protected Coach jobCoach(Act act, int t, Actor me) {
        return spring == null || done() ? Coach.NONE : spring.coach("Stand on the warm spring");
    }

    // ---- blocks ----

    @Override
    protected void pose(Act act, int t, Frame f) {
        if (working(act, t) && spring != null) {
            f.bone(vent).at(spring.x, 0, spring.z).rotY(standing ? t * 0.05 : 0);
            f.bone(plume).at(spring.x, 0, spring.z).scale(1, 0.1f + 3.4f * spring.fraction(), 1);
        } else {
            f.bone(vent).hide();
            f.bone(plume).hide();
        }
    }
}
