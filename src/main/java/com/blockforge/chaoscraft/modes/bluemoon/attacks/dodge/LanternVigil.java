package com.blockforge.chaoscraft.modes.bluemoon.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

/**
 * A drowned moon lantern circles you, and it must be watched. Never take your eyes off it, find it
 * again when it flickers somewhere else, and jump the rings of frost its bell draws in from the dark.
 */
final class LanternVigil extends ZoneScript {
    private static final float FAR = 7;
    private static final int GRACE = 16;
    private static final float RING_SPEED = 0.42f;

    private Bone lantern, veil, glare;
    private final Bone[] chains = new Bone[4];
    private final Bone[][] rings = new Bone[2][20];
    private int segments, segment;
    private float[] start, drift;
    private int[][] ringAt;

    @Override
    protected void build() {
        segments = Math.round(stage.option("flickers"));
        segment = Math.round(stage.option("watch-ticks"));
        start = new float[segments];
        drift = new float[segments];
        ringAt = new int[segments][2];
        float a = (stage.random.nextFloat() - 0.5f) * 1.2f;
        for (int i = 0; i < segments; i++) {
            start[i] = a;
            drift[i] = (stage.random.nextBoolean() ? 1 : -1) * (0.008f + stage.random.nextFloat() * 0.012f) * stage.speed();
            // Jumps far enough that it has to be looked for
            a += (stage.random.nextBoolean() ? 1 : -1) * (1.9f + stage.random.nextFloat() * 1.1f);
            int first = 14 + stage.random.nextInt(8);
            // Now and then the second follows as soon as a second jump is possible
            int second = stage.random.nextInt(3) == 0 ? first + 16 : first + 22 + stage.random.nextInt(5);
            ringAt[i][0] = first;
            ringAt[i][1] = second;
        }
        lantern = bone();
        Lunar.orb(lantern, "sea_lantern", 0.85f * stage.size(), 0, 0, 0);
        for (int i = 0; i < 6; i++) {
            float b = Lunar.TAU * i / 6;
            lantern.add(Lunar.box("oxidized_copper", sin(b) * 0.95f, 0, cos(b) * 0.95f, 0.16f, 1.9f, 0.16f));
        }
        Lunar.ghosts(lantern, Shapes.ring("oxidized_copper", 0.95f, 14, 0.24f, 0.24f, 1f));
        Lunar.ghosts(lantern, Shapes.ring("oxidized_copper", 0.95f, 14, 0.24f, 0.24f, -1f));
        lantern.add(Lunar.box("lantern", 0, 1.45f, 0, 0.9f, 0.9f, 0.9f));
        veil = bone();
        for (int i = 0; i < 9; i++) {
            float b = Lunar.TAU * i / 9;
            float len = 1.1f + (i % 3) * 0.55f;
            veil.add(Lunar.box("light_blue_stained_glass", sin(b) * 0.75f, -1.1f - len / 2, cos(b) * 0.75f, 0.28f, len, 0.08f).rotY(b));
            veil.add(Lunar.box("soul_lantern", sin(b) * 0.75f, -1.2f - len, cos(b) * 0.75f, 0.3f, 0.3f, 0.3f));
        }
        for (int i = 0; i < chains.length; i++) {
            chains[i] = bone();
            chains[i].add(Lunar.box("iron_chain[axis=y]", 0, 0, 0, 0.8f, 3f, 0.8f));
        }
        glare = bone();
        Lunar.ghosts(glare, Shapes.ring("redstone_block", 1.5f, 18, 0.14f, 0.14f, 0));
        for (Bone[] ring : rings) {
            for (int i = 0; i < ring.length; i++) ring[i] = Lunar.link(bone(), "packed_ice", 0.3f);
        }
        rail(fence(0));
    }

    @Override
    public Fence fence(int t) {
        return Fence.circle(0, 0, 8);
    }

    @Override
    public int duration() {
        return stage.warn() + segments * segment + 20;
    }

