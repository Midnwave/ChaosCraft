package com.blockforge.chaoscraft.modes.chain.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/**
 * A gate golem with a furnace heart, in a chained-off yard. It hauls one fist, or both, up on chains
 * and drops them: get out of the red circle, then jump the ring that sweeps the whole yard. Times and
 * reach match the cc_portcullis_colossus model's animations.
 */
public class PortcullisColossus extends DodgeScript {
    private static final float WIDTH = 0.9f;
    private static final int SEGMENTS = 32;
    private static final float YARD = 8.5f, FEET = 2f;

    private enum Act { ASSEMBLE, IDLE, WARN, SLAM, DEATH }
    private enum Fist { NONE, RIGHT, LEFT, BOTH }
    private record Phase(Act act, Fist fist, int start, int length) {
        int end() { return start + length; }
    }

    /** One kind of slam, in blocks to its own right and front, as the model swings it. */
    private record Slam(String animation, int impact, int last, int length, float[] fists, float fistRadius,
                        float ringRight, float ringForward, float ringFrom, float ringTo, int ringStart) {}

    private static final Slam RIGHT = new Slam("slam_right", 28, 33, 56, new float[]{2.125f}, 1.8f,
            2.125f, 2.875f, 1.4f, 12.5f, 29);
    private static final Slam LEFT = new Slam("slam_left", 28, 33, 56, new float[]{-2.125f}, 1.8f,
            -2.125f, 2.875f, 1.4f, 12.5f, 29);
    private static final Slam BOTH = new Slam("slam_both", 34, 39, 64, new float[]{1.6f, -1.6f}, 1.6f,
            0f, 2.9f, 2.5f, 13f, 35);

    private Bone markA, markB;
    private final Bone[] wave = new Bone[SEGMENTS];
    private final List<Phase> phases = new ArrayList<>();
    private final Vector3f pos = new Vector3f();
    private float yaw = (float) Math.PI, size, speed;
    private String animation = "spawn";
    private int since;

    @Override
    public String model() {
        return "cc_portcullis_colossus";
    }

    @Override
    protected void build() {
        size = stage.size();
        speed = stage.speed();
        pos.set(0, 0, 5 * size);
        markA = bone().addAll(Shapes.ring("red_concrete", RIGHT.fistRadius() * size, 26, 0.22f, 0.08f, 0.06f));
        markB = bone().addAll(Shapes.ring("red_concrete", RIGHT.fistRadius() * size, 26, 0.22f, 0.08f, 0.06f));
        markA.parts.forEach(Part::ghost);
        markB.parts.forEach(Part::ghost);
        for (int i = 0; i < SEGMENTS; i++) {
            wave[i] = bone();
            wave[i].add(Part.box("orange_concrete", 0, 0, 0, 0.3f, 0.45f, 1).ghost().glow(0xF06D05));
        }

        int slams = Math.round(stage.option("slams"));
        int at = add(Act.ASSEMBLE, Fist.NONE, 0, ticks(50));
        for (int i = 0; i < slams; i++) {
            Fist fist = i == slams - 1 && slams > 1 ? Fist.BOTH : stage.random.nextBoolean() ? Fist.RIGHT : Fist.LEFT;
            Slam slam = slam(fist);
            at = add(Act.IDLE, fist, at, 30);
            at = add(Act.WARN, fist, at, Math.max(0, stage.warn() - ticks(slam.impact())));
            at = add(Act.SLAM, fist, at, Math.max(ticks(slam.length()), ticks(slam.ringStart()) + ringTicks(slam) + 6));
        }
        add(Act.DEATH, Fist.NONE, at, ticks(56));
        rail(Fence.ring(0, 0, FEET * size, YARD * size));
    }

    @Override
    public Fence fence(int t) {
        return phase(t).act() == Act.DEATH ? null : Fence.ring(pos.x, pos.z, FEET * size, YARD * size);
    }

    private static Slam slam(Fist fist) {
        return fist == Fist.RIGHT ? RIGHT : fist == Fist.LEFT ? LEFT : BOTH;
    }

    private int add(Act act, Fist fist, int start, int length) {
        if (length > 0) phases.add(new Phase(act, fist, start, length));
        return start + length;
    }

    private int ticks(float atNormalSpeed) {
        return Math.max(1, Math.round(atNormalSpeed / speed));
    }

    /** Blocks per tick. Never slower than normal, or nobody could jump over it. */
    private float waveSpeed() {
        return 0.35f * Math.max(1, speed);
    }

    private int ringTicks(Slam slam) {
        return (int) Math.ceil((slam.ringTo() - slam.ringFrom()) * size / waveSpeed());
    }

    private Phase phase(int t) {
        for (Phase phase : phases) {
            if (t < phase.end()) return phase;
        }
        return phases.getLast();
    }

