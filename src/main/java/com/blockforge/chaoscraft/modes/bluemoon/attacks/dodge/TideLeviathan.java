package com.blockforge.chaoscraft.modes.bluemoon.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;
import org.joml.Vector3f;

import java.util.List;

/**
 * The serpent that pulls the tides. It opens a whirlpool under you and bites up through it, tears the
 * floor in three lines and then in the gaps, sends walls of sea with one way through, and snaps twice.
 */
final class TideLeviathan extends LunarBoss {
    private static final float POOL = 3.1f, HALF = 11, PACE = 0.3f;
    private static final float GAP = 1.6f;

    private final Bone[] pool = new Bone[3];
    private Bone jaws, mark;
    private final Bone[] tears = new Bone[5];
    private final Bone[][] walls = new Bone[2][2];
    private final Bone[] snaps = new Bone[3];
    private final float[] gaps = new float[2];

    @Override
    public String model() {
        return "leviathan";
    }

    @Override
    protected float modelScale() {
        return 0.45f;
    }

    @Override
    protected float reach() {
        return 6;
    }

    @Override
    protected void plan(int count) {
        for (int i = 0; i < 3; i++) {
            pool[i] = bone();
            float r = POOL * (1 - i * 0.3f);
            Lunar.ghosts(pool[i], Shapes.ring(i == 1 ? "light_blue_stained_glass" : "blue_stained_glass", r, 22 - i * 5,
                    0.45f, 0.14f, 0.08f));
            pool[i].add(Lunar.box("prismarine", r * 0.7f, 0.16f, 0, 0.5f, 0.2f, 0.9f));
        }
        jaws = bone();
        for (int i = 0; i < 14; i++) {
            float a = Lunar.TAU * i / 14;
            jaws.add(Lunar.box("prismarine_bricks", sin(a) * 2.7f, 0.9f, cos(a) * 2.7f, 0.8f, 1.8f, 0.5f).rotY(a).rotX(-0.35));
            jaws.add(Lunar.box("bone_block", sin(a) * 2.2f, 2.1f, cos(a) * 2.2f, 0.28f, 1f, 0.28f).rotY(a).rotX(-0.7));
        }
        mark = bone();
        Lunar.floorRing(mark, "red_concrete", POOL, 26);
        for (int i = 0; i < 5; i++) {
            tears[i] = bone();
            for (int k = 0; k < 10; k++) {
                float high = 0.8f + (k % 3) * 0.5f;
                tears[i].add(Lunar.box(k % 2 == 0 ? "prismarine" : "blue_ice", (k % 2 - 0.5f) * 0.5f, high / 2,
                        1.6f + k * 1.15f, 0.5f, high, 0.5f).rotY(k));
            }
        }
        for (int w = 0; w < 2; w++) {
            for (int side = 0; side < 2; side++) {
                walls[w][side] = bone();
                for (int i = 0; i < 12; i++) {
                    float x = (side == 0 ? -1 : 1) * (i + 0.5f);
                    walls[w][side].add(Lunar.box("blue_stained_glass", x, 1.2f + 0.2f * (i % 2), 0, 1.02f,
                            2.4f + 0.4f * (i % 2), 0.7f));
                    walls[w][side].add(Lunar.box("white_stained_glass", x, 2.6f + 0.4f * (i % 2), 0.3f, 0.9f, 0.3f, 0.6f)
                            .rotX(0.4));
                }
            }
        }
        for (int i = 0; i < 3; i++) {
            snaps[i] = bone();
            Lunar.floorRing(snaps[i], "red_concrete", 2f, 16);
            for (int k = 0; k < 6; k++) {
                float a = Lunar.TAU * k / 6;
                snaps[i].add(Lunar.box("bone_block", sin(a) * 1.4f, 0.1f, cos(a) * 1.4f, 0.24f, 0.2f, 0.8f).rotY(a));
            }
        }
        for (String move : order(count, "bite", "rip", "tide", "snap")) {
            switch (move) {
                case "bite" -> add("bite", 20, 22, 76);
                case "rip" -> add("rip", 30, 14, 72);
                case "tide" -> addWaiting("tide", 30, Math.max(10, stage.warn() - 10), 132);
                default -> addWaiting("snap", 16, Math.max(4, stage.warn() + 4 - ticks(4)), 60);
            }
        }
        dies(160);
    }

