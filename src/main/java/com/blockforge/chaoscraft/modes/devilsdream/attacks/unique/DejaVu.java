package com.blockforge.chaoscraft.modes.devilsdream.attacks.unique;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

import static com.blockforge.chaoscraft.modes.devilsdream.attacks.display.Toys.*;

/**
 * The room throws itself at you in a certain order, with the floor marked out. Then it happens again:
 * faster, with no marks, only the furniture rearing. Haven't you been here before?
 */
final class DejaVu extends Omen {
    private static final float HALF = 7;
    private static final float[][] SIDES = {{-1, 0}, {1, 0}, {0, -1}, {0, 1}};
    private static final int MIDDLE = 4, EDGES = 5, WAVE = 6, SHAPES = 7;
    private static final String[] NAMES = {"Red wardrobe!", "Blue wardrobe!", "Green wardrobe!", "Yellow wardrobe!",
            "The chandelier!", "The chairs!", "The rug!"};
    private static final String[] TRIMS = {"red_concrete", "blue_concrete", "lime_concrete", "yellow_concrete"};

    private record Blow(int shape, int at, boolean marked) {}

    private final List<Blow> blows = new ArrayList<>();
    private Bone[] wardrobes, chairs;
    private Bone lamp, rug;
    private int end, booked;
    private boolean said;

    @Override
    protected void build() {
        int strikes = count("strikes");
        int passes = count("passes") + (fear().worst() >= 3 ? 1 : 0);
        int gap = timed(stage.option("gap-ticks"), 36);
        int again = Math.max(30, Math.round(gap * stage.option("replay")));
        hold(Fence.box(0, 0, HALF, HALF));

        List<Integer> order = new ArrayList<>();
        order.add(EDGES);
        order.add(MIDDLE);
        while (order.size() < strikes) order.add(stage.random.nextInt(SHAPES));
        for (int i = order.size() - 1; i > 0; i--) java.util.Collections.swap(order, i, stage.random.nextInt(i + 1));

        int at = Math.max(stage.warn(), lead());
        for (int pass = 0; pass < passes; pass++) {
            for (int i = 0; i < order.size(); i++) {
                int shape = order.get(pass >= 2 ? order.size() - 1 - i : i);
                blows.add(new Blow(shape, at, pass == 0));
                at += pass == 0 ? gap : again;
            }
            at += 30;
        }
        end = at;

        wardrobes = bones(4);
        for (int side = 0; side < 4; side++) {
            Bone wardrobe = wardrobes[side];
            box(wardrobe, TRIMS[side], 0, 3.95f, 0, 4.4f, 0.3f, 1.15f);
            box(wardrobe, "spruce_planks", 0, 1.9f, 0, 4.2f, 3.8f, 1.0f);
            box(wardrobe, "dark_oak_planks", -1.05f, 1.9f, -0.52f, 1.9f, 3.4f, 0.1f);
            box(wardrobe, "dark_oak_planks", 1.05f, 1.9f, -0.52f, 1.9f, 3.4f, 0.1f);
            box(wardrobe, "gold_block", -0.2f, 1.9f, -0.62f, 0.14f, 0.5f, 0.1f);
            box(wardrobe, "gold_block", 0.2f, 1.9f, -0.62f, 0.14f, 0.5f, 0.1f);
        }
        chairs = bones(4);
        for (Bone chair : chairs) {
            box(chair, "cherry_planks", 0, 0.9f, 0, 1.1f, 0.2f, 1.1f);
            box(chair, "cherry_planks", 0, 1.7f, 0.5f, 1.1f, 1.5f, 0.16f);
            for (int i = 0; i < 4; i++) {
                box(chair, "cherry_log", i < 2 ? -0.45f : 0.45f, 0.45f, i % 2 == 0 ? -0.45f : 0.45f, 0.16f, 0.9f, 0.16f);
            }
        }
        lamp = bone();
        box(lamp, "iron_chain", 0, 1.3f, 0, 0.3f, 2.6f, 0.3f);
        ring(lamp, "gold_block", 1.3f, 12, 0.25f, 0.22f, 0);
        for (int i = 0; i < 6; i++) {
            box(lamp, "pearlescent_froglight", sin(TAU * i / 6) * 1.3f, 0.35f, cos(TAU * i / 6) * 1.3f, 0.3f, 0.45f, 0.3f);
        }
        rug = bone();
        disc(rug, "red_wool", 1.6f, 0.08f, 0.05f, 4);
    }

    @Override
    public int duration() {
        return end + 20;
    }

