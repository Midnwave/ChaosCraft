package com.blockforge.chaoscraft.modes.bluemoon.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;
import org.joml.Vector3f;

import java.util.List;

/**
 * A beast that has swallowed the eclipse. It smashes the ground and the shock runs out, roars rings at
 * head height, hurls a boulder that bursts into rolling shards, and charges the length of the arena.
 */
final class EclipseBehemoth extends LunarBoss {
    private static final float WAVE = 0.42f, FIST = 3.2f, ROCK = 2.4f;
    private static final int PIECES = 26, ROARS = 3, SHARDS = 7;

    private final Bone[][] rings = new Bone[ROARS][PIECES];
    private final Bone[] shards = new Bone[SHARDS];
    private Bone fist, cracks, boulder, mark, charge, trail;

    @Override
    public String model() {
        return "endbeast";
    }

    @Override
    protected float modelScale() {
        return 1f;
    }

    @Override
    protected float reach() {
        return 6;
    }

    @Override
    protected void plan(int count) {
        for (int r = 0; r < ROARS; r++) {
            for (int i = 0; i < PIECES; i++) rings[r][i] = Lunar.link(bone(), "purple_stained_glass", 0.3f);
        }
        fist = bone();
        Lunar.floorRing(fist, "red_concrete", FIST, 28);
        cracks = bone();
        for (int i = 0; i < 12; i++) {
            float a = Lunar.TAU * i / 12;
            cracks.add(Lunar.box("crying_obsidian", sin(a) * 1.5f, 0.08f, cos(a) * 1.5f, 0.24f, 0.1f, 2.6f).rotY(a));
            cracks.add(Lunar.box("blackstone", sin(a + 0.25f) * 2.8f, 0.35f, cos(a + 0.25f) * 2.8f, 0.6f, 0.7f, 0.4f)
                    .rotY(a).rotX(0.4));
        }
        boulder = bone();
        Lunar.orb(boulder, "obsidian", 1.3f, 0, 0, 0);
        Lunar.orb(boulder, "crying_obsidian", 0.8f, 0.5f, 0.6f, 0.2f);
        Lunar.orb(boulder, "blackstone", 0.7f, -0.6f, -0.3f, 0.4f);
        mark = bone();
        Lunar.floorRing(mark, "red_concrete", ROCK, 22);
        for (int i = 0; i < SHARDS; i++) {
            shards[i] = bone();
            Lunar.orb(shards[i], i % 2 == 0 ? "crying_obsidian" : "blackstone", 0.55f, 0, 0, 0);
        }
        charge = bone();
        charge.add(Lunar.box("red_stained_glass", 0, 0.05f, 0.5f, 3.4f, 0.05f, 1));
        trail = bone();
        for (int i = 0; i < 12; i++) {
            float z = (i + 0.5f) / 12;
            trail.add(Lunar.box("blackstone", -1.5f, 0.3f, z, 0.5f, 0.6f, 0.04f).rotZ(0.4));
            trail.add(Lunar.box("blackstone", 1.5f, 0.3f, z, 0.5f, 0.6f, 0.04f).rotZ(-0.4));
        }
        for (String move : order(count, "smash", "roar", "boulder", "lunge")) {
            switch (move) {
                case "smash" -> add("smash", 34, 19, 72);
                case "roar" -> add("roar", 24, 32, 108);
                case "boulder" -> add("boulder", 24, 28, 90);
                default -> add("lunge", 24, 35, 68);
            }
        }
        dies(80);
    }

    @Override
    protected String animation(Act act) {
        return switch (act.kind) {
            case "smash" -> "smash";
            case "roar" -> "roar";
            case "boulder" -> "boulder";
            default -> "lunge";
        };
    }

    private Vector3f fistSpot(Act act) {
        float far = Math.min(4.5f, Math.max(2.5f, act.from.distance(act.aim)));
        return ahead(act.from, act.yaw, far);
    }

    private Hit.Ring shock(Act act, int t) {
        int born = act.go + ticks(19) + 8;
        float r = FIST + (t - born) * WAVE;
        if (t < born || r > 15) return new Hit.Ring(0, -1000, 0, 0, 0, 0);
        Vector3f spot = fistSpot(act);
        return new Hit.Ring(spot.x, spot.z, r, 0.45f, 0, 0.6f);
    }