    @Override
    public int duration() {
        return phases.getLast().end();
    }

    private Vector3f local(float right, float forward) {
        float x = -right * size, z = forward * size;
        return new Vector3f(pos.x + x * cos(yaw) + z * sin(yaw), 0, pos.z - x * sin(yaw) + z * cos(yaw));
    }

    /** The shockwave at one tick of the fight, or null when there is none. */
    private Hit.Ring ring(Phase phase, int t) {
        if (phase.act() != Act.SLAM) return null;
        Slam slam = slam(phase.fist());
        int into = t - phase.start() - ticks(slam.ringStart());
        if (into < 0 || into > ringTicks(slam)) return null;
        Vector3f centre = local(slam.ringRight(), slam.ringForward());
        float radius = Math.min(slam.ringTo() * size, slam.ringFrom() * size + waveSpeed() * into);
        return new Hit.Ring(centre.x, centre.z, radius, WIDTH, 0, Math.min(0.7f, 0.6f * size));
    }

    @Override
    protected void frame(int t, Frame f) {
        Phase phase = phase(t);
        int into = t - phase.start();
        switch (phase.act()) {
            case ASSEMBLE -> {
                face(Fist.BOTH, 180);
                play("spawn", phase.start());
                if (into == ticks(2)) {
                    f.sound("entity.warden.emerge", pos.x, 1, pos.z, 2f, 0.6f);
                    f.particle("LARGE_SMOKE", pos.x, 0.4f, pos.z, 30, 2f);
                }
                if (into == ticks(20)) f.sound("block.anvil.land", pos.x, 2, pos.z, 2f, 0.5f);
                if (into == ticks(32)) {
                    Vector3f heart = local(0, 0.3f);
                    f.sound("item.firecharge.use", heart.x, 3.75f * size, heart.z, 2f, 0.5f);
                    f.particle("FLAME", heart.x, 3.75f * size, heart.z, 30, 0.6f);
                }
                if (into == ticks(44)) f.sound("entity.warden.roar", pos.x, 5, pos.z, 2.5f, 0.7f);
            }
            case IDLE -> {
                face(phase.fist(), 6);
                play("idle", phase.start());
                if (into % 20 == 0) f.sound("block.chain.step", pos.x, 3, pos.z, 1.5f, 0.5f);
            }
            case WARN -> {
                play("idle", phase.start());
                if (into == 0) f.sound("block.bell.use", pos.x, 4, pos.z, 2.5f, 0.6f);
            }
            case SLAM -> strike(into, phase, f);
            case DEATH -> {
                play("death", phase.start());
                if (into == ticks(8)) f.sound("entity.warden.death", pos.x, 4, pos.z, 2f, 0.8f);
                if (into == ticks(24)) {
                    f.sound("block.fire.extinguish", pos.x, 3, pos.z, 2f, 0.6f);
                    f.particle("FLAME", pos.x, 3.75f * size, pos.z, 25, 1f);
                }
                if (into == ticks(39)) {
                    f.sound("entity.iron_golem.death", pos.x, 1, pos.z, 2.5f, 0.5f);
                    f.sound("block.chain.break", pos.x, 1, pos.z, 2.5f, 0.5f);
                    f.particle("CLOUD", pos.x, 0.6f, pos.z, 50, 2.2f);
                }
            }
        }
        marks(t, phase, f);
        f.figure = new Frame.Figure(pos.x, 0, pos.z, yaw, animation, since, speed, size);
    }

    private void play(String name, int from) {
        animation = name;
        since = from;
    }

    /** Turns, at most so many degrees, until the fist it is about to use points at its target. */
    private void face(Fist fist, float degrees) {
        Slam slam = slam(fist);
        double shoulder = Math.atan2(-slam.ringRight(), slam.ringForward());
        float wanted = (float) (Math.atan2(stage.target.pos.x - pos.x, stage.target.pos.z - pos.z) - shoulder);
        float most = (float) Math.toRadians(degrees);
        yaw = wrap(yaw + Math.max(-most, Math.min(most, wrap(wanted - yaw))));
    }

    private void strike(int into, Phase phase, Frame f) {
        Slam slam = slam(phase.fist());
        play(slam.animation(), phase.start());
        // The wave goes first in the list, so it keeps its place from one tick to the next
        Hit.Ring ring = ring(phase, phase.start() + into);
        if (ring != null) f.hit(ring);
        for (float right : slam.fists()) {
            Vector3f spot = local(right, right == 0 ? slam.ringForward() : 2.875f);
            if (into >= ticks(slam.impact()) && into <= ticks(slam.last())) {
                f.hit(new Hit.Circle(spot.x, spot.z, slam.fistRadius() * size, 0, 3f * size));
            }
            if (into == ticks(slam.impact())) {
                f.sound("entity.generic.explode", spot.x, 0, spot.z, 2f, 0.6f);
                f.sound("block.anvil.land", spot.x, 0, spot.z, 2f, 0.5f);
                f.particle("EXPLOSION", spot.x, 0.5f, spot.z, 5, 1f);
                f.particle("CLOUD", spot.x, 0.3f, spot.z, 25, 1.3f);
            }
        }
        if (into == ticks(6)) f.sound("block.chain.place", pos.x, 4, pos.z, 2.5f, 0.5f);
    }

