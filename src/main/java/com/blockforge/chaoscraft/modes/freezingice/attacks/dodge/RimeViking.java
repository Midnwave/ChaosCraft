package com.blockforge.chaoscraft.modes.freezingice.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.List;

import static com.blockforge.chaoscraft.modes.freezingice.attacks.dodge.FrostKit.*;

/**
 * The Rime-Possessed Viking. It drives fans of ice spikes through the floor, hurls its axe out and
 * calls it back along the same line, chops twice in front of itself and leaps on whoever runs.
 */
public class RimeViking extends FrostBoss {
    private static final int SPIKES = 0, AXE = 1, COMBO = 2, LEAP = 3;

    private final Bone[][] rows = new Bone[3][12];
    private Bone axe;

    @Override
    public String model() {
        return "possessed_viking_armor";
    }

    @Override
    float baseScale() {
        return 1.5f;
    }

    @Override
    int kinds() {
        return 4;
    }

    @Override
    int hold(int kind) {
        return kind == LEAP ? 14 : kind == AXE ? 14 : 8;
    }

    @Override
    int span(int kind) {
        return switch (kind) {
            case SPIKES, AXE -> 62;
            case COMBO -> 50;
            default -> 40;
        };
    }

    @Override
    int tail(int kind) {
        return kind == LEAP ? 24 : 4;
    }

    @Override
    float standoff(int kind) {
        return switch (kind) {
            case SPIKES -> 7;
            case AXE -> 9;
            case COMBO -> 2.6f;
            default -> 7;
        };
    }

    @Override
    int deathTicks() {
        return 70;
    }

    @Override
    String animation(Act act, int into) {
        return switch (act.kind) {
            case SPIKES -> "ice_spikes";
            case AXE -> "axe_throw";
            case COMBO -> "axe_combo";
            default -> "reckless_leap";
        };
    }

    @Override
    void carry(Act act, int into) {
        if (act.kind != LEAP) return;
        float u = clamp01((into - ticks(6)) / (float) (ticks(20) - ticks(6)));
        float dx = act.px - act.x, dz = act.pz - act.z;
        float d = Math.max(0.1f, length(dx, dz));
        float stop = Math.max(0, d - 1.8f);
        pos.x = act.x + dx / d * stop * u;
        pos.z = act.z + dz / d * stop * u;
        lift = 3.5f * 4 * u * (1 - u);
    }

    private float[] end(Act act, float angle, float far) {
        return new float[]{act.x + sin(act.yaw + angle) * far, act.z + cos(act.yaw + angle) * far};
    }

    @Override
    void zones(Act act, int into, List<Hit> hits) {
        switch (act.kind) {
            case SPIKES -> {
                if (into >= ticks(22) && into <= ticks(34)) {
                    float fan = stage.option("fan-angle");
                    for (int k = -1; k <= 1; k++) hits.add(lane(end(act, k * fan, 1.5f), end(act, k * fan, 15), 1.5f, 0, 2));
                }
            }
            case AXE -> {
                // Out along the line, a pause at the far end, then back
                if (into >= ticks(16) && into <= ticks(28)) {
                    float far = 2 + (into - ticks(16)) / (float) (ticks(28) - ticks(16)) * 20;
                    hits.add(lane(end(act, 0, Math.max(1, far - 5)), end(act, 0, far), 2.4f, 0, 3));
                }
                if (into >= ticks(46) && into <= ticks(56)) {
                    float far = 22 - (into - ticks(46)) / (float) (ticks(56) - ticks(46)) * 20;
                    hits.add(lane(end(act, 0, far), end(act, 0, far + 5), 2.4f, 0, 3));
                }
            }
            case COMBO -> {
                if (into >= ticks(20) && into <= ticks(23)) hits.add(slice(act, 0, 5, -1.5f, 0.4f, 0, 3));
                if (into >= ticks(36) && into <= ticks(39)) hits.add(slice(act, 0, 5, -0.4f, 1.5f, 0, 3));
            }
            default -> {
                float landing = stage.option("leap-radius");
                if (into >= ticks(20) && into <= ticks(23)) hits.add(new Hit.Circle(act.px, act.pz, landing, 0, 3));
                int since = into - ticks(24);
                float r = landing + 0.2f + since * 0.34f;
                if (since >= 0 && r < 11) hits.add(new Hit.Ring(act.px, act.pz, r, 0.5f, 0, 0.6f));
            }
        }
    }

