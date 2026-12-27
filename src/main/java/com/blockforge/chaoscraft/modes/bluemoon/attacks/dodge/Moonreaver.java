package com.blockforge.chaoscraft.modes.bluemoon.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;
import org.joml.Vector3f;

import java.util.List;

/**
 * A knight of the drowned moon. Its slashes throw crescents (jump the first, duck the second), it
 * lunges through you and the scar it cuts bursts again, and it whirls its blade low or high.
 */
final class Moonreaver extends LunarBoss {
    private static final float WAVE = 0.45f, SPREAD = 1.15f, WHIRL = 4.6f;
    private static final int ARC = 14;

    private final Bone[][] crescents = new Bone[2][ARC];
    private final Bone[] blades = new Bone[10];
    private Bone line, scar, outer;
    private final Bone[] ripple = new Bone[26];
    private boolean[] high;

    @Override
    public String model() {
        return "cursed_knight";
    }

    @Override
    protected float modelScale() {
        return 1.5f;
    }

    @Override
    protected void plan(int count) {
        for (int w = 0; w < 2; w++) {
            for (int i = 0; i < ARC; i++) {
                crescents[w][i] = Lunar.link(bone(), w == 0 ? "light_blue_stained_glass" : "purple_stained_glass", 0.4f);
                crescents[w][i].add(Lunar.box("sea_lantern", 0, 0, 0.5f, 0.2f, 0.16f, 0.6f));
            }
        }
        for (int i = 0; i < blades.length; i++) {
            blades[i] = bone();
            blades[i].add(Lunar.box("iron_block", 0, 0, 3.1f, 0.4f, 0.16f, 2.6f));
            blades[i].add(Lunar.box("diamond_block", 0.26f, 0, 3.1f, 0.12f, 0.1f, 2.6f));
            blades[i].add(Lunar.box("sea_lantern", 0, 0, 4.55f, 0.24f, 0.2f, 0.3f));
        }
        line = bone();
        line.add(Lunar.box("red_stained_glass", 0, 0.06f, 0.5f, 2.2f, 0.06f, 1));
        scar = bone();
        for (int i = 0; i < 14; i++) {
            float z = (i + 0.5f) / 14;
            scar.add(Lunar.box("packed_ice", (i % 2 - 0.5f) * 1.2f, 0.4f, z, 0.45f, 0.8f, 0.04f).rotY(i));
            scar.add(Lunar.box("sea_lantern", (0.5f - i % 2) * 0.6f, 0.1f, z, 0.2f, 0.2f, 0.05f));
        }
        outer = bone();
        Lunar.floorRing(outer, "red_concrete", WHIRL, 32);
        for (int i = 0; i < ripple.length; i++) ripple[i] = Lunar.link(bone(), "blue_stained_glass", 0.36f);
        List<String> moves = order(count, "slashes", "lunge", "whirl");
        high = new boolean[count];
        for (int i = 0; i < count; i++) {
            high[i] = stage.random.nextBoolean();
            switch (moves.get(i)) {
                case "slashes" -> add("slashes", 30, 18, 78);
                case "lunge" -> add("lunge", 30, 36, 86);
                default -> add("whirl", 30, 11, 66);
            }
        }
        dies(134);
    }

    private int index(Act act) {
        return act.start;
    }

    private boolean whirlsHigh(Act act) {
        return high[Math.floorMod(index(act), high.length)];
    }

    @Override
    protected String animation(Act act) {
        return switch (act.kind) {
            case "slashes" -> "attack_1";
            case "lunge" -> "attack_2";
            default -> "attack_3";
        };
    }

    /** Where the lunge ends: through where you stood and on. */
    private Vector3f lungeEnd(Act act) {
        float far = Math.min(13, (float) Math.hypot(act.aim.x - act.from.x, act.aim.z - act.from.z) + 4);
        return inside(ahead(act.from, act.yaw, far), 9.5f);
    }

    private Hit.Sector crescent(Act act, int wave, int t) {
        int born = act.go + ticks(18) + wave * (ticks(9) + 10);
        float r = 1.6f + (t - born) * WAVE;
        if (t < born || r > 15) return new Hit.Sector(0, -1000, 0, 0, 0, 0, 0, 0);
        return new Hit.Sector(act.from.x, act.from.z, r - 0.45f, r + 0.45f, act.yaw - SPREAD, act.yaw + SPREAD,
                wave == 0 ? 0 : 1.55f, wave == 0 ? 0.55f : 2.6f);
    }

    private Hit.Ring outward(Act act, int t) {
        int born = act.go + ticks(11) + 18;
        float r = WHIRL + (t - born) * WAVE;
        if (t < born || r > 13) return new Hit.Ring(0, -1000, 0, 0, 0, 0);
        return new Hit.Ring(act.from.x, act.from.z, r, 0.45f, 0, 0.55f);
    }

    @Override
    protected void zones(Act act, int t, List<Hit> hits) {
        switch (act.kind) {
            case "slashes" -> {
                hits.add(crescent(act, 0, t));
                hits.add(crescent(act, 1, t));
            }
            case "lunge" -> {
                Vector3f end = lungeEnd(act);
                int strike = act.go + ticks(36);
                if (t >= strike && t <= strike + 4) {
                    hits.add(new Hit.Lane(act.from.x, act.from.z, end.x, end.z, 2.2f, 0, 3));
                }
                // The scar it left bursts a second time, wider
                if (t >= strike + 24 && t <= strike + 27) {
                    hits.add(new Hit.Lane(act.from.x, act.from.z, end.x, end.z, 3.2f, 0, 2.4f));
                }
            }
            default -> {
                int strike = act.go + ticks(11);
                if (t >= strike && t <= strike + 4) {
                    boolean up = whirlsHigh(act);
                    hits.add(new Hit.Circle(act.from.x, act.from.z, WHIRL, up ? 1.55f : 0, up ? 2.6f : 0.55f));
                }
                hits.add(outward(act, t));
            }
        }
    }

