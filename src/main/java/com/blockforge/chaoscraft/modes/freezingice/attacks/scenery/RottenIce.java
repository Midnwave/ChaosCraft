package com.blockforge.chaoscraft.modes.freezingice.attacks.scenery;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.*;

import static com.blockforge.chaoscraft.modes.freezingice.attacks.display.IceShapes.*;

/**
 * The floor is a frozen mere gone rotten. Every slab you tread gives way a moment after you touch it
 * and takes a while to freeze again, so the way you came is never the way back.
 */
public class RottenIce extends ZoneScript {
    private static final int SIDE = 9, TILES = SIDE * SIDE;
    private static final float TILE = 2, EDGE = SIDE * TILE / 2;

    private int fuse, refreeze, run;
    private final int[] from = new int[TILES], to = new int[TILES];
    private final List<int[]> gone = new ArrayList<>();
    private final Bone[] slabs = new Bone[TILES], water = new Bone[TILES], cracks = new Bone[TILES];
    private Bone bank;
    private final Map<UUID, Integer> aim = new HashMap<>();

    @Override
    protected void build() {
        fuse = Math.max(22, Math.round(stage.option("crack-ticks") / stage.speed()));
        refreeze = Math.round(stage.option("refreeze-ticks"));
        run = Math.round(stage.option("seconds") * 20);
        for (int i = 0; i < TILES; i++) {
            from[i] = to[i] = -1000;
            float x = x(i), z = z(i);
            box(slabs[i] = bone(), (i * 7) % 5 == 0 ? "blue_ice" : (i % 2 == 0 ? "packed_ice" : "ice"), x, 0.04f, z,
                    TILE * 0.95f, 0.08f, TILE * 0.95f);
            box(water[i] = bone(), "black_concrete", x, 0.02f, z, TILE * 0.9f, 0.05f, TILE * 0.9f);
            box(water[i], "light_blue_stained_glass", x + 0.4f, 0.09f, z - 0.3f, 0.6f, 0.08f, 0.45f).rotY(i);
            Bone crack = cracks[i] = bone();
            box(crack, "black_concrete", x, 0.1f, z, TILE * 0.8f, 0.02f, 0.09f).rotY(0.6 + i);
            box(crack, "black_concrete", x + 0.2f, 0.1f, z - 0.3f, TILE * 0.5f, 0.02f, 0.07f).rotY(2.0 + i);
        }
        bank = bone();
        rimBox(bank, EDGE + 0.4f, EDGE + 0.4f);
        for (int i = 0; i < 16; i++) {
            double a = i * Math.PI / 8;
            float x = sin(a) * 12.6f, z = cos(a) * 12.6f;
            box(bank, "mud", x, 0.25f, z, 2.2f, 0.5f, 1.4f).rotY(a);
            beam(bank, "mangrove_roots", x, 0.4f, z, x * 1.04f, 2.4f + (i % 3) * 0.7f, z * 1.04f, 0.35f);
        }
    }

    private static float x(int tile) {
        return (tile % SIDE - SIDE / 2) * TILE;
    }

    private static float z(int tile) {
        return (tile / SIDE - SIDE / 2) * TILE;
    }

    private static int tileAt(float px, float pz) {
        int i = (int) Math.floor((px + EDGE) / TILE), k = (int) Math.floor((pz + EDGE) / TILE);
        return Math.max(0, Math.min(SIDE - 1, k)) * SIDE + Math.max(0, Math.min(SIDE - 1, i));
    }

    @Override
    public int duration() {
        return stage.warn() + run + 30;
    }

    @Override
    public Fence fence(int t) {
        return Fence.box(0, 0, EDGE - 0.1f, EDGE - 0.1f);
    }

    @Override
    protected int lead() {
        return Math.min(36, fuse);
    }

