package com.blockforge.chaoscraft.modes.tutorial.attacks.reflex;

import com.blockforge.chaoscraft.api.rig.*;

/**
 * Teddy takes a night light for a walk. The dark outside its glow nips, and so does getting under
 * Teddy's feet: stay close, and move when Teddy moves.
 */
class TeddyNightLight extends DodgeScript {
    private Bone bear, legLeft, legRight, glow;
    private float[][] path;
    private float light, size;
    private int walk;

    @Override
    protected void build() {
        walk = Math.round(stage.option("walk-ticks"));
        size = stage.size();
        light = stage.option("light-radius") * Math.max(0.85f, Math.min(1.3f, size));
        float pace = Math.min(0.17f, stage.option("bear-speed") * stage.speed());
        int sits = Math.round(stage.option("sits"));
        double phase = (stage.random.nextBoolean() ? 1 : -1) * (0.45 + stage.random.nextDouble() * 0.1);
        double way = stage.random.nextBoolean() ? 1 : -1;
        int warn = stage.warn();
        path = new float[warn + walk + 30][];
        double s = 0;
        for (int t = 0; t < path.length; t++) {
            path[t] = new float[]{(float) (4.5 * Math.sin(0.9 * s + phase)), (float) (3.6 * way * Math.sin(0.65 * s))};
            int u = t - warn;
            boolean sitting = sits > 0 && u > 0 && u % (walk / (sits + 1)) < 28 && u >= walk / (sits + 1);
            if (u < 0 || sitting) continue;
            double dx = 4.5 * 0.9 * Math.cos(0.9 * s + phase), dz = 3.6 * 0.65 * Math.cos(0.65 * s);
            s += pace / Math.max(1.6, Math.hypot(dx, dz));
        }

        // Built facing +z
        bear = bone();
        bear.add(Kit.box("brown_wool", 0, 1.7f, 0, 1.3f, 1.4f, 0.9f));
        bear.add(Kit.box("stripped_birch_wood", 0, 1.6f, 0.47f, 0.8f, 0.9f, 0.08f));
        bear.add(Kit.box("brown_wool", 0, 2.95f, 0, 1.1f, 1.0f, 0.9f));
        bear.add(Kit.box("stripped_birch_wood", 0, 2.8f, 0.5f, 0.52f, 0.38f, 0.18f));
        bear.add(Kit.box("black_concrete", 0, 2.92f, 0.62f, 0.2f, 0.14f, 0.06f));
        for (int side = -1; side <= 1; side += 2) {
            bear.add(Kit.box("brown_wool", side * 0.48f, 3.55f, 0, 0.36f, 0.36f, 0.22f));
            bear.add(Kit.box("black_concrete", side * 0.26f, 3.12f, 0.47f, 0.14f, 0.14f, 0.05f));
        }
        bear.add(Kit.box("brown_wool", -0.85f, 1.75f, 0, 0.42f, 1.0f, 0.45f).rotZ(-0.25));
        bear.add(Kit.box("brown_wool", 0.85f, 2.0f, 0.35f, 0.42f, 0.45f, 1.0f));
        bear.add(Kit.box("iron_block", 0.85f, 1.7f, 0.95f, 0.08f, 0.4f, 0.08f));
        bear.add(Kit.box("sea_lantern", 0.85f, 1.3f, 0.95f, 0.42f, 0.42f, 0.42f).glow(0xFFE090));
        bear.add(Kit.box("gold_block", 0.85f, 1.55f, 0.95f, 0.52f, 0.1f, 0.52f));
        bear.add(Kit.box("red_wool", 0, 2.42f, 0.02f, 1.2f, 0.2f, 0.98f));
        legLeft = leg(-0.38f);
        legRight = leg(0.38f);
        glow = bone();
        for (Part part : Shapes.ring("yellow_stained_glass", light, 30, 0.22f, 0.08f, 0.06f)) glow.add(part.ghost());
    }

