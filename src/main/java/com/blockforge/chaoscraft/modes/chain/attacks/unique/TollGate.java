package com.blockforge.chaoscraft.modes.chain.attacks.unique;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/**
 * Walls of bars grind across the yard. The gold toll gate opens for anyone who can leave a shackle in
 * the turnkey's box, and takes it as they pass. Everyone else has to make for the broken stretch with
 * the green lamps.
 */
public class TollGate extends DodgeScript {
    private static final float FROM = 11, GAP = 1.1f, GATE = 1.0f;
    private static final int WAIT = 38, POSTS = 21;

    private final Bone[] post = new Bone[POSTS];
    private Bone rails, gate, lamps, turnkey;
    private float[] gapX, gateX;
    private final Set<UUID> paid = new HashSet<>();
    private int walls, travel, launched;
    private float speed;

    @Override
    protected void build() {
        walls = Math.round(stage.option("walls"));
        speed = Math.min(0.26f, stage.option("wall-speed") * stage.speed());
        travel = (int) Math.ceil(FROM * 2 / speed);
        gapX = new float[walls];
        gateX = new float[walls];
        for (int k = 0; k < walls; k++) {
            gapX[k] = (3.6f + stage.random.nextFloat() * 1.8f) * (stage.random.nextBoolean() ? 1 : -1);
        }
        for (int i = 0; i < POSTS; i++) {
            post[i] = bone();
            Irons.box(post[i], "iron_block", 0, 1.4f, 0, 0.18f, 2.8f, 0.18f);
            Irons.box(post[i], "netherite_block", 0, 2.9f, 0, 0.12f, 0.34f, 0.12f).rotY(Math.PI / 4);
        }
        rails = bone();
        Irons.box(rails, "polished_blackstone", 0, 3.3f, 0, 16, 0.3f, 0.4f);
        for (int s = -1; s <= 1; s += 2) Irons.post(rails, s * 8, 0, 3.4f, 0.5f);
        gate = bone();
        for (int i = -2; i <= 2; i++) Irons.box(gate, "gold_block", i * 0.45f, 1.3f, 0, 0.16f, 2.6f, 0.16f);
        Irons.box(gate, "gold_block", 0, 1.3f, 0, 2.1f, 0.18f, 0.22f).glow(0xFFD24A);
        Irons.box(gate, "barrel", 0, 3.7f, 0, 0.8f, 0.7f, 0.7f);
        lamps = bone();
        for (int s = -1; s <= 1; s += 2) {
            Irons.box(lamps, "verdant_froglight", s * (GAP + 0.15f), 3.0f, 0, 0.36f, 0.36f, 0.36f).glow(0x40FF60);
            Irons.box(lamps, "lime_concrete", s * (GAP + 0.1f), 0.1f, 0, 0.2f, 0.2f, 0.6f);
        }
        turnkey = bone();
        Irons.warder(turnkey, 0.9f);
        rail(fence(0));
    }

    private int span() {
        return WAIT + travel + 4;
    }

    private int starts(int k) {
        return stage.warn() + k * span();
    }

    @Override
    public int duration() {
        return starts(walls - 1) + span() + 10;
    }

    @Override
    public Fence fence(int t) {
        return Fence.box(0, 0, 7, 7);
    }

    private int current(int t) {
        return Math.max(0, Math.min(walls - 1, (t - stage.warn()) / span()));
    }

    /** Walls take it in turns to come from either end of the yard. */
    private static float end(int k) {
        return k % 2 == 0 ? FROM : -FROM;
    }

    private float wallZ(int k, int t) {
        float gone = Math.min(FROM * 2, speed * Math.max(0, t - starts(k) - WAIT));
        return end(k) - Math.signum(end(k)) * gone;
    }

    @Override
    protected void frame(int t, Frame f) {
        int k = current(t);
        if (launched == k && t >= starts(k)) {
            launched++;
            gateX[k] = Math.max(-2.5f, Math.min(2.5f, stage.target.pos.x));
            paid.clear();
            f.sound("block.iron_door.close", 0, 2, end(k), 4f, 0.5f);
            f.sound("block.chain.place", 0, 2, end(k), 4f, 0.5f);
        }
        float rise = smooth((t - starts(k) + (k == 0 ? stage.warn() : 0)) / 20f);
        float z = wallZ(k, t);
        float sink = -4 * (1 - rise);
        for (int i = 0; i < POSTS; i++) {
            float x = -7.5f + i * 0.75f;
            f.bone(post[i]).at(x, sink, z);
            if (Math.abs(x - gapX[k]) < GAP + 0.1f || Math.abs(x - gateX[k]) <= GATE) f.bone(post[i]).hide();
        }
        f.bone(rails).at(0, sink, z);
        f.bone(gate).at(gateX[k], sink + (paid.isEmpty() ? 0 : 2.2f), z);
        f.bone(lamps).at(gapX[k], sink, z);
        f.bone(turnkey).at(gateX[k] + 1.6f, sink, z + Math.signum(end(k)) * 0.9f).rotY(end(k) > 0 ? Math.PI : 0);
        if (launched <= k) f.bone(gate).hide();

        boolean moving = t >= starts(k) + WAIT && t < starts(k) + WAIT + travel;
        if (moving) {
            for (Actor actor : stage.actors) {
                if (Math.abs(actor.pos.z - z) > 0.55f || Math.abs(actor.pos.x) > 8.3f) continue;
                if (Math.abs(actor.pos.x - gapX[k]) <= GAP || paid.contains(actor.id)) continue;
                if (Math.abs(actor.pos.x - gateX[k]) <= GATE && stage.stacks(actor) > 0) {
                    paid.add(actor.id);
                    stage.release(actor);
                    f.sound("block.iron_door.open", gateX[k], 2, z, 3f, 1.4f);
                    f.sound("entity.experience_orb.pickup", gateX[k], 2, z, 3f, 0.6f);
                } else {
                    Irons.catchOut(f, actor);
                }
            }
            if (t % 3 == 0) {
                for (float x = -7; x <= 7; x += 1) {
                    if (Math.abs(x - gapX[k]) > GAP) f.particle("CRIT", x, 0.15f, z, 1, 0.3f);
                }
            }
            if (t % 8 == 0) f.sound("block.grindstone.use", 0, 0.5f, z, 2.5f, 0.5f);
        } else if (t >= starts(k) && t < starts(k) + WAIT) {
            if (t % 8 == 0) f.sound("block.note_block.hat", gapX[k], 2, z, 4f, 1.3f);
        }
        if (t % 6 == 0 && t >= stage.warn()) {
            f.dust(0x40FF60, gapX[k], 1.0f, z, 8, 0.6f, 1.2f);
            f.dust(0xFFD24A, gateX[k], 3.4f, z, 4, 0.5f, 1.2f);
        }
    }

    @Override
    public Coach coach(int t, Actor me) {
        if (t < 8) return Coach.NONE;
        int k = current(t);
        float z = Math.max(-6.5f, Math.min(6.5f, me.pos.z));
        if (stage.stacks(me) > 0 && launched > k) return Coach.run(gateX[k], z, "Pay at the gold gate");
        return Coach.run(gapX[k], z, "Make for the gap");
    }
}
