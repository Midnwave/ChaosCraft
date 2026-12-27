package com.blockforge.chaoscraft.modes.chain.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/**
 * A whole chain gang grown into one long iron thing. It charges with all of itself behind it, drops a noose
 * round you and then draws it tight, stabs its legs out in ribs from a spine, and whips its ball tail into
 * rings. Its trick: it thrashes to shake itself apart from you. Fetch three cuffs from round the yard and
 * clap them on it. Times match the cc_gang_crawler model.
 */
public class GangCrawler extends Fiend {
    private static final float[] RIBS = {2, 4.6f, 6.6f};
    private static final float HALF = 5.2f;

    private final Bone[] cuffs = new Bone[3];
    private final Bone[] spikes = new Bone[3];
    private Bone noose;

    private final Tasks.Carry[] carry = new Tasks.Carry[3];
    private final List<float[]> lunges = new ArrayList<>();
    private int next, lunged;
    private Act current;

    @Override
    public String model() {
        return "cc_gang_crawler";
    }

    @Override
    protected List<Move> moves() {
        return List.of(new Move("rush", 1.2f, 2.8f), new Move("coil", 1.5f, 3.8f), new Move("comb", 1.3f, 2.8f),
                new Move("whip", 1.2f, 3.1f));
    }

    @Override
    protected float jobSeconds() {
        return 19;
    }

    @Override
    protected String task() {
        return "It is coming apart from itself. Clap the three cuffs on it!";
    }

    @Override
    protected void blocks() {
        for (int i = 0; i < 3; i++) {
            Bone cuff = cuffs[i] = bone();
            for (int k = 0; k < 8; k++) {
                double a = Math.PI * 2 * k / 8;
                cuff.add(Part.box(k == 0 ? "gold_block" : "iron_block", sin(a) * 0.6f, 0, cos(a) * 0.6f, 0.5f, 0.3f, 0.2f)
                        .ghost().glow(0xFFD040));
                cuff.parts.getLast().rotY(a);
            }
            cuff.parts.getLast().center.set(sin(Math.PI * 2 * 7 / 8) * 0.6f, 0, cos(Math.PI * 2 * 7 / 8) * 0.6f);
        }
        noose = bone();
        for (int k = 0; k < 24; k++) {
            double a = Math.PI * 2 * k / 24;
            Part link = Part.box("iron_chain[axis=x]", sin(a), 0.25f, cos(a), 0.27f, 0.4f, 0.4f).ghost();
            link.rot.rotationY((float) a);
            noose.add(link);
        }
        for (int r = 0; r < 3; r++) {
            spikes[r] = bone();
            for (int i = 0; i < 8; i++) {
                spikes[r].add(Part.box("iron_bars", -HALF + (i + 0.5f) * HALF / 4, 0.5f, 0, HALF / 4.4f, 1, 0.2f).ghost());
                spikes[r].add(Part.box("iron_block", -HALF + (i + 0.5f) * HALF / 4, 1.1f, 0, 0.14f, 0.35f, 0.14f).ghost());
            }
        }
    }

    @Override
    protected int[] loopCount() {
        return new int[]{5, 2, 0, 2};
    }

    @Override
    protected boolean unmarked(Hit hit) {
        return current != null && current.kind.equals("coil");
    }

    @Override
    protected Vector3f spot(Act act) {
        return switch (act.kind) {
            case "job" -> new Vector3f();
            case "rush" -> beside(8);
            default -> beside(5);
        };
    }

    // ---- the moves ----

    private float run(Act act) {
        return Math.min(reach(act.origin, act.yaw, ROAM), away(act.origin, act.aim) + 2);
    }

    @Override
    protected void attack(Act act, int t, float u, Frame f) {
        switch (act.kind) {
            case "rush" -> {
                float k = clamp01((u - 1.2f) / 1.0f);
                pos.set(ahead(act.origin, act.yaw, run(act) * k));
                if (moment(act, t, 0.6f)) f.sound("entity.ravager.roar", pos.x, 2, pos.z, 2f, 1.4f);
                if (during(act, t, 1.2f, 2.2f) && t % 2 == 0) {
                    f.sound("block.chain.step", pos.x, 0, pos.z, 3f, 0.8f);
                    f.particle("LARGE_SMOKE", pos.x, 0.3f, pos.z, 8, 1.5f);
                }
            }
            case "coil" -> {
                if (moment(act, t, 0.7f)) f.sound("block.chain.place", act.aim.x, 3, act.aim.z, 4f, 0.5f);
                if (moment(act, t, 1.5f)) {
                    f.sound("block.anvil.land", act.aim.x, 0, act.aim.z, 3f, 0.8f);
                    burst(f, "LARGE_SMOKE", act.aim.x, act.aim.z, 5, 22);
                    burst(f, "CRIT", act.aim.x, act.aim.z, 1.2f, 8);
                }
                if (moment(act, t, 2.5f)) {
                    f.sound("block.iron_trapdoor.close", act.aim.x, 0, act.aim.z, 4f, 0.5f);
                    burst(f, "CRIT", act.aim.x, act.aim.z, 3.1f, 24);
                }
            }
            case "comb" -> {
                if (moment(act, t, 0.7f)) f.sound("block.iron_door.open", pos.x, 1, pos.z, 3f, 0.6f);
                if (moment(act, t, 1.3f)) {
                    f.sound("block.anvil.land", pos.x, 0, pos.z, 3f, 1.2f);
                    for (float d : RIBS) {
                        for (float side = -4; side <= 4; side += 2) {
                            Vector3f at = local(act.origin, act.yaw, side, d);
                            f.particle("CRIT", at.x, 0.5f, at.z, 5, 0.3f);
                        }
                    }
                }
            }
            case "whip" -> {
                for (float at : new float[]{1.2f, 2.2f}) {
                    if (!moment(act, t, at)) continue;
                    f.sound("block.chain.break", pos.x, 1, pos.z, 4f, 0.5f);
                    f.sound("entity.player.attack.sweep", pos.x, 1, pos.z, 4f, 0.5f);
                }
            }
            default -> {
            }
        }
    }

