package com.blockforge.chaoscraft.modes.fluffy.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;
import org.joml.Vector3f;

import java.util.List;

/**
 * Goosezilla. Three rhythmic pecks (middle, both sides, middle), rings of honking to hop, a wing
 * gust that shoves you about under falling eggs, and a head-down charge across the yard.
 */
public class GooseBoss extends FluffyBoss {
    private static final int PECK = 0, HONK = 1, GUST = 2, CHARGE = 3;
    private static final float FANNED = 0.5f;

    private Bone[] strips, rings, eggs, yolks;
    private Bone track;

    @Override
    public String model() {
        return "mf_goosezilla";
    }

    @Override
    protected int moveCount() {
        return 4;
    }

    @Override
    protected int moveLength(int kind) {
        return switch (kind) {
            case PECK -> 90;
            case HONK -> 110;
            case GUST -> 110;
            default -> 100;
        };
    }

    @Override
    protected float modelScale() {
        return scale(2.0f);
    }

    @Override
    protected int deathLength() {
        return 100;
    }

    @Override
    protected void props() {
        strips = new Bone[2];
        for (int i = 0; i < strips.length; i++) {
            strips[i] = bone();
            for (int k = 0; k < 8; k++) {
                FluffyShapes.add(strips[i], k % 2 == 0 ? "orange_concrete" : "yellow_concrete", 0, 0.05f, 1.6f + k,
                        1.2f - k * 0.05f, 0.05f, 0.8f);
            }
        }
        rings = new Bone[3];
        for (int i = 0; i < rings.length; i++) {
            rings[i] = bone();
            FluffyShapes.ring(rings[i], "white_wool", 0, 0.25f, 0, 6, 36, 0.3f, 0.45f);
        }
        eggs = new Bone[6];
        yolks = new Bone[6];
        for (int i = 0; i < eggs.length; i++) {
            eggs[i] = bone();
            FluffyShapes.ball(eggs[i], "bone_block", 0, 0, 0, 0.75f);
            FluffyShapes.ball(eggs[i], "bone_block", 0, 0.5f, 0, 0.55f);
            yolks[i] = bone();
            FluffyShapes.disc(yolks[i], "white_wool", 0, 0.04f, 0, 1.4f, 0.08f);
            FluffyShapes.disc(yolks[i], "yellow_concrete", 0.2f, 0.12f, 0, 0.6f, 0.16f);
        }
        track = bone();
        for (int k = 0; k < 14; k++) {
            for (int side = -1; side <= 1; side += 2) {
                track.add(FluffyShapes.box("orange_terracotta", side * 0.45f, 0.05f, 1.5f + k * 1.5f, 1.1f, 0.05f, 0.25f)
                        .rotY(side * 0.7));
            }
        }
    }

    @Override
    protected boolean drags(Act act) {
        return act.kind == GUST;
    }

    private float chargeSpeed() {
        return Math.min(0.62f, 0.5f * stage.speed());
    }

    @Override
    protected void aim(Act act, Actor prey) {
        if (act.kind == GUST) {
            act.spots = new float[12];
            act.spots[0] = act.x;
            act.spots[1] = act.z;
            for (int i = 1; i < 6; i++) {
                double a = stage.random.nextDouble() * Math.PI * 2;
                float r = 2.4f + stage.random.nextFloat() * 3.5f;
                float[] spot = inside(act.x + sin(a) * r, act.z + cos(a) * r, ARENA - 1);
                act.spots[i * 2] = spot[0];
                act.spots[i * 2 + 1] = spot[1];
            }
        }
        if (act.kind == CHARGE) {
            float far = 0;
            while (far < 2 * ARENA && Math.hypot(act.fromX + sin(act.yaw) * (far + 0.5f),
                    act.fromZ + cos(act.yaw) * (far + 0.5f)) < ARENA - 1.5f) {
                far += 0.5f;
            }
            act.spots = new float[]{far};
        }
    }

    @Override
    protected void place(Act act, float into, Vector3f out) {
        float gone = 0;
        if (act.kind == CHARGE) gone = Math.max(0, Math.min(act.spots[0], (into - ticks(36)) * chargeSpeed()));
        out.set(act.fromX + sin(act.yaw) * gone, 0, act.fromZ + cos(act.yaw) * gone);
    }

    private int egg(int i) {
        return ticks(38 + i * 9);
    }

    private int honk(int i) {
        return ticks(26 + i * 22);
    }

    private float wave(int into, int i) {
        return 1.8f + (into - honk(i)) * Math.min(0.36f, 0.3f * stage.speed());
    }

