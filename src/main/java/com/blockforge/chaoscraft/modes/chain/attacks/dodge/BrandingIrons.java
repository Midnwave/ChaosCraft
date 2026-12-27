package com.blockforge.chaoscraft.modes.chain.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

/**
 * Branding irons as big as a room hang over you, one after another, each forged into a different shape.
 * Read the shape, find a hole in it and stand there while it stamps.
 */
public class BrandingIrons extends ZoneScript {
    private static final int FALL = 6, LIFT = 12;
    private static final float HOVER = 6.5f;

    /** A straight bar of the brand, in the iron's own space. */
    private record Bar(float x1, float z1, float x2, float z2, float width) {}

    /** A round band of the brand; radius zero is a solid dot. */
    private record Loop(float radius, float width) {}

    private record Shape(List<Bar> bars, List<Loop> loops) {}

    private int count, hot;
    private int[] kinds, starts, warnings;
    private Bone[] irons, scorches;
    private float[][] at;
    private double[] turns;

    @Override
    protected void build() {
        count = Math.round(stage.option("stamps"));
        hot = Math.round(stage.option("hot-ticks"));
        kinds = new int[count];
        starts = new int[count];
        warnings = new int[count];
        irons = new Bone[count];
        scorches = new Bone[count];
        at = new float[count][];
        turns = new double[count];
        int start = 0;
        int last = -1;
        for (int i = 0; i < count; i++) {
            int kind;
            do kind = stage.random.nextInt(5);
            while (kind == last);
            kinds[i] = last = kind;
            turns[i] = stage.random.nextDouble() * Math.PI * 2;
            warnings[i] = Math.max(26, Math.round(stage.warn() * (i == 0 ? 1.2f : 1f)));
            starts[i] = start;
            start += warnings[i] + FALL + hot + LIFT;
            irons[i] = iron(shape(kind));
            scorches[i] = scorch(shape(kind));
        }
        rail(fence(0));
    }

    private Shape shape(int kind) {
        float s = stage.size();
        List<Bar> bars = new ArrayList<>();
        List<Loop> loops = new ArrayList<>();
        switch (kind) {
            // A cross: the four quarters are free
            case 0 -> {
                bars.add(new Bar(-4.6f * s, 0, 4.6f * s, 0, 1.6f * s));
                bars.add(new Bar(0, -4.6f * s, 0, 4.6f * s, 1.6f * s));
            }
            // Two rings: the eye, or the band between them
            case 1 -> {
                loops.add(new Loop(1.8f * s, 0.9f * s));
                loops.add(new Loop(4.6f * s, 1.0f * s));
            }
            // A three-barred grill: between the bars
            case 2 -> {
                for (int i = -1; i <= 1; i++) bars.add(new Bar(i * 3f * s, -4f * s, i * 3f * s, 4f * s, 1.4f * s));
            }
            // A square frame round a stud: the moat between
            case 3 -> {
                float h = 3.7f * s;
                bars.add(new Bar(-h, -h, h, -h, 1.3f * s));
                bars.add(new Bar(-h, h, h, h, 1.3f * s));
                bars.add(new Bar(-h, -h, -h, h, 1.3f * s));
                bars.add(new Bar(h, -h, h, h, 1.3f * s));
                loops.add(new Loop(0, 2.2f * s));
            }
            // A five-spoked star: the wedges between the spokes
            default -> {
                for (int i = 0; i < 5; i++) {
                    double a = Math.PI * 2 * i / 5;
                    bars.add(new Bar(0, 0, sin(a) * 4.8f * s, cos(a) * 4.8f * s, 1.2f * s));
                }
            }
        }
        return new Shape(bars, loops);
    }

    private Bone iron(Shape shape) {
        Bone bone = bone();
        for (Bar bar : shape.bars) {
            IronWorks.beam(bone, "magma_block", bar.x1, 0.18f, bar.z1, bar.x2, 0.18f, bar.z2, 0.36f)
                    .half.x = bar.width / 2;
            IronWorks.beam(bone, "netherite_block", bar.x1, 0.55f, bar.z1, bar.x2, 0.55f, bar.z2, 0.38f)
                    .half.x = bar.width * 0.4f;
        }
        for (Loop loop : shape.loops) {
            if (loop.radius == 0) {
                IronWorks.disc(bone, "magma_block", loop.width / 2, 0.36f, 0.18f);
                IronWorks.disc(bone, "netherite_block", loop.width * 0.4f, 0.38f, 0.55f);
            } else {
                int pieces = Math.max(16, Math.round(loop.radius * 7));
                IronWorks.ring(bone, "magma_block", loop.radius, pieces, loop.width, 0.36f, 0.18f);
                IronWorks.ring(bone, "netherite_block", loop.radius, pieces, loop.width * 0.8f, 0.38f, 0.55f);
            }
        }
        // The shank it hangs by
        IronWorks.box(bone, "iron_block", 0, 3.6f, 0, 0.45f, 5.8f, 0.45f);
        IronWorks.box(bone, "polished_deepslate", 0, 0.9f, 0, 1.0f, 0.4f, 1.0f);
        IronWorks.box(bone, "stripped_dark_oak_log[axis=x]", 0, 6.8f, 0, 2.2f, 0.7f, 0.7f);
        return bone;
    }

