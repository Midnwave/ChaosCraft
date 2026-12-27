package com.blockforge.chaoscraft.modes.fluffy.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;
import org.joml.Vector3f;

import java.util.List;

/**
 * The Bubblegum Blob. It bounces after you, spits rings of gumballs in turning fans, blows bubble
 * rings at your head and then one at your feet, and sucks you in before it flops down flat.
 */
public class JellyBoss extends FluffyBoss {
    private static final int HOPS = 0, GLOBS = 1, BUBBLES = 2, FLOP = 3;
    private static final int[] HOP_AIM = {4, 34, 58}, HOP_GO = {20, 46, 68}, HOP_DOWN = {38, 62, 82};
    private static final int[] SPIT = {22, 42, 62};
    private static final int[] BLOW = {24, 44, 66};
    private static final int WAYS = 8;

    private Bone mark, crown;
    private Bone[] waves, gums;

    @Override
    public String model() {
        return "t_jellypink";
    }

    @Override
    protected int moveCount() {
        return 4;
    }

    @Override
    protected int moveLength(int kind) {
        return switch (kind) {
            case HOPS -> 112;
            case GLOBS -> 108;
            case BUBBLES -> 108;
            default -> 108;
        };
    }

    @Override
    protected float modelScale() {
        return scale(7f);
    }

    /** The model hangs below its own feet, so it is lifted to sit on the floor. */
    @Override
    protected float restHeight() {
        return 0.31f * modelScale();
    }

    @Override
    protected float walkBounce(float into) {
        return Math.abs(sin(into * 0.3)) * 1.1f;
    }

    @Override
    protected String walkAnimation() {
        return "idle";
    }

    @Override
    protected String deathAnimation() {
        return "idle";
    }

    @Override
    protected float deathScale(float progress) {
        return 1 - 0.95f * progress;
    }

    @Override
    protected int deathLength() {
        return 50;
    }

    @Override
    protected void props() {
        mark = bone();
        FluffyShapes.ring(mark, "magenta_concrete", 0, 0.07f, 0, 3, 30, 0.25f, 0.08f);
        FluffyShapes.disc(mark, "pink_stained_glass", 0, 0.05f, 0, 2.2f, 0.05f);
        crown = bone();
        FluffyShapes.add(crown, "gold_block", 0, 0, 0, 1.3f, 0.3f, 1.3f);
        for (int k = 0; k < 4; k++) {
            float a = k * 1.571f;
            FluffyShapes.add(crown, "gold_block", sin(a) * 0.55f, 0.4f, cos(a) * 0.55f, 0.25f, 0.55f, 0.25f);
        }
        FluffyShapes.add(crown, "red_concrete", 0, 0.35f, 0, 0.4f, 0.4f, 0.4f);
        waves = new Bone[3];
        String[] colour = {"pink_stained_glass", "magenta_stained_glass", "purple_concrete"};
        for (int i = 0; i < waves.length; i++) {
            waves[i] = bone();
            FluffyShapes.ring(waves[i], colour[i], 0, 0, 0, 6, 36, 0.35f, 0.45f);
        }
        gums = new Bone[WAYS * SPIT.length];
        String[] gum = {"pink_concrete", "light_blue_concrete", "lime_concrete"};
        for (int i = 0; i < gums.length; i++) {
            gums[i] = bone();
            FluffyShapes.ball(gums[i], gum[i / WAYS], 0, 0, 0, 0.7f);
        }
    }

    @Override
    protected void aim(Act act, Actor prey) {
        if (act.kind == HOPS) act.spots = new float[6];
    }

    private float[] landed(Act act, int i) {
        return i < 0 ? new float[]{act.fromX, act.fromZ} : new float[]{act.spots[i * 2], act.spots[i * 2 + 1]};
    }

