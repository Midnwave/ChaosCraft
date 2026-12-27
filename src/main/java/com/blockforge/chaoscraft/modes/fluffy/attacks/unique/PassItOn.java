package com.blockforge.chaoscraft.modes.fluffy.attacks.unique;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.fluffy.attacks.dodge.FluffyShapes;
import com.blockforge.chaoscraft.modes.fluffy.attacks.kit.FluffyJob;
import org.joml.Vector3f;

/**
 * A hiccup bubble is stuck to you and it is swelling. Catch up with the teddy and give it to him, before
 * it bursts, while giant hatpins slide in from all sides to pop it early.
 */
final class PassItOn extends FluffyJob {
    private static final float WALK = 7;

    private Bone teddy, bubble, pin;
    private int passes, given, every, next, holder, pins, turnedAt, pinAt = -100;
    private float turn, way, pace, bx, bz, pinX, pinZ, pinYaw;

    @Override
    protected void make() {
        size = stage.size();
        passes = Math.round(stage.option("passes"));
        every = Math.max(30, beat(stage.option("pin-every")));
        next = stage.warn() + 4;
        turn = stage.random.nextFloat() * 6.28f;
        way = stage.random.nextBoolean() ? 1 : -1;
        pace = Math.min(0.022f, 0.014f * stage.speed());
        turnedAt = stage.warn();

        teddy = bone();
        Hics.plush(teddy, 1.15f, "brown_wool", "white_terracotta");
        Hics.ears(teddy, 1.15f, "brown_wool", 0.55f, 0.55f);
        bubble = bone();
        FluffyShapes.ball(bubble, "pink_stained_glass", 0, 0, 0, 0.6f);
        FluffyShapes.ball(bubble, "magenta_concrete", 0, 0, 0, 0.25f);
        pin = bone();
        FluffyShapes.add(pin, "iron_block", 0, 0, -1.4f, 0.24f, 0.24f, 3.8f);
        FluffyShapes.ball(pin, "lime_concrete", 0, 0, -3.7f, 0.6f);
    }

    @Override
    protected float yardRadius() {
        return 11;
    }

    @Override
    protected int window() {
        return Math.round((passes * 170 + 90) * stage.speed());
    }

    @Override
    protected String task() {
        return "Pass your hiccup to the teddy before it bursts";
    }

    private float[] teddyAt(int t) {
        float a = turn + way * pace * (t - turnedAt);
        return new float[]{sin(a) * WALK, cos(a) * WALK, a + way * (float) Math.PI / 2};
    }

    @Override
    protected void work(int t, Frame f) {
        if (t < stage.warn()) return;
        if (holder < 0) {
            for (int a = 0; a < stage.actors.size(); a++) {
                Actor actor = stage.actors.get(a);
                if (holder < 0 && actor.distanceXZ(bx, bz) <= 1.3f) {
                    holder = a;
                    f.sound("block.slime_block.place", bx, 1, bz, 2f, 1.6f);
                }
            }
            return;
        }
        if (holder >= stage.actors.size()) holder = 0;
        Actor actor = stage.actors.get(holder);
        float[] at = teddyAt(t);
        if (actor.distanceXZ(at[0], at[1]) > 2.2f) return;
        given++;
        stage.release(actor);
        Hics.hic(f, at[0], 3, at[1]);
        f.sound("entity.puffer_fish.blow_up", at[0], 2, at[1], 3f, 1.4f);
        f.particle("HEART", at[0], 3.5f, at[1], 8, 0.8f);
        f.notice(given + " / " + passes + " passed on", 0x7CFF6B);
        // He hiccups, spins round the other way and drops the next one behind him
        turn += way * pace * (t - turnedAt);
        turnedAt = t;
        way = -way;
        bx = -sin(turn) * 6;
        bz = -cos(turn) * 6;
        holder = -1;
    }

    @Override
    protected boolean done() {
        return given >= passes;
    }

    @Override
    protected void pose(int t, Frame f) {
        float rise = smooth(t / 16f);
        if (!succeeded() && t >= next && t < deadline() - 30) {
            next = t + every;
            pins++;
            float[] spot = aim(stage.actors.get(Math.max(0, holder) % stage.actors.size()), 0.4f);
            pinX = spot[0];
            pinZ = spot[1];
            pinYaw = stage.random.nextFloat() * 6.28f;
            pinAt = t + Math.max(18, beat(26));
            float x = pinX, z = pinZ, ux = sin(pinYaw), uz = cos(pinYaw);
            dangers.add(pinAt, pinAt + 4, new Hit.Lane(x - ux * 12, z - uz * 12, x + ux * 12, z + uz * 12,
                    1.2f * size, 0, 3));
            f.sound("item.trident.return", x - ux * 8, 1, z - uz * 8, 2f, 1.4f);
        }
        float[] at = teddyAt(Math.max(stage.warn(), t));
        float step = Math.abs(sin(t * 0.3)) * 0.25f;
        f.bone(teddy).at(at[0], step - 4 * (1 - rise), at[1]).rotY(at[2]);
        Frame.State orb = f.bone(bubble);
        if (succeeded()) orb.hide();
        else {
            float swell = size * (0.8f + 0.9f * urgency()) * (1 + sin(t * 0.4) * 0.06f);
            if (holder >= 0 && holder < stage.actors.size()) {
                Actor actor = stage.actors.get(holder);
                orb.at(actor.pos.x, actor.pos.y + 2.7f, actor.pos.z).scale(swell * 0.7f);
                if (t % 6 == 0) f.dust(0xFF9AD5, at[0], 3.8f, at[1], 6, 0.5f, 1.4f);
            } else {
                orb.at(bx, 1.2f + sin(t * 0.12) * 0.2f, bz).scale(swell);
            }
        }
        int left = pinAt - t;
        Frame.State needle = f.bone(pin);
        if (left < -8 || left > beat(30) || succeeded()) needle.hide();
        else {
            // Waits at the edge, then runs the whole line in an instant
            float along = left > 3 ? -11 - sin(t * 0.8) * 0.2f : -11 + (3 - left) * 3.6f;
            needle.at(pinX + sin(pinYaw) * along, 1.1f, pinZ + cos(pinYaw) * along).rotY(pinYaw).scale(size);
            if (left == 3) f.sound("item.trident.throw", pinX, 1, pinZ, 3f, 1.5f);
            if (left == 0) {
                for (int i = -5; i <= 5; i++) {
                    Vector3f p = new Vector3f(pinX + sin(pinYaw) * i * 2, 1, pinZ + cos(pinYaw) * i * 2);
                    f.particle("CRIT", p.x, p.y, p.z, 4, 0.3f);
                }
            }
        }
    }

    @Override
    protected Coach job(int t, Actor me) {
        if (holder < 0) return Coach.run(bx, bz, "Grab the next one");
        if (stage.actors.indexOf(me) != holder) return Coach.NONE;
        float[] at = teddyAt(t + 14);
        return Coach.run(at[0], at[1], "Give it to the teddy");
    }
}
