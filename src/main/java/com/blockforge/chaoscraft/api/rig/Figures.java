package com.blockforge.chaoscraft.api.rig;

import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/**
 * Block structures for {@link Strike}: each stands on the floor at its own middle, about five blocks
 * across, built from a main block, a trim and an accent.
 */
final class Figures {
    private Figures() {}

    enum Shape {
        ANVIL, PILLAR, ORB, SPIKES, HAMMER, CUBE, CRYSTAL, BELL, SKULL, SWORD, WHEEL, STAR, TREE, CHANDELIER,
        CROWN, BOTTLE, DICE, LANTERN, HOURGLASS, FIST, DRILL, ARROW, BOULDER, BOOK, KEY, MUSHROOM, GIFT, TOTEM,
        SNOWMAN, JAWS, CLOCK, EYE, CAULDRON, CANDLE, CHEST, CAGE
    }

    static List<Part> build(Shape shape, String a, String b, String c) {
        List<Part> p = new ArrayList<>();
        switch (shape) {
            case ANVIL -> {
                box(p, a, 0, 0.35f, 0, 3f, 0.7f, 2f);
                box(p, a, 0, 1.1f, 0, 1.6f, 0.8f, 1.2f);
                box(p, a, 0, 2.0f, 0, 4.2f, 1.0f, 2.0f);
                box(p, b, 2.6f, 2.0f, 0, 1.0f, 0.6f, 1.0f);
                box(p, c, 0, 2.55f, 0, 3.8f, 0.14f, 1.7f);
            }
            case PILLAR -> {
                box(p, b, 0, 0.25f, 0, 2.8f, 0.5f, 2.8f);
                box(p, a, 0, 2.6f, 0, 1.8f, 4.2f, 1.8f);
                box(p, b, 0, 4.95f, 0, 2.8f, 0.5f, 2.8f);
                box(p, c, 0, 1.6f, 0, 1.98f, 0.28f, 1.98f);
                box(p, c, 0, 3.6f, 0, 1.98f, 0.28f, 1.98f);
            }
            case ORB -> {
                p.addAll(lift(Shapes.orb(a, 1.7f), 2.0f));
                p.addAll(Shapes.ring(b, 2.2f, 16, 0.25f, 0.25f, 2.0f));
                box(p, c, 0, 4.3f, 0, 0.6f, 0.6f, 0.6f);
            }
            case SPIKES -> {
                box(p, a, 0, 1.9f, 0, 0.8f, 3.8f, 0.8f);
                box(p, c, 0, 4.0f, 0, 0.45f, 0.6f, 0.45f);
                for (int i = 0; i < 6; i++) {
                    double at = Math.PI * 2 * i / 6;
                    float s = sin(at), cs = cos(at);
                    Part spike = Part.box(a, cs * 1.4f, 1.2f, s * 1.4f, 0.45f, 2.6f, 0.45f);
                    spike.rot.rotationAxis(0.55f, s, 0, -cs);
                    p.add(spike);
                    box(p, c, cs * 2.15f, 2.35f, s * 2.15f, 0.3f, 0.3f, 0.3f);
                }
                p.addAll(Shapes.disc(b, 1.9f, 0.2f, 0.1f, 3));
            }
            case HAMMER -> {
                box(p, b, 0, 3.9f, 0, 0.55f, 3.8f, 0.55f);
                box(p, a, 0, 1.05f, 0, 3.4f, 2.1f, 2.0f);
                box(p, c, -1.85f, 1.05f, 0, 0.3f, 2.3f, 2.2f);
                box(p, c, 1.85f, 1.05f, 0, 0.3f, 2.3f, 2.2f);
                box(p, c, 0, 5.9f, 0, 0.8f, 0.4f, 0.8f);
            }
            case CUBE -> {
                frame(p, a, 1.8f, 3.6f, 0.35f);
                Part core = Part.box(b, 0, 1.8f, 0, 1.5f, 1.5f, 1.5f);
                core.rotX(0.6).rotY(0.8);
                p.add(core);
                for (int x = -1; x <= 1; x += 2) {
                    for (int z = -1; z <= 1; z += 2) {
                        box(p, c, x * 1.8f, 0.25f, z * 1.8f, 0.5f, 0.5f, 0.5f);
                        box(p, c, x * 1.8f, 3.6f, z * 1.8f, 0.5f, 0.5f, 0.5f);
                    }
                }
            }
            case CRYSTAL -> {
                p.add(Part.box(a, 0, 2.4f, 0, 2.0f, 2.0f, 2.0f).rotZ(0.785).rotX(0.615));
                box(p, b, 0, 2.4f, 0, 0.9f, 4.6f, 0.9f);
                for (int i = 0; i < 4; i++) {
                    double at = Math.PI / 4 + Math.PI / 2 * i;
                    Part shard = Part.box(c, cos(at) * 1.7f, 0.8f, sin(at) * 1.7f, 0.5f, 1.7f, 0.5f);
                    shard.rot.rotationAxis(0.45f, sin(at), 0, -cos(at));
                    p.add(shard);
                }
            }
            case BELL -> {
                box(p, a, 0, 0.6f, 0, 3.4f, 0.6f, 3.4f);
                box(p, a, 0, 1.7f, 0, 2.6f, 1.7f, 2.6f);
                p.add(Part.box(a, 0, 1.7f, 0, 2.6f, 1.6f, 2.6f).rotY(Math.PI / 4));
                box(p, a, 0, 2.85f, 0, 1.9f, 0.7f, 1.9f);
                box(p, b, 0, 3.55f, 0, 0.55f, 0.7f, 0.55f);
                box(p, b, 0, 4.05f, 0, 1.6f, 0.3f, 0.5f);
                box(p, c, 0, 0.25f, 0, 0.8f, 0.5f, 0.8f);
            }
            case SKULL -> {
                box(p, a, 0, 2.5f, 0, 3f, 2.4f, 2.8f);
                box(p, a, 0, 0.6f, 0.2f, 2.2f, 0.8f, 2.2f);
                box(p, b, -0.7f, 2.4f, 1.42f, 0.8f, 0.8f, 0.12f);
                box(p, b, 0.7f, 2.4f, 1.42f, 0.8f, 0.8f, 0.12f);
                box(p, b, 0, 1.75f, 1.42f, 0.35f, 0.45f, 0.12f);
                for (int i = 0; i < 4; i++) box(p, c, -0.75f + i * 0.5f, 1.15f, 1.15f, 0.3f, 0.35f, 0.25f);
            }
            case SWORD -> {
                box(p, a, 0, 2.5f, 0, 0.9f, 3.8f, 0.25f);
                p.add(Part.box(a, 0, 0.6f, 0, 0.62f, 0.62f, 0.25f).rotZ(0.785));
                box(p, b, 0, 4.55f, 0, 2.6f, 0.35f, 0.55f);
                box(p, c, 0, 5.3f, 0, 0.38f, 1.2f, 0.38f);
                box(p, b, 0, 6.1f, 0, 0.65f, 0.5f, 0.65f);
            }
            case WHEEL -> {
                Vector3f hub = new Vector3f(0, 2.4f, 0);
                for (int i = 0; i < 12; i++) {
                    double at = Math.PI * 2 * i / 12;
                    p.add(Part.box(a, cos(at) * 2.1f, 2.4f + sin(at) * 2.1f, 0, 0.45f, 1.2f, 0.55f).rotZ(at));
                    if (i % 2 == 0) {
                        p.add(Shapes.beam(b, hub, new Vector3f(cos(at) * 2f, 2.4f + sin(at) * 2f, 0), 0.25f));
                    }
                }
                box(p, c, 0, 2.4f, 0, 0.9f, 0.9f, 0.9f);
            }
            case STAR -> {
                box(p, a, 0, 2.4f, 0, 4.6f, 0.55f, 0.55f);
                box(p, a, 0, 2.4f, 0, 0.55f, 4.6f, 0.55f);
                box(p, a, 0, 2.4f, 0, 0.55f, 0.55f, 4.6f);
                p.add(Part.box(b, 0, 2.4f, 0, 3.4f, 0.4f, 0.4f).rotZ(0.785));
                p.add(Part.box(b, 0, 2.4f, 0, 3.4f, 0.4f, 0.4f).rotZ(-0.785));
                p.add(Part.box(c, 0, 2.4f, 0, 1.2f, 1.2f, 1.2f).rotY(0.785).rotX(0.785));
            }
            case TREE -> {
                box(p, b, 0, 1.4f, 0, 0.9f, 2.8f, 0.9f);
                box(p, a, 0, 3.4f, 0, 3.6f, 1.5f, 3.6f);
                box(p, a, 0, 4.6f, 0, 2.3f, 1.0f, 2.3f);
                box(p, a, 0, 5.4f, 0, 1.1f, 0.7f, 1.1f);
                box(p, c, 1.6f, 2.45f, 0.9f, 0.5f, 0.5f, 0.5f);
                box(p, c, -1.2f, 2.45f, -1.4f, 0.5f, 0.5f, 0.5f);
                box(p, c, -1.7f, 2.45f, 1.0f, 0.5f, 0.5f, 0.5f);
                box(p, c, 0.8f, 2.45f, -1.6f, 0.5f, 0.5f, 0.5f);
            }
            case CHANDELIER -> {
                p.addAll(Shapes.ring(b, 2.1f, 14, 0.25f, 0.25f, 1.4f));
                p.add(Shapes.beam(a, new Vector3f(-2, 1.4f, 0), new Vector3f(2, 1.4f, 0), 0.25f));
                p.add(Shapes.beam(a, new Vector3f(0, 1.4f, -2), new Vector3f(0, 1.4f, 2), 0.25f));
                p.addAll(Shapes.chain(new Vector3f(0, 1.5f, 0), new Vector3f(0, 4.5f, 0), 0.3f));
                for (int i = 0; i < 6; i++) {
                    double at = Math.PI * 2 * i / 6;
                    box(p, c, cos(at) * 2.1f, 1.95f, sin(at) * 2.1f, 0.3f, 0.8f, 0.3f);
                }
            }
            case CROWN -> {
                p.addAll(Shapes.ring(a, 1.9f, 14, 0.4f, 1.0f, 1.1f));
                for (int i = 0; i < 7; i++) {
                    double at = Math.PI * 2 * i / 7;
                    box(p, a, cos(at) * 1.9f, 2.15f, sin(at) * 1.9f, 0.45f, 1.2f, 0.45f);
                    box(p, b, cos(at) * 1.9f, 2.95f, sin(at) * 1.9f, 0.55f, 0.45f, 0.55f);
                    box(p, c, cos(at) * 2.15f, 1.1f, sin(at) * 2.15f, 0.32f, 0.32f, 0.32f);
                }
            }
            case BOTTLE -> {
                box(p, a, 0, 1.6f, 0, 2.4f, 3.0f, 2.4f);
                p.add(Part.box(a, 0, 1.6f, 0, 2.3f, 2.9f, 2.3f).rotY(Math.PI / 4));
                box(p, a, 0, 3.8f, 0, 0.9f, 1.4f, 0.9f);
                box(p, b, 0, 4.75f, 0, 1.1f, 0.55f, 1.1f);
                box(p, c, 0, 1.55f, 1.68f, 1.5f, 1.2f, 0.1f);
            }
            case DICE -> {
                box(p, a, 0, 1.7f, 0, 3.2f, 3.2f, 3.2f);
                for (float[] at : new float[][]{{-0.9f, 2.6f}, {0, 1.7f}, {0.9f, 0.8f}}) {
                    box(p, b, at[0], at[1], 1.62f, 0.55f, 0.55f, 0.1f);
                    box(p, b, 1.62f, at[1], -at[0], 0.1f, 0.55f, 0.55f);
                }
                for (float x : new float[]{-0.8f, 0.8f}) {
                    for (float z : new float[]{-0.8f, 0.8f}) box(p, c, x, 3.32f, z, 0.55f, 0.1f, 0.55f);
                }
            }
            case LANTERN -> {
                box(p, a, 0, 0.3f, 0, 2.6f, 0.45f, 2.6f);
                for (int x = -1; x <= 1; x += 2) {
                    for (int z = -1; z <= 1; z += 2) box(p, a, x * 1.1f, 1.95f, z * 1.1f, 0.3f, 2.9f, 0.3f);
                }
                box(p, a, 0, 3.6f, 0, 2.6f, 0.45f, 2.6f);
                box(p, b, 0, 1.95f, 0, 1.4f, 2.2f, 1.4f);
                box(p, c, 0, 4.3f, 0, 1.0f, 0.9f, 0.25f);
            }
            case HOURGLASS -> {
                box(p, b, 0, 0.2f, 0, 3.0f, 0.4f, 3.0f);
                box(p, b, 0, 5.0f, 0, 3.0f, 0.4f, 3.0f);
                float[] widths = {2.4f, 1.7f, 0.9f, 1.7f, 2.4f};
                for (int i = 0; i < 5; i++) box(p, a, 0, 0.82f + i * 0.89f, 0, widths[i], 0.85f, widths[i]);
                box(p, c, 1.3f, 2.6f, 1.3f, 0.25f, 4.6f, 0.25f);
                box(p, c, -1.3f, 2.6f, -1.3f, 0.25f, 4.6f, 0.25f);
            }
            case FIST -> {
                box(p, a, 0, 2.2f, 0, 2.8f, 2.2f, 2.0f);
                for (int i = 0; i < 4; i++) {
                    box(p, a, -1.05f + i * 0.7f, 0.75f, 0.35f, 0.62f, 1.4f, 1.1f);
                    box(p, b, -1.05f + i * 0.7f, 1.55f, 1.05f, 0.45f, 0.45f, 0.2f);
                }
                box(p, a, 1.75f, 1.9f, 0.2f, 0.7f, 1.7f, 0.9f);
                box(p, c, 0, 3.85f, 0, 2.0f, 1.1f, 1.7f);
            }
            case DRILL -> {
                for (int i = 0; i < 6; i++) {
                    float side = 0.4f + i * 0.48f;
                    p.add(Part.box(a, 0, 0.3f + i * 0.55f, 0, side, 0.55f, side).rotY(i * 0.4));
                }
                box(p, b, 0, 3.75f, 0, 3.4f, 0.45f, 3.4f);
                box(p, c, 0, 4.7f, 0, 1.0f, 1.5f, 1.0f);
            }
            case ARROW -> {
                box(p, b, 0, 3.2f, 0, 0.4f, 4.0f, 0.4f);
                p.add(Part.box(a, 0, 1.0f, 0, 1.3f, 1.3f, 0.45f).rotZ(0.785));
                box(p, a, 0, 0.3f, 0, 0.35f, 0.6f, 0.35f);
                for (int i = 0; i < 3; i++) {
                    p.add(Part.box(c, 0, 5.0f - i * 0.45f, 0, 1.5f, 0.25f, 0.1f).rotY(i * 1.047));
                }
            }
            case BOULDER -> {
                p.addAll(lift(Shapes.orb(a, 1.6f), 1.7f));
                float[][] lumps = {{1.4f, 0.8f, 0.6f}, {-1.3f, 1.2f, -0.9f}, {0.3f, 3.0f, -0.7f}, {-0.6f, 2.4f, 1.3f}};
                for (int i = 0; i < lumps.length; i++) {
                    p.add(Part.box(b, lumps[i][0], lumps[i][1], lumps[i][2], 1.2f, 1.1f, 1.2f).rotY(i * 0.7).rotX(0.4));
                }
                box(p, c, 0.9f, 2.5f, 1.0f, 0.5f, 0.5f, 0.5f);
            }
            case BOOK -> {
                for (int side = -1; side <= 1; side += 2) {
                    p.add(Part.box(b, side * 1.35f, 0.75f, 0, 2.7f, 0.25f, 3.4f).rotZ(side * 0.22));
                    p.add(Part.box(a, side * 1.3f, 1.05f, 0, 2.5f, 0.4f, 3.1f).rotZ(side * 0.22));
                    for (int i = 0; i < 3; i++) {
                        p.add(Part.box(c, side * 1.3f, 1.4f + 0.02f, -0.9f + i * 0.9f, 1.7f, 0.06f, 0.2f)
                                .rotZ(side * 0.22));
                    }
                }
                box(p, b, 0, 0.55f, 0, 0.4f, 0.5f, 3.4f);
            }
            case KEY -> {
                for (int i = 0; i < 10; i++) {
                    double at = Math.PI * 2 * i / 10;
                    p.add(Part.box(a, cos(at) * 1.1f, 4.9f + sin(at) * 1.1f, 0, 0.45f, 0.75f, 0.45f).rotZ(at));
                }
                box(p, a, 0, 2.1f, 0, 0.5f, 3.5f, 0.5f);
                box(p, a, 0.65f, 0.6f, 0, 0.9f, 0.4f, 0.45f);
                box(p, a, 0.55f, 1.35f, 0, 0.7f, 0.4f, 0.45f);
                box(p, b, 0, 3.65f, 0, 0.95f, 0.35f, 0.95f);
                box(p, c, 0, 4.9f, 0, 0.55f, 0.55f, 0.55f);
            }
            case MUSHROOM -> {
                box(p, b, 0, 1.3f, 0, 1.2f, 2.6f, 1.2f);
                box(p, a, 0, 3.0f, 0, 4.0f, 0.9f, 4.0f);
                box(p, a, 0, 3.85f, 0, 2.7f, 0.8f, 2.7f);
                float[][] dots = {{1.4f, 3.48f, 1.4f}, {-1.5f, 3.48f, 0.6f}, {0.3f, 3.48f, -1.6f}, {0, 4.3f, 0}};
                for (float[] at : dots) box(p, c, at[0], at[1], at[2], 0.6f, 0.15f, 0.6f);
            }
            case GIFT -> {
                box(p, a, 0, 1.55f, 0, 3.0f, 3.0f, 3.0f);
                box(p, b, 0, 1.55f, 0, 3.12f, 3.12f, 0.5f);
                box(p, b, 0, 1.55f, 0, 0.5f, 3.12f, 3.12f);
                p.add(Part.box(c, -0.55f, 3.45f, 0, 1.0f, 0.4f, 0.5f).rotZ(-0.5));
                p.add(Part.box(c, 0.55f, 3.45f, 0, 1.0f, 0.4f, 0.5f).rotZ(0.5));
                box(p, c, 0, 3.25f, 0, 0.5f, 0.45f, 0.6f);
            }
            case TOTEM -> {
                box(p, a, 0, 0.9f, 0, 2.4f, 1.8f, 2.4f);
                box(p, b, 0, 2.5f, 0, 2.0f, 1.4f, 2.0f);
                box(p, a, 0, 4.0f, 0, 2.2f, 1.6f, 2.2f);
                box(p, b, 0, 4.0f, 0, 3.8f, 0.45f, 0.6f);
                for (int x = -1; x <= 1; x += 2) {
                    box(p, c, x * 0.55f, 4.2f, 1.12f, 0.45f, 0.35f, 0.12f);
                    box(p, c, x * 0.55f, 1.2f, 1.22f, 0.45f, 0.35f, 0.12f);
                }
                box(p, c, 0, 0.45f, 1.22f, 1.3f, 0.3f, 0.12f);
            }
            case SNOWMAN -> {
                float[][] balls = {{1.1f, 2.4f}, {2.75f, 1.75f}, {4.0f, 1.15f}};
                for (float[] ball : balls) {
                    box(p, a, 0, ball[0], 0, ball[1], ball[1] * 0.9f, ball[1]);
                    p.add(Part.box(a, 0, ball[0], 0, ball[1] * 0.96f, ball[1] * 0.86f, ball[1] * 0.96f)
                            .rotY(Math.PI / 4));
                }
                box(p, b, -0.25f, 4.2f, 0.62f, 0.2f, 0.2f, 0.12f);
                box(p, b, 0.25f, 4.2f, 0.62f, 0.2f, 0.2f, 0.12f);
                box(p, c, 0, 3.9f, 0.9f, 0.22f, 0.22f, 0.7f);
                box(p, b, 0, 4.75f, 0, 1.1f, 0.3f, 1.1f);
                box(p, c, 0, 3.4f, 0, 1.45f, 0.3f, 1.45f);
            }
            case JAWS -> {
                for (int i = 0; i < 9; i++) {
                    double at = Math.PI * i / 8;
                    float x = cos(at) * 2.2f, z = sin(at) * 2.2f - 1;
                    box(p, a, x, 0.35f, z, 0.9f, 0.7f, 0.9f);
                    box(p, b, x, 1.05f, z, 0.35f, 0.8f, 0.35f);
                    box(p, a, x, 3.5f, z, 0.9f, 0.7f, 0.9f);
                    box(p, b, x, 2.8f, z, 0.35f, 0.8f, 0.35f);
                }
                box(p, c, 0, 0.2f, -0.2f, 2.2f, 0.25f, 2.0f);
                box(p, a, 0, 1.9f, -1.3f, 1.0f, 3.0f, 0.5f);
            }
            case CLOCK -> {
                box(p, a, 0, 2.6f, 0, 3.2f, 3.2f, 0.3f);
                p.add(Part.box(a, 0, 2.6f, 0, 3.2f, 3.2f, 0.28f).rotZ(Math.PI / 4));
                for (int i = 0; i < 12; i++) {
                    double at = Math.PI * 2 * i / 12;
                    box(p, b, cos(at) * 1.75f, 2.6f + sin(at) * 1.75f, 0.2f, 0.3f, 0.3f, 0.12f);
                }
                box(p, c, 0, 3.25f, 0.28f, 0.22f, 1.4f, 0.1f);
                box(p, c, 0.45f, 2.6f, 0.3f, 1.0f, 0.22f, 0.1f);
                box(p, b, 0, 0.45f, 0, 1.2f, 0.9f, 0.9f);
            }
            case EYE -> {
                p.addAll(lift(Shapes.orb(a, 1.6f), 2.4f));
                box(p, b, 0, 2.4f, 1.75f, 1.6f, 1.6f, 0.2f);
                box(p, c, 0, 2.4f, 1.9f, 0.65f, 1.0f, 0.15f);
                box(p, c, 0, 4.4f, 0, 0.4f, 0.9f, 0.4f);
            }
            case CAULDRON -> {
                box(p, a, 0, 0.9f, 0, 3.0f, 0.5f, 3.0f);
                for (int side = -1; side <= 1; side += 2) {
                    box(p, a, side * 1.5f, 2.0f, 0, 0.45f, 2.2f, 3.4f);
                    box(p, a, 0, 2.0f, side * 1.5f, 3.4f, 2.2f, 0.45f);
                }
                box(p, b, 0, 2.7f, 0, 2.6f, 0.4f, 2.6f);
                for (int x = -1; x <= 1; x += 2) {
                    for (int z = -1; z <= 1; z += 2) box(p, c, x * 1.3f, 0.35f, z * 1.3f, 0.5f, 0.7f, 0.5f);
                }
                box(p, b, 0.6f, 3.2f, -0.4f, 0.55f, 0.55f, 0.55f);
            }
            case CANDLE -> {
                box(p, b, 0, 0.2f, 0, 3.2f, 0.4f, 3.2f);
                box(p, a, 0, 2.2f, 0, 1.7f, 3.6f, 1.7f);
                box(p, a, 0.75f, 3.3f, 0.75f, 0.45f, 1.2f, 0.45f);
                box(p, a, -0.8f, 1.0f, 0.3f, 0.45f, 1.0f, 0.45f);
                box(p, b, 0, 4.25f, 0, 0.15f, 0.5f, 0.15f);
                p.add(Part.box(c, 0, 4.85f, 0, 0.55f, 0.75f, 0.55f).rotY(Math.PI / 4));
            }
            case CHEST -> {
                box(p, a, 0, 0.95f, 0, 3.6f, 1.9f, 2.4f);
                p.add(Part.box(b, 0, 2.6f, -0.55f, 3.6f, 0.7f, 2.4f).rotX(-0.6));
                box(p, c, 0, 1.55f, 1.26f, 0.6f, 0.8f, 0.16f);
                box(p, c, -1.5f, 0.95f, 0, 0.25f, 2.0f, 2.5f);
                box(p, c, 1.5f, 0.95f, 0, 0.25f, 2.0f, 2.5f);
            }
            case CAGE -> {
                box(p, b, 0, 0.15f, 0, 3.8f, 0.3f, 3.8f);
                box(p, b, 0, 4.0f, 0, 3.8f, 0.3f, 3.8f);
                for (int i = 0; i < 10; i++) {
                    double at = Math.PI * 2 * i / 10;
                    box(p, a, cos(at) * 1.7f, 2.1f, sin(at) * 1.7f, 0.25f, 3.6f, 0.25f);
                }
                p.addAll(Shapes.chain(new Vector3f(0, 4.1f, 0), new Vector3f(0, 6.1f, 0), 0.3f));
                p.add(Part.box(c, 0, 1.3f, 0, 0.9f, 0.9f, 0.9f).rotY(0.7));
            }
        }
        return p;
    }

    private static void box(List<Part> into, String block, float x, float y, float z, float sx, float sy, float sz) {
        into.add(Part.box(block, x, y, z, sx, sy, sz));
    }

    private static List<Part> lift(List<Part> parts, float y) {
        parts.forEach(part -> part.center.y += y);
        return parts;
    }

    /** The twelve edges of a cube. */
    private static void frame(List<Part> p, String block, float half, float height, float thick) {
        for (int a = -1; a <= 1; a += 2) {
            for (int b = -1; b <= 1; b += 2) {
                box(p, block, a * half, height / 2, b * half, thick, height, thick);
            }
            box(p, block, a * half, 0.2f, 0, thick, thick, half * 2);
            box(p, block, a * half, height, 0, thick, thick, half * 2);
            box(p, block, 0, 0.2f, a * half, half * 2, thick, thick);
            box(p, block, 0, height, a * half, half * 2, thick, thick);
        }
    }

    private static float sin(double a) {
        return (float) Math.sin(a);
    }

    private static float cos(double a) {
        return (float) Math.cos(a);
    }
}
