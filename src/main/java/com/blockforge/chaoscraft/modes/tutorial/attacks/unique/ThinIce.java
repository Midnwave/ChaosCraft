package com.blockforge.chaoscraft.modes.tutorial.attacks.unique;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

/**
 * The lesson on Freezing Ice's cold: a practice rink of thin ice. Any tile you dwell on cracks and
 * gives way, so keep gliding, and hop the snow banks that slide across. Gold stars keep you light.
 */
class ThinIce extends DodgeScript {
    private static final int SIDE = 7;
    private static final float CELL = 2.2f;
    private static final float HALF = SIDE * CELL / 2;
    private static final float FAR = 11f;

    private final float[] wear = new float[SIDE * SIDE];
    private final int[] broken = new int[SIDE * SIDE];
    private Bone[] ice, cracks, holes;
    private Bone[] banks;
    private Bone fish;
    /** Each snow bank: start tick, axis (0 = moving along x) and direction. */
    private final List<int[]> walls = new ArrayList<>();
    private int give, length, stars;
    private float wallSpeed, fishX, fishZ;
    private int fishUntil = -1;

    @Override
    protected void build() {
        rail(Fence.box(0, 0, HALF, HALF));
        give = Math.max(30, Math.round(stage.option("break-ticks") / stage.speed()));
        length = Math.round(stage.option("rink-ticks"));
        wallSpeed = 0.28f * Math.max(0.9f, Math.min(1.4f, stage.speed()));
        int every = Math.max(84, Math.round(stage.option("bank-gap") / stage.speed()));
        for (int at = stage.warn() + 40; at < stage.warn() + length - 60; at += every) {
            walls.add(new int[]{at, stage.random.nextInt(2), stage.random.nextBoolean() ? 1 : -1});
        }
        ice = new Bone[SIDE * SIDE];
        cracks = new Bone[SIDE * SIDE];
        holes = new Bone[SIDE * SIDE];
        for (int i = 0; i < SIDE * SIDE; i++) {
            ice[i] = bone().add(School.box(i % 2 == 0 ? "packed_ice" : "blue_ice", 0, 0.03f, 0, CELL - 0.08f, 0.06f,
                    CELL - 0.08f));
            cracks[i] = bone();
            double turn = stage.random.nextDouble() * Math.PI;
            cracks[i].add(School.box("white_concrete", 0, 0.07f, 0, CELL * 0.85f, 0.02f, 0.08f).rotY(turn));
            cracks[i].add(School.box("white_concrete", 0.2f, 0.072f, 0, CELL * 0.6f, 0.02f, 0.06f).rotY(turn + 1.2));
            holes[i] = bone().add(School.box("blue_concrete", 0, 0.02f, 0, CELL - 0.2f, 0.04f, CELL - 0.2f));
        }
        banks = new Bone[2];
        for (int w = 0; w < banks.length; w++) {
            banks[w] = bone();
            for (int k = -3; k <= 3; k++) {
                banks[w].add(School.box("snow_block", 0, 0.25f, k * 2.2f, 0.6f, 0.5f, 2.2f));
                banks[w].add(School.box("powder_snow", 0, 0.52f, k * 2.2f, 0.4f, 0.1f, 1.4f));
            }
        }
        fish = bone();
        fish.add(School.box("gold_block", 0, 0, 0, 0.3f, 0.45f, 0.8f));
        fish.add(School.box("gold_block", 0, 0, -0.55f, 0.1f, 0.6f, 0.3f));
        fish.add(School.box("black_concrete", 0, 0.1f, 0.28f, 0.34f, 0.1f, 0.1f));
    }

    @Override
    public Fence fence(int t) {
        return Fence.box(0, 0, HALF, HALF);
    }

    @Override
    public int duration() {
        return stage.warn() + length + 36;
    }

    private static int tile(float x, float z) {
        int i = Math.max(0, Math.min(SIDE - 1, (int) Math.floor((x + HALF) / CELL)));
        int j = Math.max(0, Math.min(SIDE - 1, (int) Math.floor((z + HALF) / CELL)));
        return i * SIDE + j;
    }

    private static float cx(int tile) {
        return (tile / SIDE + 0.5f) * CELL - HALF;
    }

    private static float cz(int tile) {
        return (tile % SIDE + 0.5f) * CELL - HALF;
    }

    /** The zone of one snow bank during tick t, or null when it is not on the rink. */
    private Hit bank(int[] wall, int t) {
        float run = (t - wall[0]) * wallSpeed;
        if (run < 0 || run > FAR * 2) return null;
        float at = wall[2] * (run - FAR);
        return wall[1] == 0 ? new Hit.Lane(at, -HALF, at, HALF, 0.6f, 0, 0.55f)
                : new Hit.Lane(-HALF, at, HALF, at, 0.6f, 0, 0.55f);
    }

