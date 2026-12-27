package com.blockforge.chaoscraft.modes.fluffy.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;
import org.joml.Vector3f;

import java.util.List;

/**
 * Mega Mittens, a very large cat. She wiggles and pounces twice, hops after you batting at your
 * ankles, coughs up hairballs in a pattern, and sits down to stare until nobody dares to move.
 */
public class MittensBoss extends FluffyBoss {
    private static final int POUNCE = 0, SWATS = 1, HAIRBALLS = 2, STARE = 3;
    private static final int[] SWAT = {30, 58, 74};
    private static final int[] COUGH = {24, 48, 70};
    private static final float[][] FAN = {{-0.55f, 0, 0.55f}, {-0.29f, 0.29f}, {-0.55f, 0, 0.55f}};
    private static final float SWING = 1.4f;

    private Bone first, second, claws, ring, alarm;
    private Bone[] balls;

    @Override
    public String model() {
        return "nocsy_cat5";
    }

    @Override
    protected int moveCount() {
        return 4;
    }

    @Override
    protected int moveLength(int kind) {
        return switch (kind) {
            case POUNCE -> 122;
            case SWATS -> Math.round(Math.max(96, (swat(2) + 12) * stage.speed()));
            case HAIRBALLS -> 112;
            default -> 92;
        };
    }

    @Override
    protected float modelScale() {
        return scale(3.6f);
    }

    @Override
    protected float walkSpeed() {
        return 0.2f;
    }

    @Override
    protected void props() {
        first = bone();
        second = bone();
        for (Bone mark : new Bone[]{first, second}) {
            FluffyShapes.ring(mark, "pink_concrete", 0, 0.07f, 0, 2.8f, 28, 0.25f, 0.08f);
            FluffyShapes.paw(mark, 0.9f, "white_wool", "pink_wool");
        }
        claws = bone();
        for (int c = 0; c < 3; c++) {
            for (int k = 0; k < 6; k++) {
                float r = 2.2f + k;
                float a = (c - 1) * 0.12f - 0.05f * k;
                FluffyShapes.add(claws, "quartz_block", sin(a) * r, 0.35f + c * 0.04f, cos(a) * r, 0.14f, 0.14f, 0.9f);
            }
        }
        ring = bone();
        FluffyShapes.ring(ring, "brown_wool", 0, 0.25f, 0, 6, 36, 0.3f, 0.45f);
        alarm = bone();
        FluffyShapes.add(alarm, "red_concrete", 0, 1.3f, 0, 0.5f, 1.6f, 0.5f);
        FluffyShapes.add(alarm, "red_concrete", 0, 0, 0, 0.5f, 0.5f, 0.5f);
        balls = new Bone[8];
        for (int i = 0; i < balls.length; i++) {
            balls[i] = bone();
            FluffyShapes.yarnBall(balls[i], 0, 0.75f, i % 2 == 0 ? "brown_wool" : "orange_wool", "white_wool");
        }
    }

    @Override
    protected void aim(Act act, Actor prey) {
        if (act.kind == POUNCE) act.spots = new float[]{act.x, act.z};
        if (act.kind == SWATS) act.spots = new float[9];
        if (act.kind == HAIRBALLS) act.spots = new float[3];
    }

    /** When swipe i lands: they stay far enough apart to be jumped one by one, however fast she is. */
    private int swat(int i) {
        int at = ticks(SWAT[0]);
        for (int k = 1; k <= i; k++) at = Math.max(at + 15, ticks(SWAT[k]));
        return at;
    }

    /** When she picks where swipe i goes. */
    private int swatAim(int i) {
        return Math.max(i == 0 ? 2 : swat(i - 1) + 3, swat(i) - Math.max(12, ticks(18)));
    }

    private float speed() {
        return Math.min(0.52f, 0.36f * stage.speed());
    }

    /** Where she stands for swat i: the spot before it until it is chosen. */
    private float[] swatSpot(Act act, int i) {
        if (i < 0) return new float[]{act.fromX, act.fromZ, act.yaw};
        return new float[]{act.spots[i * 3], act.spots[i * 3 + 1], act.spots[i * 3 + 2]};
    }