    private void book(Blow blow) {
        int shape = blow.shape();
        if (shape == WAVE) {
            Waves.send(threats, 0, 0, blow.at(), 10.5f);
            return;
        }
        Hit hit;
        if (shape < 4) {
            float x = SIDES[shape][0] * 3.75f;
            float z = SIDES[shape][1] * 3.75f;
            hit = new Hit.Rect(x, z, SIDES[shape][0] == 0 ? 7.5f : 3.75f, SIDES[shape][1] == 0 ? 7.5f : 3.75f, 0, 0, 3);
        } else if (shape == MIDDLE) {
            hit = new Hit.Circle(0, 0, 3.6f, 0, 3);
        } else {
            hit = Hit.outside(0, 0, 3.6f, 0, 3);
        }
        if (blow.marked()) threats.add(hit, blow.at(), 4);
        else threats.addUnmarked(hit, blow.at(), 4);
    }

    @Override
    protected void step(int t, Frame f) {
        // The coach and the floor know a blow one lead ahead; the furniture tells the players
        while (booked < blows.size() && t >= blows.get(booked).at() - lead()) book(blows.get(booked++));
        if (t == end - 4) {
            fear().sootheAll();
            f.notice("You remembered", 0x80FF80);
        }
        scene(t, f);
    }

    /** How far a piece of furniture has reared (0..1), or fallen (above 1, up to 2). */
    private float pose(int t, int shape) {
        for (Blow blow : blows) {
            if (blow.shape() != shape) continue;
            int since = t - blow.at();
            if (since >= -lead() && since < 0) return smooth((since + lead()) / (float) lead());
            if (since >= 0 && since < 10) return since < 3 ? 1 + since / 3f : 2 - (since - 3) / 7f * 2;
        }
        return 0;
    }

    private void scene(int t, Frame f) {
        float rise = smooth(t / 24f);
        for (Blow blow : blows) {
            if (t == blow.at() - lead()) {
                f.sound("block.wooden_door.open", 0, 2, 0, 3f, 0.5f + blow.shape() * 0.1f);
                if (blow.marked()) {
                    f.notice(NAMES[blow.shape()], 0xFF8040);
                } else if (!said) {
                    f.notice("Déjà vu...", 0xB070FF);
                    said = true;
                }
            }
            if (t == blow.at() && blow.shape() != WAVE) {
                f.sound("entity.zombie.attack_wooden_door", 0, 1, 0, 3f, 0.5f);
            }
        }
        for (int side = 0; side < 4; side++) {
            float tip = pose(t, side);
            float x = SIDES[side][0] * (HALF + 0.9f);
            float z = SIDES[side][1] * (HALF + 0.9f);
            float facing = (float) Math.atan2(SIDES[side][0], SIDES[side][1]);
            // Rears back, then comes down flat across its half of the floor
            float lean = tip <= 1 ? 0.2f * tip : 0.2f - 1.75f * (tip - 1);
            put(f, wardrobes[side], x, -4.2f * (1 - rise) + (tip > 0 ? Math.min(1, tip) * 0.5f : 0), z)
                    .rotY(facing).rotX(lean);
        }
        float shake = pose(t, EDGES);
        for (int i = 0; i < 4; i++) {
            float a = TAU * (i + 0.5f) / 4;
            float hop = shake <= 1 ? Math.abs(sin(t * 0.9f + i)) * shake : (2 - shake) * 0.3f;
            put(f, chairs[i], sin(a) * 8.6f, -2.2f * (1 - rise) + hop * 1.2f, cos(a) * 8.6f).rotY(a);
        }
        float drop = pose(t, MIDDLE);
        float high = drop <= 1 ? 6 + sin(t * 1.4f) * 0.3f * drop : 6 - 5.4f * Math.min(1, (drop - 1) * 1.5f);
        put(f, lamp, drop <= 1 && drop > 0 ? sin(t * 0.8f) * 0.4f : 0, high + 5 * (1 - rise), 0);
        float ripple = pose(t, WAVE);
        put(f, rug, 0, ripple > 0 && ripple <= 1 ? Math.abs(sin(t * 0.8f)) * 0.35f * ripple : -0.02f, 0)
                .scale(1 + 0.25f * Math.min(1, ripple), 1, 1 + 0.25f * Math.min(1, ripple));
        Waves.draw(f, threats.at(t), 0xC060FF);
    }

    @Override
    protected Coach wish(int t, Actor me) {
        return Coach.NONE;
    }
}
