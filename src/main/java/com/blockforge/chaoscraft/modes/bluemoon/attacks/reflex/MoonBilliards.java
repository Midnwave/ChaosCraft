package com.blockforge.chaoscraft.modes.bluemoon.attacks.reflex;

import com.blockforge.chaoscraft.api.rig.*;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

import static com.blockforge.chaoscraft.modes.bluemoon.attacks.display.MoonKit.*;

/**
 * You are standing on the table. A cue of ice lines up a small blue moon on you and strikes it, and it
 * rattles round the cushions. Its whole path is chalked before the stroke: read it and get off every leg.
 */
final class MoonBilliards extends Snap {
    private static final float HALF = 4.6f;
    private static final int LEGS = 7;

    private static final class Shot {
        int at, strikes, ends;
        final List<float[]> path = new ArrayList<>();
        boolean aimed;
    }

    private Shot[] shots;
    private float v, radius;
    private int bounces;
    private Bone table, ball, cue;
    private final Bone[] chalk = new Bone[LEGS];

    @Override
    protected void build() {
        v = clamp(0.55f * stage.speed(), 0.42f, 0.8f);
        radius = 0.5f * stage.size();
        bounces = Math.round(stage.option("bounces"));
        int lock = beat(stage.option("lock-ticks"), 13);
        shots = new Shot[Math.round(stage.option("shots"))];
        int t = stage.warn();
        float length = 8 + bounces * 6;
        for (int i = 0; i < shots.length; i++) {
            Shot shot = new Shot();
            shot.at = t;
            shot.strikes = t + lock;
            shot.ends = shot.strikes + Math.round(length / v);
            t = shot.ends + 6;
            shots[i] = shot;
        }
        table = bone();
        for (int k = 0; k < 4; k++) {
            float a = k * PI / 2;
            float x = sin(a) * (HALF + 0.75f), z = cos(a) * (HALF + 0.75f);
            table.add(box("blue_ice", sin(a) * (HALF + 0.45f), 0.25f, cos(a) * (HALF + 0.45f), HALF * 2 + 0.3f, 0.5f, 0.32f).rotY(a));
            table.add(box("spruce_planks", x, 0.3f, z, HALF * 2 + 1.8f, 0.6f, 0.34f).rotY(a));
        }
        for (int sx = -1; sx <= 1; sx += 2) {
            for (int sz = -1; sz <= 1; sz += 2) {
                table.add(box("black_concrete", sx * (HALF + 0.6f), 0.62f, sz * (HALF + 0.6f), 0.7f, 0.08f, 0.7f));
                table.add(box("gold_block", sx * (HALF + 0.95f), 0.4f, sz * (HALF + 0.95f), 0.3f, 0.8f, 0.3f));
            }
        }
        for (int k = 0; k < 4; k++) table.add(box("light_blue_stained_glass", 0, 0.01f + k * 0.002f, 0, HALF * 1.45f, 0.02f, HALF * 1.45f).rotY(PI * k / 8));
        ball = moon(bone(), "sea_lantern", "blue_ice", Math.max(0.35f, radius), 0, 0, 0);
        cue = bone();
        cue.add(box("stripped_dark_oak_log[axis=z]", 0, 0, -2.6f, 0.26f, 0.26f, 3.4f));
        cue.add(box("spruce_planks", 0, 0, -0.55f, 0.18f, 0.18f, 0.8f));
        cue.add(box("packed_ice", 0, 0, -0.08f, 0.22f, 0.22f, 0.18f));
        cue.add(box("gold_block", 0, 0, -4.4f, 0.34f, 0.34f, 0.3f));
        for (int i = 0; i < LEGS; i++) chalk[i] = link(bone(), "light_blue_stained_glass", 0.1f);
        rail(fence(0));
    }

    @Override
    public Fence fence(int t) {
        return Fence.box(0, 0, HALF - 0.4f, HALF - 0.4f);
    }

    @Override
    public int duration() {
        return shots[shots.length - 1].ends + 16;
    }

    /** Chalks the whole path of a shot: straight at you, then off the cushions. */
    private void aim(Shot shot) {
        float wall = HALF - radius * 0.5f;
        float px = clamp(tx(), -wall, wall), pz = clamp(tz(), -wall, wall);
        // Spotted somewhere along the cushions, well away from you
        float sx = 0, sz = 0;
        for (int tries = 0; tries < 30; tries++) {
            float along = (stage.random.nextFloat() * 2 - 1) * wall;
            int side = stage.random.nextInt(4);
            sx = side < 2 ? along : side == 2 ? wall : -wall;
            sz = side < 2 ? (side == 0 ? wall : -wall) : along;
            if (far(sx, sz, px, pz) > 5) break;
        }
        float gap = Math.max(0.1f, far(sx, sz, px, pz));
        float dx = (px - sx) / gap, dz = (pz - sz) / gap;
        float x = sx, z = sz;
        shot.path.add(new float[]{x, z});
        for (int leg = 0; leg <= bounces; leg++) {
            float toX = dx > 0 ? (wall - x) / dx : dx < 0 ? (-wall - x) / dx : 99;
            float toZ = dz > 0 ? (wall - z) / dz : dz < 0 ? (-wall - z) / dz : 99;
            float go = Math.max(0, Math.min(toX, toZ));
            x += dx * go;
            z += dz * go;
            shot.path.add(new float[]{x, z});
            if (toX <= toZ) dx = -dx;
            if (toZ <= toX) dz = -dz;
        }
    }