    @Override
    protected void hazards(Act act, int t, float u, List<Hit> hits) {
        switch (act.kind) {
            case "rush" -> {
                if (u < 1.2f || u >= 2.25f) return;
                float k = run(act) * clamp01((u - 1.2f) / 1.0f);
                Vector3f a = ahead(act.origin, act.yaw, k - 1.5f), b = ahead(act.origin, act.yaw, k + 4);
                hits.add(new Hit.Lane(a.x, a.z, b.x, b.z, 2.6f, 0, 2.4f));
            }
            case "coil" -> {
                // Down comes the noose: the ring of it is the only clear ground, and then it draws tight
                if (u >= 1.5f && u < 1.65f) {
                    hits.add(spotHit(act.aim.x, act.aim.z, 2.0f));
                    hits.add(wedge(act.aim, 0, (float) Math.PI, 4.2f, 6.5f, 0, 2.4f));
                }
                if (u >= 2.5f && u < 2.7f) hits.add(wedge(act.aim, 0, (float) Math.PI, 2.1f, 4.2f, 0, 2.4f));
            }
            case "comb" -> {
                if (u < 1.3f || u >= 1.5f) return;
                hits.add(lane(act.origin, act.yaw, 0, 10, 1.4f));
                for (float d : RIBS) {
                    Vector3f a = local(act.origin, act.yaw, -HALF, d), b = local(act.origin, act.yaw, HALF, d);
                    hits.add(new Hit.Lane(a.x, a.z, b.x, b.z, 1.1f, 0, 2.4f));
                }
            }
            case "whip" -> {
                for (float from : new float[]{1.2f, 2.2f}) {
                    float r = 2 + (u - from) * 9;
                    if (u >= from && r <= 11) hits.add(ripple(act.origin.x, act.origin.z, r));
                }
            }
            case "job" -> {
                for (float[] lunge : lunges) {
                    if (t < lunge[0] || t >= lunge[0] + 4) continue;
                    if (lunge[3] < 0) hits.add(spotHit(lunge[1], lunge[2], 1.5f));
                    else hits.add(lane(new Vector3f(), lunge[3], 0.5f, 11, 1.8f));
                }
            }
            default -> {
            }
        }
    }

    /** The noose is answered in two steps: into its ring, then out of the ring as it draws tight. */
    @Override
    protected Coach dodge(Act act, int t, Actor me) {
        float u = act.set ? seconds(act, t) : -1;
        if (!act.kind.equals("coil") || u < 0 || u >= 2.75f) return super.dodge(act, t, me);
        float x = me.pos.x - act.aim.x, z = me.pos.z - act.aim.z;
        float far = (float) Math.hypot(x, z);
        if (far < 0.4f || Math.hypot(act.aim.x + x / far * 3.1f, act.aim.z + z / far * 3.1f) > YARD - 0.6f) {
            float out = (float) Math.hypot(act.aim.x, act.aim.z);
            x = out < 0.4f ? 0 : -act.aim.x / out;
            z = out < 0.4f ? 1 : -act.aim.z / out;
        } else {
            x /= far;
            z /= far;
        }
        float ring = u < 1.68f ? 3.1f : 1.0f;
        return Coach.run(act.aim.x + x * ring, act.aim.z + z * ring,
                u < 1.68f ? "Stand in the ring of the noose" : "Step inside as it draws tight");
    }

    // ---- the job: three cuffs ----

    @Override
    protected void begin(Act act, Frame f) {
        // Lay the cuffs out so none is near you
        float best = -1, turn = 0;
        for (int i = 0; i < 24; i++) {
            float base = (float) (Math.PI * 2 / 3) * i / 24, nearest = 99;
            for (int k = 0; k < 3; k++) {
                float a = base + k * 2.09f;
                nearest = Math.min(nearest, stage.target.distanceXZ(sin(a) * 6.6f, cos(a) * 6.6f));
            }
            if (nearest > best) {
                best = nearest;
                turn = base;
            }
        }
        for (int k = 0; k < 3; k++) {
            float a = turn + k * 2.09f;
            carry[k] = new Tasks.Carry(sin(a) * 6.6f, cos(a) * 6.6f, sin(a) * 1.6f, cos(a) * 1.6f);
        }
        next = 0;
        lunged = 0;
        lunges.clear();
    }