    @Override
    protected void place(Act act, float into, Vector3f out) {
        out.set(act.fromX, 0, act.fromZ);
        if (act.kind == POUNCE) {
            float k = clamp01((into - ticks(43)) / (float) Math.max(1, ticks(57) - ticks(43)));
            out.set(lerp(act.fromX, act.x, k), sin(Math.PI * k) * 4, lerp(act.fromZ, act.z, k));
            float j = clamp01((into - ticks(84)) / (float) Math.max(1, ticks(98) - ticks(84)));
            if (j > 0 && act.step > 0) {
                out.set(lerp(act.x, act.spots[0], j), sin(Math.PI * j) * 4, lerp(act.z, act.spots[1], j));
            }
        } else if (act.kind == SWATS) {
            for (int i = 0; i < act.step; i++) {
                float k = clamp01((into - swatAim(i)) / 8f);
                float[] was = swatSpot(act, i - 1), now = swatSpot(act, i);
                if (k > 0) out.set(lerp(was[0], now[0], k), sin(Math.PI * k) * 1.2f, lerp(was[1], now[1], k));
            }
        }
    }

    private float swiped(Act act, int i, int into) {
        float yaw = act.spots[i * 3 + 2], side = i == 1 ? -1 : 1;
        return yaw + side * (-SWING + 2 * SWING * clamp01((into - swat(i)) / 4f));
    }

    private int landing() {
        return ticks(98);
    }

    private float wake(int into) {
        return 2.2f + (into - landing() - 4) * Math.min(0.36f, 0.3f * stage.speed());
    }

    @Override
    protected void attack(Act act, int into, List<Hit> hits) {
        switch (act.kind) {
            case POUNCE -> {
                if (into >= ticks(57) && into <= ticks(57) + 3) hits.add(new Hit.Circle(act.x, act.z, 2.9f, 0, 4));
                if (act.step == 0) return;
                if (into >= landing() && into <= landing() + 3) hits.add(new Hit.Circle(act.spots[0], act.spots[1], 2.9f, 0, 4));
                if (into >= landing() + 4 && wake(into) < 9) {
                    hits.add(new Hit.Ring(act.spots[0], act.spots[1], wake(into), 0.6f, 0, 0.55f));
                }
            }
            case SWATS -> {
                for (int i = 0; i < act.step; i++) {
                    if (into <= swat(i) || into > swat(i) + 4) continue;
                    float a = swiped(act, i, into - 1), b = swiped(act, i, into);
                    hits.add(new Hit.Sector(act.spots[i * 3], act.spots[i * 3 + 1], 0.6f, 7.8f,
                            Math.min(a, b), Math.max(a, b), 0, 0.7f));
                }
            }
            case HAIRBALLS -> {
                for (int wave = 0; wave < act.step; wave++) {
                    for (float side : FAN[wave]) {
                        float far = 2.2f + (into - ticks(COUGH[wave])) * speed();
                        if (into < ticks(COUGH[wave]) || far > 15) continue;
                        float a = act.spots[wave] + side;
                        hits.add(new Hit.Circle(act.fromX + sin(a) * far, act.fromZ + cos(a) * far, 0.75f, 0, 1.6f));
                    }
                }
            }
            default -> {
                if (into >= ticks(38) && into <= ticks(72)) hits.add(new Hit.Motion(0, 0, 16));
            }
        }
    }

    @Override
    protected Frame.Figure figure(Act act, int t, Vector3f at, float yaw) {
        int into = t - act.start;
        switch (act.kind) {
            case POUNCE -> {
                if (into < ticks(60) || act.step == 0) return shown(at, yaw, "prepare_attack", act.start);
                float to = (float) Math.atan2(act.spots[0] - act.x, act.spots[1] - act.z);
                return shown(at, to, "prepare_attack", act.start + ticks(60));
            }
            case SWATS -> {
                for (int i = act.step - 1; i >= 0; i--) {
                    float to = act.spots[i * 3 + 2];
                    if (into >= swat(i) - ticks(9)) return shown(at, to, "attack", act.start + swat(i) - ticks(9));
                    if (into >= swatAim(i)) return shown(at, to, "walk", act.start + swatAim(i));
                }
                return shown(at, yaw, "idle", act.start);
            }
            case HAIRBALLS -> {
                float to = act.step == 0 ? yaw : act.spots[act.step - 1];
                return into < ticks(44) ? shown(at, to, "stretch", act.start) : shown(at, to, "idle", act.start + ticks(44));
            }
            default -> {
                if (into < ticks(12)) return shown(at, yaw, "idle", act.start);
                if (into < ticks(19)) return shown(at, yaw, "sit_start", act.start + ticks(12));
                if (into < ticks(76)) return shown(at, yaw, "sit_loop", act.start + ticks(19));
                return shown(at, yaw, "sit_end", act.start + ticks(76));
            }
        }
    }

