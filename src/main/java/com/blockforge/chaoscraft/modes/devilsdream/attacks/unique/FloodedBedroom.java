package com.blockforge.chaoscraft.modes.devilsdream.attacks.unique;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

import static com.blockforge.chaoscraft.modes.devilsdream.attacks.display.Toys.*;

/**
 * The bedroom is filling with black water and only a bed floats. It will not float for long: another
 * comes up across a narrow channel. Leap it before yours goes under.
 */
final class FloodedBedroom extends Omen {
    private static final int GRID = 9;
    private static final float CELL = 1.6f;
    private static final float HALF = GRID * CELL / 2;
    private static final int OVERLAP = 30;

    /** The lower corner of each bed in turn, in cells. A bed is two by two. */
    private final List<int[]> beds = new ArrayList<>();
    private Bone[] rafts, water;
    private Bone lamp;
    private int rounds, stay, first;

    @Override
    protected void build() {
        // The frightened have one channel more to cross
        rounds = count("rounds") + (fear().worst() >= 3 ? 1 : 0);
        stay = timed(stage.option("stay-ticks"), 44);
        first = Math.max(stage.warn(), 24);
        hold(Fence.box(0, 0, HALF, HALF));

        int[] bed = {4, 4};
        beds.add(bed);
        int[] before = null;
        for (int i = 0; i < rounds; i++) {
            List<int[]> ways = new ArrayList<>();
            for (int[] step : new int[][]{{3, 0}, {-3, 0}, {0, 3}, {0, -3}}) {
                int x = bed[0] + step[0];
                int z = bed[1] + step[1];
                if (x < 0 || z < 0 || x > GRID - 2 || z > GRID - 2) continue;
                if (before != null && x == before[0] && z == before[1]) continue;
                ways.add(new int[]{x, z});
            }
            before = bed;
            bed = ways.get(stage.random.nextInt(ways.size()));
            beds.add(bed);
        }

        rafts = bones(2);
        for (Bone raft : rafts) {
            box(raft, "dark_oak_planks", 0, 0.12f, 0, CELL * 2, 0.22f, CELL * 2);
            box(raft, "white_wool", 0, 0.28f, 0, CELL * 2 - 0.3f, 0.14f, CELL * 2 - 0.3f);
            box(raft, "light_blue_wool", 0, 0.37f, -0.4f, CELL * 2 - 0.25f, 0.08f, CELL * 2 - 1.0f);
            box(raft, "smooth_quartz", 0, 0.42f, 1.1f, 1.8f, 0.14f, 0.6f);
        }
        water = bones(GRID);
        for (int i = 0; i < GRID; i++) {
            for (int k = 0; k < GRID; k++) {
                box(water[i], (i + k) % 2 == 0 ? "black_stained_glass" : "blue_stained_glass", 0, 0.14f, cell(k), CELL,
                        0.24f, CELL);
            }
        }
        lamp = bone();
        box(lamp, "iron_chain", 0, 0.9f, 0, 0.14f, 1.8f, 0.14f);
        box(lamp, "shroomlight", 0, 0, 0, 0.6f, 0.6f, 0.6f);
    }

    @Override
    public int duration() {
        return first + (rounds + 1) * stay + 30;
    }

    private static float cell(int i) {
        return (i + 0.5f) * CELL - HALF;
    }

    private static float middle(int corner) {
        return cell(corner) + CELL / 2;
    }

    /** Whether bed {@code n} is above the water on a tick. */
    private boolean afloat(int n, int t) {
        int up = n == 0 ? 0 : first + n * stay - OVERLAP;
        int down = first + (n + 1) * stay;
        return t >= up && (n == rounds || t < down);
    }

    private boolean dry(int i, int k, int t) {
        for (int n = 0; n < beds.size(); n++) {
            int[] bed = beds.get(n);
            if (i >= bed[0] && i < bed[0] + 2 && k >= bed[1] && k < bed[1] + 2 && afloat(n, t)) return true;
        }
        return false;
    }

    private boolean flooded(int t) {
        return t >= first && t < first + (rounds + 1) * stay;
    }

