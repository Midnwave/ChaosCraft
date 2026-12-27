package com.blockforge.chaoscraft.modes.corruption.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;

/**
 * A tall broken mirror stands in front of you. Pistons hang over the floor of the reflection, and only
 * render on your side as they land: find the gap over there and stand in its twin over here. When the
 * mirror cracks red it swaps left and right as well.
 */
public class MirrorImage extends DodgeScript {
    private static final float MIRROR = 4.5f;

    private final Bone[] shown = new Bone[9];
    private final Bone[] real = new Bone[9];
    private Bone frame, glass, crack, border;
    private float halfX, near, far;
    private int rounds, period;
    private int[] safe;
    private boolean[] flipped;

    @Override
    protected void build() {
        rounds = Math.round(stage.option("rounds"));
        float grow = Math.max(0.85f, Math.min(1.15f, stage.size()));
        halfX = 5.5f * grow;
        near = -5.5f;
        far = 4;
        period = Math.max(36, Math.round((stage.warn() + 18) / Math.max(1, stage.speed())));
        period = Math.max(period, stage.warn() + 8);
        int flips = Math.round(stage.option("flips"));
        safe = new int[rounds];
        flipped = new boolean[rounds];
        int col = column(stage.target.pos.x), row = row(stage.target.pos.z);
        for (int i = 0; i < rounds; i++) {
            // Always a neighbour of the last one, so there is time to get there
            int c, r;
            do {
                c = Math.max(0, Math.min(2, col + stage.random.nextInt(3) - 1));
                r = Math.max(0, Math.min(2, row + stage.random.nextInt(3) - 1));
            } while (c == col && r == row);
            col = c;
            row = r;
            safe[i] = r * 3 + c;
        }
        for (int i = 0; i < flips && i < rounds - 1; i++) flipped[1 + stage.random.nextInt(rounds - 1)] = true;
        float wx = halfX * 2 / 3, wz = (far - near) / 3;
        for (int i = 0; i < 9; i++) {
            shown[i] = piston(wx - 0.3f, wz - 0.3f, "purple_stained_glass");
            real[i] = piston(wx - 0.15f, wz - 0.15f, "crying_obsidian");
        }
        frame = bone();
        for (int side = -1; side <= 1; side += 2) {
            frame.add(Glitch.box("purpur_pillar", side * (halfX + 0.5f), 3, MIRROR, 0.6f, 6, 0.6f));
            frame.add(Glitch.box("amethyst_block", side * (halfX + 0.5f), 6.3f, MIRROR, 0.9f, 0.9f, 0.9f)
                    .rotY(0.78));
        }
        frame.add(Glitch.box("purpur_block", 0, 6, MIRROR, halfX * 2 + 1, 0.4f, 0.5f));
        frame.add(Glitch.box("purpur_block", 0, 0.12f, MIRROR, halfX * 2 + 1, 0.24f, 0.5f));
        glass = bone();
        for (int i = 0; i < 6; i++) {
            float x = -halfX + (i + 0.5f) * halfX / 3;
            glass.add(Glitch.box("glass", x, 4.5f + (i % 2) * 0.3f, MIRROR, halfX / 3 - 0.15f, 2.2f, 0.06f));
        }
        crack = bone();
        for (int i = 0; i < 8; i++) {
            crack.add(Glitch.box("red_stained_glass", (i - 3.5f) * halfX / 4, 4 + (i % 3) * 0.6f, MIRROR - 0.05f,
                    halfX / 3.4f, 0.2f, 0.08f).rotZ(i % 2 == 0 ? 0.8 : -0.8));
        }
        border = bone();
        Glitch.border(border, fence(0));
        boundary(border);
    }

    private Bone piston(float sx, float sz, String face) {
        Bone b = bone();
        b.add(Glitch.box(face, 0, 0.3f, 0, sx, 0.6f, sz));
        b.add(Glitch.box("obsidian", 0, 0.75f, 0, sx * 0.7f, 0.35f, sz * 0.7f));
        b.add(Glitch.box("purpur_pillar", 0, 1.9f, 0, 0.5f, 2, 0.5f));
        return b;
    }

