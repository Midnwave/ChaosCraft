package com.blockforge.chaoscraft.modes.devilsdream.attacks.display;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

import static com.blockforge.chaoscraft.modes.devilsdream.attacks.display.Toys.*;

/**
 * A storybook stands closed in the middle of the room, then falls open on you. Each page has a window
 * cut out of it: be where a window will land. Between chapters the ribbon bookmark sweeps the floor.
 */
final class BedtimeStory extends NightScript {
    private static final float WIDE = 8;
    private static final float DEEP = 6.6f;
    private static final float RIBBON_SPEED = 0.36f;

    private record Page(int chapter, int side, float x, float z, Bone bone) {}

    private final List<Page> pages = new ArrayList<>();
    private Bone cover, spine, ribbon;
    private int chapters, period, first;
    private float window;
    private boolean ribbons;

    @Override
    protected void build() {
        chapters = Math.round(stage.option("chapters"));
        window = stage.option("window") * Math.max(0.9f, Math.min(1.3f, stage.size()));
        ribbons = stage.option("ribbon") >= 0.5f;
        period = Math.max(lead() + 22, ticks(72));
        first = stage.warn() + lead();

        cover = bone();
        for (int side = -1; side <= 1; side += 2) {
            box(cover, "brown_wool", side * (WIDE + 0.5f) / 2, 0.02f, 0, WIDE + 0.5f, 0.03f, DEEP * 2 + 1);
            box(cover, "birch_planks", side * (WIDE + 0.2f), 0.3f, 0, 0.3f, 0.55f, DEEP * 2);
            box(cover, "gold_block", side * (WIDE + 0.45f), 0.1f, DEEP + 0.4f, 0.6f, 0.2f, 0.6f);
            box(cover, "gold_block", side * (WIDE + 0.45f), 0.1f, -DEEP - 0.4f, 0.6f, 0.2f, 0.6f);
        }
        spine = bone();
        box(spine, "brown_wool", 0, 0.14f, 0, 0.35f, 0.24f, DEEP * 2 + 1.1f);

        // Where the reader is likely to be, so the next window is always within reach
        float spotX = 0, spotZ = 0;
        for (int c = 0; c < chapters; c++) {
            boolean both = c % 2 == 1;
            int lone = stage.random.nextBoolean() ? 1 : -1;
            float bestX = 0, bestZ = 0;
            double best = Double.MAX_VALUE;
            for (int side : both ? new int[]{-1, 1} : new int[]{lone}) {
                float x = 0, z = 0;
                for (int tries = 0; tries < 30; tries++) {
                    x = side * roll(2.0f, 4.2f);
                    z = roll(-3, 3);
                    double gone = Math.hypot(x - spotX, z - spotZ);
                    if (gone > 2.5 && (gone < 6.5 || both && side == 1 && best < 6.5)) break;
                }
                Bone page = page(side, x, z, c);
                pages.add(new Page(c, side, x, z, page));
                double gone = Math.hypot(x - spotX, z - spotZ);
                if (gone < best) {
                    best = gone;
                    bestX = x;
                    bestZ = z;
                }
            }
            spotX = bestX;
            spotZ = bestZ;
        }
        ribbon = bone();
        box(ribbon, "red_wool", 0, 0.3f, 0, WIDE * 2, 0.3f, 0.5f);
        box(ribbon, "red_concrete", 0, 0.48f, 0, WIDE * 2, 0.08f, 0.2f);
        for (int side = -1; side <= 1; side += 2) box(ribbon, "gold_block", side * (WIDE + 0.3f), 0.35f, 0, 0.6f, 0.6f, 0.6f);
        hold(Fence.box(0, 0, 7, 6));
    }

    private Bone page(int side, float x, float z, int chapter) {
        Bone bone = bone();
        float half = window / 2;
        float inner = Math.abs(x) - half, outer = Math.abs(x) + half;
        String paper = "white_concrete";
        box(bone, paper, side * inner / 2, 0, 0, inner, 0.14f, DEEP * 2);
        box(bone, paper, side * (outer + WIDE) / 2, 0, 0, WIDE - outer, 0.14f, DEEP * 2);
        box(bone, paper, side * Math.abs(x), 0, (z + half + DEEP) / 2, window, 0.14f, DEEP - z - half);
        box(bone, paper, side * Math.abs(x), 0, (z - half - DEEP) / 2, window, 0.14f, z - half + DEEP);
        // The window's frame, and a few lines of writing
        box(bone, "gold_block", x, 0.02f, z + half + 0.1f, window + 0.4f, 0.2f, 0.2f);
        box(bone, "gold_block", x, 0.02f, z - half - 0.1f, window + 0.4f, 0.2f, 0.2f);
        box(bone, "gold_block", x - half - 0.1f, 0.02f, z, 0.2f, 0.2f, window);
        box(bone, "gold_block", x + half + 0.1f, 0.02f, z, 0.2f, 0.2f, window);
        for (int line = -2; line <= 2; line++) {
            float lz = line * 2.3f + 0.3f;
            if (Math.abs(lz - z) < half + 0.5f) continue;
            box(bone, "gray_concrete", side * (WIDE / 2 + 0.2f), 0.09f, lz, WIDE - 1.6f, 0.03f, 0.22f);
        }
        float towerX = side * (Math.abs(x) > 3.1f ? 0.9f : 7.0f);
        String[] tower = {"stone_bricks", "spruce_leaves", "bone_block"};
        String stuff = tower[chapter % tower.length];
        box(bone, stuff, towerX, 0.7f, -4.5f, 1.1f, 1.3f, 0.2f);
        box(bone, stuff, towerX, 1.6f, -4.5f, 0.7f, 0.6f, 0.2f);
        box(bone, "red_concrete", towerX, 2.1f, -4.5f, 0.35f, 0.45f, 0.2f);
        return bone;
    }

