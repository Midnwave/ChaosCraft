package com.blockforge.chaoscraft.modes.tutorial.attacks.display;

import com.blockforge.chaoscraft.api.rig.*;
import org.joml.Vector3f;

import java.util.List;

/**
 * A crash test: a toy car drives straight at you. Stand just behind a stack of hay so it drives into
 * that instead.
 */
class CrashTest extends ToyJob {
    private static final float STACK = 4.3f;
    private static final float FAR = 9.5f;
    /** How close to a stack you must be for its crash to count. */
    private static final float BAIT = 3.7f;

    private Bone car, lights, smoke;
    private Bone[] stacks, flags;
    private final float[][] stack = new float[3][];
    private float base, speed;
    private int crashes, needed, rev, run;
    private int startAt, lockAt, goAt, endAt;
    private final Vector3f from = new Vector3f();
    private final Vector3f dir = new Vector3f(0, 0, 1);
    private float travel;
    private int hitStack = -1, side = 0;
    private int crashedAt = -100;

    @Override
    protected void make() {
        needed = Math.round(stage.option("crashes"));
        rev = beat(stage.option("rev-ticks"), 30);
        speed = stage.option("car-speed") * stage.speed();
        base = stage.random.nextFloat() * 6.28f;
        stacks = new Bone[3];
        flags = new Bone[3];
        for (int i = 0; i < 3; i++) {
            double a = base + Math.PI * 2 * i / 3;
            stack[i] = new float[]{sin(a) * STACK, cos(a) * STACK};
            Bone bone = bone();
            Toy.round(bone, "hay_block", 0, 0, 0, 0.85f, 0.75f);
            Toy.round(bone, "black_concrete", 0, 0.75f, 0, 0.9f, 0.3f);
            bone.add(Toy.box("hay_block", 0, 1.4f, 0, 1.1f, 0.7f, 1.1f).rotY(a + 0.4));
            stacks[i] = bone;
            flags[i] = bone();
            flags[i].add(Toy.box("stripped_oak_log", 0, 2.4f, 0, 0.12f, 1.3f, 0.12f));
            flags[i].add(Toy.box("red_wool", 0.35f, 2.85f, 0, 0.6f, 0.4f, 0.08f));
        }
        // The car faces +z of its bone
        car = bone();
        car.add(Toy.box("red_concrete", 0, 0.85f, 0, 1.7f, 0.65f, 3.0f));
        car.add(Toy.box("red_concrete", 0, 1.5f, -0.35f, 1.5f, 0.7f, 1.5f));
        car.add(Toy.box("light_blue_stained_glass", 0, 1.55f, 0.42f, 1.3f, 0.5f, 0.08f));
        car.add(Toy.box("white_concrete", 0, 1.19f, 0.9f, 0.4f, 0.05f, 1.2f));
        car.add(Toy.box("white_concrete", 0, 1.87f, -0.35f, 0.4f, 0.05f, 1.5f));
        car.add(Toy.box("iron_block", 0, 0.62f, 1.55f, 1.8f, 0.3f, 0.2f));
        car.add(Toy.box("iron_block", 0, 0.62f, -1.55f, 1.8f, 0.3f, 0.2f));
        for (int k = -1; k <= 1; k += 2) {
            for (int j = -1; j <= 1; j += 2) {
                car.add(Toy.box("black_concrete", k * 0.95f, 0.45f, j * 0.95f, 0.3f, 0.9f, 0.6f));
                car.add(Toy.box("black_concrete", k * 0.95f, 0.45f, j * 0.95f, 0.29f, 0.6f, 0.9f));
                car.add(Toy.box("light_gray_concrete", k * 1.12f, 0.45f, j * 0.95f, 0.08f, 0.35f, 0.35f));
            }
        }
        // The crash test dummy at the wheel
        car.add(Toy.box("yellow_concrete", 0, 2.2f, -0.2f, 0.55f, 0.55f, 0.55f));
        car.add(Toy.box("black_concrete", 0.14f, 2.34f, 0.09f, 0.22f, 0.22f, 0.05f));
        car.add(Toy.box("black_concrete", -0.14f, 2.06f, 0.09f, 0.22f, 0.22f, 0.05f));
        lights = bone();
        for (int k = -1; k <= 1; k += 2) {
            lights.add(Toy.box("sea_lantern", k * 0.55f, 0.95f, 1.53f, 0.35f, 0.3f, 0.08f).glow(0xFFFF80));
        }
        smoke = bone();
        Toy.ball(smoke, "light_gray_stained_glass", 0, 0, 0, 0.5f);
        startRun(stage.warn() - rev / 2);
    }

