package com.blockforge.chaoscraft.modes.bluemoon.attacks.scenery;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.bluemoon.attacks.display.MoonKit;

import java.util.ArrayList;
import java.util.List;

import static com.blockforge.chaoscraft.modes.bluemoon.attacks.display.MoonKit.*;

/**
 * A frozen lake that will not take your weight for long. Stop and it gives way under you, cracks race
 * to where you are heading, and every few of them leaves a hole of black water behind.
 */
final class ThinIce extends ZoneScript {
    private static final float LAKE = 9f;

    private final List<float[]> cracks = new ArrayList<>();
    private final List<float[]> holes = new ArrayList<>();
    private final Bone[] lines = new Bone[4];
    private Bone[] pits;
    private Bone lake, woods;
    private int total, holeCount, gap, made;
    private float turn;

    @Override
    protected void build() {
        total = Math.round(stage.option("cracks"));
        holeCount = Math.min(total, Math.round(stage.option("holes")));
        gap = Math.max(22, Math.round(38 / stage.speed()));
        turn = stage.random.nextBoolean() ? 1 : -1;
        lake = bone();
        for (int ix = -4; ix <= 4; ix++) {
            for (int iz = -4; iz <= 4; iz++) {
                float x = ix * 2.3f, z = iz * 2.3f;
                if (Math.hypot(x, z) > LAKE + 0.6f) continue;
                String block = (ix * 3 + iz * 5 + 40) % 4 == 0 ? "blue_ice" : "packed_ice";
                lake.add(box(block, x, 0.02f, z, 2.28f, 0.04f, 2.28f));
            }
        }
        for (int i = 0; i < lines.length; i++) {
            lines[i] = bone();
            float x = 0;
            for (int k = 0; k < 7; k++) {
                float side = k % 2 == 0 ? 0.25f : -0.25f;
                beam(lines[i], "white_concrete", x, 0.1f, -3.5f + k, side, 0.1f, -2.5f + k, 0.12f);
                if (k % 2 == 0) {
                    beam(lines[i], "light_blue_concrete", side, 0.09f, -2.5f + k, side * 4, 0.09f, -2.2f + k, 0.08f);
                }
                x = side;
            }
        }
        pits = new Bone[holeCount];
        for (int i = 0; i < holeCount; i++) {
            pits[i] = bone();
            pits[i].add(box("black_concrete", 0, 0.08f, 0, 1.7f, 0.05f, 1.7f));
            pits[i].add(box("blue_concrete", 0, 0.07f, 0, 1.7f, 0.05f, 1.7f).rotY(PI / 4));
            for (int k = 0; k < 6; k++) {
                float a = TAU * k / 6 + i;
                pits[i].add(box("ice", sin(a) * 1.05f, 0.18f, cos(a) * 1.05f, 0.5f, 0.2f, 0.3f).rotY(a).rotX(-0.5));
            }
        }
        woods = bone();
        Frostland.trees(woods, stage.random, 12.5f, 14);
        Frostland.shards(woods, stage.random, 11, 10);
        rail(fence(0));
    }

    @Override
    public Fence fence(int t) {
        return Fence.circle(0, 0, LAKE);
    }

    private int hitAt(int i) {
        return stage.warn() + 40 + i * gap;
    }

    @Override
    public int duration() {
        return hitAt(total) + 40;
    }

    private boolean opens(int i) {
        return (i + 1) * holeCount / total > i * holeCount / total;
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        hits.add(new Hit.Idle(0, 0, LAKE + 1));
        for (float[] c : cracks) {
            if (t >= c[0] && t < c[0] + 4) hits.add(new Hit.Lane(c[1], c[2], c[3], c[4], 0.9f, 0, 3));
        }
        for (float[] hole : holes) {
            if (t >= hole[0]) hits.add(new Hit.Circle(hole[1], hole[2], 1f, 0, 3));
        }
        return hits;
    }

