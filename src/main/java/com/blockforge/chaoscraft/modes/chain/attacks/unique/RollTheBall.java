package com.blockforge.chaoscraft.modes.chain.attacks.unique;

import com.blockforge.chaoscraft.api.rig.*;

/**
 * Jam the great winding gear before it reels in every chain in the yard: shoulder the iron balls into its
 * pit. Walk into one to shove it. A prisoner already in irons throws more weight behind it.
 */
public class RollTheBall extends CellTask {
    private Bone ball, pit, gear, smallGear;
    private Bone[] jammed;
    private float gx, gz, x, z, rollX, rollZ, facing;
    private int balls, sunk, nextFall, sunkAt = -100;

    @Override
    protected void make() {
        balls = Math.round(stage.option("balls"));
        double a = stage.random.nextDouble() * Math.PI * 2;
        gx = sin(a) * 6;
        gz = cos(a) * 6;
        spawn();
        nextFall = stage.warn() + pace(70);

        ball = bone();
        Irons.ball(ball, 0.85f * size());
        pit = bone();
        Irons.box(pit, "black_concrete", 0, 0.03f, 0, 2.2f, 0.05f, 2.2f);
        Irons.ring(pit, "yellow_concrete", 1.5f, 16, 0.3f, 0.14f, 0.07f);
        gear = bone();
        Irons.ring(gear, "iron_block", 1.6f, 18, 0.5f, 0.5f, 0);
        for (int i = 0; i < 12; i++) {
            double b = Math.PI * 2 * i / 12;
            Irons.box(gear, "iron_block", sin(b) * 2.05f, 0, cos(b) * 2.05f, 0.42f, 0.45f, 0.5f).rotY(b);
        }
        for (int i = 0; i < 3; i++) Irons.box(gear, "netherite_block", 0, 0, 0, 0.25f, 0.3f, 3.0f).rotY(Math.PI / 3 * i);
        smallGear = bone();
        Irons.ring(smallGear, "raw_iron_block", 0.8f, 12, 0.3f, 0.4f, 0);
        for (int i = 0; i < 8; i++) {
            double b = Math.PI * 2 * i / 8;
            Irons.box(smallGear, "raw_iron_block", sin(b) * 1.1f, 0, cos(b) * 1.1f, 0.3f, 0.35f, 0.3f).rotY(b);
        }
        jammed = new Bone[balls];
        for (int i = 0; i < balls; i++) {
            jammed[i] = bone();
            Irons.ball(jammed[i], 0.6f);
        }
    }

    /** A fresh ball well away from the pit and from whoever is standing about. */
    private void spawn() {
        for (int tries = 0; tries < 80; tries++) {
            double a = stage.random.nextDouble() * Math.PI * 2;
            x = sin(a) * 5;
            z = cos(a) * 5;
            if (Math.hypot(x - gx, z - gz) >= 6 && (tries > 40 || stage.target.distanceXZ(x, z) >= 3)) break;
        }
    }

    @Override
    protected int window() {
        return real(130 + balls * 160);
    }

    @Override
    protected String task() {
        return "Shoulder the balls into the gear pit!";
    }

    @Override
    protected float yardRadius() {
        return 10.5f;
    }

    private float contact(Actor actor) {
        return 1.35f + 0.15f * Math.min(2, stage.stacks(actor));
    }

