package com.blockforge.chaoscraft.modes.chain.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;

/**
 * A great hourglass hangs over a chained-off yard. Sand pours where the floor is marked; then the glass
 * turns over and time stops: anyone who so much as shuffles while it is stopped is struck.
 */
public class HourglassDome extends DodgeScript {
    private static final int CYCLES = 4;
    private static final int SPOTS = 5;
    private static final int POUR = 8;
    private static final int REST = 6;
    private static final int TURN = 24;
    private static final int FROZEN = 20;

    private final Bone[] marks = new Bone[SPOTS];
    private final Bone[] sands = new Bone[SPOTS];
    private Bone glass;
    private final float[][] spots = new float[SPOTS][2];
    private final float[] goal = new float[2];
    private int picked = -1;

    @Override
    protected void build() {
        float wide = 1.6f * stage.size();
        for (int i = 0; i < SPOTS; i++) {
            marks[i] = bone();
            for (Part part : Shapes.disc("yellow_stained_glass", wide, 0.08f, 0.14f, 4)) marks[i].add(part.ghost());
            sands[i] = bone();
            sands[i].add(Part.box("sand", 0, 4, 0, wide, 8, wide).ghost());
            sands[i].add(Part.box("smooth_sandstone", 0, 4, 0, wide * 0.8f, 8, wide * 0.8f).rotY(Math.PI / 4).ghost());
        }

        glass = bone();
        for (int end = -1; end <= 1; end += 2) {
            glass.add(Part.box("dark_oak_log[axis=x]", 0, end * 3.2f, 0, 4.6f, 0.5f, 0.5f).ghost());
            glass.add(Part.box("dark_oak_log[axis=z]", 0, end * 3.2f, 0, 0.5f, 0.5f, 4.6f).ghost());
            glass.add(Part.box("gold_block", 0, end * 3.55f, 0, 1.2f, 0.3f, 1.2f).glow(0xFFD24A).ghost());
            for (int ring = 1; ring <= 3; ring++) {
                for (Part part : Shapes.ring("glass", 0.35f + 0.5f * ring, 10, 0.12f, 0.7f, end * ring * 0.9f)) {
                    glass.add(part.ghost());
                }
            }
        }
        for (int side = 0; side < 4; side++) {
            double a = Math.PI / 4 + Math.PI / 2 * side;
            glass.add(Part.box("dark_oak_log", sin(a) * 2.2f, 0, cos(a) * 2.2f, 0.3f, 6.4f, 0.3f).ghost());
        }
        glass.add(Part.box("sand", 0, -2.3f, 0, 2.4f, 1.0f, 2.4f).rotY(Math.PI / 4).ghost());
        rail(fence(0));
    }

    @Override
    public Fence fence(int t) {
        return Fence.circle(0, 0, 9);
    }

    private int pourAt(int cycle) {
        return cycle == 0 ? stage.warn() : Math.max(24, Math.round(stage.warn() * 0.85f));
    }

    private int lengthOf(int cycle) {
        return pourAt(cycle) + POUR + REST + TURN + FROZEN;
    }

    private int startOf(int cycle) {
        int at = 0;
        for (int i = 0; i < cycle; i++) at += lengthOf(i);
        return at;
    }

    private int cycleAt(int t) {
        int cycle = 0;
        while (cycle + 1 < CYCLES && t >= startOf(cycle + 1)) cycle++;
        return cycle;
    }

    @Override
    public int duration() {
        return startOf(CYCLES) + 6;
    }

    /** One spot under the target, the rest scattered about the yard. */
    private void pick(Actor at) {
        spots[0][0] = at.pos.x;
        spots[0][1] = at.pos.z;
        for (int i = 1; i < SPOTS; i++) {
            for (int tries = 0; tries < 40; tries++) {
                double a = stage.random.nextDouble() * Math.PI * 2;
                float r = 2 + stage.random.nextFloat() * 5.5f;
                spots[i][0] = sin(a) * r;
                spots[i][1] = cos(a) * r;
                boolean apart = true;
                for (int j = 0; j < i; j++) {
                    apart &= Math.hypot(spots[i][0] - spots[j][0], spots[i][1] - spots[j][1]) > (j == 0 ? 5 : 4);
                }
                if (apart) break;
            }
        }
        float clear = 1.6f * stage.size() + 0.7f;
        float[] spot = nearest(at, (x, z) -> {
            if (Math.hypot(x, z) > 8.5f) return false;
            for (float[] s : spots) if (Math.hypot(x - s[0], z - s[1]) < clear) return false;
            return true;
        }, 12);
        goal[0] = spot == null ? 0 : spot[0];
        goal[1] = spot == null ? 0 : spot[1];
    }