    private Bone scorch(Shape shape) {
        Bone bone = bone();
        for (Bar bar : shape.bars) {
            IronWorks.beam(bone, "orange_stained_glass", bar.x1, 0.05f, bar.z1, bar.x2, 0.05f, bar.z2, 0.08f)
                    .half.x = bar.width / 2;
        }
        for (Loop loop : shape.loops) {
            if (loop.radius == 0) IronWorks.disc(bone, "orange_stained_glass", loop.width / 2, 0.08f, 0.05f);
            else IronWorks.ring(bone, "orange_stained_glass", loop.radius, 24, loop.width, 0.08f, 0.05f);
        }
        return bone;
    }

    /** Where on the shape the target is made to start: always under hot metal. */
    private float[] onMetal(int kind) {
        float s = stage.size();
        return switch (kind) {
            case 1 -> new float[]{0, 1.8f * s};
            case 2 -> new float[]{(stage.random.nextInt(3) - 1) * 3f * s, 0};
            default -> new float[]{0, 0};
        };
    }

    private void aim(int i) {
        float[] local = onMetal(kinds[i]);
        float sin = sin(turns[i]);
        float cos = cos(turns[i]);
        at[i] = new float[]{stage.target.pos.x - (local[0] * cos + local[1] * sin),
                stage.target.pos.z - (-local[0] * sin + local[1] * cos)};
        replan();
    }

    @Override
    public Fence fence(int t) {
        return Fence.circle(0, 0, 6.8f);
    }

    @Override
    public int duration() {
        return starts[count - 1] + warnings[count - 1] + FALL + hot + LIFT + 6;
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            int lands = starts[i] + warnings[i] + FALL;
            if (at[i] == null || t < lands - 1 || t >= lands + hot) continue;
            Shape shape = shape(kinds[i]);
            float sin = sin(turns[i]);
            float cos = cos(turns[i]);
            for (Bar bar : shape.bars) {
                hits.add(new Hit.Lane(at[i][0] + bar.x1 * cos + bar.z1 * sin, at[i][1] - bar.x1 * sin + bar.z1 * cos,
                        at[i][0] + bar.x2 * cos + bar.z2 * sin, at[i][1] - bar.x2 * sin + bar.z2 * cos,
                        bar.width, 0, 3));
            }
            for (Loop loop : shape.loops) {
                hits.add(loop.radius == 0 ? new Hit.Circle(at[i][0], at[i][1], loop.width / 2, 0, 3)
                        : new Hit.Ring(at[i][0], at[i][1], loop.radius, loop.width, 0, 3));
            }
        }
        return hits;
    }

    @Override
    protected void show(int t, Frame f) {
        for (int i = 0; i < count; i++) {
            if (t == starts[i]) aim(i);
            Frame.State iron = f.bone(irons[i]);
            Frame.State scorch = f.bone(scorches[i]);
            int tick = t - starts[i];
            int lands = warnings[i] + FALL;
            if (tick < 0 || tick > lands + hot + LIFT) iron.hide();
            if (tick < lands || tick > lands + 30) scorch.hide();
            else scorch.at(at[i][0], 0, at[i][1]).rotY(turns[i]);
            if (tick < 0 || tick > lands + hot + LIFT) continue;

            float y;
            if (tick < warnings[i]) y = HOVER + 6 * (1 - smooth(tick / 8f));
            else if (tick < lands) y = HOVER * (1 - ((tick - warnings[i] + 1f) / FALL) * ((tick - warnings[i] + 1f) / FALL));
            else if (tick < lands + hot) y = 0;
            else y = 14 * smooth((tick - lands - hot) / (float) LIFT);
            iron.at(at[i][0], Math.max(0, y), at[i][1]).rotY(turns[i]);

            if (tick == 2) {
                f.sound("item.firecharge.use", at[i][0], HOVER, at[i][1], 3f, 0.6f);
                f.sound("block.chain.place", at[i][0], HOVER, at[i][1], 3f, 0.6f);
            }
            if (tick < warnings[i] && tick % 5 == 0) f.particle("FLAME", at[i][0], y, at[i][1], 6, 2.2f);
            if (tick == warnings[i] - 8) f.sound("block.respawn_anchor.charge", at[i][0], HOVER, at[i][1], 3f, 1.4f);
            if (tick == lands) {
                f.sound("item.mace.smash_ground_heavy", at[i][0], 0, at[i][1], 3f, 0.7f);
                f.sound("block.fire.extinguish", at[i][0], 0, at[i][1], 3f, 0.5f);
                f.particle("LAVA", at[i][0], 0.3f, at[i][1], 30, 2.5f);
                f.particle("LARGE_SMOKE", at[i][0], 0.5f, at[i][1], 30, 2.5f);
            }
        }
    }
}