    @Override
    protected int warningColour() {
        return 0xFF8844;
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        for (int[] hole : gone) {
            if (t >= hole[1] && t < hole[2]) hits.add(new Hit.Rect(x(hole[0]), z(hole[0]), 0.95f, 0.95f, 0, 0, 0.55f));
        }
        return hits;
    }

    @Override
    protected void show(int t, Frame f) {
        float rise = smooth(t / 22f);
        f.bone(bank).at(0, -4 * (1 - rise), 0);
        if (t >= stage.warn() && t < stage.warn() + run) {
            for (Actor actor : stage.actors) {
                int tile = tileAt(actor.pos.x, actor.pos.z);
                boolean sound = Math.abs(actor.pos.x) <= EDGE && Math.abs(actor.pos.z) <= EDGE && to[tile] <= t;
                if (!sound || actor.air > 0.1f) continue;
                from[tile] = t + fuse;
                to[tile] = from[tile] + refreeze;
                gone.add(new int[]{tile, from[tile], to[tile]});
                replan();
                f.sound("block.glass.step", x(tile), 0.2f, z(tile), 2f, 0.5f);
            }
        }
        for (int i = 0; i < TILES; i++) {
            boolean broken = t >= from[i] && t < to[i];
            boolean cracking = from[i] > t && to[i] > t;
            Frame.State slab = f.bone(slabs[i]).at(0, -1.2f * (1 - rise), 0);
            Frame.State hole = f.bone(water[i]);
            Frame.State crack = f.bone(cracks[i]);
            if (broken) {
                slab.hide();
                int since = t - from[i];
                if (since == 0) {
                    f.particle("SPLASH", x(i), 0.3f, z(i), 24, 0.7f);
                    f.particle("ITEM_SNOWBALL", x(i), 0.3f, z(i), 6, 0.6f);
                    f.sound("block.glass.break", x(i), 0.3f, z(i), 1.5f, 0.6f);
                    f.sound("entity.player.splash", x(i), 0.3f, z(i), 1.2f, 0.7f);
                }
                if ((t + i * 7) % 24 == 0) f.particle("BUBBLE_POP", x(i), 0.2f, z(i), 5, 0.6f);
                if (i % 9 == 4) {
                    f.prop("bone" + i, "item:bone", x(i), 0.12f + sin(t * 0.15 + i) * 0.08f, z(i), t * 0.03f + i, 1.8f);
                }
            } else hole.hide();
            if (cracking) {
                float shake = from[i] - t < 10 ? sin(t * 2.4 + i) * 0.03f : 0;
                slab.at(shake, -1.2f * (1 - rise), -shake);
            } else crack.hide();
            if (t == to[i]) {
                f.particle("SNOWFLAKE", x(i), 0.3f, z(i), 6, 0.7f);
                f.sound("block.powder_snow.place", x(i), 0.2f, z(i), 0.8f, 1.6f);
            }
        }
        for (int k = 0; k < 3; k++) {
            float a = t * 0.04f + k * 2.1f;
            f.prop("bat" + k, "mob:bat", sin(a) * 7, 4 + sin(a * 3) * 0.8f, cos(a) * 7, a + 1.57f, 1.5f);
        }
        if (t % 5 == 0) frost(f, sin(t * 0.05) * 6, 2, cos(t * 0.08) * 6, 12, 3);
        if (t % 8 == 0) f.particle("CLOUD", sin(t * 0.31) * 8, 0.3f, cos(t * 0.23) * 8, 4, 1.4f);
        if (t % 40 == 0 && t >= stage.warn()) chill(f, 1, 0, 0, 13);
        if (t == 4) f.notice("The ice is rotten. Every slab you tread gives way behind you", 0xFFB877);
        if (t == stage.warn() + run) f.sound("block.glass.place", 0, 1, 0, 4f, 0.5f);
    }

    /** True when a slab stays up long enough, from tick t, to be walked across. */
    private boolean whole(int tile, int t) {
        return !(t + 13 >= from[tile] && t - 2 < to[tile]);
    }

