package com.blockforge.chaoscraft.modes.tutorial.attacks.unique;

import com.blockforge.chaoscraft.api.rig.Frame;
import com.blockforge.chaoscraft.api.rig.Hit;

import java.util.ArrayList;
import java.util.List;

/** Things due to land on marked spots: a lesson adds them, this says what they hurt and shows them falling. */
final class Drops {
    private record Drop(float x, float z, float radius, int land) {}

    private final List<Drop> drops = new ArrayList<>();

    void add(float x, float z, float radius, int land) {
        drops.add(new Drop(x, z, radius, land));
    }

    List<Hit> hits(int t) {
        List<Hit> hits = new ArrayList<>();
        for (Drop d : drops) {
            if (t >= d.land && t < d.land + 3) hits.add(new Hit.Circle(d.x, d.z, d.radius, 0, 3));
        }
        return hits;
    }

    /** @param item what falls, a material name in lower case */
    void show(int t, Frame f, String item) {
        int shown = 0;
        for (int i = drops.size() - 1; i >= 0; i--) {
            Drop d = drops.get(i);
            int left = d.land - t;
            if (left > 0 && left <= 30 && shown < 12) {
                f.prop("drop" + i, "item:" + item, d.x, 0.4f + left * 0.35f, d.z, t * 20f, 1.7f * d.radius);
                shown++;
            } else if (left == 0) {
                f.sound("entity.generic.small_fall", d.x, 0.5f, d.z, 2f, 0.6f);
                f.particle("POOF", d.x, 0.3f, d.z, 10, d.radius / 2);
            }
        }
    }
}
