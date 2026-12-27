package com.blockforge.chaoscraft.modes.fluffy.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.List;

/** The cute things this mode is built from. Everything here is for looks only (ghost blocks). */
public final class FluffyShapes {
    private FluffyShapes() {}

    public static Part box(String block, float x, float y, float z, float sx, float sy, float sz) {
        return Part.box(block, x, y, z, sx, sy, sz).ghost();
    }

    public static Bone add(Bone bone, String block, float x, float y, float z, float sx, float sy, float sz) {
        bone.add(box(block, x, y, z, sx, sy, sz));
        return bone;
    }

    /** Adds parts moved by an offset, all ghosts. */
    public static Bone at(Bone bone, List<Part> parts, float x, float y, float z) {
        for (Part part : parts) {
            part.center.add(x, y, z);
            bone.add(part.ghost());
        }
        return bone;
    }

    /** Turns a group of parts about the middle of their own space. */
    public static List<Part> turn(List<Part> parts, Quaternionf by) {
        for (Part part : parts) {
            by.transform(part.center);
            part.rot.premul(by);
        }
        return parts;
    }

    public static List<Part> turnX(List<Part> parts, double angle) {
        return turn(parts, new Quaternionf().rotateX((float) angle));
    }

    public static List<Part> turnZ(List<Part> parts, double angle) {
        return turn(parts, new Quaternionf().rotateZ((float) angle));
    }

    public static List<Part> turnY(List<Part> parts, double angle) {
        return turn(parts, new Quaternionf().rotateY((float) angle));
    }

    public static Bone ball(Bone bone, String block, float x, float y, float z, float r) {
        return at(bone, Shapes.orb(block, r), x, y, z);
    }

    /** A flat round slab of a given radius. */
    public static Bone disc(Bone bone, String block, float x, float y, float z, float r, float thick) {
        return at(bone, Shapes.disc(block, r, thick, 0, 5), x, y, z);
    }

    public static Bone ring(Bone bone, String block, float x, float y, float z, float r, int segments, float width,
                     float height) {
        return at(bone, Shapes.ring(block, r, segments, width, height, 0), x, y, z);
    }

    /** A cat's paw lying flat, claws toward +z. About 2.6 wide at size 1. */
    public static void paw(Bone b, float s, String fur, String pad) {
        add(b, fur, 0, 0.6f * s, -0.2f * s, 2.3f * s, 1.0f * s, 1.9f * s);
        add(b, fur, 0, 1.25f * s, -0.45f * s, 1.7f * s, 0.55f * s, 1.3f * s);
        add(b, pad, 0, 0.08f * s, -0.25f * s, 1.3f * s, 0.16f * s, 1.0f * s);
        for (int i = 0; i < 4; i++) {
            float x = (i - 1.5f) * 0.62f * s;
            float z = (i == 0 || i == 3 ? 0.85f : 1.1f) * s;
            add(b, fur, x, 0.48f * s, z, 0.56f * s, 0.8f * s, 0.75f * s);
            add(b, pad, x, 0.06f * s, z + 0.05f * s, 0.34f * s, 0.14f * s, 0.42f * s);
            add(b, "white_concrete", x, 0.3f * s, z + 0.5f * s, 0.14f * s, 0.14f * s, 0.4f * s);
        }
    }

    /** A teddy bear head facing +z. */
    public static void teddyHead(Bone b, float y, float r, String fur, String muzzle) {
        ball(b, fur, 0, y, 0, r);
        for (int side = -1; side <= 1; side += 2) {
            ball(b, fur, side * 0.72f * r, y + 0.78f * r, 0, 0.36f * r);
            add(b, muzzle, side * 0.72f * r, y + 0.78f * r, 0.3f * r, 0.28f * r, 0.28f * r, 0.1f * r);
            add(b, "black_concrete", side * 0.34f * r, y + 0.18f * r, 0.95f * r, 0.2f * r, 0.24f * r, 0.12f * r);
            add(b, "white_concrete", side * 0.30f * r, y + 0.25f * r, 1.02f * r, 0.07f * r, 0.07f * r, 0.04f * r);
        }
        ball(b, muzzle, 0, y - 0.28f * r, 0.75f * r, 0.42f * r);
        add(b, "black_concrete", 0, y - 0.14f * r, 1.18f * r, 0.28f * r, 0.18f * r, 0.12f * r);
        add(b, "black_concrete", 0, y - 0.38f * r, 1.14f * r, 0.08f * r, 0.26f * r, 0.08f * r);
    }

