package com.blockforge.chaoscraft.modes.fluffy.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/**
 * Fetch, with you as the landing spot. A giant tennis ball bounces up to you, a giant corgi thunders
 * after it, picks it up and charges straight back at wherever you went.
 */
public class CorgiFetch extends ZoneScript {
    private static final float YARD = 10;

    private static final class Throw {
        float sx, sz, px, pz, ex, ez, cx, cz;
        int from, b1, b2, b3, rolled, run, got, lock, go, done;
    }

    private Bone ball, body, head, frontLegs, backLegs, tail, fence;
    private final List<Throw> throwsMade = new ArrayList<>();
    private int count, next;
    private float size;

    @Override
    protected void build() {
        size = stage.size();
        count = Math.round(stage.option("throws"));
        next = Math.max(1, stage.warn() - 12);
        ball = bone();
        FluffyShapes.ball(ball, "lime_wool", 0, 0, 0, 0.95f * size);
        FluffyShapes.ring(ball, "white_wool", 0, 0, 0, 0.98f * size, 16, 0.12f, 0.12f);
        FluffyShapes.at(ball, FluffyShapes.turnX(new ArrayList<>(Shapes.ring("white_wool", 0.98f * size, 16,
                0.12f, 0.12f, 0)), Math.PI / 2.6), 0, 0, 0);
        body = bone();
        float s = size;
        FluffyShapes.add(body, "orange_wool", 0, 1.15f * s, -0.3f * s, 1.5f * s, 1.05f * s, 2.3f * s);
        FluffyShapes.add(body, "white_wool", 0, 0.75f * s, -0.2f * s, 1.3f * s, 0.45f * s, 2.0f * s);
        FluffyShapes.ball(body, "white_wool", 0, 1.15f * s, -1.45f * s, 0.55f * s);
        FluffyShapes.add(body, "white_wool", 0, 1.15f * s, 0.75f * s, 1.1f * s, 0.9f * s, 0.5f * s);
        head = bone();
        FluffyShapes.dogHead(head, 0, 0.8f * s, "orange_wool", "orange_terracotta");
        for (int side = -1; side <= 1; side += 2) {
            head.add(FluffyShapes.box("orange_wool", side * 0.55f * s, 0.9f * s, -0.2f * s, 0.4f * s, 0.75f * s, 0.2f * s)
                    .rotZ(-side * 0.3));
            head.add(FluffyShapes.box("pink_wool", side * 0.55f * s, 0.88f * s, -0.08f * s, 0.2f * s, 0.5f * s, 0.05f * s)
                    .rotZ(-side * 0.3));
        }
        frontLegs = bone();
        backLegs = bone();
        for (int side = -1; side <= 1; side += 2) {
            FluffyShapes.add(frontLegs, "white_wool", side * 0.48f * s, -0.3f * s, 0, 0.42f * s, 0.65f * s, 0.45f * s);
            FluffyShapes.add(backLegs, "white_wool", side * 0.48f * s, -0.3f * s, 0, 0.42f * s, 0.65f * s, 0.45f * s);
        }
        tail = bone().add(FluffyShapes.box("orange_wool", 0, 0.3f * s, -0.15f * s, 0.35f * s, 0.7f * s, 0.35f * s));
        fence = bone();
        FluffyShapes.candyFence(fence, YARD);
    }

    @Override
    public Fence fence(int t) {
        return Fence.circle(0, 0, YARD);
    }

    private int ticks(float base) {
        return Math.round(base / stage.speed());
    }

    private float runSpeed() {
        return Math.min(0.65f, 0.48f * stage.speed());
    }

    @Override
    public int duration() {
        return stage.warn() + count * ticks(150) + 60;
    }

    private void toss(int t) {
        Throw it = new Throw();
        float x = stage.target.pos.x, z = stage.target.pos.z;
        float out = (float) Math.hypot(x, z);
        if (out > YARD - 0.5f) {
            x *= (YARD - 0.5f) / out;
            z *= (YARD - 0.5f) / out;
        }
        // Thrown from the far side of the yard, a little off the straight line
        double base = out < 0.5f ? stage.random.nextDouble() * Math.PI * 2 : Math.atan2(-x, -z);
        double a = base + (stage.random.nextDouble() - 0.5) * 1.4;
        it.sx = sin(a) * (YARD - 0.8f);
        it.sz = cos(a) * (YARD - 0.8f);
        it.px = x;
        it.pz = z;
        float dx = x - it.sx, dz = z - it.sz, length = Math.max(0.1f, (float) Math.hypot(dx, dz));
        float past = 1;
        while (past < 6 && Math.hypot(x + dx / length * (past + 0.5f), z + dz / length * (past + 0.5f)) < YARD - 0.8f) {
            past += 0.5f;
        }
        it.ex = x + dx / length * past;
        it.ez = z + dz / length * past;
        it.from = t;
        it.b1 = t + ticks(28);
        it.b2 = it.b1 + ticks(12);
        it.b3 = it.b2 + ticks(12);
        it.rolled = it.b3 + 3 + ticks(12);
        it.run = it.b3 + ticks(8);
        it.got = it.run + Math.round((float) Math.hypot(it.ex - it.sx, it.ez - it.sz) / runSpeed());
        it.lock = it.got + 4;
        it.go = Integer.MAX_VALUE / 2;
        it.done = Integer.MAX_VALUE / 2;
        throwsMade.add(it);
        replan();
    }

