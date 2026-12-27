package com.blockforge.chaoscraft.modes.corruption.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

/**
 * The world unloads. Only one small chunk stays real, and it drifts. Now and then it seems to split in
 * two: the copy flickers, the real one does not.
 */
public class LastChunk extends Planned {
    private static final float YARD = 10;

    private Bone chunk, copy;
    private Bone[] debris;
    private float[][] path;
    private float half;
    private final List<Integer> splits = new ArrayList<>();
    private final List<float[]> ways = new ArrayList<>();

    @Override
    protected void build() {
        int active = Math.round(stage.option("active-ticks"));
        int fakes = Math.round(stage.option("copies"));
        half = 2.1f * stage.size();
        float speed = 0.095f * stage.speed();
        int length = stage.warn() + active + 8;
        path = new float[length][2];
        double a = stage.random.nextDouble() * Math.PI * 2;
        float x = stage.target.pos.x + sin(a) * 4.2f, z = stage.target.pos.z + cos(a) * 4.2f;
        float[] goal = {x, z};
        for (int t = 0; t < length; t++) {
            if (t > stage.warn() + 16) {
                if (Math.hypot(goal[0] - x, goal[1] - z) < 0.4f) {
                    double g = stage.random.nextDouble() * Math.PI * 2;
                    float r = 3 + stage.random.nextFloat() * 4;
                    goal = new float[]{sin(g) * r, cos(g) * r};
                }
                float d = (float) Math.hypot(goal[0] - x, goal[1] - z);
                x += (goal[0] - x) / d * speed;
                z += (goal[1] - z) / d * speed;
            }
            path[t][0] = x;
            path[t][1] = z;
        }
        for (int i = 0; i < fakes; i++) {
            int at = stage.warn() + 40 + i * Math.max(50, (active - 60) / Math.max(1, fakes));
            if (at + 40 >= length) break;
            splits.add(at);
            double g = stage.random.nextDouble() * Math.PI * 2;
            ways.add(new float[]{sin(g), cos(g)});
        }
        float w = 2 * YARD + 4;
        for (int t = stage.warn(); t < stage.warn() + active; t++) {
            float px = path[t][0], pz = path[t][1];
            float left = px - half + 0.0f, right = px + half, back = pz - half, front = pz + half;
            plan(t, 1,
                    new Hit.Rect((left - w) / 2, 0, (left + w) / 2, w, 0, 0, 3),
                    new Hit.Rect((right + w) / 2, 0, (w - right) / 2, w, 0, 0, 3),
                    new Hit.Rect(px, (back - w) / 2, half, (back + w) / 2, 0, 0, 3),
                    new Hit.Rect(px, (front + w) / 2, half, (w - front) / 2, 0, 0, 3));
        }
        chunk = platform("purpur_block", "end_stone_bricks", "sea_lantern");
        copy = platform("magenta_stained_glass", "purple_stained_glass", "glass");
        debris = new Bone[14];
        for (int i = 0; i < debris.length; i++) {
            debris[i] = bone();
            Glitch.missing(debris[i], 0, 0, 0, 0.7f + (i % 3) * 0.3f);
        }
        yard(Fence.circle(0, 0, YARD));
    }

    private Bone platform(String floor, String edge, String post) {
        Bone b = bone();
        for (int i = -1; i <= 1; i++) {
            for (int k = -1; k <= 1; k++) {
                b.add(Glitch.box((i + k) % 2 == 0 ? floor : edge, i * half * 2 / 3, 0.04f, k * half * 2 / 3,
                        half * 2 / 3 - 0.06f, 0.08f, half * 2 / 3 - 0.06f));
            }
        }
        for (int i = -1; i <= 1; i += 2) {
            for (int k = -1; k <= 1; k += 2) {
                b.add(Glitch.box(edge, i * half, 0.9f, k * half, 0.28f, 1.8f, 0.28f));
                b.add(Glitch.box(post, i * half, 2, k * half, 0.42f, 0.42f, 0.42f));
            }
            b.add(Glitch.box(post, i * half, 0.14f, 0, 0.16f, 0.12f, half * 2));
            b.add(Glitch.box(post, 0, 0.14f, i * half, half * 2, 0.12f, 0.16f));
        }
        return b;
    }

    @Override
    public int duration() {
        return path.length;
    }

    @Override
    protected void paint(int t, Frame f) {
        int i = Math.min(path.length - 1, t);
        float x = path[i][0], z = path[i][1];
        float grow = smooth(t / 14f);
        Glitch.pose(f, chunk).at(x, 0, z).scale(grow, 1, grow);
        f.bone(copy).hide();
        for (int n = 0; n < splits.size(); n++) {
            int since = t - splits.get(n);
            if (since < 0 || since > 40) continue;
            if (since % 5 != 0 && since % 5 != 1 || since < 6) {
                Glitch.pose(f, copy).at(x + ways.get(n)[0] * since * 0.16f, since % 3 == 0 ? 0.12f : 0.02f,
                        z + ways.get(n)[1] * since * 0.16f);
            }
            if (since == 0) {
                f.sound("entity.illusioner.mirror_move", x, 1, z, 3f, 0.7f);
                f.notice("THE CHUNK IS COPIED", Glitch.MAGENTA);
            }
        }
        for (int k = 0; k < debris.length; k++) {
            double a = k * 2.4 + t * 0.012 * (k % 2 == 0 ? 1 : -1);
            float r = 4 + (k * 37 % 60) / 10f;
            float cx = sin(a) * r, cz = cos(a) * r;
            boolean away = Math.abs(cx - x) > half + 0.8f || Math.abs(cz - z) > half + 0.8f;
            float up = t < stage.warn() ? -2 : ((t + k * 23) % 70) / 12f;
            if (away && t >= stage.warn()) Glitch.pose(f, debris[k]).at(cx, up, cz).rotX(t * 0.07 + k).rotY(t * 0.05);
            else f.bone(debris[k]).hide();
        }
        if (t == 2) f.notice("STAY ON THE LAST LOADED CHUNK", Glitch.CYAN);
        if (t == stage.warn() - 12) f.sound("block.respawn_anchor.deplete", x, 1, z, 3f, 0.6f);
        if (t >= stage.warn() && t % 3 == 0) {
            for (int k = 0; k < 10; k++) {
                double a = stage.random.nextDouble() * Math.PI * 2;
                float r = (float) Math.sqrt(stage.random.nextDouble()) * YARD;
                float px = sin(a) * r, pz = cos(a) * r;
                if (Math.abs(px - x) > half || Math.abs(pz - z) > half) {
                    f.particle("REVERSE_PORTAL", px, 0.3f, pz, 3, 0.4f);
                }
            }
        }
        if (t % 30 == 0) f.sound("block.conduit.ambient", x, 1, z, 2f, 1.4f);
    }

    @Override
    protected int warningColour() {
        return Glitch.WHITE;
    }
}
