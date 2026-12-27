package com.blockforge.chaoscraft.modes.chain.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/**
 * A scorpion plated in prison iron, hunting whoever drags the most of it. Its two manacle pincers snap out
 * to the sides and then shut down the middle, its sting slams three times in a line, and it turns its tail
 * on you and drags the ball round one way and back. Its trick: the tail jams flat in the floor. Smash the
 * three joints along it before it wrenches free. Times match the cc_manacle_scorpion model.
 */
public class ManacleScorpion extends Fiend {
    private static final float SPIN = 2.4f, OUT = 6.6f;
    private static final float[] STINGS = {1.2f, 1.65f, 2.1f}, JOINTS = {4, 5.8f, 7.6f};

    private Bone ball, chain, flail, jam;
    private final Bone[] joints = new Bone[3];

    private final Tasks.WeakPoints[] points = new Tasks.WeakPoints[1];
    private float held, away;
    private int strikes;
    private final List<float[]> snaps = new ArrayList<>();

    @Override
    public String model() {
        return "cc_manacle_scorpion";
    }

    @Override
    protected List<Move> moves() {
        return List.of(new Move("snap", 1.2f, 2.8f), new Move("sting", 1.2f, 3.0f), new Move("flail", 1.2f, 3.4f));
    }

    @Override
    protected float jobSeconds() {
        return 15;
    }

    @Override
    protected String task() {
        return "Its tail is stuck fast. Smash the three joints!";
    }

    @Override
    protected void blocks() {
        ball = bone();
        for (Part part : Shapes.orb("polished_blackstone", 0.55f)) ball.add(part.ghost());
        ball.add(Part.box("iron_block", 0, 0, 0, 1.3f, 0.22f, 0.22f).ghost());
        ball.add(Part.box("iron_block", 0, 0, 0, 0.22f, 0.22f, 1.3f).ghost());
        ball.add(Part.box("verdant_froglight", 0, -0.6f, 0, 0.26f, 0.3f, 0.26f).ghost().glow(0x80FF40));
        chain = bone();
        for (int i = 0; i < 8; i++) {
            chain.add(Part.box("iron_chain[axis=z]", 0, 0, (i + 0.5f) / 8, 0.45f, 0.45f, 1 / 8f).ghost());
        }
        // The chain it drags round when it flails, along +z
        flail = bone();
        for (int i = 0; i < 5; i++) {
            flail.add(Part.box("iron_chain[axis=z]", 0, 0.3f, 2.9f + i * 0.72f, 0.5f, 0.5f, 0.78f).ghost());
        }
        flail.add(Part.box("polished_blackstone", 0, 0.34f, OUT, 0.7f, 0.66f, 0.7f).ghost().glow(0x80FF40));
        flail.add(Part.box("iron_block", 0, 0.34f, OUT, 1.05f, 0.18f, 0.18f).ghost());
        // The jammed tail laid out past the model's own, with its three joints
        jam = bone();
        for (int i = 0; i < 8; i++) {
            jam.add(Part.box("iron_chain[axis=z]", 0, 0.28f, 4.4f + i * 0.5f, 0.6f, 0.55f, 0.55f).ghost());
        }
        for (int i = 0; i < 3; i++) {
            Bone joint = joints[i] = bone();
            joint.add(Part.box("iron_block", 0, 0.4f, 0, 0.9f, 0.7f, 0.5f).ghost());
            joint.add(Part.box("ochre_froglight", 0, 0.82f, 0, 0.5f, 0.3f, 0.34f).ghost().glow(0xFFC040));
        }
    }

    @Override
    protected Vector3f spot(Act act) {
        return switch (act.kind) {
            case "job" -> new Vector3f();
            case "sting" -> beside(6);
            default -> beside(4.5f);
        };
    }

    @Override
    protected void commit(Act act) {
        super.commit(act);
        Vector3f prey = prey().pos;
        act.aim.set(prey.x, 0, prey.z);
        if (pos.distanceSquared(prey.x, 0, prey.z) > 0.04f) act.yaw = heading(pos, prey);
    }

    // ---- the moves ----

    /** How far along the sting lands: short of you, on you, past you. */
    private Vector3f stingSpot(Act act, int i) {
        return ahead(act.origin, act.yaw, Math.max(1.5f + i * 0.4f, away(act.origin, act.aim) + (i - 1) * 2.6f));
    }

    /** Which way the dragged ball points, out one way and back the other. */
    private float flailAngle(Act act, float u) {
        float from = act.yaw - 1.2f;
        if (u < 1.2f) return from;
        if (u < 2.0f) return from + SPIN * (u - 1.2f);
        if (u < 2.4f) return from + SPIN * 0.8f;
        return from + SPIN * (0.8f - (Math.min(u, 3.2f) - 2.4f));
    }

