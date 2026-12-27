package com.blockforge.chaoscraft.modes.corruption.attacks.unique;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

/**
 * The antivirus has flagged the most infected player. Four glass walls drop round them one at a time, then
 * everything inside is deleted: get out through the side that has not come down yet.
 */
public class Quarantine extends SysZone {
    private static final float YARD = 10;

    private int boxes, seal, notice;
    private float half;
    private float[][] centre;
    private int[][] order;
    private boolean[] cleared;
    private Bone[] walls;
    private Bone scanner, floor;

    @Override
    protected void build() {
        boxes = Math.round(stage.option("boxes"));
        seal = Math.max(7, ticks(stage.option("seal-ticks")));
        half = stage.option("box-half") * stage.size();
        notice = notice();
        centre = new float[boxes][];
        order = new int[boxes][4];
        cleared = new boolean[boxes];
        walls = new Bone[4];
        for (int i = 0; i < 4; i++) {
            walls[i] = bone();
            walls[i].add(Sys.box("purple_stained_glass", 0, 1.3f, 0, 1.96f, 2.6f, 0.16f));
            walls[i].add(Sys.box("black_concrete", 0, 2.66f, 0, 2.06f, 0.16f, 0.3f));
            walls[i].add(Sys.box("black_concrete", 0, 0.1f, 0, 2.06f, 0.2f, 0.3f));
            for (int s = -1; s <= 1; s += 2) walls[i].add(Sys.box("iron_block", s * 0.98f, 1.35f, 0, 0.14f, 2.7f, 0.26f));
            walls[i].add(Sys.box("yellow_concrete", 0, 1.6f, 0, 0.16f, 0.9f, 0.2f));
            walls[i].add(Sys.box("yellow_concrete", 0, 0.82f, 0, 0.18f, 0.18f, 0.2f));
        }
        scanner = bone();
        for (Part part : Shapes.orb("white_concrete", 0.7f)) scanner.add(part.ghost());
        scanner.add(Sys.box("red_concrete", 0, -0.7f, 0, 0.6f, 0.2f, 0.6f));
        for (int s = -1; s <= 1; s += 2) scanner.add(Sys.box("lime_concrete", s * 1.1f, 0, 0, 0.7f, 0.2f, 0.4f));
        floor = bone();
        Sys.outline(floor, "red_concrete", 1, 1, 0.07f, 0.06f);
        yard(Fence.circle(0, 0, YARD));
    }

    private int period() {
        return notice + seal * 3 + 14 + 16;
    }

    private int starts(int i) {
        return 6 + i * period();
    }

    private int lands(int i, int k) {
        return starts(i) + notice + k * seal;
    }

    private int deletes(int i) {
        return lands(i, 3) + 14;
    }

    @Override
    public int duration() {
        return starts(boxes - 1) + period() + 6;
    }

    /** The middle of the wall on one side of a box. */
    private float[] side(int box, int side) {
        double a = side * Math.PI / 2;
        return new float[]{centre[box][0] + sin(a) * half, centre[box][1] + cos(a) * half};
    }

    private void drop(int i) {
        Actor hunted = Sys.heaviest(stage);
        float x = hunted.pos.x, z = hunted.pos.z;
        centre[i] = new float[]{x, z};
        // The last side to shut must lead somewhere you are allowed to go
        List<Integer> open = new ArrayList<>();
        for (int s = 0; s < 4; s++) {
            double a = s * Math.PI / 2;
            if (Math.hypot(x + sin(a) * (half + 2.2f), z + cos(a) * (half + 2.2f)) <= YARD - 0.3f) open.add(s);
        }
        int way = open.isEmpty() ? (Math.abs(x) > Math.abs(z) ? (x > 0 ? 3 : 1) : (z > 0 ? 2 : 0))
                : open.get(stage.random.nextInt(open.size()));
        order[i][3] = way;
        int first = stage.random.nextInt(3);
        for (int k = 0; k < 3; k++) order[i][k] = (way + 1 + (first + k) % 3) % 4;
        for (int k = 0; k < 4; k++) {
            int s = order[i][k];
            double a = s * Math.PI / 2;
            float[] m = side(i, s);
            float tx = cos(a) * half, tz = -sin(a) * half;
            plan(lands(i, k), deletes(i) + 4 - lands(i, k), new Hit.Lane(m[0] - tx, m[1] - tz, m[0] + tx, m[1] + tz,
                    0.4f, 0, Sys.ROOF));
        }
        plan(deletes(i), 3, new Hit.Rect(x, z, half - 0.3f, half - 0.3f, 0, -1, Sys.ROOF));
    }

