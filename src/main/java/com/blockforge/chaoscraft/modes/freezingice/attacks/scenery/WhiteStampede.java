package com.blockforge.chaoscraft.modes.freezingice.attacks.scenery;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

import static com.blockforge.chaoscraft.modes.freezingice.attacks.display.IceShapes.*;

/**
 * Something drove every beast off the mountain. They cross in ranks: bears you must go round, a knot
 * of low wolves you can hop, and one gap in each rank.
 */
public class WhiteStampede extends ZoneScript {
    private static final float YARD = 9, FROM = -15, TO = 11, CELL = 1.6f, EDGE = -8.8f;
    private static final int CELLS = 11, WAIT = 30;
    private static final int GAP = 0, WOLF = 1, BEAR = 2;

    private static final class Rank {
        int show, start, gap;
        final int[] cells = new int[CELLS];
        boolean chosen;
    }

    private Rank[] ranks;
    private float speed;
    private int way, travel;
    private Bone scenery, horn;

    @Override
    protected void build() {
        speed = stage.option("run-speed") * clamp(stage.speed(), 0.8f, 1.2f);
        travel = (int) Math.ceil((TO - FROM) / speed);
        way = stage.random.nextBoolean() ? 1 : -1;
        int gap = Math.max(46, Math.round(stage.option("rank-gap") / stage.speed()));
        ranks = new Rank[Math.round(stage.option("ranks"))];
        for (int i = 0; i < ranks.length; i++) {
            ranks[i] = new Rank();
            ranks[i].show = stage.warn() + 2 + i * gap;
            ranks[i].start = ranks[i].show + WAIT;
        }
        scenery = bone();
        rimBox(scenery, 9.6f, 9.6f);
        for (int side = -1; side <= 1; side += 2) {
            for (int i = 0; i < 6; i++) {
                float x = -10 + i * 4;
                box(scenery, "snow_block", x, 0.5f, side * 11, 3.6f, 1.0f, 1.8f).rotY(i * 0.2);
                beam(scenery, "spruce_log", x + 1, 0.8f, side * 11.4f, x + 1.2f, 3.6f, side * 11.6f, 0.4f);
                box(scenery, "spruce_leaves[persistent=true]", x + 1.15f, 3.0f, side * 11.55f, 1.6f, 1.0f, 1.6f);
                box(scenery, "spruce_leaves[persistent=true]", x + 1.2f, 4.0f, side * 11.6f, 0.9f, 1.0f, 0.9f).rotY(0.6);
            }
        }
        horn = bone();
        beam(horn, "bone_block", -1.6f, 3.6f, 0, 0, 4.4f, 0, 0.8f);
        beam(horn, "bone_block", 0, 4.4f, 0, 1.4f, 4.2f, 0, 0.55f);
        beam(horn, "bone_block", 1.4f, 4.2f, 0, 2.2f, 5.0f, 0, 0.35f);
        box(horn, "stripped_dark_oak_log", -0.9f, 1.8f, 0, 0.45f, 3.6f, 0.45f);
    }

    @Override
    public int duration() {
        return ranks[ranks.length - 1].start + travel + 20;
    }

    @Override
    public Fence fence(int t) {
        return Fence.box(0, 0, YARD, YARD);
    }

    @Override
    protected int lead() {
        return 30;
    }

    @Override
    protected int warningColour() {
        return 0xFFB060;
    }

    private static float middle(int cell) {
        return EDGE + (cell + 0.5f) * CELL;
    }

    private float front(Rank rank, int t) {
        return FROM + speed * Math.max(0, t - rank.start);
    }

    private void choose(int i) {
        Rank rank = ranks[i];
        // The gap moves on from where it last was, never back under your feet
        int from;
        if (i == 0) {
            Actor prey = stage.actors.get(0);
            from = Math.max(0, Math.min(CELLS - 2, (int) ((prey.pos.z - EDGE) / CELL)));
        } else from = ranks[i - 1].gap;
        int next;
        do next = stage.random.nextInt(CELLS - 1);
        while (Math.abs(next - from) < 3 || Math.abs(next - from) > 5);
        rank.gap = next;
        for (int c = 0; c < CELLS; c++) rank.cells[c] = c == next || c == next + 1 ? GAP : BEAR;
        int wolves;
        do wolves = stage.random.nextInt(CELLS - 2);
        while (wolves <= next + 1 && wolves + 2 >= next);
        for (int c = wolves; c < wolves + 3; c++) rank.cells[c] = WOLF;
        rank.chosen = true;
        replan();
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        for (Rank rank : ranks) {
            if (!rank.chosen || t < rank.start || t > rank.start + travel) continue;
            float x = way * front(rank, t);
            for (int c = 0; c < CELLS; ) {
                int kind = rank.cells[c], end = c;
                while (end + 1 < CELLS && rank.cells[end + 1] == kind) end++;
                if (kind != GAP) {
                    hits.add(new Hit.Lane(x, EDGE + c * CELL, x, EDGE + (end + 1) * CELL, kind == WOLF ? 0.4f : 0.9f,
                            0, kind == WOLF ? 0.65f : 2.2f));
                }
                c = end + 1;
            }
        }
        return hits;
    }

