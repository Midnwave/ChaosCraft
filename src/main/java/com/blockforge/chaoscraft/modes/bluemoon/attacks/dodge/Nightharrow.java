package com.blockforge.chaoscraft.modes.bluemoon.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;
import org.joml.Vector3f;

import java.util.List;

/**
 * The antlered hunger of the long night. It pounces and rakes, pounces twice, leaps into the dark and
 * comes down on your shadow, and howls antlers of ice up out of the ground in widening rings.
 */
final class Nightharrow extends LunarBoss {
    private static final float LAND = 2.6f, CLAW = 5.2f, CRASH = 3.6f, WAVE = 0.4f;
    private static final int HOWLS = 3, ANTLERS = 20, SKY = 20;

    private final Bone[] landings = new Bone[2];
    private final Bone[] claws = new Bone[2];
    private final Bone[][] howls = new Bone[HOWLS][ANTLERS];
    private Bone shadow, crater;
    private final Bone[] ripple = new Bone[26];
    private final Vector3f second = new Vector3f(), mid = new Vector3f(), prey = new Vector3f();
    private boolean chosen;

    @Override
    public String model() {
        return "nightharrow_wendigo";
    }

    @Override
    protected float modelScale() {
        return 1.05f;
    }

    @Override
    protected void plan(int count) {
        for (int i = 0; i < 2; i++) {
            landings[i] = bone();
            Lunar.floorRing(landings[i], "red_concrete", i == 0 ? LAND : LAND + 0.3f, 24);
            Lunar.ghosts(landings[i], Shapes.disc("black_stained_glass", LAND - 0.3f, 0.04f, 0.05f, 5));
            claws[i] = bone();
            for (int k = 0; k < 4; k++) {
                float r = 2.2f + k * 0.9f;
                for (int s = -4; s <= 4; s++) {
                    float a = s * 0.3f;
                    claws[i].add(Lunar.box(i == 0 ? "bone_block" : "purple_stained_glass", sin(a) * r, 0, cos(a) * r,
                            0.55f, 0.12f, 0.14f).rotY(a));
                }
            }
        }
        for (int w = 0; w < HOWLS; w++) {
            for (int i = 0; i < ANTLERS; i++) {
                howls[w][i] = bone();
                howls[w][i].add(Lunar.box("packed_ice", 0, 0.45f, 0, 0.3f, 0.9f, 0.3f));
                howls[w][i].add(Lunar.box("bone_block", 0.22f, 0.9f, 0, 0.16f, 0.6f, 0.16f).rotZ(-0.6));
                howls[w][i].add(Lunar.box("bone_block", -0.22f, 0.8f, 0, 0.16f, 0.5f, 0.16f).rotZ(0.6));
            }
        }
        shadow = bone();
        Lunar.floorRing(shadow, "red_concrete", CRASH, 30);
        Lunar.ghosts(shadow, Shapes.disc("black_stained_glass", CRASH - 0.4f, 0.04f, 0.05f, 6));
        crater = bone();
        Lunar.ghosts(crater, Shapes.ring("cobbled_deepslate", CRASH - 0.6f, 18, 0.8f, 0.7f, 0.3f));
        for (int i = 0; i < ripple.length; i++) ripple[i] = Lunar.link(bone(), "blue_stained_glass", 0.36f);
        for (String move : order(count, "pounce", "double", "skyfall", "howl")) {
            switch (move) {
                case "pounce" -> add("pounce", 30, 16, 80);
                case "double" -> add("double", 30, 31, 104);
                case "skyfall" -> addWaiting("skyfall", 20, Math.max(4, stage.warn() - 30), 22 + SKY + 56);
                default -> add("howl", 30, 40, 108);
            }
        }
        dies(132);
    }

    @Override
    protected void commit(Act act) {
        chosen = false;
        prey.set(act.aim);
    }

    @Override
    protected String animation(Act act) {
        return switch (act.kind) {
            case "pounce" -> "combo1";
            case "double" -> "combo2";
            case "skyfall" -> "leap_up";
            default -> "howl";
        };
    }

    private Hit.Ring antlers(Act act, int wave, int t) {
        int born = act.go + ticks(40) + wave * 17;
        float r = 2 + (t - born) * WAVE;
        if (t < born || r > 12) return new Hit.Ring(0, -1000, 0, 0, 0, 0);
        return new Hit.Ring(act.from.x, act.from.z, r, 0.5f, 0, 0.6f);
    }

    private int crash(Act act) {
        return act.go + ticks(22) + SKY + 14;
    }

    private Hit.Ring shock(Act act, int t) {
        int born = crash(act) + 6;
        float r = CRASH + (t - born) * WAVE;
        if (t < born || r > 13) return new Hit.Ring(0, -1000, 0, 0, 0, 0);
        return new Hit.Ring(prey.x, prey.z, r, 0.45f, 0, 0.55f);
    }