    private Bone leg(float x) {
        Bone leg = bone();
        leg.add(Kit.box("brown_wool", x, -0.5f, 0, 0.55f, 1.0f, 0.6f));
        leg.add(Kit.box("stripped_birch_wood", x, -0.93f, 0.16f, 0.6f, 0.16f, 0.85f));
        return leg;
    }

    @Override
    public int duration() {
        return stage.warn() + walk + 24;
    }

    private float[] at(int t) {
        return path[Math.max(0, Math.min(t, path.length - 1))];
    }

    @Override
    protected void frame(int t, Frame f) {
        Kit.countIn(stage, t, f);
        float sink = 6 * (1 - smooth(t / 18f)) + 7 * smooth((t - duration() + 18) / 16f);
        float[] here = at(t), next = at(t + 3);
        float dx = next[0] - here[0], dz = next[1] - here[1];
        boolean walking = dx * dx + dz * dz > 1e-4f;
        float yaw = walking ? (float) Math.atan2(dx, dz)
                : (float) Math.atan2(stage.target.pos.x - here[0], stage.target.pos.z - here[1]);
        float swing = walking ? sin(t * 0.35) * 0.45f : 0;
        float sat = walking ? 0 : 0.45f;
        f.bone(bear).at(here[0], -sat - sink + Math.abs(swing) * 0.12f, here[1]).rotY(yaw);
        f.bone(legLeft).at(here[0], 1.02f - sat - sink, here[1]).rotY(yaw).rotX(walking ? swing : -1.5);
        f.bone(legRight).at(here[0], 1.02f - sat - sink, here[1]).rotY(yaw).rotX(walking ? -swing : -1.5);
        f.bone(glow).at(here[0], -sink, here[1]);
        boolean live = t >= stage.warn() && t < stage.warn() + walk;
        if (live) {
            f.hit(Hit.outside(here[0], here[1], light, 0, 3));
            f.hit(new Hit.Circle(here[0], here[1], 0.75f * Math.min(1.3f, size), 0, 3));
        }
        if (t % 3 == 0) {
            Kit.circle(f, 0xFFE860, here[0], here[1], light, 0.25f, 24);
            Kit.circle(f, 0xFF6030, here[0], here[1], 0.75f * Math.min(1.3f, size), 0.2f, 8);
        }
        // The dark gathering outside the light
        if (t > 20 && t % 2 == 0) {
            for (int k = 0; k < 4; k++) {
                double a = (t * 0.7 + k * 1.6) % (Math.PI * 2);
                float far = light + 0.8f + (t + k * 7) % 9 * 0.25f;
                f.particle("LARGE_SMOKE", here[0] + sin(a) * far, 0.4f, here[1] + cos(a) * far, 2, 0.4f);
            }
        }
        if (t == stage.warn() - 30) f.notice("Stay in Teddy's light!", 0xFFD040);
        if (walking && t % 9 == 0) f.sound("block.wood.hit", here[0], 0, here[1], 1.5f, 0.6f);
        if (t > 0 && t % 44 == 0) f.sound("block.note_block.chime", here[0], 2, here[1], 1.5f, 0.7f);
        Kit.cheer(t, duration(), f);
    }

    @Override
    public int immunityTicks() {
        return 30;
    }

    @Override
    public Coach coach(int t, Actor me) {
        float[] here = at(t + 3);
        float dx = me.pos.x - here[0], dz = me.pos.z - here[1];
        float length = (float) Math.hypot(dx, dz);
        if (length < 0.05f) {
            dx = 0;
            dz = 1;
            length = 1;
        }
        // Near Teddy on the side you are already on, so you never cross under their feet
        float keep = Math.min(2.1f, (0.75f * Math.min(1.3f, size) + 0.3f + light) / 2);
        return Coach.run(here[0] + dx / length * keep, here[1] + dz / length * keep, "Stay close to Teddy");
    }
}
