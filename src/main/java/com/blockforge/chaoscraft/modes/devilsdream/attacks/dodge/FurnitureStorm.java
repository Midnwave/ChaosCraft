package com.blockforge.chaoscraft.modes.devilsdream.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

/**
 * The whole bedroom is flying round in circles. Grandfather clocks scythe along the floor (jump),
 * chandeliers swing at head height (sneak), and wardrobes are too big for either (step round them).
 */
final class FurnitureStorm extends DreamScript {
    private static final float YARD = 9;

    private record Orbit(float radius, float angle, float speed) {
        float at(int t) {
            return angle + speed * t;
        }
    }

    private Bone[] clocks, lamps, robes, chairs;
    private Orbit[] low, high, tall, loose;
    private int first, end;

    @Override
    protected void build() {
        first = stage.warn();
        end = first + Math.round(stage.option("active-ticks"));
        float pace = Math.max(0.9f, Math.min(1.4f, stage.speed()));
        int way = stage.random.nextBoolean() ? 1 : -1;
        float start = roll(0, TAU);
        low = new Orbit[]{new Orbit(0, start, way * 0.072f * pace), new Orbit(0, start + PI, way * 0.072f * pace)};
        high = new Orbit[]{
                new Orbit(0.9f, roll(0, TAU), 0.03f * pace),
                new Orbit(4.4f, roll(0, TAU), -0.028f * pace),
                new Orbit(7.4f, roll(0, TAU), 0.022f * pace)};
        tall = java.util.Arrays.copyOf(new Orbit[]{
                new Orbit(3.0f, start + 1.6f, -way * 0.022f * pace),
                new Orbit(5.8f, start + 3.7f, -way * 0.018f * pace),
                new Orbit(8.2f, start + 5.2f, -way * 0.015f * pace)}, Math.round(stage.option("wardrobes")));
        loose = new Orbit[8];
        for (int i = 0; i < loose.length; i++) {
            loose[i] = new Orbit(roll(10, 13), roll(0, TAU), way * roll(0.02f, 0.05f));
        }

        clocks = bones(low.length);
        for (Bone clock : clocks) {
            // A long-case clock on its side, stretched from near the middle to past the edge
            for (int i = 0; i < 6; i++) {
                float r = 3.1f + i * 1.25f;
                Dream.box(clock, i % 2 == 0 ? "dark_oak_planks" : "stripped_dark_oak_log", 0, 0.27f, r, 0.45f, 0.45f, 1.3f);
                Dream.box(clock, "gold_block", 0, 0.52f, r, 0.12f, 0.06f, 0.9f);
            }
            Dream.box(clock, "smooth_quartz", 0, 0.3f, 9.7f, 1.1f, 0.5f, 1.1f);
            Dream.box(clock, "black_concrete", 0, 0.57f, 9.7f, 0.1f, 0.04f, 0.8f);
        }
        lamps = bones(high.length);
        float s = stage.size();
        for (Bone lamp : lamps) {
            Dream.ring(lamp, "gold_block", 1.1f * s, 16, 0.16f, 0.16f, 1.85f);
            Dream.ring(lamp, "iron_block", 0.6f * s, 10, 0.1f, 0.1f, 2.15f);
            for (int i = 0; i < 6; i++) {
                double a = TAU * i / 6;
                Dream.box(lamp, "bone_block", sin(a) * 1.1f * s, 2.08f, cos(a) * 1.1f * s, 0.12f, 0.34f, 0.12f);
                Dream.box(lamp, "shroomlight", sin(a) * 1.1f * s, 2.34f, cos(a) * 1.1f * s, 0.13f, 0.18f, 0.13f);
            }
            Dream.box(lamp, "iron_chain[axis=y]", 0, 3.6f, 0, 0.5f, 2.6f, 0.5f);
        }
        robes = bones(tall.length);
        for (Bone robe : robes) {
            Dream.box(robe, "crimson_planks", 0, 1.5f, 0, 1.6f * s, 2.8f, 1.1f * s);
            Dream.box(robe, "crimson_hyphae", 0, 3.0f, 0, 1.85f * s, 0.25f, 1.3f * s);
            for (int side = -1; side <= 1; side += 2) {
                Dream.box(robe, "stripped_crimson_stem", side * 0.38f * s, 1.55f, -0.57f * s, 0.62f * s, 2.3f, 0.08f);
                Dream.box(robe, "gold_block", side * 0.1f, 1.5f, -0.64f * s, 0.1f, 0.3f, 0.08f);
                Dream.box(robe, "polished_blackstone", side * 0.65f * s, 0.12f, 0, 0.25f, 0.24f, 1.1f * s);
            }
        }
        chairs = bones(loose.length);
        for (Bone chair : chairs) {
            Dream.box(chair, "spruce_planks", 0, 0, 0, 0.9f, 0.14f, 0.9f);
            Dream.box(chair, "spruce_planks", 0, 0.6f, 0.4f, 0.9f, 1.1f, 0.12f);
            for (int x = -1; x <= 1; x += 2) {
                for (int z = -1; z <= 1; z += 2) Dream.box(chair, "spruce_log", x * 0.36f, -0.4f, z * 0.36f, 0.14f, 0.7f, 0.14f);
            }
        }
        hold(Fence.circle(0, 0, YARD));
    }

