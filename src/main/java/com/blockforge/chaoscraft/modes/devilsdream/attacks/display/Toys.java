package com.blockforge.chaoscraft.modes.devilsdream.attacks.display;

import com.blockforge.chaoscraft.api.rig.Bone;
import com.blockforge.chaoscraft.api.rig.Frame;
import com.blockforge.chaoscraft.api.rig.Part;
import com.blockforge.chaoscraft.api.rig.Shapes;
import org.joml.Vector3f;

/** Block building and posing shared by the dream's structures and set pieces. Everything here is looks only. */
public final class Toys {
    public static final float PI = (float) Math.PI;
    public static final float TAU = (float) (Math.PI * 2);

    private Toys() {}

    public static Bone box(Bone bone, String block, float x, float y, float z, float sx, float sy, float sz) {
        return bone.add(Part.box(block, x, y, z, sx, sy, sz).ghost());
    }

    public static Part part(String block, float x, float y, float z, float sx, float sy, float sz) {
        return Part.box(block, x, y, z, sx, sy, sz).ghost();
    }

    public static Bone beam(Bone bone, String block, float ax, float ay, float az, float bx, float by, float bz,
                            float thick) {
        return bone.add(Shapes.beam(block, new Vector3f(ax, ay, az), new Vector3f(bx, by, bz), thick).ghost());
    }

    /** A flat circle on the ground. */
    public static Bone ring(Bone bone, String block, float radius, int segments, float width, float height, float y) {
        for (Part part : Shapes.ring(block, radius, segments, width, height, y)) bone.add(part.ghost());
        return bone;
    }

    public static Bone disc(Bone bone, String block, float radius, float thickness, float y, int layers) {
        for (Part part : Shapes.disc(block, radius, thickness, y, layers)) bone.add(part.ghost());
        return bone;
    }

    /** A disc standing upright and facing along z: a dial, a button, a wheel. */
    public static Bone wheel(Bone bone, String block, float x, float y, float z, float radius, float thickness) {
        float side = radius * 1.72f;
        for (int i = 0; i < 4; i++) {
            bone.add(part(block, x, y, z + i * 0.003f, side, side, thickness).rotZ(PI / 8 * i));
        }
        return bone;
    }

    public static Bone orb(Bone bone, String block, float x, float y, float z, float radius) {
        for (Part part : Shapes.orb(block, radius)) {
            part.center.add(x, y, z);
            bone.add(part.ghost());
        }
        return bone;
    }

    public static Frame.State put(Frame f, Bone bone, float x, float y, float z) {
        return f.bone(bone).at(x, y, z);
    }

    /** Stretches a one-block-long bar from one floor point to another. */
    public static Frame.State span(Frame f, Bone bar, float x1, float z1, float x2, float z2, float y) {
        float dx = x2 - x1;
        float dz = z2 - z1;
        float length = (float) Math.sqrt(dx * dx + dz * dz);
        return f.bone(bar).at((x1 + x2) / 2, y, (z1 + z2) / 2).rotY(Math.atan2(dx, dz)).scale(1, 1, length);
    }

    /** Stretches a one-block-long bar (lying along z) between two points anywhere in the air. */
    public static Frame.State stretch(Frame f, Bone bar, float x1, float y1, float z1, float x2, float y2, float z2) {
        Vector3f direction = new Vector3f(x2 - x1, y2 - y1, z2 - z1);
        float length = direction.length();
        Frame.State state = f.bone(bar).at((x1 + x2) / 2, (y1 + y2) / 2, (z1 + z2) / 2).scale(1, 1, length);
        if (length > 1e-4f) state.rot.rotationTo(new Vector3f(0, 0, 1), direction.normalize());
        return state;
    }

    /** A spot {@code radius} from the middle at {@code angle}; 0 is +z. */
    public static float[] polar(double angle, float radius) {
        return new float[]{(float) Math.sin(angle) * radius, (float) Math.cos(angle) * radius};
    }

    /** Keeps a point within a circle round the middle. */
    public static float[] within(float x, float z, float radius) {
        float d = (float) Math.sqrt(x * x + z * z);
        return d <= radius ? new float[]{x, z} : new float[]{x / d * radius, z / d * radius};
    }

    public static void hide(Frame f, Bone... bones) {
        for (Bone bone : bones) f.bone(bone).hide();
    }
}
