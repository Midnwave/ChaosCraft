package com.blockforge.chaoscraft.modes.chain.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;
import org.joml.Vector3f;

/**
 * A twisted tunnel of two iron strands bores down a lane. Each strand sweeps under your feet in turn:
 * stand in the middle of the floor and skip over them like a rope.
 */
public class HelixTunnel extends DodgeScript {
    private static final float RADIUS = 2.6f;
    private static final float LENGTH = 24;
    private static final int PIECES = 46;
    private static final float START = 10;

    private Bone tunnel, hoops;
    private float speed, pitch;

    @Override
    protected void build() {
        speed = 0.2f * stage.speed();
        // A strand passes underfoot every half turn, never faster than a jump can be repeated
        pitch = 2 * speed * Math.max(16, 18 / stage.speed());

        tunnel = bone();
        for (int strand = 0; strand < 2; strand++) {
            Vector3f before = point(strand, 0);
            for (int i = 1; i <= PIECES; i++) {
                Vector3f after = point(strand, LENGTH * i / PIECES);
                tunnel.add(Shapes.beam(strand == 0 ? "iron_block" : "waxed_copper_block", before, after, 0.34f));
                before = after;
            }
        }
        hoops = bone();
        for (float z = 1; z < LENGTH; z += 4) {
            Vector3f a = point(0, z);
            Vector3f b = point(1, z);
            hoops.add(Shapes.beam("iron_chain[axis=z]", a, b, 0.25f).ghost());
        }
        for (float z : new float[]{0, LENGTH}) {
            for (int i = 0; i < 16; i++) {
                double a = Math.PI * 2 * i / 16;
                hoops.add(Part.box("polished_blackstone", sin(a) * (RADIUS + 0.4f), RADIUS + cos(a) * (RADIUS + 0.4f), z,
                        1.15f, 0.3f, 0.3f).rotZ(-a).ghost());
            }
        }
        rail(fence(0));
    }

    /** A strand's place, this far along from the front of the tunnel. */
    private Vector3f point(int strand, float along) {
        double a = angle(strand, along);
        return new Vector3f(RADIUS * sin(a), RADIUS - RADIUS * cos(a), along);
    }

    private double angle(int strand, float along) {
        return Math.PI * 2 * along / pitch + Math.PI * strand;
    }

    /** Where the front of the tunnel is. */
    private float front(int t) {
        return START - speed * Math.max(0, t - stage.warn());
    }

    @Override
    public Fence fence(int t) {
        return Fence.box(0, 0, 2.2f, 9);
    }

    @Override
    public int duration() {
        return stage.warn() + (int) Math.ceil((START + LENGTH + 9) / speed) + 5;
    }

    @Override
    protected void frame(int t, Frame f) {
        float rise = smooth(t / (stage.warn() * 0.7f));
        float z = front(t);
        float lift = -(2 * RADIUS + 0.6f) * (1 - rise);
        boolean live = t >= stage.warn() && z + LENGTH > -9;
        Frame.State state = f.bone(tunnel).at(0, lift, z);
        Frame.State rings = f.bone(hoops).at(0, lift, z);
        if (z + LENGTH <= -9) {
            state.hide();
            rings.hide();
        }
        if (live) state.danger();
        if (t == 0) f.sound("block.grindstone.use", 0, 2, START, 3f, 0.6f);
        if (t == stage.warn()) f.notice("Stand in the middle and skip the strands", 0xFFA030);
        if (live && t % 4 == 0 && z < 9) f.particle("CRIT", 0, 0.15f, Math.max(-9, z), 6, 0.6f);
        if (live && t % 8 == 0) f.sound("block.chain.step", 0, 1, Math.max(0, z), 2.5f, 0.6f);
    }

    @Override
    public int immunityTicks() {
        return 12;
    }

    /** Would a strand be around the feet of someone standing here on that tick? */
    private boolean underfoot(int t, float x, float z) {
        if (t < stage.warn()) return false;
        for (int strand = 0; strand < 2; strand++) {
            for (float near = -0.35f; near <= 0.36f; near += 0.175f) {
                float along = z + near - front(t);
                if (along < 0 || along > LENGTH) continue;
                double a = angle(strand, along);
                if (Math.abs(RADIUS * sin(a) - x) < 0.65f && RADIUS - RADIUS * cos(a) < 0.9f) return true;
            }
        }
        return false;
    }

    @Override
    public Coach coach(int t, Actor me) {
        Coach go = Coach.run(0, me.pos.z, "Stand in the middle and skip the strands");
        if (me.air > 0.001f) return go;
        float x = me.pos.x;
        for (int k = 0; k <= 4; k++) {
            if (k > 0) x -= Math.signum(x) * Math.min(Math.abs(x), Sim.SPRINT);
            if (underfoot(t + k, x, me.pos.z)) return k <= 3 ? go.andJump() : go;
        }
        return go;
    }
}
