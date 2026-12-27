package com.blockforge.chaoscraft.modes.chain.attacks.unique;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.UUID;

/**
 * Red hot shackles sit on the anvil and the warder means them for you. Carry each to the straw man being
 * wheeled round the yard and clap it on them instead: one of your own goes with it. They scorch the ground
 * under you while you hold them, so keep moving.
 */
public class PassTheIrons extends CellTask {
    private static final float ROUND = 7;

    private Bone anvil, cart, straw, hot;
    private Bone[] wheel, onStraw;
    private float ax, az, angle, speed;
    private UUID holder;
    private int irons, passed, dir, nextSpit, nextWhip, passedAt = -100;

    @Override
    protected void make() {
        irons = Math.round(stage.option("irons"));
        double a = stage.random.nextDouble() * Math.PI * 2;
        ax = sin(a) * 4.8f;
        az = cos(a) * 4.8f;
        angle = (float) (a + Math.PI);
        dir = stage.random.nextBoolean() ? 1 : -1;
        speed = stage.option("cart-speed") * Math.min(1.5f, stage.speed());
        nextSpit = stage.warn() + pace(30);
        nextWhip = stage.warn() + pace(90);

        anvil = bone();
        Irons.box(anvil, "polished_blackstone", 0, 0.3f, 0, 1.2f, 0.6f, 1.2f);
        Irons.box(anvil, "anvil", 0, 0.95f, 0, 1.0f, 0.7f, 1.0f);
        cart = bone();
        Irons.box(cart, "spruce_planks", 0, 0.55f, 0, 1.4f, 0.2f, 1.8f);
        for (int side = -1; side <= 1; side += 2) Irons.box(cart, "dark_oak_planks", side * 0.65f, 0.85f, 0, 0.1f, 0.4f, 1.8f);
        wheel = new Bone[4];
        for (int i = 0; i < 4; i++) {
            wheel[i] = bone();
            Irons.box(wheel[i], "dark_oak_planks", 0, 0, 0, 0.14f, 0.66f, 0.66f);
            Irons.box(wheel[i], "dark_oak_planks", 0, 0, 0, 0.12f, 0.66f, 0.66f).rotX(Math.PI / 4);
        }
        straw = bone();
        Irons.box(straw, "stripped_spruce_log", 0, 1.3f, -0.2f, 0.18f, 1.6f, 0.18f);
        Irons.box(straw, "stripped_spruce_log[axis=x]", 0, 1.8f, -0.2f, 1.5f, 0.16f, 0.16f);
        Irons.box(straw, "hay_block", 0, 1.45f, 0, 0.7f, 0.8f, 0.4f);
        Irons.box(straw, "brown_wool", 0, 2.2f, 0, 0.56f, 0.56f, 0.5f);
        Irons.box(straw, "black_concrete", -0.13f, 2.26f, 0.26f, 0.1f, 0.1f, 0.03f);
        Irons.box(straw, "black_concrete", 0.13f, 2.26f, 0.26f, 0.1f, 0.1f, 0.03f);
        onStraw = new Bone[irons];
        for (int i = 0; i < irons; i++) {
            onStraw[i] = bone();
            Irons.manacle(onStraw[i], "iron_block", 0.34f);
        }
        hot = bone();
        Irons.manacle(hot, "magma_block", 0.45f);
    }

    @Override
    protected int window() {
        return real(110 + irons * 130);
    }

    @Override
    protected String task() {
        return "Carry the hot irons to the straw man!";
    }

    @Override
    protected float yardRadius() {
        return 10.5f;
    }

    private float[] cartAt(float a) {
        return new float[]{sin(a) * ROUND, cos(a) * ROUND};
    }

    private Actor holding() {
        for (Actor actor : stage.actors) if (actor.id.equals(holder)) return actor;
        return null;
    }

