package com.blockforge.chaoscraft.api.rig;

import org.joml.Quaternionf;
import org.joml.Vector3f;

/** One block of a structure: a box with its centre, half size and rotation, relative to its bone. */
public final class Part {
    public final Vector3f center = new Vector3f();
    public final Vector3f half = new Vector3f(0.5f, 0.5f, 0.5f);
    public final Quaternionf rot = new Quaternionf();
    /** Block state without the namespace, e.g. "iron_block" or "iron_chain[axis=y]". */
    public final String block;
    /** Glow outline colour as 0xRRGGBB, or -1 for none. */
    public int glow = -1;
    /** Whether this block hurts while its bone is dangerous. */
    public boolean solid = true;

    public Part(String block) {
        this.block = block;
    }

    public static Part box(String block, float x, float y, float z, float sizeX, float sizeY, float sizeZ) {
        Part part = new Part(block);
        part.center.set(x, y, z);
        part.half.set(sizeX / 2f, sizeY / 2f, sizeZ / 2f);
        return part;
    }

    public Part rotX(double angle) { rot.premul(new Quaternionf().rotateX((float) angle)); return this; }
    public Part rotY(double angle) { rot.premul(new Quaternionf().rotateY((float) angle)); return this; }
    public Part rotZ(double angle) { rot.premul(new Quaternionf().rotateZ((float) angle)); return this; }
    public Part glow(int rgb) { this.glow = rgb; return this; }
    /** Looks only: never hurts. */
    public Part ghost() { this.solid = false; return this; }
}
