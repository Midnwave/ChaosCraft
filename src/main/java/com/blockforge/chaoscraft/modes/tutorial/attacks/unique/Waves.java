package com.blockforge.chaoscraft.modes.tutorial.attacks.unique;

import com.blockforge.chaoscraft.api.rig.Actor;
import com.blockforge.chaoscraft.api.rig.Frame;
import com.blockforge.chaoscraft.api.rig.Hit;

import java.util.ArrayList;
import java.util.List;

/** Low ripples across the floor, all at one speed, to be jumped. */
final class Waves {
    private record Wave(float x, float z, int start) {}

    private final List<Wave> waves = new ArrayList<>();
    private final float speed, reach;
    private final int colour;

    Waves(float speed, float reach, int colour) {
        this.speed = speed;
        this.reach = reach;
        this.colour = colour;
    }

    void add(float x, float z, int start) {
        waves.add(new Wave(x, z, start));
    }

    List<Hit> hits(int t) {
        List<Hit> hits = new ArrayList<>();
        for (Wave w : waves) {
            float radius = (t - w.start) * speed;
            if (t >= w.start && radius <= reach) hits.add(new Hit.Ring(w.x, w.z, radius, 0.5f, 0, 0.5f));
        }
        return hits;
    }

    /** Whether a ripple reaches this player within so many ticks, if they stay where they are. */
    boolean near(int t, Actor me, int ticks) {
        for (Wave w : waves) {
            float away = me.distanceXZ(w.x, w.z);
            for (int k = 0; k <= ticks; k++) {
                float radius = (t + k - w.start) * speed;
                if (t + k >= w.start && radius <= reach && Math.abs(away - radius) <= 0.6f) return true;
            }
        }
        return false;
    }

    void show(int t, Frame f) {
        for (Wave w : waves) {
            float radius = (t - w.start) * speed;
            if (t == w.start) f.sound("entity.player.attack.sweep", w.x, 1, w.z, 3f, 0.7f);
            if (t < w.start - 20 || radius > reach) continue;
            if (t < w.start) {
                if (t % 4 == 0) f.particle("END_ROD", w.x, 0.5f, w.z, 4, 0.4f);
                continue;
            }
            int dots = Math.min(56, Math.round(radius * 6) + 8);
            for (int i = 0; i < dots; i++) {
                double a = Math.PI * 2 * i / dots;
                f.dust(colour, w.x + (float) Math.sin(a) * radius, 0.25f, w.z + (float) Math.cos(a) * radius, 1, 0, 1.4f);
            }
        }
    }
}
