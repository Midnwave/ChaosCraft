package com.blockforge.chaoscraft.modes.tutorial.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;
import org.joml.Vector3f;

import java.util.List;

/**
 * A limbo bar hung from a playground frame swings to and fro through you at head height. Sneak every
 * time it passes. Halfway through it hangs still at the top for a moment, to spoil your rhythm.
 */
class LimboSwing extends Lesson {
    private static final float SWING = 6f;
    private static final float TOP = 8.5f;
    private static final float LOW = 1.6f;

    private Bone frame, bar;
    private Bone[] ropes = new Bone[2];
    private float halfX;
    private int period, passes, holdAt, hold;

    @Override
    protected void build() {
        halfX = stage.option("width") * stage.size();
        period = beat(stage.option("period-ticks"), 40);
        passes = Math.round(stage.option("passes"));
        // A whole number of half swings, so the bar stops at one end
        holdAt = Math.max(1, passes / 2) * (period / 2);
        hold = beat(24, 14);

        frame = bone();
        for (int side = -1; side <= 1; side += 2) {
            float x = side * (halfX + 1.1f);
            frame.add(Props.beam("stripped_spruce_log", x, 0, -2.6f, x, TOP + 0.2f, 0, 0.36f));
            frame.add(Props.beam("stripped_spruce_log", x, 0, 2.6f, x, TOP + 0.2f, 0, 0.36f));
            frame.add(Props.box("yellow_concrete", x, TOP + 0.25f, 0, 0.6f, 0.6f, 0.6f));
            frame.add(Props.box("yellow_concrete", x, 0.12f, -2.6f, 0.6f, 0.24f, 0.6f));
            frame.add(Props.box("yellow_concrete", x, 0.12f, 2.6f, 0.6f, 0.24f, 0.6f));
        }
        frame.add(Props.box("stripped_spruce_log[axis=x]", 0, TOP + 0.25f, 0, (halfX + 1.1f) * 2, 0.3f, 0.3f));
        for (int i = 0; i < 2; i++) ropes[i] = bone().add(Props.box("iron_chain[axis=y]", 0, -0.5f, 0, 0.5f, 1, 0.5f));

        bar = bone();
        Props.striped(bar, "bamboo_block[axis=x]", "lime_concrete", new Vector3f(-halfX - 0.4f, 0.2f, 0),
                new Vector3f(halfX + 0.4f, 0.2f, 0), 0.4f, 7);
        // Little flags along the top, so the bar is easy to see coming
        String[] colours = {"red_wool", "yellow_wool", "light_blue_wool", "pink_wool"};
        int flags = Math.max(4, Math.round(halfX * 2));
        for (int i = 0; i < flags; i++) {
            float x = -halfX + (i + 0.5f) * halfX * 2 / flags;
            bar.add(Props.box(colours[i % 4], x, 0.55f, 0, 0.5f, 0.3f, 0.06f));
        }
        rail(fence(0));
    }

    @Override
    public Fence fence(int t) {
        return Fence.box(0, 0, halfX - 0.2f, 3.6f);
    }

    /** Time on the swing itself: it stands still during the hold. */
    private int swung(int t) {
        int u = Math.max(0, t - stage.warn());
        if (u <= holdAt) return u;
        return Math.max(holdAt, u - hold);
    }

    private float zOf(int t) {
        return SWING * cos(Math.PI * 2 * swung(t) / period);
    }

    private static float bottom(float z) {
        return LOW + Math.max(0, Math.abs(z) - 4) * 0.7f;
    }

    private int swingTime() {
        return passes * (period / 2) + hold;
    }

    @Override
    public int duration() {
        return stage.warn() + swingTime() + 24;
    }

    @Override
    protected List<Hit> danger(int t) {
        if (t >= stage.warn() + swingTime()) return List.of();
        float z = zOf(t);
        float y = bottom(z);
        return List.of(new Hit.Lane(-halfX, z, halfX, z, 0.6f, y, y + 0.45f));
    }

    @Override
    protected void show(int t, Frame f) {
        float rise = smooth(t / 20f);
        f.bone(frame).at(0, -10 * (1 - rise), 0);
        float z = zOf(t);
        float y = bottom(z);
        float leave = smooth((t - stage.warn() - swingTime()) / 20f);
        y += leave * 5;
        f.bone(bar).at(0, y - 10 * (1 - rise), z);
        for (int i = 0; i < 2; i++) {
            float drop = TOP - (y + 0.35f);
            float length = (float) Math.hypot(z, drop);
            f.bone(ropes[i]).at((i == 0 ? -1 : 1) * halfX, TOP - 10 * (1 - rise), 0)
                    .rotX(-Math.atan2(z, drop)).scale(1, length, 1);
        }
        int u = t - stage.warn();
        if (t == 2) f.sound("block.wood.place", 0, 3, 0, 2f, 0.6f);
        if (u >= 0 && t < stage.warn() + swingTime()) {
            // A whoosh just before it reaches the middle
            if (swung(t + 6) % (period / 2) == period / 4) f.sound("entity.player.attack.sweep", 0, 2, 0, 2f, 0.7f);
            if (t % 3 == 0) f.particle("WAX_ON", 0, y + 0.2f, z, 4, halfX / 2);
        }
        if (u == holdAt) {
            f.sound("block.wood.hit", 0, 3, z, 2f, 0.6f);
            f.sound("block.note_block.hat", 0, 3, z, 2f, 1f);
        }
        if (u == holdAt + hold) f.sound("block.note_block.pling", 0, 3, z, 2f, 1.4f);
        if (t == duration() - 12) f.sound("entity.player.levelup", 0, 1, 0, 1.5f, 1.4f);
    }

    @Override
    public int immunityTicks() {
        return 14;
    }
}
