package com.blockforge.chaoscraft.modes.tutorial.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;
import org.joml.Vector3f;

/**
 * A giant umbrella wanders about the yard and only opens properly with two people under it. Get under
 * it together and walk with it, because paint rains down everywhere else.
 */
class UmbrellaBuddies extends DodgeScript {
    private Bone pole, canopy, clouds, storm;
    private final Bone[] drops = new Bone[48];
    private int downpours, every;
    private float radius, turn, x, z;

    @Override
    protected void build() {
        downpours = Math.round(stage.option("downpours"));
        every = Math.max(32, Math.round(stage.option("downpour-ticks") / stage.speed()));
        radius = stage.option("umbrella-size") * stage.size();
        turn = stage.random.nextBoolean() ? 0.011f : -0.011f;
        x = 0;
        z = 4;

        pole = bone();
        pole.add(Props.box("stripped_spruce_log", 0, 1.9f, 0, 0.24f, 3.8f, 0.24f));
        pole.add(Props.box("stripped_spruce_log[axis=x]", 0.3f, 0.15f, 0, 0.6f, 0.2f, 0.2f));
        pole.add(Props.box("stripped_spruce_log", 0.55f, 0.4f, 0, 0.2f, 0.5f, 0.2f));
        pole.add(Props.box("gold_block", 0, 4.6f, 0, 0.2f, 0.4f, 0.2f));
        canopy = bone();
        for (int i = 0; i < 12; i++) {
            double a = Math.PI * 2 * i / 12;
            String cloth = i % 2 == 0 ? "red_wool" : "white_wool";
            float wide = (float) (Math.PI * 2 * radius / 12);
            canopy.add(Props.box(cloth, cos(a) * radius * 0.3f, 4.25f, sin(a) * radius * 0.3f,
                    radius * 0.62f, 0.14f, wide * 0.55f).rotY(-a));
            Part edge = Part.box(cloth, radius * 0.8f, 3.8f, 0, radius * 0.55f, 0.14f, wide * 1.04f).ghost();
            edge.rotZ(-0.32);
            edge.rotY(-a);
            float cx = edge.center.x;
            edge.center.set(cx * cos(a), 3.8f, cx * sin(a));
            canopy.add(edge);
        }
        clouds = bone();
        storm = bone();
        for (int i = 0; i < 7; i++) {
            double a = Math.PI * 2 * i / 7;
            float cx = sin(a) * (i == 0 ? 0 : 5.5f);
            float cz = cos(a) * (i == 0 ? 0 : 5.5f);
            clouds.add(Props.box("white_wool", cx, 9, cz, 3f, 0.9f, 2.4f));
            clouds.add(Props.box("white_wool", cx + 0.9f, 9.5f, cz, 1.8f, 1.1f, 1.8f));
            storm.add(Props.box("gray_wool", cx, 9, cz, 3.1f, 1f, 2.5f));
            storm.add(Props.box("gray_wool", cx + 0.9f, 9.5f, cz, 1.9f, 1.2f, 1.9f));
        }
        String[] paint = {"light_blue_concrete", "pink_concrete", "yellow_concrete", "lime_concrete"};
        for (int i = 0; i < drops.length; i++) {
            drops[i] = bone().add(Props.box(paint[i % 4], 0, 0, 0, 0.22f, 0.5f, 0.22f));
        }
        rail(fence(0));
    }

    @Override
    public Fence fence(int t) {
        return Fence.circle(0, 0, 8);
    }

    private int pour(int i) {
        return stage.warn() + 20 + i * every;
    }

    @Override
    public int duration() {
        return pour(downpours - 1) + 30;
    }

    private boolean open() {
        int under = 0;
        for (Actor actor : stage.actors) {
            if (actor.distanceXZ(x, z) <= radius - 0.2f) under++;
        }
        return under >= Math.min(2, stage.actors.size());
    }

