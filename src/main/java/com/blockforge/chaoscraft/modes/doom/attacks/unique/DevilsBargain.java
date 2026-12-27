package com.blockforge.chaoscraft.modes.doom.attacks.unique;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.doom.attacks.display.DoomJob;

import java.util.ArrayList;
import java.util.List;

import static com.blockforge.chaoscraft.modes.doom.attacks.display.DoomParts.*;

/**
 * A devil at a stall offers two contracts. The gold one is signed quickly and costs a brand; the blue
 * one takes far longer and washes one off. His coins roll and his wax seals drop while you decide.
 */
class DevilsBargain extends DoomJob {
    private static final float Z = 7.5f;
    private static final float SIGN = 3.5f;

    private final Brands.Debt debt = new Brands.Debt();
    private final List<float[]> seals = new ArrayList<>();
    private Bone stall, devil, arm, seal;
    private Bone[] circles;
    private Tasks.Charge gold, blue;
    private int rounds, signed, goldTicks;
    private float side;

    @Override
    protected void make() {
        rounds = Math.round(stage.option("contracts"));
        goldTicks = Math.round(stage.option("gold-ticks"));
        side = stage.random.nextBoolean() ? 1 : -1;
        stall = bone();
        stall.add(block("stripped_dark_oak_log", 0, 0.6f, Z, 3.6f, 1.2f, 0.9f));
        stall.add(block("red_wool", 0, 1.25f, Z, 3.8f, 0.12f, 1.1f));
        for (float x : new float[]{-2, 2}) stall.add(block("dark_oak_fence", x, 1.9f, Z + 0.5f, 0.6f, 3.8f, 0.6f));
        for (int i = 0; i < 6; i++) {
            stall.add(block(i % 2 == 0 ? "red_wool" : "black_wool", -2 + i * 0.8f, 4.0f, Z, 0.82f, 0.18f, 2.0f).rotX(-0.25));
        }
        stall.add(block("raw_gold_block", -0.9f, 1.55f, Z - 0.1f, 0.5f, 0.45f, 0.5f));
        stall.add(block("soul_lantern", 1.0f, 1.55f, Z - 0.1f, 0.4f, 0.5f, 0.4f));
        devil = bone();
        devil.add(block("black_concrete", 0, 1.9f, 0, 1.1f, 1.4f, 0.7f));
        devil.add(block("red_concrete", 0, 3.0f, 0, 0.75f, 0.75f, 0.7f));
        for (float x : new float[]{-0.45f, 0.45f}) {
            devil.add(block("bone_block", x, 3.55f, 0, 0.16f, 0.6f, 0.16f).rotZ(-x));
            devil.add(block("shroomlight", x * 0.4f, 3.08f, -0.36f, 0.14f, 0.1f, 0.06f).glow(0xFF3300));
        }
        devil.add(block("red_wool", 0, 1.9f, 0.4f, 1.6f, 1.8f, 0.14f));
        arm = bone();
        arm.add(block("black_concrete", 0, 0, -0.6f, 0.28f, 0.28f, 1.3f));
        arm.add(block("red_concrete", 0, 0, -1.35f, 0.35f, 0.2f, 0.35f));
        circles = new Bone[2];
        String[] ring = {"raw_gold_block", "lapis_block"};
        String[] heart = {"yellow_stained_glass", "light_blue_stained_glass"};
        for (int i = 0; i < 2; i++) {
            circles[i] = bone();
            band(circles[i], ring[i], 1.6f, 16, 0.25f, 0.16f, 0.08f);
            add(circles[i], Shapes.disc(heart[i], 0.9f, 0.1f, 0.05f, 3));
            circles[i].add(block("white_wool", 0, 0.14f, 0, 0.8f, 0.05f, 1.0f));
        }
        seal = bone();
        add(seal, Shapes.disc("red_concrete", 1.5f, 0.6f, 0.3f, 3));
        seal.add(block("black_concrete", 0, 0.7f, 0, 1.2f, 0.3f, 0.25f).rotY(0.8));
        seal.add(block("stripped_dark_oak_log", 0, 1.8f, 0, 0.5f, 2.2f, 0.5f));
        deal();
    }

    private void deal() {
        gold = new Tasks.Charge(side * 5, SIGN, 1.6f, goldTicks);
        blue = new Tasks.Charge(-side * 5, SIGN, 1.6f, blueTicks());
    }

    private int blueTicks() {
        return Math.round(goldTicks * 2.2f);
    }

    @Override
    protected float yardRadius() {
        return 9.5f;
    }

    @Override
    protected int window() {
        return rounds * (blueTicks() + 90) + 60;
    }

    @Override
    protected String task() {
        return "Sign one: gold is quick, blue is clean";
    }

    private int every() {
        return Math.max(40, ticks(stage.option("coins-every")));
    }

    private float pace() {
        return Math.min(0.42f, 0.28f * stage.speed());
    }

    private float crush() {
        return Brands.limit(1.5f * stage.size(), 1.2f, 2.1f);
    }