    private Hit.Ring roar(Act act, int wave, int t) {
        int born = act.go + ticks(32) + wave * 13;
        float r = 2 + (t - born) * WAVE;
        if (t < born || r > 14) return new Hit.Ring(0, -1000, 0, 0, 0, 0);
        // The middle one comes low
        boolean low = wave == 1;
        return new Hit.Ring(act.from.x, act.from.z, r, 0.45f, low ? 0 : 1.55f, low ? 0.6f : 2.8f);
    }

    private float[] shard(Act act, int i, int t) {
        int lands = act.go + ticks(28) + 16;
        float a = act.yaw + Lunar.TAU * i / SHARDS + 0.4f;
        float far = ROCK + (t - lands - 6) * 0.3f;
        return new float[]{act.aim.x + sin(a) * far, act.aim.z + cos(a) * far};
    }

    private Vector3f lungeEnd(Act act) {
        float far = Math.min(14, act.from.distance(act.aim) + 4);
        return inside(ahead(act.from, act.yaw, far), 8.5f);
    }

    @Override
    protected void zones(Act act, int t, List<Hit> hits) {
        switch (act.kind) {
            case "smash" -> {
                int strike = act.go + ticks(19);
                hits.add(shock(act, t));
                if (t >= strike && t <= strike + 3) {
                    Vector3f spot = fistSpot(act);
                    hits.add(new Hit.Circle(spot.x, spot.z, FIST, 0, 4));
                }
            }
            case "roar" -> {
                for (int w = 0; w < ROARS; w++) hits.add(roar(act, w, t));
                int strike = act.go + ticks(32);
                if (t >= strike && t <= strike + 3) hits.add(new Hit.Circle(act.from.x, act.from.z, 2.4f, 0, 4));
            }
            case "boulder" -> {
                int lands = act.go + ticks(28) + 16;
                if (t >= lands && t <= lands + 3) hits.add(new Hit.Circle(act.aim.x, act.aim.z, ROCK, 0, 4));
                if (t >= lands + 6 && t <= lands + 34) {
                    for (int i = 0; i < SHARDS; i++) {
                        float[] p = shard(act, i, t);
                        hits.add(new Hit.Circle(p[0], p[1], 0.55f, 0, 0.6f));
                    }
                }
            }
            default -> {
                int strike = act.go + ticks(35);
                if (t >= strike && t <= strike + 4) {
                    Vector3f end = lungeEnd(act);
                    hits.add(new Hit.Lane(act.from.x, act.from.z, end.x, end.z, 3.4f, 0, 4));
                }
            }
        }
    }

    @Override
    protected void tidy(Frame f) {
        for (Bone[] ring : rings) for (Bone piece : ring) Lunar.on(f,piece).hide();
        for (Bone shard : shards) Lunar.on(f,shard).hide();
        Lunar.on(f,fist).hide();
        Lunar.on(f,cracks).hide();
        Lunar.on(f,boulder).hide();
        Lunar.on(f,mark).hide();
        Lunar.on(f,charge).hide();
        Lunar.on(f,trail).hide();
    }

    private void draw(Frame f, Bone[] ring, Hit.Ring wave, float y) {
        if (wave.width() == 0) return;
        for (int i = 0; i < PIECES; i++) {
            float a = Lunar.TAU * i / PIECES, b = Lunar.TAU * (i + 1) / PIECES;
            float x1 = wave.x() + sin(a) * wave.radius(), z1 = wave.z() + cos(a) * wave.radius();
            if (Math.hypot(x1, z1) > YARD + 1.5) continue;
            Lunar.stretch(Lunar.on(f,ring[i]), x1, y, z1, wave.x() + sin(b) * wave.radius(), y,
                    wave.z() + cos(b) * wave.radius());
        }
    }