    private void aim(Throw it) {
        float x = stage.target.pos.x, z = stage.target.pos.z;
        float dx = x - it.ex, dz = z - it.ez, length = (float) Math.hypot(dx, dz);
        if (length < 0.2f) {
            dx = -it.ex;
            dz = -it.ez;
            length = Math.max(0.1f, (float) Math.hypot(dx, dz));
        }
        dx /= length;
        dz /= length;
        float far = 0;
        while (far < 2 * YARD && Math.hypot(it.ex + dx * (far + 0.5f), it.ez + dz * (far + 0.5f)) < YARD - 0.5f) {
            far += 0.5f;
        }
        it.cx = it.ex + dx * far;
        it.cz = it.ez + dz * far;
        it.go = it.lock + Math.max(14, ticks(18));
        it.done = it.go + Math.round(far / runSpeed());
        replan();
    }

    /** A point on the throw at an even speed from one spot to another. */
    private static float[] along(float ax, float az, float bx, float bz, float k) {
        return new float[]{lerp(ax, bx, k), lerp(az, bz, k)};
    }

    private float[] ballAt(Throw it, int t) {
        float y = 0.95f * size;
        if (t < it.b3) {
            float k;
            int start;
            int end;
            float from, to;
            if (t < it.b1) {
                start = it.from;
                end = it.b1;
                from = 0;
                to = 0.4f;
            } else if (t < it.b2) {
                start = it.b1;
                end = it.b2;
                from = 0.4f;
                to = 0.72f;
            } else {
                start = it.b2;
                end = it.b3;
                from = 0.72f;
                to = 1;
            }
            k = clamp01((t - start) / (float) Math.max(1, end - start));
            float[] p = along(it.sx, it.sz, it.px, it.pz, lerp(from, to, k));
            float height = start == it.from ? 6 : 3.5f;
            return new float[]{p[0], y + sin(Math.PI * k) * height, p[1]};
        }
        float[] p = along(it.px, it.pz, it.ex, it.ez, clamp01((t - it.b3 - 3) / (float) Math.max(1, it.rolled - it.b3 - 3)));
        return new float[]{p[0], y, p[1]};
    }

    private float[] dogAt(Throw it, int t) {
        if (t < it.run) return new float[]{it.sx, it.sz};
        if (t < it.go) {
            return along(it.sx, it.sz, it.ex, it.ez, clamp01((t - it.run) / (float) Math.max(1, it.got - it.run)));
        }
        return along(it.ex, it.ez, it.cx, it.cz, clamp01((t - it.go) / (float) Math.max(1, it.done - it.go)));
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        for (Throw it : throwsMade) {
            int[] bounces = {it.b1, it.b2, it.b3};
            float[] at = {0.4f, 0.72f, 1};
            for (int i = 0; i < 3; i++) {
                if (t >= bounces[i] && t <= bounces[i] + 2) {
                    float[] p = along(it.sx, it.sz, it.px, it.pz, at[i]);
                    hits.add(new Hit.Circle(p[0], p[1], 1.5f * size, 0, 2.5f));
                }
            }
            if (t > it.b3 + 2 && t < it.rolled) {
                float[] p = ballAt(it, t);
                hits.add(new Hit.Circle(p[0], p[2], 0.9f * size, 0, 2));
            }
            if (t > it.run && t <= it.got || t > it.go && t <= it.done) {
                float[] p = dogAt(it, t);
                hits.add(new Hit.Circle(p[0], p[1], 1.15f * size, 0, 2.4f));
            }
        }
        return hits;
    }

