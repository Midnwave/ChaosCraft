package com.blockforge.chaoscraft.modes.devilsdream.attacks.scenery;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.devilsdream.attacks.display.NightHunt;

import java.util.ArrayList;
import java.util.List;

import static com.blockforge.chaoscraft.modes.devilsdream.attacks.display.Toys.*;

/**
 * The floor only exists until the dream notices you have stood on it. Every square you touch cracks and
 * falls away a moment later, and others go by themselves. Keep walking, and do not walk yourself into a corner.
 */
final class FloorForgets extends NightHunt {
    private static final int SIDE = 9;
    private static final String[] RUG = {"red_wool", "purple_wool", "blue_wool"};

    private Bone[] tiles, cracks, pits, posts;
    private static final int HEEDS = 4;

    private final int[] weight = new int[SIDE * SIDE];
    private final int[] falls = new int[SIDE * SIDE];
    private final int[] backs = new int[SIDE * SIDE];
    private int active, crumble, gone, loose, every;
    private final int[] wanted = {-1, -1, -1, -1, -1, -1, -1, -1};

    @Override
    protected void build() {
        active = ticks(stage.option("active-ticks"));
        crumble = Math.max(18, ticks(stage.option("crumble-ticks")));
        gone = ticks(stage.option("gone-ticks"));
        loose = Math.round(stage.option("loose"));
        every = Math.max(20, ticks(34));
        tiles = bones(SIDE * SIDE);
        cracks = bones(SIDE * SIDE);
        pits = bones(SIDE * SIDE);
        for (int i = 0; i < SIDE * SIDE; i++) {
            falls[i] = -1;
            box(tiles[i], RUG[(i / SIDE + i % SIDE) % RUG.length], 0, 0.02f, 0, 1.9f, 0.04f, 1.9f);
            beam(cracks[i], "black_concrete", -0.9f, 0.06f, -0.5f, 0.1f, 0.06f, 0.1f, 0.09f);
            beam(cracks[i], "black_concrete", 0.1f, 0.06f, 0.1f, 0.9f, 0.06f, 0.7f, 0.09f);
            beam(cracks[i], "black_concrete", 0.1f, 0.06f, 0.1f, -0.2f, 0.06f, 0.9f, 0.09f);
            box(pits[i], "black_concrete", 0, 0.03f, 0, 1.96f, 0.05f, 1.96f);
            box(pits[i], "crying_obsidian", 0, 0.05f, 0, 0.5f, 0.03f, 0.5f);
        }
        posts = bones(4);
        for (Bone post : posts) {
            box(post, "dark_oak_log", 0, 2, 0, 0.7f, 4, 0.7f);
            box(post, "shroomlight", 0, 4.4f, 0, 0.8f, 0.8f, 0.8f);
        }
        // Inside the outer squares, so leaning on the rail is no way off a fallen one
        hold(Fence.box(0, 0, SIDE - 0.45f, SIDE - 0.45f));
    }

    private static float cx(int tile) {
        return (tile % SIDE - SIDE / 2) * 2;
    }

    private static float cz(int tile) {
        return (tile / SIDE - SIDE / 2) * 2;
    }

    private static int tileAt(float x, float z) {
        int col = Math.max(0, Math.min(SIDE - 1, Math.round(x / 2) + SIDE / 2));
        int row = Math.max(0, Math.min(SIDE - 1, Math.round(z / 2) + SIDE / 2));
        return row * SIDE + col;
    }

    @Override
    public int duration() {
        return stage.warn() + active + 20;
    }

    private boolean goneOn(int tile, int t) {
        return falls[tile] >= 0 && t >= falls[tile] && t < backs[tile];
    }

    private void doom(int tile, int when) {
        falls[tile] = when;
        backs[tile] = when + gone;
    }