    @Override
    protected void work(Act act, int t, Frame f) {
        if (next < 3) {
            boolean held = carry[next].held();
            carry[next].update(stage.actors);
            if (!held && carry[next].held()) f.sound("item.armor.equip_chain", carry[next].x(), 1, carry[next].z(), 3f, 0.8f);
            if (carry[next].delivered()) {
                f.sound("block.iron_trapdoor.close", carry[next].x(), 1, carry[next].z(), 4f, 0.7f);
                f.particle("CRIT", carry[next].goalX(), 1.4f, carry[next].goalZ(), 24, 0.8f);
                next++;
                if (next < 3) f.notice((3 - next) + " to go!", 0xFFD040);
            }
        }
        // It thrashes while you work: a spike of legs under you, then a lunge your way
        if (t >= act.go + stage.warn() - ticks(1.4f) && (lunges.isEmpty() || t >= lunges.getLast()[0] + ticks(0.5f))) {
            Vector3f on = stage.target.pos;
            float way = lunged++ % 3 != 2 ? -1 : heading(new Vector3f(), on);
            lunges.add(new float[]{t + ticks(1.6f), on.x, on.z, way});
            replan();
        }
        if (!lunges.isEmpty() && t == (int) lunges.getLast()[0]) {
            f.sound("block.anvil.land", lunges.getLast()[1], 0, lunges.getLast()[2], 2f, 1.3f);
        }
    }

    @Override
    protected boolean done() {
        return next >= 3;
    }

    @Override
    protected Coach jobCoach(Act act, int t, Actor me) {
        return next >= 3 ? Coach.NONE : carry[next].coach(me, "Pick up the cuff", "Clap it on the beast");
    }

    // ---- looks ----

    @Override
    protected void footfall(int t, Frame f) {
        if (t % 4 == 0) f.sound("block.chain.step", pos.x, 0, pos.z, 2.5f, 0.6f);
    }

    @Override
    protected void pose(Act act, int t, float u, Frame f) {
        current = act;
        boolean on = act.kind.equals("job") && act.set && t >= act.go && t < failAt(act) && !finished(act);
        for (int i = 0; i < 3; i++) {
            Frame.State cuff = f.bone(cuffs[i]);
            if (on && i == next && carry[i] != null) {
                float y = carry[i].held() ? 2.5f : 0.6f + 0.15f * sin(t * 0.3f);
                cuff.at(carry[i].x(), y, carry[i].z()).rotY(t * 0.1f);
                if (!carry[i].held()) loop(f, SAFE, carry[i].x(), carry[i].z(), 1.2f);
                else loop(f, SAFE, carry[i].goalX(), carry[i].goalZ(), 1.8f);
            } else if (act.kind.equals("job") && act.set && i < next) {
                // Clapped on, round its back
                Vector3f at = ahead(pos, yaw, 1.8f - i * 1.8f);
                cuff.at(at.x, 1.55f, at.z).rotY(yaw).rotX(Math.PI / 2).scale(1.5f);
            } else {
                cuff.hide();
            }
        }
        poseCoil(act, u, f);
        if (act.kind.equals("rush") && act.set && u < 1.2f) {
            Vector3f end = ahead(act.origin, act.yaw, run(act) + 4);
            strip(f, RED, act.origin.x, act.origin.z, end.x, end.z, 2.6f);
        }
        // Legs thrust out along each rib
        for (int r = 0; r < 3; r++) {
            if (!act.kind.equals("comb") || !act.set || u < 1.25f || u >= 1.9f) {
                f.bone(spikes[r]).hide();
                continue;
            }
            Vector3f at = ahead(act.origin, act.yaw, RIBS[r]);
            f.bone(spikes[r]).at(at.x, -1.2f + 1.2f * smooth((u - 1.25f) / 0.1f), at.z).rotY(-act.yaw);
        }
    }

    private void poseCoil(Act act, float u, Frame f) {
        if (!act.kind.equals("coil") || !act.set || u >= 2.8f) {
            f.bone(noose).hide();
            return;
        }
        float x = act.aim.x, z = act.aim.z;
        float y = u < 1.5f ? 5 * (1 - smooth((u - 0.8f) / 0.7f)) : 0;
        float radius = u < 2.1f ? 4.4f : lerp(4.4f, 3.1f, smooth((u - 2.1f) / 0.4f));
        if (u >= 0.6f) f.bone(noose).at(x, y, z).scale(radius, 1, radius);
        else f.bone(noose).hide();
        if (u < 1.5f) {
            loop(f, RED, x, z, 2.0f);
            loop(f, RED, x, z, 4.2f);
            loop(f, SAFE, x, z, 3.1f);
        } else if (u < 2.7f) {
            loop(f, RED, x, z, 2.1f);
            loop(f, RED, x, z, 4.2f);
            loop(f, SAFE, x, z, 1.0f);
        }
    }
}