    @Override
    protected void zones(Act act, int t, List<Hit> hits) {
        switch (act.kind) {
            case "pounce" -> {
                int lands = act.go + ticks(16);
                if (t >= lands && t <= lands + 3) hits.add(new Hit.Circle(act.aim.x, act.aim.z, LAND, 0, 4));
                // Rake low, then rake high
                for (int i = 0; i < 2; i++) {
                    int rake = lands + 14 + i * 20;
                    if (t >= rake && t <= rake + 2) {
                        hits.add(new Hit.Sector(act.aim.x, act.aim.z, 0, CLAW, act.yaw - 1.4f, act.yaw + 1.4f,
                                i == 0 ? 0 : 1.55f, i == 0 ? 0.55f : 2.8f));
                    }
                }
            }
            case "double" -> {
                int one = act.go + ticks(31);
                if (t >= one && t <= one + 3) hits.add(new Hit.Circle(act.aim.x, act.aim.z, LAND, 0, 4));
                int two = act.go + ticks(66);
                if (chosen && t >= two && t <= two + 3) hits.add(new Hit.Circle(second.x, second.z, LAND + 0.3f, 0, 4));
            }
            case "skyfall" -> {
                if (!chosen) return;
                int lands = crash(act);
                hits.add(shock(act, t));
                if (t >= lands && t <= lands + 4) hits.add(new Hit.Circle(prey.x, prey.z, CRASH, 0, 5));
            }
            default -> {
                for (int w = 0; w < HOWLS; w++) hits.add(antlers(act, w, t));
            }
        }
    }

    @Override
    protected void tidy(Frame f) {
        for (Bone b : landings) Lunar.on(f,b).hide();
        for (Bone b : claws) Lunar.on(f,b).hide();
        for (Bone[] ring : howls) for (Bone b : ring) Lunar.on(f,b).hide();
        for (Bone b : ripple) Lunar.on(f,b).hide();
        Lunar.on(f,shadow).hide();
        Lunar.on(f,crater).hide();
    }

    /** Carries it from one spot to another in an arc. */
    private void leap(Vector3f from, Vector3f to, float k) {
        pos.set(lerp(from.x, to.x, k), 0, lerp(from.z, to.z, k));
        height = sin(Math.PI * clamp01(k)) * 4;
    }

