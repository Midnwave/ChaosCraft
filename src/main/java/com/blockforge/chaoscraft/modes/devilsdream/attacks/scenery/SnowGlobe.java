package com.blockforge.chaoscraft.modes.devilsdream.attacks.scenery;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.devilsdream.attacks.display.NightHunt;

import java.util.ArrayList;
import java.util.List;

import static com.blockforge.chaoscraft.modes.devilsdream.attacks.display.Toys.*;

/**
 * You are inside the snow globe, and something is shaking it. Each shake tips the floor toward wherever
 * you are, onto the icicles. Climb to the high side, step round the sliding houses, and jump the jolt.
 */
final class SnowGlobe extends NightHunt {
    private static final float RIM = 12;
    private static final float SPIKES = 8.8f;

    private record Slide(float x, float z, float dx, float dz, int starts, int house) {}

    private final List<Slide> slides = new ArrayList<>();
    private Bone base;
    private Bone[] ribs, icicles, houses;
    private int shakes, period, first, each, sent;
    private float tilt, push;
    private int shakenAt = -200;

    @Override
    protected void build() {
        shakes = Math.round(stage.option("shakes"));
        each = Math.round(stage.option("houses"));
        push = 0.09f * stage.option("slide") * Math.min(1.25f, stage.speed());
        period = Math.max(74, ticks(96));
        first = stage.warn();

        base = bone();
        ring(base, "stripped_spruce_wood", RIM + 0.6f, 44, 1.2f, 0.8f, 0);
        ring(base, "gold_block", RIM + 0.5f, 40, 0.9f, 0.25f, 0.5f);
        ribs = bones(8);
        for (int i = 0; i < ribs.length; i++) {
            float lastX = RIM, lastY = 0.5f;
            for (int k = 1; k <= 8; k++) {
                double a = PI / 2 * k / 8.5;
                float x = RIM * cos(a), y = 0.5f + 11 * sin(a);
                beam(ribs[i], "white_stained_glass", 0, lastY, lastX, 0, y, x, 0.35f);
                lastX = x;
                lastY = y;
            }
        }
        icicles = bones(14);
        for (int i = 0; i < icicles.length; i++) {
            box(icicles[i], "packed_ice", 0, 0.5f, 0, 0.7f, 1.0f, 0.7f);
            box(icicles[i], "blue_ice", 0, 1.35f, 0, 0.42f, 0.8f, 0.42f);
            box(icicles[i], "light_blue_stained_glass", 0, 2.05f, 0, 0.2f, 0.7f, 0.2f);
        }
        houses = bones(8);
        String[] roof = {"red_concrete", "green_concrete", "blue_concrete", "purple_concrete"};
        for (int i = 0; i < houses.length; i++) {
            box(houses[i], "bricks", 0, 0.75f, 0, 1.5f, 1.5f, 1.5f);
            box(houses[i], roof[i % 4], 0, 1.75f, 0, 1.8f, 0.5f, 1.8f);
            box(houses[i], roof[i % 4], 0, 2.2f, 0, 1.1f, 0.45f, 1.8f);
            box(houses[i], "dark_oak_planks", 0, 0.45f, 0.77f, 0.4f, 0.9f, 0.05f);
            box(houses[i], "glowstone", 0.45f, 0.9f, 0.77f, 0.3f, 0.3f, 0.05f);
            box(houses[i], "snow_block", 0, 2.5f, 0, 0.7f, 0.2f, 1.9f);
        }
        hold(Fence.circle(0, 0, 11));
    }

    private int shake(int i) {
        return first + i * period;
    }

    @Override
    public int duration() {
        return shake(shakes) + 20;
    }

