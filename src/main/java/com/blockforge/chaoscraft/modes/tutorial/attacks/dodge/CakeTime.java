package com.blockforge.chaoscraft.modes.tutorial.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

/**
 * Cake time! The floor round a giant birthday cake is cut into six slices. One candle lights: stand in
 * its slice, because the cake knife serves all the others.
 */
class CakeTime extends Lesson {
    private static final float Z = 4f;
    private static final float INNER = 1.8f;
    private static final float OUT = 7.5f;
    private static final int SLICES = 6;

    private Bone cake, lines, knife;
    private final Bone[] flames = new Bone[SLICES];
    private final Bone[] lit = new Bone[SLICES];
    private final Bone[] served = new Bone[SLICES];
    private int every;
    private final List<Integer> safe = new ArrayList<>();

    @Override
    protected void build() {
        every = beat(stage.option("serve-ticks"), 40);
        int count = Math.round(stage.option("servings"));
        // Counting from the slice the player stands in, so the first safe one is somewhere else
        int at = Math.floorMod(Math.round((float) (Math.atan2(stage.target.pos.x, stage.target.pos.z - Z) / (Math.PI / 3))), SLICES);
        for (int i = 0; i < count; i++) {
            int step = 1 + stage.random.nextInt(2);
            at = (at + (stage.random.nextBoolean() ? step : SLICES - step)) % SLICES;
            safe.add(at);
        }
        cake = bone();
        float[] wide = {2.4f, 1.8f, 1.2f};
        String[] sponge = {"brown_wool", "pink_wool", "white_wool"};
        for (int tier = 0; tier < 3; tier++) {
            float y = 0.45f + tier * 0.85f;
            for (Part part : Shapes.disc(sponge[tier], wide[tier] * 0.62f, 0.85f, y, 4)) {
                part.center.z += Z;
                cake.add(part.ghost());
            }
            for (Part part : Shapes.ring("white_concrete", wide[tier] * 0.66f, 14, 0.2f, 0.18f, y + 0.4f)) {
                part.center.z += Z;
                cake.add(part.ghost());
            }
        }
        cake.add(Props.box("red_concrete", 0, 3.1f, Z, 0.5f, 0.45f, 0.5f));
        lines = bone();
        for (int i = 0; i < SLICES; i++) {
            double edge = Math.PI / 3 * (i + 0.5);
            lines.add(Props.beam("white_concrete", sin(edge) * INNER, 0.04f, Z + cos(edge) * INNER,
                    sin(edge) * OUT, 0.04f, Z + cos(edge) * OUT, 0.12f));
        }
        for (int i = 0; i < SLICES; i++) {
            double a = Math.PI / 3 * i;
            float x = sin(a) * (INNER - 0.15f);
            float z = Z + cos(a) * (INNER - 0.15f);
            cake.add(Props.box(i % 2 == 0 ? "light_blue_wool" : "yellow_wool", x, 0.95f, z, 0.24f, 1.9f, 0.24f));
            flames[i] = bone().add(Props.box("shroomlight", x, 2.15f, z, 0.34f, 0.5f, 0.34f));
            lit[i] = bone();
            served[i] = bone();
            // Three wedge strips make the slice
            for (int k = -1; k <= 1; k++) {
                double b = a + k * 0.33;
                for (float r = 2.6f; r <= 6.6f; r += 2f) {
                    float chord = r * 0.34f;
                    lit[i].add(Props.box("lime_stained_glass", sin(b) * r, 0.06f, Z + cos(b) * r, chord, 0.05f, 2f).rotY(b));
                    served[i].add(Props.box((k + Math.round(r)) % 2 == 0 ? "cake" : "pink_wool",
                            sin(b) * r, 0.22f, Z + cos(b) * r, chord, 0.45f, 1.9f).rotY(b));
                }
            }
        }
        knife = bone();
        knife.add(Props.box("iron_block", 0, 0, 4.4f, 0.16f, 1.1f, 5.4f));
        knife.add(Props.box("light_gray_concrete", 0, -0.62f, 4.4f, 0.08f, 0.16f, 5.4f));
        knife.add(Props.box("dark_oak_planks", 0, 0.2f, 1.2f, 0.45f, 0.6f, 1.2f));
        rail(fence(0));
    }