    @Override
    protected void frame(int t, Frame f) {
        int cycle = cycleAt(t);
        boolean done = t >= startOf(CYCLES);
        int tick = t - startOf(cycle);
        if (!done && picked < cycle) {
            pick(stage.target);
            picked = cycle;
        }
        int pour = pourAt(cycle);
        int turnAt = pour + POUR + REST;
        boolean pouring = !done && tick >= pour && tick < pour + POUR;
        boolean frozen = !done && tick >= turnAt + TURN;
        float wide = 1.6f * stage.size();

        for (int i = 0; i < SPOTS; i++) {
            float x = spots[i][0];
            float z = spots[i][1];
            Frame.State mark = f.bone(marks[i]).at(x, 0, z);
            if (done || tick >= pour + POUR || tick > pour - 8 && tick < pour && tick % 4 < 2) mark.hide();
            Frame.State sand = f.bone(sands[i]).at(x, 0, z);
            float grown = smooth((tick - pour + 1) / 3f) * (1 - smooth((tick - pour - 4) / 4f));
            if (!pouring) sand.hide();
            else sand.scale(1, Math.max(0.05f, grown), 1);
            if (!done && tick == pour) {
                f.hit(new Hit.Circle(x, z, wide, 0, 3));
                f.particle("CLOUD", x, 0.3f, z, 16, wide * 0.6f);
            }
        }

        // It turns right over before time stops
        double flipped = Math.PI * (cycle + smooth((tick - turnAt) / (float) TURN));
        float rise = smooth(t / (stage.warn() * 0.7f));
        f.bone(glass).at(0, 9 + 8 * (1 - rise), 0).rotZ(done ? Math.PI * CYCLES : flipped).rotY(t * 0.02);

        if (frozen) {
            f.hit(new Hit.Motion(0, 0, 12));
            if (tick % 3 == 0) {
                for (int i = 0; i < 12; i++) {
                    double a = stage.random.nextDouble() * Math.PI * 2;
                    float r = (float) Math.sqrt(stage.random.nextDouble()) * 9;
                    f.dust(0x9FD4FF, sin(a) * r, 0.4f, cos(a) * r, 1, 0.2f, 1.4f);
                }
            }
        }
        if (done) return;
        if (tick == 0) f.sound("block.sand.place", 0, 6, 0, 3f, 0.5f);
        if (tick == pour) f.sound("block.sand.break", 0, 2, 0, 3f, 0.5f);
        if (tick == turnAt) {
            f.sound("block.bell.use", 0, 8, 0, 3f, 0.6f);
            f.notice("The glass turns... get ready to FREEZE", 0xFFD24A);
        }
        if (tick > turnAt && tick < turnAt + TURN && (tick - turnAt) % 8 == 0) {
            f.sound("block.note_block.hat", 0, 4, 0, 3f, 0.8f);
        }
        if (tick == turnAt + TURN) {
            f.sound("block.beacon.deactivate", 0, 6, 0, 3f, 1.6f);
            f.notice("FREEZE! Do not move", 0x9FD4FF);
        }
    }

    @Override
    public Coach coach(int t, Actor me) {
        int cycle = cycleAt(t);
        if (picked < cycle || t >= startOf(CYCLES)) return Coach.NONE;
        int tick = t - startOf(cycle);
        int pour = pourAt(cycle);
        // Once the sand has landed, stand perfectly still: the glass is about to turn
        if (tick > pour) return Coach.NONE;
        return Coach.run(goal[0], goal[1], "Step clear of the marks");
    }
}
