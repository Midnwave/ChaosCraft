package com.blockforge.chaoscraft.modes.corruption.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;

/**
 * Two walls render in the same place with their doorways in different spots. One is solid and one a
 * glass ghost, and they flicker on the way in: after the flash, the solid one is the truth.
 */
public class ZFight extends DodgeScript {
    private static final float HALF = 8;
    private static final int COLUMNS = 16;
    private static final float DOOR = 1.5f;

    private final Bone[][] solid = new Bone[2][COLUMNS];
    private final Bone[][] ghost = new Bone[2][COLUMNS];
    private Bone border;
    private int walls, gap;
    private int[] arrive;
    private float[][] door;
    /** Which of the two doors is real, and whether the flash trades their looks. */
    private int[] real;
    private boolean[] swaps;
    private float pace;

    @Override
    protected void build() {
        walls = Math.round(stage.option("walls"));
        gap = Math.round(stage.option("gap-ticks"));
        pace = 0.24f * stage.speed();
        arrive = new int[walls];
        door = new float[walls][2];
        real = new int[walls];
        swaps = new boolean[walls];
        float between = 3.4f + Math.min(1, Math.max(0, stage.size() - 1));
        for (int w = 0; w < walls; w++) {
            arrive[w] = stage.warn() + 22 + w * Math.max(gap, 30);
            float a = -4.5f + stage.random.nextFloat() * (9 - between);
            boolean swap = stage.random.nextBoolean();
            door[w][0] = swap ? a : a + between;
            door[w][1] = swap ? a + between : a;
            real[w] = stage.random.nextInt(2);
            swaps[w] = stage.random.nextFloat() < 0.65f;
            // The first one must not be passable by standing where you are
            if (w == 0 && Math.abs(door[w][real[w]] - stage.target.pos.x) < 2.2f) real[w] = 1 - real[w];
        }
        for (int set = 0; set < 2; set++) {
            for (int c = 0; c < COLUMNS; c++) {
                solid[set][c] = bone();
                ghost[set][c] = bone();
                for (int y = 0; y < 3; y++) {
                    String block = (c + y) % 4 == 0 ? "crying_obsidian" : (c + y) % 3 == 0 ? "purpur_block"
                            : "obsidian";
                    solid[set][c].add(Glitch.box(block, 0, 0.55f + y * 1.1f, 0, 0.98f, 1.08f, 0.5f));
                    ghost[set][c].add(Glitch.box((c + y) % 2 == 0 ? "purple_stained_glass" : "magenta_stained_glass",
                            0, 0.55f + y * 1.1f, 0.12f, 0.9f, 1.0f, 0.2f));
                }
            }
        }
        border = bone();
        Glitch.border(border, fence(0));
        boundary(border);
    }

    @Override
    public Fence fence(int t) {
        return Fence.box(0, 0, HALF, 3.5f);
    }

    @Override
    public int duration() {
        return arrive[walls - 1] + Math.round(8 / pace) + 6;
    }

    private int flash(int w) {
        return arrive[w] - Math.max(38, Math.round(stage.warn() * 1.1f));
    }

    private float wallZ(int w, int t) {
        return (arrive[w] - t) * pace;
    }

    @Override
    protected void frame(int t, Frame f) {
        Glitch.pose(f, border).at(0, -1.6f * (1 - smooth(t / 10f)), 0);
        for (int set = 0; set < 2; set++) {
            for (int c = 0; c < COLUMNS; c++) {
                f.bone(solid[set][c]).hide();
                f.bone(ghost[set][c]).hide();
            }
        }
        for (int w = 0; w < walls; w++) {
            float z = wallZ(w, t);
            if (z > 16 || z < -7) continue;
            boolean after = t >= flash(w);
            // Before the flash a swapping wall shows the lie as solid
            int shown = !after && swaps[w] ? 1 - real[w] : real[w];
            boolean flicker = Math.abs(t - flash(w)) < 5 && t % 2 == 0;
            int set = w % 2;
            float rise = smooth((16 - z) / 4);
            for (int c = 0; c < COLUMNS; c++) {
                float x = -HALF + c + 0.5f;
                if (Math.abs(x - door[w][shown]) > DOOR) {
                    Glitch.pose(f, solid[set][c]).at(x, -3.4f * (1 - rise) + (flicker ? 0.3f : 0), z);
                }
                if (Math.abs(x - door[w][1 - shown]) > DOOR && !(t % 7 == 0)) {
                    Glitch.pose(f, ghost[set][c]).at(x, -3.4f * (1 - rise), z + (flicker ? 0.25f : 0));
                }
            }
            if (z <= 8 && z >= -6) {
                float x = door[w][real[w]];
                f.hit(new Hit.Lane(-HALF, z, x - DOOR, z, 0.6f, 0, 3.3f));
                f.hit(new Hit.Lane(x + DOOR, z, HALF, z, 0.6f, 0, 3.3f));
            }
            if (t == flash(w)) {
                f.sound("entity.illusioner.mirror_move", 0, 2, z, 3f, 0.7f);
                f.sound("block.glass.break", 0, 2, z, 2f, 1.6f);
                f.particle("ELECTRIC_SPARK", 0, 2, z, 80, 4f);
                f.notice("RESYNC", Glitch.CYAN);
            }
            if (t % 6 == 0) f.particle("REVERSE_PORTAL", door[w][shown], 0.4f, z, 8, 0.6f);
            if (t == arrive[w]) f.sound("entity.enderman.scream", 0, 1, 0, 1.5f, 0.6f);
        }
        if (t == 2) f.sound("block.respawn_anchor.charge", 0, 1, 8, 2f, 0.5f);
    }

    @Override
    public Coach coach(int t, Actor me) {
        for (int w = 0; w < walls; w++) {
            float z = wallZ(w, t);
            if (z < me.pos.z - 1.2f) continue;
            float x = t >= flash(w) + 1 ? door[w][real[w]] : (door[w][0] + door[w][1]) / 2;
            return Coach.run(x, clampTo(me.pos.z, 2), "Wait for the flash, then take the solid doorway");
        }
        return Coach.NONE;
    }

    private static float clampTo(float v, float half) {
        return Math.max(-half, Math.min(half, v));
    }
}
