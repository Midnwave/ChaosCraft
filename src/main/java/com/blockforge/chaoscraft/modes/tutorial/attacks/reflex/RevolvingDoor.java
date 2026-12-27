package com.blockforge.chaoscraft.modes.tutorial.attacks.reflex;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.tutorial.attacks.display.Toy;

import java.util.ArrayList;
import java.util.List;

/**
 * You are stuck in the school's revolving door and someone outside keeps pushing. Walk round between
 * two of its glass wings, and turn back the moment it does.
 */
class RevolvingDoor extends Drill {
    private static final float HZ = 2.2f, LANE = 2.2f;
    private static final int PAUSE = 18;

    private Bone column;
    private Bone[] wings;
    private float[] angle;
    private int spin;

    @Override
    protected void build() {
        spin = Math.round(stage.option("spin-ticks"));
        int count = Math.round(stage.option("wings"));
        float turn = Math.max(0.03f, Math.min(0.075f, stage.option("turn") * stage.speed()));
        int reverses = Math.round(stage.option("reverses"));
        angle = new float[stage.warn() + spin + 30];
        // It waits with the player in the middle of a quarter
        float a = (float) (Math.PI + Math.PI / count);
        int dir = stage.random.nextBoolean() ? 1 : -1, pause = 0, every = spin / (reverses + 1);
        for (int t = 0; t < angle.length; t++) {
            angle[t] = a;
            int u = t - stage.warn();
            if (u < 0) continue;
            if (reverses > 0 && u > 0 && u % every == 0 && u / every <= reverses) {
                dir = -dir;
                pause = PAUSE;
            }
            if (pause > 0) pause--;
            else a += dir * turn * (0.5f + 0.5f * clamp01(u / 40f));
        }
        column = bone();
        Toy.disc(column, "red_concrete", 0, 0.02f, 0, 0.7f, 0.05f);
        column.add(Kit.box("gold_block", 0, 1.5f, 0, 0.5f, 3.0f, 0.5f));
        column.add(Kit.box("gold_block", 0, 3.1f, 0, 0.8f, 0.2f, 0.8f));
        Toy.ring(column, "stripped_dark_oak_wood", 0, 3.05f, 0, 3.8f, 30, 0.3f, 0.34f);
        wings = new Bone[count];
        for (int k = 0; k < count; k++) {
            Bone wing = bone();
            wing.add(Kit.box("light_blue_stained_glass", 0, 1.45f, 2.05f, 0.1f, 2.2f, 3.0f));
            wing.add(Kit.box("stripped_oak_log[axis=z]", 0, 0.22f, 2.0f, 0.2f, 0.28f, 3.4f));
            wing.add(Kit.box("stripped_oak_log[axis=z]", 0, 2.66f, 2.0f, 0.2f, 0.24f, 3.4f));
            wing.add(Kit.box("stripped_oak_log", 0, 1.45f, 3.62f, 0.2f, 2.5f, 0.2f));
            wing.add(Kit.box("gold_block", 0, 1.1f, 2.0f, 0.22f, 0.1f, 2.6f));
            wings[k] = wing;
        }
        yard(Fence.ring(0, HZ, 0.9f, 3.5f));
    }

    @Override
    public int duration() {
        return stage.warn() + spin + 24;
    }

    private double wing(int k, int t) {
        return angle[Math.min(t, angle.length - 1)] + Math.PI * 2 * k / wings.length;
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        if (t >= stage.warn() + spin) return hits;
        for (int k = 0; k < wings.length; k++) {
            double a = wing(k, t);
            hits.add(new Hit.Lane(sin(a) * 0.6f, HZ + cos(a) * 0.6f, sin(a) * 3.7f, HZ + cos(a) * 3.7f, 0.25f, 0, 2.8f));
        }
        return hits;
    }

    @Override
    protected void show(int t, Frame f) {
        countIn(t, f);
        float y = -sunk(t);
        f.bone(column).at(0, y, HZ);
        for (int k = 0; k < wings.length; k++) f.bone(wings[k]).at(0, y, HZ).rotY(wing(k, t));
        int i = Math.min(t, angle.length - 1);
        if (t > stage.warn() + 2 && t < stage.warn() + spin) {
            if (angle[i] == angle[i - 1] && angle[i - 1] != angle[i - 2]) {
                f.sound("block.bell.use", 0, 3, HZ, 3f, 1.3f);
                f.notice("Other way!", 0xFF8030);
            }
            if (t % 12 == 0 && angle[i] != angle[i - 1]) f.sound("block.wooden_door.open", 0, 1, HZ, 0.6f, 1.6f);
        }
        if (t == stage.warn() - 30) f.notice("Walk with the door", 0xFFD040);
        cheer(t, f);
    }

    @Override
    public Coach coach(int t, Actor me) {
        double mine = Math.atan2(me.pos.x, me.pos.z - HZ);
        double quarter = Math.PI * 2 / wings.length;
        // Stay in the middle of the space between the two wings either side of you
        int space = (int) (Kit.wrapTurn(mine - wing(0, t)) / quarter);
        double next = wing(0, t + 5) + (space + 0.5) * quarter;
        return Coach.go(sin(next) * LANE, HZ + cos(next) * LANE, "Walk round with the door");
    }
}
