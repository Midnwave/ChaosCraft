package com.blockforge.chaoscraft.modes.chain.attacks.reflex;

import com.blockforge.chaoscraft.api.rig.*;

/** What the dodge set shares: beats, aim, posing, warnings and chains strung between moving things. */
abstract class Reflex extends ZoneScript {
    /** Never aim further from where the attack started than this. */
    private static final float ROAM = 48;

    /** Ticks at normal speed, stretched or squeezed by the speed knob but never under the least a player needs. */
    protected final int beat(float ticks, int least) {
        return Math.max(least, Math.round(ticks / stage.speed()));
    }

    protected final float clampSize(float least, float most) {
        return Math.max(least, Math.min(most, stage.size()));
    }

    /** Hides every bone; whatever is wanted this tick is then posed with put. */
    protected final void blank(Frame f) {
        for (Bone bone : bones()) f.bone(bone).visible = false;
    }

    protected static Frame.State put(Frame f, Bone bone, float x, float y, float z) {
        Frame.State state = f.bone(bone);
        state.visible = true;
        return state.at(x, y, z);
    }

    /** Where the target will be in so many ticks if they carry on as they are. */
    protected final float[] ahead(int ticks) {
        return ahead(ticks, 0, 0, ROAM);
    }

    /** The same, kept within reach of a middle point (the yard they are fenced into). */
    protected final float[] ahead(int ticks, float cx, float cz, float reach) {
        Actor who = stage.target;
        float vx = who.velocity.x, vz = who.velocity.z;
        float pace = (float) Math.hypot(vx, vz);
        if (pace > 0.3f) {
            vx *= 0.3f / pace;
            vz *= 0.3f / pace;
        }
        float x = who.pos.x + vx * ticks - cx, z = who.pos.z + vz * ticks - cz;
        float far = (float) Math.hypot(x, z);
        if (far > reach) {
            x *= reach / far;
            z *= reach / far;
        }
        return new float[]{cx + x, cz + z};
    }

    /** Outlines a zone while this is called every tick. */
    protected static void mark(Frame f, int t, Hit zone, int colour) {
        if (t % 4 == 0) f.warn(zone, colour);
    }

    /** A chain in many short lengths, to be strung between two moving points. */
    protected final Bone[] rope(int lengths, float thick) {
        Bone[] rope = new Bone[lengths];
        for (int i = 0; i < lengths; i++) {
            rope[i] = bone();
            rope[i].add(Part.box("iron_chain[axis=z]", 0, 0, 0, thick, thick, 1).ghost());
        }
        return rope;
    }

    protected static void stretch(Frame f, Bone[] rope, float x1, float y1, float z1, float x2, float y2, float z2) {
        float dx = (x2 - x1) / rope.length, dy = (y2 - y1) / rope.length, dz = (z2 - z1) / rope.length;
        float length = (float) Math.sqrt(dx * dx + dy * dy + dz * dz);
        double yaw = Math.atan2(dx, dz);
        double pitch = -Math.atan2(dy, Math.hypot(dx, dz));
        for (int i = 0; i < rope.length; i++) {
            put(f, rope[i], x1 + dx * (i + 0.5f), y1 + dy * (i + 0.5f), z1 + dz * (i + 0.5f))
                    .rotY(yaw).rotX(pitch).scale(1, 1, Math.max(0.05f, length * 1.06f));
        }
    }
}
