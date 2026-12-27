package com.blockforge.chaoscraft.modes.bluemoon.attacks.display;

import com.blockforge.chaoscraft.api.rig.*;
import org.joml.Vector3f;

import java.util.List;
import java.util.function.IntFunction;

/** Shapes, effects and the dodge planner shared by the Blue Moon display and scenery attacks. */
public final class MoonKit {
    private MoonKit() {}

    public static final int FROST = 0x8FDBFF;
    public static final int TIDE = 0x3A7BFF;
    public static final int BLOOD = 0xFF3040;
    public static final int VIOLET = 0xB070FF;
    public static final int SILVER = 0xE8F4FF;
    public static final int GOLD = 0xFFD866;
    public static final float PI = (float) Math.PI;
    public static final float TAU = (float) (Math.PI * 2);

    public static float sin(double a) {
        return (float) Math.sin(a);
    }

    public static float cos(double a) {
        return (float) Math.cos(a);
    }

    public static float clamp(float v, float low, float high) {
        return Math.max(low, Math.min(high, v));
    }

    public static float smooth(float v) {
        float t = clamp(v, 0, 1);
        return t * t * (3 - 2 * t);
    }

    public static float lerp(float a, float b, float t) {
        return a + (b - a) * t;
    }

    /** 0 = +z, positive toward +x. */
    public static float heading(float x, float z) {
        return (float) Math.atan2(x, z);
    }

    public static float far(float x1, float z1, float x2, float z2) {
        return (float) Math.hypot(x2 - x1, z2 - z1);
    }

    // ---- blocks ----

    public static Part box(String block, float x, float y, float z, float sx, float sy, float sz) {
        return Part.box(block, x, y, z, sx, sy, sz).ghost();
    }

    public static Bone ghosts(Bone bone, List<Part> parts) {
        for (Part part : parts) bone.add(part.ghost());
        return bone;
    }

    /** A ball of turned cubes, good up to a couple of blocks across. */
    public static Bone orb(Bone bone, String block, float radius, float x, float y, float z) {
        for (Part part : Shapes.orb(block, radius)) {
            part.center.add(x, y, z);
            bone.add(part.ghost());
        }
        return bone;
    }

    /** A hollow ball of tiles, for big round things. */
    public static Bone ball(Bone bone, String block, float radius, int tiles, float x, float y, float z) {
        for (Part part : Shapes.sphere(block, radius, tiles)) {
            part.center.add(x, y, z);
            bone.add(part.ghost());
        }
        return bone;
    }

    /** A ball with a few dark craters. */
    public static Bone moon(Bone bone, String body, String crater, float radius, float x, float y, float z) {
        orb(bone, body, radius, x, y, z);
        float[][] spots = {{0.4f, 0.5f, -0.75f}, {-0.6f, -0.1f, -0.8f}, {0.15f, -0.6f, -0.8f}, {0.9f, 0.1f, 0.4f}};
        for (int i = 0; i < spots.length; i++) {
            Vector3f n = new Vector3f(spots[i][0], spots[i][1], spots[i][2]).normalize();
            float side = radius * (0.34f + 0.08f * (i % 3));
            Part part = box(crater, x + n.x * radius, y + n.y * radius, z + n.z * radius, side, side, radius * 0.16f);
            part.rot.rotationTo(new Vector3f(0, 0, 1), n);
            bone.add(part);
        }
        return bone;
    }

    public static Bone ring(Bone bone, String block, float radius, int segments, float width, float height, float y) {
        return ghosts(bone, Shapes.ring(block, radius, segments, width, height, y));
    }

    /** A thick bar between two points of the bone. */
    public static Bone beam(Bone bone, String block, float x1, float y1, float z1, float x2, float y2, float z2,
                            float thick) {
        bone.add(Shapes.beam(block, new Vector3f(x1, y1, z1), new Vector3f(x2, y2, z2), thick).ghost());
        return bone;
    }

    /** A spike of ice, its foot at (x, y, z). */
    public static Bone spike(Bone bone, String block, String tip, float x, float y, float z, float height, float width) {
        bone.add(box(block, x, y + height * 0.2f, z, width, height * 0.4f, width).rotY(0.5 + x));
        bone.add(box(block, x, y + height * 0.52f, z, width * 0.66f, height * 0.36f, width * 0.66f).rotY(1.2 + z));
        bone.add(box(tip, x, y + height * 0.83f, z, width * 0.32f, height * 0.34f, width * 0.32f).rotY(0.8));
        return bone;
    }

    public static Bone star(Bone bone, String block, float x, float y, float z, float size) {
        bone.add(box(block, x, y, z, size * 0.45f, size * 0.45f, size * 0.45f).rotY(PI / 4).rotX(PI / 4));
        bone.add(box(block, x, y, z, size * 1.5f, size * 0.13f, size * 0.13f));
        bone.add(box(block, x, y, z, size * 0.13f, size * 1.5f, size * 0.13f));
        bone.add(box(block, x, y, z, size * 0.13f, size * 0.13f, size * 1.5f));
        return bone;
    }