    @Override
    protected void frame(int t, Frame f) {
        float down = 6 * (1 - smooth(t / 18f));
        boolean live = t >= stage.warn() && t < stage.warn() + length;
        if (t == 4) f.notice("Lesson: cold. Never stand still on thin ice", 0x80D0FF);

        float[] weight = new float[SIDE * SIDE];
        if (live) {
            for (Actor actor : stage.actors) {
                if (actor.air > 0.4f) continue;
                int on = tile(actor.pos.x, actor.pos.z);
                weight[on] = Math.max(weight[on], 1 / (1 + 0.1f * stage.stacks(actor)));
            }
        }
        for (int i = 0; i < SIDE * SIDE; i++) {
            float x = cx(i);
            float z = cz(i);
            if (broken[i] > 0 && t >= broken[i]) broken[i] = 0;
            if (broken[i] == 0) {
                if (weight[i] > 0) wear[i] += weight[i];
                else wear[i] = Math.max(0, wear[i] - 0.5f);
                if (wear[i] >= give) {
                    broken[i] = t + 60;
                    wear[i] = 0;
                    f.sound("block.glass.break", x, 0.5f, z, 2f, 0.6f);
                    f.particle("SPLASH", x, 0.4f, z, 40, 0.8f);
                }
            }
            if (broken[i] > 0 && live) {
                f.bone(ice[i]).hide();
                f.bone(cracks[i]).hide();
                f.bone(holes[i]).at(x, -down, z);
                f.hit(new Hit.Rect(x, z, CELL / 2 - 0.45f, CELL / 2 - 0.45f, 0, 0, 0.6f));
            } else {
                f.bone(holes[i]).hide();
                f.bone(ice[i]).at(x, -down, z);
                if (wear[i] >= give * 0.45f) {
                    f.bone(cracks[i]).at(x, -down, z);
                    if (t % 6 == 0) f.sound("block.glass.step", x, 0.5f, z, 1.5f, 0.6f);
                } else {
                    f.bone(cracks[i]).hide();
                }
            }
        }

        for (Bone bank : banks) f.bone(bank).hide();
        for (int i = 0; i < walls.size(); i++) {
            int[] wall = walls.get(i);
            Hit now = live ? bank(wall, t) : null;
            float yaw = wall[1] == 0 ? 0 : (float) (Math.PI / 2);
            if (now != null) {
                f.hit(now);
                float at = wall[2] * ((t - wall[0]) * wallSpeed - FAR);
                Frame.State state = f.bone(banks[i % banks.length]);
                state.visible = true;
                state.at(wall[1] == 0 ? at : 0, 0, wall[1] == 0 ? 0 : at).rotY(yaw);
                if (t % 4 == 0) f.particle("SNOWFLAKE", wall[1] == 0 ? at : 0, 0.7f, wall[1] == 0 ? 0 : at, 14, 3f);
            }
            if (t >= wall[0] - 30 && t < wall[0] && t % 4 == 0) {
                float at = -wall[2] * HALF;
                f.warn(wall[1] == 0 ? new Hit.Lane(at, -HALF, at, HALF, 0.6f, 0, 0.55f)
                        : new Hit.Lane(-HALF, at, HALF, at, 0.6f, 0, 0.55f), 0xC0E8FF);
            }
            if (t == wall[0]) f.sound("block.snow.break", 0, 1, 0, 4f, 0.5f);
        }

        // A golden fish pops up in a far corner now and then: a star for whoever fetches it
        if (live && (t - stage.warn()) % 150 == 70 && stars < 2) {
            fishX = stage.random.nextBoolean() ? 5.5f : -5.5f;
            fishZ = stage.random.nextBoolean() ? 5.5f : -5.5f;
            fishUntil = t + 100;
        }
        boolean swimming = t < fishUntil && live;
        if (swimming) {
            for (Actor actor : stage.actors) {
                if (actor.distanceXZ(fishX, fishZ) <= 1.1f) {
                    LessonJob.star(f, actor);
                    stars++;
                    fishUntil = -1;
                    swimming = false;
                    break;
                }
            }
        }
        if (swimming) f.bone(fish).at(fishX, 0.8f + sin(t * 0.25) * 0.25f, fishZ).rotY(t * 0.1);
        else f.bone(fish).hide();

        if (t == stage.warn() + length) {
            f.notice("You kept moving. Frostbite hates that", 0x80FF80);
            f.sound("entity.player.levelup", 0, 1, 0, 1.5f, 1.4f);
        }
    }

    @Override
    public Coach coach(int t, Actor me) {
        float r = (float) Math.hypot(me.pos.x, me.pos.z);
        double phi = r < 0.5f ? 0 : Math.atan2(me.pos.x, me.pos.z);
        float tx = sin(phi + 0.6) * 5;
        float tz = cos(phi + 0.6) * 5;
        boolean jump = false;
        for (int[] wall : walls) {
            if (t < wall[0] - 2 || bank(wall, t + 8) == null && bank(wall, t) == null) continue;
            float along = wall[1] == 0 ? me.pos.x : me.pos.z;
            float at = wall[2] * ((t - wall[0]) * wallSpeed - FAR);
            float ahead = (along - at) * wall[2];
            if (ahead < -0.9f || ahead > 4) continue;
            // Meet it head on, so it is past in a moment
            float back = along - wall[2] * 2;
            tx = wall[1] == 0 ? back : me.pos.x;
            tz = wall[1] == 0 ? me.pos.z : back;
            jump = ahead < 2.1f && ahead > 0 && me.air <= 0.001f;
        }
        Coach go = Coach.run(tx, tz, "Keep gliding");
        return jump ? go.andJump() : go;
    }
}