    @Override
    protected void run(int t, Frame f) {
        boolean on = t >= stage.warn() && t < stage.warn() + active;
        if (on) {
            // A square notices weight that rests on it, not a toe clipping its corner in passing
            for (int i = 0; i < SIDE * SIDE; i++) {
                boolean under = false;
                for (Actor actor : stage.actors) {
                    under |= Math.abs(actor.pos.x - cx(i)) <= 1.02f && Math.abs(actor.pos.z - cz(i)) <= 1.02f;
                }
                weight[i] = under ? weight[i] + 1 : 0;
                if (weight[i] >= HEEDS && falls[i] < 0) doom(i, t + crumble - HEEDS);
            }
            if ((t - stage.warn()) % every == every - 1) {
                int placed = 0;
                for (int tries = 0; tries < 60 && placed < loose; tries++) {
                    int tile = stage.random.nextInt(SIDE * SIDE);
                    boolean under = false;
                    for (Actor actor : stage.actors) under |= actor.distanceXZ(cx(tile), cz(tile)) < 4.5f;
                    if (!under && falls[tile] < 0) {
                        doom(tile, t + 30);
                        placed++;
                    }
                }
            }
        }
        float rise = smooth(t / 20f);
        int dust = 0;
        for (int i = 0; i < SIDE * SIDE; i++) {
            if (falls[i] >= 0 && t >= backs[i]) falls[i] = -1;
            boolean fallen = goneOn(i, t);
            float x = cx(i), z = cz(i);
            Frame.State tile = put(f, tiles[i], x, -0.3f * (1 - rise), z);
            Frame.State crack = put(f, cracks[i], x, 0, z).rotY(i * 1.57);
            Frame.State pit = put(f, pits[i], x, 0, z);
            if (fallen) tile.hide();
            else pit.hide();
            if (falls[i] < 0 || t >= falls[i]) crack.hide();
            else if (t % 6 == i % 6 && dust++ < 10) f.particle("DUST_PLUME", x, 0.15f, z, 3, 0.6f);
            if (on && falls[i] == t) {
                f.particle("LARGE_SMOKE", x, 0.1f, z, 4, 0.6f);
                if (dust++ < 14) f.sound("block.wood.break", x, 0.2f, z, 2, 0.5f);
                f.hit(new Hit.Rect(x, z, 0.68f, 0.68f, 0, -1, 0.7f));
            } else if (on && fallen) {
                f.hit(new Hit.Rect(x, z, 0.68f, 0.68f, 0, -1, 0.7f));
                if (t % 20 == i % 20 && dust++ < 16) f.particle("REVERSE_PORTAL", x, 0.3f, z, 3, 0.5f);
            }
        }
        for (int i = 0; i < posts.length; i++) {
            float x = i % 2 == 0 ? -10 : 10, z = i < 2 ? -10 : 10;
            put(f, posts[i], x, -5 * (1 - rise), z);
            if (t % 10 == i) f.particle("SOUL_FIRE_FLAME", x, 5, z, 4, 0.3f);
        }
        if (t == stage.warn()) f.sound("entity.warden.heartbeat", 0, 1, 0, 5, 0.8f);
        if (t == 4) f.notice("The floor forgets you: keep walking", 0xC8A0FF);
    }

    private static final int DEEP = 14;

    /** Whether a tile would hold someone who walked over it at a given moment. */
    private boolean holds(int tile, int when) {
        // Back again well before arriving: its edge is underfoot some ticks before its middle is
        return falls[tile] < 0 || backs[tile] <= when - 11 || falls[tile] > when + 6;
    }

    /** Only the path matters here, so the coach walks it and nothing else. */
    @Override
    public Coach coach(int t, Actor me) {
        return wish(t, me);
    }

    /** The tiles one step from here that will hold, the most hemmed-in first so none are left behind. */
    private List<Integer> steps(int from, int when, boolean[] used) {
        List<Integer> open = new ArrayList<>(8);
        int col = from % SIDE, row = from / SIDE;
        for (int dc = -1; dc <= 1; dc++) {
            for (int dr = -1; dr <= 1; dr++) {
                int c = col + dc, r = row + dr;
                if (dc == 0 && dr == 0 || c < 0 || r < 0 || c >= SIDE || r >= SIDE) continue;
                int tile = r * SIDE + c;
                int arrive = when + (dc != 0 && dr != 0 ? 11 : 8);
                if (used[tile] || !holds(tile, arrive)) continue;
                // A step on the slant brushes the squares either side
                if (dc != 0 && dr != 0 && (goneOn(row * SIDE + c, arrive) || goneOn(r * SIDE + col, arrive))) continue;
                open.add(tile);
            }
        }
        return open;
    }

