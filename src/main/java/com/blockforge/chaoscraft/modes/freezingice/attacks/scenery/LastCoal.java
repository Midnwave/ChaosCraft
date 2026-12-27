package com.blockforge.chaoscraft.modes.freezingice.attacks.scenery;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.freezingice.attacks.display.FrostJob;

import java.util.ArrayList;
import java.util.List;

import static com.blockforge.chaoscraft.modes.freezingice.attacks.display.IceShapes.*;

/**
 * Carry living coals from the forge to the dead beacon across the valley while walls of packed snow
 * march down it from the beacon end. Each wall has one door.
 */
public class LastCoal extends FrostJob {
    private static final float ENDS = 9.6f, DOOR = 3.4f, SPAN = 14;
    private static final int PANELS = 14;

    private static final class Wall {
        int start;
        float door;
    }

    private int coals, gap;
    private float axis, march;
    private Tasks.Carry[] carries;
    private final List<Wall> walls = new ArrayList<>();
    private Bone forge, beacon, lamp, ember;
    private final Bone[][] panels = new Bone[3][PANELS];

    @Override
    protected void make() {
        coals = Math.round(stage.option("coals"));
        gap = Math.max(60, Math.round(stage.option("wall-gap") / stage.speed()));
        march = 0.15f * clamp(stage.speed(), 0.75f, 1.25f);
        axis = (float) (stage.random.nextDouble() * Math.PI * 2);
        carries = new Tasks.Carry[coals];
        for (int i = 0; i < coals; i++) {
            carries[i] = new Tasks.Carry(-sin(axis) * ENDS, -cos(axis) * ENDS, sin(axis) * ENDS, cos(axis) * ENDS);
        }

        forge = bone();
        box(forge, "deepslate_bricks", 0, 0.6f, -0.9f, 3.0f, 1.2f, 1.4f);
        box(forge, "blast_furnace", 0, 1.8f, -1.1f, 1.2f, 1.2f, 1.0f);
        box(forge, "bricks", 0, 3.2f, -1.2f, 0.8f, 1.8f, 0.8f);
        box(forge, "iron_block", 1.4f, 0.5f, 0.3f, 0.9f, 0.35f, 0.5f);
        box(forge, "iron_block", 1.4f, 0.18f, 0.3f, 0.45f, 0.35f, 0.3f);
        box(forge, "magma_block", -1.1f, 1.3f, -0.6f, 0.6f, 0.2f, 0.6f).glow(0xFF7700);

        beacon = bone();
        for (int side = -1; side <= 1; side += 2) {
            for (int end = -1; end <= 1; end += 2) {
                beam(beacon, "spruce_log", side * 1.5f, 0, 1.2f + end * 1.5f, side * 0.7f, 5.0f, 1.2f + end * 0.7f, 0.34f);
            }
        }
        box(beacon, "spruce_planks", 0, 5.1f, 1.2f, 2.2f, 0.3f, 2.2f);
        ring(beacon, "iron_block", 1.0f, 12, 0.2f, 0.5f, 5.5f);
        for (var part : beacon.parts) if (part.center.y == 5.5f) part.center.z += 1.2f;
        for (int i = 0; i < 6; i++) icicle(beacon, sin(i * 1.05) * 0.9f, 4.9f, 1.2f + cos(i * 1.05) * 0.9f, 1.0f, 0.24f);

        lamp = bone();
        box(lamp, "shroomlight", 0, 0, 0, 0.8f, 0.8f, 0.8f).rotY(0.5).glow(0xFF9900);
        box(lamp, "orange_stained_glass", 0, 0.5f, 0, 1.2f, 1.6f, 1.2f).rotY(1.0).glow(0xFF9900);
        box(lamp, "yellow_stained_glass", 0, 1.4f, 0, 0.6f, 1.4f, 0.6f).rotY(0.3);

        ember = bone();
        box(ember, "magma_block", 0, 0, 0, 0.5f, 0.5f, 0.5f).rotY(0.7).rotX(0.5).glow(0xFF6600);

        for (Bone[] wall : panels) {
            for (int i = 0; i < PANELS; i++) {
                Bone panel = wall[i] = bone();
                box(panel, "snow_block", 0, 0.7f, 0, 1.9f, 1.4f, 0.8f);
                box(panel, "packed_ice", 0, 1.8f, 0, 1.7f, 0.9f, 0.6f);
                box(panel, "powder_snow", 0, 2.4f, 0.05f, 1.2f, 0.45f, 0.5f);
                spike(panel, 0.4f, 2.5f, 0, 0.7f, 0.25f);
            }
        }
    }

