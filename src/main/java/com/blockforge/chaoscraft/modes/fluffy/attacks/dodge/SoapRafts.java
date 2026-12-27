package com.blockforge.chaoscraft.modes.fluffy.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

/**
 * Bath time. The yard floods with scalding water and the only footing is a bar of soap, which melts.
 * A fresh one plops in before the old one goes, and a rubber duck skims across to sweep your feet.
 */
public class SoapRafts extends ZoneScript {
    private static final float HALF = 6.5f;

    private record Raft(int from, int until, float x, float z) {}

    private final List<Raft> rafts = new ArrayList<>();
    private Bone water, tub, fence;
    private Bone[] soaps, ducks;
    private float[] heading;
    private int flood, life, lead;
    private float radius;

    @Override
    protected void build() {
        int count = Math.round(stage.option("rafts"));
        radius = 2.0f * stage.size();
        life = Math.max(56, Math.round(70 / stage.speed()));
        lead = Math.max(30, Math.round(36 / stage.speed()));
        flood = stage.warn() + 16;
        float x = 0, z = 0;
        int until = flood + life;
        double a = stage.random.nextDouble() * Math.PI * 2;
        float r = 3 + stage.random.nextFloat() * 0.5f;
        x = sin(a) * r;
        z = cos(a) * r;
        rafts.add(new Raft(Math.max(1, flood - 44), until, x, z));
        for (int i = 1; i < count; i++) {
            float nx = 0, nz = 0;
            for (int tries = 0; tries < 80; tries++) {
                double b = stage.random.nextDouble() * Math.PI * 2;
                // Just far enough apart that there is a hop of water between them
                float far = radius * 2 + 0.3f + stage.random.nextFloat();
                nx = x + sin(b) * far;
                nz = z + cos(b) * far;
                if (Math.abs(nx) <= 4.4f && Math.abs(nz) <= 4.4f) break;
                nx = Math.max(-4.4f, Math.min(4.4f, nx));
                nz = Math.max(-4.4f, Math.min(4.4f, nz));
                if (Math.hypot(nx - x, nz - z) > 3.5f && Math.hypot(nx - x, nz - z) <= far) break;
            }
            x = nx;
            z = nz;
            int from = until - lead;
            until += life;
            rafts.add(new Raft(from, until, x, z));
        }
        heading = new float[count];
        for (int i = 0; i < count; i++) heading[i] = (float) (stage.random.nextDouble() * Math.PI * 2);

        water = bone();
        FluffyShapes.add(water, "light_blue_stained_glass", 0, 0.06f, 0, HALF * 2, 0.12f, HALF * 2);
        for (int i = 0; i < 26; i++) {
            double b = i * 2.39996, far = Math.sqrt(i / 26.0) * (HALF - 0.5f);
            FluffyShapes.ball(water, "white_stained_glass", (float) (Math.sin(b) * far), 0.15f,
                    (float) (Math.cos(b) * far), 0.18f + (i % 3) * 0.09f);
        }
        tub = bone();
        for (int side = -1; side <= 1; side += 2) {
            FluffyShapes.add(tub, "white_concrete", 0, 0.7f, side * (HALF + 0.5f), HALF * 2 + 2, 1.4f, 0.8f);
            FluffyShapes.add(tub, "white_concrete", side * (HALF + 0.5f), 0.7f, 0, 0.8f, 1.4f, HALF * 2);
            FluffyShapes.add(tub, "quartz_block", 0, 1.5f, side * (HALF + 0.5f), HALF * 2 + 2.4f, 0.3f, 1.1f);
            FluffyShapes.add(tub, "quartz_block", side * (HALF + 0.5f), 1.5f, 0, 1.1f, 0.3f, HALF * 2);
        }
        FluffyShapes.add(tub, "iron_block", 0, 2.6f, -HALF - 0.6f, 0.45f, 2.2f, 0.45f);
        FluffyShapes.add(tub, "iron_block", 0, 3.7f, -HALF, 0.45f, 0.45f, 1.6f);
        FluffyShapes.add(tub, "red_concrete", -1.2f, 2.1f, -HALF - 0.6f, 0.7f, 0.3f, 0.7f);
        FluffyShapes.add(tub, "blue_concrete", 1.2f, 2.1f, -HALF - 0.6f, 0.7f, 0.3f, 0.7f);
        soaps = new Bone[2];
        String[] colour = {"pink_concrete", "lime_concrete"};
        for (int i = 0; i < 2; i++) {
            soaps[i] = bone();
            FluffyShapes.disc(soaps[i], colour[i], 0, 0.2f, 0, radius, 0.3f);
            FluffyShapes.ring(soaps[i], "white_concrete", 0, 0.36f, 0, radius * 0.72f, 20, 0.22f, 0.06f);
            FluffyShapes.ball(soaps[i], "white_stained_glass", radius * 0.9f, 0.3f, 0, 0.3f);
            FluffyShapes.ball(soaps[i], "white_stained_glass", -radius * 0.5f, 0.3f, radius * 0.8f, 0.22f);
        }
        ducks = new Bone[2];
        for (int i = 0; i < 2; i++) {
            ducks[i] = bone();
            FluffyShapes.duck(ducks[i], 0.7f);
        }
        fence = bone();
        FluffyShapes.candyFenceBox(fence, HALF, HALF);
    }

