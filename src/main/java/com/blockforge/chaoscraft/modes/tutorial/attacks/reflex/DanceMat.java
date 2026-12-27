package com.blockforge.chaoscraft.modes.tutorial.attacks.reflex;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.tutorial.attacks.display.Toy;

import java.util.ArrayList;
import java.util.List;

/**
 * A giant dance mat in two colours. The flashing colour zaps on the beat: step one square across,
 * and watch for the times the same colour flashes twice and you must stay put.
 */
class DanceMat extends Drill {
    private Bone floor, ball;
    private final Bone[] lit = new Bone[2];
    private int[] beats, colours;

    @Override
    protected void build() {
        int count = Math.round(stage.option("beats"));
        float gap = stage.option("gap-ticks");
        float speedUp = stage.option("speed-up");
        float stays = stage.option("stays");
        beats = new int[count];
        colours = new int[count];
        int at = stage.warn() + 24;
        boolean stayed = true;
        for (int i = 0; i < count; i++) {
            beats[i] = at;
            if (i > 0) {
                stayed = !stayed && stage.random.nextFloat() < stays;
                colours[i] = stayed ? colours[i - 1] : 1 - colours[i - 1];
            }
            at += beat(gap * (1 - speedUp * (count > 1 ? i / (float) (count - 1) : 0)), 24);
        }
        floor = bone();
        lit[0] = bone();
        lit[1] = bone();
        for (int x = -2; x <= 2; x++) {
            for (int z = -2; z <= 2; z++) {
                int colour = (x + z) & 1;
                floor.add(Kit.box(colour == 0 ? "pink_concrete" : "light_blue_concrete", x * 2, 0.03f, z * 2, 1.9f,
                        0.05f, 1.9f));
                lit[colour].add(Kit.box(colour == 0 ? "red_concrete" : "blue_concrete", x * 2, 0.09f, z * 2, 1.7f,
                        0.05f, 1.7f));
                lit[colour].add(Kit.box("sea_lantern", x * 2, 0.13f, z * 2, 0.5f, 0.04f, 0.5f));
            }
        }
        ball = bone();
        Toy.ball(ball, "light_gray_stained_glass", 0, 0, 0, 0.8f);
        Toy.ball(ball, "iron_block", 0, 0, 0, 0.55f);
        ball.add(Kit.box("iron_block", 0, 1.6f, 0, 0.08f, 2.2f, 0.08f));
        yard(Fence.box(0, 0, 5, 5));
    }

    @Override
    public int duration() {
        return beats[beats.length - 1] + 28;
    }

    /** Outlines only for the next beat, and the dodge looks no further. */
    @Override
    protected int lead() {
        return 22;
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        for (int i = 0; i < beats.length; i++) {
            if (t < beats[i] || t >= beats[i] + 3) continue;
            for (int x = -2; x <= 2; x++) {
                for (int z = -2; z <= 2; z++) {
                    if (((x + z) & 1) == colours[i]) hits.add(new Hit.Rect(x * 2, z * 2, 1, 1, 0, 0, 2.2f));
                }
            }
        }
        return hits;
    }

    @Override
    protected void show(int t, Frame f) {
        countIn(t, f);
        float y = -sunk(t);
        f.bone(floor).at(0, y, 0);
        f.bone(ball).at(0, y + 6, 0).rotY(t * 0.08);
        hide(f, lit[0], lit[1]);
        int i = 0;
        while (i < beats.length - 1 && t >= beats[i] + 4) i++;
        int left = beats[i] - t;
        // Blinks faster as the beat gets close
        if (left <= 18 && left > -4 && (left <= 6 || (left / 3) % 2 == 0)) reveal(f, lit[colours[i]]).at(0, y, 0);
        int rgb = colours[i] == 0 ? 0xFF4060 : 0x4060FF;
        if (left == 18) f.sound("block.note_block.bit", 0, 2, 0, 2f, colours[i] == 0 ? 0.8f : 1.4f);
        if (left == 0) {
            f.sound("block.note_block.basedrum", 0, 0, 0, 3f, 1f);
            f.sound("block.note_block.guitar", 0, 2, 0, 3f, colours[i] == 0 ? 0.9f : 1.2f);
            for (int x = -2; x <= 2; x++) {
                for (int z = -2; z <= 2; z++) {
                    if (((x + z) & 1) == colours[i]) f.dust(rgb, x * 2, 0.8f, z * 2, 6, 0.5f, 1.8f);
                }
            }
        }
        if (t > stage.warn() && t % 8 == 0 && t < beats[beats.length - 1]) {
            f.sound("block.note_block.hat", 0, 2, 0, 1.2f, 1.2f);
            double a = t * 0.11;
            f.particle("NOTE", sin(a) * 4, 3, cos(a) * 4, 1, 0.3f);
        }
        if (t == stage.warn() - 30) f.notice("Step off the flashing colour", 0xFFD040);
        cheer(t, f);
    }

    @Override
    public int immunityTicks() {
        return 14;
    }
}
