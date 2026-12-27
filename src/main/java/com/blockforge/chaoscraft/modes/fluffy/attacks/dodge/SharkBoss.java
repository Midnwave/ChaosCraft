package com.blockforge.chaoscraft.modes.fluffy.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;
import org.joml.Vector3f;

import java.util.List;

/**
 * The Bath Shark: a shark in an enormous bathtub. Its fin slices at you, it erupts from under your
 * feet, it spins round the plug hole among the rubber ducks and it lunges, jaws first.
 */
public class SharkBoss extends FluffyBoss {
    private static final int FINS = 0, BREACH = 1, PLUG = 2, LUNGE = 3;
    private static final int[] FIN_AIM = {6, 38, 68}, FIN_GO = {20, 52, 82};
    private static final int[] BITE_AIM = {4, 34, 60}, BITE_GO = {22, 50, 74};

    private Bone water, fin, plug, bubbles;
    private Bone[] ducks, rings;

    @Override
    public String model() {
        return "shark";
    }

    @Override
    protected int moveCount() {
        return 4;
    }

    @Override
    protected int moveLength(int kind) {
        return switch (kind) {
            case FINS -> 116;
            case BREACH -> Math.round(Math.max(104, (ringAt(1) + 34) * stage.speed()));
            case PLUG -> 140;
            default -> 100;
        };
    }

    @Override
    protected float modelScale() {
        return scale(1.4f);
    }

    @Override
    protected int deathLength() {
        return 80;
    }

    @Override
    protected float walkSpeed() {
        return 0.2f;
    }

    @Override
    protected float standOff() {
        return 6;
    }

    @Override
    protected void props() {
        water = bone();
        FluffyShapes.disc(water, "light_blue_stained_glass", 0, 0.03f, 0, 10.8f, 0.04f);
        FluffyShapes.ring(water, "white_concrete", 0, 0.45f, 0, 11.7f, 48, 0.6f, 0.9f);
        fin = bone();
        for (int k = 0; k < 5; k++) {
            FluffyShapes.add(fin, "gray_concrete", 0, 0.2f + k * 0.34f, -k * 0.2f, 0.22f, 0.36f, 1.5f - k * 0.3f);
        }
        plug = bone();
        FluffyShapes.disc(plug, "black_concrete", 0, 0.08f, 0, 1.6f, 0.08f);
        FluffyShapes.ring(plug, "light_gray_concrete", 0, 0.14f, 0, 1.7f, 18, 0.3f, 0.14f);
        for (int k = 0; k < 4; k++) FluffyShapes.add(plug, "iron_block", 0, 0.2f, 0, 3.2f, 0.06f, 0.14f);
        bubbles = bone();
        for (int k = 0; k < 14; k++) {
            float a = k * 2.4f, r = 0.4f + (k % 5) * 0.48f, s = 0.3f + (k % 3) * 0.14f;
            FluffyShapes.add(bubbles, "white_stained_glass", sin(a) * r, s / 2, cos(a) * r, s, s, s);
        }
        ducks = new Bone[7];
        for (int i = 0; i < ducks.length; i++) {
            ducks[i] = bone();
            FluffyShapes.duck(ducks[i], 0.6f);
        }
        rings = new Bone[2];
        for (int i = 0; i < rings.length; i++) {
            rings[i] = bone();
            FluffyShapes.ring(rings[i], "light_blue_concrete", 0, 0.25f, 0, 6, 36, 0.3f, 0.45f);
        }
    }

    @Override
    protected void aim(Act act, Actor prey) {
        if (act.kind == FINS || act.kind == LUNGE) act.spots = new float[15];
    }

    private float finSpeed() {
        return Math.min(0.62f, 0.55f * stage.speed());
    }

    /** A pass or a lunge: from x, z, to x, z and which way it points. */
    private static float yawOf(Act act, int i) {
        return act.spots[i * 5 + 4];
    }

    private static float lengthOf(Act act, int i) {
        return (float) Math.hypot(act.spots[i * 5 + 2] - act.spots[i * 5], act.spots[i * 5 + 3] - act.spots[i * 5 + 1]);
    }