    @Override
    protected int window() {
        // Legs do not speed up with the difficulty, so the job clock must not shrink far
        return Math.round((coals * 220 + 160) * Math.max(1, stage.speed() / 1.15f));
    }

    @Override
    protected String task() {
        return "Carry the coals to the beacon. Go through the doors";
    }

    @Override
    protected float yardRadius() {
        return 13;
    }

    /** A spot in the valley: so far along from forge to beacon, and so far to one side. */
    private float[] at(float along, float across) {
        return new float[]{sin(axis) * along + cos(axis) * across, cos(axis) * along - sin(axis) * across};
    }

    private float front(Wall wall, int t) {
        return SPAN - (t - wall.start) * march;
    }

    @Override
    protected List<Hit> hazards(int t) {
        List<Hit> zones = new ArrayList<>();
        for (Wall wall : walls) {
            float along = front(wall, t);
            if (t < wall.start || Math.abs(along) > SPAN) continue;
            float[] a = at(along, -13.5f), b = at(along, wall.door - DOOR / 2);
            float[] c = at(along, wall.door + DOOR / 2), d = at(along, 13.5f);
            zones.add(new Hit.Lane(a[0], a[1], b[0], b[1], 0.8f, 0, 3));
            zones.add(new Hit.Lane(c[0], c[1], d[0], d[1], 0.8f, 0, 3));
        }
        return zones;
    }

    private Tasks.Carry current() {
        for (Tasks.Carry coal : carries) if (!coal.delivered()) return coal;
        return null;
    }

    @Override
    protected void work(int t, Frame f) {
        Tasks.Carry coal = current();
        if (coal != null) {
            boolean held = coal.held();
            coal.update(stage.actors);
            if (!held && coal.held()) f.sound("item.firecharge.use", coal.x(), 1, coal.z(), 3f, 1.4f);
            if (coal.delivered()) {
                f.sound("block.respawn_anchor.charge", coal.goalX(), 4, coal.goalZ(), 4f, 1.2f);
                f.particle("FLAME", coal.goalX(), 3, coal.goalZ(), 60, 1.2f);
            }
        }
        // Built a moment before they move, so their outlines show in time
        if (t >= stage.warn() - 20 && Math.floorMod(t - stage.warn() + 20, gap) == 0) {
            Wall wall = new Wall();
            wall.start = t + 30;
            float last = walls.isEmpty() ? 0 : walls.get(walls.size() - 1).door;
            wall.door = clamp(last + (stage.random.nextBoolean() ? 1 : -1) * (2.5f + stage.random.nextFloat() * 3), -6, 6);
            walls.add(wall);
            replan();
        }
    }

    @Override
    protected boolean done() {
        return current() == null;
    }