    private void tip(int i) {
        Actor prey = victim(i);
        tilt = Math.hypot(prey.pos.x, prey.pos.z) < 1 ? roll(0, TAU) : (float) Math.atan2(prey.pos.x, prey.pos.z);
        shakenAt = shake(i);
        threats.add(new Hit.Sector(0, 0, SPIKES, 14, tilt - 1.0f, tilt + 1.0f, 0, 3), shake(i) + 30, period - 22);
        float dx = sin(tilt), dz = cos(tilt);
        for (int h = 0; h < each; h++) {
            Actor who = victim(i + h);
            // Across the slope from whoever it is meant for, coming from the high side
            float across = who.pos.x * dz - who.pos.z * dx + (h == 0 ? 0 : (h % 2 == 0 ? -1 : 1) * roll(2.5f, 5));
            Slide slide = new Slide(dz * across - dx * 14, -dx * across - dz * 14, dx, dz, shake(i) + 30 + h * 12, sent++);
            slides.add(slide);
            for (int k = 0; k <= 56; k++) {
                float x = slide.x + dx * k * 0.5f, z = slide.z + dz * k * 0.5f;
                threats.addUnmarked(new Hit.Lane(x - dx * 0.4f, z - dz * 0.4f, x + dx * 0.4f, z + dz * 0.4f, 1.6f, 0, 3),
                        slide.starts + k, 1);
            }
        }
        // The jolt itself
        for (int k = 0; k < 24; k++) {
            threats.addUnmarked(new Hit.Ring(0, 0, 0.5f + k * 0.5f, 0.6f, -1, 0.7f), shake(i) + 26 + k, 1);
        }
    }

    @Override
    protected void run(int t, Frame f) {
        for (int i = 0; i < shakes; i++) {
            if (t == shake(i)) {
                tip(i);
                f.sound("block.glass.hit", 0, 6, 0, 5, 0.5f);
                f.sound("entity.breeze.whirl", 0, 3, 0, 5, 0.6f);
                f.notice("The globe tips: get to the high side", 0xC0E8FF);
            }
        }
        boolean on = t >= first && t < shake(shakes);
        float dx = sin(tilt), dz = cos(tilt);
        if (on) f.push(0, 0, 13, dx * push, 0, dz * push);

        float rise = smooth(t / 24f);
        float away = smooth((t - shake(shakes)) / 18f);
        float jolt = on ? Math.max(0, 1 - (t - shakenAt) / 20f) : 0;
        put(f, base, sin(t * 2.3f) * jolt * 0.3f, -2 * (1 - rise) - 2 * away, cos(t * 2.9f) * jolt * 0.3f);
        for (int i = 0; i < ribs.length; i++) {
            put(f, ribs[i], sin(t * 2.3f) * jolt * 0.3f, -12 * (1 - rise) - 12 * away, cos(t * 2.9f) * jolt * 0.3f)
                    .rotY(TAU * i / ribs.length);
        }
        for (int i = 0; i < icicles.length; i++) {
            if (!on) {
                hide(f, icicles[i]);
                continue;
            }
            double a = tilt - 1.0 + 2.0 * (i + 0.5) / icicles.length;
            float r = i % 2 == 0 ? 9.6f : 10.7f;
            float grow = smooth((t - shakenAt - 10) / 18f);
            put(f, icicles[i], sin(a) * r, -2.6f * (1 - grow), cos(a) * r).rotY(i);
        }
        if (on && t - shakenAt == 30) f.sound("block.amethyst_cluster.break", dx * 10, 1, dz * 10, 5, 0.6f);
        if (on && t % 3 == 0) {
            // Snow streaming downhill
            for (int k = 0; k < 14; k++) {
                float[] at = polar(k * 2.39996 + t * 0.05, (float) Math.sqrt((k * 13 + t) % 40 / 40f) * 10.5f);
                f.particle("SNOWFLAKE", at[0] + dx, 0.4f + (k * 7 + t) % 30 / 6f, at[1] + dz, 8, 0.8f);
            }
            for (int k = 1; k <= 5; k++) f.dust(0xFFFFFF, dx * k * 1.6f, 0.2f, dz * k * 1.6f, 2, 0.3f, 1.6f);
        }
        int since = t - shakenAt - 26;
        if (on && since >= 0 && since < 24 && since % 2 == 0) {
            float r = 0.5f + since * 0.5f;
            for (int k = 0; k < 24; k++) {
                double a = TAU * k / 24;
                f.particle("POOF", sin(a) * r, 0.2f, cos(a) * r, 2, 0.1f);
            }
            if (since == 0) f.sound("block.note_block.basedrum", 0, 0.5f, 0, 5, 0.5f);
        }
        slides.removeIf(slide -> t > slide.starts + 58);
        boolean[] used = new boolean[houses.length];
        int warned = 0;
        for (Slide slide : slides) {
            int k = t - slide.starts;
            int b = slide.house % houses.length;
            if (k < -30) continue;
            float x = slide.x + slide.dx * Math.max(4, k) * 0.5f, z = slide.z + slide.dz * Math.max(4, k) * 0.5f;
            if (k < 0) {
                x = slide.x + slide.dx * 2;
                z = slide.z + slide.dz * 2;
                if (t % 4 == 0 && warned++ < 6) {
                    f.warn(new Hit.Lane(slide.x, slide.z, slide.x + slide.dx * 28, slide.z + slide.dz * 28, 1.6f, 0, 3), 0x80C0FF);
                }
            } else {
                x = slide.x + slide.dx * k * 0.5f;
                z = slide.z + slide.dz * k * 0.5f;
                if (k % 3 == 0) f.particle("SNOWFLAKE", x - slide.dx, 0.3f, z - slide.dz, 10, 0.4f);
                if (k % 10 == 0) f.sound("block.wood.fall", x, 0.5f, z, 3, 0.5f);
            }
            used[b] = true;
            put(f, houses[b], x, 0, z).rotY(tilt).rotZ(k > 0 ? sin(k * 0.5f) * 0.12f : 0);
        }
        for (int b = 0; b < houses.length; b++) if (!used[b]) hide(f, houses[b]);
    }