    private boolean dragging(float u) {
        return u >= 1.2f && u < 2.0f || u >= 2.4f && u < 3.2f;
    }

    @Override
    protected void attack(Act act, int t, float u, Frame f) {
        switch (act.kind) {
            case "snap" -> {
                if (moment(act, t, 0.6f)) f.sound("block.iron_trapdoor.open", pos.x, 1, pos.z, 3f, 0.6f);
                if (moment(act, t, 1.2f) || moment(act, t, 1.9f)) {
                    f.sound("block.iron_trapdoor.close", pos.x, 1, pos.z, 4f, 0.5f);
                    f.sound("entity.spider.ambient", pos.x, 1, pos.z, 2f, 0.5f);
                }
                if (moment(act, t, 1.2f)) {
                    for (int side = -1; side <= 1; side += 2) {
                        Vector3f at = ahead(act.origin, act.yaw + side * 0.9f, 3.5f);
                        f.particle("SWEEP_ATTACK", at.x, 0.8f, at.z, 5, 1.2f);
                    }
                }
                if (moment(act, t, 1.9f)) {
                    for (float d = 2; d <= 7; d += 1.2f) {
                        Vector3f at = ahead(act.origin, act.yaw, d);
                        f.particle("CRIT", at.x, 0.8f, at.z, 6, 0.4f);
                    }
                }
            }
            case "sting" -> {
                if (moment(act, t, 0.3f)) f.sound("block.chain.place", pos.x, 3, pos.z, 3f, 0.5f);
                for (int i = 0; i < 3; i++) {
                    if (!moment(act, t, STINGS[i])) continue;
                    Vector3f at = stingSpot(act, i);
                    f.sound("block.anvil.land", at.x, 0, at.z, 2f, 0.9f + i * 0.2f);
                    f.particle("LARGE_SMOKE", at.x, 0.3f, at.z, 14, 0.9f);
                    f.particle("SNEEZE", at.x, 0.5f, at.z, 14, 0.9f);
                }
            }
            case "flail" -> {
                if (moment(act, t, 0.5f)) f.sound("block.chain.place", pos.x, 1, pos.z, 3f, 0.6f);
                if (dragging(u) && t % 4 == 0) {
                    f.sound("block.chain.step", pos.x, 0, pos.z, 3f, 0.6f);
                    Vector3f at = ahead(act.origin, flailAngle(act, u), OUT);
                    f.particle("CRIT", at.x, 0.3f, at.z, 6, 0.3f);
                }
            }
            default -> {
            }
        }
    }

    @Override
    protected void hazards(Act act, int t, float u, List<Hit> hits) {
        switch (act.kind) {
            case "snap" -> {
                if (u >= 1.2f && u < 1.4f) {
                    hits.add(wedge(act.origin, act.yaw + 0.875f, 0.525f, 1.2f, 6, 0, 2.4f));
                    hits.add(wedge(act.origin, act.yaw - 0.875f, 0.525f, 1.2f, 6, 0, 2.4f));
                }
                if (u >= 1.9f && u < 2.1f) hits.add(lane(act.origin, act.yaw, 0.8f, 7.5f, 1.8f));
            }
            case "sting" -> {
                for (int i = 0; i < 3; i++) {
                    if (u < STINGS[i] || u >= STINGS[i] + 0.15f) continue;
                    Vector3f at = stingSpot(act, i);
                    hits.add(spotHit(at.x, at.z, 1.6f));
                }
            }
            case "flail" -> {
                if (!dragging(u)) return;
                Vector3f a = ahead(act.origin, flailAngle(act, u), 2.6f), b = ahead(act.origin, flailAngle(act, u), OUT);
                hits.add(new Hit.Lane(a.x, a.z, b.x, b.z, 0.6f, 0, 0.55f));
            }
            case "job" -> {
                for (float[] snap : snaps) {
                    if (t < snap[0] || t >= snap[0] + 4) continue;
                    if (snap[3] < 0) hits.add(spotHit(snap[1], snap[2], 1.5f));
                    else hits.add(lane(new Vector3f(), snap[3], 1, 11, 1.8f));
                }
            }
            default -> {
            }
        }
    }

    // ---- the job: the jammed tail ----

    @Override
    protected void begin(Act act, Frame f) {
        held = heading(pos, stage.target.pos);
        away = held + (float) Math.PI;
        yaw = held;
        points[0] = new Tasks.WeakPoints();
        for (int i = 0; i < 3; i++) {
            points[0].add("joint" + i, sin(away) * JOINTS[i], 0.6f, cos(away) * JOINTS[i], 0.8f, 2);
        }
        snaps.clear();
        strikes = 0;
        animate("stuck", act.go);
    }

