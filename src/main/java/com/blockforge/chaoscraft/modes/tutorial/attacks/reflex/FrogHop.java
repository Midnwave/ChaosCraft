package com.blockforge.chaoscraft.modes.tutorial.attacks.reflex;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.tutorial.attacks.display.Toy;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/**
 * The pond frog thinks you are standing on its lily pad. Get out from under its hop, then jump the
 * tongue it flicks along the ground.
 */
class FrogHop extends Drill {
    private static final float TONGUE = 7.5f;
    private static final int LOOK = 8, AIM = 18, LICK = 4, REST = 10;

    private Bone frog, mouth, tongue, tip, pads;
    private int hops, hop, cycle;
    private float splash, size;
    private Vector3f[] spots, ways;

    @Override
    protected void build() {
        size = stage.size();
        hops = Math.round(stage.option("hops"));
        hop = beat(stage.option("hop-ticks"), 24);
        splash = stage.option("splash-size") * Math.max(0.85f, Math.min(1.25f, size));
        cycle = hop + LOOK + AIM + LICK + REST;
        spots = new Vector3f[hops + 1];
        ways = new Vector3f[hops];
        spots[0] = new Vector3f(0, 0, 7.5f);

        float s = 0.9f * Math.max(0.85f, Math.min(1.2f, size));
        frog = bone();
        frog.add(Kit.box("lime_concrete", 0, 0.95f * s, -0.2f * s, 1.9f * s, 1.1f * s, 1.8f * s));
        frog.add(Kit.box("lime_concrete", 0, 1.55f * s, 0.6f * s, 1.7f * s, 0.8f * s, 1.0f * s));
        frog.add(Kit.box("yellow_terracotta", 0, 0.7f * s, 0.75f * s, 1.3f * s, 0.7f * s, 0.1f));
        frog.add(Kit.box("red_concrete", 0, 1.3f * s, 1.13f * s, 1.3f * s, 0.12f * s, 0.05f));
        for (int side = -1; side <= 1; side += 2) {
            frog.add(Kit.box("white_concrete", side * 0.5f * s, 2.15f * s, 0.7f * s, 0.55f * s, 0.55f * s, 0.5f * s));
            frog.add(Kit.box("black_concrete", side * 0.5f * s, 2.18f * s, 0.97f * s, 0.26f * s, 0.3f * s, 0.06f));
            frog.add(Kit.box("green_concrete", side * 1.15f * s, 0.55f * s, -0.5f * s, 0.55f * s, 0.8f * s, 1.2f * s));
            frog.add(Kit.box("green_concrete", side * 1.25f * s, 0.12f * s, 0.1f * s, 0.75f * s, 0.24f * s, 0.9f * s));
            frog.add(Kit.box("green_concrete", side * 0.7f * s, 0.45f * s, 0.75f * s, 0.34f * s, 0.9f * s, 0.34f * s));
        }
        mouth = bone();
        mouth.add(Kit.box("red_concrete", 0, 1.1f * s, 1.15f * s, 0.7f * s, 0.4f * s, 0.12f));
        tongue = bone();
        tongue.add(Kit.box("pink_concrete", 0, 0, 0.5f, 0.46f * Math.min(1.3f, size), 0.2f, 1));
        tip = bone();
        tip.add(Kit.box("pink_concrete", 0, 0, 0, 0.8f, 0.4f, 0.8f));
        pads = bone();
        float[][] places = {{-6, 3}, {5.5f, -4}, {4, 5.5f}, {-4.5f, -5}, {0, 7.5f}, {6.5f, 1}};
        for (float[] place : places) {
            Toy.disc(pads, "green_concrete", place[0], 0.02f, place[1], 0.9f, 0.04f);
            Toy.ball(pads, "pink_wool", place[0] + 0.4f, 0.16f, place[1] + 0.3f, 0.14f);
        }
        yard(Fence.circle(0, 0, 7));
    }

    private int leaps(int i) {
        return stage.warn() + i * cycle;
    }

    private int lands(int i) {
        return leaps(i) + hop;
    }

    private int licks(int i) {
        return lands(i) + LOOK + AIM;
    }

    @Override
    public int duration() {
        return licks(hops - 1) + LICK + 30;
    }

