package com.blockforge.chaoscraft.modes.fluffy.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/**
 * Duchess Fluffernoodle. A spray of spit at head height, a neck that slams down and then sweeps your
 * ankles, and a shake that closes a ring of wool on her with one way through. Then gather up her wool.
 */
public class NoodleAlpaca extends PetBoss {
    private static final float SPRAY = 0.77f, SPRAY_HALF = 0.3f;
    private static final float SWING = 1.4f, SWING_HALF = 0.35f;
    /** Half the way through the ring of wool, radians. */
    private static final float GAP = 0.61f;
    private static final int PUFFS = 6, RING = 36;

    private Bone sprayWarn, spray, slam, swingWarn, swing, way;
    private Bone[] wool, fluff, puddles, drops;

    private Tasks.Pickups gather;
    /** Spit lobbed while you gather: the tick it lands and where. */
    private final List<float[]> lobbed = new ArrayList<>();
    private float nextLob;

    @Override
    public String model() {
        return "cc_fl_alpaca";
    }

    @Override
    protected List<Move> moves() {
        return List.of(new Move("spit", 1.2f, 3.2f), new Move("noodle", 1.2f, 3.2f), new Move("shake", 1.0f, 3.2f));
    }

    @Override
    protected float jobSeconds() {
        return 16;
    }

    @Override
    protected String task() {
        return "Her wool is everywhere! Gather all six puffs";
    }

    @Override
    protected String stepSound() {
        return "entity.llama.step";
    }

    @Override
    protected void blocks() {
        sprayWarn = wedgeBone("white_stained_glass", SPRAY + SPRAY_HALF, 1, 9);
        spray = wedgeBone("lime_stained_glass", SPRAY_HALF, 1, 9);
        slam = stripBone("red_stained_glass");
        swingWarn = wedgeBone("yellow_stained_glass", SWING + SWING_HALF, 1, 6.5f);
        swing = wedgeBone("orange_stained_glass", SWING_HALF, 1, 6.5f);
        way = stripBone("lime_stained_glass");
        wool = new Bone[RING];
        for (int i = 0; i < RING; i++) {
            wool[i] = prop();
            FluffyShapes.add(wool[i], i % 3 == 0 ? "pink_wool" : "white_wool", 0, 0.45f + (i % 2) * 0.2f, 0, 1, 0.9f, 0.9f);
        }
        fluff = new Bone[PUFFS];
        for (int i = 0; i < PUFFS; i++) {
            fluff[i] = prop();
            FluffyShapes.ball(fluff[i], i % 2 == 0 ? "white_wool" : "pink_wool", 0, 0.5f, 0, 0.45f);
        }
        puddles = new Bone[3];
        drops = new Bone[3];
        for (int i = 0; i < 3; i++) {
            puddles[i] = discBone("lime_stained_glass");
            drops[i] = prop();
            FluffyShapes.ball(drops[i], "slime_block", 0, 0, 0, 0.45f);
        }
    }

    @Override
    protected void aim(Act act) {
        if (act.kind.equals("shake")) {
            // The way through is off to whichever side has more room
            Vector3f a = ahead(act.origin, act.yaw + 1.3f, 5), b = ahead(act.origin, act.yaw - 1.3f, 5);
            act.v[0] = act.yaw + (a.lengthSquared() < b.lengthSquared() ? 1.3f : -1.3f);
        }
    }

    private static float sprayed(Act act, float u) {
        return act.yaw + SPRAY - 2 * SPRAY * clamp01((u - 1.2f) / 1.2f);
    }

    private static float swung(Act act, float u) {
        return act.yaw + SWING - 2 * SWING * clamp01((u - 1.9f) / 0.6f);
    }

    private static float closing(float u) {
        return 10 - 9 * clamp01((u - 1) / 1.6f);
    }

