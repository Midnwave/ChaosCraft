package com.blockforge.chaoscraft.modes.chain.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/**
 * A serpent of chain that swims under the floor. Its ripple follows you, stops, and it bursts out
 * where you stood, arcing over to crash down ahead. Leave the ripple sideways: it lands where you
 * were heading. Times and reach match the cc_chain_leviathan model's animations.
 */
public class ChainLeviathan extends DodgeScript {
    private static final float UP_RADIUS = 1.8f, DOWN_RADIUS = 2f, LAND = 8.5f;

    private enum Act { RIPPLE, WAIT, BREACH, DEATH }
    private record Phase(Act act, int start, int length) {
        int end() { return start + length; }
    }

    private Bone here, there;
    private final List<Phase> phases = new ArrayList<>();
    private final Vector3f pos = new Vector3f();
    private float yaw = (float) Math.PI, size, speed;
    private String animation = "spawn";
    private int since;

    @Override
    public String model() {
        return "cc_chain_leviathan";
    }

    @Override
    protected void build() {
        size = stage.size();
        speed = stage.speed();
        pos.set(stage.target.pos.x, 0, stage.target.pos.z);
        here = bone().addAll(Shapes.ring("red_concrete", UP_RADIUS * size, 26, 0.22f, 0.08f, 0.06f));
        there = bone().addAll(Shapes.ring("red_concrete", DOWN_RADIUS * size, 28, 0.22f, 0.08f, 0.06f));
        here.parts.forEach(Part::ghost);
        there.parts.forEach(Part::ghost);

        int at = 0;
        int breaches = Math.round(stage.option("breaches"));
        for (int i = 0; i < breaches; i++) {
            at = add(Act.RIPPLE, at, ticks(40));
            // Holds under the floor until the whole warning has been given
            at = add(Act.WAIT, at, Math.max(0, stage.warn() - (ticks(40) - ticks(26)) - ticks(24)));
            at = add(Act.BREACH, at, ticks(84));
        }
        add(Act.DEATH, at, ticks(52));
    }

    private int add(Act act, int start, int length) {
        if (length > 0) phases.add(new Phase(act, start, length));
        return start + length;
    }

