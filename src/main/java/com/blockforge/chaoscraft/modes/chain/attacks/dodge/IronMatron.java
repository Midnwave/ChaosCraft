package com.blockforge.chaoscraft.modes.chain.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/**
 * A walking iron maiden. She lunges and snaps her doors shut, spins with her chains skimming the floor and
 * slams up two sets of spike rows, the second where the gaps of the first were. When she throws her doors wide
 * to draw you in, carry a wedge to each one and jam them, jumping the loose chain going round. Times match the
 * cc_iron_matron model's animations.
 */
public class IronMatron extends JailBoss {
    private static final float EDGE = 10.3f, LASH_IN = 1.5f, LASH_OUT = 5.6f, SWEEP_IN = 3.2f, SWEEP_OUT = 10.5f;
    private static final float[][] ROWS = {{-0.56f, 0, 0.56f}, {-0.84f, -0.28f, 0.28f, 0.84f}};
    private static final float[] SLAM = {1.2f, 2.15f};

    private final List<List<Bone>> spikes = new ArrayList<>();
    private final Bone[] wedges = new Bone[2];
    private Bone ring, mark, sweep;

    private final Tasks.Carry[] carries = new Tasks.Carry[2];
    private final List<Hit.Circle> spears = new ArrayList<>();
    private final List<Integer> spearAt = new ArrayList<>();
    private int nextSpear;
    private float turn;

    @Override
    public String model() {
        return "cc_iron_matron";
    }

    @Override
    protected List<Move> moves() {
        return List.of(new Move("snap", 1.2f, 2.4f), new Move("lash", 1.2f, 3.0f), new Move("spikes", 1.2f, 2.8f));
    }

    @Override
    protected float jobSeconds() {
        return 24;
    }

    @Override
    protected String task() {
        return "Carry a wedge to each door and jam them!";
    }

    @Override
    protected void blocks() {
        for (float[] row : ROWS) {
            List<Bone> set = new ArrayList<>();
            for (int i = 0; i < row.length; i++) {
                Bone bone = bone();
                for (float d = 2; d <= 10; d += 1) {
                    bone.add(Part.box("pointed_dripstone", 0, 0.55f, d, 0.9f, 1.1f, 0.9f).ghost());
                    bone.add(Part.box("iron_block", 0, 0.08f, d, 0.34f, 0.16f, 0.34f).ghost());
                }
                set.add(bone);
            }
            spikes.add(set);
        }
        for (int i = 0; i < 2; i++) {
            Bone wedge = wedges[i] = bone();
            wedge.add(Part.box("anvil", 0, 0.35f, 0, 0.8f, 0.7f, 0.8f).ghost());
            wedge.add(Part.box("iron_block", 0, 0.82f, 0, 0.5f, 0.26f, 0.7f).ghost());
            wedge.add(Part.box("orange_concrete", 0, 0.7f, 0, 0.84f, 0.12f, 0.3f).glow(0xFF9020).ghost());
        }
        sweep = bone();
        for (float d = SWEEP_IN + 0.4f; d < SWEEP_OUT; d += 0.8f) {
            sweep.add(Part.box("iron_bars", 0, 0.24f, d, 0.4f, 0.4f, 0.8f).ghost());
        }
        sweep.add(Part.box("anvil", 0, 0.3f, SWEEP_OUT - 0.2f, 0.6f, 0.6f, 0.6f).ghost());
        ring = bone();
        ring.addAll(Shapes.ring("iron_block", 1, 36, 0.05f, 0.24f, 0.16f));
        ring.parts.forEach(Part::ghost);
        mark = bone();
        mark.add(Part.box("orange_concrete", 0, 0.04f, 0, 1.4f, 0.06f, 1.4f).glow(0xFF9020).ghost());
    }

    @Override
    protected Vector3f spot(Act act) {
        return switch (act.kind) {
            case "snap", "spikes" -> beside(6);
            case "lash" -> beside(3);
            default -> super.spot(act);
        };
    }