    /** Parks the car at a new place between two stacks and starts it revving. */
    private void startRun(int t) {
        int next = stage.random.nextInt(3);
        if (next == side) next = (next + 1) % 3;
        side = next;
        double a = base + Math.PI / 3 + Math.PI * 2 * side / 3;
        from.set(sin(a) * FAR, 0, cos(a) * FAR);
        startAt = t;
        goAt = Math.max(t + rev, stage.warn());
        lockAt = goAt - beat(12, 10);
        endAt = Integer.MAX_VALUE;
        hitStack = -1;
    }

    /** Fixes where it will drive, and which stack, if any, is in the way. */
    private void lock() {
        Vector3f p = stage.target.pos;
        dir.set(p.x - from.x, 0, p.z - from.z);
        if (dir.lengthSquared() < 0.01f) dir.set(-from.x, 0, -from.z);
        dir.normalize();
        travel = 23;
        hitStack = -1;
        for (int i = 0; i < 3; i++) {
            float along = (stack[i][0] - from.x) * dir.x + (stack[i][1] - from.z) * dir.z;
            float across = Math.abs((stack[i][0] - from.x) * dir.z - (stack[i][1] - from.z) * dir.x);
            if (along > 0 && across < 1.4f && along - 2.1f < travel) {
                travel = Math.max(0, along - 2.1f);
                hitStack = i;
            }
        }
        endAt = goAt + (int) Math.ceil(travel / speed);
    }

    private float driven(int t) {
        return t < goAt || endAt == Integer.MAX_VALUE ? 0 : Math.min(travel, (t - goAt) * speed);
    }

    @Override
    protected float yardRadius() {
        return 11;
    }

    @Override
    protected int window() {
        return Math.round(needed * (stage.option("rev-ticks") + 75)) + 220;
    }

    @Override
    protected String task() {
        return "Lure the car into the hay";
    }

    @Override
    protected void work(int t, Frame f) {
        if (t == lockAt) lock();
        if (hitStack >= 0 && t == endAt) {
            Actor p = stage.target;
            if (p.distanceXZ(stack[hitStack][0], stack[hitStack][1]) <= BAIT) {
                crashes++;
                f.notice(crashes >= needed ? "Test passed!" : "Crash! " + (needed - crashes) + " to go", 0x80FF80);
            } else {
                f.notice("Stand close behind the hay", 0xFF9060);
            }
            crashedAt = t;
        }
        if (endAt != Integer.MAX_VALUE && t >= endAt + 26) startRun(t);
    }

    @Override
    protected List<Hit> hazards(int t) {
        if (t < goAt || t > endAt || endAt == Integer.MAX_VALUE) return List.of();
        float d = driven(t);
        return List.of(new Hit.Circle(from.x + dir.x * d, from.z + dir.z * d, 1.15f, 0, 2.2f));
    }

    @Override
    protected boolean done() {
        return crashes >= needed;
    }