    private Hit lick(int i) {
        Vector3f at = spots[i + 1], way = ways[i];
        return new Hit.Lane(at.x + way.x * 1.2f, at.z + way.z * 1.2f, at.x + way.x * TONGUE, at.z + way.z * TONGUE,
                0.5f * Math.min(1.3f, size), 0, 0.45f);
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        for (int i = 0; i < hops; i++) {
            if (spots[i + 1] == null) continue;
            if (t >= lands(i) && t < lands(i) + 3) hits.add(new Hit.Circle(spots[i + 1].x, spots[i + 1].z, splash, 0, 2.5f));
            if (ways[i] != null && t >= licks(i) && t < licks(i) + LICK) hits.add(lick(i));
        }
        return hits;
    }

    @Override
    protected void show(int t, Frame f) {
        countIn(t, f);
        float sink = sunk(t);
        hide(f, mouth, tongue, tip);
        f.bone(pads).at(0, -sink, 0);
        int i = Math.max(0, Math.min(hops - 1, (t - stage.warn()) / cycle));
        if (t >= stage.warn() && t == leaps(i)) {
            spots[i + 1] = heading(hop);
            replan();
            f.sound("entity.frog.long_jump", spots[i].x, 1, spots[i].z, 3f, 0.6f);
        }
        if (spots[i + 1] != null && t >= stage.warn() && t == lands(i) + LOOK) {
            Vector3f way = heading(AIM).sub(spots[i + 1]);
            way.y = 0;
            if (way.lengthSquared() < 0.05f) way.set(0, 0, -1);
            ways[i] = way.normalize();
            replan();
            f.sound("entity.frog.ambient", spots[i + 1].x, 1, spots[i + 1].z, 3f, 1.4f);
        }
        Vector3f from = spots[i];
        Vector3f to = spots[i + 1] == null ? from : spots[i + 1];
        float u = spots[i + 1] == null ? 0 : clamp01((t - leaps(i)) / (float) hop);
        float x = lerp(from.x, to.x, u), z = lerp(from.z, to.z, u);
        float high = 4 * 3.4f * u * (1 - u);
        Vector3f target = stage.target.pos;
        float yaw = u < 1 && u > 0 ? (float) Math.atan2(to.x - from.x, to.z - from.z)
                : ways[i] != null ? (float) Math.atan2(ways[i].x, ways[i].z)
                : (float) Math.atan2(target.x - x, target.z - z);
        // Crouching before the first hop, squashed flat as it lands
        float squash = t > stage.warn() - 14 && t < stage.warn() ? 0.75f : 1;
        if (t >= lands(i) && t < lands(i) + 6) squash = 0.6f + (t - lands(i)) * 0.06f;
        f.bone(frog).at(x, high - sink, z).rotY(yaw).rotX(u > 0 && u < 1 ? lerp(-0.4f, 0.4f, u) : 0)
                .scale(1, squash, 1);
        if (spots[i + 1] != null && t < lands(i)) mark(f, t, new Hit.Circle(to.x, to.z, splash, 0, 2));
        if (spots[i + 1] != null && t == lands(i)) {
            f.sound("entity.generic.splash", to.x, 0, to.z, 3f, 0.8f);
            f.particle("SPLASH", to.x, 0.3f, to.z, 80, splash * 0.5f);
        }
        if (ways[i] != null) {
            Vector3f way = ways[i];
            int into = t - licks(i);
            if (into < 0) {
                reveal(f, mouth).at(x, -sink, z).rotY(yaw);
                mark(f, t, lick(i));
                if (into == -6) f.sound("entity.frog.tongue", x, 1, z, 3f, 0.8f);
            } else if (into < LICK + 3) {
                float out = into < LICK ? 1 : 1 - (into - LICK) / 3f;
                float reach = (TONGUE - 1.2f) * out;
                if (into == 0) f.sound("entity.frog.tongue", x, 1, z, 4f, 1.4f);
                reveal(f, mouth).at(x, -sink, z).rotY(yaw);
                reveal(f, tongue).at(x + way.x * 1.2f, 0.22f, z + way.z * 1.2f).rotY(yaw).scale(1, 1, reach);
                reveal(f, tip).at(x + way.x * (1.2f + reach), 0.22f, z + way.z * (1.2f + reach)).rotY(yaw);
            }
        }
        if (t == stage.warn() - 30) f.notice("Move from under it, then jump the tongue", 0xFFD040);
        cheer(t, f);
    }

    @Override
    public int immunityTicks() {
        return 12;
    }
}