    @Override
    protected void tidy(Frame f) {
        for (Bone[] wave : crescents) for (Bone piece : wave) Lunar.on(f,piece).hide();
        for (Bone blade : blades) Lunar.on(f,blade).hide();
        for (Bone piece : ripple) Lunar.on(f,piece).hide();
        Lunar.on(f,line).hide();
        Lunar.on(f,scar).hide();
        Lunar.on(f,outer).hide();
    }

    @Override
    protected void run(Act act, int t, Frame f) {
        if (!act.set) return;
        int into = t - act.go;
        switch (act.kind) {
            case "slashes" -> {
                for (int w = 0; w < 2; w++) {
                    Hit.Sector wave = crescent(act, w, t);
                    if (wave.rMax() == 0) continue;
                    float r = (wave.rMin() + wave.rMax()) / 2;
                    float y = w == 0 ? 0.3f : 1.95f;
                    for (int i = 0; i < ARC; i++) {
                        float a = act.yaw - SPREAD + 2 * SPREAD * i / ARC, b = act.yaw - SPREAD + 2 * SPREAD * (i + 1) / ARC;
                        Vector3f p = ahead(act.from, a, r), q = ahead(act.from, b, r);
                        if (Math.hypot(p.x, p.z) > YARD + 1) continue;
                        Lunar.stretch(Lunar.on(f,crescents[w][i]), p.x, y, p.z, q.x, y, q.z);
                    }
                    if (into == ticks(18) + w * (ticks(9) + 10)) {
                        f.sound("entity.player.attack.sweep", pos.x, 2, pos.z, 4f, 0.5f);
                        f.sound("item.trident.throw", pos.x, 2, pos.z, 3f, 0.6f + w * 0.4f);
                        f.notice(w == 0 ? "Low crescent: JUMP" : "High crescent: DUCK", w == 0 ? Lunar.FROST : Lunar.VIOLET);
                    }
                }
            }
            case "lunge" -> {
                Vector3f end = lungeEnd(act);
                float length = (float) Math.hypot(end.x - act.from.x, end.z - act.from.z);
                int strike = act.go + ticks(36);
                if (t < strike) Lunar.on(f,line).at(act.from.x, 0, act.from.z).rotY(act.yaw).scale(1, 1, length);
                float k = smooth((t - strike + 4) / 6f);
                if (t >= strike - 4) pos.set(lerp(act.from.x, end.x, k), 0, lerp(act.from.z, end.z, k));
                if (t >= strike && t < strike + 30) {
                    float rise = t < strike + 24 ? 0.3f : 1.9f;
                    Lunar.on(f,scar).at(act.from.x, 0, act.from.z).rotY(act.yaw).scale(1, rise, length);
                }
                if (t == strike) {
                    f.sound("item.trident.riptide_3", pos.x, 1, pos.z, 4f, 0.7f);
                    for (int i = 1; i < 8; i++) {
                        Vector3f p = ahead(act.from, act.yaw, length * i / 8);
                        f.particle("SWEEP_ATTACK", p.x, 1, p.z, 2, 0.5f);
                    }
                }
                if (t == strike + 24) f.sound("block.glass.break", end.x, 1, end.z, 4f, 0.5f);
            }
            default -> {
                boolean up = whirlsHigh(act);
                float y = up ? 1.95f : 0.3f;
                int strike = act.go + ticks(11);
                if (t < strike + 6) {
                    float spin = t < strike - 2 ? t * 0.08f : t * 0.7f;
                    for (int i = 0; i < blades.length; i++) {
                        Lunar.on(f,blades[i]).at(act.from.x, y, act.from.z).rotY(spin + Lunar.TAU * i / blades.length);
                    }
                    Lunar.on(f,outer).at(act.from.x, 0, act.from.z);
                }
                if (t == act.commit + 2) {
                    f.notice(up ? "Blade held high: DUCK" : "Blade held low: JUMP", up ? Lunar.VIOLET : Lunar.FROST);
                    f.sound(up ? "block.bell.resonate" : "block.anvil.land", pos.x, 2, pos.z, 2.5f, up ? 1.4f : 0.6f);
                }
                if (t == strike) f.sound("entity.player.attack.sweep", pos.x, y, pos.z, 4f, 0.4f);
                Hit.Ring wave = outward(act, t);
                if (wave.width() > 0) {
                    for (int i = 0; i < ripple.length; i++) {
                        float a = Lunar.TAU * i / ripple.length, b = Lunar.TAU * (i + 1) / ripple.length;
                        Vector3f p = ahead(act.from, a, wave.radius()), q = ahead(act.from, b, wave.radius());
                        if (Math.hypot(p.x, p.z) > YARD + 1.5) continue;
                        Lunar.stretch(Lunar.on(f,ripple[i]), p.x, 0.26f, p.z, q.x, 0.26f, q.z);
                    }
                }
                if (t == strike + 18) f.sound("entity.warden.sonic_boom", pos.x, 1, pos.z, 2f, 1.4f);
            }
        }
    }

    @Override
    protected String tip(Act act) {
        return switch (act.kind) {
            case "slashes" -> "Jump the low crescent, duck the high one";
            case "lunge" -> "Get off its line, and stay off";
            case "whirl" -> "Read the blade's height, then jump the ripple";
            default -> "The Moonreaver";
        };
    }
}
