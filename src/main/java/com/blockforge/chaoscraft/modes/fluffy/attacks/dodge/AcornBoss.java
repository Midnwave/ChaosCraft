package com.blockforge.chaoscraft.modes.fluffy.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Baron Von Acorn. A squirrel with a hoard: it pelts you ever faster, sweeps the lawn with its tail,
 * buries exploding nuts that go off in the order it hid them, and punts a giant acorn off the walls.
 */
public class AcornBoss extends FluffyBoss {
    private static final int BARRAGE = 0, TAIL = 1, CACHE = 2, PINBALL = 3;
    private static final int[] THROW = {14, 25, 35, 44, 52, 59, 66, 73};
    private static final int FLIGHT = 14, NUTS = 7, LEGS = 4;
    private static final int[] BOOM = {84, 97, 110, 121, 132, 142, 152};
    private static final int[] KICK_AIM = {6, 40}, KICK = {34, 58};
    private static final float BLAST = 4.6f, COURT = 10.4f;

    private Bone tail, path;
    private Bone[] shots, marks, nuts, pips, giants;

    @Override
    public String model() {
        return "nm_squirrel_red";
    }

    @Override
    protected int moveCount() {
        return 4;
    }

    @Override
    protected int moveLength(int kind) {
        return switch (kind) {
            case BARRAGE -> 104;
            case TAIL -> 164;
            case CACHE -> 166;
            default -> 150;
        };
    }

    @Override
    protected float modelScale() {
        return scale(4.5f);
    }

    @Override
    protected int deathLength() {
        return 40;
    }

    @Override
    protected float walkSpeed() {
        return 0.22f;
    }

    private static void acorn(Bone bone, float r) {
        FluffyShapes.ball(bone, "stripped_oak_wood", 0, 0, 0, r);
        FluffyShapes.disc(bone, "brown_terracotta", 0, r * 0.75f, 0, r * 0.95f, r * 0.5f);
        FluffyShapes.add(bone, "dark_oak_log", 0, r * 1.25f, 0, r * 0.25f, r * 0.5f, r * 0.25f);
    }

    @Override
    protected void props() {
        shots = new Bone[THROW.length];
        marks = new Bone[THROW.length];
        for (int i = 0; i < THROW.length; i++) {
            shots[i] = bone();
            acorn(shots[i], 0.55f);
            marks[i] = bone();
            FluffyShapes.ring(marks[i], "brown_concrete", 0, 0.07f, 0, 1.45f, 14, 0.2f, 0.08f);
        }
        tail = bone();
        for (int k = 0; k < 7; k++) {
            float r = 1.8f + k * 1.55f, size = 0.45f + 0.05f * Math.min(k, 4);
            FluffyShapes.ball(tail, k % 2 == 0 ? "orange_wool" : "brown_wool", 0, 0, r, size);
        }
        nuts = new Bone[NUTS];
        pips = new Bone[NUTS];
        for (int i = 0; i < NUTS; i++) {
            nuts[i] = bone();
            FluffyShapes.disc(nuts[i], "coarse_dirt", 0, 0.06f, 0, 1.2f, 0.12f);
            acorn(pips[i] = bone(), 0.28f);
        }
        path = bone();
        FluffyShapes.ring(path, "red_concrete", 0, 0.08f, 0, BLAST - 0.1f, 36, 0.3f, 0.08f);
        giants = new Bone[2];
        for (int i = 0; i < giants.length; i++) {
            giants[i] = bone();
            acorn(giants[i], 1.25f);
        }
    }

    @Override
    protected void aim(Act act, Actor prey) {
        if (act.kind == BARRAGE) act.spots = new float[THROW.length * 2];
        if (act.kind == PINBALL) act.spots = new float[2 * (LEGS + 1) * 2];
        if (act.kind == CACHE) {
            // One in the middle and six round it, hidden in a random order
            List<float[]> holes = new ArrayList<>();
            holes.add(new float[]{0, 0});
            double turn = stage.random.nextDouble() * Math.PI;
            for (int i = 0; i < NUTS - 1; i++) {
                double a = turn + i * Math.PI * 2 / (NUTS - 1);
                holes.add(new float[]{sin(a) * 6.4f, cos(a) * 6.4f});
            }
            Collections.shuffle(holes, stage.random);
            act.spots = new float[NUTS * 2];
            for (int i = 0; i < NUTS; i++) {
                act.spots[i * 2] = holes.get(i)[0];
                act.spots[i * 2 + 1] = holes.get(i)[1];
            }
        }
    }

    private float sweep(int into) {
        // One lap, a hop back, then a quicker lap the other way
        float n = into * stage.speed();
        float first = (Math.max(30, Math.min(n, 96)) - 30) * 0.095f;
        return n < 112 ? first : first - (n - 112) * 0.12f;
    }

