package com.blockforge.chaoscraft.modes.devilsdream.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;
import org.joml.Vector3f;

import java.util.List;

/**
 * The thing that eats dreams. It snuffles the floor with its long snout, belches ripples, throws its
 * belly on you and yawns until anyone who stands still drops off. Carry nightmares into its mouth and it
 * gorges itself sick. Times match the cc_dd_dream_glutton model's animations.
 */
final class DreamGlutton extends NightBoss {
    private static final float REACH = 6.5f, SWEEP = 1.5f;

    private Bone[] ripple;
    private Bone nightmare, maw;

    private Tasks.Carry carry;
    private int eaten;
    private float mouthX, mouthZ;
    private final float[] spit = new float[2];
    private int spitAt = -1000;

    private int meals() {
        return Math.round(stage.option("nightmares"));
    }

    @Override
    public String model() {
        return "cc_dd_dream_glutton";
    }

    @Override
    protected List<Move> moves() {
        return List.of(new Move("snuffle", 1.2f, 3.4f), new Move("belch", 1.2f, 3.0f),
                new Move("flop", 1.4f, 3.0f), new Move("drowse", 1.2f, 3.2f));
    }

    @Override
    protected float jobSeconds() {
        return 6 + 5 * meals();
    }

    @Override
    protected String task() {
        return meals() == 1 ? "It's starving: carry the nightmare into its mouth!"
                : "It's starving: carry " + meals() + " nightmares into its mouth!";
    }

    @Override
    protected String voice() {
        return "entity.player.burp";
    }

    @Override
    protected void blocks() {
        ripple = wave(40, "magenta_concrete", "pink_wool", 0.34f, 0.3f);
        nightmare = bone();
        Dream.orb(nightmare, "black_wool", 0, 0, 0, 0.5f);
        Dream.box(nightmare, "purple_stained_glass", 0, 0, 0, 1.15f, 1.15f, 1.15f);
        Dream.box(nightmare, "redstone_block", -0.18f, 0.1f, -0.52f, 0.14f, 0.14f, 0.08f);
        Dream.box(nightmare, "redstone_block", 0.18f, 0.1f, -0.52f, 0.14f, 0.14f, 0.08f);
        maw = bone();
        Dream.ring(maw, "magenta_glazed_terracotta", 1.6f, 18, 0.22f, 0.07f, 0.06f);
    }

    @Override
    protected Vector3f spot(Act act) {
        return switch (act.kind) {
            case "snuffle" -> beside(4.5f);
            case "flop" -> beside(6.5f);
            default -> beside(6);
        };
    }

    @Override
    protected void aim(Act act) {
        if (act.kind.equals("flop")) {
            float[] land = within(act.aim.x, act.aim.z, YARD - 2.5f);
            act.aim.set(land[0], 0, land[1]);
        }
    }

    /** Where the snout points during the two sweeps, from the side it starts on. */
    private float snout(Act act, float u) {
        if (u < 2.3f) return act.yaw - SWEEP + 2 * SWEEP * clamp01((u - 1.2f) / 0.8f);
        return act.yaw + SWEEP - 2 * SWEEP * clamp01((u - 2.3f) / 0.8f);
    }

