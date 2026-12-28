package com.blockforge.chaoscraft.modes.tutorial.attacks.display;

import com.blockforge.chaoscraft.api.rig.*;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/**
 * A crazy golf green. The giant club lines up a bank shot at you, off the wooden cushions: read the
 * whole line it draws, corners and all, and stand clear of it.
 */
class CrazyGolf extends ToyZone {
    private static final float HALF = 7f;

    private Bone course, sails, flag;
    private Bone[] clubs, balls;
    private int putts, banks, each;
    private float speed, radius;
    private int[] swing;
    private final List<List<float[]>> paths = new ArrayList<>();

    @Override
    protected void build() {
        putts = Math.round(stage.option("putts"));
        banks = Math.round(stage.option("bounces"));
        each = Math.round(stage.option("balls"));
        speed = Math.max(0.28f, stage.option("ball-speed") * stage.speed());
        radius = 0.75f * stage.size();
        swing = new int[putts];
        int aim = beat(34, 26);
        int t = Math.max(8, stage.warn() - aim / 2) + aim;
        for (int i = 0; i < putts; i++) {
            swing[i] = t;
            paths.add(null);
            t += aim + (int) Math.ceil(length() / speed * 0.75f);
        }

        course = bone();
        course.add(Toy.box("green_wool", 0, 0.02f, 0, HALF * 2, 0.04f, HALF * 2));
        for (int k = -1; k <= 1; k += 2) {
            course.add(Toy.box("stripped_oak_log[axis=x]", 0, 0.3f, k * (HALF + 0.3f), HALF * 2 + 1.2f, 0.6f, 0.6f));
            course.add(Toy.box("stripped_oak_log[axis=z]", k * (HALF + 0.3f), 0.3f, 0, 0.6f, 0.59f, HALF * 2));
            for (int j = -1; j <= 1; j += 2) {
                course.add(Toy.box("red_concrete", k * (HALF + 0.3f), 0.7f, j * (HALF + 0.3f), 0.7f, 0.2f, 0.7f));
            }
        }
        Toy.disc(course, "black_concrete", 3.5f, 0.05f, 4.5f, 0.45f, 0.03f);
        // The windmill at the far end
        course.add(Toy.box("white_concrete", 0, 1.6f, HALF + 2, 2.0f, 3.2f, 1.6f));
        course.add(Toy.box("red_concrete", 0, 3.55f, HALF + 2, 2.4f, 0.7f, 2.0f));
        course.add(Toy.box("red_concrete", 0, 4.15f, HALF + 2, 1.4f, 0.5f, 1.2f));
        course.add(Toy.box("black_concrete", 0, 0.7f, HALF + 1.18f, 0.8f, 1.4f, 0.1f));
        sails = bone();
        for (int i = 0; i < 4; i++) {
            double a = Math.PI / 2 * i;
            sails.add(Toy.beam("stripped_dark_oak_log", 0, 0, 0, sin(a) * 2.6f, cos(a) * 2.6f, 0, 0.15f));
            sails.add(Toy.box("white_wool", sin(a) * 1.7f + cos(a) * 0.35f, cos(a) * 1.7f - sin(a) * 0.35f, 0, 0.6f, 1.7f, 0.08f).rotZ(-a));
        }
        flag = bone();
        flag.add(Toy.box("iron_block", 3.5f, 1.4f, 4.5f, 0.1f, 2.8f, 0.1f));
        flag.add(Toy.box("red_wool", 3.95f, 2.45f, 4.5f, 0.8f, 0.55f, 0.06f));
        clubs = new Bone[each];
        balls = new Bone[each];
        for (int b = 0; b < each; b++) {
            // The putter swings about its grip, striking toward +z
            Bone club = bone();
            club.add(Toy.beam("stripped_birch_log", 0, -0.2f, 0, 0, -3.4f, 0, 0.2f));
            club.add(Toy.box(b == 0 ? "iron_block" : "gold_block", 0.3f, -3.6f, 0, 1.3f, 0.5f, 0.6f));
            club.add(Toy.box("black_wool", 0, -0.2f, 0, 0.32f, 0.9f, 0.32f));
            clubs[b] = club;
            Bone ball = bone();
            Toy.ball(ball, b == 0 ? "white_concrete" : "yellow_concrete", 0, 0, 0, radius);
            ball.add(Toy.box("light_gray_concrete", 0, 0, 0, radius * 2.1f, 0.12f, 0.12f));
            balls[b] = ball;
        }
    }

