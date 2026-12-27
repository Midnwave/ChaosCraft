package com.blockforge.chaoscraft.modes.fluffy.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;
import org.joml.Vector3f;

import java.util.List;

/**
 * The Fuzz Moth. It drags a trail of sleepy dust after you, spins its wings in blades at your head
 * and your ankles, flares a lamp you must not look at and then dares you to take your eyes off it.
 */
public class MothBoss extends FluffyBoss {
    private static final int DUST = 0, BLADES = 1, FLASH = 2, HUNT = 3;
    private static final int PUFF = 4, PUFFS = 34;
    private static final float LAMP_Z = 8, HIGH = 1.55f, LOW = 0.5f;
    private static final int[] GLARE = {44, 82};
    private static final int[] BITE = {34, 58, 80, 100};

    private Bone lamp, glow, high, low;
    private Bone[] puffs;

    @Override
    public String model() {
        return "cinder_moth";
    }

    @Override
    protected int moveCount() {
        return 4;
    }

    @Override
    protected int moveLength(int kind) {
        return switch (kind) {
            case DUST -> 172;
            case BLADES -> 150;
            case FLASH -> 110;
            default -> 118;
        };
    }

    @Override
    protected float modelScale() {
        return scale(2.5f);
    }

    @Override
    protected float restHeight() {
        return 1.1f;
    }

    @Override
    protected int deathLength() {
        return 44;
    }

    @Override
    protected float walkSpeed() {
        return 0.2f;
    }

    @Override
    protected void props() {
        lamp = bone();
        FluffyShapes.add(lamp, "dark_oak_log", 0, 0.15f, 0, 2, 0.3f, 2);
        FluffyShapes.add(lamp, "stripped_oak_log", 0, 2.6f, 0, 0.4f, 5, 0.4f);
        for (int k = 0; k < 4; k++) {
            float r = 1.7f - k * 0.3f;
            FluffyShapes.ring(lamp, k % 2 == 0 ? "orange_wool" : "yellow_wool", 0, 5 + k * 0.45f, 0, r, 14, 0.2f, 0.45f);
        }
        glow = bone();
        FluffyShapes.ball(glow, "shroomlight", 0, 0, 0, 0.8f);
        high = bone();
        low = bone();
        for (int k = 0; k < 9; k++) {
            float r = 1.6f + k * 1.2f;
            high.add(FluffyShapes.box("brown_stained_glass", 0, 0, r, 0.25f + r * 0.2f, 0.12f, 1.1f));
            FluffyShapes.add(high, "orange_concrete", 0, 0.08f, r, 0.14f, 0.14f, 1.1f);
            low.add(FluffyShapes.box("purple_stained_glass", 0, 0, r, 0.2f + r * 0.12f, 0.12f, 1.1f));
            FluffyShapes.add(low, "magenta_concrete", 0, 0.08f, r, 0.14f, 0.14f, 1.1f);
        }
        puffs = new Bone[PUFFS];
        for (int i = 0; i < puffs.length; i++) {
            puffs[i] = bone();
            String dust = i % 2 == 0 ? "yellow_stained_glass" : "light_gray_stained_glass";
            FluffyShapes.add(puffs[i], dust, 0, 0.25f, 0, 1.6f, 0.4f, 1.6f);
            FluffyShapes.add(puffs[i], dust, 0.4f, 0.65f, -0.3f, 0.8f, 0.45f, 0.8f);
        }
    }

    @Override
    protected void aim(Act act, Actor prey) {
        if (act.kind == DUST) act.spots = new float[PUFFS * 2];
        if (act.kind == HUNT) act.spots = new float[]{(float) Math.atan2(act.fromX, act.fromZ)};
    }

    /** When puff i is dropped. */
    private int dropped(int i) {
        return ticks(14 + i * PUFF);
    }

    private float huntAngle(Act act, int into) {
        // Flits round, hanging still before each bite so it can be found again
        float at = act.spots[0], was = 0;
        for (int i = 0; i < BITE.length; i++) {
            float k = clamp01((into * stage.speed() - was) / (BITE[i] - 14 - was));
            at += smooth(k) * (i % 2 == 0 ? 2.6f : -2.2f);
            was = BITE[i] + 4;
        }
        return at;
    }

