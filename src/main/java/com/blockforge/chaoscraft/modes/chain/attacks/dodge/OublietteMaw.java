package com.blockforge.chaoscraft.modes.chain.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/**
 * The pit they threw the forgotten into, with a mouth on it. It never moves and does not need to: its
 * chain tongues lash the length of the yard, it sucks you in by your irons and snaps, spits up what it has
 * swallowed, and drags a tongue round low to jump and back high to duck. Its trick: it spits powder kegs.
 * Punch each back down its throat. Times match the cc_oubliette_maw model.
 */
public class OublietteMaw extends Fiend {
    private static final float REACH = 17, GULP = 4;

    private final Bone[] chains = new Bone[2], gobs = new Bone[6];
    private final Bone[] drawn = new Bone[3];

    private Tasks.Volley volley;
    private final List<float[]> blasts = new ArrayList<>(), spat = new ArrayList<>();
    private float landX, landZ;
    private int sent;

    @Override
    public String model() {
        return "cc_oubliette_maw";
    }

    @Override
    protected List<Move> moves() {
        return List.of(new Move("lash", 1.2f, 2.6f), new Move("swallow", 1.8f, 3.4f), new Move("belch", 1.4f, 3.0f),
                new Move("sweep", 1.2f, 3.2f));
    }

    @Override
    protected float jobSeconds() {
        return 17;
    }

    @Override
    protected String task() {
        return "Punch three powder kegs back down its throat!";
    }

    @Override
    protected Vector3f home() {
        return new Vector3f(0, 0, 5);
    }

    @Override
    protected Vector3f spot(Act act) {
        return home();
    }

    @Override
    protected void blocks() {
        for (int i = 0; i < 2; i++) {
            chains[i] = bone();
            // One block of chain per step along +z, stretched to length when it is thrown out
            for (int k = 0; k < 12; k++) {
                chains[i].add(Part.box("iron_chain[axis=z]", 0, 0, (k + 0.5f) / 12, 0.55f, 0.55f, 1 / 12f).ghost());
            }
        }
        for (int i = 0; i < gobs.length; i++) {
            gobs[i] = bone();
            for (Part part : Shapes.orb(i % 2 == 0 ? "bone_block" : "mud_bricks", 0.5f)) gobs[i].add(part.ghost());
        }
        for (int i = 0; i < drawn.length; i++) {
            drawn[i] = bone();
            drawn[i].addAll(Shapes.ring("gray_stained_glass", 1, 18, 0.14f, 0.12f, 0));
            drawn[i].parts.forEach(Part::ghost);
        }
    }

    @Override
    protected int[] stripCount() {
        return new int[]{8, 2, 2, 0};
    }

    // ---- the moves ----

    private float lashLength(Act act) {
        return Math.min(REACH, reach(act.origin, act.yaw, YARD));
    }

    /** Where each thing it spits comes down: one on you, the others round about. */
    private Vector3f gob(Act act, int i) {
        if (i == 0) return act.aim;
        Vector3f at = ahead(act.aim, act.yaw + 0.6f + i * (float) Math.PI * 2 / 5, 3.6f);
        if (at.length() > YARD) at.normalize().mul(YARD);
        return at;
    }

    /** Heading of the dragged tongue: across low one way, then back high. */
    private float sweepAngle(Act act, float u) {
        if (u < 2.0f) return act.yaw - 1.6f + 3.2f * clamp01((u - 1.2f) / 0.8f);
        return act.yaw + 1.6f - 3.2f * clamp01((u - 2.2f) / 0.8f);
    }

