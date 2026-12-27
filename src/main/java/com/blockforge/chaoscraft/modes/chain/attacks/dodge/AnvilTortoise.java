package com.blockforge.chaoscraft.modes.chain.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/**
 * An old forge tortoise with an anvil bedded in its shell. It shoots its neck out to bite, draws in and
 * sends its whole shell spinning across the yard and back, stamps rings out of the floor and blows a head
 * high sheet of steam round its front. Its trick: it hurls itself at you shell first. Punch it back into the
 * wall, three times, and it lands on its back. Times match the cc_anvil_tortoise model.
 */
public class AnvilTortoise extends Fiend {
    private static final float SHELL = 2.0f;

    private final Bone[] puffs = new Bone[5];

    private Tasks.Volley volley;
    private float landX, landZ, fromX, fromZ;
    private final List<float[]> crashes = new ArrayList<>(), sparks = new ArrayList<>();
    private int sent;

    @Override
    public String model() {
        return "cc_anvil_tortoise";
    }

    @Override
    protected List<Move> moves() {
        return List.of(new Move("bite", 1.2f, 2.6f), new Move("spin", 1.4f, 3.4f), new Move("quake", 1.3f, 3.3f),
                new Move("steam", 1.3f, 3.2f));
    }

    @Override
    protected float jobSeconds() {
        return 16;
    }

    @Override
    protected String task() {
        return "It is flinging itself at you. Punch the shell back into the wall!";
    }

    @Override
    protected void blocks() {
        for (int i = 0; i < puffs.length; i++) {
            puffs[i] = bone();
            for (Part part : Shapes.orb("white_stained_glass", 0.45f)) puffs[i].add(part.ghost());
        }
    }

    @Override
    protected Vector3f spot(Act act) {
        if (act.kind.equals("job")) {
            // Its back to the far wall, so it has the whole yard to throw itself across
            Vector3f far = new Vector3f(-stage.target.pos.x, 0, -stage.target.pos.z);
            if (far.lengthSquared() < 1) far.set(0, 0, 1);
            return far.normalize().mul(9);
        }
        return switch (act.kind) {
            case "bite" -> beside(4);
            case "spin" -> beside(7);
            default -> beside(5);
        };
    }

    // ---- the moves ----

    private float run(Act act) {
        return Math.min(reach(act.origin, act.yaw, ROAM + 1), away(act.origin, act.aim) + 2);
    }

    /** How far out the spinning shell is: out, a beat, and back. */
    private float slid(float u) {
        if (u < 2.25f) return smooth((u - 1.4f) / 0.8f);
        return 1 - smooth((u - 2.3f) / 0.75f);
    }

    private float breath(Act act, float u) {
        return act.yaw + 1.4f - 2.8f * clamp01((u - 1.3f) / 1.2f);
    }

