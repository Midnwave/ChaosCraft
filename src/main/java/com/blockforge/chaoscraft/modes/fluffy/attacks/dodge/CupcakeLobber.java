package com.blockforge.chaoscraft.modes.fluffy.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

/**
 * A giant wooden spoon flings cupcakes three at a time. They splat, sit there for a moment, then the
 * cherries go off and throw frosting much further.
 */
public class CupcakeLobber extends ZoneScript {
    private static final int FLIGHT = 24;
    private static final int PATIENCE = 18;

    private record Cake(int from, float sx, float sz, float x, float z) {
        int land() {
            return from + FLIGHT;
        }

        int pop() {
            return from + FLIGHT + PATIENCE;
        }
    }

    private final List<Cake> cakes = new ArrayList<>();
    private Bone post, spoon;
    private Bone[] cups, cherries;
    private float size, angle;
    private int volleys, made, next;

    @Override
    protected void build() {
        size = stage.size();
        volleys = Math.round(stage.option("volleys"));
        next = Math.max(1, stage.warn() - 14);
        angle = (float) (stage.random.nextDouble() * Math.PI * 2);
        post = bone();
        FluffyShapes.add(post, "stripped_oak_log", 0, 0.9f, 0, 0.8f, 1.8f, 0.8f);
        FluffyShapes.add(post, "pink_concrete", 0, 0.15f, 0, 2.2f, 0.3f, 2.2f);
        FluffyShapes.add(post, "white_concrete", 0, 1.9f, 0, 1.1f, 0.3f, 1.1f);
        spoon = bone();
        FluffyShapes.add(spoon, "stripped_birch_log", 0, 0, 1.2f, 0.4f, 0.4f, 4.6f);
        FluffyShapes.add(spoon, "stripped_birch_wood", 0, 0.05f, 4.0f, 1.8f, 0.3f, 1.7f);
        FluffyShapes.add(spoon, "stripped_birch_wood", 0, 0.05f, 4.0f, 1.3f, 0.34f, 2.2f);
        FluffyShapes.add(spoon, "red_concrete", 0, 0, -1.2f, 0.9f, 0.9f, 0.6f);
        cups = new Bone[9];
        cherries = new Bone[9];
        String[] icing = {"pink_wool", "white_wool", "light_blue_wool"};
        for (int i = 0; i < cups.length; i++) {
            Bone cup = cups[i] = bone();
            float s = 1.15f * size;
            FluffyShapes.add(cup, "brown_terracotta", 0, 0.35f * s, 0, 1.5f * s, 0.7f * s, 1.5f * s);
            for (int k = -1; k <= 1; k++) {
                FluffyShapes.add(cup, "yellow_terracotta", k * 0.45f * s, 0.35f * s, 0, 0.14f * s, 0.7f * s, 1.54f * s);
            }
            FluffyShapes.disc(cup, "orange_terracotta", 0, 0.8f * s, 0, 0.95f * s, 0.3f * s);
            FluffyShapes.disc(cup, icing[i % 3], 0, 1.05f * s, 0, 0.8f * s, 0.3f * s);
            FluffyShapes.disc(cup, icing[i % 3], 0, 1.32f * s, 0, 0.55f * s, 0.3f * s);
            FluffyShapes.add(cup, icing[i % 3], 0.05f * s, 1.55f * s, 0, 0.4f * s, 0.25f * s, 0.4f * s);
            cherries[i] = bone();
            FluffyShapes.ball(cherries[i], "red_concrete", 0, 0, 0, 0.35f * s);
            FluffyShapes.add(cherries[i], "green_concrete", 0.08f, 0.45f * s, 0, 0.08f, 0.35f * s, 0.08f);
        }
    }

    private int interval() {
        return Math.round(38 / stage.speed());
    }

    @Override
    public int duration() {
        return stage.warn() + volleys * interval() + FLIGHT + PATIENCE + 14;
    }