    /** A bar one block long along +z, to be stretched between two points with {@link #stretch}. */
    public static Bone link(Bone bone, String block, float thick) {
        bone.add(box(block, 0, 0, 0.5f, thick, thick, 1));
        return bone;
    }

    public static void stretch(Frame.State state, float x1, float y1, float z1, float x2, float y2, float z2) {
        Vector3f d = new Vector3f(x2 - x1, y2 - y1, z2 - z1);
        float length = d.length();
        if (length < 0.01f) {
            state.hide();
            return;
        }
        state.visible = true;
        state.at(x1, y1, z1).rot.rotationTo(new Vector3f(0, 0, 1), d.div(length));
        state.scale(1, 1, length);
    }

    /** A bone to be posed, shown even if it was put away earlier in the same tick. */
    public static Frame.State on(Frame f, Bone bone) {
        Frame.State state = f.bone(bone);
        state.visible = true;
        return state;
    }

    // ---- effects ----

    public static void dustRing(Frame f, int rgb, float x, float y, float z, float radius, int points) {
        for (int i = 0; i < points; i++) {
            float a = TAU * i / points;
            f.dust(rgb, x + sin(a) * radius, y, z + cos(a) * radius, 1, 0, 1.2f);
        }
    }

    public static void dustLine(Frame f, int rgb, float x1, float y1, float z1, float x2, float y2, float z2, int points) {
        for (int i = 0; i <= points; i++) {
            float t = i / (float) points;
            f.dust(rgb, lerp(x1, x2, t), lerp(y1, y2, t), lerp(z1, z2, t), 1, 0, 1.1f);
        }
    }

    public static void burst(Frame f, float x, float y, float z, float volume) {
        f.sound("entity.generic.explode", x, y, z, volume, 0.8f);
        f.sound("block.glass.break", x, y, z, volume, 0.5f);
        f.particle("EXPLOSION", x, y, z, 3, 0.8f);
        f.particle("SNOWFLAKE", x, y + 0.2f, z, 24, 1.1f);
    }

    public static void chime(Frame f, float x, float y, float z, float volume, float pitch) {
        f.sound("block.amethyst_block.chime", x, y, z, volume, pitch);
        f.particle("END_ROD", x, y, z, 6, 0.4f);
    }

    // ---- the way out ----

    private static final int LOOK = 36;
    private static final float[] REACHES = {0.7f, 1.6f, 2.7f, 4f, 5.5f, 7f};

    /**
     * The dodge for attacks that also want the player somewhere: of the spots around, the one that stays
     * clear longest and lies nearest the wish, jumping low zones and ducking high ones on the way.
     */
    public static Coach plan(IntFunction<List<Hit>> danger, int t, Actor me, Fence yard, float wishX, float wishZ,
                             String tip) {
        float px = me.pos.x, pz = me.pos.z;
        float[] best = {px, pz};
        float score = -Float.MAX_VALUE;
        Actor probe = new Actor(me.id);
        boolean airborne = me.air > 0.001f;
        int cover = airborne ? cover(me.air) : -100;
        for (int i = -2; i < REACHES.length * 12; i++) {
            float x = px, z = pz;
            if (i == -1) {
                x = wishX;
                z = wishZ;
            } else if (i >= 0) {
                x += sin(TAU * (i % 12) / 12) * REACHES[i / 12];
                z += cos(TAU * (i % 12) / 12) * REACHES[i / 12];
            }
            if (yard != null && !yard.contains(x, z, -0.15f)) continue;
            float away = far(x, z, wishX, wishZ);
            // Not worth walking through if it could not win even staying clear all the way
            if (LOOK * 100 - away <= score) continue;
            float value = survives(danger, t, probe, cover, px, pz, x, z) * 100 - away;
            if (value > score) {
                score = value;
                best = new float[]{x, z};
            }
        }
        float dx = best[0] - px, dz = best[1] - pz;
        float left = Math.max(0.001f, (float) Math.hypot(dx, dz));
        float step = Math.min(0.28f, left) / left;
        float[][] ways = {{me.velocity.x, me.velocity.z}, {dx * step, dz * step}, {0, 0}};
        boolean jump = false, standing = false, walking = false, duck = false;
        for (int k = 0; k <= 2; k++) {
            List<Hit> zones = danger.apply(t + k);
            Hit[] before = HitMath.pair(zones, danger.apply(t + k - 1));
            for (float[] way : ways) {
                boolean stood = way[0] == 0 && way[1] == 0;
                // Where this tick's step, and k more like it, would put you
                probe.pos.set(px + way[0] * (k + 1), 0, pz + way[1] * (k + 1));
                float wx = probe.pos.x, wz = probe.pos.z;
                for (int h = 0; h < zones.size(); h++) {
                    Hit hit = zones.get(h);
                    if (!low(hit) && !high(hit)) continue;
                    // Duck a little early: a graze costs as much as a hit
                    for (int m = 0; m < (high(hit) ? 5 : 1); m++) {
                        probe.pos.set(wx + (m == 1 ? 0.2f : m == 2 ? -0.2f : 0), 0, wz + (m == 3 ? 0.2f : m == 4 ? -0.2f : 0));
                        if (!HitMath.touches(hit, before[h], probe, List.of())) continue;
                        if (high(hit)) duck = true;
                        else if (me.air <= 0.001f) {
                            walking |= !stood;
                            // Too late to jump what is already there
                            if (k > 0) {
                                jump = true;
                                standing |= stood;
                            }
                        }
                    }
                }
                probe.pos.set(wx, 0, wz);
            }
        }
        // Hop on the spot rather than run along with a ring, when the spot is otherwise sound:
        // and only once it is nearly on you there
        if ((jump || walking || airborne) && survives(danger, t, probe, cover, px, pz, px, pz) >= 14) {
            best = new float[]{px, pz};
            jump = standing;
        }
        return new Coach(best[0], best[1], jump, duck, true, jump ? "Jump!" : duck ? "Duck!" : tip);
    }

