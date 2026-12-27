package com.blockforge.chaoscraft.modes.chain.attacks.unique;

import com.blockforge.chaoscraft.api.rig.*;

/**
 * Chains from a puppeteer's crossbar are clipped to your wrists. The bar tips the way they are about to
 * haul, and only the green ring will hold the floor. Stand short of it by the length of the yank, so the
 * yank itself puts you there. A prisoner weighed down with irons is dragged less far.
 */
public class Marionette extends DodgeScript {
    /** CARRY is how far a whole yank takes you by the time it is judged, JERK ticks later. */
    private static final float PULL = 1.2f, CARRY = 2.75f, SAFE = 1.25f;
    private static final int JERK = 5;

    private Bone bar, master, ring, arrow;
    private Bone[][] strings;
    private float[][] haven, way;
    private int yanks, think;

    @Override
    protected void build() {
        yanks = Math.round(stage.option("yanks"));
        think = Math.max(42, Math.round(stage.option("think-ticks") / stage.speed()));
        haven = new float[yanks][];
        way = new float[yanks][];
        float px = 0, pz = 0;
        for (int k = 0; k < yanks; k++) {
            double d = Math.PI / 4 * stage.random.nextInt(8);
            float dx = sin(d), dz = cos(d);
            float ux = 0, uz = 0;
            for (int tries = 0; tries < 60; tries++) {
                double a = stage.random.nextDouble() * Math.PI * 2;
                float hop = 2.6f + stage.random.nextFloat() * 1.3f;
                ux = px + sin(a) * hop;
                uz = pz + cos(a) * hop;
                if (Math.hypot(ux, uz) <= 7.5f && Math.hypot(ux + dx * CARRY, uz + dz * CARRY) <= 8.5f) break;
                ux = px * 0.3f;
                uz = pz * 0.3f;
            }
            haven[k] = new float[]{ux + dx * CARRY, uz + dz * CARRY};
            way[k] = new float[]{dx, dz, (float) d};
            px = haven[k][0];
            pz = haven[k][1];
        }
        bar = bone();
        Irons.box(bar, "dark_oak_planks", 0, 0, 0, 0.5f, 0.35f, 6);
        Irons.box(bar, "dark_oak_planks", 0, 0, 0, 6, 0.35f, 0.5f);
        for (int s = -1; s <= 1; s += 2) {
            Irons.box(bar, "iron_block", s * 2.9f, 0, 0, 0.5f, 0.6f, 0.6f);
            Irons.box(bar, "iron_block", 0, 0, s * 2.9f, 0.6f, 0.6f, 0.5f);
        }
        master = bone();
        Irons.warder(master, 1.2f);
        ring = bone();
        Irons.ring(ring, "lime_concrete", SAFE, 18, 0.22f, 0.08f, 0.05f);
        arrow = bone();
        Irons.box(arrow, "orange_concrete", 0, 0, -0.35f, 0.4f, 0.12f, 1.9f).glow(0xFF9A20);
        for (int s = -1; s <= 1; s += 2) {
            Irons.box(arrow, "orange_concrete", s * 0.38f, 0, 0.75f, 0.34f, 0.12f, 1.1f).rotY(-s * 0.7).glow(0xFF9A20);
        }
        strings = new Bone[2][];
        for (int i = 0; i < 2; i++) strings[i] = Irons.rope(this::bone, 7, 0.12f);
        rail(fence(0));
    }

    private int span() {
        return think + JERK + 18;
    }

    private int yank(int k) {
        return stage.warn() + k * span() + think;
    }

    @Override
    public int duration() {
        return stage.warn() + yanks * span() + 12;
    }

    @Override
    public Fence fence(int t) {
        return Fence.circle(0, 0, 11);
    }

    private int round(int t) {
        return Math.max(0, Math.min(yanks - 1, (t - stage.warn()) / span()));
    }

    /** How hard one prisoner is hauled, as a share of the whole yank. */
    private float share(Actor actor) {
        return 1 - 0.18f * Math.min(2, stage.stacks(actor));
    }