    private boolean sweeping(int into) {
        float n = into * stage.speed();
        return n >= 30 && n <= 96 || n >= 112 && n <= 154;
    }

    private float kickSpeed() {
        return Math.min(0.58f, 0.44f * stage.speed());
    }

    /** Where kicked acorn k is after travelling so far along its bounces, or null when it is done. */
    private float[] rolled(Act act, int k, float gone) {
        int base = k * (LEGS + 1) * 2;
        for (int leg = 0; leg < LEGS; leg++) {
            float x1 = act.spots[base + leg * 2], z1 = act.spots[base + leg * 2 + 1];
            float x2 = act.spots[base + leg * 2 + 2], z2 = act.spots[base + leg * 2 + 3];
            float length = (float) Math.hypot(x2 - x1, z2 - z1);
            if (gone <= length) {
                float s = length < 0.01f ? 0 : gone / length;
                return new float[]{lerp(x1, x2, s), lerp(z1, z2, s)};
            }
            gone -= length;
        }
        return null;
    }

    /** Works out the whole zigzag of a kick: it bounces off the edge like a marble. */
    private void kick(Act act, int k, float towardX, float towardZ) {
        int base = k * (LEGS + 1) * 2;
        float x = act.fromX, z = act.fromZ;
        float dx = towardX - x, dz = towardZ - z, far = (float) Math.hypot(dx, dz);
        if (far < 0.3f) {
            dx = sin(act.yaw);
            dz = cos(act.yaw);
        } else {
            dx /= far;
            dz /= far;
        }
        act.spots[base] = x;
        act.spots[base + 1] = z;
        for (int leg = 0; leg < LEGS; leg++) {
            float along = x * dx + z * dz;
            float reach = -along + (float) Math.sqrt(Math.max(0, along * along - (x * x + z * z - COURT * COURT)));
            x += dx * reach;
            z += dz * reach;
            act.spots[base + leg * 2 + 2] = x;
            act.spots[base + leg * 2 + 3] = z;
            // Bounce, with a little spin so it does not just run back and forth
            float nx = x / COURT, nz = z / COURT, into = dx * nx + dz * nz;
            float rx = dx - 2 * into * nx, rz = dz - 2 * into * nz;
            float spin = k == 0 ? 0.32f : -0.32f;
            dx = rx * cos(spin) + rz * sin(spin);
            dz = rz * cos(spin) - rx * sin(spin);
        }
    }

    @Override
    protected void attack(Act act, int into, List<Hit> hits) {
        switch (act.kind) {
            case BARRAGE -> {
                for (int i = 0; i < act.step; i++) {
                    int at = ticks(THROW[i] + FLIGHT);
                    if (into >= at && into <= at + 2) hits.add(new Hit.Circle(act.spots[i * 2], act.spots[i * 2 + 1], 1.5f, 0, 3));
                }
            }
            case TAIL -> {
                if (!sweeping(into)) return;
                float a = act.yaw + sweep(into - 1), b = act.yaw + sweep(into);
                hits.add(new Hit.Sector(act.fromX, act.fromZ, 0.8f, 22, Math.min(a, b) - 0.17f, Math.max(a, b) + 0.17f, 0, 0.55f));
            }
            case CACHE -> {
                for (int i = 0; i < NUTS; i++) {
                    int at = ticks(BOOM[i]);
                    if (into >= at && into <= at + 2) hits.add(new Hit.Circle(act.spots[i * 2], act.spots[i * 2 + 1], BLAST, 0, 4));
                }
            }
            default -> {
                for (int k = 0; k < act.step; k++) {
                    float gone = (into - ticks(KICK[k])) * kickSpeed();
                    if (gone < 0) continue;
                    float[] at = rolled(act, k, gone);
                    if (at != null) hits.add(new Hit.Circle(at[0], at[1], 1.3f, 0, 2.6f));
                }
            }
        }
    }

    @Override
    protected Frame.Figure figure(Act act, int t, Vector3f at, float yaw) {
        int into = t - act.start;
        switch (act.kind) {
            case BARRAGE -> {
                for (int i = THROW.length - 1; i >= 0; i--) {
                    if (into < ticks(THROW[i] - 5)) continue;
                    float to = i < act.step
                            ? (float) Math.atan2(act.spots[i * 2] - at.x, act.spots[i * 2 + 1] - at.z) : yaw;
                    return shown(at, to, "jump", act.start + ticks(THROW[i] - 5));
                }
                return shown(at, yaw, "sniff", act.start);
            }
            case TAIL -> {
                // Its back, and so its tail, points along the sweep
                return shown(at, yaw + sweep(into) + (float) Math.PI, "tail_wiggle", act.start);
            }
            case CACHE -> {
                return into < ticks(72) ? shown(at, yaw + sin(into * 0.07) * 1.5f, "sniff", act.start + into / 30 * 30)
                        : shown(at, yaw, "tail_wiggle", act.start + ticks(72));
            }
            default -> {
                for (int k = KICK.length - 1; k >= 0; k--) {
                    if (into >= ticks(KICK[k] - 6)) return shown(at, yaw, "jump", act.start + ticks(KICK[k] - 6));
                }
                return shown(at, yaw, "idle", act.start);
            }
        }
    }

