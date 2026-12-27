package com.blockforge.chaoscraft.modes.bluemoon.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;
import org.joml.Vector3f;

import java.util.List;
import java.util.function.IntFunction;

/** The shapes and effects the Blue Moon attacks are built from. All blocks are looks only. */
final class Lunar {
    private Lunar() {}

    static final int FROST = 0x8FDBFF;
    static final int TIDE = 0x3A7BFF;
    static final int BLOOD = 0xFF3040;
    static final int VIOLET = 0xB070FF;
    static final int SILVER = 0xE8F4FF;
    static final float PI = (float) Math.PI;
    static final float TAU = (float) (Math.PI * 2);

    static Part box(String block, float x, float y, float z, float sx, float sy, float sz) {
        return Part.box(block, x, y, z, sx, sy, sz).ghost();
    }

    static Bone ghosts(Bone bone, List<Part> parts) {
        for (Part part : parts) bone.add(part.ghost());
        return bone;
    }

    /** A ball of turned cubes at a spot inside the bone. */
    static Bone orb(Bone bone, String block, float radius, float x, float y, float z) {
        for (Part part : Shapes.orb(block, radius)) {
            part.center.add(x, y, z);
            bone.add(part.ghost());
        }
        return bone;
    }

    /** A true sphere with dark craters pressed into it. */
    static Bone moon(Bone bone, String body, String crater, float radius, int tiles) {
        ghosts(bone, Shapes.sphere(body, radius, tiles));
        float[][] spots = {{0.5f, 0.4f, -0.75f}, {-0.6f, 0.1f, -0.8f}, {0.1f, -0.55f, -0.82f},
                {0.8f, -0.2f, 0.55f}, {-0.4f, 0.7f, 0.6f}, {-0.75f, -0.45f, 0.45f}, {0.2f, 0.95f, -0.2f}};
        for (int i = 0; i < spots.length; i++) {
            Vector3f n = new Vector3f(spots[i][0], spots[i][1], spots[i][2]).normalize();
            float side = radius * (0.24f + 0.08f * (i % 3));
            Part part = box(crater, n.x * radius * 1.05f, n.y * radius * 1.05f, n.z * radius * 1.05f, side, side, 0.14f);
            part.rot.rotationTo(new Vector3f(0, 0, 1), n);
            bone.add(part);
        }
        return bone;
    }

    /** A flat crescent blade, centred on the bone, its back towards +z. */
    static Bone crescent(Bone bone, String body, String edge, float radius, float width, float y, int pieces) {
        double span = Math.PI * 1.3;
        float length = (float) (radius * span / pieces) * 1.15f;
        for (int i = 0; i < pieces; i++) {
            double a = -span / 2 + span * (i + 0.5) / pieces;
            float w = width * (float) Math.max(0.16, Math.cos(a / span * Math.PI));
            float mid = radius - w / 2;
            Part blade = box(body, sin(a) * mid, y, cos(a) * mid, length, 0.24f, w).rotY(a);
            blade.center.z -= radius * 0.55f;
            Part rim = box(edge, sin(a) * radius, y, cos(a) * radius, length, 0.14f, 0.16f).rotY(a);
            rim.center.z -= radius * 0.55f;
            bone.add(blade);
            bone.add(rim);
        }
        return bone;
    }

    /** A many-pointed star. */
    static Bone star(Bone bone, String block, float x, float y, float z, float size) {
        bone.add(box(block, x, y, z, size * 0.45f, size * 0.45f, size * 0.45f).rotY(PI / 4).rotX(PI / 4));
        bone.add(box(block, x, y, z, size * 1.5f, size * 0.13f, size * 0.13f));
        bone.add(box(block, x, y, z, size * 0.13f, size * 1.5f, size * 0.13f));
        bone.add(box(block, x, y, z, size * 0.13f, size * 0.13f, size * 1.5f));
        return bone;
    }

    /** A spike of ice standing on the floor. */
    static Bone spike(Bone bone, String block, String tip, float x, float z, float height, float width) {
        bone.add(box(block, x, height * 0.2f, z, width, height * 0.4f, width).rotY((x + z) * 1.7));
        bone.add(box(block, x, height * 0.52f, z, width * 0.66f, height * 0.36f, width * 0.66f).rotY((x - z) * 2.3));
        bone.add(box(tip, x, height * 0.83f, z, width * 0.32f, height * 0.34f, width * 0.32f).rotY(0.8));
        return bone;
    }