    private float[] roll(Shot shot, int t) {
        float left = v * Math.max(0, t - shot.strikes);
        for (int i = 1; i < shot.path.size(); i++) {
            float[] a = shot.path.get(i - 1), b = shot.path.get(i);
            float leg = far(a[0], a[1], b[0], b[1]);
            if (left <= leg) {
                float u = leg < 0.001f ? 0 : left / leg;
                return new float[]{lerp(a[0], b[0], u), lerp(a[1], b[1], u)};
            }
            left -= leg;
        }
        return null;
    }

    @Override
    protected void play(int t, Frame f) {
        on(f, table).at(0, -1 * (1 - smooth(t / 14f)), 0);
        Shot shot = null;
        for (Shot one : shots) {
            if (t >= one.at) shot = one;
        }
        if (shot == null) return;
        if (!shot.aimed) {
            shot.aimed = true;
            aim(shot);
            Shot self = shot;
            float total = 0;
            for (int i = 1; i < shot.path.size(); i++) total += far(shot.path.get(i - 1)[0], shot.path.get(i - 1)[1], shot.path.get(i)[0], shot.path.get(i)[1]);
            float[] a = shot.path.get(0), b = shot.path.get(1);
            sweep(shot.at, shot.strikes, Math.min(shot.ends - shot.strikes, (int) (total / v) + 1),
                    new Hit.Lane(a[0], a[1], b[0], b[1], radius * 2, 0, 1.8f), at -> {
                        float[] p = roll(self, at);
                        if (p == null) p = self.path.getLast();
                        return new Hit.Circle(p[0], p[1], radius, 0, 1.8f);
                    });
        }
        float[] start = shot.path.get(0), second = shot.path.get(1);
        float yaw = heading(second[0] - start[0], second[1] - start[1]);
        if (t < shot.strikes) {
            for (int i = 1; i < shot.path.size() && i <= LEGS; i++) {
                float[] a = shot.path.get(i - 1), b = shot.path.get(i);
                stretch(f.bone(chalk[i - 1]), a[0], 0.14f, a[1], b[0], 0.14f, b[1]);
                if (t % 4 == 0 && i > 1) f.warn(new Hit.Lane(a[0], a[1], b[0], b[1], radius * 2, 0, 1.8f), warningColour());
            }
            float u = (t - shot.at) / (float) (shot.strikes - shot.at);
            float draw = u < 0.8f ? smooth(u / 0.8f) * 1.6f : lerp(1.6f, 0, (u - 0.8f) / 0.2f);
            float back = radius + draw;
            on(f, ball).at(start[0], radius + (1 - smooth(u * 3)) * 3, start[1]);
            on(f, cue).at(start[0] - sin(yaw) * back, radius + 0.2f, start[1] - cos(yaw) * back).rotY(yaw).rotX(0.08);
            if (t == shot.at) f.sound("block.note_block.hat", start[0], 1, start[1], 2.5f, 0.7f);
        } else {
            float[] p = roll(shot, t);
            if (p == null) return;
            float rolled = v * (t - shot.strikes);
            float[] next = roll(shot, t + 1);
            Vector3f way = next == null ? new Vector3f(1, 0, 0) : new Vector3f(next[1] - p[1], 0, p[0] - next[0]);
            if (way.lengthSquared() < 1e-5f) way.set(1, 0, 0);
            on(f, ball).at(p[0], Math.max(0.35f, radius), p[1]).rot.rotateAxis(rolled / Math.max(0.35f, radius), way.normalize());
            f.particle("SNOWFLAKE", p[0], 0.2f, p[1], 3, 0.2f);
            f.particle("END_ROD", p[0], radius, p[1], 1, 0.15f);
            if (t == shot.strikes) f.sound("block.anvil.land", p[0], 1, p[1], 1.2f, 1.8f);
            // A click off each cushion
            float total = 0;
            for (int i = 1; i < shot.path.size() - 1; i++) {
                total += far(shot.path.get(i - 1)[0], shot.path.get(i - 1)[1], shot.path.get(i)[0], shot.path.get(i)[1]);
                if (rolled >= total && rolled - v < total) f.sound("block.amethyst_block.chime", p[0], 0.5f, p[1], 3, 1.2f);
            }
        }
    }
}
