package com.blockforge.chaoscraft.modes.fluffy.attacks.reflex;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.fluffy.attacks.dodge.FluffyShapes;
import org.joml.Vector3f;

/**
 * A toy camera hops round the yard taking your picture. "Say cheese": turn your back before the flash.
 * "Watch the birdie": look straight at it. In between it spits photos along the floor to side-step.
 */
final class SayCheese extends Reflex {
    private Bone camera, legs, bulb;
    private Bone[] photos;
    private int snaps, count, slot, perPhoto;
    private float film;
    private boolean[] birdie;
    private float[] perches;
    private float[][] lanes;
    private int[] flies;

    @Override
    protected float yard() {
        return sized(5.5f);
    }

    @Override
    protected void make() {
        snaps = Math.round(stage.option("snaps"));
        count = Math.max(22, beat(stage.option("countdown")));
        perPhoto = Math.round(stage.option("photos"));
        film = 1.4f * size;
        slot = count + 20;
        end = stage.warn() + snaps * slot + 16;
        birdie = new boolean[snaps];
        perches = new float[snaps];
        float share = stage.option("birdie-percent") / 100;
        perches[0] = stage.random.nextFloat() * 0.8f - 0.4f;
        for (int k = 1; k < snaps; k++) {
            perches[k] = perches[k - 1] + (stage.random.nextBoolean() ? 1 : -1) * (1.6f + 1.4f * stage.random.nextFloat());
            birdie[k] = stage.random.nextFloat() < share;
        }
        for (int k = 0; k < snaps; k++) {
            float[] at = perch(k);
            int flash = flash(k);
            Hit look = birdie[k] ? new Hit.Unseen(at[0], at[1], 0, 0, yard() + 3)
                    : new Hit.Stare(at[0], at[1], 0, 0, yard() + 3);
            dangers.add(flash, flash + 6, look);
        }
        lanes = new float[snaps * Math.max(1, perPhoto)][];
        flies = new int[lanes.length];

        camera = bone();
        FluffyShapes.add(camera, "black_concrete", 0, 0, 0, 2.6f, 1.8f, 1.3f);
        FluffyShapes.add(camera, "pink_concrete", 0, -0.55f, 0.02f, 2.64f, 0.45f, 1.34f);
        FluffyShapes.ring(camera, "iron_block", 0, 0, 0.85f, 0.01f, 4, 0.1f, 0.1f);
        FluffyShapes.at(camera, FluffyShapes.turnX(Shapes.ring("iron_block", 0.62f, 12, 0.3f, 0.3f, 0), Math.PI / 2),
                0, 0.05f, 0.75f);
        FluffyShapes.ball(camera, "light_blue_stained_glass", 0, 0.05f, 0.75f, 0.42f);
        FluffyShapes.add(camera, "red_concrete", -0.85f, 1.02f, 0, 0.4f, 0.22f, 0.4f);
        legs = bone();
        for (int i = 0; i < 3; i++) {
            double a = Math.PI * 2 * i / 3 + Math.PI;
            legs.add(Shapes.beam("stripped_spruce_log", new Vector3f(0, 1.5f, 0),
                    new Vector3f(sin(a) * 1.1f, 0, cos(a) * 1.1f), 0.18f).ghost());
        }
        bulb = bone();
        FluffyShapes.add(bulb, "glowstone", 0, 0, 0, 0.7f, 0.55f, 0.45f);
        photos = new Bone[3];
        for (int i = 0; i < photos.length; i++) {
            photos[i] = bone();
            FluffyShapes.add(photos[i], "white_concrete", 0, 0, 0, film, 0.12f, film * 1.15f);
            FluffyShapes.add(photos[i], "light_blue_concrete", 0, 0.08f, 0.12f, film * 0.8f, 0.04f, film * 0.75f);
            FluffyShapes.add(photos[i], "yellow_concrete", 0.2f, 0.11f, 0.3f, film * 0.2f, 0.03f, film * 0.2f);
        }
    }

    private float[] perch(int k) {
        float far = yard() + 1.6f;
        return new float[]{sin(perches[k]) * far, cos(perches[k]) * far};
    }

    private int flash(int k) {
        return stage.warn() + k * slot + count;
    }