    @Override
    protected void commit(Act act) {
        super.commit(act);
        act.origin.set(pos);
        if (act.kind.equals("snap")) {
            float run = (float) Math.hypot(act.aim.x - pos.x, act.aim.z - pos.z) - 1.4f;
            act.at.set(ahead(pos, act.yaw, Math.max(0, Math.min(Math.min(run, 5), reach(pos, act.yaw)))));
        }
    }

    private static float reach(Vector3f start, float heading) {
        float dx = sin(heading), dz = cos(heading);
        float along = start.x * dx + start.z * dz;
        float inside = EDGE * EDGE - (start.x * start.x + start.z * start.z);
        return Math.max(0, -along + (float) Math.sqrt(Math.max(0, along * along + inside)));
    }

    private static float lunge(float u) {
        return smooth((u - 1.15f) / 0.3f);
    }

    /** Where the doors meet at the end of a lunge. */
    private static Vector3f jaws(Act act) {
        return ahead(act.at, act.yaw, 1.4f);
    }

    /** The heading of her right hand as she spins, the way the lash animation turns her. */
    private static float handAt(Act act, float u) {
        float degrees = -20 + Math.max(0, Math.min(1.2f, u - 1.2f)) / 1.2f * 220;
        return act.yaw - (float) (Math.PI / 2) - (float) Math.toRadians(degrees);
    }

    /** Where the loose chain has got round to while her doors are open. */
    private float sweepAt(Act act, int t) {
        return turn + (t - act.go) * 0.06f * Math.max(0.9f, speed);
    }

    @Override
    protected void hazards(Act act, int t, float u, List<Hit> hits) {
        if (act.kind.equals("job")) {
            Vector3f middle = new Vector3f();
            float way = sweepAt(act, t);
            Vector3f a = ahead(middle, way, SWEEP_IN), b = ahead(middle, way, SWEEP_OUT);
            hits.add(new Hit.Lane(a.x, a.z, b.x, b.z, 0.3f, 0, 0.4f));
            for (int i = 0; i < spears.size(); i++) {
                if (t >= spearAt.get(i) && t < spearAt.get(i) + 5) hits.add(spears.get(i));
            }
            return;
        }
        Vector3f start = act.origin;
        switch (act.kind) {
            case "snap" -> {
                if (u >= 1.2f && u <= 1.45f) {
                    Vector3f a = new Vector3f(start).lerp(act.at, lunge(u - speed / 10));
                    Vector3f b = new Vector3f(start).lerp(act.at, lunge(u));
                    hits.add(new Hit.Lane(a.x, a.z, b.x, b.z, 2.4f * size, 0, 2.4f));
                }
                Vector3f at = jaws(act);
                if (during(act, t, 1.5f, 1.65f)) hits.add(new Hit.Circle(at.x, at.z, 2.2f * size, 0, 2.4f));
                if (u >= 2.0f && u <= 2.6f) {
                    hits.add(new Hit.Ring(at.x, at.z, (2.4f + (u - 2.0f) * 8) * size, 0.4f, 0, 0.55f));
                }
            }
            case "lash" -> {
                if (u < 1.2f || u > 2.4f) return;
                float way = handAt(act, u);
                for (int arm = 0; arm < 2; arm++) {
                    float to = way + (float) Math.PI * arm;
                    Vector3f a = ahead(start, to, LASH_IN), b = ahead(start, to, LASH_OUT * size);
                    hits.add(new Hit.Lane(a.x, a.z, b.x, b.z, 0.5f, 0, 0.5f));
                }
            }
            case "spikes" -> {
                for (int wave = 0; wave < 2; wave++) {
                    if (!during(act, t, SLAM[wave], SLAM[wave] + 0.15f)) continue;
                    for (float off : ROWS[wave]) {
                        Vector3f a = ahead(start, act.yaw + off, 1.5f), b = ahead(start, act.yaw + off, 10 * size);
                        hits.add(new Hit.Lane(a.x, a.z, b.x, b.z, 1.2f * size, 0, 1.6f));
                    }
                    if (wave == 0) hits.add(new Hit.Circle(start.x, start.z, 1.7f * size, 0, 2.4f));
                }
            }
            default -> {
            }
        }
    }

