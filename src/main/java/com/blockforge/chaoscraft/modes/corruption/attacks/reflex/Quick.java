package com.blockforge.chaoscraft.modes.corruption.attacks.reflex;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.corruption.attacks.display.Blight;
import com.blockforge.chaoscraft.modes.corruption.attacks.display.Rot;

/** What the dodge set shares: the timetable and yard of {@link Blight}, plus a few shapes and sums. */
abstract class Quick extends Blight {
    /** Tops and bottoms of hits: one that must be left, one that can be hopped, one that can be ducked. */
    static final float FULL = 2.4f, LOW = 0.55f, HEAD = 1.55f, ROOF = 2.6f;
    static final float TAU = (float) (Math.PI * 2);

    final float px() {
        return stage.target.pos.x;
    }

    final float pz() {
        return stage.target.pos.z;
    }

    static Frame.State pose(Frame f, Bone bone) {
        return Rot.pose(f, bone);
    }

    static Part box(String block, float x, float y, float z, float sx, float sy, float sz) {
        return Rot.box(block, x, y, z, sx, sy, sz);
    }

    static Part beam(String block, float x1, float y1, float z1, float x2, float y2, float z2, float thick) {
        return Rot.beam(block, x1, y1, z1, x2, y2, z2, thick);
    }

    final Bone make(Part... parts) {
        Bone bone = bone();
        for (Part part : parts) bone.add(part);
        return bone;
    }

    final Bone[] makeMany(int count, Part... parts) {
        Bone[] bones = new Bone[count];
        for (int i = 0; i < count; i++) {
            bones[i] = bone();
            for (Part part : parts) bones[i].add(copy(part));
        }
        return bones;
    }

    private static Part copy(Part part) {
        Part twin = new Part(part.block).ghost();
        twin.center.set(part.center);
        twin.half.set(part.half);
        twin.rot.set(part.rot);
        return twin;
    }

    /** A round eyeball looking along +z. */
    static void eyeball(Bone bone, String iris, float r) {
        for (Part part : Shapes.orb("sculk", r)) bone.add(part.ghost());
        bone.add(box(iris, 0, 0, r * 0.95f, r * 1.1f, r * 0.8f, 0.18f));
        bone.add(box(iris, 0, 0, r * 0.96f, r * 0.8f, r * 1.1f, 0.17f));
        bone.add(box("black_concrete", 0, 0, r * 1.05f, r * 0.28f, r * 0.72f, 0.14f));
    }

    /** Spreads a set of bones round a circle, turned to face its middle. */
    static void circle(Frame f, Bone[] ring, float x, float z, float radius, float y) {
        for (int i = 0; i < ring.length; i++) {
            float a = TAU * i / ring.length;
            pose(f, ring[i]).at(x + sin(a) * radius, y, z + cos(a) * radius).rotY(a);
        }
    }

    static void hide(Frame f, Bone... bones) {
        for (Bone bone : bones) f.bone(bone).hide();
    }

    /** The point a way off another, on a heading (0 = +z, positive toward +x). */
    static float[] off(float x, float z, double heading, float far) {
        return new float[]{x + sin(heading) * far, z + cos(heading) * far};
    }

    /** The heading from one floor point to another. */
    static float towards(float fromX, float fromZ, float toX, float toZ) {
        return (float) Math.atan2(toX - fromX, toZ - fromZ);
    }

    static float dist(float ax, float az, float bx, float bz) {
        return (float) Math.hypot(ax - bx, az - bz);
    }

    /** Does a zone hurt at any of the next few ticks, at head height? */
    final boolean duckSoon(int t, Actor me, int ahead) {
        Actor probe = new Actor(me.id);
        probe.pos.set(me.pos.x, 0, me.pos.z);
        for (int k = 0; k < ahead; k++) {
            for (Hit hit : at(t + k)) {
                boolean high = hit instanceof Hit.Rect r && r.yMin() >= HEAD
                        || hit instanceof Hit.Lane l && l.yMin() >= HEAD
                        || hit instanceof Hit.Circle c && c.yMin() >= HEAD;
                if (high && HitMath.touches(hit, null, probe, java.util.List.of())) return true;
            }
        }
        return false;
    }
}