    @Override
    protected void run(Act act, int t, Frame f) {
        if (!act.set) return;
        switch (act.kind) {
            case "smash" -> {
                int strike = act.go + ticks(19);
                Vector3f spot = fistSpot(act);
                if (t < strike) Lunar.on(f,fist).at(spot.x, 0, spot.z).rotY(t * 0.05);
                else if (t < strike + 30) Lunar.on(f,cracks).at(spot.x, 0, spot.z);
                draw(f, rings[0], shock(act, t), 0.3f);
                if (t == act.go) f.sound("entity.ravager.roar", pos.x, 4, pos.z, 3f, 0.6f);
                if (t == strike) {
                    Lunar.impact(f, spot.x, spot.z, 5f);
                    f.sound("item.mace.smash_ground_heavy", spot.x, 1, spot.z, 5f, 0.5f);
                }
                if (t == strike + 4) f.notice("The shock is coming: jump", Lunar.FROST);
            }
            case "roar" -> {
                for (int w = 0; w < ROARS; w++) draw(f, rings[w], roar(act, w, t), w == 1 ? 0.3f : 1.95f);
                int strike = act.go + ticks(32);
                if (t == act.commit) {
                    f.notice("Three roars: duck, jump, duck", Lunar.VIOLET);
                    f.sound("entity.warden.sonic_charge", pos.x, 4, pos.z, 4f, 0.6f);
                }
                for (int w = 0; w < ROARS; w++) {
                    if (t == strike + w * 13) {
                        f.sound("entity.ender_dragon.growl", pos.x, 4, pos.z, 4f, 0.8f + w * 0.2f);
                        f.particle("SONIC_BOOM", pos.x, w == 1 ? 0.6f : 2, pos.z, 1, 0);
                    }
                }
            }
            case "boulder" -> {
                int thrown = act.go + ticks(28), lands = thrown + 16;
                if (t < lands) Lunar.on(f,mark).at(act.aim.x, 0, act.aim.z).rotY(t * 0.08);
                if (t >= thrown && t < lands) {
                    float u = (t - thrown) / 16f;
                    Lunar.on(f,boulder).at(lerp(act.from.x, act.aim.x, u), lerp(5, 0.9f, u) + sin(u * Math.PI) * 4,
                            lerp(act.from.z, act.aim.z, u)).rotX(t * 0.3).rotZ(t * 0.2);
                } else if (t >= lands && t < lands + 6) {
                    Lunar.on(f,boulder).at(act.aim.x, 0.8f, act.aim.z);
                }
                if (t >= lands + 6 && t <= lands + 34) {
                    for (int i = 0; i < SHARDS; i++) {
                        float[] p = shard(act, i, t);
                        Lunar.on(f,shards[i]).at(p[0], 0.45f, p[1]).rotX(t * 0.4).rotY(Lunar.heading(p[0] - act.aim.x,
                                p[1] - act.aim.z));
                        if (t % 4 == 0) f.particle("CRIT", p[0], 0.2f, p[1], 3, 0.3f);
                    }
                }
                if (t == thrown) f.sound("entity.wither.shoot", pos.x, 4, pos.z, 3f, 0.5f);
                if (t == lands) Lunar.impact(f, act.aim.x, act.aim.z, 4f);
                if (t == lands + 4) f.sound("block.glass.break", act.aim.x, 1, act.aim.z, 4f, 0.4f);
            }
            default -> {
                int strike = act.go + ticks(35);
                Vector3f end = lungeEnd(act);
                float length = act.from.distance(end);
                if (t < strike) Lunar.on(f,charge).at(act.from.x, 0, act.from.z).rotY(act.yaw).scale(1, 1, length);
                if (t >= strike - 5) {
                    float k = smooth((t - strike + 5) / 7f);
                    pos.set(lerp(act.from.x, end.x, k), 0, lerp(act.from.z, end.z, k));
                }
                if (t >= strike && t < strike + 20) {
                    Lunar.on(f,trail).at(act.from.x, 0, act.from.z).rotY(act.yaw)
                            .scale(1, 1 - smooth((t - strike - 12) / 8f) * 0.95f, length);
                }
                if (t == act.go) f.sound("entity.ravager.roar", pos.x, 3, pos.z, 4f, 0.8f);
                if (t == strike) {
                    f.sound("entity.generic.explode", end.x, 1, end.z, 4f, 0.7f);
                    for (int i = 1; i < 8; i++) {
                        Vector3f p = ahead(act.from, act.yaw, length * i / 8);
                        f.particle("LARGE_SMOKE", p.x, 0.5f, p.z, 8, 0.8f);
                    }
                }
            }
        }
    }

    @Override
    protected String tip(Act act) {
        return switch (act.kind) {
            case "smash" -> "Out of the red circle, then jump the shock";
            case "roar" -> "Duck the high rings, jump the low one";
            case "boulder" -> "Move from under the rock, then thread the shards";
            case "lunge" -> "Get off its line";
            default -> "The Eclipse Behemoth";
        };
    }
}
