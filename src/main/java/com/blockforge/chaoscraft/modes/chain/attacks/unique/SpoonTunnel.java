package com.blockforge.chaoscraft.modes.chain.attacks.unique;

import com.blockforge.chaoscraft.api.rig.*;

/**
 * Dig your way out with a spoon. Work at the loose flagstone, but when the gaoler's keys jingle get back
 * to your straw before he looks in. The hole stays as deep as you left it. Get out and every shackle
 * stays behind.
 */
public class SpoonTunnel extends CellTask {
    private static final int LOOKING = 24, WALK = 56;

    private Bone bunk, flag, hole, spoil, door, warder, lantern;
    private float digX, digZ, bunkX, bunkZ, doorX, doorZ, doorYaw, progress, needed;
    private int call = -1, nextCall, nextFall;
    private boolean digging;

    @Override
    protected void make() {
        needed = stage.option("dig-ticks");
        double a = stage.random.nextDouble() * Math.PI * 2;
        digX = sin(a) * 5.2f;
        digZ = cos(a) * 5.2f;
        bunkX = -sin(a) * 4.2f;
        bunkZ = -cos(a) * 4.2f;
        double side = a + (stage.random.nextBoolean() ? 1 : -1) * Math.PI / 2;
        doorX = sin(side) * 9.4f;
        doorZ = cos(side) * 9.4f;
        doorYaw = (float) (side + Math.PI);
        nextCall = stage.warn() + pace(70);
        nextFall = stage.warn() + pace(60);

        bunk = bone();
        Irons.box(bunk, "hay_block", 0, 0.12f, 0, 2.2f, 0.24f, 2.2f);
        Irons.box(bunk, "brown_wool", 0, 0.27f, -0.3f, 1.9f, 0.08f, 1.4f);
        Irons.box(bunk, "white_wool", 0, 0.34f, 0.75f, 1.2f, 0.18f, 0.5f);
        Irons.ring(bunk, "lime_concrete", 1.5f, 18, 0.12f, 0.06f, 0.05f);
        flag = bone();
        Irons.box(flag, "smooth_stone", 0, 0, 0, 1.4f, 0.14f, 1.4f);
        hole = bone();
        Irons.box(hole, "black_concrete", 0, 0.04f, 0, 1.5f, 0.06f, 1.5f);
        Irons.ring(hole, "cobblestone", 1.0f, 12, 0.34f, 0.18f, 0.09f);
        spoil = bone();
        Irons.box(spoil, "brown_terracotta", 0, 0.5f, 0, 1.0f, 1.0f, 1.0f).rotY(Math.PI / 4);
        Irons.box(spoil, "cobblestone", 0.2f, 0.3f, 0.3f, 0.6f, 0.6f, 0.6f);
        door = bone();
        for (int s = -1; s <= 1; s += 2) Irons.box(door, "polished_blackstone_bricks", s * 1.5f, 2, 0, 0.8f, 4, 0.8f);
        Irons.box(door, "polished_blackstone_bricks", 0, 4.3f, 0, 3.8f, 0.6f, 0.9f);
        Irons.bars(door, -1.1f, 0.2f, 1.1f, 0.2f, 3.8f, 0.45f);
        warder = bone();
        Irons.warder(warder, 1.05f);
        lantern = bone();
        Irons.box(lantern, "lantern", 0, 0, 0, 0.7f, 0.8f, 0.7f).glow(0xFF5030);
    }

    /** Ticks he stays away: the walk over from the straw, then the digging itself. */
    private int away() {
        return WALK + pace(stage.option("quiet-ticks"));
    }

    @Override
    protected int window() {
        // One more round of the keys than the digging strictly takes
        int rounds = (int) Math.ceil(needed / (float) pace(stage.option("quiet-ticks"))) + 1;
        return real(80 + rounds * (heard() + LOOKING + away()));
    }

    @Override
    protected String task() {
        return "Dig! Get to your straw when the keys jingle.";
    }

    @Override
    protected float yardRadius() {
        return 10;
    }

    /** Ticks between the jingle and him looking in: enough to get back to the straw, even in irons. */
    private int heard() {
        return Math.max(50, pace(54));
    }

    private boolean looking(int t) {
        return call >= 0 && t >= call + heard() && t < call + heard() + LOOKING;
    }

    private boolean alarmed(int t) {
        return call >= 0 && t >= call && t < call + heard() + LOOKING;
    }