    @Override
    protected void attack(Act act, int t, float u, Frame f) {
        switch (act.kind) {
            case "lash" -> {
                if (moment(act, t, 0.5f)) f.sound("block.chain.place", pos.x, 1, pos.z, 4f, 0.5f);
                if (moment(act, t, 1.2f) || moment(act, t, 1.9f)) {
                    f.sound("entity.fishing_bobber.throw", pos.x, 1, pos.z, 4f, 0.5f);
                    f.sound("block.chain.break", pos.x, 1, pos.z, 4f, 0.7f);
                    float[] ways = u < 1.6f ? new float[]{-0.35f, 0.35f} : new float[]{0};
                    for (float way : ways) {
                        for (float d = 2; d < lashLength(act); d += 1.6f) {
                            Vector3f at = ahead(act.origin, act.yaw + way, d);
                            f.particle("CRIT", at.x, 0.5f, at.z, 4, 0.3f);
                        }
                    }
                }
            }
            case "swallow" -> {
                if (moment(act, t, 0.5f)) f.sound("entity.warden.sonic_charge", pos.x, 1, pos.z, 4f, 0.5f);
                if (u >= 0.6f && u < 2.2f && t % 3 == 0) {
                    double a = t * 0.8;
                    float r = 9 - (t % 12) * 0.6f;
                    for (int i = 0; i < 4; i++) {
                        f.particle("LARGE_SMOKE", pos.x + sin(a + i * 1.57) * r, 0.4f, pos.z + cos(a + i * 1.57) * r, 3,
                                0.2f);
                    }
                    f.sound("entity.player.breath", pos.x, 1, pos.z, 3f, 0.5f);
                }
                if (moment(act, t, 1.8f)) {
                    f.sound("block.anvil.land", pos.x, 0, pos.z, 4f, 0.5f);
                    f.sound("entity.fox.bite", pos.x, 1, pos.z, 4f, 0.5f);
                    burst(f, "CRIT", pos.x, pos.z, 3.4f, 28);
                }
            }
            case "belch" -> {
                if (moment(act, t, 0.5f)) f.sound("entity.ravager.stunned", pos.x, 1, pos.z, 3f, 0.6f);
                if (moment(act, t, 0.8f)) f.sound("entity.generic.drink", pos.x, 1, pos.z, 4f, 0.5f);
                if (moment(act, t, 0.9f)) {
                    f.sound("entity.generic.explode", pos.x, 1, pos.z, 1.5f, 1.4f);
                    f.particle("LARGE_SMOKE", pos.x, 2, pos.z, 40, 1);
                }
                if (moment(act, t, 1.4f)) {
                    f.sound("block.gravel.break", act.aim.x, 0, act.aim.z, 4f, 0.6f);
                    for (int i = 0; i < gobs.length; i++) {
                        Vector3f at = gob(act, i);
                        f.particle("LARGE_SMOKE", at.x, 0.3f, at.z, 10, 0.8f);
                    }
                }
                if (moment(act, t, 1.9f)) f.sound("block.anvil.land", pos.x, 0, pos.z, 4f, 0.7f);
            }
            case "sweep" -> {
                if (moment(act, t, 0.6f)) f.sound("block.chain.place", pos.x, 1, pos.z, 4f, 0.5f);
                if (moment(act, t, 1.2f) || moment(act, t, 2.2f)) {
                    f.sound("entity.player.attack.sweep", pos.x, 1, pos.z, 4f, 0.4f);
                }
                if (moment(act, t, 1.7f)) f.notice("Back high: duck!", 0xC080FF);
            }
            default -> {
            }
        }
    }

    @Override
    protected void hazards(Act act, int t, float u, List<Hit> hits) {
        switch (act.kind) {
            case "lash" -> {
                if (u >= 1.2f && u < 1.4f) {
                    hits.add(lane(act.origin, act.yaw - 0.35f, 1, lashLength(act), 1.4f));
                    hits.add(lane(act.origin, act.yaw + 0.35f, 1, lashLength(act), 1.4f));
                }
                if (u >= 1.9f && u < 2.1f) hits.add(lane(act.origin, act.yaw, 1, lashLength(act), 1.4f));
            }
            case "swallow" -> {
                if (u >= 1.8f && u < 2.3f) hits.add(spotHit(act.origin.x, act.origin.z, GULP));
            }
            case "belch" -> {
                if (u >= 1.4f && u < 1.6f) {
                    for (int i = 0; i < gobs.length; i++) {
                        Vector3f at = gob(act, i);
                        hits.add(spotHit(at.x, at.z, 1.5f));
                    }
                }
                float r = 2.6f + (u - 1.9f) * 9;
                if (u >= 1.9f && r <= REACH) hits.add(ripple(act.origin.x, act.origin.z, r));
            }
            case "sweep" -> {
                boolean low = u >= 1.2f && u < 2.0f, high = u >= 2.2f && u < 3.0f;
                if (!low && !high) return;
                hits.add(wedge(act.origin, sweepAngle(act, u), 0.16f, 1.5f, REACH, low ? 0 : 1.55f, low ? 0.55f : 3));
            }
            case "job" -> {
                for (float[] blast : blasts) {
                    if (t >= blast[0] && t < blast[0] + 4) hits.add(spotHit(landX, landZ, 2));
                }
                for (float[] gobbet : spat) {
                    if (t >= gobbet[0] && t < gobbet[0] + 4) hits.add(spotHit(gobbet[1], gobbet[2], 1.4f));
                }
            }
            default -> {
            }
        }
    }

