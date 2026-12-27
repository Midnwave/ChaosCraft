package com.blockforge.chaoscraft.modes.fluffy.attacks.unique;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.fluffy.attacks.dodge.FluffyShapes;
import com.blockforge.chaoscraft.modes.fluffy.attacks.kit.FluffyYard;

/**
 * Jack-in-the-boxes, because a fright cures hiccups. Each winds up and springs its bear along a line at
 * you. Be close by when it goes off, but not in the way, and the scare takes one of your hiccups.
 */
final class FrightBoxes extends FluffyYard {
    private static final float SCARE = 3.8f;

    private Bone[] boxes, lids;
    private Bone head, spring;
    private float[][] at;
    private int count, pops, every, popped, current = -1, windAt, lockAt = -1, fireAt = -100;
    private float yaw;

    @Override
    protected float yard() {
        return 10;
    }

    @Override
    public int duration() {
        return stage.warn() + Math.round(stage.option("pops")) * gap() + 50;
    }

    private int gap() {
        return Math.max(34, beat(stage.option("every")));
    }

    @Override
    protected void make() {
        count = Math.round(stage.option("boxes"));
        pops = Math.round(stage.option("pops"));
        every = gap();
        at = new float[count][];
        boxes = new Bone[count];
        lids = new Bone[count];
        float turn = stage.random.nextFloat() * 6.28f;
        String[] colours = {"red_concrete", "light_blue_concrete", "lime_concrete", "orange_concrete", "purple_concrete"};
        for (int i = 0; i < count; i++) {
            float a = turn + i * 6.2832f / count;
            at[i] = new float[]{sin(a) * 6, cos(a) * 6};
            boxes[i] = bone();
            FluffyShapes.add(boxes[i], colours[i % colours.length], 0, 0.8f, 0, 1.6f, 1.6f, 1.6f);
            FluffyShapes.add(boxes[i], "yellow_concrete", 0, 0.8f, 0, 1.66f, 0.3f, 1.66f);
            FluffyShapes.add(boxes[i], "white_concrete", 0, 0.8f, 0, 0.3f, 1.66f, 1.66f);
            FluffyShapes.add(boxes[i], "gold_block", 0.95f, 0.8f, 0, 0.3f, 0.12f, 0.12f);
            FluffyShapes.add(boxes[i], "gold_block", 1.15f, 0.65f, 0, 0.12f, 0.4f, 0.12f);
            lids[i] = bone();
            FluffyShapes.add(lids[i], colours[i % colours.length], 0, 0.1f, 0.85f, 1.75f, 0.2f, 1.75f);
        }
        head = bone();
        FluffyShapes.teddyHead(head, 0, 0.85f * size, "brown_wool", "white_terracotta");
        spring = bone();
        for (int i = 0; i < 10; i++) {
            spring.add(FluffyShapes.box("iron_block", i % 2 == 0 ? 0.18f : -0.18f, 0, (i + 0.5f) / 10, 0.5f, 0.18f, 0.06f));
        }
    }

    @Override
    protected void play(int t, Frame f) {
        float rise = smooth(t / 14f);
        if (popped < pops && t >= stage.warn() - 14 && t >= windAt) {
            windAt = t + every;
            popped++;
            current = current < 0 ? stage.random.nextInt(count) : (current + 1 + stage.random.nextInt(count - 1)) % count;
            lockAt = t + Math.max(8, beat(12));
        }
        if (t == lockAt) {
            float[] box = at[current];
            Actor who = Hics.fullest(stage);
            yaw = (float) Math.atan2(who.pos.x - box[0], who.pos.z - box[1]);
            fireAt = t + Math.max(16, beat(22));
            float x2 = box[0] + sin(yaw) * 14, z2 = box[1] + cos(yaw) * 14;
            plan(fireAt, fireAt + 5, new Hit.Lane(box[0], box[1], x2, z2, 1.6f * size, 0, 3));
            if (popped % 2 == 0) {
                // The lid comes down with a thump
                int start = fireAt + 10;
                float grow = Hics.ripple(0.3f, stage.speed());
                plan(start, start + (int) (8 / grow),
                        tick -> new Hit.Ring(box[0], box[1], 1.2f + (tick - start) * grow, 0.6f, 0, 0.7f));
            }
        }
        for (int i = 0; i < count; i++) {
            boolean winding = i == current && t < fireAt;
            boolean open = i == current && t >= fireAt && t < fireAt + 16;
            float shake = winding ? sin(t * 2.2) * 0.12f : 0;
            f.bone(boxes[i]).at(at[i][0] + shake, -2 * (1 - rise), at[i][1]).rotY(open ? yaw : 0);
            f.bone(lids[i]).at(at[i][0] + shake - (open ? sin(yaw) * 0.85f : 0), 1.6f - 2 * (1 - rise),
                    at[i][1] - 0.85f - (open ? cos(yaw) * 0.85f - 0.85f : 0))
                    .rotY(open ? yaw : 0).rotX(open ? -2.0 : 0);
            if (winding && t % 4 == 0) {
                f.sound("block.note_block.pling", at[i][0], 2, at[i][1], 3f, 0.7f + (t % 24) / 30f);
                f.particle("NOTE", at[i][0], 2.4f, at[i][1], 2, 0.4f);
            }
            // How close you have to be to feel the fright
            if (winding && t % 4 == 0) {
                for (int n = 0; n < 20; n++) {
                    double a = Math.PI * 2 * n / 20;
                    f.dust(0x9FE8FF, at[i][0] + sin(a) * SCARE, 0.15f, at[i][1] + cos(a) * SCARE, 1, 0, 1f);
                }
            }
        }
        int since = t - fireAt;
        Frame.State bear = f.bone(head);
        Frame.State coil = f.bone(spring);
        if (current < 0 || since < 0 || since > 14) {
            bear.hide();
            coil.hide();
        } else {
            float[] box = at[current];
            float reach = 14 * (since < 5 ? (since + 1) / 5f : since < 9 ? 1 : Math.max(0.05f, (14 - since) / 5f));
            bear.at(box[0] + sin(yaw) * reach, 1.3f, box[1] + cos(yaw) * reach).rotY(yaw).rotZ(since * 0.3);
            coil.at(box[0], 1.2f, box[1]).rotY(yaw).scale(1, 1, reach);
            if (since == 0) {
                f.sound("entity.firework_rocket.blast", box[0], 2, box[1], 3f, 1.4f);
                f.sound("entity.fox.screech", box[0], 2, box[1], 3f, 1.6f);
                FluffyShapes.confetti(f, box[0], 2.5f, box[1], 1.2f, 16);
                for (Actor actor : stage.actors) {
                    float dx = actor.pos.x - box[0], dz = actor.pos.z - box[1];
                    boolean inLine = dx * sin(yaw) + dz * cos(yaw) > 0
                            && Math.abs(dx * cos(yaw) - dz * sin(yaw)) <= 0.8f * size + 0.35f;
                    if (!inLine && Math.hypot(dx, dz) <= SCARE) {
                        stage.release(actor);
                        f.particle("HEART", actor.pos.x, 2.3f, actor.pos.z, 3, 0.3f);
                    }
                }
            }
        }
    }

    @Override
    public Coach coach(int t, Actor me) {
        return rehearse(t, me);
    }
}