    @Override
    protected List<Hit> hazard(int t) {
        List<Hit> hits = new ArrayList<>();
        for (float[] drop : seals) {
            if (t >= drop[2] && t < drop[2] + 3) hits.add(new Hit.Circle(drop[0], drop[1], crush(), 0, 3));
        }
        int last = Math.floorDiv(t - stage.warn() - 25, every());
        for (int w = Math.max(0, last - 2); w <= last; w++) {
            float radius = 1.5f + (t - stage.warn() - 25 - w * every()) * pace();
            if (radius < 20) hits.add(new Hit.Ring(0, Z, radius, 0.55f, 0, 0.7f));
        }
        return hits;
    }

    @Override
    protected void work(int t, Frame f) {
        if (t >= stage.warn() && (t - stage.warn()) % Math.max(36, ticks(52)) == 8 && t < deadline() - 30) {
            float[] spot = within(stage.target.pos.x, stage.target.pos.z, 0, 0, yardRadius());
            seals.add(new float[]{spot[0], spot[1], t + 28});
        }
        if (signed >= rounds) return;
        Tasks.Charge[] both = {gold, blue};
        for (Tasks.Charge c : both) {
            if (c.update(stage.actors) && t % 6 == 0) {
                f.sound("item.book.page_turn", c.x, 1, c.z, 2f, 0.6f + c.fraction());
            }
            if (!c.full()) continue;
            signed++;
            for (Actor actor : stage.actors) {
                if (!Brands.on(actor, c.x, c.z, c.radius)) continue;
                if (c == gold) debt.brand(f, actor);
                else {
                    stage.release(actor);
                    Brands.hiss(f, c.x, 1, c.z);
                }
            }
            f.sound(c == gold ? "entity.witch.celebrate" : "block.amethyst_block.chime", c.x, 1, c.z, 3f, 0.8f);
            side = -side;
            deal();
            break;
        }
    }

    @Override
    protected boolean done() {
        return signed >= rounds;
    }

    @Override
    protected void draw(int t, Frame f) {
        float rise = smooth(t / 20f);
        f.bone(stall).at(0, -5 * (1 - rise), 0);
        f.bone(devil).at(0, -5 * (1 - rise) + sin(t * 0.07) * 0.08f, Z + 0.9f);
        f.bone(arm).at(0.75f, 2.4f - 5 * (1 - rise), Z + 0.8f).rotX(-0.2 + sin(t * 0.2) * 0.25);
        Tasks.Charge[] both = {gold, blue};
        for (int i = 0; i < 2; i++) {
            Frame.State circle = f.bone(circles[i]).at(both[i].x, -0.4f * (1 - rise), both[i].z).rotY(t * (i == 0 ? 0.08 : -0.04));
            if (succeeded() || t >= deadline()) {
                circle.hide();
                continue;
            }
            if (t % 4 == 0) {
                int dots = Math.round(20 * both[i].fraction());
                for (int d = 0; d < dots; d++) {
                    double a = TAU * d / 20;
                    f.dust(i == 0 ? 0xFFCC22 : Brands.COOL, both[i].x + sin(a) * 1.25f, 0.4f, both[i].z + cos(a) * 1.25f,
                            1, 0, 1.3f);
                }
                if (i == 0) f.particle("WAX_ON", both[i].x, 1.2f, both[i].z, 3, 0.5f);
                else f.particle("SNOWFLAKE", both[i].x, 1.2f, both[i].z, 3, 0.5f);
            }
        }
        float[] next = null;
        for (float[] drop : seals) if (t <= drop[2] + 8) {
            next = drop;
            break;
        }
        Frame.State stamp = f.bone(seal);
        if (next == null || succeeded()) stamp.hide();
        else {
            int left = (int) next[2] - t;
            stamp.at(next[0], left > 12 ? 5 : Math.max(0, left / 12f) * 5, next[1]);
            if (left == 0) {
                f.sound("block.anvil.land", next[0], 1, next[1], 2.5f, 0.8f);
                f.particle("LAVA", next[0], 0.4f, next[1], 12, 0.9f);
            }
        }
        if (!succeeded() && t < deadline() && t >= stage.warn()) {
            for (Hit hit : hazard(t)) {
                if (!(hit instanceof Hit.Ring ring)) continue;
                for (int i = 0; i < 10; i++) {
                    double a = PI / 2 + PI * i / 9;
                    float x = sin(a) * ring.radius(), z = Z + cos(a) * ring.radius();
                    if (t % 2 == 0) f.dust(0xFFCC22, x, 0.35f, z, 2, 0.1f, 1.4f);
                }
                if (t % 2 == 0) halo(f, 0xCC8800, 0, Z, ring.radius(), 0.25f, Math.min(50, Math.round(ring.radius() * 4)));
                if (ring.radius() < 1.5f + pace()) f.sound("block.amethyst_cluster.break", 0, 1, Z, 4f, 0.6f);
            }
        }
        if (t % 40 == 10 && !succeeded()) f.sound("entity.witch.ambient", 0, 3, Z, 2.5f, 0.5f);
    }

    @Override
    protected Coach job(int t, Actor me) {
        // Clean if carrying anything and there is time for it, quick otherwise
        boolean wash = stage.stacks(me) > 0 && deadline() - t > (rounds - signed) * (blueTicks() + 70);
        return wash ? blue.coach("Sign the blue one") : gold.coach("Sign the gold one");
    }
}
