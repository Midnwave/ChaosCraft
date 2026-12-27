package com.blockforge.chaoscraft.modes.fluffy.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * A teddy bear as tall as a house wants a cuddle. It hugs at head height (sneak), tickles at your ankles
 * (jump) and every so often flops its whole body onto you (be somewhere else).
 */
public class TeddyHug extends ZoneScript {
    private static final float YARD = 10;
    private static final float AWAY = 6;
    private static final float ARM = 8.2f;
    private static final float SHOULDER = 2.3f;
    private static final int READY = 28;

    private enum Act { HUG, TICKLE, FLOP }

    /** Where the teddy sits and which way it faces for one move, and where the move is aimed. */
    private record Lock(float seatX, float seatZ, float face, float x, float z) {}

    private Bone body, fence;
    private final Bone[] arms = new Bone[2];
    private final List<Act> acts = new ArrayList<>();
    private Lock[] locks;
    private int[] starts;
    private float size;

    @Override
    protected void build() {
        size = stage.size();
        int count = Math.round(stage.option("hugs"));
        Collections.addAll(acts, Act.HUG, Act.FLOP, Act.TICKLE);
        while (acts.size() < count) acts.add(Act.values()[stage.random.nextInt(3)]);
        Collections.shuffle(acts, stage.random);
        while (acts.size() > count) acts.removeLast();
        starts = new int[count];
        locks = new Lock[count];
        int at = stage.warn();
        for (int i = 0; i < count; i++) {
            starts[i] = at;
            at += READY + strikeTicks(acts.get(i)) + Math.max(8, Math.round(14 / stage.speed()));
        }
        body = bone();
        String fur = "brown_wool", pale = "white_terracotta";
        body.add(FluffyShapes.box(fur, 0, 2.6f, 0, 3.4f, 3.2f, 2.4f));
        body.add(FluffyShapes.box(pale, 0, 2.4f, 1.15f, 2.2f, 2.2f, 0.3f));
        for (int side = -1; side <= 1; side += 2) {
            body.add(FluffyShapes.box(fur, side * 1.5f, 0.75f, 1.6f, 1.4f, 1.4f, 2.6f));
            body.add(FluffyShapes.box(pale, side * 1.5f, 0.75f, 2.95f, 1.1f, 1.1f, 0.2f));
        }
        FluffyShapes.teddyHead(body, 5.3f, 1.5f, fur, pale);
        body.add(FluffyShapes.box("red_wool", -0.55f, 4.05f, 1.25f, 0.9f, 0.6f, 0.3f).rotZ(0.3));
        body.add(FluffyShapes.box("red_wool", 0.55f, 4.05f, 1.25f, 0.9f, 0.6f, 0.3f).rotZ(-0.3));
        body.add(FluffyShapes.box("red_concrete", 0, 4.05f, 1.35f, 0.4f, 0.4f, 0.3f));
        for (int a = 0; a < 2; a++) {
            arms[a] = bone();
            arms[a].add(FluffyShapes.box(fur, 0, 0, ARM / 2 - 0.4f, 0.9f, 0.8f, ARM - 1));
            FluffyShapes.ball(arms[a], fur, 0, 0, ARM - 0.5f, 0.65f);
            arms[a].add(FluffyShapes.box(pale, 0, -0.45f, ARM - 0.5f, 0.7f, 0.15f, 0.9f));
        }
        fence = bone();
        FluffyShapes.candyFence(fence, YARD);
    }

    private int strikeTicks(Act act) {
        return Math.round((act == Act.FLOP ? 30 : 20) / Math.min(1.3f, stage.speed()));
    }

    @Override
    public Fence fence(int t) {
        return Fence.circle(0, 0, YARD);
    }

    @Override
    public int duration() {
        int last = starts.length - 1;
        return starts[last] + READY + strikeTicks(acts.get(last)) + 16;
    }

    private int phase(int t) {
        int i = 0;
        while (i + 1 < starts.length && t >= starts[i + 1]) i++;
        return i;
    }

    /** The angle of one arm from the way the teddy faces, part way through a hug. */
    private static float swing(int side, float p) {
        return side * (float) Math.toRadians(115 - 150 * p);
    }

    private Hit.Lane arm(int i, int side, int t) {
        Lock lock = locks[i];
        int sweep = strikeTicks(acts.get(i));
        int into = t - starts[i] - READY;
        if (lock == null || into < 0 || into > sweep) return null;
        float angle = lock.face() + swing(side, into / (float) sweep);
        float sx = lock.seatX() + cos(lock.face()) * side * SHOULDER;
        float sz = lock.seatZ() - sin(lock.face()) * side * SHOULDER;
        boolean high = acts.get(i) == Act.HUG;
        return new Hit.Lane(sx, sz, sx + sin(angle) * ARM, sz + cos(angle) * ARM, 1.1f, high ? 1.58f : 0,
                high ? 2.6f : 0.55f);
    }

    @Override
    protected List<Hit> danger(int t) {
        int i = phase(t);
        if (locks[i] == null) return List.of();
        List<Hit> hits = new ArrayList<>();
        if (acts.get(i) == Act.FLOP) {
            int lands = starts[i] + READY + strikeTicks(Act.FLOP);
            if (t >= lands - 2 && t <= lands + 1) {
                hits.add(new Hit.Circle(locks[i].x(), locks[i].z(), 2.8f * size, 0, 4));
            }
        } else {
            for (int side = -1; side <= 1; side += 2) {
                Hit.Lane lane = arm(i, side, t);
                if (lane != null) hits.add(lane);
            }
        }
        return hits;
    }

