package com.blockforge.chaoscraft.modes.freezingice.attacks.reflex;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

import static com.blockforge.chaoscraft.modes.freezingice.attacks.display.IceShapes.*;

/**
 * A walled rink and one black puck. Wherever it fetches up against the boards a phantom stick is
 * waiting to slap it back at you, a little harder every time.
 */
final class RinkRicochet extends Reflex {
    private static final float WALL = 6, PUCK = 0.65f;

    private int windup;
    private int[] start, travel;
    private float[] speed;
    private float[][] from, to;
    private Bone puck, stick;

    @Override
    protected float yard() {
        return WALL;
    }

    @Override
    public Fence fence(int t) {
        return Fence.box(0, 0, WALL, WALL);
    }

    @Override
    protected void edge(Bone bone) {
        for (int side = -1; side <= 1; side += 2) {
            box(bone, "spruce_planks", 0, 0.45f, side * (WALL + 0.55f), WALL * 2 + 1.5f, 0.9f, 0.3f);
            box(bone, "spruce_planks", side * (WALL + 0.55f), 0.45f, 0, 0.3f, 0.9f, WALL * 2 + 0.8f);
            box(bone, "red_concrete", 0, 0.98f, side * (WALL + 0.55f), WALL * 2 + 1.5f, 0.16f, 0.34f);
            box(bone, "red_concrete", side * (WALL + 0.55f), 0.98f, 0, 0.34f, 0.16f, WALL * 2 + 0.8f);
            for (int other = -1; other <= 1; other += 2) {
                box(bone, "packed_ice", side * (WALL + 0.6f), 1.1f, other * (WALL + 0.6f), 0.6f, 2.2f, 0.6f);
            }
        }
    }

    @Override
    protected void make() {
        int n = count("bounces");
        float ramp = stage.option("ramp");
        windup = paced(stage.option("windup"), 9);
        start = new int[n];
        travel = new int[n];
        speed = new float[n];
        from = new float[n + 1][];
        to = new float[n][];
        from[0] = new float[]{0, WALL};
        int at = stage.warn();
        for (int i = 0; i < n; i++) {
            speed[i] = clamp((0.42f + i * ramp) * stage.speed(), 0.4f, 0.75f);
            start[i] = at;
            // Long enough for the longest way across
            travel[i] = (int) Math.ceil(17 / speed[i]);
            at += windup + travel[i];
        }
        puck = bone();
        disc(puck, "black_concrete", PUCK, 0.4f, 0.24f, 4);
        disc(puck, "blue_ice", PUCK * 0.55f, 0.06f, 0.46f, 3);
        stick = bone();
        beam(stick, "spruce_log", 0, 3.4f, -2.0f, 0, 0.35f, -0.35f, 0.24f);
        box(stick, "black_concrete", 0.5f, 0.35f, -0.3f, 1.4f, 0.55f, 0.22f);
        box(stick, "white_wool", 0, 2.7f, -1.62f, 0.34f, 0.6f, 0.34f).rotX(0.5);
    }

    @Override
    public int duration() {
        int last = start.length - 1;
        return start[last] + windup + travel[last] + 10;
    }

    private void aimShot(int i) {
        Actor prey = stage.actors.get(i % stage.actors.size());
        float[] a = from[i];
        // Someone pressed against the boards counts as just inside them
        float dx = clamp(prey.pos.x, 0.1f - WALL, WALL - 0.1f) - a[0];
        float dz = clamp(prey.pos.z, 0.1f - WALL, WALL - 0.1f) - a[1];
        if (Math.hypot(dx, dz) < 0.5) {
            dx = -a[0];
            dz = -a[1];
        }
        float length = (float) Math.hypot(dx, dz);
        dx /= length;
        dz /= length;
        float tx = Math.abs(dx) < 1e-4f ? 99 : (Math.signum(dx) * WALL - a[0]) / dx;
        float tz = Math.abs(dz) < 1e-4f ? 99 : (Math.signum(dz) * WALL - a[1]) / dz;
        float run = Math.max(0, Math.min(tx, tz));
        to[i] = new float[]{a[0] + dx * run, a[1] + dz * run};
        from[i + 1] = to[i];
    }

    private float[] at(int i, int t) {
        float length = distance(from[i][0], from[i][1], to[i][0], to[i][1]);
        float k = length < 0.01f ? 1 : clamp01((t - start[i] - windup) * speed[i] / length);
        return new float[]{lerp(from[i][0], to[i][0], k), lerp(from[i][1], to[i][1], k)};
    }

    private boolean moving(int i, int t) {
        return to[i] != null && t >= start[i] + windup
                && (t - start[i] - windup) * speed[i] <= distance(from[i][0], from[i][1], to[i][0], to[i][1]);
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        for (int i = 0; i < start.length; i++) {
            if (!moving(i, t)) continue;
            float[] p = at(i, t);
            hits.add(new Hit.Circle(p[0], p[1], PUCK, 0, 0.6f));
        }
        return hits;
    }

    @Override
    protected void pose(int t, Frame f) {
        int now = -1;
        for (int i = 0; i < start.length; i++) {
            if (t == start[i]) {
                aimShot(i);
                replan();
                f.sound("block.iron_trapdoor.open", from[i][0], 1, from[i][1], 3f, 1.4f);
            }
            if (t >= start[i]) now = i;
        }
        Frame.State disk = f.bone(puck);
        Frame.State club = f.bone(stick);
        if (now < 0) {
            disk.at(from[0][0], -0.6f * (1 - smooth(t / 14f)), from[0][1]);
            club.hide();
            return;
        }
        float[] p = at(now, t);
        disk.at(p[0], 0, p[1]).rotY(t * 0.4f);
        int u = t - start[now];
        float yaw = heading(to[now][0] - from[now][0], to[now][1] - from[now][1]);
        if (u < windup + 6) {
            float swing = u < windup - 4 ? -0.9f * smooth(u / 6f) : lerp(-0.9f, 0.5f, clamp01((u - windup + 4) / 4f));
            club.at(from[now][0], 0, from[now][1]).rotY(yaw).rotX(-swing);
        } else {
            club.hide();
        }
        if (u < windup) {
            f.warn(new Hit.Lane(from[now][0], from[now][1], to[now][0], to[now][1], PUCK * 2, 0, 0.6f), 0xFF4030);
        }
        if (u == windup) {
            f.sound("block.wood.hit", from[now][0], 0.5f, from[now][1], 4f, 0.6f);
            f.sound("block.note_block.basedrum", from[now][0], 0.5f, from[now][1], 4f, 1.6f);
            f.particle("CRIT", from[now][0], 0.5f, from[now][1], 16, 0.4f);
        }
        if (moving(now, t)) {
            f.particle("SNOWFLAKE", p[0], 0.2f, p[1], 3, 0.3f);
            if (t % 5 == 0) f.sound("block.grindstone.use", p[0], 0.3f, p[1], 1.2f, 1.6f);
        }
    }
}
