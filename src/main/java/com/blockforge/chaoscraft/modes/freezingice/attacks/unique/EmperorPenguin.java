package com.blockforge.chaoscraft.modes.freezingice.attacks.unique;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.freezingice.attacks.display.FrostJob;

import java.util.ArrayList;
import java.util.List;

import static com.blockforge.chaoscraft.modes.freezingice.attacks.display.IceShapes.*;

/**
 * A mother emperor the height of a house waddles toward whoever is coldest and turns her back to the storm.
 * The only warmth is pressed against her belly, on the side the wind cannot reach, and the more of you that
 * huddle there the warmer it is.
 */
public class EmperorPenguin extends FrostJob {
    private int gusts, gap, lived, planned = -1;
    /** Where she comes to rest for each gust: x, z and the way the wind blows, as a heading. */
    private final List<float[]> stops = new ArrayList<>();
    private final List<float[]> lumps = new ArrayList<>();
    private Bone body, head, wingL, wingR, chick, lump;
    private final Bone[] flags = new Bone[4];

    @Override
    protected void make() {
        gusts = Math.round(stage.option("gusts"));
        gap = Math.max(70, Math.round(stage.option("gust-gap") / stage.speed()));
        body = bone();
        box(body, "black_concrete", 0, 1.7f, -0.25f, 1.9f, 2.6f, 1.2f);
        box(body, "black_concrete", 0, 1.7f, -0.25f, 1.6f, 2.8f, 1.5f).rotY(Math.PI / 8);
        box(body, "white_concrete", 0, 1.5f, 0.42f, 1.45f, 2.1f, 0.5f);
        box(body, "white_wool", 0, 1.3f, 0.6f, 1.0f, 1.6f, 0.3f);
        box(body, "yellow_concrete", 0, 2.55f, 0.52f, 1.1f, 0.35f, 0.3f);
        for (int side = -1; side <= 1; side += 2) {
            box(body, "orange_concrete", side * 0.5f, 0.15f, 0.45f, 0.55f, 0.3f, 1.0f).rotY(side * 0.3);
        }
        head = bone();
        box(head, "black_concrete", 0, 0, 0, 1.15f, 1.0f, 1.05f);
        box(head, "black_concrete", 0, 0.5f, -0.05f, 0.85f, 0.35f, 0.8f);
        box(head, "orange_concrete", 0.45f, -0.05f, 0.25f, 0.28f, 0.4f, 0.4f);
        box(head, "orange_concrete", -0.45f, -0.05f, 0.25f, 0.28f, 0.4f, 0.4f);
        box(head, "black_concrete", 0, -0.02f, 0.75f, 0.35f, 0.26f, 0.6f);
        box(head, "orange_concrete", 0, -0.14f, 0.95f, 0.18f, 0.12f, 0.6f);
        for (int side = -1; side <= 1; side += 2) box(head, "white_concrete", side * 0.33f, 0.18f, 0.52f, 0.2f, 0.2f, 0.06f);
        wingL = bone();
        box(wingL, "black_concrete", 0.12f, -0.8f, 0, 0.24f, 1.7f, 0.75f);
        box(wingL, "gray_concrete", 0.2f, -1.55f, 0, 0.18f, 0.5f, 0.5f);
        wingR = bone();
        box(wingR, "black_concrete", -0.12f, -0.8f, 0, 0.24f, 1.7f, 0.75f);
        box(wingR, "gray_concrete", -0.2f, -1.55f, 0, 0.18f, 0.5f, 0.5f);
        chick = bone();
        box(chick, "light_gray_wool", 0, 0.4f, 0, 0.55f, 0.8f, 0.5f);
        box(chick, "black_concrete", 0, 0.95f, 0, 0.42f, 0.38f, 0.4f);
        box(chick, "white_concrete", 0, 0.92f, 0.19f, 0.3f, 0.22f, 0.06f);
        box(chick, "orange_concrete", 0, 0.88f, 0.28f, 0.12f, 0.08f, 0.16f);
        for (int i = 0; i < flags.length; i++) {
            Bone flag = flags[i] = bone();
            beam(flag, "spruce_log", 0, 0, 0, 0, 3.4f, 0, 0.18f);
            box(flag, "red_wool", 0, 3.0f, 0.65f, 0.08f, 0.55f, 1.2f);
        }
        lump = bone();
        orb(lump, "snow_block", 0, 0, 0, 0.6f);
    }

