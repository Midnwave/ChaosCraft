package com.blockforge.chaoscraft.modes.doom.attacks.display;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

import static com.blockforge.chaoscraft.modes.doom.attacks.display.DoomParts.*;

/**
 * A scythed war chariot laps the yard. Jump the low wheel blade as it sweeps in, duck the driver's
 * rings of javelins, and get out of the way when it turns and rides straight through you.
 */
public class CinderChariot extends DoomShow {
    private static final float TRACK = 7.5f;
    private static final int AIM = 32;

    private Bone cart, horses, wheelLeft, wheelRight, blade;
    private int laps, javelins;
    private float[] from;
    private float[][] charge;

    @Override
    protected void build() {
        laps = Math.round(stage.option("laps"));
        javelins = Math.round(stage.option("javelins"));
        from = new float[laps + 1];
        charge = new float[laps][];
        from[0] = stage.random.nextFloat() * TAU;
        cart = bone();
        cart.add(block("crimson_planks", 0, 1.1f, -0.2f, 1.8f, 0.25f, 1.8f));
        cart.add(block("gilded_blackstone", 0, 1.7f, 0.65f, 1.8f, 1.1f, 0.2f));
        for (float x : new float[]{-0.85f, 0.85f}) cart.add(block("gilded_blackstone", x, 1.55f, -0.2f, 0.15f, 0.8f, 1.6f));
        cart.add(block("polished_blackstone", 0, 2.1f, -0.2f, 0.6f, 1.3f, 0.45f));
        cart.add(block("wither_skeleton_skull", 0, 3, -0.2f, 0.8f, 0.8f, 0.8f));
        cart.add(block("gold_block", 0, 3.45f, -0.2f, 0.55f, 0.2f, 0.55f));
        cart.add(block("polished_basalt", 0.55f, 2.9f, 0.1f, 0.14f, 2.6f, 0.14f).rotX(0.5));
        horses = bone();
        for (float x : new float[]{-0.6f, 0.6f}) {
            horses.add(block("blackstone", x, 1.3f, 2.1f, 0.65f, 0.75f, 1.6f));
            horses.add(block("blackstone", x, 1.95f, 2.95f, 0.4f, 0.95f, 0.45f).rotX(0.45));
            horses.add(block("polished_blackstone", x, 2.35f, 3.35f, 0.4f, 0.4f, 0.75f));
            horses.add(block("shroomlight", x, 2.42f, 3.6f, 0.44f, 0.12f, 0.12f).glow(0xFF4411));
            horses.add(block("magma_block", x, 2.15f, 2.6f, 0.15f, 0.55f, 0.9f).rotX(0.45));
            for (float z : new float[]{1.45f, 2.75f}) horses.add(block("blackstone", x, 0.45f, z, 0.22f, 0.95f, 0.22f));
        }
        horses.add(block("iron_chain[axis=z]", 0, 1.1f, 1.2f, 0.4f, 0.4f, 1.4f));
        wheelLeft = wheel();
        wheelRight = wheel();
        blade = bone();
        blade.add(block("iron_block", 0, 0, 5.4f, 0.14f, 0.3f, 3.8f));
        for (float z = 3.7f; z < 7.2f; z += 0.7f) blade.add(block("light_gray_concrete", 0.18f, 0, z, 0.35f, 0.16f, 0.3f).rotY(0.7));
        rail(fence(0));
    }

    private Bone wheel() {
        Bone wheel = bone();
        for (int k = 0; k < 3; k++) {
            wheel.add(block("stripped_crimson_stem", 0, 0, 0, 0.2f - k * 0.01f, 1.5f, 1.5f).rotX(PI / 6 * k));
        }
        wheel.add(block("gold_block", 0, 0, 0, 0.45f, 0.4f, 0.4f));
        return wheel;
    }

    @Override
    public Fence fence(int t) {
        // Just outside the track, so the chariot sweeps anyone hugging the edge
        return Fence.circle(0, 0, 8.5f);
    }

    private float lapSpeed() {
        return stage.option("lap-speed") * stage.speed();
    }

    private int lapTicks() {
        return (int) Math.ceil(TAU / lapSpeed());
    }

    private int chargeTicks() {
        return ticks(36);
    }

    private int lap(int i) {
        return stage.warn() + 10 + i * (lapTicks() + AIM + chargeTicks());
    }

    @Override
    public int duration() {
        return lap(laps) + 10;
    }

    private float way(int i) {
        return i % 2 == 0 ? 1 : -1;
    }

    /** Javelins are thrown early in a lap; the blade only swings out once they are spent. */
    private int throwAt(int j) {
        return 6 + j * ticks(15);
    }

    private int bladeOut() {
        return lapTicks() * 3 / 5;
    }

    private float lapAngle(int i, int since) {
        return from[i] + way(i) * lapSpeed() * since;
    }

