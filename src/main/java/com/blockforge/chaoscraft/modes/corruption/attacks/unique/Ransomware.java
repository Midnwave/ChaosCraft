package com.blockforge.chaoscraft.modes.corruption.attacks.unique;

import com.blockforge.chaoscraft.api.rig.*;

/**
 * Your world is encrypted. Collect every piece of the key, each from a vault that only opens now and then,
 * before the timer deletes it all. Or punch the golden PAY button and be done at once, at the price of two
 * stacks of infection for everybody.
 */
public class Ransomware extends SysJob {
    private static final float PZ = -4.5f;

    private int bits, open, shut, taken, paidAt = -1;
    private float[][] vault;
    private int[] got, phase;
    private Bone padlock, shackle, pay, hand;
    private Bone[] boxes, lids, keys;

    @Override
    protected void make() {
        bits = Math.round(stage.option("bits"));
        open = Math.max(24, ticks(stage.option("open-ticks")));
        shut = Math.max(14, ticks(stage.option("shut-ticks")));
        vault = new float[bits][];
        got = new int[bits];
        phase = new int[bits];
        float turn = stage.random.nextFloat() * 6.283f;
        for (int i = 0; i < bits; i++) {
            vault[i] = around(i, bits, 8, turn);
            got[i] = -1;
            phase[i] = stage.random.nextInt(open + shut);
        }
        padlock = bone();
        padlock.add(Sys.box("gold_block", 0, 0, 0, 2.4f, 1.9f, 0.9f));
        for (int s = -1; s <= 1; s += 2) {
            padlock.add(Sys.box("black_concrete", 0, 0.1f, s * 0.47f, 0.5f, 0.5f, 0.06f));
            padlock.add(Sys.box("black_concrete", 0, -0.35f, s * 0.47f, 0.22f, 0.5f, 0.06f));
        }
        shackle = bone();
        for (int s = -1; s <= 1; s += 2) shackle.add(Sys.box("iron_block", s * 0.75f, 1.45f, 0, 0.32f, 1.1f, 0.32f));
        shackle.add(Sys.box("iron_block", 0, 2.1f, 0, 1.82f, 0.32f, 0.32f));
        pay = bone();
        pay.add(Sys.box("polished_blackstone", 0, 0.4f, 0, 0.7f, 0.8f, 0.7f));
        pay.add(Sys.box("gold_block", 0, 0.95f, 0, 0.9f, 0.3f, 0.9f));
        pay.add(Sys.box("red_concrete", 0, 1.15f, 0, 0.45f, 0.14f, 0.45f));
        hand = bone();
        hand.add(Sys.box("red_concrete", 0, 0.05f, 2.4f, 0.14f, 0.1f, 4.8f));
        boxes = new Bone[bits];
        lids = new Bone[bits];
        keys = new Bone[bits];
        for (int i = 0; i < bits; i++) {
            boxes[i] = bone();
            Sys.outline(boxes[i], "iron_block", 0.8f, 0.8f, 0.22f, 0.14f);
            for (int c = 0; c < 4; c++) {
                boxes[i].add(Sys.box("iron_bars", (c & 1) * 1.6f - 0.8f, 1, (c >> 1) * 1.6f - 0.8f, 0.2f, 2f, 0.2f));
            }
            lids[i] = bone();
            lids[i].add(Sys.box("red_stained_glass", 0, 0, 0, 1.8f, 0.3f, 1.8f));
            keys[i] = bone();
            Sys.outline(keys[i], "raw_gold_block", 0.22f, 0.22f, 0.14f, 0);
            keys[i].add(Sys.box("raw_gold_block", 0, 0, 0.6f, 0.14f, 0.1f, 0.7f));
            keys[i].add(Sys.box("raw_gold_block", 0.16f, 0, 0.82f, 0.24f, 0.1f, 0.14f));
        }
        float speed = 0.3f * stage.speed();
        int every = Math.max(60, ticks(stage.option("chain-ticks")));
        for (int from = stage.warn() + 30; from < deadline(); from += every) {
            for (int k = 0; k * speed < 14 && from + k < deadline(); k++) {
                plan(from + k, 1, new Hit.Ring(0, 0, 0.6f + k * speed, 0.5f, 0, Sys.LOW));
            }
        }
    }

    private boolean open(int i, int t) {
        return (t + phase[i]) % (open + shut) < open;
    }

