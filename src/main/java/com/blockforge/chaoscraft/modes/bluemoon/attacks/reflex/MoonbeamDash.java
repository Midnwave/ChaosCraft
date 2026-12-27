package com.blockforge.chaoscraft.modes.bluemoon.attacks.reflex;

import com.blockforge.chaoscraft.api.rig.*;

import static com.blockforge.chaoscraft.modes.bluemoon.attacks.display.MoonKit.*;

/**
 * The night is about to freeze solid and only a true moonbeam is warm. Sprint into it before the frost
 * closes. A true beam hangs from a crystal; the thin grey ones that flicker first are lies.
 */
final class MoonbeamDash extends Snap {
    private static final float YARD = 8;
    private static final int LIE = 9;

    private static final class Round {
        int at, shines, freezes;
        boolean lies, placed, lied;
        float x, z, lx, lz;
    }

    private Round[] rounds;
    private float reach, dash;
    private Bone beam, fake, pool, frost;

    @Override
    protected void build() {
        reach = 1.6f * clamp(stage.size(), 0.8f, 1.4f);
        dash = stage.option("dash");
        float chance = stage.option("lie-chance");
        rounds = new Round[Math.round(stage.option("beams"))];
        float time = 34 / stage.speed();
        // Always time to run there, with a moment to see which is true
        int floor = Math.round(dash / 0.25f) + 5;
        int t = stage.warn();
        for (int i = 0; i < rounds.length; i++) {
            Round round = new Round();
            round.lies = i > 0 && (i == 1 || stage.random.nextFloat() < chance);
            round.at = t;
            round.shines = round.lies ? t + LIE : t;
            round.freezes = round.shines + Math.max(floor, Math.round(time * (1 - 0.25f * i / rounds.length)));
            t = round.freezes + 8;
            rounds[i] = round;
        }
        beam = bone();
        beam.add(box("white_stained_glass", 0, 4.5f, 0, 0.7f, 9, 0.7f));
        beam.add(box("white_stained_glass", 0, 4.5f, 0, 0.7f, 9, 0.7f).rotY(PI / 4));
        beam.add(box("sea_lantern", 0, 9.1f, 0, 0.8f, 0.3f, 0.8f));
        ring(beam, "sea_lantern", reach, 20, 0.16f, 0.08f, 0.07f);
        fake = bone();
        fake.add(box("gray_stained_glass", 0, 4.5f, 0, 0.35f, 9, 0.35f).rotY(PI / 4));
        ring(fake, "gray_stained_glass", reach, 10, 0.1f, 0.06f, 0.06f);
        pool = bone();
        for (int k = 0; k < 4; k++) pool.add(box("light_blue_stained_glass", 0, 0.04f + k * 0.002f, 0, reach * 1.4f, 0.02f, reach * 1.4f).rotY(PI * k / 8));
        frost = bone();
        for (int k = 0; k < 16; k++) {
            float a = TAU * k / 16 + 0.2f;
            float r = k % 2 == 0 ? YARD - 0.6f : YARD - 1.7f;
            spike(frost, "packed_ice", "blue_ice", sin(a) * r, 0, cos(a) * r, 1.2f + (k % 3) * 0.5f, 0.6f);
        }
        rail(fence(0));
    }

    @Override
    public Fence fence(int t) {
        return Fence.circle(0, 0, YARD);
    }

    @Override
    public int duration() {
        return rounds[rounds.length - 1].freezes + 22;
    }

    /** A spot {@code dash} from the player and inside the yard, well clear of {@code avoid}. */
    private float[] spot(float avoidX, float avoidZ) {
        float x = 0, z = 0;
        for (int tries = 0; tries < 40; tries++) {
            float a = stage.random.nextFloat() * TAU;
            x = tx() + sin(a) * dash;
            z = tz() + cos(a) * dash;
            if (far(x, z, 0, 0) <= YARD - 1 && far(x, z, avoidX, avoidZ) > reach * 2 + 1) return new float[]{x, z};
        }
        float a = far(tx(), tz(), 0, 0) < 0.5f ? 0 : heading(-tx(), -tz());
        return new float[]{tx() + sin(a) * dash, tz() + cos(a) * dash};
    }

    @Override
    protected void play(int t, Frame f) {
        float up = smooth(t / 16f);
        on(f, frost).at(0, -2.5f * (1 - up), 0);
        Round round = null;
        for (Round next : rounds) {
            if (t >= next.at) round = next;
        }
        if (round == null) return;
        if (round.lies && !round.lied) {
            round.lied = true;
            float[] p = spot(tx(), tz());
            round.lx = p[0];
            round.lz = p[1];
            f.sound("block.amethyst_block.chime", round.lx, 3, round.lz, 2, 0.6f);
        }
        if (t >= round.shines && !round.placed) {
            round.placed = true;
            float[] p = round.lies ? spot(round.lx, round.lz) : spot(tx(), tz());
            round.x = p[0];
            round.z = p[1];
            blow(t, round.freezes, 3, Hit.outside(round.x, round.z, reach, 0, 4));
            f.sound("block.beacon.activate", round.x, 3, round.z, 4, 1.7f);
            f.sound("block.bell.use", round.x, 3, round.z, 3, 1.4f);
        }
        if (round.lies && t < round.shines + 10 && (t - round.at) % 4 < 3) on(f, fake).at(round.lx, 0, round.lz);
        if (!round.placed || t >= round.freezes + 6) return;
        on(f, beam).at(round.x, 0, round.z).rotY(t * 0.05);
        on(f, pool).at(round.x, 0, round.z);
        f.prop("moonbeam_crystal", "end_crystal", round.x, 6.5f, round.z, t * 4, 1);
        if (t % 3 == 0) {
            f.particle("END_ROD", round.x, 1.5f, round.z, 6, 0.6f);
            dustRing(f, SILVER, round.x, 0.15f, round.z, reach, 16);
        }
        // The count down to the freeze
        int left = round.freezes - t;
        if (left > 0 && left <= 18 && left % 6 == 0) f.sound("block.note_block.hat", tx(), 1, tz(), 2, 2 - left * 0.05f);
        if (t == round.freezes) {
            f.sound("block.glass.break", tx(), 1, tz(), 3, 0.4f);
            f.sound("entity.generic.explode", round.x, 1, round.z, 1.4f, 1.8f);
            for (int k = 0; k < 24; k++) {
                float a = TAU * k / 24;
                for (int ring = 1; ring <= 2; ring++) {
                    float r = reach + ring * 2;
                    f.particle("SNOWFLAKE", round.x + sin(a) * r, 0.8f, round.z + cos(a) * r, 5, 0.6f);
                }
            }
        }
    }
}
