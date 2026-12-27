package com.blockforge.chaoscraft.modes.chain.attacks.scenery;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

/**
 * Three crucibles ride a rail over the yard. Each pour lays two crossing streams of molten metal, one of
 * them through wherever you are, and they stay hot for a while. Every other pour splashes a low wave off
 * the crossing that has to be jumped.
 */
public class CruciblePour extends ZoneScript {
    private static final float YARD = 11.5f, HALF = 12, WIDTH = 1.7f;

    /** A stream: through (x, z) heading a. */
    private record Stream(float x, float z, float a, int from) {}

    private final List<Stream> streams = new ArrayList<>();
    private final Bone[] pots = new Bone[3];
    private final Bone[] pools = new Bone[4];
    private final Bone[] falls = new Bone[2];
    private Bone rail, wave;
    private int pours, gap, hot, made;

    @Override
    protected void build() {
        pours = Math.round(stage.option("pours"));
        gap = Math.round(stage.option("gap-ticks") / stage.speed());
        // The streams always cool well before the next pair lands, so there is time to leave the wedge between them
        hot = Math.max(8, Math.min(gap - 14, Math.round(stage.option("hot-ticks") / stage.speed())));
        rail = bone();
        Yard.ring(rail, "polished_blackstone", 8.5f, 44, 0.45f, 0.35f, 8.6f);
        for (int i = 0; i < 6; i++) {
            double a = Math.PI * 2 * i / 6;
            Yard.box(rail, "iron_block", sin(a) * 9.4f, 4.4f, cos(a) * 9.4f, 0.4f, 8.8f, 0.4f);
            Yard.beam(rail, "iron_block", sin(a) * 9.4f, 8.6f, cos(a) * 9.4f, sin(a) * 8.5f, 8.6f, cos(a) * 8.5f, 0.3f);
        }
        for (int i = 0; i < pots.length; i++) {
            Bone pot = pots[i] = bone();
            Yard.box(pot, "polished_blackstone", 0, -0.2f, 0, 1.2f, 0.3f, 1.2f);
            for (int side = -1; side <= 1; side += 2) {
                Yard.box(pot, "blackstone", side * 0.85f, -1.0f, 0, 0.28f, 1.4f, 1.7f);
                Yard.box(pot, "blackstone", 0, -1.0f, side * 0.85f, 1.45f, 1.4f, 0.28f);
                Yard.box(pot, "netherite_block", side * 0.9f, -0.5f, 0, 0.32f, 0.2f, 1.85f);
                Yard.chain(pot, side * 0.7f, -0.3f, 0, 0, 0.5f, 0, 0.1f);
            }
            Yard.box(pot, "blackstone", 0, -1.7f, 0, 1.6f, 0.25f, 1.6f);
            Yard.part(pot, "magma_block", 0, -0.75f, 0, 1.4f, 0.2f, 1.4f).glow(0xFF6A10);
        }
        for (int i = 0; i < pools.length; i++) {
            pools[i] = bone();
            Yard.part(pools[i], "magma_block", 0, 0.04f, 0, WIDTH * 0.72f, 0.08f, HALF * 2);
            Yard.part(pools[i], "shroomlight", 0, 0.09f, 0, WIDTH * 0.22f, 0.06f, HALF * 2);
            for (int side = -1; side <= 1; side += 2) {
                Yard.part(pools[i], "orange_concrete", side * WIDTH * 0.45f, 0.05f, 0, 0.18f, 0.08f, HALF * 2);
            }
        }
        for (int i = 0; i < falls.length; i++) {
            falls[i] = bone();
            Yard.part(falls[i], "orange_stained_glass", 0, 0.5f, 0, 0.8f, 1, 0.8f).glow(0xFF7A20);
            Yard.part(falls[i], "magma_block", 0, 0.5f, 0, 0.35f, 1, 0.35f);
        }
        wave = bone();
        Yard.ring(wave, "magma_block", 1, 36, 0.05f, 0.24f, 0.16f);
        rail(fence(0));
    }

    private int pourAt(int k) {
        return stage.warn() + 34 + k * gap;
    }

    @Override
    public int duration() {
        return pourAt(pours - 1) + Math.max(hot, 44) + 16;
    }

    @Override
    public Fence fence(int t) {
        return Fence.circle(0, 0, YARD);
    }

    @Override
    protected int lead() {
        return 30;
    }

    private Hit.Lane lane(Stream s) {
        float dx = sin(s.a()) * HALF, dz = cos(s.a()) * HALF;
        return new Hit.Lane(s.x() - dx, s.z() - dz, s.x() + dx, s.z() + dz, WIDTH * stage.size(), 0, 2);
    }

    private boolean splashes(int k) {
        return k % 2 == 1;
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        for (Stream s : streams) {
            if (t >= s.from() && t < s.from() + hot) hits.add(lane(s));
        }
        for (int k = 0; k < Math.min(pours, streams.size() / 2); k++) {
            if (!splashes(k)) continue;
            // The wave leaves the crossing once the streams have landed
            int since = t - pourAt(k) - 26;
            Stream s = streams.get(k * 2);
            float radius = 0.8f + since * (0.45f + 0.15f * stage.speed());
            if (since >= 0 && radius < 24) hits.add(new Hit.Ring(s.x(), s.z(), radius, 0.4f, 0, 0.5f));
        }
        return hits;
    }