    @Override
    protected void work(int t, Frame f) {
        if (t < stage.warn() || sunk >= balls) return;
        for (Actor actor : stage.actors) {
            float dx = x - actor.pos.x, dz = z - actor.pos.z;
            float far = (float) Math.hypot(dx, dz);
            float reach = contact(actor);
            if (far >= reach || far < 0.05f || actor.air > 1.2f) continue;
            float shove = reach - far;
            float nx = x + dx / far * shove, nz = z + dz / far * shove;
            float out = (float) Math.hypot(nx, nz);
            if (out > 8.8f) {
                nx *= 8.8f / out;
                nz *= 8.8f / out;
            }
            float moved = (float) Math.hypot(nx - x, nz - z);
            if (moved > 0.02f) {
                facing = (float) Math.atan2(nx - x, nz - z);
                rollX += moved / (0.85f * size());
                if (t % 5 == 0) f.sound("block.stone.hit", x, 0.3f, z, 2f, 0.5f);
            }
            x = nx;
            z = nz;
        }
        if (Math.hypot(x - gx, z - gz) <= 1.3f) {
            sunk++;
            sunkAt = t;
            f.sound("block.anvil.land", gx, 0, gz, 3f, 0.5f);
            f.sound("block.grindstone.use", gx, 0, gz, 3f, 0.5f);
            f.particle("ELECTRIC_SPARK", gx, 1, gz, 50, 1.2f);
            if (sunk < balls) spawn();
        }
        if (t >= nextFall) {
            strike(new Hit.Circle(stage.target.pos.x, stage.target.pos.z, 1.2f * size(), 0, 2.4f), t, lead(), 4);
            nextFall = t + pace(stage.option("drop-ticks"));
        }
    }

    @Override
    protected boolean done() {
        return sunk >= balls;
    }

    @Override
    protected void scene(int t, Frame f) {
        float rise = smooth(t / (stage.warn() * 0.8f));
        float r = 0.85f * size();
        float drop = t - sunkAt < 8 ? 3 : t < stage.warn() ? 8 * (1 - smooth(t / (float) stage.warn())) : 0;
        if (succeeded()) f.bone(ball).hide();
        else f.bone(ball).at(x, r + drop, z).rotY(facing).rotX(rollX);
        f.bone(pit).at(gx, -0.2f * (1 - rise), gz);
        float bx = gx * 1.5f, bz = gz * 1.5f;
        double face = Math.atan2(-gx, -gz);
        // The gear stands behind the pit and slows as more goes into its teeth
        float turned = t * 0.12f * (1 - sunk / (float) (balls + 0.001f)) + sunk;
        float judder = sunk > 0 && !succeeded() ? 0.05f * sin(t * 1.9) * sunk : 0;
        f.bone(gear).at(bx, 2.3f - 5 * (1 - rise) + judder, bz).rotY(face).rotX(Math.PI / 2).rotY(turned);
        f.bone(smallGear).at(bx + cos(face) * 2.7f, 1.2f - 5 * (1 - rise), bz - sin(face) * 2.7f)
                .rotY(face).rotX(Math.PI / 2).rotY(-turned * 2);
        for (int i = 0; i < balls; i++) {
            if (i >= sunk) f.bone(jammed[i]).hide();
            else f.bone(jammed[i]).at(bx + (i - 1) * 1.1f * cos(face), 1.0f + i * 0.7f, bz - (i - 1) * 1.1f * sin(face));
        }
        if (t % 6 == 0 && !succeeded() && t >= stage.warn()) {
            for (int i = 0; i < 14; i++) {
                double b = Math.PI * 2 * i / 14;
                f.dust(0xFFD24A, gx + sin(b) * 1.3f, 0.25f, gz + cos(b) * 1.3f, 1, 0, 1.1f);
            }
        }
        if (t % 24 == 0 && !succeeded()) f.sound("block.piston.extend", bx, 2, bz, 2f, 0.6f);
    }

    @Override
    protected Coach job(int t, Actor me) {
        if (t < stage.warn() || sunk >= balls) return Coach.NONE;
        float bx = x - gx, bz = z - gz;
        float far = Math.max(0.1f, (float) Math.hypot(bx, bz));
        double behind = Math.atan2(bx / far, bz / far);
        double mine = Math.atan2(me.pos.x - x, me.pos.z - z);
        float off = wrap(mine - behind);
        if (Math.abs(off) < 0.35f && me.distanceXZ(x, z) < 2.6f) {
            return Coach.run(x - sin(behind) * 0.8f, z - cos(behind) * 0.8f, "Shove it in");
        }
        // Work round to the far side of it without touching
        double next = mine - Math.max(-0.7f, Math.min(0.7f, off));
        float ring = Math.abs(off) < 0.3f ? 1.9f : 2.3f;
        return Coach.run(x + sin(next) * ring, z + cos(next) * ring, "Get behind the ball");
    }
}
