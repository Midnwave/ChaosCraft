package com.blockforge.chaoscraft.modes.bluemoon.attacks.display;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

import static com.blockforge.chaoscraft.modes.bluemoon.attacks.display.MoonKit.*;

/**
 * You stand inside the skeleton of a whale that swam between worlds. Its ribs slam down in pairs, all
 * but one pair, sometimes keeping one side of another. Find the ribs that are not glowing and get under.
 */
final class WhaleRibs extends ZoneScript {
    private static final int PAIRS = 5;
    private static final float SPACE = 3, WIDE = 6;

    private final Bone[][] ribs = new Bone[PAIRS][2];
    private final Bone[][] marks = new Bone[PAIRS][2];
    private Bone spine, skull;
    private int[] open, half, halfSide;
    private int bites, gap;

    @Override
    protected void build() {
        bites = Math.round(stage.option("bites"));
        gap = Math.max(26, Math.round(stage.option("gap-ticks") / stage.speed()));
        open = new int[bites];
        half = new int[bites];
        halfSide = new int[bites];
        int at = 2;
        for (int i = 0; i < bites; i++) {
            int step = (stage.random.nextBoolean() ? 1 : 2) * (stage.random.nextBoolean() ? 1 : -1);
            int next = at + step;
            if (next < 0 || next >= PAIRS) next = at - step;
            open[i] = next;
            at = next;
            // Now and then a second pair only half closes
            half[i] = stage.random.nextInt(3) == 0 ? (open[i] + 1 + stage.random.nextInt(PAIRS - 1)) % PAIRS : -1;
            halfSide[i] = stage.random.nextInt(2);
        }
        float s = stage.size();
        for (int p = 0; p < PAIRS; p++) {
            for (int k = 0; k < 2; k++) {
                float side = k == 0 ? -1 : 1;
                ribs[p][k] = bone();
                // Built lying shut, hinged at its outer end, reaching in toward the spine
                float[][] curve = {{0, 0.3f}, {1.5f, 1.1f * s}, {3.2f, 1.35f * s}, {4.8f, 1f * s}, {6f, 0.25f}};
                for (int i = 0; i < curve.length - 1; i++) {
                    float thick = (0.85f - i * 0.12f) * s;
                    beam(ribs[p][k], "bone_block", -side * curve[i][0], curve[i][1], 0, -side * curve[i + 1][0],
                            curve[i + 1][1], 0, thick);
                }
                ribs[p][k].add(box("crying_obsidian", -side * 3.2f, 0.85f * s, 0, 0.3f, 0.8f, 0.3f));
                marks[p][k] = bone();
                marks[p][k].add(box("red_stained_glass", -side * 3, 0.06f, 0, 6, 0.08f, 2.4f));
            }
        }
        spine = bone();
        for (int i = 0; i < 17; i++) {
            float z = -8 + i;
            spine.add(box("bone_block", 0, 8.4f + 0.3f * sin(i * 0.7), z, 0.9f, 0.8f, 0.75f));
            if (i % 2 == 0) spine.add(box("bone_block", 0, 9.1f + 0.3f * sin(i * 0.7), z, 0.3f, 1.1f, 0.3f).rotX(-0.35));
        }
        skull = bone();
        skull.add(box("bone_block", 0, 0, 1.2f, 3.4f * s, 1.6f, 2.6f));
        skull.add(box("bone_block", 0, -0.5f, 3.4f, 2.2f * s, 0.8f, 2.2f));
        skull.add(box("bone_block", 0, -1.6f, 3f, 2f * s, 0.4f, 3f).rotX(0.25));
        for (int side = -1; side <= 1; side += 2) {
            skull.add(box("black_concrete", side * 1.72f * s, 0.2f, 1.6f, 0.15f, 0.7f, 0.7f));
            skull.add(box("sea_lantern", side * 1.8f * s, 0.2f, 1.6f, 0.12f, 0.3f, 0.3f));
        }
        rail(fence(0));
    }

    @Override
    public Fence fence(int t) {
        return Fence.box(0, 0, WIDE - 0.2f, 7.1f);
    }