    @Override
    protected void show(int t, Frame f) {
        if (throwsMade.size() < count && t >= next) {
            toss(t);
            next = t + ticks(150);
        }
        for (Throw it : throwsMade) if (t == it.lock) aim(it);

        Throw it = null;
        for (Throw past : throwsMade) if (t >= past.from) it = past;
        float rise = smooth(t / 12f);
        float dogX, dogZ, heading;
        boolean running = false, crouch = false;
        float[] ballPos;
        if (it == null) {
            dogX = 0;
            dogZ = -YARD + 0.8f;
            heading = 0;
            ballPos = new float[]{0, -3, 0};
        } else {
            float[] dog = dogAt(it, t);
            dogX = dog[0];
            dogZ = dog[1];
            ballPos = ballAt(it, t);
            if (t < it.got) {
                heading = (float) Math.atan2(it.ex - it.sx, it.ez - it.sz);
                running = t > it.run;
                crouch = !running;
            } else if (it.go < Integer.MAX_VALUE / 4) {
                heading = (float) Math.atan2(it.cx - it.ex, it.cz - it.ez);
                running = t > it.go && t < it.done;
                crouch = t <= it.go;
            } else {
                heading = (float) Math.atan2(stage.target.pos.x - it.ex, stage.target.pos.z - it.ez);
            }
            // Ball in mouth on the way back
            if (t >= it.got) {
                ballPos = new float[]{dogX + sin(heading) * 2.0f * size, 1.5f * size, dogZ + cos(heading) * 2.0f * size};
            }
        }

        float bounce = running ? Math.abs(sin(t * 0.55)) * 0.35f : 0;
        float squat = crouch ? -0.25f : 0;
        float lift = -3 * (1 - rise);
        float tilt = running ? sin(t * 0.55) * 0.12f : 0;
        f.bone(body).at(dogX, bounce + squat + lift, dogZ).rotY(heading).rotX(tilt);
        Vector3f neck = new Vector3f(0, 2.05f * size + bounce * 1.3f + squat + lift, 1.15f * size).rotateY(heading);
        f.bone(head).at(dogX + neck.x, neck.y, dogZ + neck.z).rotY(heading).rotX(crouch ? 0.3f : -tilt);
        Vector3f front = new Vector3f(0, 0.65f * size + bounce + squat + lift, 0.55f * size).rotateY(heading);
        Vector3f back = new Vector3f(0, 0.65f * size + bounce + squat + lift, -1.1f * size).rotateY(heading);
        float swing = running ? sin(t * 0.55) * 0.9f : 0;
        f.bone(frontLegs).at(dogX + front.x, front.y, dogZ + front.z).rotY(heading).rotX(swing);
        f.bone(backLegs).at(dogX + back.x, back.y, dogZ + back.z).rotY(heading).rotX(-swing);
        Vector3f rump = new Vector3f(0, 1.6f * size, -1.4f * size).rotateY(heading);
        f.bone(tail).at(dogX + rump.x, rump.y + bounce + lift, dogZ + rump.z).rotY(heading + sin(t * 0.9) * 0.6f)
                .rotX(-0.5);
        Frame.State sphere = f.bone(ball).at(ballPos[0], ballPos[1], ballPos[2]).rotY(heading).rotX(t * 0.35);
        if (it == null) sphere.hide();

        for (Throw past : throwsMade) {
            if (t == past.from) {
                f.sound("entity.wolf.ambient", past.sx, 1, past.sz, 3f, 1.2f);
                f.notice("Fetch!", 0xB6FF4D);
            }
            if (t == past.b1 || t == past.b2 || t == past.b3) {
                float[] p = ballAt(past, t);
                f.sound("block.slime_block.fall", p[0], 0, p[2], 3f, 0.6f);
                f.particle("POOF", p[0], 0.3f, p[2], 16, 1f);
            }
            if (t == past.run) f.sound("entity.wolf.pant", past.sx, 1, past.sz, 3f, 0.7f);
            if (t == past.lock) {
                f.sound("entity.wolf.growl", past.ex, 1, past.ez, 3f, 1.1f);
                f.notice("It's coming back!", 0xFF8833);
            }
            if (t > past.lock && t < past.go && t % 4 == 0) {
                f.warn(new Hit.Lane(past.ex, past.ez, past.cx, past.cz, 2.3f * size, 0, 2), 0xFF8833);
            }
            if (t == past.go) f.sound("entity.ravager.roar", past.ex, 1, past.ez, 2f, 1.4f);
            if (t == past.done) f.sound("entity.wolf.shake", past.cx, 1, past.cz, 2f, 1f);
        }
        if (running && t % 4 == 0) {
            f.sound("block.wool.step", dogX, 0, dogZ, 2f, 0.6f);
            f.particle("POOF", dogX, 0.2f, dogZ, 3, 0.6f);
        }
        f.bone(fence).at(0, -1.4f * (1 - smooth(t / 10f)), 0);
    }
}
