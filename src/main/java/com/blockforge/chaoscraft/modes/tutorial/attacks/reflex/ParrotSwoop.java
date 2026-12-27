package com.blockforge.chaoscraft.modes.tutorial.attacks.reflex;

import com.blockforge.chaoscraft.api.rig.*;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/**
 * The school parrots are out of their cage. Each one dives at your head: duck as it arrives. Now and
 * then one only squawks and stays high, and the last dive is two at once from both sides.
 */
class ParrotSwoop extends Drill {
    private static final float OUT = 9, PAST = 6, CAGE = 10;

    private record Swoop(int launch, double from, boolean fake, boolean pair) {}

    private final List<Swoop> swoops = new ArrayList<>();
    private Vector3f[] aims;
    private int flight;
    private float size;
    private Bone stand, cage;

    @Override
    protected void build() {
        size = stage.size();
        flight = beat(stage.option("flight-ticks"), 26);
        int count = Math.round(stage.option("swoops"));
        int gap = beat(stage.option("gap-ticks"), 24);
        float fakes = stage.option("fake-chance");
        int at = stage.warn();
        for (int i = 0; i < count; i++) {
            boolean fake = i > 0 && i < count - 1 && stage.random.nextFloat() < fakes;
            swoops.add(new Swoop(at, stage.random.nextDouble() * Math.PI * 2, fake, i == count - 1));
            at += gap;
        }
        aims = new Vector3f[count];

        stand = bone();
        stand.add(Kit.box("stripped_oak_log", 0, 0.7f, 0, 0.7f, 1.4f, 0.7f));
        stand.add(Kit.box("oak_planks", 0, 1.5f, 0, 3.2f, 0.2f, 3.2f));
        stand.add(Kit.box("oak_planks", 0, 1.49f, 0, 3.2f, 0.19f, 3.2f).rotY(Math.PI / 4));
        cage = bone();
        for (int i = 0; i < 12; i++) {
            double a = Math.PI * 2 * i / 12;
            float x = sin(a) * 1.5f, z = cos(a) * 1.5f;
            cage.add(Kit.beam("gold_block", x, 1.6f, z, x, 3.8f, z, 0.1f));
            cage.add(Kit.beam("gold_block", x, 3.8f, z, 0, 4.9f, 0, 0.1f));
        }
        for (float y : new float[]{1.65f, 3.8f}) {
            for (int i = 0; i < 12; i++) {
                double a = Math.PI * 2 * (i + 0.5) / 12;
                cage.add(Kit.box("gold_block", sin(a) * 1.48f, y, cos(a) * 1.48f, 0.82f, 0.14f, 0.14f).rotY(a));
            }
        }
        cage.add(Kit.box("stripped_dark_oak_log[axis=x]", 0, 2.6f, 0, 2.6f, 0.14f, 0.14f));
        cage.add(Kit.box("redstone_block", 0, 5.05f, 0, 0.35f, 0.35f, 0.35f));
        yard(Fence.circle(0, 0, 6));
    }

    @Override
    public int duration() {
        return swoops.getLast().launch() + flight + 20;
    }

    /** How far along its dive a swoop is, in blocks; it passes its aim at {@link #OUT}. */
    private float along(Swoop swoop, int t) {
        return (t - swoop.launch()) / (float) flight * (OUT + PAST);
    }

    private float[] place(int i, int t, double from) {
        float d = along(swoops.get(i), t) - OUT;
        float y = swoops.get(i).fake() ? 3.6f + 0.03f * d * d : 1.95f + 0.055f * d * d;
        return new float[]{aims[i].x - sin(from) * d, y, aims[i].z - cos(from) * d};
    }

    private boolean flying(int i, int t) {
        return aims[i] != null && t >= swoops.get(i).launch() && t <= swoops.get(i).launch() + flight;
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        for (int i = 0; i < swoops.size(); i++) {
            Swoop swoop = swoops.get(i);
            if (swoop.fake() || !flying(i, t) || Math.abs(along(swoop, t) - OUT) > 2.4f) continue;
            for (int k = 0; k < (swoop.pair() ? 2 : 1); k++) {
                float[] at = place(i, t, swoop.from() + Math.PI * k);
                hits.add(new Hit.Circle(at[0], at[2], 0.75f * Math.min(1.4f, size), 1.55f, 2.6f));
            }
        }
        return hits;
    }

    @Override
    protected void show(int t, Frame f) {
        countIn(t, f);
        float sink = sunk(t);
        f.bone(stand).at(0, -sink, CAGE);
        f.bone(cage).at(0, -sink, CAGE);
        for (int i = 0; i < 2; i++) {
            if (sink < 1) f.prop("perch" + i, "mob:parrot", i == 0 ? -0.6f : 0.6f, 2.68f, CAGE, (float) Math.PI, 1.2f);
        }
        if (t == stage.warn() - 30) f.notice("Duck when they dive!", 0xFFD040);
        for (int i = 0; i < swoops.size(); i++) {
            Swoop swoop = swoops.get(i);
            if (t == swoop.launch()) {
                aims[i] = heading(Math.round(flight * OUT / (OUT + PAST)));
                replan();
                f.sound(swoop.fake() ? "entity.parrot.fly" : "entity.parrot.ambient", aims[i].x, 2, aims[i].z, 3f,
                        swoop.fake() ? 1.4f : 0.8f);
            }
            if (!flying(i, t)) continue;
            for (int k = 0; k < (swoop.pair() ? 2 : 1); k++) {
                double from = swoop.from() + Math.PI * k;
                float[] at = place(i, t, from);
                f.prop("parrot" + i + "_" + k, "mob:parrot", at[0], at[1] - 0.6f, at[2], (float) (from + Math.PI),
                        2f * size);
                if (t % 3 == 0) f.particle("CHERRY_LEAVES", at[0], at[1], at[2], 2, 0.3f);
                if (!swoop.fake() && t == swoop.launch() + Math.round(flight * 0.4f)) {
                    f.sound("entity.player.attack.sweep", at[0], 2, at[2], 2f, 1.3f);
                }
                // A shadow racing over the floor shows where the dive is going
                if (!swoop.fake() && t % 4 == 0 && along(swoop, t) < OUT) {
                    Kit.line(f, 0x40D050, at[0], at[2], aims[i].x, aims[i].z, 0.15f, 6);
                }
            }
        }
        cheer(t, f);
    }

    @Override
    public int immunityTicks() {
        return 15;
    }
}
