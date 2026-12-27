package com.blockforge.chaoscraft.modes.chain.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

/**
 * The prison treadmill drags you back toward its grinding drums. Run against it, hop the rungs it throws
 * at you and keep out from under the dead weights that drop on one side of the belt or the other.
 */
public class PenalTreadwheel extends DodgeScript {
    private static final float WIDE = 2.6f;
    private static final float GRIND = -7.6f;
    private static final float SOURCE = 12;
    private static final int SLATS = 14;
    private static final int TELL = 26;

    private record Rung(Bone bone, int at) {}

    private record Weight(Bone bone, Bone mark, int at) {}

    private final Bone[] slats = new Bone[SLATS];
    private final List<Rung> rungs = new ArrayList<>();
    private final List<Weight> weights = new ArrayList<>();
    private final List<float[]> drops = new ArrayList<>();
    private Bone frameBone, drumLow, drumHigh;
    private int active;

    @Override
    protected void build() {
        active = Math.round(stage.option("active-ticks"));
        int warn = stage.warn();
        for (int i = 0; i < SLATS; i++) {
            slats[i] = bone();
            IronWorks.box(slats[i], i % 2 == 0 ? "polished_deepslate" : "iron_block", 0, 0.05f, 0, WIDE * 2, 0.1f, 0.9f);
        }
        frameBone = bone();
        for (int side = -1; side <= 1; side += 2) {
            IronWorks.box(frameBone, "polished_blackstone", side * (WIDE + 0.35f), 0.35f, 2, 0.4f, 0.7f, 20);
            IronWorks.box(frameBone, "iron_chain[axis=z]", side * (WIDE + 0.35f), 0.95f, 2, 0.6f, 0.6f, 20);
            for (int z = -8; z <= 12; z += 4) {
                IronWorks.box(frameBone, "dark_oak_log", side * (WIDE + 0.45f), 1.1f, z, 0.4f, 2.2f, 0.4f);
            }
            IronWorks.box(frameBone, "netherite_block", side * (WIDE + 0.6f), 1.6f, GRIND - 0.6f, 0.6f, 3.2f, 1.4f);
            IronWorks.box(frameBone, "polished_blackstone_bricks", side * (WIDE + 0.3f), 1.6f, SOURCE, 0.9f, 3.2f, 0.9f);
        }
        drumLow = drum();
        drumHigh = drum();

        int at = warn + 6;
        while (at < warn + active - 20) {
            Bone bone = bone();
            IronWorks.box(bone, "stripped_dark_oak_log[axis=x]", 0, 0.25f, 0, WIDE * 2, 0.45f, 0.4f);
            for (int i = -2; i <= 2; i++) {
                IronWorks.box(bone, "iron_block", i * 1.1f, 0.3f, 0, 0.16f, 0.6f, 0.5f);
            }
            rungs.add(new Rung(bone, at));
            at += Math.max(18, Math.round((24 + stage.random.nextInt(10)) / stage.speed()));
        }
        for (int when = warn + 34; when < warn + active - 10; when += Math.max(44, Math.round(56 / stage.speed()))) {
            Bone bone = bone();
            IronWorks.box(bone, "netherite_block", 0, 0.9f, 0, WIDE - 0.1f, 1.8f, 2.4f);
            IronWorks.box(bone, "iron_block", 0, 2.0f, 0, WIDE - 0.5f, 0.4f, 2.0f);
            IronWorks.box(bone, "iron_chain[axis=y]", 0, 5.2f, 0, 0.8f, 6, 0.8f);
            Bone mark = bone();
            IronWorks.box(mark, "red_stained_glass", 0, 0.14f, 0, WIDE - 0.2f, 0.08f, 2.3f);
            weights.add(new Weight(bone, mark, when));
            drops.add(null);
        }
        rail(fence(0));
    }

    private Bone drum() {
        Bone bone = bone();
        for (int i = 0; i < 8; i++) {
            double a = Math.PI * 2 * i / 8;
            IronWorks.box(bone, "iron_block", 0, cos(a) * 0.8f, sin(a) * 0.8f, WIDE * 2, 0.3f, 0.62f).rotX(a);
            for (int k = -2; k <= 2; k++) {
                IronWorks.box(bone, "netherite_block", k * 1.1f + (i % 2) * 0.4f, cos(a) * 1.1f, sin(a) * 1.1f,
                        0.18f, 0.5f, 0.18f).rotX(a);
            }
        }
        return bone;
    }

    private float belt() {
        return Math.min(0.17f, stage.option("belt-speed") * stage.speed());
    }

    private float rungSpeed() {
        return 0.24f * stage.speed();
    }

    private float rungZ(Rung rung, int t) {
        return SOURCE - rungSpeed() * (t - rung.at);
    }

    @Override
    public Fence fence(int t) {
        return Fence.box(0, 1, WIDE - 0.2f, 9);
    }

    @Override
    public int duration() {
        return stage.warn() + active + 14;
    }

    private Hit.Rect dropZone(float[] drop) {
        return new Hit.Rect(drop[0], drop[1], WIDE / 2 - 0.05f, 1.2f, 0, 0, 3);
    }