    /** Where the chariot is on its charge, {x, z}. */
    private float[] riding(int i, int since) {
        float[] c = charge[i];
        float u = clamp01(since / (float) chargeTicks());
        return new float[]{lerp(c[0], c[2], u), lerp(c[1], c[3], u)};
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        for (int i = 0; i < laps; i++) {
            if (i > 0 && charge[i - 1] == null) break;
            int since = t - lap(i);
            if (since >= 0 && since < lapTicks()) {
                float a = lapAngle(i, since), s = sin(a), c = cos(a);
                hits.add(new Hit.Circle(s * TRACK, c * TRACK, 1.2f * stage.size(), 0, 2.6f));
                if (since >= bladeOut()) hits.add(new Hit.Lane(s * 3.8f, c * 3.8f, s * 6.8f, c * 6.8f, 0.35f, 0, 0.65f));
            }
            for (int j = 0; j < javelins; j++) {
                float radius = (since - throwAt(j)) * 0.36f * stage.speed();
                if (radius >= 0 && radius <= 17) {
                    float a = lapAngle(i, throwAt(j));
                    hits.add(new Hit.Ring(sin(a) * TRACK, cos(a) * TRACK, radius, 0.6f, 1.55f, 2.6f));
                }
            }
            int ride = since - lapTicks() - AIM;
            if (charge[i] != null && ride >= 0 && ride <= chargeTicks()) {
                float[] now = riding(i, ride), back = riding(i, ride - 3);
                hits.add(new Hit.Lane(back[0], back[1], now[0], now[1], Math.min(2.8f, 2 * stage.size()), 0, 2.6f));
            }
        }
        return hits;
    }

    @Override
    protected void draw(int t, Frame f) {
        float rise = smooth(t / 20f);
        float x = sin(from[0]) * TRACK, z = cos(from[0]) * TRACK, facing = from[0] + way(0) * PI / 2;
        Frame.State spoke = f.bone(blade).hide();
        for (int i = 0; i < laps; i++) {
            if (i > 0 && charge[i - 1] == null) break;
            int since = t - lap(i);
            if (since == lapTicks()) {
                float a = lapAngle(i, since);
                float sx = sin(a) * TRACK, sz = cos(a) * TRACK;
                float[] through = within(stage.target.pos.x, stage.target.pos.z, 0, 0, 7);
                float dx = through[0] - sx, dz = through[1] - sz;
                float length = Math.max(0.5f, (float) Math.hypot(dx, dz));
                dx /= length;
                dz /= length;
                // On through you to the far side of the track
                float out = -2 * (sx * dx + sz * dz);
                if (out < 2) out = 14;
                float ex = sx + dx * out, ez = sz + dz * out;
                charge[i] = new float[]{sx, sz, ex, ez};
                from[i + 1] = angle(ex, ez);
                replan();
                f.sound("entity.horse.angry", sx, 1, sz, 3f, 0.6f);
                f.notice("It turns on you!", 0xFF5533);
            }
            if (since < 0) continue;
            if (since < lapTicks()) {
                float a = lapAngle(i, since);
                x = sin(a) * TRACK;
                z = cos(a) * TRACK;
                facing = a + way(i) * PI / 2;
                float out = smooth((since - bladeOut() + 12) / 12f);
                if (out > 0) {
                    spoke.visible = true;
                    spoke.at(sin(a) * 3 * (1 - out), 0.3f, cos(a) * 3 * (1 - out)).rotY(a);
                    if (t % 2 == 0) f.particle("CRIT", sin(a) * 4.5f, 0.3f, cos(a) * 4.5f, 3, 0.3f);
                }
                if (since == bladeOut() - 14) f.sound("item.trident.return", x, 1, z, 3f, 0.5f);
                for (int j = 0; j < javelins; j++) {
                    float radius = (since - throwAt(j)) * 0.36f * stage.speed();
                    if (radius >= 0 && radius <= 17 && t % 2 == 0) {
                        float ta = lapAngle(i, throwAt(j));
                        halo(f, 0xBB66FF, sin(ta) * TRACK, cos(ta) * TRACK, radius, 1.8f, 32);
                    }
                    if (since == throwAt(j)) f.sound("item.trident.riptide_1", x, 2, z, 2f, 0.6f);
                }
            } else if (charge[i] != null && since < lapTicks() + AIM + chargeTicks()) {
                int ride = since - lapTicks() - AIM;
                float[] at = riding(i, ride);
                x = at[0];
                z = at[1];
                facing = angle(charge[i][2] - charge[i][0], charge[i][3] - charge[i][1]);
                if (ride < 0 && t % 4 == 0) {
                    for (float u = 0; u <= 1; u += 0.08f) {
                        f.dust(0xFF2200, lerp(charge[i][0], charge[i][2], u), 0.2f, lerp(charge[i][1], charge[i][3], u),
                                1, 0.1f, 1.4f);
                    }
                }
                if (ride == 0) f.sound("entity.horse.gallop", x, 1, z, 3f, 0.6f);
            }
        }
        float y = -5 * (1 - rise);
        f.bone(cart).at(x, y, z).rotY(facing);
        f.bone(horses).at(x, y + Math.abs(sin(t * 0.6f)) * 0.25f, z).rotY(facing);
        float fx = sin(facing), fz = cos(facing);
        f.bone(wheelLeft).at(x + fz * 1.15f - fx * 0.2f, y + 0.75f, z - fx * 1.15f - fz * 0.2f).rotY(facing).rotX(t * 0.45);
        f.bone(wheelRight).at(x - fz * 1.15f - fx * 0.2f, y + 0.75f, z + fx * 1.15f - fz * 0.2f).rotY(facing).rotX(t * 0.45);
        if (t % 2 == 0) f.particle("FLAME", x - fx * 1.2f, 0.3f, z - fz * 1.2f, 4, 0.4f);
        if (t % 6 == 0) f.sound("entity.horse.gallop", x, 1, z, 1.5f, 0.8f);
        if (t == 0) f.sound("entity.horse.death", 0, 2, 6, 2f, 0.5f);
    }
}
