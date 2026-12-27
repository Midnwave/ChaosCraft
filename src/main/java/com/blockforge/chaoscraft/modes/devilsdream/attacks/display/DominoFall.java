package com.blockforge.chaoscraft.modes.devilsdream.attacks.display;

import com.blockforge.chaoscraft.api.rig.*;

import static com.blockforge.chaoscraft.modes.devilsdream.attacks.display.Toys.*;

/**
 * Giant dominoes stand themselves up in snaking lines, one of them through your feet, and a pale finger
 * flicks the first. Read where each line runs and be somewhere else; then hop the ripple it ends with.
 */
final class DominoFall extends NightHunt {
    private static final int PER_LINE = 11;
    private static final float GAP = 1.55f;
    private static final int STANDS = 30;

    private Bone[] dominoes;
    private Bone finger;
    private int waves, lines, period, stagger;
    private float wide;
    private int builtAt = -1, built;
    private float[][] stand;

    @Override
    protected void build() {
        waves = Math.round(stage.option("waves"));
        lines = Math.round(stage.option("lines"));
        stagger = Math.max(3, ticks(stage.option("topple-ticks")));
        wide = Math.max(0.85f, Math.min(1.25f, stage.size()));
        period = STANDS + PER_LINE * stagger + 34;
        stand = new float[lines * PER_LINE][];
        dominoes = bones(lines * PER_LINE);
        for (int i = 0; i < dominoes.length; i++) {
            Bone d = dominoes[i];
            box(d, "black_concrete", 0, 1.3f, 0, 1.25f * wide, 2.6f, 0.36f);
            box(d, "white_concrete", 0, 1.3f, -0.2f, 1.0f * wide, 0.1f, 0.05f);
            box(d, "white_concrete", -0.25f, 1.95f, -0.2f, 0.22f, 0.22f, 0.05f);
            box(d, "white_concrete", 0.25f, 1.95f + (i % 2) * 0.3f, -0.2f, 0.22f, 0.22f, 0.05f);
            box(d, "white_concrete", 0, 0.65f, -0.2f, 0.22f, 0.22f, 0.05f);
            if (i % 3 == 0) box(d, "white_concrete", 0.3f, 0.3f, -0.2f, 0.22f, 0.22f, 0.05f);
        }
        finger = bone();
        box(finger, "bone_block", 0, 2.0f, 0, 0.7f, 3.0f, 0.7f);
        box(finger, "bone_block", 0, 3.9f, 0, 0.85f, 0.9f, 0.85f);
        box(finger, "black_concrete", 0, 0.4f, 0, 0.55f, 0.35f, 0.55f);
        hold(Fence.circle(0, 0, 9.5f));
    }

    private int starts(int wave) {
        return Math.max(2, stage.warn() - STANDS) + wave * period;
    }

    @Override
    public int duration() {
        return starts(waves) + 10;
    }

    private int falls(int wave, int line, int i) {
        return starts(wave) + STANDS + line * 7 + i * stagger;
    }

