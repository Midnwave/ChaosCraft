package com.blockforge.chaoscraft.modes.chain.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/**
 * The gaol's gallows, got up on two stilt legs with iron weights swinging from its beam. It stamps three
 * long strides your way, swings its weights high round the yard and then low back again, drops a line of
 * them, and whirls them so wide that the only clear ground is between its own legs. Its trick: cut the
 * lashings at both knees and it topples. Times match the cc_gallows_strider model.
 */
public class GallowsStrider extends Fiend {
    private static final float[] STEPS = {1.2f, 1.8f, 2.4f};
    private static final float SWEEP = 7.8f, UNDER = 2.8f;

    private final Bone[] weights = new Bone[5], chains = new Bone[5];
    private final Bone[] lashings = new Bone[2];

    private Tasks.WeakPoints knees;
    private float held;
    private final float[][] knee = new float[2][];
    private final List<float[]> falls = new ArrayList<>();
    private Act current;

    @Override
    public String model() {
        return "cc_gallows_strider";
    }

    @Override
    protected List<Move> moves() {
        return List.of(new Move("stride", 1.2f, 3.2f), new Move("sway", 1.3f, 3.7f), new Move("drop", 1.4f, 3.0f),
                new Move("straddle", 1.3f, 2.8f));
    }

    @Override
    protected float jobSeconds() {
        return 15;
    }

    @Override
    protected String task() {
        return "Cut the lashings at both its knees!";
    }

    @Override
    protected void blocks() {
        for (int i = 0; i < weights.length; i++) {
            Bone weight = weights[i] = bone();
            for (Part part : Shapes.orb("polished_blackstone", 0.62f)) weight.add(part.ghost());
            weight.add(Part.box("iron_block", 0, 0, 0, 1.45f, 0.2f, 0.2f).ghost());
            weight.add(Part.box("iron_block", 0, 0, 0, 0.2f, 0.2f, 1.45f).ghost());
            Bone chain = chains[i] = bone();
            for (int k = 0; k < 8; k++) {
                chain.add(Part.box("iron_chain[axis=z]", 0, 0, (k + 0.5f) / 8, 0.45f, 0.45f, 1 / 8f).ghost());
            }
        }
        for (int i = 0; i < 2; i++) {
            lashings[i] = bone();
            lashings[i].add(Part.box("yellow_wool", 0, 0, 0, 0.9f, 0.22f, 0.9f).ghost().glow(0xFFD040));
            lashings[i].add(Part.box("yellow_wool", 0, -0.4f, 0, 0.9f, 0.22f, 0.9f).ghost().glow(0xFFD040));
        }
    }

    @Override
    protected boolean unmarked(Hit hit) {
        return current != null && current.kind.equals("straddle");
    }

    @Override
    protected Vector3f spot(Act act) {
        return switch (act.kind) {
            case "job" -> beside(6.5f);
            case "stride" -> beside(7);
            case "drop" -> beside(6);
            case "sway" -> beside(4.5f);
            default -> beside(5);
        };
    }

    // ---- the moves ----

    private Vector3f footfallSpot(Act act, int i) {
        float far = Math.max(3, away(act.origin, act.aim));
        return local(act.origin, act.yaw, i == 1 ? -0.7f : 0.7f, far + (i - 1) * 2.4f);
    }

    /** How far the beam has turned in the swing, as the model has it. */
    private float turned(float u) {
        if (u < 2.0f) return lerp(1.6f, -1.57f, clamp01((u - 1.3f) / 0.6f));
        return lerp(-1.57f, 1.57f, clamp01((u - 2.2f) / 1.0f));
    }

    private float weightAngle(Act act, int side, float u) {
        return act.yaw + side * (float) Math.PI / 2 - turned(u);
    }

    private Vector3f dropSpot(Act act, int i) {
        return ahead(act.origin, act.yaw, 2 + 2 * i);
    }