    @Override
    protected List<Hit> live(int t) {
        if (!flooded(t)) return List.of();
        List<Hit> out = new ArrayList<>(GRID * GRID);
        for (int i = 0; i < GRID; i++) {
            for (int k = 0; k < GRID; k++) {
                if (!dry(i, k, t)) out.add(new Hit.Rect(cell(i), cell(k), CELL / 2, CELL / 2, 0, 0, 0.35f));
            }
        }
        return out;
    }

    /** Would water touch feet at this spot? */
    private boolean wet(float x, float z, int t) {
        if (!flooded(t)) return false;
        for (int i = 0; i < GRID; i++) {
            for (int k = 0; k < GRID; k++) {
                float dx = Math.max(0, Math.abs(x - cell(i)) - CELL / 2);
                float dz = Math.max(0, Math.abs(z - cell(k)) - CELL / 2);
                if (dx * dx + dz * dz <= 0.33f * 0.33f && !dry(i, k, t)) return true;
            }
        }
        return false;
    }

    /** The newest bed that is up. */
    private int newest(int t) {
        for (int n = rounds; n > 0; n--) if (afloat(n, t)) return n;
        return 0;
    }

    @Override
    protected void step(int t, Frame f) {
        if (t == first - 20) f.notice("The room floods: stay on the bed", 0x60A0FF);
        if (t == first + (rounds + 1) * stay) {
            fear().sootheAll();
            f.sound("item.bucket.empty", 0, 0, 0, 4f, 0.6f);
        }
        scene(t, f);
    }

    private void scene(int t, Frame f) {
        boolean wet = flooded(t);
        float swell = smooth((t - first + 16) / 16f);
        for (int i = 0; i < GRID; i++) {
            Frame.State row = put(f, water[i], cell(i), wet ? sin(t * 0.12f + i * 0.8f) * 0.04f : -0.3f * (1 - swell), 0);
            if (t >= first + (rounds + 1) * stay || t < first - 16) row.hide();
        }
        int newest = newest(t);
        for (int r = 0; r < 2; r++) {
            int n = newest - r;
            if (n < 0 || !afloat(n, t)) {
                hide(f, rafts[r]);
                continue;
            }
            int[] bed = beds.get(n);
            int left = first + (n + 1) * stay - t;
            float sinking = n < rounds && left < 16 ? sin(t * 1.3f) * 0.08f - (16 - left) * 0.008f : 0;
            float rising = n == 0 ? 0 : -0.8f * (1 - smooth((t - (first + n * stay - OVERLAP)) / 8f));
            put(f, rafts[r], middle(bed[0]), sinking + rising, middle(bed[1]));
        }
        int[] next = beds.get(newest);
        put(f, lamp, middle(next[0]), 4.2f + sin(t * 0.1f) * 0.2f, middle(next[1]));
        for (int n = 1; n <= rounds; n++) {
            int up = first + n * stay - OVERLAP;
            if (t == up) f.sound("entity.boat.paddle_water", middle(beds.get(n)[0]), 1, middle(beds.get(n)[1]), 4f, 0.6f);
            if (t == first + n * stay - 16) {
                f.sound("block.wood.break", middle(beds.get(n - 1)[0]), 1, middle(beds.get(n - 1)[1]), 4f, 0.5f);
            }
        }
        if (wet && t % 8 == 0) {
            for (int i = 0; i < 14; i++) {
                f.particle("SPLASH", sin(i * 2.4f + t) * (2 + i % 5), 0.4f, cos(i * 1.7f + t) * (2 + i % 4), 3, 0.3f);
            }
        }
    }

    @Override
    public Coach coach(int t, Actor me) {
        if (t >= first + (rounds + 1) * stay) return Coach.NONE;
        // Make for the next bed a moment after it surfaces
        int target = newest(t - 3);
        int[] bed = beds.get(target);
        float gx = middle(bed[0]);
        float gz = middle(bed[1]);
        float dx = gx - me.pos.x;
        float dz = gz - me.pos.z;
        float far = (float) Math.hypot(dx, dz);
        boolean moving = far > 0.25f;
        Coach go = moving ? Coach.run(gx, gz, "Leap to the next bed") : Coach.NONE.saying("Wait for the next bed");
        if (me.air > 0.001f || !moving) return go;
        float step = Math.min(Sim.SPRINT, far) / far;
        return wet(me.pos.x + dx * step, me.pos.z + dz * step, t) ? go.andJump() : go;
    }
}