    /** Walk round the cake, never through it. */
    @Override
    public Coach coach(int t, Actor me) {
        int i = 0;
        while (i < safe.size() - 1 && t >= serve(i) + 3) i++;
        if (t < (i == 0 ? 16 : serve(i - 1) + 8)) return new Coach(null, null, false, false, false, "Watch the candles");
        double want = Math.PI / 3 * safe.get(i);
        double at = Math.atan2(me.pos.x, me.pos.z - Z);
        double gap = wrap(want - at);
        double next = at + Math.max(-0.5, Math.min(0.5, gap));
        float r = Math.abs(gap) < 0.6 ? 4f : 3.4f;
        return Coach.run(sin(next) * r, Z + cos(next) * r, "Get to the slice with the lit candle");
    }

    @Override
    public Fence fence(int t) {
        return Fence.ring(0, Z, INNER, OUT);
    }

    private int serve(int i) {
        return stage.warn() + 14 + i * every;
    }

    @Override
    public int duration() {
        return serve(safe.size() - 1) + 30;
    }

    @Override
    protected List<Hit> danger(int t) {
        for (int i = 0; i < safe.size(); i++) {
            if (t < serve(i) || t >= serve(i) + 3) continue;
            float middle = (float) (Math.PI / 3 * safe.get(i));
            float half = (float) (Math.PI / 6);
            return List.of(new Hit.Sector(0, Z, INNER - 0.3f, OUT + 1, middle + half, middle + (float) Math.PI * 2 - half,
                    0, 2.2f));
        }
        return List.of();
    }

    @Override
    protected void show(int t, Frame f) {
        float rise = smooth(t / 20f);
        f.bone(cake).at(0, -4 * (1 - rise), 0);
        f.bone(lines).at(0, -0.1f * (1 - rise), 0);
        int i = 0;
        while (i < safe.size() - 1 && t >= serve(i) + 8) i++;
        int slice = safe.get(i);
        int shown = i == 0 ? 16 : serve(i - 1) + 8;
        boolean serving = t >= serve(i) && t < serve(i) + 8;
        for (int k = 0; k < SLICES; k++) {
            boolean chosen = k == slice && t >= shown;
            Frame.State flame = f.bone(flames[k]).at(0, -4 * (1 - rise), 0);
            if (!chosen) flame.hide();
            if (chosen && t < serve(i) + 8) f.bone(lit[k]).at(0, 0, 0);
            else hide(f, lit[k]);
            if (serving && k != slice) f.bone(served[k]).at(0, 0, 0);
            else hide(f, served[k]);
        }
        // The knife swings the long way round the cake, everywhere but the safe slice
        Frame.State blade = f.bone(knife);
        int into = t - serve(i) + 10;
        if (into >= 0 && into < 20) {
            double a = Math.PI / 3 * slice + Math.PI / 6 + (Math.PI * 2 - Math.PI / 3) * smooth(into / 18f);
            float height = 3.5f - 3f * smooth(into / 9f) + 3f * smooth((into - 16) / 4f);
            blade.at(0, height, Z).rotY(a);
        } else {
            blade.hide();
        }
        if (t == shown) {
            f.sound("item.flintandsteel.use", 0, 3, Z, 3f, 1f);
            f.sound("block.note_block.bell", 0, 3, Z, 3f, 0.8f + slice * 0.12f);
        }
        if (t >= shown && t < serve(i) && t % 6 == 0) {
            double a = Math.PI / 3 * slice;
            f.dust(0x60FF60, sin(a) * 4.5f, 0.4f, Z + cos(a) * 4.5f, 8, 1f, 1.5f);
        }
        if (t == serve(i) - 14) f.sound("block.note_block.hat", 0, 3, Z, 3f, 1f);
        if (t == serve(i) - 7) f.sound("block.note_block.hat", 0, 3, Z, 3f, 1.6f);
        if (t == serve(i)) {
            f.sound("entity.player.attack.sweep", 0, 1, Z, 3f, 0.5f);
            f.sound("block.slime_block.place", 0, 1, Z, 3f, 0.8f);
            for (int k = 0; k < SLICES; k++) {
                if (k == slice) continue;
                double a = Math.PI / 3 * k;
                f.particle("CLOUD", sin(a) * 4.5f, 0.6f, Z + cos(a) * 4.5f, 10, 1.3f);
                f.particle("HEART", sin(a) * 4.5f, 1.2f, Z + cos(a) * 4.5f, 1, 0.8f);
            }
        }
        if (t == 4) f.sound("block.note_block.chime", 0, 3, Z, 3f, 1f);
        if (t == duration() - 14) f.sound("entity.player.levelup", 0, 1, 0, 1.5f, 1.4f);
    }
}
