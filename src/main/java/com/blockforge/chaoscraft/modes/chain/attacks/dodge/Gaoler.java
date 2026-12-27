package com.blockforge.chaoscraft.modes.chain.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * The jailer mini-boss. It keeps you on a short chain, so you fight inside the reach of its ring of
 * keys: low (jump it), high (sneak under it), sometimes two in a row, or a slam (get out of the red
 * circle). A slam shakes a key loose while it is stunned: grab it to lose a shackle. Times and reach
 * match the cc_gaoler model's animations.
 */
public class Gaoler extends DodgeScript {
    private static final float STOP = 3f;
    private static final float REACH_NEAR = 1.3f, REACH_FAR = 4.2f;
    private static final float SWEEP = (float) Math.toRadians(100);
    private static final float SLAM_RADIUS = 2f;
    /** The chain it has you on: no closer than under its arm, no further than its keys reach. */
    private static final float CHAIN_NEAR = 1.6f, CHAIN_FAR = 4.4f;

    private enum Act { SPAWN, WALK, WARN, STRIKE, STUNNED, DEATH }
    private enum Swing { NONE, LOW, HIGH, SLAM }
    private record Phase(Act act, Swing swing, int start, int length) {
        int end() { return start + length; }
    }

    private Bone lowArc, highArc, lowBeam, highBeam, slamMark, keyBone;
    private final List<Phase> phases = new ArrayList<>();
    private final Vector3f pos = new Vector3f();
    private float yaw, size, speed;
    private String animation = "spawn";
    private int since;
    /** Where the key it shook loose lies, or null. */
    private Vector3f keySpot;

    @Override
    public String model() {
        return "cc_gaoler";
    }

    @Override
    protected void build() {
        // Heights are fixed by jumping and sneaking, so the Gaoler only grows a little
        size = Math.max(0.9f, Math.min(1.1f, stage.size()));
        speed = stage.speed();
        pos.set(0, 0, 3.6f);
        yaw = (float) Math.PI;

        lowArc = bone();
        arc(lowArc, "orange_concrete", REACH_FAR * size, 0.06f);
        arc(lowArc, "orange_concrete", REACH_NEAR * size, 0.06f);
        highArc = bone();
        arc(highArc, "purple_concrete", REACH_FAR * size, 0.06f);
        arc(highArc, "purple_concrete", REACH_NEAR * size, 0.06f);
        // Glass at head height shows where the high swing passes
        for (int i = -3; i <= 3; i++) {
            float a = SWEEP * i / 3.2f;
            float r = 3.4f * size;
            highArc.add(Part.box("purple_stained_glass", sin(a) * r, 1.95f, cos(a) * r, 0.7f, 0.12f, 0.12f)
                    .rotY(a).ghost());
        }
        lowBeam = beam("orange_concrete", 0.35f, 0xF06D05);
        highBeam = beam("purple_concrete", 1.95f, 0xAA44FF);
        slamMark = bone().addAll(Shapes.ring("red_concrete", SLAM_RADIUS * size, 28, 0.22f, 0.08f, 0.06f));
        slamMark.parts.forEach(Part::ghost);
        keyBone = bone();
        keyBone.add(Part.box("gold_block", 0, 0, 0, 0.14f, 0.6f, 0.14f).glow(0xFFD700).ghost());
        keyBone.add(Part.box("gold_block", 0.16f, -0.2f, 0, 0.22f, 0.1f, 0.1f).ghost());
        keyBone.add(Part.box("gold_block", 0.13f, -0.05f, 0, 0.16f, 0.1f, 0.1f).ghost());
        for (int i = 0; i < 8; i++) {
            double a = 2 * Math.PI * i / 8;
            keyBone.add(Part.box("gold_block", cos(a) * 0.2f, 0.46f + sin(a) * 0.2f, 0, 0.11f, 0.17f, 0.11f)
                    .rotZ(a).ghost());
        }
        plan();
        rail(Fence.ring(0, 0, CHAIN_NEAR * size, CHAIN_FAR * size));
    }

    @Override
    public Fence fence(int t) {
        return phase(t).act() == Act.DEATH ? null : Fence.ring(pos.x, pos.z, CHAIN_NEAR * size, CHAIN_FAR * size);
    }

    private void arc(Bone bone, String block, float radius, float y) {
        int pieces = 14;
        float length = radius * 2 * SWEEP / pieces * 1.05f;
        for (int i = 0; i < pieces; i++) {
            float a = -SWEEP + 2 * SWEEP * (i + 0.5f) / pieces;
            bone.add(Part.box(block, sin(a) * radius, y, cos(a) * radius, length, 0.08f, 0.16f).rotY(a).ghost());
        }
    }

