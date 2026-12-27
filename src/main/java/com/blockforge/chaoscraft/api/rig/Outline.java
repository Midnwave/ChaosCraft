package com.blockforge.chaoscraft.api.rig;

import java.util.ArrayList;
import java.util.List;

/** Points around the edge of a danger zone, for drawing where it will be. */
public final class Outline {
    private Outline() {}

    private static final float SPACING = 0.7f;
    private static final int MOST = 48;

    /** Each point is {x, y, z} in the attack's coordinates. */
    public static List<float[]> points(Hit zone) {
        List<float[]> points = new ArrayList<>();
        switch (zone) {
            case Hit.Circle c -> arc(points, c.x(), c.z(), c.radius(), 0, (float) (Math.PI * 2), y(c.yMin()));
            case Hit.Ring r -> arc(points, r.x(), r.z(), r.radius(), 0, (float) (Math.PI * 2), y(r.yMin()));
            case Hit.Sector s -> {
                float from = Math.min(s.from(), s.to());
                float to = Math.max(s.from(), s.to());
                float outer = Math.min(24, s.rMax());
                arc(points, s.x(), s.z(), outer, from, to, y(s.yMin()));
                if (s.rMin() > 0.3f) arc(points, s.x(), s.z(), s.rMin(), from, to, y(s.yMin()));
                if (to - from < Math.PI * 1.99) {
                    for (float a : new float[]{from, to}) {
                        line(points, s.x() + sin(a) * s.rMin(), s.z() + cos(a) * s.rMin(),
                                s.x() + sin(a) * outer, s.z() + cos(a) * outer, y(s.yMin()));
                    }
                }
            }
            case Hit.Lane l -> {
                float dx = l.x2() - l.x1();
                float dz = l.z2() - l.z1();
                float length = (float) Math.sqrt(dx * dx + dz * dz);
                float nx = length < 1e-4f ? 0 : -dz / length * l.width() / 2;
                float nz = length < 1e-4f ? l.width() / 2 : dx / length * l.width() / 2;
                line(points, l.x1() + nx, l.z1() + nz, l.x2() + nx, l.z2() + nz, y(l.yMin()));
                line(points, l.x1() - nx, l.z1() - nz, l.x2() - nx, l.z2() - nz, y(l.yMin()));
            }
            case Hit.Rect r -> {
                float[][] corners = new float[4][];
                int[][] signs = {{-1, -1}, {1, -1}, {1, 1}, {-1, 1}};
                for (int i = 0; i < 4; i++) {
                    float lx = signs[i][0] * r.halfX();
                    float lz = signs[i][1] * r.halfZ();
                    corners[i] = new float[]{r.x() + lx * cos(r.yaw()) + lz * sin(r.yaw()),
                            r.z() - lx * sin(r.yaw()) + lz * cos(r.yaw())};
                }
                for (int i = 0; i < 4; i++) {
                    float[] a = corners[i];
                    float[] b = corners[(i + 1) % 4];
                    line(points, a[0], a[1], b[0], b[1], y(r.yMin()));
                }
            }
            case Hit.Motion m -> arc(points, m.x(), m.z(), Math.min(24, m.radius()), 0, (float) (Math.PI * 2), 0.1f);
            case Hit.Idle m -> arc(points, m.x(), m.z(), Math.min(24, m.radius()), 0, (float) (Math.PI * 2), 0.1f);
            case Hit.Stare m -> arc(points, m.atX(), m.atZ(), 0.6f, 0, (float) (Math.PI * 2), 2f);
            case Hit.Unseen m -> arc(points, m.atX(), m.atZ(), 0.6f, 0, (float) (Math.PI * 2), 2f);
            case Hit.Gaze g -> arc(points, g.x(), g.z(), g.radius(), 0, (float) (Math.PI * 2), 0.1f);
        }
        return points;
    }

    /** High zones are drawn at their own height, the rest just above the floor. */
    private static float y(float bottom) {
        return Math.max(0.1f, bottom);
    }

    private static void arc(List<float[]> points, float x, float z, float radius, float from, float to, float y) {
        int count = Math.max(6, Math.min(MOST, Math.round(Math.abs(to - from) * radius / SPACING)));
        for (int i = 0; i < count; i++) {
            float a = from + (to - from) * (i + 0.5f) / count;
            points.add(new float[]{x + sin(a) * radius, y, z + cos(a) * radius});
        }
    }

    private static void line(List<float[]> points, float x1, float z1, float x2, float z2, float y) {
        float length = (float) Math.hypot(x2 - x1, z2 - z1);
        int count = Math.max(2, Math.min(MOST / 2, Math.round(length / SPACING)));
        for (int i = 0; i <= count; i++) {
            float t = i / (float) count;
            points.add(new float[]{x1 + (x2 - x1) * t, y, z1 + (z2 - z1) * t});
        }
    }

    private static float sin(float a) {
        return (float) Math.sin(a);
    }

    private static float cos(float a) {
        return (float) Math.cos(a);
    }
}
