package com.blockforge.chaoscraft.modes.doom.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

/**
 * Two lines of powder kegs burn inward toward the great keg in the middle. Punch a keg ahead of each
 * flame to break the line, stay out of the blasts, or the great keg takes the whole yard with it.
 */
public class PowderKegChain extends DoomZones {
    private static final float YARD = 10;
    private static final int KEGS = 5;

    private Bone mother;
    private Bone[][] kegs, fuses;
    private Bone[] flames;
    private float[][][][] spots;
    private int[][] cut;
    private int rounds;

    @Override
    protected void build() {
        rounds = Math.round(stage.option("rounds"));
        spots = new float[rounds][2][KEGS][];
        cut = new int[rounds][2];
        for (int r = 0; r < rounds; r++) {
            double base = stage.random.nextDouble() * Kit.TAU;
            float twist = stage.random.nextBoolean() ? 0.62f : -0.62f;
            for (int c = 0; c < 2; c++) {
                cut[r][c] = KEGS;
                for (int i = 0; i < KEGS; i++) {
                    double a = base + c * Math.PI + i * twist;
                    float d = 8.6f - i * 1.3f;
                    spots[r][c][i] = new float[]{sin(a) * d, cos(a) * d};
                }
            }
        }
        kegs = new Bone[2][KEGS];
        fuses = new Bone[2][KEGS];
        flames = new Bone[2];
        for (int c = 0; c < 2; c++) {
            for (int i = 0; i < KEGS; i++) {
                Bone keg = bone();
                keg.add(Kit.block("barrel", 0, 0.65f, 0, 0.95f, 1.3f, 0.95f));
                keg.add(Kit.block("barrel", 0, 0.65f, 0, 0.94f, 1.29f, 0.94f).rotY(Math.PI / 4));
                keg.add(Kit.block("iron_block", 0, 0.3f, 0, 1.18f, 0.12f, 1.18f));
                keg.add(Kit.block("iron_block", 0, 1.0f, 0, 1.18f, 0.12f, 1.18f));
                keg.add(Kit.block(c == 0 ? "red_concrete" : "orange_concrete", 0, 1.34f, 0, 0.7f, 0.1f, 0.7f));
                kegs[c][i] = keg;
                Bone fuse = bone();
                fuse.add(Kit.block("black_wool", 0, 0.07f, 0.5f, 0.14f, 0.12f, 1));
                fuses[c][i] = fuse;
            }
            flames[c] = bone();
            flames[c].add(Kit.block("shroomlight", 0, 0.25f, 0, 0.3f, 0.3f, 0.3f).glow(0xFFAA00));
            flames[c].add(Kit.block("orange_stained_glass", 0, 0.5f, 0, 0.2f, 0.45f, 0.2f).rotY(0.78));
        }
        mother = bone();
        mother.add(Kit.block("barrel", 0, 1.5f, 0, 2.2f, 3, 2.2f));
        mother.add(Kit.block("barrel", 0, 1.5f, 0, 2.18f, 2.98f, 2.18f).rotY(Math.PI / 4));
        for (float y : new float[]{0.5f, 1.5f, 2.5f}) {
            mother.add(Kit.block("netherite_block", 0, y, 0, 2.75f, 0.2f, 2.75f));
            mother.add(Kit.block("netherite_block", 0, y, 0, 2.74f, 0.19f, 2.74f).rotY(Math.PI / 4));
        }
        mother.add(Kit.block("redstone_block", 0, 3.2f, 0, 0.8f, 0.4f, 0.8f).glow(0xFF0000));
        mother.add(Kit.block("tnt", 0, 3.65f, 0, 0.7f, 0.5f, 0.7f));
        rail(fence(0));
    }

    @Override
    public Fence fence(int t) {
        return Fence.circle(0, 0, YARD);
    }

    private int gap() {
        return ticks(stage.option("fuse-ticks"));
    }

    private int round() {
        return KEGS * gap() + gap() / 2 + ticks(48);
    }

    private int starts(int r) {
        return Math.max(1, stage.warn() - 16) + r * round();
    }

    /** When the flame of a line reaches a keg; KEGS is the great keg. */
    private int reaches(int r, int c, int i) {
        return starts(r) + ticks(34) + i * gap() + c * gap() / 2;
    }

    @Override
    public int duration() {
        return reaches(rounds - 1, 1, KEGS) + 20;
    }

    private float blast() {
        return 2.9f * Math.max(0.8f, Math.min(1.15f, stage.size()));
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        for (int r = 0; r < rounds; r++) {
            for (int c = 0; c < 2; c++) {
                for (int i = 0; i < cut[r][c]; i++) {
                    int at = reaches(r, c, i);
                    if (t >= at && t < at + 3) {
                        hits.add(new Hit.Circle(spots[r][c][i][0], spots[r][c][i][1], blast(), 0, 3));
                    }
                }
                int end = reaches(r, c, KEGS);
                if (cut[r][c] == KEGS && t >= end && t < end + 3) hits.add(new Hit.Circle(0, 0, 16, 0, 5));
            }
        }
        return hits;
    }

    @Override
    protected int warningColour() {
        return 0xFF3311;
    }

    @Override
    public void onStrike(String id, Actor by) {
        int r = id.charAt(1) - '0';
        int c = id.charAt(2) - '0';
        int i = id.charAt(3) - '0';
        cut[r][c] = Math.min(cut[r][c], i);
        replan();
    }

