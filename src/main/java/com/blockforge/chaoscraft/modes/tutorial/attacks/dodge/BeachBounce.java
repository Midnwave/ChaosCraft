package com.blockforge.chaoscraft.modes.tutorial.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

/**
 * A giant bucket tips beach balls down a sandy lane. Some skim along the sand: jump them. Some fly at
 * your head: sneak. Look how high the ball is before it reaches you.
 */
class BeachBounce extends Lesson {
    private static final float HALF_Z = 6f;
    private static final float FROM = 10f;

    private Bone bucket, sand;
    private Bone[] balls, shadows;
    private boolean[] high;
    private int[] starts;
    private float[] lanes;
    private float speed, halfX, radius;

    @Override
    protected void build() {
        int count = Math.round(stage.option("balls"));
        int gap = beat(stage.option("gap-ticks"), 22);
        // Any slower or any fatter and a skimming ball could not be jumped
        speed = Math.max(0.3f, 0.3f * stage.speed());
        halfX = 1.8f;
        radius = Math.min(0.55f, 0.5f * stage.size());
        balls = new Bone[count];
        shadows = new Bone[count];
        high = new boolean[count];
        starts = new int[count];
        lanes = new float[count];
        int at = stage.warn();
        for (int i = 0; i < count; i++) {
            // The first two show one of each
            high[i] = i == 1 || i > 1 && stage.random.nextFloat() < stage.option("high-share");
            starts[i] = at;
            at += gap + stage.random.nextInt(7);
            lanes[i] = Float.NaN;
            balls[i] = ball(high[i]);
            shadows[i] = bone();
            for (Part part : Shapes.disc("gray_stained_glass", radius * 0.8f, 0.04f, 0.05f, 3)) {
                shadows[i].add(part.ghost());
            }
        }
        bucket = bone();
        for (int i = 0; i < 12; i++) {
            double a = Math.PI * 2 * i / 12;
            bucket.add(Props.box(i % 2 == 0 ? "red_concrete" : "yellow_concrete", cos(a) * 1.6f, 1.4f, sin(a) * 1.6f,
                    0.3f, 2.8f, 0.86f).rotY(-a));
        }
        for (Part part : Shapes.ring("blue_concrete", 1.7f, 16, 0.3f, 0.25f, 2.85f)) bucket.add(part.ghost());
        bucket.add(Props.beam("blue_concrete", -1.7f, 2.8f, 0, 0, 4.6f, 0, 0.22f));
        bucket.add(Props.beam("blue_concrete", 1.7f, 2.8f, 0, 0, 4.6f, 0, 0.22f));
        sand = bone();
        sand.add(Props.box("sand", 0, 0.01f, 1.5f, halfX * 2 + 0.8f, 0.04f, HALF_Z * 2 + 4));
        for (int side = -1; side <= 1; side += 2) {
            sand.add(Props.box("stripped_birch_log[axis=z]", side * (halfX + 0.55f), 0.1f, 1.5f, 0.25f, 0.22f,
                    HALF_Z * 2 + 4));
        }
        rail(fence(0));
    }

    private Bone ball(boolean up) {
        Bone bone = bone().addAll(Shapes.orb("white_concrete", radius * 0.92f));
        String[] colours = up ? new String[]{"purple_concrete", "light_blue_concrete"}
                : new String[]{"red_concrete", "orange_concrete"};
        for (int i = 0; i < 8; i++) {
            double a = Math.PI * 2 * i / 8;
            bone.add(Props.box(colours[0], cos(a) * radius, 0, sin(a) * radius, radius * 0.3f, radius * 0.75f,
                    radius * 0.5f).rotY(-a));
            bone.add(Props.box(colours[1], 0, cos(a) * radius, sin(a) * radius, radius * 0.75f, radius * 0.3f,
                    radius * 0.5f).rotX(a));
        }
        return Props.ghost(bone);
    }

    @Override
    public Fence fence(int t) {
        return Fence.box(0, 0, halfX, HALF_Z);
    }

    private float zOf(int i, int t) {
        return FROM - (t - starts[i]) * speed;
    }

    private boolean rolling(int i, int t) {
        return !Float.isNaN(lanes[i]) && t >= starts[i] && zOf(i, t) > -HALF_Z - 1.5f;
    }

    @Override
    public int duration() {
        return starts[starts.length - 1] + (int) Math.ceil((FROM + HALF_Z + 1.5f) / speed) + 12;
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        for (int i = 0; i < balls.length; i++) {
            if (!rolling(i, t)) continue;
            hits.add(new Hit.Circle(lanes[i], zOf(i, t), radius, high[i] ? 1.62f : 0, high[i] ? 2.4f : 0.6f));
        }
        return hits;
    }

    @Override
    protected void show(int t, Frame f) {
        float rise = smooth(t / 20f);
        f.bone(sand).at(0, -0.06f * (1 - rise), 0);
        float tip = 0;
        for (int i = 0; i < balls.length; i++) {
            if (t == starts[i]) {
                float time = (FROM - stage.target.pos.z) / speed;
                lanes[i] = ahead(stage.target, Math.round(Math.max(0, time)), fence(t)).x;
                replan();
                f.sound(high[i] ? "block.note_block.pling" : "block.note_block.basedrum", 0, 2, FROM, 3f,
                        high[i] ? 1.6f : 0.8f);
                f.sound("entity.slime.jump", 0, 1, FROM, 2f, high[i] ? 1.4f : 0.7f);
            }
            int before = starts[i] - t;
            if (before >= 0 && before < 10) tip = Math.max(tip, 1 - before / 10f);
            Frame.State state = f.bone(balls[i]);
            Frame.State shadow = f.bone(shadows[i]);
            if (!rolling(i, t)) {
                state.hide();
                shadow.hide();
                continue;
            }
            float z = zOf(i, t);
            float bob = Math.abs(sin((t - starts[i]) * 0.35)) * 0.1f;
            float y = high[i] ? 2.05f + bob : radius * 0.85f + bob;
            state.at(lanes[i], y, z).rotX(-(t - starts[i]) * speed / radius);
            shadow.at(lanes[i], 0, z);
            if (t % 5 == 0 && !high[i]) f.particle("CLOUD", lanes[i], 0.05f, z + 0.4f, 2, 0.2f);
        }
        f.bone(bucket).at(0, -4 * (1 - rise), FROM + 1.4f).rotX(-0.25 - tip * 0.6);
        if (t == duration() - 12) f.sound("entity.player.levelup", 0, 1, 0, 1.5f, 1.4f);
    }

    @Override
    public int immunityTicks() {
        return 12;
    }
}
