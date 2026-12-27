package com.blockforge.chaoscraft.modes.freezingice.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

import static com.blockforge.chaoscraft.modes.freezingice.attacks.dodge.FrostKit.*;

/**
 * A lake of fishing holes, and something enormous and frozen leaping between them. Bubbles show where
 * it will burst out and crash in: clear both ends, then hop the wave it throws.
 */
public class LeapingPike extends ZoneScript {
    private static final float YARD = 11, APEX = 6;
    private static final int PARTS = 7, HOLES = 7;

    private float[][] holes;
    private int[] from, to;
    private int flight, gap;
    private Bone[] body;
    private Bone lake, rim;

    @Override
    protected void build() {
        float turn = (float) (stage.random.nextDouble() * Math.PI);
        holes = new float[HOLES][];
        holes[0] = new float[]{0, 0};
        for (int i = 1; i < HOLES; i++) {
            double a = turn + i * Math.PI / 3;
            holes[i] = new float[]{sin(a) * 7, cos(a) * 7};
        }
        int leaps = Math.round(stage.option("leaps"));
        from = new int[leaps];
        to = new int[leaps];
        java.util.Arrays.fill(to, -1);
        from[0] = 1 + stage.random.nextInt(HOLES - 1);
        flight = Math.max(20, Math.round(28 / stage.speed()));
        gap = Math.max(26, Math.round(34 / stage.speed()));

        lake = bone();
        for (float[] hole : holes) {
            for (var part : Shapes.disc("black_concrete", 1.5f, 0.05f, 0.03f, 3)) {
                part.center.add(hole[0], 0, hole[1]);
                lake.add(part.ghost());
            }
            for (var part : Shapes.ring("packed_ice", 1.65f, 14, 0.35f, 0.3f, 0.12f)) {
                part.center.add(hole[0], 0, hole[1]);
                lake.add(part.ghost());
            }
        }
        rim = bone();
        FrostKit.rim(rim, YARD + 0.4f);

        float s = clamp(stage.size(), 0.85f, 1.3f);
        body = new Bone[PARTS];
        float[] girth = {1.1f, 1.45f, 1.6f, 1.4f, 1.1f, 0.75f, 0.4f};
        for (int i = 0; i < PARTS; i++) {
            Bone piece = body[i] = bone();
            float g = girth[i] * s;
            box(piece, "prismarine_bricks", 0, 0, 0, g, g, 1.15f);
            box(piece, "packed_ice", 0, g * 0.5f, 0, g * 0.7f, 0.22f, 1.1f);
            box(piece, "white_concrete", 0, -g * 0.45f, 0, g * 0.75f, 0.2f, 1.1f);
            if (i == 0) {
                box(piece, "dark_prismarine", 0, 0.15f, 0.8f, g * 0.8f, g * 0.45f, 0.8f);
                box(piece, "white_concrete", 0, -g * 0.35f, 0.8f, g * 0.7f, 0.18f, 0.9f).rotX(0.35);
                for (int side = -1; side <= 1; side += 2) {
                    box(piece, "sea_lantern", side * g * 0.5f, g * 0.2f, 0.3f, 0.2f, 0.35f, 0.35f).glow(0x66FFFF);
                    for (int k = 0; k < 3; k++) {
                        box(piece, "quartz_block", side * g * 0.28f, -g * 0.14f, 0.55f + k * 0.25f, 0.1f, 0.28f, 0.1f);
                    }
                }
            } else if (i == 2 || i == 4) {
                for (int side = -1; side <= 1; side += 2) {
                    box(piece, "light_blue_stained_glass", side * g * 0.85f, -0.2f, 0, g * 0.8f, 0.1f, 0.7f)
                            .rotZ(side * -0.5);
                }
                box(piece, "blue_ice", 0, g * 0.85f, -0.1f, 0.16f, g * 0.6f, 0.7f).rotX(-0.4);
            } else if (i == PARTS - 1) {
                box(piece, "blue_ice", 0, 0.55f, -0.7f, 0.16f, 1.2f, 0.6f).rotX(0.6);
                box(piece, "blue_ice", 0, -0.55f, -0.7f, 0.16f, 1.2f, 0.6f).rotX(-0.6);
            }
        }
    }

    private int leapAt(int i) {
        return stage.warn() + lead() + i * (flight + gap);
    }

    @Override
    public int duration() {
        return leapAt(from.length) + 10;
    }

    @Override
    public Fence fence(int t) {
        return Fence.circle(0, 0, YARD);
    }

