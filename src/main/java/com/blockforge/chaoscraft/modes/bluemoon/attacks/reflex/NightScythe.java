package com.blockforge.chaoscraft.modes.bluemoon.attacks.reflex;

import com.blockforge.chaoscraft.api.rig.*;

import static com.blockforge.chaoscraft.modes.bluemoon.attacks.display.MoonKit.*;

/**
 * A crescent blade on a long chain hangs from a little moon and swings through you. A long chain brings it
 * past your shins, a short one past your neck. The moon drifts after you between swings.
 */
final class NightScythe extends Snap {
    private static final float ACROSS = 5.5f, PIVOT = 8, NEAR = 1.9f;
    private static final int DRIFT = 14, PIECES = 9, LINKS = 6;

    private static final class Swing {
        int decide, release, takes;
        boolean high, aimed;
        float x, z, way;
    }

    private Swing[] swings;
    private float half;
    private Bone hook, blade;
    private final Bone[] links = new Bone[LINKS];

    @Override
    protected void build() {
        int count = Math.round(stage.option("swings"));
        int takes = beat(stage.option("swing-ticks"), 18);
        int hang = Math.round(stage.option("catch-ticks"));
        half = 2.6f * stage.size();
        swings = new Swing[count];
        int t = stage.warn();
        for (int i = 0; i < count; i++) {
            Swing swing = new Swing();
            swing.decide = t;
            swing.release = t + DRIFT + (hang > 0 ? stage.random.nextInt(hang + 1) : 0);
            swing.takes = takes;
            swing.high = i == 1 || i > 1 && stage.random.nextBoolean();
            swing.way = stage.random.nextFloat() * TAU;
            t = swing.release + takes;
            swings[i] = swing;
        }
        hook = moon(bone(), "sea_lantern", "blue_ice", 0.9f, 0, 0, 0);
        for (int i = 0; i < LINKS; i++) links[i] = link(bone(), "iron_chain[axis=z]", 0.35f);
        blade = bone();
        float size = stage.size();
        for (int k = 0; k < PIECES; k++) {
            float u = (k - (PIECES - 1) / 2f) / ((PIECES - 1) / 2f);
            float wide = 0.2f + 0.7f * (1 - u * u);
            blade.add(box("quartz_block", u * half, 0.06f, u * u * 0.9f * size - 0.3f, half * 2 / PIECES * 1.1f, 0.2f, wide * 0.8f).rotY(-u * 0.45));
            blade.add(box("light_blue_stained_glass", u * half, -0.1f, u * u * 0.9f * size - 0.3f - wide * 0.45f,
                    half * 2 / PIECES * 1.1f, 0.1f, 0.18f).rotY(-u * 0.45));
        }
        blade.add(box("gold_block", 0, 0.26f, -0.2f, 0.36f, 0.3f, 0.36f));
        rail(fence(0));
    }

    private Swing current(int t) {
        Swing found = swings[0];
        for (Swing swing : swings) {
            if (t >= swing.decide) found = swing;
        }
        return found;
    }

    @Override
    public Fence fence(int t) {
        Swing swing = current(t);
        return Fence.circle(swing.x, swing.z, clamp(half - 0.4f, 1.2f, 3.4f));
    }

    @Override
    public int duration() {
        Swing last = swings[swings.length - 1];
        return last.release + last.takes + 16;
    }

    /** How far the blade is from the bottom of its arc, along the swing. */
    private float swung(Swing swing, int t) {
        return ACROSS * cos(PI * clamp((t - swing.release) / (float) swing.takes, 0, 1));
    }

    private float height(Swing swing, float s) {
        float chain = PIVOT - (swing.high ? 1.9f : 0.3f);
        return PIVOT - (float) Math.sqrt(chain * chain - s * s);
    }

    private Hit at(Swing swing, float s) {
        float dx = sin(swing.way), dz = cos(swing.way);
        float x = swing.x + dx * s, z = swing.z + dz * s;
        return new Hit.Lane(x - dz * half, z + dx * half, x + dz * half, z - dx * half, 0.5f,
                swing.high ? 1.55f : 0, swing.high ? 2.6f : 0.55f);
    }

    @Override
    protected void play(int t, Frame f) {
        for (Swing swing : swings) {
            if (t != swing.decide || swing.aimed) continue;
            swing.aimed = true;
            swing.x = tx();
            swing.z = tz();
            int from = -1, to = -1;
            for (int u = swing.release; u <= swing.release + swing.takes; u++) {
                if (Math.abs(swung(swing, u)) > NEAR) continue;
                if (from < 0) from = u;
                to = u;
            }
            sweep(swing.decide, from, to - from + 1, at(swing, 0), u -> at(swing, swung(swing, u)));
            f.sound(swing.high ? "block.note_block.bell" : "block.note_block.bass", swing.x, 2, swing.z, 2.5f, swing.high ? 1.4f : 0.7f);
        }
        Swing swing = current(t);
        int i = 0;
        while (swings[i] != swing) i++;
        float s = swung(swing, t);
        float dx = sin(swing.way), dz = cos(swing.way);
        float px = swing.x, pz = swing.z;
        float bladeX = px + dx * s, bladeZ = pz + dz * s, bladeY = height(swing, s), yaw = swing.way;
        if (t < swing.release) {
            // The moon glides over, and the blade with it to the top of the next swing
            float u = smooth((t - swing.decide) / (float) DRIFT);
            Swing last = i == 0 ? swing : swings[i - 1];
            float fromS = i == 0 ? ACROSS : -ACROSS;
            float lx = last.x + sin(last.way) * fromS, lz = last.z + cos(last.way) * fromS;
            float nx = swing.x + dx * ACROSS, nz = swing.z + dz * ACROSS;
            px = lerp(last.x, swing.x, u);
            pz = lerp(last.z, swing.z, u);
            bladeX = lerp(lx, nx, u);
            bladeZ = lerp(lz, nz, u);
            bladeY = lerp(height(last, ACROSS), height(swing, ACROSS), u) + sin(u * PI) * 1.5f;
        }
        float up = smooth(t / 16f);
        float rise = 7 * (1 - up);
        on(f, hook).at(px, PIVOT + 0.6f + rise, pz).rotY(t * 0.03);
        float ox = px, oy = PIVOT + rise, oz = pz;
        for (int k = 0; k < LINKS; k++) {
            float u = (k + 1) / (float) LINKS;
            float x = lerp(px, bladeX, u), y = lerp(PIVOT, bladeY + 0.3f, u) + rise, z = lerp(pz, bladeZ, u);
            stretch(f.bone(links[k]), ox, oy, oz, x, y, z);
            ox = x;
            oy = y;
            oz = z;
        }
        on(f, blade).at(bladeX, bladeY + rise, bladeZ).rotY(yaw);
        if (t % 2 == 0 && t >= swing.release) {
            f.dust(swing.high ? VIOLET : GOLD, bladeX, bladeY, bladeZ, 8, half * 0.4f, 1.3f);
        }
        if (t % 3 == 0 && t < swing.release && t >= stage.warn()) {
            float level = swing.high ? 1.95f : 0.2f;
            dustLine(f, swing.high ? VIOLET : GOLD, px - dz * half, level, pz + dx * half, px + dz * half, level, pz - dx * half, 14);
        }
        if (t == swing.release + swing.takes / 2 - 5) f.sound("entity.player.attack.sweep", px, 1, pz, 2.5f, 0.5f);
    }
}
