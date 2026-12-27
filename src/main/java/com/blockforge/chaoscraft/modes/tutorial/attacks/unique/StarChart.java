package com.blockforge.chaoscraft.modes.tutorial.attacks.unique;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

/**
 * Fill the class star chart: walk over every square to stick its star on, while flying rubbers peel
 * stars off again and the teacher's ruler slides across at ankle height.
 */
class StarChart extends LessonJob {
    private static final float CELL = 2.4f;

    private int side, gap, rulerGap;
    private float speed;
    private boolean[] filled;
    private Bone[] squares, stars;
    private Bone ruler, frame;
    private final Drops rubbers = new Drops();
    private final List<int[]> peels = new ArrayList<>();
    private int rulerAt = -1000, way = 1;

    @Override
    protected void make() {
        side = Math.round(stage.option("squares"));
        gap = beat(stage.option("rubber-gap"), 56);
        rulerGap = beat(stage.option("ruler-gap"), 70);
        speed = 0.3f * Math.max(0.9f, stage.speed());
        filled = new boolean[side * side];
        squares = new Bone[side * side];
        stars = new Bone[side * side];
        for (int i = 0; i < side * side; i++) {
            squares[i] = bone().add(School.box((i / side + i % side) % 2 == 0 ? "white_concrete" : "light_blue_concrete", 0,
                    0.03f, 0, CELL - 0.1f, 0.06f, CELL - 0.1f));
            stars[i] = bone();
            stars[i].add(School.box("gold_block", 0, 0.1f, 0, 1.0f, 0.06f, 1.0f));
            stars[i].add(School.box("gold_block", 0, 0.101f, 0, 1.0f, 0.06f, 1.0f).rotY(Math.PI / 4));
        }
        frame = bone();
        float half = side * CELL / 2 + 0.2f;
        for (int k = -1; k <= 1; k += 2) {
            frame.add(School.box("red_concrete", 0, 0.1f, k * half, half * 2 + 0.3f, 0.2f, 0.3f));
            frame.add(School.box("red_concrete", k * half, 0.1f, 0, 0.3f, 0.2f, half * 2 + 0.3f));
        }
        ruler = bone();
        ruler.add(School.box("stripped_birch_wood", 0, 0.3f, 0, 13f, 0.35f, 0.4f));
        for (int k = -6; k <= 6; k++) ruler.add(School.box("black_concrete", k, 0.49f, 0, 0.07f, 0.04f, 0.3f));
    }

    private float x(int i) {
        return (i / side - (side - 1) / 2f) * CELL;
    }

    private float z(int i) {
        return (i % side - (side - 1) / 2f) * CELL;
    }

    @Override
    protected float yardRadius() {
        return 10;
    }

    @Override
    protected int window() {
        return side * side * 18 + 220;
    }

    @Override
    protected String task() {
        return "Put a star on every square of the chart";
    }

    @Override
    protected void work(int t, Frame f) {
        if (t >= stage.warn()) {
            for (Actor actor : stage.actors) {
                for (int i = 0; i < filled.length; i++) {
                    if (!filled[i] && actor.air < 0.5f && Math.abs(actor.pos.x - x(i)) <= 0.9f
                            && Math.abs(actor.pos.z - z(i)) <= 0.9f) {
                        filled[i] = true;
                        f.sound("block.note_block.chime", x(i), 0.5f, z(i), 2f, 0.6f + count() * 0.05f);
                        f.particle("WAX_ON", x(i), 0.6f, z(i), 8, 0.5f);
                    }
                }
            }
            if ((t - stage.warn() - gap) % gap == 0 && t >= stage.warn() + gap) {
                List<Integer> gold = new ArrayList<>();
                for (int i = 0; i < filled.length; i++) if (filled[i]) gold.add(i);
                if (!gold.isEmpty()) {
                    int i = gold.get(stage.random.nextInt(gold.size()));
                    rubbers.add(x(i), z(i), fit(1.05f), t + 32);
                    peels.add(new int[]{t + 32, i});
                }
            }
        }
        for (int[] peel : peels) {
            if (peel[0] == t) filled[peel[1]] = false;
        }
        if (t >= stage.warn() - 20 && (t - stage.warn() + 20) % rulerGap == 0) {
            rulerAt = t + 24;
            way = stage.random.nextBoolean() ? 1 : -1;
        }
    }

    private int count() {
        int n = 0;
        for (boolean b : filled) if (b) n++;
        return n;
    }

    private Float ruler(int t) {
        float run = (t - rulerAt) * speed;
        return run < 0 || run > 16 ? null : way * (run - 8);
    }

    @Override
    protected List<Hit> hazards(int t) {
        List<Hit> hits = new ArrayList<>(rubbers.hits(t));
        Float at = ruler(t);
        if (at != null) hits.add(new Hit.Lane(-6.5f, at, 6.5f, at, 0.45f, 0, 0.55f));
        return hits;
    }

    @Override
    protected boolean done() {
        return count() >= filled.length;
    }

    @Override
    protected void show(int t, Frame f) {
        float down = sunk(t);
        f.bone(frame).at(0, -down * 0.3f, 0);
        for (int i = 0; i < filled.length; i++) {
            f.bone(squares[i]).at(x(i), -down * 0.3f, z(i));
            if (filled[i]) f.bone(stars[i]).at(x(i), 0, z(i));
            else f.bone(stars[i]).hide();
        }
        Float at = ruler(t);
        if (at != null && running(t)) f.bone(ruler).at(0, 0, at);
        else hide(f, ruler);
        if (running(t) && t < rulerAt) {
            if (t % 4 == 0) f.warn(new Hit.Lane(-6.5f, -way * 8, 6.5f, -way * 8, 0.45f, 0, 0.55f), 0xFFE030);
            if (t == rulerAt - 24) f.sound("block.wood.place", 0, 0.5f, -way * 8, 4f, 0.5f);
        }
        rubbers.show(t, f, "pink_dye");
        if (passed(t)) {
            f.notice("Chart full!", GOOD);
            f.particle("FIREWORK", 0, 3, 0, 40, 2f);
            starAll(f);
        }
    }

    @Override
    protected Coach goal(int t, Actor me) {
        if (t < stage.warn()) return rest("Get ready");
        for (int k = 0; k <= 5; k++) {
            Float at = ruler(t + k);
            if (at != null && Math.abs(at - me.pos.z) < 0.8f) return rest("Jump the ruler");
        }
        // Up one column and down the next, taking whatever is still bare
        for (int k = 0; k < filled.length; k++) {
            int column = k / side;
            int i = column * side + (column % 2 == 0 ? k % side : side - 1 - k % side);
            if (!filled[i]) return Coach.run(x(i), z(i), "Onto a bare square");
        }
        return Coach.NONE;
    }
}