    @Override
    void props() {
        for (Bone[] row : rows) {
            for (int i = 0; i < row.length; i++) {
                row[i] = bone();
                spike(row[i], 0, 0, 0, 1.3f + (i % 3) * 0.45f, 0.75f);
                spike(row[i], 0.45f, 0, 0.3f, 0.8f, 0.4f);
                spike(row[i], -0.4f, 0, -0.35f, 0.9f, 0.4f);
            }
        }
        axe = bone();
        box(axe, "stripped_spruce_log", 0, 0, -0.6f, 0.24f, 0.24f, 2.6f);
        for (int side = -1; side <= 1; side += 2) {
            box(axe, "packed_ice", side * 0.65f, 0, 0.55f, 1.0f, 0.22f, 1.1f);
            box(axe, "light_blue_stained_glass", side * 1.3f, 0, 0.55f, 0.35f, 0.16f, 1.6f);
        }
        box(axe, "iron_block", 0, 0, 0.55f, 0.45f, 0.35f, 0.7f);
    }

    @Override
    void stow(Frame f) {
        for (Bone[] row : rows) hide(f, row);
        hide(f, axe);
    }

    @Override
    void effects(Act act, int into, Frame f) {
        int since = into + act.hold;
        switch (act.kind) {
            case SPIKES -> {
                if (since == 0) f.sound("entity.iron_golem.attack", act.x, 2, act.z, 3f, 0.6f);
                if (into == ticks(22)) {
                    f.sound("entity.generic.explode", act.x, 1, act.z, 2f, 0.7f);
                    f.sound("block.glass.break", act.x, 1, act.z, 4f, 0.5f);
                    chill(f, 4, act.px, act.pz, 3);
                }
                float fan = stage.option("fan-angle");
                for (int k = -1; k <= 1; k++) {
                    rise(f, rows[k + 1], end(act, k * fan, 1.5f), end(act, k * fan, 15), into - ticks(22), 26);
                }
            }
            case AXE -> {
                if (since == 0) f.sound("item.trident.riptide_1", act.x, 3, act.z, 3f, 0.5f);
                Frame.State blade = use(f, axe);
                float far = -1;
                if (into >= ticks(16) && into < ticks(28)) far = 2 + (into - ticks(16)) / (float) (ticks(28) - ticks(16)) * 20;
                else if (into >= ticks(28) && into < ticks(46)) far = 22;
                else if (into >= ticks(46) && into <= ticks(56)) far = 22 - (into - ticks(46)) / (float) (ticks(56) - ticks(46)) * 20;
                if (far < 0) {
                    blade.hide();
                } else {
                    float[] at = end(act, 0, far);
                    blade.at(at[0], 1.2f, at[1]).rotY(into * 0.9f);
                    frost(f, at[0], 1.2f, at[1], 6, 0.5f);
                    if (into % 3 == 0) f.sound("entity.player.attack.sweep", at[0], 1, at[1], 3f, 0.6f);
                }
                if (into == ticks(40)) f.sound("block.bell.resonate", act.x, 3, act.z, 3f, 1.6f);
            }
            case COMBO -> {
                if (since == 0) f.sound("item.armor.equip_netherite", act.x, 2, act.z, 3f, 0.6f);
                if (into == ticks(20) || into == ticks(36)) {
                    float[] at = local(act, 3, into == ticks(20) ? 1.4f : -1.4f);
                    thud(f, at[0], at[1]);
                    f.sound("block.anvil.land", at[0], 0, at[1], 1.5f, 0.6f);
                }
            }
            default -> {
                if (since == 0) f.sound("entity.ravager.roar", act.x, 3, act.z, 3f, 0.8f);
                float landing = stage.option("leap-radius");
                if (into < ticks(20) && since % 4 == 0) dustRing(f, act.px, act.pz, landing, 0xFF5040);
                if (into == ticks(20)) {
                    thud(f, act.px, act.pz);
                    f.sound("entity.lightning_bolt.thunder", act.px, 1, act.pz, 2f, 1.2f);
                    f.lightning(act.px, 0, act.pz);
                }
                int local = into - ticks(24);
                float r = landing + 0.2f + local * 0.34f;
                if (local >= 0 && r < 11 && local % 2 == 0) dustRing(f, act.px, act.pz, r, 0xFFFFFF);
            }
        }
    }
}
