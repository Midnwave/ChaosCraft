package com.blockforge.chaoscraft.modes.tutorial.attacks.reflex;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.List;

/**
 * You are under a giant seesaw. A heavy teddy drops onto one end and that half comes crashing down:
 * get across to the other side, then do it again, quicker each time.
 */
class SeesawSwap extends Drill {
    private static final float PIVOT = 2.25f, LONG = 5.2f;
    private static final double TILT = Math.asin((PIVOT - 0.15) / LONG);

    private Bone plank, frame, teddy;
    private int[] slams, sides;

    @Override
    protected void build() {
        int count = Math.round(stage.option("slams"));
        float gap = stage.option("gap-ticks");
        float speedUp = stage.option("speed-up");
        slams = new int[count];
        sides = new int[count];
        int at = stage.warn() + 26;
        for (int i = 0; i < count; i++) {
            slams[i] = at;
            sides[i] = stage.random.nextBoolean() ? 1 : -1;
            if (i > 1 && sides[i - 1] == sides[i] && sides[i - 2] == sides[i]) sides[i] = -sides[i];
            at += beat(gap * (1 - speedUp * (count > 1 ? i / (float) (count - 1) : 0)), 22);
        }
        plank = bone();
        plank.add(Kit.box("spruce_planks", 0, 0, 0, LONG * 2, 0.24f, 2.3f));
        for (int i = -4; i <= 4; i++) plank.add(Kit.box("yellow_concrete", i * 1.15f, 0.14f, 0, 0.18f, 0.05f, 2.3f));
        for (int side = -1; side <= 1; side += 2) {
            plank.add(Kit.box(side < 0 ? "red_concrete" : "blue_concrete", side * (LONG - 0.5f), 0.02f, 0, 1.0f, 0.3f, 2.4f));
            for (float z : new float[]{-0.7f, 0.7f}) {
                plank.add(Kit.box("iron_block", side * (LONG - 1.2f), 0.55f, z, 0.14f, 0.9f, 0.14f));
                plank.add(Kit.box("iron_block", side * (LONG - 1.2f), 1.0f, z, 0.14f, 0.14f, 0.55f));
            }
        }
        frame = bone();
        for (float z : new float[]{-1.65f, 1.65f}) {
            frame.add(Kit.beam("iron_block", -1.1f, 0, z, 0, PIVOT + 0.15f, z, 0.26f));
            frame.add(Kit.beam("iron_block", 1.1f, 0, z, 0, PIVOT + 0.15f, z, 0.26f));
        }
        frame.add(Kit.box("gray_concrete", 0, PIVOT - 0.08f, 0, 0.3f, 0.3f, 3.5f));
        teddy = bone();
        teddy.add(Kit.box("brown_wool", 0, 0.75f, 0, 1.3f, 1.2f, 1.0f));
        teddy.add(Kit.box("brown_wool", 0, 1.8f, 0, 1.0f, 0.9f, 0.9f));
        teddy.add(Kit.box("stripped_birch_wood", 0, 1.65f, -0.5f, 0.5f, 0.36f, 0.16f));
        teddy.add(Kit.box("black_concrete", 0, 1.76f, -0.6f, 0.18f, 0.12f, 0.06f));
        for (int side = -1; side <= 1; side += 2) {
            teddy.add(Kit.box("brown_wool", side * 0.42f, 2.35f, 0, 0.34f, 0.34f, 0.2f));
            teddy.add(Kit.box("black_concrete", side * 0.24f, 1.98f, -0.46f, 0.14f, 0.14f, 0.05f));
            teddy.add(Kit.box("brown_wool", side * 0.8f, 0.95f, -0.1f, 0.4f, 0.8f, 0.45f).rotZ(side * 0.4));
            teddy.add(Kit.box("brown_wool", side * 0.45f, 0.2f, -0.45f, 0.5f, 0.4f, 0.9f));
        }
        teddy.add(Kit.box("red_wool", 0, 1.28f, -0.52f, 0.62f, 0.2f, 0.1f));
        yard(Fence.box(0, 0, 3.8f, 1.1f));
    }

    @Override
    public int duration() {
        return slams[slams.length - 1] + 34;
    }

    /** Outlines only ever for the next slam. */
    @Override
    protected int lead() {
        return 22;
    }

    private Hit half(int side) {
        return new Hit.Rect(side * 2.2f, 0, 2.2f, 1.4f, 0, 0, 2.2f);
    }

    @Override
    protected List<Hit> danger(int t) {
        for (int i = 0; i < slams.length; i++) {
            if (t >= slams[i] && t < slams[i] + 3) return List.of(half(sides[i]));
        }
        return List.of();
    }

    @Override
    protected void show(int t, Frame f) {
        countIn(t, f);
        float y = -sunk(t);
        int i = 0;
        while (i < slams.length - 1 && t >= slams[i] + 8) i++;
        int slam = slams[i], side = sides[i];
        // Level, then hard down on the side the teddy lands on, and level again
        float down = t < slam ? smooth((t - slam + 9) / 9f) : 1 - smooth((t - slam - 4) / 8f);
        down *= down;
        double angle = -side * TILT * down;
        f.bone(plank).at(0, y + PIVOT, 0).rotZ(angle);
        f.bone(frame).at(0, y, 0);
        int drop = t - (slam - 24);
        if (drop >= 0 && t < slam + 12) {
            float x = side * (LONG - 1.0f);
            float rest = PIVOT + (float) (Math.sin(angle) * x);
            float fall = clamp01(drop / 15f);
            float high = rest + 9 * (1 - fall * fall);
            float bounce = t > slam ? smooth((t - slam - 2) / 8f) * 6 : 0;
            reveal(f, teddy).at(x * (float) Math.cos(angle), high + bounce, 0).rotZ(angle + bounce * 0.3);
        } else {
            hide(f, teddy);
        }
        if (t == stage.warn() - 30) f.notice("Get out from under the low end", 0xFFD040);
        if (t == slam - 24) f.sound("entity.cat.purreow", side * 4, 6, 0, 2f, 1.4f);
        if (t == slam - 9) f.sound("block.wooden_door.open", side * 4, 3, 0, 3f, 0.6f);
        if (t >= slam - 20 && t < slam) mark(f, t, half(side));
        if (t == slam) {
            f.sound("item.mace.smash_ground", side * 3, 0, 0, 2f, 1.1f);
            f.particle("CLOUD", side * 4, 0.3f, 0, 20, 0.8f);
            f.particle("DUST_PLUME", side * 2, 0.2f, 0, 16, 1f);
        }
        cheer(t, f);
    }

    @Override
    public int immunityTicks() {
        return 12;
    }
}