    private float orbitAngle(Act act, int into) {
        float start = (float) Math.atan2(act.fromX, act.fromZ);
        return start + Math.max(0, into - ticks(20)) * Math.min(0.085f, 0.064f * stage.speed());
    }

    /** It circles tight, swings out wide through the ducks, then closes in again. */
    private float orbitRadius(int into) {
        float n = into * stage.speed();
        return 4 + 4.3f * (smooth((n - 56) / 22f) - smooth((n - 100) / 22f));
    }

    @Override
    protected void place(Act act, float into, Vector3f out) {
        out.set(act.fromX, 0, act.fromZ);
        switch (act.kind) {
            case FINS -> {
                float under = -1.3f * clamp01(into / 8f);
                out.y = under;
                for (int i = 0; i < act.step; i++) {
                    float gone = (into - ticks(FIN_GO[i])) * finSpeed(), length = lengthOf(act, i);
                    float k = length < 0.01f ? 1 : clamp01(gone / length);
                    if (gone > 0) {
                        out.set(lerp(act.spots[i * 5], act.spots[i * 5 + 2], k), under,
                                lerp(act.spots[i * 5 + 1], act.spots[i * 5 + 3], k));
                    }
                }
                out.y = under * (1 - clamp01((into - ticks(104)) / 10f));
            }
            case BREACH -> {
                if (into < ticks(14)) {
                    out.y = -3 * into / ticks(14);
                    return;
                }
                out.set(act.x, -3, act.z);
                if (into >= ticks(36)) {
                    float k = clamp01((into - ticks(36)) / (float) Math.max(1, ticks(62) - ticks(36)));
                    out.y = -3 * (1 - k) + sin(Math.PI * k) * 4;
                }
            }
            case PLUG -> {
                float a = orbitAngle(act, (int) into), k = smooth(into / ticks(20));
                float leave = (float) Math.hypot(act.fromX, act.fromZ);
                float r = lerp(leave, orbitRadius((int) into), k);
                out.set(sin(a) * r, 0, cos(a) * r);
            }
            case LUNGE -> {
                for (int i = 0; i < act.step; i++) {
                    float k = clamp01((into - ticks(BITE_GO[i])) / Math.max(1f, ticks(8)));
                    if (k > 0) {
                        out.set(lerp(act.spots[i * 5], act.spots[i * 5 + 2], k), sin(Math.PI * k) * 1.2f,
                                lerp(act.spots[i * 5 + 1], act.spots[i * 5 + 3], k));
                    }
                }
            }
            default -> { }
        }
    }

    /** When wake ring i sets off: far enough apart to land between the two jumps. */
    private int ringAt(int i) {
        return ticks(50) + i * Math.max(15, ticks(16));
    }

    private float wake(int into, int i) {
        return 2.4f + (into - ringAt(i)) * Math.min(0.36f, 0.3f * stage.speed());
    }

    private float[] duckAt(int into, int i) {
        boolean inner = i < 3;
        float r = inner ? 6.8f : 10.3f;
        float a = inner ? -into * 0.03f * stage.speed() + i * 2.094f : into * 0.022f * stage.speed() + (i - 3) * 1.571f;
        return new float[]{sin(a) * r, cos(a) * r};
    }

