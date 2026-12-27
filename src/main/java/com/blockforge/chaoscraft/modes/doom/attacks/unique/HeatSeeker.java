package com.blockforge.chaoscraft.modes.doom.attacks.unique;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.doom.attacks.display.DoomJob;

import static com.blockforge.chaoscraft.modes.doom.attacks.display.DoomParts.*;

/**
 * A doomsday rocket that homes on the heat of your brands. It cannot turn sharply: stand behind a
 * pillar of ice and it flies straight into it.
 */
class HeatSeeker extends DoomJob {
    private static final int ARM = 34;

    private Bone rocket, flame, silo;
    private Bone[] pillars, stumps;
    private float[][] pillar;
    private boolean[] gone;
    private int need, crashed, born, chosen;
    private float x, z, heading;
    private boolean flying;
    private float[] hide;

    @Override
    protected void make() {
        need = Math.round(stage.option("rockets"));
        pillar = new float[3][];
        gone = new boolean[3];
        pillars = new Bone[3];
        stumps = new Bone[3];
        float turn = stage.random.nextFloat() * TAU;
        for (int i = 0; i < 3; i++) {
            pillar[i] = around(i, 3, 5.2f, turn);
            pillars[i] = bone();
            pillars[i].add(block("blue_ice", 0, 1.2f, 0, 1.6f, 2.4f, 1.6f));
            pillars[i].add(block("packed_ice", 0, 2.9f, 0, 1.2f, 1.2f, 1.2f).rotY(0.6));
            pillars[i].add(block("ice", 0, 3.8f, 0, 0.7f, 0.9f, 0.7f).rotY(1.1));
            for (int s = 0; s < 3; s++) {
                double a = TAU * s / 3;
                pillars[i].add(block("packed_ice", sin(a) * 0.95f, 0.45f, cos(a) * 0.95f, 0.5f, 0.9f, 0.5f).rotY(a));
            }
            stumps[i] = bone();
            add(stumps[i], Shapes.disc("packed_ice", 1.1f, 0.3f, 0.15f, 3));
        }
        rocket = bone();
        rocket.add(block("iron_block", 0, 0, 0, 0.55f, 0.55f, 1.6f));
        rocket.add(block("red_concrete", 0, 0, 0.95f, 0.42f, 0.42f, 0.4f));
        rocket.add(block("shroomlight", 0, 0, 1.22f, 0.22f, 0.22f, 0.22f).glow(0xFF2200));
        rocket.add(block("black_concrete", 0, 0, 0.2f, 0.62f, 0.62f, 0.2f));
        rocket.add(block("red_concrete", 0, 0, -0.65f, 1.3f, 0.1f, 0.4f));
        rocket.add(block("red_concrete", 0, 0, -0.65f, 0.1f, 1.3f, 0.4f));
        flame = bone();
        flame.add(block("orange_stained_glass", 0, 0, -1.15f, 0.34f, 0.34f, 0.7f));
        flame.add(block("yellow_stained_glass", 0, 0, -1.6f, 0.18f, 0.18f, 0.4f));
        silo = bone();
        band(silo, "polished_blackstone", 1.1f, 10, 0.4f, 1.0f, 0.5f);
        silo.add(block("redstone_block", 0, 0.2f, 0, 1.2f, 0.4f, 1.2f));
        launch(0);
    }

    /** A new rocket, on the far side of the yard from the pillar it can be led into. */
    private void launch(int t) {
        born = t;
        flying = false;
        chosen = -1;
        for (int i = 0; i < 3; i++) {
            if (!gone[i] && (chosen < 0 || stage.target.distanceXZ(pillar[i][0], pillar[i][1])
                    < stage.target.distanceXZ(pillar[chosen][0], pillar[chosen][1]))) {
                chosen = i;
            }
        }
        double a = chosen < 0 ? stage.random.nextDouble() * TAU
                : angle(pillar[chosen][0], pillar[chosen][1]) + PI + stage.random.nextDouble() * 0.6 - 0.3;
        x = sin(a) * 9.3f;
        z = cos(a) * 9.3f;
        heading = angle(-x, -z);
        hide = null;
    }

    @Override
    protected float yardRadius() {
        return 10;
    }

    @Override
    protected int window() {
        return need * 190 + 100;
    }

    @Override
    protected String task() {
        return "Lead the rocket into the ice!";
    }

    private float pace() {
        return Brands.limit(stage.option("rocket-speed") * stage.speed(), 0.14f, 0.4f);
    }