    private int ticks(float atNormalSpeed) {
        return Math.max(1, Math.round(atNormalSpeed / speed));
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

    /** Where the arc comes down: ahead of the way it faces. */
    private Vector3f landing() {
        return new Vector3f(pos.x + sin(yaw) * LAND * size, 0, pos.z + cos(yaw) * LAND * size);
    }

    @Override
    protected void frame(int t, Frame f) {
        Phase phase = phase(t);
        int into = t - phase.start();
        switch (phase.act()) {
            case RIPPLE -> {
                play("spawn", phase.start());
                if (into <= ticks(26)) hunt();
                if (into % 5 == 0 && into < ticks(32)) {
                    f.sound("block.deepslate.break", pos.x, 0, pos.z, 2f, 0.5f);
                    f.sound("block.chain.step", pos.x, 0, pos.z, 2f, 0.5f);
                }
                if (into == ticks(26)) f.sound("block.bell.use", pos.x, 1, pos.z, 2f, 0.5f);
            }
            case WAIT -> {
                play("idle", phase.start());
                if (into % 6 == 0) f.sound("block.chain.step", pos.x, 0, pos.z, 2f, 0.6f);
            }
            case BREACH -> breach(into, phase, f);
            case DEATH -> {
                if (into == 0) pos.set(landing());
                play("death", phase.start());
                if (into == ticks(10)) f.sound("entity.ravager.roar", pos.x, 3, pos.z, 3f, 0.5f);
                if (into == ticks(23)) {
                    f.sound("block.chain.break", pos.x, 2, pos.z, 3f, 0.5f);
                    f.sound("entity.iron_golem.death", pos.x, 2, pos.z, 2f, 0.6f);
                    f.particle("CLOUD", pos.x, 1f, pos.z, 40, 1.5f);
                }
            }
        }

        boolean locked = phase.act() == Act.RIPPLE && into >= ticks(26) || phase.act() == Act.WAIT;
        boolean breaching = phase.act() == Act.BREACH;
        Frame.State a = f.bone(here);
        if (locked || breaching && into <= ticks(50)) {
            float pulse = 1 + 0.05f * sin(t * 0.9);
            a.at(pos.x, 0, pos.z).scale(pulse, 1, pulse);
        } else {
            a.hide();
        }
        Frame.State b = f.bone(there);
        if (locked || breaching && into <= ticks(75)) {
            Vector3f land = landing();
            b.at(land.x, 0, land.z);
        } else {
            b.hide();
        }
        f.figure = new Frame.Figure(pos.x, 0, pos.z, yaw, animation, since, speed, size);
    }

    /** Stays under the player, and notes which way they are running. */
    private void hunt() {
        pos.set(stage.target.pos.x, 0, stage.target.pos.z);
        Vector3f going = stage.target.velocity;
        yaw = going.x * going.x + going.z * going.z > 0.004f ? (float) Math.atan2(going.x, going.z) : (float) Math.PI;
    }

    private void breach(int into, Phase phase, Frame f) {
        play("breach", phase.start());
        Vector3f land = landing();
        if (into >= ticks(24) && into <= ticks(50)) f.hit(new Hit.Circle(pos.x, pos.z, UP_RADIUS * size, 0, 3.5f * size));
        if (into >= ticks(56) && into <= ticks(75)) {
            f.hit(new Hit.Circle(land.x, land.z, DOWN_RADIUS * size, 0, 3f * size));
        }
        if (into == ticks(24)) {
            f.sound("entity.generic.explode", pos.x, 0, pos.z, 2f, 0.6f);
            f.sound("entity.ravager.roar", pos.x, 2, pos.z, 3f, 0.6f);
            f.particle("CLOUD", pos.x, 0.4f, pos.z, 40, 1.4f);
            f.particle("LARGE_SMOKE", pos.x, 0.4f, pos.z, 20, 1f);
        }
        if (into == ticks(56)) {
            f.sound("entity.generic.explode", land.x, 0, land.z, 2f, 0.5f);
            f.sound("block.anvil.land", land.x, 0, land.z, 2f, 0.5f);
            f.particle("EXPLOSION", land.x, 0.5f, land.z, 6, 1.2f);
            f.particle("CLOUD", land.x, 0.3f, land.z, 40, 1.6f);
        }
    }

    private void play(String name, int from) {
        animation = name;
        since = from;
    }

    @Override
    public Coach coach(int t, Actor me) {
        Phase phase = phase(t);
        int into = t - phase.start();
        boolean locked = phase.act() == Act.RIPPLE && into > ticks(26) || phase.act() == Act.WAIT;
        boolean breaching = phase.act() == Act.BREACH;
        if (locked || breaching && into <= ticks(75)) {
            Vector3f land = landing();
            boolean underfoot = (locked || into <= ticks(50)) && me.distanceXZ(pos.x, pos.z) < UP_RADIUS * size + 0.8f;
            boolean underArc = me.distanceXZ(land.x, land.z) < DOWN_RADIUS * size + 0.8f;
            if (underfoot || underArc) {
                // Straight sideways from the line it will fly along clears both places
                float sideX = cos(yaw), sideZ = -sin(yaw);
                float aheadX = sin(yaw), aheadZ = cos(yaw);
                float dx = me.pos.x - pos.x, dz = me.pos.z - pos.z;
                float side = dx * sideX + dz * sideZ >= 0 ? 1 : -1;
                float along = dx * aheadX + dz * aheadZ;
                float out = Math.max(UP_RADIUS, DOWN_RADIUS) * size + 1.2f;
                return Coach.run(pos.x + aheadX * along + sideX * side * out,
                        pos.z + aheadZ * along + sideZ * side * out, "Get off it sideways!");
            }
            return Coach.go(me.pos.x, me.pos.z, "Stay clear of the red rings");
        }
        if (phase.act() == Act.DEATH) return Coach.NONE;
        return new Coach(null, null, false, false, false, "Something is swimming under the floor");
    }
}