    @Override
    protected void place(Act act, float into, Vector3f out) {
        out.set(act.fromX, restHeight(), act.fromZ);
        if (act.kind == HOPS) {
            for (int i = 0; i < act.step; i++) {
                float k = clamp01((into - ticks(HOP_GO[i])) / Math.max(1f, ticks(HOP_DOWN[i]) - ticks(HOP_GO[i])));
                if (k <= 0) continue;
                float[] was = landed(act, i - 1), now = landed(act, i);
                out.set(lerp(was[0], now[0], k), restHeight() + sin(Math.PI * k) * (5 - i), lerp(was[1], now[1], k));
            }
        } else if (act.kind == DEATH) {
            // Sinks to the floor as it shrinks away
            out.y = restHeight() * deathScale(clamp01(into / act.length));
        } else if (act.kind == FLOP) {
            float k = clamp01((into - ticks(46)) / Math.max(1f, ticks(62) - ticks(46)));
            out.y = restHeight() + sin(Math.PI * k) * 6;
        }
    }

    @Override
    protected boolean drags(Act act) {
        return act.kind == FLOP;
    }

    private float waveSpeed() {
        return Math.min(0.38f, 0.31f * stage.speed());
    }

    private float gumSpeed() {
        return Math.min(0.42f, 0.31f * stage.speed());
    }

    private float grown(int into, int from) {
        return 2.2f + (into - from) * waveSpeed();
    }

    /** The third wave of bubbles is the low one. */
    private static float low(int i) {
        return i == 2 ? 0 : 1.58f;
    }

    private static float high(int i) {
        return i == 2 ? 0.55f : 2.7f;
    }

    private float gumAngle(Act act, int wave, int k) {
        return act.yaw + k * (float) (Math.PI * 2 / WAYS) + (wave % 2) * (float) (Math.PI / WAYS);
    }

    @Override
    protected void attack(Act act, int into, List<Hit> hits) {
        switch (act.kind) {
            case HOPS -> {
                for (int i = 0; i < act.step; i++) {
                    int down = ticks(HOP_DOWN[i]);
                    if (into >= down && into <= down + 3) hits.add(new Hit.Circle(act.spots[i * 2], act.spots[i * 2 + 1], 3.1f, 0, 4));
                }
                int from = ticks(HOP_DOWN[2]) + 5;
                if (act.step == 3 && into >= from && grown(into, from) < 12) {
                    hits.add(new Hit.Ring(act.spots[4], act.spots[5], grown(into, from) + 1, 0.6f, 0, 0.55f));
                }
            }
            case GLOBS -> {
                for (int wave = 0; wave < SPIT.length; wave++) {
                    float far = 1.8f + (into - ticks(SPIT[wave])) * gumSpeed();
                    if (into < ticks(SPIT[wave]) || far > 17) continue;
                    for (int k = 0; k < WAYS; k++) {
                        float a = gumAngle(act, wave, k);
                        hits.add(new Hit.Circle(act.fromX + sin(a) * far, act.fromZ + cos(a) * far, 0.7f, 0, 1.6f));
                    }
                }
            }
            case BUBBLES -> {
                for (int i = 0; i < BLOW.length; i++) {
                    int from = ticks(BLOW[i]);
                    float r = grown(into, from);
                    if (into >= from && r < 17) hits.add(new Hit.Ring(act.fromX + i * 0.002f, act.fromZ, r, 0.6f, low(i), high(i)));
                }
            }
            default -> {
                if (into >= ticks(62) && into <= ticks(62) + 3) hits.add(new Hit.Circle(act.fromX, act.fromZ, 5.6f, 0, 4));
                int from = ticks(62) + 6;
                if (into >= from && grown(into, from) + 3.6f < 15) {
                    hits.add(new Hit.Ring(act.fromX, act.fromZ, grown(into, from) + 3.6f, 0.6f, 0, 0.55f));
                }
            }
        }
    }

    @Override
    protected Frame.Figure figure(Act act, int t, Vector3f at, float yaw) {
        return shown(at, yaw, "idle", act.start);
    }