    @Override
    protected void hazards(Act act, int t, float u, List<Hit> hits) {
        switch (act.kind) {
            case "spit" -> {
                if (during(act, t, 1.2f, 2.4f)) {
                    hits.add(wedge(act.origin, sprayed(act, u), SPRAY_HALF, 1, 9, 1.5f, 3));
                }
            }
            case "noodle" -> {
                if (during(act, t, 1.2f, 1.35f)) hits.add(lane(act.origin, act.yaw, 0.5f, 6.5f, 1.8f, 2.4f));
                if (during(act, t, 1.9f, 2.5f)) {
                    hits.add(wedge(act.origin, swung(act, u), SWING_HALF, 1, 6.5f, 0, 0.55f));
                }
            }
            case "shake" -> {
                if (during(act, t, 1.0f, 2.6f)) {
                    float r = closing(u), gap = act.v[0];
                    hits.add(new Hit.Sector(act.origin.x, act.origin.z, Math.max(0, r - 0.5f), r + 0.5f, gap + GAP,
                            gap + 2 * PI - GAP, 0, 2.4f));
                }
            }
            case "job" -> {
                for (float[] lob : lobbed) {
                    if (t >= lob[0] && t < lob[0] + 4) hits.add(new Hit.Circle(lob[1], lob[2], 1.6f, 0, 2.4f));
                }
            }
            default -> {}
        }
    }

    @Override
    protected void attack(Act act, int t, float u, Frame f) {
        switch (act.kind) {
            case "spit" -> {
                if (moment(act, t, 0.3f)) f.sound("entity.llama.ambient", pos.x, 3, pos.z, 4f, 0.7f);
                if (during(act, t, 1.2f, 2.4f) && t % 2 == 0) {
                    float a = sprayed(act, u);
                    for (int r = 3; r <= 8; r += 2) {
                        Vector3f at = ahead(act.origin, a, r);
                        f.particle("SPIT", at.x, 2.1f, at.z, 3, 0.3f);
                    }
                    if (t % 4 == 0) f.sound("entity.llama.spit", pos.x, 3, pos.z, 4f, 0.9f);
                }
            }
            case "noodle" -> {
                if (moment(act, t, 0.3f)) f.sound("entity.llama.angry", pos.x, 3, pos.z, 4f, 0.8f);
                if (moment(act, t, 1.2f)) {
                    Vector3f at = ahead(act.origin, act.yaw, 4.5f);
                    f.sound("entity.player.attack.strong", at.x, 0, at.z, 4f, 0.6f);
                    f.particle("LARGE_SMOKE", at.x, 0.3f, at.z, 16, 1);
                }
                if (moment(act, t, 1.9f)) f.sound("entity.player.attack.sweep", pos.x, 0, pos.z, 4f, 0.7f);
            }
            case "shake" -> {
                if (moment(act, t, 0.2f)) f.sound("entity.llama.angry", pos.x, 3, pos.z, 4f, 0.6f);
                if (moment(act, t, 1.0f)) f.sound("entity.sheep.shear", pos.x, 3, pos.z, 4f, 0.6f);
                if (during(act, t, 1.0f, 2.6f) && t % 4 == 0) {
                    f.sound("block.wool.place", pos.x, 2, pos.z, 4f, 0.8f);
                    f.particle("CLOUD", pos.x, 3, pos.z, 12, 1.4f);
                }
            }
            default -> {}
        }
    }

    @Override
    protected void begin(Act act, Frame f) {
        gather = new Tasks.Pickups();
        List<Vector3f> spots = new ArrayList<>();
        for (int tries = 0; spots.size() < PUFFS; tries++) {
            double a = stage.random.nextFloat() * 2 * Math.PI;
            float r = 3 + stage.random.nextFloat() * 6;
            Vector3f at = new Vector3f(sin(a) * r, 0, cos(a) * r);
            boolean clear = stage.target.distanceXZ(at.x, at.z) >= 4.5f
                    && spots.stream().allMatch(other -> flat(other, at) >= 3);
            if (clear || tries > 300 && stage.target.distanceXZ(at.x, at.z) >= 4) {
                spots.add(at);
                gather.add(at.x, at.z);
                f.particle("CLOUD", at.x, 1, at.z, 6, 0.4f);
            }
        }
        lobbed.clear();
        nextLob = 1.5f;
    }

