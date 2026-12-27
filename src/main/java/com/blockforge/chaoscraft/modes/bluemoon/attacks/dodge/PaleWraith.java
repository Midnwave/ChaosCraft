package com.blockforge.chaoscraft.modes.bluemoon.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;
import org.joml.Vector3f;

import java.util.List;

/**
 * A drowned moon's ghost. It hurls fans of spectral bolts, bursts into ectoplasm near then far, and
 * hides in one of four lanterns: watch which, follow it round, and stand by it when the others blow.
 */
final class PaleWraith extends LunarBoss {
    private static final int BOLTS = 5, LANTERNS = 4;
    private static final float FAN = 0.36f, FLY = 0.42f, NEAR = 5, SAFE = 2.6f, CIRCLE = 5.5f;

    private final Bone[] bolts = new Bone[BOLTS * 2];
    private final Bone[] lanterns = new Bone[LANTERNS];
    private Bone inner, outer, goo, haven;
    private int host;
    private float turn, spin;

    @Override
    public String model() {
        return "specter";
    }

    @Override
    protected float modelScale() {
        return 1.9f;
    }

    @Override
    protected float reach() {
        return 5.5f;
    }

    @Override
    protected void plan(int count) {
        for (int i = 0; i < bolts.length; i++) {
            bolts[i] = bone();
            Lunar.orb(bolts[i], "verdant_froglight", 0.55f, 0, 0, 0);
            Lunar.orb(bolts[i], "white_stained_glass", 0.75f, 0, 0, 0);
            bolts[i].add(Lunar.box("light_blue_stained_glass", 0, 0, -0.9f, 0.35f, 0.35f, 0.9f));
        }
        for (int i = 0; i < LANTERNS; i++) {
            lanterns[i] = bone();
            lanterns[i].add(Lunar.box("soul_lantern", 0, 1.6f, 0, 2.2f, 2.2f, 2.2f));
            lanterns[i].add(Lunar.box("dark_oak_fence", 0, 0.45f, 0, 0.9f, 0.9f, 0.9f));
            lanterns[i].add(Lunar.box("iron_chain[axis=y]", 0, 3.2f, 0, 1, 1.4f, 1));
        }
        inner = bone();
        Lunar.floorRing(inner, "red_concrete", NEAR, 34);
        outer = bone();
        Lunar.floorRing(outer, "lime_concrete", NEAR + 0.3f, 34);
        goo = bone();
        for (int i = 0; i < 26; i++) {
            float a = i * 2.4f, r = 0.6f + (i % 9) * 0.5f;
            goo.add(Lunar.box(i % 2 == 0 ? "slime_block" : "lime_stained_glass", sin(a) * r, 0.2f + (i % 4) * 0.15f,
                    cos(a) * r, 0.8f, 0.5f, 0.8f).rotY(a));
        }
        haven = bone();
        Lunar.floorRing(haven, "sea_lantern", SAFE, 22);
        for (String move : order(count, "bolts", "burst", "lanterns")) {
            switch (move) {
                case "bolts" -> add("bolts", 24, 35, 92);
                case "burst" -> add("burst", 30, 40, 96);
                default -> addWaiting("lanterns", 6, stage.warn() + 60, 74);
            }
        }
        dies(63);
    }

    @Override
    protected void commit(Act act) {
        if (!act.kind.equals("lanterns")) return;
        host = stage.random.nextInt(LANTERNS);
        turn = stage.random.nextFloat() * Lunar.TAU;
        spin = (stage.random.nextBoolean() ? 1 : -1) * (Lunar.PI * 0.75f + stage.random.nextFloat() * Lunar.PI * 0.75f);
    }

    @Override
    protected String animation(Act act) {
        return act.kind.equals("bolts") ? "spectral_bolt" : "ectoplasmic_explosion";
    }