    @Override
    protected void place(Act act, float into, Vector3f out) {
        out.set(act.fromX, restHeight(), act.fromZ);
        switch (act.kind) {
            case DUST -> {
                int i = act.step - 1;
                if (i < 0) return;
                float k = clamp01((into - dropped(i)) / Math.max(1f, ticks(PUFF)));
                float wasX = i == 0 ? act.fromX : act.spots[i * 2 - 2], wasZ = i == 0 ? act.fromZ : act.spots[i * 2 - 1];
                float land = clamp01((into - ticks(160)) / 10f);
                out.set(lerp(wasX, act.spots[i * 2], k), lerp(3, restHeight(), land), lerp(wasZ, act.spots[i * 2 + 1], k));
            }
            case BLADES -> out.y = restHeight() + 0.6f * clamp01(into / 10f) + 0.15f * sin(into * 0.3);
            case FLASH -> {
                float k = smooth(into / ticks(20));
                out.set(lerp(act.fromX, 0, k), lerp(restHeight(), 4.4f, k), lerp(act.fromZ, LAMP_Z - 1.4f, k));
                // Then off to the far side for the second flare
                float j = smooth((into - ticks(58)) / Math.max(1f, ticks(16)));
                if (j > 0) out.set(lerp(0, 0, j), lerp(4.4f, 3, j), lerp(LAMP_Z - 1.4f, -LAMP_Z, j));
            }
            case HUNT -> {
                float a = huntAngle(act, (int) into), k = smooth(into / ticks(14));
                out.set(lerp(act.fromX, sin(a) * 7, k), lerp(restHeight(), 1.8f, k), lerp(act.fromZ, cos(a) * 7, k));
            }
            default -> { }
        }
    }

    private float turning(int into) {
        // Round one way, a breath, then faster back the other
        float n = into * stage.speed();
        if (n < 30) return 0;
        float first = (Math.min(n, 90) - 30) * 0.095f;
        return n < 98 ? first : first - (n - 98) * 0.12f;
    }

    private boolean bladesOut(int into) {
        float n = into * stage.speed();
        return n >= 30 && n <= 90 || n >= 98 && n <= 144;
    }

    private void blade(List<Hit> hits, Act act, int into, float offset, float half, float y1, float y2) {
        float a = act.yaw + offset + turning(into - 1), b = act.yaw + offset + turning(into);
        hits.add(new Hit.Sector(act.fromX, act.fromZ, 0.6f, 14, Math.min(a, b) - half, Math.max(a, b) + half, y1, y2));
    }

    @Override
    protected void attack(Act act, int into, List<Hit> hits) {
        switch (act.kind) {
            case DUST -> {
                for (int i = 0; i < act.step; i++) {
                    int age = into - dropped(i);
                    if (age >= ticks(14) && age <= ticks(40)) {
                        hits.add(new Hit.Circle(act.spots[i * 2], act.spots[i * 2 + 1], 1.15f, 0, 1.2f));
                    }
                }
            }
            case BLADES -> {
                if (!bladesOut(into)) return;
                blade(hits, act, into, (float) Math.PI / 2, 0.22f, HIGH, 3);
                blade(hits, act, into, -(float) Math.PI / 2, 0.14f, 0, LOW);
            }
            case FLASH -> {
                if (into >= ticks(GLARE[0]) && into <= ticks(GLARE[0]) + 6) hits.add(new Hit.Stare(0, LAMP_Z, 0, 0, 16));
                if (into >= ticks(GLARE[1]) && into <= ticks(GLARE[1]) + 6) hits.add(new Hit.Stare(0, -LAMP_Z, 0, 0, 16));
            }
            default -> {
                for (int i = 0; i < BITE.length; i++) {
                    int at = ticks(BITE[i]);
                    if (into < at || into > at + 4) continue;
                    float a = huntAngle(act, at);
                    hits.add(new Hit.Unseen(sin(a) * 7, cos(a) * 7, 0, 0, 16));
                }
            }
        }
    }

