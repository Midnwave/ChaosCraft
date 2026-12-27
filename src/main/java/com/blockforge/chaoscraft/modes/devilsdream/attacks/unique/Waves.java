package com.blockforge.chaoscraft.modes.devilsdream.attacks.unique;

import com.blockforge.chaoscraft.api.rig.Frame;
import com.blockforge.chaoscraft.api.rig.Hit;
import com.blockforge.chaoscraft.modes.devilsdream.attacks.display.Threats;

import java.util.List;

import static com.blockforge.chaoscraft.modes.devilsdream.attacks.display.Toys.*;

/** A low wave across the floor, to be jumped, drawn in dust as it comes. */
final class Waves {
    private Waves() {}

    static void send(Threats threats, float x, float z, int from, float out) {
        send(threats, x, z, from, out, 0.4f);
    }

    /** {@code step} is how far it runs each tick. */
    static void send(Threats threats, float x, float z, int from, float out, float step) {
        int k = 0;
        for (float radius = 0.5f; radius <= out; radius += step) {
            threats.addUnmarked(new Hit.Ring(x, z, radius, 0.5f, 0, 0.6f), from + k++, 1);
        }
    }

    static void draw(Frame f, List<Hit> hits, int rgb) {
        for (Hit hit : hits) {
            if (!(hit instanceof Hit.Ring ring)) continue;
            int dots = Math.min(56, Math.round(ring.radius() * 7) + 6);
            for (int i = 0; i < dots; i++) {
                double a = TAU * i / dots;
                f.dust(rgb, ring.x() + (float) Math.sin(a) * ring.radius(), 0.25f,
                        ring.z() + (float) Math.cos(a) * ring.radius(), 1, 0.08f, 1.5f);
            }
        }
    }
}