    private int current(int t) {
        int r = 0;
        while (r < rounds - 1 && t >= starts(r + 1)) r++;
        return r;
    }

    @Override
    protected void draw(int t, Frame f) {
        int r = current(t);
        float up = smooth((t - starts(r)) / 10f);
        for (int c = 0; c < 2; c++) {
            for (int i = 0; i < KEGS; i++) {
                float[] at = spots[r][c][i];
                boolean dud = i == cut[r][c];
                boolean gone = i < cut[r][c] && t >= reaches(r, c, i);
                Frame.State keg = put(f, kegs[c][i], at[0], -1.5f * (1 - up), at[1]).rotY(i);
                if (dud) keg.rotZ(1.45f);
                if (gone || t < starts(r)) keg.hide();
                float[] to = i + 1 < KEGS ? spots[r][c][i + 1] : new float[]{0, 0};
                float dx = to[0] - at[0], dz = to[1] - at[1];
                Frame.State fuse = put(f, fuses[c][i], at[0], 0, at[1]).rotY(Kit.angle(dx, dz))
                        .scale(1, 1, (float) Math.hypot(dx, dz));
                if (t < starts(r) || i >= cut[r][c] || t >= reaches(r, c, i + 1)) fuse.hide();
                if (t == reaches(r, c, i) && i < cut[r][c]) {
                    burst(f, "EXPLOSION_EMITTER", at[0], 0.8f, at[1], 1, 0);
                    burst(f, "FLAME", at[0], 0.4f, at[1], 30, 1.6f);
                    sound(f, "entity.generic.explode", at[0], at[1], 3f, 0.8f + i * 0.08f);
                }
                // Kegs you can reach for: the next three of each line still ahead of the flame
                int next = 0;
                while (next < KEGS && reaches(r, c, next) <= t) next++;
                if (t >= starts(r) + 8 && i >= next && i < next + 3 && i < cut[r][c] && cut[r][c] == KEGS) {
                    f.target("k" + r + c + i, at[0], 0.7f + ground, at[1], 0.6f);
                }
            }
            // The flame running along the line
            Frame.State flame = put(f, flames[c], 0, 0, 0);
            float run = (t - reaches(r, c, 0)) / (float) gap();
            int i = (int) Math.floor(run);
            boolean stopped = cut[r][c] < KEGS && i >= cut[r][c] - 1;
            if (i < -1 || i >= KEGS || stopped) {
                flame.hide();
            } else {
                float u = run - i;
                float[] from = i < 0 ? new float[]{spots[r][c][0][0] * 1.15f, spots[r][c][0][1] * 1.15f} : spots[r][c][i];
                float[] to = i + 1 < KEGS ? spots[r][c][i + 1] : new float[]{0, 0};
                float x = lerp(from[0], to[0], u), z = lerp(from[1], to[1], u);
                flame.pos.set(x, ground, z);
                flame.rotY(t * 0.6).scale(1 + sin(t * 1.4) * 0.2f);
                if (t % 2 == 0) burst(f, "SMALL_FLAME", x, 0.35f, z, 4, 0.15f);
                if (t % 7 == 0) sound(f, "entity.tnt.primed", x, z, 1.5f, 1.4f);
            }
        }
        boolean blown = false;
        for (int c = 0; c < 2; c++) {
            int end = reaches(r, c, KEGS);
            if (cut[r][c] == KEGS && t >= end) {
                blown = true;
                if (t == end) {
                    burst(f, "EXPLOSION_EMITTER", 0, 2, 0, 8, 5);
                    burst(f, "FLASH", 0, 3, 0, 2, 1);
                    sound(f, "entity.generic.explode", 0, 0, 4f, 0.4f);
                    sound(f, "entity.wither.break_block", 0, 0, 3f, 0.5f);
                }
            }
        }
        float alarm = 0;
        for (int c = 0; c < 2; c++) {
            if (cut[r][c] == KEGS && t > reaches(r, c, KEGS - 1)) alarm = 1;
        }
        Frame.State great = put(f, mother, 0, -3 * (1 - smooth(t / 12f)), 0)
                .scale(1 + alarm * sin(t * 1.6) * 0.06f);
        if (blown) great.hide();
        if (t == starts(r)) {
            sound(f, "item.flintandsteel.use", 0, 0, 3f, 0.6f);
            sound(f, "block.barrel.open", 0, 0, 3f, 0.5f);
            f.notice("Punch a keg ahead of each flame!", 0xFFAA22);
        }
    }

    @Override
    public Coach coach(int t, Actor me) {
        Coach clear = super.coach(t, me);
        int r = current(t);
        if (t < starts(r) + 8) return clear;
        for (int c = 0; c < 2; c++) {
            if (cut[r][c] < KEGS) continue;
            int next = 0;
            while (next < KEGS && reaches(r, c, next) <= t) next++;
            // The first keg far enough ahead of the flame to be punched in time
            for (int i = next; i < Math.min(KEGS, next + 3); i++) {
                if (reaches(r, c, i) <= t + 6) continue;
                float[] at = spots[r][c][i];
                String id = "k" + r + c + i;
                if (clear.x() != null) return clear.striking(id);
                if (me.distanceXZ(at[0], at[1]) <= 3.6f) return clear.striking(id).saying("Punch it!");
                return Coach.run(at[0], at[1], "Cut the burning line!").striking(id);
            }
        }
        return clear;
    }

    @Override
    public int immunityTicks() {
        return 14;
    }
}