    private int asked;

    /** The coach plans as if the floor stood still and the dangers slid uphill, which comes to the same. */
    @Override
    public Coach coach(int t, Actor me) {
        asked = t;
        return super.coach(t, me);
    }

    @Override
    protected List<Hit> zones(int t) {
        List<Hit> hits = threats.at(t);
        if (asked < first || asked >= shake(shakes)) return hits;
        // The shove of this very tick counts too
        float x = -sin(tilt) * push * (t - asked + 1), z = -cos(tilt) * push * (t - asked + 1);
        List<Hit> moved = new ArrayList<>(hits.size());
        for (Hit hit : hits) moved.add(shift(hit, x, z));
        return moved;
    }

    private static Hit shift(Hit hit, float x, float z) {
        if (hit instanceof Hit.Lane l) {
            return new Hit.Lane(l.x1() + x, l.z1() + z, l.x2() + x, l.z2() + z, l.width() + 0.6f, l.yMin(), l.yMax());
        }
        // The jolt ring stays where it is, only wider, so the coach still sees it sweep and jumps early
        if (hit instanceof Hit.Ring r) return new Hit.Ring(r.x(), r.z(), r.radius(), r.width() + 1.4f, r.yMin(), r.yMax());
        if (hit instanceof Hit.Sector s) {
            return new Hit.Sector(s.x() + x, s.z() + z, s.rMin(), s.rMax(), s.from(), s.to(), s.yMin(), s.yMax());
        }
        return hit;
    }

    @Override
    protected Coach wish(int t, Actor me) {
        if (t < first || t >= shake(shakes)) return Coach.NONE;
        float[] high = polar(tilt + PI, 4.5f);
        return Coach.run(high[0], high[1], "Walk uphill");
    }

    @Override
    public int immunityTicks() {
        return 18;
    }
}
