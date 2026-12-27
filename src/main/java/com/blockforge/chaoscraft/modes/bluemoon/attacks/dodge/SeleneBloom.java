package com.blockforge.chaoscraft.modes.bluemoon.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

/**
 * A giant moonflower opens under you. Every other petal snaps shut upwards, or its heart bursts, or its
 * outer rim does, and the whole bloom turns between snaps. Watch which part rears.
 */
final class SeleneBloom extends ZoneScript {
    private static final float REACH = 7.8f;
    private static final int PETALS = 8, SNAP = 5;
    private static final int EVEN = 0, ODD = 1, HEART = 2, RIM = 3;

    private final Bone[] petals = new Bone[PETALS];
    private Bone heart, bud, rim;
    private int[] kind;
    private int beats, beat;

    @Override
    protected void build() {
        beats = Math.round(stage.option("snaps"));
        beat = Math.max(22, Math.round(stage.option("beat-ticks") / stage.speed()));
        kind = new int[beats];
        kind[0] = stage.random.nextInt(2);
        for (int i = 1; i < beats; i++) {
            do kind[i] = stage.random.nextInt(4);
            while (kind[i] == kind[i - 1]);
        }
        float wide = 2f * (float) Math.tan(Math.PI / PETALS);
        for (int p = 0; p < PETALS; p++) {
            petals[p] = bone();
            String skin = p % 2 == 0 ? "white_stained_glass" : "light_blue_stained_glass";
            for (int k = 0; k < 6; k++) {
                float r = 2.2f + k * 1.05f;
                float w = r * wide * (k == 5 ? 0.6f : 0.82f);
                petals[p].add(Lunar.box(skin, 0, 0.09f, r, w, 0.12f, 1.1f));
                petals[p].add(Lunar.box("sea_lantern", 0, 0.16f, r, 0.14f, 0.08f, 1.1f));
                if (k % 2 == 1) {
                    for (int e = -1; e <= 1; e += 2) {
                        petals[p].add(Lunar.box("calcite", e * w / 2, 0.22f, r, 0.14f, 0.3f, 0.5f));
                    }
                }
            }
            petals[p].add(Lunar.box("pearlescent_froglight", 0, 0.25f, REACH, 0.4f, 0.4f, 0.4f).rotY(0.78));
        }
        heart = bone();
        Lunar.ghosts(heart, Shapes.disc("moss_block", 2.6f, 0.1f, 0.06f, 5));
        bud = bone();
        for (int i = 0; i < 10; i++) {
            float a = Lunar.TAU * i / 10;
            bud.add(Lunar.box("amethyst_block", sin(a) * 0.9f, 0.9f, cos(a) * 0.9f, 0.5f, 1.9f, 0.22f).rotY(a).rotX(0.45));
            float b = a + 0.3f;
            bud.add(Lunar.box("magenta_stained_glass", sin(b) * 1.7f, 0.6f, cos(b) * 1.7f, 0.55f, 1.3f, 0.18f).rotY(b).rotX(0.8));
        }
        Lunar.orb(bud, "ochre_froglight", 0.55f, 0, 0.9f, 0);
        rim = bone();
        for (int i = 0; i < 28; i++) {
            float a = Lunar.TAU * i / 28;
            Lunar.spike(rim, "purpur_block", "end_rod", sin(a) * 6.4f, cos(a) * 6.4f, 2f, 0.55f);
        }
        rail(fence(0));
    }

    @Override
    public Fence fence(int t) {
        return Fence.circle(0, 0, REACH + 0.2f);
    }

    private int snaps(int i) {
        return stage.warn() + i * beat;
    }

    @Override
    public int duration() {
        return snaps(beats - 1) + 24;
    }

    /** How far the flower has turned when it strikes for the ith time. */
    private float turned(int i) {
        return i * Lunar.TAU / PETALS * 0.5f * (i % 4 < 2 ? 1 : -1);
    }

