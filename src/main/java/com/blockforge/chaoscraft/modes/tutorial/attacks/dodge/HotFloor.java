package com.blockforge.chaoscraft.modes.tutorial.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

/**
 * The floor is lava, but only for an instant at a time. A giant traffic light counts down red, amber,
 * green, and on green the whole yard glows: be in the air. Sometimes it flashes twice.
 */
class HotFloor extends Lesson {
    private static final String[] DARK = {"red_stained_glass", "orange_stained_glass", "lime_stained_glass"};
    private static final String[] LIT = {"redstone_block", "shroomlight", "verdant_froglight"};

    private final Bone[] dark = new Bone[3];
    private final Bone[] lit = new Bone[3];
    private Bone tower, lava, cool;
    private final List<Integer> flashes = new ArrayList<>();
    private final List<Integer> counts = new ArrayList<>();
    private float radius;
    private int count;

    @Override
    protected void build() {
        radius = stage.option("yard") * stage.size();
        count = beat(stage.option("count-ticks"), 8);
        int rounds = Math.round(stage.option("rounds"));
        int at = Math.max(4, stage.warn() - count * 3);
        for (int i = 0; i < rounds; i++) {
            counts.add(at);
            int flash = at + count * 3;
            flashes.add(flash);
            if (i > 0 && stage.random.nextFloat() < stage.option("double-chance")) {
                flash += 20;
                flashes.add(flash);
            }
            at = flash + 14 + stage.random.nextInt(beat(26, 14));
        }

        float z = radius + 1.6f;
        tower = bone();
        tower.add(Props.box("gray_concrete", 0, 1.6f, z, 0.6f, 3.2f, 0.6f));
        tower.add(Props.box("black_concrete", 0, 5.1f, z, 1.8f, 4.0f, 0.8f));
        tower.add(Props.box("yellow_concrete", 0, 7.2f, z, 2.1f, 0.3f, 1.1f));
        tower.add(Props.box("yellow_concrete", 0, 0.15f, z, 2f, 0.3f, 2f));
        for (int k = 0; k < 3; k++) {
            float y = 6.4f - k * 1.3f;
            dark[k] = bone().add(Props.box(DARK[k], 0, y, z - 0.45f, 1f, 1f, 0.2f));
            lit[k] = bone().add(Props.box(LIT[k], 0, y, z - 0.5f, 1.05f, 1.05f, 0.25f));
        }
        lava = bone();
        cool = bone();
        int across = (int) Math.ceil(radius / 2.2f);
        for (int ix = -across; ix < across; ix++) {
            for (int iz = -across; iz < across; iz++) {
                float cx = (ix + 0.5f) * 2.2f;
                float cz = (iz + 0.5f) * 2.2f;
                if (Math.hypot(cx, cz) > radius) continue;
                boolean checker = (ix + iz & 1) == 0;
                lava.add(Props.box(checker ? "magma_block" : "orange_stained_glass", cx, 0.12f, cz, 2.1f, 0.24f, 2.1f));
                cool.add(Props.box(checker ? "polished_blackstone" : "blackstone", cx, 0.015f, cz, 1.9f, 0.03f, 1.9f));
            }
        }
        rail(fence(0));
    }

    @Override
    public Fence fence(int t) {
        return Fence.circle(0, 0, radius);
    }

    @Override
    public int duration() {
        return flashes.getLast() + 30;
    }

    @Override
    protected List<Hit> danger(int t) {
        for (int flash : flashes) {
            if (t >= flash && t < flash + 4) return List.of(new Hit.Circle(0, 0, radius, 0, 0.5f));
        }
        return List.of();
    }

    @Override
    protected void show(int t, Frame f) {
        float rise = smooth(t / 20f);
        f.bone(tower).at(0, -8 * (1 - rise), 0);
        int light = -1;
        for (int start : counts) {
            if (t >= start && t < start + count * 3 + 6) light = Math.min(2, (t - start) / count);
            if (t == start) f.sound("block.note_block.bit", 0, 4, 0, 3f, 0.6f);
            if (t == start + count) f.sound("block.note_block.bit", 0, 4, 0, 3f, 0.9f);
            if (t == start + count * 2) f.sound("block.note_block.bit", 0, 4, 0, 3f, 1.2f);
        }
        boolean hot = false;
        for (int flash : flashes) {
            if (t >= flash && t < flash + 6) hot = true;
            if (t == flash - 10 && flashes.contains(flash - 20)) f.sound("block.note_block.bit", 0, 4, 0, 3f, 1.8f);
            if (t == flash) {
                f.sound("item.bucket.empty_lava", 0, 0, 0, 3f, 1.2f);
                f.sound("block.note_block.pling", 0, 2, 0, 3f, 1.6f);
                for (int i = 0; i < 40; i++) {
                    double a = stage.random.nextDouble() * Math.PI * 2;
                    float r = (float) Math.sqrt(stage.random.nextDouble()) * radius;
                    f.particle(i % 4 == 0 ? "LAVA" : "FLAME", cos(a) * r, 0.25f, sin(a) * r, 1, 0.3f);
                }
            }
        }
        if (hot) light = 2;
        for (int k = 0; k < 3; k++) {
            boolean on = k == light;
            Frame.State a = f.bone(lit[k]).at(0, -8 * (1 - rise), 0);
            Frame.State b = f.bone(dark[k]).at(0, -8 * (1 - rise), 0);
            if (on) b.hide();
            else a.hide();
        }
        if (hot) f.bone(lava).at(0, 0, 0);
        else hide(f, lava);
        f.bone(cool).at(0, -0.1f * (1 - rise), 0);
        if (t == duration() - 14) f.sound("entity.player.levelup", 0, 1, 0, 1.5f, 1.4f);
    }

    @Override
    public int immunityTicks() {
        return 12;
    }
}
