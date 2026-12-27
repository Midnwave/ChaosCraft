package com.blockforge.chaoscraft.modes.fluffy.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/**
 * An enormous cat sleeps at the edge of the yard while its yarn rolls about. When its ears twitch,
 * stop: anything that moves while it is awake gets pounced on.
 */
public class CatNap extends ZoneScript {
    private static final float HALF = 7;
    private static final float CAT = -9.6f;
    private static final int STIR = 26;
    private static final int AWAKE = 32;

    private record Roll(int from, float x, float z, float dx, float dz, int ticks, int colour) {}

    private Bone body, chest, head, eyes, tail, fence;
    private Bone[] yarn, snores;
    private final List<Roll> rolls = new ArrayList<>();
    private int naps, balls, sleep;

    @Override
    protected void build() {
        naps = Math.round(stage.option("naps"));
        balls = Math.round(stage.option("balls"));
        sleep = Math.max(90, Math.round(110 / stage.speed()));
        body = bone();
        FluffyShapes.ball(body, "orange_wool", -0.4f, 1.6f, 0, 2.3f);
        FluffyShapes.ball(body, "orange_wool", 1.9f, 1.35f, 0.2f, 1.8f);
        FluffyShapes.ball(body, "orange_terracotta", 0.8f, 2.6f, -0.2f, 1.1f);
        for (int i = 0; i < 3; i++) {
            FluffyShapes.add(body, "orange_terracotta", -1.4f + i * 1.5f, 3.6f - i * 0.25f, -0.1f, 0.4f, 0.3f, 2.4f);
        }
        chest = bone();
        FluffyShapes.ball(chest, "white_wool", -1.4f, 1.0f, 1.3f, 1.2f);
        for (int side = -1; side <= 1; side += 2) {
            FluffyShapes.add(chest, "white_wool", -2.2f + side * 0.75f, 0.35f, 2.7f, 1.0f, 0.7f, 1.6f);
            FluffyShapes.add(chest, "pink_wool", -2.2f + side * 0.75f, 0.22f, 3.55f, 0.5f, 0.3f, 0.12f);
        }
        head = bone();
        FluffyShapes.catHead(head, 0, 1.7f, "orange_wool", "pink_wool", "orange_terracotta");
        eyes = bone();
        for (int side = -1; side <= 1; side += 2) {
            FluffyShapes.add(eyes, "yellow_concrete", side * 0.61f, 0.24f, 1.76f, 0.75f, 0.6f, 0.12f);
            FluffyShapes.add(eyes, "black_concrete", side * 0.61f, 0.24f, 1.84f, 0.16f, 0.52f, 0.06f);
        }
        tail = bone();
        for (int i = 0; i < 11; i++) {
            double a = i * 0.21;
            FluffyShapes.ball(tail, i > 8 ? "white_wool" : i % 2 == 0 ? "orange_wool" : "orange_terracotta",
                    (float) (Math.cos(a) * 3.6 - 3.6), 0.55f, (float) (Math.sin(a) * 3.6), 0.55f - i * 0.012f);
        }
        String[] wool = {"red_wool", "light_blue_wool", "lime_wool", "magenta_wool"};
        yarn = new Bone[8];
        for (int i = 0; i < yarn.length; i++) {
            yarn[i] = bone();
            FluffyShapes.yarnBall(yarn[i], 0, 0.85f * stage.size(), wool[i % 4], "white_wool");
        }
        snores = new Bone[3];
        for (int i = 0; i < snores.length; i++) {
            snores[i] = bone();
            FluffyShapes.add(snores[i], "white_concrete", 0, 0.45f, 0, 0.8f, 0.18f, 0.14f);
            snores[i].add(FluffyShapes.box("white_concrete", 0, 0, 0, 1.05f, 0.18f, 0.14f).rotZ(0.85));
            FluffyShapes.add(snores[i], "white_concrete", 0, -0.45f, 0, 0.8f, 0.18f, 0.14f);
        }
        fence = bone();
        FluffyShapes.candyFenceBox(fence, HALF, HALF);
    }

