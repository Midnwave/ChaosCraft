package com.blockforge.chaoscraft.modes.bluemoon.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

/**
 * Five lanes of comets stream across your path like a road, and a wall of nova creeps up behind.
 * Cross to the far side: wait for the gap in each lane, and do not linger.
 */
final class Cometway extends ZoneScript {
    private static final float HALF = 9, BACK = -3.5f, END = 17;
    private static final int LANES = 5, PER_LANE = 3;
    private static final float FIRST = 2.5f, SPACING = 2.8f, SPAN = 21;

    private final Bone[][] comets = new Bone[LANES][PER_LANE];
    private final Bone[] kerbs = new Bone[LANES + 1];
    private Bone wall, goal, gate;
    private float[] pace, offset;
    private float creep;

    @Override
    protected void build() {
        float speed = Math.min(1.5f, stage.speed()) * stage.option("comet-speed");
        creep = 0.05f * Math.min(1.3f, stage.speed()) * stage.option("wall-speed");
        pace = new float[LANES];
        offset = new float[LANES];
        float way = stage.random.nextBoolean() ? 1 : -1;
        for (int lane = 0; lane < LANES; lane++) {
            pace[lane] = (0.13f + stage.random.nextFloat() * 0.09f) * speed * (lane % 2 == 0 ? way : -way);
            offset[lane] = stage.random.nextFloat() * SPAN;
        }
        String[] bodies = {"packed_ice", "blue_ice", "sea_lantern", "packed_ice", "pearlescent_froglight"};
        float s = stage.size();
        for (int lane = 0; lane < LANES; lane++) {
            for (int i = 0; i < PER_LANE; i++) {
                comets[lane][i] = bone();
                Lunar.orb(comets[lane][i], bodies[lane], 0.75f * s, 0, 0, 0);
                for (int k = 1; k <= 5; k++) {
                    float w = (0.8f - k * 0.12f) * s;
                    comets[lane][i].add(Lunar.box(k % 2 == 0 ? "blue_stained_glass" : "light_blue_stained_glass",
                            0, 0.06f * k, -0.55f * k - 0.3f, w, w, 0.65f).rotZ(k * 0.5));
                }
            }
        }
        for (int i = 0; i <= LANES; i++) {
            kerbs[i] = bone();
            float z = FIRST + (i - 0.5f) * SPACING;
            for (int k = 0; k < 14; k++) kerbs[i].add(Lunar.box("end_stone_bricks", -HALF + 0.6f + k * 1.3f, 0.03f, z, 0.7f, 0.05f, 0.14f));
        }
        wall = bone();
        for (int i = 0; i < 15; i++) {
            float x = -HALF + 0.6f + i * 1.2f;
            wall.add(Lunar.box("magenta_stained_glass", x, 1.2f + (i % 3) * 0.3f, -0.4f, 1.2f, 2.4f + (i % 3) * 0.6f, 0.4f));
            wall.add(Lunar.box("shroomlight", x, 0.4f, 0, 0.6f, 0.8f, 0.4f).rotY(i));
            wall.add(Lunar.box("purple_stained_glass", x + 0.4f, 2.4f, -0.9f, 0.8f, 1.6f, 0.3f).rotZ(0.3));
        }
        goal = bone();
        for (int i = 0; i < 9; i++) goal.add(Lunar.box("pearlescent_froglight", -4 + i, 0.06f, END - 1.2f, 0.7f, 0.1f, 0.4f));
        Lunar.star(goal, "sea_lantern", -4.6f, 2, END - 1.2f, 1f);
        Lunar.star(goal, "sea_lantern", 4.6f, 2, END - 1.2f, 1f);
        // A gate across the road, down once the comets are live
        gate = bone();
        for (int i = 0; i < 14; i++) {
            float x = -6.5f + i;
            gate.add(Lunar.box("iron_bars[east=true,west=true]", x, 0.6f, 0, 1f, 1.2f, 1f));
            if (i % 3 == 0) gate.add(Lunar.box("sea_lantern", x - 0.5f, 1.3f, 0, 0.3f, 0.3f, 0.3f));
        }
        rail(road());
    }

    private Fence road() {
        return Fence.box(0, (BACK + END) / 2, 6.5f, (END - BACK) / 2);
    }

