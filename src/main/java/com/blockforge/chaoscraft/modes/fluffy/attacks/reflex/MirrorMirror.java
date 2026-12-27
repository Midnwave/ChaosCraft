package com.blockforge.chaoscraft.modes.fluffy.attacks.reflex;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.fluffy.attacks.dodge.FluffyShapes;

/**
 * A kitten prowls round a great hand mirror. The only safe place is where its reflection would be: the
 * other side of the mirror, just as far out. When the mirror flashes, everywhere else is scratched.
 */
final class MirrorMirror extends Reflex {
    private Bone mirror, kitten, head, ghost;
    private int flashes, beat, stop;
    private float safe;
    private float[] angle, out;

    @Override
    protected float yard() {
        return sized(6);
    }

    @Override
    protected void make() {
        flashes = Math.round(stage.option("flashes"));
        beat = Math.max(36, beat(stage.option("beat")));
        stop = Math.max(14, beat(16));
        safe = stage.option("safe") * size;
        end = stage.warn() + flashes * beat + 14;
        angle = new float[end + 1];
        out = new float[end + 1];

        float[] start = aim(stage.target, 0.5f);
        float a = Math.hypot(start[0], start[1]) > 1 ? heading(start[0], start[1])
                : stage.random.nextFloat() * (float) Math.PI * 2;
        float far = spread();
        float way = stage.random.nextBoolean() ? 1 : -1;
        int t = 0;
        for (; t < stage.warn() && t <= end; t++) {
            angle[t] = a;
            out[t] = far;
        }
        for (int k = 0; k < flashes; k++) {
            int flash = stage.warn() + (k + 1) * beat;
            float fromA = a, fromOut = far;
            if (stage.random.nextFloat() < 0.35f) way = -way;
            // The first pose is the one it walked in with
            float walk = k == 0 ? 0 : way * (0.5f + 0.6f * stage.random.nextFloat());
            float hop = k == 0 ? 0 : (stage.random.nextBoolean() ? 1 : -1) * 0.4f;
            if (Math.abs(walk + hop) < 0.6f && k > 0) walk += way * 0.6f;
            far = k == 0 ? far : spread();
            int move = stage.warn() + k * beat + 6, pounce = flash - stop - 4;
            for (; t < flash + 6 && t <= end; t++) {
                float p = smooth((t - move) / (float) Math.max(1, pounce - move));
                float q = smooth((t - pounce) / 4f);
                angle[t] = fromA + walk * p + hop * q;
                out[t] = lerp(fromOut, far, p);
            }
            a = fromA + walk + hop;
        }
        for (; t <= end; t++) {
            angle[t] = a;
            out[t] = far;
        }
        mirror = bone();
        FluffyShapes.disc(mirror, "light_blue_stained_glass", 0, 0.08f, 0, 1.35f, 0.08f);
        FluffyShapes.ring(mirror, "gold_block", 0, 0.14f, 0, 1.45f, 16, 0.28f, 0.2f);
        FluffyShapes.add(mirror, "gold_block", 0, 0.14f, -2.05f, 0.4f, 0.2f, 1.1f);
        FluffyShapes.ball(mirror, "pink_concrete", 0, 0.18f, -2.7f, 0.25f);
        kitten = bone();
        FluffyShapes.ball(kitten, "orange_wool", 0, 0.75f, -0.35f, 0.65f);
        FluffyShapes.add(kitten, "white_wool", 0, 0.6f, 0.15f, 0.7f, 0.7f, 0.4f);
        for (int s = -1; s <= 1; s += 2) {
            FluffyShapes.add(kitten, "white_wool", s * 0.32f, 0.2f, 0.4f, 0.3f, 0.4f, 0.4f);
        }
        FluffyShapes.add(kitten, "orange_wool", 0, 1.35f, -1.05f, 0.22f, 1.0f, 0.22f);
        head = bone();
        FluffyShapes.catHead(head, 0, 0.52f, "orange_wool", "pink_concrete", "lime_concrete");
        ghost = bone();
        FluffyShapes.ball(ghost, "white_stained_glass", 0, 0.75f, -0.35f, 0.65f);
        FluffyShapes.ball(ghost, "white_stained_glass", 0, 1.55f, 0.35f, 0.52f);
        for (int s = -1; s <= 1; s += 2) {
            FluffyShapes.add(ghost, "white_stained_glass", s * 0.34f, 2.1f, 0.35f, 0.24f, 0.4f, 0.14f);
        }
    }