    /** The bright bar that sweeps exactly where the keys are. */
    private Bone beam(String block, float y, int colour) {
        Bone bone = bone();
        float length = (REACH_FAR - REACH_NEAR) * size;
        bone.add(Part.box(block, 0, y, REACH_NEAR * size + length / 2, 0.14f, 0.1f, length).glow(colour).ghost());
        return bone;
    }

    private void plan() {
        int count = Math.round(stage.option("attacks"));
        List<Swing> swings = new ArrayList<>();
        if (count >= 3) Collections.addAll(swings, Swing.LOW, Swing.HIGH, Swing.SLAM);
        Swing[] all = {Swing.LOW, Swing.HIGH, Swing.SLAM};
        while (swings.size() < count) swings.add(all[stage.random.nextInt(all.length)]);
        Collections.shuffle(swings, stage.random);
        // It ends on a slam, so there is a key to grab before it falls
        int slam = swings.lastIndexOf(Swing.SLAM);
        if (slam >= 0) Collections.swap(swings, slam, swings.size() - 1);

        int at = add(Act.SPAWN, Swing.NONE, 0, ticks(48));
        for (int i = 0; i < swings.size(); i++) {
            Swing swing = swings.get(i);
            // Two swings often come one straight after the other
            boolean combo = i > 0 && swing != Swing.SLAM && swings.get(i - 1) != Swing.SLAM
                    && stage.random.nextFloat() < 0.6f;
            at = add(Act.WALK, swing, at, i == 0 ? 30 : combo ? 3 : 22);
            at = add(Act.WARN, swing, at, Math.max(0, stage.warn() - ticks(swing == Swing.SLAM ? 28 : 24)));
            at = add(Act.STRIKE, swing, at, ticks(swing == Swing.SLAM ? 56 : 48));
            if (swing == Swing.SLAM) at = add(Act.STUNNED, swing, at, 40);
        }
        add(Act.DEATH, Swing.NONE, at, ticks(56));
    }

    private int add(Act act, Swing swing, int start, int length) {
        if (length > 0) phases.add(new Phase(act, swing, start, length));
        return start + length;
    }

    /** Ticks an animation moment takes at the current speed. */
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

    @Override
    protected void frame(int t, Frame f) {
        Phase phase = phase(t);
        int into = t - phase.start();
        switch (phase.act()) {
            case SPAWN -> {
                face(stage.target.pos, 7);
                play("spawn", phase.start());
                if (into == ticks(7)) {
                    f.sound("entity.warden.emerge", pos.x, 1, pos.z, 1.5f, 1.2f);
                    f.particle("LARGE_SMOKE", pos.x, 0.3f, pos.z, 20, 0.8f);
                }
                if (into == ticks(35)) f.sound("entity.ravager.roar", pos.x, 3, pos.z, 2.5f, 0.7f);
            }
            case WALK -> walk(t, f);
            case WARN -> {
                play("idle", phase.start());
                if (into == 0) warning(f, phase.swing());
            }
            case STRIKE -> strike(into, phase, f);
            case STUNNED -> {
                play("stunned", phase.start());
                if (into % 14 == 0) f.sound("block.chain.step", pos.x, 2, pos.z, 1.5f, 0.6f);
                if (into % 5 == 0) f.particle("CRIT", pos.x, 3.2f * size, pos.z, 4, 0.5f);
            }
            case DEATH -> {
                play("death", phase.start());
                if (into == 0) f.sound("entity.ravager.death", pos.x, 2, pos.z, 2f, 0.6f);
                if (into == ticks(43)) {
                    f.sound("block.anvil.land", pos.x, 0, pos.z, 1.5f, 0.6f);
                    f.sound("block.chain.break", pos.x, 0, pos.z, 2f, 0.5f);
                    f.particle("CLOUD", pos.x, 0.3f, pos.z, 30, 0.9f);
                }
                if (into >= ticks(52)) keySpot = null;
            }
        }
        telegraph(t, phase, f);
        f.figure = new Frame.Figure(pos.x, pos.y, pos.z, yaw, animation, since, speed, size);
    }

    private void play(String name, int from) {
        animation = name;
        since = from;
    }

    /** Turns toward a point, at most so many degrees. */
    private void face(Vector3f point, float degrees) {
        float wanted = (float) Math.atan2(point.x - pos.x, point.z - pos.z);
        float most = (float) Math.toRadians(degrees);
        yaw = wrap(yaw + Math.max(-most, Math.min(most, wrap(wanted - yaw))));
    }

