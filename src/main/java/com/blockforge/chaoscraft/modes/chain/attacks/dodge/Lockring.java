package com.blockforge.chaoscraft.modes.chain.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;

/**
 * Two rings of iron drop around you, one inside the other, and shrink. Each has one gap and they turn
 * opposite ways: through the inner one first, then round to the outer one.
 */
public class Lockring extends DodgeScript {
    private static final int SEGMENTS = 36;
    private static final float HEIGHT = 2.5f;
    private static final float SHRINK = 5.65f;

    private final Bone[][] walls = new Bone[2][SEGMENTS];
    private final Bone[] gapMarks = new Bone[2];
    private Bone padlock;
    private final float[] gapStart = new float[2];
    private float turn;

    @Override
    protected void build() {
        turn = (stage.random.nextBoolean() ? 1 : -1) * 0.012f * stage.speed();
        for (int ring = 0; ring < 2; ring++) {
            gapStart[ring] = stage.random.nextFloat() * 6.283f;
            for (int i = 0; i < SEGMENTS; i++) {
                walls[ring][i] = bone()
                        .add(Part.box(i % 3 == 0 ? "netherite_block" : "iron_block", 0, HEIGHT / 2, 0, 0.3f, HEIGHT, 1f))
                        .add(Part.box("polished_blackstone", 0, HEIGHT + 0.14f, 0, 0.55f, 0.28f, 1f).ghost())
                        .add(Part.box("polished_blackstone", 0, 0.14f, 0, 0.55f, 0.28f, 1f).ghost());
            }
            gapMarks[ring] = bone().addAll(Shapes.disc("lime_stained_glass", 0.9f, 0.07f, 0.05f, 4));
            gapMarks[ring].parts.forEach(Part::ghost);
        }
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

    /** Ring 0 is the inner one. */
    private float radiusAt(int ring, int t) {
        float big = (ring == 0 ? 6f : 10.5f) * stage.size();
        return big - SHRINK * stage.size() * clamp01((t - stage.warn()) / (float) closeTicks());
    }

    private float gapAt(int ring, int t) {
        return gapStart[ring] + (ring == 0 ? turn : -turn) * Math.max(0, t - stage.warn());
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
        float half = (float) Math.toRadians(stage.option("gap-degrees")) / 2;

        for (int ring = 0; ring < 2; ring++) {
            float radius = radiusAt(ring, t);
            float gap = gapAt(ring, t);
            float length = (float) (2 * Math.PI * radius / SEGMENTS) * 1.08f;
            for (int i = 0; i < SEGMENTS; i++) {
                float a = 6.2831853f * i / SEGMENTS;
                Frame.State state = f.bone(walls[ring][i]).at(cos(a) * radius, y, sin(a) * radius).rotY(-a)
                        .scale(1, 1, length);
                if (Math.abs(wrap(a - gap)) < half) state.hide();
                else if (fall >= 1 && t < warn + closeTicks() + 6) state.danger();
            }
            f.bone(gapMarks[ring]).at(cos(gap) * radius, 0, sin(gap) * radius);
            if (t >= warn && t % 4 == 0) f.dust(0x55FF55, cos(gap) * radius, 1f, sin(gap) * radius, 6, 0.4f, 1.4f);
        }
        f.bone(padlock).at(0, 4.5f + 0.3f * sin(t * 0.15), 0).rotY(t * 0.05).scale(t < warn + closeTicks() ? 1 : 0);

        if (t == (int) (warn * 0.6f)) {
            f.sound("block.anvil.land", 0, 0, 0, 3f, 0.6f);
            for (int i = 0; i < 16; i++) {
                double a = 2 * Math.PI * i / 16;
                f.particle("CAMPFIRE_COSY_SMOKE", cos(a) * radiusAt(1, t), 0.2f, sin(a) * radiusAt(1, t), 2, 0.4f);
            }
        }
        if (t >= warn && t % 16 == 0) {
            f.sound("block.chain.step", 0, 1, 0, 3f, 0.5f + 1.2f * clamp01((t - warn) / (float) closeTicks()));
        }
        if (t == warn + closeTicks()) f.sound("block.iron_door.close", 0, 1, 0, 3f, 0.5f);
    }

    @Override
    public int immunityTicks() {
        return 16;
    }

    @Override
    public Coach coach(int t, Actor me) {
        float distance = (float) Math.sqrt(me.pos.x * me.pos.x + me.pos.z * me.pos.z);
        float mine = (float) Math.atan2(me.pos.z, me.pos.x);
        float inner = radiusAt(0, t);
        float outer = radiusAt(1, t);
        int ring = distance < inner + 0.8f ? 0 : distance < outer + 0.8f ? 1 : 2;
        if (ring == 2) return new Coach(null, null, false, false, false, "Out. Stay clear");

        float wall = ring == 0 ? inner : outer;
        int reach = Math.round(Math.max(0, wall - distance) / 0.3f);
        float gap = gapAt(ring, t + reach);
        float away = wrap(gap - mine);
        // Where to walk round while the gap is still off to the side
        float lane = ring == 0 ? Math.min(distance, inner - 1.2f) : (inner + outer) / 2;
        boolean lined = Math.abs(away) < (ring == 0 && distance < 1.5f ? 10 : 0.25f);
        if (lined) {
            return Coach.run(cos(gap) * (wall + 2.2f), sin(gap) * (wall + 2.2f), "Out through the green gap");
        }
        float next = mine + Math.max(-0.5f, Math.min(0.5f, away));
        return Coach.run(cos(next) * lane, sin(next) * lane, "Get level with the gap");
    }
}