    private float[] lanternAt(int t) {
        int since = Math.max(0, t - stage.warn());
        int i = Math.min(segments - 1, since / segment);
        float a = start[i] + drift[i] * (since - i * segment);
        return new float[]{sin(a) * FAR, cos(a) * FAR};
    }

    /** The two frost rings of each segment, each closing in on the middle of the yard. */
    private Hit.Ring ring(int t, int which) {
        int since = t - stage.warn();
        if (since >= 0) {
            int i = since / segment;
            for (int back = i; back >= Math.max(0, i - 1); back--) {
                if (back >= segments) continue;
                int born = stage.warn() + back * segment + ringAt[back][which];
                float r = 10 - (t - born) * RING_SPEED;
                if (t >= born && r > 0) return new Hit.Ring(0, 0, r, 0.5f, 0, 0.55f);
            }
        }
        return new Hit.Ring(0, -1000, 0, 0, 0, 0);
    }

    private boolean watched(int t) {
        int since = t - stage.warn();
        return since >= 0 && since < segments * segment && since % segment >= GRACE;
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>(3);
        hits.add(ring(t, 0));
        hits.add(ring(t, 1));
        if (watched(t)) {
            float[] c = lanternAt(t);
            hits.add(new Hit.Unseen(c[0], c[1], 0, 0, 30));
        }
        return hits;
    }

    @Override
    protected void show(int t, Frame f) {
        float[] c = lanternAt(t);
        int since = t - stage.warn();
        boolean flicker = since >= 0 && since % segment < GRACE && since < segments * segment;
        float y = 2.4f + 0.3f * sin(t * 0.11);
        float grow = smooth(t / 20f);
        boolean blink = flicker && since % 4 < 2;
        Frame.State body = f.bone(lantern).at(c[0], y, c[1]).rotY(t * 0.04).scale(grow);
        Frame.State cloth = f.bone(veil).at(c[0], y, c[1]).rotY(-t * 0.03).scale(grow);
        if (blink) {
            body.hide();
            cloth.hide();
        }
        for (int i = 0; i < chains.length; i++) {
            float a = Lunar.TAU * i / 4 + t * 0.02f;
            f.bone(chains[i]).at(c[0] + sin(a) * 0.55f, y + 3.4f, c[1] + cos(a) * 0.55f).rotZ(sin(t * 0.1 + i) * 0.14);
        }
        Frame.State red = f.bone(glare).at(c[0], y, c[1]).rotY(t * 0.2);
        if (!watched(t + 6) || watched(t - 1) && since % segment > GRACE + 10) red.hide();

        for (int which = 0; which < 2; which++) {
            Hit.Ring wave = ring(t, which);
            for (int i = 0; i < 20; i++) {
                Frame.State piece = f.bone(rings[which][i]);
                if (wave == null || wave.width() == 0 || wave.radius() < 0.3f) {
                    piece.hide();
                    continue;
                }
                float a = Lunar.TAU * i / 20, b = Lunar.TAU * (i + 1) / 20;
                Lunar.stretch(piece, wave.x() + sin(a) * wave.radius(), 0.25f, wave.z() + cos(a) * wave.radius(),
                        wave.x() + sin(b) * wave.radius(), 0.25f, wave.z() + cos(b) * wave.radius());
            }
            if (wave != null && wave.width() > 0 && wave.radius() > 10 - RING_SPEED) {
                f.sound("block.bell.use", c[0], 2, c[1], 3f, 0.6f);
            }
        }
        if (since >= 0 && since < segments * segment && since % segment == 0) {
            f.sound("entity.illusioner.mirror_move", c[0], y, c[1], 3f, 0.7f);
            f.particle("REVERSE_PORTAL", c[0], y, c[1], 40, 0.8f);
            f.notice("Keep your eyes on the lantern", Lunar.FROST);
        }
        if (since >= 0 && since % segment == GRACE - 4) f.sound("block.note_block.chime", c[0], y, c[1], 3f, 0.5f);
        if (t % 3 == 0) f.particle("SOUL_FIRE_FLAME", c[0], y - 1.6f, c[1], 4, 0.5f);
    }

    @Override
    protected int warningColour() {
        return Lunar.FROST;
    }
}
