package com.blockforge.chaoscraft.modes.doom.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

/**
 * Something as big as a mountain walks over the arena. Each foot comes down where you stand and sends
 * a shockwave out along the ground: get out from under it, jump the wave, and mind the planted leg.
 */
public class WalkingMountain extends DoomZones {
    private static final int LEGS = 2;
    private static final float REACH = 14;

    private final Bone[] feet = new Bone[LEGS];
    private final Bone[] shins = new Bone[LEGS];
    private final Bone[] thighs = new Bone[LEGS];
    private Bone belly, shadow;
    private float[][] spots;
    private float[] turns;

    @Override
    protected void build() {
        int steps = Math.round(stage.option("steps"));
        spots = new float[steps][];
        turns = new float[steps];
        float s = stage.size();
        for (int leg = 0; leg < 2; leg++) {
            Bone foot = bone();
            foot.add(Kit.block("deepslate_tiles", 0, 0.8f, 0, 3.4f * s, 1.6f, 3.8f * s));
            foot.add(Kit.block("cobbled_deepslate", 0, 1.9f, -0.3f, 2.8f * s, 0.8f, 2.8f * s));
            for (int i = -1; i <= 1; i++) {
                foot.add(Kit.block("polished_basalt[axis=z]", i * 1.15f * s, 0.4f, 2.1f * s, 0.9f * s, 0.8f, 1.2f).rotY(i * 0.25));
            }
            foot.add(Kit.block("magma_block", 0, 1.0f, 0, 3.5f * s, 0.18f, 3.0f * s));
            feet[leg] = foot;
            Bone shin = bone();
            for (int i = 0; i < 4; i++) {
                float w = 2.0f + (i % 2) * 0.4f;
                shin.add(Kit.block(i % 2 == 0 ? "deepslate" : "blackstone", 0, 2.6f + i * 1.45f, -0.4f, w, 1.5f, w).rotY(i * 0.2));
            }
            shin.add(Kit.block("magma_block", 0.5f, 4.4f, 0.75f, 0.3f, 3.4f, 0.2f).rotZ(0.15));
            shin.add(Kit.block("basalt", 0, 8.3f, -0.1f, 3.0f, 1.4f, 3.0f).rotY(0.78));
            shins[leg] = shin;
            Bone thigh = bone();
            for (int i = 0; i < 4; i++) {
                float w = 2.6f + i * 0.35f;
                thigh.add(Kit.block(i % 2 == 0 ? "blackstone" : "deepslate", 0, 9.6f + i * 1.5f, -0.5f - i * 0.25f, w, 1.6f, w).rotY(i * 0.3));
            }
            thighs[leg] = thigh;
        }
        belly = bone();
        belly.add(Kit.block("deepslate", 0, 0, 0, 9, 3, 7));
        belly.add(Kit.block("blackstone", 0, 2.2f, -0.6f, 7, 2, 5.6f));
        belly.add(Kit.block("cobbled_deepslate", 0, 0.2f, 4.2f, 4, 2.4f, 2));
        belly.add(Kit.block("magma_block", -1.1f, 0.5f, 5.3f, 0.7f, 0.5f, 0.2f).glow(0xFF5500));
        belly.add(Kit.block("magma_block", 1.1f, 0.5f, 5.3f, 0.7f, 0.5f, 0.2f).glow(0xFF5500));
        belly.add(Kit.block("magma_block", 0, -1.55f, 0, 6, 0.15f, 0.5f));
        shadow = bone();
        for (int i = 0; i < 4; i++) {
            shadow.add(Kit.block("black_stained_glass", 0, 0.04f + i * 0.004f, 0, 6 * s, 0.05f, 2.4f * s).rotY(i * Math.PI / 4));
        }
        rail(fence(0));
    }

    @Override
    public Fence fence(int t) {
        return Fence.circle(0, 0, 10);
    }

    private float wave() {
        return Math.min(0.55f, stage.option("wave-speed") * stage.speed());
    }

    private int apart() {
        return ticks(40);
    }

    private int locks(int i) {
        return Math.max(1, stage.warn() - ticks(24)) + i * apart();
    }

    private int lands(int i) {
        return locks(i) + ticks(26);
    }