    @Override
    protected void frame(int t, Frame f) {
        int k = round(t);
        int left = yank(k) - t;
        float rise = smooth(t / (stage.warn() * 0.8f));
        float high = 7 + 6 * (1 - rise);
        float dx = way[k][0], dz = way[k][1];
        boolean live = t >= stage.warn() && t <= yank(k) + JERK + 4;
        float tip = live ? smooth((think - left) / 12f) : 0;
        float lurch = left <= 0 && left > -10 ? (left + 10) * 0.1f : 0;
        float bx = dx * lurch * 2.5f, bz = dz * lurch * 2.5f;
        f.bone(bar).at(bx, high, bz).rotZ(-dx * tip * 0.45).rotX(dz * tip * 0.45);
        f.bone(master).at(bx, high + 0.2f, bz).rotY(way[k][2]);

        Actor me = stage.target;
        for (int i = 0; i < 2; i++) {
            float side = i == 0 ? -0.35f : 0.35f;
            float ex = bx + (i == 0 ? -2.9f : 2.9f), ez = bz;
            Irons.stretch(f, strings[i], ex, high, ez, me.pos.x + side, me.pos.y + 1.1f, me.pos.z);
        }
        if (live) {
            f.bone(ring).at(haven[k][0], 0.01f, haven[k][1]).rotY(t * 0.05);
            // The arrow is as long as the haul: lay it against the ring in your head
            f.bone(arrow).at(0, 3.6f + 0.15f * sin(t * 0.4), 0).rotY(way[k][2]).scale(1, 1, CARRY / 2.6f);
            if (t % 3 == 0) {
                for (int i = 0; i <= 8; i++) {
                    float u = i / 8f * CARRY;
                    f.dust(0xFF9A20, me.pos.x + dx * u, 0.15f, me.pos.z + dz * u, 1, 0, 0.8f);
                }
            }
            if (t % 8 == 0) f.particle("HAPPY_VILLAGER", haven[k][0], 0.6f, haven[k][1], 4, 0.5f);
        } else {
            f.bone(ring).hide();
            f.bone(arrow).hide();
        }
        if (left == think && t >= stage.warn()) f.sound("block.chain.place", bx, 6, bz, 4f, 0.7f);
        if (left > 0 && left <= 30 && left % 10 == 0) f.sound("block.note_block.hat", 0, 3, 0, 4f, 1.1f + (30 - left) / 40f);
        if (left == 0) {
            for (Actor actor : stage.actors) {
                float pull = PULL * share(actor);
                f.push(actor.pos.x, actor.pos.z, 0.3f, dx * pull, 0, dz * pull);
            }
            f.sound("block.chain.break", bx, 5, bz, 4f, 0.5f);
            f.sound("item.trident.riptide_1", bx, 3, bz, 3f, 0.8f);
        }
        if (t == yank(k) + JERK) {
            for (Actor actor : stage.actors) {
                if (actor.distanceXZ(haven[k][0], haven[k][1]) > SAFE) Irons.catchOut(f, actor);
            }
            f.sound("block.anvil.land", haven[k][0], 0, haven[k][1], 3f, 0.6f);
            for (int i = 0; i < 90; i++) {
                double a = i * 2.39996;
                float d = 10 * (float) Math.sqrt((i + 0.5f) / 90);
                float x = sin(a) * d, z = cos(a) * d;
                if (Math.hypot(x - haven[k][0], z - haven[k][1]) > SAFE + 0.3f) f.particle("CRIT", x, 0.4f, z, 5, 0.3f);
            }
        }
    }

    @Override
    public Coach coach(int t, Actor me) {
        if (t < 8) return Coach.NONE;
        int k = round(t);
        if (t >= yank(k)) return Coach.run(haven[k][0], haven[k][1], "Into the ring");
        float carried = CARRY * share(me);
        return Coach.run(haven[k][0] - way[k][0] * carried, haven[k][1] - way[k][1] * carried, "Stand short of the ring");
    }
}