    @Override
    protected void attack(Act act, int t, float u, Frame f) {
        switch (act.kind) {
            case "bite" -> {
                if (moment(act, t, 0.6f)) f.sound("entity.turtle.ambient_land", pos.x, 1, pos.z, 4f, 0.5f);
                if (moment(act, t, 1.2f)) {
                    f.sound("entity.fox.bite", pos.x, 1, pos.z, 4f, 0.5f);
                    f.sound("block.anvil.place", pos.x, 1, pos.z, 4f, 0.7f);
                    for (float d = 2; d <= 5.5f; d += 0.7f) {
                        Vector3f at = ahead(act.origin, act.yaw, d);
                        f.particle("CRIT", at.x, 0.8f, at.z, 5, 0.4f);
                    }
                }
            }
            case "spin" -> {
                pos.set(ahead(act.origin, act.yaw, run(act) * slid(u)));
                if (moment(act, t, 0.9f)) f.sound("block.iron_trapdoor.close", pos.x, 1, pos.z, 4f, 0.5f);
                if (u >= 1.4f && u < 3.0f) {
                    if (t % 3 == 0) f.sound("block.grindstone.use", pos.x, 0, pos.z, 3f, 0.6f);
                    f.particle("LAVA", pos.x, 0.4f, pos.z, 2, 1.4f);
                    f.particle("LARGE_SMOKE", pos.x, 0.2f, pos.z, 4, 1.2f);
                }
            }
            case "quake" -> {
                if (moment(act, t, 0.6f)) f.sound("entity.ravager.roar", pos.x, 2, pos.z, 2f, 0.6f);
                for (float at : new float[]{1.3f, 2.3f}) {
                    if (!moment(act, t, at)) continue;
                    f.sound("block.anvil.land", pos.x, 0, pos.z, 4f, 0.5f);
                    burst(f, "LARGE_SMOKE", pos.x, pos.z, 2.4f, 22);
                }
            }
            case "steam" -> {
                if (moment(act, t, 0.5f)) f.sound("block.lava.extinguish", pos.x, 2, pos.z, 4f, 0.5f);
                if (moment(act, t, 0.5f)) f.notice("Steam: get your head down!", 0xE0E0E0);
                if (u < 1.3f && t % 4 == 0) f.particle("LARGE_SMOKE", pos.x, 3.2f, pos.z, 8, 0.4f);
                if (u >= 1.3f && u < 2.5f) {
                    if (t % 4 == 0) f.sound("block.lava.extinguish", pos.x, 1.5f, pos.z, 3f, 1.4f);
                    for (float d = 2; d <= 8.5f; d += 1.3f) {
                        Vector3f at = ahead(act.origin, breath(act, u), d);
                        f.particle("CLOUD", at.x, 1.9f, at.z, 4, 0.25f);
                    }
                }
            }
            default -> {
            }
        }
    }

    @Override
    protected void hazards(Act act, int t, float u, List<Hit> hits) {
        switch (act.kind) {
            case "bite" -> {
                if (u >= 1.2f && u < 1.4f) hits.add(lane(act.origin, act.yaw, 0.8f, 5.6f, 1.6f));
            }
            case "spin" -> {
                if (u < 1.4f || u >= 3.0f) return;
                Vector3f at = ahead(act.origin, act.yaw, run(act) * slid(u));
                hits.add(spotHit(at.x, at.z, SHELL));
            }
            case "quake" -> {
                for (float from : new float[]{1.3f, 2.3f}) {
                    float r = 2.6f + (u - from) * 9;
                    if (u >= from && r <= 12) hits.add(ripple(act.origin.x, act.origin.z, r));
                }
            }
            case "steam" -> {
                if (u >= 1.3f && u < 2.5f) hits.add(wedge(act.origin, breath(act, u), 0.2f, 1.5f, 9, 1.55f, 3));
            }
            case "job" -> {
                for (float[] crash : crashes) {
                    if (t >= crash[0] && t < crash[0] + 4) hits.add(spotHit(landX, landZ, 2.4f));
                }
                for (float[] spark : sparks) {
                    if (t >= spark[0] && t < spark[0] + 4) hits.add(spotHit(spark[1], spark[2], 1.4f));
                }
            }
            default -> {
            }
        }
    }

    // ---- the job: bat it back ----

    @Override
    protected void begin(Act act, Frame f) {
        fromX = pos.x;
        fromZ = pos.z;
        float way = heading(pos, new Vector3f()) + (stage.random.nextBoolean() ? 0.3f : -0.3f);
        Vector3f land = ahead(pos, way, 11.5f);
        if (land.length() > YARD - 2.5f) land.normalize().mul(YARD - 2.5f);
        landX = land.x;
        landZ = land.z;
        volley = new Tasks.Volley(fromX, 1, fromZ, landX, landZ, act.go + ticks(1.4f), ticks(2.3f), ticks(0.7f));
        crashes.clear();
        sparks.clear();
        sent = 0;
        animate("whirl", act.go);
    }

    @Override
    protected void jobFacing(Act act, int t) {
        face(new Vector3f(landX, 0, landZ), 12);
    }

