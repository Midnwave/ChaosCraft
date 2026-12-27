package com.blockforge.chaoscraft.modes.devilsdream.attacks.display;

import com.blockforge.chaoscraft.api.rig.*;

import static com.blockforge.chaoscraft.modes.devilsdream.attacks.display.Toys.*;

/**
 * A giant stacking toy throws its own hoops at you. Each is a ring: be in the hole or well outside it.
 * Some of them ripple along the floor after they land.
 */
final class Hoopla extends NightHunt {
    private static final float STACK = 11;
    private static final float[] SIZES = {2.1f, 2.7f, 3.3f};
    private static final String[] PAINT = {"red_concrete", "orange_concrete", "yellow_concrete", "lime_concrete",
            "light_blue_concrete", "purple_concrete"};
    private static final int SEGMENTS = 20;

    private record Throw(float x, float z, float radius, int thrown, int lands, boolean ripples) {}

    private final Throw[] live = new Throw[6];
    private Bone post;
    private Bone[] stacked;
    private Bone[][] hoops;
    private int rings, gap, rippleEvery, first, thrown;
    private float wide;

    @Override
    protected void build() {
        rings = Math.round(stage.option("rings"));
        gap = Math.max(14, ticks(stage.option("gap-ticks")));
        rippleEvery = Math.round(stage.option("ripple-every"));
        wide = Math.max(0.85f, Math.min(1.3f, stage.size()));
        first = Math.max(2, stage.warn() - lead());

        post = bone();
        disc(post, "oak_planks", 2.6f, 0.6f, 0.3f, 4);
        box(post, "stripped_oak_wood", 0, 4.2f, 0, 0.8f, 7.4f, 0.8f);
        orb(post, "red_concrete", 0, 8.4f, 0, 0.9f);
        box(post, "black_concrete", -0.28f, 8.55f, -0.8f, 0.2f, 0.3f, 0.06f);
        box(post, "black_concrete", 0.28f, 8.55f, -0.8f, 0.2f, 0.3f, 0.06f);
        box(post, "black_concrete", 0, 8.05f, -0.8f, 0.8f, 0.14f, 0.06f);
        stacked = bones(5);
        for (int i = 0; i < stacked.length; i++) {
            float r = 2.1f - i * 0.3f;
            for (int k = 0; k < 14; k++) {
                double a = TAU * k / 14;
                stacked[i].add(part(PAINT[i], sin(a) * r, 0, cos(a) * r, TAU * r / 14 * 1.15f, 0.8f, 0.8f).rotY(a));
            }
        }
        hoops = new Bone[live.length][];
        for (int i = 0; i < live.length; i++) {
            hoops[i] = bones(SEGMENTS);
            for (Bone segment : hoops[i]) box(segment, PAINT[i], 0, 0, 0, 0.85f * wide, 0.7f, 1);
        }
        hold(Fence.circle(0, 0, 9.5f));
    }

    @Override
    public int duration() {
        return first + rings * gap + lead() + 60;
    }

    @Override
    protected void run(int t, Frame f) {
        if (thrown < rings && t == first + thrown * gap) {
            Actor prey = victim(thrown);
            float r = SIZES[stage.random.nextInt(SIZES.length)] * wide;
            // Offset by its own radius, so the band of it comes down on whoever stands still
            float[] off = polar(roll(0, TAU), r);
            Throw hoop = new Throw(prey.pos.x + off[0], prey.pos.z + off[1], r, t, t + lead(),
                    thrown % rippleEvery == rippleEvery - 1);
            threats.add(new Hit.Ring(hoop.x, hoop.z, r, 0.9f * wide, 0, 2.5f), hoop.lands, 3);
            if (hoop.ripples) {
                for (int k = 0; k < 16; k++) {
                    threats.addUnmarked(new Hit.Ring(hoop.x, hoop.z, r + 0.6f + k * 0.4f, 0.5f, 0, 0.7f),
                            hoop.lands + 8 + k, 1);
                }
            }
            live[thrown % live.length] = hoop;
            thrown++;
            f.sound("entity.breeze.shoot", 0, 6, STACK, 2, 0.7f);
        }

        float rise = smooth(t / 24f);
        float sunk = -10 * (1 - rise);
        put(f, post, 0, sunk, STACK).rotZ(sin(t * 0.06f) * 0.05f);
        int left = (int) Math.ceil((rings - thrown) * stacked.length / (double) rings);
        for (int i = 0; i < stacked.length; i++) {
            Frame.State ring = put(f, stacked[i], sin(t * 0.09f + i) * 0.15f, sunk + 1.0f + i * 0.85f, STACK);
            if (i >= left) ring.hide();
        }
        for (int i = 0; i < live.length; i++) {
            Throw hoop = live[i];
            int since = hoop == null ? 1000 : t - hoop.lands;
            if (hoop == null || since > 22) {
                for (Bone segment : hoops[i]) f.bone(segment).hide();
                continue;
            }
            float flight = smooth((t - hoop.thrown) / (float) Math.max(1, hoop.lands - hoop.thrown));
            float x = lerp(0, hoop.x, flight), z = lerp(STACK, hoop.z, flight);
            float y = since >= 0 ? 0.35f - Math.max(0, since - 12) * 0.08f : lerp(6, 0.35f, flight) + sin(flight * PI) * 6;
            float r = lerp(1.2f, hoop.radius, flight);
            float length = TAU * r / SEGMENTS * 1.15f;
            float spin = since < 0 ? (t - hoop.thrown) * 0.2f : 0;
            for (int k = 0; k < SEGMENTS; k++) {
                double a = TAU * k / SEGMENTS + spin;
                put(f, hoops[i][k], x + sin(a) * r, y + (since < 0 ? sin(a + t * 0.25f) * 0.35f : 0), z + cos(a) * r)
                        .rotY(a + PI / 2).scale(1, 1, length);
            }
            if (since == 0) {
                f.sound("block.wood.fall", hoop.x, 0.5f, hoop.z, 4, 0.7f);
                f.sound("block.note_block.xylophone", hoop.x, 1, hoop.z, 3, 0.6f + i * 0.2f);
                for (int k = 0; k < 20; k++) {
                    double a = TAU * k / 20;
                    f.particle("FIREWORK", hoop.x + sin(a) * hoop.radius, 0.4f, hoop.z + cos(a) * hoop.radius, 2, 0.2f);
                }
            }
            if (hoop.ripples && since >= 8 && since < 24 && since % 2 == 0) {
                float ripple = hoop.radius + 0.6f + (since - 8) * 0.4f;
                for (int k = 0; k < 20; k++) {
                    double a = TAU * k / 20;
                    f.dust(0xFFE080, hoop.x + sin(a) * ripple, 0.2f, hoop.z + cos(a) * ripple, 1, 0, 1.3f);
                }
            }
        }
        if (t == 4) f.notice("In the hole or out of the ring", 0xFFD040);
    }

    @Override
    public int immunityTicks() {
        return 14;
    }
}