    @Override
    protected void attack(Act act, int t, float u, Frame f) {
        switch (act.kind) {
            case "stride" -> {
                float far = Math.max(3, away(act.origin, act.aim)) + 1.4f;
                Vector3f to = ahead(act.origin, act.yaw, Math.min(far, reach(act.origin, act.yaw, ROAM)));
                Vector3f at = new Vector3f(act.origin).lerp(to, smooth((u - 0.9f) / 1.7f));
                pos.set(at);
                for (int i = 0; i < 3; i++) {
                    if (!moment(act, t, STEPS[i])) continue;
                    Vector3f foot = footfallSpot(act, i);
                    f.sound("block.anvil.land", foot.x, 0, foot.z, 3f, 0.5f);
                    f.sound("block.wood.break", foot.x, 0, foot.z, 4f, 0.5f);
                    f.particle("LARGE_SMOKE", foot.x, 0.3f, foot.z, 24, 1.2f);
                }
            }
            case "sway" -> {
                if (moment(act, t, 0.5f)) f.sound("block.chain.place", pos.x, 5, pos.z, 4f, 0.5f);
                if (moment(act, t, 0.5f)) f.notice("High: duck! Low: jump!", 0xC080FF);
                if (moment(act, t, 1.3f) || moment(act, t, 2.2f)) {
                    f.sound("entity.player.attack.sweep", pos.x, 2, pos.z, 4f, 0.4f);
                    f.sound("entity.ender_dragon.flap", pos.x, 2, pos.z, 4f, 0.5f);
                }
            }
            case "drop" -> {
                if (moment(act, t, 0.5f)) f.sound("block.chain.place", pos.x, 6, pos.z, 4f, 0.6f);
                for (int i = 0; i < 5; i++) {
                    if (!moment(act, t, 1.4f + 0.15f * i)) continue;
                    Vector3f at = dropSpot(act, i);
                    f.sound("block.anvil.land", at.x, 0, at.z, 2f, 0.8f + i * 0.1f);
                    f.particle("LARGE_SMOKE", at.x, 0.3f, at.z, 14, 0.9f);
                }
            }
            case "straddle" -> {
                if (moment(act, t, 0.4f)) f.notice("Under it, between its legs!", 0x60FF80);
                if (moment(act, t, 0.7f)) f.sound("block.wood.break", pos.x, 3, pos.z, 4f, 0.6f);
                if (moment(act, t, 1.3f)) {
                    f.sound("entity.player.attack.sweep", pos.x, 2, pos.z, 4f, 0.3f);
                    f.sound("block.bell.use", pos.x, 2, pos.z, 4f, 0.5f);
                    burst(f, "LARGE_SMOKE", pos.x, pos.z, 6, 28);
                }
                if (u >= 1.3f && u < 2.0f && t % 2 == 0) burst(f, "CRIT", pos.x, pos.z, 4.5f, 16);
            }
            default -> {
            }
        }
    }

    @Override
    protected void hazards(Act act, int t, float u, List<Hit> hits) {
        switch (act.kind) {
            case "stride" -> {
                for (int i = 0; i < 3; i++) {
                    if (u < STEPS[i] || u >= STEPS[i] + 0.15f) continue;
                    Vector3f foot = footfallSpot(act, i);
                    hits.add(spotHit(foot.x, foot.z, 1.7f));
                }
            }
            case "sway" -> {
                boolean high = u >= 1.3f && u < 1.9f, low = u >= 2.2f && u < 3.2f;
                if (!high && !low) return;
                for (int side = -1; side <= 1; side += 2) {
                    hits.add(wedge(act.origin, weightAngle(act, side, u), 0.22f, 1, SWEEP, high ? 1.6f : 0,
                            high ? 3 : 0.55f));
                }
            }
            case "drop" -> {
                for (int i = 0; i < 5; i++) {
                    if (u < 1.4f + 0.15f * i || u >= 1.55f + 0.15f * i) continue;
                    Vector3f at = dropSpot(act, i);
                    hits.add(spotHit(at.x, at.z, 1.3f));
                }
            }
            case "straddle" -> {
                if (u >= 1.3f && u < 1.55f) hits.add(wedge(act.origin, 0, (float) Math.PI, UNDER, 24, 0, 2.4f));
            }
            case "job" -> {
                for (float[] fall : falls) {
                    if (t >= fall[0] && t < fall[0] + 4) hits.add(spotHit(fall[1], fall[2], 1.4f));
                }
            }
            default -> {
            }
        }
    }

    // ---- the job: its knees ----

    @Override
    protected void begin(Act act, Frame f) {
        held = heading(pos, stage.target.pos);
        yaw = held;
        knees = new Tasks.WeakPoints();
        for (int i = 0; i < 2; i++) {
            Vector3f at = local(pos, held, i == 0 ? 1.05f : -1.05f, 0);
            knee[i] = new float[]{at.x, at.z};
            knees.add("knee" + i, at.x, 1.7f, at.z, 0.8f, 3);
        }
        falls.clear();
        animate("channel", act.go);
    }

    @Override
    protected void jobFacing(Act act, int t) {
        yaw = held;
    }

    @Override
    protected void work(Act act, int t, Frame f) {
        knees.declare(f);
        if (t >= act.go + stage.warn() - ticks(1.4f) && (falls.isEmpty() || t >= falls.getLast()[0])) {
            Vector3f on = stage.target.pos;
            falls.add(new float[]{t + ticks(1.6f), on.x, on.z});
            replan();
        }
        for (float[] fall : falls) {
            if (t == (int) fall[0]) {
                f.sound("block.anvil.land", fall[1], 0, fall[2], 2f, 0.8f);
                f.particle("LARGE_SMOKE", fall[1], 0.3f, fall[2], 14, 0.9f);
            }
        }
    }