    private void follow(Act act, int into, Frame f) {
        Actor prey = prey(act);
        if (act.kind == BARRAGE && act.step < THROW.length && into >= ticks(THROW[act.step])) {
            int i = act.step;
            // Every other one is thrown where they are heading, not where they are
            float lead = i % 2 == 1 ? 11 : 0;
            float[] spot = inside(prey.pos.x + prey.velocity.x * lead, prey.pos.z + prey.velocity.z * lead, ARENA - 0.5f);
            act.spots[i * 2] = spot[0];
            act.spots[i * 2 + 1] = spot[1];
            act.step++;
            replan();
            f.sound("entity.snowball.throw", act.fromX, 2, act.fromZ, 3f, 0.6f + i * 0.08f);
        } else if (act.kind == PINBALL && act.step < KICK.length && into >= ticks(KICK_AIM[act.step])) {
            kick(act, act.step, prey.pos.x, prey.pos.z);
            act.step++;
            replan();
        }
    }

    @Override
    protected void effects(Act act, int into, Frame f) {
        follow(act, into, f);
        float x = act.fromX, z = act.fromZ;
        switch (act.kind) {
            case BARRAGE -> {
                if (into == 2) {
                    f.sound("entity.fox.screech", x, 2, z, 3f, 1.7f);
                    f.notice("Acorns! Never stand still, never run straight", 0xCC8844);
                }
                for (int i = 0; i < act.step; i++) {
                    float sx = act.spots[i * 2], sz = act.spots[i * 2 + 1];
                    int at = ticks(THROW[i] + FLIGHT);
                    if (into < at && into % 4 == 0) f.warn(new Hit.Circle(sx, sz, 1.5f, 0, 3), 0xAA6622);
                    if (into == at) {
                        f.sound("block.wood.break", sx, 0, sz, 3f, 0.6f);
                        f.sound("entity.generic.explode", sx, 0, sz, 0.8f, 1.6f);
                        f.particle("CRIT", sx, 0.5f, sz, 18, 1f);
                        f.particle("POOF", sx, 0.3f, sz, 8, 0.6f);
                    }
                }
            }
            case TAIL -> {
                if (into == 2) {
                    f.sound("entity.fox.screech", x, 2, z, 3f, 1.4f);
                    f.notice("TAIL SWEEP: jump it", 0xFF8833);
                }
                if (into < ticks(30) && into % 5 == 0) {
                    f.warn(new Hit.Sector(x, z, 0.8f, 14, act.yaw - 0.17f, act.yaw + 0.17f, 0, 0.55f), 0xFF8833);
                }
                if (sweeping(into)) {
                    float a = act.yaw + sweep(into);
                    for (float r = 3; r < 12; r += 2.5f) f.particle("CLOUD", x + sin(a) * r, 0.2f, z + cos(a) * r, 2, 0.3f);
                    if (into % 6 == 0) f.sound("entity.breeze.slide", x, 1, z, 2f, 1.2f);
                }
                if (into == ticks(99)) {
                    f.sound("entity.fox.screech", x, 2, z, 3f, 2f);
                    f.notice("...and back again, faster", 0xFF4444);
                }
            }
            case CACHE -> {
                if (into == 2) {
                    f.sound("entity.fox.sniff", x, 2, z, 4f, 0.8f);
                    f.notice("Watch the ORDER it buries them", 0xFFDD55);
                }
                for (int i = 0; i < NUTS; i++) {
                    float sx = act.spots[i * 2], sz = act.spots[i * 2 + 1];
                    int hidden = ticks(10 + i * 9);
                    if (into == hidden) {
                        f.sound("item.shovel.flatten", sx, 0, sz, 4f, 0.8f);
                        f.sound("block.note_block.xylophone", sx, 1, sz, 4f, 0.6f + i * 0.11f);
                        f.particle("POOF", sx, 0.3f, sz, 14, 0.8f);
                    }
                    int boom = ticks(BOOM[i]);
                    if (into < boom && into >= boom - ticks(16) && into % 4 == 0) {
                        f.warn(new Hit.Circle(sx, sz, BLAST, 0, 4), 0xFF5533);
                    }
                    if (into == boom) {
                        f.sound("entity.generic.explode", sx, 0, sz, 2f, 0.7f + i * 0.08f);
                        f.particle("EXPLOSION", sx, 1, sz, 8, 2.6f);
                        f.particle("LARGE_SMOKE", sx, 0.4f, sz, 25, 2.4f);
                    }
                }
            }
            default -> {
                if (into == 2) {
                    f.sound("entity.fox.screech", x, 2, z, 3f, 1.2f);
                    f.notice("Giant acorn pinball: read the bounces", 0xCC8844);
                }
                for (int k = 0; k < act.step; k++) {
                    int base = k * (LEGS + 1) * 2;
                    if (into < ticks(KICK[k]) && into % 6 == 0) {
                        for (int leg = 0; leg < LEGS; leg++) {
                            f.warn(new Hit.Lane(act.spots[base + leg * 2], act.spots[base + leg * 2 + 1],
                                    act.spots[base + leg * 2 + 2], act.spots[base + leg * 2 + 3], 2.6f, 0, 2.6f),
                                    k == 0 ? 0xAA6622 : 0xDD4422);
                        }
                    }
                    if (into == ticks(KICK[k])) f.sound("entity.ravager.attack", x, 1, z, 3f, 1.3f);
                    float gone = (into - ticks(KICK[k])) * kickSpeed();
                    float[] at = gone > 0 ? rolled(act, k, gone) : null;
                    if (at != null && into % 4 == 0) {
                        f.sound("block.wood.step", at[0], 0, at[1], 3f, 0.5f);
                        f.particle("POOF", at[0], 0.2f, at[1], 3, 0.6f);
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

        for (int i = 0; i < THROW.length; i++) {
            Frame.State shot = f.bone(shots[i]), mark = f.bone(marks[i]);
            int left = kind == BARRAGE && i < act.step ? ticks(THROW[i] + FLIGHT) - into : 0;
            if (left <= 0) {
                shot.hide();
                mark.hide();
                continue;
            }
            float k = 1 - clamp01(left / (float) ticks(FLIGHT));
            float sx = act.spots[i * 2], sz = act.spots[i * 2 + 1];
            shot.at(lerp(act.fromX, sx, k), lerp(3, 0.5f, k) + sin(Math.PI * k) * 4, lerp(act.fromZ, sz, k))
                    .rotX(into * 0.5).danger();
            mark.at(sx, 0, sz).scale(1.3f - 0.3f * k);
        }
        Frame.State brush = f.bone(tail);
        if (kind == TAIL && into < ticks(156)) {
            brush.at(act.fromX, 0.35f, act.fromZ).rotY(act.yaw + sweep(into)).scale(smooth(into / (float) ticks(24)));
            if (sweeping(into)) brush.danger();
        } else {
            brush.hide();
        }
        Frame.State ring = f.bone(path);
        boolean ringed = false;
        for (int i = 0; i < NUTS; i++) {
            Frame.State hole = f.bone(nuts[i]), pip = f.bone(pips[i]);
            int hidden = ticks(10 + i * 9), boom = ticks(BOOM[i]);
            if (kind != CACHE || into < hidden || into > boom) {
                hole.hide();
                pip.hide();
                continue;
            }
            float sx = act.spots[i * 2], sz = act.spots[i * 2 + 1];
            hole.at(sx, 0, sz);
            // Pops up as it is buried, then sits just showing
            float up = 2.4f * (1 - clamp01((into - hidden) / (float) ticks(14)));
            pip.at(sx, 0.3f + up, sz).rotY(t * 0.05);
            if (!ringed && into >= boom - ticks(16)) {
                ring.at(sx, 0, sz).danger();
                pip.at(sx, 0.6f + 0.3f * Math.abs(sin(t * 0.9)), sz).scale(1.8f);
                ringed = true;
            }
        }
        if (!ringed) ring.hide();
        for (int k = 0; k < giants.length; k++) {
            Frame.State giant = f.bone(giants[k]);
            float[] at = null;
            float gone = kind == PINBALL && k < act.step ? (into - ticks(KICK[k])) * kickSpeed() : -1;
            if (gone >= 0) at = rolled(act, k, gone);
            if (at != null) {
                float[] next = rolled(act, k, gone + 0.3f);
                float to = next == null ? 0 : (float) Math.atan2(next[0] - at[0], next[1] - at[1]);
                giant.at(at[0], 1.25f, at[1]).rotY(to).rotX(gone / 1.25f).danger();
            } else if (kind == PINBALL && k < act.step && into < ticks(KICK[k])) {
                giant.at(act.fromX + sin(act.yaw) * 2, 1.25f, act.fromZ + cos(act.yaw) * 2).scale(smooth(into / 20f));
            } else {
                giant.hide();
            }
        }
    }
}
