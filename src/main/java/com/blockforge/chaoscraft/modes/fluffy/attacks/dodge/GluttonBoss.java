package com.blockforge.chaoscraft.modes.fluffy.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;
import org.joml.Vector3f;

import java.util.List;

/**
 * The Candy Glutton. A two-fisted slam with a shock ring, a swat at head height, a double stomp, a
 * belly flop that crosses the yard and, having eaten far too much, a sweeping stream of sweets.
 */
public class GluttonBoss extends FluffyBoss {
    private static final int SLAM = 0, SWEEP = 1, STOMP = 2, FLOP = 3, SICK = 4;
    private static final float SWING = 1.9f;

    private Bone mark, shadow;
    private Bone[] rings, sweets;

    @Override
    public String model() {
        return "piglin_glutton";
    }

    @Override
    protected int moveCount() {
        return 5;
    }

    @Override
    protected int moveLength(int kind) {
        return switch (kind) {
            case SLAM -> 90;
            case SWEEP -> 76;
            case STOMP -> Math.round(Math.max(110, (stomp(1) + 30) * stage.speed()));
            case FLOP -> 100;
            default -> 124;
        };
    }

    @Override
    protected float modelScale() {
        return scale(0.85f);
    }

    @Override
    protected String spawnAnimation() {
        return "spawn";
    }

    @Override
    protected int spawnLength() {
        return 70;
    }

    @Override
    protected int deathLength() {
        return 96;
    }

    @Override
    protected float walkSpeed() {
        return 0.14f;
    }

    @Override
    protected void props() {
        mark = bone();
        FluffyShapes.ring(mark, "red_concrete", 0, 0.08f, 0, 2.8f, 30, 0.25f, 0.1f);
        FluffyShapes.ring(mark, "white_concrete", 0, 0.08f, 0, 1.8f, 22, 0.25f, 0.1f);
        shadow = bone();
        FluffyShapes.ring(shadow, "black_concrete", 0, 0.06f, 0, 3.6f, 36, 0.3f, 0.08f);
        FluffyShapes.disc(shadow, "gray_stained_glass", 0, 0.05f, 0, 2.6f, 0.05f);
        rings = new Bone[2];
        for (int i = 0; i < rings.length; i++) {
            rings[i] = bone();
            FluffyShapes.ring(rings[i], i == 0 ? "pink_concrete" : "orange_concrete", 0, 0.25f, 0, 6, 36, 0.3f, 0.45f);
        }
        sweets = new Bone[16];
        String[] colour = {"red_concrete", "lime_concrete", "yellow_concrete", "magenta_concrete"};
        for (int i = 0; i < sweets.length; i++) {
            sweets[i] = bone();
            float s = 0.45f + (i % 3) * 0.12f;
            FluffyShapes.add(sweets[i], colour[i % 4], 0, 0, 0, s, s, s);
            FluffyShapes.add(sweets[i], "white_concrete", 0, 0, 0, s * 0.3f, s * 1.05f, s * 1.05f);
        }
    }

    @Override
    protected void place(Act act, float into, Vector3f out) {
        out.set(act.fromX, 0, act.fromZ);
        if (act.kind != FLOP) return;
        // The animation does the hop up itself; this only carries it across the yard
        float k = clamp01((into - ticks(43)) / (float) Math.max(1, ticks(60) - ticks(43)));
        out.set(lerp(act.fromX, act.x, k), sin(Math.PI * k) * 2.5f, lerp(act.fromZ, act.z, k));
    }

    /** When stomp i lands: never so close that one jump cannot come down before the next. */
    private int stomp(int i) {
        return ticks(58) + i * Math.max(15, ticks(18));
    }

    private float grow(int into, int from) {
        return 2 + (into - from) * Math.min(0.36f, 0.3f * stage.speed());
    }

    /** The slam's ring spreads from where the fists landed. */
    private float[] fists(Act act) {
        return new float[]{act.fromX + sin(act.yaw) * 4.2f, act.fromZ + cos(act.yaw) * 4.2f};
    }

    private float swung(Act act, int into) {
        int from = ticks(38), to = Math.max(from + 6, ticks(50));
        return act.yaw - SWING + 2 * SWING * clamp01((into - from) / (float) (to - from));
    }

