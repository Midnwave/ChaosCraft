package com.blockforge.chaoscraft.modes.corruption.attacks.reflex;

import com.blockforge.chaoscraft.api.rig.*;

/**
 * A loading wheel. While it turns, keep your feet moving. When it sticks red, stop dead. When it only
 * hitches yellow it means nothing, carry on.
 */
public class InputLag extends Quick {
    private static final int WARNING = 8;

    private int freezes, length;
    private int[] red, resume, hitch;
    private Bone stand, spinning, hitched, stuck, bar;

    @Override
    protected void build() {
        freezes = Math.round(stage.option("freezes"));
        int hold = Math.round(stage.option("freeze-ticks"));
        int hitches = Math.round(stage.option("hitches"));
        red = new int[freezes];
        resume = new int[freezes];
        int at = stage.warn();
        for (int i = 0; i < freezes; i++) {
            int run = Math.min(80, ticks(30 + stage.random.nextInt(20)));
            run = Math.max(24, run);
            red[i] = at + run;
            plan(at, run, new Hit.Idle(0, 0, 9));
            plan(red[i] + WARNING, hold, new Hit.Motion(0, 0, 9));
            resume[i] = red[i] + WARNING + hold;
            at = resume[i] + 6;
        }
        length = at + 14;
        hitch = new int[hitches];
        for (int h = 0; h < hitches; h++) {
            int i = stage.random.nextInt(freezes);
            int from = i == 0 ? stage.warn() : resume[i - 1] + 6;
            hitch[h] = from + Math.max(4, (red[i] - from) / 2 - 6 + stage.random.nextInt(9));
        }
        stand = make(box("polished_blackstone", 0, 0.3f, 0.3f, 2.2f, 0.6f, 1.2f),
                box("iron_block", 0, 1.2f, 0.4f, 0.4f, 1.8f, 0.4f),
                box("black_concrete", 0, 3.6f, 0.45f, 4.6f, 4.6f, 0.2f),
                box("gray_concrete", 0, 0.95f, 0.1f, 3.2f, 0.4f, 0.2f));
        spinning = wheel("white_concrete", "light_gray_concrete");
        hitched = wheel("yellow_concrete", "orange_concrete");
        stuck = wheel("redstone_block", "red_concrete");
        bar = make(box("lime_concrete", 1.5f, 0, 0, 3f, 0.26f, 0.12f));
        yard(Fence.circle(0, 0, 5));
    }

    private Bone wheel(String bright, String dim) {
        Bone wheel = bone();
        for (int i = 0; i < 10; i++) {
            float a = TAU * i / 10;
            float size = 0.3f + i * 0.04f;
            wheel.add(box(i > 5 ? bright : dim, sin(a) * 1.6f, cos(a) * 1.6f, 0, size, size, 0.25f).rotZ(-a));
        }
        return wheel;
    }

    @Override
    public int duration() {
        return length;
    }

    @Override
    protected void paint(int t, Frame f) {
        float rise = smooth(t / 14f);
        float y = -6 * (1 - rise);
        float wall = 6.5f;
        pose(f, stand).at(0, y, wall);
        boolean frozen = false, yellow = false;
        float turned = 0;
        float done = 0;
        for (int i = 0; i < freezes; i++) {
            if (t >= red[i] && t < resume[i]) frozen = true;
            if (t >= resume[i]) done = (i + 1f) / freezes;
        }
        for (int at : hitch) yellow |= t >= at && t < at + 8;
        // The wheel stands still while stuck or hitching
        for (int s = 0; s < t; s++) {
            boolean still = false;
            for (int i = 0; i < freezes; i++) still |= s >= red[i] && s < resume[i];
            for (int at : hitch) still |= s >= at && s < at + 8;
            if (!still) turned += 0.22f;
        }
        Bone show = frozen ? stuck : yellow ? hitched : spinning;
        for (Bone wheel : new Bone[]{spinning, hitched, stuck}) f.bone(wheel).hide();
        pose(f, show).at(0, 3.6f + y, wall).rotZ(-turned);
        pose(f, bar).at(-1.5f, 0.95f + y, wall - 0.1f).scale(Math.max(0.02f, done), 1, 1);
        for (int i = 0; i < freezes; i++) {
            if (t == red[i]) {
                f.sound("block.respawn_anchor.deplete", 0, 2, wall, 3f, 0.6f);
                f.sound("block.note_block.bell", 0, 2, wall, 3f, 0.5f);
                f.notice("LAG - DON'T MOVE", 0xFF3050);
            }
            if (t == resume[i]) {
                f.sound("block.beacon.activate", 0, 2, wall, 2f, 2f);
                f.notice("RUN", 0x40FF90);
            }
        }
        for (int at : hitch) {
            if (t == at) f.sound("block.sculk_sensor.clicking", 0, 3, wall, 2f, 1.5f);
        }
        if (frozen) {
            // A frozen frame: specks hanging exactly where they were
            if (t % 3 == 0) {
                for (int k = 0; k < 14; k++) {
                    float a = k * 2.4f, r = 2 + k % 5 * 0.7f;
                    f.dust(0xFF3050, sin(a) * r, 0.4f + k % 4 * 0.6f, cos(a) * r, 1, 0, 1f);
                }
            }
        } else if (t % 4 == 0) {
            f.particle("SCULK_SOUL", sin(t * 0.4f) * 3.5f, 0.15f, cos(t * 0.4f) * 3.5f, 3, 0.8f);
            if (t % 8 == 0) f.sound("block.note_block.hat", 0, 3, wall, 1f, 1.6f);
        }
    }

    @Override
    public int immunityTicks() {
        return 16;
    }
}