    @Override
    protected void attack(Act act, int into, List<Hit> hits) {
        switch (act.kind) {
            case FINS -> {
                for (int i = 0; i < act.step; i++) {
                    float gone = (into - ticks(FIN_GO[i])) * finSpeed(), length = lengthOf(act, i);
                    if (gone < 0 || gone > length || length < 0.01f) continue;
                    float k = gone / length;
                    hits.add(new Hit.Circle(lerp(act.spots[i * 5], act.spots[i * 5 + 2], k),
                            lerp(act.spots[i * 5 + 1], act.spots[i * 5 + 3], k), 1.15f, 0, 1.2f));
                }
            }
            case BREACH -> {
                if (into >= ticks(40) && into <= ticks(40) + 3) hits.add(new Hit.Circle(act.x, act.z, 2.8f, 0, 4));
                for (int i = 0; i < 2; i++) {
                    float r = wake(into, i);
                    if (into >= ringAt(i) && r < 13) hits.add(new Hit.Ring(act.x + i * 0.002f, act.z, r, 0.6f, 0, 0.55f));
                }
            }
            case PLUG -> {
                if (into < ticks(22) || into > ticks(132)) return;
                float a = orbitAngle(act, into), r = orbitRadius(into), long_ = 2.4f / r;
                hits.add(new Hit.Circle(sin(a) * r, cos(a) * r, 1.1f, 0, 2));
                hits.add(new Hit.Circle(sin(a + long_) * r, cos(a + long_) * r, 1.1f, 0, 2));
                hits.add(new Hit.Circle(sin(a - long_ * 0.85f) * r, cos(a - long_ * 0.85f) * r, 0.9f, 0, 2));
                hits.add(new Hit.Circle(0, 0, 1.6f, 0, 0.9f));
                for (int i = 0; i < ducks.length; i++) {
                    float[] duck = duckAt(into, i);
                    hits.add(new Hit.Circle(duck[0], duck[1], 0.75f, 0, 1.6f));
                }
            }
            default -> {
                for (int i = 0; i < act.step; i++) {
                    int from = ticks(BITE_GO[i]), length = Math.max(1, ticks(8));
                    if (into < from || into > from + length) continue;
                    float along = 2.4f + (into - from) / (float) length * lengthOf(act, i);
                    float yaw = yawOf(act, i);
                    hits.add(new Hit.Circle(act.spots[i * 5] + sin(yaw) * along, act.spots[i * 5 + 1] + cos(yaw) * along,
                            1.5f, 0, 3));
                }
            }
        }
    }

    @Override
    protected Frame.Figure figure(Act act, int t, Vector3f at, float yaw) {
        int into = t - act.start;
        switch (act.kind) {
            case FINS -> {
                return shown(at, act.step == 0 ? yaw : yawOf(act, act.step - 1), "walk", act.start);
            }
            case BREACH -> {
                return into >= ticks(24) ? shown(at, yaw, "bite1", act.start + ticks(24)) : shown(at, yaw, "walk", act.start);
            }
            case PLUG -> {
                return shown(at, orbitAngle(act, into) + (float) Math.PI / 2, "walk", act.start);
            }
            default -> {
                for (int i = act.step - 1; i >= 0; i--) {
                    int from = ticks(BITE_GO[i]) - ticks(5);
                    if (into >= from) return shown(at, yawOf(act, i), "bite2", act.start + from);
                }
                return shown(at, act.step == 0 ? yaw : yawOf(act, act.step - 1), "idle", act.start);
            }
        }
    }

    /** Chooses the next pass or lunge, from where the last one ended to where its prey is now. */
    private void follow(Act act, int into, Frame f) {
        int[] when = act.kind == FINS ? FIN_AIM : act.kind == LUNGE ? BITE_AIM : null;
        if (when == null || act.step >= 3 || into < ticks(when[act.step])) return;
        int i = act.step;
        Actor prey = prey(act);
        float x = i == 0 ? act.fromX : act.spots[i * 5 - 3], z = i == 0 ? act.fromZ : act.spots[i * 5 - 2];
        float dx = prey.pos.x - x, dz = prey.pos.z - z, far = (float) Math.hypot(dx, dz);
        float yaw = far < 0.2f ? act.yaw : (float) Math.atan2(dx, dz);
        float length = act.kind == FINS ? Math.min(13, far + 3.5f) : Math.max(2, Math.min(9, far - 1.5f));
        float[] to = inside(x + sin(yaw) * length, z + cos(yaw) * length, act.kind == FINS ? ARENA - 1 : ARENA - 2);
        act.spots[i * 5] = x;
        act.spots[i * 5 + 1] = z;
        act.spots[i * 5 + 2] = to[0];
        act.spots[i * 5 + 3] = to[1];
        act.spots[i * 5 + 4] = (float) Math.atan2(to[0] - x, to[1] - z);
        act.step++;
        replan();
        f.sound(act.kind == FINS ? "block.note_block.bass" : "entity.elder_guardian.ambient", x, 1, z, 3f,
                act.kind == FINS ? 0.6f + i * 0.15f : 1.4f);
    }