    @Override
    protected void attack(Act act, int t, float u, Frame f) {
        switch (act.kind) {
            case "snap" -> {
                pos.set(act.origin).lerp(act.at, lunge(u));
                Vector3f at = jaws(act);
                if (moment(act, t, 0.5f)) f.sound("block.iron_door.open", pos.x, 2, pos.z, 3f, 0.5f);
                if (moment(act, t, 1.15f)) f.sound("entity.iron_golem.attack", pos.x, 2, pos.z, 3f, 0.6f);
                if (moment(act, t, 1.5f)) {
                    f.sound("block.iron_door.close", at.x, 1, at.z, 3f, 0.5f);
                    f.sound("block.anvil.land", at.x, 1, at.z, 3f, 0.8f);
                    f.particle("CRIT", at.x, 1.4f, at.z, 40, 1.2f);
                }
            }
            case "lash" -> {
                if (moment(act, t, 0.4f)) f.sound("block.chain.place", pos.x, 2, pos.z, 3f, 0.5f);
                if (u >= 1.2f && u <= 2.4f && t % 4 == 0) {
                    float way = handAt(act, u);
                    for (int arm = 0; arm < 2; arm++) {
                        Vector3f tip = ahead(act.origin, way + (float) Math.PI * arm, LASH_OUT - 0.5f);
                        f.particle("SWEEP_ATTACK", tip.x, 0.4f, tip.z, 1, 0.1f);
                        f.sound("block.chain.hit", tip.x, 0, tip.z, 2f, 0.6f);
                    }
                }
            }
            case "spikes" -> {
                if (moment(act, t, 0.5f)) f.sound("block.iron_door.open", pos.x, 2, pos.z, 3f, 0.7f);
                for (int wave = 0; wave < 2; wave++) {
                    if (!moment(act, t, SLAM[wave])) continue;
                    f.sound("item.mace.smash_ground", pos.x, 0, pos.z, 3f, 0.7f);
                    for (float off : ROWS[wave]) {
                        Vector3f at = ahead(act.origin, act.yaw + off, 5);
                        f.sound("block.pointed_dripstone.land", at.x, 0, at.z, 2f, 0.6f);
                        f.particle("CRIT", at.x, 0.5f, at.z, 10, 0.8f);
                    }
                }
            }
            default -> {
            }
        }
    }

    // ---- the doors ----

    @Override
    protected void begin(Act act, Frame f) {
        Vector3f target = stage.target.pos;
        float away = (float) Math.atan2(target.x, target.z) + (float) Math.PI;
        Vector3f middle = new Vector3f();
        for (int i = 0; i < 2; i++) {
            // The wedges lie across the yard from where you are; the doors face the way she committed to
            Vector3f from = ahead(middle, away + (i == 0 ? 0.8f : -0.8f), 8.6f);
            Vector3f door = local(middle, act.yaw, i == 0 ? 1.0f : -1.0f, 2.3f);
            carries[i] = new Tasks.Carry(from.x, from.z, door.x, door.z);
            f.particle("LARGE_SMOKE", from.x, 0.4f, from.z, 12, 0.5f);
            f.sound("block.anvil.land", from.x, 0, from.z, 2f, 1.3f);
        }
        turn = away;
        spears.clear();
        spearAt.clear();
        nextSpear = now + Math.max(10, stage.warn() + 4 - lead()) + 30;
    }

    private Tasks.Carry current() {
        return carries[0].delivered() ? carries[1] : carries[0];
    }

