package com.blockforge.chaoscraft.modes.chain.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;

/** A ring of iron drops around you and shrinks. One gap turns with it: walk out through that. */
public class Lockring extends DodgeScript {
    private static final int SEGMENTS = 36;
    private static final float HEIGHT = 2.5f;

    private final Bone[] wall = new Bone[SEGMENTS];
    private Bone gapMark, padlock;
    private float gapStart, turn, big;

    @Override
    protected void build() {
        gapStart = stage.random.nextFloat() * 6.283f;
        turn = (stage.random.nextBoolean() ? 1 : -1) * 0.012f * stage.speed();
        big = 11f * stage.size();
        for (int i = 0; i < SEGMENTS; i++) {
            wall[i] = bone()
                    .add(Part.box(i % 3 == 0 ? "netherite_block" : "iron_block", 0, HEIGHT / 2, 0, 0.3f, HEIGHT, 1f))
                    .add(Part.box("polished_blackstone", 0, HEIGHT + 0.14f, 0, 0.55f, 0.28f, 1f).ghost())
                    .add(Part.box("polished_blackstone", 0, 0.14f, 0, 0.55f, 0.28f, 1f).ghost());
        }
        gapMark = bone().addAll(Shapes.disc("lime_stained_glass", 0.9f, 0.07f, 0.05f, 4));
        gapMark.parts.forEach(Part::ghost);
        padlock = bone();
        padlock.add(Part.box("gold_block", 0, 0, 0, 1.3f, 1.1f, 0.6f).ghost());
        for (int i = 0; i <= 8; i++) {
            double a = Math.PI * i / 8;
            padlock.add(Part.box("iron_block", cos(a) * 0.45f, 0.55f + sin(a) * 0.55f, 0, 0.22f, 0.3f, 0.22f).rotZ(a).ghost());
        }
        padlock.add(Part.box("black_concrete", 0, -0.05f, -0.33f, 0.22f, 0.45f, 0.06f).ghost());
    }

    private int closeTicks() {
        return Math.round(stage.option("close-ticks") / stage.speed());
    }

    private float radiusAt(int t) {
        return lerp(big, 0.35f, clamp01((t - stage.warn()) / (float) closeTicks()));
    }

    private float gapAt(int t) {
        return gapStart + turn * Math.max(0, t - stage.warn());
    }

    @Override
    public int duration() {
        return stage.warn() + closeTicks() + 14;
    }

    @Override
    protected void frame(int t, Frame f) {
        int warn = stage.warn();
        float fall = clamp01(t / (warn * 0.6f));
        float y = 12 * (1 - fall * fall);
        float radius = radiusAt(t);
        float gap = gapAt(t);
        float half = (float) Math.toRadians(stage.option("gap-degrees")) / 2;
        float length = (float) (2 * Math.PI * radius / SEGMENTS) * 1.08f;

        for (int i = 0; i < SEGMENTS; i++) {
            float a = 6.2831853f * i / SEGMENTS;
            Frame.State state = f.bone(wall[i]).at(cos(a) * radius, y, sin(a) * radius).rotY(-a).scale(1, 1, length);
            if (Math.abs(wrap(a - gap)) < half) state.hide();
            else if (t >= warn && t < warn + closeTicks() + 6) state.danger();
        }
        f.bone(gapMark).at(cos(gap) * radius, 0, sin(gap) * radius);
        f.bone(padlock).at(0, 4.5f + 0.3f * sin(t * 0.15), 0).rotY(t * 0.05).scale(t < warn + closeTicks() ? 1 : 0);

        if (t == (int) (warn * 0.6f)) {
            f.sound("block.anvil.land", 0, 0, 0, 3f, 0.6f);
            for (int i = 0; i < 16; i++) {
                double a = 2 * Math.PI * i / 16;
                f.particle("CAMPFIRE_COSY_SMOKE", cos(a) * radius, 0.2f, sin(a) * radius, 2, 0.4f);
            }
        }
        if (t >= warn && t % 4 == 0) f.dust(0x55FF55, cos(gap) * radius, 1f, sin(gap) * radius, 6, 0.4f, 1.4f);
        if (t >= warn && t % 20 == 0) f.sound("block.chain.step", 0, 1, 0, 3f, 0.5f + 1.2f * (1 - radius / big));
        if (t == warn + closeTicks()) f.sound("block.iron_door.close", 0, 1, 0, 3f, 0.5f);
    }

    @Override
    public Coach coach(int t, Actor me) {
        float radius = radiusAt(t);
        float distance = (float) Math.sqrt(me.pos.x * me.pos.x + me.pos.z * me.pos.z);
        if (distance > radius + 0.9f) return new Coach(null, null, false, false, false, "Out. Stay clear");
        int reach = Math.round(Math.max(0, radius - distance) / 0.32f);
        float gap = gapAt(t + reach);
        return Coach.run(cos(gap) * (radius + 2.5f), sin(gap) * (radius + 2.5f), "Walk out through the green gap");
    }
}