    private void marks(int t, Phase phase, Frame f) {
        boolean showing = false;
        Slam slam = null;
        if (phase.act() == Act.WARN || phase.act() == Act.SLAM) {
            slam = slam(phase.fist());
            showing = phase.act() == Act.WARN || t - phase.start() <= ticks(slam.last());
        }
        Bone[] marks = {markA, markB};
        for (int i = 0; i < marks.length; i++) {
            Frame.State state = f.bone(marks[i]);
            if (showing && i < slam.fists().length) {
                Vector3f spot = local(slam.fists()[i], 2.875f);
                float fit = slam.fistRadius() / RIGHT.fistRadius() * (1 + 0.04f * sin(t * 0.8));
                state.at(spot.x, 0, spot.z).scale(fit, 1, fit);
            } else {
                state.hide();
            }
        }

        Hit.Ring ring = ring(phase, t);
        for (int i = 0; i < SEGMENTS; i++) {
            Frame.State state = f.bone(wave[i]);
            if (ring == null) {
                state.hide();
                continue;
            }
            float a = (float) (2 * Math.PI * i / SEGMENTS);
            float length = (float) (2 * Math.PI * ring.radius() / SEGMENTS) * 1.05f;
            state.at(ring.x() + sin(a) * ring.radius(), 0.24f, ring.z() + cos(a) * ring.radius())
                    .rotY(a + Math.PI / 2).scale(1, 1, length);
        }
        if (ring != null && t % 3 == 0) {
            f.dust(0xFF8800, ring.x(), 0.3f, ring.z(), 10, ring.radius() * 0.6f, 1.2f);
        }
    }

    @Override
    public Coach coach(int t, Actor me) {
        Phase phase = phase(t);
        if (phase.act() != Act.WARN && phase.act() != Act.SLAM) {
            return new Coach(null, null, false, false, false, "Watch which fist it lifts");
        }
        Slam slam = slam(phase.fist());
        int into = t - phase.start();

        // The wave: stand your ground while it is close, and jump just before it arrives
        boolean close = false, jump = false;
        Actor standing = new Actor(me.id);
        standing.pos.set(me.pos.x, 0, me.pos.z);
        for (int ahead = 0; ahead <= 6; ahead++) {
            Hit.Ring ring = ring(phase, t + ahead);
            if (ring == null || !HitMath.touches(ring, ring(phase, t + ahead - 1), standing, List.of())) continue;
            close = true;
            if (ahead <= 2) jump = me.air <= 0.001f;
        }

        boolean falling = phase.act() == Act.WARN || into <= ticks(slam.last());
        if (falling) {
            for (float right : slam.fists()) {
                Vector3f spot = local(right, 2.875f);
                float radius = slam.fistRadius() * size;
                float away = me.distanceXZ(spot.x, spot.z);
                if (away > radius + 0.6f) continue;
                if (slam.fists().length > 1) {
                    // Between two fists the only way out is back, away from it
                    float aheadX = sin(yaw), aheadZ = cos(yaw);
                    float along = (me.pos.x - pos.x) * aheadX + (me.pos.z - pos.z) * aheadZ;
                    float more = 2.875f * size + radius + 1f - along;
                    return Coach.run(me.pos.x + aheadX * more, me.pos.z + aheadZ * more, "Back out of the circles!");
                }
                float x = me.pos.x - spot.x, z = me.pos.z - spot.z;
                if (away < 0.3f) {
                    x = sin(yaw);
                    z = cos(yaw);
                    away = 1;
                }
                float toX = spot.x + x / away * (radius + 1f), toZ = spot.z + z / away * (radius + 1f);
                // Never back in toward its feet, where the chain will not let you go
                if (Math.hypot(toX - pos.x, toZ - pos.z) < FEET * size + 0.6f) {
                    float ox = spot.x - pos.x, oz = spot.z - pos.z;
                    float length = (float) Math.sqrt(ox * ox + oz * oz);
                    toX = spot.x + ox / length * (radius + 1f);
                    toZ = spot.z + oz / length * (radius + 1f);
                }
                return Coach.run(toX, toZ, "Get out of the red circle!");
            }
        }
        if (close) return new Coach(null, null, jump, false, false, "Jump the wave!");
        return Coach.go(me.pos.x, me.pos.z, "Stay out of the circle, ready to jump");
    }
}