    @Override
    protected void play(int t, Frame f) {
        if (t == 4) f.notice("Say cheese: look away. Watch the birdie: look!", 0xFFE66D);
        int k = Math.max(0, Math.min(snaps - 1, (t - stage.warn()) / slot));
        int d = t - stage.warn() - k * slot;
        float[] at = perch(k);
        float x = at[0], z = at[1], y = -5 * (1 - smooth(t / 16f));
        if (k > 0 && d < 9) {
            float[] before = perch(k - 1);
            float p = smooth(d / 9f);
            x = lerp(before[0], x, p);
            z = lerp(before[1], z, p);
            y = sin(Math.PI * p) * 2;
            if (d == 8) f.sound("block.wood.place", x, 1, z, 4f, 0.6f);
        }
        float yaw = heading(-x, -z);
        f.bone(legs).at(x, y, z).rotY(yaw);
        f.bone(camera).at(x, y + 2.35f, z).rotY(yaw).rotZ(d >= count && d < count + 4 ? 0.12 : 0);
        boolean flashing = t >= stage.warn() && d >= count && d < count + 6;
        boolean counting = t >= stage.warn() && d >= 0 && d < count;
        f.bone(bulb).at(x, y + 3.55f, z).rotY(yaw).scale(flashing ? 2.6f : counting && d % 10 < 3 ? 1.3f : 1);

        if (counting) {
            if (d == 2) {
                f.notice(birdie[k] ? "Watch the birdie!" : "Say CHEESE!", birdie[k] ? 0x66D0FF : 0xFFE66D);
                f.sound(birdie[k] ? "entity.parrot.ambient" : "block.note_block.bell", x, 2, z, 4f, 1.3f);
            }
            if (birdie[k]) {
                f.prop("birdie", "mob:parrot", x, y + 4.0f, z, yaw, 2.2f);
                if (t % 5 == 0) f.particle("NOTE", x, y + 5.2f, z, 3, 0.6f);
            }
            int colour = birdie[k] ? 0x40B0FF : 0xFFD21F;
            if (t % 3 == 0) ring(f, colour, x, y + 2.4f, z, 1.6f + 1.4f * (1 - d / (float) count), 14);
            int step = Math.max(4, count / 4);
            if (d % step == 0 && d > 0) f.sound("block.note_block.hat", x, 2, z, 4f, 0.8f + d / (float) count);
        }
        if (t >= stage.warn() && d == count) {
            f.sound("block.dispenser.launch", x, 3, z, 4f, 1.8f);
            f.sound("entity.firework_rocket.twinkle", x, 3, z, 2f, 1.6f);
            f.particle("END_ROD", x + sin(yaw), y + 3.4f, z + cos(yaw), 80, 1.6f);
            if (birdie[k]) f.particle("NOTE", x, 4.5f, z, 10, 1f);
        }

        // Photos, printed while it counts
        for (int i = 0; i < perPhoto; i++) {
            int n = k * Math.max(1, perPhoto) + i;
            int lead = Math.max(14, beat(15));
            int lock = stage.warn() + k * slot + 8 + i * Math.max(12, (count - 6) / Math.max(1, perPhoto));
            if (t == lock) {
                // Aimed where you are heading: turning your back and running is not enough
                float[] prey = leading(stage.target, lead, 0.3f);
                float way = heading(prey[0] - at[0], prey[1] - at[1]);
                float[] to = turned(at[0], at[1], way, 0, (float) Math.hypot(prey[0] - at[0], prey[1] - at[1]) + 4);
                lanes[n] = new float[]{at[0], at[1], to[0], to[1], way};
                flies[n] = lock + lead;
                plan(flies[n], flies[n] + 3, new Hit.Lane(at[0], at[1], to[0], to[1], film * 0.9f, 0, 3));
                f.sound("item.book.page_turn", at[0], 2, at[1], 4f, 1.7f);
            }
        }
        for (int i = 0; i < photos.length; i++) {
            Frame.State photo = f.bone(photos[i]).hide();
            for (int n = i; n < lanes.length; n += photos.length) {
                if (lanes[n] == null) continue;
                int since = t - flies[n];
                if (since >= 8 || since < -16) continue;
                float[] l = lanes[n];
                if (since < 0) mark(t, f, 0xFFFFFF, new Hit.Lane(l[0], l[1], l[2], l[3], film * 0.9f, 0, 3));
                float p = since < -1 ? 0 : clamp01((since + 1) / 3f);
                float px = lerp(l[0], l[2], p), pz = lerp(l[1], l[3], p);
                photo.visible = true;
                photo.at(px, since < -1 ? 2.3f : 0.2f, pz).rotY(l[4] + (since < 0 ? 0 : since * 0.5));
                if (since == 0) {
                    f.sound("entity.player.attack.sweep", px, 0.5f, pz, 4f, 1.8f);
                    for (int s = 1; s < 10; s++) {
                        f.particle("SWEEP_ATTACK", lerp(l[0], l[2], s / 10f), 0.4f, lerp(l[1], l[3], s / 10f), 1, 0.2f);
                    }
                }
            }
        }
    }
}