    private void volley(int t) {
        float tx = stage.target.pos.x, tz = stage.target.pos.z;
        float sx = sin(angle) * 9, sz = cos(angle) * 9;
        cakes.add(new Cake(t, sx, sz, tx, tz));
        double a = stage.random.nextDouble() * Math.PI * 2;
        for (int i = 0; i < 2; i++) {
            double b = a + i * Math.PI * (0.7 + stage.random.nextDouble() * 0.4);
            float r = 3.4f + stage.random.nextFloat() * 1.4f;
            cakes.add(new Cake(t + 3 * (i + 1), sx, sz, tx + sin(b) * r, tz + cos(b) * r));
        }
        replan();
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        for (Cake cake : cakes) {
            if (t >= cake.land() && t <= cake.land() + 2) {
                hits.add(new Hit.Circle(cake.x(), cake.z(), 1.5f * size, 0, 2.5f));
            }
            if (t >= cake.pop() && t <= cake.pop() + 2) {
                hits.add(new Hit.Circle(cake.x(), cake.z(), 2.4f * size, 0, 2.2f));
            }
        }
        return hits;
    }

    @Override
    protected void show(int t, Frame f) {
        if (made < volleys && t >= next) {
            volley(t);
            made++;
            next = t + interval();
        }
        float rise = smooth(t / 12f);
        float sx = sin(angle) * 9, sz = cos(angle) * 9;
        float facing = angle + (float) Math.PI;
        int since = 1000;
        for (Cake cake : cakes) if (t >= cake.from()) since = Math.min(since, t - cake.from());
        float wind = made < volleys && next - t < 14 ? smooth(1 - (next - t) / 14f) : 0;
        float flick = since < 6 ? since / 6f : Math.max(0, 1 - (since - 6) / 14f);
        f.bone(post).at(sx, -3 * (1 - rise), sz).rotY(facing);
        f.bone(spoon).at(sx, 2.2f - 4 * (1 - rise), sz).rotY(facing).rotX(0.35f * wind - 1.0f * flick);

        int live = 0;
        for (int i = cakes.size() - 1; i >= 0 && live < cups.length; i--) {
            Cake cake = cakes.get(i);
            if (t < cake.from() || t > cake.pop() + 4) continue;
            Frame.State cup = f.bone(cups[live]), cherry = f.bone(cherries[live]);
            live++;
            if (t < cake.land()) {
                float k = (t - cake.from()) / (float) FLIGHT;
                float x = lerp(cake.sx(), cake.x(), k), z = lerp(cake.sz(), cake.z(), k);
                float y = 2.5f * (1 - k) + sin(Math.PI * k) * 6;
                cup.at(x, y, z).rotY(t * 0.2).rotX(k * Math.PI * 2);
                cherry.at(x, y + 2f * size, z);
                cup.danger();
            } else {
                float squash = t - cake.land() < 5 ? 1 - (t - cake.land()) / 5f : 0;
                float swell = clamp01((t - cake.land()) / (float) PATIENCE);
                cup.at(cake.x(), 0, cake.z()).scale(1 + 0.25f * squash, 1 - 0.35f * squash, 1 + 0.25f * squash);
                cherry.at(cake.x(), 2.0f * size, cake.z()).scale(1 + swell * 1.2f);
                if (t >= cake.pop()) {
                    cup.scale(1.3f, 0.3f, 1.3f);
                    cherry.hide();
                } else if (swell > 0.4f && t % 2 == 0) {
                    cherry.danger();
                    f.warn(new Hit.Circle(cake.x(), cake.z(), 2.4f * size, 0, 2.2f), 0xFF3355);
                }
            }
            if (t == cake.from()) f.sound("entity.egg.throw", sx, 2, sz, 2f, 0.6f);
            if (t == cake.land()) {
                f.sound("block.honey_block.break", cake.x(), 0, cake.z(), 3f, 0.7f);
                f.particle("POOF", cake.x(), 0.4f, cake.z(), 18, 1f);
                FluffyShapes.confetti(f, cake.x(), 0.4f, cake.z(), 1f, 4);
            }
            if (t == cake.land() + 2) f.sound("entity.tnt.primed", cake.x(), 1, cake.z(), 1.5f, 1.8f);
            if (t == cake.pop()) {
                f.sound("entity.firework_rocket.blast", cake.x(), 1, cake.z(), 2.5f, 0.9f);
                f.particle("CHERRY_LEAVES", cake.x(), 1f, cake.z(), 30, 1.6f);
                f.dust(0xFF7FBF, cake.x(), 0.5f, cake.z(), 40, 1.8f, 1.8f);
            }
        }
        for (int i = live; i < cups.length; i++) {
            f.bone(cups[i]).hide();
            f.bone(cherries[i]).hide();
        }
    }
}
