package com.blockforge.chaoscraft.modes.tutorial.attacks.reflex;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.tutorial.attacks.display.Toy;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/**
 * Story-time chairs pop up in a circle round you and shuffle inward, with one seat missing. Slip out
 * through the gap before the circle closes; another one forms round wherever you go.
 */
class CircleTime extends Drill {
    private static final int CHAIRS = 16, SIT = 30;

    private final Bone[] chairs = new Bone[CHAIRS];
    private Vector3f[] centres;
    private double[] gaps;
    private int close, cycle;
    private float half, wide;

    @Override
    protected void build() {
        int rings = Math.round(stage.option("rings"));
        close = beat(stage.option("close-ticks"), 46);
        cycle = SIT + close + 8;
        half = (float) Math.toRadians(stage.option("gap-degrees")) / 2;
        wide = 5 * Math.max(0.9f, Math.min(1.3f, stage.size()));
        centres = new Vector3f[rings];
        gaps = new double[rings];
        for (int i = 0; i < rings; i++) gaps[i] = stage.random.nextDouble() * Math.PI * 2;
        for (int k = 0; k < CHAIRS; k++) {
            Bone chair = bone();
            String colour = Toy.BRIGHT[k % Toy.BRIGHT.length];
            for (int x = -1; x <= 1; x += 2) {
                for (int z = -1; z <= 1; z += 2) {
                    chair.add(Kit.box("stripped_oak_log", x * 0.24f, 0.26f, z * 0.24f, 0.11f, 0.52f, 0.11f));
                }
                chair.add(Kit.box("stripped_oak_log", x * 0.24f, 0.88f, 0.26f, 0.11f, 0.7f, 0.11f));
            }
            chair.add(Kit.box(colour, 0, 0.56f, 0, 0.66f, 0.12f, 0.66f));
            chair.add(Kit.box(colour, 0, 1.08f, 0.26f, 0.66f, 0.34f, 0.1f));
            chairs[k] = chair;
        }
    }

    private int born(int i) {
        return stage.warn() - 10 + i * cycle;
    }

    private float radius(int i, int t) {
        return lerp(wide, 0.35f, clamp01((t - born(i) - SIT) / (float) close));
    }

    @Override
    public int duration() {
        return born(centres.length - 1) + SIT + close + 24;
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        for (int i = 0; i < centres.length; i++) {
            Vector3f c = centres[i];
            if (c == null) continue;
            int moving = t - born(i) - SIT;
            if (moving >= 0 && moving < close) {
                float r = radius(i, t);
                hits.add(new Hit.Sector(c.x, c.z, Math.max(0, r - 0.35f), r + 0.35f, (float) gaps[i] + half,
                        (float) gaps[i] + Kit.TURN - half, 0, 1.4f));
            } else if (moving >= close && moving < close + 3) {
                hits.add(new Hit.Circle(c.x, c.z, 0.8f, 0, 1.4f));
            }
        }
        return hits;
    }

    @Override
    protected void show(int t, Frame f) {
        countIn(t, f);
        for (Bone chair : chairs) hide(f, chair);
        for (int i = 0; i < centres.length; i++) {
            int age = t - born(i);
            if (age == 0) {
                centres[i] = heading(12);
                replan();
                f.sound("block.note_block.chime", centres[i].x, 1, centres[i].z, 3f, 1.2f);
            }
            if (centres[i] == null || age < 0 || age > SIT + close + 6) continue;
            float r = radius(i, t);
            Vector3f c = centres[i];
            for (int k = 0; k < CHAIRS; k++) {
                double a = gaps[i] + Math.PI * 2 * k / CHAIRS;
                // The missing seats
                if (Math.abs(wrap(a - gaps[i])) < half - 0.02f) continue;
                float hop = age < SIT ? 0 : Math.abs(sin((age + k) * 0.5)) * 0.14f;
                float up = smooth((age - k * 0.6f) / 8f);
                reveal(f, chairs[k]).at(c.x + sin(a) * r, hop - 1.5f * (1 - up), c.z + cos(a) * r).rotY(a)
                        .scale(Math.min(1.2f, stage.size()));
            }
            if (age >= SIT && age % 8 == 0 && age < SIT + close) f.sound("block.wood.place", c.x, 1, c.z, 2f, 0.7f);
            if (age < SIT + close && t % 4 == 0) {
                Kit.line(f, 0x40E060, c.x + sin(gaps[i]) * (r - 0.6f), c.z + cos(gaps[i]) * (r - 0.6f),
                        c.x + sin(gaps[i]) * (r + 1.2f), c.z + cos(gaps[i]) * (r + 1.2f), 0.2f, 4);
            }
            if (age == SIT + close) {
                f.sound("entity.zombie.attack_wooden_door", c.x, 1, c.z, 1.2f, 1.4f);
                f.particle("POOF", c.x, 0.6f, c.z, 20, 0.6f);
            }
        }
        if (t == stage.warn() - 30) f.notice("Out through the gap!", 0xFFD040);
        cheer(t, f);
    }
}