    @Override
    protected void work(Act act, int t, Frame f) {
        yaw = act.yaw;
        Tasks.Carry carry = current();
        boolean had = carry.held();
        carry.update(stage.actors);
        if (!had && carry.held()) f.sound("block.anvil.hit", carry.x(), 1, carry.z(), 2f, 1.5f);
        if (carry.delivered()) {
            f.sound("block.anvil.use", carry.goalX(), 2, carry.goalZ(), 3f, 0.7f);
            f.particle("CRIT", carry.goalX(), 1.6f, carry.goalZ(), 30, 0.8f);
            f.notice(done() ? "Both doors are jammed!" : "One door is jammed, now the other!", 0xFFB030);
        }
        if (t >= nextSpear && t + lead() < failAt(act)) {
            Vector3f at = stage.target.pos;
            spears.add(new Hit.Circle(at.x, at.z, 1.6f * size, 0, 2.4f));
            spearAt.add(t + Math.max(24, lead()));
            nextSpear = t + Math.round(70 / speed);
            replan();
        }
        for (int i = 0; i < spears.size(); i++) {
            Hit.Circle c = spears.get(i);
            if (t == spearAt.get(i)) {
                f.sound("block.pointed_dripstone.land", c.x(), 0, c.z(), 3f, 0.6f);
                f.particle("CRIT", c.x(), 0.6f, c.z(), 24, 0.7f);
            }
            int left = spearAt.get(i) - t;
            if (left > 0 && left <= 8) f.prop("spear" + spearAt.get(i), "item:iron_sword", c.x(), left * 0.7f, c.z(), 0, 3);
        }
        // Her open doors draw you in
        for (Actor actor : stage.actors) {
            float away = (float) Math.hypot(actor.pos.x, actor.pos.z);
            if (away < 4) continue;
            f.push(actor.pos.x, actor.pos.z, 0.4f, -actor.pos.x / away * 0.025f, 0, -actor.pos.z / away * 0.025f);
        }
        if (t % 5 == 0) {
            float a = t * 0.37f;
            float r = 8 - (t % 40) / 6f;
            f.particle("SMOKE", sin(a) * r, 1.2f, cos(a) * r, 3, 0.2f);
        }
    }

    @Override
    protected boolean done() {
        return carries[0] != null && carries[0].delivered() && carries[1].delivered();
    }

    @Override
    protected Coach jobCoach(Act act, int t, Actor me) {
        return carries[0] == null ? Coach.NONE : current().coach(me, "Grab the wedge", "Jam her door with it");
    }

    // ---- blocks ----

    @Override
    protected void pose(Act act, int t, Frame f) {
        float u = act.set ? seconds(act, t) : -99;
        for (int wave = 0; wave < 2; wave++) {
            float up = act.kind.equals("spikes") ? clamp01((u - SLAM[wave]) / 0.1f) - clamp01((u - SLAM[wave] - 0.45f) / 0.25f)
                    : 0;
            for (int i = 0; i < ROWS[wave].length; i++) {
                if (up <= 0) f.bone(spikes.get(wave).get(i)).hide();
                else f.bone(spikes.get(wave).get(i)).at(act.origin.x, 1.2f * (up - 1), act.origin.z).rotY(act.yaw + ROWS[wave][i]);
            }
        }
        boolean job = act.kind.equals("job") && act.set && t >= act.go && carries[0] != null && t < failAt(act);
        boolean working = job && !finished(act);
        if (working && t >= act.go + Math.max(0, stage.warn() - lead())) f.bone(sweep).at(0, 0, 0).rotY(sweepAt(act, t));
        else f.bone(sweep).hide();
        for (int i = 0; i < 2; i++) {
            if (!job) {
                f.bone(wedges[i]).hide();
                continue;
            }
            Tasks.Carry carry = carries[i];
            if (carry.delivered()) f.bone(wedges[i]).at(carry.goalX(), 1.6f, carry.goalZ());
            else if (carry.held()) f.bone(wedges[i]).at(carry.x(), 2.3f, carry.z()).rotY(t * 0.1f);
            else f.bone(wedges[i]).at(carry.x(), 0.15f * Math.abs(sin(t * 0.12)), carry.z());
        }
        if (working) f.bone(mark).at(current().goalX(), 0, current().goalZ()).rotY(t * 0.05f);
        else f.bone(mark).hide();
        if (act.kind.equals("snap") && u >= 2.0f && u <= 2.6f) {
            Vector3f at = jaws(act);
            float r = (2.4f + (u - 2.0f) * 8) * size;
            f.bone(ring).at(at.x, 0, at.z).scale(r, 1, r);
        } else {
            f.bone(ring).hide();
        }
    }
}