    @Override
    public Fence fence(int t) {
        // Nobody can sprint across before the comets are live
        return t < stage.warn() ? Fence.box(0, (BACK + 1.2f) / 2, 6.5f, (1.2f - BACK) / 2) : road();
    }

    private float wallAt(int t) {
        return Math.min(END - 3.5f, BACK - 0.6f + Math.max(0, t - stage.warn()) * creep);
    }

    @Override
    public int duration() {
        return stage.warn() + Math.round((END - 2 - BACK) / creep);
    }

    private float cometX(int lane, int i, int t) {
        float u = (offset[lane] + i * SPAN / PER_LANE + (t - stage.warn()) * pace[lane]) % SPAN;
        if (u < 0) u += SPAN;
        return u - SPAN / 2;
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        float front = wallAt(t);
        hits.add(new Hit.Rect(0, front - 10, HALF + 2, 10, 0, 0, 4));
        for (int lane = 0; lane < LANES; lane++) {
            float z = FIRST + lane * SPACING;
            for (int i = 0; i < PER_LANE; i++) {
                hits.add(new Hit.Circle(cometX(lane, i, t), z, 0.85f * Math.min(1.15f, stage.size()), 0, 2.2f));
            }
        }
        return hits;
    }

    @Override
    protected void show(int t, Frame f) {
        float appear = smooth(t / 20f);
        for (int lane = 0; lane < LANES; lane++) {
            float z = FIRST + lane * SPACING;
            for (int i = 0; i < PER_LANE; i++) {
                float x = cometX(lane, i, Math.max(t, stage.warn()));
                // They fade in and out at the two ends of the road
                float edge = Math.max(0.05f, smooth((SPAN / 2 - Math.abs(x)) / 2.5f));
                f.bone(comets[lane][i]).at(x, 1f + 0.12f * sin(t * 0.3 + lane + i) + (1 - appear) * 7, z)
                        .rotY(pace[lane] > 0 ? Lunar.PI / 2 : -Lunar.PI / 2).rotZ(t * 0.2).scale(edge);
                if (t >= stage.warn() && t % 3 == 0 && Math.abs(x) < 8) f.particle("SNOWFLAKE", x, 1, z, 3, 0.3f);
            }
            if (t >= stage.warn() && t % 14 == lane * 2) f.sound("entity.breeze.shoot", cometX(lane, 0, t), 1, z, 0.8f, 1.6f);
        }
        for (Bone kerb : kerbs) f.bone(kerb).at(0, 0, 0).scale(1, appear, 1);
        float open = smooth((t - stage.warn()) / 8f);
        if (open < 1) f.bone(gate).at(0, -1.4f * open, 1.3f).scale(1, appear, 1);
        else f.bone(gate).hide();
        if (t == stage.warn()) f.sound("block.iron_door.open", 0, 1, 1.3f, 3f, 0.6f);
        f.bone(goal).at(0, 0, 0).scale(1, appear, 1);
        float front = wallAt(t);
        f.bone(wall).at(0, 0, front).scale(1, appear * (1 + 0.12f * sin(t * 0.25)), 1);
        if (t % 3 == 0 && t >= stage.warn()) {
            for (int i = 0; i < 8; i++) f.particle("WITCH", -HALF + stage.random.nextFloat() * HALF * 2, 1, front, 2, 0.3f);
        }
        if (t % 20 == 0 && t >= stage.warn()) f.sound("block.respawn_anchor.deplete", 0, 1, front, 1.5f, 0.6f);
        if (t == 2) {
            f.notice("Cross the comet road before the nova takes you", Lunar.VIOLET);
            f.sound("block.beacon.activate", 0, 3, 5, 3f, 0.8f);
        }
    }

    @Override
    public Coach coach(int t, Actor me) {
        if (t >= duration()) return Coach.NONE;
        // Aim for the next strip of clear road beyond where you are
        float wish = me.pos.z;
        if (wallAt(t) + 4 > me.pos.z || t % 40 < 30) {
            for (int lane = 0; lane <= LANES; lane++) {
                float strip = FIRST + (lane - 0.5f) * SPACING;
                if (strip > me.pos.z + 0.4f) {
                    wish = strip;
                    break;
                }
                wish = END - 2;
            }
        }
        return Lunar.plan(this::at, t, me, leash(t), me.pos.x, wish, "Across, through the gaps");
    }

    @Override
    protected int warningColour() {
        return Lunar.VIOLET;
    }
}