    @Override
    protected int window() {
        return Math.round(((gusts + 1) * gap + 30) * stage.speed());
    }

    @Override
    protected String task() {
        return "Press into the lee of her belly before each blast";
    }

    @Override
    protected float yardRadius() {
        return 14;
    }

    private int gustAt(int i) {
        return stage.warn() + (i + 1) * gap;
    }

    private int next(int t) {
        for (int i = 0; i < gusts + 2; i++) if (t <= gustAt(i)) return i;
        return gusts + 1;
    }

    /** Decides where she will stop: on the far side of the coldest from where the wind will come. */
    private void plan(int i) {
        Actor coldest = ColdKit.coldest(stage);
        float a = (float) (stage.random.nextDouble() * Math.PI * 2);
        float wx = coldest.pos.x + sin(a) * 3.6f, wz = coldest.pos.z + cos(a) * 3.6f;
        float out = length(wx, wz);
        if (out > 7) {
            wx *= 7 / out;
            wz *= 7 / out;
        }
        float wind = heading(wx - coldest.pos.x, wz - coldest.pos.z) + (stage.random.nextFloat() - 0.5f) * 0.6f;
        stops.add(new float[]{wx, wz, wind});
    }

    private boolean sheltered(int i, float x, float z) {
        float[] stop = stops.get(Math.min(i, stops.size() - 1));
        float dx = x - stop[0], dz = z - stop[1];
        float d = length(dx, dz);
        return d >= 0.7f && d <= 3.4f && Math.abs(wrap(heading(dx, dz) - stop[2])) <= 1.15f;
    }

    @Override
    protected List<Hit> hazards(int t) {
        List<Hit> zones = new ArrayList<>();
        for (float[] drop : lumps) {
            if (t >= drop[2] && t < drop[2] + 3) zones.add(new Hit.Circle(drop[0], drop[1], 1.3f, 0, 3));
        }
        return zones;
    }

    @Override
    protected void work(int t, Frame f) {
        int i = next(t);
        int left = gustAt(i) - t;
        if (t >= stage.warn() && (t - stage.warn()) % 24 == 0 && left > 56) {
            Actor prey = stage.actors.get(lumps.size() % stage.actors.size());
            lumps.add(new float[]{prey.pos.x, prey.pos.z, t + 32});
            replan();
        }
        if (t != gustAt(i) || i >= stops.size()) return;
        int huddled = 0;
        for (Actor actor : stage.actors) if (sheltered(i, actor.pos.x, actor.pos.z)) huddled++;
        for (Actor actor : stage.actors) {
            if (sheltered(i, actor.pos.x, actor.pos.z)) {
                ColdKit.warm(f, actor, huddled > 1 ? 10 : 6);
                f.particle("HEART", actor.pos.x, 2.2f, actor.pos.z, 3, 0.3f);
            } else {
                ColdKit.bite(f, actor);
                ColdKit.freeze(f, actor, 8);
            }
        }
        if (huddled == stage.actors.size()) lived++;
    }

    @Override
    protected boolean done() {
        return lived >= gusts;
    }