    @Override
    protected void pose(int t, Frame f) {
        float rise = smooth(t / 24f);
        float[] from = at(-ENDS - 0.6f, 0), to = at(ENDS, 0);
        f.bone(forge).at(from[0], -4 * (1 - rise), from[1]).rotY(axis);
        f.bone(beacon).at(to[0], -7 * (1 - rise), to[1]).rotY(axis);
        float[] top = at(ENDS + 1.2f, 0);
        int lit = 0;
        for (Tasks.Carry coal : carries) if (coal.delivered()) lit++;
        Frame.State flame = f.bone(lamp).at(top[0], 5.8f, top[1]).rotY(t * 0.2);
        if (lit == 0) flame.hide();
        else flame.scale(0.5f + lit / (float) coals + (succeeded() ? 0.6f : 0));
        if (lit > 0 && t % 3 == 0) f.particle("FLAME", top[0], 6.6f, top[1], 6 + lit * 6, 0.5f);
        if (t % 4 == 0) {
            f.particle("LAVA", from[0], 1.6f, from[1], 1, 0.3f);
            f.particle("LARGE_SMOKE", from[0] - sin(axis) * 1.2f, 4.4f, from[1] - cos(axis) * 1.2f, 2, 0.2f);
        }

        Tasks.Carry coal = current();
        Frame.State block = f.bone(ember);
        if (coal == null) block.hide();
        else {
            float y = coal.held() ? 2.4f : 1.5f + 0.15f * sin(t * 0.25);
            block.at(coal.x(), y, coal.z()).rotY(t * 0.2);
            f.prop("coal", "item:fire_charge", coal.x(), y + 0.45f, coal.z(), t * 0.2f, 1.6f);
            if (t % 2 == 0) f.particle("FLAME", coal.x(), y, coal.z(), 3, 0.15f);
            if (!coal.held() && t % 5 == 0) dustRing(f, coal.x(), coal.z(), 1.2f, 0xFF9933, 14);
            if (t % 8 == 0) f.particle("END_ROD", coal.goalX(), 2, coal.goalZ(), 4, 0.5f);
        }

        for (Bone[] wall : panels) for (Bone panel : wall) f.bone(panel).hide();
        int used = 0;
        for (Wall wall : walls) {
            float along = t < wall.start ? SPAN : front(wall, t);
            if (succeeded() || Math.abs(along) > SPAN || t < wall.start - 30 || used >= panels.length) continue;
            Bone[] row = panels[used++];
            float up = smooth((t - wall.start + 30) / 24f);
            for (int i = 0; i < PANELS; i++) {
                float across = -12.6f + i * 1.94f;
                if (Math.abs(across - wall.door) < DOOR / 2 + 0.85f) continue;
                float[] p = at(along, across);
                if (length(p[0], p[1]) > 15) continue;
                Frame.State panel = f.bone(row[i]).at(p[0], -3 * (1 - up), p[1]).rotY(axis);
                panel.visible = true;
                if ((t + i) % 6 == 0) f.particle("CLOUD", p[0], 0.5f, p[1], 3, 0.6f);
            }
            float[] way = at(along, wall.door);
            if (t % 4 == 0) f.particle("END_ROD", way[0], 1.5f, way[1], 4, 0.6f);
            if (t == wall.start - 30) f.sound("entity.ravager.roar", way[0], 3, way[1], 4f, 0.4f);
            if (t % 12 == 0 && t >= wall.start) f.sound("block.snow.break", way[0], 1, way[1], 4f, 0.5f);
        }
        if (t % 4 == 0) frost(f, cos(axis) * 10 * sin(t * 0.03), 3, -sin(axis) * 10 * sin(t * 0.03), 14, 4);
        if (t % 40 == 0 && !succeeded()) chill(f, 1, 0, 0, 13);
    }

    @Override
    protected Coach wish(int t, Actor me) {
        Tasks.Carry coal = current();
        if (coal == null) return Coach.NONE;
        Coach job = coal.coach(me, "Take the coal", "Bring it to the beacon");
        if (job.x() == null) return job;
        float along = sin(axis) * me.pos.x + cos(axis) * me.pos.z;
        float across = cos(axis) * me.pos.x - sin(axis) * me.pos.z;
        float goal = sin(axis) * job.x() + cos(axis) * job.z();
        // The wall that matters is the nearest one coming at you, or standing between you and the job
        Wall next = null;
        float front = 0;
        boolean onward = true;
        for (Wall wall : walls) {
            float at = t < wall.start ? SPAN : front(wall, t);
            if (Math.abs(at) > SPAN) continue;
            boolean coming = goal > along - 1 && at > along - 1 && at - along < 9;
            boolean between = goal < along && goal < at && at < along + 1;
            if ((coming || between) && (next == null || Math.abs(at - along) < Math.abs(front - along))) {
                next = wall;
                front = at;
                onward = coming;
            }
        }
        if (next == null) return job;
        float[] spot;
        if (Math.abs(across - next.door) < 0.6f) {
            // Lined up: go straight through
            spot = at(onward ? front + 2.5f : front - 2.5f, next.door);
        } else {
            spot = at(onward ? Math.min(along, front - 3) : Math.max(along, front + 2.2f), next.door);
        }
        return Coach.run(spot[0], spot[1], "Get to the door");
    }
}