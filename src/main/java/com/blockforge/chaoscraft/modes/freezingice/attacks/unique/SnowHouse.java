package com.blockforge.chaoscraft.modes.freezingice.attacks.unique;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.freezingice.attacks.display.FrostJob;

import java.util.ArrayList;
import java.util.List;

import static com.blockforge.chaoscraft.modes.freezingice.attacks.display.IceShapes.*;

/**
 * A white-out is on its way. Every snow brick gathered flies to the plot and adds a course to the igloo;
 * it keeps the storm off only once it is finished and everyone is inside, while giant snowballs cross the ice.
 */
public class SnowHouse extends FrostJob {
    private static final float DOME = 2.6f;

    private int count, gathered;
    private float ix, iz, door;
    private Tasks.Pickups bricks;
    private Bone[] loose, courses;
    private Bone plot, roller, lamp;
    /** x, z, heading, the tick it passes */
    private final List<float[]> rolls = new ArrayList<>();
    private final List<int[]> taken = new ArrayList<>();

    @Override
    protected void make() {
        count = Math.round(stage.option("bricks"));
        float turn = (float) (stage.random.nextDouble() * Math.PI * 2);
        ix = sin(turn) * 5.5f;
        iz = cos(turn) * 5.5f;
        door = heading(-ix, -iz);
        bricks = new Tasks.Pickups();
        loose = new Bone[count];
        for (int i = 0; i < count; i++) {
            float a = turn + 0.7f + (float) (i * (Math.PI * 2 - 1.4) / Math.max(1, count - 1));
            float r = 7.5f + stage.random.nextFloat() * 3.5f;
            bricks.add(sin(a) * r, cos(a) * r);
            Bone brick = loose[i] = bone();
            box(brick, "snow_block", 0, 0, 0, 0.85f, 0.5f, 0.5f);
            box(brick, "powder_snow", 0, 0.33f, 0, 0.6f, 0.18f, 0.34f);
        }
        // The dome, cube by cube from the ground up, leaving a doorway facing where you came from
        List<float[]> cubes = new ArrayList<>();
        for (int ring = 0; ring < 5; ring++) {
            double lift = ring * 0.34;
            float r = (float) (DOME * Math.cos(lift)), y = (float) (DOME * 0.95 * Math.sin(lift)) + 0.3f;
            int around = Math.max(6, Math.round(r * 5.2f));
            for (int k = 0; k < around; k++) {
                double a = Math.PI * 2 * (k + ring * 0.5) / around;
                if (ring < 3 && Math.abs(wrap(a - door)) < 0.5) continue;
                cubes.add(new float[]{sin(a) * r, y, cos(a) * r, (float) a, (float) lift});
            }
        }
        cubes.add(new float[]{0, DOME * 0.98f + 0.3f, 0, 0, 0});
        courses = new Bone[count];
        for (int i = 0; i < count; i++) courses[i] = bone();
        for (int i = 0; i < cubes.size(); i++) {
            float[] c = cubes.get(i);
            box(courses[i * count / cubes.size()], i % 3 == 0 ? "powder_snow" : "snow_block", c[0], c[1], c[2], 1.2f, 0.78f, 0.5f)
                    .rotX(c[4]).rotY(c[3]);
        }
        plot = bone();
        ring(plot, "packed_ice", DOME, 22, 0.3f, 0.1f, 0.08f);
        lamp = bone();
        box(lamp, "soul_lantern", 0, 0.3f, 0, 0.5f, 0.6f, 0.5f).glow(0x66DDFF);
        roller = bone();
        orb(roller, "snow_block", 0, 0, 0, 0.95f);
        box(roller, "powder_snow", 0, 0, 0, 1.6f, 1.6f, 1.6f).rotY(0.5).rotX(0.4);
    }

    @Override
    protected int window() {
        return Math.round((140 + count * 38) * Math.max(1, stage.speed()));
    }

    @Override
    protected String task() {
        return "Gather the snow bricks, then everyone into the igloo before the white-out";
    }

    @Override
    protected float yardRadius() {
        return 14;
    }

    @Override
    protected List<Hit> hazards(int t) {
        List<Hit> zones = new ArrayList<>();
        for (float[] roll : rolls) {
            float at = (t - roll[3]) * 0.55f;
            if (at < -9 || at > 9) continue;
            zones.add(new Hit.Circle(roll[0] + sin(roll[2]) * at, roll[1] + cos(roll[2]) * at, 0.9f, 0, 1.8f));
        }
        return zones;
    }

