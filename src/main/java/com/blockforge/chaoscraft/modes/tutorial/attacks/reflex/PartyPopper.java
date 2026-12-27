package com.blockforge.chaoscraft.modes.tutorial.attacks.reflex;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.tutorial.attacks.display.Toy;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/**
 * Giant party poppers take aim at you. Get out of the spray of streamers, and do not be looking at
 * the popper when it goes off with a flash.
 */
class PartyPopper extends Drill {
    private static final float AWAY = 6, REACH = 12;
    private static final int FOLLOW = 10, BURST = 4, REST = 14;

    private Bone popper, tail, streamers;
    private int pops, aimed, cycle;
    private float spread;
    private double[] sides;
    private Vector3f[] from;
    private float[] way;

    @Override
    protected void build() {
        pops = Math.round(stage.option("pops"));
        aimed = beat(stage.option("lock-ticks"), 22);
        spread = (float) Math.toRadians(stage.option("spread-degrees")) * Math.max(0.85f, Math.min(1.1f, stage.size()));
        cycle = FOLLOW + aimed + BURST + REST;
        sides = new double[pops];
        for (int i = 0; i < pops; i++) sides[i] = stage.random.nextDouble() * Math.PI * 2;
        from = new Vector3f[pops];
        way = new float[pops];
        // Built with its mouth at the bone, facing +z
        popper = bone();
        String[] bands = {"pink_concrete", "gold_block", "light_blue_concrete", "gold_block", "pink_concrete"};
        for (int i = 0; i < bands.length; i++) {
            float w = 1.6f - i * 0.29f;
            popper.add(Kit.box(bands[i], 0, 0, -0.22f - i * 0.42f, w, w, 0.42f));
        }
        popper.add(Kit.box("black_concrete", 0, 0, 0.0f, 1.2f, 1.2f, 0.04f));
        popper.add(Kit.box("stripped_oak_log", 0, -0.9f, -0.9f, 0.24f, 1.2f, 0.24f));
        popper.add(Kit.box("gray_concrete", 0, -1.45f, -0.9f, 1.1f, 0.14f, 1.1f));
        tail = bone();
        tail.add(Kit.beam("white_wool", 0, 0, -2.1f, 0, -0.3f, -2.8f, 0.08f));
        tail.add(Kit.box("red_wool", 0, -0.36f, -2.9f, 0.22f, 0.22f, 0.22f));
        streamers = bone();
        for (int i = 0; i < 40; i++) {
            double a = (stage.random.nextDouble() * 2 - 1) * spread;
            float r = 1 + stage.random.nextFloat() * (REACH - 2);
            streamers.add(Kit.box(Toy.BRIGHT[i % Toy.BRIGHT.length], sin(a) * r, 0.02f + i * 0.001f, cos(a) * r,
                    0.14f, 0.04f, 0.7f).rotY(a + stage.random.nextDouble() - 0.5));
        }
        yard(Fence.circle(0, 0, 8));
    }

    private int begins(int i) {
        return stage.warn() - 8 + i * cycle;
    }

    private int fires(int i) {
        return begins(i) + FOLLOW + aimed;
    }

    @Override
    public int duration() {
        return begins(pops) + 24;
    }

    private Hit cone(int i) {
        return new Hit.Sector(from[i].x, from[i].z, 0, REACH, way[i] - spread, way[i] + spread, 0, 2.6f);
    }

    private boolean locked(int i, int t) {
        return from[i] != null && t >= begins(i) + FOLLOW;
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        for (int i = 0; i < pops; i++) {
            if (from[i] == null || Float.isNaN(way[i])) continue;
            if (t >= fires(i) && t < fires(i) + BURST) hits.add(cone(i));
            if (t >= fires(i) - 4 && t < fires(i) + 8) hits.add(new Hit.Stare(from[i].x, from[i].z, 0, 0, 20));
        }
        return hits;
    }

    @Override
    protected void show(int t, Frame f) {
        countIn(t, f);
        hide(f, popper, tail, streamers);
        int i = Math.max(0, Math.min(pops - 1, (t - begins(0)) / cycle));
        if (t == stage.warn() - 30) f.notice("Out of the spray, and look away from the flash", 0xFFD040);
        if (t == begins(i)) {
            Vector3f target = stage.target.pos;
            from[i] = new Vector3f(target.x + sin(sides[i]) * AWAY, 0, target.z + cos(sides[i]) * AWAY);
            way[i] = Float.NaN;
            f.sound("block.note_block.bell", from[i].x, 2, from[i].z, 3f, 1.2f);
            f.particle("POOF", from[i].x, 1.5f, from[i].z, 16, 0.6f);
        }
        if (from[i] != null) {
            if (t == begins(i) + FOLLOW) {
                Vector3f aim = heading(aimed);
                way[i] = (float) Math.atan2(aim.x - from[i].x, aim.z - from[i].z);
                replan();
                f.sound("block.lever.click", from[i].x, 2, from[i].z, 4f, 0.6f);
            }
            float yaw = locked(i, t) ? way[i]
                    : (float) Math.atan2(stage.target.pos.x - from[i].x, stage.target.pos.z - from[i].z);
            float up = smooth((t - begins(i)) / 8f);
            float gone = smooth((t - fires(i) - 10) / 8f);
            float kick = t >= fires(i) && t < fires(i) + 8 ? 0.6f * (1 - (t - fires(i)) / 8f) : 0;
            float swell = 1 + 0.18f * smooth((t - fires(i) + 12) / 12f) * (t < fires(i) ? 1 : 0);
            float x = from[i].x - sin(yaw) * kick, z = from[i].z - cos(yaw) * kick;
            float y = 1.55f - 3 * (1 - up) - 3 * gone;
            reveal(f, popper).at(x, y, z).rotY(yaw).scale(swell, swell, 1);
            reveal(f, tail).at(x, y, z).rotY(yaw).rotZ(sin(t * 0.3) * 0.2);
            if (locked(i, t) && t < fires(i)) {
                mark(f, t, cone(i));
                if (t % 8 == 0) f.sound("block.note_block.snare", x, y, z, 2f, 0.6f + (t - begins(i)) * 0.02f);
                f.particle("ELECTRIC_SPARK", x - sin(yaw) * 2.9f, y - 0.36f, z - cos(yaw) * 2.9f, 2, 0.08f);
            }
            if (t == fires(i)) {
                f.sound("entity.firework_rocket.blast", x, y, z, 4f, 1.1f);
                f.particle("FIREWORK", x + sin(yaw), y, z + cos(yaw), 60, 0.4f);
                f.particle("END_ROD", x, y + 0.6f, z, 30, 0.5f);
            }
            if (t >= fires(i) && t < fires(i) + 10) {
                reveal(f, streamers).at(from[i].x, 0, from[i].z).rotY(yaw);
                for (int k = -2; k <= 2; k++) {
                    double a = way[i] + k * spread / 2.4;
                    float r = 2 + (t - fires(i)) * 1.1f;
                    f.dust(Toy.SPARKS[k + 2], from[i].x + sin(a) * r, 1.2f, from[i].z + cos(a) * r, 6, 0.5f, 1.8f);
                }
            }
        }
        cheer(t, f);
    }
}
