package com.blockforge.chaoscraft.modes.bluemoon.attacks.reflex;

import com.blockforge.chaoscraft.api.rig.*;

import static com.blockforge.chaoscraft.modes.bluemoon.attacks.display.MoonKit.*;

/**
 * The drowned walk past with their lanterns, row after row, shoulder to shoulder but for one space in
 * each. Weave: the space is never in the same place twice.
 */
final class LanternProcession extends Snap {
    private static final float FROM = 10, END = -5, SIDE = 5.4f;
    private static final int POOL = 8, WALKERS = 6;

    private static final class Row {
        int out;
        float gap;
    }

    private Row[] rows;
    private float v, width;
    private final Bone[] left = new Bone[POOL], right = new Bone[POOL];
    private Bone path;

    @Override
    protected void build() {
        v = clamp(0.2f * stage.speed(), 0.14f, 0.32f);
        width = stage.option("gap") * clamp(stage.size(), 0.9f, 1.25f);
        int count = Math.round(stage.option("rows"));
        int step = beat(stage.option("row-ticks"), 14);
        float thick = 0.4f * Math.min(1.2f, stage.size());
        // How far the space can move and still be walked to between two rows
        float free = step - (thick + 0.6f) / v - 1;
        float most = clamp(free * 0.22f, 0.7f, 3f), least = Math.min(1.5f, most * 0.75f);
        rows = new Row[count];
        float gap = 0;
        for (int i = 0; i < count; i++) {
            Row row = new Row();
            row.out = stage.warn() + i * step;
            float shift = least + stage.random.nextFloat() * (most - least);
            float side = stage.random.nextBoolean() ? 1 : -1;
            if (i == 0) shift = Math.max(1.6f, shift);
            if (Math.abs(gap + side * shift) > 2.4f) side = -side;
            gap = clamp(gap + side * shift, -2.4f, 2.4f);
            row.gap = gap;
            rows[i] = row;
            float g = gap;
            sweep(row.out, row.out, Math.round((FROM - END) / v), null, t -> wall(row, t, -SIDE, g - width / 2 - thick / 2, thick));
            sweep(row.out, row.out, Math.round((FROM - END) / v), null, t -> wall(row, t, g + width / 2 + thick / 2, SIDE, thick));
        }
        for (int i = 0; i < POOL; i++) {
            left[i] = walkers(bone(), -1);
            right[i] = walkers(bone(), 1);
        }
        path = bone();
        for (int side = -1; side <= 1; side += 2) {
            for (int k = 0; k < 6; k++) {
                path.add(box("polished_blackstone", side * 4.3f, 0.4f, -4 + k * 2.8f, 0.24f, 0.8f, 0.24f));
                path.add(box("lantern", side * 4.3f, 0.98f, -4 + k * 2.8f, 0.36f, 0.4f, 0.36f));
            }
            path.add(box("dark_prismarine", side * 4.3f, 0.04f, 3, 0.5f, 0.08f, 15));
        }
        rail(fence(0));
    }

    /** Ghost bearers standing outward from the edge of the space, each with a lantern held up. */
    private static Bone walkers(Bone bone, int side) {
        for (int k = 0; k < WALKERS; k++) {
            float x = side * (0.3f + k * 0.85f);
            bone.add(box(k % 2 == 0 ? "light_blue_stained_glass" : "cyan_stained_glass", x, 0.6f, 0, 0.5f, 1.2f, 0.36f));
            bone.add(box("white_stained_glass", x, 1.45f, 0, 0.34f, 0.36f, 0.34f));
            bone.add(box("soul_lantern", x - side * 0.14f, 1.0f, -0.3f, 0.3f, 0.36f, 0.3f));
        }
        return bone;
    }

    private Hit wall(Row row, int t, float from, float to, float thick) {
        float z = FROM - v * (t - row.out);
        return new Hit.Lane(from, z, to, z, thick, 0, 2.2f);
    }

    @Override
    public Fence fence(int t) {
        return Fence.box(0, 0, 3.4f, 1.4f);
    }

    @Override
    public Coach coach(int t, Actor me) {
        // Line up with the space in the next row that has not gone by yet
        for (Row row : rows) {
            if (FROM - v * (t - row.out) > me.pos.z - 0.75f) return Coach.run(row.gap, 0, "Through the space!");
        }
        return Coach.NONE;
    }

    @Override
    public int duration() {
        return rows[rows.length - 1].out + Math.round((FROM - END) / v) + 6;
    }

    @Override
    protected void play(int t, Frame f) {
        on(f, path).at(0, -1.4f * (1 - smooth(t / 14f)), 0);
        for (int i = 0; i < rows.length; i++) {
            Row row = rows[i];
            float z = FROM - v * (t - row.out);
            if (t < row.out || z < END) continue;
            float bob = sin(t * 0.25 + i) * 0.06f;
            on(f, left[i % POOL]).at(row.gap - width / 2, bob, z);
            on(f, right[i % POOL]).at(row.gap + width / 2, -bob, z);
            if (t % 4 == 0) {
                f.particle("SOUL", row.gap - width / 2 - 0.4f, 1.3f, z, 1, 0.1f);
                f.particle("SOUL", row.gap + width / 2 + 0.4f, 1.3f, z, 1, 0.1f);
                dustLine(f, FROST, row.gap - 0.3f, 0.12f, z, row.gap + 0.3f, 0.12f, z, 3);
            }
            if (t == row.out) f.sound("block.bell.use", row.gap, 1, z, 2.5f, 1.3f);
        }
        if (t % 17 == 0 && t >= stage.warn()) f.sound("entity.drowned.ambient_water", 0, 1, 4, 1.6f, 0.7f);
    }
}
