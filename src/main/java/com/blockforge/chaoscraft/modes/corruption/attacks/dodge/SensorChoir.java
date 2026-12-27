package com.blockforge.chaoscraft.modes.corruption.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;

/**
 * Great shriekers take turns screaming. The wave hunts by vibration: be dead still as it passes you.
 * Between songs, sculk mouths open under your feet, so move again.
 */
public class SensorChoir extends Planned {
    private static final float YARD = 8;
    private static final float AWAY = 11;
    private static final int WAVES = 3;

    private final Bone[] shriekers = new Bone[3];
    private final Bone[] mouths = new Bone[3];
    private Bone[][] rings;
    private final float[][] spot = new float[3][2];
    private final float[][] bite = new float[3][2];
    private int cycles, songs, gap, travel;
    private float speed;
    private int[][] singer;

    @Override
    protected void build() {
        cycles = Math.round(stage.option("cycles"));
        songs = Math.round(stage.option("songs"));
        speed = 0.4f * stage.speed();
        gap = Math.round(14 / speed * 0.5f) + 8;
        travel = Math.round((AWAY + YARD + 1.5f) / speed);
        singer = new int[cycles][songs];
        double turn = stage.random.nextDouble() * Math.PI * 2;
        for (int i = 0; i < 3; i++) {
            double a = turn + i * 2.094;
            spot[i][0] = sin(a) * AWAY;
            spot[i][1] = cos(a) * AWAY;
            Bone b = bone();
            b.add(Glitch.box("sculk", 0, 0.8f, 0, 2.2f, 1.6f, 2.2f));
            b.add(Glitch.box("sculk_shrieker", 0, 2.4f, 0, 2.2f, 1.6f, 2.2f));
            for (int k = 0; k < 4; k++) {
                double c = Math.PI / 2 * k + 0.78;
                b.add(Glitch.box("bone_block", sin(c) * 1.3f, 3.2f, cos(c) * 1.3f, 0.3f, 1.6f, 0.3f)
                        .rotX(cos(c) * 0.3).rotZ(-sin(c) * 0.3));
            }
            b.add(Glitch.box("sculk_sensor", 0, 3.4f, 0, 0.9f, 0.5f, 0.9f));
            shriekers[i] = b;
            mouths[i] = bone();
            Glitch.hoop(mouths[i], "sculk", 1.3f * stage.size(), 12, 0.6f, 0.07f);
            for (int k = 0; k < 10; k++) {
                double c = Math.PI / 5 * k;
                mouths[i].add(Glitch.box("bone_block", sin(c) * 1.25f * stage.size(), 0.3f,
                        cos(c) * 1.25f * stage.size(), 0.16f, 0.6f, 0.16f).rotY(c).rotX(-0.4));
            }
        }
        for (int c = 0; c < cycles; c++) {
            for (int s = 0; s < songs; s++) singer[c][s] = stage.random.nextInt(3);
        }
        rings = new Bone[WAVES][];
        for (int i = 0; i < WAVES; i++) rings[i] = wave("sculk_vein[down=true]", 30, 0.7f);
        yard(Fence.circle(0, 0, YARD));
    }

    private int charge() {
        return Math.max(18, stage.warn() - 8);
    }

    private int songLength() {
        return (songs - 1) * gap + travel;
    }

    private int cycle() {
        return charge() + songLength() + stage.warn() + 10;
    }

    private int emit(int c, int s) {
        return 6 + c * cycle() + charge() + s * gap;
    }

    @Override
    public int duration() {
        return 6 + cycles * cycle() + 6;
    }

    /** How far the wave from this song is from the point, before (positive) or past it. */
    private float ahead(int c, int s, int t, float x, float z) {
        float[] from = spot[singer[c][s]];
        return (float) Math.hypot(x - from[0], z - from[1]) - (t - emit(c, s)) * speed;
    }

