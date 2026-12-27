package com.blockforge.chaoscraft.api.rig;

import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/** Geometry built out of blocks: spheres, smooth circles, beams, chains, triangles, discs. */
public final class Shapes {
    private Shapes() {}

    /** A box stretched from one point to another. */
    public static Part beam(String block, Vector3f from, Vector3f to, float thickness) {
        Vector3f direction = new Vector3f(to).sub(from);
        float length = direction.length();
        Part part = new Part(block);
        part.center.set(from).add(to).mul(0.5f);
        part.half.set(thickness / 2f, thickness / 2f, length / 2f);
        if (length > 1e-4f) part.rot.rotationTo(new Vector3f(0, 0, 1), direction.normalize());
        return part;
    }

    /** A line of chain links between two points. */
    public static List<Part> chain(Vector3f from, Vector3f to, float thickness) {
        Vector3f step = new Vector3f(to).sub(from);
        float length = step.length();
        int links = Math.max(1, Math.round(length));
        step.div(links);
        List<Part> parts = new ArrayList<>(links);
        for (int i = 0; i < links; i++) {
            Vector3f a = new Vector3f(step).mul(i).add(from);
            Vector3f b = new Vector3f(a).add(step);
            // Chain blocks run along their Y axis
            Part part = new Part("iron_chain[axis=y]");
            part.center.set(a).add(b).mul(0.5f);
            part.half.set(thickness, a.distance(b) / 2f, thickness);
            if (length > 1e-4f) part.rot.rotationTo(new Vector3f(0, 1, 0), new Vector3f(step).normalize());
            parts.add(part);
        }
        return parts;
    }

    /** A flat smooth circle (lying on the ground) made of turned slabs. */
    public static List<Part> ring(String block, float radius, int segments, float width, float height, float y) {
        List<Part> parts = new ArrayList<>(segments);
        float length = (float) (2 * Math.PI * radius / segments) * 1.08f;
        for (int i = 0; i < segments; i++) {
            double a = 2 * Math.PI * i / segments;
            Part part = Part.box(block, (float) (Math.cos(a) * radius), y, (float) (Math.sin(a) * radius),
                    width, height, length);
            part.rotY(-a);
            parts.add(part);
        }
        return parts;
    }

    /** A filled circle: a few squares turned over each other, which reads as round with very few blocks. */
    public static List<Part> disc(String block, float radius, float thickness, float y, int layers) {
        List<Part> parts = new ArrayList<>(layers);
        float side = radius * 1.72f;
        for (int i = 0; i < layers; i++) {
            Part part = Part.box(block, 0, y + i * 0.002f, 0, side, thickness, side);
            part.rotY(Math.PI / 2 * i / layers);
            parts.add(part);
        }
        return parts;
    }

    /** A round ball from cubes turned over each other; good up to a couple of blocks across. */
    public static List<Part> orb(String block, float radius) {
        List<Part> parts = new ArrayList<>(7);
        float side = radius * 1.45f;
        double q = Math.PI / 4;
        double[][] turns = {{0, 0, 0}, {q, 0, 0}, {0, q, 0}, {0, 0, q}, {q, q, 0}, {0, q, q}, {q, 0, q}};
        for (double[] turn : turns) {
            Part part = Part.box(block, 0, 0, 0, side, side, side);
            part.rot.rotationXYZ((float) turn[0], (float) turn[1], (float) turn[2]);
            parts.add(part);
        }
        return parts;
    }

    /** A hollow sphere of small tiles facing outward, for big true spheres. */
    public static List<Part> sphere(String block, float radius, int tiles) {
        List<Part> parts = new ArrayList<>(tiles);
        double golden = Math.PI * (3 - Math.sqrt(5));
        float side = (float) Math.sqrt(4 * Math.PI * radius * radius / tiles) * 1.18f;
        for (int i = 0; i < tiles; i++) {
            double y = 1 - 2.0 * (i + 0.5) / tiles;
            double r = Math.sqrt(1 - y * y);
            double theta = golden * i;
            Vector3f normal = new Vector3f((float) (Math.cos(theta) * r), (float) y, (float) (Math.sin(theta) * r));
            Part part = Part.box(block, normal.x * radius, normal.y * radius, normal.z * radius, side, side, 0.12f);
            part.rot.rotationTo(new Vector3f(0, 0, 1), normal);
            parts.add(part);
        }
        return parts;
    }

    /** The outline of a triangle. */
    public static List<Part> triangle(String block, Vector3f a, Vector3f b, Vector3f c, float thickness) {
        return List.of(beam(block, a, b, thickness), beam(block, b, c, thickness), beam(block, c, a, thickness));
    }
}