    @Override
    protected void commit(Act act) {
        gaps[0] = (stage.random.nextBoolean() ? 1 : -1) * (1 + stage.random.nextFloat() * 3);
        // The second way through is a few strides off the first, not across the whole arena
        float shift = 2.5f + stage.random.nextFloat() * 1.5f;
        gaps[1] = gaps[0] > 0 ? gaps[0] - shift : gaps[0] + shift;
    }

    @Override
    protected String animation(Act act) {
        return switch (act.kind) {
            case "bite" -> "bite";
            case "rip" -> "rip";
            case "tide" -> "summon";
            default -> "bite2";
        };
    }

    private Vector3f snapSpot(Act act, int i) {
        return ahead(act.aim, act.yaw + Lunar.PI / 2, i == 0 ? 0 : i == 1 ? 3.4f : -3.4f);
    }

    /** How far a wall of sea has come along the way the serpent faces, from behind the middle of the arena. */
    private float wallAt(Act act, int wave, int t) {
        return -HALF + (t - act.go - ticks(20) - wave * 30) * PACE;
    }

    private boolean rolling(Act act, int wave, int t) {
        float along = wallAt(act, wave, t);
        return t >= act.go + ticks(20) + wave * 30 && along <= HALF;
    }

    /** A spot of the wall's own space in the arena: along the way it rolls, and across it. */
    private float[] place(Act act, float along, float across) {
        float s = sin(act.yaw), c = cos(act.yaw);
        return new float[]{s * along + c * across, c * along - s * across};
    }

    @Override
    protected void zones(Act act, int t, List<Hit> hits) {
        switch (act.kind) {
            case "bite" -> {
                int strike = act.go + ticks(22);
                if (t >= strike && t <= strike + 4) hits.add(new Hit.Circle(act.aim.x, act.aim.z, POOL, 0, 4));
            }
            case "rip" -> {
                int strike = act.go + ticks(14) + 4;
                for (int i = 0; i < 5; i++) {
                    int at = i < 3 ? strike : strike + 24;
                    if (t < at || t > at + 3) continue;
                    float a = act.yaw + tearTurn(i);
                    Vector3f p = ahead(act.from, a, 1), q = ahead(act.from, a, 13);
                    hits.add(new Hit.Lane(p.x, p.z, q.x, q.z, 1.7f, 0, 3));
                }
            }
            case "tide" -> {
                for (int w = 0; w < 2; w++) {
                    if (!rolling(act, w, t)) continue;
                    float along = wallAt(act, w, t);
                    for (int side = -1; side <= 1; side += 2) {
                        float middle = gaps[w] + side * (GAP / 2 + 9);
                        float[] p = place(act, along, middle);
                        hits.add(new Hit.Rect(p[0], p[1], 9, 0.4f, act.yaw, 0, 2.8f));
                    }
                }
            }
            default -> {
                int strike = act.go + ticks(4);
                if (t >= strike && t <= strike + 3) hits.add(new Hit.Circle(act.aim.x, act.aim.z, 2, 0, 3));
                if (t >= strike + 22 && t <= strike + 25) {
                    for (int i = 1; i < 3; i++) {
                        Vector3f p = snapSpot(act, i);
                        hits.add(new Hit.Circle(p.x, p.z, 2, 0, 3));
                    }
                }
            }
        }
    }

    private float tearTurn(int i) {
        return i < 3 ? (i - 1) * 0.62f : (i == 3 ? -0.31f : 0.31f);
    }