    /** Lays the next pair of streams while there is still time to read them. */
    private void aim(int t) {
        float x = stage.target.pos.x, z = stage.target.pos.z;
        float a = stage.random.nextFloat() * 3.1416f;
        streams.add(new Stream(x, z, a, pourAt(made)));
        float b = a + 0.7f + stage.random.nextFloat() * 1.7f;
        streams.add(new Stream(x, z, b, pourAt(made) + 2));
        made++;
        replan();
    }

    @Override
    protected void show(int t, Frame f) {
        if (made < pours && t >= pourAt(made) - 32) aim(t);
        float rise = smooth(t / (stage.warn() * 0.8f));
        f.bone(rail).at(0, 6 * (1 - rise), 0);
        int k = Math.max(0, Math.min(made - 1, (t - pourAt(0) + 32) / gap));
        for (int i = 0; i < pots.length; i++) {
            double a = Math.PI * 2 * i / pots.length + t * 0.008;
            float x = sin(a) * 8.5f, z = cos(a) * 8.5f;
            float tip = 0;
            float face = (float) (a + Math.PI);
            if (i < 2 && made > 0 && k * 2 + i < streams.size()) {
                Stream s = streams.get(k * 2 + i);
                float slide = smooth((t - s.from() + 30) / 20f) * (1 - smooth((t - s.from() - 14) / 20f));
                float px = s.x() - sin(s.a()) * 6.5f, pz = s.z() - cos(s.a()) * 6.5f;
                x = lerp(x, px, slide);
                z = lerp(z, pz, slide);
                face = slide > 0.5f ? s.a() : face;
                tip = 1.15f * smooth((t - s.from() + 8) / 10f) * (1 - smooth((t - s.from() - 8) / 10f));
            }
            f.bone(pots[i]).at(x, 8.2f + 6 * (1 - rise), z).rotY(face).rotX(tip);
            if (t % 8 == i) f.particle("FLAME", x, 7.8f, z, 6, 0.6f);
            if (t % 22 == i * 7) f.prop("stoker" + i, "mob:blaze", x, 9, z, face, 0.8f);
            else f.prop("stoker" + i, "mob:blaze", x, 9, z, face, 0.8f);
        }
        int live = 0, pouring = 0;
        for (Stream s : streams) {
            int since = t - s.from();
            if (since < -8 || since >= hot + 8) continue;
            if (pouring < falls.length && since < 12) {
                float px = s.x() - sin(s.a()) * 6.5f, pz = s.z() - cos(s.a()) * 6.5f;
                float drop = smooth((since + 8) / 8f);
                f.bone(falls[pouring++]).at(px, 7.2f * (1 - drop), pz).scale(1, 7.2f * drop + 0.1f, 1);
                f.particle("LAVA", px, 0.4f, pz, 8, 0.8f);
            }
            if (since >= 0 && live < pools.length) {
                float spread = smooth(since / 4f);
                float cool = smooth((since - hot + 4) / 12f);
                f.bone(pools[live++]).at(s.x(), -0.1f * cool, s.z()).rotY(s.a()).scale(1 - cool, 1, spread);
                if (t % 4 == 0 && since < hot) {
                    for (int i = 0; i < 9; i++) {
                        float along = (stage.random.nextFloat() - 0.5f) * 20;
                        f.particle(i % 3 == 0 ? "LAVA" : "FLAME", s.x() + sin(s.a()) * along, 0.3f,
                                s.z() + cos(s.a()) * along, 2, 0.35f);
                    }
                }
                if (since == 0) {
                    f.sound("item.bucket.empty_lava", s.x(), 1, s.z(), 3f, 0.6f);
                    f.sound("block.fire.extinguish", s.x(), 1, s.z(), 2f, 0.6f);
                }
                if (since == hot) f.sound("block.lava.extinguish", s.x(), 0, s.z(), 2f, 0.8f);
            }
        }
        while (live < pools.length) f.bone(pools[live++]).hide();
        while (pouring < falls.length) f.bone(falls[pouring++]).hide();

        boolean waving = false;
        for (Hit hit : at(t)) {
            if (hit instanceof Hit.Ring ring) {
                f.bone(wave).at(ring.x(), 0, ring.z()).scale(ring.radius(), 1, ring.radius());
                waving = true;
            }
        }
        if (!waving) f.bone(wave).hide();
        for (int i = 0; i < pours; i++) {
            if (t == pourAt(i) - 28) f.sound("block.grindstone.use", 0, 8, 0, 3f, 0.6f);
            if (splashes(i) && t == pourAt(i) + 26) f.sound("entity.generic.splash", 0, 1, 0, 3f, 0.6f);
        }
        if (t % 7 == 0) f.particle("ASH", 0, 4, 0, 40, 7);
    }
}
