package com.blockforge.chaoscraft.modes.tutorial.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;
import org.joml.Vector3f;

import java.util.List;

/**
 * A jack-in-the-box hops about behind your back. It only dares to jump out at you when you are not
 * looking, so when it rattles, turn and watch it until it has popped.
 */
class PeekabooBox extends Lesson {
    private Bone box, lid, spring, jester;
    private int count, hop, rattle, rest;
    private float distance;
    private final Vector3f[] spots = new Vector3f[13];

    @Override
    protected void build() {
        count = Math.round(stage.option("pops"));
        hop = beat(18, 14);
        rattle = beat(stage.option("rattle-ticks"), 20);
        rest = beat(30, 22);
        distance = stage.option("distance");
        spots[0] = new Vector3f(2, 0, -distance);
        float s = stage.size();

        box = bone();
        box.add(Props.box("red_concrete", 0, 0.9f * s, 0, 1.8f * s, 1.7f * s, 1.8f * s));
        box.add(Props.box("yellow_concrete", 0, 0.9f * s, 0, 1.82f * s, 1.72f * s, 0.55f * s));
        box.add(Props.box("yellow_concrete", 0, 0.9f * s, 0, 0.55f * s, 1.72f * s, 1.82f * s));
        box.add(Props.box("blue_concrete", 0, 0.1f * s, 0, 1.95f * s, 0.2f * s, 1.95f * s));
        box.add(Props.box("iron_block", 1.1f * s, 0.9f * s, 0, 0.4f * s, 0.16f * s, 0.16f * s));
        box.add(Props.box("iron_block", 1.3f * s, 0.7f * s, 0, 0.16f * s, 0.55f * s, 0.16f * s));
        box.add(Props.box("lime_concrete", 1.45f * s, 0.48f * s, 0, 0.4f * s, 0.24f * s, 0.24f * s));
        lid = bone();
        lid.add(Props.box("blue_concrete", 0, 0.1f * s, 0.92f * s, 1.9f * s, 0.2f * s, 1.9f * s));
        lid.add(Props.box("gold_block", 0, 0.26f * s, 0.92f * s, 0.5f * s, 0.14f * s, 0.5f * s));
        spring = bone();
        for (int i = 0; i < 30; i++) {
            double a = Math.PI * 2 * i / 10;
            spring.add(Props.box("light_gray_concrete", cos(a) * 0.4f * s, i / 30f, sin(a) * 0.4f * s,
                    0.14f * s, 0.05f, 0.34f * s).rotY(-a));
        }
        // Faces +z of the bone
        jester = bone();
        jester.add(Props.box("purple_wool", 0, 0.3f * s, 0, 1.2f * s, 0.6f * s, 0.8f * s));
        jester.add(Props.box("white_concrete", 0, 1.1f * s, 0, 1.1f * s, 1.0f * s, 1.0f * s));
        for (int side = -1; side <= 1; side += 2) {
            jester.add(Props.box("black_concrete", side * 0.25f * s, 1.3f * s, 0.52f * s, 0.18f * s, 0.26f * s, 0.06f));
            jester.add(Props.box("white_wool", side * 0.9f * s, 0.55f * s, 0, 0.36f * s, 0.36f * s, 0.36f * s));
            jester.add(Props.beam("lime_wool", side * 0.3f * s, 1.6f * s, 0, side * 1.1f * s, 2.2f * s, 0, 0.34f * s));
            jester.add(Props.box("gold_block", side * 1.15f * s, 2.22f * s, 0, 0.26f * s, 0.26f * s, 0.26f * s));
        }
        jester.add(Props.box("red_concrete", 0, 1.05f * s, 0.6f * s, 0.3f * s, 0.3f * s, 0.24f * s));
        jester.add(Props.box("red_concrete", 0, 0.75f * s, 0.52f * s, 0.55f * s, 0.12f * s, 0.06f));
        jester.add(Props.box("purple_wool", 0, 1.75f * s, 0, 0.7f * s, 0.35f * s, 0.7f * s));
    }

