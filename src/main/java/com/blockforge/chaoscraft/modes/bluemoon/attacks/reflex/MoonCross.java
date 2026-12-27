package com.blockforge.chaoscraft.modes.bluemoon.attacks.reflex;

import com.blockforge.chaoscraft.api.rig.*;

import static com.blockforge.chaoscraft.modes.bluemoon.attacks.display.MoonKit.*;

/**
 * Lances of moonlight hang over you in a cross, straight or slanted, then fall. Step off the arms: across
 * the corner for a straight cross, straight ahead for a slanted one. Some turn before they drop.
 */
final class MoonCross extends Snap {
    private static final float ARM = 6.5f;
    private static final int LANCES = 4, FALL = 4, LIE = 7;

    private static final class Mark {
        int at, turns, strikes;
        float x, z, first;
        boolean twists, placed, settled;
    }

    private Mark[] marks;
    private float width;
    private final Bone[][] lances = new Bone[4][LANCES];
    private Bone seal;

    @Override
    protected void build() {
        width = 1.1f * stage.size();
        int count = Math.round(stage.option("marks"));
        float lock = stage.option("lock-ticks") / stage.speed();
        float chance = stage.option("twist-chance");
        marks = new Mark[count];
        int t = stage.warn();
        boolean slant = stage.random.nextBoolean();
        for (int i = 0; i < count; i++) {
            Mark mark = new Mark();
            int warn = Math.max(13, Math.round(lock * (1 - 0.25f * i / count)));
            mark.twists = i > 1 && stage.random.nextFloat() < chance;
            // A turning one is held up a little longer, so there is still time once it settles
            int whole = mark.twists ? warn + 10 : warn;
            mark.at = t;
            mark.turns = mark.twists ? t + 9 : t;
            mark.strikes = t + whole;
            slant = i % 2 == 0 ? stage.random.nextBoolean() : !slant;
            mark.first = slant ? PI / 4 : 0;
            t = mark.strikes + LIE + Math.max(2, 8 - i);
            marks[i] = mark;
        }
        for (int a = 0; a < 4; a++) {
            for (int k = 0; k < LANCES; k++) {
                Bone lance = bone();
                lance.add(box("sea_lantern", 0, 0.75f, 0, 0.16f, 1.5f, 0.16f));
                lance.add(box("packed_ice", 0, 0.05f, 0, 0.34f, 0.5f, 0.34f).rotY(PI / 4));
                lance.add(box("light_blue_stained_glass", 0, 1.55f, 0, 0.5f, 0.3f, 0.06f));
                lance.add(box("light_blue_stained_glass", 0, 1.55f, 0, 0.06f, 0.3f, 0.5f));
                lances[a][k] = lance;
            }
        }
        seal = bone();
        ring(seal, "blue_ice", 0.8f, 14, 0.16f, 0.06f, 0.06f);
        for (int k = 0; k < 4; k++) seal.add(box("sea_lantern", 0, 0.08f, 0, 0.14f, 0.06f, 1.4f).rotY(k * PI / 4));
        rail(fence(0));
    }

    @Override
    public Fence fence(int t) {
        return Fence.circle(0, 0, 4);
    }

    @Override
    public int duration() {
        return marks[marks.length - 1].strikes + LIE + 14;
    }

    private float turned(Mark mark) {
        return mark.twists ? PI / 4 - mark.first : mark.first;
    }

    private Hit.Lane arm(Mark mark, float a, int pair) {
        float b = a + pair * PI / 2;
        float dx = sin(b) * ARM, dz = cos(b) * ARM;
        return new Hit.Lane(mark.x - dx, mark.z - dz, mark.x + dx, mark.z + dz, width, 0, 2.6f);
    }

    @Override
    protected void play(int t, Frame f) {
        Mark mark = null;
        for (Mark next : marks) {
            if (t >= next.at) mark = next;
        }
        if (mark == null) return;
        if (!mark.placed) {
            mark.placed = true;
            mark.x = tx();
            mark.z = tz();
            f.sound("block.beacon.activate", mark.x, 2, mark.z, 2, 2);
        }
        if (t >= mark.turns && !mark.settled) {
            mark.settled = true;
            float a = turned(mark);
            for (int pair = 0; pair < 2; pair++) blow(t, mark.strikes, 3, arm(mark, a, pair));
            if (mark.twists) f.sound("block.grindstone.use", mark.x, 2, mark.z, 2.5f, 1.6f);
        }
        if (t >= mark.strikes + LIE + 2) return;
        float a = mark.first;
        if (mark.twists) a = lerp(mark.first, turned(mark), smooth((t - mark.turns + 4) / 8f));
        float height = 3.2f;
        if (t >= mark.strikes - FALL) height = 3.2f * (1 - clamp((t - mark.strikes + FALL) / (float) FALL, 0, 1));
        float in = smooth((t - mark.at) / 6f);
        for (int arm = 0; arm < 4; arm++) {
            float b = a + arm * PI / 2;
            for (int k = 0; k < LANCES; k++) {
                float r = 0.9f + k * 1.55f;
                on(f, lances[arm][k]).at(mark.x + sin(b) * r, height + 0.2f, mark.z + cos(b) * r).rotY(b).scale(in, 1, in);
            }
        }
        on(f, seal).at(mark.x, 0, mark.z).rotY(a);
        if (t < mark.strikes && t % 3 == 0) {
            for (int pair = 0; pair < 2; pair++) {
                Hit.Lane lane = arm(mark, a, pair);
                dustLine(f, SILVER, lane.x1(), 0.15f, lane.z1(), lane.x2(), 0.15f, lane.z2(), 16);
            }
        }
        if (t == mark.strikes) {
            f.sound("block.glass.break", mark.x, 0.5f, mark.z, 2.5f, 0.6f);
            f.sound("entity.generic.explode", mark.x, 0.5f, mark.z, 1.4f, 1.4f);
            for (int arm = 0; arm < 4; arm++) {
                float b = a + arm * PI / 2;
                for (int k = 1; k < 5; k++) f.particle("SNOWFLAKE", mark.x + sin(b) * k * 1.4f, 0.3f, mark.z + cos(b) * k * 1.4f, 6, 0.35f);
            }
        }
    }
}