    private float petalAngle(int i, int p) {
        return turned(i) + Lunar.TAU * p / PETALS;
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        for (int i = 0; i < beats; i++) {
            if (t < snaps(i) || t >= snaps(i) + SNAP) continue;
            float s = Math.min(1.1f, stage.size());
            if (kind[i] == HEART) {
                hits.add(new Hit.Circle(0, 0, 3.6f * s, 0, 3));
            } else if (kind[i] == RIM) {
                hits.add(new Hit.Sector(0, 0, 4f / s, REACH + 1, -Lunar.PI, Lunar.PI, 0, 3));
            } else {
                float half = Lunar.PI / PETALS * s;
                for (int p = kind[i]; p < PETALS; p += 2) {
                    float a = petalAngle(i, p);
                    hits.add(new Hit.Sector(0, 0, 1.2f, REACH + 0.6f, a - half, a + half, 0, 3));
                }
                hits.add(new Hit.Circle(0, 0, 1.3f, 0, 3));
            }
        }
        return hits;
    }

    @Override
    protected void show(int t, Frame f) {
        int next = beats - 1;
        for (int i = 0; i < beats; i++) {
            if (t < snaps(i) + SNAP + 4) {
                next = i;
                break;
            }
        }
        float open = smooth(t / Math.max(10f, stage.warn() - 6f));
        float from = next == 0 ? 0 : turned(next - 1);
        int since = t - (next == 0 ? 0 : snaps(next - 1) + SNAP + 4);
        float spin = lerp(from, turned(next), smooth(since / 12f));
        int until = snaps(next) - t;
        // The part about to snap rears and quivers first
        float rear = until > 0 && until < 16 ? 0.16f + 0.05f * sin(t * 1.9) : 0;
        boolean up = t >= snaps(next) && t < snaps(next) + SNAP;
        for (int p = 0; p < PETALS; p++) {
            boolean mine = (kind[next] == EVEN || kind[next] == ODD) && p % 2 == kind[next];
            float lift = !mine ? 0 : up ? 1.05f : t < snaps(next) ? rear : 0;
            float a = spin + Lunar.TAU * p / PETALS;
            f.bone(petals[p]).at(0, mine ? 0.04f : 0, 0).rotY(a).rotX(-lift - (1 - open) * 1.4f);
        }
        f.bone(heart).at(0, 0, 0).rotY(spin);
        Frame.State flower = f.bone(bud).at(0, 0, 0).rotY(spin * 0.5);
        if (kind[next] == HEART && up) flower.scale(2.1f, 1.7f, 2.1f);
        else if (kind[next] == HEART && until > 0 && until < 20) flower.scale(1.1f + 0.3f * smooth(1 - until / 20f) + 0.05f * sin(t * 2));
        else if (up) flower.scale(1, 1.6f, 1);
        else flower.scale(open * 0.8f);
        Frame.State edge = f.bone(rim).at(0, 0, 0).rotY(spin);
        if (kind[next] == RIM && up) edge.scale(1, 1.6f, 1);
        else if (kind[next] == RIM && until > 0 && until < 20) edge.scale(1, 0.15f + rear, 1);
        else edge.scale(1, 0.02f, 1);

        for (int i = 0; i < beats; i++) {
            if (t == snaps(i) - 16) f.sound("block.amethyst_cluster.place", 0, 1, 0, 3f, 0.6f);
            if (t == snaps(i)) {
                f.sound("entity.evoker_fangs.attack", 0, 1, 0, 3f, 0.5f);
                f.sound("block.amethyst_block.break", 0, 1, 0, 3f, 0.5f);
                for (Hit hit : at(t)) {
                    if (hit instanceof Hit.Sector sector) {
                        float mid = (sector.from() + sector.to()) / 2;
                        for (int k = 2; k <= 7; k += 2) {
                            float a = kind[i] == RIM ? k * Lunar.TAU / 6 : mid;
                            float r = kind[i] == RIM ? 6 : k;
                            f.particle("END_ROD", sin(a) * r, 1, cos(a) * r, 8, 0.6f);
                        }
                    } else {
                        f.particle("WITCH", 0, 1, 0, 30, 1.4f);
                    }
                }
            }
        }
    }

    @Override
    protected int warningColour() {
        return Lunar.VIOLET;
    }
}