    @Override
    protected void hazards(Act act, int t, float u, List<Hit> hits) {
        Vector3f o = act.origin;
        switch (act.kind) {
            case "snuffle" -> {
                if (u >= 1.2f && u < 2.0f || u >= 2.3f && u < 3.1f) {
                    float now = snout(act, u), before = snout(act, Math.max(u < 2.3f ? 1.2f : 2.3f, u - speed / 20));
                    hits.add(new Hit.Sector(o.x, o.z, 1, REACH * size, Math.min(now, before) - 0.12f,
                            Math.max(now, before) + 0.12f, 0, 0.6f));
                }
            }
            case "belch" -> {
                Vector3f mouth = ahead(o, act.yaw, 2.2f * size);
                for (float start = 1.2f; start < 2.5f; start += 1) {
                    if (u >= start && u < start + 0.85f) {
                        hits.add(new Hit.Ring(mouth.x, mouth.z, 0.8f + (u - start) * 8, 0.45f, 0, 0.6f));
                    }
                }
            }
            case "flop" -> {
                if (during(act, t, 1.4f, 1.6f)) hits.add(new Hit.Circle(act.aim.x, act.aim.z, 3.1f * size, 0, 3));
                if (u >= 1.8f && u < 2.5f) {
                    hits.add(new Hit.Ring(act.aim.x, act.aim.z, 3.4f + (u - 1.8f) * 8, 0.45f, 0, 0.6f));
                }
            }
            case "drowse" -> {
                if (u >= 1.2f && u < 2.6f) hits.add(new Hit.Idle(0, 0, YARD + 2));
            }
            case "job" -> {
                // Ripples from its stomping, and a gob of spit at wherever you are
                int p = jobTick(act, t) % ticks(56);
                if (p < ticks(30)) hits.add(new Hit.Ring(0, 0, 1.5f + p * 0.38f * speed, 0.45f, 0, 0.6f));
                if (t >= spitAt && t < spitAt + 3) hits.add(new Hit.Circle(spit[0], spit[1], 1.5f, 0, 2.5f));
            }
            default -> {
            }
        }
    }

    @Override
    protected void attack(Act act, int t, float u, Frame f) {
        Vector3f o = act.origin;
        switch (act.kind) {
            case "snuffle" -> {
                if (moment(act, t, 0.4f)) f.sound("entity.sniffer.sniffing", o.x, 1, o.z, 3, 0.6f);
                if (moment(act, t, 1.2f) || moment(act, t, 2.3f)) {
                    f.sound("entity.player.attack.sweep", o.x, 1, o.z, 3, 0.5f);
                }
                if (u >= 1.2f && u < 2.0f || u >= 2.3f && u < 3.1f) {
                    float a = snout(act, u);
                    arc(f, ripple, o.x, o.z, REACH * size, a - 0.2f, a + 0.2f, 0.15f);
                    for (float r = 2; r <= REACH; r += 1.1f) {
                        f.particle("POOF", o.x + sin(a) * r, 0.25f, o.z + cos(a) * r, 2, 0.15f);
                    }
                }
            }
            case "belch" -> {
                Vector3f mouth = ahead(o, act.yaw, 2.2f * size);
                for (float start = 1.2f; start < 2.5f; start += 1) {
                    if (moment(act, t, start)) {
                        f.sound("entity.player.burp", mouth.x, 2, mouth.z, 4, 0.4f);
                        f.particle("LARGE_SMOKE", mouth.x, 2, mouth.z, 24, 0.8f);
                    }
                }
                float start = u < 2.2f ? 1.2f : 2.2f;
                if (u >= start && u < start + 0.85f) {
                    arc(f, ripple, mouth.x, mouth.z, 0.8f + (u - start) * 8, 0, TAU, 0.15f);
                }
            }
            case "flop" -> {
                float k = clamp01((u - 0.9f) / 0.5f);
                pos.set(lerp(o.x, act.aim.x, smooth(k)), 0, lerp(o.z, act.aim.z, smooth(k)));
                height = sin(k * PI) * 3;
                if (moment(act, t, 0.9f)) f.sound("entity.ravager.roar", o.x, 2, o.z, 3, 1.3f);
                if (moment(act, t, 1.4f)) {
                    f.sound("item.mace.smash_ground_heavy", pos.x, 0, pos.z, 3, 0.6f);
                    f.particle("EXPLOSION", pos.x, 0.5f, pos.z, 8, 1.8f);
                    f.particle("LARGE_SMOKE", pos.x, 0.3f, pos.z, 30, 2);
                }
                if (u >= 1.8f && u < 2.5f) arc(f, ripple, act.aim.x, act.aim.z, 3.4f + (u - 1.8f) * 8, 0, TAU, 0.15f);
            }
            case "drowse" -> {
                if (moment(act, t, 0.5f)) f.sound("entity.sniffer.sniffing", o.x, 2, o.z, 4, 0.4f);
                if (moment(act, t, 0.2f)) f.notice("It's about to yawn: don't stop moving!", 0xC080FF);
                if (u >= 1.0f && u < 2.6f && t % 6 == 0) {
                    f.particle("WITCH", o.x, 3, o.z, 20, 3);
                    f.sound("block.note_block.bass", o.x, 2, o.z, 3, 0.5f);
                }
            }
            default -> {
            }
        }
    }

