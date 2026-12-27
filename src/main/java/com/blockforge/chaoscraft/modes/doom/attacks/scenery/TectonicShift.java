package com.blockforge.chaoscraft.modes.doom.attacks.scenery;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.doom.attacks.display.DoomShow;

import java.util.ArrayList;
import java.util.List;

import static com.blockforge.chaoscraft.modes.doom.attacks.display.DoomParts.*;

/**
 * The arena breaks into twenty five plates. Some glow and then burst upward, in a new shape each
 * beat: rows, rings, crosses, chequers. Stand on a cold one.
 */
public class TectonicShift extends DoomShow {
    private static final int SIDE = 5;

    private Bone[] plates, glows, pillars;
    private boolean[][] hot;

    @Override
    protected void build() {
        float size = stage.option("plate-size");
        int beats = Math.round(stage.option("beats"));
        hot = new boolean[beats][SIDE * SIDE];
        int last = -1;
        for (int k = 0; k < beats; k++) {
            int shape;
            do {
                // The first shape always takes the middle plate
                shape = k == 0 ? stage.random.nextInt(2) * 6 : stage.random.nextInt(9);
            } while (shape == last);
            last = shape;
            for (int i = 0; i < SIDE * SIDE; i++) hot[k][i] = shape(shape, i % SIDE, i / SIDE);
        }
        plates = new Bone[SIDE * SIDE];
        glows = new Bone[SIDE * SIDE];
        pillars = new Bone[SIDE * SIDE];
        for (int i = 0; i < plates.length; i++) {
            plates[i] = bone();
            plates[i].add(block("cracked_deepslate_tiles", 0, 0.04f, 0, size - 0.2f, 0.1f, size - 0.2f));
            glows[i] = bone();
            glows[i].add(block("magma_block", 0, 0.1f, 0, size - 0.5f, 0.06f, size - 0.5f));
            pillars[i] = bone();
            pillars[i].add(block("basalt", -size * 0.15f, 0.9f, 0, size * 0.34f, 1.8f, size * 0.34f).rotY(i));
            pillars[i].add(block("blackstone", size * 0.2f, 0.6f, size * 0.15f, size * 0.3f, 1.2f, size * 0.3f).rotZ(0.3));
            pillars[i].add(block("magma_block", 0, 0.45f, -size * 0.2f, size * 0.3f, 0.9f, size * 0.3f).rotX(-0.3));
        }
        rail(fence(0));
    }

    private static boolean shape(int shape, int x, int z) {
        int dx = x - 2, dz = z - 2;
        int out = Math.max(Math.abs(dx), Math.abs(dz));
        return switch (shape) {
            case 0 -> (x + z) % 2 == 0;
            case 1 -> (x + z) % 2 == 1;
            case 2 -> z % 2 == 0;
            case 3 -> x % 2 == 0;
            case 4 -> z % 2 == 1;
            case 5 -> out == 1;
            case 6 -> Math.abs(dx) == Math.abs(dz);
            case 7 -> out == 2;
            default -> dx == 0 || dz == 0;
        };
    }

    private float size() {
        return stage.option("plate-size");
    }

    @Override
    public Fence fence(int t) {
        // Short of the outer edge, so there is no cold strip to hide in
        float half = SIDE * size() / 2 - 0.55f;
        return Fence.box(0, 0, half, half);
    }

    private int beat() {
        return ticks(stage.option("beat-ticks"));
    }

    private int erupt(int k) {
        return stage.warn() + 36 + k * beat();
    }

    @Override
    public int duration() {
        return erupt(hot.length - 1) + 30;
    }

    private float x(int i) {
        return (i % SIDE - 2) * size();
    }

    private float z(int i) {
        return (i / SIDE - 2) * size();
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        for (int k = 0; k < hot.length; k++) {
            if (t < erupt(k) || t >= erupt(k) + 4) continue;
            float half = size() / 2 - 0.2f;
            for (int i = 0; i < SIDE * SIDE; i++) {
                if (hot[k][i]) hits.add(new Hit.Rect(x(i), z(i), half, half, 0, 0, 3));
            }
        }
        return hits;
    }

    @Override
    protected void draw(int t, Frame f) {
        float rise = smooth(t / 24f);
        int show = -1, burst = -1;
        for (int k = 0; k < hot.length; k++) {
            if (t >= erupt(k) - Math.min(30, beat() - 8) && t < erupt(k)) show = k;
            if (t >= erupt(k) && t < erupt(k) + 9) burst = k;
            if (t == erupt(k) - Math.min(30, beat() - 8)) f.sound("block.deepslate.break", 0, 1, 0, 4f, 0.5f);
            if (t == erupt(k)) {
                f.sound("entity.generic.explode", 0, 1, 0, 3f, 0.7f);
                f.sound("item.mace.smash_ground_heavy", 0, 1, 0, 3f, 0.5f);
            }
        }
        for (int i = 0; i < SIDE * SIDE; i++) {
            boolean warm = show >= 0 && hot[show][i];
            boolean up = burst >= 0 && hot[burst][i];
            float shake = warm ? sin(t * 2.4 + i) * 0.05f : 0;
            f.bone(plates[i]).at(x(i) + shake, -0.3f * (1 - rise), z(i));
            Frame.State glow = f.bone(glows[i]).at(x(i) + shake, warm && erupt(show) - t < 10 ? 0.08f : 0, z(i));
            if (!warm) glow.hide();
            Frame.State pillar = f.bone(pillars[i]).at(x(i), 0, z(i));
            if (!up) pillar.hide();
            else pillar.at(x(i), -1.6f * clamp01((t - erupt(burst) - 3) / 6f), z(i));
            if (warm && t % 6 == 0) f.particle("SMALL_FLAME", x(i), 0.3f, z(i), 3, size() * 0.3f);
            if (up && t == erupt(burst)) {
                f.particle("LAVA", x(i), 0.6f, z(i), 6, size() * 0.25f);
                f.particle("LARGE_SMOKE", x(i), 1.2f, z(i), 6, size() * 0.3f);
            }
        }
        if (burst >= 0 && t - erupt(burst) < 9) {
            for (int i = 0; i < 12; i++) {
                int cell = (i * 7) % (SIDE * SIDE);
                if (!hot[burst][cell]) continue;
                float u = (t - erupt(burst)) / 9f;
                f.prop("ember" + i, "item:magma_cream", x(cell), 1 + 4 * u * (2 - u), z(cell), t * 0.4f, 1.2f);
            }
        }
        if (t % 4 == 0) f.particle("ASH", 0, 4, 0, 30, 8);
        if (t == 2) f.notice("Stand on a cold plate!", 0xFFAA33);
    }
}
