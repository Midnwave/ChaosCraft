package com.blockforge.chaoscraft.modes.tutorial.attacks.reflex;

import com.blockforge.chaoscraft.api.rig.*;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/**
 * Four squirt cannons and one pile of crates. Get the pile between you and whichever cannon is
 * filling up, then hop the puddle wave it sends after its squirt.
 */
class WaterFight extends Drill {
    private static final float CZ = 2.5f, OUT = 8, HIDE = 1.7f, LAST = 14;
    private static final int SQUIRT = 10, AFTER = 14, SEGMENTS = 40;

    private Bone crates, ripple;
    private final Bone[] cannons = new Bone[4];
    private int[] starts, from;
    private float wave;

    @Override
    protected void build() {
        int squirts = Math.round(stage.option("squirts"));
        int gap = beat(stage.option("gap-ticks"), 50);
        wave = Math.max(0.26f, Math.min(0.45f, stage.option("wave-speed") * stage.speed()));
        starts = new int[squirts];
        from = new int[squirts];
        int last = -1;
        for (int i = 0; i < squirts; i++) {
            int pick = stage.random.nextInt(4);
            if (pick == last) pick = (pick + 1 + stage.random.nextInt(3)) % 4;
            from[i] = last = pick;
            starts[i] = stage.warn() + 30 + i * gap;
        }
        crates = bone();
        crates.add(Kit.box("stripped_spruce_wood", 0, 0.6f, 0, 1.9f, 1.2f, 1.9f));
        crates.add(Kit.box("oak_planks", 0, 1.75f, 0, 1.6f, 1.1f, 1.6f).rotY(0.3));
        crates.add(Kit.box("barrel[facing=up]", 0.1f, 2.65f, -0.05f, 0.8f, 0.8f, 0.8f));
        for (float y : new float[]{0.06f, 1.16f}) crates.add(Kit.box("iron_block", 0, y, 0, 1.96f, 0.12f, 1.96f));
        for (int k = 0; k < 4; k++) {
            // Built facing +z, toward the crates
            Bone cannon = bone();
            cannon.add(Kit.box("gray_concrete", 0, 0.1f, 0, 1.3f, 0.2f, 1.3f));
            cannon.add(Kit.box("iron_block", 0, 0.7f, 0, 0.3f, 1.1f, 0.3f));
            cannon.add(Kit.box("light_blue_concrete", 0, 1.5f, -0.1f, 0.8f, 0.7f, 1.2f));
            cannon.add(Kit.box("blue_concrete", 0, 1.5f, 0.75f, 0.36f, 0.36f, 0.6f));
            cannon.add(Kit.box("orange_concrete", 0, 1.5f, 1.1f, 0.46f, 0.46f, 0.14f));
            cannon.add(Kit.box("light_blue_stained_glass", 0, 2.15f, -0.25f, 0.62f, 0.6f, 0.62f));
            cannons[k] = cannon;
        }
        ripple = bone();
        for (int i = 0; i < SEGMENTS; i++) {
            double a = Math.PI * 2 * i / SEGMENTS;
            ripple.add(Kit.box("light_blue_stained_glass", sin(a), 0.2f, cos(a), 0.162f, 0.34f, 0.035f).rotY(a));
        }
        yard(Fence.circle(0, CZ, 5));
    }

    @Override
    public int duration() {
        return starts[starts.length - 1] + AFTER + (int) Math.ceil(LAST / wave) + 14;
    }

    @Override
    public boolean givesCover(Bone bone) {
        return bone == crates;
    }

    private Vector3f spout(int k) {
        double a = k * Math.PI / 2;
        return new Vector3f(sin(a) * OUT, 1.5f, CZ + cos(a) * OUT);
    }

    private float radius(int i, int t) {
        return 1 + (t - starts[i] - AFTER) * wave;
    }

    private boolean rippling(int i, int t) {
        return t >= starts[i] + AFTER && radius(i, t) <= LAST;
    }