    @Override
    public Fence fence(int t) {
        return Fence.box(0, 0, HALF, HALF);
    }

    private int cycle() {
        return sleep + STIR + AWAKE;
    }

    @Override
    public int duration() {
        return stage.warn() + naps * cycle() + 24;
    }

    /** Ticks into the current nap, or -1 before the first and after the last. */
    private int in(int t) {
        int k = t - stage.warn();
        return k < 0 || k >= naps * cycle() ? -1 : k % cycle();
    }

    private boolean awake(int t) {
        int k = in(t);
        return k >= sleep + STIR;
    }

    private void roll(int t, int number) {
        float x = stage.actors.get(number % stage.actors.size()).pos.x;
        float z = stage.actors.get(number % stage.actors.size()).pos.z;
        float sx, sz;
        int side = stage.random.nextInt(3);
        float along = (stage.random.nextFloat() * 2 - 1) * (HALF - 1);
        if (side == 0) {
            sx = along;
            sz = HALF;
        } else {
            sx = side == 1 ? HALF : -HALF;
            sz = along;
        }
        float dx = x - sx, dz = z - sz, length = (float) Math.hypot(dx, dz);
        if (length < 1) {
            sx = -sx;
            sz = -sz;
            dx = x - sx;
            dz = z - sz;
            length = Math.max(1, (float) Math.hypot(dx, dz));
        }
        dx /= length;
        dz /= length;
        float far = 0;
        while (far < 30 && Math.abs(sx + dx * (far + 0.5f)) <= HALF + 0.1f && Math.abs(sz + dz * (far + 0.5f)) <= HALF + 0.1f) {
            far += 0.5f;
        }
        float speed = Math.min(0.4f, 0.28f * stage.speed());
        rolls.add(new Roll(t, sx, sz, dx * speed, dz * speed, Math.round(far / speed), number % 4));
        replan();
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        for (Roll roll : rolls) {
            int k = t - roll.from();
            // It sits and wobbles before it sets off
            if (k >= 14 && k <= 14 + roll.ticks()) {
                hits.add(new Hit.Circle(roll.x() + roll.dx() * (k - 14), roll.z() + roll.dz() * (k - 14),
                        0.85f * stage.size(), 0, 1.7f));
            }
        }
        if (awake(t)) hits.add(new Hit.Motion(0, 0, 14));
        return hits;
    }