    /** The point on the leap arc, u from 0 (out of one hole) to 1 (into the other). */
    private float[] arc(int i, float u) {
        float[] a = holes[from[i]], b = holes[to[i]];
        return new float[]{lerp(a[0], b[0], u), 4 * APEX * u * (1 - u) - 0.6f, lerp(a[1], b[1], u)};
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        for (int i = 0; i < from.length; i++) {
            if (to[i] < 0) continue;
            int since = t - leapAt(i);
            float[] a = holes[from[i]], b = holes[to[i]];
            if (since >= 0 && since < 4) hits.add(new Hit.Circle(a[0], a[1], 2.1f, 0, 3));
            if (since >= flight && since < flight + 3) hits.add(new Hit.Circle(b[0], b[1], 2.3f, 0, 3));
            int ring = since - flight - 3;
            if (ring >= 0) {
                float r = 2.3f + ring * 0.3f;
                if (r < 8) hits.add(new Hit.Ring(b[0], b[1], r, 0.5f, 0, 0.6f));
            }
        }
        return hits;
    }

    /** Picks the far end of a leap: the hole nearest to whoever it is after. */
    private void aim(int i) {
        Actor prey = stage.actors.get(i % stage.actors.size());
        int best = -1;
        float near = Float.MAX_VALUE;
        for (int h = 0; h < HOLES; h++) {
            if (h == from[i]) continue;
            float d = length(prey.pos.x - holes[h][0], prey.pos.z - holes[h][1]);
            if (d < near) {
                near = d;
                best = h;
            }
        }
        to[i] = best;
        if (i + 1 < from.length) from[i + 1] = best;
    }

    @Override
    protected void show(int t, Frame f) {
        float rise = smooth(t / 18f);
        f.bone(rim).at(0, -1.2f * (1 - rise), 0);
        f.bone(lake).at(0, -0.3f * (1 - rise), 0);
        int now = -1;
        for (int i = 0; i < from.length; i++) {
            if (t == leapAt(i) - lead()) {
                aim(i);
                replan();
                float[] a = holes[from[i]], b = holes[to[i]];
                f.sound("block.bubble_column.upwards_ambient", a[0], 0, a[1], 4f, 0.6f);
                f.sound("entity.elder_guardian.ambient", b[0], 0, b[1], 2f, 0.6f);
            }
            if (to[i] < 0) continue;
            int since = t - leapAt(i);
            float[] a = holes[from[i]], b = holes[to[i]];
            if (since >= -lead() && since < 0 && t % 3 == 0) {
                f.particle("BUBBLE_POP", a[0], 0.3f, a[1], 20, 1);
                f.particle("SPLASH", a[0], 0.3f, a[1], 15, 1);
                f.dust(0xFF5040, b[0], 0.3f, b[1], 8, 1, 1.4f);
            }
            if (since == 0 || since == flight) {
                float[] at = since == 0 ? a : b;
                thud(f, at[0], at[1]);
                f.sound("entity.generic.splash", at[0], 0.5f, at[1], 4f, 0.5f);
                f.particle("SPLASH", at[0], 1, at[1], 120, 1.5f);
                chill(f, 3, at[0], at[1], 4);
            }
            int ring = since - flight - 3;
            if (ring >= 0 && 2.3f + ring * 0.3f < 8) {
                float r = 2.3f + ring * 0.3f;
                for (int k = 0; k < 28; k++) {
                    double angle = Math.PI * 2 * k / 28;
                    f.particle("SPLASH", b[0] + sin(angle) * r, 0.25f, b[1] + cos(angle) * r, 3, 0.15f);
                    f.dust(0xBFEFFF, b[0] + sin(angle) * r, 0.2f, b[1] + cos(angle) * r, 1, 0.1f, 1.5f);
                }
            }
            if (since >= 0 && since <= flight + 8) now = i;
        }
        for (int p = 0; p < PARTS; p++) {
            Frame.State piece = f.bone(body[p]);
            if (now < 0) {
                piece.hide();
                continue;
            }
            float u = (t - leapAt(now)) / (float) flight - p * 0.055f;
            if (u < 0 || u > 1) {
                piece.hide();
                continue;
            }
            float[] at = arc(now, u), ahead = arc(now, u + 0.03f);
            float flat = length(ahead[0] - at[0], ahead[2] - at[2]);
            piece.at(at[0], at[1], at[2]).rotY(heading(ahead[0] - at[0], ahead[2] - at[2]))
                    .rotX(-Math.atan2(ahead[1] - at[1], flat));
            if (p == 0 && t % 2 == 0) frost(f, at[0], at[1], at[2], 8, 0.8f);
        }
    }
}
