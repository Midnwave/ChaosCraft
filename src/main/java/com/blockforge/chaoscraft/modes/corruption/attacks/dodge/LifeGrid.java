package com.blockforge.chaoscraft.modes.corruption.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;

/**
 * The floor becomes a living grid. Infected cells breed by the old rules of life, a purple shadow shows
 * which will be alive next, and they erupt. A new growth always seeds itself where you stand.
 */
public class LifeGrid extends DodgeScript {
    private static final int N = 9;
    private static final float CELL = 1.6f;
    private static final float HALF = N * CELL / 2;

    private final Bone[][] shadow = new Bone[N][N];
    private final Bone[][] growth = new Bone[N][N];
    private Bone border;
    private boolean[][] now = new boolean[N][N];
    private boolean[][] next = new boolean[N][N];
    private int generations, period;

    @Override
    protected void build() {
        generations = Math.round(stage.option("generations"));
        period = Math.max(stage.warn() + 8, Math.round(38 / stage.speed()));
        for (int x = 0; x < N; x++) {
            for (int z = 0; z < N; z++) {
                next[x][z] = stage.random.nextFloat() < stage.option("infection-percent") / 100;
                shadow[x][z] = bone().add(Glitch.box("purple_stained_glass", 0, 0.07f, 0, CELL - 0.15f, 0.1f, CELL - 0.15f));
                shadow[x][z].add(Glitch.box("sculk_vein[down=true]", 0, 0.16f, 0, CELL - 0.3f, 0.04f, CELL - 0.3f));
                Bone b = bone();
                b.add(Glitch.box((x + z) % 2 == 0 ? "sculk" : "crying_obsidian", 0, 0.45f, 0, CELL - 0.35f, 0.9f, CELL - 0.35f));
                b.add(Glitch.box("sculk_catalyst", 0.15f, 1.15f, -0.1f, 0.6f, 0.6f, 0.6f).rotY(x + z * 2));
                b.add(Glitch.box("amethyst_cluster", -0.25f, 1.35f, 0.2f, 0.5f, 0.5f, 0.5f));
                growth[x][z] = b;
            }
        }
        seed();
        border = bone();
        Glitch.border(border, fence(0));
        boundary(border);
    }

    private static float middle(int i) {
        return -HALF + (i + 0.5f) * CELL;
    }

    private static int cell(float v) {
        return Math.max(0, Math.min(N - 1, (int) Math.floor((v + HALF) / CELL)));
    }

    /** A blinker on the target's cell: that cell stays alive through the next step. */
    private void seed() {
        int x = cell(stage.target.pos.x), z = cell(stage.target.pos.z);
        boolean across = stage.random.nextBoolean();
        for (int k = -1; k <= 1; k++) {
            int cx = across ? (x + k + N) % N : x, cz = across ? z : (z + k + N) % N;
            next[cx][cz] = true;
        }
    }

    private void breed() {
        now = next;
        next = new boolean[N][N];
        for (int x = 0; x < N; x++) {
            for (int z = 0; z < N; z++) {
                int around = 0;
                for (int i = -1; i <= 1; i++) {
                    for (int k = -1; k <= 1; k++) {
                        if ((i != 0 || k != 0) && now[(x + i + N) % N][(z + k + N) % N]) around++;
                    }
                }
                next[x][z] = around == 3 || around == 2 && now[x][z];
            }
        }
        seed();
    }

    /** The cell's danger. Cells on the rim reach past it, so hugging the wall is no way out. */
    private static Hit zone(int x, int z) {
        float out = 0.4f, in = CELL / 2 - 0.05f;
        float west = middle(x) - in - (x == 0 ? out : 0), east = middle(x) + in + (x == N - 1 ? out : 0);
        float south = middle(z) - in - (z == 0 ? out : 0), north = middle(z) + in + (z == N - 1 ? out : 0);
        return new Hit.Rect((west + east) / 2, (south + north) / 2, (east - west) / 2, (north - south) / 2, 0, 0, 2.6f);
    }

    @Override
    public Fence fence(int t) {
        return Fence.box(0, 0, HALF, HALF);
    }

    @Override
    public int duration() {
        return 6 + generations * period + stage.warn() + 10;
    }

    @Override
    protected void frame(int t, Frame f) {
        Glitch.pose(f, border).at(0, -1.6f * (1 - smooth(t / 10f)), 0);
        int since = t - 6;
        int g = since < 0 ? -1 : since / period;
        int into = since < 0 ? 0 : since % period;
        // Each generation is shadowed for the warning, erupts, and the next one is bred
        if (into == 0 && g > 0 && g < generations) breed();
        int strike = stage.warn();
        boolean running = g >= 0 && g < generations;
        for (int x = 0; x < N; x++) {
            for (int z = 0; z < N; z++) {
                boolean alive = running && next[x][z];
                if (alive && into < strike) {
                    float swell = smooth(into / 8f);
                    Glitch.pose(f, shadow[x][z]).at(middle(x), 0, middle(z)).scale(swell, 1, swell);
                } else {
                    f.bone(shadow[x][z]).hide();
                }
                if (alive && into >= strike && into < strike + 6) {
                    float up = into < strike + 3 ? 1 : 0.5f;
                    Glitch.pose(f, growth[x][z]).at(middle(x), -1.2f * (1 - up), middle(z));
                } else {
                    f.bone(growth[x][z]).hide();
                }
                if (alive && into == strike) {
                    f.hit(zone(x, z));
                    if ((x + z) % 2 == 0) f.particle("SCULK_SOUL", middle(x), 0.8f, middle(z), 3, 0.5f);
                }
            }
        }
        if (running && into == 0) f.sound("block.sculk.spread", 0, 1, 0, 3f, 0.6f);
        if (running && into == strike - 8) f.sound("block.sculk_sensor.clicking", 0, 1, 0, 3f, 1.3f);
        if (running && into == strike) {
            f.sound("block.sculk_catalyst.bloom", 0, 1, 0, 3f, 0.6f);
            f.sound("entity.generic.explode", 0, 0, 0, 1f, 1.4f);
        }
    }

    private boolean free(float x, float z) {
        if (Math.abs(x) > HALF - 0.2f || Math.abs(z) > HALF - 0.2f) return false;
        for (int cx = 0; cx < N; cx++) {
            for (int cz = 0; cz < N; cz++) {
                if (next[cx][cz] && Math.abs(x - middle(cx)) < CELL / 2 + 0.33f
                        && Math.abs(z - middle(cz)) < CELL / 2 + 0.33f) {
                    return false;
                }
            }
        }
        return true;
    }

    @Override
    public Coach coach(int t, Actor me) {
        int since = t - 6;
        if (since < 0 || since / period >= generations || since % period > stage.warn()) return Coach.NONE;
        float[] to = nearest(me, this::free, 10);
        return to == null ? Coach.NONE : Coach.run(to[0], to[1], "Stand on floor with no purple shadow");
    }
}