    @Override
    protected void frame(int t, Frame f) {
        if (t >= stage.warn()) {
            float c = cos(turn);
            float s = sin(turn);
            float nx = x * c + z * s;
            z = -x * s + z * c;
            x = nx;
        }
        float rise = smooth(t / 20f);
        boolean open = open();
        f.bone(pole).at(x, -5 * (1 - rise), z);
        f.bone(canopy).at(x, -5 * (1 - rise) + (open ? 0 : 0.6f), z).scale(open ? 1 : 0.45f, open ? 1 : 1.2f, open ? 1 : 0.45f)
                .rotY(t * 0.02);
        boolean dark = false;
        boolean pouring = false;
        for (int i = 0; i < downpours; i++) {
            int at = pour(i);
            if (t >= at - 20 && t < at + 8) dark = true;
            if (t >= at && t < at + 8) pouring = true;
            if (t == at - 20) f.sound("item.trident.thunder", x, 6, z, 1.5f, 1.6f);
            if (t == at - 8) f.sound("block.note_block.hat", x, 4, z, 3f, 1.2f);
            if (t == at) {
                f.sound("weather.rain.above", x, 2, z, 3f, 1.2f);
                f.sound("entity.generic.splash", x, 2, z, 2f, 1.3f);
            }
            if (t == at || t == at + 1) {
                Hit.Circle all = new Hit.Circle(0, 0, 14, 0, 3);
                f.hit(open ? Hit.outside(x, z, radius, 0, 3) : all);
            }
        }
        if (dark) {
            f.bone(storm).at(0, 0, 0);
            f.bone(clouds).hide();
        } else {
            f.bone(clouds).at(0, 6 * (1 - rise), 0);
            f.bone(storm).hide();
        }
        for (int i = 0; i < drops.length; i++) {
            // Spread evenly over the yard, each falling at its own moment
            float r = 8 * (float) Math.sqrt((i + 0.5f) / drops.length);
            double a = i * 2.4;
            float px = cos(a) * r;
            float pz = sin(a) * r;
            float y = 7 - (t * 0.9f + i * 1.7f) % 7;
            if (pouring && !(open && y < 4.4f && Math.hypot(px - x, pz - z) < radius)) f.bone(drops[i]).at(px, y, pz);
            else f.bone(drops[i]).hide();
        }
        if (pouring) {
            int[] colours = {0x40C0FF, 0xFF60C0, 0xFFE040, 0x70FF60};
            for (int k = 0; k < 60; k++) {
                float px = -8 + stage.random.nextFloat() * 16;
                float pz = -8 + stage.random.nextFloat() * 16;
                if (open && Math.hypot(px - x, pz - z) < radius) continue;
                f.dust(colours[k % 4], px, 0.3f + stage.random.nextFloat() * 4, pz, 2, 0.2f, 1.4f);
            }
        }
        if (dark && !pouring && t % 6 == 0) f.warn(new Hit.Circle(0, 0, 8, 0, 3), Lesson.MARK);
        if (t % 5 == 0) {
            for (int k = 0; k < 16; k++) {
                double a = Math.PI * 2 * k / 16;
                f.dust(open ? 0x60FF60 : 0xFF5050, x + cos(a) * radius, 0.1f, z + sin(a) * radius, 1, 0, 1.3f);
            }
        }
        if (t == stage.warn() - 24) f.notice("Both of you under the umbrella!", 0xFFD040);
        if (t == duration() - 14) f.sound("entity.player.levelup", 0, 1, 0, 1.5f, 1.4f);
    }

    @Override
    public Coach coach(int t, Actor me) {
        float side = me.id.equals(stage.target.id) ? -0.6f : 0.6f;
        Vector3f spot = new Vector3f(x + side, 0, z);
        return Coach.run(spot.x, spot.z, "Get under the umbrella together");
    }

    @Override
    public int immunityTicks() {
        return 12;
    }
}