    @Override
    protected void struck(String id, Actor by) {
        if (knees.strike(id, now)) replan();
    }

    @Override
    protected boolean done() {
        return knees.allBroken();
    }

    @Override
    protected Coach jobCoach(Act act, int t, Actor me) {
        return knees.coach(me, "Cut its knee lashings");
    }

    // ---- looks ----

    @Override
    protected void footfall(int t, Frame f) {
        if (t % 12 == 0) {
            f.sound("block.wood.step", pos.x, 0, pos.z, 4f, 0.5f);
            f.sound("block.chain.step", pos.x, 3, pos.z, 3f, 0.5f);
        }
    }

    @Override
    protected void arrive(Act act, int t, Frame f) {
        if (moment(act, t, 0.3f)) f.sound("block.wooden_door.open", pos.x, 3, pos.z, 4f, 0.5f);
        if (moment(act, t, 1.7f)) {
            f.sound("block.bell.use", pos.x, 5, pos.z, 4f, 0.5f);
            f.particle("LARGE_SMOKE", pos.x, 0.3f, pos.z, 30, 2);
        }
    }

    private void hang(Frame f, int i, Vector3f from, Vector3f to) {
        f.bone(weights[i]).at(to.x, to.y, to.z);
        float flat = (float) Math.hypot(to.x - from.x, to.z - from.z);
        f.bone(chains[i]).at(from.x, from.y, from.z).rotY(heading(from, to)).rotX(-Math.atan2(to.y - from.y, flat))
                .scale(1, 1, Math.max(0.1f, from.distance(to)));
    }

    @Override
    protected void pose(Act act, int t, float u, Frame f) {
        current = act;
        boolean[] used = new boolean[5];
        if (act.kind.equals("sway") && act.set && u >= 1.0f && u < 3.3f) {
            float y = u < 1.95f ? 2.1f : u < 2.2f ? lerp(2.1f, 0.4f, (u - 1.95f) / 0.25f) : 0.4f;
            for (int i = 0; i < 2; i++) {
                float a = weightAngle(act, i == 0 ? -1 : 1, Math.max(1.3f, u));
                Vector3f from = new Vector3f(act.origin.x, Math.max(y + 0.4f, 3), act.origin.z);
                Vector3f to = ahead(act.origin, a, SWEEP - 1.2f);
                to.y = y;
                hang(f, i, from, to);
                used[i] = true;
            }
        } else if (act.kind.equals("drop") && act.set && u >= 0.9f && u < 2.3f) {
            for (int i = 0; i < 5; i++) {
                Vector3f at = dropSpot(act, i);
                float due = 1.4f + 0.15f * i;
                at.y = u < due - 0.3f ? 6.5f : lerp(6.5f, 0.6f, clamp01((u - due + 0.3f) / 0.3f));
                Vector3f from = new Vector3f(at.x, 9, at.z);
                hang(f, i, from, at);
                used[i] = true;
            }
        }
        boolean on = act.kind.equals("job") && act.set && t >= act.go && t < failAt(act) && !finished(act);
        if (on) {
            int k = 0;
            for (float[] fall : falls) {
                float left = fall[0] - t;
                if (left < -4 || left > 14 || k >= 2) continue;
                Vector3f at = new Vector3f(fall[1], 0.6f + Math.max(0, left) * 0.5f, fall[2]);
                hang(f, k, new Vector3f(at.x, at.y + 2.5f, at.z), at);
                used[k++] = true;
            }
        }
        for (int i = 0; i < 5; i++) {
            if (used[i]) continue;
            f.bone(weights[i]).hide();
            f.bone(chains[i]).hide();
        }
        for (int i = 0; i < 2; i++) {
            if (on && !knees.broken("knee" + i)) {
                float shake = knees.health("knee" + i) < 3 ? 0.08f * sin(t * 2.2) : 0;
                f.bone(lashings[i]).at(knee[i][0] + shake, 1.9f, knee[i][1]).rotY(held);
            } else {
                f.bone(lashings[i]).hide();
            }
        }
        if (act.kind.equals("straddle") && act.set && u < 1.55f) loop(f, SAFE, act.origin.x, act.origin.z, UNDER - 0.3f);
        if (act.kind.equals("straddle") && act.set && u < 1.55f) loop(f, RED, act.origin.x, act.origin.z, UNDER + 0.2f);
    }

    @Override
    protected int[] loopCount() {
        return new int[]{7, 2, 0, 1};
    }
}