    private float spew(Act act, int into) {
        int from = ticks(56), to = ticks(100);
        return act.yaw - 0.8f + 1.6f * clamp01((into - from) / (float) Math.max(1, to - from));
    }

    @Override
    protected void attack(Act act, int into, List<Hit> hits) {
        float x = act.fromX, z = act.fromZ;
        switch (act.kind) {
            case SLAM -> {
                float[] p = fists(act);
                if (into >= ticks(45) && into <= ticks(45) + 3) {
                    hits.add(new Hit.Circle(p[0], p[1], 2.8f, 0, 3));
                    hits.add(new Hit.Lane(x, z, p[0], p[1], 2.2f, 0, 3));
                }
                int from = ticks(45) + 8;
                if (into >= from && grow(into, from) < 11) hits.add(new Hit.Ring(p[0], p[1], grow(into, from), 0.6f, 0, 0.55f));
            }
            case SWEEP -> {
                if (into > ticks(38) && into <= Math.max(ticks(38) + 6, ticks(50))) {
                    hits.add(new Hit.Sector(x, z, 0.8f, 8.5f, swung(act, into - 1), swung(act, into), 1.58f, 3.2f));
                }
            }
            case STOMP -> {
                for (int i = 0; i < 2; i++) {
                    int from = stomp(i);
                    if (into >= from && grow(into, from) < 16) hits.add(new Hit.Ring(x + i * 0.002f, z, grow(into, from), 0.6f, 0, 0.55f));
                }
            }
            case FLOP -> {
                if (into >= ticks(60) && into <= ticks(60) + 3) hits.add(new Hit.Circle(act.x, act.z, 3.6f, 0, 4));
            }
            default -> {
                if (into >= ticks(56) && into <= ticks(100)) {
                    float a = spew(act, into);
                    hits.add(new Hit.Sector(x, z, 1.5f, 9.5f, a - 0.3f, a + 0.3f, 0, 1.3f));
                }
            }
        }
    }

    @Override
    protected Frame.Figure figure(Act act, int t, Vector3f at, float yaw) {
        String animation = switch (act.kind) {
            case SLAM -> "vertical_atk";
            case SWEEP -> "horizontal_atk";
            case STOMP -> "foot_stomp";
            case FLOP -> "body_slam";
            default -> "upchuck";
        };
        return shown(at, yaw, animation, act.start);
    }