    private int falls(int chapter) {
        return first + chapter * period;
    }

    @Override
    public int duration() {
        return falls(chapters - 1) + 40;
    }

    private float ribbonZ(int t) {
        for (int c = 1; c < chapters; c += 2) {
            int since = t - falls(c) - 12;
            if (ribbons && since >= 0) {
                float z = -DEEP + since * Math.max(RIBBON_SPEED, DEEP * 2 / (period - 16f));
                if (z <= DEEP) return c % 4 == 1 ? z : -z;
            }
        }
        return Float.NaN;
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>(9);
        float half = window / 2;
        for (Page page : pages) {
            int when = falls(page.chapter);
            if (t < when || t >= when + 5) continue;
            float inner = Math.abs(page.x) - half, outer = Math.abs(page.x) + half;
            hits.add(new Hit.Rect(page.side * inner / 2, 0, inner / 2, DEEP, 0, 0, 3));
            hits.add(new Hit.Rect(page.side * (outer + WIDE) / 2, 0, (WIDE - outer) / 2, DEEP, 0, 0, 3));
            float above = DEEP - page.z - half, below = page.z - half + DEEP;
            hits.add(new Hit.Rect(page.x, page.z + half + above / 2, half, above / 2, 0, 0, 3));
            hits.add(new Hit.Rect(page.x, page.z - half - below / 2, half, below / 2, 0, 0, 3));
        }
        float z = ribbonZ(t);
        if (!Float.isNaN(z)) hits.add(new Hit.Lane(-WIDE, z, WIDE, z, 0.5f, 0, 0.7f));
        return hits;
    }

    @Override
    protected void show(int t, Frame f) {
        float rise = smooth(t / 20f);
        put(f, cover, 0, -0.5f * (1 - rise), 0);
        put(f, spine, 0, -0.5f * (1 - rise), 0);
        for (Page page : pages) {
            int when = falls(page.chapter);
            int since = t - when;
            if (since < -lead() - 12 || since > 26) {
                f.bone(page.bone).hide();
                continue;
            }
            float up;
            if (since < -lead() + 6) up = 1;
            else if (since < -8) up = 1;
            else if (since < 0) up = -since / 8f;
            else up = smooth((since - 12) / 12f);
            float appear = smooth((since + lead() + 12) / 8f);
            put(f, page.bone, 0, 0.2f - 6 * (1 - appear), 0).rotZ(page.side * PI / 2 * up);
            if (since < 0 && t % 4 == 0) {
                for (int k = 0; k < 8; k++) {
                    float[] at = polar(TAU * k / 8, window * 0.45f);
                    f.dust(0x60FFA0, page.x + at[0], 0.2f, page.z + at[1], 1, 0, 1.4f);
                }
            }
            if (since == -lead()) f.sound("item.book.page_turn", page.side * 3, 3, 0, 4, 0.6f);
            if (since == 0) {
                f.sound("item.book.put", page.side * 4, 0.5f, 0, 4, 0.5f);
                f.sound("block.wood.fall", page.side * 4, 0.5f, 0, 4, 0.5f);
                for (int k = 0; k < 8; k++) {
                    f.particle("POOF", page.side * WIDE, 0.3f, -DEEP + k * DEEP * 2 / 7, 6, 0.4f);
                    f.particle("POOF", page.side * (1 + k), 0.3f, DEEP, 4, 0.3f);
                }
                f.particle("ENCHANT", page.x, 1, page.z, 30, 1);
            }
        }
        float z = ribbonZ(t);
        if (Float.isNaN(z)) {
            f.bone(ribbon).hide();
        } else {
            put(f, ribbon, 0, 0, z);
            if (t % 3 == 0) {
                for (int k = -3; k <= 3; k++) f.dust(0xFF3040, k * 2.2f, 0.5f, z, 1, 0.1f, 1.2f);
            }
            if (t % 8 == 0) f.sound("block.wool.step", 0, 0.5f, z, 3, 0.7f);
        }
        if (t == 4) f.notice("Be where a window will land", 0x60FFA0);
    }
}