    @Override
    protected void frame(int t, Frame f) {
        int warn = stage.warn();
        boolean running = t >= warn && t < warn + active;
        float rise = smooth(t / (warn * 0.6f));
        float sink = -3.6f * (1 - rise);
        float moved = belt() * Math.max(0, Math.min(t - warn, active));
        for (int i = 0; i < SLATS; i++) {
            float z = -7.8f + ((i * 1.42f - moved) % (SLATS * 1.42f) + SLATS * 1.42f) % (SLATS * 1.42f);
            f.bone(slats[i]).at(0, sink, z);
        }
        f.bone(frameBone).at(0, sink, 0);
        f.bone(drumLow).at(0, 0.9f + sink, GRIND).rotX(-moved * 0.9f);
        f.bone(drumHigh).at(0, 3.0f + sink, GRIND - 0.3f).rotX(moved * 0.9f);

        if (running) {
            for (Actor actor : stage.actors) {
                if (Math.abs(actor.pos.x) <= WIDE + 0.3f && actor.pos.z > GRIND - 1 && actor.pos.z < SOURCE) {
                    f.push(actor.pos.x, actor.pos.z, 0.4f, 0, 0, -belt());
                }
            }
            f.hit(new Hit.Rect(0, GRIND, WIDE + 0.4f, 1.2f, 0, 0, 3));
            if (t % 3 == 0) f.particle("CRIT", 0, 1.2f, GRIND + 1.1f, 8, 1.4f);
            if (t % 10 == 0) f.sound("block.grindstone.use", 0, 1, GRIND, 2.5f, 0.5f);
        }

        for (Rung rung : rungs) {
            float z = rungZ(rung, t);
            Frame.State state = f.bone(rung.bone).at(0, 0, z);
            if (t < rung.at || z < GRIND + 0.6f) {
                state.hide();
                continue;
            }
            Hit.Lane zone = new Hit.Lane(-WIDE, z, WIDE, z, 0.4f, 0, 0.55f);
            f.hit(zone);
            if (t % 4 == 0 && z > 3) f.warn(zone, 0xFF8800);
            if (t == rung.at) f.sound("block.bamboo_wood_trapdoor.close", 0, 1, z, 3f, 0.6f);
        }

        for (int i = 0; i < weights.size(); i++) {
            Weight weight = weights.get(i);
            if (t == weight.at - TELL) {
                float side = stage.random.nextBoolean() ? 1 : -1;
                if (Math.abs(stage.target.pos.x) > 0.5f) side = Math.signum(stage.target.pos.x);
                drops.set(i, new float[]{side * WIDE / 2, Math.max(-4, Math.min(6, stage.target.pos.z))});
                f.sound("block.chain.break", drops.get(i)[0], 6, drops.get(i)[1], 3f, 0.6f);
            }
            float[] drop = drops.get(i);
            Frame.State state = f.bone(weight.bone);
            Frame.State mark = f.bone(weight.mark);
            if (drop == null || t > weight.at + 18) {
                state.hide();
                mark.hide();
                continue;
            }
            float fall = clamp01((t - weight.at + 5) / 5f);
            float y = 6 * (1 - fall * fall) + 8 * smooth((t - weight.at - 8) / 10f);
            state.at(drop[0], y, drop[1]);
            mark.at(drop[0], 0, drop[1]);
            if (t >= weight.at) mark.hide();
            if (t < weight.at && t % 4 == 0) f.warn(dropZone(drop), 0xFF3030);
            if (t >= weight.at && t < weight.at + 3) f.hit(dropZone(drop));
            if (t == weight.at) {
                f.sound("block.anvil.land", drop[0], 0, drop[1], 3f, 0.5f);
                f.particle("CLOUD", drop[0], 0.3f, drop[1], 20, 1.2f);
            }
        }
        if (t == 0) f.sound("block.chain.place", 0, 1, 4, 3f, 0.5f);
        if (t == warn - 14) f.notice("Run against the belt and hop the rungs!", 0xFFA030);
    }

    @Override
    public int immunityTicks() {
        return 18;
    }

    /** Whether a rung is under someone standing this far along on that tick. */
    private boolean rungAt(int t, float z) {
        for (Rung rung : rungs) {
            float at = rungZ(rung, t);
            if (t >= rung.at && at >= GRIND + 0.6f && Math.abs(at - z) <= 0.5f) return true;
        }
        return false;
    }

    @Override
    public Coach coach(int t, Actor me) {
        float x = Math.max(-1.3f, Math.min(1.3f, me.pos.x));
        for (int i = 0; i < weights.size(); i++) {
            float[] drop = drops.get(i);
            if (drop != null && t <= weights.get(i).at + 2) x = -Math.signum(drop[0]) * 1.35f;
        }
        Coach go = Coach.run(x, 2, "Run against the belt, hop the rungs");
        if (me.air <= 0.001f && !rungAt(t, me.pos.z) && (rungAt(t + 1, me.pos.z) || rungAt(t + 2, me.pos.z))) {
            return go.andJump();
        }
        return go;
    }
}
