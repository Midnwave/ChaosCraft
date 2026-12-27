package com.blockforge.chaoscraft.modes.chain.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;

/**
 * A cage drops over you and is carried round a great post. Its bars are red hot, so walk with it and stay
 * inside, hopping the flail that sweeps its floor. After a full turn it swings back the other way.
 */
public class OrbitCage extends DodgeScript {
    private static final float HEIGHT = 3.2f;
    private static final int REST = 16;

    private Bone cage, hub, boom, flail;
    private float radius, orbit, pace, reach, hx, hz;
    private int turn, spin, reverseAt, end;
    private double offset;

    @Override
    protected void build() {
        float size = stage.size();
        radius = stage.option("cage-radius") * size;
        orbit = 4.4f * size;
        pace = stage.option("orbit-speed") * stage.speed();
        turn = stage.random.nextBoolean() ? 1 : -1;
        spin = stage.random.nextBoolean() ? 1 : -1;
        offset = stage.random.nextDouble() * Math.PI * 2;
        reverseAt = stage.warn() + (int) Math.ceil(Math.PI * 2 * orbit / pace) + 8;
        end = reverseAt + REST + (int) Math.ceil(Math.PI * 2 * orbit * stage.option("return-laps") / pace);
        reach = radius - 0.35f;

        cage = bone();
        IronWorks.cage(cage, radius, HEIGHT, 24);
        IronWorks.box(cage, "gold_block", 0, HEIGHT + radius * 0.45f + 0.5f, 0, 0.9f, 0.8f, 0.45f);
        IronWorks.ring(cage, "iron_block", 0.4f, 8, 0.16f, 0.6f, HEIGHT + radius * 0.45f + 1.1f);

        hub = bone();
        IronWorks.box(hub, "polished_blackstone_bricks", 0, 3.4f, 0, 0.9f, 6.8f, 0.9f);
        IronWorks.box(hub, "netherite_block", 0, 0.3f, 0, 1.6f, 0.6f, 1.6f);
        IronWorks.box(hub, "chiseled_polished_blackstone", 0, 6.9f, 0, 1.4f, 0.4f, 1.4f);
        IronWorks.lantern(hub, "shroomlight", 0xFF9933, 8f, 0.8f);

        boom = bone();
        IronWorks.box(boom, "polished_deepslate", 0, 0, 0.5f, 0.45f, 0.45f, 1f);
        IronWorks.box(boom, "iron_block", 0, 0.3f, 0.5f, 0.2f, 0.16f, 1f);

        flail = bone();
        IronWorks.box(flail, "iron_chain[axis=z]", 0, 0, reach / 2, 0.5f, 0.5f, reach);
        IronWorks.spikedBall(flail, 0, 0, reach - 0.3f, 0.42f);
        rail(fence(0));
    }

    /** Distance the cage has travelled round the post. */
    private float travelled(int t) {
        int warn = stage.warn();
        if (t <= warn) return 0;
        if (t < reverseAt) return pace * (t - warn);
        return pace * (reverseAt - warn) - pace * Math.max(0, t - reverseAt - REST);
    }

    private float centreX(int t) {
        return hx + orbit * sin(Math.PI + turn * travelled(t) / orbit);
    }

    private float centreZ(int t) {
        return hz + orbit * cos(Math.PI + turn * travelled(t) / orbit);
    }

    private int flailFrom() {
        return stage.warn() + 24;
    }

    private double flailAngle(int t) {
        return offset + Math.PI + spin * stage.option("flail-speed") * stage.speed() * Math.max(0, t - flailFrom());
    }

    @Override
    public Fence fence(int t) {
        return Fence.circle(hx, hz, orbit + radius - 0.25f);
    }

    @Override
    public int duration() {
        return end + 14;
    }

    @Override
    protected void frame(int t, Frame f) {
        int warn = stage.warn();
        if (t == 0) {
            hx = stage.target.pos.x;
            hz = stage.target.pos.z + orbit;
        }
        float x = centreX(t);
        float z = centreZ(t);
        float drop = clamp01(t / (warn * 0.6f));
        float lift = 11 * (1 - drop * drop) + 14 * smooth((t - end) / 14f);
        boolean live = t >= warn && t < end;

        f.bone(cage).at(x, lift, z);
        f.bone(hub).at(hx, -9 * (1 - smooth(t / 14f)), hz);
        float angle = (float) Math.atan2(x - hx, z - hz);
        f.bone(boom).at(hx, 6.4f, hz).rotY(angle).scale(1, 1, orbit).visible = t > 12 && t < end;

        double a = flailAngle(t);
        float lower = smooth((t - warn - 6) / 16f);
        f.bone(flail).at(x, lerp(HEIGHT, 0.3f, lower) + lift, z).rotY(a);

        if (live) {
            f.hit(new Hit.Ring(x, z, radius, 0.25f, 0, HEIGHT));
            if (t >= flailFrom()) {
                f.hit(new Hit.Lane(x, z, x + sin(a) * reach, z + cos(a) * reach, 0.3f, 0, 0.55f));
                if (t % 3 == 0) f.particle("CRIT", x + sin(a) * reach, 0.2f, z + cos(a) * reach, 4, 0.2f);
            }
            if (t % 4 == 0) {
                double r = stage.random.nextDouble() * Math.PI * 2;
                f.particle("SMALL_FLAME", x + sin(r) * radius, 0.4f, z + cos(r) * radius, 4, 0.2f);
            }
            if (t % 14 == 0) f.sound("block.chain.step", x, 2, z, 2.5f, 0.6f);
        }
        if (t == 0) f.sound("block.chain.place", x, 6, z, 3f, 0.5f);
        if (t == (int) (warn * 0.6f)) {
            f.sound("block.anvil.land", x, 1, z, 3f, 0.6f);
            f.notice("Walk with the cage, hop the flail", 0xFFA030);
        }
        if (t == flailFrom()) f.sound("item.trident.riptide_1", x, 1, z, 2f, 0.6f);
        if (t == reverseAt - 20) {
            f.sound("block.bell.use", hx, 6, hz, 3f, 0.7f);
            f.notice("The cage is about to swing back!", 0xFF4040);
        }
        if (t == reverseAt + REST) f.sound("block.iron_door.close", x, 2, z, 3f, 0.5f);
        if (t == end) f.sound("block.iron_door.open", x, 2, z, 3f, 0.6f);
    }

    @Override
    public int immunityTicks() {
        return 16;
    }

    /** Whether the flail would be where the coach stands on that tick. */
    private boolean swept(int t) {
        if (t < flailFrom() || t >= end) return false;
        float x = centreX(t);
        float z = centreZ(t);
        float stand = radius * 0.66f;
        double a = flailAngle(t);
        return fromLine(x + sin(offset) * stand, z + cos(offset) * stand, x, z, x + sin(a) * reach, z + cos(a) * reach)
                <= 0.47f;
    }

    @Override
    public Coach coach(int t, Actor me) {
        float stand = radius * 0.66f;
        Coach go = Coach.run(centreX(t) + sin(offset) * stand, centreZ(t) + cos(offset) * stand,
                "Stay inside the cage and walk with it");
        return me.air <= 0.001f && swept(t + 1) ? go.andJump() : go;
    }
}
