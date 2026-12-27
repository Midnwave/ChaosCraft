package com.blockforge.chaoscraft.modes.freezingice.attacks.reflex;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

import static com.blockforge.chaoscraft.modes.freezingice.attacks.display.IceShapes.*;

/**
 * A frozen fountain that still runs. When it boils at the foot it bursts all round its basin: get away.
 * When its jets arc high and wide, everything far off is pelted: huddle up to it.
 */
final class FrozenFountain extends Reflex {
    private static final float Z = 3;
    private static final int SPRAY = 3, JETS = 10;

    private boolean[] near;
    private int[] hit;
    private float out, in;
    private Bone basin, spikes;
    private final Bone[] jets = new Bone[JETS];

    @Override
    protected float yard() {
        return 9;
    }

    @Override
    protected void make() {
        int n = count("pulses");
        near = new boolean[n];
        hit = new int[n];
        near[0] = true;
        for (int i = 1; i < n; i++) {
            near[i] = stage.random.nextBoolean();
            if (i > 1 && near[i] == near[i - 1] && near[i] == near[i - 2]) near[i] = !near[i];
        }
        if (n > 1) near[1] = false;
        float gap = stage.option("gap");
        int at = stage.warn() + 8;
        for (int i = 0; i < n; i++) {
            hit[i] = at;
            at += paced(gap * lerp(1.2f, 0.85f, i / (float) Math.max(1, n - 1)), 24);
        }
        out = clamp(stage.option("reach") * stage.size(), 3.2f, 6.8f);
        in = out - 0.8f;

        basin = bone();
        ring(basin, "packed_ice", 1.9f, 18, 0.45f, 0.8f, 0.4f);
        disc(basin, "blue_ice", 1.8f, 0.1f, 0.6f, 4);
        box(basin, "snow_block", 0, 1.5f, 0, 0.8f, 2.0f, 0.8f);
        box(basin, "snow_block", 0, 1.5f, 0, 0.75f, 1.9f, 0.75f).rotY(Math.PI / 4);
        ring(basin, "packed_ice", 1.1f, 12, 0.3f, 0.34f, 2.6f);
        disc(basin, "light_blue_stained_glass", 1.05f, 0.1f, 2.6f, 3);
        box(basin, "packed_ice", 0, 3.3f, 0, 0.35f, 1.3f, 0.35f);
        ring(basin, "ice", 0.55f, 8, 0.2f, 0.22f, 3.9f);
        spike(basin, 0, 3.9f, 0, 1.5f, 0.45f);
        for (int i = 0; i < 8; i++) {
            double a = Math.PI * 2 * i / 8;
            icicle(basin, sin(a) * 1.1f, 2.5f, cos(a) * 1.1f, 0.9f, 0.22f);
            icicle(basin, sin(a + 0.4) * 1.95f, 0.75f, cos(a + 0.4) * 1.95f, 0.5f, 0.2f);
        }
        spikes = bone();
        // Built a block across, then scaled out to the reach of the burst
        for (int i = 0; i < 28; i++) {
            double a = Math.PI * 2 * i / 28;
            float far = i % 2 == 0 ? 0.92f : 0.62f;
            beam(spikes, i % 3 == 0 ? "blue_ice" : "packed_ice", sin(a) * far, 0, cos(a) * far,
                    sin(a) * (far + 0.07f), 0.8f, cos(a) * (far + 0.07f), 0.07f);
        }
        for (int i = 0; i < JETS; i++) {
            jets[i] = bone();
            box(jets[i], "light_blue_stained_glass", 0, 0, 0, 0.3f, 0.9f, 0.3f);
            box(jets[i], "packed_ice", 0, -0.5f, 0, 0.45f, 0.45f, 0.45f).rotY(0.7).rotX(0.6);
        }
    }

    @Override
    public int duration() {
        return hit[hit.length - 1] + 22;
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        for (int i = 0; i < hit.length; i++) {
            if (t < hit[i] || t >= hit[i] + SPRAY) continue;
            hits.add(near[i] ? new Hit.Circle(0, Z, out, 0, 3) : Hit.outside(0, Z, in, 0, 3));
        }
        return hits;
    }