    @Override
    protected void effects(Act act, int into, Frame f) {
        float x = act.fromX, z = act.fromZ;
        switch (act.kind) {
            case HOPS -> {
                if (act.step < 3 && into >= ticks(HOP_AIM[act.step])) {
                    int i = act.step;
                    float[] was = landed(act, i - 1);
                    Actor prey = prey(act);
                    float dx = prey.pos.x - was[0], dz = prey.pos.z - was[1], far = (float) Math.hypot(dx, dz);
                    float go = far < 0.01f ? 0 : Math.min(far, 9) / far;
                    float[] spot = inside(was[0] + dx * go, was[1] + dz * go, ARENA - 1.5f);
                    act.spots[i * 2] = spot[0];
                    act.spots[i * 2 + 1] = spot[1];
                    act.step++;
                    replan();
                    f.sound("entity.slime.squish", was[0], 1, was[1], 3f, 0.5f + i * 0.2f);
                }
                if (into == 2) f.notice("BOING! Three hops, then hop yourself", 0xFF77CC);
                for (int i = 0; i < act.step; i++) {
                    float sx = act.spots[i * 2], sz = act.spots[i * 2 + 1];
                    if (into < ticks(HOP_DOWN[i]) && into % 4 == 0) f.warn(new Hit.Circle(sx, sz, 3.1f, 0, 4), 0xFF44BB);
                    if (into == ticks(HOP_GO[i])) f.sound("entity.slime.jump", sx, 2, sz, 3f, 0.6f);
                    if (into == ticks(HOP_DOWN[i])) {
                        f.sound("block.slime_block.fall", sx, 0, sz, 4f, 0.5f);
                        f.sound("entity.generic.explode", sx, 0, sz, 1.2f, 1.4f);
                        f.particle("ITEM_SLIME", sx, 0.4f, sz, 60, 2.2f);
                        f.dust(0xFF66CC, sx, 0.5f, sz, 30, 2.4f, 1.8f);
                    }
                }
            }
            case GLOBS -> {
                if (into == 2) {
                    f.sound("entity.llama.spit", x, 3, z, 3f, 0.5f);
                    f.notice("Gumball fans: slip between them", 0x66DDFF);
                }
                for (int wave = 0; wave < SPIT.length; wave++) {
                    if (into < ticks(SPIT[wave]) && into >= ticks(SPIT[wave] - 18) && into % 5 == 0) {
                        for (int k = 0; k < WAYS; k++) {
                            float a = gumAngle(act, wave, k);
                            f.warn(new Hit.Lane(x + sin(a) * 2, z + cos(a) * 2, x + sin(a) * 9, z + cos(a) * 9, 1.4f, 0, 1.6f),
                                    wave == 1 ? 0x44CCFF : 0xFF44BB);
                        }
                    }
                    if (into == ticks(SPIT[wave])) {
                        f.sound("entity.puffer_fish.blow_up", x, 2, z, 3f, 0.6f + wave * 0.2f);
                        f.particle("ITEM_SLIME", x, 2, z, 30, 1.6f);
                    }
                }
            }
            case BUBBLES -> {
                if (into == 2) {
                    f.sound("block.bubble_column.upwards_inside", x, 3, z, 4f, 0.7f);
                    f.notice("Duck, duck... JUMP", 0xFF99EE);
                }
                for (int i = 0; i < BLOW.length; i++) {
                    int from = ticks(BLOW[i]);
                    if (into < from && into >= from - ticks(20) && into % 5 == 0) {
                        f.warn(new Hit.Ring(x, z, 4, 0.6f, low(i), high(i)), i == 2 ? 0xAA33FF : 0xFF88DD);
                    }
                    if (into == from) {
                        f.sound("entity.puffer_fish.blow_out", x, 2, z, 4f, i == 2 ? 0.5f : 1.3f);
                        f.particle("BUBBLE_POP", x, i == 2 ? 0.4f : 2, z, 40, 2f);
                    }
                }
            }
            default -> {
                if (into == 2) {
                    f.sound("entity.warden.sonic_charge", x, 2, z, 3f, 1.6f);
                    f.notice("It's sucking you in. RUN, then jump", 0xFF3377);
                }
                if (into < ticks(62) && into % 4 == 0) f.warn(new Hit.Circle(x, z, 5.6f, 0, 4), 0xFF2288);
                if (into >= ticks(8) && into <= ticks(44) && into % 6 == 0) {
                    for (Actor actor : stage.actors) {
                        float dx = x - actor.pos.x, dz = z - actor.pos.z, far = Math.max(0.5f, (float) Math.hypot(dx, dz));
                        f.push(actor.pos.x, actor.pos.z, 0.3f, dx / far * 0.11f, 0, dz / far * 0.11f);
                    }
                    for (int k = 0; k < 6; k++) {
                        float a = k * 1.047f + into * 0.1f, r = 8 - (into % 24) * 0.2f;
                        f.dust(0xFF99DD, x + sin(a) * r, 0.8f, z + cos(a) * r, 3, 0.3f, 1.4f);
                    }
                }
                if (into == ticks(46)) f.sound("entity.slime.jump", x, 2, z, 4f, 0.4f);
                if (into == ticks(62)) {
                    f.sound("block.slime_block.fall", x, 0, z, 4f, 0.4f);
                    f.sound("entity.generic.explode", x, 0, z, 2.5f, 0.6f);
                    f.particle("ITEM_SLIME", x, 0.5f, z, 120, 4f);
                    f.particle("EXPLOSION", x, 0.6f, z, 10, 3f);
                }
            }
        }
    }