    @Override
    protected void pose(int t, Frame f) {
        int i = next(t);
        while (planned < i) plan(++planned);
        float[] stop = stops.get(i);
        float[] was = i == 0 ? new float[]{stop[0], stop[1], stop[2]} : stops.get(i - 1);
        int since = t - (i == 0 ? 0 : gustAt(i - 1));
        float walk = i == 0 ? 1 : smooth(since / 32f);
        float x = lerp(was[0], stop[0], walk), z = lerp(was[1], stop[1], walk);
        float facing = was[2] + wrap(stop[2] - was[2]) * smooth(since / 20f);
        boolean walking = walk < 0.98f && i > 0;
        float waddle = walking ? sin(t * 0.6) * 0.14f : sin(t * 0.08) * 0.03f;
        float down = -4.5f * (1 - smooth(t / 24f));
        f.bone(body).at(x, down, z).rotY(facing).rotZ(waddle);
        f.bone(head).at(x + sin(facing) * 0.15f - cos(facing) * waddle * 2.4f, down + 3.5f,
                z + cos(facing) * 0.15f + sin(facing) * waddle * 2.4f).rotY(facing).rotX(0.15 + 0.1 * sin(t * 0.07));
        float side = 1.05f;
        float flap = 0.25f + (walking ? 0.3f * Math.abs(sin(t * 0.6)) : 0.05f * sin(t * 0.1));
        f.bone(wingL).at(x + cos(facing) * side, down + 2.7f, z - sin(facing) * side).rotY(facing).rotZ(flap);
        f.bone(wingR).at(x - cos(facing) * side, down + 2.7f, z + sin(facing) * side).rotY(facing).rotZ(-flap);
        f.bone(chick).at(x + sin(facing) * 1.15f, down, z + cos(facing) * 1.15f).rotY(facing).rotZ(-waddle * 2);
        if (walking && t % 8 == 0) f.sound("block.snow.place", x, 0.3f, z, 3f, 0.6f);
        for (int k = 0; k < flags.length; k++) {
            float[] at = around(k, flags.length, 12.5f, 0.78f);
            f.bone(flags[k]).at(at[0], down, at[1]).rotY(stop[2] + 0.12f * sin(t * 0.8 + k));
        }

        int left = gustAt(i) - t;
        if (!succeeded()) {
            float dx = sin(stop[2]), dz = cos(stop[2]);
            if (left >= 0 && left < 40 && t % 2 == 0) {
                // The wall of wind, coming from upwind
                float d = -13 * left / 40f - 1.5f;
                for (int k = -5; k <= 5; k++) {
                    float wx = x + dx * d + dz * k * 2.0f, wz = z + dz * d - dx * k * 2.0f;
                    f.particle("CLOUD", wx, 0.9f, wz, 3, 0.5f);
                    frost(f, wx, 1.8f, wz, 4, 0.7f);
                }
            }
            if (left % 10 == 0 && left > 0 && left <= 40) f.sound("block.note_block.bass", x, 3, z, 4f, 0.6f);
            if (left == 0) {
                f.sound("entity.breeze.wind_burst", x, 2, z, 5f, 0.4f);
                f.sound("item.elytra.flying", x, 2, z, 2f, 1.6f);
                for (int k = -3; k <= 3; k++) frost(f, x + dx * 5 + dz * k * 2.5f, 1, z + dz * 5 - dx * k * 2.5f, 14, 1.5f);
            }
            if (t % 6 == 0) {
                for (int k = 1; k <= 3; k++) {
                    f.dust(0xFFD080, x + dx * k * 0.95f, 0.2f, z + dz * k * 0.95f, 4, 0.5f, 1.3f);
                }
            }
        }
        float[] drop = lumps.isEmpty() ? null : lumps.getLast();
        int due = drop == null ? 99 : (int) drop[2] - t;
        if (drop == null || due < -4 || succeeded()) f.bone(lump).hide();
        else {
            float u = clamp01(due / 32f);
            f.bone(lump).at(drop[0], 0.5f + 9 * u * u, drop[1]).rotX(t * 0.3);
            if (due == 0) shatter(f, drop[0], 0.5f, drop[1]);
        }
    }

    @Override
    protected Coach wish(int t, Actor me) {
        if (stops.isEmpty()) return Coach.NONE;
        float[] stop = stops.get(Math.min(next(t), stops.size() - 1));
        int k = ColdKit.index(stage, me);
        float a = stop[2] + (k == 0 ? 0 : (k % 2 == 1 ? 0.55f : -0.55f));
        return Coach.run(stop[0] + sin(a) * 2.1f, stop[1] + cos(a) * 2.1f, "Get into her lee");
    }
}
