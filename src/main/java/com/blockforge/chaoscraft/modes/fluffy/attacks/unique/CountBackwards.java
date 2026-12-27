package com.blockforge.chaoscraft.modes.fluffy.attacks.unique;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.fluffy.attacks.dodge.FluffyShapes;
import com.blockforge.chaoscraft.modes.fluffy.attacks.kit.FluffyJob;

/**
 * Counting backwards cures anything. Thump the toy blocks from the most dots down to one, while every
 * hiccup makes two of them leap over each other. Get the count wrong and it all starts again.
 */
final class CountBackwards extends FluffyJob {
    private final Tasks.WeakPoints weak = new Tasks.WeakPoints();
    private Bone clock, hand;
    private Bone[] blocks, dots;
    private float[][] slots;
    private int[] slot, was;
    private int count, every, next, swappedAt = -100, hics;
    private boolean wrong, right;

    @Override
    protected void make() {
        size = stage.size();
        count = Math.round(stage.option("numbers"));
        every = Math.max(40, beat(stage.option("hic-every")));
        next = stage.warn() + every / 2;

        float turn = stage.random.nextFloat() * 6.28f;
        slots = new float[count][];
        slot = new int[count];
        was = new int[count];
        for (int i = 0; i < count; i++) {
            slots[i] = around(i, count, 6.5f, turn);
            slot[i] = i;
        }
        for (int i = count - 1; i > 0; i--) {
            int j = stage.random.nextInt(i + 1);
            int keep = slot[i];
            slot[i] = slot[j];
            slot[j] = keep;
        }
        String[] colours = {"red_concrete", "orange_concrete", "yellow_concrete", "lime_concrete",
                "light_blue_concrete", "magenta_concrete"};
        blocks = new Bone[count];
        dots = new Bone[count];
        for (int i = 0; i < count; i++) {
            was[i] = slot[i];
            // Block 0 is the biggest number and so the first to thump
            weak.add("number" + i, slots[slot[i]][0], 1.2f, slots[slot[i]][1], 0.9f, 1);
            Bone b = blocks[i] = bone();
            FluffyShapes.add(b, "stripped_birch_log", 0, 0.8f, 0, 1.5f, 1.5f, 1.5f);
            for (int side = -1; side <= 1; side += 2) {
                FluffyShapes.add(b, colours[i % colours.length], side * 0.76f, 0.8f, 0, 0.06f, 1.1f, 1.1f);
                FluffyShapes.add(b, colours[i % colours.length], 0, 0.8f, side * 0.76f, 1.1f, 1.1f, 0.06f);
            }
            dots[i] = bone();
            int value = count - i;
            for (int n = 0; n < value; n++) {
                float x = (n % 3 - (Math.min(3, value - n / 3 * 3) - 1) / 2f) * 0.5f;
                FluffyShapes.add(dots[i], "sea_lantern", x, (n / 3) * 0.5f, 0, 0.36f, 0.36f, 0.36f);
            }
        }
        clock = bone();
        FluffyShapes.disc(clock, "white_concrete", 0, 0.08f, 0, 1.6f, 0.1f);
        for (int i = 0; i < 12; i++) {
            double a = Math.PI * 2 * i / 12;
            clock.add(FluffyShapes.box("black_concrete", sin(a) * 1.3f, 0.16f, cos(a) * 1.3f, 0.14f, 0.06f, 0.4f)
                    .rotY(a));
        }
        hand = bone();
        FluffyShapes.add(hand, "red_concrete", 0, 0.2f, 0.6f, 0.2f, 0.1f, 1.4f);
    }

    @Override
    protected float yardRadius() {
        return 10;
    }

    @Override
    protected int window() {
        return Math.round((count * 75 + 160) * stage.speed());
    }

    @Override
    protected String task() {
        return "Count backwards: most dots first";
    }

    @Override
    public void onStrike(String id, Actor by) {
        if (weak.strikeInOrder(id, now)) right = true;
        else if (weak.health(id) > 0) wrong = true;
    }

    @Override
    protected boolean done() {
        return weak.allBroken();
    }