    @Override
    protected void effects(Act act, int into, Frame f) {
        follow(act, into, f);
        float x = act.fromX, z = act.fromZ;
        switch (act.kind) {
            case FINS -> {
                if (into == 2) f.notice("Dun dun... get out of the fin's way", 0x88CCFF);
                for (int i = 0; i < act.step; i++) {
                    float x1 = act.spots[i * 5], z1 = act.spots[i * 5 + 1], x2 = act.spots[i * 5 + 2], z2 = act.spots[i * 5 + 3];
                    if (into < ticks(FIN_GO[i]) && into % 4 == 0) f.warn(new Hit.Lane(x1, z1, x2, z2, 2.3f, 0, 1.2f), 0x2288FF);
                    if (into == ticks(FIN_GO[i])) f.sound("entity.dolphin.splash", x1, 0, z1, 3f, 0.6f);
                    float gone = (into - ticks(FIN_GO[i])) * finSpeed(), length = lengthOf(act, i);
                    if (gone > 0 && gone < length && into % 2 == 0) {
                        float k = gone / length;
                        f.particle("SPLASH", lerp(x1, x2, k), 0.3f, lerp(z1, z2, k), 20, 0.8f);
                    }
                }
            }
            case BREACH -> {
                if (into == 2) {
                    f.sound("entity.generic.splash", x, 0, z, 3f, 0.6f);
                    f.notice("Bubbles... MOVE, then hop the waves", 0x88CCFF);
                }
                if (into < ticks(40) && into % 4 == 0) {
                    f.warn(new Hit.Circle(act.x, act.z, 2.8f, 0, 4), 0x2288FF);
                    f.particle("BUBBLE_POP", act.x, 0.4f, act.z, 14, 1.6f);
                    f.sound("block.bubble_column.upwards_ambient", act.x, 0, act.z, 2f, 0.7f + into * 0.01f);
                }
                if (into == ticks(40)) {
                    f.sound("entity.player.splash.high_speed", act.x, 0, act.z, 4f, 0.5f);
                    f.sound("entity.generic.explode", act.x, 0, act.z, 1.5f, 1.3f);
                    f.particle("SPLASH", act.x, 0.5f, act.z, 150, 2.6f);
                    f.particle("CLOUD", act.x, 1, act.z, 30, 1.8f);
                }
                for (int i = 0; i < 2; i++) {
                    if (into == ringAt(i)) f.sound("entity.generic.splash", act.x, 0, act.z, 3f, 1.1f);
                }
            }
            case PLUG -> {
                if (into == 2) {
                    f.sound("block.bubble_column.whirlpool_ambient", 0, 0, 0, 4f, 0.8f);
                    f.notice("Someone pulled the PLUG! Weave the ducks", 0x88CCFF);
                }
                if (into == ticks(52)) {
                    f.sound("entity.elder_guardian.curse", 0, 1, 0, 2f, 1.6f);
                    f.notice("It's swinging WIDE: get inside!", 0xFF6666);
                }
                if (into >= ticks(22) && into <= ticks(132)) {
                    if (into % 8 == 0) {
                        for (Actor actor : stage.actors) {
                            float far = Math.max(0.5f, (float) Math.hypot(actor.pos.x, actor.pos.z));
                            f.push(actor.pos.x, actor.pos.z, 0.3f, -actor.pos.x / far * 0.12f, 0, -actor.pos.z / far * 0.12f);
                        }
                    }
                    if (into % 16 == 0) f.sound("block.bubble_column.whirlpool_inside", 0, 0, 0, 3f, 0.9f);
                    for (int k = 0; k < 3; k++) {
                        float a = into * 0.2f + k * 2.1f, r = 1.5f + ((into * 3 + k * 20) % 60) / 60f * 6;
                        f.particle("BUBBLE_POP", sin(a) * (8.5f - r), 0.3f, cos(a) * (8.5f - r), 3, 0.2f);
                    }
                }
            }
            default -> {
                if (into == 2) f.notice("Jaws first: three lunges", 0xFF6666);
                for (int i = 0; i < act.step; i++) {
                    float x1 = act.spots[i * 5], z1 = act.spots[i * 5 + 1], yaw = yawOf(act, i);
                    float reach = lengthOf(act, i) + 2.4f;
                    if (into < ticks(BITE_GO[i]) && into % 4 == 0) {
                        f.warn(new Hit.Lane(x1 + sin(yaw) * 2, z1 + cos(yaw) * 2, x1 + sin(yaw) * reach, z1 + cos(yaw) * reach,
                                3, 0, 3), 0xFF4444);
                    }
                    if (into == ticks(BITE_GO[i]) + ticks(6)) {
                        float bx = x1 + sin(yaw) * reach, bz = z1 + cos(yaw) * reach;
                        f.sound("entity.evoker_fangs.attack", bx, 1, bz, 3f, 0.6f);
                        f.particle("CRIT", bx, 1, bz, 30, 1.2f);
                        f.particle("SPLASH", bx, 0.4f, bz, 40, 1.4f);
                    }
                }
            }
        }
    }