    /** True when a slab has not been trodden and is not down. */
    private boolean fresh(int tile, int t) {
        return to[tile] <= t;
    }

    /** The slabs beside this one. No diagonals: cutting a corner treads a slab for nothing. */
    private List<Integer> around(int tile) {
        List<Integer> near = new ArrayList<>(4);
        int i = tile % SIDE, k = tile / SIDE;
        if (i > 0) near.add(tile - 1);
        if (i < SIDE - 1) near.add(tile + 1);
        if (k > 0) near.add(tile - SIDE);
        if (k < SIDE - 1) near.add(tile + SIDE);
        return near;
    }

    private int freshAround(int tile, int t) {
        int count = 0;
        for (int next : around(tile)) if (fresh(next, t)) count++;
        return count;
    }

    @Override
    public Coach coach(int t, Actor me) {
        if (t < stage.warn() - 6 || t >= stage.warn() + run + refreeze) return Coach.NONE;
        int here = tileAt(me.pos.x, me.pos.z);
        Integer goal = aim.get(me.id);
        boolean arrived = goal == null || me.distanceXZ(x(goal), z(goal)) < 0.3f;
        if (arrived || goal != here && !whole(goal, t)) {
            goal = choose(here, t);
            aim.put(me.id, goal);
        }
        boolean hurry = from[here] > t && from[here] - t < 14;
        return hurry ? Coach.run(x(goal), z(goal), "It is going. Move!")
                : Coach.go(x(goal), z(goal), "Fresh ice. Keep going");
    }

    /** How many untrodden slabs can still be walked to from this one without going back over `not`. */
    private int room(int start, int not, int t) {
        boolean[] seen = new boolean[TILES];
        Deque<Integer> queue = new ArrayDeque<>();
        queue.add(start);
        seen[start] = true;
        seen[not] = true;
        int count = 0;
        while (!queue.isEmpty()) {
            int at = queue.poll();
            count++;
            for (int next : around(at)) {
                if (seen[next] || !fresh(next, t)) continue;
                seen[next] = true;
                queue.add(next);
            }
        }
        return count;
    }

    /**
     * The next slab to step to. Onto untrodden ice beside you where that leaves the most still open,
     * hugging what is already broken; otherwise the first stride of the shortest way back to some.
     */
    private int choose(int here, int t) {
        int step = -1, most = 0;
        for (int next : around(here)) {
            if (!fresh(next, t)) continue;
            int score = room(next, here, t) * 8 - freshAround(next, t);
            if (step < 0 || score > most) {
                step = next;
                most = score;
            }
        }
        if (step >= 0) return step;
        int[] first = new int[TILES];
        Arrays.fill(first, -1);
        Deque<int[]> queue = new ArrayDeque<>();
        queue.add(new int[]{here, 0});
        first[here] = here;
        int best = here, bestSteps = 99, bestScore = 99;
        while (!queue.isEmpty()) {
            int[] at = queue.poll();
            if (at[1] >= bestSteps) break;
            for (int next : around(at[0])) {
                if (first[next] >= 0 || !whole(next, t + at[1] * 9)) continue;
                first[next] = at[0] == here ? next : first[at[0]];
                if (fresh(next, t)) {
                    int score = freshAround(next, t);
                    if (score == 0) score = 9;
                    if (at[1] + 1 < bestSteps || at[1] + 1 == bestSteps && score < bestScore) {
                        best = first[next];
                        bestSteps = at[1] + 1;
                        bestScore = score;
                    }
                }
                queue.add(new int[]{next, at[1] + 1});
            }
        }
        if (bestSteps < 99) return best;
        // Nothing untrodden within reach: take whatever stays up longest
        int longest = here;
        for (int next : around(here)) if (whole(next, t)) return next;
        for (int next : around(here)) if (from[next] > from[longest]) longest = next;
        return longest;
    }
}