    @Override
    protected void work(Act act, int t, Frame f) {
        if (volley.update(f, t)) {
            crashes.add(new float[]{t});
            f.sound("block.anvil.land", landX, 0, landZ, 4f, 0.5f);
            f.particle("EXPLOSION", landX, 0.6f, landZ, 8, 1.4f);
            replan();
        }
        if (volley.returned() > sent) {
            sent = volley.returned();
            f.sound("entity.generic.explode", fromX, 1, fromZ, 4f, 0.6f);
            f.sound("block.anvil.destroy", fromX, 1, fromZ, 4f, 0.6f);
            f.particle("EXPLOSION_EMITTER", fromX, 1.5f, fromZ, 1, 0);
            if (sent < 3) f.notice((3 - sent) + " more!", 0xFFB030);
        }
        if (volley.flying(t)) {
            float[] at = volley.at(t);
            pos.set(at[0], 0, at[2]);
            if (t % 3 == 0) f.sound("block.grindstone.use", pos.x, 0, pos.z, 3f, volley.returning() ? 1.4f : 0.7f);
            f.particle("LAVA", pos.x, 0.3f, pos.z, 2, 1);
        }
        if (t >= act.go + stage.warn() - ticks(1.4f) && (sparks.isEmpty() || t >= sparks.getLast()[0] + ticks(1.1f))) {
            Vector3f on = stage.target.pos;
            sparks.add(new float[]{t + ticks(1.6f), on.x, on.z});
            replan();
        }
        for (float[] spark : sparks) {
            if (t == (int) spark[0]) {
                f.sound("item.firecharge.use", spark[1], 1, spark[2], 3f, 0.7f);
                f.particle("LAVA", spark[1], 0.5f, spark[2], 14, 0.9f);
            }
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
        return volley.coach(me, t, "Punch it back into the wall");
    }

    // ---- looks ----

    @Override
    protected void footfall(int t, Frame f) {
        if (t % 10 == 0) f.sound("entity.iron_golem.step", pos.x, 0, pos.z, 4f, 0.5f);
    }

    @Override
    protected void arrive(Act act, int t, Frame f) {
        if (moment(act, t, 0.55f)) {
            f.sound("block.anvil.land", pos.x, 0, pos.z, 4f, 0.5f);
            burst(f, "LARGE_SMOKE", pos.x, pos.z, 2.6f, 26);
        }
        if (moment(act, t, 1.5f)) f.sound("entity.turtle.ambient_land", pos.x, 1, pos.z, 4f, 0.4f);
    }

    @Override
    protected void pose(Act act, int t, float u, Frame f) {
        // The chimney never stops
        if (!act.kind.equals("death") && !finished(act) && t % 7 == 0) {
            f.particle("CAMPFIRE_COSY_SMOKE", pos.x - sin(yaw) * 1.1f, 3.1f, pos.z - cos(yaw) * 1.1f, 1, 0.1f);
        }
        boolean blowing = act.kind.equals("steam") && act.set && u >= 1.3f && u < 2.5f;
        for (int i = 0; i < puffs.length; i++) {
            Frame.State puff = f.bone(puffs[i]);
            if (!blowing) {
                puff.hide();
                continue;
            }
            float d = 2.4f + i * 1.5f;
            Vector3f at = ahead(act.origin, breath(act, u - i * 0.015f), d);
            puff.at(at.x, 1.95f + 0.1f * sin(t + i), at.z).scale(0.55f + i * 0.12f).rotY(t * 0.3f + i);
        }
        if (act.kind.equals("spin") && act.set && u < 1.4f) {
            Vector3f end = ahead(act.origin, act.yaw, run(act) + SHELL);
            strip(f, RED, act.origin.x, act.origin.z, end.x, end.z, SHELL * 1.8f);
        }
        if (act.kind.equals("job") && working(act, t)) {
            loop(f, RED, landX, landZ, 2.4f);
            strip(f, HOP, fromX, fromZ, landX, landZ, 0.3f);
        }
    }

    @Override
    protected int[] stripCount() {
        return new int[]{8, 2, 0, 0};
    }
}