    private int cycle() {
        return hop + rattle + rest;
    }

    private int lock(int i) {
        return Math.max(4, stage.warn() + 4 - hop - rattle) + i * cycle();
    }

    private int pop(int i) {
        return lock(i) + hop + rattle;
    }

    @Override
    public int duration() {
        return pop(count - 1) + rest + 16;
    }

    @Override
    protected List<Hit> danger(int t) {
        for (int i = 0; i < count; i++) {
            Vector3f at = spots[i + 1];
            if (at != null && t >= pop(i) && t < pop(i) + 3) {
                return List.of(new Hit.Unseen(at.x, at.z, 0, 0, 40));
            }
        }
        return List.of();
    }

    @Override
    protected void show(int t, Frame f) {
        int i = 0;
        while (i < count - 1 && t >= lock(i + 1)) i++;
        if (t == lock(i)) {
            Actor p = stage.target;
            Vector3f there = ahead(p, hop + rattle, null);
            // Over one shoulder or the other, well out of the corner of your eye
            double turn = (stage.random.nextBoolean() ? 1 : -1) * (2.0 + stage.random.nextDouble() * 1.1);
            double a = Math.atan2(p.facing.x, p.facing.z) + turn;
            spots[i + 1] = there.add(sin(a) * distance, 0, cos(a) * distance);
            replan();
            f.sound("block.note_block.banjo", spots[i + 1].x, 1, spots[i + 1].z, 3f, 1f);
        }
        Vector3f from = spots[i];
        Vector3f to = spots[i + 1] == null ? from : spots[i + 1];
        float u = smooth((t - lock(i)) / (float) hop);
        float x = lerp(from.x, to.x, u);
        float z = lerp(from.z, to.z, u);
        float y = 4 * 2f * u * (1 - u) - 4 * (1 - smooth(t / 14f));
        y -= 5 * smooth((t - pop(count - 1) - rest) / 16f);
        float yaw = (float) Math.atan2(stage.target.pos.x - x, stage.target.pos.z - z);
        int into = t - lock(i) - hop;
        float shake = into >= 0 && into < rattle ? sin(t * 2.2) * 0.07f * (into / (float) rattle) : 0;
        // How far out the jester is
        float out = 0;
        if (t >= pop(i)) out = clamp01((t - pop(i) + 1) / 3f) * (1 - smooth((t - pop(i) - 14) / 10f));
        float s = stage.size();
        f.bone(box).at(x, y, z).rotY(yaw).rotZ(shake);
        float open = out * 1.9f + (into >= 0 && into < rattle ? Math.abs(sin(t * 1.3)) * 0.18f : 0);
        float back = -0.92f * s;
        f.bone(lid).at(x + sin(yaw) * back, y + 1.75f * s, z + cos(yaw) * back).rotY(yaw).rotX(-open);
        if (out > 0.02f) {
            float height = 2.2f * out * s;
            f.bone(spring).at(x, y + 1.4f * s, z).scale(1, Math.max(0.1f, height), 1);
            f.bone(jester).at(x, y + 1.4f * s + height, z).rotY(yaw).rotZ(sin(t * 0.9) * 0.12f).scale(Math.min(1, out * 2));
        } else {
            hide(f, spring, jester);
        }
        if (into >= 0 && into < rattle && into % 5 == 0) {
            f.sound("block.note_block.hat", x, 1, z, 3f, 0.8f + into / (float) rattle);
            f.particle("NOTE", x, y + 2.4f, z, 1, 0.5f);
        }
        if (t == pop(i) - 12) f.notice("Look at the box!", 0xFFD040);
        if (t == pop(i)) {
            f.sound("entity.firework_rocket.launch", x, 2, z, 3f, 1.4f);
            f.sound("entity.villager.yes", x, 3, z, 3f, 1.6f);
            f.particle("TOTEM_OF_UNDYING", x, y + 2.5f, z, 30, 0.8f);
        }
        if (t == duration() - 14) f.sound("entity.player.levelup", 0, 1, 0, 1.5f, 1.4f);
    }
}
