package com.blockforge.chaoscraft.modes.tutorial.attacks.scenery;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.tutorial.attacks.display.Toy;
import com.blockforge.chaoscraft.modes.tutorial.attacks.display.ToyJob;

import java.util.ArrayList;
import java.util.List;

/**
 * The bees have found the picnic. They chase whoever is nearest: lead the swarm through the smoke pots
 * one by one until it is calm enough to go home.
 */
class PicnicBees extends ToyJob {
    private static final float YARD = 13f;
    private static final float SWARM = 1.15f;

    private Bone picnic, hive, pot;
    private Bone[] spent;
    private int pots, calmed, calmedAt = -100, stamped = -1;
    private float speed, sx, sz, vx, vz;
    private final float[] spot = new float[2];
    private final List<float[]> used = new ArrayList<>();

    @Override
    protected void make() {
        pots = Math.round(stage.option("pots"));
        speed = Math.min(0.19f, stage.option("bee-speed") * stage.speed());
        double a = stage.random.nextDouble() * Math.PI * 2;
        sx = sin(a) * 10;
        sz = cos(a) * 10;
        place();

        picnic = bone();
        picnic.add(Toy.box("red_wool", 0, 0.03f, 0, 3.6f, 0.04f, 3.6f));
        for (int i = -1; i <= 1; i++) {
            picnic.add(Toy.box("white_wool", i * 1.2f, 0.05f, 0, 0.5f, 0.04f, 3.6f));
            picnic.add(Toy.box("white_wool", 0, 0.051f, i * 1.2f, 3.6f, 0.04f, 0.5f));
        }
        picnic.add(Toy.box("barrel[facing=up]", 0.9f, 0.45f, 0.6f, 0.8f, 0.8f, 0.6f));
        picnic.add(Toy.box("cake", -0.7f, 0.35f, -0.4f, 0.8f, 0.6f, 0.8f));
        picnic.add(Toy.box("melon", -0.9f, 0.3f, 0.9f, 0.55f, 0.55f, 0.55f));
        hive = bone();
        hive.add(Toy.box("stripped_oak_log", 0, 2.0f, 0, 0.8f, 4.0f, 0.8f));
        hive.add(Toy.box("oak_leaves", 0, 4.6f, 0, 3.4f, 1.8f, 3.4f));
        hive.add(Toy.box("oak_leaves", 0.6f, 5.8f, -0.3f, 2.0f, 1.0f, 2.0f));
        hive.add(Toy.box("bee_nest[facing=north,honey_level=5]", 0, 2.6f, -0.9f, 1.1f, 1.1f, 1.1f));
        pot = smoker();
        spent = new Bone[pots];
        for (int i = 0; i < pots; i++) spent[i] = smoker();
    }

    private Bone smoker() {
        Bone b = bone();
        Toy.round(b, "terracotta", 0, 0, 0, 0.55f, 0.55f);
        b.add(Toy.box("campfire[lit=false]", 0, 0.7f, 0, 0.8f, 0.5f, 0.8f));
        Toy.ring(b, "yellow_concrete", 0, 0.06f, 0, 1.25f, 14, 0.14f, 0.05f);
        return b;
    }

    /** The next pot goes well off the straight line between the bees and their picnic guest. */
    private void place() {
        Actor p = stage.target;
        double toPlayer = Math.atan2(p.pos.x - sx, p.pos.z - sz);
        for (int attempt = 0; attempt < 40; attempt++) {
            double a = stage.random.nextDouble() * Math.PI * 2;
            float x = sin(a) * 6.2f;
            float z = cos(a) * 6.2f;
            double off = Math.abs(Math.IEEEremainder(Math.atan2(x - sx, z - sz) - toPlayer, Math.PI * 2));
            if (off < 1.05 || Math.hypot(x - sx, z - sz) < 4 || p.distanceXZ(x, z) < 4) continue;
            spot[0] = x;
            spot[1] = z;
            return;
        }
        spot[0] = sin(toPlayer + 2) * 6.2f;
        spot[1] = cos(toPlayer + 2) * 6.2f;
    }

    @Override
    protected float yardRadius() {
        return YARD;
    }

    @Override
    protected int window() {
        return pots * 190 + 100;
    }

    @Override
    protected String task() {
        return "Lead the bees through the smoke";
    }

    @Override
    protected void work(int t, Frame f) {
        if (t < stage.warn() + 10) return;
        Actor nearest = stage.target;
        for (Actor actor : stage.actors) {
            if (actor.distanceXZ(sx, sz) < nearest.distanceXZ(sx, sz)) nearest = actor;
        }
        float dx = nearest.pos.x - sx;
        float dz = nearest.pos.z - sz;
        float away = (float) Math.max(0.01, Math.hypot(dx, dz));
        float step = Math.min(speed * (1 - 0.08f * calmed), away);
        vx = dx / away * step;
        vz = dz / away * step;
        sx += vx;
        sz += vz;
        stamped = t;
        if (Math.hypot(sx - spot[0], sz - spot[1]) < 1.25f && t > calmedAt + 16) {
            used.add(new float[]{spot[0], spot[1]});
            calmed++;
            calmedAt = t;
            if (calmed < pots) place();
        }
    }