    private float length() {
        return 15 + banks * 7;
    }

    @Override
    public Fence fence(int t) {
        return Fence.box(0, 0, HALF, HALF);
    }

    @Override
    public int duration() {
        return struck(putts - 1, each - 1) + (int) Math.ceil(length() / speed) + 20;
    }

    private int putt(int t) {
        int aim = beat(34, 26);
        int i = 0;
        while (i < putts - 1 && t >= swing[i + 1] - aim) i++;
        return i;
    }

    /** A ball aimed at a spot, by way of a cushion when bank shots are asked for. */
    private float[] shot(float px, float pz) {
        for (int attempt = 0; attempt < 40; attempt++) {
            float a = stage.random.nextFloat() * 6.28f;
            float away = 6 + stage.random.nextFloat() * 4;
            float x = px + sin(a) * away;
            float z = pz + cos(a) * away;
            if (Math.abs(x) > HALF - 1 || Math.abs(z) > HALF - 1) continue;
            float tx = px;
            float tz = pz;
            if (banks > 0) {
                // Aim at the reflection of the spot, so the ball reaches it off a cushion
                int wall = stage.random.nextInt(4);
                if (wall < 2) tx = 2 * (wall == 0 ? HALF : -HALF) - px;
                else tz = 2 * (wall == 2 ? HALF : -HALF) - pz;
            }
            float dx = tx - x;
            float dz = tz - z;
            float l = Math.max(0.1f, (float) Math.hypot(dx, dz));
            return new float[]{x, z, dx / l, dz / l};
        }
        return new float[]{px > 0 ? -6 : 6, pz, px > 0 ? 1 : -1, 0};
    }

    /** The line a ball follows, bouncing, as a list of corners {x, z, distance so far}. */
    private List<float[]> path(float[] shot) {
        List<float[]> corners = new ArrayList<>();
        float x = shot[0];
        float z = shot[1];
        float dx = shot[2];
        float dz = shot[3];
        float left = length();
        float gone = 0;
        corners.add(new float[]{x, z, 0});
        for (int bounce = 0; bounce <= banks && left > 0.1f; bounce++) {
            float tx = Math.abs(dx) < 1e-4f ? Float.MAX_VALUE : ((dx > 0 ? HALF : -HALF) - x) / dx;
            float tz = Math.abs(dz) < 1e-4f ? Float.MAX_VALUE : ((dz > 0 ? HALF : -HALF) - z) / dz;
            float go = Math.max(0, Math.min(left, Math.min(tx, tz)));
            x += dx * go;
            z += dz * go;
            gone += go;
            left -= go;
            corners.add(new float[]{x, z, gone});
            if (tx <= tz) dx = -dx;
            if (tz <= tx) dz = -dz;
        }
        return corners;
    }

    private static float[] along(List<float[]> corners, float distance) {
        for (int i = 1; i < corners.size(); i++) {
            float[] a = corners.get(i - 1);
            float[] b = corners.get(i);
            if (distance <= b[2]) {
                float u = b[2] - a[2] < 1e-4f ? 0 : (distance - a[2]) / (b[2] - a[2]);
                return new float[]{lerp(a[0], b[0], u), lerp(a[1], b[1], u)};
            }
        }
        return null;
    }

    private final List<List<float[]>> seconds = new ArrayList<>();

    private List<float[]> path(int putt, int ball) {
        if (ball == 0) return paths.get(putt);
        return seconds.size() > putt ? seconds.get(putt) : null;
    }

