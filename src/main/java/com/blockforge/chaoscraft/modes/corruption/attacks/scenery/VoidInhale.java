package com.blockforge.chaoscraft.modes.corruption.attacks.scenery;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.corruption.attacks.display.Blight;
import com.blockforge.chaoscraft.modes.corruption.attacks.display.Nimble;
import com.blockforge.chaoscraft.modes.corruption.attacks.display.Rot;

/**
 * A wound in the air breathes in and takes the countryside with it. Lean against the pull, hop the
 * fence rails, duck the beams and give the boulders room as it all goes past you into the dark.
 */
public class VoidInhale extends Blight {
    private static final float RZ = 11.5f;
    private static final int RAIL = 0, BEAM = 1, ROCK = 2;
    private static final String[] LITTER = {"item:bone", "item:rotten_flesh", "item:cobblestone", "item:oak_sapling",
            "item:wheat", "item:oak_door"};

    private static final class Debris {
        int kind, born = -1000, flies;
        float x, z, dx, dz;
    }

    private final Nimble nimble = new Nimble();
    private final Debris[] debris = new Debris[6];
    private Bone rift, halo, trees;
    private Bone[] rails, beams, rocks;
    private int active, every, thrown;
    private float pull, speed;

    @Override
    protected void build() {
        active = Math.round(stage.option("breath-ticks"));
        every = Math.max(notice() / 2 + 2, ticks(stage.option("debris-ticks")));
        pull = stage.option("pull") * Math.min(1.3f, stage.speed());
        speed = 0.44f * stage.speed();
        rift = bone();
        rift.add(Rot.box("black_concrete", 0, 0, 0, 4.2f, 4.2f, 0.3f).rotZ(0.78));
        rift.add(Rot.box("black_concrete", 0, 0, 0.05f, 4.2f, 4.2f, 0.3f));
        halo = bone();
        for (int i = 0; i < 18; i++) {
            double a = Math.PI / 9 * i;
            float r = 3.4f + (i % 3) * 0.6f;
            halo.add(Rot.box(i % 2 == 0 ? "crying_obsidian" : "purple_stained_glass", sin(a) * r, cos(a) * r,
                    -(i % 3) * 0.25f, 0.4f, 1.5f, 0.35f).rotZ(-a - 0.6));
        }
        trees = bone();
        for (int i = 0; i < 8; i++) {
            float[] at = place(i);
            Rot.deadTree(trees, at[0], at[1], i);
        }
        rails = new Bone[debris.length];
        beams = new Bone[debris.length];
        rocks = new Bone[debris.length];
        float size = stage.size();
        for (int i = 0; i < debris.length; i++) {
            debris[i] = new Debris();
            rails[i] = bone();
            rails[i].add(Rot.box("dark_oak_planks", 0, 0, 0, 5 * size, 0.22f, 0.3f));
            for (int k = -1; k <= 1; k++) rails[i].add(Rot.box("dark_oak_fence", k * 2.2f * size, 0, 0, 0.3f, 0.3f, 0.9f));
            beams[i] = bone();
            beams[i].add(Rot.box("stripped_dark_oak_log[axis=x]", 0, 0, 0, 5.4f * size, 0.6f, 0.6f));
            beams[i].add(Rot.box("cobweb", size, -0.5f, 0, 0.9f, 0.7f, 0.3f));
            beams[i].add(Rot.box("iron_chain[axis=y]", -1.6f * size, -0.55f, 0, 0.25f, 0.9f, 0.25f));
            rocks[i] = bone();
            rocks[i].add(Rot.box("deepslate", 0, 0, 0, 1.9f * size, 1.7f * size, 1.8f * size).rotY(0.5));
            rocks[i].add(Rot.box("sculk", 0.3f, 0.7f * size, 0.2f, 1.2f * size, 0.7f, 1.2f * size).rotY(1.2));
            rocks[i].add(Rot.box("grass_block", -0.3f, -0.4f, -0.5f * size, size, 0.9f, size).rotZ(0.7));
        }
        for (int t = stage.warn(); t < stage.warn() + active; t++) {
            plan(t, 1, new Hit.Circle(0, RZ, 2.9f * Math.min(1.4f, size), 0, 6));
        }
        yard(Fence.circle(0, 0, 11));
    }

    private float[] place(int i) {
        double a = 0.5 + i * 0.75;
        return new float[]{(float) Math.sin(a) * 13.5f, (float) Math.cos(a) * 13.5f};
    }

    @Override
    public int duration() {
        return stage.warn() + active + 30;
    }