    private float[] bolt(Act act, int wave, int i, int t) {
        int launch = act.go + ticks(35) + wave * 16;
        float a = act.yaw + (i - (BOLTS - 1) / 2f) * FAN + wave * FAN / 2;
        float far = 1.5f + (t - launch) * FLY;
        return new float[]{act.from.x + sin(a) * far, act.from.z + cos(a) * far, a, t < launch || far > 17 ? 0 : 1};
    }

    /** Where a lantern is: they go round one way, then swing back part of it, then hold still. */
    private float[] lantern(Act act, int i, int t) {
        int stops = act.go + ticks(40) - 40;
        float k = smooth((t - act.commit - 14) / (float) Math.max(20, stops - act.commit - 14));
        float swing = k < 0.7f ? spin * 1.3f * smooth(k / 0.7f) : spin * (1.3f - 0.3f * smooth((k - 0.7f) / 0.3f));
        float a = turn + Lunar.TAU * i / LANTERNS + swing;
        return new float[]{sin(a) * CIRCLE, cos(a) * CIRCLE};
    }

    @Override
    protected void zones(Act act, int t, List<Hit> hits) {
        switch (act.kind) {
            case "bolts" -> {
                for (int w = 0; w < 2; w++) {
                    for (int i = 0; i < BOLTS; i++) {
                        float[] p = bolt(act, w, i, t);
                        hits.add(p[3] == 0 ? new Hit.Circle(0, -1000, 0, 0, 0) : new Hit.Circle(p[0], p[1], 0.65f, 0, 2.4f));
                    }
                }
            }
            case "burst" -> {
                int strike = act.go + ticks(40);
                if (t >= strike && t <= strike + 3) hits.add(new Hit.Circle(act.from.x, act.from.z, NEAR, 0, 4));
                if (t >= strike + 26 && t <= strike + 29) hits.add(Hit.outside(act.from.x, act.from.z, NEAR + 0.3f, 0, 4));
            }
            default -> {
                int strike = act.go + ticks(40);
                if (t >= strike && t <= strike + 4) {
                    float[] p = lantern(act, host, t);
                    hits.add(Hit.outside(p[0], p[1], SAFE, 0, 5));
                }
            }
        }
    }

    @Override
    protected void tidy(Frame f) {
        for (Bone b : bolts) Lunar.on(f,b).hide();
        for (Bone b : lanterns) Lunar.on(f,b).hide();
        Lunar.on(f,inner).hide();
        Lunar.on(f,outer).hide();
        Lunar.on(f,goo).hide();
        Lunar.on(f,haven).hide();
    }