    private void walk(int t, Frame f) {
        face(stage.target.pos, 12);
        float away = stage.target.distanceXZ(pos.x, pos.z) - STOP * size;
        if (away > 0.05f) {
            float step = Math.min(stage.option("walk-speed") * speed, away);
            pos.x += sin(yaw) * step;
            pos.z += cos(yaw) * step;
            if (!animation.equals("walk")) play("walk", t);
            if (t % 10 == 0) {
                f.sound("entity.iron_golem.step", pos.x, 0, pos.z, 1.5f, 0.6f);
                f.sound("block.chain.step", pos.x, 1, pos.z, 1.5f, 0.8f);
            }
        } else if (!animation.equals("idle")) {
            play("idle", t);
        }
    }

    /** It squares up to the player and says what is coming. */
    private void warning(Frame f, Swing swing) {
        face(stage.target.pos, 180);
        switch (swing) {
            case LOW -> f.sound("block.note_block.bass", pos.x, 2, pos.z, 2f, 0.5f);
            case HIGH -> f.sound("block.note_block.pling", pos.x, 2, pos.z, 2f, 1.8f);
            default -> f.sound("entity.ravager.ambient", pos.x, 2, pos.z, 2f, 0.6f);
        }
        f.sound("block.chain.place", pos.x, 2, pos.z, 2f, 0.6f);
    }

    private void strike(int into, Phase phase, Frame f) {
        Swing swing = phase.swing();
        if (into == 0 && stage.warn() <= ticks(swing == Swing.SLAM ? 28 : 24)) warning(f, swing);
        play(swing == Swing.LOW ? "swing_low" : swing == Swing.HIGH ? "swing_high" : "slam", phase.start());
        if (swing == Swing.SLAM) {
            Vector3f mark = slamSpot();
            if (into >= ticks(28) && into <= ticks(33)) {
                f.hit(new Hit.Circle(mark.x, mark.z, SLAM_RADIUS * size, 0, 2.2f * size));
            }
            if (into == ticks(28)) {
                f.sound("entity.generic.explode", mark.x, 0, mark.z, 1.5f, 0.6f);
                f.sound("block.anvil.land", mark.x, 0, mark.z, 1.5f, 0.5f);
                f.particle("EXPLOSION", mark.x, 0.4f, mark.z, 5, 1f);
                f.particle("CLOUD", mark.x, 0.2f, mark.z, 30, 1.4f);
            }
            if (into == ticks(39)) f.sound("block.amethyst_block.chime", mark.x, 1, mark.z, 2f, 1.2f);
            // The model's key disappears when the slam ends; the real one takes its place
            if (into == phase.length() - 1) keySpot = local(1.5f, 2.188f);
        } else {
            Hit.Sector sweep = sweep(phase, phase.start() + into);
            if (sweep != null) f.hit(sweep);
            if (into == ticks(24)) {
                float y = swing == Swing.LOW ? 0.4f : 2f;
                f.sound("entity.player.attack.sweep", pos.x, y, pos.z, 2f, 0.5f);
                f.sound("item.trident.throw", pos.x, y, pos.z, 2f, 0.5f);
            }
        }
    }

    /** The slice the keys pass through during one tick of a swing, or null outside the swing. */
    private Hit.Sector sweep(Phase phase, int t) {
        int into = t - phase.start(), from = ticks(24), to = Math.max(from + 1, ticks(36));
        if (into < from || into > to) return null;
        boolean low = phase.swing() == Swing.LOW;
        float now = angle(low, (into - from) / (float) (to - from));
        float before = angle(low, Math.max(0, into - 1 - from) / (float) (to - from));
        return new Hit.Sector(pos.x, pos.z, REACH_NEAR * size, REACH_FAR * size, yaw + before, yaw + now,
                low ? 0 : 1.63f, low ? 0.65f * size : 2.4f * size);
    }

    /** The low swing runs from its right to its left, the high one back again. */
    private static float angle(boolean low, float progress) {
        return lerp(-SWEEP, SWEEP, low ? progress : 1 - progress);
    }

    /** A spot given in blocks to the Gaoler's own right and front. */
    private Vector3f local(float right, float forward) {
        float x = -right * size, z = forward * size;
        return new Vector3f(pos.x + x * cos(yaw) + z * sin(yaw), 0, pos.z - x * sin(yaw) + z * cos(yaw));
    }

    private Vector3f slamSpot() {
        return local(0.25f, 2.75f);
    }

