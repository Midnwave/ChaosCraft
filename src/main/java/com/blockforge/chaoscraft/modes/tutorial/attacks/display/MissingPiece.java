package com.blockforge.chaoscraft.modes.tutorial.attacks.display;

import com.blockforge.chaoscraft.api.rig.*;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/**
 * A giant jigsaw stands unfinished. Carry each missing piece to it while spare pieces rain down on
 * you out of the box.
 */
class MissingPiece extends ToyJob {
    private static final float GOAL_Z = 6.2f;
    private static final float BOARD_Z = 8f;

    private Bone board;
    private Bone[] loose, set, falling;
    private Tasks.Carry[] carries;
    private int[] holes;
    private int pieces, dropGap, fall, placed, placedAt = -100;
    private float half;
    private final List<float[]> drops = new ArrayList<>();

    @Override
    protected void make() {
        pieces = Math.round(stage.option("pieces"));
        dropGap = beat(stage.option("drop-gap"), 24);
        fall = beat(34, 26);
        half = stage.option("drop-size") * stage.size() / 2;

        int[] order = {4, 6, 2, 0, 8};
        holes = new int[pieces];
        System.arraycopy(order, 0, holes, 0, pieces);
        board = bone();
        for (int cell = 0; cell < 9; cell++) {
            if (indexOf(cell) >= 0) continue;
            piece(board, colour(cell), cellX(cell), cellY(cell), BOARD_Z, true);
        }
        for (int k = -1; k <= 1; k += 2) {
            board.add(Toy.box("stripped_oak_log", k * 2.45f, 2.6f, BOARD_Z + 0.1f, 0.3f, 5.2f, 0.3f));
            board.add(Toy.box("stripped_oak_log[axis=x]", 0, 2.6f + k * 2.3f, BOARD_Z + 0.1f, 5.2f, 0.3f, 0.3f));
            board.add(Toy.beam("stripped_oak_log", k * 2.4f, 4, BOARD_Z + 0.2f, k * 2.6f, 0, BOARD_Z + 2, 0.25f));
        }
        Toy.ring(board, "lime_concrete", 0, 0.05f, GOAL_Z, 1.8f, 18, 0.18f, 0.06f);

        carries = new Tasks.Carry[pieces];
        loose = new Bone[pieces];
        set = new Bone[pieces];
        float side = stage.random.nextBoolean() ? 1 : -1;
        for (int i = 0; i < pieces; i++) {
            double a = Math.toRadians(side * (105 + stage.random.nextFloat() * 50));
            side = -side;
            float far = 6 + stage.random.nextFloat() * 1.5f;
            carries[i] = new Tasks.Carry(sin(a) * far, cos(a) * far, 0, GOAL_Z);
            loose[i] = bone();
            piece(loose[i], colour(holes[i]), 0, 0, 0, false);
            set[i] = bone();
            piece(set[i], colour(holes[i]), cellX(holes[i]), cellY(holes[i]), BOARD_Z, true);
        }
        falling = new Bone[5];
        for (int i = 0; i < falling.length; i++) {
            falling[i] = bone();
            String wool = Toy.BRIGHT[(i * 3) % Toy.BRIGHT.length];
            falling[i].add(Toy.box(wool, 0, 0, 0, half * 1.7f, 0.5f, half * 1.7f));
            falling[i].add(Toy.box(wool, half, 0, 0, half * 0.6f, 0.49f, half * 0.6f));
            falling[i].add(Toy.box(wool, 0, 0, -half, half * 0.6f, 0.48f, half * 0.6f));
        }
    }

    private int indexOf(int cell) {
        for (int i = 0; i < pieces; i++) if (holes[i] == cell) return i;
        return -1;
    }

    private static float cellX(int cell) {
        return 1.35f - (cell % 3) * 1.35f;
    }

    private static float cellY(int cell) {
        return 1.25f + (cell / 3) * 1.35f;
    }

    private static String colour(int cell) {
        String[] picture = {"lime_concrete", "lime_concrete", "green_concrete", "light_blue_concrete", "yellow_concrete",
                "light_blue_concrete", "light_blue_concrete", "white_concrete", "light_blue_concrete"};
        return picture[cell];
    }

    /** A jigsaw piece with its knobs: upright in the frame, or lying flat. */
    private static void piece(Bone bone, String block, float x, float y, float z, boolean upright) {
        if (upright) {
            bone.add(Toy.box(block, x, y, z, 1.28f, 1.28f, 0.3f));
            Toy.wheel(bone, block, x + 0.66f, y, z - 0.02f, 0.2f, 0.3f);
            bone.add(Toy.box("black_concrete", x, y + 0.66f, z - 0.02f, 0.34f, 0.16f, 0.3f));
        } else {
            bone.add(Toy.box(block, 0, 0, 0, 1.28f, 0.3f, 1.28f));
            Toy.disc(bone, block, 0.72f, 0, 0, 0.3f, 0.3f);
            bone.add(Toy.box("black_concrete", 0, 0.02f, 0.66f, 0.34f, 0.3f, 0.16f));
        }
    }