    @Override
    protected void tidy(Frame f) {
        for (Bone b : pool) Lunar.on(f,b).hide();
        for (Bone b : tears) Lunar.on(f,b).hide();
        for (Bone[] wall : walls) for (Bone b : wall) Lunar.on(f,b).hide();
        for (Bone b : snaps) Lunar.on(f,b).hide();
        Lunar.on(f,jaws).hide();
        Lunar.on(f,mark).hide();
    }

    @Override
    protected void run(Act act, int t, Frame f) {
        if (!act.set) return;
        height = 0;
        switch (act.kind) {
            case "bite" -> {
                int strike = act.go + ticks(22);
                float open = smooth((t - act.commit) / 14f) * (1 - smooth((t - strike - 20) / 10f));
                for (int i = 0; i < 3; i++) {
                    Lunar.on(f,pool[i]).at(act.aim.x, i * 0.03f, act.aim.z).rotY(t * (0.12f + i * 0.08f))
                            .scale(Math.max(0.05f, open), 1, Math.max(0.05f, open));
                }
                if (t < strike) Lunar.on(f,mark).at(act.aim.x, 0, act.aim.z);
                if (t >= strike - 2 && t < strike + 18) {
                    float up = smooth((t - strike + 2) / 3f) * (1 - smooth((t - strike - 8) / 10f));
                    Lunar.on(f,jaws).at(act.aim.x, 0, act.aim.z).scale(1, Math.max(0.05f, up * 1.4f), 1);
                }
                // It lunges half the way there as it bites
                float k = smooth((t - act.go - 4) / 14f);
                Vector3f near = ahead(act.aim, act.yaw + Lunar.PI, 3.5f);
                pos.set(lerp(act.from.x, near.x, k), 0, lerp(act.from.z, near.z, k));
                if (t < strike && t % 6 == 0) f.particle("SPLASH", act.aim.x, 0.2f, act.aim.z, 30, 1.6f);
                if (t == act.commit) f.sound("block.bubble_column.whirlpool_ambient", act.aim.x, 0, act.aim.z, 4f, 0.5f);
                if (t == strike) {
                    f.sound("entity.evoker_fangs.attack", act.aim.x, 1, act.aim.z, 5f, 0.5f);
                    f.sound("entity.generic.splash", act.aim.x, 1, act.aim.z, 5f, 0.6f);
                    f.particle("SPLASH", act.aim.x, 2, act.aim.z, 150, 1.8f);
                }
            }
            case "rip" -> {
                int strike = act.go + ticks(14) + 4;
                for (int i = 0; i < 5; i++) {
                    int at = i < 3 ? strike : strike + 24;
                    if (t < at - (i < 3 ? 40 : 20) || t > at + 14) continue;
                    float a = act.yaw + tearTurn(i);
                    float up = t < at ? 0.08f : smooth((t - at + 1) / 3f) * (1 - smooth((t - at - 6) / 8f));
                    Lunar.on(f,tears[i]).at(act.from.x, 0, act.from.z).rotY(a).scale(1, Math.max(0.05f, up), 1);
                    if (t == at) {
                        for (int k = 3; k <= 11; k += 4) {
                            Vector3f p = ahead(act.from, a, k);
                            f.particle("SPLASH", p.x, 0.8f, p.z, 25, 0.6f);
                        }
                    }
                }
                if (t == strike || t == strike + 24) f.sound("block.glass.break", pos.x, 1, pos.z, 4f, 0.5f);
                if (t == strike) f.notice("Now the gaps", Lunar.TIDE);
            }
            case "tide" -> {
                for (int w = 0; w < 2; w++) {
                    int from = act.go + ticks(20) + w * 30;
                    if (t < from - 30 || wallAt(act, w, t) > HALF) continue;
                    if (w == 1 && t < act.go) continue;
                    float along = Math.max(-HALF, wallAt(act, w, t));
                    float grow = smooth((t - from + 30) / 24f);
                    for (int side = 0; side < 2; side++) {
                        float[] p = place(act, along, gaps[w] + (side == 0 ? -1 : 1) * GAP / 2);
                        Lunar.on(f,walls[w][side]).at(p[0], 0, p[1]).rotY(act.yaw).scale(1, Math.max(0.05f, grow), 1);
                    }
                    if (t >= from && t % 4 == 0) {
                        float[] p = place(act, along, gaps[w]);
                        f.particle("BUBBLE_POP", p[0], 1, p[1], 10, 0.6f);
                    }
                    if (t == from) f.sound("entity.generic.splash", 0, 1, 0, 4f, 0.5f);
                }
                if (t == act.commit) {
                    f.notice("The sea is coming: find the way through", Lunar.TIDE);
                    f.sound("entity.ender_dragon.growl", pos.x, 3, pos.z, 4f, 0.6f);
                }
            }
            default -> {
                int strike = act.go + ticks(4);
                for (int i = 0; i < 3; i++) {
                    int at = i == 0 ? strike : strike + 22;
                    if (t > at + 6 || i > 0 && t < strike + 4) continue;
                    Vector3f p = snapSpot(act, i);
                    Lunar.on(f,snaps[i]).at(p.x, 0, p.z).rotY(t * 0.1).scale(1, t >= at ? 6 : 1, 1);
                    if (t == at) {
                        f.sound("entity.evoker_fangs.attack", p.x, 1, p.z, 4f, 0.8f);
                        f.particle("SPLASH", p.x, 1, p.z, 40, 1f);
                    }
                }
                if (t == act.commit) f.sound("entity.ravager.ambient", pos.x, 2, pos.z, 4f, 0.5f);
            }
        }
    }