    @Override
    protected void work(Act act, int t, Frame f) {
        int got = gather.take(stage.actors);
        if (got >= 0) {
            float x = gather.x(got), z = gather.z(got);
            for (Actor actor : stage.actors) {
                if (actor.distanceXZ(x, z) <= 1.4f) {
                    stage.release(actor);
                    break;
                }
            }
            f.sound("entity.item.pickup", x, 1, z, 3f, 1.2f);
            f.particle("HEART", x, 1.5f, z, 4, 0.4f);
        }
        if (seconds(act, t) >= nextLob) {
            lobbed.add(new float[]{t + ticks(1.3f), stage.target.pos.x, stage.target.pos.z});
            nextLob += 1.8f;
            f.sound("entity.llama.spit", pos.x, 3, pos.z, 4f, 0.7f);
            replan();
        }
        for (float[] lob : lobbed) {
            if (t == (int) lob[0]) {
                f.sound("block.wool.fall", lob[1], 0, lob[2], 3f, 1.4f);
                f.particle("ITEM_SLIME", lob[1], 0.3f, lob[2], 20, 1.2f);
            }
        }
    }

    @Override
    protected boolean done() {
        return gather.all();
    }

    @Override
    protected Coach jobCoach(Act act, int t, Actor me) {
        return gather.coach(me, "Gather her wool!");
    }

    @Override
    protected Coach moveCoach(Act act, int t, Actor me) {
        float u = seconds(act, t);
        if (!act.kind.equals("shake") || u >= 2.6f) return super.moveCoach(act, t, me);
        // Get into the gap's line before the ring reaches you
        float out = Math.max(2.5f, Math.min(6, me.distanceXZ(act.origin.x, act.origin.z)));
        Vector3f at = within(ahead(act.origin, act.v[0], out), 11);
        return Coach.run(at.x, at.z, "Get through the gap!");
    }

    @Override
    protected void pose(Act act, int t, Frame f) {
        float u = seconds(act, t);
        if (!act.set || t < act.commit) return;
        switch (act.kind) {
            case "spit" -> {
                if (u < 1.2f) fan(f, sprayWarn, act.origin, act.yaw);
                if (u < 2.4f) fan(f, spray, act.origin, sprayed(act, u));
            }
            case "noodle" -> {
                if (u < 1.35f) strip(f, slam, act.origin, act.yaw, 0.5f, 6.5f, 1.8f);
                if (u >= 1.35f && u < 1.9f) fan(f, swingWarn, act.origin, act.yaw);
                if (u >= 1.35f && u < 2.5f) fan(f, swing, act.origin, swung(act, u));
            }
            case "shake" -> {
                if (u >= 2.6f) return;
                float r = closing(u), gap = act.v[0];
                strip(f, way, act.origin, gap, 1, 9, 1.2f);
                for (int i = 0; i < RING; i++) {
                    float a = gap + GAP + (2 * PI - 2 * GAP) * (i + 0.5f) / RING;
                    Vector3f at = ahead(act.origin, a, r);
                    put(f, wool[i]).at(at.x, 0, at.z).rotY(a);
                }
            }
            case "job" -> poseWool(act, t, f);
            default -> {}
        }
    }

    private void poseWool(Act act, int t, Frame f) {
        if (t < act.go || gather == null || t >= failAt(act) || finished(act)) return;
        for (int i = 0; i < gather.size(); i++) {
            if (gather.taken(i)) continue;
            put(f, fluff[i]).at(gather.x(i), Math.abs(sin(t * 0.15f + i)) * 0.3f, gather.z(i)).rotY(t * 0.04f);
        }
        Vector3f mouth = ahead(pos, yaw, 1.5f);
        for (int i = lobbed.size() - 1, n = 0; i >= 0 && n < puddles.length; i--) {
            float[] lob = lobbed.get(i);
            if (t >= lob[0] + 4) continue;
            disc(f, puddles[n], lob[1], lob[2], 1.6f);
            float k = 1 - clamp01((lob[0] - t) / (float) ticks(1.3f));
            if (t < lob[0]) {
                put(f, drops[n]).at(lerp(mouth.x, lob[1], k), lerp(3.5f, 0.3f, k) + 3 * sin(PI * k),
                        lerp(mouth.z, lob[2], k));
            }
            n++;
        }
    }
}
