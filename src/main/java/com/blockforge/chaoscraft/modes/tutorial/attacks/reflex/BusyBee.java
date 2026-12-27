package com.blockforge.chaoscraft.modes.tutorial.attacks.reflex;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.List;

/**
 * A big bee from the school flower bed circles you. It only stings when you are not watching it, so
 * turn with it, and keep turning when it doubles back.
 */
class BusyBee extends Drill {
    private static final float ORBIT = 5.5f;

    private Bone flower, petals;
    private float[] angle;
    private int watch;

    @Override
    protected void build() {
        watch = Math.round(stage.option("watch-ticks"));
        float pace = Math.min(0.075f, stage.option("bee-speed") * stage.speed());
        int reverses = Math.round(stage.option("reverses"));
        // Each leg is over half a circle long, so there is nowhere to stand that it never gets behind
        float leg = Math.max(3.4f, watch * pace / (reverses + 1));
        angle = new float[stage.warn() + watch + 30];
        float a = 0, gone = 0;
        int dir = stage.random.nextBoolean() ? 1 : -1, turned = 0, pause = 0;
        for (int t = 0; t < angle.length; t++) {
            angle[t] = a;
            if (t < stage.warn()) continue;
            if (pause > 0) {
                pause--;
                continue;
            }
            float step = pace * (1 + 0.3f * sin(t / 19.0));
            a += dir * step;
            gone += step;
            if (gone >= leg && turned < reverses) {
                dir = -dir;
                gone = 0;
                turned++;
                pause = 8;
            }
        }

        flower = bone();
        flower.add(Kit.box("orange_terracotta", 0, 0.55f, 0, 1.5f, 1.1f, 1.5f));
        flower.add(Kit.box("terracotta", 0, 1.18f, 0, 1.75f, 0.22f, 1.75f));
        flower.add(Kit.box("green_concrete", 0, 2.5f, 0, 0.24f, 2.6f, 0.24f));
        flower.add(Kit.box("lime_concrete", -0.55f, 2.1f, 0, 0.9f, 0.14f, 0.45f).rotZ(0.35));
        flower.add(Kit.box("lime_concrete", 0.55f, 2.7f, 0, 0.9f, 0.14f, 0.45f).rotZ(-0.35));
        petals = bone();
        petals.add(Kit.box("brown_wool", 0, 0, -0.08f, 1.1f, 1.1f, 0.2f));
        petals.add(Kit.box("brown_wool", 0, 0, -0.079f, 1.1f, 1.1f, 0.19f).rotZ(Math.PI / 4));
        for (int i = 0; i < 10; i++) {
            double r = Math.PI * 2 * i / 10;
            petals.add(Kit.box("yellow_wool", cos(r) * 1.05f, sin(r) * 1.05f, 0, 0.85f, 0.42f, 0.1f).rotZ(r));
        }
        yard(Fence.circle(0, 0, 3));
    }

    @Override
    public int duration() {
        return stage.warn() + watch + 24;
    }

    private float[] bee(int t) {
        float a = angle[Math.min(t, angle.length - 1)];
        return new float[]{sin(a) * ORBIT, cos(a) * ORBIT, a};
    }

    @Override
    protected List<Hit> danger(int t) {
        if (t >= stage.warn() + watch) return List.of();
        float[] at = bee(t);
        return List.of(new Hit.Unseen(at[0], at[1], 0, 0, 20));
    }

    @Override
    protected void show(int t, Frame f) {
        countIn(t, f);
        float y = -sunk(t);
        float[] at = bee(t);
        float high = 2.0f + 0.35f * sin(t * 0.23);
        f.bone(flower).at(0, y, 8.5f);
        f.bone(petals).at(0, y + 4.1f + 0.05f * sin(t * 0.1), 8.4f).rotZ(t * 0.01);
        if (t > 6) {
            float away = smooth((t - stage.warn() - watch) / 20f) * 8;
            f.prop("bee", "mob:bee", at[0], high - 0.4f + away, at[1], at[2] + (float) Math.PI, 2.4f * stage.size());
            if (t % 2 == 0) f.dust(0xFFE030, at[0], high, at[1], 1, 0.5f, 1f);
            if (t % 7 == 0) f.sound("entity.bee.loop", at[0], high, at[1], 1.2f, 1.1f);
        }
        if (t == stage.warn() - 30) f.notice("Keep watching the bee!", 0xFFD040);
        if (t > stage.warn() && t < stage.warn() + watch && angle[t] == angle[t - 1] && angle[t - 1] != angle[t - 2]) {
            f.sound("entity.bee.sting", at[0], high, at[1], 3f, 1.6f);
            f.particle("ANGRY_VILLAGER", at[0], high + 0.8f, at[1], 2, 0.3f);
        }
        cheer(t, f);
    }

    @Override
    public Coach coach(int t, Actor me) {
        float[] at = bee(t);
        Coach go = me.distanceXZ(0, 0) > 1.2f ? Coach.go(0, 0, "") : Coach.NONE;
        return go.lookingAt(at[0], at[1]).saying("Keep your eyes on the bee!");
    }
}