    private float spread() {
        return safe + 0.9f + stage.random.nextFloat() * 1.0f;
    }

    /** Where the kitten's reflection stands: the far side of the mirror, just as far out. */
    private float[] reflection(int t) {
        t = Math.max(0, Math.min(end, t));
        return new float[]{-sin(angle[t]) * out[t], -cos(angle[t]) * out[t]};
    }

    @Override
    protected void play(int t, Frame f) {
        if (t == 4) f.notice("Stand where the kitten's reflection would be!", 0x9FE8FF);
        f.bone(mirror).at(0, -0.8f * (1 - smooth(t / 12f)), 0).rotY(Math.PI / 4);
        int now = Math.min(end, t);
        float x = sin(angle[now]) * out[now], z = cos(angle[now]) * out[now];
        int before = Math.max(0, now - 1);
        float moved = (float) Math.hypot(x - sin(angle[before]) * out[before], z - cos(angle[before]) * out[before]);
        float bob = moved > 0.02f ? Math.abs(sin(t * 0.8)) * 0.18f : 0;
        float yaw = heading(-x, -z);
        f.bone(kitten).at(x, bob, z).rotY(yaw).scale(size);
        float[] nose = turned(x, z, yaw, 0, 0.35f * size);
        f.bone(head).at(nose[0], (1.0f + bob) * size, nose[1]).rotY(yaw).rotZ(moved > 0.02f ? 0 : sin(t * 0.2) * 0.2)
                .scale(size);
        if (moved > 0.02f && t % 5 == 0) f.sound("block.wool.step", x, 0.5f, z, 3f, 1.6f);

        // Written down at the last moment, so no outline on the floor gives the spot away
        int coming = t + 4 - stage.warn();
        if (coming > 0 && coming % beat == 0 && coming / beat <= flashes) {
            float[] spot = reflection(t + 4);
            plan(t + 4, t + 7, new Hit.Sector(spot[0], spot[1], safe, 40, (float) -Math.PI, (float) Math.PI, 0, 3));
        }
        float[] q = reflection(t);
        int k = (t - stage.warn()) / beat;
        int into = t - stage.warn() - k * beat;
        boolean running = t >= stage.warn() && k < flashes;
        int left = beat - into;
        if (t % 4 == 0 && running) {
            // The line through the middle of the mirror: the rest is for you to judge
            for (float u = 0.25f; u <= 0.75f; u += 0.1f) {
                f.dust(0xFFB0E0, lerp(x, -x, u), 0.25f, lerp(z, -z, u), 1, 0, 1.0f);
            }
        }
        if (running && left == stop) {
            f.sound("entity.cat.purreow", x, 1, z, 4f, 1.3f);
            f.sound("block.note_block.chime", 0, 1, 0, 4f, 0.7f);
        }
        if (running && left < stop && left % 4 == 0) {
            f.sound("block.note_block.hat", 0, 1, 0, 4f, 1.6f - left / (float) stop);
            f.particle("END_ROD", 0, 0.5f, 0, 8, 0.7f);
        }
        if (t > stage.warn() && into == 0 && k <= flashes) {
            f.sound("block.amethyst_block.resonate", 0, 1, 0, 4f, 1.8f);
            f.sound("entity.cat.hiss", q[0], 1, q[1], 3f, 1.4f);
            f.particle("FLASH", 0, 1.5f, 0, 1, 0);
            for (int i = 0; i < 70; i++) {
                double a = stage.random.nextDouble() * Math.PI * 2, r = stage.random.nextDouble() * yard();
                float px = (float) (Math.sin(a) * r), pz = (float) (Math.cos(a) * r);
                if (Math.hypot(px - q[0], pz - q[1]) > safe) f.particle("SWEEP_ATTACK", px, 0.6f, pz, 1, 0);
            }
        }
        Frame.State seen = f.bone(ghost).hide();
        if (t > stage.warn() && into >= 0 && into < 7 && k >= 1 && k <= flashes) {
            seen.visible = true;
            seen.at(q[0], 0, q[1]).rotY(heading(-q[0], -q[1])).scale(size);
            ring(f, 0x60FF90, q[0], 0.15f, q[1], safe, 20);
        }
    }

    @Override
    public Coach coach(int t, Actor me) {
        if (t >= end - 12) return Coach.NONE;
        float[] q = reflection(t);
        return Coach.run(q[0], q[1], "Mirror the kitten");
    }
}
