package com.blockforge.chaoscraft.modes.bluemoon.attacks.reflex;

import com.blockforge.chaoscraft.api.rig.*;

import static com.blockforge.chaoscraft.modes.bluemoon.attacks.display.MoonKit.*;

/**
 * A moon too bright to look at rises beside you and sends rings of frost from where it hangs. Turn your
 * back and hop them by ear. It sets, rises somewhere else, and you turn again.
 */
final class BackToTheMoon extends Snap {
    private static final float AWAY = 8, HIGH = 4.2f;
    /** Time to turn round as it comes up, and the dark while it moves. */
    private static final int RISE = 14, DARK = 14, RAYS = 12;

    private static final class Rising {
        int at, sets;
        float x, z;
        int[] born;
    }

    private Rising[] risings;
    private float v;
    private Bone moon, halo;
    private final Bone[] waves = new Bone[3];

    @Override
    protected void build() {
        int count = Math.round(stage.option("risings"));
        int rings = Math.round(stage.option("waves"));
        int step = beat(stage.option("beat-ticks"), 17);
        v = clamp(0.5f * stage.speed(), 0.4f, 0.62f);
        risings = new Rising[count];
        int t = stage.warn();
        float a = heading(stage.target.facing.x, stage.target.facing.z);
        for (int i = 0; i < count; i++) {
            Rising rising = new Rising();
            rising.at = t;
            rising.x = sin(a) * AWAY;
            rising.z = cos(a) * AWAY;
            rising.born = new int[rings];
            int born = t + 4;
            for (int k = 0; k < rings; k++) {
                rising.born[k] = born;
                int from = born;
                Rising self = rising;
                sweep(born, born, Math.round(13 / v), null, at -> new Hit.Ring(self.x, self.z, 0.8f + v * (at - from), 0.4f, 0, 0.55f));
                born += step + stage.random.nextInt(5);
            }
            rising.sets = rising.born[rings - 1] + Math.round(AWAY / v) + 8;
            blow(t, t + RISE, rising.sets - t - RISE, new Hit.Stare(rising.x, rising.z, 0, 0, 5));
            t = rising.sets + DARK;
            risings[i] = rising;
            a += (stage.random.nextBoolean() ? 1 : -1) * (1.6f + stage.random.nextFloat() * 1.3f);
        }
        float s = stage.size();
        moon = moon(bone(), "sea_lantern", "blue_ice", 1.9f * s, 0, 0, 0);
        halo = bone();
        for (int k = 0; k < RAYS; k++) {
            float b = TAU * k / RAYS;
            halo.add(box(k % 2 == 0 ? "light_blue_stained_glass" : "white_stained_glass",
                    sin(b) * 2.9f * s, cos(b) * 2.9f * s, 0, 0.3f, (k % 2 == 0 ? 1.4f : 0.8f) * s, 0.12f).rotZ(-b));
        }
        for (int k = 0; k < waves.length; k++) {
            waves[k] = bone();
            ring(waves[k], k % 2 == 0 ? "packed_ice" : "blue_ice", 1, 36, 0.045f, 0.3f, 0.18f);
        }
        rail(fence(0));
    }

    @Override
    public Fence fence(int t) {
        return Fence.circle(0, 0, 3.5f);
    }

    @Override
    public int duration() {
        return risings[risings.length - 1].sets + 24;
    }

    @Override
    protected void play(int t, Frame f) {
        int shown = 0;
        for (Rising rising : risings) {
            for (int born : rising.born) {
                float r = 0.8f + v * (t - born);
                if (t == born) f.sound("block.note_block.bell", rising.x * 0.4f, 2, rising.z * 0.4f, 3, 0.7f);
                if (t < born || r > 13) continue;
                float gap = far(rising.x, rising.z, tx(), tz()) - r;
                // A heartbeat that quickens as the ring nears, for ears that are turned away
                if (gap > 0.5f && gap < 4 && t % Math.max(2, Math.round(gap * 1.5f)) == 0) {
                    f.sound("block.note_block.hat", tx(), 1, tz(), 1.6f, 1.8f - gap * 0.2f);
                }
                if (shown < waves.length) on(f, waves[shown++]).at(rising.x, 0, rising.z).scale(r, 1, r);
                if (t % 3 == 0) dustRing(f, FROST, rising.x, 0.35f, rising.z, r, 28);
            }
            if (t < rising.at || t >= rising.sets + DARK - 2) continue;
            float up = smooth((t - rising.at) / (float) RISE);
            float down = t > rising.sets ? smooth((t - rising.sets) / (float) (DARK - 2)) : 0;
            float y = -3 + (HIGH + 3) * up * (1 - down);
            float yaw = heading(-rising.x, -rising.z);
            on(f, moon).at(rising.x, y, rising.z).rotY(yaw).rotZ(t * 0.01);
            if (t >= rising.at + RISE - 6 && t < rising.sets) on(f, halo).at(rising.x, y, rising.z).rotY(yaw).rotZ(t * 0.04);
            if (t == rising.at) {
                f.sound("block.beacon.activate", rising.x * 0.6f, 3, rising.z * 0.6f, 3, 1.5f);
                f.notice("Turn your back!", SILVER);
            }
            if (t >= rising.at + RISE && t < rising.sets && t % 4 == 0) {
                f.particle("END_ROD", rising.x, y, rising.z, 8, 1.8f);
                dustLine(f, SILVER, rising.x * 0.75f, y * 0.8f, rising.z * 0.75f, rising.x * 0.4f, 2, rising.z * 0.4f, 8);
            }
        }
    }
}