    /** Keeps choosing where the next part goes, from where its prey is then. */
    private void follow(Act act, int into, Frame f) {
        Actor prey = prey(act);
        if (act.kind == POUNCE && act.step == 0 && into >= ticks(62)) {
            float[] spot = inside(prey.pos.x, prey.pos.z, ARENA - 1);
            act.spots[0] = spot[0];
            act.spots[1] = spot[1];
            act.step = 1;
            replan();
            f.sound("entity.cat.ambient", act.x, 1, act.z, 3f, 1.4f);
        } else if (act.kind == SWATS && act.step < 3 && into >= swatAim(act.step)) {
            int i = act.step;
            float[] was = swatSpot(act, i - 1);
            float dx = prey.pos.x - was[0], dz = prey.pos.z - was[1], far = (float) Math.hypot(dx, dz);
            float to = far < 0.2f ? was[2] : (float) Math.atan2(dx, dz);
            float hop = Math.max(0, Math.min(5, far - 3.5f));
            float[] spot = inside(was[0] + sin(to) * hop, was[1] + cos(to) * hop, ARENA - 2);
            act.spots[i * 3] = spot[0];
            act.spots[i * 3 + 1] = spot[1];
            act.spots[i * 3 + 2] = to;
            act.step++;
            replan();
            f.sound("entity.cat.hiss", spot[0], 1, spot[1], 2.5f, 0.9f);
        } else if (act.kind == HAIRBALLS && act.step < 3 && into >= ticks(COUGH[act.step]) - ticks(12)) {
            act.spots[act.step] = (float) Math.atan2(prey.pos.x - act.fromX, prey.pos.z - act.fromZ);
            act.step++;
            replan();
        }
    }

    @Override
    protected void effects(Act act, int into, Frame f) {
        follow(act, into, f);
        float x = act.fromX, z = act.fromZ;
        switch (act.kind) {
            case POUNCE -> {
                if (into == 2) {
                    f.sound("entity.cat.purr", x, 1, z, 4f, 0.6f);
                    f.notice("She's wiggling... POUNCE!", 0xFF88CC);
                }
                if (into < ticks(57) && into % 5 == 0) f.warn(new Hit.Circle(act.x, act.z, 2.9f, 0, 4), 0xFF66BB);
                if (act.step > 0 && into < landing() && into % 5 == 0) {
                    f.warn(new Hit.Circle(act.spots[0], act.spots[1], 2.9f, 0, 4), 0xFF66BB);
                }
                if (into == ticks(43) || into == ticks(84)) f.sound("entity.goat.long_jump", x, 1, z, 3f, 1.3f);
                if (into == ticks(57) || act.step > 0 && into == landing()) {
                    float lx = into == ticks(57) ? act.x : act.spots[0], lz = into == ticks(57) ? act.z : act.spots[1];
                    f.sound("entity.generic.explode", lx, 0, lz, 1.5f, 1.2f);
                    f.sound("entity.cat.ambient", lx, 1, lz, 3f, 0.6f);
                    f.particle("CLOUD", lx, 0.3f, lz, 30, 1.6f);
                    FluffyShapes.confetti(f, lx, 0.5f, lz, 1.6f, 6);
                }
            }
            case SWATS -> {
                if (into == 2) f.notice("Paw swipes: hop each one", 0xFFCC66);
                for (int i = 0; i < act.step; i++) {
                    float sx = act.spots[i * 3], sz = act.spots[i * 3 + 1], yaw = act.spots[i * 3 + 2];
                    if (into < swat(i) && into % 5 == 0) {
                        f.warn(new Hit.Sector(sx, sz, 0.6f, 7.8f, yaw - SWING, yaw + SWING, 0, 0.7f), 0xFFAA33);
                    }
                    if (into == swat(i)) {
                        f.sound("entity.player.attack.sweep", sx, 0.5f, sz, 3f, 0.7f);
                        for (float a = -SWING; a <= SWING; a += 0.35f) {
                            f.particle("SWEEP_ATTACK", sx + sin(yaw + a) * 4, 0.4f, sz + cos(yaw + a) * 4, 1, 0.1f);
                        }
                    }
                }
            }
            case HAIRBALLS -> {
                if (into == 2) {
                    f.sound("entity.cat.hiss", x, 1, z, 3f, 0.6f);
                    f.notice("Hairballs: read the gaps", 0xCC8844);
                }
                for (int wave = 0; wave < act.step; wave++) {
                    if (into == ticks(COUGH[wave])) f.sound("entity.llama.spit", x, 1.5f, z, 3f, 0.6f);
                    if (into >= ticks(COUGH[wave]) || into % 5 != 0) continue;
                    for (float side : FAN[wave]) {
                        float a = act.spots[wave] + side;
                        f.warn(new Hit.Lane(x + sin(a) * 2.2f, z + cos(a) * 2.2f, x + sin(a) * 10, z + cos(a) * 10, 1.5f, 0, 1.6f),
                                0xAA6633);
                    }
                }
            }
            default -> {
                if (into == 2) {
                    f.sound("entity.cat.purr", x, 2, z, 4f, 0.5f);
                    f.notice("She sits down to judge you...", 0xFFDD44);
                }
                if (into == ticks(24)) f.sound("block.note_block.bell", x, 3, z, 3f, 0.8f);
                if (into == ticks(38)) {
                    f.sound("block.bell.use", x, 3, z, 3f, 1.6f);
                    f.notice("FREEZE!", 0xFF2222);
                }
                if (into >= ticks(38) && into <= ticks(72) && into % 4 == 0) {
                    for (Actor actor : stage.actors) f.particle("ENCHANT", actor.pos.x, 2.3f, actor.pos.z, 6, 0.3f);
                }
                if (into == ticks(73)) f.sound("entity.cat.ambient", x, 2, z, 3f, 1f);
            }
        }
    }