    @Override
    protected int window() {
        return 100 + bits * 100;
    }

    @Override
    protected String task() {
        return "Collect the key from each vault while it is open. Or PAY, and take the infection.";
    }

    @Override
    protected void work(int t, Frame f) {
        if (t >= stage.warn() && paidAt < 0) f.target("pay", 0, 1.1f, PZ, 0.6f);
        for (int i = 0; i < bits; i++) {
            if (got[i] >= 0 || !open(i, t)) continue;
            for (Actor actor : stage.actors) {
                if (actor.distanceXZ(vault[i][0], vault[i][1]) <= 1.4f && actor.air < 1.3f) {
                    got[i] = taken++;
                    f.sound("block.vault.eject_item", vault[i][0], 1, vault[i][1], 3f, 1.2f);
                    Sys.ding(f, vault[i][0], 1.4f, vault[i][1]);
                    break;
                }
            }
        }
        if (paidAt >= 0) {
            f.affect("infection", 2, 0, 0, 40);
            f.notice("PAYMENT TAKEN", Sys.GOLD);
            f.sound("entity.zombie_villager.converted", 0, 2, 0, 3f, 0.6f);
        } else if (taken >= bits) {
            cureAll();
        }
    }

    @Override
    protected boolean done() {
        return paidAt >= 0 || taken >= bits;
    }

    @Override
    protected void look(int t, Frame f) {
        hazards(t, f);
        float grow = smooth(t / 16f);
        float sprung = succeeded() ? smooth((t - succeededAt()) / 10f) : 0;
        float swing = succeeded() ? 0 : urgency();
        Sys.pose(f, padlock).at(0, 6.5f + 4 * (1 - grow), 0).rotY(t * 0.02);
        Sys.pose(f, shackle).at(0, 6.5f + 4 * (1 - grow) + sprung * 0.9f, 0).rotY(t * 0.02);
        if (succeeded()) f.bone(hand).hide();
        else Sys.pose(f, hand).at(0, 0.05f, 0).rotY(Math.PI - swing * Math.PI * 2);
        Sys.pose(f, pay).at(0, -1.6f * (1 - grow) - (paidAt >= 0 ? 0.3f : 0), PZ);
        if (t % 10 == 0 && !succeeded()) f.dust(Sys.GOLD, 0, 1.9f, PZ, 4, 0.2f, 1.2f);
        for (int i = 0; i < bits; i++) {
            float x = vault[i][0], z = vault[i][1];
            Sys.pose(f, boxes[i]).at(x, -2.2f * (1 - grow), z);
            boolean yes = open(i, t) || got[i] >= 0;
            if (yes) f.bone(lids[i]).hide();
            else Sys.pose(f, lids[i]).at(x, 1.2f, z);
            if (got[i] < 0) {
                Sys.pose(f, keys[i]).at(x, 1 + 0.15f * sin(t * 0.2 + i), z).rotY(t * 0.08).scale(grow);
                if (t % 6 == i % 6) f.dust(yes ? Sys.CLEAN : Sys.BAD, x, 2.3f, z, 3, 0.2f, 1.4f);
                if (t > 2 && (t + phase[i]) % (open + shut) == 0) f.sound("block.vault.open_shutter", x, 1, z, 1.5f, 1.2f);
            } else {
                double a = t * 0.1 + got[i] * Sys.TAU / bits;
                Sys.pose(f, keys[i]).at(sin(a) * 2, 5.4f, cos(a) * 2).rotY(a);
            }
        }
        if (succeeded() && t == succeededAt()) f.sound("block.iron_trapdoor.open", 0, 4, 0, 4f, 0.6f);
    }

    @Override
    public void onStrike(String id, Actor by) {
        if (paidAt < 0) paidAt = now;
    }

    @Override
    protected Coach job(int t, Actor me) {
        int pick = -1;
        int soonest = 100000;
        for (int i = 0; i < bits; i++) {
            if (got[i] >= 0) continue;
            int arrive = t + Math.round(me.distanceXZ(vault[i][0], vault[i][1]) / 0.26f) + 4;
            int wait = 0;
            while (!open(i, arrive + wait) && wait < 300) wait++;
            if (arrive + wait < soonest) {
                soonest = arrive + wait;
                pick = i;
            }
        }
        return pick < 0 ? Coach.NONE : Coach.run(vault[pick][0], vault[pick][1], "Get that key");
    }
}