    @Override
    protected void work(int t, Frame f) {
        if (t < stage.warn()) return;
        angle += dir * speed / ROUND;
        Actor carrier = holding();
        if (carrier == null) {
            holder = null;
            for (Actor actor : stage.actors) {
                if (actor.distanceXZ(ax, az) <= 1.4f && actor.air < 1.3f && t - passedAt > 6) {
                    holder = actor.id;
                    f.sound("item.armor.equip_chain", ax, 1, az, 3f, 0.6f);
                    f.sound("block.lever.click", ax, 1, az, 3f, 0.6f);
                    break;
                }
            }
        } else {
            float[] c = cartAt(angle);
            if (carrier.distanceXZ(c[0], c[1]) <= 1.9f) {
                passed++;
                passedAt = t;
                holder = null;
                stage.release(carrier);
                f.sound("block.iron_trapdoor.close", c[0], 1, c[1], 3f, 0.6f);
                f.sound("block.lava.extinguish", c[0], 1, c[1], 2f, 1.1f);
                f.particle("LARGE_SMOKE", c[0], 1.8f, c[1], 20, 0.4f);
            }
        }
        if (holder != null && t >= nextSpit) {
            strike(new Hit.Circle(carrier == null ? stage.target.pos.x : carrier.pos.x,
                    carrier == null ? stage.target.pos.z : carrier.pos.z, 1.2f * size(), 0, 2.4f), t, lead(), 4);
            nextSpit = t + pace(stage.option("scorch-ticks"));
        }
        if (t >= nextWhip) {
            double a = stage.random.nextDouble() * Math.PI * 2;
            float x = stage.target.pos.x, z = stage.target.pos.z;
            strike(new Hit.Lane(x - sin(a) * 9, z - cos(a) * 9, x + sin(a) * 9, z + cos(a) * 9, 1.1f * size(), 0, 2.4f),
                    t, lead(), 3);
            nextWhip = t + pace(95);
        }
    }

    @Override
    protected boolean done() {
        return passed >= irons;
    }

    @Override
    protected void scene(int t, Frame f) {
        float rise = smooth(t / (stage.warn() * 0.8f));
        float sink = -4 * (1 - rise);
        float[] c = cartAt(angle);
        float yaw = (float) (angle + dir * Math.PI / 2);
        f.bone(anvil).at(ax, sink, az);
        f.bone(cart).at(c[0], sink, c[1]).rotY(yaw);
        for (int i = 0; i < 4; i++) {
            float side = i % 2 == 0 ? -0.82f : 0.82f, along = i < 2 ? -0.6f : 0.6f;
            f.bone(wheel[i]).at(c[0] + cos(yaw) * side + sin(yaw) * along, 0.34f + sink,
                    c[1] - sin(yaw) * side + cos(yaw) * along).rotY(yaw).rotX(t * speed * 3);
        }
        double faceIn = Math.atan2(-c[0], -c[1]);
        float jolt = Math.max(0, 1 - (t - passedAt) / 10f);
        f.bone(straw).at(c[0], sink + 0.3f, c[1]).rotY(faceIn).rotZ(jolt * 0.4f * sin(t * 1.6));
        for (int i = 0; i < irons; i++) {
            if (i >= passed) f.bone(onStraw[i]).hide();
            else f.bone(onStraw[i]).at(c[0], 1.45f + i * 0.32f + sink, c[1]).rotY(faceIn + i);
        }
        Actor carrier = holding();
        if (succeeded()) f.bone(hot).hide();
        else if (carrier != null) {
            f.bone(hot).at(carrier.pos.x, carrier.pos.y + 2.5f, carrier.pos.z).rotY(t * 0.2);
            if (t % 3 == 0) f.particle("FLAME", carrier.pos.x, carrier.pos.y + 2.4f, carrier.pos.z, 3, 0.25f);
        } else {
            f.bone(hot).at(ax, 1.55f + 0.12f * sin(t * 0.2) + sink, az).rotY(t * 0.08);
            if (t % 4 == 0 && t >= stage.warn()) f.particle("LAVA", ax, 1.5f, az, 2, 0.3f);
        }
        if (t % 16 == 0 && t >= stage.warn() && !succeeded()) f.sound("block.wood.break", c[0], 0.5f, c[1], 1.5f, 0.6f);
    }

    @Override
    protected Coach job(int t, Actor me) {
        if (t < stage.warn()) return Coach.NONE;
        if (holder == null) return Coach.run(ax, az, "Take the hot irons");
        if (!holder.equals(me.id)) return Coach.NONE;
        float[] c = cartAt(angle + dir * speed / ROUND * 10);
        return Coach.run(c[0], c[1], "Clap them on the straw man");
    }
}