    @Override
    protected void draw(int t, Frame f) {
        Act act = moving(t);
        int into = act == null ? 0 : t - act.start;
        int kind = act == null ? SPAWN : act.kind;

        Frame.State one = f.bone(first), two = f.bone(second);
        if (kind == POUNCE && into < ticks(57)) one.at(act.x, 0, act.z).scale(0.5f + 0.5f * smooth(into / 20f));
        else one.hide();
        if (kind == POUNCE && act.step > 0 && into < landing()) two.at(act.spots[0], 0, act.spots[1]).rotY(into * 0.02);
        else two.hide();

        Frame.State swipe = f.bone(claws);
        boolean swiping = false;
        if (kind == SWATS) {
            for (int i = 0; i < act.step; i++) {
                if (into < swat(i) - 6 || into > swat(i) + 4) continue;
                swipe.at(act.spots[i * 3], 0, act.spots[i * 3 + 1]).rotY(swiped(act, i, into)).danger();
                swiping = true;
            }
        }
        if (!swiping) swipe.hide();

        Frame.State wave = f.bone(ring);
        if (kind == POUNCE && act.step > 0 && into >= landing() + 4 && wake(into) < 9) {
            float r = wake(into);
            wave.at(act.spots[0], 0, act.spots[1]).scale(r / 6, 1, r / 6).danger();
        } else {
            wave.hide();
        }

        Frame.State mark = f.bone(alarm);
        if (kind == STARE && into >= ticks(20) && into <= ticks(72)) {
            boolean on = into >= ticks(38);
            mark.at(act.fromX, 5 + (on ? 0.2f * sin(t * 1.3) : 0), act.fromZ).rotY(t * 0.1).scale(on ? 1.3f : 0.8f);
            if (on) mark.danger();
        } else {
            mark.hide();
        }

        int n = 0;
        if (kind == HAIRBALLS) {
            for (int k = 0; k < act.step; k++) {
                for (float side : FAN[k]) {
                    float far = 2.2f + (into - ticks(COUGH[k])) * speed();
                    Frame.State ball = f.bone(balls[n++]);
                    if (into < ticks(COUGH[k]) || far > 15) {
                        ball.hide();
                        continue;
                    }
                    float a = act.spots[k] + side;
                    ball.at(act.fromX + sin(a) * far, 0.75f, act.fromZ + cos(a) * far).rotY(a).rotX(far / 0.75).danger();
                }
            }
        }
        while (n < balls.length) f.bone(balls[n++]).hide();
    }
}