    /** The bite of the swallow hauls everyone in; the pull is in the pose so it stops with the move. */
    private void suck(Act act, float u, Frame f) {
        if (!act.kind.equals("swallow") || u < 0.6f || u >= 1.8f) return;
        float pull = stage.option("pull");
        for (Actor actor : stage.actors) {
            float far = actor.distanceXZ(pos.x, pos.z);
            if (far < 0.8f || far > 18) continue;
            f.push(actor.pos.x, actor.pos.z, 0.2f, (pos.x - actor.pos.x) / far * pull, 0,
                    (pos.z - actor.pos.z) / far * pull);
        }
    }

    @Override
    protected Coach dodge(Act act, int t, Actor me) {
        if (act.kind.equals("lash") && act.set && seconds(act, t) < 2.1f) {
            // Stay between the two tongues, then step off the middle where the third comes
            float x = me.pos.x - act.origin.x, z = me.pos.z - act.origin.z;
            float along = x * sin(act.yaw) + z * cos(act.yaw), side = x * cos(act.yaw) - z * sin(act.yaw);
            boolean first = seconds(act, t) < 1.42f;
            if (along > 3.8f && Math.abs(side) < along * 0.36f) {
                float want = first ? 0 : (side < 0 ? -1.6f : 1.6f);
                if (first || Math.abs(side) < 1.3f) {
                    return Coach.run(act.origin.x + sin(act.yaw) * along + cos(act.yaw) * want,
                            act.origin.z + cos(act.yaw) * along - sin(act.yaw) * want,
                            first ? "Between its tongues" : "Off the middle");
                }
                return Coach.NONE;
            }
        }
        if (act.kind.equals("swallow") && act.set && seconds(act, t) < 2.3f) {
            float x = me.pos.x - act.origin.x, z = me.pos.z - act.origin.z;
            float far = Math.max(0.1f, (float) Math.hypot(x, z));
            float toX = act.origin.x + x / far * 7.5f, toZ = act.origin.z + z / far * 7.5f;
            if (Math.hypot(toX, toZ) > YARD - 0.8f) {
                toX = 0;
                toZ = act.origin.z - 7.5f;
            }
            return Coach.run(toX, toZ, "Run from the mouth!");
        }
        return super.dodge(act, t, me);
    }

    // ---- the job: kegs ----

    @Override
    protected void begin(Act act, Frame f) {
        // It lobs them a little to one side of where you are, so there is room to meet each one
        float way = heading(pos, stage.target.pos) + (stage.random.nextBoolean() ? 0.8f : -0.8f);
        Vector3f land = ahead(pos, way, 7);
        if (land.length() > YARD - 2) land.normalize().mul(YARD - 2);
        landX = land.x;
        landZ = land.z;
        volley = new Tasks.Volley(pos.x, 2.4f, pos.z, landX, landZ, act.go + ticks(1.2f), ticks(2.4f), ticks(0.5f));
        blasts.clear();
        spat.clear();
        sent = 0;
    }

    @Override
    protected void work(Act act, int t, Frame f) {
        if (volley.update(f, t)) {
            blasts.add(new float[]{t});
            f.sound("entity.generic.explode", landX, 1, landZ, 3f, 0.9f);
            f.particle("EXPLOSION", landX, 0.6f, landZ, 6, 1);
            replan();
        }
        if (volley.returned() > sent) {
            sent = volley.returned();
            f.sound("entity.generic.explode", pos.x, 2, pos.z, 4f, 0.7f);
            f.particle("EXPLOSION_EMITTER", pos.x, 2.5f, pos.z, 1, 0);
            if (sent < 3) f.notice((3 - sent) + " more!", 0xFFB030);
        }
        if (volley.flying(t)) {
            float[] at = volley.at(t);
            f.prop("keg", "item:tnt", at[0], at[1], at[2], t * 0.3f, 2);
            if (t % 3 == 0) f.particle("SMOKE", at[0], at[1] + 0.5f, at[2], 3, 0.1f);
        }
        if (t >= act.go + stage.warn() - ticks(1.4f) && (spat.isEmpty() || t >= spat.getLast()[0] + ticks(0.9f))) {
            Vector3f on = stage.target.pos;
            spat.add(new float[]{t + ticks(1.6f), on.x, on.z});
            replan();
        }
    }

    @Override
    protected void struck(String id, Actor by) {
        if (id.equals(Tasks.Volley.ID) && volley.strike(now)) replan();
    }