    @Override
    protected void draw(int t, Frame f) {
        Act act = moving(t);
        int into = act == null ? 0 : t - act.start;
        int kind = act == null ? SPAWN : act.kind;

        Frame.State target = f.bone(mark);
        boolean aimed = false;
        if (kind == HOPS) {
            for (int i = 0; i < act.step; i++) {
                if (into >= ticks(HOP_DOWN[i])) continue;
                target.at(act.spots[i * 2], 0, act.spots[i * 2 + 1]).rotY(t * 0.05).scale(1 + 0.04f * sin(t * 0.8));
                aimed = true;
                break;
            }
        } else if (kind == FLOP && into < ticks(62)) {
            target.at(act.fromX, 0, act.fromZ).scale(1.9f, 1, 1.9f);
            aimed = true;
        }
        if (!aimed) target.hide();

        for (int i = 0; i < waves.length; i++) {
            Frame.State ring = f.bone(waves[i]);
            float r = 0, x = 0, z = 0, y = 0.25f;
            boolean on = false;
            if (kind == BUBBLES) {
                r = grown(into, ticks(BLOW[i]));
                on = into >= ticks(BLOW[i]) && r < 17;
                y = i == 2 ? 0.25f : 2.1f;
                x = act.fromX;
                z = act.fromZ;
            } else if (kind == HOPS && i == 2 && act.step == 3) {
                int from = ticks(HOP_DOWN[2]) + 5;
                r = grown(into, from) + 1;
                on = into >= from && r < 13;
                x = act.spots[4];
                z = act.spots[5];
            } else if (kind == FLOP && i == 2) {
                int from = ticks(62) + 6;
                r = grown(into, from) + 3.6f;
                on = into >= from && r < 15;
                x = act.fromX;
                z = act.fromZ;
            }
            if (on) ring.at(x, y, z).scale(r / 6, 1, r / 6).danger();
            else ring.hide();
        }
        for (int i = 0; i < gums.length; i++) {
            Frame.State gum = f.bone(gums[i]);
            int wave = i / WAYS;
            float far = kind == GLOBS ? 1.8f + (into - ticks(SPIT[wave])) * gumSpeed() : 0;
            if (kind != GLOBS || into < ticks(SPIT[wave]) || far > 17) {
                gum.hide();
                continue;
            }
            float a = gumAngle(act, wave, i % WAYS);
            gum.at(act.fromX + sin(a) * far, 0.7f + 0.15f * Math.abs(sin(into * 0.5)), act.fromZ + cos(a) * far)
                    .rotY(a).rotX(far / 0.7f).danger();
        }

        // Its crown rides along on top
        Vector3f at = new Vector3f();
        Frame.Figure shown = f.figure;
        Frame.State hat = f.bone(crown);
        if (shown != null) {
            at.set((float) shown.x(), (float) shown.y(), (float) shown.z());
            hat.at(at.x, at.y + 0.5f * shown.scale(), at.z).rotY(t * 0.03).scale(shown.scale() / modelScale());
        } else {
            hat.hide();
        }
    }
}