    /** Where a square comes on the way round the outside, or -1 for one inside. */
    private static int round(int tile) {
        int col = tile % SIDE, row = tile / SIDE, last = SIDE - 1;
        if (row == 0) return col;
        if (col == last) return last + row;
        if (row == last) return 3 * last - col;
        if (col == 0) return 4 * last - row;
        return -1;
    }

    /** The long way round the outside first: it gives every square the longest time to come back. */
    private static int liking(int from, int next) {
        int a = round(from), b = round(next);
        if (b < 0) return 9 - Math.max(Math.abs(next % SIDE - SIDE / 2), Math.abs(next / SIDE - SIDE / 2));
        if (a < 0) return 2;
        int ahead = Math.floorMod(b - a, 4 * (SIDE - 1));
        return ahead == 1 ? 0 : ahead == 2 ? 1 : 8;
    }

    private List<Integer> choices(int from, int when, boolean[] used) {
        List<Integer> open = steps(from, when, used);
        int[] worth = new int[SIDE * SIDE];
        for (int next : open) worth[next] = liking(from, next) * 10 + steps(next, when + 8, used).size();
        open.sort((a, b) -> worth[a] - worth[b]);
        return open;
    }

    /** How many squares lie within a few steps of a tile. */
    private int breadth(int from, int when, boolean[] used) {
        boolean[] seen = used.clone();
        seen[from] = true;
        List<Integer> edge = List.of(from);
        int count = 0;
        for (int step = 0; step < 4; step++) {
            List<Integer> further = new ArrayList<>();
            for (int tile : edge) {
                for (int next : steps(tile, when + step * 8, seen)) {
                    seen[next] = true;
                    further.add(next);
                }
            }
            count += further.size();
            edge = further;
        }
        return count;
    }

    /** How many more steps can be had from a tile without being caught out. */
    private int reach(int tile, int when, int depth, boolean[] used, int[] budget) {
        if (depth >= DEEP || --budget[0] <= 0) return depth;
        used[tile] = true;
        int best = depth;
        for (int next : choices(tile, when, used)) {
            best = Math.max(best, reach(next, when + 9, depth + 1, used, budget));
            if (best >= DEEP) break;
        }
        used[tile] = false;
        return best;
    }

    @Override
    protected Coach wish(int t, Actor me) {
        if (t < stage.warn() - 12 || t >= stage.warn() + active) return Coach.NONE;
        int who = Math.max(0, stage.actors.indexOf(me)) % wanted.length;
        int goal = wanted[who];
        // Having stepped onto it starts it cracking, so carry on to its middle all the same
        if (goal >= 0 && me.distanceXZ(cx(goal), cz(goal)) > 0.3f && !goneOn(goal, t + 6)) {
            return Coach.run(cx(goal), cz(goal), "Keep walking");
        }
        int here = tileAt(me.pos.x, me.pos.z);
        boolean[] used = new boolean[SIDE * SIDE];
        used[here] = true;
        // Of the ways that lead furthest, take the one with the most floor round about
        int best = -1, far = -1, most = -1000;
        for (int next : choices(here, t, used)) {
            int depth = reach(next, t + 9, 1, used, new int[]{600});
            int open = breadth(next, t + 8, used) * 2 - liking(here, next);
            if (depth > far || depth == far && open > most) {
                far = depth;
                most = open;
                best = next;
            }
        }
        if (best < 0) return Coach.NONE;
        wanted[who] = best;
        return Coach.run(cx(best), cz(best), "Keep walking");
    }

    @Override
    public int immunityTicks() {
        return 22;
    }
}
