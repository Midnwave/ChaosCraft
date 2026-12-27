package com.blockforge.chaoscraft.modes.tutorial.attacks.reflex;

import com.blockforge.chaoscraft.api.rig.*;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/**
 * A paint cart rolls round the yard and lets fly. There is one vaulting stack to hide behind: circle it
 * so it is always between you and the nozzle.
 */
class PaintPost extends Drill {
    private static final float PZ = 3, REACH = 7, HIDE = 1.6f;
    private static final int SPRAY = 10;
    private static final int[] PAINT = {0xE04040, 0x40A0F0, 0x70D020, 0xF080C0};

    private Bone post, cart;
    private double[] aims;
    private int[] starts;

    @Override
    protected void build() {
        int sprays = Math.round(stage.option("sprays"));
        int gap = beat(stage.option("gap-ticks"), 32);
        double turn = Math.toRadians(stage.option("turn-degrees"));
        double way = stage.random.nextBoolean() ? 1 : -1;
        aims = new double[sprays];
        starts = new int[sprays];
        for (int i = 0; i < sprays; i++) {
            // The first comes from one side, so that where you start is not already hidden
            aims[i] = i == 0 ? Math.PI + way * (1.6 + stage.random.nextDouble() * 0.5)
                    : aims[i - 1] + (stage.random.nextFloat() < 0.3f ? -way : way) * turn;
            starts[i] = stage.warn() + 16 + i * gap;
        }
        post = bone();
        for (int i = 0; i < 4; i++) {
            float w = 1.7f - i * 0.09f;
            post.add(Kit.box("stripped_birch_wood", 0, 0.28f + i * 0.56f, 0, w, 0.54f, w));
            post.add(Kit.box("stripped_spruce_wood", 0, 0.56f + i * 0.56f, 0, w * 0.96f, 0.05f, w * 0.96f));
        }
        post.add(Kit.box("red_wool", 0, 2.42f, 0, 1.5f, 0.3f, 1.5f));
        // Built with its nozzle toward +z
        cart = bone();
        cart.add(Kit.box("gray_concrete", 0, 0.5f, 0, 1.3f, 0.3f, 1.5f));
        for (int x = -1; x <= 1; x += 2) {
            cart.add(Kit.box("black_concrete", x * 0.75f, 0.35f, -0.4f, 0.2f, 0.6f, 0.6f));
            cart.add(Kit.box("black_concrete", x * 0.75f, 0.35f, 0.45f, 0.2f, 0.45f, 0.45f));
        }
        cart.add(Kit.box("yellow_concrete", 0, 1.15f, -0.25f, 0.9f, 1.0f, 0.8f));
        cart.add(Kit.box("red_concrete", -0.25f, 1.8f, -0.25f, 0.35f, 0.3f, 0.35f));
        cart.add(Kit.box("blue_concrete", 0.25f, 1.8f, -0.25f, 0.35f, 0.3f, 0.35f));
        cart.add(Kit.beam("iron_block", 0, 1.3f, 0.1f, 0, 1.5f, 1.1f, 0.22f));
        cart.add(Kit.box("black_concrete", 0, 1.5f, 1.2f, 0.45f, 0.45f, 0.3f));
        rail(fence(0));
    }

    @Override
    public Fence fence(int t) {
        return Fence.circle(0, PZ, 4.5f);
    }

    @Override
    public int duration() {
        return starts[starts.length - 1] + SPRAY + 26;
    }

    @Override
    public boolean givesCover(Bone bone) {
        return bone == post;
    }

    private Vector3f nozzle(double aim) {
        return new Vector3f(sin(aim) * REACH, 1.5f, PZ + cos(aim) * REACH);
    }

    /** The spray being lined up or let fly at tick t; the count when all are done. */
    private int next(int t) {
        int i = 0;
        while (i < starts.length && t >= starts[i] + SPRAY) i++;
        return i;
    }

    @Override
    protected List<Hit> danger(int t) {
        int i = next(t);
        if (i >= starts.length || t < starts[i]) return List.of();
        return List.of(new Hit.Gaze(nozzle(aims[i]), 0, PZ, 8));
    }

    @Override
    protected void show(int t, Frame f) {
        countIn(t, f);
        float y = -sunk(t);
        int i = Math.min(starts.length - 1, next(t));
        double aim = aims[i];
        boolean rolling = false;
        if (i > 0) {
            int from = starts[i - 1] + SPRAY, until = starts[i] - 16;
            float u = smooth((t - from) / (float) Math.max(1, until - from));
            aim = aims[i - 1] + wrap(aims[i] - aims[i - 1]) * u;
            rolling = t > from && t < until;
        }
        Vector3f at = nozzle(aim);
        f.bone(post).at(0, y, PZ);
        f.bone(cart).at(at.x, y, at.z).rotY(aim + Math.PI);
        if (rolling && t % 4 == 0) f.sound("entity.minecart.riding", at.x, 1, at.z, 0.8f, 1.8f);
        if (t == stage.warn() - 30) f.notice("Hide from the paint behind the stack", 0xFFD040);
        if (t == starts[i] - 14) f.sound("block.dispenser.fail", at.x, 1.5f, at.z, 3f, 0.6f);
        if (t == starts[i] - 7) f.sound("block.dispenser.fail", at.x, 1.5f, at.z, 3f, 0.9f);
        // Where the paint will reach, and on the first go where to stand
        if (t >= starts[i] - 16 && t < starts[i] && t % 3 == 0) {
            fan(f, at, false, PAINT[i % PAINT.length]);
            if (i == 0) {
                Kit.circle(f, 0x40E060, -sin(aim) * HIDE, PZ - cos(aim) * HIDE, 0.5f, 0.2f, 10);
            }
        }
        if (t >= starts[i] && t < starts[i] + SPRAY) {
            if (t == starts[i]) f.sound("item.bucket.empty", at.x, 1.5f, at.z, 3f, 1.3f);
            if (t % 2 == 0) fan(f, at, true, PAINT[i % PAINT.length]);
        }
        cheer(t, f);
    }

    /** Lines of paint spreading from the nozzle; those that meet the stack stop there. */
    private void fan(Frame f, Vector3f from, boolean thick, int rgb) {
        double middle = Math.atan2(-from.x, PZ - from.z);
        for (int k = -5; k <= 5; k++) {
            double a = middle + k * 0.075;
            for (int step = 2; step <= 12; step += thick ? 1 : 3) {
                float x = from.x + sin(a) * step, z = from.z + cos(a) * step;
                if (Math.hypot(x, z - PZ) < 0.95) break;
                f.dust(rgb, x, thick ? 1.3f : 0.2f, z, 1, thick ? 0.2f : 0.02f, thick ? 1.8f : 0.9f);
            }
        }
    }

    @Override
    public Coach coach(int t, Actor me) {
        int i = next(t);
        if (i >= starts.length) return Coach.NONE;
        return Coach.run(-sin(aims[i]) * HIDE, PZ - cos(aims[i]) * HIDE, "Get behind the stack");
    }
}