    private void aim(int i) {
        float x = stage.target.pos.x, z = stage.target.pos.z;
        float out = (float) Math.hypot(x, z);
        if (out > YARD - 0.5f) {
            x *= (YARD - 0.5f) / out;
            z *= (YARD - 0.5f) / out;
        }
        float oldX = i == 0 ? 0 : locks[i - 1].seatX(), oldZ = i == 0 ? AWAY : locks[i - 1].seatZ();
        float dx = x - oldX, dz = z - oldZ;
        if (dx * dx + dz * dz < 0.5f) {
            dx = 0;
            dz = -1;
        }
        float face = (float) Math.atan2(dx, dz);
        locks[i] = new Lock(x - sin(face) * AWAY, z - cos(face) * AWAY, face, x, z);
        replan();
    }

    @Override
    protected void show(int t, Frame f) {
        int i = phase(t);
        if (t == starts[i]) {
            aim(i);
            Lock lock = locks[i];
            Act act = acts.get(i);
            f.sound(act == Act.HUG ? "entity.cat.purr" : act == Act.TICKLE ? "entity.villager.yes"
                    : "entity.goat.prepare_ram", lock.seatX(), 4, lock.seatZ(), 3f, 0.6f);
            f.notice(act == Act.HUG ? "Big hug! Sneak" : act == Act.TICKLE ? "Tickles! Jump"
                    : "It's going to flop!", 0xD99A5B);
        }
        float rise = smooth(t / 16f);
        if (locks[i] == null) {
            f.bone(body).at(0, -7 * (1 - rise), AWAY).rotY(Math.PI);
            f.bone(arms[0]).hide();
            f.bone(arms[1]).hide();
            f.bone(fence).at(0, -1.4f * (1 - rise), 0);
            return;
        }
        Lock lock = locks[i];
        Act act = acts.get(i);
        int into = t - starts[i];
        float oldX = i == 0 ? 0 : locks[i - 1].seatX(), oldZ = i == 0 ? AWAY : locks[i - 1].seatZ();
        float hop = smooth(into / 14f);
        float x = lerp(oldX, lock.seatX(), hop), z = lerp(oldZ, lock.seatZ(), hop);
        float y = sin(hop * Math.PI) * 1.6f - 7 * (1 - rise);
        float tip = 0;
        int strike = strikeTicks(act);
        if (act == Act.FLOP) {
            float p = clamp01((into - READY) / (float) strike);
            if (into >= READY) {
                // Up, over and down on its belly, then back to its seat
                x = lerp(lock.seatX(), lock.x() - sin(lock.face()) * 2.6f, p);
                z = lerp(lock.seatZ(), lock.z() - cos(lock.face()) * 2.6f, p);
                y = sin(p * Math.PI) * 6;
                tip = smooth((p - 0.35f) / 0.65f) * 1.5f;
                if (into > READY + strike + 4) tip *= 1 - smooth((into - READY - strike - 4) / 8f);
            } else if (into > 14) {
                y = 0.4f * Math.abs(sin(into * 0.6));
            }
            if (into == READY) f.sound("entity.slime.jump", x, 2, z, 3f, 0.5f);
            if (into == READY + strike - 1) {
                f.sound("block.wool.fall", lock.x(), 0, lock.z(), 4f, 0.5f);
                f.sound("item.mace.smash_ground", lock.x(), 0, lock.z(), 2f, 0.8f);
                f.particle("CLOUD", lock.x(), 0.4f, lock.z(), 60, 2.2f);
                FluffyShapes.confetti(f, lock.x(), 0.6f, lock.z(), 2.4f, 10);
            }
        }
        f.bone(body).at(x, y, z).rotY(lock.face()).rotX(tip);

        float p = clamp01((into - READY) / (float) strike);
        boolean sweeping = act != Act.FLOP && into >= READY && into <= READY + strike;
        for (int a = 0; a < 2; a++) {
            int side = a == 0 ? -1 : 1;
            float angle = lock.face() + swing(side, sweeping || into > READY + strike ? p : 0);
            float height = act == Act.HUG ? 2.1f : act == Act.TICKLE ? 0.4f : 3.4f;
            float drop = act == Act.FLOP ? 3.4f : lerp(3.4f, height, smooth((into - 8) / 14f));
            Frame.State arm = f.bone(arms[a]).at(x + cos(lock.face()) * side * SHOULDER, y + drop,
                    z - sin(lock.face()) * side * SHOULDER).rotY(angle);
            if (act == Act.FLOP) arm.rotX(into < READY ? -0.9 : 0.2).scale(1, 1, 0.55f);
            if (sweeping && into % 3 == 0) {
                f.particle("SWEEP_ATTACK", x + sin(angle) * ARM, height, z + cos(angle) * ARM, 1, 0.2f);
            }
        }
        if (sweeping && into == READY) f.sound("entity.player.attack.sweep", x, 2, z, 4f, 0.5f);
        f.bone(fence).at(0, -1.4f * (1 - rise), 0);
    }

    @Override
    public int immunityTicks() {
        return 14;
    }
}