    @Override
    protected void jobFacing(Act act, int t) {
        yaw = held;
    }

    @Override
    protected void work(Act act, int t, Frame f) {
        points[0].declare(f);
        // It cannot turn, so it snaps blind: a spike under you, then a lunge of its pincers your way
        if (t >= act.go + stage.warn() - ticks(1.4f) && (snaps.isEmpty() || t >= snaps.getLast()[0] - ticks(0.2f))) {
            Vector3f on = stage.target.pos;
            float way = strikes++ % 2 == 0 ? -1 : heading(new Vector3f(), on);
            snaps.add(new float[]{t + ticks(1.6f), on.x, on.z, way});
            replan();
        }
        if (!snaps.isEmpty() && t == (int) snaps.getLast()[0]) {
            f.sound("block.iron_trapdoor.close", 0, 1, 0, 3f, 0.6f);
            f.particle("CRIT", snaps.getLast()[1], 0.4f, snaps.getLast()[2], 16, 0.8f);
        }
    }

    @Override
    protected void struck(String id, Actor by) {
        points[0].strike(id, now);
    }

    @Override
    protected boolean done() {
        return points[0].allBroken();
    }

    @Override
    protected Coach jobCoach(Act act, int t, Actor me) {
        return points[0].coach(me, "Smash the joints of its tail");
    }

    // ---- looks ----

    @Override
    protected void footfall(int t, Frame f) {
        if (t % 5 == 0) f.sound("entity.spider.step", pos.x, 0, pos.z, 2f, 0.5f);
    }

    @Override
    protected void arrive(Act act, int t, Frame f) {
        if (t < act.go + ticks(1.3f) && t % 3 == 0) {
            f.particle("LARGE_SMOKE", pos.x, 0.3f, pos.z, 12, 1.8f);
            f.sound("block.gravel.break", pos.x, 0, pos.z, 2f, 0.5f);
        }
        if (moment(act, t, 1.3f)) f.sound("entity.spider.death", pos.x, 2, pos.z, 3f, 0.5f);
    }

    @Override
    protected void pose(Act act, int t, float u, Frame f) {
        poseSting(act, u, f);
        if (act.kind.equals("flail") && act.set && u < 3.25f) {
            float angle = flailAngle(act, u);
            f.bone(flail).at(act.origin.x, 0, act.origin.z).rotY(angle);
            if (u < 1.2f || u >= 2.0f && u < 2.4f) {
                Vector3f a = ahead(act.origin, angle, 2.6f), b = ahead(act.origin, angle, OUT);
                strip(f, HOP, a.x, a.z, b.x, b.z, 0.6f);
            }
        } else {
            f.bone(flail).hide();
        }
        boolean stuck = act.kind.equals("job") && act.set && t >= act.go && t < failAt(act) && !finished(act);
        if (stuck) f.bone(jam).at(0, 0, 0).rotY(away);
        else f.bone(jam).hide();
        for (int i = 0; i < 3; i++) {
            Frame.State joint = f.bone(joints[i]);
            if (stuck && !points[0].broken("joint" + i)) {
                float wobble = points[0].health("joint" + i) < 2 ? 0.1f * sin(t * 2.0) : 0;
                joint.at(sin(away) * JOINTS[i] + wobble, 0, cos(away) * JOINTS[i]).rotY(away);
            } else {
                joint.hide();
            }
        }
    }

    /** The stinger thrown out on its chain from the tip of the tail to each spot and hauled back. */
    private void poseSting(Act act, float u, Frame f) {
        int which = -1;
        if (act.kind.equals("sting") && act.set) {
            for (int i = 0; i < 3; i++) {
                if (u >= STINGS[i] - 0.15f && u < STINGS[i] + 0.3f) which = i;
            }
        }
        if (which < 0) {
            f.bone(ball).hide();
            f.bone(chain).hide();
            return;
        }
        float out = u < STINGS[which] ? (u - STINGS[which] + 0.15f) / 0.15f : u < STINGS[which] + 0.15f ? 1
                : 1 - (u - STINGS[which] - 0.15f) / 0.15f;
        Vector3f tip = ahead(act.origin, act.yaw, 0.6f), to = stingSpot(act, which);
        tip.y = 2.9f;
        to.y = 0.55f;
        Vector3f at = new Vector3f(tip).lerp(to, clamp01(out));
        f.bone(ball).at(at.x, at.y, at.z).rotY(act.yaw);
        float flat = (float) Math.hypot(at.x - tip.x, at.z - tip.z);
        f.bone(chain).at(tip.x, tip.y, tip.z).rotY(heading(tip, at)).rotX(-Math.atan2(at.y - tip.y, flat))
                .scale(1, 1, Math.max(0.05f, tip.distance(at)));
    }
}
