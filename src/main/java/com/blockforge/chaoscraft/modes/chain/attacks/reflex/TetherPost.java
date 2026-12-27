package com.blockforge.chaoscraft.modes.chain.attacks.reflex;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

/**
 * A spiked ball winds round a whipping post on its chain, tighter and tighter, then unwinds. The chain sweeps
 * at neck height, so duck it inside the ball's path, and step across that path while the ball is elsewhere.
 */
public class TetherPost extends Reflex {
    private static final float POST = 3.2f, WIDE = 5.2f, TIGHT = 1.5f;

    private int half, halves, way;
    private float[] angle, radius;
    private float ball;
    private Bone post, weight;
    private Bone[] chain;

    @Override
    protected void build() {
        halves = Math.round(stage.option("windings"));
        half = beat(120, 90);
        way = stage.random.nextBoolean() ? 1 : -1;
        ball = 0.6f * clampSize(0.8f, 1.25f);
        float pace = Math.min(0.42f, stage.option("ball-speed") * stage.speed());
        // One lap at full stretch before it begins to wind in
        int lap = (int) Math.ceil(Math.PI * 2 * WIDE / pace);
        int total = stage.warn() + lap + halves * half + 20;
        angle = new float[total];
        radius = new float[total];
        // It starts on the far side of the post from you
        double a = 0;
        for (int t = 0; t < total; t++) {
            float u = Math.max(0, t - stage.warn() - lap) / (float) half;
            int h = (int) u;
            float v = u - h;
            if (h >= halves) {
                h = halves - 1;
                v = 1;
            }
            radius[t] = h % 2 == 0 ? lerp(WIDE, TIGHT, v) : lerp(TIGHT, WIDE, v);
            if (t >= stage.warn()) a += way * pace / radius[t];
            angle[t] = (float) a;
        }
        post = bone();
        Gear.post(post, "stripped_dark_oak_log", 0, POST, 3.0f, 0.55f);
        Gear.ring(post, "iron_block", 0.42f, 10, 0.12f, 0.2f, 1.0f);
        post.parts.subList(post.parts.size() - 10, post.parts.size()).forEach(p -> p.center.z += POST);
        weight = bone();
        Gear.spikedBall(weight, ball * 1.15f);
        chain = rope(10, 0.5f);
        rail(fence(0));
    }

    @Override
    public Fence fence(int t) {
        return Fence.circle(0, POST, 5.5f);
    }

    @Override
    public int duration() {
        return angle.length;
    }

    private float ballX(int t) {
        return sin(angle[t]) * radius[t];
    }

    private float ballZ(int t) {
        return POST + cos(angle[t]) * radius[t];
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        float x = ballX(t), z = ballZ(t);
        hits.add(new Hit.Circle(x, z, ball, 0, 2.4f));
        float from = 0.4f / radius[t];
        hits.add(new Hit.Lane(x * from, POST + (z - POST) * from, x, z, 0.2f, 1.62f, 2.1f));
        return hits;
    }

    @Override
    protected void show(int t, Frame f) {
        blank(f);
        float rise = smooth(t / 14f);
        put(f, post, 0, -3 * (1 - rise), 0);
        float x = ballX(t), z = ballZ(t);
        float y = 1.0f + 0.12f * sin(t * 0.5) + 6 * (1 - smooth(t / (float) stage.warn()));
        put(f, weight, x, y, z).rotY(-angle[t] * 3);
        stretch(f, chain, 0, 2.0f, POST, x, y + 0.85f, z);
        if (t % 2 == 0 && t >= stage.warn()) f.particle("CRIT", x, y, z, 3, 0.3f);
        if (t % 5 == 0) f.sound("block.chain.step", x, 1.5f, z, 1.5f, 0.6f + 1.2f / radius[t]);
        // The ball whistles each time it crosses in front of the post
        if (t > stage.warn() && Math.floor(angle[t] / Math.PI) != Math.floor(angle[t - 1] / Math.PI)) {
            f.sound("entity.player.attack.sweep", x, 1, z, 2.5f, 0.7f);
        }
        int since = t - (angle.length - 20 - halves * half);
        if (since >= 0 && since % half == 0 && since / half < halves) {
            f.sound("block.tripwire.click_on", 0, 2, POST, 3f, 0.6f);
            f.sound("block.grindstone.use", 0, 2, POST, 3f, 0.7f);
        }
        if (t < stage.warn() && t % 4 == 0) {
            f.warn(new Hit.Ring(0, POST, WIDE, 0.4f, 0, 0.5f), 0xFF4030);
        }
    }

    @Override
    public int immunityTicks() {
        return 16;
    }
}
