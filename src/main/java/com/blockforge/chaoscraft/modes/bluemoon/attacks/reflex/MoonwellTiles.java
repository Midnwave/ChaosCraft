package com.blockforge.chaoscraft.modes.bluemoon.attacks.reflex;

import com.blockforge.chaoscraft.api.rig.*;

import static com.blockforge.chaoscraft.modes.bluemoon.attacks.display.MoonKit.*;

/**
 * Nine tiles of ice over a moonwell. On every beat all but one burst, and the one left shining is never
 * the one you are on. Hop to it, quicker each time. Sometimes the light changes its mind.
 */
final class MoonwellTiles extends Snap {
    private static final int TILES = 9, SWAP = 7;

    private static final class Beat {
        int at, settles, strikes, safe, lure;
        boolean settled;
    }

    private Beat[] beats;
    private float pitch;
    private final Bone[] tiles = new Bone[TILES], red = new Bone[TILES], spikes = new Bone[TILES];
    private Bone light;

    @Override
    protected void build() {
        pitch = 1.9f * stage.size();
        float time = stage.option("beat-ticks") / stage.speed();
        float chance = stage.option("swap-chance");
        beats = new Beat[Math.round(stage.option("beats"))];
        // Time enough to cross two tiles, however big they are
        int floor = Math.max(15, Math.round(pitch * 2.2f / 0.27f) + 4);
        int t = stage.warn(), current = 4;
        for (int i = 0; i < beats.length; i++) {
            Beat beat = new Beat();
            int warn = Math.max(floor, Math.round(time * (1 - 0.3f * i / beats.length)));
            // Longer for the first, which may catch you still walking on
            if (i == 0) warn += 10;
            beat.at = t;
            beat.safe = step(current, current);
            beat.lure = i > 0 && stage.random.nextFloat() < chance ? step(beat.safe, current) : -1;
            beat.settles = beat.lure < 0 ? t : t + SWAP;
            beat.strikes = beat.settles + warn;
            current = beat.safe;
            t = beat.strikes + 6;
            beats[i] = beat;
        }
        for (int i = 0; i < TILES; i++) {
            float side = pitch * 0.94f;
            tiles[i] = bone();
            tiles[i].add(box((i % 2 == 0) ? "packed_ice" : "blue_ice", 0, 0.03f, 0, side, 0.07f, side));
            tiles[i].add(box("sea_lantern", 0, 0.07f, 0, 0.2f, 0.03f, 0.2f).rotY(PI / 4));
            red[i] = bone();
            red[i].add(box("red_stained_glass", 0, 0.1f, 0, side * 0.82f, 0.04f, side * 0.82f));
            spikes[i] = bone();
            for (int k = 0; k < 4; k++) {
                spike(spikes[i], "light_blue_stained_glass", "packed_ice", (k % 2 - 0.5f) * side * 0.5f, 0,
                        (k / 2 - 0.5f) * side * 0.5f, 1.1f + 0.3f * (k % 3), side * 0.24f);
            }
        }
        light = bone();
        float half = pitch * 0.45f;
        for (int k = 0; k < 4; k++) {
            float a = k * PI / 2;
            light.add(box("verdant_froglight", sin(a) * half, 0.13f, cos(a) * half, half * 2, 0.07f, 0.1f).rotY(a));
        }
        light.add(box("white_stained_glass", 0, 1.6f, 0, 0.16f, 3.0f, 0.16f));
        light.add(box("sea_lantern", 0, 3.2f, 0, 0.3f, 0.3f, 0.3f).rotY(PI / 4).rotX(PI / 4));
        rail(fence(0));
    }

    /** A tile next to {@code from}, sides or corners, that is not {@code not} either. */
    private int step(int from, int not) {
        while (true) {
            int to = stage.random.nextInt(TILES);
            if (to != from && to != not && Math.abs(to % 3 - from % 3) <= 1 && Math.abs(to / 3 - from / 3) <= 1) return to;
        }
    }

    private float x(int tile) {
        return (tile % 3 - 1) * pitch;
    }

    private float z(int tile) {
        return (tile / 3 - 1) * pitch;
    }

    @Override
    public Fence fence(int t) {
        return Fence.box(0, 0, pitch * 1.5f - 0.35f, pitch * 1.5f - 0.35f);
    }

    @Override
    public Coach coach(int t, Actor me) {
        for (Beat beat : beats) {
            if (beat.settled && t < beat.strikes + 3) {
                float edge = pitch * 1.5f - 0.5f;
                return Coach.run(clamp(x(beat.safe), -edge, edge), clamp(z(beat.safe), -edge, edge), "To the shining tile!");
            }
        }
        return Coach.NONE;
    }

    @Override
    public int duration() {
        return beats[beats.length - 1].strikes + 20;
    }

    @Override
    protected void play(int t, Frame f) {
        Beat beat = null;
        for (Beat next : beats) {
            if (t >= next.at) beat = next;
        }
        float up = smooth(t / 14f);
        for (int i = 0; i < TILES; i++) on(f, tiles[i]).at(x(i), -0.5f * (1 - up), z(i));
        if (beat == null) return;
        if (t >= beat.settles && !beat.settled) {
            beat.settled = true;
            for (int i = 0; i < TILES; i++) {
                if (i != beat.safe) blow(t, beat.strikes, 3, new Hit.Rect(x(i), z(i), pitch * 0.42f, pitch * 0.42f, 0, 0, 2.5f));
            }
            f.sound("block.note_block.chime", x(beat.safe), 1, z(beat.safe), 3, beat.lure < 0 ? 1.3f : 1.7f);
        }
        int lit = t < beat.settles ? beat.lure : beat.safe;
        if (t < beat.strikes + 3) on(f, light).at(x(lit), 0, z(lit)).rotY(t < beat.settles ? sin(t * 1.5) * 0.2f : 0);
        if (t == beat.at && beat.lure >= 0) f.sound("block.note_block.chime", x(beat.lure), 1, z(beat.lure), 3, 1.3f);
        for (int i = 0; i < TILES; i++) {
            if (i == beat.safe) continue;
            if (t >= beat.settles && t < beat.strikes) {
                on(f, red[i]).at(x(i), t > beat.strikes - 7 ? sin(t * 2.5) * 0.02f : 0, z(i));
                if (t % 4 == 0) f.dust(BLOOD, x(i), 0.2f, z(i), 3, pitch * 0.25f, 1.2f);
            }
            if (t >= beat.strikes && t < beat.strikes + 5) {
                float rise = t - beat.strikes < 2 ? 1 : 1 - (t - beat.strikes - 1) / 4f;
                on(f, spikes[i]).at(x(i), 0, z(i)).scale(1, rise, 1);
                if (t == beat.strikes) f.particle("SNOWFLAKE", x(i), 0.6f, z(i), 14, pitch * 0.25f);
            }
        }
        if (t == beat.strikes) {
            f.sound("block.glass.break", 0, 0.5f, 0, 3, 0.6f);
            f.sound("entity.generic.explode", 0, 0.5f, 0, 1.2f, 1.6f);
        }
        if (t == beat.strikes - 6) f.sound("block.note_block.hat", 0, 1, 0, 3, 1.4f);
    }
}