    @Override
    protected void work(int t, Frame f) {
        if (crashed >= need || t < born) return;
        if (!flying) {
            heading = angle(stage.target.pos.x - x, stage.target.pos.z - z);
            if (t >= Math.max(born, stage.warn()) + Math.max(20, ticks(ARM))) {
                flying = true;
                f.sound("entity.firework_rocket.launch", x, 1, z, 4f, 0.5f);
            }
            return;
        }
        Actor hot = Brands.hottest(stage);
        float want = angle(hot.pos.x - x, hot.pos.z - z);
        float turn = Math.min(0.12f, stage.option("turn") * stage.speed());
        heading += Brands.limit(wrap(want - heading), -turn, turn);
        x += sin(heading) * pace();
        z += cos(heading) * pace();
        for (int i = 0; i < 3; i++) {
            if (gone[i] || Math.hypot(x - pillar[i][0], z - pillar[i][1]) > 1.45f) continue;
            gone[i] = true;
            crashed++;
            boom(f, pillar[i][0], pillar[i][1]);
            f.sound("block.glass.break", pillar[i][0], 2, pillar[i][1], 4f, 0.5f);
            f.particle("SNOWFLAKE", pillar[i][0], 2, pillar[i][1], 80, 1.5f);
            for (Actor actor : stage.actors) stage.release(actor);
            launch(t + 24);
            return;
        }
        for (Actor actor : stage.actors) {
            if (actor.distanceXZ(x, z) <= 0.75f && actor.air < 1.6f) {
                Brands.burn(f, actor);
                boom(f, x, z);
                launch(t + 34);
                return;
            }
        }
        // Burnt out after a long chase
        if (t - born > 240) {
            boom(f, x, z);
            launch(t + 24);
        }
    }

    private void boom(Frame f, float atX, float atZ) {
        f.sound("entity.generic.explode", atX, 1, atZ, 4f, 0.8f);
        f.particle("EXPLOSION", atX, 1.2f, atZ, 8, 0.9f);
        f.particle("LAVA", atX, 0.6f, atZ, 20, 1f);
    }

    @Override
    protected boolean done() {
        return crashed >= need;
    }

    @Override
    protected void draw(int t, Frame f) {
        float rise = smooth(t / 20f);
        f.bone(silo).at(0, -1.4f * (1 - rise), 9.3f);
        for (int i = 0; i < 3; i++) {
            Frame.State whole = f.bone(pillars[i]).at(pillar[i][0], -4.5f * (1 - rise), pillar[i][1]);
            Frame.State stump = f.bone(stumps[i]).at(pillar[i][0], 0, pillar[i][1]);
            if (gone[i]) whole.hide();
            else {
                stump.hide();
                if (t % 7 == 0) f.particle("SNOWFLAKE", pillar[i][0], 2.5f, pillar[i][1], 3, 0.8f);
            }
        }
        boolean out = !succeeded() && t >= born && t < deadline();
        float bob = flying ? sin(t * 0.7) * 0.08f : sin(t * 0.2) * 0.15f;
        Frame.State body = f.bone(rocket).at(x, 1.1f + bob, z).rotY(heading);
        Frame.State tail = f.bone(flame).at(x, 1.1f + bob, z).rotY(heading).scale(1, 1, 0.8f + sin(t * 2.3) * 0.3f);
        if (!out) body.hide();
        if (!out || !flying) tail.hide();
        if (out && flying) {
            f.particle("FLAME", x - sin(heading) * 1.4f, 1.1f, z - cos(heading) * 1.4f, 4, 0.1f);
            if (t % 2 == 0) f.particle("LARGE_SMOKE", x - sin(heading) * 2, 1.1f, z - cos(heading) * 2, 2, 0.15f);
            if (t % 3 == 0) halo(f, Brands.HOT, x, z, 0.8f, 0.15f, 8);
            if (t % 7 == 0) f.sound("block.note_block.pling", x, 1, z, 3f, 1.9f);
        } else if (out && t % 4 == 0) {
            for (int d = 1; d <= 6; d++) f.dust(0xFF2200, x + sin(heading) * d, 1.1f, z + cos(heading) * d, 1, 0, 0.8f);
        }
    }

    @Override
    protected Coach job(int t, Actor me) {
        int best = -1;
        if (chosen >= 0 && !gone[chosen]) best = chosen;
        for (int i = 0; i < 3 && best < 0; i++) if (!gone[i]) best = i;
        if (best < 0) return Coach.NONE;
        float[] p = pillar[best];
        float far = (float) Math.hypot(p[0] - x, p[1] - z);
        // Close in, the line is settled: moving now would only bend it round the pillar
        if (hide == null || !flying || far > 5.5f) {
            float away = Math.max(0.1f, far);
            hide = within(p[0] + (p[0] - x) / away * 2.3f, p[1] + (p[1] - z) / away * 2.3f, 0, 0, 9.6f);
        }
        return Coach.run(hide[0], hide[1], "Behind the ice from it");
    }
}