    @Override
    protected void paint(int t, Frame f) {
        int since = t - 6;
        boolean on = since >= 0 && since / cycle() < cycles;
        int c = on ? since / cycle() : 0;
        int into = on ? since % cycle() : 0;
        float rise = smooth(t / 20f);
        for (int i = 0; i < 3; i++) {
            boolean sings = false;
            for (int s = 0; on && s < songs; s++) {
                sings |= singer[c][s] == i && t >= emit(c, s) - charge() && t < emit(c, s) + 8;
            }
            float shake = sings ? 0.12f * sin(t * 2.1) : 0;
            Glitch.pose(f, shriekers[i]).at(spot[i][0] + shake, -4 * (1 - rise), spot[i][1])
                    .scale(sings ? 1.15f + 0.05f * sin(t * 0.8) : 1);
            if (sings && t % 4 == 0) f.particle("SCULK_SOUL", spot[i][0], 4, spot[i][1], 8, 0.8f);
        }
        for (int i = 0; i < WAVES; i++) {
            float radius = 0;
            float[] from = spot[0];
            if (on && i < songs && t >= emit(c, i) && t < emit(c, i) + travel) {
                radius = (t - emit(c, i)) * speed;
                from = spot[singer[c][i]];
            }
            poseWave(f, rings[i], from[0], from[1], radius, 0);
        }
        for (int s = 0; on && s < songs; s++) {
            if (t == emit(c, s) - charge()) {
                f.sound("block.sculk_sensor.clicking", spot[singer[c][s]][0], 3, spot[singer[c][s]][1], 4f, 0.6f);
            }
            if (t == emit(c, s)) {
                f.sound("block.sculk_shrieker.shriek", spot[singer[c][s]][0], 3, spot[singer[c][s]][1], 4f, 0.8f);
                f.notice("HOLD STILL AS IT PASSES", Glitch.CYAN);
            }
            if (t < emit(c, s) || t >= emit(c, s) + travel) continue;
            for (Actor actor : stage.actors) {
                if (Math.abs(ahead(c, s, t, actor.pos.x, actor.pos.z)) < 1.0f && actor.distanceXZ(0, 0) < YARD + 2) {
                    f.hit(new Hit.Motion(actor.pos.x, actor.pos.z, 0.05f));
                }
            }
        }
        int snap = charge() + songLength();
        if (on && into == snap) {
            double a = stage.random.nextDouble() * Math.PI * 2;
            for (int i = 0; i < 3; i++) {
                bite[i][0] = stage.target.pos.x + (i == 0 ? 0 : sin(a + i * 2.1) * 3);
                bite[i][1] = stage.target.pos.z + (i == 0 ? 0 : cos(a + i * 2.1) * 3);
                plan(t + stage.warn(), 3, new Hit.Circle(bite[i][0], bite[i][1], 1.5f * stage.size(), 0, 2.2f));
            }
            f.sound("block.sculk_catalyst.bloom", bite[0][0], 1, bite[0][1], 2f, 0.6f);
        }
        for (int i = 0; i < 3; i++) {
            if (on && into >= snap && into < snap + stage.warn() + 6) {
                boolean shut = into >= snap + stage.warn();
                Glitch.pose(f, mouths[i]).at(bite[i][0], shut ? 0.5f : 0, bite[i][1]).rotY(t * 0.05)
                        .scale(shut ? 0.6f : 1, shut ? 2.6f : 1, shut ? 0.6f : 1);
                if (into == snap + stage.warn()) {
                    f.particle("SCULK_SOUL", bite[i][0], 0.8f, bite[i][1], 12, 0.6f);
                    f.sound("entity.warden.attack_impact", bite[i][0], 0.5f, bite[i][1], 1.5f, 0.8f);
                }
            } else {
                f.bone(mouths[i]).hide();
            }
        }
    }

    @Override
    public Coach coach(int t, Actor me) {
        int since = t - 6;
        if (since < 0 || since / cycle() >= cycles) return Coach.NONE;
        int c = since / cycle();
        for (int s = 0; s < songs; s++) {
            for (int k = 0; k < 5; k++) {
                if (t + k < emit(c, s) || t + k >= emit(c, s) + travel) continue;
                if (Math.abs(ahead(c, s, t + k, me.pos.x, me.pos.z)) < 1.25f) {
                    return new Coach(null, null, false, false, false, "Freeze!");
                }
            }
        }
        return super.coach(t, me).saying("Still for the wave, away from the mouths");
    }
}
