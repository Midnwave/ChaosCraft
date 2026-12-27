package com.blockforge.chaoscraft.modes.bluemoon.attacks.unique;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

import static com.blockforge.chaoscraft.modes.bluemoon.attacks.display.MoonKit.*;

/**
 * A wandering moonlet bends the moon's own light into curves. Straight is no guide: read the whole
 * bowed line before it blazes. A very moonsick target bends the light twice over.
 */
final class GravityLens extends MoonDodge {
    private static final float YARD = 10;
    private static final int PARTS = 9;
    private static final int TELL = 30;
    private static final int BLAZE = 6;

    private static final class Shot {
        int blaze;
        float[][] points;
        float lensX, lensZ;
    }

    private final List<Shot> shots = new ArrayList<>();
    private final Bone[] beams = new Bone[PARTS * 2];
    private Bone lens, moon;
    private int count, gap, next, done;

    @Override
    protected void build() {
        count = Math.round(stage.option("shots"));
        gap = ticks(stage.option("gap-ticks"), 18);
        next = stage.warn();
        for (int i = 0; i < beams.length; i++) {
            beams[i] = bone();
            link(beams[i], "sea_lantern", 1);
        }
        lens = bone();
        ball(lens, "amethyst_block", 0.8f * stage.size(), 2, 0, 0, 0);
        ring(lens, "purple_stained_glass", 1.4f * stage.size(), 20, 0.12f, 0.12f, 0);
        moon = bone();
        UniqueKit.greatMoon(moon, "white_concrete", "light_gray_concrete", 2.4f * stage.size(), 2);
        rail(Fence.circle(0, 0, YARD));
    }

    @Override
    public Fence fence(int t) {
        return t < duration() - 20 ? Fence.circle(0, 0, YARD) : null;
    }

    @Override
    public int duration() {
        return stage.warn() + count * gap + TELL + 40;
    }

    /** A bent line from one side of the yard to the other whose middle falls on (x, z). */
    private Shot bend(int t, float x, float z) {
        Shot shot = new Shot();
        shot.blaze = t + TELL;
        float a = stage.random.nextFloat() * TAU;
        float b = a + PI + (stage.random.nextFloat() - 0.5f) * 1.6f;
        float sx = sin(a) * 11, sz = cos(a) * 11, ex = sin(b) * 11, ez = cos(b) * 11;
        float cx = 2 * x - (sx + ex) / 2, cz = 2 * z - (sz + ez) / 2;
        shot.lensX = clamp((cx + x) / 2, -YARD, YARD);
        shot.lensZ = clamp((cz + z) / 2, -YARD, YARD);
        shot.points = new float[PARTS + 1][];
        for (int i = 0; i <= PARTS; i++) {
            float u = i / (float) PARTS, v = 1 - u;
            shot.points[i] = new float[]{v * v * sx + 2 * u * v * cx + u * u * ex, v * v * sz + 2 * u * v * cz + u * u * ez};
        }
        return shot;
    }

    @Override
    protected void work(int t, Frame f) {
        if (t < next || done >= count) return;
        float x = stage.target.pos.x, z = stage.target.pos.z;
        shots.add(bend(t, x, z));
        if (stage.stacks(stage.target) >= 2) shots.add(bend(t + 8, x * 0.5f, z * 0.5f));
        done++;
        next = t + gap;
        replan();
        f.sound("block.beacon.power_select", x, 3, z, 4f, 1.6f);
    }

    @Override
    protected List<Hit> hazards(int t) {
        List<Hit> hits = new ArrayList<>();
        for (Shot shot : shots) {
            if (t < shot.blaze || t >= shot.blaze + BLAZE) continue;
            for (int i = 0; i < PARTS; i++) {
                hits.add(new Hit.Lane(shot.points[i][0], shot.points[i][1], shot.points[i + 1][0], shot.points[i + 1][1],
                        0.9f, 0, 3));
            }
        }
        return hits;
    }

    @Override
    protected int colour() {
        return GOLD;
    }

    @Override
    protected void pose(int t, Frame f) {
        float rise = smooth(t / 24f);
        f.bone(moon).at(0, 11 * rise, 12);
        int used = 0;
        Shot newest = null;
        for (Shot shot : shots) {
            if (t >= shot.blaze + BLAZE) continue;
            if (newest == null || shot.blaze > newest.blaze) newest = shot;
            boolean blazing = t >= shot.blaze;
            float thick = blazing ? 0.55f : 0.06f + 0.05f * smooth((t - shot.blaze + TELL) / (float) TELL);
            for (int i = 0; i < PARTS && used < beams.length; i++) {
                float y = blazing ? 1.1f : 0.25f;
                Frame.State state = f.bone(beams[used++]);
                stretch(state, shot.points[i][0], y, shot.points[i][1], shot.points[i + 1][0], y, shot.points[i + 1][1]);
                state.scale(thick, thick, state.scale.z);
            }
            if (t == shot.blaze) {
                float[] mid = shot.points[PARTS / 2];
                f.sound("entity.warden.sonic_boom", mid[0], 1, mid[1], 3f, 1.8f);
                dustLine(f, GOLD, 0, 11, 12, shot.points[0][0], 1, shot.points[0][1], 20);
                for (float[] point : shot.points) f.particle("END_ROD", point[0], 1.2f, point[1], 6, 0.4f);
            }
        }
        for (int i = used; i < beams.length; i++) f.bone(beams[i]).hide();
        if (newest == null) {
            f.bone(lens).at(sin(t * 0.05f) * 5, 5 * rise, cos(t * 0.05f) * 5).rotY(t * 0.1);
        } else {
            f.bone(lens).at(newest.lensX, 4.5f + 0.2f * sin(t * 0.2f), newest.lensZ).rotY(t * 0.15);
        }
        if (t % 4 == 0) UniqueKit.motes(f, stage.random, 9, 4);
    }
}
