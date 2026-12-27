package com.blockforge.chaoscraft.modes.tutorial.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

/**
 * Washing lines full of wet sheets are wheeled across the yard from all sides. The sheets hang down to
 * head height, so sneak under every one.
 */
class LaundryDay extends Lesson {
    private Bone[] lines;
    private int[] starts, sides;
    private float radius, speed;

    @Override
    protected void build() {
        radius = stage.option("yard") * stage.size();
        speed = Math.max(0.18f, 0.24f * stage.speed());
        int count = Math.round(stage.option("lines"));
        int gap = beat(stage.option("gap-ticks"), 22);
        lines = new Bone[count];
        starts = new int[count];
        sides = new int[count];
        int at = stage.warn();
        int side = stage.random.nextInt(4);
        String[] cloth = {"white_wool", "pink_wool", "light_blue_wool", "white_wool", "yellow_wool"};
        for (int i = 0; i < count; i++) {
            sides[i] = side;
            side = (side + 1 + stage.random.nextInt(3)) % 4;
            starts[i] = at;
            at += gap + stage.random.nextInt(12);
            Bone line = bone();
            float reach = radius + 0.6f;
            for (int k = -1; k <= 1; k += 2) {
                line.add(Props.box("stripped_birch_log", k * reach, 1.8f, 0, 0.26f, 3.6f, 0.26f));
                line.add(Props.box("stripped_birch_log[axis=x]", k * reach, 3.5f, 0, 0.9f, 0.18f, 0.18f));
                line.add(Props.box("black_concrete", k * reach, 0.2f, 0, 0.2f, 0.4f, 0.7f));
            }
            line.add(Props.box("stripped_spruce_log[axis=x]", 0, 3.25f, 0, reach * 2, 0.08f, 0.08f));
            int sheets = (int) Math.ceil(radius * 2 / 2.1f);
            float wide = radius * 2 / sheets;
            for (int s = 0; s < sheets; s++) {
                float x = -radius + (s + 0.5f) * wide;
                line.add(Props.box(cloth[(s + i) % cloth.length], x, 2.42f, (s % 2) * 0.06f, wide * 0.94f, 1.55f, 0.07f));
                for (int p = -1; p <= 1; p += 2) {
                    line.add(Props.box("stripped_bamboo_block", x + p * wide * 0.34f, 3.26f, 0, 0.12f, 0.26f, 0.16f));
                }
            }
            lines[i] = line;
        }
        rail(fence(0));
    }

    @Override
    public Fence fence(int t) {
        return Fence.circle(0, 0, radius);
    }

    /** How far a line has come from its own side. */
    private float along(int i, int t) {
        return radius + 2f - (t - starts[i]) * speed;
    }

    private boolean out(int i, int t) {
        return t >= starts[i] && along(i, t) > -radius - 2f;
    }

    private static float yaw(int side) {
        return (float) (Math.PI / 2 * side);
    }

    @Override
    public int duration() {
        return starts[starts.length - 1] + (int) Math.ceil((radius * 2 + 4) / speed) + 14;
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        for (int i = 0; i < lines.length; i++) {
            if (!out(i, t)) continue;
            float a = yaw(sides[i]);
            float d = along(i, t);
            float x = sin(a) * d;
            float z = cos(a) * d;
            float wx = cos(a) * radius;
            float wz = -sin(a) * radius;
            hits.add(new Hit.Lane(x - wx, z - wz, x + wx, z + wz, 0.35f, 1.65f, 3.2f));
        }
        return hits;
    }

    @Override
    protected void show(int t, Frame f) {
        for (int i = 0; i < lines.length; i++) {
            Frame.State state = f.bone(lines[i]);
            float a = yaw(sides[i]);
            float d = along(i, t);
            if (!out(i, t)) {
                state.hide();
            } else {
                state.at(sin(a) * d, 0, cos(a) * d).rotY(a);
                if ((t - starts[i]) % 12 == 0) f.sound("block.wool.step", sin(a) * d, 2, cos(a) * d, 2f, 0.7f);
                if (t % 8 == 0) f.particle("SPLASH", sin(a) * d, 1.7f, cos(a) * d, 6, radius / 2);
            }
            if (t == starts[i]) {
                f.sound("item.bucket.empty", sin(a) * d, 2, cos(a) * d, 3f, 0.8f);
                f.sound("block.note_block.flute", sin(a) * d, 2, cos(a) * d, 3f, 1.2f);
            }
        }
        if (t == 4) f.sound("block.wood.place", 0, 2, radius, 3f, 0.7f);
        if (t == stage.warn() - 20) f.notice("Heads down!", 0xFFD040);
        if (t == duration() - 14) f.sound("entity.player.levelup", 0, 1, 0, 1.5f, 1.4f);
    }

    @Override
    public int immunityTicks() {
        return 14;
    }
}
