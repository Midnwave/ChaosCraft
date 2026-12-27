package com.blockforge.chaoscraft.modes.bluemoon.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;
import org.joml.Vector3f;

import java.util.List;

/**
 * A mage who reads the sky. Glyphs erupt where you stand and then in between; two hollow beams turn
 * about it, one at your shins and one at your throat; and it draws a star round you, line by line.
 */
final class StarSeer extends LunarBoss {
    private static final float GLYPH = 1.7f, TURN = 0.075f, BEAM = 12, STAR = 5.6f, HEART = 2.4f;
    private static final int GLYPHS = 4, SWEEP = 70;

    private final Bone[] glyphs = new Bone[GLYPHS];
    private final Bone[] pillars = new Bone[GLYPHS];
    private final Bone[] beams = new Bone[2];
    private final Bone[] lines = new Bone[5];
    private final Bone[] points = new Bone[5];
    private Bone heart;
    private final float[][] first = new float[GLYPHS][2];
    private final float[][] second = new float[GLYPHS][2];

    @Override
    public String model() {
        return "cursed_mage";
    }

    @Override
    protected float modelScale() {
        return 1.15f;
    }

    @Override
    protected void plan(int count) {
        for (int i = 0; i < GLYPHS; i++) {
            glyphs[i] = bone();
            Lunar.floorRing(glyphs[i], "amethyst_block", GLYPH, 18);
            for (int k = 0; k < 4; k++) {
                float a = Lunar.TAU * k / 4;
                glyphs[i].add(Lunar.box("purpur_pillar", sin(a) * 0.8f, 0.07f, cos(a) * 0.8f, 0.16f, 0.06f, 1.2f).rotY(a));
                glyphs[i].add(Lunar.box("sea_lantern", sin(a + 0.7f) * 1.2f, 0.1f, cos(a + 0.7f) * 1.2f, 0.25f, 0.14f, 0.25f));
            }
            pillars[i] = bone();
            for (int k = 0; k < 5; k++) {
                float a = Lunar.TAU * k / 5;
                pillars[i].add(Lunar.box("purple_stained_glass", sin(a) * 1.1f, 2.5f, cos(a) * 1.1f, 0.6f, 5f, 0.6f).rotY(a));
            }
            pillars[i].add(Lunar.box("sea_lantern", 0, 3, 0, 0.7f, 6, 0.7f));
        }
        for (int b = 0; b < 2; b++) {
            beams[b] = bone();
            String glass = b == 0 ? "light_blue_stained_glass" : "magenta_stained_glass";
            beams[b].add(Lunar.box(glass, 0, 0, BEAM / 2, 0.7f, 0.5f, BEAM));
            beams[b].add(Lunar.box(b == 0 ? "sea_lantern" : "pearlescent_froglight", 0, 0, BEAM / 2, 0.24f, 0.24f, BEAM));
            for (int k = 1; k <= 6; k++) {
                beams[b].add(Lunar.box(glass, 0, 0, k * 1.8f, 1f, 0.14f, 0.3f).rotZ(k));
            }
        }
        for (int i = 0; i < 5; i++) {
            lines[i] = Lunar.link(bone(), "blue_stained_glass", 0.36f);
            points[i] = bone();
            Lunar.star(points[i], "sea_lantern", 0, 0, 0, 1.3f);
        }
        heart = bone();
        Lunar.floorRing(heart, "red_concrete", HEART, 20);
        Lunar.star(heart, "redstone_block", 0, 0.3f, 0, 0.8f);
        for (String move : order(count, "glyphs", "beams", "stars")) {
            switch (move) {
                case "glyphs" -> add("glyphs", 8, 32, 88);
                case "beams" -> add("beams", 8, 52, 52 + SWEEP + 8);
                default -> add("stars", 8, 32, 86);
            }
        }
        dies(134);
    }

    @Override
    protected void leave(Act act) {
        // It does not walk far: it blinks
        act.walk.set(pos);
    }

    @Override
    protected void commit(Act act) {
        Vector3f target = stage.target.pos;
        float a = stage.random.nextFloat() * Lunar.TAU;
        Vector3f spot = inside(ahead(target, a, 6), 8);
        if (spot.distance(act.aim) < 3.5f) spot = inside(ahead(target, a + Lunar.PI, 6), 8);
        pos.set(spot);
        act.from.set(spot);
        act.yaw = heading(pos, act.aim);
        act.turn = act.yaw;
        yaw = act.yaw;
        float turn = stage.random.nextFloat() * Lunar.TAU;
        first[0][0] = act.aim.x;
        first[0][1] = act.aim.z;
        for (int i = 1; i < GLYPHS; i++) {
            float b = turn + Lunar.TAU * i / (GLYPHS - 1);
            first[i][0] = act.aim.x + sin(b) * 3.4f;
            first[i][1] = act.aim.z + cos(b) * 3.4f;
        }
        for (int i = 0; i < GLYPHS; i++) {
            // The second casting fills the gaps the first one left
            float b = turn + Lunar.TAU * (i + 0.5f) / (GLYPHS - 1);
            float far = i == GLYPHS - 1 ? 5.4f : 2.6f;
            second[i][0] = act.aim.x + sin(b) * far;
            second[i][1] = act.aim.z + cos(b) * far;
        }
    }

