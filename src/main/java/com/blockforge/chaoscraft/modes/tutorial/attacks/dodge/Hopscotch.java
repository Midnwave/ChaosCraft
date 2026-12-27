package com.blockforge.chaoscraft.modes.tutorial.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

/**
 * A giant hopscotch court. The chalkboard shows a number and that square turns green: get onto it
 * before all the other squares snap shut. The numbers always step to a neighbour.
 */
class Hopscotch extends Lesson {
    private final Bone[] glow = new Bone[9];
    private final Bone[] snap = new Bone[9];
    private final Bone[] board = new Bone[9];
    private Bone court;
    private float square;
    private int every;
    private final List<Integer> calls = new ArrayList<>();

    @Override
    protected void build() {
        square = 3f * stage.size();
        every = beat(stage.option("call-ticks"), 28);
        int wanted = Math.round(stage.option("calls"));
        int at = 4;
        for (int i = 0; i < wanted; i++) {
            int next;
            do next = stage.random.nextInt(9);
            while (next == at || Math.abs(next % 3 - at % 3) > 1 || Math.abs(next / 3 - at / 3) > 1);
            calls.add(next);
            at = next;
        }

        court = bone();
        for (int i = 0; i <= 3; i++) {
            float line = (i - 1.5f) * square;
            court.add(Props.box("white_concrete", line, 0.025f, 0, 0.14f, 0.05f, square * 3 + 0.14f));
            court.add(Props.box("white_concrete", 0, 0.025f, line, square * 3 + 0.14f, 0.05f, 0.14f));
        }
        float far = square * 1.5f + 1.4f;
        court.add(Props.box("stripped_oak_log", -2.3f, 1.4f, far, 0.3f, 2.8f, 0.3f));
        court.add(Props.box("stripped_oak_log", 2.3f, 1.4f, far, 0.3f, 2.8f, 0.3f));
        court.add(Props.box("green_concrete", 0, 4f, far, 4.6f, 3.4f, 0.25f));
        court.add(Props.box("oak_planks", 0, 5.8f, far, 5f, 0.25f, 0.4f));
        court.add(Props.box("oak_planks", 0, 2.2f, far - 0.2f, 5f, 0.25f, 0.6f));
        for (int n = 0; n < 9; n++) {
            float x = x(n);
            float z = z(n);
            Props.floorNumber(court, n + 1, x, 0.05f, z, 0.32f, "white_concrete");
            glow[n] = bone();
            glow[n].add(Props.box("lime_stained_glass", x, 0.09f, z, square - 0.3f, 0.05f, square - 0.3f));
            snap[n] = bone();
            snap[n].add(Props.box("red_concrete", wide(x), 0.2f, wide(z), half(x) * 2 - 0.15f, 0.4f, half(z) * 2 - 0.15f));
            snap[n].add(Props.box("pink_concrete", x, 0.5f, z, square * 0.55f, 0.2f, square * 0.55f));
            board[n] = bone();
            Props.signNumber(board[n], n + 1, 0, 4f, far - 0.2f, 0.55f, "white_concrete");
        }
        rail(fence(0));
    }

    /** Square 1 is at the near right, 9 at the far left, read looking toward +z. */
    private float x(int n) {
        return (1 - n % 3) * square;
    }

    private float z(int n) {
        return (n / 3 - 1) * square;
    }

    /** The middle of a square's trap along one axis, pushed outward for the edge squares. */
    private static float wide(float at) {
        return at + Math.signum(at) * 0.35f;
    }

    private float half(float at) {
        return square / 2 - 0.05f + (at == 0 ? 0 : 0.35f);
    }

    @Override
    public Fence fence(int t) {
        return Fence.box(0, 0, square * 1.5f, square * 1.5f);
    }

    private int snapAt(int i) {
        return stage.warn() + 12 + i * every;
    }

    @Override
    public int duration() {
        return snapAt(calls.size() - 1) + 34;
    }

    @Override
    protected List<Hit> danger(int t) {
        for (int i = 0; i < calls.size(); i++) {
            if (t < snapAt(i) || t >= snapAt(i) + 4) continue;
            List<Hit> hits = new ArrayList<>(8);
            for (int n = 0; n < 9; n++) {
                if (n != calls.get(i)) {
                    // Outer squares reach a little past the line, so there is no sliver to hide in
                    hits.add(new Hit.Rect(wide(x(n)), wide(z(n)), half(x(n)), half(z(n)), 0, 0, 2.2f));
                }
            }
            return hits;
        }
        return List.of();
    }

    @Override
    protected void show(int t, Frame f) {
        float rise = smooth(t / 20f);
        f.bone(court).at(0, -7 * (1 - rise), 0);
        int i = 0;
        while (i < calls.size() - 1 && t >= snapAt(i) + 6) i++;
        int called = calls.get(i);
        boolean snapping = t >= snapAt(i) && t < snapAt(i) + 6;
        for (int n = 0; n < 9; n++) {
            boolean shown = n == called && t >= 16 && t < snapAt(i) + 6;
            if (shown) {
                f.bone(glow[n]).at(0, 0, 0);
                f.bone(board[n]).at(0, 0, 0);
            } else {
                hide(f, glow[n], board[n]);
            }
            if (snapping && n != called) f.bone(snap[n]).at(0, 0, 0);
            else hide(f, snap[n]);
        }
        int announced = i == 0 ? 16 : snapAt(i - 1) + 6;
        if (t == announced) {
            f.sound("block.note_block.xylophone", x(called), 1, z(called), 3f, 0.6f + called * 0.1f);
        }
        if (t < snapAt(i) && t >= announced && t % 6 == 0) {
            f.dust(0x60FF60, x(called), 0.4f, z(called), 6, square / 3, 1.4f);
        }
        if (t == snapAt(i) - 14) f.sound("block.note_block.hat", 0, 2, 0, 3f, 1f);
        if (t == snapAt(i) - 7) f.sound("block.note_block.hat", 0, 2, 0, 3f, 1.5f);
        if (t == snapAt(i)) {
            f.sound("block.piston.extend", 0, 0, 0, 3f, 0.6f);
            f.sound("block.wood.hit", 0, 0, 0, 3f, 0.6f);
            for (int n = 0; n < 9; n++) {
                if (n != called) f.particle("CLOUD", x(n), 0.6f, z(n), 6, square / 3);
            }
        }
        if (t == duration() - 14) f.sound("entity.player.levelup", 0, 1, 0, 1.5f, 1.4f);
    }
}