    @Override
    protected void run(Act act, int t, Frame f) {
        if (!act.set) return;
        switch (act.kind) {
            case "pounce" -> {
                int lands = act.go + ticks(16);
                if (t < lands) Lunar.on(f,landings[0]).at(act.aim.x, 0, act.aim.z).rotY(t * 0.05);
                if (t >= lands - 5 && t <= lands) leap(act.from, act.aim, (t - lands + 5) / 5f);
                for (int i = 0; i < 2; i++) {
                    int rake = lands + 14 + i * 20;
                    if (t >= rake - 14 && t <= rake + 3) {
                        float sweep = t < rake - 2 ? -1.3f : -1.3f + smooth((t - rake + 2) / 4f) * 1.3f;
                        Lunar.on(f,claws[i]).at(act.aim.x, i == 0 ? 0.3f : 1.95f, act.aim.z).rotY(act.yaw + sweep);
                    }
                    if (t == rake - 12) {
                        f.notice(i == 0 ? "Low rake: JUMP" : "High rake: DUCK", i == 0 ? Lunar.FROST : Lunar.VIOLET);
                    }
                    if (t == rake) f.sound("entity.player.attack.sweep", act.aim.x, 1, act.aim.z, 5f, 0.4f);
                }
                if (t == lands) {
                    f.sound("entity.ravager.attack", act.aim.x, 1, act.aim.z, 4f, 0.5f);
                    f.particle("CLOUD", act.aim.x, 0.3f, act.aim.z, 30, 1.5f);
                }
            }
            case "double" -> {
                int one = act.go + ticks(31), two = act.go + ticks(66), pick = act.go + ticks(40);
                if (t < one) Lunar.on(f,landings[0]).at(act.aim.x, 0, act.aim.z).rotY(t * 0.05);
                if (t >= one - 6 && t <= one) leap(act.from, act.aim, (t - one + 6) / 6f);
                if (t >= pick && !chosen) {
                    chosen = true;
                    second.set(stage.target.pos.x, 0, stage.target.pos.z);
                    mid.set(pos);
                    replan();
                    f.sound("entity.warden.heartbeat", second.x, 1, second.z, 5f, 1.2f);
                }
                if (chosen && t < two) {
                    Lunar.on(f,landings[1]).at(second.x, 0, second.z).rotY(-t * 0.05);
                    face(second, 30);
                }
                if (chosen && t >= two - 6 && t <= two) leap(mid, second, (t - two + 6) / 6f);
                if (t == one || t == two) {
                    Vector3f at = t == one ? act.aim : second;
                    f.sound("entity.ravager.attack", at.x, 1, at.z, 4f, 0.6f);
                    f.particle("CLOUD", at.x, 0.3f, at.z, 30, 1.5f);
                    f.particle("SNOWFLAKE", at.x, 0.6f, at.z, 30, 1.5f);
                }
            }
            case "skyfall" -> {
                int up = act.go + ticks(16), lands = crash(act), lock = lands - Math.max(22, stage.warn() - 8);
                if (t >= up) {
                    height = smooth((t - up) / 8f) * 16;
                    if (t >= act.go + ticks(22)) play("leap_down_loop", act.go + ticks(22));
                }
                // Its shadow follows you until it picks the spot
                if (!chosen) {
                    float dx = stage.target.pos.x - prey.x, dz = stage.target.pos.z - prey.z;
                    float away = (float) Math.hypot(dx, dz);
                    float step = Math.min(away, 0.3f);
                    if (away > 0.01f) prey.add(dx / away * step, 0, dz / away * step);
                    if (t >= lock) {
                        chosen = true;
                        replan();
                        f.sound("entity.warden.sonic_charge", prey.x, 1, prey.z, 5f, 0.8f);
                        f.notice("It is coming down!", Lunar.BLOOD);
                    }
                }
                if (t < lands) {
                    Lunar.on(f,shadow).at(prey.x, 0, prey.z).rotY(t * 0.04);
                    if (t > lands - 8) {
                        play("smash", lands - 2);
                        height = 16 * clamp01((lands - t) / 8f);
                        pos.set(prey);
                    }
                } else {
                    play("smash", lands - 2);
                    pos.set(prey);
                    height = 0;
                    if (t < lands + 26) Lunar.on(f,crater).at(prey.x, 0, prey.z);
                }
                if (t == up) f.sound("entity.ender_dragon.flap", pos.x, 4, pos.z, 4f, 0.5f);
                if (t == lands) {
                    Lunar.impact(f, prey.x, prey.z, 6f);
                    f.sound("item.mace.smash_ground_heavy", prey.x, 1, prey.z, 6f, 0.5f);
                    f.particle("EXPLOSION_EMITTER", prey.x, 1, prey.z, 1, 0);
                }
                Hit.Ring wave = shock(act, t);
                if (wave.width() > 0) {
                    for (int i = 0; i < ripple.length; i++) {
                        float a = Lunar.TAU * i / ripple.length, b = Lunar.TAU * (i + 1) / ripple.length;
                        Vector3f p = ahead(prey, a, wave.radius()), q = ahead(prey, b, wave.radius());
                        if (Math.hypot(p.x, p.z) > YARD + 1.5) continue;
                        Lunar.stretch(Lunar.on(f,ripple[i]), p.x, 0.26f, p.z, q.x, 0.26f, q.z);
                    }
                }
            }
            default -> {
                int strike = act.go + ticks(40);
                for (int w = 0; w < HOWLS; w++) {
                    Hit.Ring ring = antlers(act, w, t);
                    if (ring.width() == 0) continue;
                    for (int i = 0; i < ANTLERS; i++) {
                        float a = Lunar.TAU * (i + w * 0.33f) / ANTLERS;
                        Vector3f p = ahead(act.from, a, ring.radius());
                        if (Math.hypot(p.x, p.z) > YARD + 1) continue;
                        Lunar.on(f,howls[w][i]).at(p.x, 0, p.z).rotY(a).scale(1, 0.6f, 1);
                    }
                    if (t == strike + w * 17) {
                        f.sound("block.glass.break", pos.x, 1, pos.z, 4f, 0.6f + w * 0.2f);
                        f.sound("entity.evoker_fangs.attack", pos.x, 1, pos.z, 4f, 0.7f);
                    }
                }
                if (t == act.go) {
                    f.sound("entity.wolf.growl", pos.x, 4, pos.z, 5f, 0.5f);
                    f.sound("entity.warden.roar", pos.x, 4, pos.z, 3f, 1.4f);
                }
                if (t == act.commit) f.notice("Antlers from the ground: jump each ring", Lunar.FROST);
            }
        }
    }

    @Override
    protected String tip(Act act) {
        return switch (act.kind) {
            case "pounce" -> "Off the pounce, jump the low rake, duck the high";
            case "double" -> "Move, and move again";
            case "skyfall" -> "Get out of its shadow, then jump the shock";
            case "howl" -> "Jump each ring of antlers";
            default -> "Nightharrow";
        };
    }
}
