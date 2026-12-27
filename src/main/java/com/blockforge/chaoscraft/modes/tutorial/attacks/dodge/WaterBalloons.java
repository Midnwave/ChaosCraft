package com.blockforge.chaoscraft.modes.tutorial.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/** Water balloons drift down onto the sports field. Watch for the shadows and stay out of them. */
class WaterBalloons extends Lesson {
    private Bone[][] balloons, shadows;
    private float[][][] spots;
    private Bone posts;
    private int waves, each, fall, every, pool;
    private float radius;

    @Override
    protected void build() {
        waves = Math.round(stage.option("waves"));
        each = Math.round(stage.option("balloons"));
        radius = stage.option("splash") * stage.size();
        fall = beat(38, 26);
        every = beat(30, 20);
        // Only the waves in the air at once need blocks; later ones use them again
        pool = Math.min(waves, fall / every + 2);
        balloons = new Bone[pool][each];
        shadows = new Bone[pool][each];
        spots = new float[waves][each][];
        String[] colours = {"light_blue_stained_glass", "pink_stained_glass", "lime_stained_glass",
                "yellow_stained_glass", "magenta_stained_glass"};
        for (int w = 0; w < pool; w++) {
            for (int i = 0; i < each; i++) {
                String colour = colours[(w + i) % colours.length];
                Bone balloon = bone().addAll(Shapes.orb(colour, radius * 0.6f));
                balloon.add(Props.box(colour, 0, radius * 0.75f, 0, 0.3f, 0.34f, 0.3f));
                balloon.add(Props.box("blue_concrete", 0, -radius * 0.1f, 0, radius * 0.6f, radius * 0.6f, radius * 0.6f));
                balloon.add(Props.box("white_wool", 0, radius * 0.75f + 0.5f, 0, 0.06f, 0.7f, 0.06f));
                balloons[w][i] = Props.ghost(balloon);
                shadows[w][i] = bone();
                for (Part part : Shapes.disc("gray_stained_glass", radius * 0.95f, 0.04f, 0.04f, 4)) {
                    shadows[w][i].add(part.ghost());
                }
                for (Part part : Shapes.ring("blue_concrete", radius, each > 5 ? 10 : 16, 0.14f, 0.05f, 0.05f)) {
                    shadows[w][i].add(part.ghost());
                }
            }
        }
        posts = bone();
        for (int i = 0; i < 4; i++) {
            double a = Math.PI / 4 + Math.PI / 2 * i;
            float x = sin(a) * 9;
            float z = cos(a) * 9;
            posts.add(Props.box("stripped_oak_log", x, 2, z, 0.25f, 4, 0.25f));
            posts.add(Props.box("red_wool", x + 0.5f, 3.7f, z, 0.9f, 0.6f, 0.08f));
        }
    }

    private int drop(int w) {
        return Math.max(4, stage.warn() - fall) + w * every;
    }

    private int burst(int w) {
        return drop(w) + fall;
    }

    @Override
    public int duration() {
        return burst(waves - 1) + 24;
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        for (int w = 0; w < waves; w++) {
            if (t < burst(w) || t >= burst(w) + 3) continue;
            for (float[] spot : spots[w]) {
                if (spot != null) hits.add(new Hit.Circle(spot[0], spot[1], radius, 0, 3));
            }
        }
        return hits;
    }

    private void aim(int w) {
        Vector3f p = ahead(stage.target, fall, null);
        spots[w][0] = new float[]{p.x, p.z};
        for (int i = 1; i < each; i++) {
            double a = stage.random.nextDouble() * Math.PI * 2;
            float r = radius * 1.6f + stage.random.nextFloat() * 4;
            spots[w][i] = new float[]{p.x + sin(a) * r, p.z + cos(a) * r};
        }
    }

    @Override
    protected void show(int t, Frame f) {
        f.bone(posts).at(0, -5 * (1 - smooth(t / 20f)), 0);
        boolean[] used = new boolean[pool];
        for (int w = 0; w < waves; w++) {
            if (t == drop(w)) {
                aim(w);
                replan();
                f.sound("entity.firework_rocket.launch", spots[w][0][0], 8, spots[w][0][1], 1.5f, 0.6f);
            }
            int into = t - drop(w);
            for (int i = 0; i < each; i++) {
                float[] spot = spots[w][i];
                if (spot == null) continue;
                if (into <= fall) {
                    int p = w % pool;
                    used[p] = true;
                    float u = into / (float) fall;
                    float y = lerp(12, radius * 0.6f, u * u);
                    float squash = 1 + sin(t * 0.5 + i) * 0.08f;
                    f.bone(balloons[p][i]).at(spot[0], y, spot[1]).scale(squash, 2 - squash, squash);
                    f.bone(shadows[p][i]).at(spot[0], 0, spot[1]).scale(0.4f + 0.6f * smooth(u * 1.6f));
                    mark(f, t, new Hit.Circle(spot[0], spot[1], radius, 0, 3));
                }
                if (t == burst(w)) {
                    f.sound("entity.generic.splash", spot[0], 0.5f, spot[1], 2f, 1.1f + i * 0.1f);
                    f.particle("SPLASH", spot[0], 0.4f, spot[1], Math.min(80, 320 / each), radius * 0.6f);
                    f.particle("BUBBLE_POP", spot[0], 0.8f, spot[1], Math.min(20, 100 / each), radius * 0.5f);
                    f.dust(0x3090FF, spot[0], 0.2f, spot[1], Math.min(20, 100 / each), radius * 0.6f, 2f);
                }
            }
        }
        for (int p = 0; p < pool; p++) {
            if (used[p]) continue;
            for (int i = 0; i < each; i++) hide(f, balloons[p][i], shadows[p][i]);
        }
        if (t == duration() - 14) f.sound("entity.player.levelup", 0, 1, 0, 1.5f, 1.4f);
    }
}