    private static void lane(List<Hit> hits, Act act, float yaw) {
        hits.add(new Hit.Lane(act.fromX + sin(yaw) * 1.2f, act.fromZ + cos(yaw) * 1.2f,
                act.fromX + sin(yaw) * 9.5f, act.fromZ + cos(yaw) * 9.5f, 1.4f, 0, 3));
    }

    @Override
    protected void attack(Act act, int into, List<Hit> hits) {
        switch (act.kind) {
            case PECK -> {
                for (int i = 0; i < 3; i++) {
                    int at = ticks(32 + i * 22);
                    if (into < at || into > at + 2) continue;
                    if (i == 1) {
                        lane(hits, act, act.yaw - FANNED);
                        lane(hits, act, act.yaw + FANNED);
                    } else {
                        lane(hits, act, act.yaw);
                    }
                }
            }
            case HONK -> {
                for (int i = 0; i < 3; i++) {
                    float r = wave(into, i);
                    if (into >= honk(i) && r < 15) hits.add(new Hit.Ring(act.fromX + i * 0.002f, act.fromZ, r, 0.6f, 0, 0.55f));
                }
            }
            case GUST -> {
                for (int i = 0; i < 6; i++) {
                    if (into >= egg(i) && into <= egg(i) + 2) {
                        hits.add(new Hit.Circle(act.spots[i * 2], act.spots[i * 2 + 1], 1.5f, 0, 3));
                    }
                }
            }
            default -> {
                float gone = (into - ticks(36)) * chargeSpeed();
                if (gone >= 0 && gone <= act.spots[0]) {
                    hits.add(new Hit.Circle(act.fromX + sin(act.yaw) * gone, act.fromZ + cos(act.yaw) * gone, 1.6f, 0, 3.5f));
                }
            }
        }
    }

    @Override
    protected Frame.Figure figure(Act act, int t, Vector3f at, float yaw) {
        int into = t - act.start;
        switch (act.kind) {
            case PECK -> {
                for (int i = 2; i >= 0; i--) {
                    int from = ticks(32 + i * 22) - ticks(14);
                    if (into >= from) return shown(at, yaw + (i == 1 ? sin(into * 0.9) * 0.3f : 0), "attack", act.start + from);
                }
                return shown(at, yaw, "idle", act.start);
            }
            case HONK, GUST -> {
                return into >= ticks(12) ? shown(at, yaw, "pull", act.start + ticks(12)) : shown(at, yaw, "idle", act.start);
            }
            default -> {
                return into >= ticks(36) ? shown(at, yaw, "walk", act.start + ticks(36)) : shown(at, yaw, "idle", act.start);
            }
        }
    }