    @Override
    protected void show(int t, Frame f) {
        float rise = smooth(t / 24f);
        f.bone(scenery).at(0, -5 * (1 - rise), 0);
        f.bone(horn).at(-way * 12.5f, -7 * (1 - rise), 0).rotY(way > 0 ? 0 : Math.PI);
        float yaw = heading(way, 0);
        for (int i = 0; i < ranks.length; i++) {
            Rank rank = ranks[i];
            if (t == rank.show) {
                choose(i);
                f.sound("item.goat_horn.sound.0", -way * 12, 3, 0, 4f, 0.7f + (i % 3) * 0.1f);
            }
            if (!rank.chosen || t > rank.start + travel) continue;
            float x = way * front(rank, t);
            float up = smooth((t - rank.show) / 14f) * smooth((rank.start + travel - t) / 8f);
            for (int c = 0; c < CELLS; c++) {
                if (rank.cells[c] == GAP) continue;
                boolean wolf = rank.cells[c] == WOLF;
                float bound = t < rank.start ? 0 : Math.abs(sin(t * 0.55 + c * 1.3)) * (wolf ? 0.18f : 0.1f);
                // A pool of ids, one rank's worth each, so a rank keeps its own beasts
                f.prop("r" + (i % 3) + "c" + c, wolf ? "mob:wolf" : "mob:panda", x, bound - 2 * (1 - up), middle(c),
                        yaw, wolf ? 1.3f * up : 1.55f * up);
                if (t >= rank.start && (t + c) % 6 == 0) f.particle("ITEM_SNOWBALL", x - way * 0.8f, 0.2f, middle(c), 3, 0.4f);
            }
            float gap = middle(rank.gap) + CELL / 2;
            if (t % 4 == 0 && front(rank, t) < TO - 2) f.particle("END_ROD", x, 1.4f, gap, 3, 0.4f);
            if (t < rank.start && t % 6 == 0) f.particle("DUST_PLUME", x, 0.3f, 0, 20, 6);
            if (t == rank.start) f.sound("entity.ravager.roar", x, 2, 0, 4f, 1.2f);
            if (t > rank.start && (t - rank.start) % 6 == 0) {
                f.sound("entity.horse.gallop", x, 1, 0, 3f, 0.6f);
                if ((t - rank.start) % 18 == 0) f.sound("entity.wolf.ambient", x, 1, 0, 2f, 0.8f);
            }
        }
        if (t % 6 == 0) frost(f, sin(t * 0.08) * 7, 4, cos(t * 0.06) * 7, 10, 3);
        if (t % 40 == 30) chill(f, 1, 0, 0, 13);
        if (t == 4) f.notice("Stampede! Find the gap in each rank, or hop the wolves", 0xFFE0AA);
    }

    @Override
    public Coach coach(int t, Actor me) {
        for (Rank rank : ranks) {
            if (!rank.chosen || t < rank.show || t > rank.start + travel) continue;
            // Positions measured the way they run
            float a = way * me.pos.x, p = front(rank, t);
            if (p > a + 1.1f) continue;
            float gap = middle(rank.gap) + CELL / 2;
            float off = Math.abs(me.pos.z - gap);
            if (off < 0.6f) return Coach.NONE;
            float stay = clamp(Math.max(a, p + 2.5f), -YARD + 0.2f, YARD - 0.2f);
            Coach go = Coach.run(way * stay, gap, "Get to the gap");
            int mine = (int) ((me.pos.z - EDGE) / CELL);
            boolean wolves = mine >= 0 && mine < CELLS && rank.cells[mine] == WOLF;
            float near = a - front(rank, t + 2);
            return wolves && near < 0.7f && near > -0.3f && me.air <= 0.001f ? go.andJump() : go;
        }
        return Coach.NONE;
    }
}