    @Override
    protected Frame.Figure figure(Act act, int t, Vector3f at, float yaw) {
        int into = t - act.start;
        switch (act.kind) {
            case DUST -> {
                int i = act.step - 1;
                if (i >= 0) {
                    float wasX = i == 0 ? act.fromX : act.spots[i * 2 - 2], wasZ = i == 0 ? act.fromZ : act.spots[i * 2 - 1];
                    yaw = (float) Math.atan2(act.spots[i * 2] - wasX, act.spots[i * 2 + 1] - wasZ);
                }
                return shown(at, yaw, "walk", act.start);
            }
            case BLADES -> {
                return shown(at, yaw + turning(into), "walk", act.start);
            }
            case FLASH -> {
                int glare = into < ticks(GLARE[1]) - ticks(20) ? GLARE[0] : GLARE[1];
                float to = into < ticks(58) ? 0 : (float) Math.atan2(-at.x, -at.z);
                int from = ticks(glare) - ticks(20);
                return into >= from ? shown(at, to, "flutter", act.start + from) : shown(at, to, "walk", act.start);
            }
            default -> {
                // Always faces the one it is hunting
                Actor prey = prey(act);
                return shown(at, (float) Math.atan2(prey.pos.x - at.x, prey.pos.z - at.z), "walk", act.start);
            }
        }
    }

    @Override
    protected void effects(Act act, int into, Frame f) {
        float x = act.fromX, z = act.fromZ;
        switch (act.kind) {
            case DUST -> {
                // The trail creeps after its prey, a step slower than they can walk
                if (act.step < PUFFS && into >= dropped(act.step)) {
                    int i = act.step;
                    float wasX = i == 0 ? x : act.spots[i * 2 - 2], wasZ = i == 0 ? z : act.spots[i * 2 - 1];
                    Actor prey = prey(act);
                    float dx = prey.pos.x - wasX, dz = prey.pos.z - wasZ, far = (float) Math.hypot(dx, dz);
                    float go = Math.min(far, 0.185f * PUFF);
                    float k = far < 0.01f ? 0 : go / far;
                    float[] spot = inside(wasX + dx * k, wasZ + dz * k, ARENA - 1);
                    act.spots[i * 2] = spot[0];
                    act.spots[i * 2 + 1] = spot[1];
                    act.step++;
                    replan();
                    if (i % 4 == 0) f.sound("block.powder_snow.step", spot[0], 2, spot[1], 3f, 0.6f);
                }
                if (into == 2) {
                    f.sound("entity.phantom.ambient", x, 3, z, 3f, 1.6f);
                    f.notice("Sleepy dust follows you: don't cross your trail", 0xFFEE99);
                }
                for (int i = 0; i < act.step; i++) {
                    int age = into - dropped(i);
                    float px = act.spots[i * 2], pz = act.spots[i * 2 + 1];
                    if (age < ticks(14) && age % 4 == 0) f.particle("END_ROD", px, 2.5f - age * 0.15f, pz, 3, 0.4f);
                    if (age == ticks(14)) f.particle("WHITE_ASH", px, 0.6f, pz, 14, 0.9f);
                }
            }
            case BLADES -> {
                if (into == 2) {
                    f.sound("entity.phantom.flap", x, 3, z, 4f, 0.7f);
                    f.notice("Orange: DUCK. Purple: JUMP", 0xFFAA44);
                }
                if (into < ticks(30) && into % 5 == 0) {
                    float east = act.yaw + (float) Math.PI / 2, west = act.yaw - (float) Math.PI / 2;
                    f.warn(new Hit.Sector(x, z, 0.6f, 14, east - 0.22f, east + 0.22f, HIGH, 3), 0xFF9933);
                    f.warn(new Hit.Sector(x, z, 0.6f, 14, west - 0.14f, west + 0.14f, 0, LOW), 0xCC55FF);
                }
                if (bladesOut(into) && into % 8 == 0) f.sound("entity.ender_dragon.flap", x, 2, z, 1.5f, 1.6f);
                if (into == ticks(91)) {
                    f.sound("entity.phantom.bite", x, 3, z, 4f, 1.4f);
                    f.notice("...and BACK!", 0xFF4444);
                }
            }
            case FLASH -> {
                if (into == 2) {
                    f.sound("entity.allay.ambient_with_item", x, 3, z, 3f, 0.7f);
                    f.notice("It's after the lamp... don't look when it flares", 0xFFFF88);
                }
                for (int i = 0; i < 2; i++) {
                    float at = i == 0 ? LAMP_Z : -LAMP_Z;
                    float y = i == 0 ? 4.6f : 3.6f;
                    int flare = ticks(GLARE[i]);
                    if (into >= flare - ticks(22) && into < flare && into % 4 == 0) {
                        f.particle("END_ROD", 0, y, at, 8, 1.4f - (into - (flare - ticks(22))) * 0.05f);
                        f.sound("block.note_block.chime", 0, y, at, 3f, 0.6f + (into - (flare - ticks(22))) * 0.06f);
                    }
                    if (into == flare) {
                        f.sound("block.respawn_anchor.charge", 0, y, at, 4f, 1.6f);
                        f.particle("FLASH", 0, y, at, 1, 0);
                        f.particle("END_ROD", 0, y, at, 80, 3f);
                    }
                }
                if (into == ticks(GLARE[1]) - ticks(22)) f.notice("Now the MOTH is glowing!", 0xFFFF88);
            }
            default -> {
                if (into == 2) {
                    f.sound("entity.phantom.ambient", x, 3, z, 4f, 0.8f);
                    f.notice("Keep your eyes on it!", 0xFF5555);
                }
                for (int i = 0; i < BITE.length; i++) {
                    float a = huntAngle(act, ticks(BITE[i]));
                    float bx = sin(a) * 7, bz = cos(a) * 7;
                    if (into >= ticks(BITE[i] - 12) && into < ticks(BITE[i]) && into % 3 == 0) {
                        f.particle("ANGRY_VILLAGER", bx, 3.4f, bz, 3, 0.7f);
                        f.sound("block.note_block.hat", bx, 2, bz, 3f, 1.2f);
                    }
                    if (into == ticks(BITE[i])) {
                        f.sound("entity.phantom.bite", bx, 2, bz, 4f, 0.7f);
                        f.particle("CRIT", bx, 2.4f, bz, 25, 1.2f);
                    }
                }
            }
        }
    }