    @Override
    protected void work(int t, Frame f) {
        int gap = Math.max(30, Math.round(stage.option("roll-gap") / stage.speed()));
        if (t >= stage.warn() && (t - stage.warn()) % gap == 0) {
            Actor prey = ColdKit.coldest(stage);
            float a = (float) (stage.random.nextDouble() * Math.PI * 2);
            rolls.add(new float[]{prey.pos.x, prey.pos.z, a, t + 44});
            replan();
        }
        int got = bricks.take(stage.actors);
        if (got >= 0) {
            gathered++;
            taken.add(new int[]{got, t});
            f.sound("block.snow.place", bricks.x(got), 0.5f, bricks.z(got), 3f, 0.8f + gathered * 0.08f);
            f.particle("ITEM_SNOWBALL", bricks.x(got), 0.6f, bricks.z(got), 14, 0.3f);
        }
    }

    private boolean inside(Actor actor) {
        return actor.distanceXZ(ix, iz) <= 1.9f;
    }

    @Override
    protected boolean done() {
        if (gathered < count) return false;
        for (Actor actor : stage.actors) if (!inside(actor)) return false;
        return true;
    }

    @Override
    protected void succeed(Frame f) {
        super.succeed(f);
        for (Actor actor : stage.actors) ColdKit.warm(f, actor, 20);
        f.sound("item.elytra.flying", ix, 3, iz, 4f, 0.7f);
    }

    @Override
    protected void pose(int t, Frame f) {
        f.bone(plot).at(ix, 0, iz);
        for (int i = 0; i < count; i++) {
            Frame.State brick = f.bone(loose[i]);
            Frame.State course = f.bone(courses[i]);
            if (!bricks.taken(i)) {
                brick.at(bricks.x(i), 0.5f + 0.15f * sin(t * 0.2 + i), bricks.z(i)).rotY(t * 0.06 + i);
                if (t % 10 == 0 && !succeeded()) f.particle("END_ROD", bricks.x(i), 1.4f, bricks.z(i), 2, 0.15f);
            } else brick.hide();
            if (i >= gathered) course.hide();
            else {
                float up = smooth((t - taken.get(i)[1]) / 12f);
                course.at(ix, -1.4f * (1 - up), iz);
            }
        }
        // The brick just taken flies home
        if (!taken.isEmpty()) {
            int[] last = taken.getLast();
            float u = (t - last[1]) / 12f;
            if (u < 1) {
                f.bone(loose[last[0]]).visible = true;
                f.bone(loose[last[0]]).at(lerp(bricks.x(last[0]), ix, u), 0.5f + sin(u * Math.PI) * 4, lerp(bricks.z(last[0]), iz, u))
                        .rotY(u * 7);
            }
        }
        Frame.State light = f.bone(lamp).at(ix, 0, iz);
        if (gathered < count) light.hide();
        else if (t % 6 == 0 && !succeeded()) f.dust(0x66FF99, ix, 3.6f, iz, 8, 0.4f, 1.6f);

        float[] roll = null;
        for (float[] r : rolls) {
            float at = (t - r[3]) * 0.55f;
            if (at >= -13 && at <= 11) roll = r;
        }
        if (roll == null || succeeded()) f.bone(roller).hide();
        else {
            float at = (t - roll[3]) * 0.55f;
            float rx = roll[0] + sin(roll[2]) * at, rz = roll[1] + cos(roll[2]) * at;
            f.bone(roller).at(rx, 0.95f, rz).rotY(roll[2]).rotX(at * 1.1);
            if (t % 2 == 0) frost(f, rx, 0.3f, rz, 8, 0.6f);
            if (t % 10 == 0) f.sound("block.snow.place", rx, 1, rz, 3f, 0.5f);
        }
        if (succeeded()) {
            // The white-out goes by outside
            for (int k = 0; k < 6; k++) {
                float[] at = around(k, 6, 7, t * 0.15f);
                frost(f, at[0], 1.5f, at[1], 20, 2);
                f.particle("CLOUD", at[0], 1, at[1], 3, 1);
            }
        } else if (t % 5 == 0) {
            float near = urgency();
            frost(f, sin(t * 0.11) * 9, 4, cos(t * 0.11) * 9, 6 + Math.round(near * 30), 3);
        }
    }

    @Override
    protected Coach wish(int t, Actor me) {
        if (gathered < count) return bricks.coach(me, "Gather the snow bricks");
        int k = ColdKit.index(stage, me);
        return Coach.run(ix + sin(k * 2.2) * 0.8f * Math.min(1, k), iz + cos(k * 2.2) * 0.8f * Math.min(1, k), "Into the igloo");
    }
}
