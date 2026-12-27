package com.blockforge.chaoscraft.modes.tutorial.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

/**
 * Archery targets pop up round the yard: punch every one before the whistle, while logs roll across it
 * for you to jump over.
 */
class TargetPractice extends Lesson {
    private static final float YARD = 8f;

    private Bone[][] targets;
    private boolean[][] struck;
    private float[][][] spots;
    private Bone[] logs;
    private Bone buzzer;
    private int[] rolls, sides;
    private int rounds, each, length, rest;
    private float roll;
    private final List<float[]> popped = new ArrayList<>();
    private boolean cheered;

    @Override
    protected void build() {
        rounds = Math.round(stage.option("rounds"));
        each = Math.round(stage.option("targets"));
        length = beat(stage.option("round-ticks"), 100);
        rest = beat(30, 24);
        roll = Math.max(0.2f, 0.22f * stage.speed());
        float s = stage.size();

        targets = new Bone[rounds][each];
        struck = new boolean[rounds][each];
        spots = new float[rounds][each][];
        for (int r = 0; r < rounds; r++) {
            double turn = stage.random.nextDouble() * Math.PI * 2;
            for (int i = 0; i < each; i++) {
                double a = turn + Math.PI * 2 * i / each + stage.random.nextDouble() * 0.6 - 0.3;
                float far = 4f + stage.random.nextFloat() * 2;
                spots[r][i] = new float[]{sin(a) * far, cos(a) * far};
                Bone bone = bone();
                for (int k = -1; k <= 1; k += 2) {
                    bone.add(Props.beam("stripped_oak_log", k * 0.75f, 0, 0, 0, 1.7f, 0, 0.18f));
                }
                String[] rings = {"white_concrete", "black_concrete", "light_blue_concrete", "red_concrete", "gold_block"};
                for (int ring = 0; ring < rings.length; ring++) {
                    float wide = (1.5f - ring * 0.28f) * s;
                    for (int q = 0; q < 2; q++) {
                        bone.add(Props.box(rings[ring], 0, 1.6f, 0, wide * 0.92f, wide * 0.92f,
                                0.2f + ring * 0.05f + q * 0.004f).rotZ(Math.PI / 4 * q));
                    }
                }
                targets[r][i] = bone;
            }
        }
        int every = beat(48, 30);
        int count = Math.max(1, (duration() - stage.warn() - 40) / every);
        logs = new Bone[count];
        rolls = new int[count];
        sides = new int[count];
        for (int i = 0; i < count; i++) {
            rolls[i] = stage.warn() + i * every;
            sides[i] = stage.random.nextInt(4);
            Bone log = bone();
            float wide = YARD * 2;
            for (int q = 0; q < 2; q++) {
                log.add(Props.box("oak_log[axis=x]", 0, 0, 0, wide + q * 0.01f, 0.38f, 0.38f).rotX(Math.PI / 4 * q));
            }
            for (int k = -2; k <= 2; k++) {
                log.add(Props.box("stripped_oak_log[axis=x]", k * wide / 5, 0, 0, 0.25f, 0.46f, 0.46f).rotX(Math.PI / 8));
            }
            logs[i] = log;
        }
        buzzer = bone();
        for (int ix = -4; ix < 4; ix++) {
            for (int iz = -4; iz < 4; iz++) {
                float x = (ix + 0.5f) * 2;
                float z = (iz + 0.5f) * 2;
                if (Math.hypot(x, z) > YARD + 0.5f) continue;
                buzzer.add(Props.box((ix + iz & 1) == 0 ? "red_concrete" : "red_wool", x, 0.08f, z, 1.9f, 0.14f, 1.9f));
            }
        }
        rail(fence(0));
    }

    @Override
    public Fence fence(int t) {
        return Fence.circle(0, 0, YARD);
    }

    private int start(int r) {
        return Math.max(4, stage.warn() - 30) + r * (length + rest);
    }

    private int whistle(int r) {
        return start(r) + length;
    }

    private int round(int t) {
        int r = 0;
        while (r < rounds - 1 && t >= start(r + 1)) r++;
        return r;
    }

    private boolean cleared(int r) {
        for (boolean hit : struck[r]) {
            if (!hit) return false;
        }
        return true;
    }

    @Override
    public int duration() {
        return whistle(rounds - 1) + rest + 10;
    }

    private float along(int i, int t) {
        return YARD + 1.5f - (t - rolls[i]) * roll;
    }

    private boolean rolling(int i, int t) {
        return t >= rolls[i] && along(i, t) > -YARD - 1.5f;
    }

    private Hit.Lane logLane(int i, int t) {
        float a = (float) (Math.PI / 2 * sides[i]);
        float d = along(i, t);
        float x = sin(a) * d;
        float z = cos(a) * d;
        float wx = cos(a) * YARD;
        float wz = -sin(a) * YARD;
        return new Hit.Lane(x - wx, z - wz, x + wx, z + wz, 0.35f, 0, 0.5f);
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        for (int i = 0; i < logs.length; i++) {
            if (rolling(i, t)) hits.add(logLane(i, t));
        }
        for (int r = 0; r < rounds; r++) {
            if (!cleared(r) && t >= whistle(r) && t < whistle(r) + 3) hits.add(new Hit.Circle(0, 0, YARD + 3, 0, 4));
        }
        return hits;
    }