    private void lay(int wave) {
        for (int line = 0; line < lines; line++) {
            Actor prey = victim(wave + line);
            float qx, qz;
            if (line < stage.actors.size()) {
                qx = prey.pos.x;
                qz = prey.pos.z;
            } else {
                float[] at = polar(roll(0, TAU), roll(2, 6));
                qx = at[0];
                qz = at[1];
            }
            float heading = roll(0, TAU);
            float amp = roll(0.4f, 1.6f), phase = roll(0, TAU);
            float dx = sin(heading), dz = cos(heading);
            float middle = sin(5 * 0.55f + phase) * amp;
            float[][] path = new float[PER_LINE + 1][];
            for (int i = 0; i <= PER_LINE; i++) {
                float s = (i - 5) * GAP;
                float off = sin(i * 0.55f + phase) * amp - middle;
                path[i] = new float[]{qx + dx * s + dz * off, qz + dz * s - dx * off};
            }
            for (int i = 0; i < PER_LINE; i++) {
                float tx = path[i + 1][0] - path[i][0], tz = path[i + 1][1] - path[i][1];
                float length = (float) Math.hypot(tx, tz);
                tx /= length;
                tz /= length;
                float yaw = (float) Math.atan2(tx, tz);
                stand[line * PER_LINE + i] = new float[]{path[i][0], path[i][1], yaw};
                threats.add(new Hit.Rect(path[i][0] + tx * 1.35f, path[i][1] + tz * 1.35f, 0.62f * wide, 1.3f, yaw,
                        0, 3), falls(wave, line, i) + 4, 3);
            }
            // The last one down sends a ripple along the floor
            float[] end = path[PER_LINE];
            int when = falls(wave, line, PER_LINE - 1) + 10;
            for (int k = 0; k < 18; k++) {
                threats.addUnmarked(new Hit.Ring(end[0], end[1], 1 + k * 0.42f, 0.5f, 0, 0.7f), when + k, 1);
            }
        }
    }

    @Override
    protected void run(int t, Frame f) {
        if (built < waves && t == starts(built)) {
            builtAt = t;
            lay(built);
            built++;
        }
        int wave = built - 1;
        for (int line = 0; line < lines; line++) {
            for (int i = 0; i < PER_LINE; i++) {
                Bone bone = dominoes[line * PER_LINE + i];
                float[] at = stand[line * PER_LINE + i];
                if (wave < 0 || at == null) {
                    f.bone(bone).hide();
                    continue;
                }
                int fall = falls(wave, line, i);
                float up = smooth((t - builtAt - i) / 12f);
                float down = clamp01((t - fall) / 6f);
                float gone = smooth((t - (builtAt + period - 10)) / 8f);
                put(f, bone, at[0], -2.8f * (1 - up) - 2.8f * gone, at[1]).rotY(at[2]).rotX(down * down * 1.5f);
                if (t == fall + 5) {
                    float x = at[0] + sin(at[2]) * 2.4f, z = at[1] + cos(at[2]) * 2.4f;
                    f.sound("block.wood.hit", x, 0.3f, z, 3, 0.6f + i * 0.05f);
                    f.particle("POOF", x, 0.2f, z, 6, 0.4f);
                }
            }
            if (wave < 0) continue;
            float[] end = stand[line * PER_LINE + PER_LINE - 1];
            int when = falls(wave, line, PER_LINE - 1) + 10;
            int since = t - when;
            if (since >= 0 && since < 18 && since % 2 == 0) {
                float x = end[0] + sin(end[2]) * GAP, z = end[1] + cos(end[2]) * GAP;
                float r = 1 + since * 0.42f;
                for (int k = 0; k < 16; k++) {
                    double a = TAU * k / 16;
                    f.dust(0xC0C0D0, x + sin(a) * r, 0.2f, z + cos(a) * r, 1, 0, 1.2f);
                }
            }
        }
        // The finger that starts it all
        boolean flicking = false;
        if (wave >= 0 && stand[0] != null) {
            int since = t - falls(wave, 0, 0);
            if (since > -24 && since < 10) {
                flicking = true;
                float[] at = stand[0];
                float back = since < -4 ? 1.6f : Math.max(0.3f, -since * 0.4f);
                put(f, finger, at[0] - sin(at[2]) * back, 0.5f + (since > 2 ? since * 0.6f : 0),
                        at[1] - cos(at[2]) * back).rotY(at[2]).rotX(since < -4 ? -0.4 : 0.35);
                if (since == -22) f.sound("entity.warden.heartbeat", at[0], 2, at[1], 3, 1.2f);
                if (since == -1) f.sound("block.note_block.hat", at[0], 2, at[1], 3, 0.6f);
            }
        }
        if (!flicking) hide(f, finger);
        if (t == 4) f.notice("Get off the lines before they reach you", 0xE0E0FF);
    }

    @Override
    public int immunityTicks() {
        return 16;
    }
}