    /** The second ball is struck a little after the first. */
    private int struck(int putt, int ball) {
        return swing[putt] + ball * beat(18, 14);
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        for (int i = 0; i < putts; i++) {
            for (int b = 0; b < each; b++) {
                List<float[]> path = path(i, b);
                if (path == null || t < struck(i, b)) continue;
                float[] at = along(path, (t - struck(i, b)) * speed);
                if (at != null) hits.add(new Hit.Circle(at[0], at[1], radius + 0.1f, 0, 1.7f));
            }
        }
        return hits;
    }

    @Override
    protected void show(int t, Frame f) {
        float down = sunk(t);
        f.bone(course).at(0, -down * 0.3f, 0);
        f.bone(sails).at(0, 3.3f - down, HALF + 1.1f).rotZ(t * 0.05);
        f.bone(flag).at(0, -down, 0);
        int i = putt(t);
        int aim = beat(34, 26);
        if (t == swing[i] - aim) {
            Vector3f p = ahead(stage.target, aim / 3, leash(t));
            paths.set(i, path(shot(p.x, p.z)));
            while (seconds.size() <= i) seconds.add(null);
            if (each > 1) seconds.set(i, path(shot(p.x, p.z)));
            replan();
            f.sound("block.note_block.hat", paths.get(i).get(0)[0], 1, paths.get(i).get(0)[1], 3f, 1.2f);
        }
        for (int b = 0; b < each; b++) {
            List<float[]> path = path(i, b);
            if (path == null && i > 0) path = path(i - 1, b);
            int which = path(i, b) == null ? i - 1 : i;
            if (path == null) {
                hide(f, clubs[b], balls[b]);
                continue;
            }
            float[] first = path.get(0);
            float[] next = path.get(1);
            int hitAt = struck(which, b);
            float yaw = (float) Math.atan2(next[0] - first[0], next[1] - first[1]);
            float back = t < hitAt ? -1.1f * smooth(1 - (hitAt - t) / 14f) : lerp(-1.1f, 0.9f, (t - hitAt + 3) / 6f);
            if (t < hitAt + 16 && t >= hitAt - aim - b * 20) {
                f.bone(clubs[b]).at(first[0] - sin(yaw) * (radius + 0.3f), 3.9f - down, first[1] - cos(yaw) * (radius + 0.3f))
                        .rotY(yaw).rotX(-back);
            } else {
                hide(f, clubs[b]);
            }
            float[] at = t < hitAt ? first : along(path, (t - hitAt) * speed);
            if (at == null) hide(f, balls[b]);
            else f.bone(balls[b]).at(at[0], radius - down, at[1]).rotY(yaw).rotX(Math.max(0, t - hitAt) * speed / radius);
            if (t < hitAt && t % 4 == 0) {
                for (int k = 1; k < path.size(); k++) {
                    float[] a = path.get(k - 1);
                    float[] c = path.get(k);
                    f.warn(new Hit.Lane(a[0], a[1], c[0], c[1], radius * 2, 0, 1.7f), b == 0 ? 0xFF4030 : 0xFFD020);
                }
            }
            if (t == hitAt) {
                f.sound("block.wood.hit", first[0], 1, first[1], 3f, 1.6f);
                f.particle("CRIT", first[0], 0.8f, first[1], 20, 0.4f);
            }
            if (at != null && t > hitAt) {
                if (t % 3 == 0) f.particle("POOF", at[0], 0.2f, at[1], 1, 0.1f);
                for (int k = 1; k < path.size() - 1; k++) {
                    if (Math.hypot(at[0] - path.get(k)[0], at[1] - path.get(k)[1]) < speed * 0.6f) {
                        f.sound("block.wood.hit", at[0], 0.5f, at[1], 3f, 1f);
                        f.particle("CRIT", at[0], 0.6f, at[1], 10, 0.3f);
                    }
                }
            }
        }
        cheer(t, f);
    }

    @Override
    public int immunityTicks() {
        return 16;
    }
}