    @Override
    protected void work(int t, Frame f) {
        digging = false;
        if (t < stage.warn()) return;
        if (t >= nextCall) {
            call = t;
            nextCall = t + heard() + LOOKING + away();
            f.sound("block.chain.place", doorX, 2, doorZ, 4f, 1.6f);
            f.sound("block.note_block.bell", doorX, 2, doorZ, 4f, 1.4f);
            f.notice("Keys! Back to your straw!", 0xFF5030);
        }
        if (looking(t)) {
            for (Actor actor : stage.actors) {
                if (actor.distanceXZ(bunkX, bunkZ) > 1.5f) Irons.catchOut(f, actor);
            }
        }
        for (Actor actor : stage.actors) {
            if (actor.distanceXZ(digX, digZ) <= 1.3f && actor.air < 0.3f) {
                progress++;
                digging = true;
                break;
            }
        }
        // Stones only fall while he is away, so they never pin you off your straw
        if (t >= nextFall && !alarmed(t) && t + lead() + 8 < nextCall) {
            strike(new Hit.Circle(stage.target.pos.x, stage.target.pos.z, 1.1f * size(), 0, 2.4f), t, lead(), 4);
            nextFall = t + pace(70);
        }
    }

    @Override
    protected boolean done() {
        return progress >= needed;
    }

    @Override
    protected void succeed(Frame f) {
        super.succeed(f);
        for (Actor actor : stage.actors) {
            stage.release(actor);
            stage.release(actor);
        }
        f.particle("CAMPFIRE_COSY_SMOKE", digX, 0.5f, digZ, 30, 0.6f);
    }

    @Override
    protected void scene(int t, Frame f) {
        float rise = smooth(t / (stage.warn() * 0.8f));
        float sink = -5 * (1 - rise);
        float depth = Math.min(1, progress / needed);
        f.bone(bunk).at(bunkX, -0.6f * (1 - rise), bunkZ);
        f.bone(hole).at(digX, 0, digZ);
        f.bone(flag).at(digX + 1.3f, 0.3f, digZ).rotZ(0.5).scale(rise);
        f.bone(spoil).at(digX - 1.5f, 0, digZ + 0.4f).scale(0.2f + depth, Math.max(0.05f, depth), 0.2f + depth);
        f.bone(door).at(doorX, sink, doorZ).rotY(doorYaw);
        boolean alarm = alarmed(t) && !succeeded();
        float step = alarm ? smooth((t - call) / (float) heard()) : 0;
        float out = 0.9f - 1.9f * step;
        f.bone(warder).at(doorX - sin(doorYaw) * out, sink, doorZ - cos(doorYaw) * out).rotY(doorYaw);
        if (alarm) {
            float lx = doorX + sin(doorYaw) * 1.4f, lz = doorZ + cos(doorYaw) * 1.4f;
            f.bone(lantern).at(lx, 1.6f + step * 1.8f, lz).rotY(t * 0.1);
            if (t % 10 == 0 && !looking(t)) f.sound("block.chain.step", doorX, 1, doorZ, 4f, 1.2f);
        } else {
            f.bone(lantern).hide();
        }
        if (call >= 0 && t == call + heard() && !succeeded()) f.sound("entity.zombie.attack_iron_door", doorX, 2, doorZ, 3f, 0.7f);
        if (looking(t) && !succeeded() && t % 3 == 0) {
            for (int i = 0; i < 50; i++) {
                double a = i * 2.39996;
                float r = 1.5f + 8 * (i + 0.5f) / 50;
                float x = sin(a) * r, z = cos(a) * r;
                if (Math.hypot(x - bunkX, z - bunkZ) > 1.7f) f.dust(0xFF3020, x, 0.2f, z, 2, 0.2f, 1.2f);
            }
        }
        if (digging && !succeeded()) {
            f.prop("spoon", "item:wooden_shovel", digX, 0.6f + 0.3f * Math.abs(sin(t * 0.5)), digZ, t * 0.2f, 1.2f);
            if (t % 5 == 0) {
                f.sound("block.gravel.break", digX, 0, digZ, 2f, 1.2f);
                f.particle("CAMPFIRE_COSY_SMOKE", digX, 0.2f, digZ, 2, 0.5f);
            }
        }
        if (t % 6 == 0 && !succeeded() && t >= stage.warn()) {
            int lit = Math.round(depth * 16);
            for (int i = 0; i < 16; i++) {
                double a = Math.PI * 2 * i / 16;
                f.dust(i < lit ? 0x60FF60 : 0x606060, digX + sin(a) * 1.35f, 0.2f, digZ + cos(a) * 1.35f, 1, 0, 1.2f);
            }
        }
    }

    @Override
    protected Coach job(int t, Actor me) {
        if (t < stage.warn()) return Coach.NONE;
        if (alarmed(t)) return Coach.run(bunkX, bunkZ, "Back to your straw");
        return Coach.run(digX, digZ, "Dig");
    }
}