    @Override
    protected void effects(Act act, int into, Frame f) {
        float x = act.fromX, z = act.fromZ;
        switch (act.kind) {
            case PECK -> {
                if (into == 2) {
                    f.sound("entity.goat.screaming.ambient", x, 3, z, 3f, 0.6f);
                    f.notice("PECK: step out, back in, out", 0xFFAA22);
                }
                for (int i = 0; i < 3; i++) {
                    if (into != ticks(32 + i * 22)) continue;
                    for (int side = i == 1 ? -1 : 0; side <= (i == 1 ? 1 : 0); side += 2) {
                        float a = act.yaw + side * FANNED;
                        for (float r = 2; r < 10; r += 1.5f) f.particle("CRIT", x + sin(a) * r, 0.3f, z + cos(a) * r, 10, 0.4f);
                        f.sound("block.anvil.land", x + sin(a) * 6, 0, z + cos(a) * 6, 1.2f, 1.4f);
                        if (i != 1) break;
                    }
                    f.sound("entity.chicken.hurt", x, 2, z, 3f, 0.5f);
                }
            }
            case HONK -> {
                if (into == 2) f.notice("HONK: jump the rings", 0xFFFFFF);
                for (int i = 0; i < 3; i++) {
                    if (into == honk(i)) {
                        f.sound("entity.goat.screaming.ambient", x, 3, z, 3f, 0.5f + i * 0.15f);
                        f.particle("SONIC_BOOM", x + sin(act.yaw) * 2, 2.8f, z + cos(act.yaw) * 2, 1, 0.1f);
                    }
                }
            }
            case GUST -> {
                if (into == 2) f.notice("Wing gust and falling eggs!", 0xFFEE88);
                if (into >= ticks(20) && into <= ticks(92) && into % 10 == 0) {
                    for (Actor actor : stage.actors) {
                        float dx = actor.pos.x - x, dz = actor.pos.z - z, far = Math.max(0.5f, (float) Math.hypot(dx, dz));
                        f.push(actor.pos.x, actor.pos.z, 0.3f, dx / far * 0.12f, 0, dz / far * 0.12f);
                    }
                    f.sound("entity.ender_dragon.flap", x, 2, z, 1.5f, 1.3f);
                    for (float r = 2; r < 8; r += 2) f.particle("CLOUD", x + sin(act.yaw) * r, 1, z + cos(act.yaw) * r, 8, 1.2f);
                }
                for (int i = 0; i < 6; i++) {
                    float ex = act.spots[i * 2], ez = act.spots[i * 2 + 1];
                    if (into < egg(i) && into % 4 == 0 && into > egg(i) - ticks(30)) {
                        f.warn(new Hit.Circle(ex, ez, 1.5f, 0, 3), 0xFFDD33);
                    }
                    if (into == egg(i)) {
                        f.sound("entity.turtle.egg_crack", ex, 0, ez, 3f, 0.6f);
                        f.sound("entity.generic.explode", ex, 0, ez, 0.6f, 1.7f);
                        f.particle("POOF", ex, 0.4f, ez, 20, 1f);
                        f.dust(0xFFDD22, ex, 0.5f, ez, 20, 1.1f, 1.6f);
                    }
                }
            }
            default -> {
                float far = act.spots[0];
                if (into == 2) {
                    f.sound("entity.goat.screaming.ambient", x, 3, z, 3f, 0.8f);
                    f.notice("It's going to CHARGE", 0xFF4444);
                }
                if (into < ticks(36) && into % 5 == 0) {
                    f.warn(new Hit.Lane(x, z, x + sin(act.yaw) * far, z + cos(act.yaw) * far, 3.2f, 0, 3.5f), 0xFF4444);
                }
                float gone = (into - ticks(36)) * chargeSpeed();
                if (gone > 0 && gone < far && into % 3 == 0) {
                    float cx = x + sin(act.yaw) * gone, cz = z + cos(act.yaw) * gone;
                    f.sound("entity.ravager.step", cx, 0, cz, 2f, 0.8f);
                    f.particle("LARGE_SMOKE", cx, 0.3f, cz, 6, 0.8f);
                }
            }
        }
    }

    @Override
    protected void draw(int t, Frame f) {
        Act act = moving(t);
        int into = act == null ? 0 : t - act.start;
        int kind = act == null ? SPAWN : act.kind;

        for (int i = 0; i < strips.length; i++) {
            Frame.State strip = f.bone(strips[i]);
            int peck = -1;
            if (kind == PECK) {
                for (int k = 2; k >= 0; k--) if (into <= ticks(32 + k * 22) + 3) peck = k;
            }
            if (peck < 0 || i == 1 && peck != 1) {
                strip.hide();
                continue;
            }
            float yaw = act.yaw + (peck == 1 ? (i == 0 ? -FANNED : FANNED) : 0);
            strip.at(act.fromX, 0, act.fromZ).rotY(yaw);
            if (into >= ticks(32 + peck * 22) - 6) strip.danger();
        }
        for (int i = 0; i < rings.length; i++) {
            Frame.State ring = f.bone(rings[i]);
            float r = kind == HONK ? wave(into, i) : 0;
            if (kind != HONK || into < honk(i) || r >= 15) ring.hide();
            else ring.at(act.fromX, 0, act.fromZ).scale(r / 6, 1, r / 6).danger();
        }
        for (int i = 0; i < eggs.length; i++) {
            Frame.State egg = f.bone(eggs[i]), yolk = f.bone(yolks[i]);
            int left = kind == GUST ? egg(i) - into : 100;
            if (kind != GUST || left > 24 || left <= 0) egg.hide();
            else egg.at(act.spots[i * 2], 0.7f + left * 0.36f, act.spots[i * 2 + 1]).rotZ(sin(t * 0.6) * 0.2).danger();
            if (kind != GUST || left > 0) yolk.hide();
            else yolk.at(act.spots[i * 2], 0, act.spots[i * 2 + 1]).scale(smooth(-left / 4f + 0.25f));
        }
        Frame.State arrows = f.bone(track);
        if (kind == CHARGE && into < ticks(36)) {
            arrows.at(act.fromX, 0, act.fromZ).rotY(act.yaw).scale(1, 1, smooth(into / 14f));
        } else {
            arrows.hide();
        }
    }
}