    @Override
    protected void show(int t, Frame f) {
        float down = sunk(t);
        for (int i = 0; i < 3; i++) {
            boolean shaken = hitStack == i && t - crashedAt < 12;
            float wobble = shaken ? sin(t * 2) * 0.2f : 0;
            f.bone(stacks[i]).at(stack[i][0] + wobble, -down, stack[i][1]).rotZ(wobble * 0.5f);
            f.bone(flags[i]).at(stack[i][0] + wobble, -down, stack[i][1]).rotY(sin(t * 0.1 + i) * 0.3);
        }
        float d = driven(t);
        float x = from.x + dir.x * d;
        float z = from.z + dir.z * d;
        boolean locked = endAt != Integer.MAX_VALUE;
        Actor p = stage.target;
        float yaw = locked ? (float) Math.atan2(dir.x, dir.z) : (float) Math.atan2(p.pos.x - x, p.pos.z - z);
        float rise = 5 * (1 - smooth((t - startAt) / 10f));
        float judder = !succeeded() && t < goAt ? sin(t * 2.4) * 0.05f : 0;
        float bounce = locked && t > endAt && hitStack >= 0 ? -smooth((t - endAt) / 8f) * 0.8f : 0;
        float cx = x + dir.x * bounce;
        float cz = z + dir.z * bounce;
        f.bone(car).at(cx, judder - rise, cz).rotY(yaw);
        if (!succeeded() && t >= lockAt - 6 && t <= endAt) f.bone(lights).at(cx, judder - rise, cz).rotY(yaw);
        else hide(f, lights);
        if (!succeeded() && t < goAt && t >= startAt) {
            if (t % 7 == 0) f.sound("block.piston.extend", x, 0.5f, z, 2f, 0.5f);
            f.particle("SMOKE", x - sin(yaw) * 1.8f, 0.5f, z - cos(yaw) * 1.8f, 3, 0.2f);
        }
        if (!succeeded() && locked && t < goAt && t % 4 == 0) {
            float end = Math.min(travel + 1.5f, 20);
            f.warn(new Hit.Lane(from.x, from.z, from.x + dir.x * end, from.z + dir.z * end, 2.2f, 0, 2), 0xFF4030);
        }
        if (!succeeded() && t == goAt) f.sound("entity.minecart.riding", x, 1, z, 3f, 1.6f);
        if (!succeeded() && locked && t > goAt && t <= endAt) f.particle("CLOUD", x - dir.x * 1.8f, 0.3f, z - dir.z * 1.8f, 5, 0.3f);
        if (t == crashedAt && hitStack >= 0) {
            float[] s = stack[hitStack];
            f.sound("entity.generic.explode", s[0], 1, s[1], 2f, 1.5f);
            f.sound("block.anvil.land", s[0], 1, s[1], 2f, 0.7f);
            f.particle("CRIT", s[0], 1.2f, s[1], 40, 0.8f);
            f.particle("POOF", s[0], 1.6f, s[1], 20, 0.8f);
            for (int k = 0; k < 5; k++) f.dust(0xE8C040, s[0], 1.5f, s[1], 8, 1.2f, 1.6f);
        }
        if (locked && hitStack >= 0 && t > endAt && !succeeded()) {
            float u = ((t - endAt) % 14) / 14f;
            f.bone(smoke).at(cx + dir.x * 1.4f, 1.3f + u * 2, cz + dir.z * 1.4f).scale(0.4f + u * 0.7f);
        } else {
            hide(f, smoke);
        }
        if (succeeded() && t == succeededAt() + 1) {
            Toy.confetti(f, stage.target.pos.x, 3, stage.target.pos.z, 15);
            f.sound("item.goat_horn.sound.0", 0, 3, 0, 2f, 1.3f);
        }
    }

    @Override
    protected Coach goal(int t, Actor me) {
        // Behind the stack that is nearest, seen from the car
        float bx = 0;
        float bz = 0;
        float best = Float.MAX_VALUE;
        for (int i = 0; i < 3; i++) {
            float dx = stack[i][0] - from.x;
            float dz = stack[i][1] - from.z;
            float length = (float) Math.hypot(dx, dz);
            float x = stack[i][0] + dx / length * 2.6f;
            float z = stack[i][1] + dz / length * 2.6f;
            float away = me.distanceXZ(x, z);
            if (Math.hypot(x, z) <= yardRadius() - 0.8 && away < best) {
                best = away;
                bx = x;
                bz = z;
            }
        }
        return Coach.run(bx, bz, "Stand behind the hay, facing the car");
    }
}
