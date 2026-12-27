package com.blockforge.chaoscraft.modes.freezingice.attacks.unique;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.freezingice.attacks.display.FrostJob;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static com.blockforge.chaoscraft.modes.freezingice.attacks.display.IceShapes.*;

/**
 * A rime hound hunts whoever is coldest. It lunges flat out and cannot stop on the ice: step aside, and
 * strike it where it skids to a halt, scrabbling to get up.
 */
public class SkiddingHound extends FrostJob {
    private static final float EDGE = 8.5f;

    private int need, hurts, crouch, dazed;
    /** The lunge under way: from A to E, crouching at `set`, leaping at `go`, stopped at `stop`, up again at `up`. */
    private float ax, az, ex, ez;
    private int set = -1, go, stop, up;
    private int struckAt = -100;
    private Actor struck;
    private final Map<UUID, Integer> bitten = new HashMap<>();
    private Bone body, head, tail;
    private final Bone[] legs = new Bone[4];

    @Override
    protected void make() {
        need = Math.round(stage.option("blows"));
        crouch = Math.max(24, Math.round(stage.option("crouch-ticks") / stage.speed()));
        dazed = Math.max(40, Math.round(stage.option("dazed-ticks") / stage.speed()));
        float a = (float) (stage.random.nextDouble() * Math.PI * 2);
        ax = ex = sin(a) * 7.5f;
        az = ez = cos(a) * 7.5f;
        body = bone();
        box(body, "light_gray_concrete", 0, 1.25f, 0, 1.0f, 0.9f, 1.9f);
        box(body, "white_wool", 0, 1.35f, 0.55f, 1.2f, 1.05f, 0.85f);
        for (int i = 0; i < 6; i++) {
            spike(body, (i % 2 - 0.5f) * 0.25f, 1.7f, 0.8f - i * 0.3f, 0.75f - i * 0.07f, 0.24f);
        }
        head = bone();
        box(head, "white_wool", 0, 0, 0, 0.8f, 0.75f, 0.7f);
        box(head, "light_gray_concrete", 0, -0.1f, 0.5f, 0.45f, 0.35f, 0.5f);
        box(head, "black_concrete", 0, 0, 0.77f, 0.2f, 0.16f, 0.1f);
        for (int side = -1; side <= 1; side += 2) {
            box(head, "light_blue_concrete", side * 0.24f, 0.12f, 0.36f, 0.16f, 0.14f, 0.05f).glow(0x66DDFF);
            beam(head, "packed_ice", side * 0.28f, 0.3f, -0.1f, side * 0.42f, 0.8f, -0.25f, 0.2f);
            beam(head, "quartz_block", side * 0.16f, -0.24f, 0.62f, side * 0.14f, -0.5f, 0.68f, 0.09f);
        }
        tail = bone();
        beam(tail, "white_wool", 0, 0, 0, 0, 0.45f, -0.85f, 0.34f);
        spike(tail, 0, 0.4f, -0.85f, 0.55f, 0.2f);
        for (int i = 0; i < 4; i++) {
            Bone leg = legs[i] = bone();
            box(leg, "light_gray_concrete", 0, -0.42f, 0, 0.3f, 0.85f, 0.34f);
            box(leg, "packed_ice", 0, -0.84f, 0.08f, 0.36f, 0.16f, 0.46f);
        }
    }

    @Override
    protected int window() {
        return Math.round((90 + need * (crouch + dazed + 50)) * Math.max(1, stage.speed()));
    }

    @Override
    protected String task() {
        return "Step out of each lunge and strike the hound where it skids to a stop";
    }

    @Override
    protected float yardRadius() {
        return 10;
    }

    /** How far along the lunge the hound is, 0 to 1: fast off the mark and sliding to a halt. */
    private float run(int t) {
        float u = clamp01((t - go) / (float) Math.max(1, stop - go));
        return u * (1.6f - 0.6f * u);
    }

    private float hx(int t) {
        return lerp(ax, ex, run(t));
    }

    private float hz(int t) {
        return lerp(az, ez, run(t));
    }

    @Override
    protected List<Hit> hazards(int t) {
        List<Hit> zones = new ArrayList<>();
        if (set >= 0 && t >= go && t <= stop) zones.add(new Hit.Circle(hx(t), hz(t), 1.25f, 0, 2.4f));
        return zones;
    }

    private void crouchAt(int t, Frame f) {
        set = t;
        ax = ex;
        az = ez;
        Actor prey = ColdKit.coldest(stage);
        float dx = prey.pos.x - ax, dz = prey.pos.z - az;
        float d = Math.max(0.5f, length(dx, dz));
        dx /= d;
        dz /= d;
        // On past them, as far as the ice lets it, and no further than the rim
        float far = d + 4.5f;
        while (far > 0.5f && length(ax + dx * far, az + dz * far) > EDGE) far -= 0.25f;
        ex = ax + dx * far;
        ez = az + dz * far;
        go = t + crouch;
        stop = go + Math.max(8, Math.round(far / (0.6f * stage.speed())));
        up = stop + dazed;
        replan();
        f.sound("entity.wolf.growl", ax, 1, az, 4f, 0.5f);
    }

    @Override
    public void onStrike(String id, Actor by) {
        if (now < stop || now >= up || struckAt >= stop) return;
        struckAt = now;
        hurts++;
        struck = by;
        up = now + 8;
    }