    @Override
    public void onStrike(String id, Actor by) {
        for (int r = 0; r < rounds; r++) {
            for (int i = 0; i < each; i++) {
                if (!id.equals("mark" + r + "_" + i) || struck[r][i]) continue;
                struck[r][i] = true;
                popped.add(spots[r][i]);
                if (cleared(r)) cheered = true;
                replan();
            }
        }
    }

    @Override
    protected void show(int t, Frame f) {
        for (int i = 0; i < logs.length; i++) {
            Frame.State state = f.bone(logs[i]);
            if (!rolling(i, t)) {
                state.hide();
                continue;
            }
            float a = (float) (Math.PI / 2 * sides[i]);
            float d = along(i, t);
            state.at(sin(a) * d, 0.24f, cos(a) * d).rotY(a).rotX(-(t - rolls[i]) * roll / 0.2f);
            if (t == rolls[i]) f.sound("block.wood.fall", sin(a) * d, 0, cos(a) * d, 3f, 0.6f);
            if ((t - rolls[i]) % 8 == 0) f.sound("block.wood.step", sin(a) * d, 0, cos(a) * d, 2f, 0.6f);
        }
        int now = round(t);
        for (int r = 0; r < rounds; r++) {
            for (int i = 0; i < each; i++) {
                Frame.State state = f.bone(targets[r][i]);
                if (r != now || t < start(r) || struck[r][i] || t >= whistle(r) + 10) {
                    state.hide();
                    continue;
                }
                float[] spot = spots[r][i];
                float up = smooth((t - start(r) - i * 3) / 8f);
                float yaw = (float) Math.atan2(-spot[0], -spot[1]);
                state.at(spot[0], -2.6f * (1 - up), spot[1]).rotY(yaw);
                if (t < whistle(r)) f.target("mark" + r + "_" + i, spot[0], 1.6f, spot[1], 0.8f);
                if (t == start(r) + i * 3) f.sound("entity.armor_stand.place", spot[0], 1, spot[1], 3f, 1.2f);
            }
        }
        if (!cleared(now) && t >= whistle(now) && t < whistle(now) + 10) f.bone(buzzer).at(0, 0, 0);
        else hide(f, buzzer);
        for (float[] spot : popped) {
            f.sound("entity.arrow.hit_player", spot[0], 1.6f, spot[1], 3f, 1f);
            f.particle("CRIT", spot[0], 1.6f, spot[1], 30, 0.5f);
            f.particle("FIREWORK", spot[0], 1.8f, spot[1], 15, 0.4f);
        }
        popped.clear();
        if (cheered) {
            cheered = false;
            f.sound("entity.player.levelup", 0, 1, 0, 2f, 1.4f);
            f.notice("All targets hit!", 0x60FF60);
        }
        if (t == start(now)) f.notice("Punch every target!", 0xFFD040);
        if (!cleared(now) && t >= start(now) && t < whistle(now)) {
            if ((whistle(now) - t) % 20 == 0) f.sound("block.note_block.hat", 0, 3, 0, 3f, t > whistle(now) - 60 ? 1.8f : 1f);
            if (t >= whistle(now) - 40 && t % 4 == 0) f.warn(new Hit.Circle(0, 0, YARD, 0, 4), MARK);
        }
        if (!cleared(now) && t == whistle(now)) {
            f.sound("item.goat_horn.sound.0", 0, 3, 0, 3f, 1f);
            f.sound("entity.generic.explode", 0, 1, 0, 2f, 1.2f);
            for (int k = 0; k < 24; k++) {
                double a = Math.PI * 2 * k / 24;
                f.particle("CLOUD", sin(a) * 5, 0.5f, cos(a) * 5, 8, 1f);
            }
        }
    }

    @Override
    public Coach coach(int t, Actor me) {
        int r = round(t);
        float[] goal = null;
        String id = null;
        if (t >= start(r) + 10 && t < whistle(r)) {
            double best = Double.MAX_VALUE;
            for (int i = 0; i < each; i++) {
                double away = me.distanceXZ(spots[r][i][0], spots[r][i][1]);
                if (!struck[r][i] && away < best) {
                    best = away;
                    goal = spots[r][i];
                    id = "mark" + r + "_" + i;
                }
            }
        }
        boolean near = goal != null && me.distanceXZ(goal[0], goal[1]) <= 2.6f;
        // Is a log about to be at the ankles, on the way or where we stand?
        boolean jump = false;
        float px = me.pos.x;
        float pz = me.pos.z;
        Actor probe = new Actor(me.id);
        for (int k = 0; k <= 2; k++) {
            if (goal != null && !near) {
                float dx = goal[0] - px;
                float dz = goal[1] - pz;
                float far = (float) Math.max(0.01, Math.hypot(dx, dz));
                px += dx / far * Sim.SPRINT;
                pz += dz / far * Sim.SPRINT;
            }
            probe.pos.set(px, 0, pz);
            for (int i = 0; i < logs.length; i++) {
                if (rolling(i, t + k) && HitMath.touches(logLane(i, t + k), null, probe, List.of())) jump = true;
            }
        }
        Coach coach = goal != null && !near ? Coach.run(goal[0], goal[1], "Run to a target")
                : new Coach(null, null, false, false, false, goal != null ? "Punch it!" : "Jump the logs");
        if (goal != null) coach = coach.striking(id);
        if (near) coach = coach.lookingAt(goal[0], goal[1]);
        if (jump && me.air <= 0.001f) coach = coach.andJump();
        return coach;
    }

    @Override
    public int immunityTicks() {
        return 14;
    }
}