    @Override
    protected String animation(Act act) {
        return act.kind.equals("beams") ? "holow_attack" : "attack_1";
    }

    private float[] point(Act act, int i) {
        float a = act.yaw + Lunar.TAU * i / 5;
        return new float[]{act.aim.x + sin(a) * STAR, act.aim.z + cos(a) * STAR};
    }

    private float beamAngle(Act act, int beam, int t) {
        return act.yaw - 1.4f + beam * Lunar.PI + (t - act.go - ticks(52)) * TURN * Math.min(1.25f, speed);
    }

    @Override
    protected void zones(Act act, int t, List<Hit> hits) {
        switch (act.kind) {
            case "glyphs" -> {
                int strike = act.go + ticks(32);
                if (t >= strike && t <= strike + 3) {
                    for (float[] g : first) hits.add(new Hit.Circle(g[0], g[1], GLYPH, 0, 5));
                }
                if (t >= strike + 26 && t <= strike + 29) {
                    for (float[] g : second) hits.add(new Hit.Circle(g[0], g[1], GLYPH, 0, 5));
                }
            }
            case "beams" -> {
                int from = act.go + ticks(52);
                if (t < from || t > from + SWEEP) return;
                for (int b = 0; b < 2; b++) {
                    float a = beamAngle(act, b, t);
                    Vector3f start = ahead(act.from, a, 1), end = ahead(act.from, a, BEAM);
                    hits.add(new Hit.Lane(start.x, start.z, end.x, end.z, 0.7f, b == 0 ? 0 : 1.55f, b == 0 ? 0.55f : 2.6f));
                }
            }
            default -> {
                int strike = act.go + ticks(32);
                if (t >= strike && t <= strike + 4) {
                    for (int i = 0; i < 5; i++) {
                        float[] p = point(act, i), q = point(act, (i + 2) % 5);
                        hits.add(new Hit.Lane(p[0], p[1], q[0], q[1], 0.9f, 0, 3));
                    }
                }
                if (t >= strike + 26 && t <= strike + 29) {
                    hits.add(new Hit.Circle(act.aim.x, act.aim.z, HEART, 0, 4));
                    for (int i = 0; i < 5; i++) {
                        float[] p = point(act, i);
                        hits.add(new Hit.Circle(p[0], p[1], 1.8f, 0, 4));
                    }
                }
            }
        }
    }

    @Override
    protected void tidy(Frame f) {
        for (Bone b : glyphs) Lunar.on(f,b).hide();
        for (Bone b : pillars) Lunar.on(f,b).hide();
        for (Bone b : beams) Lunar.on(f,b).hide();
        for (Bone b : lines) Lunar.on(f,b).hide();
        for (Bone b : points) Lunar.on(f,b).hide();
        Lunar.on(f,heart).hide();
    }