    @Override
    protected void show(int t, Frame f) {
        // Each crack is chosen while there is still time to show where it will run
        if (made < total && t == hitAt(made) - lead() - 2) {
            float[] aim = Frostland.ahead(stage.target, made % 3 == 0 ? 0 : lead() * 0.7f, LAKE - 0.6f);
            float a = stage.random.nextFloat() * TAU, dx = sin(a) * 3.6f, dz = cos(a) * 3.6f;
            cracks.add(new float[]{hitAt(made), aim[0] - dx, aim[1] - dz, aim[0] + dx, aim[1] + dz, a});
            if (opens(made)) holes.add(new float[]{hitAt(made) + 1, aim[0], aim[1]});
            made++;
            replan();
            f.sound("block.glass.hit", aim[0], 0.5f, aim[1], 5f, 0.5f);
        }
        float rise = smooth(t / 24f);
        f.bone(woods).at(0, -5 * (1 - rise), 0);
        f.bone(lake).at(0, -0.3f * (1 - rise), 0);
        int slot = 0;
        for (float[] c : cracks) {
            float left = c[0] - t;
            if (left < -16 || slot >= lines.length) continue;
            float grown = clamp(1 - left / (lead() * 1.0f), 0.05f, 1);
            f.bone(lines[slot++]).at((c[1] + c[3]) / 2, left <= 0 ? 0.04f : 0, (c[2] + c[4]) / 2).rotY(c[5])
                    .scale(1, 1, grown);
            if (left > 0 && t % 5 == 0) {
                dustLine(f, SILVER, c[1], 0.3f, c[2], c[3], 0.3f, c[4], 10);
                f.sound("block.glass.hit", (c[1] + c[3]) / 2, 0.5f, (c[2] + c[4]) / 2, 2f, 0.6f + grown * 0.6f);
            }
            if (left == 0) {
                f.sound("block.glass.break", (c[1] + c[3]) / 2, 0.5f, (c[2] + c[4]) / 2, 6f, 0.5f);
                for (int k = 0; k <= 8; k++) {
                    float x = lerp(c[1], c[3], k / 8f), z = lerp(c[2], c[4], k / 8f);
                    f.particle("SPLASH", x, 0.3f, z, 12, 0.3f);
                    f.particle("SNOWFLAKE", x, 0.8f, z, 6, 0.4f);
                }
            }
        }
        for (int i = slot; i < lines.length; i++) f.bone(lines[i]).hide();
        int open = 0;
        for (int i = 0; i < pits.length; i++) {
            if (i < holes.size() && t >= holes.get(i)[0]) {
                float[] hole = holes.get(i);
                f.bone(pits[i]).at(hole[1], 0, hole[2]);
                if (t % 9 == 0) f.particle("BUBBLE_POP", hole[1], 0.35f, hole[2], 6, 0.6f);
                // Fish leap out of the black water
                int phase = (t + i * 17) % 50;
                if (phase < 20 && open < 8) {
                    float p = phase / 20f;
                    f.prop("fish" + i, "item:cod", hole[1] + (p - 0.5f) * 1.4f, 0.2f + sin(PI * p) * 2.2f, hole[2],
                            turn * p * 4, 1.4f);
                    open++;
                    if (phase == 0) f.particle("SPLASH", hole[1], 0.4f, hole[2], 20, 0.5f);
                }
            } else f.bone(pits[i]).hide();
        }
        if (t % 3 == 0) Frostland.flurry(f, stage.random, 10, 6);
        if (t >= stage.warn() && t % 30 == 0) f.sound("block.glass.hit", 0, 0, 0, 6f, 0.5f);
        if (t == 2) f.notice("The ice is thin. Never stop moving!", FROST);
    }

    @Override
    public Coach coach(int t, Actor me) {
        // Circle the lake, passing over any stretch that has a hole in it
        float a = turn * t * 0.048f, x = 0, z = 0;
        for (int tries = 0; tries < 24; tries++) {
            x = sin(a) * 5.2f;
            z = cos(a) * 5.2f;
            boolean clear = true;
            for (float[] hole : holes) clear &= far(x, z, hole[1], hole[2]) > 2;
            if (clear) break;
            a += turn * 0.25f;
        }
        Coach way = MoonKit.plan(this::at, t, me, fence(t), x, z, "Keep moving!");
        if (way.jump() || way.x() == null || me.distanceXZ(way.x(), way.z()) > 0.4f) return way;
        // Waiting would put you through: shuffle somewhere that crosses no hole instead
        float best = Float.MAX_VALUE, bx = way.x(), bz = way.z();
        for (int i = 0; i < 16; i++) {
            float px = me.pos.x + sin(TAU * i / 16) * 1.4f, pz = me.pos.z + cos(TAU * i / 16) * 1.4f;
            if (Math.hypot(px, pz) > LAKE - 0.2f) continue;
            boolean clear = true;
            for (float[] hole : holes) {
                clear &= hole[0] > t + 8 || fromLine(hole[1], hole[2], me.pos.x, me.pos.z, px, pz) > 1.45f;
            }
            for (float[] c : cracks) {
                if (c[0] < t - 3 || c[0] > t + 8) continue;
                for (int k = 1; k <= 4; k++) {
                    clear &= fromLine(lerp(me.pos.x, px, k / 4f), lerp(me.pos.z, pz, k / 4f), c[1], c[2], c[3],
                            c[4]) > 0.95f;
                }
            }
            float away = far(px, pz, x, z);
            if (clear && away < best) {
                best = away;
                bx = px;
                bz = pz;
            }
        }
        return Coach.run(bx, bz, "Keep moving!");
    }
}