    /** A cat head facing +z, with pointed ears and whiskers. */
    public static void catHead(Bone b, float y, float r, String fur, String inner, String eye) {
        ball(b, fur, 0, y, 0, r);
        for (int side = -1; side <= 1; side += 2) {
            add(b, fur, side * 0.6f * r, y + 0.86f * r, 0, 0.55f * r, 0.35f * r, 0.3f * r);
            add(b, fur, side * 0.68f * r, y + 1.14f * r, 0, 0.3f * r, 0.3f * r, 0.26f * r);
            add(b, inner, side * 0.6f * r, y + 0.9f * r, 0.16f * r, 0.26f * r, 0.34f * r, 0.05f * r);
            add(b, eye, side * 0.36f * r, y + 0.14f * r, 0.95f * r, 0.34f * r, 0.26f * r, 0.12f * r);
            add(b, "black_concrete", side * 0.36f * r, y + 0.14f * r, 1.03f * r, 0.08f * r, 0.24f * r, 0.04f * r);
            for (int w = -1; w <= 1; w++) {
                b.add(Shapes.beam("white_concrete", new Vector3f(side * 0.25f * r, y - 0.25f * r, 0.98f * r),
                        new Vector3f(side * 1.35f * r, y - 0.25f * r + w * 0.18f * r, 0.9f * r), 0.05f * r).ghost());
            }
        }
        add(b, inner, 0, y - 0.14f * r, 1.02f * r, 0.18f * r, 0.12f * r, 0.08f * r);
    }

    /** A dog head facing +z, floppy ears and tongue. */
    public static void dogHead(Bone b, float y, float r, String fur, String ear) {
        ball(b, fur, 0, y, 0, r);
        for (int side = -1; side <= 1; side += 2) {
            b.add(box(ear, side * 0.98f * r, y + 0.05f * r, -0.05f * r, 0.28f * r, 1.1f * r, 0.6f * r)
                    .rotZ(side * 0.25));
            add(b, "white_concrete", side * 0.34f * r, y + 0.25f * r, 0.93f * r, 0.3f * r, 0.3f * r, 0.1f * r);
            add(b, "black_concrete", side * 0.34f * r, y + 0.22f * r, 1.0f * r, 0.17f * r, 0.19f * r, 0.05f * r);
        }
        add(b, "white_wool", 0, y - 0.25f * r, 0.95f * r, 0.75f * r, 0.45f * r, 0.6f * r);
        add(b, "black_concrete", 0, y - 0.07f * r, 1.3f * r, 0.3f * r, 0.2f * r, 0.14f * r);
        add(b, "pink_concrete", 0.05f * r, y - 0.62f * r, 1.1f * r, 0.3f * r, 0.45f * r, 0.08f * r);
    }

    /** A ball of yarn with loose loops round it. */
    public static void yarnBall(Bone b, float y, float r, String wool, String strand) {
        ball(b, wool, 0, y, 0, r * 0.95f);
        double[][] tilts = {{1.1, 0}, {-0.7, 0.9}, {0.3, -1.2}};
        for (double[] tilt : tilts) {
            List<Part> loop = Shapes.ring(strand, r * 0.98f, 12, 0.12f * r, 0.12f * r, 0);
            turn(loop, new Quaternionf().rotateX((float) tilt[0]).rotateZ((float) tilt[1]));
            at(b, loop, 0, y, 0);
        }
    }

    /** A rubber duck facing +z, about 2 blocks long at size 1. */
    public static void duck(Bone b, float s) {
        add(b, "yellow_concrete", 0, 0.6f * s, -0.1f * s, 1.3f * s, 0.85f * s, 1.6f * s);
        add(b, "yellow_wool", 0, 0.55f * s, -0.1f * s, 1.5f * s, 0.6f * s, 1.3f * s);
        ball(b, "yellow_concrete", 0, 1.45f * s, 0.45f * s, 0.55f * s);
        add(b, "orange_concrete", 0, 1.32f * s, 1.05f * s, 0.55f * s, 0.18f * s, 0.5f * s);
        add(b, "orange_terracotta", 0, 1.2f * s, 0.98f * s, 0.45f * s, 0.12f * s, 0.4f * s);
        b.add(box("yellow_concrete", 0, 1.05f * s, -0.95f * s, 0.8f * s, 0.5f * s, 0.45f * s).rotX(0.6));
        for (int side = -1; side <= 1; side += 2) {
            add(b, "black_concrete", side * 0.26f * s, 1.58f * s, 0.9f * s, 0.13f * s, 0.18f * s, 0.1f * s);
            add(b, "gold_block", side * 0.74f * s, 0.68f * s, -0.15f * s, 0.14f * s, 0.45f * s, 0.95f * s);
        }
    }

    /** A plush bunny facing +z, about 1.4 tall at size 1. */
    public static void bunny(Bone b, float s, String fur) {
        add(b, fur, 0, 0.42f * s, -0.1f * s, 0.7f * s, 0.62f * s, 0.85f * s);
        add(b, fur, 0, 0.88f * s, 0.3f * s, 0.58f * s, 0.54f * s, 0.54f * s);
        ball(b, "white_wool", 0, 0.5f * s, -0.62f * s, 0.2f * s);
        for (int side = -1; side <= 1; side += 2) {
            b.add(box(fur, side * 0.17f * s, 1.42f * s, 0.2f * s, 0.17f * s, 0.66f * s, 0.1f * s).rotZ(-side * 0.16));
            b.add(box("pink_concrete", side * 0.17f * s, 1.42f * s, 0.26f * s, 0.08f * s, 0.5f * s, 0.03f * s)
                    .rotZ(-side * 0.16));
            add(b, "black_concrete", side * 0.15f * s, 0.98f * s, 0.58f * s, 0.09f * s, 0.11f * s, 0.05f * s);
            add(b, fur, side * 0.27f * s, 0.1f * s, 0.2f * s, 0.22f * s, 0.2f * s, 0.55f * s);
        }
        add(b, "pink_concrete", 0, 0.82f * s, 0.58f * s, 0.1f * s, 0.08f * s, 0.05f * s);
    }