    private void fling(int t) {
        Debris d = debris[thrown % debris.length];
        d.kind = (thrown + thrown / 3) % 3;
        thrown++;
        d.born = t;
        d.flies = t + notice();
        // Comes from the far side, through where you are standing, into the wound
        float tx = stage.target.pos.x, tz = stage.target.pos.z;
        float dx = tx, dz = tz - RZ;
        float length = Math.max(0.5f, (float) Math.hypot(dx, dz));
        dx /= length;
        dz /= length;
        d.x = tx + dx * 8;
        d.z = tz + dz * 8;
        d.dx = -dx;
        d.dz = -dz;
        float total = length + 8;
        float half = 2.5f * stage.size();
        for (int k = 0; k * speed < total; k++) {
            float x = d.x + d.dx * k * speed, z = d.z + d.dz * k * speed;
            Hit hit = switch (d.kind) {
                case RAIL -> new Hit.Lane(x + d.dz * half, z - d.dx * half, x - d.dz * half, z + d.dx * half, 0.35f, 0, 0.4f);
                case BEAM -> new Hit.Lane(x + d.dz * half, z - d.dx * half, x - d.dz * half, z + d.dx * half, 0.6f, 1.55f, 3);
                default -> new Hit.Circle(x, z, 1.3f * stage.size(), 0, 2.6f);
            };
            plan(d.flies + k, 1, hit);
        }
    }

    @Override
    protected void paint(int t, Frame f) {
        int warn = stage.warn();
        float rise = smooth(t / 30f);
        float shut = smooth((t - warn - active) / 20f);
        float open = rise * (1 - shut);
        Rot.pose(f, rift).at(0, 3.4f, RZ).scale(Math.max(0.02f, open * (1 + 0.06f * sin(t * 0.3))), Math.max(0.02f, open), 1);
        Rot.pose(f, halo).at(0, 3.4f, RZ - 0.2f).rotZ(t * 0.09).scale(Math.max(0.02f, open));
        Rot.pose(f, trees).at(0, -8 * (1 - rise), 0);
        if (t >= warn && t < warn + active) {
            if ((t - warn) % every == 0 && t + notice() + 30 < warn + active) fling(t);
            for (Actor actor : stage.actors) {
                float dx = -actor.pos.x, dz = RZ - actor.pos.z;
                float length = Math.max(0.5f, (float) Math.hypot(dx, dz));
                f.push(actor.pos.x, actor.pos.z, 0.2f, dx / length * pull, 0, dz / length * pull);
            }
            if (t % 4 == 0) f.sound("block.portal.ambient", 0, 3, RZ, 2f, 0.5f);
            if (t % 45 == 0) f.sound("entity.warden.sniff", 0, 3, RZ, 4f, 0.5f);
        }
        if (t % 2 == 0 && open > 0.3f) {
            for (int i = 0; i < 6; i++) {
                double a = t * 0.11 + i * 1.047;
                float p = 1 - ((t * 0.035f + i * 0.37f) % 1);
                f.particle("REVERSE_PORTAL", sin(a) * 9 * p, 3.4f + cos(a) * 3 * p, RZ - 12 * p, 3, 0.3f);
                f.particle("SQUID_INK", sin(a + 2) * 3.5f * p, 3.4f + cos(a + 2) * 3.5f * p, RZ - 0.5f, 1, 0.1f);
            }
        }
        for (int i = 0; i < 12; i++) {
            float p = (t * 0.013f * stage.speed() + i / 12f) % 1;
            double a = i * 2.4 + t * 0.05;
            float x = sin(i * 2.4) * 10 * (1 - p) + sin(a) * 2 * p;
            float z = lerp(-9 + (i % 5) * 3, RZ - 0.6f, p * p);
            float y = lerp(1 + (i % 4), 3.4f + cos(a) * 1.5f, p);
            if (open > 0.5f) f.prop("litter" + i, LITTER[i % LITTER.length], x, y, z, t * 0.3f + i, 1.2f);
        }
        for (int i = 0; i < debris.length; i++) {
            Debris d = debris[i];
            float along = (t - d.flies) * speed;
            float total = (float) Math.hypot(d.x, d.z - RZ);
            boolean on = d.born > -1000 && t >= d.born && along < total;
            Bone[] set = d.kind == RAIL ? rails : d.kind == BEAM ? beams : rocks;
            for (Bone[] other : new Bone[][]{rails, beams, rocks}) {
                if (other != set || !on) f.bone(other[i]).hide();
            }
            if (!on) continue;
            float go = Math.max(0, along);
            float x = d.x + d.dx * go, z = d.z + d.dz * go;
            float y = d.kind == RAIL ? 0.22f : d.kind == BEAM ? 2 : 1.1f * stage.size();
            float yaw = (float) Math.atan2(d.dx, d.dz);
            Rot.pose(f, set[i]).at(x, y + (along < 0 ? 0.15f * sin(t * 1.5) : 0), z).rotY(yaw).rotX(d.kind == ROCK ? go * 0.7 : 0);
            if (along >= 0 && t % 3 == 0) f.particle("DUST_PLUME", x, y, z, 4, 0.8f);
            if (t == d.flies) f.sound(d.kind == ROCK ? "block.gravel.break" : "block.wood.break", x, y, z, 4f, 0.5f);
        }
    }

    @Override
    public Coach coach(int t, Actor me) {
        // Ease back from the wound whenever nothing else is asked
        float away = (float) Math.hypot(me.pos.x, me.pos.z);
        Coach want = t >= stage.warn() - 8 && t < stage.warn() + active && away > 1
                ? Coach.run(me.pos.x * 0.6f, me.pos.z * 0.6f, "Hold your ground") : Coach.NONE;
        return nimble.advise(t, me, this::at, leash(t), want);
    }

    @Override
    public int immunityTicks() {
        return 16;
    }
}