    private Hit ring(int i, int t) {
        Vector3f at = spout(from[i]);
        return new Hit.Ring(at.x, at.z, radius(i, t), 0.4f, 0, 0.45f);
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        for (int i = 0; i < starts.length; i++) {
            if (t >= starts[i] && t < starts[i] + SQUIRT) hits.add(new Hit.Gaze(spout(from[i]), 0, CZ, 9));
            if (rippling(i, t)) hits.add(ring(i, t));
        }
        return hits;
    }

    @Override
    protected void show(int t, Frame f) {
        countIn(t, f);
        float y = -sunk(t);
        f.bone(crates).at(0, y, CZ);
        hide(f, ripple);
        for (int k = 0; k < 4; k++) {
            Vector3f at = spout(k);
            float shake = 0;
            for (int i = 0; i < starts.length; i++) {
                if (from[i] == k && t >= starts[i] - 24 && t < starts[i]) shake = sin(t * 2.2) * 0.07f;
            }
            f.bone(cannons[k]).at(at.x + shake, y, at.z).rotY(k * Math.PI / 2 + Math.PI);
        }
        if (t == stage.warn() - 30) f.notice("Behind the crates, then hop the wave", 0xFFD040);
        for (int i = 0; i < starts.length; i++) {
            Vector3f at = spout(from[i]);
            int u = t - starts[i];
            if (u == -24) f.sound("item.bucket.empty", at.x, 1.5f, at.z, 4f, 0.6f);
            if (u >= -20 && u < 0 && t % 3 == 0) {
                f.particle("BUBBLE_POP", at.x, 2.4f, at.z, 8, 0.3f);
                Kit.line(f, 0x40A0FF, at.x, at.z, 0, CZ, 0.2f, 10);
            }
            if (u == 0) f.sound("entity.generic.splash", at.x, 1.5f, at.z, 4f, 1.3f);
            if (u >= 0 && u < SQUIRT && t % 2 == 0) spray(f, at);
            if (rippling(i, t)) {
                float r = radius(i, t);
                reveal(f, ripple).at(at.x, y, at.z).scale(r, 1, r);
                if (u == AFTER) f.sound("entity.dolphin.splash", at.x, 0.5f, at.z, 4f, 0.8f);
                if (t % 4 == 0) f.warn(ring(i, t + 8), 0x40A0FF);
            }
        }
        cheer(t, f);
    }

    /** A fan of water from a cannon; whatever meets the crates stops there. */
    private void spray(Frame f, Vector3f at) {
        double middle = Math.atan2(-at.x, CZ - at.z);
        for (int k = -4; k <= 4; k++) {
            double a = middle + k * 0.08;
            for (int step = 2; step <= 13; step++) {
                float x = at.x + sin(a) * step, z = at.z + cos(a) * step;
                if (Math.hypot(x, z - CZ) < 1.05) break;
                f.dust(0x40A0FF, x, 1.35f, z, 1, 0.2f, 1.8f);
            }
        }
        f.particle("SPLASH", at.x * 0.6f, 1.5f, CZ + (at.z - CZ) * 0.6f, 20, 0.6f);
    }

    @Override
    public Coach coach(int t, Actor me) {
        boolean jump = false;
        for (int i = 0; i < starts.length; i++) {
            Vector3f at = spout(from[i]);
            for (int k = 0; k <= 2; k++) {
                if (rippling(i, t + k) && Math.abs(me.distanceXZ(at.x, at.z) - radius(i, t + k)) < 0.55f) jump = true;
            }
        }
        Coach coach = Coach.NONE;
        for (int i = 0; i < starts.length; i++) {
            if (t >= starts[i] + SQUIRT) continue;
            Vector3f at = spout(from[i]);
            float dx = -at.x / OUT, dz = (CZ - at.z) / OUT;
            coach = Coach.run(dx * HIDE, CZ + dz * HIDE, "Get behind the crates");
            break;
        }
        return jump && me.air <= 0.001f ? coach.andJump() : coach;
    }

    @Override
    public int immunityTicks() {
        return 14;
    }
}
