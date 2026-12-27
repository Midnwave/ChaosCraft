package com.blockforge.chaoscraft.modes.tutorial.attacks.unique;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

/**
 * A jawbreaker storm is coming and the tuck shop is shut. Punch its padlocks off, or pay one of your
 * gold stars at the till to have it open at once, then get everyone inside before the big one.
 */
class TuckShop extends LessonJob {
    private static final float INSIDE = 9.4f;
    private static final float TILL_X = 5, TILL_Z = 5.5f;
    private static final float[][] LOCKS = {{-6, 3}, {6.5f, -1}, {0, -6.5f}};

    private final Tasks.WeakPoints locks = new Tasks.WeakPoints();
    private Bone shop, shutter, till;
    private Bone[] padlocks;
    private final Drops sweets = new Drops();
    private boolean open, paid;
    private int gap, thrown, openAt = -100;

    @Override
    protected void make() {
        gap = beat(stage.option("storm-gap"), 18);
        padlocks = new Bone[3];
        int health = Math.round(stage.option("lock-health"));
        for (int i = 0; i < 3; i++) {
            locks.add("lock" + i, LOCKS[i][0], 1.4f, LOCKS[i][1], 0.7f, health);
            padlocks[i] = bone();
            padlocks[i].add(School.box("stripped_oak_log", 0, 0.5f, 0, 0.35f, 1.0f, 0.35f));
            padlocks[i].add(School.box("gold_block", 0, 1.35f, 0, 0.7f, 0.65f, 0.4f));
            padlocks[i].add(School.box("iron_block", 0, 1.9f, 0, 0.55f, 0.4f, 0.14f));
        }
        shop = bone();
        for (int k = -1; k <= 1; k += 2) {
            shop.add(School.box("stripped_oak_log", k * 2.7f, 1.8f, -2.2f, 0.4f, 3.6f, 0.4f));
            shop.add(School.box("oak_planks", k * 2.7f, 1.6f, 0, 0.3f, 3.2f, 4.2f));
        }
        shop.add(School.box("oak_planks", 0, 1.6f, 2.1f, 5.4f, 3.2f, 0.3f));
        for (int i = 0; i < 6; i++) {
            shop.add(School.box(i % 2 == 0 ? "red_wool" : "white_wool", -2.5f + i, 3.8f, -0.6f, 1.0f, 0.3f, 4.2f)
                    .rotX(-0.18));
        }
        for (int i = 0; i < 6; i++) {
            shop.add(School.box(School.MATS[i], -2.0f + i * 0.8f, 1.5f, 1.7f, 0.45f, 0.45f, 0.45f));
        }
        shop.add(School.box("barrel[facing=up]", -1.9f, 0.5f, 1.2f, 0.9f, 1.0f, 0.9f));
        shutter = bone();
        for (int i = 0; i < 5; i++) shutter.add(School.box("iron_bars", -2 + i, 1.6f, 0, 1.0f, 3.2f, 0.2f));
        shutter.add(School.box("iron_block", 0, 3.3f, 0, 5.2f, 0.3f, 0.35f));
        till = bone();
        for (Part part : Shapes.disc("gold_block", 0.9f, 0.1f, 0.05f, 4)) till.add(part.ghost());
        till.add(School.box("polished_blackstone", 1.3f, 0.7f, 0, 0.8f, 1.4f, 0.8f));
        School.sign(till, '1', 1.3f, 2.1f, 0, 0.18f, "yellow_concrete");
    }

    @Override
    protected float yardRadius() {
        return 13;
    }

    @Override
    protected int window() {
        return 3 * (Math.round(stage.option("lock-health")) * 8 + 55) + 160;
    }

    @Override
    protected String task() {
        return "Open the tuck shop and get inside";
    }

    @Override
    protected void work(int t, Frame f) {
        if (t >= stage.warn() && (t - stage.warn()) % gap == 0) {
            float x;
            float z;
            if (thrown++ % 2 == 0) {
                Actor p = stage.actors.get(stage.random.nextInt(stage.actors.size()));
                x = p.pos.x;
                z = p.pos.z;
            } else {
                float[] r = polar(stage.random.nextDouble() * Math.PI * 2, 2 + stage.random.nextFloat() * 8);
                x = r[0];
                z = r[1];
            }
            // The shop has a roof, so nothing lands indoors
            if (Math.hypot(x, z - INSIDE) > 3.6f) sweets.add(x, z, fit(1.1f), t + 32);
        }
        if (!open) {
            for (Actor actor : stage.actors) {
                if (stage.stacks(actor) > 0 && actor.distanceXZ(TILL_X, TILL_Z) <= 1.1f) {
                    stage.release(actor);
                    open = paid = true;
                    f.notice("Paid one gold star. Come in!", 0xFFD820);
                    break;
                }
            }
            if (locks.allBroken()) open = true;
            if (open) {
                openAt = t;
                f.sound("block.iron_door.open", 0, 1, 7, 4f, 0.8f);
                if (!paid) f.notice("Open! Everyone inside", GOOD);
            }
        }
    }

    @Override
    protected List<Hit> hazards(int t) {
        return new ArrayList<>(sweets.hits(t));
    }

    @Override
    public void onStrike(String id, Actor by) {
        locks.strike(id, now);
    }

    @Override
    protected boolean done() {
        if (!open) return false;
        for (Actor actor : stage.actors) {
            if (actor.distanceXZ(0, INSIDE) > 2.2f) return false;
        }
        return true;
    }

    @Override
    protected void show(int t, Frame f) {
        float down = sunk(t);
        f.bone(shop).at(0, -down, INSIDE);
        float up = open ? smooth((t - openAt) / 10f) : 0;
        f.bone(shutter).at(0, up * 2.9f - down, INSIDE - 2.3f).scale(1, 1 - up * 0.8f, 1);
        f.bone(till).at(TILL_X, -down, TILL_Z);
        for (int i = 0; i < 3; i++) {
            if (locks.broken("lock" + i) || open) hide(f, padlocks[i]);
            else f.bone(padlocks[i]).at(LOCKS[i][0], -down, LOCKS[i][1])
                    .rotY(Math.atan2(-LOCKS[i][0], -LOCKS[i][1]));
        }
        if (!open && running(t)) {
            locks.declare(f);
            if (t % 8 == 0) f.dust(0xFFD820, TILL_X, 0.4f, TILL_Z, 5, 0.5f, 1.3f);
        }
        if (running(t) && open && t % 4 == 0) f.warn(new Hit.Circle(0, INSIDE, 2.2f, 0, 2), 0x60FF60);
        sweets.show(t, f, "slime_ball");
        if (running(t) && t % 40 == 0) f.sound("entity.breeze.idle_air", 0, 6, 0, 3f, 0.7f);
        if (passed(t)) {
            f.notice(paid ? "Safe inside, and worth every star" : "Safe inside!", GOOD);
            if (!paid) starAll(f);
        }
    }

    @Override
    protected Coach goal(int t, Actor me) {
        if (!open) {
            if (stage.stacks(me) > 0) return Coach.run(TILL_X, TILL_Z, "Pay a star at the till");
            return locks.coach(me, "Punch the padlocks off");
        }
        int index = stage.actors.indexOf(me);
        float side = index == 0 ? 0 : index % 2 == 0 ? 1 : -1;
        return me.distanceXZ(side, INSIDE) < 0.4f ? rest("Stay in") : Coach.run(side, INSIDE, "Into the shop!");
    }
}