    @Override
    public Fence fence(int t) {
        return Fence.box(0, 0, HALF - 0.2f, HALF - 0.2f);
    }

    @Override
    public int duration() {
        return rafts.get(rafts.size() - 1).until() + 16;
    }

    /** When the duck reaches the middle of a raft: just before the next one arrives. */
    private int crosses(int i) {
        return rafts.get(i).until() - lead - 10;
    }

    private float duckAlong(int i, int t) {
        return (t - crosses(i)) * 0.3f;
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        for (int i = 0; i < rafts.size(); i++) {
            float along = duckAlong(i, t);
            if (Math.abs(along) > 4.5f) continue;
            Raft raft = rafts.get(i);
            hits.add(new Hit.Circle(raft.x() + sin(heading[i]) * along, raft.z() + cos(heading[i]) * along, 0.55f, 0, 0.55f));
        }
        return hits;
    }

    private boolean dry(Actor actor, int t) {
        for (Raft raft : rafts) {
            if (t >= raft.from() && t < raft.until() && actor.distanceXZ(raft.x(), raft.z()) <= radius) return true;
        }
        return false;
    }

    @Override
    protected void show(int t, Frame f) {
        int end = rafts.get(rafts.size() - 1).until();
        float fill = smooth((t - flood + 24) / 24f);
        float drain = smooth((t - end) / 14f);
        f.bone(water).at(0, -0.35f * (1 - fill) - 0.35f * drain + sin(t * 0.12) * 0.02f, 0);
        if (t >= flood && t < end) {
            for (Actor actor : stage.actors) {
                if (!dry(actor, t)) {
                    f.hit(new Hit.Circle(actor.pos.x, actor.pos.z, 0.01f, 0, 0.3f));
                    if (t % 6 == 0 && actor.pos.y < 0.3f) {
                        f.particle("SPLASH", actor.pos.x, 0.3f, actor.pos.z, 20, 0.4f);
                    }
                }
            }
        }
        boolean[] used = new boolean[2];
        for (int i = 0; i < rafts.size(); i++) {
            Raft raft = rafts.get(i);
            if (t < raft.from() || t >= raft.until() + 10) continue;
            int slot = i % 2;
            used[slot] = true;
            int left = raft.until() - t;
            float plop = smooth((t - raft.from()) / 8f);
            float sag = left < 20 ? (20 - left) / 20f : 0;
            float shake = left < 20 && left > 0 ? sin(t * 2.2) * 0.12f : 0;
            Frame.State soap = f.bone(soaps[slot]).at(raft.x() + shake, 3 * (1 - plop) - (left <= 0 ? -left * 0.08f : 0),
                    raft.z()).scale(left <= 0 ? Math.max(0.05f, 1 + left * 0.09f) : 1 - 0.04f * sag);
            if (left < 20) soap.danger();
            if (t == raft.from()) {
                f.sound("entity.generic.splash", raft.x(), 0, raft.z(), 3f, 1.4f);
                f.particle("SPLASH", raft.x(), 0.5f, raft.z(), 50, 1.6f);
                f.dust(0xFFFFFF, raft.x(), 1.2f, raft.z(), 20, 1.2f, 1.6f);
                if (i > 0) f.notice("Fresh soap!", 0x88FFCC);
            }
            if (left == 20 && i < rafts.size() - 1) f.sound("block.bubble_column.whirlpool_inside", raft.x(), 0, raft.z(), 3f, 1.6f);
            if (left > 0 && left < 20 && t % 3 == 0) f.particle("BUBBLE_POP", raft.x(), 0.4f, raft.z(), 6, radius * 0.6f);
        }
        for (int i = 0; i < 2; i++) if (!used[i]) f.bone(soaps[i]).hide();

        boolean[] swimming = new boolean[2];
        for (int i = 0; i < rafts.size(); i++) {
            float along = duckAlong(i, t);
            if (Math.abs(along) > 6) continue;
            int slot = i % 2;
            swimming[slot] = true;
            Raft raft = rafts.get(i);
            float x = raft.x() + sin(heading[i]) * along, z = raft.z() + cos(heading[i]) * along;
            f.bone(ducks[slot]).at(x, 0.05f, z).rotY(heading[i]).rotZ(sin(t * 0.6) * 0.12).danger();
            if (t == crosses(i) - 18) {
                f.sound("entity.frog.long_jump", x, 1, z, 3f, 1.8f);
                f.warn(new Hit.Lane(x, z, raft.x() + sin(heading[i]) * 4.5f, raft.z() + cos(heading[i]) * 4.5f, 1.1f, 0, 0.55f),
                        0xFFDD22);
                f.notice("Duck! (hop it)", 0xFFDD22);
            }
            if (t % 4 == 0) f.particle("SPLASH", x - sin(heading[i]), 0.2f, z - cos(heading[i]), 6, 0.3f);
        }
        for (int i = 0; i < 2; i++) if (!swimming[i]) f.bone(ducks[i]).hide();

        if (t == 3) {
            f.sound("item.bucket.empty", 0, 2, 0, 3f, 0.6f);
            f.notice("Bath time! Get on the soap", 0x66DDFF);
        }
        float rise = smooth(t / 16f);
        f.bone(tub).at(0, -2 * (1 - rise), 0);
        f.bone(fence).at(0, -1.4f * (1 - rise), 0);
    }