    @Override
    protected void show(int t, Frame f) {
        int k = in(t);
        if (k >= 0 && balls > 0) {
            // All the yarn has stopped before the ears twitch
            int room = sleep - 14 - Math.round(20 / (0.28f * stage.speed()));
            int gap = Math.max(5, room / Math.max(1, balls - 1));
            if (k % gap == 0 && k / gap < balls && k <= Math.max(0, room)) roll(t, rolls.size());
        }

        boolean stirring = k >= sleep && k < sleep + STIR;
        boolean awake = awake(t);
        float rise = smooth(t / 20f);
        float drop = -5 * (1 - rise);
        float breathe = awake ? 0 : sin(t * 0.09) * 0.03f;
        f.bone(body).at(0, drop + breathe * 3, CAT).scale(1, 1 + breathe, 1);
        f.bone(chest).at(0, drop, CAT + breathe * 2);
        float lift = awake ? 1.5f : stirring ? smooth((k - sleep) / (float) STIR) * 0.7f : 0;
        float nod = awake ? 0 : stirring ? 0.15f : 0.35f;
        float hx = -3.1f, hy = 2.0f + lift + drop, hz = CAT + 1.6f;
        float look = awake ? (float) Math.atan2(stage.target.pos.x - hx, stage.target.pos.z - hz) : 0.25f;
        f.bone(head).at(hx, hy, hz).rotY(look).rotX(nod).rotZ(stirring ? sin(t * 1.4) * 0.07 : 0);
        Frame.State open = f.bone(eyes).at(hx, hy, hz).rotY(look).rotX(nod);
        if (awake) open.danger();
        else if (stirring) open.scale(1, 0.25f, 1);
        else open.hide();
        float swish = awake ? sin(t * 0.5) * 0.35f : stirring ? sin(t * 0.9) * 0.2f : sin(t * 0.05) * 0.1f;
        f.bone(tail).at(4.2f, drop, CAT + 0.4f).rotY(-swish);

        for (int i = 0; i < snores.length; i++) {
            float life = ((t + i * 16) % 48) / 48f;
            Frame.State z = f.bone(snores[i]).at(hx + 1 + life * 2 + i * 0.2f, hy + 2 + life * 3, hz)
                    .scale(0.4f + life);
            if (awake || stirring || rise < 1) z.hide();
        }

        int live = 0;
        for (int i = rolls.size() - 1; i >= 0 && live < yarn.length; i--) {
            Roll roll = rolls.get(i);
            int age = t - roll.from();
            if (age > 14 + roll.ticks() + 4) continue;
            Frame.State ball = f.bone(yarn[(i) % yarn.length]);
            live++;
            float gone = Math.max(0, age - 14);
            float x = roll.x() + roll.dx() * gone, z = roll.z() + roll.dz() * gone;
            float wobble = age < 14 ? sin(age * 1.3) * 0.15f : 0;
            ball.at(x + wobble, 0.85f * stage.size(), z).rotY((float) Math.atan2(roll.dx(), roll.dz())).rotX(gone * 0.33);
            if (age == 0) {
                f.sound("block.wool.place", x, 1, z, 3f, 0.6f);
                Vector3f end = new Vector3f(roll.x() + roll.dx() * roll.ticks(), 0, roll.z() + roll.dz() * roll.ticks());
                f.warn(new Hit.Lane(roll.x(), roll.z(), end.x, end.z, 1.7f * stage.size(), 0, 1.7f), 0xFF66AA);
            }
            if (age == 14) f.sound("block.wool.step", x, 1, z, 3f, 0.5f);
        }
        boolean[] used = new boolean[yarn.length];
        for (int i = rolls.size() - 1; i >= 0; i--) {
            Roll roll = rolls.get(i);
            if (t - roll.from() <= 14 + roll.ticks() + 4) used[i % yarn.length] = true;
        }
        for (int i = 0; i < yarn.length; i++) if (!used[i]) f.bone(yarn[i]).hide();

        if (k >= 0) {
            if (k == 2 && t < stage.warn() + 4) f.notice("Don't wake the cat...", 0xFFCC88);
            if (!awake && !stirring && k % 40 == 10) f.sound("entity.cat.purr", hx, 2, hz, 3f, 0.6f);
            if (k == sleep) {
                f.sound("entity.cat.purreow", hx, 2, hz, 3f, 0.7f);
                f.notice("Its ears twitch... FREEZE!", 0xFFDD33);
            }
            if (stirring && (k - sleep) % 8 == 4) f.sound("block.note_block.hat", 0, 2, 0, 2f, 1.4f);
            if (k == sleep + STIR) {
                f.sound("entity.cat.hiss", hx, 3, hz, 3f, 0.6f);
                f.notice("DON'T MOVE", 0xFF3333);
                f.particle("ELECTRIC_SPARK", hx, hy + 0.4f, hz + 2, 20, 1f);
            }
            if (awake && k % 4 == 0) {
                for (int i = 0; i < 16; i++) {
                    double a = i * Math.PI / 8 + t * 0.01;
                    f.dust(0xFF3333, (float) Math.sin(a) * (HALF - 0.5f), 0.2f, (float) Math.cos(a) * (HALF - 0.5f), 1, 0.1f, 1.5f);
                }
            }
            if (k == 0 && t > stage.warn() + 4) f.sound("entity.cat.purr", hx, 2, hz, 3f, 1f);
        }
        f.bone(fence).at(0, -1.4f * (1 - smooth(t / 10f)), 0);
    }
}
