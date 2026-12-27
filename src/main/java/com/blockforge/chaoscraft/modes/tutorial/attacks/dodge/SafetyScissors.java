package com.blockforge.chaoscraft.modes.tutorial.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

/**
 * A pair of giant school scissors lies down along the floor and snips shut across your pen, each time
 * from another side. Jump as the blade reaches your ankles.
 */
class SafetyScissors extends Lesson {
    private static final float AWAY = 9f;
    private static final float OPEN = 0.75f;

    private Bone first, second, screw;
    private int count, close, gap;
    private float pen;
    private float[] sides;
    private int[] snaps;

    @Override
    protected void build() {
        count = Math.round(stage.option("snips"));
        // Too slow a snip could not be jumped, so the blades never crawl
        close = Math.min(20, beat(17, 14));
        gap = beat(stage.option("gap-ticks"), 36);
        pen = stage.option("pen-size") * Math.min(1.1f, stage.size());
        sides = new float[count];
        snaps = new int[count];
        double side = 0;
        for (int i = 0; i < count; i++) {
            if (i > 0) side += (stage.random.nextBoolean() ? 1 : -1) * (Math.PI / 2 + stage.random.nextDouble() * 0.8);
            sides[i] = (float) side;
            snaps[i] = stage.warn() + i * gap;
        }
        first = blade("red_concrete", -1);
        second = blade("blue_concrete", 1);
        screw = bone();
        screw.add(Props.box("netherite_block", 0, 0.45f, 0, 0.8f, 0.4f, 0.8f));
        screw.add(Props.box("gold_block", 0, 0.7f, 0, 0.45f, 0.2f, 0.45f));
        rail(fence(0));
    }

    /** A blade pointing +z from the screw, with its finger loop behind on the other side. */
    private Bone blade(String colour, int side) {
        Bone bone = bone();
        float length = AWAY + pen + 0.8f;
        bone.add(Props.box("iron_block", 0, 0.22f, length / 2, 0.34f, 0.24f, length));
        bone.add(Props.box("light_gray_concrete", -side * 0.2f, 0.22f, length * 0.45f, 0.14f, 0.14f, length * 0.86f));
        bone.add(Props.box("iron_block", 0, 0.2f, length + 0.45f, 0.2f, 0.14f, 1f));
        bone.add(Props.beam(colour, 0, 0.22f, 0, side * 0.9f, 0.22f, -1.9f, 0.45f));
        for (int i = 0; i < 14; i++) {
            double a = Math.PI * 2 * i / 14;
            bone.add(Props.box(colour, side * 1.3f + cos(a) * 0.95f, 0.22f, -3f + sin(a) * 1.15f, 0.42f, 0.34f, 0.55f)
                    .rotY(-a));
        }
        return bone;
    }

    @Override
    public Fence fence(int t) {
        return Fence.circle(0, 0, pen);
    }

    @Override
    public int duration() {
        return snaps[count - 1] + close + 30;
    }

    /** The screw sits outside the pen, on the side this snip comes from. */
    private float[] pivot(int i) {
        return new float[]{sin(sides[i]) * AWAY, cos(sides[i]) * AWAY};
    }

    private float opening(int i, int t) {
        return OPEN * (1 - clamp01((t - snaps[i]) / (float) close));
    }

    private Hit.Lane lane(int i, float heading) {
        float[] p = pivot(i);
        float length = AWAY + pen + 0.8f;
        return new Hit.Lane(p[0], p[1], p[0] + sin(heading) * length, p[1] + cos(heading) * length, 0.35f, 0, 0.45f);
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>(2);
        for (int i = 0; i < count; i++) {
            if (t < snaps[i] || t > snaps[i] + close) continue;
            float base = sides[i] + (float) Math.PI;
            hits.add(lane(i, base + opening(i, t)));
            hits.add(lane(i, base - opening(i, t)));
        }
        return hits;
    }

    @Override
    protected void show(int t, Frame f) {
        int i = 0;
        while (i < count - 1 && t >= snaps[i] + close + 8) i++;
        float[] p = pivot(i);
        float base = sides[i] + (float) Math.PI;
        // Hangs open in the air, settles on the floor, then snips
        float down = smooth((t - (snaps[i] - 18)) / 14f);
        float lift = smooth((t - snaps[i] - close - 2) / 6f);
        float height = 3f * (1 - down) + 3f * lift;
        float open = opening(i, t);
        f.bone(first).at(p[0], height, p[1]).rotY(base + open);
        f.bone(second).at(p[0], height + 0.05f, p[1]).rotY(base - open);
        f.bone(screw).at(p[0], height, p[1]);
        if (t == snaps[i] - 18) f.sound("item.armor.equip_iron", p[0], 1, p[1], 3f, 0.7f);
        if (t == snaps[i] - 6) f.sound("block.note_block.hat", p[0], 1, p[1], 3f, 0.6f);
        if (t == snaps[i]) f.sound("entity.player.attack.sweep", 0, 0.5f, 0, 2f, 0.6f);
        if (t == snaps[i] + close) {
            f.sound("block.iron_trapdoor.close", 0, 0.5f, 0, 3f, 1.4f);
            f.particle("CRIT", 0, 0.3f, 0, 20, 1.5f);
        }
        if (t < snaps[i] && t % 4 == 0) {
            f.warn(lane(i, base), MARK);
        }
        if (t == duration() - 16) f.sound("entity.player.levelup", 0, 1, 0, 1.5f, 1.4f);
    }

    @Override
    public int immunityTicks() {
        return 14;
    }
}