    @Override
    protected List<Hit> hazards(int t) {
        if (t < stage.warn() + 16) return List.of();
        // Where the swarm will be if it carries on the way it is heading
        int ahead = Math.max(0, Math.min(8, t - stamped));
        return List.of(new Hit.Circle(sx + vx * ahead, sz + vz * ahead, SWARM, 0, 2.4f));
    }

    @Override
    protected boolean done() {
        return calmed >= pots;
    }

    @Override
    protected void show(int t, Frame f) {
        float down = sunk(t);
        f.bone(picnic).at(0, -down * 0.1f, 0);
        f.bone(hive).at(0, -down, 12.2f);
        for (int i = 0; i < pots; i++) {
            if (i < used.size()) f.bone(spent[i]).at(used.get(i)[0], -down, used.get(i)[1]);
            else f.bone(spent[i]).hide();
        }
        if (calmed < pots) f.bone(pot).at(spot[0], -down, spot[1]);
        else f.bone(pot).hide();
        if (!succeeded() && calmed < pots && t % 3 == 0) {
            f.particle("CAMPFIRE_COSY_SMOKE", spot[0], 1.2f, spot[1], 1, 0.3f);
            f.particle("END_ROD", spot[0], 2.2f, spot[1], 1, 0.2f);
        }
        int bees = 7;
        float home = succeeded() ? smooth((t - succeededAt()) / 26f) : 0;
        float wide = succeeded() ? 0.5f : 0.95f - 0.1f * calmed / pots;
        for (int i = 0; i < bees; i++) {
            double a = t * (0.21 + (i % 3) * 0.05) + i * 0.9;
            float r = wide * (0.35f + (i % 3) * 0.3f);
            float x = lerp(sx + sin(a) * r, 0, home);
            float z = lerp(sz + cos(a) * r, 11, home);
            float y = lerp(1.1f + sin(t * 0.3 + i) * 0.45f, 2.6f, home) + down;
            float yaw = (float) Math.toDegrees(-Math.atan2(vx + sin(a) * 0.05, vz + cos(a) * 0.05));
            f.prop("bee" + i, "mob:bee", x, y, z, yaw, 1.3f);
        }
        if (!succeeded() && t < deadline()) {
            if (t % 3 == 0) f.dust(0xFFD820, sx, 1.2f, sz, 5, 0.6f, 1.2f);
            if (t % 18 == 0) f.sound("entity.bee.loop_aggressive", sx, 1.5f, sz, 2.4f, 1.1f);
            if (t >= stage.warn() && t % 6 == 0) f.warn(new Hit.Circle(sx, sz, SWARM, 0, 2.4f), 0xFFB020);
        }
        if (t == calmedAt) {
            float[] at = used.get(used.size() - 1);
            f.sound("block.fire.extinguish", at[0], 1, at[1], 3f, 1.3f);
            f.sound("block.beehive.exit", at[0], 1, at[1], 3f, 0.7f);
            f.particle("CAMPFIRE_SIGNAL_SMOKE", at[0], 1, at[1], 25, 0.9f);
            f.particle("CLOUD", at[0], 1.2f, at[1], 30, 1.2f);
            if (!succeeded()) f.notice("Calmer! Another pot has been lit", 0x80FF80);
        }
        for (float[] at : used) {
            if (t % 8 == 0) f.particle("SMOKE", at[0], 1.1f, at[1], 2, 0.2f);
        }
        if (succeeded() && t == succeededAt() + 4) Toy.confetti(f, 0, 3, 0, 20);
    }

    @Override
    protected Coach goal(int t, Actor me) {
        if (calmed >= pots) return Coach.NONE;
        float dx = spot[0] - sx;
        float dz = spot[1] - sz;
        float away = (float) Math.max(0.1, Math.hypot(dx, dz));
        float x = spot[0] + dx / away * 3;
        float z = spot[1] + dz / away * 3;
        double out = Math.hypot(x, z);
        if (out > YARD - 1) {
            x *= (YARD - 1) / out;
            z *= (YARD - 1) / out;
        }
        // If the swarm sits between here and there, go round its side first
        float tx = x - me.pos.x;
        float tz = z - me.pos.z;
        float length = (float) Math.max(0.1, Math.hypot(tx, tz));
        float along = ((sx - me.pos.x) * tx + (sz - me.pos.z) * tz) / length;
        float side = ((sx - me.pos.x) * tz - (sz - me.pos.z) * tx) / length;
        if (along > 0 && along < length && Math.abs(side) < 2.4f) {
            float turn = side > 0 ? -1 : 1;
            x = sx + turn * tz / length * 3.6f;
            z = sz - turn * tx / length * 3.6f;
        }
        return Coach.run(x, z, "Stand so the bees cross the smoke");
    }
}
