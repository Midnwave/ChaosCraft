package com.blockforge.chaoscraft.modes.fluffy.attacks.reflex;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.fluffy.attacks.dodge.FluffyShapes;

/**
 * The whole floor is a marshmallow trampoline and it flings everyone up. While you are in the air one
 * cushion appears: steer onto it, because the rest of the floor sprouts candy spikes before you land.
 */
final class MarshBounce extends Reflex {
    private Bone floor, cushion;
    private Bone[] spikes;
    private float[][] places;
    private int bounces, interval;
    private float wide, leap;
    private float[][] pads;

    @Override
    protected float yard() {
        return sized(6.5f);
    }

    @Override
    protected void make() {
        bounces = Math.round(stage.option("bounces"));
        interval = Math.max(40, beat(48));
        wide = stage.option("cushion") * size;
        leap = stage.option("leap");
        end = stage.warn() + (bounces - 1) * interval + 40;
        pads = new float[bounces][];
        floor = bone();
        FluffyShapes.disc(floor, "white_wool", 0, 0.03f, 0, yard(), 0.06f);
        FluffyShapes.ring(floor, "pink_wool", 0, 0.1f, 0, yard() * 0.66f, 20, 0.35f, 0.08f);
        FluffyShapes.ring(floor, "pink_wool", 0, 0.1f, 0, yard() * 0.33f, 12, 0.35f, 0.08f);
        cushion = bone();
        FluffyShapes.disc(cushion, "pink_wool", 0, 0.2f, 0, wide, 0.4f);
        FluffyShapes.ring(cushion, "lime_concrete", 0, 0.42f, 0, wide - 0.1f, 14, 0.2f, 0.12f);
        FluffyShapes.disc(cushion, "magenta_wool", 0, 0.45f, 0, wide * 0.45f, 0.1f);

        // Out to the very fence, so no bare floor looks safe
        int rings = 4;
        float spacing = (yard() - 0.3f) / rings;
        int count = 1;
        for (int i = 1; i <= rings; i++) count += i * 6;
        places = new float[count][];
        places[0] = new float[]{0, 0};
        int n = 1;
        for (int i = 1; i <= rings; i++) {
            for (int j = 0; j < i * 6; j++) {
                double a = Math.PI * 2 * j / (i * 6);
                places[n++] = new float[]{sin(a) * i * spacing, cos(a) * i * spacing};
            }
        }
        spikes = new Bone[count];
        for (int i = 0; i < count; i++) {
            spikes[i] = bone();
            String colour = i % 2 == 0 ? "red_concrete" : "white_concrete";
            FluffyShapes.add(spikes[i], colour, 0, 0.3f, 0, 0.4f, 0.6f, 0.4f);
            FluffyShapes.add(spikes[i], i % 2 == 0 ? "white_concrete" : "red_concrete", 0, 0.75f, 0, 0.2f, 0.4f, 0.2f);
        }
    }

    private int launch(int k) {
        return stage.warn() + k * interval;
    }

    private void choose(int k) {
        float[] me = aim(stage.target, 0.3f);
        float most = yard() - wide - 0.4f;
        float start = stage.random.nextFloat() * (float) Math.PI * 2;
        float[] pick = null;
        for (int i = 0; i < 16 && pick == null; i++) {
            float a = start + i * (float) Math.PI / 8;
            float x = me[0] + sin(a) * leap, z = me[1] + cos(a) * leap;
            if (Math.hypot(x, z) <= most) pick = new float[]{x, z};
        }
        if (pick == null) pick = inside(-me[0], -me[1], wide + 0.4f);
        pads[k] = pick;
        plan(launch(k) + 22, launch(k) + 32,
                new Hit.Sector(pick[0], pick[1], wide, 40, (float) -Math.PI, (float) Math.PI, 0, 0.6f));
    }

    @Override
    protected void play(int t, Frame f) {
        if (t == 4) f.notice("Boing! Steer onto the cushion while you're up", 0xFFC1E3);
        int k = t < stage.warn() ? -1 : Math.min(bounces - 1, (t - stage.warn()) / interval);
        int d = k < 0 ? t - stage.warn() : t - launch(k);
        int next = k < 0 ? stage.warn() : k + 1 < bounces ? launch(k + 1) : -1;
        float squash = 1;
        if (next >= 0 && next - t <= 10) {
            squash = 1 + 2.5f * (1 - (next - t) / 10f);
            if ((next - t) % 3 == 0) {
                f.sound("block.slime_block.step", 0, 0, 0, 4f, 1.6f - (next - t) / 10f);
                ring(f, 0xFF4FA0, 0, 0.25f, 0, yard() * (next - t) / 10f, 30);
            }
        }
        f.bone(floor).at(0, squash > 1 ? -0.02f * squash : 0, 0).scale(1, squash, 1);

        if (k >= 0 && d == 0) {
            choose(k);
            // Just short of three blocks high, so the landing itself costs nothing
            f.push(0, 0, yard() + 1, 0, 0.66f, 0);
            f.notice("BOING!", 0xFF4FA0);
            f.sound("block.slime_block.fall", 0, 0, 0, 4f, 0.6f);
            f.sound("entity.slime.jump", 0, 0, 0, 4f, 0.7f);
            f.particle("CLOUD", 0, 0.3f, 0, 80, yard() * 0.6f);
        }
        float[] pad = k < 0 ? null : pads[k];
        Frame.State seat = f.bone(cushion).hide();
        if (pad != null && d >= 0 && d < 35) {
            seat.visible = true;
            seat.at(pad[0], d < 4 ? (4 - d) * 0.5f : 0, pad[1]);
            if (t % 3 == 0) {
                ring(f, 0x50FF70, pad[0], 0.5f, pad[1], wide, 18);
                f.particle("HAPPY_VILLAGER", pad[0], 1.2f, pad[1], 4, 0.4f);
            }
            if (d == 1) f.sound("block.note_block.chime", pad[0], 1, pad[1], 4f, 1.4f);
        }
        for (int i = 0; i < spikes.length; i++) {
            float x = places[i][0], z = places[i][1];
            boolean up = pad != null && d >= 19 && d < 34 && Math.hypot(x - pad[0], z - pad[1]) > wide + 0.3f;
            Frame.State spike = f.bone(spikes[i]).hide();
            spike.visible = up;
            if (up) spike.at(x, d < 22 ? (d - 22) * 0.3f : d > 31 ? (31 - d) * 0.35f : 0, z);
        }
        if (k >= 0 && d == 21) {
            f.sound("block.bamboo.place", 0, 0, 0, 4f, 0.7f);
            f.sound("entity.arrow.hit", 0, 0, 0, 3f, 0.7f);
        }
    }

    @Override
    public Coach coach(int t, Actor me) {
        int k = Math.floorDiv(t - stage.warn(), interval);
        if (k < 0 || k >= bounces || pads[k] == null || t - launch(k) > 33) return Coach.NONE;
        return Coach.run(pads[k][0], pads[k][1], "Onto the cushion!");
    }
}