    @Override
    protected void run(Act act, int t, Frame f) {
        if (!act.set) return;
        height = 0.25f + 0.2f * sin(t * 0.09f);
        switch (act.kind) {
            case "bolts" -> {
                for (int w = 0; w < 2; w++) {
                    for (int i = 0; i < BOLTS; i++) {
                        float[] p = bolt(act, w, i, t);
                        if (p[3] == 0) continue;
                        Lunar.on(f,bolts[w * BOLTS + i]).at(p[0], 1.1f, p[1]).rotY(p[2]).rotZ(t * 0.4);
                        if (t % 3 == 0) f.particle("SOUL_FIRE_FLAME", p[0], 1.1f, p[1], 3, 0.25f);
                    }
                    if (t == act.go + ticks(35) + w * 16) {
                        f.sound("entity.blaze.shoot", pos.x, 2, pos.z, 4f, 0.5f);
                        f.sound("particle.soul_escape", pos.x, 2, pos.z, 5f, 0.8f);
                    }
                }
                if (t == act.go) f.sound("entity.vex.charge", pos.x, 2, pos.z, 4f, 0.6f);
            }
            case "burst" -> {
                int strike = act.go + ticks(40);
                if (t < strike) Lunar.on(f,inner).at(act.from.x, 0, act.from.z).rotY(t * 0.05);
                else if (t < strike + 26) Lunar.on(f,outer).at(act.from.x, 0, act.from.z).rotY(-t * 0.05);
                if (t >= strike && t < strike + 14) {
                    float out = 0.4f + smooth((t - strike) / 6f) * 0.7f;
                    Lunar.on(f,goo).at(act.from.x, 0, act.from.z).scale(out, 1 - smooth((t - strike - 6) / 8f) * 0.95f, out);
                }
                if (t == strike) {
                    f.sound("entity.slime.squish", pos.x, 1, pos.z, 5f, 0.5f);
                    f.sound("entity.generic.explode", pos.x, 1, pos.z, 4f, 1.2f);
                }
                if (t == strike + 6) f.notice("Now back IN close", Lunar.FROST);
                if (t == strike + 26) {
                    f.sound("entity.generic.explode", pos.x, 1, pos.z, 4f, 0.7f);
                    for (int i = 0; i < 16; i++) {
                        float a = Lunar.TAU * i / 16;
                        f.particle("SCULK_SOUL", act.from.x + sin(a) * 7.5f, 1, act.from.z + cos(a) * 7.5f, 4, 0.6f);
                    }
                }
                if (t == act.go) f.sound("entity.vex.ambient", pos.x, 2, pos.z, 4f, 0.5f);
            }
            default -> {
                int strike = act.go + ticks(40);
                boolean hidden = t >= act.commit + 12 && t < strike - 6;
                for (int i = 0; i < LANTERNS; i++) {
                    float[] p = lantern(act, i, t);
                    float grow = smooth((t - act.commit) / 8f) * (1 - smooth((t - strike - 10) / 8f));
                    Lunar.on(f,lanterns[i]).at(p[0], 0, p[1]).rotY(t * 0.03 + i).scale(Math.max(0.05f, grow));
                }
                float[] home = lantern(act, host, t);
                if (t < act.commit + 12) {
                    // It streams into one of them where everyone can see
                    float k = smooth((t - act.commit) / 12f);
                    pos.set(lerp(act.from.x, home[0], k), 0, lerp(act.from.z, home[1], k));
                    f.particle("SOUL", pos.x, 1.8f, pos.z, 10, 0.4f);
                    if (t >= act.commit + 4) f.particle("END_ROD", home[0], 2, home[1], 8, 0.5f);
                } else if (hidden) {
                    pos.set(home[0], 0, home[1]);
                    height = -12;
                } else {
                    pos.set(home[0], 0, home[1]);
                }
                if (t == act.commit) {
                    f.notice("Watch which lantern it enters", Lunar.VIOLET);
                    f.sound("entity.illusioner.mirror_move", pos.x, 2, pos.z, 4f, 0.6f);
                }
                if (t == act.commit + 14) f.sound("block.bell.resonate", 0, 2, 0, 3f, 1.4f);
                if (t == strike - 36) f.notice("Stand by ITS lantern", Lunar.BLOOD);
                if (t >= strike && t < strike + 12) Lunar.on(f,haven).at(home[0], 0, home[1]).rotY(t * 0.1);
                if (t == strike) {
                    f.sound("entity.generic.explode", 0, 2, 0, 5f, 0.6f);
                    for (int i = 0; i < LANTERNS; i++) {
                        if (i == host) continue;
                        float[] p = lantern(act, i, t);
                        f.particle("EXPLOSION_EMITTER", p[0], 1.5f, p[1], 1, 0);
                    }
                }
            }
        }
    }

    @Override
    public Coach coach(int t, Actor me) {
        Act act = act(t);
        if (act.set && act.kind.equals("lanterns") && t <= act.go + ticks(40) + 4) {
            float[] p = lantern(act, host, t);
            // A step inside it, toward the middle
            return Coach.run(p[0] * 0.86f, p[1] * 0.86f, "Stay by the lantern it went into");
        }
        return super.coach(t, me);
    }

    @Override
    protected String tip(Act act) {
        return switch (act.kind) {
            case "bolts" -> "Stand between the bolts, then shift over";
            case "burst" -> "Far out, then close in";
            case "lanterns" -> "Keep your eyes on its lantern";
            default -> "The Pale Wraith";
        };
    }
}
