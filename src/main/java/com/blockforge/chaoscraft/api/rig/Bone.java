package com.blockforge.chaoscraft.api.rig;

import java.util.ArrayList;
import java.util.List;

/** A group of blocks that move together. */
public final class Bone {
    public final int index;
    public final List<Part> parts = new ArrayList<>();

    Bone(int index) {
        this.index = index;
    }

    public Bone add(Part part) {
        parts.add(part);
        return this;
    }

    public Bone addAll(List<Part> more) {
        parts.addAll(more);
        return this;
    }
}