    @Override
    protected void effects(Act act, int into, Frame f) {
        float x = act.fromX, z = act.fromZ;
        switch (act.kind) {
            case SLAM -> {
                float[] p = fists(act);
                if (into == 2) {
                    f.sound("entity.piglin_brute.angry", x, 4, z, 3f, 0.6f);
                    f.notice("Double fists! Move, then jump", 0xFF5577);
                }
                if (into < ticks(45) && into % 5 == 0) f.warn(new Hit.Circle(p[0], p[1], 2.8f, 0, 3), 0xFF3355);
                if (into == ticks(45)) {
                    f.sound("entity.generic.explode", p[0], 0, p[1], 2f, 0.6f);
                    f.sound("block.anvil.land", p[0], 0, p[1], 1.5f, 0.5f);
                    f.particle("EXPLOSION", p[0], 0.5f, p[1], 6, 1.2f);
                    FluffyShapes.confetti(f, p[0], 0.5f, p[1], 1.8f, 8);
                }
            }
            case SWEEP -> {
                if (into == 2) {
                    f.sound("entity.piglin_brute.ambient", x, 4, z, 3f, 0.6f);
                    f.notice("High swat: DUCK", 0x66CCFF);
                }
                if (into < ticks(38) && into % 6 == 0) {
                    f.warn(new Hit.Sector(x, z, 0.8f, 8.5f, act.yaw - SWING, act.yaw + SWING, 1.58f, 3.2f), 0x66CCFF);
                }
                if (into == ticks(38)) f.sound("entity.player.attack.sweep", x, 2, z, 3f, 0.4f);
                if (into > ticks(38) && into <= ticks(50)) {
                    float a = swung(act, into);
                    for (float r = 2; r <= 8; r += 1.5f) f.particle("SWEEP_ATTACK", x + sin(a) * r, 2.2f, z + cos(a) * r, 1, 0.1f);
                }
            }
            case STOMP -> {
                if (into == 2) f.notice("Two stomps: jump, jump", 0xFFAA33);
                for (int i = 0; i < 2; i++) {
                    if (into == stomp(i)) {
                        f.sound("entity.ravager.step", x, 0, z, 3f, 0.5f);
                        f.sound("entity.generic.explode", x, 0, z, 1.2f, 0.8f);
                        f.particle("LARGE_SMOKE", x, 0.3f, z, 30, 1.6f);
                    }
                }
            }
            case FLOP -> {
                if (into == 2) {
                    f.sound("entity.pig.ambient", x, 4, z, 3f, 0.4f);
                    f.notice("BELLY FLOP incoming!", 0xFF3333);
                }
                if (into < ticks(60) && into % 5 == 0) f.warn(new Hit.Circle(act.x, act.z, 3.6f, 0, 4), 0xFF3333);
                if (into == ticks(43)) f.sound("entity.goat.long_jump", x, 2, z, 3f, 0.5f);
                if (into == ticks(60)) {
                    f.sound("entity.generic.explode", act.x, 0, act.z, 2.5f, 0.5f);
                    f.sound("block.honey_block.fall", act.x, 0, act.z, 3f, 0.4f);
                    f.particle("EXPLOSION", act.x, 0.5f, act.z, 10, 2.2f);
                    f.particle("CLOUD", act.x, 0.3f, act.z, 60, 2.4f);
                }
            }
            default -> {
                if (into == 2) {
                    f.sound("entity.camel.dash_ready", x, 4, z, 3f, 0.5f);
                    f.notice("It ate too much... get round its side", 0xAAFF44);
                }
                if (into < ticks(56) && into % 6 == 0) {
                    f.warn(new Hit.Sector(x, z, 1.5f, 9.5f, act.yaw - 1.1f, act.yaw + 1.1f, 0, 1.3f), 0xAAFF44);
                }
                if (into >= ticks(56) && into <= ticks(100)) {
                    float a = spew(act, into);
                    if (into % 4 == 0) f.sound("entity.slime.squish", x, 3, z, 2f, 0.6f);
                    for (float r = 2; r <= 9; r += 1.4f) f.particle("ITEM_SLIME", x + sin(a) * r, 0.6f, z + cos(a) * r, 4, 0.5f);
                }
            }
        }
    }

    @Override
    protected void draw(int t, Frame f) {
        Act act = moving(t);
        int into = act == null ? 0 : t - act.start;
        int kind = act == null ? SPAWN : act.kind;

        Frame.State slam = f.bone(mark);
        if (kind == SLAM && into < ticks(45)) {
            float[] p = fists(act);
            slam.at(p[0], 0, p[1]).scale(1 + 0.05f * sin(t));
        } else {
            slam.hide();
        }
        Frame.State flop = f.bone(shadow);
        if (kind == FLOP && into < ticks(60)) flop.at(act.x, 0, act.z).scale(0.4f + 0.6f * clamp01(into / (float) ticks(56)));
        else flop.hide();

        for (int i = 0; i < rings.length; i++) {
            Frame.State ring = f.bone(rings[i]);
            float r = 0;
            float x = 0, z = 0;
            boolean on = false;
            if (kind == STOMP) {
                int from = stomp(i);
                r = grow(into, from);
                on = into >= from && r < 16;
                x = act.fromX;
                z = act.fromZ;
            } else if (kind == SLAM && i == 0) {
                int from = ticks(45) + 8;
                r = grow(into, from);
                on = into >= from && r < 11;
                x = fists(act)[0];
                z = fists(act)[1];
            }
            if (on) ring.at(x, 0, z).scale(r / 6, 1, r / 6).danger();
            else ring.hide();
        }
        for (int i = 0; i < sweets.length; i++) {
            Frame.State sweet = f.bone(sweets[i]);
            if (kind != SICK || into < ticks(56) || into > ticks(100)) {
                sweet.hide();
                continue;
            }
            // A steady stream from its mouth down to the floor
            float k = ((into * 0.07f + i / (float) sweets.length) % 1);
            float a = spew(act, into) + sin(i * 2.3) * 0.2f;
            float r = 1.5f + k * 7.8f;
            sweet.at(act.fromX + sin(a) * r, 0.4f + 3.6f * (1 - k) * (1 - k) + Math.abs(sin(k * 14)) * 0.2f,
                    act.fromZ + cos(a) * r).rotY(i).rotX(t * 0.4).danger();
        }
    }
}