    @Override
    public Coach coach(int t, Actor me) {
        Raft goal = null;
        for (Raft raft : rafts) if (t >= raft.from()) goal = raft;
        if (goal == null) return Coach.NONE;
        Coach go = Coach.go(goal.x(), goal.z(), "Onto the soap!");
        float away = me.distanceXZ(goal.x(), goal.z());
        if (away > radius - 0.3f) {
            go = Coach.run(goal.x(), goal.z(), "Onto the soap!");
            // Hop as the edge of the soap underfoot comes up
            float k = 0.6f / Math.max(0.6f, away);
            float nx = me.pos.x + (goal.x() - me.pos.x) * k, nz = me.pos.z + (goal.z() - me.pos.z) * k;
            boolean wet = true;
            for (Raft raft : rafts) {
                if (t >= raft.from() && t < raft.until() && Math.hypot(nx - raft.x(), nz - raft.z()) <= radius - 0.05f) {
                    wet = false;
                }
            }
            if (wet && t >= flood - 4) go = go.andJump();
        }
        for (int i = 0; i < rafts.size(); i++) {
            float along = duckAlong(i, t);
            if (along < -4.5f || along > 0.6f + radius) continue;
            Raft raft = rafts.get(i);
            float rx = me.pos.x - raft.x(), rz = me.pos.z - raft.z();
            float mine = rx * sin(heading[i]) + rz * cos(heading[i]);
            float side = Math.abs(rx * cos(heading[i]) - rz * sin(heading[i]));
            float gap = mine - along;
            if (side < 1.1f && gap > 0.8f && gap < 1.5f) return go.andJump();
        }
        return go;
    }
}