    @Override
    public int duration() {
        return end + 16;
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>(8);
        if (t >= end) return hits;
        float s = stage.size();
        for (Orbit clock : low) {
            float a = clock.at(t);
            hits.add(new Hit.Lane(sin(a) * 2.6f, cos(a) * 2.6f, sin(a) * 10, cos(a) * 10, 0.4f, 0, 0.55f));
        }
        for (Orbit lamp : high) {
            float[] at = polar(lamp.at(t), lamp.radius());
            hits.add(new Hit.Circle(at[0], at[1], 1.2f * s, 1.65f, 2.4f));
        }
        for (Orbit robe : tall) {
            float[] at = polar(robe.at(t), robe.radius());
            hits.add(new Hit.Circle(at[0], at[1], 0.85f * s, 0, 3));
        }
        return hits;
    }

    @Override
    protected void show(int t, Frame f) {
        float rise = smooth(t / (float) Math.max(12, first));
        float away = t < end ? 0 : smooth((t - end) / 14f);
        float lift = 8 * (1 - rise) + 10 * away;
        for (int i = 0; i < clocks.length; i++) put(f, clocks[i], 0, lift, 0).rotY(low[i].at(t));
        for (int i = 0; i < lamps.length; i++) {
            float[] at = polar(high[i].at(t), high[i].radius());
            put(f, lamps[i], at[0], lift, at[1]).rotY(t * 0.08);
            if (t % 5 == 0) f.particle("SMALL_FLAME", at[0], 2.4f + lift, at[1], 4, 0.8f);
        }
        for (int i = 0; i < robes.length; i++) {
            float[] at = polar(tall[i].at(t), tall[i].radius());
            put(f, robes[i], at[0], lift, at[1]).rotY(tall[i].at(t)).rotZ(sin(t * 0.13 + i) * 0.07);
        }
        for (int i = 0; i < chairs.length; i++) {
            float[] at = polar(loose[i].at(t), loose[i].radius());
            put(f, chairs[i], at[0], 2.5f + 1.5f * sin(t * 0.05 + i) + lift, at[1])
                    .rotY(t * 0.11 + i).rotX(t * 0.07 + i);
        }
        if (t % 16 == 0) f.sound("item.elytra.flying", 0, 4, 0, 1.5f, 0.6f);
        if (t == 0) f.sound("entity.ghast.scream", 0, 6, 0, 3, 0.5f);
        if (t == 4) f.notice("Jump the clocks, duck the chandeliers, walk round the wardrobes", 0xC9824A);
        if (t >= first && t % 3 == 0) {
            float a = roll(0, TAU), r = roll(2, YARD);
            f.particle("DUST_PLUME", sin(a) * r, 0.3f, cos(a) * r, 2, 0.3f);
        }
    }

    @Override
    public Coach coach(int t, Actor me) {
        return steer(t, me, "Mind the furniture");
    }

    @Override
    public int immunityTicks() {
        return 14;
    }
}
