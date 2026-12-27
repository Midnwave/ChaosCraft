package com.blockforge.chaoscraft.modes.fluffy.attacks.display;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.fluffy.attacks.dodge.FluffyShapes;
import com.blockforge.chaoscraft.modes.fluffy.attacks.kit.FluffyYard;

import java.util.ArrayList;
import java.util.List;

/**
 * A giant pair of craft scissors swivels round the edge and snips at you. Raised blades mean get out of
 * the wedge between them; blades laid on the floor are hopped as they close over your feet.
 */
final class CraftScissors extends FluffyYard {
    private static final float PIVOT = 9.6f;
    private static final float LENGTH = 17;

    private record Snip(int at, float x, float z, float yaw, boolean low, int pair) {}

    private Bone[] left, right, screws;
    private final List<Snip> snips = new ArrayList<>();
    private int count, every, lead, made;
    private float spread;
    private boolean cross;

    @Override
    protected float yard() {
        return 9;
    }

    @Override
    protected void make() {
        count = Math.round(stage.option("snips"));
        spread = (float) Math.toRadians(stage.option("spread"));
        cross = Math.round(stage.option("crosses")) > 0;
        lead = Math.max(32, beat(38));
        every = Math.max(lead + 6, beat(stage.option("every")));
        left = new Bone[4];
        right = new Bone[4];
        screws = new Bone[4];
        String[] handles = {"pink_concrete", "cyan_concrete", "lime_concrete", "orange_concrete"};
        for (int i = 0; i < 4; i++) {
            left[i] = blade(handles[i], 1);
            right[i] = blade(handles[i], -1);
            screws[i] = bone();
            FluffyShapes.disc(screws[i], "gold_block", 0, 0, 0, 0.55f, 0.5f);
        }
    }

    /** One half: the blade runs along +z, its finger loop behind the pivot and off to one side. */
    private Bone blade(String colour, int side) {
        Bone b = bone();
        FluffyShapes.add(b, "iron_block", 0, 0, LENGTH / 2, 0.45f, 0.45f, LENGTH);
        FluffyShapes.add(b, "white_concrete", -side * 0.24f, 0, LENGTH / 2, 0.08f, 0.5f, LENGTH - 0.6f);
        FluffyShapes.add(b, "iron_block", 0, 0, -0.9f, 0.5f, 0.5f, 1.8f);
        FluffyShapes.ring(b, colour, side * 1.0f, 0, -2.5f, 1.05f, 14, 0.5f, 0.55f);
        return b;
    }

    @Override
    protected int lead() {
        return Math.max(32, super.lead());
    }

    @Override
    public int duration() {
        return stage.warn() + count * every + 40;
    }

    private void aimSnip(int index, int at, boolean low) {
        float[] you = aim(stage.target, 0.5f);
        // From your side of the circle, so the wedge is never wider than you can get out of
        double bearing = Math.hypot(you[0], you[1]) < 1 ? stage.random.nextDouble() * Math.PI * 2
                : Math.atan2(you[0], you[1]);
        double a = bearing + (stage.random.nextDouble() - 0.5) * 1.9;
        // A raised pair may bring a second pair along the floor, crossing it
        boolean doubled = cross && !low && index % 3 == 2;
        for (int k = 0; k < (doubled ? 2 : 1); k++) {
            double b = a + k * Math.PI / 2;
            float x = sin(b) * PIVOT, z = cos(b) * PIVOT;
            float yaw = (float) Math.atan2(you[0] - x, you[1] - z);
            Snip snip = new Snip(at, x, z, yaw, low || k == 1, snips.size() % 4);
            snips.add(snip);
            // The snap cuts the whole wedge at once: high up (get out) or at the ankles (hop it)
            plan(at + (snip.low() ? 1 : 0), at + 5, new Hit.Sector(x, z, 0.5f, LENGTH, yaw - spread, yaw + spread,
                    snip.low() ? 0 : 0.3f, snip.low() ? 0.5f : 2.4f));
        }
    }

    private float open(Snip snip, int t) {
        return spread * (1 - clamp01((t - snip.at()) / 4f));
    }

    @Override
    protected void play(int t, Frame f) {
        int warn = stage.warn();
        if (made < count && t >= Math.max(1, warn + 4 + made * every - lead)) {
            aimSnip(made, Math.max(t + lead, warn + 4 + made * every), made % 3 == 1);
            made++;
        }
        Snip[] shown = new Snip[4];
        for (Snip snip : snips) {
            if (t <= snip.at() + 20) shown[snip.pair()] = snip;
        }
        for (int i = 0; i < 4; i++) {
            Snip snip = shown[i];
            if (snip == null) {
                f.bone(left[i]).hide();
                f.bone(right[i]).hide();
                f.bone(screws[i]).hide();
                continue;
            }
            float open = open(snip, t);
            float ready = smooth((t - (snip.at() - lead)) / 10f);
            float y = snip.low() ? 0.25f : 1.3f;
            float lift = (1 - ready) * 6;
            f.bone(left[i]).at(snip.x(), y + lift, snip.z()).rotY(snip.yaw() + open * ready);
            f.bone(right[i]).at(snip.x(), y + lift + 0.02f, snip.z()).rotY(snip.yaw() - open * ready);
            f.bone(screws[i]).at(snip.x(), y + lift + 0.15f, snip.z());
            int before = snip.at() - t;
            if (before > 0 && before % 4 == 0) {
                f.warn(new Hit.Sector(snip.x(), snip.z(), 1, LENGTH, snip.yaw() - spread, snip.yaw() + spread,
                        0, snip.low() ? 0.5f : 2.4f), snip.low() ? 0x44DDFF : 0xFF2D55);
                for (float d = 3; d < 16; d += 2.6f) {
                    f.dust(snip.low() ? 0x44DDFF : 0xFF2D55, snip.x() + sin(snip.yaw()) * d, 0.2f,
                            snip.z() + cos(snip.yaw()) * d, 1, 0, 1.3f);
                }
            }
            if (before == lead - 2) {
                f.sound("item.armor.equip_iron", snip.x(), 1, snip.z(), 3f, snip.low() ? 0.6f : 1.4f);
                f.notice(snip.low() ? "Low blades: hop!" : "Get out of the wedge!", snip.low() ? 0x44DDFF : 0xFF2D55);
            }
            if (before == 0) f.sound("entity.sheep.shear", snip.x(), 1, snip.z(), 4f, 0.6f);
            if (t == snip.at() + 3) {
                f.sound("block.anvil.place", snip.x() + sin(snip.yaw()) * 7, 1, snip.z() + cos(snip.yaw()) * 7, 1.5f, 2f);
                for (float d = 3; d < 15; d += 2) {
                    f.particle("SWEEP_ATTACK", snip.x() + sin(snip.yaw()) * d, y, snip.z() + cos(snip.yaw()) * d, 1,
                            0.2f);
                }
            }
        }
    }
}