    @Override
    protected float yardRadius() {
        return 10;
    }

    @Override
    protected int window() {
        return pieces * 130 + 100;
    }

    @Override
    protected String task() {
        return "Carry the piece to the puzzle";
    }

    @Override
    protected void work(int t, Frame f) {
        if (t < stage.warn()) return;
        if ((t - stage.warn()) % dropGap == 0) {
            Vector3f p = ahead(stage.target, fall / 3);
            drops.add(new float[]{p.x, p.z, t + fall});
        }
        Tasks.Carry carry = carries[placed];
        boolean held = carry.held();
        carry.update(stage.actors);
        if (!held && carry.held()) f.sound("block.wool.place", carry.x(), 1, carry.z(), 3f, 1.5f);
        if (carry.delivered()) {
            placedAt = t;
            f.sound("block.wood.place", 0, 2, BOARD_Z, 3f, 1.2f);
            f.sound("block.note_block.chime", 0, 2, BOARD_Z, 3f, 1 + placed * 0.25f);
            if (placed < pieces - 1) {
                placed++;
                f.notice("And the next piece!", 0xFFD040);
            }
        }
    }

    private Vector3f ahead(Actor actor, int ticks) {
        Vector3f at = new Vector3f(actor.velocity.x, 0, actor.velocity.z);
        if (at.length() > 0.3f) at.normalize(0.3f);
        at.mul(ticks).add(actor.pos.x, 0, actor.pos.z);
        Fence.circle(0, 0, yardRadius()).hold(at);
        return at;
    }

    @Override
    protected List<Hit> hazards(int t) {
        List<Hit> hits = new ArrayList<>();
        for (float[] drop : drops) {
            if (t >= drop[2] && t < drop[2] + 3) hits.add(new Hit.Rect(drop[0], drop[1], half, half, 0, 0, 2));
        }
        return hits;
    }

    @Override
    protected boolean done() {
        return carries[pieces - 1].delivered();
    }

    @Override
    protected void show(int t, Frame f) {
        float down = sunk(t);
        f.bone(board).at(0, -down, 0);
        for (int i = 0; i < pieces; i++) {
            Tasks.Carry carry = carries[i];
            if (carry.delivered()) {
                f.bone(set[i]).at(0, -down, 0);
                hide(f, loose[i]);
                continue;
            }
            hide(f, set[i]);
            if (i != placed) {
                hide(f, loose[i]);
                continue;
            }
            boolean held = carry.held();
            float y = held ? 2.7f : 0.2f + Math.abs(sin(t * 0.1)) * 0.25f;
            f.bone(loose[i]).at(carry.x(), y - down, carry.z()).rotY(held ? 0 : t * 0.03);
            if (t % 8 == 0 && t < deadline()) {
                if (held) f.dust(0x60FF60, 0, 0.5f, GOAL_Z, 10, 1f, 1.4f);
                else f.particle("END_ROD", carry.x(), 1.2f, carry.z(), 3, 0.2f);
            }
        }
        int shown = 0;
        for (int i = drops.size() - 1; i >= 0 && shown < falling.length; i--, shown++) {
            float[] drop = drops.get(i);
            int into = t - ((int) drop[2] - fall);
            Frame.State state = f.bone(falling[i % falling.length]);
            if (into > fall + 8 || succeeded() || t >= deadline()) {
                state.hide();
                continue;
            }
            float u = clamp01(into / (float) fall);
            state.at(drop[0], 0.3f + 12 * (1 - u * u), drop[1]).rotY((1 - u) * 3);
            if (into <= fall && t % 4 == 0) f.warn(new Hit.Rect(drop[0], drop[1], half, half, 0, 0, 2), ToyZone.MARK);
            if (into == fall) {
                f.sound("block.wood.fall", drop[0], 0, drop[1], 3f, 0.7f);
                f.particle("POOF", drop[0], 0.4f, drop[1], 25, half);
            }
        }
        for (int i = shown; i < falling.length; i++) hide(f, falling[i]);
        if (succeeded() && t == placedAt + 1) {
            Toy.confetti(f, 0, 3, BOARD_Z - 0.5f, 25);
            f.sound("entity.firework_rocket.twinkle", 0, 4, BOARD_Z, 3f, 1f);
        }
    }

    @Override
    protected Coach goal(int t, Actor me) {
        if (t < stage.warn()) return new Coach(null, null, false, false, false, "A piece is missing...");
        return carries[placed].coach(me, "Pick up the piece", "Take it to the puzzle");
    }
}