    @Override
    protected void draw(int t, Frame f) {
        Act act = moving(t);
        int into = act == null ? 0 : t - act.start;
        int kind = act == null ? SPAWN : act.kind;

        // The lamp at one side; its glow leaves with the moth for the second flare
        f.bone(lamp).at(0, -6 * (1 - smooth(t / 30f)), LAMP_Z + 0.4f);
        boolean flaring = kind == FLASH && into >= ticks(GLARE[0]) - ticks(22) && into <= ticks(GLARE[0]) + 6;
        Frame.State bulb = f.bone(glow).at(0, 5.2f - 6 * (1 - smooth(t / 30f)), LAMP_Z + 0.4f);
        if (flaring) bulb.scale(1 + 0.8f * clamp01((into - ticks(22)) / 22f)).danger();
        if (kind == FLASH && into >= ticks(GLARE[1]) - ticks(22) && into <= ticks(GLARE[1]) + 6) {
            bulb.at(0, 5, -LAMP_Z).scale(1.6f).danger();
        }

        Frame.State up = f.bone(high), down = f.bone(low);
        if (kind == BLADES && into < ticks(146)) {
            float turn = act.yaw + turning(into);
            up.at(act.fromX, 2.1f, act.fromZ).rotY(turn + (float) Math.PI / 2);
            down.at(act.fromX, 0.2f, act.fromZ).rotY(turn - (float) Math.PI / 2);
            if (bladesOut(into)) {
                up.danger();
                down.danger();
            }
        } else {
            up.hide();
            down.hide();
        }
        for (int i = 0; i < puffs.length; i++) {
            Frame.State puff = f.bone(puffs[i]);
            int age = kind == DUST && i < act.step ? into - dropped(i) : -1;
            if (age < 0 || age > ticks(40)) {
                puff.hide();
                continue;
            }
            float fall = clamp01(age / (float) ticks(14));
            puff.at(act.spots[i * 2], 2.6f * (1 - fall), act.spots[i * 2 + 1]).rotY(i * 0.7).scale(0.35f + 0.85f * fall);
            if (age >= ticks(14)) puff.danger();
        }
    }
}