    private int slam(int i) {
        return stage.warn() + gap + i * gap;
    }

    @Override
    public int duration() {
        return slam(bites - 1) + 30;
    }

    private static float rowZ(int pair) {
        return (pair - (PAIRS - 1) / 2f) * SPACE;
    }

    private boolean shuts(int bite, int pair, int side) {
        if (pair == open[bite]) return false;
        return pair != half[bite] || side != halfSide[bite];
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        for (int i = 0; i < bites; i++) {
            if (t < slam(i) || t >= slam(i) + 4) continue;
            for (int p = 0; p < PAIRS; p++) {
                for (int k = 0; k < 2; k++) {
                    if (!shuts(i, p, k)) continue;
                    float side = k == 0 ? -1 : 1;
                    hits.add(new Hit.Rect(side * WIDE / 2, rowZ(p), WIDE / 2 - (k == halfSideOf(i, p) ? 0.3f : 0), 1.45f, 0, 0, 2.6f));
                }
            }
        }
        return hits;
    }

    /** When a pair only half shuts, the shut side stops a little short of the middle. */
    private int halfSideOf(int bite, int pair) {
        return pair == half[bite] ? 1 - halfSide[bite] : -1;
    }

    /** Make for the pair that stays open next; it is never more than two ribs from the last one. */
    @Override
    public Coach coach(int t, Actor me) {
        for (int i = 0; i < bites; i++) {
            if (t >= slam(i) + 4) continue;
            return Coach.run(clamp(me.pos.x, -4, 4), rowZ(open[i]), "Get under the open ribs");
        }
        return Coach.NONE;
    }

    @Override
    protected void show(int t, Frame f) {
        float rise = smooth(t / 24f);
        f.bone(spine).at(0, 8 * (1 - rise), 0);
        int bite = bites - 1;
        for (int i = bites - 1; i >= 0; i--) {
            if (t < slam(i) + 14) bite = i;
        }
        int strike = slam(bite);
        int since = t - strike;
        f.bone(skull).at(0, 7.6f + 8 * (1 - rise), 8.2f).rotX(since >= -4 && since < 6 ? 0.25f : 0.02f * sin(t * 0.1));
        for (int p = 0; p < PAIRS; p++) {
            for (int k = 0; k < 2; k++) {
                float side = k == 0 ? -1 : 1;
                boolean shut = shuts(bite, p, k);
                float raised = 1;
                if (shut && since >= -6 && since < 14) raised = since < 0 ? smooth(-since / 6f) : smooth((since - 5) / 9f);
                float lift = 1.38f;
                if (shut && since >= -gap + 8 && since < -6) lift += 0.07f * sin(t * 1.7);
                f.bone(ribs[p][k]).at(side * WIDE, -6 * (1 - rise), rowZ(p)).rotZ(-side * lift * raised);
                if (shut && since >= -gap + 8 && since < 0 && t >= stage.warn() && t % 8 < 5) {
                    f.bone(marks[p][k]).at(side * WIDE, 0, rowZ(p));
                } else f.bone(marks[p][k]).hide();
                if (shut && since == 0) {
                    f.particle("EXPLOSION", side * 3, 0.5f, rowZ(p), 2, 0.6f);
                    f.particle("WHITE_ASH", side * 3, 0.5f, rowZ(p), 30, 1.4f);
                }
            }
        }
        if (t >= stage.warn()) {
            if (since == -gap + 8) f.sound("block.stone.break", 0, 4, 0, 5f, 0.5f);
            if (since == 0) {
                f.sound("entity.generic.explode", 0, 1, rowZ(open[bite]), 3f, 0.6f);
                f.sound("block.anvil.land", 0, 1, rowZ(open[bite]), 2f, 0.5f);
            }
        }
        if (t % 4 == 0) f.particle("SCULK_SOUL", (t * 37 % 120) / 10f - 6, 1 + (t % 5), (t * 53 % 150) / 10f - 7.5f, 2, 0.3f);
        if (t == 2) f.sound("entity.ravager.roar", 0, 6, 8, 4f, 0.5f);
    }
}