    // ---- feeding it ----

    @Override
    protected void jobFacing(Act act) {
        face(new Vector3f(act.aim), 4);
    }

    @Override
    protected void begin(Act act, Frame f) {
        Vector3f mouth = ahead(new Vector3f(), act.yaw, 3.8f * size);
        mouthX = mouth.x;
        mouthZ = mouth.z;
        eaten = 0;
        spitAt = -1000;
        serve(act, f);
    }

    /** The next nightmare rises, well away from its mouth and from you. */
    private void serve(Act act, Frame f) {
        float x = 0, z = 0;
        for (int i = 0; i < 24; i++) {
            float a = roll(0, TAU);
            x = sin(a) * 7;
            z = cos(a) * 7;
            if (Math.hypot(x - mouthX, z - mouthZ) > 6 && stage.target.distanceXZ(x, z) > 3.5f) break;
        }
        carry = new Tasks.Carry(x, z, mouthX, mouthZ);
        f.sound("entity.phantom.swoop", x, 1, z, 3, 0.6f);
        f.particle("LARGE_SMOKE", x, 1, z, 20, 0.6f);
    }

    @Override
    protected void work(Act act, int t, Frame f) {
        carry.update(stage.actors);
        if (carry.delivered() && eaten < meals()) {
            eaten++;
            f.sound("entity.generic.eat", mouthX, 2, mouthZ, 4, 0.5f);
            f.particle("LARGE_SMOKE", mouthX, 1.6f, mouthZ, 30, 0.8f);
            if (eaten < meals()) {
                serve(act, f);
                replan();
            }
        }
        on(f, maw, mouthX, 0, mouthZ).rotY(t * 0.05f);
        if (t % 4 == 0) f.particle("REVERSE_PORTAL", mouthX, 1, mouthZ, 6, 0.8f);
        if (!carry.delivered()) {
            float y = carry.held() ? 3 : 1.1f + sin(t * 0.2f) * 0.2f;
            on(f, nightmare, carry.x(), y, carry.z()).rotY(t * 0.08f);
            if (t % 5 == 0) f.particle("SMOKE", carry.x(), y, carry.z(), 4, 0.4f);
        }
        if (jobTick(act, t) >= 0) {
            int p = jobTick(act, t) % ticks(56);
            if (p < ticks(30)) arc(f, ripple, 0, 0, 1.5f + p * 0.38f * speed, 0, TAU, 0.15f);
            if (p == 0) f.sound("entity.ravager.step", 0, 0, 0, 3, 0.5f);
            if (p == ticks(6)) {
                spit[0] = stage.target.pos.x;
                spit[1] = stage.target.pos.z;
                spitAt = t + ticks(34);
                replan();
                f.sound("entity.panda.sneeze", pos.x, 2, pos.z, 3, 0.4f);
            }
        }
        if (t == spitAt) {
            f.sound("block.wool.break", spit[0], 0, spit[1], 3, 0.5f);
            f.particle("WITCH", spit[0], 0.5f, spit[1], 40, 0.9f);
        }
    }

    @Override
    protected boolean done() {
        return carry != null && eaten >= meals();
    }

    @Override
    protected Coach jobCoach(Act act, int t, Actor me) {
        return carry.coach(me, "Pick up the nightmare!", "Feed it to the glutton!");
    }
}