    @Override
    protected boolean done() {
        return volley.returned() >= 3;
    }

    @Override
    protected Coach jobCoach(Act act, int t, Actor me) {
        return volley.coach(me, t, "Punch the keg back");
    }

    // ---- looks ----

    @Override
    protected void arrive(Act act, int t, Frame f) {
        if (t < act.go + ticks(1.4f) && t % 3 == 0) {
            f.particle("LARGE_SMOKE", pos.x, 0.3f, pos.z, 14, 2.4f);
            f.sound("block.gravel.break", pos.x, 0, pos.z, 4f, 0.5f);
        }
        if (moment(act, t, 1.5f)) f.sound("entity.warden.roar", pos.x, 2, pos.z, 3f, 0.6f);
    }

    /** A chain thrown along the floor from its mouth: from one height to another, so far. */
    private void tongue(Frame f, int which, Act act, float way, float length, float y, float tipY) {
        Vector3f root = ahead(act.origin, way, 1);
        float run = Math.max(0.1f, length - 1);
        f.bone(chains[which]).at(root.x, y, root.z).rotY(way).rotX(-Math.atan2(tipY - y, run))
                .scale(1, 1, (float) Math.hypot(run, tipY - y));
    }

    @Override
    protected void pose(Act act, int t, float u, Frame f) {
        suck(act, u, f);
        boolean[] used = new boolean[2];
        if (act.kind.equals("lash") && act.set) {
            float length = lashLength(act);
            if (u >= 1.15f && u < 1.55f) {
                float out = clamp01((u - 1.15f) / 0.07f) * (1 - clamp01((u - 1.4f) / 0.15f));
                for (int i = 0; i < 2; i++) {
                    tongue(f, i, act, act.yaw + (i == 0 ? -0.35f : 0.35f), 1 + (length - 1) * out, 1.4f, 0.3f);
                    used[i] = true;
                }
            } else if (u >= 1.85f && u < 2.25f) {
                float out = clamp01((u - 1.85f) / 0.07f) * (1 - clamp01((u - 2.1f) / 0.15f));
                tongue(f, 0, act, act.yaw, 1 + (length - 1) * out, 1.4f, 0.3f);
                used[0] = true;
            }
        } else if (act.kind.equals("sweep") && act.set && u >= 1.2f && u < 3.0f) {
            float way = sweepAngle(act, u);
            float y = u < 2.0f ? 0.3f : u < 2.2f ? lerp(0.3f, 1.9f, (u - 2.0f) / 0.2f) : 1.9f;
            tongue(f, 0, act, way, Math.min(REACH, reach(act.origin, way, YARD)), y, y);
            used[0] = true;
        }
        if (act.kind.equals("sweep") && act.set && u < 1.2f) {
            Vector3f a = ahead(act.origin, act.yaw - 1.6f, 1.5f);
            Vector3f b = ahead(act.origin, act.yaw - 1.6f, reach(act.origin, act.yaw - 1.6f, YARD));
            strip(f, HOP, a.x, a.z, b.x, b.z, 0.8f);
        }
        for (int i = 0; i < 2; i++) {
            if (!used[i]) f.bone(chains[i]).hide();
        }
        boolean sucking = act.kind.equals("swallow") && act.set && u >= 0.5f && u < 1.8f;
        for (int i = 0; i < drawn.length; i++) {
            if (!sucking) {
                f.bone(drawn[i]).hide();
                continue;
            }
            float r = 2 + 7 * ((3 - u * 1.3f + i / 3f) % 1);
            f.bone(drawn[i]).at(act.origin.x, 0.5f, act.origin.z).scale(r, 1, r);
        }
        if (act.kind.equals("swallow") && act.set && u < 2.3f) loop(f, RED, act.origin.x, act.origin.z, GULP);
        for (int i = 0; i < gobs.length; i++) {
            Frame.State state = f.bone(gobs[i]);
            if (!act.kind.equals("belch") || !act.set || u < 0.9f || u >= 1.65f) {
                state.hide();
                continue;
            }
            Vector3f to = gob(act, i);
            float k = clamp01((u - 0.9f) / 0.5f);
            state.at(act.origin.x + (to.x - act.origin.x) * k, 2 * (1 - k) + 0.4f * k + 4 * k * (1 - k) * 4,
                    act.origin.z + (to.z - act.origin.z) * k).rotY(k * 5 + i).rotX(k * 4);
        }
        if (act.kind.equals("job") && working(act, t)) loop(f, RED, landX, landZ, 2);
    }
}