    /** A wrapped present; the lid is separate so it can open (pass lid = null to build it shut). */
    public static void gift(Bone b, Bone lid, float s, String wrap, String ribbon) {
        add(b, wrap, 0, s / 2, 0, s, s, s);
        add(b, ribbon, 0, s / 2, 0, s * 1.04f, s * 1.02f, s * 0.2f);
        add(b, ribbon, 0, s / 2, 0, s * 0.2f, s * 1.02f, s * 1.04f);
        Bone top = lid == null ? b : lid;
        float y = lid == null ? s * 1.1f : 0.1f * s;
        add(top, wrap, 0, y, 0, s * 1.16f, s * 0.22f, s * 1.16f);
        add(top, ribbon, 0, y + 0.02f, 0, s * 1.18f, s * 0.23f, s * 0.22f);
        for (int side = -1; side <= 1; side += 2) {
            top.add(box(ribbon, side * 0.2f * s, y + 0.27f * s, 0, 0.38f * s, 0.14f * s, 0.24f * s).rotZ(side * 0.5));
        }
        add(top, ribbon, 0, y + 0.2f * s, 0, 0.18f * s, 0.18f * s, 0.2f * s);
    }

    /** A puffy pillow lying flat. */
    public static void pillow(Bone b, float y, float w, float d, String cloth, String trim) {
        add(b, cloth, 0, y, 0, w, 0.5f, d);
        add(b, cloth, 0, y, 0, w * 0.72f, 0.8f, d * 0.72f);
        add(b, trim, 0, y, 0, w * 1.02f, 0.14f, d * 1.02f);
        for (int i = 0; i < 4; i++) {
            float x = (i % 2 == 0 ? -1 : 1) * w / 2;
            float z = (i < 2 ? -1 : 1) * d / 2;
            b.add(box(trim, x, y, z, 0.35f, 0.2f, 0.35f).rotY(Math.PI / 4));
        }
    }

    /** A candy cane post with its hook, standing at a spot. */
    public static void candyCane(Bone b, float x, float z, float h, float thick) {
        int bands = Math.max(3, Math.round(h / 0.45f));
        for (int i = 0; i < bands; i++) {
            add(b, i % 2 == 0 ? "red_concrete" : "white_concrete", x, (i + 0.5f) * h / bands, z, thick, h / bands,
                    thick);
        }
        add(b, "red_concrete", x + thick * 1.1f, h + thick * 0.35f, z, thick * 1.6f, thick * 0.8f, thick);
        add(b, "white_concrete", x + thick * 2.0f, h - thick * 0.4f, z, thick * 0.8f, thick * 1.1f, thick);
    }

    /** A round fence of candy canes and pink yarn, the edge of a play yard. */
    public static void candyFence(Bone b, float radius) {
        int posts = Math.max(8, Math.round((float) (2 * Math.PI) * radius / 3.4f));
        Vector3f last = null;
        for (int i = 0; i <= posts; i++) {
            double a = 2 * Math.PI * i / posts;
            float x = (float) Math.cos(a) * radius, z = (float) Math.sin(a) * radius;
            if (i < posts) candyCane(b, x, z, 1.2f, 0.22f);
            Vector3f now = new Vector3f(x, 0.85f, z);
            if (last != null) b.add(Shapes.beam("pink_wool", last, now, 0.1f).ghost());
            last = now;
        }
    }

    /** The same for a rectangular yard. */
    public static void candyFenceBox(Bone b, float halfX, float halfZ) {
        List<Vector3f> corners = List.of(new Vector3f(-halfX, 0, -halfZ), new Vector3f(halfX, 0, -halfZ),
                new Vector3f(halfX, 0, halfZ), new Vector3f(-halfX, 0, halfZ));
        for (int side = 0; side < 4; side++) {
            Vector3f from = corners.get(side), to = corners.get((side + 1) % 4);
            int posts = Math.max(1, Math.round(from.distance(to) / 3.5f));
            for (int i = 0; i < posts; i++) {
                Vector3f a = new Vector3f(from).lerp(to, i / (float) posts);
                Vector3f c = new Vector3f(from).lerp(to, (i + 1) / (float) posts);
                candyCane(b, a.x, a.z, 1.2f, 0.22f);
                b.add(Shapes.beam("pink_wool", new Vector3f(a.x, 0.85f, a.z), new Vector3f(c.x, 0.85f, c.z), 0.1f)
                        .ghost());
            }
        }
    }

    /** Glowing dots of confetti in candy colours. */
    public static void confetti(Frame f, float x, float y, float z, float spread, int each) {
        int[] colours = {0xFF4F9A, 0xFFD23F, 0x4FC3FF, 0x7CFF6B, 0xC77DFF};
        for (int colour : colours) f.dust(colour, x, y, z, each, spread, 1.3f);
    }
}