    @Override
    protected void work(int t, Frame f) {
        if (right) {
            right = false;
            int left = 0;
            for (int i = 0; i < count; i++) left += weak.health("number" + i);
            f.sound("block.note_block.xylophone", 0, 2, 0, 3f, 0.7f + 0.2f * (count - left));
            f.notice(left == 0 ? "...zero!" : (left + 1) + "...", 0x7CFF6B);
            if (left == 0) Hics.cure(stage);
        }
        if (wrong) {
            wrong = false;
            f.sound("block.note_block.didgeridoo", 0, 2, 0, 3f, 0.7f);
            f.notice("Lost count! From the top", 0xFF5555);
        }
    }

    @Override
    protected void pose(int t, Frame f) {
        float rise = smooth(t / 16f);
        if (!succeeded() && t >= next && t < deadline() - 20) {
            next = t + every;
            hics++;
            Hics.hic(f, 0, 2, 0);
            swap(t);
            int start = t + Math.max(14, beat(18));
            float grow = Hics.ripple(0.3f, stage.speed());
            dangers.add(start, start + (int) (10 / grow),
                    tick -> new Hit.Ring(0, 0, 0.4f + (tick - start) * grow, 0.6f, 0, 0.7f));
            // Every other hiccup shakes a block of its own down on you
            if (hics % 2 == 0) {
                float[] spot = aim(stage.target, 0.6f);
                int lands = t + Math.max(20, beat(34));
                dangers.add(lands, lands + 3, new Hit.Circle(spot[0], spot[1], 1.4f * size, 0, 3));
            }
        }
        float u = smooth((t - swappedAt) / 16f);
        for (int i = 0; i < count; i++) {
            float[] from = slots[was[i]], to = slots[slot[i]];
            float x = lerp(from[0], to[0], u), z = lerp(from[1], to[1], u);
            float y = was[i] == slot[i] ? 0 : sin(Math.PI * u) * (2 + i % 2 * 1.6f);
            boolean down = weak.broken("number" + i);
            f.bone(blocks[i]).at(x, y - (down ? 1.2f : 0) - 3 * (1 - rise), z).rotY(u * 6.2832f);
            f.bone(dots[i]).at(x, y + (down ? 0.9f : 2.2f) - 3 * (1 - rise), z)
                    .rotY((float) Math.atan2(x, z));
            weak.move("number" + i, x, 1.2f + y, z);
        }
        if (!succeeded() && t >= stage.warn()) weak.declare(f);
        f.bone(clock).at(0, -0.3f * (1 - rise), 0);
        f.bone(hand).at(0, -0.3f * (1 - rise), 0).rotY(-t * 0.12);
        for (Hit hit : hazards(t)) {
            if (hit instanceof Hit.Ring wave && t % 2 == 0) {
                for (int i = 0; i < 28; i++) {
                    double a = Math.PI * 2 * i / 28;
                    f.particle("NOTE", wave.x() + sin(a) * wave.radius(), 0.3f, wave.z() + cos(a) * wave.radius(), 1, 0.05f);
                }
            } else if (hit instanceof Hit.Circle drop) {
                f.particle("POOF", drop.x(), 0.5f, drop.z(), 20, 1.2f);
                f.sound("block.wood.fall", drop.x(), 0, drop.z(), 3f, 0.7f);
            }
        }
    }

    /** Two blocks still standing leap into each other's places. */
    private void swap(int t) {
        System.arraycopy(slot, 0, was, 0, count);
        int[] standing = new int[count];
        int n = 0;
        for (int i = 0; i < count; i++) {
            if (!weak.broken("number" + i)) standing[n++] = i;
        }
        if (n < 2) return;
        int a = stage.random.nextInt(n), b = (a + 1 + stage.random.nextInt(n - 1)) % n;
        int keep = slot[standing[a]];
        slot[standing[a]] = slot[standing[b]];
        slot[standing[b]] = keep;
        swappedAt = t;
    }

    @Override
    protected Coach job(int t, Actor me) {
        return weak.coach(me, "Next number");
    }
}