    /** A bar one block long along +z, to be stretched between two points with {@link #stretch}. */
    static Bone link(Bone bone, String block, float thick) {
        bone.add(box(block, 0, 0, 0.5f, thick, thick, 1));
        return bone;
    }

    static void stretch(Frame.State state, float x1, float y1, float z1, float x2, float y2, float z2) {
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
    static Frame.State on(Frame f, Bone bone) {
        Frame.State state = f.bone(bone);
        state.visible = true;
        return state;
    }

    /** A thin circle on the floor. */
    static Bone floorRing(Bone bone, String block, float radius, int segments) {
        return ghosts(bone, Shapes.ring(block, radius, segments, 0.2f, 0.07f, 0.06f));
    }

    /** A heavy impact: stone and frost thrown up. */
    static void impact(Frame f, float x, float z, float volume) {
        f.sound("entity.generic.explode", x, 0.5f, z, volume, 0.7f);
        f.sound("block.glass.break", x, 0.5f, z, volume, 0.5f);
        f.particle("EXPLOSION", x, 0.5f, z, 3, 0.8f);
        f.particle("SNOWFLAKE", x, 0.6f, z, 30, 1.1f);
    }

    static void frost(Frame f, float x, float y, float z, float volume) {
        f.sound("block.amethyst_block.chime", x, y, z, volume, 0.6f);
        f.particle("SNOWFLAKE", x, y, z, 10, 0.5f);
    }

    /** Whether a zone can be jumped over, or ducked under. */
    private static boolean low(Hit hit) {
        return height(hit, false) <= 0.9f;
    }

    private static boolean high(Hit hit) {
        return height(hit, true) >= 1.5f;
    }

    private static float height(Hit hit, boolean bottom) {
        return switch (hit) {
            case Hit.Ring r -> bottom ? r.yMin() : r.yMax();
            case Hit.Circle c -> bottom ? c.yMin() : c.yMax();
            case Hit.Sector s -> bottom ? s.yMin() : s.yMax();
            case Hit.Lane l -> bottom ? l.yMin() : l.yMax();
            case Hit.Rect r -> bottom ? r.yMin() : r.yMax();
            default -> bottom ? 0 : 4;
        };
    }

    /**
     * The dodge for attacks that also want the player somewhere: of the spots around, the one that stays
     * clear longest and lies nearest the wish, jumping and ducking what can be on the way.
     */
    static Coach plan(IntFunction<List<Hit>> danger, int t, Actor me, Fence yard, float wishX, float wishZ, String tip) {
        return plan(danger, t, me, yard, wishX, wishZ, 0, tip);
    }

    /** As {@link #plan}, on floor that carries the player toward +z by {@code drift} a tick. */
    static Coach plan(IntFunction<List<Hit>> danger, int t, Actor me, Fence yard, float wishX, float wishZ,
                      float drift, String tip) {
        float[] carried = {0, drift};
        return plan(danger, t, me, yard, wishX, wishZ, (x, z) -> carried, tip);
    }

    /** How far something pulling or carrying a player moves them in a tick, from where they are. */
    interface Flow {
        float[] at(float x, float z);
    }

    static Coach plan(IntFunction<List<Hit>> danger, int t, Actor me, Fence yard, float wishX, float wishZ,
                      Flow flow, String tip) {
        return plan(danger, t, me, yard, wishX, wishZ, flow, 0, tip);
    }

    /**
     * {@code steady}: how strongly, under threat, it keeps to the way it is already running. Stops it
     * dithering between two equally good exits while a zone closes.
     */
    static Coach plan(IntFunction<List<Hit>> danger, int t, Actor me, Fence yard, float wishX, float wishZ,
                      Flow flow, float steady, String tip) {
        float px = me.pos.x, pz = me.pos.z;
        float[] best = {px, pz};
        float score = -Float.MAX_VALUE;
        Actor probe = new Actor(me.id);
        float moving = (float) Math.hypot(me.velocity.x, me.velocity.z);
        boolean threatened = false;
        for (int i = -2; i < 60; i++) {
            float x = px, z = pz;
            if (i == -1) {
                x = wishX;
                z = wishZ;
            } else if (i >= 0) {
                float far = new float[]{0.7f, 1.6f, 2.7f, 4f, 5.5f}[i / 12];
                x += sin(TAU * (i % 12) / 12) * far;
                z += cos(TAU * (i % 12) / 12) * far;
            }
            if (yard != null && !yard.contains(x, z, -0.2f)) continue;
            float lean = 0;
            float away = (float) Math.hypot(x - px, z - pz);
            if (steady > 0 && threatened && moving > 0.1f && away > 0.001f) {
                lean = steady * ((x - px) * me.velocity.x + (z - pz) * me.velocity.z) / (away * moving);
            }
            // Not worth walking through if it could not win even staying clear all the way
            if (28 * 100 - (float) Math.hypot(x - wishX, z - wishZ) + lean <= score) continue;
            float cx = px, cz = pz;
            int safe = 0;
            List<Hit> before = danger.apply(t - 1);
            walk:
            for (; safe < 28; safe++) {
                float dx = x - cx, dz = z - cz;
                float left = (float) Math.hypot(dx, dz);
                if (left > 0.001f) {
                    float step = Math.min(0.27f, left);
                    cx += dx / left * step;
                    cz += dz / left * step;
                }
                float[] carried = flow.at(cx, cz);
                cx += carried[0];
                cz += carried[1];
                probe.pos.set(cx, 0, cz);
                List<Hit> now = danger.apply(t + safe);
                for (int h = 0; h < now.size(); h++) {
                    Hit hit = now.get(h);
                    if (low(hit) || high(hit)) continue;
                    // A little room to spare, as a careful player keeps, once there is time to make it
                    float room = safe < 3 ? 0.06f : 0.18f;
                    for (int m = 0; m < 5; m++) {
                        probe.pos.set(cx + (m == 1 ? room : m == 2 ? -room : 0), 0, cz + (m == 3 ? room : m == 4 ? -room : 0));
                        if (HitMath.touches(hit, h < before.size() ? before.get(h) : null, probe, List.of())) break walk;
                    }
                }
                before = now;
            }
            float value = safe * 100 - (float) Math.hypot(x - wishX, z - wishZ) + lean;
            if (i == -2) threatened = safe < 28;
            if (value > score) {
                score = value;
                best = new float[]{x, z};
            }
        }
        // Look a tick ahead, both where momentum and where the chosen way would have us
        float dx = best[0] - px, dz = best[1] - pz;
        float left = Math.max(0.001f, (float) Math.hypot(dx, dz));
        float step = Math.min(0.27f, left) / left;
        float[][] ways = {{me.velocity.x, me.velocity.z}, {dx * step, dz * step}};
        boolean jump = false, duck = false;
        List<Hit> now = danger.apply(t), next = danger.apply(t + 1);
        for (float[] way : ways) {
            for (int k = 1; k <= 2; k++) {
                for (int m = -1; m <= 1; m++) {
                    probe.pos.set(px + way[0] * k, 0, pz + way[1] * k + m * 0.15f);
                    for (int h = 0; h < next.size(); h++) {
                        Hit hit = next.get(h);
                        if (!low(hit) && !high(hit)) continue;
                        if (!HitMath.touches(hit, h < now.size() ? now.get(h) : null, probe, List.of())) continue;
                        if (low(hit)) jump |= me.air <= 0.001f;
                        else duck = true;
                    }
                }
            }
        }
        // Stay down until whatever is overhead has gone by
        List<Hit> last = danger.apply(t - 1);
        probe.pos.set(px + me.velocity.x, 0, pz + me.velocity.z);
        for (int h = 0; h < now.size(); h++) {
            Hit hit = now.get(h);
            if (high(hit) && !low(hit) && HitMath.touches(hit, h < last.size() ? last.get(h) : null, probe, List.of())) duck = true;
        }
        return new Coach(best[0], best[1], jump, duck, true, jump ? "Jump!" : duck ? "Duck!" : tip);
    }

    static float sin(double a) {
        return (float) Math.sin(a);
    }

    static float cos(double a) {
        return (float) Math.cos(a);
    }

    /** The heading of a floor offset: 0 = +z, positive toward +x. */
    static float heading(float x, float z) {
        return (float) Math.atan2(x, z);
    }
}