    /** Ticks a player heading for (tx, tz) stays clear of everything that cannot be jumped or ducked. */
    private static int survives(IntFunction<List<Hit>> danger, int t, Actor probe, int cover, float x, float z,
                                float tx, float tz) {
        List<Hit> before = danger.apply(t - 1);
        int under = 0;
        // Low zones up to coverTo are cleared by a jump; the next jump cannot be there before again
        int coverTo = cover, again = cover > -100 ? Math.max(3, cover + 8) : -100;
        boolean crouched = false;
        for (int k = 0; k < LOOK; k++) {
            float dx = tx - x, dz = tz - z;
            float left = (float) Math.hypot(dx, dz);
            if (left > 0.001f) {
                // Under something overhead you can only creep
                float step = Math.min(crouched ? 0.065f : 0.27f, left) / left;
                x += dx * step;
                z += dz * step;
            }
            crouched = false;
            List<Hit> now = danger.apply(t + k);
            if (!now.isEmpty()) {
                Hit[] earlier = HitMath.pair(now, before);
                float room = k < 3 ? 0.06f : 0.2f;
                boolean skimmed = false;
                for (int h = 0; h < now.size(); h++) {
                    Hit hit = now.get(h);
                    if (high(hit)) {
                        probe.pos.set(x, 0, z);
                        crouched |= HitMath.touches(hit, earlier[h], probe, List.of());
                        continue;
                    }
                    if (low(hit)) {
                        probe.pos.set(x, 0, z);
                        skimmed |= HitMath.touches(hit, earlier[h], probe, List.of());
                        continue;
                    }
                    for (int m = 0; m < 5; m++) {
                        probe.pos.set(x + (m == 1 ? room : m == 2 ? -room : 0), 0, z + (m == 3 ? room : m == 4 ? -room : 0));
                        if (HitMath.touches(hit, earlier[h], probe, List.of())) return k;
                    }
                }
                // A low one can be jumped, but not if it stays under you longer than a jump lasts
                under = skimmed ? under + 1 : 0;
                if (under > 6) return k;
                // Nor a second one that arrives before you are back on your feet
                if (skimmed && k > coverTo) {
                    if (k < again) return k;
                    coverTo = k + 6;
                    again = k + 14;
                }
            } else {
                under = 0;
            }
            before = now;
        }
        return LOOK;
    }

    /** For how many more ticks a player already this high stays above a low zone. */
    private static int cover(float air) {
        // Heights through one jump, tick by tick
        float[] arc = {0.42f, 0.753f, 1.001f, 1.166f, 1.249f, 1.252f, 1.177f, 1.025f, 0.797f};
        int at = -1;
        float near = 0.03f;
        for (int i = 0; i < arc.length; i++) {
            if (Math.abs(air - arc[i]) < near) {
                near = Math.abs(air - arc[i]);
                at = i;
            }
        }
        return at < 0 ? -1 : 7 - at;
    }

    private static boolean low(Hit hit) {
        return edge(hit, false) <= 0.9f;
    }

    private static boolean high(Hit hit) {
        return edge(hit, true) >= 1.5f;
    }

    private static float edge(Hit hit, boolean bottom) {
        return switch (hit) {
            case Hit.Ring r -> bottom ? r.yMin() : r.yMax();
            case Hit.Circle c -> bottom ? c.yMin() : c.yMax();
            case Hit.Sector s -> bottom ? s.yMin() : s.yMax();
            case Hit.Lane l -> bottom ? l.yMin() : l.yMax();
            case Hit.Rect r -> bottom ? r.yMin() : r.yMax();
            default -> bottom ? 0 : 4;
        };
    }
}