    @Override
    protected void run(Act act, int t, Frame f) {
        if (!act.set) return;
        height = 0;
        if (t == act.commit) {
            f.particle("REVERSE_PORTAL", pos.x, 1.5f, pos.z, 50, 0.8f);
            f.sound("entity.illusioner.mirror_move", pos.x, 2, pos.z, 3f, 0.8f);
        }
        switch (act.kind) {
            case "glyphs" -> {
                int strike = act.go + ticks(32);
                float[][] set = t < strike + 6 ? first : second;
                int due = t < strike + 6 ? strike : strike + 26;
                float grow = smooth((t - (t < strike + 6 ? act.commit : strike + 6)) / 12f);
                if (t < due + 12) {
                    for (int i = 0; i < GLYPHS; i++) {
                        float[] g = set[i];
                        Lunar.on(f,glyphs[i]).at(g[0], 0, g[1]).rotY(t * 0.08f * (i % 2 == 0 ? 1 : -1))
                                .scale(Math.max(0.05f, grow));
                        if (t >= due) {
                            float up = smooth((t - due + 1) / 3f) * (1 - smooth((t - due - 6) / 6f));
                            Lunar.on(f,pillars[i]).at(g[0], 0, g[1]).rotY(t * 0.2).scale(1, Math.max(0.02f, up), 1);
                        }
                        if (t == due) f.particle("END_ROD", g[0], 2, g[1], 30, 0.9f);
                    }
                }
                if (t == strike || t == strike + 26) {
                    f.sound("block.amethyst_block.break", act.aim.x, 1, act.aim.z, 4f, 0.5f);
                    f.sound("entity.evoker.cast_spell", pos.x, 2, pos.z, 3f, 1.2f);
                }
            }
            case "beams" -> {
                int from = act.go + ticks(52);
                for (int b = 0; b < 2; b++) {
                    if (t > from + SWEEP) break;
                    float a = beamAngle(act, b, Math.max(t, from));
                    float thin = t < from ? 0.2f : 1;
                    Lunar.on(f,beams[b]).at(act.from.x, b == 0 ? 0.3f : 1.95f, act.from.z).rotY(a).scale(thin, thin, 1);
                    if (t >= from && t % 3 == 0) {
                        Vector3f p = ahead(act.from, a, 3 + stage.random.nextFloat() * 8);
                        f.particle("END_ROD", p.x, b == 0 ? 0.3f : 1.95f, p.z, 3, 0.2f);
                    }
                }
                if (t == act.go) {
                    f.notice("Blue beam: jump. Purple beam: duck", Lunar.VIOLET);
                    f.sound("block.beacon.activate", pos.x, 2, pos.z, 4f, 1.4f);
                }
                if (t >= from && t < from + SWEEP && (t - from) % 14 == 0) {
                    f.sound("entity.warden.sonic_charge", pos.x, 2, pos.z, 1.5f, 1.8f);
                }
            }
            default -> {
                int strike = act.go + ticks(32);
                float draw = clamp01((t - act.commit) / (float) Math.max(10, strike - act.commit - 6));
                for (int i = 0; i < 5; i++) {
                    float[] p = point(act, i), q = point(act, (i + 2) % 5);
                    if (t <= strike + 30) Lunar.on(f,points[i]).at(p[0], t > strike + 26 ? 0.6f : 1.4f, p[1])
                            .rotY(t * 0.1 + i).scale(t > strike + 26 ? 2.2f : 1);
                    float share = clamp01(draw * 5 - i);
                    if (share > 0 && t <= strike + 6) {
                        float y = t >= strike ? 0.5f : 0.12f;
                        Lunar.stretch(Lunar.on(f,lines[i]), p[0], y, p[1], lerp(p[0], q[0], share), y, lerp(p[1], q[1], share));
                    }
                }
                if (t > strike + 6 && t <= strike + 30) Lunar.on(f,heart).at(act.aim.x, 0, act.aim.z).rotY(t * 0.1);
                if (t == strike) f.sound("block.glass.break", act.aim.x, 1, act.aim.z, 4f, 0.6f);
                if (t == strike + 8) f.notice("Now out of the middle, between the points", Lunar.BLOOD);
                if (t == strike + 26) {
                    f.sound("entity.generic.explode", act.aim.x, 1, act.aim.z, 3f, 1.2f);
                    f.particle("EXPLOSION", act.aim.x, 1, act.aim.z, 6, 1.2f);
                }
            }
        }
    }

    @Override
    public Coach coach(int t, Actor me) {
        Act act = act(t);
        if (act.set && act.kind.equals("stars") && t < act.go + ticks(32) + 6) {
            // The middle of the star is the only place its lines miss
            return Coach.run(act.aim.x, act.aim.z, "Into the middle of the star");
        }
        if (act.set && act.kind.equals("glyphs") && t <= act.go + ticks(32) + 30) {
            // Each casting leaves the other one's ground clear: stand where the next glyphs are not yet
            float[][] clear = t <= act.go + ticks(32) + 3 ? second : first;
            float x = me.pos.x, z = me.pos.z, best = Float.MAX_VALUE;
            for (int i = 0; i < GLYPHS; i++) {
                float far = me.distanceXZ(clear[i][0], clear[i][1]);
                if (far < best && Math.hypot(clear[i][0], clear[i][1]) < YARD - 0.4f) {
                    best = far;
                    x = clear[i][0];
                    z = clear[i][1];
                }
            }
            return Coach.run(x, z, "Step between the glyphs");
        }
        return super.coach(t, me);
    }

    @Override
    protected String tip(Act act) {
        return switch (act.kind) {
            case "glyphs" -> "Step between the glyphs";
            case "beams" -> "Jump the blue beam, duck the purple one";
            case "stars" -> "Stand between the lines, then move out of the middle";
            default -> "The Star Seer";
        };
    }
}
