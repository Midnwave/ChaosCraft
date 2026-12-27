package com.blockforge.chaoscraft.modes.fluffy.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

/**
 * Ranks of plush bunnies stampede across the meadow, each rank bounding in the same places. Find the
 * one missing bunny, or stand where they are low and jump, or where they are high and duck. Half way
 * through, the herd turns round.
 */
public class BunnyStampede extends ZoneScript {
    private static final float HALF_X = 6;
    private static final float HALF_Z = 8;
    private static final float RUN = 14;
    private static final int COLUMNS = 9;
    private static final float SPACE = 1.5f;
    private static final float STRIDE = 7;

    private record Wave(int from, int way, int gap, float phase) {}

    private final List<Wave> waves = new ArrayList<>();
    private Bone[] bunnies;
    private Bone burrow, fence;
    private int total, next;

    @Override
    protected void build() {
        total = Math.round(stage.option("waves"));
        next = stage.warn() - 16;
        String[] fur = {"white_wool", "light_gray_wool", "pink_wool", "brown_wool"};
        bunnies = new Bone[24];
        for (int i = 0; i < bunnies.length; i++) {
            bunnies[i] = bone();
            FluffyShapes.bunny(bunnies[i], 0.9f, fur[i % 4]);
        }
        burrow = bone();
        for (int side = -1; side <= 1; side += 2) {
            for (int k = 0; k < COLUMNS; k++) {
                float x = column(k), z = side * (HALF_Z + 1.4f);
                FluffyShapes.add(burrow, "brown_terracotta", x, 0.25f, z, 1.25f, 0.55f, 1.25f);
                FluffyShapes.add(burrow, "dirt", x, 0.6f, z, 0.8f, 0.2f, 0.8f);
                FluffyShapes.add(burrow, "black_concrete", x, 0.28f, z - side * 0.62f, 0.6f, 0.5f, 0.2f);
                if (k % 2 == 0) FluffyShapes.add(burrow, "lime_wool", x + 0.6f, 0.45f, z, 0.18f, 0.8f, 0.18f);
                else FluffyShapes.add(burrow, "orange_concrete", x - 0.55f, 0.75f, z, 0.22f, 0.45f, 0.22f);
            }
        }
        fence = bone();
        FluffyShapes.candyFenceBox(fence, HALF_X + 0.4f, HALF_Z);
    }

    private static float column(int k) {
        return (k - COLUMNS / 2) * SPACE;
    }

    @Override
    public Fence fence(int t) {
        return Fence.box(0, 0, HALF_X, HALF_Z);
    }

    private float speed() {
        return Math.max(0.26f, Math.min(0.42f, 0.27f * stage.speed()));
    }

    private int interval() {
        return Math.round(14 / speed());
    }

    @Override
    public int duration() {
        return stage.warn() + (total + 1) * interval() + Math.round(2 * RUN / speed()) + 20;
    }

    /** Where a wave's rank is along z, or NaN when it is not running. */
    private float z(Wave wave, int t) {
        float gone = (t - wave.from) * speed();
        if (gone < 0 || gone > 2 * RUN) return Float.NaN;
        return (-RUN + gone) * wave.way;
    }

    /** Where in its bound a rank is at a place: 0 to 3.6 low, 4.1 to 6.5 high, else in between. */
    private static float bound(Wave wave, float z) {
        float u = (z * wave.way + wave.phase) % STRIDE;
        return u < 0 ? u + STRIDE : u;
    }

    private static float height(float u) {
        if (u < 3.6f) return 0;
        if (u < 4.1f) return (u - 3.6f) * 2 * 1.65f;
        if (u < 6.5f) return 1.65f;
        return (STRIDE - u) * 2 * 1.65f;
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        for (Wave wave : waves) {
            float z = z(wave, t);
            if (Float.isNaN(z) || Math.abs(z) > HALF_Z + 0.5f) continue;
            float u = bound(wave, z);
            boolean low = u < 3.6f;
            if (!low && (u < 4.1f || u >= 6.5f)) continue;
            for (int k = 0; k < COLUMNS; k++) {
                if (k == wave.gap) continue;
                hits.add(new Hit.Circle(column(k), z, 0.48f, low ? 0 : 1.58f, low ? 0.7f : 2.4f));
            }
        }
        return hits;
    }