    @Override
    public int duration() {
        return lands(spots.length - 1) + (int) Math.ceil(REACH / wave()) + 10;
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        float s = stage.size();
        for (int i = 0; i < spots.length; i++) {
            if (spots[i] == null) continue;
            int since = t - lands(i);
            if (since >= 0 && since < 2) hits.add(new Hit.Circle(spots[i][0], spots[i][1], 3 * s, 0, 4));
            // The foot stays planted until it is this leg's turn to move again
            int until = i + 2 < spots.length ? locks(i + 2) : duration();
            if (since >= 2 && t < until) hits.add(new Hit.Circle(spots[i][0], spots[i][1], 1.6f * s, 0, 3));
            float radius = 3.2f * s + since * wave();
            if (since >= 1 && radius <= REACH) {
                // A hair apart, so one wave is never read as another's sweep
                hits.add(new Hit.Ring(spots[i][0] + i * 0.001f, spots[i][1], radius, 0.6f, 0, 0.6f));
            }
        }
        return hits;
    }

    @Override
    protected int warningColour() {
        return 0xFF6622;
    }

    @Override
    protected void draw(int t, Frame f) {
        for (int i = 0; i < spots.length; i++) {
            if (t == locks(i)) {
                spots[i] = Kit.within(stage.target.pos.x + stage.target.velocity.x * 6,
                        stage.target.pos.z + stage.target.velocity.z * 6, 0, 0, 7.5f);
                turns[i] = Kit.angle(spots[i][0] - (i > 0 ? spots[i - 1][0] : 0), spots[i][1] - (i > 0 ? spots[i - 1][1] : -12));
                replan();
                sound(f, "entity.ravager.roar", spots[i][0], spots[i][1], 2f, 0.5f);
                sound(f, "block.deepslate.break", spots[i][0], spots[i][1], 3f, 0.5f);
            }
            if (t == lands(i)) {
                sound(f, "entity.generic.explode", spots[i][0], spots[i][1], 3f, 0.5f);
                sound(f, "item.mace.smash_ground_heavy", spots[i][0], spots[i][1], 3f, 0.6f);
                burst(f, "EXPLOSION", spots[i][0], 0.5f, spots[i][1], 12, 2.5f);
                burst(f, "CAMPFIRE_COSY_SMOKE", spots[i][0], 0.4f, spots[i][1], 30, 2.5f);
            }
        }
        float[][] place = new float[2][];
        for (int leg = 0; leg < 2; leg++) {
            float x = leg == 0 ? -7 : 7, z = 15, y = 0, yaw = Kit.PI;
            boolean moving = false;
            for (int i = leg; i < spots.length && spots[i] != null; i += 2) {
                float u = clamp01((t - locks(i)) / (float) (lands(i) - locks(i)));
                float px = x, pz = z;
                x = lerp(px, spots[i][0], smooth(u));
                z = lerp(pz, spots[i][1], smooth(u));
                yaw = turns[i];
                moving = u < 1;
                // Lifted high, then stamped down
                y = sin(Math.min(1, u * 1.15) * Math.PI * 0.87) * 6;
                if (u >= 1) y = 0;
                if (u < 1) break;
            }
            float entry = (1 - smooth(t / 14f)) * 12;
            put(f, feet[leg], x, y + entry, z).rotY(yaw);
            put(f, shins[leg], x, y * 0.85f + entry, z).rotY(yaw);
            put(f, thighs[leg], x, y * 0.35f + entry, z).rotY(yaw);
            place[leg] = new float[]{x, z};
            if (moving && t % 4 == 0) burst(f, "ASH", x, y, z, 14, 2f);
        }
        float mx = (place[0][0] + place[1][0]) / 2, mz = (place[0][1] + place[1][1]) / 2;
        put(f, belly, mx, 16.5f + sin(t * 0.08) * 0.3f, mz).rotY(Kit.angle(-mx, -mz));
        Frame.State dark = put(f, shadow, 0, 0, 0);
        dark.hide();
        for (int i = 0; i < spots.length; i++) {
            if (spots[i] == null || t >= lands(i)) continue;
            float u = clamp01((t - locks(i)) / (float) (lands(i) - locks(i)));
            dark.visible = true;
            dark.pos.set(spots[i][0], ground, spots[i][1]);
            dark.scale(0.35f + 0.65f * u);
        }
        // The waves of broken floor
        if (t % 2 == 0) {
            for (int i = 0; i < spots.length; i++) {
                if (spots[i] == null || t < lands(i)) continue;
                float radius = 3.2f * stage.size() + (t - lands(i)) * wave();
                if (radius > REACH) continue;
                int around = Math.min(48, Math.round(radius * 5));
                for (int k = 0; k < around; k++) {
                    double a = Kit.TAU * k / around;
                    float x = spots[i][0] + sin(a) * radius, z = spots[i][1] + cos(a) * radius;
                    if (Math.hypot(x, z) < 11) dust(f, k % 2 == 0 ? 0xFF7722 : 0x776655, x, 0.3f, z, 2, 0.15f, 1.8f);
                }
            }
        }
    }

    @Override
    public int immunityTicks() {
        return 14;
    }
}
