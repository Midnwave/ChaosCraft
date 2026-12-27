package com.blockforge.chaoscraft.modes.chain.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;

/** A ball of iron slams down and sends out rings: orange ones at your ankles, purple at your head. */
public class RingRipple extends DodgeScript {
    private static final int SEGMENTS = 30;
    private static final float SOURCE_Z = 10;
    private static final float REACH = 22;
    private static final int GAP_TICKS = 20;

    private Bone ball, chain, marker;
    private Bone[][] rings;
    private boolean[] high;

    @Override
    protected void build() {
        int count = Math.round(stage.option("rings"));
        rings = new Bone[count][SEGMENTS];
        high = new boolean[count];
        for (int r = 0; r < count; r++) {
            high[r] = r > 0 && stage.random.nextBoolean();
            if (r == count - 1 && count > 1) high[r] = true;
            for (int i = 0; i < SEGMENTS; i++) {
                rings[r][i] = bone();
                rings[r][i].add(Part.box(high[r] ? "purple_concrete" : "orange_concrete", 0, 0, 0,
                        0.45f, high[r] ? 0.55f : 0.5f, 1f).ghost());
                rings[r][i].add(Part.box("iron_block", 0, high[r] ? -0.3f : 0.28f, 0, 0.3f, 0.12f, 1f).ghost());
            }
        }
        ball = bone().addAll(Shapes.orb("netherite_block", 1.4f * stage.size()));
        ball.addAll(Shapes.ring("iron_block", 1.55f * stage.size(), 18, 0.25f, 0.45f, 0));
        ball.parts.forEach(Part::ghost);
        chain = bone().addAll(Shapes.chain(new org.joml.Vector3f(0, 0, 0), new org.joml.Vector3f(0, 8, 0), 0.25f));
        chain.parts.forEach(Part::ghost);
        marker = bone().addAll(Shapes.ring("orange_stained_glass", 2f, 20, 0.35f, 0.08f, 0.06f));
        marker.parts.forEach(Part::ghost);
    }

    private float ringSpeed() {
        return 0.38f * stage.speed();
    }

    private float radiusOf(int ring, int t) {
        return (t - stage.warn() - ring * GAP_TICKS) * ringSpeed();
    }

    @Override
    public int duration() {
        return stage.warn() + (rings.length - 1) * GAP_TICKS + (int) Math.ceil(REACH / ringSpeed()) + 4;
    }

    @Override
    protected void frame(int t, Frame f) {
        int warn = stage.warn();
        float fall = clamp01(t / (float) warn);
        float height = 1f + 15f * (1 - fall * fall);
        f.bone(ball).at(0, height, SOURCE_Z).rotY(t * 0.15);
        f.bone(chain).at(0, height + 1f, SOURCE_Z);
        if (t >= warn) f.bone(chain).hide();
        f.bone(marker).at(0, 0, SOURCE_Z).scale(t < warn ? 1f + 0.15f * sin(t * 0.6) : 0);
        if (t == 0) f.sound("block.chain.break", 0, 8, SOURCE_Z, 3f, 0.5f);
        if (t == warn) {
            f.sound("item.mace.smash_ground_heavy", 0, 1, SOURCE_Z, 3f, 0.8f);
            f.particle("EXPLOSION", 0, 0.5f, SOURCE_Z, 4, 1.5f);
        }

        for (int r = 0; r < rings.length; r++) {
            float radius = radiusOf(r, t);
            boolean live = radius > 0 && radius < REACH;
            float y = high[r] ? 1.9f : 0.3f;
            float length = (float) (2 * Math.PI * Math.max(radius, 0.1f) / SEGMENTS) * 1.08f;
            for (int i = 0; i < SEGMENTS; i++) {
                Frame.State state = f.bone(rings[r][i]);
                if (!live) {
                    state.hide();
                    continue;
                }
                double a = 2 * Math.PI * i / SEGMENTS;
                state.at(cos(a) * radius, y, SOURCE_Z + sin(a) * radius).rotY(-a).scale(1, 1, length);
            }
            if (live) {
                f.hit(new Hit.Ring(0, SOURCE_Z, radius, 0.45f, high[r] ? 1.62f : 0, high[r] ? 2.2f : 0.55f));
            } else {
                // Keeps the hit list the same length every tick so sweeping stays matched
                f.hit(new Hit.Ring(0, -1000, 0, 0, 0, 0));
            }
            if (t == warn + r * GAP_TICKS) {
                f.sound(high[r] ? "block.bell.use" : "block.note_block.basedrum", 0, 1, SOURCE_Z, 3f, high[r] ? 1.5f : 0.6f);
            }
        }
    }

    @Override
    public int immunityTicks() {
        return 12;
    }

    @Override
    public Coach coach(int t, Actor me) {
        float distance = me.distanceXZ(0, SOURCE_Z);
        for (int r = 0; r < rings.length; r++) {
            float radius = radiusOf(r, t);
            if (radius < -1 || radius >= REACH) continue;
            float ahead = distance - radius;
            if (high[r] && Math.abs(ahead) < 1.5f) return Coach.duck();
            if (!high[r]) {
                float ticks = (ahead - 0.55f) / ringSpeed();
                if (ticks <= 2.6f && ahead > -0.2f) return Coach.jumpNow();
            }
        }
        return new Coach(null, null, false, false, false, "Jump orange, sneak under purple");
    }
}
