package com.blockforge.chaoscraft.modes.devilsdream.attacks.unique;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

import static com.blockforge.chaoscraft.modes.devilsdream.attacks.display.Toys.*;

/**
 * The dream pins a flag where you stand, drives you off it, then forgets everywhere else exists. Get
 * back where you were. At the very end it asks for the first place of all.
 */
final class GoBack extends Omen {
    private static final float YARD = 9;
    private static final float PUSH = 2.2f;

    private final List<float[]> flags = new ArrayList<>();
    private Bone[] poles;
    private Bone halo;
    private int rounds, away, round, first, taken, last, burn = -100;
    private float safe;
    private float[] goal;
    private boolean done;

    @Override
    protected void build() {
        rounds = Math.min(6, count("rounds") + (fear().worst() >= 3 ? 1 : 0));
        away = timed(stage.option("away-ticks"), 44);
        safe = stage.option("safe");
        first = Math.max(10, stage.warn() - 14);
        round = lead() + away + 20;
        last = first + rounds * round + 6;
        hold(Fence.circle(0, 0, YARD));

        poles = bones(6);
        String[] colours = {"red_wool", "yellow_wool", "lime_wool", "light_blue_wool", "purple_wool", "orange_wool"};
        for (int i = 0; i < poles.length; i++) {
            box(poles[i], "stripped_birch_log", 0, 1.6f, 0, 0.18f, 3.2f, 0.18f);
            box(poles[i], colours[i], 0.55f, 2.8f, 0, 0.95f, 0.65f, 0.1f);
            for (int n = 0; n <= i; n++) box(poles[i], "gold_block", 0, 3.32f + n * 0.24f, 0, 0.3f, 0.16f, 0.3f);
        }
        halo = bone();
        ring(halo, "sea_lantern", 1, 16, 0.14f, 0.1f, 0.08f);
    }

    @Override
    public int duration() {
        return last + 84 + 24;
    }

    @Override
    protected void step(int t, Frame f) {
        if (taken < rounds && t == first + taken * round) {
            Actor mark = stage.target;
            float[] here = within(mark.pos.x, mark.pos.z, YARD - 2);
            flags.add(here);
            goal = here;
            int pushed = t + lead();
            burn = pushed + away;
            threats.add(new Hit.Circle(here[0], here[1], PUSH, 0, 2.6f), pushed, 5);
            threats.add(Hit.outside(here[0], here[1], safe, -1, 6), burn, 4);
            int shiver = pushed + away / 2 - 4;
            Waves.send(threats, 0, 0, shiver, YARD + 0.5f);
            f.notice("Remember this spot", 0xFFD84A);
            f.sound("block.note_block.bell", here[0], 2, here[1], 3f, 0.8f + taken * 0.15f);
            taken++;
        }
        if (t == last) {
            goal = flags.getFirst();
            burn = t + 72;
            threats.add(Hit.outside(goal[0], goal[1], safe, -1, 6), burn, 4);
            f.notice("Now back to the FIRST one", 0xFF8040);
            f.sound("block.bell.use", 0, 2, 0, 4f, 0.6f);
        }
        if (t == burn) {
            f.sound("item.firecharge.use", goal[0], 1, goal[1], 4f, 0.5f);
            f.particle("LAVA", 0, 0.5f, 0, 60, YARD * 0.6f);
            done = t > last;
        }
        if (t == last + 84) fear().sootheAll();
        scene(t, f);
    }

    private void scene(int t, Frame f) {
        for (int i = 0; i < poles.length; i++) {
            Frame.State pole = put(f, poles[i], 0, 0, 0);
            if (i >= flags.size()) {
                pole.hide();
                continue;
            }
            float up = smooth((t - first - i * round) / 8f);
            pole.at(flags.get(i)[0], -3.6f * (1 - up), flags.get(i)[1]);
        }
        boolean calling = goal != null && !done && t > burn - away + 8;
        Frame.State ring = put(f, halo, goal == null ? 0 : goal[0], 0, goal == null ? 0 : goal[1])
                .scale(safe + (t % 16) * 0.02f, 1, safe + (t % 16) * 0.02f);
        if (!calling || t > last) ring.hide();
        if (goal != null && !done && t >= burn - 40 && t < burn && t % 5 == 0) {
            for (int i = 0; i < 40; i++) {
                float a = TAU * i / 40;
                float r = lerp(YARD, safe + 0.4f, 1 - (burn - t) / 40f);
                f.dust(0xFF5030, goal[0] + sin(a) * r, 0.3f, goal[1] + cos(a) * r, 1, 0, 1.6f);
            }
        }
        Waves.draw(f, threats.at(t), 0xC0A0FF);
    }

    @Override
    protected Coach wish(int t, Actor me) {
        if (goal == null || done) return Coach.NONE;
        return Coach.run(goal[0], goal[1], "Get back to the flag");
    }
}
