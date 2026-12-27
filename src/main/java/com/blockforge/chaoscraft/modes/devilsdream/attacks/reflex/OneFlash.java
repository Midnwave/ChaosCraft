package com.blockforge.chaoscraft.modes.devilsdream.attacks.reflex;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

import static com.blockforge.chaoscraft.modes.devilsdream.attacks.display.Toys.*;

/**
 * One flash of lightning shows a ceiling of blades with two places missing. Then it is dark again. Go to
 * where there was nothing over your head.
 */
final class OneFlash extends ReflexHunt {
    private static final float APART = 3, YARD = 6.5f;

    private Bone[] blades;
    private final List<float[]> holes = new ArrayList<>();
    private final float[][] cells = new float[25][];
    private int rounds, flash, dark, period, first;
    private float radius, offX, offZ;

    @Override
    protected void build() {
        rounds = count("rounds");
        flash = span(stage.option("flash-ticks"), 14);
        dark = span(stage.option("dark-ticks"), 12);
        period = flash + dark + 14;
        first = Math.max(2, stage.warn() - flash - dark + 8);
        radius = Math.max(1.85f, 1.9f * Math.min(1.05f, big()));
        blades = bones(25);
        for (Bone blade : blades) {
            box(blade, "iron_block", 0, 0, 0, 2.7f, 0.7f, 0.18f);
            blade.add(part("iron_block", 0, -0.35f, 0, 1.6f, 1.6f, 0.14f).rotZ(PI / 4));
            box(blade, "dark_oak_log", 0, 0.65f, 0, 2.8f, 0.55f, 0.55f);
            box(blade, "redstone_block", 0, -1.35f, 0, 0.4f, 0.14f, 0.2f);
        }
        hold(Fence.circle(0, 0, YARD));
    }

    @Override
    public int duration() {
        return first + rounds * period + 10;
    }

    /** Hangs a fresh ceiling with two gaps in it, neither of them over your head. */
    private void hang(int n) {
        Actor prey = victim(n);
        offX = roll(-1.4f, 1.4f);
        offZ = roll(-1.4f, 1.4f);
        List<float[]> fit = new ArrayList<>();
        for (int i = 0; i < 25; i++) {
            float x = (i % 5 - 2) * APART + offX, z = (i / 5 - 2) * APART + offZ;
            cells[i] = new float[]{x, z};
            double from = prey.distanceXZ(x, z);
            if (from >= 2.4 && from <= 5.5 && Math.hypot(x, z) <= YARD - 0.5f) fit.add(cells[i]);
        }
        holes.clear();
        while (holes.size() < 2 && !fit.isEmpty()) holes.add(fit.remove(stage.random.nextInt(fit.size())));
        int t = first + n * period;
        for (float[] cell : cells) {
            if (!holes.contains(cell)) {
                threats.addUnmarked(new Hit.Circle(cell[0], cell[1], radius, -1, 3), t + flash + dark, 3);
            }
        }
    }

    @Override
    protected void step(int t, Frame f) {
        int n = (t - first) / period;
        int into = t - first - n * period;
        boolean going = t >= first && n < rounds;
        if (going && into == 0) {
            hang(n);
            f.sound("entity.lightning_bolt.thunder", 0, 6, 0, 6, 1.4f);
            f.lightning(offX > 0 ? -9 : 9, 0, offZ > 0 ? -9 : 9);
            f.particle("FLASH", 0, 4, 0, 1, 0);
        }
        float fall = clamp01((into - flash - dark + 4) / 4f);
        boolean shown = going && (into < flash || into >= flash + dark - 4 && into < flash + dark + 8);
        for (int i = 0; i < 25; i++) {
            float[] cell = cells[i];
            if (!shown || cell == null || holes.contains(cell)) {
                f.bone(blades[i]).hide();
                continue;
            }
            float y = lerp(5.6f, 1.2f, fall * fall);
            put(f, blades[i], cell[0], y, cell[1]).rotY((i % 2) * PI / 2);
        }
        if (going && into >= flash && into < flash + dark && t % 2 == 0) {
            for (int k = 0; k < 14; k++) {
                float[] at = polar(k * 2.4f + t, 1.5f + (k % 4) * 1.6f);
                f.particle("SQUID_INK", at[0], 2.6f + k % 3, at[1], 6, 0.9f);
            }
        }
        if (going && into < flash && into % 3 == 0) {
            for (float[] hole : holes) f.particle("END_ROD", hole[0], 0.3f, hole[1], 2, 0.3f);
        }
        if (going && into == flash) f.sound("block.candle.extinguish", 0, 2, 0, 6, 0.5f);
        if (going && into == flash + dark - 5) f.sound("block.tripwire.click_off", 0, 6, 0, 6, 0.5f);
        if (going && into == flash + dark) {
            f.sound("block.anvil.land", 0, 1, 0, 5, 0.7f);
            for (int i = 0; i < 25; i++) {
                if (!holes.contains(cells[i])) f.particle("CRIT", cells[i][0], 0.3f, cells[i][1], 6, 0.7f);
            }
        }
        if (t == 4) f.notice("Remember where there is no blade", 0xD0E0FF);
    }

    @Override
    public Coach coach(int t, Actor me) {
        int n = (t - first) / period;
        int into = t - first - n * period;
        if (t <= first || n >= rounds || into > flash + dark + 3 || holes.isEmpty()) return Coach.NONE;
        float[] best = holes.get(0);
        for (float[] hole : holes) {
            if (me.distanceXZ(hole[0], hole[1]) < me.distanceXZ(best[0], best[1])) best = hole;
        }
        return runTo(me, best[0], best[1], "To the gap");
    }

    @Override
    public int immunityTicks() {
        return 12;
    }
}