    @Override
    public Coach coach(int t, Actor me) {
        Act act = act(t);
        if (act.set && act.kind.equals("bite") && t <= act.go + ticks(22) + 4 && me.distanceXZ(act.aim.x, act.aim.z) < POOL + 1) {
            float a = Lunar.heading(me.pos.x - act.aim.x, me.pos.z - act.aim.z);
            Vector3f out = ahead(act.aim, a, POOL + 1.2f);
            if (Math.hypot(out.x, out.z) > YARD - 0.3f) out = ahead(act.aim, Lunar.heading(-act.aim.x, -act.aim.z), POOL + 1.2f);
            return Coach.run(out.x, out.z, "Out of the whirlpool!");
        }
        if (act.set && act.kind.equals("snap") && t <= act.go + ticks(4) + 3 && me.distanceXZ(act.aim.x, act.aim.z) < 2.8f) {
            // Back or forward along the serpent's line, which leaves the two side bites alone
            boolean forward = (me.pos.x - act.aim.x) * sin(act.yaw) + (me.pos.z - act.aim.z) * cos(act.yaw) > 0;
            Vector3f out = ahead(act.aim, forward ? act.yaw : act.yaw + Lunar.PI, 3.2f);
            if (Math.hypot(out.x, out.z) > YARD - 0.5f) out = ahead(act.aim, forward ? act.yaw + Lunar.PI : act.yaw, 3.2f);
            return Coach.run(out.x, out.z, "Step off the first bite");
        }
        if (act.set && act.kind.equals("tide")) {
            for (int w = 0; w < 2; w++) {
                float along = me.pos.x * sin(act.yaw) + me.pos.z * cos(act.yaw);
                if (wallAt(act, w, t) > along + 0.8f) continue;
                // Line up with the gap of the next wall still to pass
                float across = Math.max(-8, Math.min(8, gaps[w]));
                float[] spot = place(act, Math.max(-7, Math.min(7, along)), across);
                if (Math.hypot(spot[0], spot[1]) > YARD - 0.5f) spot = place(act, 0, across);
                return Coach.run(spot[0], spot[1], "Line up with the gap in the wall");
            }
        }
        return super.coach(t, me);
    }

    @Override
    protected String tip(Act act) {
        return switch (act.kind) {
            case "bite" -> "Swim out of the whirlpool";
            case "rip" -> "Between the tears, then into where they were";
            case "tide" -> "Through the gap";
            case "snap" -> "Step off the first bite, mind the next two";
            default -> "The Tide Leviathan";
        };
    }
}