    @Override
    public Fence fence(int t) {
        return Fence.box(0, (near + far) / 2, 5.5f * Math.max(0.85f, Math.min(1.15f, stage.size())), 4.75f);
    }

    private int column(float x) {
        return Math.max(0, Math.min(2, (int) ((x + halfX) / (halfX * 2 / 3))));
    }

    private int row(float z) {
        return Math.max(0, Math.min(2, (int) ((z - near) / ((far - near) / 3))));
    }

    private float cellX(int cell) {
        return -halfX + (cell % 3 + 0.5f) * halfX * 2 / 3;
    }

    private float cellZ(int cell) {
        return near + (cell / 3 + 0.5f) * (far - near) / 3;
    }

    private int strike(int round) {
        return 8 + stage.warn() + round * period;
    }

    @Override
    public int duration() {
        return strike(rounds - 1) + 20;
    }

    @Override
    protected void frame(int t, Frame f) {
        int round = 0;
        while (round < rounds - 1 && t > strike(round) + 6) round++;
        int at = strike(round);
        boolean flip = flipped[round];
        float in = smooth(t / 12f);
        Glitch.pose(f, frame).at(0, -6.6f * (1 - in), 0);
        Glitch.pose(f, glass).at(0, -7 * (1 - in), 0);
        Glitch.pose(f, border).at(0, -1.6f * (1 - in), (near + far) / 2);
        if (flip && t < at) Glitch.pose(f, crack).at(0, 0, 0);
        else f.bone(crack).hide();

        int appears = at - stage.warn();
        for (int cell = 0; cell < 9; cell++) {
            boolean used = cell != safe[round];
            float x = cellX(cell), z = cellZ(cell);
            // In the reflection front and back swap; a cracked mirror swaps left and right too
            float mx = flip ? -x : x, mz = 2 * MIRROR - z;
            if (used && t >= appears && t < at + 4) {
                float drop = smooth((t - (at - 6f)) / 6f);
                float hover = 3.2f + 0.12f * sin(t * 0.25 + cell);
                Glitch.pose(f, shown[cell]).at(mx, lerp(hover, 0.05f, drop), mz);
                if (t % 4 == 0 && t < at) f.warn(new Hit.Rect(mx, mz, halfX / 3, (far - near) / 6, 0, 0, 2),
                        flip ? Glitch.RED : Glitch.CYAN);
            } else {
                f.bone(shown[cell]).hide();
            }
            if (used && t >= at - 3 && t < at + 6) {
                float drop = smooth((t - (at - 3f)) / 3f);
                Glitch.pose(f, real[cell]).at(x, lerp(3.5f, 0, drop), z);
                if (t >= at && t < at + 3) {
                    f.hit(new Hit.Rect(x, z, halfX / 3, (far - near) / 6, 0, 0, 2.5f));
                }
                if (t == at) f.particle("EXPLOSION", x, 0.4f, z, 1, 0.5f);
            } else {
                f.bone(real[cell]).hide();
            }
        }
        if (t == appears) {
            f.sound(flip ? "entity.illusioner.prepare_mirror" : "block.amethyst_block.resonate", 0, 3, MIRROR, 3f, 0.7f);
            if (flip) f.notice("THE MIRROR IS CRACKED", Glitch.RED);
        }
        if (t == at) {
            f.sound("block.anvil.land", 0, 1, 0, 2f, 0.6f);
            f.sound("block.glass.break", 0, 2, MIRROR, 2f, 0.7f);
        }
    }

    @Override
    public Coach coach(int t, Actor me) {
        int round = 0;
        while (round < rounds - 1 && t > strike(round) + 2) round++;
        return Coach.run(cellX(safe[round]), cellZ(safe[round]), "Stand where the reflection has no piston");
    }
}