    private void launch(int t) {
        int number = waves.size();
        Actor prey = stage.actors.get(number % stage.actors.size());
        List<Integer> open = new ArrayList<>();
        for (int k = 0; k < COLUMNS; k++) {
            float away = Math.abs(column(k) - prey.pos.x);
            if (away >= 2.6f && away <= 6) open.add(k);
        }
        int gap = open.isEmpty() ? 0 : open.get(stage.random.nextInt(open.size()));
        waves.add(new Wave(t + 12, number < total / 2 ? 1 : -1, gap, stage.random.nextFloat() * STRIDE));
        replan();
    }

    @Override
    protected void show(int t, Frame f) {
        if (waves.size() < total && t >= next) {
            launch(t);
            Wave wave = waves.get(waves.size() - 1);
            float side = -wave.way * (HALF_Z + 1);
            f.sound("entity.rabbit.ambient", 0, 1, side, 3f, 0.7f);
            f.sound("block.note_block.basedrum", 0, 1, side, 3f, 0.6f);
            next = t + interval();
            // Time to turn round before the herd comes from the other side
            if (waves.size() == total / 2) {
                next += interval();
                f.notice("The herd is turning round!", 0xFFCC44);
            }
        }

        // Paint the path of the rank that is coming next
        for (Wave wave : waves) {
            float z = z(wave, t);
            if (t < wave.from - 12 || !Float.isNaN(z) && z * wave.way > -HALF_Z) continue;
            if (t > wave.from + (RUN - HALF_Z) / speed()) continue;
            if (t % 6 != 0) continue;
            for (float along = -HALF_Z + 0.5f; along < HALF_Z; along += 1.4f) {
                float u = bound(wave, along);
                for (int k = 0; k < COLUMNS; k += 2) {
                    if (u < 3.6f) f.dust(0xFF66AA, column(k), 0.15f, along, 1, 0.05f, 1.3f);
                    else if (u >= 4.1f && u < 6.5f) f.dust(0x66CCFF, column(k), 2.0f, along, 1, 0.05f, 1.3f);
                }
            }
            for (int i = 0; i < 4; i++) f.dust(0x55FF55, column(wave.gap), 0.3f, -HALF_Z + 1 + i * 4.6f, 4, 0.25f, 1.8f);
        }

        float rise = smooth(t / 14f);
        int used = 0;
        for (Wave wave : waves) {
            float z = z(wave, t);
            if (Float.isNaN(z)) continue;
            float u = bound(wave, z);
            float y = height(u);
            float lean = u >= 3.6f && u < 4.1f ? -0.45f : u >= 6.5f ? 0.45f : 0;
            for (int k = 0; k < COLUMNS && used < bunnies.length; k++) {
                if (k == wave.gap) continue;
                Frame.State bunny = f.bone(bunnies[used++]).at(column(k), y, z).rotY(wave.way > 0 ? 0 : Math.PI).rotX(lean);
                if (Math.abs(z) < HALF_Z) {
                    bunny.danger();
                    if (u < 3.6f) bunny.scale(1.05f, 0.82f + 0.18f * Math.abs(sin(u * 1.7)), 1.05f);
                } else {
                    bunny.scale(clamp01((RUN - Math.abs(z)) / (RUN - HALF_Z)));
                }
                if (k % 3 == 0 && u < 0.3f && Math.abs(z) < HALF_Z) {
                    f.sound("entity.rabbit.jump", column(k), 0, z, 2f, 0.8f);
                    f.particle("POOF", column(k), 0.1f, z, 4, 0.3f);
                }
            }
        }
        for (int i = used; i < bunnies.length; i++) f.bone(bunnies[i]).hide();
        if (t == 4) f.notice("Pink: jump. Blue: duck. Or find the gap", 0xFF99CC);
        f.bone(burrow).at(0, -1.6f * (1 - rise), 0);
        f.bone(fence).at(0, -1.4f * (1 - smooth(t / 10f)), 0);
    }

    @Override
    public Coach coach(int t, Actor me) {
        for (Wave wave : waves) {
            float z = z(wave, t);
            // The first rank that has not gone past yet: stand in its gap
            if (!Float.isNaN(z) && (z - me.pos.z) * wave.way > 0.9f) continue;
            if (Float.isNaN(z) && t > wave.from) continue;
            return Math.abs(column(wave.gap) - me.pos.x) > 1.5f ? Coach.run(column(wave.gap), me.pos.z, "Find the gap")
                    : Coach.go(column(wave.gap), me.pos.z, "Find the gap");
        }
        return Coach.NONE;
    }
}