    private void telegraph(int t, Phase phase, Frame f) {
        boolean coming = phase.act() == Act.WARN || phase.act() == Act.STRIKE;
        int into = t - phase.start();
        boolean low = coming && phase.swing() == Swing.LOW
                && (phase.act() == Act.WARN || into <= ticks(36));
        boolean high = coming && phase.swing() == Swing.HIGH
                && (phase.act() == Act.WARN || into <= ticks(36));
        boolean slam = coming && phase.swing() == Swing.SLAM
                && (phase.act() == Act.WARN || into <= ticks(33));

        show(f.bone(lowArc), low);
        show(f.bone(highArc), high);
        boolean sweeping = phase.act() == Act.STRIKE && into >= ticks(20) && into <= ticks(36);
        float progress = clamp01((into - ticks(24)) / (float) Math.max(1, ticks(36) - ticks(24)));
        Frame.State a = f.bone(lowBeam);
        if (low && sweeping) a.at(pos.x, 0, pos.z).rotY(yaw + angle(true, progress));
        else a.hide();
        Frame.State b = f.bone(highBeam);
        if (high && sweeping) b.at(pos.x, 0, pos.z).rotY(yaw + angle(false, progress));
        else b.hide();

        Frame.State mark = f.bone(slamMark);
        if (slam) {
            Vector3f spot = slamSpot();
            float pulse = 1 + 0.04f * sin(t * 0.8);
            mark.at(spot.x, 0, spot.z).scale(pulse, 1, pulse);
            if (t % 4 == 0) f.dust(0xFF3020, spot.x, 0.2f, spot.z, 8, SLAM_RADIUS * size * 0.6f, 1.2f);
        } else {
            mark.hide();
        }

        pickUp(t, f);
    }

    private void pickUp(int t, Frame f) {
        Frame.State key = f.bone(keyBone);
        Vector3f spot = keySpot;
        if (spot == null) {
            key.hide();
            return;
        }
        key.at(spot.x, 0.7f + 0.12f * sin(t * 0.15), spot.z).rotY(t * 0.1);
        if (t % 6 == 0) f.dust(0xFFD700, spot.x, 0.8f, spot.z, 4, 0.3f, 1f);
        for (Actor actor : stage.actors) {
            if (actor.distanceXZ(spot.x, spot.z) <= 1.1f && actor.pos.y < 2) {
                stage.release(actor);
                f.sound("block.chain.break", spot.x, 1, spot.z, 2f, 1.5f);
                f.sound("block.amethyst_block.chime", spot.x, 1, spot.z, 2f, 1f);
                f.particle("TOTEM_OF_UNDYING", spot.x, 1, spot.z, 25, 0.4f);
                key.hide();
                keySpot = null;
                return;
            }
        }
    }

    private void show(Frame.State state, boolean visible) {
        if (visible) state.at(pos.x, 0, pos.z).rotY(yaw);
        else state.hide();
    }

    @Override
    public Coach coach(int t, Actor me) {
        Phase phase = phase(t);
        boolean coming = phase.act() == Act.WARN || phase.act() == Act.STRIKE;
        boolean falling = phase.act() == Act.WARN || t - phase.start() <= ticks(33);
        if (coming && phase.swing() == Swing.SLAM && falling) {
            Vector3f spot = slamSpot();
            float radius = SLAM_RADIUS * size;
            float away = me.distanceXZ(spot.x, spot.z);
            if (away > radius + 0.8f) return Coach.go(me.pos.x, me.pos.z, "Stay out of the red circle");
            // Sideways: the chain will not let you back off far enough
            float side = (me.pos.x - spot.x) * cos(yaw) - (me.pos.z - spot.z) * sin(yaw) >= 0 ? 1 : -1;
            return Coach.run(spot.x + cos(yaw) * side * (radius + 0.9f), spot.z - sin(yaw) * side * (radius + 0.9f),
                    "Get out of the red circle!");
        }
        if (coming && phase.swing() != Swing.SLAM) {
            boolean low = phase.swing() == Swing.LOW;
            if (phase.act() == Act.STRIKE && (!low || me.air <= 0.001f)) {
                Actor standing = new Actor(me.id);
                standing.pos.set(me.pos.x, 0, me.pos.z);
                for (int ahead = 2; ahead >= (low ? 0 : -1); ahead--) {
                    Hit.Sector sweep = sweep(phase, t + ahead);
                    if (sweep != null && HitMath.touches(sweep, null, standing, List.of())) {
                        return low ? Coach.jumpNow() : Coach.duck();
                    }
                }
            }
            return new Coach(null, null, false, false, false, low ? "Low swing: get ready to jump"
                    : "High swing: get ready to sneak");
        }
        if (phase.act() == Act.STUNNED && keySpot != null) {
            return Coach.go(keySpot.x, keySpot.z, "It's stunned: grab the key!");
        }
        return new Coach(null, null, false, false, false, "The Gaoler is coming");
    }
}