    @Override
    protected void paint(int t, Frame f) {
        int i = t < 6 ? -1 : (t - 6) / period();
        if (i >= 0 && i < boxes && t == starts(i)) {
            drop(i);
            f.notice("THREAT DETECTED: quarantine", Sys.BAD);
            f.sound("entity.elder_guardian.curse", 0, 4, 0, 1f, 1.8f);
        }
        boolean on = i >= 0 && i < boxes && centre[i] != null && t < deletes(i) + 8;
        if (!on) {
            for (Bone wall : walls) f.bone(wall).hide();
            f.bone(floor).hide();
            Actor hunted = Sys.heaviest(stage);
            Sys.pose(f, scanner).at(hunted.pos.x, 6 + 0.3f * sin(t * 0.2), hunted.pos.z).rotY(t * 0.3);
            return;
        }
        float x = centre[i][0], z = centre[i][1];
        for (int k = 0; k < 4; k++) {
            int s = order[i][k];
            float drop = clamp01((t - (lands(i, k) - 10)) / 10f);
            if (drop <= 0) {
                f.bone(walls[s]).hide();
            } else {
                float[] m = side(i, s);
                float sink = smooth((t - deletes(i)) / 8f);
                Sys.pose(f, walls[s]).at(m[0], 9 * (1 - drop * drop) - 3 * sink, m[1]).rotY(s * Math.PI / 2)
                        .scale(half, 1, 1);
            }
            if (t == lands(i, k)) {
                float[] m = side(i, s);
                f.sound("block.iron_door.close", m[0], 1, m[1], 3f, 0.6f);
                f.particle("ELECTRIC_SPARK", m[0], 0.3f, m[1], 14, half * 0.6f);
            }
        }
        Sys.pose(f, floor).at(x, 0, z).scale(half, 1, half);
        Sys.pose(f, scanner).at(x, 6 - 2 * smooth((t - starts(i)) / (float) (deletes(i) - starts(i))), z).rotY(t * 0.3);
        if (t % 5 == 0 && t < deletes(i)) {
            for (float p = -1; p <= 1; p += 0.25f) f.dust(Sys.BAD, x + p * half, 3.1f, z, 1, 0, 1f);
        }
        if (t == deletes(i)) {
            Sys.boom(f, x, 0.8f, z);
            Sys.burst(f, x, 1.2f, z, half * 0.6f);
            boolean empty = true;
            for (Actor actor : stage.actors) {
                empty &= Math.abs(actor.pos.x - x) > half || Math.abs(actor.pos.z - z) > half;
            }
            if (empty) {
                stage.release(Sys.heaviest(stage));
                Sys.ding(f, x, 2, z);
            }
        }
    }

    @Override
    public Coach coach(int t, Actor me) {
        int i = t < 6 ? -1 : (t - 6) / period();
        if (i < 0 || i >= boxes || centre[i] == null || t > deletes(i) + 4) return Coach.NONE;
        float dx = me.pos.x - centre[i][0], dz = me.pos.z - centre[i][1];
        double a = order[i][3] * Math.PI / 2;
        float out = half + 2.2f;
        if (Math.max(Math.abs(dx), Math.abs(dz)) > half + 0.8f) return Coach.NONE;
        return Coach.run(centre[i][0] + sin(a) * out, centre[i][1] + cos(a) * out, "Out the open side!");
    }
}