    @Override
    protected boolean drags(Act act) {
        return act.kind == PLUG;
    }

    private Dodger roomy;

    /** The plughole shoves people a hand's width at a time, so the dodge keeps that much to spare. */
    @Override
    protected Coach read(int t, Actor me) {
        Act act = moving(t);
        if (act == null || act.kind != PLUG) return super.read(t, me);
        if (roomy == null) {
            roomy = new Dodger(k -> at(k).stream().map(hit -> hit instanceof Hit.Circle c
                    ? new Hit.Circle(c.x(), c.z(), c.radius() + 0.15f, c.yMin(), c.yMax()) : hit).toList(), 30);
        }
        return roomy.coach(t, me, fence(t));
    }

    @Override
    protected void draw(int t, Frame f) {
        Act act = moving(t);
        int into = act == null ? 0 : t - act.start;
        int kind = act == null ? SPAWN : act.kind;

        float fill = smooth(t / 20f);
        f.bone(water).at(0, -0.4f * (1 - fill), 0).scale(fill, 1, fill);

        Frame.State dorsal = f.bone(fin);
        Vector3f at = new Vector3f();
        if (kind == FINS) place(act, into, at);
        if (kind == FINS && at.y < -0.8f) {
            dorsal.at(at.x, 0, at.z).rotY(act.step == 0 ? act.yaw : yawOf(act, act.step - 1)).danger();
        } else {
            dorsal.hide();
        }

        Frame.State hole = f.bone(plug);
        if (kind == PLUG) hole.at(0, 0, 0).rotY(-into * 0.25).scale(smooth(into / 16f)).danger();
        else hole.hide();

        Frame.State fizz = f.bone(bubbles);
        if (kind == BREACH && into < ticks(40)) {
            fizz.at(act.x, 0.1f * Math.abs(sin(t * 0.8)), act.z).rotY(t * 0.3).scale(0.6f + 0.5f * clamp01(into / (float) ticks(40)));
        } else {
            fizz.hide();
        }

        for (int i = 0; i < rings.length; i++) {
            Frame.State ring = f.bone(rings[i]);
            float r = kind == BREACH ? wake(into, i) : 0;
            if (kind != BREACH || into < ringAt(i) || r >= 13) ring.hide();
            else ring.at(act.x, 0, act.z).scale(r / 6, 1, r / 6).danger();
        }
        for (int i = 0; i < ducks.length; i++) {
            Frame.State duck = f.bone(ducks[i]);
            if (kind == PLUG) {
                float[] now = duckAt(into, i), next = duckAt(into + 1, i);
                duck.at(now[0], 0.08f * sin(t * 0.3 + i), now[1]).rotY((float) Math.atan2(next[0] - now[0], next[1] - now[1]))
                        .scale(1.2f * smooth(into / (float) ticks(20)));
                if (into >= ticks(22)) duck.danger();
            } else {
                // Idle ducks bob round the edge of the tub
                float a = i * 0.9f + t * 0.004f;
                duck.at(sin(a) * 12.6f, 0.9f + 0.08f * sin(t * 0.2 + i), cos(a) * 12.6f).rotY(a + 1.6f);
            }
        }
    }
}