    @Override
    protected void work(int t, Frame f) {
        if (t < stage.warn()) return;
        if (set < 0 || t >= up) crouchAt(t, f);
        if (t > stop && t < up && struckAt < stop) f.target("hound", ex, 1.2f, ez, 1.0f);
        if (struck != null) {
            ColdKit.warm(f, struck, 6);
            f.sound("entity.wolf.hurt", ex, 1, ez, 4f, 0.6f);
            f.sound("block.glass.break", ex, 1, ez, 3f, 0.9f);
            f.particle("ITEM_SNOWBALL", ex, 1.4f, ez, 30, 0.7f);
            struck = null;
        }
        if (t >= go && t <= stop) {
            for (Actor actor : stage.actors) {
                // Once a lunge, however long it stays on them
                if (actor.distanceXZ(hx(t), hz(t)) < 1.5f && !Integer.valueOf(go).equals(bitten.put(actor.id, go))) {
                    ColdKit.freeze(f, actor, 8);
                }
            }
        }
    }

    @Override
    protected boolean done() {
        return hurts >= need;
    }

    @Override
    protected void pose(int t, Frame f) {
        float rise = smooth(t / 18f);
        float x = hx(t), z = hz(t);
        float face = heading(ex - ax, ez - az);
        boolean running = set >= 0 && t >= go && t < stop;
        boolean sprawled = set >= 0 && t >= stop && t < up && struckAt < stop && stop > go;
        if (set < 0) face = heading(-x, -z);
        float low = set >= 0 && t < go ? 0.35f * smooth((t - set) / 10f) : 0;
        if (sprawled) low = 0.55f;
        float down = -2.2f * (1 - rise) - low;
        float roll = sprawled ? 0.3f : 0;
        float shake = set >= 0 && t < go && go - t < 10 ? sin(t * 2.5) * 0.07f : 0;
        float s = sin(face), c = cos(face);
        float lunge = running ? sin((t - go) * 0.7) : 0;
        float size = succeeded() ? 1 - smooth((t - succeededAt()) / 20f) : 1;
        f.bone(body).at(x + shake, down, z).rotY(face).rotZ(roll).rotX(running ? lunge * 0.12f : 0).scale(size);
        f.bone(head).at(x + s * 1.25f + shake, down + 1.75f + (sprawled ? -0.6f : 0), z + c * 1.25f).rotY(face)
                .rotX(sprawled ? 0.6f : set >= 0 && t < go ? 0.25f : 0).scale(size);
        f.bone(tail).at(x - s * 0.95f, down + 1.5f, z - c * 0.95f).rotY(face + 0.3f * sin(t * 0.5)).scale(size);
        for (int i = 0; i < 4; i++) {
            float side = i < 2 ? 0.45f : -0.45f, along = i % 2 == 0 ? 0.65f : -0.65f;
            float swing = running ? lunge * (i % 2 == 0 ? 0.8f : -0.8f) : sprawled ? sin(t * 0.9 + i) * 0.7f : 0;
            f.bone(legs[i]).at(x + c * side + s * along, down + 0.95f, z - s * side + c * along).rotY(face)
                    .rotX(-swing).rotZ(sprawled ? side * 1.6f : 0).scale(size);
        }
        if (succeeded()) return;
        if (set >= 0 && t < go) {
            if (t % 4 == 0) f.warn(new Hit.Lane(ax, az, ex, ez, 2.5f, 0, 2.4f), 0xFF4030);
            if (t % 5 == 0) f.particle("SNOWFLAKE", x - s, 0.3f, z - c, 8, 0.4f);
        }
        if (t == go) f.sound("entity.wolf.ambient", x, 1, z, 4f, 0.5f);
        if (running && t % 2 == 0) {
            frost(f, x - s, 0.3f, z - c, 10, 0.6f);
            f.sound("block.grindstone.use", x, 0.5f, z, 0.8f, 1.8f);
        }
        if (sprawled && t % 5 == 0) {
            for (int k = 0; k < 3; k++) {
                f.particle("END_ROD", ex + sin(t * 0.3 + k * 2.1) * 0.7f, 2.3f, ez + cos(t * 0.3 + k * 2.1) * 0.7f, 1, 0);
            }
        }
    }

    @Override
    protected Coach wish(int t, Actor me) {
        if (set < 0) return Coach.NONE;
        if (t > stop && t < up && struckAt < stop) {
            float dx = me.pos.x - ex, dz = me.pos.z - ez;
            float d = Math.max(0.1f, length(dx, dz));
            Coach coach = Coach.run(ex + dx / d * 1.9f, ez + dz / d * 1.9f, "It is down: hit it!").lookingAt(ex, ez);
            return d <= 3.4f ? coach.striking("hound") : coach;
        }
        // Keep well away from the rim of its run, without going far
        float off = fromLine(me.pos.x, me.pos.z, ax, az, ex, ez);
        if (t >= stop || off > 2.3f) return Coach.go(me.pos.x, me.pos.z, "");
        float dx = ex - ax, dz = ez - az;
        float d = Math.max(0.1f, length(dx, dz));
        float side = (me.pos.x - ax) * -dz + (me.pos.z - az) * dx >= 0 ? 1 : -1;
        float gx = me.pos.x - dz / d * side * (2.8f - off), gz = me.pos.z + dx / d * side * (2.8f - off);
        if (length(gx, gz) > yardRadius() - 0.5f) {
            gx = me.pos.x + dz / d * side * (2.8f + off);
            gz = me.pos.z - dx / d * side * (2.8f + off);
        }
        return Coach.run(gx, gz, "Step off its line");
    }
}