    @Override
    public Coach coach(int t, Actor me) {
        for (int i = 0; i < hit.length; i++) {
            if (t >= hit[i] + SPRAY) continue;
            float dx = me.pos.x, dz = me.pos.z - Z;
            float far = (float) Math.hypot(dx, dz);
            if (far < 0.3f) {
                dx = 0;
                dz = -1;
            } else {
                dx /= far;
                dz /= far;
            }
            if (near[i]) {
                float want = out + 1.3f;
                if (far > out + 0.8f) return Coach.NONE;
                // Never out past the edge of the floor
                if (Math.hypot(dx * want, Z + dz * want) > yard() - 0.3f) {
                    dx = 0;
                    dz = -1;
                }
                return Coach.run(dx * want, Z + dz * want, "Get back from the fountain!");
            }
            return far < in - 0.9f ? Coach.NONE : Coach.run(dx * (in - 1.3f), Z + dz * (in - 1.3f), "Huddle up to it!");
        }
        return Coach.NONE;
    }

    @Override
    protected void pose(int t, Frame f) {
        float rise = smooth(t / 20f);
        f.bone(basin).at(0, -5.5f * (1 - rise), Z);
        Frame.State burst = f.bone(spikes);
        burst.hide();
        for (Bone jet : jets) f.bone(jet).hide();
        int previous = 0;
        for (int i = 0; i < hit.length; i++) {
            int from = Math.max(previous, hit[i] - 26);
            previous = hit[i] + SPRAY;
            int u = t - hit[i];
            if (t == from) {
                if (near[i]) {
                    f.sound("block.powder_snow.break", 0, 0.5f, Z, 4f, 0.5f);
                    f.notice("It boils at the foot: back off!", 0x66CCFF);
                } else {
                    f.sound("entity.breeze.charge", 0, 4, Z, 4f, 0.7f);
                    f.notice("It sprays high and wide: get close!", 0xFFFFFF);
                }
            }
            if (near[i]) {
                if (u < 0 && t >= from && t % 3 == 0) {
                    f.particle("BUBBLE_POP", 0, 0.6f, Z, 30, 1.6f);
                    for (int k = 0; k < 16; k++) {
                        double a = Math.PI * 2 * k / 16 + t * 0.05;
                        f.dust(0x3377FF, sin(a) * 2.3f, 0.2f, Z + cos(a) * 2.3f, 2, 0.15f, 1.6f);
                    }
                }
                if (u >= 0 && u < 12) {
                    float up = u < 4 ? 1.4f : 1.4f * (1 - (u - 4) / 8f);
                    burst.at(0, 0, Z).scale(out, Math.max(0.05f, up), out);
                }
                if (u == 0) {
                    thud(f, 0, Z);
                    for (int k = 0; k < 12; k++) {
                        double a = Math.PI * 2 * k / 12;
                        f.particle("ITEM_SNOWBALL", sin(a) * out * 0.7f, 0.5f, Z + cos(a) * out * 0.7f, 8, 0.6f);
                    }
                    chill(f, 3, 0, Z, out);
                }
            } else {
                if (t >= from && u < 6) {
                    float k = clamp01((t - from) / (float) Math.max(1, hit[i] - from));
                    for (int j = 0; j < JETS; j++) {
                        double a = Math.PI * 2 * j / JETS;
                        float r = lerp(0.6f, in + 2, k), y = u >= 0 ? 0.4f : 4.4f + 5 * sin(Math.PI * k) - 4 * k * k;
                        f.bone(jets[j]).at(sin(a) * r, y, Z + cos(a) * r).rotX(k * Math.PI * cos(a))
                                .rotZ(-k * Math.PI * sin(a));
                        if (t % 2 == 0) f.particle("SNOWFLAKE", sin(a) * r, y, Z + cos(a) * r, 2, 0.2f);
                    }
                }
                if (u == 0) {
                    f.sound("block.glass.break", 0, 1, Z, 4f, 0.6f);
                    f.sound("entity.breeze.wind_burst", 0, 2, Z, 4f, 0.8f);
                    for (int k = 0; k < 28; k++) {
                        double a = Math.PI * 2 * k / 28;
                        float r = in + 1 + (k % 3) * 1.8f;
                        f.particle("ITEM_SNOWBALL", sin(a) * r, 0.6f, Z + cos(a) * r, 10, 0.8f);
                    }
                }
            }
        }
        if (t % 5 == 0) {
            f.particle("SNOWFLAKE", 0, 5.6f, Z, 8, 0.5f);
            f.particle("SPLASH", 0, 2.8f, Z, 6, 0.8f);
        }
    }
}
